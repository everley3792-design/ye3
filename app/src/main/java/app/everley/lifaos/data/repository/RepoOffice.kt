// File: app/src/main/java/app/everley/lifaos/data/repository/RepoOffice.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.content.Office
import app.everley.lifaos.data.local.entity.BountyEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** 公司的紀錄。 */
object Of {
    const val DOC = "of_doc"      // id doc_key：body 改過的內容，data：en
    const val RUN = "of_run"      // 照著勾的流程，id run_key_日期：data c0 c1…
    const val STEP = "of_step"    // 一件案子的六步，id os_案子：data：s0…完成時間、m0…幾分鐘、on 正在哪一步、at 開始時間、wait 1 是候補、ok1 縮圖 ok2 草稿 ok3 完稿
    const val ASSET = "of_asset"  // 素材：title、images、tag 類型、body 來源、data：use free ask no
    const val FILE = "of_file"    // 檔案室：refId 作品，data：where ver to licence
    const val PAY = "of_pay"      // 薪資單，id pay_2027-01：num 收入，data：run live save fund free
    const val QUARTER = "of_q"    // 一季計畫，id q_2027-1：data：t0..t2 主題、n0..n2 幾隻、a0..a2 三句感想
    const val OFF = "dayoff"      // 特休、病假，id off_日期：tag vac sick
    const val DESK = "of_desk"    // 桌上擺了什麼、最高的職稱、工作室名字、一句話
    const val LIMIT = 3
    fun desk(l: List<RecordEntity>) = l.firstOrNull { it.id == DESK } ?: RecordEntity(DESK, DESK)
    fun step(l: List<RecordEntity>, id: String) = l.firstOrNull { it.id == "os_$id" } ?: RecordEntity("os_$id", STEP, refId = id)
    fun at(r: RecordEntity): Int = Office.steps.indices.firstOrNull { r.d("s$it").isBlank() } ?: Office.steps.size
    fun min(r: RecordEntity): Double = Office.steps.indices.sumOf { r.d("m$it").toDoubleOrNull() ?: 0.0 }

    /** 完成過幾件：交出去的委託加賣出的設計 */
    fun finished(jobs: List<BountyEntity>, ds: List<RecordEntity>): Int = jobs.count { it.real && it.sealedAt.isNotBlank() } + ds.count { it.state == "賣出" }
    /** 從開始畫到做好，每一件幾天 */
    fun cycles(jobs: List<BountyEntity>, ds: List<RecordEntity>): List<Int> {
        fun n(a: String, b: String): Int? { val x = TimeUtil.dateOf(a) ?: return null; val y = TimeUtil.dateOf(b) ?: return null; return ChronoUnit.DAYS.between(x, y).toInt().takeIf { it in 0..180 }?.plus(1) }
        return jobs.filter { it.real && it.sealedAt.isNotBlank() }.mapNotNull { n(it.acceptedAt, it.sealedAt) } + ds.filter { it.d("shelfAt").isNotBlank() }.mapNotNull { n(it.at, it.d("shelfAt")) }
    }
    /** 八成的案子在幾天內完成。紀錄不到四件就還不算 */
    fun p80(l: List<Int>): Int? = if (l.size < 4) null else l.sorted().let { it[(it.size * 8 / 10).coerceAtMost(it.lastIndex)] }
    fun mid(l: List<Int>): Int = if (l.size < 4) 7 else l.sorted()[l.size / 2]

    /** 正在做的最多三件，其他是候補。自己標成候補或先做的優先聽你的 */
    class Line(val doing: List<Case>, val waiting: List<Pair<Case, LocalDate>>)
    fun line(all: List<Case>, steps: List<RecordEntity>, cyc: List<Int>, d: LocalDate, limit: Int = LIMIT): Line {
        val work = all.filter { it.lane == Lane.LINE || it.lane == Lane.COLOR || it.lane == Lane.PAY1 && it.act == "開始畫" }
        fun w(c: Case) = step(steps, c.id).d("wait")
        val sorted = work.sortedWith(compareBy<Case> { when (w(it)) { "0" -> 0; "1" -> 3; else -> if (it.lane == Lane.COLOR) 1 else 2 } }.thenBy { it.due ?: LocalDate.MAX }.thenBy { it.since ?: LocalDate.MAX })
        val doing = sorted.filter { w(it) != "1" }.take(limit); val rest = sorted.filter { it !in doing }; val m = mid(cyc)
        return Line(doing, rest.mapIndexed { i, c -> c to workday(d, (m.toLong() * (i / limit + 1)).coerceAtLeast(1)) })
    }
    private fun workday(d: LocalDate, n: Long): LocalDate { var x = d.plusDays(n); while (x.dayOfWeek.value > 5) x = x.plusDays(1); return x }
    /** 停在同一格太久：平常的兩倍，最少五天 */
    fun stuck(c: Case, cyc: List<Int>, d: LocalDate): Int? { if (c.lane !in setOf(Lane.LINE, Lane.COLOR, Lane.QUOTE, Lane.ASK)) return null; val n = ChronoUnit.DAYS.between(c.since ?: return null, d).toInt(); return n.takeIf { it >= maxOf(5, mid(cyc)) } }

    /** 每個月最後一個工作天 */
    fun monthEnd(d: LocalDate): LocalDate { var x = d.withDayOfMonth(d.lengthOfMonth()); while (x.dayOfWeek.value > 5) x = x.minusDays(1); return x }
    fun quarter(d: LocalDate): Pair<LocalDate, LocalDate> { val a = LocalDate.of(d.year, (d.monthValue - 1) / 3 * 3 + 1, 1); return a to a.plusMonths(3).minusDays(1) }
    fun qid(d: LocalDate) = "q_${d.year}-${(d.monthValue - 1) / 3 + 1}"
    /** 請假幾天，交件日往後推幾個工作天 */
    fun shift(due: LocalDate, days: Int,mode:String=""): LocalDate { var x = due; var n = days; while (n > 0) { x = x.plusDays(1); if (app.everley.lifaos.data.content.DawnPlan.workday(x,mode)&&!app.everley.lifaos.data.content.DawnPlan.holiday(x,mode)) n-- }; return x }
    fun fill(t: String, price: String, name: String): String = t.replace("{價目}", price.lines().filter { it.isNotBlank() }.joinToString("\n") { l -> val a = l.split('｜', '|'); if (a.size > 1) "${a[0].trim()}　" + (a[1].trim().toLongOrNull()?.let { GameMath.formatNt(it) } ?: a[1].trim()) else l }).replace("{名}", name)
}

/** 六步裡的一步：開始計時、停下來、做完 */
suspend fun LifaRepository.stepTap(id: String, title: String, k: Int, done: Boolean) = db.withTransaction {
    val dao = db.recordDao(); val now = TimeUtil.nowIso(); var r = dao.getById("os_$id") ?: RecordEntity("os_$id", Of.STEP, title, refId = id, at = now)
    val on = r.d("on").toIntOrNull()
    if (on != null) { val m = (TimeUtil.parse(r.d("from"))?.let { java.time.Duration.between(it, java.time.Instant.now()).toMinutes().toDouble() } ?: 0.0).coerceIn(0.0, 600.0); r = r.with("m$on" to "${(r.d("m$on").toDoubleOrNull() ?: 0.0) + m}", "on" to "", "from" to "")
        if (m >= 1) dao.upsert(RecordEntity(TimeUtil.newId("wl"), "worklog", title, refId = id, num = m, at = now)) }
    r = if (done) r.with("s$k" to if (r.d("s$k").isBlank()) now else "") else if (on != k) r.with("on" to "$k", "from" to now) else r
    dao.upsert(r.copy(updatedAt = now))
}
suspend fun LifaRepository.stepSet(id: String, title: String, vararg p: Pair<String, String>) { val dao = db.recordDao(); val now = TimeUtil.nowIso(); dao.upsert((dao.getById("os_$id") ?: RecordEntity("os_$id", Of.STEP, title, refId = id, at = now)).with(*p).copy(updatedAt = now)) }

/** 晨會結束：三件事直接排進今天的時間軸 */
suspend fun LifaRepository.standup(d: LocalDate, k: List<String>) {
    val dao = db.recordDao(); val now = TimeUtil.nowIso(); val r = stDay(d); dao.upsert(r.with("meet" to now, "k1" to k.getOrElse(0) { "" }.trim(), "k2" to k.getOrElse(1) { "" }.trim(), "k3" to k.getOrElse(2) { "" }.trim()).copy(updatedAt = now))
    val slot = listOf("10:00", "13:00", "15:00"); val icon = listOf("brush", "palette", "flag")
    k.forEachIndexed { i, t -> val id = "meet_${d}_$i"; if (t.isBlank()) dao.deleteById(id) else { val old = dao.getById(id); dao.upsert((old ?: RecordEntity(id, Rec.TODO, at = now, sortOrder = -9 + i)).copy(title = t.trim().take(60), tag = icon.getOrElse(i) { "check" }, updatedAt = now).with("day" to "$d", "time" to old?.d("time").orEmpty().ifBlank { slot.getOrElse(i) { "" } })) } }
}
/** 今天做了什麼：收工日報自動填好 */
suspend fun LifaRepository.dayDone(d: LocalDate): List<String> {
    val dao = db.recordDao(); fun on(s: String): Boolean { return TimeUtil.dateOf(s) == d }
    val out = ArrayList<String>(); val r = stDay(d)
    (1..3).forEach { if (r.d("d$it") == "1" && r.d("k$it").isNotBlank()) out += r.d("k$it") }; out += dao.getKind(Rec.TODO).filter { it.id.startsWith("meet_${d}_") && it.state == "done" }.map { it.title }
    dao.getKind(Of.STEP).forEach { s -> Office.steps.forEachIndexed { i, (n, _) -> if (on(s.d("s$i"))) out += "${s.title.ifBlank { "一件" }}：$n" } }
    dao.getKind(Rec.DESIGN).filter { it.state == "賣出" && on(it.d("soldAt")) }.forEach { out += "賣出「${app.everley.lifaos.data.content.Adopt.name(it).ifBlank { it.title }}」" }; db.bountyDao().getAll().filter { it.real && on(it.sealedAt) }.forEach { out += "交件「${it.title}」" }
    dao.getKind(PLANPOST).filter { it.state == "done" && on(it.updatedAt) }.forEach { out += "發文「${it.title}」" }; return out.distinct()
}

/** 請假：排班空下來，交件日往後推，回傳改了哪些 */
class Moved(val job: BountyEntity, val from: LocalDate, val to: LocalDate)
suspend fun LifaRepository.leavePlan(from: LocalDate, days: Int): List<Moved> = db.bountyDao().getAll().filter { it.real && it.sealedAt.isBlank() }.mapNotNull { b -> val due = runCatching { LocalDate.parse(b.due.take(10)) }.getOrNull() ?: return@mapNotNull null; if (due < from) null else Moved(b, due, Of.shift(due, days,db.recordDao().getById(Ac.ME)?.d("rhythmMode").orEmpty())) }
suspend fun LifaRepository.leaveTake(from: LocalDate, days: Int, kind: String, move: List<Moved>) = db.withTransaction {
    val now = TimeUtil.nowIso(); var d = from; var n = days; val mode=db.recordDao().getById(Ac.ME)?.d("rhythmMode").orEmpty();while (n > 0) { if (app.everley.lifaos.data.content.DawnPlan.workday(d,mode)&&!app.everley.lifaos.data.content.DawnPlan.holiday(d,mode)) { db.recordDao().upsert(RecordEntity("off_$d", Of.OFF, if (kind == "sick") "病假" else "特休", tag = kind, at = now, updatedAt = now)); if (db.recordDao().getById("acs_$d") == null) db.recordDao().upsert(RecordEntity("acs_$d", Ac.SICK, tag = "leave", at = now, updatedAt = now)); n-- }; d = d.plusDays(1) }
    move.forEach { m -> db.bountyDao().upsert(m.job.copy(due = m.to.toString(), updatedAt = now)) }
}

/** 薪資單：這個月的收入分成公司留的、存的、可以花的 */
suspend fun LifaRepository.payslip(m: LocalDate): RecordEntity {
    val dao = db.recordDao(); val from = m.withDayOfMonth(1); val s = stSum(from, from.plusMonths(1).minusDays(1)); val set = St.set(dao.getKind(St.SET)); val x = St.split(Math.round(s.income), Math.round(St.n(set, "need", 12_000.0)), Math.round(St.n(set, "save", 3_000.0)), Math.round(St.n(set, "fundGoal", 36_000.0)), Math.round(St.n(set, "fundNow", 0.0)))
    val id = "pay_${from.toString().take(7)}"; val now = TimeUtil.nowIso(); val r = (dao.getById(id) ?: RecordEntity(id, Of.PAY, "${from.year} 年 ${from.monthValue} 月薪資單", at = now)).copy(num = s.income, num2 = s.hours, updatedAt = now).with("run" to "${x.run}", "live" to "${x.live}", "save" to "${x.save}", "fund" to "${x.fund}", "free" to "${x.free}", "sold" to "${s.sold}")
    dao.upsert(r); return r
}

/** 一張圖做成四種貼文，放進接下來的空位 */
suspend fun LifaRepository.fourPosts(name: String, from: LocalDate): Int {
    val dao = db.recordDao(); val now = TimeUtil.nowIso(); val have = dao.getKind(PLANPOST).mapNotNull { TimeUtil.dateOf(it.at) }.toHashSet(); var last = from; val show = from.plusDays(4)
    Office.four.forEach { f -> var d = maxOf(from.plusDays(f.gap.toLong()), last); while (d in have) d = d.plusDays(1); have += d; last = d.plusDays(1)
        fun t(s: String) = s.replace("{名}", name).replace("{日}", "${show.monthValue}/${show.dayOfMonth}")
        dao.upsert(RecordEntity(TimeUtil.newId("pp"), PLANPOST, t(f.title), t(f.body), tag = "Threads,Instagram", at = d.atTime(12, 30).atZone(TimeUtil.zone).toOffsetDateTime().toString(), updatedAt = now).with("kind" to f.kind)) }
    return Office.four.size
}

/** 每個部門今天要處理的那一件 */
class Desk1(val dept: Office.Dept, val todo: String, val n: Int, val route: String)
suspend fun LifaRepository.deptToday(d: LocalDate): List<Desk1> {
    val dao = db.recordDao(); val jobs = db.bountyDao().getAll(); val ds = dao.getKind(Rec.DESIGN); val la = dao.getKind(St.LAUNCH); val cases = Cases.of(jobs, ds, dao.getKind(Rec.COMMX), la, d); val steps = dao.getKind(Of.STEP); val cyc = Of.cycles(jobs, ds); val line = Of.line(cases, steps, cyc, d)
    return Office.depts.map { x -> when (x.id) {
        "plan" -> { val q = dao.getById(Of.qid(d)); val i = (d.monthValue - 1) % 3; if (q?.d("t$i").isNullOrBlank()) Desk1(x, "定 ${d.monthValue} 月的主題", 1, x.route) else if (d.dayOfWeek.value == 1) Desk1(x, "企劃會議：這週要完成幾件", 1, x.route) else Desk1(x, "${d.monthValue} 月主題：${q!!.d("t$i")}", 0, x.route) }
        "make" -> { val s = line.doing.firstOrNull { Of.stuck(it, cyc, d) != null }; val c = s ?: line.doing.firstOrNull(); if (c == null) Desk1(x, "沒有在畫的，可以開新的", 0, x.route) else Desk1(x, if (s != null) "「${c.title}」停在${c.lane.zh} ${Of.stuck(c, cyc, d)} 天了" else "「${c.title}」：${Office.steps.getOrNull(Of.at(Of.step(steps, c.id)))?.first ?: "收尾"}", line.doing.size, "atelier/make:${c.id}") }
        "shop" -> { val pay = cases.filter { it.lane == Lane.PAY2 }; val run = la.firstOrNull { it.state != "over" && St.iso(it.at)?.toLocalDate()?.let { a -> a >= d } == true }; if (pay.isNotEmpty()) Desk1(x, "看 ${pay.size} 筆款項進來了沒", pay.size, x.route) else if (run != null) Desk1(x, "開店前檢查：${run.title}", 1, "atelier/doc:sop_shelf") else Desk1(x, "架上有 ${cases.count { it.lane == Lane.SHELF }} 隻", 0, x.route) }
        "care" -> { val a = cases.filter { it.lane == Lane.ASK }; val b = cases.filter { it.lane == Lane.BACK }; if (a.isNotEmpty()) Desk1(x, "回 ${a.first().who.ifBlank { "新的詢問" }}", a.size, "atelier/case") else if (b.isNotEmpty()) Desk1(x, "問候 ${b.first().who.ifBlank { "上次的客人" }}", b.size, "atelier/case") else Desk1(x, "沒有人在等回覆", 0, x.route) }
        "post" -> { val t = dao.getKind(PLANPOST).filter { it.state != "done" && TimeUtil.dateOf(it.at) == d }; if (t.isNotEmpty()) Desk1(x, "發「${t.first().title}」", t.size, x.route) else Desk1(x, "今天不用發文", 0, x.route) }
        else -> if (Of.monthEnd(d) == d) Desk1(x, "月結：發薪資單", 1, "atelier/pay") else if (d.dayOfWeek.value == 5) Desk1(x, "對帳和週報", 1, "atelier/review") else Desk1(x, stSum(d.withDayOfMonth(1), d).let { "這個月收入 ${GameMath.formatNt(Math.round(it.income))}" }, 0, x.route)
    } }
}
