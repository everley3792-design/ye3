// File: app/src/main/java/app/everley/lifaos/data/local/entity/V9Entities.kt
package app.everley.lifaos.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/** 花園的一塊地。種下去之後靠蓋章和專注長大；不會枯、不會過期、不用補澆水。 */
@Serializable
@Entity(tableName = "garden_plots")
data class GardenPlotEntity(
    @PrimaryKey val id: String,
    /** 對應 GardenCatalog 的種子 id；空白＝空地 */
    val seedId: String = "",
    val growth: Int = 0,
    val plantedAt: String = "",
    /** 今天有沒有被溫柔地澆過水（只是加成，不澆也會長） */
    val wateredDay: String = "",
    val harvests: Int = 0,
    val sortOrder: Int = 0,
    val updatedAt: String = "",
)

/** 小屋裡的一件家具（或壁紙、地板）。位置用 0–1 的比例存，換手機也不會跑掉。 */
@Serializable
@Entity(tableName = "room_items")
data class RoomItemEntity(
    @PrimaryKey val id: String,
    /** 對應 RoomCatalog 的家具 id */
    val defId: String,
    val placed: Boolean = false,
    val x: Double = 0.5,
    val y: Double = 0.7,
    val flip: Boolean = false,
    val z: Int = 0,
    val obtainedAt: String = "",
    val updatedAt: String = "",
)
