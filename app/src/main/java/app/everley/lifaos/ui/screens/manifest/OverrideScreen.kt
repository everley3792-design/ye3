// File: app/src/main/java/app/everley/lifaos/ui/screens/manifest/OverrideScreen.kt
package app.everley.lifaos.ui.screens.manifest

import androidx.compose.foundation.layout.aspectRatio
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.components.SectionHeader
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.OverrideBook
import app.everley.lifaos.data.local.entity.OverrideMode
import app.everley.lifaos.data.local.entity.RealityDomainEntity
import app.everley.lifaos.data.local.entity.RealityOverrideEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.OverrideMath
import app.everley.lifaos.data.repository.OverrideTrack
import app.everley.lifaos.data.repository.overrideAdd
import app.everley.lifaos.data.repository.overrideChoose
import app.everley.lifaos.data.repository.overrideNext
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.HoldPill
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.QuickItem
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.num
import app.everley.lifaos.ui.components.quickHold
import app.everley.lifaos.ui.components.rememberDraft
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import java.time.LocalDate

/** 這一頁每個地方都要用到的東西，一次讀好。 */
class OverrideRoom(
    val scope: AppScope, val book: OverrideBook.Book, val cells: Map<String, OverrideBook.Cell>, val domains: List<RealityDomainEntity>, val all: List<RealityOverrideEntity>,
    val tracks: Map<String, OverrideTrack>, val logs: List<app.everley.lifaos.data.local.entity.ManifestLogEntity>, val proofs: List<RecordEntity>, val todos: List<RecordEntity>, val night: LocalDate, val today: RealityOverrideEntity?,
) {
    val vm: LifaViewModel get() = scope.vm
    fun track(id: String): OverrideTrack = tracks[id] ?: OverrideTrack()
    fun written(o: RealityOverrideEntity): Boolean = track(o.id).last == night
    fun domain(o: RealityOverrideEntity): RealityDomainEntity? = domains.firstOrNull { it.id == o.domainId }
    fun short(id: String): String = book.short[id] ?: domains.firstOrNull { it.id == id }?.name.orEmpty()
    fun icon(o: RealityOverrideEntity): String = o.icon.ifBlank { cells[o.id]?.icon ?: domain(o)?.icon ?: "wand" }

    /** 「今天寫過・收了 2 件證據」「上次是三天前」「還沒開始」 */
    fun line(o: RealityOverrideEntity): String {
        val t = track(o.id)
        val last = t.last
        val a = when { last == null -> "還沒開始"; last == night -> "今天寫過了"; else -> TimeUtil.daysBetween(last, night).let { if (it == 1L) "上次是昨天" else "上次是 $it 天前" } }
        val b = listOfNotNull(if (t.proofs > 0) "收了 ${t.proofs} 件證據" else null, if (t.acts > 0) "做過 ${t.acts} 件小事" else null)
        return (listOf(a) + b).joinToString("・")
    }
}

@Composable
fun rememberOverrideRoom(scope: AppScope): OverrideRoom {
    val vm = scope.vm
    val ctx = LocalContext.current
    val book = remember { OverrideBook.load(ctx) }
    val cells = remember(book) { book.cells.associateBy { it.id } + book.cells.filter { it.web.isNotBlank() }.associateBy { it.web } }
    val domains = vm.rows("domains") { it.realityDomainDao().observeAll() }
    val all = vm.rows("overrides") { it.realityOverrideDao().observeAll() }
    val logs = vm.rows("manifestLogs") { it.manifestLogDao().observeAll() }
    val proofs = vm.recs(Rec.EVIDENCE)
    val todos = vm.recs(Rec.TODO)
    val now = vm.recs("meta").firstOrNull { it.id == OverrideMath.NOW }
    val night = TimeUtil.nightDay()
    val tracks = remember(logs, proofs, todos) { OverrideMath.tracks(logs, proofs + todos) }
    val today = remember(all, tracks, now, night) { OverrideMath.today(all, tracks, now, night) }
    return OverrideRoom(scope, book, cells, domains, all, tracks, logs, proofs, todos, night, today)
}

/** 今天是哪一格、寫過了沒。首頁 Lifa 說的第一句、睡前的場景都從這裡來。 */
@Composable
fun rememberTodayCell(vm: LifaViewModel): Pair<RealityOverrideEntity, Boolean>? {
    val all = vm.rows("overrides") { it.realityOverrideDao().observeAll() }
    val logs = vm.rows("manifestLogs") { it.manifestLogDao().observeAll() }
    val now = vm.recs("meta").firstOrNull { it.id == OverrideMath.NOW }
    val night = TimeUtil.nightDay()
    return remember(all, logs, now, night) { val t = OverrideMath.tracks(logs); OverrideMath.today(all, t, now, night)?.let { it to (t[it.id]?.last == night) } }
}

/**
 * 現實覆寫：打開就是今天這一格。按住三秒寫進現實，再帶一件不花錢的小事走，一分鐘就用得完。
 * 其他的照領域收在下面，一格一行；點進去才看得到舊故事、數字、證據和自己錄的聲音。
 */
@Composable
fun OverrideScreen(scope: AppScope) {
    val room = rememberOverrideRoom(scope)
    val vm = scope.vm
    val p = LifaTheme.colors
    val co = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var view by rememberSaveable { mutableStateOf(scope.sub.takeIf { it.isNotBlank() && it != "new" && !it.startsWith("set") }.orEmpty()) }
    var edit by remember { mutableStateOf<RealityOverrideEntity?>(null) }
    var domain by remember { mutableStateOf<RealityDomainEntity?>(null) }
    var run by rememberSaveable { mutableStateOf("") }
    var open by rememberSaveable { mutableStateOf(listOf("@first")) }
    var find by rememberSaveable { mutableStateOf("") }
    var hiddenOpen by rememberSaveable { mutableStateOf(false) }
    val combos = vm.recs(Rec.COMBO).sortedBy { it.sortOrder }
    var editSet by remember { mutableStateOf<RecordEntity?>(null) }
    var fresh by rememberDraft("override:new")

    // 新的一格、改一格、改領域、改組合：不管從哪裡打開都用同一張紙
    edit?.let { o -> OverrideEditor(room, o) { edit = null } }
    domain?.let { d -> DomainEditor(room, d) { domain = null } }
    editSet?.let { s -> ComboEditor(room, s, combos.none { it.id == s.id }) { editSet = null } }

    val seen = room.all.firstOrNull { it.id == view }
    if (seen != null) {
        BackHandler { view = "" }
        OverridePage(room, seen, onEdit = { edit = seen }) { view = "" }
        return
    }
    combos.firstOrNull { it.id == run }?.let { c -> ComboRun(room, c) { run = "" } }

    val live = room.all.filter { !it.archived }
    val hits = if (find.isBlank()) emptyList() else live.filter { o -> listOf(o.label, o.affirmation, o.story4d).any { find.trim() in it } }
    fun menu(o: RealityOverrideEntity) = listOf(
        QuickItem(if (o.pinned) "不釘了" else "釘在最上面", "pin", p.star) { vm.save(o.copy(pinned = !o.pinned)) },
        QuickItem("今天就這一格", "sun", p.orange) { vm.exec { overrideChoose(o.id) }; co.launch { listState.animateScrollToItem(0) } },
        QuickItem("改一改", "edit", p.ice) { edit = o },
        QuickItem(if (o.archived) "放回來" else "收起來", "box", p.leaf) { vm.save(o.copy(archived = !o.archived, pinned = false)) },
    )
    val homes = vm.recs(Rec.DREAMHOME)
    var walk by remember { mutableStateOf<RecordEntity?>(null) }
    walk?.let { h -> WalkIn(h) { walk = null } }
    ScreenList(state = listState) {
        room.today?.let { o ->
            item(key = "today") { TodayCell(room, o, onNext = { SoundFx.play(Cue.FLIP); vm.exec { overrideNext() } }) { view = o.id } }
            item(key = "acts") { ActsCard(room, o) }
            if (homes.isNotEmpty()) item(key = "homes") {
                Column {
                    SectionHeader("走進夢想家") { NookButton("布置", { scope.open("dreamhome") }, kind = ButtonKind.GHOST, icon = "home", small = true) }
                    Row(Modifier.sideScroll().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { homes.forEach { h -> Column(Modifier.width(118.dp).clickable(role = Role.Button) { walk = h }, horizontalAlignment = Alignment.CenterHorizontally) { BoardView(h, Modifier.fillMaxWidth().aspectRatio(0.75f)); Text(h.title, style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.padding(top = 5.dp)) } } }
                }
            }
        }
        item(key = "sets") { ComboRow(room, combos, onRun = { run = it.id }, onEdit = { editSet = it }) { editSet = RecordEntity(TimeUtil.newId("cb"), Rec.COMBO, tag = "sparkle", sortOrder = combos.size, at = TimeUtil.nowIso()) } }
        item(key = "new") {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(p.surface).padding(start = 18.dp, end = 7.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("我已經", style = MaterialTheme.typography.titleMedium, color = p.ink)
                TeaField(fresh, { fresh = it }, "＿＿＿＿", Modifier.weight(1f).padding(horizontal = 6.dp), background = Color.Transparent)
                NookButton("開一格", {
                    val t = "我已經" + fresh.trim().removePrefix("我已經").trim()
                    SoundFx.play(Cue.PICK); val d = OverrideBook.guess(room.book, t); fresh = ""
                    vm.exec { overrideAdd(t, d) }; co.launch { listState.animateScrollToItem(0) }
                }, kind = ButtonKind.LEAF, icon = "plus", small = true, enabled = fresh.isNotBlank())
            }
        }
        item(key = "find") { TeaField(find, { find = it }, "找一格，例如「錢」「頭髮」", Modifier.fillMaxWidth()) }
        if (find.isNotBlank()) {
            if (hits.isEmpty()) item(key = "none") { Hint("沒有找到。想要的話，上面寫一句「我已經……」就有了。", Modifier.padding(horizontal = 12.dp)) }
            hits.forEach { o -> cell(room, o, menu(o)) { view = o.id } }
            return@ScreenList
        }
        val pins = live.filter { it.pinned }
        if (pins.isNotEmpty()) {
            item(key = "pins") { DomainHead("pin", "釘選", pins.size, true, null) {} }
            pins.forEach { o -> cell(room, o, menu(o), "pin_") { view = o.id } }
        }
        val first = room.today?.domainId ?: room.domains.firstOrNull()?.id.orEmpty()
        (room.domains.sortedBy { it.sortOrder }).sortedByDescending { it.id == first }.forEach { d ->
            val mine = live.filter { it.domainId == d.id }.sortedBy { it.sortOrder }
            val on = d.id in open || d.id == first && "@first" in open
            item(key = "dom_" + d.id) {
                DomainHead(d.icon, d.name, mine.size, on, hexColor(d.colorHex), onEdit = { domain = d }) {
                    SoundFx.play(if (on) Cue.FOLD_CLOSE else Cue.FOLD_OPEN)
                    open = if (d.id == first) (if (on) open - "@first" - d.id else open + "@first") else if (on) open - d.id else open + d.id
                }
            }
            if (on) {
                if (mine.isEmpty()) item(key = "empty_" + d.id) { Hint("這裡還沒有。上面寫一句就會放進來。", Modifier.padding(horizontal = 12.dp)) }
                mine.forEach { o -> cell(room, o, menu(o)) { view = o.id } }
            }
        }
        item(key = "more") {
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("證據簿", { scope.open("evidence") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "sparkle")
                NookButton("新的領域", { domain = RealityDomainEntity(TimeUtil.newId("rd"), "", sortOrder = room.domains.size) }, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "plus")
            }
        }
        val gone = room.all.filter { it.archived }
        if (gone.isNotEmpty()) {
            item(key = "gone") { DomainHead("box", "收起來的", gone.size, hiddenOpen, null) { hiddenOpen = !hiddenOpen } }
            if (hiddenOpen) gone.forEach { o -> cell(room, o, menu(o)) { view = o.id } }
        }
    }
}

/** 一格一行：左邊的點亮著就是今天寫過；右邊按住三秒，不用打開也能寫。 */
private fun LazyListScope.cell(room: OverrideRoom, o: RealityOverrideEntity, menu: List<QuickItem>, tag: String = "", onOpen: () -> Unit) = item(key = tag + o.id) {
    val p = LifaTheme.colors
    val c = room.domain(o)?.colorHex?.let { hexColor(it) } ?: p.indigo
    val on = room.written(o)
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 66.dp).clip(RoundedCornerShape(33.dp)).background(if (on) p.mix(p.indigo, 0.16f) else p.surface).clickable(role = Role.Button, onClick = onOpen).quickHold(o.label, menu)
            .padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(13.dp).clip(CircleShape).background(if (on) p.indigo else p.mix(c, 0.42f)))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(o.label, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(room.line(o), style = MaterialTheme.typography.labelMedium, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (o.voice.isNotBlank()) LifaIcon("mic", "錄過一句", Modifier.padding(end = 6.dp), size = 20.dp)
        if (o.pinned) LifaIcon("pin", "釘選", Modifier.padding(end = 6.dp), size = 22.dp)
        if (on) Box(Modifier.clip(RoundedCornerShape(50)).background(p.mix(p.indigo, 0.24f)).clickable(role = Role.Button, onClick = onOpen).padding(horizontal = 19.dp, vertical = 12.dp)) { Text("看", style = MaterialTheme.typography.labelLarge, color = p.ink) }
        else HoldPill("按住", "把「${o.label}」寫進現實", p.indigo, { room.vm.writeDown(o) })
    }
}

@Composable
private fun DomainHead(icon: String, name: String, n: Int, on: Boolean, color: Color?, onEdit: (() -> Unit)? = null, onClick: () -> Unit) {
    val p = LifaTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp).defaultMinSize(minHeight = 48.dp).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClick = onClick)
            .then(if (onEdit != null) Modifier.quickHold(name, listOf(QuickItem("改名字和顏色", "edit", p.ice, onEdit)), common = false) else Modifier).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(if (color != null) p.mix(color, 0.34f) else p.surface), contentAlignment = Alignment.Center) { LifaIcon(icon, null, size = 22.dp) }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp).weight(1f, fill = false), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("$n", style = MaterialTheme.typography.titleMedium, color = p.ink3, modifier = Modifier.padding(horizontal = 8.dp))
        }
        LifaIcon(if (on) "down" else "chev", if (on) "收起來" else "打開", size = 18.dp, tint = p.ink3)
    }
}

/** 只要寫那一句就能存；其他的都是選填，收在下面。 */
@Composable
private fun OverrideEditor(room: OverrideRoom, o: RealityOverrideEntity, onClose: () -> Unit) {
    CrudSheet(
        title = "改一改", icon = "wand", isNew = false, onDismiss = onClose,
        fields = listOf(
            FieldSpec.Text("affirmation", "已經是真的話，怎麼說", required = true, multiline = true, placeholder = "我已經……"), FieldSpec.Text("label", "短短的名字", required = true),
            FieldSpec.Text("story4d", "走進去看得到什麼", hint = "睡前會一句一句帶你走進去", multiline = true), FieldSpec.Lines("acts", "自己的小事", hint = "一行一件，會排在最前面"),
            FieldSpec.Pick("domainId", "領域", room.domains.map { Option(it.id, it.name) }), FieldSpec.Text("story3d", "舊故事（可以空白）", multiline = true),
            FieldSpec.Pick("link", "數字接哪裡", listOf(Option("", "自己拉"), Option("jar", "存款"), Option("books", "讀完的書"), Option("orders", "這個月接的案子"), Option("sats", "睡前走過幾次"))),
            FieldSpec.Text("unit", "單位"), FieldSpec.Number("target", "已經實現的數字", min = -1_000_000_000.0, decimals = 1), FieldSpec.Date("anchorDate", "想放一個日期的話"),
        ),
        initial = mapOf("affirmation" to o.affirmation, "label" to o.label, "story4d" to o.story4d, "acts" to o.acts.map { OverrideBook.act(it).text }, "domainId" to o.domainId, "story3d" to o.story3d, "link" to o.link, "unit" to o.unit, "target" to o.target, "anchorDate" to o.anchorDate),
        onSave = { v ->
            val t = v.num("target")
            room.vm.save(
                o.copy(
                    affirmation = v.str("affirmation").trim(), label = v.str("label").trim(), story4d = v.str("story4d").trim(), story3d = v.str("story3d").trim(), acts = v.list("acts").map { x -> o.acts.firstOrNull { OverrideBook.act(it).text == x } ?: "check|$x" },
                    domainId = v.str("domainId").ifBlank { o.domainId }, link = v.str("link"), unit = v.str("unit"), target = t, max = if (o.mode == OverrideMode.SLIDER) maxOf(o.max, t) else o.max, min = if (o.mode == OverrideMode.SLIDER) minOf(o.min, t) else o.min, anchorDate = v.str("anchorDate"),
                ), v.str("label").trim(),
            )
            null
        },
        onDelete = { room.vm.delete(o) },
    )
}

@Composable
private fun DomainEditor(room: OverrideRoom, d: RealityDomainEntity, onClose: () -> Unit) {
    val new = room.domains.none { it.id == d.id }
    CrudSheet(
        title = if (new) "新的領域" else "改領域", fields = listOf(FieldSpec.Text("name", "名稱", required = true), FieldSpec.Pick("icon", "圖示", Opts.icons), FieldSpec.ColorPick("colorHex", "顏色")),
        initial = mapOf("name" to d.name, "icon" to d.icon, "colorHex" to d.colorHex), onDismiss = onClose, icon = "sparkle", isNew = new, note = if (new) "" else "拿掉領域的話，裡面的每一格會搬到第一個領域，不會不見。",
        onSave = { v -> room.vm.save(d.copy(name = v.str("name").trim(), icon = v.str("icon").ifBlank { "sparkle" }, colorHex = v.str("colorHex").ifBlank { d.colorHex }), v.str("name").trim()); null },
        onDelete = if (new) null else ({ room.vm.delete(d) }),
    )
}
