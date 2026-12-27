package app.everley.lifaos

import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 真的去用：點、滑、打字，把 15 版新做的功能走一遍。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class DoTest {
    private val p = Phone(File(System.getProperty("shots")!!, "do"))
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); p.shot(name) }
    private fun up() = p.swipe(540f, 1700f, 540f, 700f, 260)
    @Test fun look() {
        p.start(); calm(26); p.go("settings", 3000); p.shot("s_set"); println("→ " + p.texts().take(60))
        p.tap("特大", 1800); listOf("home", "vocab", "vocab/cards", "calendar", "tea", "dice", "wallet", "guild", "tulpa", "tarot", "insight", "bounty", "settings").forEach { see(it, "j_big_${it.replace('/', '_')}", 4500) }
        p.tap("標準", 1200); p.go("home", 1500); p.shot("j_z")
        println("errors ${p.errors.size}"); assertTrue(p.errors.isEmpty())
    }
    /** 第二輪：換了字級、暗色，還有要真的用手指的地方。 */
    @Test fun touch() {
        p.start(); calm(26)
        p.go("settings", 3000); p.tap("黃昏星空", 1500); listOf("home", "vocab", "calendar", "tea", "dice", "guild", "tarot", "tulpa", "books", "wallet").forEach { see(it, "k_dark_$it", 4500) }
        p.go("settings", 3000); p.tap("島嶼晨光", 1000); p.tap("特大", 1800); listOf("home", "vocab", "calendar", "tea", "dice", "wallet", "guild", "tulpa").forEach { see(it, "j_big_$it", 4500) }
        p.go("settings", 3000); p.tap("標準", 1200)
        p.go("guild", 2500); p.tap("找東西", 1500); p.type("moon"); p.pass(4000); p.shot("m0_search"); p.back(); p.back()
        see("dice", "n0_dice", 5000); p.swipe(540f, 1270f, 640f, 1050f, 160); p.shot("n1_mid"); p.pass(6000); p.shot("n2_rest"); p.tap("擲", 500); p.shot("n3_mid"); p.pass(6000); p.shot("n4_rest")
        see("tarot", "o0", 4000); p.swipe(540f, 1300f, 540f, 1300f, 60); p.pass(2500); p.shot("o1"); p.pass(5000); p.shot("o2"); repeat(3) { p.swipe(540f, 1300f, 540f, 1300f, 60); p.pass(2500); p.shot("o3_$it") }
        see("tarot/spread", "o4", 3000); see("witch", "o5_witch", 4000); see("witch/recipes", "o6_recipes", 3000)
        see("tulpa", "p0"); p.swipe(630f, 690f, 630f, 690f, 60); p.pass(2500); p.shot("p1_land")
        see("tea/map", "q0_map", 5000); see("tea/album", "q1_album", 9000); see("tea", "q2_tea", 9000); see("tea/call", "q3_call", 9000)
        see("catalog", "r0_catalog", 9000); see("shop", "r1_shop", 9000); see("school", "r2_school", 9000); see("pockets", "r3_pockets", 6000); see("garden", "r4_garden", 9000); see("boss", "r5_boss", 9000); see("gacha", "r6_gacha", 9000)
        File(p.out, "errors.txt").writeText(p.errors.joinToString("\n\n")); println("errors ${p.errors.size}"); assertTrue("${p.errors.size} 個錯", p.errors.isEmpty())
    }
    @Test fun use() {
        p.start(); calm(26); p.shot("a0_home"); up(); p.shot("a1_home"); up(); p.shot("a2_home")
        // 選中的膠囊有沒有畫出來：等久一點再拍一次
        p.go("guild", 1500); p.shot("a3_g1"); p.pass(4000); p.shot("a3_g2")
        p.go("home"); p.tap("找東西"); p.type("moon"); p.pass(2500); p.shot("b1_search"); p.back(); p.back()
        p.go("guild"); p.tap("這一頁能做什麼"); p.shot("b2_help"); p.back()
        see("settings/storage", "b3_storage", 4000); see("settings", "b4_settings")
        // 英文
        see("vocab", "c0_today"); up(); p.shot("c1_today2"); see("vocab/read", "c2_read"); see("vocab/test", "c3_test0"); p.tap("開始", 2500); p.shot("c4_test")
        see("vocab/use", "c5_use0"); p.type("She have two advices."); p.pass(2000); p.shot("c5_use"); see("vocab/hear", "c6_hear"); p.tap("跟讀", 4000); p.shot("c7_shadow"); see("vocab/cards", "c8_cards"); see("vocab/words", "c9_words")
        // 霖蘅
        see("tulpa", "d0_her"); p.tap("練習"); p.shot("d1_do"); p.tap("開始", 3000); p.shot("d2_stage"); repeat(6) { p.tap("下一步", 700) }; p.shot("d3_heard"); p.tap("有點像"); p.tap("記下來", 2500); p.shot("d4_done"); calm(4)
        p.go("tulpa"); p.tap("仙境", 1800); p.shot("d5_land"); p.tap("回憶", 1800); p.shot("d6_past")
        // 茶話
        see("tea", "e0_tea", 4000); see("tea/album", "e1_album"); see("tea/map", "e2_map", 3500); see("tea/call", "e3_calls"); see("tea/chat", "e4_chat", 3000); up(); p.shot("e4_chat2"); see("tea/together", "e5_together")
        // 骰子、塔羅、巫術
        see("dice", "f0_dice", 4000); p.swipe(540f, 900f, 700f, 500f, 180); p.pass(4500); p.shot("f1_thrown"); see("dice/solo", "f2_solo"); see("dice/camp", "f3_camp")
        see("tarot", "g0_tarot"); p.tap("點一下，洗今天的牌", 7000); p.shot("g1_table"); p.swipe(400f, 1100f, 800f, 1150f, 300); p.pass(4000); p.shot("g2_after"); see("witch", "g3_witch"); see("witch/book", "g4_book")
        // 日曆、筆記、書
        see("calendar", "h0_month"); p.tap("週", 1800); p.shot("h1_week"); p.tap("日", 1800); p.shot("h2_day")
        see("notes", "h3_notes"); p.tap("新的一本", 2000); p.shot("h4_new"); see("books", "h5_books")
        // 出門、人、分析、工作
        listOf("outing", "people", "insight", "skills", "kit/album", "bounty", "oc", "art", "fragments", "wallet").forEachIndexed { i, r -> see(r, "i${i}_${r.replace('/', '_')}"); up(); p.shot("i${i}_${r.replace('/', '_')}_2") }
        // 大字、暗色
        p.go("settings"); if (p.tap("特大", 1800)) { listOf("home", "vocab", "calendar", "tea", "dice", "wallet").forEach { see(it, "j_big_$it") }; p.go("settings"); p.tap("標準", 1200) }
        p.go("settings"); if (p.tap("黃昏星空", 1500)) listOf("home", "vocab", "calendar", "tea", "dice", "guild", "tarot").forEach { see(it, "k_dark_$it") }
        File(p.out, "errors.txt").writeText(p.errors.joinToString("\n\n")); println("errors ${p.errors.size}"); assertTrue("${p.errors.size} 個錯", p.errors.isEmpty())
    }
}
