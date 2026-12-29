package app.everley.lifaos

import app.everley.lifaos.data.content.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class KumoSessionTest {
    @Test fun shortAndLongSessionsRespectChosenBudget() {
        for (minutes in listOf(5, 15, 30, 45, 60)) for (due in listOf(false, true)) for (fresh in listOf(false, true)) {
            val blocks = StudySessionPlan.blocks(minutes, due, fresh)
            assertTrue(blocks.all { it.minutes > 0 })
            assertTrue(blocks.sumOf { it.minutes } <= minutes)
            if (due) assertEquals("recall", blocks.first().kind)
            if (!fresh) assertFalse(blocks.any { it.kind == "learn" })
        }
    }
    @Test fun overviewDoesNotCountUnrecordedDaysAsBadDays() {
        val d = LocalDate.of(2026, 12, 30)
        val x = WeekOverview.of(listOf(
            DayLook(d, sleep = 6.0, mood = "平穩", did = mapOf("CLASS" to 3, "PET" to 2)),
            DayLook(d.minusDays(1), sleep = 8.0, spent = 15.0, did = mapOf("ART" to 1)),
            DayLook(d.minusDays(2)),
            DayLook(d.minusDays(8), sleep = 12.0, spent = 999.0)
        ), d)
        assertEquals(2, x.recordedDays)
        assertEquals(7.0, x.meanSleep!!, 0.001)
        assertEquals(1, x.studyDays); assertEquals(1, x.petDays)
        assertEquals(1, x.workDays); assertEquals(15.0, x.spent, 0.001)
    }
}
