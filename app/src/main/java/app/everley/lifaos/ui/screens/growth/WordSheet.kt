// File: app/src/main/java/app/everley/lifaos/ui/screens/growth/WordSheet.kt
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
import app.everley.lifaos.audio.WordVoice
import kotlinx.coroutines.withContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.data.content.EnglishPack
import app.everley.lifaos.net.*
import app.everley.lifaos.ui.screens.tea.TeaSheet

/** 點一個字就會打開的字典。離線的先出現，網路上的英英解釋和真人發音再補上。中文也能查英文。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordSheet(vm: LifaViewModel, word: String, line: String = "", from: String = "", /** 書:章:位置，之後可以跳回去 */ src: String = "", onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; var past by remember { mutableStateOf<List<String>>(emptyList()) }
    var w by remember(word) { mutableStateOf(word.trim().trim('.', ',', '"', '“', '”', '!', '?', ';', ':', '(', ')')) }; var i by remember { mutableStateOf<WordInfo?>(null) }; var busy by remember { mutableStateOf(true) }; var typing by remember { mutableStateOf(word.isBlank()) }; var q by remember { mutableStateOf("") }; var hist by remember { mutableStateOf(false) }
    val cards = vm.rows("vocab") { it.vocabCardDao().observeAll() }; val have = cards.any { it.word.equals(i?.word ?: w, true) }; val own = EnglishPack.pack.words.firstOrNull { it.word == (i?.word ?: w).lowercase() }; val han = w.isNotBlank() && !WordLook.english(w); val logs = vm.recs(LOOKED); val log = logs.firstOrNull { it.id == "wl_" + (i?.word ?: w).lowercase() }
    fun jump(t: String) { if (t.isBlank()) return; past = past + w; w = t; typing = false; hist = false }
    LaunchedEffect(w) { if (w.isBlank() || han) { busy = false; i = null; return@LaunchedEffect }; busy = true; i = Dict.quick(ctx, w); if (i != null) busy = false; Dict.look(ctx, w)?.let { i = it }; busy = false; i?.let { x -> vm.exec { looked(x.word, x.zh, line, from) } } }
    val fail = { LifaMessenger.banner("這支手機還沒有英文語音，到系統設定搜尋「文字轉語音」就能下載", "英文", "sound") }
    TeaSheet({ if (hist) hist = false else onClose() }) { Column(Modifier.verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (past.any { it.isNotBlank() }) IconCircleButton("back", "上一個字", { w = past.last(); past = past.dropLast(1); typing = false }, size = 38.dp, background = p.surface2); Spacer(Modifier.weight(1f))
            Chip("查過的", hist, { hist = !hist; typing = false }, icon = "clock"); Chip("打字查", typing, { typing = !typing; hist = false }, icon = "search")
        }
        if (hist) { LookedList(logs, cards.map { it.word.lowercase() }.toSet()) { jump(it) }; return@Column }
        if (typing) { val hints by produceState<List<Pair<String, String>>>(emptyList(), q) { delay(120); value = withContext(kotlinx.coroutines.Dispatchers.Default) { if (q.isBlank()) emptyList() else if (WordLook.english(q)) OffDict.hint(ctx, q).map { it.word to it.short } else OffDict.zh(ctx, q).map { it.word to it.en.first() } } }
            app.everley.lifaos.ui.screens.tea.TeaField(q, { q = it }, "英文或中文都可以", Modifier.fillMaxWidth().padding(top = 10.dp), onSend = { jump(q.trim()) }, background = p.surface2); hints.forEach { (a, b) -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { jump(a) }.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { Text(a, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(b, style = MaterialTheme.typography.bodyMedium, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp)) } }
            if (w.isBlank()) { Hint("書裡、課文裡、PDF 裡，按住一個字就會到這裡。", Modifier.padding(top = 14.dp)); return@Column } }
        if (han) { val l by produceState<List<OffDict.Zh>?>(null, w) { value = withContext(kotlinx.coroutines.Dispatchers.Default) { OffDict.zh(ctx, w, 8) } }; Text(w, style = MaterialTheme.typography.headlineMedium, color = p.ink, modifier = Modifier.padding(top = 8.dp)); if (l?.isEmpty() == true) Hint("字典裡沒有這個詞，換短一點試試。", Modifier.padding(vertical = 14.dp))
            l?.forEach { z -> Column(Modifier.fillMaxWidth().padding(top = 12.dp)) { Row(verticalAlignment = Alignment.Bottom) { Text(z.word, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(z.pinyin, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(start = 8.dp)) }; z.en.take(6).forEach { e -> TapText(e, Modifier.padding(top = 3.dp)) { a, _ -> jump(a) } } } }
            Hint("點一個英文字，看它怎麼用。中翻英：CC-CEDICT（CC BY-SA 4.0）", Modifier.padding(top = 16.dp)); return@Column }
        val x = i; val e = x?.off
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(x?.word ?: w, style = MaterialTheme.typography.headlineMedium, color = p.ink); if (!x?.phon.isNullOrBlank()) Text(x!!.phon, style = MaterialTheme.typography.bodyMedium, color = p.ink2) }
            listOf(Triple("UK", true, x?.uk), Triple("US", false, x?.us)).forEach { (n, b, u) -> Column(Modifier.padding(start = 8.dp).clip(RoundedCornerShape(20.dp)).background(p.mix(p.ice, 0.4f)).clickable(onClickLabel = "$n 發音") { WordVoice.word(ctx, u.orEmpty(), x?.word ?: w, b, fail) }.padding(horizontal = 14.dp, vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) { LifaIcon(if (u.isNullOrBlank()) "sound" else "person", null, size = 22.dp); Text(n, style = MaterialTheme.typography.labelMedium, color = p.ink) } }
        }
        if (x != null && !x.word.equals(w, true)) { val f = remember(w) { OffDict.get(ctx, w) }; Text("$w 是 ${x.word} 的${f?.how?.ifBlank { null } ?: "變化形"}", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 4.dp)) }
        if (e != null) FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { listOf(e.common, e.level).filter { it.isNotBlank() }.forEach { TagChip(it, accent = p.leaf) }; e.exams.forEach { TagChip(it, accent = p.indigo) } }
        if (busy && x == null) Text("翻字典中……", color = p.ink2, modifier = Modifier.padding(vertical = 18.dp))
        else if (x == null) Hint(if (Online.on(ctx, Wire.DICT) && !Online.connected(ctx)) "離線字典裡沒有，連上網路再查一次可能會有。" else if (Online.on(ctx, Wire.DICT)) "字典裡沒有找到。可以自己寫中文，或去劍橋看看。" else "字典的連網開關是關著的，到設定打開就能查。", Modifier.padding(vertical = 14.dp))
        else {
            if (e != null) { val gs = remember(line, w) { OffDict.guess(line, w) }; val hit = e.lines.indexOfFirst { gs.isNotBlank() && gs in it.pos }; e.lines.forEachIndexed { k, l -> Row(Modifier.fillMaxWidth().padding(top = 8.dp).then(if (k == hit) Modifier.clip(RoundedCornerShape(16.dp)).background(p.mix(p.star, 0.3f)).padding(10.dp) else Modifier)) { if (l.pos.isNotBlank()) TagChip(l.pos, accent = if (k == hit) p.star else null); Column(Modifier.weight(1f).padding(start = if (l.pos.isBlank()) 0.dp else 8.dp)) { Text(l.zh, style = if (l.pos == "網路") MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium, color = if (l.pos == "網路") p.ink2 else p.ink); if (k == hit) Hint("這一句裡比較像這個") } } } } else if (x.zh.isNotBlank()) Text(x.zh, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp))
            if (line.isNotBlank()) Text("「$line」", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 12.dp))
            if (x.senses.isNotEmpty()) { Text("英文解釋", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 14.dp)); x.senses.take(4).forEach { s -> Column(Modifier.padding(top = 8.dp)) { Row { if (s.pos.isNotBlank()) TagChip(s.pos); TapText(s.def, Modifier.padding(start = 8.dp).weight(1f), MaterialTheme.typography.bodyMedium) { a, _ -> jump(a) } }; if (s.ex.isNotBlank()) Text(s.ex, style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 3.dp, start = 4.dp)) } } }
            if (e != null && e.forms.keys.any { it in OffDict.HOW }) { Text("變化", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp)); Text(e.forms.filterKeys { it in OffDict.HOW }.entries.groupBy({ it.value }, { OffDict.HOW[it.key]!! }).entries.joinToString("　") { "${it.key}（${it.value.joinToString("、")}）" }, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 4.dp)) }
            val ph by produceState<List<OffDict.Entry>>(emptyList(), x.word) { value = withContext(kotlinx.coroutines.Dispatchers.Default) { OffDict.phrases(ctx, x.word) } }; if (ph.isNotEmpty()) { Text("常用片語", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 14.dp)); ph.forEach { f -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { jump(f.word) }.padding(vertical = 6.dp)) { Text(f.word, style = MaterialTheme.typography.titleSmall, color = p.ink); Text(f.short, style = MaterialTheme.typography.bodyMedium, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp)) } } }
            if (own != null && own.pairs.isNotEmpty()) { Text("常常一起出現", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp)); FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { own.pairs.forEach { TagChip(it, accent = p.leaf) } } }
            val fam = own?.family.orEmpty() + x.syn.take(4); if (fam.isNotEmpty()) { Text(if (own?.family.isNullOrEmpty()) "意思接近" else "同一家的字", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp)); FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { fam.distinct().forEach { f -> Chip(f, false, { jump(f.substringBefore(" ")) }) } } }
        }
        val two = remember(w, line) { val at = Regex("\\b" + Regex.escape(w) + "\\b", RegexOption.IGNORE_CASE).find(line); if (at == null) "" else Dict.phrase(w, line.substring(at.range.last + 1)) }; if (two.isNotBlank()) Chip("一起查 $two", false, { jump(two) }, icon = "search", modifier = Modifier.padding(top = 12.dp))
        if (!have && (log?.num ?: 0.0) >= 3) Row(Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(18.dp)).background(p.mix(p.star, 0.3f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("sparkle", null, size = 24.dp); Text("這個字查過 ${log!!.num.toInt()} 次了，收進單字本就會自己回來找你。", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(start = 10.dp)) }
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton(if (have) "已經有這張卡了" else "收進單字本", {
                val n = TimeUtil.nowIso(); val z = x
                val id = TimeUtil.newId("vc"); if (src.isNotBlank()) vm.exec { save(RecordEntity("ws_$id", "wordsrc", from, line, refId = id, at = n, data = mapOf("src" to src))) }
                vm.save(VocabCardEntity(id, z?.word ?: w, e?.lines?.firstOrNull()?.pos?.ifBlank { null } ?: z?.senses?.firstOrNull()?.pos ?: own?.pos.orEmpty(), z?.zh ?: own?.zh.orEmpty(), z?.senses?.firstOrNull()?.def.orEmpty(), z?.syn.orEmpty().take(5), z?.ant.orEmpty().take(4), listOf(line, z?.senses?.firstOrNull { it.ex.isNotBlank() }?.ex ?: own?.line.orEmpty()).filter { it.isNotBlank() }, from, source = if (from.isBlank()) "manual" else "book", createdAt = n, updatedAt = n), z?.word ?: w); SoundFx.play(Cue.STAMP)
            }, Modifier.weight(1.3f), kind = ButtonKind.LEAF, icon = "feather", enabled = !have && w.isNotBlank())
            NookButton("劍橋", { Online.open(ctx, Dict.cambridge(x?.word ?: w)) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "globe")
        }
        Hint("離線字典：ECDICT（MIT）。英文解釋與真人發音：維基詞典。", Modifier.padding(top = 12.dp))
    } }
}

/** 查過的字（id wl_字）：num 查過幾次，body 最近那一句，title 字，tag 中文，data：from */
internal const val LOOKED = "wlook"
internal suspend fun app.everley.lifaos.data.repository.LifaRepository.looked(w: String, zh: String, line: String, from: String) { val dao = database.recordDao(); val now = TimeUtil.nowIso(); val id = "wl_" + w.lowercase(); val old = dao.getById(id); if (old != null && TimeUtil.parse(old.updatedAt)?.let { java.time.Duration.between(it, java.time.Instant.now()).seconds < 20 } == true) return; dao.upsert((old ?: RecordEntity(id, LOOKED, w, at = now)).copy(title = w, tag = zh.take(40), body = line.ifBlank { old?.body.orEmpty() }, num = (old?.num ?: 0.0) + 1, updatedAt = now).with("from" to from.ifBlank { old?.d("from").orEmpty() })) }

/** 查過的字，可以照書看、照日期看 */
@Composable
private fun LookedList(logs: List<RecordEntity>, have: Set<String>, go: (String) -> Unit) {
    val p = LifaTheme.colors; var by by rememberSaveable { mutableStateOf("") }; val books = logs.map { it.d("from") }.filter { it.isNotBlank() }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }.take(8)
    Text("查過的字 ${logs.size}", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 10.dp)); if (books.isNotEmpty()) Row(Modifier.padding(top = 8.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { Chip("全部", by.isBlank(), { by = "" }); Chip("查過三次", by == "3", { by = "3" }); books.forEach { b -> Chip(b.take(14), by == b, { by = b }) } }
    val l = logs.filter { by.isBlank() || (if (by == "3") it.num >= 3 else it.d("from") == by) }.sortedByDescending { it.updatedAt }.take(150); if (l.isEmpty()) Hint("查過的字會留在這裡，可以照書回來看。", Modifier.padding(top = 14.dp)); var day = ""
    l.forEach { r -> val d = r.updatedAt.take(10); if (d != day) { day = d; Text(TimeUtil.friendly(r.updatedAt).substringBefore(' '), style = MaterialTheme.typography.labelLarge, color = p.ink3, modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)) }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { go(r.title) }.padding(vertical = 8.dp, horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) { Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(r.tag, style = MaterialTheme.typography.bodyMedium, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp)); if (r.title.lowercase() in have) LifaIcon("cards", "在單字本裡", size = 20.dp); if (r.num >= 2) Text("${r.num.toInt()} 次", style = MaterialTheme.typography.labelMedium, color = p.ink3, modifier = Modifier.padding(start = 6.dp)) } }
}

/** 一段英文，點哪個字查哪個字 */
@Composable
fun TapText(text: String, modifier: Modifier = Modifier, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyLarge, mark: Set<String> = emptySet(), onWord: (String, String) -> Unit) {
    val p = LifaTheme.colors; var lay by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }; val ctx = LocalContext.current; val go by rememberUpdatedState(onWord)
    Text(androidx.compose.ui.text.buildAnnotatedString { append(text); if (mark.isNotEmpty()) Regex("[A-Za-z']+").findAll(text).forEach { m -> if (EnglishPack.bases(m.value).any { it in mark }) addStyle(androidx.compose.ui.text.SpanStyle(background = p.mix(p.star, 0.45f)), m.range.first, m.range.last + 1) } }, style = style, color = p.ink, onTextLayout = { lay = it }, modifier = modifier.pointerInput(text) { val ask: (Offset) -> Unit = ask@{ o -> val r = WordLook.unit(text, lay?.getOffsetForPosition(o) ?: return@ask) ?: return@ask; Haptics.tick(ctx); go(text.substring(r.first, r.last + 1), WordLook.sentence(text, r)) }; detectTapGestures(onLongPress = ask, onTap = ask) })
}
