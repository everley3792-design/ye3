// File: app/src/main/java/app/everley/lifaos/ui/art/Dress.kt
package app.everley.lifaos.ui.art

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.content.Lunar
import app.everley.lifaos.ui.components.rememberLoop
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** 季節佈置：照日子自己換的一條掛飾，首頁的島和小屋的牆上都有。可以在設定關掉。 */
object Dress {
    enum class Kind(val label: String) { LIGHTS("冬天的小燈"), LANTERN("紅燈籠"), HEART("紙愛心"), BLOSSOM("花瓣串"), CHIME("風鈴"), HERB("艾草束"), MOON("月亮燈籠"), PUMPKIN("南瓜燈"), LEAF("葉子串"), FLAG("三角旗") }
    private val tick = mutableIntStateOf(0)
    private fun sp(c: Context) = c.getSharedPreferences("lifa_nav", Context.MODE_PRIVATE)
    fun on(c: Context): Boolean { tick.intValue; return sp(c).getBoolean("dress", true) }
    fun set(c: Context, v: Boolean) { sp(c).edit().putBoolean("dress", v).apply(); tick.intValue++ }

    /** 這一天掛什麼：節日優先，沒有節日就照季節 */
    fun of(d: LocalDate): Kind {
        val y = d.year; fun near(x: LocalDate?, a: Long, b: Long) = x != null && d in x.minusDays(a)..x.plusDays(b)
        return when {
            near(Lunar.eve(y), 3, 16) -> Kind.LANTERN
            near(LocalDate.of(y, 2, 14), 3, 0) || near(Lunar.solar(y, 7, 7), 3, 0) -> Kind.HEART
            near(Lunar.solar(y, 5, 5), 6, 0) -> Kind.HERB
            near(Lunar.solar(y, 8, 15), 7, 1) -> Kind.MOON
            d.monthValue == 10 && d.dayOfMonth >= 18 -> Kind.PUMPKIN
            d.monthValue == 12 || d.monthValue <= 2 -> Kind.LIGHTS
            d.monthValue in 3..4 -> Kind.BLOSSOM
            d.monthValue == 5 -> Kind.FLAG
            d.monthValue in 6..8 -> Kind.CHIME
            else -> Kind.LEAF
        }
    }
}

/** 掛在上緣的一條，輕輕晃。裝飾而已，不擋點擊。 */
@Composable
fun Garland(modifier: Modifier = Modifier, kind: Dress.Kind = remember { Dress.of(TimeUtil.today()) }, n: Int = 9, night: Boolean = false) {
    val t by rememberLoop(-1f, 1f, 3200)
    Canvas(modifier) {
        val w = size.width; val sag = size.height * 0.34f; val r = (size.height * 0.17f).coerceAtMost(9.dp.toPx())
        fun y(x: Float): Float { val seg = 3; val f = (x / w * seg) % 1f; return size.height * 0.04f + sag * 4 * f * (1 - f) }
        val cord = Path().apply { moveTo(0f, y(0f)); var x = 0f; while (x <= w) { lineTo(x, y(x)); x += w / 90 } }
        drawPath(cord, if (kind == Dress.Kind.LIGHTS) Color(0xFF5F8A63) else Color(0xFF9A7B58), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
        for (i in 0 until n) { val x = w * (i + 0.5f) / n; val at = Offset(x, y(x)); rotate(t * (5f + i % 3 * 2) * if (i % 2 == 0) 1 else -1, at) { piece(kind, i, at, r, night, t) } }
    }
}

private fun DrawScope.piece(k: Dress.Kind, i: Int, a: Offset, r: Float, night: Boolean, t: Float) {
    fun c(vararg l: Long): Color { return Color(l[i % l.size]) }
    fun o(x: Float, y: Float): Offset { return Offset(a.x + x * r, a.y + y * r) }
    val s = 1.4.dp.toPx()
    when (k) {
        Dress.Kind.LIGHTS -> { val col = c(0xFFFFD75E, 0xFFFF9FB2, 0xFF9FDBF5, 0xFFB6E59A); val on = 0.55f + 0.45f * (if (i % 2 == 0) t else -t); if (night) drawCircle(col.copy(alpha = 0.28f * on.coerceIn(0.2f, 1f)), r * 1.9f, o(0f, 1.1f)); drawRoundRect(Color(0xFF5F8A63), o(-0.3f, 0f), Size(r * 0.6f, r * 0.45f), CornerRadius(r * 0.15f)); drawOval(col, o(-0.55f, 0.35f), Size(r * 1.1f, r * 1.5f)); drawOval(Color.White.copy(alpha = 0.55f), o(-0.3f, 0.55f), Size(r * 0.3f, r * 0.5f)) }
        Dress.Kind.LANTERN -> { if (night) drawCircle(Color(0x40FFC46B), r * 2.1f, o(0f, 1.3f)); drawRoundRect(Color(0xFFE3B24A), o(-0.4f, 0.1f), Size(r * 0.8f, r * 0.25f), CornerRadius(r * 0.1f)); drawOval(Color(0xFFE4574E), o(-1f, 0.3f), Size(r * 2f, r * 1.7f)); drawOval(Color(0xFFF07A6B), o(-0.45f, 0.3f), Size(r * 0.9f, r * 1.7f)); drawRoundRect(Color(0xFFE3B24A), o(-0.4f, 1.9f), Size(r * 0.8f, r * 0.25f), CornerRadius(r * 0.1f)); for (j in -1..1) drawLine(Color(0xFFE3B24A), o(j * 0.2f, 2.1f), o(j * 0.28f, 2.9f), s * 0.8f, StrokeCap.Round) }
        Dress.Kind.HEART -> { val p = Path().apply { val b = o(0f, 2.0f); moveTo(b.x, b.y); cubicTo(o(-1.7f, 1f).x, o(-1.7f, 1f).y, o(-1.0f, -0.35f).x, o(0f, -0.2f).y, o(0f, 0.55f).x, o(0f, 0.55f).y); cubicTo(o(1.0f, 0f).x, o(0f, -0.2f).y, o(1.7f, 0f).x, o(0f, 1f).y, b.x, b.y); close() }; drawPath(p, c(0xFFF49AB5, 0xFFFFD0D9, 0xFFEF7F8E)) }
        Dress.Kind.BLOSSOM -> { val col = c(0xFFFBC6D4, 0xFFFFE3EA, 0xFFF8A9BF); for (j in 0 until 5) { val g = j * 2 * PI / 5 - PI / 2; drawCircle(col, r * 0.52f, o((cos(g) * 0.6).toFloat(), (0.9 + sin(g) * 0.6).toFloat())) }; drawCircle(Color(0xFFFFE27A), r * 0.3f, o(0f, 0.9f)) }
        Dress.Kind.CHIME -> if (i % 2 == 0) { drawArc(c(0xFF9FDBF5, 0xFFFFC2A8, 0xFFB6E59A), 180f, 180f, true, o(-0.9f, 0.2f), Size(r * 1.8f, r * 1.8f)); drawLine(Color(0xFF9A7B58), o(0f, 1f), o(0f, 1.8f), s * 0.7f); drawRoundRect(Color(0xFFFFFDF4), o(-0.35f, 1.8f), Size(r * 0.7f, r * 1.2f), CornerRadius(r * 0.12f)) } else drawCircle(Color(0xFFBFE7F7), r * 0.35f, o(0f, 0.4f))
        Dress.Kind.HERB -> { for (j in -2..2) drawLine(if (j % 2 == 0) Color(0xFF6FA65A) else Color(0xFF8FC46F), o(0f, 0.3f), o(j * 0.55f, 2.2f), s * 1.5f, StrokeCap.Round); drawRoundRect(Color(0xFFE4574E), o(-0.4f, 0.35f), Size(r * 0.8f, r * 0.3f), CornerRadius(r * 0.1f)) }
        Dress.Kind.MOON -> { if (night) drawCircle(Color(0x40FFE9A8), r * 2f, o(0f, 1.2f)); drawCircle(Color(0xFFFFE9A8), r * 1.0f, o(0f, 1.2f)); if (i % 2 == 0) { drawOval(Color(0xFFF6CF7A), o(-0.42f, 0.35f), Size(r * 0.3f, r * 0.8f)); drawOval(Color(0xFFF6CF7A), o(0.12f, 0.35f), Size(r * 0.3f, r * 0.8f)); drawCircle(Color(0xFFF6CF7A), r * 0.45f, o(0f, 1.35f)) } else drawCircle(Color(0xFFF6CF7A), r * 0.25f, o(0.3f, 1.0f)) }
        Dress.Kind.PUMPKIN -> { if (night) drawCircle(Color(0x40FFB45E), r * 2f, o(0f, 1.2f)); drawLine(Color(0xFF6FA65A), o(0f, 0.45f), o(0.15f, 0.05f), s * 1.8f, StrokeCap.Round); drawOval(Color(0xFFF2923E), o(-1.1f, 0.4f), Size(r * 2.2f, r * 1.7f)); drawOval(Color(0xFFF8AC5C), o(-0.5f, 0.4f), Size(r * 1f, r * 1.7f)); drawCircle(Color(0xFF6B3F1E), r * 0.14f, o(-0.4f, 1.1f)); drawCircle(Color(0xFF6B3F1E), r * 0.14f, o(0.4f, 1.1f)); drawArc(Color(0xFF6B3F1E), 20f, 140f, false, o(-0.4f, 1.0f), Size(r * 0.8f, r * 0.7f), style = Stroke(s * 0.8f, cap = StrokeCap.Round)) }
        Dress.Kind.LEAF -> { val p = Path().apply { moveTo(a.x, a.y); quadraticTo(o(1.1f, 0.9f).x, o(0f, 0.9f).y, a.x, o(0f, 2.3f).y); quadraticTo(o(-1.1f, 0f).x, o(0f, 0.9f).y, a.x, a.y); close() }; drawPath(p, c(0xFFE58A4E, 0xFFF2B05A, 0xFFC9683E)); drawLine(Color(0x55FFFFFF), a, o(0f, 2f), s * 0.6f) }
        Dress.Kind.FLAG -> { val p = Path().apply { moveTo(o(-0.95f, 0f).x, a.y); lineTo(o(0.95f, 0f).x, a.y); lineTo(a.x, o(0f, 1.9f).y); close() }; drawPath(p, c(0xFF9DDC8E, 0xFFFFE27A, 0xFF9FDBF5, 0xFFF9B8C6)) }
    }
}
