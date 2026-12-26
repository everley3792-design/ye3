// File: app/src/main/java/app/everley/lifaos/ui/screens/dice/TrayView.kt
package app.everley.lifaos.ui.screens.dice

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
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import app.everley.lifaos.physics.*
import kotlin.math.max
import kotlin.math.sqrt

/** 骰子的外觀：底色、數字色、是不是半透明 */
class DiceSkin(val id: String, val name: String, val body: List<String>, val ink: String, val glass: Float = 1f)
val DICE_SKINS = listOf(
    DiceSkin("island", "島嶼", listOf("#3CC7B5", "#F49AB5", "#FFD04A", "#8C8AF0", "#F7A48B", "#77C35B"), "#FFFDF4"), DiceSkin("cream", "牛奶糖", listOf("#FFF3DC", "#F9E0C0"), "#8A5A3C"),
    DiceSkin("ink", "墨水", listOf("#3A3459", "#4C4570"), "#FFE39A"), DiceSkin("ice", "冰塊", listOf("#A9E4F2", "#CFC1F7"), "#3E6E8C", 0.72f), DiceSkin("berry", "莓果", listOf("#D9668A", "#A94F86"), "#FFF6E2"),
    DiceSkin("moss", "苔蘚", listOf("#6A9C6A", "#A3C58A"), "#FFFBE8"), DiceSkin("star", "星夜", listOf("#4A5AA8", "#2F3A78"), "#FFF3B0", 0.86f), DiceSkin("wood", "木頭", listOf("#C98F58", "#AD7642"), "#FFF3DC"),
)

class TrayState {
    val tray = DiceTray(5f, 6f)
    var frame by mutableIntStateOf(0)
    var rolling by mutableStateOf(false)
    /** 每丟一次加一；同一個動作裡可以接著再丟（爆骰） */
    var round by mutableIntStateOf(0)
    fun go() { rolling = true; round++ }
    var onDone: (() -> Unit)? = null
}

/**
 * 骰盤。從上面往下看，有一點點透視：飛得高的骰子比較大、影子離得比較遠。
 * 可以按「擲」、可以搖手機，也可以抓起來甩出去。
 */
@Composable
fun DiceTrayView(st: TrayState, skin: DiceSkin, felt: Color, modifier: Modifier = Modifier, enabled: Boolean = true, onFling: (Float, Float, Float) -> Unit) {
    val ctx = LocalContext.current
    val live = LifaTheme.motion.enabled
    val wood = LifaTheme.colors.wood
    val fling by rememberUpdatedState(onFling); val can by rememberUpdatedState(enabled)
    val tilt = rememberTilt(enabled) { f -> if (can && !st.rolling) fling(0f, 0f, f.coerceIn(0.9f, 1.8f)) }
    LaunchedEffect(st.round) {
        if (st.round == 0 || !st.rolling) return@LaunchedEffect
        if (!live) { var n = 0; while (!st.tray.rest && n++ < 900) st.tray.step(1 / 60f); st.tray.hits.clear(); st.frame++; st.rolling = false; st.onDone?.invoke(); return@LaunchedEffect }
        var last = 0L; var heard = 0L; var settled = 0
        while (settled < 12) withFrameNanos { t ->
            val dt = if (last == 0L) 1 / 60f else ((t - last) / 1e9f).coerceIn(0.001f, 0.034f); last = t
            st.tray.gx = tilt.x.coerceIn(-0.6f, 0.6f) * 0.35f; st.tray.gy = 0f
            st.tray.step(dt)
            // 每一下碰撞都有聲音：越大力越響，互撞的比較脆
            st.tray.hits.maxByOrNull { it.power }?.let { h -> if (t - heard > 34_000_000L) { heard = t; val g = (h.power / 16f).coerceIn(0.08f, 1f); SoundFx.play(Cue.DROP, rate = (if (h.dice) 1.75f else 1.25f) + (h.power % 1f) * 0.25f, gain = g); if (h.power > 6f) Haptics.tick(ctx) } }
            st.tray.hits.clear()
            if (st.tray.rest) settled++ else settled = 0
            st.frame++
        }
        st.rolling = false; Haptics.stamp(ctx); st.onDone?.invoke()
    }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) } }
    BoxWithConstraints(modifier) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat()
        val n = st.tray.dice.size
        // 骰子多就把桌子放大（骰子看起來小一點）
        val r = (minOf(w, h) / (if (n <= 2) 7.2f else if (n <= 5) 9f else if (n <= 9) 11f else 13.5f))
        st.tray.halfW = w / 2 / r - 0.35f; st.tray.halfH = h / 2 / r - 0.35f
        Canvas(
            Modifier.fillMaxSize().clip(RoundedCornerShape(34.dp)).semantics { contentDescription = "骰盤，甩一下就擲" }.pointerInput(Unit) {
                val vt = androidx.compose.ui.input.pointer.util.VelocityTracker()
                detectDragGestures(onDragStart = { vt.resetTracking(); if (can && !st.rolling) st.tray.dice.forEach { it.held = true } }, onDragEnd = {
                    if (can && !st.rolling) { val v = vt.calculateVelocity(); val sp = sqrt(v.x * v.x + v.y * v.y); st.tray.dice.forEach { it.held = false }; fling(v.x, -v.y, (sp / 2600f).coerceIn(0.7f, 1.7f)) }
                }) { ch, d ->
                    ch.consume(); vt.addPosition(ch.uptimeMillis, ch.position)
                    if (can && !st.rolling) { val px = size.width / 2f / (st.tray.halfW + 0.35f); st.tray.dice.forEach { x -> x.p.x = (x.p.x + d.x / px).coerceIn(-st.tray.halfW + 1, st.tray.halfW - 1); x.p.y = (x.p.y - d.y / px).coerceIn(-st.tray.halfH + 1, st.tray.halfH - 1); x.p.z = 2.4f; x.w.set(-d.y * 0.6f, d.x * 0.6f, 0f); x.spin(0.016f) }; st.frame++ }
                }
            },
        ) {
            st.frame
            // 木框和絨布
            drawRect(wood); drawRoundRect(lerp(wood, Color.Black, 0.18f), Offset(r * 0.18f, r * 0.18f), Size(w - r * 0.36f, h - r * 0.36f), CornerRadius(r * 0.7f)); drawRoundRect(felt, Offset(r * 0.32f, r * 0.32f), Size(w - r * 0.64f, h - r * 0.64f), CornerRadius(r * 0.6f))
            drawRoundRect(Color.White, Offset(r * 0.6f, r * 0.6f), Size(w - r * 1.2f, h - r * 1.2f), CornerRadius(r * 0.45f), alpha = 0.12f, style = Stroke(r * 0.05f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.22f, r * 0.18f))))
            val c = Offset(w / 2, h / 2)
            st.tray.dice.forEach { d -> val lift = (d.p.z - 0.8f).coerceAtLeast(0f); val s = r * (1f + lift * 0.10f); drawOval(Color.Black, Offset(c.x + d.p.x * r + lift * r * 0.22f - s, c.y - d.p.y * r + lift * r * 0.3f - s * 0.86f), Size(s * 2, s * 1.86f), alpha = (0.24f - lift * 0.022f).coerceAtLeast(0.05f)) }
            st.tray.dice.sortedBy { it.p.z }.forEach { d -> die(d, c, r, skin, paint) }
        }
    }
}

private const val EYE = 26f
private fun DrawScope.die(d: Die, c: Offset, r: Float, skin: DiceSkin, paint: Paint) {
    val m = d.mat(); val s = d.shape
    val body = hexColor(skin.body[d.tone % skin.body.size]); val ink = hexColor(skin.ink)
    fun pr(v: V3): Offset { val z = d.p.z + v.z; val f = EYE / (EYE - z.coerceAtMost(EYE - 4)); return Offset(c.x + (d.p.x + v.x) * r * f, c.y - (d.p.y + v.y) * r * f) }
    val vs = s.verts.map { d.turn(it, m) }
    val eye = V3(-d.p.x, -d.p.y, EYE - d.p.z)
    val order = s.faces.indices.map { i -> i to d.turn(s.normals[i], m) }.filter { (i, n) -> n.dot(eye - d.turn(s.centers[i], m)) > 0 }.sortedBy { (_, n) -> n.z }
    for ((i, n) in order) {
        val f = s.faces[i]; val pts = f.map { pr(vs[it]) }
        val light = (n.x * -0.42f + n.y * 0.5f + n.z * 0.76f).coerceIn(-0.2f, 1f)
        val col = if (light > 0.62f) lerp(body, Color.White, (light - 0.62f) * 0.62f) else lerp(body, Color(0xFF2B2640), (0.62f - light) * 0.42f)
        val path = Path().apply { moveTo(pts[0].x, pts[0].y); for (k in 1 until pts.size) lineTo(pts[k].x, pts[k].y); close() }
        // 圓角：同色的粗邊把尖角磨掉，再畫一圈細細的亮邊
        drawPath(path, col, alpha = skin.glass); drawPath(path, col, alpha = skin.glass, style = Stroke(r * 0.10f, join = StrokeJoin.Round)); drawPath(path, Color.White, alpha = 0.22f, style = Stroke(r * 0.028f, join = StrokeJoin.Round))
        if (n.z < 0.12f) continue
        if (s.sides == 4) { corners(d, i, vs, n, ::pr, r, ink, paint); continue }
        // 數字貼在那一面上：用四個點把平面的字「變形」到傾斜的面上
        val ce = d.turn(s.centers[i], m); val up = (if (s.sides == 6) (vs[f[0]] + vs[f[1]]) * 0.5f - ce else if (s.sides == 10) vs[f.minByOrNull { if (it >= 10) 0 else 1 }!!] - ce else vs[f[0]] - ce).unit(); val side = up.cross(n)
        val inr = when (s.sides) { 6 -> 0.44f; 8 -> 0.33f; 10 -> 0.33f; 12 -> 0.36f; else -> 0.27f }
        val v = s.values[i]; val t = if (s.sides == 10) (if (d.tens) (if (v == 0) "00" else "${v * 10}") else "$v") else "$v"
        label(t, ce, up, side, inr, ::pr, ink, paint, under = (t == "6" || t == "9") && s.sides != 6)
    }
}
private fun DrawScope.corners(d: Die, i: Int, vs: List<V3>, n: V3, pr: (V3) -> Offset, r: Float, ink: Color, paint: Paint) {
    val s = d.shape; val f = s.faces[i]; val ce = f.fold(V3()) { a, k -> a + vs[k] } * (1f / 3)
    for (k in f) { val opp = s.faces.indices.first { k !in s.faces[it] }; val up = (vs[k] - ce).unit(); label("${s.values[opp]}", ce + (vs[k] - ce) * 0.46f, up, up.cross(n), 0.2f, pr, ink, paint) }
}
private val SRC = floatArrayOf(0f, 0f, 100f, 0f, 100f, 100f, 0f, 100f)
private fun DrawScope.label(t: String, c: V3, up: V3, side: V3, half: Float, pr: (V3) -> Offset, ink: Color, paint: Paint, under: Boolean = false) {
    val a = pr(c + up * half - side * half); val b = pr(c + up * half + side * half); val e = pr(c - up * half + side * half); val g = pr(c - up * half - side * half)
    val mt = Matrix(); if (!mt.setPolyToPoly(SRC, 0, floatArrayOf(a.x, a.y, b.x, b.y, e.x, e.y, g.x, g.y), 0, 4)) return
    paint.color = android.graphics.Color.argb(255, (ink.red * 255).toInt(), (ink.green * 255).toInt(), (ink.blue * 255).toInt()); paint.textSize = if (t.length > 1) 78f else 96f
    drawContext.canvas.nativeCanvas.apply { save(); concat(mt); drawText(t, 50f, 50f + paint.textSize * 0.35f, paint); if (under) drawRoundRect(30f, 90f, 70f, 98f, 4f, 4f, paint); restore() }
}
