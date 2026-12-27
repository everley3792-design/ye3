// File: app/src/main/java/app/everley/lifaos/ui/screens/life/HolidayParts.kt
package app.everley.lifaos.ui.screens.life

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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Context
import app.everley.lifaos.data.content.*
import app.everley.lifaos.net.Online
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.util.PhoneCal
import app.everley.lifaos.util.PhoneEvent
import java.time.LocalDate

/** 哪幾組節日要出現在日曆上 */
object HolidayPick {
    fun sets(c: Context): Set<HolidaySet> { val t = Online.text(c, "holisets", "-"); return if (t == "-") HolidaySet.entries.filter { it.first }.toSet() else t.split(',').mapNotNull { n -> HolidaySet.entries.firstOrNull { it.name == n } }.toSet() }
    fun flip(c: Context, s: HolidaySet) { val now = sets(c); Online.put(c, "holisets", (if (s in now) now - s else now + s).joinToString(",") { it.name }) }
    fun lunar(c: Context): Boolean = Online.text(c, "lunar", "1") == "1"
    fun setLunar(c: Context, v: Boolean) = Online.put(c, "lunar", if (v) "1" else "0")
}

/** 手機日曆裡這段日子的事 */
@Composable
fun rememberPhone(from: LocalDate, to: LocalDate): List<PhoneEvent> {
    val c = LocalContext.current
    val tick = PhoneCal.tick.intValue
    val l by produceState(emptyList<PhoneEvent>(), from, to, tick) { value = PhoneCal.range(c, from, to) }
    // 從手機日曆改完回來，重新讀一次
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) { PhoneCal.tick.intValue++; onPauseOrDispose { } }
    return l
}

/** 月曆那一格下面的小字：節日優先，沒有就寫農曆 */
@Composable
internal fun dayNote(d: LocalDate, sets: Set<HolidaySet>, lunar: Boolean): Pair<String, Boolean> {
    val h = remember(d, sets) { Holidays.on(d, sets) }
    val first = h.firstOrNull()
    return if (first != null) shortName(first) to first.off else (if (lunar) Lunar.of(d)?.short.orEmpty() else "") to false
}
private fun shortName(h: Holiday): String = if (h.name.endsWith("補假")) "補假" else h.name.removePrefix("國際").removePrefix("世界").removeSuffix("（英）").removeSuffix("（美）").let { if (it[0].code < 128) it.take(5) else if (it.length <= 2) it else it.removeSuffix("日").removeSuffix("節").removeSuffix("夜").take(2) }

/** 選到的那天有什麼節日、農曆幾號 */
@Composable
internal fun DayHolidayCard(d: LocalDate, sets: Set<HolidaySet>, onSets: () -> Unit) {
    val p = LifaTheme.colors
    val list = remember(d, sets) { Holidays.on(d, sets) }
    val lunar = remember(d) { Lunar.of(d) }
    LifaCard(accent = list.firstOrNull()?.let { hexColor(it.set.colorHex) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${d.monthValue} 月 ${d.dayOfMonth} 日・週${"一二三四五六日"[d.dayOfWeek.value - 1]}", style = MaterialTheme.typography.titleMedium, color = p.ink)
                if (lunar != null) Hint("農曆${lunar.text}")
            }
            IconCircleButton("sliders", "選要看的節日", onSets, size = 42.dp, background = p.surface)
        }
        list.forEach { h ->
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                LifaIcon(h.icon, null, size = 26.dp); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) { Text(h.name, style = MaterialTheme.typography.titleSmall, color = p.ink); if (h.note.isNotBlank()) Hint(h.note) }
                if (h.off) TagChip("放假", accent = p.coral) else TagChip(h.set.label)
            }
        }
    }
}

/** 接下來的節日和連假 */
@Composable
internal fun ComingHolidays(sets: Set<HolidaySet>, onDay: (LocalDate) -> Unit) {
    val p = LifaTheme.colors
    val today = TimeUtil.today()
    val next = remember(today, sets) { Holidays.next(today.plusDays(1), sets, 6) }
    val breaks = remember(today) { Holidays.breaks(today, 3) }
    fun left(d: LocalDate): String = TimeUtil.daysBetween(today, d).let { if (it <= 0) "就是現在" else "還有 $it 天" }
    LifaCard {
        Text("接下來的連假", style = MaterialTheme.typography.titleMedium, color = p.ink)
        Row(Modifier.sideScroll().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            breaks.forEach { b ->
                Column(Modifier.width(158.dp).clip(RoundedCornerShape(26.dp)).background(p.mix(p.coral, 0.16f)).clickable(role = Role.Button) { onDay(b.from) }.padding(14.dp)) {
                    Text("${b.days} 天", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = Fredoka), color = p.ink)
                    Text(b.name, style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Hint("${b.from.monthValue}/${b.from.dayOfMonth} － ${b.to.monthValue}/${b.to.dayOfMonth}"); Hint(left(b.from))
                }
            }
        }
        next.forEach { h ->
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { onDay(h.date) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                LifaIcon(h.icon, null, size = 22.dp); Spacer(Modifier.width(10.dp))
                Text(h.name, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f))
                Text("${h.date.monthValue}/${h.date.dayOfMonth}・${left(h.date)}", style = MaterialTheme.typography.labelMedium, color = p.ink3)
            }
        }
        Hint("補假照行政院的規則推算，明年以後如果有公告調整，以公告為準。", Modifier.padding(top = 8.dp))
    }
}

/** 節日與手機日曆的開關 */
@Composable
internal fun HolidaySheet(onClose: () -> Unit) {
    val p = LifaTheme.colors
    val c = LocalContext.current
    val sets = HolidayPick.sets(c)
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) PhoneCal.set(c, true) else LifaMessenger.banner("沒關係，之後想要再打開就好", "日曆", "calendar") }
    val cals by produceState(emptyList<app.everley.lifaos.util.PhoneCalendar>(), PhoneCal.tick.intValue) { value = PhoneCal.calendars(c) }
    TeaSheet(onClose) {
        Column(Modifier.fillMaxWidth()) {
            Text("日曆上要看到什麼", style = MaterialTheme.typography.titleLarge, color = p.ink)
            ToggleRow("手機的日曆", PhoneCal.on(c), { v -> if (v && !PhoneCal.allowed(c)) ask.launch(android.Manifest.permission.READ_CALENDAR) else PhoneCal.set(c, v) }, subtitle = "Google 日曆同步在手機裡的事會一起出現。只讀不改，也不會傳出去", icon = "calendar")
            if (PhoneCal.on(c) && cals.isNotEmpty()) FlowRow(Modifier.padding(start = 8.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val hide = PhoneCal.hidden(c)
                cals.forEach { k -> Chip(k.name.ifBlank { k.account }, "${k.id}" !in hide, { PhoneCal.hide(c, k.id, "${k.id}" !in hide) }) }
            }
            ToggleRow("農曆", HolidayPick.lunar(c), { HolidayPick.setLunar(c, it) }, subtitle = "每一格下面的小字", icon = "moon")
            HolidaySet.entries.forEach { s -> ToggleRow(s.label, s in sets, { HolidayPick.flip(c, s) }, subtitle = s.note, icon = s.icon) }
        }
    }
}

/** 手機日曆裡的一件事 */
@Composable
internal fun PhoneEventRow(e: PhoneEvent) {
    val c = LocalContext.current
    ListRow(e.title, subtitle = listOf(if (e.from.isBlank()) "整天" else e.from + (if (e.to.isNotBlank()) "－${e.to}" else ""), e.place, e.calendar).filter { it.isNotBlank() }.joinToString("・"), icon = "phone", iconTint = hexColor(e.colorHex), onClick = { PhoneCal.open(c, e) })
}
