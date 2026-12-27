// File: app/src/main/java/app/everley/lifaos/ui/components/FoldBars.kt
package app.everley.lifaos.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Velocity
import app.everley.lifaos.ui.navigation.MotionFlag
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * 往下滑的時候，頂欄、分頁列、說明卡依序收起來，只留標題那一排；往上滑一點就回來。
 * 收掉幾個像素就等於滑了幾個像素，所以內容不會跳，看起來像整頁一起往上推。
 */
@Stable
class FoldBars internal constructor(private val scope: CoroutineScope) : NestedScrollConnection {
    private val tall = mutableStateMapOf<String, Int>()
    private var off by mutableFloatStateOf(0f)
    private var job: Job? = null
    /** 首頁不收 */
    var on = false

    private fun rank(key: String) = when (key.substringBefore(':')) { "top" -> 0; "tabs" -> 1; else -> 2 }
    private fun of(r: Int): Int = tall.entries.filter { rank(it.key) == r }.maxOfOrNull { it.value } ?: 0
    private val full: Float get() = (of(0) + of(1) + of(2)).toFloat()

    internal fun put(key: String, h: Int) { if (tall[key] != h) tall[key] = h }
    internal fun drop(key: String) { tall.remove(key) }
    /** 這一塊現在被收掉幾個像素 */
    internal fun gone(key: String): Int { val r = rank(key); return (off.roundToInt() - (0 until r).sumOf { of(it) }).coerceIn(0, tall[key] ?: 0) }

    /** 往下滑了一段：浮動按鈕縮成小圓點 */
    val away: Boolean by androidx.compose.runtime.derivedStateOf { val o = off; val f = full; f > 0f && o > f * 0.35f }

    fun open() = go(0f)
    private fun go(to: Float) {
        job?.cancel()
        val from = off.coerceIn(0f, full)
        if (from == to || !MotionFlag.on) { off = to; return }
        job = scope.launch { animate(from, to, animationSpec = spring(dampingRatio = 1f, stiffness = 520f)) { v, _ -> off = v } }
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (!on || available.y == 0f) return Offset.Zero
        val was = off.coerceIn(0f, full)
        val next = (was - available.y).coerceIn(0f, full)
        if (next == was) return Offset.Zero
        job?.cancel(); off = next
        return Offset(0f, was - next)
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        val f = full
        if (on && off > 0f && off < f) go(if (off > f / 2) f else 0f)
        return Velocity.Zero
    }
}

@Composable
fun rememberFoldBars(): FoldBars { val scope = rememberCoroutineScope(); return remember { FoldBars(scope) } }

/** 會被收起來的那幾塊都掛這個；key 的開頭是 top、tabs 或 intro，照這個順序收。 */
@Composable
fun Modifier.foldUp(bars: FoldBars, key: String): Modifier {
    DisposableEffect(bars, key) { onDispose { bars.drop(key) } }
    // 沒收起來的時候不裁，按鈕的影子才不會被切掉
    return this.graphicsLayer { clip = bars.gone(key) > 0 }.layout { m, c ->
        val body = m.measure(c)
        bars.put(key, body.height)
        val k = bars.gone(key)
        layout(body.width, body.height - k) { body.place(0, -k) }
    }
}
