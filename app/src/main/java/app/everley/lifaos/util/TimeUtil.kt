// File: app/src/main/java/app/everley/lifaos/util/TimeUtil.kt
package app.everley.lifaos.util

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.UUID
import kotlin.math.abs
import kotlin.math.floor

/** 季節資訊。key 例如 2026-winter（一、二月屬於前一年的冬季）。 */
data class SeasonInfo(
    val id: String,
    val key: String,
    val year: Int,
    val name: String,
    val colorHex: String,
    val desc: String,
)

enum class MoonPhase(val zh: String) {
    NEW("新月"), WAXING_CRESCENT("眉月"), FIRST_QUARTER("上弦月"), WAXING_GIBBOUS("盈凸月"),
    FULL("滿月"), WANING_GIBBOUS("虧凸月"), LAST_QUARTER("下弦月"), WANING_CRESCENT("殘月"),
}

object TimeUtil {
    const val SYNODIC_DAYS = 29.530588853
    /** 參考新月：2000-01-06 18:14 UTC */
    private val REF_NEW_MOON: Instant = Instant.parse("2000-01-06T18:14:00Z")

    val zone: ZoneId get() = ZoneId.systemDefault()

    fun newId(prefix: String): String = prefix + "_" + UUID.randomUUID().toString().replace("-", "").take(12)

    fun nowIso(): String = OffsetDateTime.now(zone).truncatedTo(ChronoUnit.SECONDS).toString()
    fun isoAt(instant: Instant): String = OffsetDateTime.ofInstant(instant, zone).truncatedTo(ChronoUnit.SECONDS).toString()
    fun isoPlusMinutes(minutes: Long): String = isoAt(Instant.now().plus(Duration.ofMinutes(minutes)))
    fun isoPlusHours(hours: Long): String = isoAt(Instant.now().plus(Duration.ofHours(hours)))

    fun parse(iso: String): Instant? {
        if (iso.isBlank()) return null
        return runCatching { OffsetDateTime.parse(iso).toInstant() }.getOrNull()
            ?: runCatching { Instant.parse(iso) }.getOrNull()
            ?: runCatching { LocalDate.parse(iso.take(10)).atStartOfDay(zone).toInstant() }.getOrNull()
    }

    fun isPast(iso: String, now: Instant = Instant.now()): Boolean = parse(iso)?.let { !it.isAfter(now) } ?: false
    fun millisUntil(iso: String, now: Instant = Instant.now()): Long = parse(iso)?.let { Duration.between(now, it).toMillis() } ?: 0L

    fun today(): LocalDate = LocalDate.now(zone)
    fun todayKey(): String = today().toString()
    /** 半夜還沒睡的時候，凌晨五點以前都還算前一天。「今天先這樣」和「明天早上」照這個算，睡醒才是新的一天。 */
    fun nightDay(): LocalDate = OffsetDateTime.now(zone).let { if (it.hour < 5) it.toLocalDate().minusDays(1) else it.toLocalDate() }
    /** 下一個早上十點，還有它該叫什麼。 */
    fun nextMorning(): Pair<String, LocalDateTime> = (if (nightDay() == today()) "明天早上" else "早上") to nightDay().plusDays(1).atTime(10, 0)
    fun dateOf(iso: String): LocalDate? = parse(iso)?.atZone(zone)?.toLocalDate()
    /** 這個時間算哪一天：凌晨五點以前算前一天，和 [nightDay] 一致。 */
    fun nightOf(iso: String): LocalDate? = parse(iso)?.atZone(zone)?.let { if (it.hour < 5) it.toLocalDate().minusDays(1) else it.toLocalDate() }
    fun startOfDayIso(d: LocalDate, hour: Int = 0): String = isoAt(d.atTime(hour, 0).atZone(zone).toInstant())

    fun weekStart(d: LocalDate = today()): LocalDate = d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    fun weekKey(d: LocalDate = today()): String = "W" + weekStart(d).toString()
    fun monthStart(d: LocalDate = today()): LocalDate = d.withDayOfMonth(1)
    fun monthKey(d: LocalDate = today()): String = "%04d-%02d".format(d.year, d.monthValue)
    fun yearStart(d: LocalDate = today()): LocalDate = d.withDayOfYear(1)

    fun daysBetween(a: LocalDate, b: LocalDate): Long = ChronoUnit.DAYS.between(a, b)

    fun seasonOf(d: LocalDate = today()): SeasonInfo {
        val m = d.monthValue
        return when (m) {
            3, 4, 5 -> SeasonInfo("spring", "${d.year}-spring", d.year, "芽萌顯化祭", "#9DFFB0", "春天的新芽冒出來了，適合播種一個新的假設。")
            6, 7, 8 -> SeasonInfo("summer", "${d.year}-summer", d.year, "沁涼避暑季", "#81F1F7", "天氣熱，就把任務切小一點，多喝水、多躲涼。")
            9, 10, 11 -> SeasonInfo("autumn", "${d.year}-autumn", d.year, "豐收創作祭", "#C48D3F", "秋天是收成的季節，把作品一件件完成。")
            else -> {
                val y = if (m == 12) d.year else d.year - 1
                SeasonInfo("winter", "$y-winter", y, "星夜溫眠祭", "#8B9DF2", "日子變短了，就多睡一點、多暖一點，在星空下慢慢相信。")
            }
        }
    }

    /** 這個季節還剩幾天 */
    fun seasonDaysLeft(d: LocalDate = today()): Int {
        val key = seasonOf(d).key
        var x = d
        var n = 0
        while (seasonOf(x).key == key && n < 120) { x = x.plusDays(1); n++ }
        return n
    }

    /** 月齡（0 = 新月，約 14.77 = 滿月） */
    fun moonAge(at: Instant = Instant.now()): Double {
        val days = Duration.between(REF_NEW_MOON, at).toMillis() / 86_400_000.0
        val age = days - floor(days / SYNODIC_DAYS) * SYNODIC_DAYS
        return if (age < 0) age + SYNODIC_DAYS else age
    }

    fun moonAgeOn(d: LocalDate): Double = moonAge(d.atTime(21, 0).atZone(zone).toInstant())

    fun moonPhase(age: Double): MoonPhase {
        val f = age / SYNODIC_DAYS
        return when {
            f < 0.0339 || f >= 0.9661 -> MoonPhase.NEW
            f < 0.2161 -> MoonPhase.WAXING_CRESCENT
            f < 0.2839 -> MoonPhase.FIRST_QUARTER
            f < 0.4661 -> MoonPhase.WAXING_GIBBOUS
            f < 0.5339 -> MoonPhase.FULL
            f < 0.7161 -> MoonPhase.WANING_GIBBOUS
            f < 0.7839 -> MoonPhase.LAST_QUARTER
            else -> MoonPhase.WANING_CRESCENT
        }
    }

    fun isNewMoonWindow(age: Double = moonAge()): Boolean = age < 1.5 || age > SYNODIC_DAYS - 1.5
    fun isFullMoonWindow(age: Double = moonAge()): Boolean = abs(age - SYNODIC_DAYS / 2) < 1.5

    /** 從 from 起算，下一個新月／滿月落在哪一天（找月齡最接近的那天） */
    fun nextPhaseDate(full: Boolean, from: LocalDate = today()): LocalDate {
        val targetAge = if (full) SYNODIC_DAYS / 2 else 0.0
        var best = from
        var bestDiff = Double.MAX_VALUE
        for (i in 0..31) {
            val d = from.plusDays(i.toLong())
            val age = moonAgeOn(d)
            val diff = if (full) abs(age - targetAge) else minOf(age, SYNODIC_DAYS - age)
            if (diff < bestDiff) { bestDiff = diff; best = d }
            if (bestDiff < 0.6 && i > 0 && diff > bestDiff) break
        }
        return best
    }

    private val hm = DateTimeFormatter.ofPattern("HH:mm")
    private val mdhm = DateTimeFormatter.ofPattern("M/d HH:mm")

    /** 人類可讀時間：今天 14:20、昨天 09:00、12/3 18:00 */
    /** 時間「HH:mm」 */
    fun hm(iso: String): String = parse(iso)?.atZone(zone)?.let { "%02d:%02d".format(it.hour, it.minute) }.orEmpty()

    fun friendly(iso: String): String {
        val i = parse(iso) ?: return ""
        val z = i.atZone(zone)
        val d = z.toLocalDate()
        val t = today()
        return when (d) {
            t -> "今天 " + z.format(hm)
            t.minusDays(1) -> "昨天 " + z.format(hm)
            else -> z.format(mdhm)
        }
    }

    fun mmss(millis: Long): String {
        val s = (millis.coerceAtLeast(0) / 1000)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
    }
}
