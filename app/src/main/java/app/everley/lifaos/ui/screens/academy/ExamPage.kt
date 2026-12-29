// File: app/src/main/java/app/everley/lifaos/ui/screens/academy/ExamPage.kt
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

/** 考場：分班、小考、期中期末、托福雅思模擬。考差可以重考，只留最好的。 */
@Composable
internal fun ExamPage(vm: LifaViewModel, tabs: @Composable () -> Unit, go: (String) -> Unit) {
    val p = LifaTheme.colors; val l = vm.recs(Ac.EXAM).sortedByDescending { it.at }; val ev = Campus.today(TimeUtil.today()); val placed = l.any { it.tag == "place" }; val taught = vm.recs(Ac.LESSON).count { it.state == "done" }
    val walk = walkOn(vm, FirstWalk.EXAM);val me=Ac.me(vm.recs(Ac.ME));val mode=me.d("rhythmMode")
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "s") { val s = Senpai.pick(Senpai.before, TimeUtil.today().toEpochDay()); Bubble(cz("學姊霖蘅", "Rainne"), s.zh, s.en) }
        item(key = "place") { LifaCard(accent = if (placed) null else p.star) { Text(cz("分班測驗", "Placement test"), style = MaterialTheme.typography.titleLarge, color = p.ink); Text(cz("26 題，五個領域各考一點。只用來決定從哪裡開始，沒有不及格。", "26 questions across every programme. It only decides where you start."), style = MaterialTheme.typography.bodyMedium, color = p.ink2); NookButton(if (placed) cz("三個月後再測一次就好", "Take it again") else cz("開始", "Start"), { go("test-place") }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = if (placed) ButtonKind.SOFT else ButtonKind.LEAF, icon = "flag") } }
        if (walk) item(key = "walk") { FirstSteps(vm, FirstWalk.EXAM) { go(it.removePrefix("academy/")) } }
        // 這學期的考試：期中、期末各一週，一晚一科
        val d = TimeUtil.today(); val term = Campus.school(d); val weeks = Campus.around(d).filter { it.kind == "exam" && it.from in term.from..term.to }.sortedBy { it.from }; val on = weeks.firstOrNull { d in it.from..it.to }
        weeks.forEach { e -> item(key = "ex${e.from}") { val past = e.to < d; LifaCard(accent = if (e === on) p.indigo else null) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("crown", null, size = 38.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(cz(e.zh, e.en), style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("${e.from.monthValue}/${e.from.dayOfMonth}–${e.to.monthValue}/${e.to.dayOfMonth}・" + if (e === on) cz("進行中", "on now") else if (past) cz("考完了，兩週內可以補考", "finished; make-ups for two weeks") else cz("還有 ${TimeUtil.daysBetween(d, e.from)} 天", "${TimeUtil.daysBetween(d, e.from)} days away")) } }
            generateSequence(e.from) { it.plusDays(1) }.takeWhile { it <= e.to.plusDays(if(app.everley.lifaos.data.content.DawnPlan.active(mode))3 else 0) }.mapNotNull { x -> if(app.everley.lifaos.data.content.DawnPlan.sourceDay(x,mode) !in e.from..e.to)null else Ac.periods(x,me,Ac.maxLoad(me),emptyMap()).firstOrNull{it.course.startsWith("exam-")}?.let{x to it} }.forEach { (x, q) -> val id = q.course.drop(5); val got = l.filter { it.refId == id && it.tag == (if ("期中" in e.zh) "mid" else "fin") }.maxOfOrNull { it.num }; Row(Modifier.fillMaxWidth().padding(top = 9.dp).clip(RoundedCornerShape(18.dp)).background(if (x == d) p.mix(p.star, 0.35f) else p.surface2).clickable(role = Role.Button) { SoundFx.play(Cue.OPEN); go("paper-$id") }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(Campus.icon(id), null, size = 24.dp); Text(cz(Campus.name(id).first, Campus.name(id).second), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f).padding(start = 10.dp)); Text(if (got != null) Gradebook.letter(got) else "${x.monthValue}/${x.dayOfMonth} "+"%02d:%02d".format(q.from/60,q.from%60), style = MaterialTheme.typography.labelLarge, color = p.ink2) } } } } }
        item(key = "wk") { val w = Campus.week(d); LifaCard { Text(cz("這週的小考", "This week's quizzes"), style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(cz("每科十分鐘。最低的兩次不算。", "Ten minutes each. The lowest two are dropped.")); if (w == 0 || "Semester" !in term.en) Text(cz("開始上課之後才有。", "They start with classes."), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp)) else School.CORE.forEach { id -> val c = Academy.course(id) ?: return@forEach; if (w * 2 <= c.lessons.size) { val got = l.filter { it.refId == id && it.tag == "wq" && it.d("part") == "$w" }.maxOfOrNull { it.num }; Row(Modifier.fillMaxWidth().padding(top = 9.dp).clip(RoundedCornerShape(18.dp)).background(p.surface2).clickable(role = Role.Button) { SoundFx.play(Cue.OPEN); go("wq-$id-$w") }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(c.icon, null, size = 24.dp); Text(cz(c.zh, c.en), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f).padding(start = 10.dp)); if (got != null) Text(Gradebook.letter(got), style = MaterialTheme.typography.titleMedium, color = p.ink) else LifaIcon("chev", null, size = 18.dp) } } } } }
        item(key = "ged") { val runs = vm.recs(GED).filter { it.state == "done" }; val sc = runs.maxByOrNull { it.at }; LifaCard(accent = p.leaf, onClick = { SoundFx.play(Cue.OPEN); go("ged") }) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("crown", null, size = 40.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(cz("學力鑑定模擬考", "Equivalency mock exam"), style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(cz("國文 80、數學 70、英文 60、自然 70、社會 70 分鐘，照真的時間表", "Five papers on the real timetable") + if (sc != null) cz("・最近平均 ${sc.num.toInt()}", " · last average ${sc.num.toInt()}") else "") }; LifaIcon("chev", null, size = 20.dp) } } }
        item(key = "mh") { SectionHeader(cz("托福與雅思模擬", "TOEFL and IELTS mocks")) }
        Mock.papers.forEach { x -> item(key = x.id) { val best = l.filter { it.d("paper") == x.id }; ListRow(cz(if (x.exam == "toefl") "托福模擬 ${x.id.last()}" else "雅思模擬 ${x.id.last()}", x.title), subtitle = if (best.isEmpty()) cz("可以一科一科考", "Take it one section at a time") else cz("估計 ", "Estimate ") + best.maxOf { it.d("band") } + cz("・考過 ${best.size} 科次", " · ${best.size} sections taken"), icon = "crown", onClick = { go("mock-${x.id}") }) } }
        item(key = "mn") { Hint(cz("題型照 2026 年的托福（四科各 1–6 級）與電腦版雅思，題目是自己編的，分數是估計，不是官方成績。", "Formats follow the 2026 TOEFL (bands 1–6) and computer-delivered IELTS. Questions are original; scores are estimates."), Modifier.padding(horizontal = 6.dp)) }
        if (l.isNotEmpty()) { item(key = "lh") { SectionHeader(cz("考過的", "Results")) }; l.take(20).forEach { e -> item(key = e.id) { ListRow(e.title, subtitle = TimeUtil.friendly(e.at) + e.data.filter { it.key.startsWith("p_") }.entries.joinToString("") { "・${it.key.drop(2)} ${((it.value.toDoubleOrNull() ?: 0.0) * 100).toInt()}%" }, icon = "crown", trailing = { Text(e.d("band").ifBlank { grade(e.num) }, style = MaterialTheme.typography.titleMedium, color = p.ink) }, menu = listOf(QuickItem("刪掉這次", "x") { vm.delete(e) })) } } }
    }
}

/** 從課本抽題的考試 */
@Composable
internal fun TestPage(vm: LifaViewModel, kind: String, onBack: () -> Unit) {
    val p = LifaTheme.colors; val done = Ac.done(vm.recs(Ac.LESSON)); var seed by rememberSaveable { mutableStateOf(kotlin.random.Random.nextInt(1, 99_999)) }; val r = remember(seed) { kotlin.random.Random(seed) }
    val units = remember { Academy.courses.flatMap { c -> c.lessons.groupBy { it.unit }.entries.mapIndexed { i, e -> "unit-${c.id}-$i" to (c to e.value) } }.toMap() }
    val back = vm.recs(Ac.LESSON).let { l -> remember(l.isEmpty(), seed) { Rev.due(l, TimeUtil.today()) } }
    val qs = remember(seed, kind, done.isEmpty(), back) {
        val all = Academy.courses.flatMap { c -> c.lessons.flatMap { l -> l.all.map { c to it } } }
        when (kind) {
            "place" -> Academy.courses.filter { it.id !in setOf("nature", "myth", "film", "game") }.flatMap { c -> val l = c.lessons; listOf(l[l.size / 4], l[l.size * 3 / 4]).mapNotNull { x -> x.asks.firstOrNull()?.let { c to it } } }
            "rev" -> back.flatMap { r0 -> Academy.lesson(r0.refId)?.let { l -> l.all.shuffled(r).take(3).map { Academy.course(l.course)!! to it } }.orEmpty() }
            "quiz" -> Academy.courses.flatMap { c -> c.lessons.filter { it.id in done }.flatMap { l -> l.all.map { c to it } } }.shuffled(r).take(10)
            in units -> units.getValue(kind).let { (c, l) -> l.flatMap { x -> x.all.map { c to it } }.shuffled(r).take(12) }
            else -> all.filter { it.first.track == kind }.let { a -> val had = Academy.courses.flatMap { it.lessons }.filter { it.id in done }.flatMap { it.all }.toSet(); (a.filter { it.second in had }.shuffled(r) + a.filter { it.second !in had }.shuffled(r)).take(20).shuffled(r) }
        }
    }
    var at by rememberSaveable(seed) { mutableStateOf(0) }; var got by rememberSaveable(seed) { mutableStateOf(listOf<Int>()) }; var saved by rememberSaveable(seed) { mutableStateOf(false) }; val title = when (kind) { "place" -> "分班測驗"; "rev" -> "複習"; "quiz" -> "每週小考"; in units -> "單元小考・" + units.getValue(kind).second.first().unit; else -> (Campus.today(TimeUtil.today())?.takeIf { it.kind == "exam" }?.zh ?: "練習考") + "・" + mapOf("ged" to "高中學力", "eng" to "英文", "art" to "藝術", "craft" to "神秘學", "biz" to "商業")[kind] }
    val ok = qs.indices.map { i -> got.getOrNull(i)?.let { k -> k >= 0 && Academy.mixed(qs[i].second, seed)[k].second } == true }; val parts = qs.indices.groupBy { qs[it].first.zh }.mapValues { (_, v) -> v.count { ok[it] } / v.size.toFloat() }; val share = if (qs.isEmpty()) 0f else ok.count { it } / qs.size.toFloat()
    LaunchedEffect(at) { if (at >= qs.size && qs.isNotEmpty() && !saved) { saved = true; if (kind == "rev") vm.did("複習完 ${back.size} 課", "refresh", "依實際答題結果安排下次複習", "academy") { reviewedGrades(back.associate { r -> r.refId to qs.indices.filter { i -> qs[i].first.lessons.any { it.id == r.refId && qs[i].second in it.all } }.let { ix -> ix.isNotEmpty() && ix.count { ok[it] } * 3 >= ix.size * 2 } }) } else vm.act(title, "crown") { examDone(if (kind in setOf("place", "quiz")) kind else if (kind in units) "unit" else "term", title, share, parts) }; if (kind != "place") vm.exec { qs.indices.forEach { i -> val a = qs[i].second; qs[i].first.lessons.firstOrNull { l -> a in l.all }?.let { answered(it.id, a, ok[i]) } } } } }
    ScreenList {
        item(key = "h") { BackHead(title, onBack) }
        if (at < qs.size) {
            item(key = "bar") { LifaProgressBar(at / qs.size.toFloat(), color = p.indigo) }; item(key = "q$at") { val (c, a) = qs[at]; Column { TagChip(cz(c.zh, c.en), icon = c.icon, accent = hexColor(c.color)); Spacer(Modifier.height(8.dp)); if (kind != "rev") AskCard(a, seed, -1, reveal = false) { k -> got = got + k; at++ } else { AskCard(a, seed, got.getOrElse(at) { -1 }) { k -> if (got.size == at) got = got + k }; if (got.size > at) NookButton(cz("下一題", "Next"), { at++ }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "chev", big = true) } } }
            item(key = "skip") { if (got.size == at) NookButton(cz("不確定，下一題", "Not sure, next"), { got = got + -1; at++ }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "chev") }
        } else if (qs.isEmpty()) item { EmptyState(if (kind == "rev") "今天沒有要複習的課。" else "還沒有上過課，先去上一課再來。", icon = "book") }
        else {
            item(key = "res") { LifaCard(accent = p.leaf) { Text(if (kind == "place") cz("知道從哪裡開始了", "Now we know where to start") else if (kind == "rev") cz("複習完了", "Reviewed") else cz("考完了", "All done"), style = MaterialTheme.typography.titleLarge, color = p.ink); if (kind != "place" && kind != "rev") BigNumber(grade(share.toDouble()), Modifier.padding(vertical = 6.dp)); parts.entries.sortedBy { it.value }.forEach { (n, v) -> Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) { Text(n, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.width(92.dp)); LifaProgressBar(v, Modifier.weight(1f), color = p.leaf, height = 10.dp) } }
                val low = parts.minByOrNull { it.value }?.key; if (low != null && kind != "rev") Text(cz("建議先從「$low」的第一課開始，一天一課就好。", "Suggested start: the first lesson of $low, one a day."), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp)); val s = Senpai.pick(if (share > 0.7f) Senpai.good else Senpai.soft, seed.toLong()); Spacer(Modifier.height(10.dp)); Bubble(cz("學姊霖蘅", "Rainne"), s.zh, s.en); if (kind != "rev") NookButton(cz("重考一次", "Retake"), { seed = kotlin.random.Random.nextInt(1, 99_999) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "refresh") } }
            val miss = qs.indices.filter { !ok[it] }; if (miss.isNotEmpty()) item(key = "mh") { SectionHeader(cz("可以再看一眼的", "Worth another look")) }
            miss.forEach { i -> item(key = "m$i") { val a = qs[i].second; LifaCard { Text(a.q, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(a.picks[a.right], style = MaterialTheme.typography.bodyLarge, color = p.inkOf(p.leaf), modifier = Modifier.padding(top = 6.dp)); Hint(a.why) } } }
        }
    }
}

/** 托福、雅思模擬：一科一科考，有時間提示但時間到不會被趕走。 */
@Composable
internal fun MockPage(vm: LifaViewModel, id: String, onBack: () -> Unit) {
    val p = LifaTheme.colors; val x = Mock.papers.firstOrNull { it.id == id } ?: return onBack(); var sec by rememberSaveable { mutableStateOf("") }; var run by rememberSaveable { mutableIntStateOf(-1) }; var t0 by rememberSaveable { mutableStateOf(0L) }; val s = x.sections.firstOrNull { it.id == sec }; val res = vm.recs(Ac.EXAM).filter { it.d("paper") == id }
    val names = mapOf("read" to ("閱讀" to "Reading"), "hear" to ("聽力" to "Listening"), "write" to ("寫作" to "Writing"), "speak" to ("口說" to "Speaking"))
    if (s != null) { androidx.activity.compose.BackHandler { Speak.stop(); sec = "" }; MockSection(vm, x, s, names[s.id]!!) { Speak.stop(); if (run >= 0 && x.sections.getOrNull(run)?.id == sec) { run++; t0 = System.currentTimeMillis() }; sec = "" }; return }
    if (run >= 0) { androidx.activity.compose.BackHandler { run = -1 }; val nx = x.sections.getOrNull(run); val now = rememberNow(nx != null && run > 0, 1000); val left = (600 - (now - t0) / 1000).coerceAtLeast(0)
        ScreenList { item(key = "h") { BackHead(cz("一次考完", "Full run"), { run = -1 }) }; item(key = "b") { LifaCard(accent = p.indigo) { if (nx == null) { Text(cz("四科都考完了", "All sections done"), style = MaterialTheme.typography.headlineSmall, color = p.ink); Text(cz("去喝水、走一走。成績在上一頁。", "Drink some water. Scores are on the previous page."), style = MaterialTheme.typography.bodyLarge, color = p.ink2) } else { Text(cz("第 ${run + 1} 科：${names[nx.id]!!.first}", "Section ${run + 1}: ${names[nx.id]!!.second}"), style = MaterialTheme.typography.headlineSmall, color = p.ink); Text(cz("${nx.minutes} 分鐘，開始之後就計時。", "${nx.minutes} minutes, timed from the start."), style = MaterialTheme.typography.bodyLarge, color = p.ink2); if (run > 0) { BigNumber(TimeUtil.mmss(left * 1000), Modifier.padding(top = 10.dp)); Hint(if (left > 0) cz("休息十分鐘，可以提早開始", "Ten-minute break; start early if you like") else cz("休息夠了就開始", "Start when you're ready")) } }; NookButton(if (nx == null) cz("看成績", "See scores") else cz("開始這一科", "Start this section"), { if (nx == null) run = -1 else sec = nx.id }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "chev", big = true) } }; item(key = "n") { Hint(cz("中途想停，按返回就好，考完的那幾科會留著。", "Stop any time; finished sections are kept."), Modifier.padding(horizontal = 8.dp)) } }; return }
    ScreenList {
        item(key = "h") { BackHead(cz(if (x.exam == "toefl") "托福模擬 ${id.last()}" else "雅思模擬 ${id.last()}", x.title), onBack) }
        item(key = "full") { LifaCard(accent = p.indigo) { Text(cz("四科一次考完", "All sections in one sitting"), style = MaterialTheme.typography.titleLarge, color = p.ink); Text(cz("照考試順序，每科計時，中間休息十分鐘。加起來約 ${x.sections.sumOf { it.minutes }} 分鐘，是正式考試的短版。", "In exam order with timers and ten-minute breaks. About ${x.sections.sumOf { it.minutes }} minutes: a short version of the real test."), style = MaterialTheme.typography.bodyMedium, color = p.ink2); NookButton(cz("開始", "Start"), { run = 0; SoundFx.play(Cue.OPEN) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "timer") } }
        x.sections.forEach { k -> item(key = k.id) { val b = res.filter { it.d("sec") == k.id }.maxByOrNull { it.num }; ListRow(cz(names[k.id]!!.first, names[k.id]!!.second), subtitle = cz("約 ${k.minutes} 分鐘", "about ${k.minutes} minutes") + if (b != null) cz("・最好 ${b.d("band")}", " · best ${b.d("band")}") else "", icon = when (k.id) { "read" -> "book"; "hear" -> "ear"; "write" -> "feather"; else -> "mic" }, onClick = { SoundFx.play(Cue.OPEN); sec = k.id }) } }
        val got = res.groupBy { it.d("sec") }.mapNotNull { e -> e.value.mapNotNull { it.d("band").toDoubleOrNull() }.maxOrNull() }; if (got.size >= 2) item(key = "sum") { LifaCard(accent = p.leaf) { Text(cz("目前估計總分", "Estimated overall so far"), style = MaterialTheme.typography.labelLarge, color = p.ink2); BigNumber("%.1f".format(Math.round(got.average() * 2) / 2.0)); Hint(cz("寫作和口說的分數由教授估，要考官才準。", "Writing and speaking are the professor's estimate.")) } }
    }
}

private class Gap(val head: String, val tail: String)
@Composable
private fun MockSection(vm: LifaViewModel, x: Mock.Paper, s: Mock.Section, name: Pair<String, String>, onBack: () -> Unit) {
    val p = LifaTheme.colors; val c = LocalContext.current; val t0 = rememberSaveable { System.currentTimeMillis() }; val now = rememberNow(true, 1000); val left = s.minutes * 60 - ((now - t0) / 1000).toInt()
    val pick = remember { mutableStateMapOf<String, Int>() }; val text = remember { mutableStateMapOf<String, String>() }; val heard = remember { mutableStateMapOf<Int, Int>() }; var over by rememberSaveable { mutableStateOf(false) }; var hand by remember { mutableStateOf<Mock.Item?>(null) }; val seed = 7
    fun speak(i: Int, body: String) { heard[i] = (heard[i] ?: 0) + 1; Speak.read(c, body.split('%').map { it.substringAfter(": ").trim() }, 0.95f, onFail = { LifaMessenger.banner("這支手機還沒有英文語音，到系統設定搜尋「文字轉語音」就能下載", "考場", "sound") }) {} }
    // 每一個可以對的地方：對不對
    fun marks(): List<Boolean> = s.items.flatMapIndexed { i, it -> when (it.kind) {
        "words" -> Mock.gaps(it.body).second.mapIndexed { k, g -> text["$i-$k"].orEmpty().trim().equals(g.second, true) }
        "build" -> listOf(text["$i-0"].orEmpty() == it.body)
        "form" -> it.blanks.mapIndexed { k, b -> text["$i-$k"].orEmpty().trim().lowercase().trimEnd('.').let { a -> b.second.any { w -> w.lowercase() == a } } }
        else -> it.asks.mapIndexed { k, a -> (pick["$i-$k"] ?: -1).let { v -> v >= 0 && if (it.kind == "tfng") v == a.right else Academy.mixed(a, seed)[v].second } }
    } }
    val scored = s.items.any { it.kind !in setOf("email", "disc", "task2", "chart", "repeat", "inter", "part1", "part2", "part3") }
    ScreenList {
        item(key = "h") { BackHead(cz(name.first, name.second), onBack) { TagChip(if (left >= 0) TimeUtil.mmss(left * 1000L) else cz("時間到了，寫完再走", "Time's up; finish the thought"), icon = "timer", accent = if (left < 60) p.orange else p.ice) } }
        s.items.forEachIndexed { i, it -> item(key = "i$i") { LifaCard {
            when (it.kind) {
                "words" -> { Text(cz("補完單字", "Complete the words"), style = MaterialTheme.typography.labelLarge, color = p.ink2); val (cut, g) = Mock.gaps(it.body)
                    Text(cut.mapIndexed { k, a -> a + (g.getOrNull(k)?.let { h -> if (over) h.first + h.second else h.first + "＿".repeat(h.second.length.coerceAtMost(5)) + "(${k + 1})" } ?: "") }.joinToString(""), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(vertical = 8.dp))
                    g.forEachIndexed { k, h -> Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Text("${k + 1}.  ${h.first}", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.width(110.dp)); TeaField(text["$i-$k"].orEmpty(), { v -> if (!over) text["$i-$k"] = v }, "…", Modifier.weight(1f), background = LifaTheme.colors.surface2); if (over) LifaIcon(if (text["$i-$k"].orEmpty().trim().equals(h.second, true)) "check" else "x", null, Modifier.padding(start = 8.dp), size = 18.dp) } } }
                "passage", "daily" -> { if (it.head.isNotBlank()) Text(it.head, style = MaterialTheme.typography.titleLarge, color = p.ink); it.body.split('%').forEach { t -> Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp)) } }
                "tfng" -> Text(it.body, style = MaterialTheme.typography.titleMedium, color = p.ink)
                "resp", "conv", "talk", "form" -> { Text(when (it.kind) { "resp" -> cz("聽一句，選最自然的回答", "Listen and choose a response"); "conv" -> cz("聽對話", "Listen to a conversation"); "talk" -> cz("聽短講", "Listen to an academic talk"); else -> it.head }, style = MaterialTheme.typography.labelLarge, color = p.ink2)
                    Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { NookButton(cz("播放", "Play"), { speak(i, it.body) }, kind = ButtonKind.LEAF, icon = "play"); Spacer(Modifier.width(10.dp)); Hint(if ((heard[i] ?: 0) == 0) cz("正式考試只播一次", "The real exam plays it once") else cz("聽了 ${heard[i]} 次", "Played ${heard[i]}×")) }
                    if (over) it.body.split('%').forEach { t -> Text(t, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp)) } }
                "build" -> { Text(cz("排成一句", "Build a sentence"), style = MaterialTheme.typography.labelLarge, color = p.ink2); Build(it.body, over) { v -> text["$i-0"] = v } }
                "email" -> { Text(cz("寫 email（約 7 分鐘）", "Write an email (about 7 minutes)"), style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(it.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(vertical = 6.dp)); it.head.split(';').forEach { h -> Text("・$h", style = MaterialTheme.typography.bodyLarge, color = p.ink) } }
                "disc" -> { Text(cz("學術討論（約 10 分鐘，100 字以上）", "Academic discussion (about 10 minutes, 100+ words)"), style = MaterialTheme.typography.labelLarge, color = p.ink2); (listOf(it.body) + it.head.split('|')).forEach { h -> Text(h, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp)) } }
                "chart" -> { Text("Task 1", style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(it.head, style = MaterialTheme.typography.titleMedium, color = p.ink); val rows = it.body.split('|'); val yrs = rows[0].split(','); rows.drop(1).forEach { r -> val (n, v) = r.split(':'); Text(n, style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.padding(top = 10.dp)); BarChart(v.split(',').mapIndexed { k, a -> BarDatum(yrs[k], a.toDouble()) }, height = 84.dp, color = p.ice) }; Hint(cz("20 分鐘，至少 150 字。先寫總覽。", "20 minutes, at least 150 words. Overview first.")) }
                "task2" -> { Text("Task 2", style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(it.body, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(cz("40 分鐘，至少 250 字。", "40 minutes, at least 250 words.")) }
                "repeat" -> { Text(cz("聽一句，跟著說", "Listen and repeat"), style = MaterialTheme.typography.labelLarge, color = p.ink2); if (over) Text(it.body, style = MaterialTheme.typography.titleMedium, color = p.ink); Row(verticalAlignment = Alignment.CenterVertically) { NookButton(cz("播放", "Play"), { speak(i, it.body) }, Modifier.padding(top = 8.dp), kind = ButtonKind.LEAF, icon = "play") }; RecordRow(text["$i-v"].orEmpty(), text["$i-s"]?.toIntOrNull() ?: 0) { v, k -> text["$i-v"] = v; text["$i-s"] = "$k" }; if (!over && text["$i-v"].orEmpty().isNotBlank()) Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("1" to cz("都說到了", "Got it all"), "0" to cz("漏了一點", "Missed some")).forEach { (k, n) -> Chip(n, text["$i-0"] == k, { text["$i-0"] = k }) } } }
                else -> { Text(when (it.kind) { "part2" -> cz("Part 2・準備 1 分鐘，說 1–2 分鐘", "Part 2: prepare 1 minute, speak 1–2 minutes"); "part1" -> "Part 1"; "part3" -> "Part 3"; else -> cz("訪談，直接回答", "Interview: answer straight away") }, style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(it.body, style = MaterialTheme.typography.titleMedium, color = p.ink); if (it.kind == "part2") it.head.split(';').forEach { h -> Text("・$h", style = MaterialTheme.typography.bodyLarge, color = p.ink) }; NookButton(cz("唸題目", "Hear the question"), { speak(i, it.body) }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "sound", small = true) }
            }
            if (it.kind == "form") it.blanks.forEachIndexed { k, b -> Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Text(b.first, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.width(130.dp)); TeaField(text["$i-$k"].orEmpty(), { v -> if (!over) text["$i-$k"] = v }, "…", Modifier.weight(1f), background = LifaTheme.colors.surface2) }; if (over) Hint(b.second.first(), Modifier.padding(start = 130.dp)) }
            if (it.kind in setOf("email", "disc", "task2", "chart", "inter", "part1", "part2", "part3")) NookButton(if (it.kind in setOf("email", "disc", "task2", "chart")) cz("寫", "Write") else cz("說", "Speak"), { hand = it }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = if (it.kind in setOf("email", "disc", "task2", "chart")) "feather" else "mic")
            it.asks.forEachIndexed { k, a -> Spacer(Modifier.height(10.dp)); if (it.kind == "tfng") Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { a.picks.forEachIndexed { j, n -> Chip(n, pick["$i-$k"] == j, { if (!over) pick["$i-$k"] = j }) } }.also { _ -> if (over) Text((if (pick["$i-$k"] == a.right) "✓ " else "${a.picks[a.right]}　") + a.why, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 6.dp)) } else AskCard(a, seed, pick["$i-$k"] ?: -1, reveal = over) { j -> if (!over) pick["$i-$k"] = j } }
        } } }
        item(key = "end") {
            if (!over) NookButton(cz("交卷", "Submit"), { over = true; Speak.stop(); val m = if (s.id == "speak") s.items.indices.filter { s.items[it].kind == "repeat" }.map { text["$it-0"] == "1" } else marks(); if (scored || m.isNotEmpty()) { val share = if (m.isEmpty()) 0f else m.count { it } / m.size.toFloat(); vm.act(x.title, "crown") { examDone("mock", "${if (x.exam == "toefl") "托福" else "雅思"}模擬・${name.first}", share, emptyMap(), mapOf("paper" to x.id, "sec" to s.id, "band" to Mock.band(x.exam, share))) } } }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "check", big = true)
            else { val m = marks(); LifaCard(accent = p.leaf) { if (m.isNotEmpty()) { Text(cz("對 ${m.count { it }}／${m.size}", "${m.count { it }} of ${m.size}"), style = MaterialTheme.typography.titleLarge, color = p.ink); BigNumber(Mock.band(x.exam, m.count { it } / m.size.toFloat())); Hint(cz("估計級分，不是官方成績", "An estimate, not an official score")) } else Text(cz("寫和說的部分，看教授的回饋。", "For writing and speaking, read the professor's notes."), style = MaterialTheme.typography.bodyLarge, color = p.ink); NookButton(cz("回到這份考卷", "Back to the paper"), onBack, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "check") } }
        }
    }
    hand?.let { h -> val wr = h.kind in setOf("email", "disc", "task2", "chart"); HandIn(vm, "${x.title}・${name.first}", (if (wr) "" else "Speaking task. ") + h.body + (if (h.head.isNotBlank()) "\n" + h.head.replace(';', '\n').replace('|', '\n') else ""), x.id, if (wr) "exam" else "speak", if (!wr) "speak" else if (x.exam == "ielts") "ielts" else "toefl") { hand = null } }
}

/** 排句子：點字卡放上去，再點一次拿下來 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Build(goal: String, over: Boolean, onChange: (String) -> Unit) {
    val p = LifaTheme.colors; val end = goal.last(); val words = remember(goal) { goal.dropLast(1).split(' ') }; val order = remember(goal) { words.indices.shuffled(kotlin.random.Random(goal.hashCode())) }; val put = remember(goal) { mutableStateListOf<Int>() }
    fun tell() = onChange(if (put.size == words.size) put.joinToString(" ") { words[it] } + end else "")
    FlowRow(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(p.surface2).padding(10.dp).heightIn(min = 44.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { put.toList().forEach { k -> Chip(words[k], true, { if (!over) { put.remove(k); tell() } }) } }
    FlowRow(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { order.filter { it !in put }.forEach { k -> Chip(words[k].replaceFirstChar { it.lowercase() }.let { w -> if (words[k] == "I") "I" else if (k == 0) w else words[k] }, false, { if (!over) { put.add(k); SoundFx.play(Cue.TAP); tell() } }) } }
    if (over) Text(goal, style = MaterialTheme.typography.bodyLarge, color = p.inkOf(p.leaf), modifier = Modifier.padding(top = 8.dp))
}
