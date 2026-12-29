// File: app/src/main/java/app/everley/lifaos/ui/screens/care/InsightScreen.kt
package app.everley.lifaos.ui.screens.care

import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.data.repository.museSet
import app.everley.lifaos.data.repository.ahead
import app.everley.lifaos.data.repository.Ahead
import app.everley.lifaos.data.repository.createMicroQuest
import app.everley.lifaos.data.repository.todoAdd
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.screens.safe.PinGate
import app.everley.lifaos.ui.screens.tea.TeaSheet
import java.time.LocalDate

/** 洞察：把記過的事放在一起看。只在手機裡算，只說看得到的。 */
@Composable
fun InsightScreen(scope: AppScope) { PinGate(scope.vm) { InsightBody(scope) } }

private class Ask1(val q: String, val icon: String, val sides: Set<Side1>, val none: String)
private val ASKS = listOf(
    Ask1("什麼讓我比較安穩？", "leaf", setOf(Side1.MIND, Side1.MAKE, Side1.SPIRIT), "calm"), Ask1("為什麼最近這麼累？", "battery", setOf(Side1.BODY, Side1.LIFE, Side1.PEOPLE), "tired"), Ask1("什麼時候適合學習？", "feather", setOf(Side1.STUDY), "study"),
    Ask1("錢都花到哪裡去？", "wallet", setOf(Side1.LIFE), "money"), Ask1("跟誰相處比較不累？", "chat", setOf(Side1.PEOPLE), "people"), Ask1("最近都在做什麼？", "clock", emptySet(), "recent"),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InsightBody(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors
    val b by Brain.now.collectAsStateWithLifecycle(); val meta = vm.rows("rec_muse") { it.recordDao().observeKind("meta") }.firstOrNull { it.id == MUSE }; val set = remember(meta) { MuseSet(meta ?: RecordEntity(MUSE, "meta")) }
    var side by rememberSaveable { mutableStateOf("all") }; var days by remember { mutableStateOf<Pair<String, List<LocalDate>>?>(null) }; var ask by remember { mutableStateOf<Ask1?>(null) }; var setup by rememberSaveable(scope.sub) { mutableStateOf(scope.sub == "set") }; var day by remember { mutableStateOf<LocalDate?>(null) }
    LaunchedEffect(meta?.updatedAt) { vm.exec { think(force = true) } }
    val seen = b.looks.count { it.seen }; var ah by remember { mutableStateOf(Ahead()) }; var turn by remember { mutableStateOf(0) }; LaunchedEffect(b, turn, meta?.updatedAt) { ah = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { runCatching { vm.repo.ahead(b) }.getOrDefault(Ahead()) } }
    ScreenList {
        b.heed?.let { h -> item(key = "heed") { LifaCard(accent = p.sakura) { Row { LifaIcon("heart", null, size = 34.dp); Text(h, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 12.dp)) }; Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("排成一頁給醫師", { scope.open("weekly") }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "scroll", small = true); NookButton("平安卡", { scope.open("safety") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "buoy", small = true) }; Hint("這不是診斷，只是和你平常不太一樣。", Modifier.padding(top = 8.dp)) } } }
        item(key = "today") {
            LifaCard(accent = when (b.load) { 0 -> p.ice; 1 -> p.leaf; else -> p.star }) {
                Text("今天的分量：${b.loadName}", style = MaterialTheme.typography.titleLarge, color = p.ink)
                Hint(when (b.load) { 0 -> "電量不多，全部自動變少。做一件就很夠。"; 1 -> "照平常的樣子就好。"; else -> "精神不錯。上限還是有放著，留一點給明天。" }, Modifier.padding(top = 2.dp))
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { MiniStat("feather", "新字 ${b.newWords}", p.ice, Modifier.weight(1f)); MiniStat("cards", "複習最多 ${b.reviews}", p.indigo, Modifier.weight(1f)); b.recall?.let { MiniStat("check", "記得 ${(it * 100).toInt()}%", p.leaf, Modifier.weight(1f)) } }
            }
        }
        if (set.on) item(key = "week_overview") { WeekOverviewCard(scope, b, set) }
        item(key = "ask") { SectionHeader("直接問") }
        item(key = "box") { AskBox(scope) }
        item(key = "asks") { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { ASKS.forEach { a -> Chip(a.q, false, { ask = a }, icon = a.icon) } } }
        aheadCards(scope, ah) { turn++ }
        item(key = "trial") { TrialCard(vm, b) }
        item(key = "fh") { SectionHeader("看得出來的事 ${b.finds.size}") }
        if (b.finds.isEmpty()) item(key = "none") { EmptyState(if (!b.on) "分析關著。想看的時候在下面打開。" else if (seen < Insight.NEED) "現在有 $seen 天的紀錄。滿 ${Insight.NEED} 天之後，這裡會開始有東西。\n不用每天記，也不用補。" else "目前的紀錄還看不出明顯規律。不用補記，照自己的步調就好。", icon = "chart") }
        else {
            item(key = "sides") { ChoiceChipRow(listOf(ChipOption("all", "全部", count = b.finds.size)) + Side1.entries.filter { s -> b.finds.any { it.side == s } }.map { s -> ChipOption(s.name, s.label, s.icon, b.finds.count { it.side == s }) }, side, { side = it }) }
            b.finds.filter { side == "all" || it.side.name == side }.forEach { f -> item(key = "f_" + f.id) { FindCard(vm, f, { days = f.text to f.days }, ({ scope.open(f.route.ifBlank { when (f.side) { Side1.MIND -> "sanctuary"; Side1.BODY -> "body"; Side1.STUDY -> "academy"; Side1.PEOPLE -> "people"; Side1.LIFE -> "today"; Side1.MAKE -> "atelier"; Side1.SPIRIT -> "witch" } }) })) } }
        }
        item(key = "maph") { SectionHeader("最近三十天") }
        item(key = "map") { LifaCard { DeedMap(b, { day = it }); Hint("一格是一天，點一下看那天的事件簿。空著的日子就是空著，沒有別的意思。", Modifier.padding(top = 8.dp)) } }
        item(key = "gem") { GemCard(vm) }
        item(key = "set") { NookButton(if (setup) "收起設定" else "要看哪些、誰看得到", { setup = !setup }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "sliders") }
        if (setup) {
            item(key = "s1") {
                LifaCard {
                    ToggleRow("智能分析", set.on, { v -> vm.exec { museSave("on" to if (v) "1" else "0"); think(true) } }, subtitle = "關掉之後，信、紙條和建議都回到固定的內容", icon = "chart")
                    Side1.entries.forEach { s -> ToggleRow(s.label, s !in set.off, { v -> vm.exec { museSave("off" to (if (v) set.off - s else set.off + s).joinToString(",") { it.name }); think(true) } }, icon = s.icon) }
                }
            }
            item(key = "s2") {
                LifaCard {
                    Text("霖蘅看得到什麼", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("身體和心情只用在私下陪你，不會寫進她的貼文、限動和便利貼。")
                    FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { DeedKind.entries.forEach { k -> val on = k !in set.hidden; PillToggle(k.label, on, { vm.exec { museSave("hide" to (if (on) set.hidden + k else set.hidden - k).joinToString(",") { it.name }) } }, icon = k.icon, accent = hexColor(k.color)) } }
                }
            }
            val mute = set.said.mute
            if (mute.isNotEmpty()) item(key = "s3") { LifaCard { Text("說過「少一點」的", style = MaterialTheme.typography.titleMedium, color = p.ink); FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { mute.forEach { m -> Chip(topicName(m) + "　放回來", false, { vm.exec { museMute(m, false) } }, icon = "undo") } } } }
        }
    }
    days?.let { (t, l) -> TeaSheet({ days = null }) { Text(t, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("根據這 ${l.size} 天，點一天看當時記了什麼", Modifier.padding(vertical = 8.dp)); FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { l.sortedDescending().take(60).forEach { d -> Chip("${d.monthValue}/${d.dayOfMonth}", false, { days = null; day = d }) } } } }
    day?.let { d -> DaySheet(vm, d, scope.open) { day = null } }
    ask?.let { a -> AnswerSheet(a, b, scope) { ask = null } }
}

fun topicName(t: String): String = DeedKind.entries.firstOrNull { it.name.lowercase() == t.removePrefix("her_") }?.label ?: when (t) { "mail" -> "歡迎回來"; "mood", "heed" -> "心情"; "due" -> "截稿"; "goal" -> "大目標"; "people" -> "生日"; "book" -> "讀到一半的書"; "insight" -> "洞察"; "sleep" -> "睡眠"; "tarot" -> "塔羅"; "capsule" -> "時間膠囊"; else -> t }

@Composable
private fun FindCard(vm: LifaViewModel, f: Finding, onDays: () -> Unit, onGo: (() -> Unit)?) {
    val p = LifaTheme.colors; var put by rememberSaveable(f.id) { mutableStateOf(false) }; val c = hexColor(f.side.color)
    val wrong: () -> Unit = { vm.exec { val r = museSet().r; museSave("bad" to (r.d("bad").split(',').filter { it.isNotBlank() } + f.id).distinct().joinToString(",")); think(true) }; LifaMessenger.banner("知道了，這一條以後不說", "洞察", "check") }
    LifaCard(onClick = if (f.days.isEmpty()) null else onDays) {
        Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(34.dp).clip(CircleShape).background(p.mix(c, 0.3f)), contentAlignment = Alignment.Center) { LifaIcon(f.side.icon, null, size = 20.dp, tint = p.inkOf(c)) }; Text(f.side.label, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.weight(1f).padding(start = 10.dp)); if (f.days.isNotEmpty()) Text("${app.everley.lifaos.data.content.Insight2.sure(f.weight)}・${f.days.size} 天", style = MaterialTheme.typography.labelMedium, color = p.ink3) }
        Text(f.text, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp))
        if (f.tip.isBlank()) Row(Modifier.padding(top = 6.dp)) { if (onGo != null) NookButton("去看看", onGo, kind = ButtonKind.GHOST, icon = "chev", small = true); NookButton("不準", wrong, kind = ButtonKind.GHOST, small = true) }
        if (f.tip.isNotBlank()) Row(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.surface2).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("bulb", null, size = 18.dp, tint = p.orange); Text(f.tip, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.weight(1f).padding(start = 8.dp)); if (onGo != null) NookButton("去看看", onGo, kind = ButtonKind.GHOST, small = true) }
        // 一則洞察給一個下一步：變成任務，或放進明天。只給生活上的事，不推商城和扭蛋
        if (f.tip.isNotBlank()) { if (put) Hint("放好了，做不做都可以。", Modifier.padding(top = 8.dp)) else Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val step = f.tip.substringBefore('。').trim().take(40)
            NookButton("變成任務", { put = true; vm.did(step, "flag", "放進任務公會", "guild") { createMicroQuest(step); app.everley.lifaos.data.repository.Gain() } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "flag", small = true)
            NookButton("不準", wrong, kind = ButtonKind.GHOST, small = true)
            NookButton("放進明天", { put = true; vm.did(step, "calendar", "明天的「今天」會看到", "today") { todoAdd(step, f.side.icon, TimeUtil.nightDay().plusDays(1)); app.everley.lifaos.data.repository.Gain() } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "calendar", small = true)
        } }
    }
}

/** 三十天的小格子：一列一種事，深淺是次數。 */
@Composable
private fun DeedMap(b: Now1, onDay: (LocalDate) -> Unit) {
    val p = LifaTheme.colors; val today = TimeUtil.today(); val l = (0 until 30).map { today.minusDays(29L - it) }; val by = b.deeds.groupBy { it.day }
    val kinds = DeedKind.entries.filter { k -> l.any { d -> by[d]?.any { it.kind == k } == true } }.sortedByDescending { k -> l.count { d -> by[d]?.any { it.kind == k } == true } }.take(9)
    if (kinds.isEmpty()) { Hint("這三十天還沒有紀錄。"); return }
    val line = p.surface2
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        kinds.forEach { k ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                LifaIcon(k.icon, null, size = 16.dp, tint = p.inkOf(hexColor(k.color))); Text(k.label, style = MaterialTheme.typography.labelSmall, color = p.ink2, maxLines = 1, modifier = Modifier.width(58.dp).padding(start = 4.dp))
                Canvas(Modifier.weight(1f).height(16.dp).semantics { contentDescription = "${k.label}，三十天裡有 ${l.count { d -> by[d]?.any { it.kind == k } == true }} 天" }.pointerInput(l.last()) { detectTapGestures { o -> onDay(l[(o.x / size.width * 30).toInt().coerceIn(0, 29)]) } }) {
                    val w = size.width / 30; l.forEachIndexed { i, d -> val n = by[d]?.count { it.kind == k } ?: 0; drawRoundRect(if (n == 0) line else hexColor(k.color), Offset(i * w + 1f, 1f), Size(w - 2f, size.height - 2f), CornerRadius(w * 0.32f), alpha = if (n == 0) 1f else (0.45f + n * 0.18f).coerceAtMost(1f)) }
                }
            }
        }
        Row(Modifier.padding(start = 74.dp)) { listOf(l.first(), l[10], l[20], l.last()).forEachIndexed { i, d -> Text(if (i == 3) "今天" else "${d.monthValue}/${d.dayOfMonth}", style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = if (i == 3) Modifier else Modifier.weight(1f)) } }
    }
}

/** 那一天的事件簿：從早到晚，點了就去那個地方。 */
@Composable
fun DaySheet(vm: LifaViewModel, d: LocalDate, open: (String) -> Unit, onClose: () -> Unit) {
    val p = LifaTheme.colors; val l by produceState<List<Deed>?>(null, d) { value = vm.repo.dayBook(d, d) }
    TeaSheet(onClose) {
        Text("${d.monthValue} 月 ${d.dayOfMonth} 日的事件簿", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(bottom = 10.dp))
        val x = l
        if (x == null) Hint("翻一下……") else if (x.isEmpty()) EmptyState("這天沒有留下紀錄。大概只是好好過了一天。", icon = "leaf")
        else DeedLines(x) { onClose(); open(it) }
    }
}

@Composable
fun DeedLines(l: List<Deed>, onGo: (String) -> Unit) {
    val p = LifaTheme.colors
    Column { l.forEach { x -> val c = hexColor(x.kind.color); Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClickLabel = x.kind.label) { onGo(x.route) }.padding(vertical = 7.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { Text("%02d:%02d".format(x.at.hour, x.at.minute), style = MaterialTheme.typography.labelMedium, color = p.ink3, modifier = Modifier.width(44.dp)); Box(Modifier.size(30.dp).clip(CircleShape).background(p.mix(c, 0.3f)), contentAlignment = Alignment.Center) { LifaIcon(x.kind.icon, null, size = 17.dp, tint = p.inkOf(c)) }; Text(x.title, style = MaterialTheme.typography.bodyMedium, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 10.dp)) } } }
}

@Composable
private fun AnswerSheet(a: Ask1, b: Now1, scope: AppScope, onClose: () -> Unit) {
    val p = LifaTheme.colors; val today = TimeUtil.today(); val near = b.deeds.filter { it.day > today.minusDays(14) }; val l = b.looks
    val say = ArrayList<String>(); val f = b.finds.filter { it.side in a.sides }.let { x -> if (a.none == "calm") x.filter { it.id.startsWith("calm") || it.id == "sleep_calm" } else if (a.none == "money") x.filter { it.id.contains("spend") } else x }
    when (a.none) {
        "recent" -> { near.groupingBy { it.kind }.eachCount().entries.filter { !it.key.private }.sortedByDescending { it.value }.take(6).forEach { say += "${it.key.label}：${it.value} 次" }; near.filter { it.kind == DeedKind.ART || it.kind == DeedKind.JOB || it.kind == DeedKind.READ }.takeLast(3).forEach { say += "${it.day.monthValue}/${it.day.dayOfMonth} ${it.title}" } }
        "money" -> near.filter { it.kind == DeedKind.MONEY }.let { m -> if (m.isNotEmpty()) { say += "這兩週花了 ${m.sumOf { it.num }.toInt()} 元，一共 ${m.size} 筆"; m.sortedByDescending { it.num }.take(3).forEach { say += "${it.title} ${it.num.toInt()} 元（${it.day.monthValue}/${it.day.dayOfMonth}）" } } }
        "tired" -> { val s = l.takeLast(7).mapNotNull { it.sleep }; if (s.size >= 3) say += "最近 ${s.size} 天平均睡 %.1f 小時，最短的一天 %.1f 小時".format(s.average(), s.min()); val busy = l.takeLast(7).count { it.events >= 3 }; if (busy > 0) say += "這週有 $busy 天排了 3 件以上的事"; val ache = l.takeLast(7).count { it.ache }; if (ache > 0) say += "這週有 $ache 天記了不舒服"; val ppl = near.count { it.kind == DeedKind.PEOPLE && it.day > today.minusDays(7) }; if (ppl > 1) say += "這週見人或回訊息 $ppl 次" }
        "study" -> { val w = b.deeds.filter { it.kind == DeedKind.WORD || it.kind == DeedKind.READ }; if (w.size >= 8) { val h = w.groupBy { when (it.at.hour) { in 5..10 -> "早上"; in 11..16 -> "下午"; in 17..20 -> "傍晚"; else -> "晚上" } }.maxBy { it.value.size }; say += "你最常在${h.key}讀書或練英文（${w.size} 次裡有 ${h.value.size} 次）" } }
    }
    TeaSheet(onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(a.icon, null, size = 30.dp); Text(a.q, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp)) }
        Spacer(Modifier.height(10.dp))
        if (say.isEmpty() && f.isEmpty()) Text("現在的紀錄還看不出來。多幾天之後再問一次，不用特別為了這個去記。", style = MaterialTheme.typography.bodyLarge, color = p.ink)
        say.forEach { Row(Modifier.padding(vertical = 4.dp)) { Text("・", color = p.ink2); Text(it, style = MaterialTheme.typography.bodyLarge, color = p.ink) } }
        f.take(4).forEach { x -> Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface).padding(14.dp)) { Text(x.text, style = MaterialTheme.typography.bodyLarge, color = p.ink); if (x.tip.isNotBlank()) Hint(x.tip, Modifier.padding(top = 4.dp)) } }
        if (a.none == "tired") NookButton("今天只看一件事就好", { onClose(); scope.vm.setEnergy(app.everley.lifaos.data.preferences.EnergyMode.LOW); scope.home() }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.SOFT, icon = "battery")
        Hint("只說一起出現的事，不代表一件造成另一件。", Modifier.padding(top = 12.dp))
    }
}
