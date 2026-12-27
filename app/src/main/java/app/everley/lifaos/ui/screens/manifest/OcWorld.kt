// File: app/src/main/java/app/everley/lifaos/ui/screens/manifest/OcWorld.kt
package app.everley.lifaos.ui.screens.manifest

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
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.TextLinkStyles
import app.everley.lifaos.data.content.WorldBook
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.notes.rememberRawPick
import app.everley.lifaos.ui.screens.tea.TeaField
import kotlin.math.roundToInt

/** 世界觀：一個世界一本百科。詞條裡打 [[名字]] 就會連起來。 */
internal fun LazyListScope.worldTab(scope: AppScope, worlds: List<RecordEntity>, wiki: List<RecordEntity>, now: String, onNow: (String) -> Unit, open: (String) -> Unit) {
    val vm = scope.vm; val w = worlds.firstOrNull { it.id == now } ?: worlds.firstOrNull()
    item(key = "w_pick") { var edit by remember { mutableStateOf<RecordEntity?>(null) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (worlds.isNotEmpty()) ChoiceChipRow(worlds.map { ChipOption(it.id, it.title, "globe") }, w?.id.orEmpty(), onNow)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("新的世界", { edit = RecordEntity(TimeUtil.newId("ow"), OcRec.WORLD, sortOrder = worlds.size) }, Modifier.weight(1f), kind = if (worlds.isEmpty()) ButtonKind.PRIMARY else ButtonKind.SOFT, icon = "plus", small = worlds.isNotEmpty()); if (w != null) NookButton("改這個世界", { edit = w }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "edit", small = true) }
        }
        edit?.let { e -> CrudSheet("世界", listOf(FieldSpec.Text("title", "世界的名字", required = true), FieldSpec.Text("body", "一句話介紹", multiline = true)), mapOf("title" to e.title, "body" to e.body), { edit = null }, { v -> vm.save(e.copy(title = v.str("title").trim(), body = v.str("body"))); onNow(e.id); null }, icon = "globe", isNew = worlds.none { it.id == e.id }, onDelete = if (worlds.any { it.id == e.id }) ({ vm.delete(e) }) else null) }
    }
    if (w == null) { item(key = "w_none") { EmptyState("一個世界從一條規則開始就好。例如：說出口的承諾會變成看得見的線。", icon = "globe") }; return }
    val l = wiki.filter { it.refId == w.id }
    item(key = "w_map_${w.id}") { WorldMap(vm, w, l.filter { it.tag == "place" }, open) }
    item(key = "w_make") { MakerCard(vm, w, l.size) }
    item(key = "w_new") { var q by rememberSaveable { mutableStateOf("") }; var k by rememberSaveable { mutableStateOf("") }; val p = LifaTheme.colors
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TeaField(q, { q = it }, "找詞條，或打一個新名字", Modifier.fillMaxWidth()); ChoiceChipRow(listOf(ChipOption("", "全部", "list", l.size)) + WorldBook.kinds.map { x -> ChipOption(x.id, x.name, x.icon, l.count { it.tag == x.id }) }, k, { k = it })
            val s = l.filter { (k.isBlank() || it.tag == k) && (q.isBlank() || q.trim() in it.title || q.trim() in it.body) }.sortedBy { it.title }
            if (q.isNotBlank() && l.none { it.title == q.trim() }) NookButton("寫一條「${q.trim()}」", { val r = RecordEntity(TimeUtil.newId("wk"), OcRec.WIKI, q.trim(), refId = w.id, tag = k.ifBlank { "place" }, at = TimeUtil.nowIso()); vm.save(r); q = ""; open(r.id) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "plus")
            if (l.isEmpty() && q.isBlank()) EmptyState("百科還是空的。", icon = "book")
            if (k == "past" && s.size > 1) { Hint("從舊到新。按住拖著走，換先後順序。", Modifier.padding(start = 6.dp)); app.everley.lifaos.ui.components.DragGrid(l.filter { it.tag == "past" }.sortedBy { it.sortOrder }, { it.id }, { o -> vm.exec { o.forEachIndexed { i, r -> if (r.sortOrder != i) save(r.copy(sortOrder = i)) } } }, columns = 1, gap = 0.dp) { r, up ->
                Row(Modifier.fillMaxWidth().clickable { SoundFx.play(Cue.PAGE); open(r.id) }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.width(34.dp).height(58.dp), contentAlignment = Alignment.Center) { Box(Modifier.width(4.dp).fillMaxHeight().background(p.mix(p.sakura, 0.5f))); Box(Modifier.size(16.dp).clip(androidx.compose.foundation.shape.CircleShape).background(p.sakura)) }; Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(if (up) p.sel else p.surface).padding(horizontal = 14.dp, vertical = 10.dp)) { Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink); if (r.body.isNotBlank()) Text(WorldBook.cut(r.body).joinToString("") { it.first }.take(50), style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 1) } } } }
            else s.forEach { x -> val kd = WorldBook.kind(x.tag); ListRow(x.title, subtitle = kd.name + (if (x.body.isNotBlank()) "・" + WorldBook.cut(x.body).joinToString("") { it.first }.take(40) else ""), icon = kd.icon, onClick = { SoundFx.play(Cue.PAGE); open(x.id) }) }
            val lost = l.flatMap { WorldBook.links(it.body) }.distinct().filter { n -> l.none { it.title == n } }; if (lost.isNotEmpty() && q.isBlank()) LifaCard { Text("提到了，可是還沒寫", style = MaterialTheme.typography.titleMedium, color = p.ink); Row(Modifier.padding(top = 8.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { lost.take(20).forEach { n -> Chip(n, false, { q = n }, icon = "plus") } } }
        }
    }
}

/** 地圖：放一張圖，把地點釘上去 */
@Composable
private fun WorldMap(vm: LifaViewModel, w: RecordEntity, places: List<RecordEntity>, open: (String) -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; var pin by remember { mutableStateOf(false) }; var ratio by remember(w.images) { mutableFloatStateOf(1.2f) }
    val pick = rememberRawPick { vm.save(w.copy(images = listOf(it))) }; val img = w.images.firstOrNull(); val bmp = if (img != null) rememberPic(img, 480) else null; LaunchedEffect(bmp) { bmp?.let { ratio = (it.width / it.height.toFloat()).coerceIn(0.6f, 2f) } }
    LifaCard {
        Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(w.title, style = MaterialTheme.typography.titleLarge, color = p.ink); if (w.body.isNotBlank()) Text(w.body, style = MaterialTheme.typography.bodySmall, color = p.ink2) }; NookButton(if (img == null) "放地圖" else "換地圖", { pick() }, kind = ButtonKind.GHOST, icon = "image", small = true) }
        if (img != null) {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 10.dp).aspectRatio(ratio).clip(RoundedCornerShape(22.dp))) {
                val bw = constraints.maxWidth.toFloat(); val bh = constraints.maxHeight.toFloat(); Pic(img, Modifier.fillMaxSize(), edge = 1440, description = "${w.title}的地圖")
                places.filter { it.d("x").isNotBlank() }.forEach { r -> key(r.id) { var o by remember(r.d("x"), r.d("y")) { mutableStateOf(Offset((r.d("x").toFloatOrNull() ?: 0.5f) * bw, (r.d("y").toFloatOrNull() ?: 0.5f) * bh)) }
                    Column(Modifier.offset { IntOffset((o.x - 40.dp.toPx()).roundToInt(), (o.y - 30.dp.toPx()).roundToInt()) }.width(80.dp).pointerInput(r.id) { detectDragGestures(onDragStart = { Haptics.tap(ctx); SoundFx.play(Cue.DRAG) }, onDragEnd = { SoundFx.play(Cue.DROP); vm.save(r.with("x" to "${o.x / bw}", "y" to "${o.y / bh}")) }) { c, d -> c.consume(); o = Offset((o.x + d.x).coerceIn(0f, bw), (o.y + d.y).coerceIn(0f, bh)) } }.clickable { open(r.id) }, horizontalAlignment = Alignment.CenterHorizontally) { LifaIcon("pin", null, size = 30.dp); Text(r.title, style = MaterialTheme.typography.labelSmall, color = p.ink, maxLines = 1, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(p.surface.copy(alpha = 0.85f)).padding(horizontal = 6.dp)) } } }
            }
            val rest = places.filter { it.d("x").isBlank() }; if (rest.isNotEmpty()) Row(Modifier.padding(top = 8.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { rest.forEach { r -> Chip("釘上${r.title}", false, { vm.save(r.with("x" to "0.5", "y" to "0.5")); SoundFx.play(Cue.STAMP) }, icon = "pin") } }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MakerCard(vm: LifaViewModel, w: RecordEntity, n: Int) {
    val p = LifaTheme.colors; var got by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    LifaCard(accent = p.sakura) {
        Text("想不到的時候", style = MaterialTheme.typography.titleMedium, color = p.ink); FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { WorldBook.makers.forEach { (k, name) -> Chip(name, got?.first == k, { SoundFx.play(Cue.SHUFFLE); val m = WorldBook.make(k); got = Triple(k, m.first, m.second) }) } }
        got?.let { (k, a, b) -> Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(22.dp)).background(p.surface2).padding(14.dp)) { Text(a, style = MaterialTheme.typography.titleLarge, color = p.ink); Text(b, style = MaterialTheme.typography.bodyMedium, color = p.ink); Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("寫進百科", { vm.save(RecordEntity(TimeUtil.newId("wk"), OcRec.WIKI, if (a in listOf("規則", "一樣東西", "一段劇情")) b.take(12).trimEnd('，', '。') else a, b, refId = w.id, tag = when (k) { "name" -> "word"; "plot" -> "past"; else -> k }, at = TimeUtil.nowIso()), a); got = null }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "book", small = true); NookButton("再一個", { SoundFx.play(Cue.SHUFFLE); val m = WorldBook.make(k); got = Triple(k, m.first, m.second) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh", small = true) } } }
    }
}

/** 百科的一條 */
@Composable
internal fun WikiPage(scope: AppScope, r: RecordEntity, wiki: List<RecordEntity>, ocs: List<OcEntity>, onOpen: (String) -> Unit, onBack: () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; BackHandler { onBack() }; val kd = WorldBook.kind(r.tag); var edit by remember { mutableStateOf(r.body.isBlank() && r.data.isEmpty()) }; val same = wiki.filter { it.refId == r.refId }
    fun go(n: String) { same.firstOrNull { it.title == n }?.let { SoundFx.play(Cue.PAGE); onOpen(it.id); return }; ocs.firstOrNull { it.name == n }?.let { scope.open("oc/c/${it.id}"); return }; LifaMessenger.ask("「$n」還沒寫過，要開一條嗎？", listOf("好", "先不用")) { i -> if (i == 0) { val x = RecordEntity(TimeUtil.newId("wk"), OcRec.WIKI, n, refId = r.refId, tag = "place", at = TimeUtil.nowIso()); vm.save(x); onOpen(x.id) } } }
    ScreenList {
        item(key = "h") { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "回到百科", onBack, size = 46.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(r.title, style = MaterialTheme.typography.headlineSmall, color = p.ink); Text(kd.name, style = MaterialTheme.typography.labelMedium, color = p.ink2) }; IconCircleButton("edit", "編輯", { edit = true }, size = 46.dp) } }
        r.images.firstOrNull()?.let { item(key = "img") { Pic(it, Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(28.dp)), edge = 1000, description = r.title) } }
        item(key = "b") { LifaCard { if (r.body.isBlank()) Hint("還沒寫內容。打 [[名字]] 就會連到別的詞條或角色。") else LinkText(r.body, ::go); kd.ask.forEachIndexed { i, q -> val a = r.d("a$i"); if (a.isNotBlank()) { Text(q, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp)); LinkText(a, ::go) } } } }
        val back = same.filter { it.id != r.id && (r.title in WorldBook.links(it.body + it.data.values.joinToString(" "))) }; if (back.isNotEmpty()) item(key = "back") { LifaCard { Text("提到這裡的", style = MaterialTheme.typography.titleMedium, color = p.ink); back.forEach { ListRow(it.title, subtitle = WorldBook.kind(it.tag).name, icon = WorldBook.kind(it.tag).icon, onClick = { onOpen(it.id) }) } } }
    }
    if (edit) CrudSheet("詞條", listOf(FieldSpec.Text("title", "名字", required = true), FieldSpec.Pick("tag", "分類", WorldBook.kinds.map { Option(it.id, it.name) }), FieldSpec.Picture("img", "圖片", round = false), FieldSpec.Text("body", "介紹", hint = "打 [[名字]] 會變成連結", multiline = true)) + kd.ask.mapIndexed { i, q -> FieldSpec.Text("a$i", q, multiline = true) }, mapOf("title" to r.title, "tag" to r.tag, "img" to r.images.firstOrNull().orEmpty(), "body" to r.body) + kd.ask.indices.associate { "a$it" to r.d("a$it") }, { edit = false }, { v -> val t = v.str("title").trim(); vm.exec { save(r.copy(title = t, tag = v.str("tag"), body = v.str("body"), images = listOf(v.str("img")).filter { it.isNotBlank() }, data = r.data + kd.ask.indices.associate { "a$it" to v.str("a$it") } + ("seen" to "1"))); if (t != r.title) same.filter { "[[${r.title}" in it.body }.forEach { save(it.copy(body = it.body.replace("[[${r.title}]]", "[[$t]]").replace("[[${r.title}|", "[[$t|"))) } }; null }, icon = kd.icon, isNew = false, onDelete = { vm.delete(r); onBack() })
}

@Composable
internal fun LinkText(t: String, go: (String) -> Unit) {
    val p = LifaTheme.colors; val c = p.inkOf(p.indigo)
    Text(buildAnnotatedString { WorldBook.cut(t).forEach { (s, to) -> if (to == null) append(s) else withLink(LinkAnnotation.Clickable(to, TextLinkStyles(SpanStyle(color = c, fontWeight = FontWeight.Bold))) { go(to) }) { append(s) } } }, style = MaterialTheme.typography.bodyLarge, color = p.ink)
}
