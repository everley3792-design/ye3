// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/AtelierScreen.kt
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

private fun nt(v: Double): String = "NT$" + "%,d".format(Math.round(v))

/** 工作室：今天、發售、試算、數據、檢討。 */
@Composable
fun AtelierScreen(scope: AppScope) {
    val first = scope.sub.substringBefore(":"); val old = mapOf("calc" to ("shop" to "calc"), "review" to ("shop" to "review"), "post" to ("plan" to "post"))
    var tab by rememberSaveable(scope.sub) { mutableStateOf(old[first]?.first ?: first.takeIf { it in setOf("case", "sell", "launch", "shop", "plan") } ?: "day") }; var seg by rememberSaveable(scope.sub, tab) { mutableStateOf(old[first]?.takeIf { it.first == tab }?.second ?: "") }
    val row: @Composable () -> Unit = { ChoiceChipRow(listOf(ChipOption("day", "今天", "sun"), ChipOption("case", "案件", "pin"), ChipOption("sell", "售設", "seal"), ChipOption("launch", "發售", "flag"), ChipOption("shop", "經營", "chart"), ChipOption("plan", "貼文", "feather")), tab, { tab = it }) }
    val tabs: @Composable () -> Unit = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { row(); when (tab) { "shop" -> SegTabs(listOf(ChipOption("", "這個月"), ChipOption("calc", "試算"), ChipOption("review", "檢討")), seg, { seg = it }); "plan" -> SegTabs(listOf(ChipOption("", "行事曆"), ChipOption("post", "數據")), seg, { seg = it }) } } }
    when (tab) { "case" -> CaseTab(scope, tabs); "sell" -> SellTab(scope, tabs); "launch" -> LaunchTab(scope, tabs); "shop" -> when (seg) { "calc" -> CalcTab(scope.vm, tabs); "review" -> ReviewTab(scope.vm, tabs, scope.sub.endsWith(":m")); else -> ShopTab(scope, tabs) }; "plan" -> if (seg == "post") PostTab(scope.vm, tabs) else PlanTab(scope, tabs); else -> DayTab(scope, tabs) }
}

@Composable
private fun DayTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val d = TimeUtil.today(); val prefs by vm.prefs.collectAsStateWithLifecycle(); val days = vm.recs(St.DAY); val day = days.firstOrNull { it.id == "std_$d" } ?: RecordEntity("std_$d", St.DAY, at = TimeUtil.nowIso()); val on = day.d("on").isNotBlank(); val now = rememberNow(on, 15_000); val mode = St.mode(prefs.energy)
    val yest = days.filter { it.id != day.id && it.d("next").isNotBlank() }.maxByOrNull { it.at }; var close by remember { mutableStateOf(false) }; val launches = vm.recs(St.LAUNCH).filter { it.state != "over" }
    val min = day.num + if (on) TimeUtil.parse(day.d("on"))?.let { (now - it.toEpochMilli()) / 60_000.0 }?.coerceAtLeast(0.0) ?: 0.0 else 0.0
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "mode") { LifaCard(accent = hexColor(mode.color)) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(mode.icon, null, size = 38.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(mode.zh, style = MaterialTheme.typography.titleLarge, color = p.ink); Text(mode.say, style = MaterialTheme.typography.bodyMedium, color = p.ink2) } }
            SegTabs(app.everley.lifaos.data.preferences.EnergyMode.entries.map { ChipOption(it.name, St.mode(it).zh, St.mode(it).icon) }, prefs.energy.name, { k -> vm.setEnergy(app.everley.lifaos.data.preferences.EnergyMode.valueOf(k)) }, Modifier.padding(top = 12.dp)) } }
        item(key = "work") { LifaCard {
            Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(if (on) "開工中" else if (min > 0) "今天" else "還沒開工", style = MaterialTheme.typography.labelLarge, color = p.ink2); BigNumber("${(min / 60).toInt()} 小時 ${(min % 60).toInt()} 分") }
                NookButton(if (on) "收工" else if (min > 0) "再開工" else "開工", { if (on) close = true else vm.exec { stStart(mode.key) }.also { SoundFx.play(Cue.CLOCK) } }, kind = if (on) ButtonKind.SAKURA else ButtonKind.LEAF, icon = if (on) "moon" else "play", big = true) }
            if (min >= 360) Text("已經滿六小時，今天的份做完了，可以收工。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 8.dp))
        } }
        item(key = "three") { val f = St.focus(d); val n = if (mode == St.Mode.LOW) 1 else 3
            LifaCard(accent = p.star) {
                Text(f?.let { "今天的重心：${it.first}" } ?: "週末，不排工作", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(f?.second ?: "想畫自己的東西就畫，不想就休息。"); if (yest != null && day.d("k1").isBlank()) NookButton("用上次收工寫的：${yest.d("next").take(16)}", { vm.save(day.with("k1" to yest.d("next"))) }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "back", small = true)
                (1..n).forEach { i -> val done = day.d("d$i") == "1"; var t by remember(day.d("k$i")) { mutableStateOf(day.d("k$i")) }
                    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { IconCircleButton(if (done) "check" else "plus", if (done) "取消完成" else "做完了", { if (t.isNotBlank()) { vm.save(day.with("k$i" to t.trim(), "d$i" to if (done) "" else "1")); if (!done) { vm.act(t.trim(), "check") { practiceSkill("sk_art", 10) } } } }, size = 44.dp, background = if (done) p.leaf else p.surface2, tint = if (done) Color.White else p.ink2); Spacer(Modifier.width(10.dp))
                        TeaField(t, { t = it.take(60) }, listOf("最重要的一件", "第二件", "第三件")[i - 1], Modifier.weight(1f), background = p.surface2); if (t != day.d("k$i")) { Spacer(Modifier.width(6.dp)); IconCircleButton("check", "記下來", { vm.save(day.with("k$i" to t.trim())) }, size = 44.dp, background = p.mix(p.star, 0.5f)) } } }
            } }
        if (launches.isNotEmpty()) { item(key = "lh") { SectionHeader("正在準備的發售") }; launches.forEach { l -> item(key = l.id) { val st = steps(l); val nx = st.withIndex().firstOrNull { l.d("s${it.index}") != "1" }; ListRow(l.title, subtitle = nx?.value?.let { "${it.at.monthValue}/${it.at.dayOfMonth} ${it.zh}" } ?: "全部做完了", icon = "flag", onClick = { scope.open("atelier/launch") }) } } }
        item(key = "links") { SectionHeader("工具") }
        listOf(listOf("museum", "物種博物館", "每一隻現在住在誰家", "seal"), listOf("batch", "設計與委託批次", "商品庫：每一隻的狀態、價格、買家", "grid"), listOf("bounty", "委託單", "案件、訂金、工時", "pin"), listOf("desk", "定價、句庫、貼文", "中英文範本，競標規則也在句庫", "desk"), listOf("clients", "客戶", "往來和喜好", "person"), listOf("income", "收入報表", "每個月、每個平台", "chart")).filter { app.everley.lifaos.ui.navigation.AppRegistry.get(it[0]) != null }.forEach { x -> item(key = "a${x[0]}") { ListRow(x[1], subtitle = x[2], icon = x[3], onClick = { scope.open(x[0]) }) } }
    }
    if (close) { var next by rememberSaveable { mutableStateOf("") }; TeaSheet({ close = false }) { Text("收工", style = MaterialTheme.typography.headlineSmall, color = p.ink); Hint("明天開工第一件做什麼？寫一句就好，明天會直接帶進去。", Modifier.padding(vertical = 8.dp)); TeaField(next, { next = it.take(60) }, "例如：第三隻的線稿", Modifier.fillMaxWidth()); NookButton("收工", { close = false; SoundFx.play(Cue.DAY_END); vm.act("工作室收工", "moon") { val m = stStop(next.trim()); practiceSkill("sk_art", (m / 20).toInt().coerceIn(2, 18)) } }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "moon", big = true) } }
}

private fun steps(l: RecordEntity): List<St.Step> { val a = St.iso(l.at) ?: return emptyList(); val b = St.iso(l.until) ?: return emptyList(); return St.steps(a, b) }
private fun hm(d: java.time.LocalDateTime) = "${d.monthValue}/${d.dayOfMonth}（${"一二三四五六日"[d.dayOfWeek.value - 1]}）%02d:%02d".format(d.hour, d.minute)

/** 發售：排好每一步，記每一隻的出價。 */
@Composable
private fun LaunchTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val l = vm.recs(St.LAUNCH).sortedByDescending { it.at }; val batches = vm.recs(Rec.BATCH); val designs = vm.recs(Rec.DESIGN); val bids = vm.recs(St.BID); var edit by remember { mutableStateOf<RecordEntity?>(null) }; var open by rememberSaveable { mutableStateOf("") }; var bidOn by remember { mutableStateOf<RecordEntity?>(null) }
    val fresh = { val a = St.nextOpen(TimeUtil.today()); RecordEntity(TimeUtil.newId("sl"), St.LAUNCH, at = a.toString(), until = a.plusHours(St.HOURS).toString(), tag = "tw", state = "plan") }
    app.everley.lifaos.ui.components.Thumb("排發售", "flag") { edit = fresh() }
    ScreenList {
        item(key = "tabs") { tabs() }
        if (l.isEmpty()) item(key = "no") { EmptyState("一次發售從八天前的剪影預告開始，週三下午三點開標，24 小時後結標。日期都會幫你倒推好，每一步會出現在「今天」。", icon = "flag") }
        l.forEach { x -> val st = steps(x); val mine = designs.filter { it.refId == x.refId && x.refId.isNotBlank() }; val done = st.indices.count { x.d("s$it") == "1" }; val a = St.iso(x.at); val b = St.iso(x.until)
            item(key = x.id) { LifaCard(accent = if (x.state == "over") null else p.star, onClick = { open = if (open == x.id) "" else x.id }) {
                Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(x.title, style = MaterialTheme.typography.titleLarge, color = p.ink); Hint((a?.let { "開標 ${hm(it)}" } ?: "") + (b?.let { "・結標 ${hm(it)}" } ?: "")) }; IconCircleButton("edit", "編輯", { edit = x }, size = 40.dp, background = p.surface2) }
                LifaProgressBar(done / st.size.coerceAtLeast(1).toFloat(), Modifier.padding(top = 10.dp), color = p.leaf, height = 8.dp)
                if (open == x.id || (open.isBlank() && x == l.first() && x.state != "over")) {
                    st.forEachIndexed { i, s -> val ok = x.d("s$i") == "1"; Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(if (ok) p.mix(p.leaf, 0.22f) else p.surface2).clickable(role = Role.Checkbox) { SoundFx.play(if (ok) Cue.UNCHECK else Cue.CHECK); vm.save(x.with("s$i" to if (ok) "" else "1").copy(state = if (!ok && i == st.lastIndex) "over" else "plan")) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(if (ok) "check" else s.icon, null, size = 24.dp); Column(Modifier.weight(1f).padding(start = 10.dp)) { Text(s.zh, style = MaterialTheme.typography.titleSmall, color = p.ink); Hint(hm(s.at)) } } }
                    if (mine.isNotEmpty()) Text("出價", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 14.dp))
                    mine.forEach { g -> val top = bids.filter { it.refId == g.id }.maxByOrNull { it.num }; Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { if (g.images.isNotEmpty()) Pic(g.images.first(), Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)), edge = 160) else LifaIcon("palette", null, size = 36.dp); Column(Modifier.weight(1f).padding(start = 10.dp)) { Text(g.title.ifBlank { "第 ${g.sortOrder + 1} 隻" }, style = MaterialTheme.typography.titleSmall, color = p.ink); Hint(if (g.state == "賣出") "${Sell.STEPS.firstOrNull { it.first == Sell.step(g) }?.second.orEmpty()}・賣給 ${g.d("buyer").ifBlank { "？" }}・${nt(g.num2)}" else top?.let { "目前 ${it.title}　${nt(it.num)}" } ?: "起標 ${nt(g.num2)}") }; if (g.state != "賣出") NookButton("打開", { bidOn = g }, kind = ButtonKind.SOFT, small = true) } }
                    if (mine.isEmpty()) Hint("編輯裡選一批設計，就能在這裡記每一隻的出價。", Modifier.padding(top = 10.dp)); NookButton("所有貼文和通知的範本", { scope.open("atelier/sell") }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.GHOST, icon = "quote")
                }
            } } }
        item(key = "tip") { Hint("給海外買家的那一次，把時間改到台灣早上九到十點，剛好是美國的晚上。", Modifier.padding(horizontal = 6.dp)) }
    }
    edit?.let { x -> val a = St.iso(x.at) ?: St.nextOpen(TimeUtil.today()); val b = St.iso(x.until) ?: a.plusHours(St.HOURS)
        CrudSheet(if (x.title.isBlank()) "排一次發售" else "編輯發售", listOf(FieldSpec.Text("title", "主題", required = true, placeholder = "例如：初春的茶點"), FieldSpec.Pick("batch", "哪一批設計", listOf(Option("", "先不選")) + batches.map { Option(it.id, it.title) }), FieldSpec.Date("d1", "開標日"), FieldSpec.Time("t1", "開標時間"), FieldSpec.Date("d2", "結標日"), FieldSpec.Time("t2", "結標時間")),
            mapOf("title" to x.title, "batch" to x.refId, "d1" to a.toLocalDate().toString(), "t1" to "%02d:%02d".format(a.hour, a.minute), "d2" to b.toLocalDate().toString(), "t2" to "%02d:%02d".format(b.hour, b.minute)), onDismiss = { edit = null }, icon = "flag", isNew = x.title.isBlank(),
            onSave = { v -> val s = St.iso("${v.str("d1")}T${v.str("t1").ifBlank { "15:00" }}"); val e = St.iso("${v.str("d2")}T${v.str("t2").ifBlank { "15:00" }}"); if (s == null || e == null) "日期還沒選好" else if (!e.isAfter(s)) "結標要在開標之後" else { vm.save(x.copy(title = v.str("title").trim(), refId = v.str("batch"), at = s.toString(), until = e.toString(), updatedAt = TimeUtil.nowIso())); null } },
            onDelete = if (x.title.isBlank()) null else ({ vm.delete(x) })) }
    bidOn?.let { g -> SellSheet(vm, g.id, "bid") { bidOn = null } }
}

/** 試算：目標、成交率、均價；下面是一筆錢進來怎麼分。 */
@Composable
private fun CalcTab(vm: LifaViewModel, tabs: @Composable () -> Unit) {
    val p = LifaTheme.colors; val s = St.set(vm.recs(St.SET))
    fun g(k: String, d: Double): Double = St.n(s, k, d)
    var inc by rememberSaveable { mutableStateOf("") }
    val made = g("made", 12.0).toInt(); val rate = g("rate", 60.0); val price = g("price", 800.0); val jobs = g("jobs", 2.0).toInt(); val jp = g("jobPrice", 2500.0); val fee = g("fee", 5.0); val fixed = g("fixed", 800.0); val hrs = g("hours", 5.0); val jh = g("jobHours", 9.0); val goal = g("goal", 30000.0)
    val x = St.Plan(made, rate / 100, price, jobs, jp, fee / 100, fixed, hrs, jh)
    fun put(k: String, v: Int) = vm.exec { stSet(k to "$v") }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "out") { LifaCard(accent = p.leaf) { Text("這個月大約淨賺", style = MaterialTheme.typography.labelLarge, color = p.ink2); BigNumber(nt(x.net)); Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { TagChip("時薪 ${nt(x.hourly)}", icon = "timer"); TagChip("${x.time.toInt()} 小時", icon = "brush"); TagChip("賣 ${"%.1f".format(x.sold)} 隻", icon = "seal") }
            LifaProgressBar((x.net / goal.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f), Modifier.padding(top = 12.dp), color = p.leaf); Hint("目標 ${nt(goal)}" + if (x.net >= goal) "，到了" else "，還差 ${nt(goal - x.net)}", Modifier.padding(top = 4.dp))
            x.need(goal)?.let { n -> Text("想剛好到目標，平均一隻要賣 ${nt(n)}。" + (x.even()?.let { "賣 $it 隻就能打平固定支出。" } ?: ""), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp)) }
            if (x.hourly in 0.0..190.0 && x.time > 0) Text("時薪偏低。把一隻的時間縮短，或把價格往上調一點，差別最大。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 6.dp)) } }
        item(key = "in") { LifaCard { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Stepper(made, { put("made", it) }, Modifier.fillMaxWidth(), label = "一個月做幾隻", max = 100); Stepper(rate.toInt(), { put("rate", it) }, Modifier.fillMaxWidth(), label = "賣掉幾成（%）", max = 100, step = 5); Stepper(price.toInt(), { put("price", it) }, Modifier.fillMaxWidth(), label = "平均一隻（元）", max = 100_000, step = 50); Stepper(hrs.toInt(), { put("hours", it) }, Modifier.fillMaxWidth(), label = "一隻幾小時", max = 60)
            Stepper(jobs, { put("jobs", it) }, Modifier.fillMaxWidth(), label = "委託幾張", max = 50); Stepper(jp.toInt(), { put("jobPrice", it) }, Modifier.fillMaxWidth(), label = "委託一張（元）", max = 100_000, step = 100); Stepper(jh.toInt(), { put("jobHours", it) }, Modifier.fillMaxWidth(), label = "委託一張幾小時", max = 100); Stepper(fee.toInt(), { put("fee", it) }, Modifier.fillMaxWidth(), label = "手續費（%）", max = 50); Stepper(fixed.toInt(), { put("fixed", it) }, Modifier.fillMaxWidth(), label = "固定支出（元）", max = 100_000, step = 100); Stepper(goal.toInt(), { put("goal", it) }, Modifier.fillMaxWidth(), label = "每月目標（元）", max = 1_000_000, step = 1000) } } }
        item(key = "sh") { SectionHeader("一筆錢進來怎麼分") }
        item(key = "split") { LifaCard { val need = g("need", 12000.0).toInt(); val save = g("save", 3000.0).toInt(); val fundGoal = g("fundGoal", 36000.0).toInt(); val fundOld = g("fundNow", 0.0).toInt(); val accs = vm.rows("accounts") { it.accountDao().observeAll() }; val txs = vm.rows("transactions") { it.transactionDao().observeAll() }; val jar = accs.firstOrNull { it.id == s.d("fundJar") } ?: accs.firstOrNull { "預備" in it.name || "緊急" in it.name }; val from = accs.firstOrNull { it.kind == "hotel" && it.id != jar?.id } ?: accs.firstOrNull { it.id != jar?.id }; val fundNow = if (jar == null) 0 else (GameMath.ledger(accs, txs).balances[jar.id] ?: 0L).coerceAtLeast(0).toInt()
            TeaField(inc, { inc = it.filter { c -> c.isDigit() }.take(8) }, "這次收到多少（元）", Modifier.fillMaxWidth(), number = true, background = p.surface2); val v = inc.toLongOrNull()
            if (v != null && v > 0) { val o = St.split(v, need.toLong(), save.toLong(), fundGoal.toLong(), fundNow.toLong()); listOf(Triple("生活費", o.live, "先留到夠一個月"), Triple("營運", o.run, "7%，最多三千：材料、訂閱、手續費"), Triple("儲蓄", o.save, "每個月固定的那一份"), Triple("預備金", o.fund, "剩下的六成，直到存滿"), Triple("自由使用", o.free, "想買什麼就買什麼")).forEach { (n, a, w) -> Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(n, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(w) }; Text(nt(a.toDouble()), style = MaterialTheme.typography.titleLarge, color = p.ink) } }; if (o.fund > 0 && jar != null && from != null) NookButton("從「${from.name}」搬 ${nt(o.fund.toDouble())} 到「${jar.name}」", { val a = from.id; val b = jar.id; vm.exec { transfer(a, b, o.fund, "預備金") }; SoundFx.play(Cue.JAR); LifaMessenger.banner("預備金多了 ${nt(o.fund.toDouble())}", "錢包", "bells"); inc = "" }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "bells") }
            Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Stepper(need, { put("need", it) }, Modifier.fillMaxWidth(), label = "這個月生活費還缺", max = 1_000_000, step = 500); Stepper(save, { put("save", it) }, Modifier.fillMaxWidth(), label = "這個月想存", max = 1_000_000, step = 500); Stepper(fundGoal, { put("fundGoal", it) }, Modifier.fillMaxWidth(), label = "預備金目標", max = 10_000_000, step = 1000); if (jar == null) NookButton("在錢包放一個預備金罐子", { vm.exec { save(app.everley.lifaos.data.local.entity.AccountEntity("acc_fund", "預備金", "custom", colorHex = "#7FCBEA", openingBalance = fundOld.toLong(), protectedFloor = true, sortOrder = 9, updatedAt = TimeUtil.nowIso())) }; SoundFx.play(Cue.JAR) }, Modifier.fillMaxWidth(), kind = ButtonKind.STAR, icon = "bells") else { Text("「${jar.name}」現在有 ${nt(fundNow.toDouble())}", style = MaterialTheme.typography.titleMedium, color = p.ink); if (accs.size > 1) ChoiceChipRow(accs.map { ChipOption(it.id, it.name) }, jar.id, { k -> vm.exec { stSet("fundJar" to k) } }) } } } }
        item(key = "note") { Hint("試算只看你填的數字。成交率可以先用上一次發售的實際結果。", Modifier.padding(horizontal = 6.dp)) }
    }
}

private val PLACES = listOf("Threads", "Instagram", "X", "Facebook", "Bluesky", "Discord", "其他")
private val KINDS = listOf("預告", "過程", "成品", "競標", "委託", "日常")
/** 貼文數據：哪個平台、哪一種貼文帶來詢問。 */
@Composable
private fun PostTab(vm: LifaViewModel, tabs: @Composable () -> Unit) {
    val p = LifaTheme.colors; val l = vm.recs(St.POST).sortedByDescending { it.at }; var edit by remember { mutableStateOf<RecordEntity?>(null) }
    app.everley.lifaos.ui.components.Thumb("記貼文") { edit = RecordEntity(TimeUtil.newId("sp"), St.POST, tag = "Threads", at = TimeUtil.nowIso()) }
    ScreenList {
        item(key = "tabs") { tabs() }
        if (l.size >= 3) { item(key = "a") { LifaCard { Text("每則貼文平均帶來幾個詢問", style = MaterialTheme.typography.titleMedium, color = p.ink); BarChart(l.groupBy { it.tag }.map { (k, v) -> BarDatum(k, v.map { it.num2 }.average()) }.sortedByDescending { it.value }.take(6), height = 120.dp, color = p.orange, modifier = Modifier.padding(top = 10.dp)) } }
            item(key = "b") { LifaCard { Text("哪一種貼文觸及最高", style = MaterialTheme.typography.titleMedium, color = p.ink); val k = l.groupBy { it.d("kind") }.filter { it.key.isNotBlank() }.map { (k, v) -> BarDatum(k, v.map { it.num }.average()) }.sortedByDescending { it.value }; BarChart(k, height = 120.dp, color = p.ice, modifier = Modifier.padding(top = 10.dp)); k.firstOrNull()?.takeIf { l.size >= 8 }?.let { Text("「${it.label}」目前看得最多，下週可以多排一則。", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp)) } } } }
        else item(key = "no") { EmptyState("記滿三則就會開始比較。發完一兩天後再填，數字比較準。", icon = "chart") }
        l.take(40).forEach { x -> item(key = x.id) { ListRow(x.title.ifBlank { x.d("kind") }, subtitle = "${x.tag}・${TimeUtil.friendly(x.at)}・觸及 ${x.num.toInt()}・詢問 ${x.num2.toInt()}", icon = "feather", onClick = { edit = x }) } }
    }
    edit?.let { x -> CrudSheet("貼文數據", listOf(FieldSpec.Text("title", "哪一則", placeholder = "一句話，自己認得就好"), FieldSpec.Pick("tag", "平台", PLACES.map { Option(it, it) }), FieldSpec.Pick("kind", "種類", KINDS.map { Option(it, it) }), FieldSpec.Number("reach", "觸及"), FieldSpec.Number("likes", "按讚"), FieldSpec.Number("asks", "帶來幾個詢問")), mapOf("title" to x.title, "tag" to x.tag, "kind" to x.d("kind").ifBlank { "成品" }, "reach" to x.num, "likes" to (x.d("likes").toDoubleOrNull() ?: 0.0), "asks" to x.num2), onDismiss = { edit = null }, icon = "chart", isNew = x.data.isEmpty(),
        onSave = { v -> vm.save(x.copy(title = v.str("title").trim(), tag = v.str("tag"), num = v.num("reach"), num2 = v.num("asks"), updatedAt = TimeUtil.nowIso()).with("kind" to v.str("kind"), "likes" to "${v.int("likes")}")); null }, onDelete = if (x.data.isEmpty()) null else ({ vm.delete(x) })) }
}

/** 每週、每月檢討：數字自己算好，只要回答三題。 */
@Composable
private fun ReviewTab(vm: LifaViewModel, tabs: @Composable () -> Unit, monthly: Boolean = false) {
    val p = LifaTheme.colors; var month by rememberSaveable { mutableStateOf(monthly) }; var back by rememberSaveable(month) { mutableStateOf(0) }; val d = TimeUtil.today(); val from = if (month) d.withDayOfMonth(1).minusMonths(back.toLong()) else TimeUtil.weekStart(d).minusWeeks(back.toLong()); val to = if (month) from.plusMonths(1).minusDays(1) else from.plusDays(6)
    val id = "sr_${if (month) "m" else "w"}_$from"; val all = vm.recs(St.REVIEW); val r = all.firstOrNull { it.id == id }; val touch = vm.recs(St.DAY).size + vm.recs(St.POST).size + vm.recs(Rec.DESIGN).hashCode() + vm.recs(St.BID).size; val s by produceState<StSum?>(null, id, touch) { value = vm.repo.stSum(from, to) }
    val q = if (month) listOf("這個月哪一件最值得再做一次？", "哪一件花了力氣卻沒什麼回來？", "下個月只改一件事，改什麼？") else listOf("這週哪裡順？", "哪裡卡住？", "下週最想完成的一件"); val a = List(3) { i -> rememberDraft("$id:$i", r?.d("a$i").orEmpty()) }
    ScreenList {
        item(key = "tabs") { tabs() }; item(key = "seg") { SegTabs(listOf(ChipOption("w", "每週"), ChipOption("m", "每月")), if (month) "m" else "w", { month = it == "m" }) }
        item(key = "nav") { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "上一段", { back++ }, size = 44.dp); Text("${from.monthValue}/${from.dayOfMonth} – ${to.monthValue}/${to.dayOfMonth}", style = MaterialTheme.typography.titleLarge, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)); IconCircleButton("chev", "下一段", { if (back > 0) back-- }, size = 44.dp) } }
        s?.let { x -> item(key = "num") { LifaCard(accent = p.leaf) { Text("收入", style = MaterialTheme.typography.labelLarge, color = p.ink2); BigNumber(nt(x.income))
            listOf("工作 ${"%.1f".format(x.hours)} 小時，畫畫 ${"%.1f".format(x.draw)} 小時" to "timer", "做好 ${x.made} 隻，賣出 ${x.sold} 件，架上還有 ${x.listed} 隻" to "seal", "發了 ${x.posts} 則貼文，${x.asks} 個詢問，${x.bidders} 位出價" to "feather", "上完 ${x.lessons} 課" to "school").forEach { (t, i) -> Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(i, null, size = 22.dp); Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp)) } }
            if (x.hours > 0 && x.income > 0) Hint("換算時薪 ${nt(x.income / x.hours)}", Modifier.padding(top = 8.dp)) } }
            if (x.byPlace.isNotEmpty()) item(key = "place") { LifaCard { Text("錢從哪裡來", style = MaterialTheme.typography.titleMedium, color = p.ink); BarChart(x.byPlace.map { BarDatum(it.key, it.value) }.sortedByDescending { it.value }.take(6), height = 110.dp, color = p.leaf, modifier = Modifier.padding(top = 10.dp)) } } }
        item(key = "ask") { LifaCard { q.forEachIndexed { i, t -> Text(t, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = if (i == 0) 0.dp else 14.dp, bottom = 6.dp)); TeaField(a[i].value, { v -> a[i].value = v }, "一句就好", Modifier.fillMaxWidth(), lines = 2, background = p.surface2) }
            NookButton(if (r == null) "檢討完了" else "更新", { val now = TimeUtil.nowIso(); vm.save((r ?: RecordEntity(id, St.REVIEW, at = now)).copy(title = if (month) "${from.monthValue} 月檢討" else "${from.monthValue}/${from.dayOfMonth} 週檢討", num = s?.income ?: 0.0, updatedAt = now).with("a0" to a[0].value, "a1" to a[1].value, "a2" to a[2].value)); a.indices.forEach { Drafts.clear("$id:$it") }; if (r == null) vm.act("工作室檢討", "scroll") { practiceSkill("sk_caravan", 20) } }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "check", enabled = a.any { it.value.isNotBlank() }) } }
        val old = all.filter { it.id != id }.sortedByDescending { it.at }; if (old.isNotEmpty()) { item(key = "oh") { SectionHeader("以前的") }; old.take(12).forEach { x -> item(key = x.id) { var o by remember { mutableStateOf(false) }; LifaCard(onClick = { o = !o }) { Row { Text(x.title, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); Text(nt(x.num), style = MaterialTheme.typography.labelLarge, color = p.ink2) }; if (o) (0..2).mapNotNull { x.d("a$it").ifBlank { null } }.forEach { Text("・$it", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp)) } } } } }
    }
}
