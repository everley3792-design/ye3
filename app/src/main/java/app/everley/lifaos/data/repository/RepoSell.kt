// File: app/src/main/java/app/everley/lifaos/data/repository/RepoSell.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.content.Adopt
import app.everley.lifaos.data.content.Auction
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.LocalDateTime

/** 一隻設計賣出去之後走到哪：等匯款、等確認、收到了、交件了 */
object Sell {
    const val WAIT = "wait"; const val CHECK = "check"; const val PAID = "paid"; const val SENT = "sent"
    val STEPS = listOf(WAIT to "待付款", CHECK to "待確認", PAID to "已收款", SENT to "交件了")
    /** 17.1 以前賣出的沒有這一欄，當成都走完了 */
    fun step(d: RecordEntity): String = if (d.state != "賣出") "" else d.d("flow").ifBlank { SENT }
    fun open(l: List<RecordEntity>): List<RecordEntity> = l.filter { step(it).let { s -> s.isNotBlank() && s != SENT } }.sortedBy { it.d("soldAt") }
    /** 同一位買家、還沒付款的，結標訊息合成一則 */
    fun together(d: RecordEntity, all: List<RecordEntity>): List<RecordEntity> = if (d.state != "賣出" || d.d("buyer").isBlank()) listOf(d) else (all.filter { it.id != d.id && it.d("buyer").trim().equals(d.d("buyer").trim(), true) && step(it) == step(d) && step(it) != SENT } + d).sortedBy { it.d("soldAt") }
    fun planned(d: RecordEntity, launches: List<RecordEntity>): LocalDateTime? = launches.firstOrNull { it.refId == d.refId && d.refId.isNotBlank() && it.state != "over" }?.let { St.iso(it.until) }
    fun auction(d: RecordEntity, launches: List<RecordEntity>, bids: List<RecordEntity>, now: LocalDateTime = LocalDateTime.now()): Auction.State = Auction.state(d.num2, d.d("cap").toDoubleOrNull() ?: 0.0, planned(d, launches), bids.filter { it.refId == d.id }, now)
}

/** 記一筆出價，回傳這一筆之後的狀況（有沒有延長、有沒有碰到攔截價）。結標時間寫回那一隻，提醒會跟著改。 */
suspend fun LifaRepository.bidAdd(id: String, who: String, much: Double): Auction.State? = db.withTransaction {
    val dao = db.recordDao(); val d = dao.getById(id) ?: return@withTransaction null; val now = TimeUtil.nowIso()
    dao.upsert(RecordEntity(TimeUtil.newId("sb"), St.BID, who.trim(), refId = id, num = much, at = now, updatedAt = now)); bidEnd(id)
    Sell.auction(d, dao.getKind(St.LAUNCH), dao.getKind(St.BID))
}
suspend fun LifaRepository.bidEnd(id: String) { val dao = db.recordDao(); val d = dao.getById(id) ?: return; val s = Sell.auction(d, dao.getKind(St.LAUNCH), dao.getKind(St.BID)); dao.upsert(d.with("end" to s.end?.toString().orEmpty(), "way" to "bid").copy(updatedAt = TimeUtil.nowIso())) }

/** 成交：這一隻、客戶名片、授權紀錄、歸屬一次寫好；錢等收到才記帳。 */
suspend fun LifaRepository.sellDone(id: String, buyer: String, price: Double, where: String, pay: String, biz: Boolean) = db.withTransaction {
    val dao = db.recordDao(); val d = dao.getById(id) ?: return@withTransaction; val now = TimeUtil.nowIso(); val who = buyer.trim()
    val hand = listOf("埃verley", who, TimeUtil.todayKey(), if (biz) "第一次出售・商斷" else "第一次出售・買斷").joinToString("｜") { it.replace("｜", " ") }
    dao.upsert(d.copy(state = "賣出", num2 = price, updatedAt = now).with("buyer" to who, "host" to who, "soldAt" to now, "pay" to pay, "lic" to if (biz) "biz" else "own", "flow" to Sell.WAIT, "hands" to (d.d("hands").split("\n").filter { it.isNotBlank() } + hand).joinToString("\n")))
    if (who.isNotBlank() && dao.getKind("client").none { it.title.equals(who, true) }) dao.upsert(RecordEntity(TimeUtil.newId("cl"), "client", who, at = now, updatedAt = now).with("where" to where, "pay" to pay))
}

/** 款項往前走一步。真的收到才進帳本，照罐子比例分好；每一隻只會記一次。 */
suspend fun LifaRepository.sellStep(id: String, to: String, tail: String = ""): Gain? = db.withTransaction {
    val dao = db.recordDao(); val d = dao.getById(id) ?: return@withTransaction null; val now = TimeUtil.nowIso()
    val booked = d.d("booked").isNotBlank(); val sum = Adopt.total(d)
    dao.upsert(d.with("flow" to to, "tail" to tail.ifBlank { d.d("tail") }, "paidAt" to if (to == Sell.PAID && d.d("paidAt").isBlank()) now else d.d("paidAt"), "booked" to if (to == Sell.PAID) "1" else d.d("booked"), "sentAt" to if (to == Sell.SENT) now else d.d("sentAt")).copy(updatedAt = now))
    if (to != Sell.PAID || booked || sum <= 0) return@withTransaction null
    addIncome(sum.toLong(), "${Adopt.kind(d).zh}：${Adopt.name(d)}", d.d("pay").takeIf { it in setOf("賣貨便", "duidui") } ?: "委託收入", d.d("pay")); artPractice(25, "賣出設計")
}

/** 今天售設要做的：等匯款、確認入帳、交件 */
internal fun sellToday(designs: List<RecordEntity>, d: LocalDate): List<DayItem> = Sell.open(designs).mapNotNull { x ->
    val sold = TimeUtil.dateOf(x.d("soldAt")) ?: return@mapNotNull null; if (d < sold) return@mapNotNull null
    val (t, sub) = when (Sell.step(x)) { Sell.WAIT -> "傳匯款資訊給${x.d("buyer")}" to "文字已經寫好了"; Sell.CHECK -> "看${x.d("buyer")}的款項進來了沒" to (if (x.d("tail").isNotBlank()) "後五碼 ${x.d("tail")}" else ""); else -> "交件給${x.d("buyer")}" to "背景圖檔和透明圖檔" }
    DayItem("sell:${x.id}", DayKind.STUDIO, x.id, if (Sell.step(x) == Sell.PAID) "gift" else "bells", "$t：${Adopt.name(x)}", sub, act = "打開", route = "atelier/sell:${x.id}")
}
