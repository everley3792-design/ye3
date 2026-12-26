// File: app/src/main/java/app/everley/lifaos/data/content/Fsrs.kt
package app.everley.lifaos.data.content

import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt

/** FSRS 的排程：每張卡記「記得多牢（穩定度，天）」和「對你來說多難」，算出剛好快忘記的那一天再來。用的是公開的預設參數。 */
object Fsrs {
    enum class Grade(val label: String) { AGAIN("忘了"), HARD("有點難"), GOOD("記得"), EASY("很簡單") }
    class Mem(val s: Double, val d: Double)
    private val W = doubleArrayOf(0.40255, 1.18385, 3.173, 15.69105, 7.1949, 0.5345, 1.4604, 0.0046, 1.54575, 0.1192, 1.01925, 1.9395, 0.11, 0.29605, 2.2698, 0.2315, 2.9898, 0.51655, 0.6621)
    private const val DECAY = -0.5; private const val FACTOR = 19.0 / 81.0
    fun recall(days: Double, s: Double): Double = (1 + FACTOR * days.coerceAtLeast(0.0) / s.coerceAtLeast(0.1)).pow(DECAY)
    private fun d0(g: Int) = (W[4] - exp(W[5] * (g - 1)) + 1).coerceIn(1.0, 10.0)
    fun next(m: Mem?, days: Double, grade: Grade): Mem {
        val g = grade.ordinal + 1; if (m == null) return Mem(W[g - 1], d0(g))
        val r = recall(days, m.s); val dd = -W[6] * (g - 3); val d = (W[7] * d0(4) + (1 - W[7]) * (m.d + dd * (10 - m.d) / 9)).coerceIn(1.0, 10.0)
        val s = if (days < 0.5) m.s * exp(W[17] * (g - 3 + W[18])) else if (g == 1) minOf(W[11] * m.d.pow(-W[12]) * ((m.s + 1).pow(W[13]) - 1) * exp(W[14] * (1 - r)), m.s) else m.s * (1 + exp(W[8]) * (11 - m.d) * m.s.pow(-W[9]) * (exp(W[10] * (1 - r)) - 1) * (if (g == 2) W[15] else if (g == 4) W[16] else 1.0))
        return Mem(s.coerceIn(0.1, 36500.0), d)
    }
    /** 希望下次來的時候還有九成記得 */
    fun days(m: Mem, grade: Grade): Int = if (grade == Grade.AGAIN) 0 else m.s.roundToInt().coerceIn(1, 365)
    /** 以前五個盒子的進度換過來，不會從零開始 */
    fun fromBox(box: Int) = Mem(listOf(1.0, 2.0, 4.0, 7.0, 14.0)[(box - 1).coerceIn(0, 4)], 5.0)
    fun box(m: Mem) = when { m.s < 2 -> 1; m.s < 5 -> 2; m.s < 14 -> 3; m.s < 45 -> 4; else -> 5 }
}
