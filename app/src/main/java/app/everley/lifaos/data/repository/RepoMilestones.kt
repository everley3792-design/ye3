// File: app/src/main/java/app/everley/lifaos/data/repository/RepoMilestones.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.AchievementEntity
import app.everley.lifaos.data.local.entity.MailLetterEntity
import app.everley.lifaos.util.TimeUtil

/** 一次掃描的結果：新蓋的護照印章、新寄來的信。 */
data class MilestoneReport(
    val stamps: List<AchievementEntity> = emptyList(),
    val letters: List<Pair<String, String>> = emptyList(),
    val gain: Gain = Gain(),
) {
    val isEmpty: Boolean get() = stamps.isEmpty() && letters.isEmpty()
}

/**
 * 印章與自動來信：每次資料變動後掃一次（只會加、不會減）。
 * 印章：統計值到了就蓋章，每枚附一點鈴錢；自動來信：每條規則只寄一次。
 */
suspend fun LifaRepository.milestoneSweep(): MilestoneReport = db.withTransaction {
    val now = TimeUtil.nowIso()
    var p = loadPlayer()
    val r = loadRules()
    val stats = StatReader(this, p)
    val g = Gain()
    val stamped = mutableListOf<AchievementEntity>()
    for (a in db.achievementDao().getAll()) {
        if (a.unlockedAt.isNotBlank() || a.stat.isBlank()) continue
        if (stats.get(a.stat) >= a.gte) {
            val done = a.copy(unlockedAt = now, seen = false, updatedAt = now)
            db.achievementDao().upsert(done)
            stamped += done
        }
    }
    if (stamped.isNotEmpty()) {
        p = award(p, r, r.stampBells * stamped.size, 0, g, raw = true)
        p = p.copy(unseenStamps = p.unseenStamps + stamped.size).bump("stampsGot", stamped.size)
    }
    val letters = mutableListOf<Pair<String, String>>()
    val npcs = db.mailNpcDao().getAll().associateBy { it.id }
    for (rule in db.mailRuleDao().getAll()) {
        if (rule.sentAt.isNotBlank() || rule.stat.isBlank()) continue
        if (stats.get(rule.stat) >= rule.gte) {
            val npc = npcs[rule.npcId]
            db.mailLetterDao().upsert(MailLetterEntity(id = TimeUtil.newId("ml"), npcId = rule.npcId, fromName = npc?.name.orEmpty(), kind = rule.kind,
                subject = rule.subject, body = rule.body, at = now, read = false, reply = "", updatedAt = now))
            db.mailRuleDao().upsert(rule.copy(sentAt = now, updatedAt = now))
            letters += (npc?.name ?: "有人") to rule.subject
        }
    }
    if (stamped.isNotEmpty()) storePlayer(p)
    MilestoneReport(stamped, letters, g)
}

/** 護照畫面用：每枚印章目前的進度（統計值）。 */
suspend fun LifaRepository.achievementProgress(): Map<String, Int> {
    val p = loadPlayer()
    val stats = StatReader(this, p)
    return db.achievementDao().getAll().map { it.stat }.filter { it.isNotBlank() }.distinct().associateWith { stats.get(it) }
}

/** 打開護照：把新蓋的印章標成看過。 */
suspend fun LifaRepository.markStampsSeen() = db.withTransaction {
    val now = TimeUtil.nowIso()
    db.achievementDao().getAll().filter { it.unlockedAt.isNotBlank() && !it.seen }.forEach { db.achievementDao().upsert(it.copy(seen = true, updatedAt = now)) }
    val p = loadPlayer()
    if (p.unseenStamps != 0) storePlayer(p.copy(unseenStamps = 0))
}

/** 沒有自動條件的印章（例如「第一次一個人住飯店」）：自己蓋。再按一次可以收回。 */
suspend fun LifaRepository.toggleManualStamp(id: String) = db.withTransaction {
    val a = db.achievementDao().getById(id) ?: return@withTransaction
    val now = TimeUtil.nowIso()
    db.achievementDao().upsert(a.copy(unlockedAt = if (a.unlockedAt.isBlank()) now else "", seen = true, updatedAt = now))
}
