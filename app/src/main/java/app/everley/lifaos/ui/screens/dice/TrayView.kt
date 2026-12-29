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
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import app.everley.lifaos.physics.*
import kotlin.math.max
import kotlin.math.sqrt

/** 骰子的外觀：底色、數字色、材質；敲起來的聲音也跟著材質 */
enum class Stuff(val label: String, val pitch: Float) { RESIN("樹脂", 1.2f), METAL("金屬", 0.78f), GLASS("玻璃", 1.6f), STONE("石頭", 0.92f), WOOD("木頭", 1.0f), PEARL("珍珠", 1.32f) }
class DiceSkin(val id: String, val name: String, val body: List<String>, val ink: String, val stuff: Stuff = Stuff.RESIN)
val DICE_SKINS = listOf(
    DiceSkin("island", "島嶼", listOf("#3CC7B5", "#F49AB5", "#FFD04A", "#8C8AF0", "#F7A48B", "#77C35B"), "#FFFDF4"), DiceSkin("cream", "牛奶糖", listOf("#FFF3DC", "#F9E0C0"), "#8A5A3C", Stuff.PEARL),
    DiceSkin("ink", "墨水", listOf("#3A3459", "#4C4570"), "#FFE39A"), DiceSkin("ice", "冰塊", listOf("#A9E4F2", "#CFC1F7"), "#3E6E8C", Stuff.GLASS), DiceSkin("berry", "莓果", listOf("#D9668A", "#A94F86"), "#FFF6E2", Stuff.PEARL),
    DiceSkin("moss", "苔蘚", listOf("#6A9C6A", "#A3C58A"), "#FFFBE8", Stuff.STONE), DiceSkin("star", "星夜", listOf("#4A5AA8", "#2F3A78"), "#FFF3B0", Stuff.GLASS), DiceSkin("wood", "木頭", listOf("#C98F58", "#AD7642"), "#FFF3DC", Stuff.WOOD),
    DiceSkin("gold", "黃銅", listOf("#D9A94A", "#C08A36"), "#4A3416", Stuff.METAL), DiceSkin("silver", "舊銀", listOf("#B9C1CC", "#97A2B0"), "#2E3642", Stuff.METAL), DiceSkin("amber", "琥珀", listOf("#E8963A", "#C96F24"), "#FFF1D0", Stuff.GLASS), DiceSkin("slate", "石板", listOf("#6E7681", "#8D94A0"), "#F5F0E6", Stuff.STONE),
)
/** 每一種面數可以有自己的樣子：meta 裡的 d20=gold */
internal fun skinFor(meta: RecordEntity, sides: Int, tens: Boolean = false): DiceSkin = DICE_SKINS.firstOrNull { it.id == meta.d("d" + if (tens) 100 else sides) } ?: DICE_SKINS.firstOrNull { it.id == meta.d("skin") } ?: DICE_SKINS[0]

class TrayState {
    val tray = DiceTray(5f, 6f)
    var frame by mutableIntStateOf(0)
    var rolling by mutableStateOf(false)
    /** 留著不丟的骰子 */
    val kept = mutableStateListOf<Die>()
    /** 每丟一次加一；同一個動作裡可以接著再丟（爆骰） */
    var round by mutableIntStateOf(0)
    fun go() { rolling = true; round++ }
    var onDone: (() -> Unit)? = null
    var onTimeout: (() -> Unit)? = null
    var fast = false
}

/**
 * 骰盤。從上面往下看，有一點點透視：飛得高的骰子比較大、影子離得比較遠。
 * 抓一顆就只動那一顆；從空的地方抓起來是整把。放手的速度就是丟出去的速度，拖出盤子就收走。
 */
@Composable
fun DiceTrayView(st: TrayState, look: (Die) -> DiceSkin, felt: Color, modifier: Modifier = Modifier, enabled: Boolean = true, onShake: (Float) -> Unit, onToss: (List<Die>, Float, Float) -> Unit, onTake: ((Die) -> Unit)? = null, onHold: ((Die) -> Unit)? = null, shakeEnabled: Boolean = false) {
    val ctx = LocalContext.current; val live = LifaTheme.motion.enabled; val wood = LifaTheme.colors.wood; val gold = LifaTheme.colors.star
    val shake by rememberUpdatedState(onShake); val toss by rememberUpdatedState(onToss); val take by rememberUpdatedState(onTake); val hold by rememberUpdatedState(onHold); val can by rememberUpdatedState(enabled); val skin by rememberUpdatedState(look)
    val tilt = rememberTilt(enabled && shakeEnabled) { f -> if (can && !st.rolling) shake(f.coerceIn(0.9f, 1.8f)) }
    var grabbing by remember { mutableStateOf(false) }
    /** 一格一格算，直到全部停穩；拿在手上的時候也要算，才推得開別的 */
    LaunchedEffect(st.round, grabbing) {
        if (!grabbing && (st.round == 0 || !st.rolling)) return@LaunchedEffect
        if ((!live || st.fast) && !grabbing) {
            var n=0;st.tray.gx=0f;st.tray.gy=0f
            while(!st.tray.rest&&n<1500){withFrameNanos{};repeat(12){if(!st.tray.rest&&n<1500){st.tray.step(1/60f);n++}};st.tray.hits.clear()}
            st.frame++;st.rolling=false
            if(st.tray.rest)st.onDone?.invoke() else st.onTimeout?.invoke()
            return@LaunchedEffect
        }
        var last = 0L; var heard = 0L; var settled = 0; var simulation=0f
        while (grabbing || settled < 10 && simulation < 25f) withFrameNanos { t ->
            val dt = if (last == 0L) 1 / 60f else ((t - last) / 1e9f).coerceIn(0.001f, 0.034f); last = t; if(!grabbing)simulation+=dt
            st.tray.gx = if(shakeEnabled)tilt.x.coerceIn(-0.6f,0.6f)*.3f else 0f; st.tray.gy = 0f; st.tray.step(dt)
            // 每一下碰撞都有聲音：越大力越響；互撞比撞桌布脆，材質不同音高不同
            st.tray.hits.maxByOrNull { it.power }?.let { h -> if (t - heard > 30_000_000L) { heard = t; val pitch = st.tray.dice.firstOrNull()?.let { skin(it).stuff.pitch } ?: 1.2f; SoundFx.play(Cue.DROP, rate = (pitch * (if (h.dice) 1.4f else 1f) + (h.power % 1f) * 0.16f).coerceIn(0.6f, 2f), gain = (h.power / 18f).coerceIn(0.06f, 1f)); if (h.power > 7f) Haptics.tick(ctx) } }
            st.tray.hits.clear(); if (st.tray.rest) settled++ else settled = 0; st.frame++
        }
        if (!grabbing) { st.rolling = false; if(settled>=10&&st.tray.rest){Haptics.stamp(ctx);st.onDone?.invoke()}else st.onTimeout?.invoke() }
    }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) } }
    BoxWithConstraints(modifier) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); st.frame; val n = st.tray.dice.size
        // 骰子多就把鏡頭拉遠
        val far by animateFloatAsState(if (n <= 2) 7.2f else if (n <= 5) 9f else if (n <= 9) 11f else if (n <= 16) 13.5f else if (n <= 28) 17f else 20f, spring(0.8f, 200f), label = "zoom"); val r = minOf(w, h) / far
        st.tray.halfW = w / 2 / r - 0.35f; st.tray.halfH = h / 2 / r - 0.35f; val rr by rememberUpdatedState(r)
        Canvas(Modifier.fillMaxSize().clip(RoundedCornerShape(34.dp)).semantics { contentDescription = "骰盤，甩一下就擲，抓一顆只丟那一顆" }.pointerInput(Unit) {
            awaitEachGesture {
                val d = awaitFirstDown(); if (!can || st.rolling || st.tray.dice.isEmpty()) return@awaitEachGesture
                fun at(o: Offset) = Offset((o.x - size.width / 2f) / rr, -(o.y - size.height / 2f) / rr)
                val q = at(d.position); val hit = st.tray.dice.filter { val x = it.p.x - q.x; val y = it.p.y - q.y; x * x + y * y < 1.3f }.minByOrNull { val x = it.p.x - q.x; val y = it.p.y - q.y; x * x + y * y - it.p.z }
                val vt = androidx.compose.ui.input.pointer.util.VelocityTracker(); vt.addPosition(d.uptimeMillis, d.position); var got = emptyList<Die>(); var now = d.position; val t0 = d.uptimeMillis; var menu = false
                /** 整把拿起來：在手指周圍擠成一團 */
                fun carry(o: Offset) { val c = at(o); val per = kotlin.math.ceil(sqrt(got.size.toDouble())).toInt().coerceIn(1, 4); got.forEachIndexed { i, x -> val col = i % per - (per - 1) / 2f; val row = i / per % per - (per - 1) / 2f; val lay = i / (per * per); x.to.set(c.x + col * 2.05f, c.y - row * 2.05f, 2.7f + lay * 2.1f) } }
                try {
                    while (true) {
                        val e = if (got.isEmpty() && hit != null && !menu && hold != null) withTimeoutOrNull((480 - (now.x * 0).toLong()).coerceAtLeast(60)) { awaitPointerEvent() } else awaitPointerEvent()
                        if (e == null) { if (android.os.SystemClock.uptimeMillis() - t0 > 430) { menu = true; Haptics.tap(ctx); hit?.let { hold?.invoke(it) } }; continue }
                        val ch = e.changes.firstOrNull { it.id == d.id } ?: break; vt.addPosition(ch.uptimeMillis, ch.position); now = ch.position
                        if (!menu && got.isEmpty() && (now - d.position).getDistance() > viewConfiguration.touchSlop) { got = if (hit != null) listOf(hit) else st.tray.dice.filter { it !in st.kept }; got.forEach { st.tray.hold(it) }; if (got.isNotEmpty()) { grabbing = true; SoundFx.play(Cue.DRAG, 1.2f); Haptics.tap(ctx) } }
                        if (got.isNotEmpty()) { carry(now); ch.consume() }
                        if (!ch.pressed) break
                    }
                    if (got.isEmpty()) { if (!menu && hit != null) { if (hit in st.kept) st.kept.remove(hit) else st.kept += hit; SoundFx.play(Cue.PICK); Haptics.tick(ctx); st.frame++ } }
                    else {
                        val gone = now.y < -8.dp.toPx() || now.y > size.height + 8.dp.toPx() || now.x < -8.dp.toPx() || now.x > size.width + 8.dp.toPx()
                        if (gone && got.size == 1 && take != null) { val x = got[0]; got = emptyList(); grabbing = false; take?.invoke(x) }
                        else { val v = vt.calculateVelocity(); val l = got; got = emptyList(); grabbing = false; toss(l, v.x / rr, -v.y / rr) }
                    }
                } finally { if (got.isNotEmpty()) { got.forEach { st.tray.release(it) }; grabbing = false; st.go() } else grabbing = false }
            }
        }) {
            st.frame
            // 木框和絨布
            drawRect(wood); drawRoundRect(lerp(wood, Color.Black, 0.18f), Offset(r * 0.18f, r * 0.18f), Size(w - r * 0.36f, h - r * 0.36f), CornerRadius(r * 0.7f)); drawRoundRect(felt, Offset(r * 0.32f, r * 0.32f), Size(w - r * 0.64f, h - r * 0.64f), CornerRadius(r * 0.6f))
            drawRoundRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.14f)), Offset(w * 0.42f, h * 0.38f), maxOf(w, h) * 0.72f), Offset(r * 0.32f, r * 0.32f), Size(w - r * 0.64f, h - r * 0.64f), CornerRadius(r * 0.6f))
            drawRoundRect(Color.White, Offset(r * 0.6f, r * 0.6f), Size(w - r * 1.2f, h - r * 1.2f), CornerRadius(r * 0.45f), alpha = 0.12f, style = Stroke(r * 0.05f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.22f, r * 0.18f))))
            val c = Offset(w / 2, h / 2)
            st.tray.dice.forEach { d -> shade(d, c, r) }
            st.tray.dice.sortedBy { it.p.z }.forEach { d -> if (d in st.kept) drawCircle(gold, r * 1.22f, Offset(c.x + d.p.x * r, c.y - d.p.y * r), alpha = 0.55f, style = Stroke(r * 0.16f)); die(d, c, r, skin(d), paint) }
        }
    }
}

/** 影子：真的把每個角沿著光投到桌上，圍起來的形狀就是影子；越高越淡、越散 */
private fun DrawScope.shade(d: Die, c: Offset, r: Float) {
    val m = d.mat(); val pts = d.shape.verts.map { v -> val q = d.turn(v, m); val z = (d.p.z + q.z).coerceAtLeast(0f); Offset(c.x + (d.p.x + q.x + z * 0.26f) * r, c.y - (d.p.y + q.y - z * 0.34f) * r) }.sortedWith(compareBy({ it.x }, { it.y }))
    fun half(l: List<Offset>): List<Offset> { val o = ArrayList<Offset>(); for (p in l) { while (o.size >= 2) { val a = o[o.size - 2]; val b = o[o.size - 1]; if ((b.x - a.x) * (p.y - a.y) - (b.y - a.y) * (p.x - a.x) <= 0) o.removeAt(o.size - 1) else break }; o += p }; return o.dropLast(1) }
    val hull = half(pts) + half(pts.asReversed()); if (hull.size < 3) return; val path = Path().apply { moveTo(hull[0].x, hull[0].y); for (k in 1 until hull.size) lineTo(hull[k].x, hull[k].y); close() }
    val up = (d.p.z - d.shape.inner).coerceAtLeast(0f); val a = (0.26f - up * 0.03f).coerceAtLeast(0.07f); val soft = r * (0.08f + up * 0.10f).coerceAtMost(0.8f)
    drawPath(path, Color.Black, alpha = a * 0.35f, style = Stroke(soft * 2f, join = StrokeJoin.Round)); drawPath(path, Color.Black, alpha = a * 0.4f, style = Stroke(soft, join = StrokeJoin.Round)); drawPath(path, Color.Black, alpha = a)
}

private const val EYE = 26f
private val HALF = V3(-0.23f, 0.28f, 0.93f)
private fun DrawScope.die(d: Die, c: Offset, r: Float, skin: DiceSkin, paint: Paint) {
    val m = d.mat(); val s = d.shape; val stuff = skin.stuff; val body = hexColor(skin.body[d.tone % skin.body.size]); val ink = hexColor(skin.ink); val see = if (stuff == Stuff.GLASS) 0.72f else 1f
    fun pr(v: V3): Offset { val z = d.p.z + v.z; val f = EYE / (EYE - z.coerceAtMost(EYE - 4)); return Offset(c.x + (d.p.x + v.x) * r * f, c.y - (d.p.y + v.y) * r * f) }
    val vs = s.verts.map { d.turn(it, m) }; val eye = V3(-d.p.x, -d.p.y, EYE - d.p.z); val all = s.faces.indices.map { i -> i to d.turn(s.normals[i], m) }
    fun shape(f: IntArray, k: Float = 1f): Path { val ce = if (k == 1f) null else f.fold(V3()) { a, i -> a + vs[i] } * (1f / f.size); return Path().apply { f.forEachIndexed { j, i -> val q = pr(if (ce == null) vs[i] else ce + (vs[i] - ce) * k); if (j == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }; close() } }
    // 透明的材質看得到底下那幾面
    if (see < 1f) all.filter { (i, n) -> n.dot(eye - d.turn(s.centers[i], m)) <= 0 }.forEach { (i, _) -> val q = shape(s.faces[i]); drawPath(q, lerp(body, Color.Black, 0.18f), alpha = 0.5f); drawPath(q, Color.White, alpha = 0.14f, style = Stroke(r * 0.03f)) }
    for ((i, n) in all.filter { (i, n) -> n.dot(eye - d.turn(s.centers[i], m)) > 0 }.sortedBy { (_, n) -> n.z }) {
        val f = s.faces[i]; val path = shape(f); val light = (n.x * -0.42f + n.y * 0.5f + n.z * 0.76f).coerceIn(-0.2f, 1f); val shine = n.dot(HALF).coerceAtLeast(0f)
        val depth = when (stuff) { Stuff.METAL -> 0.72f; Stuff.STONE -> 0.50f; else -> 0.42f }
        val col = if (light > 0.62f) lerp(body, Color.White, (light - 0.62f) * (if (stuff == Stuff.METAL) 0.9f else 0.62f)) else lerp(body, Color(0xFF2B2640), (0.62f - light) * depth)
        val ce = d.turn(s.centers[i], m); val pc = pr(ce)
        // 圓角：同色的粗邊把尖角磨掉，再畫一圈細細的亮邊
        drawPath(path, col, alpha = see); drawPath(path, col, alpha = see, style = Stroke(r * 0.10f, join = StrokeJoin.Round))
        when (stuff) {
            Stuff.METAL -> { val g = Offset(r * 0.7f, r * 0.7f); drawPath(path, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.34f * shine), Color.Transparent, Color.Black.copy(alpha = 0.18f), Color.White.copy(alpha = 0.2f * shine)), pc - g, pc + g)) }
            Stuff.PEARL -> { val g = Offset(r * 0.6f, r * 0.4f); val h = (n.x + n.y) * 0.5f + 0.5f; drawPath(path, Brush.linearGradient(listOf(Color(0xFFFFD6E8).copy(alpha = 0.30f * h), Color(0xFFD6F0FF).copy(alpha = 0.34f), Color(0xFFFFF4D0).copy(alpha = 0.28f * (1 - h))), pc - g, pc + g)) }
            Stuff.STONE, Stuff.WOOD -> clipPath(path) { val rnd = kotlin.random.Random(i * 31 + s.sides); if (stuff == Stuff.STONE) repeat(9) { val a = vs[f[rnd.nextInt(f.size)]]; val b = vs[f[rnd.nextInt(f.size)]]; val u = rnd.nextFloat(); val v = rnd.nextFloat(); val q = pr(ce + (a - ce) * (u * 0.9f) + (b - ce) * (v * 0.5f)); drawCircle(if (it % 3 == 0) Color.White else Color.Black, r * (0.02f + rnd.nextFloat() * 0.035f), q, alpha = 0.16f) } else { val a = (vs[f[0]] - vs[f[1]]).unit(); val b = a.cross(n); repeat(6) { val o = (it - 2.5f) * 0.26f; drawLine(Color(0xFF5A3A1E), pr(ce + b * o - a * 1.4f), pr(ce + b * (o + 0.05f) + a * 1.4f), r * 0.045f, alpha = 0.16f) } } }
            else -> Unit
        }
        // 光點：對著光的那一面最亮
        val spec = Math.pow(shine.toDouble(), when (stuff) { Stuff.GLASS, Stuff.METAL -> 22.0; Stuff.STONE, Stuff.WOOD -> 6.0; else -> 14.0 }).toFloat() * (when (stuff) { Stuff.STONE, Stuff.WOOD -> 0.10f; Stuff.METAL -> 0.55f; else -> 0.38f })
        if (spec > 0.03f) drawPath(path, Brush.radialGradient(listOf(Color.White.copy(alpha = spec), Color.Transparent), pc + Offset(-r * 0.22f, -r * 0.24f), r * 0.75f))
        drawPath(path, Color.White, alpha = 0.22f, style = Stroke(r * 0.028f, join = StrokeJoin.Round))
        if (n.z < 0.12f) continue
        if (s.sides == 4) { corners(d, i, vs, n, ::pr, r, ink, paint); continue }
        // 數字貼在那一面上：用四個點把平面的字「變形」到傾斜的面上
        val up = (if (s.sides == 6) (vs[f[0]] + vs[f[1]]) * 0.5f - ce else if (s.sides == 10) vs[f.minByOrNull { if (it >= 10) 0 else 1 }!!] - ce else vs[f[0]] - ce).unit(); val side = up.cross(n)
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
