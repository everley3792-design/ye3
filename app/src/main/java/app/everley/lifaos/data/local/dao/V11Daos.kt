// File: app/src/main/java/app/everley/lifaos/data/local/dao/V11Daos.kt
package app.everley.lifaos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.SocialCommentEntity
import app.everley.lifaos.data.local.entity.SocialMessageEntity
import app.everley.lifaos.data.local.entity.SocialPostEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordDao : BaseDao<RecordEntity> {
    /** 筆跡很大、擲骰和複習紀錄很多，列全部的時候不帶它們 */
    @Query("SELECT * FROM records WHERE kind NOT IN ('nb_ink', 'dice_roll', 'fsrs') ORDER BY sortOrder, at DESC") fun observeAll(): Flow<List<RecordEntity>>
    @Query("SELECT * FROM records ORDER BY sortOrder, at DESC") suspend fun getAll(): List<RecordEntity>
    @Query("SELECT * FROM records WHERE kind NOT IN ('nb_ink', 'dice_roll', 'fsrs') ORDER BY sortOrder, at DESC") suspend fun getLight(): List<RecordEntity>
    @Query("SELECT * FROM records WHERE kind = :kind ORDER BY sortOrder, at DESC") fun observeKind(kind: String): Flow<List<RecordEntity>>
    @Query("SELECT * FROM records WHERE kind = :kind ORDER BY sortOrder, at DESC") suspend fun getKind(kind: String): List<RecordEntity>
    @Query("SELECT * FROM records WHERE id = :id LIMIT 1") suspend fun getById(id: String): RecordEntity?
    @Query("SELECT COUNT(*) FROM records WHERE kind = :kind") suspend fun countKind(kind: String): Int
    @Query("DELETE FROM records WHERE id = :id") suspend fun deleteById(id: String)
    /** 「今天做過了」的記號只用來擋同一天重複領獎，放久了沒有用 */
    @Query("DELETE FROM records WHERE kind = 'kitday' AND at < :before") suspend fun pruneKit(before: String)
    @Query("DELETE FROM records") suspend fun clear()
}

@Dao
interface SocialPostDao : BaseDao<SocialPostEntity> {
    @Query("SELECT * FROM social_posts ORDER BY at DESC") fun observeAll(): Flow<List<SocialPostEntity>>
    @Query("SELECT * FROM social_posts ORDER BY at DESC") suspend fun getAll(): List<SocialPostEntity>
    @Query("SELECT * FROM social_posts WHERE id = :id LIMIT 1") suspend fun getById(id: String): SocialPostEntity?
    @Query("SELECT COUNT(*) FROM social_posts WHERE state = 'draft'") fun observeDrafts(): Flow<Int>
    @Query("DELETE FROM social_posts") suspend fun clear()
}

@Dao
interface SocialCommentDao : BaseDao<SocialCommentEntity> {
    @Query("SELECT * FROM social_comments ORDER BY at") fun observeAll(): Flow<List<SocialCommentEntity>>
    @Query("SELECT * FROM social_comments ORDER BY at") suspend fun getAll(): List<SocialCommentEntity>
    @Query("SELECT * FROM social_comments WHERE id = :id LIMIT 1") suspend fun getById(id: String): SocialCommentEntity?
    @Query("SELECT COUNT(*) FROM social_comments WHERE state = 'draft'") fun observeDrafts(): Flow<Int>
    @Query("DELETE FROM social_comments WHERE postId = :postId") suspend fun deleteForPost(postId: String)
    @Query("DELETE FROM social_comments") suspend fun clear()
}

@Dao
interface SocialMessageDao : BaseDao<SocialMessageEntity> {
    @Query("SELECT * FROM social_messages ORDER BY at") fun observeAll(): Flow<List<SocialMessageEntity>>
    @Query("SELECT * FROM social_messages ORDER BY at") suspend fun getAll(): List<SocialMessageEntity>
    @Query("SELECT * FROM social_messages WHERE id = :id LIMIT 1") suspend fun getById(id: String): SocialMessageEntity?
    @Query("DELETE FROM social_messages") suspend fun clear()
}
