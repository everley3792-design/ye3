// File: app/src/main/java/app/everley/lifaos/data/repository/RepoEconomy.kt
package app.everley.lifaos.data.repository

import kotlin.math.roundToInt
import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.util.FoodFilter
import app.everley.lifaos.util.TimeUtil
import kotlin.math.max

/*
 * 經濟流程：純現實商城、24 小時冷靜願望箱、雙軌扭蛋、轉盤、神社籤、鍊金合成、三帳戶記帳、公會木板、全域快速輸入。
 */

// ───────────────────────────── 記帳本 ─────────────────────────────

suspend fun LifaRepository.ledgerNow(): LedgerSummary =
    GameMath.ledger(db.accountDao().getAll(), db.transactionDao().getAll())

suspend fun LifaRepository.foodFilter(): FoodFilter = FoodFilter(db.excludedFoodDao().getAll())

private suspend fun LifaRepository.defaultSpendAccount(): String {
    val acc = db.accountDao().getAll()
    return acc.firstOrNull { it.kind == "fun" }?.id ?: acc.firstOrNull { !it.protectedFloor }?.id ?: acc.firstOrNull()?.id ?: ""
}

suspend fun LifaRepository.addExpense(
    amount: Long, note: String, category: String, accountId: String = "", mood: String = "平穩", platform: String = "",
): TransactionEntity {
    val now = TimeUtil.nowIso()
    val tx = TransactionEntity(
        TimeUtil.newId("tx"), TxType.EXPENSE, max(0L, amount), category.ifBlank { "其他支出" },
        accountId.ifBlank { defaultSpendAccount() }, "", mood, platform, note, emptyList(), now, now,
    )
    db.transactionDao().upsert(tx)
    skillGain("sk_caravan", 3, "記帳", null)
    return tx
}

/** 收入；split = true 時依三帳戶比例自動分配（餘數放進第一個帳戶）。 */
suspend fun LifaRepository.addIncome(
    amount: Long, note: String, category: String = "委託收入", platform: String = "", split: Boolean = true, accountId: String = "",
): List<TransactionEntity> = db.withTransaction {
    val now = TimeUtil.nowIso()
    val accounts = db.accountDao().getAll()
    val total = max(0L, amount)
    val out = mutableListOf<TransactionEntity>()
    val ratioSum = accounts.sumOf { it.ratio }
    if (!split || accounts.isEmpty() || ratioSum <= 0 || accountId.isNotBlank()) {
        val target = accountId.ifBlank { accounts.firstOrNull { it.kind == "hotel" }?.id ?: accounts.firstOrNull()?.id ?: "" }
        out += TransactionEntity(TimeUtil.newId("tx"), TxType.INCOME, total, category, target, "", "平穩", platform, note, emptyList(), now, now)
    } else {
        var used = 0L
        val parts = accounts.map { a -> a to (total * a.ratio / ratioSum) }
        parts.forEach { used += it.second }
        val remainder = total - used
        parts.forEachIndexed { i, (a, part) ->
            val v = part + if (i == 0) remainder else 0L
            if (v > 0) out += TransactionEntity(
                TimeUtil.newId("tx"), TxType.INCOME, v, category, a.id, "", "平穩", platform,
                "$note（自動分配 ${a.ratio}%）", listOf("自動分配"), now, now,
            )
        }
    }
    db.transactionDao().upsertAll(out)
    skillGain("sk_caravan", 5, "入帳", null)
    out
}

suspend fun LifaRepository.transfer(fromId: String, toId: String, amount: Long, note: String = "轉帳") {
    if (fromId == toId || amount <= 0) return
    val now = TimeUtil.nowIso()
    db.transactionDao().upsert(TransactionEntity(TimeUtil.newId("tx"), TxType.TRANSFER, amount, "轉帳", fromId, toId, "平穩", "", note, emptyList(), now, now))
}

// ───────────────────────────── 純現實商城與冷靜箱 ─────────────────────────────

/**
 * 兌換流程：鈴錢 → 星輝印章 → 存款門檻 → 記帳本可用餘額 → 冷靜鎖判斷 → 兌換。
 * 台幣獎勵在「商品要求、手動冷靜鎖、躁期導流、本週支出接近預算」任一成立時，先進 24 小時冷靜箱。
 */
/** 檢查本週可兌換的實際金額；單項超過上限也不再例外。 */
internal suspend fun LifaRepository.rewardOver(cost: Int, r: GameRulesEntity): Boolean {
    return MoneyMath.budget(r, db.transactionDao().getAll()).over(rewardWeekTwd(), cost)
}

suspend fun LifaRepository.buyItem(itemId: String): BuyOutcome = db.withTransaction {
    rolloverLocked()
    val item = db.shopItemDao().getById(itemId) ?: return@withTransaction BuyOutcome.NotFound
    if (!item.enabled) return@withTransaction BuyOutcome.NotFound
    val p = loadPlayer()
    val r = loadRules()
    val pr = prefs.current()
    if (p.bells < item.costBells) return@withTransaction BuyOutcome.NeedBells(item.costBells - p.bells)
    if (p.starSeals < item.costSeals) return@withTransaction BuyOutcome.NeedSeals(item.costSeals - p.starSeals)
    val led = ledgerNow()
    if (item.requiresDepositTwd > 0 && led.total < item.requiresDepositTwd) {
        return@withTransaction BuyOutcome.NeedDeposit(item.requiresDepositTwd.toLong(), led.total)
    }
    if (item.realMoneyTwd > 0 && led.available < item.realMoneyTwd) {
        return@withTransaction BuyOutcome.LedgerShort(item.realMoneyTwd.toLong(), led.available)
    }
    if (item.realMoneyTwd > 0) {
        val cap=rewardBudget().limit
        if(cap>=0&&item.realMoneyTwd>cap)return@withTransaction BuyOutcome.AboveWeeklyCap(cap,item.realMoneyTwd)
        val reason = when {
            // 額度用完的優先：不管品項本身要不要冷靜，都等到下週一
            rewardOver(item.realMoneyTwd, r) -> "budget"
            item.needsCooling -> "item"
            pr.coolingLock -> "manual"
            pr.energy == EnergyMode.SURGE -> "surge"
            rewardBudget().near(rewardWeekTwd(), r.autoCoolRatio) -> "near"
            r.weeklySpendLimitTwd > 0 && led.weekExpense >= r.weeklySpendLimitTwd * r.autoCoolRatio -> "spend"
            else -> ""
        }
        if (reason.isNotEmpty()) {
            if (db.coolingVaultDao().getAll().any { it.itemId == item.id && it.status == VaultStatus.COOLING }) {
                return@withTransaction BuyOutcome.AlreadyCooling
            }
            val now = TimeUtil.nowIso()
            // 超過每週額度：等到下週一（使用者決定的規則）；其他原因照冷靜時數
            val hours = if (pr.energy == EnergyMode.SURGE) maxOf(item.coolingHours, r.surgeCoolingHours) else item.coolingHours
            val unlock = if (reason == "budget") nextMondayIso() else TimeUtil.isoPlusHours(hours.coerceAtLeast(1).toLong())
            db.coolingVaultDao().upsert(
                CoolingVaultEntity(
                    TimeUtil.newId("cv"), item.id, item.title, item.costBells, item.costSeals, item.realMoneyTwd,
                    now, unlock, VaultStatus.COOLING, reason, "", now,
                ),
            )
            return@withTransaction BuyOutcome.Cooling(unlock, reason)
        }
    }
    redeemLocked(item.id, item.title, item.costBells, item.costSeals, item.realMoneyTwd, "shop")
    BuyOutcome.Redeemed(item.title)
}

private suspend fun LifaRepository.redeemLocked(itemId: String, title: String, bells: Int, seals: Int, twd: Int, source: String) {
    val p = loadPlayer()
    val now = TimeUtil.nowIso()
    storePlayer(
        p.copy(bells = p.bells - bells, starSeals = p.starSeals - seals, sealsSpent = p.sealsSpent + seals).bump("redeemed"),
    )
    db.redemptionDao().upsert(RedemptionEntity(TimeUtil.newId("rd"), itemId, title, source, bells, seals, twd, now, "", now))
}

suspend fun LifaRepository.redeemVault(vaultId: String): BuyOutcome = db.withTransaction {
    val v = db.coolingVaultDao().getById(vaultId) ?: return@withTransaction BuyOutcome.NotFound
    if (v.status != VaultStatus.COOLING) return@withTransaction BuyOutcome.NotFound
    if (!TimeUtil.isPast(v.unlockAt)) return@withTransaction BuyOutcome.StillCooling(v.unlockAt)
    val p = loadPlayer()
    if (p.bells < v.costBells) return@withTransaction BuyOutcome.NeedBells(v.costBells - p.bells)
    if (p.starSeals < v.costSeals) return@withTransaction BuyOutcome.NeedSeals(v.costSeals - p.starSeals)
    val led = ledgerNow()
    if (v.realMoneyTwd > 0 && led.available < v.realMoneyTwd) return@withTransaction BuyOutcome.LedgerShort(v.realMoneyTwd.toLong(), led.available)
    val cap=rewardBudget().limit
    if(v.realMoneyTwd>0&&cap>=0&&v.realMoneyTwd>cap)return@withTransaction BuyOutcome.AboveWeeklyCap(cap,v.realMoneyTwd)
    if (v.realMoneyTwd > 0 && rewardOver(v.realMoneyTwd, loadRules())) {
        val until = nextMondayIso()
        db.coolingVaultDao().upsert(v.copy(unlockAt = until, reason = "budget", updatedAt = TimeUtil.nowIso()))
        return@withTransaction BuyOutcome.StillCooling(until)
    }
    redeemLocked(v.itemId, v.title, v.costBells, v.costSeals, v.realMoneyTwd, "vault")
    db.coolingVaultDao().upsert(v.copy(status = VaultStatus.REDEEMED, resolvedAt = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso()))
    storePlayer(loadPlayer().bump("coolingDone"))
    BuyOutcome.Redeemed(v.title)
}

/** 冷靜之後決定不買了：給 30 鈴錢謝謝自己。 */
suspend fun LifaRepository.releaseVault(vaultId: String): Gain = db.withTransaction {
    val g = Gain()
    val v = db.coolingVaultDao().getById(vaultId) ?: return@withTransaction g
    if (v.status != VaultStatus.COOLING) return@withTransaction g
    db.coolingVaultDao().upsert(v.copy(status = VaultStatus.RELEASED, resolvedAt = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso()))
    storePlayer(award(loadPlayer(), loadRules(), 30, 0, g, raw = true).bump("coolingReleased"))
    schoolGain("money", 1, g)
    giveSticker("calm", g)
    g.notes += "謝謝你給自己時間。"
    g
}

data class RedemptionUseOutcome(val changed: Boolean, val expenseRecorded: Boolean = false, val existingExpense: Boolean = false)

/** Explicit expected state prevents a stale confirmation from spending or toggling twice.
 * Real spending requires a newly entered paid amount. Unchecking a coupon never deletes a ledger entry. */
suspend fun LifaRepository.markRedemptionUsed(id: String, used: Boolean = true, expectedUsed: Boolean = !used, actualPaid: Long? = null): RedemptionUseOutcome = db.withTransaction {
    val r = db.redemptionDao().getById(id) ?: return@withTransaction RedemptionUseOutcome(false)
    val txId = RedemptionPolicy.expenseId(id)
    val existing = db.transactionDao().getById(txId) != null
    val decision = RedemptionPolicy.decision(true,r.usedAt.isNotBlank(),expectedUsed,used,actualPaid,existing)
    if (!decision.change) return@withTransaction RedemptionUseOutcome(false,false,existing)
    val now = TimeUtil.nowIso()
    if (decision.createExpense && actualPaid != null) {
        val category = if (Regex("水晶|週邊|收藏").containsMatchIn(r.title)) "水晶週邊" else "其他支出"
        db.transactionDao().upsert(TransactionEntity(txId,TxType.EXPENSE,actualPaid,category,defaultSpendAccount(),"","平穩","","獎勵券："+r.title,listOf("獎勵券"),now,now))
        skillGain("sk_caravan",3,"記帳",null)
    }
    db.redemptionDao().upsert(r.copy(usedAt = if (used) now else "", updatedAt = now))
    RedemptionUseOutcome(true,decision.createExpense,existing)
}

// ───────────────────────────── 雙軌扭蛋 ─────────────────────────────

suspend fun LifaRepository.pullGacha(machineId: String, count: Int = 1): PullOutcome = db.withTransaction {
    rolloverLocked()
    val n = count.coerceIn(1, 10)
    var m = db.gachaMachineDao().getById(machineId) ?: return@withTransaction PullOutcome.NotEnough("找不到這台扭蛋機。")
    val filter = foodFilter()
    val whole = db.gachaPrizeDao().getForMachine(m.id).filter { it.enabled && !filter.isBlocked(it.title + " " + it.detail, it.foodTags) }
    // 額度用完，或這週還沒有收入：要花台幣的獎項先休息，只抽免費的
    val bud = rewardBudget()
    val capLeft=app.everley.lifaos.data.content.RewardCycle.remaining(bud.limit,rewardWeekTwd())
    val available=ledgerNow().available
    var reserved=0L
    val prizes=whole.filter{app.everley.lifaos.data.content.RewardCycle.prizeFits(it.budgetTwd,capLeft,available)}
    if (whole.isNotEmpty() && prizes.isEmpty()) return@withTransaction PullOutcome.NotEnough("目前剩餘預算或帳本可用金額不足以兌換此獎池。可以挑免費獎池或先休息。")
    if (prizes.isEmpty()) return@withTransaction PullOutcome.NotEnough("獎池是空的（或都被忌口清單濾掉了），先新增幾個獎項吧。")
    var p = loadPlayer()
    val r = loadRules()
    val today = TimeUtil.todayKey()
    val skills = db.lifeSkillDao().getAll()
    // 每天的免費次數（任何機器都適用；「牌感」「星圖」被動會讓暗示機多幾次）
    val freeDaily = m.freeDaily + if (m.track == "hint" && m.freeDaily > 0) Links.perkSum(skills, "freePull").roundToInt() else 0
    val used = if (m.freeUsedDate == today) m.freeUsedCount else 0
    val free = minOf(n, (freeDaily - used).coerceAtLeast(0))
    val paid = n - free
    if (paid > 0) when (m.costType) {
        "free" -> return@withTransaction PullOutcome.NotEnough("今天的免費次數用完了，明天再來。")
        "bells" -> {
            val need = app.everley.lifaos.data.content.RewardCycle.cost(m.cost,paid);if(need>Int.MAX_VALUE)return@withTransaction PullOutcome.NotEnough("需要的鈴錢數量過大。")
            if (p.bells < need) return@withTransaction PullOutcome.NotEnough("鈴錢還差 ${need - p.bells}。")
            p = p.copy(bells = p.bells - need.toInt())
        }
        else -> {
            val need = app.everley.lifaos.data.content.RewardCycle.cost(m.cost,paid);if(need>Int.MAX_VALUE)return@withTransaction PullOutcome.NotEnough("需要的扭蛋券數量過大。")
            if (p.tickets < need) return@withTransaction PullOutcome.NotEnough("扭蛋券還差 ${need - p.tickets} 張。")
            p = p.copy(tickets = p.tickets - need.toInt())
        }
    }
    if (free > 0) m = m.copy(freeUsedDate = today, freeUsedCount = used + free)
    val pityEvery = (m.pityEvery - Links.perkSum(skills, "pity").roundToInt()).coerceAtLeast(3)
    val g = Gain()
    val results = mutableListOf<PullResult>()
    val seen = mutableSetOf<String>()
    var pity = m.pityCounter
    val minIdx = GameMath.RARITIES.indexOf(m.pityRarity).coerceAtLeast(0)
    val now = TimeUtil.nowIso()
    for(drawIndex in 0 until n) {
        val eligible=prizes.filter{app.everley.lifaos.data.content.RewardCycle.prizeFits(it.budgetTwd,(capLeft-reserved).coerceAtLeast(0),(available-reserved).coerceAtLeast(0))}
        if(eligible.isEmpty())break
        val force = pity + 1 >= pityEvery
        val pool = if (force) eligible.filter { GameMath.RARITIES.indexOf(it.rarity) >= minIdx }.ifEmpty { eligible } else eligible
        val got = GameMath.weightedPick(pool, random) { it.weight * (r.rarityScale[it.rarity] ?: 1.0) } ?: pool.last()
        reserved+=got.budgetTwd.coerceAtLeast(0).toLong()
        pity = if (GameMath.RARITIES.indexOf(got.rarity) >= minIdx) 0 else (pity + 1).coerceAtMost(pityEvery)
        val dup = !got.noDup && (got.id in seen || db.gachaPullDao().countForPrize(got.id) > 0)
        seen += got.id
        var fragName: String? = null
        if (dup && r.dupFragmentId.isNotBlank()) fragName = grantFragment(r.dupFragmentId, r.dupFragmentQty, null)?.name
        val dupSticker = if (dup) giveSticker("lucky", null) else null
        when (got.kind) {
            "reward" -> grantReal(got.title, "gacha", null, got.budgetTwd)
            "fragment" -> {
                val (fid, qty) = GameMath.parseWheelItem(got.detail.ifBlank { got.title })
                grantFragment(fid, qty, null)
            }
            "oc" -> db.ocIdeaDao().upsert(OcIdeaEntity(TimeUtil.newId("oi"), got.title, "gacha", got.detail, false, now, now))
            "word" -> addWordCard(got.detail, "gacha")
            else -> Unit
        }
        val (p2, shown) = applyPrizeV6(got, p, r, g)
        p = p2
        db.gachaPullDao().upsert(GachaPullEntity(TimeUtil.newId("gh"), m.id, got.id, shown.title, got.rarity, dup, now, now))
        if (got.rarity == "SSR") p = p.bump("ssrPulls")
        results += PullResult(shown, dup, fragName, dupSticker)
    }
    val actual=results.size
    val actualFree=minOf(free,actual)
    val refund=app.everley.lifaos.data.content.RewardCycle.cost(m.cost,paid-(actual-actualFree)).toInt()
    if(refund>0)p=when(m.costType){"bells"->p.copy(bells=(p.bells.toLong()+refund).coerceAtMost(Int.MAX_VALUE.toLong()).toInt());else->p.copy(tickets=(p.tickets.toLong()+refund).coerceAtMost(Int.MAX_VALUE.toLong()).toInt())}
    if(free>0)m=m.copy(freeUsedCount=used+actualFree)
    db.gachaMachineDao().upsert(m.copy(pityCounter = pity, updatedAt = now))
    storePlayer(p.bump("gachaPulls", actual))
    PullOutcome.Pulled(results, g)
}

/** 「word|中文|例句」→ 單字卡（同一個字不重複建立）。 */
internal suspend fun LifaRepository.addWordCard(spec: String, source: String): VocabCardEntity? {
    val parts = spec.split('|').map { it.trim() }
    val word = parts.getOrNull(0).orEmpty()
    if (word.isBlank()) return null
    val existing = db.vocabCardDao().getAll().firstOrNull { it.word.equals(word, ignoreCase = true) }
    if (existing != null) return existing
    val now = TimeUtil.nowIso()
    val card = VocabCardEntity(
        id = TimeUtil.newId("vc"), word = word, zh = parts.getOrNull(1).orEmpty(),
        examples = listOfNotNull(parts.getOrNull(2)?.takeIf { it.isNotBlank() }),
        box = 1, nextReview = TimeUtil.todayKey(), source = source, createdAt = now, updatedAt = now,
    )
    db.vocabCardDao().upsert(card)
    return card
}

// ───────────────────────────── 轉盤與神社籤 ─────────────────────────────

suspend fun LifaRepository.spinWheel(wheelId: String): SpinOutcome = db.withTransaction {
    val w = db.wheelDao().getById(wheelId) ?: return@withTransaction SpinOutcome.Empty("找不到這個轉盤。")
    val parsed = w.items.filter { it.isNotBlank() }.map { GameMath.parseWheelItem(it) }
    val filter = if (w.filterFoods) foodFilter() else FoodFilter.NONE
    val (shown, removed) = parsed.partition { !filter.isBlocked(it.first) }
    if (shown.isEmpty()) return@withTransaction SpinOutcome.Empty("轉盤上沒有可以選的項目（可能都被忌口清單濾掉了）。")
    val pick = GameMath.weightedPick(shown, random) { it.second.toDouble() } ?: shown.first()
    val r = loadRules()
    val lo = minOf(r.wheelMin, r.wheelMax)
    val hi = maxOf(r.wheelMin, r.wheelMax)
    val bells = random.nextInt(lo, hi + 1)
    val g = Gain()
    val now = TimeUtil.nowIso()
    storePlayer(award(loadPlayer(), r, bells, 0, g, raw = true).bump("wheelSpins"))
    db.wheelSpinDao().upsert(WheelSpinEntity(TimeUtil.newId("ws"), w.id, w.name, pick.first, now, now))
    db.wheelDao().upsert(w.copy(spins = w.spins + 1, updatedAt = now))
    SpinOutcome.Spun(pick.first, shown.indexOf(pick), shown.map { it.first }, bells, removed.map { it.first })
}

suspend fun LifaRepository.drawOmikuji(): OmikujiOutcome = db.withTransaction {
    rolloverLocked()
    val slips = db.omikujiSlipDao().getAll()
    if (slips.isEmpty()) return@withTransaction OmikujiOutcome.Empty
    var p = loadPlayer()
    val r = loadRules()
    val today = TimeUtil.todayKey()
    val cost = if (p.omikujiDate == today) r.omikujiRetry else 0
    if (p.bells < cost) return@withTransaction OmikujiOutcome.NeedBells(cost)
    val slip = slips.random(random)
    val g = Gain()
    p = p.copy(bells = p.bells - cost)
    val bonus = random.nextInt(10, 31)
    p = award(p, r, bonus, 0, g, raw = true)
    val now = TimeUtil.nowIso()
    db.omikujiDrawDao().upsert(OmikujiDrawEntity(TimeUtil.newId("od"), slip.id, slip.rank, now, now))
    storePlayer(p.copy(omikujiDate = today, omikujiSlipId = slip.id).bump("fortuneDraws"))
    skillGain("sk_witch", 8, "神社抽籤", null)
    OmikujiOutcome.Drawn(slip, bonus, cost)
}

// ───────────────────────────── 鍊金合成 ─────────────────────────────

suspend fun LifaRepository.craft(recipeId: String): CraftOutcome = db.withTransaction {
    val rc = db.craftRecipeDao().getById(recipeId) ?: return@withTransaction CraftOutcome.NotFound
    val skills = db.lifeSkillDao().getAll()
    if (!Links.skillGateOk(rc.needSkill, skills)) return@withTransaction CraftOutcome.Missing(listOf("這個配方需要 ${Links.skillGateText(rc.needSkill, skills)} 才會解鎖"))
    val frags = db.fragmentDao().getAll().associateBy { it.id }
    val missing = rc.inputs.mapNotNull { i ->
        val have = frags[i.fragmentId]?.count ?: 0
        if (have < i.qty) "${frags[i.fragmentId]?.name ?: "素材"} 還差 ${i.qty - have}" else null
    }
    if (missing.isNotEmpty()) return@withTransaction CraftOutcome.Missing(missing)
    if (rc.requiresDepositTwd > 0) {
        val total = ledgerNow().total
        if (total < rc.requiresDepositTwd) return@withTransaction CraftOutcome.NeedDeposit(rc.requiresDepositTwd.toLong(), total)
    }
    val now = TimeUtil.nowIso()
    rc.inputs.forEach { i ->
        val f = frags.getValue(i.fragmentId)
        db.fragmentDao().upsert(f.copy(count = f.count - i.qty, updatedAt = now))
    }
    var p = loadPlayer()
    val r = loadRules()
    val g = Gain()
    when (rc.outType) {
        RecipeOut.REAL -> grantReal(rc.outTitle.ifBlank { rc.name }, "craft", g)
        RecipeOut.TICKETS -> p = award(p, r, 0, rc.outAmount, g, raw = true)
        RecipeOut.BELLS -> p = award(p, r, rc.outAmount, 0, g, raw = true)
        RecipeOut.SEALS -> p = addSeals(p, r, rc.outAmount, g, raw = true)
        RecipeOut.FRAGMENT -> grantFragment(rc.outFragmentId, rc.outAmount, g)
        RecipeOut.ITEM -> bagAdd(rc.outItemId, rc.outAmount.coerceAtLeast(1), g)
    }
    p = addPassExp(p, r, r.passExp["craft"] ?: 15, g)
    storePlayer(p.bump("crafted"))
    db.craftRecipeDao().upsert(rc.copy(crafted = rc.crafted + 1, updatedAt = now))
    skillGain(rc.skillId.ifBlank { "sk_art" }, 8, "合成：${rc.name}", g)
    // v6：「巧手工匠」「理想家園」被動：有機率退回 1 份素材
    if (rc.inputs.isNotEmpty() && random.nextDouble() * 100 < Links.perkSum(skills, "craftRefund")) {
        val back = rc.inputs.random(random)
        grantFragment(back.fragmentId, 1, g)
        g.notes += "手很巧，退回了 1 份素材"
    }
    CraftOutcome.Crafted(rc, g)
}

// ───────────────────────────── 公會木板委託 ─────────────────────────────

suspend fun LifaRepository.acceptBounty(id: String) {
    val b = db.bountyDao().getById(id) ?: return
    if (b.stage != BountyStage.POSTED) return
    db.bountyDao().upsert(b.copy(stage = BountyStage.ACCEPTED, acceptedAt = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso()))
}

/** 委託的入帳帳戶寫這個，就照比例分進三個罐子 */
const val SPLIT_JARS = "split"

/** 收到定金：一鍵入帳到委託指定的帳戶。 */
suspend fun LifaRepository.receiveDeposit(id: String): Long = db.withTransaction {
    val b = db.bountyDao().getById(id) ?: return@withTransaction 0L
    if (!b.real || b.depositPaid || b.finalPaid || b.depositTwd <= 0) return@withTransaction 0L
    val amount = b.depositTwd.coerceAtMost(b.priceTwd.coerceAtLeast(0L))
    if (amount <= 0) return@withTransaction 0L
    addIncome(amount, "定金：" + b.title, "委託定金", b.platform, split = b.accountId == SPLIT_JARS, accountId = if (b.accountId == SPLIT_JARS) "" else b.accountId)
    val stage = if (BountyStage.flow.indexOf(b.stage) < BountyStage.flow.indexOf(BountyStage.DEPOSIT)) BountyStage.DEPOSIT else b.stage
    db.bountyDao().upsert(b.copy(depositPaid = true, finalPaid = amount == b.priceTwd, stage = stage, updatedAt = TimeUtil.nowIso()))
    amount
}

suspend fun LifaRepository.setBountyStage(id: String, stage: String) {
    val b = db.bountyDao().getById(id) ?: return
    db.bountyDao().upsert(b.copy(stage = stage, updatedAt = TimeUtil.nowIso()))
}

/** 實際收款才記入帳本；交件與付款各自可完成，重點兩次不會重複入帳。 */
suspend fun LifaRepository.receiveFinalPayment(id: String): Long = db.withTransaction {
    val b = db.bountyDao().getById(id) ?: return@withTransaction 0L
    if (!b.real || b.finalPaid || b.kind != "commission") return@withTransaction 0L
    val income = (b.priceTwd - if (b.depositPaid) b.depositTwd else 0L).coerceAtLeast(0L)
    if (income > 0) addIncome(income, "委託收款：" + b.title, "委託收入", b.platform,
        split = b.accountId == SPLIT_JARS, accountId = if (b.accountId == SPLIT_JARS) "" else b.accountId)
    // 不把已交件的狀態倒退，也不因預付款就跳過草稿和確認。
    val stage = if (b.stage == BountyStage.FINAL) BountyStage.PAID else b.stage
    db.bountyDao().upsert(b.copy(depositPaid = true, finalPaid = true, stage = stage, updatedAt = TimeUtil.nowIso()))
    income
}

/** 確認檔案已交付，發放一次遊戲獎勵；不推定真的收到了錢。 */
suspend fun LifaRepository.sealBounty(id: String): Gain = db.withTransaction {
    rolloverLocked()
    val g = Gain()
    val b = db.bountyDao().getById(id) ?: return@withTransaction g
    if (b.sealedAt.isNotBlank() || b.stage == BountyStage.DELIVERED) return@withTransaction g
    val now = TimeUtil.nowIso()
    db.bountyDao().upsert(b.copy(stage = BountyStage.DELIVERED, sealedAt = now, updatedAt = now))
    var p = loadPlayer()
    val r = loadRules()
    p = award(p, r, b.rewardBells, b.rewardTickets, g)
    p = addSeals(p, r, if (b.rewardSeals > 0) b.rewardSeals else r.sealBounty, g)
    p = addPassExp(p, r, r.passExp["bounty"] ?: 50, g, milestone = true)
    p = stamp(p, g).bump("bountiesSealed")
    p = bossFinish("on:job:$id", p, r, g)
    storePlayer(p)
    skillGain("sk_art", 20, "交件", g)
    skillGain("sk_caravan", 12, "完成交件", g)
    schoolGain("commission", 3, g)
    giveSticker("gold", g)
    echo("job", g)
    g
}

// ───────────────────────────── 微任務 ─────────────────────────────

suspend fun LifaRepository.createMicroQuest(title: String): QuestEntity {
    val now = TimeUtil.nowIso()
    val q = QuestEntity(
        id = TimeUtil.newId("q"), title = title.ifBlank { "一件小小的事" }, tier = QuestTier.LOW, category = "微任務",
        durationMin = 2, rewardBells = 60, energy = "low", createdAt = now, updatedAt = now,
    )
    db.questDao().upsert(q)
    return q
}
