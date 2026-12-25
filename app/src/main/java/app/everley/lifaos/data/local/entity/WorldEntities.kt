// File: app/src/main/java/app/everley/lifaos/data/local/entity/WorldEntities.kt
package app.everley.lifaos.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/** 原創物種與世界觀（kind：species｜world）。 */
@Serializable
@Entity(tableName = "species")
data class SpeciesEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kind: String = "species",
    val description: String = "",
    val traits: List<String> = emptyList(),
    val closedSpecies: Boolean = false,
    val colorHex: String = "#9DFFB0",
    val updatedAt: String = "",
)

/** 既有 OC 角色。 */
@Serializable
@Entity(tableName = "ocs")
data class OcEntity(
    @PrimaryKey val id: String,
    val name: String,
    val speciesId: String = "",
    val pronouns: String = "",
    val personality: String = "",
    val appearance: String = "",
    val palette: List<String> = emptyList(),
    val note: String = "",
    val imageUri: String = "",
    val fav: Boolean = false,
    val updatedAt: String = "",
)

/** OC 靈感題（扭蛋、遠征帶回或自己記下）。 */
@Serializable
@Entity(tableName = "oc_ideas")
data class OcIdeaEntity(
    @PrimaryKey val id: String,
    val title: String,
    val source: String = "manual",
    val note: String = "",
    val fav: Boolean = false,
    val at: String = "",
    val updatedAt: String = "",
)

/** 心靈遠征地點。words 每行格式：單字|中文|例句 */
@Serializable
@Entity(tableName = "expedition_locations")
data class ExpeditionLocationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val place: String = "",
    val minutes: Int = 30,
    val colorHex: String = "#81F1F7",
    val postcards: List<String> = emptyList(),
    val ocPrompts: List<String> = emptyList(),
    val words: List<String> = emptyList(),
    val fragmentId: String = "",
    val fragMin: Int = 1,
    val fragMax: Int = 2,
    val fragChance: Int = 70,
    val updatedAt: String = "",
    // ── v6 ──,
    val skillId: String = "",
)

object RunState {
    const val AWAY = "away"
    const val READY = "ready"
    const val CLAIMED = "claimed"
    const val RECALLED = "recalled"
}

/** 一次遠征。unitType：tulpa｜oc */
@Serializable
@Entity(tableName = "expedition_runs", indices = [Index("locationId"), Index("state")])
data class ExpeditionRunEntity(
    @PrimaryKey val id: String,
    val locationId: String,
    val unitType: String,
    val unitId: String,
    val unitName: String,
    val startAt: String,
    val endAt: String,
    val state: String = RunState.AWAY,
    val loot: List<String> = emptyList(),
    val updatedAt: String = "",
)

/** 神秘信箱 NPC（4D 未來的自己、Tulpa、毛孩守護隊…）。 */
@Serializable
@Entity(tableName = "mail_npcs")
data class MailNpcEntity(
    @PrimaryKey val id: String,
    val name: String,
    /** future｜tulpa｜pets｜custom */
    val kind: String = "custom",
    val tulpaId: String = "",
    val colorHex: String = "#B39CE6",
    val icon: String = "star",
    val affinity: Int = 0,
    val autoLetters: Boolean = true,
    val lastLetterDate: String = "",
    val lastChatDate: String = "",
    /** 每天隨機寄出的小紙條語錄 */
    val pool: List<String> = emptyList(),
    val updatedAt: String = "",
    val avatar: String = "",
)

/** 好感度解鎖的小劇場台詞。 */
@Serializable
@Entity(tableName = "theater_lines", indices = [Index("npcId")])
data class TheaterLineEntity(
    @PrimaryKey val id: String,
    val npcId: String,
    val need: Int = 0,
    val text: String,
    val updatedAt: String = "",
)

/** 信件。kind：letter｜postcard｜word */
@Serializable
@Entity(tableName = "mail_letters", indices = [Index("npcId")])
data class MailLetterEntity(
    @PrimaryKey val id: String,
    val npcId: String = "",
    val fromName: String = "",
    val kind: String = "letter",
    val subject: String,
    val body: String = "",
    val at: String = "",
    val read: Boolean = false,
    val reply: String = "",
    val updatedAt: String = "",
)
