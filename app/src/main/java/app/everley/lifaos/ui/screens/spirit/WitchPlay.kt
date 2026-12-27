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
                    Text("東西拿齊了嗎？少一樣也可以開始。", style = MaterialTheme.typography.bodyMedium, color = Color(0xBBFFF0D0), modifier = Modifier.padding(vertical = 14.dp)); NookButton("開始", { next() }, Modifier.fillMaxWidth(), kind = ButtonKind.STAR, big = true)
                } else if (k < n) {
                    val st = s.steps[k]; Text(st.text, style = MaterialTheme.typography.headlineSmall, color = her, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 6.dp)); Spacer(Modifier.height(14.dp))
                    StepPlay(st) { next() }
                    NookButton(if (k == n - 1) "做好了" else "好了，下一步", { next() }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = if (st.go.isBlank()) ButtonKind.STAR else ButtonKind.SOFT, big = st.go.isBlank())
                } else {
                    Text(if (s.say.isBlank()) "完成了" else "說：「${s.say}」", style = MaterialTheme.typography.headlineMedium, color = her, textAlign = TextAlign.Center); Text("在心裡說也算。", style = MaterialTheme.typography.bodyMedium, color = Color(0xBBFFF0D0), modifier = Modifier.padding(vertical = 8.dp))
                    TeaField(note, { note = it }, "想在影子書留一句嗎？可以不寫", Modifier.fillMaxWidth(), lines = 2); NookButton("收進影子書", { finish() }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.STAR, icon = "book", big = true)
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
    LaunchedEffect(Unit) { var last = 0L; while (true) withFrameNanos { t -> val dt = if (last == 0L) 0f else ((t - last) / 1e9f).coerceAtMost(0.05f); last = t; spin += speed * dt; speed *= (1 - 1.1f * dt) } }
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
                NookButton("收起來", { vm.save(RecordEntity(TimeUtil.newId("sg"), "sigil", t.trim(), at = TimeUtil.nowIso(), data = mapOf("style" to style, "color" to col))); vm.act("印記", "stamp") { practiceSkill("sk_witch", 8) }; t = ""; SoundFx.play(Cue.STAMP) }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "check", enabled = t.isNotBlank())
                NookButton("自己再畫", { co.launch { snap.bitmap()?.let { b -> draw = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { PicStore.saveBitmap(b) } } } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "brush", enabled = t.isNotBlank()); NookButton("傳出去", { co.launch { snap.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, "印記"), "image/png", "印記") } } }, kind = ButtonKind.SOFT, icon = "send", enabled = t.isNotBlank())
            }
        }
        if (old.isNotEmpty()) { SectionHeader("收著的 ${old.size}"); FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { old.forEach { r -> Column(Modifier.width(104.dp).quickHold(r.title, listOf(QuickItem("貼進筆記本用的圖", "image", p.star) { vm.save(RecordEntity(TimeUtil.newId("aw"), Rec.ARTWORK, "印記：${r.title}", images = r.images, tag = "完成", at = TimeUtil.nowIso())) }.takeIf { r.images.isNotEmpty() }, QuickItem("完成使命，放走它", "wind", p.ice) { vm.delete(r); LifaMessenger.banner("謝謝你，去吧", "印記", "wind") }).filterNotNull()).clip(RoundedCornerShape(24.dp)).background(p.surface).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) { if (r.images.isNotEmpty()) Pic(r.images.first(), Modifier.size(80.dp).clip(RoundedCornerShape(16.dp)), edge = 220) else SigilArt(r.title, r.d("style"), Modifier.size(80.dp), p.inkOf(hexColor(r.d("color").ifBlank { "#5B4B8A" }))); Text(r.title, style = MaterialTheme.typography.labelMedium, color = p.ink2, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp)) } } } }
        Hint("最新的一個會出現在祭壇右上角。做完它的工作之後，長按可以放走。")
    }
    if (draw.isNotBlank()) DoodleDialog(draw, { ref -> vm.save(RecordEntity(TimeUtil.newId("sg"), "sigil", t.trim(), images = listOf(ref), at = TimeUtil.nowIso(), data = mapOf("style" to style, "color" to col))); t = ""; draw = "" }, { draw = "" })
}

// ───────────────────────────── 問問看：盧恩、靈擺、茶葉 ─────────────────────────────

@Composable
fun AskTab(vm: LifaViewModel) {
    var k by rememberSaveable { mutableStateOf("rune") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { SegTabs(listOf(ChipOption("rune", "盧恩石", "gem"), ChipOption("swing", "靈擺", "swirl"), ChipOption("leaf", "茶葉", "teacup")), k, { k = it }); when (k) { "swing" -> SwingPlay(vm); "leaf" -> LeafPlay(vm); else -> RunePlay(vm) } }
}

private fun DrawScope.rune(r: WitchBook.Rune, flip: Boolean, c: Color, w: Float) { val k = size.width / 10; rotate(if (flip) 180f else 0f) { r.draw.split(' ').forEach { s -> val a = s.split(',').map { it.toFloat() * k }; drawLine(c, Offset(a[0], a[1] * size.height / size.width), Offset(a[2], a[3] * size.height / size.width), w, StrokeCap.Round) } } }

@Composable
private fun RunePlay(vm: LifaViewModel) {
    val p = LifaTheme.colors; var got by remember { mutableStateOf<List<Pair<WitchBook.Rune, Boolean>>>(emptyList()) }; var q by rememberSaveable { mutableStateOf("") }; val names = listOf("現在", "擋著的", "可以試的"); var shake by remember { mutableIntStateOf(0) }; val sway = remember { Animatable(0f) }; val co = rememberCoroutineScope()
    fun pull(n: Int) { shake++; SoundFx.play(Cue.SHUFFLE); co.launch { repeat(5) { sway.animateTo(if (it % 2 == 0) 9f else -9f, tween(70)) }; sway.animateTo(0f, tween(90)); val r = Random(System.nanoTime()); got = WitchBook.RUNES.shuffled(r).take(n).map { it to (it.down.isNotBlank() && r.nextInt(3) == 0) }; SoundFx.play(Cue.DROP) } }
    LifaCard(accent = p.ice) {
        TeaField(q, { q = it }, "想問什麼（可以空白）", Modifier.fillMaxWidth())
        Canvas(Modifier.padding(top = 14.dp).align(Alignment.CenterHorizontally).size(120.dp, 110.dp).graphicsLayer { rotationZ = sway.value; transformOrigin = TransformOrigin(.5f, .1f) }.clickable(onClickLabel = "搖一搖袋子") { pull(1) }) { val w = size.width; val h = size.height; drawPath(Path().apply { moveTo(w * .32f, h * .18f); cubicTo(-w * .1f, h * .6f, w * .05f, h, w * .5f, h); cubicTo(w * .95f, h, w * 1.1f, h * .6f, w * .68f, h * .18f); close() }, Color(0xFF8E7BEF)); drawRoundRect(Color(0xFF6B58C9), Offset(w * .27f, h * .14f), Size(w * .46f, h * .08f), CornerRadius(20f)); drawPath(Path().apply { moveTo(w * .34f, h * .14f); lineTo(w * .27f, 0f); lineTo(w * .73f, 0f); lineTo(w * .66f, h * .14f); close() }, Color(0xFFA596F5)) }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("拿一顆", { pull(1) }, Modifier.weight(1f), kind = ButtonKind.SOFT); NookButton("拿三顆", { pull(3) }, Modifier.weight(1f), kind = ButtonKind.INDIGO) }
    }
    got.forEachIndexed { i, (r, down) -> key(shake, i) { val inn = remember { Animatable(0f) }; LaunchedEffect(Unit) { delay(i * 170L); inn.animateTo(1f, spring(0.55f, 260f)) }
        LifaCard(Modifier.graphicsLayer { translationY = (1 - inn.value) * -80f; alpha = inn.value.coerceIn(0f, 1f) }) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(70.dp, 84.dp).clip(RoundedCornerShape(34.dp, 28.dp, 36.dp, 30.dp)).background(Brush.linearGradient(listOf(Color(0xFFD9D3C7), Color(0xFFB7AE9D)))), contentAlignment = Alignment.Center) { Canvas(Modifier.size(30.dp, 42.dp)) { rune(r, down, Color(0xFF5B4B8A), 7f) } }; Column(Modifier.weight(1f).padding(start = 14.dp)) { if (got.size > 1) Text(names[i], style = MaterialTheme.typography.labelLarge, color = p.ink2); Text("${r.word}　${r.name}" + if (down) "（倒著）" else "", style = MaterialTheme.typography.titleMedium, color = p.ink); Text(if (down) r.down else r.up, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 3.dp)) } } }
    } }
    if (got.isNotEmpty()) NookButton("寫進影子書", { vm.save(RecordEntity(TimeUtil.newId("sl"), "spelllog", "盧恩：" + got.joinToString("、") { it.first.word }, listOf(q.trim(), got.joinToString("\n") { (r, d) -> if (d) r.down else r.up }).filter { it.isNotBlank() }.joinToString("\n"), refId = "rune", at = TimeUtil.nowIso())); got = emptyList(); q = ""; SoundFx.play(Cue.PENCIL) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "book")
}

/** 靈擺：拿著手機，它就跟著你的手擺。是真的單擺，不會偷偷決定答案。 */
@Composable
private fun SwingPlay(vm: LifaViewModel) {
    val p = LifaTheme.colors; val tilt = rememberTilt(); var x by remember { mutableFloatStateOf(0f) }; var y by remember { mutableFloatStateOf(0f) }; var vx by remember { mutableFloatStateOf(0f) }; var vy by remember { mutableFloatStateOf(0f) }; var q by rememberSaveable { mutableStateOf("") }; var ax by remember { mutableFloatStateOf(0f) }; var ay by remember { mutableFloatStateOf(0f) }; val trail = remember { ArrayDeque<Offset>() }; var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { var last = 0L; var bx = 0f; var by = 0f; while (true) withFrameNanos { t -> val dt = if (last == 0L) 0f else ((t - last) / 1e9f).coerceAtMost(0.03f); last = t; val g = 9.81f; val l = 1.05f
        // 慢慢記住你平常拿著的角度，只跟著「手的動作」擺
        bx += (tilt.x - bx) * dt * 0.6f; by += (tilt.y - by) * dt * 0.6f; val fx = (tilt.x - bx) * 5.2f; val fy = (tilt.y - by) * 5.2f
        vx += (-g / l * sin(x) + fx - vx * .22f) * dt; vy += (-g / l * sin(y) + fy - vy * .22f) * dt; x = (x + vx * dt).coerceIn(-.9f, .9f); y = (y + vy * dt).coerceIn(-.9f, .9f)
        ax = max(ax * (1 - .35f * dt), abs(x)); ay = max(ay * (1 - .35f * dt), abs(y)); trail.addLast(Offset(x, y)); if (trail.size > 46) trail.removeFirst(); tick++ } }
    val said = when { max(ax, ay) < .07f -> "先讓它靜下來，再想你的問題"; ay > ax * 1.6f -> "前後擺：可以"; ax > ay * 1.6f -> "左右擺：先不要"; else -> "繞圈：還沒有答案，換個問法" }
    LifaCard(accent = p.sakura) {
        TeaField(q, { q = it }, "想一個可以、不可以的問題", Modifier.fillMaxWidth())
        Canvas(Modifier.fillMaxWidth().height(300.dp).pointerInput(Unit) { detectDragGestures { c, d -> c.consume(); vx += d.x / size.width * 5f; vy += d.y / size.height * 5f } }) {
            tick; val c = Offset(size.width / 2, size.height * .54f); val r = min(size.width, size.height) * .4f; val line = Color(0x557F6BC9); drawCircle(line, r, c, style = Stroke(3f)); drawLine(line, c - Offset(0f, r), c + Offset(0f, r), 3f); drawLine(line, c - Offset(r, 0f), c + Offset(r, 0f), 3f)
            var pr: Offset? = null; trail.forEachIndexed { i, o -> val n = c + Offset(sin(o.x), sin(o.y)) * r * 1.35f; pr?.let { drawLine(Color(0xFFB39CE6), it, n, 5f, StrokeCap.Round, alpha = i / 60f) }; pr = n }
            val b = c + Offset(sin(x), sin(y)) * r * 1.35f; val top = Offset(size.width / 2, -40f); drawOval(Color.Black, Offset(b.x - 26f, b.y + 24f), Size(52f, 18f), alpha = .16f); drawLine(Color(0xFFC9B27A), top, b, 3f); drawPath(Path().apply { moveTo(b.x, b.y - 26f); lineTo(b.x + 20f, b.y - 6f); lineTo(b.x, b.y + 36f); lineTo(b.x - 20f, b.y - 6f); close() }, Color(0xFF9D84E8)); drawPath(Path().apply { moveTo(b.x, b.y - 26f); lineTo(b.x + 6f, b.y - 4f); lineTo(b.x, b.y + 36f); lineTo(b.x - 20f, b.y - 6f); close() }, Color.White, alpha = .3f)
        }
        Text(said, style = MaterialTheme.typography.titleMedium, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()); Hint("手機平放在手上，手自然地拿著就好。它只跟著手的小動作擺。重要的決定請再問一個人。", Modifier.padding(top = 6.dp))
        NookButton("記下來", { vm.save(RecordEntity(TimeUtil.newId("sl"), "spelllog", "靈擺", listOf(q.trim(), said).filter { it.isNotBlank() }.joinToString("\n"), refId = "swing", at = TimeUtil.nowIso())); LifaMessenger.banner("寫進影子書了", "靈擺", "book") }, Modifier.padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "book", small = true, enabled = max(ax, ay) >= .07f)
    }
}

private class Leaf1(var x: Float, var y: Float, var vx: Float, var vy: Float, val r: Float, var a: Float)
/** 茶葉：手指在杯裡繞，葉子跟著水轉；停下來之後，看它們像什麼。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LeafPlay(vm: LifaViewModel) {
    val p = LifaTheme.colors; val leaves = remember { val r = Random(System.nanoTime()); List(78) { val a = r.nextFloat() * 6.28f; val d = sqrt(r.nextFloat()) * .7f; Leaf1(cos(a) * d, sin(a) * d, 0f, 0f, .012f + r.nextFloat() * .02f, r.nextFloat() * 6.28f) } }; var tick by remember { mutableIntStateOf(0) }; var swirl by remember { mutableFloatStateOf(0f) }; var picks by remember { mutableStateOf<List<Int>>(emptyList()) }; var spun by remember { mutableStateOf(false) }; var her by remember { mutableIntStateOf(-1) }
    LaunchedEffect(Unit) { var last = 0L; while (true) withFrameNanos { t -> val dt = if (last == 0L) 0f else ((t - last) / 1e9f).coerceAtMost(.03f); last = t; swirl *= (1 - .55f * dt); val moving = abs(swirl) > .02f
        if (moving) { leaves.forEach { l -> val d = sqrt(l.x * l.x + l.y * l.y).coerceAtLeast(.02f); val w = swirl * (1.1f - d * .5f); val tx = -l.y * w; val ty = l.x * w; l.vx += (tx - l.vx) * 2.4f * dt; l.vy += (ty - l.vy) * 2.4f * dt; if (abs(swirl) < 2.2f) { l.vx -= l.x * .16f * dt; l.vy -= l.y * .16f * dt }; l.x += l.vx * dt; l.y += l.vy * dt; l.a += w * dt; val e = sqrt(l.x * l.x + l.y * l.y); if (e > .8f) { l.x *= .8f / e; l.y *= .8f / e } }
            for (i in leaves.indices) for (j in i + 1 until leaves.size) { val a = leaves[i]; val b = leaves[j]; val dx = b.x - a.x; val dy = b.y - a.y; val s = (a.r + b.r) * .9f; val d2 = dx * dx + dy * dy; if (d2 < s * s && d2 > 1e-7f) { val d = sqrt(d2); val o = (s - d) / d * .25f; a.x -= dx * o; a.y -= dy * o; b.x += dx * o; b.y += dy * o } } }; tick++ } }
    LifaCard(accent = p.leaf) {
        Canvas(Modifier.fillMaxWidth().height(290.dp).semantics { contentDescription = "茶杯，手指繞圈攪動" }.pointerInput(Unit) { var a = 0f; detectDragGestures(onDragStart = { o -> a = atan2(o.y - size.height / 2f, o.x - size.width / 2f); picks = emptyList(); her = -1 }) { c, _ -> c.consume(); val b = atan2(c.position.y - size.height / 2f, c.position.x - size.width / 2f); var d = b - a; if (d > PI) d -= (2 * PI).toFloat(); if (d < -PI) d += (2 * PI).toFloat(); a = b; swirl = (swirl + d * 1.5f).coerceIn(-7f, 7f); spun = true } }) {
            tick; val c = center; val r = min(size.width, size.height) * .47f; drawCircle(Color(0xFFFFFDF4), r, c); drawCircle(Color(0xFFE7D5B5), r, c, style = Stroke(5f)); drawCircle(Brush.radialGradient(listOf(Color(0xFFD9A864), Color(0xFFB57C3E)), c, r), r * .86f, c); leaves.forEach { l -> val o = Offset(c.x + l.x * r, c.y + l.y * r); rotate(l.a * 57f, o) { drawOval(Color(0xFF4F3A22), Offset(o.x - l.r * r * 1.7f, o.y - l.r * r * .7f), Size(l.r * r * 3.4f, l.r * r * 1.4f)) } }
        }
        Text(if (!spun) "在杯子裡繞幾圈" else if (abs(swirl) > .3f) "等葉子停下來……" else "看著它們，像什麼？可以選不只一個。", style = MaterialTheme.typography.titleMedium, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)); tick
        if (spun && abs(swirl) <= .3f) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { WitchBook.LEAVES.forEachIndexed { i, (n, _) -> Chip(n, i in picks, { picks = if (i in picks) picks - i else (picks + i).takeLast(3) }) } }
            picks.forEach { i -> Text("${WitchBook.LEAVES[i].first}：${WitchBook.LEAVES[i].second}", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp)) }
            if (picks.isNotEmpty()) { if (her < 0) NookButton("問霖蘅看到什麼", { her = WitchBook.LEAVES.indices.filter { it !in picks }.random(); SoundFx.play(Cue.POP) }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "teacup", small = true) else Text("霖蘅看了一會兒：「我覺得是${WitchBook.LEAVES[her].first}。${WitchBook.LEAVES[her].second}」", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.mix(p.leaf, .24f)).padding(12.dp)); NookButton("寫進影子書", { vm.save(RecordEntity(TimeUtil.newId("sl"), "spelllog", "茶葉：" + picks.joinToString("、") { WitchBook.LEAVES[it].first }, picks.joinToString("\n") { WitchBook.LEAVES[it].second }, refId = "leaf", at = TimeUtil.nowIso())); picks = emptyList(); spun = false; SoundFx.play(Cue.PENCIL) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "book") }
        }
    }
}
