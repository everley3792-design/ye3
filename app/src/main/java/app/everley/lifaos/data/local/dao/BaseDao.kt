// File: app/src/main/java/app/everley/lifaos/data/local/dao/BaseDao.kt
package app.everley.lifaos.data.local.dao

import androidx.room.Delete
import androidx.room.Upsert

/** 所有 DAO 共用的 Universal CRUD 寫入操作。讀取查詢寫在各自的 DAO。 */
interface BaseDao<T> {
    @Upsert suspend fun upsert(item: T)
    @Upsert suspend fun upsertAll(items: List<T>)
    @Delete suspend fun delete(item: T)
}
