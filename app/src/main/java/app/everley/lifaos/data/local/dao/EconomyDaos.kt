// File: app/src/main/java/app/everley/lifaos/data/local/dao/EconomyDaos.kt
package app.everley.lifaos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import app.everley.lifaos.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FragmentDao : BaseDao<FragmentEntity> {
    @Query("SELECT * FROM fragments ORDER BY name") fun observeAll(): Flow<List<FragmentEntity>>
    @Query("SELECT * FROM fragments ORDER BY name") suspend fun getAll(): List<FragmentEntity>
    @Query("SELECT * FROM fragments WHERE id = :id LIMIT 1") suspend fun getById(id: String): FragmentEntity?
    @Query("SELECT * FROM fragments WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<FragmentEntity?>
    @Query("SELECT COUNT(*) FROM fragments") suspend fun count(): Int
    @Query("DELETE FROM fragments") suspend fun clear()
}

@Dao
interface CraftRecipeDao : BaseDao<CraftRecipeEntity> {
    @Query("SELECT * FROM craft_recipes ORDER BY name") fun observeAll(): Flow<List<CraftRecipeEntity>>
    @Query("SELECT * FROM craft_recipes ORDER BY name") suspend fun getAll(): List<CraftRecipeEntity>
    @Query("SELECT * FROM craft_recipes WHERE id = :id LIMIT 1") suspend fun getById(id: String): CraftRecipeEntity?
    @Query("SELECT * FROM craft_recipes WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<CraftRecipeEntity?>
    @Query("SELECT COUNT(*) FROM craft_recipes") suspend fun count(): Int
    @Query("DELETE FROM craft_recipes") suspend fun clear()
}

@Dao
interface ShopItemDao : BaseDao<ShopItemEntity> {
    @Query("SELECT * FROM shop_items ORDER BY sortOrder, category, costBells") fun observeAll(): Flow<List<ShopItemEntity>>
    @Query("SELECT * FROM shop_items ORDER BY sortOrder, category, costBells") suspend fun getAll(): List<ShopItemEntity>
    @Query("SELECT * FROM shop_items WHERE id = :id LIMIT 1") suspend fun getById(id: String): ShopItemEntity?
    @Query("SELECT * FROM shop_items WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<ShopItemEntity?>
    @Query("SELECT COUNT(*) FROM shop_items") suspend fun count(): Int
    @Query("DELETE FROM shop_items") suspend fun clear()
}

@Dao
interface CoolingVaultDao : BaseDao<CoolingVaultEntity> {
    @Query("SELECT * FROM cooling_vault ORDER BY lockedAt DESC") fun observeAll(): Flow<List<CoolingVaultEntity>>
    @Query("SELECT * FROM cooling_vault ORDER BY lockedAt DESC") suspend fun getAll(): List<CoolingVaultEntity>
    @Query("SELECT * FROM cooling_vault WHERE id = :id LIMIT 1") suspend fun getById(id: String): CoolingVaultEntity?
    @Query("SELECT * FROM cooling_vault WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<CoolingVaultEntity?>
    @Query("SELECT COUNT(*) FROM cooling_vault") suspend fun count(): Int
    @Query("DELETE FROM cooling_vault") suspend fun clear()
}

@Dao
interface RedemptionDao : BaseDao<RedemptionEntity> {
    @Query("SELECT * FROM redemptions ORDER BY redeemedAt DESC") fun observeAll(): Flow<List<RedemptionEntity>>
    @Query("SELECT * FROM redemptions ORDER BY redeemedAt DESC") suspend fun getAll(): List<RedemptionEntity>
    @Query("SELECT * FROM redemptions WHERE id = :id LIMIT 1") suspend fun getById(id: String): RedemptionEntity?
    @Query("SELECT * FROM redemptions WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<RedemptionEntity?>
    @Query("SELECT COUNT(*) FROM redemptions") suspend fun count(): Int
    @Query("DELETE FROM redemptions") suspend fun clear()
}

@Dao
interface GachaMachineDao : BaseDao<GachaMachineEntity> {
    @Query("SELECT * FROM gacha_machines ORDER BY name") fun observeAll(): Flow<List<GachaMachineEntity>>
    @Query("SELECT * FROM gacha_machines ORDER BY name") suspend fun getAll(): List<GachaMachineEntity>
    @Query("SELECT * FROM gacha_machines WHERE id = :id LIMIT 1") suspend fun getById(id: String): GachaMachineEntity?
    @Query("SELECT * FROM gacha_machines WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<GachaMachineEntity?>
    @Query("SELECT COUNT(*) FROM gacha_machines") suspend fun count(): Int
    @Query("DELETE FROM gacha_machines") suspend fun clear()
}

@Dao
interface GachaPrizeDao : BaseDao<GachaPrizeEntity> {
    @Query("SELECT * FROM gacha_prizes ORDER BY machineId, rarity, title") fun observeAll(): Flow<List<GachaPrizeEntity>>
    @Query("SELECT * FROM gacha_prizes ORDER BY machineId, rarity, title") suspend fun getAll(): List<GachaPrizeEntity>
    @Query("SELECT * FROM gacha_prizes WHERE id = :id LIMIT 1") suspend fun getById(id: String): GachaPrizeEntity?
    @Query("SELECT * FROM gacha_prizes WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<GachaPrizeEntity?>
    @Query("SELECT COUNT(*) FROM gacha_prizes") suspend fun count(): Int
    @Query("DELETE FROM gacha_prizes") suspend fun clear()
    @Query("SELECT * FROM gacha_prizes WHERE machineId = :machineId") suspend fun getForMachine(machineId: String): List<GachaPrizeEntity>
    @Query("SELECT * FROM gacha_prizes WHERE machineId = :machineId ORDER BY rarity, title") fun observeForMachine(machineId: String): Flow<List<GachaPrizeEntity>>
}

@Dao
interface GachaPullDao : BaseDao<GachaPullEntity> {
    @Query("SELECT * FROM gacha_pulls ORDER BY at DESC") fun observeAll(): Flow<List<GachaPullEntity>>
    @Query("SELECT * FROM gacha_pulls ORDER BY at DESC") suspend fun getAll(): List<GachaPullEntity>
    @Query("SELECT * FROM gacha_pulls WHERE id = :id LIMIT 1") suspend fun getById(id: String): GachaPullEntity?
    @Query("SELECT * FROM gacha_pulls WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<GachaPullEntity?>
    @Query("SELECT COUNT(*) FROM gacha_pulls") suspend fun count(): Int
    @Query("DELETE FROM gacha_pulls") suspend fun clear()
    @Query("SELECT COUNT(*) FROM gacha_pulls WHERE prizeId = :prizeId") suspend fun countForPrize(prizeId: String): Int
}

@Dao
interface WheelDao : BaseDao<WheelEntity> {
    @Query("SELECT * FROM wheels ORDER BY name") fun observeAll(): Flow<List<WheelEntity>>
    @Query("SELECT * FROM wheels ORDER BY name") suspend fun getAll(): List<WheelEntity>
    @Query("SELECT * FROM wheels WHERE id = :id LIMIT 1") suspend fun getById(id: String): WheelEntity?
    @Query("SELECT * FROM wheels WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<WheelEntity?>
    @Query("SELECT COUNT(*) FROM wheels") suspend fun count(): Int
    @Query("DELETE FROM wheels") suspend fun clear()
}

@Dao
interface WheelSpinDao : BaseDao<WheelSpinEntity> {
    @Query("SELECT * FROM wheel_spins ORDER BY at DESC") fun observeAll(): Flow<List<WheelSpinEntity>>
    @Query("SELECT * FROM wheel_spins ORDER BY at DESC") suspend fun getAll(): List<WheelSpinEntity>
    @Query("SELECT * FROM wheel_spins WHERE id = :id LIMIT 1") suspend fun getById(id: String): WheelSpinEntity?
    @Query("SELECT * FROM wheel_spins WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<WheelSpinEntity?>
    @Query("SELECT COUNT(*) FROM wheel_spins") suspend fun count(): Int
    @Query("DELETE FROM wheel_spins") suspend fun clear()
}

@Dao
interface OmikujiSlipDao : BaseDao<OmikujiSlipEntity> {
    @Query("SELECT * FROM omikuji_slips ORDER BY `rank`") fun observeAll(): Flow<List<OmikujiSlipEntity>>
    @Query("SELECT * FROM omikuji_slips ORDER BY `rank`") suspend fun getAll(): List<OmikujiSlipEntity>
    @Query("SELECT * FROM omikuji_slips WHERE id = :id LIMIT 1") suspend fun getById(id: String): OmikujiSlipEntity?
    @Query("SELECT * FROM omikuji_slips WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<OmikujiSlipEntity?>
    @Query("SELECT COUNT(*) FROM omikuji_slips") suspend fun count(): Int
    @Query("DELETE FROM omikuji_slips") suspend fun clear()
}

@Dao
interface OmikujiDrawDao : BaseDao<OmikujiDrawEntity> {
    @Query("SELECT * FROM omikuji_draws ORDER BY at DESC") fun observeAll(): Flow<List<OmikujiDrawEntity>>
    @Query("SELECT * FROM omikuji_draws ORDER BY at DESC") suspend fun getAll(): List<OmikujiDrawEntity>
    @Query("SELECT * FROM omikuji_draws WHERE id = :id LIMIT 1") suspend fun getById(id: String): OmikujiDrawEntity?
    @Query("SELECT * FROM omikuji_draws WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<OmikujiDrawEntity?>
    @Query("SELECT COUNT(*) FROM omikuji_draws") suspend fun count(): Int
    @Query("DELETE FROM omikuji_draws") suspend fun clear()
}

@Dao
interface ExcludedFoodDao : BaseDao<ExcludedFoodEntity> {
    @Query("SELECT * FROM excluded_foods ORDER BY name") fun observeAll(): Flow<List<ExcludedFoodEntity>>
    @Query("SELECT * FROM excluded_foods ORDER BY name") suspend fun getAll(): List<ExcludedFoodEntity>
    @Query("SELECT * FROM excluded_foods WHERE id = :id LIMIT 1") suspend fun getById(id: String): ExcludedFoodEntity?
    @Query("SELECT * FROM excluded_foods WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<ExcludedFoodEntity?>
    @Query("SELECT COUNT(*) FROM excluded_foods") suspend fun count(): Int
    @Query("DELETE FROM excluded_foods") suspend fun clear()
}
