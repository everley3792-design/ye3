package app.everley.lifaos.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import app.everley.lifaos.ui.theme.LifaTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * 無限循環的裝飾動畫。回傳 State，呼叫端只在 graphicsLayer／Canvas 裡讀 .value，
 * 動畫就只更新圖層，不會每一格都重組整棵畫面（省電、捲動更順）。低刺激模式固定停在 [rest]。
 */
@Composable
fun rememberLoop(from: Float, to: Float, ms: Int, reverse: Boolean = true, linear: Boolean = false, delayMs: Int = 0, enabled: Boolean = true, rest: Float = 0f): State<Float> {
    if (!enabled || !LifaTheme.motion.enabled) return remember(rest) { mutableFloatStateOf(rest) }
    return rememberInfiniteTransition(label = "loop").animateFloat(
        from, to,
        infiniteRepeatable(tween(ms, easing = if (linear) LinearEasing else FastOutSlowInEasing), if (reverse) RepeatMode.Reverse else RepeatMode.Restart, StartOffset(delayMs)),
        label = "v",
    )
}

/** 上下浮動 [dpRange]（dp）× 動畫值，只動圖層。 */
fun Modifier.bobY(v: State<Float>, dpRange: Float): Modifier = graphicsLayer { translationY = v.value * dpRange.dp.toPx() }

/** 有舞台演出（扭蛋、籤詩、開箱）正在播的時候，印章彈窗先排隊，不要蓋住結果。 */
object StageHold {
    val count = MutableStateFlow(0)
}

@Composable
fun HoldPopups() {
    DisposableEffect(Unit) {
        StageHold.count.update { it + 1 }
        onDispose { StageHold.count.update { it - 1 } }
    }
}
