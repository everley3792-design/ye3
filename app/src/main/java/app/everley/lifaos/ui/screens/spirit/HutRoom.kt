// File: app/src/main/java/app/everley/lifaos/ui/screens/spirit/HutRoom.kt
package app.everley.lifaos.ui.screens.spirit
import app.everley.lifaos.ui.screens.tea.TeaSheet
import kotlin.math.*
import kotlin.random.Random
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
import app.everley.lifaos.data.content.HutBook
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.Role

/** 現在在問的那一句：在小屋寫好，帶到每一種工具去。 */
object Hut { var q by mutableStateOf("") }

/** 魔女小屋的門口：先問，再挑一樣工具。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HutHome(vm: LifaViewModel, open: (String) -> Unit) {
    val p = LifaTheme.colors; var k by rememberSaveable { mutableStateOf("") }; val d = TimeUtil.today(); val rite = remember(d) { HutBook.rite(d) ?: if (TimeUtil.isNewMoonWindow()) HutBook.NEW else if (TimeUtil.isFullMoonWindow()) HutBook.FULL else null }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (k.isNotBlank()) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "換一樣工具", { k = "" }, size = 46.dp); Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(when (k) { "rune" -> "盧恩石"; "leaf" -> "茶葉"; "swing" -> "靈擺"; else -> "占星骰" }, style = MaterialTheme.typography.titleLarge, color = p.ink); if (Hut.q.isNotBlank()) Hint("在問：${Hut.q}") }; androidx.activity.compose.BackHandler { k = "" } }
        else LifaCard(accent = p.indigo) {
            Text("想問什麼？", style = MaterialTheme.typography.titleLarge, color = p.ink); TeaField(Hut.q, { Hut.q = it.take(80) }, "空白也可以，抽到再想", Modifier.fillMaxWidth().padding(top = 8.dp))
            if (app.everley.lifaos.data.repository.tarotSerious(Hut.q)) Hint("錢、合約、身體這一類，工具只能陪你想，決定的時候問一個懂的人。", Modifier.padding(top = 6.dp))
            listOf(listOf(Triple("tarot", "塔羅", "cards"), Triple("star", "占星骰", "sparkle"), Triple("rune", "盧恩石", "gem")), listOf(Triple("leaf", "茶葉", "teacup"), Triple("swing", "靈擺", "swirl"), Triple("fortune", "抽籤", "wheel"))).forEach { r -> Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) { r.forEach { (id, n, ic) -> Column(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(if (k == id) p.mix(p.star, .45f) else p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.OPEN); if (id == "tarot") open("tarot/spread") else if (id == "fortune") open("fortune") else k = if (k == id) "" else id }.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) { LifaIcon(ic, null, size = 36.dp); Text(n, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.padding(top = 6.dp)) } } } }
        }
        when (k) { "rune" -> RuneBag(vm); "leaf" -> LeafPlay(vm); "swing" -> SwingPlay(vm); "star" -> StarDice(vm) }
        if (k.isBlank() && rite != null) RiteCard(vm, rite)
    }
}

/** 抽到的寫一句，收進影子書；也可以變成今天的一件小事。 */
@Composable
internal fun KeepCard(vm: LifaViewModel, tool: String, title: String, said: String, task: String, onDone: () -> Unit) {
    val p = LifaTheme.colors; var say by rememberSaveable(title) { mutableStateOf("") }; var t by rememberSaveable(title) { mutableStateOf(task) }; var put by rememberSaveable(title) { mutableStateOf(false) }; var saved by rememberSaveable(title){mutableStateOf(false)}; val recordId=rememberSaveable(title){TimeUtil.newId("sl")}
    LifaCard(accent = p.leaf) {
        Text("你怎麼想", style = MaterialTheme.typography.titleMedium, color = p.ink); TeaField(say, { say = it }, "一句就好", Modifier.fillMaxWidth().padding(top = 6.dp), lines = 2)
        Text("換成今天的一件小事", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 12.dp)); TeaField(t, { t = it.take(40) }, "", Modifier.fillMaxWidth().padding(top = 6.dp))
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton(if (put) "放好了" else "放進今天", { if(!put){put = true;vm.exec { todoAdd(t.trim(), "sparkle", refId=recordId) };SoundFx.play(Cue.CHECK)} }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "sun", enabled = !put && t.isNotBlank())
            NookButton("寫進影子書", { if(saved)return@NookButton;saved=true; val q = Hut.q.trim(); vm.save(RecordEntity(recordId, "spelllog", title, listOf(q, said, say.trim()).filter { it.isNotBlank() }.joinToString("\n"), refId = tool, at = TimeUtil.nowIso())); Hut.q = ""; SoundFx.play(Cue.PENCIL); LifaMessenger.banner("寫進影子書了", title, "book"); onDone() }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "book",enabled=!saved)
        }
    }
}

@Composable
internal fun RiteCard(vm: LifaViewModel, r: HutBook.Rite) {
    val p = LifaTheme.colors; val id = "rite_${r.name}_${TimeUtil.today().let { "${it.year}-${it.monthValue}" }}"; val log = vm.recs("spelllog").firstOrNull { it.id == id }; var did by remember(id) { mutableStateOf(setOf<Int>()) }
    LifaCard(accent = p.star) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(r.icon, null, size = 40.dp); Column(Modifier.weight(1f).padding(start = 12.dp)) { Text("${r.name}的小儀式", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(r.line) } }
        if (log != null) TagChip("做過了，在影子書裡", icon = "check", accent = p.leaf, modifier = Modifier.padding(top = 10.dp)) else { r.steps.forEachIndexed { i, s -> Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(p.surface).clickable(role = Role.Checkbox) { did = if (i in did) did - i else did + i; SoundFx.play(Cue.CHECK) }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(if (i in did) "check" else "circle", null, size = 22.dp); Text(s, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp)) } }
            NookButton("做完了", { vm.save(RecordEntity(id, "spelllog", "${r.name}的小儀式", r.steps.filterIndexed { i, _ -> i in did }.joinToString("\n"), refId = "rite", at = TimeUtil.nowIso())); vm.act(r.name, r.icon) { practiceSkill("sk_witch", 10) } }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "check", enabled = did.isNotEmpty()); Hint("做一步也算。", Modifier.padding(top = 5.dp)) } }
}

/** 占星骰：三顆十二面真的丟出去，行星、星座、宮位各一顆。 */
@Composable
private fun StarDice(vm: LifaViewModel) {
    val p = LifaTheme.colors; var go by remember { mutableStateOf(false) }; var got by rememberSaveable { mutableStateOf(listOf<Int>()) }
    LifaCard(accent = p.star) { Text("行星是什麼，星座是怎麼做，宮位是哪一塊生活。", style = MaterialTheme.typography.bodyLarge, color = p.ink); NookButton(if (got.isEmpty()) "丟三顆十二面骰" else "再丟一次", { got = emptyList(); go = true }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.INDIGO, icon = "sparkle", big = true)
        if (got.size == 3) { val (a, b, c) = got; Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("行星" to HutBook.PLANETS[a - 1].first, "星座" to HutBook.SIGNS[b - 1].first, "宮位" to "第 $c 宮").forEach { (n, v) -> Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(p.surface).padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Hint(n); Text(v, style = MaterialTheme.typography.titleMedium, color = p.ink) } } }; Text(HutBook.stars(a, b, c), style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 12.dp)) } }
    if (got.size == 3) { val (a, b, c) = got; KeepCard(vm, "star", "占星骰：${HutBook.PLANETS[a - 1].first}・${HutBook.SIGNS[b - 1].first}・$c", HutBook.stars(a, b, c), HutBook.starTask(b, c)) { got = emptyList() } }
    if (go) app.everley.lifaos.ui.screens.dice.RollStage(vm, "3d12", "行星、星座、宮位", onClose = { go = false }) { o -> got = o.terms.flatMap { it.second }.map { it.value.coerceIn(1, 12) }.take(3) }
}

// ───────────────────────────── 盧恩石 ─────────────────────────────

/** 一顆石頭：[x][y] 在布上（0–1），[z] 離布多高，[f] 翻了幾度，正面朝上是 cos(f) > 0 */
private class Stone(val r: WitchBook.Rune, var x: Float, var y: Float, val s: Float) { var z = 0f; var vx = 0f; var vy = 0f; var vz = 0f; var f = 0f; var vf = 0f; var a = Random.nextFloat() * 6.28f; var va = 0f; val tone = Random.nextFloat() * .12f; val up: Boolean get() = cos(f) > 0; val still: Boolean get() = z <= 0f && vx * vx + vy * vy < .0004f && abs(vf) < .3f }

private fun DrawScope.stone(s: Stone, c: Offset, w: Float, dark: Float = 0f, blank: Boolean = false) {
    val face = abs(cos(s.f)).coerceAtLeast(.16f); val lift = s.z * size.minDimension; val rx = w; val ry = w * 1.18f
    drawOval(Color.Black, Offset(c.x - rx * (1 + s.z), c.y - ry * .5f + w * .34f), Size(rx * 2 * (1 + s.z), ry * 1.3f), alpha = (.2f - s.z * .2f).coerceAtLeast(.05f))
    withTransform({ translate(c.x, c.y - lift); rotate(s.a * 57.3f, Offset.Zero) }) {
        val base = lerp(Color(0xFFDCD5C6), Color(0xFFAFA592), s.tone * 3 + dark)
        // 側面的厚度：站起來的時候看得到
        drawOval(lerp(base, Color(0xFF6E6452), .55f), Offset(-rx, -ry * face + w * .2f), Size(rx * 2, ry * 2 * face)); drawOval(base, Offset(-rx, -ry * face), Size(rx * 2, ry * 2 * face)); drawOval(Color.White, Offset(-rx * .62f, -ry * face * .74f), Size(rx * .8f, ry * .5f * face), alpha = .28f)
        if (s.up && !blank) { val k = w / 6.6f; s.r.draw.split(' ').forEach { g -> val q = g.split(',').map { it.toFloat() }; fun o(i: Int): Offset { return Offset((q[i] - 5f) * k, (q[i + 1] - 5f) * k * 1.15f * face) }; drawLine(Color(0xFF5B4B8A), o(0), o(2), w * .13f, StrokeCap.Round) } }
    }
}

/** 伸進布袋摸一顆，或抓一把撒在布上。 */
@Composable
internal fun RuneBag(vm: LifaViewModel) {
    var way by rememberSaveable { mutableStateOf("bag") }; val p = LifaTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { SegTabs(listOf(ChipOption("bag", "摸一顆"), ChipOption("cast", "撒在布上")), way, { way = it }); if (way == "bag") Feel(vm) else Cast(vm) }
}

@Composable
private fun Feel(vm: LifaViewModel) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; var round by remember { mutableIntStateOf(0) }; val st = remember(round) { WitchBook.RUNES.shuffled(Random(System.nanoTime())).map { r -> val a = Random.nextFloat() * 6.28f; val q = sqrt(Random.nextFloat()) * .34f; Stone(r, .5f + cos(a) * q, .56f + sin(a) * q * .8f, .07f).apply { f = if (Random.nextInt(3) == 0) PI.toFloat() else 0f } } }
    var finger by remember { mutableStateOf<Offset?>(null) }; var held by remember(round) { mutableStateOf<Stone?>(null) }; var got by remember(round) { mutableStateOf<Stone?>(null) }; var tick by remember { mutableIntStateOf(0) }; val rise = remember(round) { Animatable(0f) }
    LaunchedEffect(round, finger != null, got != null) { if (finger == null || got != null) return@LaunchedEffect; while (finger != null && got == null) withFrameNanos { finger?.let { o -> val n = st.minByOrNull { (it.x - o.x) * (it.x - o.x) + (it.y - o.y) * (it.y - o.y) }; if (n != null && n !== held && hypot(n.x - o.x, n.y - o.y) < .11f) { held = n; Haptics.tick(ctx) }
            // 手指把旁邊的撥開，手上這顆跟著手
            st.forEach { s -> val dx = s.x - o.x; val dy = s.y - o.y; val q = hypot(dx, dy).coerceAtLeast(.001f); if (s === held) { s.x += (o.x - s.x) * .22f; s.y += (o.y - s.y) * .22f } else if (q < .12f) { s.x += dx / q * (.12f - q) * .3f; s.y += dy / q * (.12f - q) * .3f; s.a += .05f } } }
        for (i in st.indices) for (j in i + 1 until st.size) { val a = st[i]; val b = st[j]; val dx = b.x - a.x; val dy = b.y - a.y; val q = hypot(dx, dy).coerceAtLeast(.001f); if (q < .105f) { val o = (.105f - q) / q * .2f; a.x -= dx * o; a.y -= dy * o; b.x += dx * o; b.y += dy * o } }
        st.forEach { s -> val dx = s.x - .5f; val dy = (s.y - .58f) / .84f; val q = hypot(dx, dy); if (q > .38f && !(s === held && finger != null)) { s.x -= dx * (1 - .38f / q) * .3f; s.y -= dy * (1 - .38f / q) * .3f } }; tick++ } }
    fun draw() { val h = held ?: return; got = h; finger = null; SoundFx.play(Cue.DROP); Haptics.stamp(ctx) }
    LaunchedEffect(got) { if (got != null) rise.animateTo(1f, spring(.6f, 180f)) }
    LifaCard(accent = p.ice) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1.1f).clip(RoundedCornerShape(28.dp)).semantics { contentDescription = "布袋，手指伸進去摸" }.pointerInput(round) { detectDragGestures(onDragStart = { o -> if (got == null) finger = Offset(o.x / size.width, o.y / size.width) }, onDragEnd = { if ((finger?.y ?: 1f) < .16f && held != null) draw(); finger = null }, onDragCancel = { finger = null }) { c, _ -> c.consume(); if (got == null) { finger = Offset(c.position.x / size.width, c.position.y / size.width); if (finger!!.y < .06f && held != null) draw() } } }) {
            tick; val w = size.width; drawRect(Brush.verticalGradient(listOf(Color(0xFF6B58C9), Color(0xFF3E3478)))); drawOval(Color(0xFF241D4A), Offset(w * .06f, w * .1f), Size(w * .88f, w * .86f)); drawOval(Color(0xFF332B60), Offset(w * .1f, w * .16f), Size(w * .8f, w * .76f))
            st.forEach { s -> if (s !== got) { val near = finger?.let { hypot(s.x - it.x, s.y - it.y) } ?: 1f; stone(s, Offset(s.x * w, s.y * w), w * s.s, dark = if (s === held) .15f else (.62f + near * .4f).coerceAtMost(.95f), blank = true) } }
            repeat(9) { i -> val x = w * (.06f + i * .11f); drawPath(Path().apply { moveTo(x, 0f); cubicTo(x + w * .02f, w * .05f, x + w * .04f, w * .08f, x + w * .055f, w * .1f) }, Color(0x55A596F5), style = Stroke(5f)) }
            got?.let { s -> drawRect(Color.Black, alpha = .4f * rise.value); stone(s, Offset(lerp1(s.x * w, w * .5f, rise.value), lerp1(s.y * w, w * .45f, rise.value)), w * (.07f + .1f * rise.value)) }
        }
        Text(if (got != null) "" else if (held == null) "手指伸進去，慢慢摸" else "這一顆？往上拉出袋口，或按下面", style = MaterialTheme.typography.titleMedium, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
        if (got == null) NookButton(if (held == null) "隨手抽一顆" else "就這一顆", { if (held == null) held = st.randomOrNull(); draw() }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.INDIGO) else NookButton("放回去", { round++ }, Modifier.fillMaxWidth().padding(top = 4.dp), kind = ButtonKind.GHOST, icon = "refresh")
    }
    got?.let { s -> val down = !s.up && s.r.down.isNotBlank(); RuneLine(s.r, down, ""); KeepCard(vm, "rune", "盧恩：${s.r.word}", if (down) s.r.down else s.r.up, HutBook.runeTask(s.r)) { round++ } }
}
private fun lerp1(a: Float, b: Float, t: Float) = a + (b - a) * t

@Composable
private fun RuneLine(r: WitchBook.Rune, down: Boolean, where: String) { val p = LifaTheme.colors; LifaCard { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(58.dp, 70.dp).clip(RoundedCornerShape(30.dp)).background(Color(0xFFD5CDBD)), contentAlignment = Alignment.Center) { Canvas(Modifier.size(26.dp, 36.dp)) { rune(r, down, Color(0xFF5B4B8A), 7f) } }; Column(Modifier.weight(1f).padding(start = 14.dp)) { if (where.isNotBlank()) Text(where, style = MaterialTheme.typography.labelLarge, color = p.ink2); Text("${r.word}　${r.name}" + if (down) "（倒著）" else "", style = MaterialTheme.typography.titleMedium, color = p.ink); Text(if (down) r.down else r.up, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 3.dp)) } } } }

/** 撒石頭：九顆一起丟出去，會彈、會翻面、會互相撞。停下來之後，只讀字朝上的，離你近的是現在，遠的是之後。 */
@Composable
private fun Cast(vm: LifaViewModel) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; var round by remember { mutableIntStateOf(0) }; var tick by remember { mutableIntStateOf(0) }; val st = remember { mutableStateListOf<Stone>() }; var rest by remember { mutableStateOf(false) }; var live by remember { mutableStateOf(false) }
    fun toss(px: Float, py: Float) { val r = Random(System.nanoTime()); st.clear(); WitchBook.RUNES.shuffled(r).take(9).forEach { x -> st += Stone(x, .5f + (r.nextFloat() - .5f) * .16f, 1.02f, .062f).apply { z = .12f + r.nextFloat() * .18f; vx = px * .5f + (r.nextFloat() - .5f) * 1.1f; vy = -(.75f + r.nextFloat() * .75f) * py; vz = .9f + r.nextFloat() * .8f; vf = (r.nextFloat() - .5f) * 26f; va = (r.nextFloat() - .5f) * 9f; f = r.nextFloat() * 6.28f } }; rest = false; live = true; round++; SoundFx.play(Cue.SHUFFLE) }
    rememberTilt(onShake = { if (!live) toss(0f, 1f) })
    LaunchedEffect(round) { if (round == 0) return@LaunchedEffect; var last = 0L; var calm = 0; var heard = 0L; var go = true
        while (go) withFrameNanos { t -> val dt = if (last == 0L) 0f else ((t - last) / 1e9f).coerceAtMost(.022f); last = t
            repeat(2) { val h = dt / 2; st.forEach { s -> if (s.z > 0f || s.vz > 0f) { s.vz -= 5.2f * h; s.z += s.vz * h; if (s.z <= 0f) { s.z = 0f; val hit = -s.vz; if (hit > .34f) { s.vz = hit * .42f; s.vf = s.vf * .6f + (Random.nextFloat() - .5f) * hit * 9f; s.vx *= .74f; s.vy *= .74f; if (t - heard > 45_000_000) { heard = t; SoundFx.play(Cue.DROP); Haptics.tick(ctx) } } else s.vz = 0f } }
                else { val k = (1 - 4.6f * h).coerceAtLeast(0f); s.vx *= k; s.vy *= k; s.va *= k
                    // 躺回比較近的那一面
                    val n = Math.round(s.f / PI.toFloat()) * PI.toFloat(); s.vf += (n - s.f) * 190f * h; s.vf *= (1 - 13f * h).coerceAtLeast(0f) }
                s.x += s.vx * h; s.y += s.vy * h; s.f += s.vf * h; s.a += s.va * h; if (s.x < .08f) { s.x = .08f; s.vx = abs(s.vx) * .5f }; if (s.x > .92f) { s.x = .92f; s.vx = -abs(s.vx) * .5f }; if (s.y < .1f) { s.y = .1f; s.vy = abs(s.vy) * .5f }; if (s.y > .93f && s.vy > 0) { s.y = .93f; s.vy = -s.vy * .4f } }
                for (i in st.indices) for (j in i + 1 until st.size) { val a = st[i]; val b = st[j]; if (abs(a.z - b.z) > .07f) continue; val dx = b.x - a.x; val dy = b.y - a.y; val q = hypot(dx, dy).coerceAtLeast(.001f); if (q < .135f) { val nx = dx / q; val ny = dy / q; val o = (.135f - q) / 2; a.x -= nx * o; a.y -= ny * o; b.x += nx * o; b.y += ny * o; val rv = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny; if (rv < 0) { val im = -rv * .72f; a.vx -= nx * im; a.vy -= ny * im; b.vx += nx * im; b.vy += ny * im; a.va -= im * 3; b.va += im * 3; if (im > .22f && t - heard > 60_000_000) { heard = t; SoundFx.play(Cue.POP) } } } } }
            calm = if (st.all { it.still }) calm + 1 else 0; if (calm > 14) { live = false; rest = true; go = false; Haptics.stamp(ctx) }; tick++ } }
    LifaCard(accent = p.sakura) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(28.dp)).semantics { contentDescription = "布，往上滑把石頭撒出去" }.pointerInput(Unit) { var v = Offset.Zero; detectDragGestures(onDragStart = { v = Offset.Zero }, onDragEnd = { if (!live && v.y < -8f) toss((v.x / 60f).coerceIn(-1f, 1f), (-v.y / 34f).coerceIn(.7f, 1.35f)) }) { c, o -> c.consume(); v = v * .7f + o * .3f } }) {
            tick; val w = size.width; drawRect(Color(0xFF7C4B63)); drawRoundRect(Color(0xFF945D78), Offset(w * .03f, w * .03f), Size(w * .94f, w * .94f), CornerRadius(40f)); drawRoundRect(Color(0xFFE4C58A), Offset(w * .055f, w * .055f), Size(w * .89f, w * .89f), CornerRadius(34f), style = Stroke(4f)); drawCircle(Color(0x33FFE3A8), w * .3f, Offset(w / 2, w * .5f), style = Stroke(3f)); drawCircle(Color(0x33FFE3A8), w * .15f, Offset(w / 2, w * .5f), style = Stroke(3f))
            st.sortedBy { it.y + it.z }.forEach { s -> stone(s, Offset(s.x * w, s.y * w), w * s.s) }
        }
        Text(if (live) "……" else if (!rest) "往上一滑，把石頭撒出去。搖手機也可以" else "字朝上的有 ${st.count { it.up }} 顆", style = MaterialTheme.typography.titleMedium, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)); if (!live) NookButton(if (rest) "收起來再撒一次" else "幫我撒", { toss((Random.nextFloat() - .5f) * .6f, 1f) }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = if (rest) ButtonKind.GHOST else ButtonKind.INDIGO)
    }
    if (rest) { val l = st.filter { it.up }.sortedByDescending { it.y }.take(3); if (l.isEmpty()) LifaCard { Text("全部朝下。今天先不用回答，喝口水。", style = MaterialTheme.typography.titleMedium, color = p.ink) }
        l.forEach { s -> val turn = cos(s.a) < -.35f; val down = turn && s.r.down.isNotBlank(); RuneLine(s.r, down, if (s.y > .62f) "離你最近：現在" else if (s.y > .38f) "中間：正在變的" else "最遠：之後") }
        if (l.isNotEmpty()) KeepCard(vm, "rune", "撒石頭：" + l.joinToString("、") { it.r.word }, l.joinToString("\n") { s -> if (cos(s.a) < -.35f && s.r.down.isNotBlank()) s.r.down else s.r.up }, HutBook.runeTask(l.first().r)) { rest = false; st.clear(); tick++ } }
}

// ───────────────────────────── 安全線 ─────────────────────────────

/** 練習之前先說清楚：這是什麼、不是什麼，什麼時候停。 */
@Composable
internal fun SafeLines(shift: Boolean) {
    val p = LifaTheme.colors; var land by rememberSaveable { mutableStateOf(false) }; var at by rememberSaveable { mutableIntStateOf(0) }; var off by rememberSaveable { mutableStateOf(false) }
    LifaCard(accent = p.leaf) {
        Text(if (shift) "把它當成很深的想像和夢的練習" else "把它當成專注和觀察的練習", style = MaterialTheme.typography.titleMedium, color = p.ink)
        Text(if (shift) "沒有證據顯示人會真的移到另一個現實。想像很真、夢很完整，那就是練習的收穫。" else "沒有經得起檢驗的實驗證實意念能移動東西。有動靜、沒動靜都照實記，不用追進度。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp))
        if (shift) listOf("不為它熬夜，也不半夜叫醒自己", "練完做一次落地", "覺得東西不真實、分不清是不是夢、睡不著，就先停，跟你的醫師說").forEach { Text("・$it", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 5.dp)) }
        if (off) Text("今天先停。喝口溫的，開燈，找一個人說說話。如果一直是這樣，早一點聯絡你的醫師。", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.mix(p.star, .3f)).padding(13.dp))
        if (land) Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(p.surface).padding(16.dp)) { Text(HutBook.LAND[at], style = MaterialTheme.typography.titleLarge, color = p.ink); NookButton(if (at < HutBook.LAND.lastIndex) "好了，下一個（${at + 1}／5）" else "回來了", { if (at < HutBook.LAND.lastIndex) at++ else { land = false; at = 0; SoundFx.play(Cue.GLOW) } }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "check") }
        else Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("做一次落地", { land = true; at = 0; off = false }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "leaf", small = true); if (shift) NookButton("有點不真實", { off = true; land = true; at = 0 }, Modifier.weight(1f), kind = ButtonKind.GHOST, small = true) }
    }
}
