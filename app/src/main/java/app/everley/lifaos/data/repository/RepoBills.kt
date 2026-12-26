// File: app/src/main/java/app/everley/lifaos/data/repository/RepoBills.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.TransactionEntity
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

/** 固定支出（Rec.BILL）：title 名字、num 金額、refId 從哪個帳戶出；data：day 每月幾號、cat 分類、last 最後繳到哪個月（2026-12）、tx 那筆帳。 */
object BillMath {
    const val AHEAD = 3L
    fun ym(d: LocalDate): String = d.toString().take(7)
    fun dayOf(r: RecordEntity): Int = (r.d("day").toIntOrNull() ?: 1).coerceIn(1, 31)
    private fun onMonth(r: RecordEntity, m: LocalDate): LocalDate = m.withDayOfMonth(dayOf(r).coerceAtMost(m.lengthOfMonth()))
    fun paid(r: RecordEntity, today: LocalDate): Boolean = r.d("last") >= ym(today)
    /** 下一次要繳的那天：這個月還沒繳就是這個月，繳過了就是下一個還沒繳的月。 */
    fun next(r: RecordEntity, today: LocalDate): LocalDate = onMonth(r, if (paid(r, today)) runCatching { LocalDate.parse(r.d("last") + "-01").plusMonths(1) }.getOrDefault(today.withDayOfMonth(1).plusMonths(1)) else today.withDayOfMonth(1))
    /** 還有幾天；負的是過了 */
    fun days(r: RecordEntity, today: LocalDate): Long = TimeUtil.daysBetween(today, next(r, today))
    /** 三天內要繳的（過了也先留著，最多留到月底） */
    fun soon(r: RecordEntity, today: LocalDate): Boolean = r.state != "off" && days(r, today) in -10..AHEAD
    /** 今天剛繳的（在「今天」留一個勾） */
    fun justPaid(r: RecordEntity, today: LocalDate): Boolean = r.d("on") == today.toString() && paid(r, today)
    fun left(bills: List<RecordEntity>, today: LocalDate): Long = bills.filter { it.state != "off" && !paid(it, today) }.sumOf { it.num.toLong() }
}

/** 繳了：記一筆帳，這個月就不再提醒。已經繳過的再按一次是取消，那筆帳也收回來。 */
suspend fun LifaRepository.billPay(id: String): TransactionEntity? = db.withTransaction {
    val r = db.recordDao().getById(id) ?: return@withTransaction null
    val today = TimeUtil.today()
    val now = TimeUtil.nowIso()
    if (BillMath.justPaid(r, today) || BillMath.paid(r, today) && BillMath.days(r, today) > BillMath.AHEAD) {
        r.d("tx").takeIf { it.isNotBlank() }?.let { t -> db.transactionDao().getById(t)?.let { db.transactionDao().delete(it) } }
        db.recordDao().upsert(r.with("last" to runCatching { BillMath.ym(LocalDate.parse(r.d("last") + "-01").minusMonths(1)) }.getOrDefault(""), "tx" to "", "on" to "").copy(updatedAt = now))
        return@withTransaction null
    }
    val due = BillMath.next(r, today)
    val tx = if (r.num > 0) addExpense(r.num.toLong(), r.title, r.d("cat").ifBlank { "帳單" }, r.refId) else null
    db.recordDao().upsert(r.with("last" to BillMath.ym(due), "tx" to tx?.id.orEmpty(), "on" to today.toString()).copy(updatedAt = now))
    tx
}

/** 補記：選了昨天或別天，就記在那天中午。 */
suspend fun LifaRepository.moveTx(tx: TransactionEntity, day: LocalDate) {
    if (day != TimeUtil.today()) db.transactionDao().upsert(tx.copy(at = TimeUtil.startOfDayIso(day, 12), updatedAt = TimeUtil.nowIso()))
}
