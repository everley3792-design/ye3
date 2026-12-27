package app.everley.lifaos

import app.everley.lifaos.data.content.*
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
import java.time.LocalDateTime

/** 17.1：時間表、課表、Boss、兔子、這一餐、模板和競標台。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class Next17Test {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "n17")) }
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); p.shot(name) }
    private fun up(n: Int = 1) = repeat(n) { p.swipe(540f, 1700f, 540f, 500f, 260); p.pass(500) }
    private fun bid(n: Double, t: LocalDateTime) = RecordEntity("b$n", St.BID, "甲$n", num = n, at = t.toString())

    @Test fun rules() {
        val t = LocalDateTime.of(2027, 1, 6, 15, 0); val end = t.plusHours(24)
        Auction.state(500.0, 0.0, end, listOf(bid(500.0, t.plusHours(1)), bid(700.0, end.minusMinutes(3))), t.plusHours(2)).let { assertEquals(1, it.more); assertEquals(end.plusMinutes(10), it.end) }
        Auction.state(500.0, 0.0, end, listOf(bid(500.0, end.minusMinutes(3)), bid(600.0, end.plusMinutes(5)), bid(800.0, end.plusMinutes(40))), end.plusHours(1)).let { assertEquals(2, it.more); assertEquals(end.plusMinutes(20), it.end); assertTrue(it.over) }
        Auction.state(500.0, 3000.0, end, listOf(bid(3000.0, t.plusHours(3))), t.plusHours(3)).let { assertTrue(it.hit && it.over); assertEquals(t.plusHours(3), it.end) }
        assertEquals(t.plusHours(25), Auction.state(500.0, 0.0, null, listOf(bid(500.0, t.plusHours(1))), t.plusHours(2)).end)
        assertEquals("", Auction.check(500.0, 500.0, 0.0, null)); assertEquals("", Auction.check(800.0, 500.0, 0.0, 700.0)); assertTrue(Auction.check(750.0, 500.0, 0.0, 700.0).isNotBlank()); assertTrue("一標" in Auction.check(850.0, 500.0, 0.0, 700.0)); assertEquals("", Auction.check(3050.0, 500.0, 3000.0, 700.0))
        val set = RecordEntity(Adopt.SET, "meta"); val d = RecordEntity("d", Rec.DESIGN, "霧莓", "愛睡覺", num2 = 800.0, state = "上架", data = mapOf("sp" to "puff", "no" to "023", "way" to "bid", "cap" to "3000", "idea" to "想被記得"))
        Adopt.TPLS.forEach { x -> val s = Adopt.text(x.key, d, set, "", end, 9); println("———— ${x.key}\n$s"); assertFalse(x.key + s, Regex("\\{[^}]+\\}").containsMatchIn(s)) }
        val shell = d.copy(title = "雨傘狐", body = "", data = mapOf("sp" to "shell", "way" to "sale")); val s = Adopt.text("dc_sale", shell, set, "", null, 9); println("———— shell\n$s"); assertFalse("小設定" in s || "物種設定" in s || "圖鑑：" in s)
        val w = Adopt.text("win", d.copy(state = "賣出").with("buyer" to "小雨", "lic" to "biz"), set.with("bank" to "TEST"), "", end, 20); println("———— win\n$w"); assertTrue("NT$1,600" in w && "晚安" in w && "TEST" in w)
    }

    @Test fun walk() {
        p.start(); calm(26); val c = LifaApp.container(org.robolectric.RuntimeEnvironment.getApplication()); val r = c.repository; val now = app.everley.lifaos.util.TimeUtil.nowIso()
        runBlocking {
            val ba = RecordEntity("ba1", Rec.BATCH, "雨天的茶點", num2 = 800.0, at = now); r.save(ba)
            r.save(RecordEntity("ds1", Rec.DESIGN, "霧莓", "愛睡覺，抱著傘不放", refId = "ba1", state = "上架", num2 = 800.0, at = now, updatedAt = now).with("sp" to "puff", "no" to "023", "way" to "bid", "cap" to "3000", "idea" to "想被記得"))
            r.save(RecordEntity("ds2", Rec.DESIGN, "雨傘狐", refId = "ba1", state = "上架", num2 = 1200.0, sortOrder = 1, at = now, updatedAt = now).with("sp" to "shell", "way" to "sale"))
            r.save(BountyEntity("bt9", "狐耳旅人全身", "小雨", priceTwd = 3500, depositTwd = 1500, stage = BountyStage.ACCEPTED, due = app.everley.lifaos.util.TimeUtil.today().plusDays(9).toString(), acceptedAt = now, updatedAt = now))
        }
        see("home", "a0_home", 4000); see("academy", "a1_letter"); up(2); p.tap("接受錄取", 2500); calm(4); see("academy", "a2_campus"); up(); p.shot("a3"); up(); p.shot("a4"); up(); p.shot("a5")
        see("home", "b0_home", 3500); up(); p.shot("b1_home"); see("today", "b2_today"); up(); p.shot("b3_today"); see("calendar", "b4_cal"); up(); p.shot("b5_cal")
        see("atelier/sell", "c0_sell"); p.tap("霧莓", 1500); p.shot("c1_bid"); p.type("阿澄", 0); p.type("800", 1); p.pass(400); p.shot("c2_bid"); p.tap("記下這一口", 1500); p.shot("c3_bid"); p.tap("文案", 1200); p.shot("c4_text"); p.tap("競標 1", 1200); p.tap("得標", 1500); p.shot("c5_win"); if (!p.tap("收好", 2000)) p.shot("c5b"); p.shot("c6_pay")
        repeat(3) { if (p.has("收下")) p.tap("收下", 1200) }; p.tap("收到了", 2500); p.shot("c7_paid"); repeat(3) { if (p.has("收下")) p.tap("收下", 1200) }; p.shot("c8"); p.tap("背景圖檔", 600); p.tap("透明圖檔", 600); p.tap("交件了", 1200); p.shot("c8b"); p.back(); see("atelier/sell", "c9_sell"); up(); p.shot("ca_sell"); see("atelier/calc", "cb"); up(2); p.shot("cc_split"); see("today", "cd_today")
        see("batch", "d0_batch"); listOf("life", "haven", "campus", "workshop", "manifest", "nest", "growth", "letters").forEach { see(it, "g_$it") };  see("boss", "d2_boss"); up(); p.shot("d3_boss"); p.tap("狐耳旅人", 1500); p.shot("d4_boss"); p.tap("收好", 2000); p.shot("d5_boss"); up(-0); see("bounty", "d6_bounty")
        see("timers", "e0_timers"); see("food", "e1_food"); up(); p.shot("e2_food"); see("pets", "e3_pets"); up(); p.shot("e4_pets"); see("affirm", "e5_aff"); see("tea", "f0_tea", 4000); p.tap("動靜", 1500); p.shot("f1_notif"); see("academy/prof", "f2_prof"); p.go("guild"); p.tap("找東西", 1500); p.type("開工"); p.pass(1500); p.shot("f3_seek"); p.type("奶茶 65"); p.pass(1500); p.shot("f3_seek2"); p.back(); see("weather", "f3_wea"); see("fortune", "f3_for"); see("vocab", "f3_voc"); see("stamps", "f3_st"); see("income", "f4_income"); see("clients", "f5_clients")
        println("errors ${p.errors.size}"); File(p.out, "errors.txt").writeText(p.errors.joinToString("\n\n")); assertTrue(p.errors.isEmpty())
    }
}
