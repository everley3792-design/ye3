// File: app/src/main/java/app/everley/lifaos/ui/screens/academy/AcademyScreen.kt
package app.everley.lifaos.ui.screens.academy

import app.everley.lifaos.data.repository.Subject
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

/** 校園裡的字：開了 English Only 就用英文 */
internal fun cz(zh: String, en: String): String = Lang.campus(zh, en)
internal val INK = Color(0xFF4A3A2C)

/** 學院：國際部的一天。校園、課程、英文廳、考場、圖書館。 */
@Composable
fun AcademyScreen(scope: AppScope) {
    val vm = scope.vm; val me = Ac.me(vm.recs(Ac.ME)); app.everley.lifaos.net.Professor.level = Ac.level(me, vm.recs("en_test")); var tab by rememberSaveable(scope.sub) { mutableStateOf(when { scope.sub.startsWith("lesson-") || scope.sub.startsWith("course-") || scope.sub == "works" -> "course"; scope.sub in setOf("exam", "lab", "library", "course", "work", "life") -> scope.sub; else -> "campus" }) }
    var lesson by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.removePrefix("lesson-").takeIf { scope.sub.startsWith("lesson-") }.orEmpty()) }; var page by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.takeIf { it in setOf("enroll", "clubs", "transcript", "works", "gym", "prof", "talk", "gallery", "miss", "syllabus", "report", "daybook", "videos", "ged", "week", "mine", "stuck", "review", "concepts", "keep", "hall") || it.startsWith("oral-") || it.startsWith("recall-") || it.startsWith("hw-") || it.startsWith("paper-") || it.startsWith("wq-") || it.startsWith("ut-") || it.startsWith("class-") || it.startsWith("test-") }.orEmpty()) }
    // 資料還在讀的時候先不出錄取信，不然已經入學的人會閃一下
    val was by produceState(-1) { value = if (vm.database.recordDao().getById(Ac.ME)?.let { Ac.joined(it) } == true) 1 else 0 }
    if (!Ac.joined(me)) { if (was == 0) Admission(vm, me); return }
    Academy.lesson(lesson)?.let { l -> androidx.activity.compose.BackHandler { lesson = "" }; LessonPage(scope, l, { lesson = "" }) { lesson = it }; return }
    if (page.isNotBlank()) { androidx.activity.compose.BackHandler { page = "" }; when { page == "enroll" -> EnrollPage(vm, me) { page = "" }; page == "clubs" -> ClubsPage(vm, me) { page = "" }; page == "keep" -> KeepPage(vm, me) { page = "" }; page == "hall" -> HallPage(vm, me, { r -> if (r.startsWith("academy/")) page = r.removePrefix("academy/").let { x -> if (x in setOf("exam", "work", "course", "life", "library", "lab") || x.startsWith("lesson-") || Academy.course(x) != null) { scope.open(r); "hall" } else x } else scope.open(r) }) { page = "" }; page == "transcript" || page == "report" -> TranscriptPage(vm, { page = "" }) { page = "oldreport" }; page == "oldreport" -> ReportPage(vm) { page = "transcript" }; page.startsWith("hw-") -> HwPage(vm, page.removePrefix("hw-")) { page = "" }; page.startsWith("paper-") || page.startsWith("wq-") || page.startsWith("ut-") -> PaperPage(vm, page) { page = "" }; page == "works" -> WorksPage(vm) { page = "" }; page == "concepts" -> ConceptReviewPage(vm) { page = "" }; page == "review" -> ReviewPage(vm, { page = "" }) { if (it.startsWith("app:")) scope.open(it.drop(4)) else page = it }; page.startsWith("oral-") -> OralPage(vm, page.removePrefix("oral-")) { page = "" }; page == "videos" -> VideosPage(vm) { page = "" }; page == "ged" -> GedPage(vm, { id -> page = ""; lesson = id }) { page = "" }; page == "week" -> WeekPage(vm) { page = "" }; page == "mine" -> MinePage(vm) { page = "" }; page == "stuck" -> StuckPage(vm, { page = "" }) { lesson = it }; page.startsWith("recall-") -> { val l = Academy.lesson(page.removePrefix("recall-")); if (l == null) LaunchedEffect(page) { page = "" } else { val log = vm.recs(CLASSLOG).filter { it.refId == l.id }.maxByOrNull { it.at }; MinePage(vm) { page = "" }; RecallSheet(vm, l.id, l.zh, l.text, l.terms.map { it.zh }, log?.d("notes").orEmpty()) { page = "mine" } } }; page == "gallery" -> GalleryPage { page = "" }; page == "miss" -> MissPage(vm) { page = "" }; page == "syllabus" -> SyllabusPage(vm, me, { page = "" }) { lesson = it }; page == "daybook" -> DaybookPage(vm) { page = "" }; page.startsWith("class-") -> ClassPage(scope, me, page.removePrefix("class-")) { page = "" }; page == "gym" -> GymPage(vm) { page = "" }; page == "prof" -> OfficePage(vm) { page = "" }; page == "talk" -> TalkPage(vm) { page = "" }; page.startsWith("mock-") -> MockPage(vm, page.removePrefix("mock-")) { page = "" }; page.startsWith("test-") -> TestPage(vm, page.removePrefix("test-")) { page = "" }; page.startsWith("pod-") -> PodPage(vm, page.removePrefix("pod-")) { page = "" }; else -> page = "" }; return }
    val tabs: @Composable () -> Unit = { ChoiceChipRow(listOf(ChipOption("campus", cz("校園", "Campus"), "school"), ChipOption("course", cz("課程", "Courses"), "book"), ChipOption("work", cz("作業", "Homework"), "feather"), ChipOption("exam", cz("考試", "Exams"), "crown"), ChipOption("life", cz("社團與人", "People"), "flag"), ChipOption("library", cz("圖書館", "Library"), "scroll"), ChipOption("lab", cz("練習室", "Studio Lab"), "mic")), tab, { tab = it }) }
    when (tab) {
        "course" -> CoursesPage(scope, tabs, { page = it }) { lesson = it }
        "work" -> HomeworkTab(vm, tabs, scope.open) { page = it }
        "life" -> LifePage(vm, me, tabs) { page = it }
        "lab" -> LabPage(vm, tabs) { if (it.startsWith("app:")) scope.open(it.drop(4)) else page = it }
        "exam" -> ExamPage(vm, tabs) { page = it }
        "library" -> LibraryPage(scope, tabs) { page = it }
        else -> CampusPage(scope, me, tabs, { tab = it }, { page = it }) { lesson = it }
    }
}

/** 錄取信：第一次打開學院看到的那一張。 */
@Composable
private fun Admission(vm: LifaViewModel, me: RecordEntity) {
    val p = LifaTheme.colors; val who by vm.who.collectAsStateWithLifecycle(); var name by rememberSaveable { mutableStateOf("") }; var load by rememberSaveable { mutableStateOf(2) }; val first = name.ifBlank { who.app.name.ifBlank { "Everley" } }
    ScreenList {
        item(key = "letter") {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color(0xFFFFFBEF)).padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("school", null, size = 46.dp); Spacer(Modifier.width(12.dp)); Column { Text("Lifa Academy", style = MaterialTheme.typography.headlineSmall, color = INK); Text("International Division", style = MaterialTheme.typography.labelLarge, color = INK.copy(alpha = 0.65f)) } }
                Text("Dear $first,", style = MaterialTheme.typography.titleMedium, color = INK, modifier = Modifier.padding(top = 18.dp))
                Text("It is our great pleasure to offer you a place in the International Division. We read your application twice, the second time only because we liked it so much. There is no age limit here, and no minimum score. Your seat by the window has already been labelled.", style = MaterialTheme.typography.bodyLarge, color = INK, modifier = Modifier.padding(top = 10.dp))
                Text("你錄取了。這裡沒有年齡限制，也不看以前的成績。缺課可以補，考差可以重考，靠窗的位子已經貼上你的名字。", style = MaterialTheme.typography.bodyMedium, color = INK.copy(alpha = 0.75f), modifier = Modifier.padding(top = 12.dp))
                Text("Welcome home,\nThe Admissions Office", style = MaterialTheme.typography.bodyLarge, color = INK, modifier = Modifier.padding(top = 14.dp))
            }
        }
        item(key = "form") {
            LifaCard {
                Text("註冊", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("學生證上的名字", Modifier.padding(top = 8.dp, bottom = 6.dp)); TeaField(name, { name = it.take(30) }, first, Modifier.fillMaxWidth(), background = LifaTheme.colors.surface2)
                Hint("每晚想上幾節課？可以從兩節核心開始，第三節是選修或社團。隨時可以調整，不必增加。", Modifier.padding(top = 14.dp, bottom = 6.dp)); SegTabs(listOf(ChipOption("1", "1 節"), ChipOption("2", "2 節"), ChipOption("3", "3 節")), "$load", { load = it.toInt() })
                                NookButton("接受錄取", {
                    SoundFx.play(Cue.STAMP); vm.save(me.copy(title = first, at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso()).with("load" to "$load", "since" to TimeUtil.todayKey()))
                    vm.popup(RewardPopup("歡迎入學", "Lifa Academy, International Division", "school", "#6FAE9C", who = "霖蘅")); LifaMessenger.say("你來了。走吧，我先帶你去看靠窗的位子。", "Placement test is this week, but nobody is timing you. 先逛圖書館也可以。", who = "霖蘅")
                }, Modifier.fillMaxWidth().padding(top = 18.dp), kind = ButtonKind.LEAF, icon = "check", big = true)
            }
        }
    }
}

@Composable
internal fun Bubble(who: String, zh: String, en: String, onNext: (() -> Unit)? = null) {
    val p = LifaTheme.colors; val both = !(Lang.en || Lang.campus); var open by remember(zh) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.mix(hexColor("#7CCABB"), 0.22f)).clickable(role = Role.Button) { if (onNext != null) { SoundFx.play(Cue.POP); onNext() } else open = !open }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        LifaIcon("fan", null, size = 34.dp); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text(who, style = MaterialTheme.typography.labelMedium, color = p.ink2); Text(en, style = MaterialTheme.typography.bodyLarge, color = p.ink); if (both || open) Text(zh, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 2.dp)) }
        SayButton(en, 38.dp)
    }
}

/** 校園：學生證、學姊、今天的課、大日子。 */
@Composable
private fun CampusPage(scope: AppScope, me: RecordEntity, tabs: @Composable () -> Unit, go: (String) -> Unit, onPage: (String) -> Unit, onLesson: (String) -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val d = TimeUtil.today(); val term = Campus.term(d); val lessons = vm.recs(Ac.LESSON); val att = vm.recs(Ac.ATTEND); val sick = vm.recs(Ac.SICK).any { it.id == "acs_$d" }; val load = Ac.load(me); val ev = Campus.today(d); val prefs by vm.prefs.collectAsStateWithLifecycle()
    var k by rememberSaveable { mutableStateOf(0) }; var card by remember { mutableStateOf(false) }; val examSoon = ev?.kind == "exam" || Campus.next(d, 1).firstOrNull()?.let { it.kind == "exam" && it.from <= d.plusDays(5) } == true
    val line = Senpai.pick(if (sick) Senpai.sick else if (examSoon) Senpai.before else Senpai.hello, d.toEpochDay() + k); val mode = St.mode(prefs.energy)
    val launches = vm.recs(St.LAUNCH); val swaps = vm.recs(Ac.SWAP); val prefHour = app.everley.lifaos.ui.screens.common.rememberNow(true, 30_000).let { java.time.LocalTime.now().let { t -> t.hour * 60 + t.minute } }
    val walk = me.d("enrolled").isNotBlank() && app.everley.lifaos.ui.screens.common.walkOn(vm, app.everley.lifaos.ui.screens.common.FirstWalk.SCHOOL)
    val hwRec = vm.recs(Homework.KIND); val workRec = vm.recs(Ac.WORK); val hwAll = remember(me, hwRec, workRec) { Homework.school(d, me, hwRec, workRec) }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key="arrival"){
            val todayPlan=Ac.day(d,me,swaps,sick=sick,low=mode==St.Mode.LOW)
            val next=todayPlan.firstOrNull{x->att.none{it.id=="aca_${d}_${x.slot}"&&it.state=="done"}}
            val info=when{next!=null->"${minToHm(next.from)}・${next.zh}";sick->"今天可以休息，不必補進度。";todayPlan.isNotEmpty()->"今天安排的課已記錄完成。";else->"今天沒有安排課程，可以自由自習。"}
            RoomBanner("campus","學院・${term.zh}",info)
        }
        item(key = "id") {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.mix(hexColor("#6FAE9C"), if (p.isDark) 0.4f else 0.34f)).clickable(role = Role.Button) { card = true }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(58.dp).clip(RoundedCornerShape(20.dp)).background(p.surface), contentAlignment = Alignment.Center) { LifaIcon("school", null, size = 38.dp) }; Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) { Text(me.title.ifBlank { "Everley" }, style = MaterialTheme.typography.titleLarge, color = p.ink); Text("International Division", style = MaterialTheme.typography.labelMedium, color = p.ink2); Text(if (Campus.week(d) == 0 || "Semester" !in term.en) cz(term.zh, term.en) else cz("${term.zh}・第 ${Campus.week(d)} 週", "${term.en} · Week ${Campus.week(d)}"), style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 2.dp)) }
                Column(horizontalAlignment = Alignment.End) { Text("${Ac.done(lessons).size}", style = MaterialTheme.typography.headlineMedium, color = p.ink); Hint(cz("課上完了", "lessons done")) }
            }
        }
        item(key = "study_session") {
            val scheduled = Ac.day(d, me, swaps, sick = sick, low = mode == St.Mode.LOW).map { it.course }
            StudySessionCard(d, lessons, scheduled, mode == St.Mode.LOW, { onPage("review") }, onLesson, { go("course") })
        }
        item(key = "concepts") {
            val cards=vm.recs(CONCEPT_CARD); val count=ConceptCards.due(cards,d).size
            LifaCard { Text("自己的概念卡", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Hint(if (count > 0) "今天可以慢慢複習 $count 張，隨時停下即可。" else "把每堂課最想記住的觀念拆成小卡，等到期再回想。")
                NookButton("概念卡複習", { onPage("concepts") }, Modifier.fillMaxWidth().padding(top=8.dp), kind=ButtonKind.SOFT, icon="cards")
            }
        }
        item(key = "advanced_english") { LifaCard(accent = p.ice) {
            Text(cz("英文學習中心", "English learning"), style = MaterialTheme.typography.titleMedium, color = p.ink)
            Hint(cz("以 B2–C1 為練習起點，可依自測調整；日常交流、IELTS、新版 TOEFL 分開練。", "Choose real-world, IELTS or updated TOEFL practice. Adjust after a diagnostic."))
            NookButton(cz("英文學習", "English learning"), { scope.open("vocab") }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "feather")
        } }
        item(key = "senpai") { Bubble(cz("學姊霖蘅", "Rainne, your senior"), line.zh, line.en) { k++ } }
        if (d.year <= 2027 && d <= java.time.LocalDate.of(2027, 1, 22) && me.d("enrolled").isBlank()) item(key = "enroll") { LifaCard(accent = p.star) { Text(cz("新生週：選課", "Orientation: choose your courses"), style = MaterialTheme.typography.titleLarge, color = p.ink); Text(cz("五門核心課、兩門選修、兩個社團。選好就有課表，1 月 11 日第一堂課。", "Five core courses, two electives, two clubs. First class on 11 January."), style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 4.dp)); NookButton(cz("開始選課", "Choose courses"), { SoundFx.play(Cue.OPEN); onPage("enroll") }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "list", big = true) } }
        // 秋季選課：暑假到開學後兩週
        if (d >= java.time.LocalDate.of(2027, 8, 14) && d <= java.time.LocalDate.of(2027, 9, 24) && me.d("elA2").isBlank()) item(key = "enroll2") { LifaCard(accent = p.star) { Text(cz("秋季選課", "Choose your fall courses"), style = MaterialTheme.typography.titleLarge, color = p.ink); Text(cz("五門核心都換新的，選修多了心理學、動物行為、個體經濟和創業。9 月 7 日第一堂課。", "Five new core courses, and four new electives: psychology, animal behaviour, microeconomics and entrepreneurship. First class on 7 September."), style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 4.dp)); NookButton(cz("開始選課", "Choose courses"), { SoundFx.play(Cue.OPEN); onPage("enroll") }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "list", big = true) } }
        if (walk) item(key = "walk") { app.everley.lifaos.ui.screens.common.FirstSteps(vm, app.everley.lifaos.ui.screens.common.FirstWalk.SCHOOL, scope.open) }
        // 說好的最滿：開學前後問一次就好，按了才改
        if (me.d("fullask") != "1" && d <= java.time.LocalDate.of(2027, 1, 17)) item(key = "full") { LifaCard {
            Text(cz("安排這學期的分量", "Choose your study load"), style = MaterialTheme.typography.titleMedium, color = p.ink)
            Hint(cz("每週核心兩段，第三段是自選活動。選適合自己的份量即可，也可以請假。", "Two sessions per core subject each week; an optional third daily period."))
            Row(Modifier.padding(top=8.dp), horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                NookButton(cz("最多兩節","Up to two"), { vm.save(me.with("load" to "2","fullask" to "1")); vm.reschedule() }, Modifier.weight(1f), kind=ButtonKind.SOFT,small=true)
                NookButton(cz("最多三節","Up to three"), { vm.save(me.with("load" to "3","fullask" to "1")); vm.reschedule() }, Modifier.weight(1f), kind=ButtonKind.SOFT,small=true)
                NookButton(cz("維持現在","Keep current"), { vm.save(me.with("fullask" to "1")) }, Modifier.weight(1f), kind=ButtonKind.GHOST,small=true)
            }
        } }
        if (ev != null && (ev.kind!="exam"||app.everley.lifaos.data.content.DawnPlan.workday(d,me.d("rhythmMode")))) item(key = "event") { LifaCard(accent = if (ev.kind == "exam") p.indigo else p.star) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(ev.icon, null, size = 40.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(cz(ev.zh, ev.en), style = MaterialTheme.typography.titleLarge, color = p.ink); Text(cz(ev.note, ev.noteEn), style = MaterialTheme.typography.bodyMedium, color = p.ink2) } }; if (ev.kind == "exam") NookButton(cz("去考場", "Go to the exam hall"), { go("exam") }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "crown") else if (ev.kind == "fest") Fest(vm, ev) } }
        val low = mode == St.Mode.LOW; val sale = Joins.on("sale_light") && launches.any { l -> l.state != "over" && listOf(l.at, l.until).any { St.iso(it)?.toLocalDate() == d } }; val today = Ac.day(d, me, swaps, low = low).let { if (sale) it.take(2) else it }
        item(key = "h") { SectionHeader(cz("今天的課", "Today's classes")) { if (today.isNotEmpty()) NookButton(if (sick) cz("取消請假", "I'm back") else cz("請假", "Take a sick day"), { if (sick) vm.exec { database.recordDao().deleteById("acs_$d") } else { vm.save(RecordEntity("acs_$d", Ac.SICK, at = TimeUtil.nowIso())); LifaMessenger.say(Senpai.pick(Senpai.sick, d.toEpochDay()).zh, who = "霖蘅") } }, kind = ButtonKind.GHOST, icon = "bed", small = true) } }
        if (sick) item(key = "sick") { LifaCard { Text(cz("今天請假了，老師們都知道。課會留到你回來。", "You're excused today. The lessons will wait."), style = MaterialTheme.typography.bodyLarge, color = p.ink) } }
        else if (today.isEmpty()) item(key = "off") { LifaCard { Text(if (app.everley.lifaos.data.content.DawnPlan.active(me.d("rhythmMode"))&&!app.everley.lifaos.data.content.DawnPlan.workday(d,me.d("rhythmMode"))) cz(if(d.dayOfWeek.value==3)"今天是出門休假日，不必補課。" else "今天在家休息，不必補課。","A day off, no make-up classes needed.") else if (d.dayOfWeek.value >= 6) cz("週末沒有必修課。想去社團、想睡到中午都可以。", "No classes at the weekend. Clubs, or sleep till noon.") else cz("今天放假。", "It's a holiday."), style = MaterialTheme.typography.bodyLarge, color = p.ink); Hint(cz("想先上一節也可以，不算在課表裡。", "You can take one anyway; it won't count toward the timetable."), Modifier.padding(top = 8.dp)); Row(Modifier.padding(top = 8.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Academy.courses.forEach { c -> Chip(cz(c.zh, c.en), false, { onPage("class-x-${c.id}") }, icon = c.icon) } } } }
        else today.forEach { x ->
            val id = "aca_${d}_${x.slot}"; val ok = att.any { it.id == id && it.state == "done" }; val nx = if(x.note=="自主加修")Ac.next(x.course,lessons) else Syllabus.tonight(x.course, d, load, lessons)?.first
            item(key = "p${x.slot}") {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.OPEN); if (nx != null) onPage("class-${x.slot}") else if (x.course == "self") onPage("miss") else if (x.course.startsWith("exam-")) onPage("paper-" + x.course.drop(5)) else if (x.course == "club") onPage("clubs") else scope.open(Ac.route(x.course, lessons)) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(50.dp).clip(RoundedCornerShape(18.dp)).background(p.mix(hexColor(Campus.color(x.course)), 0.35f)), contentAlignment = Alignment.Center) { LifaIcon(Campus.icon(x.course), null, size = 30.dp) }; Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(cz("第 ${x.slot + 1} 節　", "Period ${x.slot + 1}　") + "${minToHm(x.from)}–${minToHm(x.to)}" + if (prefHour in x.from until x.to) cz("　現在", "　now") else "", style = MaterialTheme.typography.labelMedium, color = p.ink2); Text(cz(x.zh, x.en), style = MaterialTheme.typography.titleMedium, color = p.ink); if (nx != null) Hint(cz(nx.zh, nx.en)) }
                    if (!ok) { IconCircleButton("timer", "開這一節的番茄鐘", { val f = Subject.course(x.course); vm.startPomodoro(f.focus.first, 0, 1, f.key, f.zh); scope.open("timers") }, size = 44.dp, background = p.surface2, tint = p.ink2); Spacer(Modifier.width(6.dp)) }
                    IconCircleButton(if (ok) "check" else "plus", if (ok) "取消出席" else "有來上課", { if (ok) vm.exec { attend(id) } else vm.act(x.zh, "school") { attend(id) } }, background = if (ok) p.leaf else p.surface2, tint = if (ok) Color.White else p.ink2)
                }
            }
        }
        val hw = hwAll.filter { !it.done && (it.left(d) ?: 99) <= 7 }; if (hw.isNotEmpty()) { item(key = "hwh") { SectionHeader(cz("這週的作業", "Due this week")) { NookButton(cz("全部", "All"), { go("work") }, kind = ButtonKind.GHOST, small = true) } }; hw.take(3).forEach { x -> item(key = "hw" + x.id) { HomeworkRow(x, d) { SoundFx.play(Cue.OPEN); onPage(x.route.removePrefix("academy/")) } } } }
        item(key = "rev") { val n = reviewCount(vm, d); LifaCard(accent = if (n > 0) p.star else null, onClick = { SoundFx.play(Cue.OPEN); onPage("review") }) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("cards", null, size = 38.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(cz("今天的複習", "Today's review"), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(if (n > 0) cz("$n 張，錯題、舊課、自己問的和單字排成一輪", "$n cards in one round") else cz("今天沒有要回來的", "Nothing due today")) }; LifaIcon("chev", null, size = 16.dp, tint = p.ink3) } } }
        item(key = "hall") { val hw0 = SchoolDaily.week(d); val x = SchoolDaily.papers(d).firstOrNull { it.n == hw0 }; ListRow(cz("走廊", "The hallway"), subtitle = if (x != null) cz("鐘樓報第 ${x.n} 期：${x.zh}", "The Belfry no. ${x.n}: ${x.en}") else cz("宿舍、公布欄、校刊、導師信和置物櫃", "Your house, notice board, school paper, adviser and locker"), icon = "door", onClick = { SoundFx.play(Cue.OPEN); onPage("hall") }) }
        item(key = "kit") { val due = Miss.due(vm.recs(Miss.KIND), d).size; Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) { listOf(Triple("miss", if (due > 0) cz("錯題 $due", "Redo $due") else cz("錯題本", "Mistakes"), "cards"), Triple("syllabus", cz("課綱", "Syllabus"), "list"), Triple("daybook", cz("聯絡簿", "Day book"), "feather"), Triple("transcript", cz("成績單", "Grades"), "crown")).forEach { (k, n, i) -> Column(Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(if (k == "miss" && due > 0) p.mix(p.star, 0.4f) else p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.OPEN); onPage(k) }.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) { LifaIcon(i, null, size = 28.dp); Text(n, style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp)) } } } }
        item(key = "kit2") { val q = Desk.due(vm.recs(Desk.ASK), d).size; val k = vm.recs(Desk.STUCK).count { it.state != "ok" }; Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) { NookButton(if (q > 0) cz("我的題目 $q", "My questions $q") else cz("我的題目", "My questions"), { SoundFx.play(Cue.OPEN); onPage("mine") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "bulb"); NookButton(if (k > 0) cz("提問箱 $k", "Question box $k") else cz("提問箱", "Question box"), { SoundFx.play(Cue.OPEN); onPage("stuck") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "pin") } }
        val el = Campus.elective(d); if (el != null) item(key = "elect") { LifaCard(accent = hexColor(Campus.color(el)), onClick = { SoundFx.play(Cue.OPEN); onPage("class-x-$el") }) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(Campus.icon(el), null, size = 38.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(if (el == "game") cz("選修館：遊戲課", "Elective: Games Lab") else cz("選修館：戶外寫生", "Elective: outdoor sketching"), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(if (el == "game") cz("10:00–12:00・玩一小時，寫一條規則", "10:00–12:00 · play an hour, note one rule") else cz("10:00–12:00・下雨就畫窗戶外面", "10:00–12:00 · if it rains, draw the window")) } } } }
        val tw = ThemeWeek.next(d,me.d("rhythmMode")); if (tw <= d.plusDays(14)) item(key = "tw") { ListRow(cz("專題週", "Theme Week"), subtitle = if (ThemeWeek.at(d,me.d("rhythmMode")) != null) cz("這週五科一起做一隻生物，今天做一小塊", "Five subjects, one creature: a little today") else cz("${tw.monthValue}/${tw.dayOfMonth} 開始，可以先想要做誰", "Starts ${tw.monthValue}/${tw.dayOfMonth}; pick your animal early"), icon = "leaf", onClick = { SoundFx.play(Cue.OPEN); onPage("week") }) }
        item(key = "vid") { ListRow(cz("放映室", "Screening room"), subtitle = cz("影片課、電影、遊戲、漫畫，還有自己加的課", "Video lessons, films, games, and your own courses"), icon = "play", onClick = { SoundFx.play(Cue.OPEN); onPage("videos") }) }
        item(key = "week") { WeekTable(vm, me, swaps, scope.open) }
        if (low && load > 1) item(key = "low") { Hint(cz("現在是低電量，課自動減成一節。", "Low battery today, so the timetable is down to one class."), Modifier.padding(horizontal = 6.dp)) }
        if (mode == St.Mode.HIGH) item(key = "high") { Hint(cz("今天精神很好也照原本的節數就停，睡覺時間不變。", "Plenty of energy today? Same number of classes, same bedtime."), Modifier.padding(horizontal = 6.dp)) }
        listOf(me.d("club"), me.d("club2")).distinct().mapNotNull { Campus.club(it) }.forEach { c -> item(key = "club" + c.id) { ClubWeek(vm, c, d) } }
        item(key = "next") { SectionHeader(cz("接下來的大日子", "Coming up")) }
        Campus.next(d).forEach { e -> item(key = "n${e.from}${e.en}") { ListRow(cz(e.zh, e.en), subtitle = "${e.from.monthValue}/${e.from.dayOfMonth}" + (if (e.to != e.from) "–${e.to.monthValue}/${e.to.dayOfMonth}" else "") + "　" + cz(e.note, e.noteEn), icon = e.icon) } }
        item(key = "ged") { val g = Campus.gedYear(d); LifaCard(accent = p.leaf) { Text(cz("高中學力鑑定", "High school equivalency exam"), style = MaterialTheme.typography.titleMedium, color = p.ink); Text(cz("預計 ${g.year} 年 10 月考試，8 月現場報名。還有大約 ${TimeUtil.daysBetween(d, g) / 7} 週。日期以正式簡章為準。", "Expected October ${g.year}, with in-person registration in August. About ${TimeUtil.daysBetween(d, g) / 7} weeks away; check the official notice."), style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp)); val ged = Academy.courses.filter { it.track == "ged" }; val n = ged.sumOf { it.lessons.size }; val done = Ac.done(lessons).count { id -> ged.any { id.startsWith(it.id + "-") } }; LifaProgressBar(if (n == 0) 0f else done / n.toFloat(), Modifier.padding(top = 10.dp), color = p.leaf); Hint(cz("五科 $done／$n 課", "$done of $n lessons across five subjects"), Modifier.padding(top = 4.dp)) } }
    }
    if (card) StudentCard(vm, me, lessons, { card = false; onPage("keep") }) { card = false }
}

/** 節慶：做一件小事就算參加。 */
@Composable
private fun Fest(vm: LifaViewModel, e: Campus.Event) {
    val p = LifaTheme.colors; val id = "acf_${e.from}"; val got = vm.recs(Ac.CLUB).firstOrNull { it.id == id }; var t by rememberDraft(id)
    if (got != null) { Text(got.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 10.dp)); TagChip(cz("參加了", "You were there"), icon = "check", accent = p.leaf, modifier = Modifier.padding(top = 8.dp)) }
    else { TeaField(t, { t = it }, cz("寫下你做了什麼、穿了什麼、跟誰一起", "What did you do, wear, and with whom?"), Modifier.fillMaxWidth().padding(top = 12.dp), lines = 2, background = LifaTheme.colors.surface2); NookButton(cz("參加", "Join in"), { vm.save(RecordEntity(id, Ac.CLUB, e.zh, t.trim(), at = TimeUtil.nowIso(), state = "done")); Drafts.clear(id); vm.act(e.zh, e.icon) { val also = joinDay("fest", text = t.trim()); practiceSkill("sk_social", 15).also { g -> if (also.isNotEmpty()) g.notes += also.joinToString("、") + "也一起算進去了" } } }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.LEAF, icon = "sparkle", enabled = t.isNotBlank()) }
}

/** 學生證與成績單。 */
@Composable
private fun StudentCard(vm: LifaViewModel, me: RecordEntity, lessons: List<RecordEntity>, onKeep: () -> Unit, onClose: () -> Unit) {
    val p = LifaTheme.colors; var name by remember { mutableStateOf(me.title) }; val c = LocalContext.current; val exams = vm.recs(Ac.EXAM)
    TeaSheet({ if (name.isNotBlank() && name != me.title) vm.save(me.copy(title = name.trim())); onClose() }) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(cz("學生證", "Student card"), style = MaterialTheme.typography.headlineSmall, color = p.ink); TeaField(name, { name = it.take(30) }, "Everley", Modifier.fillMaxWidth().padding(top = 10.dp), background = LifaTheme.colors.surface2); Hint(cz("${me.d("since")} 入學", "Enrolled ${me.d("since")}"), Modifier.padding(top = 6.dp))
            NookButton(cz("看卡片和年鑑", "See the card and yearbook"), { onKeep() }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "person")
            Hint(cz("一天幾節課", "Classes a day"), Modifier.padding(top = 16.dp, bottom = 6.dp)); SegTabs((1..Ac.maxLoad(me)).map { ChipOption("$it", "$it") }, "${Ac.load(me)}", { vm.save(me.with("load" to it)); vm.reschedule() })
            ToggleRow(cz("上課前 10 分鐘提醒", "Bell ten minutes before class"), me.d("bell") != "0", { vm.save(me.with("bell" to if (it) "1" else "0")); vm.reschedule() }, icon = "bell"); ToggleRow(cz("上課時茶話不響", "Mute Tea Talk during class"), me.d("hush") != "0", { vm.save(me.with("hush" to if (it) "1" else "0")) }, icon = "teacup"); ToggleRow(cz("把課排進「今天」", "Show classes in Today"), me.d("today") != "0", { vm.save(me.with("today" to if (it) "1" else "0")) }, icon = "calendar")
            ToggleRow("English Only", Lang.campus, { Lang.setCampus(c, it) }, subtitle = "校園裡全部用英文，課文可以按一下看中文", icon = "globe")
                        Text(cz("上過的課", "Lessons so far"), style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 20.dp, bottom = 6.dp))
            Academy.courses.forEach { x -> val l = lessons.filter { it.tag == x.id && it.state == "done" }; if (l.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(x.icon, null, size = 24.dp); Text(cz(x.zh, x.en), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f).padding(start = 10.dp)); Text("${l.size}/${x.lessons.size}", style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(grade(l.map { it.num }.average()), style = MaterialTheme.typography.titleMedium, color = p.inkOf(p.leaf), modifier = Modifier.width(46.dp), textAlign = TextAlign.End) } }
            if (lessons.none { it.state == "done" }) Hint(cz("上完第一課，這裡就會有第一行。", "Finish one lesson and the first line appears here."))
            exams.sortedByDescending { it.at }.take(8).forEach { e -> Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) { Text(e.title, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f)); Text(e.d("band").ifBlank { grade(e.num) }, style = MaterialTheme.typography.labelLarge, color = p.ink) } }
        }
    }
}
/** 沒有 F：還沒會的寫「再練」 */
internal fun grade(v: Double): String = when { v >= 0.97 -> "A+"; v >= 0.9 -> "A"; v >= 0.8 -> "B+"; v >= 0.7 -> "B"; v >= 0.6 -> "C+"; v >= 0.5 -> "C"; else -> "再練" }

/** 課程：五個學程、十三門課。 */
@Composable
private fun CoursesPage(scope: AppScope, tabs: @Composable () -> Unit, onPage: (String) -> Unit, onLesson: (String) -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val rec = vm.recs(Ac.LESSON); val done = Ac.done(rec); var open by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.substringAfter("course-", "")) }; if (open.isNotBlank()) androidx.activity.compose.BackHandler { open = "" }
    val tracks = listOf("ged" to ("高中學力" to "High School Core"), "eng" to ("英文學程" to "English Programme"), "art" to ("藝術、設計與影像" to "Art, Design & Screen"), "craft" to ("自然、神話與神秘學" to "Nature, Myth & the Occult"), "biz" to ("理財與商業" to "Money & Business"))
    val c = Academy.course(open); if (c != null && School.hs(c.id)) { HsCoursePage(scope, c, { open = "" }, onPage, onLesson); return }
    val me = Ac.me(vm.recs(Ac.ME)); var old by rememberSaveable { mutableStateOf(false) }
    ScreenList {
        item(key = "tabs") { tabs() }
        if (c == null) {
            item(key = "tools") { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { NookButton(cz("我的作業", "My work"), { onPage("works") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "folder"); NookButton(cz("名畫牆", "Gallery"), { onPage("gallery") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "image") } }
            val mine = School.CORE + Campus.elective.toList(); val wk = Campus.week(TimeUtil.today())
            fun card(x: Academy.Course) = item(key = x.id) { val k = x.lessons.count { it.id in done }; val w = School.extra(x.id).weeks.getOrNull(wk - 1); LifaCard(accent = hexColor(x.color), onClick = { SoundFx.play(Cue.OPEN); open = x.id }) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(x.icon, null, size = 40.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(cz(x.zh, x.en), style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(School.teacher(x.id)?.let { cz(it.zh, it.en) }.orEmpty() + (if (x.id in School.CORE) "・" + School.LEVELS[School.level(x.id).coerceIn(0, 2)].let { cz(it.first, it.second) } else "")) }; Text("$k／${x.lessons.size}", style = MaterialTheme.typography.labelLarge, color = p.ink2) }; if (w != null && x.id in mine) Text(cz("這週：${w.zh}", "This week: ${w.en}"), style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 8.dp)) } }
            item(key = "mh") { SectionHeader(cz("這學期修的", "This semester")) { NookButton(cz("改選課", "Change"), { onPage("enroll") }, kind = ButtonKind.GHOST, small = true) } }; mine.mapNotNull { Academy.course(it) }.forEach { card(it) }
            item(key = "eh") { SectionHeader(cz("其他選修", "Other electives")) }; School.elect(TimeUtil.today()).filter { it !in mine }.mapNotNull { Academy.course(it) }.forEach { card(it) }
            item(key = "oh") { SectionHeader(cz("學習中心", "Learning Centre")) { NookButton(if (old) cz("收起來", "Hide") else cz("打開", "Open"), { old = !old }, kind = ButtonKind.GHOST, small = true) } }; item(key = "on") { Hint(cz("補基礎和暑期班用的課，不算學分。哪裡卡住了再來，紀錄都在。", "Foundations and summer prep. No credit; come when something is missing. Your progress is all here.")) }
            if (old) tracks.forEach { (t, n) -> item(key = "t$t") { SectionHeader(cz(n.first, n.second)) }; Academy.courses.filter { it.track == t }.forEach { x -> item(key = "o" + x.id) { val k = x.lessons.count { it.id in done }
                LifaCard(accent = hexColor(x.color), onClick = { SoundFx.play(Cue.OPEN); open = x.id }) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(x.icon, null, size = 40.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(cz(x.zh, x.en), style = MaterialTheme.typography.titleLarge, color = p.ink); Text(cz(x.about, x.aboutEn), style = MaterialTheme.typography.bodySmall, color = p.ink2) } }; LifaProgressBar(k / x.lessons.size.coerceAtLeast(1).toFloat(), Modifier.padding(top = 10.dp), color = hexColor(x.color), height = 8.dp); Hint(cz("$k／${x.lessons.size} 課", "$k of ${x.lessons.size} lessons"), Modifier.padding(top = 4.dp)) } } } }
        } else {
            item(key = "head") { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "回課程", { open = "" }, size = 46.dp); Spacer(Modifier.width(10.dp)); LifaIcon(c.icon, null, size = 34.dp); Text(cz(c.zh, c.en), style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(start = 8.dp)) } }
            item(key = "sk") { app.everley.lifaos.ui.screens.quests.SkillStrip(scope, Ac.skill(c.id)) }
            item(key = "plan") { var see by rememberSaveable(c.id) { mutableStateOf(false) }; val hrs = c.lessons.size * 50 / 60; val units = c.lessons.groupBy { it.unit }
                LifaCard(accent = hexColor(c.color), onClick = { see = !see; SoundFx.play(if (see) Cue.FOLD_OPEN else Cue.FOLD_CLOSE) }) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(cz("課程大綱", "Course outline"), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(cz("${units.size} 個單元，${c.lessons.size} 課，大約 $hrs 小時", "${units.size} units, ${c.lessons.size} lessons, about $hrs hours")) }; LifaIcon(if (see) "minus" else "plus", null, size = 20.dp, tint = p.ink2) }
                    if (see) { Text(cz("修完之後，你會", "By the end you will"), style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 14.dp)); units.entries.forEach { (u, l) -> Row(Modifier.padding(top = 7.dp)) { LifaIcon("check", null, size = 18.dp, tint = p.leaf); Text(cz("$u：" + l.flatMap { it.terms }.map { it.zh }.distinct().take(4).joinToString("、"), l[0].unitEn + ": " + l.flatMap { it.terms }.map { it.en.ifBlank { it.zh } }.distinct().take(4).joinToString(", ")), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 8.dp)) } }
                        Text(cz("怎麼評量", "Assessment"), style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 14.dp)); listOf(Triple("平時：出席、作業、出場券", "Coursework: attendance, homework, exit tickets", 40), Triple("期中考", "Midterm", 30), Triple("期末考", "Final", 30)).forEach { (z, e, n) -> Row(Modifier.fillMaxWidth().padding(top = 7.dp), verticalAlignment = Alignment.CenterVertically) { Text(cz(z, e), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f)); Text("$n%", style = MaterialTheme.typography.titleMedium, color = p.ink) } }
                        Text(cz("規則", "House rules"), style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 14.dp)); Text(cz("上滿十八節算一學分。作業可以交兩次，取第二次。請假的課留著，不扣分。引用別人的話要寫出處；用 AI 幫忙的地方，寫一句說明。", "Eighteen classes earn one credit. Homework may be handed in twice; the second counts. Missed classes wait for you at no cost. Cite what you quote, and say where AI helped."), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 5.dp)) } } }
            if (c.id == "math") item(key = "gym") { NookButton(cz("去數學練習場，題目用不完", "Maths gym: endless questions"), { onPage("gym") }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "calc") }
            val nx = c.lessons.firstOrNull { it.id !in done }
            c.lessons.groupBy { it.unit }.entries.forEachIndexed { ui, (u, l) -> item(key = "u$u") { SectionHeader(cz(u, l[0].unitEn)) { if (l.any { it.id in done }) NookButton(cz("單元小考", "Unit quiz"), { onPage("test-unit-${c.id}-$ui") }, kind = ButtonKind.GHOST, icon = "list", small = true) } }
                l.forEach { x -> item(key = x.id) { val r = rec.firstOrNull { it.refId == x.id && it.state == "done" }; ListRow("${x.n}. " + cz(x.zh, x.en), subtitle = (if (r != null) cz("小考 ", "Quiz ") + grade(r.num) + "・" else "") + cz("約 ${x.minutes} 分鐘", "about ${x.minutes} min"), icon = if (r != null) "check" else if (x.id == nx?.id) "star" else "book", iconTint = if (r != null) p.leaf else p.star, onClick = { SoundFx.play(Cue.PAGE); onLesson(x.id) }) } } }
        }
    }
}

/** 今天會回來的張數（單字另外算在那一輪裡） */
@Composable
internal fun reviewCount(vm: LifaViewModel, d: java.time.LocalDate): Int = Miss.due(vm.recs(Miss.KIND), d).size.coerceAtMost(6) + Rev.due(vm.recs(Ac.LESSON), d).size.coerceAtMost(4) + Desk.due(vm.recs(Desk.ASK), d).size.coerceAtMost(5)
