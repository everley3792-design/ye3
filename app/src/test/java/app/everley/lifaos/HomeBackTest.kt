package app.everley.lifaos

import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 從別的 App 回首頁：捲到一半的首頁，卡片不可以疊在一起。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class HomeBackTest {
    private val p = Phone(File(System.getProperty("shots")!!, "back"))
    @Test fun back() {
        p.start(); repeat(26) { p.swipe(500f, 640f, 500f, 640f, 40) }
        repeat(2) { p.swipe(540f, 1700f, 540f, 700f, 260); p.pass(900) }; p.shot("0")
        p.go("guild", 3000); p.go("home", 300); p.shot("1"); p.pass(200); p.shot("1b")
        listOf(600L, 1500L, 3000L, 6000L).forEachIndexed { i, t -> p.pass(t); p.shot("${i + 2}") }
        assertTrue(p.errors.isEmpty())
    }
}
