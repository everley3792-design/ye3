// File: app/src/main/java/app/everley/lifaos/ui/screens/today/TodayScreen.kt
package app.everley.lifaos.ui.screens.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.QuestStatus
import app.everley.lifaos.data.local.entity.QuestTier
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.repository.DayItem
import app.everley.lifaos.data.repository.DayKind
import app.everley.lifaos.data.repository.DayMath
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.planId
import app.everley.lifaos.data.repository.planTomorrow
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.rememberDraft
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.care.DayDoneStage
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rememberMinute
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.home.SayBox
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

/** 「今天」整頁：現在、晚一點、做好了、明天。早上看一眼就知道，晚上在這裡收尾。 */
@Composable
fun TodayScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val day = rememberDay(vm)
    val now = rememberMinute()
    var edit by remember { mutableStateOf("") }
    var close by rememberSaveable { mutableStateOf(scope.sub == "close") }
    var goneOpen by rememberSaveable { mutableStateOf(false) }
    var doneOpen by rememberSaveable { mutableStateOf(false) }
    val events = vm.rows("events") { it.calendarEventDao().observeAll() }
    val quests by vm.quests.collectAsStateWithLifecycle()
    val todos = vm.recs(Rec.TODO)
    val tomorrow = TimeUtil.nightDay().plusDays(1)
    val plan = vm.recs(Rec.PLAN).firstOrNull { it.id == planId(tomorrow) }
    var page by rememberSaveable { mutableStateOf(if (scope.sub == "page") TimeUtil.nightDay().toString() else "") }
    if (page.isNotBlank()) { DayPageScreen(vm, page) { page = "" }; return }
    if (edit.isNotBlank()) TodoEditor(vm, edit) { edit = "" }
    if (close) EveningSheet(scope, day.rows) { close = false }

    val open = day.rows.filter { !it.done }
    val done = day.rows.filter { it.done }
    fun late(i: DayItem) = i.at != null && DayMath.isLater(i.at, now.toLocalTime())
    fun openItem(i: DayItem) { if (i.kind == DayKind.TODO && i.route.isBlank()) edit = i.ref else { app.everley.lifaos.ui.navigation.TodayTrip.go(open.count { !it.done }); scope.open(i.route) } }
    app.everley.lifaos.ui.components.Thumb("放一件") { SayBox.open() }
    ScreenList {
        item(key = "now") { NowCard(scope) }
        item(key = "feel") { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(38.dp)).background(p.surface).padding(8.dp)) { FeelStrip(scope) } }
        val gone = open.filter { DayMath.past(it, now.toLocalTime()) }; val eve = now.hour < 18 && now.hour >= 5
        val sections = listOf("現在" to open.filter { !late(it) && it !in gone }, (if (eve) "接下來" else "晚一點") to open.filter { late(it) && !(eve && it.at!!.hour >= 18) }, "晚上" to if (eve) open.filter { late(it) && it.at!!.hour >= 18 } else emptyList())
        sections.forEach { (title, list) ->
            if (list.isNotEmpty()) {
                item(key = "h_$title") { SectionHeader("$title　${list.size}") }
                item(key = "l_$title") {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(38.dp)).background(p.surface).padding(8.dp)) {
                        list.forEach { i -> androidx.compose.runtime.key(i.key) { DayRow(i, day.isDone(i), i === open.firstOrNull(), { day.tick(i) }, { vm.laterDay(i) }) { openItem(i) } } }
                    }
                }
            }
        }
        if (gone.isNotEmpty()) item(key = "gone") {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(38.dp)).background(p.surface.copy(alpha = 0.7f)).padding(8.dp)) {
                ListRow("早一點的 ${gone.size} 件", subtitle = if (goneOpen) "想做就做，不做也沒關係" else gone.joinToString("、") { it.title }.take(26), icon = "sun", onClick = { goneOpen = !goneOpen; SoundFx.play(if (goneOpen) Cue.FOLD_OPEN else Cue.FOLD_CLOSE) }, trailing = { LifaIcon(if (goneOpen) "up" else "chev", null, size = 18.dp, tint = p.ink3) })
                if (goneOpen) gone.forEach { i -> androidx.compose.runtime.key(i.key) { DayRow(i, day.isDone(i), false, { day.tick(i) }, { vm.laterDay(i) }) { openItem(i) } } }
            }
        }
        if (day.ready && open.isEmpty()) item(key = "none") { EmptyState(if (done.isEmpty()) "今天沒有排事情，是自由的一天。" else "今天的都做完了，剩下的時間都是你的。", icon = if (done.isEmpty()) "sun" else "teacup", action = { NookButton("放一件", { SayBox.open() }, kind = ButtonKind.LEAF, icon = "plus") }) }
        item(key = "ends") { app.everley.lifaos.ui.screens.daily.LooseEnds(scope) }
        if (done.isNotEmpty()) {
            item(key = "h_done") { SectionHeader("做好了　${done.size}") { if (done.size > 3) NookButton(if (doneOpen) "收起來" else "全部", { doneOpen = !doneOpen }, kind = ButtonKind.GHOST, small = true) } }
            item(key = "l_done") {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(38.dp)).background(p.surface.copy(alpha = 0.7f)).padding(8.dp)) {
                    (if (doneOpen) done else done.takeLast(3)).forEach { i -> androidx.compose.runtime.key(i.key) { DayRow(i, day.isDone(i), false, { day.tick(i) }, {}) { openItem(i) } } }
                }
            }
        }
        if (now.hour >= 17 || now.hour < 5) item(key = "page") { ListRow("今日一頁", subtitle = "今天上了什麼、做了什麼、吃了什麼，已經自己排好了", icon = "scroll", onClick = { page = TimeUtil.nightDay().toString() }) }
        item(key = "close") { NookButton("收尾今天", { SoundFx.play(Cue.MOON); close = true }, Modifier.fillMaxWidth().padding(top = 6.dp), kind = ButtonKind.INDIGO, icon = "moon", big = true) }
        // 明天：行程、先放好的三件、順手的小事
        val ids = plan?.d("q").orEmpty().split(',').filter { it.isNotBlank() }
        val next = events.filter { GameMath.isDueOn(it, tomorrow) }.sortedBy { it.time.ifBlank { "99" } }.map { Triple(DayMath.eventIcon(it), it.title, it.time) } + ids.mapNotNull { id -> quests.firstOrNull { it.id == id } }.map { Triple("flag", it.title, "") } +
            todos.filter { it.state.isBlank() && it.d("day") == tomorrow.toString() }.map { Triple(it.tag.ifBlank { "check" }, it.title, it.d("time")) }
        item(key = "h_next") { SectionHeader("明天") }
        if (next.isEmpty()) item(key = "next_none") { Hint("還沒有放。晚上收尾的時候可以先挑三件，明天醒來就不用想。", Modifier.padding(horizontal = 8.dp)) }
        next.forEachIndexed { i, (ic, t, time) -> item(key = "nx_$i") { ListRow(t, subtitle = time, icon = ic) } }
    }
}

/** 改一件小事：字、哪一天、幾點。 */
@Composable
fun TodoEditor(vm: LifaViewModel, id: String, onClose: () -> Unit) {
    val list = vm.recs(Rec.TODO)
    val t = list.firstOrNull { it.id == id }
    if (t == null) { LaunchedEffect(list.isEmpty()) { if (list.isNotEmpty()) onClose() }; return }
    CrudSheet(
        "改這件小事", listOf(FieldSpec.Text("title", "要做什麼", required = true), FieldSpec.Date("day", "哪一天"), FieldSpec.Time("time", "幾點（可以空白）")),
        mapOf("title" to t.title, "day" to t.d("day"), "time" to t.d("time")), onDismiss = onClose, icon = t.tag.ifBlank { "check" }, isNew = false,
        onSave = { v -> vm.save(t.with("day" to v.str("day").ifBlank { TimeUtil.nightDay().toString() }, "time" to v.str("time")).copy(title = v.str("title").trim(), updatedAt = TimeUtil.nowIso()), v.str("title").trim()); null },
        onDelete = { vm.delete(t) },
    )
}

private class Pick(val id: String, val quest: Boolean, val icon: String, val title: String)

/** 晚上收尾：先看今天做了什麼，再挑明天的三件，最後關燈。跳過哪一段都可以。 */
@Composable
fun EveningSheet(scope: AppScope, rows: List<DayItem>, onClose: () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val quests by vm.quests.collectAsStateWithLifecycle()
    val locks by vm.locks.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val todos = vm.recs(Rec.TODO)
    val days = vm.rows("rec_daydone") { it.recordDao().observeKind(Rec.DAYDONE) }
    val night = TimeUtil.nightDay()
    val plan = vm.recs(Rec.PLAN).firstOrNull { it.id == planId(night.plusDays(1)) }
    var chosen by rememberSaveable { mutableStateOf(plan?.d("q").orEmpty().split(',').filter { it.isNotBlank() }) }
    var own by rememberDraft("day:tomorrow")
    var lamp by rememberSaveable { mutableStateOf(false) }
    if (lamp) { DayDoneStage(vm, days.any { it.tag == night.toString() }) { lamp = false; onClose() }; return }

    val done = rows.filter { it.done }
    val picks = remember(quests, locks, todos, prefs.energy) {
        val left = todos.filter { it.state.isBlank() && (DayMath.day(it)?.let { d -> !d.isAfter(night) && !d.isBefore(night.minusDays(DayMath.KEEP_DAYS)) } == true) }.map { Pick(it.id, false, it.tag.ifBlank { "check" }, it.title) }
        val open = quests.filter { it.status == QuestStatus.OPEN && !it.hidden && it.id !in locks }
        val kept = chosen.mapNotNull { id -> open.firstOrNull { it.id == id } }
        val some = GameMath.recommended(open.filter { it.tier == QuestTier.DAILY || it.tier == QuestTier.WEEKLY }, prefs.energy, 6)
        left + (kept + some).distinctBy { it.id }.map { Pick(it.id, true, "flag", it.title) }
    }
    fun finish() {
        val ids = chosen.filter { id -> picks.any { it.id == id } }
        vm.exec { planTomorrow(ids.filter { id -> picks.any { it.id == id && it.quest } }, ids.filter { id -> picks.any { it.id == id && !it.quest } }, own.split('\n')) }
        own = ""; lamp = true
    }
    TeaSheet(onClose) {
        Column(Modifier.heightIn(max = 470.dp).verticalScroll(rememberScrollState())) {
            Text(if (done.isEmpty()) "今天過完了" else "今天做了 ${done.size} 件", style = MaterialTheme.typography.headlineSmall, color = p.ink)
            if (done.isEmpty()) Hint("有把今天過完，這樣就夠了。", Modifier.padding(top = 4.dp)); NookButton("看今日一頁", { onClose(); scope.open("today/page") }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "scroll", small = true)
            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                done.take(8).forEach { i ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(24.dp).clip(CircleShape).background(p.leaf), contentAlignment = Alignment.Center) { LifaIcon("check", null, size = 12.dp, tint = androidx.compose.ui.graphics.Color.White) }
                        Text(i.title, style = MaterialTheme.typography.bodyLarge, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp))
                    }
                }
                if (done.size > 8) Hint("還有 ${done.size - 8} 件", Modifier.padding(start = 34.dp))
            }
            Text("明天先放哪幾件？", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 20.dp))
            Hint("最多三件。挑好了，明天醒來就不用想；不挑也可以。", Modifier.padding(bottom = 10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                picks.forEach { k ->
                    val on = k.id in chosen
                    Row(
                        Modifier.fillMaxWidth().defaultMinSize(minHeight = 54.dp).clip(RoundedCornerShape(27.dp)).background(if (on) p.mix(p.star, 0.42f) else p.surface).clickable(role = Role.Checkbox) {
                            chosen = if (on) chosen - k.id else (chosen + k.id).takeLast(DayMath.SLOTS); SoundFx.play(if (on) Cue.UNCHECK else Cue.PICK)
                        }.padding(horizontal = 15.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LifaIcon(k.icon, null, size = 27.dp); Spacer(Modifier.width(11.dp))
                        Text(k.title, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                        if (on) LifaIcon("check", "選了", size = 18.dp, tint = p.ink)
                    }
                }
                TeaField(own, { own = it }, "自己寫一件", Modifier.fillMaxWidth())
            }
        }
        NookButton("收好，晚安", { finish() }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.INDIGO, icon = "moon", big = true)
    }
}
