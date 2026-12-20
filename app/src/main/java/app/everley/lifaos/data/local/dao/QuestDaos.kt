// File: app/src/main/java/app/everley/lifaos/data/local/dao/QuestDaos.kt
package app.everley.lifaos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import app.everley.lifaos.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestDao : BaseDao<QuestEntity> {
    @Query("SELECT * FROM quests ORDER BY sortOrder, createdAt, title") fun observeAll(): Flow<List<QuestEntity>>
    @Query("SELECT * FROM quests ORDER BY sortOrder, createdAt, title") suspend fun getAll(): List<QuestEntity>
    @Query("SELECT * FROM quests WHERE id = :id LIMIT 1") suspend fun getById(id: String): QuestEntity?
    @Query("SELECT * FROM quests WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<QuestEntity?>
    @Query("SELECT COUNT(*) FROM quests") suspend fun count(): Int
    @Query("DELETE FROM quests") suspend fun clear()
    @Query("SELECT * FROM quests WHERE tier = :tier ORDER BY sortOrder, createdAt") fun observeTier(tier: String): Flow<List<QuestEntity>>
}

@Dao
interface FateDao : BaseDao<FateEntity> {
    @Query("SELECT * FROM fates ORDER BY title") fun observeAll(): Flow<List<FateEntity>>
    @Query("SELECT * FROM fates ORDER BY title") suspend fun getAll(): List<FateEntity>
    @Query("SELECT * FROM fates WHERE id = :id LIMIT 1") suspend fun getById(id: String): FateEntity?
    @Query("SELECT * FROM fates WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<FateEntity?>
    @Query("SELECT COUNT(*) FROM fates") suspend fun count(): Int
    @Query("DELETE FROM fates") suspend fun clear()
}

@Dao
interface PassLevelDao : BaseDao<PassLevelEntity> {
    @Query("SELECT * FROM pass_levels ORDER BY lv, id") fun observeAll(): Flow<List<PassLevelEntity>>
    @Query("SELECT * FROM pass_levels ORDER BY lv, id") suspend fun getAll(): List<PassLevelEntity>
    @Query("SELECT * FROM pass_levels WHERE id = :id LIMIT 1") suspend fun getById(id: String): PassLevelEntity?
    @Query("SELECT * FROM pass_levels WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<PassLevelEntity?>
    @Query("SELECT COUNT(*) FROM pass_levels") suspend fun count(): Int
    @Query("DELETE FROM pass_levels") suspend fun clear()
}

@Dao
interface FestivalDao : BaseDao<FestivalEntity> {
    @Query("SELECT * FROM festivals ORDER BY id") fun observeAll(): Flow<List<FestivalEntity>>
    @Query("SELECT * FROM festivals ORDER BY id") suspend fun getAll(): List<FestivalEntity>
    @Query("SELECT * FROM festivals WHERE id = :id LIMIT 1") suspend fun getById(id: String): FestivalEntity?
    @Query("SELECT * FROM festivals WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<FestivalEntity?>
    @Query("SELECT COUNT(*) FROM festivals") suspend fun count(): Int
    @Query("DELETE FROM festivals") suspend fun clear()
}

@Dao
interface SeasonHistoryDao : BaseDao<SeasonHistoryEntity> {
    @Query("SELECT * FROM season_history ORDER BY id DESC") fun observeAll(): Flow<List<SeasonHistoryEntity>>
    @Query("SELECT * FROM season_history ORDER BY id DESC") suspend fun getAll(): List<SeasonHistoryEntity>
    @Query("SELECT * FROM season_history WHERE id = :id LIMIT 1") suspend fun getById(id: String): SeasonHistoryEntity?
    @Query("SELECT * FROM season_history WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<SeasonHistoryEntity?>
    @Query("SELECT COUNT(*) FROM season_history") suspend fun count(): Int
    @Query("DELETE FROM season_history") suspend fun clear()
}

@Dao
interface BossDao : BaseDao<BossEntity> {
    @Query("SELECT * FROM bosses ORDER BY status, name") fun observeAll(): Flow<List<BossEntity>>
    @Query("SELECT * FROM bosses ORDER BY status, name") suspend fun getAll(): List<BossEntity>
    @Query("SELECT * FROM bosses WHERE id = :id LIMIT 1") suspend fun getById(id: String): BossEntity?
    @Query("SELECT * FROM bosses WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<BossEntity?>
    @Query("SELECT COUNT(*) FROM bosses") suspend fun count(): Int
    @Query("DELETE FROM bosses") suspend fun clear()
}

@Dao
interface BossHitDao : BaseDao<BossHitEntity> {
    @Query("SELECT * FROM boss_hits ORDER BY at DESC") fun observeAll(): Flow<List<BossHitEntity>>
    @Query("SELECT * FROM boss_hits ORDER BY at DESC") suspend fun getAll(): List<BossHitEntity>
    @Query("SELECT * FROM boss_hits WHERE id = :id LIMIT 1") suspend fun getById(id: String): BossHitEntity?
    @Query("SELECT * FROM boss_hits WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<BossHitEntity?>
    @Query("SELECT COUNT(*) FROM boss_hits") suspend fun count(): Int
    @Query("DELETE FROM boss_hits") suspend fun clear()
    @Query("SELECT * FROM boss_hits WHERE bossId = :bossId ORDER BY at DESC LIMIT :limit") fun observeForBoss(bossId: String, limit: Int): Flow<List<BossHitEntity>>
    @Query("DELETE FROM boss_hits WHERE bossId = :bossId") suspend fun clearForBoss(bossId: String)
}

@Dao
interface LifeSkillDao : BaseDao<LifeSkillEntity> {
    @Query("SELECT * FROM life_skills ORDER BY sortOrder, name") fun observeAll(): Flow<List<LifeSkillEntity>>
    @Query("SELECT * FROM life_skills ORDER BY sortOrder, name") suspend fun getAll(): List<LifeSkillEntity>
    @Query("SELECT * FROM life_skills WHERE id = :id LIMIT 1") suspend fun getById(id: String): LifeSkillEntity?
    @Query("SELECT * FROM life_skills WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<LifeSkillEntity?>
    @Query("SELECT COUNT(*) FROM life_skills") suspend fun count(): Int
    @Query("DELETE FROM life_skills") suspend fun clear()
}

@Dao
interface SkillLogDao : BaseDao<SkillLogEntity> {
    @Query("SELECT * FROM skill_logs ORDER BY at DESC") fun observeAll(): Flow<List<SkillLogEntity>>
    @Query("SELECT * FROM skill_logs ORDER BY at DESC") suspend fun getAll(): List<SkillLogEntity>
    @Query("SELECT * FROM skill_logs WHERE id = :id LIMIT 1") suspend fun getById(id: String): SkillLogEntity?
    @Query("SELECT * FROM skill_logs WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<SkillLogEntity?>
    @Query("SELECT COUNT(*) FROM skill_logs") suspend fun count(): Int
    @Query("DELETE FROM skill_logs") suspend fun clear()
    @Query("SELECT * FROM skill_logs WHERE skillId = :skillId ORDER BY at DESC LIMIT :limit") fun observeForSkill(skillId: String, limit: Int): Flow<List<SkillLogEntity>>
}

@Dao
interface TimerPresetDao : BaseDao<TimerPresetEntity> {
    @Query("SELECT * FROM timer_presets ORDER BY sortOrder, name") fun observeAll(): Flow<List<TimerPresetEntity>>
    @Query("SELECT * FROM timer_presets ORDER BY sortOrder, name") suspend fun getAll(): List<TimerPresetEntity>
    @Query("SELECT * FROM timer_presets WHERE id = :id LIMIT 1") suspend fun getById(id: String): TimerPresetEntity?
    @Query("SELECT * FROM timer_presets WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<TimerPresetEntity?>
    @Query("SELECT COUNT(*) FROM timer_presets") suspend fun count(): Int
    @Query("DELETE FROM timer_presets") suspend fun clear()
}

@Dao
interface FocusLogDao : BaseDao<FocusLogEntity> {
    @Query("SELECT * FROM focus_logs ORDER BY at DESC") fun observeAll(): Flow<List<FocusLogEntity>>
    @Query("SELECT * FROM focus_logs ORDER BY at DESC") suspend fun getAll(): List<FocusLogEntity>
    @Query("SELECT * FROM focus_logs WHERE id = :id LIMIT 1") suspend fun getById(id: String): FocusLogEntity?
    @Query("SELECT * FROM focus_logs WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<FocusLogEntity?>
    @Query("SELECT COUNT(*) FROM focus_logs") suspend fun count(): Int
    @Query("DELETE FROM focus_logs") suspend fun clear()
    @Query("SELECT COALESCE(SUM(minutes), 0) FROM focus_logs WHERE at >= :fromIso") suspend fun minutesSince(fromIso: String): Int
}
