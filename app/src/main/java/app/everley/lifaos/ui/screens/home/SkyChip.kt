// File: app/src/main/java/app/everley/lifaos/ui/screens/home/SkyChip.kt
package app.everley.lifaos.ui.screens.home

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
import app.everley.lifaos.net.Online
import app.everley.lifaos.net.Wire
import app.everley.lifaos.ui.screens.life.rememberSky
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.util.NoticeLog
import kotlin.math.roundToInt

/** 首頁風景左上角：外面幾度，和一顆小鈴鐺。 */
@Composable
internal fun SkyChip(open: (String) -> Unit, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    val c = LocalContext.current
    val s = rememberSky()
    var bell by remember { mutableStateOf(false) }
    val n = NoticeLog.fresh(c)
    if (bell) NoticeSheet(open) { bell = false }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (s != null && Online.on(c, Wire.WEATHER)) Row(
            Modifier.clip(RoundedCornerShape(50)).background(p.surface.copy(alpha = 0.9f)).clickable(role = Role.Button, onClickLabel = "看天氣") { open("weather") }.padding(start = 7.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { LifaIcon(s.kind.icon, s.kind.label, size = 20.dp); Spacer(Modifier.width(4.dp)); Text("${s.temp.roundToInt()}°", style = MaterialTheme.typography.titleSmall.copy(fontFamily = Fredoka), color = p.ink) }
        Box {
            Box(Modifier.size(30.dp).clip(CircleShape).background(p.surface.copy(alpha = 0.9f)).clickable(role = Role.Button, onClickLabel = "最近的提醒") { bell = true }, contentAlignment = Alignment.Center) { LifaIcon("bell", "最近的提醒", size = 18.dp) }
            if (n > 0) Box(Modifier.align(Alignment.TopEnd).size(9.dp).clip(CircleShape).background(p.dot))
        }
    }
}

/** 通知中心：三天內的提醒和橫幅都在這裡，點了就過去。 */
@Composable
internal fun NoticeSheet(open: (String) -> Unit, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val c = LocalContext.current
    val list = remember(NoticeLog.tick.intValue) { NoticeLog.all(c) }
    DisposableEffect(Unit) { onDispose { NoticeLog.seen(c) } }
    TeaSheet(onClose) {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("最近的提醒", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f))
                if (list.isNotEmpty()) NookButton("清掉", { NoticeLog.clear(c) }, kind = ButtonKind.GHOST, small = true)
            }
            if (list.isEmpty()) EmptyState("這幾天很安靜。", icon = "bell")
            androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 480.dp).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(list.size) { i -> val n = list[i]; ListRow(n.text.ifBlank { n.title }, subtitle = listOf(if (n.text.isBlank()) "" else n.title, TimeUtil.friendly(TimeUtil.isoAt(java.time.Instant.ofEpochMilli(n.at)))).filter { it.isNotBlank() }.joinToString("・"), icon = n.icon, onClick = if (n.route.isBlank()) null else { { onClose(); open(n.route) } }) }
            }
            NookButton("調整提醒和安靜時段", { onClose(); open("settings/affirm") }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "sliders", small = true)
        }
    }
}
