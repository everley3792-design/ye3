// File: app/src/main/java/app/everley/lifaos/data/repository/RepoWords.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.util.TimeUtil

fun wayId(id: String, way: Way) = if (way == Way.READ) "fs_$id" else "fs_${id}_${way.key}"

/** 答一張之前的樣子，按「上一張」就整個放回去 */
class WordStep(val card: VocabCardEntity, val mem: List<RecordEntity>, val ids: List<String>, val srs: RecordEntity?, val day: RecordEntity?, val said: String)

suspend fun LifaRepository.drillToday(): Today1 = Today1.load(db.recordDao().getById("srs")?.data ?: emptyMap(), TimeUtil.todayKey())

/** 今天練得到的卡：認得一個字之後，才會多出「中→英」和「聽」兩個方向 */
fun drillCards(cards: List<VocabCardEntity>, mem: Map<String, RecordEntity>): List<CardNow> = cards.flatMap { c ->
    val r = mem[wayId(c.id, Way.READ)]; val held = r?.d("hold") == "1"
    listOfNotNull(CardNow(Slot(c.id, Way.READ), c.word, c.zh, c.nextReview.isBlank(), c.nextReview, r?.num ?: 0.0, held, c.createdAt)) + listOf(Way.RECALL, Way.LISTEN).mapNotNull { w -> mem[wayId(c.id, w)]?.let { x -> CardNow(Slot(c.id, w), c.word, c.zh, false, x.until, x.num, held || x.d("off") == "1", c.createdAt) } }
}

suspend fun LifaRepository.gradeSlot(slot: Slot, fresh: Boolean, grade: Fsrs.Grade, ways: Set<Way>): WordStep? = db.withTransaction {
    val dao = db.recordDao(); val c = db.vocabCardDao().getById(slot.id) ?: return@withTransaction null; val today = TimeUtil.todayKey(); val now = TimeUtil.nowIso()
    val ids = Way.entries.map { wayId(c.id, it) }; val was = ids.mapNotNull { dao.getById(it) }; val srs = dao.getById("srs"); val dayRow = dao.getById("wd_$today")
    val key = wayId(c.id, slot.way); val r = was.firstOrNull { it.id == key }; val again = grade == Fsrs.Grade.AGAIN
    val t = Today1.load(srs?.data ?: emptyMap(), today); val repeat = t.again.any { it.slot == slot }
    val mem = if (r != null) Fsrs.Mem(r.num, r.num2) else if (slot.way == Way.READ && c.nextReview.isNotBlank() && c.box > 1) Fsrs.fromBox(c.box) else null
    val since = r?.at?.takeIf { it.isNotBlank() }?.let { runCatching { java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.parse(it), TimeUtil.today()).toDouble() }.getOrNull() } ?: mem?.s ?: 0.0
    // 同一天重來的那次只是把它叫回來，不當成一次真正的複習；排程維持忘了當下算出來的樣子
    val m = if (repeat && mem != null) mem else Fsrs.next(mem, since, grade); val d = if (again) 0 else Fsrs.days(m, grade).coerceAtLeast(1)
    val due = TimeUtil.today().plusDays(d.toLong()).toString(); val lapse = (r?.d("lapse")?.toIntOrNull() ?: 0) + if (again && !repeat && !fresh) 1 else 0
    val data = (r?.data ?: emptyMap()) + mapOf("n" to "${(r?.d("n")?.toIntOrNull() ?: 0) + 1}", "lapse" to "$lapse")
    dao.upsert(RecordEntity(key, "fsrs", refId = c.id, tag = slot.way.key, num = m.s, num2 = m.d, at = today, until = due, state = if (lapse >= Drill.LEECH) "leech" else "", data = data, updatedAt = now))
    if (slot.way == Way.READ) {
        db.vocabCardDao().upsert(c.copy(box = Fsrs.box(m), nextReview = due, updatedAt = now))
        if (!again && m.s >= 3) ways.filter { it != Way.READ && was.none { x -> x.id == wayId(c.id, it) } }.forEach { w -> dao.upsert(RecordEntity(wayId(c.id, w), "fsrs", refId = c.id, tag = w.key, num = (m.s * 0.4).coerceAtLeast(1.0), num2 = m.d, at = today, until = TimeUtil.today().plusDays(if (w == Way.LISTEN) 1 else 2).toString(), updatedAt = now)) }
    }
    val card = CardNow(slot, c.word, c.zh, fresh, due, m.s); val nt = Drill.done(t, card, again, System.currentTimeMillis() / 1000)
    dao.upsert(RecordEntity("srs", "meta", num = nt.seen.toDouble(), data = nt.save(), updatedAt = now))
    dao.upsert((dayRow ?: RecordEntity("wd_$today", "word_day", "單字", tag = today, at = now)).let { it.copy(num = it.num + if (repeat) 0 else 1, num2 = it.num2 + if (again && !repeat) 1 else 0, updatedAt = now) })
    if (!repeat) { val g = Gain(); storePlayer(award(loadPlayer(), loadRules(), 5, 0, g).bump("vocabReviews")); skillGain("sk_lang", 4, "單字：${c.word}", null); if ((dayRow?.num?.toInt() ?: 0) + 1 == 10) echo("word") }
    WordStep(c, was, ids, srs, dayRow, if (again) "「${c.word}」過幾張再來" else "「${c.word}」$d 天後再見")
}

suspend fun LifaRepository.undoWord(s: WordStep) = db.withTransaction {
    val dao = db.recordDao(); db.vocabCardDao().upsert(s.card); s.ids.forEach { id -> val old = s.mem.firstOrNull { it.id == id }; if (old != null) dao.upsert(old) else dao.getById(id)?.let { dao.delete(it) } }
    s.srs?.let { dao.upsert(it) } ?: dao.getById("srs")?.let { dao.delete(it) }; s.day?.let { dao.upsert(it) } ?: dao.getById("wd_${TimeUtil.todayKey()}")?.let { dao.delete(it) }
}

/** 一直溜走的字：先放著、放回來，或把次數歸零重新認識 */
suspend fun LifaRepository.holdWord(id: String, hold: Boolean, reset: Boolean = false) = db.withTransaction {
    val dao = db.recordDao(); val r = dao.getById("fs_$id") ?: RecordEntity("fs_$id", "fsrs", refId = id)
    dao.upsert(r.copy(state = if (reset) "" else r.state, data = r.data + mapOf("hold" to if (hold) "1" else "") + if (reset) mapOf("lapse" to "0") else emptyMap(), updatedAt = TimeUtil.nowIso()))
}
