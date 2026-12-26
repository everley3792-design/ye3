// File: app/src/main/java/app/everley/lifaos/util/SayIt.kt
package app.everley.lifaos.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

/** 一句話聽起來像哪一種。 */
enum class SaidKind(val label: String, val icon: String) {
    TODO("小事", "check"), EVENT("行程", "calendar"), REMIND("提醒我", "bell"), MED("吃藥", "pill"), VISIT("回診", "calendar"),
    SPEND("花費", "wallet"), EARN("收入", "bells"), DONE("做完了", "stamp"),
    BUY("要買", "basket"), IDEA("想法", "bulb"), MOOD("心情", "heart"), DREAM("夢", "moon"), WORD("單字", "feather"), CARD("抽到的牌", "cards"), READ("讀到哪", "book"), PET("毛孩", "paw"), ART("作品靈感", "palette"), HER("霖蘅說的", "companion"), BOX("先放籃子", "tray"),
}

/** 從一句話裡聽出來的東西。每一樣都可以在送出之前改。 */
data class Said(
    val title: String, val kind: SaidKind, val date: LocalDate? = null, val time: LocalTime? = null, val end: LocalTime? = null,
    /** 0 不重複｜1 每天｜7 每週｜14 隔週｜-1 每個月｜n 每 n 天 */ val repeat: Int = 0,
    /** 星期一到日是 1～7；一週好幾天的時候才會有 */ val days: Set<Int> = emptySet(),
    /** 一天不只一次的提醒：早上八點和晚上十點 */ val more: List<LocalTime> = emptyList(),
    val amount: Long = 0,
    /** 單字的中文、牌的逆位、讀到第幾頁、哪一隻毛孩、哪一種心情 */ val extra: String = "", val ref: String = "",
) {
    /** 「明天（日）15:00・每週」這種一行說明 */
    fun whenText(today: LocalDate): String = buildList {
        val w = listOf("一", "二", "三", "四", "五", "六", "日")
        if (repeat == 0 || days.isEmpty() && repeat != 1) date?.let { d ->
            val n = java.time.temporal.ChronoUnit.DAYS.between(today, d)
            add(when (n) { 0L -> "今天"; 1L -> "明天"; 2L -> "後天"; else -> (if (d.year != today.year) "${d.year}/" else "") + "${d.monthValue}/${d.dayOfMonth}" } + "（${w[d.dayOfWeek.value - 1]}）")
        }
        time?.let { t -> add((listOf(t) + more).sorted().joinToString("、") { "%02d:%02d".format(it.hour, it.minute) } + (end?.let { "－%02d:%02d".format(it.hour, it.minute) } ?: "")) }
        when {
            days.isNotEmpty() -> add(if (days == setOf(1, 2, 3, 4, 5)) "平日" else if (days == setOf(6, 7)) "每個週末" else "每週" + days.sorted().joinToString("、") { w[it - 1] })
            repeat == 1 -> add("每天"); repeat == 7 -> add("每週"); repeat == 14 -> add("隔週"); repeat < 0 -> add("每個月"); repeat > 0 -> add("每 $repeat 天")
        }
    }.joinToString("　")
}

/**
 * 打一句就好：「明天下午三點交稿」「每週五倒垃圾」「奶茶 65」「晚上十點提醒我吃藥」。
 * 全部是寫好的規則，不連網、不猜看不懂的；聽不出來的就當成今天的一件小事。
 */
object SayIt {
    private const val N = "(?:\\d{1,3}|[零〇一二兩三四五六七八九十]{1,3})"
    private const val WD = "[一二三四五六日天]"
    private const val WK = "(?:週|周|星期|禮拜)"
    private val PERIOD = "(?:凌晨|半夜|清晨|早上|上午|中午|下午|傍晚|晚上|睡前|睡覺前|晚間|夜裡|今早|今晚|明早|明晚|後天早上|後天晚上)"

    private val DIGIT = mapOf('零' to 0, '〇' to 0, '一' to 1, '二' to 2, '兩' to 2, '三' to 3, '四' to 4, '五' to 5, '六' to 6, '七' to 7, '八' to 8, '九' to 9)
    /** 「十五」「二十」「三十一」「15」都看得懂 */
    fun number(s: String): Int? {
        s.toIntOrNull()?.let { return it }
        if (s.isEmpty() || s.any { it != '十' && it !in DIGIT }) return null
        val i = s.indexOf('十')
        if (i < 0) return s.fold(0) { a, c -> a * 10 + DIGIT.getValue(c) }
        val a = if (i == 0) 1 else DIGIT[s[i - 1]] ?: return null
        val b = if (i == s.lastIndex) 0 else DIGIT[s[i + 1]] ?: return null
        return a * 10 + b
    }
    private fun weekday(c: Char): Int = when (c) { '日', '天' -> 7; else -> DIGIT.getValue(c) }

    private fun tidy(raw: String): String = raw.trim().map { c -> if (c in '０'..'９') '0' + (c - '０') else if (c == '：') ':' else if (c == '／') '/' else if (c == '　') ' ' else c }.joinToString("").replace(Regex("\\s+"), " ")

    fun parse(raw: String, now: LocalDateTime = LocalDateTime.now()): Said {
        val whole = tidy(raw)
        Regex("^(?:完成|做完了?|搞定|✓)\\s*(.+)$").find(whole)?.let { return Said(it.groupValues[1].trim(), SaidKind.DONE) }
        money(whole)?.let { return it }

        var s = " $whole "
        val today = now.toLocalDate()
        var date: LocalDate? = null
        var time: LocalTime? = null
        var end: LocalTime? = null
        var repeat = 0
        val days = sortedSetOf<Int>()
        /** 找到就拿掉那一段字，回傳比對結果 */
        fun take(p: String): MatchResult? = Regex(p).find(s)?.also { s = s.removeRange(it.range).let { r -> r.substring(0, it.range.first) + " " + r.substring(it.range.first) } }

        // ── 多久一次 ──
        take("(?:每個?平日|平日每天|平日|$WK?一到$WK?五)")?.let { repeat = 7; days += 1..5 }
        if (repeat == 0) take("每個?週末")?.let { repeat = 7; days += setOf(6, 7) }
        if (repeat == 0) take("(?:隔|每兩個?|每2個?)$WK($WD)?")?.let { m -> repeat = 14; m.groupValues[1].firstOrNull()?.let { date = next(today, weekday(it)) } }
        if (repeat == 0) take("每個?$WK($WD(?:[、,和跟]?$WD)*)")?.let { m -> repeat = 7; val l = m.groupValues[1].filter { it.toString().matches(Regex(WD)) }.map(::weekday); if (l.size == 1) date = next(today, l[0]) else days += l }
        if (repeat == 0) take("每個?$WK")?.let { repeat = 7 }
        if (repeat == 0) take("每個?月的?($N)[號日]")?.let { m -> number(m.groupValues[1])?.takeIf { it in 1..31 }?.let { repeat = -1; date = monthDay(today, it) } }
        if (repeat == 0) take("每個?月")?.let { repeat = -1 }
        if (repeat == 0) take("每隔($N)天")?.let { m -> repeat = (number(m.groupValues[1]) ?: 1) + 1 }
        if (repeat == 0) take("每($N)天")?.let { m -> repeat = number(m.groupValues[1]) ?: 1 }
        if (repeat == 0) take("(?:每天|每日|天天|每晚|每個?早上|每個?晚上)")?.let { m -> repeat = 1; if ("晚" in m.value) s = " 晚上$s" else if ("早" in m.value) s = " 早上$s" }

        // ── 從現在起算 ──
        take("($N)個?半?(?:小時|鐘頭)(?:以?後|之後)")?.let { m -> val h = number(m.groupValues[1]) ?: 1; val t = now.plusMinutes(h * 60L + if ("半" in m.value) 30 else 0); date = t.toLocalDate(); time = t.toLocalTime() }
        if (time == null) take("半個?(?:小時|鐘頭)(?:以?後|之後)")?.let { val t = now.plusMinutes(30); date = t.toLocalDate(); time = t.toLocalTime() }
        if (time == null) take("($N)分鐘(?:以?後|之後)")?.let { m -> val t = now.plusMinutes((number(m.groupValues[1]) ?: 10).toLong()); date = t.toLocalDate(); time = t.toLocalTime() }
        time = time?.withSecond(0)?.withNano(0)

        // ── 哪一天 ──
        val period0 = Regex(PERIOD).find(s)?.value.orEmpty()
        if (date == null) take("($N)天(?:以?後|之後)")?.let { m -> date = today.plusDays((number(m.groupValues[1]) ?: 1).toLong()) }
        if (date == null) take("($N)個?(?:$WK)(?:以?後|之後)")?.let { m -> date = today.plusWeeks((number(m.groupValues[1]) ?: 1).toLong()) }
        if (date == null) take("($N)個月(?:以?後|之後)")?.let { m -> date = today.plusMonths((number(m.groupValues[1]) ?: 1).toLong()) }
        if (date == null) take("下下個?$WK($WD)")?.let { m -> date = weekOf(today, 2, weekday(m.groupValues[1][0])) }
        if (date == null) take("下個?$WK($WD)")?.let { m -> date = weekOf(today, 1, weekday(m.groupValues[1][0])) }
        if (date == null) take("下個?週末")?.let { date = weekOf(today, 1, 6) }
        if (date == null) take("(?:這個?|本)?週末")?.let { date = if (today.dayOfWeek == DayOfWeek.SUNDAY) today else today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY)) }
        if (date == null) take("(?:這個?|本)$WK($WD)")?.let { m -> date = weekOf(today, 0, weekday(m.groupValues[1][0])) }
        if (date == null) take("$WK($WD)")?.let { m -> date = next(today, weekday(m.groupValues[1][0])) }
        if (date == null) take("(\\d{4})[年/-](\\d{1,2})[月/-](\\d{1,2})[日號]?")?.let { m -> date = ymd(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt()) }
        if (date == null) take("($N)\\s*月底")?.let { m -> number(m.groupValues[1])?.takeIf { it in 1..12 }?.let { x -> date = nearest(today, x, LocalDate.of(today.year, x, 1).lengthOfMonth()) } }
        if (date == null) take("($N)\\s*月\\s*($N)\\s*[日號]?")?.let { m -> val a = number(m.groupValues[1]); val b = number(m.groupValues[2]); if (a != null && b != null) date = nearest(today, a, b) }
        if (date == null) take("(?<![\\d/])(\\d{1,2})/(\\d{1,2})(?![\\d/])")?.let { m -> date = nearest(today, m.groupValues[1].toInt(), m.groupValues[2].toInt()) }
        if (date == null) take("下個?月($N)[號日]")?.let { m -> number(m.groupValues[1])?.let { d -> val x = today.plusMonths(1); date = x.withDayOfMonth(d.coerceIn(1, x.lengthOfMonth())) } }
        if (date == null) take("下個?月底")?.let { date = today.plusMonths(1).with(TemporalAdjusters.lastDayOfMonth()) }
        if (date == null) take("(?:這個?)?月底")?.let { date = today.with(TemporalAdjusters.lastDayOfMonth()) }
        if (date == null) take("(?<![\\d第])($N)號(?!線|出口|門|房)")?.let { m -> number(m.groupValues[1])?.takeIf { it in 1..31 }?.let { date = monthDay(today, it) } }
        if (date == null) take("大後天")?.let { date = today.plusDays(3) }
        if (date == null) take("後天")?.let { date = today.plusDays(2) }
        if (date == null) take("明天|明日")?.let { date = today.plusDays(1) }
        if (date == null && period0.startsWith("明")) date = today.plusDays(1)
        if (date == null && period0.startsWith("今")) date = today
        if (date == null) take("今天|今日|等等|等一下|待會兒?|晚點")?.let { date = today }

        // ── 幾點 ──
        val clock = "($PERIOD)?的?\\s*(?:(\\d{1,2}):(\\d{2})(?!\\d)|($N)\\s*[點時](?!候|間)(?:\\s*(半|一刻|三刻|整|$N)\\s*分?)?|(\\d{1,2})\\s*(am|pm|AM|PM))\\s*(am|pm|AM|PM)?"
        if (time == null) {
            val first = Regex(clock).find(s)
            if (first != null) {
                val a = read(first)
                if (a != null) {
                    val rest = s.substring(first.range.last + 1)
                    val b = Regex("^\\s*(?:到|至|－|-|~|～)\\s*$clock").find(rest)
                    s = s.substring(0, first.range.first) + " " + if (b != null) rest.substring(b.range.last + 1) else rest
                    val fixed = settle(a, date, today, now)
                    time = fixed.second; date = fixed.first ?: date
                    if (b != null) read(b)?.let { x ->
                        // 「三點到五點」：後面沒說上午下午，就跟著前面走
                        var h = x.hour
                        if (x.period.isEmpty() && h < 12 && h <= time!!.hour && h + 12 > time!!.hour) h += 12
                        end = LocalTime.of(h % 24, x.minute).takeIf { it.isAfter(time) }
                    }
                }
            } else take(PERIOD)?.let { m ->
                time = when { "凌晨" in m.value -> LocalTime.of(1, 0); "半夜" in m.value -> LocalTime.of(0, 30); "清晨" in m.value -> LocalTime.of(6, 0); "早" in m.value || "上午" in m.value -> LocalTime.of(9, 0); "中午" in m.value -> LocalTime.NOON; "下午" in m.value -> LocalTime.of(15, 0); "傍晚" in m.value -> LocalTime.of(18, 0); "睡" in m.value -> LocalTime.of(23, 0); else -> LocalTime.of(20, 0) }
                if (("凌晨" in m.value || "半夜" in m.value) && date == null) date = today.plusDays(1)
            }
        }
        // 藥和提醒可以一次寫好幾個時間
        val more = ArrayList<LocalTime>()
        if (time != null && end == null && Regex("藥|提醒|叫我|鬧鐘").containsMatchIn(s)) while (more.size < 5) {
            val m = Regex("(?:[、,和跟與]\\s*)?$clock").find(s) ?: break
            val c = read(m) ?: break
            s = s.substring(0, m.range.first) + " " + s.substring(m.range.last + 1)
            settle(c, date ?: today.plusDays(1), today, now).second.takeIf { it != time && it !in more }?.let { more += it }
        }
        take(PERIOD)

        // ── 哪一種 ──
        val ask = take("(?:請|記得)?(?:提醒我?|叫我|通知我|設?鬧鐘)(?:要|去)?") != null
        val body = s
        val med = Regex("吃藥|服藥|(?<![拿領買送配])藥(?!局|師|妝|膏店)").containsMatchIn(body)
        val visit = Regex("回診|看診|門診|看醫生|看醫師|看牙|複診").containsMatchIn(body)
        if (time != null && date == null && repeat == 0) date = if (time!!.isAfter(now.toLocalTime())) today else today.plusDays(1)
        if (days.isNotEmpty() && date == null) date = days.map { next(today, it) }.min()
        val kind = when {
            visit && date != null -> SaidKind.VISIT
            med && time != null -> SaidKind.MED
            ask -> SaidKind.REMIND
            time != null || repeat != 0 -> SaidKind.EVENT
            // 沒寫幾點的：一個禮拜內就是那天的一件小事，更遠的放日曆才看得到
            date != null && date!!.isAfter(today.plusDays(7)) -> SaidKind.EVENT
            else -> SaidKind.TODO
        }
        // 提醒一定要有時間：沒說幾點就一小時後
        if (kind == SaidKind.REMIND && time == null) { val t = if (date == null || date == today) now.plusHours(1) else date!!.atTime(9, 0); date = t.toLocalDate(); time = t.toLocalTime().withSecond(0).withNano(0) }
        if ((kind == SaidKind.EVENT || kind == SaidKind.VISIT) && date == null) date = today
        val title = clean(body).ifBlank { when (kind) { SaidKind.MED -> "吃藥"; SaidKind.VISIT -> "回診"; SaidKind.REMIND -> "時間到了"; else -> clean(whole).ifBlank { "一件小事" } } }
        return Said(title, kind, date, time, end, repeat, days, more)
    }

    private class Clock(val period: String, val hour: Int, val minute: Int, val sure: Boolean)

    private fun read(m: MatchResult): Clock? {
        val g = m.groupValues
        val period = g[1]
        val ampm = (g[7] + g[8]).lowercase()
        var h = (g[2].ifBlank { g[4] }.ifBlank { g[6] }).let(::number) ?: return null
        val min = when { g[3].isNotBlank() -> g[3].toInt(); g[5] == "半" -> 30; g[5] == "一刻" -> 15; g[5] == "三刻" -> 45; g[5].isBlank() || g[5] == "整" -> 0; else -> number(g[5]) ?: 0 }
        if (h > 24 || min > 59) return null
        val pm = ampm == "pm" || Regex("下午|傍晚|晚").containsMatchIn(period) || "睡" in period
        val noon = "中午" in period
        val deep = "凌晨" in period || "半夜" in period
        if (h == 12 && (ampm == "am" || deep)) h = 0
        else if (h == 12 && Regex("晚").containsMatchIn(period)) h = 24
        else if (pm && h in 1..11) h += 12
        else if (noon && h in 1..3) h += 12
        return Clock(period, h, min, period.isNotEmpty() || ampm.isNotEmpty() || h > 12 || h == 0 || g[2].isNotBlank() && g[2].length == 2)
    }

    /** 沒說上午還是下午：一到六點當下午；七到十二點，今天已經過了就往後推半天。 */
    private fun settle(c: Clock, date: LocalDate?, today: LocalDate, now: LocalDateTime): Pair<LocalDate?, LocalTime> {
        if (c.hour == 24) return (date ?: today).plusDays(1) to LocalTime.of(0, c.minute)
        var h = c.hour
        if (!c.sure) {
            if (h in 1..6) h += 12
            else if ((date == null || date == today) && h in 7..11 && !LocalTime.of(h, c.minute).isAfter(now.toLocalTime()) && LocalTime.of(h + 12, c.minute).isAfter(now.toLocalTime())) h += 12
        }
        val t = LocalTime.of(h, c.minute)
        // 半夜一點說「凌晨三點」是等一下，下午說的就是隔天
        return (if (date == null && ("凌晨" in c.period || "半夜" in c.period) && !t.isAfter(now.toLocalTime())) today.plusDays(1) else date) to t
    }

    private fun next(today: LocalDate, wd: Int): LocalDate = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.of(wd)))
    /** 這週、下週照「星期一是第一天」算 */
    private fun weekOf(today: LocalDate, plus: Long, wd: Int): LocalDate = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(plus).plusDays(wd - 1L)
    private fun ymd(y: Int, m: Int, d: Int): LocalDate? = runCatching { LocalDate.of(y, m, d) }.getOrNull()
    private fun nearest(today: LocalDate, m: Int, d: Int): LocalDate? = ymd(today.year, m, d)?.let { if (it.isBefore(today)) ymd(today.year + 1, m, d) else it }
    private fun monthDay(today: LocalDate, d: Int): LocalDate { val a = today.withDayOfMonth(d.coerceAtMost(today.lengthOfMonth())); return if (a.isBefore(today)) today.plusMonths(1).let { it.withDayOfMonth(d.coerceAtMost(it.lengthOfMonth())) } else a }

    private val EARN = listOf("收入", "入帳", "委託", "賣貨便", "duidui", "接案", "訂金", "定金", "尾款", "稿費", "零用錢")

    /** 「奶茶 65」「65 奶茶」「飼料 $1200」「+1500 委託」；有時間、有單位（分鐘、頁、張……）的數字不是錢。 */
    private fun money(s: String): Said? {
        val plus = s.startsWith("+") || s.startsWith("＋")
        val unit = Regex("(?:NT\\$?|nt\\$?|\\$)\\s*([\\d,]{1,9})|([\\d,]{1,9})\\s*(?:元|塊錢?|圓)").find(s)
        val bare = Regex("^(.+?)\\s*(?<![\\d/:.])([\\d,]{1,7})$").find(s) ?: Regex("^([\\d,]{1,7})\\s+(\\D+)$").find(s)
        val m = unit ?: if (plus) Regex("([\\d,]{1,9})").find(s) else bare ?: return null
        m ?: return null
        val digits = if (unit != null) m.groupValues[1].ifBlank { m.groupValues[2] } else if (plus) m.groupValues[1] else m.groupValues.drop(1).first { it.replace(",", "").toLongOrNull() != null }
        val n = digits.replace(",", "").toLongOrNull() ?: return null
        if (unit == null && !plus) {
            // 光是一個數字，或前面看起來像日期、時間、章節，就不是錢
            if (n < 5) return null
            if (Regex("[點時號月日週周]|第|Lv|lv|\\d+[:/]").containsMatchIn(s)) return null
        }
        val note = s.removeRange(if (unit != null || plus) m.range else s.indexOf(digits).let { i -> if (i < 0) m.range else i until i + digits.length }).replace(Regex("^[+＋\\s]+|[\\s]+$"), "").replace(Regex("\\s+"), " ").trim()
        val earn = plus || EARN.any { it in s.lowercase() } && !Regex("付|繳|買").containsMatchIn(s)
        return Said(note.ifBlank { if (earn) "收入" else "花費" }, if (earn) SaidKind.EARN else SaidKind.SPEND, amount = n)
    }

    private val HEAD = Regex("^(?:[\\s,，、。!！:]+|我要|我得|我需要|記得要?|要記得|需要|必須|要(?!求)|得(?!到)|的(?!士)|在(?!家|線)|就|之前|以前|前)+")
    private fun clean(s: String): String = s.replace(Regex("\\s+"), " ").trim().replace(HEAD, "").replace(Regex("[\\s,，、。]+$"), "").replace(Regex("(?<=[\\u4e00-\\u9fff]) (?=[\\u4e00-\\u9fff])"), "").trim()
}
