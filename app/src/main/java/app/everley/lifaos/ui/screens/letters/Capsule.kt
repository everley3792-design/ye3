// File: app/src/main/java/app/everley/lifaos/ui/screens/letters/Capsule.kt
package app.everley.lifaos.ui.screens.letters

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
import androidx.compose.ui.zIndex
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
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import java.time.LocalDate

/** 信紙上的「為什麼寄這封」：哪一句是因為哪一筆紀錄。 */
val LocalWhy = compositionLocalOf<Map<String, RecordEntity>> { emptyMap() }

/** 時間膠囊：寫給以後的自己，選好哪一天，由神秘信箱送到。 */
@Composable
fun CapsuleCard(vm: LifaViewModel) {
    val p = LifaTheme.colors; var write by remember { mutableStateOf(false) }; val l = vm.recs("capsule").filter { it.state != "open" }.sortedBy { it.until }
    LifaCard(accent = p.indigo) {
        Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("hourglass", null, size = 34.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text("時間膠囊", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(if (l.isEmpty()) "寫幾句給以後的自己，選一天寄到。" else "有 ${l.size} 封在路上，最近的一封 ${l.first().until.take(10).replace('-', '/')} 到。") }; NookButton("埋一封", { write = true }, kind = ButtonKind.STAR, icon = "feather", small = true) }
    }
    if (write) CapsuleSheet(vm, l) { write = false }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CapsuleSheet(vm: LifaViewModel, wait: List<RecordEntity>, onClose: () -> Unit) {
    val p = LifaTheme.colors; val today = TimeUtil.today(); var t by rememberDraft("capsule"); var day by remember { mutableStateOf(today.plusMonths(3)) }; var pick by remember { mutableStateOf(false) }
    TeaSheet(onClose) {
        Text("寫給以後的自己", style = MaterialTheme.typography.titleLarge, color = p.ink)
        FlowRow(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("一個月後" to today.plusMonths(1), "三個月後" to today.plusMonths(3), "半年後" to today.plusMonths(6), "明年今天" to today.plusYears(1)).forEach { (n, d) -> Chip(n, day == d, { day = d }) }
            Chip("${day.year}/${day.monthValue}/${day.dayOfMonth}", false, { pick = true }, icon = "calendar")
        }
        TeaField(t, { t = it }, listOf("你那邊天氣怎麼樣？我這裡……", "有一件事想先告訴你", "現在的我最喜歡的是……").let { it[today.dayOfYear % it.size] }, Modifier.fillMaxWidth(), lines = 6)
        NookButton("埋起來", { vm.save(RecordEntity(TimeUtil.newId("cp"), "capsule", "以前的你寄來的信", t.trim(), until = day.toString(), at = TimeUtil.nowIso())); t = ""; SoundFx.play(Cue.PAGE); LifaMessenger.banner("埋好了，${day.monthValue}/${day.dayOfMonth} 會送到", "神秘信箱", "mail"); onClose() }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "hourglass", enabled = t.isNotBlank())
        if (wait.isNotEmpty()) { Text("在路上的", style = MaterialTheme.typography.titleSmall, color = p.ink2, modifier = Modifier.padding(top = 14.dp)); wait.forEach { w -> Row(verticalAlignment = Alignment.CenterVertically) { Text("${w.at.take(10).replace('-', '/')} 埋的，${w.until.take(10).replace('-', '/')} 到", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f)); NookButton("挖掉", { vm.delete(w) }, kind = ButtonKind.GHOST, small = true) } } }
    }
    if (pick) DatePick(day, { pick = false }, "哪一天寄到", min = today.plusDays(1)) { day = it; pick = false }
}
