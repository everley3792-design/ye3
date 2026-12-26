// File: app/src/main/java/app/everley/lifaos/data/content/Holidays.kt
package app.everley.lifaos.data.content

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** 一組節日；每一組可以單獨打開或關掉。 */
enum class HolidaySet(val label: String, val icon: String, val colorHex: String, val note: String, val first: Boolean = true) {
    TW("台灣放假日", "flag", "#EF6F61", "國定假日、補假和連假"),
    FOLK("農曆節日", "lamp", "#F2A07E", "元宵、七夕、中元、尾牙、冬至這些"),
    TERM("二十四節氣", "leaf", "#77C35B", "立春到大寒", false),
    LIFE("日子", "heart", "#F49AB5", "情人節、母親節、萬聖節、聖誕節"),
    WORLD("國際日", "globe", "#5EB9E8", "貓日、茶日、藝術日、彩虹的日子"),
    UK("英國假日", "crown", "#8B9DF2", "英格蘭和威爾斯的 bank holidays", false),
    US("美國假日", "star", "#6FA3E8", "聯邦假日", false),
    WHEEL("年輪八節", "moon", "#A58BE8", "Imbolc、Beltane、Samhain 這八個", false),
}

data class Holiday(val date: LocalDate, val name: String, val set: HolidaySet, val off: Boolean = false, val icon: String = set.icon, val note: String = "")

/** 一段連在一起的假（三天以上）。 */
data class LongBreak(val from: LocalDate, val to: LocalDate, val name: String) { val days: Int get() = (to.toEpochDay() - from.toEpochDay()).toInt() + 1 }

object Holidays {
    private val cache = HashMap<Int, List<Holiday>>()
    @Synchronized fun year(y: Int): List<Holiday> = cache.getOrPut(y) { (taiwan(y) + folk(y) + terms(y) + life(y) + world(y) + uk(y) + us(y) + wheel(y)).filter { it.date.year == y }.sortedBy { it.date } }

    fun on(d: LocalDate, sets: Set<HolidaySet>): List<Holiday> = year(d.year).filter { it.date == d && it.set in sets }.sortedByDescending { it.off }
    fun next(from: LocalDate, sets: Set<HolidaySet>, n: Int): List<Holiday> = (year(from.year) + year(from.year + 1)).filter { it.date >= from && it.set in sets }.take(n)
    fun isOff(d: LocalDate): Boolean = d.dayOfWeek >= DayOfWeek.SATURDAY || year(d.year).any { it.date == d && it.off && it.set == HolidaySet.TW }

    /** 接下來的連假 */
    fun breaks(from: LocalDate, n: Int = 4): List<LongBreak> {
        val out = ArrayList<LongBreak>(); var d = from
        val end = from.plusDays(500)
        while (d < end && out.size < n) {
            if (!isOff(d)) { d = d.plusDays(1); continue }
            var a = d; while (isOff(a.minusDays(1))) a = a.minusDays(1)
            var b = d; while (isOff(b.plusDays(1))) b = b.plusDays(1)
            val names = generateSequence(a) { it.plusDays(1) }.takeWhile { it <= b }.flatMap { x -> year(x.year).filter { it.date == x && it.off && it.set == HolidaySet.TW }.map { it.name.removeSuffix("補假") } }.distinct().toList()
            if (b.toEpochDay() - a.toEpochDay() >= 2 && names.isNotEmpty()) out += LongBreak(a, b, if (names.any { it == "春節" || it == "除夕" }) "春節" else names.take(2).joinToString("・"))
            d = b.plusDays(1)
        }
        return out
    }

    // ───────── 台灣：放假日＋補假（2025 年起的規則：碰到星期六往前補、星期日往後補；連在一起的就接在後面補） ─────────
    private fun taiwan(y: Int): List<Holiday> {
        val base = ArrayList<Pair<LocalDate, String>>()
        fun a(d: LocalDate?, n: String) { if (d != null) base += d to n }
        a(LocalDate.of(y, 1, 1), "元旦"); a(LocalDate.of(y, 2, 28), "和平紀念日")
        a(LocalDate.of(y, 5, 1), "勞動節"); a(LocalDate.of(y, 9, 28), "教師節"); a(LocalDate.of(y, 10, 10), "國慶日"); a(LocalDate.of(y, 10, 25), "臺灣光復節"); a(LocalDate.of(y, 12, 25), "行憲紀念日")
        a(Lunar.solar(y, 5, 5), "端午節"); a(Lunar.solar(y, 8, 15), "中秋節")
        // 明年元旦如果是星期六，補假會落在今年最後一天
        a(LocalDate.of(y + 1, 1, 1), "元旦")
        val spring = ArrayList<Pair<LocalDate, String>>()
        Lunar.eve(y)?.let { e -> spring += e.minusDays(1) to "小年夜"; spring += e to "除夕"; (1..3).forEach { spring += e.plusDays(it.toLong()) to "春節" } }
        val ch = LocalDate.of(y, 4, 4)
        val qm = Lunar.terms(y).entries.first { it.value == "清明" }.key
        val apr = if (qm == ch) listOf(ch to "清明節", (if (ch.dayOfWeek == DayOfWeek.THURSDAY) ch.plusDays(1) else ch.minusDays(1)) to "兒童節") else listOf(ch to "兒童節", qm to "清明節").sortedBy { it.first }
        val taken = (base + spring + apr).map { it.first }.toHashSet()
        val out = (base + spring + apr).map { (d, n) -> Holiday(d, n, HolidaySet.TW, true, icon = iconOf(n)) }.toMutableList()
        fun free(d: LocalDate) = d.dayOfWeek < DayOfWeek.SATURDAY && d !in taken
        fun give(d: LocalDate, n: String) { taken += d; out += Holiday(d, "${n}補假", HolidaySet.TW, true, icon = iconOf(n)) }
        (base + apr).forEach { (d, n) ->
            if (d.dayOfWeek == DayOfWeek.SATURDAY) { var x = d.minusDays(1); while (!free(x)) x = x.minusDays(1); give(x, n) }
            if (d.dayOfWeek == DayOfWeek.SUNDAY) { var x = d.plusDays(1); while (!free(x)) x = x.plusDays(1); give(x, n) }
        }
        val last = spring.lastOrNull()?.first
        if (last != null) spring.filter { it.first.dayOfWeek >= DayOfWeek.SATURDAY }.forEach { _ -> var x = last.plusDays(1); while (!free(x)) x = x.plusDays(1); give(x, "春節") }
        return out
    }
    private fun iconOf(n: String): String = when (n) { "元旦" -> "sparkle"; "春節", "除夕", "小年夜" -> "lamp"; "兒童節" -> "balloon"; "清明節" -> "leaf"; "端午節" -> "onigiri"; "中秋節" -> "moon"; "教師節" -> "book"; "勞動節" -> "hammer"; "行憲紀念日" -> "gift"; else -> "flag" }

    private fun folk(y: Int): List<Holiday> {
        fun l(yy: Int, m: Int, d: Int, n: String, icon: String, note: String = "") = Lunar.solar(yy, m, d)?.let { Holiday(it, n, HolidaySet.FOLK, icon = icon, note = note) }
        return listOfNotNull(
            l(y - 1, 12, 8, "臘八節", "bowl", "喝一碗熱的甜粥"), l(y - 1, 12, 16, "尾牙", "bowl"), l(y - 1, 12, 24, "送神", "flame", "大掃除從一個角落開始就好"),
            l(y, 12, 8, "臘八節", "bowl", "喝一碗熱的甜粥"), l(y, 12, 16, "尾牙", "bowl"), l(y, 12, 24, "送神", "flame", "大掃除從一個角落開始就好"),
            l(y, 1, 5, "開工迎財神", "bells"), l(y, 1, 9, "天公生", "sun"), l(y, 1, 15, "元宵節", "lamp", "湯圓，和一盞燈"), l(y, 2, 2, "頭牙", "bowl"), l(y, 3, 23, "媽祖生日", "lotus"),
            l(y, 7, 1, "鬼門開", "flame"), l(y, 7, 7, "七夕", "heart", "也是七娘媽生日"), l(y, 7, 15, "中元節", "flame"), l(y, 9, 9, "重陽節", "flower"),
            Lunar.terms(y).entries.first { it.value == "冬至" }.key.let { Holiday(it, "冬至", HolidaySet.FOLK, icon = "bowl", note = "吃湯圓，白天從明天開始變長") },
        )
    }

    private fun terms(y: Int): List<Holiday> = Lunar.terms(y).map { (d, n) -> Holiday(d, n, HolidaySet.TERM) }

    private fun nth(y: Int, m: Int, w: DayOfWeek, n: Int): LocalDate = LocalDate.of(y, m, 1).with(TemporalAdjusters.dayOfWeekInMonth(n, w))
    private fun last(y: Int, m: Int, w: DayOfWeek): LocalDate = LocalDate.of(y, m, 1).with(TemporalAdjusters.lastInMonth(w))

    private fun life(y: Int): List<Holiday> {
        fun f(m: Int, d: Int, n: String, icon: String, note: String = "") = Holiday(LocalDate.of(y, m, d), n, HolidaySet.LIFE, icon = icon, note = note)
        return listOf(
            f(2, 14, "情人節", "heart"), f(3, 14, "白色情人節", "gift"), f(4, 1, "愚人節", "smile"), f(8, 8, "父親節", "teacup"), f(10, 31, "萬聖夜", "star"), f(12, 24, "平安夜", "lamp"), f(12, 25, "聖誕節", "gift"), f(12, 31, "跨年夜", "sparkle"),
            Holiday(nth(y, 5, DayOfWeek.SUNDAY, 2), "母親節", HolidaySet.LIFE, icon = "flower"), Holiday(easter(y), "復活節", HolidaySet.LIFE, icon = "egg"),
        )
    }

    private fun world(y: Int): List<Holiday> {
        fun f(m: Int, d: Int, n: String, icon: String) = Holiday(LocalDate.of(y, m, d), n, HolidaySet.WORLD, icon = icon)
        return listOf(
            f(1, 24, "國際教育日", "school"), f(2, 21, "國際母語日", "bubble"), f(3, 3, "世界野生動植物日", "tree"), f(3, 8, "國際婦女日", "flower"), f(3, 14, "圓周率日", "calc"), f(3, 20, "國際幸福日", "smile"), f(3, 21, "世界詩歌日", "feather"), f(3, 31, "國際跨性別現身日", "rainbow"),
            f(4, 2, "國際兒童圖書日", "book"), f(4, 15, "世界藝術日", "palette"), f(4, 22, "地球日", "globe"), f(4, 23, "世界閱讀日", "book"), f(5, 17, "國際不再恐同日", "rainbow"), f(5, 20, "世界蜜蜂日", "flower"), f(5, 21, "國際茶日", "teacup"),
            f(6, 5, "世界環境日", "leaf"), f(6, 8, "世界海洋日", "drop"), f(6, 21, "世界音樂日", "sparkle"), f(6, 28, "石牆紀念日", "rainbow"), f(7, 30, "國際友誼日", "chat"), f(8, 8, "國際貓日", "cat"), f(8, 26, "國際狗日", "paw"),
            f(9, 8, "國際識字日", "abc"), f(9, 21, "國際和平日", "bird"), f(10, 1, "國際咖啡日", "coffee"), f(10, 4, "世界動物日", "paw"), f(10, 10, "世界心理健康日", "heart"), f(10, 11, "國際出櫃日", "rainbow"), f(10, 25, "國際藝術家日", "brush"),
            f(11, 13, "世界友善日", "smile"), f(12, 10, "世界人權日", "shield"), f(12, 11, "國際山岳日", "tree"),
            Holiday(nth(y, 9, DayOfWeek.SATURDAY, 4), "國際兔子日", HolidaySet.WORLD, icon = "rabbit"),
        )
    }

    /** 復活節（格里曆算法） */
    fun easter(y: Int): LocalDate {
        val a = y % 19; val b = y / 100; val c = y % 100; val d = b / 4; val e = b % 4; val g = (8 * b + 13) / 25
        val h = (19 * a + b - d - g + 15) % 30; val i = c / 4; val k = c % 4; val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451; val n = h + l - 7 * m + 114
        return LocalDate.of(y, n / 31, n % 31 + 1)
    }

    private fun uk(y: Int): List<Holiday> {
        val e = easter(y); val out = ArrayList<Holiday>()
        fun a(d: LocalDate, n: String, icon: String = "crown") { out += Holiday(d, n, HolidaySet.UK, icon = icon) }
        fun sub(d: LocalDate): LocalDate = when (d.dayOfWeek) { DayOfWeek.SATURDAY -> d.plusDays(2); DayOfWeek.SUNDAY -> d.plusDays(1); else -> d }
        a(sub(LocalDate.of(y, 1, 1)), "New Year's Day（英）"); a(e.minusDays(2), "Good Friday"); a(e.plusDays(1), "Easter Monday")
        a(nth(y, 5, DayOfWeek.MONDAY, 1), "Early May bank holiday"); a(last(y, 5, DayOfWeek.MONDAY), "Spring bank holiday"); a(last(y, 8, DayOfWeek.MONDAY), "Summer bank holiday")
        val x = LocalDate.of(y, 12, 25)
        when (x.dayOfWeek) { DayOfWeek.FRIDAY -> { a(x, "Christmas Day（英）", "gift"); a(x.plusDays(3), "Boxing Day（補）", "gift") }; DayOfWeek.SATURDAY -> { a(x.plusDays(2), "Christmas Day（補）", "gift"); a(x.plusDays(3), "Boxing Day（補）", "gift") }; DayOfWeek.SUNDAY -> { a(x.plusDays(1), "Boxing Day", "gift"); a(x.plusDays(2), "Christmas Day（補）", "gift") }; else -> { a(x, "Christmas Day（英）", "gift"); a(x.plusDays(1), "Boxing Day", "gift") } }
        return out
    }

    private fun us(y: Int): List<Holiday> {
        fun a(d: LocalDate, n: String, icon: String = "star") = Holiday(d, n, HolidaySet.US, icon = icon)
        val m = DayOfWeek.MONDAY
        return listOf(
            a(LocalDate.of(y, 1, 1), "New Year's Day（美）"), a(nth(y, 1, m, 3), "Martin Luther King Jr. Day"), a(nth(y, 2, m, 3), "Presidents' Day"), a(last(y, 5, m), "Memorial Day"), a(LocalDate.of(y, 6, 19), "Juneteenth"), a(LocalDate.of(y, 7, 4), "Independence Day", "sparkle"),
            a(nth(y, 9, m, 1), "Labor Day（美）"), a(nth(y, 10, m, 2), "Columbus / Indigenous Peoples' Day"), a(LocalDate.of(y, 11, 11), "Veterans Day"), a(nth(y, 11, DayOfWeek.THURSDAY, 4), "Thanksgiving", "leaf"), a(LocalDate.of(y, 12, 25), "Christmas Day（美）", "gift"),
        )
    }

    private fun wheel(y: Int): List<Holiday> {
        fun a(d: LocalDate, n: String, icon: String, note: String) = Holiday(d, n, HolidaySet.WHEEL, icon = icon, note = note)
        val t = Lunar.terms(y).entries.associate { it.value to it.key }
        return listOf(
            a(LocalDate.of(y, 2, 1), "Imbolc", "flame", "點一根蠟燭，讓光慢慢回來"), a(t.getValue("春分"), "Ostara", "egg", "播種的日子"), a(LocalDate.of(y, 5, 1), "Beltane", "flower", "花、緞帶和火"), a(t.getValue("夏至"), "Litha", "sun", "一年裡白天最長的一天"),
            a(LocalDate.of(y, 8, 1), "Lughnasadh", "leaf", "第一次收成"), a(t.getValue("秋分"), "Mabon", "apple", "謝謝已經有的"), a(LocalDate.of(y, 10, 31), "Samhain", "moon", "想念的人可以靠近一點"), a(t.getValue("冬至"), "Yule", "tree", "最長的夜，之後就是光"),
        )
    }
}
