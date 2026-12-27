// File: app/src/main/java/app/everley/lifaos/ui/components/Click.kt
package app.everley.lifaos.ui.components

import androidx.compose.foundation.Indication
import androidx.compose.foundation.clickable as rawClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx

/*
 * 整個 App 可以點的東西都用這裡的 clickable：
 * 點下去的事情自己有聲音就放它的，沒有的補一聲輕輕的「點」，所以不會有按了沒反應的地方，也不會兩聲疊在一起。
 */

fun Modifier.clickable(enabled: Boolean = true, onClickLabel: String? = null, role: Role? = null, onClick: () -> Unit): Modifier =
    rawClickable(enabled = enabled, onClickLabel = onClickLabel?.let { app.everley.lifaos.ui.i18n.Lang.t(it) }, role = role) { SoundFx.tap { onClick() } }

fun Modifier.clickable(interactionSource: MutableInteractionSource?, indication: Indication?, enabled: Boolean = true, onClickLabel: String? = null, role: Role? = null, onClick: () -> Unit): Modifier =
    rawClickable(interactionSource = interactionSource, indication = indication, enabled = enabled, onClickLabel = onClickLabel?.let { app.everley.lifaos.ui.i18n.Lang.t(it) }, role = role) { SoundFx.tap { onClick() } }

/** 只把點擊接住、什麼都不做也不出聲（彈窗的卡片本體，免得點到後面的遮罩）。 */
fun Modifier.catchTaps(): Modifier = rawClickable(interactionSource = null, indication = null) {}

/** 按鈕沒有特別指定聲音時，看圖示猜一個合適的。 */
internal fun cueFor(icon: String?): Cue = when (icon) {
    "check" -> Cue.CHECK
    "trash" -> Cue.DELETE
    "x", "back", "minus" -> Cue.BACK
    "refresh" -> Cue.TURN
    "plus" -> Cue.PICK
    "camera" -> Cue.SHUTTER
    "send" -> Cue.MSG_OUT
    "search" -> Cue.SEARCH
    "lock", "unlock" -> Cue.KEY
    "edit" -> Cue.PENCIL
    "gift" -> Cue.GIFT
    "broom" -> Cue.BROOM
    "book" -> Cue.PAGE
    "download", "upload" -> Cue.SAVE
    "play", "bolt" -> Cue.CLOCK
    "drop" -> Cue.WATER
    else -> Cue.TAP
}
