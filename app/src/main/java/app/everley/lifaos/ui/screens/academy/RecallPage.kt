// File: app/src/main/java/app/everley/lifaos/ui/screens/academy/RecallPage.kt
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
import androidx.compose.ui.unit.sp

/** 合上課本：先憑記憶寫，再打開對照；漏掉的那一段點起來，就變成過幾天會回來的題目。 */
@Composable
internal fun RecallSheet(vm: LifaViewModel, ref: String, title: String, source: List<String>, terms: List<String>, notes: String = "", onClose: () -> Unit) {
    val p = LifaTheme.colors; val id = "rc_$ref"; val old = vm.recs(Desk.RECALL).firstOrNull { it.id == id }; var t by rememberDraft("rc:$ref", ""); var open by rememberSaveable(ref) { mutableStateOf(false) }; val src = remember(source, notes) { notes.lines().map { it.trim() }.filter { it.length > 1 } + source }
    val mark = remember(ref) { mutableStateMapOf<Int, String>() }
    TeaSheet(onClose) { Column(Modifier.verticalScroll(rememberScrollState())) {
        Text(cz("合上課本", "Close the book"), style = MaterialTheme.typography.headlineSmall, color = p.ink); Hint(title)
        if (!open) {
            Text(cz("不看任何東西，寫下你還記得的。順序亂、寫錯都沒關係。", "Without looking, write what you remember. Out of order or wrong is fine."), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 12.dp))
            TeaField(t, { t = it }, cz("我記得……", "I remember…"), Modifier.fillMaxWidth().padding(top = 10.dp), lines = 7, background = p.surface2)
            NookButton(cz("寫好了，打開來對", "Done. Open it"), { vm.save((old ?: RecordEntity(id, Desk.RECALL, title, refId = ref, at = TimeUtil.nowIso())).copy(body = t.trim(), updatedAt = TimeUtil.nowIso())); open = true; SoundFx.play(Cue.PAGE) }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "book", big = true, enabled = t.isNotBlank())
            NookButton(cz("一個字都想不起來", "Nothing comes back"), { open = true; SoundFx.play(Cue.PAGE) }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.GHOST)
        } else {
            if (t.isNotBlank()) Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.mix(p.star, 0.3f)).padding(14.dp))
            Text(cz("沒寫到的那一段，點一下", "Tap any part you missed"), style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 16.dp)); Hint(cz("它會變成一個問題，明天、三天後、一週後再來問你。", "It becomes a question that returns tomorrow, in three days and in a week."))
            src.forEachIndexed { i, s -> val on = i in mark; Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(if (on) p.mix(p.ice, 0.4f) else p.surface2).clickable(role = Role.Checkbox) { SoundFx.play(if (on) Cue.UNCHECK else Cue.CHECK); if (on) mark.remove(i) else mark[i] = Desk.question(s, terms) }.padding(14.dp)) { Text(s, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 27.sp), color = p.ink); if (on) TeaField(mark[i].orEmpty(), { mark[i] = it.take(80) }, cz("問自己什麼？", "Ask yourself…"), Modifier.fillMaxWidth().padding(top = 8.dp), background = p.surface) } }
            NookButton(if (mark.isEmpty()) cz("都記得，收起來", "Got it all") else cz("收成 ${mark.size} 個問題", "Keep ${mark.size} questions"), { val q = mark.toSortedMap().map { (i, x) -> x to src[i] }; vm.act(cz2("合上課本", "Recall"), "feather") { val dao = database.recordDao(); if (dao.getById(id) == null) dao.upsert(RecordEntity(id, Desk.RECALL, title, t.trim(), refId = ref, at = TimeUtil.nowIso())); askKeep(ref, title, q); practiceSkill("sk_write", 10) }; Drafts.clear("rc:$ref"); SoundFx.play(Cue.STAMP); onClose() }, Modifier.fillMaxWidth().padding(top = 16.dp), kind = ButtonKind.LEAF, icon = "check", big = true)
        }
    } }
}
private fun cz2(a: String, b: String) = if (Lang.en || Lang.campus) b else a

/** 卡住了：把「不懂」寫成一個問題，黏在那一課上，直到想通。 */
@Composable
internal fun StuckSheet(vm: LifaViewModel, ref: String, title: String, onClose: () -> Unit) {
    val p = LifaTheme.colors; var t by rememberDraft("stuck:$ref"); val l = vm.recs(Desk.STUCK).filter { it.refId == ref && it.state != "ok" }
    TeaSheet(onClose) { Column(Modifier.verticalScroll(rememberScrollState())) {
        Text(cz("卡在哪裡", "Where are you stuck?"), style = MaterialTheme.typography.headlineSmall, color = p.ink); Hint(cz("寫得出問題，就已經解開一半", "A question you can write down is half solved"))
        Row(Modifier.padding(top = 12.dp).sideScroll(edge = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Tiny.stuck.forEach { s -> Chip(s, false, { t = "$s：" + t.substringAfter("：", t) }) } }
        TeaField(t, { t = it.take(160) }, cz("例如：為什麼負負會得正？", "For example: why does a negative times a negative make a positive?"), Modifier.fillMaxWidth().padding(top = 10.dp), lines = 3, background = p.surface2)
        NookButton(cz("貼在這一課上", "Pin it to this lesson"), { vm.save(RecordEntity(TimeUtil.newId("st"), Desk.STUCK, t.trim(), refId = ref, at = TimeUtil.nowIso()).with("from" to title)); Drafts.clear("stuck:$ref"); t = ""; SoundFx.play(Cue.STAMP); onClose(); LifaMessenger.banner(cz2("貼好了。先往下走，回頭常常就懂了", "Pinned. Keep going; it often clears up later"), cz2("提問箱", "Questions"), "pin") }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "pin", enabled = t.isNotBlank())
        l.forEach { r -> StuckRow(vm, r) }
    } }
}

@Composable
private fun StuckRow(vm: LifaViewModel, r: RecordEntity, onGo: (() -> Unit)? = null) {
    val p = LifaTheme.colors; var open by rememberSaveable(r.id) { mutableStateOf(false) }; var a by rememberDraft("sta:${r.id}", r.body)
    LifaCard(Modifier.padding(top = 10.dp), accent = if (r.state == "ok") p.leaf else p.star, onClick = { open = !open; SoundFx.play(if (open) Cue.FOLD_OPEN else Cue.FOLD_CLOSE) }, menu = listOf(QuickItem("刪掉", "trash") { vm.delete(r) })) {
        Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(r.d("from") + (if (r.state == "ok") cz("・想通了", " · solved") else ""))
        if (r.state == "ok" && r.body.isNotBlank()) Text(r.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp))
        if (open && r.state != "ok") { TeaField(a, { a = it }, cz("想通了的話，用自己的話寫", "When it clicks, write it in your words"), Modifier.fillMaxWidth().padding(top = 10.dp), lines = 3, background = p.surface); Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { if (onGo != null) NookButton(cz("回去看那一課", "Open the lesson"), onGo, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "book"); NookButton(cz("解開了", "Solved"), { vm.act(cz2("解開一題", "Solved"), "bulb") { save(r.copy(state = "ok", body = a.trim(), updatedAt = TimeUtil.nowIso())); askKeep(r.refId, r.d("from"), listOf(r.title to a.trim())); practiceSkill("sk_star", 12) }; Drafts.clear("sta:${r.id}"); SoundFx.play(Cue.STAMP) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check", enabled = a.isNotBlank()) } }
    }
}

/** 提問箱：還沒解開的排前面。 */
@Composable
internal fun StuckPage(vm: LifaViewModel, onBack: () -> Unit, onLesson: (String) -> Unit) {
    val l = vm.recs(Desk.STUCK).sortedWith(compareBy<RecordEntity> { if (it.state == "ok") 1 else 0 }.thenByDescending { it.at })
    ScreenList { item(key = "h") { BackHead(cz("提問箱", "Question box"), onBack) }
        if (l.isEmpty()) item(key = "no") { EmptyState(cz("還沒有卡住的地方。上課時按「卡住了」，問題會放在這裡等你。", "Nothing here yet. Tap “I'm stuck” in class and your question waits here."), icon = "bulb") }
        l.forEach { r -> item(key = r.id) { StuckRow(vm, r, if (Academy.lesson(r.refId) != null) ({ onLesson(r.refId) }) else null) } } }
}

/** 自己問的題目：先想，再翻。 */
@Composable
internal fun MinePage(vm: LifaViewModel, onBack: () -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); val all = vm.recs(Desk.ASK); var run by remember { mutableStateOf<List<RecordEntity>?>(null) }; var at by remember { mutableIntStateOf(0) }; var see by remember { mutableStateOf(false) }; var edit by remember { mutableStateOf<RecordEntity?>(null) }; val due = Desk.due(all, d); val q = run?.getOrNull(at)
    ScreenList { item(key = "h") { BackHead(cz("我的題目", "My questions"), onBack) }
        if (q != null) { item(key = "b") { LifaProgressBar(at / run!!.size.toFloat(), color = p.star) }
            item(key = "q$at") { LifaCard(accent = p.ice) { Hint(q.d("from")); Text(q.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(vertical = 14.dp)); if (see) Text(q.body.ifBlank { cz("你沒有寫答案，照自己的理解判斷就好。", "No answer was written; judge by your own sense.") }, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp), color = p.ink, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface).padding(14.dp)) else NookButton(cz("想好了，翻開", "Show the answer"), { see = true; SoundFx.play(Cue.FLIP) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "eye", big = true) } }
            if (see) item(key = "g") { fun go(ok: Boolean) { vm.exec { askGrade(q, ok) }; SoundFx.play(if (ok) Cue.CHECK else Cue.PAGE); see = false; at++; if (at >= run!!.size) { run = null; at = 0 } }; Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { NookButton(cz("還不熟", "Not yet"), { go(false) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh"); NookButton(cz("說得出來", "Got it"), { go(true) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check") } } }
        else {
            item(key = "s") { LifaCard(accent = p.star) { Text(if (due.isEmpty()) cz("今天沒有要回來的", "Nothing due today") else cz("今天有 ${due.size} 題回來找你", "${due.size} back today"), style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(cz("連續五次說得出來就畢業。", "Five in a row and it graduates.")); val x = due.ifEmpty { all.filter { it.state != "ok" } }.take(12); if (x.isNotEmpty()) NookButton(if (due.isEmpty()) cz("想先練也可以", "Practise early") else cz("開始", "Start"), { run = x; at = 0; see = false; SoundFx.play(Cue.OPEN) }, Modifier.padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "play") } }
            if (all.isEmpty()) item(key = "no") { EmptyState(cz("上完一課，按「合上課本」。沒記住的那一段，點一下就會變成題目。", "After class, tap “Close the book”. Any part you missed becomes a question."), icon = "bulb") }
            all.sortedWith(compareBy<RecordEntity> { if (it.state == "ok") 1 else 0 }.thenBy { it.at }).take(80).forEach { r -> item(key = r.id) { ListRow(r.title, subtitle = r.d("from") + if (r.state == "ok") cz("・畢業了", " · graduated") else "・${r.num2.toInt()}/5", icon = if (r.state == "ok") "check" else "bulb", onClick = { edit = r }) } }
        } }
    edit?.let { r -> CrudSheet("改這一題", listOf(FieldSpec.Text("q", "問題", required = true), FieldSpec.Text("a", "答案", multiline = true)), mapOf("q" to r.title, "a" to r.body), onDismiss = { edit = null }, icon = "bulb", onSave = { v -> vm.save(r.copy(title = v.str("q").trim(), body = v.str("a").trim(), updatedAt = TimeUtil.nowIso())); null }, onDelete = { vm.delete(r) }) }
}
