package app.everley.lifaos.ui.art

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.everley.lifaos.ui.theme.LifaTheme

/** 風車（Psi Wheel 的扁平版本）。spinning 時依方向慢慢轉；低刺激模式只停在原地。 */
@Composable
fun Pinwheel(spinning: Boolean, clockwise: Boolean = true, modifier: Modifier = Modifier, size: Dp = 140.dp) {
    val p = LifaTheme.colors
    val motion = LifaTheme.motion
    val t = rememberInfiniteTransition(label = "pinwheel")
    val angle by t.animateFloat(0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "spin")
    val blades = listOf(p.sakura, p.mint, p.star, p.ice)
    Canvas(modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height * 0.42f)
        val r = this.size.minDimension * 0.36f
        // 棒子
        drawLine(p.ink3, c, Offset(c.x, this.size.height * 0.98f), strokeWidth = r * 0.08f)
        val rot = if (spinning && motion.enabled) (if (clockwise) angle else -angle) else 0f
        rotate(rot, c) {
            blades.forEachIndexed { i, col ->
                rotate(i * 90f, c) {
                    val path = Path().apply {
                        moveTo(c.x, c.y)
                        lineTo(c.x, c.y - r)
                        quadraticTo(c.x + r * 0.85f, c.y - r * 0.85f, c.x + r * 0.55f, c.y - r * 0.12f)
                        close()
                    }
                    drawPath(path, col)
                    drawPath(path, p.ink.copy(alpha = 0.18f), style = Stroke(width = r * 0.03f))
                }
            }
        }
        drawCircle(Color.White, r * 0.12f, c)
        drawCircle(p.ink2, r * 0.12f, c, style = Stroke(width = r * 0.03f))
    }
}
