// File: app/src/main/java/app/everley/lifaos/data/local/entity/ManifestEntities.kt
package app.everley.lifaos.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/** 現實覆寫面板的分類（外貌重塑、財富與接案…，可自訂）。 */
@Serializable
@Entity(tableName = "reality_domains")
data class RealityDomainEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String = "sparkle",
    val colorHex: String = "#0CC6B8",
    val sortOrder: Int = 0,
    val updatedAt: String = "",
)

object OverrideMode {
    const val SLIDER = "slider"
    const val CHOICE = "choice"
}

/**
 * 一條現實覆寫參數。
 * slider：baseline（3D 舊狀態）→ current（目前假設值）→ target（4D 已實現）。
 * choice：例如今日心理性別形象，options 為可選項。
 */
@Serializable
@Entity(tableName = "reality_overrides", indices = [Index("domainId")])
data class RealityOverrideEntity(
    @PrimaryKey val id: String,
    val domainId: String,
    val label: String,
    val mode: String = OverrideMode.SLIDER,
    val unit: String = "%",
    val min: Double = 0.0,
    val max: Double = 100.0,
    val step: Double = 1.0,
    val baseline: Double = 0.0,
    val current: Double = 0.0,
    val target: Double = 100.0,
    val options: List<String> = emptyList(),
    val choiceCurrent: String = "",
    val choiceTarget: String = "",
    val story3d: String = "",
    val story4d: String = "",
    val affirmation: String = "",
    /** 3D｜4D：卡片目前顯示哪一面 */
    val showSide: String = "4D",
    val overriddenAt: String = "",
    val sortOrder: Int = 0,
    val updatedAt: String = "",
    /** v9：時間線錨點日期（選填） */
    val anchorDate: String = "",
    /** v13.1：釘在最上面 */
    val pinned: Boolean = false,
    /** v13.1：收起來，不出現在清單和「今天這一格」 */
    val archived: Boolean = false,
    /** v13.1：自己錄的那句話（voice:檔名） */
    val voice: String = "",
    /** v13.1：自己加的小事，一筆是「圖示|文字」 */
    val acts: List<String> = emptyList(),
    /** v13.1：接哪裡的真資料：jar｜books｜orders｜sats，空白就是自己拉滑桿 */
    val link: String = "",
    val icon: String = "",
)

/** 每一次「立即覆寫至現實」的蓋章紀錄。 */
@Serializable
@Entity(tableName = "manifest_logs", indices = [Index("overrideId")])
data class ManifestLogEntity(
    @PrimaryKey val id: String,
    val overrideId: String,
    val label: String = "",
    val fromValue: String = "",
    val toValue: String = "",
    val note: String = "",
    val at: String = "",
    val updatedAt: String = "",
)

/** 肯定語資料夾（財富／外貌／居所／毛孩與家庭／畫技英文／自我接納／人際邊界）。 */
@Serializable
@Entity(tableName = "affirmation_folders")
data class AffirmationFolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String = "sparkle",
    val colorHex: String = "#FDC0C7",
    /** 是否加入推播輪播 */
    val pushEnabled: Boolean = true,
    val sortOrder: Int = 0,
    val updatedAt: String = "",
)

@Serializable
@Entity(tableName = "affirmations", indices = [Index("folderId")])
data class AffirmationEntity(
    @PrimaryKey val id: String,
    val folderId: String,
    val text: String,
    val fav: Boolean = false,
    val receivedCount: Int = 0,
    val lastReceivedAt: String = "",
    val updatedAt: String = "",
)
