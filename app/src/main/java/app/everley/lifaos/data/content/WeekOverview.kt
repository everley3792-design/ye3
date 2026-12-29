package app.everley.lifaos.data.content

import java.time.LocalDate

/** Counts of observed records, not judgments about unrecorded days. */
object WeekOverview {
    data class Slice(val recordedDays: Int, val sleepDays: Int, val meanSleep: Double?, val moodDays: Int,
                     val studyDays: Int, val workDays: Int, val petDays: Int, val outingDays: Int,
                     val careDays: Int, val spent: Double, val expenseDays: Int)
    fun of(all: List<DayLook>, end: LocalDate): Slice {
        val l = all.filter { it.day in end.minusDays(6)..end }.distinctBy { it.day }
        fun days(vararg ks: String) = l.count { d -> ks.any(d::has) }
        val sleeps = l.mapNotNull { it.sleep?.takeIf { h -> h.isFinite() && h > 0 } }
        return Slice(l.count { it.seen }, sleeps.size, sleeps.takeIf { it.isNotEmpty() }?.average(),
            l.count { it.mood.isNotBlank() }, days("CLASS", "WORD", "READ"), days("JOB", "STUDIO", "ART"),
            days("PET"), days("OUT"), days("CARE"), l.sumOf { it.spent }, l.count { it.spent > 0 || it.has("MONEY") })
    }
}
