package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil

const val PRACTICE_NOTE = "ac_practice_note"

/** Keep personal answers local, and store whether help was used even after it is hidden. */
suspend fun LifaRepository.savePracticeNote(lessonId: String, title: String, task: String, answer: String, hint: Boolean, retry: Boolean): Unit = db.withTransaction {
    if (answer.isBlank()) return@withTransaction
    val now = TimeUtil.nowIso()
    db.recordDao().upsert(RecordEntity(TimeUtil.newId("pn"), PRACTICE_NOTE, title, answer.trim(), refId = lessonId, at = now, updatedAt = now,
        data = mapOf("task" to task, "hint" to if (hint) "1" else "0", "retry" to if (retry) "1" else "0")))
    if (retry) {
        // Reuse the existing personal recall queue, without inventing a correct answer.
        val q = "重新試試：" + task
        askKeep(lessonId, title, listOf(q to "上次自己的答案： " + answer.trim() + "\n請回課文確認，不是標準答案。"))
        val id = "rq_" + Integer.toHexString((lessonId + q).hashCode())
        db.recordDao().getById(id)?.let { old ->
            db.recordDao().upsert(old.copy(state = "", num2 = 0.0,
                at = TimeUtil.today().plusDays(1).atTime(18, 0).atZone(TimeUtil.zone).toOffsetDateTime().toString(), updatedAt = now))
        }
    }
}
