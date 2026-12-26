// File: app/src/main/java/app/everley/lifaos/ui/screens/spirit/TarotRoom.kt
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
import androidx.compose.foundation.lazy.LazyListScope
import app.everley.lifaos.data.content.TarotBook
import androidx.compose.ui.zIndex
import app.everley.lifaos.data.repository.keepReading
import app.everley.lifaos.data.repository.selectDeck
import app.everley.lifaos.data.repository.tarotSerious
import app.everley.lifaos.ui.screens.daily.CareNote
import app.everley.lifaos.ui.screens.daily.LeadCard
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import kotlin.random.Random

/** 自己畫的牌：kind = tarot_art，refId = 牌組，tag = 牌 */
private const val ART = "tarot_art"
private class Laid(val card: TarotCardEntity, val rev: Boolean, val spot: TarotBook.Spot)
private fun parse(r: RecordEntity, by: Map<String, TarotCardEntity>): List<Laid> = r.d("cards").split(";").mapNotNull { l -> val a = l.split(":"); val c = by[a.getOrNull(0)] ?: return@mapNotNull null; Laid(c, a.getOrNull(1) == "1", TarotBook.Spot(a.getOrElse(2) { "" }, a.getOrNull(3)?.toFloatOrNull() ?: 0f, a.getOrNull(4)?.toFloatOrNull() ?: 0f, a.getOrNull(5) == "1")) }

/** 塔羅：每日一牌、牌陣、日記、圖鑑、小魔法。 */
@Composable
fun TarotScreen(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors
    val decks = vm.rows("tarotDecks") { it.tarotDeckDao().observeAll() }; val cards = vm.rows("tarotCards") { it.tarotCardDao().observeAll() }; val readings = vm.rows("tarotReadings") { it.tarotReadingDao().observeAll() }
    val books = vm.recs("tarot_read").sortedByDescending { it.at }; val by = remember(cards) { cards.associateBy { it.id } }
    val deck = decks.firstOrNull { it.selected } ?: decks.firstOrNull(); val own = vm.recs(ART).filter { it.refId == deck?.id }.associate { it.tag to it.images.firstOrNull().orEmpty() }
    val tint = deck?.colorHex?.let { p.mix(hexColor(it), 0.75f, Color(0xFF4A4688)) } ?: Color(0xFF6E66B8)
    var seg by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.substringBefore("/").ifBlank { "daily" }) }; var page by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.substringAfter("read/", "")) }
    var spread by remember { mutableStateOf<TarotBook.Spread?>(null) }; var q by rememberSaveable { mutableStateOf("") }; var side by rememberSaveable { mutableStateOf("SELF") }; var with by rememberSaveable { mutableStateOf(false) }
    var card by rememberSaveable { mutableStateOf("") }
    spread?.let { sp -> TarotTable(cards, sp, own, tint, { spread = null }) { got, rest ->
        val h = if (with) rest.randomOrNull() else null
        vm.exec { page = keepReading(sp, q, side, got.map { it.card to it.rev }, h?.let { it.card to it.rev }) }; q = ""; spread = null; SoundFx.play(Cue.PAGE)
    } }
    books.firstOrNull { it.id == page }?.let { r -> ReadingPage(vm, r, by, own, books, readings) { page = "" }; return }
    by[card]?.let { c -> CardPage(vm, c, deck?.id.orEmpty(), own[c.id].orEmpty(), readings) { card = "" }; return }
    fun start(s: TarotBook.Spread) { if (cards.size < s.spots.size + 1) LifaMessenger.banner("牌庫裡的牌不夠多", "塔羅", "cards") else { SoundFx.play(Cue.OPEN); spread = s } }
    ScreenList {
        item(key = "seg") { ChoiceChipRow(listOf(ChipOption("daily", "每日", "cards"), ChipOption("spread", "牌陣", "grid"), ChipOption("log", "日記", "book", books.size), ChipOption("dex", "圖鑑", "sparkle")), seg, { seg = it }) }
        val due = books.firstOrNull { it.until.isNotBlank() && it.until <= TimeUtil.today().toString() && it.d("after").isBlank() && it.tag != "one" }
        when (seg) {
            "spread" -> item(key = "spread") { SpreadPick(vm, q, { q = it }, side, { side = it }, with, { with = it }) { start(it) } }
            "log" -> logTab(books, by, own, due) { page = it }
            "dex" -> dexTab(vm, decks, cards, readings, own) { card = it }
            "spell" -> item(key = "spell") { NookButton("小魔法搬到「巫術」了", { scope.open("witch/spells") }, Modifier.fillMaxWidth(), kind = ButtonKind.INDIGO, icon = "wand", big = true) }
            else -> {
                item(key = "today") { val t = books.firstOrNull { it.tag == "one" && it.title == "今天的牌" && TimeUtil.dateOf(it.at) == TimeUtil.today() }; TodayCard(t, by, own, tint, { q = ""; start(TarotBook.spreads[0]) }) { page = it } }
                if (due != null) item(key = "due") { DueCard(due) { page = due.id } }
                item(key = "ask") {
                    LifaCard(accent = p.indigo) {
                        Text("心裡有一件事？", style = MaterialTheme.typography.titleMedium, color = p.ink); TeaField(q, { q = it }, "想問什麼（可以空白）", Modifier.fillMaxWidth().padding(top = 8.dp))
                        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("抽一張", { if (q.isBlank()) q = "想知道的事"; start(TarotBook.spreads[0]) }, Modifier.weight(1f), kind = ButtonKind.INDIGO, icon = "cards"); NookButton("三張牌", { start(TarotBook.spreads[1]) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "cards") }
                        if (tarotSerious(q)) Hint("重要的決定再多問一個人：家人、醫師，或懂這件事的人。", Modifier.padding(top = 6.dp))
                    }
                }
                if (readings.size >= 5) item(key = "stat") { StatCard(readings, by) }
            }
        }
    }
}

/** 今天的牌：還沒抽是牌背，抽了就放在桌上 */
@Composable
private fun TodayCard(r: RecordEntity?, by: Map<String, TarotCardEntity>, own: Map<String, String>, tint: Color, onDraw: () -> Unit, open: (String) -> Unit) {
    val p = LifaTheme.colors; val l = r?.let { parse(it, by).firstOrNull() }; val tilt = rememberTilt(); val hit = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.graphicsLayer { rotationY = tilt.x * 9f; rotationX = (tilt.y - 0.8f) * -6f; cameraDistance = 14f * density; shadowElevation = 22f; shape = RoundedCornerShape(19.dp) }.squish(hit).clickable(hit, null, onClickLabel = if (l == null) "抽今天的牌" else "看今天的牌") { if (l == null) onDraw() else open(r.id) }) {
            if (l == null) TarotBack(176.dp, Modifier.glare { tilt.x }, tint) else TarotCardFace(l.card, l.rev, 176.dp, Modifier.glare { tilt.x }, own[l.card.id].orEmpty())
        }
        if (l == null) Text("點一下，洗今天的牌", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 14.dp))
        else { Text(l.card.name + if (l.rev) "（逆位）" else "", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 14.dp)); Text(if (l.rev) l.card.reversed else l.card.upright, style = MaterialTheme.typography.bodyMedium, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 20.dp)) }
    }
}
@Composable
private fun DueCard(r: RecordEntity, onClick: () -> Unit) { val p = LifaTheme.colors; LifaCard(accent = p.star, onClick = onClick) { Text("三個星期前，你問過牌：", style = MaterialTheme.typography.labelLarge, color = p.ink2); Text("「${r.title}」", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("後來怎麼樣了？回去看看那一桌，寫一句就好。", Modifier.padding(top = 4.dp)) } }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpreadPick(vm: LifaViewModel, q: String, onQ: (String) -> Unit, side: String, onSide: (String) -> Unit, with: Boolean, onWith: (Boolean) -> Unit, onStart: (TarotBook.Spread) -> Unit) {
    val p = LifaTheme.colors; val mine = vm.recs(Rec.SPREAD)
    val all = TarotBook.spreads.drop(1) + SPREADS.map { (n, l) -> TarotBook.Spread("x_$n", n, "${l.size} 張", TarotBook.auto(l)) } + mine.map { m -> val l = m.body.lines().filter { it.isNotBlank() }; val xy = m.d("xy").split(";").mapNotNull { a -> a.split(",").let { b -> if (b.size < 3) null else Triple(b[0].toFloat(), b[1].toFloat(), b[2] == "1") } }; TarotBook.Spread(m.id, m.title, "自己設計的", if (xy.size == l.size) l.mapIndexed { i, s -> TarotBook.Spot(s, xy[i].first, xy[i].second, xy[i].third) } else TarotBook.auto(l)) }
    var id by rememberSaveable { mutableStateOf("time") }; val sp = all.firstOrNull { it.id == id } ?: all[0]; var edit by remember { mutableStateOf<RecordEntity?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LifaCard(accent = p.indigo) {
            Text(sp.name, style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(sp.note)
            SpreadMap(sp.spots, Modifier.fillMaxWidth().height(230.dp).padding(vertical = 12.dp)) { i, w -> Box(Modifier.size(w, w * 1.5f).clip(RoundedCornerShape(w * 0.12f)).background(p.mix(p.indigo, 0.32f)).border(1.5.dp, p.surface, RoundedCornerShape(w * 0.12f)), contentAlignment = Alignment.Center) { Text("${i + 1}", fontFamily = Fredoka, color = p.ink, style = MaterialTheme.typography.labelLarge) } }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { sp.spots.forEachIndexed { i, s -> TagChip("${i + 1} ${s.name}") } }
            TeaField(q, onQ, "想問什麼？（可以不寫）", Modifier.fillMaxWidth().padding(top = 12.dp))
            Text("這件事關於", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 10.dp))
            FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { TarotBook.Side.entries.forEach { s -> Chip(s.label, side == s.name, { onSide(s.name) }, icon = s.icon) } }
            ToggleRow("和霖蘅一起抽", with, onWith, Modifier.padding(top = 8.dp), "她也會拿一張，跟你說她看到什麼", "teacup")
            NookButton("開始洗牌", { onStart(sp) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.INDIGO, icon = "cards", big = true)
            if (tarotSerious(q)) Hint("重要的決定再多問一個人：家人、醫師，或懂這件事的人。", Modifier.padding(top = 6.dp))
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { all.forEach { s -> Box(if (mine.any { it.id == s.id }) Modifier.quickHold(s.name, listOf(QuickItem("改這個牌陣", "edit") { edit = mine.first { it.id == s.id } })) else Modifier) { Chip("${s.name}・${s.spots.size}", s.id == sp.id, { id = s.id }) } } }
        AddTile("自己設計一個牌陣", { edit = RecordEntity(TimeUtil.newId("sp"), Rec.SPREAD) })
    }
    edit?.let { SpreadEditor(vm, it, mine.none { m -> m.id == it.id }) { edit = null } }
}

/** 把牌陣畫在一塊區域裡，每個位置放什麼由外面決定 */
@Composable
private fun SpreadMap(sp: List<TarotBook.Spot>, modifier: Modifier, max: Dp = 96.dp, content: @Composable (Int, Dp) -> Unit) = BoxWithConstraints(modifier) {
    val mx = sp.maxOf { it.x } + 1f; val my = sp.maxOf { it.y } + 1f; val w = minOf(maxWidth / (mx * 1.16f), maxHeight / (my * 1.62f), max)
    val ox = (maxWidth - w * (mx * 1.16f - 0.16f)) / 2; val oy = (maxHeight - w * (my * 1.62f - 0.12f)) / 2
    sp.forEachIndexed { i, s -> Box(Modifier.offset(ox + w * (s.x * 1.16f), oy + w * (s.y * 1.62f)).graphicsLayer { rotationZ = if (s.turn) 90f else 0f }) { content(i, w) } }
}

/** 牌陣編輯器：每張牌用手指拖到想要的位置，點一下改名字，長一點的字也可以 */
@Composable
private fun SpreadEditor(vm: LifaViewModel, r: RecordEntity, new: Boolean, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val names = r.body.lines().filter { it.isNotBlank() }
    var title by remember { mutableStateOf(r.title) }
    val l = remember { mutableStateListOf<TarotBook.Spot>().apply { val xy = r.d("xy").split(";").map { it.split(",") }.filter { it.size >= 3 }; if (names.isEmpty()) addAll(TarotBook.auto(listOf("現在", "往前走"))) else if (xy.size == names.size) names.forEachIndexed { i, s -> add(TarotBook.Spot(s, xy[i][0].toFloat(), xy[i][1].toFloat(), xy[i][2] == "1")) } else addAll(TarotBook.auto(names)) } }
    var sel by remember { mutableIntStateOf(0) }
    TeaSheet(onClose) {
        Text(if (new) "設計一個牌陣" else "改牌陣", style = MaterialTheme.typography.titleLarge, color = p.ink); TeaField(title, { title = it }, "牌陣的名字", Modifier.fillMaxWidth().padding(top = 10.dp))
        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 12.dp).height(300.dp).clip(RoundedCornerShape(26.dp)).background(p.mix(p.indigo, 0.2f))) {
            val w = maxWidth / 5.6f; val wpx = with(LocalDensity.current) { w.toPx() }; val m = w * 0.1f
            l.forEachIndexed { i, s -> key(i) {
                Box(Modifier.offset(m + w * (s.x * 1.1f), m + w * (s.y * 1.2f)).size(w, w * 1.5f).graphicsLayer { rotationZ = if (s.turn) 90f else 0f }.clip(RoundedCornerShape(w * 0.12f)).background(if (sel == i) p.star else p.surface).border(2.dp, p.indigo, RoundedCornerShape(w * 0.12f)).pointerInput(i) {
                    detectDragGestures(onDragStart = { sel = i; Haptics.tap(ctx); SoundFx.play(Cue.DRAG) }, onDragEnd = { val c = l[i]; l[i] = TarotBook.Spot(c.name, Math.round(c.x * 2) / 2f, Math.round(c.y * 2) / 2f, c.turn); SoundFx.play(Cue.DROP); Haptics.tick(ctx) }) { ch, d -> ch.consume(); val c = l[i]; val dx = if (c.turn) -d.y else d.x; val dy = if (c.turn) d.x else d.y; l[i] = TarotBook.Spot(c.name, (c.x + dx / wpx / 1.1f).coerceIn(0f, 3.9f), (c.y + dy / wpx / 1.2f).coerceIn(0f, 3f), c.turn) }
                }.clickable { sel = i }, contentAlignment = Alignment.Center) { Text("${i + 1}", fontFamily = Fredoka, style = MaterialTheme.typography.titleMedium, color = Color(0xFF4A3A2C)) }
            } }
        }
        l.getOrNull(sel)?.let { c -> Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { TeaField(c.name, { t -> l[sel] = TarotBook.Spot(t.replace("\n", ""), c.x, c.y, c.turn) }, "第 ${sel + 1} 張問什麼", Modifier.weight(1f)); Spacer(Modifier.width(6.dp)); IconCircleButton("undo", "橫過來", { l[sel] = TarotBook.Spot(c.name, c.x, c.y, !c.turn) }, size = 46.dp, background = p.surface2); Spacer(Modifier.width(6.dp)); IconCircleButton("trash", "拿掉這張", { if (l.size > 1) { l.removeAt(sel); sel = 0 } }, size = 46.dp, background = p.surface2) } }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("加一張", { if (l.size < 13) { l.add(TarotBook.Spot("第 ${l.size + 1} 張", (l.size % 4).toFloat(), (l.size / 4).coerceAtMost(2) * 1f)); sel = l.size - 1 } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "plus")
            NookButton("存好", { val minX = l.minOf { it.x }; val minY = l.minOf { it.y }; vm.save(r.copy(title = title.trim().ifBlank { "我的牌陣" }, body = l.joinToString("\n") { it.name.ifBlank { "這一張" } }).with("xy" to l.joinToString(";") { "${it.x - minX},${it.y - minY},${if (it.turn) 1 else 0}" }), "牌陣"); onClose() }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check")
        }
        if (!new) NookButton("刪掉這個牌陣", { vm.delete(r); onClose() }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "trash")
    }
}

private fun LazyListScope.logTab(books: List<RecordEntity>, by: Map<String, TarotCardEntity>, own: Map<String, String>, due: RecordEntity?, open: (String) -> Unit) {
    if (due != null) item(key = "due") { DueCard(due) { open(due.id) } }
    if (books.isEmpty()) item(key = "none") { EmptyState("日記還是空的。抽完的每一桌都會自己收進來。", icon = "book") }
    books.take(120).forEach { r -> item(key = r.id) { val p = LifaTheme.colors; val l = parse(r, by)
        LifaCard(onClick = { open(r.id) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy((-16).dp)) { l.take(3).forEach { TarotCardFace(it.card, it.rev, 40.dp, own = own[it.card.id].orEmpty(), names = false) } }; Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Text(r.title, style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis); Text("${TimeUtil.friendly(r.at)}・${r.d("spread")}", style = MaterialTheme.typography.labelMedium, color = p.ink2); if (r.body.isNotBlank()) Text(r.body, style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                if (r.d("after").isNotBlank()) LifaIcon("check", "寫過後來", tint = p.leaf)
            }
        }
    } }
}

/** 一桌牌：每個位置的意思、合起來在說什麼、霖蘅看到的、筆記、後來怎麼樣。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadingPage(vm: LifaViewModel, r: RecordEntity, by: Map<String, TarotCardEntity>, own: Map<String, String>, books: List<RecordEntity>, readings: List<TarotReadingEntity>, onBack: () -> Unit) {
    val p = LifaTheme.colors; BackHandler { onBack() }
    val l = remember(r.d("cards"), by) { parse(r, by) }; var side by rememberSaveable(r.id) { mutableStateOf(r.d("side").ifBlank { "SELF" }) }; val sd = TarotBook.Side.entries.firstOrNull { it.name == side } ?: TarotBook.Side.SELF
    var note by rememberDraft("read:${r.id}", r.body); var after by rememberDraft("after:${r.id}", r.d("after")); val tilt = rememberTilt()
    val extra = r.d("extra").split(";").mapNotNull { a -> a.split(":").let { b -> by[b[0]]?.let { it to (b.getOrNull(1) == "1") } } }
    val her = r.d("her").split(":").let { a -> by[a[0]]?.let { it to (a.getOrNull(1) == "1") } }
    ScreenList {
        item(key = "h") { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "回到塔羅", onBack, size = 46.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(r.title, style = MaterialTheme.typography.titleLarge, color = p.ink); Text("${r.d("spread")}・${TimeUtil.friendly(r.at)}", style = MaterialTheme.typography.labelMedium, color = p.ink2) }; IconCircleButton("trash", "刪掉這一桌", { vm.delete(r); onBack() }, size = 46.dp) } }
        if (l.isNotEmpty()) item(key = "map") { SpreadMap(l.map { it.spot }, Modifier.fillMaxWidth().height(if (l.size == 1) 260.dp else if (l.size <= 4) 230.dp else 400.dp).clip(RoundedCornerShape(30.dp)).background(Brush.verticalGradient(listOf(Color(0xFF574C86), Color(0xFF6E5C8E)))).padding(14.dp), 150.dp) { i, w -> TarotCardFace(l[i].card, l[i].rev, w, Modifier.glare { tilt.x }, own[l[i].card.id].orEmpty(), names = w > 60.dp) } }
        item(key = "side") { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { TarotBook.Side.entries.forEach { s -> Chip(s.label, side == s.name, { side = s.name }, icon = s.icon) } } }
        l.forEachIndexed { i, x -> item(key = "c$i") { Meaning(if (l.size == 1) "" else "${i + 1}　${x.spot.name}", x.card, x.rev, sd, own[x.card.id].orEmpty(), readings.count { it.cardId == x.card.id }) } }
        extra.forEachIndexed { i, (c, rv) -> item(key = "e$i") { Meaning("補充牌", c, rv, sd, own[c.id].orEmpty(), 0) } }
        if (extra.size < 3) item(key = "more") { NookButton("哪裡不懂？補一張牌", { val used = l.map { it.card.id }.toSet() + extra.map { it.first.id }; by.values.filter { it.id !in used }.randomOrNull()?.let { c -> SoundFx.play(Cue.FLIP); vm.save(r.with("extra" to (r.d("extra").split(";").filter { it.isNotBlank() } + "${c.id}:${if (Random.nextDouble() < 0.3) 1 else 0}").joinToString(";"))) } }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "plus") }
        val combo = TarotBook.combo((l.map { it.card.nameEn to it.rev }) + extra.map { it.first.nameEn to it.second })
        if (combo.isNotEmpty()) item(key = "combo") { LifaCard(accent = p.star) { Text("合起來看", style = MaterialTheme.typography.titleMedium, color = p.ink); combo.forEach { Row(Modifier.padding(top = 8.dp)) { LifaIcon("sparkle", null, size = 18.dp); Text(it, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(start = 8.dp)) } } } }
        her?.let { (c, rv) -> item(key = "her") { LifaCard(accent = p.sakura) { Row(verticalAlignment = Alignment.CenterVertically) { TarotCardFace(c, rv, 78.dp, own = own[c.id].orEmpty(), names = false); Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { Text("霖蘅抽到${c.name}${if (rv) "，倒著的" else ""}", style = MaterialTheme.typography.titleSmall, color = p.ink); Text("「${TarotBook.her(c.nameEn, rv, r.id.hashCode())}」", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp)) } }; l.firstOrNull()?.let { Text("她看了看你的${it.card.name}：「${TarotBook.her(it.card.nameEn, it.rev, r.id.hashCode() / 7)}」", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 10.dp)) } } } }
        if (tarotSerious(r.title)) item(key = "care") { CareNote("這是重要的決定，再多問一個人：家人、醫師，或懂這件事的人。", "chat") }
        item(key = "note") { LifaCard { Text("我的解讀", style = MaterialTheme.typography.titleMedium, color = p.ink); TeaField(note, { note = it }, "第一眼看到什麼？想到誰？", Modifier.fillMaxWidth().padding(top = 8.dp), lines = 3); NookButton("記下來", { vm.save(r.copy(body = note.trim()), "解讀"); Drafts.clear("read:${r.id}") }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.LEAF, icon = "check") } }
        item(key = "after") { LifaCard(accent = if (r.until <= TimeUtil.today().toString() && r.d("after").isBlank()) p.star else null) {
            Text("後來呢？", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(if (r.d("after").isBlank()) "過幾個星期回來看，寫一句當時和現在的差別。${r.until.takeLast(5).replace("-", "/")} 會提醒你。" else "寫過了，隨時可以改。")
            TeaField(after, { after = it }, "後來發生了……", Modifier.fillMaxWidth().padding(top = 8.dp), lines = 2)
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("很像", "有一點像", "完全不一樣", "還在發生").forEach { t -> Chip(t, r.d("fit") == t, { vm.save(r.with("fit" to t)) }) } }
            NookButton("收好", { vm.save(r.with("after" to after.trim()), "後來"); Drafts.clear("after:${r.id}") }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.LEAF, icon = "check", enabled = after.isNotBlank())
        } }
        val same = books.filter { it.id != r.id && l.any { x -> x.card.id in it.d("cards") } }.take(3); if (same.isNotEmpty()) item(key = "same") { LifaCard { Text("這些牌以前也來過", style = MaterialTheme.typography.titleMedium, color = p.ink); same.forEach { s -> Text("・${TimeUtil.friendly(s.at)}　${s.title}", style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 4.dp)) } } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Meaning(spot: String, c: TarotCardEntity, rev: Boolean, side: TarotBook.Side, own: String, seen: Int) {
    val p = LifaTheme.colors; val s = TarotBook.side(c.nameEn, side); val suit = TarotBook.suit(c.nameEn)
    LifaCard {
        if (spot.isNotBlank()) Text(spot, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(bottom = 8.dp))
        Row { TarotCardFace(c, rev, 84.dp, own = own, names = false); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) { Text(c.name + if (rev) "（逆位）" else "", style = MaterialTheme.typography.titleLarge, color = p.ink); Text(c.nameEn, style = MaterialTheme.typography.labelMedium, color = p.ink3); Text(if (rev) c.reversed else c.upright, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp)) } }
        if (s.isNotBlank()) Row(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(20.dp)).background(p.surface2).padding(14.dp)) { LifaIcon(side.icon, null, size = 22.dp); Column(Modifier.padding(start = 10.dp)) { Text(side.label, style = MaterialTheme.typography.labelMedium, color = p.ink2); Text(s, style = MaterialTheme.typography.bodyMedium, color = p.ink); if (rev) Text("逆位的時候，把這句話放慢、放輕一點讀，先從自己這一邊開始。", style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 4.dp)) } }
        FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { TagChip(suit?.let { "${it.zh}・${it.element}" } ?: "大牌"); TarotBook.star(c.nameEn).takeIf { it.isNotBlank() }?.let { TagChip(it) }; TarotBook.numberNote(c.nameEn).takeIf { it.isNotBlank() }?.let { TagChip(it) }; if (seen > 1) TagChip("遇過 $seen 次", accent = p.star) }
    }
}

/** 最近的牌都在說什麼：四種元素的比例、最常來的牌 */
@Composable
private fun StatCard(readings: List<TarotReadingEntity>, by: Map<String, TarotCardEntity>) {
    val p = LifaTheme.colors; val l = readings.sortedByDescending { it.at }.take(60).mapNotNull { by[it.cardId] }; val top = l.groupingBy { it.id }.eachCount().maxByOrNull { it.value }
    LifaCard { Text("最近 ${l.size} 張牌", style = MaterialTheme.typography.titleMedium, color = p.ink)
        val parts = TarotBook.Suit.entries.map { s -> Triple("${s.zh}（${s.element}）", l.count { TarotBook.suit(it.nameEn) == s }, s.color) } + Triple("大牌", l.count { TarotBook.suit(it.nameEn) == null }, "#8C8AF0"); val max = parts.maxOf { it.second }.coerceAtLeast(1)
        parts.forEach { (n, k, c) -> Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Text(n, style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.width(92.dp)); LifaProgressBar(k / max.toFloat(), Modifier.weight(1f), color = hexColor(c)); Text("  $k", style = MaterialTheme.typography.labelLarge, fontFamily = Fredoka, color = p.ink2) } }
        if (top != null && top.value > 1) Hint("最常來找你的是「${by[top.key]?.name}」，${top.value} 次。", Modifier.padding(top = 8.dp)) }
}

private fun LazyListScope.dexTab(vm: LifaViewModel, decks: List<TarotDeckEntity>, cards: List<TarotCardEntity>, readings: List<TarotReadingEntity>, own: Map<String, String>, open: (String) -> Unit) {
    item(key = "dexp") { DexProgress(vm, "塔羅圖鑑", "張", readings.map { it.cardId }.distinct().size, "sk_witch", listOf(22, 39, 78), "抽到過的牌會自己點亮。", total = cards.size) }
    item(key = "decks") { DeckRow(vm, decks) }
    val seen = readings.map { it.cardId }.toSet()
    cards.sortedBy { it.number }.chunked(4).forEachIndexed { k, row -> item(key = "r$k") { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { row.forEach { c -> BoxWithConstraints(Modifier.weight(1f)) { val w = maxWidth; Box(Modifier.clip(RoundedCornerShape(w * 0.11f)).clickable(onClickLabel = c.name) { open(c.id) }.graphicsLayer { alpha = if (c.id in seen) 1f else 0.45f }) { TarotCardFace(c, false, w, own = own[c.id].orEmpty()) } } }; repeat(4 - row.size) { Spacer(Modifier.weight(1f)) } } } }
    item(key = "dn") { DeckNotes(vm, decks) }
}

@Composable
private fun DeckRow(vm: LifaViewModel, decks: List<TarotDeckEntity>) {
    val sel = decks.firstOrNull { it.selected } ?: decks.firstOrNull(); var edit by remember { mutableStateOf<TarotDeckEntity?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ChoiceChipRow(decks.map { ChipOption(it.id, it.name, "cards") }, sel?.id.orEmpty(), { id -> vm.exec { selectDeck(id) } })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("新增牌組", { edit = TarotDeckEntity(TimeUtil.newId("td"), "") }, kind = ButtonKind.GHOST, icon = "plus", small = true); sel?.let { d -> NookButton("編輯牌組", { edit = d }, kind = ButtonKind.GHOST, icon = "edit", small = true) } }
    }
    edit?.let { b -> val new = decks.none { it.id == b.id }; CrudSheet(if (new) "新增牌組" else "編輯牌組", listOf(FieldSpec.Text("name", "牌組名稱", required = true), FieldSpec.Text("note", "備註"), FieldSpec.ColorPick("colorHex", "牌背顏色")), mapOf("name" to b.name, "note" to b.note, "colorHex" to b.colorHex), { edit = null }, { v -> vm.save(b.copy(name = v.str("name").trim(), note = v.str("note"), colorHex = v.str("colorHex").ifBlank { b.colorHex }), v.str("name").trim()); null }, icon = "cards", isNew = new, onDelete = if (new) null else ({ vm.delete(b) })) }
}

/** 一張牌自己的頁面：四個面向、可以換成自己畫的圖、改牌義 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardPage(vm: LifaViewModel, c: TarotCardEntity, deck: String, own: String, readings: List<TarotReadingEntity>, onBack: () -> Unit) {
    val p = LifaTheme.colors; BackHandler { onBack() }; val tilt = rememberTilt(); var rev by remember { mutableStateOf(false) }; var edit by remember { mutableStateOf(false) }
    val turn by animateFloatAsState(if (rev) 180f else 0f, spring(0.6f, 200f), label = "rev"); val pick = rememberPhotoPick { vm.save(RecordEntity("ta_${deck}_${c.id}", ART, c.name, images = listOf(it), refId = deck, tag = c.id), "這張牌的新圖") }
    ScreenList {
        item(key = "h") { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "回到圖鑑", onBack, size = 46.dp); Text(c.name, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.weight(1f).padding(horizontal = 12.dp)); IconCircleButton("edit", "改牌義", { edit = true }, size = 46.dp) } }
        item(key = "card") { Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) { Box(Modifier.graphicsLayer { rotationZ = turn; rotationY = tilt.x * 10f; cameraDistance = 14f * density; shadowElevation = 24f; shape = RoundedCornerShape(24.dp) }.clickable(onClickLabel = "轉過來") { rev = !rev; SoundFx.play(Cue.TURN) }) { TarotCardFace(c, false, 220.dp, Modifier.glare { tilt.x }, own) } } }
        item(key = "m") { LifaCard { FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { c.keywords.forEach { TagChip(it) } }; Text("正位", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 10.dp)); Text(c.upright, style = MaterialTheme.typography.bodyLarge, color = p.ink); Text("逆位", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 10.dp)); Text(c.reversed, style = MaterialTheme.typography.bodyLarge, color = p.ink)
            val n = readings.count { it.cardId == c.id }; Hint(if (n == 0) "還沒有遇見過。" else "遇見過 $n 次，最近一次是${readings.filter { it.cardId == c.id }.maxOf { it.at }.let { TimeUtil.friendly(it) }}。", Modifier.padding(top = 10.dp)) } }
        item(key = "s") { LifaCard { TarotBook.Side.entries.forEach { s -> val t = TarotBook.side(c.nameEn, s); if (t.isNotBlank()) Row(Modifier.padding(vertical = 7.dp)) { LifaIcon(s.icon, null, size = 24.dp); Column(Modifier.padding(start = 12.dp)) { Text(s.label, style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(t, style = MaterialTheme.typography.bodyMedium, color = p.ink) } } }; TarotBook.star(c.nameEn).takeIf { it.isNotBlank() }?.let { Hint("星象：$it　${TarotBook.suit(c.nameEn)?.let { s -> "元素：${s.element}" }.orEmpty()}", Modifier.padding(top = 6.dp)) } } }
        item(key = "own") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("換成我畫的", { pick() }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "image"); if (own.isNotBlank()) NookButton("換回原本的", { vm.exec { database.recordDao().deleteById("ta_${deck}_${c.id}") } }, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "undo") } }
    }
    if (edit) CrudSheet("編輯牌義", listOf(FieldSpec.Text("name", "名稱", required = true), FieldSpec.Lines("keywords", "關鍵字"), FieldSpec.Text("upright", "正位", multiline = true), FieldSpec.Text("reversed", "逆位", multiline = true)), mapOf("name" to c.name, "keywords" to c.keywords, "upright" to c.upright, "reversed" to c.reversed), { edit = false }, { v -> vm.save(c.copy(name = v.str("name").trim(), keywords = v.list("keywords"), upright = v.str("upright"), reversed = v.str("reversed")), v.str("name").trim()); null }, icon = "cards", isNew = false)
}
