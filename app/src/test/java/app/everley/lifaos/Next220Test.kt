package app.everley.lifaos

import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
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

/** 22.0：秋季學期、學力鑑定範圍。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class Next220Test {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "n220")) }
    private val r get() = LifaApp.container(org.robolectric.RuntimeEnvironment.getApplication()).repository
    private val db get() = LifaApp.container(org.robolectric.RuntimeEnvironment.getApplication()).database
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun ok() { var k = 0; while (p.has("收下") && k++ < 4) p.tap("收下", 700) }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); ok(); p.shot(name) }
    private fun down(n: Int) { repeat(n) { p.swipe(200f, 1700f, 200f, 500f, 200) }; p.pass(500) }
    private fun end() { System.clearProperty("LIFAD"); println("→ errors ${p.errors.size} ${p.errors.take(2).joinToString { it.take(900) }}") }
    private suspend fun enroll(vararg kv: Pair<String, String>) { r.save(RecordEntity(Ac.ME, Ac.ME, "Everley").with("since" to "2026-12-01", "load" to "4", "elA" to "chardes", "elB" to "wonder", "club" to "film", "club2" to "occult", "enrolled" to "x", "house" to "bramble", *kv)); r.fullDay() }
    private fun check(n: String, a: Any?, b: Any?) = println(if (a == b) "→ 對 $n" else "!! $n 是 $a，應該是 $b")

    @Test fun data() {
        System.setProperty("LIFAD", "2027-09-08"); p.start(); calm(3)
        runBlocking {
            enroll("elA2" to "micro", "elB2" to "psych")
            check("春季五門", School.core(LocalDate.of(2027, 2, 10)), School.SPRING); check("秋季五門", School.CORE, School.FALL); check("隔年春季", School.core(LocalDate.of(2028, 1, 20)), School.SPRING); Ac.sync(Ac.me(db.recordDao().getKind(Ac.ME))); check("今天選修", Campus.elective, "micro" to "psych"); check("春天選修沒動", Campus.electives(LocalDate.of(2027, 2, 10)), "chardes" to "wonder")
            Ac.sync(Ac.me(db.recordDao().getKind(Ac.ME)))
            println("→ 秋季課綱 " + Syllabus.of(LocalDate.of(2027, 9, 14), 4).filter { School.hs(it.course) }.groupBy { it.course }.map { (k, v) -> "$k ${v.size} 節 ${v.map { it.lesson?.id }.toSet().size} 課" })
            check("每門都有課", (School.CORES + School.ELECT).associateWith { Academy.course(it)?.lessons?.size }.filter { it.value != if (it.key in School.CORES) 32 else 16 }, emptyMap<String, Int?>())
            fun wk(d: LocalDate) = (0..4L).map { d.plusDays(it) }.map { x -> x.dayOfWeek.name.take(3) + Campus.day(x, 4).map { it.course } }
            println("→ 春 ${wk(LocalDate.of(2027, 2, 8))}"); println("→ 秋 ${wk(LocalDate.of(2027, 9, 13))}"); println("→ 期中 ${wk(LocalDate.of(2027, 10, 18))}"); println("→ 期末 ${wk(LocalDate.of(2027, 12, 13))}")
            val t = Campus.term(LocalDate.of(2027, 9, 14)); println("→ ${t.zh} ${t.from}–${t.to} 週 ${Campus.weeks(t).size}：" + Campus.weeks(t).map { Campus.week(it) }); println("→ 第 8、9、16 週 " + listOf(1, 8, 9, 15, 16).map { Campus.monday(t, it) })
            val me = Ac.me(db.recordDao().getKind(Ac.ME)); val hw = Homework.school(LocalDate.of(2027, 9, 14), me, emptyList(), emptyList()); println("→ 作業 ${hw.size} 件 " + hw.sortedBy { it.due }.take(12).joinToString { "${it.course}@${it.due}" })
            check("秋季作業都是秋季的課", hw.map { it.course }.toSet() - School.FALL.toSet() - setOf("micro", "psych"), emptySet<String>()); check("作業都有日期", hw.none { it.due.toString().isBlank() }, true)
            val sp = Homework.school(LocalDate.of(2027, 2, 10), me, emptyList(), emptyList()); check("春季作業", sp.map { it.course }.toSet(), (School.SPRING + listOf("chardes", "wonder")).toSet())
            check("秋季校刊", SchoolDaily.papers(LocalDate.of(2027, 9, 14)).size to SchoolDaily.letters(LocalDate.of(2027, 9, 14)).size, 16 to 16); check("春季校刊沒變", SchoolDaily.papers(LocalDate.of(2027, 2, 14)).size to SchoolDaily.letters.size, 16 to 16)
            println("→ 校刊週 " + listOf("2027-09-08", "2027-09-14", "2027-10-20", "2027-12-08", "2027-12-18").map { it + "=" + SchoolDaily.week(LocalDate.parse(it)) })
            val sci = Ged.papers.first { it.id == "science" }; val q = (1..6).flatMap { Ged.pick(sci, it) }; check("自然不考地科", q.count { it.first.unit == "地球科學" }, 0); check("自然有生活科技", q.any { it.first.zh.startsWith("生活科技") }, true); check("每科四十題", Ged.papers.map { Ged.pick(it, 7).size }.toSet(), setOf(40)); println("→ 鑑定 ${Campus.gedYear(LocalDate.of(2027, 9, 1))}")
            println("→ 老師 " + (School.CORES + School.ELECT).associateWith { c -> School.people.firstOrNull { c in it.of }?.short }.filter { it.value == null }.keys)
            School.FALL.forEach { id -> Academy.course(id)!!.lessons.take(2).forEach { r.lessonDone(it.id, 0.9f) } }; val g = r.gradebook(LocalDate.of(2027, 9, 17)); println("→ 成績 " + g.toString().take(500))
        }
        end()
    }
    @Test fun fall() {
        System.setProperty("LIFAD", "2027-08-30"); p.start(); calm(26); runBlocking { enroll() }
        see("academy", "a0_ask"); see("academy/enroll", "a1_enroll"); p.tap("下一步", 900); p.shot("a2_enroll"); p.tap("下一步", 900); p.shot("a3_enroll")
        System.setProperty("LIFAD", "2027-09-21"); p.go("home"); runBlocking { enroll("elA2" to "micro", "elB2" to "psych") }
        see("academy", "b0_home"); down(1); p.shot("b1_home"); down(1); p.shot("b2_home"); see("academy/hall", "c0_hall"); down(2); p.shot("c1_hall"); down(1); p.shot("c2_hall"); see("academy/course", "d0_course"); down(1); p.shot("d1_course")
        see("academy/work", "e0_work"); see("academy/exam", "f0_exam"); down(1); p.shot("f1_exam"); see("academy/lesson-chem-1", "g0_chem"); down(1); p.shot("g1_chem"); see("academy/lesson-micro-1", "g2_micro"); see("academy/wq-precalc-1", "g3_quiz"); see("academy/ged", "h0_ged"); see("academy/transcript", "i0_tr"); see("academy/life", "j0_life"); see("academy/oral-eng12", "k0_oral")
        end()
    }
}
