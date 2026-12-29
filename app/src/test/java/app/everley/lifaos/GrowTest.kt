package app.everley.lifaos

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 卡片展開之後，下面的卡要讓位，不能疊在一起。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class GrowTest {
    private val p = Phone(File(System.getProperty("shots")!!, "grow"))
    @Test fun grow() {
        p.start(); repeat(22) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
        p.go("guild", 1500); p.swipe(845f, 865f, 845f, 865f, 40); listOf(60L, 120L, 200L, 1500L, 3000L).forEachIndexed { i, t -> p.pass(t); p.shot("g$i") }
        p.swipe(200f, 1500f, 200f, 1300f, 200); p.pass(800); p.shot("g9")
        p.go("affirm", 1500); p.shot("a0"); println("→ 有更多 ${p.has("更多 17")}"); p.swipe(220f, 1300f, 220f, 1300f, 40); p.pass(1500); p.shot("a1"); println("→ errors ${p.errors.size}")
    }
}
