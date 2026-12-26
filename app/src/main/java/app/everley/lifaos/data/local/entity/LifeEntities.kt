// File: app/src/main/java/app/everley/lifaos/data/local/entity/LifeEntities.kt
package app.everley.lifaos.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/** 三帳戶隔離牆。ratio 是收入自動分配比例（%）。 */
@Serializable
@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    /** survival｜hotel｜fun｜custom */
    val kind: String = "custom",
    val ratio: Int = 0,
    val colorHex: String = "#56BA5A",
    val openingBalance: Long = 0,
    val goalTwd: Long = 0,
    /** 生存底線帳戶：不計入「可用來兌換獎勵」的餘額 */
    val protectedFloor: Boolean = false,
    val sortOrder: Int = 0,
    val updatedAt: String = "",
)

object TxType {
    const val INCOME = "income"
    const val EXPENSE = "expense"
    const val TRANSFER = "transfer"
}

/** 收支紀錄。mood：平穩｜鬱期買快樂｜躁期衝動；platform：賣貨便｜duidui｜其他 */
@Serializable
@Entity(tableName = "transactions", indices = [Index("accountId"), Index("at")])
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: String = TxType.EXPENSE,
    val amount: Long,
    val category: String = "",
    val accountId: String = "",
    val toAccountId: String = "",
    val mood: String = "平穩",
    val platform: String = "",
    val note: String = "",
    val tags: List<String> = emptyList(),
    val at: String = "",
    val updatedAt: String = "",
    /** me：我的錢；home：家裡的錢（不算進「這週還能花」） */
    val scope: String = "me",
)

object BountyStage {
    const val POSTED = "posted"
    const val ACCEPTED = "accepted"
    const val DEPOSIT = "deposit"
    const val DRAWING = "drawing"
    const val CONFIRM = "confirm"
    const val FINAL = "final"
    const val PAID = "paid"
    const val DELIVERED = "delivered"
    /** 詢問 → 報價 → 訂金 → 草稿 → 確認 → 完稿 → 收款 → 結案 */
    val flow = listOf(POSTED, ACCEPTED, DEPOSIT, DRAWING, CONFIRM, FINAL, PAID, DELIVERED)
    fun label(s: String) = when (s) {
        POSTED -> "詢問"; ACCEPTED -> "報價"; DEPOSIT -> "訂金"; DRAWING -> "草稿"; CONFIRM -> "確認"; FINAL -> "完稿"; PAID -> "收款"; DELIVERED -> "結案"; else -> s
    }
}

/** 公會木板委託單（OC／設計接案或自發創作）。 */
@Serializable
@Entity(tableName = "bounties")
data class BountyEntity(
    @PrimaryKey val id: String,
    val title: String,
    val client: String = "",
    /** commission｜creative */
    val kind: String = "commission",
    val platform: String = "",
    val priceTwd: Long = 0,
    val depositTwd: Long = 0,
    val depositPaid: Boolean = false,
    val finalPaid: Boolean = false,
    val stage: String = BountyStage.POSTED,
    val due: String = "",
    val accountId: String = "acc_hotel",
    val rewardBells: Int = 200,
    val rewardTickets: Int = 0,
    val rewardSeals: Int = 1,
    val acceptedAt: String = "",
    val sealedAt: String = "",
    val note: String = "",
    val updatedAt: String = "",
)

/** 日曆事件。kind：pet｜commission｜social｜moon｜care｜custom；repeatDays = 0 代表不重複 */
@Serializable
@Entity(tableName = "calendar_events", indices = [Index("date")])
data class CalendarEventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val kind: String = "custom",
    val date: String,
    val time: String = "",
    val repeatDays: Int = 0,
    val petId: String = "",
    val remind: Boolean = true,
    val lastDoneDate: String = "",
    val note: String = "",
    val colorHex: String = "#0CC6B8",
    val updatedAt: String = "",
    /** v7：分類、結束時間、全天 */
    val categoryId: String = "",
    val endTime: String = "",
    val allDay: Boolean = false,
    /** v9：重複到哪一天（空白＝一直重複）。repeatDays = -1 代表每月同一天。 */
    val repeatUntil: String = "",
    /** v15：跨好幾天的事，最後一天（空白＝只有一天） */
    val endDate: String = "",
)

/** 每日心情天氣貼紙。id = yyyy-MM-dd */
@Serializable
@Entity(tableName = "mood_stickers")
data class MoodStickerEntity(
    @PrimaryKey val id: String,
    /** sunny｜cloudy｜rain｜storm｜rainbow｜moon */
    val sticker: String = "sunny",
    val note: String = "",
    val updatedAt: String = "",
)

/** 毛孩。isGroup = true 代表一整群（例如「貓咪們 ×9」）。 */
@Serializable
@Entity(tableName = "pets")
data class PetEntity(
    @PrimaryKey val id: String,
    val name: String,
    /** cat｜dog｜rabbit｜other */
    val species: String = "cat",
    val sex: String = "",
    val isGroup: Boolean = false,
    val count: Int = 1,
    val note: String = "",
    val colorHex: String = "#C48D3F",
    val updatedAt: String = "",
    // ── v6 毛孩照護打卡 ──,
    val careActs: List<String> = listOf("feed", "water", "clean", "play"),
    val icon: String = "paw",
    val photo: String = "",
)

/** 劍橋式單字查核記憶卡（Leitner 盒子 1–5）。 */
@Serializable
@Entity(tableName = "vocab_cards")
data class VocabCardEntity(
    @PrimaryKey val id: String,
    val word: String,
    val partOfSpeech: String = "",
    val zh: String = "",
    val enDef: String = "",
    val synonyms: List<String> = emptyList(),
    val antonyms: List<String> = emptyList(),
    val examples: List<String> = emptyList(),
    val imagery: String = "",
    val box: Int = 1,
    val nextReview: String = "",
    val source: String = "manual",
    val createdAt: String = "",
    val updatedAt: String = "",
)

/** 書單。status：want｜reading｜done */
@Serializable
@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String = "",
    val status: String = "want",
    val progress: Int = 0,
    val note: String = "",
    val updatedAt: String = "",
)
