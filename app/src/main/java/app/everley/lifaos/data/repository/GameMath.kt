// File: app/src/main/java/app/everley/lifaos/data/repository/GameMath.kt
package app.everley.lifaos.data.repository

import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import kotlin.math.abs
import kotlin.random.Random

/** 純計算：不碰資料庫，方便 UI 與 Repository 共用。 */
object GameMath {
    val RARITIES = listOf("N", "R", "SR", "SSR")

    fun passLevel(exp: Int, perLevel: Int, maxLevel: Int): Int =
        (1 + exp / perLevel.coerceAtLeast(1)).coerceIn(1, maxLevel.coerceAtLeast(1))

    fun skillNeed(level: Int, r: GameRulesEntity): Int = (r.skillBase + (level - 1) * r.skillStep).coerceAtLeast(10)

    fun <T> weightedPick(items: List<T>, random: Random, weight: (T) -> Double): T? {
        val pool = items.filter { weight(it) > 0 }
        if (pool.isEmpty()) return null
        val total = pool.sumOf(weight)
        var x = random.nextDouble() * total
        for (item in pool) {
            x -= weight(item)
            if (x <= 0) return item
        }
        return pool.last()
    }

    /** 「火鍋*2」→ ("火鍋", 2) */
    fun parseWheelItem(raw: String): Pair<String, Int> {
        val m = Regex("""^(.*?)\*(\d+)\s*$""").find(raw.trim())
        return if (m != null) m.groupValues[1].trim() to (m.groupValues[2].toIntOrNull() ?: 1).coerceAtLeast(1) else raw.trim() to 1
    }

    fun weekly(quests: List<QuestEntity>): WeeklyProgress {
        val wk = quests.filter { it.tier == QuestTier.WEEKLY && it.status != QuestStatus.LATER }
        return WeeklyProgress(wk.count { it.status == QuestStatus.DONE }, wk.size)
    }

    /** 依能量檔位推薦任務：低電量 → 微任務與短任務；導流 → 創作與長任務；穩定 → 每日日課優先。 */
    fun recommended(quests: List<QuestEntity>, energy: EnergyMode, limit: Int = 3): List<QuestEntity> {
        val season = app.everley.lifaos.util.TimeUtil.seasonOf().id
        val openQuests = quests.filter { it.status == QuestStatus.OPEN && (it.season.isBlank() || it.season == season) }
        val scored = openQuests.map { q ->
            val s = when (energy) {
                EnergyMode.LOW -> (if (q.tier == QuestTier.LOW) 100 else 0) + (if (q.energy == "low") 40 else 0) - q.durationMin * 2
                EnergyMode.STEADY -> (if (q.tier == QuestTier.DAILY) 60 else 0) + (if (q.energy == "steady") 30 else 0) - abs(q.durationMin - 15)
                EnergyMode.SURGE -> (if (q.energy == "surge") 80 else 0) + (if (q.category == "創作" || q.category == "接案") 40 else 0) + q.durationMin / 4
            }
            q to s
        }
        return scored.sortedByDescending { it.second }.take(limit).map { it.first }
    }

    fun stepToward(current: Double, target: Double, step: Double): Double {
        val s = abs(step).coerceAtLeast(0.0001)
        return when {
            current < target -> minOf(target, current + s)
            current > target -> maxOf(target, current - s)
            else -> current
        }
    }

    /** 重複事件在 d 這天是否到期（date 起算、每 repeatDays 天一次） */
    fun isDueOn(ev: CalendarEventEntity, d: LocalDate): Boolean = startOf(ev, d) != null
    /** 跨幾天（0＝只有一天） */
    fun span(ev: CalendarEventEntity): Long = if (ev.endDate.isBlank()) 0 else runCatching { TimeUtil.daysBetween(LocalDate.parse(ev.date), LocalDate.parse(ev.endDate)).coerceIn(0, 60) }.getOrDefault(0)
    /** d 這天落在哪一次裡面：回傳那一次的第一天 */
    fun startOf(ev: CalendarEventEntity, d: LocalDate): LocalDate? { for (k in 0..span(ev)) { val s = d.minusDays(k); if (startsOn(ev, s)) return s }; return null }
    fun startsOn(ev: CalendarEventEntity, d: LocalDate): Boolean {
        val start = runCatching { LocalDate.parse(ev.date) }.getOrNull() ?: return false
        if (d.isBefore(start)) return false
        if (ev.repeatDays != 0 && ev.repeatUntil.isNotBlank() && d.toString() > ev.repeatUntil) return false
        if (d == start) return true
        if (ev.repeatDays == 0) return false
        // -1：每月同一天（遇到沒有 31 號的月份就算在月底那天）
        if (ev.repeatDays < 0) return d.dayOfMonth == minOf(start.dayOfMonth, d.lengthOfMonth())
        return TimeUtil.daysBetween(start, d) % ev.repeatDays == 0L
    }

    fun nextOccurrence(ev: CalendarEventEntity, from: LocalDate): LocalDate? {
        val start = runCatching { LocalDate.parse(ev.date) }.getOrNull() ?: return null
        if (!from.isAfter(start)) return start.takeIf { startsOn(ev, it) }
        if (ev.repeatDays == 0) return null
        if (ev.repeatDays < 0 || ev.repeatUntil.isNotBlank()) return (0L..400L).firstNotNullOfOrNull { i -> from.plusDays(i).takeIf { startsOn(ev, it) } }
        val diff = TimeUtil.daysBetween(start, from)
        val k = (diff + ev.repeatDays - 1) / ev.repeatDays
        return start.plusDays(k * ev.repeatDays)
    }

    fun ledger(accounts: List<AccountEntity>, txs: List<TransactionEntity>): LedgerSummary {
        val bal = accounts.associate { it.id to it.openingBalance }.toMutableMap()
        val weekStart = TimeUtil.weekStart()
        val monthStart = TimeUtil.monthStart()
        var week = 0L
        var monthExp = 0L
        var monthInc = 0L
        val byCat = mutableMapOf<String, Long>()
        val protectedIds = accounts.filter { it.protectedFloor }.map { it.id }.toSet()
        var homeOut = 0L
        for (t in txs) {
            // 家裡的錢另外記：不動到你的帳戶，也不算進這週花的
            if (t.scope == "home") { if (t.type == TxType.EXPENSE && TimeUtil.dateOf(t.at)?.isBefore(monthStart) == false) homeOut += t.amount; continue }
            when (t.type) {
                TxType.INCOME -> bal[t.accountId] = (bal[t.accountId] ?: 0L) + t.amount
                TxType.EXPENSE -> bal[t.accountId] = (bal[t.accountId] ?: 0L) - t.amount
                TxType.TRANSFER -> {
                    bal[t.accountId] = (bal[t.accountId] ?: 0L) - t.amount
                    bal[t.toAccountId] = (bal[t.toAccountId] ?: 0L) + t.amount
                }
            }
            val d = TimeUtil.dateOf(t.at) ?: continue
            if (t.type == TxType.EXPENSE) {
                if (!d.isBefore(weekStart) && t.accountId !in protectedIds) week += t.amount
                if (!d.isBefore(monthStart)) {
                    monthExp += t.amount
                    byCat[t.category.ifBlank { "其他支出" }] = (byCat[t.category.ifBlank { "其他支出" }] ?: 0L) + t.amount
                }
            } else if (t.type == TxType.INCOME && !d.isBefore(monthStart)) monthInc += t.amount
        }
        val total = bal.values.sum()
        val available = bal.filterKeys { it !in protectedIds }.values.sum()
        return LedgerSummary(bal, total, available, week, monthExp, monthInc, byCat, homeOut)
    }

    fun titleText(prefix: TitlePartEntity?, suffix: TitlePartEntity?): String =
        listOfNotNull(prefix?.text, suffix?.text).joinToString("").ifBlank { "島嶼居民" }

    fun formatNt(amount: Long): String = "NT\$" + "%,d".format(amount)
}
