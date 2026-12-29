// File: app/src/main/java/app/everley/lifaos/ui/screens/academy/GedPage.kt
package app.everley.lifaos.ui.screens.academy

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
/** 學力鑑定模擬考的一次（id gr_…）：data：a_科 每題選了第幾個、t_科 開始時間、s_科 分數、m_科 用了幾分鐘 */
const val GED = "ac_ged"

/** 模擬考的一天：五科，照真的時間。中途關掉也會留著答案。 */
@Composable
internal fun GedPage(vm: LifaViewModel, onLesson: (String) -> Unit, onBack: () -> Unit) {
    val p = LifaTheme.colors; val runs = vm.recs(GED).sortedByDescending { it.at }; val run = runs.firstOrNull { it.state == "on" }; var paper by rememberSaveable { mutableStateOf("") }; var see by rememberSaveable { mutableStateOf("") }; val g = Campus.gedYear(TimeUtil.today())
    val x = Ged.papers.firstOrNull { it.id == paper }
    if (run != null && x != null) { androidx.activity.compose.BackHandler { paper = "" }; GedPaper(vm, run, x) { paper = "" }; return }
    runs.firstOrNull { it.id == see }?.let { r -> androidx.activity.compose.BackHandler { see = "" }; GedReview(r) { see = "" }; return }
    val m = rememberNow(true, 30_000).let { java.time.LocalTime.now().let { it.hour * 60 + it.minute } }
    ScreenList {
        item(key = "h") { BackHead(cz("學力鑑定準備", "Equivalency study"), onBack) }
        item(key = "n") { LifaCard(accent = p.leaf) { Text(cz("五科，一天考完", "Five papers, one day"), style = MaterialTheme.typography.titleLarge, color = p.ink); Text(cz("每科 60 分及格。同一次考試如果各科都達 50 分且平均達 60 分，也可通過。分年累計則需每科達 60 分。", "Pass all papers at 60, or in one sitting score at least 50 per paper and average 60. Individual credits require 60."), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp)); Hint(cz("預計 ${g.year} 年 8 月報名、10 月考試，正式日期要等公告。題目是學院自己出的，每科 ${Ged.COUNT} 題，分數只當參考。國文的寫作另外在寫作課練。", "Expected in October ${g.year}; dates to be announced. Questions are our own, ${Ged.COUNT} per paper."), Modifier.padding(top = 8.dp)) } }
        item(key = "sc") { LifaCard { Text(cz("考什麼", "What's on it"), style = MaterialTheme.typography.titleMedium, color = p.ink); Text(cz("依 115 年度官方公告，普通型考國文、數學、英文、自然（物理、化學、生物及生活科技）、社會（歷史、地理及公民與社會）。範圍以該年度高中三年部定必修為準。練歷屆試題找出弱點，再回教材補足，下一年度請重新核對簡章。", "The 2026 official notice lists Chinese, Mathematics, English, Science and Social Studies. Check the new annual exam prospectus for exact scope. Social studies is history, geography and civics."), style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp)); Hint(cz("115 年度（2026）已辦理完畢：8/14–17 報名、10/4 考試。未來日期僅為規劃參考。", "For reference only: the 2026 cycle is over. Registration was 14–17 August; exam 4 October."), Modifier.padding(top = 4.dp)) } }
        item(key = "official_guidance") {
            val uri = androidx.compose.ui.platform.LocalUriHandler.current
            LifaCard {
                Text(cz("現實考試資訊", "Official exam information"), style = MaterialTheme.typography.titleMedium, color = p.ink)
                Hint(cz("這是自學用模擬考，不是官方考試或學分。下一次報名資格、日期與範圍以當年度簡章為準。", "This is independent practice, not official credit. Check the current prospectus."))
                NookButton(cz("教育部 115 年公告", "2026 MOE notice"), { uri.openUri("https://www.edu.tw/News_Content.aspx?n=9E7AC85F1954DDA8&s=5C74F59F45B695EE&sms=169B8E91BB75571F") }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "book")
                NookButton(cz("學力鑑定考試辦法", "Official regulations"), { uri.openUri("https://law.moj.gov.tw/LawClass/LawAll.aspx?PCode=H0060064") }, Modifier.fillMaxWidth().padding(top = 6.dp), kind = ButtonKind.GHOST, icon = "scroll")
            }
        }
        item(key = "actual_paper") { OfficialExamCard(vm, onLesson) }
        item(key = "short_practice") { SectionHeader(cz("App 短測（非官方完整試卷）", "Short app practice (not an official full paper)")) }
        if (run == null) item(key = "go") { NookButton(cz("開始 App 短測", "Start short practice"), { vm.save(RecordEntity(TimeUtil.newId("gr"), GED, "模擬考", state = "on", num2 = kotlin.random.Random.nextInt(1, 99_999).toDouble(), at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso())); SoundFx.play(Cue.OPEN) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "timer", big = true) }
        else {
            val left = Ged.papers.filter { run.d("s_${it.id}").isBlank() }
            item(key = "now") { val n = left.firstOrNull { m < it.from + it.minutes }; if (n != null && m >= 7 * 60 && m < 16 * 60 + 20) Hint(if (m < n.from) cz("照真的時間：${n.zh} ${minToHm(n.from)} 開始，還有 ${n.from - m} 分鐘", "On the real clock: ${n.en} at ${minToHm(n.from)}") else cz("照真的時間：現在是${n.zh}", "On the real clock: ${n.en} now"), Modifier.padding(horizontal = 8.dp)) }
            Ged.papers.forEach { q -> item(key = q.id) { val s = run.d("s_${q.id}"); val on = run.d("t_${q.id}").isNotBlank(); ListRow(cz(q.zh, q.en), subtitle = "${minToHm(q.from)}–${minToHm(q.from + q.minutes)}・" + cz("${q.minutes} 分鐘", "${q.minutes} min") + if (s.isNotBlank()) cz("・$s 分", " · $s") else if (on) cz("・寫到一半", " · in progress") else "", icon = if (s.isNotBlank()) "check" else Campus.icon(q.courses[0]), onClick = if (s.isNotBlank()) null else ({ SoundFx.play(Cue.OPEN); paper = q.id })) } }
            item(key = "drop") { NookButton(cz("這次先不考了", "Drop this one"), { vm.delete(run) }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "x", small = true) }
        }
        val old = runs.filter { it.state == "done" }; if (old.isNotEmpty()) { item(key = "oh") { SectionHeader(cz("考過的", "Results")) }; old.forEach { r -> item(key = r.id) { ListRow(TimeUtil.friendly(r.at), subtitle = Ged.papers.map { cz(it.zh, it.en) + " " + r.d("s_${it.id}") }.joinToString("・"), icon = "crown", trailing = { Text("${r.num.toInt()}", style = MaterialTheme.typography.titleLarge, color = p.ink) }, onClick = { see = r.id }, menu = listOf(QuickItem("刪掉這次", "trash") { vm.delete(r) })) } }
            if (old.size >= 2) item(key = "mv") { Hint(cz("第一次 ${old.last().num.toInt()}，最近 ${old.first().num.toInt()}", "First ${old.last().num.toInt()}, latest ${old.first().num.toInt()}"), Modifier.padding(horizontal = 8.dp)) } }
        item(key = "nm") { Hint(cz("考試日要早起。九月起每三天提早 15 分鐘起床，睡覺也跟著提早。身心障礙考生的加分方式，以當年簡章為準。", "Exam day starts early. From September, wake 15 minutes earlier every three days, and sleep earlier too."), Modifier.padding(horizontal = 8.dp)) }
    }
}

@Composable
private fun GedPaper(vm: LifaViewModel, run: RecordEntity, x: Ged.Paper, onBack: () -> Unit) {
    val p = LifaTheme.colors; val seed = run.num2.toInt(); val qs = remember(run.id, x.id) { Ged.pick(x, seed + x.from) }; var got by rememberSaveable(run.id, x.id) { mutableStateOf(run.d("a_${x.id}").split(',').mapNotNull { it.toIntOrNull() }.let { l -> List(qs.size) { l.getOrElse(it) { -1 } } }) }
    val t0 = rememberSaveable(run.id, x.id) { run.d("t_${x.id}").toLongOrNull() ?: System.currentTimeMillis() }; val left = x.minutes * 60 - ((rememberNow(true, 1000) - t0) / 1000).toInt(); var at by rememberSaveable(x.id) { mutableIntStateOf(got.indexOfFirst { it < 0 }.coerceAtLeast(0)) }; var end by remember { mutableStateOf(false) }
    fun store(l: List<Int>) { vm.exec { val dao = database.recordDao(); dao.getById(run.id)?.let { dao.upsert(it.with("a_${x.id}" to l.joinToString(","), "t_${x.id}" to "$t0")) } } }
    fun submit() { val ok = qs.indices.map { i -> got[i] >= 0 && Academy.mixed(qs[i].second, seed)[got[i]].second }; val s = if (qs.isEmpty()) 0 else Math.round(ok.count { it } * 100f / qs.size)
        vm.act("${x.zh}考完了", "crown") { val dao = database.recordDao(); val r0 = dao.getById(run.id)!!.with("a_${x.id}" to got.joinToString(","), "s_${x.id}" to "$s", "m_${x.id}" to "${(System.currentTimeMillis() - t0) / 60_000}"); val all = Ged.papers.mapNotNull { r0.d("s_${it.id}").toDoubleOrNull() }; val full = all.size == Ged.papers.size
            dao.upsert(r0.copy(state = if (full) "done" else "on", num = if (all.isEmpty()) 0.0 else all.average(), updatedAt = TimeUtil.nowIso())); qs.forEachIndexed { i, (l, a) -> answered(l.id, a, ok[i]) }
            if (full) examDone("ged", "學力鑑定模擬考", (all.average() / 100).toFloat(), Ged.papers.associate { it.zh to (r0.d("s_${it.id}").toFloat() / 100) }, mapOf("band" to "${all.average().toInt()}")) else practiceSkill("sk_write", 20) }
        onBack() }
    LaunchedEffect(Unit) { if (run.d("t_${x.id}").isBlank()) store(got) }
    if (qs.isEmpty()) return onBack()
    val (l, a) = qs[at]; val blank = got.count { it < 0 }
    ScreenList {
        item(key = "h") { BackHead(cz(x.zh, x.en), onBack) { TagChip(if (left >= 0) TimeUtil.mmss(left * 1000L) else cz("時間到", "Time"), icon = "timer", accent = if (left < 300) p.orange else p.ice) } }
        if (left < 0) item(key = "over") { Hint(cz("時間到了。可以現在交，也可以寫完再交，用掉的時間會記下來。", "Time's up. Hand it in, or finish first; the time used is recorded."), Modifier.padding(horizontal = 8.dp)) }
        item(key = "grid") { Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(5.dp)) { qs.indices.forEach { i -> Box(Modifier.size(38.dp).clip(CircleShape).background(if (i == at) p.indigo else if (got[i] >= 0) p.mix(p.leaf, 0.45f) else p.surface).clickable(role = Role.Button) { at = i }, contentAlignment = Alignment.Center) { Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = if (i == at) Color.White else p.ink) } } } }
        item(key = "q$at") { LifaCard { Text("${at + 1}. ${a.q}", style = MaterialTheme.typography.titleMedium, color = p.ink); Academy.mixed(a, seed).forEachIndexed { k, (s, _) -> Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(if (got[at] == k) p.mix(p.star, 0.5f) else p.surface2).clickable(role = Role.RadioButton) { SoundFx.play(Cue.TAP); got = got.toMutableList().also { it[at] = k }; store(got) }.padding(horizontal = 16.dp, vertical = 13.dp)) { Text(s, style = MaterialTheme.typography.bodyLarge, color = p.ink) } } } }
        item(key = "nav") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton(cz("上一題", "Back"), { at-- }, Modifier.weight(1f), kind = ButtonKind.SOFT, enabled = at > 0); NookButton(cz("下一題", "Next"), { at++ }, Modifier.weight(1.4f), kind = ButtonKind.LEAF, icon = "chev", enabled = at < qs.lastIndex) } }
        item(key = "sub") { NookButton(if (blank > 0) cz("交卷（還有 $blank 題空著）", "Hand in ($blank blank)") else cz("交卷", "Hand in"), { end = true }, Modifier.fillMaxWidth(), kind = if (blank == 0) ButtonKind.LEAF else ButtonKind.GHOST, icon = "check") }
    }
    if (end) TeaSheet({ end = false }) { Text(cz("交出${x.zh}？", "Hand in ${x.en}?"), style = MaterialTheme.typography.headlineSmall, color = p.ink); if (blank > 0) Hint(cz("還有 $blank 題空著。空著不倒扣，猜一個也可以。", "$blank blank. No penalty for guessing."), Modifier.padding(top = 4.dp)); Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton(cz("再看看", "Not yet"), { end = false }, Modifier.weight(1f), kind = ButtonKind.SOFT); NookButton(cz("交卷", "Hand in"), { end = false; submit() }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check") } }
}

/** 考完看這裡：過了沒、最弱的兩個單元、錯的題目。 */
@Composable
private fun GedReview(r: RecordEntity, onBack: () -> Unit) {
    val p = LifaTheme.colors; val seed = r.num2.toInt(); val sc = Ged.papers.associateWith { r.d("s_${it.id}").toDoubleOrNull() ?: 0.0 }; val ok = Ged.pass(sc.values)
    val rows = remember(r.id) { Ged.papers.flatMap { x -> val a = r.d("a_${x.id}").split(',').map { it.toIntOrNull() ?: -1 }; Ged.pick(x, seed + x.from).mapIndexed { i, (l, q) -> Triple(l, q, a.getOrElse(i) { -1 }.let { k -> k >= 0 && Academy.mixed(q, seed)[k].second }) } } }
    val weak = rows.groupBy { it.first.course to it.first.unit }.filter { it.value.size >= 3 }.mapValues { e -> e.value.count { it.third } / e.value.size.toFloat() }.entries.sortedBy { it.value }.take(2)
    ScreenList {
        item(key = "h") { BackHead(cz("這次的結果", "Your result"), onBack) }
        item(key = "s") { LifaCard(accent = if (ok) p.leaf else p.star) { Text(if (ok) cz("短測已達參考目標", "Practice target reached") else cz("再補幾科就到了", "A few papers to go"), style = MaterialTheme.typography.titleLarge, color = p.ink); BigNumber("${r.num.toInt()}"); sc.forEach { (x, v) -> Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Text(cz(x.zh, x.en), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.width(64.dp)); LifaProgressBar((v / 100).toFloat(), Modifier.weight(1f), color = if (v >= 60) p.leaf else p.star, height = 12.dp); Text("${v.toInt()}", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.width(44.dp), textAlign = TextAlign.End); Hint("${r.d("m_${x.id}")} 分鐘", Modifier.width(64.dp).padding(start = 8.dp)) } } } }
        if (weak.isNotEmpty()) item(key = "w") { LifaCard { Text(cz("接下來兩週只看這兩個單元", "For the next two weeks, only these two units"), style = MaterialTheme.typography.titleMedium, color = p.ink); weak.forEach { (k, v) -> Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(Campus.icon(k.first), null, size = 24.dp); Text(Campus.name(k.first).first + "・" + k.second, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f).padding(start = 10.dp)); Text("${(v * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = p.ink) } } } }
        val miss = rows.filter { !it.third }; if (miss.isNotEmpty()) item(key = "mh") { SectionHeader(cz("錯的 ${miss.size} 題，都收進錯題本了", "${miss.size} missed, all in your mistakes book")) }
        miss.take(60).forEachIndexed { i, (l, q, _) -> item(key = "m$i") { LifaCard { Hint(l.zh); Text(q.q, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(q.picks[q.right], style = MaterialTheme.typography.bodyLarge, color = p.inkOf(p.leaf), modifier = Modifier.padding(top = 6.dp)); if (q.why.isNotBlank()) Hint(q.why) } } }
    }
}
