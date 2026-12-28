// File: app/src/main/java/app/everley/lifaos/data/content/Almanac.kt
package app.everley.lifaos.data.content

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** 半年曆：2027 年一到六月，和霖蘅在現實與島上一起過的五十九天。內容在 assets/almanac.txt。 */
object Almanac {
    /** where：W 島上、R 現實、B 都有。level：S 一到三天、M 三到五天、C 五到七天交 */
    class Event(val key: String, val from: LocalDate, val to: LocalDate, val where: Char, val cat: Cat, val icon: String, val zh: String, val en: String, val level: Char, val act: String, val actEn: String, val say: String, val task: String, val taskEn: String, val asks: List<Pair<String, String>>) {
        val exam: Boolean get() = cat.id == "exam"
        val days: Int get() = ChronoUnit.DAYS.between(from, to).toInt() + 1
        fun on(d: LocalDate) = d in from..to
        /** 這幾天裡都可以交 */
        val window: List<LocalDate> get() = when (level) { 'S' -> 1L..3L; 'M' -> 3L..5L; else -> 5L..7L }.map { to.plusDays(it) }
    }
    class Cat(val id: String, val zh: String, val en: String, val color: String, val icon: String, /** 可以交給教授看的科目；其他的只留在手機裡 */ val staff: String = "")
    val cats = listOf(
        Cat("tulpa", "意識伴侶學", "Tulpamancy", "#7CCABB", "companion"), Cat("shift", "現實轉移", "Reality Shifting", "#8B9DF2", "key"), Cat("occult", "神秘學", "Occultism", "#A58BE8", "moon"), Cat("craft", "巫術與節氣", "Witchcraft", "#C98F4E", "flame"), Cat("chaos", "混沌魔法", "Chaos Magic", "#EF7F8E", "sparkle"),
        Cat("myth", "神話與歷史", "Myth & History", "#D98F3E", "scroll", "lore"), Cat("nature", "自然", "Nature", "#77C35B", "leaf", "lore"), Cat("art", "創作", "Creative Arts", "#F2A3BE", "palette", "art"), Cat("write", "文學與寫作", "Literature & Writing", "#5FA9DE", "feather", "write"),
        Cat("media", "影像", "Media", "#5EB9E8", "play", "art"), Cat("english", "沉浸式英文", "Immersive English", "#6FAE9C", "abc", "write"), Cat("holiday", "節日", "Celebrations", "#F2B23A", "gift"), Cat("exam", "仙境週", "Wonderland Week", "#EF6F61", "crown"),
    )
    @Volatile var source: () -> String = { "" }
    /** 換日子：兩個生日可以改，其他固定 */
    @Volatile var her = "03-09"; @Volatile var mine = "04-15"
    const val YEAR = 2027
    private val raw: List<Event> by lazy {
        val out = ArrayList<Event>(); var h: List<String>? = null; val f = HashMap<Char, String>(); val q = ArrayList<Pair<String, String>>()
        fun flush() { h?.let { a -> val d = a[0].split('~').map { LocalDate.parse(it) }; val c = cats.first { it.id == a[2] }; out += Event(a[0].take(10), d.first(), d.last(), a[1][0], c, a[3], a[4], a[5], a[6][0], f['a'].orEmpty(), f['A'].orEmpty(), f['e'].orEmpty(), f['t'].orEmpty(), f['T'].orEmpty(), q.toList()) }; h = null; f.clear(); q.clear() }
        source().lineSequence().forEach { l -> when { l.isBlank() || l.startsWith("#") -> Unit; l.startsWith("=") -> { flush(); h = l.drop(1).split('|') }; l.startsWith("?") -> q += l.drop(1).split('|').let { it[0] to it.getOrElse(1) { "" } }; l.length > 2 && l[1] == ':' -> f[l[0]] = l.drop(2).trim() } }
        flush(); out.sortedBy { it.from }
    }
    fun bday(s: String): LocalDate? = runCatching { LocalDate.parse("$YEAR-$s") }.getOrNull()
    /** 照兩個生日排好的全部事件 */
    val all: List<Event> get() = raw.map { e -> val b = when (e.key) { "2027-03-09" -> bday(her); "2027-04-15" -> bday(mine); else -> null }; if (b == null || b == e.from) e else Event(e.key, b, b, e.where, e.cat, e.icon, e.zh, e.en, e.level, e.act, e.actEn, e.say, e.task, e.taskEn, e.asks) }.sortedBy { it.from }
    fun of(k: String): Event? = all.firstOrNull { it.key == k }

    class Due(val day: LocalDate, /** 往前挪的原因；空白就是照原本的 */ val early: Boolean, val full: Int)
    /**
     * 每一份作業哪天交：從範圍裡最寬鬆的那天開始看，那天已經有別的事就往前找比較空的一天，
     * 不會早於活動，也不會超出範圍。[load] 是那天本來就有多少事。
     */
    fun dues(l: List<Event>, load: (LocalDate) -> Int): Map<String, Due> {
        val out = LinkedHashMap<String, Due>(); val taken = HashMap<LocalDate, Int>(); val busy = HashMap<LocalDate, Int>(); l.forEach { e -> var d = e.from; while (d <= e.to) { busy[d] = (busy[d] ?: 0) + (if (e.exam) 4 else 2); d = d.plusDays(1) } }
        l.forEach { e -> val w = e.window; fun n(d: LocalDate): Int { return load(d) + (busy[d] ?: 0) + (taken[d] ?: 0) * 2 }; val pick = w.sortedDescending().minBy { n(it) }; taken[pick] = (taken[pick] ?: 0) + 1; out[e.key] = Due(pick, pick < w.last(), n(w.last())) }
        return out
    }
}
