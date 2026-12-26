// File: app/src/main/java/app/everley/lifaos/data/repository/RepoDrawers.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

/** 人生管理的四個抽屜：清單、固定的事、重要的東西、大目標，和朋友的生日。 */
object Drawers {
    const val PAPER_AHEAD = 30L
    const val BDAY_AHEAD = 3L
    const val MAX_GOALS = 3

    private fun date(s: String): LocalDate? = runCatching { LocalDate.parse(s) }.getOrNull()

    // ── 固定的事：data 的 every 是每幾天、mday 是每月幾號（二選一）、next 是下一次；沒做就一直是同一件，不會越積越多 ──
    fun next(r: RecordEntity): LocalDate? = date(r.d("next"))
    fun due(r: RecordEntity, day: LocalDate): Boolean = r.state != "off" && next(r)?.isAfter(day) == false
    fun after(r: RecordEntity, day: LocalDate): LocalDate {
        val m = r.d("mday").toIntOrNull() ?: 0
        if (m > 0) { val n = day.withDayOfMonth(1).plusMonths(1); return n.withDayOfMonth(m.coerceAtMost(n.lengthOfMonth())) }
        return day.plusDays((r.d("every").toLongOrNull() ?: 7L).coerceAtLeast(1))
    }
    fun rhythm(r: RecordEntity): String {
        val m = r.d("mday").toIntOrNull() ?: 0; val e = r.d("every").toIntOrNull() ?: 7
        return if (m > 0) "每月 $m 號" else when (e) { 1 -> "每天"; 7 -> "每週"; 14 -> "每兩週"; 30 -> "每個月"; 90 -> "每三個月"; 180 -> "每半年"; 365 -> "每年"; else -> "每 $e 天" }
    }

    // ── 重要的東西：data 的 until 是到期那天 ──
    fun left(r: RecordEntity, today: LocalDate): Long? = date(r.d("until"))?.let { TimeUtil.daysBetween(today, it) }

    /** 「3/14」「3月14日」「1998-03-14」都看得懂；看不懂就是 null。 */
    fun birthday(s: String, today: LocalDate): LocalDate? {
        val n = Regex("\\d+").findAll(s).map { it.value.toInt() }.toList().let { if (it.size >= 3 && it[0] > 31) it.drop(1) else it }
        val m = n.getOrNull(0) ?: return null; val d = n.getOrNull(1) ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        fun on(y: Int): LocalDate { val first = LocalDate.of(y, m, 1); return first.withDayOfMonth(d.coerceAtMost(first.lengthOfMonth())) }
        return on(today.year).let { if (it.isBefore(today)) on(today.year + 1) else it }
    }

    /** 排進「今天」的那幾件。 */
    fun today(l: List<RecordEntity>, now: LocalDate, night: LocalDate): List<DayItem> {
        val out = ArrayList<DayItem>()
        l.filter { it.kind == Rec.ROUTINE }.forEach { r ->
            if (r.d("last") == night.toString()) out += DayItem("rt:${r.id}", DayKind.ROUTINE, r.id, r.tag.ifBlank { "refresh" }, r.title, rhythm(r), done = true, route = "lists/fixed")
            else if (due(r, night)) out += DayItem("rt:${r.id}", DayKind.ROUTINE, r.id, r.tag.ifBlank { "refresh" }, r.title, rhythm(r), route = "lists/fixed")
        }
        l.filter { it.kind == Rec.GOAL && it.state != "done" && it.state != "off" }.forEach { g ->
            if (g.d("step").isNotBlank()) out += DayItem("gl:${g.id}", DayKind.GOAL, g.id, g.tag.ifBlank { "target" }, g.d("step"), "往「${g.title}」的一小步", route = "goals")
        }
        // 內容放在鎖後面，這裡只說有一份快到期，不寫是什麼
        val papers = l.filter { it.kind == Rec.PAPER }.mapNotNull { left(it, now) }.filter { it <= PAPER_AHEAD && it >= -7 }
        if (papers.isNotEmpty()) out += DayItem("pp", DayKind.PAPER, "", "passport", if (papers.size == 1) "有一份重要的東西快到期" else "有 ${papers.size} 份重要的東西快到期", papers.min().let { if (it < 0) "過了 ${-it} 天" else if (it == 0L) "就是今天" else "最近的還有 $it 天" }, act = "看看", route = "papers")
        l.filter { it.kind == Rec.FRIEND }.forEach { f ->
            val d = birthday(f.d("bday"), now) ?: return@forEach
            val n = TimeUtil.daysBetween(now, d)
            if (n <= BDAY_AHEAD) out += DayItem("bd-${f.id}", DayKind.BDAY, f.id, "cake", "${f.title}的生日", if (n == 0L) "就是今天，傳一句也很好" else if (n == 1L) "明天" else "還有 $n 天", act = "看看", route = "people/friends")
        }
        return out
    }
}

/** 做完一件固定的事：下一次從今天開始算。再按一次是取消。 */
suspend fun LifaRepository.routineDone(id: String): Gain? = db.withTransaction {
    val r = db.recordDao().getById(id) ?: return@withTransaction null
    val night = TimeUtil.nightDay(); val now = TimeUtil.nowIso()
    if (r.d("last") == night.toString()) { db.recordDao().upsert(r.with("last" to r.d("was"), "next" to night.toString()).copy(updatedAt = now)); return@withTransaction null }
    db.recordDao().upsert(r.with("was" to r.d("last"), "last" to night.toString(), "next" to Drawers.after(r, night).toString(), "times" to "${(r.d("times").toIntOrNull() ?: 0) + 1}").copy(updatedAt = now))
    val g = Gain()
    storePlayer(stamp(award(loadPlayer(), loadRules(), 60, 0, g, raw = true), g).bump("routinesDone"))
    skillGain("sk_home", 6, r.title, g)
    g
}

/** 一小步做完了：收進走過的路，換下一步。 */
suspend fun LifaRepository.goalStep(id: String): Gain? = db.withTransaction {
    val r = db.recordDao().getById(id) ?: return@withTransaction null
    val s = r.d("step").ifBlank { return@withTransaction null }
    val now = TimeUtil.nowIso()
    db.recordDao().upsert(RecordEntity(TimeUtil.newId("gs"), Rec.GOALSTEP, title = s, refId = id, at = now, updatedAt = now))
    // 先排好的下一步自己補上來
    val queue = r.d("queue").lines().filter { it.isNotBlank() }
    db.recordDao().upsert(r.with("step" to queue.firstOrNull().orEmpty(), "queue" to queue.drop(1).joinToString("\n")).copy(updatedAt = now))
    val g = Gain()
    storePlayer(stamp(award(loadPlayer(), loadRules(), 120, 0, g, raw = true), g).bump("goalSteps"))
    skillGain("sk_manifest", 12, r.title, g)
    g
}

/** 清單用完：勾勾清掉，東西留著下次再用。 */
suspend fun LifaRepository.listReset(id: String) = db.withTransaction {
    db.recordDao().getKind(Rec.LISTITEM).filter { it.refId == id && it.state == "on" }.forEach { db.recordDao().upsert(it.copy(state = "", updatedAt = TimeUtil.nowIso())) }
}

/** 買菜清單的 id；飼料快沒了、冰箱用完的東西會自己放進來。 */
const val LIST_FOOD = "list_food"

suspend fun LifaRepository.listAdd(listId: String, text: String, from: String = "") = db.withTransaction {
    val t = text.trim().take(40)
    if (t.isBlank()) return@withTransaction
    val l = db.recordDao().getKind(Rec.LISTITEM).filter { it.refId == listId }
    val same = l.firstOrNull { it.title == t }
    val now = TimeUtil.nowIso()
    if (same != null) { if (same.state == "on") db.recordDao().upsert(same.copy(state = "", updatedAt = now)); return@withTransaction }
    if (listId == LIST_FOOD && db.recordDao().getById(LIST_FOOD) == null) db.recordDao().upsert(RecordEntity(LIST_FOOD, Rec.LIST, title = "買菜", tag = "basket", at = now))
    db.recordDao().upsert(RecordEntity(TimeUtil.newId("li"), Rec.LISTITEM, title = t, refId = listId, tag = from, sortOrder = (l.maxOfOrNull { it.sortOrder } ?: 0) + 1, at = now, updatedAt = now))
}

/** 飼料剩五天以內的，先放進買菜清單；同一包只放一次。 */
suspend fun LifaRepository.listScan() {
    val have = db.recordDao().getKind(Rec.LISTITEM).filter { it.refId == LIST_FOOD }.map { it.title }.toSet()
    db.recordDao().getKind(Rec.FEED).filter { (feedDays(it) ?: 99) <= 5 && it.title !in have }.forEach { listAdd(LIST_FOOD, it.title, "feed") }
}
