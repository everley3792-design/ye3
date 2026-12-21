// File: app/src/main/java/app/everley/lifaos/data/local/entity/QuestEntities.kt
package app.everley.lifaos.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

object QuestTier {
    const val FATE = "fate"
    const val DAILY = "daily"
    const val WEEKLY = "weekly"
    const val MONTHLY = "monthly"
    const val SEASONAL = "seasonal"
    const val YEARLY = "yearly"
    const val MAIN = "main"
    const val LOW = "low"
    val pyramid = listOf(FATE, DAILY, WEEKLY, MONTHLY, SEASONAL, YEARLY, MAIN, LOW)
    fun label(t: String) = when (t) {
        FATE -> "突發奇遇"; DAILY -> "每日日課"; WEEKLY -> "每週團本"; MONTHLY -> "每月遠征"
        SEASONAL -> "每季慶典"; YEARLY -> "年度史詩"; MAIN -> "主線目標"; LOW -> "低電量微任務"; else -> t
    }
}

object QuestStatus {
    const val OPEN = "todo"
    const val DONE = "done"
    const val LATER = "later"
}

/** 六階任務金字塔的一張任務卡。 */
@Serializable
@Entity(tableName = "quests", indices = [Index("tier"), Index("status")])
data class QuestEntity(
    @PrimaryKey val id: String,
    val title: String,
    val tier: String = QuestTier.DAILY,
    val category: String = "",
    val note: String = "",
    val durationMin: Int = 5,
    val rewardBells: Int = 60,
    val rewardTickets: Int = 0,
    val rewardSeals: Int = 0,
    /** 推薦給哪個能量檔：any｜low｜steady｜surge */
    val energy: String = "any",
    val status: String = QuestStatus.OPEN,
    val doneAt: String = "",
    val subtasks: List<Subtask> = emptyList(),
    val target: Int = 1,
    val progress: Int = 0,
    /** 每月遠征：已經被繼承了幾個月（只是紀錄，不是扣分） */
    val carried: Int = 0,
    /** any｜new｜full */
    val moon: String = "any",
    /** spring｜summer｜autumn｜winter｜空字串 */
    val season: String = "",
    val rolling: Boolean = false,
    val rollDays: Int = 0,
    val skillId: String = "",
    val dropFragmentId: String = "",
    val dropQty: Int = 1,
    val dropChance: Int = 35,
    val linkedOverrideId: String = "",
    val sortOrder: Int = 0,
    val createdAt: String = "",
    val updatedAt: String = "",
    // ── v6 連動 ──,
    val tags: List<String> = emptyList(),
    val chainId: String = "",
    val chainStep: Int = 0,
    val afterId: String = "",
    /** 「技能 id:等級」，例如 sk_art:5 */ val needSkill: String = "",
    val trackStat: String = "",
    val trackPer: Int = 1,
    val trackBase: Int = -1,
    val doneCount: Int = 0,
    val hidden: Boolean = false,
    val revealStat: String = "",
    val revealGte: Int = 0,
    val revealHint: String = "",
)

/** 首頁飄來的氣球／信鴿奇遇卡池。 */
@Serializable
@Entity(tableName = "fates")
data class FateEntity(
    @PrimaryKey val id: String,
    val title: String,
    /** balloon｜pigeon */
    val kind: String = "balloon",
    val note: String = "",
    val minutes: Int = 1,
    val rewardBells: Int = 60,
    val rewardTickets: Int = 0,
    val dropFragmentId: String = "",
    val dropQty: Int = 1,
    val enabled: Boolean = true,
    val updatedAt: String = "",
    // ── v6 條件 ──,
    val tags: List<String> = emptyList(),
    val season: String = "",
    val energy: List<String> = emptyList(),
    val needSkill: String = "",
)

/** 季節通行證 Lv.1–30（可增刪，等級可超過 30）。 */
@Serializable
@Entity(tableName = "pass_levels")
data class PassLevelEntity(
    @PrimaryKey val id: String,
    val lv: Int,
    val type: String = RewardType.BELLS,
    val amount: Int = 0,
    val fragmentId: String = "",
    val text: String = "",
    val label: String = "",
    /** 稱號詞彙獎勵要放在 prefix 或 suffix */
    val partKind: String = "prefix",
    val updatedAt: String = "",
) {
    fun toSpec() = RewardSpec(type, amount, fragmentId, text, label, partKind)
}

/** 四季慶典（id = spring｜summer｜autumn｜winter）。 */
@Serializable
@Entity(tableName = "festivals")
data class FestivalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val desc: String = "",
    val colorHex: String = "#56BA5A",
    val expBonus: Int = 0,
    val updatedAt: String = "",
)

/** 往季紀錄。id = 賽季 key（例如 2026-winter）。 */
@Serializable
@Entity(tableName = "season_history")
data class SeasonHistoryEntity(
    @PrimaryKey val id: String,
    val level: Int = 1,
    val exp: Int = 0,
    val autoClaimed: Int = 0,
    val updatedAt: String = "",
)

object BossUnit {
    const val MINUTES = "min"
    const val STEPS = "step"
}

/** 多天磨血 Boss（永不回血）。 */
@Serializable
@Entity(tableName = "bosses")
data class BossEntity(
    @PrimaryKey val id: String,
    val name: String,
    /** slime｜fog｜maze｜ghost｜blob */
    val shape: String = "slime",
    val colorHex: String = "#8FD66B",
    val desc: String = "",
    val unit: String = BossUnit.MINUTES,
    val hpMax: Int = 30,
    val hp: Int = 30,
    val steps: List<BossStep> = emptyList(),
    val rewardBells: Int = 300,
    val rewardTickets: Int = 1,
    val rewardSeals: Int = 0,
    val dropFragmentId: String = "",
    val dropQty: Int = 1,
    val realReward: String = "",
    /** active｜defeated */
    val status: String = "active",
    val defeatCount: Int = 0,
    val defeatedAt: String = "",
    val updatedAt: String = "",
    // ── v5/v6 ──,
    /** 弱點分類，逗號分隔（例如「畫畫,寫作」） */ val weak: String = "",
    val phaseLine: String = "",
    val phase2: Boolean = false,
    val elite: Boolean = false,
)

/** Boss 每一次被打的紀錄（跨天累積）。 */
@Serializable
@Entity(tableName = "boss_hits", indices = [Index("bossId")])
data class BossHitEntity(
    @PrimaryKey val id: String,
    val bossId: String,
    val dmg: Int,
    val crit: Boolean = false,
    val source: String = "",
    val at: String = "",
    val updatedAt: String = "",
)

/** 8 大生活技能（可新增自訂技能）。 */
@Serializable
@Entity(tableName = "life_skills")
data class LifeSkillEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String = "star",
    val colorHex: String = "#56BA5A",
    val level: Int = 1,
    val exp: Int = 0,
    val desc: String = "",
    val perk: String = "",
    /** 升級時自動把這個現實覆寫參數往 4D 目標推一格 */
    val linkedOverrideId: String = "",
    /** 用來自動判斷任務屬於哪個技能的關鍵字 */
    val keywords: List<String> = emptyList(),
    val sortOrder: Int = 0,
    val updatedAt: String = "",
    // ── v6 連動 ──,
    val tags: List<String> = emptyList(),
    val perks: List<PerkSpec> = emptyList(),
)

@Serializable
@Entity(tableName = "skill_logs", indices = [Index("skillId")])
data class SkillLogEntity(
    @PrimaryKey val id: String,
    val skillId: String,
    val exp: Int,
    val why: String = "",
    val at: String = "",
    val updatedAt: String = "",
)

/** 多用途計時器預設卡（起步鐘、番茄鐘、生活／靈性計時）。 */
@Serializable
@Entity(tableName = "timer_presets")
data class TimerPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    /** starter｜pomodoro｜life｜spirit */
    val kind: String = "life",
    val workMin: Int = 25,
    val breakMin: Int = 0,
    val rounds: Int = 1,
    val icon: String = "timer",
    val colorHex: String = "#0CC6B8",
    val skillId: String = "",
    val sortOrder: Int = 0,
    val updatedAt: String = "",
    /** v7：生活計時卡可以同時跑好幾張（0 = 沒在跑；pausedLeftMs ≥ 0 = 暫停中剩餘毫秒） */
    val endAtMs: Long = 0,
    val pausedLeftMs: Long = -1,
)

/** 每一次專注完成的紀錄（番茄鐘、起步鐘、手動補記）。 */
@Serializable
@Entity(tableName = "focus_logs")
data class FocusLogEntity(
    @PrimaryKey val id: String,
    val minutes: Int,
    val source: String = "",
    val questId: String = "",
    val at: String = "",
    val updatedAt: String = "",
)
