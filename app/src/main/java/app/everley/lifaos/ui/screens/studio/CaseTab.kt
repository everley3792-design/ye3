// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/CaseTab.kt
package app.everley.lifaos.ui.screens.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch

private fun nt(v: Double): String = GameMath.formatNt(Math.round(v))

/** 案件：委託和售設排成同一條線，上面先看輪到你的。 */
@Composable
internal fun CaseTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val ctx = LocalContext.current; var who by rememberSaveable { mutableStateOf("all") }; var ask by remember { mutableStateOf(false) }; var bye by remember { mutableStateOf<Case?>(null) }
    val jobs = vm.rows("bounties") { it.bountyDao().observeAll() }; val ds = vm.recs(Rec.DESIGN); val ex = vm.recs(Rec.COMMX); val la = vm.recs(St.LAUNCH); val all = remember(jobs, ds, ex, la) { Cases.of(jobs, ds, ex, la) }; val l = all.filter { who == "all" || (who == "job") == it.job }; val mine = l.count { it.mine }
    fun go(c: Case) { when {
        c.lane == Lane.BACK -> bye = c
        !c.job && c.lane !in setOf(Lane.LINE, Lane.COLOR) -> scope.open(c.route)
        c.lane == Lane.ASK || c.lane == Lane.SEND || c.lane == Lane.PAY2 -> { if (c.lane == Lane.ASK) scope.open("desk") else scope.open(c.route) }
        c.lane == Lane.PAY1 && c.act == "收到訂金" -> LifaMessenger.ask("「${c.title}」的訂金收到了嗎？", listOf("收到了，記進帳本", "還沒"), who = "工作室") { i -> if (i == 0) vm.exec { caseNext(c) } }
        else -> { SoundFx.play(Cue.RECEIPT); vm.undoable("「${c.title}」：${c.act}", "seal") { caseNext(c) } }
    } }
    app.everley.lifaos.ui.components.Thumb("新的詢問") { ask = true }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "sum") { LifaCard(accent = p.star) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(if (mine == 0) "現在沒有人在等你" else "有 $mine 件輪到你", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("手上 ${l.count { it.lane != Lane.BACK && it.lane != Lane.SHELF }} 件，架上 ${l.count { it.lane == Lane.SHELF }} 隻，還會進來 ${nt(l.filter { it.lane in Lane.PAY1..Lane.SEND && it.lane != Lane.SHELF && it.who.isNotBlank() }.sumOf { it.sum })}") }; NookButton("看板", { scope.open("bounty") }, kind = ButtonKind.GHOST, icon = "pin", small = true) }
            SegTabs(listOf(ChipOption("all", "全部"), ChipOption("job", "委託"), ChipOption("own", "售設")), who, { who = it }, Modifier.padding(top = 10.dp)) } }
        if (l.isEmpty()) item(key = "no") { EmptyState("還沒有案子。有人來問的時候，先丟進來，之後照著按就好。", icon = "seal", action = { NookButton("記一則詢問", { ask = true }, icon = "chat") }) }
        Lane.entries.forEach { ln -> val x = l.filter { it.lane == ln }; if (x.isNotEmpty()) { item(key = "h_${ln.name}") { SectionHeader("${ln.zh} ${x.size}") }; x.forEach { c -> item(key = "c_${c.id}") { CaseRow(c, { scope.open(c.route) }, { scope.open("atelier/job:${c.id}") }) { go(c) } } } } }
        item(key = "sk") { app.everley.lifaos.ui.screens.quests.SkillStrip(scope, "sk_art") }; item(key = "sk2") { app.everley.lifaos.ui.screens.quests.SkillStrip(scope, "sk_caravan") }
    }
    if (ask) CrudSheet("新的詢問", listOf(FieldSpec.Text("who", "誰", required = true, placeholder = "暱稱就好"), FieldSpec.Text("what", "想要什麼", multiline = true, placeholder = "可以直接貼對方的訊息"), FieldSpec.Text("where", "從哪裡來", placeholder = "Threads、Discord……"), FieldSpec.Number("sum", "大概多少（還不知道就空著）")), mapOf("who" to "", "what" to "", "where" to "", "sum" to 0.0), { ask = false },
        { v -> val who1 = v.str("who").trim(); val w = v.str("what").trim(); vm.save(BountyEntity(TimeUtil.newId("bt"), w.lineSequence().firstOrNull().orEmpty().take(24).ifBlank { "${who1}的委託" }, who1, platform = v.str("where").trim(), priceTwd = v.num("sum").toLong(), note = w, updatedAt = TimeUtil.nowIso())); SoundFx.play(Cue.SAVE); null }, icon = "chat", isNew = true)
    bye?.let { c -> var t by remember(c.id) { mutableStateOf(Cases.hello(c)) }; TeaSheet({ bye = null }) { Text("問候${c.who}", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("交件後過一陣子問一聲，不推銷。不想問也沒關係。", Modifier.padding(vertical = 8.dp)); TeaField(t, { t = it }, "", Modifier.fillMaxWidth(), lines = 4); Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("不用問了", { vm.exec { caseVisited(c) }; bye = null }, Modifier.weight(1f), kind = ButtonKind.GHOST, small = true); NookButton("複製，記成問過了", { ShareOut.copy(ctx, t, "問候"); vm.exec { caseVisited(c) }; bye = null }, Modifier.weight(1.4f), kind = ButtonKind.LEAF, icon = "copy", small = true) } } }
}
private operator fun ClosedRange<Lane>.contains(x: Lane) = x.ordinal in start.ordinal..endInclusive.ordinal

@Composable
private fun CaseRow(c: Case, onOpen: () -> Unit, onFile: (() -> Unit)? = null, onGo: () -> Unit) {
    val p = LifaTheme.colors; val n = c.due?.let { TimeUtil.daysBetween(TimeUtil.today(), it).toInt() }
    LifaCard(onClick = onOpen) { Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(if (c.mine) p.mix(p.star, 0.4f) else p.surface2), contentAlignment = Alignment.Center) { if (c.pic.isNotBlank()) Pic(c.pic, Modifier.fillMaxSize(), edge = 200) else LifaIcon(c.lane.icon, null, size = 28.dp) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(c.title, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(c.next, style = MaterialTheme.typography.bodyMedium, color = p.ink2); Hint(listOf(c.who, if (c.sum > 0) nt(c.sum) else "", when { n == null -> ""; n < 0 -> "原訂 ${c.due.monthValue}/${c.due.dayOfMonth}"; n == 0 -> "今天"; else -> "還有 $n 天" }).filter { it.isNotBlank() }.joinToString("・")) }
        if (c.act.isNotBlank()) NookButton(c.act, onGo, kind = ButtonKind.LEAF, small = true) else TagChip("等對方", icon = "hourglass")
    }
        if (c.job && c.lane != Lane.BACK && onFile != null) Row(Modifier.padding(top = 8.dp).clip(RoundedCornerShape(50)).background(p.surface2).clickable { SoundFx.play(Cue.OPEN); onFile() }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("folder", null, size = 18.dp); Text("專案夾", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(start = 6.dp)) } }
}

/** 經營：離目標多遠、一週要幾隻、哪一種賣得好。 */
@Composable
internal fun ShopTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val touch = vm.recs(Rec.DESIGN).hashCode() + vm.recs(St.SET).hashCode() + vm.recs(St.DAY).size; val s by produceState<Shop?>(null, touch) { value = vm.repo.shop() }
    ScreenList {
        item(key = "tabs") { tabs() }
        s?.let { x ->
            item(key = "top") { LifaCard(accent = p.leaf) { Text("這個月收進來", style = MaterialTheme.typography.labelLarge, color = p.ink2); BigNumber(nt(x.income)); LifaProgressBar((x.income / x.goal.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f), Modifier.padding(top = 10.dp), color = p.leaf); Hint("目標 ${nt(x.goal)}" + if (x.coming > 0) "，已經談好還沒收的 ${nt(x.coming)}" else "", Modifier.padding(top = 4.dp)) } }
            item(key = "need") { LifaCard(accent = p.star) { val last = x.weeks < 1.2; val wk = kotlin.math.ceil(x.perWeek).toInt(); val far = x.need > 0 && wk > 7; Text(if (x.need == 0) "這個月到了" else if (far) "目標先縮小一點" else if (last) "下個月一週做 ${kotlin.math.ceil(x.perWeek).toInt()} 隻，就會到目標" else "照現在的成交率，一週做 ${kotlin.math.ceil(x.perWeek).toInt()} 隻", style = MaterialTheme.typography.titleLarge, color = p.ink)
                Text(if (x.need == 0) "剩下的日子可以畫自己的東西，或替下個月留一點存貨。" else if (far) "照現在的單價和成交率，一週要畫超過七隻，太多了。按「改目標」改小，或把單價往上調。" else if (last) "這個月剩幾天而已，先收尾就好。想輕鬆一點，把價格往上調或把目標改小，算式會跟著變。" else "還要上架 ${x.need} 隻，這個月剩 ${"%.1f".format(x.weeks)} 週。做不到也沒關係，把目標改小一點，或把價格往上調，算式會跟著變。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp)); Hint(if (x.based >= 4) "根據最近 90 天的 ${x.based} 隻" else "紀錄還不多，先用試算裡填的數字", Modifier.padding(top = 6.dp)) } }
            item(key = "grid") { LifaCard { val c = listOf(Triple("成交率", "${(x.rate * 100).toInt()}%", "上架的有幾成賣掉"), Triple("平均一隻", nt(x.price), "含商用授權"), Triple("真實時薪", if (x.hourly > 0) nt(x.hourly) else "還沒有", "有記時數的那些"), Triple("在架上", if (x.shelf >= 0) "%.0f 天".format(x.shelf) else "還沒有", "從上架到賣掉"), Triple("這個月工作", "%.1f 小時".format(x.hours), "開工到收工"), Triple("這個月想存", nt(x.save), "收到錢先放一邊"))
                c.chunked(2).forEachIndexed { i, r -> Row(Modifier.fillMaxWidth().padding(top = if (i == 0) 0.dp else 14.dp)) { r.forEach { (a, b, w) -> Column(Modifier.weight(1f)) { Text(a, style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(b, style = MaterialTheme.typography.headlineSmall, color = p.ink); Hint(w) } } } } } }
            if (x.kinds.size > 1) item(key = "kinds") { LifaCard { Text("最近 90 天，哪一種帶來最多錢", style = MaterialTheme.typography.titleMedium, color = p.ink); BarChart(x.kinds.map { BarDatum("${it.first} ${it.third}", it.second) }, Modifier.padding(top = 10.dp), color = p.leaf, height = 120.dp) } }
            item(key = "go") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("改目標", { scope.open("atelier/calc") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "sliders", small = true); NookButton("收入報表", { scope.open("income") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "chart", small = true) } }
        }
    }
}

private val PLACES1 = listOf("Threads", "Instagram", "Facebook", "Discord", "X", "Bluesky")
/** 內容行事曆：兩週一張，一週三則。寫一次，每個平台各有一份剛好的長度。 */
@Composable
internal fun PlanTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val d = TimeUtil.today(); val ws = TimeUtil.weekStart(d); val l = vm.recs(PLANPOST).filter { it.at.isNotBlank() }.sortedBy { it.at }; var open by rememberSaveable { mutableStateOf(scope.sub.substringAfter("plan:", "")) }
    fun of(x: java.time.LocalDate): List<RecordEntity> { return l.filter { TimeUtil.dateOf(it.at) == x } }
    fun fresh(x: java.time.LocalDate) { val id = TimeUtil.newId("pp"); vm.save(RecordEntity(id, PLANPOST, "", tag = "Threads", at = x.atTime(12, 30).atZone(TimeUtil.zone).toOffsetDateTime().toString(), updatedAt = TimeUtil.nowIso()).with("kind" to "過程")); open = id }
    app.everley.lifaos.ui.components.Thumb("排一則") { fresh(d) }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "cal") { LifaCard { Row(verticalAlignment = Alignment.CenterVertically) { Text("這兩週", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f)); NookButton("幫我排", { SoundFx.play(Cue.STAMP); vm.exec { val n = planFill(); LifaMessenger.banner(if (n > 0) "排好 $n 則，可以改" else "這兩週已經排滿了", "內容", "feather") } }, kind = ButtonKind.LEAF, icon = "sparkle", small = true) }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp)) { "一二三四五六日".forEach { Text("$it", style = MaterialTheme.typography.labelSmall, color = p.ink3, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) } }
            (0..1).forEach { w -> Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) { (0..6).forEach { i -> val x = ws.plusDays(w * 7L + i); val a = of(x); val f = a.firstOrNull()
                Column(Modifier.weight(1f).height(62.dp).clip(RoundedCornerShape(14.dp)).background(if (x == d) p.mix(p.star, 0.4f) else if (f?.state == "done") p.mix(p.leaf, 0.4f) else p.surface2).clickable(onClickLabel = "${x.monthValue}/${x.dayOfMonth}") { if (f != null) open = f.id else if (x >= d) fresh(x) }.padding(top = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text("${x.dayOfMonth}", style = MaterialTheme.typography.labelLarge, color = if (x < d) p.ink3 else p.ink); if (f != null) LifaIcon(if (f.state == "done") "check" else icon(f.d("kind")), null, size = 22.dp, modifier = Modifier.padding(top = 4.dp)) } } } }
            Hint("一週三則就夠。發售前後的貼文會自己排進來。", Modifier.padding(top = 10.dp)) } }
        item(key = "four") { var pick by remember { mutableStateOf(false) }; ListRow("一張圖做成四種貼文", subtitle = "預告、過程、完成、回顧，排進接下來的空位", icon = "image", onClick = { pick = true }); if (pick) FourSheet(vm, d) { pick = false } }
        val next = l.filter { it.state != "done" && (TimeUtil.dateOf(it.at) ?: d) >= d }; if (next.isNotEmpty()) { item(key = "nh") { SectionHeader("接下來") }; next.take(8).forEach { r -> item(key = r.id) { ListRow(r.title.ifBlank { "還沒寫" }, subtitle = "${TimeUtil.dateOf(r.at)?.let { "${it.monthValue}/${it.dayOfMonth}" }}・${r.tag.replace(",", "、")}" + if (r.body.isNotBlank()) "・寫好了" else "", icon = icon(r.d("kind")), onClick = { open = r.id }) } } }
        val done = l.filter { it.state == "done" }.reversed(); if (done.isNotEmpty()) { item(key = "dh") { SectionHeader("發過的") }; done.take(12).forEach { r -> item(key = r.id) { ListRow(r.title, subtitle = "${TimeUtil.friendly(r.at)}・${r.tag.replace(",", "、")}", icon = "check", onClick = { open = r.id }) } } }
    }
    l.firstOrNull { it.id == open }?.let { r -> PostSheet(vm, r) { open = "" } }
}
/** 選一件作品，四則貼文一次排好 */
@Composable
private fun FourSheet(vm: LifaViewModel, d: java.time.LocalDate, onClose: () -> Unit) {
    val p = LifaTheme.colors; val l = (vm.recs(Rec.DESIGN).filter { it.state != "賣出" }.map { it to Adopt.name(it).ifBlank { "還沒取名" } } + vm.recs(Rec.ARTWORK).map { it to it.title.ifBlank { "無題" } }).sortedByDescending { it.first.updatedAt.ifBlank { it.first.at } }.take(24); var name by rememberSaveable { mutableStateOf("") }
    TeaSheet(onClose) { Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) { Text("哪一件？", style = MaterialTheme.typography.headlineSmall, color = p.ink); l.chunked(4).forEach { row -> Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { (r, n) -> Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(if (name == n) p.mix(p.star, 0.45f) else p.surface2).clickable { name = n; SoundFx.play(Cue.TAP) }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) { if (r.images.isNotEmpty()) Pic(r.images.first(), Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp)), edge = 200) else Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) { LifaIcon("image", null, size = 30.dp) }; Text(n, style = MaterialTheme.typography.labelSmall, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis) } }; repeat(4 - row.size) { Spacer(Modifier.weight(1f)) } } }
        TeaField(name, { name = it.take(30) }, "或直接打名字", Modifier.fillMaxWidth().padding(top = 12.dp), background = p.surface2); NookButton("排四則", { vm.exec { val n = fourPosts(name.trim(), d.plusDays(1)); LifaMessenger.banner("排好 $n 則，點開可以改", "行銷部", "feather") }; SoundFx.play(Cue.STAMP); onClose() }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "check", big = true, enabled = name.isNotBlank()) } }
}
private fun icon(k: String) = when (k) { "過程" -> "brush"; "成品" -> "palette"; "日常" -> "sun"; "委託" -> "seal"; "競標" -> "flag"; else -> "image" }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PostSheet(vm: LifaViewModel, r: RecordEntity, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; var t by remember(r.id) { mutableStateOf(r.title) }; var b by remember(r.id) { mutableStateOf(r.body) }; var g by remember(r.id) { mutableStateOf(r.d("tags")) }; var on by remember(r.id) { mutableStateOf(r.tag.split(',').filter { it.isNotBlank() }) }; var kind by remember(r.id) { mutableStateOf(r.d("kind").ifBlank { "過程" }) }; var day by remember(r.id) { mutableStateOf(TimeUtil.dateOf(r.at) ?: TimeUtil.today()) }; var gem by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) };var approved by remember(r.id){mutableStateOf(r.d("approvedFingerprint"))}
    fun now() = r.copy(title = t.trim(), body = b, tag = on.joinToString(","), at = day.atTime(TimeUtil.parse(r.at)?.atZone(TimeUtil.zone)?.toLocalTime() ?: java.time.LocalTime.of(12, 30)).atZone(TimeUtil.zone).toOffsetDateTime().toString(), updatedAt = TimeUtil.nowIso()).with("tags" to g.trim(), "kind" to kind,"approvedFingerprint" to approved)
    fun shut() { if (t.isBlank() && b.isBlank()) vm.delete(r) else vm.save(now()); onClose() }
    TeaSheet(::shut) {
        Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "前一天", { day = day.minusDays(1) }, size = 40.dp); Text("${day.monthValue}/${day.dayOfMonth}（${"一二三四五六日"[day.dayOfWeek.value - 1]}）", style = MaterialTheme.typography.titleLarge, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)); IconCircleButton("chev", "後一天", { day = day.plusDays(1) }, size = 40.dp) }
        TeaField(t, { t = it.take(40) }, "這一則發什麼", Modifier.fillMaxWidth().padding(top = 10.dp)); if (r.d("hint").isNotBlank()) Hint(r.d("hint"), Modifier.padding(start = 6.dp, top = 4.dp))
        Row(Modifier.padding(top = 8.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(7.dp)) { listOf("過程", "成品", "日常", "預告", "競標", "委託").forEach { k -> Chip(k, kind == k, { kind = k; if (t.isBlank()) { val x = Posting.idea(k, day.dayOfYear); t = x.zh } }, icon = icon(k)) } }
        TeaField(b, { b = it }, "文案寫一次就好", Modifier.fillMaxWidth().padding(top = 10.dp), lines = 5); TeaField(g, { g = it }, "標籤，用空白分開", Modifier.fillMaxWidth().padding(top = 8.dp))
        if (app.everley.lifaos.net.Gem.on(ctx) && b.length > 8) NookButton("請 Gemini 順一順", { gem = "把這段社群貼文順一順，保留原本的語氣、資訊和長度，不要加形容詞堆疊，也不要加標籤。只給改好的文字。" }, Modifier.padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "sparkle", small = true)
        Text("發到哪裡", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp)); FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { PLACES1.forEach { x -> Chip(x, x in on, { on = if (x in on) on - x else on + x }) } }
        val proof=app.everley.lifaos.data.content.SocialEvidence;val confirmed=proof.confirmedPlatforms(r);val checked=proof.approved(now())
        if(r.state!="done"&&b.isNotBlank()&&on.isNotEmpty()){
            Hint(if(checked)"這一版已確認。修改內容會需要重新確認。" else "先檢查文案、價格和授權，再確認這一版。")
            NookButton(if(checked)"已確認" else "確認目前草稿",{approved=proof.approvalFingerprint(now());vm.save(now())},Modifier.fillMaxWidth().padding(top=8.dp),kind=ButtonKind.SOFT,icon="check",enabled=!checked)
        }
        if(b.isNotBlank())on.forEach{x->
            val s=Posting.fit(b,g.split(' ','　',',','，','#'),x);val finished=r.state=="done"||x in confirmed
            Column(Modifier.padding(top=10.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface2).padding(14.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){Text(x,style=MaterialTheme.typography.titleSmall,color=p.ink,modifier=Modifier.weight(1f));Hint(if(finished)"已確認發佈" else "${s.length} / ${Posting.LIMIT[x]}")}
                Hint(when(x){"Facebook"->"完整價格、競標與授權規則可放在正文。";"Instagram"->"可試試輪播設定表或短影片過程，先檢查封面。";"Threads"->"用簡短近況、過程或上架提醒。";else->"依平台選擇清楚的預覽。"},Modifier.padding(top=4.dp))
                Text(s,style=MaterialTheme.typography.bodyMedium,color=p.ink,modifier=Modifier.padding(top=4.dp))
                Row(Modifier.padding(top=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    NookButton("複製",{ShareOut.copy(ctx,s,x)},Modifier.weight(1f),kind=ButtonKind.GHOST,icon="copy",small=true)
                    NookButton("開啟分享",{vm.save(now());ShareOut.text(ctx,s,x)},Modifier.weight(1f),kind=ButtonKind.SOFT,icon="send",small=true)
                }
                if(!finished){
                    if(x=="Threads"&&app.everley.lifaos.net.Meta.ready(ctx,app.everley.lifaos.net.Meta.Place.THREADS)){
                        NookButton(if(busy)"發佈中……" else "直接發到 Threads",{
                            LifaMessenger.ask("要把這版公開發到 Threads？",listOf("公開發佈","先不要"),who="貼文"){i->if(i==0&&!busy){busy=true;vm.exec{
                                val o=app.everley.lifaos.net.Meta.publish(ctx,s);busy=false
                                if(o.v!=null){save(now());planDone(r.id,x,o.v);LifaMessenger.banner("已發到 Threads",t,"check");onClose()}else LifaMessenger.banner(o.why,"Threads","x")
                            }}}
                        },Modifier.fillMaxWidth().padding(top=6.dp),kind=ButtonKind.SOFT,icon="send",small=true,enabled=checked&&!busy)
                    }
                    Hint("分享不等於發佈；貼文真的出現在平台上，再記錄。",Modifier.padding(top=8.dp))
                    NookButton("已發到 $x",{LifaMessenger.ask("確認已在 $x 發佈？",listOf("確認","先不要"),who="貼文"){i->if(i==0){vm.act("已記錄 $x 貼文","feather"){save(now());planDone(r.id,x)};onClose()}}},Modifier.fillMaxWidth().padding(top=6.dp),kind=ButtonKind.LEAF,icon="check",small=true,enabled=checked)
                }
            }
        }
        Row(Modifier.padding(top=14.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){NookButton("刪掉",{vm.delete(r);onClose()},Modifier.weight(1f),kind=ButtonKind.GHOST,small=true);NookButton("儲存草稿並返回",::shut,Modifier.weight(1.6f),kind=ButtonKind.SOFT)}
        Hint("發佈後可以分別記錄 24 小時與 7 天的數字，沒有資料的欄位留空。")

    }
    if (gem.isNotBlank()) app.everley.lifaos.ui.screens.care.GemSheet(vm, app.everley.lifaos.net.Gem.Kind.PUBLIC, gem, b, { b = it }) { gem = "" }
}

/** 物種博物館：所有設計一面牆，依物種、宿主、年份看，可以存成一張長圖。 */
@Composable
fun MuseumScreen(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); val snap = rememberSnapper(); val all = vm.recs(Rec.DESIGN); var k by rememberSaveable { mutableStateOf("") }; var y by rememberSaveable { mutableStateOf("") }; var home by rememberSaveable { mutableStateOf("") }; var q by rememberSaveable { mutableStateOf("") }; var wall by remember { mutableStateOf(false) }
    fun year(r: RecordEntity): String { return r.d("soldAt").ifBlank { r.at }.take(4) }
    val l = all.filter { (k.isBlank() || Adopt.kind(it).key == k) && (y.isBlank() || year(it) == y) && (home.isBlank() || (home == "yes") == (it.state == "賣出")) && (q.isBlank() || q.trim().lowercase() in (Adopt.name(it) + it.d("host") + it.d("buyer") + it.d("no") + it.body).lowercase()) }.sortedByDescending { it.at }
    ScreenList {
        item(key = "head") { LifaCard(accent = p.indigo) { Text("收編出去 ${all.count { it.state == "賣出" }} 隻，還在家裡 ${all.count { it.state != "賣出" }} 隻", style = MaterialTheme.typography.titleLarge, color = p.ink); TeaField(q, { q = it }, "找名字、宿主、編號", Modifier.fillMaxWidth().padding(top = 10.dp))
            Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(7.dp)) { Chip("全部物種", k.isBlank(), { k = "" }); Adopt.KINDS.filter { x -> all.any { Adopt.kind(it).key == x.key } }.forEach { x -> Chip("${x.zh} ${all.count { Adopt.kind(it).key == x.key }}", k == x.key, { k = if (k == x.key) "" else x.key }) } }
            Row(Modifier.padding(top = 8.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(7.dp)) { Chip("有宿主", home == "yes", { home = if (home == "yes") "" else "yes" }, icon = "heart"); Chip("待收編", home == "no", { home = if (home == "no") "" else "no" }, icon = "home"); all.map(::year).filter { it.length == 4 }.distinct().sortedDescending().forEach { x -> Chip(x, y == x, { y = if (y == x) "" else x }) } } } }
        if (l.isEmpty()) item(key = "no") { EmptyState(if (all.isEmpty()) "畫好的第一隻，會掛在這裡。" else "這一格還空著。", icon = "seal", action = { NookButton("去設計", { scope.open("batch") }, icon = "grid") }) }
        l.chunked(3).forEachIndexed { i, r -> item(key = "r$i${r.first().id}") { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { r.forEach { d -> Tile(d, Modifier.weight(1f)) { scope.open("atelier/sell:${d.id}") } }; repeat(3 - r.size) { Spacer(Modifier.weight(1f)) } } } }
        if (l.any { it.images.isNotEmpty() }) item(key = "out") { NookButton("存成一張長圖", { wall = true }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "image") }
    }
    if (wall) TeaSheet({ wall = false }) { val show = l.filter { it.images.isNotEmpty() }.take(24); val ink = Color(0xFF4A3A2C)
        Column(Modifier.clip(RoundedCornerShape(20.dp)).snap(snap).fillMaxWidth().background(Color(0xFFE6E0F6)).padding(14.dp)) { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFFFFFDF4)).padding(16.dp)) { Text(Adopt.KINDS.firstOrNull { it.key == k }?.zh ?: "物種圖鑑", style = MaterialTheme.typography.headlineMedium, color = ink); Text("${show.size} 隻" + if (y.isNotBlank()) "・$y" else "", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF86725E))
            show.chunked(3).forEach { r -> Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { r.forEach { d -> Column(Modifier.weight(1f)) { Pic(d.images.first(), Modifier.fillMaxWidth().aspectRatio(0.85f).clip(RoundedCornerShape(14.dp)), edge = 500, contentScale = ContentScale.Fit, background = Color(0xFFF4ECDB)); Text(Adopt.name(d), style = MaterialTheme.typography.labelMedium, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis) } }; repeat(3 - r.size) { Spacer(Modifier.weight(1f)) } } } } }
        Hint("宿主的名字不會放上去。一次最多二十四隻。", Modifier.padding(top = 8.dp)); NookButton("存成圖片", { co.launch { snap.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, "物種圖鑑"), "image/png", "物種圖鑑") } } }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "send") }
}
@Composable
private fun Tile(d: RecordEntity, m: Modifier, go: () -> Unit) { val p = LifaTheme.colors; val sold = d.state == "賣出"
    Column(m.clip(RoundedCornerShape(20.dp)).background(p.surface).clickable(onClick = go).padding(8.dp)) { Box(Modifier.fillMaxWidth().aspectRatio(0.9f).clip(RoundedCornerShape(14.dp)).background(p.surface2), contentAlignment = Alignment.Center) { if (d.images.isNotEmpty()) Pic(d.images.first(), Modifier.fillMaxSize(), edge = 360, contentScale = ContentScale.Fit) else LifaIcon("seal", null, size = 38.dp); if (sold) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(24.dp).clip(CircleShape).background(p.mix(p.sakura, 0.6f)), contentAlignment = Alignment.Center) { LifaIcon("heart", "有宿主", size = 14.dp) } }
        Text(Adopt.name(d).ifBlank { "還沒取名" }, style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp)); Hint(if (sold) d.d("host").ifBlank { "有家了" } else Adopt.kind(d).zh) } }
