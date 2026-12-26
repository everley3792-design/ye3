// File: app/src/main/java/app/everley/lifaos/ui/art/SkyScene.kt
package app.everley.lifaos.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import app.everley.lifaos.net.SkyKind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * 會動的天空：太陽慢慢轉、雲飄過去、雨落在地上會濺起來、打雷會亮一下、夜裡有星星。
 * 全部畫在同一張畫布上；低刺激模式停在安靜的那一格。
 */
@Composable
fun SkyScene(kind: SkyKind, day: Boolean, modifier: Modifier = Modifier, wind: Float = 8f) {
    val t = rememberLoop(0f, 1f, 24_000, reverse = false, linear = true, rest = 0.3f)
    val calm = !LifaTheme.motion.enabled
    val grey = when (kind) { SkyKind.CLEAR -> 0f; SkyKind.PARTLY -> 0.18f; SkyKind.DRIZZLE, SkyKind.SNOW -> 0.5f; SkyKind.FOG, SkyKind.CLOUDY -> 0.55f; SkyKind.RAIN -> 0.68f; else -> 0.85f }
    val top = lerp(if (day) Color(0xFF6CC4EE) else Color(0xFF2B3160), if (day) Color(0xFF93A9BC) else Color(0xFF2A2D44), grey)
    val low = lerp(if (day) Color(0xFFCDEFF6) else Color(0xFF6B6FAE), if (day) Color(0xFFD3DCE2) else Color(0xFF4B5070), grey)
    val cloud = lerp(if (day) Color.White else Color(0xFF8D93C8), if (day) Color(0xFFDCE3E8) else Color(0xFF5C6188), grey)
    Canvas(modifier) {
        val w = size.width; val h = size.height; val u = h / 160f; val v = t.value
        drawRect(Brush.verticalGradient(listOf(top, low)))
        if (!day && grey < 0.6f) for (i in 0 until 26) {
            val x = w * ((i * 0.618034f) % 1f); val y = h * 0.62f * ((i * 0.381966f + 0.07f) % 1f)
            drawCircle(Color(0xFFFFF6C8), (0.9f + i % 3 * 0.4f) * u, Offset(x, y), alpha = (1f - grey) * (0.45f + 0.55f * abs(sin((v * 6 + i * 0.37f) * PI.toFloat()))))
        }
        if (grey < 0.6f) {
            val c = Offset(w * 0.8f, h * 0.3f)
            if (day) {
                for (i in 0 until 12) rotate(i * 30f + v * 60f, c) { drawRoundRect(Color(0xFFFFE9A0), Offset(c.x - 2.2f * u, c.y - 35f * u), Size(4.4f * u, 9f * u), androidx.compose.ui.geometry.CornerRadius(3f * u)) }
                drawCircle(Color(0xFFFFF3C4), 26f * u, c, alpha = 0.6f); drawCircle(Color(0xFFFFD65E), 18f * u, c)
            } else { drawCircle(Color(0xFFFFF3C0), 26f * u, c, alpha = 0.16f); drawCircle(Color(0xFFFFF3C0), 16f * u, c); drawCircle(top, 14f * u, Offset(c.x + 7f * u, c.y - 5f * u)) }
        }
        fun puff(x: Float, y: Float, s: Float, a: Float) {
            val p = Path().apply {
                addOval(Rect(Offset(x - 22 * s, y), 15 * s)); addOval(Rect(Offset(x, y - 11 * s), 21 * s)); addOval(Rect(Offset(x + 24 * s, y - 1 * s), 16 * s))
                addRoundRect(RoundRect(Rect(x - 36 * s, y - 2 * s, x + 40 * s, y + 15 * s), androidx.compose.ui.geometry.CornerRadius(9 * s)))
            }
            drawPath(p, cloud, alpha = a)
        }
        val n = when (kind) { SkyKind.CLEAR -> 1; SkyKind.PARTLY -> 3; else -> 6 }
        for (i in 0 until n) {
            val sp = 1 + i % 2
            val x = (((i * 0.37f + v * sp) % 1f) * 1.4f - 0.2f) * w
            puff(x, h * (0.2f + (i * 0.23f % 0.34f)), u * (0.8f + (i % 3) * 0.24f), if (kind == SkyKind.CLEAR) 0.75f else 0.92f)
        }
        // 地上：兩層小丘
        val hill = if (day) lerp(Color(0xFF9BDC8A), Color(0xFF8FB59A), grey) else Color(0xFF39476B)
        val back = if (day) lerp(Color(0xFFBCE9AC), Color(0xFFA9C4B2), grey) else Color(0xFF465583)
        drawPath(Path().apply { moveTo(0f, h * 0.86f); quadraticTo(w * 0.3f, h * 0.70f, w * 0.62f, h * 0.85f); quadraticTo(w * 0.85f, h * 0.93f, w, h * 0.8f); lineTo(w, h); lineTo(0f, h); close() }, back)
        drawPath(Path().apply { moveTo(0f, h * 0.93f); quadraticTo(w * 0.4f, h * 0.99f, w * 0.7f, h * 0.9f); quadraticTo(w * 0.88f, h * 0.85f, w, h * 0.92f); lineTo(w, h); lineTo(0f, h); close() }, hill)
        val ground = h * 0.93f
        val lean = (wind.coerceIn(0f, 50f) / 50f) * 0.5f
        val drops = when (kind) { SkyKind.DRIZZLE -> 22; SkyKind.RAIN -> 44; SkyKind.POUR, SkyKind.STORM -> 80; else -> 0 }
        val rush = when (kind) { SkyKind.DRIZZLE -> 18f; SkyKind.RAIN -> 26f; else -> 34f }
        for (i in 0 until drops) {
            val seed = (i * 0.618034f) % 1f
            val f = ((v * rush + seed * 7f) % 1f)
            val fall = f / 0.86f
            val x0 = (((i * 0.754877f) % 1f) * (1f + lean)) * w
            if (fall < 1f) {
                val y = fall * ground; val x = x0 - y * lean; val len = (6f + i % 4 * 2f) * u
                drawLine(Color.White, Offset(x, y), Offset(x + len * lean, y - len), 1.5f * u, StrokeCap.Round, alpha = 0.6f)
            } else {
                // 落地：兩顆小水珠往兩邊彈
                val k = (f - 0.86f) / 0.14f; val x = x0 - ground * lean; val up = 7f * u * 4f * k * (1f - k)
                drawCircle(Color.White, 1.1f * u, Offset(x - k * 5f * u, ground - up), alpha = 0.7f * (1f - k)); drawCircle(Color.White, 1.1f * u, Offset(x + k * 5f * u, ground - up), alpha = 0.7f * (1f - k))
            }
        }
        if (kind == SkyKind.SNOW) for (i in 0 until 40) {
            val seed = (i * 0.618034f) % 1f; val f = (v * (3 + i % 3) + seed) % 1f
            drawCircle(Color.White, (1.4f + i % 3 * 0.7f) * u, Offset(w * ((i * 0.754877f) % 1f) + sin((v * 8 + seed * 6) * PI.toFloat()) * 6f * u, f * h), alpha = 0.92f)
        }
        if (kind == SkyKind.FOG) for (i in 0 until 5) {
            val x = cos((v * 2 + i * 0.4f) * PI.toFloat()) * 18f * u
            drawRoundRect(Color.White, Offset(-20f * u + x, h * (0.4f + i * 0.12f)), Size(w + 40f * u, 9f * u), androidx.compose.ui.geometry.CornerRadius(5f * u), alpha = 0.34f)
        }
        if (kind == SkyKind.STORM && !calm) {
            val f = (v * 5f) % 1f
            if (f < 0.05f) {
                drawRect(Color.White, alpha = 0.28f * (1f - f / 0.05f))
                val x = w * (0.25f + 0.5f * ((v * 5f).toInt() * 0.37f % 1f))
                drawPath(Path().apply { moveTo(x, h * 0.2f); lineTo(x - 9f * u, h * 0.45f); lineTo(x + 3f * u, h * 0.44f); lineTo(x - 7f * u, h * 0.7f); lineTo(x + 14f * u, h * 0.38f); lineTo(x + 3f * u, h * 0.39f); close() }, Color(0xFFFFF0A0))
            }
        }
    }
}
