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

/**
 * 牌桌：洗牌（抹、鴿尾、過手）→ 切牌 → 從扇形裡抽 → 自己翻。
 * 牌的順序從頭到尾都是真的，抽到哪一張就是洗出來的那一張。
 */
@Composable
fun TarotTable(cards: List<TarotCardEntity>, spread: TarotBook.Spread, own: Map<String, String>, tint: Color, onClose: () -> Unit, onDone: (List<Pulled>, List<Pulled>) -> Unit) {
    val ctx = LocalContext.current
    val by = remember(cards) { cards.associateBy { it.id } }
    val deck = remember { Deck(cards.map { it.id }) }
    val got = remember { mutableStateListOf<Pulled>() }
    var step by rememberSaveable { mutableIntStateOf(0) }
    Dialog({ SoundFx.play(Cue.SHEET_DOWN); onClose() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarsTone(true); HoldPopups()
        Column(Modifier.fillMaxSize().background(Brush.verticalGradient(NIGHT)).statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                IconCircleButton("x", "收起來", { SoundFx.play(Cue.SHEET_DOWN); onClose() }, size = 48.dp)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Text(listOf("洗牌", "切牌", "抽 ${spread.spots.size} 張", "翻牌")[step], style = MaterialTheme.typography.headlineSmall, color = CREAM); Text(spread.name, style = MaterialTheme.typography.labelMedium, color = CREAM.copy(alpha = 0.7f)) }
                Spacer(Modifier.width(48.dp))
            }
            when (step) {
                0 -> ShuffleStage(deck, tint) { step = 1 }
                1 -> CutStage(deck, tint) { step = 2 }
                2 -> PickStage(deck, spread, tint, got.size) { i -> val c = deck.take(i); by[c.id]?.let { got += Pulled(it, c.rev) }; if (got.size >= spread.spots.size) step = 3 }
                else -> RevealStage(spread, got, own, tint) { onDone(got.toList(), deck.cards.mapNotNull { c -> by[c.id]?.let { Pulled(it, c.rev) } }) }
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
private fun ColumnScope.ShuffleStage(deck: Deck, tint: Color, onNext: () -> Unit) {
    val ctx = LocalContext.current; val live = LifaTheme.motion.enabled
    var way by rememberSaveable { mutableStateOf("smear") }; var times by rememberSaveable { mutableIntStateOf(0) }
    val table = remember { CardTable(deck.cards.size) }
    var frame by remember { mutableIntStateOf(0) }
    var finger by remember { mutableStateOf<Offset?>(null) }; var fv by remember { mutableStateOf(Offset.Zero) }; var trail by remember { mutableFloatStateOf(0f) }
    // 鴿尾和過手：0 到 1 的進度
    val run = remember { Animatable(1f) }; var from by remember { mutableStateOf<List<Boolean>>(emptyList()) }; val co = rememberCoroutineScope()
    fun riffle() { if (run.isRunning) return; from = deck.riffle(); times++; co.launch { run.snapTo(0f); SoundFx.play(Cue.SHUFFLE, 1.1f); launch { repeat(9) { delay(70); Haptics.tick(ctx) } }; run.animateTo(1f, tween(if (live) 1150 else 1, easing = LinearEasing)); SoundFx.play(Cue.CUT, 1.2f, 0.7f); Haptics.tap(ctx) } }
    fun over() { if (run.isRunning) return; deck.overhand(); from = emptyList(); times++; co.launch { run.snapTo(0f); launch { repeat(6) { SoundFx.play(Cue.CUT, 1.25f + it * 0.03f, 0.5f); Haptics.tick(ctx); delay(130) } }; run.animateTo(1f, tween(if (live) 900 else 1, easing = LinearEasing)) } }
    Text(when (way) { "smear" -> "整隻手放上去，抹亂它"; "riffle" -> "往上滑，讓兩半的牌交錯落下"; else -> "往上滑，一小疊一小疊搬到前面" }, style = MaterialTheme.typography.bodyLarge, color = CREAM.copy(alpha = 0.8f))
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val cw = (minOf(maxWidth, maxHeight * 0.7f) * 0.27f); val cpx = with(LocalDensity.current) { cw.roundToPx() }; val back = rememberBack(cpx, cpx * 3 / 2, tint)
        remember(cpx, constraints.maxWidth, constraints.maxHeight) { table.w = constraints.maxWidth.toFloat(); table.h = constraints.maxHeight.toFloat(); table.cw = cpx.toFloat(); table.ch = cpx * 1.5f; table.pile(); 0 }
        LaunchedEffect(way) {
            if (way != "smear") { table.gather() }
            var last = 0L; var heard = 0L
            while (true) withFrameNanos { t ->
                val dt = if (last == 0L) 1 / 60f else ((t - last) / 1e9f).coerceIn(0.001f, 0.033f); last = t
                val f = finger
                if (f != null && way == "smear") { table.push(f.x, f.y, fv.x, fv.y, dt); if (hypot(fv.x, fv.y) > cpx) table.mixOrder(2) }
                if (f != null || !table.calm) { table.step(dt); frame++ }
                if (table.rustle > 0.02f && t - heard > 150_000_000L) { heard = t; SoundFx.play(Cue.SHUFFLE, 0.9f + (t % 7) * 0.04f, (table.rustle * 2.2f).coerceIn(0.12f, 0.8f)); if (table.rustle > 0.12f) Haptics.tick(ctx) }
            }
        }
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "牌堆" }.pointerInput(way) {
            val vt = VelocityTracker()
            if (way == "smear") awaitEachGesture {
                val d = awaitFirstDown(); vt.resetTracking(); vt.addPosition(d.uptimeMillis, d.position); finger = d.position; fv = Offset.Zero
                do { val e = awaitPointerEvent(); val ch = e.changes.firstOrNull { it.id == d.id } ?: break; vt.addPosition(ch.uptimeMillis, ch.position); trail += (ch.position - ch.previousPosition).getDistance(); finger = ch.position; val v = vt.calculateVelocity(); fv = Offset(v.x, v.y); ch.consume(); if (trail > cpx * 9) { trail = 0f; times++; deck.smear() } } while (ch.pressed)
                finger = null
            } else detectVerticalDragGestures(onDragStart = { trail = 0f }) { ch, dy -> ch.consume(); trail += dy; if (trail < -cpx * 0.35f) { trail = 0f; if (way == "riffle") riffle() else over() } }
        }) {
            frame; val x = size.width / 2; val y = size.height / 2; val n = deck.cards.size; val t = run.value
            if (way == "smear" || !table.calm) table.order.forEach { c -> card(back, c.x, c.y, c.a) }
            else if (way == "riffle" && t < 1f) {
                val left = from.count { it }; var li = 0; var ri = 0; val open = (t / 0.22f).coerceAtMost(1f).let { it * it * (3 - 2 * it) }; val close = ((t - 0.88f) / 0.12f).coerceIn(0f, 1f)
                val landed = ArrayList<Int>(); val air = ArrayList<Triple<Boolean, Int, Float>>()
                for (i in 0 until n) { val L = from.getOrElse(i) { true }; val idx = if (L) li++ else ri++; val s = 0.24f + i / n.toFloat() * 0.56f; val q = ((t - s) / 0.09f).coerceIn(0f, 1f); if (q >= 1f) landed += i else air += Triple(L, idx, q) }
                // 還在手上的：兩半往外打開、邊緣翹起來
                air.asReversed().forEach { (L, i, q) -> val side = if (L) -1f else 1f; val m = if (L) left else n - left; val px = x + side * cpx * 0.74f * open * (1 - q); val py = y - (m - i) * 0.9f * (1 - q) - sin(q * Math.PI).toFloat() * cpx * 0.14f; card(back, px, py, side * 11f * open * (1 - q)) }
                landed.forEach { i -> val L = from.getOrElse(i) { true }; val o = (if (L) -1 else 1) * cpx * 0.17f * (1 - close); card(back, x + o, y - i * cpx * 0.0022f, (if (L) -2.4f else 2.4f) * (1 - close)) }
            } else if (way == "over" && t < 1f) {
                val packs = 6; for (k in 0 until packs) { val s = k / packs.toFloat() * 0.8f; val q = ((t - s) / 0.24f).coerceIn(0f, 1f); val up = sin(q * Math.PI).toFloat(); for (i in 0 until 6) card(back, x + up * cpx * 0.12f, y - up * cpx * 1.15f - i * 1.6f + (if (q >= 1f) k * 1.2f else -k * 1.2f), -up * 7f) }
            } else for (i in 0 until 18) card(back, x - i * 0.5f, y - i * 1.1f, 0f, lift = if (i == 0) 1.4f else 0f)
        }
    }
    SegTabs(listOf(ChipOption("smear", "抹牌"), ChipOption("riffle", "鴿尾"), ChipOption("over", "過手")), way, { way = it }, Modifier.padding(horizontal = 24.dp))
    Text(if (times == 0) "洗到你覺得可以了為止" else "洗了 $times 次", style = MaterialTheme.typography.labelLarge, color = CREAM.copy(alpha = 0.7f), modifier = Modifier.padding(top = 8.dp))
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (way != "smear") NookButton("洗一次", { if (way == "riffle") riffle() else over() }, Modifier.weight(1f), kind = ButtonKind.SOFT)
        NookButton("洗好了", { co.launch { if (times == 0) deck.smear(); finger = null; table.gather(); SoundFx.play(Cue.CUT); Haptics.stamp(ctx); delay(if (live && way == "smear") 650 else 60); onNext() } }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "check")
    }
}

// ───────────── 切牌 ─────────────
@Composable
private fun ColumnScope.CutStage(deck: Deck, tint: Color, onNext: () -> Unit) {
    val ctx = LocalContext.current; val co = rememberCoroutineScope()
    var at by remember { mutableFloatStateOf(0.5f) }; val off = remember { Animatable(Offset.Zero, Offset.VectorConverter) }; val under = remember { Animatable(0f) }; var busy by remember { mutableStateOf(false) }
    Text("從你想切的地方拿起來，放到旁邊", style = MaterialTheme.typography.bodyLarge, color = CREAM.copy(alpha = 0.8f))
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val cw = minOf(maxWidth, maxHeight * 0.7f) * 0.4f; val cpx = with(LocalDensity.current) { cw.roundToPx() }; val back = rememberBack(cpx, cpx * 3 / 2, tint); val gap = cpx * 0.0065f; val n = 60
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "切牌" }.pointerInput(Unit) {
            detectDragGestures(onDragStart = { o -> if (!busy) { val bottom = size.height / 2f + cpx * 0.75f; at = ((o.y - (bottom - n * gap)) / (n * gap)).let { if (o.y < bottom - n * gap) 0.5f else it }.coerceIn(0.12f, 0.88f); SoundFx.play(Cue.DRAG); Haptics.tap(ctx) } }, onDragEnd = {
                if (!busy && off.value.getDistance() > cpx * 0.4f) co.launch { busy = true; Haptics.stamp(ctx); SoundFx.play(Cue.CUT); deck.cut(at); off.animateTo(Offset(cpx * 0.56f, (n * (1 - at)) * gap), spring(0.7f, 420f)); under.animateTo(1f, spring(0.72f, 300f)); SoundFx.play(Cue.CUT, 0.9f); Haptics.tap(ctx); delay(160); onNext() } else if (!busy) co.launch { off.animateTo(Offset.Zero, spring(0.6f, 500f)) }
            }) { ch, d -> ch.consume(); if (!busy) co.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { off.snapTo(off.value + d) } }
        }) {
            val x = size.width / 2; val base = size.height / 2; val k = (n * (1 - at)).toInt(); val u = under.value
            // 下半疊；切完之後搬到上半疊的上面
            val bx = x + off.value.x * u - cpx * 0.5f * u * (1 - u) * 1.6f; val by = base - (n - k) * gap * u - sin(u * Math.PI).toFloat() * cpx * 0.7f
            // 牌的側邊：每隔幾張一條淡淡的線，看得出是一疊牌
            fun edge(cx: Float, cy: Float, i: Int) { if (i % 4 == 0) drawLine(Color(0xFF8A7440), Offset(cx - cpx * 0.44f, cy + cpx * 0.75f), Offset(cx + cpx * 0.44f, cy + cpx * 0.75f), cpx * 0.004f, alpha = 0.4f) }
            fun low() { for (i in 0 until k) { card(back, bx, by - i * gap, 0f, lift = if (i == 0) 1f else 0f); edge(bx, by - i * gap, i) } }
            fun top() { val a = off.value.x / cpx * 2.2f * (1 - u); for (i in k until n) { card(back, x + off.value.x, base + off.value.y - i * gap, a, lift = if (i == k && off.value != Offset.Zero) 1.5f else 0f); if (abs(a) < 0.6f) edge(x + off.value.x, base + off.value.y - i * gap, i) } }
            if (u < 0.5f) { low(); top() } else { top(); low() }
        }
    }
    NookButton("不用切", { if (!busy) onNext() }, Modifier.padding(16.dp), kind = ButtonKind.SOFT)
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
private fun ColumnScope.PickStage(deck: Deck, spread: TarotBook.Spread, tint: Color, have: Int, onPick: (Int) -> Unit) {
    val ctx = LocalContext.current; val co = rememberCoroutineScope(); val need = spread.spots.size
    val turn = remember { Animatable(0f) }; val pull = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var held by remember { mutableIntStateOf(-1) }; var fly by remember { mutableStateOf<Pair<Offset, Float>?>(null) }; val prog = remember { Animatable(0f) }; var busy by remember { mutableStateOf(false) }
    Text(spread.spots.getOrNull(have)?.let { "第 ${have + 1} 張：${it.name}" } ?: "", style = MaterialTheme.typography.titleMedium, color = CREAM)
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val W = constraints.maxWidth.toFloat(); val H = constraints.maxHeight.toFloat()
        val cpx = (minOf(W, H * 0.62f) * 0.27f).roundToInt(); val back = rememberBack(cpx, cpx * 3 / 2, tint)
        val (slots, sw) = remember(spread.id, W, H) { place(spread.spots, W, H * 0.46f, cpx.toFloat()) }
        val R = cpx * 4.6f; val cx = W / 2; val cy = H * 0.72f + R; val stepA = 3.3f
        fun ang(i: Int) = (i - deck.cards.size / 2f) * stepA + turn.value
        fun hit(o: Offset): Int { val a = Math.toDegrees(atan2((o.x - cx).toDouble(), (cy - o.y).toDouble())).toFloat(); val rad = hypot(o.x - cx, o.y - cy); if (rad < R - cpx * 1.1f || rad > R + cpx * 1.1f) return -1; val i = ((a - turn.value + cpx * 0.0f) / stepA + deck.cards.size / 2f).roundToInt(); return if (i in deck.cards.indices) i else -1 }
        fun take(i: Int, start: Offset) { if (busy || have >= need) return; busy = true; co.launch { SoundFx.play(Cue.CUT, 1.2f); Haptics.stamp(ctx); fly = start to ang(i); held = i; prog.snapTo(0f); prog.animateTo(1f, spring(0.78f, 170f)); SoundFx.play(Cue.DROP, 1.3f, 0.6f); onPick(i); held = -1; pull.snapTo(Offset.Zero); fly = null; busy = false } }
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "牌扇，點一張或往上抽出來" }.pointerInput(have, deck.cards.size) {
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
                if (mode == 0 && i >= 0) take(i, rest) else if (mode == 2) { if (pull.value.y < -cpx * 0.45f || v.y < -900f) take(i, rest + pull.value) else { co.launch { pull.animateTo(Offset.Zero, spring(0.6f, 500f)) }; held = -1 } }
                else if (mode == 1) { held = -1; co.launch { turn.animateDecay(v.x / R * 57.3f, exponentialDecay(1.3f)) { if (value < -deck.cards.size * stepA / 2 || value > deck.cards.size * stepA / 2) co.launch { turn.stop() } } } }
            }
        }) {
            spread.spots.forEachIndexed { k, s -> val o = slots[k]; val q = sw / cpx; if (k < have) card(back, o.x, o.y, if (s.turn) 90f else 0f, q) else withTransform({ rotate(if (s.turn) 90f else 0f, o) }) { drawRoundRect(CREAM, o - Offset(sw / 2, sw * 0.75f), Size(sw, sw * 1.5f), CornerRadius(sw * 0.11f), alpha = if (k == have) 0.85f else 0.3f, style = Stroke(if (k == have) 3.dp.toPx() else 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f)))) } }
            for (i in deck.cards.indices) {
                val a = ang(i); if (abs(a) > 34f) continue; if (i == held && (fly != null)) continue
                val up = if (i == held) cpx * 0.28f else 0f; val q = Math.toRadians(a.toDouble()); val o = if (i == held) pull.value else Offset.Zero
                card(back, cx + (R + up) * sin(q).toFloat() + o.x, cy - (R + up) * cos(q).toFloat() + o.y, a * (1 - (o.getDistance() / (cpx * 3)).coerceAtMost(1f)), lift = if (i == held) 1.4f else 0f)
            }
            fly?.let { (s, a) -> val t = prog.value; val to = slots[have.coerceAtMost(slots.size - 1)]; val end = if (spread.spots[have.coerceAtMost(need - 1)].turn) 90f else 0f; card(back, s.x + (to.x - s.x) * t, s.y + (to.y - s.y) * t - sin((t.coerceIn(0f, 1f)) * Math.PI).toFloat() * cpx * 0.3f, a + (end - a) * t, 1f + (sw / cpx - 1f) * t, lift = 2.4f * (1 - t.coerceIn(0f, 1f)) + 0.2f) }
        }
    }
    Text("左右滑動牌扇；點一張，或往上抽出來", style = MaterialTheme.typography.labelLarge, color = CREAM.copy(alpha = 0.7f), modifier = Modifier.padding(16.dp))
}

// ───────────── 翻牌 ─────────────
@Composable
private fun ColumnScope.RevealStage(spread: TarotBook.Spread, got: List<Pulled>, own: Map<String, String>, tint: Color, onDone: () -> Unit) {
    val co = rememberCoroutineScope(); val ctx = LocalContext.current; val live = LifaTheme.motion.enabled
    val open = remember { mutableStateListOf(*Array(got.size) { false }) }; val flips = remember { List(got.size) { Animatable(0f) } }; var top by remember { mutableIntStateOf(-1) }
    val tilt = rememberTilt()
    fun turn(i: Int, v: Float = 0f) { if (open[i]) return; open[i] = true; top = i; SoundFx.play(Cue.FLIP, 0.95f + i * 0.03f); co.launch { if (live) flips[i].animateTo(180f, spring(0.62f, 130f), v) else flips[i].snapTo(180f) }; co.launch { delay(180); Haptics.stamp(ctx); if (TarotBook.suit(got[i].card.nameEn) == null) SoundFx.play(Cue.GLOW, gain = 0.6f) } }
    val all = open.all { it }
    Text(if (all) (if (got.size == 1) got[0].card.name + if (got[0].rev) "（逆位）" else "" else "都翻開了") else "點一下，或用手指把牌掀開", style = MaterialTheme.typography.titleMedium, color = CREAM)
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val (slots, sw) = remember(spread.id, constraints) { place(spread.spots, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), constraints.maxWidth * 0.62f) }
        val d = LocalDensity.current; val w = with(d) { sw.toDp() }
        got.forEachIndexed { i, x -> val sp = spread.spots[i]
            val f = flips[i]
            Box(Modifier.offset { IntOffset((slots[i].x - sw / 2).roundToInt(), (slots[i].y - sw * 0.75f).roundToInt()) }.zIndex(if (top == i) 5f else if (sp.turn) 2f else 1f).size(w, w * 1.5f)
                .pointerInput(i) {
                    var vx = 0f
                    detectHorizontalDragGestures(onDragStart = { top = i; SoundFx.play(Cue.DRAG, 1.2f, 0.5f) }, onDragEnd = { if (!open[i]) { if (f.value > 62f || vx > 900f) turn(i, vx / sw * 180f * 0.4f) else co.launch { f.animateTo(0f, spring(0.55f, 300f)) } } }) { ch, dx -> ch.consume(); vx = dx * 60; if (!open[i]) co.launch { f.snapTo((f.value + abs(dx) / sw * 150f * (if (dx * (if (f.value == 0f) dx else 1f) >= 0) 1 else -1)).coerceIn(0f, 170f)) } }
                }.clickable(onClickLabel = "翻開${sp.name}") { if (open[i]) top = i else turn(i) }
                .graphicsLayer { val a = f.value; val up = sin(Math.toRadians(a.toDouble().coerceIn(0.0, 180.0))).toFloat(); rotationZ = if (sp.turn) 90f else 0f; rotationY = if (a <= 90f) a else a - 180f; cameraDistance = 14f * density; val k = 1f + up * 0.14f; scaleX = k; scaleY = k; translationY = -up * sw * 0.12f; shadowElevation = 4f + up * 34f; shape = RoundedCornerShape(sw * 0.11f / density); ambientShadowColor = Color.Black; spotShadowColor = Color.Black }) {
                // 掀到一半的時候看得到紙的厚度
                val front by remember { derivedStateOf { f.value > 90f } }
                if (front) TarotCardFace(x.card, x.rev, w, Modifier.glare { tilt.x * 0.9f + (f.value - 180f) / 60f }, own[x.card.id].orEmpty(), names = w > 64.dp) else TarotBack(w, Modifier.glare { tilt.x * 0.9f - 1.2f + f.value / 60f }, tint)
                Canvas(Modifier.fillMaxSize()) { val e = abs(f.value - 90f); if (e < 24f) { val t = size.width * 0.02f * (1 + (24f - e) / 5f); drawRoundRect(Color(0xFFF3E4C2), Offset(if (f.value < 90f) size.width - t else 0f, size.width * 0.04f), Size(t, size.height - size.width * 0.08f), CornerRadius(t / 2)) } }
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp)) {
        if (all) NookButton("看看它在說什麼", onDone, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "book", big = true) else NookButton(if (got.size == 1) "翻開" else "一張一張翻開", { co.launch { got.indices.forEach { if (!open[it]) { turn(it); delay(if (live) 230 else 1) } } } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "cards")
    }
}
