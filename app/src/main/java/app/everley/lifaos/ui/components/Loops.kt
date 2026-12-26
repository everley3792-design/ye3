package app.everley.lifaos.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import android.os.SystemClock
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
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
 *
 * 分兩支：[ms] 給主畫面，上面蓋了視窗、或鍵盤開著就停；[over] 給蓋在上面的視窗。
 * 打字的時候兩支都停——背後一直重畫會讓輸入法等不到回應，字就掉了。
 */
object Idle {
    val ms = mutableLongStateOf(0L)
    val over = mutableLongStateOf(0L)
    internal var main: WindowInfo? = null
    private var typed = -10_000L
    /** 每打一個字叫一次（SoundFx.type 會叫）。 */
    fun typing() { typed = SystemClock.uptimeMillis() }
    internal fun busy() = SystemClock.uptimeMillis() - typed < 1500
}

/** 這個視窗該看的那一支時鐘。 */
@Composable
fun idleTime(): LongState { val here = LocalWindowInfo.current; return remember(here) { if (Idle.main == null || here === Idle.main) Idle.ms else Idle.over } }

/** 只在主畫面最外層放一次。 */
@Composable
fun IdleClock() {
    val on = LifaTheme.motion.enabled
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val here = LocalWindowInfo.current
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    remember(here) { Idle.main = here; here }
    LaunchedEffect(on, owner, here) {
        if (on) owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = SystemClock.uptimeMillis()
            while (true) {
                val now = SystemClock.uptimeMillis()
                val step = (now - last).coerceAtMost(100)
                last = now
                if (!Idle.busy()) {
                    Idle.over.longValue += step
                    if (here.isWindowFocused && ime.getBottom(density) == 0) Idle.ms.longValue += step
                }
                delay(33)
            }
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
    val clock = idleTime()
    val t0 = remember(clock) { Snapshot.withoutReadObservation { clock.longValue } + delayMs }
    return remember(clock, from, to, ms, reverse, linear) {
        derivedStateOf {
            val t = (clock.longValue - t0).coerceAtLeast(0L)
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
