// File: app/src/main/java/app/everley/lifaos/data/local/dao/ManifestDaos.kt
package app.everley.lifaos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import app.everley.lifaos.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface RealityDomainDao : BaseDao<RealityDomainEntity> {
    @Query("SELECT * FROM reality_domains ORDER BY sortOrder, name") fun observeAll(): Flow<List<RealityDomainEntity>>
    @Query("SELECT * FROM reality_domains ORDER BY sortOrder, name") suspend fun getAll(): List<RealityDomainEntity>
    @Query("SELECT * FROM reality_domains WHERE id = :id LIMIT 1") suspend fun getById(id: String): RealityDomainEntity?
    @Query("SELECT * FROM reality_domains WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<RealityDomainEntity?>
    @Query("SELECT COUNT(*) FROM reality_domains") suspend fun count(): Int
    @Query("DELETE FROM reality_domains") suspend fun clear()
}

@Dao
interface RealityOverrideDao : BaseDao<RealityOverrideEntity> {
    @Query("SELECT * FROM reality_overrides ORDER BY domainId, sortOrder, label") fun observeAll(): Flow<List<RealityOverrideEntity>>
    @Query("SELECT * FROM reality_overrides ORDER BY domainId, sortOrder, label") suspend fun getAll(): List<RealityOverrideEntity>
    @Query("SELECT * FROM reality_overrides WHERE id = :id LIMIT 1") suspend fun getById(id: String): RealityOverrideEntity?
    @Query("SELECT * FROM reality_overrides WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<RealityOverrideEntity?>
    @Query("SELECT COUNT(*) FROM reality_overrides") suspend fun count(): Int
    @Query("DELETE FROM reality_overrides") suspend fun clear()
    @Query("SELECT * FROM reality_overrides WHERE domainId = :domainId ORDER BY sortOrder, label") fun observeForDomain(domainId: String): Flow<List<RealityOverrideEntity>>
}

@Dao
interface ManifestLogDao : BaseDao<ManifestLogEntity> {
    @Query("SELECT * FROM manifest_logs ORDER BY at DESC") fun observeAll(): Flow<List<ManifestLogEntity>>
    @Query("SELECT * FROM manifest_logs ORDER BY at DESC") suspend fun getAll(): List<ManifestLogEntity>
    @Query("SELECT * FROM manifest_logs WHERE id = :id LIMIT 1") suspend fun getById(id: String): ManifestLogEntity?
    @Query("SELECT * FROM manifest_logs WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<ManifestLogEntity?>
    @Query("SELECT COUNT(*) FROM manifest_logs") suspend fun count(): Int
    @Query("DELETE FROM manifest_logs") suspend fun clear()
}

@Dao
interface AffirmationFolderDao : BaseDao<AffirmationFolderEntity> {
    @Query("SELECT * FROM affirmation_folders ORDER BY sortOrder, name") fun observeAll(): Flow<List<AffirmationFolderEntity>>
    @Query("SELECT * FROM affirmation_folders ORDER BY sortOrder, name") suspend fun getAll(): List<AffirmationFolderEntity>
    @Query("SELECT * FROM affirmation_folders WHERE id = :id LIMIT 1") suspend fun getById(id: String): AffirmationFolderEntity?
    @Query("SELECT * FROM affirmation_folders WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<AffirmationFolderEntity?>
    @Query("SELECT COUNT(*) FROM affirmation_folders") suspend fun count(): Int
    @Query("DELETE FROM affirmation_folders") suspend fun clear()
}

@Dao
interface AffirmationDao : BaseDao<AffirmationEntity> {
    @Query("SELECT * FROM affirmations ORDER BY folderId, text") fun observeAll(): Flow<List<AffirmationEntity>>
    @Query("SELECT * FROM affirmations ORDER BY folderId, text") suspend fun getAll(): List<AffirmationEntity>
    @Query("SELECT * FROM affirmations WHERE id = :id LIMIT 1") suspend fun getById(id: String): AffirmationEntity?
    @Query("SELECT * FROM affirmations WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<AffirmationEntity?>
    @Query("SELECT COUNT(*) FROM affirmations") suspend fun count(): Int
    @Query("DELETE FROM affirmations") suspend fun clear()
    @Query("SELECT a.* FROM affirmations a INNER JOIN affirmation_folders f ON a.folderId = f.id WHERE f.pushEnabled = 1") suspend fun getPushable(): List<AffirmationEntity>
}
