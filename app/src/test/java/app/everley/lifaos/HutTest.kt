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
class HutTest {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "hut")) }
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); p.shot(name) }
    @Test fun hut() {
        assertEquals(app.everley.lifaos.data.content.WitchBook.RUNES.size, app.everley.lifaos.data.content.HutBook.RUNE_TASK.size); (1..12).forEach { app.everley.lifaos.data.content.HutBook.stars(it, it, it) }
        p.start(); calm(23); see("witch", "a_hut", 2500); see("shifting", "f_sh"); see("telekinesis", "f_tk")
        see("witch", "a_1"); p.tap("盧恩石", 1500); p.shot("b_bag")
        p.swipe(400f, 1000f, 700f, 1250f, 900); p.pass(400); p.shot("b_feel"); p.tap("就這一顆", 1800); p.shot("b_got"); p.swipe(540f, 1700f, 540f, 700f, 260); p.pass(700); p.shot("b_keep")
        see("witch", "a_2"); p.tap("盧恩石", 900); p.tap("撒在布上", 900); p.shot("c_cloth"); p.tap("幫我撒", 350); p.shot("c_fly"); p.pass(4500); p.shot("c_rest"); p.swipe(540f, 1900f, 540f, 700f, 260); p.pass(700); p.shot("c_read")
        see("witch", "a_3"); p.tap("茶葉", 900); p.shot("d_tea"); repeat(9) { i -> p.swipe(540f + 260f, 1050f, 540f, 1310f, 160); p.swipe(540f, 1310f, 280f, 1050f, 160); p.swipe(280f, 1050f, 540f, 790f, 160); p.swipe(540f, 790f, 800f, 1050f, 160) }; p.shot("d_tea2"); p.tap("倒扣", 2500); p.shot("d_tea3"); p.tap("鳥", 500); p.shot("d_tea4")
        see("witch", "a_4"); p.tap("占星骰", 900); p.tap("丟三顆十二面骰", 1500); p.shot("e_dice"); p.swipe(540f, 1300f, 700f, 700f, 120); p.pass(5000); p.shot("e_dice2"); p.tap("好了", 900); p.shot("e_dice3")
        println("errors ${p.errors.size}"); File(p.out, "errors.txt").writeText(p.errors.joinToString("\n\n")); assertTrue(p.errors.isEmpty())
    }
}
