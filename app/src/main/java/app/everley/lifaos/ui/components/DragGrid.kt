// File: app/src/main/java/app/everley/lifaos/ui/components/DragGrid.kt
package app.everley.lifaos.ui.components

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.ui.theme.LifaTheme
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private class Spot { var rect = Rect.Zero; var seen = false; val slip = Animatable(Offset.Zero, Offset.VectorConverter); var base = Offset.Zero }

/**
 * 可以按住拖著排的格子（columns = 1 就是清單）。
 * 按住不動放開：打開那一格的選單；按住再移動：拿起來，其他的讓開，放手就排好。
 * 靠近畫面上下緣會自己捲。讀螢幕的人可以用「往前移、往後移」。
 */
@Composable
fun <T> DragGrid(
    items: List<T>, key: (T) -> String, onOrder: (List<T>) -> Unit, modifier: Modifier = Modifier, columns: Int = 1, gap: Dp = 10.dp, menuTitle: (T) -> String = { "" }, menu: (T) -> List<QuickItem> = { emptyList() }, list: LazyListState? = null,
    /** 放手的時候手指在螢幕的哪裡（root 座標）；回傳 true 代表丟到別的地方了，不用排 */
    onDropAt: ((T, Offset) -> Boolean)? = null, content: @Composable (T, Boolean) -> Unit,
) {
    val by = items.associateBy(key); val now = items.map(key)
    var order by remember { mutableStateOf(now) }; var held by remember { mutableStateOf<String?>(null) }; var drag by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(now) { if (held == null) order = now }
    val shown = (order.filter { it in by } + now.filter { it !in order }).distinct()
    val spots = remember { HashMap<String, Spot>() }; val co = rememberCoroutineScope(); val ctx = LocalContext.current; val view = LocalView.current; val motion = LifaTheme.motion.enabled
    val save by rememberUpdatedState(onOrder); val drop by rememberUpdatedState(onDropAt); val src by rememberUpdatedState(by); val g = with(LocalDensity.current) { gap.roundToPx() }
    var root by remember { mutableStateOf<LayoutCoordinates?>(null) }
    fun commit(l: List<String>) { order = l; save(l.mapNotNull { src[it] }) }
    fun settle(k: String) { val s = spots[k] ?: return; val rest = s.base + drag - s.rect.topLeft; co.launch(start = CoroutineStart.UNDISPATCHED) { s.slip.snapTo(rest); held = null; drag = Offset.Zero; s.slip.animateTo(Offset.Zero, spring(0.72f, 420f)) } }
    // 靠近邊緣自己捲
    LaunchedEffect(held) {
        val k = held ?: return@LaunchedEffect; if (list == null) return@LaunchedEffect
        while (held == k) { val s = spots[k]; val r = root; if (s != null && r != null && r.isAttached) { val y = r.localToRoot(s.base + drag).y; val h = s.rect.height; val edge = view.height * 0.16f; val v = if (y < edge) -(edge - y) / 14f else if (y + h > view.height - edge) (y + h - view.height + edge) / 14f else 0f; if (v != 0f && drag != Offset.Zero) { val moved = list.dispatchRawDelta(v.coerceIn(-26f, 26f)); drag += Offset(0f, moved) } }; delay(12) }
    }
    Layout(
        modifier = modifier.onPlaced { root = it },
        content = {
            shown.forEach { k ->
                val t = by[k] ?: return@forEach
                androidx.compose.runtime.key(k) {
                    val up = held == k; val s = spots.getOrPut(k) { Spot() }; val lift by animateFloatAsState(if (up) 1f else 0f, spring(0.6f, 600f), label = "lift"); val q = rememberQuick(menuTitle(t), menu(t), common = menu(t).isNotEmpty())
                    Box(
                        Modifier.zIndex(if (up) 2f else if (s.slip.isRunning) 1f else 0f)
                            .graphicsLayer { val o = if (held == k) s.base + drag - s.rect.topLeft else s.slip.value; translationX = o.x; translationY = o.y; val z = 1f + lift * 0.05f; scaleX = z; scaleY = z; rotationZ = lift * 1.2f; shadowElevation = 0f }
                            .quickDraw(q)
                            .semantics { customActions = listOf(CustomAccessibilityAction("往前移") { val i = order.indexOf(k); if (i > 0) { commit(order.toMutableList().apply { add(i - 1, removeAt(i)) }); true } else false }, CustomAccessibilityAction("往後移") { val i = order.indexOf(k); if (i in 0 until order.lastIndex) { commit(order.toMutableList().apply { add(i + 1, removeAt(i)) }); true } else false }) }
                            .pointerInput(k) {
                                awaitEachGesture {
                                    val d = awaitFirstDown(requireUnconsumed = false); if (d.isConsumed) return@awaitEachGesture
                                    val l = awaitLongPressOrCancellation(d.id) ?: return@awaitEachGesture
                                    s.base = s.rect.topLeft; drag = Offset.Zero; held = k; Haptics.stamp(ctx); SoundFx.play(Cue.DRAG); var far = 0f; var last = l.position; var gone = false
                                    while (true) {
                                        val e = awaitPointerEvent(); val c = e.changes.firstOrNull { it.id == d.id }; if (c == null) { gone = true; break }
                                        val m = c.positionChange(); last = c.position; c.consume(); e.changes.forEach { it.consume() }
                                        if (!c.pressed) break
                                        far += m.getDistance(); if (far > viewConfiguration.touchSlop) drag += m
                                        val mid = s.rect.center - s.rect.topLeft + s.base + drag; val to = order.firstOrNull { o -> o != k && spots[o]?.rect?.contains(mid) == true }
                                        if (to != null) { val a = order.indexOf(k); val b = order.indexOf(to); if (a >= 0 && b >= 0) { order = order.toMutableList().apply { add(b, removeAt(a)) }; Haptics.tick(ctx) } }
                                    }
                                    if (far <= viewConfiguration.touchSlop) { held = null; drag = Offset.Zero; order = src.keys.toList(); if (!gone) q.fire(last) }
                                    else { val at = root?.takeIf { it.isAttached }?.localToRoot(s.base + drag + (s.rect.center - s.rect.topLeft)); val out = !gone && at != null && drop?.let { f -> src[k]?.let { t -> f(t, at) } } == true; settle(k); if (out) order = src.keys.toList() else { SoundFx.play(Cue.DROP); if (order != src.keys.toList()) commit(order) } }
                                }
                            },
                    ) { content(t, up) }
                }
            }
        },
    ) { ms, cs ->
        val w = ((cs.maxWidth - g * (columns - 1)) / columns).coerceAtLeast(0); val pl = ms.map { it.measure(Constraints(minWidth = w, maxWidth = w)) }
        val rows = pl.chunked(columns); val hs = rows.map { r -> r.maxOf { it.height } }; val total = hs.sum() + g * (hs.size - 1).coerceAtLeast(0)
        layout(cs.maxWidth, total) {
            var y = 0
            rows.forEachIndexed { ri, r ->
                r.forEachIndexed { ci, p ->
                    val k = shown.getOrNull(ri * columns + ci); val x = ci * (w + g); p.place(x, y)
                    if (k != null) spots[k]?.let { s ->
                        val n = Rect(Offset(x.toFloat(), y.toFloat()), androidx.compose.ui.geometry.Size(p.width.toFloat(), hs[ri].toFloat())); val was = s.rect
                        if (s.seen && motion && held != k && was.topLeft != n.topLeft) { val rest = was.topLeft + s.slip.value - n.topLeft; co.launch(start = CoroutineStart.UNDISPATCHED) { s.slip.snapTo(rest); s.slip.animateTo(Offset.Zero, spring(0.78f, 480f)) } }
                        s.rect = n; s.seen = true
                    }
                }
                y += hs[ri] + g
            }
        }
    }
}

/** 往右滑：做好了；往左滑：拿掉。滑過一半才算，中途放手會彈回去。 */
@Composable
fun SlideRow(onRight: (() -> Unit)?, onLeft: (() -> Unit)?, modifier: Modifier = Modifier, rightText: String = "完成", leftText: String = "拿掉", rightIcon: String = "check", leftIcon: String = "trash", content: @Composable () -> Unit) {
    val p = LifaTheme.colors; val x = remember { Animatable(0f) }; val co = rememberCoroutineScope(); val ctx = LocalContext.current; var w by remember { mutableIntStateOf(1) }; var armed by remember { mutableStateOf(false) }
    val r by rememberUpdatedState(onRight); val l by rememberUpdatedState(onLeft)
    Box(modifier.onSizeChanged { w = it.width.coerceAtLeast(1) }) {
        val v = x.value
        if (v != 0f) Box(Modifier.matchParentSize().clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp)).background(if (v > 0) p.leaf else p.coral), contentAlignment = if (v > 0) androidx.compose.ui.Alignment.CenterStart else androidx.compose.ui.Alignment.CenterEnd) {
            androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 18.dp).graphicsLayer { val k = if (armed) 1.12f else 0.92f; scaleX = k; scaleY = k }, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { LifaIcon(if (v > 0) rightIcon else leftIcon, null, size = 24.dp, tint = androidx.compose.ui.graphics.Color.White); app.everley.lifaos.ui.i18n.Text("  " + if (v > 0) rightText else leftText, color = androidx.compose.ui.graphics.Color.White, style = androidx.compose.material3.MaterialTheme.typography.titleSmall) }
        }
        Box(
            Modifier.graphicsLayer { translationX = x.value }.semantics { customActions = listOfNotNull(r?.let { f -> CustomAccessibilityAction(rightText) { f(); true } }, l?.let { f -> CustomAccessibilityAction(leftText) { f(); true } }) }.pointerInput(Unit) {
                var sum = 0f
                detectHorizontalDragGestures(onDragStart = { sum = 0f; armed = false }, onDragCancel = { armed = false; co.launch { x.animateTo(0f, spring(0.7f, 500f)) } }, onDragEnd = {
                    val go = armed; val right = sum > 0; armed = false
                    if (go) co.launch { x.animateTo(if (right) w * 1.1f else -w * 1.1f, tween(150)); if (right) r?.invoke() else l?.invoke(); delay(260); x.snapTo(0f) } else co.launch { x.animateTo(0f, spring(0.7f, 500f)) }
                }) { c, d ->
                    val n = sum + d; if (n > 0 && r == null || n < 0 && l == null) return@detectHorizontalDragGestures
                    c.consume(); sum = n; val a = kotlin.math.abs(sum) > w * 0.34f; if (a != armed) { armed = a; if (a) { Haptics.tick(ctx); SoundFx.play(Cue.STEP, 1.1f) } }
                    co.launch(start = CoroutineStart.UNDISPATCHED) { x.snapTo(sum) }
                }
            },
        ) { content() }
    }
}
