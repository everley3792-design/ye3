// File: app/src/main/java/app/everley/lifaos/data/local/entity/Embedded.kt
package app.everley.lifaos.data.local.entity

import kotlinx.serialization.Serializable

/** 任務子步驟 */
@Serializable
data class Subtask(val id: String, val text: String, val done: Boolean = false)

/** 步驟型 Boss 的每一刀 */
@Serializable
data class BossStep(val id: String, val text: String, val done: Boolean = false)

/** 合成配方的一種素材 */
@Serializable
data class RecipeInput(val fragmentId: String, val qty: Int)

/**
 * 通用獎勵描述，用於寶箱、通行證、集章里程碑。
 * type：bells｜tickets｜seals｜fragment｜real｜title
 */
@Serializable
data class RewardSpec(
    val type: String = RewardType.BELLS,
    val amount: Int = 0,
    val fragmentId: String = "",
    val text: String = "",
    val label: String = "",
    /** type = title 時，解鎖的詞彙要放在 prefix 或 suffix */
    val partKind: String = "prefix",
    /** type = item 時的道具 id（v6） */ val itemId: String = "",
)

object RewardType {
    const val BELLS = "bells"
    const val TICKETS = "tickets"
    const val SEALS = "seals"
    const val FRAGMENT = "fragment"
    const val REAL = "real"
    const val TITLE = "title"
    const val ITEM = "item"
    /** 貼紙：text = 哪一套 */ const val STICKER = "sticker"
    /** 家具：text = 家具編號 */ const val ROOM = "room"
    val all = listOf(BELLS, TICKETS, SEALS, FRAGMENT, REAL, TITLE, ITEM, STICKER, ROOM)
}

/**
 * 技能被動（v6）：等級到 lv 解鎖，fx 決定影響哪個系統。
 * fx：bellsTag／dropTag／expTag（tag 限定）、resonanceUp、pity、freePull、expSpeed、expLoot、fateBells、
 * craftRefund、bossWeak、focusDmg、restedMax、affinity、petBonus、chest4、insight。
 */
@Serializable
data class PerkSpec(
    val lv: Int,
    val name: String,
    val fx: String,
    val v: Double = 1.0,
    val text: String = "",
    val tag: String = "",
    val reward: RewardSpec? = null,
)
