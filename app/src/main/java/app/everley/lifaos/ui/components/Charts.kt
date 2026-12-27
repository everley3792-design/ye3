// File: app/src/main/java/app/everley/lifaos/ui/components/Charts.kt
package app.everley.lifaos.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.TabularNumbers
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class ChartSlice(val label: String, val value: Double, val color: Color)

/** 分類甜甜圈圖（記帳支出比例）。中間顯示總額。 */
@Composable
fun DonutChart(slices: List<ChartSlice>, modifier: Modifier = Modifier, centerTop: String = "", centerBottom: String = "", thickness: Dp = 26.dp) {
    val p = LifaTheme.colors
    val total = slices.sumOf { it.value }.takeIf { it > 0 } ?: 1.0
    val animate = LifaTheme.motion.enabled
    val grow = remember { Animatable(if (animate) 0f else 1f) }
    val ms = LifaTheme.motion.ms(800)
    LaunchedEffect(slices) { if (ms > 0) { grow.snapTo(0f); grow.animateTo(1f, tween(ms)) } }
    val desc = slices.joinToString("、") { "${it.label} ${(it.value / total * 100).toInt()}%" }
    Box(modifier.aspectRatio(1f).semantics { contentDescription = "分類比例：$desc" }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = thickness.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(p.line, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            var start = -90f
            slices.forEach { s ->
                val sweep = (s.value / total * 360f).toFloat() * grow.value
                if (sweep > 0.5f) drawArc(s.color, start, (sweep - 1.5f).coerceAtLeast(0.5f), false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (centerTop.isNotEmpty()) Text(centerTop, style = MaterialTheme.typography.titleLarge.merge(TabularNumbers), color = p.ink)
            if (centerBottom.isNotEmpty()) Text(centerBottom, style = MaterialTheme.typography.labelSmall, color = p.ink2)
        }
    }
}

/** 圖例：色點＋名稱＋百分比，一行一個，不需要橫向捲動。 */
@Composable
fun ChartLegend(slices: List<ChartSlice>, modifier: Modifier = Modifier, format: (Double) -> String = { "%,.0f".format(it) }) {
    val p = LifaTheme.colors
    val total = slices.sumOf { it.value }.takeIf { it > 0 } ?: 1.0
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        slices.forEach { s ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(12.dp)) { drawCircle(s.color) }
                Spacer(Modifier.width(8.dp))
                Text(s.label, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${format(s.value)} · ${(s.value / total * 100).toInt()}%", style = MaterialTheme.typography.labelMedium.merge(TabularNumbers), color = p.ink2)
            }
        }
    }
}

data class BarDatum(val label: String, val value: Double, val color: Color? = null)

/** 直條圖（支出趨勢、每週專注分鐘）。 */
@Composable
fun BarChart(bars: List<BarDatum>, modifier: Modifier = Modifier, height: Dp = 140.dp, color: Color = LifaTheme.colors.mint) {
    val p = LifaTheme.colors
    val max = bars.maxOfOrNull { it.value }?.takeIf { it > 0 } ?: 1.0
    val grow by animateFloatAsState(1f, tween(LifaTheme.motion.ms(700)), label = "bars")
    Column(modifier.fillMaxWidth().semantics { contentDescription = bars.joinToString("、") { "${it.label} ${it.value.toLong()}" } }) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val n = bars.size.coerceAtLeast(1)
            val slot = size.width / n
            val w = (slot * 0.58f).coerceAtMost(30.dp.toPx())
            bars.forEachIndexed { i, b ->
                val h = (b.value / max).toFloat() * (size.height - 6f) * grow
                val x = i * slot + (slot - w) / 2
                drawRoundRect(p.line, Offset(x, 0f), Size(w, size.height), CornerRadius(w / 2, w / 2))
                if (h > 0f) drawRoundRect(b.color ?: color, Offset(x, size.height - h), Size(w, h.coerceAtLeast(w)), CornerRadius(w / 2, w / 2))
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth()) {
            bars.forEach { b -> Text(b.label, style = MaterialTheme.typography.labelSmall, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.weight(1f), maxLines = 1) }
        }
    }
}

/** 圓環進度（番茄鐘、今日完成數）。中間可以放任何內容。 */
@Composable
fun RingProgress(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = LifaTheme.colors.mint,
    stroke: Dp = 12.dp,
    content: @Composable () -> Unit = {},
) {
    val p = LifaTheme.colors
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(LifaTheme.motion.ms(400)), label = "ring")
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = stroke.toPx()
            val tl = Offset(s / 2, s / 2)
            val sz = Size(size.width - s, size.height - s)
            drawArc(p.line, 0f, 360f, false, tl, sz, style = Stroke(s))
            drawArc(color, -90f, 360f * f, false, tl, sz, style = Stroke(s, cap = StrokeCap.Round))
        }
        content()
    }
}

/** 技能雷達圖：任意數量的軸（14 項技能也排得下）。 */
@Composable
fun RadarChart(values: List<Float>, colors: List<Color>, modifier: Modifier = Modifier, maxValue: Float = 10f, labels: List<String> = emptyList()) {
    val p = LifaTheme.colors
    val tm = androidx.compose.ui.text.rememberTextMeasurer()
    val measured = labels.map { tm.measure(app.everley.lifaos.ui.i18n.Lang.t(it), MaterialTheme.typography.labelSmall.copy(color = Color.White, fontFamily = app.everley.lifaos.ui.theme.Fredoka)) }
    val accent = p.mint
    Canvas(modifier.aspectRatio(1.1f)) {
        val n = values.size.coerceAtLeast(3)
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension * 0.38f
        fun pt(i: Int, k: Float): Offset { val a = -PI / 2 + i * 2 * PI / n; return Offset(c.x + (cos(a) * r * k).toFloat(), c.y + (sin(a) * r * k).toFloat()) }
        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { k ->
            val path = Path().apply { for (i in 0 until n) { val q = pt(i, k); if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }; close() }
            drawPath(path, p.line, style = Stroke(1.5.dp.toPx()))
        }
        for (i in 0 until n) drawLine(p.line, c, pt(i, 1f), strokeWidth = 1.2.dp.toPx())
        val m = maxOf(maxValue, values.maxOrNull() ?: 1f)
        val poly = Path().apply { values.forEachIndexed { i, v -> val q = pt(i, (v / m).coerceIn(0.04f, 1f)); if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }; close() }
        drawPath(poly, accent.copy(alpha = 0.32f))
        drawPath(poly, accent, style = Stroke(3.dp.toPx()))
        values.indices.forEach { i ->
            val q = pt(i, 1.17f)
            drawCircle(colors.getOrElse(i) { accent }, 11.dp.toPx(), q)
            measured.getOrNull(i)?.let { l -> drawText(l, topLeft = Offset(q.x - l.size.width / 2f, q.y - l.size.height / 2f)) }
        }
    }
}

/** 月相小圖：age 為月齡（0＝新月、14.8＝滿月）。 */
@Composable
fun MoonGlyph(age: Double, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val p = LifaTheme.colors
    val light = Color(0xFFFFF3C0)
    val dark = if (p.isDark) Color(0xFF1A1628) else Color(0xFF4A4E96)
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2
        val c = Offset(r, r)
        drawCircle(dark, r, c)
        val phase = ((age % 29.530588853) / 29.530588853).toFloat()
        val illum = (1 - cos(2 * PI * phase).toFloat()) / 2
        if (illum < 0.02f) return@Canvas
        val waxing = phase < 0.5f
        val path = Path()
        val steps = 48
        for (i in 0..steps) {
            val t = -PI / 2 + PI * i / steps
            val x = c.x + (if (waxing) 1 else -1) * (cos(t) * r).toFloat()
            val y = c.y + (sin(t) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val k = 1 - 2 * illum
        for (i in steps downTo 0) {
            val t = -PI / 2 + PI * i / steps
            val x = c.x + (if (waxing) 1 else -1) * (cos(t) * r * k).toFloat()
            val y = c.y + (sin(t) * r).toFloat()
            path.lineTo(x, y)
        }
        path.close()
        drawPath(path, light)
    }
}

/** 呼吸光環：4 秒吸氣、6 秒吐氣；低刺激模式改成靜態圓環與文字提示。 */
@Composable
fun BreathingHalo(modifier: Modifier = Modifier, color: Color = LifaTheme.colors.ice, size: Dp = 220.dp, showText: Boolean = true) {
    val p = LifaTheme.colors
    val motion = LifaTheme.motion
    val k = rememberLoop(0f, 1f, 10_000, reverse = false, linear = true, rest = 0.5f)
    val inhale by remember { androidx.compose.runtime.derivedStateOf { k.value < 0.4f } }
    // 閉著眼睛也跟得上
    if (showText && motion.enabled) androidx.compose.runtime.LaunchedEffect(inhale) { app.everley.lifaos.audio.SoundFx.play(if (inhale) app.everley.lifaos.audio.Cue.INHALE else app.everley.lifaos.audio.Cue.EXHALE) }
    Box(modifier.size(size).semantics { contentDescription = "呼吸光環，跟著圓圈慢慢吸氣、吐氣" }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2
            val kv = k.value
            val scale = if (!motion.enabled) 0.8f else if (kv < 0.4f) 0.6f + 0.4f * (kv / 0.4f) else 1f - 0.4f * ((kv - 0.4f) / 0.6f)
            drawCircle(color.copy(alpha = 0.18f), r)
            drawCircle(color.copy(alpha = 0.32f), r * scale)
            drawCircle(color, r * scale * 0.72f, style = Stroke(4.dp.toPx()))
        }
        if (showText) Text(if (!motion.enabled) "吸氣 4 秒・吐氣 6 秒" else if (inhale) "吸氣…" else "慢慢吐氣…", style = MaterialTheme.typography.titleMedium, color = p.ink)
    }
}
