// File: app/src/main/java/app/everley/lifaos/data/repository/RepoDaily.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import kotlin.math.roundToInt

/*
 * 12.1 日常：清潔與動一動、五分鐘角落、毛孩清單與飼料、和弟弟的合作、社交電量、單字每天五張。
 * 每一件都只記次數和感覺，沒有分數，也沒有連續天數。
 */

/** 清潔、照護、動一動做完了。同一種一天領一次獎勵，之後照樣會記。 */
suspend fun LifaRepository.careDone(tag: String, id: String, title: String, feeling: String = "", note: String = ""): Gain = db.withTransaction {
    val g = Gain()
    val now = TimeUtil.nowIso()
    val again = db.recordDao().getKind(Rec.CARE).any { it.tag == tag && it.refId == id && TimeUtil.dateOf(it.at) == TimeUtil.today() }
    db.recordDao().upsert(RecordEntity(TimeUtil.newId("care"), Rec.CARE, title = title, body = note, refId = id, tag = tag, state = feeling, at = now, updatedAt = now))
    if (again) return@withTransaction g
    storePlayer(stamp(award(loadPlayer(), loadRules(), if (tag == "move") 50 else 70, 0, g, raw = true), g).bump("careDaily"))
    skillGain("sk_body", 10, title, g)
    schoolGain(if (tag == "move") "body" else "care", 1, g)
    if (tag != "move") giveSticker("bubble", g, daily = true)
    g
}

/** 五分鐘角落整理好了。 */
suspend fun LifaRepository.cornerDone(title: String, before: String, after: String): Gain = db.withTransaction {
    val g = Gain()
    val now = TimeUtil.nowIso()
    db.recordDao().upsert(RecordEntity(TimeUtil.newId("cor"), Rec.CORNER, title = title, images = listOf(before, after).filter { it.isNotBlank() }, at = now, updatedAt = now).with("before" to before, "after" to after))
    storePlayer(stamp(award(loadPlayer(), loadRules(), 90, 0, g, raw = true), g).bump("corners"))
    skillGain("sk_home", 12, title, g)
    schoolGain("home", 2, g)
    db.fragmentDao().getById("fr_moss")?.let { if (random.nextInt(100) < 35) grantFragment(it.id, 1, g) }
    g
}

/** 毛孩共用清單的一件事，誰做都算。再點一次是取消。 */
suspend fun LifaRepository.petChore(id: String, who: String): Gain? = db.withTransaction {
    val r = db.recordDao().getById(id) ?: return@withTransaction null
    // 半夜補的水算昨天的，早上打開還是空的清單，不會有人以為已經餵過了
    val today = TimeUtil.nightDay().toString()
    val now = TimeUtil.nowIso()
    if (r.d("day") == today) { db.recordDao().upsert(r.with("day" to "", "who" to "").copy(updatedAt = now)); return@withTransaction null }
    db.recordDao().upsert(r.with("day" to today, "who" to who, "at" to now).copy(num = r.num + 1, updatedAt = now))
    val g = Gain()
    if (r.d("paid") != today) {
        db.recordDao().upsert(r.with("day" to today, "who" to who, "at" to now, "paid" to today).copy(num = r.num + 1, updatedAt = now))
        storePlayer(award(loadPlayer(), loadRules(), 30, 0, g, raw = true).bump("petCares"))
        skillGain("sk_beast", 6, r.title, g)
        schoolGain("pets", 1, g)
        giveSticker("paw", g, daily = true)
        db.petDao().getAll().randomOrNull(random)?.let { petPostcard(it, if ("水" in r.title) "water" else if ("飼料" in r.title || "飯" in r.title) "feed" else "", g) }
    }
    g
}

/** 飼料還能吃幾天（num＝那天剩幾公斤、num2＝一天幾公克）。 */
fun feedDays(r: RecordEntity, today: LocalDate = TimeUtil.today()): Int? {
    if (r.num <= 0 || r.num2 <= 0) return null
    val from = TimeUtil.dateOf(r.at) ?: return null
    return ((r.num * 1000 / r.num2) - TimeUtil.daysBetween(from, today)).toInt().coerceAtLeast(0)
}

/** 合作任務：我和弟弟各打一個勾，兩個都有才算完成。 */
suspend fun LifaRepository.duoTick(id: String, mine: Boolean): Gain? = db.withTransaction {
    val r = db.recordDao().getById(id) ?: return@withTransaction null
    if (r.state == "done") return@withTransaction null
    val k = if (mine) "me" else "bro"
    val nr = r.with(k to if (r.d(k) == "1") "" else "1")
    val both = nr.d("me") == "1" && nr.d("bro") == "1"
    val now = TimeUtil.nowIso()
    db.recordDao().upsert(nr.copy(state = if (both) "done" else "", until = if (both) now else "", updatedAt = now))
    if (!both) return@withTransaction null
    val g = Gain()
    storePlayer(stamp(award(loadPlayer(), loadRules(), 120, 1, g, raw = true), g).bump("duoDone"))
    skillGain("sk_social", 12, r.title, g)
    schoolGain("social", 2, g)
    g
}

/** 社交電量：事前估、事後補。 */
object SocialMath {
    fun summary(list: List<RecordEntity>): String {
        val done = list.filter { it.state == "done" && it.num2 > 0 }
        if (done.size < 3) return "記三次之後，這裡會告訴你估得準不準。"
        val d = done.map { it.num2 - it.num }.average()
        return when {
            d > 0.4 -> "實際花掉的，平均比你估的多 ${"%.1f".format(d)} 格。下次可以多留一點。"
            d < -0.4 -> "實際花掉的，平均比你估的少 ${"%.1f".format(-d)} 格。事前的緊張會把它放大。"
            else -> "你估得很準，差不到半格。"
        }
    }
}

// ───────────────────────────── 單字：每天最多五張 ─────────────────────────────

/** 一天先給幾張；想多看可以自己加 */
const val SRS_MAX = 12
suspend fun LifaRepository.srsCount(): Int = db.recordDao().getById("srs")?.takeIf { it.d("day") == TimeUtil.todayKey() }?.num?.toInt() ?: 0

suspend fun LifaRepository.reviewWord(id: String, remembered: Boolean) = db.withTransaction {
    reviewVocab(id, remembered)
    val n = srsCount() + 1
    db.recordDao().upsert(RecordEntity("srs", "meta", num = n.toDouble(), data = mapOf("day" to TimeUtil.todayKey()), updatedAt = TimeUtil.nowIso()))
}

/** 用 FSRS 排下一次。久沒回來也不會歸零：隔越久還記得，反而會記得更牢。 */
suspend fun LifaRepository.gradeWord(id: String, grade: app.everley.lifaos.data.content.Fsrs.Grade): Int = db.withTransaction {
    val c = db.vocabCardDao().getById(id) ?: return@withTransaction 0
    val r = db.recordDao().getById("fs_$id"); val F = app.everley.lifaos.data.content.Fsrs
    val mem = if (r != null) F.Mem(r.num, r.num2) else if (c.nextReview.isNotBlank() && c.box > 1) F.fromBox(c.box) else null
    val since = r?.at?.takeIf { it.isNotBlank() }?.let { runCatching { java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.parse(it), TimeUtil.today()).toDouble() }.getOrNull() } ?: mem?.s ?: 0.0
    val m = F.next(mem, since, grade); val d = F.days(m, grade)
    db.recordDao().upsert(RecordEntity("fs_$id", "fsrs", refId = id, num = m.s, num2 = m.d, at = TimeUtil.todayKey(), data = mapOf("n" to "${(r?.d("n")?.toIntOrNull() ?: 0) + 1}")))
    db.vocabCardDao().upsert(c.copy(box = F.box(m), nextReview = TimeUtil.today().plusDays(d.toLong()).toString(), updatedAt = TimeUtil.nowIso()))
    db.recordDao().upsert(RecordEntity("srs", "meta", num = (srsCount() + 1).toDouble(), data = mapOf("day" to TimeUtil.todayKey()), updatedAt = TimeUtil.nowIso()))
    val g = Gain(); storePlayer(award(loadPlayer(), loadRules(), 5, 0, g).bump("vocabReviews")); skillGain("sk_lang", 4, "複習：${c.word}", null); d
}

// ───────────────────────────── 塔羅牌陣 ─────────────────────────────


/**
 * 把牌桌上抽到的牌收進日記：每張牌記一筆（圖鑑和「遇過幾次」要用），整桌再記一筆。
 * 只抽一張、沒有寫問題的就是今天的牌，會換掉今天的共鳴。
 */
suspend fun LifaRepository.keepReading(spread: app.everley.lifaos.data.content.TarotBook.Spread, question: String, side: String, cards: List<Pair<TarotCardEntity, Boolean>>, her: Pair<TarotCardEntity, Boolean>?): String = db.withTransaction {
    val deck = db.tarotDeckDao().getAll().let { l -> l.firstOrNull { it.selected } ?: l.firstOrNull() }
    val now = TimeUtil.nowIso(); val one = spread.id == "one"; val q = question.trim()
    cards.forEachIndexed { i, (c, rev) -> db.tarotReadingDao().upsert(TarotReadingEntity(TimeUtil.newId("tr") + i, deck?.id.orEmpty(), c.id, rev, if (one) q else "牌陣・${spread.name}・${spread.spots[i].name}" + if (q.isNotBlank()) "：$q" else "", "", now, now)) }
    val rec = RecordEntity(TimeUtil.newId("tq"), "tarot_read", q.ifBlank { if (one) "今天的牌" else spread.name }, refId = deck?.id.orEmpty(), tag = spread.id, num = cards.size.toDouble(), at = now, until = TimeUtil.today().plusDays(21).toString(),
        data = mapOf("spread" to spread.name, "side" to side, "cards" to cards.mapIndexed { i, (c, r) -> "${c.id}:${if (r) 1 else 0}:${spread.spots[i].name.replace(":", "：").replace(";", "；")}:${spread.spots[i].x}:${spread.spots[i].y}:${if (spread.spots[i].turn) 1 else 0}" }.joinToString(";")) + (if (her != null) mapOf("her" to "${her.first.id}:${if (her.second) 1 else 0}") else emptyMap()))
    save(rec)
    val g = Gain()
    storePlayer(addPassExp(loadPlayer(), loadRules(), if (one) 4 else 8, g).let { p -> if (one) p.bump("tarotDraws") else p.bump("tarotDraws", cards.size).bump("spreads") })
    skillGain("sk_witch", if (one) 12 else 20, if (one) "塔羅：${cards.first().first.name}" else "牌陣：${spread.name}", null)
    val lead = cards.getOrNull(if (spread.id == "time") 1 else 0)?.first
    if (lead != null) setResonance(lead.tag.ifBlank { tarotResonance(lead.number, lead.nameEn) }, "塔羅：${lead.name}")
    rec.id
}

/** 問錢、健康、法律、搬家這類的事，牌只負責陪你想。 */
fun tarotSerious(q: String): Boolean = Regex("錢|貸|借|投資|買房|股票|幣|薪|工作|離職|病|藥|醫|手術|懷孕|身體|診|法律|告|合約|簽|搬家|分手|離婚|失蹤").containsMatchIn(q)

/** 念力的條件統計：同一個條件下，有動靜的比例。 */
data class TkCond(val label: String, val n: Int, val hit: Int) { val rate: Int get() = if (n == 0) 0 else (hit * 100.0 / n).roundToInt() }
fun tkConditions(logs: List<TkLogEntity>, conds: List<RecordEntity>): List<Pair<String, List<TkCond>>> {
    val by = conds.associateBy { it.refId }
    fun g(name: String, key: (TkLogEntity, RecordEntity?) -> String): Pair<String, List<TkCond>> =
        name to logs.groupBy { key(it, by[it.id]) }.filterKeys { it.isNotBlank() }.map { (k, l) -> TkCond(k, l.size, l.count { it.result != "none" }) }.sortedByDescending { it.n }
    return listOf(g("工具") { l, _ -> l.tool }, g("材質") { _, r -> r?.d("material").orEmpty() }, g("風") { _, r -> r?.d("wind").orEmpty() }, g("距離") { _, r -> r?.d("dist").orEmpty() }, g("手溫") { _, r -> r?.d("hand").orEmpty() })
        .filter { it.second.isNotEmpty() }
}
