// File: app/src/main/java/app/everley/lifaos/data/repository/RepoClass.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.content.AssessmentMath
import app.everley.lifaos.data.content.Academy
import app.everley.lifaos.data.content.Campus
import app.everley.lifaos.data.content.Period
import app.everley.lifaos.data.content.School
import app.everley.lifaos.data.content.Senpai
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.LocalTime

/** 錯題本：錯過的題目隔 1、3、7、14、30 天再回來，連對五次就畢業。 */
object Miss {
    const val KIND = "ac_miss"; private val GAP = listOf(1L, 3L, 7L, 14L, 30L)
    fun id(q: String): String = "mq_" + Integer.toHexString(q.hashCode())
    fun due(l: List<RecordEntity>, d: LocalDate): List<RecordEntity> = l.filter { it.state != "ok" && (TimeUtil.dateOf(it.at) ?: d) <= d }.sortedBy { it.at }
    fun ask(r: RecordEntity): Academy.Ask? = Academy.lesson(r.refId)?.all?.firstOrNull { it.q == r.title }
    fun step(r: RecordEntity, ok: Boolean, d: LocalDate): RecordEntity { val box = if (ok) r.num2.toInt() + 1 else 0; val at = d.plusDays(GAP[box.coerceIn(0, GAP.lastIndex)]).atTime(18, 0).atZone(TimeUtil.zone).toOffsetDateTime().toString(); return r.copy(num = r.num + if (ok) 0 else 1, num2 = box.toDouble(), state = if (box >= GAP.size) "ok" else "", at = at, updatedAt = TimeUtil.nowIso()) }
}
/** 一題的結果：錯的收進錯題本；錯題本裡的對了就往後排。 */
suspend fun LifaRepository.answered(lesson: String, a: Academy.Ask, ok: Boolean) { val dao = db.recordDao(); val id = Miss.id(a.q); val old = dao.getById(id); if (old == null && ok) return; dao.upsert(Miss.step(old ?: RecordEntity(id, Miss.KIND, a.q, refId = lesson, tag = lesson.substringBefore('-')), ok, TimeUtil.today())) }

/** 課綱：這學期每一節上哪一課。一門課的課平均分到整個學期，所以有的課會上兩三節：先新課，再練習。 */
object Syllabus {
    class Cell(val day: LocalDate, val slot: Int, val course: String, val lesson: Academy.Lesson?, val fresh: Boolean, /** 這一週的主題 */ val topic: School.Week? = null)
    private var memo: Pair<String, List<Cell>>? = null
    /**
     * 核心課一週三節：講一課、討論或實驗再一課、第三節練習加小考。選修一週兩節：先講、再動手。
     * 課文還沒寫到的週次先複習，課綱上看得到那一週的主題。
     */
    fun of(d: LocalDate, load: Int): List<Cell> {
        val t = Campus.term(d); val key = "${t.from}-$load-${Campus.picks}"; memo?.takeIf { it.first == key }?.let { return it.second }
        val raw = ArrayList<Pair<LocalDate, Period>>(); var x = t.from; while (x <= t.to) { Campus.day(x, load).filter { !it.course.startsWith("exam-") }.forEach { raw += x to it }; x = x.plusDays(1) }
        val total = raw.groupingBy { it.second.course }.eachCount(); val seen = HashMap<String, Int>(); val last = HashMap<String, Int>(); val wk = Campus.weeks(t); val inWeek = HashMap<String, Int>()
        return raw.map { (day, p) ->
            val c = Academy.course(p.course)
            // 秋季週數比較少：不照週切，照節數平均分，每一課都上得到
            if (School.hs(p.course) && c != null && c.lessons.isNotEmpty() && wk.size in 10..15) {
                val k = seen[p.course] ?: 0; seen[p.course] = k + 1; val n = total.getValue(p.course); val i = if (n <= c.lessons.size) k else (k.toLong() * c.lessons.size / n).toInt().coerceAtMost(c.lessons.size - 1); val fresh = last[p.course] != i; last[p.course] = i
                return@map Cell(day, p.slot, p.course, c.lessons[i], fresh, School.extra(p.course).weeks.getOrNull(if (p.course in School.CORES) i / 2 else i))
            }
            if (School.hs(p.course) && c != null && c.lessons.isNotEmpty()) {
                val w = Campus.step(t, wk.indexOfLast { it <= day }.coerceAtLeast(0) + 1) - 1; val j = inWeek["$w-${p.course}"] ?: 0; inWeek["$w-${p.course}"] = j + 1; val core = p.course in School.CORES; val i = if (core) w * 2 + minOf(j, 1) else w; val topic = School.extra(p.course).weeks.getOrNull(w)
                return@map if (i < c.lessons.size) Cell(day, p.slot, p.course, c.lessons[i], if (core) j < 2 else j == 0, topic) else Cell(day, p.slot, p.course, c.lessons[i % c.lessons.size], false, topic)
            }
            val k = seen[p.course] ?: 0; seen[p.course] = k + 1; val n = total.getValue(p.course); val i = if (c == null || c.lessons.isEmpty()) -1 else if (n <= c.lessons.size) k else (k.toLong() * c.lessons.size / n).toInt().coerceAtMost(c.lessons.size - 1)
            val fresh = last[p.course] != i; last[p.course] = i; Cell(day, p.slot, p.course, if (i < 0) null else c!!.lessons[i], fresh)
        }.also { memo = key to it }
    }
    /** 今晚這一科上哪一課：落後就接著沒上過的；超前就把上過的再練一次 */
    fun tonight(course: String, d: LocalDate, load: Int, lessons: List<RecordEntity>): Pair<Academy.Lesson, Boolean>? {
        val c = Academy.course(course) ?: return null; val done = Ac.done(lessons); val next = c.lessons.firstOrNull { it.id !in done }; val plan = of(d, load).lastOrNull { it.course == course && it.day <= d }?.lesson ?: c.lessons.firstOrNull() ?: return null
        return if (next == null) c.lessons.minByOrNull { x -> lessons.firstOrNull { it.refId == x.id }?.num ?: 1.0 }!! to false else if (next.n <= plan.n || plan.id !in done) next to true else c.lessons.last { it.id in done && it.n <= plan.n } to false
    }
}

/** 一節課的紀錄（ac_class，id ak_日期_第幾節）：num 出場券、body 筆記、data：step warm lesson apply */
const val CLASSLOG = "ac_class"
const val DAYBOOK = "ac_book"
fun classId(d: LocalDate, slot: Int) = "ak_${d}_$slot"
suspend fun LifaRepository.classStep(d: LocalDate, slot: Int, course: String, lesson: String, vararg kv: Pair<String, String>) = db.withTransaction { val dao = db.recordDao(); val now = TimeUtil.nowIso(); val r = dao.getById(classId(d, slot)) ?: RecordEntity(classId(d, slot), CLASSLOG, Academy.lesson(lesson)?.zh ?: course, refId = lesson, tag = course, at = now); if(r.state!="done")dao.upsert(r.with(*kv).copy(updatedAt = now)) }
/** 下課：出場券、筆記、出席、這一課的進度一次寫好 */
suspend fun LifaRepository.classEnd(d: LocalDate, slot: Int, course: String, lesson: String, share: Float, note: String, assessed:Boolean=true): Gain? = db.withTransaction {
    val dao = db.recordDao(); if(dao.getById(classId(d,slot))?.state=="done")return@withTransaction null; val now = TimeUtil.nowIso(); val score=if(assessed) AssessmentMath.valid(share.toDouble()) else null; classStep(d, slot, course, lesson, "step" to "5", "assessed" to if(score==null)"0" else "1"); dao.getById(classId(d, slot))?.let { dao.upsert(it.copy(state = "done", num = score?:0.0, body = note.trim(), updatedAt = now)) }
    val id = "aca_${d}_$slot"; if (slot < Campus.SLOTS.size && dao.getById(id) == null) dao.upsert(RecordEntity(id, Ac.ATTEND, Academy.lesson(lesson)?.zh.orEmpty(), refId = course, tag = course, state = "done", at = now, updatedAt = now)); classAsk(d, lesson); lessonDone(lesson, share, note, score!=null)
}

/** 聯絡簿：三行，學姊回一句。明天第一件會變成明天的小事。 */
suspend fun LifaRepository.dayBook3(d: LocalDate, a: String, b: String, c: String): String {
    val dao = db.recordDao(); val now = TimeUtil.nowIso(); val id = "ad_$d"; val old = dao.getById(id); val n = dao.getKind(Ac.ATTEND).count { it.id.startsWith("aca_${d}_") }
    val back = when { b.isNotBlank() && Regex("累|睡|沒力|頭痛").containsMatchIn(b) -> "看到了。今天先睡，不會的那一題我明天在走廊等你。"; b.isNotBlank() && Regex("聽不懂|不會|看不懂|卡|難").containsMatchIn(b) -> "圈起來的地方我看到了。先別重讀整課，明天只看那一段，我陪你。"; b.isNotBlank() -> "卡住的那一行寫得很清楚，寫得出來就快要解開了。"; n >= 3 -> "三節以上都來了，書包先放著，明天再整理。"; n > 0 -> "有來，有寫，今天就算數。"; a.isNotBlank() -> "沒進教室也做了一件，我幫你記在聯絡簿上了。"; else -> "空白的也可以交。明天見。" }
    dao.upsert((old ?: RecordEntity(id, DAYBOOK, "聯絡簿", at = now)).with("a" to a.trim(), "b" to b.trim(), "c" to c.trim(), "back" to back).copy(updatedAt = now)); if (c.isNotBlank() && old?.d("c") != c.trim()) todoAdd(c.trim().take(60), "sun", d.plusDays(1), refId = id); return back
}

/** 成績：平時 40、期中 30、期末 30。還沒考的那一塊不算進去，不會當成零分。 */
class Mark(val course: Academy.Course, val daily: Double?, val mid: Double?, val fin: Double?, val came: Int, val held: Int, val lessons: Int) { val total: Double? get() { val l = listOf(daily to 0.4, mid to 0.3, fin to 0.3).filter { it.first != null }; return if (l.isEmpty()) null else l.sumOf { it.first!! * it.second } / l.sumOf { it.second } } }
class Report(val term: Campus.Term, val marks: List<Mark>, val hours: Double, val credits: Int, val works: Int, val misses: Int, val solved: Int)
/** 期中考那週以後考的算期中，期末考那週以後考的算期末：補考、重考都留最好的一次 */
fun examPart(d: LocalDate): String { val e = Campus.around(d).filter { it.kind == "exam" }.let { l -> val t = Campus.term(d); l.filter { it.from in t.from..t.to }.sortedBy { it.from } }; return when { e.size > 1 && d >= e[1].from -> "fin"; e.isNotEmpty() && d >= e[0].from -> "mid"; else -> "" } }
suspend fun LifaRepository.report(d: LocalDate = TimeUtil.today()): Report {
    val t = Campus.term(d); val dao = db.recordDao(); fun inn(s: String): Boolean { return TimeUtil.dateOf(s)?.let { it in t.from..t.to } == true }
    val me = dao.getById(Ac.ME) ?: RecordEntity(Ac.ME, Ac.ME); val since = maxOf(t.from, runCatching { LocalDate.parse(me.d("since").take(10)) }.getOrDefault(t.from)); val held = Syllabus.of(d, Ac.load(me)).filter { it.day in since..d }.groupingBy { it.course }.eachCount(); val att = dao.getKind(Ac.ATTEND).filter { it.state == "done" && inn(it.id.split('_').getOrElse(1) { "" }) }; val logs = dao.getKind(CLASSLOG).filter { it.state == "done" && inn(it.at) }; val ls = dao.getKind(Ac.LESSON).filter { it.state == "done" }; val works = dao.getKind(Ac.WORK).filter { inn(it.at) }; val exams = dao.getKind(Ac.EXAM).filter { it.tag == "term" && inn(it.at) }; val miss = dao.getKind(Miss.KIND)
    fun best(part: String, zh: String): Double? { return exams.filter { it.d("part").ifBlank { TimeUtil.dateOf(it.at)?.let(::examPart) ?: "" } == part }.mapNotNull { it.d("p_$zh").toDoubleOrNull() }.maxOrNull() }
    val marks = Academy.courses.mapNotNull { c -> val came = att.count { it.refId == c.id || it.tag == c.id }; val h = maxOf(held[c.id] ?: 0, came); val q = (logs.filter { it.tag == c.id }.mapNotNull { AssessmentMath.recorded(it.num,it.d("assessed")) } + ls.filter { it.tag == c.id && inn(it.d("last").ifBlank { it.at }) && logs.none { log -> log.refId == it.refId } }.mapNotNull { AssessmentMath.recorded(it.num,it.d("assessed")) }); val w = works.count { it.refId.startsWith(c.id + "-") }
        val daily = AssessmentMath.weighted(listOf((if(h>0&&came>0)came/h.toDouble() else null) to 35,(if(q.isEmpty())null else q.average()) to 50,(if(w>0)minOf(1.0,w/2.0) else null) to 15)); val m = Mark(c, daily, best("mid", c.zh), best("fin", c.zh), came, h, ls.count { it.tag == c.id }); if (m.total == null) null else m }
    val hours = dao.getKind(St.DAY).filter { inn(it.at) }.sumOf { it.num } / 60; return Report(t, marks, hours, (hours / 36).toInt(), works.size, miss.count { it.state != "ok" }, miss.count { it.state == "ok" })
}

/** 排進「今天」：到期的錯題、放學後的聯絡簿 */
internal suspend fun LifaRepository.schoolToday(d: LocalDate, had: Boolean): List<DayItem> {
    val dao = db.recordDao(); val out = ArrayList<DayItem>(); if (!Joins.on("class_today")) return out; val due = Miss.due(dao.getKind(Miss.KIND), d).size
    val rev = if (Joins.on("class_review")) Rev.due(dao.getKind(Ac.LESSON), d).size.coerceAtMost(4) else 0; val own = if (Joins.on("ask_today")) Desk.due(dao.getKind(Desk.ASK), d).size.coerceAtMost(5) else 0; val n = due.coerceAtMost(6) + rev + own
    // 錯題、舊課、自己問的，排成一輪就好，不用三行
    if (n > 0) out += DayItem("rvw:$d", DayKind.CLASS, "", "cards", "今天的複習 $n 張", listOfNotNull("錯題 $due".takeIf { due > 0 }, "舊課 $rev".takeIf { rev > 0 }, "自己問的 $own".takeIf { own > 0 }).joinToString("・") + "・大約 ${(n + 1) / 2} 分鐘", act = "複習", route = "academy/review")
    // 作業放一天再看一次：交過、老師回過、還沒改的
    dao.getKind(Ac.WORK).filter { it.d("back").isNotBlank() && it.state != "final" && it.d("round") == "1" && (TimeUtil.dateOf(it.at) ?: d) < d && (TimeUtil.dateOf(it.at) ?: d) >= d.minusDays(7) }.maxByOrNull { it.at }?.let { w -> out += DayItem("aw2:${w.id}", DayKind.CLASS, "", "edit", "改第二次：${w.title}", "照回饋改一個地方就好", act = "改", route = "academy/works") }
    if (had) { val ok = dao.getById("ad_$d") != null; out += DayItem("ad:$d", DayKind.CLASS, "", "feather", "聯絡簿三行", "寫完就放學", LocalTime.of(22, 0), ok, act = if (ok) "" else "寫", route = "academy/daybook") }
    return out
}

suspend fun LifaRepository.classAnswer(d:LocalDate,slot:Int,course:String,lesson:String,questionLesson:String,a:Academy.Ask,ok:Boolean,drill:String,exit:String,signature:String)=db.withTransaction{
 if(db.recordDao().getById(classId(d,slot))?.state=="done")return@withTransaction
 answered(questionLesson,a,ok)
 classStep(d,slot,course,lesson,"questions" to signature,"drill" to drill,"exit" to exit)
}
