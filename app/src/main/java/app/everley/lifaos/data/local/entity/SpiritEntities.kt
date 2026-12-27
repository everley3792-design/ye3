// File: app/src/main/java/app/everley/lifaos/data/local/entity/SpiritEntities.kt
package app.everley.lifaos.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/** Tulpa 夥伴檔案。imageUri 指向已複製到 App 私有目錄的圖片（file://）。 */
@Serializable
@Entity(tableName = "tulpas")
data class TulpaEntity(
    @PrimaryKey val id: String,
    val name: String,
    val appearance: String = "",
    val personality: String = "",
    val voice: String = "",
    val likes: String = "",
    val colorHex: String = "#81F1F7",
    val imageUri: String = "",
    val intimacy: Int = 0,
    val birthDate: String = "",
    val note: String = "",
    val updatedAt: String = "",
)

/** Active／Passive Forcing 計時紀錄。 */
@Serializable
@Entity(tableName = "forcing_sessions", indices = [Index("tulpaId")])
data class ForcingSessionEntity(
    @PrimaryKey val id: String,
    val tulpaId: String,
    /** active｜passive */
    val mode: String = "active",
    val minutes: Int = 10,
    val note: String = "",
    val at: String = "",
    val updatedAt: String = "",
)

/** Wonderland 幻境避難卡片。 */
@Serializable
@Entity(tableName = "wonderland_cards")
data class WonderlandCardEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val colorHex: String = "#9DFFB0",
    /** 五感細節，一行一個 */
    val senses: List<String> = emptyList(),
    val updatedAt: String = "",
    val mood: String = "",
)

/** 和 Tulpa 的雙人日記。author：me｜tulpa */
@Serializable
@Entity(tableName = "duo_journal", indices = [Index("tulpaId")])
data class DuoJournalEntity(
    @PrimaryKey val id: String,
    val tulpaId: String,
    val author: String = "me",
    val text: String,
    val at: String = "",
    val updatedAt: String = "",
)

/** Reality Shifting 劇本。kind：DR（理想現實）｜CR（原現實錨點） */
@Serializable
@Entity(tableName = "shift_scripts")
data class ShiftScriptEntity(
    @PrimaryKey val id: String,
    val kind: String = "DR",
    val title: String,
    val body: String = "",
    val anchors: List<String> = emptyList(),
    val safeword: String = "",
    val favorite: Boolean = false,
    val updatedAt: String = "",
    /** v7：資料夾、世界觀、身分 */
    val folder: String = "",
    val world: String = "",
    val identity: String = "",
)

/** 轉移法（Raven、Alice、Pillow…）與步驟。 */
@Serializable
@Entity(tableName = "shift_methods")
data class ShiftMethodEntity(
    @PrimaryKey val id: String,
    val name: String,
    val steps: List<String> = emptyList(),
    val defaultMinutes: Int = 20,
    val updatedAt: String = "",
)

/** 轉移練習紀錄與徵兆。depth 0–5 是主觀深度。 */
@Serializable
@Entity(tableName = "shift_logs")
data class ShiftLogEntity(
    @PrimaryKey val id: String,
    val methodId: String = "",
    val scriptId: String = "",
    val minutes: Int = 20,
    val signs: List<String> = emptyList(),
    val depth: Int = 0,
    val note: String = "",
    val at: String = "",
    val updatedAt: String = "",
)

/** 念力訓練（Psi Wheel 等）紀錄。 */
@Serializable
@Entity(tableName = "tk_logs")
data class TkLogEntity(
    @PrimaryKey val id: String,
    val tool: String = "Psi Wheel",
    val minutes: Int = 10,
    /** none｜wobble｜turn｜strong */
    val result: String = "none",
    val note: String = "",
    val at: String = "",
    val updatedAt: String = "",
    /** v7：順時針／逆時針、手上的感覺 */
    val direction: String = "",
    val feeling: String = "",
)

@Serializable
@Entity(tableName = "tarot_decks")
data class TarotDeckEntity(
    @PrimaryKey val id: String,
    val name: String,
    val note: String = "",
    val colorHex: String = "#8B9DF2",
    val selected: Boolean = false,
    val updatedAt: String = "",
)

/** 22 張大阿爾克那（可自行擴充小阿爾克那）。 */
@Serializable
@Entity(tableName = "tarot_cards")
data class TarotCardEntity(
    @PrimaryKey val id: String,
    val number: Int,
    val name: String,
    val nameEn: String = "",
    val keywords: List<String> = emptyList(),
    val upright: String = "",
    val reversed: String = "",
    val updatedAt: String = "",
    /** v7：共鳴標籤、牌面圖示、是否小阿爾克那 */
    val tag: String = "",
    val art: String = "",
    val minor: Boolean = false,
)

@Serializable
@Entity(tableName = "tarot_readings")
data class TarotReadingEntity(
    @PrimaryKey val id: String,
    val deckId: String = "",
    val cardId: String,
    val reversed: Boolean = false,
    val question: String = "",
    val note: String = "",
    val at: String = "",
    val updatedAt: String = "",
)

/** 水晶收藏櫃。 */
@Serializable
@Entity(tableName = "crystals")
data class CrystalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val meaning: String = "",
    val colorHex: String = "#EAF4F8",
    val size: String = "",
    val note: String = "",
    val acquiredAt: String = "",
    val cleanseEveryDays: Int = 30,
    val lastCleansedAt: String = "",
    val updatedAt: String = "",
    /** v7：連動的覆寫領域 */
    val linkedDomainId: String = "",
)

/** 月相儀式日誌。 */
@Serializable
@Entity(tableName = "moon_rituals")
data class MoonRitualEntity(
    @PrimaryKey val id: String,
    val date: String,
    val phase: String = "",
    val intention: String = "",
    val ritual: String = "",
    val note: String = "",
    val updatedAt: String = "",
)

/** 平常叫的名字：「霖蘅 Rainne」叫「霖蘅」，全英文的名字就整個叫。 */
val TulpaEntity.call: String get() = name.substringBefore(' ').takeIf { a -> a.any { it.code > 0x2E80 } } ?: name
