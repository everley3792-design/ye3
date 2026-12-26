// File: app/src/main/java/app/everley/lifaos/data/repository/RepoV7.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.MailLetterEntity
import app.everley.lifaos.data.local.entity.QuestEntity
import app.everley.lifaos.data.local.entity.QuestTier
import app.everley.lifaos.data.local.entity.TarotReadingEntity
import app.everley.lifaos.data.local.entity.TimerPresetEntity
import app.everley.lifaos.util.TimeUtil

// ───────────────────────────── 玩家設定類的小動作 ─────────────────────────────

suspend fun LifaRepository.setMainQuest(id: String) = db.withTransaction { storePlayer(loadPlayer().copy(mainQuestId = id)) }
suspend fun LifaRepository.setSavingsGoal(twd: Long) = db.withTransaction { storePlayer(loadPlayer().copy(savingsGoalTwd = twd.coerceAtLeast(0))) }
suspend fun LifaRepository.setCarryCrystal(id: String) = db.withTransaction { storePlayer(loadPlayer().copy(carryCrystalId = id)) }
suspend fun LifaRepository.setGenderSpectrum(v: Int) = db.withTransaction { storePlayer(loadPlayer().copy(genderSpectrum = v.coerceIn(0, 100))) }
suspend fun LifaRepository.setGenderImageId(id: String) = db.withTransaction { storePlayer(loadPlayer().copy(genderImageId = id)) }

// ───────────────────────────── Boss：手動輸入傷害 ─────────────────────────────

/** 沒用計時器、但確實專注了一段時間：手動補記分鐘，照樣打目前的 Boss。 */
suspend fun LifaRepository.manualBossHit(minutes: Int, note: String): HitResult? = db.withTransaction {
    val g = Gain()
    val (p, hit) = bossHitLocked(loadPlayer(), loadRules(), minutes.coerceIn(1, 600), note.ifBlank { "手動補記" }, g)
    storePlayer(p)
    hit
}

// ───────────────────────────── 日曆 → 任務 ─────────────────────────────

/** 把一個行程變成任務（放在每日日課，完成後照樣蓋章）。 */
suspend fun LifaRepository.questFromEvent(eventId: String): QuestEntity? = db.withTransaction {
    val ev = db.calendarEventDao().getById(eventId) ?: return@withTransaction null
    val now = TimeUtil.nowIso()
    val q = QuestEntity(
        id = TimeUtil.newId("q"), title = ev.title, tier = QuestTier.DAILY, category = if (ev.kind == "pet") "毛孩" else "生活",
        note = listOf(ev.date + if (ev.time.isNotBlank()) " ${ev.time}" else "", ev.note).filter { it.isNotBlank() }.joinToString("・"),
        durationMin = 15, rewardBells = 80, createdAt = now, updatedAt = now, tags = if (ev.kind == "pet") listOf("pets") else listOf("home"),
    )
    db.questDao().upsert(q)
    storePlayer(loadPlayer().bump("evQuests"))
    q
}

// ───────────────────────────── 生活計時卡（可以同時跑好幾張） ─────────────────────────────

suspend fun LifaRepository.lifeTimerStart(id: String): TimerPresetEntity? {
    val t = db.timerPresetDao().getById(id) ?: return null
    val left = if (t.pausedLeftMs >= 0) t.pausedLeftMs else t.workMin * 60_000L
    val n = t.copy(endAtMs = System.currentTimeMillis() + left, pausedLeftMs = -1, updatedAt = TimeUtil.nowIso())
    db.timerPresetDao().upsert(n)
    return n
}

suspend fun LifaRepository.lifeTimerPause(id: String) {
    val t = db.timerPresetDao().getById(id) ?: return
    if (t.endAtMs <= 0) return
    db.timerPresetDao().upsert(t.copy(pausedLeftMs = (t.endAtMs - System.currentTimeMillis()).coerceAtLeast(0), endAtMs = 0, updatedAt = TimeUtil.nowIso()))
}

suspend fun LifaRepository.lifeTimerReset(id: String) {
    val t = db.timerPresetDao().getById(id) ?: return
    db.timerPresetDao().upsert(t.copy(endAtMs = 0, pausedLeftMs = -1, updatedAt = TimeUtil.nowIso()))
}

/** 時間到的生活計時卡：歸零並回傳名稱（給通知用），順便記一點專注與技能。 */
suspend fun LifaRepository.lifeTimersDue(): List<TimerPresetEntity> = db.withTransaction {
    val now = System.currentTimeMillis()
    val due = db.timerPresetDao().getAll().filter { it.endAtMs in 1..now }
    due.forEach { db.timerPresetDao().upsert(it.copy(endAtMs = 0, pausedLeftMs = -1, updatedAt = TimeUtil.nowIso())) }
    if (due.isNotEmpty()) storePlayer(loadPlayer().bump("lifeTimers", due.size))
    due
}

// ───────────────────────────── 塔羅：每日一張、三張牌 ─────────────────────────────

/** 三張牌（過去／現在／未來）：一次記三筆，第一張決定今天的共鳴。 */
suspend fun LifaRepository.threeCardSpread(question: String): List<TarotDraw> = db.withTransaction {
    val cards = db.tarotCardDao().getAll()
    if (cards.size < 3) return@withTransaction emptyList()
    val deck = db.tarotDeckDao().getAll().let { d -> d.firstOrNull { it.selected } ?: d.firstOrNull() }
    val picked = cards.shuffled(random).take(3)
    val now = TimeUtil.nowIso()
    val base = TimeUtil.newId("tr")
    val out = picked.mapIndexed { i, c ->
        val r = TarotReadingEntity(id = "${base}_$i", deckId = deck?.id.orEmpty(), cardId = c.id, reversed = random.nextDouble() < 0.3,
            question = "三張牌・${listOf("過去", "現在", "未來")[i]}" + if (question.isNotBlank()) "：$question" else "", note = "", at = now, updatedAt = now)
        db.tarotReadingDao().upsert(r)
        TarotDraw(r, c, deck)
    }
    val g = Gain()
    storePlayer(addPassExp(loadPlayer(), loadRules(), 8, g).bump("tarotDraws", 3))
    skillGain("sk_witch", 20, "三張牌", null)
    out
}

/** 今天已經抽過的每日一張（沒有就是 null）。 */
suspend fun LifaRepository.todaysCard(): TarotDraw? {
    val today = TimeUtil.todayKey()
    val r = db.tarotReadingDao().getAll().filter { TimeUtil.dateOf(it.at)?.toString() == today && !it.question.startsWith("三張牌") && !it.question.startsWith("牌陣・") }.maxByOrNull { it.at } ?: return null
    val c = db.tarotCardDao().getById(r.cardId) ?: return null
    return TarotDraw(r, c, db.tarotDeckDao().getAll().firstOrNull { it.id == r.deckId })
}

// ───────────────────────────── 信箱：寫信給自己 ─────────────────────────────

/** 寫一封信（給未來的自己或任何人），會收在信箱裡。 */
suspend fun LifaRepository.writeLetter(toName: String, subject: String, body: String) {
    val now = TimeUtil.nowIso()
    db.mailLetterDao().upsert(MailLetterEntity(id = TimeUtil.newId("ml"), npcId = "", fromName = "我 → ${toName.ifBlank { "未來的自己" }}", kind = "self",
        subject = subject.ifBlank { "寫給${toName.ifBlank { "未來的自己" }}" }, body = body, at = now, read = true, reply = "", updatedAt = now))
}

// ───────────────────────────── OC 隨機特徵 ─────────────────────────────

/** 從特徵池各抽一個，組成一張 OC 靈感卡（先不存，喜歡再收藏）。 */
suspend fun LifaRepository.rollOcTraits(): Map<String, String> =
    db.ocTraitPoolDao().getAll().filter { it.items.isNotEmpty() }.associate { it.name to it.items.random(random) }
