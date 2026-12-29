// File: app/src/main/java/app/everley/lifaos/ui/screens/academy/LabPage.kt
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

/** 練習室：自言自語、教授辦公室、數學場、四項能力的入口。 */
@Composable
internal fun LabPage(vm: LifaViewModel, tabs: @Composable () -> Unit, go: (String) -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); val talks = vm.recs(Ac.TALK); val lines = vm.recs(app.everley.lifaos.data.repository.Vi.NOTE).filter(::hasLine); val c = LocalContext.current; val week = talks.filter { TimeUtil.dateOf(it.at)?.let { x -> x >= TimeUtil.weekStart() } == true }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "talk") {
            LifaCard(accent = p.sakura) {
                Text(cz("今天的自言自語", "Today's self-talk"), style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(SelfTalk.of(d.toEpochDay(), Math.floorMod(d.toEpochDay(), 3L).toInt()), style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) { NookButton(cz("開口說三分鐘", "Talk for three minutes"), { go("talk") }, Modifier.weight(1f), kind = ButtonKind.SAKURA, icon = "mic"); Spacer(Modifier.width(10.dp)); Column { Text("${week.sumOf { it.num }.toInt() / 60}", style = MaterialTheme.typography.headlineMedium, color = p.ink); Hint(cz("這週幾分鐘", "min this week")) } }
            }
        }
        item(key = "only") { LifaCard { ToggleRow("English Only", Lang.campus, { Lang.setCampus(c, it) }, subtitle = cz("整個校園改用英文；課文按一下看中文", "The whole campus speaks English; notes stay one tap away"), icon = "globe") } }
        item(key = "prof") { ListRow(cz("教授辦公室", "Professors' office"), subtitle = if (Professor.ready(c)) cz("六位教授都在", "All six professors are in") else cz("不需要 API，使用 ChatGPT 或離線回饋", "Use ChatGPT or local feedback without an API key"), icon = "school", onClick = { go("prof") }) }
        item(key = "h4") { SectionHeader(cz("四項能力", "Four skills")) }
        listOf(listOf("app:vocab/read", "閱讀", "Reading", "分級短文，點字查，放進單字卡", "Graded texts; tap a word to keep it", "book"), listOf("app:vocab/hear", "聽寫與跟讀", "Dictation & shadowing", "一句一句聽，看哪裡沒聽到", "Line by line, see what you missed", "ear"), listOf("app:vocab/speak", "口說與情境", "Speaking", "一分鐘限時說，和霖蘅演一段", "One-minute talks and scenes", "chat"), listOf("app:vocab/write", "寫作", "Writing", "每日題目、改寫、檢查", "Daily prompts and rewrites", "feather"), listOf("app:vocab/cards", "單字卡", "Word cards", "間隔重複，三個方向", "Spaced repetition, three ways", "cards"), listOf("app:vocab/rule", "文法", "Grammar", "先錯後講", "Try first, then learn why", "abc")).forEach { x -> item(key = x[0]) { ListRow(cz(x[1], x[2]), subtitle = cz(x[3], x[4]), icon = x[5], onClick = { go(x[0]) }) } }
        item(key = "gym") { ListRow(cz("數學練習場", "Maths gym"), subtitle = cz("十六種題型，現場出題，附過程", "Sixteen kinds, made fresh, with steps"), icon = "calc", onClick = { go("gym") }) }
        if (lines.isNotEmpty()) item(key = "lines") { MovieLines(vm) }
        if (talks.isNotEmpty()) { item(key = "th") { SectionHeader(cz("說過的話", "Things you said")) }; talks.sortedByDescending { it.at }.take(8).forEach { t -> item(key = t.id) { TalkRow(vm, t) } } }
    }
}

@Composable
private fun TalkRow(vm: LifaViewModel, t: RecordEntity) {
    val p = LifaTheme.colors; val playing by VoiceNotes.playing.collectAsStateWithLifecycle(); var open by remember { mutableStateOf(false) }
    LifaCard(onClick = { open = !open }) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(t.title, style = MaterialTheme.typography.titleSmall, color = p.ink); Hint("${TimeUtil.friendly(t.at)}・${t.num.toInt()} 秒") }; if (t.d("voice").isNotBlank()) IconCircleButton(if (playing == t.d("voice")) "pause" else "play", "聽自己說的", { VoiceNotes.toggle(t.d("voice")) }, size = 40.dp) }
        if (open) { if (t.body.isNotBlank()) Text(t.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp)); if (t.d("back").isNotBlank()) Feedback(t.d("back")); NookButton("刪掉", { vm.delete(t) }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "x", small = true) } }
}

/** 自言自語：三個難度，錄起來回放，也可以交給口說教授。 */
@Composable
internal fun TalkPage(vm: LifaViewModel, onBack: () -> Unit) {
    val p = LifaTheme.colors; val c = LocalContext.current; val co = rememberCoroutineScope(); val d = TimeUtil.today().toEpochDay(); var lv by rememberSaveable { mutableStateOf(Math.floorMod(d, 3L).toInt()) }; var skip by rememberSaveable { mutableStateOf(0) }; val q = SelfTalk.of(d + skip, lv)
    var voice by rememberSaveable { mutableStateOf("") }; var sec by rememberSaveable { mutableStateOf(0) }; var back by rememberSaveable { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }; var note by rememberSaveable { mutableStateOf("") }; val id = rememberSaveable { TimeUtil.newId("tk") }
    fun keep(b: String) = vm.save(RecordEntity(id, Ac.TALK, q, note, num = sec.toDouble(), at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso(), data = mapOf("voice" to voice, "back" to b, "lv" to "$lv")))
    ScreenList {
        item(key = "h") { BackHead(cz("自言自語", "Self-talk"), onBack) }
        item(key = "lv") { SegTabs(listOf(ChipOption("0", cz("叫出名字", "Name it")), ChipOption("1", cz("旁白", "Narrate it")), ChipOption("2", cz("想一想", "Argue it"))), "$lv", { lv = it.toInt() }) }
        item(key = "q") { LifaCard(accent = p.star) { Text(q, style = MaterialTheme.typography.headlineSmall, color = p.ink); Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { SayButton(q); NookButton(cz("換一題", "Another"), { skip++; SoundFx.play(Cue.PAGE) }, kind = ButtonKind.GHOST, icon = "refresh", small = true) }; Hint(cz("不會的字用繞的：the thing you use to…。停下來也沒關係，不用重來。", "Missing a word? Walk around it: the thing you use to… Pauses are fine. Don't restart."), Modifier.padding(top = 10.dp)) } }
        item(key = "rec") { LifaCard { RecordRow(voice, sec) { v, s -> voice = v; sec = s; keep("") ; vm.act("自言自語", "mic") { practiceSkill("sk_lang", (6 + s / 15).coerceAtMost(24)) } }; if (voice.isBlank()) Hint(cz("先錄 30 秒就好。錄音只留在手機裡。", "Thirty seconds is plenty. Recordings stay on this phone."), Modifier.padding(top = 8.dp)) } }
        if (voice.isNotBlank()) item(key = "after") { LifaCard {
            TeaField(note, { note = it }, cz("想打字的話：剛剛說了什麼", "Optional: type what you said"), Modifier.fillMaxWidth(), lines = 3, background = LifaTheme.colors.surface2)
            NookButton(if (busy) "教授在聽…" else cz("請口說教授聽", "Ask the speaking professor"), { if (!Professor.ready(c)) { back = Professor.offline("speak", note, sec); keep(back) } else { busy = true; co.launch { val r = Professor.ask(c, Professor.who("speak"), "speak", q, note, VoiceNotes.file(voice)); busy = false; back = if (r.ok) r.text else r.why; if (r.ok) keep(r.text) } } }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "mic", enabled = !busy)
            if (back.isNotBlank()) Feedback(back)
        } }
    }
}

/** 教授辦公室：放金鑰、選一位教授、問問題。 */
@Composable
internal fun OfficePage(vm: LifaViewModel, onBack: () -> Unit) {
    val p = LifaTheme.colors; val c = LocalContext.current; val co = rememberCoroutineScope(); var key by remember { mutableStateOf(Professor.key(c)) }; var saved by remember { mutableStateOf(key.isNotBlank()) }; var who by rememberSaveable { mutableStateOf("all") }; var q by rememberDraft("prof:$who"); var busy by remember { mutableStateOf(false) }; var say by rememberSaveable(who) { mutableStateOf("") }; val w = Professor.who(who)
    val asked = vm.recs(Ac.WORK).filter { it.d("kind") == "chat" && it.tag == who }.sortedByDescending { it.at }
    ScreenList {
        item(key = "h") { BackHead(cz("教授辦公室", "Professors' office"), onBack) }
        item(key = "chatgpt") {
            LifaCard(accent = p.leaf) {
                Text("ChatGPT 教室", style = MaterialTheme.typography.titleLarge, color = p.ink)
                Hint("會員和 API 分開。不需要申請金鑰；複製題目到 ChatGPT 網頁或 App，也可以開語音練習。只會複製你選的文字，不會自動傳送其他紀錄。")
                var taskKind by rememberSaveable { mutableStateOf("lesson") }
                val record = vm.recs(Ac.LESSON).filter { it.state == "done" }
                val notes = vm.recs(PRACTICE_NOTE)
                val reviewCount = record.sumOf { it.d("rvAttempts").toIntOrNull() ?: 0 }
                val reviewHits = record.sumOf { it.d("rvHits").toIntOrNull() ?: 0 }
                val summary = "已上完 " + record.size + " 課；有 " + notes.size + " 份練習筆記，其中 " + notes.count { it.d("hint") != "1" } + " 份自己試過。新複習紀錄 " + reviewHits + " / " + reviewCount + " 次答對（較早紀錄可能沒有這項資料）。課程：" + record.groupingBy { it.tag }.eachCount().entries.sortedByDescending { it.value }.take(8).joinToString("、") { (k, n) -> Campus.name(k).first + " " + n + " 課" }
                if (taskKind == "report") Hint("只複製課程與次數摘要，不包含原文、身心狀態或私密記錄。")
                ChoiceChipRow(listOf(ChipOption("lesson", "上課"), ChipOption("write", "作業"), ChipOption("voice", "口說"), ChipOption("paper", "考卷"), ChipOption("report", "學習報告")), taskKind, { taskKind = it })
                NookButton("複製教學提示詞", {
                    ShareOut.copy(c, Professor.prompt(w, taskKind, q.ifBlank { "請先問我想學什麼、目前程度和可用時間。" }, if (taskKind == "report") summary else ""), "ChatGPT 教學提示詞")
                    LifaMessenger.banner("已複製。貼到 ChatGPT 開始學習。", "ChatGPT", "copy")
                }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "copy")
                NookButton("開啟 ChatGPT", { Online.open(c, "https://chatgpt.com/") }, Modifier.fillMaxWidth().padding(top = 6.dp), kind = ButtonKind.SOFT, icon = "globe")
            }
        }
        item(key = "key") {
            LifaCard(accent = if (saved) p.leaf else p.star) {
                if (saved) Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("key", null, size = 28.dp); Column(Modifier.weight(1f).padding(start = 10.dp)) { Text(cz("金鑰放好了", "Key saved"), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("加密放在這支手機，不進備份") }; NookButton("拿掉", { Professor.setKey(c, ""); key = ""; saved = false }, kind = ButtonKind.GHOST, small = true) }
                else {
                    Text(cz("進階選項：自備 API 金鑰", "Optional: bring your own API key"), style = MaterialTheme.typography.titleLarge, color = p.ink)
                    listOf("打開 Google AI Studio，用你的 Google 帳號登入", "按 Create API key，複製那一串", "貼在下面。免費方案每天有次數上限，用完隔天重算").forEachIndexed { i, s -> app.everley.lifaos.ui.screens.daily.StepLine(i + 1, s) }
                    Text("免費方案送出的作業，Google 可以拿去改進產品，也可能有人工審閱。所以不要寫真實姓名、地址、健康或日記內容。需年滿 18 歲。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(vertical = 8.dp))
                    NookButton("打開 AI Studio", { Online.open(c, Professor.WHERE) }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "globe")
                    TeaField(key, { key = it.trim() }, "貼上金鑰", Modifier.fillMaxWidth().padding(top = 8.dp), background = LifaTheme.colors.surface2); NookButton("放好", { saved = Professor.setKey(c, key) && key.isNotBlank(); if (saved) SoundFx.play(Cue.KEY) else app.everley.lifaos.ui.components.LifaMessenger.banner("手機的保險箱現在不能用，重開機再試", "金鑰", "lock") }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.LEAF, icon = "key", enabled = key.length > 20)
                    Hint("不想申請也沒關係：每份作業都能先給離線教授看，或複製題目去問你常用的 AI。", Modifier.padding(top = 8.dp))
                }
            }
        }
        item(key = "lv") { val me = Ac.me(vm.recs(Ac.ME)); val now = Ac.level(me, vm.recs("en_test")); LifaCard { Text(cz("我的英文程度", "My English level"), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(cz("教授照這個程度說話。沒選就看最近一次程度小測。", "Professors pitch their English to this level.")); ChoiceChipRow(Ac.LEVELS.map { (k, n) -> ChipOption(k, "$k $n") }, now, { k -> vm.save(me.with("en" to if (me.d("en") == k) "" else k)) }) } }
        item(key = "who") { ChoiceChipRow(Professor.staff.map { ChipOption(it.id, if (Lang.en || Lang.campus) it.en.substringBefore(',') else it.zh.substringAfter(' '), it.icon) }, who, { who = it }) }
        item(key = "ask") { LifaCard(accent = hexColor(w.color)) { Text(cz(w.zh, w.en), style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(w.about); TeaField(q, { q = it }, cz("想問什麼？中文英文都可以", "Ask anything, in English if you can"), Modifier.fillMaxWidth().padding(top = 10.dp), lines = 3, background = LifaTheme.colors.surface2)
            NookButton(if (busy) "教授在想…" else cz("問", "Ask"), { if (!Professor.ready(c)) { ShareOut.copy(c, Professor.prompt(w, "chat", "Office hours question", q), "問教授"); LifaMessenger.banner("題目複製好了，貼到你常用的 AI 就能問", w.zh, "copy") } else { busy = true; co.launch { val r = Professor.ask(c, w, "chat", "Office hours question", q); busy = false; say = if (r.ok) r.text else r.why; if (r.ok) { vm.save(RecordEntity(TimeUtil.newId("aw"), Ac.WORK, q.take(40), q, tag = who, at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso(), data = mapOf("back" to r.text, "by" to w.zh, "kind" to "chat"))); q = "" } } } }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = w.icon, enabled = q.isNotBlank() && !busy)
            if (say.isNotBlank()) Feedback(say) } }
        asked.drop(if (say.isNotBlank()) 1 else 0).take(10).forEach { a -> item(key = a.id) { var open by remember { mutableStateOf(false) }; LifaCard(onClick = { open = !open }) { Text(a.body, style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = if (open) 50 else 2, overflow = TextOverflow.Ellipsis); Hint(TimeUtil.friendly(a.at)); if (open) Feedback(a.d("back")) } } }
    }
}

/** 數學練習場 */
@Composable
internal fun GymPage(vm: LifaViewModel, onBack: () -> Unit) {
    val p = LifaTheme.colors; var kind by rememberSaveable { mutableStateOf("int") }; var lv by rememberSaveable { mutableStateOf(0) }; var n by rememberSaveable { mutableStateOf(kotlin.random.Random.nextInt(1, 1_000_000)) }; var t by rememberSaveable(n) { mutableStateOf("") }; var out by rememberSaveable(n) { mutableStateOf(0) }; var run by rememberSaveable { mutableStateOf(0) }; var tot by rememberSaveable { mutableStateOf(0) }
    val k = Gym.kind(kind); val q = remember(kind, lv, n) { k.make(kotlin.random.Random(n), lv) }; val les = Academy.lesson("math-${k.lesson}")
    fun check() { if (t.isBlank() || out != 0) return; tot++; if (Gym.same(t, q.answer)) { out = 1; run++; SoundFx.play(Cue.CHECK); if (run % 5 == 0) vm.act("數學練習場", "calc") { practiceSkill("sk_caravan", 12) } } else { out = 2; SoundFx.play(Cue.POP) } }
    ScreenList {
        item(key = "h") { BackHead(cz("數學練習場", "Maths gym"), onBack) { if (tot > 0) TagChip("$run／$tot", icon = "check", accent = p.leaf) } }
        item(key = "k") { ChoiceChipRow(Gym.kinds.map { ChipOption(it.id, cz(it.zh, it.en)) }, kind, { kind = it; n++ }) }; item(key = "lv") { SegTabs(listOf(ChipOption("0", cz("暖身", "Warm-up")), ChipOption("1", cz("一般", "Standard")), ChipOption("2", cz("挑戰", "Stretch"))), "$lv", { lv = it.toInt(); n++ }) }
        item(key = "q") { LifaCard(accent = p.ice) {
            Text(q.ask, style = MaterialTheme.typography.headlineSmall, color = p.ink)
            TeaField(t, { if (out == 0) t = it }, cz("答案（分數寫 3/4）", "Answer (fractions as 3/4)"), Modifier.fillMaxWidth().padding(top = 14.dp), onSend = { check() }, background = LifaTheme.colors.surface2)
            if (out == 0) Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton(cz("看過程", "Show steps"), { out = 3 }, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "eye"); NookButton(cz("對答案", "Check"), { check() }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check", enabled = t.isNotBlank()) }
            else { Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(22.dp)).background(if (out == 1) p.mix(p.leaf, 0.3f) else p.mix(p.star, 0.3f)).padding(14.dp)) { Text(when (out) { 1 -> cz("對了：", "Yes: "); 2 -> cz("答案是 ", "It's "); else -> cz("答案 ", "Answer ") } + q.answer, style = MaterialTheme.typography.titleLarge, color = p.ink); Text(q.steps, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp)) }; NookButton(cz("下一題", "Next"), { n = kotlin.random.Random.nextInt(1, 1_000_000); SoundFx.play(Cue.PAGE) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "chev", big = true) }
        } }
        if (les != null) item(key = "les") { Hint(cz("卡住的話，回去看第 ${les.n} 課《${les.zh}》。", "Stuck? Go back to lesson ${les.n}, ${les.en}."), Modifier.padding(horizontal = 6.dp)) }
    }
}
