// File: app/src/main/java/app/everley/lifaos/data/local/entity/SafeEntities.kt
package app.everley.lifaos.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/** 分級自我照顧清單：level 1 極簡救急、level 2 完整洗護。兩級做完都給滿分。 */
@Serializable
@Entity(tableName = "self_care_items")
data class SelfCareItemEntity(
    @PrimaryKey val id: String,
    val level: Int = 1,
    val text: String,
    val sortOrder: Int = 0,
    val updatedAt: String = "",
)

@Serializable
@Entity(tableName = "self_care_logs")
data class SelfCareLogEntity(
    @PrimaryKey val id: String,
    val date: String,
    val level: Int = 1,
    val itemIds: List<String> = emptyList(),
    val at: String = "",
    val updatedAt: String = "",
)

/** 私密日記：情緒、心理性別流動、身體和解。 */
@Serializable
@Entity(tableName = "journal")
data class JournalEntity(
    @PrimaryKey val id: String,
    val at: String,
    /** 平穩｜低落｜焦慮｜高能｜混合 */
    val mood: String = "平穩",
    val moodLevel: Int = 3,
    /** boyish｜neutral｜soft */
    val genderFlow: String = "neutral",
    val text: String = "",
    val bodyKindness: String = "",
    val updatedAt: String = "",
)

/** 永久累計登入集章（id = yyyy-MM-dd，絕不刪除、絕不重置）。 */
@Serializable
@Entity(tableName = "login_stamps")
data class LoginStampEntity(
    @PrimaryKey val id: String,
    val updatedAt: String = "",
)

@Serializable
@Entity(tableName = "stamp_milestones")
data class StampMilestoneEntity(
    @PrimaryKey val id: String,
    val atDays: Int,
    val rewardType: String = RewardType.BELLS,
    val amount: Int = 0,
    val text: String = "",
    val claimed: Boolean = false,
    val updatedAt: String = "",
) {
    fun toSpec() = RewardSpec(rewardType, amount, "", text, "")
}

/** 稱號拼貼機的詞彙。kind：prefix｜suffix｜subjob */
@Serializable
@Entity(tableName = "title_parts")
data class TitlePartEntity(
    @PrimaryKey val id: String,
    val kind: String = "prefix",
    val text: String,
    val icon: String = "star",
    val locked: Boolean = false,
    val hint: String = "",
    val updatedAt: String = "",
)

/** 吟遊詩人冒險紀（只記錄高光）。kind：week｜month｜year */
@Serializable
@Entity(tableName = "chronicles")
data class ChronicleEntity(
    @PrimaryKey val id: String,
    val kind: String = "week",
    val periodKey: String = "",
    val title: String = "",
    val best: String = "",
    val highlights: List<String> = emptyList(),
    val poem: String = "",
    val at: String = "",
    val updatedAt: String = "",
)
