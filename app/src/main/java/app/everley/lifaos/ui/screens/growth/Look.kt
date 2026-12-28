// File: app/src/main/java/app/everley/lifaos/ui/screens/growth/Look.kt
package app.everley.lifaos.ui.screens.growth

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.Speak
import app.everley.lifaos.net.Dict
import app.everley.lifaos.net.Online
import app.everley.lifaos.net.Wire
import app.everley.lifaos.net.WordInfo
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.theme.LifaTheme
import kotlinx.coroutines.flow.MutableStateFlow

/** 整個 App 同一個查字的手勢：按住一個英文字，字典就打開。 */
object WordLook {
    class Ask(val word: String, val line: String, val from: String)
    val now = MutableStateFlow<Ask?>(null)
    fun open(word: String, line: String = "", from: String = "") { now.value = Ask(word, line, from) }

    private fun latin(c: Char) = c.isLetter() && c.code < 0x250
    private fun han(c: Char) = c in '\u3400'..'\u9fff' || c in '\u3040'..'\u30ff'
    /**
     * 手指底下是哪個字：英文選整個字，中文選一個詞。按到空白或標點，就選旁邊最近的那個，不跨行。
     */
    fun unit(t: CharSequence, o: Int): IntRange? {
        if (t.isEmpty()) return null
        val i = o.coerceIn(0, t.length - 1); fun ok(k: Int) = k in t.indices && (latin(t[k]) || han(t[k]) || t[k].isDigit())
        var at = -1; var l = true; var r = true
        for (d in 0..8) { if (l && i - d >= 0) { if (d > 0 && t[i - d] == '\n') l = false else if (ok(i - d)) { at = i - d; break } }; if (r && i + d < t.length) { if (t[i + d] == '\n') r = false else if (ok(i + d)) { at = i + d; break } } }
        if (at < 0) return null
        if (han(t[at])) return runCatching {
            var a = at; while (a > 0 && at - a < 24 && han(t[a - 1])) a--; var b = at; while (b < t.length - 1 && b - at < 24 && han(t[b + 1])) b++
            val w = java.text.BreakIterator.getWordInstance(java.util.Locale.TRADITIONAL_CHINESE); w.setText(t.subSequence(a, b + 1).toString()); val e = w.following(at - a); val s = w.previous(); (a + s)..(a + e - 1)
        }.getOrDefault(at..at).takeIf { at in it } ?: at..at
        fun mid(k: Int) = t[k] in "'’-" && k > 0 && k < t.length - 1 && latin(t[k - 1]) && latin(t[k + 1])
        fun part(k: Int) = latin(t[k]) || t[k].isDigit() || mid(k)
        var a = at; while (a > 0 && part(a - 1)) a--; var b = at; while (b < t.length - 1 && part(b + 1)) b++
        return a..b
    }
    fun english(s: String): Boolean = s.isNotBlank() && s.any { it in 'a'..'z' || it in 'A'..'Z' } && s.none { han(it) }
    /** 可以拿去查的：一個字，或四個字以內的片語 */
    fun askable(s: String): Boolean = english(s) && s.length <= 40 && s.count { it == ' ' } <= 3 && s.all { latin(it) || it in " '’-" }
    fun sentence(t: CharSequence, r: IntRange): String { val e = ".?!。？！\n"; var a = r.first; while (a > 0 && t[a - 1] !in e) a--; var b = r.last; while (b < t.length - 1 && t[b] !in e) b++; return t.subSequence(a, b + 1).toString().trim() }
}

/** 掛在最外層：哪一頁按住英文字，都從這裡打開字典 */
@Composable
fun LookHost(vm: LifaViewModel) { val a by WordLook.now.collectAsStateWithLifecycle(); a?.let { x -> WordSheet(vm, x.word, x.line, x.from) { WordLook.now.value = null } } }

/** 一般的文字，按住英文字可以查。點一下不攔，外面的按鈕照常用。 */
@Composable
fun HoldText(text: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.bodyLarge, color: Color = LifaTheme.colors.ink, from: String = "") {
    var lay by remember { mutableStateOf<TextLayoutResult?>(null) }; val ctx = LocalContext.current
    Text(text, style = style, color = color, onTextLayout = { lay = it }, modifier = modifier.pointerInput(text) {
        awaitEachGesture {
            val d = awaitFirstDown(requireUnconsumed = false); val up = awaitLongPressOrCancellation(d.id) ?: return@awaitEachGesture; up.consume()
            val l = lay; val t = l?.layoutInput?.text?.text.orEmpty(); val r = if (l == null) null else WordLook.unit(t, l.getOffsetForPosition(up.position)); val w = r?.let { t.substring(it.first, it.last + 1) }.orEmpty()
            if (r != null && (WordLook.english(w) || app.everley.lifaos.ui.i18n.Lang.en)) { Haptics.stamp(ctx); WordLook.open(w, WordLook.sentence(t, r).takeIf { WordLook.english(it) }.orEmpty(), from) }
            while (true) { val e = awaitPointerEvent(); e.changes.forEach { it.consume() }; if (e.changes.none { it.pressed }) break }
        }
    })
}

/** 按住一個字之後，選字列上直接看得到意思，不用再點一次。 */
@Composable
internal fun QuickWord(word: String, onPhrase: String = "", onAsk: (String) -> Unit, onOpen: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; var i by remember(word) { mutableStateOf<WordInfo?>(null) }; var busy by remember(word) { mutableStateOf(true) }
    LaunchedEffect(word) { busy = true; i = Dict.quick(ctx, word); if (i != null) busy = false; Dict.look(ctx, word)?.let { i = it }; busy = false }
    // 片語真的查得到才問，免得每個字後面都跳出來
    var two by remember(word, onPhrase) { mutableStateOf(false) }; LaunchedEffect(word, onPhrase) { two = onPhrase.isNotBlank() && Dict.quick(ctx, onPhrase)?.word?.contains(' ') == true }
    val x = i
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).clickable(onClickLabel = "看完整的字典") { onOpen() }) {
            Row(verticalAlignment = Alignment.Bottom) { Text(x?.word ?: word, style = MaterialTheme.typography.titleLarge, color = p.ink); if (!x?.phon.isNullOrBlank()) Text(x!!.phon, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(start = 8.dp, bottom = 2.dp), maxLines = 1) }
            if (x != null && !x.word.equals(word, true)) Text("$word 是 ${x.word} 的變化形", style = MaterialTheme.typography.labelMedium, color = p.ink2)
            Text(if (busy) "翻字典中……" else x?.zh?.ifBlank { x.senses.firstOrNull()?.def }.orEmpty().ifBlank { if (Online.on(ctx, Wire.DICT)) "字典裡沒有找到，點一下可以去劍橋看" else "離線字典裡沒有這個字" }, style = MaterialTheme.typography.titleMedium, color = if (x == null) p.ink2 else p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val s = x?.senses?.firstOrNull(); if (s != null && x.zh.isNotBlank()) Text(s.def, style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        IconCircleButton("sound", "唸這個字", { Speak.say(ctx, x?.word ?: word, 0.85f, false, { LifaMessenger.banner("這支手機還沒有英文語音，到系統設定搜尋「文字轉語音」就能下載", "英文", "sound") }) }, size = 46.dp, background = p.surface2)
    }
    if (two) Chip("一起查 $onPhrase", false, { onAsk(onPhrase) }, icon = "search")
}
