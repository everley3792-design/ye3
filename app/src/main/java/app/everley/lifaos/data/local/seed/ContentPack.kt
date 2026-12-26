// File: app/src/main/java/app/everley/lifaos/data/local/seed/ContentPack.kt
package app.everley.lifaos.data.local.seed

import android.content.Context
import androidx.room.withTransaction
import app.everley.lifaos.data.backup.WebData
import app.everley.lifaos.data.backup.WebStateConverter
import app.everley.lifaos.data.local.LifaDatabase
import app.everley.lifaos.data.local.LifaJson
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/**
 * 內建內容包：網頁版 v6 的完整初始內容（assets/web_default.json），用同一套 [WebStateConverter] 轉成原生資料表。
 * 合併規則：
 *  - 只補上沒有的項目（看 id，也看名稱，避免同一件事出現兩次）；你改過、刪過的不會被蓋回來。
 *  - 技能、扭蛋機、塔羅只補空白欄位（標籤、被動、牌面共鳴），不動等級與你寫的內容。
 *  - 每個版本只套用一次；已經套過第 8 版的，第 9 版只補 [SINCE_9] 列的新內容，你刪掉的舊項目不會跑回來。
 */
object ContentPack {
    const val VERSION = 11
    private const val PREFS = "lifa_content"
    private const val KEY = "pack_version"
    private const val ASSET = "web_default.json"
    private val SINCE_9 = setOf(
        "np_rainne", "np_morel", "th_r1", "th_r2", "th_r3", "th_r4", "th_r5", "th_r6", "th_m1", "th_m2", "th_m3",
        "mr10_1", "mr10_2", "mr10_3", "wl_04", "wl_05", "dg_r1", "gb10_1",
    )

    fun applied(context: Context): Int = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY, 0)

    private fun norm(s: String): String = s.lowercase().filter { it.isLetterOrDigit() }

    internal fun load(context: Context): WebData {
        val text = context.assets.open(ASSET).use { it.readBytes().toString(Charsets.UTF_8) }
        val root: JsonObject = LifaJson.parseToJsonElement(text).jsonObject
        return WebStateConverter.convert(root)
    }

    /** 匯入或還原舊備份之後呼叫：把舊的範例夥伴換成霖蘅。 */
    suspend fun afterImport(context: Context, db: LifaDatabase) {
        val w = load(context)
        db.withTransaction { RainneSetup.apply(db, w, first = false) }
    }

    /** 啟動時呼叫；已經套用過就什麼都不做。回傳這次新增的筆數。 */
    suspend fun apply(context: Context, db: LifaDatabase): Int {
        val from = applied(context)
        if (from >= VERSION) return 0
        val w = load(context)
        // 第 10、11 版沒有新內容，只是要在改口、整理重複之前多留一份快照
        val only: Set<String>? = if (from >= 9) emptySet() else if (from >= 8) SINCE_9 else null
        var added = 0

        /** 依 id 與名稱補上缺的項目 */
        suspend fun <T> merge(incoming: List<T>, existing: List<T>, id: (T) -> String, name: (T) -> String, put: suspend (List<T>) -> Unit) {
            val ids = existing.map(id).toHashSet()
            val names = existing.map { norm(name(it)) }.filter { it.isNotEmpty() }.toHashSet()
            val fresh = incoming.filter { (only == null || id(it) in only) && id(it) !in ids && (norm(name(it)).isEmpty() || norm(name(it)) !in names) }
                .distinctBy { id(it) }
            if (fresh.isNotEmpty()) { put(fresh); added += fresh.size }
        }

        db.withTransaction {
            val rainneNpc = RainneSetup.apply(db, w, first = true)
            merge(w.fragments, db.fragmentDao().getAll(), { it.id }, { it.name }) { db.fragmentDao().upsertAll(it) }
            merge(w.items, db.itemDefDao().getAll(), { it.id }, { it.name }) { db.itemDefDao().upsertAll(it) }

            // 技能：同 id 只補標籤與被動
            val skills = db.lifeSkillDao().getAll()
            val byId = skills.associateBy { it.id }
            w.skills.forEach { s ->
                val e = byId[s.id]
                if (e != null && (e.tags.isEmpty() || e.perks.isEmpty())) db.lifeSkillDao().upsert(e.copy(tags = e.tags.ifEmpty { s.tags }, perks = e.perks.ifEmpty { s.perks }, desc = e.desc.ifBlank { s.desc }))
            }
            merge(w.skills.map { it.copy(level = 1, exp = 0) }, skills, { it.id }, { it.name }) { db.lifeSkillDao().upsertAll(it) }

            merge(w.chains.map { it.copy(completedAt = "") }, db.questChainDao().getAll(), { it.id }, { it.name }) { db.questChainDao().upsertAll(it) }
            merge(w.quests, db.questDao().getAll(), { it.id }, { it.title }) { db.questDao().upsertAll(it) }
            merge(w.shop, db.shopItemDao().getAll(), { it.id }, { it.title }) { db.shopItemDao().upsertAll(it) }

            // 扭蛋機：同 id 只補短名、圖示、說明；獎品依 id 補
            val machines = db.gachaMachineDao().getAll()
            val mById = machines.associateBy { it.id }
            w.machines.forEach { m ->
                val e = mById[m.id] ?: return@forEach
                db.gachaMachineDao().upsert(e.copy(shortName = e.shortName.ifBlank { m.shortName }, icon = if (e.icon == "gacha") m.icon else e.icon, desc = e.desc.ifBlank { m.desc }))
            }
            merge(w.machines, machines, { it.id }, { it.name }) { db.gachaMachineDao().upsertAll(it) }
            val prizes = db.gachaPrizeDao().getAll()
            val prizeKey = prizes.map { it.machineId + "|" + norm(it.title) }.toHashSet()
            val prizeIds = prizes.map { it.id }.toHashSet()
            w.prizes.filter { only == null && it.id !in prizeIds && (it.machineId + "|" + norm(it.title)) !in prizeKey }.let { if (it.isNotEmpty()) { db.gachaPrizeDao().upsertAll(it); added += it.size } }

            merge(w.recipes, db.craftRecipeDao().getAll(), { it.id }, { it.name }) { db.craftRecipeDao().upsertAll(it) }
            merge(w.expeditions, db.expeditionLocationDao().getAll(), { it.id }, { it.name }) { db.expeditionLocationDao().upsertAll(it) }
            merge(w.fates, db.fateDao().getAll(), { it.id }, { it.title }) { db.fateDao().upsertAll(it) }
            merge(w.bosses, db.bossDao().getAll(), { it.id }, { it.name }) { db.bossDao().upsertAll(it) }
            merge(w.wheels, db.wheelDao().getAll(), { it.id }, { it.name }) { db.wheelDao().upsertAll(it) }
            merge(w.slips, db.omikujiSlipDao().getAll(), { it.id }, { it.rank + it.text }) { db.omikujiSlipDao().upsertAll(it) }
            merge(w.titles, db.titlePartDao().getAll(), { it.id }, { it.kind + it.text }) { db.titlePartDao().upsertAll(it) }
            merge(w.affFolders, db.affirmationFolderDao().getAll(), { it.id }, { it.name }) { db.affirmationFolderDao().upsertAll(it) }
            val folderIds = db.affirmationFolderDao().getAll().map { it.id }.toHashSet()
            merge(w.affirmations.filter { it.folderId in folderIds }, db.affirmationDao().getAll(), { it.id }, { it.text }) { db.affirmationDao().upsertAll(it) }
            merge(w.chest, db.chestRewardDao().getAll(), { it.id }, { it.pool + it.label + it.pct }) { db.chestRewardDao().upsertAll(it) }
            merge(w.passLevels, db.passLevelDao().getAll(), { it.id }, { "lv" + it.lv }) { db.passLevelDao().upsertAll(it) }
            merge(w.festivals, db.festivalDao().getAll(), { it.id }, { it.name }) { db.festivalDao().upsertAll(it) }
            merge(w.milestones, db.stampMilestoneDao().getAll(), { it.id }, { "d" + it.atDays }) { db.stampMilestoneDao().upsertAll(it) }
            merge(w.achievements.map { it.copy(unlockedAt = "", seen = false) }, db.achievementDao().getAll(), { it.id }, { it.title }) { db.achievementDao().upsertAll(it) }
            merge(w.npcs, db.mailNpcDao().getAll(), { it.id }, { it.name }) { db.mailNpcDao().upsertAll(it) }
            val npcIds = db.mailNpcDao().getAll().map { it.id }.toHashSet()
            merge(w.theater.filter { it.npcId in npcIds }, db.theaterLineDao().getAll(), { it.id }, { it.text }) { db.theaterLineDao().upsertAll(it) }
            merge(w.mailRules.map { it.copy(sentAt = "", npcId = if (it.npcId == "np_rainne") rainneNpc else it.npcId) }, db.mailRuleDao().getAll(), { it.id }, { it.subject + it.npcId }) { db.mailRuleDao().upsertAll(it) }
            merge(w.letters, db.mailLetterDao().getAll(), { it.id }, { it.subject + it.body }) { db.mailLetterDao().upsertAll(it) }
            val tulpaIds = db.tulpaDao().getAll().map { it.id }.toHashSet()
            merge(w.wonderland, db.wonderlandCardDao().getAll(), { it.id }, { it.title }) { db.wonderlandCardDao().upsertAll(it) }
            merge(w.duo.filter { it.tulpaId in tulpaIds }, db.duoJournalDao().getAll(), { it.id }, { it.text }) { db.duoJournalDao().upsertAll(it) }
            merge(w.scripts, db.shiftScriptDao().getAll(), { it.id }, { it.title }) { db.shiftScriptDao().upsertAll(it) }
            merge(w.anchors, db.shiftAnchorDao().getAll(), { it.id }, { it.title }) { db.shiftAnchorDao().upsertAll(it) }
            merge(w.methods, db.shiftMethodDao().getAll(), { it.id }, { it.name }) { db.shiftMethodDao().upsertAll(it) }
            merge(w.rituals, db.ritualTemplateDao().getAll(), { it.id }, { it.name }) { db.ritualTemplateDao().upsertAll(it) }
            merge(w.domains, db.realityDomainDao().getAll(), { it.id }, { it.name }) { db.realityDomainDao().upsertAll(it) }
            val domainIds = db.realityDomainDao().getAll().map { it.id }.toHashSet()
            merge(w.overrides.filter { it.domainId in domainIds }, db.realityOverrideDao().getAll(), { it.id }, { it.label }) { db.realityOverrideDao().upsertAll(it) }
            merge(w.crystals, db.crystalDao().getAll(), { it.id }, { it.name }) { db.crystalDao().upsertAll(it) }
            merge(w.pets, db.petDao().getAll(), { it.id }, { it.name }) { db.petDao().upsertAll(it) }
            merge(w.calCategories, db.calCategoryDao().getAll(), { it.id }, { it.name }) { db.calCategoryDao().upsertAll(it) }
            merge(w.events, db.calendarEventDao().getAll(), { it.id }, { it.title }) { db.calendarEventDao().upsertAll(it) }
            merge(w.calTemplates, db.calTemplateDao().getAll(), { it.id }, { it.name }) { db.calTemplateDao().upsertAll(it) }
            merge(w.ledgerCategories, db.ledgerCategoryDao().getAll(), { it.id }, { it.kind + it.name }) { db.ledgerCategoryDao().upsertAll(it) }
            merge(w.bounties, db.bountyDao().getAll(), { it.id }, { it.title }) { db.bountyDao().upsertAll(it) }
            merge(w.selfCare, db.selfCareItemDao().getAll(), { it.id }, { it.text }) { db.selfCareItemDao().upsertAll(it) }
            merge(w.genderImages, db.genderImageDao().getAll(), { it.id }, { it.name }) { db.genderImageDao().upsertAll(it) }
            merge(w.traitPools, db.ocTraitPoolDao().getAll(), { it.id }, { it.name }) { db.ocTraitPoolDao().upsertAll(it) }
            merge(w.ocIdeas, db.ocIdeaDao().getAll(), { it.id }, { it.title }) { db.ocIdeaDao().upsertAll(it) }
            merge(w.lifeTimers, db.timerPresetDao().getAll(), { it.id }, { it.name }) { db.timerPresetDao().upsertAll(it) }

            // 塔羅：78 張。原有的大阿爾克那保留你的牌義文字，只補共鳴標籤與圖示
            val cards = db.tarotCardDao().getAll().associateBy { it.id }
            w.tarot.forEach { c ->
                val e = cards[c.id]
                if (e == null) { if (only == null) { db.tarotCardDao().upsert(c); added++ } }
                else db.tarotCardDao().upsert(e.copy(tag = e.tag.ifBlank { c.tag }, art = e.art.ifBlank { c.art }, minor = c.minor))
            }
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY, VERSION).apply()
        return added
    }
}
