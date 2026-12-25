// File: app/src/main/java/app/everley/lifaos/data/repository/GameResults.kt
package app.everley.lifaos.data.repository

import app.everley.lifaos.data.local.entity.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** 三種貨幣的顯示名稱（創世調校可以改名）。用 snapshot state，改完畫面會跟著更新。 */
object Currency {
    var bells by androidx.compose.runtime.mutableStateOf("鈴錢")
    var tickets by androidx.compose.runtime.mutableStateOf("扭蛋券")
    var seals by androidx.compose.runtime.mutableStateOf("星輝印章")
    fun apply(r: GameRulesEntity) { bells = r.bellsName.ifBlank { "鈴錢" }; tickets = r.ticketsName.ifBlank { "扭蛋券" }; seals = r.sealsName.ifBlank { "星輝印章" } }
}

/** 一次動作得到的所有東西（用來顯示「獲得物品」彈窗）。 */
class Gain {
    var bells: Int = 0
    var tickets: Int = 0
    var seals: Int = 0
    var passExp: Int = 0
    var passLevelUp: Int = 0
    var chestUnlocked: Boolean = false
    var comebackApplied: Boolean = false
    val fragments: MutableList<Pair<String, Int>> = mutableListOf()
    val realRewards: MutableList<String> = mutableListOf()
    val skillLevelUps: MutableList<String> = mutableListOf()
    val notes: MutableList<String> = mutableListOf()
    val stickers: MutableList<String> = mutableListOf()

    val isEmpty: Boolean
        get() = bells == 0 && tickets == 0 && seals == 0 && fragments.isEmpty() && realRewards.isEmpty() && notes.isEmpty() && stickers.isEmpty()

    /** 一行一個的人類可讀摘要 */
    fun lines(): List<String> = buildList {
        if (bells != 0) add("${Currency.bells} ${if (bells > 0) "+" else ""}$bells")
        if (tickets != 0) add("${Currency.tickets} ${if (tickets > 0) "+" else ""}$tickets")
        if (seals != 0) add("${Currency.seals} +$seals")
        fragments.forEach { (n, q) -> add("$n ×$q") }
        realRewards.forEach { add("兌換券：$it") }
        if (stickers.isNotEmpty()) add(if (stickers.size == 1) "一張新貼紙" else "貼紙 ×${stickers.size}")
        if (passExp > 0) add("賽季 EXP +$passExp")
        if (passLevelUp > 0) add("通行證升到 Lv.$passLevelUp！")
        skillLevelUps.forEach { add("技能升級：$it") }
        if (chestUnlocked) add("今日寶箱解鎖了")
        if (comebackApplied) add("休養歸來 Buff：獎勵加倍")
        addAll(notes)
    }
}

sealed interface QuestOutcome {
    data class Progressed(val quest: QuestEntity, val gain: Gain) : QuestOutcome
    data class Completed(val quest: QuestEntity, val gain: Gain) : QuestOutcome
    /** v6：門檻還沒打開（技能等級、前置任務或隱藏條件） */
    data class Locked(val quest: QuestEntity, val reason: String) : QuestOutcome
    data object AlreadyDone : QuestOutcome
    data object NotFound : QuestOutcome
}

data class HitResult(
    val bossId: String,
    val bossName: String,
    val damage: Int,
    val crit: Boolean,
    val hpLeft: Int,
    val hpMax: Int,
    val defeated: Boolean,
    val loot: List<String>,
)

data class FocusResult(val gain: Gain, val hit: HitResult?)

sealed interface ClaimOutcome {
    data class Claimed(val gain: Gain) : ClaimOutcome
    data class NotYet(val reason: String) : ClaimOutcome
    data object AlreadyClaimed : ClaimOutcome
    data object NotFound : ClaimOutcome
}

sealed interface BuyOutcome {
    data class NeedBells(val missing: Int) : BuyOutcome
    data class NeedSeals(val missing: Int) : BuyOutcome
    data class NeedDeposit(val goal: Long, val have: Long) : BuyOutcome
    data class LedgerShort(val need: Long, val available: Long) : BuyOutcome
    data class Cooling(val unlockAt: String, val reason: String) : BuyOutcome
    data object AlreadyCooling : BuyOutcome
    data class StillCooling(val unlockAt: String) : BuyOutcome
    data class Redeemed(val title: String) : BuyOutcome
    data object NotFound : BuyOutcome
}

data class PullResult(val prize: GachaPrizeEntity, val duplicate: Boolean, val fragmentName: String?, val sticker: String? = null)

sealed interface PullOutcome {
    data class Pulled(val results: List<PullResult>, val gain: Gain = Gain()) : PullOutcome
    data class NotEnough(val reason: String) : PullOutcome
}

sealed interface SpinOutcome {
    /** index 是在 shown（已過濾後選項）中的位置，供轉盤動畫停格 */
    data class Spun(val label: String, val index: Int, val shown: List<String>, val bells: Int, val filteredOut: List<String>) : SpinOutcome
    data class Empty(val reason: String) : SpinOutcome
}

sealed interface OmikujiOutcome {
    data class Drawn(val slip: OmikujiSlipEntity, val bells: Int, val paid: Int) : OmikujiOutcome
    data class NeedBells(val cost: Int) : OmikujiOutcome
    data object Empty : OmikujiOutcome
}

sealed interface CraftOutcome {
    data class Crafted(val recipe: CraftRecipeEntity, val gain: Gain) : CraftOutcome
    data class Missing(val lines: List<String>) : CraftOutcome
    data class NeedDeposit(val goal: Long, val have: Long) : CraftOutcome
    data object NotFound : CraftOutcome
}

sealed interface ExpeditionOutcome {
    data class Sent(val run: ExpeditionRunEntity) : ExpeditionOutcome
    data class Busy(val unitName: String) : ExpeditionOutcome
    data class Returned(val run: ExpeditionRunEntity, val loot: List<String>) : ExpeditionOutcome
    data object NotReady : ExpeditionOutcome
    data object NotFound : ExpeditionOutcome
}

sealed interface QuickOutcome {
    data class Logged(val message: String) : QuickOutcome
    data class QuestDone(val message: String, val gain: Gain) : QuickOutcome
    data class Search(val text: String) : QuickOutcome
}

data class TarotDraw(val reading: TarotReadingEntity, val card: TarotCardEntity, val deck: TarotDeckEntity?)

data class RolloverReport(
    val newDay: Boolean = false,
    val welcome: String = "",
    val welcomeText: String = "",
    val lettersDelivered: Int = 0,
)

data class LedgerSummary(
    val balances: Map<String, Long> = emptyMap(),
    val total: Long = 0,
    /** 不含「生存底線」帳戶的可用餘額：兌換台幣獎勵時用這個數字核對 */
    val available: Long = 0,
    val weekExpense: Long = 0,
    val monthExpense: Long = 0,
    val monthIncome: Long = 0,
    val expenseByCategory: Map<String, Long> = emptyMap(),
    /** 家裡的錢這個月的支出（分開記，不算進上面） */
    val homeExpense: Long = 0,
)

data class PassInfo(
    val seasonKey: String = "",
    val festivalName: String = "",
    val level: Int = 1,
    val maxLevel: Int = 30,
    val expIntoLevel: Int = 0,
    val expPerLevel: Int = 100,
    val totalExp: Int = 0,
    val claimable: Int = 0,
    val daysLeft: Int = 0,
)

data class WeeklyProgress(val done: Int = 0, val total: Int = 0) {
    val pct: Int get() = if (total == 0) 0 else (done * 100 / total)
}

data class ActiveFate(val fate: FateEntity, val accepted: Boolean, val expireAt: String)
