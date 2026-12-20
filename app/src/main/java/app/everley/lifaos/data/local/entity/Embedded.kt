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
)

object RewardType {
    const val BELLS = "bells"
    const val TICKETS = "tickets"
    const val SEALS = "seals"
    const val FRAGMENT = "fragment"
    const val REAL = "real"
    const val TITLE = "title"
    val all = listOf(BELLS, TICKETS, SEALS, FRAGMENT, REAL, TITLE)
}
