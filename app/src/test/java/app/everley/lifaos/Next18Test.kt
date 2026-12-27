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

/** 18.0：私訊、記憶本、聊天室。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class Next18Test {
    private val p by lazy { Phone(File(System.getProperty("shots")!!, "n18")) }
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); p.shot(name) }
    @Test fun tea() {
        p.start(); calm(26); val c = LifaApp.container(org.robolectric.RuntimeEnvironment.getApplication()); val r = c.repository
        see("tea/chat", "a0_chat", 4000)
        listOf("我最近想學做陶藝", "明天下午三點要跟編輯開會", "奶茶 65").forEachIndexed { i, s ->
            p.type(s); p.pass(300); p.tap("送出", 800); p.pass(26_000); p.shot("a${i + 1}_chat")
        }
        runBlocking { val a = r.herAnswer(SocialMessageEntity("x1", TeaWho.ME, "明天下午三點要跟編輯開會", at = app.everley.lifaos.util.TimeUtil.nowIso())); println("→ ${a.kind} ${a.lines} ${a.cards}"); r.save(SocialMessageEntity("x2", TeaWho.HER, "", postId = a.cards.firstOrNull().orEmpty(), at = app.everley.lifaos.util.TimeUtil.nowIso())); val b = r.herAnswer(SocialMessageEntity("x3", TeaWho.ME, "你還記得我說想學什麼嗎", at = app.everley.lifaos.util.TimeUtil.nowIso())); println("→ ${b.kind} ${b.lines}"); val v = r.herAnswer(SocialMessageEntity("x4", TeaWho.ME, "Lingo 今天都沒吃東西", at = app.everley.lifaos.util.TimeUtil.nowIso())); println("→ ${v.kind} ${v.lines} ${v.cards}"); assertEquals("vet", v.kind) }
        p.pass(1500); p.shot("b0_card"); p.tap("好", 1500); p.shot("b1_done"); p.tap("更多", 1200); p.shot("b2_more"); p.tap("記憶本", 1500); p.shot("b3_mem"); see("tea/rooms", "b4_rooms"); see("tea/room/morel", "b5_king"); p.type("今天好累喔"); p.pass(300); p.tap("送出", 800); p.pass(9000); p.shot("b6_king"); see("tea/her", "b7_her"); see("tea/chat", "b8_chat"); p.tap("找對話", 1200); p.type("陶藝"); p.pass(900); p.shot("b9_find")
        println("errors ${p.errors.size}"); File(p.out, "errors.txt").writeText(p.errors.joinToString("\n\n")); assertTrue(p.errors.isEmpty())
    }
}
