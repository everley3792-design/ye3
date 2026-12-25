// File: app/src/main/java/app/everley/lifaos/data/local/entity/EconomyEntities.kt
package app.everley.lifaos.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/** 鍊金素材碎片。 */
@Serializable
@Entity(tableName = "fragments")
data class FragmentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String = "gem",
    val colorHex: String = "#B39CE6",
    val count: Int = 0,
    val desc: String = "",
    val updatedAt: String = "",
)

object RecipeOut {
    const val REAL = "real"
    const val TICKETS = "tickets"
    const val BELLS = "bells"
    const val SEALS = "seals"
    const val FRAGMENT = "fragment"
    const val ITEM = "item"
}

/** 碎片合成配方。 */
@Serializable
@Entity(tableName = "craft_recipes")
data class CraftRecipeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val desc: String = "",
    val inputs: List<RecipeInput> = emptyList(),
    val outType: String = RecipeOut.REAL,
    val outTitle: String = "",
    val outAmount: Int = 1,
    val outFragmentId: String = "",
    /** 合成出需要花台幣的兌換券時，存款要先達到這個門檻（0 = 無） */
    val requiresDepositTwd: Int = 0,
    val crafted: Int = 0,
    val updatedAt: String = "",
    // ── v6 ──,
    val outItemId: String = "",
    val needSkill: String = "",
    val skillId: String = "",
)

/** 純現實獎勵商城（絕不販售主題皮與酒精）。 */
@Serializable
@Entity(tableName = "shop_items")
data class ShopItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    /** 美食飲品｜遊戲時間｜休息與自由｜收藏與水晶｜體驗與大獎 */
    val category: String = "美食飲品",
    val description: String = "",
    val costBells: Int = 300,
    val costSeals: Int = 0,
    val realMoneyTwd: Int = 0,
    val requiresDepositTwd: Int = 0,
    val needsCooling: Boolean = false,
    val coolingHours: Int = 24,
    /** 食物標籤，會和忌口黑名單比對 */
    val foodTags: List<String> = emptyList(),
    val isFood: Boolean = false,
    val enabled: Boolean = true,
    val sortOrder: Int = 0,
    val updatedAt: String = "",
)

object VaultStatus {
    const val COOLING = "cooling"
    const val REDEEMED = "redeemed"
    const val RELEASED = "released"
}

/** 24 小時冷靜願望箱。 */
@Serializable
@Entity(tableName = "cooling_vault")
data class CoolingVaultEntity(
    @PrimaryKey val id: String,
    val itemId: String,
    val title: String,
    val costBells: Int = 0,
    val costSeals: Int = 0,
    val realMoneyTwd: Int = 0,
    val lockedAt: String = "",
    val unlockAt: String = "",
    val status: String = VaultStatus.COOLING,
    /** manual｜surge｜budget｜item */
    val reason: String = "item",
    val resolvedAt: String = "",
    val updatedAt: String = "",
    val image: String = "",
)

/** 已兌換、放在口袋裡的現實兌換券。 */
@Serializable
@Entity(tableName = "redemptions")
data class RedemptionEntity(
    @PrimaryKey val id: String,
    val itemId: String = "",
    val title: String,
    /** shop｜vault｜gacha｜craft｜pass｜chest｜boss｜stamp */
    val source: String = "shop",
    val costBells: Int = 0,
    val costSeals: Int = 0,
    val realMoneyTwd: Int = 0,
    val redeemedAt: String = "",
    val usedAt: String = "",
    val updatedAt: String = "",
)

/** 雙軌扭蛋機：track = hint（宇宙暗示與靈感）｜reward（現實驚喜獎勵）。 */
@Serializable
@Entity(tableName = "gacha_machines")
data class GachaMachineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val track: String = "hint",
    /** free｜bells｜ticket */
    val costType: String = "ticket",
    val cost: Int = 1,
    val freeDaily: Int = 0,
    val freeUsedDate: String = "",
    val freeUsedCount: Int = 0,
    val pityEvery: Int = 10,
    val pityRarity: String = "SR",
    val pityCounter: Int = 0,
    val colorHex: String = "#8B9DF2",
    val updatedAt: String = "",
    // ── v6 ──,
    val shortName: String = "",
    val icon: String = "gacha",
    val desc: String = "",
)

/** 扭蛋獎池的一個獎項。kind：affirmation｜oc｜tarot｜word｜reward */
@Serializable
@Entity(tableName = "gacha_prizes", indices = [Index("machineId")])
data class GachaPrizeEntity(
    @PrimaryKey val id: String,
    val machineId: String,
    val title: String,
    val detail: String = "",
    val rarity: String = "N",
    val weight: Int = 10,
    val kind: String = "affirmation",
    val budgetTwd: Int = 0,
    val foodTags: List<String> = emptyList(),
    val enabled: Boolean = true,
    val updatedAt: String = "",
    // ── v6 ──,
    /** 抽中時直接發放的遊戲內獎勵 */ val rewards: List<RewardSpec> = emptyList(),
    /** kind = memory 時的回憶來源 */ val memorySrc: String = "",
    val noDup: Boolean = false,
)

@Serializable
@Entity(tableName = "gacha_pulls")
data class GachaPullEntity(
    @PrimaryKey val id: String,
    val machineId: String,
    val prizeId: String,
    val title: String,
    val rarity: String,
    val duplicate: Boolean = false,
    val at: String = "",
    val updatedAt: String = "",
)

/** 多用途轉盤。items 每行一個選項，可寫「火鍋*2」代表兩倍機率。 */
@Serializable
@Entity(tableName = "wheels")
data class WheelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val items: List<String> = emptyList(),
    /** 吃什麼類轉盤：自動濾掉忌口黑名單 */
    val filterFoods: Boolean = false,
    val spins: Int = 0,
    val updatedAt: String = "",
)

@Serializable
@Entity(tableName = "wheel_spins")
data class WheelSpinEntity(
    @PrimaryKey val id: String,
    val wheelId: String,
    val wheelName: String = "",
    val result: String,
    val at: String = "",
    val updatedAt: String = "",
)

/** 神社籤詩（只有好和更好）。 */
@Serializable
@Entity(tableName = "omikuji_slips")
data class OmikujiSlipEntity(
    @PrimaryKey val id: String,
    val rank: String,
    val text: String = "",
    val advice: String = "",
    val colorHex: String = "#FFF563",
    val updatedAt: String = "",
)

@Serializable
@Entity(tableName = "omikuji_draws")
data class OmikujiDrawEntity(
    @PrimaryKey val id: String,
    val slipId: String,
    val rank: String,
    val at: String = "",
    val updatedAt: String = "",
)

/** 硬性忌口黑名單（自動套用於轉盤、扭蛋、商城建議）。aliases 是同義詞。 */
@Serializable
@Entity(tableName = "excluded_foods")
data class ExcludedFoodEntity(
    @PrimaryKey val id: String,
    val name: String,
    val aliases: List<String> = emptyList(),
    val updatedAt: String = "",
)
