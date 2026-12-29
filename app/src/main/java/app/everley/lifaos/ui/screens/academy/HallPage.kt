// File: app/src/main/java/app/everley/lifaos/ui/screens/academy/HallPage.kt
package app.everley.lifaos.ui.screens.academy

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.CalendarEventEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.art.Face
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.island.WindowScene
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

/** 走廊：宿舍、公布欄、校刊、導師信、置物櫃。都是看一眼的東西，沒有一樣要打勾。 */
@Composable
internal fun HallPage(vm: LifaViewModel, me: RecordEntity, open: (String) -> Unit, onBack: () -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); val w = SchoolDaily.week(d); val house = SchoolDaily.house(me.d("house")); var quiz by rememberSaveable { mutableStateOf(false) }; var paper by rememberSaveable { mutableStateOf(0) }; val mon = TimeUtil.weekStart(d)
    fun inWeek(at: String) = TimeUtil.dateOf(at)?.let { it >= mon && it <= d } == true
    val less = vm.recs(Ac.LESSON).count { it.state == "done" && inWeek(it.at) }; val work = vm.recs(Ac.WORK).count { inWeek(it.at) }; val club = vm.recs(Ac.CLUB).count { inWeek(it.at) }; val came = vm.recs(Ac.ATTEND).count { it.state == "done" && inWeek(it.at) }
    var soon by remember(d) { mutableStateOf<List<CalendarEventEntity>>(emptyList()) }; LaunchedEffect(d) { vm.exec { soon = timeline(d, d.plusDays(10)).filter { e -> listOf("campus_", "tw_", "isle_").any { e.id.startsWith(Agenda.TAG + it) } || (e.id.startsWith(Agenda.TAG + "hw_") && e.date <= d.plusDays(3).toString()) }.distinctBy { it.title }.take(6) } }
    if (quiz) HouseQuiz({ quiz = false }) { h -> vm.save(me.with("house" to h.id).copy(updatedAt = TimeUtil.nowIso())); SoundFx.play(Cue.FANFARE) }
    if (paper > 0) SchoolDaily.papers(d).firstOrNull { it.n == paper }?.let { x -> PaperSheet(x) { paper = 0 } }
    ScreenList {
        item(key = "h") { BackHead(cs("走廊", "The hallway"), onBack) }
        // 宿舍：這週一起做的事。同學的份會自己亮，你做的課、作業、社團也算一盞
        if (house == null) item(key = "house0") { LifaCard(accent = p.star) { Text(cs("你住哪一院？", "Which house is yours?"), style = MaterialTheme.typography.titleLarge, color = p.ink); Text(cs("六個小問題，沒有對錯，之後也能換。", "Six small questions. No wrong answers, and you can move later."), style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 4.dp)); NookButton(cs("去分宿舍", "Find my house"), { SoundFx.play(Cue.OPEN); quiz = true }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "home") } }
        else item(key = "house") {
            val task = SchoolDaily.shared[Math.floorMod(w - 1, SchoolDaily.shared.size)]; val lit = (d.dayOfWeek.value + 1 + minOf(4, less + work + club)).coerceAtMost(12)
            LifaCard(accent = hexColor(house.color)) {
                HouseFront(hexColor(house.color), lit, Modifier.fillMaxWidth().height(172.dp).clip(RoundedCornerShape(24.dp)))
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(cs(house.zh, house.en), style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(cs("${house.pet}的那一院。霖蘅住你樓上", "The house of ${house.petEn}. Rainne lives upstairs")) }; NookButton(cs("換一院", "Move"), { quiz = true }, kind = ButtonKind.GHOST, small = true) }
                Text(cs(house.about, house.aboutEn), style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 6.dp))
                Text(cs("這週一起做", "Together this week"), style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 14.dp)); Text(cs(task.first, task.second), style = MaterialTheme.typography.titleMedium, color = p.ink)
                Hint(cs(if (lit >= 12) "十二扇窗都亮了，今晚交誼廳有熱可可" else "亮了 $lit 扇窗。你上課、交作業、去社團，都會多亮一盞", if (lit >= 12) "All twelve windows are lit. Cocoa in the common room tonight" else "$lit windows lit. Your classes, homework and clubs each light one"), Modifier.padding(top = 4.dp))
            }
        }
        // 公布欄
        item(key = "bh") { SectionHeader(cs("公布欄", "Notice board")) }
        item(key = "board") {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(p.mix(Color(0xFFC79A63), if (p.isDark) 0.35f else 0.6f)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (soon.isEmpty()) Pinned(p.star, cs("這幾天沒有公告", "Nothing pinned"), cs("走廊很安靜，可以慢慢走。", "The hallway is quiet. Take your time.")) {}
                soon.forEachIndexed { i, e -> val x = runCatching { LocalDate.parse(e.date) }.getOrDefault(d); Pinned(hexColor(e.colorHex), e.title, "${x.monthValue}/${x.dayOfMonth}" + (if (e.time.isNotBlank()) " ${e.time}" else "") + if (e.endDate.isNotBlank()) "–${e.endDate.drop(5).replace("-0", "/").replace('-', '/').removePrefix("0")}" else "", if (i % 2 == 0) -0.6f else 0.7f) { open(Agenda.route(e).ifBlank { "calendar" }) } }
            }
        }
        // 校刊
        item(key = "ph") { SectionHeader(cs("鐘樓報", "The Belfry")) }
        if (w == 0) item(key = "p0") { LifaCard { Text(cs("第一期等開學那週出刊。亞瑟正在找不會漏水的筆。", "Issue one comes out in the first week of class. Arthur is looking for a pen that doesn't leak."), style = MaterialTheme.typography.bodyLarge, color = p.ink) } }
        else {
            val x = SchoolDaily.papers(d).first { it.n == w }
            item(key = "p") { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.PAGE); paper = w }.padding(18.dp)) { Masthead(x.n); Text(cs(x.zh, x.en), style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(top = 12.dp)); Text(cs(x.text, x.textEn), style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 6.dp)); Hint(cs("打開這一期", "Open this issue"), Modifier.padding(top = 8.dp)) } }
            if (w > 1) item(key = "old") { Row(Modifier.fillMaxWidth().sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { (w - 1 downTo 1).forEach { n -> NookButton(cs("第 $n 期", "No. $n"), { SoundFx.play(Cue.PAGE); paper = n }, kind = ButtonKind.SOFT, small = true) } } }
        }
        // 導師信
        item(key = "lh") { SectionHeader(cs("導師的信", "From your adviser")) }
        item(key = "l") { val l = SchoolDaily.letters(d)[(w - 1).coerceIn(0, 15)]; LifaCard(accent = hexColor(School.adviser.color)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Face(School.adviser.id, hexColor(School.adviser.color), Modifier.size(48.dp)); Spacer(Modifier.width(12.dp)); Text(cs("給 ${me.title.ifBlank { "Everley" }}", "Dear ${me.title.ifBlank { "Everley" }}"), style = MaterialTheme.typography.titleMedium, color = p.ink) }
            Text(cs(l.first, l.second), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 10.dp))
            val did = listOfNotNull(if (came > 0) cs("來了 $came 節課", "came to $came classes") else null, if (work > 0) cs("交了 $work 份作業", "handed in $work pieces of work") else null, if (club > 0) cs("去了社團", "went to your club") else null)
            Text(if (did.isEmpty()) cs("這週還沒見到你也沒關係，位子留著。", "I haven't seen you yet this week, and that's fine. Your seat is kept.") else cs("這週你${did.joinToString("，")}，我都看到了。", "This week you ${did.joinToString(", ")}. I noticed."), style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 8.dp)); Text(cs(School.adviser.short, School.adviser.en), style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.align(Alignment.End).padding(top = 6.dp))
        } }
        item(key = "plan") { val x = SchoolDaily.plans[d.monthValue - 1]; val key = "td_plan_${d.year}_${d.monthValue}"; val got = vm.recs(Rec.TODO).any { it.id == key }; LifaCard {
            Hint(cs("${d.monthValue} 月談一件出國的事", "This month's talk about studying abroad")); Text(cs(x.zh, x.en), style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 2.dp)); Text(cs(x.text, x.textEn), style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 6.dp))
            if (got) TagChip(cs("放進小事了", "Added to your to-dos"), icon = "check", accent = p.leaf, modifier = Modifier.padding(top = 10.dp)) else NookButton(cs(x.todo, x.todoEn), { val now = TimeUtil.nowIso(); vm.save(RecordEntity(key, Rec.TODO, cs(x.todo, x.todoEn), tag = "globe", at = now, updatedAt = now, data = mapOf("day" to TimeUtil.nightDay().toString())), cs("放進今天了", "Added to today")) }, Modifier.padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "plus")
            if (d.monthValue == 3) Hint(cs("SAT 秋季的日期是主辦單位先公布的預計日期，報名前再看一次。", "Autumn SAT dates are the board's anticipated dates; check again before you register."), Modifier.padding(top = 8.dp))
        } }
        // 置物櫃
        item(key = "kh") { SectionHeader(cs("置物櫃", "Your locker")) }
        item(key = "k") { val today = Ac.day(d, me, vm.recs(Ac.SWAP)).map { it.course }.filter { Academy.course(it) != null }.distinct(); val n = SchoolDaily.notes[Math.floorMod(d.toEpochDay(), SchoolDaily.notes.size.toLong()).toInt()]; val who = School.mates.firstOrNull { it.id == n.first }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.mix(p.mint, 0.3f)).padding(16.dp)) {
                if (who != null) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp, 18.dp, 18.dp, 18.dp)).background(p.mix(p.star, 0.4f)).padding(14.dp)) { Text(cs(n.second, n.third), style = MaterialTheme.typography.titleMedium, color = p.ink); Text(cs(who.short, who.en), style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.align(Alignment.End)) }
                Text(if (today.isEmpty()) cs("今天沒有課，架子是空的", "No classes today; the shelf is empty") else cs("今天要拿的書", "Books for today"), style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp))
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) { today.forEachIndexed { i, c -> Column(Modifier.weight(1f).height((92 + (i * 37) % 26).dp).clip(RoundedCornerShape(12.dp, 12.dp, 4.dp, 4.dp)).background(p.mix(hexColor(Campus.color(c)), 0.55f)).clickable(role = Role.Button) { SoundFx.play(Cue.OPEN); open("academy/$c") }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) { LifaIcon(Campus.icon(c), null, size = 28.dp); Text(cs(Campus.name(c).first, Campus.name(c).second), style = MaterialTheme.typography.labelMedium, color = p.ink, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) } } }
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(p.mix(p.mint, 0.6f)))
            }
        }
    }
}

/** 宿舍的正面：十二扇窗，亮幾扇看這週一起做了多少。天空照真的時間和天氣。 */
@Composable
private fun HouseFront(c: Color, lit: Int, modifier: Modifier) {
    val p = LifaTheme.colors; val (w, season) = app.everley.lifaos.ui.art.skyNow()
    Box(modifier) {
        WindowScene(w, season, Modifier.fillMaxSize())
        Canvas(Modifier.fillMaxSize()) {
            val gw = size.width; val gh = size.height; val wall = lerp(Color(0xFFFFF1DC), c, if (p.isDark) 0.35f else 0.16f); val roof = lerp(c, Color(0xFF5A4632), 0.18f); val x0 = gw * 0.16f; val x1 = gw * 0.84f; val top = gh * 0.34f
            drawRect(lerp(Color(0xFF9CC98A), Color.Black, if (p.isDark) 0.35f else 0f), Offset(0f, gh * 0.9f), Size(gw, gh * 0.1f))
            drawRoundRect(wall, Offset(x0, top), Size(x1 - x0, gh * 0.58f), CornerRadius(10f))
            drawPath(Path().apply { moveTo(x0 - gw * 0.04f, top + 4f); lineTo(gw * 0.27f, gh * 0.12f); lineTo(gw * 0.73f, gh * 0.12f); lineTo(x1 + gw * 0.04f, top + 4f); close() }, roof)
            drawRect(roof, Offset(gw * 0.63f, gh * 0.03f), Size(gw * 0.05f, gh * 0.12f))
            val cw = (x1 - x0) / 6.4f; repeat(12) { i -> val r = i / 6; val k = i % 6; val door = r == 1 && (k == 2 || k == 3); val on = ORDER.indexOf(i) < lit; val wx = x0 + cw * 0.35f + k * cw * 1.0f; val wy = top + gh * (0.07f + r * 0.27f)
                if (!door) { drawRoundRect(Color(0xFF8A6A4C), Offset(wx - 3f, wy - 3f), Size(cw * 0.62f + 6f, gh * 0.17f + 6f), CornerRadius(8f)); drawRoundRect(if (on) Color(0xFFFFD978) else Color(0xFF6F7FA3), Offset(wx, wy), Size(cw * 0.62f, gh * 0.17f), CornerRadius(6f)); drawRect(Color(0xFF8A6A4C), Offset(wx + cw * 0.31f - 1.5f, wy), Size(3f, gh * 0.17f)) } }
            // 門上的兩格玻璃是最後亮的兩盞
            val dx = gw * 0.5f - gw * 0.055f; val dy = top + gh * 0.32f; drawRoundRect(roof, Offset(dx, dy), Size(gw * 0.11f, gh * 0.26f), CornerRadius(gw * 0.05f)); val g = if (lit >= 12) Color(0xFFFFD978) else Color(0xFF6F7FA3); drawRoundRect(g, Offset(dx + gw * 0.018f, dy + gh * 0.05f), Size(gw * 0.032f, gh * 0.09f), CornerRadius(5f)); drawRoundRect(g, Offset(dx + gw * 0.06f, dy + gh * 0.05f), Size(gw * 0.032f, gh * 0.09f), CornerRadius(5f))
        }
    }
}
private val ORDER = listOf(1, 10, 4, 6, 0, 11, 3, 7, 5, 2, 8, 9)

/** 釘在板子上的一張紙 */
@Composable
private fun Pinned(c: Color, title: String, sub: String, tilt: Float = 0f, onClick: () -> Unit) { val p = LifaTheme.colors
    Row(Modifier.fillMaxWidth().rotate(tilt).clip(RoundedCornerShape(10.dp)).background(p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.OPEN); onClick() }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(14.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c)); Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(title, style = MaterialTheme.typography.titleMedium, color = p.ink); if (sub.isNotBlank()) Hint(sub) } } }

@Composable
private fun Masthead(n: Int) { val p = LifaTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("clock", null, size = 26.dp); Text("The Belfry", fontFamily = Fredoka, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f).padding(start = 8.dp)); Text(cs("第 $n 期", "No. $n"), style = MaterialTheme.typography.labelLarge, color = p.ink2) }
    Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(3.dp).background(p.ink.copy(alpha = 0.6f))) }

@Composable
private fun PaperSheet(x: SchoolDaily.Paper, onClose: () -> Unit) { val p = LifaTheme.colors; val who = School.people.firstOrNull { it.id == x.who }
    TeaSheet(onClose) { Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState())) {
        Masthead(x.n); Text(cs(x.zh, x.en), style = MaterialTheme.typography.headlineMedium, color = p.ink, modifier = Modifier.padding(top = 16.dp)); Hint(cs("文／亞瑟・潘海羅", "By Arthur Penhallow"), Modifier.padding(top = 4.dp)); Text(cs(x.text, x.textEn), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 10.dp))
        if (who != null) Row(Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(22.dp)).background(p.mix(hexColor(who.color), 0.22f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Face(who.id, hexColor(who.color), Modifier.size(50.dp)); Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(cs(x.quote, x.quoteEn), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(cs(who.short, who.en), Modifier.padding(top = 4.dp)) } }
        Text(cs("角落", "In the corner"), style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 18.dp)); Text(cs(x.corner, x.cornerEn), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp))
        if (cs("a", "b") == "a") { var en by rememberSaveable(x.n) { mutableStateOf(false) }; NookButton(if (en) "收起英文版" else "讀英文版", { en = !en; SoundFx.play(Cue.PAGE) }, Modifier.padding(top = 14.dp), kind = ButtonKind.GHOST, icon = "globe", small = true); if (en) { Text(x.en, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp)); Text(x.textEn + "\n\n“" + x.quoteEn + "”\n\n" + x.cornerEn, style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 6.dp)) } }
    } } }

/** 分宿舍：六題，選完馬上知道。 */
@Composable
private fun HouseQuiz(onClose: () -> Unit, onDone: (SchoolDaily.House) -> Unit) {
    val p = LifaTheme.colors; var got by rememberSaveable { mutableStateOf(listOf<Int>()) }; val l = SchoolDaily.asks
    TeaSheet(onClose) {
        if (got.size < l.size) { val a = l[got.size]; Hint("${got.size + 1}/${l.size}"); Text(cs(a.zh, a.en), style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
            // 順序每題換一下，不然會一路按同一格
            val order = remember(got.size) { (0..3).map { (it + got.size) % 4 } }; order.forEach { i -> val o = a.picks[i]; Row(Modifier.fillMaxWidth().padding(bottom = 9.dp).defaultMinSize(minHeight = 58.dp).clip(RoundedCornerShape(24.dp)).background(p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.PICK); got = got + i }.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Text(cs(o.first, o.second), style = MaterialTheme.typography.titleMedium, color = p.ink) } }
            if (got.isNotEmpty()) NookButton(cs("上一題", "Back"), { got = got.dropLast(1) }, kind = ButtonKind.GHOST, small = true)
        } else { val h = remember(got) { SchoolDaily.sort(got) }; Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(110.dp).clip(RoundedCornerShape(38.dp)).background(p.mix(hexColor(h.color), 0.4f)), contentAlignment = Alignment.Center) { LifaIcon(h.icon, null, size = 66.dp) }
            Text(cs(h.zh, h.en), style = MaterialTheme.typography.headlineMedium, color = p.ink, modifier = Modifier.padding(top = 14.dp)); Text(cs(h.about, h.aboutEn), style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 6.dp)); NookButton(cs("搬進去", "Move in"), { onDone(h); onClose() }, Modifier.fillMaxWidth().padding(top = 18.dp), kind = ButtonKind.LEAF, icon = "home", big = true); NookButton(cs("再答一次", "Answer again"), { got = emptyList() }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, small = true) } }
    }
}
