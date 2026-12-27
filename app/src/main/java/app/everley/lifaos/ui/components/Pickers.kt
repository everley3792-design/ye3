// File: app/src/main/java/app/everley/lifaos/ui/components/Pickers.kt
package app.everley.lifaos.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs

/** 日期、時間、數字共用的那張圓角卡：浮在中間，按外面就收起來。 */
@Composable
private fun PickCard(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    val p = LifaTheme.colors
    LaunchedEffect(Unit) { SoundFx.play(Cue.POP) }
    Dialog({ SoundFx.play(Cue.SHEET_DOWN); onClose() }, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.padding(horizontal = 20.dp).widthIn(max = 420.dp).fillMaxWidth().clip(RoundedCornerShape(38.dp)).background(p.paper).verticalScroll(rememberScrollState()).padding(18.dp)) {
            if (title.isNotBlank()) Text(title, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(start = 6.dp, bottom = 10.dp))
            content()
        }
    }
}

private val WEEK = listOf("一", "二", "三", "四", "五", "六", "日")

/** 選一天。點日期就選好了，不用再按確定；點月份可以換年、換月（生日、紀念日用）。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DatePick(initial: LocalDate, onClose: () -> Unit, title: String = "", max: LocalDate? = null, min: LocalDate? = null, onPick: (LocalDate) -> Unit) {
    val p = LifaTheme.colors
    val today = TimeUtil.today()
    var month by remember { mutableStateOf(initial.withDayOfMonth(1)) }
    var years by remember { mutableStateOf(false) }
    fun ok(d: LocalDate) = (max == null || d <= max) && (min == null || d >= min)
    fun take(d: LocalDate) { SoundFx.play(Cue.CHECK); onPick(d); onClose() }
    PickCard(title, onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircleButton("back", if (years) "前一年" else "上個月", { SoundFx.play(Cue.TURN); month = if (years) month.minusYears(1) else month.minusMonths(1) })
            Row(Modifier.weight(1f).padding(horizontal = 6.dp).clip(RoundedCornerShape(50)).clickable(role = Role.Button, onClickLabel = "換月份") { SoundFx.play(Cue.TURN); years = !years }.padding(vertical = 11.dp), horizontalArrangement = Arrangement.Center) {
                Text(if (years) "${month.year} 年" else "${month.year} 年 ${month.monthValue} 月", style = MaterialTheme.typography.titleLarge, color = p.ink)
            }
            IconCircleButton("chev", if (years) "下一年" else "下個月", { SoundFx.play(Cue.TURN); month = if (years) month.plusYears(1) else month.plusMonths(1) })
        }
        if (years) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center) {
                listOf(-10L to "早十年", 10L to "晚十年").forEach { (n, w) -> PillToggle(w, false, { month = month.plusYears(n) }); Spacer(Modifier.width(8.dp)) }
            }
            (1..12).chunked(3).forEach { r ->
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    r.forEach { m -> RoundKey("$m 月", Modifier.weight(1f), small = true, on = m == month.monthValue) { SoundFx.play(Cue.TAP); month = month.withMonth(m); years = false } }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp)) { WEEK.forEach { Text(it, style = MaterialTheme.typography.labelMedium, color = p.ink3, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) } }
            val lead = month.dayOfWeek.value - 1
            val cells = (0 until lead).map { null } + (1..month.lengthOfMonth()).map { month.withDayOfMonth(it) }
            cells.chunked(7).forEach { w ->
                Row(Modifier.fillMaxWidth()) {
                    (w + List(7 - w.size) { null }).forEach { d ->
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).padding(2.dp).then(
                                if (d == null) Modifier else Modifier.clip(CircleShape).background(when { d == initial -> p.star; d == today -> p.mix(p.leaf, 0.24f); else -> Color.Transparent })
                                    .clickable(enabled = ok(d), role = Role.Button) { take(d) }.semantics { contentDescription = "${d.monthValue} 月 ${d.dayOfMonth} 日"; selected = d == initial },
                            ),
                            contentAlignment = Alignment.Center,
                        ) { if (d != null) Text("${d.dayOfMonth}", style = MaterialTheme.typography.titleMedium, color = if (d == initial) Color(0xFF4A3520) else if (ok(d)) p.ink else p.ink3.copy(alpha = 0.45f)) }
                    }
                }
            }
        }
        val quick = if (max != null && max <= today) listOf("今天" to today, "昨天" to today.minusDays(1), "前天" to today.minusDays(2))
        else listOf("今天" to today, "明天" to today.plusDays(1), "這週末" to today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY)), "下週一" to today.with(TemporalAdjusters.next(DayOfWeek.MONDAY)))
        FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            quick.filter { ok(it.second) }.forEach { (n, d) -> PillToggle(n, d == initial, { take(d) }) }
        }
    }
}

/** 選時間：兩個滾輪，上下滑；常用的幾個點一下就好。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimePick(initial: LocalTime, onClose: () -> Unit, title: String = "", onPick: (LocalTime) -> Unit) {
    val p = LifaTheme.colors
    var h by remember { mutableIntStateOf(initial.hour) }
    var m by remember { mutableIntStateOf(initial.minute) }
    PickCard(title, onClose) {
        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(29.dp)).background(p.mix(p.star, 0.4f)))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Wheel(24, h, "幾點", Modifier.weight(1f)) { h = it }
                Text(":", style = MaterialTheme.typography.displaySmall, color = p.ink)
                Wheel(60, m, "幾分", Modifier.weight(1f)) { m = it }
            }
        }
        Text(dayPart(h), style = MaterialTheme.typography.labelLarge, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
        FlowRow(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("早上八點" to 8, "中午" to 12, "下午三點" to 15, "晚上八點" to 20, "睡前" to 22).forEach { (n, x) -> PillToggle(n, h == x && m == 0, { h = x; m = 0 }) }
            listOf(0, 15, 30, 45).forEach { x -> PillToggle(":%02d".format(x), false, { m = x }) }
        }
        NookButton("就 %02d:%02d".format(h, m), { SoundFx.play(Cue.CHECK); onPick(LocalTime.of(h, m)); onClose() }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "check", big = true)
    }
}

private fun dayPart(h: Int): String = when (h) { in 0..4 -> "凌晨"; in 5..10 -> "早上"; in 11..12 -> "中午"; in 13..17 -> "下午"; else -> "晚上" }

/** 一個會停在格子上的滾輪：頭尾接在一起，轉一格就「喀」一下。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Wheel(count: Int, value: Int, label: String, modifier: Modifier = Modifier, text: (Int) -> String = { "%02d".format(it) }, onChange: (Int) -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val turns = 200
    val start = remember { count * (turns / 2) + value }
    val state = rememberLazyListState(start)
    val co = rememberCoroutineScope()
    val now by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    val center by remember { derivedStateOf {
        val l = state.layoutInfo
        val mid = (l.viewportStartOffset + l.viewportEndOffset) / 2
        l.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - mid) }?.index ?: start
    } }
    LaunchedEffect(state) {
        var first = true
        snapshotFlow { center }.collect { i -> if (!first && state.isScrollInProgress) { SoundFx.play(Cue.WHEEL_TICK, gain = 0.5f); Haptics.tick(ctx) }; first = false; if (state.isScrollInProgress && i % count != now) change(i % count) }
    }
    // 外面改了數字（點了常用的），就轉最近的那一邊過去
    LaunchedEffect(value) {
        if (!state.isScrollInProgress && center % count != value) {
            var by = value - center % count
            if (by > count / 2) by -= count else if (by < -count / 2) by += count
            state.animateScrollToItem((state.firstVisibleItemIndex + by).coerceAtLeast(0))
        }
    }
    LazyColumn(
        state = state, flingBehavior = rememberSnapFlingBehavior(state), contentPadding = PaddingValues(vertical = 58.dp),
        modifier = modifier.height(174.dp).semantics { contentDescription = "$label ${text(value)}"; setProgress { v -> change(v.toInt().coerceIn(0, count - 1)); true } },
    ) {
        items(count * turns) { i ->
            Box(
                Modifier.fillMaxWidth().height(58.dp).graphicsLayer {
                    val l = state.layoutInfo
                    val it0 = l.visibleItemsInfo.firstOrNull { it.index == i }
                    val far = if (it0 == null) 1f else (abs(it0.offset + it0.size / 2f - (l.viewportStartOffset + l.viewportEndOffset) / 2f) / 58.dp.toPx()).coerceIn(0f, 1.4f)
                    alpha = 1f - far * 0.6f; val k = 1f - far * 0.26f; scaleX = k; scaleY = k
                }.clip(CircleShape).clickable { co.launch { state.animateScrollToItem((state.firstVisibleItemIndex + i - center).coerceAtLeast(0)) }; change(i % count) }.clearAndSetSemantics { },
                contentAlignment = Alignment.Center,
            ) { Text(text(i % count), style = MaterialTheme.typography.displaySmall, color = p.ink) }
        }
    }
}

/** 圓圓的數字鍵。 */
@Composable
fun RoundKey(k: String, modifier: Modifier, small: Boolean = false, on: Boolean = false, bg: Color? = null, tall: Int = 56, onClick: () -> Unit) {
    val p = LifaTheme.colors
    Box(
        modifier.height(tall.dp).clip(RoundedCornerShape(22.dp)).background(if (on) p.mix(p.star, 0.5f) else if (k == "⌫" || k == "+") p.mix(p.wood, 0.2f) else bg ?: if (small) p.cream2 else p.surface)
            .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = when (k) { "⌫" -> "刪一格"; "+" -> "加"; else -> k }; selected = on },
        contentAlignment = Alignment.Center,
    ) { Text(k, style = if (small) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall, color = p.ink) }
}

/** 數字盤：第一下打的數字會換掉原本的，不用先刪。 */
@Composable
fun NumberPick(title: String, initial: Double, decimals: Int, min: Double, max: Double, onClose: () -> Unit, onPick: (Double) -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    fun show(v: Double) = if (decimals == 0 || v % 1.0 == 0.0) v.toLong().toString() else "%.${decimals}f".format(v).trimEnd('0')
    var text by remember { mutableStateOf(show(initial)) }
    var fresh by remember { mutableStateOf(true) }
    val n = text.toDoubleOrNull() ?: 0.0
    val fits = n in min..max
    fun key(k: String) {
        SoundFx.play(if (k == "⌫") Cue.UNCHECK else Cue.TYPE); Haptics.tick(ctx)
        text = when (k) {
            "⌫" -> if (fresh) "" else text.dropLast(1)
            "." -> if ('.' in text && !fresh) text else (if (fresh || text.isEmpty()) "0" else text) + "."
            else -> { val b = if (fresh || text == "0") "" else text; if (b.length >= 10 || '.' in b && b.substringAfter('.').length >= decimals) text else b + k }
        }
        fresh = false
    }
    PickCard(title, onClose) {
        Text(text.ifBlank { "0" }, style = MaterialTheme.typography.displayMedium, color = if (fresh) p.ink3 else if (fits) p.ink else p.coral, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp))
        if (!fits) Text(if (n < min) "最少 ${show(min)}" else "最多 ${show(max)}", style = MaterialTheme.typography.labelLarge, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf(if (decimals > 0) "." else "00", "0", "⌫")).forEach { r ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { r.forEach { k -> RoundKey(k, Modifier.weight(1f)) { if (k == "00") { if (text.isNotEmpty() && text != "0" && !fresh) { key("0"); key("0") } } else key(k) } } }
            }
        }
        NookButton("好了", { SoundFx.play(Cue.CHECK); onPick(n.coerceIn(min, max)); onClose() }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "check", big = true)
    }
}

/** 有範圍的滑桿：用同一顆胖胖的圓鈕。[step] 是一格多少，0 就是連續的。 */
@Composable
fun RoundSlider(value: Float, onChange: (Float) -> Unit, range: ClosedFloatingPointRange<Float>, color: Color, label: String, modifier: Modifier = Modifier, step: Float = 0f, sound: Boolean = true, onDone: () -> Unit = {}) {
    val span = range.endInclusive - range.start
    LifaSlider(
        (value - range.start) / span,
        { x ->
            val raw = range.start + x * span
            val v = if (step > 0f) (Math.round(raw / step) * step).coerceIn(range.start, range.endInclusive) else raw
            if (v != value) { if (sound) SoundFx.slide(x); onChange(v) }
        },
        color, label, modifier, onDone,
    )
}
