// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/NoteParts.kt
package app.everley.lifaos.ui.screens.tea

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import app.everley.lifaos.data.content.LifeBook
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.screens.daily.recs

/** 頭像上面那張小便利貼：一句話，下面可以有一行小字（今天的茶、今天的牌……）。 */
@Composable
internal fun NoteBubble(text: String, sub: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LifaTheme.colors
    if (text.isBlank() && sub.isBlank()) return
    val sway = rememberLoop(-1f, 1f, 2400)
    Column(modifier.graphicsLayer { rotationZ = sway.value * 1.2f; transformOrigin = TransformOrigin(0.5f, 1f) }.widthIn(max = 108.dp).clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 5.dp)).background(p.mix(color, 0.26f)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (text.isNotBlank()) Text(text, style = MaterialTheme.typography.labelMedium, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.labelSmall, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** 看她的便利貼，也可以回她一句 */
@Composable
internal fun HerNoteSheet(d: TeaData, m: HerMeta, onClose: () -> Unit) {
    val p = LifaTheme.colors; val c = LocalContext.current; val her = LocalCast.current.her
    var t by remember { mutableStateOf("") }
    TeaSheet(onClose) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            NoteBubble(m.note, m.sub, her.color) {}
            Spacer(Modifier.height(6.dp)); FaceDot(her, 84.dp); Text(her.name, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 6.dp)); if (m.r.d("noteAt").isNotBlank()) Hint(teaAgo(m.r.d("noteAt")))
            TeaField(t, { t = it }, "回她的便利貼", Modifier.fillMaxWidth().padding(top = 12.dp), onSend = { if (t.isNotBlank()) { val msg = SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.ME, t.trim(), source = "note:${m.note}", at = TimeUtil.nowIso(), asId = d.who.tea.id); d.vm.exec { save(msg) }; HerTyping.answer(d.vm, d.scope, c, msg); onClose(); d.nav.go("chat") } })
        }
    }
}

/** 寫自己的便利貼 */
@Composable
internal fun MyNoteSheet(d: TeaData, m: HerMeta, onClose: () -> Unit) {
    val p = LifaTheme.colors; val c = LocalContext.current; val me = LocalCast.current.me
    var t by remember { mutableStateOf(m.myNote) }; var sub by remember { mutableStateOf(m.mySub) }
    TeaSheet(onClose) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            NoteBubble(t.ifBlank { "想說什麼" }, sub, me.color) {}; Spacer(Modifier.height(6.dp)); FaceDot(me, 84.dp)
            TeaField(t, { t = it.take(60) }, "一句話，留二十四小時", Modifier.fillMaxWidth().padding(top = 12.dp), lines = 2)
            Hint("${t.length}/60", Modifier.align(Alignment.End))
            Row(Modifier.fillMaxWidth().sideScroll().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("只有這句", sub.isBlank(), { sub = "" })
                (listOf("在畫畫", "在看書", "在休息", "慢慢回", "想聊天", "跟${LocalCast.current.her.name}在一起") + listOf(sub).filter { it.isNotBlank() }).distinct().forEach { s -> Chip(s, sub == s, { sub = s }) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (m.myNote.isNotBlank() || m.mySub.isNotBlank()) NookButton("撕掉", { d.vm.exec { herSet("myNote" to "", "mySub" to "") }; onClose() }, Modifier.weight(1f), kind = ButtonKind.GHOST)
                NookButton("貼上去", {
                    val x = t.trim(); val s = sub
                    d.vm.exec { herSet("myNote" to x, "mySub" to s, "myNoteAt" to TimeUtil.nowIso()) }
                    // 她看到了：過一下回一句
                    if (x.isNotBlank() || s.isNotBlank()) HerTyping.answer(d.vm, d.scope, c, SocialMessageEntity("note_${System.nanoTime()}", TeaWho.ME, x.ifBlank { s }, at = TimeUtil.nowIso()))
                    onClose()
                }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "pin", enabled = t.isNotBlank() || sub.isNotBlank())
            }
        }
    }
}
