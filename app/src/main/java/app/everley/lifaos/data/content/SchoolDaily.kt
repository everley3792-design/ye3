// File: app/src/main/java/app/everley/lifaos/data/content/SchoolDaily.kt
package app.everley.lifaos.data.content

import java.time.LocalDate

/** 校園日常（assets/academy/campus.txt）：宿舍、校刊、導師信、談出國、置物櫃的紙條。一週一份，看第幾週就拿哪一份。 */
object SchoolDaily {
    class House(val id: String, val zh: String, val en: String, val icon: String, val color: String, val pet: String, val petEn: String, val about: String, val aboutEn: String)
    class Ask(val zh: String, val en: String, val picks: List<Pair<String, String>>)
    class Paper(val n: Int, val zh: String, val en: String, val text: String, val textEn: String, val who: String, val quote: String, val quoteEn: String, val corner: String, val cornerEn: String)
    class Plan(val month: Int, val zh: String, val en: String, val text: String, val textEn: String, val todo: String, val todoEn: String)
    private val rows: Map<String, List<List<String>>> by lazy { Academy.raw("campus").lineSequence().filter { it.isNotBlank() && !it.startsWith("#") }.map { it.split('|') }.groupBy { it[0] } }
    private fun r(k: String) = rows[k].orEmpty()
    val houses: List<House> by lazy { r("H").map { a -> House(a[1], a[2], a[3], a[4], a[5], a[6], a[7], a[8], a[9]) } }
    fun house(id: String): House? = houses.firstOrNull { it.id == id }
    val asks: List<Ask> by lazy { r("Q").map { a -> Ask(a[1], a[2], (3 until a.size - 1 step 2).map { a[it] to a[it + 1] }) } }
    /** 分到哪一院：選最多的那個；一樣多就看最後一題 */
    fun sort(picks: List<Int>): House { val c = picks.groupingBy { it }.eachCount(); val top = c.values.maxOrNull() ?: 0; return houses[picks.lastOrNull { c[it] == top } ?: 0] }
    val shared: List<Pair<String, String>> by lazy { r("W").map { it[1] to it[2] } }
    val papers: List<Paper> by lazy { r("N").map { a -> Paper(a[1].toInt(), a[2], a[3], a[4], a[5], a[6], a[7], a[8], a[9], a[10]) } }
    private val papers2: List<Paper> by lazy { r("F").map { a -> Paper(a[1].toInt(), a[2], a[3], a[4], a[5], a[6], a[7], a[8], a[9], a[10]) } }
    /** 這學期的校刊；秋季有自己的十六期 */
    fun papers(d: LocalDate): List<Paper> = if (School.autumn(d)) papers2 else papers
    val letters: List<Pair<String, String>> by lazy { r("L").map { it[2] to it[3] } }
    private val letters2: List<Pair<String, String>> by lazy { r("M").map { it[2] to it[3] } }
    fun letters(d: LocalDate) = if (School.autumn(d)) letters2 else letters
    val plans: List<Plan> by lazy { r("P").map { a -> Plan(a[1].toInt(), a[2], a[3], a[4], a[5], a[6], a[7]) } }
    val notes: List<Triple<String, String, String>> by lazy { r("K").map { Triple(it[1], it[2], it[3]) } }
    /** 這學期走到第幾週；開學前是 0，結束之後停在最後一週 */
    fun week(d: LocalDate): Int { val t = Campus.school(d); if ("Spring" !in t.en && "Fall" !in t.en) return 16; val w = Campus.week(d); return if (w > 0) w.coerceAtMost(16) else if (d < t.from.plusDays(7)) 0 else Campus.step(t, Campus.weeks(t).count { it <= d }).coerceIn(0, 16) }
}
