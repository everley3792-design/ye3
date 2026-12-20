// File: app/src/main/java/app/everley/lifaos/data/local/dao/WorldDaos.kt
package app.everley.lifaos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import app.everley.lifaos.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SpeciesDao : BaseDao<SpeciesEntity> {
    @Query("SELECT * FROM species ORDER BY kind, name") fun observeAll(): Flow<List<SpeciesEntity>>
    @Query("SELECT * FROM species ORDER BY kind, name") suspend fun getAll(): List<SpeciesEntity>
    @Query("SELECT * FROM species WHERE id = :id LIMIT 1") suspend fun getById(id: String): SpeciesEntity?
    @Query("SELECT * FROM species WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<SpeciesEntity?>
    @Query("SELECT COUNT(*) FROM species") suspend fun count(): Int
    @Query("DELETE FROM species") suspend fun clear()
}

@Dao
interface OcDao : BaseDao<OcEntity> {
    @Query("SELECT * FROM ocs ORDER BY fav DESC, name") fun observeAll(): Flow<List<OcEntity>>
    @Query("SELECT * FROM ocs ORDER BY fav DESC, name") suspend fun getAll(): List<OcEntity>
    @Query("SELECT * FROM ocs WHERE id = :id LIMIT 1") suspend fun getById(id: String): OcEntity?
    @Query("SELECT * FROM ocs WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<OcEntity?>
    @Query("SELECT COUNT(*) FROM ocs") suspend fun count(): Int
    @Query("DELETE FROM ocs") suspend fun clear()
}

@Dao
interface OcIdeaDao : BaseDao<OcIdeaEntity> {
    @Query("SELECT * FROM oc_ideas ORDER BY at DESC") fun observeAll(): Flow<List<OcIdeaEntity>>
    @Query("SELECT * FROM oc_ideas ORDER BY at DESC") suspend fun getAll(): List<OcIdeaEntity>
    @Query("SELECT * FROM oc_ideas WHERE id = :id LIMIT 1") suspend fun getById(id: String): OcIdeaEntity?
    @Query("SELECT * FROM oc_ideas WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<OcIdeaEntity?>
    @Query("SELECT COUNT(*) FROM oc_ideas") suspend fun count(): Int
    @Query("DELETE FROM oc_ideas") suspend fun clear()
}

@Dao
interface ExpeditionLocationDao : BaseDao<ExpeditionLocationEntity> {
    @Query("SELECT * FROM expedition_locations ORDER BY minutes, name") fun observeAll(): Flow<List<ExpeditionLocationEntity>>
    @Query("SELECT * FROM expedition_locations ORDER BY minutes, name") suspend fun getAll(): List<ExpeditionLocationEntity>
    @Query("SELECT * FROM expedition_locations WHERE id = :id LIMIT 1") suspend fun getById(id: String): ExpeditionLocationEntity?
    @Query("SELECT * FROM expedition_locations WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<ExpeditionLocationEntity?>
    @Query("SELECT COUNT(*) FROM expedition_locations") suspend fun count(): Int
    @Query("DELETE FROM expedition_locations") suspend fun clear()
}

@Dao
interface ExpeditionRunDao : BaseDao<ExpeditionRunEntity> {
    @Query("SELECT * FROM expedition_runs ORDER BY startAt DESC") fun observeAll(): Flow<List<ExpeditionRunEntity>>
    @Query("SELECT * FROM expedition_runs ORDER BY startAt DESC") suspend fun getAll(): List<ExpeditionRunEntity>
    @Query("SELECT * FROM expedition_runs WHERE id = :id LIMIT 1") suspend fun getById(id: String): ExpeditionRunEntity?
    @Query("SELECT * FROM expedition_runs WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<ExpeditionRunEntity?>
    @Query("SELECT COUNT(*) FROM expedition_runs") suspend fun count(): Int
    @Query("DELETE FROM expedition_runs") suspend fun clear()
    @Query("SELECT * FROM expedition_runs WHERE state IN ('away', 'ready') ORDER BY endAt") fun observeActive(): Flow<List<ExpeditionRunEntity>>
    @Query("SELECT * FROM expedition_runs WHERE state IN ('away', 'ready') ORDER BY endAt") suspend fun getActive(): List<ExpeditionRunEntity>
}

@Dao
interface MailNpcDao : BaseDao<MailNpcEntity> {
    @Query("SELECT * FROM mail_npcs ORDER BY name") fun observeAll(): Flow<List<MailNpcEntity>>
    @Query("SELECT * FROM mail_npcs ORDER BY name") suspend fun getAll(): List<MailNpcEntity>
    @Query("SELECT * FROM mail_npcs WHERE id = :id LIMIT 1") suspend fun getById(id: String): MailNpcEntity?
    @Query("SELECT * FROM mail_npcs WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<MailNpcEntity?>
    @Query("SELECT COUNT(*) FROM mail_npcs") suspend fun count(): Int
    @Query("DELETE FROM mail_npcs") suspend fun clear()
}

@Dao
interface TheaterLineDao : BaseDao<TheaterLineEntity> {
    @Query("SELECT * FROM theater_lines ORDER BY npcId, need") fun observeAll(): Flow<List<TheaterLineEntity>>
    @Query("SELECT * FROM theater_lines ORDER BY npcId, need") suspend fun getAll(): List<TheaterLineEntity>
    @Query("SELECT * FROM theater_lines WHERE id = :id LIMIT 1") suspend fun getById(id: String): TheaterLineEntity?
    @Query("SELECT * FROM theater_lines WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<TheaterLineEntity?>
    @Query("SELECT COUNT(*) FROM theater_lines") suspend fun count(): Int
    @Query("DELETE FROM theater_lines") suspend fun clear()
    @Query("SELECT * FROM theater_lines WHERE npcId = :npcId ORDER BY need") suspend fun getForNpc(npcId: String): List<TheaterLineEntity>
}

@Dao
interface MailLetterDao : BaseDao<MailLetterEntity> {
    @Query("SELECT * FROM mail_letters ORDER BY at DESC") fun observeAll(): Flow<List<MailLetterEntity>>
    @Query("SELECT * FROM mail_letters ORDER BY at DESC") suspend fun getAll(): List<MailLetterEntity>
    @Query("SELECT * FROM mail_letters WHERE id = :id LIMIT 1") suspend fun getById(id: String): MailLetterEntity?
    @Query("SELECT * FROM mail_letters WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<MailLetterEntity?>
    @Query("SELECT COUNT(*) FROM mail_letters") suspend fun count(): Int
    @Query("DELETE FROM mail_letters") suspend fun clear()
    @Query("SELECT COUNT(*) FROM mail_letters WHERE `read` = 0") fun observeUnread(): Flow<Int>
}
