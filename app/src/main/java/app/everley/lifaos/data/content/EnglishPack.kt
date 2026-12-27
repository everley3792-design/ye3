// File: app/src/main/java/app/everley/lifaos/data/content/EnglishPack.kt
package app.everley.lifaos.data.content

/** 英文教材（assets/english.txt）：B2 到 C1，全部自己寫的。 */
object EnglishPack {
    class Word(val word: String, val pos: String, val zh: String, val pairs: List<String>, val line: String, val family: List<String>)
    class Quiz(val ask: String, val picks: List<String>, val right: Int)
    class Read(val title: String, val level: String, val text: String, val quiz: List<Quiz>) { val words: Int get() = text.split(" ").size }
    class Write(val title: String, val ask: String, val checks: List<String>)
    class Rule(val title: String, val note: String, val lines: List<String>, val quiz: List<Quiz>)
    class Say(val text: String, val note: String)
    class Turn(val her: String, val picks: List<Say>)
    class Scene(val title: String, val about: String, val turns: List<Turn>)
    class Pack(val words: List<Word>, val reads: List<Read>, val hear: List<String>, val talk: List<String>, val write: List<Write>, val rules: List<Rule>, val scenes: List<Scene>)
    /** 用到的時候才讀，開 App 不用等它 */
    @Volatile var source: (() -> String)? = null
    val pack: Pack by lazy { runCatching { parse(source!!()) }.getOrDefault(Pack(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())) }

    /** 背熟單字才會一篇一篇打開的 */
    @Volatile var extra: (() -> String)? = null
    val bonus: List<Read> by lazy { runCatching { parse(extra!!()).reads }.getOrDefault(emptyList()) }

    fun parse(raw: String): Pack {
        val sec = HashMap<String, MutableList<String>>(); var cur = ""
        raw.lines().forEach { l -> if (l.startsWith("#")) cur = l.drop(1).trim() else if (l.isNotBlank()) sec.getOrPut(cur) { ArrayList() } += l }
        fun q(l: String): Quiz { val a = l.drop(1).split("|"); return Quiz(a[0], a.subList(1, a.size - 1), a.last().trim().toInt()) }
        /** 一篇後面跟著幾題 */
        fun <T> group(l: List<String>, make: (List<String>, List<Quiz>) -> T): List<T> { val o = ArrayList<Pair<String, ArrayList<Quiz>>>(); l.forEach { if (it.startsWith("?")) o.last().second += q(it) else o += it to ArrayList() }; return o.map { (h, z) -> make(h.split("|"), z) } }
        val scenes = ArrayList<Scene>(); var head: List<String>? = null; var turns = ArrayList<Turn>()
        sec["scene"].orEmpty().forEach { l -> val a = l.split("|"); if (a.none { "*" in it }) { head?.let { scenes += Scene(it[0], it[1], turns) }; head = a; turns = ArrayList() } else turns += Turn(a[0], a.drop(1).map { s -> Say(s.substringBefore("*").trim(), s.substringAfter("*").trim()) }) }
        head?.let { scenes += Scene(it[0], it[1], turns) }
        return Pack(
            sec["words"].orEmpty().map { l -> val a = l.split("|"); Word(a[0], a[1], a[2], a[3].split(";").map { it.trim() }.filter { it.isNotEmpty() }, a[4], a.getOrElse(5) { "" }.split(",").map { it.trim() }.filter { it.isNotEmpty() }) },
            group(sec["read"].orEmpty()) { h, z -> Read(h[0], h[1], h[2], z) }, sec["hear"].orEmpty(), sec["talk"].orEmpty(),
            sec["write"].orEmpty().map { l -> val a = l.split("|"); Write(a[0], a[1], a[2].split(";").map { it.trim() }) },
            group(sec["grammar"].orEmpty()) { h, z -> Rule(h[0], h[1], h[2].split(";").map { it.trim() }, z) }, scenes,
        )
    }

    private val ODD = mapOf("cling" to "clung", "creep" to "crept", "flee" to "fled", "foresee" to "foresaw", "kneel" to "knelt", "overcome" to "overcame", "shrink" to "shrank", "strike" to "struck", "sweep" to "swept", "weave" to "wove", "fall" to "fell", "leave" to "left", "let" to "let", "make" to "made", "lose" to "lost", "run" to "ran", "take" to "took", "get" to "got", "put" to "put", "go" to "went", "tidy" to "tidied", "vary" to "varies", "defy" to "defied", "cope" to "coping", "dive" to "dived", "jot" to "jotted", "drown" to "drowned", "conjure" to "conjures", "rely" to "relies", "bring" to "brought", "cut" to "cut")
    private fun same(got: String, w: String): Boolean { val g = got.lowercase(); val stem = if (w.length > 3) w.dropLast(if (w.endsWith("e") || w.endsWith("y")) 1 else 0) else w; return g == w || ODD[w] == g || g.startsWith(stem) && g.length <= w.length + 4 || w in bases(g) }
    /** 例句挖空：把那個字（包含變化形、片語）換成底線；找不到就回 null */
    fun hole(line: String, word: String): Pair<String, String>? {
        val w = word.lowercase().trim().split(' ').filter { it.isNotEmpty() }; if (w.isEmpty()) return null; val t = Regex("[A-Za-z']+(?:-[A-Za-z]+)*").findAll(line).toList(); if (w.size == 1) { val m = t.firstOrNull { it.value.lowercase() == w[0] } ?: t.firstOrNull { same(it.value, w[0]) } ?: return null; return line.replaceRange(m.range, "＿".repeat(3)) to m.value }
        // 片語：第一個字可以變化，中間可以夾一兩個字（cheers me up）
        for (i in t.indices) { if (!same(t[i].value, w[0])) continue; var k = i; var ok = true; for (x in w.drop(1)) { var j = k + 1; while (j < t.size && j <= k + 3 && t[j].value.lowercase() != x && !(x == "yourself" && t[j].value.endsWith("self"))) j++; if (j >= t.size || j > k + 3) { ok = false; break }; k = j }
            if (ok) { val r = t[i].range.first..t[k].range.last; val got = line.substring(r); if (',' in got || '.' in got) continue; return line.replaceRange(r, "＿".repeat(3)) to got } }
        return null
    }
    /** 查字典的時候先還原：去掉複數、過去式、進行式 */
    fun bases(w0: String): List<String> { val w = w0.lowercase().trim('\'', '’', '-', '.', ',').removeSuffix("'s").removeSuffix("’s"); val o = linkedSetOf(w); if (w.endsWith("ies") && w.length > 4) o += w.dropLast(3) + "y"; if (w.endsWith("es") && w.length > 3) o += w.dropLast(2); if (w.endsWith("s") && !w.endsWith("ss") && w.length > 3) o += w.dropLast(1); if (w.endsWith("ied")) o += w.dropLast(3) + "y"; for (e in listOf("ed", "ing", "er", "est")) if (w.endsWith(e) && w.length > e.length + 2) { val s = w.dropLast(e.length); o += s; o += s + "e"; if (s.length > 2 && s[s.length - 1] == s[s.length - 2]) o += s.dropLast(1) }; if (w.endsWith("ly") && w.length > 4) o += w.dropLast(2); return o.toList() }

    /** 聽寫、跟讀：你的句子和原句差在哪裡。回傳原句的每一個字有沒有對到。 */
    fun compare(goal: String, got: String): List<Pair<String, Boolean>> {
        fun norm(s: String) = s.lowercase().replace('’', '\'').filter { it.isLetterOrDigit() || it == '\'' }
        val a = goal.split(Regex("\\s+")).filter { it.isNotBlank() }; val b = got.split(Regex("\\s+")).map { norm(it) }.filter { it.isNotEmpty() }; val n = a.size; val m = b.size; val t = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) for (j in m - 1 downTo 0) t[i][j] = if (norm(a[i]) == b[j]) t[i + 1][j + 1] + 1 else maxOf(t[i + 1][j], t[i][j + 1])
        val out = ArrayList<Pair<String, Boolean>>(); var i = 0; var j = 0; while (i < n) { if (j < m && norm(a[i]) == b[j] && t[i][j] == t[i + 1][j + 1] + 1) { out += a[i] to true; i++; j++ } else if (j < m && t[i][j + 1] >= t[i + 1][j]) j++ else { out += a[i] to false; i++ } }; return out
    }
}
