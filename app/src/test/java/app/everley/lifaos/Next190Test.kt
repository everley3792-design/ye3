package app.everley.lifaos

import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** 19.0 開學 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class Next190Test {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "n19")) }
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun ok() { var k = 0; while (p.has("收下") && k++ < 4) p.tap("收下", 700) }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); ok(); p.shot(name) }

    private fun down(n: Int) { repeat(n / 400 + 1) { p.swipe(200f, 760f, 200f, 380f, 200) }; p.pass(500) }

    @Test fun data() {
        p.start()
        println("→ 科目 ${Academy.courses.size} 課 ${Academy.courses.sumOf { it.lessons.size }} 題 ${Academy.courses.sumOf { c -> c.lessons.sumOf { it.all.size } }}")
        Academy.courses.forEach { c -> c.lessons.filter { it.asks.size < 2 || it.text.isEmpty() || it.asks.any { a -> a.picks.size < 3 || a.right !in a.picks.indices } }.forEach { println("!! ${it.id} ${it.asks.size}") } }
        val keys = Academy.courses.map { it.id }.toSet() + Academy.courses.flatMap { it.lessons }.map { it.id }; Videos.all.filter { it.key !in keys }.forEach { println("!! 影片對不到課 ${it.key} ${it.title}") }
        Academy.courses.forEach { c -> println("→ ${c.zh} 影片 ${Videos.all.count { it.key == c.id || it.key.startsWith(c.id + "-") }}") }
        val a = LocalDate.of(2027, 1, 4); (0..5).forEach { i -> val d = a.plusDays(i.toLong()); println("→ $d ${Campus.day(d, 4).map { it.zh }} 選修 ${Campus.elective(d)}") }; println("→ 14週後的六 ${Campus.elective(a.plusDays(12))}")
        var d = LocalDate.of(2026, 12, 1); var last = ""; while (d < LocalDate.of(2028, 2, 1)) { val t = Campus.term(d); if (t.zh + t.from != last) { println("→ ${t.zh} ${t.from}–${t.to} ${t.weeks}週"); last = t.zh + t.from }; d = d.plusDays(1) }
        listOf(2027, 2028).forEach { y -> println("→ $y " + Campus.events(y).joinToString { "${it.from}${it.zh}" }) }
        val s1 = Syllabus.of(a, 4); val s2 = Syllabus.of(LocalDate.of(2027, 4, 19), 4)
        Academy.courses.forEach { c -> val x = s1.filter { it.course == c.id }; val y = s2.filter { it.course == c.id }; println("→ ${c.zh} 上學期 ${x.size} 節 ${x.mapNotNull { it.lesson?.n }.distinct()}　下學期 ${y.size} 節 ${y.mapNotNull { it.lesson?.n }.distinct()}") }
        Ged.papers.forEach { println("→ ${it.zh} ${Ged.pick(it, 5).size} 題 ${Ged.pick(it, 5).map { x -> x.second.q }.toSet().size}") }
        listOf("https://youtu.be/dQw4w9WgXcQ?t=3", "https://www.youtube.com/playlist?list=PL8dPuuaLjXtO65LeD2p4_Sb5XQ51par_b", "https://www.bilibili.com/video/BV1xx411c7mD/", "https://www.netflix.com/title/81435684", "哈囉").forEach { println("→ $it ${Videos.parse(it)}") }
        println("→ 通過 ${Ged.pass(listOf(50.0, 60.0, 70.0, 60.0, 60.0))} ${Ged.pass(listOf(49.0, 80.0, 80.0, 80.0, 80.0))} 停點 ${Vi.stops(600, 0)} ${Vi.stops(4000, 100)}")
    }

    @Test fun screens() {
        p.start(); calm(22); val cx = org.robolectric.RuntimeEnvironment.getApplication(); val r = LifaApp.container(cx).repository; val dao = LifaApp.container(cx).database.recordDao(); val td = app.everley.lifaos.util.TimeUtil.today(); val z = app.everley.lifaos.util.TimeUtil.nowIso()
        runBlocking { r.save(RecordEntity(Ac.ME, Ac.ME, "Everley").with("since" to "2026-12-01", "load" to "2")); r.save(RecordEntity("al_nature-1", Ac.LESSON, "看清楚再命名", refId = "nature-1", tag = "nature", state = "done", num = 0.9, at = td.minusDays(1).toString() + "T20:00:00+08:00")); r.save(RecordEntity("al_math-1", Ac.LESSON, "數學一", refId = "math-1", tag = "math", state = "done", num = 1.0, at = td.minusDays(8).toString() + "T20:00:00+08:00").with("rv" to "1")) }
        see("academy", "a"); p.tap("排四節", 1500); ok(); println("→ load ${runBlocking { dao.getById(Ac.ME)?.d("load") }}"); down(700); p.shot("a2"); down(900); p.shot("a3")
        see("academy/test-rev", "b"); println("→ 複習題 ${p.texts().take(9)}")
        see("academy/class-x-nature", "c"); down(1200); p.shot("c2"); p.tap("今天上 10 分鐘版", 1500); p.shot("c3"); p.tap("看完了，下課", 1200); p.shot("c4")
        see("academy/videos", "d"); p.tap("奧術 Arcane", 900); p.shot("d1"); p.tap("交", 1200); p.shot("d2"); see("home", "x"); see("academy/videos", "d"); p.tap("自己加的課", 900); p.tap("加一門自己的課", 900); p.shot("d3"); see("home", "x"); see("academy/videos", "d"); p.tap("影片庫", 900); p.shot("d4"); p.tap("博物學", 1200); p.shot("d5")
        see("academy/lesson-film-1", "e"); down(500); p.shot("e2")
        see("academy/syllabus", "f"); down(500); p.shot("f2")
        see("academy/report", "g"); see("academy/ged", "h"); p.tap("開始一次模擬考", 1200); p.shot("h1"); p.tap("國文", 1500); p.shot("h2"); down(700); p.shot("h3"); p.tap("交卷", 900); p.shot("h4")
        runBlocking { dao.getKind("ac_ged").firstOrNull()?.let { x -> dao.upsert(x.copy(state = "done", num = 63.0).with(*Ged.papers.flatMap { q -> listOf("s_${q.id}" to "63", "a_${q.id}" to "1,2,1", "m_${q.id}" to "55") }.toTypedArray())) } }
        see("academy/ged", "i"); p.tap("今天", 1200); p.shot("i1")
        runBlocking { r.save(RecordEntity("aw1", Ac.WORK, "看清楚再命名", "I saw a pigeon.", refId = "nature-1", tag = "lore", at = td.minusDays(1).toString() + "T20:00:00+08:00").with("task" to "觀察三分鐘", "back" to "## 做得好\n有寫\n## 可以改\n加一個數字", "by" to "offline", "round" to "1")) }
        see("academy/works", "j"); p.tap("改第二次", 1200); p.shot("j1"); see("today", "k"); println("→ 今天 ${p.texts().filter { "複習" in it || "第二次" in it || "上課" in it }}")
        println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(600)}")
    }
}
