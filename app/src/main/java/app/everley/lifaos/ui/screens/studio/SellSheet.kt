// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/SellSheet.kt
package app.everley.lifaos.ui.screens.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.*
import app.everley.lifaos.net.*
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.RewardPopup
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Lang
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.growth.SayButton
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime

internal val D_STATES = listOf("想法", "草稿", "上色", "上架", "保留", "賣出")
private val PAYS = listOf("賣貨便", "duidui", "轉帳", "PayPal", "無卡", "其他")
private fun hms(ms: Long): String { val s = (ms / 1000).coerceAtLeast(0); return if (s >= 86400) "${s / 86400} 天 ${s % 86400 / 3600} 小時" else "%02d:%02d:%02d".format(s / 3600, s % 3600 / 60, s % 60) }

/** 作品資料：填這一次，貼文、留言樓、結標訊息、圖鑑都從這裡來。 */
@Composable
internal fun DesignSheet(vm: LifaViewModel, d: RecordEntity, onSold: (RecordEntity) -> Unit = {}, onClose: () -> Unit) {
    val k = Adopt.kind(d); val fresh = d.title.isBlank() && d.d("sp").isBlank()
    CrudSheet(
        d.title.ifBlank { "第 ${d.sortOrder + 1} 隻" },
        listOf(
            FieldSpec.Picture("pic", "圖", round = false), FieldSpec.Pick("sp", "哪一種", Adopt.KINDS.map { Option(it.key, it.zh) }), FieldSpec.Text("no", "編號", placeholder = "例如：023"), FieldSpec.Text("title", "名字或代號"), FieldSpec.Pick("state", "狀態", D_STATES.map { Option(it, it) }),
            FieldSpec.Pick("way", "怎麼賣", listOf(Option("sale", "直售"), Option("bid", "競標"))), FieldSpec.Number("price", "售價，或起標價", max = 1_000_000.0), FieldSpec.Number("cap", "攔截價", max = 1_000_000.0, hint = "競標才用；空著就不寫"),
            FieldSpec.Text("idea", "意念", placeholder = "幻絨才有，空著就不寫"), FieldSpec.Text("body", "筆記", multiline = true), FieldSpec.Text("dex", "圖鑑連結"), FieldSpec.Number("hours", "畫了幾小時", decimals = 1, max = 999.0), FieldSpec.Text("buyer", "買家"), FieldSpec.Pick("pay", "付款方式", PAYS.map { Option(it, it) }),
        ),
        mapOf("pic" to d.images.firstOrNull().orEmpty(), "sp" to k.key, "no" to d.d("no"), "title" to d.title, "state" to d.state, "way" to d.d("way").ifBlank { "sale" }, "price" to d.num2, "cap" to (d.d("cap").toDoubleOrNull() ?: 0.0), "idea" to d.d("idea"), "body" to d.body, "dex" to d.d("dex"), "hours" to d.num, "buyer" to d.d("buyer"), "pay" to d.d("pay").ifBlank { "轉帳" }),
        onDismiss = onClose, icon = "palette", isNew = false, form = "design", fill = fresh, recall = setOf("sp", "way", "price", "cap", "pay"), note = if (fresh) "先填種類、名字和價格就能用，其他想到再補。" else "",
        onSave = { v ->
            val sold = v.str("state") == "賣出"; val was = d.state == "賣出"
            val x = d.copy(images = listOf(v.str("pic")).filter { it.isNotBlank() }, title = v.str("title").trim(), state = v.str("state").ifBlank { "想法" }.let { if (sold && !was) "上架" else it }, num2 = v.num("price"), num = v.num("hours"), body = v.str("body").trim())
                .with("sp" to v.str("sp"), "no" to v.str("no").trim(), "way" to v.str("way"), "cap" to v.num("cap").let { if (it > 0) "${it.toLong()}" else "" }, "idea" to v.str("idea").trim(), "dex" to v.str("dex").trim(), "buyer" to v.str("buyer").trim(), "pay" to v.str("pay"))
            when { v.num("cap") > 0 && v.str("way") == "bid" && v.num("cap") <= v.num("price") -> "攔截價要比起標價高"; else -> { vm.exec { save(x); if (sold && !was) sellDone(x.id, x.d("buyer"), x.num2, "", x.d("pay"), false) }; if (sold && !was) onSold(x); null } }
        },
        onDelete = { vm.delete(d) },
    )
}

/** 一隻設計的整條路：文案、競標、收款和交件。 */
@Composable
internal fun SellSheet(vm: LifaViewModel, id: String, start: String = "", onClose: () -> Unit) {
    val p = LifaTheme.colors; val all = vm.recs(Rec.DESIGN); val d = all.firstOrNull { it.id == id }; val launches = vm.recs(St.LAUNCH); val bids = vm.recs(St.BID).filter { it.refId == id }.sortedByDescending { it.num }; val metas = vm.recs("meta"); val set = metas.firstOrNull { it.id == Adopt.SET } ?: RecordEntity(Adopt.SET, "meta"); val tpls = vm.recs(Adopt.TPL)
    if (d == null) return
    val sold = d.state == "賣出"; var tab by rememberSaveable(id) { mutableStateOf(start.ifBlank { if (sold && Sell.step(d) != Sell.SENT) "pay" else if (d.d("way") == "bid" && d.state == "上架") "bid" else "text" }) }; var edit by remember { mutableStateOf(false) }; var win by remember { mutableStateOf<RecordEntity?>(null) }
    TeaSheet(onClose) { Column(Modifier.verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (d.images.isNotEmpty()) Pic(d.images.first(), Modifier.size(62.dp).clip(RoundedCornerShape(18.dp)), edge = 200) else LifaIcon("palette", null, size = 46.dp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(Adopt.name(d), style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(listOf(Adopt.kind(d).zh, if (sold) "${Adopt.nt(Adopt.total(d))}・${Sell.STEPS.firstOrNull { it.first == Sell.step(d) }?.second.orEmpty()}" else (if (d.d("way") == "bid") "競標 " else "直售 ") + Adopt.nt(d.num2)).joinToString("・")) }
            IconCircleButton("edit", "改作品資料", { edit = true }, size = 44.dp, background = p.surface2)
        }
        SegTabs(listOf(ChipOption("text", "文案"), ChipOption("bid", if (bids.isEmpty()) "競標" else "競標 ${bids.size}"), ChipOption("pay", if (sold) "收款" else "成交")), tab, { tab = it }, Modifier.padding(vertical = 12.dp))
        when (tab) { "bid" -> BidPane(vm, d, launches, bids) { win = it }; "pay" -> PayPane(vm, d, all, set, tpls) { win = bids.firstOrNull() ?: RecordEntity("", St.BID, d.d("buyer"), num = d.num2) }; else -> TextPane(vm, d, all, set, tpls, launches, bids) }
    } }
    if (edit) DesignSheet(vm, d, { tab = "pay" }) { edit = false }
    win?.let { w -> CrudSheet("成交", listOf(FieldSpec.Text("buyer", "誰帶走了", required = true), FieldSpec.Number("price", "多少錢", max = 9_999_999.0), FieldSpec.Pick("lic", "授權", listOf(Option("own", "買斷"), Option("biz", "商斷（價格 ×2）"))), FieldSpec.Pick("where", "在哪裡喊的", listOf("Facebook", "Discord", "私訊", "其他").map { Option(it, it) }), FieldSpec.Pick("pay", "怎麼付", PAYS.map { Option(it, it) })),
        mapOf("buyer" to w.title, "price" to w.num, "lic" to d.d("lic").ifBlank { "own" }, "where" to "Discord", "pay" to d.d("pay").ifBlank { "轉帳" }), { win = null },
        { v -> if (v.num("price") <= 0) "先寫價格" else { vm.exec { sellDone(d.id, v.str("buyer"), v.num("price"), v.str("where"), v.str("pay"), v.str("lic") == "biz") }; SoundFx.play(Cue.STAMP); LifaMessenger.banner("${Adopt.name(d)}找到主人了", "成交", "seal"); tab = "pay"; null } }, icon = "seal", isNew = true, note = "客戶名片、歸屬和授權會一起寫好。錢等真的收到才進帳本。") }
}

@Composable
private fun CopyCard(t: String, title: String, sub: String, body: String, onEdit: (() -> Unit)? = null) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; var open by rememberSaveable(t) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(26.dp)).background(p.surface).clickable { open = !open; SoundFx.play(if (open) Cue.FOLD_OPEN else Cue.FOLD_CLOSE) }.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(sub) }; if (onEdit != null) IconCircleButton("edit", "改這個模板", onEdit, size = 40.dp, background = Color.Transparent, tint = p.ink3); NookButton("複製", { app.everley.lifaos.ui.components.ShareOut.copy(ctx, body, title) }, kind = ButtonKind.LEAF, icon = "copy", small = true) }
        androidx.compose.foundation.text.selection.SelectionContainer { androidx.compose.material3.Text(body, style = MaterialTheme.typography.bodyMedium, color = p.ink2, maxLines = if (open) 200 else 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp)) }
    }
}

@Composable
private fun TextPane(vm: LifaViewModel, d: RecordEntity, all: List<RecordEntity>, set: RecordEntity, tpls: List<RecordEntity>, launches: List<RecordEntity>, bids: List<RecordEntity>) {
    val mode = d.d("way").ifBlank { "sale" }; val end = if (mode == "bid") Sell.auction(d, launches, bids).end else null; val h = LocalDateTime.now().hour; val g = Sell.together(d, all); var edit by remember { mutableStateOf<Adopt.Tpl?>(null) }
    SegTabs(listOf(ChipOption("sale", "直售"), ChipOption("bid", "競標")), mode, { m -> vm.save(d.with("way" to m)) }, Modifier.padding(bottom = 10.dp))
    val miss = listOf("名字" to d.title.isBlank(), "價格" to (d.num2 <= 0), "攔截價" to (mode == "bid" && d.d("cap").isBlank())).filter { it.second }.map { it.first }
    if (miss.isNotEmpty()) Hint("還沒填：${miss.joinToString("、")}。空著的那一行不會出現。", Modifier.padding(bottom = 10.dp))
    Adopt.TPLS.filter { it.mode == "all" || it.mode == mode }.filter { it.key !in setOf("win", "hand") || d.state == "賣出" }.forEach { t -> val own = tpls.firstOrNull { it.id == "at_${t.key}" }?.body.orEmpty(); CopyCard(t.key, t.zh, t.where + if (own.isNotBlank()) "・你改過的版本" else "", Adopt.text(t.key, d, set, own, end, h, g)) { edit = t } }
    val ctx = LocalContext.current; var gem by remember { mutableStateOf("") }; val post = if (mode == "bid") "fb_bid" else "fb_sale"; val body = Adopt.text(post, d, set, tpls.firstOrNull { it.id == "at_$post" }?.body.orEmpty(), end, h)
    if (app.everley.lifaos.net.Gem.on(ctx)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("翻成英文給海外買家", { gem = "把這篇售設貼文翻成自然的英文，保留段落、價格和規則，不要增加內容。只給英文。" }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "globe", small = true); NookButton("想三句開頭", { gem = "替這篇售設貼文想三句不同語氣的開頭，每句三十字以內，照設計本身寫，不要誇大。" }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "sparkle", small = true) }
    if (gem.isNotBlank()) app.everley.lifaos.ui.screens.care.GemSheet(vm, app.everley.lifaos.net.Gem.Kind.COPY, gem, body) { gem = "" }
    edit?.let { TplSheet(vm, it, tpls) { edit = null } }
}

@Composable
private fun BidPane(vm: LifaViewModel, d: RecordEntity, launches: List<RecordEntity>, bids: List<RecordEntity>, onWin: (RecordEntity) -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val now = rememberNow(d.state != "賣出"); val at = java.time.Instant.ofEpochMilli(now).atZone(TimeUtil.zone).toLocalDateTime(); val s = Sell.auction(d, launches, bids, at); val cap = d.d("cap").toDoubleOrNull() ?: 0.0
    var who by rememberSaveable(d.id) { mutableStateOf("") }; var much by rememberSaveable(d.id) { mutableStateOf("") }; val v = much.toDoubleOrNull() ?: 0.0; val err = Auction.check(v, d.num2, cap, s.top?.num)
    LifaCard(accent = if (s.over) p.leaf else p.star) {
        Text(if (d.state == "賣出") "已經結標" else if (s.hit) "碰到攔截價，直接結標" else if (s.over) "時間到，結標了" else if (s.end == null) "還沒有人出價" else "離結標", style = MaterialTheme.typography.labelLarge, color = p.ink2)
        if (s.end != null && !s.over && d.state != "賣出") BigNumber(hms(java.time.Duration.between(at, s.end).toMillis())) else s.top?.let { BigNumber(Adopt.nt(it.num)) }
        Text(listOf(s.end?.let { Adopt.day(it) } ?: "第一個人出價之後開始算 24 小時", if (s.more > 0) "已經延長 ${s.more} 次" else "").filter { it.isNotBlank() }.joinToString("・"), style = MaterialTheme.typography.bodyMedium, color = p.ink2)
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { TagChip("起標 ${Adopt.nt(d.num2)}", icon = "flag"); if (cap > 0) TagChip("攔截 ${Adopt.nt(cap)}", icon = "target"); s.top?.let { TagChip(it.title, icon = "crown", accent = p.star) } }
        if (s.top != null && d.state != "賣出") Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("複製現況", { app.everley.lifaos.ui.components.ShareOut.copy(ctx, "🌠 【${Adopt.kind(d).zh}｜${Adopt.name(d)}】\n目前最高：${s.top.title}　${Adopt.nt(s.top.num)}\n" + (if (s.over) "已經結標，感謝大家參與！" else "結標時間${if (s.more > 0) "延長到" else "："}${s.end?.let { Adopt.day(it) }}"), "競標現況") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "copy", small = true)
            NookButton("得標", { onWin(s.top) }, Modifier.weight(1f), kind = if (s.over) ButtonKind.LEAF else ButtonKind.GHOST, icon = "seal", small = true)
        }
    }
    if (d.state != "賣出" && !s.over) {
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { TeaField(who, { who = it.take(30) }, "誰", Modifier.weight(1f)); TeaField(much, { much = it.filter { c -> c.isDigit() }.take(7) }, "多少", Modifier.weight(1f), number = true) }
        Row(Modifier.padding(top = 8.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { val base = s.top?.num ?: (d.num2 - Auction.STEP); listOf(1, 2, 3, 5).forEach { n -> val x = base + n * Auction.STEP; if (cap <= 0 || x < cap) Chip(Adopt.nt(x), v == x, { much = "${x.toLong()}" }) }; if (cap > 0) Chip("攔截 ${Adopt.nt(cap)}", v == cap, { much = "${cap.toLong()}" }, icon = "target") }
        if (much.isNotBlank() && err.isNotBlank()) Hint(err, Modifier.padding(top = 6.dp))
        NookButton("記下這一口", { val n = who; vm.exec { val r = bidAdd(d.id, n, v) ?: return@exec; if (r.hit) LifaMessenger.banner("碰到攔截價，結標了", "競標", "seal") else if (r.more > s.more) LifaMessenger.banner("延長十分鐘，到 ${r.end?.let { Adopt.day(it) }}", "競標", "hourglass") }; who = ""; much = ""; SoundFx.play(Cue.BOUNTY) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "plus", enabled = who.isNotBlank() && err.isBlank())
    }
    bids.forEachIndexed { i, x -> ListRow("${x.title}　${Adopt.nt(x.num)}", Modifier.padding(top = 8.dp), subtitle = TimeUtil.friendly(x.at), icon = if (i == 0) "crown" else "bells", menu = listOf(QuickItem("刪掉這筆", "x") { vm.undoable("刪掉這筆出價", "bells") { delete(x); bidEnd(d.id) } })) }
}

@Composable
private fun PayPane(vm: LifaViewModel, d: RecordEntity, all: List<RecordEntity>, set: RecordEntity, tpls: List<RecordEntity>, onWin: () -> Unit) {
    val p = LifaTheme.colors; val step = Sell.step(d); val h = LocalDateTime.now().hour; var tail by rememberSaveable(d.id) { mutableStateOf(d.d("tail")) }; val g = Sell.together(d, all); var bank by remember { mutableStateOf(false) }
    if (step.isBlank()) { EmptyState("成交之後，匯款資訊、收款和交件都在這裡。", icon = "bells", action = { NookButton("成交了", onWin, kind = ButtonKind.LEAF, icon = "seal") }); return }
    fun own(k: String) = tpls.firstOrNull { it.id == "at_$k" }?.body.orEmpty()
    val i = Sell.STEPS.indexOfFirst { it.first == step }
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { Sell.STEPS.forEachIndexed { n, (_, t) -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(if (n <= i) p.leaf else p.surface2)); Text(t, style = MaterialTheme.typography.labelMedium, color = if (n == i) p.ink else p.ink3, modifier = Modifier.padding(top = 4.dp)) } } }
    if (g.size > 1) Hint("${d.d("buyer")}一起帶走 ${g.size} 隻，訊息合成一則，下面的按鈕也一起動。", Modifier.padding(bottom = 10.dp))
    when (step) {
        Sell.WAIT -> { if (set.d("bank").isBlank()) { NookButton("先填一次匯款帳號", { bank = true }, Modifier.fillMaxWidth().padding(bottom = 10.dp), kind = ButtonKind.LEAF, icon = "lock") }
            CopyCard("pw", "感謝與匯款", "傳給${d.d("buyer")}", Adopt.text("win", d, set, own("win"), null, h, g)); TeaField(tail, { tail = it.filter { c -> c.isDigit() }.take(5) }, "對方說匯好了，後五碼", Modifier.fillMaxWidth(), number = true)
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("他說匯了", { vm.exec { g.forEach { sellStep(it.id, Sell.CHECK, tail) } }; SoundFx.play(Cue.TAP) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "hourglass"); NookButton("收到了", { vm.act("賣出設計", "seal", popup = true, title = "入帳了！") { var o: Gain? = null; g.forEach { sellStep(it.id, Sell.PAID, tail)?.let { x -> o = x } }; o } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "bells") } }
        Sell.CHECK -> { LifaCard { Text(if (d.d("tail").isBlank()) "看看帳戶進來了沒" else "找後五碼 ${d.d("tail")}", style = MaterialTheme.typography.titleLarge, color = p.ink); Text("應該是 ${Adopt.nt(g.sumOf { Adopt.total(it) })}", style = MaterialTheme.typography.bodyLarge, color = p.ink2) }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("還沒", { vm.exec { g.forEach { sellStep(it.id, Sell.WAIT) } } }, Modifier.weight(1f), kind = ButtonKind.GHOST); NookButton("確認收到", { vm.act("賣出設計", "seal", popup = true, title = "入帳了！") { var o: Gain? = null; g.forEach { sellStep(it.id, Sell.PAID)?.let { x -> o = x } }; o } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "bells") } }
        Sell.PAID -> { val a = g.all { it.d("fbg") == "1" }; val b = g.all { it.d("fpng") == "1" }
            listOf(Triple("fbg", "背景圖檔", a), Triple("fpng", "透明圖檔", b)).forEach { (k, t, on) -> Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(20.dp)).background(if (on) p.mix(p.leaf, 0.25f) else p.surface).clickable(role = Role.Checkbox) { SoundFx.play(if (on) Cue.UNCHECK else Cue.CHECK); vm.exec { g.forEach { x -> save(x.with(k to if (on) "" else "1")) } } }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(if (on) "check" else "image", null, size = 26.dp); Text(t, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(start = 12.dp)) } }
            CopyCard("ph", "交件訊息", "跟檔案一起傳", Adopt.text("hand", d, set, own("hand"), null, h, g)); NookButton(if (a && b) "交件了" else "兩個檔案都附上再按", { vm.exec { g.forEach { sellStep(it.id, Sell.SENT) } }; SoundFx.play(Cue.STAMP) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "send", enabled = a && b, big = true) }
        else -> { LifaCard(accent = p.leaf) { Text("都走完了", style = MaterialTheme.typography.titleLarge, color = p.ink); Text(listOf(d.d("host").ifBlank { d.d("buyer") }.let { if (it.isBlank()) "" else "宿主 $it" }, if (d.d("lic") == "biz") "商斷，可以商用" else "買斷，非商用", TimeUtil.dateOf(d.d("sentAt"))?.let { "${it.monthValue}/${it.dayOfMonth} 交件" } ?: "").filter { it.isNotBlank() }.joinToString("・"), style = MaterialTheme.typography.bodyLarge, color = p.ink2) }; Spacer(Modifier.height(10.dp)) }
    }
    if (step == Sell.PAID || step == Sell.SENT) CopyCard("pd", "圖鑑卡", "已經改成已收編", Adopt.text("dex", d, set, own("dex"), null, h))
    if (step != Sell.SENT) NookButton("沒有成交，放回架上", { vm.undoable("放回架上", "refresh") { save(d.copy(state = "上架").with("flow" to "", "buyer" to "", "host" to "", "soldAt" to "", "tail" to "", "hands" to d.d("hands").split("\n").dropLast(1).joinToString("\n"))) } }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "refresh", small = true)
    if (bank) SetSheet(vm, set) { bank = false }
}

/** 帳號與連結：只留在手機裡，不會傳出去 */
@Composable
internal fun SetSheet(vm: LifaViewModel, set: RecordEntity, onClose: () -> Unit) {
    val ks = listOf("bank", "club", "me", "rule", "rulesp", "spch")
    CrudSheet("帳號與連結", listOf(FieldSpec.Text("bank", "匯款帳號", hint = "整行照你想傳的樣子寫。只存在這支手機和你自己的備份檔裡", placeholder = "銀行代碼（銀行名）帳號", multiline = true), FieldSpec.Text("club", "DC 群的名字"), FieldSpec.Text("me", "DC 上的你", hint = "貼文裡「保有展示權利」的那個人"), FieldSpec.Text("rule", "空殼的規則連結"), FieldSpec.Text("rulesp", "物種的規則連結"), FieldSpec.Text("spch", "物種設定頻道")),
        ks.associateWith { Adopt.cfg(set, it) }, onClose, { v -> vm.save(set.copy(updatedAt = TimeUtil.nowIso(), data = set.data + ks.associateWith { v.str(it).trim() })); null }, icon = "lock", isNew = false)
}

/** 改模板：可以改成自己的、回到修過的，也看得到最早那一份 */
@Composable
internal fun TplSheet(vm: LifaViewModel, t: Adopt.Tpl, tpls: List<RecordEntity>, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val own = tpls.firstOrNull { it.id == "at_${t.key}" }; var s by rememberSaveable(t.key) { mutableStateOf(own?.body?.ifBlank { null } ?: Adopt.original(t.key)) }; var old by remember { mutableStateOf(false) }
    val first = remember(t.key) { runCatching { ctx.assets.open("adopt_original.txt").bufferedReader().readText() }.getOrDefault("").split(Regex("—{4,}([^—\\n]+)—{4,}")).drop(1).let { b -> val i = when (t.key) { "win" -> listOf(0); "dex" -> listOf(1, 2, 3); "floor" -> listOf(4); "fb_sale" -> listOf(5, 9); "fb_bid" -> listOf(6, 10); "dc_sale" -> listOf(7, 11); "dc_bid" -> listOf(8, 12); else -> emptyList() }; i.mapNotNull { b.getOrNull(it)?.trim() }.joinToString("\n\n———\n\n") } }
    TeaSheet(onClose) { Column(Modifier.verticalScroll(rememberScrollState())) {
        Text("${t.where}　${t.zh}", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("大括號裡的字會自動換成作品資料。那一格沒填，整行就收起來。", Modifier.padding(vertical = 8.dp))
        if (first.isNotBlank()) SegTabs(listOf(ChipOption("now", "現在用的"), ChipOption("old", "最早那一份")), if (old) "old" else "now", { old = it == "old" }, Modifier.padding(bottom = 10.dp))
        if (old) androidx.compose.material3.Text(first, style = MaterialTheme.typography.bodyMedium, color = p.ink2) else TeaField(s, { s = it }, "", Modifier.fillMaxWidth(), lines = 10)
        if (!old) Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("回到修過的", { s = Adopt.original(t.key); own?.let { vm.delete(it) } }, Modifier.weight(1f), kind = ButtonKind.GHOST, small = true); NookButton("存成我的", { vm.save(RecordEntity("at_${t.key}", Adopt.TPL, t.zh, s, at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso())); SoundFx.play(Cue.STAMP); onClose() }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check", small = true) }
    } }
}

/** 售設：等款項的在最上面，再來是架上的，最後是模板和帳號。 */
@Composable
internal fun SellTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val all = vm.recs(Rec.DESIGN); val bids = vm.recs(St.BID); val launches = vm.recs(St.LAUNCH); val set = vm.recs("meta").firstOrNull { it.id == Adopt.SET } ?: RecordEntity(Adopt.SET, "meta"); val tpls = vm.recs(Adopt.TPL)
    var on by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.substringAfter(":", "")) }; var cfg by remember { mutableStateOf(false) }; var tpl by remember { mutableStateOf<Adopt.Tpl?>(null) }; var fresh by remember { mutableStateOf<RecordEntity?>(null) }
    val wait = Sell.open(all); val shelf = all.filter { it.state == "上架" || it.state == "保留" }.sortedByDescending { it.updatedAt }; val out = all.filter { Sell.step(it) == Sell.SENT }.sortedByDescending { it.d("soldAt").ifBlank { it.updatedAt } }
    val now = rememberNow(shelf.any { it.d("way") == "bid" }, 15_000); val at = java.time.Instant.ofEpochMilli(now).atZone(TimeUtil.zone).toLocalDateTime()
    app.everley.lifaos.ui.components.Thumb("放一隻上架") { fresh = RecordEntity(TimeUtil.newId("ds"), Rec.DESIGN, state = "上架", at = TimeUtil.nowIso()) }
    @Composable fun row(d: RecordEntity, sub: String, hot: Boolean) = ListRow(Adopt.name(d), subtitle = sub, icon = if (hot) "bells" else if (d.d("way") == "bid") "flag" else "palette", onClick = { on = d.id }, trailing = { if (d.images.isNotEmpty()) Pic(d.images.first(), Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)), edge = 160) })
    ScreenList {
        item(key = "tabs") { tabs() }
        if (all.none { it.state in setOf("上架", "保留", "賣出") }) item(key = "no") { EmptyState("把作品資料填一次，Facebook、Discord、留言樓、結標訊息和圖鑑就都寫好了。", icon = "scroll", action = { NookButton("放一隻上架", { fresh = RecordEntity(TimeUtil.newId("ds"), Rec.DESIGN, state = "上架", at = TimeUtil.nowIso()) }, kind = ButtonKind.LEAF, icon = "plus") }) }
        if (wait.isNotEmpty()) { item(key = "wh") { SectionHeader("等款項和交件") }; wait.forEach { d -> item(key = "w${d.id}") { row(d, "${d.d("buyer")}・${Adopt.nt(Adopt.total(d))}・${Sell.STEPS.first { it.first == Sell.step(d) }.second}", true) } } }
        if (shelf.isNotEmpty()) { item(key = "sh") { SectionHeader("架上") }; shelf.forEach { d -> item(key = "s${d.id}") { val s = if (d.d("way") == "bid") Sell.auction(d, launches, bids, at) else null; row(d, Adopt.kind(d).zh + "・" + (if (s == null) "直售 ${Adopt.nt(d.num2)}" else s.top?.let { "${it.title} ${Adopt.nt(it.num)}" + if (s.over) "・結標了" else "・剩 ${hms(java.time.Duration.between(at, s.end).toMillis())}" } ?: "起標 ${Adopt.nt(d.num2)}"), s?.over == true && s.top != null) } } }
        item(key = "th") { SectionHeader("模板") }
        item(key = "tp") { LifaCard { Text("改一次，之後每一隻都照新的寫", style = MaterialTheme.typography.bodyMedium, color = p.ink2); Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Adopt.TPLS.chunked(2).forEach { r -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { r.forEach { t -> NookButton(t.where.take(2).let { if (t.where == "Facebook") "FB " else if (t.where == "Discord") "DC " else "" } + t.zh, { tpl = t }, Modifier.weight(1f), kind = if (tpls.any { it.id == "at_${t.key}" }) ButtonKind.LEAF else ButtonKind.SOFT, small = true) } } } } } }
        item(key = "cfg") { ListRow("帳號與連結", subtitle = if (set.d("bank").isBlank()) "匯款帳號還沒填，只留在這支手機" else "都填好了", icon = "lock", onClick = { cfg = true }) }
        if (out.isNotEmpty()) { item(key = "oh") { SectionHeader("已經有家的") }; out.take(30).forEach { d -> item(key = "o${d.id}") { row(d, listOf(d.d("host").ifBlank { d.d("buyer") }, Adopt.nt(Adopt.total(d)), if (d.d("lic") == "biz") "商斷" else "").filter { it.isNotBlank() }.joinToString("・"), false) } } }
    }
    fresh?.let { DesignSheet(vm, it, { x -> on = x.id }) { fresh = null } }
    if (on.isNotBlank()) SellSheet(vm, on) { on = "" }
    if (cfg) SetSheet(vm, set) { cfg = false }
    tpl?.let { TplSheet(vm, it, tpls) { tpl = null } }
}
