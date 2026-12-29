// File: app/src/main/java/app/everley/lifaos/ui/screens/academy/WeekTable.kt
package app.everley.lifaos.ui.screens.academy

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.Campus
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.Ac
import app.everley.lifaos.data.repository.classSwap
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

private class Cell(val d: LocalDate, val slot: Int)

/** 一週課表：現在這一節會亮，點一格可以上課、換課、這節不上。 */
@Composable
internal fun WeekTable(vm: LifaViewModel, me: RecordEntity, swaps: List<RecordEntity>, open: (String) -> Unit) {
    val p = LifaTheme.colors; val today = TimeUtil.today(); var w by rememberSaveable { mutableStateOf(if (today.dayOfWeek.value>5&&!app.everley.lifaos.data.content.DawnPlan.workday(today,me.d("rhythmMode"))) 1 else 0) }; val start = TimeUtil.weekStart(today).plusWeeks(w.toLong()); val shown=app.everley.lifaos.data.content.DawnPlan.displayDays(me.d("rhythmMode"))
    val sick = vm.recs(Ac.SICK).map { it.id }.toSet(); val att = vm.recs(Ac.ATTEND).filter { it.state == "done" }.map { it.id }.toSet(); val lessons = vm.recs(Ac.LESSON); var pick by remember { mutableStateOf<Cell?>(null) }; val load = Ac.load(me)
    val now = app.everley.lifaos.ui.screens.common.rememberNow(true, 30_000).let { java.time.LocalTime.now().let { it.hour * 60 + it.minute } }
    LifaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(cz("課表", "Timetable"), style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("${start.monthValue}/${start.dayOfMonth} – ${start.plusDays(shown.last().toLong()).let { "${it.monthValue}/${it.dayOfMonth}" }}") }
            IconCircleButton("back", "上一週", { SoundFx.play(Cue.PAGE); w-- }, size = 42.dp, background = p.surface2); Spacer(Modifier.width(6.dp)); IconCircleButton("chev", "下一週", { SoundFx.play(Cue.PAGE); w++ }, size = 42.dp, background = p.surface2)
        }
        Row(Modifier.padding(top = 10.dp)) { Spacer(Modifier.width(38.dp)); shown.forEach { i -> val d = start.plusDays(i.toLong()); Text(cz("${"一二三四五六"[i]}", listOf("Mon", "Tue", "Wed", "Thu", "Fri","Sat")[i]), style = MaterialTheme.typography.labelMedium, color = if (d == today) p.inkOf(p.mint) else p.ink2, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) } }
        app.everley.lifaos.data.content.DawnPlan.slots(me.d("rhythmMode")).take(load).forEachIndexed { k, s ->
            Row(Modifier.fillMaxWidth().padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("%d:%02d".format(s.first / 60, s.first % 60), fontSize = 12.sp, color = p.ink2, maxLines = 1, softWrap = false, modifier = Modifier.width(38.dp))
                shown.forEach { i ->
                    val d = start.plusDays(i.toLong()); val x = Ac.day(d, me, swaps, "acs_$d" in sick).firstOrNull { it.slot == k }; val ok = "aca_${d}_$k" in att; val c = x?.let { hexColor(Campus.color(it.course)) } ?: p.surface2; val on = d == today && now in s.first until s.second
                    Box(Modifier.weight(1f).padding(horizontal = 2.dp).height(60.dp).clip(RoundedCornerShape(14.dp)).background(if (x == null) p.surface2 else p.mix(c, if (ok) 0.55f else 0.3f)).then(if (on) Modifier.border(2.dp, p.star, RoundedCornerShape(14.dp)) else Modifier).clickable(role = Role.Button) { SoundFx.play(Cue.POP); pick = Cell(d, k) }.semantics { contentDescription = "${d.monthValue}/${d.dayOfMonth} 第 ${k + 1} 節 ${x?.zh ?: "沒有課"}" + if (ok) "，上過了" else "" }, contentAlignment = Alignment.Center) {
                        if (x == null && k == 0) Campus.holiday(d)?.let { h -> Text(cz(h.zh, h.en).take(if (app.everley.lifaos.ui.i18n.Lang.campus) 9 else 4), fontSize = 11.sp, color = p.ink3, maxLines = 1) }
                        if (x != null) Column(horizontalAlignment = Alignment.CenterHorizontally) { LifaIcon(if (ok) "check" else Campus.icon(x.course), null, size = 22.dp); Text(cz(x.zh, x.en).substringBefore('：').take(if (app.everley.lifaos.ui.i18n.Lang.campus) 9 else 4), fontSize = 11.sp, lineHeight = 13.sp, color = p.ink, maxLines = 1, overflow = TextOverflow.Clip, textAlign = TextAlign.Center) }
                    }
                }
            }
        }
        Hint(cz(if (load < Campus.MAX) "目前每晚最多 $load 節。可維持、減量或自行調整，不必加課。" else "點一格可以換課或這節不上。", "Tap a period to swap or skip it."), Modifier.padding(top = 10.dp))
    }
    pick?.let { c -> CellSheet(vm, me, swaps, c, lessons, open) { pick = null } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CellSheet(vm: LifaViewModel, me: RecordEntity, swaps: List<RecordEntity>, c: Cell, lessons: List<RecordEntity>, open: (String) -> Unit, onClose: () -> Unit) {
    val p = LifaTheme.colors; val x = Ac.day(c.d, me, swaps).firstOrNull { it.slot == c.slot }; val swapped = Ac.swap(swaps, c.d)[c.slot] != null
    fun put(id: String) { SoundFx.play(Cue.STAMP); vm.exec { classSwap(c.d, c.slot, id) }; vm.reschedule(); onClose() }
    TeaSheet(onClose) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("${c.d.monthValue}/${c.d.dayOfMonth}　" + cz("第 ${c.slot + 1} 節", "Period ${c.slot + 1}"), style = MaterialTheme.typography.labelLarge, color = p.ink2)
            Text(x?.let { cz(it.zh, it.en) } ?: cz("這一節沒有課", "Free period"), style = MaterialTheme.typography.headlineSmall, color = p.ink)
            if (x != null) { val nx = Ac.next(x.course, lessons); if (nx != null) Hint(cz(nx.zh, nx.en)); Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton(cz("去上課", "Go to class"), { onClose(); open(Ac.route(x.course, lessons)) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "play"); NookButton(cz("這節不上", "Skip it"), { put("off") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "bed") } }
            if (swapped) NookButton(cz("換回原本的課", "Back to the original"), { put("") }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "undo")
            Text(cz("換成別科", "Swap for"), style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Campus.PICKS.filter { it != x?.course }.forEach { id -> val n = Campus.name(id); Chip(cz(n.first, n.second), false, { put(id) }, icon = Campus.icon(id)) } }
            Hint(cz("只換這一天，下週照原本的。", "Only for this day."), Modifier.padding(top = 12.dp))
        }
    }
}
