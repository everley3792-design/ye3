// File: app/src/main/java/app/everley/lifaos/ui/components/QuickMenu.kt
package app.everley.lifaos.ui.components

import androidx.compose.runtime.mutableIntStateOf
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.ui.pad.PadGrip
import app.everley.lifaos.ui.pad.PadMove
import app.everley.lifaos.ui.pad.padMode
import app.everley.lifaos.ui.theme.LifaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** 快速選單裡的一項。 */
class QuickItem(val label: String, val icon: String, val color: Color = Color.Unspecified, val action: () -> Unit)

/** 一次長按：是哪張卡、在畫面的哪裡、上面寫了什麼。圖片晚一兩格才會好。 */
class QuickSpec(val title: String, val text: String, val items: List<QuickItem>, val at: Rect, val common: Boolean) {
    var picture by mutableStateOf<Bitmap?>(null)
}

/** 長按任何卡片叫出來的選單。一次只會有一個。 */
object QuickMenu {
    var now by mutableStateOf<QuickSpec?>(null)
        private set
    private var last = 0L
    /** 主畫面的視窗；紙片和對話框裡的卡片不開選單，不然會被蓋在後面。 */
    internal var home: View? = null

    fun show(spec: QuickSpec): Boolean {
        val t = SystemClock.uptimeMillis()
        if (now != null || t - last < 400) return false
        last = t; now = spec
        return true
    }

    private val holds = HashSet<QuickHold>()
    internal fun add(q: QuickHold) { holds += q }
    internal fun remove(q: QuickHold) { holds -= q }

    /** 手把按住 A：選取框中心底下最小的那張卡打開選單。 */
    fun fireAt(x: Float, y: Float): Boolean {
        val hit = holds.mapNotNull { q -> q.at?.takeIf { it.isAttached }?.boundsInRoot()?.takeIf { it.contains(Offset(x, y)) }?.let { q to it } }.sortedBy { it.second.width * it.second.height }
        return hit.any { (q, b) -> q.fire(Offset(x - b.left, y - b.top)) }
    }

    fun close() { if (now != null) { now = null; last = SystemClock.uptimeMillis() } }
}

/** 收集這塊範圍裡看得到的字；手指底下剛好是輸入框的話回傳 null（那裡的長按要留給選字）。 */
private fun wordsIn(view: View, area: Rect, finger: Offset): List<String>? {
    val root = (view as? RootForTest)?.semanticsOwner?.unmergedRootSemanticsNode ?: return emptyList()
    val out = LinkedHashSet<String>()
    var field = false
    fun walk(n: SemanticsNode) {
        val b = n.boundsInRoot
        if (n !== root && !b.isEmpty && !b.overlaps(area)) return
        if (n.config.getOrNull(SemanticsActions.SetText) != null && b.contains(finger)) field = true
        if (area.contains(b.center)) n.config.getOrNull(SemanticsProperties.Text)?.forEach { t -> t.text.trim().takeIf { it.isNotEmpty() }?.let { out += it } }
        n.children.forEach(::walk)
    }
    runCatching { walk(root) }
    return if (field) null else out.toList()
}

/** 一張卡片的長按：外層負責截圖，內層負責聽手指。 */
class QuickHold internal constructor() {
    internal var at: LayoutCoordinates? = null
    internal var layer by mutableStateOf<GraphicsLayer?>(null)
    internal var fire: (Offset) -> Boolean = { false }
}

/**
 * [items] 放這張卡自己的動作；[common] 決定要不要附上「等一下提醒我、貼到茶話、傳成圖片、複製文字、放大看」。
 */
@Composable
fun rememberQuick(title: String = "", items: List<QuickItem> = emptyList(), common: Boolean = true): QuickHold {
    val view = LocalView.current
    val ctx = LocalContext.current
    val gc = LocalGraphicsContext.current
    val co = rememberCoroutineScope()
    val q = remember { QuickHold() }
    DisposableEffect(q) { QuickMenu.add(q); onDispose { QuickMenu.remove(q) } }
    q.fire = fire@{ finger ->
        val c = q.at?.takeIf { it.isAttached } ?: return@fire false
        if (items.isEmpty() && !common || view.rootView !== QuickMenu.home) return@fire false
        val area = c.boundsInRoot()
        val words = wordsIn(view, area, area.topLeft + finger) ?: return@fire false
        val spec = QuickSpec(title.ifBlank { words.firstOrNull().orEmpty() }, words.joinToString("\n"), items, area, common)
        if (!QuickMenu.show(spec)) return@fire false
        Haptics.stamp(ctx); SoundFx.play(Cue.POP)
        val l = gc.createGraphicsLayer()
        q.layer = l
        co.launch {
            withFrameNanos { }; withFrameNanos { }
            spec.picture = Snapper(l).bitmap()
            q.layer = null
            withFrameNanos { }
            gc.releaseGraphicsLayer(l)
        }
        true
    }
    return q
}

/** 放在最外層：記住位置，長按時把整張卡錄成一張圖。 */
fun Modifier.quickDraw(q: QuickHold): Modifier = onPlaced { q.at = it }.drawWithContent {
    val l = q.layer
    if (l == null) drawContent() else { l.record { this@drawWithContent.drawContent() }; drawLayer(l) }
}

/** 放在點擊的後面：不吃掉點擊、捲動或裡面按鈕的動作，只有真的按住不動才會觸發。 */
fun Modifier.quickTouch(q: QuickHold): Modifier = pointerInput(q) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (down.isConsumed) return@awaitEachGesture
        val held = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
        if (!q.fire(held.position)) return@awaitEachGesture
        // 選單已經開了，這根手指放開時不要再算一次點擊
        do { val e = awaitPointerEvent(); e.changes.forEach { it.consume() } } while (e.changes.any { it.pressed })
    }
}

/** 沒有自己點擊動作的東西用這個就好。 */
@Composable
fun Modifier.quickHold(title: String = "", items: List<QuickItem> = emptyList(), common: Boolean = true): Modifier {
    val q = rememberQuick(title, items, common)
    return this.quickDraw(q).quickTouch(q)
}

/** 選單本人：後面暗下來，卡片浮起來一點，旁邊跳出可以做的事。 */
@Composable
fun QuickMenuHost(remind: (title: String, minutes: Int) -> Unit, toTea: (text: String, picture: Bitmap?) -> Unit) {
    val view = LocalView.current
    DisposableEffect(view) { QuickMenu.home = view.rootView; onDispose { if (QuickMenu.home === view.rootView) QuickMenu.home = null } }
    val spec = QuickMenu.now ?: return
    key(spec) { QuickMenuBody(spec, remind, toTea) }
}

@Composable
private fun QuickMenuBody(spec: QuickSpec, remind: (String, Int) -> Unit, toTea: (String, Bitmap?) -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val dens = LocalDensity.current
    val co = rememberCoroutineScope()
    val motion = LifaTheme.motion.enabled
    val rise = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 460f)) }
    var page by remember { mutableStateOf("") }
    BackHandler { if (page.isBlank()) QuickMenu.close() else page = "" }

    val common = if (!spec.common) emptyList() else buildList {
        add(QuickItem("等一下提醒我", "bell", p.star) { page = "remind" })
        add(QuickItem("貼到茶話", "teacup", p.mint) { toTea(spec.text, spec.picture); QuickMenu.close() })
        add(QuickItem("傳成圖片", "image", p.ice) { val b = spec.picture; if (b != null) co.launch { ShareOut.send(ctx, ShareOut.png(ctx, b, spec.title.take(20).ifBlank { "Lifa" }), "image/png", spec.title); QuickMenu.close() } })
        if (spec.text.isNotBlank()) {
            add(QuickItem("複製文字", "copy", p.leaf) { ShareOut.copy(ctx, spec.text); QuickMenu.close() })
            add(QuickItem("放大看", "search", p.indigo) { page = "big" })
        }
    }
    val hour = remember { java.time.LocalTime.now().let { it.hour * 60 + it.minute } }
    val list = if (page == "remind") buildList {
        listOf(10 to "10 分鐘後", 30 to "30 分鐘後", 60 to "1 小時後").forEach { (m, l) -> add(QuickItem(l, "clock", p.star) { remind(spec.title, m); QuickMenu.close() }) }
        if (hour < 19 * 60 + 30) add(QuickItem("今天晚上 8 點", "moon", p.indigo) { remind(spec.title, 20 * 60 - hour); QuickMenu.close() })
        val (word, dawn) = app.everley.lifaos.util.TimeUtil.nextMorning()
        add(QuickItem("$word 10 點", "sun", p.orange) { remind(spec.title, java.time.Duration.between(java.time.LocalDateTime.now(), dawn).toMinutes().toInt().coerceAtLeast(1)); QuickMenu.close() })
    } else spec.items.map { i -> QuickItem(i.label, i.icon, i.color) { QuickMenu.close(); i.action() } } + common

    // 手把：上下選、A 決定、B 回上一層
    val byPad = padMode()
    var pick by remember(page) { mutableIntStateOf(0) }
    val roll = rememberScrollState()
    LaunchedEffect(pick) { if (byPad) roll.animateScrollTo(with(dens) { ((pick - 2).coerceAtLeast(0) * 50).dp.roundToPx() }) }
    PadGrip { m ->
        when (m) {
            PadMove.BACK -> { SoundFx.play(Cue.BACK); if (page.isBlank()) QuickMenu.close() else page = "" }
            PadMove.OK -> if (page == "big") page = "" else list.getOrNull(pick)?.let { SoundFx.step(pick); it.action() }
            else -> if (page != "big" && list.isNotEmpty()) { pick = (pick + (if (m == PadMove.NEXT) 1 else -1) + list.size) % list.size; SoundFx.play(Cue.TAP) }
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().graphicsLayer { alpha = rise.value.coerceIn(0f, 1f) }.background(p.scrim.copy(alpha = 0.42f))
            .clickable(remember { MutableInteractionSource() }, null) { QuickMenu.close() },
    ) {
        val w = with(dens) { maxWidth.toPx() }
        val h = with(dens) { maxHeight.toPx() }
        if (page == "big") { BigWords(spec) { page = "" }; return@BoxWithConstraints }
        val menuW = 252.dp
        val rows = list.size
        val menuH = with(dens) { (rows * 50 + 18).dp.toPx() }.coerceAtMost(h * 0.72f)
        val gap = with(dens) { 10.dp.toPx() }
        val edge = with(dens) { 14.dp.toPx() }
        val below = spec.at.bottom + gap + menuH <= h - edge * 2
        val above = spec.at.top - gap - menuH >= edge * 2
        val x = (spec.at.center.x - with(dens) { menuW.toPx() } / 2).coerceIn(edge, (w - edge - with(dens) { menuW.toPx() }).coerceAtLeast(edge))
        val y = when { below -> spec.at.bottom + gap; above -> spec.at.top - gap - menuH; else -> (h - menuH - edge * 3).coerceAtLeast(edge * 2) }
        spec.picture?.let { b ->
            Image(
                b.asImageBitmap(), null,
                Modifier.offset { IntOffset(spec.at.left.roundToInt(), spec.at.top.roundToInt()) }.size(with(dens) { b.width.toDp() }, with(dens) { b.height.toDp() })
                    .graphicsLayer { val k = 1f + 0.025f * rise.value; scaleX = k; scaleY = k; alpha = if (below || above) 1f else 0.55f },
            )
        }
        Column(
            Modifier.offset { IntOffset(x.roundToInt(), y.roundToInt()) }.width(menuW).heightIn(max = with(dens) { menuH.toDp() })
                .graphicsLayer { val k = 0.86f + 0.14f * rise.value; scaleX = k; scaleY = k; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, if (below) 0f else 1f) }
                .clip(RoundedCornerShape(30.dp)).background(p.surface).clickable(remember { MutableInteractionSource() }, null) { }.padding(9.dp).verticalScroll(roll),
        ) {
            list.forEachIndexed { i, it -> key(page, i) { QuickRow(it, i, motion, byPad && i == pick) } }
        }
    }
}

@Composable
private fun QuickRow(item: QuickItem, index: Int, motion: Boolean, on: Boolean = false) {
    val p = LifaTheme.colors
    val src = remember { MutableInteractionSource() }
    val show = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(Unit) { delay(22L * index); show.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 560f)) }
    val c = if (item.color == Color.Unspecified) LifaTheme.app else item.color
    Row(
        Modifier.fillMaxWidth().graphicsLayer { val v = show.value; alpha = v.coerceIn(0f, 1f); translationY = (1 - v) * 10.dp.toPx() }
            .defaultMinSize(minHeight = 50.dp).squish(src, 0.96f).focusRing(src, 25.dp, 0.dp).clip(RoundedCornerShape(50)).background(if (on) p.sel.copy(alpha = 0.55f) else Color.Transparent)
            .clickable(src, null, role = Role.Button) { SoundFx.step(index); item.action() }.padding(start = 7.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(p.mix(c, if (p.isDark) 0.34f else 0.24f)), contentAlignment = Alignment.Center) { LifaIcon(item.icon, null, size = 22.dp, tint = p.inkOf(c)) }
        Spacer(Modifier.width(12.dp))
        Text(item.label, style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** 放大看：只有字，行距拉開，眼睛累的時候用。 */
@Composable
private fun BigWords(spec: QuickSpec, onClose: () -> Unit) {
    val p = LifaTheme.colors
    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(36.dp)).background(p.note).clickable(remember { MutableInteractionSource() }, null) { }.padding(24.dp)) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                spec.text.lines().forEach { Text(it, style = MaterialTheme.typography.titleLarge.copy(fontSize = 25.sp, lineHeight = 40.sp), color = p.ink) }
            }
            NookButton("好了", onClose, Modifier.fillMaxWidth().padding(top = 16.dp), kind = ButtonKind.LEAF, icon = "check")
        }
    }
}
