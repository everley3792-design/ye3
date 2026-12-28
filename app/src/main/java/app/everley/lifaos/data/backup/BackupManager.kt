// File: app/src/main/java/app/everley/lifaos/data/backup/BackupManager.kt
package app.everley.lifaos.data.backup

import app.everley.lifaos.data.repository.moveTo17
import app.everley.lifaos.data.repository.moveTo15
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.room.withTransaction
import app.everley.lifaos.BuildConfig
import app.everley.lifaos.data.local.LifaJson
import app.everley.lifaos.data.local.seed.EverleySeed
import app.everley.lifaos.data.repository.LifaRepository
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class ImportReport(
    /** native｜stage1 */
    val kind: String,
    val tables: Int,
    val rows: Int,
    val skipped: List<String> = emptyList(),
)

/**
 * 一鍵 JSON 備份／還原。
 * - 匯出：所有資料表 → {"app":"lifaos","schema":N,"exportedAt":...,"tables":{表名:[...]}}
 * - 匯入：原生備份可選「覆寫」或「合併」；也能直接讀階段一網頁原型匯出的 JSON（交給 [WebStateConverter]，網頁版 v1–v6 都可以）。
 * 透過 Storage Access Framework 的 Uri 讀寫，完全不需要廣域檔案權限。
 */
class BackupManager(private val context: Context, private val repo: LifaRepository) {
    private val FOLDER_PREFIX = "LifaOS-自動備份-"

    suspend fun exportJson(): String {
        // exportJson() 是 suspend，先在 suspend 範圍內收集，再交給（非 suspend 的）buildJsonObject
        val exported = repo.tables.map { it.name to it.exportJson() }
        val tablesObj = buildJsonObject {
            exported.forEach { (name, element) -> put(name, element) }
        }
        val root = buildJsonObject {
            put("app", APP_TAG)
            put("schema", SCHEMA_VERSION)
            put("appVersion", BuildConfig.VERSION_NAME)
            put("exportedAt", TimeUtil.nowIso())
            put("tables", tablesObj)
        }
        return LifaJson.encodeToString(JsonObject.serializer(), root)
    }

    // ───────────────────────────── 自動快照 ─────────────────────────────

    data class Snapshot(val name: String, val day: String, val bytes: Long)

    private val snapDir get() = java.io.File(context.filesDir, "snapshots").apply { mkdirs() }

    /** 每天第一次開 App 存一份到 App 內部空間，保留最近 [KEEP_SNAPSHOTS] 份。已經有今天的就跳過。 */
    suspend fun snapshotIfNeeded(force: Boolean = false): Boolean {
        val day = TimeUtil.todayKey()
        val f = java.io.File(snapDir, "snap-$day.json")
        if (f.exists() && !force) return false
        val text = withContext(Dispatchers.Default) { exportJson() }
        withContext(Dispatchers.IO) {
            f.writeText(text, Charsets.UTF_8)
            snapDir.listFiles { x -> x.name.startsWith("snap-") }?.sortedByDescending { it.name }?.drop(KEEP_SNAPSHOTS)?.forEach { it.delete() }
        }
        return true
    }

    /** 改動資料結構或內建內容之前先留一份，檔名帶標籤，不會蓋掉當天的自動快照。 */
    suspend fun snapshotTagged(tag: String) {
        val text = withContext(Dispatchers.Default) { exportJson() }
        withContext(Dispatchers.IO) { java.io.File(snapDir, "snap-${TimeUtil.todayKey()}-$tag.json").writeText(text, Charsets.UTF_8) }
    }

    suspend fun snapshots(): List<Snapshot> = withContext(Dispatchers.IO) {
        snapDir.listFiles { x -> x.name.startsWith("snap-") }?.sortedByDescending { it.name }?.map { Snapshot(it.name, it.name.removePrefix("snap-").removeSuffix(".json"), it.length()) }.orEmpty()
    }

    /** 從快照還原（覆寫目前資料）。還原前會先把現況另存一份，避免按錯。 */
    suspend fun restoreSnapshot(name: String): ImportReport {
        val f = java.io.File(snapDir, name)
        require(f.exists() && f.parentFile == snapDir) { "找不到這份快照" }
        val text = withContext(Dispatchers.IO) { f.readText(Charsets.UTF_8) }
        val before = exportJson()
        withContext(Dispatchers.IO) { java.io.File(snapDir, "undo-latest.json").writeText(before, Charsets.UTF_8) }
        return importText(text, replace = true)
    }

    class Trial(val tables: Int, val rows: Int, val want: Int, val pics: Int, val bad: List<String>) { val ok: Boolean get() = bad.isEmpty() && rows == want }
    /** 試著還原：把現在的資料匯出來，倒進記憶體裡的一個空資料庫，數數看有沒有少。原本的資料完全不動。 */
    suspend fun tryRestore(): Trial = withContext(Dispatchers.Default) {
        val text = exportJson(); val root = LifaJson.parseToJsonElement(text).jsonObject; val want = root["tables"]!!.jsonObject.values.sumOf { (it as? kotlinx.serialization.json.JsonArray)?.size ?: 0 }
        val mem = androidx.room.Room.inMemoryDatabaseBuilder(context, app.everley.lifaos.data.local.LifaDatabase::class.java).build()
        try {
            val r = BackupManager(context, LifaRepository(mem, repo.prefs)).importNative(root, true)
            val got = LifaRepository(mem, repo.prefs).tables.sumOf { (it.exportJson() as? kotlinx.serialization.json.JsonArray)?.size ?: 0 }
            Trial(r.tables, got, want, picDir.listFiles().orEmpty().count { it.name in text }, r.skipped)
        } finally { mem.close() }
    }

    private val picDir get() = java.io.File(context.filesDir, "pics").apply { mkdirs() }
    private val voiceDir get() = java.io.File(context.filesDir, "voice").apply { mkdirs() }

    /** 電子書很大，設定裡打開才一起帶 */
    private fun bookFiles(text: String): List<Pair<String, java.io.File>> = if (!context.getSharedPreferences("lifa_nav", Context.MODE_PRIVATE).getBoolean("zipbooks", false)) emptyList() else app.everley.lifaos.ink.Docs.dir.listFiles().orEmpty().filter { it.name in text }.map { "docs/" + it.name to it }

    /** 完整備份：一個 zip，裡面是 data.json 加上照片與錄音。 @return 匯出的資料表數 */
    suspend fun exportTo(uri: Uri): Int {
        val text = exportJson()
        withContext(Dispatchers.IO) {
            val out = context.contentResolver.openOutputStream(uri, "wt") ?: throw IllegalStateException("無法寫入這個位置")
            java.util.zip.ZipOutputStream(out.buffered()).use { z ->
                z.putNextEntry(java.util.zip.ZipEntry("data.json")); z.write(text.toByteArray(Charsets.UTF_8)); z.closeEntry()
                // 照片與錄音本來就壓縮過，直接放進去；只帶資料裡還用得到的
                (picDir.listFiles().orEmpty().filter { it.name in text }.map { "pics/" + it.name to it } + voiceDir.listFiles().orEmpty().filter { it.name in text }.map { "voice/" + it.name to it } + bookFiles(text)).forEach { (n, f) ->
                    z.putNextEntry(java.util.zip.ZipEntry(n)); f.inputStream().use { it.copyTo(z) }; z.closeEntry()
                }
            }
        }
        repo.prefs.markBackupDone()
        return repo.tables.size
    }

    /** 選好的資料夾，今天還沒放過就放一份。@return 檔名；不用放或沒選資料夾就是 null */
    suspend fun folderBackupIfNeeded(force: Boolean = false): String? {
        return folderLock.withLock {
            val p = repo.prefs.current()
            if (p.backupTree.isBlank() || !force && TimeUtil.dateOf(p.backupTreeAt) == TimeUtil.today()) null else folderBackup(Uri.parse(p.backupTree))
        }
    }

    private val folderLock = kotlinx.coroutines.sync.Mutex()

    private class Kid(val id: String, val name: String, val size: Long)

    /** 完整備份（資料、照片、錄音）放進資料夾，最多留 7 份；照片很多的時候少留一點，不會把空間吃光。只會刪自己建立的舊檔，資料夾裡別的東西不碰。 */
    private suspend fun folderBackup(tree: Uri): String = withContext(Dispatchers.IO) {
        val cr = context.contentResolver
        val root = DocumentsContract.getTreeDocumentId(tree)
        val name = "$FOLDER_PREFIX${TimeUtil.todayKey()}.zip"
        val kids = ArrayList<Kid>()
        cr.query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, root), arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_SIZE), null, null, null)
            ?.use { c -> while (c.moveToNext()) kids += Kid(c.getString(0), c.getString(1).orEmpty(), if (c.isNull(2)) 0L else c.getLong(2)) }
        val old = kids.firstOrNull { it.name == name }
        val target = if (old != null) DocumentsContract.buildDocumentUriUsingTree(tree, old.id)
        else DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, root), "application/zip", name) ?: throw IllegalStateException("這個資料夾寫不進去")
        exportTo(target)
        var sum = 0L
        kids.filter { it.name.startsWith(FOLDER_PREFIX) && it.name != name }.sortedByDescending { it.name }.forEachIndexed { i, k ->
            sum += k.size
            // 今天這份以外，最少再留一份；加起來超過 600MB 就不再往前留
            if (i >= 6 || i >= 1 && sum > 600_000_000L) runCatching { DocumentsContract.deleteDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, k.id)) }
        }
        repo.prefs.markTreeBackup()
        name
    }

    /** 分享用匯出：只留任務、商城、扭蛋、規則這些模板；日記、心情、帳本、對話、角色等私人紀錄全部拿掉。 */
    suspend fun exportTemplateTo(uri: Uri): Int {
        val exported = repo.tables.filter { it.name !in PRIVATE_TABLES }.map { it.name to it.exportJson() }
        val root = buildJsonObject {
            put("app", APP_TAG); put("schema", SCHEMA_VERSION); put("appVersion", BuildConfig.VERSION_NAME); put("exportedAt", TimeUtil.nowIso()); put("template", true)
            put("tables", buildJsonObject { exported.forEach { (name, element) -> put(name, element) } })
        }
        val text = LifaJson.encodeToString(JsonObject.serializer(), root)
        withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) } ?: throw IllegalStateException("無法寫入這個位置")
        }
        return exported.size
    }

    /** 清空紀錄重新開始：先存一份快照，再把紀錄與進度歸零；任務、商城、扭蛋、角色、毛孩、帳戶這些設定都留著。 */
    suspend fun resetRecords() {
        val before = exportJson()
        withContext(Dispatchers.IO) { java.io.File(snapDir, "snap-${TimeUtil.todayKey()}-reset.json").writeText(before, Charsets.UTF_8) }
        val db = repo.database
        val now = TimeUtil.nowIso()
        db.withTransaction {
            val empty = kotlinx.serialization.json.JsonArray(emptyList())
            repo.tables.filter { it.name in LOG_TABLES }.forEach { it.importJson(empty, replace = true) }
            val p = db.playerStateDao().getPlayer()
            db.playerStateDao().upsert(app.everley.lifaos.data.local.entity.PlayerStateEntity(nickname = p?.nickname ?: "Everley", signature = p?.signature ?: "", avatar = p?.avatar ?: "", genderImageId = p?.genderImageId ?: "", savingsGoalTwd = p?.savingsGoalTwd ?: 5000, cover = p?.cover ?: "", bio = p?.bio ?: "", herCall = p?.herCall ?: "Everley", appCall = p?.appCall ?: "", avatarFrame = p?.avatarFrame ?: "", pronoun = p?.pronoun ?: "", lookId = p?.lookId ?: "", updatedAt = now))
            // 藥還剩幾顆先算好再清打卡；固定支出和固定的事從頭開始
            val cares = db.recordDao().getKind("care")
            db.recordDao().getKind("remind").forEach { r -> app.everley.lifaos.data.repository.MedMath.left(r, cares)?.let { n -> db.recordDao().upsert(r.with("stock" to "$n", "stockAt" to now)) } }
            db.recordDao().getKind("bill").forEach { db.recordDao().upsert(it.copy(data = it.data - setOf("last", "on", "tx"))) }
            db.recordDao().getKind("routine").forEach { db.recordDao().upsert(it.copy(data = it.data - setOf("last", "was", "times"))) }
            db.recordDao().getKind("listitem").filter { it.state == "on" }.forEach { db.recordDao().upsert(it.copy(state = "")) }
            db.recordDao().getAll().filter { it.kind in RESET_KINDS || it.id in setOf(app.everley.lifaos.data.repository.SCHOOL_BAG, app.everley.lifaos.data.repository.LAMP_NOW, app.everley.lifaos.data.repository.FOOD_NOW) }.forEach { db.recordDao().delete(it) }
            // 手札和學堂的內容留著，只把「看見了」「修好了」收回去
            db.recordDao().getAll().filter { it.kind == "dex" || it.kind == "school" }.forEach { db.recordDao().upsert(it.copy(state = "", num = 0.0, at = "", until = "", images = emptyList(), data = it.data - setOf("note", "how", "put"))) }
            // 菜單和地方留著，吃過、去過幾次重新算
            db.recordDao().getAll().filter { it.kind == "dish" || it.kind == "place" }.forEach { db.recordDao().upsert(it.copy(until = "", data = it.data - setOf("times", "quiet"))) }
            db.realityOverrideDao().upsertAll(db.realityOverrideDao().getAll().map { it.copy(overriddenAt = "") })
            db.questDao().upsertAll(db.questDao().getAll().map { q -> q.copy(status = "todo", doneAt = "", progress = 0, carried = 0, rollDays = 0, doneCount = 0, trackBase = -1, subtasks = q.subtasks.map { it.copy(done = false) }) })
            db.questChainDao().upsertAll(db.questChainDao().getAll().map { it.copy(completedAt = "") })
            db.bossDao().upsertAll(db.bossDao().getAll().map { b -> b.copy(status = "active", hp = b.hpMax, defeatCount = 0, defeatedAt = "", phase2 = false, steps = b.steps.map { it.copy(done = false) }) })
            db.lifeSkillDao().upsertAll(db.lifeSkillDao().getAll().map { it.copy(level = 1, exp = 0) })
            db.fragmentDao().upsertAll(db.fragmentDao().getAll().map { it.copy(count = 0) })
            db.craftRecipeDao().upsertAll(db.craftRecipeDao().getAll().map { it.copy(crafted = 0) })
            db.gachaMachineDao().upsertAll(db.gachaMachineDao().getAll().map { it.copy(pityCounter = 0, freeUsedCount = 0, freeUsedDate = "") })
            db.achievementDao().upsertAll(db.achievementDao().getAll().map { it.copy(unlockedAt = "", seen = false) })
            db.stampMilestoneDao().upsertAll(db.stampMilestoneDao().getAll().map { it.copy(claimed = false) })
            db.mailRuleDao().upsertAll(db.mailRuleDao().getAll().map { it.copy(sentAt = "") })
            db.mailNpcDao().upsertAll(db.mailNpcDao().getAll().map { it.copy(affinity = 5, lastLetterDate = "", lastChatDate = "") })
            db.wheelDao().upsertAll(db.wheelDao().getAll().map { it.copy(spins = 0) })
        }
        EverleySeed.ensureCoreRows(db)
        repo.rollover()
    }

    suspend fun importFrom(uri: Uri, replace: Boolean = true): ImportReport {
        val text = withContext(Dispatchers.IO) {
            val input = context.contentResolver.openInputStream(uri) ?: throw IllegalStateException("無法讀取這個檔案")
            input.buffered().use { s ->
                s.mark(4)
                val zip = s.read() == 'P'.code && s.read() == 'K'.code
                s.reset()
                if (zip) readZip(s) else s.readBytes().toString(Charsets.UTF_8)
            }
        }
        return importText(text, replace)
    }

    /** 把 zip 裡的照片、錄音放回 App 內部空間，回傳 data.json 的內容。檔名只留安全字元，不會寫到別的地方。 */
    private fun readZip(s: java.io.InputStream): String {
        var json = ""
        java.util.zip.ZipInputStream(s).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                val name = e.name.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "")
                when {
                    e.name == "data.json" -> json = z.readBytes().toString(Charsets.UTF_8)
                    e.name.startsWith("pics/") && name.isNotBlank() -> java.io.File(picDir, name).outputStream().use { z.copyTo(it) }
                    e.name.startsWith("voice/") && name.isNotBlank() -> java.io.File(voiceDir, name).outputStream().use { z.copyTo(it) }
                    e.name.startsWith("docs/") && name.isNotBlank() -> java.io.File(app.everley.lifaos.ink.Docs.dir, name).outputStream().use { z.copyTo(it) }
                }
            }
        }
        require(json.isNotBlank()) { "這個壓縮檔裡沒有 Lifa OS 的資料。" }
        return json
    }

    /** 清掉沒有任何資料或還原點在用、而且放超過 35 天的照片與錄音。 */
    suspend fun cleanMedia(): Int = withContext(Dispatchers.IO) {
        val used = StringBuilder(exportJson()).append(app.everley.lifaos.ui.components.Drafts.raw()).append(app.everley.lifaos.data.local.Trash.raw())
        snapDir.listFiles()?.forEach { used.append(it.readText(Charsets.UTF_8)) }
        val old = System.currentTimeMillis() - 35L * 86_400_000L
        (picDir.listFiles().orEmpty().toList() + voiceDir.listFiles().orEmpty().toList()).filter { it.lastModified() < old && used.indexOf(it.name) < 0 }.count { it.delete() }
    }

    suspend fun importText(text: String, replace: Boolean = true): ImportReport {
        val root = LifaJson.parseToJsonElement(text.trim().removePrefix("\uFEFF")).jsonObject
        val report = if (root["app"]?.jsonPrimitive?.content == APP_TAG && root["tables"] is JsonObject) {
            importNative(root, replace)
        } else if (WebStateConverter.looksLikeWeb(root)) {
            importWeb(root)
        } else {
            throw IllegalArgumentException("這不是 Lifa OS 的備份檔。")
        }
        EverleySeed.ensureCoreRows(repo.database)
        app.everley.lifaos.data.local.seed.ContentPack.afterImport(context, repo.database)
        runCatching { app.everley.lifaos.LifaApp.oneSelf(context, repo) }
        runCatching { app.everley.lifaos.LifaApp.tidy(context, repo, again = true) }
        runCatching { repo.moveTo15() }; runCatching { repo.moveTo17() }
        repo.rollover()
        return report
    }

    /** 網頁版存檔：所有系統依 id 覆蓋（任務進度、記帳、信件、印章……整個搬過來），原生版多出來的資料保留。 */
    private suspend fun importWeb(root: JsonObject): ImportReport {
        val w = WebStateConverter.convert(root)
        val db = repo.database
        var tables = 0
        var rows = 0
        suspend fun <T> put(list: List<T>, upsert: suspend (List<T>) -> Unit) { if (list.isNotEmpty()) { upsert(list); tables++; rows += list.size } }
        db.withTransaction {
            put(w.fragments) { db.fragmentDao().upsertAll(it) }; put(w.items) { db.itemDefDao().upsertAll(it) }; put(w.bag) { db.bagDao().upsertAll(it) }
            put(w.skills) { db.lifeSkillDao().upsertAll(it) }; put(w.chains) { db.questChainDao().upsertAll(it) }; put(w.quests) { db.questDao().upsertAll(it) }
            put(w.shop) { db.shopItemDao().upsertAll(it) }; put(w.machines) { db.gachaMachineDao().upsertAll(it) }; put(w.prizes) { db.gachaPrizeDao().upsertAll(it) }
            put(w.recipes) { db.craftRecipeDao().upsertAll(it) }; put(w.expeditions) { db.expeditionLocationDao().upsertAll(it) }; put(w.fates) { db.fateDao().upsertAll(it) }
            put(w.bosses) { db.bossDao().upsertAll(it) }; put(w.wheels) { db.wheelDao().upsertAll(it) }; put(w.slips) { db.omikujiSlipDao().upsertAll(it) }
            put(w.titles) { db.titlePartDao().upsertAll(it) }; put(w.affFolders) { db.affirmationFolderDao().upsertAll(it) }; put(w.affirmations) { db.affirmationDao().upsertAll(it) }
            put(w.chest) { db.chestRewardDao().upsertAll(it) }; put(w.passLevels) { db.passLevelDao().upsertAll(it) }; put(w.festivals) { db.festivalDao().upsertAll(it) }
            put(w.milestones) { db.stampMilestoneDao().upsertAll(it) }; put(w.achievements) { db.achievementDao().upsertAll(it) }; put(w.mailRules) { db.mailRuleDao().upsertAll(it) }
            put(w.npcs) { db.mailNpcDao().upsertAll(it) }; put(w.theater) { db.theaterLineDao().upsertAll(it) }; put(w.letters) { db.mailLetterDao().upsertAll(it) }
            put(w.tulpas) { db.tulpaDao().upsertAll(it) }; put(w.wonderland) { db.wonderlandCardDao().upsertAll(it) }; put(w.duo) { db.duoJournalDao().upsertAll(it) }
            put(w.scripts) { db.shiftScriptDao().upsertAll(it) }; put(w.anchors) { db.shiftAnchorDao().upsertAll(it) }; put(w.methods) { db.shiftMethodDao().upsertAll(it) }
            put(w.rituals) { db.ritualTemplateDao().upsertAll(it) }; put(w.domains) { db.realityDomainDao().upsertAll(it) }; put(w.overrides) { db.realityOverrideDao().upsertAll(it) }
            put(w.crystals) { db.crystalDao().upsertAll(it) }; put(w.pets) { db.petDao().upsertAll(it) }; put(w.calCategories) { db.calCategoryDao().upsertAll(it) }
            put(w.events) { db.calendarEventDao().upsertAll(it) }; put(w.calTemplates) { db.calTemplateDao().upsertAll(it) }; put(w.ledgerCategories) { db.ledgerCategoryDao().upsertAll(it) }
            put(w.bounties) { db.bountyDao().upsertAll(it) }; put(w.selfCare) { db.selfCareItemDao().upsertAll(it) }; put(w.genderImages) { db.genderImageDao().upsertAll(it) }
            put(w.traitPools) { db.ocTraitPoolDao().upsertAll(it) }; put(w.ocIdeas) { db.ocIdeaDao().upsertAll(it) }; put(w.lifeTimers) { db.timerPresetDao().upsertAll(it) }
            put(w.accounts) { db.accountDao().upsertAll(it) }; put(w.transactions) { db.transactionDao().upsertAll(it) }; put(w.redemptions) { db.redemptionDao().upsertAll(it) }
            put(w.vault) { db.coolingVaultDao().upsertAll(it) }; put(w.pulls) { db.gachaPullDao().upsertAll(it) }; put(w.readings) { db.tarotReadingDao().upsertAll(it) }
            put(w.shiftLogs) { db.shiftLogDao().upsertAll(it) }; put(w.tkLogs) { db.tkLogDao().upsertAll(it) }; put(w.manifestLogs) { db.manifestLogDao().upsertAll(it) }
            put(w.stickers) { db.moodStickerDao().upsertAll(it) }; put(w.journals) { db.journalDao().upsertAll(it) }; put(w.stamps) { db.loginStampDao().upsertAll(it) }
            put(w.chronicles) { db.chronicleDao().upsertAll(it) }
            // 塔羅只補共鳴標籤與小阿爾克那，不覆蓋原生版較長的牌義
            val cards = db.tarotCardDao().getAll().associateBy { it.id }
            w.tarot.forEach { c -> val e = cards[c.id]; db.tarotCardDao().upsert(e?.copy(tag = e.tag.ifBlank { c.tag }, art = e.art.ifBlank { c.art }, minor = c.minor) ?: c) }
            w.player?.let { f -> db.playerStateDao().getPlayer()?.let { p -> db.playerStateDao().upsert(f(p)); tables++ } }
            w.rules?.let { f -> db.gameRulesDao().getRules()?.let { r -> db.gameRulesDao().upsert(f(r)) } }
        }
        return ImportReport("stage1", tables, rows)
    }

    private suspend fun importNative(root: JsonObject, replace: Boolean): ImportReport {
        val schema = root["schema"]?.jsonPrimitive?.intOrNull ?: 1
        if (schema > SCHEMA_VERSION) throw IllegalArgumentException("這份備份來自較新版本的 Lifa OS（schema $schema），請先更新 App。")
        val tables = root["tables"]!!.jsonObject
        var rows = 0
        var count = 0
        val skipped = mutableListOf<String>()
        repo.database.withTransaction {
            for (io in repo.tables) {
                val el = tables[io.name] ?: continue
                try {
                    rows += io.importJson(el, replace)
                    count++
                } catch (e: Exception) {
                    skipped += "${io.name}：${e.message ?: "格式不符"}"
                }
            }
        }
        val known = repo.tables.map { it.name }.toSet()
        tables.keys.filter { it !in known }.forEach { skipped += "$it：這個版本不認得，已略過" }
        return ImportReport("native", count, rows, skipped)
    }

    fun suggestedFileName(): String =
        "LifaOS-backup-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm")) + ".zip"

    companion object {
        /** 純紀錄（清空重來時會清掉） */
        private val LOG_TABLES = setOf(
            "season_history", "boss_hits", "skill_logs", "focus_logs", "cooling_vault", "redemptions", "gacha_pulls", "wheel_spins", "omikuji_draws", "manifest_logs", "forcing_sessions", "duo_journal",
            "shift_logs", "tk_logs", "tarot_readings", "moon_rituals", "expedition_runs", "mail_letters", "transactions", "mood_stickers", "self_care_logs", "journal", "login_stamps", "chronicles", "bag", "buffs",
            "pet_care_logs", "garden_plots", "room_items", "oc_ideas", "social_posts", "social_comments", "social_messages",
        )
        /** 通用紀錄裡屬於「紀錄」的種類；平安卡、衣櫃、形象卡、作品這些留著 */
        private val RESET_KINDS = setOf("sleep", "crave", "daydone", "practice", "care", "sticker", "ally", "socialcost", "spelllog", "sats", "tkx", "tealine", "socialpost", "evidence", "capture", "kitday", "nightlamp", "receipt", "inbox", "fridge", "stay", "lesson", "todo", "plan", "read", "readnow", "shiftnow", "ache", "goalstep", "word_day", "worklog", "why", "saylog", "trpg_log", "trpg_story", "trpg_clock", "trip", "meet", "tarot_note", "dream", "feel", "tulpa_reply", "tulpa_show", "herpick", "herdate", "hercall", "herfans", "en_done", "en_test", "en_talk", "en_write", "capsule", "wordsrc")
        /** 分享時要拿掉的私人內容：紀錄＋角色、毛孩、帳戶、行程、劇本 */
        private val PRIVATE_TABLES = LOG_TABLES + setOf("player_state", "calendar_events", "tulpas", "ocs", "species", "wonderland_cards", "shift_scripts", "pets", "accounts", "bounties", "crystals", "books", "vocab_cards", "reality_overrides", "mail_npcs", "theater_lines", "affirmations", "affirmation_folders", "records")
        const val APP_TAG = "lifaos"
        const val SCHEMA_VERSION = 2
        const val KEEP_SNAPSHOTS = 7
        const val MIME = "application/zip"
    }
}
