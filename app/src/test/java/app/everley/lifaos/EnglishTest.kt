package app.everley.lifaos

import app.everley.lifaos.ui.i18n.Lang
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 整個 App 換成英文，每一頁打開看還有哪些字沒翻。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class EnglishTest {
    private val p = Phone(File(System.getProperty("shots")!!, "en"))
    private val left = LinkedHashMap<String, MutableList<String>>()
    private fun look(at: String) { p.texts().filter { Lang.hasHan(it) }.forEach { left.getOrPut(it) { ArrayList() } += at } }
    @Test fun walk() {
        Lang.set(RuntimeEnvironment.getApplication(), true)
        p.start(); look("first"); p.shot("000_first")
        repeat(26) { p.swipe(500f, 640f, 500f, 640f, 40); listOf("Thank you", "Take it", "Got it", "Put it away").forEach { t -> if (p.has(t)) p.tap(t) } }
        look("home"); p.shot("001_home")
        app.everley.lifaos.ui.navigation.AppRegistry.apps.forEach { a ->
            p.go(a.id, 1300); look(a.id); p.shot("1_${a.id}")
            p.swipe(540f, 1700f, 540f, 500f, 260); p.pass(300); look(a.id); p.swipe(540f, 1700f, 540f, 300f, 260); p.pass(300); look(a.id)
        }
        File(p.out, "han.txt").writeText(left.entries.joinToString("\n") { (k, v) -> v.distinct().take(3).joinToString(",") + "\t" + k.replace("\n", "\\n") })
        File(p.out, "errors.txt").writeText(p.errors.joinToString("\n\n")); assertTrue("${p.errors.size} 個錯", p.errors.isEmpty())
    }
}
