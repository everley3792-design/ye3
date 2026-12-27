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
class LinkTest {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "lk")) }
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); p.shot(name) }
    @Test fun link() {
        val d = java.time.LocalDate.of(2026, 12, 28); val b = handback("好的，整理如下：\n- 12/29（二） 線稿第三隻\n- 1/4 上課\n* 明天：回小雨\n1. 週四 發文\n這行不是\n- **寫規章**", d); println("→ " + b.joinToString { "${it.day} ${it.title}" }); assertEquals(5, b.size); assertEquals("2027-01-04", "${b[1].day}"); assertEquals("2026-12-31", "${b[3].day}"); assertEquals("寫規章", b[4].title)
        p.start(); calm(22); val r = LifaApp.container(org.robolectric.RuntimeEnvironment.getApplication()).repository; val t = app.everley.lifaos.util.TimeUtil.today(); fun at(x: Long, h: Int = 12) = t.minusDays(x).atTime(h, 30).atZone(app.everley.lifaos.util.TimeUtil.zone).toOffsetDateTime().toString()
        runBlocking { (0..8).forEach { i -> r.save(RecordEntity("po$i", St.POST, "貼文 $i", tag = if (i % 2 == 0) "Threads" else "Instagram", num = 200.0 + i * 40, num2 = (i % 3).toDouble(), at = at(i.toLong(), 8 + i), updatedAt = at(0)).with("kind" to listOf("過程", "成品", "日常")[i % 3])) }
            r.save(RecordEntity("mr1", REPLY, "ame_draws", "好可愛！請問委託還有開嗎？價格大概多少呢", refId = "123", tag = "threads", at = at(0)).with("post" to "po1")); r.save(RecordEntity("mr2", REPLY, "moon.tea", "喜歡這個配色", refId = "124", tag = "ig", at = at(1)).with("post" to "po2"))
            r.replyToCase("mr1"); val job = r.database.bountyDao().getAll().first { it.client == "ame_draws" }; r.save(job.copy(stage = "drawing", priceTwd = 2400, due = "${t.plusDays(3)}")); println("→ " + r.whatWorks("kind").joinToString { "${it.name} ${it.n} ${it.reach} ${it.asks} ${it.money}" }); assertEquals(2400.0, r.whatWorks("kind").first().money, .1); r.save(r.database.recordDao().getById("mr1")!!.copy(state = "")); r.planFill()
            val h = r.handoff(Pack.entries.toSet(), false); println("→ " + h); assertFalse("ame_draws" in h); println("→ 橋 " + r.bridgeItems(setOf("sale", "case", "class", "post"), false).joinToString { "${it.title} ${it.from}" }) }
        listOf("settings/links" to "a_l", "atelier/post" to "b_p", "atelier/reply" to "c_r", "academy/exam" to "d_x").forEach { (a, b) -> see(a, b) }
        see("settings/links", "a_x"); repeat(4) { p.swipe(540f, 1700f, 540f, 500f, 260); p.pass(600); p.shot("a_l${it + 2}") }; p.tap("包一份", 1200); p.shot("a_pack")
        see("atelier/reply", "c_x"); p.tap("@ame_draws", 1200); p.shot("c_sheet"); see("settings/links", "a_y"); repeat(2) { p.swipe(540f, 1700f, 540f, 500f, 260); p.pass(600) }; p.tap("連接", 1200); p.shot("a_tok")
        see("atelier/reply", "c_z", 2500)
        val pics = (0..3).map { i -> val b = android.graphics.Bitmap.createBitmap(600, 800, android.graphics.Bitmap.Config.ARGB_8888); b.eraseColor(android.graphics.Color.HSVToColor(floatArrayOf(i * 80f, .4f, .95f))); app.everley.lifaos.ui.components.PicStore.saveBitmap(b) }
        app.everley.lifaos.ui.screens.tea.TeaShare.put("今天畫了四張", pics); see("tea/compose/share", "e_c", 2500); p.tap("拼成一張", 1500); p.shot("e_col"); p.tap("就這樣拼", 1500); p.shot("e_done")
        runBlocking { val sp = app.everley.lifaos.data.local.entity.SocialPostEntity("lat", text = "排好的一則", state = "later", at = at(1, 0)); r.save(sp); r.teaTick(); assertEquals("live", r.database.socialPostDao().getById("lat")!!.state) }
        println("errors ${p.errors.size}"); File(p.out, "errors.txt").writeText(p.errors.joinToString("\n\n")); assertTrue(p.errors.isEmpty())
    }
}
