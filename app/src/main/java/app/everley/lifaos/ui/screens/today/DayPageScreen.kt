// File: app/src/main/java/app/everley/lifaos/ui/screens/today/DayPageScreen.kt
package app.everley.lifaos.ui.screens.today

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.*
import app.everley.lifaos.net.*
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.RewardPopup
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Lang
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.growth.SayButton
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import kotlinx.coroutines.launch

/** 今日一頁：睡前打開就已經排好了。可以翻前幾天，存成一張圖。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DayPageScreen(vm: LifaViewModel, start: String, onBack: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); val snap = rememberSnapper(); val now = TimeUtil.nightDay(); var day by rememberSaveable { mutableStateOf(start) }; val d = LocalDate.parse(day)
    var tick by remember { mutableIntStateOf(0) }; val x by produceState<DayPage?>(null, day, tick) { value = vm.repo.dayPage(d) }; val key = "dp:$day"; var t by rememberDraft(key); LaunchedEffect(x?.line, day) { if (t.isBlank()) x?.line?.takeIf { it.isNotBlank() }?.let { t = it } }
    androidx.activity.compose.BackHandler { onBack() }
    fun keep() { val s = t.trim(); if (s != x?.line.orEmpty()) vm.exec { val n = TimeUtil.nowIso(); save(RecordEntity("dp_$day", DAYLINE, "今日一頁", s, at = d.atTime(22, 0).atZone(TimeUtil.zone).toOffsetDateTime().toString(), updatedAt = n)); tick++ }; Drafts.clear(key) }
    ScreenList {
        item(key = "h") { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "回到今天", { keep(); onBack() }, size = 46.dp); Text("今日一頁", style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.weight(1f).padding(start = 12.dp)); IconCircleButton("back", "前一天", { keep(); t = ""; day = d.minusDays(1).toString(); SoundFx.play(Cue.PAGE) }, size = 42.dp, background = p.surface); Spacer(Modifier.width(6.dp)); IconCircleButton("chev", "後一天", { if (d < now) { keep(); t = ""; day = d.plusDays(1).toString(); SoundFx.play(Cue.PAGE) } }, size = 42.dp, background = p.surface, tint = if (d < now) p.ink else p.ink3) } }
        val g = x ?: return@ScreenList
        item(key = "page") { Column(Modifier.fillMaxWidth().snap(snap).clip(RoundedCornerShape(30.dp)).background(p.note).padding(20.dp)) {
            Text("${d.monthValue} 月 ${d.dayOfMonth} 日", style = MaterialTheme.typography.headlineLarge, color = p.ink); Hint("星期" + "一二三四五六日"[d.dayOfWeek.value - 1])
            if (g.empty) Text("這天沒有留下紀錄。大概只是好好過了一天。", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 14.dp))
            if (g.pics.isNotEmpty()) Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { g.pics.take(3).forEach { r -> Pic(r, Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(20.dp)).viewable(g.pics, g.pics.indexOf(r)), edge = 420) }; repeat(3 - g.pics.take(3).size) { Spacer(Modifier.weight(1f)) } }
            g.parts.forEach { a -> Row(Modifier.fillMaxWidth().padding(top = 16.dp)) { Box(Modifier.size(38.dp).clip(CircleShape).background(p.mix(hexColor(a.color), 0.4f)), contentAlignment = Alignment.Center) { LifaIcon(a.icon, null, size = 23.dp) }; Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(a.name, style = MaterialTheme.typography.titleMedium, color = p.ink); a.lines.forEach { Text(it, style = MaterialTheme.typography.bodyLarge, color = p.ink2) } } } }
            if (g.line.isNotBlank()) Text(g.line, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 18.dp))
        } }
        item(key = "say") { LifaCard { Text("想自己加一句嗎？", style = MaterialTheme.typography.titleMedium, color = p.ink); TeaField(t, { t = it.take(200) }, "不寫也可以", Modifier.fillMaxWidth().padding(top = 8.dp), lines = 2, background = p.surface2)
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("存成圖", { keep(); co.launch { snap.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, "今日一頁_$day"), "image/png", "今日一頁") } } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "image"); NookButton("收好", { keep(); SoundFx.play(Cue.STAMP); onBack() }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "check") } } }
        item(key = "n") { Hint("這一頁每次都從紀錄重新排出來。改了或刪了哪一筆，這裡也會跟著對。", Modifier.padding(horizontal = 8.dp)) }
    }
}
