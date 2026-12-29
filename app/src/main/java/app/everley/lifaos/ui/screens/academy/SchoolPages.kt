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
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import app.everley.lifaos.ui.screens.growth.SayButton
import app.everley.lifaos.ui.art.Face
import java.time.LocalDate

/** 和 cz 一樣，但在清單和按鈕裡也能用 */
internal fun cs(zh: String, en: String): String = if (Lang.en || Lang.campus) en else zh

/** 一個人：老師和同學都用這一列。點頭像換一句話。 */
@Composable
internal fun PersonRow(x: School.Person, sub: String = "", seed: Long = TimeUtil.today().toEpochDay()) {
    val p = LifaTheme.colors; var k by rememberSaveable(x.id) { mutableStateOf(0L) }; val (zh, en) = x.line(seed + k); val both = !(Lang.en || Lang.campus)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.POP); k++ }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Face(x.id, hexColor(x.color), Modifier.size(54.dp)); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text(cs(x.zh, x.en), style = MaterialTheme.typography.titleMedium, color = p.ink); if (sub.isNotBlank()) Hint(sub); Text(if (both) zh else en, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp)) }
    }
}

/** 選課：分級、兩門選修、兩個社團。加退選截止前隨時能改，改了課表就跟著換。 */
@Composable
internal fun EnrollPage(vm: LifaViewModel, me: RecordEntity, onBack: () -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); val fall = School.autumn(d); val core = School.core(d); val ka = if (fall) "elA2" else "elA"; val kb = if (fall) "elB2" else "elB"; var step by rememberSaveable { mutableStateOf(0) }; var a by rememberSaveable { mutableStateOf(me.d(ka)) }; var b by rememberSaveable { mutableStateOf(me.d(kb)) }; var lv by rememberSaveable { mutableStateOf(core.joinToString("") { me.d("lv_$it").ifBlank { "0" } }) }; var clubs by rememberSaveable { mutableStateOf(listOf(me.d("club"), me.d("club2")).filter { it.isNotBlank() }) }
    val names = listOf(cs("核心課", "Core"), cs("選修", "Electives"), cs("社團", "Clubs"), cs("確認", "Confirm")); val list = androidx.compose.foundation.lazy.rememberLazyListState(); LaunchedEffect(step) { list.scrollToItem(0) }
    val ready = step != 1 || a.isNotBlank() && b.isNotBlank()
    app.everley.lifaos.ui.components.Thumb(if (!ready) cs("選兩門", "Pick two") else if (step < 3) cs("下一步", "Next") else cs("送出選課單", "Submit"), if (step < 3) "chev" else "check", stay = true) { if (ready) {
                if (step < 3) { step++; SoundFx.play(Cue.PAGE) } else { val r = me.with(ka to a, kb to b, "club" to clubs.getOrElse(0) { "" }, "club2" to clubs.getOrElse(1) { "" }, "enrolled" to "$d", *core.mapIndexed { i, id -> "lv_$id" to lv[i].toString() }.toTypedArray()).copy(updatedAt = TimeUtil.nowIso()); Ac.sync(r); vm.save(r); vm.reschedule(); SoundFx.play(Cue.STAMP); LifaMessenger.say("選好了？我看看……這兩門我也修過，筆記可以借你。", "Your timetable is ready.", who = "霖蘅"); onBack() }
    } }
    ScreenList(state = list) {
        item(key = "h") { BackHead(cs("選課", "Course selection"), { if (step > 0) step-- else onBack() }) }
        item(key = "s") { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { names.forEachIndexed { i, n -> Column(Modifier.weight(1f)) { Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(if (i <= step) p.leaf else p.surface2)); Text(n, style = MaterialTheme.typography.labelMedium, color = if (i == step) p.ink else p.ink2, modifier = Modifier.padding(top = 5.dp)) } } } }
        when (step) {
            0 -> { item(key = "t0") { Hint(cs("五門都要修。難度只影響題目，課文一樣，之後可以換。", "All five are required. Level changes the questions, not the reading.")) }
                core.forEachIndexed { i, id -> item(key = id) { val c = Academy.course(id)!!; val x = School.teacher(id); LifaCard { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(c.icon, null, size = 36.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(cs(c.zh, c.en), style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(cs(x?.zh.orEmpty(), x?.en.orEmpty())) } }
                    Text(cs(c.about, c.aboutEn), style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 8.dp, bottom = 10.dp)); SegTabs(School.LEVELS.mapIndexed { k, n -> ChipOption("$k", cs(n.first, n.second)) }, lv[i].toString(), { k -> lv = lv.replaceRange(i, i + 1, k) }) } } } }
            1 -> { item(key = "t1") { Hint(cs("選兩門。" + if (a.isNotBlank() && b.isNotBlank()) "選好了，再點別的會換掉第一門。" else "", "Pick two.")) }
                School.elect(d).forEach { id -> item(key = id) { val c = Academy.course(id)!!; val on = id == a || id == b; LifaCard(accent = if (on) hexColor(c.color) else null, onClick = { SoundFx.play(Cue.STAMP); when { id == a -> { a = b; b = "" }; id == b -> b = ""; a.isBlank() -> a = id; b.isBlank() -> b = id; else -> { a = b; b = id } } }) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(c.icon, null, size = 36.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(cs(c.zh, c.en), style = MaterialTheme.typography.titleMedium, color = p.ink); Text(cs(c.about, c.aboutEn), style = MaterialTheme.typography.bodyMedium, color = p.ink2) }; if (on) LifaIcon("check", null, size = 26.dp) } } } }
                if (!fall) item(key = "later") { Hint(cs("秋季再開：", "Opening in the fall: ") + School.LATER.joinToString("、") { Campus.name(it).let { n -> cs(n.first, n.second) } }) } }
            2 -> { item(key = "t2") { Hint(cs("最多兩個。每週三最後一節活動，學期末各有一場成果。", "Up to two. They meet on Wednesdays and end the term with something to show.")) }
                School.clubs.forEach { c -> item(key = "c" + c.id) { val on = c.id in clubs; Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(if (on) p.mix(hexColor(c.color), 0.35f) else p.surface).clickable(role = Role.Checkbox) { SoundFx.play(Cue.POP); clubs = if (on) clubs - c.id else (clubs + c.id).takeLast(2) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(c.icon, null, size = 30.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(cs(c.zh, c.en), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(cs("期末：${c.goal}", "End of term: ${c.goalEn}")) }; if (on) LifaIcon("check", null, size = 24.dp) } } } }
            else -> item(key = "ok") { LifaCard(accent = p.leaf) { Text(if (fall) cs("秋季學期・7 門課", "Fall Semester · 7 courses") else cs("春季學期・7 門課", "Spring Semester · 7 courses"), style = MaterialTheme.typography.titleLarge, color = p.ink); (core + listOf(a, b)).filter { it.isNotBlank() }.forEach { id -> val c = Academy.course(id)!!; val k = core.indexOf(id); Row(Modifier.padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(c.icon, null, size = 22.dp); Text(cs(c.zh, c.en), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f).padding(start = 10.dp)); if (k >= 0) Hint(School.LEVELS[lv[k] - '0'].let { cs(it.first, it.second) }) } }; if (clubs.isNotEmpty()) Text(cs("社團：", "Clubs: ") + clubs.mapNotNull { Campus.club(it) }.joinToString("、") { cs(it.zh, it.en) }, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 12.dp)); Hint(if (fall) cs("前兩週可以隨便換，退選也不留紀錄。", "Swap or drop freely for the first two weeks.") else cs("1/22 以前可以隨便換；3/19 以前退選不留紀錄。", "Swap freely until 22 January; withdraw without a trace until 19 March."), Modifier.padding(top = 10.dp)) } }
        }
        item(key = "go") { Spacer(Modifier.height(70.dp)) }
    }
}

/** 作業箱：這週、之後、交了的。四個地方的作業都在這裡。 */
@Composable
internal fun HomeworkTab(vm: LifaViewModel, tabs: @Composable () -> Unit, open: (String) -> Unit, onPage: (String) -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); val w = vm.recs(Ac.WORK); val h = vm.recs(Homework.KIND); val al = vm.recs(Alm.KIND); val list by produceState<List<Homework.Item>?>(null, w, h, al, vm.recs(Ac.ME)) { value = vm.repo.homework(d) }; var past by rememberSaveable { mutableStateOf(false) }; var olds by rememberSaveable { mutableStateOf(false) }
    ScreenList {
        item(key = "tabs") { tabs() }
        val l = list ?: return@ScreenList; val left = l.filter { !it.done }; val now = left.filter { (it.left(d) ?: 99) in 0..7 }; val old = left.filter { (it.left(d) ?: 99) < 0 }.sortedByDescending { it.due }; val later = left.filter { (it.left(d) ?: 99) > 7 }
        item(key = "top") { LifaCard(accent = p.star) { Text(if (now.isEmpty()) cs("這週沒有要交的", "Nothing due this week") else cs("這週要交 ${now.size} 份", "${now.size} due this week"), style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(cs("每科的交件日不同天，當天晚上都算準時。每科有三張延期券，一張延兩天，不用理由。", "Courses are due on different days, any time that evening. Three extension passes per course, two days each, no reason needed.")) } }
        fun row(x: Homework.Item) = item(key = x.id) { HomeworkRow(x, d) { SoundFx.play(Cue.OPEN); if (x.route.startsWith("academy/")) onPage(x.route.removePrefix("academy/")) else open(x.route) } }
        now.forEach { row(it) }
        if (old.isNotEmpty()) { item(key = "oh") { SectionHeader(cs("前幾週的，想補再補", "From earlier weeks, if you like")) { if (old.size > 3) NookButton(if (olds) cs("收起來", "Hide") else cs("全部 ${old.size}", "All ${old.size}"), { olds = !olds }, kind = ButtonKind.GHOST, small = true) } }; (if (olds) old else old.take(3)).forEach { row(it) } }
        if (later.isNotEmpty()) { item(key = "lh") { SectionHeader(cs("之後", "Later")) }; later.take(12).forEach { row(it) } }
        val ok = l.filter { it.done }; if (ok.isNotEmpty()) { item(key = "dh") { SectionHeader(cs("交了 ${ok.size} 份", "${ok.size} handed in")) { NookButton(if (past) cs("收起來", "Hide") else cs("看", "Show"), { past = !past }, kind = ButtonKind.GHOST, small = true) } }; if (past) ok.forEach { row(it) } }
        item(key = "all") { NookButton(cs("所有交過的作業和回饋", "Everything I've handed in"), { onPage("works") }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "folder") }
    }
}

@Composable
internal fun HomeworkRow(x: Homework.Item, d: LocalDate, onClick: () -> Unit) {
    val p = LifaTheme.colors; val n = x.left(d); val near = !x.done && n != null && n <= 2
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(if (near) p.mix(p.star, 0.3f) else p.surface).clickable(role = Role.Button, onClick = onClick).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(16.dp)).background(p.mix(hexColor(x.color), 0.32f)), contentAlignment = Alignment.Center) { LifaIcon(if (x.done) "check" else x.icon, null, size = 28.dp) }; Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text(cs(x.zh, x.en), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint((if (x.course.isBlank()) x.from else Campus.name(x.course).let { cs(it.first, it.second) }) + if (x.ext > 0) cs("・延過 ${x.ext} 次", " · extended ×${x.ext}") else "") }
        if (n != null && !x.done) Column(horizontalAlignment = Alignment.End) { Text(when { n < 0 -> cs("還可以交", "Still open"); n == 0L -> cs("今天", "Today"); n == 1L -> cs("明天", "Tomorrow"); else -> "${x.due!!.monthValue}/${x.due.dayOfMonth}" }, style = MaterialTheme.typography.titleSmall, color = p.ink); if (n > 1) Hint(cs("$n 天", "$n days")) }
    }
}

/** 一份作業：題目、評分標準、延期、交。 */
@Composable
internal fun HwPage(vm: LifaViewModel, id: String, onBack: () -> Unit) {
    val p = LifaTheme.colors; val t = School.task(id); if (t == null) { LaunchedEffect(id) { onBack() }; return }
    val d = TimeUtil.today(); val all = vm.recs(Homework.KIND); val hs = all.firstOrNull { it.id == Homework.key(id) }; val work = vm.recs(Ac.WORK).filter { it.refId == id }.maxByOrNull { it.at }; val c = Academy.course(t.course)!!; val who = School.teacher(t.course); val due = Homework.due(t, Campus.school(d), hs); val left = Homework.TOKENS - Homework.used(t.course, all); var hand by rememberSaveable { mutableStateOf(false) }; var ask by remember { mutableStateOf(false) }
    if (hand) HandIn(vm, t.zh, t.body, t.id, staffOf(t.course), old = work?.takeIf { it.state != "final" && it.d("round") == "1" }) { hand = false }
    ScreenList {
        item(key = "h") { BackHead(cs(c.zh, c.en), onBack) }
        item(key = "t") { LifaCard(accent = hexColor(c.color)) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(t.icon, null, size = 40.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(cs(t.zh, t.en), style = MaterialTheme.typography.titleLarge, color = p.ink); Hint((due?.let { cs("${it.monthValue}/${it.dayOfMonth}（${"一二三四五六日"[it.dayOfWeek.value - 1]}）交", "Due ${it.monthValue}/${it.dayOfMonth}") } ?: "") + if (t.big) cs("・大作業", " · major") else "") } }; Text(t.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 14.dp)) } }
        item(key = "r") { LifaCard { Text(cs("評分標準", "Rubric"), style = MaterialTheme.typography.titleMedium, color = p.ink); val on = hs?.d("rub").orEmpty().split(',').mapNotNull { it.toIntOrNull() }; t.rubric.forEachIndexed { i, r -> Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.Top) { LifaIcon("check", null, size = 20.dp, tint = if (i in on) p.leaf else p.ink3.copy(alpha = 0.4f)); Text(r, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp)) } }; if (hs != null && hs.num > 0) Hint(cs("你自己評 ${Gradebook.letter(hs.num)}", "Self-graded ${Gradebook.letter(hs.num)}"), Modifier.padding(top = 10.dp)) } }
        who?.let { x -> item(key = "who") { PersonRow(x, cs("辦公時間：${x.hours}", "Office hours: ${x.hours}")) } }
        if (work != null) item(key = "w") { LifaCard(accent = p.leaf) { Text(cs("交了・${TimeUtil.friendly(work.at)}", "Handed in ${TimeUtil.friendly(work.at)}"), style = MaterialTheme.typography.titleMedium, color = p.ink); if (work.body.isNotBlank()) Text(work.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp)); work.images.firstOrNull()?.let { Pic(it, Modifier.padding(top = 8.dp).size(140.dp).clip(RoundedCornerShape(18.dp)), edge = 480) }; if (work.d("back").isNotBlank()) Feedback(work.d("back")) } }
        item(key = "go") { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (work?.state != "final") NookButton(if (work == null) cs("開始寫", "Start") else cs("再改一次", "Revise"), { hand = true }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "edit", big = true)
            if (work == null) NookButton(if (left > 0) cs("用一張延期券（剩 $left 張）", "Use an extension ($left left)") else cs("延期券用完了，還是可以晚交", "No passes left; you can still hand it in late"), { ask = true }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "clock", enabled = left > 0)
        } }
    }
    if (ask) TeaSheet({ ask = false }) { Text(cs("延到 ${due?.plusDays(2)?.let { "${it.monthValue}/${it.dayOfMonth}" }}", "Extend to ${due?.plusDays(2)}"), style = MaterialTheme.typography.headlineSmall, color = p.ink); Text(cs("不用寫理由。這一科這學期還剩 ${left - 1} 張。", "No reason needed. ${left - 1} left for this course."), style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 6.dp)); NookButton(cs("延兩天", "Extend two days"), { vm.exec { extend(t) }; vm.reschedule(); SoundFx.play(Cue.STAMP); ask = false }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "check") }
}

/** 一門課：老師、這週、成績、每週主題、作業、考試。 */
@Composable
internal fun HsCoursePage(scope: app.everley.lifaos.ui.navigation.AppScope, c: Academy.Course, onBack: () -> Unit, onPage: (String) -> Unit, onLesson: (String) -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val d = TimeUtil.today(); val x = School.extra(c.id); val rec = vm.recs(Ac.LESSON); val done = Ac.done(rec); val term = Campus.school(d); val wk = Campus.weeks(term); val mineNow = c.id !in School.CORES || c.id in School.core(term.from); val now = if (mineNow && "Semester" in term.en) Campus.week(d) else 0; var tab by rememberSaveable(c.id) { mutableStateOf("week") }; val core = c.id in School.CORES; val ex = vm.recs(Ac.EXAM); val hs = vm.recs(Homework.KIND); val works = vm.recs(Ac.WORK); val me = Ac.me(vm.recs(Ac.ME))
    val g by produceState<Gradebook.Grade?>(null, ex.size, hs, works.size, rec.size) { value = vm.repo.gradebook(d).firstOrNull { it.course.id == c.id } }
    ScreenList {
        item(key = "h") { BackHead(cs(c.zh, c.en), onBack) }
        School.teacher(c.id)?.let { t -> item(key = "who") { PersonRow(t, cs(t.hours, t.hours)) } }
        item(key = "sk") { app.everley.lifaos.ui.screens.quests.SkillStrip(scope, Ac.skill(c.id)) }
        item(key = "tab") { SegTabs(listOf(ChipOption("week", cs("每週", "Weekly")), ChipOption("work", cs("作業", "Work")), ChipOption("test", cs("考試", "Tests")), ChipOption("grade", cs("成績", "Grade"))), tab, { tab = it }) }
        when (tab) {
            "week" -> { val per = if (core) 2 else 1
                x.weeks.forEach { w -> item(key = "w${w.n}") { val ls = c.lessons.drop((w.n - 1) * per).take(per); val cur = w.n == now; LifaCard(accent = if (cur) p.star else null) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Hint(cs("第 ${w.n} 週", "Week ${w.n}") + (Campus.monday(term, w.n)?.takeIf { mineNow && "Semester" in term.en }?.let { "・${it.monthValue}/${it.dayOfMonth}" } ?: "") + if (cur) cs("・這週", " · now") else ""); Text(cs(w.zh, w.en), style = MaterialTheme.typography.titleMedium, color = p.ink) }; if (ls.isNotEmpty() && ls.all { it.id in done }) LifaIcon("check", null, size = 24.dp) }
                    ls.forEach { a -> Row(Modifier.fillMaxWidth().padding(top = 9.dp).clip(RoundedCornerShape(16.dp)).background(p.surface2).clickable(role = Role.Button) { SoundFx.play(Cue.PAGE); onLesson(a.id) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(if (a.id in done) "check" else "book", null, size = 22.dp); Text(cs(a.zh, a.en), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f).padding(start = 10.dp)) } } } } }
                item(key = "note") { Hint(cs("課文現在開到第 ${c.lessons.size / per} 週，之後的更新會一直比課表早。", "Texts are open through week ${c.lessons.size / per}; updates stay ahead of the timetable.")) } }
            "work" -> { val l = Homework.school(d, me.takeIf { Ac.joined(it) } ?: me, hs, works).filter { it.course == c.id }.ifEmpty { x.tasks.map { t -> Homework.Item(t.id, t.course, t.zh, t.en, null, t.icon, c.color, "academy/hw-${t.id}", works.any { it.refId == t.id }, task = t) } }; l.forEach { h -> item(key = h.id) { HomeworkRow(h, d) { SoundFx.play(Cue.OPEN); onPage("hw-${h.id}") } } } }
            "test" -> { fun got(tag: String, part: String) = ex.filter { it.refId == c.id && it.tag == tag && it.d("part") == part }.maxOfOrNull { it.num }
                @Composable fun line(zh: String, en: String, sub: String, v: Double?, to: String) = ListRow(cs(zh, en), subtitle = sub, icon = if (v != null) "check" else "list", onClick = { SoundFx.play(Cue.OPEN); onPage(to) }, trailing = { if (v != null) Text(Gradebook.letter(v), style = MaterialTheme.typography.titleMedium, color = p.ink) })
                item(key = "or") { line("口頭發表", "Oral presentation", cs("抽題、準備兩分鐘、說三分鐘", "Draw a card, prepare two minutes, speak three"), ex.filter { it.refId == c.id && it.tag == "oral" }.maxOfOrNull { it.num }, "oral-${c.id}") }
                if (core) item(key = "ex") { line("期中、期末考卷", "Midterm / final paper", cs("考試週以外打開是練習，不算分", "Outside exam weeks this is practice"), ex.filter { it.refId == c.id && it.tag in setOf("mid", "fin") }.maxOfOrNull { it.num }, "paper-${c.id}") }
                val open = (c.lessons.size / if (core) 2 else 1).coerceAtLeast(1); Papers.units(term).forEachIndexed { i, r -> if (r.first <= open) item(key = "u$i") { line("單元考 ${i + 1}", "Unit test ${i + 1}", cs("第 ${r.first}–${r.last} 週・45 分鐘・可以重考，取高的", "Weeks ${r.first}–${r.last} · 45 min · best attempt counts"), got("ut", "${i + 1}"), "ut-${c.id}-${i + 1}") } }
                (1..open).forEach { w -> item(key = "q$w") { line("第 $w 週小考", "Quiz $w", cs("十分鐘，最低兩次不算", "Ten minutes; lowest two dropped"), got("wq", "$w"), "wq-${c.id}-$w") } } }
            else -> { item(key = "g") { GradeCard(g, c, true) }; item(key = "reg") { Registrar(vm, me, c) } }
        }
    }
}

/** 一科的成績：每一格的比重和現在的樣子 */
@Composable
internal fun GradeCard(g: Gradebook.Grade?, c: Academy.Course, open0: Boolean) {
    val p = LifaTheme.colors; var open by rememberSaveable(c.id) { mutableStateOf(open0) }; val pass = Gradebook.passOnly(Campus.term(TimeUtil.today()))
    LifaCard(onClick = { open = !open; SoundFx.play(if (open) Cue.FOLD_OPEN else Cue.FOLD_CLOSE) }) {
        Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(c.icon, null, size = 32.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(cs(c.zh, c.en), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(School.LEVELS[School.level(c.id).coerceIn(0, 2)].let { cs(it.first, it.second) } + if (pass) cs("・記通過或不通過", " · pass / no pass") else "") }; Text(if(g?.sufficient==true)g.letter else if(g?.total!=null)"估" else "—", style = MaterialTheme.typography.headlineMedium, color = p.ink) }
        if(open && g?.total!=null && !g.sufficient) Hint(cs("暫估成績；評量資料尚不足", "Provisional; more assessed work needed"),Modifier.padding(top=8.dp))
        if (open) { if (g == null || g.total == null) Hint(cs("上完第一節課，這裡就會開始有東西。", "This fills in after your first class."), Modifier.padding(top = 10.dp))
            g?.lines?.forEach { l -> Column(Modifier.padding(top = 12.dp)) { Row { Text(cs(l.zh, l.en), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f)); Text("${l.weight}%", style = MaterialTheme.typography.labelLarge, color = p.ink2) }; LifaProgressBar((l.score ?: 0.0).toFloat(), Modifier.padding(top = 5.dp), color = if (l.score == null) p.ink3 else hexColor(c.color), height = 9.dp); Hint(cs(l.note, l.noteEn), Modifier.padding(top = 3.dp)) } }
            g?.let { val (zh, en) = comment(it); Column(Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(20.dp)).background(p.surface2).padding(14.dp)) { Text(cs(zh, en), style = MaterialTheme.typography.bodyLarge, color = p.ink) } } }
    }
}

/** 考卷。封面、選擇題、申論題、對答案、自己照標準評申論。中途離開答案都還在。 */
@Composable
internal fun PaperPage(vm: LifaViewModel, id: String, onBack: () -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); var round by rememberSaveable(id) { mutableStateOf(0) }; val x = remember(id, round) { Papers.make(id, d, round) }; if (x == null) { LaunchedEffect(id) { onBack() }; return }
    var step by rememberSaveable(id, round) { mutableStateOf(0) }; var pick by rememberSaveable(id, round) { mutableStateOf(List(x.asks.size) { -1 }) }; var flag by rememberSaveable(id, round) { mutableStateOf(listOf<Int>()) }; var start by rememberSaveable(id, round) { mutableStateOf(0L) }; var used by rememberSaveable(id, round) { mutableStateOf(0L) }; var ticks by rememberSaveable(id, round) { mutableStateOf(x.frqs.joinToString("/") { "" }) }; var saved by rememberSaveable(id, round) { mutableStateOf(false) }
    val seed = id.hashCode() + round; val now = app.everley.lifaos.ui.screens.common.rememberNow(step in 1..2, 1000).let { System.currentTimeMillis() }; val spent = if (step in 1..2) used + (now - start) / 1000 else used; val over = spent - x.minutes * 60L; val best = vm.recs(Ac.EXAM).filter { it.refId == x.course.id && it.tag == x.kind && it.d("part") == x.part }.maxOfOrNull { it.num }
    fun ok(i: Int) = pick[i] >= 0 && Academy.mixed(x.asks[i].second, seed)[pick[i]].second
    val list = androidx.compose.foundation.lazy.rememberLazyListState(); LaunchedEffect(step) { list.scrollToItem(0) }; val drafts = x.frqs.indices.map { rememberDraft("frq:$id:$round:$it", "") }; val got = ticks.split('/').map { s -> s.split(',').mapNotNull { it.toIntOrNull() } }
    ScreenList(state = list) {
        item(key = "h") { BackHead(cs(x.zh, x.en), onBack) { if (step in 1..2) Text(if (over < 0) TimeUtil.mmss(-over * 1000) else cs("時間到了，可以寫完", "Time's up; finish anyway"), style = MaterialTheme.typography.titleMedium, color = p.ink) } }
        when (step) {
            0 -> { item(key = "cover") { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xFFB9D3EA)).padding(24.dp)) { Text("Lifa Academy", style = MaterialTheme.typography.titleMedium, color = INK); Text("EXAMINATION BOOK", style = MaterialTheme.typography.labelLarge, color = INK.copy(alpha = 0.7f)); Text(x.en, style = MaterialTheme.typography.headlineSmall, color = INK, modifier = Modifier.padding(top = 26.dp)); Text(x.zh, style = MaterialTheme.typography.titleMedium, color = INK, modifier = Modifier.padding(top = 2.dp)); listOf(cs("姓名", "Name") to Ac.me(vm.recs(Ac.ME)).title.ifBlank { "Everley" }, cs("日期", "Date") to "$d", cs("時間", "Time") to cs("${x.minutes} 分鐘", "${x.minutes} minutes")).forEach { (k, v) -> Row(Modifier.fillMaxWidth().padding(top = 14.dp)) { Text(k, style = MaterialTheme.typography.bodyMedium, color = INK.copy(alpha = 0.7f), modifier = Modifier.width(64.dp)); Column(Modifier.weight(1f)) { Text(v, style = MaterialTheme.typography.bodyLarge, color = INK); Box(Modifier.fillMaxWidth().height(1.dp).background(INK.copy(alpha = 0.35f))) } } } } }
                item(key = "rule") { LifaCard { Text(cs("第一部分　選擇 ${x.asks.size} 題" + if (x.frqs.isEmpty()) "" else "・60%", "Section I  ${x.asks.size} multiple choice" + if (x.frqs.isEmpty()) "" else " · 60%"), style = MaterialTheme.typography.titleMedium, color = p.ink); if (x.frqs.isNotEmpty()) Text(cs("第二部分　申論 ${x.frqs.size} 題・40%", "Section II  ${x.frqs.size} free response · 40%"), style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 6.dp)); Text(if (x.counts) cs("不用一次寫完，答案會留著。時間到不會被趕走。" + if (best != null) "上次最好 ${Gradebook.letter(best)}，會留高的那次。" else "", "Your answers are kept if you leave. Nobody collects the paper at the bell.") else cs("現在不是考試週，這份是練習，不算進成績。", "It isn't exam week, so this is practice and won't count."), style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 10.dp)) } }
                item(key = "go") { NookButton(cs("翻開考卷", "Open the book"), { start = System.currentTimeMillis(); step = 1; SoundFx.play(Cue.PAGE) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "book", big = true) } }
            1 -> { x.asks.forEachIndexed { i, (l, a) -> item(key = "q$i") { Column { Row(verticalAlignment = Alignment.CenterVertically) { Text("${i + 1}", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); NookButton(if (i in flag) cs("標記了", "Flagged") else cs("待會再看", "Flag"), { flag = if (i in flag) flag - i else flag + i }, kind = if (i in flag) ButtonKind.SOFT else ButtonKind.GHOST, icon = "flag", small = true) }; PaperAsk(a, seed, pick[i]) { k -> pick = pick.toMutableList().also { it[i] = k } } } } }
                item(key = "nx") { val none = pick.count { it < 0 }; Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { if (none > 0 || flag.isNotEmpty()) Hint(listOfNotNull(if (none > 0) cs("還有 $none 題沒選", "$none unanswered") else null, if (flag.isNotEmpty()) cs("標記 ${flag.size} 題：${flag.sorted().joinToString("、") { "${it + 1}" }}", "Flagged: ${flag.sorted().joinToString { "${it + 1}" }}") else null).joinToString("・")); NookButton(if (x.frqs.isEmpty()) cs("交卷", "Hand in") else cs("第二部分", "Section II"), { step = if (x.frqs.isEmpty()) { used = spent; 3 } else 2; SoundFx.play(Cue.PAGE) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "chev", big = true) } } }
            2 -> { x.frqs.forEachIndexed { i, f -> item(key = "f$i") { LifaCard { Text(cs("申論 ${i + 1}", "Question ${i + 1}"), style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(f.q, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)); var t by drafts[i]; TeaField(t, { t = it }, cs("寫在這裡", "Write here"), Modifier.fillMaxWidth(), lines = 8, background = p.surface2) } } }
                item(key = "nx") { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { NookButton(cs("交卷", "Hand in"), { used = spent; step = 3; SoundFx.play(Cue.STAMP) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "check", big = true); NookButton(cs("回第一部分", "Back to Section I"), { step = 1 }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "back") } } }
            3 -> { if (x.frqs.isNotEmpty() && !saved) { item(key = "sh") { Hint(cs("先看範文，再照標準勾你做到的。勾寬一點、嚴一點都可以，重點是看得出差在哪裡。", "Read the model answer, then tick what you managed.")) }
                    x.frqs.forEachIndexed { i, f -> item(key = "s$i") { LifaCard { Text(f.q, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(cs("你寫的", "Yours"), Modifier.padding(top = 10.dp)); Text(drafts[i].value.ifBlank { cs("（空白）", "(blank)") }, style = MaterialTheme.typography.bodyLarge, color = p.ink); Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(18.dp)).background(p.mix(p.leaf, 0.16f)).padding(14.dp)) { Hint(cs("範文", "Model answer")); Text(f.model, style = MaterialTheme.typography.bodyLarge, color = p.ink) }
                        f.rubric.forEachIndexed { k, r -> val on = k in got[i]; Row(Modifier.fillMaxWidth().padding(top = 7.dp).clip(RoundedCornerShape(16.dp)).background(if (on) p.mix(p.leaf, 0.3f) else p.surface2).clickable(role = Role.Checkbox) { SoundFx.play(Cue.TAP); ticks = got.mapIndexed { j, g -> (if (j != i) g else if (on) g - k else g + k).joinToString(",") }.joinToString("/") }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("check", null, size = 20.dp, tint = if (on) p.ink else p.ink3.copy(alpha = 0.35f)); Text(r, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp)) } } } } } }
                val mc = if (x.asks.isEmpty()) 0.0 else x.asks.indices.count(::ok) / x.asks.size.toDouble(); val fr = x.frqs.indices.map { i -> if (drafts[i].value.isBlank()) 0.0 else got[i].size / x.frqs[i].rubric.size.toDouble() }; val v = x.total(mc, fr)
                item(key = "res") { LifaCard(accent = p.leaf) { Text(if (saved || x.frqs.isEmpty()) cs("成績", "Result") else cs("目前", "So far"), style = MaterialTheme.typography.titleLarge, color = p.ink); BigNumber(Gradebook.letter(v), Modifier.padding(vertical = 4.dp)); Hint(cs("選擇 ${x.asks.indices.count(::ok)}／${x.asks.size}", "Multiple choice ${x.asks.indices.count(::ok)}/${x.asks.size}") + if (fr.isNotEmpty()) cs("・申論 ${got.sumOf { it.size }}／${x.frqs.sumOf { it.rubric.size }} 項", " · free response ${got.sumOf { it.size }}/${x.frqs.sumOf { it.rubric.size }}") else "")
                    if (!saved) NookButton(cs("記進成績簿", "Record it"), { saved = true; x.frqs.indices.forEach { Drafts.clear("frq:$id:$round:$it") }; val w = x.asks.indices.filter { !ok(it) }.map { x.asks[it].first.id to x.asks[it].second }; val g = x.asks.indices.filter { ok(it) }.map { x.asks[it].first.id to x.asks[it].second }; vm.act(x.zh, "crown") { paperDone(x, mc, fr, w, g) } }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "check", big = true)
                    else { val s = Senpai.pick(if (v > 0.8) Senpai.good else Senpai.soft, seed.toLong()); Spacer(Modifier.height(10.dp)); Bubble(cs("學姊霖蘅", "Rainne"), s.zh, s.en); NookButton(cs("換一份再考", "Take another version"), { round++ }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "refresh") } } }
                x.asks.indices.filter { !ok(it) }.forEach { i -> item(key = "m$i") { val (l, a) = x.asks[i]; LifaCard { Hint("${i + 1}・" + cs(l.zh, l.en)); Text(a.q, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(a.picks[a.right], style = MaterialTheme.typography.bodyLarge, color = p.inkOf(p.leaf), modifier = Modifier.padding(top = 6.dp)); Hint(a.why) } } } }
        }
    }
}

/** 考卷上的一題：選了可以改，交卷前不說對錯 */
@Composable
private fun PaperAsk(a: Academy.Ask, seed: Int, got: Int, onPick: (Int) -> Unit) {
    val p = LifaTheme.colors
    LifaCard { Text(a.q, style = MaterialTheme.typography.titleMedium, color = p.ink); Academy.mixed(a, seed).forEachIndexed { k, (t, _) -> val on = got == k; Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(16.dp)).background(if (on) p.mix(p.ice, 0.55f) else p.surface2).clickable(role = Role.RadioButton) { SoundFx.play(Cue.TAP); onPick(k) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(26.dp).clip(CircleShape).background(if (on) p.ink else p.surface), contentAlignment = Alignment.Center) { Text("${'A' + k}", style = MaterialTheme.typography.labelLarge, color = if (on) p.surface else p.ink2) }; Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 12.dp)) } } }
}

/** 校園生活：導師、社團、老師、同學。 */
@Composable
internal fun LifePage(vm: LifaViewModel, me: RecordEntity, tabs: @Composable () -> Unit, onPage: (String) -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); val mine = listOf(me.d("club"), me.d("club2")).mapNotNull { Campus.club(it) }; var who by rememberSaveable { mutableStateOf("mates") }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "adv") { PersonRow(School.adviser, cs("導師・${School.adviser.hours}", "Adviser")) }
        item(key = "hall") { ListRow(cs("走廊", "The hallway"), subtitle = cs("宿舍、公布欄、校刊、導師信和置物櫃", "Your house, notice board, school paper, adviser and locker"), icon = "door", onClick = { SoundFx.play(Cue.OPEN); onPage("hall") }) }
        item(key = "ch") { SectionHeader(cs("我的社團", "My clubs")) { NookButton(cs("全部社團", "All clubs"), { onPage("clubs") }, kind = ButtonKind.GHOST, small = true) } }
        if (mine.isEmpty()) item(key = "none") { EmptyState(cs("還沒有參加社團。", "No clubs yet."), icon = "flag") } else mine.forEach { c -> item(key = "m${c.id}") { ClubWeek(vm, c, d) } }
        item(key = "ph") { SegTabs(listOf(ChipOption("mates", cs("同學", "Classmates")), ChipOption("staff", cs("老師", "Teachers"))), who, { who = it }) }
        if (who == "mates") School.mates.forEach { x -> item(key = x.id) { PersonRow(x, cs(Campus.club(x.of.first())?.zh.orEmpty() + "・" + x.about, x.aboutEn)) } } else School.teachers.forEach { x -> item(key = x.id) { PersonRow(x, cs(x.of.joinToString("、") { Campus.name(it).first } + "・" + x.hours, x.of.joinToString { Campus.name(it).second })) } }
    }
}

/** 這一週的社團活動 */
@Composable
internal fun ClubWeek(vm: LifaViewModel, c: Campus.Club, d: LocalDate) {
    val p = LifaTheme.colors; val w = Campus.week(d).coerceIn(1, c.weeks.size); val key = "acc_${c.id}_${TimeUtil.weekStart(d)}"; val l = vm.recs(Ac.CLUB); val got = l.firstOrNull { it.id == key }; val (zh, en) = c.weeks[w - 1]; var t by rememberDraft(key); val head = School.mates.firstOrNull { it.id == c.head }; val n = l.count { it.id.startsWith("acc_${c.id}_") }
    LifaCard(accent = hexColor(c.color)) {
        Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(c.icon, null, size = 36.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(cs(c.zh, c.en), style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(cs("第 $w 週・去過 $n 次・社長 ${head?.short.orEmpty()}", "Week $w · been $n times · led by ${head?.en.orEmpty()}")) } }
        Text(cs(zh, en), style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 12.dp))
        if (got != null) { if (got.d("did").isNotBlank()) Text(got.d("did"), style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 8.dp)); TagChip(cs("這週去過了", "Been this week"), icon = "check", accent = p.leaf, modifier = Modifier.padding(top = 10.dp)) }
        else { TeaField(t, { t = it }, cs("做了什麼，寫一句也可以", "What did you make? One line is fine"), Modifier.fillMaxWidth().padding(top = 10.dp), background = p.surface2); NookButton(cs("做完了", "Done"), { vm.save(RecordEntity(key, Ac.CLUB, c.zh, zh, refId = c.id, at = TimeUtil.nowIso(), state = "done", updatedAt = TimeUtil.nowIso()).with("did" to t.trim())); Drafts.clear(key); vm.act(c.zh, c.icon) { practiceSkill("sk_social", 10) } }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.LEAF, icon = "check") }
        Hint(cs("學期末：${c.goal}", "End of term: ${c.goalEn}"), Modifier.padding(top = 10.dp))
    }
}

/** 全部社團：看介紹、加入、退出。 */
@Composable
internal fun ClubsPage(vm: LifaViewModel, me: RecordEntity, onBack: () -> Unit) {
    val p = LifaTheme.colors; var open by rememberSaveable { mutableStateOf("") }; val mine = listOf(me.d("club"), me.d("club2")).filter { it.isNotBlank() }; val d = TimeUtil.today()
    ScreenList {
        item(key = "h") { BackHead(cs("導師時間與社團", "Advisory & Clubs"), onBack) }
        item(key = "adv") { PersonRow(School.adviser, cs("這週睡得好嗎", "How did you sleep this week?")) }
        mine.mapNotNull { Campus.club(it) }.forEach { c -> item(key = "m${c.id}") { ClubWeek(vm, c, d) } }
        item(key = "all") { SectionHeader(cs("全部社團", "All clubs")) }
        School.clubs.filter { it.id !in mine || true }.forEach { c -> item(key = c.id) { val on = c.id in mine; val head = School.mates.firstOrNull { it.id == c.head }; LifaCard(onClick = { open = if (open == c.id) "" else c.id; SoundFx.play(Cue.PAGE) }) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(c.icon, null, size = 34.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(cs(c.zh, c.en), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(cs("社長 ${head?.short.orEmpty()}・期末 ${c.goal}", "Led by ${head?.en.orEmpty()} · ${c.goalEn}")) }; if (on) LifaIcon("check", null, size = 24.dp) }
            if (open == c.id) { c.weeks.forEachIndexed { i, (z, e) -> Text("${i + 1}　" + cs(z, e), style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 7.dp)) }
                NookButton(if (on) cs("退出", "Leave") else if (mine.size >= 2) cs("換掉 ${Campus.club(mine[0])?.zh}", "Swap out ${Campus.club(mine[0])?.en}") else cs("加入", "Join"), { val l = if (on) mine - c.id else (mine + c.id).takeLast(2); vm.save(me.with("club" to l.getOrElse(0) { "" }, "club2" to l.getOrElse(1) { "" }).copy(updatedAt = TimeUtil.nowIso())); SoundFx.play(Cue.STAMP) }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = if (on) ButtonKind.SOFT else ButtonKind.LEAF, icon = if (on) "x" else "plus") } } } }
    }
}

/** 成績單：這學期每一科、學分進度、老師評語。 */
@Composable
internal fun TranscriptPage(vm: LifaViewModel, onBack: () -> Unit, onOld: () -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); val me = Ac.me(vm.recs(Ac.ME)); val t = Campus.term(d); val g by produceState<List<Gradebook.Grade>?>(null, vm.recs(Ac.EXAM).hashCode(), vm.recs(Ac.WORK).hashCode(), vm.recs(CLASSLOG).hashCode(), vm.recs(Ac.ATTEND).hashCode(),vm.recs(Homework.KIND).hashCode()) { vm.repo.closeTerm(d); value = vm.repo.gradebook(d) }; val cr = vm.recs("ac_credit"); val pass = Gradebook.passOnly(t)
    ScreenList {
        item(key = "h") { BackHead(cs("成績單", "Transcript"), onBack) }
        item(key = "t") { LifaCard(accent = p.leaf) { Text(me.title.ifBlank { "Everley" }, style = MaterialTheme.typography.headlineSmall, color = p.ink); Hint(cs("Lifa Academy・${t.zh}", "Lifa Academy · ${t.en}")); val v = Gradebook.gpa(g.orEmpty()); Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(26.dp)) { Column { BigNumber("${cr.size}／${School.GRADUATE}"); Hint(cs("學分", "Credits")) }; if (v != null) Column { BigNumber("%.2f".format(v)); Hint(if (pass) cs("GPA，只有你看得到", "GPA, private") else "GPA") } }; LifaProgressBar(cr.size / School.GRADUATE.toFloat(), Modifier.padding(top = 10.dp), color = p.leaf); if (pass) Hint(cs("第一學期記「通過」或「不通過」，秋季才開始算 GPA。", "Your first semester is pass / no pass. GPA starts in the fall."), Modifier.padding(top = 8.dp)) } }
        g?.forEach { x -> item(key = x.course.id) { GradeCard(x, x.course, false) } }
        if (cr.isNotEmpty()) { item(key = "ch") { SectionHeader(cs("修過的", "Completed")) }; cr.sortedBy { it.at }.forEach { r -> item(key = r.id) { ListRow(r.title, subtitle = r.tag, icon = "check", trailing = { Text(r.state, style = MaterialTheme.typography.titleMedium, color = p.ink) }) } } }
        item(key = "note") { Hint(cs("NC 是這次尚未達標，不進平均；可繼續補練。未評分不等於零分，至少有 60% 權重的評量資料才計入學期 GPA 或學分。這是個人學習紀錄，並非正式學歷。正式的高中學歷要考學力鑑定，五門核心課都照它的範圍。", "NC means no credit this time; it stays out of your average and you can retake it. This transcript is for you. The official diploma comes from the equivalency exam.")) }
        item(key = "old") { NookButton(cs("學習中心的紀錄、學期手冊", "Learning Centre record and term book"), onOld, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "book") }
    }
}
