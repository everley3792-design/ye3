package app.everley.lifaos.ui.components

import android.os.SystemClock
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.everley.lifaos.ui.art.IconArt
import app.everley.lifaos.ui.theme.LifaTheme
import kotlin.math.hypot
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/*
 * 手感：全 App 共用的動態語言。
 *  - 按下：立刻縮小（<100ms），放開彈回，帶一點過衝。
 *  - 選取：黃色選取框／滑動的膠囊，兩端用不同速度追過去，像水滴。
 *  - 進場：由上往下一格一格浮上來，間隔 24ms，超過 10 格就一起出現。
 *  - 開 App：從圖示的位置長出圓形，圖示彈到中間，再揭開內容。
 * 低刺激模式全部直接到終點。
 */

/** 按壓縮放：按下很快、放開有彈性。只動圖層，不觸發重組。 */
@Composable
fun Modifier.squish(source: InteractionSource, to: Float = 0.94f, enabled: Boolean = true): Modifier {
    val pressed by source.collectIsPressedAsState()
    val on = LifaTheme.motion.enabled && enabled
    val s = animateFloatAsState(if (pressed && on) to else 1f, if (pressed) spring(dampingRatio = 0.9f, stiffness = 1800f) else spring(dampingRatio = 0.42f, stiffness = 520f), label = "squish")
    return graphicsLayer { scaleX = s.value; scaleY = s.value }
}

/** 狀態列與導覽列的字：底色暗就用亮字。放在 Dialog 裡就改 Dialog 的視窗，不然改整個畫面的；離開時換回原本的。 */
@Composable
fun BarsTone(dark: Boolean) {
    val view = androidx.compose.ui.platform.LocalView.current
    val window = remember(view) {
        (view as? androidx.compose.ui.window.DialogWindowProvider ?: view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
            ?: generateSequence(view.context) { (it as? android.content.ContextWrapper)?.baseContext }.filterIsInstance<android.app.Activity>().firstOrNull()?.window
    }
    androidx.compose.runtime.DisposableEffect(window, dark) {
        val c = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, it.decorView) }
        val a = c?.isAppearanceLightStatusBars ?: true
        val b = c?.isAppearanceLightNavigationBars ?: true
        c?.isAppearanceLightStatusBars = !dark
        c?.isAppearanceLightNavigationBars = !dark
        onDispose { c?.isAppearanceLightStatusBars = a; c?.isAppearanceLightNavigationBars = b }
    }
}

/** 按住時浮出的黃色選取框（掌機游標的感覺）。 */
@Composable
fun Modifier.focusRing(source: InteractionSource, radius: Dp, gap: Dp = 4.dp): Modifier {
    val pressed by source.collectIsPressedAsState()
    val c = LifaTheme.colors.sel2
    val a = animateFloatAsState(if (pressed && LifaTheme.motion.enabled) 1f else 0f, tween(if (pressed) 60 else 260), label = "ring")
    return drawWithContent {
        drawContent()
        val v = a.value
        if (v > 0.01f) {
            val g = gap.toPx() + (1 - v) * 7.dp.toPx(); val w = 3.4.dp.toPx()
            drawRoundRect(c.copy(alpha = v), Offset(-g, -g), Size(size.width + g * 2, size.height + g * 2), CornerRadius(radius.toPx() + g), style = Stroke(w))
        }
    }
}

/** 兩端速度不同的滑動膠囊：回傳 (左, 右)。第一次直接就位。 */
class PillMotion {
    val left = Animatable(0f)
    val right = Animatable(0f)
    /** 已經就位、可以畫了（用 State，就位的那一刻會自動重畫） */
    var ready by androidx.compose.runtime.mutableStateOf(false)
}

@Composable
fun rememberPill(target: Pair<Int, Int>?): PillMotion {
    val m = remember { PillMotion() }
    val motion = LifaTheme.motion.enabled
    LaunchedEffect(target, motion) {
        val (x, w) = target ?: return@LaunchedEffect
        val l = x.toFloat(); val r = (x + w).toFloat()
        if (!m.ready || !motion) { m.left.snapTo(l); m.right.snapTo(r); m.ready = true; return@LaunchedEffect }
        val toRight = r > m.right.value
        val fast = spring<Float>(dampingRatio = 0.78f, stiffness = 900f); val slow = spring<Float>(dampingRatio = 0.82f, stiffness = 420f)
        launch { m.left.animateTo(l, if (toRight) slow else fast) }
        launch { m.right.animateTo(r, if (toRight) fast else slow) }
    }
    return m
}

/** 內容變多、變少時，卡片慢慢長大或收起來，下面的東西跟著讓位。動畫關掉就直接到定位 */
@Composable
fun Modifier.growSoft(): Modifier = if (LifaTheme.motion.enabled) this.animateContentSize(spring(dampingRatio = 0.86f, stiffness = 480f)) else this

/** 清單進場：包住 LazyListScope，前幾格依序浮上來；有 key 的項目換位置時會滑過去。 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
class StaggerScope(private val base: LazyListScope, private val born: Long, private val motion: Boolean) : LazyListScope by base {
    private var n = 0
    /** 同一份清單出現兩個一樣的 key 會讓整個 App 關掉。真的撞到了就幫後面那個改名，畫面照常 */
    private val used = HashSet<Any>()
    private fun safe(k: Any): Any { if (used.add(k)) return k; var i = 2; while (!used.add("$k#$i")) i++; return "$k#$i" }
    override fun item(key: Any?, contentType: Any?, content: @Composable LazyItemScope.() -> Unit) {
        val i = n++
        val at = born; val on = motion
        base.item(key?.let(::safe), contentType) { Entrance(i, at, on, key != null) { content() } }
    }

    override fun items(count: Int, key: ((index: Int) -> Any)?, contentType: (index: Int) -> Any?, itemContent: @Composable LazyItemScope.(index: Int) -> Unit) {
        val from = n; n += count
        val at = born; val on = motion
        val keys = key?.let { k -> List(count) { safe(k(it)) } }; base.items(count, keys?.let { l -> { i: Int -> l[i] } }, contentType) { i -> Entrance(from + i, at, on, key != null) { itemContent(i) } }
    }
}

@Composable
private fun LazyItemScope.Entrance(i: Int, born: Long, motion: Boolean, keyed: Boolean, content: @Composable () -> Unit) {
    val a = remember { Animatable(if (motion && SystemClock.uptimeMillis() - born < 420) 0f else 1f) }
    LaunchedEffect(Unit) { if (a.value < 1f) { delay(minOf(i, 10) * 24L); a.animateTo(1f, spring(dampingRatio = 0.74f, stiffness = 340f)) } }
    val move = if (keyed && motion) Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = spring(dampingRatio = 0.82f, stiffness = 420f, visibilityThreshold = IntOffset.VisibilityThreshold)) else Modifier
    Column(move.fillMaxWidth().graphicsLayer { val v = a.value; alpha = v.coerceIn(0f, 1f); translationY = (1 - v) * 30.dp.toPx(); val s = 0.96f + 0.04f * v; scaleX = s; scaleY = s }) { content() }
}

// ───────────────────────────── 從圖示長出來的開啟動畫 ─────────────────────────────

/** 記住剛剛點的圖示在哪裡、什麼顏色，開 App 的動畫從那裡長出來。 */
object Launcher {
    class Req(val at: Offset, val color: Color, val icon: String, val go: () -> Unit)
    val req = MutableStateFlow<Req?>(null)
}

@Composable
fun LauncherHost() {
    val req by Launcher.req.collectAsState()
    val motion = LifaTheme.motion.enabled
    val grow = remember { Animatable(0f) }
    val fade = remember { Animatable(0f) }
    val pop = remember { Animatable(0f) }
    LaunchedEffect(req) {
        val r = req ?: return@LaunchedEffect
        if (!motion) { r.go(); Launcher.req.value = null; return@LaunchedEffect }
        grow.snapTo(0f); fade.snapTo(1f); pop.snapTo(0f)
        launch { pop.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)) }
        grow.animateTo(1f, tween(250, easing = FastOutSlowInEasing))
        r.go()           // 整個蓋住的時候才換頁，看不到任何跳動
        delay(70)
        fade.animateTo(0f, tween(210))
        Launcher.req.value = null
    }
    val r = req ?: return
    if (!motion) return
    val ctx = LocalContext.current
    val size = 104.dp
    val center = remember { floatArrayOf(540f, 1000f) }
    val art = remember(r) { (IconArt.painter(ctx, r.icon, true) ?: IconArt.painter(ctx, r.icon)) }
    Box(Modifier.fillMaxSize().onSizeChanged { center[0] = it.width / 2f; center[1] = it.height * 0.44f }.graphicsLayer { alpha = fade.value }) {
        Canvas(Modifier.fillMaxSize()) {
            val full = hypot(maxOf(r.at.x, this.size.width - r.at.x), maxOf(r.at.y, this.size.height - r.at.y))
            drawCircle(r.color, 28.dp.toPx() + full * grow.value, r.at)
        }
        if (art != null) Image(
            art, null,
            Modifier.size(size).graphicsLayer {
                val v = pop.value
                val host = r.at
                // 從圖示位置飛到畫面中央
                translationX = host.x + (center[0] - host.x) * v - this.size.width / 2
                translationY = host.y + (center[1] - host.y) * v - this.size.height / 2
                val s = 0.42f + 0.58f * v
                scaleX = s; scaleY = s
            },
        )
    }
}

