// File: app/src/main/java/app/everley/lifaos/data/repository/RepoLife.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.util.TimeUtil
import app.everley.lifaos.worker.Reminders
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.roundToInt

/*
 * 11.2 低電量與錢：跟著收入走的獎勵額度、這週還能花、慢慢買、睡眠與能量紀錄、週報、高能量小燈、小船。
 * 只記錄、只描述，不評分、不下結論。
 */

// ───────────────────────────── 錢 ─────────────────────────────

/** 每週獎勵額度。limit = -1 代表不限制；0 代表這週只有免費獎勵。 */
data class RewardBudget(val limit: Int = 500, val income30: Long = 0, val byIncome: Boolean = false) {
    val freeOnly: Boolean get() = limit == 0
    fun over(used: Int, cost: Int = 0): Boolean = limit >= 0 && (if (cost <= 0) used.coerceAtLeast(0) >= limit else used.coerceAtLeast(0).toLong() + cost.toLong() > limit.toLong())
    fun near(used: Int, ratio: Double): Boolean = limit in 1..Int.MAX_VALUE && used >= limit * ratio
}

object MoneyMath {
    private val SKIP = setOf("校正", "期初餘額", "轉帳")

    fun income30(txs: List<TransactionEntity>, today: LocalDate = TimeUtil.today()): Long = txs.filter { it.type == TxType.INCOME && it.scope != "home" && it.category !in SKIP }.filter { t -> TimeUtil.dateOf(t.at)?.let { !it.isBefore(today.minusDays(29)) && !it.isAfter(today) } == true }.sumOf { it.amount }

    fun budget(r: GameRulesEntity, txs: List<TransactionEntity>): RewardBudget {
        val inc = income30(txs)
        if (r.budgetMode != "income") return RewardBudget(if (r.weeklyBudgetTwd <= 0) -1 else r.weeklyBudgetTwd, inc, false)
        val w = ((inc * r.budgetIncomeRate * 7 / 30) / 10).roundToInt() * 10
        return RewardBudget(w.coerceIn(0, 1500), inc, true)
    }

    /** 這週還能花：能花的帳戶，扣掉這個月還沒付的固定支出，再平均分到剩下的週數。 */
    data class Safe(val left: Long, val week: Long, val spent: Long, val fixedLeft: Long, val pot: Long)

    fun safe(r: GameRulesEntity, accounts: List<AccountEntity>, txs: List<TransactionEntity>, today: LocalDate = TimeUtil.today(), bills: List<app.everley.lifaos.data.local.entity.RecordEntity> = emptyList()): Safe {
        val led = GameMath.ledger(accounts, txs)
        val open = accounts.filter { !it.protectedFloor && it.kind in setOf("fun", "life") }.ifEmpty { accounts.filter { !it.protectedFloor } }.map { it.id }.toSet()
        val pot = led.balances.filterKeys { it in open }.values.sum().coerceAtLeast(0)
        val ws = TimeUtil.weekStart(today); val ms = TimeUtil.monthStart(today)
        val mine = txs.filter { it.scope != "home" && it.type == TxType.EXPENSE }
        val spent = mine.filter { it.accountId in open && TimeUtil.dateOf(it.at)?.isBefore(ws) == false }.sumOf { it.amount }
        val paid = mine.filter { it.category in setOf("帳單", "固定支出", "房租", "電信") && TimeUtil.dateOf(it.at)?.isBefore(ms) == false }.sumOf { it.amount }
        // 固定支出一筆一筆列過的，就照那份清單；沒列的用大概的總數
        val fixedLeft = if (bills.isNotEmpty()) BillMath.left(bills, today) else (r.fixedMonthlyTwd - paid).coerceAtLeast(0)
        val end = today.withDayOfMonth(today.lengthOfMonth())
        val weeks = (TimeUtil.daysBetween(ws, end) / 7 + 1).coerceAtLeast(1)
        val week = ((pot + spent - fixedLeft).coerceAtLeast(0)) / weeks
        return Safe((week - spent).coerceAtLeast(0), week, spent, fixedLeft, pot)
    }
}

suspend fun LifaRepository.rewardBudget(): RewardBudget = MoneyMath.budget(loadRules(), db.transactionDao().getAll())

/** 慢慢買：先拍下來放進冷靜箱。普通日子 24 小時，高能量時 72 小時。 */
suspend fun LifaRepository.slowBuy(title: String, price: Int, image: String, note: String): CoolingVaultEntity {
    val r = loadRules()
    val h = if (prefs.current().energy == EnergyMode.SURGE) r.surgeCoolingHours else 24
    val now = TimeUtil.nowIso()
    val v = CoolingVaultEntity(TimeUtil.newId("cv"), note, title, 0, 0, price, now, TimeUtil.isoPlusHours(h.toLong()), VaultStatus.COOLING, "slow", "", now, image)
    db.coolingVaultDao().upsert(v)
    return v
}

/** 想清楚了，決定買：用自己的錢記一筆支出，不佔獎勵額度。 */
suspend fun LifaRepository.slowBuyDone(id: String, category: String = "生活用品") = db.withTransaction {
    val v = db.coolingVaultDao().getById(id) ?: return@withTransaction
    if (v.realMoneyTwd > 0) addExpense(v.realMoneyTwd.toLong(), v.title, category)
    db.coolingVaultDao().upsert(v.copy(status = VaultStatus.REDEEMED, resolvedAt = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso()))
    storePlayer(loadPlayer().bump("coolingDone"))
}

suspend fun LifaRepository.slowBuyLater(id: String) {
    val v = db.coolingVaultDao().getById(id) ?: return
    val h = if (prefs.current().energy == EnergyMode.SURGE) loadRules().surgeCoolingHours else 24
    db.coolingVaultDao().upsert(v.copy(lockedAt = TimeUtil.nowIso(), unlockAt = TimeUtil.isoPlusHours(h.toLong()), updatedAt = TimeUtil.nowIso()))
}

// ───────────────────────────── 睡眠、能量、週報 ─────────────────────────────

suspend fun LifaRepository.logSleep(day: LocalDate, hours: Double, quality: Int, note: String = "") {
    db.recordDao().upsert(RecordEntity("sleep_$day", Rec.SLEEP, body = note, num = hours, num2 = quality.toDouble(), tag = day.toString(), at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso()))
}

/** 換能量檔位時順手記一筆，週報才看得到起伏。 */
suspend fun LifaRepository.logEnergy(mode: EnergyMode) {
    val d = TimeUtil.todayKey()
    db.recordDao().upsert(RecordEntity("energy_$d", Rec.ENERGY, state = mode.name, tag = d, at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso()))
}

/** 一天的四件事。沒有記的就是 null，畫面上留空白，不補 0。 */
data class DayFacts(val day: LocalDate, val sleep: Double?, val sleepQ: Int?, val mood: Int?, val moodName: String, val energy: String, val spent: Long, val done: Int, val meds: Int, val medsPlan: Int, val waves: Int, val notes: List<String>)

object WeekMath {
    fun facts(days: Int, end: LocalDate, records: List<RecordEntity>, journals: List<JournalEntity>, txs: List<TransactionEntity>, quests: List<QuestEntity>, logs: List<SkillLogEntity>): List<DayFacts> {
        val from = end.minusDays(days - 1L)
        val sleep = records.filter { it.kind == Rec.SLEEP }.associateBy { it.tag }
        val energy = records.filter { it.kind == Rec.ENERGY }.associateBy { it.tag }
        val waves = records.filter { it.kind == Rec.CRAVE }.groupBy { TimeUtil.dateOf(it.at) }
        val meds = records.filter { it.kind == Rec.CARE && it.tag == "med" }.groupBy { Reminders.dayOf(it.id) ?: TimeUtil.dateOf(it.at) }
        val plan = records.filter { it.kind == Rec.REMIND && it.tag == "med" && it.state != "off" }
        val now = LocalDateTime.now()
        // 那一天真的響過幾次：還沒建立的、沒選的星期、還沒到的時間都不算，給醫師看的數字才公平
        fun rang(d: LocalDate) = plan.sumOf { r ->
            val since = TimeUtil.parse(r.at)?.atZone(TimeUtil.zone)?.toLocalDateTime() ?: LocalDateTime.MIN
            Reminders.on(r, d).count { it.isAfter(since) && it.isBefore(now) }
        }
        val byJ = journals.groupBy { TimeUtil.dateOf(it.at) }
        val out = txs.filter { it.type == TxType.EXPENSE && it.scope != "home" }.groupBy { TimeUtil.dateOf(it.at) }
        val doneBy = quests.filter { it.doneAt.isNotBlank() }.groupBy { TimeUtil.dateOf(it.doneAt) }
        val logBy = logs.groupBy { TimeUtil.dateOf(it.at) }
        return (0 until days).map { i ->
            val d = from.plusDays(i.toLong())
            val s = sleep[d.toString()]
            val j = byJ[d].orEmpty().maxByOrNull { it.at }
            DayFacts(
                d, s?.num, s?.num2?.toInt()?.takeIf { it > 0 }, j?.moodLevel, j?.mood.orEmpty(), energy[d.toString()]?.state.orEmpty(), out[d].orEmpty().sumOf { it.amount },
                maxOf(doneBy[d].orEmpty().size, logBy[d].orEmpty().size), meds[d].orEmpty().size, rang(d), waves[d].orEmpty().size,
                listOfNotNull(s?.body?.takeIf { it.isNotBlank() }),
            )
        }
    }

    /** 只描述看到的，不解釋原因、不下結論。 */
    fun observe(f: List<DayFacts>): List<String> = buildList {
        fun md(d: LocalDate) = "${d.monthValue}/${d.dayOfMonth}"
        val sl = f.filter { it.sleep != null }
        if (sl.isNotEmpty()) {
            add("有記睡眠的 ${sl.size} 天，平均 %.1f 小時".format(sl.map { it.sleep!! }.average()) + if (sl.size > 1) "；最短 ${md(sl.minBy { it.sleep!! }.day)}（%.1f），最長 ${md(sl.maxBy { it.sleep!! }.day)}（%.1f）。".format(sl.minOf { it.sleep!! }, sl.maxOf { it.sleep!! }) else "。")
        }
        val mo = f.filter { it.moodName.isNotBlank() }
        if (mo.isNotEmpty()) add("心情：" + mo.groupingBy { it.moodName }.eachCount().entries.sortedByDescending { it.value }.joinToString("、") { "${it.key} ${it.value} 天" } + "。")
        val en = f.filter { it.energy.isNotBlank() }
        if (en.isNotEmpty()) add("電量：" + en.groupingBy { it.energy }.eachCount().entries.sortedByDescending { it.value }.joinToString("、") { "${energyName(it.key)} ${it.value} 天" } + "。")
        val sp = f.sumOf { it.spent }
        if (sp > 0) add("花了 ${GameMath.formatNt(sp)}，最多的一天是 ${md(f.maxBy { it.spent }.day)}（${GameMath.formatNt(f.maxOf { it.spent })}）。")
        val plan = f.sumOf { it.medsPlan }; val meds = f.sumOf { it.meds }
        if (plan > 0 || meds > 0) add("吃藥提醒：記了 $meds 次" + if (plan >= meds) "，這段時間一共提醒 $plan 次。" else "。")
        val wv = f.sumOf { it.waves }
        if (wv > 0) add("上船 $wv 次。")
        val done = f.sumOf { it.done }
        if (done > 0) add("做完 $done 件事。")
    }

    fun energyName(s: String) = when (s) { "LOW" -> "低電量"; "SURGE" -> "高能量"; "STEADY" -> "穩定"; else -> s }

    /** 高能量小燈：最近三天有沒有睡得少、花得多、任務爆量。回傳看到的事，兩件以上才亮。 */
    fun lamp(f: List<DayFacts>, energy: EnergyMode): List<String> {
        if (f.size < 10) return emptyList()
        val last = f.takeLast(3); val past = f.dropLast(3)
        return buildList {
            val short = last.filter { (it.sleep ?: 99.0) < 5.5 }
            if (short.size >= 2) add("這三天有 ${short.size} 天睡不到 5 個半小時")
            val s3 = last.sumOf { it.spent }; val avg = past.map { it.spent }.average()
            if (s3 >= 600 && s3 > avg * 3 * 2) add("這三天花了 ${GameMath.formatNt(s3)}，比平常多")
            val d3 = last.sumOf { it.done }; val da = past.map { it.done }.average()
            if (d3 >= 12 && d3 > da * 3 * 2) add("這三天做了 $d3 件事，比平常多很多")
            if (energy == EnergyMode.SURGE || last.count { (it.mood ?: 0) >= 3 } >= 2) add("這幾天的能量偏高")
        }.let { if (it.size >= 2) it else emptyList() }
    }
}

// ───────────────────────────── 今天先這樣、小船 ─────────────────────────────

/** 今天先這樣：這一天就算過完了。給一點點鈴錢，沒有任何條件。 */
suspend fun LifaRepository.dayDone(): Gain = db.withTransaction {
    val g = Gain()
    val d = TimeUtil.nightDay().toString()
    if (db.recordDao().getById("day_$d") != null) return@withTransaction g
    db.recordDao().upsert(RecordEntity("day_$d", Rec.DAYDONE, title = "今天先這樣", tag = d, at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso()))
    val early = java.time.LocalTime.now().hour in 6..17
    storePlayer(award(loadPlayer(), loadRules(), 30, 0, g, raw = true).bump("restDays").let { if (early) it.bump("earlyDone") else it })
    skillGain("sk_heal", 6, "今天先這樣", g)
    restStep(g)
    g
}

/** 小船靠岸。result：passed（浪過去了）｜still（還在）｜drank（喝了也記下來，不歸零） */
suspend fun LifaRepository.boatLand(start: Int, end: Int, result: String, trigger: String, did: String): Gain = db.withTransaction {
    val g = Gain()
    db.recordDao().upsert(RecordEntity(TimeUtil.newId("bt"), Rec.CRAVE, title = trigger, body = did, state = result, num = start.toDouble(), num2 = end.toDouble(), at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso()))
    storePlayer(award(loadPlayer(), loadRules(), 40, 0, g, raw = true).bump(if (result == "passed") "boatPassed" else "boatRides"))
    skillGain("sk_heal", if (result == "passed") 12 else 8, "小船", g)
    g
}

/** 畫畫相關的小事：繪藝 EXP，加上有機會掉一點顏料碎片。 */
suspend fun LifaRepository.artPractice(exp: Int, why: String): Gain = db.withTransaction {
    val g = Gain()
    storePlayer(award(loadPlayer(), loadRules(), exp * 3, 0, g).bump("artPractices"))
    skillGain("sk_art", exp, why, g)
    db.fragmentDao().getAll().firstOrNull { "顏料" in it.name || "靈感" in it.name }?.let { if (random.nextInt(100) < 45) grantFragment(it.id, 1, g) }
    schoolGain("art", 1, g)
    giveSticker("paint", g, daily = true)
    g
}
