// File: app/src/main/java/app/everley/lifaos/data/local/dao/SpiritDaos.kt
package app.everley.lifaos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import app.everley.lifaos.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TulpaDao : BaseDao<TulpaEntity> {
    @Query("SELECT * FROM tulpas ORDER BY name") fun observeAll(): Flow<List<TulpaEntity>>
    @Query("SELECT * FROM tulpas ORDER BY name") suspend fun getAll(): List<TulpaEntity>
    @Query("SELECT * FROM tulpas WHERE id = :id LIMIT 1") suspend fun getById(id: String): TulpaEntity?
    @Query("SELECT * FROM tulpas WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<TulpaEntity?>
    @Query("SELECT COUNT(*) FROM tulpas") suspend fun count(): Int
    @Query("DELETE FROM tulpas") suspend fun clear()
}

@Dao
interface ForcingSessionDao : BaseDao<ForcingSessionEntity> {
    @Query("SELECT * FROM forcing_sessions ORDER BY at DESC") fun observeAll(): Flow<List<ForcingSessionEntity>>
    @Query("SELECT * FROM forcing_sessions ORDER BY at DESC") suspend fun getAll(): List<ForcingSessionEntity>
    @Query("SELECT * FROM forcing_sessions WHERE id = :id LIMIT 1") suspend fun getById(id: String): ForcingSessionEntity?
    @Query("SELECT * FROM forcing_sessions WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<ForcingSessionEntity?>
    @Query("SELECT COUNT(*) FROM forcing_sessions") suspend fun count(): Int
    @Query("DELETE FROM forcing_sessions") suspend fun clear()
}

@Dao
interface WonderlandCardDao : BaseDao<WonderlandCardEntity> {
    @Query("SELECT * FROM wonderland_cards ORDER BY title") fun observeAll(): Flow<List<WonderlandCardEntity>>
    @Query("SELECT * FROM wonderland_cards ORDER BY title") suspend fun getAll(): List<WonderlandCardEntity>
    @Query("SELECT * FROM wonderland_cards WHERE id = :id LIMIT 1") suspend fun getById(id: String): WonderlandCardEntity?
    @Query("SELECT * FROM wonderland_cards WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<WonderlandCardEntity?>
    @Query("SELECT COUNT(*) FROM wonderland_cards") suspend fun count(): Int
    @Query("DELETE FROM wonderland_cards") suspend fun clear()
}

@Dao
interface DuoJournalDao : BaseDao<DuoJournalEntity> {
    @Query("SELECT * FROM duo_journal ORDER BY at DESC") fun observeAll(): Flow<List<DuoJournalEntity>>
    @Query("SELECT * FROM duo_journal ORDER BY at DESC") suspend fun getAll(): List<DuoJournalEntity>
    @Query("SELECT * FROM duo_journal WHERE id = :id LIMIT 1") suspend fun getById(id: String): DuoJournalEntity?
    @Query("SELECT * FROM duo_journal WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<DuoJournalEntity?>
    @Query("SELECT COUNT(*) FROM duo_journal") suspend fun count(): Int
    @Query("DELETE FROM duo_journal") suspend fun clear()
}

@Dao
interface ShiftScriptDao : BaseDao<ShiftScriptEntity> {
    @Query("SELECT * FROM shift_scripts ORDER BY favorite DESC, title") fun observeAll(): Flow<List<ShiftScriptEntity>>
    @Query("SELECT * FROM shift_scripts ORDER BY favorite DESC, title") suspend fun getAll(): List<ShiftScriptEntity>
    @Query("SELECT * FROM shift_scripts WHERE id = :id LIMIT 1") suspend fun getById(id: String): ShiftScriptEntity?
    @Query("SELECT * FROM shift_scripts WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<ShiftScriptEntity?>
    @Query("SELECT COUNT(*) FROM shift_scripts") suspend fun count(): Int
    @Query("DELETE FROM shift_scripts") suspend fun clear()
}

@Dao
interface ShiftMethodDao : BaseDao<ShiftMethodEntity> {
    @Query("SELECT * FROM shift_methods ORDER BY name") fun observeAll(): Flow<List<ShiftMethodEntity>>
    @Query("SELECT * FROM shift_methods ORDER BY name") suspend fun getAll(): List<ShiftMethodEntity>
    @Query("SELECT * FROM shift_methods WHERE id = :id LIMIT 1") suspend fun getById(id: String): ShiftMethodEntity?
    @Query("SELECT * FROM shift_methods WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<ShiftMethodEntity?>
    @Query("SELECT COUNT(*) FROM shift_methods") suspend fun count(): Int
    @Query("DELETE FROM shift_methods") suspend fun clear()
}

@Dao
interface ShiftLogDao : BaseDao<ShiftLogEntity> {
    @Query("SELECT * FROM shift_logs ORDER BY at DESC") fun observeAll(): Flow<List<ShiftLogEntity>>
    @Query("SELECT * FROM shift_logs ORDER BY at DESC") suspend fun getAll(): List<ShiftLogEntity>
    @Query("SELECT * FROM shift_logs WHERE id = :id LIMIT 1") suspend fun getById(id: String): ShiftLogEntity?
    @Query("SELECT * FROM shift_logs WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<ShiftLogEntity?>
    @Query("SELECT COUNT(*) FROM shift_logs") suspend fun count(): Int
    @Query("DELETE FROM shift_logs") suspend fun clear()
}

@Dao
interface TkLogDao : BaseDao<TkLogEntity> {
    @Query("SELECT * FROM tk_logs ORDER BY at DESC") fun observeAll(): Flow<List<TkLogEntity>>
    @Query("SELECT * FROM tk_logs ORDER BY at DESC") suspend fun getAll(): List<TkLogEntity>
    @Query("SELECT * FROM tk_logs WHERE id = :id LIMIT 1") suspend fun getById(id: String): TkLogEntity?
    @Query("SELECT * FROM tk_logs WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<TkLogEntity?>
    @Query("SELECT COUNT(*) FROM tk_logs") suspend fun count(): Int
    @Query("DELETE FROM tk_logs") suspend fun clear()
}

@Dao
interface TarotDeckDao : BaseDao<TarotDeckEntity> {
    @Query("SELECT * FROM tarot_decks ORDER BY name") fun observeAll(): Flow<List<TarotDeckEntity>>
    @Query("SELECT * FROM tarot_decks ORDER BY name") suspend fun getAll(): List<TarotDeckEntity>
    @Query("SELECT * FROM tarot_decks WHERE id = :id LIMIT 1") suspend fun getById(id: String): TarotDeckEntity?
    @Query("SELECT * FROM tarot_decks WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<TarotDeckEntity?>
    @Query("SELECT COUNT(*) FROM tarot_decks") suspend fun count(): Int
    @Query("DELETE FROM tarot_decks") suspend fun clear()
}

@Dao
interface TarotCardDao : BaseDao<TarotCardEntity> {
    @Query("SELECT * FROM tarot_cards ORDER BY number") fun observeAll(): Flow<List<TarotCardEntity>>
    @Query("SELECT * FROM tarot_cards ORDER BY number") suspend fun getAll(): List<TarotCardEntity>
    @Query("SELECT * FROM tarot_cards WHERE id = :id LIMIT 1") suspend fun getById(id: String): TarotCardEntity?
    @Query("SELECT * FROM tarot_cards WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<TarotCardEntity?>
    @Query("SELECT COUNT(*) FROM tarot_cards") suspend fun count(): Int
    @Query("DELETE FROM tarot_cards") suspend fun clear()
}

@Dao
interface TarotReadingDao : BaseDao<TarotReadingEntity> {
    @Query("SELECT * FROM tarot_readings ORDER BY at DESC") fun observeAll(): Flow<List<TarotReadingEntity>>
    @Query("SELECT * FROM tarot_readings ORDER BY at DESC") suspend fun getAll(): List<TarotReadingEntity>
    @Query("SELECT * FROM tarot_readings WHERE id = :id LIMIT 1") suspend fun getById(id: String): TarotReadingEntity?
    @Query("SELECT * FROM tarot_readings WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<TarotReadingEntity?>
    @Query("SELECT COUNT(*) FROM tarot_readings") suspend fun count(): Int
    @Query("DELETE FROM tarot_readings") suspend fun clear()
}

@Dao
interface CrystalDao : BaseDao<CrystalEntity> {
    @Query("SELECT * FROM crystals ORDER BY name") fun observeAll(): Flow<List<CrystalEntity>>
    @Query("SELECT * FROM crystals ORDER BY name") suspend fun getAll(): List<CrystalEntity>
    @Query("SELECT * FROM crystals WHERE id = :id LIMIT 1") suspend fun getById(id: String): CrystalEntity?
    @Query("SELECT * FROM crystals WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<CrystalEntity?>
    @Query("SELECT COUNT(*) FROM crystals") suspend fun count(): Int
    @Query("DELETE FROM crystals") suspend fun clear()
}

@Dao
interface MoonRitualDao : BaseDao<MoonRitualEntity> {
    @Query("SELECT * FROM moon_rituals ORDER BY date DESC") fun observeAll(): Flow<List<MoonRitualEntity>>
    @Query("SELECT * FROM moon_rituals ORDER BY date DESC") suspend fun getAll(): List<MoonRitualEntity>
    @Query("SELECT * FROM moon_rituals WHERE id = :id LIMIT 1") suspend fun getById(id: String): MoonRitualEntity?
    @Query("SELECT * FROM moon_rituals WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<MoonRitualEntity?>
    @Query("SELECT COUNT(*) FROM moon_rituals") suspend fun count(): Int
    @Query("DELETE FROM moon_rituals") suspend fun clear()
}
