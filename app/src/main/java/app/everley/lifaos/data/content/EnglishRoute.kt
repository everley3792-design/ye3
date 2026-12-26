// File: app/src/main/java/app/everley/lifaos/data/content/EnglishRoute.kt
package app.everley.lifaos.data.content

import kotlin.random.Random

/** 今天的一站。[kind] words／read／hear／shadow／use／talk／scene／write／rule；[ref] 是內容的名字 */
class Stop1(val kind: String, val title: String, val sub: String, val ref: String, val icon: String, val mins: Int)
/** 寫作檢查找到的一處：你寫的、比較好的、為什麼 */
class Fix1(val found: String, val better: String, val why: String)

object EnglishRoute {
    private val WORD = Regex("[A-Za-z']+")
    private fun stems(t: String): Set<String> = WORD.findAll(t.lowercase()).flatMap { EnglishPack.bases(it.value).asSequence() }.toSet()
    /** 這篇裡有哪些你正在學的字 */
    fun shared(text: String, learning: Set<String>): List<String> { if (learning.isEmpty()) return emptyList(); val s = stems(text); return learning.filter { it in s } }

    /**
     * 三站：複習、輸入、輸出。[size] 3、10、25 分鐘。沒做完不累積，隔幾天回來也只有一天的量。
     * 短文優先挑「有你正在學的字」又還沒讀過的；輸出每天換一種。
     */
    fun plan(day: Long, size: Int, pack: EnglishPack.Pack, learning: Set<String>, done: Set<String>): List<Stop1> {
        val r = Random(day * 131 + 7); fun <T> List<T>.day(k: Int): T? = if (isEmpty()) null else this[Math.floorMod(day.toInt() + k, size)]
        val n = when { size <= 3 -> 8; size <= 10 -> 15; else -> 30 }
        val a = Stop1("words", "複習 $n 張", "快要忘記的先來", "$n", "cards", if (size <= 3) 1 else if (size <= 10) 3 else 8)
        val open = pack.reads.filter { it.title !in done }.ifEmpty { pack.reads }
        val best = open.maxByOrNull { shared(it.text, learning).size * 10 + r.nextInt(6) }
        val b = if (size <= 3 || day % 3 == 0L && size <= 10) pack.hear.day(0)?.let { if (day % 2 == 0L) Stop1("hear", "聽寫三句", "聽到什麼就寫什麼", it, "ear", 1) else Stop1("shadow", "跟讀三句", "先聽，再跟著說", it, "mic", 1) }
        else best?.let { val k = shared(it.text, learning); Stop1("read", it.title, if (k.isNotEmpty()) "有你正在學的 ${k.take(3).joinToString("、")}" + (if (k.size > 3) "……共 ${k.size} 個" else "") else "${it.level}・${it.words} 字", it.title, "book", if (size <= 10) 4 else 8) }
        val w = learning.sorted().let { if (it.isEmpty()) null else it[Math.floorMod(day.toInt() * 7, it.size)] }
        val c = when { size <= 3 || w != null && day % 3 == 1L -> Stop1("use", if (w == null) "寫一句今天" else "用「$w」寫一句", "這一站最容易跳過，也最有用", w.orEmpty(), "feather", 1)
            size <= 10 -> if (day % 3 == 2L) pack.scenes.day(0)?.let { Stop1("scene", it.title, it.about, it.title, "chat", 3) } else pack.talk.day(0)?.let { Stop1("talk", "說一分鐘", it, it, "mic", 3) }
            day % 2 == 0L -> pack.write.day(0)?.let { Stop1("write", it.title, it.ask, it.title, "feather", 12) }; else -> pack.talk.day(3)?.let { Stop1("talk", "說一分鐘", it, it, "mic", 4) } }
        return listOfNotNull(a, b, c)
    }

    // ───────── 每月一次的小測 ─────────
    class Item(val part: String, val ask: String, val picks: List<String>, val right: Int, /** 要唸出來的句子 */ val say: String = "")
    /** 單字 12、聽力 5、文法 8。同一個月每次打開都一樣，下個月換一份。 */
    fun test(month: Int, pack: EnglishPack.Pack): List<Item> {
        val r = Random(month * 977 + 13); val o = ArrayList<Item>()
        pack.words.shuffled(r).take(12).forEach { w -> val alt = pack.words.filter { it.pos == w.pos && it.word != w.word && it.zh != w.zh }.shuffled(r).take(3).map { it.zh }; val l = (alt + w.zh).shuffled(r); o += Item("字", w.word, l, l.indexOf(w.zh)) }
        pack.hear.shuffled(r).take(5).forEach { s -> val alt = twist(s, r, pack); val l = (alt + s).shuffled(r); o += Item("聽", "剛剛唸的是哪一句？", l, l.indexOf(s), s) }
        pack.rules.flatMap { x -> x.quiz.map { x to it } }.shuffled(r).distinctBy { it.first.title }.take(8).forEach { (_, q) -> o += Item("句型", q.ask, q.picks, q.right) }
        return o
    }
    private val SWAP = listOf("can't" to "can", "didn't" to "did", "before" to "after", "on" to "in", "she" to "he", "She" to "He", "He" to "She", "he" to "she", "was" to "is", "is" to "was", "had" to "has", "have" to "had", "I'd" to "I've", "I'll" to "I'd", "it" to "them", "We" to "They", "They" to "We", "your" to "her", "my" to "his", "could" to "would", "would" to "could", "more" to "less", "to" to "for", "It's" to "It was", "You" to "I", "I" to "We", "There's" to "There was", "last" to "next", "next" to "last", "until" to "before", "up" to "down", "so" to "too", "this" to "that", "left" to "lent", "one" to "none", "all" to "always", "just" to "still", "about" to "above", "and" to "but", "for" to "from", "with" to "without")
    /** 只差一兩個字的句子，才聽得出有沒有真的聽到 */
    fun twist(s: String, r: Random, pack: EnglishPack.Pack): List<String> {
        val w = s.split(' '); val can = w.indices.flatMap { i -> SWAP.filter { it.first == w[i].trimEnd('.', ',', '?') }.map { i to it.second } }.shuffled(r); val o = LinkedHashSet<String>()
        can.forEach { (i, x) -> if (o.size < 2) o += w.mapIndexed { k, a -> if (k == i) x + a.drop(a.trimEnd('.', ',', '?').length) else a }.joinToString(" ") }
        var k = 0; while (o.size < 2 && k < 40) { pack.hear[r.nextInt(pack.hear.size)].let { if (it != s) o += it }; k++ }
        return o.toList()
    }
    /** 哪一塊可以多練一點 */
    fun advice(got: Map<String, Float>): Pair<String, String> { val low = got.minByOrNull { it.value } ?: return "" to ""; if (low.value >= 0.85f) return "" to "三塊都很穩。可以挑 C1 的短文，或把口說的時間拉長。"
        return when (low.key) { "字" -> "words" to "單字最有空間。每天的複習維持就好，看到眼熟的字先猜再翻。"; "聽" -> "hear" to "聽力最有空間。聽寫放慢到 0.7 聽一次，再用平常的速度聽一次。"; else -> "rule" to "句型最有空間。挑一個常用的，今天寫一句用到它的話。" } }

    // ───────── 寫作檢查：規則找得到的 ─────────
    private class Rule1(val re: Regex, val better: (MatchResult) -> String, val why: String)
    private fun rx(p: String, b: String, why: String) = Rule1(Regex(p, RegexOption.IGNORE_CASE), { b }, why)
    private val RULES = listOf(
        rx("\\b(advices|informations|furnitures|equipments|homeworks|luggages|knowledges|researches|feedbacks|evidences)\\b", "拿掉 s", "這個字不可數，要說 some … 或 a piece of …"),
        rx("\\b(an advice|an information|a furniture|a luggage|an equipment|a homework|a feedback)\\b", "a piece of … 或 some …", "這個字不可數，前面不放 a／an"),
        rx("\\bi am agree\\b", "I agree", "agree 本身就是動詞"), rx("\\bdiscuss about\\b", "discuss", "discuss 後面直接接事情"), rx("\\bexplain me\\b", "explain to me", "explain 的對象前面要有 to"),
        rx("\\bmarried with\\b", "married to", "和誰結婚用 to"), rx("\\bdepend(s)? of\\b", "depend on", "depend 固定配 on"), rx("\\bgood in (drawing|singing|cooking|english|math)", "good at …", "擅長用 good at"),
        rx("\\bmore (better|easier|faster|bigger|smaller|nicer|older|happier)\\b", "不用 more", "已經是比較級了"), rx("\\blook(ing)? forward to (see|meet|hear|talk|work)\\b", "looking forward to …-ing", "這個 to 是介系詞，後面用 -ing"),
        rx("\\bused to (seeing|living|going|being) [a-z]+ (when i was|before)\\b", "used to + 原形", "以前常常做的事用原形"), rx("\\b(do|did|doing) a mistake\\b", "make a mistake", "犯錯用 make"), rx("\\b(make|made) (my |the )?homework\\b", "do homework", "做功課用 do"),
        rx("\\b(make|made) a photo\\b", "take a photo", "拍照用 take"), rx("\\bopen the light\\b", "turn on the light", "開燈用 turn on"), rx("\\bclose the light\\b", "turn off the light", "關燈用 turn off"), rx("\\b(people|children|police) (is|was|has)\\b", "are／were／have", "這些字是複數"),
        rx("\\b(he|she|it) (don't|have|go|want|like|make|say|need)\\b", "動詞加 s，或 doesn't", "第三人稱單數，現在式"), rx("\\bi (is|are|was been)\\b", "I am／I was", "I 用 am"), rx("\\b(everyone|everybody|nobody|someone) (are|were|have)\\b", "is／was／has", "看起來很多人，文法上是單數"),
        rx("\\b(didn't|did not|don't|doesn't) (went|saw|had|made|took|came|knew|got|said|felt|wanted|liked)\\b", "後面用原形", "助動詞已經帶時態了"), rx("\\b(must|can|should|could|will|would) to [a-z]+", "拿掉 to", "這些助動詞後面直接接原形"),
        rx("\\bsince (two|three|four|five|six|ten|many|several) (days|weeks|months|years)\\b", "for …", "一段長度用 for，起點用 since"), rx("\\bin (monday|tuesday|wednesday|thursday|friday|saturday|sunday)\\b", "on …", "星期幾用 on"), rx("\\bin the last night\\b", "last night", "last night 前面不用介系詞"),
        rx("\\bsuggest(ed)? me to\\b", "suggested that I …／suggested …-ing", "suggest 後面不接人加 to"), rx("\\benjoy to [a-z]+", "enjoy …-ing", "enjoy 後面用 -ing"), rx("\\b(avoid|finish) to [a-z]+", "… -ing", "這個動詞後面用 -ing"), rx("\\balthough\\b[^.!?]*\\bbut\\b", "二選一：although 或 but", "中文會說「雖然…但是」，英文只留一個"),
        rx("\\bbecause\\b[^.!?]*, so\\b", "二選一：because 或 so", "「因為…所以」英文只留一個"), rx("\\bthe most (best|biggest|easiest|happiest)\\b", "不用 most", "已經是最高級了"), rx("\\bvery (perfect|excellent|unique|amazing|terrible|huge)\\b", "absolutely …", "這種字已經到頂了，用 absolutely"),
        rx("\\bcoulda?n't of\\b|\\b(should|would|could|must) of\\b", "… have", "聽起來像 of，其實是 have"), rx("\\btheir is\\b|\\btheir are\\b", "there is／there are", "their 是「他們的」"), rx("\\byour welcome\\b", "you're welcome", "you're＝you are"), rx("\\bits (a|the|very|so|not|been)\\b", "it's", "it's＝it is；its＝牠的"),
        Rule1(Regex("\\b([a-z]{2,}) \\1\\b", RegexOption.IGNORE_CASE), { it.groupValues[1] }, "同一個字連續寫了兩次"),
    )
    private val SOUND_AN = Regex("\\ba ([aeio]\\w+)", RegexOption.IGNORE_CASE); private val SOUND_A = Regex("\\ban (?:(?:uni|use|euro|one)\\w*|[bcdfgjklmnpqrstvwxyz][a-z]+)", RegexOption.IGNORE_CASE)
    private val OK_TWICE = setOf("had", "that", "very", "so", "no", "bye", "really")
    fun check(t: String): List<Fix1> {
        val o = ArrayList<Fix1>()
        RULES.forEach { r -> r.re.findAll(t).take(3).forEach { m -> if (!(r.why.startsWith("同一個字") && m.groupValues[1].lowercase() in OK_TWICE)) o += Fix1(m.value.take(46), r.better(m), r.why) } }
        SOUND_AN.findAll(t).filter { m -> val x = m.groupValues[1].lowercase(); !x.startsWith("one") && !x.startsWith("eu") && !x.startsWith("once") }.take(3).forEach { o += Fix1(it.value, "an ${it.groupValues[1]}", "母音開頭的音用 an") }
        SOUND_A.findAll(t).filter { m -> val x = m.value.drop(3).lowercase(); !x.startsWith("hour") }.take(3).forEach { o += Fix1(it.value, "a ${it.value.drop(3)}", "子音開頭的音用 a") }
        if (Regex("\\bi\\b").containsMatchIn(t.replace("i.e.", ""))) o += Fix1("i", "I", "單獨的 I 永遠大寫")
        Regex("(?:^|[.!?]\\s+)([a-z]\\w*)").findAll(t).filter { it.groupValues[1] != "i" }.take(2).forEach { o += Fix1(it.groupValues[1], it.groupValues[1].replaceFirstChar { c -> c.uppercase() }, "句子開頭大寫") }
        if (t.trim().length > 20 && t.trim().last() !in ".!?\"”’)…") o += Fix1("最後一句", "加句點", "句子要有結尾")
        t.split(Regex("(?<=[.!?])\\s+")).filter { it.split(' ').size > 32 }.take(2).forEach { o += Fix1(it.take(34) + "…", "拆成兩句", "太長了，讀的人會喘不過氣") }
        return o.distinctBy { it.found.lowercase() + it.why }
    }
    private val PLAIN = listOf("very" to "really tired → exhausted、very big → enormous", "good" to "great、solid、rewarding", "nice" to "lovely、kind、charming", "thing" to "把它的名字寫出來", "things" to "把它們的名字寫出來", "said" to "whispered、admitted、replied", "beautiful" to "striking、graceful、luminous", "happy" to "delighted、content、cheerful", "sad" to "gloomy、heartbroken、low")
    /** 重複太多次的平常字，可以換什麼 */
    fun plain(t: String): List<Fix1> { val w = WORD.findAll(t.lowercase()).groupingBy { it.value }.eachCount(); return PLAIN.filter { (w[it.first] ?: 0) >= 2 }.map { Fix1("${it.first} × ${w[it.first]}", it.second, "換一個更準的") } }
}
