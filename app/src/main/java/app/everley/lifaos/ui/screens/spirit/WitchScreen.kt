// File: app/src/main/java/app/everley/lifaos/ui/screens/spirit/WitchScreen.kt
package app.everley.lifaos.ui.screens.spirit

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
import app.everley.lifaos.data.content.SolarTerms
import app.everley.lifaos.data.content.WitchBook
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.util.MoonPhase

private const val HAVE = "witchhave"
/** 櫃子裡有哪些、哪些快用完 */
private class Shelf(val r: RecordEntity) { val have: Set<String> get() = r.d("have").split(',').filter { it.isNotBlank() }.toSet(); val low: Set<String> get() = r.d("low").split(',').filter { it.isNotBlank() }.toSet() }
@Composable private fun rememberShelf(vm: LifaViewModel): Shelf { val l = vm.recs("meta"); return remember(l) { Shelf(l.firstOrNull { it.id == HAVE } ?: RecordEntity(HAVE, "meta")) } }
private fun moonKey(): String = if (TimeUtil.isNewMoonWindow()) "new" else if (TimeUtil.isFullMoonWindow()) "full" else if (TimeUtil.moonAge() > TimeUtil.SYNODIC_DAYS / 2) "dark" else "any"
private fun moonWord(k: String) = when (k) { "new" -> "新月"; "full" -> "滿月"; "dark" -> "虧月"; else -> "" }

/** 自己寫的配方也轉成同一種格式 */
@Composable
private fun rememberSpells(vm: LifaViewModel): List<WitchBook.Spell> { val mine = vm.recs("spell"); return remember(mine) { mine.map { r -> WitchBook.Spell(r.id, r.tag.ifBlank { "自己的" }, r.title, "wand", r.d("mats").split(',').filter { it.isNotBlank() }, r.body.lines().filter { it.isNotBlank() }.map { WitchBook.step(it) }, r.d("say"), "any", r.d("need"), r.d("warn"), true) } + WitchBook.spells } }

/** 巫術：巫曆、配方書、影子書、素材櫃、印記、問問看。 */
@Composable
fun WitchScreen(scope: AppScope) {
    val vm = scope.vm; var tab by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.substringBefore('/').let { if (it.isBlank() || it == "ask") "hut" else it }) }
    val all = rememberSpells(vm); var open by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.substringAfter('/', "")) }; var play by remember { mutableStateOf<WitchBook.Spell?>(null) }; var edit by remember { mutableStateOf<RecordEntity?>(null) }
    val logs = vm.recs("spelllog").sortedByDescending { it.at }; val pets = vm.rows("pets") { it.petDao().observeAll() }
    ScreenList {
        item(key = "tabs") { ChoiceChipRow(listOf(ChipOption("hut", "小屋", "swirl"), ChipOption("today", "巫曆", "moon"), ChipOption("spells", "配方", "wand", all.size), ChipOption("book", "影子書", "book", logs.size), ChipOption("mats", "素材櫃", "jar"), ChipOption("sigil", "印記", "stamp")), tab, { tab = it }) }
        when (tab) {
            "spells" -> spellList(vm, all, logs, pets.isNotEmpty(), { open = it.id }, { edit = RecordEntity(TimeUtil.newId("sx"), "spell") })
            "book" -> shadowBook(vm, logs, all) { open = it }
            "mats" -> item(key = "mats") { MatShelf(vm) }
            "sigil" -> item(key = "sigil") { SigilTab(vm) }
            "hut" -> item(key = "hut") { HutHome(vm, scope.open) }
            else -> item(key = "today") { TodayWitch(scope, all, pets.isNotEmpty(), logs) { open = it } }
        }
    }
    all.firstOrNull { it.id == open }?.let { s -> SpellSheet(vm, s, pets.isNotEmpty(), logs.filter { it.refId == s.id }, { open = "" }, { open = ""; play = s }) { edit = RecordEntity(s.id, "spell", s.name, s.steps.joinToString("\n") { st -> st.text + if (st.go.isBlank()) "" else " ~${st.go}" }, tag = s.aim, data = mapOf("need" to s.need, "say" to s.say, "warn" to s.warn, "mats" to s.mats.joinToString(","))); open = "" } }
    play?.let { s -> SpellStage(vm, s) { play = null } }
    edit?.let { r -> SpellEditor(vm, r, all.none { it.id == r.id }) { edit = null } }
}

// ───────────────────────────── 今天 ─────────────────────────────

@Composable
private fun TodayWitch(scope: AppScope, all: List<WitchBook.Spell>, pets: Boolean, logs: List<RecordEntity>, onOpen: (String) -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val d = TimeUtil.today(); val shelf = rememberShelf(vm); val b by Brain.now.collectAsStateWithLifecycle(); val moon = remember(d) { TimeUtil.moonAgeOn(d) }; val phase = TimeUtil.moonPhase(moon); val pl = WitchBook.planet(d); val term = remember(d) { SolarTerms.on(d) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Altar(scope)
        LifaCard(accent = hexColor(pl.color)) {
            Row(verticalAlignment = Alignment.CenterVertically) { MoonGlyph(moon, size = 54.dp); Column(Modifier.weight(1f).padding(start = 14.dp)) { Text("${phase.zh}・${pl.name}的日子", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("星期${pl.day}：${pl.about}") } }
            term?.let { t -> Text("今天是${t.name}。${t.line}配 ${t.crystal} 和一杯${t.tea}。", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 10.dp)) }
            val nm = remember(d) { TimeUtil.nextPhaseDate(false, d) }; val fm = remember(d) { TimeUtil.nextPhaseDate(true, d) }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { TagChip("新月 ${nm.monthValue}/${nm.dayOfMonth}", icon = "moon", accent = p.indigo); TagChip("滿月 ${fm.monthValue}/${fm.dayOfMonth}", icon = "star", accent = p.star) }
        }
        SectionHeader("今天適合的")
        remember(d, shelf.r, b.load, pets) { WitchBook.today(d, moonKey(), shelf.have, b.load == 0, pets) }.forEach { s -> SpellRow(s, logs.count { it.refId == s.id }, pets) { onOpen(s.id) } }
        val due = logs.firstOrNull { it.d("felt").isBlank() && TimeUtil.dateOf(it.at)?.let { x -> TimeUtil.daysBetween(x, d) in 5..21 } == true }
        due?.let { l -> LifaCard(accent = p.sakura) { Text("「${l.title}」之後", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("過了一陣子，有沒有感覺哪裡不一樣？沒有也可以說沒有。"); Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("有一點", "有", "沒感覺", "忘記了").forEach { x -> Chip(x, false, { vm.save(l.with("felt" to x)); SoundFx.play(Cue.PENCIL) }) } } } }
        // 未來的日子
        SectionHeader("接下來")
        LifaCard { val l = remember(d) { (0..45L).map { d.plusDays(it) }.flatMap { x -> listOfNotNull(SolarTerms.on(x)?.let { t -> Triple(x, t.name, "leaf") }, if (x == TimeUtil.nextPhaseDate(false, x) ) Triple(x, "新月", "moon") else null, if (x == TimeUtil.nextPhaseDate(true, x)) Triple(x, "滿月", "star") else null) }.distinctBy { it.second + it.first }.take(7) }; l.forEach { (x, n, ic) -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = "看日曆") { scope.open("calendar") }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(ic, null, size = 20.dp); Text("${x.monthValue}/${x.dayOfMonth}　$n", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f).padding(start = 10.dp)); Hint(TimeUtil.daysBetween(d, x).let { if (it == 0L) "今天" else "$it 天後" }) } } }
    }
}

/** 祭壇：蠟燭、你的水晶、今天的牌。新月滿月會自己亮起來。 */
@Composable
private fun Altar(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors; val stones = vm.rows("crystals") { it.crystalDao().observeAll() }.take(5); val cards = vm.rows("tarotCards") { it.tarotCardDao().observeAll() }.associateBy { it.id }; val read = vm.recs("tarot_read").firstOrNull { it.tag == "one" && TimeUtil.dateOf(it.at) == TimeUtil.today() }
    val meta = vm.recs("meta").firstOrNull { it.id == "altar" } ?: RecordEntity("altar", "meta"); val moon = moonKey(); var lit by remember(meta.d("lit")) { mutableStateOf(meta.d("lit") == TimeUtil.todayKey() || moon in setOf("new", "full") && meta.d("off") != TimeUtil.todayKey()) }
    val flick = rememberLoop(0.86f, 1.12f, 620); val glow by animateFloatAsState(if (lit) 1f else 0f, tween(700), label = "glow"); val seal = vm.recs("sigil").maxByOrNull { it.at }
    Box(Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(34.dp)).background(Brush.verticalGradient(listOf(Color(0xFF2E2A4A), Color(0xFF4B3F63))))) {
        Canvas(Modifier.fillMaxSize()) {
            if (glow > 0f) drawCircle(Brush.radialGradient(listOf(Color(0x66FFD98A), Color.Transparent), Offset(size.width * .5f, size.height * .36f), size.width * .62f * flick.value.coerceIn(0.9f, 1.1f)), size.width * .62f, Offset(size.width * .5f, size.height * .36f), alpha = glow)
            val y = size.height * .74f; drawRoundRect(Color(0xFF7A5638), Offset(size.width * .05f, y), Size(size.width * .9f, size.height * .1f), CornerRadius(18f)); drawRoundRect(Color(0xFF96714B), Offset(size.width * .05f, y), Size(size.width * .9f, size.height * .035f), CornerRadius(18f)); drawRoundRect(Color(0xFF5E422C), Offset(size.width * .12f, y + size.height * .1f), Size(size.width * .76f, size.height * .2f), CornerRadius(10f))
            listOf(.17f, .83f).forEachIndexed { i, x -> val w = size.width * .055f; val h = size.height * (if (i == 0) .24f else .18f); drawRoundRect(Color(0xFFFFF3DC), Offset(size.width * x - w / 2, y - h), Size(w, h), CornerRadius(w * .3f)); drawLine(Color(0xFF5A4A3A), Offset(size.width * x, y - h), Offset(size.width * x, y - h - 9f), 3f); if (glow > 0f) { val f = flick.value; val c = Offset(size.width * x, y - h - 12f); val pa = Path().apply { moveTo(c.x, c.y - 34f * f); cubicTo(c.x + 15f, c.y - 10f, c.x + 11f, c.y + 6f, c.x, c.y + 6f); cubicTo(c.x - 11f, c.y + 6f, c.x - 15f, c.y - 10f, c.x, c.y - 34f * f) }; drawPath(pa, Color(0xFFFFB84D), alpha = glow); drawCircle(Color(0xFFFFF0B8), 6f, Offset(c.x, c.y - 2f), alpha = glow) } }
            stones.forEachIndexed { i, s -> val x = size.width * (.30f + i * .10f).let { if (it > .42f && it < .6f) it + .0f else it }; val c = hexColor(s.colorHex); val h = 34f + i % 2 * 12f; val pa = Path().apply { moveTo(x, y - h); lineTo(x + 14f, y - h * .55f); lineTo(x + 11f, y); lineTo(x - 11f, y); lineTo(x - 14f, y - h * .55f); close() }; drawPath(pa, c); drawPath(Path().apply { moveTo(x, y - h); lineTo(x + 4f, y - h * .5f); lineTo(x + 2f, y); lineTo(x - 11f, y); lineTo(x - 14f, y - h * .55f); close() }, Color.White, alpha = .28f) }
        }
        val c = read?.d("cards")?.substringBefore(';')?.split(':'); val card = cards[c?.getOrNull(0)]
        Box(Modifier.align(Alignment.TopCenter).padding(top = 16.dp).clickable(onClickLabel = "塔羅") { scope.open("tarot") }) { if (card != null) TarotCardFace(card, c?.getOrNull(1) == "1", 64.dp) else TarotBack(64.dp) }
        if (seal != null) SigilArt(seal.title, seal.d("style"), Modifier.align(Alignment.TopEnd).padding(18.dp).size(52.dp), Color(0xFFFFE3A8))
        Text(if (moon == "new") "新月，適合種下新的" else if (moon == "full") "滿月，適合說謝謝" else if (card == null) "今天的牌還沒抽" else card.name, style = MaterialTheme.typography.labelLarge, color = Color(0xFFFFF0D0), modifier = Modifier.align(Alignment.BottomStart).padding(16.dp))
        NookButton(if (lit) "吹熄" else "點亮", { lit = !lit; SoundFx.play(if (lit) Cue.LAMP_ON else Cue.LAMP_OFF); vm.save(meta.with("lit" to if (lit) TimeUtil.todayKey() else "", "off" to if (lit) "" else TimeUtil.todayKey())) }, Modifier.align(Alignment.BottomEnd).padding(10.dp), kind = ButtonKind.LEAF, icon = "flame", small = true)
    }
}

// ───────────────────────────── 配方書 ─────────────────────────────

@Composable
private fun SpellRow(s: WitchBook.Spell, n: Int, pets: Boolean, onClick: () -> Unit) {
    val p = LifaTheme.colors; val bad = pets && s.mats.any { (WitchBook.byMat[it]?.pet ?: 0) == 2 }
    ListRow(s.name, subtitle = (s.need.ifBlank { s.mats.mapNotNull { WitchBook.byMat[it]?.name }.joinToString("、") }) + if (n > 0) "・做過 $n 次" else "", icon = s.icon, iconTint = p.inkOf(p.indigo), onClick = onClick, trailing = { Row(verticalAlignment = Alignment.CenterVertically) { if (s.moon != "any") TagChip(moonWord(s.moon), icon = "moon", accent = p.indigo); if (bad) LifaIcon("paw", "毛孩要先離開", Modifier.padding(start = 6.dp), size = 20.dp, tint = p.inkOf(p.coral)) } })
}

@OptIn(ExperimentalLayoutApi::class)
private fun androidx.compose.foundation.lazy.LazyListScope.spellList(vm: LifaViewModel, all: List<WitchBook.Spell>, logs: List<RecordEntity>, pets: Boolean, onOpen: (WitchBook.Spell) -> Unit, onNew: () -> Unit) {
    item(key = "spells") {
        val shelf = rememberShelf(vm); var aim by rememberSaveable { mutableStateOf("") }; var q by rememberSaveable { mutableStateOf("") }; var can by rememberSaveable { mutableStateOf(false) }; var safe by rememberSaveable { mutableStateOf(false) }
        val l = all.filter { s -> (aim.isBlank() || s.aim == aim) && (q.isBlank() || q.trim() in s.name + s.need + s.say + s.steps.joinToString { it.text } + s.mats.mapNotNull { WitchBook.byMat[it]?.name }) && (!can || s.mats.all { it in shelf.have || it in WitchBook.FREE }) && (!safe || s.mats.none { (WitchBook.byMat[it]?.pet ?: 0) == 2 }) }
        val aims = WitchBook.AIMS + if (all.any { it.aim == "自己的" }) listOf("自己的" to "wand") else emptyList()
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TeaField(q, { q = it }, "找名字、材料、想要的事", Modifier.fillMaxWidth()); ChoiceChipRow(listOf(ChipOption("", "全部", count = all.size)) + aims.map { (a, ic) -> ChipOption(a, a, ic, all.count { it.aim == a }) }, aim, { aim = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("手邊做得出來的", can, { can = !can }, icon = "jar"); if (pets) Chip("毛孩在旁邊也可以", safe, { safe = !safe }, icon = "paw") }
            if (l.isEmpty()) EmptyState("這樣找不到，放寬一個條件試試。", icon = "wand") else l.forEach { s -> key(s.id) { SpellRow(s, logs.count { it.refId == s.id }, pets) { onOpen(s) } } }
            AddTile("寫一個自己的配方", onNew)
        }
    }
}

@Composable
private fun SpellSheet(vm: LifaViewModel, s: WitchBook.Spell, pets: Boolean, done: List<RecordEntity>, onClose: () -> Unit, onPlay: () -> Unit, onEdit: () -> Unit) {
    val p = LifaTheme.colors; val shelf = rememberShelf(vm); val mats = s.mats.mapNotNull { WitchBook.byMat[it] }; val bad = mats.filter { it.pet == 2 }
    TeaSheet(onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(s.icon, null, size = 44.dp); Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(s.name, style = MaterialTheme.typography.headlineSmall, color = p.ink); Hint(s.aim + if (s.moon != "any") "・${moonWord(s.moon)}的時候最合" else "") }; if (s.mine) IconCircleButton("edit", "編輯", onEdit, size = 42.dp, background = p.surface2) }
        if (mats.isEmpty() && s.need.isNotBlank()) Text("需要：${s.need}", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 10.dp))
        mats.forEach { m -> val ok = m.id in shelf.have || m.id in WitchBook.FREE; Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(m.icon, null, size = 22.dp); Text(m.name, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.padding(start = 8.dp)); Text(if (ok) "　有" else "　沒有的話用${WitchBook.SWAP[m.id] ?: "手邊像的東西"}", style = MaterialTheme.typography.bodySmall, color = p.ink2) } }
        s.steps.forEachIndexed { i, x -> app.everley.lifaos.ui.screens.daily.StepLine(i + 1, x.text) }
        if (s.say.isNotBlank()) Text("最後說：「${s.say}」", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 8.dp))
        if (pets && bad.isNotEmpty()) Column(Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(p.mix(p.coral, 0.2f)).padding(14.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("paw", null, size = 22.dp); Text("　先請毛孩到別的房間", style = MaterialTheme.typography.titleSmall, color = p.ink) }; bad.forEach { m -> Text("${m.name}：${m.note}" + (WitchBook.SWAP[m.id]?.let { "\n可以換成$it。" } ?: ""), style = MaterialTheme.typography.bodySmall, color = p.ink, modifier = Modifier.padding(top = 6.dp)) } }
        if (s.warn.isNotBlank()) app.everley.lifaos.ui.screens.daily.CareNote(s.warn)
        NookButton("一步一步帶我做", { SoundFx.play(Cue.OPEN); onPlay() }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.INDIGO, icon = "wand", big = true)
        if (done.isNotEmpty()) Hint("做過 ${done.size} 次，上次是${TimeUtil.friendly(done.first().at)}", Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun SpellEditor(vm: LifaViewModel, r: RecordEntity, new: Boolean, onClose: () -> Unit) {
    CrudSheet(if (new) "自己的配方" else "編輯配方", listOf(FieldSpec.Text("title", "名字", required = true), FieldSpec.Pick("aim", "為了什麼", (listOf("自己的") + WitchBook.AIMS.map { it.first }).map { Option(it, it) }), FieldSpec.Chips("mats", "材料", WitchBook.mats.map { Option(it.id, it.name) }), FieldSpec.Text("need", "其他需要的東西"), FieldSpec.Lines("steps", "步驟", hint = "一行一步。結尾加 ~stir（畫圈）、~knot（打結）、~fire（看火）、~breath（呼吸）、~hold（按住）、~wait30（等三十秒）會有動作"), FieldSpec.Text("say", "最後說的話"), FieldSpec.Text("warn", "要小心的事")),
        mapOf("title" to r.title, "aim" to r.tag.ifBlank { "自己的" }, "mats" to r.d("mats").split(',').filter { it.isNotBlank() }, "need" to r.d("need"), "steps" to r.body.lines().filter { it.isNotBlank() }, "say" to r.d("say"), "warn" to r.d("warn")), onClose,
        { v -> vm.save(r.with("need" to v.str("need"), "say" to v.str("say"), "warn" to v.str("warn"), "mats" to v.list("mats").joinToString(",")).copy(title = v.str("title").trim(), body = v.list("steps").joinToString("\n"), tag = v.str("aim").ifBlank { "自己的" }, updatedAt = TimeUtil.nowIso()), v.str("title").trim()); null }, icon = "wand", isNew = new, onDelete = if (new) null else ({ vm.delete(r) }))
}

// ───────────────────────────── 影子書 ─────────────────────────────

private fun androidx.compose.foundation.lazy.LazyListScope.shadowBook(vm: LifaViewModel, logs: List<RecordEntity>, all: List<WitchBook.Spell>, onOpen: (String) -> Unit) {
    if (logs.isEmpty()) { item(key = "none") { EmptyState("做完一個小魔法，這裡就會多一頁：那天的月亮、心情、抽到的牌，還有你想說的話。", icon = "book") }; return }
    item(key = "sum") { val p = LifaTheme.colors; val felt = logs.filter { it.d("felt").isNotBlank() }; LifaCard(accent = p.indigo) { Text("一共 ${logs.size} 頁", style = MaterialTheme.typography.titleLarge, color = p.ink); logs.groupingBy { it.title }.eachCount().maxByOrNull { it.value }?.let { if (it.value > 1) Hint("最常做的是「${it.key}」，${it.value} 次") }; val good = felt.count { it.d("felt") in setOf("有", "有一點") }; if (felt.size >= 5) Hint("回頭寫過感覺的 ${felt.size} 次裡，有 $good 次覺得有。") } }
    logs.take(80).forEach { r -> item(key = r.id) { ShadowPage(vm, r) { if (all.any { it.id == r.refId }) onOpen(r.refId) } } }
}
@Composable
private fun ShadowPage(vm: LifaViewModel, r: RecordEntity, onOpen: () -> Unit) {
    val p = LifaTheme.colors; var write by remember { mutableStateOf(false) }
    LifaCard(menu = listOf(QuickItem("寫幾句", "edit", p.star) { write = true }, QuickItem("再做一次", "wand", p.indigo) { onOpen() }, QuickItem("撕掉這頁", "trash", p.coral) { vm.delete(r) })) {
        Row(verticalAlignment = Alignment.CenterVertically) { MoonGlyph(TimeUtil.dateOf(r.at)?.let { TimeUtil.moonAgeOn(it) } ?: 0.0, size = 30.dp); Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(listOf(TimeUtil.friendly(r.at), r.d("sky"), r.d("mood"), r.d("card")).filter { it.isNotBlank() }.joinToString("・")) }; if (r.d("felt").isNotBlank()) TagChip(r.d("felt"), accent = p.sakura) }
        if (r.body.isNotBlank()) Text(r.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp).clickable { write = true }) else NookButton("寫幾句", { write = true }, Modifier.padding(top = 6.dp), kind = ButtonKind.GHOST, icon = "feather", small = true)
    }
    if (write) app.everley.lifaos.ui.screens.tea.TextEditSheet("那天的感覺", r.body, "收進影子書", { write = false }, 4) { t -> vm.save(r.copy(body = t.trim(), updatedAt = TimeUtil.nowIso())); write = false }
}

// ───────────────────────────── 素材櫃 ─────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MatShelf(vm: LifaViewModel) {
    val p = LifaTheme.colors; val shelf = rememberShelf(vm); var look by remember { mutableStateOf<WitchBook.Mat?>(null) }; var safe by rememberSaveable { mutableStateOf("") }; val lists = vm.recs(Rec.LIST)
    fun put(h: Set<String>, l: Set<String>) = vm.save(shelf.r.with("have" to h.joinToString(","), "low" to l.joinToString(",")).copy(updatedAt = TimeUtil.nowIso()))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ChoiceChipRow(listOf(ChipOption("", "全部"), ChipOption("have", "我有的", count = shelf.have.size), ChipOption("0", "毛孩放心", "paw"), ChipOption("2", "毛孩危險", "shield")), safe, { safe = it })
        FlowRow(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            WitchBook.mats.filter { when (safe) { "" -> true; "have" -> it.id in shelf.have; else -> "${it.pet}" == safe } }.forEach { m -> val on = m.id in shelf.have
                Column(Modifier.width(98.dp).clip(RoundedCornerShape(24.dp)).background(if (on) p.mix(p.leaf, 0.34f) else p.surface).clickable { look = m }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box { LifaIcon(m.icon, null, size = 34.dp); if (m.pet == 2) Box(Modifier.align(Alignment.TopEnd).offset(6.dp, (-3).dp).size(12.dp).clip(CircleShape).background(p.coral)) }; Text(m.name, style = MaterialTheme.typography.labelLarge, color = p.ink, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.padding(top = 5.dp)); Text(if (m.id in shelf.low) "快用完了" else if (on) "有" else " ", style = MaterialTheme.typography.labelSmall, color = p.inkOf(if (m.id in shelf.low) p.orange else p.leaf)) }
            }
        }
        Hint("紅點是對貓、狗、兔子有危險的。沒有標的也不代表可以吃，牠們的東西和你的東西分開放。資料來源：ASPCA 動物中毒防治中心、Merck 獸醫手冊、Pet Poison Helpline。兔子的資料比較少，不確定就當作不行。")
    }
    look?.let { m -> TeaSheet({ look = null }) {
        val on = m.id in shelf.have; val low = m.id in shelf.low
        Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(m.icon, null, size = 46.dp); Column(Modifier.padding(start = 12.dp)) { Text(m.name, style = MaterialTheme.typography.headlineSmall, color = p.ink); Hint(m.about) } }
        if (m.note.isNotBlank() || m.pet > 0) Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.mix(if (m.pet == 2) p.coral else if (m.pet == 1) p.star else p.leaf, 0.22f)).padding(14.dp)) { Text(when (m.pet) { 2 -> "對毛孩有危險"; 1 -> "要小心放"; else -> "毛孩可以放心" }, style = MaterialTheme.typography.titleSmall, color = p.ink); if (m.note.isNotBlank()) Text(m.note, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 3.dp)); WitchBook.SWAP[m.id]?.let { Text("可以換成$it。", style = MaterialTheme.typography.bodyMedium, color = p.ink) } }
        val uses = WitchBook.spells.filter { m.id in it.mats }; if (uses.isNotEmpty()) Hint("用在：" + uses.take(8).joinToString("、") { it.name }, Modifier.padding(top = 10.dp))
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton(if (on) "沒有了" else "我有這個", { put(if (on) shelf.have - m.id else shelf.have + m.id, shelf.low - m.id); SoundFx.play(if (on) Cue.UNCHECK else Cue.JAR); look = null }, Modifier.weight(1f), kind = if (on) ButtonKind.SOFT else ButtonKind.LEAF, icon = "jar")
            if (on) NookButton(if (low) "補好了" else "快用完了", { put(shelf.have, if (low) shelf.low - m.id else shelf.low + m.id); if (!low) { val l = lists.firstOrNull { "買" in it.title } ?: RecordEntity(TimeUtil.newId("ls"), Rec.LIST, "要買的", tag = "basket", at = TimeUtil.nowIso()).also { vm.save(it) }; vm.save(RecordEntity(TimeUtil.newId("li"), Rec.LISTITEM, m.name, refId = l.id, at = TimeUtil.nowIso())); LifaMessenger.banner("放進「${l.title}」了", "素材櫃", "basket") }; look = null }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "basket")
        }
    } }
}
