// File: app/src/main/java/app/everley/lifaos/ui/screens/tulpa/TulpaScreen.kt
package app.everley.lifaos.ui.screens.tulpa

import app.everley.lifaos.data.repository.HerRec
import app.everley.lifaos.ui.screens.daily.recs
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
import app.everley.lifaos.data.preferences.NoiseKind
import app.everley.lifaos.data.content.Bond
import app.everley.lifaos.data.content.BondBook
import app.everley.lifaos.data.repository.Brain
import app.everley.lifaos.data.repository.HerClock
import app.everley.lifaos.data.repository.logForcing
import app.everley.lifaos.ui.screens.safe.SealedNote
import app.everley.lifaos.ui.screens.safe.sealedNow
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import java.time.LocalDate
import java.time.LocalDateTime

/** 她的回應：你感覺到的，和 App 寫的台詞分開放 */
internal const val REPLY = "tulpa_reply"
private const val SHOW = "tulpa_show"

/** 陪伴：她、練習、仙境、回憶。沒有分數，只有一起做過的事。 */
@Composable
fun TulpaScreen(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors; val tulpas = vm.rows("tulpas") { it.tulpaDao().observeAll() }; val sessions = vm.rows("forcing") { it.forcingSessionDao().observeAll() }; val duo = vm.rows("duo") { it.duoJournalDao().observeAll() }; val sealed = sealedNow(vm); val cards = vm.rows("wonderland") { it.wonderlandCardDao().observeAll() }; val said = vm.recs(REPLY).sortedByDescending { it.at }
    var sel by rememberSaveable { mutableStateOf("") }; var tab by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.ifBlank { "her" }) }; var edit by remember { mutableStateOf<TulpaEntity?>(null) }; var card by remember { mutableStateOf<WonderlandCardEntity?>(null) }; var play by remember { mutableStateOf<Bond?>(null) }; var place by remember { mutableStateOf("") }
    val t = tulpas.firstOrNull { it.id == sel } ?: tulpas.firstOrNull { RainneDay.isRainne(it.name) } ?: tulpas.firstOrNull()
    val b = play; if (b != null && t != null) { BondStage(vm, t, b, place) { play = null; place = "" }; }
    ScreenList {
        if (t == null) { item { EmptyState("還沒有夥伴。新增一位一起生活的朋友吧。", icon = "companion", action = { NookButton("新增夥伴", { edit = TulpaEntity(id = TimeUtil.newId("tp"), name = "", birthDate = TimeUtil.todayKey()) }, icon = "plus") }) }; return@ScreenList }
        if (tulpas.size > 1) item(key = "who") { ChoiceChipRow(tulpas.map { ChipOption(it.id, it.name, "companion") }, t.id, { sel = it }) }
        item(key = "tabs") { SegTabs(listOf(ChipOption("her", if (t.call.length <= 4) t.call else "她", "fan"), ChipOption("do", "練習", "leaf"), ChipOption("land", "仙境", "door"), ChipOption("past", "回憶", "book")), tab, { tab = it }) }
        val c = hexColor(t.colorHex); val mine = sessions.filter { it.tulpaId == t.id }.sortedByDescending { it.at }
        when (tab) {
            "do" -> {
                item(key = "pick") { val brain by Brain.now.collectAsStateWithLifecycle(); val x = remember(mine.size, brain) { BondBook.pick(brain.load, java.time.LocalTime.now().hour, mine.take(4).map { it.mode }.toSet()) }
                    LifaCard(accent = c) { Text("今天可以做這個", style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(x.name, style = MaterialTheme.typography.headlineSmall, color = p.ink); Text(x.about, style = MaterialTheme.typography.bodyMedium, color = p.ink2); if (brain.load == 0) Hint("今天的電比較少，挑了最短的。深的練習改天再做。", Modifier.padding(top = 4.dp)); NookButton("開始", { play = x; SoundFx.play(Cue.OPEN) }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "play", big = true) } }
                item(key = "free") { FreeTime(vm, t, mine) }
                BondBook.all.forEach { x -> item(key = "b_${x.id}") { val n = mine.count { it.mode == x.id }; LifaCard(onClick = { play = x; SoundFx.play(Cue.OPEN) }) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(50.dp).clip(RoundedCornerShape(18.dp)).background(p.mix(c, 0.3f)), contentAlignment = Alignment.Center) { LifaIcon(x.icon, null, size = 30.dp) }; Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(x.name, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(x.about, style = MaterialTheme.typography.bodySmall, color = p.ink2) }; Column(horizontalAlignment = Alignment.End) { if (x.deep) TagChip("深", accent = p.indigo); if (n > 0) Text("做過 $n 次", style = MaterialTheme.typography.labelSmall, color = p.ink3) } } } } }
            }
            "land" -> {
                item(key = "lh") { AddHeader("仙境 ${cards.size}", { card = WonderlandCardEntity(id = TimeUtil.newId("wl"), title = "") }, "加一個地方") }
                if (cards.isEmpty()) item(key = "ln") { EmptyState("你們會在哪裡見面？先寫一扇門就好。", icon = "door") }
                cards.forEach { w -> item(key = w.id) { val pic = vm.recs("wl_pic").firstOrNull { it.refId == w.id }?.images?.firstOrNull(); LifaCard(accent = hexColor(w.colorHex), onClick = { card = w }) { pic?.let { Pic(it, Modifier.fillMaxWidth().aspectRatio(1.9f).clip(RoundedCornerShape(22.dp)), edge = 820, description = w.title); Spacer(Modifier.height(10.dp)) }; Text(w.title, style = MaterialTheme.typography.titleLarge, color = p.ink); if (w.description.isNotBlank()) Text(w.description, style = MaterialTheme.typography.bodyMedium, color = p.ink2); if (w.senses.isNotEmpty()) FlowTags(w.senses); NookButton("走進去", { place = w.id; play = BondBook.all.first { it.id == "room" }; SoundFx.play(Cue.DOOR) }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.INDIGO, icon = "door") } } }
            }
            "past" -> {
                if (sealed) { item(key = "seal") { SealedNote(vm, "回憶鎖著") }; return@ScreenList }
                item(key = "say") { ReplyBox(vm, t) }
                item(key = "duo") { DuoBox(vm, t, duo.filter { it.tulpaId == t.id }) }
                // 時間軸：她說過的、一起練習的、雙人日記
                class Ev(val at: String, val icon: String, val head: String, val body: String, val hers: Boolean, val rec: RecordEntity? = null)
                val l = (said.map { Ev(it.at, "companion", BondBook.CLEAR.firstOrNull { x -> x.first == it.tag }?.second ?: "她說", it.body.ifBlank { it.title }, true, it) } + mine.map { s -> Ev(s.at, BondBook.all.firstOrNull { it.id == s.mode }?.icon ?: "timer", "${BondBook.all.firstOrNull { it.id == s.mode }?.name ?: "一起待著"}・${s.minutes} 分鐘", s.note, false) }).sortedByDescending { it.at }
                if (l.isNotEmpty()) item(key = "lh") { SectionHeader("一起走過的") }
                l.take(80).groupBy { it.at.take(10) }.forEach { (d, x) -> item(key = "d_$d") { LifaCard { Text(d.replace("-", "/"), style = MaterialTheme.typography.labelMedium, color = p.ink3); x.forEach { e -> Row(Modifier.fillMaxWidth().padding(top = 8.dp)) { LifaIcon(e.icon, null, size = 22.dp); Column(Modifier.padding(start = 10.dp).weight(1f).then(if (e.hers) Modifier.clip(RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp)).background(p.mix(c, 0.22f)).padding(horizontal = 12.dp, vertical = 8.dp) else Modifier)) { Text(e.head, style = MaterialTheme.typography.labelLarge, color = p.ink2); if (e.body.isNotBlank()) Text(e.body, style = MaterialTheme.typography.bodyLarge, color = p.ink) }; e.rec?.let { r -> LifaIcon("x", "拿掉這一則", Modifier.clip(CircleShape).clickable { vm.delete(r) }.padding(8.dp), size = 12.dp, tint = p.ink3) } } } } } }
            }
            else -> {
                item(key = "face") { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(36.dp)).background(Brush.verticalGradient(listOf(p.mix(c, 0.5f), p.mix(c, 0.14f)))).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth()) { Spacer(Modifier.weight(1f)); IconCircleButton("edit", "編輯${t.call}", { edit = t }, size = 44.dp) }
                    Portrait(t.imageUri, Modifier, size = 150.dp, background = p.surface) { if (RainneDay.isRainne(t.name)) LifaIcon("fan", null, size = 92.dp) else LifaIcon("companion", null, size = 70.dp) }
                    Text(t.name, style = MaterialTheme.typography.headlineMedium, color = p.ink, modifier = Modifier.padding(top = 10.dp)); runCatching { LocalDate.parse(t.birthDate) }.getOrNull()?.let { Text("相遇的第 ${TimeUtil.daysBetween(it, TimeUtil.today()) + 1} 天", style = MaterialTheme.typography.bodyMedium, color = p.ink2) } } }
                if (RainneDay.isRainne(t.name)) item(key = "now") { HerNowCard(scope, t) }
                item(key = "did") { Together(vm, scope, t, mine, said) }
                item(key = "show") { ShowBox(vm, t) }
                val about = listOf("外貌" to t.appearance, "個性" to t.personality, "聲音" to t.voice, "喜歡" to t.likes, "關於" to t.note).filter { it.second.isNotBlank() }; if (about.isNotEmpty()) item(key = "about") { LifaCard { about.forEach { (k, v) -> Text(k, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 6.dp)); Text(v, style = MaterialTheme.typography.bodyLarge, color = p.ink) } } }
            }
        }
    }
    edit?.let { base -> val new = tulpas.none { it.id == base.id }
        CrudSheet(if (new) "新增夥伴" else "編輯夥伴", listOf(FieldSpec.Picture("imageUri", "立繪"), FieldSpec.Text("name", "名字", required = true), FieldSpec.Text("appearance", "外貌", multiline = true), FieldSpec.Text("personality", "個性", multiline = true), FieldSpec.Text("voice", "聲音"), FieldSpec.Text("likes", "喜歡的東西"), FieldSpec.ColorPick("colorHex", "代表色"), FieldSpec.Date("birthDate", "相遇的日子"), FieldSpec.Text("note", "關於", multiline = true)),
            mapOf("imageUri" to base.imageUri, "name" to base.name, "appearance" to base.appearance, "personality" to base.personality, "voice" to base.voice, "likes" to base.likes, "colorHex" to base.colorHex, "birthDate" to base.birthDate, "note" to base.note), { edit = null }, { v -> vm.save(base.copy(imageUri = v.str("imageUri"), name = v.str("name").trim(), appearance = v.str("appearance"), personality = v.str("personality"), voice = v.str("voice"), likes = v.str("likes"), colorHex = v.str("colorHex").ifBlank { base.colorHex }, birthDate = v.str("birthDate"), note = v.str("note")), v.str("name").trim()); null }, icon = "companion", isNew = new, note = if (new) "" else "放下夥伴會一併清掉練習紀錄。", onDelete = if (new) null else ({ vm.delete(base) })) }
    card?.let { base -> val new = cards.none { it.id == base.id }; val pic = vm.recs("wl_pic").firstOrNull { it.refId == base.id }
        CrudSheet(if (new) "仙境的一個地方" else base.title, listOf(FieldSpec.Picture("img", "畫面", round = false), FieldSpec.Text("title", "這裡叫什麼", required = true), FieldSpec.Text("description", "是什麼樣子", multiline = true), FieldSpec.Lines("senses", "感覺得到的", "聞到、聽到、摸到的，一行一個"), FieldSpec.ColorPick("colorHex", "顏色")), mapOf("img" to pic?.images?.firstOrNull().orEmpty(), "title" to base.title, "description" to base.description, "senses" to base.senses, "colorHex" to base.colorHex), { card = null },
            { v -> vm.save(base.copy(title = v.str("title").trim(), description = v.str("description"), senses = v.list("senses"), colorHex = v.str("colorHex").ifBlank { base.colorHex }), v.str("title").trim()); val im = v.str("img"); if (im.isNotBlank()) vm.save(RecordEntity("wlp_${base.id}", "wl_pic", base.title, images = listOf(im), refId = base.id)) else pic?.let { vm.delete(it) }; null }, icon = "door", isNew = new, onDelete = if (new) null else ({ vm.delete(base) })) }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowTags(l: List<String>) = FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { l.forEach { TagChip(it) } }

/** 她現在在做什麼：和茶話、來電看的是同一份作息，不會兩邊說的不一樣 */
@Composable
private fun HerNowCard(scope: AppScope, t: TulpaEntity) {
    val p = LifaTheme.colors; val dates = scope.vm.recs(HerRec.DATE); val now = remember(dates) { HerClock.at(LocalDateTime.now(), dates) }; val c = hexColor(t.colorHex)
    LifaCard(accent = c, onClick = { scope.open("tea/chat") }) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(54.dp).clip(RoundedCornerShape(20.dp)).background(p.mix(c, 0.3f)), contentAlignment = Alignment.Center) { LifaIcon(now.act.icon, null, size = 34.dp) }; Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(if (now.asleep) "睡著了" else now.act.name, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(now.line, style = MaterialTheme.typography.bodyMedium, color = p.ink2); Text("到 %02d:%02d 左右".format(now.until.hour, now.until.minute), style = MaterialTheme.typography.labelMedium, color = p.ink3) }; LifaIcon("chat", "去聊天", size = 24.dp, tint = p.ink3) } }
}

/** 一起做過的事：數得出來的小事，不是分數 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Together(vm: LifaViewModel, scope: AppScope, t: TulpaEntity, mine: List<ForcingSessionEntity>, said: List<RecordEntity>) {
    val p = LifaTheme.colors; val dates = vm.recs(HerRec.DATE).count { it.state == "done" }; val tarot = vm.recs("tarot_read").count { it.d("her").isNotBlank() }; val tales = vm.recs(app.everley.lifaos.ui.screens.dice.DiceRec.CAMP).count { it.title.startsWith("霖蘅說的") }; val letters = vm.recs("tulpa_show").count { it.state == "seen" }
    LifaCard { Text("一起做過的事", style = MaterialTheme.typography.titleMedium, color = p.ink); val min = mine.sumOf { it.minutes }
        FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { listOf(Triple("leaf", if (min >= 60) "一起待了 ${min / 60} 小時 ${min % 60} 分" else "一起待了 $min 分鐘", min), Triple("companion", "記下 ${said.size} 次回應", said.size), Triple("teacup", "赴約 $dates 次", dates), Triple("cards", "一起抽牌 $tarot 次", tarot), Triple("scroll", "聽了 $tales 個故事", tales), Triple("image", "給她看過 $letters 樣", letters)).filter { it.third > 0 }.forEach { (ic, n, _) -> TagChip(n, icon = ic, accent = hexColor(t.colorHex)) } }
        if (mine.isEmpty() && said.isEmpty()) Hint("從「坐下來」三分鐘開始就很好。") }
}

/** 給她看：想到「要給她看」的先放著，坐下來的時候一樣一樣拿出來 */
@Composable
private fun ShowBox(vm: LifaViewModel, t: TulpaEntity) {
    val p = LifaTheme.colors; val l = vm.recs(SHOW).filter { it.state.isBlank() }.sortedByDescending { it.at }; var add by remember { mutableStateOf(false) }; var see by remember { mutableStateOf<RecordEntity?>(null) }
    LifaCard { Row(verticalAlignment = Alignment.CenterVertically) { Text("要給她看的 ${l.size}", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); NookButton("放一樣", { add = true }, kind = ButtonKind.SOFT, icon = "plus", small = true) }; if (l.isEmpty()) Hint("路上的貓、今天的雲、畫到一半的圖。先放著，坐下來再一起看。")
        l.take(6).forEach { r -> Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(p.surface2).clickable { see = r; SoundFx.play(Cue.PAGE) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) { if (r.images.isNotEmpty()) Pic(r.images.first(), Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)), edge = 200) else LifaIcon("quote", null, size = 26.dp); Text(r.title.ifBlank { "一張圖" }, style = MaterialTheme.typography.bodyMedium, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp)); LifaIcon("chev", null, size = 16.dp, tint = p.ink3) } } }
    if (add) CrudSheet("給${t.call}看", listOf(FieldSpec.Picture("img", "圖", round = false), FieldSpec.Text("t", "是什麼", multiline = true)), mapOf("img" to "", "t" to ""), { add = false }, { v -> if (v.str("t").isBlank() && v.str("img").isBlank()) "放一張圖或寫一句" else { vm.save(RecordEntity(TimeUtil.newId("ts"), SHOW, v.str("t").trim(), images = listOf(v.str("img")).filter { it.isNotBlank() }, at = TimeUtil.nowIso())); null } }, icon = "image")
    see?.let { r -> TeaSheet({ see = null }) { Text("一起看", style = MaterialTheme.typography.titleLarge, color = p.ink); r.images.firstOrNull()?.let { Pic(it, Modifier.fillMaxWidth().padding(top = 12.dp).height(300.dp).clip(RoundedCornerShape(26.dp)), edge = 1200, contentScale = ContentScale.Fit) }; if (r.title.isNotBlank()) Text(r.title, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 12.dp)); Hint("看一會兒，留個空位給她。", Modifier.padding(top = 8.dp)); Heard("她的反應", { see = null }) { k, s -> vm.exec { save(r.copy(state = "seen", until = TimeUtil.nowIso())); save(RecordEntity(TimeUtil.newId("tu"), REPLY, "看了「${r.title.take(16).ifBlank { "一張圖" }}」", s.ifBlank { "看了「${r.title.take(16).ifBlank { "一張圖" }}」" }, tag = k, at = TimeUtil.nowIso())) }; see = null } } }
}

/** 有多清楚＋她說了什麼。沒有感覺也是一種紀錄。 */
@Composable
internal fun Heard(ask: String, onSkip: () -> Unit, onDone: (String, String) -> Unit) {
    val p = LifaTheme.colors; var k by remember { mutableStateOf("") }; var s by remember { mutableStateOf("") }
    Text(ask, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 14.dp)); Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { BondBook.CLEAR.forEach { (id, n) -> Box(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (k == id) p.sel else p.surface2).clickable { k = id; SoundFx.play(Cue.PICK) }.padding(vertical = 12.dp, horizontal = 2.dp), contentAlignment = Alignment.Center) { Text(n, style = MaterialTheme.typography.labelLarge, color = p.ink, textAlign = TextAlign.Center, maxLines = 1) } } }
    TeaField(s, { s = it }, "一個字、一個畫面、一種心情，都可以", Modifier.fillMaxWidth().padding(top = 10.dp), lines = 2); Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("不記了", onSkip, Modifier.weight(1f), kind = ButtonKind.GHOST); NookButton("記下來", { onDone(k.ifBlank { "maybe" }, s.trim()); SoundFx.play(Cue.PENCIL) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check", enabled = k.isNotBlank() || s.isNotBlank()) }
}
@Composable
private fun ReplyBox(vm: LifaViewModel, t: TulpaEntity) { val p = LifaTheme.colors; var n by remember { mutableIntStateOf(0) }; LifaCard(accent = hexColor(t.colorHex)) { key(n) { Heard("${t.call}剛剛說了什麼？", { n++ }) { k, s -> vm.save(RecordEntity(TimeUtil.newId("tu"), REPLY, "她說：${s.take(24)}", s, tag = k, at = TimeUtil.nowIso())); n++ } }; Text("茶話裡的台詞是 App 寫的；這裡只放你自己感覺到的。", style = MaterialTheme.typography.labelMedium, color = p.ink3, modifier = Modifier.padding(top = 8.dp)) } }

@Composable
private fun DuoBox(vm: LifaViewModel, t: TulpaEntity, lines: List<DuoJournalEntity>) {
    val p = LifaTheme.colors; var text by rememberDraft("tulpa:duo"); var who by rememberSaveable { mutableStateOf("me") }; var all by rememberSaveable { mutableStateOf(false) }
    LifaCard { Text("兩個人的日記", style = MaterialTheme.typography.titleMedium, color = p.ink); val l = lines.sortedBy { it.at }.takeLast(if (all) 200 else 8); if (lines.size > 8) NookButton(if (all) "只看最近的" else "看全部 ${lines.size} 則", { all = !all }, kind = ButtonKind.GHOST, small = true)
        l.forEach { d -> val me = d.author == "me"; Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = if (me) Arrangement.End else Arrangement.Start) { Column(Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(topStart = if (me) 20.dp else 5.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = if (me) 5.dp else 20.dp)).background(if (me) p.mix(p.mint, 0.3f) else p.mix(hexColor(t.colorHex), 0.3f)).padding(horizontal = 13.dp, vertical = 9.dp)) { Text(d.text, style = MaterialTheme.typography.bodyLarge, color = p.ink); Text(TimeUtil.friendly(d.at), style = MaterialTheme.typography.labelSmall, color = p.ink3) } } }
        SegTabs(listOf(ChipOption("me", "我寫"), ChipOption("tulpa", "${t.call}寫")), who, { who = it }, Modifier.padding(top = 12.dp)); TeaField(text, { text = it }, if (who == "me") "想跟她說的" else "讓她來寫，手自己動", Modifier.fillMaxWidth().padding(top = 8.dp), lines = 2)
        NookButton("寫上去", { val now = TimeUtil.nowIso(); vm.save(DuoJournalEntity(id = TimeUtil.newId("dj"), tulpaId = t.id, author = who, text = text.trim(), at = now, updatedAt = now)); text = ""; SoundFx.play(Cue.PENCIL) }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "feather", enabled = text.isNotBlank()) }
}

/** 沒有步驟的陪伴：開始、結束，或直接補記 */
@Composable
private fun FreeTime(vm: LifaViewModel, t: TulpaEntity, mine: List<ForcingSessionEntity>) {
    val p = LifaTheme.colors; var from by rememberSaveable { mutableLongStateOf(0L) }; val now = rememberNow(from > 0, 1000); var add by remember { mutableStateOf(false) }
    LifaCard { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(if (from > 0) "一起待了 ${TimeUtil.mmss(now - from)}" else "只是待在一起", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(if (from > 0) "做別的事也可以，她在旁邊。" else mine.firstOrNull()?.let { "上一次是${TimeUtil.friendly(it.at)}" } ?: "畫圖、洗碗、發呆，都可以有她。") }
        if (from > 0) NookButton("到這裡", { val m = (((System.currentTimeMillis() - from) / 60_000L).toInt()).coerceIn(1, 600); from = 0; vm.act("和${t.call}待了 $m 分鐘", "companion") { logForcing(t.id, "passive", m, "") } }, kind = ButtonKind.LEAF, small = true) else NookButton("開始", { from = System.currentTimeMillis(); SoundFx.play(Cue.TEA) }, kind = ButtonKind.SOFT, small = true) }; if (from == 0L) NookButton("補記一次", { add = true }, Modifier.padding(top = 6.dp), kind = ButtonKind.GHOST, small = true) }
    if (add) CrudSheet("補記一次", listOf(FieldSpec.Number("m", "幾分鐘", min = 1.0, max = 600.0), FieldSpec.Text("n", "做了什麼", multiline = true)), mapOf("m" to 10.0, "n" to ""), { add = false }, { v -> val m = v.int("m").coerceAtLeast(1); val n = v.str("n"); vm.act("和${t.call}待了 $m 分鐘", "companion") { logForcing(t.id, "passive", m, n) }; null }, icon = "companion")
}
