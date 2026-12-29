// File: app/src/main/java/app/everley/lifaos/data/repository/RepoStudio.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.content.StudioClock
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.ceil

/** 工作室的紀錄：工作日、發售、出價、貼文數據、檢討。商品沿用「設計」App 的每一隻。 */
object St {
    const val SET = "st_set"        // 目標與習慣（data：goal save hourly fee fixed hours …）
    const val DAY = "st_day"        // 一個工作日（num 分鐘，num2 真的在畫的分鐘，data：mode start stop k1..k3 next）
    const val LAUNCH = "st_launch"  // 一次發售（at 開標、until 結標、refId 哪一批，tag tw 或 west，state）
    const val BID = "st_bid"        // 出價（refId 哪一隻，title 誰，num 多少）
    const val POST = "st_post"      // 貼文數據（tag 平台，num 觸及，num2 詢問，data：kind likes bids sold）
    const val REVIEW = "st_review"  // 週檢討、月檢討
    fun set(l: List<RecordEntity>): RecordEntity = l.firstOrNull { it.id == SET } ?: RecordEntity(SET, SET)
    fun n(r: RecordEntity, k: String, d: Double): Double = r.d(k).toDoubleOrNull() ?: d

    /** 營收試算：張數、成交率、均價、委託、手續費、固定成本 → 實收、淨利、時薪 */
    class Plan(val made: Int, val rate: Double, val price: Double, val jobs: Int, val jobPrice: Double, val fee: Double, val fixed: Double, val hours: Double, val jobHours: Double) {
        val sold: Double get() = made * rate
        val gross: Double get() = sold * price + jobs * jobPrice
        val got: Double get() = gross * (1 - fee)
        val net: Double get() = got - fixed
        val time: Double get() = made * hours + jobs * jobHours
        val hourly: Double get() = if (time > 0) net / time else 0.0
        /** 想拿到 [goal]，每張平均要賣多少 */
        fun need(goal: Double): Double? { val left = goal + fixed - jobs * jobPrice * (1 - fee); return if (sold <= 0) null else (left / (1 - fee) / sold).coerceAtLeast(0.0) }
        /** 打平要賣幾件 */
        fun even(): Int? = (price * (1 - fee)).let { if (it <= 0) null else ceil(fixed / it).toInt() }
    }

    /** 一筆錢進來怎麼分：先保生活費，再營運、儲蓄、預備金、自由。金額都是整數，加起來剛好 */
    class Split(val live: Long, val run: Long, val save: Long, val fund: Long, val free: Long)
    fun split(income: Long, need: Long, save: Long, fundGoal: Long, fundNow: Long): Split {
        val run = (income * 7 / 100).coerceAtMost(3000); var left = income - run; val live = minOf(left, need); left -= live; val s = minOf(left, save); left -= s
        val f = if (fundNow < fundGoal) minOf(left * 6 / 10, fundGoal - fundNow) else 0; return Split(live, run, s, f, left - f)
    }

    /** 三種模式的今天：三件事就好 */
    enum class Mode(val key: String, val zh: String, val icon: String, val color: String, val say: String) {
        LOW("low", "低電量", "bed", "#8B9DF2", "只留一件最小的事，晚課剩一節。"),
        OK("ok", "平常", "sun", "#77C35B", "照原本的份量。"),
        HIGH("high", "電量很滿", "bolt", "#F5A44C", "照原本的份量就停。點子先寫下來，明天再看。")
    }
    fun mode(e: EnergyMode): Mode = when (e.name) { "LOW" -> Mode.LOW; "SURGE" -> Mode.HIGH; else -> Mode.OK }
    /** 週一到週五各有重心 */
    val focus = app.everley.lifaos.data.content.Office.week.map { it.zh to it.say }
    fun focus(d: LocalDate): Pair<String, String>? = focus.getOrNull(d.dayOfWeek.value - 1)

    class Step(val at: LocalDateTime, val zh: String, val icon: String)
    /** 發售前後的每一步；從開標那天倒推 */
    fun steps(open: LocalDateTime, close: LocalDateTime): List<Step> = listOf(
        Step(open.minusDays(8).with(LocalTime.of(12, 30)), "發剪影預告", "image"), Step(open.minusDays(6).with(LocalTime.of(12, 30)), "發製作過程", "brush"),
        Step(open.minusDays(1).with(LocalTime.of(12, 30)), "全部公開：編號、起標價、規則", "scroll"), Step(open, "開標", "flag"), Step(close.minusHours(3), "整理目前出價，發結標提醒", "list"),
        Step(close, "結標", "timer"), Step(close.plusDays(1).with(LocalTime.of(9, 30)), "通知付款、交件、感謝文", "mail"), Step(close.plusDays(7).with(LocalTime.of(12, 30)), "沒賣出的改固定價或拆配件", "refresh"),
    ).sortedBy { it.at }

    fun iso(s: String): LocalDateTime? = runCatching { LocalDateTime.parse(s) }.getOrNull() ?: TimeUtil.parse(s)?.atZone(TimeUtil.zone)?.toLocalDateTime()
    /** 下一個適合開標的週四下午三點（上架日），至少留八天預告。起標後 24 小時結標，剛好是週五收帳日 */
    fun nextOpen(from: LocalDate): LocalDateTime { var d = from.plusDays(9); while (d.dayOfWeek.value != 4) d = d.plusDays(1); return d.atTime(15, 0) }
    const val HOURS = 24L
}

/** 發售的步驟、今天的開工，排進「今天」。 */
suspend fun LifaRepository.studioToday(d: LocalDate): List<DayItem> {
    if (!Joins.on("studio_today")) return emptyList()
    val dao = db.recordDao(); val out = ArrayList<DayItem>()
    dao.getKind(St.LAUNCH).filter { it.state != "over" }.forEach { l ->
        val a = St.iso(l.at) ?: return@forEach; val b = St.iso(l.until) ?: return@forEach
        St.steps(a, b).forEachIndexed { i, s -> if (s.at.toLocalDate() == d) out += DayItem("sl:${l.id}:$i", DayKind.STUDIO, "${l.id}#$i", s.icon, "${s.zh}：${l.title}", at = s.at.toLocalTime(), done = l.d("s$i") == "1", act = if (l.d("s$i") == "1") "" else "看看", route = "atelier/launch") }
    }
    out += sellToday(dao.getKind(Rec.DESIGN), d); out += workToday(d)
    return out
}

suspend fun LifaRepository.stSet(vararg p: Pair<String, String>) { val dao = db.recordDao(); val r = dao.getById(St.SET) ?: RecordEntity(St.SET, St.SET); dao.upsert(r.with(*p).copy(updatedAt = TimeUtil.nowIso())) }

/** 開工、收工。收工時算出今天多久；忘了按的，最多算十小時。 */
suspend fun LifaRepository.stDay(d: LocalDate = TimeUtil.today()): RecordEntity = db.recordDao().getById("std_$d") ?: RecordEntity("std_$d", St.DAY, at = TimeUtil.nowIso())
suspend fun LifaRepository.stStart(mode: String):Boolean = db.withTransaction { val dao=db.recordDao(); val r=stDay(); if(dao.getKind(St.DAY).any{it.d("on").isNotBlank()}) return@withTransaction false; val now=TimeUtil.nowIso(); dao.upsert(r.with("mode" to mode, "start" to r.d("start").ifBlank { now }, "on" to now, "stop" to "").copy(updatedAt = now)); true }
suspend fun LifaRepository.stStop(next: String): Double = db.withTransaction {
    val now = java.time.Instant.now(); val r = stDay(); if(r.d("on").isBlank())return@withTransaction r.num; val min = r.num + (TimeUtil.parse(r.d("on"))?.let { StudioClock.elapsedMillis(it.toEpochMilli(),now.toEpochMilli()) } ?: 0.0)
    val draw = db.recordDao().getKind("worklog").filter { it.at.startsWith(TimeUtil.todayKey()) }.sumOf { it.num }
    db.recordDao().upsert(r.with("on" to "", "stop" to TimeUtil.nowIso(), "next" to next).copy(num = min, num2 = draw, updatedAt = TimeUtil.nowIso())); min
}
/** Close a previous-day clock with user-confirmed duration, never elapsed wall-clock guess. */
suspend fun LifaRepository.stRecover(id:String, minutes:Int):Boolean = db.withTransaction { val dao=db.recordDao();val r=dao.getById(id)?:return@withTransaction false; if(r.kind!=St.DAY||r.id=="std_${TimeUtil.today()}"||r.d("on").isBlank())return@withTransaction false; val now=TimeUtil.nowIso();dao.upsert(r.with("on" to "", "stop" to now,"recovered" to "1").copy(num=StudioClock.addConfirmed(r.num,minutes),updatedAt=now));true }

/** 這段時間的數字，給檢討用 */
class StSum(val hours: Double, val draw: Double, val made: Int, val sold: Int, val listed: Int, val income: Double, val posts: Int, val asks: Int, val bidders: Int, val lessons: Int, val days: Int, val byPlace: Map<String, Double>)
suspend fun LifaRepository.stSum(from: LocalDate, to: LocalDate): StSum {
    val dao = db.recordDao(); fun inn(s: String) = TimeUtil.dateOf(s)?.let { it in from..to } == true
    val days = dao.getKind(St.DAY).filter { inn(it.at) }; val ds = dao.getKind(Rec.DESIGN); val sold = ds.filter { it.state == "賣出" && inn(it.d("soldAt").ifBlank { it.updatedAt.ifBlank { it.at } }) }; val posts = dao.getKind(St.POST).filter { inn(it.at) }
    val jobs = db.bountyDao().getAll().filter { it.real && it.sealedAt.isNotBlank() && inn(it.sealedAt) }
    val place = (sold.map { it.d("pay").ifBlank { "其他" } to app.everley.lifaos.data.content.Adopt.total(it) } + jobs.map { it.platform.ifBlank { "其他" } to it.priceTwd.toDouble() }).groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }
    return StSum(days.sumOf { it.num } / 60, dao.getKind("worklog").filter { inn(it.at) }.sumOf { it.num } / 60, ds.count { it.state in setOf("上架", "保留", "賣出") && inn(it.updatedAt.ifBlank { it.at }) } + jobs.size, sold.size + jobs.size, ds.count { it.state == "上架" }, sold.sumOf { app.everley.lifaos.data.content.Adopt.total(it) } + jobs.sumOf { it.priceTwd },
        posts.size, posts.sumOf { it.num2 }.toInt(), dao.getKind(St.BID).filter { inn(it.at) }.map { it.title }.distinct().size, dao.getKind(Ac.LESSON).count { it.state == "done" && inn(it.at) }, days.size, place)
}
