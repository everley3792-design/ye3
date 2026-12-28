// File: app/src/main/java/app/everley/lifaos/ui/screens/life/DayBoard.kt
package app.everley.lifaos.ui.screens.life

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.CalendarEventEntity
import app.everley.lifaos.data.content.Rhythm
import app.everley.lifaos.data.repository.Agenda
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.unit.sp
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.LocalTime

/** 一小時多高：字放大的時候跟著長高，格子裡的字才不會被切掉 */
private val HOUR: androidx.compose.ui.unit.Dp @Composable get() = with(LocalDensity.current) { (MaterialTheme.typography.labelSmall.fontSize.toDp() * 5).coerceIn(64.dp, 104.dp) }
private fun mins(s: String): Int? = runCatching { LocalTime.parse(s.trim().padStart(5, '0')) }.getOrNull()?.let { it.hour * 60 + it.minute }
internal fun hm(m: Int): String = "%02d:%02d".format((m / 60).coerceIn(0, 23), m % 60)

private class Slot(val e: CalendarEventEntity, val from: Int, val to: Int) { var col = 0; var cols = 1 }

/** 同一段時間有好幾件，就並排放，不會疊在一起。 */
private fun layout(list: List<CalendarEventEntity>): List<Slot> {
    val l = list.mapNotNull { e -> mins(e.time)?.let { f -> Slot(e, f, (mins(e.endTime)?.takeIf { it > f } ?: (f + 45)).coerceAtLeast(f + 30)) } }.sortedBy { it.from }
    var group = ArrayList<Slot>(); var end = -1
    fun close() { val n = (group.maxOfOrNull { it.col } ?: 0) + 1; group.forEach { it.cols = n }; group = ArrayList() }
    l.forEach { s ->
        if (s.from >= end) { close(); end = -1 }
        s.col = (0..group.size).first { c -> group.none { it.col == c && it.to > s.from } }
        group += s; end = maxOf(end, s.to)
    }
    close()
    return l
}

/**
 * 一天：左邊一條是作息，右邊是行程。點空白的地方，就在那個時間加一件；按住一件往上往下拖，就改時間（十五分鐘一格）。
 */
@Composable
internal fun DayBoard(
    day: LocalDate, list: List<CalendarEventEntity>, bands: List<Rhythm.Block>, onBand: (Rhythm.Block) -> Unit, pets: Map<String, String>, onShift: (Long) -> Unit, onNew: (String) -> Unit,
    onMove: (CalendarEventEntity, String, String) -> Unit, onEdit: (CalendarEventEntity) -> Unit,
) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val slots = remember(list) { layout(list.filter { it.time.isNotBlank() && !it.allDay }) }
    // 整天的事太多，先露三件，免得時間表被擠到底下
    val whole = list.filter { it.time.isBlank() || it.allDay }; var spread by rememberSaveable(day) { mutableStateOf(false) }; val allDay = if (spread || whole.size <= 4) whole else whole.take(3)
    val now = LocalTime.now().let { it.hour * 60 + it.minute }.takeIf { day == TimeUtil.today() }
    // 半夜沒有事的時候先收起來，點一下就看得到 0 點開始的整天
    var early by rememberSaveable { mutableStateOf(false) }
    val from = if (early) 0 else minOf(7, slots.minOfOrNull { it.from / 60 } ?: 7)
    val to = 24
    val px = with(LocalDensity.current) { HOUR.toPx() } / 60f
    val add by rememberUpdatedState(onNew)
    var swipe by remember { mutableFloatStateOf(0f) }; val shift by rememberUpdatedState(onShift)
    LifaCard(Modifier.pointerInput(Unit) { detectHorizontalDragGestures(onDragStart = { swipe = 0f }, onDragEnd = { if (kotlin.math.abs(swipe) > size.width * 0.2f) { SoundFx.play(Cue.PAGE, gain = 0.6f); shift(if (swipe < 0) 1 else -1) } }) { c, d -> c.consume(); swipe += d } }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircleButton("back", "前一天", { onShift(-1) }, background = p.surface2)
            Text("${day.monthValue} 月 ${day.dayOfMonth} 日・週${"一二三四五六日"[day.dayOfWeek.value - 1]}", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            IconCircleButton("chev", "後一天", { onShift(1) }, background = p.surface2)
        }
        allDay.forEach { e ->
            Column(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(20.dp)).background(p.mix(hexColor(e.colorHex), 0.3f)).clickable(role = Role.Button) { onEdit(e) }.padding(horizontal = 14.dp, vertical = 9.dp)) {
                Text(e.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                Hint(listOf("整天", pets[e.petId].orEmpty(), e.note).filter { it.isNotBlank() }.joinToString("・"))
            }
        }
        if (whole.size > 4) Text(if (spread) "收起來" else "還有 ${whole.size - 3} 件整天的事", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button) { spread = !spread }.padding(horizontal = 14.dp, vertical = 8.dp))
        if (from > 0 || early) Text(if (early) "收起半夜" else if (now != null && now < from * 60) "現在 ${hm(now)}，看 0 點到 $from 點" else "看 0 點到 $from 點", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(p.surface2).clickable(role = Role.Button) { early = !early }.padding(horizontal = 14.dp, vertical = 8.dp))
        BoxWithConstraints(
            Modifier.fillMaxWidth().padding(top = 8.dp).height(HOUR * (to - from) + 14.dp).pointerInput(from) {
                fun put(o: androidx.compose.ui.geometry.Offset) { Haptics.tick(ctx); SoundFx.play(Cue.HOLD); add(hm(((o.y / px / 15).toInt() * 15 + from * 60).coerceIn(0, 1425))) }
                detectTapGestures(onTap = ::put, onLongPress = ::put)
            },
        ) {
            val strip = if (bands.isEmpty()) 0.dp else 92.dp
            val left = 46.dp + strip
            val wide = maxWidth - left
            for (h in from..to) {
                Text(if (h == 24 || now != null && kotlin.math.abs(now - h * 60) < 18) "" else (if (HOUR > 72.dp) "%02d" else "%02d:00").format(h), style = MaterialTheme.typography.labelSmall, color = p.ink3, maxLines = 1, softWrap = false, modifier = Modifier.offset(y = HOUR * (h - from)).width(46.dp))
                Box(Modifier.offset(46.dp, HOUR * (h - from) + 7.dp).width(wide + strip).height(1.5.dp).background(p.line2))
            }
            // 作息：現在這一段會亮起來，做過的淡掉
            bands.filter { it.to > from * 60 }.forEach { b -> val a = maxOf(b.from, from * 60); val on = now != null && now in b.from until b.to; val c = hexColor(Agenda.tone(b.kind))
                Row(Modifier.offset(46.dp, HOUR * (a - from * 60) / 60 + 7.dp).width(strip - 4.dp).height(HOUR * (b.to - a) / 60 - 2.dp).clip(RoundedCornerShape(if (b.to - a < 25) 7.dp else 12.dp)).background(p.mix(c, if (on) 0.5f else if (now != null && b.to <= now) 0.12f else 0.26f)).clickable(role = Role.Button) { onBand(b) }.semantics { contentDescription = "${hm(b.from)} ${b.zh}" }.padding(horizontal = 7.dp), verticalAlignment = if (b.to - a >= 60) Alignment.Top else Alignment.CenterVertically) {
                    Text(Rhythm.short(b), style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, lineHeight = 14.sp), color = if (now != null && b.to <= now) p.ink3 else p.ink, maxLines = if (b.to - a >= 60) 2 else 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = if (b.to - a >= 60) 7.dp else 0.dp)) } }
            slots.forEach { s ->
                androidx.compose.runtime.key(s.e.id) {
                    var drag by remember(s.e.time) { mutableFloatStateOf(0f) }
                    var held by remember { mutableStateOf(false) }
                    var step by remember(s.e.time) { mutableIntStateOf(0) }
                    val lift by animateFloatAsState(if (held) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 500f), label = "lift")
                    val move by rememberUpdatedState(onMove)
                    val slot by rememberUpdatedState(s)
                    val at = s.from + step * 15
                    var grow by remember(s.e.endTime, s.e.time) { mutableIntStateOf(0) }; var pull by remember { mutableFloatStateOf(0f) }
                    val long = (s.to - s.from + grow * 15).coerceAtLeast(15)
                    Column(
                        Modifier.offset(left + 4.dp + (wide - 4.dp) / s.cols * s.col, HOUR * (s.from - from * 60) / 60 + 7.dp).width((wide - 4.dp) / s.cols - 3.dp).height(HOUR * long / 60 - 3.dp)
                            .zIndex(if (held) 5f else 1f)
                            .graphicsLayer { translationY = if (held) drag else step * 15 * px; val k = 1f + lift * 0.03f; scaleX = k; scaleY = k }
                            .shadow((lift * 10).dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(p.mix(hexColor(s.e.colorHex), if (held) 0.5f else 0.32f))
                            .clickable(role = Role.Button) { onEdit(s.e) }
                            .semantics { contentDescription = "${hm(at)} ${s.e.title}，按住可以改時間" }
                            .pointerInput(s.e.id, s.e.time) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { held = true; drag = 0f; step = 0; Haptics.tick(ctx); SoundFx.play(Cue.DRAG) },
                                    onDragCancel = { held = false; drag = 0f; step = 0 },
                                    onDragEnd = {
                                        held = false
                                        if (step != 0) { SoundFx.play(Cue.DROP); val f = slot.from + step * 15; move(slot.e, hm(f), if (slot.e.endTime.isBlank()) "" else hm((f + slot.to - slot.from).coerceAtMost(1439))) }
                                        drag = 0f
                                    },
                                ) { c, d ->
                                    c.consume()
                                    drag = (drag + d.y).coerceIn((from * 60 - slot.from) * px, (to * 60 - slot.to).coerceAtLeast(0) * px)
                                    val n = Math.round(drag / px / 15)
                                    if (n != step) { step = n; Haptics.tick(ctx); SoundFx.play(Cue.WHEEL_TICK, gain = 0.5f) }
                                }
                            }.padding(horizontal = 11.dp, vertical = 5.dp),
                    ) {
                        Text(if (held && long < 60) "${hm(at)}　${s.e.title}" else s.e.title, style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = if (long >= 60) 2 else 1, overflow = TextOverflow.Ellipsis)
                        // 不到一小時的格子放不下第二行，時間看左邊的刻度就好
                        if (long >= 60 || grow != 0) Text(hm(at) + (if (s.e.endTime.isNotBlank()) "－${hm((at + long).coerceAtMost(1439))}" else "") + pets[s.e.petId]?.let { "・$it" }.orEmpty(), style = MaterialTheme.typography.labelSmall, color = p.ink2, maxLines = 1)
                    }
                    // 底下的小把手：直接拉長或縮短
                    Box(Modifier.offset(left + 4.dp + (wide - 4.dp) / s.cols * s.col + (wide - 4.dp) / s.cols / 2 - 26.dp, HOUR * (s.from + long - from * 60) / 60 - 7.dp).zIndex(6f).width(52.dp).height(26.dp).semantics { contentDescription = "拉一下改結束時間" }.pointerInput(s.e.id, s.e.endTime, s.e.time) {
                        detectVerticalDragGestures(onDragStart = { pull = 0f; grow = 0; Haptics.tick(ctx) }, onDragCancel = { grow = 0 }, onDragEnd = { if (grow != 0) { SoundFx.play(Cue.DROP); move(slot.e, hm(slot.from), hm((slot.to + grow * 15).coerceIn(slot.from + 15, 1439))) } }) { c, d -> c.consume(); pull += d; val n = Math.round(pull / px / 15).coerceIn((15 - (slot.to - slot.from)) / 15, (to * 60 - slot.to) / 15); if (n != grow) { grow = n; Haptics.tick(ctx); SoundFx.play(Cue.WHEEL_TICK, gain = 0.4f) } }
                    }, contentAlignment = Alignment.Center) { Box(Modifier.width(26.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(p.ink.copy(alpha = 0.28f))) }
                }
            }
            if (now != null && now in from * 60..to * 60) Row(Modifier.offset(y = HOUR * (now - from * 60) / 60 + 2.dp).zIndex(3f), verticalAlignment = Alignment.CenterVertically) {
                Text(hm(now), style = MaterialTheme.typography.labelSmall, color = p.coral, modifier = Modifier.background(p.surface).width(42.dp))
                Box(Modifier.width(wide + strip + 4.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(p.coral))
            }
        }
        Spacer(Modifier.height(4.dp))
        Hint("點空白的地方就能加一件；按住一件事可以拖著改時間，拉底下的小把手改長短。", Modifier.padding(start = 4.dp))
        NookButton("新增這天的行程", { onNew("") }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "plus")
    }
}
