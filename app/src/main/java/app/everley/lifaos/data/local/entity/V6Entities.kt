// File: app/src/main/java/app/everley/lifaos/data/local/entity/V6Entities.kt
package app.everley.lifaos.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * v6 連動系統的資料表：道具定義、道具袋、生效中的增益、主線鏈、毛孩照護打卡。
 * 和網頁版 v6 同一套規則與內容（內容由 assets/web_default.json 帶入）。
 */

/** 道具定義（可在工坊合成、扭蛋或寶箱取得）。fx 決定效果，v 是數值；hours 或 uses 決定持續多久。 */
@Serializable
@Entity(tableName = "item_defs")
data class ItemDefEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String = "gift",
    val colorHex: String = "#E0A048",
    val fx: String = "",
    val v: Double = 0.0,
    val hours: Int = 0,
    /** -1 代表沒有次數限制 */
    val uses: Int = -1,
    val desc: String = "",
    val npcId: String = "",
    val sortOrder: Int = 0,
    val updatedAt: String = "",
)

/** 道具袋：每種道具一列，記數量。 */
@Serializable
@Entity(tableName = "bag")
data class BagEntity(
    @PrimaryKey val itemId: String,
    val count: Int = 0,
    val updatedAt: String = "",
)

/** 生效中的增益。until 為空代表不限時間；uses 為 -1 代表不限次數。 */
@Serializable
@Entity(tableName = "buffs")
data class BuffEntity(
    @PrimaryKey val id: String,
    val itemId: String,
    val fx: String,
    val v: Double = 0.0,
    val until: String = "",
    val uses: Int = -1,
    val createdAt: String = "",
    val updatedAt: String = "",
)

/** 主線鏈：一串有前後順序的主線任務，全部完成時發放 rewards。 */
@Serializable
@Entity(tableName = "quest_chains")
data class QuestChainEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String = "flag",
    val colorHex: String = "#F2B23A",
    val doneText: String = "",
    val rewards: List<RewardSpec> = emptyList(),
    val completedAt: String = "",
    val updatedAt: String = "",
)

/** 毛孩照護打卡：同一隻（或同一組）毛孩、同一天、同一個動作只算一次。 */
@Serializable
@Entity(tableName = "pet_care_logs", indices = [Index("day"), Index("petId")])
data class PetCareLogEntity(
    @PrimaryKey val id: String,
    val petId: String,
    val day: String,
    val act: String,
    val at: String = "",
    val updatedAt: String = "",
)
