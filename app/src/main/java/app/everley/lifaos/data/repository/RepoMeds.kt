// File: app/src/main/java/app/everley/lifaos/data/repository/RepoMeds.kt
package app.everley.lifaos.data.repository

import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.worker.Reminders
import java.time.LocalDate

/**
 * 藥還剩幾天。吃藥提醒上的三個欄位：stock 數過的時候有幾顆（包）、stockAt 什麼時候數的、per 一次吃幾顆。
 * 之後每記一次就扣一次；只算數量，不管怎麼吃。
 */
object MedMath {
    const val LOW = 7L
    fun per(r: RecordEntity): Int = (r.d("per").toIntOrNull() ?: 1).coerceAtLeast(1)

    /** 還有幾顆；沒數過就是 null。 */
    fun left(r: RecordEntity, cares: List<RecordEntity>): Int? {
        val had = r.d("stock").toIntOrNull() ?: return null
        val since = r.d("stockAt")
        return (had - cares.count { it.refId == r.id && it.at >= since } * per(r)).coerceAtLeast(0)
    }

    /** 吃到哪一天剛好沒有：從今天還沒記的那幾次開始往後數。 */
    fun until(r: RecordEntity, cares: List<RecordEntity>, today: LocalDate): LocalDate? {
        var n = (left(r, cares) ?: return null) / per(r)
        val done = cares.filter { it.refId == r.id }.map { it.id }.toSet()
        for (i in 0L..400L) {
            val d = today.plusDays(i)
            val need = Reminders.awake(r, d).count { Reminders.logId(r, it) !in done }
            if (need > n) return d
            n -= need
        }
        return null
    }

    /** 還夠幾天；null 是沒數過，或很久都夠。 */
    fun days(r: RecordEntity, cares: List<RecordEntity>, today: LocalDate): Long? = if (r.tag != "med" || r.state == "off") null else until(r, cares, today)?.let { app.everley.lifaos.util.TimeUtil.daysBetween(today, it) }
}
