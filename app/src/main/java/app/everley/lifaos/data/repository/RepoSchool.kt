// File: app/src/main/java/app/everley/lifaos/data/repository/RepoSchool.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.content.AssessmentMath
import app.everley.lifaos.data.content.Academy
import app.everley.lifaos.data.content.Campus
import app.everley.lifaos.data.content.School
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.LocalTime

/**
 * 作業箱。四種作業都在這裡：課後作業、年曆作業、專題週、放映室心得。
 * 作業本身交出去是 Ac.WORK；延期、自評這些是 HW（id hs_作業編號，data：ext 用了幾張延期券、rub 達成的標準、done 自己標完成）。
 */
object Homework {
    const val KIND = "ac_hw"; const val TOKENS = 3
    fun key(id: String) = "hs_$id"
    /** state：open 還沒到、soon 三天內、late 過了、done 交了 */
    class Item(val id: String, val course: String, val zh: String, val en: String, val due: LocalDate?, val icon: String, val color: String, val route: String, val done: Boolean, val ext: Int = 0, val task: School.Task? = null, val from: String = "") {
        fun left(d: LocalDate): Long? = due?.let { TimeUtil.daysBetween(d, it) }
    }
    fun due(t: School.Task, term: Campus.Term, hs: RecordEntity?): LocalDate? = t.due(term)?.plusDays(2L * (hs?.d("ext")?.toIntOrNull() ?: 0))
    /** 這一科這學期用掉幾張延期券 */
    fun used(course: String, hs: List<RecordEntity>): Int = hs.filter { it.tag == course }.sumOf { it.d("ext").toIntOrNull() ?: 0 }

    /** 這學期自己有選的課的作業 */
    fun school(d: LocalDate, me: RecordEntity, hs: List<RecordEntity>, works: List<RecordEntity>): List<Item> {
        if (!Ac.joined(me)) return emptyList(); Ac.sync(me); val term = Campus.school(d); if ("Semester" !in term.en) return emptyList(); val by = hs.associateBy { it.id }; val got = works.map { it.refId }.toSet()
        return (School.core(term.from) + Campus.electives(term.from).toList()).filter { me.d("wd_$it") != "1" }.flatMap { c -> School.extra(c).tasks }.map { t -> val h = by[key(t.id)]; Item(t.id, t.course, t.zh, t.en, due(t, term, h), Campus.icon(t.course), Campus.color(t.course), "academy/hw-${t.id}", t.id in got || h?.d("done") == "1", h?.d("ext")?.toIntOrNull() ?: 0, t) }.sortedBy { it.due }
    }
}

suspend fun LifaRepository.homework(d: LocalDate = TimeUtil.today()): List<Homework.Item> {
    val dao = db.recordDao(); val me = dao.getById(Ac.ME) ?: RecordEntity(Ac.ME, Ac.ME); val works = dao.getKind(Ac.WORK); val out = ArrayList(Homework.school(d, me, dao.getKind(Homework.KIND), works))
    // 年曆的作業
    if (Joins.on("alm_today") && d.year == app.everley.lifaos.data.content.Almanac.YEAR) { val A = app.everley.lifaos.data.content.Almanac; Alm.apply(dao.getById(Alm.SET)); val l = A.all; val due = A.dues(l, Alm.load(db.calendarEventDao().getAll(),me.d("rhythmMode"))); val refs = works.map { it.refId }.toSet(); l.filter { it.from <= d.plusDays(10) && (due[it.key]?.day ?: it.to) >= d.minusDays(14) }.forEach { e -> out += Homework.Item("alm-${e.key}", "", e.zh, e.en, due[e.key]?.day, e.icon, e.cat.color, "almanac/${e.key}", Alm.handed(e, dao.getById(Alm.id(e.key)), refs), from = "年曆・自主") } }
    // 專題週：整週做完算一份
    val mode=me.d("rhythmMode");val m = ThemeWeek.next(d,mode); if (m <= d.plusDays(10) || ThemeWeek.at(d,mode) != null) out += Homework.Item("wk-$m", "", "專題週：五科一隻生物", "Theme Week: one creature", ThemeWeek.dates(m,mode).last(), "leaf", "#5FA85B", "academy/week", ThemeWeek.done(dao.getById(ThemeWeek.id(m))) >= 5, from = "專題週")
    return out.sortedBy { it.due ?: LocalDate.MAX }
}

/** 延 48 小時：不用理由，每科一學期三張 */
suspend fun LifaRepository.extend(t: School.Task): Boolean = db.withTransaction {
    val dao = db.recordDao(); if (Homework.used(t.course, dao.getKind(Homework.KIND)) >= Homework.TOKENS) return@withTransaction false; val now = TimeUtil.nowIso(); val k = Homework.key(t.id); val r = dao.getById(k) ?: RecordEntity(k, Homework.KIND, t.zh, refId = t.id, tag = t.course, at = now)
    dao.upsert(r.with("ext" to "${(r.d("ext").toIntOrNull() ?: 0) + 1}").copy(updatedAt = now)); true
}
/** 照評分標準看自己做到幾項：四項裡的幾項就是分數，做了就有底分 */
suspend fun LifaRepository.selfGrade(t: School.Task, ticks: List<Int>) { val dao = db.recordDao(); val now = TimeUtil.nowIso(); val k = Homework.key(t.id); val r = dao.getById(k) ?: RecordEntity(k, Homework.KIND, t.zh, refId = t.id, tag = t.course, at = now); dao.upsert(r.with("rub" to ticks.filter{it in t.rubric.indices}.distinct().sorted().joinToString(","),"graded" to if(t.rubric.isEmpty())"0" else "1").copy(num = Gradebook.rubric(ticks.filter{it in t.rubric.indices}.distinct().size, t.rubric.size), updatedAt = now)) }

/** 三天內要交的、過了還沒交的，排進「今天」 */
internal suspend fun LifaRepository.homeworkToday(d: LocalDate): List<DayItem> {
    if (!Joins.on("class_today")) return emptyList()
    return homework(d).filter { !it.from.startsWith("年曆") && it.task != null && !it.done && (it.left(d) ?: 99) in -7L..2L }.map { h -> val n = h.left(d)!!; DayItem("hw:${h.id}", DayKind.CLASS, "", h.icon, h.zh, Campus.name(h.course).first + "・" + when { n > 1 -> "還有 $n 天"; n == 1L -> "明天交"; n == 0L -> "今天交"; else -> "過了，還是可以交" }, act = "寫", route = h.route) }
}

/** 成績簿：每一科自己的比重。沒有的那一格先不算，不會當成零分。不到六成記 NC（這次沒拿到學分），不進平均，沒有 F。 */
object Gradebook {
    class Line(val zh: String, val en: String, val weight: Int, val score: Double?, val note: String, val noteEn: String)
    class Grade(val course: Academy.Course, val lines: List<Line>, val came: Int, val held: Int, val missing: Int) {
        val total: Double? get() = AssessmentMath.weighted(lines.map{it.score to it.weight})
        val sufficient:Boolean get()=AssessmentMath.sufficient(lines.map{it.score to it.weight})
        val letter: String get() = total?.let(::letter) ?: "—"
        val points: Double? get() = total?.takeIf { it >= 0.6 && sufficient }?.let { points(it) + listOf(0.0, 0.5, 1.0)[School.level(course.id).coerceIn(0, 2)] }
    }
    fun rubric(got: Int, of: Int): Double = AssessmentMath.fraction(got,of)?:0.0
    fun letter(v: Double): String = when { v >= 0.93 -> "A"; v >= 0.90 -> "A−"; v >= 0.87 -> "B+"; v >= 0.83 -> "B"; v >= 0.80 -> "B−"; v >= 0.77 -> "C+"; v >= 0.73 -> "C"; v >= 0.70 -> "C−"; v >= 0.60 -> "D"; else -> "NC" }
    fun points(v: Double): Double = when (letter(v)) { "A" -> 4.0; "A−" -> 3.7; "B+" -> 3.3; "B" -> 3.0; "B−" -> 2.7; "C+" -> 2.3; "C" -> 2.0; "C−" -> 1.7; "D" -> 1.0; else -> 0.0 }
    /** 春季先記通過或不通過；字母只有自己看得到 */
    fun passOnly(t: Campus.Term): Boolean = t.from.year == 2027 && t.from.monthValue < 6
    fun gpa(l: List<Grade>): Double? = l.mapNotNull { it.points }.let { if (it.isEmpty()) null else it.average() }
}

/** 一個學期、自己修的每一科 */
suspend fun LifaRepository.gradebook(d: LocalDate = TimeUtil.today()): List<Gradebook.Grade> {
    val dao = db.recordDao(); val me = dao.getById(Ac.ME) ?: return emptyList(); if (!Ac.joined(me)) return emptyList(); Ac.sync(me); val t = Campus.term(d); fun inn(s: String) = TimeUtil.dateOf(s)?.let { it in t.from..t.to } == true
    val exams = dao.getKind(Ac.EXAM).filter { inn(it.at) && it.refId.isNotBlank() }; val logs = dao.getKind(CLASSLOG).filter { it.state == "done" && inn(it.at) }; val att = dao.getKind(Ac.ATTEND).filter { it.state == "done" && inn(it.id.split('_').getOrElse(1) { "" }) }
    val hs = dao.getKind(Homework.KIND).associateBy { it.id }; val hw = Homework.school(d, me, hs.values.toList(), dao.getKind(Ac.WORK)); val sick = dao.getKind(Ac.SICK).map { it.id }.toSet(); val since = maxOf(t.from, runCatching { LocalDate.parse(me.d("since").take(10)) }.getOrDefault(t.from))
    val held = Syllabus.of(d, Ac.load(me)).filter { it.day in since..minOf(d, t.to) && "acs_${it.day}" !in sick }.groupingBy { it.course }.eachCount()
    return (School.core(d) + Campus.electives(d).toList()).filter { me.d("wd_$it") != "1" }.mapNotNull { id ->
        val c = Academy.course(id) ?: return@mapNotNull null; val core = id in School.CORES; val mine = exams.filter { it.refId == id }; val h = hw.filter { it.course == id }; val done = h.filter { it.done }
        fun best(tag: String) = mine.filter { it.tag == tag }.maxOfOrNull { it.num }
        fun avg(l: List<Homework.Item>): Double? = l.mapNotNull { hs[Homework.key(it.id)]?.let{r->if(r.d("rub").isNotBlank()||r.d("graded")=="1") AssessmentMath.valid(r.num) else null} }.takeIf{it.isNotEmpty()}?.average()
        val came = att.count { it.refId == id || it.tag == id }; val n = maxOf(held[id] ?: 0, came); val part = if (n == 0 || came == 0) null else minOf(1.0, came / n.toDouble() + 0.05)
        // 每週小考去掉最低的兩次；還沒考過就看出場券
        val quiz = mine.filter { it.tag == "wq" }.groupBy { it.d("part") }.map { (_, v) -> v.maxOf { it.num } }.sorted().let { if (it.size >= 5) it.drop(2) else it }; val ticket = logs.filter { it.tag == id }.mapNotNull { AssessmentMath.recorded(it.num,it.d("assessed")) }; val q = if (quiz.isNotEmpty()) quiz.average() else if (ticket.isNotEmpty()) ticket.average() else null
        val unit = mine.filter { it.tag == "ut" }.groupBy { it.d("part") }.map { (_, v) -> v.maxOf { it.num } }; val mid = best("mid"); val tests = unit + listOfNotNull(mid, mid); val small = done.filter { it.task?.big != true }; val big = done.filter { it.task?.big == true }
        val lines = if (core) listOf(
            Gradebook.Line("作業", "Homework", 15, avg(small), "交了 ${small.size}／${h.count { it.task?.big != true }} 份", "${small.size} of ${h.count { it.task?.big != true }} handed in"), Gradebook.Line("課堂參與", "Participation", 10, part, "來了 $came／$n 節", "$came of $n classes"),
            Gradebook.Line("小考", "Quizzes", 15, q, if (quiz.isEmpty()) "先看出場券" else "${quiz.size} 次，去掉最低兩次", if (quiz.isEmpty()) "From exit tickets" else "${quiz.size} counted"), Gradebook.Line("單元考與期中", "Unit tests & midterm", 20, tests.takeIf { it.isNotEmpty() }?.average(), "${unit.size} 次單元考" + if (mid != null) "，期中算兩次" else "", "${unit.size} unit tests" + if (mid != null) ", midterm counts twice" else ""),
            Gradebook.Line("論文與實驗", "Papers & labs", 20, avg(big), "交了 ${big.size}／${h.count { it.task?.big == true }} 份", "${big.size} of ${h.count { it.task?.big == true }}"), Gradebook.Line("期末考", "Final exam", 20, best("fin"), if (best("fin") == null) "還沒考" else "取最好的一次", if (best("fin") == null) "Not yet" else "Best attempt"),
        ) else listOf(
            Gradebook.Line("平常作業", "Assignments", 15, avg(small), "交了 ${small.size} 份", "${small.size} handed in"), Gradebook.Line("課堂討論", "Discussion", 15, part, "來了 $came／$n 節", "$came of $n classes"), Gradebook.Line("期中作品", "Midterm project", 20, avg(big.take(1)), if (big.isEmpty()) "還沒交" else "交了", if (big.isEmpty()) "Not yet" else "Handed in"),
            Gradebook.Line("口頭發表", "Presentation", 10, best("oral"), if (best("oral") == null) "還沒發表" else "發表過了", if (best("oral") == null) "Not yet" else "Done"), Gradebook.Line("期末作品", "Final project", 40, best("fin") ?: avg(big.drop(1)), if (best("fin") == null && big.size < 2) "還沒交" else "交了", if (best("fin") == null && big.size < 2) "Not yet" else "Handed in"),
        )
        Gradebook.Grade(c, lines, came, n, h.count { !it.done && (it.left(d) ?: 1) < 0 })
    }
}

/** 老師的評語：只說這學期真的發生過的事 */
fun comment(g: Gradebook.Grade): Pair<String, String> {
    val t = School.teacher(g.course.id)?.short ?: "老師"; val best = g.lines.filter { it.score != null }.maxByOrNull { it.score!! }; val low = g.lines.filter { it.score != null }.minByOrNull { it.score!! }
    if (best == null) return "還沒有足夠的東西可以寫。第一節課見。——$t" to "Not enough to write about yet. See you in class."
    val a = when (best.zh) { "課堂參與", "課堂討論" -> "你來了 ${g.came} 節，教室裡看得到你。"; "小考" -> "小考很穩，表示你有把東西留下來。"; "作業", "平常作業" -> "作業做得很扎實，過程都看得到。"; "論文與實驗", "期中作品", "期末作品" -> "大作業是這學期最好的部分。"; else -> "考試的時候，你把會的都寫出來了。" }
    val b = when { g.missing > 0 -> "還有 ${g.missing} 份作業我想看，寫三成也可以交。"; low != null && low !== best && low.score!! < 0.75 -> "接下來可以多留一點力氣給「${low.zh}」。"; else -> "照現在的步調就很好。" }
    return "$a$b——$t" to "Strongest: ${best.en.lowercase()}." + if (g.missing > 0) " I'd still like to see ${g.missing} assignment${if (g.missing > 1) "s" else ""}; a third of one is fine." else ""
}

/** 修過的學分：一科一學期一學分，六成以上算修過 */
suspend fun LifaRepository.creditsNow(): Int = db.recordDao().getKind("ac_credit").size
/** 學期結束後打開成績單的第一次，把學分記下來 */
suspend fun LifaRepository.closeTerm(d: LocalDate = TimeUtil.today()) = db.withTransaction {
    val dao = db.recordDao(); val now = TimeUtil.nowIso(); val terms = listOf(LocalDate.of(2027, 6, 1), LocalDate.of(2027, 12, 15)).map { Campus.term(it) }.filter { it.to < d }
    terms.forEach { t -> gradebook(t.to).forEach { g -> val id = "cr_${t.from}_${g.course.id}"; val v = g.total; val inc = dao.getById(Ac.ME)?.d("inc_${g.course.id}").orEmpty(); if (inc.isNotBlank() && d.toString() <= inc) return@forEach; if (v != null && v >= 0.6 && g.sufficient && dao.getById(id) == null) dao.upsert(RecordEntity(id, "ac_credit", g.course.zh, refId = g.course.id, tag = t.en, state = if (Gradebook.passOnly(t)) "P" else g.letter, num = v, num2 = g.points ?: 0.0, at = now, updatedAt = now)) } }
}

/** 考卷：每週小考、單元考、期中、期末。同一份題目每次打開都一樣，重考換另一份。 */
class Paper(val course: Academy.Course, val kind: String, val part: String, val zh: String, val en: String, val minutes: Int, val asks: List<Pair<Academy.Lesson, Academy.Ask>>, val frqs: List<School.Frq>, /** 現在考算不算成績 */ val counts: Boolean) {
    /** 選擇題佔六成；沒有申論就全部 */
    fun total(mc: Double, fr: List<Double>): Double = if (frqs.isEmpty()) mc else mc * 0.6 + fr.average() * 0.4
}
object Papers {
    private fun lessonsUpTo(c: Academy.Course, from: Int, to: Int): List<Academy.Lesson> { val core = c.id in School.CORES; val a = if (core) (from - 1) * 2 else from - 1; val b = if (core) to * 2 else to; return c.lessons.filterIndexed { i, _ -> i in a until b }.ifEmpty { c.lessons } }
    /** 期中在哪一週之後：考前上完的週數 */
    fun half(t: Campus.Term): Int { val e = Campus.around(t.from.plusDays(40)).filter { (it.en=="Midterm Review"||it.kind=="exam"&&("期中" in it.zh||"Midterm" in it.en)) && it.from in t.from..t.to }.minByOrNull { it.from } ?: return 8; return Campus.step(t, Campus.weeks(t).count { it.plusDays(4) < e.from }).coerceAtLeast(1) }
    fun units(t: Campus.Term): List<IntRange> = listOf(1..4, 5..8, 9..12, 13..16)
    fun make(id: String, d: LocalDate, round: Int = 0): Paper? {
        val a = id.split('-'); val c = Academy.course(a.getOrElse(1) { "" }) ?: return null; val t = Campus.term(d); val wk = Campus.week(d); val n = a.getOrNull(2)?.toIntOrNull() ?: 0; val name = Campus.name(c.id); val r = kotlin.random.Random(id.hashCode() * 31 + t.from.hashCode() + round * 7919)
        fun pick(l: List<Academy.Lesson>, k: Int) = l.flatMap { x -> x.all.map { x to it } }.distinctBy { it.second.q }.shuffled(r).let { p -> // 每一課至少一題
            val one = p.distinctBy { it.first.id }.take(k); (one + (p - one.toSet())).take(k).sortedBy { it.first.n } }
        fun open(l: List<Academy.Lesson>, k: Int) = School.extra(c.id).frqs.filter { f -> l.any { it.id == f.lesson } }.shuffled(r).take(k)
        return when (a[0]) {
            "wq" -> lessonsUpTo(c, n, n).let { Paper(c, "wq", "$n", "${name.first}・第 $n 週小考", "${name.second} · Quiz $n", 10, pick(it, 6), emptyList(), true) }
            "ut" -> { val u = units(t).getOrNull(n - 1) ?: return null; val l = lessonsUpTo(c, u.first, u.last); Paper(c, "ut", "$n", "${name.first}・單元考 $n", "${name.second} · Unit Test $n", 45, pick(l, 12), open(l, 1), true) }
            "paper" -> { val e = Campus.around(d).filter { it.kind == "exam" && it.from in t.from..t.to }.sortedBy { it.from }; val fin = e.size > 1 && d > e[0].to.plusDays(14); val now = e.getOrNull(if (fin) 1 else 0); val open = now != null && d in now.from..now.to.plusDays(14); val l = if (fin) c.lessons else lessonsUpTo(c, 1, half(t))
                Paper(c, if (fin) "fin" else "mid", if (fin) "fin" else "mid", name.first + if (fin) "・期末考" else "・期中考", name.second + if (fin) " · Final" else " · Midterm", if (fin) 120 else 90, pick(l, if (fin) 26 else 18), open(l, if (fin) 3 else 2), open) }
            else -> null
        }
    }
}
suspend fun LifaRepository.paperDone(p: Paper, mc: Double, fr: List<Double>, wrong: List<Pair<String, Academy.Ask>>, right: List<Pair<String, Academy.Ask>>): Gain {
    val now = TimeUtil.nowIso(); val v = p.total(mc, fr)
    db.recordDao().upsert(RecordEntity(TimeUtil.newId("ex"), Ac.EXAM, p.zh + if (p.counts) "" else "（練習）", refId = if (p.counts) p.course.id else "", tag = if (p.counts) p.kind else "practice", num = v, at = now, updatedAt = now, data = mapOf("part" to p.part, "mc" to "%.3f".format(java.util.Locale.US, mc), "frq" to fr.joinToString(",") { "%.2f".format(java.util.Locale.US, it) }, "p_${p.course.zh}" to "%.3f".format(java.util.Locale.US, v))))
    wrong.forEach { (l, a) -> answered(l, a, false) }; right.forEach { (l, a) -> answered(l, a, true) }
    if (p.kind == "mid" || p.kind == "fin") p.course.lessons.distinctBy { it.unit }.forEach { examHit(it) }
    return practiceSkill(Ac.skill(p.course.id), when (p.kind) { "wq" -> 8; "ut" -> 20; else -> 36 }, "考試：${p.zh}", "exam")
}
