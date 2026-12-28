// File: app/src/main/java/app/everley/lifaos/ui/screens/drawers/ListsScreen.kt
package app.everley.lifaos.ui.screens.drawers

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.Drawers
import app.everley.lifaos.data.repository.LIST_FOOD
import app.everley.lifaos.data.repository.listAdd
import app.everley.lifaos.data.repository.listReset
import app.everley.lifaos.data.repository.listScan
import app.everley.lifaos.data.repository.routineDone
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.AddTile
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.screens.home.QCheck
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.ui.components.ShareOut
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.components.viewable
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

private class Tpl(val name: String, val icon: String, val items: List<String>)
private val LISTS = listOf(
    Tpl("買菜", "basket", emptyList()),
    Tpl("過夜打包", "bag", listOf("換洗衣服", "藥", "充電線", "牙刷", "保養品", "睡衣", "證件")),
    Tpl("看醫生要帶", "syringe", listOf("健保卡", "藥袋", "想問的事", "水")),
    Tpl("搬家", "box", listOf("改寄件地址", "網路移機", "水電過戶", "貓砂盆先擺好", "量窗簾尺寸")),
    Tpl("要買的美術用品", "brush", emptyList()),
)
private class Fix(val name: String, val icon: String, val every: Int = 0, val mday: Int = 0)
private val FIXES = listOf(
    Fix("換床單", "bed", 14), Fix("換毛巾", "soap", 7), Fix("洗冷氣濾網", "wind", 30), Fix("換牙刷", "tooth", 90), Fix("洗牙", "smile", 180), Fix("洗衣機清一次", "drop", 60),
    Fix("剪指甲", "hammer", 10), Fix("整隻貓砂盆刷過", "cat", 14), Fix("備份手機照片", "image", 30), Fix("對發票", "scroll", 0, 25), Fix("換濾水器", "cup", 90),
)

/** 清單、固定的事、東西收在哪裡：生活裡會一直重複的三種小事，收在同一個抽屜。 */
@Composable
fun ListsScreen(scope: AppScope) {
    val vm = scope.vm
    var tab by rememberSaveable(scope.sub) { mutableStateOf(when { scope.sub == "fixed" || scope.sub == "stash" -> scope.sub; else -> "lists" }) }
    var open by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.takeIf { it.isNotBlank() && it != "fixed" && it != "stash" }.orEmpty()) }
    val lists = vm.recs(Rec.LIST).sortedBy { it.sortOrder }
    val items = vm.recs(Rec.LISTITEM)
    LaunchedEffect(Unit) { vm.exec { listScan() } }
    lists.firstOrNull { it.id == open }?.let { l ->
        BackHandler { SoundFx.play(Cue.BACK); open = "" }
        OneList(vm, l, items.filter { it.refId == l.id }) { SoundFx.play(Cue.PAGE); open = "" }
        return
    }
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    var stash by remember { mutableStateOf<RecordEntity?>(null) }
    val routines = vm.recs(Rec.ROUTINE)
    val kept = vm.recs(Rec.STASH)
    var find by rememberSaveable { mutableStateOf("") }
    fun make(t: Tpl) { SoundFx.play(Cue.BASKET); val id = if (t.name == "買菜") LIST_FOOD else TimeUtil.newId("ls"); vm.exec { save(RecordEntity(id, Rec.LIST, title = t.name, tag = t.icon, sortOrder = lists.size, at = TimeUtil.nowIso())); t.items.forEach { listAdd(id, it) } }; open = id }
    ScreenList {
        item { SegTabs(listOf(ChipOption("lists", "清單", "list"), ChipOption("fixed", "固定的事", "refresh"), ChipOption("stash", "收在哪裡", "box")), tab, { tab = it }) }
        when (tab) {
            "fixed" -> fixed(vm, routines) { edit = it }
            "stash" -> {
                item(key = "sfind") { TeaField(find, { find = it }, "找什麼？例如「備用鑰匙」", Modifier.fillMaxWidth()) }
                val hit = kept.filter { find.isBlank() || find.trim() in it.title || find.trim() in it.body }.sortedBy { it.title }
                if (kept.isEmpty()) item { EmptyState("備用鑰匙、說明書、冬天的被子。放好的那一刻記一下，下次就不用翻全家。", icon = "box", starter = "stash", action = { NookButton("記一樣", { stash = RecordEntity(TimeUtil.newId("sh"), Rec.STASH, at = TimeUtil.nowIso()) }, icon = "plus") }) }
                else if (hit.isEmpty()) item { Hint("沒有找到「${find.trim()}」。", Modifier.padding(horizontal = 8.dp)) }
                hit.forEach { s -> item(key = s.id) { app.everley.lifaos.ui.components.SlideRow(null, { vm.delete(s) }) { StashRow(s) { stash = s } } } }
                if (kept.isNotEmpty()) item { AddTile("記一樣東西收在哪裡", { stash = RecordEntity(TimeUtil.newId("sh"), Rec.STASH, title = find.trim(), at = TimeUtil.nowIso()) }) }
            }
            else -> {
                lists.forEach { l ->
                    item(key = l.id) {
                        val mine = items.filter { it.refId == l.id }; val on = mine.count { it.state == "on" }
                        ListTile(l, mine, on) { SoundFx.play(Cue.PAGE); open = l.id }
                    }
                }
                val rest = LISTS.filter { t -> lists.none { it.title == t.name } }
                item(key = "tpl") {
                    Column {
                        if (lists.isEmpty()) EmptyState("一份清單，用完按一下就清空，下次再用。", icon = "basket", starter = "list")
                        if (rest.isNotEmpty()) { SectionHeader(if (lists.isEmpty()) "從這幾份開始" else "還可以加"); Chips(rest.map { it.name }) { n -> make(rest.first { it.name == n }) } }
                    }
                }
                item { AddTile("自己開一份清單", { edit = RecordEntity(TimeUtil.newId("ls"), Rec.LIST, tag = "list", sortOrder = lists.size, at = TimeUtil.nowIso()) }) }
            }
        }
    }
    edit?.let { r -> if (r.kind == Rec.LIST) ListEditor(vm, r, lists.none { it.id == r.id }, { edit = null }) { open = r.id } else RoutineEditor(vm, r, routines.none { it.id == r.id }) { edit = null } }
    stash?.let { s ->
        val new = kept.none { it.id == s.id }
        CrudSheet(
            if (new) "收在哪裡" else s.title, listOf(FieldSpec.Text("t", "什麼東西", required = true, placeholder = "例如：備用鑰匙"), FieldSpec.Text("b", "收在哪裡", required = true, placeholder = "例如：玄關第二格抽屜，鐵盒裡"), FieldSpec.Picture("pic", "照片", round = false)),
            mapOf("t" to s.title, "b" to s.body, "pic" to s.images.firstOrNull().orEmpty()), onDismiss = { stash = null }, icon = "box", isNew = new,
            onSave = { v -> vm.save(s.copy(title = v.str("t").trim(), body = v.str("b").trim(), images = listOf(v.str("pic")).filter { it.isNotBlank() }, updatedAt = TimeUtil.nowIso()), v.str("t").trim()); null }, onDelete = if (new) null else ({ vm.delete(s) }),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(l: List<String>, onPick: (String) -> Unit) = FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { l.forEach { n -> Chip(n, false, { onPick(n) }) } }

@Composable
private fun ListTile(l: RecordEntity, items: List<RecordEntity>, on: Int, onOpen: () -> Unit) {
    val p = LifaTheme.colors
    Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 78.dp).clip(RoundedCornerShape(34.dp)).background(p.surface).clickable(role = Role.Button, onClick = onOpen).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        LifaIcon(l.tag.ifBlank { "list" }, null, size = 42.dp); Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(l.title, style = MaterialTheme.typography.titleLarge, color = p.ink)
            Hint(items.filter { it.state != "on" }.take(4).joinToString("、") { it.title }.ifBlank { if (items.isEmpty()) "還是空的" else "都好了" })
            if (items.isNotEmpty()) LifaProgressBar(on.toFloat() / items.size, Modifier.padding(top = 7.dp), height = 7.dp)
        }
        Text("$on/${items.size}", style = MaterialTheme.typography.titleMedium, color = p.ink2, modifier = Modifier.padding(start = 12.dp))
    }
}

/** 一份清單：上面打字就加，點一下就勾；全部勾完，一鍵清空下次再用。 */
@Composable
private fun OneList(vm: LifaViewModel, l: RecordEntity, items: List<RecordEntity>, onBack: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    var t by rememberSaveable { mutableStateOf("") }
    var edit by remember { mutableStateOf(false) }
    val left = items.filter { it.state != "on" }.sortedBy { it.sortOrder }; val done = items.filter { it.state == "on" }.sortedBy { it.sortOrder }
    fun add() { val x = t; if (x.isBlank()) return; SoundFx.play(Cue.BASKET); t = ""; vm.exec { x.split('、', '，', ',', '\n').forEach { listAdd(l.id, it) } } }
    fun flip(i: RecordEntity) { SoundFx.play(if (i.state == "on") Cue.UNCHECK else Cue.CHECK); vm.exec { save(i.copy(state = if (i.state == "on") "" else "on", updatedAt = TimeUtil.nowIso())) } }
    ScreenList {
        item(key = "top") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconCircleButton("back", "回到清單", onBack); LifaIcon(l.tag.ifBlank { "list" }, null, Modifier.padding(start = 12.dp), size = 34.dp)
                Text(l.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.weight(1f).padding(start = 10.dp))
                IconCircleButton("send", "傳給別人", { ShareOut.text(ctx, l.title + "\n" + left.joinToString("\n") { "・${it.title}" }, l.title) }); Spacer(Modifier.width(8.dp)); IconCircleButton("edit", "編輯這份清單", { edit = true })
            }
        }
        item(key = "add") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TeaField(t, { t = it }, "加一樣，用頓號可以一次加好幾樣", Modifier.weight(1f), onSend = { add() }); Spacer(Modifier.width(8.dp))
                IconCircleButton("plus", "加進去", { add() }, size = 48.dp, background = p.leaf, tint = androidx.compose.ui.graphics.Color.White)
            }
        }
        if (items.isEmpty()) item { EmptyState("想到什麼就加什麼。", icon = l.tag.ifBlank { "list" }) }
        (left + done).forEach { i ->
            item(key = i.id) {
                val on = i.state == "on"
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(if (on) p.mix(p.leaf, 0.22f) else p.surface).clickable(role = Role.Checkbox) { flip(i) }.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    QCheck(on) { flip(i) }
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(i.title, style = MaterialTheme.typography.titleMedium, color = if (on) p.ink2 else p.ink, textDecoration = if (on) TextDecoration.LineThrough else null)
                        if (i.tag == "feed" && !on) Hint("快沒了，自己跑進來的")
                    }
                    IconCircleButton("x", "拿掉 ${i.title}", { vm.delete(i) }, size = 38.dp, background = androidx.compose.ui.graphics.Color.Transparent, tint = p.ink3)
                }
            }
        }
        if (done.isNotEmpty()) item(key = "reset") {
            NookButton(if (left.isEmpty()) "都好了，清空勾勾" else "清空勾勾，下次再用", { SoundFx.play(Cue.BROOM); vm.undoable("「${l.title}」清空了", "broom") { listReset(l.id) } }, Modifier.fillMaxWidth(), kind = if (left.isEmpty()) ButtonKind.LEAF else ButtonKind.SOFT, icon = "refresh", big = left.isEmpty())
        }
    }
    if (edit) ListEditor(vm, l, false, { edit = false }) {}
}

@Composable
private fun ListEditor(vm: LifaViewModel, r: RecordEntity, new: Boolean, onClose: () -> Unit, onMade: () -> Unit) = CrudSheet(
    if (new) "新的清單" else "編輯清單", listOf(FieldSpec.Text("t", "叫什麼", required = true), FieldSpec.Pick("i", "圖示", listOf("list" to "清單", "basket" to "籃子", "bag" to "袋子", "box" to "箱子", "home" to "家", "brush" to "畫筆", "paw" to "毛孩", "train" to "出門").map { Option(it.first, it.second) })),
    mapOf("t" to r.title, "i" to r.tag), onDismiss = onClose, icon = "list", isNew = new, note = if (new) "" else "丟掉清單，裡面的東西也會一起收走。",
    onSave = { v -> vm.save(r.copy(title = v.str("t").trim(), tag = v.str("i").ifBlank { "list" })); if (new) onMade(); null }, onDelete = if (new) null else ({ vm.bin(r.title) { database.recordDao().getKind(Rec.LISTITEM).filter { it.refId == r.id }.forEach { delete(it) }; delete(r) } }),
)

// ───────────────────────────── 固定的事 ─────────────────────────────

private fun LazyListScope.fixed(vm: LifaViewModel, l: List<RecordEntity>, onEdit: (RecordEntity) -> Unit) {
    val today = TimeUtil.nightDay()
    val due = l.filter { Drawers.due(it, today) || it.d("last") == today.toString() }.sortedBy { it.d("next") }
    val later = (l - due.toSet()).sortedBy { it.d("next") }
    if (l.isEmpty()) item { EmptyState("換床單、洗牙、對發票。到了才出現在「今天」，沒做就一直是同一件，不會越積越多。", icon = "refresh") }
    if (due.isNotEmpty()) item(key = "f_due") { SectionHeader("到了") }
    due.forEach { r -> item(key = r.id) { app.everley.lifaos.ui.components.SlideRow(null, { vm.delete(r) }) { FixRow(vm, r, today) { onEdit(r) } } } }
    if (later.isNotEmpty()) item(key = "f_later") { SectionHeader("還沒到") }
    later.forEach { r -> item(key = r.id) { app.everley.lifaos.ui.components.SlideRow(null, { vm.delete(r) }) { FixRow(vm, r, today) { onEdit(r) } } } }
    val rest = FIXES.filter { f -> l.none { it.title == f.name } }
    if (rest.isNotEmpty()) item(key = "f_tpl") {
        Column {
            SectionHeader("點一下就加")
            Chips(rest.map { it.name }) { n ->
                val f = rest.first { it.name == n }
                val r = RecordEntity(TimeUtil.newId("rt"), Rec.ROUTINE, title = f.name, tag = f.icon, at = TimeUtil.nowIso()).with("every" to if (f.mday > 0) "" else "${f.every}", "mday" to if (f.mday > 0) "${f.mday}" else "")
                vm.put(r.with("next" to Drawers.after(r, today).toString()), "${f.name}，${Drawers.rhythm(r)}", f.icon)
            }
        }
    }
    item(key = "f_new") { AddTile("自己寫一件", { onEdit(RecordEntity(TimeUtil.newId("rt"), Rec.ROUTINE, tag = "refresh", at = TimeUtil.nowIso()).with("every" to "14", "next" to today.plusDays(14).toString())) }) }
}

@Composable
private fun FixRow(vm: LifaViewModel, r: RecordEntity, today: java.time.LocalDate, onEdit: () -> Unit) {
    val p = LifaTheme.colors
    val done = r.d("last") == today.toString()
    val n = Drawers.next(r)?.let { TimeUtil.daysBetween(today, it) }
    Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 66.dp).clip(RoundedCornerShape(30.dp)).background(if (n != null && n <= 0 && !done) p.mix(p.star, 0.26f) else p.surface).clickable(role = Role.Button, onClick = onEdit).padding(start = 14.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        LifaIcon(r.tag.ifBlank { "refresh" }, null, size = 34.dp); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
            Hint(listOf(Drawers.rhythm(r), when { r.state == "off" -> "先停著"; done -> "今天做了"; n == null -> ""; n <= 0 -> "可以做了"; n == 1L -> "明天"; else -> "還有 $n 天" }).filter { it.isNotBlank() }.joinToString("・"))
        }
        if (r.state != "off") QCheck(done) { SoundFx.play(if (done) Cue.UNCHECK else Cue.CHECK); vm.undoable(if (done) "「${r.title}」還沒做" else "做好了「${r.title}」", r.tag.ifBlank { "check" }) { routineDone(r.id) } }
    }
}

@Composable
private fun RoutineEditor(vm: LifaViewModel, r: RecordEntity, new: Boolean, onClose: () -> Unit) = CrudSheet(
    if (new) "一件固定的事" else "編輯", listOf(
        FieldSpec.Text("t", "什麼事", required = true, placeholder = "例如：換濾網"),
        FieldSpec.Pick("e", "多久一次", listOf("1" to "每天", "7" to "每週", "14" to "兩週", "30" to "一個月", "60" to "兩個月", "90" to "三個月", "180" to "半年", "365" to "一年", "m" to "每月幾號", "n" to "自己寫天數").map { Option(it.first, it.second) }),
        FieldSpec.Number("n", "幾天（或幾號）", min = 1.0, max = 730.0, hint = "上面選「每月幾號」或「自己寫天數」才會用到"), FieldSpec.Date("next", "下一次"), FieldSpec.Toggle("off", "先停著"),
    ),
    mapOf("t" to r.title, "e" to (if ((r.d("mday").toIntOrNull() ?: 0) > 0) "m" else r.d("every").takeIf { it in setOf("1", "7", "14", "30", "60", "90", "180", "365") } ?: "n"), "n" to (r.d("mday").toIntOrNull()?.takeIf { it > 0 } ?: r.d("every").toIntOrNull() ?: 14), "next" to r.d("next"), "off" to (r.state == "off")),
    onDismiss = onClose, icon = "refresh", isNew = new,
    onSave = { v ->
        val e = v.str("e"); val n = v.int("n").coerceAtLeast(1)
        val x = r.with("every" to when (e) { "m" -> ""; "n" -> "$n"; else -> e }, "mday" to if (e == "m") "${n.coerceAtMost(31)}" else "").copy(title = v.str("t").trim(), state = if (v["off"] == true) "off" else "", updatedAt = TimeUtil.nowIso())
        vm.save(x.with("next" to v.str("next").ifBlank { Drawers.after(x, TimeUtil.nightDay()).toString() }), v.str("t").trim()); null
    },
    onDelete = if (new) null else ({ vm.delete(r) }),
)

@Composable
private fun StashRow(s: RecordEntity, onEdit: () -> Unit) {
    val p = LifaTheme.colors
    Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 66.dp).clip(RoundedCornerShape(30.dp)).background(p.surface).clickable(role = Role.Button, onClick = onEdit).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (s.images.isNotEmpty()) Pic(s.images.first(), Modifier.size(56.dp).clip(RoundedCornerShape(20.dp)).viewable(s.images, 0, s.title), edge = 220) else Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) { LifaIcon("box", null, size = 36.dp) }
        Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(s.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(s.body, style = MaterialTheme.typography.bodyLarge, color = p.ink2) }
    }
}
