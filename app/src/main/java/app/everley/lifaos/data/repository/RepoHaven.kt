// File: app/src/main/java/app/everley/lifaos/data/repository/RepoHaven.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction

/** 避難小島待滿 3 分鐘：+50 鈴錢，記一次「逃離現實」。一天最多領 3 次，之後照樣可以進來，只是不再發獎勵。 */
suspend fun LifaRepository.completeEscape(): Gain = db.withTransaction {
    val g = Gain()
    val p = loadPlayer()
    val todayKey = "escape_" + app.everley.lifaos.util.TimeUtil.todayKey()
    val todayCount = p.stats[todayKey] ?: 0
    if (todayCount >= 3) {
        storePlayer(p.bump("escapes"))
        g.notes += "歡迎回來。剛剛那 3 分鐘的安靜，也是你的現實。"
        return@withTransaction g
    }
    val r = loadRules()
    // 只保留今天的計數鍵，避免 stats 無限長大
    val cleaned = p.copy(stats = p.stats.filterKeys { !it.startsWith("escape_") || it == todayKey })
    storePlayer(award(cleaned, r, 50, 0, g, raw = true).bump("escapes").bump(todayKey))
    g.notes += "歡迎回來。剛剛那 3 分鐘的安靜，也是你的現實。"
    g
}
