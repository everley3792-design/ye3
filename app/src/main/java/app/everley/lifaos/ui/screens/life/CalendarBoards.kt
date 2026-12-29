// File: app/src/main/java/app/everley/lifaos/ui/screens/life/CalendarBoards.kt
package app.everley.lifaos.ui.screens.life

import androidx.compose.foundation.combinedClickable
import app.everley.lifaos.ui.screens.daily.recs
import androidx.compose.foundation.gestures.detectTapGestures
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
import app.everley.lifaos.ui.i18n.contentDescription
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.util.PhoneEvent
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** 月曆上的一條：同一件事跨幾天就畫成一條長的 */
/** 月曆的樣子：預設用色點（一格不擠），想看標題再切換 */
/** 上次停在日、週還是月；第一次打開是今天 */
internal fun calView(c: android.content.Context): String = c.getSharedPreferences("lifa_cal", 0).getString("view_v2", null) ?: "agenda"
internal fun calView(c: android.content.Context, v: String) = c.getSharedPreferences("lifa_cal", 0).edit().putString("view_v2", v).apply()
internal fun calDots(c: android.content.Context) = c.getSharedPreferences("lifa_cal", 0).getBoolean("dots", true)
internal fun calLook(c: android.content.Context, dots: Boolean) = c.getSharedPreferences("lifa_cal", 0).edit().putBoolean("dots", dots).apply()

internal class Bar(val e: CalendarEventEntity?, val title: String, val color: String, val row: Int, val from: Int, val to: Int, val lane: Int, val starts: Boolean, val ends: Boolean, val done: Boolean)

/** 把一個月的事排成一週一週的長條，跨天的排在上面 */
internal fun monthBars(first: LocalDate, events: List<CalendarEventEntity>, phone: Map<LocalDate, List<PhoneEvent>>): Triple<LocalDate, List<Bar>, IntArray> {
    val start = first.minusDays((first.dayOfWeek.value - 1).toLong()); val out = ArrayList<Bar>(); val more = IntArray(42)
    for (w in 0 until 6) {
        val lanes = ArrayList<BooleanArray>()
        class Seg(val e: CalendarEventEntity?, val t: String, val c: String, val a: Int, val b: Int, val s: Boolean, val f: Boolean, val key: String, val done: Boolean)
        val segs = ArrayList<Seg>()
        events.forEach { e -> var i = 0; val span = GameMath.span(e); while (i < 7) { val d = start.plusDays(w * 7L + i); if (GameMath.isDueOn(e, d)) { var j = i; if (span > 0) { val o = GameMath.startOf(e, d) ?: d; val last = o.plusDays(span); while (j < 6 && start.plusDays(w * 7L + j + 1) <= last) j++; segs += Seg(e, e.title, e.colorHex, i, j, o == d, start.plusDays(w * 7L + j) == last, e.time, false) } else segs += Seg(e, e.title, e.colorHex, i, i, true, true, e.time.ifBlank { "00" }, e.lastDoneDate == d.toString()); i = j + 1 } else i++ } }
        for (i in 0..6) phone[start.plusDays(w * 7L + i)].orEmpty().forEach { segs += Seg(null, it.title, it.colorHex, i, i, true, true, "zz", false) }
        segs.sortedWith(compareBy({ it.a - it.b }, { it.key })).forEach { s ->
            var l = lanes.indexOfFirst { r -> (s.a..s.b).none { r[it] } }; if (l < 0) { lanes += BooleanArray(7); l = lanes.size - 1 }; for (k in s.a..s.b) lanes[l][k] = true
            if (l < 3) out += Bar(s.e, s.t, s.c, w, s.a, s.b, l, s.s, s.f, s.done) else for (k in s.a..s.b) more[w * 7 + k]++
        }
    }
    return Triple(start, out, more)
}

/**
 * 月：左右滑換月，按住一件事拖到別天，按住空白的地方拖過幾天就圈出一段。
 */
@Composable
internal fun MonthBoard(dots: Boolean, month: LocalDate, day: LocalDate, events: List<CalendarEventEntity>, phone: Map<LocalDate, List<PhoneEvent>>, stickers: Map<String, String>, note: @Composable (LocalDate) -> Pair<String, Boolean>, onMonth: (LocalDate) -> Unit, onDay: (LocalDate) -> Unit, onOpen: (LocalDate) -> Unit, onMove: (CalendarEventEntity, LocalDate, LocalDate) -> Unit, onRange: (LocalDate, LocalDate) -> Unit, onEdit: (CalendarEventEntity) -> Unit) {
    val p = LifaTheme.colors; val base = remember { TimeUtil.today().withDayOfMonth(1) }; val mid = 600
    val pager = rememberPagerState(mid + ChronoUnit.MONTHS.between(base, month).toInt()) { 1200 }; val co = rememberCoroutineScope(); val shown = base.plusMonths((pager.currentPage - mid).toLong()); var lock by remember { mutableStateOf(false) }
    LaunchedEffect(pager.settledPage) { val m = base.plusMonths((pager.settledPage - mid).toLong()); if (m != month) { SoundFx.play(Cue.PAGE, gain = 0.6f); onMonth(m) } }
    LaunchedEffect(month) { val to = mid + ChronoUnit.MONTHS.between(base, month).toInt(); if (to != pager.currentPage && !pager.isScrollInProgress) { if (kotlin.math.abs(to - pager.currentPage) < 3) pager.animateScrollToPage(to) else pager.scrollToPage(to) } }
    LifaCard(padding = PaddingValues(10.dp)) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconCircleButton("back", "上個月", { co.launch { pager.animateScrollToPage(pager.currentPage - 1) } }, size = 44.dp, background = p.surface2)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Text("${shown.year} 年 ${shown.monthValue} 月", style = MaterialTheme.typography.titleLarge, color = p.ink); if (shown != base) Text("回到今天", style = MaterialTheme.typography.labelMedium, color = p.inkOf(p.mint), modifier = Modifier.clip(CircleShape).clickable { onDay(TimeUtil.today()); onMonth(base) }.padding(horizontal = 10.dp, vertical = 3.dp)) }
            IconCircleButton("chev", "下個月", { co.launch { pager.animateScrollToPage(pager.currentPage + 1) } }, size = 44.dp, background = p.surface2)
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) { "一二三四五六日".forEachIndexed { i, c -> Text("$c", style = MaterialTheme.typography.labelMedium, color = if (i > 4) p.inkOf(p.coral) else p.ink3, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) } }
        HorizontalPager(pager, Modifier.fillMaxWidth(), userScrollEnabled = !lock, beyondViewportPageCount = 1, verticalAlignment = Alignment.Top) { pg ->
            val m = base.plusMonths((pg - mid).toLong()); MonthPage(dots, m, day, events, phone, stickers, note, { lock = it }, onDay, onOpen, onMove, onRange, onEdit)
        }
    }
}

@Composable
private fun MonthPage(dots: Boolean, m: LocalDate, day: LocalDate, events: List<CalendarEventEntity>, phone: Map<LocalDate, List<PhoneEvent>>, stickers: Map<String, String>, note: @Composable (LocalDate) -> Pair<String, Boolean>, onLock: (Boolean) -> Unit, onDay: (LocalDate) -> Unit, onOpen: (LocalDate) -> Unit, onMove: (CalendarEventEntity, LocalDate, LocalDate) -> Unit, onRange: (LocalDate, LocalDate) -> Unit, onEdit: (CalendarEventEntity) -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val today = TimeUtil.today(); val (start, bars, more) = remember(m, events, phone) { monthBars(m, events, phone) }
    val rows = if (start.plusDays(35).monthValue != m.monthValue) (if (start.plusDays(28).monthValue != m.monthValue) 4 else 5) else 6
    val rh = if (dots) 60.dp else 82.dp; val head = if (dots) 25.dp else 27.dp; val lane = if (dots) 14.dp else 16.dp; val den = LocalDensity.current
    var held by remember { mutableStateOf<Bar?>(null) }; var at by remember { mutableStateOf(Offset.Zero) }; var a by remember { mutableIntStateOf(-1) }; var b by remember { mutableIntStateOf(-1) }
    val now by rememberUpdatedState(bars); val move by rememberUpdatedState(onMove); val range by rememberUpdatedState(onRange); val pick by rememberUpdatedState(onDay); val see by rememberUpdatedState(onOpen); val sel by rememberUpdatedState(day)
    BoxWithConstraints(Modifier.fillMaxWidth().height(rh * rows).padding(top = 2.dp).pointerInput(m, rows, dots) {
        val cw = size.width / 7f; val r = rh.toPx(); fun cell(o: Offset) = (o.y / r).toInt().coerceIn(0, rows - 1) * 7 + (o.x / cw).toInt().coerceIn(0, 6)
        fun hit(o: Offset): Bar? { val c = cell(o); val y = o.y - (c / 7) * r - head.toPx(); if (y < -4f) return null; val l = (y / lane.toPx()).toInt(); return now.firstOrNull { it.e != null && it.row == c / 7 && it.lane == l && c % 7 in it.from..it.to } }
        detectTapGestures(onTap = { o -> val d = start.plusDays(cell(o).toLong()); if (d == sel) { SoundFx.play(Cue.OPEN, gain = 0.6f); see(d) } else { SoundFx.play(Cue.PICK, gain = 0.7f); pick(d) } })
    }.pointerInput(m, rows, dots) {
        val cw = size.width / 7f; val r = rh.toPx(); fun cell(o: Offset) = (o.y / r).toInt().coerceIn(0, rows - 1) * 7 + (o.x / cw).toInt().coerceIn(0, 6)
        fun hit(o: Offset): Bar? { val c = cell(o); val y = o.y - (c / 7) * r - head.toPx(); if (y < -4f) return null; val l = (y / lane.toPx()).toInt(); if (dots) return now.filter { it.e != null && it.row == c / 7 && c % 7 in it.from..it.to }.minByOrNull { it.lane }; return now.firstOrNull { it.e != null && it.row == c / 7 && it.lane == l && c % 7 in it.from..it.to } }
        var off = 0
        fun drop() { val h = held; if (h != null) { val s = h.row * 7 + h.from; val to = cell(at) - off; if (to != s) { SoundFx.play(Cue.DROP); Haptics.tap(ctx); val old = start.plusDays(s.toLong()); move(h.e!!, old, start.plusDays(to.toLong())) } } else if (a >= 0) { SoundFx.play(Cue.DROP); range(start.plusDays(minOf(a, b).toLong()), start.plusDays(maxOf(a, b).toLong())) }; held = null; a = -1; b = -1; onLock(false) }
        detectDragGesturesAfterLongPress(onDragStart = { o -> onLock(true); at = o; Haptics.tap(ctx); val h = hit(o); held = h; if (h != null) { off = cell(o) - (h.row * 7 + h.from); SoundFx.play(Cue.DRAG) } else { a = cell(o); b = a; SoundFx.play(Cue.HOLD) } }, onDragEnd = { drop() }, onDragCancel = { held = null; a = -1; b = -1; onLock(false) }) { c, d -> c.consume(); val before = cell(at); at += d; if (cell(at) != before) { Haptics.tick(ctx); if (a >= 0) b = cell(at) } }
    }.semantics { contentDescription = "${m.monthValue} 月的月曆，按住一件事可以拖到別天" }) {
        val cw = maxWidth / 7; val over = if (held != null) with(den) { (at.y / rh.toPx()).toInt().coerceIn(0, rows - 1) * 7 + (at.x / cw.toPx()).toInt().coerceIn(0, 6) } else -1
        for (i in 0 until rows * 7) { val d = start.plusDays(i.toLong()); val out = d.monthValue != m.monthValue; val st = stickerOf(stickers[d.toString()].orEmpty()); val (tiny, hol) = note(d); val inR = a >= 0 && i in minOf(a, b)..maxOf(a, b)
            Box(Modifier.offset(cw * (i % 7), rh * (i / 7)).size(cw, rh).padding(1.5.dp).clip(RoundedCornerShape(14.dp)).background(if (inR) p.mix(p.star, 0.45f) else if (i == over) p.mix(p.mint, 0.35f) else if (d == today) p.tint(p.mint) else if (st != null) p.tint(hexColor(st[3]), 0.28f) else Color.Transparent).then(if (d == day && !out) Modifier.border(2.dp, p.sel2, RoundedCornerShape(14.dp)) else Modifier)) {
                Row(Modifier.fillMaxWidth().padding(start = 5.dp, end = 3.dp, top = 3.dp).graphicsLayer { alpha = if (out) 0.35f else 1f }, verticalAlignment = Alignment.CenterVertically) { Text("${d.dayOfMonth}", fontFamily = Fredoka, fontSize = 15.sp, color = if (hol || d.dayOfWeek.value == 7) p.inkOf(p.coral) else p.ink); Text(tiny, fontSize = 11.sp, color = if (hol) p.inkOf(p.coral) else p.ink3, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f).padding(start = 2.dp)); if (st != null) LifaIcon(st[2], st[1], size = 13.dp, tint = p.ink2) }
                if (more[i] > 0 && !dots) Text("+${more[i]}", fontSize = 11.sp, color = p.ink3, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 5.dp))
            } }
        if (dots) for (i in 0 until rows * 7) { val c = i % 7; val l = bars.filter { it.row == i / 7 && c in it.from..it.to }; if (l.isEmpty()) continue; val out = start.plusDays(i.toLong()).monthValue != m.monthValue
            Row(Modifier.offset(cw * c, rh * (i / 7) + head + 4.dp).width(cw).graphicsLayer { alpha = if (out) 0.35f else 1f }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                l.take(3).forEach { x -> val on = held?.e != null && held?.e?.id == x.e?.id; Box(Modifier.padding(horizontal = 1.5.dp).size(if (x.from != x.to) 12.dp else 8.dp, 8.dp).graphicsLayer { alpha = if (on) 0.3f else if (x.done) 0.45f else 1f }.clip(CircleShape).background(p.mix(hexColor(x.color), 0.9f))) }
                val n = l.size - 3 + more[i]; if (n > 0) Text("+$n", fontSize = 11.sp, lineHeight = 11.sp, color = p.ink2, modifier = Modifier.padding(start = 1.dp))
            } }
        else bars.forEach { x -> if (x.row < rows) { val on = held?.e != null && held?.e?.id == x.e?.id; Box(Modifier.offset(cw * x.from + if (x.starts) 3.dp else 0.dp, rh * x.row + head + lane * x.lane).width(cw * (x.to - x.from + 1) - (if (x.starts) 3.dp else 0.dp) - (if (x.ends) 3.dp else 0.dp)).height(lane - 2.dp).graphicsLayer { alpha = if (on) 0.3f else if (x.done) 0.5f else 1f }.clip(RoundedCornerShape(topStart = if (x.starts) 6.dp else 0.dp, bottomStart = if (x.starts) 6.dp else 0.dp, topEnd = if (x.ends) 6.dp else 0.dp, bottomEnd = if (x.ends) 6.dp else 0.dp)).background(p.mix(hexColor(x.color), if (x.e == null) 0.22f else 0.42f)).padding(horizontal = 4.dp), contentAlignment = Alignment.CenterStart) { Text(x.title, fontSize = 11.sp, lineHeight = 11.sp, color = p.ink, maxLines = 1, softWrap = false) } } }
        held?.let { x -> with(den) { Box(Modifier.offset { IntOffset((at.x - cw.toPx() * 0.7f).roundToInt(), (at.y - 46.dp.toPx()).roundToInt()) }.zIndex(9f).widthIn(min = cw * 1.4f).shadow(12.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(p.mix(hexColor(x.color), 0.55f)).padding(horizontal = 12.dp, vertical = 7.dp)) { Text(x.title, style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 1) } } }
    }
}

/** 週：七欄時間表。左右滑換週，按住一件事可以換到別天、別的時間。 */
@Composable
internal fun WeekBoardGrid(day: LocalDate, span: Int, events: List<CalendarEventEntity>, bands: Map<LocalDate, List<app.everley.lifaos.data.content.Rhythm.Block>>, onShift: (Long) -> Unit, onPick: (LocalDate) -> Unit, onNew: (LocalDate, String) -> Unit, onMove: (CalendarEventEntity, LocalDate, LocalDate, String, String) -> Unit, onEdit: (CalendarEventEntity) -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val start = if (span == 7) TimeUtil.weekStart(day) else day; val fs = if (span == 7) 11.sp else 13.sp; val lh = if (span == 7) 12.sp else 16.sp; val today = TimeUtil.today(); val hour = if (span == 7) 40.dp else 58.dp; val from = 7; val to = 24; val den = LocalDensity.current
    fun mins(s: String) = runCatching { java.time.LocalTime.parse(s.padStart(5, '0')) }.getOrNull()?.let { it.hour * 60 + it.minute }
    val days = (0 until span).map { start.plusDays(it.toLong()) }; val add by rememberUpdatedState(onNew); val all = remember(events, start, span) { days.map { d -> events.filter { GameMath.isDueOn(it, d) } } }
    var held by remember { mutableStateOf<Pair<CalendarEventEntity, Int>?>(null) }; var pos by remember { mutableStateOf(Offset.Zero) }; var grab by remember { mutableStateOf(Offset.Zero) }; val slide = remember { Animatable(0f) }; val co = rememberCoroutineScope(); val evs by rememberUpdatedState(all); val move by rememberUpdatedState(onMove); val shift by rememberUpdatedState(onShift)
    LifaCard(padding = PaddingValues(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", if (span == 7) "上一週" else "前三天", { onShift(-1) }, size = 44.dp, background = p.surface2); Text("${start.monthValue}/${start.dayOfMonth} － ${days.last().monthValue}/${days.last().dayOfMonth}", style = MaterialTheme.typography.titleMedium, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)); IconCircleButton("chev", if (span == 7) "下一週" else "後三天", { onShift(1) }, size = 44.dp, background = p.surface2) }
        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 6.dp).pointerInput(Unit) { var x = 0f; detectHorizontalDragGestures(onDragStart = { x = 0f }, onDragEnd = { if (kotlin.math.abs(x) > size.width * 0.2f) { SoundFx.play(Cue.PAGE, gain = 0.6f); shift(if (x < 0) 1 else -1) }; co.launch { slide.animateTo(0f, spring(0.7f, 400f)) } }) { c, d -> c.consume(); x += d; co.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { slide.snapTo((x * 0.35f)) } } }.graphicsLayer { translationX = slide.value }) {
            val left = 26.dp; val cw = (maxWidth - left) / span; val cpx = with(den) { cw.toPx() }; val hpx = with(den) { hour.toPx() }; val lpx = with(den) { left.toPx() }
            Column {
                Row { Spacer(Modifier.width(left)); days.forEach { d -> Column(Modifier.width(cw).clip(RoundedCornerShape(12.dp)).background(if (d == day) p.mix(p.star, 0.3f) else Color.Transparent).clickable(onClickLabel = "看這一天") { onPick(d) }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text("一二三四五六日"[d.dayOfWeek.value - 1].toString(), fontSize = 11.sp, color = p.ink3); Text("${d.dayOfMonth}", fontFamily = Fredoka, fontSize = 17.sp, color = if (d == today) p.inkOf(p.coral) else p.ink) } } }
                val whole = days.mapIndexed { i, _ -> all[i].filter { mins(it.time) == null || it.allDay } }; if (whole.any { it.isNotEmpty() }) Row(Modifier.padding(vertical = 4.dp)) { Spacer(Modifier.width(left)); whole.forEach { l -> Column(Modifier.width(cw).padding(horizontal = 1.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) { l.take(3).forEach { e -> Text(e.title, fontSize = fs, lineHeight = lh, color = p.ink, maxLines = 1, softWrap = false, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).background(p.mix(hexColor(e.colorHex), 0.4f)).clickable { onEdit(e) }.padding(horizontal = 3.dp, vertical = 2.dp)) }; if (l.size > 3) Text("+${l.size - 3}", fontSize = 11.sp, color = p.ink3) } } }
                Box(Modifier.fillMaxWidth().height(hour * (to - from)).pointerInput(start, span) { detectTapGestures { o -> if (o.x < lpx) return@detectTapGestures; val c = ((o.x - lpx) / cpx).toInt().coerceIn(0, span - 1); Haptics.tick(ctx); SoundFx.play(Cue.HOLD); add(days[c], hm(((o.y / hpx * 60 / 15).toInt() * 15 + from * 60).coerceAtMost(1425))) } }.pointerInput(start, span) {
                    fun find(o: Offset): Pair<CalendarEventEntity, Int>? { val c = ((o.x - lpx) / cpx).toInt(); if (c !in 0 until span || o.x < lpx) return null; val m = o.y / hpx * 60 + from * 60; return evs[c].lastOrNull { e -> val f = mins(e.time); f != null && !e.allDay && m >= f && m <= (mins(e.endTime)?.takeIf { it > f } ?: (f + 45)).coerceAtLeast(f + 30) }?.let { it to c } }
                    detectDragGesturesAfterLongPress(onDragStart = { o -> Haptics.tap(ctx); val h = find(o); held = h; pos = o; if (h != null) { SoundFx.play(Cue.DRAG); val f = mins(h.first.time)!!; grab = Offset(o.x - lpx - h.second * cpx, o.y - (f - from * 60) / 60f * hpx) } else { val c = ((o.x - lpx) / cpx).toInt().coerceIn(0, span - 1); SoundFx.play(Cue.HOLD); onNew(days[c], hm(((o.y / hpx * 60 / 15).toInt() * 15 + from * 60).coerceAtMost(1425))) } }, onDragCancel = { held = null }, onDragEnd = { held?.let { (e, c) -> val nc = ((pos.x - lpx) / cpx).toInt().coerceIn(0, span - 1); val f = mins(e.time)!!; val nf = (((pos.y - grab.y) / hpx * 60 / 15).roundToInt() * 15 + from * 60).coerceIn(0, 1425); if (nc != c || nf != f) { SoundFx.play(Cue.DROP); val end = mins(e.endTime)?.let { hm((nf + it - f).coerceAtMost(1439)) }.orEmpty(); move(e, days[c], days[nc], hm(nf), end) } }; held = null }) { ch, d -> if (held != null) { ch.consume(); val o = pos; pos += d; if (((o.x - lpx) / cpx).toInt() != ((pos.x - lpx) / cpx).toInt() || (o.y / hpx * 4).toInt() != (pos.y / hpx * 4).toInt()) Haptics.tick(ctx) } }
                }) {
                    for (h in from until to) { if (h % 2 == 0) Text("$h", fontSize = 11.sp, color = p.ink3, modifier = Modifier.offset(y = hour * (h - from) - 6.dp)); Box(Modifier.offset(left, hour * (h - from)).fillMaxWidth().height(1.dp).background(p.line2)) }
                    days.forEachIndexed { i, d -> if (d == today) Box(Modifier.offset(left + cw * i).width(cw).fillMaxHeight().background(p.mint.copy(alpha = 0.10f)))
                        bands[d].orEmpty().filter { it.to > from * 60 }.forEach { b -> val a = maxOf(b.from, from * 60); val c = hexColor(app.everley.lifaos.data.repository.Agenda.tone(b.kind))
                            Box(Modifier.offset(left + cw * i + 1.dp, hour * ((a - from * 60) / 60f)).size(cw - 2.dp, hour * ((b.to - a) / 60f) - 1.dp).clip(RoundedCornerShape(6.dp)).background(p.mix(c, 0.17f)).padding(horizontal = 3.dp, vertical = 1.dp)) { if (b.to - b.from >= 30) Text(app.everley.lifaos.data.content.Rhythm.short(b), fontSize = fs, lineHeight = lh, color = p.ink2, overflow = TextOverflow.Clip) } }
                        all[i].filter { mins(it.time) != null && !it.allDay }.forEach { e -> val f = mins(e.time)!!; val t = (mins(e.endTime)?.takeIf { it > f } ?: (f + 45)).coerceAtLeast(f + 30); val on = held?.first?.id == e.id
                            Box(Modifier.offset(left + cw * i + 1.dp, hour * ((f - from * 60) / 60f).coerceAtLeast(0f)).size(cw - 2.dp, hour * ((t - f) / 60f) - 1.dp).graphicsLayer { alpha = if (on) 0.3f else 1f }.clip(RoundedCornerShape(8.dp)).background(p.mix(hexColor(e.colorHex), 0.42f)).clickable { onEdit(e) }.padding(3.dp)) { Text(e.title, fontSize = fs, lineHeight = lh, color = p.ink, overflow = TextOverflow.Clip) } } }
                    held?.let { (e, _) -> Box(Modifier.offset { IntOffset((pos.x - grab.x).roundToInt(), (pos.y - grab.y).roundToInt()) }.zIndex(5f).width(cw).shadow(12.dp, RoundedCornerShape(8.dp)).clip(RoundedCornerShape(8.dp)).background(p.mix(hexColor(e.colorHex), 0.6f)).padding(4.dp)) { Text(hm((((pos.y - grab.y) / hpx * 60 / 15).roundToInt() * 15 + from * 60).coerceIn(0, 1425)) + "\n" + e.title, fontSize = 11.sp, lineHeight = 12.sp, color = p.ink, maxLines = 3) } }
                }
            }
        }
        Hint("點空白的地方就能加一件；按住一件事可以拖到別天；點日期看那一天。", Modifier.padding(top = 8.dp, start = 4.dp))
    }
}

/** 倒數：考試、旅行、截稿、生日……放在最上面，一眼看到還有幾天 */
@Composable
internal fun CountRow(vm: LifaViewModel, events: List<CalendarEventEntity>, onDay: (LocalDate) -> Unit) {
    val p = LifaTheme.colors; val l = vm.recs("countdown"); var edit by remember { mutableStateOf<RecordEntity?>(null) }; val today = TimeUtil.today()
    val items = l.mapNotNull { r -> (if (r.refId.isNotBlank()) events.firstOrNull { it.id == r.refId }?.let { GameMath.nextOccurrence(it, today) } else TimeUtil.dateOf(r.until))?.let { r to it } }.sortedBy { it.second }
    Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { (r, d) -> val n = TimeUtil.daysBetween(today, d); Column(Modifier.widthIn(min = 108.dp).clip(RoundedCornerShape(24.dp)).background(p.mix(hexColor(r.tag.ifBlank { "#F2B23A" }), 0.26f)).combinedClickable(onLongClickLabel = "改這個倒數", onLongClick = { edit = r }) { onDay(d) }.padding(horizontal = 16.dp, vertical = 12.dp)) { Text(r.title, style = MaterialTheme.typography.labelLarge, color = p.ink2, maxLines = 1); Row(verticalAlignment = Alignment.Bottom) { Text(if (n == 0L) "今天" else "${kotlin.math.abs(n)}", fontFamily = Fredoka, fontSize = 30.sp, color = p.ink); if (n != 0L) Text(if (n > 0) " 天" else " 天前", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(bottom = 5.dp)) }; Text("${d.monthValue}/${d.dayOfMonth}", style = MaterialTheme.typography.labelSmall, color = p.ink3) } }
        Column(Modifier.width(if (items.isEmpty()) 190.dp else 92.dp).heightIn(min = 92.dp).clip(RoundedCornerShape(24.dp)).background(p.surface.copy(alpha = 0.7f)).clickable(onClickLabel = "新增倒數") { edit = RecordEntity(TimeUtil.newId("cd"), "countdown", tag = "#F2B23A") }.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { LifaIcon("plus", null, size = 22.dp); Text(if (items.isEmpty()) "倒數一件期待的事" else "倒數", style = MaterialTheme.typography.labelLarge, color = p.ink2) }
    }
    edit?.let { r -> val new = l.none { it.id == r.id }; CrudSheet(if (new) "新增倒數" else "編輯倒數", listOf(FieldSpec.Text("t", "倒數什麼", required = true), FieldSpec.Date("d", "哪一天"), FieldSpec.ColorPick("c", "顏色")), mapOf("t" to r.title, "d" to r.until, "c" to r.tag), { edit = null }, { v -> if (v.str("d").isBlank()) "選一個日期" else { vm.save(r.copy(title = v.str("t").trim(), until = v.str("d"), tag = v.str("c").ifBlank { r.tag }), v.str("t").trim()); null } }, icon = "hourglass", isNew = new, onDelete = if (new) null else ({ vm.delete(r) })) }
}
