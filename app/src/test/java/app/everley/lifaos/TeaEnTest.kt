package app.everley.lifaos

import app.everley.lifaos.data.content.TeaEn
import app.everley.lifaos.ui.i18n.Lang
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** 用英文打字：需要小心的字一定接得住，平常的話不要亂跳。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TeaEnTest {
    @Test fun care() {
        listOf("I want to die", "i don’t want to live anymore", "I don't want to be here", "thinking about suicide", "I want to hurt myself", "everyone would be better off without me", "I can't go on", "I just want to disappear", "end it all", "I wanna die").forEach { assertTrue(it, TeaEn.crisis(it)) }
        listOf("this boss is killing me", "I'm dying of laughter", "the deadline is tomorrow", "my phone died", "I cut my hair", "I want to live by the sea", "good night").forEach { assertFalse(it, TeaEn.crisis(it)) }
        assertTrue(TeaEn.wantsDrink("I want a drink so badly")); assertTrue(TeaEn.wantsDrink("craving alcohol")); assertFalse(TeaEn.wantsDrink("let's drink tea"))
    }
    @Test fun understand() {
        fun has(t: String, k: String) = assertTrue("$t → $k ${TeaEn.hits(t)}", k in TeaEn.hits(t))
        has("I'm so tired today", "tired"); has("i feel anxious", "anxious"); has("good morning!", "morning"); has("saw an egret", "bird"); has("my commission client is late", "commission"); has("thank you Rainne", "thanks")
        assertEquals("walk", TeaEn.invite("shall we go for a walk?")); assertTrue(TeaEn.asksNow("what are you doing?"))
    }
    @Test fun words() {
        Lang.source = { File("src/main/assets/en/ui.tsv").readText() }
        assertEquals("7 more behind", Lang.toEn("還有 7 件在後面")); assertEquals("until around 19:19", Lang.toEn("到 19:19 左右")); assertEquals("Hojicha, not repaired yet", Lang.toEn("焙茶，還沒修"))
        assertTrue(TeaEn.hears("累,煩,不好,差,難", "I'm a bit tired")); assertTrue(TeaEn.picks("給夜鷺", "for the night heron"))
        val own = "我今天和小桃去河邊，風很大。"; assertEquals(own, Lang.toEn(own))
    }
}
