// File: app/src/main/java/app/everley/lifaos/ui/screens/daily/FriendPage.kt
package app.everley.lifaos.ui.screens.daily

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
import androidx.activity.compose.BackHandler
import app.everley.lifaos.data.content.PeopleBook
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.ui.screens.tea.TextEditSheet
import java.time.LocalDate

/** 生日寫 3/14、3月14日、1998/3/14 都看得懂；回傳下一次是哪天 */
internal fun nextBirth(s: String, today: LocalDate = TimeUtil.today()): LocalDate? { val n = Regex("\\d+").findAll(s).map { it.value.toInt() }.toList(); val (m, d) = when { n.size >= 3 && n[0] > 31 -> n[1] to n[2]; n.size >= 2 -> n[0] to n[1]; else -> return null }; if (m !in 1..12 || d !in 1..31) return null; return listOf(today.year, today.year + 1).map { y -> LocalDate.of(y, m, minOf(d, LocalDate.of(y, m, 1).lengthOfMonth())) }.firstOrNull { !it.isBefore(today) } }

/** 名單上的一個人。只放他們的事，不算多久沒聯絡。 */
@Composable
internal fun FriendRow(f: RecordEntity, meets: List<RecordEntity>, onClick: () -> Unit) {
    val p = LifaTheme.colors; val b = nextBirth(f.d("bday")); val left = b?.let { TimeUtil.daysBetween(TimeUtil.today(), it) }
    LifaCard(onClick = onClick, accent = if (f.fav) p.sakura else null) { Row(verticalAlignment = Alignment.CenterVertically) { Portrait(f.images.firstOrNull().orEmpty(), size = 54.dp, background = p.surface2) { Text(app.everley.lifaos.ui.i18n.Lang.t(f.title).take(1), style = MaterialTheme.typography.titleLarge, color = p.ink) }; Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(f.title, style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(f.d("ask").takeIf { it.isNotBlank() }?.let { "下次想問：$it" } ?: f.d("last").takeIf { it.isNotBlank() }?.let { "上次聊到：$it" } ?: f.body.ifBlank { "點進來寫幾句" }) }
        if (left != null && left <= 14) TagChip(if (left == 0L) "今天生日" else "$left 天後生日", icon = "cake", accent = p.star) else if (f.fav) TagChip("可以找", icon = "heart", accent = p.sakura) } }
}

/** 一個人的一頁：上次聊到哪、下次想問、見過的時候、送過的東西、我的界線、退一步的句子。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FriendPage(scope: AppScope, f: RecordEntity, later: List<RecordEntity>, onEdit: () -> Unit, onReply: (RecordEntity) -> Unit, onBack: () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val ctx = LocalContext.current; BackHandler { onBack() }; val meets = vm.recs("meet").filter { it.refId == f.id }; val gifts = vm.recs(Rec.GIFT).filter { it.refId == f.id }; val quests = vm.rows("events") { it.calendarEventDao().observeAll() }.filter { f.title.length > 1 && f.title in it.title }
    var gift by remember { mutableStateOf<RecordEntity?>(null) }; var met by remember { mutableStateOf(false) }; var write by remember { mutableStateOf("") }; val b = nextBirth(f.d("bday"))
    ScreenList {
        item(key = "h") { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp)).background(Brush.verticalGradient(listOf(p.mix(p.sakura, 0.45f), p.mix(p.sakura, 0.14f)))).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) { Row(Modifier.fillMaxWidth()) { IconCircleButton("back", "回到朋友", onBack, size = 46.dp); Spacer(Modifier.weight(1f)); IconCircleButton("edit", "編輯", onEdit, size = 46.dp) }; Portrait(f.images.firstOrNull().orEmpty(), size = 104.dp, background = p.surface) { Text(app.everley.lifaos.ui.i18n.Lang.t(f.title).take(1), style = MaterialTheme.typography.displaySmall, color = p.ink) }; Text(f.title, style = MaterialTheme.typography.headlineMedium, color = p.ink, modifier = Modifier.padding(top = 8.dp)); if (f.d("how").isNotBlank()) Text(f.d("how"), style = MaterialTheme.typography.bodyMedium, color = p.ink2) } }
        item(key = "go") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("剛見過面", { met = true }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check"); NookButton("約一天", { app.everley.lifaos.ui.screens.home.SayBox.open(app.everley.lifaos.ui.screens.home.SayAsk("event", TimeUtil.today().plusDays(3))) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "calendar"); NookButton("慢慢回", { onReply(RecordEntity(TimeUtil.newId("rl"), Rec.REPLYLATER, f.title, PeopleBook.openers.random(), refId = f.id)) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "mail") } }
        listOf(Triple("ask", "下次想問的", "先想好一個問題，開口就不用從天氣聊起。"), Triple("last", "上次聊到哪裡", "他說到一半的事，記一句。")).forEach { (k, n, h) -> item(key = k) { LifaCard(onClick = { write = k }, accent = if (k == "ask") p.star else null) { Text(n, style = MaterialTheme.typography.titleMedium, color = p.ink); if (f.d(k).isBlank()) Hint(h) else Text(f.d(k), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp)) } } }
        if (f.body.isNotBlank()) item(key = "like") { LifaCard { Text("喜歡和不喜歡", style = MaterialTheme.typography.titleMedium, color = p.ink); Text(f.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp)) } }
        if (b != null) item(key = "bd") { LifaCard(accent = p.star) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("cake", null, size = 34.dp); Column(Modifier.weight(1f).padding(start = 12.dp)) { Text("${b.monthValue} 月 ${b.dayOfMonth} 日生日", style = MaterialTheme.typography.titleMedium, color = p.ink); val n = TimeUtil.daysBetween(TimeUtil.today(), b); Hint(if (n == 0L) "就是今天" else "還有 $n 天") }
            val id = "bd_${f.id}"; val have = vm.rows("events") { it.calendarEventDao().observeAll() }.any { it.id == id }; if (have) TagChip("在日曆上", icon = "check", accent = p.leaf) else NookButton("放進日曆", { vm.save(CalendarEventEntity(id, "${f.title}的生日", "social", b.toString(), repeatDays = 0, remind = false, allDay = true, colorHex = "#F2A3BE", updatedAt = TimeUtil.nowIso()), "${f.title}的生日") }, kind = ButtonKind.SOFT, small = true) } } }
        item(key = "line") { LifaCard(onClick = { write = "line" }, accent = p.indigo) { Text("我的界線", style = MaterialTheme.typography.titleMedium, color = p.ink); if (f.d("line").isBlank()) Hint("跟他在一起，什麼可以、什麼先不要。") else Text(f.d("line"), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp))
            var w by rememberSaveable { mutableStateOf("") }; Text("需要退一步的時候", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp)); FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { PeopleBook.away.forEach { a -> Chip(a.when_, w == a.when_, { w = if (w == a.when_) "" else a.when_ }) } }
            PeopleBook.away.firstOrNull { it.when_ == w }?.let { a -> listOf("溫和" to a.soft, "很短" to a.short, "清楚" to a.firm).forEach { (k, t) -> Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(p.surface2).clickable { ShareOut.copy(ctx, t, a.when_) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { TagChip(k); Text(t, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f).padding(horizontal = 10.dp)); LifaIcon("copy", "複製", size = 18.dp, tint = p.ink3) } } } } }
        val open = later.filter { it.state != "done" }; if (open.isNotEmpty()) item(key = "lt") { LifaCard { Text("想回他的", style = MaterialTheme.typography.titleMedium, color = p.ink); open.forEach { r -> ListRow(r.body.take(40), subtitle = r.d("what").take(40), icon = "mail", onClick = { onReply(r) }) } } }
        item(key = "gf") { LifaCard { Row(verticalAlignment = Alignment.CenterVertically) { Text("送過的東西", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); NookButton("記一樣", { gift = RecordEntity(TimeUtil.newId("gf"), Rec.GIFT, refId = f.id, at = TimeUtil.nowIso()) }, kind = ButtonKind.SOFT, icon = "gift", small = true) }; if (gifts.isEmpty()) Hint("看到覺得「很像他」的東西，也可以先記著。"); gifts.sortedByDescending { it.at }.forEach { g -> Row(Modifier.fillMaxWidth().clickable { gift = g }.padding(vertical = 6.dp)) { Text(g.title, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f)); Text(listOf(g.body, if (g.num > 0) GameMath.formatNt(g.num.toLong()) else "").filter { it.isNotBlank() }.joinToString("・"), style = MaterialTheme.typography.labelMedium, color = p.ink2) } } } }
        // 時間軸：見面、之後要見的
        val line = (meets.map { Triple(it.at.take(10), "見面" + it.d("where").let { w -> if (w.isBlank()) "" else "・$w" }, listOf(it.tag, it.body).filter { t -> t.isNotBlank() }.joinToString("：")) } + quests.map { Triple(it.date, it.title, "日曆上的") }).sortedByDescending { it.first }
        if (line.isNotEmpty()) { item(key = "tl") { SectionHeader("我們的時間") }; line.take(40).forEachIndexed { i, (d, t, s) -> item(key = "t$i") { Row(Modifier.fillMaxWidth()) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(16.dp).clip(CircleShape).background(p.sakura)); if (i < line.size - 1) Box(Modifier.width(4.dp).height(46.dp).background(p.mix(p.sakura, 0.4f))) }; Column(Modifier.padding(start = 12.dp).weight(1f)) { Text(d.replace("-", "/"), style = MaterialTheme.typography.labelMedium, color = p.ink3); Text(t, style = MaterialTheme.typography.titleSmall, color = p.ink); if (s.isNotBlank()) Text(s, style = MaterialTheme.typography.bodyMedium, color = p.ink2) } } } } }
    }
    if (write.isNotBlank()) TextEditSheet(when (write) { "ask" -> "下次想問的"; "last" -> "上次聊到哪裡"; else -> "我的界線" }, f.d(write), "寫好了", { write = "" }, 3) { t -> vm.save(f.with(write to t.trim())); write = "" }
    if (met) app.everley.lifaos.ui.screens.tea.TeaSheet({ met = false }) { var feel by remember { mutableStateOf("") }; var pow by remember { mutableIntStateOf(0) }; var say by remember { mutableStateOf("") }
        Text("和${f.title}見面，覺得", style = MaterialTheme.typography.titleLarge, color = p.ink); Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("很好", "累但開心", "平平的", "有點糟").forEach { n -> Chip(n, feel == n, { feel = n }) } }; Text("花掉幾格電量", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)); Cells(pow) { pow = it }
        app.everley.lifaos.ui.screens.tea.TeaField(say, { say = it }, "聊到哪裡（可以不寫）", Modifier.fillMaxWidth().padding(top = 12.dp), lines = 2)
        NookButton("記好了", { val s = say.trim(); vm.exec { save(RecordEntity(TimeUtil.newId("mt"), "meet", f.title, s, refId = f.id, tag = feel, num = pow.toDouble(), at = TimeUtil.nowIso())); if (s.isNotBlank()) save(f.with("last" to s, "ask" to "")) }; met = false; SoundFx.play(Cue.STAMP) }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "check", big = true, enabled = feel.isNotBlank() && pow > 0) }
    gift?.let { g -> val new = gifts.none { it.id == g.id }; CrudSheet("送給${f.title}", listOf(FieldSpec.Text("t", "送了什麼", required = true), FieldSpec.Text("b", "他們的反應"), FieldSpec.Number("n", "多少錢", max = 999_999.0)), mapOf("t" to g.title, "b" to g.body, "n" to g.num), { gift = null }, { v -> vm.save(g.copy(title = v.str("t").trim(), body = v.str("b").trim(), num = v.num("n")), v.str("t").trim()); null }, icon = "gift", isNew = new, onDelete = if (new) null else ({ vm.delete(g) })) }
}
