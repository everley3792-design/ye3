// File: app/src/main/java/app/everley/lifaos/ui/screens/academy/ClassPage.kt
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
import androidx.compose.animation.togetherWith
import java.time.LocalDate

private val STEPS = listOf("暖身" to "Warm-up", "講解" to "Lesson", "練習" to "Practice", "應用" to "Apply", "出場券" to "Exit")
/** 五十分鐘怎麼分：老師的教案上本來就寫著，學生也看得到。 */
private val MINUTES = listOf(5, 20, 12, 8, 5)

/** 一節課：暖身、講解、練習、應用、出場券。中途離開，回來還在同一步。 */
@Composable
internal fun ClassPage(scope: AppScope, me: RecordEntity, slotRaw: String, onBack: () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val ctx = LocalContext.current; val d = TimeUtil.today(); val free = slotRaw.removePrefix("x-").takeIf { slotRaw.startsWith("x-") }.orEmpty(); val slot = slotRaw.toIntOrNull() ?: (10 + Campus.PICKS.indexOf(free).coerceAtLeast(0)); val ready by produceState(false) { value = vm.database.recordDao().getById(Ac.ME) != null }
    val period by produceState<Period?>(null, slot,me.d("rhythmMode"),me.d("load")) { value = if (free.isNotBlank()) Campus.name(free).let { n -> java.time.LocalTime.now().let { it.hour * 60 + it.minute }.let { m -> Period(slot, m, m + 50, free, n.first, n.second) } } else vm.repo.campusPeriods(d, all = true).firstOrNull { it.slot == slot } }; val lessons = vm.recs(Ac.LESSON); val misses = vm.recs(Miss.KIND); val log = vm.recs(CLASSLOG).firstOrNull { it.id == classId(d, slot) }
    val pr = period ?: run { ScreenList { item(key = "h") { BackHead(cz("上課", "Class"), onBack) }; if (ready) item(key = "no") { EmptyState(cz("這一節今天沒有課。", "No class in this period today."), icon = "school") } }; return }
    var keep by rememberSaveable(slot) { mutableStateOf("") }; LaunchedEffect(log?.refId, lessons.size) { if (keep.isBlank()) keep = log?.refId?.takeIf { log.tag == pr.course } ?: vm.database.recordDao().getKind(Ac.LESSON).let { x -> if (free.isNotBlank()||pr.note=="自主加修") Ac.next(pr.course, x) else Syllabus.tonight(pr.course, d, Ac.load(me), x)?.first }?.id.orEmpty() }
    val l = Academy.lesson(keep) ?: return; val c = Academy.course(l.course)!!; val seed = remember(l.id) { d.dayOfYear + slot }; val r = remember(l.id) { kotlin.random.Random(d.toEpochDay() * 7 + slot) }
    var step by rememberSaveable(l.id) { mutableIntStateOf(0) }; var note by rememberDraft("cn:${classId(d, slot)}"); var notes by rememberDraft("cnn:${classId(d, slot)}", log?.d("notes").orEmpty()); var stuck by remember { mutableStateOf(false) }; var recall by remember { mutableStateOf(false) }; val done = log?.state == "done"; LaunchedEffect(log?.id) { log?.d("step")?.toIntOrNull()?.let { if (it in 1..4 && step == 0 && !done) step = it } }
    val warm = remember(l.id) { mutableStateOf<List<Pair<String, Academy.Ask>>?>(null) }; LaunchedEffect(l.id) { if (warm.value == null) { val m = Miss.due(vm.database.recordDao().getKind(Miss.KIND), d).sortedBy { if (it.tag == c.id) 0 else 1 }.mapNotNull { x -> Miss.ask(x)?.let { x.refId to it } }.take(3); val old = c.lessons.filter { it.n < l.n }.lastOrNull(); warm.value = m.ifEmpty { old?.all.orEmpty().shuffled(r).take(2).map { old!!.id to it } } } }
    val pool = remember(l.id) { l.all.shuffled(kotlin.random.Random(d.toEpochDay()*7+slot+97)) }; val drill = pool.take(4); val exit = pool.drop(4).take(2).ifEmpty { pool.take(2) };val signature=ClassResume.signature(drill,exit);val resume=log?.takeIf{it.refId==l.id&&it.d("questions")==signature}
    var gotW by rememberSaveable(l.id) { mutableStateOf(List(3) { -1 }) }; var gotD by rememberSaveable(l.id) { mutableStateOf(app.everley.lifaos.data.content.ClassResume.choices(resume?.d("drill").orEmpty(),4)) }; var gotE by rememberSaveable(l.id) { mutableStateOf(app.everley.lifaos.data.content.ClassResume.choices(resume?.d("exit").orEmpty(),2)) }; var page by rememberSaveable(l.id) { mutableIntStateOf(0) }; var hook by rememberSaveable(l.id) { mutableIntStateOf(seed) }; var hand by remember { mutableStateOf(false) }; var gs by rememberSaveable(l.id) { mutableIntStateOf(-1) }; var lite by rememberSaveable(l.id) { mutableStateOf(log?.d("lite")=="1") }; val guess = remember(l.id) { l.asks.firstOrNull() }; val pf by vm.prefs.collectAsStateWithLifecycle(); val lowDay = St.mode(pf.energy) == St.Mode.LOW
    fun right(a: Academy.Ask, k: Int) = k >= 0 && (Academy.mixed(a, seed).getOrNull(k)?.second==true)
    fun mark(id: String, a: Academy.Ask, k: Int) {
        val ds=app.everley.lifaos.data.content.ClassResume.encode(gotD);val es=app.everley.lifaos.data.content.ClassResume.encode(gotE)
        vm.exec { classAnswer(d,slot,pr.course,l.id,id,a,right(a,k),ds,es,signature) }
    }
    fun go(n: Int) { step = n; SoundFx.play(Cue.PAGE); Speak.stop(); vm.exec { classStep(d, slot, pr.course, l.id, "step" to "$n","questions" to signature, "notes" to notes.trim(),"lite" to if(lite)"1" else "0","drill" to app.everley.lifaos.data.content.ClassResume.encode(gotD),"exit" to app.everley.lifaos.data.content.ClassResume.encode(gotE)) } }
    LaunchedEffect(resume?.id){if(resume!=null){if(gotD.all{it<0})gotD=ClassResume.choices(resume.d("drill"),4);if(gotE.all{it<0})gotE=ClassResume.choices(resume.d("exit"),2);if(resume.d("lite")=="1")lite=true}}
    val list = androidx.compose.foundation.lazy.rememberLazyListState(); LaunchedEffect(step) { list.scrollToItem(0) }; DisposableEffect(Unit) { onDispose { Speak.stop() } }
    ScreenList(state = list) {
        item(key = "h") { BackHead(if (step == 0) cz(c.zh, c.en) else cz(l.zh, l.en), onBack) }
        if (step == 0) item(key = "guided_study") { GuidedStudyCard(vm, l) }
        if (step == 3 || step == 4) item(key = "open_task") { OpenPracticeCard(vm, l) }
        if (step == 4) item(key = "concepts") { ConceptCardEditor(vm, l) }
        if (step == 0) item(key = "room") { val w = l.terms.take(3); app.everley.lifaos.ui.art.ClassArt(if (free.isNotBlank()) cz("自己加的一節", "Extra class") else cz("第 ${slot + 1} 節　${minToHm(pr.from)}–${minToHm(pr.to)}", "Period ${slot + 1}  ${minToHm(pr.from)}–${minToHm(pr.to)}"), cz(l.zh, l.en), if (w.isEmpty()) cz(l.unit, l.unitEn) else cz("會學到：" + w.joinToString("、") { it.zh }, "You'll learn: " + w.joinToString(", ") { it.en.ifBlank { it.zh } }), if (l.task.isBlank()) "" else cz("帶走：${l.task}", "Take home: one small task"), c.color, Modifier.clip(RoundedCornerShape(28.dp))) }
        item(key = "bar") { Column { if (step > 0) Text(if (free.isNotBlank()) cz("自己加的一節・${c.zh}", "Extra class · ${c.en}") else cz("第 ${slot + 1} 節・${c.zh}", "Period ${slot + 1} · ${c.en}") + "　${minToHm(pr.from)}–${minToHm(pr.to)}", style = MaterialTheme.typography.labelLarge, color = p.ink2)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { STEPS.forEachIndexed { i, (z, e) -> Column(Modifier.weight(1f).clickable(role = Role.Button) { if (i <= step || done) go(i) }, horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(if (i < step || done) hexColor(c.color) else if (i == step) p.mix(hexColor(c.color), 0.6f) else p.surface2)); Text(cz(z, e), style = MaterialTheme.typography.labelMedium, color = if (i == step) p.ink else p.ink3, modifier = Modifier.padding(top = 4.dp), maxLines = 1); Text(if (lite) "" else cz("${MINUTES[i]} 分", "${MINUTES[i]} min"), style = MaterialTheme.typography.labelSmall, color = p.ink3) } } } } }
        when (step) {
            0 -> { val w = warm.value; if (!done) item(key = "hi") { Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("fan", null, size = 26.dp); Text(ClassTalk.hello(d, slot), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp)) } }; if (w != null) { if (w.isEmpty()) item(key = "w0") { LifaCard(accent = p.star) { Text(cz("第一課沒有舊的要複習，深呼吸一次就開始。", "Nothing to review yet. One breath, then begin."), style = MaterialTheme.typography.titleMedium, color = p.ink) } }
                w.forEachIndexed { i, (id, a) -> item(key = "w$i") { Column { if (i == 0) Hint(cz("先把之前的叫醒", "Wake up what you learned before"), Modifier.padding(start = 6.dp, bottom = 6.dp)); AskCard(a, seed, gotW[i]) { k -> if (gotW[i] < 0) { gotW = gotW.toMutableList().also { it[i] = k }; mark(id, a, k) } } } } }
                if (guess != null) item(key = "gs") { Column { Hint(cz("先猜一題今天的。猜錯也有用，等一下會更記得", "Guess one from today. A wrong guess still helps"), Modifier.padding(start = 6.dp, bottom = 6.dp)); LifaCard { Text(guess.q, style = MaterialTheme.typography.titleMedium, color = p.ink); Academy.mixed(guess, seed + 1).forEachIndexed { i, (t, _) -> Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(if (gs == i) p.mix(p.star, 0.5f) else p.surface2).clickable(role = Role.RadioButton) { gs = i; SoundFx.play(Cue.TAP) }.padding(horizontal = 16.dp, vertical = 13.dp)) { Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink) } }; if (gs >= 0) Hint(cz("答案在這節課裡。", "The answer is in the lesson."), Modifier.padding(top = 8.dp)) } } }
                item(key = "wn") { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { NookButton(cz("開始上課", "Start the lesson"), { lite = false; go(1) }, Modifier.fillMaxWidth(), kind = if (lowDay) ButtonKind.SOFT else ButtonKind.LEAF, icon = "chev", big = true, enabled = w.indices.all { gotW[it] >= 0 }); NookButton(cz("今天上 10 分鐘版：一段影片或一頁課文", "Ten-minute version: one clip or one page"), { lite = true; go(1) }, Modifier.fillMaxWidth(), kind = if (lowDay) ButtonKind.LEAF else ButtonKind.GHOST, icon = "moon", enabled = w.indices.all { gotW[it] >= 0 }); if (lowDay) Hint(cz("今天是低電量，10 分鐘版一樣算出席。", "Low battery today. Ten minutes still counts as attendance."), Modifier.padding(start = 6.dp)) } } } }
            1 -> { val slides = l.text.size + (if (l.eng.isNotBlank()) 1 else 0) + (if (l.terms.isNotEmpty()) 1 else 0); val art = Academy.art(l.art)
                item(key = "vid") { VideoCard(vm, l.id, l.zh) }
                if (gs >= 0 && page > 0 && guess != null) item(key = "gsr") { val ok = Academy.mixed(guess, seed + 1).getOrNull(gs)?.second == true; TagChip(if (ok) cz("剛才猜對了：", "You guessed it: ") + guess.picks[guess.right] else cz("剛才那題的答案：", "The answer was: ") + guess.picks[guess.right], icon = if (ok) "check" else "bulb", accent = if (ok) p.leaf else p.star) }
                if (lite) item(key = "lt") { NookButton(cz("看完了，下課", "Done for today"), { go(4) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "check", big = true) }
                if (art != null && page == 0) item(key = "art") { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).clickable(role = Role.Button) { Viewer.show(listOf(art.uri), 0) }) { Pic(art.uri, Modifier.fillMaxWidth().heightIn(max = 300.dp), edge = 1080, contentScale = ContentScale.Fit, description = art.zh); Hint(cz(art.zh, art.en) + "　" + art.year, Modifier.padding(12.dp)) } }
                item(key = "s") { androidx.compose.animation.AnimatedContent(page, transitionSpec = { val f = if (targetState > initialState) 1 else -1; (androidx.compose.animation.slideInHorizontally { it * f / 3 } + androidx.compose.animation.fadeIn()) togetherWith (androidx.compose.animation.slideOutHorizontally { -it * f / 3 } + androidx.compose.animation.fadeOut()) }, label = "slide") { n ->
                    Column(Modifier.fillMaxWidth().heightIn(min = 220.dp).clip(RoundedCornerShape(30.dp)).background(if (n < l.text.size) p.surface else p.mix(p.ice, 0.26f)).padding(22.dp)) {
                        when { n < l.text.size -> { val t = l.text[n]; app.everley.lifaos.ui.screens.growth.HoldText(t, style = MaterialTheme.typography.titleMedium.copy(lineHeight = androidx.compose.ui.unit.TextUnit(30f, androidx.compose.ui.unit.TextUnitType.Sp)), from = l.zh) }
                            n == l.text.size && l.eng.isNotBlank() -> { Text("In English", style = MaterialTheme.typography.labelLarge, color = p.ink2); app.everley.lifaos.ui.screens.growth.HoldText(l.eng, Modifier.padding(vertical = 10.dp), MaterialTheme.typography.titleLarge, from = l.en); SayButton(l.eng) }
                            else -> { Text(cz("這幾個詞帶走", "Take these with you"), style = MaterialTheme.typography.labelLarge, color = p.ink2); l.terms.forEach { t -> Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(t.en.ifBlank { t.zh }, style = MaterialTheme.typography.titleLarge, color = p.ink); if (t.en.isNotBlank()) Text(t.zh, style = MaterialTheme.typography.bodyMedium, color = p.ink2) }; SayButton(if (t.en.any { it in 'a'..'z' }) t.en else t.zh, 40.dp) } } } } } } }
                item(key = "sn") { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { IconCircleButton("back", "上一張", { if (page > 0) { page--; SoundFx.play(Cue.PAGE) } }, size = 52.dp); Text("${page + 1} / $slides", style = MaterialTheme.typography.titleMedium, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)); if (page < l.text.size) IconCircleButton("sound", "唸給我聽", { Speak.read(ctx, listOf(l.text[page]), 0.95f, onFail = {}) {} }, size = 52.dp); NookButton(if (page < slides - 1) cz("下一張", "Next") else cz("去練習", "Practise"), { if (page < slides - 1) { page++; SoundFx.play(Cue.PAGE) } else go(2) }, kind = ButtonKind.LEAF, icon = "chev", big = true) } } }
            2 -> { drill.forEachIndexed { i, a -> item(key = "d$i") { AskCard(a, seed, gotD[i]) { k -> if (gotD[i] < 0) { gotD = gotD.toMutableList().also { it[i] = k }; mark(l.id, a, k) } } } }
                if (l.course == "math") item(key = "gym") { NookButton(cz("數字想再多練，去練習場", "More numbers in the gym"), { scope.open("academy/gym") }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "calc") }
                item(key = "dn") { val left = drill.indices.count { gotD[it] < 0 }; NookButton(if (left > 0) cz("還有 $left 題", "$left to go") else cz("下一步", "Next"), { go(3) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "chev", big = true, enabled = left == 0) } }
            3 -> { val q = if (hook == -1) l.task else Hooks.of(l.course, hook)
                item(key = "a") { LifaCard(accent = p.star) { Text(cz("用在你自己的東西上", "Use it on something of yours"), style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(q, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(vertical = 8.dp)); WorkHook(vm, l.course)
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton(cz("換一題", "Another"), { hook = if (hook == -1) seed else if (hook - seed >= Hooks.count(l.course) - 1 && l.task.isNotBlank()) -1 else hook + 1 }, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "refresh"); NookButton(cz("寫下來交", "Hand it in"), { hand = true }, Modifier.weight(1.3f), kind = ButtonKind.LEAF, icon = "feather") } } }
                item(key = "an") { NookButton(cz("想過了，下一步", "Thought about it. Next"), { go(4) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "chev", big = true) }
                if (hand) item(key = "hand") { HandIn(vm, l.zh, q, l.id, staffOf(l.course)) { hand = false } } }
            else -> { if (!lite) exit.forEachIndexed { i, a -> item(key = "e$i") { AskCard(a, seed, gotE[i]) { k -> if (gotE[i] < 0) { gotE = gotE.toMutableList().also { it[i] = k }; mark(l.id, a, k) } } } }
                item(key = "en") { LifaCard { Text(if (lite) cz("今天帶走一句", "One line to take home") else cz("用三句話講給霖蘅聽", "Tell Rainne in three sentences"), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(cz("不用照課文，說錯也沒關係", "Your own words; mistakes are fine"), Modifier.padding(top = 2.dp)); TeaField(note, { note = it }, if (lite) cz("用自己的話寫", "In your own words") else cz("這課在講……。例如……。我覺得……", "It was about… For example… I think…"), Modifier.fillMaxWidth().padding(top = 8.dp), lines = if (lite) 2 else 4, background = LifaTheme.colors.surface2)
                    val q = remember(note.length / 8, l.id) { Senpai.followUp(note, l) }; if (!lite && note.length > 12 && q != null) Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("fan", null, size = 24.dp); Text(q, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp)) } } }
                if (!lite && l.task.isNotBlank()) item(key = "hw") { LifaCard(accent = p.star) { Text(cz("今天的作業", "Homework"), style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(l.task, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp)); NookButton(cz("現在就寫", "Do it now"), { hand = true }, Modifier.padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "feather", small = true) } }
                if (hand) item(key = "hand2") { HandIn(vm, l.zh, l.task, l.id, staffOf(l.course)) { hand = false } }
                item(key = "rv") { Hint(cz("先在隔天回想。答得出來再拉長間隔，還不熟就隔天再練。", "Review tomorrow; correct answers lengthen the interval and missed answers return sooner."), Modifier.padding(horizontal = 8.dp)) }
                item(key = "eb") { val all = lite || exit.indices.all { gotE[it] >= 0 }; val n = drill.indices.count { right(drill[it], gotD[it]) } + exit.indices.count { right(exit[it], gotE[it]) }; val of = if (lite) 0 else drill.indices.count { gotD[it] >= 0 } + exit.size; Column { if (all) { val s = if (lite) Senpai.Line("短版練習已記錄，沒有測驗分數。", "Ten minutes is a class too. I'll wait by the door.") else Senpai.pick(if (n >= of - 1) Senpai.good else Senpai.soft, d.toEpochDay() + slot); Bubble(cz("學姊霖蘅", "Rainne"), s.zh, s.en); Spacer(Modifier.height(10.dp)) }
                    NookButton(if (done) cz("這節上完了", "Class finished") else cz("交出場券，下課", "Hand it in and go"), { if (!done) { vm.did("上完《${l.zh}》", c.icon, if (of == 0) "有來就算" else "出場券 $n／$of", "academy/course") { classEnd(d, slot, pr.course, l.id, if (of == 0) 0f else n / of.toFloat(), note, of>0) }; Drafts.clear("cn:${classId(d, slot)}") }; onBack() }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "check", big = true, enabled = all || done) } } }
        }
        if (step == 3) item(key = "studio_practice") { PracticeNotebook(vm, l) }
        if (step in 1..2) item(key = "cor") { LifaCard { Text(cz("筆記", "Notes"), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(cz("短句就好，一行一件事。下課後會用它來考你。", "Short lines, one idea each. You'll be quizzed on them after class."), Modifier.padding(top = 2.dp)); TeaField(notes, { notes = it }, cz("聽到什麼就記什麼", "Whatever you catch"), Modifier.fillMaxWidth().padding(top = 8.dp), lines = 4, background = p.surface2) } }
        if (step in 1..4) item(key = "stk") { val n = vm.recs(Desk.STUCK).count { it.refId == l.id && it.state != "ok" }; Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton(if (n > 0) cz("卡住了 $n", "Stuck $n") else cz("卡住了", "I'm stuck"), { stuck = true }, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "pin", small = true); if (step == 4 || done) NookButton(cz("合上課本", "Close the book"), { vm.exec { classStep(d, slot, pr.course, l.id, "notes" to notes.trim()) }; recall = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "feather", small = true) } }
        if (step in 2..3 && !done) item(key = "short") { NookButton(cz("今天短一點，直接到出場券", "Keep it short: skip to the exit ticket"), { go(4) }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "moon", small = true) }
    }
    if (stuck) StuckSheet(vm, l.id, l.zh) { stuck = false }; if (recall) RecallSheet(vm, l.id, l.zh, l.text, l.terms.map { it.zh }, notes) { recall = false }
}

/** 白天的工作當晚上的教材：用自己的真數字 */
@Composable
private fun WorkHook(vm: LifaViewModel, course: String) {
    if (course !in setOf("money", "business", "math")) return
    val p = LifaTheme.colors; val s by produceState<List<Pair<String, String>>>(emptyList(), course) { val d = TimeUtil.today(); val w = vm.repo.stSum(TimeUtil.weekStart(d).minusDays(7), d); val bids = vm.database.recordDao().getKind(St.BID); val best = bids.groupBy { it.refId }.maxByOrNull { it.value.size }?.value.orEmpty().sortedBy { it.at }
        value = if (course == "business" && best.size >= 3) best.mapIndexed { i, b -> "第 ${i + 1} 次出價" to GameMath.formatNt(b.num.toLong()) }.takeLast(6) else listOf("最近兩週收入" to GameMath.formatNt(w.income.toLong()), "工作時數" to "%.1f 小時".format(w.hours), "賣出" to "${w.sold} 件", "發文" to "${w.posts} 則").takeIf { w.income > 0 || w.hours > 0 }.orEmpty() }
    if (s.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(20.dp)).background(p.surface).padding(14.dp)) { Text(cz("你自己的數字", "Your own numbers"), style = MaterialTheme.typography.labelLarge, color = p.ink2); s.forEach { (a, b) -> Row(Modifier.fillMaxWidth().padding(top = 5.dp)) { Text(a, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f)); Text(b, style = MaterialTheme.typography.titleMedium, color = p.ink) } } }
}

/** 錯題本：今天到期的一題一題來。 */
@Composable
internal fun MissPage(vm: LifaViewModel, onBack: () -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); val l = vm.recs(Miss.KIND); var run by remember { mutableStateOf<List<RecordEntity>?>(null) }; var at by remember { mutableIntStateOf(0) }; var got by remember { mutableIntStateOf(-1) }; var good by remember { mutableIntStateOf(0) }; val due = Miss.due(l, d)
    ScreenList {
        item(key = "h") { BackHead(cz("錯題本", "Mistakes"), onBack) }
        val q = run?.getOrNull(at); val a = q?.let { Miss.ask(it) }
        if (run != null && q != null && a != null) { val seed = d.dayOfYear + at; item(key = "bar") { LifaProgressBar(at / run!!.size.toFloat(), color = p.star) }; item(key = "q$at") { Column { TagChip(cz(Campus.name(q.tag).first, Campus.name(q.tag).second), icon = Campus.icon(q.tag), accent = hexColor(Campus.color(q.tag))); Spacer(Modifier.height(8.dp)); AskCard(a, seed, got) { k -> if (got < 0) { got = k; val ok = Academy.mixed(a, seed)[k].second; if (ok) good++; vm.exec { answered(q.refId, a, ok) } } } } }
            item(key = "n") { NookButton(if (at < run!!.size - 1) cz("下一題", "Next") else cz("練完了", "Finish"), { got = -1; at++; if (at >= run!!.size) vm.act("錯題練習", "cards") { practiceSkill("sk_write", 4 + good, "複習：錯題", "review") } }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "chev", big = true, enabled = got >= 0) } }
        else {
            item(key = "sum") { LifaCard(accent = p.star) { Text(if (run != null) cz("這一輪對了 $good 題", "$good right this round") else if (due.isEmpty()) cz("今天沒有要回來的題目", "Nothing due today") else cz("今天有 ${due.size} 題回來找你", "${due.size} back today"), style = MaterialTheme.typography.titleLarge, color = p.ink); Text(cz("錯的題目隔 1、3、7、14、30 天再出現，連對五次就畢業。", "Missed questions return after 1, 3, 7, 14 and 30 days. Five in a row and they graduate."), style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp)); val x = due.ifEmpty { l.filter { it.state != "ok" }.sortedBy { it.at } }.take(10); if (x.isNotEmpty()) NookButton(if (due.isEmpty()) cz("想先練也可以", "Practise early") else cz("開始", "Start"), { run = x.filter { Miss.ask(it) != null }; at = 0; got = -1; good = 0; SoundFx.play(Cue.PAGE) }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = if (due.isEmpty()) ButtonKind.SOFT else ButtonKind.LEAF, icon = "play") } }
            val open = l.filter { it.state != "ok" }; if (open.isNotEmpty()) { item(key = "oh") { SectionHeader(cz("還在練的 ${open.size}", "Still learning ${open.size}")) }; open.sortedByDescending { it.num }.take(40).forEach { r -> item(key = r.id) { ListRow(r.title, subtitle = "${cz(Campus.name(r.tag).first, Campus.name(r.tag).second)}・" + cz("${r.num2.toInt()}／5 次", "${r.num2.toInt()} of 5"), icon = Campus.icon(r.tag)) } } }
            val ok = l.count { it.state == "ok" }; if (ok > 0) item(key = "ok") { Hint(cz("已經畢業 $ok 題", "$ok graduated"), Modifier.padding(horizontal = 8.dp)) }
        }
    }
}

/** 課綱：一週一張，看得到現在走到哪裡。 */
@Composable
internal fun SyllabusPage(vm: LifaViewModel, me: RecordEntity, onBack: () -> Unit, onLesson: (String) -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); var ahead by rememberSaveable { mutableStateOf(Campus.term(d).let { it.en.startsWith("Winter") || it.en.startsWith("Between") }) }; val t0 = Campus.term(d); val base = if (ahead) t0.to.plusDays(8) else d; val t = Campus.term(base); val cells = remember(t.from, Ac.load(me)) { Syllabus.of(base, Ac.load(me)) }; val done = Ac.done(vm.recs(Ac.LESSON)); val now = if (d in t.from..t.to) Campus.week(d) else 1; var open by rememberSaveable(t.zh) { mutableIntStateOf(now) }
    ScreenList {
        item(key = "h") { BackHead(cz("課綱", "Syllabus"), onBack) }
        item(key = "t") { LifaCard(accent = p.leaf) { Text(cz(t.zh, t.en), style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("${t.from.monthValue}/${t.from.dayOfMonth} – ${t.to.monthValue}/${t.to.dayOfMonth}・" + cz("${t.weeks} 週", "${t.weeks} weeks")); val n = cells.mapNotNull { it.lesson?.id }.distinct(); LifaProgressBar(if (n.isEmpty()) 0f else n.count { it in done } / n.size.toFloat(), Modifier.padding(top = 10.dp), color = p.leaf); Hint(cz("這學期 ${n.size} 課，上完 ${n.count { it in done }} 課。每門課怎麼算分，寫在那門課的「成績」。", "${n.size} lessons, ${n.count { it in done }} done. See Grade in each course for how it is marked."), Modifier.padding(top = 4.dp)); NookButton(if (ahead) cz("看現在這一期", "Current term") else cz("看下一期", "Next term"), { ahead = !ahead }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, small = true) } }
        (1..t.weeks).forEach { w -> val from = t.from.plusDays((w - 1) * 7L); val x = cells.filter { it.day >= from && it.day < from.plusDays(7) }; val ev = Campus.around(from).firstOrNull { it.kind in setOf("exam", "off", "fest") && it.from >= from && it.from < from.plusDays(7) }
            if (w == 1) item(key = "proj") { TermExtras(vm, t) }
            item(key = "w$w") { val ls = x.mapNotNull { it.lesson }.distinctBy { it.id }; LifaCard(accent = if (w == now && d in t.from..t.to) p.star else null, onClick = { open = if (open == w) 0 else w; SoundFx.play(Cue.PAGE) }) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(cz("第 $w 週", "Week $w"), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("${from.monthValue}/${from.dayOfMonth}" + (ev?.let { "・" + cz(it.zh, it.en) } ?: "")) }; if (ls.isNotEmpty()) TagChip("${ls.count { it.id in done }}/${ls.size}", icon = if (ls.all { it.id in done }) "check" else "book") }
                if (open == w) ls.forEach { a -> val c = Academy.course(a.course)!!; Row(Modifier.fillMaxWidth().padding(top = 9.dp).clip(RoundedCornerShape(16.dp)).background(p.surface2).clickable(role = Role.Button) { onLesson(a.id) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(if (a.id in done) "check" else c.icon, null, size = 22.dp); Text(cz(a.zh, a.en), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f).padding(start = 10.dp)); Hint(cz(c.zh, c.en)) } } } } }
    }
}

/** 聯絡簿：三行，寫完就放學。 */
@Composable
internal fun DaybookPage(vm: LifaViewModel, onBack: () -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.nightDay(); val all = vm.recs(DAYBOOK).sortedByDescending { it.id }; val r = all.firstOrNull { it.id == "ad_$d" }; val f = listOf("a", "b", "c").map { rememberDraft("db:$d:$it", r?.d(it).orEmpty()) }; val ask = listOf(cz("今天做完什麼", "What got done") to cz("一課、一筆、一張都算", "A lesson, a line, a sketch"), cz("卡在哪裡", "Where I got stuck") to cz("沒有就空著", "Leave empty if nowhere"), cz("明天第一件", "First thing tomorrow") to cz("會自己放進明天", "It goes into tomorrow by itself"))
    ScreenList {
        item(key = "h") { BackHead(cz("聯絡簿", "Day book"), onBack) }
        item(key = "w") { LifaCard { Text("${d.monthValue}/${d.dayOfMonth}（${"一二三四五六日"[d.dayOfWeek.value - 1]}）", style = MaterialTheme.typography.labelLarge, color = p.ink2); ask.forEachIndexed { i, (q, h) -> Text(q, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)); TeaField(f[i].value, { v -> f[i].value = v.take(80) }, h, Modifier.fillMaxWidth(), background = p.surface2) }
            NookButton(if (r == null) cz("交出去，放學", "Hand in and go home") else cz("更新", "Update"), { val x = f.map { it.value }; vm.exec { dayBook3(d, x[0], x[1], x[2]) }; SoundFx.play(Cue.DAY_END); if (r == null) vm.act("聯絡簿", "feather") { practiceSkill("sk_write", 6) }; listOf("a", "b", "c").forEach { Drafts.clear("db:$d:$it") } }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "check", big = true) } }
        if (r != null && r.d("back").isNotBlank()) item(key = "b") { Bubble(cz("學姊霖蘅", "Rainne"), r.d("back"), "I read your three lines. See you tomorrow.") }
        val old = all.filter { it.id != "ad_$d" }; if (old.isNotEmpty()) { item(key = "oh") { SectionHeader(cz("以前的", "Earlier")) }; old.take(30).forEach { x -> item(key = x.id) { LifaCard { Text(x.id.drop(8).replace("-", "/"), style = MaterialTheme.typography.labelLarge, color = p.ink2); listOf("a", "b", "c").mapNotNull { x.d(it).ifBlank { null } }.forEach { Text("・$it", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp)) }; if (x.d("back").isNotBlank()) Hint("霖蘅：${x.d("back")}", Modifier.padding(top = 6.dp)) } } } }
    }
}

/** 成績單：平時 40、期中 30、期末 30，加上職業實習學分。 */
@Composable
internal fun ReportPage(vm: LifaViewModel, onBack: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val x by produceState<Report?>(null, vm.recs(CLASSLOG).size, vm.recs(Ac.EXAM).size, vm.recs(Ac.LESSON).size) { value = vm.repo.report() }; val me = Ac.me(vm.recs(Ac.ME))
    ScreenList {
        item(key = "h") { BackHead(cz("成績單", "Report card"), onBack) }
        x?.let { r ->
            item(key = "t") { LifaCard(accent = p.leaf) { Text(me.title.ifBlank { "Everley" }, style = MaterialTheme.typography.headlineSmall, color = p.ink); Hint(cz("${r.term.zh}・平時 40、期中 30、期末 30", "${r.term.en} · 40 daily, 30 midterm, 30 final")); val all = r.marks.mapNotNull { it.total }; if (all.isNotEmpty()) BigNumber(grade(all.average()), Modifier.padding(top = 8.dp)) else Text(cz("上完這學期第一課，這裡就會有第一行。", "Finish one class and the first line appears."), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp)) } }
            item(key = "kn") { val rec = vm.recs(Ac.LESSON); val by = Know.entries.associateWith { k -> Academy.courses.sumOf { c -> c.lessons.count { l -> know(rec.firstOrNull { it.refId == l.id }) == k } } }; LifaCard { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Know.entries.forEach { k -> Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(p.mix(if (k == Know.YES) p.leaf else if (k == Know.NEAR) p.star else p.ice, 0.3f)).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text("${by[k]}", style = MaterialTheme.typography.headlineSmall, color = p.ink); Hint(cz(k.zh, k.en)) } } }; Hint(cz("課考過八成、又複習過一次，就算會了。", "Eighty percent plus one review counts as Got it."), Modifier.padding(top = 8.dp)) } }
            item(key = "cr") { val cr = credits(vm.recs(Ac.ATTEND)); LifaCard(accent = p.star) { Text(cz("學分 ${cr.values.sumOf { it / CREDIT }}", "Credits ${cr.values.sumOf { it / CREDIT }}"), style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(cz("一門課上滿 $CREDIT 節算一學分。只是收藏，文憑還是靠學力鑑定。", "$CREDIT classes make one credit. For the collection only; the diploma comes from the exam.")); cr.entries.sortedByDescending { it.value }.forEach { (c, n) -> Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(Campus.icon(c), null, size = 22.dp); Text(cz(Campus.name(c).first, Campus.name(c).second), style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.width(110.dp).padding(start = 8.dp), maxLines = 1); LifaProgressBar((n % CREDIT) / CREDIT.toFloat(), Modifier.weight(1f), color = hexColor(Campus.color(c)), height = 10.dp); Hint("$n／${(n / CREDIT + 1) * CREDIT}", Modifier.padding(start = 8.dp)) } } } }
            if (r.marks.isNotEmpty()) item(key = "m") { LifaCard { Row(Modifier.fillMaxWidth()) { Spacer(Modifier.weight(1f)); listOf(cz("平時", "Daily"), cz("期中", "Mid"), cz("期末", "Final"), cz("總評", "Grade")).forEach { Text(it, style = MaterialTheme.typography.labelMedium, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.width(48.dp)) } }
                r.marks.forEach { m -> Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(m.course.icon, null, size = 24.dp); Column(Modifier.weight(1f).padding(start = 8.dp)) { Text(cz(m.course.zh, m.course.en), style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis); Hint(cz("來了 ${m.came}／${m.held} 節", "${m.came} of ${m.held} classes")) }; listOf(m.daily, m.mid, m.fin, m.total).forEachIndexed { i, v -> Text(v?.let { grade(it) } ?: "—", style = if (i == 3) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium, color = if (v == null) p.ink3 else p.ink, textAlign = TextAlign.Center, modifier = Modifier.width(48.dp)) } } }
                Hint(cz("還沒考的不算進去，不會變成零分。", "Exams you haven't taken aren't counted as zero."), Modifier.padding(top = 10.dp)) } }
            item(key = "i") { LifaCard(accent = p.star) { Text(cz("職業實習", "Work placement"), style = MaterialTheme.typography.titleLarge, color = p.ink); Text(cz("白天在工作室 ${"%.0f".format(r.hours)} 小時，換到 ${r.credits} 學分。", "${"%.0f".format(r.hours)} studio hours, ${r.credits} credits."), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp)); LifaProgressBar(((r.hours % 36) / 36).toFloat(), Modifier.padding(top = 10.dp), color = p.star); Hint(cz("每 36 小時一學分。交了 ${r.works} 份作業，錯題畢業 ${r.solved} 題。", "One credit per 36 hours. ${r.works} assignments, ${r.solved} mistakes graduated."), Modifier.padding(top = 4.dp)) } }
            item(key = "pdf") { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { NookButton(cz("成績單存成 PDF", "Report as PDF"), { vm.exec { val f = TermBook.make(ctx, vm.repo, me.title.ifBlank { "Everley" }, r, false); ShareOut.send(ctx, f, "application/pdf", "成績單") } }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "scroll"); NookButton(cz("學期手冊：成績單、作品、收編出去的孩子", "Term book: report, artworks, adopted designs"), { vm.exec { val f = TermBook.make(ctx, vm.repo, me.title.ifBlank { "Everley" }, r, true); ShareOut.send(ctx, f, "application/pdf", "學期手冊") } }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "book") } }
        }
    }
}

/** 開學時寫的三句「如果……就……」，加上這學期的大專題。 */
@Composable
private fun TermExtras(vm: LifaViewModel, t: Campus.Term) {
    val p = LifaTheme.colors; val plan = Project.of(t); val id = "pj_${t.from}"; val r = vm.recs(Project.KIND).firstOrNull { it.id == id } ?: RecordEntity(id, Project.KIND, plan.zh, at = TimeUtil.nowIso()); var open by rememberSaveable { mutableStateOf(false) }; val n = plan.steps.indices.count { r.d("s$it") == "1" }
    val ifs = listOf("如果六點沒力氣" to "就只上第一節的 10 分鐘版", "如果聽不懂" to "就圈起來，寫在聯絡簿", "如果好幾天沒來" to "就直接上今天的課，不補")
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LifaCard(accent = p.star, onClick = { open = !open; SoundFx.play(Cue.PAGE) }) { Hint(cz("這學期的大專題", "Term project")); Text(cz(plan.zh, plan.en), style = MaterialTheme.typography.titleLarge, color = p.ink); LifaProgressBar(n / plan.steps.size.toFloat(), Modifier.padding(top = 8.dp), color = p.star); Hint(cz("$n／${plan.steps.size} 步，每一步都是一門課的作業", "$n of ${plan.steps.size} steps, each one a class assignment"), Modifier.padding(top = 4.dp))
            if (open) plan.steps.forEachIndexed { i, (c, s) -> val on = r.d("s$i") == "1"; Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(if (on) p.mix(p.leaf, 0.3f) else p.surface).clickable(role = Role.Checkbox) { vm.save(r.with("s$i" to if (on) "" else "1").copy(updatedAt = TimeUtil.nowIso())); SoundFx.play(if (on) Cue.TAP else Cue.CHECK); if (!on) vm.act(s, "star") { practiceSkill("sk_art", 15) } }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("check", null, size = 22.dp, tint = if (on) p.ink else p.ink3.copy(alpha = 0.35f)); Column(Modifier.padding(start = 10.dp)) { Hint(c); Text(s, style = MaterialTheme.typography.bodyLarge, color = p.ink) } } } }
        LifaCard { Text(cz("先說好：如果……就……", "If… then…"), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(cz("先決定好，累的時候就不用再想。", "Decide now so you don't have to when you're tired.")); val xs = ifs.mapIndexed { i, (a, b) -> rememberDraft("if:${t.from}:$i", r.d("i$i").ifBlank { "$a，$b" }) }; ifs.forEachIndexed { i, (a, b) -> TeaField(xs[i].value, { v -> xs[i].value = v.take(60) }, "$a，$b", Modifier.fillMaxWidth().padding(top = 8.dp), background = p.surface2) }
            NookButton(cz("說好了", "Agreed"), { vm.save(r.with(*xs.mapIndexed { i, x -> "i$i" to x.value }.toTypedArray()).copy(updatedAt = TimeUtil.nowIso()), "三句約定") }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "check") }
    }
}
