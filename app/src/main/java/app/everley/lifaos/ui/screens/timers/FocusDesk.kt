// File: app/src/main/java/app/everley/lifaos/ui/screens/timers/FocusDesk.kt
package app.everley.lifaos.ui.screens.timers


import androidx.compose.animation.*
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
import kotlinx.coroutines.launch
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

/** 開始之前：上次停在哪、這次做到哪裡算完成。 */
@Composable
internal fun GoalField(vm: LifaViewModel, bind: String, label: String, goal: String, onGoal: (String) -> Unit) {
    val p = LifaTheme.colors; val last = vm.recs(Desk.LINE).firstOrNull { it.id == Desk.key(bind, label) }?.d("next").orEmpty()
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        if (last.isNotBlank()) Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(18.dp)).background(p.mix(p.star, 0.34f)).clickable(role = Role.Button, onClickLabel = "從這裡接") { SoundFx.play(Cue.PICK); onGoal(last) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("feather", null, size = 22.dp); Column(Modifier.padding(start = 10.dp)) { Hint("上次說好從這裡接，點一下就用它"); Text(last, style = MaterialTheme.typography.titleSmall, color = p.ink) } }
        Text("做到哪裡算完成", style = MaterialTheme.typography.titleSmall, color = p.ink); TeaField(goal, { onGoal(it.take(60)) }, "例如：線稿的頭和手", Modifier.fillMaxWidth().padding(top = 6.dp), background = p.surface2)
        if (goal.isNotBlank()) { Hint("太大的話，縮小一點", Modifier.padding(top = 8.dp, bottom = 6.dp)); Row(Modifier.sideScroll(edge = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Tiny.shrink.forEach { s -> Chip(s, s in goal, { val base = goal.substringBefore("："); onGoal(if (s in goal) base else "$base：$s") }) } } }
    }
}

/** 開工前的四件小事：想做哪件做哪件，不用全部。 */
@Composable
internal fun WarmRow(goal: String) {
    val p = LifaTheme.colors; var sit by rememberSaveable { mutableStateOf(false) }; var on by rememberSaveable { mutableStateOf(setOf<String>()) }
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) { Text("開始之前", style = MaterialTheme.typography.titleSmall, color = p.ink); Hint("挑一件順眼的就好", Modifier.padding(bottom = 8.dp))
        Row(Modifier.sideScroll(edge = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("靜坐一分鐘", sit, { sit = !sit }, icon = "lotus"); listOf("手機放遠一點" to "phone", "桌上只留要用的" to "broom").forEach { (t, ic) -> Chip(t, t in on, { on = if (t in on) on - t else on + t; SoundFx.play(Cue.CHECK) }, icon = ic) }; Chip("想好完成的樣子", goal.isNotBlank(), { }, icon = "target") }
        if (sit) Breather(60) }
}

/** 專注中：說好的那一句，和一張放分心念頭的紙。 */
@Composable
internal fun DeskPaper(vm: LifaViewModel, bind: String, label: String) {
    val p = LifaTheme.colors; val on = Desk.on(vm.recs(Desk.LINE)); var t by rememberDraft("slip"); var goal by rememberSaveable { mutableStateOf("") }; val open = vm.recs(Desk.SLIP).count { it.state.isBlank() }
    LifaCard(accent = p.star) {
        if (on != null && on.d("goal").isNotBlank()) { Hint("做到這裡就算完成"); Text(on.d("goal"), style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 2.dp)) }
        else { Text("做到哪裡算完成", style = MaterialTheme.typography.titleSmall, color = p.ink); Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { TeaField(goal, { goal = it.take(60) }, "一句就好", Modifier.weight(1f), background = p.surface); if (goal.isNotBlank()) { Spacer(Modifier.width(8.dp)); IconCircleButton("check", "說好了", { val g = goal; vm.exec { deskStart(bind, label, g) }; SoundFx.play(Cue.STAMP) }, size = 44.dp, background = p.leaf, tint = Color.White) } } }
        Text("分心紙", style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.padding(top = 16.dp)); Hint(if (open > 0) "已經幫你收著 $open 件，結束再看" else "腦袋跑出別的事，丟在這裡就回來")
        TeaField(t, { t = it.take(60) }, "想到什麼", Modifier.fillMaxWidth().padding(top = 8.dp), background = p.surface)
        Row(Modifier.padding(top = 8.dp).sideScroll(edge = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Tiny.slips.forEach { s -> Chip(s.zh, false, { val x = t.trim().ifBlank { s.zh }; vm.save(RecordEntity(TimeUtil.newId("fs"), Desk.SLIP, x, tag = s.id, at = TimeUtil.nowIso(), state = if (t.isBlank()) "ok" else "")); t = ""; Drafts.clear("slip"); SoundFx.play(Cue.SAVE) }, icon = s.icon) } }
    }
}

/** 休息卡：一次一張，手機放著就好。 */
@Composable
internal fun RestCard(round: Int) {
    val p = LifaTheme.colors; var i by rememberSaveable(round) { mutableIntStateOf(round) }; val (ic, a, b) = Tiny.rests[Math.floorMod(i, Tiny.rests.size)]
    LifaCard(accent = p.sprout, onClick = { i++; SoundFx.play(Cue.PAGE) }) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(ic, null, size = 46.dp); Column(Modifier.weight(1f).padding(start = 14.dp)) { Text(a, style = MaterialTheme.typography.titleLarge, color = p.ink); Text(b, style = MaterialTheme.typography.bodyLarge, color = p.ink2) }; LifaIcon("refresh", "換一張", size = 20.dp, tint = p.ink3) } }
}

/** 結束之後：下次從哪裡接，和剛剛放下的那幾件。 */
@Composable
internal fun AfterCard(vm: LifaViewModel) {
    val p = LifaTheme.colors; val on = Desk.on(vm.recs(Desk.LINE)); val slips = vm.recs(Desk.SLIP).filter { it.state.isBlank() }.sortedBy { it.at }; if (on == null && slips.isEmpty()) return
    LifaCard(accent = p.leaf) {
        if (on != null) { var t by rememberDraft("next:${on.id}"); Text("下次從哪裡接？", style = MaterialTheme.typography.titleLarge, color = p.ink); if (on.d("goal").isNotBlank()) Hint("這次說好的是「${on.d("goal")}」"); if (on.d("treat").isNotBlank()) Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(p.mix(p.star, 0.34f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("gift", null, size = 26.dp); Text("說好的獎勵：${on.d("treat")}", style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.padding(start = 10.dp)) }; TeaField(t, { t = it.take(60) }, "例如：接著畫左手，參考圖在桌上", Modifier.fillMaxWidth().padding(top = 10.dp), background = p.surface)
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("整件做完了", { vm.exec { deskEnd(on.id, ""); database.recordDao().getById(on.id)?.let { save(it.with("next" to "")) } }; Drafts.clear("next:${on.id}"); SoundFx.play(Cue.STAMP) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "check"); NookButton("記下來", { val x = t; vm.exec { deskEnd(on.id, x) }; Drafts.clear("next:${on.id}"); SoundFx.play(Cue.SAVE) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "feather", enabled = t.isNotBlank()) } }
        if (slips.isNotEmpty()) { Text("剛剛放下的", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = if (on != null) 18.dp else 0.dp)); slips.take(6).forEach { s -> Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(p.surface).padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(Tiny.slips.firstOrNull { it.id == s.tag }?.icon ?: "memo", null, size = 22.dp); Text(s.title, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f).padding(horizontal = 10.dp)); IconCircleButton("sun", "變成今天的小事", { vm.save(s.copy(state = "ok")); vm.exec { todoAdd(s.title) }; SoundFx.play(Cue.CHECK) }, size = 42.dp, background = p.surface2); Spacer(Modifier.width(6.dp)); IconCircleButton("x", "不用了", { vm.save(s.copy(state = "ok")); SoundFx.play(Cue.POP) }, size = 42.dp, background = p.surface2) } } }
    }
}

/** 這週最常打斷你的是哪一種。只說種類，不數次數。 */
@Composable
internal fun SlipTip(vm: LifaViewModel) {
    val p = LifaTheme.colors; val s = Desk.common(vm.recs(Desk.SLIP), TimeUtil.today()) ?: return
    LifaCard { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(s.icon, null, size = 34.dp); Column(Modifier.padding(start = 12.dp)) { Text("這週最常跑出來的是「${s.zh}」", style = MaterialTheme.typography.titleMedium, color = p.ink); Text(s.tip, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 2.dp)) } } }
}

/** 小籤筒：抽一張來做，或自己挑一張順眼的。沒做也不會記。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TinyScreen(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors; val d = TimeUtil.today(); LaunchedEffect(Unit) { vm.exec { tinySeed() } }; var set by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.takeIf { s -> Tiny.sets.any { it.id == s } } ?: "d") }; val s = Tiny.set(set); val items = vm.recs(Desk.TINY).filter { it.tag == set }.sortedBy { it.sortOrder }; val id = Desk.drawId(set, d); val got = vm.recs(Desk.DRAW).firstOrNull { it.id == id }; var edit by remember { mutableStateOf<RecordEntity?>(null) }; val turn = remember { Animatable(0f) }; var n by remember { mutableIntStateOf(0) }
    var plan by remember { mutableStateOf("") }; var deck by remember { mutableStateOf(false) }; var from by remember { mutableStateOf(false) }; val ls = androidx.compose.foundation.lazy.rememberLazyListState(); val co = rememberCoroutineScope()
    LaunchedEffect(n) { if (n > 0 && LifaTheme_motion) { turn.snapTo(-1f); turn.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 320f)) } }
    fun take(x: RecordEntity) { if (got?.state == "done") vm.save(got.copy(id = TimeUtil.newId("tdx"))); vm.save(RecordEntity(id, Desk.DRAW, x.title, tag = set, at = TimeUtil.nowIso()).with("icon" to x.d("icon"))); n++; SoundFx.play(Cue.FLIP) }
    fun draw() { take(items.filter { it.title != got?.title }.randomOrNull() ?: return) }
    val was = vm.recs(Desk.DRAW).filter { it.state == "done" && it.tag == set && it.id != id && it.body.isNotBlank() }.sortedByDescending { it.updatedAt.ifBlank { it.at } }.take(6)
    ScreenList(state = ls) {
        item(key = "seg") { SegTabs(Tiny.sets.map { ChipOption(it.id, it.zh, it.icon) }, set, { set = it }) }
        item(key = "slip") { val ok = got?.state == "done"; val how = got?.let { TinyHow.of(it.title) }
            Column(Modifier.fillMaxWidth().graphicsLayer { rotationZ = turn.value * 7f; translationY = turn.value * 60f; scaleX = 1f + turn.value * 0.08f; scaleY = 1f + turn.value * 0.08f }.growSoft().clip(RoundedCornerShape(34.dp)).background(if (ok) p.mix(p.leaf, 0.3f) else p.mix(p.star, 0.36f)).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (got == null) { LifaIcon("jar", null, size = 84.dp); Text(s.say, style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 10.dp)); NookButton("抽一張", { draw() }, Modifier.padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "sparkle", big = true, enabled = items.isNotEmpty()); Hint("或從下面挑一張順眼的", Modifier.padding(top = 10.dp)) }
                else { LifaIcon(got.d("icon").ifBlank { "jar" }, null, size = 72.dp); Text(got.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
                    if (ok) { TagChip("做了", icon = "check", accent = p.leaf, modifier = Modifier.padding(top = 10.dp)); if (got.body.isNotBlank()) Text(got.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp)); NookButton("再抽一張", { draw() }, Modifier.padding(top = 14.dp), kind = ButtonKind.SOFT, icon = "refresh", small = true) }
                    else { val key = "tiny:$id:${got.title.hashCode()}"; var say by rememberDraft(key); if (how != null) TinyHelp(how)
                        if (how != null && how.clock > 0) Breather(how.clock); if (how?.ask?.isNotBlank() == true) TeaField(say, { say = it.take(400) }, how.ask, Modifier.fillMaxWidth().padding(top = 14.dp), lines = 2, background = p.surface)
                        if (how != null) FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (how.go.isNotBlank()) NookButton(how.goZh, { scope.open(how.go) }, kind = ButtonKind.SOFT, icon = "chev", small = true)
                            if (how.focus > 0) NookButton("計時 ${how.focus} 分鐘", { vm.startPomodoro(how.focus, 0, 1, how.bind, got.title.take(12)); scope.open("timers") }, kind = ButtonKind.SOFT, icon = "timer", small = true)
                            if (how.deck) NookButton("抽話題卡", { deck = true; SoundFx.play(Cue.OPEN) }, kind = ButtonKind.SOFT, icon = "cards", small = true)
                            if (how.date) NookButton("約個時間", { plan = got.title }, kind = ButtonKind.SOFT, icon = "calendar", small = true) }
                        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { NookButton("換一張", { draw() }, kind = ButtonKind.GHOST, icon = "refresh"); if (set == "f") NookButton("去專注", { vm.save(got.copy(state = "done", updatedAt = TimeUtil.nowIso())); scope.open("timers") }, kind = ButtonKind.LEAF, icon = "timer") else NookButton("做了", { val t = say; Drafts.clear(key); vm.act("小籤：${got.title}", got.d("icon").ifBlank { "jar" }) { tinyDone(got, t) }; SoundFx.play(Cue.STAMP) }, kind = ButtonKind.LEAF, icon = "check") } } }
            } }
        item(key = "nt") { Hint("沒做就放著，不會記，也不會提醒第二次。", Modifier.padding(horizontal = 8.dp)) }
        item(key = "lh") { AddHeader("筒裡的 ${items.size} 張", { edit = RecordEntity(TimeUtil.newId("tn"), Desk.TINY, tag = set, sortOrder = items.size) }) }
        items.forEach { x -> item(key = x.id) { ListRow(x.title, icon = x.d("icon").ifBlank { "jar" }, onClick = { take(x); co.launch { ls.animateScrollToItem(0) } }, trailing = { IconCircleButton("edit", "改這張籤", { edit = x }, size = 40.dp, background = p.surface2) }) } }
        if (was.isNotEmpty()) { item(key = "wh") { SectionHeader("留下來的幾句") }; was.forEach { x -> item(key = "w" + x.id) { LifaCard { Hint(TimeUtil.friendly(x.updatedAt.ifBlank { x.at }) + "・" + x.title); Text(x.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp)) } } } }
        item(key = "src") { val uri = androidx.compose.ui.platform.LocalUriHandler.current; ListRow("這些是哪裡來的", subtitle = "2026-12-28 整理自兩支影片，挑一個就好", icon = "memo", onClick = { from = !from; SoundFx.play(if (from) Cue.FOLD_OPEN else Cue.FOLD_CLOSE) }); if (from) Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { TinyHow.sources.forEach { (t, u) -> ListRow(t, subtitle = "打開影片", icon = "play", onClick = { runCatching { uri.openUri(u) } }) } } }
    }
    if (plan.isNotBlank()) CrudSheet("約個時間", listOf(FieldSpec.Date("d", "哪一天"), FieldSpec.Time("t", "幾點（不知道就空著）")), mapOf("d" to d.plusDays(if (set == "m") 14 else 3).toString(), "t" to ""), onDismiss = { plan = "" }, icon = "calendar", isNew = true, onSave = { v -> val day = v.str("d"); if (day.isBlank()) return@CrudSheet "選一天吧"; vm.save(CalendarEventEntity(TimeUtil.newId("ev"), plan, date = day, time = v.str("t"), allDay = v.str("t").isBlank(), note = "小籤筒", updatedAt = TimeUtil.nowIso()), "放進日曆了"); null })
    if (deck) DeckSheet { deck = false }
    edit?.let { x -> CrudSheet(if (x.title.isBlank()) "放一張新的" else "改這張籤", listOf(FieldSpec.Text("t", "要做什麼", required = true, placeholder = "小到可以馬上開始"), FieldSpec.Pick("s", "放進哪一筒", Tiny.sets.map { Option(it.id, it.zh) })), mapOf("t" to x.title, "s" to x.tag), onDismiss = { edit = null }, icon = "jar", isNew = x.title.isBlank(),
        onSave = { v -> vm.save(x.copy(title = v.str("t").trim(), tag = v.str("s"), updatedAt = TimeUtil.nowIso())); null }, onDelete = if (x.title.isBlank()) null else ({ vm.delete(x) })) }
}

@Composable
private fun TinyHelp(h: TinyHow.How) { val p = LifaTheme.colors; Column(Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(22.dp)).background(p.surface.copy(alpha = 0.72f)).padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { h.steps.forEachIndexed { i, t -> Row { Text("${i + 1}", style = MaterialTheme.typography.titleSmall, color = p.ink3, modifier = Modifier.width(20.dp)); Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink) } } } }

/** 就地倒數：一分鐘靜坐、六十秒解釋。沒有獎勵，也不會記中斷。 */
@Composable
internal fun Breather(sec: Int, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors; var end by rememberSaveable { mutableLongStateOf(0L) }; var left by remember { mutableFloatStateOf(sec.toFloat()) }; var ok by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(end) { if (end > 0) { while (true) { left = ((end - System.currentTimeMillis()) / 1000f).coerceIn(0f, sec.toFloat()); if (left <= 0f) break; kotlinx.coroutines.delay(100) }; end = 0; ok = true; SoundFx.play(Cue.DAY_END) } }
    Row(modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(22.dp)).background(p.surface).clickable(role = Role.Button) { if (end > 0) { end = 0; left = sec.toFloat() } else { ok = false; end = System.currentTimeMillis() + sec * 1000L; SoundFx.play(Cue.CLOCK) } }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) { val part = if (end > 0) left / sec else if (ok) 0f else 1f; androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { val w = 6.dp.toPx(); drawArc(p.line, 0f, 360f, false, androidx.compose.ui.geometry.Offset(w / 2, w / 2), androidx.compose.ui.geometry.Size(size.width - w, size.height - w), style = androidx.compose.ui.graphics.drawscope.Stroke(w)); drawArc(p.mint, -90f, 360f * part, false, androidx.compose.ui.geometry.Offset(w / 2, w / 2), androidx.compose.ui.geometry.Size(size.width - w, size.height - w), style = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round)) }; if (ok && end == 0L) LifaIcon("check", null, size = 24.dp) else Text("${kotlin.math.ceil(left).toInt()}", style = MaterialTheme.typography.titleMedium, color = p.ink) }
        Text(if (end > 0) "放下手機就好" else if (ok) "好了" else "開始 $sec 秒", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f).padding(start = 14.dp)); LifaIcon(if (end > 0) "stop" else if (ok) "refresh" else "play", null, size = 22.dp, tint = p.ink2)
    }
}

/** 話題卡：一次一張，傳給誰誰回答。 */
@Composable
private fun DeckSheet(onClose: () -> Unit) {
    val p = LifaTheme.colors; val l = remember { TinyHow.deck.shuffled() }; var i by rememberSaveable { mutableIntStateOf(0) }
    TeaSheet(onClose) { Text("話題卡", style = MaterialTheme.typography.headlineSmall, color = p.ink); Hint("抽到的人先回答，不想答就換一張。")
        AnimatedContent(i, Modifier.padding(top = 14.dp), transitionSpec = { (slideInHorizontally { it / 2 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 2 } + fadeOut()) }, label = "deck") { k -> Box(Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(34.dp)).background(p.mix(listOf(p.star, p.ice, p.sakura, p.leaf)[k % 4], 0.4f)).clickable { i = (i + 1) % l.size; SoundFx.play(Cue.PAGE) }.padding(26.dp), contentAlignment = Alignment.Center) { Text(l[k], style = MaterialTheme.typography.headlineSmall, color = p.ink, textAlign = TextAlign.Center) } }
        NookButton("下一張", { i = (i + 1) % l.size; SoundFx.play(Cue.PAGE) }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "cards", big = true) }
}
private val LifaTheme_motion: Boolean get() = app.everley.lifaos.ui.navigation.MotionFlag.on
