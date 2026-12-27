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
class WorkTest {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "wk")) }
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); p.shot(name) }
    @Test fun work() {
        assertEquals(30, app.everley.lifaos.data.content.Thirty.STEPS.size); assertTrue(closeDay(java.time.LocalDate.of(2027, 1, 29))); assertFalse(closeDay(java.time.LocalDate.of(2027, 1, 22)))
        val P = app.everley.lifaos.data.content.Posting; assertTrue(P.fit("好".repeat(700), listOf("獸設"), "Threads").length <= 500); assertEquals("你好\n\n#a", P.fit("你好", listOf("#a", "b"), "Threads"))
        p.start(); calm(22); val r = LifaApp.container(org.robolectric.RuntimeEnvironment.getApplication()).repository; val t = app.everley.lifaos.util.TimeUtil.today(); fun at(d: Long) = t.minusDays(d).atTime(14, 0).atZone(app.everley.lifaos.util.TimeUtil.zone).toOffsetDateTime().toString()
        runBlocking {
            listOf("posted", "accepted", "deposit", "drawing", "confirm", "final", "paid").forEachIndexed { i, s -> r.save(BountyEntity("tb$i", "委託 ${i + 1} 號的頭像", "小雨$i", platform = "Threads", priceTwd = 1200L + i * 300, depositTwd = 500, stage = s, due = "${t.plusDays(i * 2L)}", updatedAt = at(1))) }
            r.save(BountyEntity("tbz", "半身委託", "阿月", priceTwd = 2400, stage = "delivered", sealedAt = at(14), updatedAt = at(14)))
            val st = listOf("草稿", "上色", "上架", "上架", "賣出", "賣出", "賣出", "賣出", "賣出", "賣出"); st.forEachIndexed { i, s -> r.save(RecordEntity("td$i", Rec.DESIGN, "孩子 ${i + 1}", state = s, num2 = 800.0 + i * 90, num = if (i > 3) 4.5 else 0.0, at = at(30L - i), updatedAt = at(i.toLong())).with("sp" to listOf("shell", "puff", "plush")[i % 3], "buyer" to if (i > 3) "阿月" else "", "host" to if (i > 3) "阿月" else "", "soldAt" to if (i > 3) at(if (i == 9) 15 else (i - 3).toLong()) else "", "sentAt" to if (i == 9) at(15) else "", "flow" to when (i) { 4 -> "wait"; 5 -> "check"; 6 -> "paid"; else -> if (i > 6) "sent" else "" })) }
            val c = Cases.of(r.database.bountyDao().getAll(), r.database.recordDao().getKind(Rec.DESIGN), emptyList(), emptyList()); println("→ " + c.joinToString { "${it.lane.zh}:${it.title}:${it.act}" }); assertTrue(c.any { it.lane == Lane.BACK && it.job }); assertTrue(c.any { it.lane == Lane.BACK && !it.job })
            val s = r.shop(); println("→ 收入 ${s.income} 成交率 ${s.rate} 均價 ${s.price} 時薪 ${s.hourly} 還要 ${s.need} 一週 ${s.perWeek} 還會進來 ${s.coming}"); println("→ 排了 ${r.planFill()} 則，再按 ${r.planFill()} 則")
            c.first { it.title.startsWith("委託 4") }.let { x -> r.caseNext(x); assertEquals("confirm", r.database.bountyDao().getById("tb3")!!.stage) }
        }
        listOf("atelier/case" to "a_case", "atelier/shop" to "b_shop", "atelier/plan" to "c_plan", "museum" to "d_mus", "guild/main30" to "e_30", "settings/links" to "f_link", "atelier/review:m" to "g_rev", "clients" to "h_cli").forEach { (a, b) -> see(a, b) }
        see("atelier/case", "a_case2"); p.swipe(540f, 1700f, 540f, 500f, 260); p.pass(600); p.shot("a_case3"); see("guild/main30", "e_x"); p.tap("開始第一件", 1500); p.shot("e_31"); p.tap("做好了", 2500); p.shot("e_32")
        see("atelier/plan", "c_y"); p.tap("一張半成品", 1200); p.shot("c_sheet"); see("settings/links", "f_y"); repeat(3) { p.swipe(540f, 1700f, 540f, 500f, 260); p.pass(600); p.shot("f_link${it + 2}") }
        println("errors ${p.errors.size}"); File(p.out, "errors.txt").writeText(p.errors.joinToString("\n\n")); assertTrue(p.errors.isEmpty())
    }
}
