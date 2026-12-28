// File: app/src/main/java/app/everley/lifaos/ui/screens/growth/ReadTools.kt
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
import app.everley.lifaos.audio.Ear
import kotlinx.coroutines.withContext
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.data.content.EnglishPack
import app.everley.lifaos.ui.i18n.Lang
import app.everley.lifaos.net.*
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.screens.daily.recs
import kotlinx.coroutines.withContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.Dispatchers

/** 這一章不熟的字：照你的程度，名字和已經在單字本裡的不算 */
internal class Fresh(val word: String, val zh: String, val rank: Int, val n: Int, val line: String)
internal fun freshWords(ctx: android.content.Context, text: String, known: Set<String>, level: String, max: Int = 16): List<Fresh> {
    val floor = when (level) { "A2" -> 1800; "B1" -> 3500; "B2" -> 6000; else -> 9000 }; val seen = HashMap<String, Int>(); val first = HashMap<String, Int>(); val low = HashSet<String>()
    Regex("[A-Za-z][A-Za-z'’-]{2,}").findAll(text).forEach { m -> val k = m.value.lowercase().replace('’', '\'').removeSuffix("'s"); seen[k] = (seen[k] ?: 0) + 1; first.putIfAbsent(k, m.range.first); if (m.value[0].isLowerCase()) low += k }
    val out = LinkedHashMap<String, Fresh>()
    // 照字母查，同一塊只要解開一次
    seen.keys.filter { it in low }.sorted().forEach { k -> val e = OffDict.find(ctx, k) ?: return@forEach; val w = e.word.lowercase(); if (k.length < 4 || e.base.isNotBlank() || "zk" in e.tags || level != "A2" && "gk" in e.tags && e.rank < 8000 || e.rank in 1..floor || e.rank == 0 && e.tags.isEmpty() || e.rank > 40000 || w in known || k in known || e.short.isBlank()) return@forEach; val at = first[k]!!; val old = out[w]; val n = (old?.n ?: 0) + seen[k]!!; if (old == null || n > old.n) out[w] = Fresh(e.word, e.short, e.rank, n, WordLook.sentence(text, at..(at + k.length - 1).coerceAtMost(text.length - 1)).take(220)) }
    return out.values.sortedWith(compareByDescending<Fresh> { it.n }.thenBy { it.rank }).take(max)
}

/** 開始讀之前，先看一眼這一章的字 */
@Composable
internal fun FreshSheet(vm: LifaViewModel, text: String, title: String, onWord: (String, String) -> Unit, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val cards = vm.rows("vocab") { it.vocabCardDao().observeAll() }; val known = remember(cards.size) { cards.map { it.word.lowercase() }.toSet() }; val lv = app.everley.lifaos.data.repository.Ac.level(app.everley.lifaos.data.repository.Ac.me(vm.recs(app.everley.lifaos.data.repository.Ac.ME)), vm.recs("en_test")); var all by remember { mutableStateOf<List<Fresh>?>(null) }
    LaunchedEffect(text.length) { all = withContext(Dispatchers.Default) { freshWords(ctx, text, known, lv) } }
    fun card(f: Fresh) { val n = TimeUtil.nowIso(); vm.save(VocabCardEntity(TimeUtil.newId("vc"), f.word, OffDict.get(ctx, f.word)?.lines?.firstOrNull()?.pos.orEmpty(), f.zh, "", emptyList(), emptyList(), listOf(f.line), title, source = "book", createdAt = n, updatedAt = n)) }
    TeaSheet(onClose) { Column(Modifier.verticalScroll(rememberScrollState())) { Text("這一章可能不熟的字", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("看一眼就好，不用背。讀到的時候會比較不卡。", Modifier.padding(top = 2.dp)); val l = all
        if (l == null) Hint("翻字典中……", Modifier.padding(vertical = 20.dp)) else if (l.isEmpty()) Hint("這一章沒有特別難的字，直接讀吧。", Modifier.padding(vertical = 20.dp))
        else { l.forEach { f -> val on = f.word.lowercase() in known; Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(p.surface2).clickable { onWord(f.word, f.line) }.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(f.word, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(f.zh + if (f.n > 1) "　出現 ${f.n} 次" else "", style = MaterialTheme.typography.bodyMedium, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis) }; IconCircleButton(if (on) "check" else "plus", if (on) "已經有了" else "收進單字本", { if (!on) { card(f); SoundFx.play(Cue.STAMP) } }, size = 42.dp, background = if (on) p.leaf else p.surface, tint = if (on) Color.White else p.ink) } }
            val left = l.filter { it.word.lowercase() !in known }; if (left.size > 1) NookButton("${left.size} 個都收進單字本", { left.forEach { card(it) }; SoundFx.play(Cue.STAMP) }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "cards") } } }
}

/** 讀完一章的三題：兩題填字、一題意思。題目從這一章自己長出來。 */
internal class Quiz(val ask: String, val picks: List<String>, val right: Int, val word: String, val line: String)
internal fun chapterQuiz(ctx: android.content.Context, text: String, known: Set<String>, level: String, seed: Int): List<Quiz> {
    val r = kotlin.random.Random(seed); val l = freshWords(ctx, text, emptySet(), level, 40).let { if (it.size < 6) freshWords(ctx, text, emptySet(), "A2", 40) else it }; if (l.size < 4) return emptyList(); val out = ArrayList<Quiz>()
    l.shuffled(r).sortedBy { if (it.word.lowercase() in known) 0 else 1 }.forEach { f -> if (out.size >= 3) return@forEach; val rest = l.filter { it.word != f.word && it.zh != f.zh }.shuffled(r).take(2); if (rest.size < 2) return@forEach
        val form = Regex("\\b" + Regex.escape(f.word) + "\\w{0,3}\\b", RegexOption.IGNORE_CASE).find(f.line)?.value; val ws = f.line.split(' ').size
        if (out.size < 2 && form != null && form.equals(f.word, true) && ws in 6..34) { val o = (listOf(f.word) + rest.map { it.word }).shuffled(r); out += Quiz(f.line.replaceFirst(form, "＿＿＿＿"), o, o.indexOf(f.word), f.word, f.line) }
        else if (out.none { it.ask.startsWith("「") }) { val o = (listOf(f.zh) + rest.map { it.zh }).shuffled(r); out += Quiz("「${f.word}」在這一章是什麼意思？", o, o.indexOf(f.zh), f.word, f.line) } }
    return out
}
@Composable
internal fun QuizSheet(vm: LifaViewModel, text: String, title: String, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val cards = vm.rows("vocab") { it.vocabCardDao().observeAll() }; val lv = app.everley.lifaos.data.repository.Ac.level(app.everley.lifaos.data.repository.Ac.me(vm.recs(app.everley.lifaos.data.repository.Ac.ME)), vm.recs("en_test")); var qs by remember { mutableStateOf<List<Quiz>?>(null) }; var got by remember { mutableStateOf(listOf<Int>()) }; var kept by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { val known = cards.map { it.word.lowercase() }.toSet(); qs = withContext(Dispatchers.Default) { chapterQuiz(ctx, text, known, lv, text.length) } }
    TeaSheet(onClose) { Column(Modifier.verticalScroll(rememberScrollState())) { Text("這一章的三題", style = MaterialTheme.typography.titleLarge, color = p.ink); val l = qs
        if (l == null) Hint("出題中……", Modifier.padding(vertical = 20.dp)) else if (l.isEmpty()) Hint("這一章太短，或不是英文，出不了題。", Modifier.padding(vertical = 20.dp))
        else { l.take(got.size + 1).forEachIndexed { i, q -> val g = got.getOrNull(i); Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(22.dp)).background(p.surface2).padding(14.dp)) { Text(q.ask, style = MaterialTheme.typography.titleMedium, color = p.ink); q.picks.forEachIndexed { k, s -> val c = when { g == null -> p.surface; k == q.right -> p.mix(p.leaf, 0.45f); k == g -> p.mix(p.coral, 0.32f); else -> p.surface }; Text((if (g == null) "" else if (k == q.right) "○　" else if (k == g) "×　" else "") + s, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(16.dp)).background(c).clickable { if (g == null) { got = got + k; SoundFx.play(if (k == q.right) Cue.CHECK else Cue.POP) } }.padding(12.dp)) } } }
            if (got.size == l.size) { val miss = l.filterIndexed { i, q -> got[i] != q.right && cards.none { it.word.equals(q.word, true) } }; Text("答對 ${l.indices.count { got[it] == l[it].right }}／${l.size}", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 14.dp)); if (miss.isNotEmpty()) NookButton(if (kept) "收好了，過幾天會回來" else "把沒答對的收進單字本", { if (!kept) { kept = true; miss.forEach { q -> val e = OffDict.get(ctx, q.word); val n = TimeUtil.nowIso(); vm.save(VocabCardEntity(TimeUtil.newId("vc"), q.word, e?.lines?.firstOrNull()?.pos.orEmpty(), e?.short.orEmpty(), "", emptyList(), emptyList(), listOf(q.line), title, source = "book", createdAt = n, updatedAt = n)) }; SoundFx.play(Cue.STAMP) } }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "cards"); NookButton("繼續讀", onClose, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "book") } } } }
}

/** 雙語對照：點一句，下面出現中文；再點一次收起來 */
@Composable
internal fun DualCard(text: String, modifier: Modifier = Modifier, onSay: () -> Unit, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val zh by produceState("", text) { value = ""; value = (if (Online.on(ctx, Wire.DICT)) Dict.zh(text) else "").ifBlank { "現在翻不了，等有網路再點一次" } }
    Row(modifier.fillMaxWidth().padding(12.dp).navigationBarsPadding().clip(RoundedCornerShape(26.dp)).background(p.surface).clickable { onClose() }.padding(start = 18.dp, top = 12.dp, bottom = 12.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(text, style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 2, overflow = TextOverflow.Ellipsis); Text(zh.ifBlank { "翻譯中……" }, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 4.dp)) }; IconCircleButton("sound", "從這句唸", onSay, size = 44.dp, background = p.surface2) }
}

/** 我的筆記整理：畫線、筆記、生字、摘抄、心得，放在一起，可以傳出去 */
@Composable
internal fun NotesPage(vm: LifaViewModel, b: BookEntity, quotes: List<RecordEntity>, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val marks = vm.recs(MARK).filter { it.refId == b.id && it.tag == "hl" }.sortedWith(compareBy({ it.d("ch").toIntOrNull() ?: 0 }, { it.d("a").toIntOrNull() ?: 0 })); val words = vm.rows("vocab") { it.vocabCardDao().observeAll() }.filter { it.imagery == "《${b.title}》" }; val looked = vm.recs(LOOKED).filter { it.d("from") == "《${b.title}》" && words.none { w -> w.word.equals(it.title, true) } }.sortedByDescending { it.num }.take(40); var pic by remember { mutableStateOf(true) }
    val say = remember(marks, words, looked, quotes, b) { buildString { append("# 《${b.title}》我的筆記整理\n"); if (b.author.isNotBlank()) append(b.author + "\n"); if (b.note.isNotBlank()) append("\n## 心得\n${b.note}\n"); if (marks.isNotEmpty()) { append("\n## 畫線\n"); marks.forEach { append("- ${it.title.replace("\n", " ")}\n"); if (it.body.isNotBlank()) append("  → ${it.body}\n") } }; if (quotes.isNotEmpty()) { append("\n## 抄下來的\n"); quotes.forEach { append("> ${it.title.ifBlank { it.body }}\n\n") } }; if (words.isNotEmpty()) { append("\n## 生字\n"); words.forEach { append("- ${it.word}：${it.zh}\n") } }; if (looked.isNotEmpty()) { append("\n## 查過的字\n"); looked.forEach { append("- ${it.title}：${it.tag}\n") } } } }
    TeaSheet(onClose) { Column(Modifier.verticalScroll(rememberScrollState())) { Text("我的筆記整理", style = MaterialTheme.typography.headlineSmall, color = p.ink); Hint("畫線 ${marks.size}・生字 ${words.size}・查過 ${looked.size}・摘抄 ${quotes.size}")
        if (marks.isEmpty() && words.isEmpty() && looked.isEmpty() && quotes.isEmpty() && b.note.isBlank()) Hint("讀的時候按住一句話畫線，或查一個字，這裡就會慢慢長出來。", Modifier.padding(vertical = 18.dp))
        if (b.note.isNotBlank()) { SectionHeader("心得"); Text(b.note, style = MaterialTheme.typography.bodyLarge, color = p.ink) }
        if (marks.isNotEmpty()) { SectionHeader("畫線"); marks.forEach { m -> Row(Modifier.fillMaxWidth().padding(top = 8.dp).height(IntrinsicSize.Min)) { Box(Modifier.width(5.dp).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(hexColor(m.d("color").ifBlank { "#FFE27A" }))); Column(Modifier.padding(start = 10.dp)) { Text(m.title, style = MaterialTheme.typography.bodyLarge, color = p.ink); if (m.body.isNotBlank()) Text(m.body, style = MaterialTheme.typography.bodyMedium, color = p.ink2) } } } }
        if (quotes.isNotEmpty()) { SectionHeader("抄下來的"); quotes.forEach { Text("「${it.title.ifBlank { it.body }}」", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp)) } }
        if (words.isNotEmpty()) { SectionHeader("生字"); words.forEach { Row(Modifier.fillMaxWidth().padding(top = 6.dp)) { Text(it.word, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.width(130.dp)); Text(it.zh, style = MaterialTheme.typography.bodyMedium, color = p.ink2) } } }
        if (looked.isNotEmpty()) { SectionHeader("查過的字"); looked.forEach { Row(Modifier.fillMaxWidth().padding(top = 6.dp)) { Text(it.title, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.width(130.dp)); Text(it.tag, style = MaterialTheme.typography.bodyMedium, color = p.ink2) } } }
        Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("複製", { ShareOut.copy(ctx, say, "筆記") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "copy"); NookButton("存成檔案", { runCatching { val f = ShareOut.file(ctx, "筆記_${b.title.take(30)}.md"); f.writeText(say); ShareOut.send(ctx, f, "text/markdown", b.title) } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "download") } } }
}
