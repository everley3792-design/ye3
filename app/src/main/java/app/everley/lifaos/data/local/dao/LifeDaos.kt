// File: app/src/main/java/app/everley/lifaos/data/local/dao/LifeDaos.kt
package app.everley.lifaos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import app.everley.lifaos.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao : BaseDao<AccountEntity> {
    @Query("SELECT * FROM accounts ORDER BY sortOrder, name") fun observeAll(): Flow<List<AccountEntity>>
    @Query("SELECT * FROM accounts ORDER BY sortOrder, name") suspend fun getAll(): List<AccountEntity>
    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1") suspend fun getById(id: String): AccountEntity?
    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<AccountEntity?>
    @Query("SELECT COUNT(*) FROM accounts") suspend fun count(): Int
    @Query("DELETE FROM accounts") suspend fun clear()
}

@Dao
interface TransactionDao : BaseDao<TransactionEntity> {
    @Query("SELECT * FROM transactions ORDER BY at DESC") fun observeAll(): Flow<List<TransactionEntity>>
    @Query("SELECT * FROM transactions ORDER BY at DESC") suspend fun getAll(): List<TransactionEntity>
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1") suspend fun getById(id: String): TransactionEntity?
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<TransactionEntity?>
    @Query("SELECT COUNT(*) FROM transactions") suspend fun count(): Int
    @Query("DELETE FROM transactions") suspend fun clear()
    @Query("SELECT * FROM transactions WHERE at >= :fromIso ORDER BY at DESC") suspend fun getSince(fromIso: String): List<TransactionEntity>
}

@Dao
interface BountyDao : BaseDao<BountyEntity> {
    @Query("SELECT * FROM bounties ORDER BY due, title") fun observeAll(): Flow<List<BountyEntity>>
    @Query("SELECT * FROM bounties ORDER BY due, title") suspend fun getAll(): List<BountyEntity>
    @Query("SELECT * FROM bounties WHERE id = :id LIMIT 1") suspend fun getById(id: String): BountyEntity?
    @Query("SELECT * FROM bounties WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<BountyEntity?>
    @Query("SELECT COUNT(*) FROM bounties") suspend fun count(): Int
    @Query("DELETE FROM bounties") suspend fun clear()
}

@Dao
interface CalendarEventDao : BaseDao<CalendarEventEntity> {
    @Query("SELECT * FROM calendar_events ORDER BY date, time") fun observeAll(): Flow<List<CalendarEventEntity>>
    @Query("SELECT * FROM calendar_events ORDER BY date, time") suspend fun getAll(): List<CalendarEventEntity>
    @Query("SELECT * FROM calendar_events WHERE id = :id LIMIT 1") suspend fun getById(id: String): CalendarEventEntity?
    @Query("SELECT * FROM calendar_events WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<CalendarEventEntity?>
    @Query("SELECT COUNT(*) FROM calendar_events") suspend fun count(): Int
    @Query("DELETE FROM calendar_events") suspend fun clear()
}

@Dao
interface MoodStickerDao : BaseDao<MoodStickerEntity> {
    @Query("SELECT * FROM mood_stickers ORDER BY id DESC") fun observeAll(): Flow<List<MoodStickerEntity>>
    @Query("SELECT * FROM mood_stickers ORDER BY id DESC") suspend fun getAll(): List<MoodStickerEntity>
    @Query("SELECT * FROM mood_stickers WHERE id = :id LIMIT 1") suspend fun getById(id: String): MoodStickerEntity?
    @Query("SELECT * FROM mood_stickers WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<MoodStickerEntity?>
    @Query("SELECT COUNT(*) FROM mood_stickers") suspend fun count(): Int
    @Query("DELETE FROM mood_stickers") suspend fun clear()
}

@Dao
interface PetDao : BaseDao<PetEntity> {
    @Query("SELECT * FROM pets ORDER BY isGroup DESC, name") fun observeAll(): Flow<List<PetEntity>>
    @Query("SELECT * FROM pets ORDER BY isGroup DESC, name") suspend fun getAll(): List<PetEntity>
    @Query("SELECT * FROM pets WHERE id = :id LIMIT 1") suspend fun getById(id: String): PetEntity?
    @Query("SELECT * FROM pets WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<PetEntity?>
    @Query("SELECT COUNT(*) FROM pets") suspend fun count(): Int
    @Query("DELETE FROM pets") suspend fun clear()
}

@Dao
interface VocabCardDao : BaseDao<VocabCardEntity> {
    @Query("SELECT * FROM vocab_cards ORDER BY box, nextReview, word") fun observeAll(): Flow<List<VocabCardEntity>>
    @Query("SELECT * FROM vocab_cards ORDER BY box, nextReview, word") suspend fun getAll(): List<VocabCardEntity>
    @Query("SELECT * FROM vocab_cards WHERE id = :id LIMIT 1") suspend fun getById(id: String): VocabCardEntity?
    @Query("SELECT * FROM vocab_cards WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<VocabCardEntity?>
    @Query("SELECT COUNT(*) FROM vocab_cards") suspend fun count(): Int
    @Query("DELETE FROM vocab_cards") suspend fun clear()
    @Query("SELECT * FROM vocab_cards WHERE nextReview <= :today ORDER BY box, word") fun observeDue(today: String): Flow<List<VocabCardEntity>>
}

@Dao
interface BookDao : BaseDao<BookEntity> {
    @Query("SELECT * FROM books ORDER BY status, title") fun observeAll(): Flow<List<BookEntity>>
    @Query("SELECT * FROM books ORDER BY status, title") suspend fun getAll(): List<BookEntity>
    @Query("SELECT * FROM books WHERE id = :id LIMIT 1") suspend fun getById(id: String): BookEntity?
    @Query("SELECT * FROM books WHERE id = :id LIMIT 1") fun observeById(id: String): Flow<BookEntity?>
    @Query("SELECT COUNT(*) FROM books") suspend fun count(): Int
    @Query("DELETE FROM books") suspend fun clear()
}
