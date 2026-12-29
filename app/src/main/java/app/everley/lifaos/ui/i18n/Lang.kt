// File: app/src/main/java/app/everley/lifaos/ui/i18n/Lang.kt
package app.everley.lifaos.ui.i18n

import android.content.Context
import android.util.LruCache
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit

/**
 * 語言：繁體中文或英文，隨時切換。程式裡寫的都是中文，顯示的時候才翻；
 * 對照表在 assets/en。你自己寫的東西不在表裡，會維持原文。
 */
object Lang {
    const val ZH = "zh"; const val EN = "en"
    /** 整個 App 都用英文 */
    var en by mutableStateOf(false); private set
    /** 學院的 English Only：只有校園用英文 */
    var campus by mutableStateOf(false); private set
    private fun p(c: Context) = c.getSharedPreferences("lifa_lang", Context.MODE_PRIVATE)
    fun init(c: Context) { val a = c.applicationContext; en = p(a).getBoolean("en", false); campus = p(a).getBoolean("campus", false); source = { listOf("ui", "more", "kumo").joinToString("\n") { n -> runCatching { a.assets.open("en/$n.tsv").bufferedReader().use { it.readText() } }.getOrDefault("") } + "\n" + app.everley.lifaos.data.content.HerTalk.english { n -> a.assets.open(n).bufferedReader().use { it.readText() } } }; if (en) warm() }
    /** 對照表有一點大，先在旁邊讀好 */
    private fun warm() { kotlin.concurrent.thread(name = "lang") { runCatching { book } } }
    fun set(c: Context, v: Boolean) { if (v) warm(); en = v; memo.evictAll(); p(c).edit().putBoolean("en", v).apply() }
    fun setCampus(c: Context, v: Boolean) { campus = v; p(c).edit().putBoolean("campus", v).apply() }

    @Volatile internal var source: (() -> String)? = null
    private val HAN = Regex("[\\u3400-\\u9fff]")
    fun hasHan(s: String): Boolean = s.any { it in '\u3400'..'\u9fff' }

    /** 有洞的句子：讀了 {0} 次 */
    private class Shape(val rx: Regex, val out: String, val anchor: String, /** 寫死的字有多少：越多越像 */ val weight: Int, val han: Int)
    private class Book(val exact: Map<String, String>, val shapes: Map<String, List<Shape>>)
    private val book: Book by lazy { load(runCatching { source!!() }.getOrDefault("")) }
    private val HOLE = Regex("\\{(\\d)\\}")

    private fun load(raw: String): Book {
        val ex = HashMap<String, String>(16_384); val sh = HashMap<String, MutableList<Shape>>()
        raw.lineSequence().forEach { l ->
            val i = l.indexOf('\t'); if (i <= 0) return@forEach
            val k = l.substring(0, i).replace("\\n", "\n"); val v = l.substring(i + 1).replace("\\n", "\n")
            if (v.isEmpty()) return@forEach
            if (!HOLE.containsMatchIn(k)) ex[k] = v else {
                val parts = k.split(HOLE); val anchor = parts.filter { hasHan(it) }.maxByOrNull { it.length } ?: return@forEach
                val rx = StringBuilder("^"); var at = 0; HOLE.findAll(k).forEach { m -> rx.append(Regex.escape(k.substring(at, m.range.first))).append("(.*?)"); at = m.range.last + 1 }; rx.append(Regex.escape(k.substring(at))).append("$")
                runCatching { sh.getOrPut(anchor.take(2)) { ArrayList() } += Shape(Regex(rx.toString(), RegexOption.DOT_MATCHES_ALL), v, anchor, parts.sumOf { it.length }, parts.sumOf { x -> x.count { c -> hasHan(c.toString()) } }) }
            }
        }
        sh.values.forEach { l -> l.sortByDescending { it.anchor.length } }
        return Book(ex, sh)
    }

    private val memo = LruCache<String, String>(4096)
    /** 翻成現在的語言；中文模式就原樣回傳 */
    fun t(s: String): String = if (en) toEn(s) else s
    /** 有樣式的字：整段都認得才換（換了就沒有裡面的底色和連結），不然維持原樣 */
    fun t(s: AnnotatedString): AnnotatedString = if (!en || !hasHan(s.text)) s else toEn(s.text).let { e -> if (hasHan(e)) s else AnnotatedString(e) }
    /** 兩種都寫好的時候用這個 */
    fun of(zh: String, e: String): String = if (en && e.isNotBlank()) e else zh
    /** 校園裡：全英文或 English Only 都算 */
    fun campus(zh: String, e: String): String = if ((en || campus) && e.isNotBlank()) e else zh

    fun toEn(s: String): String { if (!hasHan(s)) return s; memo.get(s)?.let { return it }; val r = one(find(s, 0)); memo.put(s, r); return r }
    private val ONE = Regex("(?<![\\d.,:/-])1 (day|week|month|hour|minute|class|lesson|item|time|piece|page|night|word|card|task|thing|step|photo)(s|es)\\b")
    /** 只有一個的時候不加 s */
    private fun one(s: String): String = if ("1 " !in s) s else ONE.replace(s) { m -> "1 " + m.groupValues[1] }
    private fun find(s: String, deep: Int): String {
        val b = book; b.exact[s]?.let { return it }
        val t = s.trim(); if (t.length != s.length) b.exact[t]?.let { return s.takeWhile { c -> c.isWhitespace() } + it + s.takeLastWhile { c -> c.isWhitespace() } }
        if (deep > 4 || !hasHan(s)) return s
        // 「09:30 創作一：構思、草稿」：前面的時間或編號拿掉，後面整句認得就好
        val head = s.indexOfFirst { hasHan(it.toString()) || it == '「' || it == '《' }; if (head > 0) b.exact[s.substring(head)]?.let { return s.take(head) + it }
        // 有洞的句子：先用句子裡每兩個字去找
        val seen = ArrayList<Pair<Shape, MatchResult>>(4)
        for (i in 0 until s.length - 1) { val l = b.shapes[s.substring(i, i + 2)] ?: continue; for (x in l) { if (x.anchor !in s || seen.any { it.first === x }) continue; val m = x.rx.find(s) ?: continue; seen += x to m } }
        for ((x, m) in seen.sortedByDescending { it.first.weight }) {
            var raw = false
            val r = HOLE.replace(x.out) { h -> m.groupValues.getOrElse(h.groupValues[1].toInt() + 1) { "" }.let { g -> if (hasHan(g)) find(g, deep + 1).also { if (hasHan(it)) raw = true } else g } }
            // 只對到一兩個字、洞裡又有不認得的：先試別的切法，都不行就整句不動
            if (!raw || x.han >= 3) return r
        }
        // 一句接一句的，分開來翻
        for (sep in charArrayOf('\n', '・', '。', '！', '？', '；', '　', '：', '，', '、')) {
            val k = s.indexOf(sep); if (k < 0) continue
            val parts = s.split(sep); if (parts.size < 2 || parts.size > 40) continue
            val got = parts.map { if (hasHan(it)) find(it, deep + 1) else it }; if (got.indices.none { got[it] != parts[it] }) continue
            // 你自己寫的句子裡剛好有一兩個認得的詞，不要翻成一半
            if (sep in "。！？；，、\n" && got.count { hasHan(it) } * 2 > parts.count { hasHan(it) } - (if (sep == '\n') 0 else 1)) continue
            val join = when (sep) { '\n' -> "\n"; '・' -> " · "; '。' -> ". "; '！' -> "! "; '？' -> "? "; '；' -> "; "; '　' -> "  "; '：' -> ": "; else -> ", " }
            return got.joinToString(join).trimEnd(' ')
        }
        return piece(s) ?: s
    }
    /** 由好幾小段接起來的句子：每一段都在表裡才翻，剩下的只能是引號裡的名字。不然會把你自己寫的字翻成一半 */
    private fun piece(s: String): String? {
        val ex = book.exact; val o = StringBuilder(); var i = 0; var hit = false
        while (i < s.length) {
            val c = s[i]
            if (c == '《' || c == '「') { val e = s.indexOf(if (c == '《') '》' else '」', i); if (e > 0) { val inner = s.substring(i + 1, e); if (o.isNotEmpty() && !o.last().isWhitespace()) o.append(' '); o.append('“').append(ex[inner]?.also { hit = true } ?: inner).append('”'); i = e + 1; continue } }
            if (!hasHan(c.toString())) { o.append(when (c) { '，', '、' -> ", "; '。' -> ". "; '：' -> ": "; '　' -> "  "; '・' -> " · "; '（' -> " ("; '）' -> ")"; '！' -> "! "; '？' -> "? "; else -> c.toString() }); i++; continue }
            var n = minOf(40, s.length - i); while (n > 0 && ex[s.substring(i, i + n)] == null) n--
            if (n == 0) return null
            val w = ex.getValue(s.substring(i, i + n)); if (o.isNotEmpty() && (o.last().isLetterOrDigit() || o.last() == '”')) o.append(' '); o.append(w); i += n; hit = true; if (i < s.length && s[i].isLetterOrDigit()) o.append(' ')
        }
        return if (hit) o.toString().replace("  ", " ").trim() else null
    }
    /** 給檢查用：還有多少字沒有對照 */
    fun missing(l: Collection<String>): List<String> = l.filter { hasHan(it) && HAN.containsMatchIn(toEn(it)) }
}

/** 先翻再剪短；英文字母比較窄，留長一點 */
fun String.cut(n: Int): String { val s = Lang.t(this); val m = if (Lang.en) n * 5 / 2 else n; return if (s.length > m && Lang.en) s.take(m).substringBeforeLast(' ').trimEnd(',', ' ') + "…" else s.take(m) }

/** 給朗讀螢幕的說明也一起換語言 */
var androidx.compose.ui.semantics.SemanticsPropertyReceiver.contentDescription: String
    get() = ""
    set(v) { with(androidx.compose.ui.semantics.SemanticsProperties) { this@contentDescription[ContentDescription] = listOf(Lang.t(v)) } }
/** 桌面小工具的文字 */
fun android.widget.RemoteViews.putText(id: Int, s: CharSequence?) = setTextViewText(id, s?.let { Lang.t(it.toString()) })

/** 短句換行時兩行差不多長，標點不會自己掉到下一行，也不會剩一個字 */
private val EVEN = androidx.compose.ui.text.style.LineBreak(androidx.compose.ui.text.style.LineBreak.Strategy.Balanced, androidx.compose.ui.text.style.LineBreak.Strictness.Strict, androidx.compose.ui.text.style.LineBreak.WordBreak.Default)

/** 全 App 的文字都從這裡出去：英文模式時自動翻。用法和 material3 的 Text 一樣。 */
@Composable
fun Text(
    text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified, autoSize: TextAutoSize? = null, fontSize: TextUnit = TextUnit.Unspecified, fontStyle: FontStyle? = null, fontWeight: FontWeight? = null, fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified, textDecoration: TextDecoration? = null, textAlign: TextAlign? = null, lineHeight: TextUnit = TextUnit.Unspecified, overflow: TextOverflow = TextOverflow.Clip, softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE, minLines: Int = 1, onTextLayout: ((TextLayoutResult) -> Unit)? = null, style: TextStyle = LocalTextStyle.current,
) {
    val say = Lang.t(text)
    // 只有一行的字不用多做事；會換行的先照平常排，剛好兩行、第二行只剩一兩個字才改成兩行差不多長；三行以上照平常排，免得右邊空一大塊
    if (maxLines == 1 || say.length !in 5..120) androidx.compose.material3.Text(say, modifier, color, autoSize, fontSize, fontStyle, fontWeight, fontFamily, letterSpacing, textDecoration, textAlign, lineHeight, overflow, softWrap, maxLines, minLines, onTextLayout, style)
    else {
        var even by remember(say) { mutableStateOf(false) }
        androidx.compose.material3.Text(say, modifier, color, autoSize, fontSize, fontStyle, fontWeight, fontFamily, letterSpacing, textDecoration, textAlign, lineHeight, overflow, softWrap, maxLines, minLines, { r -> if (!even && r.lineCount == 2 && r.getLineEnd(r.lineCount - 1, true) - r.getLineStart(r.lineCount - 1) <= 2) even = true; onTextLayout?.invoke(r) }, if (even) style.copy(lineBreak = EVEN) else style)
    }
}

@Composable
fun Text(
    text: AnnotatedString, modifier: Modifier = Modifier, color: Color = Color.Unspecified, autoSize: TextAutoSize? = null, fontSize: TextUnit = TextUnit.Unspecified, fontStyle: FontStyle? = null, fontWeight: FontWeight? = null, fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified, textDecoration: TextDecoration? = null, textAlign: TextAlign? = null, lineHeight: TextUnit = TextUnit.Unspecified, overflow: TextOverflow = TextOverflow.Clip, softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE, minLines: Int = 1, inlineContent: Map<String, InlineTextContent> = mapOf(), onTextLayout: (TextLayoutResult) -> Unit = {}, style: TextStyle = LocalTextStyle.current,
) = androidx.compose.material3.Text(Lang.t(text), modifier, color, autoSize, fontSize, fontStyle, fontWeight, fontFamily, letterSpacing, textDecoration, textAlign, lineHeight, overflow, softWrap, maxLines, minLines, inlineContent, onTextLayout, style)
