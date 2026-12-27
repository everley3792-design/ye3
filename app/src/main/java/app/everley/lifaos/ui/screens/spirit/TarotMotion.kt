// File: app/src/main/java/app/everley/lifaos/ui/screens/spirit/TarotMotion.kt
package app.everley.lifaos.ui.screens.spirit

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
import app.everley.lifaos.ui.i18n.Text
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
import androidx.compose.ui.zIndex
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
import androidx.compose.ui.graphics.layer.drawLayer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** 自動進行的節拍：點一下變快，再點一下直接到結果，隨時可以喊停。 */
class Pace(start: Float = 1f) {
    var speed by mutableFloatStateOf(start); var stop by mutableStateOf(false); private val base = start
    fun tap() { speed = if (speed < base * 2f) base * 3f else 400f }
    fun rest() { speed = base; stop = false }
    suspend fun run(ms: Int, block: suspend (Float) -> Unit) { var t = 0f; var last = 0L; while (t < 1f) withFrameNanos { n -> val dt = if (last == 0L) 0f else (n - last) / 1e6f; last = n; t = (t + dt * speed / ms).coerceAtMost(1f) }.also { block(t) } }
    suspend fun wait(ms: Int) = run(ms) {}
}

/** 紙會彎：把牌切成六直條，每一條依照彎的高度放大和抬高。edge 是哪一邊翹起來（-1 左、1 右、0 中間拱起來）。 */
internal class PaperMesh { val v = FloatArray(7 * 2 * 2); val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG) }
internal fun DrawScope.bent(mesh: PaperMesh, b: android.graphics.Bitmap, x: Float, y: Float, a: Float, bend: Float, edge: Int, shade: Float = 0f) {
    val w = b.width.toFloat(); val h = b.height.toFloat(); val v = mesh.v; var cx = 0f; val xs = FloatArray(7); var px = 0f; var pz = 0f; val zs = FloatArray(7)
    for (i in 0..6) { val u = i / 6f; val z = (when (edge) { 1 -> u * u; -1 -> (1 - u) * (1 - u); else -> sin(u * Math.PI).toFloat() }) * bend * w * 0.42f; if (i > 0) { val dz = z - pz; px += sqrt(((w / 6) * (w / 6) - dz * dz).coerceAtLeast(w * w / 144)) }; xs[i] = px; zs[i] = z; pz = z }
    cx = when (edge) { 1 -> xs[0] + w / 2; -1 -> xs[6] - w / 2; else -> (xs[0] + xs[6]) / 2 }
    for (i in 0..6) { val s = 1f + zs[i] / (w * 4.4f); val lx = (xs[i] - cx) * s; val up = -zs[i] * 0.55f; v[i * 2] = lx; v[i * 2 + 1] = -h / 2 * s + up; v[14 + i * 2] = lx; v[14 + i * 2 + 1] = h / 2 * s + up }
    drawIntoCanvas { c -> val n = c.nativeCanvas; n.save(); n.translate(x, y); n.rotate(a); n.drawBitmapMesh(b, 6, 1, v, 0, null, 0, mesh.paint); n.restore() }
}

private class Strip { val m = Matrix(); val s = FloatArray(8); val d = FloatArray(8) }
/**
 * 一張真的會彎的牌。angle 0 是牌背、180 是牌面；curl 是兩邊差幾度，正的表示右邊先起來。
 * 每一條各自算角度、遠近和受光，翻到一半會看到紙的厚度，影子跟著高度變大變淡。
 */
@Composable
internal fun CurlCard(w: Dp, angle: () -> Float, curl: () -> Float, modifier: Modifier = Modifier, lift: () -> Float = { 0f }, back: @Composable () -> Unit, front: @Composable () -> Unit) {
    val lf = rememberGraphicsLayer(); val lb = rememberGraphicsLayer(); val st = remember { Strip() }; val N = 14
    Box(modifier.size(w, w * 1.5f).drawWithContent {
        drawContent()
        val W = size.width; val H = size.height; val f = angle(); val k = curl(); val x = FloatArray(N + 1); val z = FloatArray(N + 1); val sg = if (f < 0) -1f else 1f
        for (i in 1..N) { val u = (i - 0.5f) / N; val t = Math.toRadians((abs(f) + k * (u - 0.5f)).toDouble()); x[i] = x[i - 1] + (cos(t) * W / N).toFloat(); z[i] = z[i - 1] + (sin(t) * W / N * sg).toFloat() }
        val mid = (x[0] + x[N]) / 2; val low = z.min(); val up = lift() * W; val D = W * 5.5f; for (i in 0..N) { x[i] -= mid; z[i] += up - low }
        val hi = z.max() / W
        if (hi > 0.01f) { val sw = (x.max() - x.min()).coerceAtLeast(W * 0.12f); drawRoundRect(Brush.radialGradient(listOf(Color.Black.copy(alpha = (0.34f - hi * 0.16f).coerceAtLeast(0.08f)), Color.Transparent), Offset(W / 2 + hi * W * 0.05f, H / 2 + hi * H * 0.10f), H * 0.62f), Offset(W / 2 - sw / 2 - hi * W * 0.12f, hi * H * 0.08f), Size(sw + hi * W * 0.3f, H * (1 + hi * 0.04f)), CornerRadius(W * 0.12f)) }
        val order = (1..N).sortedBy { z[it] + z[it - 1] }
        for (i in order) {
            val face = x[i] < x[i - 1]; val dx = abs(x[i] - x[i - 1]); if (dx < W / N * 0.02f) continue
            val s0 = D / (D - z[i - 1]); val s1 = D / (D - z[i]); val u0 = (if (face) N - i else i - 1) / N.toFloat() * W; val u1 = u0 + W / N
            val ax = W / 2 + x[i - 1] * s0; val bx = W / 2 + x[i] * s1; val lx = if (face) bx else ax; val rx = if (face) ax else bx; val ls = if (face) s1 else s0; val rs = if (face) s0 else s1; val o = -(z[i] + z[i - 1]) * 0.10f
            st.s[0] = u0; st.s[1] = 0f; st.s[2] = u1; st.s[3] = 0f; st.s[4] = u1; st.s[5] = H; st.s[6] = u0; st.s[7] = H
            st.d[0] = lx - 0.6f; st.d[1] = H / 2 - H / 2 * ls + o; st.d[2] = rx + 0.6f; st.d[3] = H / 2 - H / 2 * rs + o; st.d[4] = rx + 0.6f; st.d[5] = H / 2 + H / 2 * rs + o; st.d[6] = lx - 0.6f; st.d[7] = H / 2 + H / 2 * ls + o
            if (!st.m.setPolyToPoly(st.s, 0, st.d, 0, 4)) continue
            val c = drawContext.canvas.nativeCanvas; val save = c.save(); c.concat(st.m); clipRect(u0, 0f, u1, H) { drawLayer(if (face) lf else lb); val slope = (z[i] - z[i - 1]) / (W / N); val sh = slope * (if (face) -1 else 1); if (sh > 0.02f) drawRoundRect(Color.Black, size = size, cornerRadius = CornerRadius(W * 0.11f), alpha = (sh * 0.30f).coerceAtMost(0.34f)) else if (sh < -0.02f) drawRoundRect(Color.White, size = size, cornerRadius = CornerRadius(W * 0.11f), alpha = (-sh * 0.26f).coerceAtMost(0.3f)) }; c.restoreToCount(save)
        }
        // 側面：最靠近你的那個邊看得到紙芯
        val e = abs(abs(f) - 90f); if (e < 40f && hi > 0.2f) { val i = if (z[N] > z[0]) N else 0; val s = D / (D - z[i]); val t = W * 0.018f * (1 - e / 40f) + 1.5f; drawRoundRect(Color(0xFFF3E4C2), Offset(W / 2 + x[i] * s - t / 2, H / 2 - H / 2 * s * 0.97f - z[i] * 0.2f), Size(t, H * s * 0.97f), CornerRadius(t / 2)) }
    }) {
        Box(Modifier.drawWithContent { lf.record { this@drawWithContent.drawContent() } }) { front() }
        Box(Modifier.drawWithContent { lb.record { this@drawWithContent.drawContent() } }) { back() }
    }
}
