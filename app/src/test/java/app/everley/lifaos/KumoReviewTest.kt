package app.everley.lifaos

import app.everley.lifaos.data.content.Academy
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.Ac
import app.everley.lifaos.data.repository.Rev
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class KumoReviewTest {
    private val today = LocalDate.of(2026, 12, 29)
    private fun done() = RecordEntity("al_study-1", Ac.LESSON, "主動回想", refId = "study-1", state = "done", at = "2026-12-28T12:00:00+08:00")
    @Test fun missedReviewReturnsTomorrow() {
        val next = Rev.next(done(), today, false)
        assertEquals(today.plusDays(1), Rev.at(next))
        assertEquals("0", next.d("rvCorrect"))
        assertEquals(emptyList<RecordEntity>(), Rev.due(listOf(next), today))
        assertEquals(listOf(next), Rev.due(listOf(next), today.plusDays(1)))
    }
    @Test fun correctReviewSpreadsAndDoesNotDoubleCount() {
        val next = Rev.next(done(), today, true)
        assertEquals(today.plusDays(7), Rev.at(next))
        assertEquals(next, Rev.next(next, today, true))
        assertEquals("1", next.d("rvAttempts"))
        assertEquals("1", next.d("rvHits"))
    }
    @Test fun laterIncorrectReviewShortensInterval() {
        val good = Rev.next(done(), today, true)
        val late = today.plusDays(9)
        val missed = Rev.next(good, late, false)
        assertEquals(late.plusDays(1), Rev.at(missed))
        assertEquals("2", missed.d("rvAttempts"))
        assertEquals("1", missed.d("rvHits"))
    }
    @Test fun everyNewQuestionHasThreeDistinctOptions() {
        // Native bank parser rules, not merely the presence of a file.
        val f = listOf(java.io.File("src/main/assets/academy/bank4.txt"), java.io.File("app/src/main/assets/academy/bank4.txt")).first { it.isFile }
        assertTrue(f.isFile)
        val questions = f.readLines().filter { it.startsWith("?") }.map { Academy.ask(it)!! }
        assertEquals(18, questions.size)
        questions.forEach { a ->
            assertEquals(3, a.picks.size); assertEquals(3, a.picks.toSet().size)
            assertTrue(a.right in a.picks.indices); assertTrue(a.why.isNotBlank())
        }
    }
}
