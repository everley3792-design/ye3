// File: app/src/main/java/app/everley/lifaos/ui/screens/shop/GachaMachine.kt
package app.everley.lifaos.ui.screens.shop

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
import app.everley.lifaos.ui.i18n.contentDescription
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
import app.everley.lifaos.physics.BallJar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val CAPS = listOf("#F49AB5", "#FFD04A", "#7FD6C8", "#8C8AF0", "#F97A68", "#8FD8E8", "#B4EE8E")

/** 一顆扭蛋：上半透明、下半彩色，會跟著滾動轉。 */
internal fun DrawScope.capsule(x: Float, y: Float, r: Float, a: Float, c: Color, glass: Float = 0.75f) {
    rotate(a * 180f / PI.toFloat(), Offset(x, y)) {
        drawArc(lerp(Color.White, Color(0xFFDDF3F8), 0.6f), 180f, 180f, true, Offset(x - r, y - r), Size(r * 2, r * 2), alpha = glass)
        drawCircle(lerp(c, Color.White, 0.35f), r * 0.42f, Offset(x, y - r * 0.18f))
        drawArc(c, 0f, 180f, true, Offset(x - r, y - r), Size(r * 2, r * 2))
        drawRoundRect(Color(0xFFFFFDF4), Offset(x - r * 1.04f, y - r * 0.11f), Size(r * 2.08f, r * 0.22f), CornerRadius(r * 0.11f))
    }
    drawArc(Color.White, 200f, 50f, false, Offset(x - r * 0.74f, y - r * 0.74f), Size(r * 1.48f, r * 1.48f), alpha = 0.85f, style = Stroke(r * 0.14f, cap = StrokeCap.Round))
}

/**
 * 扭蛋機本人。轉鈕要自己轉：手指繞著它轉一整圈，才會「喀」一聲掉一顆。
 * 玻璃罩裡的扭蛋真的互相疊著，手機歪一邊它們就滾過去。
 */
@Composable
fun GachaMachine(color: Color, sign: String, enabled: Boolean, dropping: Boolean, onTurn: () -> Unit, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val live = LifaTheme.motion.enabled
    val jar = remember { BallJar(0f, 0f, 1f, 0.92f, 14, 0.205f) }
    var frame by remember { mutableIntStateOf(0) }
    var knob by remember { mutableFloatStateOf(0f) }
    var turned by remember { mutableFloatStateOf(0f) }
    val back = remember { Animatable(0f) }
    val tilt = rememberTilt { f -> jar.stir((f - 1.4f).coerceIn(0.3f, 1.6f), 0f) }
    val co = rememberCoroutineScope()
    val turn by rememberUpdatedState(onTurn)
    val can by rememberUpdatedState(enabled)
    val chute = remember { Animatable(0f) }
    LaunchedEffect(dropping) { if (dropping && live) { chute.snapTo(0f); chute.animateTo(1f, tween(620, easing = LinearEasing)); chute.snapTo(0f) } }
    if (live) LaunchedEffect(Unit) {
        var last = 0L; var rest = 0; var heard = 0L
        while (true) withFrameNanos { t ->
            val dt = if (last == 0L) 0f else ((t - last) / 1e9f).coerceAtMost(0.033f); last = t
            val gx = tilt.x.coerceIn(-0.8f, 0.8f); val gy = tilt.y.coerceIn(0.35f, 1f)
            if (abs(gx - jar.gx) > 0.05f) rest = 0
            jar.gx = gx; jar.gy = gy
            if (jar.still) rest++ else rest = 0
            // 都站穩了就不重畫，省電
            if (rest < 20 && dt > 0f) { jar.step(dt / 2); jar.step(dt / 2); frame++ }
            if (jar.knock > 1.5f && t - heard > 70_000_000L) { heard = t; SoundFx.play(Cue.WHEEL_TICK, rate = 0.7f + jar.knock * 0.1f, gain = (jar.knock * 0.12f).coerceAtMost(0.5f)) }
            jar.knock = 0f
        }
    }
    fun rotated(d: Float) {
        if (!can) return
        // 只能往右轉；往回轉有一點阻力
        val v = if (d < 0) d * 0.15f else d
        val a = ((turned + v) / 30f).toInt(); val b = (turned / 30f).toInt()
        turned = (turned + v).coerceAtLeast(0f); knob += v
        if (a != b) { Haptics.tick(ctx); SoundFx.play(Cue.TURN, gain = 0.8f); if (live) jar.stir(0.12f, 0.12f) }
        if (turned >= 345f) { turned = 0f; Haptics.stamp(ctx); if (live) jar.stir(0.7f, 0.2f); turn() }
    }
    BoxWithConstraints(modifier.fillMaxWidth().widthIn(max = 380.dp).aspectRatio(0.86f), contentAlignment = Alignment.TopCenter) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val u = w / 200f
        val cx = w / 2; val cy = 78f * u; val rr = 68f * u
        val kx = 100f * u; val ky = 178f * u; val kr = 21f * u
        val dark = lerp(color, Color(0xFF5B4636), 0.28f); val pale = lerp(color, Color.White, 0.45f)
        Canvas(
            Modifier.fillMaxSize().semantics { contentDescription = "扭蛋機，繞著轉鈕轉一圈，或點兩下直接轉"; role = Role.Button; onClick { if (can) { turn() }; true } }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val c = Offset(size.width / 2f, size.width / 200f * 178f)
                        if ((down.position - c).getDistance() > size.width * 0.24f) return@awaitEachGesture
                        down.consume()
                        var ang = atan2(down.position.y - c.y, down.position.x - c.x); var moved = 0f
                        while (true) {
                            val e = awaitPointerEvent(); val ch = e.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            val n = atan2(ch.position.y - c.y, ch.position.x - c.x); var d = n - ang
                            if (d > PI) d -= 2 * PI.toFloat(); if (d < -PI) d += 2 * PI.toFloat()
                            ang = n; moved += abs(d); rotated(d * 180f / PI.toFloat()); ch.consume()
                        }
                        if (moved < 0.12f && can) co.launch {
                            // 只是點一下：替你轉完這一圈
                            back.snapTo(0f); var was = 0f
                            back.animateTo(350f, tween(if (live) 700 else 0, easing = FastOutSlowInEasing)) { rotated(value - was); was = value }
                        }
                    }
                },
        ) {
            frame
            drawOval(Color(0xFF7A5A32), Offset(30f * u, 222f * u), Size(140f * u, 12f * u), alpha = 0.16f)
            // 機身
            drawRoundRect(dark, Offset(34f * u, 138f * u), Size(132f * u, 90f * u), CornerRadius(22f * u))
            drawRoundRect(color, Offset(34f * u, 134f * u), Size(132f * u, 88f * u), CornerRadius(22f * u))
            drawRoundRect(pale, Offset(44f * u, 141f * u), Size(112f * u, 8f * u), CornerRadius(4f * u), alpha = 0.6f)
            // 玻璃罩
            drawCircle(Color(0xFFE6F7FA), rr, Offset(cx, cy))
            clipPath(Path().apply { addOval(Rect(Offset(cx, cy), rr)) }) {
                drawRect(Color(0xFFCBE9F0), Offset(cx - rr, cy + rr * 0.92f), Size(rr * 2, rr * 0.1f))
                jar.balls.forEach { b -> capsule(cx + b.x * rr, cy + b.y * rr, b.r * rr, b.a, hexColor(CAPS[b.tone % CAPS.size])) }
            }
            drawCircle(Color.White, rr, Offset(cx, cy), alpha = 0.16f)
            drawCircle(pale, rr, Offset(cx, cy), style = Stroke(5f * u))
            drawArc(Color.White, 195f, 62f, false, Offset(cx - rr * 0.84f, cy - rr * 0.84f), Size(rr * 1.68f, rr * 1.68f), alpha = 0.9f, style = Stroke(6f * u, cap = StrokeCap.Round))
            drawRoundRect(dark, Offset(44f * u, 129f * u), Size(112f * u, 13f * u), CornerRadius(6f * u))
            drawRoundRect(color, Offset(78f * u, 2f * u), Size(44f * u, 13f * u), CornerRadius(6f * u))
            // 出口
            drawRoundRect(dark, Offset(118f * u, 188f * u), Size(38f * u, 26f * u), CornerRadius(9f * u))
            drawRoundRect(Color(0xFF4A3A2C), Offset(121f * u, 191f * u), Size(32f * u, 20f * u), CornerRadius(7f * u))
            if (chute.value > 0f) { val v = chute.value; val y = if (v < 0.5f) 178f + v * 2 * 24f else 202f - abs(sin((v - 0.5f) * 2 * PI.toFloat() * 1.5f)) * 9f * (1f - v) * 2; capsule(137f * u, y * u, 9f * u, v * 8f, hexColor(CAPS[(knob / 90f).toInt() % CAPS.size])) }
            // 價目牌
            drawRoundRect(Color(0xFFFFFDF4), Offset(44f * u, 158f * u), Size(30f * u, 34f * u), CornerRadius(8f * u))
            // 轉鈕
            drawCircle(dark, kr * 1.18f, Offset(kx, ky + 2f * u)); drawCircle(pale, kr * 1.18f, Offset(kx, ky))
            drawArc(p.star, -90f, turned / 345f * 360f, false, Offset(kx - kr * 1.32f, ky - kr * 1.32f), Size(kr * 2.64f, kr * 2.64f), style = Stroke(4f * u, cap = StrokeCap.Round))
            rotate(knob, Offset(kx, ky)) {
                drawCircle(Color(0xFFFFFDF4), kr, Offset(kx, ky)); drawRoundRect(if (enabled) p.star else p.line2, Offset(kx - kr * 0.92f, ky - kr * 0.3f), Size(kr * 1.84f, kr * 0.6f), CornerRadius(kr * 0.3f))
                drawCircle(Color.White, kr * 0.12f, Offset(kx + kr * 0.62f, ky))
            }
        }
        Column(Modifier.offset { IntOffset((44f * u).toInt(), (158f * u).toInt()) }.size(with(LocalDensity.current) { (30f * u).toDp() }, with(LocalDensity.current) { (34f * u).toDp() }), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            LifaIcon(if (sign == "FREE") "leaf" else if (sign.endsWith("券")) "ticket" else "bells", null, size = 18.dp)
            Text(sign.removeSuffix("券"), style = MaterialTheme.typography.labelLarge.copy(fontFamily = Fredoka), color = Color(0xFF5B4636), maxLines = 1)
        }
    }
}

/** 扭蛋在手上：左右拉開才會打開。越稀有的，外面那圈光亮得越久。 */
@Composable
internal fun CrackStage(best: Int, tone: Color, n: Int, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    val fall = remember { Animatable(0f) }
    val pull = remember { Animatable(0f) }
    val wob = remember { Animatable(0f) }
    var done by remember { mutableStateOf(false) }
    val glow = rememberLoop(0.6f, 1f, 700)
    fun open() { if (done) return; done = true; Haptics.stamp(ctx); SoundFx.play(Cue.POP); co.launch { pull.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 260f)); delay(120); onOpen() } }
    LaunchedEffect(Unit) {
        fall.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 130f)) ; SoundFx.play(Cue.DROP); Haptics.tick(ctx)
        while (!done) { delay(1500); if (!done && pull.value == 0f) { repeat(2) { wob.animateTo(9f, tween(90)); wob.animateTo(-9f, tween(120)) }; wob.animateTo(0f, spring(dampingRatio = 0.3f)); if (!done) SoundFx.play(Cue.STEP, gain = 0.4f) } }
    }
    StageOverlay({ open() }) {
        Text(if (n > 1) "$n 顆一起" else "拉開看看", style = MaterialTheme.typography.titleLarge, color = Color.White)
        Canvas(
            Modifier.padding(vertical = 18.dp).size(290.dp).semantics { contentDescription = "扭蛋，左右拉開，或點兩下打開"; onClick { open(); true } }
                .pointerInput(Unit) {
                    var ticks = 0
                    detectDragGestures(onDragStart = { ticks = 0 }, onDragEnd = { if (!done) co.launch { pull.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = 420f)) } }, onDragCancel = { if (!done) co.launch { pull.animateTo(0f) } }) { ch, d ->
                        ch.consume(); if (done) return@detectDragGestures
                        val v = (pull.value + (abs(d.x) + abs(d.y)) / size.width * 0.62f).coerceAtMost(0.5f)
                        if ((v * 14).toInt() != ticks) { ticks = (v * 14).toInt(); Haptics.tick(ctx) }
                        co.launch { pull.snapTo(v) }
                        if (v >= 0.42f) open()
                    }
                }.pointerInput(Unit) { detectTapGestures { open() } },
        ) {
            val r = size.minDimension * 0.3f; val c = Offset(center.x, center.y - (1f - fall.value) * size.height * 1.6f); val v = pull.value
            for (i in 0..best) drawCircle(tone, r * (1.35f + i * 0.22f) * (if (best > 0) glow.value else 0.9f) * (1f + v), c, alpha = 0.16f)
            if (best >= 2) for (i in 0 until 10) rotate(i * 36f + fall.value * 20f + v * 90f, c) { drawRoundRect(tone, Offset(c.x - 4f, c.y - r * (1.55f + v)), Size(8f, r * 0.26f), CornerRadius(4f), alpha = 0.8f) }
            rotate(wob.value + v * 8f, Offset(c.x, c.y + r)) {
                drawArc(tone, 0f, 180f, true, Offset(c.x - r, c.y - r + v * r * 1.2f), Size(r * 2, r * 2))
                drawRoundRect(Color(0xFFFFFDF4), Offset(c.x - r * 1.05f, c.y - r * 0.09f + v * r * 1.2f), Size(r * 2.1f, r * 0.18f), CornerRadius(r * 0.09f))
                if (v > 0.02f) drawCircle(Color.White, r * 0.7f * v * 2.2f, c, alpha = (0.9f - v * 0.5f).coerceAtLeast(0f))
                rotate(-v * 38f, Offset(c.x - r, c.y)) {
                    drawArc(lerp(Color.White, tone, 0.16f), 180f, 180f, true, Offset(c.x - r, c.y - r - v * r * 1.1f), Size(r * 2, r * 2), alpha = 0.95f)
                    drawArc(Color.White, 205f, 46f, false, Offset(c.x - r * 0.72f, c.y - r * 0.72f - v * r * 1.1f), Size(r * 1.44f, r * 1.44f), style = Stroke(r * 0.12f, cap = StrokeCap.Round))
                }
            }
        }
        Text("往旁邊拉，或點一下", style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.85f))
    }
}
