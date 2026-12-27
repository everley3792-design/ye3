package app.everley.lifaos

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.junit.Assert.assertTrue
import java.io.File

/** 每一個 App 都打開一次，拍照，看有沒有當掉。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class WalkTest {
    private val p = Phone(File(System.getProperty("shots")!!))
    @Test fun walk() {
        p.start(); p.shot("000_first")
        repeat(26) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
        p.shot("001_home")
        app.everley.lifaos.ui.navigation.AppRegistry.apps.forEach { a -> p.go(a.id, 1300); p.shot("1_${a.id}") }
        File(p.out, "errors.txt").writeText(p.errors.joinToString("\n\n")); assertTrue("${p.errors.size} 個錯", p.errors.isEmpty())
    }
}
