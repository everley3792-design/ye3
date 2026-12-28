package app.everley.lifaos

import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 18.0： */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class SchoolTest {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "sch")) }
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); p.shot(name) }
    @Test fun school() {
        p.start(); calm(23); val r = LifaApp.container(org.robolectric.RuntimeEnvironment.getApplication()).repository; val A = app.everley.lifaos.data.content.Academy; val t = app.everley.lifaos.util.TimeUtil.today()
        val few = A.courses.flatMap { it.lessons }.filter { it.all.size < 7 }.map { "${it.id}:${it.all.size}" }; println("→ 題目 ${A.courses.sumOf { c -> c.lessons.sumOf { it.all.size } }}，不到七題的 $few"); A.courses.flatMap { it.lessons }.forEach { l -> l.all.forEach { a -> assertTrue(l.id + a.q, a.right in a.picks.indices); assertTrue(l.id + a.q, a.picks.toSet().size == a.picks.size) } }
        val mon = java.time.LocalDate.of(2027, 1, 4); val cells = Syllabus.of(mon, 4); println("→ 課綱 ${cells.size} 節"); A.courses.forEach { c -> println("→ ${c.zh} ${cells.count { it.course == c.id }} 節 ${cells.filter { it.course == c.id }.mapNotNull { it.lesson }.distinct().size}/${c.lessons.size} 課") }
        val ex = app.everley.lifaos.data.content.Campus.around(java.time.LocalDate.of(2027, 3, 1)).filter { it.kind == "exam" && it.from.year == 2027 }.sortedBy { it.from }; assertEquals("mid", examPart(ex[0].from)); assertEquals("fin", examPart(ex[1].from)); assertEquals("", examPart(java.time.LocalDate.of(2027, 1, 10)))
        runBlocking { r.save(RecordEntity(Ac.ME, Ac.ME, "Everley").with("since" to "$t", "load" to "4", "club" to "art"))
            val l = A.lesson("money-1")!!; l.all.take(5).forEachIndexed { i, a -> r.answered(l.id, a, i > 2) }; val m = r.database.recordDao().getKind(Miss.KIND); assertEquals(3, m.size); m.forEach { r.save(it.copy(at = t.minusDays(1).atTime(9, 0).atZone(app.everley.lifaos.util.TimeUtil.zone).toOffsetDateTime().toString())) }
            r.save(RecordEntity("az", Rec.ARTWORK, "Momo 的午睡", images = listOf("art:gal/" + A.gallery.first().id), at = app.everley.lifaos.util.TimeUtil.nowIso())); r.lessonDone("money-1", .8f); r.lessonDone("drawing-1", 1f); r.examDone("term", "春季期中考", .8f, mapOf("理財與會計" to .8f)); println("→ 今天 ${r.dayItems().filter { it.kind == DayKind.CLASS }.map { it.title + "@" + it.route }}"); println("→ 週期 ${r.campusPeriods(t, true).map { it.course }}")
            val rp = r.report(); p.shot("z0"); app.everley.lifaos.ui.screens.academy.TermBook.pages(r, "Everley", rp, true).forEachIndexed { i, dr -> val b = android.graphics.Bitmap.createBitmap(595, 842, android.graphics.Bitmap.Config.ARGB_8888); dr(android.graphics.Canvas(b)); File(p.out, "zz_$i.png").outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, it) } }; println("→ 成績 ${rp.marks.map { "${it.course.zh} ${it.daily} ${it.mid} ${it.total}" }}") }
        listOf("academy" to "a_home", "academy/miss" to "b_miss", "academy/syllabus" to "c_syl", "academy/report" to "d_rep", "academy/daybook" to "e_day", "academy/class-x-drawing" to "f_cls").forEach { (a, b) -> see(a, b) }
        see("academy", "a_x"); repeat(2) { p.swipe(540f, 1700f, 540f, 500f, 260); p.pass(600); p.shot("a_home${it + 2}") }
        see("academy/miss", "b_x"); p.tap("開始", 900); p.shot("b_run"); see("academy/syllabus", "c_x"); p.tap("第 2 週", 900); p.shot("c_open")
        see("academy/class-x-money", "f_1"); fun up() { p.swipe(540f, 1500f, 540f, 700f, 260); p.pass(500) }
        p.tap("入帳當天先分", 2500); p.tap("收下", 1500); up(); p.tap("先保生活費，沒關係", 500); up(); p.tap("1,000", 500); up(); p.shot("f_1b"); p.tap("開始上課", 1200); p.shot("f_2"); p.tap("下一張", 900); p.shot("f_2b"); repeat(5) { p.tap("下一張", 700) }; p.shot("f_3"); p.tap("去練習", 1200); p.shot("f_4"); repeat(5) { up() }; p.tap("今天短一點，直接到出場券", 1200); p.shot("f_5"); see("academy/class-x-business", "g_1"); p.tap("講解", 900); p.shot("g_2")
        runBlocking { r.classStep(t, 10 + app.everley.lifaos.data.content.Campus.PICKS.indexOf("business"), "business", "business-1", "step" to "3") }; see("academy", "a_z"); see("academy/class-x-business", "g_3")
        println("errors ${p.errors.size}"); File(p.out, "errors.txt").writeText(p.errors.joinToString("\n\n")); assertTrue(p.errors.isEmpty())
    }
}
