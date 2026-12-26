// File: app/src/main/java/app/everley/lifaos/ui/screens/daily/HouseScreen.kt
package app.everley.lifaos.ui.screens.daily

import app.everley.lifaos.ui.components.viewable
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.HouseBook
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.cornerDone
import app.everley.lifaos.data.repository.duoTick
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.RewardPopup
import app.everley.lifaos.ui.components.AddTile
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.PhotoStrip
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.ShareOut
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.screens.care.pdfOf
import app.everley.lifaos.ui.components.rememberPhotoPick
import app.everley.lifaos.ui.components.rememberSnapper
import app.everley.lifaos.ui.components.snap
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rememberNow
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch

/** 家：五分鐘角落、修繕紀錄、新家、留給她們的盒子、和弟弟的小事。 */
@Composable
fun HouseScreen(scope: AppScope) {
    val vm = scope.vm
    var tab by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.ifBlank { "corner" }) }
    var repair by remember { mutableStateOf<RecordEntity?>(null) }
    var openRepair by rememberSaveable { mutableStateOf("") }
    var box by remember { mutableStateOf<RecordEntity?>(null) }
    val repairs = vm.recs(Rec.REPAIR)
    val letters = vm.recs(Rec.MOMBOX)
    ScreenList {
        item { ChoiceChipRow(listOf(ChipOption("corner", "角落", "broom"), ChipOption("repair", "修繕", "wrench"), ChipOption("home", "新家", "home"), ChipOption("box", "盒子", "box"), ChipOption("duo", "兩個人", "two")), tab, { tab = it }) }
        when (tab) {
            "repair" -> repairs(repairs, { repair = RecordEntity(TimeUtil.newId("rp"), Rec.REPAIR, state = "watch") }) { openRepair = it }
            "home" -> item(key = "home") { NewHome(scope) }
            "box" -> letterBox(letters) { box = it ?: RecordEntity(TimeUtil.newId("mb"), Rec.MOMBOX, tag = "兩個人") }
            "duo" -> item(key = "duo") { DuoTab(vm) }
            else -> item(key = "corner") { CornerTab(vm) }
        }
    }
    repair?.let { r -> RepairEditor(vm, r, repairs.none { it.id == r.id }) { repair = null } }
    repairs.firstOrNull { it.id == openRepair }?.let { r -> RepairSheet(vm, r, { openRepair = ""; repair = r }) { openRepair = "" } }
    box?.let { b -> LetterSheet(vm, b, letters.none { it.id == b.id }) { box = null } }
}

// ───────────────────────────── 五分鐘角落 ─────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CornerTab(vm: LifaViewModel) {
    val p = LifaTheme.colors
    val done = vm.recs(Rec.CORNER)
    var pick by rememberSaveable { mutableStateOf("") }
    var start by rememberSaveable { mutableLongStateOf(0L) }
    var before by rememberSaveable { mutableStateOf("") }
    var after by rememberSaveable { mutableStateOf("") }
    val now = rememberNow(start > 0)
    val left = if (start == 0L) 300L else (300 - (now - start) / 1000).coerceAtLeast(0)
    // 手機放在旁邊、螢幕暗掉，五分鐘到了也會叫一聲
    val ctx = LocalContext.current
    fun hush() = app.everley.lifaos.worker.PingReceiver.cancel(ctx, "corner")
    androidx.compose.runtime.LaunchedEffect(start, left == 0L) { if (start > 0L && left == 0L) { hush(); SoundFx.play(Cue.R_TIMER); app.everley.lifaos.audio.Haptics.success(ctx) } }
    val pickBefore = rememberPhotoPick { before = it }
    val pickAfter = rememberPhotoPick { after = it }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LeadCard("broom", "五分鐘角落", "一次一個角落，時間到就停，沒弄完也算完成。", p.leaf)
        if (pick.isBlank()) LifaCard {
            Text("今天是哪一塊？", style = MaterialTheme.typography.titleMedium, color = p.ink)
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { HouseBook.corners.forEach { (t, ic) -> Chip(t, false, { pick = t; before = ""; after = ""; start = 0L; SoundFx.play(Cue.OPEN) }, icon = ic) } }
            NookButton("幫我選一個", { pick = HouseBook.corners.random().first; before = ""; after = ""; start = 0L }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.SOFT, icon = "refresh")
        } else LifaCard(accent = p.leaf) {
            Text(pick, style = MaterialTheme.typography.headlineSmall, color = p.ink)
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Shot("之前", before, Modifier.weight(1f), pickBefore); Shot("之後", after, Modifier.weight(1f), pickAfter)
            }
            Hint("照片只留在你的手機，不拍也可以。", Modifier.padding(top = 6.dp))
            Text("%d:%02d".format(left / 60, left % 60), style = MaterialTheme.typography.displayMedium, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
            LifaProgressBar(1f - left / 300f, color = p.leaf, height = 10.dp, modifier = Modifier.padding(vertical = 8.dp))
            if (start == 0L) NookButton("開始五分鐘", {
                start = System.currentTimeMillis(); SoundFx.play(Cue.CLOCK)
                app.everley.lifaos.worker.PingReceiver.at(ctx, "corner", start + 300_000L, "五分鐘到了", "停在這裡就好，沒弄完也算完成。", "house/corner")
            }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "play", big = true)
            else NookButton(if (left == 0L) "時間到，收工" else "先到這裡", {
                val t = pick; val b = before; val a = after; hush()
                vm.exec { val g = cornerDone(t, b, a); SoundFx.play(Cue.BROOM); vm.popup(RewardPopup("${t}好了", "五分鐘就是五分鐘，其他的明天再說。", "broom", "#A5D68A", g, "家")) }
                pick = ""; start = 0L
            }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "check", big = true)
            NookButton("換一個角落", { hush(); pick = ""; start = 0L }, Modifier.fillMaxWidth().padding(top = 6.dp), kind = ButtonKind.GHOST)
        }
        if (done.isNotEmpty()) {
            SectionHeader("整理過的 ${done.size} 個角落")
            done.sortedByDescending { it.at }.take(20).forEach { c ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.surface).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    c.images.take(2).forEach { i -> Pic(i, Modifier.padding(end = 6.dp).size(58.dp).clip(RoundedCornerShape(16.dp)), edge = 220) }
                    if (c.images.isEmpty()) LifaIcon("broom", null, Modifier.padding(horizontal = 8.dp), size = 30.dp)
                    Column(Modifier.weight(1f)) { Text(c.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(TimeUtil.friendly(c.at)) }
                    NookButton("刪掉", { vm.delete(c) }, kind = ButtonKind.GHOST, small = true)
                }
            }
        }
    }
}

@Composable
private fun Shot(label: String, uri: String, modifier: Modifier, onPick: () -> Unit) {
    val p = LifaTheme.colors
    Box(modifier.aspectRatio(1f).clip(RoundedCornerShape(24.dp)).background(p.surface2).clickable(role = Role.Button, onClick = onPick), contentAlignment = Alignment.Center) {
        if (uri.isNotBlank()) Pic(uri, Modifier.fillMaxSize(), edge = 480, description = label) else Column(horizontalAlignment = Alignment.CenterHorizontally) { LifaIcon("camera", null, size = 30.dp); Hint(label) }
    }
}

// ───────────────────────────── 修繕 ─────────────────────────────

private val STATES = listOf("watch" to "先觀察", "told" to "已經說了", "date" to "約好時間", "done" to "修好了")

private fun LazyListScope.repairs(list: List<RecordEntity>, onAdd: () -> Unit, onOpen: (String) -> Unit) {
    item(key = "rlead") { LeadCard("wrench", "修繕紀錄", "漏水、破洞、水壓怪怪的，先拍照加日期。要跟人說的時候，直接整理成一頁。", LifaTheme.colors.wood) }
    if (list.isEmpty()) item { EmptyState("沒有要修的東西。發現的時候再來就好。", icon = "wrench") }
    list.sortedBy { if (it.state == "done") 1 else 0 }.forEach { r ->
        item(key = r.id) {
            val p = LifaTheme.colors
            LifaCard(onClick = { onOpen(r.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (r.images.isNotEmpty()) Pic(r.images.first(), Modifier.size(72.dp).clip(RoundedCornerShape(20.dp)), edge = 220) else LifaIcon("wrench", null, Modifier.padding(12.dp), size = 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                        Hint(listOf(r.d("where"), "第一次發現 ${TimeUtil.friendly(r.at)}").filter { it.isNotBlank() }.joinToString("・"))
                        TagChip(STATES.firstOrNull { it.first == r.state }?.second ?: "先觀察", Modifier.padding(top = 6.dp), accent = if (r.state == "done") p.leaf else p.star)
                    }
                }
            }
        }
    }
    item { AddTile("記一個要修的地方", onAdd) }
}

@Composable
private fun RepairEditor(vm: LifaViewModel, r: RecordEntity, isNew: Boolean, onClose: () -> Unit) {
    CrudSheet(
        if (isNew) "要修的地方" else "編輯", listOf(FieldSpec.Text("title", "哪裡怎麼了", required = true, placeholder = "例如：浴室天花板滴水"), FieldSpec.Text("where", "位置"), FieldSpec.Date("at", "第一次發現"), FieldSpec.Picture("pic", "照片", round = false), FieldSpec.Text("body", "說明", multiline = true)),
        mapOf("title" to r.title, "where" to r.d("where"), "at" to (TimeUtil.dateOf(r.at) ?: TimeUtil.today()).toString(), "pic" to r.images.firstOrNull().orEmpty(), "body" to r.body),
        onDismiss = onClose, icon = "wrench", isNew = isNew,
        onSave = { v ->
            val pic = v.str("pic"); val day = v.str("at").ifBlank { TimeUtil.todayKey() }
            vm.save(r.with("where" to v.str("where")).copy(title = v.str("title").trim(), body = v.str("body"), at = "${day}T12:00:00+08:00", images = if (pic.isBlank()) r.images.drop(1) else listOf(pic) + r.images.filter { it != pic }.drop(if (r.images.firstOrNull() == pic || r.images.isEmpty()) 0 else 1)), v.str("title").trim()); null
        },
        onDelete = if (isNew) null else ({ vm.delete(r) }),
    )
}

/** 一件要修的事：進度、更多照片、一行一行的經過，還有可以傳給房東或叔叔的一頁。 */
@Composable
private fun RepairSheet(vm: LifaViewModel, r: RecordEntity, onEdit: () -> Unit, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    val snapper = rememberSnapper()
    var line by app.everley.lifaos.ui.components.rememberDraft("fix:${r.id}")
    val log = r.d("log").lines().filter { it.isNotBlank() }
    TeaSheet(onClose) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("進度", style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(bottom = 6.dp))
            ChoiceChipRow(STATES.map { ChipOption(it.first, it.second) }, r.state, { k -> vm.save(r.with("log" to (log + "${TimeUtil.todayKey()}　${STATES.first { it.first == k }.second}").joinToString("\n")).copy(state = k)) })
            Column(Modifier.padding(top = 14.dp).snap(snapper).clip(RoundedCornerShape(22.dp)).background(Color(0xFFFFFDF6)).padding(18.dp)) {
                Text(r.title, style = MaterialTheme.typography.headlineSmall, color = Color(0xFF4A3A2C))
                Text(listOf(r.d("where"), "第一次發現：${TimeUtil.dateOf(r.at)}", "目前：${STATES.firstOrNull { it.first == r.state }?.second.orEmpty()}").filter { it.isNotBlank() }.joinToString("\n"), style = MaterialTheme.typography.bodyMedium, color = Color(0xFF7A6650), modifier = Modifier.padding(top = 4.dp))
                if (r.body.isNotBlank()) Text(r.body, style = MaterialTheme.typography.bodyLarge, color = Color(0xFF4A3A2C), modifier = Modifier.padding(top = 10.dp))
                r.images.chunked(2).forEach { row -> Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { Pic(it, Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(14.dp)).viewable(r.images, r.images.indexOf(it), r.title), edge = 820) }; if (row.size == 1) Spacer(Modifier.weight(1f)) } }
                if (log.isNotEmpty()) { Text("經過", style = MaterialTheme.typography.titleMedium, color = Color(0xFF4A3A2C), modifier = Modifier.padding(top = 12.dp)); log.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF4A3A2C)) } }
            }
            PhotoStrip(r.images, { vm.save(r.copy(images = it)) }, Modifier.padding(top = 12.dp))
            TeaField(line, { line = it }, "今天發生什麼？例如：叔叔說週六來看", Modifier.fillMaxWidth().padding(top = 12.dp), onSend = { if (line.isNotBlank()) { vm.save(r.with("log" to (log + "${TimeUtil.todayKey()}　${line.trim()}").joinToString("\n"))); line = "" } })
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("加一行", { if (line.isNotBlank()) { vm.save(r.with("log" to (log + "${TimeUtil.todayKey()}　${line.trim()}").joinToString("\n"))); line = "" } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "plus", enabled = line.isNotBlank())
                NookButton("編輯", onEdit, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "edit")
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("傳成圖片", { co.launch { snapper.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, "修繕_${r.title}"), "image/png", r.title) } } }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "image")
                NookButton("存成 PDF", { co.launch { snapper.bitmap()?.let { ShareOut.send(ctx, pdfOf(ctx, listOf(it), "修繕_${r.title}.pdf"), "application/pdf", r.title) } } }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "scroll")
            }
            Hint("租屋的話，房東說好會修卻一直沒修，可以先寫清楚一個期限再通知。過了期限，自己找人修的錢可以跟房東請求或從房租扣。先把照片、日期和對話都留好。", Modifier.padding(top = 12.dp))
        }
    }
}

// ───────────────────────────── 新家 ─────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewHome(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val meta = vm.recs("meta").firstOrNull { it.id == "newhome" } ?: RecordEntity("newhome", "meta")
    val visits = vm.recs("visit")
    val led by vm.ledger.collectAsStateWithLifecycle()
    val accounts = vm.rows("accounts") { it.accountDao().observeAll() }
    val jar = accounts.firstOrNull { "夢想" in it.name } ?: accounts.firstOrNull { it.kind == "hotel" }
    val saved = jar?.let { led.balances[it.id] } ?: 0L
    var edit by remember { mutableStateOf(false) }
    var visit by remember { mutableStateOf<RecordEntity?>(null) }
    val must = meta.d("must").split('、').filter { it.isNotBlank() }
    val nice = meta.d("nice").split('、').filter { it.isNotBlank() }
    val rent = meta.d("rent").toLongOrNull() ?: 0L
    val dep = meta.d("dep").toLongOrNull() ?: 2L
    val move = meta.d("move").toLongOrNull() ?: 0L
    val stuff = meta.d("stuff").toLongOrNull() ?: 0L
    val fee = meta.d("fee").toLongOrNull() ?: 0L
    val total = rent * (dep + 1) + move + stuff + fee
    fun flip(k: String, list: List<String>, x: String) = vm.save(meta.with(k to (if (x in list) list - x else list + x).joinToString("、")))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LeadCard("home", "新家基金", if (total > 0) "第一個月總共要準備 ${GameMath.formatNt(total)}" else "先填一個大概的房租就能算", p.star) {
            if (total > 0) {
                LifaProgressBar((saved.toFloat() / total).coerceIn(0f, 1f), Modifier.padding(top = 12.dp), color = p.star, height = 12.dp)
                Text("${jar?.name ?: "夢想"}罐子裡有 ${GameMath.formatNt(saved)}" + if (saved < total) "，還差 ${GameMath.formatNt(total - saved)}" else "，夠了", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 6.dp))
                listOf("第一個月房租" to rent, "押金 $dep 個月" to rent * dep, "仲介費" to fee, "搬家" to move, "基本的東西" to stuff).filter { it.second > 0 }.forEach { (k, n) -> Row(Modifier.padding(top = 4.dp)) { Text(k, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.weight(1f)); Text(GameMath.formatNt(n), style = MaterialTheme.typography.bodyMedium, color = p.ink) } }
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton(if (total > 0) "改數字" else "填一下數字", { edit = true }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "calc")
                NookButton("看罐子", { scope.open("wallet") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "jar")
            }
            Hint("住宅的押金，法律定的上限是兩個月房租。", Modifier.padding(top = 8.dp))
        }
        LifaCard {
            Text("一定要有", style = MaterialTheme.typography.titleMedium, color = p.ink)
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { (HouseBook.must + must).distinct().forEach { x -> Chip(x, x in must, { flip("must", must, x) }) } }
            Text("有的話更好", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 14.dp))
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { (HouseBook.nice + nice).distinct().forEach { x -> Chip(x, x in nice, { flip("nice", nice, x) }) } }
            var own by rememberSaveable { mutableStateOf("") }
            TeaField(own, { own = it }, "自己加一個條件", Modifier.fillMaxWidth().padding(top = 12.dp), onSend = { if (own.isNotBlank()) { flip("nice", nice, own.trim()); own = "" } }, background = p.surface2)
        }
        SectionHeader("看過的房子")
        visits.sortedByDescending { it.num }.forEach { h ->
            val ok = h.d("ok").split('、').filter { it.isNotBlank() }
            LifaCard(onClick = { visit = h }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (h.images.isNotEmpty()) Pic(h.images.first(), Modifier.size(76.dp).clip(RoundedCornerShape(20.dp)), edge = 220) else LifaIcon("home", null, Modifier.padding(12.dp), size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(h.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                        Hint("${if (h.num2 > 0) GameMath.formatNt(h.num2.toLong()) + "・" else ""}必要條件 ${must.count { it in ok }}/${must.size}・加分 ${nice.count { it in ok }}/${nice.size}")
                        if (must.isNotEmpty() && must.all { it in ok }) TagChip("必要的都有", Modifier.padding(top = 6.dp), icon = "check", accent = p.leaf)
                    }
                }
            }
        }
        AddTile("記一間看過的", { visit = RecordEntity(TimeUtil.newId("vi"), "visit") })
    }
    if (edit) CrudSheet(
        "搬家要準備多少", listOf(FieldSpec.Number("rent", "一個月房租", max = 999_999.0), FieldSpec.Number("dep", "押金幾個月", max = 2.0, hint = "最多兩個月"), FieldSpec.Number("fee", "仲介費", max = 999_999.0, hint = "沒有找仲介就填 0"), FieldSpec.Number("move", "搬家費", max = 999_999.0), FieldSpec.Number("stuff", "一開始要買的東西", max = 999_999.0)),
        mapOf("rent" to rent.toInt(), "dep" to dep.toInt(), "fee" to fee.toInt(), "move" to move.toInt(), "stuff" to stuff.toInt()), onDismiss = { edit = false }, icon = "calc", isNew = false,
        onSave = { v -> vm.save(meta.with("rent" to "${v.int("rent")}", "dep" to "${v.int("dep")}", "fee" to "${v.int("fee")}", "move" to "${v.int("move")}", "stuff" to "${v.int("stuff")}"), "新家基金"); null },
    )
    visit?.let { h ->
        val new = visits.none { it.id == h.id }
        CrudSheet(
            if (new) "看過的房子" else "編輯", listOf(FieldSpec.Picture("pic", "照片"), FieldSpec.Text("title", "叫它什麼", required = true, placeholder = "例如：公園旁邊三樓"), FieldSpec.Number("rent", "房租", max = 999_999.0), FieldSpec.Chips("ok", "有哪些", (must + nice).ifEmpty { HouseBook.must + HouseBook.nice }.map { Option(it, it) }), FieldSpec.Number("like", "喜歡的程度（0–10）", max = 10.0), FieldSpec.Text("body", "感覺", multiline = true)),
            mapOf("pic" to h.images.firstOrNull().orEmpty(), "title" to h.title, "rent" to h.num2.toInt(), "ok" to h.d("ok").split('、').filter { it.isNotBlank() }, "like" to h.num.toInt(), "body" to h.body), onDismiss = { visit = null }, icon = "home", isNew = new,
            onSave = { v -> vm.save(h.with("ok" to v.list("ok").joinToString("、")).copy(title = v.str("title").trim(), num = v.int("like").toDouble(), num2 = v.int("rent").toDouble(), body = v.str("body"), images = listOf(v.str("pic")).filter { it.isNotBlank() }, at = h.at.ifBlank { TimeUtil.nowIso() }), v.str("title").trim()); null },
            onDelete = if (new) null else ({ vm.delete(h) }),
        )
    }
}

// ───────────────────────────── 留給她們的盒子 ─────────────────────────────

private fun LazyListScope.letterBox(list: List<RecordEntity>, onOpen: (RecordEntity?) -> Unit) {
    item(key = "blead") { LeadCard("box", "留給她們的盒子", "每天的小事、照片、想說的話，先放在這裡，等她們回來一起看。", LifaTheme.colors.sakura) { if (list.isNotEmpty()) TagChip("放了 ${list.size} 封", Modifier.padding(top = 10.dp), icon = "mail") } }
    item { AddTile("放一件今天的事進去", { onOpen(null) }) }
    list.sortedByDescending { it.at }.forEach { l ->
        item(key = l.id) {
            val p = LifaTheme.colors
            LifaCard(onClick = { onOpen(l) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (l.images.isNotEmpty()) Pic(l.images.first(), Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)), edge = 220) else LifaIcon("mail", null, Modifier.padding(10.dp), size = 34.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(l.body.lineSequence().firstOrNull().orEmpty().ifBlank { "一張照片" }, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis); Hint("給${l.tag}・${TimeUtil.friendly(l.at)}") }
                }
            }
        }
    }
}

@Composable
private fun LetterSheet(vm: LifaViewModel, l: RecordEntity, isNew: Boolean, onClose: () -> Unit) {
    val p = LifaTheme.colors
    var to by rememberSaveable(l.id) { mutableStateOf(l.tag.ifBlank { "兩個人" }) }
    val dk = "box:" + if (isNew) "new" else l.id
    var t by app.everley.lifaos.ui.components.rememberDraft(dk, l.body)
    var pics by rememberSaveable(l.id) { mutableStateOf(l.images) }
    TeaSheet(onClose) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(if (isNew) "放進盒子裡" else TimeUtil.friendly(l.at), style = MaterialTheme.typography.titleLarge, color = p.ink)
            ChoiceChipRow(listOf(ChipOption("兩個人", "給兩個人", "two"), ChipOption("媽媽", "給媽媽", "heart"), ChipOption("阿姨", "給阿姨", "flower")), to, { to = it }, Modifier.padding(top = 10.dp))
            TeaField(t, { t = it }, "今天吃了什麼、毛孩做了什麼、想跟她們說的一句話……", Modifier.fillMaxWidth().padding(top = 12.dp), lines = 6)
            PhotoStrip(pics, { pics = it }, Modifier.padding(top = 12.dp))
            NookButton(if (isNew) "放進去" else "收好", { vm.save(l.copy(tag = to, body = t.trim(), images = pics, at = l.at.ifBlank { TimeUtil.nowIso() }), "盒子"); app.everley.lifaos.ui.components.Drafts.clear(dk); onClose() }, Modifier.fillMaxWidth().padding(top = 16.dp), kind = ButtonKind.SAKURA, icon = "box", big = true, enabled = t.isNotBlank() || pics.isNotEmpty())
            if (!isNew) NookButton("拿掉這一封", { vm.delete(l); onClose() }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "x")
        }
    }
}

// ───────────────────────────── 兩個人的小事 ─────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DuoTab(vm: LifaViewModel) {
    val p = LifaTheme.colors
    val list = vm.recs(Rec.DUOTASK)
    val open = list.filter { it.state != "done" }
    val done = list.filter { it.state == "done" }
    var own by rememberSaveable { mutableStateOf("") }
    fun add(t: String) = vm.save(RecordEntity(TimeUtil.newId("du"), Rec.DUOTASK, title = t, body = HouseBook.duoReward.random(), at = TimeUtil.nowIso()), t)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LeadCard("two", "和弟弟的小事", "兩個人都打勾才算完成，獎勵是一起做點什麼。", p.orange)
        open.forEach { d ->
            LifaCard(accent = p.orange) {
                Text(d.title, style = MaterialTheme.typography.titleLarge, color = p.ink)
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(true to "我做了", false to "弟弟做了").forEach { (me, n) ->
                        val on = d.d(if (me) "me" else "bro") == "1"
                        NookButton(n, { vm.exec { duoTick(d.id, me)?.let { g -> SoundFx.play(Cue.FANFARE); vm.popup(RewardPopup("兩個人都好了", "可以${d.body}了。", "two", "#F9B27C", g, "和弟弟的小事")) } ?: SoundFx.play(Cue.STAMP) } }, Modifier.weight(1f), kind = if (on) ButtonKind.LEAF else ButtonKind.SOFT, icon = if (on) "check" else null)
                    }
                }
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { TagChip(d.body, icon = "gift", accent = p.star); Spacer(Modifier.weight(1f)); NookButton("換一個獎勵", { vm.save(d.copy(body = HouseBook.duoReward.filter { it != d.body }.random())) }, kind = ButtonKind.GHOST, small = true); NookButton("不做了", { vm.delete(d) }, kind = ButtonKind.GHOST, small = true) }
            }
        }
        LifaCard {
            Text("加一件", style = MaterialTheme.typography.titleMedium, color = p.ink)
            TeaField(own, { own = it }, "例如：一起把客廳的箱子拆掉", Modifier.fillMaxWidth().padding(top = 8.dp), onSend = { if (own.isNotBlank()) { add(own.trim()); own = "" } }, background = p.surface2)
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { HouseBook.duoAsk.filter { a -> open.none { it.title == a } }.forEach { a -> Chip(a, false, { add(a) }, icon = "plus") } }
        }
        if (done.isNotEmpty()) { SectionHeader("一起做完的 ${done.size} 件"); done.sortedByDescending { it.until }.take(12).forEach { d -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(p.surface).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("check", null, size = 18.dp, tint = p.leaf); Spacer(Modifier.width(8.dp)); Text(d.title, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f)); Hint(TimeUtil.friendly(d.until)) } } }
    }
}
