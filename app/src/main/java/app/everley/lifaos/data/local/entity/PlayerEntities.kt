// File: app/src/main/java/app/everley/lifaos/data/local/entity/PlayerEntities.kt
package app.everley.lifaos.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * 玩家狀態（單列，id = "me"）：雙貨幣、賽季、每日／每週狀態、奇遇、回歸 Buff、稱號與統計。
 * 只增不減的欄位（bellsLifetime、loginTotal…）絕不會被任何流程歸零。
 */
@Serializable
@Entity(tableName = "player_state")
data class PlayerStateEntity(
    @PrimaryKey val id: String = PLAYER_ID,
    val nickname: String = "Everley",
    val signature: String = "埃verley",
    val bells: Int = 0,
    val tickets: Int = 0,
    val starSeals: Int = 0,
    val bellsLifetime: Int = 0,
    val sealsLifetime: Int = 0,
    val sealsSpent: Int = 0,
    val passSeasonKey: String = "",
    val passExp: Int = 0,
    val passClaimed: List<String> = emptyList(),
    val dayKey: String = "",
    val stampedToday: Int = 0,
    /** locked｜ready｜opened */
    val chestState: String = "locked",
    val chestOptions: List<RewardSpec> = emptyList(),
    val weekKey: String = "",
    val weekClaimed: List<String> = emptyList(),
    val monthKey: String = "",
    val targetBossId: String = "",
    val lastOpenDate: String = "",
    val loginTotal: Int = 0,
    val comebackRemaining: Int = 0,
    /** 開啟 App 時要播的歡迎：comeback｜season｜carry｜空字串 */
    val pendingWelcome: String = "",
    val pendingWelcomeText: String = "",
    val fateActiveId: String = "",
    val fateAccepted: Boolean = false,
    val fateExpireAt: String = "",
    val fateNextAt: String = "",
    /** 0–100，低於 20 亮起「宇宙核准閉關中」 */
    val socialBattery: Int = 60,
    /** 今日心理性別形象：boyish｜neutral｜soft */
    val genderImage: String = "neutral",
    val titlePrefixId: String = "",
    val titleSuffixId: String = "",
    val subJobId: String = "",
    val omikujiDate: String = "",
    val omikujiSlipId: String = "",
    val stats: Map<String, Int> = emptyMap(),
    val updatedAt: String = "",
    // ── v6 今日共鳴 ──,
    val resonanceTag: String = "",
    val resonanceDay: String = "",
    val resonanceSrc: String = "",
    // ── v7：與網頁版對齊 ──
    val savingsGoalTwd: Long = 5000,
    val genderSpectrum: Int = 50,
    val genderImageId: String = "",
    val mainQuestId: String = "",
    val carryCrystalId: String = "",
    val unseenStamps: Int = 0,
    val guideStep: Int = 0,
    val guideDone: Boolean = false,
    // ── v9 ──
    /** 今天已經拿到的日常賽季 EXP（換日歸零） */
    val passDayExp: Int = 0,
    /** 休息存摺：沒打開 App 的日子存進來，之後拿到的 EXP 會加倍直到用完 */
    val restedExp: Int = 0,
    /** 今天換到的肯定語／抽到的占卜等一次性旗標（逗號分隔），例如節日活動進度 */
    val eventFlags: String = "",
    /** 頭像（data URI、pic:檔名，或 emblem:圖案:底色） */
    val avatar: String = "",
    // ── v11 個人檔案 ──
    val cover: String = "",
    val bio: String = "",
    /** 目前在做的事；過了 statusUntil 就不顯示 */
    val statusText: String = "",
    val statusUntil: String = "",
    /** 霖蘅怎麼叫你 */
    val herCall: String = "Everley",
    /** App 怎麼叫你；空白就用暱稱 */
    val appCall: String = "",
    val avatarFrame: String = "",
    val pronoun: String = "",
    val lookId: String = "",
) {
    companion object { const val PLAYER_ID = "me" }
}

/** 創世主調校面板：所有倍率、機率、保底、印章來源都在這裡（單列，id = "rules"）。 */
@Serializable
@Entity(tableName = "game_rules")
data class GameRulesEntity(
    @PrimaryKey val id: String = RULES_ID,
    val bellsMult: Double = 1.0,
    val ticketMult: Double = 1.0,
    val sealMult: Double = 1.0,
    val expMult: Double = 1.0,
    val dropMult: Double = 1.0,
    val critChance: Double = 0.15,
    val critMult: Double = 2.0,
    val dmgPerMin: Double = 1.0,
    val expPerLevel: Int = 100,
    val skillBase: Int = 100,
    val skillStep: Int = 40,
    val skillMax: Int = 50,
    val skillPerMin: Double = 2.0,
    val comebackDays: Int = 3,
    val comebackQuests: Int = 3,
    val comebackMult: Double = 2.0,
    val fateEnabled: Boolean = true,
    val fateMinMin: Int = 45,
    val fateMaxMin: Int = 180,
    val fateExpireMin: Int = 240,
    val wheelMin: Int = 5,
    val wheelMax: Int = 20,
    val omikujiRetry: Int = 50,
    val dupFragmentId: String = "fr_stardust",
    val dupFragmentQty: Int = 1,
    /** 每週「台幣獎勵」預算上限（NT$）；接近上限時自動攔截進 24 小時冷靜箱 */
    /** 每週真實獎勵額度（使用者決定：約 NT$500；超過後冷靜箱等到下週一） */
    val weeklyBudgetTwd: Int = 500,
    /** 本週支出達預算的這個比例，就自動攔截 */
    val autoCoolRatio: Double = 0.8,
    val sealWeeklyFull: Int = 1,
    val sealMonthly: Int = 2,
    val sealSeasonal: Int = 3,
    val sealYearly: Int = 10,
    val sealBounty: Int = 1,
    /** 各階任務完成時給的賽季 EXP */
    val passExp: Map<String, Int> = mapOf(
        "fate" to 6, "low" to 8, "daily" to 10, "weekly" to 20, "main" to 25,
        "monthly" to 40, "seasonal" to 60, "yearly" to 120, "boss" to 80, "craft" to 15, "bounty" to 50,
    ),
    /** 扭蛋 N/R/SR/SSR 權重倍率 */
    val rarityScale: Map<String, Double> = mapOf("N" to 1.0, "R" to 1.0, "SR" to 1.0, "SSR" to 1.0),
    val updatedAt: String = "",
    // ── v7：貨幣名稱與花費保護（創世調校可改） ──
    val bellsName: String = "鈴錢",
    val ticketsName: String = "扭蛋券",
    val sealsName: String = "星輝印章",
    val weeklySpendLimitTwd: Int = 1200,
    val defaultCoolingHours: Int = 24,
    /** 每解鎖一枚護照印章的鈴錢 */
    val stampBells: Int = 30,
    // ── v9 賽季節奏 ──
    /** 每天日常來源前幾點 EXP 全額計（0＝不限） */
    val passDailySoft: Int = 60,
    /** 超過之後的折算比例 */
    val passOverflowRate: Double = 0.4,
    /** 每個沒打開的日子存進休息存摺的 EXP */
    val restedPerDay: Int = 30,
    val restedMax: Int = 240,
    // ── v11 ──
    /** income：獎勵預算跟著最近 30 天收入走；fixed：固定用 weeklyBudgetTwd */
    val budgetMode: String = "income",
    /** 收入的幾成拿來當獎勵 */
    val budgetIncomeRate: Double = 0.1,
    /** 每天最多寄幾封日常小紙條 */
    val mailPerDay: Int = 3,
    /** 每月固定支出（電話費、飼料……） */
    val fixedMonthlyTwd: Int = 0,
    /** 高能量模式的冷靜時間（小時） */
    val surgeCoolingHours: Int = 72,
) {
    companion object { const val RULES_ID = "rules" }
}

/** 每日 3 選 1 寶箱獎池（pool = daily）與每週 25/50/75/100% 里程碑寶箱（pool = weekly）。 */
@Serializable
@Entity(tableName = "chest_rewards")
data class ChestRewardEntity(
    @PrimaryKey val id: String,
    val pool: String = "daily",
    val pct: Int = 0,
    val weight: Int = 10,
    val type: String = RewardType.BELLS,
    val amount: Int = 0,
    val fragmentId: String = "",
    val text: String = "",
    val label: String = "",
    val updatedAt: String = "",
) {
    fun toSpec() = RewardSpec(type, amount, fragmentId, text, label)
}
