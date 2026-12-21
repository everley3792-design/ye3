// File: app/src/main/java/app/everley/lifaos/data/local/dao/V6Daos.kt
package app.everley.lifaos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import app.everley.lifaos.data.local.entity.BagEntity
import app.everley.lifaos.data.local.entity.BuffEntity
import app.everley.lifaos.data.local.entity.ItemDefEntity
import app.everley.lifaos.data.local.entity.PetCareLogEntity
import app.everley.lifaos.data.local.entity.QuestChainEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDefDao : BaseDao<ItemDefEntity> {
    @Query("SELECT * FROM item_defs ORDER BY sortOrder, name") fun observeAll(): Flow<List<ItemDefEntity>>
    @Query("SELECT * FROM item_defs ORDER BY sortOrder, name") suspend fun getAll(): List<ItemDefEntity>
    @Query("SELECT * FROM item_defs WHERE id = :id LIMIT 1") suspend fun getById(id: String): ItemDefEntity?
    @Query("SELECT COUNT(*) FROM item_defs") suspend fun count(): Int
    @Query("DELETE FROM item_defs") suspend fun clear()
}

@Dao
interface BagDao : BaseDao<BagEntity> {
    @Query("SELECT * FROM bag WHERE count > 0") fun observeAll(): Flow<List<BagEntity>>
    @Query("SELECT * FROM bag") suspend fun getAll(): List<BagEntity>
    @Query("SELECT * FROM bag WHERE itemId = :id LIMIT 1") suspend fun getById(id: String): BagEntity?
    @Query("DELETE FROM bag") suspend fun clear()
}

@Dao
interface BuffDao : BaseDao<BuffEntity> {
    @Query("SELECT * FROM buffs ORDER BY createdAt") fun observeAll(): Flow<List<BuffEntity>>
    @Query("SELECT * FROM buffs ORDER BY createdAt") suspend fun getAll(): List<BuffEntity>
    @Query("DELETE FROM buffs WHERE id = :id") suspend fun deleteById(id: String)
    @Query("DELETE FROM buffs") suspend fun clear()
}

@Dao
interface QuestChainDao : BaseDao<QuestChainEntity> {
    @Query("SELECT * FROM quest_chains ORDER BY id") fun observeAll(): Flow<List<QuestChainEntity>>
    @Query("SELECT * FROM quest_chains ORDER BY id") suspend fun getAll(): List<QuestChainEntity>
    @Query("SELECT * FROM quest_chains WHERE id = :id LIMIT 1") suspend fun getById(id: String): QuestChainEntity?
    @Query("DELETE FROM quest_chains") suspend fun clear()
}

@Dao
interface PetCareLogDao : BaseDao<PetCareLogEntity> {
    @Query("SELECT * FROM pet_care_logs WHERE day = :day") fun observeDay(day: String): Flow<List<PetCareLogEntity>>
    @Query("SELECT * FROM pet_care_logs WHERE day = :day") suspend fun getDay(day: String): List<PetCareLogEntity>
    @Query("SELECT * FROM pet_care_logs ORDER BY at DESC") suspend fun getAll(): List<PetCareLogEntity>
    @Query("SELECT COUNT(*) FROM pet_care_logs") suspend fun count(): Int
    @Query("SELECT COUNT(DISTINCT day) FROM pet_care_logs") suspend fun dayCount(): Int
    @Query("DELETE FROM pet_care_logs WHERE petId = :petId AND day = :day AND act = :act") suspend fun remove(petId: String, day: String, act: String)
    @Query("DELETE FROM pet_care_logs") suspend fun clear()
}
