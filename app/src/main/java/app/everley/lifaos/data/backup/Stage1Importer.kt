// File: app/src/main/java/app/everley/lifaos/data/backup/Stage1Importer.kt
package app.everley.lifaos.data.backup

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.LifaRepository
import app.everley.lifaos.util.TimeUtil
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

/**
 * 階段一網頁原型（Lifa-OS.html，localStorage「lifaos.state.v1」匯出的 JSON）無縫匯入。
 * 有對應的資料會覆蓋或合併進來；沒有對應的欄位安靜略過，不會讓匯入失敗。
 */
class Stage1Importer(private val repo: LifaRepository) {

    companion object {
        fun looksLikeStage1(root: JsonObject): Boolean =
            root["profile"] is JsonObject && (root["quests"] is JsonArray || root["shopItems"] is JsonArray)
    }

    private var rows = 0
    private var tables = 0
    private val skipped = mutableListOf<String>()

    suspend fun import(root: JsonObject): ImportReport {
        val db = repo.database
        val now = TimeUtil.nowIso()
        db.withTransaction {
            // ── 玩家 ──
            val prof = root.obj("profile")
            val cur = root.obj("currencies")
            val pass = root.obj("seasonPass")
            val stamp = root.obj("loginStamp")
            val player = db.playerStateDao().getPlayer() ?: PlayerStateEntity()
            db.playerStateDao().upsert(
                player.copy(
                    nickname = prof?.str("nickname")?.ifBlank { null } ?: player.nickname,
                    bells = prof?.int("bells") ?: player.bells,
                    tickets = prof?.int("tickets") ?: player.tickets,
                    starSeals = cur?.obj("starSeals")?.int("count") ?: player.starSeals,
                    passExp = pass?.int("exp") ?: player.passExp,
                    updatedAt = now,
                ),
            )
            mark(1)

            // ── 任務 ──
            root.arr("quests")?.let { arr ->
                val list = arr.objs().mapNotNull { o ->
                    val id = o.str("id") ?: return@mapNotNull null
                    QuestEntity(
                        id = id, title = o.str("title") ?: "任務", tier = o.str("tier") ?: QuestTier.DAILY,
                        category = o.str("category") ?: "", note = o.str("note") ?: "",
                        durationMin = o.int("durationMin") ?: 5, rewardBells = o.int("rewardBells") ?: 60,
                        rewardTickets = o.int("rewardTickets") ?: 0, status = o.str("status") ?: QuestStatus.OPEN,
                        doneAt = o.str("doneAt") ?: "",
                        subtasks = o.arr("subtasks")?.objs()?.map { s -> Subtask(s.str("id") ?: TimeUtil.newId("st"), s.str("text") ?: "", s.bool("done") ?: false) } ?: emptyList(),
                        target = (o.int("target") ?: 1).coerceAtLeast(1), progress = o.int("progress") ?: 0, carried = o.int("carried") ?: 0,
                        moon = o.str("moon") ?: "any", season = o.str("season") ?: "", rolling = o.bool("rolling") ?: false,
                        skillId = o.str("skillId") ?: "", dropFragmentId = o.str("dropFragmentId") ?: "", dropQty = o.int("dropQty") ?: 1,
                        linkedOverrideId = o.str("linkedOverrideId") ?: "", createdAt = now, updatedAt = now,
                    )
                }
                db.questDao().clear(); db.questDao().upsertAll(list); add(list.size)
            }

            // ── 商城 ──
            root.arr("shopItems")?.let { arr ->
                val list = arr.objs().mapNotNull { o ->
                    val id = o.str("id") ?: return@mapNotNull null
                    ShopItemEntity(
                        id = id, title = o.str("title") ?: "獎勵", category = o.str("category") ?: "美食飲品",
                        description = o.str("description") ?: "", costBells = o.int("costBells") ?: 300, costSeals = o.int("costSeals") ?: 0,
                        realMoneyTwd = o.int("realMoneyCostTWD") ?: 0, requiresDepositTwd = o.int("requiresDepositGoalTWD") ?: 0,
                        needsCooling = o.bool("needsCoolingLock") ?: false, coolingHours = o.int("coolingHours") ?: 24, updatedAt = now,
                    )
                }
                db.shopItemDao().upsertAll(list); add(list.size)
            }

            // ── 三帳戶與收支 ──
            root.arr("accounts")?.let { arr ->
                val list = arr.objs().mapIndexedNotNull { i, o ->
                    val id = o.str("id") ?: return@mapIndexedNotNull null
                    val kind = when (id) { "acc_safe" -> "survival"; "acc_dream" -> "hotel"; "acc_joy" -> "fun"; else -> "custom" }
                    AccountEntity(id, o.str("name") ?: "帳戶", kind, o.int("percent") ?: 0, o.str("color") ?: "#56BA5A", 0, 0, o.bool("locked") ?: (kind == "survival"), i, now)
                }
                if (list.isNotEmpty()) { db.accountDao().clear(); db.accountDao().upsertAll(list); add(list.size) }
            }
            root.arr("transactions")?.let { arr ->
                val list = arr.objs().mapNotNull { o ->
                    val id = o.str("id") ?: return@mapNotNull null
                    TransactionEntity(
                        id, o.str("type") ?: TxType.EXPENSE, o.long("amount") ?: 0L, o.str("category") ?: "", o.str("accountId") ?: "",
                        o.str("toAccountId") ?: "", o.str("mood") ?: "平穩", o.str("platform") ?: "", o.str("note") ?: "",
                        o.arr("tags")?.strings() ?: emptyList(), o.str("at") ?: now, now,
                    )
                }
                db.transactionDao().clear(); db.transactionDao().upsertAll(list); add(list.size)
            }

            // ── 委託 → 公會木板 ──
            root.arr("commissions")?.let { arr ->
                val list = arr.objs().mapNotNull { o ->
                    val id = o.str("id") ?: return@mapNotNull null
                    val stage = when (o.str("stage")) {
                        "已交稿", "完成", "結案" -> BountyStage.DELIVERED
                        "草稿", "線稿", "上色", "完稿" -> BountyStage.DRAWING
                        else -> if (o.bool("depositPaid") == true) BountyStage.DEPOSIT else BountyStage.ACCEPTED
                    }
                    BountyEntity(
                        id = id, title = o.str("title") ?: "委託", client = o.str("client") ?: "", kind = "commission",
                        priceTwd = o.long("priceTWD") ?: 0L, depositTwd = o.long("depositTWD") ?: 0L,
                        depositPaid = o.bool("depositPaid") ?: false, finalPaid = o.bool("finalPaid") ?: false,
                        stage = stage, due = o.str("due") ?: "", accountId = "acc_hotel", note = o.str("note") ?: "", updatedAt = now,
                    )
                }
                db.bountyDao().upsertAll(list); add(list.size)
            }

            // ── Tulpa ──
            root.arr("tulpas")?.let { arr ->
                val list = arr.objs().mapNotNull { o ->
                    val id = o.str("id") ?: return@mapNotNull null
                    TulpaEntity(
                        id, o.str("name") ?: "夥伴", o.str("appearance") ?: "", o.str("personality") ?: "", o.str("voice") ?: "",
                        o.str("likes") ?: "", o.str("color") ?: "#81F1F7", "", o.int("intimacy") ?: 0, o.str("birthDate") ?: "", o.str("note") ?: "", now,
                    )
                }
                db.tulpaDao().upsertAll(list); add(list.size)
            }

            // ── OC 靈感 ──
            root.arr("ocIdeas")?.let { arr ->
                val list = arr.objs().mapNotNull { o ->
                    val id = o.str("id") ?: return@mapNotNull null
                    val extra = listOfNotNull(o.str("species"), o.str("hair"), o.str("contrast"), o.str("accessory"), o.str("note")).filter { it.isNotBlank() }
                    OcIdeaEntity(id, o.str("title") ?: "OC 靈感", "stage1", extra.joinToString("／"), o.bool("fav") ?: false, o.str("at") ?: now, now)
                }
                db.ocIdeaDao().upsertAll(list); add(list.size)
            }

            // ── 水晶 ──
            root.arr("crystals")?.let { arr ->
                val list = arr.objs().mapNotNull { o ->
                    val id = o.str("id") ?: return@mapNotNull null
                    CrystalEntity(id, o.str("name") ?: "水晶", o.str("meaning") ?: "", o.str("color") ?: "#EAF4F8", o.str("size") ?: "", o.str("note") ?: "", o.str("acquiredAt") ?: "", 30, "", now)
                }
                db.crystalDao().upsertAll(list); add(list.size)
            }

            // ── 現實覆寫 ──
            root.arr("realityDomains")?.let { arr ->
                val list = arr.objs().mapIndexedNotNull { i, o ->
                    val id = o.str("id") ?: return@mapIndexedNotNull null
                    RealityDomainEntity(id, o.str("name") ?: "分類", o.str("icon") ?: "sparkle", o.str("color") ?: "#0CC6B8", i, now)
                }
                db.realityDomainDao().upsertAll(list); add(list.size)
            }
            root.arr("realityOverrides")?.let { arr ->
                val list = arr.objs().mapIndexedNotNull { i, o ->
                    val id = o.str("id") ?: return@mapIndexedNotNull null
                    val curV = o.dbl("currentValue") ?: 0.0
                    RealityOverrideEntity(
                        id = id, domainId = o.str("domainId") ?: "d_look", label = o.str("label") ?: "參數", unit = o.str("unit") ?: "%",
                        min = o.dbl("min") ?: 0.0, max = o.dbl("max") ?: 100.0, step = o.dbl("step") ?: 1.0,
                        baseline = curV, current = curV, target = o.dbl("targetValue") ?: 100.0,
                        story3d = o.str("oldStory3D") ?: "", story4d = o.str("assumed4D") ?: "", affirmation = o.str("affirmation") ?: "",
                        showSide = o.str("view") ?: "4D", sortOrder = 100 + i, updatedAt = now,
                    )
                }
                db.realityOverrideDao().upsertAll(list); add(list.size)
            }

            // ── 肯定語資料夾 ──
            root.arr("affirmationFolders")?.let { arr ->
                var n = 0
                arr.objs().forEachIndexed { i, f ->
                    val fid = f.str("id") ?: return@forEachIndexed
                    db.affirmationFolderDao().upsert(AffirmationFolderEntity(fid, f.str("name") ?: "肯定語", "sparkle", f.str("color") ?: "#FDC0C7", true, 10 + i, now))
                    f.arr("items")?.objs()?.forEach { a ->
                        val aid = a.str("id") ?: return@forEach
                        db.affirmationDao().upsert(AffirmationEntity(aid, fid, a.str("text") ?: "", a.bool("fav") ?: false, updatedAt = now))
                        n++
                    }
                }
                add(n)
            }

            // ── 碎片、技能（以 id 對應，覆蓋數量與等級） ──
            root.arr("fragments")?.let { arr ->
                var n = 0
                arr.objs().forEach { o ->
                    val id = o.str("id") ?: return@forEach
                    val existing = db.fragmentDao().getById(id)
                    db.fragmentDao().upsert(
                        (existing ?: FragmentEntity(id, o.str("name") ?: "碎片")).copy(count = o.int("count") ?: existing?.count ?: 0, updatedAt = now),
                    )
                    n++
                }
                add(n)
            }
            root.arr("lifeSkills")?.let { arr ->
                var n = 0
                arr.objs().forEach { o ->
                    val id = o.str("id") ?: return@forEach
                    val s = db.lifeSkillDao().getById(id) ?: return@forEach
                    db.lifeSkillDao().upsert(s.copy(level = o.int("level") ?: s.level, exp = o.int("exp") ?: s.exp, updatedAt = now))
                    n++
                }
                add(n)
            }

            // ── 永久集章 ──
            stamp?.arr("days")?.strings()?.let { days ->
                days.filter { it.length >= 10 }.forEach { d -> db.loginStampDao().upsert(LoginStampEntity(d.take(10), now)) }
                add(days.size)
            }

            // ── 信件 ──
            root.obj("mailbox")?.arr("letters")?.let { arr ->
                val list = arr.objs().mapNotNull { o ->
                    val id = o.str("id") ?: return@mapNotNull null
                    MailLetterEntity(
                        id, o.str("npcId") ?: "", o.str("fromName") ?: "", o.str("kind") ?: "letter", o.str("subject") ?: "來信",
                        o.str("body") ?: "", o.str("at") ?: now, o.bool("read") ?: false, o.str("reply") ?: "", now,
                    )
                }
                db.mailLetterDao().upsertAll(list); add(list.size)
            }

            // ── 心情與私密日記 ──
            root.arr("moodLogs")?.let { arr ->
                var n = 0
                arr.objs().forEach { o ->
                    val date = o.str("date") ?: o.str("at")?.take(10) ?: return@forEach
                    val sticker = when (o.str("weather")) { "rain" -> "rain"; "cloud" -> "cloudy"; "storm" -> "storm"; "moon" -> "moon"; else -> "sunny" }
                    db.moodStickerDao().upsert(MoodStickerEntity(date, sticker, o.str("note") ?: "", now))
                    val note = o.str("note") ?: ""
                    if (note.isNotBlank()) {
                        db.journalDao().upsert(JournalEntity(o.str("id") ?: TimeUtil.newId("jn"), o.str("at") ?: now, o.str("state") ?: "平穩", 3, "neutral", note, "", now))
                    }
                    n++
                }
                add(n)
            }
            root.arr("privateDiary")?.let { arr ->
                val list = arr.objs().mapNotNull { o ->
                    val id = o.str("id") ?: return@mapNotNull null
                    val title = o.str("title") ?: ""
                    val body = o.str("body") ?: ""
                    JournalEntity(id, o.str("at") ?: now, o.str("mood") ?: "平穩", 3, "neutral", if (title.isBlank()) body else "$title\n$body", "", now)
                }
                db.journalDao().upsertAll(list); add(list.size)
            }

            // ── 日曆 ──
            root.arr("calendarEvents")?.let { arr ->
                val list = arr.objs().mapNotNull { o ->
                    val id = o.str("id") ?: return@mapNotNull null
                    val repeatDays = when (o.str("repeat")) {
                        "daily" -> 1
                        "weekly" -> 7
                        "monthly" -> 30
                        "yearly" -> 365
                        "custom" -> o.int("repeatN") ?: 0
                        else -> 0
                    }
                    CalendarEventEntity(
                        id, o.str("title") ?: "事件", if (o.str("categoryId") == "cc_pet") "pet" else "custom", o.str("date") ?: TimeUtil.todayKey(),
                        o.str("start") ?: "", repeatDays, "", true, "", o.str("note") ?: "", "#0CC6B8", now,
                    )
                }
                db.calendarEventDao().upsertAll(list); add(list.size)
            }
        }
        return ImportReport("stage1", tables, rows, skipped)
    }

    private fun mark(n: Int) { tables++; rows += n }
    private fun add(n: Int) = mark(n)

    // ── 寬鬆 JSON 存取 ──
    private fun JsonObject.obj(k: String): JsonObject? = this[k] as? JsonObject
    private fun JsonObject.arr(k: String): JsonArray? = this[k] as? JsonArray
    private fun JsonObject.prim(k: String): JsonPrimitive? = this[k] as? JsonPrimitive
    private fun JsonObject.str(k: String): String? = prim(k)?.let { if (it.isString) it.content else it.content.takeIf { c -> c != "null" } }
    private fun JsonObject.int(k: String): Int? = prim(k)?.let { it.intOrNull ?: it.doubleOrNull?.toInt() ?: it.content.toIntOrNull() }
    private fun JsonObject.long(k: String): Long? = prim(k)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() ?: it.content.toLongOrNull() }
    private fun JsonObject.dbl(k: String): Double? = prim(k)?.let { it.doubleOrNull ?: it.content.toDoubleOrNull() }
    private fun JsonObject.bool(k: String): Boolean? = prim(k)?.booleanOrNull
    private fun JsonArray.objs(): List<JsonObject> = mapNotNull { it as? JsonObject }
    private fun JsonArray.strings(): List<String> = mapNotNull { (it as? JsonPrimitive)?.content }
}
