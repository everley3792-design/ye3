package app.everley.lifaos

import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class KumoRepositoryTest {
    private val c get() = LifaApp.container(RuntimeEnvironment.getApplication())
    @Test fun independentReceiptAndDelivery() = runBlocking {
        val r = c.repository; val d = c.database
        val id = "test_kumo_bounty"
        d.bountyDao().upsert(BountyEntity(id, "test", priceTwd = 1200, depositTwd = 400, stage = BountyStage.ACCEPTED, updatedAt = TimeUtil.nowIso()))
        assertEquals(400L, r.receiveDeposit(id))
        assertEquals(0L, r.receiveDeposit(id))
        assertEquals(800L, r.receiveFinalPayment(id))
        assertEquals(0L, r.receiveFinalPayment(id))
        val paid = d.bountyDao().getById(id)!!
        assertTrue(paid.finalPaid)
        assertTrue(paid.sealedAt.isBlank())
        r.sealBounty(id)
        assertTrue(d.bountyDao().getById(id)!!.sealedAt.isNotBlank())
        assertEquals(0L, r.receiveFinalPayment(id))
        Unit
    }
    @Test fun practiceNotesPreserveHintAndMealActual() = runBlocking {
        val r = c.repository; val d = c.database
        r.savePracticeNote("study-1", "讀書", "說出要點", "先回想", true, true)
        val note = d.recordDao().getKind(PRACTICE_NOTE).first { it.refId == "study-1" }
        assertEquals("1", note.d("hint")); assertEquals("1", note.d("retry"))
        r.mealAdd("一顆蛋", listOf("蛋白質"), fullness = "剛剛好", cost = 15)
        val meal = d.recordDao().getKind(MEAL).first { it.title == "一顆蛋" }
        assertEquals("蛋白質", meal.tag); assertEquals("剛剛好", meal.d("fullness")); assertEquals("15", meal.d("cost"))
        Unit
    }
}
