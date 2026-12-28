// File: app/src/main/java/app/everley/lifaos/ui/screens/timers/FocusDesk.kt
package app.everley.lifaos.ui.screens.timers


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
        if (on != null) { var t by rememberDraft("next:${on.id}"); Text("下次從哪裡接？", style = MaterialTheme.typography.titleLarge, color = p.ink); if (on.d("goal").isNotBlank()) Hint("這次說好的是「${on.d("goal")}」"); TeaField(t, { t = it.take(60) }, "例如：接著畫左手，參考圖在桌上", Modifier.fillMaxWidth().padding(top = 10.dp), background = p.surface)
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

/** 小籤筒：抽一張來做，換一張也可以，沒做也不會記。 */
@Composable
fun TinyScreen(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors; val d = TimeUtil.today(); LaunchedEffect(Unit) { vm.exec { tinySeed() } }; var set by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.takeIf { s -> Tiny.sets.any { it.id == s } } ?: "d") }; val s = Tiny.set(set); val items = vm.recs(Desk.TINY).filter { it.tag == set }.sortedBy { it.sortOrder }; val id = Desk.drawId(set, d); val got = vm.recs(Desk.DRAW).firstOrNull { it.id == id }; var edit by remember { mutableStateOf<RecordEntity?>(null) }; val turn = remember { Animatable(0f) }; var n by remember { mutableIntStateOf(0) }
    LaunchedEffect(n) { if (n > 0 && LifaTheme_motion) { turn.snapTo(-1f); turn.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 320f)) } }
    fun draw() { val x = items.filter { it.title != got?.title }.randomOrNull() ?: return; vm.save(RecordEntity(id, Desk.DRAW, x.title, tag = set, at = TimeUtil.nowIso()).with("icon" to x.d("icon"))); n++; SoundFx.play(Cue.FLIP) }
    ScreenList {
        item(key = "seg") { SegTabs(Tiny.sets.map { ChipOption(it.id, it.zh, it.icon) }, set, { set = it }) }
        item(key = "slip") { val ok = got?.state == "done"
            Column(Modifier.fillMaxWidth().graphicsLayer { rotationZ = turn.value * 7f; translationY = turn.value * 60f; scaleX = 1f + turn.value * 0.08f; scaleY = 1f + turn.value * 0.08f }.clip(RoundedCornerShape(34.dp)).background(if (ok) p.mix(p.leaf, 0.3f) else p.mix(p.star, 0.36f)).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (got == null) { LifaIcon("jar", null, size = 84.dp); Text(s.say, style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 10.dp)); NookButton("抽一張", { draw() }, Modifier.padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "sparkle", big = true, enabled = items.isNotEmpty()) }
                else { LifaIcon(got.d("icon").ifBlank { "jar" }, null, size = 72.dp); Text(got.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp)); if (ok) TagChip("做了", icon = "check", accent = p.leaf, modifier = Modifier.padding(top = 10.dp))
                    else Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { NookButton("換一張", { draw() }, kind = ButtonKind.SOFT, icon = "refresh"); if (set == "f") NookButton("去專注", { vm.save(got.copy(state = "done")); scope.open("timers") }, kind = ButtonKind.LEAF, icon = "timer") else NookButton("做了", { vm.act(got.title, got.d("icon").ifBlank { "jar" }) { save(got.copy(state = "done", updatedAt = TimeUtil.nowIso())); practiceSkill("sk_star", 8) }; SoundFx.play(Cue.STAMP) }, kind = ButtonKind.LEAF, icon = "check") } }
            } }
        item(key = "nt") { Hint("沒做就放著，不會記，也不會提醒第二次。", Modifier.padding(horizontal = 8.dp)) }
        item(key = "lh") { AddHeader("筒裡的 ${items.size} 張", { edit = RecordEntity(TimeUtil.newId("tn"), Desk.TINY, tag = set, sortOrder = items.size) }) }
        items.forEach { x -> item(key = x.id) { ListRow(x.title, icon = x.d("icon").ifBlank { "jar" }, onClick = { edit = x }) } }
    }
    edit?.let { x -> CrudSheet(if (x.title.isBlank()) "放一張新的" else "改這張籤", listOf(FieldSpec.Text("t", "要做什麼", required = true, placeholder = "小到可以馬上開始"), FieldSpec.Pick("s", "放進哪一筒", Tiny.sets.map { Option(it.id, it.zh) })), mapOf("t" to x.title, "s" to x.tag), onDismiss = { edit = null }, icon = "jar", isNew = x.title.isBlank(),
        onSave = { v -> vm.save(x.copy(title = v.str("t").trim(), tag = v.str("s"), updatedAt = TimeUtil.nowIso())); null }, onDelete = if (x.title.isBlank()) null else ({ vm.delete(x) })) }
}
private val LifaTheme_motion: Boolean get() = app.everley.lifaos.ui.navigation.MotionFlag.on
