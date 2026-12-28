// File: app/src/main/java/app/everley/lifaos/ui/screens/home/MorningCard.kt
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
import app.everley.lifaos.data.content.LifeBook
import app.everley.lifaos.data.repository.timeline
import app.everley.lifaos.data.repository.Brain
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.net.SkyStore
import app.everley.lifaos.ui.screens.daily.recs
import java.time.LocalTime

/** 晨間卡：早上第一次打開才出現。今天的天氣、第一件有時間的事、快到的日子、她說的早安，看完按一下就收起來。 */
@Composable
internal fun MorningCard(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors; val ctx = LocalContext.current; val today = TimeUtil.todayKey(); val box = remember { ctx.getSharedPreferences("lifa_nav", android.content.Context.MODE_PRIVATE) }; var seen by remember { mutableStateOf(box.getString("morning", "") == today) }; val h = LocalTime.now().hour
    if (seen || h !in 4..11) return
    val brain by Brain.now.collectAsStateWithLifecycle(); val sky by SkyStore.now.collectAsStateWithLifecycle(); val d = TimeUtil.today(); val day by produceState<List<app.everley.lifaos.data.local.entity.CalendarEventEntity>>(emptyList(), today) { value = vm.repo.timeline(d) }; val jobs = vm.rows("bounties") { it.bountyDao().observeAll() }; val drawn = vm.recs("tarot_read").any { it.tag == "one" && it.at.startsWith(today) }
    val first = day.filter { it.time.isNotBlank() }.minByOrNull { it.time }; val big = day.firstOrNull { it.time.isBlank() && app.everley.lifaos.data.repository.Agenda.mine(it) }; val due = remember(jobs, today) { jobs.filter { it.sealedAt.isBlank() }.mapNotNull { b -> TimeUtil.dateOf(b.due)?.let { b to TimeUtil.daysBetween(d, it) } }.filter { it.second in 0..3 }.minByOrNull { it.second } }
    val hi = remember(today) { LifeBook.pack.talk["morning"].orEmpty().let { if (it.isEmpty()) "早安。" else it[Math.floorMod(d.toEpochDay().toInt(), it.size)] } }
    @Composable fun line(icon: String, t: String, s: String = "", to: String) = Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable { SoundFx.play(Cue.TAP); scope.open(to) }.padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(icon, null, size = 26.dp); Column(Modifier.padding(start = 12.dp).weight(1f)) { Text(t, style = MaterialTheme.typography.titleMedium, color = p.ink); if (s.isNotBlank()) Text(s, style = MaterialTheme.typography.bodySmall, color = p.ink2) } }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp)).background(Brush.verticalGradient(listOf(p.mix(p.star, 0.42f), p.mix(p.sakura, 0.22f)))).padding(18.dp)) {
        Text("早安", style = MaterialTheme.typography.headlineMedium, color = p.ink); Text(hi, style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 2.dp, bottom = 8.dp))
        sky?.let { s -> line(if (s.feels <= 14) "shirt" else "cloud", "外面體感 ${s.feels.toInt()}°C", when { s.feels <= 14 -> "多帶一件"; s.feels >= 32 -> "水多倒一杯"; else -> "穿平常的就好" }, "weather") }
        if (first != null) line("calendar", "${first.time}　${first.title}", "今天第一件有時間的事", "calendar") else line("leaf", "今天沒有排時間的事", "想到什麼再做什麼", "today")
        if (big != null) line("star", big.title, "今天", app.everley.lifaos.data.repository.Agenda.route(big).ifBlank { "calendar" })
        due?.let { (b, n) -> line("hourglass", if (n == 0L) "「${b.title}」今天交" else "「${b.title}」還有 $n 天", "", "bounty") }
        if (brain.load > 0) line("cards", if (drawn) "今天的牌抽好了" else "抽一張今天的牌", "", "tarot")
        if (brain.on && brain.load == 0) Text("今天電量不多，做一件最小的就好。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 6.dp))
        NookButton("開始今天", { box.edit().putString("morning", today).apply(); seen = true; SoundFx.play(Cue.GLOW); Haptics.tap(ctx) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "sun")
    }
}
