// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/CreateKit.kt
package app.everley.lifaos.ui.screens.studio

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.CreateBook
import app.everley.lifaos.data.local.entity.OcEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.KitRec
import app.everley.lifaos.data.repository.kitDone
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.DoodleDialog
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.PicStore
import app.everley.lifaos.ui.components.ShareOut
import app.everley.lifaos.ui.components.num
import app.everley.lifaos.ui.components.rememberPhotoPick
import app.everley.lifaos.ui.components.rememberSnapper
import app.everley.lifaos.ui.components.snap
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.care.pdfOf
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.LeadCard
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.screens.tea.TextEditSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 創作工具箱：配色抽籤（含從照片取色）、四格漫畫框、小說進度、一年回顧畫冊。 */
@Composable
fun KitScreen(scope: AppScope) {
    var tab by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.ifBlank { "board" }) }
    val tabs: @Composable () -> Unit = {
        ChoiceChipRow(listOf(ChipOption("board", "參考板", "pin"), ChipOption("eye", "眼睛圖書館", "eye"), ChipOption("check", "檢查", "search"), ChipOption("color", "配色", "palette"), ChipOption("math", "換算", "calc"), ChipOption("comic", "四格", "comic"), ChipOption("novel", "小說", "train"), ChipOption("album", "畫冊", "book")), tab, { tab = it })
    }
    when (tab) { "board" -> RefBoards(scope, tabs); "eye" -> EyeTab(scope, tabs); "check" -> CheckTab(tabs); "math" -> MathTab(scope.vm, tabs); "comic" -> ComicTab(scope, tabs); "novel" -> NovelTab(scope, tabs); "album" -> AlbumTab(scope, tabs); else -> ColorTab(scope, tabs) }
}

private fun inkOn(c: Color) = if (c.luminance() > 0.45f) Color(0xFF4A3A2C) else Color.White

// ───────────────────────────── 配色 ─────────────────────────────

/** 五個罐子各抽一個顏色；喜歡的鎖住，其他再抽。照片也能取出五個顏色。 */
@Composable
private fun ColorTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    val saved = vm.recs(KitRec.PALETTE).sortedByDescending { it.at }
    val ocs = vm.rows("ocs") { it.ocDao().observeAll() }
    var now by rememberSaveable { mutableStateOf(CreateBook.jars.map { j -> j.inks.random().let { "${it.name}|${it.hex}" } }) }
    var lock by rememberSaveable { mutableStateOf(setOf<Int>()) }
    var topic by rememberSaveable { mutableStateOf(CreateBook.prompts.random()) }
    var photo by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var give by remember { mutableStateOf<List<String>?>(null) }
    fun fromPhoto(u: Uri) = co.launch {
        busy = true
        val got = withContext(Dispatchers.IO) { PicStore.load(ctx, u, 1200)?.let { b -> PicStore.saveBitmap(b) to fiveColors(b) } }
        if (got == null) LifaMessenger.banner("這張讀不到，換一張試試", "靈感相機", "camera")
        else { photo = got.first; now = got.second.mapIndexed { i, h -> "第 ${i + 1} 多的顏色|$h" }; lock = emptySet(); topic = CreateBook.prompts.random(); SoundFx.play(Cue.SHUTTER) }
        busy = false
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) fromPhoto(it) }
    var shot by rememberSaveable { mutableStateOf<Uri?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) shot?.let { fromPhoto(it) } }
    val snapper = rememberSnapper()
    ScreenList {
        item { tabs() }
        item(key = "card") {
            Column(Modifier.fillMaxWidth().snap(snapper).clip(RoundedCornerShape(34.dp)).background(p.surface).padding(12.dp)) {
                if (photo.isNotBlank()) Pic(photo, Modifier.fillMaxWidth().aspectRatio(1.7f).clip(RoundedCornerShape(26.dp)), edge = 820)
                Row(Modifier.fillMaxWidth().padding(top = if (photo.isBlank()) 0.dp else 10.dp).height(if (photo.isBlank()) 190.dp else 110.dp).clip(RoundedCornerShape(26.dp))) {
                    now.forEachIndexed { i, s ->
                        val c = hexColor(s.substringAfter('|'))
                        Column(Modifier.weight(if (i in lock) 1.25f else 1f).fillMaxSize().background(c).clickable(role = Role.Checkbox) { SoundFx.step(i); if (photo.isBlank()) lock = if (i in lock) lock - i else lock + i }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                            if (i in lock) LifaIcon("lock", "鎖住了", size = 20.dp, tint = inkOn(c))
                            Text(s.substringAfter('|').removePrefix("#"), style = MaterialTheme.typography.labelSmall, color = inkOn(c), maxLines = 1)
                        }
                    }
                }
                now.forEachIndexed { i, s ->
                    if (photo.isBlank()) Row(Modifier.padding(start = 8.dp, top = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(16.dp).clip(CircleShape).background(hexColor(s.substringAfter('|')))); Spacer(Modifier.width(8.dp))
                        Text(CreateBook.jars.getOrNull(i)?.name.orEmpty(), style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.width(36.dp)); Text(s.substringBefore('|'), style = MaterialTheme.typography.bodyMedium, color = p.ink)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(22.dp)).background(p.mix(p.star, 0.26f)).clickable(role = Role.Button) { SoundFx.play(Cue.PAGE); topic = CreateBook.prompts.filter { it != topic }.random() }.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon("bulb", null, size = 26.dp); Spacer(Modifier.width(10.dp)); Text("用這五個顏色畫：$topic", style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.weight(1f)); LifaIcon("refresh", "換一題", size = 18.dp, tint = p.ink3)
                }
            }
        }
        item(key = "go") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton(if (lock.isEmpty()) "抽一組顏色" else "留下鎖住的，其他再抽", {
                    SoundFx.play(Cue.SHUFFLE); photo = ""
                    now = CreateBook.jars.mapIndexed { i, j -> if (i in lock && now.size > i) now[i] else j.inks.random().let { "${it.name}|${it.hex}" } }
                    topic = CreateBook.prompts.random()
                }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "palette", big = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton(if (busy) "看顏色中" else "拍一個東西", { runCatching { app.everley.lifaos.ui.screens.tea.shotUri(ctx).also { shot = it; camera.launch(it) } }.onFailure { LifaMessenger.banner("這台手機沒有可以用的相機", "靈感相機", "camera") } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "camera", enabled = !busy)
                    NookButton("從照片取色", { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "image", enabled = !busy)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("收起來", { if (saved.any { it.body == now.joinToString("\n") }) LifaMessenger.banner("這一組已經在下面了", "配色", "palette") else { val r = RecordEntity(TimeUtil.newId("pl"), KitRec.PALETTE, title = topic, body = now.joinToString("\n"), images = listOf(photo).filter { it.isNotBlank() }, at = TimeUtil.nowIso()); vm.act("配色收好了", "palette") { save(r); kitDone("palette", 30, "sk_art", 6, "art", "配色") } } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check")
                    NookButton("給角色", { give = now }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "heart")
                    NookButton("存成圖", { co.launch { snapper.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, "配色"), "image/png", "配色") } } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "send")
                }
            }
        }
        if (saved.isNotEmpty()) item { AddHeader("收起來的 ${saved.size}", null) }
        saved.forEach { r ->
            item(key = r.id) {
                val list = r.body.lines().filter { '|' in it }
                LifaCard(padding = androidx.compose.foundation.layout.PaddingValues(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (r.images.isNotEmpty()) { Pic(r.images.first(), Modifier.size(58.dp).clip(RoundedCornerShape(18.dp)), edge = 220); Spacer(Modifier.width(10.dp)) }
                        Row(Modifier.weight(1f).height(58.dp).clip(RoundedCornerShape(18.dp)).clickable(role = Role.Button) { ShareOut.copy(ctx, list.joinToString("\n") { it.replace('|', ' ') }, "配色") }) { list.forEach { s -> Box(Modifier.weight(1f).fillMaxSize().background(hexColor(s.substringAfter('|')))) } }
                        LifaIcon("heart", "給角色", Modifier.clip(CircleShape).clickable { give = list }.padding(9.dp), size = 20.dp)
                        LifaIcon("x", "拿掉", Modifier.clip(CircleShape).clickable { vm.delete(r) }.padding(9.dp), size = 13.dp, tint = p.ink3)
                    }
                    Text(r.title, style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(start = 6.dp, top = 6.dp))
                }
            }
        }
    }
    give?.let { l -> GiveToOc(ocs, { give = null }) { o -> vm.save(o.copy(palette = l.map { it.substringAfter('|') }), "${o.name}的配色"); give = null } }
}

@Composable
private fun GiveToOc(ocs: List<OcEntity>, onClose: () -> Unit, onPick: (OcEntity) -> Unit) {
    val p = LifaTheme.colors
    TeaSheet(onClose) {
        Text("這組顏色給誰？", style = MaterialTheme.typography.titleLarge, color = p.ink)
        Hint("會換掉那個角色原本的配色。", Modifier.padding(bottom = 10.dp))
        if (ocs.isEmpty()) Text("還沒有角色，先到「OC」放一個。", style = MaterialTheme.typography.bodyMedium, color = p.ink2)
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) { ocs.forEach { o -> NookButton(o.name, { onPick(o) }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT) } }
    }
}

/** 照片裡最有代表性的五個顏色：縮小之後分群，太像的合併，再照面積排。 */
internal fun fiveColors(src: Bitmap): List<String> {
    val n = 56
    val b = Bitmap.createScaledBitmap(src, n, n, true)
    val px = IntArray(n * n); b.getPixels(px, 0, n, 0, 0, n, n)
    val pts = px.map { intArrayOf(it shr 16 and 255, it shr 8 and 255, it and 255) }
    // 起點取亮度排序後平均分佈的九個，結果每次都一樣
    val byLight = pts.sortedBy { it[0] * 3 + it[1] * 6 + it[2] }
    var cs = List(9) { k -> byLight[(k * (byLight.size - 1)) / 8].map { it.toDouble() }.toDoubleArray() }
    val count = IntArray(9)
    repeat(9) {
        val sum = Array(9) { DoubleArray(3) }; count.fill(0)
        pts.forEach { q -> val k = cs.indices.minBy { i -> val c = cs[i]; val r = q[0] - c[0]; val g = q[1] - c[1]; val bl = q[2] - c[2]; r * r + g * g + bl * bl }; count[k]++; for (j in 0..2) sum[k][j] += q[j].toDouble() }
        cs = cs.mapIndexed { i, c -> if (count[i] == 0) c else DoubleArray(3) { j -> sum[i][j] / count[i] } }
    }
    fun sat(c: DoubleArray) = (c.max() - c.min()) / c.max().coerceAtLeast(1.0)
    val rank = cs.indices.filter { count[it] > 0 }.sortedByDescending { count[it] * (0.55 + sat(cs[it])) }
    val out = ArrayList<DoubleArray>()
    fun far(c: DoubleArray, d: Double) = out.none { o -> kotlin.math.sqrt((o[0] - c[0]) * (o[0] - c[0]) + (o[1] - c[1]) * (o[1] - c[1]) + (o[2] - c[2]) * (o[2] - c[2])) < d }
    for (d in listOf(48.0, 26.0, 0.0)) for (i in rank) if (out.size < 5 && cs[i] !in out && far(cs[i], d)) out += cs[i]
    while (out.size < 5) out += (out.lastOrNull() ?: doubleArrayOf(200.0, 190.0, 170.0)).map { (it * 0.82).coerceIn(0.0, 255.0) }.toDoubleArray()
    return out.map { "#%02X%02X%02X".format(java.util.Locale.US, it[0].toInt(), it[1].toInt(), it[2].toInt()) }
}

// ───────────────────────────── 四格漫畫 ─────────────────────────────

/** 每一格的寬高比：放圖和手繪都照這個裁，畫進去不會被切掉。 */
private fun cellAspect(layout: String, i: Int) = when (layout) { "tall" -> 1.75f; "wide" -> 0.62f; "big" -> if (i == 0) 1.5f else 0.8f; else -> 1f }
private val LAYOUTS = listOf("square" to "田字", "tall" to "直的四格", "wide" to "橫的四格", "big" to "一大三小")

@Composable
private fun ComicTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val list = vm.recs(KitRec.COMIC).sortedByDescending { it.at }
    var open by rememberSaveable { mutableStateOf("") }
    val now = list.firstOrNull { it.id == open }
    if (now != null) { ComicEditor(scope, now) { open = "" }; return }
    ScreenList {
        item { tabs() }
        item(key = "lead") {
            LeadCard("comic", "四格漫畫框", "選好格子，把圖放進去就好", p.sakura) {
                NookButton("開一張新的", { val r = RecordEntity(TimeUtil.newId("cm"), KitRec.COMIC, images = listOf("", "", "", ""), at = TimeUtil.nowIso()).with("layout" to "square"); vm.save(r); open = r.id }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "plus")
            }
        }
        if (list.isEmpty()) item { Pic("art:comic", Modifier.fillMaxWidth().aspectRatio(1.3f).clip(RoundedCornerShape(34.dp)), edge = 820) }
        list.chunked(2).forEach { r ->
            item(key = r.first().id) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    r.forEach { c -> Column(Modifier.weight(1f).clip(RoundedCornerShape(26.dp)).background(p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.POP); open = c.id }.padding(8.dp)) { ComicPaper(c, Modifier.fillMaxWidth()); Text(c.title.ifBlank { "還沒取名" }, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.padding(6.dp), maxLines = 1, overflow = TextOverflow.Ellipsis) } }
                    if (r.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/** 一張四格。[onCell] 有給就可以點。 */
@Composable
private fun ComicPaper(c: RecordEntity, modifier: Modifier, onCell: ((Int) -> Unit)? = null) {
    val gap = if (onCell != null) 8.dp else 3.dp
    @Composable
    fun Cell(i: Int, m: Modifier) {
        val ref = c.images.getOrElse(i) { "" }
        val cap = c.d("c$i")
        Box(m.clip(RoundedCornerShape(if (onCell != null) 10.dp else 5.dp)).background(Color(0xFFFFFDF6)).border(if (onCell != null) 2.5.dp else 1.dp, Color(0xFF5B4636), RoundedCornerShape(if (onCell != null) 10.dp else 5.dp)).then(if (onCell != null) Modifier.clickable { onCell(i) } else Modifier)) {
            if (ref.isNotBlank()) Pic(ref, Modifier.fillMaxSize(), edge = if (onCell != null) 820 else 220, background = Color.Transparent)
            else if (onCell != null) Column(Modifier.align(Alignment.Center).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) { LifaIcon("plus", null, size = 26.dp, tint = Color(0xFFC9B79A)); Text(CreateBook.captions[i], style = MaterialTheme.typography.labelSmall, color = Color(0xFFA08C70), textAlign = TextAlign.Center) }
            if (cap.isNotBlank() && onCell != null) Text(cap, style = MaterialTheme.typography.labelLarge, color = Color(0xFF4A3A2C), textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.TopCenter).padding(8.dp).clip(RoundedCornerShape(50)).background(Color(0xF2FFFFFF)).border(1.5.dp, Color(0xFF5B4636), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 5.dp))
        }
    }
    Column(modifier.clip(RoundedCornerShape(if (onCell != null) 18.dp else 12.dp)).background(Color(0xFFFFF7E6)).padding(gap), verticalArrangement = Arrangement.spacedBy(gap)) {
        when (c.d("layout")) {
            "tall" -> for (i in 0..3) Cell(i, Modifier.fillMaxWidth().aspectRatio(cellAspect("tall", i)))
            "wide" -> Row(horizontalArrangement = Arrangement.spacedBy(gap)) { for (i in 0..3) Cell(i, Modifier.weight(1f).aspectRatio(cellAspect("wide", i))) }
            "big" -> { Cell(0, Modifier.fillMaxWidth().aspectRatio(cellAspect("big", 0))); Row(horizontalArrangement = Arrangement.spacedBy(gap)) { for (i in 1..3) Cell(i, Modifier.weight(1f).aspectRatio(cellAspect("big", i))) } }
            else -> for (r in 0..1) Row(horizontalArrangement = Arrangement.spacedBy(gap)) { for (i in 0..1) Cell(r * 2 + i, Modifier.weight(1f).aspectRatio(1f)) }
        }
    }
}

@Composable
private fun ComicEditor(scope: AppScope, c: RecordEntity, onClose: () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    val snapper = rememberSnapper()
    var cell by remember { mutableIntStateOf(-1) }
    var draw by remember { mutableIntStateOf(-1) }
    var write by remember { mutableIntStateOf(-1) }
    var target by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf(false) }
    fun put(i: Int, ref: String) = vm.save(c.copy(images = List(4) { k -> if (k == i) ref else c.images.getOrElse(k) { "" } }))
    val pick = rememberPhotoPick(cellAspect(c.d("layout"), target)) { put(target, it) }
    androidx.activity.compose.BackHandler { onClose() }
    ScreenList {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("回去", onClose, kind = ButtonKind.GHOST, icon = "back", small = true)
                Text(c.title.ifBlank { "還沒取名" }, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f).clickable { name = true }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                NookButton("取名", { name = true }, kind = ButtonKind.SOFT, icon = "edit", small = true)
            }
        }
        item { ChoiceChipRow(LAYOUTS.map { ChipOption(it.first, it.second) }, c.d("layout").ifBlank { "square" }, { vm.save(c.with("layout" to it)) }) }
        item(key = "paper") { ComicPaper(c, Modifier.fillMaxWidth().snap(snapper)) { cell = it } }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("存成圖", { co.launch { snapper.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, c.title.ifBlank { "四格漫畫" }), "image/png", "四格漫畫"); vm.act("四格完成", "comic") { kitDone("comic", 80, "sk_art", 16, "art", "四格漫畫") } } } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "send")
                NookButton("收進作品", { co.launch { val b = snapper.bitmap() ?: return@launch; val ref = withContext(Dispatchers.IO) { PicStore.saveBitmap(b.copy(Bitmap.Config.ARGB_8888, false), 92) }; vm.did("四格收進作品了", "comic", "記在作品和回憶相簿", "art") { save(RecordEntity(TimeUtil.newId("aw"), Rec.ARTWORK, title = c.title.ifBlank { "四格漫畫" }, tag = "完成", images = listOf(ref), at = TimeUtil.nowIso())); app.everley.lifaos.data.repository.Gain() } } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "palette")
                NookButton("丟掉", { LifaMessenger.ask("要把這張四格收掉嗎？", listOf("收掉", "留著")) { if (it == 0) { vm.delete(c); onClose() } } }, kind = ButtonKind.GHOST, icon = "x")
            }
        }
    }
    if (cell >= 0) TeaSheet({ cell = -1 }) {
        val i = cell
        Text("第 ${i + 1} 格", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(bottom = 10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("畫", { draw = i; cell = -1 }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "brush"); NookButton("放圖片", { target = i; cell = -1; pick() }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "image")
            NookButton("寫一句對話", { write = i; cell = -1 }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "bubble"); if (c.images.getOrElse(i) { "" }.isNotBlank()) NookButton("清掉這格", { put(i, ""); cell = -1 }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "x")
        }
    }
    if (draw >= 0) DoodleDialog(c.images.getOrElse(draw) { "" }, { put(draw, it); draw = -1 }, { draw = -1 }, aspect = cellAspect(c.d("layout"), draw))
    if (write >= 0) TextEditSheet("第 ${write + 1} 格的對話", c.d("c$write"), "寫上去", { write = -1 }, lines = 1) { t -> vm.save(c.with("c$write" to t.trim().take(24))); write = -1 }
    if (name) TextEditSheet("叫什麼名字？", c.title, "收好", { name = false }, lines = 1) { t -> vm.save(c.copy(title = t.trim().take(20))); name = false }
}

// ───────────────────────────── 小說 ─────────────────────────────

/** 小說進度條：以「段」為單位，寫一段火車就往前開一點，每十段到一站。 */
@Composable
private fun NovelTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val list = vm.recs(KitRec.NOVEL).sortedByDescending { it.updatedAt.ifBlank { it.at } }
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    fun fresh() = RecordEntity(TimeUtil.newId("nv"), KitRec.NOVEL, at = TimeUtil.nowIso())
    var ch by rememberSaveable { mutableStateOf("") }; list.firstOrNull { it.id == ch }?.let { n -> ChapterSheet(vm, n) { ch = "" } }
    ScreenList {
        item { tabs() }
        item { AddHeader("寫作中", { edit = fresh() }, "開一篇") }
        if (list.isEmpty()) item { EmptyState("不算字數，只算段。寫一段就前進一點，寫得好不好以後再說。", icon = "feather", starter = "novel", action = { NookButton("開第一篇", { edit = fresh() }, icon = "plus") }) }
        list.forEach { n ->
            item(key = n.id) {
                val done = n.num.toInt(); val goal = n.num2.toInt()
                val today = n.d("d_${TimeUtil.todayKey()}").toIntOrNull() ?: 0
                val st = CreateBook.stations
                LifaCard(padding = androidx.compose.foundation.layout.PaddingValues(10.dp)) {
                    Box { Pic("art:novel_train", Modifier.fillMaxWidth().aspectRatio(1.9f).clip(RoundedCornerShape(24.dp)), edge = 820, alignment = androidx.compose.ui.BiasAlignment(0f, 0.72f)); Text(st[(done / 10).coerceAtMost(st.lastIndex)], style = MaterialTheme.typography.labelLarge, color = Color(0xFF5B4636), modifier = Modifier.padding(12.dp).clip(RoundedCornerShape(50)).background(Color(0xE6FFFDF4)).padding(horizontal = 14.dp, vertical = 5.dp)) }
                    Row(Modifier.padding(start = 6.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(n.title, style = MaterialTheme.typography.titleLarge, color = p.ink); if (n.body.isNotBlank()) Text(n.body, style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                        LifaIcon("edit", "編輯", Modifier.clip(CircleShape).clickable { edit = n }.padding(9.dp), size = 20.dp, tint = p.ink3)
                    }
                    LifaProgressBar(if (goal > 0) done / goal.toFloat() else (done % 10) / 10f, Modifier.padding(horizontal = 6.dp, vertical = 10.dp), color = p.sakura)
                    Text(if (goal > 0) "$done 段，目標 $goal 段" + (if (today > 0) "・今天 $today 段" else "") else "$done 段，再 ${10 - done % 10} 段到「${st[(done / 10 + 1).coerceAtMost(st.lastIndex)]}」" + (if (today > 0) "・今天 $today 段" else ""), style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(horizontal = 6.dp))
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NookButton("寫了一段", {
                            val k = "d_${TimeUtil.todayKey()}"
                            val to = done + 1
                            SoundFx.play(if (to % 10 == 0) Cue.FANFARE else Cue.STAMP)
                            if (to % 10 == 0) LifaMessenger.banner("到「${st[(to / 10).coerceAtMost(st.lastIndex)]}」了", n.title, "flag")
                            vm.act("寫了一段", "train") { save(n.copy(num = to.toDouble(), updatedAt = TimeUtil.nowIso()).with(k to "${today + 1}")); kitDone("novel", 60, "sk_write", 14, "write", n.title) }
                        }, Modifier.weight(1.6f), kind = ButtonKind.LEAF, icon = "feather", big = true)
                        NookButton("章節", { ch = n.id }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "list")
                        NookButton("按多了", { if (done > 0) vm.save(n.copy(num = (done - 1).toDouble()).with("d_${TimeUtil.todayKey()}" to "${(today - 1).coerceAtLeast(0)}")) }, Modifier.weight(1f), kind = ButtonKind.GHOST, enabled = done > 0)
                    }
                }
            }
        }
    }
    edit?.let { n ->
        val new = list.none { it.id == n.id }
        CrudSheet(
            if (new) "開一篇新的" else "編輯這一篇", listOf(FieldSpec.Text("title", "名字", required = true, placeholder = "可以先叫「那個故事」"), FieldSpec.Text("body", "一句話在說什麼", multiline = true), FieldSpec.Number("done", "已經寫了幾段", max = 99999.0), FieldSpec.Number("goal", "想寫到幾段（空著就一站一站來）", max = 99999.0)),
            mapOf("title" to n.title, "body" to n.body, "done" to n.num, "goal" to n.num2), onDismiss = { edit = null }, icon = "feather", isNew = new,
            onSave = { v -> vm.save(n.copy(title = v.str("title").trim(), body = v.str("body").trim(), num = v.num("done"), num2 = v.num("goal"), updatedAt = TimeUtil.nowIso())); null }, onDelete = if (new) null else ({ vm.delete(n) }),
        )
    }
}

// ───────────────────────────── 一年回顧畫冊 ─────────────────────────────

/** 畫冊的第二頁：讀完的書、跑過的團、和霖蘅一起做的事、學會的字、去過的地方 */
@Composable
private fun yearMore(vm: LifaViewModel, year: Int): List<Triple<String, String, List<String>>> {
    val books = vm.rows("books") { it.bookDao().observeAll() }; val camps = vm.recs("trpg_log"); val dates = vm.recs(app.everley.lifaos.data.repository.HerRec.DATE); val said = vm.recs("tulpa_reply"); val words = vm.recs("word_day"); val trips = vm.recs("trip"); val spells = vm.recs("spelllog"); val sealed = app.everley.lifaos.ui.screens.safe.sealedNow(vm)
    fun on(s: String) = TimeUtil.dateOf(s)?.year == year
    return remember(books, camps, dates, said, words, trips, spells, year, sealed) { val o = ArrayList<Triple<String, String, List<String>>>()
        books.filter { it.status == "done" && on(it.updatedAt) }.let { l -> if (l.isNotEmpty()) o += Triple("book", "讀完 ${l.size} 本書", l.take(6).map { "《${it.title}》" }) }
        camps.filter { on(it.at) }.let { l -> if (l.isNotEmpty()) o += Triple("wheel", "跑了 ${l.size} 場團", l.takeLast(4).map { it.title }.filter { it.isNotBlank() }) }
        if (!sealed) { dates.filter { it.state == "done" && on(it.at) }.let { l -> if (l.isNotEmpty()) o += Triple("companion", "和霖蘅赴約 ${l.size} 次", l.groupingBy { it.title }.eachCount().entries.sortedByDescending { it.value }.take(4).map { "${it.key} × ${it.value}" }) }; said.filter { it.tag == "clear" && on(it.at) }.let { l -> if (l.isNotEmpty()) o += Triple("heart", "聽得很清楚的幾次", l.takeLast(4).map { "「${it.body.take(28)}」" }) } }
        words.filter { on(it.at) }.sumOf { it.num }.toInt().let { n -> if (n > 0) o += Triple("feather", "翻過 $n 張單字卡", emptyList()) }
        trips.filter { on(it.at) }.let { l -> if (l.isNotEmpty()) o += Triple("train", "出門 ${l.size} 趟", l.groupingBy { it.title }.eachCount().entries.sortedByDescending { it.value }.take(4).map { it.key }) }
        spells.filter { on(it.at) }.let { l -> if (l.isNotEmpty()) o += Triple("wand", "做過 ${l.size} 次小魔法", l.groupingBy { it.title }.eachCount().entries.sortedByDescending { it.value }.take(3).map { it.key }) }
        o }
}

/** 十二個月各一張：先放加星的，沒有就放最新的；點一下換成那個月的下一張。沒有圖的月份叫休息。 */
@Composable
private fun AlbumTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    val works = vm.rows("rec_artwork") { it.recordDao().observeKind(Rec.ARTWORK) }.filter { it.images.isNotEmpty() }
    val years = (works.mapNotNull { TimeUtil.dateOf(it.at)?.year } + TimeUtil.today().year).distinct().sortedDescending()
    var year by rememberSaveable { mutableIntStateOf(years.first()) }
    var turn by rememberSaveable { mutableStateOf(List(12) { 0 }) }
    var cover by rememberSaveable { mutableStateOf("") }
    var name by remember { mutableStateOf(false) }
    val by = remember(works, year) { (1..12).map { m -> works.filter { w -> TimeUtil.dateOf(w.at)?.let { it.year == year && it.monthValue == m } == true }.sortedWith(compareByDescending<RecordEntity> { it.fav }.thenByDescending { it.at }) } }
    val filled = by.count { it.isNotEmpty() }
    val snapper = rememberSnapper()
    val title = cover.ifBlank { "$year 我畫的" }; val back = rememberSnapper(); val more = yearMore(vm, year)
    ScreenList {
        item { tabs() }
        if (years.size > 1) item { ChoiceChipRow(years.map { ChipOption("$it", "$it 年") }, "$year", { year = it.toInt(); turn = List(12) { 0 } }) }
        item(key = "page") {
            Column(Modifier.fillMaxWidth().snap(snapper).clip(RoundedCornerShape(30.dp)).background(Color(0xFFFFF9EA)).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = Color(0xFF5B4636), modifier = Modifier.clickable { name = true })
                Text("$filled 個月有圖，${12 - filled} 個月在休息", style = MaterialTheme.typography.labelMedium, color = Color(0xFFA3825F), modifier = Modifier.padding(top = 2.dp, bottom = 12.dp))
                for (r in 0..3) Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (c in 0..2) {
                        val m = r * 3 + c
                        val l = by[m]
                        val w = l.getOrNull(if (l.isEmpty()) 0 else turn[m] % l.size)
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color.White).clickable(enabled = l.size > 1) { SoundFx.step(m); turn = turn.toMutableList().also { it[m]++ } }.padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (w != null) Pic(w.images.first(), Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)), edge = 480)
                            else Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(Color(0xFFF3EAD6)), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { LifaIcon("moon", null, size = 24.dp); Text("休息", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA3825F)) } }
                            Text("${m + 1} 月", style = MaterialTheme.typography.labelSmall, color = Color(0xFF8A715B), modifier = Modifier.padding(top = 3.dp))
                        }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("存成圖", { co.launch { snapper.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, title), "image/png", title) } } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "send")
                NookButton("存成 PDF", { co.launch { val l = listOfNotNull(snapper.bitmap(), if (more.isEmpty()) null else back.bitmap()); if (l.isNotEmpty()) ShareOut.send(ctx, pdfOf(ctx, l, "$title.pdf"), "application/pdf", title) } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "scroll")
                NookButton("改名字", { name = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "edit")
            }
        }
        if (more.isNotEmpty()) item(key = "more") { Column(Modifier.fillMaxWidth().snap(back).clip(RoundedCornerShape(30.dp)).background(Color(0xFFFFF9EA)).padding(20.dp)) { Text("這一年還有", style = MaterialTheme.typography.headlineSmall, color = Color(0xFF5B4636)); more.forEach { (ic, n, l) -> Row(Modifier.padding(top = 16.dp)) { LifaIcon(ic, null, size = 28.dp); Column(Modifier.padding(start = 12.dp).weight(1f)) { Text(n, style = MaterialTheme.typography.titleMedium, color = Color(0xFF5B4636)); l.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF8A715B), modifier = Modifier.padding(top = 3.dp)) } } } } } }
        item { Hint(if (works.isEmpty()) "圖放進「作品」之後，會自己排到對的月份。" else "點一格可以換成那個月的下一張；加星的會先放。") }
    }
    if (name) TextEditSheet("畫冊的名字", title, "收好", { name = false }, lines = 1) { cover = it.trim().take(18); name = false }
}
