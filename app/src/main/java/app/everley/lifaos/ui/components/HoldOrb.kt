// File: app/src/main/java/app/everley/lifaos/ui/components/HoldOrb.kt
package app.everley.lifaos.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.LoopMixer
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.ui.theme.LifaTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 按住三秒才算數：光慢慢填滿、聲音一路升高、手感越來越密；提早放手就輕輕退回去，不會說什麼。
 * 剛碰到的那一下先不動，手指如果是要滑頁面，就讓頁面滑；真的停住了才開始。
 */
fun Modifier.holdToDo(label: String, fill: Animatable<Float, AnimationVector1D>, ms: Int = 3000, onDone: () -> Unit): Modifier = composed {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val go by rememberUpdatedState(onDone)
    this.semantics { contentDescription = label; onClick { go(); true } }
        // 手把和鍵盤：選到它按一下就好
        .onKeyEvent { e -> if (e.type == KeyEventType.KeyUp && (e.key == Key.DirectionCenter || e.key == Key.Enter)) { go(); true } else false }.focusable()
        .pointerInput(ms) {
            awaitEachGesture {
                val down = awaitFirstDown()
                // 這根手指按在鈕上：外面那一排的點擊和長按選單就不要再搶
                down.consume()
                var tapped = false
                val still = try {
                    withTimeout(110) {
                        while (true) {
                            val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!c.pressed) { tapped = !c.isConsumed; c.consume(); break }
                            if (c.isConsumed || (c.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                        }
                        false
                    }
                } catch (_: PointerEventTimeoutCancellationException) { true }
                if (!still) {
                    // 只點了一下：光往前探一點再退回去，看得出來是要按住的
                    if (tapped) { SoundFx.play(Cue.TAP); Haptics.tap(ctx); scope.launch { fill.animateTo(0.2f, tween(150)); fill.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) } }
                    return@awaitEachGesture
                }
                var done = false
                val job: Job = scope.launch {
                    val left = ((1f - fill.value) * ms).toInt().coerceAtLeast(1)
                    SoundFx.play(Cue.RISE); LoopMixer.dip(left + 1200L); Haptics.tap(ctx)
                    launch { var gap = 620L; while (true) { delay(gap); Haptics.tick(ctx); gap = (gap * 0.82f).toLong().coerceAtLeast(150L) } }
                    launch { fill.animateTo(1f, tween(left, easing = LinearEasing)) }
                    // 用真的時間數，手機把動畫關掉的時候也要按滿
                    delay(left.toLong())
                    done = true
                    SoundFx.stop(Cue.RISE); Haptics.success(ctx)
                    go()
                    fill.snapTo(0f)
                }
                // 從這裡開始手指歸這顆按鈕，稍微滑掉一點也沒關係
                while (true) {
                    val e = awaitPointerEvent()
                    e.changes.forEach { it.consume() }
                    if (e.changes.none { it.id == down.id && it.pressed }) break
                }
                if (!done) { job.cancel(); SoundFx.stop(Cue.RISE); if (fill.value > 0.12f) SoundFx.play(Cue.FALL); scope.launch { fill.animateTo(0f, spring(stiffness = Spring.StiffnessLow)) } }
            }
        }
}

/** 覆寫用的大圓鈕：白色的軌道、黃色的光，中間一顆會呼吸的圓。 */
@Composable
fun HoldOrb(label: String, onDone: () -> Unit, modifier: Modifier = Modifier, size: Dp = 178.dp, core: Color = LifaTheme.colors.indigo, light: Color = LifaTheme.colors.star, ms: Int = 3000) {
    val p = LifaTheme.colors
    val fill = remember { Animatable(0f) }
    val breathe = rememberLoop(0f, 1f, 2100)
    Box(modifier.size(size).holdToDo(label.replace("\n", "") + "，按住三秒", fill, ms, onDone), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2
            val s = r * 0.145f
            drawCircle(p.surface.copy(alpha = 0.34f), r * (0.955f + 0.045f * breathe.value))
            drawCircle(p.surface.copy(alpha = 0.92f), r * 0.80f, style = Stroke(s))
            val a = r * 0.80f
            if (fill.value > 0.002f) drawArc(light, -90f, 360f * fill.value, false, Offset(center.x - a, center.y - a), Size(a * 2, a * 2), style = Stroke(s, cap = StrokeCap.Round))
            drawCircle(core, r * (0.60f + 0.05f * fill.value))
        }
        Text(label, style = MaterialTheme.typography.titleLarge.copy(lineHeight = 27.sp), color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.graphicsLayer { val k = 1f + 0.07f * fill.value; scaleX = k; scaleY = k })
    }
}

/** 清單右邊的小膠囊：按住的時候顏色從左邊填到右邊。 */
@Composable
fun HoldPill(text: String, label: String, color: Color, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    val fill = remember { Animatable(0f) }
    Box(
        modifier.clip(RoundedCornerShape(50)).background(p.mix(color, 0.26f)).drawBehind { if (fill.value > 0f) drawRect(color, size = Size(size.width * fill.value, size.height)) }
            .holdToDo("$label，按住三秒", fill, onDone = onDone).padding(horizontal = 17.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.labelLarge, color = if (fill.value > 0.55f) Color.White else p.ink) }
}
