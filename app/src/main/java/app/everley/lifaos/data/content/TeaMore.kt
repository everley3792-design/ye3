// File: app/src/main/java/app/everley/lifaos/data/content/TeaMore.kt
package app.everley.lifaos.data.content

import java.time.LocalDate
import kotlin.random.Random

/** 多出來的一則貼文或限動 */
class More1(val art: String, val h: List<Int>, val s: String, val tag: String, val t: String)
/** 連續劇情的一格：第幾天、哪一種、圖、內容；[a] 是她問的時候可以選的（選項、回答、結局） */
class ArcBeat(val day: Int, val kind: String, val art: String, val t: String, val a: List<List<String>>)
class Arc(val id: String, val name: String, val beats: List<ArcBeat>, /** 只在這些季節出現 */ val seasons: List<String> = emptyList()) { val days: Int get() = (beats.maxOfOrNull { it.day } ?: 0) + 1; val ask: ArcBeat? get() = beats.firstOrNull { it.a.isNotEmpty() } }

/** 茶話 15 補上的內容（tea_talk.txt、tea_arcs.txt、tea_more.txt）。純文字，好讀好改。 */
object TeaMore {
    /** 對話樹：巢狀的那一層編號是「上一層.第幾個選項」；c.a 每一項是 [選項, 回答, 幾天後會再提起的一句] */
    fun talks(src: String): List<HerChain> {
        class N(val id: String, val q: String, val a: ArrayList<List<String>> = ArrayList())
        val out = ArrayList<N>(); var top: N? = null; var sub: N? = null; var n = 0
        src.lineSequence().forEach { raw ->
            if (raw.isBlank() || raw.startsWith("#")) return@forEach
            val deep = raw.startsWith("  "); val s = raw.trim()
            if (s.startsWith("@")) {
                val q = s.drop(1)
                if (!deep) { n++; top = N("t$n", q).also { out += it }; sub = null } else top?.let { t -> sub = N("${t.id}.${t.a.size - 1}", q).also { out += it } }
            } else { val p = s.split('|'); val o = listOf(p[0], p.getOrElse(1) { "嗯。" }, p.getOrElse(2) { "" }); (if (deep) sub else { sub = null; top })?.a?.add(o) }
        }
        return out.map { HerChain(it.id, it.q, it.a) }
    }
    private val COND = Regex("^((?:\\[[a-z]+])+)(.*)$", RegexOption.DOT_MATCHES_ALL)
    /** 條件（[rain]、[winter]…）和去掉條件的句子 */
    fun cond(q: String): Pair<Set<String>, String> = COND.find(q)?.let { m -> m.groupValues[1].split('[', ']').filter { it.isNotBlank() }.toSet() to m.groupValues[2] } ?: (emptySet<String>() to q)
    /** 現在可不可以問這一題 */
    fun fits(c: HerChain, season: String, rain: Boolean, weekend: Boolean, night: Boolean): Boolean { if ('.' in c.id) return false; val k = cond(c.q).first; return k.all { when (it) { "rain" -> rain; "weekend" -> weekend; "night" -> night; else -> it == season } } }

    fun arcs(src: String): List<Arc> {
        val out = ArrayList<Arc>(); var id = ""; var name = ""; var se = emptyList<String>(); var beats = ArrayList<ArcBeat>(); var ask: ArrayList<List<String>>? = null
        fun end() { if (id.isNotBlank()) out += Arc(id, name, beats, se); beats = ArrayList() }
        src.lineSequence().forEach { l ->
            if (l.isBlank() || l.startsWith("#")) return@forEach
            if (l.startsWith("%")) { end(); val p = l.drop(1).split('|'); id = p[0]; name = p.getOrElse(1) { "" }; se = p.getOrElse(2) { "" }.split(',').filter { it.isNotBlank() }; ask = null }
            else if (l.startsWith("  ")) { val p = l.trim().split('|'); if (p.size >= 3) ask?.add(p.take(3)) }
            else { val p = l.split('|', limit = 4); if (p.size == 4) { val a = ArrayList<List<String>>(); ask = a; beats += ArcBeat(p[0].toIntOrNull() ?: 0, p[1], p[2], p[3], a) } }
        }
        end(); return out
    }
    private val PICK = Regex("\\{選\\|([^}]*)\\}")
    /** 把 {選|…} 換成你選的結局；沒選就用寫好的那一句 */
    fun ending(t: String, pick: String): String = PICK.replace(t) { pick.ifBlank { it.groupValues[1] } }

    /** 從哪一天開始排。每一輪的順序不同，中間隔 2～4 天平常的日子。 */
    private val DAY0: LocalDate = LocalDate.of(2026, 12, 21)
    /** 這一天是哪一個故事的第幾天；平常的日子回 null */
    fun season(d: LocalDate): String = when (d.monthValue) { 3, 4, 5 -> "spring"; 6, 7, 8 -> "summer"; 9, 10, 11 -> "autumn"; else -> "winter" }
    fun arcOn(d: LocalDate, all: List<Arc>): Pair<Arc, Int>? {
        if (all.isEmpty()) return null
        var x = DAY0; if (d < x) return null; var round = 0
        while (true) {
            val r = Random(4099 + round * 31)
            for (a in all.shuffled(r)) { if (a.seasons.isNotEmpty() && season(x) !in a.seasons) continue; val end = x.plusDays(a.days.toLong()); if (d < end) return a to java.time.temporal.ChronoUnit.DAYS.between(x, d).toInt(); x = end.plusDays(2L + r.nextInt(3)); if (d < x) return null }
            round++
        }
    }
    /** 故事這一天的動靜；slot 是「故事編號:第幾格」 */
    fun arcBeats(d: LocalDate, all: List<Arc>): List<Beat> { val (a, n) = arcOn(d, all) ?: return emptyList(); val r = Random(d.toEpochDay() * 13 + 3); return a.beats.withIndex().filter { it.value.day == n }.mapIndexed { i, (k, b) -> Beat((when (b.kind) { "dm" -> 1100; "note" -> 640; "story" -> 960; else -> 1010 }) + i * 40 + r.nextInt(0, 60), "arc", "brew", k, "${a.id}:$k") } }

    class Pack(val posts: List<More1>, val stories: List<More1>, val tone: Map<String, List<String>>, val duet: List<List<String>>, val calls: List<HerCall>, val sit: Map<String, List<String>>)
    fun pack(src: String): Pack {
        val posts = ArrayList<More1>(); val stories = ArrayList<More1>(); val tone = LinkedHashMap<String, List<String>>(); val duet = ArrayList<List<String>>(); val calls = ArrayList<HerCall>(); val sit = LinkedHashMap<String, MutableList<String>>(); var at = ""
        var head: List<String>? = null; var lines = ArrayList<CallLine>()
        fun end() { head?.let { h -> calls += HerCall(h[0], h[1], h[2], h[3], h[4], h[5], lines) }; head = null; lines = ArrayList() }
        src.lineSequence().forEach { l ->
            if (l.isBlank() || l.startsWith("#")) return@forEach
            if (l.startsWith("[")) { end(); at = l.trim('[', ']', ' '); return@forEach }
            when (at) {
                "post", "story" -> { val p = l.split('|', limit = 4); if (p.size == 4) { val h = p[1].split('-').mapNotNull { it.toIntOrNull() }; val m = More1(p[0], if (h.size == 2) h else emptyList(), if (h.isEmpty()) p[1] else "", p[2], p[3]); if (at == "post") posts += m else stories += m } }
                "comment" -> { val p = l.split('|'); tone[p[0]] = p.drop(1) }
                "duet" -> duet += l.split('|')
                "sit" -> { val p = l.split('|', limit = 2); if (p.size == 2) sit.getOrPut(p[0]) { ArrayList() } += p[1] }
                "call" -> if (l.startsWith("%")) { end(); head = l.drop(1).split('|').let { if (it.size >= 6) it else null } }
                    else if (l.startsWith(">")) { val p = l.drop(1).split('>', limit = 2); val last = lines.removeLastOrNull(); if (last != null && p.size == 2) lines += last.copy(r = last.r + listOf(p)) else if (last != null) lines += last }
                    else lines += if (l.startsWith("?")) CallLine(l.drop(1), 1) else CallLine(l)
            }
        }
        end(); return Pack(posts, stories, tone, duet, calls, sit)
    }

    private var load: (String) -> String = { "" }
    fun init(f: (String) -> String) { load = f }
    private fun read(n: String): String = runCatching { load(n) }.getOrDefault("")
    val talk: List<HerChain> by lazy { runCatching { talks(read("tea_talk.txt")) }.getOrDefault(emptyList()) }
    val arc: List<Arc> by lazy { runCatching { arcs(read("tea_arcs.txt")) }.getOrDefault(emptyList()) }
    val more: Pack by lazy { runCatching { pack(read("tea_more.txt")) }.getOrDefault(Pack(emptyList(), emptyList(), emptyMap(), emptyList(), emptyList(), emptyMap())) }
    /** 故事裡的提問也能點選項回答：編號 arc.故事 */
    val arcTalk: List<HerChain> by lazy { arc.mapNotNull { a -> a.ask?.let { HerChain("arc:${a.id}", it.t, it.a.map { o -> listOf(o[0], o[1], "") }) } } }
}
