// File: app/src/main/java/app/everley/lifaos/data/content/Lunar.kt
package app.everley.lifaos.data.content

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.cos
import kotlin.math.sin

/** 農曆與節氣，全部在手機裡算，不用連網（1950～2099）。 */
data class LunarDay(val year: Int, val month: Int, val day: Int, val leap: Boolean) {
    /** 「臘月廿三」這種寫法 */
    val text: String get() = if (app.everley.lifaos.ui.i18n.Lang.en) "$month/$day" else (if (leap) "閏" else "") + MONTHS[month - 1] + "月" + dayText
    val dayText: String get() = when (day) { 10 -> "初十"; 20 -> "二十"; 30 -> "三十"; else -> listOf("初", "十", "廿")[day / 10] + "一二三四五六七八九"[day % 10 - 1] }
    /** 月曆格子裡用的短字：初一就寫月份 */
    val short: String get() = if (app.everley.lifaos.ui.i18n.Lang.en) "$month/$day" else if (day == 1) (if (leap) "閏" else "") + MONTHS[month - 1] + "月" else dayText
    companion object { private val MONTHS = listOf("正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "臘") }
}

object Lunar {
    private const val FIRST = 1950
    /** 每年一格：低 13 位是大小月，接著 4 位是閏月的位置，最上面是正月初一的國曆月日 */
    private val table: IntArray = (
        "94px2 89ui5 24uju 8walu 81fol 1w40a 8qpu2 2gjv9 97k47 8ffpy 27rud 8z4r9 870lu 1z0kl 8tj8l 7yl3e 1nlav 8i9wb 2dmje 94pyi 89und 24uvm 8z4uq 81f6t 1tft7 " +
        "8nw3v 2gluz 97ijx 8cmlp 27rzd 91yg9 871xu 1z3fp 8tixx 80g99 9d6c6 8i8c6 2ajzp 94q8l 89vah 24wb6 8z5hu 848py 1t74m 8l2zb 2glw6 9abtm 8cmvp 27nwp 91x6x " +
        "870k3 1w8q3 8qo8b 7vsrf 1q9ui 8i8ve 2aul1 97kbo 8cnrd 222dv 8wbkl 81e0d 1tdil 8l31x 2gsdm 9acb6 8fhd1 27vii 91ydm 871qt 1z1v2 8qo9i 7vstx 1q9wy 8l2aa " +
        "2alr9 94qat 89tmz 21zmf 8tiuj 81e1m 1t786 8nwbt 2h5ci 9adea 8fgv9 27ux7 8z4nf 8471n 1wbx7 8qobx 7vsyy 1qb0y 8l3ma 2do2t 94rhh 89ufp 2217x 8waeu 7ykz9 " +
        "1t7sa 8nwzt 7xbbm 9ae1e 8fh9i 27rrq 8z4nr 8472u 1w5w5 8qonp 7ylah 1nloz 8i93n 2atd7 94pwr 871az 221cq 8waju 81f8l 1tg0a 8nway 2gn11 9ad91 8cmjx 24yp9 " +
        "8z4qd 870dm 1w6ud 8qpwl 7ymh6 1qhlh 8iaae 2au6m 94pxy 89uid 221f6 8watu 81fvp 1w7d6 8l28b 2dr4n 97iy3 8cml7 24yqe 8z4ve 870pe 1z291 8qpet 7vssr 1ngkb"
        ).trim().split(" ").map { it.toInt(36) }.toIntArray()

    private fun newYear(y: Int): LocalDate { val md = (table[y - FIRST] shr 17) + 100; return LocalDate.of(y, md / 100, md % 100) }
    private fun leapAt(y: Int): Int = (table[y - FIRST] shr 13) and 15
    private fun len(y: Int, k: Int): Int = if ((table[y - FIRST] shr k) and 1 == 1) 30 else 29
    private fun months(y: Int): Int = if (leapAt(y) > 0) 13 else 12

    fun of(d: LocalDate): LunarDay? {
        var y = d.year
        if (y - FIRST !in table.indices) return null
        if (d < newYear(y)) y--
        if (y < FIRST) return null
        var left = ChronoUnit.DAYS.between(newYear(y), d).toInt()
        val lp = leapAt(y)
        for (k in 0 until months(y)) {
            val n = len(y, k)
            if (left < n) return LunarDay(y, if (lp in 1..k) k else k + 1, left + 1, lp > 0 && k == lp)
            left -= n
        }
        return null
    }

    /** 農曆 y 年 m 月 d 日是國曆哪一天（不算閏月） */
    fun solar(y: Int, m: Int, d: Int): LocalDate? {
        if (y - FIRST !in table.indices) return null
        val lp = leapAt(y)
        val k = if (lp in 1 until m) m else m - 1
        return newYear(y).plusDays(((0 until k).sumOf { len(y, it) } + d - 1).toLong())
    }

    /** 除夕：下一個正月初一的前一天 */
    fun eve(solarYear: Int): LocalDate? = if (solarYear - FIRST in table.indices) newYear(solarYear).minusDays(1) else null

    val TERMS = listOf("小寒", "大寒", "立春", "雨水", "驚蟄", "春分", "清明", "穀雨", "立夏", "小滿", "芒種", "夏至", "小暑", "大暑", "立秋", "處暑", "白露", "秋分", "寒露", "霜降", "立冬", "小雪", "大雪", "冬至")

    /** 太陽黃經（度），t 是世界時 */
    private fun sun(t: LocalDateTime): Double {
        val jd = 2451545.0 + (ChronoUnit.SECONDS.between(LocalDateTime.of(2000, 1, 1, 12, 0), t) + 69) / 86400.0
        val c = (jd - 2451545.0) / 36525.0
        val m = Math.toRadians(357.52911 + 35999.05029 * c - 0.0001537 * c * c)
        val l = 280.46646 + 36000.76983 * c + 0.0003032 * c * c
        val eq = (1.914602 - 0.004817 * c) * sin(m) + (0.019993 - 0.000101 * c) * sin(2 * m) + 0.000289 * sin(3 * m)
        val om = Math.toRadians(125.04 - 1934.136 * c)
        // 幾個比較大的行星攝動，讓誤差落在幾分鐘裡
        fun p(a: Double, b: Double, k: Double) = a * cos(Math.toRadians(b + k * c))
        val more = p(0.00134, 153.23, 22518.7541) + p(0.00154, 216.57, 45037.5082) + p(0.002, 312.69, 32964.3577) + 0.00178 * sin(Math.toRadians(251.39 + 20.2 * c)) + 0.00179 * sin(Math.toRadians(350.74 + 445267.1142 * c))
        return ((l + eq + more - 0.00569 - 0.00478 * sin(om)) % 360 + 360) % 360
    }

    /** 台灣時間的節氣：第 i 個（0 是小寒）落在哪一刻 */
    fun termAt(year: Int, i: Int): LocalDateTime {
        val goal = (285.0 + 15 * i) % 360
        var t = LocalDateTime.of(year, 1, 5, 12, 0).plusMinutes((i * 15.2184 * 1440).toLong())
        repeat(6) {
            val gap = ((goal - sun(t) + 540) % 360) - 180
            t = t.plusSeconds((gap / 360 * 365.2422 * 86400).toLong())
        }
        return t.plusHours(8)
    }

    private val cache = HashMap<Int, Map<LocalDate, String>>()
    @Synchronized fun terms(year: Int): Map<LocalDate, String> = cache.getOrPut(year) { TERMS.indices.associate { termAt(year, it).toLocalDate() to TERMS[it] } }
}
