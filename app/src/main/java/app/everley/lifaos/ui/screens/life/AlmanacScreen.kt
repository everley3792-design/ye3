// File: app/src/main/java/app/everley/lifaos/ui/screens/life/AlmanacScreen.kt
package app.everley.lifaos.ui.screens.life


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
import androidx.compose.ui.unit.sp
import app.everley.lifaos.ui.screens.academy.cz
import app.everley.lifaos.ui.screens.academy.BackHead
import app.everley.lifaos.ui.theme.Fredoka
import java.time.LocalDate

private val MONTHS = listOf(
    Triple("一月", "January", "把燈點起來" to "Lighting the lamps"), Triple("二月", "February", "小屋貼上紅紙" to "Red paper on the door"), Triple("三月", "March", "她的生日，和第一次考試" to "Her birthday, and the first exams"),
    Triple("四月", "April", "下雨天也有彩蛋" to "Eggs in the rain"), Triple("五月", "May", "彩帶、流星、小幫手" to "Ribbons, meteors and a small helper"), Triple("六月", "June", "把半年掛起來展覽" to "Hanging up half a year"),
    Triple("七月", "July", "風、蟬聲和冰的東西" to "Wind, cicadas and cold drinks"), Triple("八月", "August", "滿湖的燈，和流星" to "A lake of lamps, and meteors"), Triple("九月", "September", "分一半月亮" to "Half a moon each"),
    Triple("十月", "October", "天黑得早一點" to "Dark a little earlier"), Triple("十一月", "November", "火旁邊的椅子" to "A chair by the fire"), Triple("十二月", "December", "把這一年放進盒子" to "Putting the year in a box"),
)
private val WD = listOf("一" to "Mon", "二" to "Tue", "三" to "Wed", "四" to "Thu", "五" to "Fri", "六" to "Sat", "日" to "Sun")
@Composable private fun place(w: Char) = when (w) { 'W' -> cz("島上", "Wonderland"); 'R' -> cz("現實", "Reality"); else -> cz("島上和現實", "Both worlds") }
@Composable private fun size(l: Char) = when (l) { 'S' -> cz("小", "Short"); 'M' -> cz("中", "Medium"); else -> cz("大", "Long") }
private fun md(d: LocalDate) = "${d.monthValue}/${d.dayOfMonth}"
@Composable private fun span(e: Almanac.Event) = md(e.from) + (if (e.to != e.from) "–" + (if (e.to.monthValue == e.from.monthValue) "${e.to.dayOfMonth}" else md(e.to)) else "") + "　" + cz("週${WD[e.from.dayOfWeek.value - 1].first}", WD[e.from.dayOfWeek.value - 1].second)

/** 年曆：和霖蘅一起過的一整年。每個活動都有一份作業，交的日子會看那幾天忙不忙。 */
@Composable
fun AlmanacScreen(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors; val d = TimeUtil.today(); val recs = vm.recs(Alm.KIND); val works = vm.recs(Ac.WORK); val set = recs.firstOrNull { it.id == Alm.SET }; Alm.apply(set)
    var page by rememberSaveable(scope.sub) { mutableStateOf(scope.sub) }; var month by rememberSaveable { mutableIntStateOf(if (d.year == Almanac.YEAR) d.monthValue else 1) }; var bday by remember { mutableStateOf(false) }; var showArt by rememberSaveable{mutableStateOf(false)}
    val mode=Ac.me(vm.recs(Ac.ME)).d("rhythmMode");val own = vm.rows("calendar_events") { it.calendarEventDao().observeAll() }; val all = remember(Almanac.her, Almanac.mine) { Almanac.all }; val dues = remember(all, own,mode) { Almanac.dues(all, Alm.load(own,mode)) }; val refs = remember(works) { works.map { it.refId }.toSet() }
    fun rec(k: String) = recs.firstOrNull { it.id == Alm.id(k) }
    all.firstOrNull { it.key == page }?.let { e -> androidx.activity.compose.BackHandler { page = "" }; AlmanacDay(vm, e, rec(e.key), works.firstOrNull { it.refId == Alm.ref(e.key) }, dues[e.key]) { page = "" }; return }
    val open: (String) -> Unit = { SoundFx.play(Cue.OPEN); page = it }
    ScreenList {
        item(key="school_year"){AcademicCalendarOverview(scope,month,all){month=it}}
        item(key="cover_switch"){NookButton(if(showArt)"收起插畫" else "本月插畫",{showArt=!showArt},Modifier.fillMaxWidth(),kind=ButtonKind.GHOST,icon="palette")}
        if(showArt)item(key = "cover") { val (z, e, t) = MONTHS[month - 1]
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp))) {
                androidx.compose.animation.Crossfade(month, animationSpec = tween(LifaTheme.motion.ms(260)), label = "cover") { m -> app.everley.lifaos.ui.art.MonthArt(m) }
                Row(Modifier.align(Alignment.TopStart).padding(12.dp).clip(RoundedCornerShape(50)).background(p.surface).padding(start = 16.dp, end = 18.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) { Text(cz(z, e), style = MaterialTheme.typography.titleLarge, color = p.ink); Text(cz(t.first, t.second), style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(start = 10.dp)) }
                if (month > 1) IconCircleButton("back", "上個月", { month--; SoundFx.play(Cue.PAGE) }, Modifier.align(Alignment.CenterStart).padding(8.dp), size = 44.dp, background = p.surface)
                if (month < 12) IconCircleButton("chev", "下個月", { month++; SoundFx.play(Cue.PAGE) }, Modifier.align(Alignment.CenterEnd).padding(8.dp), size = 44.dp, background = p.surface)
            }
        }
        val soon = all.filter { rec(it.key)?.state == "done" && !Alm.handed(it, rec(it.key), refs) }.sortedBy { dues[it.key]!!.day }.take(3)
        if (soon.isNotEmpty()) item(key = "soon") { LifaCard(accent = p.star) { Text(cz("桌上還有的作業", "On your desk"), style = MaterialTheme.typography.titleMedium, color = p.ink); soon.forEach { e -> val x = dues[e.key]!!
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(p.surface).clickable(role = Role.Button) { open(e.key) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("feather", null, size = 24.dp); Text(cz(e.zh, e.en), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f).padding(horizontal = 10.dp)); Text(if (x.day >= d) md(x.day) else cz("隨時", "Any time"), style = MaterialTheme.typography.labelLarge, color = p.ink2) } } } }
        item(key = "grid") { MonthGrid(month, d, all, { rec(it)?.state == "done" }, dues, open) }
        val selectedMonth=LocalDate.of(Almanac.YEAR,month,1)
        val l=all.filter{it.from<=selectedMonth.withDayOfMonth(selectedMonth.lengthOfMonth())&&it.to>=selectedMonth}
        item(key = "lh") { SectionHeader(cz("這個月一起做的 ${l.size} 件", "${l.size} things to do together")) }
        l.forEach { e -> item(key = e.key) { val r = rec(e.key); val ok = r?.state == "done"; val today = e.on(d); val x = dues[e.key]!!
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(if (today) p.mix(hexColor(e.cat.color), 0.28f) else p.surface).clickable(role = Role.Button) { open(e.key) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.width(50.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text("${e.from.dayOfMonth}", style = MaterialTheme.typography.headlineSmall, fontFamily = Fredoka, color = p.ink); Text(if (e.days > 1) cz("${e.days} 天", "${e.days} days") else cz("週${WD[e.from.dayOfWeek.value - 1].first}", WD[e.from.dayOfWeek.value - 1].second), style = MaterialTheme.typography.labelMedium, color = p.ink2) }
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(17.dp)).background(p.mix(hexColor(e.cat.color), 0.36f)), contentAlignment = Alignment.Center) { LifaIcon(e.icon, null, size = 28.dp) }
                Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(cz(e.zh, e.en), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("${cz(e.cat.zh, e.cat.en)}・${place(e.where)}・" + (if (Alm.handed(e, r, refs)) cz("作業交了", "handed in") else cz("作業 ${md(x.day)}", "due ${md(x.day)}"))) }
                if (ok) LifaIcon("check", "做過了", size = 22.dp, tint = p.leaf) else LifaIcon("chev", null, size = 18.dp, tint = p.ink3)
            } } }
        item(key = "set") { val n = recs.count { it.state == "done" }; ListRow(cz("兩個生日", "Two birthdays"), subtitle = cz("霖蘅 ${Almanac.her.replace("-", "/")}，你 ${Almanac.mine.replace("-", "/")}。日期不對可以改", "Rainne ${Almanac.her}, you ${Almanac.mine}. Tap to change"), icon = "cake", onClick = { bday = true }); if (n > 0) Hint(cz("已經一起做過 $n 件。錯過的不用補，想補也隨時可以。", "$n done together. Nothing missed needs catching up."), Modifier.padding(start = 8.dp, top = 8.dp)) }
    }
    if (bday) CrudSheet(cz("兩個生日", "Two birthdays"), listOf(FieldSpec.Date("her", "霖蘅的生日"), FieldSpec.Date("me", "你的生日")), mapOf("her" to "${Almanac.YEAR}-${Almanac.her}", "me" to "${Almanac.YEAR}-${Almanac.mine}"), onDismiss = { bday = false }, icon = "cake",
        onSave = { v -> val a = v.str("her").drop(5); val b = v.str("me").drop(5); if (a.length != 5 || b.length != 5) "日期還沒選好" else { vm.exec { setBirthday("her", a); setBirthday("me", b) }; null } })
}

/** 月曆：有事的那天印一個小圖示，要交作業的那天有一支小羽毛。 */
@Composable
private fun MonthGrid(month: Int, today: LocalDate, all: List<Almanac.Event>, done: (String) -> Boolean, dues: Map<String, Almanac.Due>, open: (String) -> Unit) {
    val p = LifaTheme.colors; val a = LocalDate.of(Almanac.YEAR, month, 1); val lead = a.dayOfWeek.value - 1; val n = a.lengthOfMonth(); val hand = remember(dues) { dues.values.map { it.day }.toSet() }
    LifaCard(padding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)) {
        Row { WD.forEach { (z, e) -> Text(cz(z, e.take(2)), style = MaterialTheme.typography.labelMedium, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) } }
        (0 until (lead + n + 6) / 7).forEach { w -> Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) { (0..6).forEach { k -> val x = w * 7 + k - lead + 1
            if (x !in 1..n) Spacer(Modifier.weight(1f)) else { val day = a.withDayOfMonth(x); val e = all.firstOrNull { it.on(day) }; val now = day == today
                Column(Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(16.dp)).background(if (e != null) p.mix(hexColor(e.cat.color), if (done(e.key)) 0.16f else 0.34f) else Color.Transparent).then(if (now) Modifier.border(2.5.dp, p.ink2, RoundedCornerShape(16.dp)) else Modifier).then(if (e != null) Modifier.clickable(role = Role.Button, onClickLabel = cz(e.zh, e.en)) { open(e.key) } else Modifier).padding(top = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$x", style = MaterialTheme.typography.labelMedium, fontFamily = Fredoka, color = if (e != null) p.ink else p.ink2); if (e != null) LifaIcon(if (done(e.key)) "check" else e.icon, cz(e.zh, e.en), size = 22.dp) else if (day in hand) LifaIcon("feather", cz("有作業要交", "Assignment due"), size = 16.dp, tint = p.ink3) } } } } }
    }
}

private val RUBRIC = listOf(Triple("內容", "Content", "回答了題目，有自己的例子" to "Answers the question with your own example"), Triple("根據", "Evidence", "分得清楚史料、傳統和自己的感受" to "Keeps evidence, tradition and feeling apart"), Triple("語言", "Language", "英文句子唸過一遍，聽起來順" to "Read aloud once; it flows"), Triple("反思", "Reflection", "寫了一個還不確定的地方" to "Names one thing you're unsure of"))

/** 一天：活動、英文一句、作業；考試那幾天多一張考卷。 */
@Composable
private fun AlmanacDay(vm: LifaViewModel, e: Almanac.Event, r0: RecordEntity?, work: RecordEntity?, due: Almanac.Due?, onBack: () -> Unit) {
    val p = LifaTheme.colors; val r = r0 ?: RecordEntity(Alm.id(e.key), Alm.KIND, e.zh, at = TimeUtil.nowIso()); val ok = r.state == "done"; val color = hexColor(e.cat.color); val d = TimeUtil.today(); var note by rememberDraft("alm:${e.key}", r.body); var home by rememberDraft("almw:${e.key}", r.d("work")); var hand by remember { mutableStateOf(false) }
    fun keep(x: RecordEntity) { vm.save(x.copy(title = e.zh, updatedAt = TimeUtil.nowIso())) }; val pic = app.everley.lifaos.ui.components.rememberPhotoPick(1f) { u -> keep(r.copy(images = r.images + u)) }; val given = Alm.handed(e, r, if (work != null) setOf(work.refId) else emptySet())
    ScreenList {
        item(key = "h") { BackHead(cz(e.zh, e.en), onBack) }
        item(key = "top") { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(p.mix(color, if (p.isDark) 0.30f else 0.26f)).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(64.dp).clip(RoundedCornerShape(23.dp)).background(p.surface), contentAlignment = Alignment.Center) { LifaIcon(e.icon, null, size = 42.dp) }; Column(Modifier.weight(1f).padding(start = 14.dp)) { Text(span(e), style = MaterialTheme.typography.titleLarge, color = p.ink); Row(Modifier.padding(top = 5.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { TagChip(cz(e.cat.zh, e.cat.en), accent = color); TagChip(place(e.where), icon = when (e.where) { 'W' -> "companion"; 'R' -> "home"; else -> null }) } } }
            Text(cz(e.act, e.actEn), style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 29.sp), color = p.ink, modifier = Modifier.padding(top = 14.dp)) } }
        item(key = "say") { LifaCard { Hint(cz("今天的一句英文", "Today's sentence")); Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) { Text(e.say, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); Spacer(Modifier.width(10.dp)); SayButton(e.say) } } }
        if (e.exam) { item(key = "xh") { SectionHeader(cz("想一想", "To think about")) }
            e.asks.forEachIndexed { i, (z, en) -> item(key = "q$i") { var t by rememberDraft("almq:${e.key}:$i", r.d("a$i")); LifaCard { Row { Text("${i + 1}", style = MaterialTheme.typography.titleLarge, fontFamily = Fredoka, color = p.inkOf(color)); Text(cz(z, en), style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f).padding(start = 10.dp)); if (z.none { it.code > 0x2E80 }) SayButton(z, 40.dp) }
                TeaField(t, { t = it }, cz("寫在這裡，寫一半也會記得", "Write here; drafts are kept"), Modifier.fillMaxWidth().padding(top = 10.dp), lines = 4, background = p.surface2); if (t.trim() != r.d("a$i") && t.isNotBlank()) NookButton(cz("收好這題", "Keep this answer"), { keep(r.with("a$i" to t.trim())); SoundFx.play(Cue.SAVE) }, Modifier.padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "check", small = true) } } }
            item(key = "rub") { val tick = r.d("tick").split(',').filter { it.isNotBlank() }.toSet(); LifaCard { Text(cz("自己先看一遍", "Mark it yourself first"), style = MaterialTheme.typography.titleMedium, color = p.ink); RUBRIC.forEachIndexed { i, (z, en, s) -> val on = "$i" in tick; Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(if (on) p.mix(p.leaf, 0.28f) else p.surface2).clickable(role = Role.Checkbox) { SoundFx.play(if (on) Cue.UNCHECK else Cue.CHECK); keep(r.with("tick" to (if (on) tick - "$i" else tick + "$i").joinToString(","))) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(if (on) "check" else "plus", null, size = 20.dp, tint = p.ink2); Column(Modifier.padding(start = 10.dp)) { Text(cz(z, en), style = MaterialTheme.typography.titleSmall, color = p.ink); Hint(cz(s.first, s.second)) } } } } } }
        item(key = "done") { LifaCard(accent = if (ok) p.leaf else null) { Text(if (ok) cz("做過了", "Done") else cz("做完之後，留一句", "When you're done, leave a line"), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(cz("霖蘅說了什麼、你看到什麼，一句就好。不寫也可以。", "Something she said, something you saw. Optional."), Modifier.padding(top = 2.dp)); TeaField(note, { note = it }, cz("那天的一句話", "One line about it"), Modifier.fillMaxWidth().padding(top = 10.dp), lines = 2, background = p.surface2)
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { if (ok) NookButton(cz("取消", "Undo"), { keep(r.copy(state = "")) }, kind = ButtonKind.GHOST, small = true); NookButton(if (ok) cz("更新這句", "Update") else cz("一起做完了", "We did it"), { val first = !ok; keep(r.copy(state = "done", body = note.trim())); Drafts.clear("alm:${e.key}"); if (first) { SoundFx.play(Cue.STAMP); vm.act(e.zh, e.icon) { val also = if (e.on(d)) joinDay("alm", text = note.trim()) else emptyList(); practiceSkill(if (e.cat.id == "english" || e.cat.id == "write") "sk_lang" else "sk_star", if (e.exam) 30 else 16).also { g -> if (also.isNotEmpty()) g.notes += also.joinToString("、") + "也一起算進去了" } } } }, Modifier.weight(1f), kind = if (ok) ButtonKind.SOFT else ButtonKind.LEAF, icon = "check") } } }
        item(key = "work") { LifaCard(accent = if (given) p.leaf else p.star) { Row(verticalAlignment = Alignment.CenterVertically) { Text(cz("自主練習", "Optional practice"), style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); TagChip(size(e.level)); Spacer(Modifier.width(6.dp)); if (due != null) TagChip(if (due.day < d && !given) cz("隨時都能交", "Any time") else cz("${md(due.day)} 交", "Due ${md(due.day)}"), icon = "calendar", accent = p.star) }
            if (due?.early == true && !given) Hint(cz("建議 ${md(due.day)} 有空再做，也可以略過。", "Try ${md(due.day)} if you have time, or skip it."), Modifier.padding(top = 4.dp))
            Text(cz(e.task, e.taskEn), style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp), color = p.ink, modifier = Modifier.padding(top = 8.dp))
            if (r.images.isNotEmpty()) Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { r.images.forEachIndexed { i, u -> Pic(u, Modifier.size(96.dp).clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button) { Viewer.show(r.images, i) }, edge = 260) } }
            if (e.cat.staff.isNotBlank()) NookButton(if (work != null) cz("再交一份", "Hand in another") else cz("寫這份作業", "Write it"), { hand = true }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = if (given) ButtonKind.SOFT else ButtonKind.LEAF, icon = "feather")
            else { TeaField(home, { home = it }, cz("寫在這裡，或貼一張照片", "Write here, or add a photo"), Modifier.fillMaxWidth().padding(top = 10.dp), lines = 4, background = p.surface); Hint(cz("這份只留在手機裡，不會傳給任何人。", "This stays on your phone."), Modifier.padding(top = 4.dp)); Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton(cz("放圖", "Picture"), { pic() }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "image"); NookButton(cz("收好", "Hand in"), { val first = r.d("work").isBlank(); keep(r.with("work" to home.trim(), "workAt" to TimeUtil.nowIso())); Drafts.clear("almw:${e.key}"); if (first) vm.act("交作業", "feather") { practiceSkill("sk_write", 14) } }, Modifier.weight(1.2f), kind = ButtonKind.LEAF, icon = "check", enabled = home.isNotBlank() && home.trim() != r.d("work")) } } } }
        if (hand) item(key = "hand") { app.everley.lifaos.ui.screens.academy.HandIn(vm, cz(e.zh, e.en), cz(e.task, e.taskEn), Alm.ref(e.key), e.cat.staff) { hand = false } }
    }
}
