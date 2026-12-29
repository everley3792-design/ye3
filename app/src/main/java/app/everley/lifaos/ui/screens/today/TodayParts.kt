// File: app/src/main/java/app/everley/lifaos/ui/screens/today/TodayParts.kt
package app.everley.lifaos.ui.screens.today

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.data.repository.DayItem
import app.everley.lifaos.data.repository.DayKind
import app.everley.lifaos.data.repository.logSleep
import app.everley.lifaos.data.repository.moodNow
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.QuickItem
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.quickHold
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.home.QCheck
import app.everley.lifaos.ui.screens.home.SayBox
import app.everley.lifaos.ui.screens.safe.sealedNow
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 低電量的日子首頁只留這幾種。 */
private val MUST = setOf(DayKind.MED, DayKind.STOCK, DayKind.VISIT, DayKind.CHORES)

/** 目前畫面上的那一份：打了勾的先留在原地亮一下，再排到上面去。 */
class DayList(val rows: List<DayItem>, val ready: Boolean, val isDone: (DayItem) -> Boolean, val tick: (DayItem) -> Unit)

@Composable
fun rememberDay(vm: LifaViewModel): DayList {
    val raw by vm.day.collectAsStateWithLifecycle()
    val sealed = sealedNow(vm)
    // 安靜的時間不說霖蘅的事
    val items = remember(raw, sealed) { raw?.filter { !sealed || it.kind != DayKind.HER } }
    var shown by remember { mutableStateOf(items) }
    val flip = remember { mutableStateMapOf<String, Boolean>() }
    LaunchedEffect(items) { if (items == null) return@LaunchedEffect; if (flip.isNotEmpty()) delay(820); shown = items; flip.clear() }
    LaunchedEffect(flip.size) { if (flip.isNotEmpty()) { delay(3000); flip.clear() } }
    return DayList(shown.orEmpty(), shown != null, { flip[it.key] ?: it.done }) { i -> if (i.count.isBlank()) flip[i.key] = !(flip[i.key] ?: i.done); vm.tickDay(i) }
}

/** 首頁的「今天」：剛做完的一件、現在可以做的、等一下的，一張卡看完，直接在這裡打勾。 */
@Composable
fun TodayCard(scope: AppScope, low: Boolean = false) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val day = rememberDay(vm)
    var edit by remember { mutableStateOf("") }
    val privacy=sealedNow(vm);val locked=app.everley.lifaos.ui.navigation.LockBook.all(LocalContext.current);if(!app.everley.lifaos.ui.navigation.NavigationPolicy.previewAllowed("today",privacy,locked)){app.everley.lifaos.ui.screens.safe.SealedNote(vm,"今日紀錄已上鎖。");return};val visible=day.rows.filter{app.everley.lifaos.ui.navigation.NavigationPolicy.previewAllowed(it.route.ifBlank{"today"},privacy,locked)}
    val all=if(low)visible.filter{it.kind in MUST}else visible
    val open = all.filter { !it.done }
    val done = all.size - open.size
    if (low && open.isEmpty()) return
    if (edit.isNotBlank()) TodoEditor(vm, edit) { edit = "" }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 40.dp, topEnd = 36.dp, bottomEnd = 42.dp, bottomStart = 38.dp)).background(p.surface).then(if (LifaTheme.motion.enabled) Modifier.animateContentSize(spring(dampingRatio = 0.9f, stiffness = 420f)) else Modifier).padding(8.dp)) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).clickable(role = Role.Button) { SoundFx.play(Cue.OPEN); scope.open("today") }.padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("sun", null, size = 32.dp)
            Text(if (low) "只有這幾件要記得" else "今天", style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(start = 10.dp).weight(1f))
            Text(when { !day.ready -> ""; low -> ""; all.isEmpty() -> "今天空空的"; open.isEmpty() -> "$done 件都做完了"; done == 0 -> "有 ${open.size} 件"; else -> "做了 $done 件，還有 ${open.size} 件" }, style = MaterialTheme.typography.labelLarge, color = p.ink2)
            LifaIcon("chev", null, Modifier.padding(start = 5.dp), size = 14.dp, tint = p.ink3)
        }
        if (!day.ready) Spacer(Modifier.size(1.dp, 176.dp))
        val rows = if (low) open.take(4) else listOfNotNull(all.lastOrNull { it.done }) + open.take(5)
        rows.forEach { i -> key(i.key) { DayRow(i, day.isDone(i), i === open.firstOrNull(), { day.tick(i) }, { vm.laterDay(i) }) { if (i.kind == DayKind.TODO && i.route.isBlank()) edit = i.ref else scope.open(i.route) } } }
        if (day.ready && open.isEmpty() && !low) Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("teacup", null, size = 40.dp)
            Text("剩下的時間都是你的。", style = MaterialTheme.typography.titleMedium, color = p.ink2, modifier = Modifier.padding(start = 12.dp).weight(1f))
            NookButton("放一件", { SayBox.open() }, kind = ButtonKind.SOFT, icon = "plus", small = true)
        }
        if (open.size > 5 && !low) Text("還有 ${open.size - 5} 件在後面", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(start = 66.dp).clip(RoundedCornerShape(50)).clickable(role = Role.Button) { scope.open("today") }.padding(horizontal = 12.dp, vertical = 10.dp))
        FeelStrip(scope, Modifier.padding(top = 6.dp))
    }
}

/** 一列：什麼時候、是什麼、右邊打勾。往右滑是做好了，往左滑是改天。 */
@Composable
fun DayRow(i: DayItem, done: Boolean, now: Boolean, onTick: () -> Unit, onLater: () -> Unit, onOpen: () -> Unit) {
    val p = LifaTheme.colors
    val menu = buildList {
        if (i.tick && !done) add(QuickItem("做好了", "check", p.leaf, onTick))
        if (i.movable) add(QuickItem("改天", "leaf", p.ice, onLater))
        add(QuickItem("打開看", "eye", p.star, onOpen))
    }
    SwipeRow(if (i.tick && !done) onTick else null, if (i.movable && !done) onLater else null) {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = 60.dp).clip(RoundedCornerShape(30.dp)).background(if (now && !done) p.mix(p.star, if (p.isDark) 0.26f else 0.32f) else Color.Transparent).clickable(role = Role.Button, onClick = onOpen).quickHold(i.title, menu)
                .semantics { customActions = menu.map { m -> CustomAccessibilityAction(m.label) { m.action(); true } } }.padding(start = 13.dp, end = 7.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(i.at?.let { "%02d:%02d".format(it.hour, it.minute) } ?: if (now) "現在" else "", style = MaterialTheme.typography.labelMedium, color = if (done) p.ink3 else p.ink2, modifier = Modifier.width(45.dp), maxLines = 1)
            LifaIcon(i.icon, null, Modifier.graphicsLayer { alpha = if (done) 0.5f else 1f }, size = 31.dp)
            Column(Modifier.weight(1f).padding(start = 11.dp, end = 8.dp)) {
                Text(i.title, style = MaterialTheme.typography.titleMedium, color = if (done) p.ink3 else p.ink, textDecoration = if (done) TextDecoration.LineThrough else null, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (i.sub.isNotBlank() && !done) Text(i.sub, style = MaterialTheme.typography.labelMedium, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            when {
                done || i.act.isBlank() -> QCheck(done, i.count.substringBefore('/').takeIf { it != "0" }.orEmpty(), onTick)
                i.tick -> NookButton(i.act, onTick, kind = ButtonKind.LEAF, small = true)
                else -> NookButton(i.act, onOpen, kind = ButtonKind.SOFT, small = true)
            }
        }
    }
}

/** 左右滑：過了那條線手會震一下，放開才算數；沒過就自己彈回來。 */
@Composable
internal fun SwipeRow(onRight: (() -> Unit)?, onLeft: (() -> Unit)?, round: androidx.compose.ui.unit.Dp = 30.dp, content: @Composable () -> Unit) {
    if (onRight == null && onLeft == null) { content(); return }
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    val x = remember { Animatable(0f) }
    val far = with(LocalDensity.current) { 92.dp.toPx() }
    val side by remember { derivedStateOf { if (x.value > 1f) 1 else if (x.value < -1f) -1 else 0 } }
    val past by remember { derivedStateOf { kotlin.math.abs(x.value) > far } }
    LaunchedEffect(past) { if (past) { Haptics.stamp(ctx); SoundFx.play(Cue.STEP, gain = 0.6f) } }
    val right by rememberUpdatedState(onRight)
    val left by rememberUpdatedState(onLeft)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(round))) {
        if (side != 0) {
            val c = if (side > 0) p.leaf else p.ice
            Row(Modifier.matchParentSize().background(p.mix(c, if (past) 0.62f else 0.28f)).padding(horizontal = 20.dp), horizontalArrangement = if (side > 0) Arrangement.Start else Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                LifaIcon(if (side > 0) "check" else "leaf", null, size = 26.dp)
                Text(if (side > 0) "做好了" else "改天", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(start = 9.dp))
            }
        }
        Box(
            Modifier.graphicsLayer { translationX = x.value }.clip(RoundedCornerShape(round)).background(if (side != 0) p.surface else Color.Transparent).draggable(
                rememberDraggableState { dx -> co.launch { val to = x.value + dx; x.snapTo(if (to > 0 && right == null || to < 0 && left == null) 0f else to) } }, Orientation.Horizontal,
                onDragStopped = { v ->
                    val go = if (x.value > far || x.value > far * 0.4f && v > 1800f) right else if (x.value < -far || x.value < -far * 0.4f && v < -1800f) left else null
                    if (go != null) { x.animateTo(if (x.value > 0) far * 6 else -far * 6, tween(170)); go(); delay(420); x.snapTo(0f) } else x.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 500f))
                },
            ),
        ) { content() }
    }
}

// ───────────────────────────── 心情、電量、睡眠：一次問一件 ─────────────────────────────

/** 名稱、圖示、顏色、高度：和安全屋、週報用的是同一套。 */
val MOODS = listOf(listOf("鬱期", "cloud", "#8B9DF2", "1"), listOf("平穩", "leaf", "#56BA5A", "2"), listOf("輕躁", "sun", "#FFB84D", "3"), listOf("高張力", "bolt", "#F7A48B", "4"))

private class Ans(val icon: String, val label: String, val color: Color, val on: Boolean, val pick: () -> Unit)

/**
 * 一次只問一件，點一下就記好，再換下一件；三件都有了就收成三顆小膠囊，點哪顆就改哪顆。
 * 不想回答就放著，不會一直追。
 */
@Composable
fun FeelStrip(scope: AppScope, modifier: Modifier = Modifier) {
    val vm = scope.vm
    if(sealedNow(vm)){app.everley.lifaos.ui.screens.safe.SealedNote(vm,"心情與身體紀錄已上鎖。",modifier);return}
    val p = LifaTheme.colors
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val night = TimeUtil.nightDay()
    val journals = vm.rows("journals") { it.journalDao().observeAll() }
    val mood = journals.filter { it.mood.isNotBlank() && TimeUtil.nightOf(it.at) == night }.maxByOrNull { it.at }
    val sleep = vm.recs(Rec.SLEEP).firstOrNull { it.tag == night.toString() }
    val power = vm.recs(Rec.ENERGY).firstOrNull { it.tag == night.toString() || it.tag == TimeUtil.todayKey() }
    val hour = remember { java.time.LocalTime.now().hour }
    var again by rememberSaveable { mutableStateOf("") }
    val order = if (hour in 4..12) listOf("sleep", "mood", "power") else listOf("mood", "power", "sleep")
    val have = mapOf("sleep" to (sleep != null), "mood" to (mood != null), "power" to (power != null))
    // 剛按下去的先算數，畫面不用等資料庫
    var just by remember { mutableStateOf(setOf<String>()) }
    LaunchedEffect(have) { just = emptySet() }
    val ask = again.ifBlank { order.firstOrNull { have[it] != true && it !in just }.orEmpty() }
    fun said(k: String) { just = just + k; again = "" }

    if (ask.isBlank()) {
        Row(modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val m = MOODS.firstOrNull { it[0] == mood?.mood }
            FeelChip("heart", "心情", mood?.mood?.let { app.everley.lifaos.data.repository.moodName(it) } ?: "記好了", m?.let { hexColor(it[2]) } ?: p.sakura, Modifier.weight(1f)) { again = "mood" }
            FeelChip("battery", "電量", when (prefs.energy) { EnergyMode.LOW -> "低電量"; EnergyMode.STEADY -> "穩定"; EnergyMode.SURGE -> "高能" }, p.leaf, Modifier.weight(1f)) { again = "power" }
            FeelChip("sleep", "昨晚", sleep?.num?.let { hours(it) } ?: "記好了", p.indigo, Modifier.weight(1f)) { again = "sleep" }
        }
        return
    }
    val answers = when (ask) {
        "mood" -> MOODS.map { m -> Ans(m[1], app.everley.lifaos.data.repository.moodName(m[0]), hexColor(m[2]), mood?.mood == m[0] && again.isNotBlank()) { vm.exec { moodNow(m[0], m[3].toInt()) }; said("mood") } }
        "power" -> listOf(EnergyMode.LOW to "rain", EnergyMode.STEADY to "sun", EnergyMode.SURGE to "storm").map { (e, ic) -> Ans(ic, when (e) { EnergyMode.LOW -> "低電量"; EnergyMode.STEADY -> "穩定"; EnergyMode.SURGE -> "高能" }, when (e) { EnergyMode.LOW -> p.ice; EnergyMode.STEADY -> p.star; EnergyMode.SURGE -> p.indigo }, prefs.energy == e && again.isNotBlank()) { vm.setEnergy(e); said("power") } }
        else -> listOf(4.0, 5.5, 7.0, 8.0, 9.5).map { h -> Ans("", when (h) { 4.0 -> "不到 5"; 5.5 -> "5－6"; 7.0 -> "7"; 8.0 -> "8"; else -> "9 以上" }, p.indigo, false) { val q = sleep?.num2?.toInt() ?: 0; vm.exec { logSleep(night, h, q) }; said("sleep") } }
    }
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(p.mix(when (ask) { "mood" -> p.sakura; "power" -> p.leaf; else -> p.indigo }, if (p.isDark) 0.2f else 0.13f)).padding(start = 14.dp, end = 8.dp, top = 9.dp, bottom = 9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(when (ask) { "mood" -> "現在的心情？"; "power" -> "今天有多少電？"; else -> "昨晚睡了幾小時？" }, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
            if (again.isNotBlank()) LifaIcon("x", "不改了", Modifier.clip(CircleShape).clickable { again = "" }.padding(9.dp), size = 14.dp, tint = p.ink3)
        }
        Row(Modifier.fillMaxWidth().padding(top = 7.dp, end = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            answers.forEach { a ->
                Column(
                    Modifier.weight(1f).defaultMinSize(minHeight = 54.dp).clip(RoundedCornerShape(24.dp)).background(if (a.on) p.mix(a.color, 0.5f) else p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.PICK); a.pick() }.semantics { contentDescription = a.label }.padding(vertical = 7.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    if (a.icon.isNotBlank()) LifaIcon(a.icon, null, size = 27.dp)
                    Text(a.label, style = if (a.icon.isBlank()) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium, color = p.ink, maxLines = 1)
                }
            }
        }
    }
}

private fun hours(v: Double): String = if (v % 1.0 == 0.0) "${v.toInt()} 小時" else "%.1f 小時".format(v)

@Composable
private fun FeelChip(icon: String, label: String, value: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    val p = LifaTheme.colors
    Row(modifier.defaultMinSize(minHeight = 56.dp).clip(RoundedCornerShape(28.dp)).background(p.mix(color, if (p.isDark) 0.24f else 0.18f)).clickable(role = Role.Button, onClickLabel = "改一下", onClick = onClick).padding(start = 11.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        LifaIcon(icon, null, size = 28.dp)
        Column(Modifier.padding(start = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = p.ink2, maxLines = 1)
            Text(value, style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
