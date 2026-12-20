// File: app/src/main/java/app/everley/lifaos/data/local/dao/SafeDaos.kt
package app.everley.lifaos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import app.everley.lifaos.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SelfCareItemDao : BaseDao<SelfCareItemEntity> {
    @Query("SELECT * FROM self_care_items ORDER BY level, sortOrder") fun observeAll(): Flow<List<SelfCareItemEntity>>
    @Query("SELECT * FROM self_care_items ORDER BY level, sortOrder") suspend fun getAll(): List<SelfCareItemEntity>
    @Query("SELECT * FROM self_care_items WHERE id = :id LIMIT 1") suspend fun getById(id: String): SelfCareItemEntity?
    @Query("SELECT * FROM self_care_items WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<SelfCareItemEntity?>
    @Query("SELECT COUNT(*) FROM self_care_items") suspend fun count(): Int
    @Query("DELETE FROM self_care_items") suspend fun clear()
}

@Dao
interface SelfCareLogDao : BaseDao<SelfCareLogEntity> {
    @Query("SELECT * FROM self_care_logs ORDER BY at DESC") fun observeAll(): Flow<List<SelfCareLogEntity>>
    @Query("SELECT * FROM self_care_logs ORDER BY at DESC") suspend fun getAll(): List<SelfCareLogEntity>
    @Query("SELECT * FROM self_care_logs WHERE id = :id LIMIT 1") suspend fun getById(id: String): SelfCareLogEntity?
    @Query("SELECT * FROM self_care_logs WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<SelfCareLogEntity?>
    @Query("SELECT COUNT(*) FROM self_care_logs") suspend fun count(): Int
    @Query("DELETE FROM self_care_logs") suspend fun clear()
}

@Dao
interface JournalDao : BaseDao<JournalEntity> {
    @Query("SELECT * FROM journal ORDER BY at DESC") fun observeAll(): Flow<List<JournalEntity>>
    @Query("SELECT * FROM journal ORDER BY at DESC") suspend fun getAll(): List<JournalEntity>
    @Query("SELECT * FROM journal WHERE id = :id LIMIT 1") suspend fun getById(id: String): JournalEntity?
    @Query("SELECT * FROM journal WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<JournalEntity?>
    @Query("SELECT COUNT(*) FROM journal") suspend fun count(): Int
    @Query("DELETE FROM journal") suspend fun clear()
}

@Dao
interface LoginStampDao : BaseDao<LoginStampEntity> {
    @Query("SELECT * FROM login_stamps ORDER BY id DESC") fun observeAll(): Flow<List<LoginStampEntity>>
    @Query("SELECT * FROM login_stamps ORDER BY id DESC") suspend fun getAll(): List<LoginStampEntity>
    @Query("SELECT * FROM login_stamps WHERE id = :id LIMIT 1") suspend fun getById(id: String): LoginStampEntity?
    @Query("SELECT * FROM login_stamps WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<LoginStampEntity?>
    @Query("SELECT COUNT(*) FROM login_stamps") suspend fun count(): Int
    @Query("DELETE FROM login_stamps") suspend fun clear()
    @Query("SELECT COUNT(*) FROM login_stamps") suspend fun total(): Int
}

@Dao
interface StampMilestoneDao : BaseDao<StampMilestoneEntity> {
    @Query("SELECT * FROM stamp_milestones ORDER BY atDays") fun observeAll(): Flow<List<StampMilestoneEntity>>
    @Query("SELECT * FROM stamp_milestones ORDER BY atDays") suspend fun getAll(): List<StampMilestoneEntity>
    @Query("SELECT * FROM stamp_milestones WHERE id = :id LIMIT 1") suspend fun getById(id: String): StampMilestoneEntity?
    @Query("SELECT * FROM stamp_milestones WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<StampMilestoneEntity?>
    @Query("SELECT COUNT(*) FROM stamp_milestones") suspend fun count(): Int
    @Query("DELETE FROM stamp_milestones") suspend fun clear()
}

@Dao
interface TitlePartDao : BaseDao<TitlePartEntity> {
    @Query("SELECT * FROM title_parts ORDER BY kind, text") fun observeAll(): Flow<List<TitlePartEntity>>
    @Query("SELECT * FROM title_parts ORDER BY kind, text") suspend fun getAll(): List<TitlePartEntity>
    @Query("SELECT * FROM title_parts WHERE id = :id LIMIT 1") suspend fun getById(id: String): TitlePartEntity?
    @Query("SELECT * FROM title_parts WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<TitlePartEntity?>
    @Query("SELECT COUNT(*) FROM title_parts") suspend fun count(): Int
    @Query("DELETE FROM title_parts") suspend fun clear()
}

@Dao
interface ChronicleDao : BaseDao<ChronicleEntity> {
    @Query("SELECT * FROM chronicles ORDER BY at DESC") fun observeAll(): Flow<List<ChronicleEntity>>
    @Query("SELECT * FROM chronicles ORDER BY at DESC") suspend fun getAll(): List<ChronicleEntity>
    @Query("SELECT * FROM chronicles WHERE id = :id LIMIT 1") suspend fun getById(id: String): ChronicleEntity?
    @Query("SELECT * FROM chronicles WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<ChronicleEntity?>
    @Query("SELECT COUNT(*) FROM chronicles") suspend fun count(): Int
    @Query("DELETE FROM chronicles") suspend fun clear()
}
