// File: app/src/main/java/app/everley/lifaos/ui/components/LifaSlider.kt
package app.everley.lifaos.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import app.everley.lifaos.ui.theme.LifaTheme

/**
 * 胖胖的滑桿：粗的軌道、一顆有顏色圈的白色圓鈕，按住會長大一點。0～1。
 * 點一下會跳到那裡；橫著拖才會動，上下滑頁面的時候不會誤碰。手把用左右鍵調。
 */
@Composable
fun LifaSlider(value: Float, onChange: (Float) -> Unit, color: Color, label: String, modifier: Modifier = Modifier, onDone: () -> Unit = {}) {
    val p = LifaTheme.colors
    val rail = p.line2
    val now by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    val done by rememberUpdatedState(onDone)
    var held by remember { mutableStateOf(false) }
    val grow by animateFloatAsState(if (held) 1.18f else 1f, spring(dampingRatio = 0.5f, stiffness = 700f), label = "thumb")
    Canvas(
        modifier.fillMaxWidth().height(44.dp)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(value.coerceIn(0f, 1f), 0f..1f)
                setProgress { v -> change(v.coerceIn(0f, 1f)); done(); true }
            }
            .onKeyEvent { e ->
                val step = when (e.key) { Key.DirectionLeft -> -0.05f; Key.DirectionRight -> 0.05f; else -> 0f }
                if (step == 0f) false else { if (e.type == KeyEventType.KeyDown) change((now + step).coerceIn(0f, 1f)) else if (e.type == KeyEventType.KeyUp) done(); true }
            }
            .focusable()
            .pointerInput(Unit) {
                val pad = 16.dp.toPx()
                fun put(x: Float) = change(((x - pad) / (size.width - pad * 2)).coerceIn(0f, 1f))
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    held = true
                    val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { c, _ -> c.consume() }
                    if (drag != null) {
                        put(drag.position.x)
                        horizontalDrag(drag.id) { c -> put(c.position.x); c.consume() }
                        done()
                    } else {
                        // 沒有拖、手指放開了：當成點一下
                        val up = currentEvent.changes.firstOrNull { it.id == down.id }
                        if (up != null && !up.pressed && !up.isConsumed) { put(up.position.x); done() }
                    }
                    held = false
                }
            },
    ) {
        val pad = 16.dp.toPx(); val h = 12.dp.toPx(); val r = CornerRadius(h / 2)
        val w = size.width - pad * 2; val y = size.height / 2; val k = value.coerceIn(0f, 1f)
        drawRoundRect(rail, Offset(pad - h / 2, y - h / 2), Size(w + h, h), r)
        drawRoundRect(color, Offset(pad - h / 2, y - h / 2), Size(w * k + h, h), r)
        val c = Offset(pad + w * k, y); val big = 14.dp.toPx() * grow
        drawCircle(color, big, c)
        drawCircle(Color.White, big - 6.dp.toPx(), c)
    }
}
