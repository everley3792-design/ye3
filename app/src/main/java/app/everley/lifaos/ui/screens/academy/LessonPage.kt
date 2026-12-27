// File: app/src/main/java/app/everley/lifaos/ui/screens/academy/LessonPage.kt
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 一課：圖、課文、英文摘要、關鍵詞、作業、小考。 */
@Composable
internal fun LessonPage(scope: AppScope, l: Academy.Lesson, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val ctx = LocalContext.current; val course = Academy.course(l.course)!!; val rec = vm.recs(Ac.LESSON); val mine = rec.firstOrNull { it.refId == l.id }; val cards = vm.rows("vocab") { it.vocabCardDao().observeAll() }
    val only = Lang.en || Lang.campus; var zh by rememberSaveable(l.id) { mutableStateOf(!only) }; var pick by rememberSaveable(l.id) { mutableStateOf(List(l.asks.size) { -1 }) }; var hand by rememberSaveable(l.id) { mutableStateOf(false) }; var big by remember { mutableStateOf(false) }
    val seed = remember(l.id) { TimeUtil.today().dayOfYear }; val art = Academy.art(l.art); val at by Speak.at.collectAsStateWithLifecycle(); val works = vm.recs(Ac.WORK).filter { it.refId == l.id }
    DisposableEffect(l.id) { onDispose { Speak.stop() } }
    val right = l.asks.indices.count { i -> pick[i] >= 0 && Academy.mixed(l.asks[i], seed)[pick[i]].second }; val all = pick.none { it < 0 }; val share = if (l.asks.isEmpty()) 1f else right / l.asks.size.toFloat()
    ScreenList {
        item(key = "head") { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "回上一頁", onBack, size = 46.dp); Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) { Text(cz(course.zh, course.en) + "　${l.n}/${course.lessons.size}", style = MaterialTheme.typography.labelMedium, color = p.ink2); Text(cz(l.zh, l.en), style = MaterialTheme.typography.headlineSmall, color = p.ink) } } }
        if (art != null) item(key = "art") { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).clickable(role = Role.Button) { big = true }) { Pic(art.uri, Modifier.fillMaxWidth().heightIn(max = 340.dp).aspectRatio(rememberPic(art.uri, 1080)?.let { it.width / it.height.toFloat() } ?: 1.3f), edge = 1080, contentScale = ContentScale.Fit, description = art.zh); Text("${cz(art.zh, art.en)}　${cz(art.byZh, art.by)}　${art.year}", style = MaterialTheme.typography.labelSmall, color = p.ink2, modifier = Modifier.padding(12.dp)) } }
        if (l.eng.isNotBlank()) item(key = "en") { Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.mix(p.ice, 0.26f)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) { app.everley.lifaos.ui.screens.growth.HoldText(l.eng, Modifier.weight(1f), MaterialTheme.typography.titleMedium, from = l.en); Spacer(Modifier.width(10.dp)); SayButton(l.eng) } }
        if (only) item(key = "peek") { NookButton(if (zh) "Hide the Chinese notes" else "Show the full notes in Chinese", { zh = !zh }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "eye") }
        if (zh) l.text.forEachIndexed { i, t -> item(key = "t$i") { app.everley.lifaos.ui.screens.growth.HoldText(t, from = l.zh, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(if (at == i) p.mix(p.star, 0.35f) else if (t.startsWith("例題") || "例題：" in t) p.mix(hexColor(course.color), 0.16f) else p.surface).padding(16.dp)) } }
        if (zh) item(key = "read") { NookButton(if (at >= 0) "停" else "唸課文給我聽", { if (at >= 0) Speak.stop() else Speak.read(ctx, l.text, 0.95f, onFail = { LifaMessenger.banner("這支手機還沒有語音，到系統設定搜尋「文字轉語音」", "學院", "sound") }) {} }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "sound") }
        if (l.terms.isNotEmpty()) { item(key = "th") { SectionHeader(cz("關鍵詞", "Key terms")) }; item(key = "terms") { LifaCard { l.terms.forEach { t -> val (en, cn) = if (t.zh.any { it in 'a'..'z' }) t.zh to t.en else t.en to t.zh; val has = cards.any { it.word.equals(en, true) }; Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { app.everley.lifaos.ui.screens.growth.HoldText(en, style = MaterialTheme.typography.titleMedium, from = l.zh); Text(cn, style = MaterialTheme.typography.bodyMedium, color = p.ink2) }; SayButton(en, 38.dp); Spacer(Modifier.width(8.dp)); IconCircleButton(if (has) "check" else "plus", if (has) "在單字卡裡了" else "放進單字卡", { if (!has) vm.save(VocabCardEntity(id = TimeUtil.newId("vc"), word = en, zh = cn, partOfSpeech = course.zh, enDef = l.eng, source = "academy", createdAt = TimeUtil.nowIso()), en) }, size = 40.dp, background = if (has) p.mix(p.leaf, 0.4f) else p.surface2) } } } } }
        if (l.book.isNotBlank()) item(key = "book") { val s = Academy.library.firstOrNull { it.url == "gut:${l.book}" }; if (s != null) SourceRow(scope, s) }
        if (l.task.isNotBlank()) item(key = "task") {
            LifaCard(accent = p.star) {
                Text(cz("作業", "Homework"), style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(l.task, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton(cz("寫下來交", "Hand it in"), { hand = true }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "feather"); if (l.course == "math") NookButton(cz("做練習題", "Practise"), { scope.open("academy/gym") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "calc") }
                if (works.isNotEmpty()) TagChip(cz("交過 ${works.size} 份", "${works.size} handed in"), icon = "check", accent = p.leaf, modifier = Modifier.padding(top = 8.dp))
            }
        }
        if (l.asks.isNotEmpty()) item(key = "qh") { SectionHeader(cz("小考", "Quick quiz")) }
        l.asks.forEachIndexed { i, a -> item(key = "q$i") { AskCard(a, seed, pick[i]) { k -> if (pick[i] < 0) pick = pick.toMutableList().also { it[i] = k } } } }
        item(key = "end") {
            Column {
                if (all && l.asks.isNotEmpty()) { val s = Senpai.pick(if (share >= 0.99f) Senpai.good else Senpai.soft, l.id.hashCode().toLong()); Bubble(cz("學姊霖蘅", "Rainne"), s.zh, s.en); Spacer(Modifier.height(10.dp)) }
                NookButton(if (mine?.state == "done") cz("再上一次，記起來", "Log another round") else cz("上完這一課", "Finish this lesson"), { vm.did("上完《${l.zh}》", course.icon, "記在成績單和今天的課表", "academy/course") { lessonDone(l.id, share) }; if (Joins.on("class_words")) vm.exec { l.terms.forEach { t -> val (en, cn) = if (t.zh.any { it in 'a'..'z' }) t.zh to t.en else t.en to t.zh; if (cards.none { it.word.equals(en, true) }) save(VocabCardEntity(id = TimeUtil.newId("vc"), word = en, zh = cn, partOfSpeech = course.zh, enDef = l.eng, source = "academy", createdAt = TimeUtil.nowIso())) } }; course.lessons.getOrNull(l.n)?.let { nx -> LifaMessenger.banner("下一課：${nx.zh}", course.zh, course.icon) }; onBack() }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "check", big = true, enabled = all || l.asks.isEmpty())
                if (!all && l.asks.isNotEmpty()) Hint(cz("小考選完就能下課，錯了也算上完。", "Answer the quiz to finish. Wrong answers still count."), Modifier.padding(top = 6.dp, start = 6.dp))
            }
        }
    }
    if (hand) HandIn(vm, l.zh, l.task, l.id, when (l.course) { "write", "lit" -> "write"; "speak" -> "speak"; "drawing", "design", "arthistory" -> "art"; "occult" -> "lore"; else -> "all" }) { hand = false }
    if (big && art != null) Viewer.show(listOf(art.uri), 0).also { big = false }
}

/** 一題選擇：選了就看得到為什麼。 */
@Composable
internal fun AskCard(a: Academy.Ask, seed: Int, got: Int, reveal: Boolean = true, onPick: (Int) -> Unit) {
    val p = LifaTheme.colors; val l = remember(a, seed) { Academy.mixed(a, seed) }; val show = reveal && got >= 0
    LifaCard {
        Text(a.q, style = MaterialTheme.typography.titleMedium, color = p.ink)
        l.forEachIndexed { k, (s, ok) ->
            val tone = when { show && ok -> p.mix(p.leaf, 0.45f); show && k == got -> p.mix(p.coral, 0.32f); !show && k == got -> p.mix(p.star, 0.5f); else -> p.surface2 }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(tone).clickable(role = Role.RadioButton) { if (!show) { SoundFx.play(if (!reveal) Cue.TAP else if (ok) Cue.CHECK else Cue.POP); onPick(k) } }.padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) { Text(s, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f)); if (show && ok) LifaIcon("check", "對的", size = 18.dp, tint = p.inkOf(p.leaf)) }
        }
        if (show && a.why.isNotBlank()) Text(a.why, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 10.dp))
    }
}

/** 交作業：寫字、錄音或貼圖，然後選教授。 */
@Composable
internal fun HandIn(vm: LifaViewModel, title: String, task: String, ref: String, staff: String, kind0: String = "", onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); val key = "ho:$ref:${task.hashCode()}"; var t by rememberDraft(key); var voice by rememberSaveable { mutableStateOf("") }; var sec by rememberSaveable { mutableStateOf(0) }; var pic by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }; var back by rememberSaveable { mutableStateOf("") }; val kind = kind0.ifBlank { when (staff) { "write" -> "write"; "speak" -> "speak"; else -> "help" } }; val who = Professor.who(staff); val id = rememberSaveable { TimeUtil.newId("aw") }
    fun keep(b: String, by: String) { vm.save(RecordEntity(id, Ac.WORK, title, t.trim(), images = listOf(pic).filter { it.isNotBlank() }, refId = ref, tag = staff, at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso(), data = mapOf("task" to task, "back" to b, "by" to by, "voice" to voice, "sec" to "$sec", "kind" to kind))) }
    TeaSheet(onClose) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(cz("交作業", "Hand in"), style = MaterialTheme.typography.headlineSmall, color = p.ink); Text(task, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
            TeaField(t, { t = it }, if (staff == "speak") cz("可以寫重點，也可以只錄音", "Notes are optional; you can just record") else cz("寫在這裡", "Write here"), Modifier.fillMaxWidth(), lines = 5, background = LifaTheme.colors.surface2)
            val n = Regex("[A-Za-z']+").findAll(t).count(); if (n > 3) Hint(cz("$n 個英文字", "$n words"), Modifier.padding(top = 4.dp, start = 6.dp))
            RecordRow(voice, sec) { v, s -> voice = v; sec = s }
            if (staff == "art") { val shot = rememberPhotoPick(1f) { pic = it }; Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { if (pic.isNotBlank()) { Pic(pic, Modifier.size(86.dp).clip(RoundedCornerShape(18.dp)), edge = 220); Spacer(Modifier.width(10.dp)) }; NookButton(if (pic.isBlank()) "貼一張圖" else "換一張", { shot() }, kind = ButtonKind.SOFT, icon = "image", small = true) }; Hint("圖只留在手機裡，教授看到的是文字。", Modifier.padding(top = 4.dp)) }
            val has = t.isNotBlank() || voice.isNotBlank() || pic.isNotBlank()
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton(cz("收好就好", "Just save"), { keep(back, ""); Drafts.clear(key); vm.act(title, "feather") { practiceSkill(Ac.skill(ref.substringBefore('-')), 12) }; onClose() }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "folder", enabled = has && !busy)
                NookButton(if (busy) "教授在看了…" else cz("交給教授", "Send to professor"), {
                    if (!Professor.ready(ctx)) { val o = Professor.offline(kind, t, sec); back = o; keep(o, "offline") }
                    else { busy = true; co.launch { val r = Professor.ask(ctx, who, kind, task, t, voice.takeIf { it.isNotBlank() }?.let { VoiceNotes.file(it) }); busy = false; if (r.ok) { back = r.text; keep(r.text, who.zh); SoundFx.play(Cue.MSG_IN) } else { back = r.why + "\n\n" + Professor.offline(kind, t, sec); keep(back, "offline") } } }
                }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = who.icon, enabled = has && !busy)
            }
            if (!Professor.ready(ctx)) Hint(cz("還沒放金鑰，先由離線教授看。要 AI 教授的話，到「練習室 → 教授辦公室」設定。", "No key yet, so the offline professor will look first. Set one up in the professors' office."), Modifier.padding(top = 8.dp))
            NookButton(cz("複製題目去問別的 AI", "Copy as a prompt for another AI"), { ShareOut.copy(ctx, Professor.prompt(who, kind, task, t), "作業題目") }, Modifier.fillMaxWidth().padding(top = 6.dp), kind = ButtonKind.GHOST, icon = "copy", enabled = t.isNotBlank())
            if (back.isNotBlank()) { Feedback(back); NookButton(cz("收好", "Keep it"), { Drafts.clear(key); vm.act(title, "feather") { practiceSkill(Ac.skill(ref.substringBefore('-')), 18) }; onClose() }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "check") }
        }
    }
}

/** 教授的回覆：## 是小標，・和 - 是條列，** 是粗體 */
@Composable
internal fun Feedback(s: String) {
    val p = LifaTheme.colors
    Column(Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(26.dp)).background(p.mix(p.star, 0.2f)).padding(16.dp)) {
        s.lines().forEach { l0 -> val l = l0.trim(); if (l.isEmpty()) { Spacer(Modifier.height(6.dp)); return@forEach }
            if (l.startsWith("#")) Text(l.trimStart('#', ' ').replace("**", ""), style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
            else Text(androidx.compose.ui.text.buildAnnotatedString { l.replace(Regex("^[-*] "), "・").split("**").forEachIndexed { i, x -> if (i % 2 == 1) { pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)); append(x); pop() } else append(x) } }, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(vertical = 2.dp)) }
    }
}

/** 一顆錄音鈕：錄、停、聽、重錄 */
@Composable
internal fun RecordRow(voice: String, sec: Int, onDone: (String, Int) -> Unit) {
    val p = LifaTheme.colors; val on by VoiceNotes.recording.collectAsStateWithLifecycle(); val playing by VoiceNotes.playing.collectAsStateWithLifecycle(); val now = rememberNow(on, 500); val ctx = LocalContext.current
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok -> if (ok) VoiceNotes.start() else LifaMessenger.banner("沒有麥克風權限，用寫的也可以", "學院", "mic") }
    DisposableEffect(Unit) { onDispose { if (VoiceNotes.recording.value) VoiceNotes.cancel(); VoiceNotes.stopPlay() } }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NookButton(if (on) "停" else if (voice.isBlank()) "錄音" else "重錄", { if (on) VoiceNotes.stop()?.let { onDone(it.first, it.second) } else if (Ear.allowed(ctx)) { Speak.stop(); VoiceNotes.start() } else ask.launch(android.Manifest.permission.RECORD_AUDIO) }, kind = if (on) ButtonKind.SAKURA else ButtonKind.SOFT, icon = if (on) "pause" else "mic")
        if (on) Text(TimeUtil.mmss(VoiceNotes.elapsedMs().coerceAtLeast(now * 0)), style = MaterialTheme.typography.titleLarge, color = p.ink)
        else if (voice.isNotBlank()) NookButton(if (playing == voice) "停" else "聽 $sec 秒", { VoiceNotes.toggle(voice) }, kind = ButtonKind.GHOST, icon = if (playing == voice) "pause" else "play")
    }
}

/** 所有交過的作業。 */
@Composable
internal fun WorksPage(vm: LifaViewModel, onBack: () -> Unit) {
    val p = LifaTheme.colors; val l = vm.recs(Ac.WORK).sortedByDescending { it.at }; var open by rememberSaveable { mutableStateOf("") }; val playing by VoiceNotes.playing.collectAsStateWithLifecycle()
    ScreenList {
        item(key = "h") { BackHead(cz("我的作業", "My work"), onBack) }
        if (l.isEmpty()) item { EmptyState("還沒有交過作業。每一課最後都有一題，寫三句也算。", icon = "feather") }
        l.forEach { w -> item(key = w.id) { LifaCard(onClick = { open = if (open == w.id) "" else w.id }) {
            Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(w.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(TimeUtil.friendly(w.at) + if (w.d("by") == "offline") "・離線教授看過" else if (w.d("by").isNotBlank()) "・${w.d("by")}看過" else "") }; if (w.d("voice").isNotBlank()) IconCircleButton(if (playing == w.d("voice")) "pause" else "play", "播放錄音", { VoiceNotes.toggle(w.d("voice")) }, size = 40.dp) }
            if (w.body.isNotBlank()) Text(w.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, maxLines = if (open == w.id) 200 else 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp)); w.images.firstOrNull()?.let { Pic(it, Modifier.padding(top = 8.dp).size(120.dp).clip(RoundedCornerShape(18.dp)), edge = 480) }
            if (open == w.id) { if (w.d("back").isNotBlank()) Feedback(w.d("back")); NookButton("刪掉這份", { vm.delete(w) }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "x", small = true) }
        } } }
    }
}

@Composable internal fun BackHead(t: String, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "回上一頁", onBack, size = 46.dp); Text(t, style = MaterialTheme.typography.headlineSmall, color = LifaTheme.colors.ink, modifier = Modifier.weight(1f).padding(start = 12.dp)); trailing() } }

/** 名畫牆：39 張公版名畫，點開可以放大。 */
@Composable
internal fun GalleryPage(onBack: () -> Unit) {
    val p = LifaTheme.colors; val g = Academy.gallery
    ScreenList {
        item(key = "h") { BackHead(cz("名畫牆", "The Gallery"), onBack) }; item(key = "n") { Hint(cz("都是芝加哥藝術博物館的公版收藏。點開可以放大，長按能存去當參考。", "Public-domain works from the Art Institute of Chicago. Tap to zoom."), Modifier.padding(horizontal = 6.dp)) }
        g.chunked(2).forEachIndexed { r, row -> item(key = "r$r") { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { row.forEachIndexed { k, a -> Column(Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.OPEN); Viewer.show(g.map { it.uri }, r * 2 + k) }.padding(8.dp)) { Pic(a.uri, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)), edge = 480, description = a.zh); Text(cz(a.zh, a.en), style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp)); Hint("${cz(a.byZh, a.by)}　${a.year}") } }; if (row.size == 1) Spacer(Modifier.weight(1f)) } } }
    }
}
