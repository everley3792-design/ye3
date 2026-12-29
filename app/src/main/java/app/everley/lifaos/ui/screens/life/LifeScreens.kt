// File: app/src/main/java/app/everley/lifaos/ui/screens/life/LifeScreens.kt
package app.everley.lifaos.ui.screens.life

import app.everley.lifaos.data.repository.dayLine
import app.everley.lifaos.data.repository.DayLine
import app.everley.lifaos.data.repository.petsMine
import app.everley.lifaos.data.repository.mineChores
import app.everley.lifaos.data.repository.Mine17
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.data.repository.classMove
import app.everley.lifaos.data.repository.real
import app.everley.lifaos.data.repository.Layer
import app.everley.lifaos.data.repository.Agenda
import app.everley.lifaos.data.content.CalendarPresentation as CP
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import app.everley.lifaos.ui.screens.common.minToHm
import app.everley.lifaos.ui.components.SegTabs
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.AffirmationEntity
import app.everley.lifaos.data.local.entity.AffirmationFolderEntity
import app.everley.lifaos.data.local.entity.CalendarEventEntity
import app.everley.lifaos.data.local.entity.PetEntity
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.PET_ACTS
import app.everley.lifaos.data.repository.markEventDone
import app.everley.lifaos.data.repository.questFromEvent
import app.everley.lifaos.data.repository.receiveAffirmation
import app.everley.lifaos.data.repository.setMoodSticker
import app.everley.lifaos.data.repository.togglePetCare
import app.everley.lifaos.data.repository.Ac
import app.everley.lifaos.data.repository.St
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.bool
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.growth.MonthGrid
import app.everley.lifaos.ui.screens.daily.petCards
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import app.everley.lifaos.widget.LifaWidgets
import java.time.LocalDate

/** 心情天氣貼紙：(id, 名稱, 圖示, 顏色) */
val MOOD_STICKERS = listOf(
    listOf("sunny", "晴朗", "sun", "#FFD66B"), listOf("cloudy", "多雲", "cloud", "#B9C7D3"), listOf("rainy", "下雨", "rain", "#7FCBEA"),
    listOf("rainbow", "彩虹", "rainbow", "#F7A48B"), listOf("storm", "暴風", "storm", "#8B9DF2"), listOf("moon", "安靜的夜", "moon", "#B8A7E8"),
)
/** 分類名稱 → 事件種類（決定圖示與照護獎勵） */
fun kindOfCategory(name: String): String = when {
    name.contains("毛孩") -> "pet"; name.contains("接案") || name.contains("委託") -> "commission"; name.contains("社交") -> "social"
    name.contains("月") -> "moon"; name.contains("照顧") || name.contains("身心") -> "care"; else -> "custom"
}
fun stickerOf(id: String): List<String>? = if (id.startsWith("stk:")) app.everley.lifaos.data.content.StickerBook.def(id.removePrefix("stk:"))?.let { listOf(id, it.word.ifBlank { "貼紙" }, id, it.color) } else MOOD_STICKERS.firstOrNull { it[0] == id }

private val EVENT_KINDS = listOf(Option("custom", "一般"), Option("pet", "毛孩"), Option("care", "照顧自己"), Option("commission", "委託"), Option("social", "社交"), Option("moon", "月相"))

// ───────────────────────────── 日曆 ─────────────────────────────

/** 日曆：照護提醒、重複事件與每天的心情天氣貼紙。 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun CalendarScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val own = vm.rows("events") { it.calendarEventDao().observeAll() }
    val stickers = vm.rows("moodStickers") { it.moodStickerDao().observeAll() }
    val pets = vm.rows("pets") { it.petDao().observeAll() }
    val templates = vm.rows("calTemplates") { it.calTemplateDao().observeAll() }
    val categories = vm.rows("calCategories") { it.calCategoryDao().observeAll() }
    var editCat by remember { mutableStateOf<app.everley.lifaos.data.local.entity.CalCategoryEntity?>(null) }
    var newCat by remember { mutableStateOf(false) }
    val initialDay=remember(scope.sub){runCatching{LocalDate.parse(scope.sub)}.getOrNull()?:TimeUtil.today()}
    var dateKey by rememberSaveable(scope.sub){mutableStateOf(initialDay.toString())}
    val day=runCatching{LocalDate.parse(dateKey)}.getOrDefault(initialDay)
    val month=day.withDayOfMonth(1)
    fun pick(d:LocalDate){dateKey=d.toString()}
    var editing by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    // 打一句就好；要寫詳細的再打開完整的表單，聽懂的部分先帶過去
    var draft by remember { mutableStateOf<CalendarEventEntity?>(null) }
    fun ask(at: String = "", atDay:LocalDate=day) = app.everley.lifaos.ui.screens.home.SayBox.open(app.everley.lifaos.ui.screens.home.SayAsk("event", atDay, runCatching { java.time.LocalTime.parse(at) }.getOrNull(), onMore = { s ->
        fun hm(t: java.time.LocalTime?) = t?.let { "%02d:%02d".format(it.hour, it.minute) }.orEmpty()
        draft = CalendarEventEntity(id = TimeUtil.newId("ev"), title = s.title, date = (s.date ?: atDay).toString(), time = hm(s.time), endTime = hm(s.end), repeatDays = s.repeat, kind = app.everley.lifaos.data.repository.saidEventKind(s.title), allDay = s.time == null)
    }))
    val stickerByDay = stickers.associateBy { it.id }
    // 一份時間表：自己記的行程，加上課、發售、截稿、繳費、回診
    val cx = androidx.compose.ui.platform.LocalContext.current
    var layers by remember { mutableStateOf(Agenda.on(cx)) }
    val jobs = vm.rows("bounties") { it.bountyDao().observeAll() }.filter { it.real }; val recs = Agenda.KINDS.map { vm.recs(it) }
    val prefs by vm.prefs.collectAsStateWithLifecycle(); val low = St.mode(prefs.energy) == St.Mode.LOW
    val calendarSealed=app.everley.lifaos.ui.screens.safe.sealedNow(vm);val calendarLocks=app.everley.lifaos.ui.navigation.LockBook.all(cx)
    val events = remember(own, jobs, recs, month, layers,low,calendarSealed,calendarLocks) { (own + Agenda.build(minOf(month, TimeUtil.today()).minusDays(8), maxOf(month.plusMonths(1), TimeUtil.today()).plusDays(16), Agenda.KINDS.zip(recs).toMap(), jobs, if (low) TimeUtil.today() else null,own=own)).filter { Agenda.layer(it) in layers && (!Agenda.mine(it)||app.everley.lifaos.ui.navigation.NavigationPolicy.previewAllowed(Agenda.route(it),calendarSealed,calendarLocks)) } }
    // 作息墊在底下：看哪一週就算哪一週，今天才看電量
    val ry = app.everley.lifaos.ui.screens.today.ryIn(vm); var shape by remember { mutableStateOf(false) }
    if (shape) RhythmEdit(vm, day, ry) { shape = false }
    fun bandsOf(d: LocalDate) = Agenda.bands(d, ry, low && d == TimeUtil.today(), layers)
    fun restOf(d:LocalDate):String {
        val mode=ry.me.d("rhythmMode");val dawn=app.everley.lifaos.data.content.DawnPlan
        return when{ry.kit(d)=="work"->"";"off_$d" in ry.rest->"自訂休假";dawn.active(mode)&&!dawn.workday(d,mode)->if(d.dayOfWeek.value==3)"固定休假・出門走走（選用）" else "固定休假・在家放鬆";dawn.holiday(d,mode)->"計畫休假";else->""}
    }
    val week = remember(day, ry, low, layers) { (0L..9L).map { TimeUtil.weekStart(day).plusDays(it) }.associateWith { bandsOf(it) } }
    fun tap(e: CalendarEventEntity) { if (Agenda.mine(e)) scope.open(Agenda.route(e)) else editing = e }
    /** 拖動課就是調課：和那天最近的一節互換。其他從別處來的，去原本的地方改 */
    fun held(e: CalendarEventEntity, to: java.time.LocalDate, time: String): Boolean {
        if (!Agenda.mine(e)) return false
        val rec = recs.flatten().firstOrNull { it.id == Agenda.ref(e) }
        if (rec != null) Agenda.moved(e, rec, to, time)?.let { r -> vm.undoable("改到 ${to.monthValue}/${to.dayOfMonth} $time・${e.title}", "clock") { save(r.copy(updatedAt = TimeUtil.nowIso())) }; vm.reschedule(); return true }
        val c = Agenda.period(e); val m = runCatching { java.time.LocalTime.parse(time.padStart(5, '0')) }.getOrNull()?.let { it.hour * 60 + it.minute } ?: 0
        if (c == null) LifaMessenger.banner("這件要去原本的地方改日期，點一下就會過去", "日曆", "calendar")
        else vm.exec { val x = classMove(c.first, c.second, to, m); LifaMessenger.banner(if (x == null) "那天沒有課可以換，先放在原本的位置" else "調好了：和 ${to.monthValue}/${to.dayOfMonth} 第 ${x.slot + 1} 節「${x.zh}」互換", "調課", "school"); vm.reschedule() }
        return true
    }
    val dayEvents = events.filter { GameMath.isDueOn(it, day) }.distinctBy{it.id}.sortedWith(compareBy({(if(CP.optional(it.id))CP.DayGroup.OPTIONAL else CP.group(it.allDay,it.time)).ordinal},{CP.minutes(it.time)?:1440},{it.title}))
    val isToday = day == TimeUtil.today()

    val sets = HolidayPick.sets(cx); val lunar = HolidayPick.lunar(cx)
    val phone = rememberPhone(month.minusDays(7), month.plusMonths(1).plusDays(15)).let { if (Layer.PHONE in layers) it else emptyList() }
    val phoneBy = remember(phone) { phone.groupBy { it.day } }
    var holi by remember { mutableStateOf(false) }
    if (holi) HolidaySheet { holi = false }
    var view by rememberSaveable(scope.sub) { mutableStateOf(if(scope.sub.isNotBlank())"agenda" else calView(cx)) }; var showRoutine by rememberSaveable(day.toString()){mutableStateOf(false)}; androidx.compose.runtime.LaunchedEffect(view) { calView(cx, view) }; var tier by rememberSaveable { mutableStateOf(false) }; var seek by rememberSaveable { mutableStateOf(false) }; var dots by remember { mutableStateOf(calDots(cx)) }
    var more by remember { mutableStateOf<CalendarEventEntity?>(null) }; var pickSticker by remember { mutableStateOf(false) }; var find by rememberSaveable { mutableStateOf("") }; var look by remember { mutableStateOf<java.time.LocalDate?>(null) }
    look?.let { d -> app.everley.lifaos.ui.screens.care.DaySheet(vm, d, { r -> look = null; scope.open(r) }) { look = null } }
    if (pickSticker) {
        val mine = vm.rows("rec_sticker") { it.recordDao().observeKind(app.everley.lifaos.data.local.entity.Rec.STICKER) }
        app.everley.lifaos.ui.screens.tea.TeaSheet({ pickSticker = false }) {
            Text("貼在 ${day.monthValue}/${day.dayOfMonth}", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(bottom = 10.dp))
            app.everley.lifaos.ui.components.StickerPicker(mine.map { it.refId }, rows = 320.dp) { s -> val d = day.toString(); vm.exec { setMoodSticker(d, "stk:$s") }; pickSticker = false }
        }
    }
    more?.let { e -> app.everley.lifaos.ui.screens.tea.TeaSheet({ more = null }) {
        fun shift(k: Long): CalendarEventEntity { fun mv(x: String) = if (x.isBlank()) x else runCatching { LocalDate.parse(x).plusDays(k).toString() }.getOrDefault(x)
            return e.copy(date = mv(e.date), endDate = mv(e.endDate), updatedAt = TimeUtil.nowIso()) }
        Text(e.title, style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("${day.monthValue}/${day.dayOfMonth}　${e.time}")
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("修改", { more = null; editing = e }, Modifier.fillMaxWidth(), icon = "edit")
            if (e.repeatDays == 0) NookButton("延到明天", { more = null; vm.undoable("延到明天・${e.title}", "clock") { save(shift(1)) }; vm.reschedule() }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "chev")
            NookButton("複製到下週同一天", { more = null; val c = e.copy(id = TimeUtil.newId("ev"), date = day.plusDays(7).toString(), endDate = "", repeatDays = 0, repeatUntil = "", lastDoneDate = "", updatedAt = TimeUtil.nowIso()); vm.save(c, "${day.plusDays(7).monthValue}/${day.plusDays(7).dayOfMonth} 也有一件了"); vm.reschedule() }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "copy")
            NookButton("放進手機日曆", { more = null; app.everley.lifaos.util.PhoneCal.send(cx, e.title, day, e.time, e.endTime, e.note) }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "phone")
            NookButton("變成每日任務", { more = null; val id = e.id; vm.exec { questFromEvent(id)?.let { q -> LifaMessenger.banner("「${q.title}」放進每日日課了", "任務公會", "flag") } } }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "flag")
        }
    } }
    app.everley.lifaos.ui.components.Thumb("記一件") { ask() }
    ScreenList {
        item(key = "seg") { Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
            SegTabs(listOf(ChipOption("agenda","日程","list"),ChipOption("weeklist","週覽","cards"),ChipOption("month","月曆","calendar"),ChipOption("day","時間表","clock")), if(view in listOf("week","three"))"day" else view, { view=it }, Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
                Text(if(tier)"分類已展開" else "篩選與搜尋",Modifier.weight(1f),style=MaterialTheme.typography.labelMedium,color=p.ink2)
            IconCircleButton("sliders", if (tier) "收起要看哪些" else "選要看哪些", { tier = !tier }, size = 46.dp, background = if (tier || layers.size < Layer.entries.size) p.mix(p.star, 0.5f) else p.surface)
            IconCircleButton(if (seek) "x" else "search", if (seek) "關掉搜尋" else "找行程", { seek = !seek; find = "" }, size = 46.dp, background = p.surface)
            if (view == "month") IconCircleButton(if (dots) "list" else "grid", if (dots) "切換詳細月曆" else "切換簡潔月曆", { dots = !dots; calLook(cx, dots) }, size = 46.dp, background = p.surface)
        } } }
        if (seek) item(key = "find") { app.everley.lifaos.ui.screens.tea.TeaField(find, { find = it }, "找行程", Modifier.fillMaxWidth()) }
        fun shiftDays(e: CalendarEventEntity, k: Long, t: String = e.time, end: String = e.endTime): CalendarEventEntity { fun mv(x: String) = if (x.isBlank()) x else runCatching { java.time.LocalDate.parse(x).plusDays(k).toString() }.getOrDefault(x)
            return e.copy(date = mv(e.date), endDate = mv(e.endDate), time = t, endTime = end, updatedAt = TimeUtil.nowIso()) }
        if (find.isNotBlank()) {
            val hit = events.filter { find.trim().lowercase() in (it.title + it.note).lowercase() }.mapNotNull { e -> (GameMath.nextOccurrence(e, TimeUtil.today()) ?: runCatching { java.time.LocalDate.parse(e.date) }.getOrNull())?.let { e to it } }.sortedByDescending { it.second }
            item(key = "hit") { Hint(if (hit.isEmpty()) "沒有找到「$find」。" else "找到 ${hit.size} 件", Modifier.padding(start = 6.dp)) }
            hit.take(60).forEach { (e, d) -> item(key = "f_" + e.id) { ListRow(e.title, subtitle = listOf("${d.year}/${d.monthValue}/${d.dayOfMonth}", e.time, repeatText(e), e.note).filter { it.isNotBlank() }.joinToString("・"), icon = "calendar", iconTint = hexColor(e.colorHex), onClick = { pick(d); view = "month"; find = "" }) } }
            return@ScreenList
        }
        if (tier) item(key = "layers") { Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Layer.entries.filter { it != Layer.PHONE || app.everley.lifaos.util.PhoneCal.on(cx) }.forEach { l -> app.everley.lifaos.ui.components.Chip(l.zh, l in layers, { val v = l !in layers; Agenda.set(cx, l, v); layers = if (v) layers + l else layers - l }, icon = l.icon) } } }
        item(key="date_header"){CalendarDateHeader(day,view,TimeUtil.today(),::pick)}
        item(key="calendar_settings"){
            Row(Modifier.sideScroll(),horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically){
                NookButton("校曆與活動",{scope.open("almanac")},kind=ButtonKind.GHOST,icon="calendar",small=true)
                NookButton("調整作息",{shape=true},kind=ButtonKind.GHOST,icon="clock",small=true)
                if(layers.size<Layer.entries.size)NookButton("顯示分類 ${layers.size}",{tier=true},kind=ButtonKind.SOFT,icon="sliders",small=true)
            }
        }
        if(view in listOf("day","week","three"))item(key="time_view"){
            SegTabs(listOf(ChipOption("day","單日","clock"),ChipOption("three","三天","cards"),ChipOption("week","七天","calendar")),view,{view=it})
        }
        if(view=="weeklist")item(key="week_summary"){CalendarWeekSummary(day,events,phoneBy,::bandsOf,::restOf,::pick)}
        if(view=="month"&&dots)item(key="month_summary"){CalendarMonthSummary(month,day,TimeUtil.today(),events,phoneBy,::pick)}
        if(view=="agenda"||view=="weeklist"||view=="month")item(key="agenda_summary"){CalendarDaySummary(day,dayEvents,phoneBy[day].orEmpty().size,bandsOf(day),restOf(day),showRoutine,{showRoutine=!showRoutine},scope.open)}
        if (view == "week" || view == "three") item { WeekBoardGrid(day, if (view == "three") 3 else 7, events, week, onShift = { pick(CP.shift(day,view,it)) }, onPick = { pick(it); view = "day" }, onNew = { d, t -> pick(d); ask(t,d) },
            onMove = { e, a, b, t, end -> if (!held(e, b, t)) vm.undoable("${if (e.repeatDays != 0) "每次都改到" else "改到"} ${b.monthValue}/${b.dayOfMonth} $t・${e.title}", "clock") { save(shiftDays(e, TimeUtil.daysBetween(a, b), t, end)) }; vm.reschedule() }) { tap(it) } }
        if (view == "day") item(key = "kit") { DayKitBar(vm, day, ry, bandsOf(day), 0) { shape = true } }
        if (view == "day") item { DayBoard(
            day, dayEvents, bandsOf(day), { b -> if (b.route.isNotBlank()) scope.open(b.route) else LifaMessenger.banner("${b.zh}（${app.everley.lifaos.ui.screens.common.minToHm(b.from)}－${app.everley.lifaos.ui.screens.common.minToHm(b.to)}）", "作息", "clock") }, pets.associate { it.id to it.name }, onShift = { pick(day.plusDays(it)) }, onNew = { ask(it) },
            onMove = { e, t, end -> if (!held(e, day, t)) vm.undoable("${if (e.repeatDays != 0) "每次都改到" else "改到"} $t${if (end.isNotBlank()) "－$end" else ""}・${e.title}", "clock") { save(e.copy(time = t, endTime = end, updatedAt = TimeUtil.nowIso())) }; vm.reschedule() },
        ) { tap(it) } }
        if (view == "month"&&!dots) item(key = "monthboard") { MonthBoard(dots, month, day, events, phoneBy, stickerByDay.mapValues { it.value.sticker }, { dayNote(it, sets, lunar) }, { m -> pick(m.withDayOfMonth(day.dayOfMonth.coerceAtMost(m.lengthOfMonth()))) }, { pick(it) }, { look = it },
            onMove = { e, a, b -> if (!held(e, b, e.time)) vm.undoable("${if (e.repeatDays != 0) "每次都" else ""}搬到 ${b.monthValue}/${b.dayOfMonth}・${e.title}", "calendar") { save(shiftDays(e, TimeUtil.daysBetween(a, b))) }; vm.reschedule() },
            onRange = { a, b -> pick(a); if (a == b) ask(atDay=a) else draft = CalendarEventEntity(id = TimeUtil.newId("ev"), title = "", date = a.toString(), endDate = b.toString(), allDay = true, remind = false, colorHex = "#F2B23A") }) { tap(it) } }
        item(key = "dayhead") { AddHeader(if (isToday) "今天的事 ${dayEvents.size}" else "${day.monthValue}/${day.dayOfMonth} 的事 ${dayEvents.size}", { ask() }) }
        phoneBy[day].orEmpty().forEachIndexed { i, e -> item(key = "ph_${e.id}_$i") { PhoneEventRow(e) } }
        if (dayEvents.isEmpty() && phoneBy[day].isNullOrEmpty()) item { EmptyState("沒有額外行程。可以照平常作息，或留一點空白。", icon = "sun", action = { NookButton("放一件", { ask() }, kind = ButtonKind.SOFT, icon = "plus") }) }
        dayEvents.groupBy{if(CP.optional(it.id))CP.DayGroup.OPTIONAL else CP.group(it.allDay,it.time)}.forEach { (group,items) ->
            item(key="group_${group.name}"){SectionHeader(when(group){CP.DayGroup.ALL_DAY->"全天";CP.DayGroup.TIMED->"有時間的行程";CP.DayGroup.UNSCHEDULED->"未定時間";CP.DayGroup.OPTIONAL->"可選活動"})}
            items.forEach { e ->
            item(key = "ev_" + e.id) {
                val done = e.lastDoneDate == day.toString()
                ListRow(
                    e.title, subtitle = listOf(if (e.endDate.isNotBlank()) "${e.date.takeLast(5).replace("-", "/")}－${e.endDate.takeLast(5).replace("-", "/")}" else CP.timeText(e.allDay,e.time,e.endTime), Agenda.layer(e).zh, pets.firstOrNull { it.id == e.petId }?.name.orEmpty(), repeatText(e), e.note).filter { it.isNotBlank() }.joinToString("・"),
                    icon = if (Agenda.mine(e)) Agenda.layer(e).icon else when (e.kind) { "pet" -> "paw"; "care" -> "drop"; "commission" -> "brush"; "social" -> "chat"; "moon" -> "moon"; else -> "calendar" }, iconTint = hexColor(e.colorHex),
                    onClick = { tap(e) },
                    trailing = if (Agenda.mine(e)) ({ LifaIcon(if (done) "check" else "chev", if (done) "完成了" else null, size = 20.dp, tint = if (done) p.leaf else p.ink3) }) else ({
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconCircleButton("dots", "「${e.title}」還能做什麼", { more = e }, size = 40.dp, background = p.surface2)
                            Spacer(Modifier.width(6.dp))
                            if (done) LifaIcon("check", "完成了", size = 22.dp, tint = p.leaf)
                            else if (isToday) NookButton("完成", { val id = e.id; vm.act(e.title, "check") { markEventDone(id) } }, kind = ButtonKind.LEAF)
                        }
                    }),
                )
            }
        }
        }
        if (templates.isNotEmpty()) item {
            Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("快速範本", style = MaterialTheme.typography.labelMedium, color = p.ink3)
                templates.forEach { t ->
                    PillToggle(t.name, false, {
                        val now = TimeUtil.nowIso()
                        val color = categories.firstOrNull { it.id == t.categoryId }?.colorHex ?: "#0CC6B8"
                        vm.save(CalendarEventEntity(id = TimeUtil.newId("ev"), title = t.title.ifBlank { t.name }, kind = kindOfCategory(categories.firstOrNull { it.id == t.categoryId }?.name.orEmpty()), date = day.toString(),
                            time = if (t.allDay) "" else t.startTime, repeatDays = t.repeatDays, colorHex = color, updatedAt = now, categoryId = t.categoryId, endTime = t.endTime, allDay = t.allDay), t.title.ifBlank { t.name })
                    }, icon = t.icon)
                }
            }
        }
        if (view == "month") item(key = "count") { CountRow(vm, own) { pick(it) } }
        item(key = "dayword") { androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("這天的事件簿", { look = day }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "book"); NookButton("記一件", { ask() }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "plus") } }
        item(key = "holi") { DayHolidayCard(day, sets) { holi = true } }
        item {
            LifaCard {
                Text("${day.monthValue}/${day.dayOfMonth} 的心情天氣", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Spacer(Modifier.height(6.dp))
                ChoiceChipRow(MOOD_STICKERS.map { ChipOption(it[0], it[1], it[2]) }, stickerByDay[day.toString()]?.sticker.orEmpty(), { s -> val d = day.toString(); vm.exec { setMoodSticker(d, s) } })
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Hint("什麼天氣都可以，貼上去就好。", Modifier.weight(1f))
                    NookButton("用貼紙簿的", { pickSticker = true }, kind = ButtonKind.SOFT, icon = "sticker", small = true)
                }
            }
        }
        val upcoming = (1..14).flatMap { i -> val d = TimeUtil.today().plusDays(i.toLong()); events.filter { GameMath.isDueOn(it, d) }.map { d to it } }.take(10)
        if (upcoming.isNotEmpty()) {
            item { SectionHeader("接下來兩週") }
            upcoming.forEach { (d, e) -> item(key = "up_${d}_${e.id}") { ListRow(e.title, subtitle = "${d.monthValue}/${d.dayOfMonth}" + if (e.time.isNotBlank()) " ${e.time}" else "", icon = "calendar", iconTint = hexColor(e.colorHex), onClick = { pick(d) }) } }
        }
        item(key = "coming") { ComingHolidays(sets) { pick(it); view = "month" } }
        item { AddHeader("分類 ${categories.size}", { newCat = true }) }
        item {
            Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { c -> PillToggle(c.name, false, { editCat = c }, icon = "tag", accent = hexColor(c.colorHex)) }
            }
        }
    }
    if (newCat || editCat != null) {
        val base = editCat ?: app.everley.lifaos.data.local.entity.CalCategoryEntity(id = TimeUtil.newId("cc"), name = "", sortOrder = categories.size)
        CrudSheet(
            title = if (editCat == null) "新增分類" else "編輯分類", fields = listOf(FieldSpec.Text("name", "名稱", required = true), FieldSpec.ColorPick("colorHex", "顏色")),
            initial = mapOf("name" to base.name, "colorHex" to base.colorHex), onDismiss = { newCat = false; editCat = null }, icon = "tag", isNew = editCat == null,
            onSave = { v -> vm.save(base.copy(name = v.str("name").trim(), colorHex = v.str("colorHex").ifBlank { base.colorHex }), v.str("name").trim()); null },
            onDelete = editCat?.let { e -> { vm.delete(e) } },
        )
    }

    if (creating || editing != null || draft != null) {
        val base = editing ?: draft ?: CalendarEventEntity(id = TimeUtil.newId("ev"), title = "", date = day.toString())
        CrudSheet(
            title = if (editing == null) "新增事件" else "編輯事件",
            fields = listOf(
                FieldSpec.Text("title", "事件", required = true), FieldSpec.Pick("categoryId", "分類", listOf(Option("", "（不分類）")) + categories.map { Option(it.id, it.name) }), FieldSpec.Pick("kind", "種類", EVENT_KINDS), FieldSpec.Date("date", "日期"), FieldSpec.Date("endDate", "到哪一天（跨好幾天才填）"), FieldSpec.Time("time", "時間（可空白）"),
                FieldSpec.Time("endTime", "結束時間（可空白）"),
                FieldSpec.Pick("repeatMode", "重複", listOf(Option("none", "不重複"), Option("daily", "每天"), Option("weekly", "每週"), Option("monthly", "每月同一天"), Option("n", "每 N 天（餵藥、補貨）"))),
                FieldSpec.Number("repeatDays", "N 是幾天", min = 1.0, max = 366.0), FieldSpec.Date("repeatUntil", "重複到（選填）"), FieldSpec.Pick("petId", "相關毛孩", listOf(Option("", "（無）")) + pets.map { Option(it.id, it.name) }),
                FieldSpec.Toggle("remind", "通知提醒", "有寫時間的：毛孩和照顧自己準時叫，其他提早一小時"), FieldSpec.ColorPick("colorHex", "顏色"), FieldSpec.Text("note", "備註", multiline = true),
            ),
            initial = mapOf("title" to base.title, "categoryId" to base.categoryId, "kind" to base.kind, "date" to base.date, "endDate" to base.endDate, "time" to base.time, "endTime" to base.endTime, "repeatMode" to when (base.repeatDays) { 0 -> "none"; 1 -> "daily"; 7 -> "weekly"; -1 -> "monthly"; else -> "n" }, "repeatDays" to base.repeatDays.coerceAtLeast(1), "repeatUntil" to base.repeatUntil, "petId" to base.petId, "remind" to base.remind, "colorHex" to base.colorHex, "note" to base.note),
            onDismiss = { creating = false; editing = null; draft = null }, icon = "calendar", isNew = editing == null, form = "event", recall = setOf("categoryId"),
            onSave = { v ->
                if (v.str("date").isBlank()) return@CrudSheet "選一個日期"
                if (v.str("endDate").isNotBlank() && v.str("endDate") < v.str("date")) return@CrudSheet "結束的日期在開始之前"
                val cat = categories.firstOrNull { it.id == v.str("categoryId") }
                vm.save(base.copy(title = v.str("title").trim(), categoryId = v.str("categoryId"), kind = v.str("kind").ifBlank { cat?.let { kindOfCategory(it.name) } ?: "custom" }, date = v.str("date"), endDate = v.str("endDate").takeIf { it > v.str("date") }.orEmpty(), allDay = v.str("time").isBlank(), time = v.str("time"), endTime = v.str("endTime"), repeatDays = when (v.str("repeatMode")) { "daily" -> 1; "weekly" -> 7; "monthly" -> -1; "n" -> v.int("repeatDays").coerceAtLeast(1); else -> 0 }, repeatUntil = v.str("repeatUntil"), petId = v.str("petId"), remind = v.bool("remind"), colorHex = if (cat != null && v.str("colorHex") == base.colorHex) cat.colorHex else v.str("colorHex").ifBlank { base.colorHex }, note = v.str("note")), v.str("title").trim())
                null
            },
            onDelete = editing?.let { e -> { vm.delete(e) } },
        )
    }
}

private fun repeatText(e: CalendarEventEntity): String = when {
    e.repeatDays == 0 -> ""; e.repeatDays < 0 -> "每月"; e.repeatDays == 1 -> "每天"; e.repeatDays == 7 -> "每週"; else -> "每 ${e.repeatDays} 天"
}

// ───────────────────────────── 毛孩 ─────────────────────────────

/** 毛孩照護：每隻（或每一群）今天的照護打勾。點錯再點一次就取消，不會扣任何東西。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PetsScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val pets = vm.rows("pets") { it.petDao().observeAll() }
    val today = TimeUtil.todayKey()
    val logs = vm.rows("petCare_$today") { it.petCareLogDao().observeDay(today) }
    var editing by remember { mutableStateOf<PetEntity?>(null) }
    var creating by remember { mutableStateOf(false) }

    val recs = vm.rows("rec_petrec") { it.recordDao().observeKind(app.everley.lifaos.data.local.entity.Rec.PETREC) }
    val feed = vm.rows("rec_feed") { it.recordDao().observeKind(app.everley.lifaos.data.local.entity.Rec.FEED) }
    var tab by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.ifBlank { "today" }) }
    var card by rememberSaveable { mutableStateOf("") }
    var newCard by remember { mutableStateOf(false) }
    var many by remember { mutableStateOf(false) }
    var vet by remember { mutableStateOf<app.everley.lifaos.data.local.entity.RecordEntity?>(null) }
    val chores = recs.mineChores(); val mark = vm.recs("meta").firstOrNull { it.id == Mine17.ID }; val hides = Mine17.hides(mark)
    val low = feed.any { (app.everley.lifaos.data.repository.feedDays(it) ?: 99) <= 5 }
    if (newCard) app.everley.lifaos.ui.screens.daily.PetCardEditor(vm, app.everley.lifaos.data.local.entity.RecordEntity(TimeUtil.newId("pt"), app.everley.lifaos.data.local.entity.Rec.PETREC, tag = "card", sortOrder = recs.count { it.tag == "card" }), true) { newCard = false }
    if (many) app.everley.lifaos.ui.screens.daily.ManyPets(vm, recs.count { it.tag == "card" }) { many = false }
    vet?.let { v -> app.everley.lifaos.ui.screens.daily.VetSheet(vm, v, recs.firstOrNull { it.id == v.refId }, recs) { vet = null } }
        ?: recs.firstOrNull { it.id == card }?.let { c -> app.everley.lifaos.ui.screens.daily.PetCardSheet(vm, c, recs, { vet = it }) { card = "" } }

    val mine = pets.filter { !hides || it.species == "rabbit" }.filterNot { pet ->
        pet.id == "pet_rabbits" && pet.isGroup && pets.any { it.id == "pet_momo" } && pets.any { it.id == "pet_lingo" }
    }
    ScreenList {
        item { SegTabs(listOf(ChipOption("today", "今天", "check"), ChipOption("cards", "每一隻", "paw"), ChipOption("feed", if (low) "飼料 !" else "飼料", "bag")), tab, { tab = it }) }
        if (tab == "cards") petCards(vm, recs, { card = it }, { newCard = true }, { many = true })
        if (tab == "feed" || tab == "today" && low) item(key = "feed") { app.everley.lifaos.ui.screens.daily.FeedCard(vm, feed) }
        if (tab == "today") item(key = "bun") { app.everley.lifaos.ui.screens.daily.BunCard(vm) { tab = "cards" } }
        if (tab == "today") item(key = "observations") { app.everley.lifaos.ui.screens.daily.RabbitObservationCard(vm) }
        if (tab == "today") item(key = "chores") { app.everley.lifaos.ui.screens.daily.SharedChores(vm, chores) }
        if (tab != "today") return@ScreenList
        item(key = "mine") { app.everley.lifaos.ui.components.ToggleRow("只看我照顧的兔子", hides, { v -> vm.exec { petsMine(v) }; vm.reschedule() }, subtitle = "貓和狗由家人照顧，行程先停著，關掉就會回來", icon = "rabbit") }
        item { AddHeader("照護對象 ${mine.sumOf { if (it.isGroup) it.count else 1 }}", { creating = true }) }
        item { Hint("先看牧草、水、食慾和便便；每隻分開記。沒做完不扣分，照護需求優先於遊戲獎勵。") }
        if (pets.isEmpty()) item { EmptyState("還沒有毛孩資料。", icon = "paw", action = { NookButton("加一隻", { creating = true }, icon = "plus") }) }
        mine.forEach { pet ->
            item(key = pet.id) {
                val done = logs.filter { it.petId == pet.id }.map { it.act }.toSet()
                val full = pet.careActs.isNotEmpty() && pet.careActs.all { it in done }
                LifaCard(accent = if (full) p.leaf else hexColor(pet.colorHex)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        app.everley.lifaos.ui.components.Portrait(pet.photo, size = 52.dp, background = p.mix(hexColor(pet.colorHex), 0.3f)) { LifaIcon(when (pet.species) { "cat" -> "cat"; "rabbit" -> "rabbit"; else -> "paw" }, null, size = 36.dp) }
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(pet.name + if (pet.isGroup) "（${pet.count} 隻）" else "", style = MaterialTheme.typography.titleMedium, color = p.ink)
                            Text(listOf(speciesLabel(pet.species), pet.sex, pet.note).filter { it.isNotBlank() }.joinToString("・"), style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                        IconCircleButton("edit", "編輯 ${pet.name}", { editing = pet }, size = 40.dp, background = p.surface)
                    }
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        pet.careActs.forEach { act ->
                            val meta = PET_ACTS.firstOrNull { it.first == act }
                            PillToggle(meta?.second ?: act, act in done, {
                                val id = pet.id
                                vm.exec {
                                    val o = togglePetCare(id, act,act !in done,today)
                                    if (o.done&&o.changed) LifaMessenger.banner(if (o.fullSet) "${pet.name} 今天的照護都做完了，謝謝你" else "${meta?.second ?: act}好了 +${o.gain.bells} 鈴錢", pet.name, "paw")
                                }
                            }, icon = meta?.third ?: "paw", accent = p.leaf)
                        }
                    }
                }
            }
        }
    }

    if (creating || editing != null) {
        val base = editing ?: PetEntity(id = TimeUtil.newId("pet"), name = "")
        CrudSheet(
            title = if (editing == null) "新增毛孩" else "編輯毛孩",
            fields = listOf(
                FieldSpec.Picture("photo", "照片"), FieldSpec.Text("name", "名字（或群組名）", required = true),
                FieldSpec.Pick("species", "種類", listOf(Option("cat", "貓"), Option("dog", "狗"), Option("rabbit", "兔子"), Option("other", "其他"))),
                FieldSpec.Text("sex", "性別"), FieldSpec.Toggle("isGroup", "這是一群（一起照顧）"), FieldSpec.Number("count", "幾隻", min = 1.0, max = 99.0),
                FieldSpec.Chips("careActs", "每天的照護", PET_ACTS.map { Option(it.first, it.second) }), FieldSpec.ColorPick("colorHex", "顏色"), FieldSpec.Text("note", "備註", multiline = true),
            ),
            initial = mapOf("photo" to base.photo, "name" to base.name, "species" to base.species, "sex" to base.sex, "isGroup" to base.isGroup, "count" to base.count, "careActs" to base.careActs, "colorHex" to base.colorHex, "note" to base.note),
            onDismiss = { creating = false; editing = null }, icon = "paw", isNew = editing == null,
            onSave = { v -> vm.save(base.copy(photo = v.str("photo"), name = v.str("name").trim(), species = v.str("species").ifBlank { "cat" }, sex = v.str("sex"), isGroup = v.bool("isGroup"), count = v.int("count").coerceAtLeast(1), careActs = v.list("careActs"), colorHex = v.str("colorHex").ifBlank { base.colorHex }, note = v.str("note")), v.str("name").trim()); null },
            onDelete = editing?.let { e -> { vm.delete(e) } },
        )
    }
}

private fun speciesLabel(s: String) = when (s) { "cat" -> "貓"; "dog" -> "狗"; "rabbit" -> "兔子"; else -> s }

// ───────────────────────────── 肯定語 ─────────────────────────────

/** 肯定語：資料夾、收藏、接收打卡；可以選一句放在桌面小工具。推播時段在設定裡調。 */
@Composable
internal fun AffirmList(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val context = androidx.compose.ui.platform.LocalContext.current
    val folders = vm.rows("affFolders") { it.affirmationFolderDao().observeAll() }
    val affs = vm.rows("affirmations") { it.affirmationDao().observeAll() }
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    var folder by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<AffirmationEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var editFolder by remember { mutableStateOf<AffirmationFolderEntity?>(null) }
    var newFolder by remember { mutableStateOf(false) }
    val dayText = DayLine.of(vm.recs("meta"))
    val shown = affs.filter { folder.isEmpty() || (folder == "fav" && it.fav) || it.folderId == folder }

    app.everley.lifaos.ui.components.Thumb("寫一句", "feather") { creating = true }
    ScreenList {
        item(key = "tabs") { tabs() }
        item {
            val left = remember(prefs) { "每 ${if (prefs.affIntervalMin >= 60 && prefs.affIntervalMin % 60 == 0) "${prefs.affIntervalMin / 60} 小時" else "${prefs.affIntervalMin} 分鐘"}一則・清醒時段 ${minToHm(prefs.wakeStartMin)}–${minToHm(prefs.wakeEndMin)}" }
            LifaCard(accent = p.sakura) {
                app.everley.lifaos.ui.components.ToggleRow("定時推送", prefs.affEnabled, { on -> vm.exec { vm.prefsStore.setAffirmationSchedule(on, prefs.affIntervalMin, prefs.wakeStartMin, prefs.wakeEndMin, prefs.dndStartMin, prefs.dndEndMin); vm.reschedule(); LifaMessenger.banner(if (on) "好的，我會照時段輕輕提醒你一次" else "定時推送暫停了", "肯定語", "bell") } }, subtitle = left, icon = "bell")
                ChoiceChipRow(listOf(30, 60, 90, 120, 180, 240).map { ChipOption("$it", if (it % 60 == 0) "${it / 60} 小時" else "$it 分") }, "${prefs.affIntervalMin}", { v -> vm.exec { vm.prefsStore.setAffirmationSchedule(prefs.affEnabled, v.toInt(), prefs.wakeStartMin, prefs.wakeEndMin, prefs.dndStartMin, prefs.dndEndMin); vm.reschedule() } })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    NookButton("立即聽一則", { vm.pushAffirmationToSay() }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "bubble", small = true)
                    NookButton("排程設定", { scope.open("settings/affirm") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "sliders", small = true)
                }
            }
        }
        item { ChoiceChipRow(listOf(ChipOption("", "全部"), ChipOption("fav", "收藏", "heart")) + folders.map { ChipOption(it.id, it.name, it.icon) }, folder, { folder = it }) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("新增資料夾", { newFolder = true }, kind = ButtonKind.GHOST, icon = "plus")
                folders.firstOrNull { it.id == folder }?.let { f -> NookButton("編輯資料夾", { editFolder = f }, kind = ButtonKind.GHOST, icon = "edit") }
            }
        }
        item {
            NookButton("試推一則", {
                val pick = (shown.ifEmpty { affs }).randomOrNull()
                if (pick == null) LifaMessenger.banner("先新增一句肯定語吧", "肯定語", "bubble")
                else if (androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                    app.everley.lifaos.worker.LifaNotifications.postAffirmation(context, pick); LifaMessenger.banner("推播送出了，看看通知欄", "肯定語", "bell")
                } else LifaMessenger.banner("通知權限還沒開，可以到系統設定打開", "肯定語", "bell")
            }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "bell")
        }
        item { AddHeader("肯定語 ${shown.size}", { creating = true }) }
        if (shown.isEmpty()) item { EmptyState("這裡還沒有句子。", icon = "bubble", action = { NookButton("寫一句", { creating = true }, icon = "plus") }) }
        shown.sortedWith(compareByDescending<AffirmationEntity> { it.fav }.thenBy { it.receivedCount }).forEach { a ->
            item(key = a.id) {
                val f = folders.firstOrNull { it.id == a.folderId }
                LifaCard(accent = f?.colorHex?.let { hexColor(it) }) {
                    Text(a.text, style = MaterialTheme.typography.bodyLarge, color = p.ink)
                    Hint("接收過 ${a.receivedCount} 次" + if (prefs.widgetAffirmationId == a.id) "・在桌面小工具上" else "", Modifier.padding(top = 4.dp))
                    Spacer(Modifier.height(8.dp))
                    val today = dayText == a.text
                    NookButton(if (today) "今天用的就是這句" else "今天用這句", { val x = a; vm.exec { dayLine(if (today) null else x) }; if (!today) LifaMessenger.banner("首頁、白天的提醒和睡前都會用這句", "今天的一句", "sun") }, Modifier.fillMaxWidth().padding(bottom = 8.dp), kind = if (today) ButtonKind.LEAF else ButtonKind.SOFT, icon = "sun", small = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        NookButton("接收", { val id = a.id; vm.act("接收肯定語", "sparkle") { receiveAffirmation(id) } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "sparkle")
                        IconCircleButton(if (a.fav) "heart" else "star", if (a.fav) "取消收藏" else "收藏", { vm.save(a.copy(fav = !a.fav)) }, size = 44.dp, background = p.surface)
                        RecordLine(vm, a)
                        IconCircleButton("pin", "放到桌面小工具", {
                            vm.exec { vm.prefsStore.setWidgetAffirmation(a.id); LifaWidgets.refreshAll(context); LifaMessenger.banner("桌面小工具換成這句了", "肯定語", "pin") }
                        }, size = 44.dp, background = p.surface)
                        IconCircleButton("edit", "編輯", { editing = a }, size = 44.dp, background = p.surface)
                    }
                }
            }
        }
    }

    if (creating || editing != null) {
        val base = editing ?: AffirmationEntity(id = TimeUtil.newId("af"), folderId = folder.takeIf { f -> folders.any { it.id == f } } ?: folders.firstOrNull()?.id.orEmpty(), text = "")
        CrudSheet(
            title = if (editing == null) "新增肯定語" else "編輯肯定語",
            fields = listOf(FieldSpec.Text("text", "句子", required = true, multiline = true), FieldSpec.Pick("folderId", "資料夾", folders.map { Option(it.id, it.name) }), FieldSpec.Toggle("fav", "收藏")),
            initial = mapOf("text" to base.text, "folderId" to base.folderId, "fav" to base.fav),
            onDismiss = { creating = false; editing = null }, icon = "bubble", isNew = editing == null,
            note = "用「我已經……」「我正在……」的語氣，會更像已經發生。",
            onSave = { v ->
                if (v.str("folderId").isBlank()) return@CrudSheet "先新增一個資料夾"
                vm.save(base.copy(text = v.str("text").trim(), folderId = v.str("folderId"), fav = v.bool("fav")), "肯定語"); null
            },
            onDelete = editing?.let { e -> { vm.delete(e) } },
        )
    }
    if (newFolder || editFolder != null) {
        val base = editFolder ?: AffirmationFolderEntity(id = TimeUtil.newId("aff"), name = "")
        CrudSheet(
            title = if (editFolder == null) "新增資料夾" else "編輯資料夾",
            fields = listOf(FieldSpec.Text("name", "名稱", required = true), FieldSpec.Pick("icon", "圖示", Opts.icons), FieldSpec.ColorPick("colorHex", "顏色"), FieldSpec.Toggle("pushEnabled", "加入隨機推播")),
            initial = mapOf("name" to base.name, "icon" to base.icon, "colorHex" to base.colorHex, "pushEnabled" to base.pushEnabled),
            onDismiss = { newFolder = false; editFolder = null }, icon = "folder", isNew = editFolder == null,
            note = "放下資料夾會一併放下裡面的句子。",
            onSave = { v -> vm.save(base.copy(name = v.str("name").trim(), icon = v.str("icon").ifBlank { "sparkle" }, colorHex = v.str("colorHex").ifBlank { base.colorHex }, pushEnabled = v.bool("pushEnabled")), v.str("name").trim()); null },
            onDelete = editFolder?.let { e -> { vm.delete(e); folder = "" } },
        )
    }
}
