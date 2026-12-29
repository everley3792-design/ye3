// File: app/src/main/java/app/everley/lifaos/ui/screens/life/AffirmScreen.kt
package app.everley.lifaos.ui.screens.life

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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.audio.HerVoice
import app.everley.lifaos.audio.VoiceNotes
import app.everley.lifaos.data.content.AffirmBook
import app.everley.lifaos.data.preferences.NoiseKind
import app.everley.lifaos.data.repository.receiveAffirmation
import app.everley.lifaos.ink.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import kotlin.math.roundToInt

private const val AV = "aff_voice"

/** 肯定語：循環播放、練習、句庫、自己的句子和推送。 */
@Composable
fun AffirmScreen(scope: AppScope) {
    val vm = scope.vm; var tab by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.ifBlank { "play" }) }
    val tabs: @Composable () -> Unit = { ChoiceChipRow(listOf(ChipOption("play", "播放", "play"), ChipOption("do", "練習", "feather"), ChipOption("book", "句庫", "book"), ChipOption("mine", "我的句子", "bubble")), tab, { tab = it }) }
    when (tab) { "mine" -> AffirmList(scope, tabs); "do" -> PracticeTab(scope, tabs); "book" -> LibraryTab(vm, tabs); else -> PlayTab(vm, tabs) }
}

private class Line(val id: String, val text: String)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayTab(vm: LifaViewModel, tabs: @Composable () -> Unit) {
    val p = LifaTheme.colors; val affs = vm.rows("affirmations") { it.affirmationDao().observeAll() }; val folders = vm.rows("affFolders") { it.affirmationFolderDao().observeAll() }; val rec = vm.recs(AV).associateBy { it.refId }
    var src by rememberSaveable { mutableStateOf("fav") }; var voice by rememberSaveable { mutableStateOf("her") }; var gap by rememberSaveable { mutableFloatStateOf(4f) }; var noise by rememberSaveable { mutableStateOf("OFF") }; var mins by rememberSaveable { mutableIntStateOf(10) }; var fade by rememberSaveable { mutableStateOf(true) }; var who by rememberSaveable { mutableStateOf("me") }; var on by remember { mutableStateOf(false) }
    val face by vm.face.collectAsStateWithLifecycle(); val name = face.nickname.ifBlank { "Everley" }
    val list = when { src == "fav" -> affs.filter { it.fav }.map { Line(it.id, it.text) }.ifEmpty { AffirmBook.cats[0].lines.mapIndexed { i, t -> Line("c$i", t) } }; src == "rec" -> affs.filter { it.id in rec }.map { Line(it.id, it.text) }; src.startsWith("c:") -> AffirmBook.cats.first { "c:${it.id}" == src }.lines.mapIndexed { i, t -> Line("c$i", t) }; else -> affs.filter { it.folderId == src }.map { Line(it.id, it.text) } }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "go") { LifaCard(accent = p.sakura) {
            Text("一句一句，慢慢放給你聽", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(if (list.isEmpty()) "這裡還沒有句子，換一個來源。" else "這次有 ${list.size} 句，會循環到時間到為止。")
            NookButton("開始", { on = true; SoundFx.play(Cue.LAMP_ON) }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "play", big = true, enabled = list.isNotEmpty())
        } }
        item(key = "src") { var all by rememberSaveable { mutableStateOf(false) }; LifaCard { Text("聽哪些", style = MaterialTheme.typography.titleMedium, color = p.ink); FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Chip("收藏的", src == "fav", { src = "fav" }, icon = "heart"); if (rec.isNotEmpty()) Chip("我錄過音的", src == "rec", { src = "rec"; voice = "mine" }, icon = "mic"); val own = folders.filter { f -> affs.any { it.folderId == f.id } }; val mineN = minOf(4, own.size); val room = 6 - mineN; own.filterIndexed { i, f -> all || i < mineN || src == f.id }.forEach { f -> Chip(f.name, src == f.id, { src = f.id }, icon = f.icon) }; AffirmBook.cats.filterIndexed { i, c -> all || i < room || src == "c:${c.id}" }.forEach { c -> Chip(c.name, src == "c:${c.id}", { src = "c:${c.id}" }, icon = c.icon) }; if (!all && own.size + AffirmBook.cats.size > 6) Chip("更多 ${own.size + AffirmBook.cats.size - 6}", false, { all = true }, icon = "plus") } } }
        item(key = "how") { LifaCard { Text("誰來唸", style = MaterialTheme.typography.titleMedium, color = p.ink); SegTabs(listOf(ChipOption("her", "霖蘅"), ChipOption("mine", "我自己"), ChipOption("mute", "只看字")), voice, { voice = it }, Modifier.padding(top = 10.dp)); if (voice == "mine") Hint("錄過的用你的聲音，沒錄過的先由霖蘅代唸。到「我的句子」就能錄。", Modifier.padding(top = 6.dp))
            Text("怎麼叫你", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 14.dp)); SegTabs(listOf(ChipOption("me", "我"), ChipOption("you", "你"), ChipOption("name", name.take(8))), who, { who = it }, Modifier.padding(top = 8.dp))
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) { Text("每句隔 ${gap.roundToInt()} 秒", style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.width(110.dp)); RoundSlider(gap, { gap = it }, 1f..20f, p.sakura, "間隔", Modifier.weight(1f), step = 1f) }
            Text("旁邊的聲音", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 14.dp)); FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { NoiseKind.entries.forEach { n -> Chip(if (n == NoiseKind.OFF) "安靜" else n.label, noise == n.name, { noise = n.name }) } }
            Text("放多久", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 14.dp)); FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(3, 5, 10, 20, 30, 45).forEach { m -> Chip("$m 分", mins == m, { mins = m }) } }
            ToggleRow("睡前模式", fade, { fade = it }, Modifier.padding(top = 8.dp), "聲音越來越小，畫面慢慢暗掉", "moon") } }
    }
    if (on) Player(vm, list, rec, voice, gap, NoiseKind.valueOf(noise), mins, fade, who, name) { on = false }
}

/** 播放畫面：一顆跟著呼吸的光、一句話。睡前模式會越來越暗、越來越小聲。 */
@Composable
private fun Player(vm: LifaViewModel, l: List<Line>, rec: Map<String, RecordEntity>, voice: String, gap: Float, noise: NoiseKind, mins: Int, fade: Boolean, who: String, name: String, onClose: () -> Unit) {
    val ctx = LocalContext.current; val order = remember { l.shuffled() }; var i by remember { mutableIntStateOf(0) }; var run by remember { mutableStateOf(true) }; var ms by remember { mutableLongStateOf(0L) }; val all = mins * 60_000L; val part = (ms / all.toFloat()).coerceIn(0f, 1f); var heard by remember { mutableIntStateOf(0) }
    fun end() { HerVoice.stop(); VoiceNotes.stopPlay(); if (noise != NoiseKind.OFF) vm.setNoise(NoiseKind.OFF); if (heard > 0) { val own = order.firstOrNull { !it.id.startsWith("c") }; if (own != null) vm.exec { receiveAffirmation(own.id) } }; onClose() }
    LaunchedEffect(Unit) { if (noise != NoiseKind.OFF) vm.setNoise(noise); HerVoice.open(ctx) }
    LaunchedEffect(run) { var t = android.os.SystemClock.elapsedRealtime(); while (run) { delay(500); val n = android.os.SystemClock.elapsedRealtime(); ms += n - t; t = n; if (ms >= all) { end(); break } } }
    LaunchedEffect(run, i) { if (!run) return@LaunchedEffect; delay(900); val x = order[i % order.size]; val soft = if (fade) (1f - part * 0.8f) else 1f; val t = AffirmBook.person(x.text, who, name); val clip = rec[x.id]?.body.orEmpty(); when { voice == "mute" -> delay(2200L + t.length * 160L); voice == "mine" && clip.isNotBlank() -> HerVoice.say(ctx, t, clip, soft); else -> HerVoice.say(ctx, t, soft = soft) }; heard++; delay((gap * 1000 * (if (fade) 1 + part else 1f)).toLong()); i++ }
    // 鎖屏、耳機和通知欄也能暫停、下一句
    LaunchedEffect(run, i) { app.everley.lifaos.worker.NowPlay.show(ctx, app.everley.lifaos.worker.NowPlay.Card(AffirmBook.person(order[i % order.size].text, who, name), "肯定語", run, "affirm", { run = !run; if (!run) HerVoice.stop() }, { HerVoice.stop(); i++ }, { HerVoice.stop(); if (i > 0) i-- }) { end() }) }
    DisposableEffect(Unit) { onDispose { app.everley.lifaos.worker.NowPlay.stop(ctx) } }
    DisposableEffect(Unit) { val w = (ctx as? android.app.Activity)?.window; w?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); onDispose { w?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); HerVoice.stop() } }
    Dialog({ end() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { BarsTone(true); HoldPopups(); val live = LifaTheme.motion.enabled
        val inf = rememberInfiniteTransition(label = "breath"); val b by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(4600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b"); val br = if (live) b else 0.5f
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF3B3468), Color(0xFF7A5C93), Color(0xFFE59AA8)))).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { run = !run; if (!run) HerVoice.stop(); SoundFx.play(Cue.SOFT) }) {
            Canvas(Modifier.fillMaxSize()) { val c = Offset(size.width / 2, size.height * 0.33f); for (k in 5 downTo 1) drawCircle(Color(0xFFFFE9C9), size.width * (0.13f + k * 0.075f * (0.55f + br * 0.75f)), c, alpha = 0.075f); drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF7E4), Color(0x66FFD9C2), Color.Transparent), c, size.width * (0.24f + br * 0.05f)), size.width * (0.24f + br * 0.05f), c) }
            AnimatedContent(i, Modifier.align(Alignment.Center).padding(horizontal = 34.dp).offset(y = 92.dp), transitionSpec = { fadeIn(tween(1100)) togetherWith fadeOut(tween(700)) }, label = "line") { k -> Text(AffirmBook.person(order[k % order.size].text, who, name), style = MaterialTheme.typography.headlineMedium.copy(lineHeight = 44.sp, shadow = androidx.compose.ui.graphics.Shadow(Color(0x88302848), Offset(0f, 3f), 14f)), color = Color(0xFFFFF7E4), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
            Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(if (run) "還有 ${((all - ms) / 60_000).coerceAtLeast(0)} 分鐘・點一下暫停" else "暫停了，點一下繼續", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge); NookButton("今天到這裡", { end() }, Modifier.padding(top = 12.dp), kind = ButtonKind.SOFT) }
            if (fade) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = (part * 1.15f - 0.05f).coerceIn(0f, 0.94f))))
        }
    }
}

@Composable
private fun LibraryTab(vm: LifaViewModel, tabs: @Composable () -> Unit) {
    val p = LifaTheme.colors; val affs = vm.rows("affirmations") { it.affirmationDao().observeAll() }; val folders = vm.rows("affFolders") { it.affirmationFolderDao().observeAll() }; val have = affs.map { it.text }.toSet(); var cat by rememberSaveable { mutableStateOf("self") }; val c = AffirmBook.cats.first { it.id == cat }; var paste by remember { mutableStateOf(false) }
    suspend fun app.everley.lifaos.data.repository.LifaRepository.put(l: List<String>, f: String, icon: String, color: String) { val id = folders.firstOrNull { it.name == f }?.id ?: TimeUtil.newId("aff").also { save(AffirmationFolderEntity(it, f, icon, color, updatedAt = TimeUtil.nowIso())) }; l.filter { it !in have }.forEach { save(AffirmationEntity(TimeUtil.newId("af"), id, it, updatedAt = TimeUtil.nowIso())) } }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "act") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("一次貼很多句", { paste = true }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "copy"); NookButton("這一類全收", { vm.exec { put(c.lines, c.name, c.icon, c.color) }; SoundFx.play(Cue.BASKET); LifaMessenger.banner("${c.name}的句子放進「我的句子」了", "肯定語", c.icon) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "plus") } }
        item(key = "cats") { ChoiceChipRow(AffirmBook.cats.map { ChipOption(it.id, it.name, it.icon) }, cat, { cat = it }) }
        c.lines.forEachIndexed { i, t -> if (i == c.lines.size - 2) item(key = "bridge") { Hint("還不太相信的時候，從這兩句開始：") }; item(key = "$cat$i") { Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) { Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f)); val on = t in have; IconCircleButton(if (on) "check" else "plus", if (on) "已經收了" else "收下這句", { if (!on) { vm.exec { put(listOf(t), c.name, c.icon, c.color) }; SoundFx.play(Cue.STAMP) } }, size = 44.dp, background = if (on) p.mix(p.leaf, 0.35f) else p.surface2) } } }
    }
    if (paste) { var t by rememberDraft("aff:paste"); var f by rememberSaveable { mutableStateOf(folders.firstOrNull()?.name ?: "我的句子") }; var already by rememberSaveable { mutableStateOf(false) }; val l = AffirmBook.split(t).map { if (already) AffirmBook.now(it) else it }
        TeaSheet({ paste = false }) { Text("一次貼很多句", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("一行一句，編號和引號會自己拿掉，重複的不會再收。"); TeaField(t, { t = it }, "貼在這裡", Modifier.fillMaxWidth().padding(top = 10.dp), lines = 6); ToggleRow("換成「已經發生」的語氣", already, { already = it }); TeaField(f, { f = it }, "放進哪個資料夾", Modifier.fillMaxWidth()); if (l.isNotEmpty()) Hint("第一句會是：${l[0]}", Modifier.padding(top = 6.dp)); NookButton("收下 ${l.size} 句", { val fo = f.trim().ifBlank { "我的句子" }; vm.exec { put(l, fo, "sparkle", "#FDC0C7") }; Drafts.clear("aff:paste"); paste = false; SoundFx.play(Cue.BASKET) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "check", enabled = l.isNotEmpty()) } }
}

// ───────────── 練習 ─────────────
@Composable
private fun PracticeTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val affs = vm.rows("affirmations") { it.affirmationDao().observeAll() }; val day = TimeUtil.todayKey(); val r = vm.recs("a369").firstOrNull { it.id == "a369_$day" }; var pick by rememberSaveable { mutableStateOf("") }; var mode by rememberSaveable { mutableStateOf("") }; val line = pick.ifBlank { r?.title.orEmpty() }.ifBlank { affs.filter { it.fav }.randomOrNull()?.text ?: AffirmBook.cats[5].lines[TimeUtil.today().dayOfYear % 10] }.also { if (pick.isBlank()) LaunchedEffect(Unit) { pick = it } }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "line") { LifaCard(accent = p.star) { Text("今天練這一句", style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(line, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(vertical = 8.dp)); Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("換一句", { pick = (affs.map { it.text } + AffirmBook.cats.flatMap { it.lines }).random(); SoundFx.play(Cue.SHUFFLE) }, kind = ButtonKind.SOFT, icon = "refresh", small = true); NookButton("換成已經發生", { pick = AffirmBook.now(line) }, kind = ButtonKind.SOFT, icon = "wand", small = true); NookButton("放進現實覆寫", { ShareOut.copy(scope.vm.getApplication<android.app.Application>(), line); scope.open("override") }, kind = ButtonKind.GHOST, icon = "scroll", small = true) } } }
        item(key = "369") { Write369(vm, r, line, day) }
        listOf(listOf("trace", "描一次", "跟著淡淡的字，用手指描過去", "feather"), listOf("breath", "跟著呼吸", "吸氣唸前半句，吐氣唸後半句", "wind"), listOf("mirror", "鏡子", "把螢幕變成鏡子，看著自己說三次", "mirror")).forEach { (id, n, t, ic) -> item(key = id) { ListRow(n, subtitle = t, icon = ic, onClick = { SoundFx.play(Cue.OPEN); mode = id }) } }
        item(key = "ev") { ListRow("今天有看到證據嗎？", subtitle = "小小的也算，寫進證據簿", icon = "sparkle", onClick = { scope.open("evidence") }) }
    }
    if (mode.isNotBlank()) Stage(line, mode) { done -> mode = ""; if (done) vm.exec { affs.firstOrNull { it.text == line }?.let { receiveAffirmation(it.id) } } }
}

/** 369：早上三次、中午六次、晚上九次。哪一段有空寫哪一段，沒寫完也算。 */
@Composable
private fun Write369(vm: LifaViewModel, r: RecordEntity?, line: String, day: String) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val goal = listOf(3, 6, 9); val got = goal.indices.map { r?.d("n$it")?.toIntOrNull() ?: 0 }; val h = java.time.LocalTime.now().hour; var at by rememberSaveable { mutableIntStateOf(if (h < 12) 0 else if (h < 18) 1 else 2) }; var t by remember { mutableStateOf("") }; val need = r?.title ?: line
    fun near(a: String, b: String): Boolean { fun n(s: String): String { return s.filter { it.isLetterOrDigit() }.lowercase() }
        val x = n(a); val y = n(b); if (x == y) return true; if (y.length < 4 || kotlin.math.abs(x.length - y.length) > y.length / 5 + 1) return false; return x.zip(y).count { it.first == it.second } >= y.length * 0.8 || x.toSet().intersect(y.toSet()).size >= y.toSet().size * 0.85 }
    LifaCard { Text("369", style = MaterialTheme.typography.titleLarge, fontFamily = Fredoka, color = p.ink); Hint("早上三次、中午六次、晚上九次。哪一段有空就寫哪一段。")
        SegTabs(listOf("早上", "中午", "晚上").mapIndexed { i, n -> ChipOption("$i", "$n ${got[i].coerceAtMost(goal[i])}/${goal[i]}") }, "$at", { at = it.toInt() }, Modifier.padding(top = 10.dp))
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center) { repeat(goal[at]) { i -> val on = i < got[at]; val k by animateFloatAsState(if (on) 1f else 0.72f, spring(0.4f, 500f), label = "dot"); Box(Modifier.padding(horizontal = 4.dp).size(22.dp).scale(k).clip(CircleShape).background(if (on) p.star else p.line)) } }
        if (got[at] >= goal[at]) Text("這一段寫滿了。", style = MaterialTheme.typography.titleMedium, color = p.ink) else { Text(need, style = MaterialTheme.typography.bodyMedium, color = p.ink2); TeaField(t, { v -> t = v; if (near(v, need)) { t = ""; val n = got[at] + 1; vm.save((r ?: RecordEntity("a369_$day", "a369", need, at = TimeUtil.nowIso())).with("n$at" to "$n")); if (n >= goal[at]) { SoundFx.play(Cue.STREAK); Haptics.success(ctx) } else { SoundFx.play(Cue.STEP); Haptics.tap(ctx) } } }, "寫一次", Modifier.fillMaxWidth().padding(top = 8.dp)); Hint("寫完一次會自己跳到下一次；差一兩個字沒關係。", Modifier.padding(top = 4.dp)) }
        if (r != null && r.title != line) Hint("今天的 369 寫的是一開始那句，明天可以換。") }
}

/** 描字、呼吸、鏡子：三種全螢幕的練習 */
@Composable
private fun Stage(line: String, mode: String, onClose: (Boolean) -> Unit) {
    val ctx = LocalContext.current; val den = LocalDensity.current; var n by remember { mutableIntStateOf(0) }
    Dialog({ onClose(n > 0) }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { BarsTone(mode != "trace"); HoldPopups()
        when (mode) {
            "trace" -> { val done = remember { mutableStateListOf<InkStroke>() }; var live by remember { mutableStateOf<Ink.Live?>(null) }; var tk by remember { mutableIntStateOf(0) }
                Column(Modifier.fillMaxSize().background(Color(0xFFFFFBEF)).statusBarsPadding().navigationBarsPadding().padding(16.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("x", "收起來", { onClose(n > 0) }, size = 48.dp); Text("跟著描", style = MaterialTheme.typography.titleLarge, color = Color(0xFF5B4636), modifier = Modifier.weight(1f).padding(start = 12.dp)); IconCircleButton("undo", "退一筆", { if (done.isNotEmpty()) done.removeAt(done.size - 1); tk++ }, size = 46.dp) }
                    val t = line.filter { it != '\n' }; val per = if (t.length <= 8) 3 else if (t.length <= 20) 4 else 5
                    Canvas(Modifier.weight(1f).fillMaxWidth().pointerInput(Unit) { awaitEachGesture { val d = awaitFirstDown(); val lv = Ink.Live(Pen.FOUNTAIN, "#D86F95", 20f, 0.5f); lv.add(d.position.x, d.position.y, d.uptimeMillis); live = lv; while (true) { val e = awaitPointerEvent(); val c = e.changes.firstOrNull { it.id == d.id } ?: break; lv.add(c.position.x, c.position.y, c.uptimeMillis); c.consume(); tk++; if (!c.pressed) { done += lv.end(c.position.x, c.position.y, "t${done.size}", -1, ""); live = null; Haptics.tick(ctx); break } } } }) {
                        tk; val cell = minOf(size.width / per, size.height / ((t.length + per - 1) / per)); val rows = (t.length + per - 1) / per; val x0 = (size.width - cell * per) / 2; val y0 = (size.height - cell * rows) / 2; val pt = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textSize = cell * 0.82f; color = 0x33B98B63; textAlign = android.graphics.Paint.Align.CENTER }
                        drawIntoCanvas { c -> t.forEachIndexed { i, ch -> val x = x0 + (i % per) * cell; val y = y0 + (i / per) * cell; drawRoundRect(Color(0x22C98F58), Offset(x + 4, y + 4), Size(cell - 8, cell - 8), CornerRadius(18f), style = Stroke(2.5f)); c.nativeCanvas.drawText("$ch", x + cell / 2, y + cell * 0.79f, pt) }; done.forEach { InkPaint.stroke(c.nativeCanvas, it) }; live?.let { InkPaint.stroke(c.nativeCanvas, InkStroke("l", it.pen, it.color, it.raw())) } } }
                    NookButton("描好了", { n++; SoundFx.play(Cue.GLOW); onClose(true) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "check", enabled = done.isNotEmpty()) } }
            "breath" -> { val cut = line.indexOfFirst { it == '，' || it == '、' || it == ',' }.let { if (it in 2 until line.length - 2) it + 1 else line.length / 2 }; val a = line.take(cut); val b = line.drop(cut); val r = remember { Animatable(0.3f) }; var inn by remember { mutableStateOf(true) }
                LaunchedEffect(Unit) { while (true) { inn = true; SoundFx.play(Cue.INHALE, gain = 0.5f); r.animateTo(1f, tween(4000, easing = FastOutSlowInEasing)); delay(900); inn = false; SoundFx.play(Cue.EXHALE, gain = 0.5f); r.animateTo(0.3f, tween(6000, easing = FastOutSlowInEasing)); n++; delay(600) } }
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF2F5E6E), Color(0xFF6FB3A5)))).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { onClose(n > 0) }) { Canvas(Modifier.fillMaxSize()) { val c = center; drawCircle(Color.White, size.width * 0.42f * r.value, c, alpha = 0.16f); drawCircle(Color.White, size.width * 0.32f * r.value, c, alpha = 0.22f); drawCircle(Color(0xFFFFF6DC), size.width * 0.22f * r.value, c, alpha = 0.85f) }; Column(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 70.dp, start = 30.dp, end = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(if (inn) "吸氣" else "吐氣", style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.8f)); Text(if (inn) a else b, style = MaterialTheme.typography.headlineMedium, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp)) }; Text(if (n == 0) "點一下結束" else "$n 次了・點一下結束", color = Color.White.copy(alpha = 0.7f), modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(30.dp)) } }
            else -> Box(Modifier.fillMaxSize().background(Color.Black).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { n++; Haptics.tap(ctx); SoundFx.play(Cue.SOFT); if (n >= 3) onClose(true) }) { Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(34.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(line, style = MaterialTheme.typography.titleLarge, color = Color(0xFFE9D9B8), textAlign = TextAlign.Center); Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { repeat(3) { Box(Modifier.size(14.dp).clip(CircleShape).background(if (it < n) Color(0xFFFFD977) else Color(0xFF4A4550))) } }; Text(if (n == 0) "把手機拿到臉前面，黑色的螢幕就是鏡子。說一次，點一下" else "再說一次", style = MaterialTheme.typography.labelLarge, color = Color(0xFF8E8796), modifier = Modifier.padding(top = 14.dp), textAlign = TextAlign.Center) } }
        }
    }
}

/** 給一句話錄自己的聲音 */
@Composable
internal fun RecordLine(vm: LifaViewModel, a: AffirmationEntity) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val r = vm.recs(AV).firstOrNull { it.refId == a.id }; val rec by VoiceNotes.recording.collectAsStateWithLifecycle(); val playing by VoiceNotes.playing.collectAsStateWithLifecycle(); var me by remember { mutableStateOf(false) }
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { if (it) { me = true; VoiceNotes.start() } }
    IconCircleButton(if (rec && me) "stop" else if (r != null) (if (playing == r.body) "stop" else "play") else "mic", if (rec && me) "錄好了" else if (r != null) "聽我錄的" else "錄我的聲音", { if (rec && me) { me = false; VoiceNotes.stop()?.let { (f, _) -> vm.save(RecordEntity("av_${a.id}", AV, a.text, f, refId = a.id, at = TimeUtil.nowIso())); SoundFx.play(Cue.STAMP) } } else if (rec) Unit else if (r != null) VoiceNotes.toggle(r.body) else if (app.everley.lifaos.audio.Ear.allowed(ctx)) { me = true; VoiceNotes.start() } else ask.launch(android.Manifest.permission.RECORD_AUDIO) }, Modifier.quickHold(a.text, if (r != null) listOf(QuickItem("重錄", "mic") { VoiceNotes.stopPlay(); vm.delete(r) }) else emptyList()), size = 44.dp, background = if (rec && me) p.coral else p.surface)
}
