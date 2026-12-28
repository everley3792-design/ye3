package app.everley.lifaos

import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.screens.home.News
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** 21.5–21.7：年曆到年底、帶路、下週先看這裡、學生證和年鑑。LIFAD 只在測試副本裡有作用。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class Next217Test {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "n217")) }
    private val ctx0 get() = org.robolectric.RuntimeEnvironment.getApplication()
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun ok() { var k = 0; while (p.has("收下") && k++ < 4) p.tap("收下", 700) }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); ok(); p.shot(name) }
    private fun down(n: Int) { repeat(n) { p.swipe(200f, 760f, 200f, 380f, 200) }; p.pass(500) }
    private fun L(s: String) = LocalDate.parse(s)
    private fun end() { System.clearProperty("LIFAD"); println("→ errors ${p.errors.size} ${p.errors.firstOrNull()?.take(900)}") }
    private suspend fun LifaRepository.enroll() { save(RecordEntity(Ac.ME, Ac.ME, "Everley").with("since" to "2026-12-01", "load" to "4", "elA" to "chardes", "elB" to "wonder", "club" to "film", "club2" to "occult", "enrolled" to "x")); fullDay() }

    @Test fun data() {
        p.start(); calm(4); val r = LifaApp.container(ctx0).repository
        val all = Almanac.all; println("→ 年曆 ${all.size} 每月 ${(1..12).map { m -> all.count { it.from.monthValue == m } }} 考試 ${all.count { it.exam }}")
        println("→ 新題 ${all.filter { it.exam && it.from.monthValue > 6 }.map { it.asks.size }}")
        runBlocking { r.enroll(); listOf("2027-01-31", "2027-02-28", "2027-05-23", "2027-07-11", "2027-10-24").forEach { s -> val d = L(s); val t = r.timeline(d.plusDays(1), d.plusDays(7)); println("→ 下週 $s ${t.size} " + t.filter { it.id.startsWith("ag:campus") || it.id.startsWith("ag:alm") }.map { it.title }) } }
        // 年曆不和學校的考試週撞在一起
        println("→ 撞期 " + all.filter { e -> e.exam.not() && Campus.around(e.from).any { it.kind == "exam" && it.on(e.from) } }.map { it.from.toString() + it.zh })
        println("→ 商業 ${Academy.course("business")!!.lessons.size} ${Academy.course("business")!!.lessons.takeLast(3).map { l -> l.zh + l.all.size }}"); println("→ 新的 ${News.size}"); end()
    }

    @Test fun screens() {
        System.setProperty("LIFAD", "2027-02-07"); p.start(); calm(22); val r = LifaApp.container(ctx0).repository; runBlocking { r.enroll() }
        see("today", "a1"); down(1); p.shot("a2"); see("academy", "b1"); see("academy/keep", "b2"); p.swipe(540f, 850f, 540f, 850f, 40); p.pass(1500); p.shot("b3"); p.swipe(540f, 850f, 540f, 850f, 40); p.pass(1200); down(2); p.shot("b4"); see("bounty", "c1"); see("atelier/launch", "c2"); see("academy/exam", "c3"); p.tap("我會了", 1200); p.shot("c4")
        System.setProperty("LIFAD", "2027-05-30"); see("academy/keep", "d1"); down(3); p.shot("d2"); down(3); p.shot("d3")
        listOf("2027-07-20", "2027-09-15", "2027-10-26", "2027-12-31").forEachIndexed { i, s -> System.setProperty("LIFAD", s); see("almanac", "e$i"); down(2); p.shot("e${i}b") }; see("almanac/2027-10-27", "f1"); down(3); p.shot("f2"); see("home", "g1"); runBlocking { val db = LifaApp.container(ctx0).database; listOf("狐耳旅人的全身設計", "Q 版頭像兩個", "書籤").forEachIndexed { i, n -> db.bountyDao().upsert(BountyEntity("tb$i", n, client = "客人", priceTwd = 2400, depositPaid = true, stage = BountyStage.DRAWING, due = "2027-12-3$i", updatedAt = TimeUtil.nowIso())) } }; see("atelier", "g2"); end()
    }

    /** 走廊：分宿舍、公布欄、校刊、導師信、置物櫃；寬字體和英文各看一次 */
    @Test fun hall() {
        System.setProperty("LIFAD", "2027-03-17"); p.start(); calm(22); val r = LifaApp.container(ctx0).repository; runBlocking { r.enroll() }
        println("→ 走廊 ${SchoolDaily.houses.size} ${SchoolDaily.asks.map { it.picks.size }} ${SchoolDaily.papers.map { it.n }} ${SchoolDaily.letters.size} ${SchoolDaily.plans.map { it.month }} ${SchoolDaily.notes.size} 缺 ${(SchoolDaily.papers.map { it.who } + SchoolDaily.notes.map { it.first }).filter { w -> School.people.none { it.id == w } }}")
        println("→ 週 ${listOf("2026-12-29", "2027-01-05", "2027-01-11", "2027-02-05", "2027-03-10", "2027-05-20", "2027-06-10", "2027-07-20", "2027-09-06").map { it + "=" + SchoolDaily.week(L(it)) }}")
        see("academy/hall", "h1"); p.tap("去分宿舍", 1200); p.shot("h2"); repeat(6) { k -> val t = SchoolDaily.asks[k].picks[2].first; p.tap(t.take(12), 700) }; p.shot("h3"); p.tap("搬進去", 1500); p.shot("h4"); down(2); p.shot("h5"); p.tap("打開這一期", 1300); p.shot("h6"); p.back(); down(2); p.shot("h7"); down(3); p.shot("h8")
        app.everley.lifaos.ui.i18n.Lang.set(ctx0, true); see("academy/hall", "h9"); down(3); p.shot("ha"); down(3); p.shot("hb"); app.everley.lifaos.ui.i18n.Lang.set(ctx0, false); end()
    }

    @Test fun english() {
        System.setProperty("LIFAD", "2027-02-07"); p.start(); calm(20); app.everley.lifaos.ui.i18n.Lang.set(ctx0, true); runBlocking { LifaApp.container(ctx0).repository.enroll() }
        see("today", "z1"); down(1); p.shot("z2"); see("academy", "z3"); see("academy/keep", "z4"); see("bounty", "z5"); see("atelier/launch", "z6"); see("academy/exam", "z7"); see("almanac", "z8"); see("home", "z9"); app.everley.lifaos.ui.i18n.Lang.set(ctx0, false); end()
    }
}
