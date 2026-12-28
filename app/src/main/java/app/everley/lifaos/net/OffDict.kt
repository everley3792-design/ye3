// File: app/src/main/java/app/everley/lifaos/net/OffDict.kt
package app.everley.lifaos.net

import android.content.Context
import android.util.LruCache
import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.io.InputStream
import java.util.zip.Inflater
import java.util.zip.InflaterInputStream

/**
 * 離線字典。英翻中是 ECDICT（MIT），中翻英是 CC-CEDICT（CC BY-SA 4.0），都先轉成台灣的寫法。
 * 檔案切成一塊一塊壓起來，前面有索引；查一個字只解開一塊，不用等。
 */
object OffDict {
    class Line(val pos: String, val zh: String)
    class Entry(val word: String, val phon: String, val lines: List<Line>, val tags: List<String>, val rank: Int, val forms: Map<Char, String>, val star: String, val defs: List<String>) {
        /** 一行就好的中文 */
        val short: String get() = lines.firstOrNull { it.pos != "網路" }?.zh?.split(", ", "；", "; ")?.take(3)?.joinToString("、") ?: lines.firstOrNull()?.zh.orEmpty().take(24)
        /** 這個字是哪個字的變化形 */
        val base: String get() = forms['0'].orEmpty().takeIf { !it.equals(word, true) }.orEmpty()
        val how: String get() = forms['1'].orEmpty().mapNotNull { HOW[it] }.distinct().joinToString("、")
        val level: String get() = when { "zk" in tags -> "國中"; "gk" in tags -> "高中"; "cet4" in tags || "cet6" in tags || "ky" in tags -> "大學"; else -> "" }
        val exams: List<String> get() = listOfNotNull("TOEFL".takeIf { "toefl" in tags }, "IELTS".takeIf { "ielts" in tags }, "GRE".takeIf { "gre" in tags })
        /** 值不值得背：愈前面愈常用 */
        val common: String get() = when { rank <= 0 -> ""; rank <= 1000 -> "最常用 1000"; rank <= 3000 -> "常用 3000"; rank <= 5000 -> "常用 5000"; rank <= 10000 -> "前一萬"; rank <= 20000 -> "前兩萬"; else -> "少見" }
    }
    class Zh(val word: String, val pinyin: String, val en: List<String>)
    val HOW = mapOf('p' to "過去式", 'd' to "過去分詞", 'i' to "現在分詞", '3' to "第三人稱單數", 'r' to "比較級", 't' to "最高級", 's' to "複數")
    private val POS = Regex("^(n|v|vt|vi|a|adj|ad|adv|prep|conj|pron|num|art|int|interj|aux|abbr|pl|suf|pref|modal|vbl|phr|det)\\. ?"); private val FIELD = Regex("^\\[([^\\]]{1,6})\\] ?")

    private class Pack(val file: String) {
        val keys = ArrayList<String>(); val at = ArrayList<Int>(); val len = ArrayList<Int>(); private var body = 0; private var raw: ByteArray? = null
        private val cache = LruCache<Int, List<String>>(6)
        fun open(c: Context) { if (keys.isNotEmpty()) return
            val s = DataInputStream(c.assets.open("dict/$file").buffered()); s.use { val m = ByteArray(4); it.readFully(m); val h = it.readInt(); it.readInt(); val z = ByteArray(h); it.readFully(z); body = 12 + h; var o = 0
                InflaterInputStream(ByteArrayInputStream(z)).bufferedReader().forEachLine { l -> val i = l.lastIndexOf('\t'); val n = l.substring(i + 1).toInt(); at += o; len += n; o += n; keys += l.substring(0, i) } } }
        private fun bytes(c: Context, i: Int): ByteArray { val out = ByteArray(len[i])
            // 沒壓縮的檔案可以直接跳過去讀；不行的話就從頭略過
            val ok = runCatching { c.assets.openFd("dict/$file").use { f -> f.createInputStream().use { s -> skip(s, body.toLong() + at[i]); DataInputStream(s).readFully(out) } } }.isSuccess
            if (!ok) c.assets.open("dict/$file").use { s -> skip(s, body.toLong() + at[i]); DataInputStream(s).readFully(out) }; return out }
        private fun skip(s: InputStream, n0: Long) { var n = n0; while (n > 0) { val k = s.skip(n); if (k <= 0) { if (s.read() < 0) return; n-- } else n -= k } }
        @Synchronized fun block(c: Context, i: Int): List<String> { cache.get(i)?.let { return it }; val inf = Inflater(true); val l = InflaterInputStream(ByteArrayInputStream(bytes(c, i) + ByteArray(1)), inf).bufferedReader().readLines(); inf.end(); cache.put(i, l); return l }
        /** 這個字可能在哪一塊 */
        fun find(k: String): Int { var a = 0; var b = keys.size - 1; while (a < b) { val m = (a + b + 1) / 2; if (keys[m] <= k) a = m else b = m - 1 }; return a }
        fun rows(c: Context, k: String): List<List<String>> { open(c); if (keys.isEmpty()) return emptyList(); val l = block(c, find(k)); var i = l.binarySearchBy(k) { it.substringBefore('\t') }; if (i < 0) return emptyList(); while (i > 0 && l[i - 1].substringBefore('\t') == k) i--; val out = ArrayList<List<String>>(); while (i < l.size && l[i].substringBefore('\t') == k) out += l[i++].split('\t'); return out }
        /** 以 [pre] 開頭的，最多 [n] 個 */
        fun starts(c: Context, pre: String, n: Int): List<List<String>> { open(c); val out = ArrayList<List<String>>(); var b = find(pre); while (b < keys.size && out.size < n) { val l = block(c, b); var i = l.binarySearchBy(pre) { it.substringBefore('\t') }.let { if (it < 0) -it - 1 else it }; if (i >= l.size && keys.getOrNull(b + 1)?.startsWith(pre) != true) break; while (i < l.size) { if (!l[i].startsWith(pre)) return out; out += l[i].split('\t'); if (out.size >= n) return out; i++ }; b++ }; return out }
    }
    private val en = Pack("en.bin"); private val zh = Pack("zh.bin")

    private fun entry(a: List<String>): Entry { fun g(i: Int) = a.getOrElse(i) { "" }
        val lines = g(3).split("\\n").map { it.trim() }.filter { it.isNotEmpty() }.map { l -> POS.find(l)?.let { m -> Line(name(m.groupValues[1]), l.substring(m.range.last + 1)) } ?: FIELD.find(l)?.let { m -> Line(FIELDS[m.groupValues[1]] ?: m.groupValues[1], l.substring(m.range.last + 1)) } ?: Line("", l) }.filter { it.zh.isNotBlank() }
        val forms = g(6).split('/').mapNotNull { x -> if (x.length > 2 && x[1] == ':') x[0] to x.substring(2) else null }.toMap()
        return Entry(g(1).ifBlank { g(0) }, g(2), lines.sortedBy { when (it.pos) { "網路" -> 2; else -> if (it.pos.isNotBlank() && it.pos !in KNOWN) 1 else 0 } }, g(4).split(' ').filter { it.isNotBlank() }, g(5).toIntOrNull() ?: 0, forms, g(7), g(8).split("\\n").filter { it.isNotBlank() }) }
    private val FIELDS = mapOf("計" to "電腦", "經" to "經濟", "醫" to "醫學", "法" to "法律", "化" to "化學", "機" to "機械", "建" to "建築", "電" to "電學", "農" to "農業", "藥" to "藥學", "地質" to "地質", "數" to "數學", "物" to "物理", "音" to "音樂")
    private val KNOWN = setOf("名詞", "動詞", "及物動詞", "不及物動詞", "形容詞", "副詞", "介系詞", "連接詞", "代名詞", "數詞", "冠詞", "感嘆詞", "助動詞", "縮寫", "複數", "字尾", "字首", "片語")
    private fun name(p: String) = when (p) { "n" -> "名詞"; "v" -> "動詞"; "vt" -> "及物動詞"; "vi" -> "不及物動詞"; "a", "adj" -> "形容詞"; "ad", "adv" -> "副詞"; "prep" -> "介系詞"; "conj" -> "連接詞"; "pron" -> "代名詞"; "num" -> "數詞"; "art", "det" -> "冠詞"; "int", "interj" -> "感嘆詞"; "aux", "modal" -> "助動詞"; "abbr" -> "縮寫"; "pl" -> "複數"; "suf" -> "字尾"; "pref" -> "字首"; else -> "片語" }

    /** 查一個字，照原本的樣子。大小寫都有的時候，拿比較完整的那個 */
    fun get(c: Context, w: String): Entry? = runCatching { en.rows(c, w.trim().lowercase().replace('’', '\'')).map(::entry).maxByOrNull { (if (it.word == w) 500 else 0) + it.lines.sumOf { l -> l.zh.length } + (if (it.rank > 0) 200 else 0) } }.getOrNull()
    /** 變化形也找得到：先照字典寫的，再用規則猜 */
    fun find(c: Context, w: String): Entry? {
        val a = get(c, w) ?: return Dict.tries(w).firstNotNullOfOrNull { t -> if (t == w.lowercase()) null else get(c, t)?.let { up(c, it) } }
        return up(c, a)
    }
    /** 只是變化形的話，回到原形；自己有別的意思的（better、left）留著 */
    private fun up(c: Context, a: Entry): Entry { if (a.base.isBlank()) return a; val b = get(c, a.base) ?: return a; val thin = a.lines.count { it.pos != "網路" } <= 1; return if (thin && (a.rank == 0 || b.rank in 1..a.rank)) b else a }
    /** take 的片語：take off、take in…… */
    fun phrases(c: Context, w: String, max: Int = 10): List<Entry> = runCatching { val k = w.trim().lowercase() + " "; if (k.length < 4) emptyList() else en.starts(c, k, 600).filter { val r = it[0].substring(k.length); r.split(' ').let { x -> x[0] in Dict.AFTER && x.size <= 2 } }.map(::entry).filter { it.lines.isNotEmpty() }.sortedBy { it.word.length }.take(max) }.getOrDefault(emptyList())
    /** 打到一半的提示 */
    fun hint(c: Context, pre: String, max: Int = 8): List<Entry> = runCatching { en.starts(c, pre.trim().lowercase(), 400).map(::entry).sortedBy { if (it.rank > 0) it.rank else 999_999 }.distinctBy { it.word.lowercase() }.take(max) }.getOrDefault(emptyList())
    /** 中文查英文：先找一模一樣的，再找開頭一樣的 */
    fun zh(c: Context, q: String, max: Int = 12): List<Zh> = runCatching { val k = q.trim(); if (k.isEmpty()) emptyList() else (zh.rows(c, k) + zh.starts(c, k, max * 3)).distinct().map { Zh(it[0], it.getOrElse(1) { "" }, it.getOrElse(2) { "" }.split("\\n")) }.take(max) }.getOrDefault(emptyList())

    /** 這一句裡它最像哪一種詞：看前面那個字，猜不到就空白 */
    fun guess(line: String, w: String): String {
        val m = Regex("([A-Za-z']+)[^A-Za-z']+" + Regex.escape(w) + "\\b(?:[^A-Za-z']+([A-Za-z']+))?", RegexOption.IGNORE_CASE).find(line) ?: return ""; val a = m.groupValues[1].lowercase()
        return when (a) { "to", "will", "would", "can", "could", "should", "must", "may", "might", "don't", "doesn't", "didn't", "won't", "can't", "couldn't", "i", "you", "we", "they", "he", "she", "let", "please" -> "動詞"; "a", "an", "the", "my", "your", "his", "her", "its", "our", "their", "this", "that", "these", "those", "some", "any", "no", "every", "each" -> if (m.groupValues[2].isNotBlank() && m.groupValues[2].lowercase() !in STOP) "" else "名詞"; "very", "so", "too", "more", "most", "is", "was", "are", "were", "be", "seems", "looks", "feel", "felt" -> "形容詞"; else -> "" }
    }
    private val STOP = setOf("of", "is", "was", "are", "were", "and", "in", "on", "at", "to", "that", "with", "for", "had", "has", "from", "by", "or", "but", "which", "who", "as")
}
