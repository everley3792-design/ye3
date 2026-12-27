// File: app/src/main/java/app/everley/lifaos/data/repository/RepoKit.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil

/** 12.3 用到的紀錄種類。 */
object KitRec {
    const val CONOTE = "conote"       // 共筆手札：你畫一頁，她寫一行
    const val HERWEAR = "herwear"     // 她的衣櫃
    const val LESSON = "lesson"       // 學堂課本讀完的課
    const val OCLINK = "oclink"       // OC 關係線：誰欠誰一杯茶
    const val OCSPOT = "ocspot"       // OC 在關係圖上的位置
    const val PALETTE = "palette"     // 抽到或拍到的配色
    const val COMIC = "comic"         // 四格漫畫
    const val NOVEL = "novel"         // 小說進度
    const val INBOX = "inbox"         // 先丟進來
    const val FRIDGE = "fridge"       // 冰箱
    const val DISH = "dish"           // 吃過的、自己加的菜
    const val PLACE = "place"         // 我會喜歡的地方
    const val STAY = "stay"           // 一日小旅行
    const val LAMP = "nightlamp"      // 睡眠小燈
    const val RECEIPT = "receipt"     // 拍照記帳，金額晚點補
}

/** 做完一件小事的共同獎勵：鈴錢、技能、學堂材料；同一種一天只算一次，之後照樣記錄。 */
suspend fun LifaRepository.kitDone(key: String, bells: Int, skill: String, exp: Int, mat: String, why: String): Gain = db.withTransaction {
    val g = Gain()
    val id = "kit_${key}_${TimeUtil.todayKey()}"
    if (db.recordDao().getById(id) != null) return@withTransaction g
    db.recordDao().upsert(RecordEntity(id, "kitday", tag = key, at = TimeUtil.nowIso()))
    storePlayer(stamp(award(loadPlayer(), loadRules(), bells, 0, g, raw = true), g).bump("kit_$key"))
    if (skill.isNotBlank()) skillGain(skill, exp, why, g)
    if (mat.isNotBlank()) schoolGain(mat, 1, g)
    g
}

/** 學堂課本讀完一課：第一次讀完有紙張和鈴錢，再讀不重複給。 */
suspend fun LifaRepository.lessonDone(id: String, title: String): Gain? = db.withTransaction {
    if (db.recordDao().getById("ls_$id") != null) return@withTransaction null
    val g = Gain()
    db.recordDao().upsert(RecordEntity("ls_$id", KitRec.LESSON, title = title, state = "done", refId = id, at = TimeUtil.nowIso()))
    storePlayer(award(loadPlayer(), loadRules(), 60, 0, g, raw = true).bump("lessons"))
    skillGain("sk_write", 8, title, g)
    schoolGain("study", 2, g)
    if (db.recordDao().getKind(KitRec.LESSON).size % 5 == 0) giveSticker("school", g)
    g
}

/** 凌晨三點到五點之間打開過 App，一個晚上記一次。 */
suspend fun LifaRepository.peek() {
    if (java.time.LocalTime.now().hour !in 3..4) return
    val id = "kit_deep_${TimeUtil.todayKey()}"
    db.withTransaction {
        if (db.recordDao().getById(id) != null) return@withTransaction
        db.recordDao().upsert(RecordEntity(id, "kitday", tag = "deep", at = TimeUtil.nowIso()))
        storePlayer(loadPlayer().bump("deepNight"))
    }
}

/** 吃過了：記下日期和次數，用完的食材從冰箱拿掉。 */
suspend fun LifaRepository.ate(dish: RecordEntity, usedUp: List<RecordEntity>): Gain = db.withTransaction {
    db.recordDao().upsert(dish.copy(until = TimeUtil.todayKey(), updatedAt = TimeUtil.nowIso()).with("times" to "${(dish.d("times").toIntOrNull() ?: 0) + 1}"))
    usedUp.forEach { db.recordDao().deleteById(it.id) }
    db.recordDao().deleteById(FOOD_NOW); mealAdd(dish.title, emptyList())
    kitDone("food", 40, "sk_home", 6, "home", "吃飯")
}
const val FOOD_NOW = "food_now"

/** 補上收據的金額：記進帳本，收據和那筆帳連在一起。 */
suspend fun LifaRepository.receiptDone(r: RecordEntity, amount: Long, category: String, note: String) = db.withTransaction {
    val tx = addExpense(amount, note.ifBlank { r.title.ifBlank { "收據" } }, category)
    val at = r.at.ifBlank { tx.at }
    db.transactionDao().upsert(tx.copy(at = at))
    db.recordDao().upsert(r.copy(state = "done", refId = tx.id, num = amount.toDouble(), updatedAt = TimeUtil.nowIso()))
}

// ───────────────────────────── 睡眠小燈 ─────────────────────────────

const val LAMP_NOW = "lamp_now"
class LampNight(val minutes: Int, val kinds: List<String>, val fresh: List<String>, val gain: Gain)

fun lampMinutes(r: RecordEntity?): Int {
    val from = r?.at?.let { runCatching { java.time.OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull() } ?: return 0
    return ((System.currentTimeMillis() - from) / 60_000L).toInt().coerceIn(0, 16 * 60)
}
/** 每 45 分鐘一朵，最多 12 朵。中途拿起手機不會少。 */
fun lampCount(minutes: Int): Int = (minutes / 45).coerceIn(0, 12)

/**
 * 這個晚上會長哪十二朵：畫面上看到的和早上收到的是同一批。
 * 第一朵一定是沒見過的，睡得久（第八朵）再多一種；其他是老朋友。
 */
fun lampKinds(at: String, seen: Set<String>): List<String> {
    val all = app.everley.lifaos.data.content.LivingBook.mushrooms.map { it.id }.shuffled(kotlin.random.Random(at.hashCode()))
    val fresh = all.filter { it !in seen }
    val old = all.filter { it in seen }
    val pool = (if (old.size >= 3) old else old + fresh.drop(2).take(3 - old.size)).ifEmpty { all }
    return List(12) { i -> when (i) { 0 -> fresh.getOrNull(0) ?: all[0]; 7 -> fresh.getOrNull(1) ?: all[1]; else -> pool[(i * 5 + 1) % pool.size] } }
}

suspend fun LifaRepository.lampOn() {
    if (db.recordDao().getById(LAMP_NOW)?.state == "on") return
    db.recordDao().upsert(RecordEntity(LAMP_NOW, "meta", state = "on", at = TimeUtil.nowIso()))
}

/** 起床收蘑菇：第一朵盡量是沒見過的。 */
suspend fun LifaRepository.lampCollect(): LampNight? = db.withTransaction {
    val now = db.recordDao().getById(LAMP_NOW)?.takeIf { it.state == "on" } ?: return@withTransaction null
    val min = lampMinutes(now)
    val n = lampCount(min)
    val seen = db.recordDao().getKind(KitRec.LAMP).flatMap { it.d("kinds").split(',') }.filter { it.isNotBlank() }.toSet()
    val kinds = lampKinds(now.at, seen).take(n)
    db.recordDao().deleteById(LAMP_NOW)
    if (n == 0) return@withTransaction LampNight(min, emptyList(), emptyList(), Gain())
    db.recordDao().upsert(RecordEntity(TimeUtil.newId("nl"), KitRec.LAMP, title = TimeUtil.todayKey(), num = n.toDouble(), num2 = min.toDouble(), at = now.at, updatedAt = TimeUtil.nowIso()).with("kinds" to kinds.joinToString(",")))
    LampNight(min, kinds, kinds.distinct().filter { it !in seen }, kitDone("lamp", 50, "sk_heal", 8, "light", "睡眠小燈"))
}
