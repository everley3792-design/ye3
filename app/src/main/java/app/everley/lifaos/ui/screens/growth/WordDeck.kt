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
import app.everley.lifaos.audio.Speak
import app.everley.lifaos.data.content.EnglishPack
import app.everley.lifaos.data.content.Fsrs
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.screens.common.DexProgress
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import kotlin.math.abs
import kotlin.math.sign

/** 單字卡：一疊真的可以拿起來甩的卡片。右邊是記得，左邊是忘了，往上是太簡單，往下是有點難。 */
/** 單字分類：從哪裡來的 */
private val DECKS = listOf("" to "全部", "b2" to "內建", "book" to "書裡的", "talk" to "情境句", "mine" to "自己加的")
private fun VocabCardEntity.deck() = when (source) { "b2" -> "b2"; "book" -> "book"; "talk" -> "talk"; else -> "mine" }

@Composable
fun VocabCards(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val ctx = LocalContext.current; val brain by app.everley.lifaos.data.repository.Brain.now.collectAsStateWithLifecycle()
    val cards = vm.rows("vocab") { it.vocabCardDao().observeAll() }; val today = TimeUtil.todayKey(); val fs = vm.recs("fsrs"); val mem = remember(fs) { fs.associateBy { it.id } }; val meta = vm.recs("meta")
    val t = remember(meta, today) { Today1.load(meta.firstOrNull { it.id == "srs" }?.data ?: emptyMap(), today) }; val set = meta.firstOrNull { it.id == "wdset" } ?: RecordEntity("wdset", "meta")
    val ways = Way.entries.filter { it == Way.READ || set.d("no${it.key}") != "1" }.toSet(); val quick = set.d("quick") == "1"
    var play by rememberSaveable { mutableStateOf("flip") }; var extra by rememberSaveable { mutableIntStateOf(0) }; var deck by rememberSaveable { mutableStateOf("") }; var q by rememberSaveable { mutableStateOf("") }; var editing by remember { mutableStateOf<VocabCardEntity?>(null) }; var look by remember { mutableStateOf("") }; var said by remember { mutableStateOf("") }; var opts by remember { mutableStateOf(false) }
    val back = remember { mutableStateListOf<WordStep>() }; var busy by remember { mutableStateOf(false) }
    val newMax = set.d("news").toIntOrNull() ?: brain.newWords; val revMax = set.d("revs").toIntOrNull() ?: brain.reviews
    val pool = remember(cards, mem, deck, ways) { drillCards(cards.filter { deck.isBlank() || it.deck() == deck }, mem).filter { it.slot.way in ways } }; val by = remember(cards) { cards.associateBy { it.id } }
    val pick = remember(pool, t, extra, newMax, revMax) { Drill.next(pool, t, today, System.currentTimeMillis() / 1000, newMax, revMax, extra) }
    // 後面露出來的那幾張
    val after = remember(pick, pool, t) { val c = pick.card; if (c == null) emptyList() else { val l = ArrayList<CardNow>(); var x = Drill.done(t, c, false, 0); repeat(3) { Drill.next(pool.filter { p1 -> p1.slot != c.slot && l.none { it.slot == p1.slot } }, x, today, 0, newMax, revMax, extra).card?.let { n -> l += n; x = Drill.done(x, n, false, 0) } }; l } }
    val srcs = vm.recs("wordsrc").associateBy { it.refId }
    // 分享進來的單字
    val drop = vm.recs("wordin"); LaunchedEffect(drop.firstOrNull()?.id) { drop.firstOrNull()?.let { look = it.title; vm.exec { delete(it) } } }
    fun grade(c: CardNow, g: Fsrs.Grade) { if (busy) return; busy = true; vm.exec { gradeSlot(c.slot, c.fresh, g, ways)?.let { back += it; if (back.size > 20) back.removeAt(0); said = it.said }; busy = false } }
    fun undo() { val s = back.removeLastOrNull() ?: return; SoundFx.play(Cue.FOLD_OPEN); vm.exec { undoWord(s); said = "「${s.card.word}」回來了" } }
    fun keep(vararg kv: Pair<String, String>) { var r = set; kv.forEach { r = r.with(it) }; vm.exec { save(r) } }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "mode") { SegTabs(listOf(ChipOption("flip", "卡片"), ChipOption("cloze", "挖空"), ChipOption("hear", "聽寫"), ChipOption("spell", "拼字")), play, { play = it }) }
        item(key = "deck") {
            val now = pick.card; val c = now?.let { by[it.slot.id] }
            if (now == null || c == null) LifaCard(accent = p.leaf) {
                Text(if (cards.isEmpty()) "字庫還是空的" else "今天的看完了，${t.news + t.revs} 張", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(if (cards.isEmpty()) "先從下面的 B2–C1 單字裡放十張進來。" else "剩下的明天自己會來。幾天沒開也沒關係，隔久了還記得，會記得更牢。")
                val more = pool.any { !it.hold && (it.fresh || it.due <= today) }; if (more) NookButton("再來十張", { extra += 10 }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.SOFT); if (back.isNotEmpty()) NookButton("上一張", { undo() }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "undo") }
            else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (back.isNotEmpty()) IconCircleButton("undo", "上一張", { undo() }, size = 42.dp) else Spacer(Modifier.size(42.dp)); Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Text("新字 ${pick.news}・複習 ${pick.revs}" + if (pick.again > 0) "・再來 ${pick.again}" else "", style = MaterialTheme.typography.labelLarge, color = p.ink2); if (said.isNotBlank()) Text(said, style = MaterialTheme.typography.labelMedium, color = p.ink3) }
                    IconCircleButton("sliders", "今天的份量", { opts = true }, size = 42.dp)
                }
                if (pick.early) Hint("這張提早一點回來，因為後面沒有別的了。")
                val k = "${now.slot.raw()}${c.updatedAt}${t.seen}"
                when (play) {
                    "hear", "spell" -> LifaCard { key(k, play) { val done: (Boolean) -> Unit = { ok -> grade(now, if (ok) Fsrs.Grade.GOOD else Fsrs.Grade.AGAIN) }; if (play == "hear") DictateGame(c, done) else SpellGame(c, done) } }
                    "cloze" -> key(k) { Cloze(c) { grade(now, it) } }
                    else -> CardStack(now, c, k, after.mapNotNull { x -> by[x.slot.id]?.let { x to it } }, cards, mem[wayId(c.id, now.slot.way)], quick, srcs[c.id]?.let { r -> { val a = r.d("src").split(":"); vm.exec { database.recordDao().getById("bx_${a[0]}")?.let { x -> save(x.with("pos" to "${a.getOrElse(1) { "0" }}:${a.getOrElse(2) { "0" }}")) } }; scope.open("books/${a[0]}") } }, { grade(now, it) }) { look = it }
                }
            }
        }
        val leech = fs.filter { it.state == "leech" }.mapNotNull { r -> by[r.refId]?.let { r to it } }.distinctBy { it.second.id }
        if (leech.isNotEmpty()) item(key = "leech") { LifaCard(accent = p.sakura) { Text("一直溜走的字", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("忘了四次以上的字，通常是卡片寫得不夠具體，不是你的問題。換一個你自己的句子或畫面，會黏得比較牢。")
            leech.take(5).forEach { (r, c) -> Column(Modifier.padding(top = 12.dp)) { Text("${c.word}　${c.zh}", style = MaterialTheme.typography.titleSmall, color = p.ink); Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { NookButton("加畫面", { editing = c }, Modifier.weight(1f), kind = ButtonKind.LEAF, small = true); NookButton("重新認識", { vm.exec { holdWord(c.id, false, true) } }, Modifier.weight(1f), kind = ButtonKind.SOFT, small = true); NookButton(if (r.d("hold") == "1") "放回來" else "先放著", { vm.exec { holdWord(c.id, r.d("hold") != "1") } }, Modifier.weight(1f), kind = ButtonKind.GHOST, small = true) } } } } }
        item(key = "more") { PackCard(vm, cards) }
        item(key = "find") { Row(verticalAlignment = Alignment.CenterVertically) { TeaField(q, { q = it }, "找卡片，或查一個新的字", Modifier.weight(1f)); Spacer(Modifier.width(8.dp)); IconCircleButton("search", "查字典", { if (q.isNotBlank()) look = q.trim() }, size = 46.dp); Spacer(Modifier.width(6.dp)); IconCircleButton("plus", "自己寫一張", { editing = VocabCardEntity(id = TimeUtil.newId("vc"), word = q.trim(), createdAt = TimeUtil.nowIso()) }, size = 46.dp) } }
        item(key = "decks") { ChoiceChipRow(DECKS.filter { d -> d.first.isBlank() || cards.any { it.deck() == d.first } }.map { d -> ChipOption(d.first, d.second) }, deck, { deck = it }) }
        item(key = "dexp") { DexProgress(vm, "記牢的單字", "個", cards.count { it.box >= 4 }, "sk_lang", listOf(20, 60, 150), "十四天後還記得，就算記牢了。", total = cards.size) }
        val l = cards.filter { (deck.isBlank() || it.deck() == deck) && (q.isBlank() || q.trim().lowercase() in it.word.lowercase() || q.trim() in it.zh) }.sortedByDescending { it.createdAt }
        l.take(80).forEach { v -> item(key = v.id) { val m = mem["fs_${v.id}"]; ListRow(v.word, subtitle = v.zh + (if (v.nextReview.isBlank()) "・新的" else "・${v.nextReview.takeLast(5).replace("-", "/")} 再來") + (if (m != null) "・記得 ${m.num.toInt()} 天" else "") + Way.entries.drop(1).filter { mem[wayId(v.id, it)] != null }.joinToString("") { "・" + it.label }, icon = "feather", iconTint = p.ice, onClick = { editing = v }) } }
        if (l.size > 80) item(key = "lm") { Hint("還有 ${l.size - 80} 張，用上面的搜尋找。") }
    }
    if (look.isNotBlank()) WordSheet(vm, look) { look = "" }
    if (opts) app.everley.lifaos.ui.screens.tea.TeaSheet({ opts = false }) {
        Text("今天的份量", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("預設會看你今天的狀態：今天${brain.loadName}。重來的卡不算在份量裡。")
        val auto = set.d("news").isBlank(); SegTabs(listOf(ChipOption("a", "看狀態"), ChipOption("m", "自己定")), if (auto) "a" else "m", { if (it == "a") keep("news" to "", "revs" to "") else keep("news" to "$newMax", "revs" to "$revMax") })
        if (!auto) { listOf(Triple("新字", "news", listOf(0, 3, 5, 8, 12, 20)), Triple("複習", "revs", listOf(10, 20, 40, 60, 100))).forEach { (n, k, l) -> Text(n, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp)); ChoiceChipRow(l.map { ChipOption("$it", "$it 張") }, set.d(k), { keep(k to it) }) } }
        ToggleRow("中 → 英", ways.contains(Way.RECALL), { keep("noW" to if (it) "" else "1") }, subtitle = "認得之後，再練看中文想英文")
        ToggleRow("聽", ways.contains(Way.LISTEN), { keep("noL" to if (it) "" else "1") }, subtitle = "先聽到聲音，再想是什麼字")
        ToggleRow("甩了就算", quick, { keep("quick" to if (it) "1" else "") }, subtitle = "沒翻面也直接算；關著的話會先給你看答案")
    }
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

/** 一疊卡：抓著甩、點一下翻面。沒翻面就甩，會先翻給你看答案，再甩一次才算數。 */
@Composable
private fun CardStack(now: CardNow, c: VocabCardEntity, id: String, rest: List<Pair<CardNow, VocabCardEntity>>, all: List<VocabCardEntity>, rec: RecordEntity?, quick: Boolean, onBook: (() -> Unit)?, onGrade: (Fsrs.Grade) -> Unit, onLook: (String) -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); val live = LifaTheme.motion.enabled; val tilt = rememberTilt(); val way = now.slot.way; val shell = RoundedCornerShape(34.dp)
    key(id) {
        val o = remember { Animatable(Offset.Zero, Offset.VectorConverter) }; val flip = remember { Animatable(0f) }; var grab by remember { mutableFloatStateOf(0f) }; var gone by remember { mutableStateOf(false) }; var tick by remember { mutableIntStateOf(0) }; var seen by remember { mutableStateOf(false) }; var layer by remember { mutableIntStateOf(0) }; var guess by remember { mutableStateOf<Fsrs.Grade?>(null) }
        val twin = remember { all.filter { it.id != c.id && !it.word.equals(c.word, true) && Drill.alike(it.word, it.zh, c.word, c.zh) }.take(2) }
        LaunchedEffect(Unit) { if (way == Way.LISTEN) { delay(260); Speak.say(ctx, c.word) } }
        fun turn() { SoundFx.play(Cue.FLIP); val to = if (flip.targetValue < 90f) 180f else 0f; if (to > 90f) seen = true; co.launch { if (live) flip.animateTo(to, spring(0.62f, 190f)) else flip.snapTo(to) } }
        fun off(to: Offset, g: Fsrs.Grade) { if (gone) return
            if (!seen && !quick) { guess = g; turn(); co.launch { o.animateTo(Offset.Zero, spring(0.6f, 300f)) }; return }
            gone = true; SoundFx.play(Cue.CUT, 1.15f); Haptics.stamp(ctx); co.launch { if (live) o.animateTo(to, spring(0.9f, 210f)); onGrade(g) } }
        BoxWithConstraints(Modifier.fillMaxWidth().height(330.dp)) {
            val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val go = w * 0.32f; val k by remember { derivedStateOf { (o.value.getDistance() / go).coerceIn(0f, 1f) } }
            rest.take(3).asReversed().forEachIndexed { i, (x, v) -> val n = rest.size.coerceAtMost(3) - i; Box(Modifier.fillMaxSize().graphicsLayer { val s = 1f - (n - k) * 0.045f; scaleX = s; scaleY = s; translationY = (n - k) * 15.dp.toPx(); rotationZ = (n - k) * (if (n % 2 == 0) 1.6f else -1.6f) }.padding(bottom = 40.dp).clip(shell).background(p.mix(p.ice, 0.1f + n * 0.05f)).border(1.5.dp, p.line, shell)) { Text(if (x.slot.way == Way.READ) v.word else if (x.slot.way == Way.RECALL) v.zh else "", style = MaterialTheme.typography.headlineMedium, color = p.ink3, modifier = Modifier.align(Alignment.Center).graphicsLayer { alpha = k * 0.8f }) } }
            val dir by remember { derivedStateOf { val v = o.value; when { v.getDistance() < go * 0.35f -> null; abs(v.x) > abs(v.y) -> if (v.x > 0) Triple("記得", p.leaf, Alignment.TopStart) else Triple("忘了", p.coral, Alignment.TopEnd); v.y < 0 -> Triple("太簡單", p.star, Alignment.BottomCenter); else -> Triple("有點難", p.indigo, Alignment.TopCenter) } } }
            // 手勢放在翻面的外面：卡片翻到背面之後左右才不會顛倒
            Box(Modifier.fillMaxSize().padding(bottom = 40.dp).pointerInput(Unit) {
                val vt = androidx.compose.ui.input.pointer.util.VelocityTracker(); fun home() { if (!gone) co.launch { o.animateTo(Offset.Zero, spring(0.55f, 320f)) } }
                detectDragGestures(onDragStart = { s -> vt.resetTracking(); grab = if (s.y < size.height / 2) 1f else -1f; co.launch { o.stop() }; SoundFx.play(Cue.DRAG, 1.2f, 0.4f) }, onDragCancel = { home() }, onDragEnd = { val v = vt.calculateVelocity(); val end = o.value + Offset(v.x, v.y) * 0.11f
                    if (gone) Unit else if (abs(end.x) > abs(end.y) && abs(end.x) > go) off(Offset(sign(end.x) * w * 1.5f, o.value.y + v.y * 0.15f), if (end.x > 0) Fsrs.Grade.GOOD else Fsrs.Grade.AGAIN) else if (abs(end.y) > abs(end.x) && abs(end.y) > go * 0.9f) off(Offset(o.value.x + v.x * 0.15f, sign(end.y) * h * 1.6f), if (end.y < 0) Fsrs.Grade.EASY else Fsrs.Grade.HARD) else home() }) { ch, d -> ch.consume(); vt.addPosition(ch.uptimeMillis, ch.position); if (!gone) { co.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { o.snapTo(o.value + d) }; val t = (o.value.getDistance() / go).toInt(); if (t != tick) { tick = t; if (t == 1) Haptics.tap(ctx) } } }
            }.graphicsLayer { translationX = o.value.x; translationY = o.value.y; rotationZ = o.value.x / w * 17f * grab; rotationY = flip.value + tilt.x * 6f; cameraDistance = 16f * density; shadowElevation = 8f + k * 26f; shape = shell; clip = false }.clip(shell).background(p.surface).border(2.dp, p.mix(if (way == Way.READ) p.ice else if (way == Way.RECALL) p.star else p.leaf, 0.6f), shell).clickable(onClickLabel = "翻面") { turn() }) {
                val back by remember { derivedStateOf { flip.value > 90f } }
                Column(Modifier.fillMaxSize().graphicsLayer { rotationY = if (back) 180f else 0f }.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    if (!back) {
                        when (way) {
                            Way.READ -> { Text(c.word, style = MaterialTheme.typography.displaySmall, color = p.ink, textAlign = TextAlign.Center); if (c.partOfSpeech.isNotBlank()) Text(c.partOfSpeech, style = MaterialTheme.typography.labelLarge, color = p.ink3); Spacer(Modifier.height(14.dp)); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { listOf("UK" to true, "US" to false).forEach { (n, b) -> Chip(n, false, { Speak.say(ctx, c.word, 0.85f, b) }, icon = "sound") } } }
                            Way.RECALL -> { Text(c.zh.ifBlank { c.enDef }, style = MaterialTheme.typography.headlineMedium, color = p.ink, textAlign = TextAlign.Center); Text("英文怎麼說？${c.partOfSpeech}", style = MaterialTheme.typography.labelLarge, color = p.ink3, modifier = Modifier.padding(top = 8.dp)); if (twin.isNotEmpty()) Text("不是 ${twin.first().word}", style = MaterialTheme.typography.labelMedium, color = p.ink3) }
                            Way.LISTEN -> { Box(Modifier.size(96.dp).clip(CircleShape).background(p.mix(p.leaf, 0.35f)).clickable(onClickLabel = "再聽一次") { Speak.say(ctx, c.word) }, contentAlignment = Alignment.Center) { LifaIcon("sound", "再聽一次", size = 46.dp) }; Text("聽到的是哪個字？", style = MaterialTheme.typography.labelLarge, color = p.ink3, modifier = Modifier.padding(top = 12.dp)); Chip("慢慢唸", false, { Speak.say(ctx, c.word, slow = true) }) }
                        }
                    } else {
                        // 背面一層一層看：先核對意思，想知道更多再點
                        if (way != Way.READ) Text(c.word, style = MaterialTheme.typography.headlineMedium, color = p.ink, textAlign = TextAlign.Center); Text(c.zh, style = if (way == Way.READ) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium, color = p.ink, textAlign = TextAlign.Center); if (c.imagery.isNotBlank()) Text(c.imagery, style = MaterialTheme.typography.labelLarge, color = p.inkOf(p.indigo), textAlign = TextAlign.Center)
                        val lay = listOfNotNull(c.examples.firstOrNull()?.let { "例句" to it }, c.enDef.takeIf { it.isNotBlank() }?.let { "說明與搭配" to it }, c.synonyms.takeIf { it.isNotEmpty() }?.let { "同一家的字" to it.take(5).joinToString("、") }, twin.takeIf { it.isNotEmpty() }?.let { l -> "容易搞混" to l.joinToString("\n") { "${it.word}　${it.zh}" } })
                        if (lay.isNotEmpty()) { val (n, tx) = lay[layer % lay.size]; Text(n, style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.padding(top = 12.dp)); Text(tx, style = MaterialTheme.typography.bodyLarge, color = p.ink, textAlign = TextAlign.Center, maxLines = 4, overflow = TextOverflow.Ellipsis) }
                        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { if (lay.size > 1) NookButton("${lay[(layer + 1) % lay.size].first} ▸", { layer++; SoundFx.play(Cue.PAGE) }, kind = ButtonKind.SOFT, small = true); NookButton("看字典", { onLook(c.word) }, kind = ButtonKind.GHOST, small = true); if (onBook != null) NookButton("回書裡", onBook, kind = ButtonKind.GHOST, small = true, icon = "book") }
                    }
                }
                dir?.let { (t, col, al) -> Text(t, style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.align(al).graphicsLayer { rotationY = if (back) 180f else 0f; alpha = k; scaleX = 0.8f + k * 0.2f; scaleY = scaleX }.padding(18.dp).clip(RoundedCornerShape(50)).background(col).padding(horizontal = 18.dp, vertical = 7.dp)) }
            }
        }
        if (guess != null) Text("你剛剛說「${guess!!.label}」，對過答案再甩一次", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(bottom = 6.dp))
        // 不想甩的話，用按的也一樣；下面是大概多久再見
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val m = rec?.let { Fsrs.Mem(it.num, it.num2) } ?: if (c.nextReview.isNotBlank() && c.box > 1) Fsrs.fromBox(c.box) else null; val w = 1600f
            listOf(Triple(Fsrs.Grade.AGAIN, ButtonKind.SOFT, Offset(-w, 0f)), Triple(Fsrs.Grade.HARD, ButtonKind.SOFT, Offset(0f, w)), Triple(Fsrs.Grade.GOOD, ButtonKind.LEAF, Offset(w, 0f)), Triple(Fsrs.Grade.EASY, ButtonKind.LEAF, Offset(0f, -w))).forEach { t -> val d = Fsrs.days(Fsrs.next(m, m?.s ?: 0.0, t.first), t.first); Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { NookButton(t.first.label, { off(t.third, t.first) }, Modifier.fillMaxWidth(), kind = t.second, small = true); Text(if (d == 0) "等一下" else "$d 天", style = MaterialTheme.typography.labelSmall, color = p.ink2) } }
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
