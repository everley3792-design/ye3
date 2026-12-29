// File: app/src/main/java/app/everley/lifaos/data/repository/RepoMove17.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.CalendarEventEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil

/** 毛孩誰照顧：貓和狗由家人，兔子是我。收起來的都記在這一筆，隨時可以拿回來。 */
object Mine17 {
    const val ID = "next17"
    private val OTHER = Regex("貓|狗|犬|喵|汪"); private val BUN = Regex("兔|Momo|Lingo", RegexOption.IGNORE_CASE)
    fun others(title: String): Boolean = OTHER.containsMatchIn(title) && !BUN.containsMatchIn(title)
    fun hides(r: RecordEntity?): Boolean = r?.d("pets") != "all"
    /** 每天要做的，寫成兔子的版本；你改過名字的不動 */
    val chores = listOf("ch_water" to ("換水" to "兔子換水"), "ch_food" to ("倒飼料" to "牧草補到滿"), "ch_hay" to ("補提摩西草、看兔兔" to "看食慾：有沒有在吃"), "ch_look" to ("每一隻都看一眼" to "看便便：量和大小正不正常"))
    val fresh = listOf(Triple("ch_tray", "清兔便盆", "broom"), Triple("ch_green", "晚上的葉菜", "leaf"))
}

/** 還在輪到我做的家事 */
fun List<RecordEntity>.mineChores(): List<RecordEntity> = filter { it.tag == "chore" && it.state != "off" }.sortedBy { it.sortOrder }

/** 升到 17.1：貓狗的事收起來，兔子的清單補齊。做過一次就不再做。 */
suspend fun LifaRepository.moveTo17(): Unit = db.withTransaction {
    val dao = db.recordDao(); val now = TimeUtil.nowIso(); val mark = dao.getById(Mine17.ID) ?: RecordEntity(Mine17.ID, "meta", at = now)
    if (mark.d("v") == "1") return@withTransaction
    dao.upsert(mark.with("v" to "1", "pets" to "bun").copy(updatedAt = now)); petsMine(true)
    Mine17.chores.forEach { (id, t) -> dao.getById(id)?.takeIf { it.title == t.first }?.let { dao.upsert(it.copy(title = t.second, updatedAt = now)) } }
    val n = dao.getKind(Rec.PETREC).count { it.tag == "chore" }
    Mine17.fresh.forEachIndexed { i, (id, t, ic) -> if (dao.getById(id) == null) dao.upsert(RecordEntity(id, Rec.PETREC, t, tag = "chore", sortOrder = n + 1 + i, updatedAt = now, data = mapOf("icon" to ic))) }
    if (dao.getById(Ry.ID) == null) dao.upsert(RecordEntity(Ry.ID, "meta", at = now, updatedAt = now, data = mapOf("stage" to "1", "since" to TimeUtil.todayKey(), "on" to "1")))
}

/** 只留我的（true）或全部拿回來（false）。行程不刪，只是停在昨天；拿回來時照原本的繼續。 */
suspend fun LifaRepository.petsMine(only: Boolean) = db.withTransaction {
    val dao = db.recordDao(); val now = TimeUtil.nowIso(); var mark = dao.getById(Mine17.ID) ?: RecordEntity(Mine17.ID, "meta", at = now); val y = TimeUtil.today().minusDays(1).toString()
    if (only) {
        val pets = db.petDao().getAll().associateBy { it.id }
        fun other(e: CalendarEventEntity) = pets[e.petId]?.let { it.species != "rabbit" } ?: Mine17.others(e.title)
        db.calendarEventDao().getAll().filter { (it.kind == "pet" || it.kind == "care") && it.repeatDays != 0 && other(it) && (it.repeatUntil.isBlank() || it.repeatUntil > y) }.forEach { e -> mark = mark.with("ev:${e.id}" to e.repeatUntil.ifBlank { "-" }); db.calendarEventDao().upsert(e.copy(repeatUntil = y, updatedAt = now)) }
        dao.getKind(Rec.PETREC).filter { it.tag == "chore" && it.state != "off" && Mine17.others(it.title) }.forEach { dao.upsert(it.copy(state = "off", updatedAt = now)) }
    } else {
        mark.data.filterKeys { it.startsWith("ev:") }.forEach { (k, v) -> if (v.isNotBlank()) db.calendarEventDao().getById(k.removePrefix("ev:"))?.let { db.calendarEventDao().upsert(it.copy(repeatUntil = if (v == "-") "" else v, updatedAt = now)) }; mark = mark.with(k to "") }
        dao.getKind(Rec.PETREC).filter { it.tag == "chore" && it.state == "off" }.forEach { dao.upsert(it.copy(state = "", updatedAt = now)) }
    }
    dao.upsert(mark.with("pets" to if (only) "bun" else "all").copy(updatedAt = now))
}

/** 記一餐：幾點、手邊是什麼、有哪幾樣。一天幾餐都可以記，不算熱量。 */
suspend fun LifaRepository.mealAdd(title: String, parts: Collection<String>, now: String = TimeUtil.nowIso(), fullness: String = "", cost: Long? = null): Gain = db.withTransaction {
    val dao = db.recordDao(); val first = dao.getKind(MEAL).none { TimeUtil.dateOf(it.at) == TimeUtil.dateOf(now) }
    dao.upsert(RecordEntity(TimeUtil.newId("ml"), MEAL, title, tag = parts.distinct().joinToString(","), at = now, updatedAt = now, data = mapOf("fullness" to fullness, "cost" to (cost?.coerceAtLeast(0)?.toString() ?: ""))))
    if (first) practiceSkill("sk_body", 4) else Gain()
}
const val MEAL = "meal"
