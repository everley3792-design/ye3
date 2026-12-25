package app.everley.lifaos.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.Composable
import android.os.SystemClock
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import app.everley.lifaos.ui.theme.LifaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * 裝飾動畫共用的時鐘，每秒 30 格。雲、小浮動、底紋都看它，所以整個畫面一秒最多重畫 30 次；
 * 手指碰到的動畫（按鈕、換頁、捲動）不受影響，照螢幕的最高更新率跑。App 不在前景就停。
 */
object Idle { val ms = mutableLongStateOf(0L) }

@Composable
fun IdleClock() {
    val on = LifaTheme.motion.enabled
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(on, owner) {
        if (on) owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val t0 = SystemClock.uptimeMillis() - Idle.ms.longValue
            while (true) { Idle.ms.longValue = SystemClock.uptimeMillis() - t0; delay(33) }
        }
    }
}

/**
 * 無限循環的裝飾動畫。回傳 State，呼叫端只在 graphicsLayer／Canvas 裡讀 .value，
 * 動畫就只更新圖層，不會每一格都重組整棵畫面（省電、捲動更順）。低刺激模式固定停在 [rest]。
 */
@Composable
fun rememberLoop(from: Float, to: Float, ms: Int, reverse: Boolean = true, linear: Boolean = false, delayMs: Int = 0, enabled: Boolean = true, rest: Float = 0f): State<Float> {
    if (!enabled || !LifaTheme.motion.enabled) return remember(rest) { mutableFloatStateOf(rest) }
    val t0 = remember { Snapshot.withoutReadObservation { Idle.ms.longValue } + delayMs }
    return remember(from, to, ms, reverse, linear) {
        derivedStateOf {
            val t = (Idle.ms.longValue - t0).coerceAtLeast(0L)
            var f = (t % ms).toFloat() / ms
            if (reverse && (t / ms) % 2 == 1L) f = 1f - f
            from + (to - from) * (if (linear) f else FastOutSlowInEasing.transform(f))
        }
    }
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
