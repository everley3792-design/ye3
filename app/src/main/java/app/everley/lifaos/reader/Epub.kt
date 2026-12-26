// File: app/src/main/java/app/everley/lifaos/reader/Epub.kt
package app.everley.lifaos.reader

import java.io.File
import java.nio.charset.Charset
import java.util.zip.ZipFile

/** 書裡的一段。marks 是粗體、斜體的範圍；img 是圖片在壓縮檔裡的位置。 */
class Block(val kind: Kind, val text: String, val marks: List<Mark> = emptyList(), val img: String = "", val ids: List<String> = emptyList()) { enum class Kind { P, H1, H2, H3, IMG, QUOTE, LI, RULE, PRE } }
class Mark(val a: Int, val b: Int, val bold: Boolean, val italic: Boolean, val sup: Boolean = false)
class TocItem(val title: String, val chapter: Int, val anchor: String, val depth: Int)

/** 一本可以讀的書：一章一章拿，不會一次全部放進記憶體。 */
interface BookText { val title: String; val author: String; val chapters: Int; val toc: List<TocItem>; val sizes: LongArray; fun chapter(i: Int): List<Block>; fun bytes(path: String): ByteArray?; val cover: ByteArray?; fun name(i: Int): String = toc.lastOrNull { it.chapter <= i }?.title ?: "第 ${i + 1} 節"; fun close() {} }

class LockedBook : Exception("這本書有版權保護，只能在買的那個 App 裡讀")

/** 純文字檔：自己猜編碼，看到「第幾章」就切開。 */
class TxtBook(f: File, private val fallback: String) : BookText {
    private val raw: String = f.readBytes().let { b ->
        val bom = b.size > 2 && b[0] == 0xEF.toByte() && b[1] == 0xBB.toByte(); val u = String(b, if (bom) 3 else 0, b.size - if (bom) 3 else 0, Charsets.UTF_8)
        if (b.size > 1 && (b[0] == 0xFF.toByte() || b[0] == 0xFE.toByte())) String(b, Charsets.UTF_16) else if (u.count { it == '\uFFFD' } < u.length / 200 + 1) u else listOf("Big5", "GB18030").mapNotNull { n -> runCatching { String(b, Charset.forName(n)) }.getOrNull() }.minByOrNull { s -> s.count { it == '\uFFFD' } + s.count { it in '\uE000'..'\uF8FF' } } ?: u
    }.replace("\r\n", "\n").replace('\r', '\n')
    private val cuts: List<Pair<String, IntRange>>
    init {
        val re = Regex("(?m)^[\\s　]*((第[0-9０-９零〇一二三四五六七八九十百千兩]{1,9}[章回節卷部集幕話])[^\\n]{0,30}|(?i:chapter\\s+[0-9IVXLC]+)[^\\n]{0,40}|(楔子|序章|序|前言|尾聲|後記|番外)[^\\n]{0,20})$"); val m = re.findAll(raw).toList(); val l = ArrayList<Pair<String, IntRange>>()
        if (m.size >= 2) { if (m[0].range.first > 60) l += "開頭" to (0 until m[0].range.first); m.forEachIndexed { i, x -> l += x.value.trim() to (x.range.first until (m.getOrNull(i + 1)?.range?.first ?: raw.length)) } }
        else { var a = 0; var n = 1; while (a < raw.length) { var b = (a + 9000).coerceAtMost(raw.length); if (b < raw.length) { val k = raw.indexOf('\n', b); b = if (k < 0 || k - b > 4000) b else k + 1 }; l += "第 ${n++} 段" to (a until b); a = b } }
        cuts = l
    }
    override val title = fallback; override val author = ""; override val chapters = cuts.size; override val cover: ByteArray? = null; override val sizes = LongArray(cuts.size) { cuts[it].second.count().toLong() }
    override val toc = cuts.mapIndexed { i, c -> TocItem(c.first, i, "", 0) }
    override fun chapter(i: Int): List<Block> = cuts[i].let { (t, r) -> raw.substring(r.first, r.last + 1).split("\n").map { it.trim(' ', '\t', '　') }.filter { it.isNotEmpty() }.mapIndexed { k, s -> Block(if (k == 0 && s == t) Block.Kind.H2 else Block.Kind.P, s) } }
    override fun bytes(path: String): ByteArray? = null
}

/** EPUB：其實是一包網頁。照著目錄檔讀，不用任何外部套件。 */
class EpubBook(f: File, fallback: String) : BookText {
    private val zip = ZipFile(f); private val names = zip.entries().asSequence().map { it.name }.toList(); private val low = names.associateBy { it.lowercase() }
    override val title: String; override val author: String; override val toc: List<TocItem>; private val spine: List<String>; private val coverPath: String?
    override val sizes: LongArray; override val chapters: Int
    init {
        if (names.any { it.equals("META-INF/rights.xml", true) } || text("META-INF/encryption.xml").orEmpty().let { x -> Regex("Algorithm=\"([^\"]+)\"").findAll(x).any { "aes" in it.value.lowercase() } }) { zip.close(); throw LockedBook() }
        val opfPath = Regex("full-path\\s*=\\s*[\"']([^\"']+)").find(text("META-INF/container.xml").orEmpty())?.groupValues?.get(1) ?: names.first { it.endsWith(".opf", true) }
        val opf = text(opfPath).orEmpty(); val base = opfPath.substringBeforeLast('/', "")
        class It(val id: String, val href: String, val type: String, val props: String)
        val items = Regex("<(?:\\w+:)?item\\b([^>]*)>").findAll(opf).map { val a = attrs(it.groupValues[1]); It(a["id"].orEmpty(), join(base, dec(a["href"].orEmpty())), a["media-type"].orEmpty(), a["properties"].orEmpty()) }.toList(); val by = items.associateBy { it.id }
        title = unesc(Regex("<dc:title[^>]*>(.*?)</dc:title>", RegexOption.DOT_MATCHES_ALL).find(opf)?.groupValues?.get(1).orEmpty()).trim().ifBlank { fallback }
        author = Regex("<dc:creator[^>]*>(.*?)</dc:creator>", RegexOption.DOT_MATCHES_ALL).findAll(opf).map { unesc(it.groupValues[1]).trim() }.joinToString("、")
        spine = Regex("<(?:\\w+:)?itemref\\b([^>]*)>").findAll(opf).mapNotNull { by[attrs(it.groupValues[1])["idref"]]?.href }.filter { find(it) != null }.toList().ifEmpty { items.filter { "html" in it.type }.map { it.href } }
        val meta = Regex("<meta\\b([^>]*)>").findAll(opf).map { attrs(it.groupValues[1]) }.firstOrNull { it["name"] == "cover" }?.get("content")
        coverPath = (items.firstOrNull { "cover-image" in it.props } ?: by[meta]?.takeIf { it.type.startsWith("image") } ?: items.firstOrNull { it.type.startsWith("image") && "cover" in (it.id + it.href).lowercase() })?.href
        val ix = spine.withIndex().associate { it.value to it.index }; val list = ArrayList<TocItem>()
        val nav = items.firstOrNull { "nav" in it.props.split(" ") }; val ncx = items.firstOrNull { "ncx" in it.type } ?: items.firstOrNull { it.href.endsWith(".ncx") }
        fun put(t: String, href: String, from: String, d: Int) { val h = dec(href); val p = join(from.substringBeforeLast('/', ""), h.substringBefore('#')); val i = ix[p] ?: ix.entries.firstOrNull { it.key.equals(p, true) }?.value ?: return; if (t.isNotBlank()) list += TocItem(t.trim(), i, h.substringAfter('#', ""), d) }
        if (nav != null) { val h = text(nav.href).orEmpty(); val body = Regex("<nav\\b[^>]*toc[^>]*>(.*?)</nav>", RegexOption.DOT_MATCHES_ALL).find(h)?.groupValues?.get(1) ?: h; var d = -1; Regex("<ol\\b|</ol>|<a\\b([^>]*)>(.*?)</a>", RegexOption.DOT_MATCHES_ALL).findAll(body).forEach { m -> when { m.value.startsWith("<ol") -> d++; m.value.startsWith("</ol") -> d--; else -> put(unesc(m.groupValues[2].replace(Regex("<[^>]+>"), "")), attrs(m.groupValues[1])["href"].orEmpty(), nav.href, d.coerceAtLeast(0)) } } }
        if (list.isEmpty() && ncx != null) { val h = text(ncx.href).orEmpty(); var d = -1; var t = ""; Regex("<navPoint\\b|</navPoint>|<text>(.*?)</text>|<content\\b([^>]*)>", RegexOption.DOT_MATCHES_ALL).findAll(h).forEach { m -> when { m.value.startsWith("<navPoint") -> { d++; t = "" }; m.value.startsWith("</navPoint") -> d--; m.value.startsWith("<text") -> if (d >= 0) t = unesc(m.groupValues[1]); else -> if (d >= 0) put(t, attrs(m.groupValues[2])["src"].orEmpty(), ncx.href, d) } } }
        toc = list; chapters = spine.size; sizes = LongArray(spine.size) { find(spine[it])?.let { n -> zip.getEntry(n).size.coerceAtLeast(1) } ?: 1 }
    }
    override val cover: ByteArray? get() = coverPath?.let { bytes(it) }
    private fun find(p: String): String? = if (zip.getEntry(p) != null) p else low[p.lowercase()]
    override fun bytes(path: String): ByteArray? = find(path)?.let { n -> zip.getInputStream(zip.getEntry(n)).use { it.readBytes() } }
    private fun text(p: String): String? = bytes(p)?.let { b -> val s = String(b, Charsets.UTF_8); val enc = Regex("encoding=[\"']([\\w-]+)").find(s.take(120))?.groupValues?.get(1); if (enc != null && !enc.equals("utf-8", true)) runCatching { String(b, Charset.forName(enc)) }.getOrDefault(s) else s }
    override fun chapter(i: Int): List<Block> = Xhtml.blocks(text(spine[i]).orEmpty()) { join(spine[i].substringBeforeLast('/', ""), dec(it)) }
    override fun close() { runCatching { zip.close() } }

    companion object {
        fun attrs(s: String): Map<String, String> = Regex("([\\w:-]+)\\s*=\\s*(\"[^\"]*\"|'[^']*')").findAll(s).associate { it.groupValues[1] to unesc(it.groupValues[2].drop(1).dropLast(1)) }
        fun join(base: String, rel: String): String { val o = ArrayDeque<String>(); (if (rel.startsWith("/")) rel.drop(1) else if (base.isEmpty()) rel else "$base/$rel").split('/').forEach { if (it == "..") o.removeLastOrNull() else if (it != "." && it.isNotEmpty()) o += it }; return o.joinToString("/") }
        fun dec(s: String): String = if ('%' !in s) s else runCatching { java.net.URLDecoder.decode(s.replace("+", "%2B"), "UTF-8") }.getOrDefault(s)
        private val ENT = mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ", "mdash" to "—", "ndash" to "–", "hellip" to "…", "ldquo" to "“", "rdquo" to "”", "lsquo" to "‘", "rsquo" to "’", "copy" to "©", "reg" to "®", "trade" to "™", "bull" to "•", "middot" to "·", "eacute" to "é", "egrave" to "è", "agrave" to "à", "ccedil" to "ç", "uuml" to "ü", "ouml" to "ö", "auml" to "ä", "times" to "×", "deg" to "°", "emsp" to "　", "ensp" to " ", "thinsp" to " ", "shy" to "", "laquo" to "«", "raquo" to "»")
        private val REF = Regex("&(#x[0-9a-fA-F]+|#[0-9]+|[a-zA-Z]+);")
        fun unesc(s: String): String = if ('&' !in s) s else REF.replace(s) { m -> val k = m.groupValues[1]; when { k.startsWith("#x") -> cp(k.drop(2).toIntOrNull(16)); k.startsWith("#") -> cp(k.drop(1).toIntOrNull()); else -> ENT[k] ?: m.value } }
        private fun cp(n: Int?): String = if (n == null || n !in 1..0x10FFFF) "" else String(Character.toChars(n))
    }
}

/** 把網頁變成一段一段，只留讀書需要的東西：段落、標題、圖、粗體斜體 */
object Xhtml {
    private val TAG = Regex("<!--.*?-->|<!\\[CDATA\\[(.*?)]]>|<(/?)([a-zA-Z][\\w:-]*)([^>]*?)(/?)>|<[!?][^>]*>", RegexOption.DOT_MATCHES_ALL)
    private val BLOCK = setOf("p", "div", "section", "article", "blockquote", "li", "h1", "h2", "h3", "h4", "h5", "h6", "tr", "table", "ul", "ol", "dl", "dt", "dd", "figure", "figcaption", "header", "footer", "aside", "pre", "center", "body", "nav")
    fun blocks(html: String, at: (String) -> String): List<Block> {
        val body = html.indexOf("<body").let { if (it < 0) html else html.substring(it) }; val out = ArrayList<Block>(); val sb = StringBuilder(); val marks = ArrayList<Mark>(); val ids = ArrayList<String>()
        val kinds = ArrayList<Pair<String, Block.Kind>>(); var bold = 0; var ital = 0; var sup = 0; var skip = 0; var from = 0; var pre = 0
        fun close() { if (sb.length > from && (bold > 0 || ital > 0 || sup > 0)) marks += Mark(from, sb.length, bold > 0, ital > 0, sup > 0); from = sb.length }
        fun flush() {
            close(); val k = kinds.lastOrNull()?.second ?: Block.Kind.P; var t = sb.toString(); val lead = t.length - t.trimStart(' ', '\n', '\t', '　').length; t = t.trim(' ', '\n', '\t', '　')
            if (t.isNotEmpty()) { out += Block(k, t, marks.map { Mark((it.a - lead).coerceIn(0, t.length), (it.b - lead).coerceIn(0, t.length), it.bold, it.italic, it.sup) }.filter { it.b > it.a }, ids = ids.toList()); ids.clear() }; sb.clear(); marks.clear(); from = 0
        }
        fun add(s: String) { if (skip > 0 || s.isEmpty()) return; val u = EpubBook.unesc(s); if (pre > 0) { sb.append(u); return }; for (c in u) { if (c == '\n' || c == '\t' || c == ' ' || c == '\r') { if (sb.isNotEmpty() && sb.last() != ' ' && sb.last() != '\n') sb.append(' ') } else sb.append(c) } }
        var p = 0
        for (m in TAG.findAll(body)) {
            add(body.substring(p, m.range.first)); p = m.range.last + 1; val n = m.groupValues[3].lowercase().substringAfter(':'); if (n.isEmpty()) { if (m.groupValues[1].isNotEmpty()) add(m.groupValues[1]); continue }
            val end = m.groupValues[2] == "/"; val self = m.groupValues[5] == "/"; val at0 = m.groupValues[4]
            if (n in setOf("script", "style", "head", "title", "rt", "rp", "svg")) { if (n == "svg" && !end) { }; if (n != "svg") { if (end) skip = (skip - 1).coerceAtLeast(0) else if (!self) skip++ }; continue }
            if (!end && "id=" in at0) EpubBook.attrs(at0)["id"]?.let { ids += it }
            when (n) {
                "br" -> if (skip == 0) sb.append('\n')
                "hr" -> { flush(); out += Block(Block.Kind.RULE, "") }
                "img", "image" -> { val a = EpubBook.attrs(at0); val s = a["src"] ?: a["xlink:href"] ?: a["href"]; if (s != null && !s.startsWith("data:") && !s.startsWith("http")) { flush(); out += Block(Block.Kind.IMG, a["alt"].orEmpty(), img = at(s), ids = ids.toList()); ids.clear() } }
                "b", "strong" -> { close(); if (end) bold = (bold - 1).coerceAtLeast(0) else if (!self) bold++ }
                "i", "em", "cite" -> { close(); if (end) ital = (ital - 1).coerceAtLeast(0) else if (!self) ital++ }
                "sup" -> { close(); if (end) sup = (sup - 1).coerceAtLeast(0) else if (!self) sup++ }
                in BLOCK -> { flush(); if (n == "pre") pre = if (end) 0 else 1
                    val k = when (n) { "h1" -> Block.Kind.H1; "h2" -> Block.Kind.H2; "h3", "h4", "h5", "h6" -> Block.Kind.H3; "blockquote" -> Block.Kind.QUOTE; "li" -> Block.Kind.LI; "pre" -> Block.Kind.PRE; else -> kinds.lastOrNull()?.second?.takeIf { it == Block.Kind.QUOTE || it == Block.Kind.LI } ?: Block.Kind.P }
                    if (end) { val i = kinds.indexOfLast { it.first == n }; if (i >= 0) while (kinds.size > i) kinds.removeAt(kinds.size - 1) } else if (!self) kinds += n to k }
            }
        }
        if (p < body.length) add(body.substring(p)); flush(); return out
    }
}
