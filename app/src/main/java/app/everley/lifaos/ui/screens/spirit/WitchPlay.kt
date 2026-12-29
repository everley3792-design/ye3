// File: app/src/main/java/app/everley/lifaos/ui/screens/spirit/WitchPlay.kt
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
import app.everley.lifaos.data.content.WitchBook
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import kotlin.math.*
import kotlin.random.Random

/** 引導模式：一步一頁。攪拌要真的畫圈、打結要拉緊、蠟燭可以用畫面上的火。做不到的動作隨時可以按「好了」。 */
@Composable
fun SpellStage(vm: LifaViewModel, s: WitchBook.Spell, onClose: () -> Unit) {
    val p = LifaTheme.colors; var i by rememberSaveable { mutableIntStateOf(-1) }; var note by rememberSaveable { mutableStateOf("") }; val ctx = LocalContext.current; val n = s.steps.size
    val her = Color(0xFFFFF0D0); val sky by app.everley.lifaos.net.SkyStore.now.collectAsStateWithLifecycle(); val mood = vm.rows("journals") { it.journalDao().observeAll() }.maxByOrNull { it.at }?.takeIf { TimeUtil.dateOf(it.at) == TimeUtil.today() }?.mood.orEmpty(); val cards = vm.rows("tarotCards") { it.tarotCardDao().observeAll() }.associateBy { it.id }; val card = vm.recs("tarot_read").firstOrNull { it.tag == "one" && TimeUtil.dateOf(it.at) == TimeUtil.today() }?.d("cards")?.substringBefore(':')?.let { cards[it]?.name }.orEmpty()
    fun next() { i++; SoundFx.step(i.coerceAtLeast(0)); Haptics.tick(ctx) }
    fun finish() { vm.exec { save(RecordEntity(TimeUtil.newId("sl"), "spelllog", s.name, note.trim(), refId = s.id, tag = s.aim, at = TimeUtil.nowIso(), data = mapOf("mood" to mood, "card" to card, "sky" to (sky?.let { it.kind.label }.orEmpty())))) }; vm.act(s.name, "wand") { practiceSkill("sk_witch", 10) }; SoundFx.play(Cue.GLOW); onClose() }
    StageOverlay(onClose, tint = Color(0xFF2B2545)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { (0 until n).forEach { k -> Box(Modifier.size(if (k == i) 22.dp else 9.dp, 9.dp).clip(CircleShape).background(if (k <= i) p.star else Color(0x55FFFFFF))) } }
        Spacer(Modifier.height(16.dp))
        AnimatedContent(i, transitionSpec = { (fadeIn(tween(260)) + slideInVertically { it / 8 }).togetherWith(fadeOut(tween(120))) }, label = "step") { k ->
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (k < 0) {
                    LifaIcon(s.icon, null, size = 84.dp); Text(s.name, style = MaterialTheme.typography.headlineMedium, color = her, modifier = Modifier.padding(top = 12.dp)); Text(s.mats.mapNotNull { WitchBook.byMat[it]?.name }.joinToString("、").ifBlank { s.need }, style = MaterialTheme.typography.bodyLarge, color = her, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                    Text("東西拿齊了嗎？少一樣也可以開始。", style = MaterialTheme.typography.bodyMedium, color = Color(0xBBFFF0D0), modifier = Modifier.padding(vertical = 14.dp)); NookButton("開始", { next() }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, big = true)
                } else if (k < n) {
                    val st = s.steps[k]; Text(st.text, style = MaterialTheme.typography.headlineSmall, color = her, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 6.dp)); Spacer(Modifier.height(14.dp))
                    StepPlay(st) { next() }
                    NookButton(if (k == n - 1) "做好了" else "好了，下一步", { next() }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = if (st.go.isBlank()) ButtonKind.LEAF else ButtonKind.SOFT, big = st.go.isBlank())
                } else {
                    Text(if (s.say.isBlank()) "完成了" else "說：「${s.say}」", style = MaterialTheme.typography.headlineMedium, color = her, textAlign = TextAlign.Center); Text("在心裡說也算。", style = MaterialTheme.typography.bodyMedium, color = Color(0xBBFFF0D0), modifier = Modifier.padding(vertical = 8.dp))
                    TeaField(note, { note = it }, "想在影子書留一句嗎？可以不寫", Modifier.fillMaxWidth(), lines = 2); NookButton("收進影子書", { finish() }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "book", big = true)
                }
            }
        }
    }
}

@Composable
private fun StepPlay(st: WitchBook.Step, onDone: () -> Unit) {
    when { st.go == "stir" -> StirPlay(onDone); st.go == "knot" -> KnotPlay(onDone); st.go == "fire" -> FirePlay(); st.go == "breath" -> BreathingHalo(size = 170.dp, color = Color(0xFFBFD8F7)); st.go == "write" -> WritePlay(); st.go == "hold" -> HoldOrb("按住", onDone, size = 150.dp, ms = 5000); st.go == "tap" -> TapPlay(onDone); st.wait > 0 -> WaitPlay(st.wait, onDone) }
}

/** 用手指畫圈：真的繞三圈才算，水面會跟著轉。 */
@Composable
private fun StirPlay(onDone: () -> Unit) {
    val ctx = LocalContext.current; var turn by remember { mutableFloatStateOf(0f) }; var spin by remember { mutableFloatStateOf(0f) }; var speed by remember { mutableFloatStateOf(0f) }; val done by rememberUpdatedState(onDone); var over by remember { mutableStateOf(false) }; var spot by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(abs(speed) > .01f) { var last = 0L; while (abs(speed) > .01f) withFrameNanos { t -> val dt = if (last == 0L) 0f else ((t - last) / 1e9f).coerceAtMost(0.05f); last = t; spin += speed * dt; speed *= (1 - 1.1f * dt) } }
    Canvas(Modifier.size(210.dp).semantics { contentDescription = "在杯子上畫圈" }.pointerInput(Unit) { var a = 0f; detectDragGestures(onDragStart = { o -> a = atan2(o.y - size.height / 2f, o.x - size.width / 2f); spot = o }) { c, _ -> c.consume(); spot = c.position; val b = atan2(c.position.y - size.height / 2f, c.position.x - size.width / 2f); var d = b - a; if (d > PI) d -= (2 * PI).toFloat(); if (d < -PI) d += (2 * PI).toFloat(); a = b; val was = (abs(turn) / (2 * PI)).toInt(); turn += d; speed += d * 5f; speed = speed.coerceIn(-9f, 9f); val now = (abs(turn) / (2 * PI)).toInt(); if (now != was) { Haptics.stamp(ctx); SoundFx.step(now) }; if (now >= 3 && !over) { over = true; done() } } }) {
        val c = center; val r = size.minDimension / 2; drawCircle(Color(0xFFF7E9D0), r); drawCircle(Color(0xFFE2CBA4), r, style = Stroke(6f)); drawCircle(Color(0xFFB9805A), r * 0.84f)
        for (k in 0 until 4) { val pa = Path(); for (j in 0..36) { val q = j / 36f; val a = spin * (1.4f - q * 0.7f) + k * PI.toFloat() / 2 + q * 3.4f; val x = c.x + cos(a) * r * 0.8f * q; val y = c.y + sin(a) * r * 0.8f * q; if (j == 0) pa.moveTo(x, y) else pa.lineTo(x, y) }; drawPath(pa, Color(0xFFD9A77C), alpha = 0.75f, style = Stroke(5f, cap = StrokeCap.Round)) }
        val f = (abs(turn) / (6 * PI)).toFloat().coerceIn(0f, 1f); drawArc(Color(0xFFFFD04A), -90f, 360 * f, false, Offset(c.x - r * .93f, c.y - r * .93f), Size(r * 1.86f, r * 1.86f), style = Stroke(9f, cap = StrokeCap.Round))
        if (spot != Offset.Zero) drawCircle(Color(0xFFF2E3C2), 16f, spot)
    }
    Text("用手指繞圈", style = MaterialTheme.typography.labelLarge, color = Color(0xBBFFF0D0), modifier = Modifier.padding(top = 6.dp))
}

/** 把線的兩頭往外拉，結就會收緊。 */
@Composable
private fun KnotPlay(onDone: () -> Unit) {
    val ctx = LocalContext.current; var pull by remember { mutableFloatStateOf(0f) }; val done by rememberUpdatedState(onDone); var tied by remember { mutableStateOf(false) }; val co = rememberCoroutineScope(); val back = remember { Animatable(0f) }
    Canvas(Modifier.fillMaxWidth().height(130.dp).semantics { contentDescription = "往旁邊拉，把結拉緊" }.pointerInput(Unit) { detectHorizontalDragGestures(onDragEnd = { if (!tied) co.launch { back.snapTo(pull); back.animateTo(0f, spring(0.5f, 300f)) { pull = value } } }) { c, d -> c.consume(); if (!tied) { pull = (pull + abs(d) / size.width * 1.5f).coerceAtMost(1f); if (pull >= 1f) { tied = true; Haptics.stamp(ctx); SoundFx.play(Cue.STAMP); co.launch { delay(420); done() } } else Haptics.tick(ctx) } } }) {
        val y = size.height / 2; val w = size.width; val r = (1 - pull) * size.height * 0.34f + 13f; val col = Color(0xFFF49AB5); val st = Stroke(9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val pa = Path().apply { moveTo(w * (0.16f - 0.12f * pull), y + 6f); cubicTo(w * .4f, y + 10f, w * .5f + r * 1.5f, y + r * 1.6f, w * .5f + r, y - r * .2f); cubicTo(w * .5f + r * .4f, y - r * 1.7f, w * .5f - r * 1.6f, y - r * 1.2f, w * .5f - r, y + r * .3f); cubicTo(w * .5f - r * .4f, y + r * 1.4f, w * .6f, y - 10f, w * (0.84f + 0.12f * pull), y - 6f) }
        drawPath(pa, Color(0x44000000), style = Stroke(9f, cap = StrokeCap.Round), alpha = 0.6f); drawPath(pa, col, style = st); drawPath(pa, Color.White, alpha = 0.35f, style = Stroke(2.5f))
    }
    Text(if (tied) "綁好了" else "往旁邊拉緊", style = MaterialTheme.typography.labelLarge, color = Color(0xBBFFF0D0))
}

/** 畫面上的火：可以看著它，也可以對著麥克風旁邊揮一下手指吹熄。 */
@Composable
private fun FirePlay() {
    val f = rememberLoop(0.88f, 1.1f, 540); val g = rememberLoop(-1f, 1f, 1300); var on by remember { mutableStateOf(true) }; val a by animateFloatAsState(if (on) 1f else 0f, tween(500), label = "fire")
    Canvas(Modifier.size(170.dp, 200.dp).clickable(onClickLabel = if (on) "吹熄" else "點亮") { on = !on; SoundFx.play(if (on) Cue.LAMP_ON else Cue.LAMP_OFF) }) {
        val c = Offset(size.width / 2, size.height * .52f); drawCircle(Brush.radialGradient(listOf(Color(0x77FFCF7A), Color.Transparent), c, size.width * .7f * f.value), size.width * .7f * f.value, c, alpha = a)
        drawRoundRect(Color(0xFFFFF3DC), Offset(c.x - 26f, c.y + 16f), Size(52f, size.height * .42f), CornerRadius(12f)); drawLine(Color(0xFF5A4A3A), Offset(c.x, c.y + 18f), Offset(c.x, c.y), 5f)
        fun drop(w: Float, h: Float, col: Color) { val s = g.value * w * .16f; drawPath(Path().apply { moveTo(c.x + s, c.y - h); cubicTo(c.x + w, c.y - h * .3f, c.x + w * .8f, c.y + 6f, c.x, c.y + 6f); cubicTo(c.x - w * .8f, c.y + 6f, c.x - w, c.y - h * .3f, c.x + s, c.y - h) }, col, alpha = a) }
        drop(40f, 128f * f.value, Color(0xFFF99A4B)); drop(26f, 88f * f.value, Color(0xFFFFCB5C)); drop(13f, 46f * f.value, Color(0xFFFFF2C4))
    }
    Text(if (on) "點一下吹熄" else "點一下再點亮", style = MaterialTheme.typography.labelLarge, color = Color(0xBBFFF0D0))
}

@Composable
private fun WritePlay() { val st = remember { SketchState() }; Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFFFFFBEC))) { SketchCanvas(st, Modifier.fillMaxSize()); if (st.count == 0) Text("可以寫在紙上，也可以寫在這裡（不會留下來）", style = MaterialTheme.typography.bodySmall, color = Color(0xFF86725E), modifier = Modifier.align(Alignment.Center)) } }

@Composable
private fun TapPlay(onDone: () -> Unit) {
    var n by remember { mutableIntStateOf(0) }; val pop = remember { Animatable(1f) }; val co = rememberCoroutineScope(); val ctx = LocalContext.current
    Box(Modifier.size(150.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value }.clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFFFFE9A8), Color(0xFFF2B56B)))).clickable(onClickLabel = "敲一下") { n++; SoundFx.step(n * 2); Haptics.stamp(ctx); co.launch { pop.snapTo(0.86f); pop.animateTo(1f, spring(0.35f, 500f)) }; if (n == 3) co.launch { delay(350); onDone() } }, contentAlignment = Alignment.Center) { Text(if (n == 0) "敲三下" else "$n", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF6B4A22)) }
}

@Composable
private fun WaitPlay(sec: Int, onDone: () -> Unit) {
    var left by rememberSaveable { mutableIntStateOf(sec) }; var go by rememberSaveable { mutableStateOf(false) }; LaunchedEffect(go) { while (go && left > 0) { delay(1000); left-- }; if (go) { SoundFx.play(Cue.GLOW); onDone() } }
    RingProgress(1 - left / sec.toFloat(), Modifier.size(150.dp).clickable { go = true }, color = Color(0xFFFFD04A)) { Text(if (go) (if (sec >= 60) TimeUtil.mmss(left * 1000L) else "$left") else "開始等", style = MaterialTheme.typography.headlineSmall, color = Color(0xFFFFF0D0)) }
}

// ───────────────────────────── 印記 ─────────────────────────────

/** 由一句話長出來的圖案：拿掉重複的字，每個字在圓盤上有固定的位置，連成一筆。同一句話永遠是同一個印記。 */
@Composable
fun SigilArt(text: String, style: String, modifier: Modifier = Modifier, color: Color = LifaTheme.colors.ink) {
    val chars = remember(text) { text.filter { it.isLetterOrDigit() }.toList().distinct().take(12) }; val glyph = remember(text) { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textSize = 100f; textAlign = android.graphics.Paint.Align.CENTER; typeface = android.graphics.Typeface.create("sans-serif-thin", android.graphics.Typeface.NORMAL) } }
    Canvas(modifier.semantics { contentDescription = "印記" }) {
        if (chars.isEmpty()) return@Canvas; val r = size.minDimension / 2; val c = center; val w = r * 0.055f; val st = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
        if (style == "word") {
            // 把每個字的筆畫疊在一起，各轉一個角度，再框起來
            drawCircle(color, r * 0.93f, style = Stroke(w * .8f)); chars.take(4).forEachIndexed { i, ch -> val pa = android.graphics.Path(); glyph.getTextPath(ch.toString(), 0, 1, 0f, 36f, pa); val m = android.graphics.Matrix().apply { postScale(r * .0118f, r * .0118f); postRotate(i * 360f / chars.take(4).size); postTranslate(c.x, c.y) }; pa.transform(m); drawContext.canvas.nativeCanvas.drawPath(pa, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { this.style = android.graphics.Paint.Style.STROKE; strokeWidth = w * .55f; strokeJoin = android.graphics.Paint.Join.ROUND; this.color = android.graphics.Color.argb((color.alpha * 230).toInt(), (color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt()) }) }
            return@Canvas
        }
        val pts = chars.map { ch -> val h = (ch.code * 2654435761L ushr 7).toInt() and 0xFFFF; val ring = listOf(.36f, .58f, .8f)[h % 3]; val a = (h / 3 % 24) * PI.toFloat() / 12; Offset(c.x + cos(a) * r * ring, c.y + sin(a) * r * ring) }
        if (style != "bare") drawCircle(color, r * 0.93f, style = Stroke(w * .8f))
        val pa = Path().apply { moveTo(pts[0].x, pts[0].y); for (i in 1 until pts.size) { val m = (pts[i - 1] + pts[i]) / 2f; val q = Offset(m.x + (c.x - m.x) * .5f, m.y + (c.y - m.y) * .5f); if (i % 3 == 2) quadraticTo(q.x, q.y, pts[i].x, pts[i].y) else lineTo(pts[i].x, pts[i].y) } }
        drawPath(pa, color, style = st); drawCircle(color, w * 1.5f, pts.first(), style = Stroke(w * .8f)); val e = pts.last(); val d = if (pts.size > 1) (e - pts[pts.size - 2]).let { val l = it.getDistance().coerceAtLeast(1f); it / l } else Offset(1f, 0f); drawLine(color, e + Offset(-d.y, d.x) * w * 2.4f, e + Offset(d.y, -d.x) * w * 2.4f, w, StrokeCap.Round)
        val h = text.hashCode(); if (h and 1 == 0) drawCircle(color, w * .9f, c); if (h and 2 == 0) for (k in 0 until 3) { val a = (h % 360) / 57f + k * 2.094f; drawCircle(color, w * .7f, Offset(c.x + cos(a) * r * .93f, c.y + sin(a) * r * .93f)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SigilTab(vm: LifaViewModel) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); val snap = rememberSnapper(); val old = vm.recs("sigil").sortedByDescending { it.at }; var t by rememberDraft("sigil"); var style by rememberSaveable { mutableStateOf("wheel") }; var col by rememberSaveable { mutableStateOf("#5B4B8A") }; var draw by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LifaCard(accent = p.indigo) {
            Text("寫一句你要的，當作已經是了", style = MaterialTheme.typography.titleMedium, color = p.ink); TeaField(t, { t = it.take(40) }, "例如：我睡得很好", Modifier.fillMaxWidth().padding(top = 8.dp))
            Box(Modifier.padding(top = 14.dp).align(Alignment.CenterHorizontally).clip(RoundedCornerShape(30.dp)).snap(snap).size(230.dp).background(Color(0xFFFFFBEC)).padding(24.dp)) { val f by animateFloatAsState(if (t.isBlank()) 0.2f else 1f, label = "f"); SigilArt(t.ifBlank { "印記" }, style, Modifier.fillMaxSize().graphicsLayer { alpha = f }, hexColor(col)) }
            Row(Modifier.padding(top = 12.dp).align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("wheel" to "一筆連成", "bare" to "不要外框", "word" to "疊字").forEach { (k, n) -> Chip(n, style == k, { style = k }) } }
            Row(Modifier.padding(top = 10.dp).align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(9.dp)) { listOf("#5B4B8A", "#4A3A2C", "#C2557A", "#2F7F73", "#C98A2B", "#2B4F8C").forEach { h -> Box(Modifier.size(34.dp).clip(CircleShape).background(hexColor(h)).border(if (col == h) 3.dp else 0.dp, p.star, CircleShape).clickable(onClickLabel = "換顏色") { col = h }) } }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("收起來", { vm.save(RecordEntity(TimeUtil.newId("sg"), "sigil", t.trim(), at = TimeUtil.nowIso(), data = mapOf("style" to style, "color" to col))); vm.act("印記", "stamp") { practiceSkill("sk_witch", 8) }; t = ""; SoundFx.play(Cue.STAMP) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check", enabled = t.isNotBlank())
                NookButton("自己再畫", { co.launch { snap.bitmap()?.let { b -> draw = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { PicStore.saveBitmap(b) } } } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "brush", enabled = t.isNotBlank()); NookButton("傳出去", { co.launch { snap.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, "印記"), "image/png", "印記") } } }, kind = ButtonKind.SOFT, icon = "send", enabled = t.isNotBlank())
            }
        }
        if (old.isNotEmpty()) { SectionHeader("收著的 ${old.size}"); FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { old.forEach { r -> Column(Modifier.width(104.dp).quickHold(r.title, listOf(QuickItem("貼進筆記本用的圖", "image", p.star) { vm.save(RecordEntity(TimeUtil.newId("aw"), Rec.ARTWORK, "印記：${r.title}", images = r.images, tag = "完成", at = TimeUtil.nowIso())) }.takeIf { r.images.isNotEmpty() }, QuickItem("完成使命，放走它", "wind", p.ice) { vm.delete(r); LifaMessenger.banner("謝謝你，去吧", "印記", "wind") }).filterNotNull()).clip(RoundedCornerShape(24.dp)).background(p.surface).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) { if (r.images.isNotEmpty()) Pic(r.images.first(), Modifier.size(80.dp).clip(RoundedCornerShape(16.dp)), edge = 220) else SigilArt(r.title, r.d("style"), Modifier.size(80.dp), p.inkOf(hexColor(r.d("color").ifBlank { "#5B4B8A" }))); Text(r.title, style = MaterialTheme.typography.labelMedium, color = p.ink2, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp)) } } } }
        Hint("最新的一個會出現在祭壇右上角。做完它的工作之後，長按可以放走。")
    }
    if (draw.isNotBlank()) DoodleDialog(draw, { ref -> vm.save(RecordEntity(TimeUtil.newId("sg"), "sigil", t.trim(), images = listOf(ref), at = TimeUtil.nowIso(), data = mapOf("style" to style, "color" to col))); t = ""; draw = "" }, { draw = "" })
}

// ───────────────────────────── 問問看：盧恩、靈擺、茶葉 ─────────────────────────────

internal fun DrawScope.rune(r: WitchBook.Rune, flip: Boolean, c: Color, w: Float) { val k = size.width / 10; rotate(if (flip) 180f else 0f) { r.draw.split(' ').forEach { s -> val a = s.split(',').map { it.toFloat() * k }; drawLine(c, Offset(a[0], a[1] * size.height / size.width), Offset(a[2], a[3] * size.height / size.width), w, StrokeCap.Round) } } }

/** 靈擺：拿著手機，它就跟著你的手擺。是真的單擺，不會偷偷決定答案。 */
@Composable
internal fun SwingPlay(vm: LifaViewModel) {
    val p = LifaTheme.colors
    val live = LifaTheme.motion.enabled
    var sensor by rememberSaveable { mutableStateOf(false) }
    val tilt = rememberTilt(on = sensor && live)
    val motion = remember { app.everley.lifaos.physics.PendulumMotion() }
    var pose by remember { mutableStateOf(motion.pose()) }
    var moving by remember { mutableStateOf(false) }
    var keep by rememberSaveable { mutableStateOf("") }
    var ax by remember { mutableFloatStateOf(0f) }
    var ay by remember { mutableFloatStateOf(0f) }
    val trail = remember { ArrayDeque<Offset>() }
    var tick by remember { mutableIntStateOf(0) }
    fun reset() { motion.reset(); pose=motion.pose(); moving=false; ax=0f; ay=0f; trail.clear(); tick++; keep="" }
    fun nudge(dx:Double,dy:Double) {
        motion.impulse(dx,dy)
        if(live) moving=true
        else { repeat(48){motion.update(1.0/240)};pose=motion.pose();ax=max(ax,abs(pose.x.toFloat()));ay=max(ay,abs(pose.y.toFloat()));tick++ }
    }
    LaunchedEffect(moving, sensor, live) {
        if(!live || !moving && !sensor)return@LaunchedEffect
        var last=0L;var bx=tilt.x;var by=tilt.y;var quiet=0f
        while(moving || sensor)withFrameNanos{t->
            val dt=if(last==0L)0.0 else ((t-last)/1e9).coerceIn(0.0,0.05);last=t
            bx+=(tilt.x-bx)*dt.toFloat()*.6f;by+=(tilt.y-by)*dt.toFloat()*.6f
            motion.update(dt,if(sensor)(tilt.x-bx)*4.2 else 0.0,if(sensor)(tilt.y-by)*4.2 else 0.0)
            pose=motion.pose()
            val x=pose.x.toFloat();val y=pose.y.toFloat()
            ax=max(ax,abs(x));ay=max(ay,abs(y))
            if(pose.speed<.015&&abs(x)+abs(y)<.015)quiet+=dt.toFloat() else quiet=0f
            if(quiet>.6f&&!sensor){moving=false}
            if(trail.isEmpty()||(trail.last()-Offset(x,y)).getDistance()>.005f){trail.addLast(Offset(x,y));if(trail.size>48)trail.removeFirst()}
            tick++
        }
    }
    val said=when { max(ax,ay)<.04f->"讓它輕輕擺動，再觀察方向"; ay>ax*1.6f->"前後擺動"; ax>ay*1.6f->"左右擺動"; else->"斜向或繞圈" }
    LifaCard(accent=p.sakura){
        ToggleRow("動作感應",sensor,{reset();sensor=it},subtitle="開啟後可傾斜手機；也可以用手指或按鈕。",icon="sliders")
        Canvas(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(28.dp)).semantics { contentDescription="靈擺，拖曳或使用下方按鈕" }.pointerInput(Unit){detectDragGestures{c,d->c.consume();nudge(d.x/size.width*7.0,d.y/size.height*7.0)}}){
            tick
            val c=Offset(size.width/2,size.height*.55f);val r=min(size.width,size.height)*.40f
            drawRect(Brush.verticalGradient(listOf(Color(0xFFF9F4E7),Color(0xFFECE2D3))))
            drawCircle(Color(0xFFCEB98D),r,c,style=Stroke(2f))
            drawCircle(Color(0x556C8273),r*.70f,c,style=Stroke(1.5f))
            drawLine(Color(0x556C8273),c-Offset(0f,r),c+Offset(0f,r),2f)
            drawLine(Color(0x556C8273),c-Offset(r,0f),c+Offset(r,0f),2f)
            repeat(12){i->val a=i*PI.toFloat()/6;val u=Offset(cos(a),sin(a));drawLine(Color(0x997F745B),c+u*r*.89f,c+u*r,3f)}
            var prev:Offset?=null
            trail.forEachIndexed{i,o->val pt=c+Offset(o.x,o.y*.72f)*r;prev?.let{drawLine(Color(0xFF9C83B4),it,pt,3f,StrokeCap.Round,alpha=i/64f)};prev=pt}
            val px=pose.x.toFloat();val py=pose.y.toFloat();val depth=pose.z.toFloat()
            val bob=c+Offset(px*r,py*r*.65f+(depth-1f)*r*.44f)
            val top=Offset(c.x,size.height*.05f)
            val w=r*.15f
            drawOval(Color(0x553B342B),Offset(bob.x-w,bob.y+w),Size(2*w,w*.62f),alpha=(.35f+.2f*depth).coerceIn(.1f,.6f))
            val chainMid=top+(bob-top)*.52f
            drawLine(Color(0xFF967B4F),top,chainMid,3.5f,StrokeCap.Round)
            drawLine(Color(0xFFD6C297),chainMid,bob,3.5f,StrokeCap.Round)
            drawCircle(Color(0xFFC0A06F),w*.22f,top)
            val gem=Path().apply{moveTo(bob.x,bob.y-w);lineTo(bob.x+w*.72f,bob.y-w*.23f);lineTo(bob.x,bob.y+w*1.12f);lineTo(bob.x-w*.72f,bob.y-w*.23f);close()}
            drawPath(gem,Brush.linearGradient(listOf(Color(0xFFE1D5F0),Color(0xFF9B82C5),Color(0xFF69538C)),start=bob-Offset(w,w),end=bob+Offset(w,w)))
            drawLine(Color(0x99FFFFFF),bob-Offset(0f,w*.78f),bob+Offset(0f,w*.84f),2f)
        }
        Row(Modifier.fillMaxWidth().padding(top=6.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            NookButton("左右",{nudge(2.0,0.0)},Modifier.weight(1f),kind=ButtonKind.SOFT)
            NookButton("前後",{nudge(0.0,2.0)},Modifier.weight(1f),kind=ButtonKind.SOFT)
            NookButton("復位",{reset()},Modifier.weight(1f),kind=ButtonKind.GHOST,icon="refresh")
        }
        Text(said,style=MaterialTheme.typography.titleMedium,color=p.ink,textAlign=TextAlign.Center,modifier=Modifier.fillMaxWidth().padding(top=12.dp))
        Hint("擺動由你操作的物理模擬產生。可以用它來整理想法，不用把方向當成預言。",Modifier.padding(top=8.dp))
        NookButton("記下這次觀察",{keep=said;SoundFx.play(Cue.SAVE)},Modifier.fillMaxWidth().padding(top=8.dp),kind=ButtonKind.LEAF,icon="check",enabled=max(ax,ay)>=.04f)
    }
    if(keep.isNotBlank())KeepCard(vm,"swing","靈擺：$keep",keep,"寫下現在真正想了解的問題"){keep=""}
}

private class Leaf1(var x: Float, var y: Float, var vx: Float, var vy: Float, val r: Float, var a: Float)
/** 茶葉：手指在杯裡繞，葉子跟著水轉；停下來之後，看它們像什麼。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LeafPlay(vm: LifaViewModel) {
    val p = LifaTheme.colors; val leaves = remember { val r = Random(System.nanoTime()); List(78) { val a = r.nextFloat() * 6.28f; val d = sqrt(r.nextFloat()) * .7f; Leaf1(cos(a) * d, sin(a) * d, 0f, 0f, .012f + r.nextFloat() * .02f, r.nextFloat() * 6.28f) } }; var tick by remember { mutableIntStateOf(0) }; var swirl by remember { mutableFloatStateOf(0f) }; var picks by remember { mutableStateOf<List<Int>>(emptyList()) }; var spun by remember { mutableStateOf(false) }; var her by remember { mutableIntStateOf(-1) }; var turns by remember { mutableFloatStateOf(0f) }; var over by remember { mutableStateOf(false) }; val flip = remember { Animatable(0f) }; val co = rememberCoroutineScope(); val ring = remember { mutableStateListOf<Offset>() }; var keep by remember { mutableStateOf(false) }; var busy by remember { mutableStateOf(false) }; val live=LifaTheme.motion.enabled
    fun pour() { if(busy||over)return;busy=true;co.launch { try { SoundFx.play(Cue.WATER); if(live)flip.animateTo(1f,tween(520)) else flip.snapTo(1f); over = true; swirl = 0f; val r = Random(System.nanoTime()); // 茶倒掉了：一部分跟著流走，剩下的黏成幾團
            val knots = List(3 + r.nextInt(3)) { val a = r.nextFloat() * 6.28f; val d = sqrt(r.nextFloat()) * .62f; floatArrayOf(cos(a) * d, sin(a) * d, r.nextFloat() * 6.28f, .07f + r.nextFloat() * .13f, .03f + r.nextFloat() * .06f) }
            fun g() = (r.nextFloat() + r.nextFloat() + r.nextFloat() - 1.5f) * 1.5f
            leaves.forEach { l -> val e = r.nextFloat(); if (e < .24f) { l.x = 9f; l.y = 9f } else if (e < .34f) { val a = r.nextFloat() * 6.28f; l.x = cos(a) * .84f; l.y = sin(a) * .84f; l.a = a + 1.57f } else { val k = knots[r.nextInt(knots.size)]; val u = g() * k[3]; val v = g() * k[4]; l.x = k[0] + cos(k[2]) * u - sin(k[2]) * v; l.y = k[1] + sin(k[2]) * u + cos(k[2]) * v; l.a = k[2] + g() * .6f }; val q = sqrt(l.x * l.x + l.y * l.y); if (q in .86f..5f) { l.x *= .86f / q; l.y *= .86f / q } }; if(live){delay(420);flip.animateTo(2f,spring(.62f,160f))}else flip.snapTo(2f); SoundFx.play(Cue.DROP) } finally { busy=false } } }
    fun wash() { if(busy)return;over = false; turns = 0f; spun = false; picks = emptyList(); her = -1; ring.clear(); keep = false; co.launch { flip.snapTo(0f) }; val r = Random(System.nanoTime()); leaves.forEach { l -> val a = r.nextFloat() * 6.28f; val d = sqrt(r.nextFloat()) * .7f; l.x = cos(a) * d; l.y = sin(a) * d; l.vx = 0f; l.vy = 0f } }
    LaunchedEffect(abs(swirl) > .02f, over) { if (over) return@LaunchedEffect; var last = 0L; while (abs(swirl) > .02f && !over) withFrameNanos { t -> val dt = if (last == 0L) 0f else ((t - last) / 1e9f).coerceAtMost(.03f); last = t; swirl *= (1 - .55f * dt); val moving = abs(swirl) > .02f
        if (moving) { leaves.forEach { l -> val d = sqrt(l.x * l.x + l.y * l.y).coerceAtLeast(.02f); val w = swirl * (1.1f - d * .5f); val tx = -l.y * w; val ty = l.x * w; l.vx += (tx - l.vx) * 2.4f * dt; l.vy += (ty - l.vy) * 2.4f * dt; if (abs(swirl) < 2.2f) { l.vx -= l.x * .16f * dt; l.vy -= l.y * .16f * dt }; l.x += l.vx * dt; l.y += l.vy * dt; l.a += w * dt; val e = sqrt(l.x * l.x + l.y * l.y); if (e > .8f) { l.x *= .8f / e; l.y *= .8f / e } }
            for (i in leaves.indices) for (j in i + 1 until leaves.size) { val a = leaves[i]; val b = leaves[j]; val dx = b.x - a.x; val dy = b.y - a.y; val s = (a.r + b.r) * .9f; val d2 = dx * dx + dy * dy; if (d2 < s * s && d2 > 1e-7f) { val d = sqrt(d2); val o = (s - d) / d * .25f; a.x -= dx * o; a.y -= dy * o; b.x += dx * o; b.y += dy * o } } }; tick++ } }
    LifaCard(accent = p.leaf) {
        Canvas(Modifier.fillMaxWidth().height(290.dp).semantics { contentDescription = "茶杯，手指繞圈攪動" }.graphicsLayer { rotationX = if (flip.value <= 1f) flip.value * 90f else (2f - flip.value) * -90f; cameraDistance = 14f * density }.pointerInput(over,busy) { if(busy)return@pointerInput;var a = 0f; detectDragGestures(onDragStart = { o -> a = atan2(o.y - size.height / 2f, o.x - size.width / 2f); if (over) { ring.clear(); ring += o } }) { c, _ -> c.consume(); if (over) { if(ring.size<256)ring += c.position; return@detectDragGestures }; val b = atan2(c.position.y - size.height / 2f, c.position.x - size.width / 2f); var d = b - a; if (d > PI) d -= (2 * PI).toFloat(); if (d < -PI) d += (2 * PI).toFloat(); a = b; swirl = (swirl + d * 1.5f).coerceIn(-7f, 7f); turns += abs(d) / 6.283f; spun = true } }) {
            tick; val c = center; val r = min(size.width, size.height) * .47f; drawCircle(Color(0xFFFFFDF4), r, c); drawCircle(Color(0xFFE7D5B5), r, c, style = Stroke(5f)); if (!over) drawCircle(Brush.radialGradient(listOf(Color(0xFFD9A864), Color(0xFFB57C3E)), c, r), r * .86f, c) else { drawCircle(Brush.radialGradient(listOf(Color(0xFFF6E8CC), Color(0xFFFFFAEE), Color(0xFFEBDCC0)), c, r), r * .94f, c); drawCircle(Color(0x33B57C3E), r * .72f, c, style = Stroke(6f)); drawCircle(Color(0x22B57C3E), r * .5f, c + Offset(r * .06f, 0f), style = Stroke(10f)) }; leaves.forEach { l -> if (l.x > 5f) return@forEach; val o = Offset(c.x + l.x * r, c.y + l.y * r); rotate(l.a * 57f, o) { drawOval(Color(0xFF4F3A22), Offset(o.x - l.r * r * 1.7f, o.y - l.r * r * .7f), Size(l.r * r * 3.4f, l.r * r * 1.4f)) } }; if (ring.size > 2) drawPath(Path().apply { moveTo(ring[0].x, ring[0].y); ring.forEach { lineTo(it.x, it.y) }; close() }, Color(0xFFE48A5F), style = Stroke(6f, cap = StrokeCap.Round))
        }
        Text(if (!over) (if (turns < 3f) "在杯子裡繞三圈${if (turns >= 1f) "（${turns.toInt()}）" else ""}" else "好了，把杯子倒扣過來") else "用手指圈出看到的，再選它像什麼", style = MaterialTheme.typography.titleMedium, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)); tick
        if(!over){ Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){NookButton("攪拌一圈",{if(!busy){turns+=1;spun=true;if(live)swirl=(swirl+4f).coerceAtMost(7f)}},Modifier.weight(1f),kind=ButtonKind.SOFT,icon="swirl",enabled=!busy);NookButton(if(busy)"準備中…" else "倒扣",{pour()},Modifier.weight(1f),kind=ButtonKind.INDIGO,icon="teacup",enabled=turns>=3f&&!busy)}}
        if (over&&!busy) {
            Hint("圈出你看到的形狀，或直接選一個聯想到的象徵。結果只是反思和想像的素材。",Modifier.padding(bottom=8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { WitchBook.LEAVES.forEachIndexed { i, (n, _) -> Chip(n, i in picks, { picks = if (i in picks) picks - i else (picks + i).takeLast(3) }) } }
            picks.forEach { i -> Text("${WitchBook.LEAVES[i].first}：${WitchBook.LEAVES[i].second}", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp)) }
            if (picks.isNotEmpty()) { if (her < 0) NookButton("看看角色聯想到的形狀", { her = WitchBook.LEAVES.indices.filter { it !in picks }.random(); SoundFx.play(Cue.POP) }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "teacup", small = true) else Text("角色聯想：「我覺得是${WitchBook.LEAVES[her].first}。${WitchBook.LEAVES[her].second}」", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.mix(p.leaf, .24f)).padding(12.dp)); NookButton("就看到這裡", { keep = true; SoundFx.play(Cue.SAVE) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "check") }
            NookButton("洗杯子，再來一杯", { wash() }, Modifier.fillMaxWidth().padding(top = 4.dp), kind = ButtonKind.GHOST, icon = "refresh", small = true)
        }
    }
    if (keep && picks.isNotEmpty()) KeepCard(vm, "leaf", "茶葉：" + picks.joinToString("、") { WitchBook.LEAVES[it].first }, picks.joinToString("\n") { WitchBook.LEAVES[it].second }, "泡一杯茶，坐五分鐘") { wash() }
}
