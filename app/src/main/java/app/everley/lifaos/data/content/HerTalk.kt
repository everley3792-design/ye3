// File: app/src/main/java/app/everley/lifaos/data/content/HerTalk.kt
package app.everley.lifaos.data.content

import app.everley.lifaos.data.repository.TeaBook
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.random.Random

/**
 * 她怎麼聽懂你。看得到最近三十句，分得出「不難過」和「但是有點累」，
 * 「那件事」找得回去；真的聽不懂，就說聽不懂。全部在手機裡判斷，不連網。
 */
object HerTalk {
    class Topic(val k: String, val keys: LinkedHashSet<String> = LinkedHashSet(), var route: String = "", var label: String = "") { val say = ArrayList<String>(); val ask = ArrayList<String>(); val not = ArrayList<String>() }
    /** 對話裡的一句 */
    class Line(val mine: Boolean, val text: String, val minAgo: Long)
    /** 她記得的一件事 */
    class Mem(val id: String, val type: String, val title: String, val raw: String, val day: LocalDate, val until: LocalDate? = null)
    class Found(val topic: Topic, val word: String, val neg: Boolean, val score: Double)
    /** [facts]：主題 → 今天真的發生的事；空字串是「有，但不用填字」 */
    class World(val past: List<Line>, val mems: List<Mem>, val facts: Map<String, Map<String, String>>, val lastTopic: String, val lastWord: String, val lastAgo: Long, val never: Set<String>, val seen: List<String>, val today: LocalDate, val hour: Int)
    class Reply(val lines: List<String>, val kind: String, val word: String = "", /** 主題的頁面 */ val route: String = "", val label: String = "", val heard: Boolean = true, /** 真的有對到一件事，不是順著接話 */ val sure: Boolean = false)

    private var load: (String) -> String = { "" }
    fun init(f: (String) -> String) { load = f }
    private val FILES = listOf("tea_dm1.txt", "tea_dm2.txt", "tea_dm3.txt", "tea_dm4.txt")
    private val EN = FILES + "tea_king.txt" + "tea_class.txt" + "tea_dm_natural.txt"
    private fun lines(): Sequence<String> = FILES.asSequence().flatMap { f -> runCatching { load(f) }.getOrDefault("").lineSequence() }
    val book: Map<String, Topic> by lazy {
        val m = LinkedHashMap<String, Topic>(); var at: Topic? = null
        lines().forEach { l ->
            if (l.isBlank() || l.startsWith("#")) return@forEach
            if (l.startsWith("=")) { val a = l.drop(1).split('|'); at = m.getOrPut(a[0]) { Topic(a[0]) }.also { t -> t.keys += a.getOrElse(1) { "" }.split(',').filter { it.isNotBlank() }; a.getOrNull(2)?.takeIf { it.isNotBlank() }?.let { t.route = it }; a.getOrNull(3)?.takeIf { it.isNotBlank() }?.let { t.label = it } } }
            else at?.let { t -> val s = l.substringBefore('^'); when (s[0]) { '?', '？' -> t.ask += s.drop(1); '-' -> t.not += s.drop(1); else -> t.say += s } }
        }
        // 原本的四百句也一起用
        val mine = HashMap<String, String>(); m.values.forEach { t -> t.keys.forEach { mine[it] = t.k } }; val drop = setOf("你以後的家，窗戶要朝哪邊？", "冰的東西放在手腕上。")
        TeaBook.pack.replies.filter { it.k !in setOf("crisis", "fallback", "photo", "sticker", "voice", "yes", "no") }.forEach { r -> val t = m.getOrPut(r.k) { Topic(r.k) }; t.keys += r.q.filter { mine[it] == null || mine[it] == r.k }; t.say += r.t.filter { it !in t.say && it !in drop } }
        // New natural lines replace generic metaphors for common topics. Keep original keywords/routes.
        var natural:Topic?=null
        runCatching{load("tea_dm_natural.txt")}.getOrDefault("").lineSequence().forEach{line->
            if(line.isBlank()||line.startsWith("#"))return@forEach
            if(line.startsWith("=")){natural=m[line.drop(1)];natural?.let{it.say.clear();it.ask.clear();it.not.clear()}}
            else natural?.let{topic->val zh=line.substringBefore('^');when{zh.startsWith("?")->topic.ask+=zh.drop(1);zh.startsWith("-")->{topic.not+=zh.drop(1)};else->topic.say+=zh}}
        }
        m
    }
    /** 給英文模式用的對照：每一行「中文⇥英文」 */
    fun english(read: (String) -> String): String = EN.joinToString("\n") { f -> runCatching { read(f) }.getOrDefault("").lineSequence().filter { '^' in it }.joinToString("\n") { l ->
        val (z, e) = l.split('^', limit = 2); val zh = if (z[0] == '?' || z[0] == '-') z.drop(1) else z; val first = HashMap<String, Int>(); var n = 0
        HOLE.replace(zh) { h -> first.putIfAbsent(h.value, n); "{${n++}}" } + "\t" + HOLE.replace(e) { h -> "{${first[h.value] ?: 0}}" } } }
    private val HOLE = Regex("\\{[a-z]\\}")
    val count: Int get() = book.values.sumOf { it.say.size + it.ask.size + it.not.size }

    // ───────────── 聽 ─────────────
    private val CUT = Regex("[，,。！!？?；;、\\n…~～]+"); private val TURN = Regex("但是|可是|不過|只是|其實|然而|反而|結果|但(?!願)")
    private val NOT = Regex("(?:不是|沒有|並沒有|並不|不會|不再|不算|沒那麼|不怎麼|不太|不|沒|別)(?:很|太|那麼|真的|覺得|特別|感到|在|想|要|有)?$")
    /** 單一個字很容易聽錯，只有句子很短、或字本身很清楚的時候才算 */
    private val ONE = setOf("累", "餓", "冷", "熱", "睏")
    /** 心裡的事比周圍的事先回 */
    private val FIRST = listOf("selfblame", "alcohol", "conflict", "high", "insomnia", "sick", "anxious", "sad", "angry", "lonely", "quit", "tired", "nothing")
    private val WEAK = setOf("hello", "thanks", "sun", "photo2", "waiting", "herlike", "wish", "test", "silence", "sorry", "good", "want", "holiday", "past", "future", "work", "love", "arlo", "joke")
    fun hear(text: String): List<Found> {
        val out = ArrayList<Found>(); val parts = ArrayList<Pair<String, Double>>()
        text.split(CUT).filter { it.isNotBlank() }.forEach { c -> var last = 0; var w = 1.0; TURN.findAll(c).forEach { m -> parts += c.substring(last, m.range.first) to w; last = m.range.last + 1; w = 1.7 }; parts += c.substring(last) to w }
        // 「……，但是」斷在標點後面的，後半句也比較重
        parts.forEachIndexed { i, (raw, w) -> val c = raw.trim().lowercase(); if (c.isEmpty()) return@forEachIndexed
            val en = TeaEn.hits(c)
            book.values.forEach { t ->
                var best: Found? = null
                t.keys.forEach keys@{ k0 -> val k = k0.lowercase(); val at = c.indexOf(k); if (at < 0) return@keys
                    if (k[0].code < 128 && k.last().code < 128 && (c.getOrNull(at - 1)?.isLetter() == true && c[at - 1].code < 128 || c.getOrNull(at + k.length)?.let { it.isLetter() && it.code < 128 } == true)) return@keys
                    if (k.length == 1 && !(k in ONE && c.length <= 9) && c.length > 4) return@keys
                    val pre = c.substring(0, at); val twin = pre.endsWith("不") && pre.dropLast(1).endsWith(k); val neg = !twin && NOT.containsMatchIn(pre) && !k.startsWith("不") && !k.startsWith("沒")
                    val s = (k.length + 0.6) * w * (1 + i * 0.04) + (if (t.k in FIRST) 2.0 - FIRST.indexOf(t.k) * 0.08 else 0.0) - (if (t.k in WEAK) 0.9 else 0.0) - (if (neg) 1.4 else 0.0) + (if (t.k == "ate") 0.7 else 0.0)
                    if (best == null || s > best!!.score) best = Found(t, k0, neg, s) }
                en[t.k]?.let { n -> val s = n * 0.7 * w + (if (t.k in FIRST) 2.0 else 0.0); if (best == null || s > best!!.score) best = Found(t, t.k, false, s) }
                best?.let { out += it }
            } }
        return out.sortedByDescending { it.score }.distinctBy { it.topic.k }
    }

    // ───────────── 記得 ─────────────
    private val FILL = Regex("你還記得|還記得|你記得|記不記得|記得|是不是|上禮拜|上星期|上週|上次|之前|前幾天|昨天|那天|說過|說|提過|講過|跟你|我|你|的|嗎|呢|吧|了|想要|想|要|那個|這個|那件事|事情|事|什麼|啥|哪")
    private fun grams(s: String): Set<String> { val t = s.replace(Regex("[^\\p{L}\\p{N}]"), "").lowercase(); return if (t.length < 2) setOf(t).filter { it.isNotEmpty() }.toSet() else t.windowed(2).toSet() }
    fun asksMemory(t: String): Boolean = Regex("(還記得|記不記得|你記得).+|我(上次|之前|上禮拜|上週).*(說|講)(過|了)?(什麼|啥)").containsMatchIn(t) || Regex("(?i)do you remember|what did i (?:say|tell)").containsMatchIn(t)
    fun recall(t: String, w: World): Mem? {
        val core = t.replace(FILL, "").replace(Regex("[^\\p{L}\\p{N}]"), ""); if (core.isEmpty()) return w.mems.firstOrNull(); val q = grams(core)
        fun score(s: String): Double { if (core.length == 1) return if (core in s) 1.0 else 0.0; val g = grams(s); return if (g.isEmpty()) 0.0 else q.count { it in g }.toDouble() / q.size }
        val m = w.mems.maxByOrNull { score(it.raw) }?.takeIf { score(it.raw) >= 0.34 }
        val p = w.past.filter { it.mine && it.minAgo > 5 && !asksMemory(it.text) }.maxByOrNull { score(it.text) }?.takeIf { score(it.text) >= 0.4 }
        return m ?: p?.let { Mem("", "said", it.text, it.text, w.today.minusDays(it.minAgo / 1440)) }
    }
    fun daysAgo(d: LocalDate, today: LocalDate): String { val n = ChronoUnit.DAYS.between(d, today); return when { n <= 0 -> "今天"; n == 1L -> "昨天"; n == 2L -> "前天"; n < 7 -> "$n 天前"; else -> "${d.monthValue} 月 ${d.dayOfMonth} 日" } }

    private class Rule(val type: String, val rx: Regex)
    private val KEEP = listOf(
        Rule("like", Regex("我(?:最|很|超|真的|蠻|滿|一直)*(?:喜歡|愛|著迷於?)(?!你|妳)([^，。！？!?]{2,16})")), Rule("dislike", Regex("我(?:最|很|超|真的|一直)*(?:討厭|不喜歡|不敢吃|不吃|怕)(?!你|妳|自己)([^，。！？!?]{2,16})")),
        Rule("plan", Regex("我(?:們)?(?:最近|一直|好|也|真的|其實|之後|以後|明年|今年)*(?:打算|計畫|準備|決定|之後要|以後要|想要|想去|想學|想試|想|正在考慮)([^，。！？!?]{2,18})")), Rule("plan", Regex("(?:明天|後天|下週|下禮拜|這週末|下個月|過年)(?:我)?(?:要|會|得)([^，。！？!?]{2,18})")),
    )
    private val SKIP = Regex("^(?:你|妳|睡|哭|死|吐|知道|問|說|休息一下|一個人|回家|要|起來|尿)|嗎|什麼|怎麼|不起來"); private val TENDER = Regex("藥|醫|病|憂鬱|躁|恐慌|諮商|身心|酒|爸|媽|家人|吵架|罵|打我|負債|借錢|體重|減肥|性")
    class Note(val type: String, val title: String, /** 健康和家裡的事，要你點頭才記 */ val tender: Boolean)
    fun notes(t: String): Note? {
        if (t.length > 60 || t.endsWith("？") || t.endsWith("?") || TeaBook.needsCare(t)) return null
        for (r in KEEP) { val g = r.rx.find(t)?.groupValues?.get(1)?.trim()?.removeSuffix("了")?.removeSuffix("喔")?.removeSuffix("啊") ?: continue; if (g.length < 2 || SKIP.containsMatchIn(g)) continue; return Note(r.type, g, TENDER.containsMatchIn(t)) }
        return null
    }

    // ───────────── 說 ─────────────
    private val YES = Regex("^(?:對+啊?|有+啊?|嗯+|好+啊?|好的|可以|會|是|是啊|當然|沒錯|要|想|應該吧|yes|yeah|yep|ok|okay|sure)[。！!～~喔啊呀了的]*$", RegexOption.IGNORE_CASE)
    private val NO = Regex("^(?:沒有+|沒|不+|不是|不用|不要|不想|還沒|不會|算了|no|nope|nah|not yet)[。！!～~喔啊呀了的]*$", RegexOption.IGNORE_CASE); private val DUNNO = Regex("^(?:我?不知道|我?不確定|再看看|都可以|隨便|不曉得|看情況|可能吧|也許|idk|not sure|maybe|i don'?t know)[。！!～~喔啊呀耶欸]*$", RegexOption.IGNORE_CASE)
    private val POINT = Regex("那件事|這件事|那個|那隻|另外那|剛剛那|剛才說|後來呢|繼續|然後"); private val SCRIPT = Regex("(?i)你是(?:不是)?(?:真的|假的|ai|機器人|程式|電腦)|是(?:不是)?ai|真的是你嗎|這是ai|are you (?:real|an? ai|a bot)")
    private val DAY = Regex("今天(?:我)?(?:做|過)了什麼|我今天(?:怎麼樣|如何|做了)|你知道我今天|猜我今天|what did i do today", RegexOption.IGNORE_CASE); private val LIST = Regex("你(?:都)?記得(?:我)?(?:哪些|什麼)|記憶本|what do you remember", RegexOption.IGNORE_CASE)
    private val PET = Regex("兔|(?i)momo|lingo|牠"); private val NOEAT = Regex("(?:不|沒|都沒|沒有|一直沒)(?:怎麼|太)?(?:吃|便便|大便|上廁所|嗯嗯)|拉肚子|軟便|歪頭|站不穩|抽搐|流血|沒精神|不動"); private val HEAT = Regex("喘|中暑|癱|流口水")

    private fun like(a: String, b: String): Double { val x = grams(a); val y = grams(b); if (x.isEmpty() || y.isEmpty()) return 0.0; val n = x.count { it in y }; return n.toDouble() / (x.size + y.size - n) }
    private fun pick(l: List<String>, w: World, r: Random): String? {
        val ok = l.filter { it !in w.never }; if (ok.isEmpty()) return null; val near = w.seen.takeLast(14)
        val a = ok.filter { it !in w.seen }.ifEmpty { ok }; return a.filter { s -> near.none { like(it, s) > 0.45 } }.ifEmpty { a }.random(r)
    }
    private fun of(k: String) = book[k]?.say.orEmpty()
    /** 她沒聽懂的那一段 */
    private fun piece(t: String): String { val c = t.split(CUT).map { it.trim().removePrefix("我").removeSuffix("了").removeSuffix("啊") }.filter { it.length >= 2 }.minByOrNull { kotlin.math.abs(it.length - 5) } ?: t.trim(); return if (c.length > 12) c.take(11) + "…" else c }

    fun reply(text: String, w: World, r: Random): Reply {
        val t = text.trim(); val her = w.past.lastOrNull { !it.mine }?.text.orEmpty(); val asked = her.endsWith("？") || her.endsWith("?") || her.endsWith("嗎"); val warm = w.lastTopic.isNotBlank() && w.lastAgo in 0..90
        fun x(s: String, v: String, d: String = "") = s.replace("{x}", v).replace("{d}", d).replace("{n}", "${w.hour}")
        fun go(k: String, main: String?, word: String, more: String? = null): Reply { val p = book[k]; return Reply(listOfNotNull(main?.let { x(it, word) }, more?.let { x(it, word) }), k, word, p?.route.orEmpty(), p?.label.orEmpty(), sure = true) }
        // 兔子不吃、一直喘：先處理，不聊天
        if (PET.containsMatchIn(t) || w.lastTopic == "rabbit" && w.lastAgo < 30) { if (HEAT.containsMatchIn(t) && PET.containsMatchIn(t)) return Reply(listOfNotNull(of("vetheat").firstOrNull(), pick(of("vetmore"), w, r)), "vet", "兔子", "pets", "牠怪怪的"); if (NOEAT.containsMatchIn(t) && !Regex("不吃.*(?:香菜|紅蘿蔔)|挑食").containsMatchIn(t)) return Reply(listOfNotNull(of("vet").firstOrNull(), pick(of("vetmore"), w, r)), "vet", "兔子", "pets", "牠怪怪的") }
        if (SCRIPT.containsMatchIn(t)) return go("script", pick(of("script"), w, r), "")
        if (LIST.containsMatchIn(t)) return Reply(listOfNotNull(pick(of("memlist"), w, r)), "memlist", route = "tea/memory", label = "打開記憶本")
        if (asksMemory(t)) { val m = recall(t, w); return if (m != null) Reply(listOf(x(pick(of("recall_hit"), w, r) ?: "記得。「{x}」", m.raw.let { if (it.length > 26) it.take(25) + "…" else it }, daysAgo(m.day, w.today))), "recall") else go("recall_miss", pick(of("recall_miss"), w, r), "") }
        if (DAY.containsMatchIn(t)) { val l = w.facts["day"]?.get("x").orEmpty(); return if (l.isBlank()) go("dayempty", pick(of("dayempty"), w, r), "") else go("dayfull", pick(of("dayfull"), w, r), l) }
        val hit = hear(t); val main = hit.firstOrNull { !it.neg && it.score >= 1.5 }
        // 回她剛剛問的那一句
        if (asked && t.length <= 8 && (main == null || main.topic.k in WEAK || main.score < 2.4)) (if (YES.matches(t)) "ans_yes" else if (NO.matches(t)) "ans_no" else if (DUNNO.matches(t)) "ans_unsure" else null)?.let { k ->
            val topic = book[w.lastTopic]?.takeIf { warm && k != "ans_no" }; return Reply(listOfNotNull(pick(of(k), w, r), topic?.takeIf { r.nextInt(100) < 45 }?.let { pick(it.say, w, r) }), w.lastTopic.ifBlank { k }, w.lastWord) }
        val n = notes(t)?.takeIf { !it.tender }
        if (n != null && (main == null || main.score < 2.7 && main.topic.k !in FIRST || n.type == "dislike" && main.topic.k == "angry" && t.length <= 12) && !Regex("^(?:明天|後天|下週|下禮拜)").containsMatchIn(t)) return go(when (n.type) { "like" -> "newlike"; "dislike" -> "newdislike"; else -> "newplan" }, pick(of(when (n.type) { "like" -> "newlike"; "dislike" -> "newdislike"; else -> "newplan" }), w, r), n.title)
        if (main == null) {
            hit.firstOrNull { it.neg && it.topic.not.isNotEmpty() }?.let { return go(it.topic.k, pick(it.topic.not, w, r), it.word) }
            if (POINT.containsMatchIn(t) && warm && w.lastWord.isNotBlank()) return go(w.lastTopic, pick(of("ref"), w, r), w.lastWord)
            // 短短地回答她剛剛問的
            if (asked && t.length <= 4 && warm) return Reply(listOfNotNull(pick(of("ack"), w, r)?.let { x(it, t.trimEnd('。', '！', '!', '.')) }), w.lastTopic, w.lastWord)
            // 還在同一個話題裡：接著問，不裝懂
            if (warm && (t.length > 5 || w.lastAgo < 12)) return Reply(listOfNotNull(pick(if (r.nextInt(100) < 55) of("followany") else book[w.lastTopic]?.ask.orEmpty().ifEmpty { of("followany") }, w, r)?.let { x(it, w.lastWord) }), w.lastTopic, w.lastWord)
            return Reply(listOf(x(pick(of("clarify"), w, r) ?: "「{x}」是什麼？", piece(t))), "clarify", heard = false)
        }
        val k = main.topic.k; val fact = w.facts[k]?.entries?.filter { (f, _) -> of(f).any { it !in w.seen } }?.randomOrNull(r); val useFact = fact != null && r.nextInt(100) < 55
        val first = if (useFact) x(pick(of(fact!!.key), w, r).orEmpty(), fact.value) else pick(main.topic.say, w, r)
        // 還有第二件心裡的事，也回一句；不然就看長短決定要不要問
        val two = hit.firstOrNull { it.topic.k != k && !it.neg && it.topic.k in FIRST && it.score > 3.4 && t.length > 12 }
        val ask = when { k in setOf("night", "bye", "thanks", "praise", "morel", "script") -> null; two != null && r.nextBoolean() -> pick(two.topic.say, w, r)?.let{x(it,two.word)}; r.nextInt(100) < (if (asked) 18 else if (t.length > 14) 62 else 40) -> pick(main.topic.ask, w, r); else -> null }
        return go(k, first, main.word, ask)
    }
}
