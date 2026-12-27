// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/TeaMe.kt
package app.everley.lifaos.ui.screens.tea

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.audio.Voices
import app.everley.lifaos.data.local.entity.SocialCommentEntity
import app.everley.lifaos.data.local.entity.SocialPostEntity
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.data.repository.Ident
import app.everley.lifaos.data.repository.Me
import app.everley.lifaos.data.repository.TeaBook
import app.everley.lifaos.data.repository.Who
import app.everley.lifaos.data.repository.become
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.squish
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/** 我的某個身份在茶話裡的臉。 */
fun faceOf(i: Ident): Face = Face(TeaWho.ME, i.name, i.avatar, hexColor(i.color), "leaf", if (i.avatar.isBlank()) app.everley.lifaos.ui.i18n.Lang.t(i.name).take(1).uppercase() else "", i.bio)

/** 名字旁邊一個小箭頭，點一下換身份；跟換帳號一樣，可是每一個都是我。 */
@Composable
fun IdentChip(d: TeaData, modifier: Modifier = Modifier, big: Boolean = false, onPick: (Ident) -> Unit = {}) {
    val p = LifaTheme.colors
    var open by remember { mutableStateOf(false) }
    val i = d.who.tea
    Row(
        modifier.clip(RoundedCornerShape(50)).clickable(role = Role.Button) { SoundFx.play(Cue.SHEET_UP); open = true }.padding(horizontal = 6.dp, vertical = 4.dp).semantics { contentDescription = "現在是${i.name}，點一下換身份" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(i.name, style = if (big) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        LifaIcon("down", null, Modifier.padding(start = 5.dp), size = if (big) 18.dp else 15.dp, tint = p.ink2)
    }
    if (open) IdentSheet(d.who, d.who.tea.id, "在茶話裡用哪一個？", { open = false }, onAdd = { open = false; d.openApp("passport/new") }) { x -> open = false; d.vm.exec { become(x.id, tea = true) }; Voices.say("@v:" + x.voice, x.name + "，我在", from = 160); onPick(x) }
}

/** 挑一個身份。 */
@Composable
fun IdentSheet(who: Who, now: String, title: String, onClose: () -> Unit, onAdd: () -> Unit, onPick: (Ident) -> Unit) {
    val p = LifaTheme.colors
    TeaSheet(onClose) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(start = 6.dp))
        Text("每一個都是你，鈴錢和紀錄都在一起。", style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(start = 6.dp, bottom = 10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            who.all.forEach { i ->
                val on = i.id == now
                val f = faceOf(i)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(if (on) p.mix(f.color, 0.34f) else p.surface).then(if (on) Modifier.border(3.dp, p.sel2, RoundedCornerShape(28.dp)) else Modifier)
                        .clickable(role = Role.RadioButton) { SoundFx.play(Cue.PICK); onPick(i) }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FaceDot(f, 52.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(i.name, style = MaterialTheme.typography.titleMedium, color = p.ink)
                        Text(listOf(i.pronoun, "霖蘅叫你「${i.call.ifBlank { i.name }}」").filter { it.isNotBlank() }.joinToString("・"), style = MaterialTheme.typography.labelMedium, color = p.ink2)
                    }
                    if (on) LifaIcon("check", "現在這個", size = 24.dp, tint = p.leaf)
                }
            }
        }
        NookButton("多一個身份", onAdd, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.GHOST, icon = "plus")
    }
}

/** 你可以回的話：霖蘅的貼文下面放三句，點一下就是你回的；不點就不會出現。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MineReplies(post: SocialPostEntity, d: TeaData, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val me = d.who.tea
    var turn by rememberSaveable(post.id) { mutableIntStateOf(0) }
    val three = remember(post.id, post.lineId, turn, me.id) { TeaBook.mineFor(post, me.id == Me.ARLO, turn) }
    if (three.isEmpty()) return
    val f = faceOf(me)
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.mix(f.color, 0.17f)).padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FaceDot(f, 24.dp)
            Text("　你可以回的話", style = MaterialTheme.typography.labelMedium, color = p.inkOf(f.color), modifier = Modifier.weight(1f))
            NookButton("換三句", { turn++ }, kind = ButtonKind.GHOST, icon = "refresh", small = true)
        }
        FlowRow(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            three.forEach { t ->
                val src = remember(t) { MutableInteractionSource() }
                Text(
                    t, Modifier.squish(src, 0.95f).clip(RoundedCornerShape(20.dp)).background(p.surface).clickable(src, null, role = Role.Button) {
                        SoundFx.play(Cue.COMMENT); Haptics.stamp(ctx); Voices.say(Voices.ME, t, from = 170)
                        val now = TimeUtil.nowIso()
                        d.vm.exec { save(SocialCommentEntity(TimeUtil.newId("sc"), post.id, TeaWho.ME, t, source = "me", at = now, asId = me.id)) }
                        LifaMessenger.banner("你回了「$t」", me.name, "chat", Cue.COMMENT)
                    }.padding(horizontal = 14.dp, vertical = 9.dp),
                    style = MaterialTheme.typography.bodyMedium, color = p.ink,
                )
            }
        }
    }
}
