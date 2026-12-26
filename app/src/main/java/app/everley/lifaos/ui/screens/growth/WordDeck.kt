// File: app/src/main/java/app/everley/lifaos/ui/screens/growth/WordDeck.kt
package app.everley.lifaos.ui.screens.growth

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
import androidx.compose.material3.Text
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
import app.everley.lifaos.audio.Speak
import app.everley.lifaos.data.content.EnglishPack
import app.everley.lifaos.data.content.Fsrs
import app.everley.lifaos.data.repository.SRS_MAX
import app.everley.lifaos.data.repository.gradeWord
import app.everley.lifaos.ui.screens.common.DexProgress
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import kotlin.math.abs
import kotlin.math.sign

/** 單字卡：一疊真的可以拿起來甩的卡片。右邊是記得，左邊是忘了，往上是太簡單，往下是有點難。 */
@Composable
fun VocabCards(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val ctx = LocalContext.current
    val cards = vm.rows("vocab") { it.vocabCardDao().observeAll() }; val today = TimeUtil.todayKey(); val mem = vm.recs("fsrs").associateBy { it.refId }
    val did = vm.recs("meta").firstOrNull { it.id == "srs" }?.takeIf { it.d("day") == today }?.num?.toInt() ?: 0
    var play by rememberSaveable { mutableStateOf("flip") }; var extra by rememberSaveable { mutableIntStateOf(0) }; var q by rememberSaveable { mutableStateOf("") }; var editing by remember { mutableStateOf<VocabCardEntity?>(null) }; var look by remember { mutableStateOf("") }; var said by remember { mutableStateOf("") }
    val open = cards.filter { it.nextReview.isBlank() || it.nextReview <= today }; val list = open.sortedWith(compareBy({ it.nextReview.isBlank() }, { it.nextReview }, { it.id })).take((SRS_MAX + extra - did).coerceAtLeast(0))
    // 分享進來的單字
    val drop = vm.recs("wordin"); LaunchedEffect(drop.firstOrNull()?.id) { drop.firstOrNull()?.let { look = it.title; vm.exec { delete(it) } } }
    fun grade(c: VocabCardEntity, g: Fsrs.Grade) { vm.exec { val d = gradeWord(c.id, g); said = if (d == 0) "「${c.word}」等一下再來一次" else "「${c.word}」$d 天後再見" } }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "mode") { SegTabs(listOf(ChipOption("flip", "卡片"), ChipOption("cloze", "挖空"), ChipOption("hear", "聽寫"), ChipOption("spell", "拼字")), play, { play = it }) }
        item(key = "deck") {
            val c = list.firstOrNull()
            if (c == null) LifaCard(accent = p.leaf) { Text(if (cards.isEmpty()) "字庫還是空的" else "今天的看完了，$did 張", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(if (cards.isEmpty()) "先從下面的 B2–C1 單字裡放十張進來。" else "剩下的明天自己會來。幾天沒開也沒關係，隔久了還記得，會記得更牢。"); if (open.isNotEmpty()) NookButton("今天想多看六張", { extra += 6 + (did - SRS_MAX - extra).coerceAtLeast(0) }, Modifier.padding(top = 10.dp), kind = ButtonKind.SOFT, small = true) }
            else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("還有 ${list.size} 張" + if (said.isNotBlank()) "　$said" else "", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(bottom = 8.dp))
                when (play) {
                    "hear", "spell" -> LifaCard { key(c.id, c.updatedAt, play) { val done: (Boolean) -> Unit = { ok -> grade(c, if (ok) Fsrs.Grade.GOOD else Fsrs.Grade.AGAIN) }; if (play == "hear") DictateGame(c, done) else SpellGame(c, done) } }
                    "cloze" -> key(c.id, c.updatedAt) { Cloze(c) { grade(c, it) } }
                    else -> CardStack(list.take(4), { it.id + it.updatedAt }, { grade(it, Fsrs.Grade.GOOD) }, { grade(it, Fsrs.Grade.AGAIN) }, { grade(it, Fsrs.Grade.EASY) }, { grade(it, Fsrs.Grade.HARD) }, { x -> mem[x.id] }) { look = it }
                }
            }
        }
        item(key = "more") { PackCard(vm, cards) }
        item(key = "find") { Row(verticalAlignment = Alignment.CenterVertically) { TeaField(q, { q = it }, "找卡片，或查一個新的字", Modifier.weight(1f)); Spacer(Modifier.width(8.dp)); IconCircleButton("search", "查字典", { if (q.isNotBlank()) look = q.trim() }, size = 46.dp); Spacer(Modifier.width(6.dp)); IconCircleButton("plus", "自己寫一張", { editing = VocabCardEntity(id = TimeUtil.newId("vc"), word = q.trim(), createdAt = TimeUtil.nowIso()) }, size = 46.dp) } }
        item(key = "dexp") { DexProgress(vm, "記牢的單字", "個", cards.count { it.box >= 4 }, "sk_lang", listOf(20, 60, 150), "十四天後還記得，就算記牢了。", total = cards.size) }
        val l = cards.filter { q.isBlank() || q.trim().lowercase() in it.word.lowercase() || q.trim() in it.zh }.sortedByDescending { it.createdAt }
        l.take(80).forEach { v -> item(key = v.id) { val m = mem[v.id]; ListRow(v.word, subtitle = v.zh + (if (v.nextReview.isBlank()) "・新的" else "・${v.nextReview.takeLast(5).replace("-", "/")} 再來") + (if (m != null) "・記得 ${m.num.toInt()} 天" else ""), icon = "feather", iconTint = p.ice, onClick = { editing = v }) } }
        if (l.size > 80) item(key = "lm") { Hint("還有 ${l.size - 80} 張，用上面的搜尋找。") }
    }
    if (look.isNotBlank()) WordSheet(vm, look) { look = "" }
    editing?.let { b -> val new = cards.none { it.id == b.id }; CrudSheet(if (new) "新增單字卡" else "編輯單字卡", listOf(FieldSpec.Text("word", "單字", required = true), FieldSpec.Text("partOfSpeech", "詞性"), FieldSpec.Text("zh", "中文"), FieldSpec.Text("enDef", "英文解釋", multiline = true), FieldSpec.Lines("examples", "例句"), FieldSpec.Lines("synonyms", "同義詞"), FieldSpec.Lines("antonyms", "反義詞"), FieldSpec.Text("imagery", "聯想畫面")),
        mapOf("word" to b.word, "partOfSpeech" to b.partOfSpeech, "zh" to b.zh, "enDef" to b.enDef, "examples" to b.examples, "synonyms" to b.synonyms, "antonyms" to b.antonyms, "imagery" to b.imagery), { editing = null }, { v -> vm.save(b.copy(word = v.str("word").trim(), partOfSpeech = v.str("partOfSpeech"), zh = v.str("zh"), enDef = v.str("enDef"), examples = v.list("examples"), synonyms = v.list("synonyms"), antonyms = v.list("antonyms"), imagery = v.str("imagery"), updatedAt = TimeUtil.nowIso()), v.str("word").trim()); null }, icon = "feather", isNew = new, onDelete = if (new) null else ({ vm.delete(b) })) }
}

/** 內建的 B2–C1 單字：一次放十個進來 */
@Composable
private fun PackCard(vm: LifaViewModel, cards: List<VocabCardEntity>) {
    val p = LifaTheme.colors; val have = cards.map { it.word.lowercase() }.toSet(); val rest = EnglishPack.pack.words.filter { it.word !in have }; if (rest.isEmpty()) return
    LifaCard(accent = p.ice) { Text("B2–C1 常用字", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("每個字都有搭配詞、例句和同一家的字。還有 ${rest.size} 個沒放進來。")
        NookButton("放十個進來", { val n = TimeUtil.nowIso(); vm.exec { rest.shuffled(kotlin.random.Random(TimeUtil.today().toEpochDay())).take(10).forEach { w -> save(VocabCardEntity(TimeUtil.newId("vc"), w.word, w.pos, w.zh, w.pairs.joinToString("; "), examples = listOf(w.line), synonyms = w.family, source = "b2", createdAt = n, updatedAt = n)) } }; SoundFx.play(Cue.BASKET) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "plus") }
}

/** 一疊卡：抓著甩、點一下翻面。放手的力道決定它飛出去還是彈回來。 */
@Composable
private fun CardStack(l: List<VocabCardEntity>, id: (VocabCardEntity) -> String, right: (VocabCardEntity) -> Unit, left: (VocabCardEntity) -> Unit, up: (VocabCardEntity) -> Unit, down: (VocabCardEntity) -> Unit, mem: (VocabCardEntity) -> RecordEntity?, onLook: (String) -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); val c = l.first(); val live = LifaTheme.motion.enabled; val tilt = rememberTilt()
    key(id(c)) {
        val o = remember { Animatable(Offset.Zero, Offset.VectorConverter) }; val flip = remember { Animatable(0f) }; var grab by remember { mutableFloatStateOf(0f) }; var gone by remember { mutableStateOf(false) }; var tick by remember { mutableIntStateOf(0) }
        fun off(to: Offset, act: () -> Unit) { if (gone) return; gone = true; SoundFx.play(Cue.CUT, 1.15f); Haptics.stamp(ctx); co.launch { if (live) o.animateTo(to, spring(0.9f, 210f)); act() } }
        BoxWithConstraints(Modifier.fillMaxWidth().height(300.dp)) {
            val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val go = w * 0.32f; val k = (o.value.getDistance() / go).coerceIn(0f, 1f)
            l.drop(1).take(3).asReversed().forEachIndexed { i, x -> val n = (l.size - 1).coerceAtMost(3) - i; Box(Modifier.fillMaxSize().graphicsLayer { val s = 1f - (n - k) * 0.045f; scaleX = s; scaleY = s; translationY = (n - k) * 15.dp.toPx(); rotationZ = (n - k) * (if (n % 2 == 0) 1.6f else -1.6f) }.padding(bottom = 40.dp).clip(RoundedCornerShape(34.dp)).background(p.mix(p.ice, 0.1f + n * 0.05f)).border(1.5.dp, p.line, RoundedCornerShape(34.dp))) { Text(x.word, style = MaterialTheme.typography.headlineMedium, color = p.ink3.copy(alpha = k * 0.8f), modifier = Modifier.align(Alignment.Center)) } }
            val dir = when { o.value.getDistance() < go * 0.35f -> null; abs(o.value.x) > abs(o.value.y) -> if (o.value.x > 0) Triple("記得", p.leaf, Alignment.TopStart) else Triple("忘了", p.coral, Alignment.TopEnd); o.value.y < 0 -> Triple("太簡單", p.star, Alignment.BottomCenter); else -> Triple("有點難", p.indigo, Alignment.TopCenter) }
            // 手勢放在翻面的外面：卡片翻到背面之後左右才不會顛倒
            Box(Modifier.fillMaxSize().padding(bottom = 40.dp).pointerInput(Unit) {
                val vt = androidx.compose.ui.input.pointer.util.VelocityTracker()
                detectDragGestures(onDragStart = { s -> vt.resetTracking(); grab = if (s.y < size.height / 2) 1f else -1f; co.launch { o.stop() }; SoundFx.play(Cue.DRAG, 1.2f, 0.4f) }, onDragEnd = { val v = vt.calculateVelocity(); val end = o.value + Offset(v.x, v.y) * 0.11f
                    if (gone) Unit else if (abs(end.x) > abs(end.y) && abs(end.x) > go) off(Offset(sign(end.x) * w * 1.5f, o.value.y + v.y * 0.15f)) { if (end.x > 0) right(c) else left(c) } else if (abs(end.y) > go * 0.9f) off(Offset(o.value.x + v.x * 0.15f, sign(end.y) * h * 1.6f)) { if (end.y < 0) up(c) else down(c) } else co.launch { o.animateTo(Offset.Zero, spring(0.55f, 320f)) } }) { ch, d -> ch.consume(); vt.addPosition(ch.uptimeMillis, ch.position); if (!gone) { co.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { o.snapTo(o.value + d) }; val t = (o.value.getDistance() / go).toInt(); if (t != tick) { tick = t; if (t == 1) Haptics.tap(ctx) } } }
            }.graphicsLayer { translationX = o.value.x; translationY = o.value.y; rotationZ = o.value.x / w * 17f * grab; rotationY = flip.value + tilt.x * 6f; cameraDistance = 16f * density; shadowElevation = 8f + k * 26f; shape = RoundedCornerShape(34.dp); clip = false }.clip(RoundedCornerShape(34.dp)).background(p.surface).border(2.dp, p.mix(p.ice, 0.6f), RoundedCornerShape(34.dp)).clickable(onClickLabel = "翻面") { SoundFx.play(Cue.FLIP); co.launch { if (live) flip.animateTo(if (flip.targetValue < 90f) 180f else 0f, spring(0.62f, 190f)) else flip.snapTo(if (flip.value < 90f) 180f else 0f) } }) {
                val back by remember { derivedStateOf { flip.value > 90f } }
                Column(Modifier.fillMaxSize().graphicsLayer { rotationY = if (back) 180f else 0f }.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    if (!back) { Text(c.word, style = MaterialTheme.typography.displaySmall, color = p.ink, textAlign = TextAlign.Center); if (c.partOfSpeech.isNotBlank()) Text(c.partOfSpeech, style = MaterialTheme.typography.labelLarge, color = p.ink3); Spacer(Modifier.height(14.dp)); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { listOf("UK" to true, "US" to false).forEach { (n, b) -> Chip(n, false, { Speak.say(ctx, c.word, 0.85f, b) }, icon = "sound") } } }
                    else { Text(c.zh, style = MaterialTheme.typography.headlineSmall, color = p.ink, textAlign = TextAlign.Center); if (c.enDef.isNotBlank()) Text(c.enDef, style = MaterialTheme.typography.bodyMedium, color = p.ink2, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp)); c.examples.firstOrNull()?.let { Text(it, style = MaterialTheme.typography.titleSmall, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp)) }; if (c.synonyms.isNotEmpty()) Text(c.synonyms.take(4).joinToString("、"), style = MaterialTheme.typography.labelMedium, color = p.ink3, modifier = Modifier.padding(top = 8.dp)); if (c.imagery.isNotBlank()) Text(c.imagery, style = MaterialTheme.typography.labelMedium, color = p.ink3); NookButton("看字典", { onLook(c.word) }, Modifier.padding(top = 10.dp), kind = ButtonKind.GHOST, small = true) }
                }
                dir?.let { (t, col, al) -> Text(t, style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.align(al).graphicsLayer { rotationY = if (back) 180f else 0f; alpha = k; scaleX = 0.8f + k * 0.2f; scaleY = scaleX }.padding(18.dp).clip(RoundedCornerShape(50)).background(col).padding(horizontal = 18.dp, vertical = 7.dp)) }
            }
        }
        // 不想甩的話，用按的也一樣；下面是大概多久再見
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val m = mem(c)?.let { Fsrs.Mem(it.num, it.num2) } ?: if (c.nextReview.isNotBlank() && c.box > 1) Fsrs.fromBox(c.box) else null; val w = 1600f
            listOf(Triple(Fsrs.Grade.AGAIN, ButtonKind.SOFT, Offset(-w, 0f)) to left, Triple(Fsrs.Grade.HARD, ButtonKind.SOFT, Offset(0f, w)) to down, Triple(Fsrs.Grade.GOOD, ButtonKind.LEAF, Offset(w, 0f)) to right, Triple(Fsrs.Grade.EASY, ButtonKind.STAR, Offset(0f, -w)) to up).forEach { (t, f) -> val d = Fsrs.days(Fsrs.next(m, m?.s ?: 0.0, t.first), t.first); Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { NookButton(t.first.label, { off(t.third) { f(c) } }, Modifier.fillMaxWidth(), kind = t.second, small = true); Text(if (d == 0) "等一下" else "$d 天", style = MaterialTheme.typography.labelSmall, color = p.ink2) } }
        }
    }
}

/** 例句挖空：看著句子把字想出來，比看中文背更記得住 */
@Composable
private fun Cloze(c: VocabCardEntity, onGrade: (Fsrs.Grade) -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val h = c.examples.firstNotNullOfOrNull { EnglishPack.hole(it, c.word) }; var t by remember { mutableStateOf("") }; var done by remember { mutableStateOf<Boolean?>(null) }; var hint by remember { mutableIntStateOf(0) }
    val goal = h?.second ?: c.word
    LifaCard {
        Text(if (h != null) h.first else c.zh, style = MaterialTheme.typography.headlineSmall, color = p.ink); if (h != null) Text(c.zh, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 6.dp))
        if (hint > 0) Text(goal.take(hint) + "＿".repeat((goal.length - hint).coerceAtLeast(0)), style = MaterialTheme.typography.titleLarge, color = p.inkOf(p.indigo), modifier = Modifier.padding(top = 8.dp))
        if (done == null) {
            TeaField(t, { t = it }, "少了哪個字？", Modifier.fillMaxWidth().padding(top = 12.dp))
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("給一個字母", { hint = (hint + 1).coerceAtMost(goal.length) }, Modifier.weight(1f), kind = ButtonKind.SOFT); NookButton("對答案", { val ok = t.trim().equals(goal, true) || t.trim().equals(c.word, true); done = ok; SoundFx.play(if (ok) Cue.CHECK else Cue.SOFT); if (ok) Haptics.success(ctx); Speak.say(ctx, h?.first?.replace("＿＿＿", goal) ?: c.word) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check") }
        } else {
            Text(goal, style = MaterialTheme.typography.displaySmall, color = if (done == true) p.inkOf(p.leaf) else p.ink, modifier = Modifier.padding(top = 10.dp)); if (done == false && t.isNotBlank()) Hint("你寫的是 ${t.trim()}")
            NookButton("下一張", { onGrade(if (done != true) Fsrs.Grade.AGAIN else if (hint > 1) Fsrs.Grade.HARD else Fsrs.Grade.GOOD) }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "chev")
        }
    }
}
