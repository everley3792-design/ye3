// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/OfficeTab.kt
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
import java.time.LocalDate

private fun nt(v: Double): String = GameMath.formatNt(Math.round(v))

/** 辦公室：窗外照真的時間，上班了燈會亮，桌上是做完案子得到的小東西。 */
@Composable
internal fun OfficeRoom(on: Boolean, bits: List<Office.Bit>, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val p = LifaTheme.colors; val h = java.time.LocalTime.now().hour; val night = h < 6 || h >= 18; val lamp by animateFloatAsState(if (on) 1f else 0f, tween(700), label = "lamp")
    val sky = when (h) { in 6..9 -> listOf(0xFFFFE3B8, 0xFFFFF4DC); in 10..15 -> listOf(0xFFA9DDF3, 0xFFE4F6FB); in 16..17 -> listOf(0xFFFFB98A, 0xFFFFE2B5); else -> listOf(0xFF3E4A78, 0xFF6C78A8) }.map { Color(it) }
    val wall = if (p.isDark || night) Color(0xFF6B5B4B) else Color(0xFFF7E8CB); val wood = Color(0xFFC4935E); val dark = Color(0xFF9C6F42)
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.surface)) {
        Box(Modifier.fillMaxWidth().height(168.dp)) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val w = size.width; val u = size.height / 168f; drawRect(wall)
                // 窗
                val x0 = 22 * u; val y0 = 18 * u; val ww = 118 * u; val wh = 84 * u; val r = androidx.compose.ui.geometry.CornerRadius(14 * u)
                drawRoundRect(Color.White, androidx.compose.ui.geometry.Offset(x0 - 6 * u, y0 - 6 * u), androidx.compose.ui.geometry.Size(ww + 12 * u, wh + 12 * u), r)
                drawRoundRect(androidx.compose.ui.graphics.Brush.verticalGradient(sky, y0, y0 + wh), androidx.compose.ui.geometry.Offset(x0, y0), androidx.compose.ui.geometry.Size(ww, wh), androidx.compose.ui.geometry.CornerRadius(9 * u))
                if (night) { drawCircle(Color(0xFFFFF1C4), 9 * u, androidx.compose.ui.geometry.Offset(x0 + ww * 0.72f, y0 + 22 * u)); listOf(0.2f to 0.3f, 0.4f to 0.18f, 0.32f to 0.55f, 0.85f to 0.6f).forEach { (a, b) -> drawCircle(Color(0xCCFFFFFF), 1.6f * u, androidx.compose.ui.geometry.Offset(x0 + ww * a, y0 + wh * b)) } } else drawCircle(Color(0xFFFFD96B), 11 * u, androidx.compose.ui.geometry.Offset(x0 + ww * (h - 5) / 14f, y0 + (if (h in 10..15) 20 else 34) * u))
                drawRect(Color.White, androidx.compose.ui.geometry.Offset(x0 + ww / 2 - 2 * u, y0), androidx.compose.ui.geometry.Size(4 * u, wh)); drawRect(Color.White, androidx.compose.ui.geometry.Offset(x0, y0 + wh / 2 - 2 * u), androidx.compose.ui.geometry.Size(ww, 4 * u))
                // 層板
                drawRoundRect(wood, androidx.compose.ui.geometry.Offset(w * 0.46f, 78 * u), androidx.compose.ui.geometry.Size(w * 0.48f, 9 * u), androidx.compose.ui.geometry.CornerRadius(4 * u)); drawRoundRect(dark, androidx.compose.ui.geometry.Offset(w * 0.46f, 85 * u), androidx.compose.ui.geometry.Size(w * 0.48f, 3 * u), androidx.compose.ui.geometry.CornerRadius(2 * u))
                // 桌子
                drawRoundRect(wood, androidx.compose.ui.geometry.Offset(-10 * u, 136 * u), androidx.compose.ui.geometry.Size(w + 20 * u, 40 * u), androidx.compose.ui.geometry.CornerRadius(8 * u)); drawRect(dark, androidx.compose.ui.geometry.Offset(0f, 146 * u), androidx.compose.ui.geometry.Size(w, 3 * u))
                // 燈
                val lx = w * 0.88f; if (lamp > 0f) { val cone = androidx.compose.ui.graphics.Path().apply { moveTo(lx - 20 * u, 112 * u); lineTo(lx + 16 * u, 112 * u); lineTo(lx + 44 * u, 138 * u); lineTo(lx - 74 * u, 138 * u); close() }; drawPath(cone, Color(0xFFFFE48A).copy(alpha = 0.55f * lamp)); androidx.compose.ui.geometry.Offset(lx - 8 * u, 112 * u).let { o -> drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0xFFFFE9A8).copy(alpha = 0.5f * lamp), Color(0x00FFE9A8)), o, 74 * u), 74 * u, o) } }
                drawRect(Color(0xFF5E4A38), androidx.compose.ui.geometry.Offset(lx + 18 * u, 102 * u), androidx.compose.ui.geometry.Size(4 * u, 35 * u)); drawRoundRect(Color(0xFF5E4A38), androidx.compose.ui.geometry.Offset(lx + 6 * u, 133 * u), androidx.compose.ui.geometry.Size(28 * u, 5 * u), androidx.compose.ui.geometry.CornerRadius(3 * u))
                val hood = androidx.compose.ui.graphics.Path().apply { moveTo(lx - 10 * u, 96 * u); lineTo(lx + 14 * u, 96 * u); lineTo(lx + 22 * u, 113 * u); lineTo(lx - 22 * u, 113 * u); close() }; drawPath(hood, Color(0xFF3BB8A4))
                // 畫板
                drawRoundRect(Color(0xFF4A3D33), androidx.compose.ui.geometry.Offset(w * 0.40f, 108 * u), androidx.compose.ui.geometry.Size(w * 0.24f, 30 * u), androidx.compose.ui.geometry.CornerRadius(6 * u)); drawRoundRect(androidx.compose.ui.graphics.lerp(Color(0xFF6E6257), Color(0xFFCFF1EA), lamp), androidx.compose.ui.geometry.Offset(w * 0.40f + 4 * u, 112 * u), androidx.compose.ui.geometry.Size(w * 0.24f - 8 * u, 22 * u), androidx.compose.ui.geometry.CornerRadius(4 * u))
            }
            Row(Modifier.align(Alignment.TopEnd).padding(top = 42.dp, end = 26.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) { bits.take(4).forEach { LifaIcon(it.icon, it.zh, size = 34.dp) } }
            Row(Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 26.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { bits.drop(4).take(3).forEach { LifaIcon(it.icon, it.zh, size = 32.dp) } }
        }
        Column(Modifier.padding(16.dp), content = content)
    }
}

/** 今天：打卡、晨會、三件事、部門、收工。 */
@Composable
internal fun DayTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val d = TimeUtil.today(); val prefs by vm.prefs.collectAsStateWithLifecycle(); val days = vm.recs(St.DAY); val day = days.firstOrNull { it.id == "std_$d" } ?: RecordEntity("std_$d", St.DAY, at = TimeUtil.nowIso()); val on = day.d("on").isNotBlank(); val now = rememberNow(on, 15_000); val mode = St.mode(prefs.energy)
    var close by remember { mutableStateOf(false) }; var meet by remember { mutableStateOf(false) }; var leave by remember { mutableStateOf(false) }; val launches = vm.recs(St.LAUNCH).filter { it.state != "over" }; val off = vm.recs(Of.OFF).firstOrNull { it.id == "off_$d" }; val desk = Of.desk(vm.recs(Of.DESK)); val jobs = vm.rows("bounties") { it.bountyDao().observeAll() }; val ds = vm.recs(Rec.DESIGN); val fin = Of.finished(jobs, ds); val bits = deskBits(desk, fin)
    val min = day.num + if (on) TimeUtil.parse(day.d("on"))?.let { (now - it.toEpochMilli()) / 60_000.0 }?.coerceAtLeast(0.0) ?: 0.0 else 0.0; val wk = Office.day(d)
    val touch = jobs.hashCode() + ds.hashCode() + vm.recs(PLANPOST).hashCode() + vm.recs(Of.STEP).hashCode() + vm.recs(Of.QUARTER).hashCode(); val dept by produceState<List<Desk1>>(emptyList(), touch) { value = vm.repo.deptToday(d) }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "room") { OfficeRoom(on, bits) {
            Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(when { off != null -> if (off.tag == "sick") "今天請病假" else "今天休假"; on -> "上班中"; min > 0 -> "已經下班"; wk == null -> "週末不上班"; else -> "早，${wk.zh}" }, style = MaterialTheme.typography.titleLarge, color = p.ink); Text(if (on || min > 0) "${(min / 60).toInt()} 小時 ${(min % 60).toInt()} 分" else wk?.say ?: if (launches.any { St.iso(it.at)?.toLocalDate()?.let { a -> a <= d } == true }) "有發售在跑，看 15 分鐘就好" else "想畫自己的東西就畫，不想就休息", style = MaterialTheme.typography.bodyMedium, color = p.ink2) }
                if (off == null) NookButton(if (on) "打卡下班" else if (min > 0) "再上一下" else "打卡上班", { if (on) close = true else { vm.exec { stStart(mode.key) }; SoundFx.play(Cue.CLOCK); if (day.d("meet").isBlank() && wk != null && mode != St.Mode.LOW) meet = true } }, kind = if (on) ButtonKind.SAKURA else ButtonKind.LEAF, icon = if (on) "moon" else "play", big = true) else NookButton("銷假", { vm.delete(off) }, kind = ButtonKind.SOFT, icon = "refresh") }
            if (min >= 480) Text("已經滿八小時，今天的份做完了。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 8.dp))
            if (on && !close) nowStep(d)?.let { Row(Modifier.padding(top = 10.dp).clip(RoundedCornerShape(16.dp)).background(p.surface2).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(it.first, null, size = 22.dp); Text(it.second, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp)) } }
            Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { if (off == null && wk != null) NookButton(if (day.d("meet").isBlank()) "開晨會" else "看晨會", { meet = true }, kind = ButtonKind.SOFT, icon = "coffee", small = true); NookButton("公司", { scope.open("atelier/office") }, kind = ButtonKind.SOFT, icon = "home", small = true); NookButton("請假", { leave = true }, kind = ButtonKind.GHOST, icon = "cup", small = true) }
        } }
        item(key = "mode") { SegTabs(app.everley.lifaos.data.preferences.EnergyMode.entries.map { ChipOption(it.name, St.mode(it).zh, St.mode(it).icon) }, prefs.energy.name, { k -> vm.setEnergy(app.everley.lifaos.data.preferences.EnergyMode.valueOf(k)) }) }
        item(key = "ms") { Hint(mode.say, Modifier.padding(horizontal = 8.dp)) }
        item(key = "three") { val n = if (mode == St.Mode.LOW) 1 else 3
            LifaCard(accent = p.star) {
                Text(if (mode == St.Mode.LOW) "今天只做這一件" else "今天的三件事", style = MaterialTheme.typography.titleLarge, color = p.ink)
                (1..n).forEach { i -> val done = day.d("d$i") == "1"; var t by remember(day.d("k$i")) { mutableStateOf(day.d("k$i")) }
                    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { IconCircleButton(if (done) "check" else "plus", if (done) "取消完成" else "做完了", { if (t.isNotBlank()) { vm.save(day.with("k$i" to t.trim(), "d$i" to if (done) "" else "1")); vm.exec { database.recordDao().getById("meet_${d}_${i - 1}")?.let { if ((it.state == "done") == done) todoDone(it.id) } }; if (!done) { vm.act(t.trim(), "check") { practiceSkill("sk_art", 10) } } } }, size = 44.dp, background = if (done) p.leaf else p.surface2, tint = if (done) Color.White else p.ink2); Spacer(Modifier.width(10.dp))
                        TeaField(t, { t = it.take(60) }, listOf("最重要的一件", "第二件", "第三件")[i - 1], Modifier.weight(1f), background = p.surface2); if (t != day.d("k$i")) { Spacer(Modifier.width(6.dp)); IconCircleButton("check", "記下來", { vm.save(day.with("k$i" to t.trim())) }, size = 44.dp, background = p.mix(p.star, 0.5f)) } } }
            } }
        if (dept.isNotEmpty() && off == null) { item(key = "dh") { SectionHeader("各部門今天的一件") }; dept.chunked(2).forEachIndexed { k, two -> item(key = "dp$k") { Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) { two.forEach { x -> DeptTile(x, Modifier.weight(1f).fillMaxHeight()) { scope.open(x.route) } } } } } }
        item(key = "links") { SectionHeader("工具") }
        listOf(listOf("museum", "物種博物館", "每一隻現在住在誰家", "seal"), listOf("batch", "設計與委託批次", "商品庫：每一隻的狀態、價格、買家", "grid"), listOf("bounty", "委託單", "案件、訂金、工時", "pin"), listOf("desk", "定價、句庫、貼文", "中英文範本，競標規則也在句庫", "desk"), listOf("clients", "客戶", "往來和喜好", "person"), listOf("income", "收入報表", "每個月、每個平台", "chart")).filter { app.everley.lifaos.ui.navigation.AppRegistry.get(it[0]) != null }.forEach { x -> item(key = "a${x[0]}") { ListRow(x[1], subtitle = x[2], icon = x[3], onClick = { scope.open(x[0]) }) } }
    }
    if (close) WrapSheet(vm, d, min) { close = false }; if (meet) MeetSheet(vm, d, day, days) { meet = false }; if (leave) LeaveSheet(vm, d) { leave = false }
}
private fun nowStep(d: LocalDate): Pair<String, String>? { val m = java.time.LocalTime.now().let { it.hour * 60 + it.minute }; val make = Office.day(d)?.make ?: return null; return when (m) { in 570 until 720 -> "brush" to "創作一：$make。訊息先收起來"; in 750 until 870 -> "palette" to "創作二：$make"; in 870 until 960 -> "flag" to "營業時段：貼文、回覆、收款，一次處理完"; in 990 until 1020 -> "folder" to "收尾：備份、記帳"; else -> null } }
private fun deskBits(desk: RecordEntity, fin: Int): List<Office.Bit> { val have = Office.bits.filter { it.at <= fin }; val pick = desk.d("bits").split(',').filter { it.isNotBlank() }; return if (pick.isEmpty()) have.takeLast(7) else pick.mapNotNull { k -> have.firstOrNull { it.id == k } } }

@Composable
private fun DeptTile(x: Desk1, m: Modifier, go: () -> Unit) {
    val p = LifaTheme.colors; Column(m.clip(RoundedCornerShape(24.dp)).background(if (x.n > 0) p.mix(hexColor(x.dept.color), 0.22f) else p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.OPEN); go() }.padding(14.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(x.dept.icon, null, size = 26.dp); Text(x.dept.zh, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f).padding(start = 8.dp)); if (x.n > 0) TagChip("${x.n}", accent = hexColor(x.dept.color)) }; Text(x.todo, style = MaterialTheme.typography.bodyMedium, color = if (x.n > 0) p.ink else p.ink2, modifier = Modifier.padding(top = 6.dp), maxLines = 3, overflow = TextOverflow.Ellipsis) }
}

/** 晨會十分鐘：昨天、今天、卡住的。 */
@Composable
private fun MeetSheet(vm: LifaViewModel, d: LocalDate, day: RecordEntity, days: List<RecordEntity>, onClose: () -> Unit) {
    val p = LifaTheme.colors; val last = days.filter { it.id < day.id && it.num > 0 }.maxByOrNull { it.id }; val ld = last?.id?.removePrefix("std_")?.let { runCatching { LocalDate.parse(it) }.getOrNull() }; val did by produceState<List<String>>(emptyList(), ld) { if (ld != null) value = vm.repo.dayDone(ld) }; val dept by produceState<List<Desk1>>(emptyList()) { value = vm.repo.deptToday(d) }
    val k = List(3) { i -> rememberDraft("meet:$d:$i", day.d("k${i + 1}").ifBlank { if (i == 0) last?.d("next").orEmpty() else "" }) }; var stuck by rememberDraft("meet:$d:s", day.d("stuck"))
    TeaSheet(onClose) { Column(Modifier.verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("fan", null, size = 36.dp); Spacer(Modifier.width(10.dp)); Column { Text("晨會", style = MaterialTheme.typography.headlineSmall, color = p.ink); Hint("霖蘅主持，十分鐘就好") } }
        Text(if (ld == null) "第一天上班，先看今天。" else "上次（${ld.monthValue}/${ld.dayOfMonth}）做完的", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 16.dp)); if (did.isEmpty() && ld != null) Hint("沒有記下來的也算。"); did.take(6).forEach { Text("・$it", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp)) }
        Text("今天最重要的三件", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 18.dp)); Hint("會排在 10:00、13:00、15:00，之後可以在日曆上拖")
        k.forEachIndexed { i, x -> TeaField(x.value, { v -> x.value = v.take(60) }, listOf("最重要的一件", "第二件", "第三件")[i], Modifier.fillMaxWidth().padding(top = 8.dp), background = p.surface2) }
        val idea = dept.filter { it.n > 0 }.map { it.todo }.filter { t -> k.none { it.value == t } }; if (idea.isNotEmpty()) Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { idea.forEach { t -> Chip(t, false, { k.firstOrNull { it.value.isBlank() }?.value = t }, icon = "plus") } }
        Text("有沒有卡住", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 18.dp)); TeaField(stuck, { stuck = it.take(80) }, "沒有就空著", Modifier.fillMaxWidth().padding(top = 8.dp), background = p.surface2)
        if (stuck.length > 2) Bubble2(when { Regex("累|沒力|睡|頭痛|不舒服").containsMatchIn(stuck) -> "那今天只留第一件，剩下兩件我收起來。"; Regex("客人|回覆|訊息|不敢|怎麼說").containsMatchIn(stuck) -> "話我陪你想。句庫裡有開不了口的那幾句，改兩個字就能傳。"; Regex("不知道|怎麼畫|靈感|構圖").containsMatchIn(stuck) -> "先畫三張拇指大的草圖，畫醜的那種。選一張就好。"; else -> "先拆成十五分鐘做得完的一小塊，其他的等下午再看。" })
        NookButton("散會，開始工作", { vm.exec { standup(d, k.map { it.value }); stepNote(d, stuck.trim()) }; (0..2).forEach { Drafts.clear("meet:$d:$it") }; Drafts.clear("meet:$d:s"); SoundFx.play(Cue.STAMP); onClose() }, Modifier.fillMaxWidth().padding(top = 18.dp), kind = ButtonKind.LEAF, icon = "check", big = true, enabled = k.any { it.value.isNotBlank() })
    } }
}
@Composable private fun Bubble2(t: String) { val p = LifaTheme.colors; Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(20.dp)).background(p.mix(hexColor("#7CCABB"), 0.22f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("fan", null, size = 28.dp); Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp)) } }
private suspend fun LifaRepository.stepNote(d: LocalDate, t: String) { val r = stDay(d); database.recordDao().upsert(r.with("stuck" to t).copy(updatedAt = TimeUtil.nowIso())) }

/** 收工日報：工時和完成的事自動填好，只補一句。 */
@Composable
private fun WrapSheet(vm: LifaViewModel, d: LocalDate, min: Double, onClose: () -> Unit) {
    val p = LifaTheme.colors; val did by produceState<List<String>>(emptyList()) { value = vm.repo.dayDone(d) }; var say by rememberDraft("wrap:$d"); var next by rememberDraft("wrapn:$d"); var save by rememberSaveable { mutableStateOf(setOf<String>()) }
    TeaSheet(onClose) { Column(Modifier.verticalScroll(rememberScrollState())) {
        Text("收工日報", style = MaterialTheme.typography.headlineSmall, color = p.ink); BigNumber("${(min / 60).toInt()} 小時 ${(min % 60).toInt()} 分", Modifier.padding(top = 6.dp))
        if (did.isEmpty()) Hint("今天沒有打勾的事也沒關係，有坐下來就算。") else did.forEach { Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("check", null, size = 18.dp, tint = p.leaf); Text(it, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 8.dp)) } }
        TeaField(say, { say = it.take(80) }, "今天一句話", Modifier.fillMaxWidth().padding(top = 14.dp), background = p.surface2); TeaField(next, { next = it.take(60) }, "明天第一件（會帶進明天的晨會）", Modifier.fillMaxWidth().padding(top = 8.dp), background = p.surface2)
        Text("備份", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 16.dp)); listOf("pc" to "電腦的原始檔存好了", "ph" to "手機的 Lifa 匯出了").forEach { (k, t) -> val on = k in save; Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(16.dp)).background(if (on) p.mix(p.leaf, 0.3f) else p.surface2).clickable(role = Role.Checkbox) { save = if (on) save - k else save + k; SoundFx.play(Cue.TAP) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("check", null, size = 20.dp, tint = if (on) p.ink else p.ink3.copy(alpha = 0.35f)); Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp)) } }
        NookButton("關燈，打卡下班", { val n = next.trim(); val s = say.trim(); val b = save.joinToString(","); Drafts.clear("wrap:$d"); Drafts.clear("wrapn:$d"); SoundFx.play(Cue.DAY_END); vm.act("打卡下班", "moon") { val m = stStop(n); val r = stDay(d); database.recordDao().upsert(r.copy(body = s, updatedAt = TimeUtil.nowIso()).with("did" to did.joinToString("\n"), "save" to b)); practiceSkill("sk_art", (m / 20).toInt().coerceIn(2, 18)) }; onClose() }, Modifier.fillMaxWidth().padding(top = 18.dp), kind = ButtonKind.LEAF, icon = "moon", big = true)
    } }
}

/** 特休、病假：交件日自動往後推，通知寫好，要不要傳由你決定。 */
@Composable
private fun LeaveSheet(vm: LifaViewModel, d: LocalDate, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; var kind by rememberSaveable { mutableStateOf("sick") }; var n by rememberSaveable { mutableIntStateOf(1) }; var from by rememberSaveable { mutableIntStateOf(0) }; var ok by rememberSaveable { mutableStateOf(false) }; var push by rememberSaveable { mutableStateOf(true) }; val start = d.plusDays(from.toLong()); val plan by produceState<List<Moved>>(emptyList(), n, from, ok) { if (!ok) value = vm.repo.leavePlan(start, n) }; var shown by remember { mutableStateOf<List<Moved>>(emptyList()) }
    TeaSheet(onClose) { Column(Modifier.verticalScroll(rememberScrollState())) {
        Text(if (ok) "假請好了" else "請假", style = MaterialTheme.typography.headlineSmall, color = p.ink)
        if (!ok) { SegTabs(listOf(ChipOption("sick", "病假", "bed"), ChipOption("vac", "特休", "sun")), kind, { kind = it }, Modifier.padding(top = 10.dp)); Row(Modifier.padding(top = 12.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(0 to "今天", 1 to "明天", 2 to "後天").forEach { (k, t) -> Chip(t, from == k, { from = k }) } }; Row(Modifier.padding(top = 8.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(1, 2, 3, 5, 10).forEach { k -> Chip("$k 個工作天", n == k, { n = k }) } }
            if (plan.isEmpty()) Hint("手上沒有要改日期的案子，放心休息。", Modifier.padding(top = 14.dp)) else { ToggleRow("交件日一起往後推", push, { push = it }, icon = "calendar"); if (push) plan.forEach { m -> Text("${m.job.title}：${m.from.monthValue}/${m.from.dayOfMonth} → ${m.to.monthValue}/${m.to.dayOfMonth}", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp)) } }
            NookButton("請假", { shown = if (push) plan else emptyList(); val x = shown; vm.exec { leaveTake(start, n, kind, x) }; SoundFx.play(Cue.STAMP); if (x.isEmpty()) onClose() else ok = true }, Modifier.fillMaxWidth().padding(top = 16.dp), kind = ButtonKind.LEAF, icon = "check", big = true)
        } else { Hint("要不要通知由你決定。複製之後可以再改。", Modifier.padding(top = 4.dp)); shown.forEach { m -> var en by remember { mutableStateOf(false) }
            fun day(x: LocalDate): String { return if (en) x.format(java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.UK)) else "${x.monthValue}/${x.dayOfMonth}" }
            val t = (if (en) Office.LATE_EN else Office.LATE).replace("{稿}", m.job.title).replace("{舊}", day(m.from)).replace("{新}", day(m.to))
            LifaCard(Modifier.padding(top = 10.dp)) { Text(m.job.client.ifBlank { m.job.title }, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp)); Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("複製", { ShareOut.copy(ctx, t, "通知") }, kind = ButtonKind.LEAF, icon = "copy", small = true); NookButton(if (en) "中文" else "English", { en = !en }, kind = ButtonKind.GHOST, small = true) } } }; NookButton("好了，去休息", onClose, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.SOFT, icon = "cup") }
    } }
}
