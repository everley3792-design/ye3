// File: app/src/main/java/app/everley/lifaos/data/repository/RepoDesk.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.content.Academy
import app.everley.lifaos.data.content.Tiny
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

/** 專注桌：開始前說好做到哪，結束時留一句下次從哪接；分心的念頭先放紙上。 */
object Desk {
    const val LINE = "fo_line"    // id fol_綁定：title 名字，state on 是正在做，data：goal 做到哪、next 下次從哪接
    const val SLIP = "fo_slip"    // 一個分心的念頭：title、tag 哪一種、state "" 還沒處理
    const val RECALL = "recall"   // id rc_來源：body 憑記憶寫的，data：notes 上課的筆記
    const val ASK = "rq"          // 自己問的題目：title 問題、body 答案、refId 來源、num2 第幾格、at 下次出現
    const val STUCK = "stuck"     // 卡住的地方：title 問題、refId 來源、body 後來想通的、state ok
    const val TINY = "tiny_item"  // 一張籤：title、tag 哪一筒、data icon
    const val DRAW = "tiny_draw"  // id td_d_日期：抽到的那張 title，state done
    fun key(bind: String, label: String) = "fol_" + bind.ifBlank { label }.ifBlank { "free" }
    fun on(l: List<RecordEntity>) = l.firstOrNull { it.state == "on" }
    /** 最近七天最常跑出來的一種，三次以上才說 */
    fun common(l: List<RecordEntity>, d: LocalDate): Tiny.Slip? = l.filter { (TimeUtil.dateOf(it.at) ?: d) >= d.minusDays(6) }.groupBy { it.tag }.filter { it.key.isNotBlank() && it.value.size >= 3 }.maxByOrNull { it.value.size }?.let { x -> Tiny.slips.firstOrNull { it.id == x.key } }
    fun due(l: List<RecordEntity>, d: LocalDate) = l.filter { it.state != "ok" && (TimeUtil.dateOf(it.at) ?: d) <= d }.sortedBy { it.at }
    /** 這一段可以怎麼問：有關鍵詞就問關鍵詞，沒有就問這段在講什麼 */
    fun question(t: String, terms: List<String>): String { val w = terms.firstOrNull { it.length > 1 && it in t }; return if (w != null) "用自己的話說：「$w」是什麼？" else "「${t.trim().take(14)}…」這一段在講什麼？" }
    fun drawId(set: String, d: LocalDate) = "td_${set}_" + when (set) { "w" -> "${TimeUtil.weekStart(d)}"; "m" -> d.toString().take(7); else -> "$d" }
}

suspend fun LifaRepository.deskStart(bind: String, label: String, goal: String, treat: String = "") {
    val dao = db.recordDao(); val now = TimeUtil.nowIso(); dao.getKind(Desk.LINE).filter { it.state == "on" }.forEach { dao.upsert(it.copy(state = "", updatedAt = now)) }
    val id = Desk.key(bind, label); dao.upsert((dao.getById(id) ?: RecordEntity(id, Desk.LINE)).copy(title = label, state = "on", at = now, updatedAt = now).with("goal" to goal.trim(), "treat" to treat.trim()))
}
suspend fun LifaRepository.deskEnd(id: String, next: String) { val dao = db.recordDao(); dao.getById(id)?.let { dao.upsert(it.copy(state = "", updatedAt = TimeUtil.nowIso()).with("next" to next.trim().ifBlank { it.d("next") })) } }

/** 畫起來的一段變成會回來的題目，明天第一次出現 */
suspend fun LifaRepository.askKeep(ref: String, from: String, qs: List<Pair<String, String>>): Int {
    val dao = db.recordDao(); val now = TimeUtil.nowIso(); val at = TimeUtil.today().plusDays(1).atTime(18, 0).atZone(TimeUtil.zone).toOffsetDateTime().toString(); var n = 0
    qs.filter { it.first.isNotBlank() }.forEach { (q, a) -> val id = "rq_" + Integer.toHexString((ref + q).hashCode()); if (dao.getById(id) == null) { dao.upsert(RecordEntity(id, Desk.ASK, q.trim(), a.trim(), refId = ref, at = at, updatedAt = now).with("from" to from)); n++ } }; return n
}
suspend fun LifaRepository.askGrade(r: RecordEntity, ok: Boolean) = db.recordDao().upsert(Miss.step(r, ok, TimeUtil.today()).copy(updatedAt = TimeUtil.nowIso()))

/** 籤筒第一次打開，把記下來的習慣放進去 */
/** 做完一張：養它自己的那個技能，寫了一句的話跟著留下來 */
suspend fun LifaRepository.tinyDone(r: RecordEntity, say: String = ""): Gain = db.withTransaction { val dao=db.recordDao();val latest=dao.getById(r.id)?:r;if(latest.state=="done")return@withTransaction Gain();dao.upsert(latest.copy(state = "done", body = say.trim(), updatedAt = TimeUtil.nowIso())); practiceSkill(app.everley.lifaos.data.content.TinyHow.of(r.title)?.skill ?: "sk_star", 8, "小籤：${r.title}", "tiny") }
suspend fun LifaRepository.tinySeed() { val dao = db.recordDao(); if (dao.getById("tiny_ok") != null) { // 之後才補上的那一張，只放一次
        if (dao.getById("tiny_ok2") == null) { val now = TimeUtil.nowIso(); val f = Tiny.set("f").items; dao.upsert(RecordEntity("tn_f${f.lastIndex}", Desk.TINY, f.last().first, tag = "f", sortOrder = f.lastIndex, at = now, updatedAt = now).with("icon" to f.last().second)); dao.upsert(RecordEntity("tiny_ok2", "meta", at = now)) }; return }; dao.upsert(RecordEntity("tiny_ok2", "meta", at = TimeUtil.nowIso())); val now = TimeUtil.nowIso(); Tiny.sets.forEach { s -> s.items.forEachIndexed { i, (t, ic) -> dao.upsert(RecordEntity("tn_${s.id}$i", Desk.TINY, t, tag = s.id, sortOrder = i, at = now, updatedAt = now).with("icon" to ic)) } }; dao.upsert(RecordEntity("tiny_ok", "meta", at = now)) }

/** 抽到還沒做的小籤、自己問的題目，各一行 */
internal suspend fun LifaRepository.deskToday(d: LocalDate): List<DayItem> {
    val dao = db.recordDao(); val out = ArrayList<DayItem>()
    if (Joins.on("tiny_today")) dao.getById(Desk.drawId("d", d))?.let { r -> out += DayItem("tiny:$d", DayKind.CLASS, "", r.d("icon").ifBlank { "jar" }, r.title, "小籤筒抽到的", done = r.state == "done", act = if (r.state == "done") "" else "看看", route = "tiny") }
    if (Joins.on("ask_today")) { val y = d.minusDays(1); val c = dao.getKind(CLASSLOG).filter { it.state == "done" && it.id == classId(y, it.id.substringAfterLast('_').toIntOrNull() ?: -1) && dao.getById("rc_${it.refId}") == null }.firstOrNull(); if (c != null) Academy.lesson(c.refId)?.let { l -> out += DayItem("rc:$d", DayKind.CLASS, "", "feather", "合上課本，寫下昨天的「${l.zh}」", "記得多少寫多少", act = "寫", route = "academy/recall-${l.id}") } }
    return out
}
