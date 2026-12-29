// File: app/src/main/java/app/everley/lifaos/ui/screens/common/FirstSteps.kt
package app.everley.lifaos.ui.screens.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.Campus
import app.everley.lifaos.data.local.entity.CalendarEventEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.academy.cz
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

/** 帶路的一步。[done] 從真的資料看出來，不用自己打勾；[route] 空白代表就在這一頁。 */
class Step(val zh: String, val en: String, val why: String, val whyEn: String, val route: String, val done: Boolean)

/**
 * 第一次走一遍：選課、接案、考試、發售。一次只把一步講清楚，做到了自己往下走。
 * 走完或按「我會了」就收起來，之後在燈泡裡可以再叫出來。
 */
object FirstWalk {
    const val KIND = "first_walk"
    const val SCHOOL = "school"; const val JOB = "job"; const val EXAM = "exam"; const val LAUNCH = "launch"
    val names = mapOf(SCHOOL to ("第一次上學" to "Your first week"), JOB to ("第一件委託" to "Your first commission"), EXAM to ("第一次考試週" to "Your first exam week"), LAUNCH to ("第一次發售" to "Your first launch"))
    fun closed(l: List<RecordEntity>, id: String) = l.any { it.id == "fw_$id" && it.state == "over" }
}

@Composable
private fun rememberSteps(vm: LifaViewModel, id: String): List<Step>? = when (id) {
    FirstWalk.SCHOOL -> {
        val me = Ac.me(vm.recs(Ac.ME)); val less = vm.recs(Ac.LESSON).any { it.state == "done" }; val work = vm.recs(Ac.WORK).isNotEmpty(); val rec = vm.recs(Ac.LESSON).any { it.num2 >= 2 } || vm.recs(Miss.KIND).any { it.num2 >= 1 }
        listOf(
            Step("把課選好", "Choose your courses", "五門核心已經排好了，你只要挑選修和社團。選錯了隨時能改。", "The five core courses are set. Pick electives and clubs; you can change them any time.", "academy/enroll", me.d("enrolled").isNotBlank()),
            Step("上完一節課", "Finish one class", "一節分成幾小段，看完一段就按下一段。中途走開，回來會停在原地。", "A class comes in short parts. Leave halfway and it waits for you.", "academy/course", less),
            Step("交一份作業", "Hand in one assignment", "每一課最後都有一題，寫三句也算交。", "Each lesson ends with a task. Three sentences count.", "academy/work", work),
            Step("回來複習一次", "Come back to review once", "隔一天再想一次，記得最久。題目都幫你排好了。", "Recalling it a day later makes it last. The questions are ready.", "academy/review", rec),
        )
    }
    FirstWalk.JOB -> {
        val l = vm.rows("bounties") { it.bountyDao().observeAll() }.filter { !it.sample && it.kind != "creative" }
        listOf(
            Step("把第一則詢問丟進來", "Drop in the first enquiry", "有人問就先記，價錢和細節之後再補。", "Someone asked? Note it now; price and details can wait.", "atelier/case", l.isNotEmpty()),
            Step("算一個價錢", "Work out a price", "報價單會把修改次數、商用、急件都算進去，算完可以直接複製給對方。", "The quote covers revisions, commercial use and rush, ready to copy.", "desk", l.any { it.priceTwd > 0 }),
            Step("收到訂金再開始畫", "Start once the deposit arrives", "在案件裡按「收到訂金」，日期就開始算，也會出現在日曆。", "Tap “deposit received” and the dates start and appear in your calendar.", "bounty", l.any { it.depositPaid }),
            Step("交件，結案", "Deliver and close", "交件前有一張檢查表。結案寫三行，下次報價就有根據。", "There's a checklist before delivery. Three closing lines help your next quote.", "bounty", l.any { it.sealedAt.isNotBlank() }),
        )
    }
    FirstWalk.EXAM -> {
        val d = TimeUtil.today(); val term = Campus.school(d); val ex = vm.recs(Ac.EXAM).filter { runCatching { LocalDate.parse(it.at.take(10)) >= term.from }.getOrDefault(false) }; val week = Campus.around(d).filter { it.kind == "exam" && it.from in term.from..term.to && it.to >= d }.minByOrNull { it.from }
        if (week == null || TimeUtil.daysBetween(d, week.from) > 21) null else listOf(
            Step("寫一次週小考", "Take one weekly quiz", "題型和期中一樣，只有十分鐘。錯的會自己進錯題本。", "Same question types as the midterm in ten minutes. Mistakes are kept for you.", "", ex.any { it.tag == "wq" }),
            Step("把錯題再走一輪", "Go through your mistakes", "不用整本重讀，先看忘掉的那幾題。", "No need to reread everything; start with what slipped.", "academy/review", vm.recs(Miss.KIND).let { m -> m.any { it.num2 >= 1 } || (m.isEmpty() && ex.any { it.tag == "wq" }) }),
            Step("考第一科", "Sit the first paper", "一晚只有一科，18:00 開始。寫不完會留著，兩週內都能補考。", "One paper a night from 18:00. You can finish later or make it up within two weeks.", "", ex.any { it.tag == "mid" || it.tag == "fin" }),
        )
    }
    else -> {
        val ds = vm.recs(Rec.DESIGN).filter { !it.title.startsWith("例") }; val la = vm.recs(St.LAUNCH)
        listOf(
            Step("放一隻設計進來", "Add one design", "先有編號就好，名字和故事可以晚點取。", "A number is enough; the name and story can come later.", "batch", ds.isNotEmpty()),
            Step("放上圖", "Add the picture", "圖放好，販售圖、貼文和圖鑑都會自己用它。", "Sale sheets, posts and the museum will all use it.", "batch", ds.any { it.images.isNotEmpty() }),
            Step("排一次發售", "Schedule a launch", "選結標那天，預告、開標、提醒會倒推出來，一起進日曆。", "Pick the closing day; teasers and reminders are worked out for you.", "atelier/launch", la.isNotEmpty()),
            Step("結標，把孩子送出門", "Close and hand over", "成交後照著按：匯款資訊、收款、交件。沒賣出去就回到架上，下次再見。", "After the sale just follow the buttons. Unsold ones return to the shelf.", "atelier/launch", la.any { it.state == "over" } || ds.any { it.state == "賣出" }),
        )
    }
}

/** 這張卡現在要不要出現。列表先問這一句，才不會留一格空白 */
@Composable
fun walkOn(vm: LifaViewModel, id: String): Boolean { val shut = vm.recs(FirstWalk.KIND); return !FirstWalk.closed(shut, id) && rememberSteps(vm, id)?.any { !it.done } == true }
@Composable
fun aheadOn(vm: LifaViewModel): Boolean { val d = TimeUtil.today(); val shut = vm.recs(FirstWalk.KIND); return d.dayOfWeek.value == 7 && shut.none { it.id == "wa_$d" } }

/** 第一次走一遍的那張卡：四個小點、現在這一步、一顆鈕。 */
@Composable
fun FirstSteps(vm: LifaViewModel, id: String, open: (String) -> Unit) {
    val shut = vm.recs(FirstWalk.KIND); if (FirstWalk.closed(shut, id)) return
    val l = rememberSteps(vm, id) ?: return; val at = l.indexOfFirst { !it.done }; if (at < 0) return
    val p = LifaTheme.colors; val s = l[at]; val campus = id == FirstWalk.SCHOOL || id == FirstWalk.EXAM; val say: (String, String) -> String = { a, b -> if (campus) cz(a, b) else a }; val name = FirstWalk.names[id] ?: return
    fun over() { vm.exec { save(RecordEntity("fw_$id", FirstWalk.KIND, state = "over", at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso())) } }
    LifaCard(accent = p.star) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("compass", null, size = 34.dp); Spacer(Modifier.width(10.dp))
            Text(say(name.first, name.second), style = MaterialTheme.typography.titleMedium, color = p.ink2, modifier = Modifier.weight(1f))
            NookButton(say("我會了", "Got it"), { SoundFx.play(Cue.SHEET_DOWN); over() }, kind = ButtonKind.GHOST, small = true)
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            l.forEachIndexed { i, x ->
                Box(Modifier.size(if (i == at) 34.dp else 26.dp).clip(CircleShape).background(if (x.done) p.leaf else if (i == at) p.star else p.surface2), contentAlignment = Alignment.Center) {
                    if (x.done) LifaIcon("check", say("做到了", "Done"), size = 12.dp, tint = Color.White) else Text("${i + 1}", fontFamily = Fredoka, style = MaterialTheme.typography.titleSmall, color = if (i == at) Color(0xFF5A4520) else p.ink)
                }
                if (i < l.lastIndex) Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(if (x.done) p.leaf else p.surface2))
            }
        }
        Text(say(s.zh, s.en), style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 12.dp))
        Text(say(s.why, s.whyEn), style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 4.dp))
        if (s.route.isNotBlank()) NookButton(say("帶我去", "Take me there"), { SoundFx.play(Cue.OPEN); open(s.route) }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "chev")
    }
}

/** 星期日：下週先看這裡。只挑會影響安排的幾件，其他留在日曆。 */
@Composable
fun WeekAhead(scope: AppScope) {
    val d = TimeUtil.today(); if (d.dayOfWeek.value != 7) return
    val vm = scope.vm; val p = LifaTheme.colors; val key = "wa_$d"; val shut = vm.recs(FirstWalk.KIND); if (shut.any { it.id == key }) return
    val from = d.plusDays(1); val to = d.plusDays(7); var l by remember(d) { mutableStateOf<List<CalendarEventEntity>?>(null) }
    LaunchedEffect(d) { vm.exec { val x = timeline(from, to); l = x } }
    val all = l ?: return
    fun has(e: CalendarEventEntity, s: String) = e.id.startsWith(Agenda.TAG + s)
    val classes = all.count { has(it, "class_") }; val hw = all.filter { has(it, "hw_") }; val off = generateSequence(from) { it.plusDays(1) }.takeWhile { it <= to }.mapNotNull { x -> Campus.holiday(x)?.let { h -> x to h.zh } }.toList()
    val big = all.filter { e -> has(e, "campus_") || has(e, "due_") || has(e, "launch_") || has(e, "bday_") || has(e, "visit") || has(e, "alm_") || (!Agenda.mine(e) && e.repeatDays == 0) }.distinctBy { it.title }.sortedBy { e -> when { has(e, "due_") || has(e, "launch_") -> 0; has(e, "campus_") -> 1; !Agenda.mine(e) -> 2; else -> 3 } }.take(4).sortedBy { it.date + it.time }
    LifaCard(accent = p.ice) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("calendar", null, size = 36.dp); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) { Text("下週先看這裡", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("${from.monthValue}/${from.dayOfMonth}–${to.monthValue}/${to.dayOfMonth}") }
            IconCircleButton("x", "這週收起來", { SoundFx.play(Cue.SHEET_DOWN); vm.exec { save(RecordEntity(key, FirstWalk.KIND, state = "over", at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso())) } }, size = 44.dp, background = Color.Transparent, tint = p.ink3)
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Triple("節課", classes, "academy"), Triple("份作業", hw.size, "academy/work"), Triple("天放假", off.size, "calendar")).forEach { (n, v, to2) ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(p.surface2).clickable(role = Role.Button) { SoundFx.play(Cue.OPEN); scope.open(to2) }.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text("$v", fontFamily = Fredoka, style = MaterialTheme.typography.headlineSmall, color = p.ink); Text(n, style = MaterialTheme.typography.labelMedium, color = p.ink2) }
            }
        }
        val names = listOf("一", "二", "三", "四", "五", "六", "日")
        big.forEach { e -> val x = runCatching { LocalDate.parse(e.date) }.getOrNull() ?: return@forEach
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button) { SoundFx.play(Cue.OPEN); scope.open(if (Agenda.mine(e)) Agenda.route(e).ifBlank { "calendar" } else "calendar") }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(14.dp)).background(p.mix(hexColor(e.colorHex), 0.4f)), contentAlignment = Alignment.Center) { Text(names[x.dayOfWeek.value - 1], style = MaterialTheme.typography.titleMedium, color = p.ink) }
                Text(e.title, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f).padding(horizontal = 11.dp)); if (e.time.isNotBlank()) Text(e.time, fontFamily = Fredoka, style = MaterialTheme.typography.bodyMedium, color = p.ink2)
            }
        }
        off.groupBy { it.second }.forEach { (h, l) -> val a = l.first().first; val b = l.last().first; val on = if (a == b) "${a.monthValue}/${a.dayOfMonth}" else "${a.monthValue}/${a.dayOfMonth}–${b.monthValue}/${b.dayOfMonth}"; Hint("$on $h，不用上課也不用上班。", Modifier.padding(top = 8.dp)) }
        if (big.isEmpty() && off.isEmpty()) Hint("下週很平常，照作息走就好。", Modifier.padding(top = 8.dp))
    }
}
