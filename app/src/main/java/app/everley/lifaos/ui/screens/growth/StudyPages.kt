// File: app/src/main/java/app/everley/lifaos/ui/screens/growth/StudyPages.kt
package app.everley.lifaos.ui.screens.growth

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
import app.everley.lifaos.audio.Speak
import app.everley.lifaos.audio.VoiceNotes
import app.everley.lifaos.data.content.EnglishPack
import app.everley.lifaos.data.repository.practiceSkill
import app.everley.lifaos.net.Online
import app.everley.lifaos.net.Wire
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField

/** 練過一次就記一筆；不計分，只記「做過」 */
private const val DONE = "en_done"
private fun LifaViewModel.did(what: String, id: String, xp: Int) { exec { save(RecordEntity(TimeUtil.newId("ed"), DONE, id, tag = what, at = TimeUtil.nowIso())) }; act("英文", "feather") { practiceSkill("sk_lang", xp) } }

/** 閱讀：分級短文，點哪個字查哪個字 */
@Composable
fun ReadPage(vm: LifaViewModel, tabs: @Composable () -> Unit, first: String = "") {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val known = vm.rows("vocab") { it.vocabCardDao().observeAll() }.count { it.box >= 3 }; val gift = if (app.everley.lifaos.data.repository.Joins.on("words_read")) (known / 10).coerceAtMost(EnglishPack.bonus.size) else EnglishPack.bonus.size; val l = EnglishPack.pack.reads + EnglishPack.bonus.take(gift); val done = vm.recs(DONE).filter { it.tag == "read" }.map { it.title }.toSet(); val cards = vm.rows("vocab") { it.vocabCardDao().observeAll() }.map { it.word.lowercase() }.toSet()
    var i by rememberSaveable { mutableIntStateOf(l.indexOfFirst { it.title == first }) }; val learn = learningWords(vm); var w by remember { mutableStateOf<Pair<String, String>?>(null) }; val r = l.getOrNull(i); val reading by Speak.at.collectAsStateWithLifecycle()
    ScreenList {
        item(key = "tabs") { tabs() }
        if (r == null) {
            item(key = "hint") { Hint("先整篇讀過去，不懂的字先猜，第二次再點開查。有你正在學的字的排在前面。") }
            if (gift < EnglishPack.bonus.size) item(key = "gift") { ListRow("再背熟 ${10 - known % 10} 個字，多一篇新的", subtitle = "背熟了 $known 個字，打開了 $gift／${EnglishPack.bonus.size} 篇", icon = "gift") }
            l.withIndex().sortedByDescending { (_, x) -> (if (x.title in done) -100 else 0) + app.everley.lifaos.data.content.EnglishRoute.shared(x.text, learn).size }.forEach { (k, x) -> item(key = "r$k") { val sh = app.everley.lifaos.data.content.EnglishRoute.shared(x.text, learn); ListRow(x.title, subtitle = "${x.level}・${x.words} 字" + if (sh.isNotEmpty()) "・有 ${sh.take(3).joinToString("、")}" else "・約 ${(x.words / 120 + 1)} 分鐘", icon = if (x.title in done) "check" else "book", iconTint = if (x.title in done) p.leaf else p.ice, onClick = { SoundFx.play(Cue.PAGE); i = k }) } }
        } else {
            item(key = "top") { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "回到清單", { Speak.stop(); i = -1 }, size = 46.dp); Text(r.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.weight(1f).padding(horizontal = 12.dp)); IconCircleButton(if (reading >= 0) "stop" else "sound", "整篇唸給我聽", { if (reading >= 0) Speak.stop() else Speak.read(ctx, sentences(r.text), 0.88f) {} }, size = 46.dp) } }
            item(key = "text") { LifaCard { TagChip(r.level, accent = p.ice); val ss = sentences(r.text); if (reading in ss.indices) Text(ss[reading], style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 10.dp)) else TapText(r.text, Modifier.padding(top = 10.dp), MaterialTheme.typography.bodyLarge.copy(lineHeight = 30.sp), cards) { a, s -> w = a to s } } }
            item(key = "quiz") { Quizzes(r.quiz) { vm.did("read", r.title, 18) } }
        }
    }
    w?.let { (a, s) -> WordSheet(vm, a, s, r?.title.orEmpty()) { w = null } }
}
internal fun sentences(t: String): List<String> = Regex("[^.!?。！？…\\n]+[.!?。！？…]*[\"”’」』)]*\\s*").findAll(t).map { it.value.trim() }.filter { it.isNotEmpty() }.toList()

/** 三選一：選錯會說哪個比較好，沒有分數 */
@Composable
private fun Quizzes(l: List<EnglishPack.Quiz>, onDone: () -> Unit) {
    val p = LifaTheme.colors; val got = remember(l) { mutableStateMapOf<Int, Int>() }; val ctx = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        l.forEachIndexed { i, q -> LifaCard { Text(q.ask, style = MaterialTheme.typography.titleMedium, color = p.ink); remember(q) { q.picks.indices.shuffled() }.forEach { k -> val a = q.picks[k]; val g = got[i]; val on = g == k; val good = g != null && k == q.right
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(if (good) p.mix(p.leaf, 0.4f) else if (on) p.mix(p.coral, 0.25f) else p.surface2).clickable(enabled = g == null) { got[i] = k; if (k == q.right) { SoundFx.play(Cue.CHECK); Haptics.tap(ctx) } else SoundFx.play(Cue.SOFT); if (got.size == l.size) onDone() }.padding(14.dp)) { Text(a, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f)); if (good) LifaIcon("check", "這個", size = 20.dp) } } } }
    }
}

/** 聽力：聽寫（可以調速度），和跟讀（錄自己的聲音比對） */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HearPage(vm: LifaViewModel, tabs: @Composable () -> Unit, first: String = "") {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); val l = EnglishPack.pack.hear; if (l.isEmpty()) return
    var mode by rememberSaveable { mutableStateOf(first.ifBlank { "write" }) }; var model by remember { mutableStateOf<List<Float>>(emptyList()) }; var i by rememberSaveable { mutableIntStateOf((TimeUtil.today().toEpochDay() * 5 % l.size).toInt()) }; var rate by rememberSaveable { mutableFloatStateOf(0.9f) }; var uk by rememberSaveable { mutableStateOf(Speak.uk) }; val s = l[i % l.size]
    var t by rememberSaveable(i, mode) { mutableStateOf("") }; var open by rememberSaveable(i, mode) { mutableStateOf(false) }; val rec by VoiceNotes.recording.collectAsStateWithLifecycle(); var mine by rememberSaveable(i) { mutableStateOf("") }; val playing by VoiceNotes.playing.collectAsStateWithLifecycle(); val wave = remember(i) { mutableStateListOf<Float>() }; var heard by remember(i) { mutableStateOf("") }; var ear by remember { mutableStateOf(false) }
    LaunchedEffect(rec) { if (rec) { wave.clear(); while (true) { wave += VoiceNotes.level(); delay(60) } } }
    fun start() { VoiceNotes.start(); SoundFx.play(Cue.ON) }
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { if (it) start() else LifaMessenger.banner("沒有麥克風權限就不能錄音", "跟讀", "mic") }
    DisposableEffect(Unit) { onDispose { if (VoiceNotes.recording.value) VoiceNotes.cancel(); VoiceNotes.stopPlay(); if (mine.isNotBlank()) runCatching { VoiceNotes.file(mine).delete() } } }
    fun say() = Speak.say(ctx, s, rate, uk) { LifaMessenger.banner("這支手機還沒有英文語音，到系統設定搜尋「文字轉語音」就能下載", "英文", "sound") }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "m") { SegTabs(listOf(ChipOption("write", "聽寫"), ChipOption("shadow", "跟讀")), mode, { mode = it }) }
        item(key = "play") { LifaCard(accent = p.ice) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { IconCircleButton("sound", "播放", { say() }, size = 84.dp, background = p.mix(p.ice, 0.5f)); Text(if (mode == "write") "聽到什麼就寫什麼" else "先聽，再跟著說一次", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 10.dp)) }
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) { Text("速度 %.1f".format(rate), style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.width(76.dp)); RoundSlider(rate, { rate = it }, 0.5f..1.3f, p.ice, "速度", Modifier.weight(1f), step = 0.1f) }
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("英式", uk, { uk = true; Speak.uk = true }); Chip("美式", !uk, { uk = false; Speak.uk = false }); Chip("下一句", false, { i = (i + 1) % l.size; SoundFx.play(Cue.PAGE) }, icon = "chev") }
        } }
        if (mode == "write") item(key = "w") { LifaCard { TeaField(t, { t = it }, "寫在這裡", Modifier.fillMaxWidth(), lines = 2)
            if (!open) NookButton("對答案", { open = true; SoundFx.play(Cue.CHECK); vm.did("hear", s, 8) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "check", enabled = t.isNotBlank())
            else { val c = EnglishPack.compare(s, t); FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) { c.forEach { (w, ok) -> Text(w, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(if (ok) Color.Transparent else p.mix(p.star, 0.55f)).padding(horizontal = 3.dp)) } }; val miss = c.count { !it.second }; Hint(if (miss == 0) "一個字都沒漏！" else "黃色的 $miss 個字再聽一次，通常是連在一起唸、或唸得很輕的字。", Modifier.padding(top = 8.dp)); NookButton("下一句", { i = (i + 1) % l.size }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "chev") } } }
        else item(key = "s") { LifaCard { Text(s, style = MaterialTheme.typography.headlineSmall, color = p.ink)
            LaunchedEffect(s, uk) { model = emptyList(); model = Speak.shape(ctx, s, uk) }
            if (model.isNotEmpty()) { Text("示範", style = MaterialTheme.typography.labelMedium, color = p.ink3, modifier = Modifier.padding(top = 10.dp)); Wave(model, p.ice); Text("你", style = MaterialTheme.typography.labelMedium, color = p.ink3, modifier = Modifier.padding(top = 6.dp)) }
            Canvas(Modifier.fillMaxWidth().height(64.dp).padding(top = 10.dp)) { val n = wave.size.coerceAtLeast(1); val w = (size.width / maxOf(n, 40)); wave.forEachIndexed { k, v -> val h = (size.height * (0.08f + v * 0.9f)); drawRoundRect(p.leaf, Offset(k * w, (size.height - h) / 2), Size(w * 0.66f, h), CornerRadius(w)) } }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton(if (rec) "說完了" else "錄我的聲音", { if (rec) { VoiceNotes.stop()?.let { if (mine.isNotBlank()) VoiceNotes.file(mine).delete(); mine = it.first; vm.did("shadow", s, 10) }; SoundFx.play(Cue.OFF) } else if (app.everley.lifaos.audio.Ear.allowed(ctx)) start() else ask.launch(android.Manifest.permission.RECORD_AUDIO) }, Modifier.weight(1f), kind = if (rec) ButtonKind.SAKURA else ButtonKind.LEAF, icon = if (rec) "stop" else "mic"); if (mine.isNotBlank() && !rec) NookButton(if (playing == mine) "停" else "聽我的", { VoiceNotes.toggle(mine) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "play") }
            if (mine.isNotBlank() && !rec) NookButton("先原句、再我的，連著聽", { co.launch { say(); delay((s.length * 75 / rate).toLong() + 900); VoiceNotes.stopPlay(); VoiceNotes.toggle(mine) } }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "ear")
            if (app.everley.lifaos.audio.Ear.smart(ctx)) { NookButton(if (ear) "在聽……" else "讓手機聽聽看我說了什麼", { if (!ear) { if (app.everley.lifaos.audio.Ear.allowed(ctx)) co.launch { ear = true; heard = app.everley.lifaos.audio.Ear.listen(ctx).orEmpty(); ear = false } else ask.launch(android.Manifest.permission.RECORD_AUDIO) } }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "ear"); if (heard.isNotBlank()) FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) { EnglishPack.compare(s, heard).forEach { (w, ok) -> Text(w, style = MaterialTheme.typography.titleMedium, color = if (ok) p.inkOf(p.leaf) else p.ink3) } } }
            Hint("跟讀的重點是節奏：重的字拉長，輕的字滑過去。唸錯了就算練過了。", Modifier.padding(top = 8.dp)) } }
    }
}

/** 一條聲音的形狀：高的是重音，平的是停頓 */
@Composable
private fun Wave(l: List<Float>, c: Color) = Canvas(Modifier.fillMaxWidth().height(56.dp).padding(top = 4.dp)) { val w = size.width / l.size.coerceAtLeast(1); l.forEachIndexed { k, v -> val h = size.height * (0.06f + v * 0.92f); drawRoundRect(c, Offset(k * w, (size.height - h) / 2), Size(w * 0.66f, h), CornerRadius(w)) } }

/** 口說：一分鐘。只有題目和時間，說完聽一次自己的 */
@Composable
fun SpeakPage(vm: LifaViewModel, tabs: @Composable () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val l = EnglishPack.pack.talk; if (l.isEmpty()) return; var i by rememberSaveable { mutableIntStateOf((TimeUtil.today().toEpochDay() % l.size).toInt()) }; val rec by VoiceNotes.recording.collectAsStateWithLifecycle(); val playing by VoiceNotes.playing.collectAsStateWithLifecycle(); var ms by remember { mutableLongStateOf(0L) }
    val old = vm.recs("en_talk").sortedByDescending { it.at }
    fun stop() { VoiceNotes.stop()?.let { (f, s) -> vm.save(RecordEntity(TimeUtil.newId("et"), "en_talk", l[i], f, num = s.toDouble(), at = TimeUtil.nowIso())); vm.did("talk", l[i], 20) }; SoundFx.play(Cue.STAMP) }
    LaunchedEffect(rec) { while (rec) { ms = VoiceNotes.elapsedMs(); if (ms > 60_000) { stop(); break }; delay(100) }; ms = 0 }
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { if (it) VoiceNotes.start() }
    DisposableEffect(Unit) { onDispose { if (VoiceNotes.recording.value) VoiceNotes.cancel(); VoiceNotes.stopPlay() } }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "q") { LifaCard(accent = p.sakura) { Text("一分鐘，說這個", style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(l[i], style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(vertical = 10.dp)); LifaProgressBar(ms / 60_000f, color = p.sakura)
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton(if (rec) "說到這裡（${ms / 1000}）" else "開始說", { if (rec) stop() else if (app.everley.lifaos.audio.Ear.allowed(ctx)) { VoiceNotes.start(); SoundFx.play(Cue.ON) } else ask.launch(android.Manifest.permission.RECORD_AUDIO) }, Modifier.weight(1.5f), kind = if (rec) ButtonKind.SAKURA else ButtonKind.LEAF, icon = if (rec) "stop" else "mic", big = true); NookButton("換一題", { i = (i + 1 + (0 until l.size - 1).random()) % l.size }, Modifier.weight(1f), kind = ButtonKind.SOFT, enabled = !rec) }
            Hint("卡住的時候用這幾句撐一下：Let me think…／What I mean is…／How do you put it…", Modifier.padding(top = 10.dp)) } }
        if (old.isNotEmpty()) item(key = "h") { SectionHeader("以前說過的") }
        old.take(30).forEach { r -> item(key = r.id) { ListRow(r.title, subtitle = "${TimeUtil.friendly(r.at)}・${r.num.toInt()} 秒", icon = if (playing == r.body) "stop" else "play", onClick = { VoiceNotes.toggle(r.body) }, menu = listOf(QuickItem("刪掉", "trash") { vm.delete(r) })) } }
    }
}

/** 寫作：題目＋檢查清單。不打分數，自己勾 */
@Composable
fun WritePage(vm: LifaViewModel, tabs: @Composable () -> Unit, first: String = "") {
    val p = LifaTheme.colors; val l = EnglishPack.pack.write; var i by rememberSaveable { mutableIntStateOf(l.indexOfFirst { it.title == first }) }; val x = l.getOrNull(i); val old = vm.recs("en_write").sortedByDescending { it.at }; var show by remember { mutableStateOf<RecordEntity?>(null) }; val ctx = LocalContext.current
    ScreenList {
        item(key = "tabs") { tabs() }
        if (x == null) { l.forEachIndexed { k, w -> item(key = "w$k") { ListRow(w.title, subtitle = w.ask, icon = "feather", onClick = { SoundFx.play(Cue.PAGE); i = k }) } }; if (old.isNotEmpty()) item(key = "oh") { SectionHeader("寫過的") }; old.forEach { r -> item(key = r.id) { ListRow(r.title, subtitle = r.body.take(60), icon = "scroll", onClick = { show = r }) } } }
        else item(key = "write") { var t by rememberDraft("enw:${x.title}"); val on = remember(x.title) { mutableStateListOf<Int>() }; val n = Regex("[A-Za-z']+").findAll(t).count()
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "回到題目", { i = -1 }, size = 46.dp); Text(x.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(start = 12.dp)) }
                LifaCard(accent = p.star) { Text(x.ask, style = MaterialTheme.typography.titleMedium, color = p.ink) }; TeaField(t, { t = it }, "Start here…", Modifier.fillMaxWidth(), lines = 9); Hint("$n 個字。B2 考試通常是 140 到 190 個。")
                LifaCard { Text("交出去之前看一遍", style = MaterialTheme.typography.titleMedium, color = p.ink); (x.checks + listOf("Third person -s", "Articles: a / an / the", "Tenses match")).forEachIndexed { k, c -> ToggleRow(c, k in on, { if (it) on += k else on -= k }) }; val fx = remember(t) { if (n < 8) emptyList() else app.everley.lifaos.data.content.EnglishRoute.check(t) + app.everley.lifaos.data.content.EnglishRoute.plain(t) }; FixList(fx) }
                NookButton("收好", { vm.save(RecordEntity(TimeUtil.newId("ew"), "en_write", x.title, t.trim(), at = TimeUtil.nowIso()), x.title); Drafts.clear("enw:${x.title}"); vm.did("write", x.title, 25); i = -1 }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "check", enabled = t.isNotBlank()) } }
    }
    show?.let { r -> CrudSheet(r.title, listOf(FieldSpec.Text("b", TimeUtil.friendly(r.at), multiline = true)), mapOf("b" to r.body), { show = null }, { v -> vm.save(r.copy(body = v.str("b"))); null }, icon = "scroll", isNew = false, onDelete = { vm.delete(r) }) }
}
/** 文法：C1 會用到的句型，一個規則、兩個例子、三題 */
@Composable
fun RulePage(vm: LifaViewModel, tabs: @Composable () -> Unit) {
    val p = LifaTheme.colors; val l = EnglishPack.pack.rules; var i by rememberSaveable { mutableIntStateOf(-1) }; val r = l.getOrNull(i); val done = vm.recs(DONE).filter { it.tag == "rule" }.map { it.title }.toSet()
    ScreenList { item(key = "tabs") { tabs() }
        if (r == null) l.forEachIndexed { k, x -> item(key = "g$k") { ListRow(x.title, subtitle = x.lines.first(), icon = if (x.title in done) "check" else "abc".let { "book" }, iconTint = if (x.title in done) p.leaf else p.ice, onClick = { SoundFx.play(Cue.PAGE); i = k }) } }
        else { item(key = "t") { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "回到清單", { i = -1 }, size = 46.dp); Text(r.title, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(start = 12.dp)) } }
            item(key = "n") { LifaCard(accent = p.star) { Text(r.note, style = MaterialTheme.typography.bodyLarge, color = p.ink); r.lines.forEach { Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { Text(it, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); SayButton(it, 38.dp) } } } }
            item(key = "q") { Quizzes(r.quiz) { vm.did("rule", r.title, 12) } } } }
}

/** 對話：她說一句，你選一句，看看哪一種說法最像真人會說的 */
@Composable
fun ScenePage(vm: LifaViewModel, onBack: () -> Unit, id: Int) {
    val p = LifaTheme.colors; val s = EnglishPack.pack.scenes.getOrNull(id) ?: return; var at by rememberSaveable { mutableIntStateOf(0) }; val said = remember { mutableStateMapOf<Int, Int>() }; androidx.activity.compose.BackHandler { onBack() }
    ScreenList {
        item(key = "t") { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "回到情境", onBack, size = 46.dp); Column(Modifier.padding(start = 12.dp)) { Text(s.title, style = MaterialTheme.typography.headlineSmall, color = p.ink); Text(s.about, style = MaterialTheme.typography.bodySmall, color = p.ink2) } } }
        s.turns.take(at + 1).forEachIndexed { k, t -> item(key = "s$k") { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Text(t.her, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f, false).clip(RoundedCornerShape(6.dp, 24.dp, 24.dp, 24.dp)).background(p.surface).padding(14.dp)); Spacer(Modifier.width(8.dp)); SayButton(t.her, 40.dp) }
            val g = said[k]
            if (g == null) remember(k) { t.picks.indices.shuffled() }.forEach { i -> val x = t.picks[i]; NookButton(x.text, { said[k] = i; SoundFx.play(if (i == 0) Cue.CHECK else Cue.MSG_OUT); if (k == at) { if (at < s.turns.size - 1) at++ else vm.did("scene", s.title, 15) } }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT) }
            else { val x = t.picks[g]; Text(x.text, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.align(Alignment.End).clip(RoundedCornerShape(24.dp, 6.dp, 24.dp, 24.dp)).background(p.mix(p.leaf, 0.35f)).padding(14.dp)); Hint(x.note); if (g != 0) Hint("最自然的說法：${t.picks[0].text}") }
        } } }
        if (said.size == s.turns.size) item(key = "end") { LifaCard(accent = p.leaf) { Text("聊完了", style = MaterialTheme.typography.titleLarge, color = p.ink); NookButton("再聊一次", { said.clear(); at = 0 }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "refresh") } }
    }
}
