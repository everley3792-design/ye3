// File: app/src/main/java/app/everley/lifaos/data/local/dao/PlayerDaos.kt
package app.everley.lifaos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import app.everley.lifaos.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerStateDao : BaseDao<PlayerStateEntity> {
    @Query("SELECT * FROM player_state ORDER BY id") fun observeAll(): Flow<List<PlayerStateEntity>>
    @Query("SELECT * FROM player_state ORDER BY id") suspend fun getAll(): List<PlayerStateEntity>
    @Query("SELECT * FROM player_state WHERE id = :id LIMIT 1") suspend fun getById(id: String): PlayerStateEntity?
    @Query("SELECT * FROM player_state WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<PlayerStateEntity?>
    @Query("SELECT COUNT(*) FROM player_state") suspend fun count(): Int
    @Query("DELETE FROM player_state") suspend fun clear()
    @Query("SELECT * FROM player_state WHERE id = 'me' LIMIT 1") fun observePlayer(): Flow<PlayerStateEntity?>
    @Query("SELECT * FROM player_state WHERE id = 'me' LIMIT 1") suspend fun getPlayer(): PlayerStateEntity?
}

@Dao
interface GameRulesDao : BaseDao<GameRulesEntity> {
    @Query("SELECT * FROM game_rules ORDER BY id") fun observeAll(): Flow<List<GameRulesEntity>>
    @Query("SELECT * FROM game_rules ORDER BY id") suspend fun getAll(): List<GameRulesEntity>
    @Query("SELECT * FROM game_rules WHERE id = :id LIMIT 1") suspend fun getById(id: String): GameRulesEntity?
    @Query("SELECT * FROM game_rules WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<GameRulesEntity?>
    @Query("SELECT COUNT(*) FROM game_rules") suspend fun count(): Int
    @Query("DELETE FROM game_rules") suspend fun clear()
    @Query("SELECT * FROM game_rules WHERE id = 'rules' LIMIT 1") fun observeRules(): Flow<GameRulesEntity?>
    @Query("SELECT * FROM game_rules WHERE id = 'rules' LIMIT 1") suspend fun getRules(): GameRulesEntity?
}

@Dao
interface ChestRewardDao : BaseDao<ChestRewardEntity> {
    @Query("SELECT * FROM chest_rewards ORDER BY pool, pct, id") fun observeAll(): Flow<List<ChestRewardEntity>>
    @Query("SELECT * FROM chest_rewards ORDER BY pool, pct, id") suspend fun getAll(): List<ChestRewardEntity>
    @Query("SELECT * FROM chest_rewards WHERE id = :id LIMIT 1") suspend fun getById(id: String): ChestRewardEntity?
    @Query("SELECT * FROM chest_rewards WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<ChestRewardEntity?>
    @Query("SELECT COUNT(*) FROM chest_rewards") suspend fun count(): Int
    @Query("DELETE FROM chest_rewards") suspend fun clear()
    @Query("SELECT * FROM chest_rewards WHERE pool = :pool ORDER BY pct, id") suspend fun getPool(pool: String): List<ChestRewardEntity>
}
