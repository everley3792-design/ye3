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
import androidx.compose.material3.Text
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
import app.everley.lifaos.net.Song
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.life.Disc
import app.everley.lifaos.ui.screens.life.NowPlaying
import app.everley.lifaos.ui.screens.life.PlayAsk
import app.everley.lifaos.ui.screens.life.SONG
import app.everley.lifaos.ui.screens.life.asSong

/** 頭像上面那張小便利貼：一句話，有時候有一首歌。 */
@Composable
internal fun NoteBubble(text: String, song: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LifaTheme.colors
    if (text.isBlank() && song.isBlank()) return
    val sway = rememberLoop(-1f, 1f, 2400)
    Column(modifier.graphicsLayer { rotationZ = sway.value * 1.2f; transformOrigin = TransformOrigin(0.5f, 1f) }.widthIn(max = 108.dp).clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 5.dp)).background(p.mix(color, 0.26f)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (text.isNotBlank()) Text(text, style = MaterialTheme.typography.labelMedium, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        if (song.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) { Disc(14, song); Text(" " + song.substringBefore('|'), style = MaterialTheme.typography.labelSmall, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

/** 看她的便利貼：歌可以直接放，也可以回她一句 */
@Composable
internal fun HerNoteSheet(d: TeaData, m: HerMeta, onClose: () -> Unit) {
    val p = LifaTheme.colors; val c = LocalContext.current; val her = LocalCast.current.her
    var t by remember { mutableStateOf("") }
    TeaSheet(onClose) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            NoteBubble(m.note, "", her.color) {}
            Spacer(Modifier.height(6.dp)); FaceDot(her, 84.dp); Text(her.name, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 6.dp)); if (m.r.d("noteAt").isNotBlank()) Hint(teaAgo(m.r.d("noteAt")))
            if (m.song.isNotBlank()) { val s = Song(m.song.substringBefore('|'), m.song.substringAfter('|', "")); Row(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(26.dp)).background(p.surface).clickable(role = Role.Button) { PlayAsk.now.value = s; onClose() }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Disc(48, s.title); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(s.title, style = MaterialTheme.typography.titleSmall, color = p.ink); Hint(s.artist) }; LifaIcon("play", null, size = 26.dp) } }
            TeaField(t, { t = it }, "回她的便利貼", Modifier.fillMaxWidth().padding(top = 12.dp), onSend = { if (t.isNotBlank()) { val msg = SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.ME, t.trim(), source = "note:${m.note}", at = TimeUtil.nowIso(), asId = d.who.tea.id); d.vm.exec { save(msg) }; HerTyping.answer(d.vm, d.scope, c, msg); onClose(); d.nav.go("chat") } })
        }
    }
}

/** 寫自己的便利貼 */
@Composable
internal fun MyNoteSheet(d: TeaData, m: HerMeta, onClose: () -> Unit) {
    val p = LifaTheme.colors; val c = LocalContext.current; val me = LocalCast.current.me
    var t by remember { mutableStateOf(m.myNote) }; var song by remember { mutableStateOf(m.mySong) }
    val songs = d.vm.recs(SONG)
    TeaSheet(onClose) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            NoteBubble(t.ifBlank { "想說什麼" }, song, me.color) {}; Spacer(Modifier.height(6.dp)); FaceDot(me, 84.dp)
            TeaField(t, { t = it.take(60) }, "一句話，留二十四小時", Modifier.fillMaxWidth().padding(top = 12.dp), lines = 2)
            Hint("${t.length}/60", Modifier.align(Alignment.End))
            Row(Modifier.fillMaxWidth().sideScroll().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("不放歌", song.isBlank(), { song = "" }, icon = "mute")
                (songs.map { it.asSong() } + LifeBook.pack.songs.take(12).map { Song(it[0], it.getOrElse(1) { "" }) }).distinctBy { it.title + it.artist }.take(24).forEach { s -> val k = "${s.title}|${s.artist}"; Chip(s.title, song == k, { song = k }, icon = "sparkle") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (m.myNote.isNotBlank() || m.mySong.isNotBlank()) NookButton("撕掉", { d.vm.exec { herSet("myNote" to "", "mySong" to "") }; onClose() }, Modifier.weight(1f), kind = ButtonKind.GHOST)
                NookButton("貼上去", {
                    val x = t.trim(); val s = song
                    d.vm.exec { herSet("myNote" to x, "mySong" to s, "myNoteAt" to TimeUtil.nowIso()) }
                    // 她看到了：過一下回一句
                    if (x.isNotBlank() || s.isNotBlank()) HerTyping.answer(d.vm, d.scope, c, SocialMessageEntity("note_${System.nanoTime()}", TeaWho.ME, x.ifBlank { "分享一首歌" }, at = TimeUtil.nowIso()))
                    onClose()
                }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "pin", enabled = t.isNotBlank() || song.isNotBlank())
            }
        }
    }
}
