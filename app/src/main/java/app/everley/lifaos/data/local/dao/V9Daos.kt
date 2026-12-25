// File: app/src/main/java/app/everley/lifaos/data/local/dao/V9Daos.kt
package app.everley.lifaos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import app.everley.lifaos.data.local.entity.GardenPlotEntity
import app.everley.lifaos.data.local.entity.RoomItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GardenPlotDao : BaseDao<GardenPlotEntity> {
    @Query("SELECT * FROM garden_plots ORDER BY sortOrder") fun observeAll(): Flow<List<GardenPlotEntity>>
    @Query("SELECT * FROM garden_plots ORDER BY sortOrder") suspend fun getAll(): List<GardenPlotEntity>
    @Query("SELECT * FROM garden_plots WHERE id = :id") suspend fun getById(id: String): GardenPlotEntity?
    @Query("UPDATE garden_plots SET growth = growth + :n WHERE seedId != ''") suspend fun growAll(n: Int)
    @Query("DELETE FROM garden_plots") suspend fun clear()
}

@Dao
interface RoomItemDao : BaseDao<RoomItemEntity> {
    @Query("SELECT * FROM room_items ORDER BY z") fun observeAll(): Flow<List<RoomItemEntity>>
    @Query("SELECT * FROM room_items ORDER BY z") suspend fun getAll(): List<RoomItemEntity>
    @Query("SELECT * FROM room_items WHERE id = :id") suspend fun getById(id: String): RoomItemEntity?
    @Query("SELECT COUNT(*) FROM room_items WHERE defId = :defId") suspend fun countOf(defId: String): Int
    @Query("DELETE FROM room_items") suspend fun clear()
}
