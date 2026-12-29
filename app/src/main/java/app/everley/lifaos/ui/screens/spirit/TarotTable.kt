// File: app/src/main/java/app/everley/lifaos/ui/screens/spirit/TarotTable.kt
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.input.pointer.util.VelocityTracker
import app.everley.lifaos.data.content.TarotBook
import androidx.compose.ui.zIndex
import app.everley.lifaos.physics.CardTable
import app.everley.lifaos.physics.Deck
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** 抽出來的一張：哪一張牌、有沒有倒過來 */
class Pulled(val card: TarotCardEntity, val rev: Boolean)

private val NIGHT = listOf(Color(0xFF3A3566), Color(0xFF574C86), Color(0xFF6E5C8E))
private val CREAM = Color(0xFFFFF6DC)

/** 怎麼抽：全部自動、只幫我洗、全部自己來。記在 meta/tarotset。 */
class TableSet(val mode: String = "semi", val times: Int = 3, val way: String = "riffle", val turn: Double = 0.3, val fast: Float = 1f) {
    companion object { fun of(r: RecordEntity?) = TableSet(r?.d("mode").orEmpty().ifBlank { "semi" }, r?.d("times")?.toIntOrNull() ?: 3, r?.d("way").orEmpty().ifBlank { "riffle" }, r?.d("turn")?.toDoubleOrNull() ?: 0.3, r?.d("fast")?.toFloatOrNull() ?: 1f) }
}

/**
 * 牌桌：洗牌（抹、鴿尾、過手）→ 切牌 → 從扇形裡抽 → 自己翻。
 * 牌的順序從頭到尾都是真的，抽到哪一張就是洗出來的那一張；自動的時候也一樣。
 */
@Composable
fun TarotTable(cards: List<TarotCardEntity>, spread: TarotBook.Spread, own: Map<String, String>, tint: Color, set: TableSet, onClose: () -> Unit, onDone: (List<Pulled>, List<Pulled>) -> Unit) {
    val ctx = LocalContext.current; val live = LifaTheme.motion.enabled
    val by = remember(cards) { cards.associateBy { it.id } }
    val deck = remember { Deck(cards.map { it.id }, turn = set.turn) }; val pace = remember { Pace(set.fast) }
    val got = remember { mutableStateListOf<Pulled>() }
    var step by remember { mutableIntStateOf(0) }
    // 這一步是不是自動；自己來的時候也可以按「幫我做這一步」
    var help by remember { mutableIntStateOf(-1) }; val auto = help == step || set.mode == "auto" || (set.mode == "semi" && step < 2)
    LaunchedEffect(step) { pace.rest(); if (!live) pace.speed = 400f }
    Dialog({ SoundFx.play(Cue.SHEET_DOWN); onClose() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarsTone(true); HoldPopups()
        Column(Modifier.fillMaxSize().background(Brush.verticalGradient(NIGHT)).statusBarsPadding().navigationBarsPadding().then(if (auto) Modifier.pointerInput(step) { awaitEachGesture { val d = awaitFirstDown(false); val u = waitForUpOrCancellation(); if (u != null && !u.isConsumed && !d.isConsumed) { pace.tap(); Haptics.tick(ctx) } } } else Modifier), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                IconCircleButton("x", "收起來", { SoundFx.play(Cue.SHEET_DOWN); onClose() }, size = 48.dp)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Text(listOf("洗牌", "切牌", "抽 ${spread.spots.size} 張", "翻牌")[step], style = MaterialTheme.typography.headlineSmall, color = CREAM); Text(if (auto && step < 3) "${spread.name}・點一下快一點，再點一下直接好" else spread.name, style = MaterialTheme.typography.labelMedium, color = CREAM.copy(alpha = 0.7f)) }
                if (!auto) IconCircleButton("wand", "幫我做這一步", { help = step; SoundFx.play(Cue.GLOW, gain = 0.5f) }, size = 48.dp) else Spacer(Modifier.width(48.dp))
            }
            when (step) {
                0 -> ShuffleStage(deck, tint, auto, pace, set) { step = 1 }
                1 -> CutStage(deck, tint, auto, pace) { step = 2 }
                2 -> PickStage(deck, spread, tint, got.size, auto, pace) { i -> val c = deck.take(i); by[c.id]?.let { got += Pulled(it, c.rev) }; if (got.size >= spread.spots.size) step = 3 }
                else -> RevealStage(spread, got, own, tint, auto, pace) { onDone(got.toList(), deck.cards.mapNotNull { c -> by[c.id]?.let { Pulled(it, c.rev) } }) }
            }
        }
    }
    LaunchedEffect(Unit) { Haptics.tap(ctx) }
}

private fun DrawScope.card(b: ImageBitmap, x: Float, y: Float, a: Float, k: Float = 1f, lift: Float = 0f, dark: Float = 0f) {
    val w = b.width.toFloat(); val h = b.height.toFloat()
    if (lift > 0f) withTransform({ translate(x + lift * w * 0.05f, y + lift * w * 0.09f); rotate(a, Offset.Zero); scale(k, k, Offset.Zero) }) { drawRoundRect(Color.Black, Offset(-w / 2, -h / 2), Size(w, h), CornerRadius(w * 0.11f), alpha = 0.22f) }
    withTransform({ translate(x, y); rotate(a, Offset.Zero); scale(k, k, Offset.Zero) }) { drawImage(b, Offset(-w / 2, -h / 2)); if (dark > 0f) drawRoundRect(Color.Black, Offset(-w / 2, -h / 2), Size(w, h), CornerRadius(w * 0.11f), alpha = dark) }
}

// ───────────── 洗牌 ─────────────
@Composable
private fun ColumnScope.ShuffleStage(deck: Deck, tint: Color, auto: Boolean, pace: Pace, set: TableSet, onNext: () -> Unit) {
    val ctx = LocalContext.current; val live = LifaTheme.motion.enabled; val mesh = remember { PaperMesh() }
    var way by rememberSaveable { mutableStateOf(if (set.way == "mix") "smear" else set.way) }; var times by remember { mutableIntStateOf(0) }
    val table = remember { CardTable(deck.cards.size) }
    var frame by remember { mutableIntStateOf(0) }
    var finger by remember { mutableStateOf<Offset?>(null) }; var fv by remember { mutableStateOf(Offset.Zero) }; var trail by remember { mutableFloatStateOf(0f) }
    var run by remember { mutableFloatStateOf(1f) }; var from by remember { mutableStateOf<List<Boolean>>(emptyList()) }; val co = rememberCoroutineScope(); var busy by remember { mutableStateOf(false) }; var leaving by remember { mutableStateOf(false) }
    // 每洗一次，那疊牌的邊會歪掉一點；最後在桌上敲兩下才會整齊
    val loose = remember { FloatArray(80) { (kotlin.random.Random.nextFloat() - 0.5f) } }; var mess by remember { mutableFloatStateOf(0f) }
    suspend fun riffle() { if (busy) return; busy = true; from = deck.riffle(); times++; var beat = 0; SoundFx.play(Cue.DRAG, 1.1f, 0.5f)
        pace.run(if (live) 1900 else 1) { t -> run = t; val b = if (t in 0.24f..0.66f) ((t - 0.24f) / 0.42f * 9).toInt() + 1 else if (t in 0.76f..0.92f) 10 + ((t - 0.76f) / 0.16f * 4).toInt() else beat; if (b != beat) { beat = b; SoundFx.play(Cue.SHUFFLE, if (b < 10) 0.9f + b * 0.03f else 1.3f, if (b % 3 == 1) 0.8f else 0.35f); Haptics.tick(ctx) } }
        mess = 0.7f; SoundFx.play(Cue.CUT, 1.2f, 0.7f); Haptics.tap(ctx); busy = false }
    suspend fun over() { if (busy) return; busy = true; deck.overhand(); from = emptyList(); times++; var beat = -1; pace.run(if (live) 1000 else 1) { t -> run = t; val b = (t * 6).toInt(); if (b != beat && b < 6) { beat = b; SoundFx.play(Cue.CUT, 1.25f + b * 0.03f, 0.5f); Haptics.tick(ctx) } }; mess = 1f; busy = false }
    suspend fun square() { repeat(2) { k -> pace.run(170) { t -> run = 2f + k + t; if (t > 0.5f) mess = mess.coerceAtMost(if (k == 0) 0.45f else 0f) }; SoundFx.play(Cue.CUT, 0.95f, 0.6f); Haptics.tap(ctx) }; run = 1f }
    suspend fun leave() { if (leaving) return; leaving = true; if (times == 0) deck.smear(); finger = null; if (way == "smear") { table.gather(); SoundFx.play(Cue.SHUFFLE, 1.1f, 0.6f); pace.wait(if (live) 800 else 1); table.pile(); mess = 0.5f; way = "riffle" }; square(); Haptics.stamp(ctx); pace.wait(160); onNext() }
    Text(if (auto) "心裡想著那件事就好。覺得可以了，就喊停" else when (way) { "smear" -> "整隻手放上去，抹亂它"; "riffle" -> "往上滑，讓兩半的牌交錯落下"; else -> "往上滑，一小疊一小疊搬到前面" }, style = MaterialTheme.typography.bodyLarge, color = CREAM.copy(alpha = 0.8f))
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val cw = (minOf(maxWidth, maxHeight * 0.7f) * 0.31f); val cpx = with(LocalDensity.current) { cw.roundToPx() }; val back = rememberBack(cpx, cpx * 3 / 2, tint); val bmp = remember(back) { back.asAndroidBitmap() }
        remember(cpx, constraints.maxWidth, constraints.maxHeight) { table.w = constraints.maxWidth.toFloat(); table.h = constraints.maxHeight.toFloat(); table.cw = cpx.toFloat(); table.ch = cpx * 1.5f; table.pile(); 0 }
        LaunchedEffect(auto) { if (!auto) return@LaunchedEffect; pace.wait(350)
            if (set.way == "smear" || set.way == "mix") { way = "smear"; val cx = table.w / 2; val cy = table.h / 2; pace.run(if (live) 3000 else 1) { t -> val a = t * 19f; val r = table.w * (0.12f + 0.2f * t); val nx = cx + cos(a) * r; val ny = cy + sin(a * 1.13f) * r * 1.15f; val o = finger; fv = if (o == null) Offset.Zero else Offset((nx - o.x) * 60 , (ny - o.y) * 60).let { v -> if (v.getDistance() > cpx * 22f) v * (cpx * 22f / v.getDistance()) else v }; finger = Offset(nx, ny); if (pace.stop) return@run }; finger = null; deck.smear(); times++; if (set.way == "mix") { table.gather(); pace.wait(750); table.pile(); way = "riffle" } }
            val n = if (set.way == "smear") 0 else if (set.times <= 0) 40 else set.times
            if (n > 0) { if (way == "smear") way = "riffle"; for (k in 0 until n) { if (pace.stop && times > 0) break; if (way == "over") over() else riffle(); pace.wait(140) } }
            leave() }
        LaunchedEffect(Unit) {
            var last = 0L; var heard = 0L
            while (true) withFrameNanos { t ->
                val dt = if (last == 0L) 1 / 60f else ((t - last) / 1e9f).coerceIn(0.001f, 0.033f); last = t
                val f = finger
                if (f != null && way == "smear") { table.push(f.x, f.y, fv.x, fv.y, dt); if (hypot(fv.x, fv.y) > cpx) table.mixOrder(2) }
                if (f != null || !table.calm) { table.step(dt); frame++ }
                if (table.rustle > 0.02f && t - heard > 150_000_000L) { heard = t; SoundFx.play(Cue.SHUFFLE, 0.9f + (t % 7) * 0.04f, (table.rustle * 2.2f).coerceIn(0.12f, 0.8f)); if (table.rustle > 0.12f) Haptics.tick(ctx) }
            }
        }
        LaunchedEffect(way) { if (way != "smear" && !leaving) table.gather() }
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "牌堆" }.then(if (auto) Modifier else Modifier.pointerInput(way) {
            val vt = VelocityTracker()
            if (way == "smear") awaitEachGesture {
                val d = awaitFirstDown(); vt.resetTracking(); vt.addPosition(d.uptimeMillis, d.position); finger = d.position; fv = Offset.Zero
                do { val e = awaitPointerEvent(); val ch = e.changes.firstOrNull { it.id == d.id } ?: break; vt.addPosition(ch.uptimeMillis, ch.position); trail += (ch.position - ch.previousPosition).getDistance(); finger = ch.position; val v = vt.calculateVelocity(); fv = Offset(v.x, v.y); ch.consume(); if (trail > cpx * 9) { trail = 0f; times++; deck.smear() } } while (ch.pressed)
                finger = null
            } else detectVerticalDragGestures(onDragStart = { trail = 0f }) { ch, dy -> ch.consume(); trail += dy; if (trail < -cpx * 0.35f) { trail = 0f; co.launch { if (way == "riffle") riffle() else over() } } }
        })) {
            frame; val x = size.width / 2; val y = size.height / 2; val n = deck.cards.size; val t = run; val thick = cpx * 0.0034f
            // 桌布：一塊絨布，中間亮一點
            drawOval(Brush.radialGradient(listOf(Color(0x33FFF0D8), Color.Transparent), Offset(x, y), size.minDimension * 0.62f), Offset(x - size.minDimension * 0.62f, y - size.minDimension * 0.62f), Size(size.minDimension * 1.24f, size.minDimension * 1.24f))
            fun stack(k: Int, dx: Float, dy: Float, a: Float = 0f) { card(back, x + dx, y + dy, a, lift = 1.6f); for (i in 0 until k step 2) { val j = loose[i % 80] * mess * cpx * 0.09f; card(back, x + dx + j, y + dy - i * thick, a + loose[(i * 7) % 80] * mess * 4f); if (i % 8 == 0) drawLine(Color(0xFF8A7440), Offset(x + dx + j - cpx * 0.44f, y + dy - i * thick + cpx * 0.75f), Offset(x + dx + j + cpx * 0.44f, y + dy - i * thick + cpx * 0.75f), cpx * 0.004f, alpha = 0.35f) } }
            if (way == "smear" || !table.calm) table.order.forEach { c -> card(back, c.x, c.y, c.a, lift = if (abs(c.vx) + abs(c.vy) > cpx) 0.35f else 0.12f) }
            else if (t >= 2f) { val q = sin((t - 2f).let { it - it.toInt() } * Math.PI).toFloat(); stack(n, 0f, -q * cpx * 0.12f) }
            else if (way == "riffle" && t < 1f && from.size == n) {
                val left = from.count { it }; val open = (t / 0.20f).coerceAtMost(1f).let { it * it * (3 - 2 * it) }; val slide = ((t - 0.68f) / 0.09f).coerceIn(0f, 1f); val arch = ((t - 0.76f) / 0.18f).coerceIn(0f, 1f); val bridge = if (t < 0.76f) 0f else sin(arch * Math.PI).toFloat()
                var li = 0; var ri = 0; val fl = IntArray(n); val fq = FloatArray(n)
                for (i in 0 until n) { val L = from[i]; fl[i] = if (L) li++ else ri++; fq[i] = ((t - (0.24f + i / n.toFloat() * 0.40f)) / 0.045f).coerceIn(0f, 1f) }
                // 落下的：左右交錯疊著；最後拱成橋再一張一張塌下去
                for (i in 0 until n) if (fq[i] >= 1f && i % 2 == 0) { val L = from[i]; val o = (if (L) -1 else 1) * cpx * 0.36f * (1 - slide); val drop = if (arch > 0f) (bridge * (1f + i / n.toFloat() * 0.5f)) else 0f; if (drop > 0.02f) bent(mesh, bmp, x + o, y - i * thick, (if (L) -3f else 3f) * (1 - slide), drop * 0.75f, 0) else card(back, x + o, y - i * thick, (if (L) -3f else 3f) * (1 - slide)) }
                // 還在手上的：兩半往外開，靠中間的邊被拇指扳起來
                for (i in n - 1 downTo 0) if (fq[i] < 1f && (i % 2 == 0 || i > n - 4)) { val L = from[i]; val side = if (L) -1f else 1f; val m = if (L) left else n - left; val q = fq[i]; val px = x + side * cpx * (0.36f + 0.24f * (1 - q)) * open; val py = y - (m - fl[i]) * thick * 1.4f * (1 - q) - i * thick * q - open * (1 - q) * cpx * 0.10f; bent(mesh, bmp, px, py, side * 9f * open * (1 - q), open * (1 - q) * (0.55f + 0.35f * (1 - fl[i] / m.toFloat())), if (L) 1 else -1) }
            } else if (way == "over" && t < 1f) {
                val packs = 6; stack((n * (1 - t * 0.8f)).toInt(), 0f, 0f); for (k in 0 until packs) { val s = k / packs.toFloat() * 0.8f; val q = ((t - s) / 0.24f).coerceIn(0f, 1f); if (q <= 0f || q >= 1f) continue; val up = sin(q * Math.PI).toFloat(); for (i in 0 until 7) card(back, x + up * cpx * 0.12f, y - up * cpx * 1.15f - i * thick * 2, -up * 7f, lift = if (i == 0) 2f * up else 0f) }
            } else stack(n, 0f, 0f)
        }
    }
    if (!auto) SegTabs(listOf(ChipOption("smear", "抹牌"), ChipOption("riffle", "鴿尾"), ChipOption("over", "過手")), way, { if (!busy) way = it }, Modifier.padding(horizontal = 24.dp))
    Text(if (times == 0) "洗到你覺得可以了為止" else "洗了 $times 次", style = MaterialTheme.typography.labelLarge, color = CREAM.copy(alpha = 0.7f), modifier = Modifier.padding(top = 8.dp))
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (auto) NookButton(if (pace.stop) "好，停在這裡" else "喊停", { pace.stop = true; Haptics.stamp(ctx) }, Modifier.weight(1f), kind = ButtonKind.LEAF, big = true, enabled = !pace.stop)
        else { if (way != "smear") NookButton("洗一次", { co.launch { if (way == "riffle") riffle() else over() } }, Modifier.weight(1f), kind = ButtonKind.SOFT)
            NookButton("洗好了", { if (!busy) co.launch { leave() } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check") }
    }
}

// ───────────── 切牌 ─────────────
@Composable
private fun ColumnScope.CutStage(deck: Deck, tint: Color, auto: Boolean, pace: Pace, onNext: () -> Unit) {
    val ctx = LocalContext.current; val co = rememberCoroutineScope()
    var at by remember { mutableFloatStateOf(0.5f) }; val off = remember { Animatable(Offset.Zero, Offset.VectorConverter) }; val under = remember { Animatable(0f) }; var busy by remember { mutableStateOf(false) }
    Text(if (auto) "切在哪裡，也是剛剛好的地方" else "從你想切的地方拿起來，放到旁邊", style = MaterialTheme.typography.bodyLarge, color = CREAM.copy(alpha = 0.8f))
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val cw = minOf(maxWidth, maxHeight * 0.7f) * 0.4f; val cpx = with(LocalDensity.current) { cw.roundToPx() }; val back = rememberBack(cpx, cpx * 3 / 2, tint); val gap = cpx * 0.0065f; val n = 60
        // 切完之後邊會差一點點，再輕輕推齊
        val skew = remember { FloatArray(60) { kotlin.random.Random.nextFloat() - 0.5f } }; var ragged by remember { mutableFloatStateOf(0f) }
        suspend fun finish() { busy = true; Haptics.stamp(ctx); SoundFx.play(Cue.CUT); deck.cut(at); ragged = 1f; off.animateTo(Offset(cpx * 0.56f, (n * (1 - at)) * gap), spring(0.7f, 420f * pace.speed.coerceAtMost(8f))); under.animateTo(1f, spring(0.72f, 300f * pace.speed.coerceAtMost(8f))); SoundFx.play(Cue.CUT, 0.9f); Haptics.tap(ctx); pace.run(260) { ragged = 1 - it }; SoundFx.play(Cue.DROP, 1.4f, 0.4f); pace.wait(160); onNext() }
        LaunchedEffect(auto) { if (auto && !busy) { pace.wait(300); at = deck.stopAt() / deck.cards.size.toFloat(); pace.run(520) { t -> val e = t * t * (3 - 2 * t); off.snapTo(Offset(cpx * 0.9f * e, -cpx * 0.35f * sin(e * Math.PI).toFloat())) }; finish() } }
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "切牌" }.pointerInput(auto) {
            if (!auto) detectDragGestures(onDragStart = { o -> if (!busy) { val bottom = size.height / 2f + cpx * 0.75f; at = ((o.y - (bottom - n * gap)) / (n * gap)).let { if (o.y < bottom - n * gap) 0.5f else it }.coerceIn(0.12f, 0.88f); SoundFx.play(Cue.DRAG); Haptics.tap(ctx) } }, onDragEnd = {
                if (!busy && off.value.getDistance() > cpx * 0.4f) co.launch { finish() } else if (!busy) co.launch { off.animateTo(Offset.Zero, spring(0.6f, 500f)) }
            }) { ch, d -> ch.consume(); if (!busy) co.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { off.snapTo(off.value + d) } }
        }) {
            val x = size.width / 2; val base = size.height / 2; val k = (n * (1 - at)).toInt(); val u = under.value
            // 下半疊；切完之後搬到上半疊的上面
            val bx = x + off.value.x * u - cpx * 0.5f * u * (1 - u) * 1.6f; val by = base - (n - k) * gap * u - sin(u * Math.PI).toFloat() * cpx * 0.7f
            // 牌的側邊：每隔幾張一條淡淡的線，看得出是一疊牌
            fun edge(cx: Float, cy: Float, i: Int) { if (i % 4 == 0) drawLine(Color(0xFF8A7440), Offset(cx - cpx * 0.44f, cy + cpx * 0.75f), Offset(cx + cpx * 0.44f, cy + cpx * 0.75f), cpx * 0.004f, alpha = 0.4f) }
            fun low() { for (i in 0 until k) { card(back, bx + skew[i] * ragged * cpx * 0.05f, by - i * gap, skew[i] * ragged * 2.4f, lift = if (i == 0) 1f else 0f); edge(bx, by - i * gap, i) } }
            fun top() { val a = off.value.x / cpx * 2.2f * (1 - u); for (i in k until n) { card(back, x + off.value.x, base + off.value.y - i * gap, a, lift = if (i == k && off.value != Offset.Zero) 1.5f else 0f); if (abs(a) < 0.6f) edge(x + off.value.x, base + off.value.y - i * gap, i) } }
            if (u < 0.5f) { low(); top() } else { top(); low() }
        }
    }
    if (!auto) NookButton("不用切", { if (!busy) onNext() }, Modifier.padding(16.dp), kind = ButtonKind.SOFT)
}

// ───────────── 抽牌 ─────────────
/** 牌陣縮小後每個位置的中心（像素），和一張牌的寬度 */
private fun place(sp: List<TarotBook.Spot>, w: Float, h: Float, maxCard: Float): Pair<List<Offset>, Float> {
    val mx = sp.maxOf { it.x } + 1f; val my = sp.maxOf { it.y } + 1f; val gx = 0.16f
    val cw = minOf(w / (mx + (mx + 1) * gx), h / ((my + (my + 1) * 0.09f) * 1.5f), maxCard); val ch = cw * 1.5f
    val tw = mx * cw + (mx - 1) * gx * cw; val th = my * ch + (my - 1) * 0.09f * ch
    return sp.map { Offset((w - tw) / 2 + (it.x * (1 + gx) + 0.5f) * cw, (h - th) / 2 + (it.y * 1.09f + 0.5f) * ch) } to cw
}

@Composable
private fun ColumnScope.PickStage(deck: Deck, spread: TarotBook.Spread, tint: Color, have: Int, auto: Boolean, pace: Pace, onPick: (Int) -> Unit) {
    val ctx = LocalContext.current; val co = rememberCoroutineScope(); val need = spread.spots.size
    val turn = remember { Animatable(0f) }; val pull = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var held by remember { mutableIntStateOf(-1) }; var fly by remember { mutableStateOf<Pair<Offset, Float>?>(null) }; val prog = remember { Animatable(0f) }; var busy by remember { mutableStateOf(false) }; var spin by remember { mutableFloatStateOf(0f) }; var call by remember { mutableIntStateOf(0) }
    val now by rememberUpdatedState(have)
    Text(spread.spots.getOrNull(have)?.let { "第 ${have + 1} 張：${it.name}" } ?: "", style = MaterialTheme.typography.titleMedium, color = CREAM)
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val W = constraints.maxWidth.toFloat(); val H = constraints.maxHeight.toFloat()
        val cpx = (minOf(W, H * 0.62f) * 0.27f).roundToInt(); val back = rememberBack(cpx, cpx * 3 / 2, tint)
        val (slots, sw) = remember(spread.id, W, H) { place(spread.spots, W, H * 0.46f, cpx.toFloat()) }
        val R = cpx * 4.6f; val cx = W / 2; val cy = H * 0.72f + R; val stepA = 3.3f
        fun ang(i: Int) = (i - deck.cards.size / 2f) * stepA + turn.value
        fun hit(o: Offset): Int { val a = Math.toDegrees(atan2((o.x - cx).toDouble(), (cy - o.y).toDouble())).toFloat(); val rad = hypot(o.x - cx, o.y - cy); if (rad < R - cpx * 1.1f || rad > R + cpx * 1.1f) return -1; val i = ((a - turn.value + cpx * 0.0f) / stepA + deck.cards.size / 2f).roundToInt(); return if (i in deck.cards.indices) i else -1 }
        fun take(i: Int, start: Offset, vel: Float = 0f) { if (busy || have >= need) return; busy = true; co.launch { SoundFx.play(Cue.CUT, 1.2f, (0.6f + vel / 9000f).coerceAtMost(1f)); Haptics.stamp(ctx); fly = start to ang(i); held = i; spin = (vel / 30f).coerceIn(-200f, 200f); prog.snapTo(0f); prog.animateTo(1f, spring(0.78f, (170f + vel.let { kotlin.math.abs(it) } / 40f) * pace.speed.coerceIn(1f, 8f))); SoundFx.play(Cue.DROP, 1.3f, 0.6f); onPick(i); held = -1; pull.snapTo(Offset.Zero); fly = null; busy = false } }
        // 自動抽：牌扇自己慢慢滑過去，喊停或停下來的那張就是你的
        LaunchedEffect(auto) { if (!auto) return@LaunchedEffect; pace.wait(260)
            while (now < need) { val a = turn.value; val c0 = call; val span = deck.cards.size * stepA / 2 * 0.72f; val to = (if (a > 0) -1 else 1) * span * (0.35f + kotlin.random.Random.nextFloat() * 0.65f); var heard = 0
                pace.run(1500) { t -> if (call == c0) { val e = 1 - (1 - t) * (1 - t) * (1 - t); turn.snapTo(a + (to - a) * e); val k = (turn.value / stepA).toInt(); if (k != heard) { heard = k; if (k % 3 == 0) SoundFx.play(Cue.WHEEL_TICK, 1.2f, 0.25f) } } }
                val i = (deck.cards.size / 2f - turn.value / stepA).roundToInt().coerceIn(deck.cards.indices); held = i; pace.wait(180); val q = Math.toRadians(ang(i).toDouble()); val was = now; take(i, Offset(cx + R * sin(q).toFloat(), cy - R * cos(q).toFloat())); if (kotlinx.coroutines.withTimeoutOrNull(15_000L) { while (now == was || busy) withFrameNanos {}; true } != true) return@LaunchedEffect } }
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "牌扇，點一張或往上抽出來" }.pointerInput(have, deck.cards.size, auto) {
            if (auto) return@pointerInput
            awaitEachGesture {
                val d = awaitFirstDown(); if (busy) return@awaitEachGesture; val i = hit(d.position); held = i; if (i >= 0) Haptics.tick(ctx)
                val vt = VelocityTracker(); vt.addPosition(d.uptimeMillis, d.position); var mode = 0; var sum = Offset.Zero; co.launch { turn.stop() }
                while (true) {
                    val e = awaitPointerEvent(); val ch = e.changes.firstOrNull { it.id == d.id } ?: break; val m = ch.position - ch.previousPosition; sum += m; vt.addPosition(ch.uptimeMillis, ch.position)
                    if (mode == 0 && sum.getDistance() > viewConfiguration.touchSlop) mode = if (abs(sum.y) > abs(sum.x) && sum.y < 0 && i >= 0) 2 else 1
                    if (mode == 1) { held = -1; co.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { turn.snapTo((turn.value + m.x / R * 57.3f).coerceIn(-deck.cards.size * stepA / 2, deck.cards.size * stepA / 2)) } }
                    if (mode == 2) co.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { pull.snapTo(pull.value + m) }
                    ch.consume(); if (!ch.pressed) break
                }
                val v = vt.calculateVelocity(); val a0 = Math.toRadians(ang(i).toDouble()); val rest = Offset(cx + R * sin(a0).toFloat(), cy - R * cos(a0).toFloat())
                if (mode == 0 && i >= 0) take(i, rest) else if (mode == 2) { if (pull.value.y < -cpx * 0.45f || v.y < -900f) take(i, rest + pull.value, v.x) else { co.launch { pull.animateTo(Offset.Zero, spring(0.6f, 500f)) }; held = -1 } }
                else if (mode == 1) { held = -1; co.launch { turn.animateDecay(v.x / R * 57.3f, exponentialDecay(1.3f)) { if (value < -deck.cards.size * stepA / 2 || value > deck.cards.size * stepA / 2) co.launch { turn.stop() } } } }
            }
        }) {
            spread.spots.forEachIndexed { k, s -> val o = slots[k]; val q = sw / cpx; if (k < have) card(back, o.x, o.y, if (s.turn) 90f else 0f, q) else withTransform({ rotate(if (s.turn) 90f else 0f, o) }) { drawRoundRect(CREAM, o - Offset(sw / 2, sw * 0.75f), Size(sw, sw * 1.5f), CornerRadius(sw * 0.11f), alpha = if (k == have) 0.85f else 0.3f, style = Stroke(if (k == have) 3.dp.toPx() else 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f)))) } }
            for (i in deck.cards.indices) {
                val a = ang(i) + (if (held >= 0 && i != held && abs(i - held) < 6) (if (i > held) 1 else -1) * (6 - abs(i - held)) * 0.42f else 0f); if (abs(a) > 36f) continue; if (i == held && (fly != null)) continue
                val up = if (i == held) cpx * 0.28f else 0f; val q = Math.toRadians(a.toDouble()); val o = if (i == held) pull.value else Offset.Zero
                card(back, cx + (R + up) * sin(q).toFloat() + o.x, cy - (R + up) * cos(q).toFloat() + o.y, a * (1 - (o.getDistance() / (cpx * 3)).coerceAtMost(1f)), lift = if (i == held) 1.4f else 0f)
            }
            fly?.let { (s, a) -> val t = prog.value; val to = slots[have.coerceAtMost(slots.size - 1)]; val end = if (spread.spots[have.coerceAtMost(need - 1)].turn) 90f else 0f; card(back, s.x + (to.x - s.x) * t, s.y + (to.y - s.y) * t - sin((t.coerceIn(0f, 1f)) * Math.PI).toFloat() * cpx * 0.3f, a + (end - a) * t + spin * sin(t.coerceIn(0f, 1f) * Math.PI).toFloat(), 1f + (sw / cpx - 1f) * t, lift = 2.4f * (1 - t.coerceIn(0f, 1f)) + 0.2f) }
        }
    }
    if (auto) NookButton("就是這張", { call++; pace.tap(); Haptics.stamp(ctx) }, Modifier.padding(16.dp), kind = ButtonKind.LEAF, big = true) else Text("左右滑動牌扇；點一張，或往上抽出來", style = MaterialTheme.typography.labelLarge, color = CREAM.copy(alpha = 0.7f), modifier = Modifier.padding(16.dp))
}

// ───────────── 翻牌 ─────────────
@Composable
private fun ColumnScope.RevealStage(spread: TarotBook.Spread, got: List<Pulled>, own: Map<String, String>, tint: Color, auto: Boolean, pace: Pace, onDone: () -> Unit) {
    val co = rememberCoroutineScope(); val ctx = LocalContext.current; val live = LifaTheme.motion.enabled
    val open = remember { mutableStateListOf(*Array(got.size) { false }) }; val flips = remember { List(got.size) { Animatable(0f) } }; val curl = remember { List(got.size) { Animatable(0f) } }; var top by remember { mutableIntStateOf(-1) }
    val tilt = rememberTilt()
    fun turn(i: Int, dir: Float = 1f, v: Float = 0f) { if (open[i]) return; open[i] = true; top = i; SoundFx.play(Cue.FLIP, 0.95f + i * 0.03f); co.launch { curl[i].animateTo(26f * dir, spring(1f, 700f)); curl[i].animateTo(0f, spring(0.34f, 260f)) }; co.launch { if (live) flips[i].animateTo(180f * dir, spring(0.72f, 105f), v) else flips[i].snapTo(180f * dir) }; co.launch { delay(230); SoundFx.play(Cue.DROP, 1.4f, 0.4f); Haptics.stamp(ctx); if (TarotBook.suit(got[i].card.nameEn) == null) SoundFx.play(Cue.GLOW, gain = 0.6f) } }
    val all = open.all { it }
    LaunchedEffect(auto) { if (auto) { pace.wait(420); got.indices.forEach { if (!open[it]) { turn(it, if (it % 2 == 0) 1f else -1f); pace.wait(if (got.size <= 3) 760 else 420) } } } }
    Text(if (all) (if (got.size == 1) got[0].card.name + if (got[0].rev) "（逆位）" else "" else "都翻開了") else "從旁邊把牌掀起來，或點一下", style = MaterialTheme.typography.titleMedium, color = CREAM)
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val (slots, sw) = remember(spread.id, constraints) { place(spread.spots, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), constraints.maxWidth * 0.62f) }
        val d = LocalDensity.current; val w = with(d) { sw.toDp() }
        got.forEachIndexed { i, x -> val sp = spread.spots[i]
            val f = flips[i]; val k = curl[i]
            Box(Modifier.offset { IntOffset((slots[i].x - sw / 2).roundToInt(), (slots[i].y - sw * 0.75f).roundToInt()) }.zIndex(if (top == i) 5f else if (sp.turn) 2f else 1f).size(w, w * 1.5f)
                .pointerInput(i) {
                    // 抓著哪一邊，那一邊先起來；掀不到一半放手，它會自己蓋回去
                    var vx = 0f; var side = 1f; val vt = VelocityTracker()
                    fun back() { if (!open[i]) { co.launch { f.animateTo(0f, spring(0.5f, 260f)) }; co.launch { k.animateTo(0f, spring(0.4f, 300f)) } } }
                    detectDragGestures(onDragStart = { o -> top = i; vt.resetTracking(); side = if (o.x > size.width / 2) 1f else -1f; SoundFx.play(Cue.DRAG, 1.2f, 0.5f) }, onDragCancel = { back() }, onDragEnd = { vx = vt.calculateVelocity().x * -side; if (!open[i]) { if (abs(f.value) > 78f || vx > 900f) turn(i, side, (vx / sw * 90f).coerceIn(0f, 900f) * side) else back() } }) { ch, dd -> ch.consume(); vt.addPosition(ch.uptimeMillis, ch.position); if (!open[i]) { val a = (abs(f.value) + dd.x * -side / sw * 120f).coerceIn(0f, 168f); co.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { f.snapTo(a * side) }; co.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { k.snapTo(sin(Math.toRadians(a.toDouble())).toFloat() * 62f * side) }; if (a.toInt() / 45 != (a - abs(dd.x) / sw * 120f).toInt() / 45) Haptics.tick(ctx) } }
                }.clickable(onClickLabel = "翻開${sp.name}") { if (open[i]) top = i else turn(i) }
                .graphicsLayer { rotationZ = if (sp.turn) 90f else 0f; clip = false }) {
                CurlCard(w, { f.value }, { k.value + (if (open[i] && f.isRunning) (f.velocity * 0.045f).coerceIn(-34f, 34f) else 0f) }, lift = { abs(sin(Math.toRadians(f.value.toDouble()))).toFloat() * 0.10f }, back = { TarotBack(w, Modifier.glare { tilt.x * 0.9f - 1.2f + abs(f.value) / 60f }, tint) }) { TarotCardFace(x.card, x.rev, w, Modifier.glare { tilt.x * 0.9f + (abs(f.value) - 180f) / 60f }, own[x.card.id].orEmpty(), names = w > 64.dp) }
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp)) {
        if (all) NookButton("看看它在說什麼", onDone, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "book", big = true) else if (!auto) NookButton(if (got.size == 1) "翻開" else "一張一張翻開", { co.launch { got.indices.forEach { if (!open[it]) { turn(it, if (it % 2 == 0) 1f else -1f); delay(if (live) 260 else 1) } } } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "cards")
    }
}
