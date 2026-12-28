package app.everley.lifaos

import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime

/** 21.0：美式寄宿高中、同一條時間線、同一個霖蘅 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class Next210Test {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "n210")) }
    private val ctx0 get() = org.robolectric.RuntimeEnvironment.getApplication()
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun ok() { var k = 0; while (p.has("收下") && k++ < 4) p.tap("收下", 700) }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); ok(); p.shot(name) }
    private fun down(n: Int) { repeat(n) { p.swipe(200f, 760f, 200f, 380f, 200) }; p.pass(500) }
    private fun L(s: String) = LocalDate.parse(s)
    private suspend fun LifaRepository.enroll() { save(RecordEntity(Ac.ME, Ac.ME, "Everley").with("since" to "2026-12-01", "load" to "4", "elA" to "chardes", "elB" to "wonder", "club" to "film", "club2" to "occult", "lv_alg2" to "1", "enrolled" to "x")); fullDay() }

    @Test fun data() {
        p.start(); calm(8); val c = LifaApp.container(ctx0); val r = c.repository; val db = c.database; val dao = db.recordDao(); val d = TimeUtil.today(); val z = TimeUtil.nowIso()
        runBlocking {
            r.enroll(); Ac.sync(dao.getById(Ac.ME)!!)
            println("→ 課 ${(School.CORE + School.ELECT).map { id -> val x = Academy.course(id)!!; "$id ${x.lessons.size}課${x.lessons.sumOf { it.pool.size }}題${School.extra(id).frqs.size}申${School.extra(id).tasks.size}業${School.extra(id).weeks.size}週" }}")
            println("→ 難度 ${listOf(0, 1, 2).map { k -> School.levels = mapOf("alg2" to k); Academy.lesson("alg2-1")!!.asks.size }}"); Ac.sync(dao.getById(Ac.ME)!!)
            val t = Campus.term(L("2027-02-01")); println("→ 春季週 ${Campus.weeks(t).size} ${Campus.weeks(t).map { it.toString().drop(5) }}"); println("→ 1/4 ${r.campusPeriods(L("2027-01-04")).size} 1/11 ${r.campusPeriods(L("2027-01-11")).map { it.course }} 1/13 ${r.campusPeriods(L("2027-01-13")).map { it.course }} 3/1 ${r.campusPeriods(L("2027-03-01")).size}")
            println("→ 期中 ${(0L..9L).map { L("2027-02-24").plusDays(it) }.map { x -> x.toString().drop(5) + r.campusPeriods(x).map { it.course } }}"); println("→ 期末 ${(0L..8L).map { L("2027-05-26").plusDays(it) }.map { x -> x.toString().drop(5) + r.campusPeriods(x).map { it.course } }}"); println("→ 秋 ${(0L..4L).map { L("2027-10-18").plusDays(it) }.map { x -> r.campusPeriods(x).map { it.course } }} 6/23 ${r.campusPeriods(L("2027-06-23")).map { it.course }}")
            val cells = Syllabus.of(L("2027-02-01"), 4); println("→ 課綱 ${cells.groupingBy { it.course }.eachCount()}"); println("→ alg2 前三週 ${cells.filter { it.course == "alg2" }.take(9).map { it.day.toString().drop(5) + (it.lesson?.id ?: "-") + (if (it.fresh) "新" else "練") }}")
            println("→ 作業 ${Homework.school(L("2027-01-13"), dao.getById(Ac.ME)!!, emptyList(), emptyList()).take(12).map { it.id + "@" + it.due }}")
            val task = School.task("alg2-hw1")!!; println("→ 延期 ${r.extend(task)} ${r.extend(task)} ${r.extend(task)} ${r.extend(task)} 用了 ${Homework.used("alg2", dao.getKind(Homework.KIND))}"); r.selfGrade(task, listOf(0, 1, 2)); println("→ 自評 ${dao.getById(Homework.key(task.id))?.num}")
            listOf("wq-alg2-1", "ut-bio-1", "paper-world").forEach { id -> listOf("2027-01-20", "2027-02-26", "2027-05-28").forEach { x -> val q = Papers.make(id, L(x)); println("→ 考卷 $id $x ${q?.kind} ${q?.zh} 選${q?.asks?.size} 申${q?.frqs?.size} 算分${q?.counts}") } }
            val q = Papers.make("ut-alg2-1", L("2027-01-28"))!!; r.paperDone(q, 0.75, listOf(0.5), emptyList(), emptyList()); r.save(RecordEntity("aw1", Ac.WORK, "題組", "x", refId = "alg2-hw1", at = z)); println("→ 成績 ${r.gradebook(d).size}")
            // 每一種事情都要看得到
            suspend fun seen(name: String, f: suspend () -> Unit) { val a = r.dayBook(d, d).size; val b = r.dayPage(d).text().length; f(); println("→ 事件 $name 事件簿+${r.dayBook(d, d).size - a} 今日一頁${if (r.dayPage(d).text().length != b) "有" else "無"}") }
            seen("年曆活動") { r.save(RecordEntity("alm_2027-01-09", Alm.KIND, "x", "好", at = z, state = "done", updatedAt = z)) }; seen("小籤") { r.save(RecordEntity("td_d_$d", Desk.DRAW, "查一個問題", at = z, state = "done")) }; seen("合上課本") { r.save(RecordEntity("rc_math-1", Desk.RECALL, "正負數", "我記得", at = z)) }; seen("專題週") { r.save(RecordEntity("wk5_$d", ThemeWeek.KIND, "一隻", at = z).with("d0" to "x")) }; seen("看片課") { r.save(RecordEntity("md1", Media.KIND, "一部電影", at = z, state = "done", updatedAt = z)) }
            r.save(RecordEntity("al_math-2", Ac.LESSON, "舊課", refId = "math-2", tag = "math", state = "done", at = "2026-12-20T20:00:00+08:00", updatedAt = z)); seen("第二次上同一課") { r.classEnd(d, 1, "math", "math-2", 1f, "x") }; seen("修改紀錄") { r.save(RecordEntity("rvv", "of_rev", "改", refId = "x", at = z, state = "done")) }; seen("回信") { db.mailLetterDao().getAll().firstOrNull()?.let { r.replyLetter(it.id, "收到") } }; seen("和居民聊天") { db.mailNpcDao().getAll().firstOrNull()?.let { r.chatNpc(it.id) } }; seen("月亮儀式") { r.logMoonRitual("a", "b") }
            // 請假和減量：四個地方要一樣
            val x0 = L("2027-01-13"); suspend fun line(n: String, x: LocalDate = x0, low: Boolean = false) { val b = RyPlan.In(dao.getById(Ry.ID)!!, listOfNotNull(dao.getById("ryd_$x")), emptyList(), dao.getById(Ac.ME)!!, listOfNotNull(dao.getById("acx_$x")), listOf("off_$x", "acs_$x").filter { dao.getById(it) != null }.toSet()).blocks(x, low); println("→ 節數 $n $x 課表 ${r.campusPeriods(x).size} 今天 ${r.dayItems(x.atTime(9, 0)).count { it.key.startsWith("ac:") }} 作息 ${b.count { it.id.startsWith("c") && it.kind == "class" }} 日曆 ${r.timeline(x).count { it.id.startsWith("ag:class") }} 上班 ${RyPlan.hours(b)}") }
            line("平常"); r.kitSet(x0, "half"); line("減半"); r.kitSet(x0, "out"); line("出門"); r.kitSet(x0, ""); line("恢復"); r.leaveTake(x0, 1, "sick", emptyList()); line("請假"); dao.deleteById("off_$x0"); dao.deleteById("acs_$x0"); line("國定假日", L("2027-04-05")); line("考試週", L("2027-02-25")); line("初一", L("2027-02-08"))
            println("→ 今天低電量 ${d} "); r.lighter("one"); println("→ 輕一點 one ${c.prefs.current().energy}"); r.lighter("off"); println("→ off ${dao.getById("off_$d")?.kind} ${dao.getById("acs_$d") != null}"); r.lighter(""); println("→ 恢復 ${c.prefs.current().energy} ${dao.getById("off_$d")} ${dao.getById("acs_$d")}")
            // 時間線
            println("→ 時間線 1/17 ${r.timeline(L("2027-01-17")).map { it.title }}"); println("→ 3/9 ${r.timeline(L("2027-03-09")).map { it.title }}"); println("→ 2/25 ${r.timeline(L("2027-02-25")).map { it.title }}"); println("→ 摘要 ${r.peek("life", L("2027-01-13").atTime(12, 0)).map { it.title + it.sub }}")
            HerClock.school = true; Alm.apply(dao.getById(Alm.SET)); listOf("2027-01-13T20:30", "2027-03-09T20:30", "2027-06-04T20:30", "2027-02-25T18:30", "2027-05-24T15:00", "2027-04-05T20:30").forEach { val h = HerClock.at(LocalDateTime.parse(it)); println("→ 她 $it ${h.act.name}・${h.act.place}・${h.line}") }
            val her = db.tulpaDao().getAll().first { "霖蘅" in it.name }; println("→ 距離 ${her.intimacy} ${db.mailNpcDao().getAll().firstOrNull { it.tulpaId == her.id }?.affinity}"); r.teaCompany(40); println("→ 聊過 ${db.tulpaDao().getById(her.id)!!.intimacy} ${db.mailNpcDao().getAll().firstOrNull { it.tulpaId == her.id }?.affinity}")
            r.sendExpedition(db.expeditionLocationDao().getAll().first().id, "tulpa", her.id, her.name); println("→ 遠征 ${HerClock.at(LocalDateTime.now()).line} 在房間 ${HerClock.free()}"); r.setBirthday("me", "05-05"); println("→ 生日 ${r.teaMeta().birthday} ${Almanac.mine}"); r.setBirthday("me", "04-15")
            println("→ 今天幾件 ${listOf("2027-01-13", "2027-02-25", "2027-03-09", "2027-01-17", "2027-04-05").map { s -> val i = r.dayItems(L(s).atTime(12, 0)); s.drop(5) + ":" + i.count { !it.done } + " 要緊 " + DayMath.vital(i.filter { !it.done }, java.time.LocalTime.NOON).map { it.title } }}")
            println("→ 她知道 ${r.talkFacts(L("2027-01-15")).mapValues { it.value.keys }} ${r.talkFacts(L("2027-03-09"))["day"]}"); println("→ 社團 ${School.clubs.map { it.id + it.weeks.size }} 人 ${School.people.size} 社長缺 ${School.clubs.filter { c0 -> School.mates.none { it.id == c0.head } }.map { it.id }}")
            println("→ 年曆 ${Almanac.all.filter { it.exam }.map { it.zh }}")
        }
        println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(900)}")
    }

    @Test fun screens() {
        p.start(); calm(22); val r = LifaApp.container(ctx0).repository
        see("home", "s0"); see("today", "s1"); p.tap("輕一點", 1200); p.shot("s2"); p.back(); see("academy", "s3"); p.tap("接受錄取", 2500); ok(); calm(6); see("academy", "s4"); p.tap("開始選課", 1500); p.shot("s5"); p.tap("下一步", 1200); p.shot("s6"); p.tap("塔羅與象徵", 500); p.tap("創意寫作", 500); down(3); p.tap("下一步", 1200); p.shot("s7"); p.tap("辯論社", 500); down(6); p.tap("下一步", 1200); p.shot("s8"); p.tap("送出選課單", 1800); ok(); p.shot("s9")
        runBlocking { r.enroll() }; see("academy/course", "t0"); p.tap("代數 II", 1500); p.shot("t1"); p.tap("作業", 900); p.shot("t2"); p.tap("考試", 900); p.shot("t3"); p.tap("成績", 900); p.shot("t4")
        see("academy/work", "t5"); see("academy/hw-eng11-hw1", "t6"); see("academy/exam", "t7"); down(2); p.shot("t8"); see("academy/life", "t9"); down(2); p.shot("u0"); see("academy/clubs", "u1"); see("academy/transcript", "u2")
        see("academy/wq-alg2-1", "u3"); p.tap("翻開考卷", 1200); p.shot("u4"); see("academy/ut-bio-1", "u5"); see("academy/class-x-alg2", "u6"); see("academy/lesson-bio-3", "u7"); see("calendar", "u8"); see("atelier", "u9"); see("life", "v0")
        println("→ 擠 ${p.tight().take(8)}"); println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(900)}")
    }
}
