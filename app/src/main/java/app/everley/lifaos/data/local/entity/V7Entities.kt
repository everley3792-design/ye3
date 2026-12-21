// File: app/src/main/java/app/everley/lifaos/data/local/entity/V7Entities.kt
package app.everley.lifaos.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * 護照印章（成就）：某個統計值達到門檻就自動蓋章，附一點鈴錢。
 * stat 用網頁版同一套名稱（questsDone、petCares、tarotDexAll……），由 StatReader 換算。
 */
@Serializable
@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val desc: String = "",
    val icon: String = "stamp",
    val colorHex: String = "#C98F4E",
    val stat: String = "",
    val gte: Int = 1,
    val unlockedAt: String = "",
    val seen: Boolean = false,
    val sortOrder: Int = 0,
    val updatedAt: String = "",
)

/** 自動來信：統計值到了，某位居民就寄一封信來（每條只寄一次）。 */
@Serializable
@Entity(tableName = "mail_rules")
data class MailRuleEntity(
    @PrimaryKey val id: String,
    val npcId: String,
    val stat: String,
    val gte: Int = 1,
    val subject: String,
    val body: String = "",
    val kind: String = "letter",
    val sentAt: String = "",
    val updatedAt: String = "",
)

/** 日曆分類（毛孩照護、接案、社交……），事件用 categoryId 對應。 */
@Serializable
@Entity(tableName = "cal_categories")
data class CalCategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: String = "#0CC6B8",
    val sortOrder: Int = 0,
    val updatedAt: String = "",
)

/** 日曆快速範本：一鍵新增常用行程。 */
@Serializable
@Entity(tableName = "cal_templates")
data class CalTemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String = "calendar",
    val title: String = "",
    val categoryId: String = "",
    val allDay: Boolean = false,
    val startTime: String = "",
    val endTime: String = "",
    val repeatDays: Int = 0,
    val sortOrder: Int = 0,
    val updatedAt: String = "",
)

/** OC 隨機特徵池（髮型、物種、反差、配件、配色、場景）。 */
@Serializable
@Entity(tableName = "oc_trait_pools")
data class OcTraitPoolEntity(
    @PrimaryKey val id: String,
    val name: String,
    val items: List<String> = emptyList(),
    val sortOrder: Int = 0,
    val updatedAt: String = "",
)

/** 心理性別形象（安全屋的「今天的我」）。 */
@Serializable
@Entity(tableName = "gender_images")
data class GenderImageEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: String = "#FDC0C7",
    val sortOrder: Int = 0,
    val updatedAt: String = "",
)

/** 穿梭的現實錨點（回到 CR 的提醒物）。 */
@Serializable
@Entity(tableName = "shift_anchors")
data class ShiftAnchorEntity(
    @PrimaryKey val id: String,
    val title: String,
    val detail: String = "",
    val updatedAt: String = "",
)

/** 月相儀式範本（新月寫 10 條、滿月感恩……）。 */
@Serializable
@Entity(tableName = "ritual_templates")
data class RitualTemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val moon: String = "任何月相",
    val updatedAt: String = "",
)

/** 記帳分類（支出／收入），可自由增刪。 */
@Serializable
@Entity(tableName = "ledger_categories")
data class LedgerCategoryEntity(
    @PrimaryKey val id: String,
    val kind: String = "expense",
    val name: String,
    val sortOrder: Int = 0,
    val updatedAt: String = "",
)
