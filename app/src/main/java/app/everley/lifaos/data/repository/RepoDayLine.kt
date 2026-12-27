// File: app/src/main/java/app/everley/lifaos/data/repository/RepoDayLine.kt
package app.everley.lifaos.data.repository

import app.everley.lifaos.data.local.entity.AffirmationEntity
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil

/** 今天用哪一句：首頁、白天的推送、睡前流程都用它。過了今天就回到原本的輪流。 */
object DayLine {
    const val ID = "dayline"
    fun of(meta: List<RecordEntity>): String = meta.firstOrNull { it.id == ID && it.tag == TimeUtil.nightDay().toString() }?.body.orEmpty()
}
suspend fun LifaRepository.dayLine(a: AffirmationEntity?) { val now = TimeUtil.nowIso(); if (a == null) db.recordDao().deleteById(DayLine.ID) else db.recordDao().upsert(RecordEntity(DayLine.ID, "meta", "今天的一句", a.text, refId = a.id, tag = TimeUtil.nightDay().toString(), at = now, updatedAt = now)) }
/** 白天推送：兩次裡有一次是今天選的那一句 */
suspend fun LifaRepository.pushLine(): AffirmationEntity? = db.recordDao().getById(DayLine.ID)?.takeIf { it.tag == TimeUtil.nightDay().toString() && random.nextBoolean() }?.let { db.affirmationDao().getById(it.refId) } ?: randomPushAffirmation()
