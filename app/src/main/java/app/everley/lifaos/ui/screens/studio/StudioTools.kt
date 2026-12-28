// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/StudioTools.kt
package app.everley.lifaos.ui.screens.studio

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
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TextEditSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

// ───────────────────────────── 參考板 ─────────────────────────────

private const val BOARD = "refboard"; private const val REF = "refpic"
/** 參考板：圖片隨意擺、放大、翻面、轉灰階看明暗。[at] 存在 data 的 x、y、s、r。 */
@Composable
fun RefBoards(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val boards = vm.recs(BOARD).sortedByDescending { it.at }; val pics = vm.recs(REF); var open by rememberSaveable { mutableStateOf("") }; var name by remember { mutableStateOf<RecordEntity?>(null) }
    boards.firstOrNull { it.id == open }?.let { b -> BoardPage(vm, b, pics.filter { it.refId == b.id }.sortedBy { it.sortOrder }) { open = "" }; return }
    ScreenList {
        item { tabs() }
        item(key = "new") { NookButton("開一塊新的板子", { val b = RecordEntity(TimeUtil.newId("rb"), BOARD, "參考 ${boards.size + 1}", at = TimeUtil.nowIso()); vm.save(b); open = b.id }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "plus") }
        if (boards.isEmpty()) item(key = "none") { EmptyState("把姿勢、光線、布料、顏色的照片釘在同一塊板子上，畫的時候不用一直切相簿。", icon = "pin") }
        boards.chunked(2).forEach { r -> item(key = r.first().id) { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { r.forEach { b -> val l = pics.filter { it.refId == b.id }
            Column(Modifier.weight(1f).quickHold(b.title, listOf(QuickItem("改名字", "edit") { name = b }, QuickItem("丟掉", "trash") { vm.bin(b.title) { l.forEach { delete(it) }; delete(b) } }), common = false).clip(RoundedCornerShape(24.dp)).background(p.surface).clickable { open = b.id; SoundFx.play(Cue.PAGE) }.padding(10.dp)) {
                Box(Modifier.fillMaxWidth().aspectRatio(1.2f).clip(RoundedCornerShape(16.dp)).background(p.mix(p.wood, 0.3f))) { l.take(4).chunked(2).let { rows -> Column { rows.forEach { x -> Row(Modifier.weight(1f)) { x.forEach { Pic(it.images.first(), Modifier.weight(1f).fillMaxHeight(), edge = 220) } } } } }; if (l.isEmpty()) LifaIcon("image", null, Modifier.align(Alignment.Center), size = 32.dp) }
                Text(b.title, style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp)); Hint("${l.size} 張")
            } }; if (r.size == 1) Spacer(Modifier.weight(1f)) } } }
    }
    name?.let { b -> TextEditSheet("板子的名字", b.title, "好", { name = null }, 1) { vm.save(b.copy(title = it.trim().ifBlank { b.title })); name = null } }
}

@Composable
private fun BoardPage(vm: LifaViewModel, b: RecordEntity, l: List<RecordEntity>, onBack: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); val den = LocalDensity.current; androidx.activity.compose.BackHandler { onBack() }
    var gray by rememberSaveable { mutableStateOf(false) }; var sel by rememberSaveable { mutableStateOf("") }; var zoom by remember { mutableFloatStateOf(1f) }; var pan by remember { mutableStateOf(Offset.Zero) }; var size by remember { mutableStateOf(IntSize.Zero) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { u -> co.launch { val got = withContext(Dispatchers.IO) { u.mapNotNull { x -> PicStore.save(ctx, x, 1440)?.let { r -> r to (PicStore.decode(r, 220)?.let { b -> b.height / b.width.toFloat() } ?: 1f) } } }; got.forEachIndexed { i, (r, k) -> val n = l.size + i; vm.save(RecordEntity(TimeUtil.newId("rp"), REF, images = listOf(r), refId = b.id, sortOrder = (l.maxOfOrNull { it.sortOrder } ?: 0) + 1 + i, at = TimeUtil.nowIso(), data = mapOf("x" to "${20 + n % 3 * 110}", "y" to "${20 + n / 3 % 5 * 130}", "s" to "1", "k" to "$k"))) } } }
    val sat = remember(gray) { if (gray) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "回到參考板", onBack, size = 44.dp); Text(b.title, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f).padding(horizontal = 10.dp), maxLines = 1); Chip("看明暗", gray, { gray = !gray }, icon = "moon"); Spacer(Modifier.width(6.dp)); IconCircleButton("plus", "放圖片", { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, size = 44.dp) }
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp).clip(RoundedCornerShape(26.dp)).background(p.mix(p.wood, if (p.isDark) 0.2f else 0.26f)).onSizeChanged { size = it }.pointerInput(Unit) { detectTapGestures { sel = "" } }.pointerInput(Unit) { detectTransformGestures { c, d, z, _ -> val n = (zoom * z).coerceIn(0.4f, 5f); pan = (pan - c) * (n / zoom) + c + d; zoom = n } }) {
            if (l.isEmpty()) EmptyState("點右上角的加號，一次可以放二十張。", Modifier.align(Alignment.Center), icon = "image")
            Box(Modifier.fillMaxSize().graphicsLayer { transformOrigin = TransformOrigin(0f, 0f); scaleX = zoom; scaleY = zoom; translationX = pan.x; translationY = pan.y }) {
                l.forEach { x -> key(x.id) {
                    fun f(k: String, d: Float): Float { return x.d(k).toFloatOrNull() ?: d }
                    var o by remember(x.d("x"), x.d("y")) { mutableStateOf(with(den) { Offset(f("x", 0f).dp.toPx(), f("y", 0f).dp.toPx()) }) }; var s by remember(x.d("s")) { mutableFloatStateOf(f("s", 1f)) }; var r by remember(x.d("r")) { mutableFloatStateOf(f("r", 0f)) }; val on = sel == x.id; val now by rememberUpdatedState(x)
                    fun keep() { with(den) { vm.save(now.with("x" to "${o.x.toDp().value}", "y" to "${o.y.toDp().value}", "s" to "$s", "r" to "$r")) } }
                    val bm = rememberPic(x.images.first(), 820)
                    Box(Modifier.zIndex(if (on) 1f else 0f).graphicsLayer { translationX = o.x; translationY = o.y; scaleX = s * if (x.d("flip") == "1") -1 else 1; scaleY = s; rotationZ = r }.width(140.dp).aspectRatio(1 / f("k", 1f).coerceIn(0.2f, 5f)).clip(RoundedCornerShape(8.dp)).border(if (on) 3.dp else 0.dp, p.star, RoundedCornerShape(8.dp))
                        .pointerInput(x.id) { detectTapGestures(onDoubleTap = { Viewer.show(listOf(x.images.first())) }) { sel = x.id; SoundFx.play(Cue.PICK) } }
                        .pointerInput(x.id) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false); var moved = false; do { val e = awaitPointerEvent(); val d = e.calculatePan(); val z = e.calculateZoom(); val t = e.calculateRotation(); if (d != Offset.Zero || z != 1f || t != 0f) { moved = true; val a = Math.toRadians(r.toDouble()); val dx = d.x * s * if (now.d("flip") == "1") -1 else 1; val dy = d.y * s; o += Offset((dx * kotlin.math.cos(a) - dy * kotlin.math.sin(a)).toFloat(), (dx * kotlin.math.sin(a) + dy * kotlin.math.cos(a)).toFloat()); s = (s * z).coerceIn(0.3f, 6f); r += t; e.changes.forEach { it.consume() } } } while (e.changes.any { it.pressed }); if (moved) { sel = x.id; keep() } } }) { bm?.let { androidx.compose.foundation.Image(it, "參考圖", Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, colorFilter = sat) } }
                } }
            }
        }
        val x = l.firstOrNull { it.id == sel }
        Row(Modifier.fillMaxWidth().sideScroll().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (x == null) { Chip("回到原本大小", false, { zoom = 1f; pan = Offset.Zero }, icon = "search"); if (l.isNotEmpty()) Chip("排整齊", false, { val w = with(den) { size.width.toDp().value }; val n = max(2, (w / 150).toInt()); val ys = FloatArray(n) { 12f }; l.forEach { q -> val c = ys.indices.minBy { ys[it] }; vm.save(q.with("x" to "${12 + c * 150}", "y" to "${ys[c]}", "s" to "1", "r" to "0")); ys[c] += 140 * (q.d("k").toFloatOrNull() ?: 1f) + 12 } }, icon = "grid"); Hint("一根手指搬，兩根手指放大和轉；點兩下看大圖", Modifier.padding(top = 10.dp)) }
            else { Chip("左右翻", x.d("flip") == "1", { vm.save(x.with("flip" to if (x.d("flip") == "1") "" else "1")) }, icon = "refresh"); Chip("放到最上面", false, { vm.save(x.copy(sortOrder = (l.maxOfOrNull { it.sortOrder } ?: 0) + 1)) }, icon = "list"); Chip("取顏色", false, { co.launch { val c = withContext(Dispatchers.IO) { android.graphics.BitmapFactory.decodeFile(PicStore.file(x.images.first()).path)?.let { fiveColors(it) } }; if (c != null) { vm.save(RecordEntity(TimeUtil.newId("pl"), app.everley.lifaos.data.repository.KitRec.PALETTE, b.title, c.mapIndexed { i, h -> "第 ${i + 1} 多的顏色|$h" }.joinToString("\n"), images = x.images, at = TimeUtil.nowIso())); LifaMessenger.banner("五個顏色收進「配色」了", b.title, "palette") } } }, icon = "palette"); Chip("拿掉", false, { vm.delete(x); sel = "" }, icon = "trash") }
        }
    }
}

// ───────────────────────────── 看圖：構圖線、明暗、色覺 ─────────────────────────────

private enum class Guide1(val label: String) { NONE("不放線"), THIRD("三分"), GOLD("黃金比例"), DIAG("對角線"), CROSS("中線"), GRID("方格"), PERSP("一點透視") }
private enum class Eye1(val label: String, val m: FloatArray?) {
    PLAIN("原本", null), GRAY("明暗", null), PROT("紅色弱", floatArrayOf(.152f, 1.053f, -.205f, .115f, .786f, .099f, -.004f, -.048f, 1.052f)), DEUT("綠色弱", floatArrayOf(.367f, .861f, -.228f, .280f, .673f, .047f, -.012f, .043f, .969f)), TRIT("藍色弱", floatArrayOf(1.256f, -.077f, -.179f, -.078f, .931f, .148f, .005f, .691f, .304f));
    fun filter(): ColorFilter? = when { this == GRAY -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }); m != null -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(m[0], m[1], m[2], 0f, 0f, m[3], m[4], m[5], 0f, 0f, m[6], m[7], m[8], 0f, 0f, 0f, 0f, 0f, 1f, 0f))); else -> null }
}

/** 檢查一張圖：放構圖線、左右翻、只看明暗、換一雙眼睛看。 */
@Composable
fun CheckTab(tabs: @Composable () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); var ref by rememberSaveable { mutableStateOf("") }; var g by rememberSaveable { mutableStateOf(Guide1.THIRD) }; var eye by rememberSaveable { mutableStateOf(Eye1.PLAIN) }; var flip by rememberSaveable { mutableStateOf(false) }; var vp by remember { mutableStateOf(Offset(0.5f, 0.4f)) }; var blur by rememberSaveable { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) co.launch { withContext(Dispatchers.IO) { PicStore.save(ctx, u, 1440) }?.let { ref = it } } }; val bm = if (ref.isBlank()) null else rememberPic(ref, 1440)
    ScreenList {
        item { tabs() }
        item(key = "pic") {
            if (bm == null) LifaCard(onClick = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { EmptyState("放一張正在畫的圖。翻過來、只看明暗、放上格線，哪裡歪了很快就看得出來。", icon = "image") }
            else Box(Modifier.fillMaxWidth().aspectRatio((bm.width / bm.height.toFloat()).coerceIn(0.5f, 2f)).clip(RoundedCornerShape(20.dp)).background(p.surface2).pointerInput(g) { if (g == Guide1.PERSP) detectDragGestures { c, _ -> vp = Offset((c.position.x / size.width).coerceIn(-0.2f, 1.2f), (c.position.y / size.height).coerceIn(-0.2f, 1.2f)) } }) {
                androidx.compose.foundation.Image(bm, "正在檢查的圖", Modifier.fillMaxSize().graphicsLayer { scaleX = if (flip) -1f else 1f }.then(if (blur && android.os.Build.VERSION.SDK_INT >= 31) Modifier.blur(9.dp) else Modifier), contentScale = ContentScale.Fit, colorFilter = eye.filter())
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width; val h = size.height; fun ln(a: Offset, b: Offset) { drawLine(Color(0x99000000), a, b, 3.5.dp.toPx() / 2); drawLine(Color(0xFFFFE27A), a, b, 1.2.dp.toPx()) }
                    fun vert(f: Float) { ln(Offset(w * f, 0f), Offset(w * f, h)) }
                    fun hori(f: Float) { ln(Offset(0f, h * f), Offset(w, h * f)) }
                    when (g) { Guide1.THIRD -> listOf(1 / 3f, 2 / 3f).forEach { vert(it); hori(it) }; Guide1.GOLD -> listOf(.382f, .618f).forEach { vert(it); hori(it) }; Guide1.CROSS -> { vert(.5f); hori(.5f) }; Guide1.DIAG -> { ln(Offset.Zero, Offset(w, h)); ln(Offset(w, 0f), Offset(0f, h)); val k = w * w / (w * w + h * h); ln(Offset(w, 0f), Offset(w * k, h * k)); ln(Offset(0f, h), Offset(w * (1 - k), h * (1 - k))) }
                        Guide1.GRID -> { for (i in 1..7) vert(i / 8f); val n = (h / (w / 8)).roundToInt().coerceAtLeast(2); for (i in 1 until n) hori(i / n.toFloat()) }
                        Guide1.PERSP -> { val v = Offset(vp.x * w, vp.y * h); for (i in 0 until 24) { val a = i * Math.PI / 12; ln(v, v + Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat()) * (w + h)) }; ln(Offset(0f, v.y), Offset(w, v.y)) }; else -> Unit }
                }
            }
        }
        if (bm != null) {
            item(key = "g") { ChoiceChipRow(Guide1.entries.map { ChipOption(it.name, it.label) }, g.name, { g = Guide1.valueOf(it) }) }
            if (g == Guide1.PERSP) item(key = "ph") { Hint("在圖上拖，把消失點搬到要的地方。") }
            item(key = "e") { ChoiceChipRow(Eye1.entries.map { ChipOption(it.name, it.label) }, eye.name, { eye = Eye1.valueOf(it) }) }
            item(key = "o") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("左右翻", flip, { flip = !flip; SoundFx.play(Cue.FLIP) }, icon = "refresh"); if (android.os.Build.VERSION.SDK_INT >= 31) Chip("瞇眼看", blur, { blur = !blur }, icon = "eye"); Chip("換一張", false, { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, icon = "image") } }
            item(key = "t") { Hint(when { eye == Eye1.GRAY -> "主角和背景的深淺差得夠不夠？都是灰灰的一片，就把最重要的地方再拉開一點。"; flip -> "翻過來還站得穩，臉就是對的。"; blur -> "瞇著眼也看得出主角在哪裡，構圖就成立了。"; else -> "把眼睛或手放在線交叉的地方，畫面會比較好看，也可以故意不放。" }) }
        }
    }
}

// ───────────────────────────── 換算 ─────────────────────────────

private class Paper1(val name: String, val w: Double, val h: Double)
private val PAPERS = listOf(Paper1("A6 明信片", 105.0, 148.0), Paper1("A5", 148.0, 210.0), Paper1("A4", 210.0, 297.0), Paper1("A3", 297.0, 420.0), Paper1("名片", 90.0, 54.0), Paper1("壓克力立牌", 80.0, 120.0), Paper1("小卡", 55.0, 85.0), Paper1("貼紙", 50.0, 50.0), Paper1("馬克杯", 200.0, 90.0))

private fun lin(v: Float): Double = v.toDouble().let { if (it <= .03928) it / 12.92 else ((it + .055) / 1.055).pow(2.4) }
private fun lum(c: Color): Double { return .2126 * lin(c.red) + .7152 * lin(c.green) + .0722 * lin(c.blue) }
fun contrastOf(a: Color, b: Color): Double { val x = lum(a); val y = lum(b); return (max(x, y) + .05) / (min(x, y) + .05) }
private fun hsl(c: Color): FloatArray { val mx = max(c.red, max(c.green, c.blue)); val mn = min(c.red, min(c.green, c.blue)); val l = (mx + mn) / 2; val d = mx - mn; if (d < 1e-5f) return floatArrayOf(0f, 0f, l); val s = d / (1 - abs(2 * l - 1)); val h = when (mx) { c.red -> ((c.green - c.blue) / d).mod(6f); c.green -> (c.blue - c.red) / d + 2; else -> (c.red - c.green) / d + 4 } * 60; return floatArrayOf(h, s.coerceIn(0f, 1f), l) }
private fun hexOf(c: Color) = "#%02X%02X%02X".format((c.red * 255).roundToInt(), (c.green * 255).roundToInt(), (c.blue * 255).roundToInt())

/** 尺寸換算和配色檢查 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MathTab(vm: LifaViewModel, tabs: @Composable () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val was = remember { FormMemory.get("canvas") }; var i by rememberSaveable { mutableIntStateOf((was["i"] as? Number)?.toInt() ?: 0) }; var dpi by rememberSaveable { mutableIntStateOf((was["dpi"] as? Number)?.toInt() ?: 300) }; var bleed by rememberSaveable { mutableStateOf(was["bleed"] as? Boolean ?: true) }; var turn by rememberSaveable { mutableStateOf(false) }; var cw by rememberSaveable { mutableStateOf("") }; var ch by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(i, dpi, bleed) { FormMemory.put("canvas", mapOf("i" to i, "dpi" to dpi, "bleed" to bleed)) }
    var a by rememberSaveable { mutableStateOf("#5B4636") }; var b by rememberSaveable { mutableStateOf("#FFF3DC") }
    ScreenList {
        item { tabs() }
        item(key = "size") {
            LifaCard {
                Text("印出來要畫多大", style = MaterialTheme.typography.titleMedium, color = p.ink)
                FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { PAPERS.forEachIndexed { k, x -> Chip(x.name, i == k && cw.isBlank(), { i = k; cw = ""; ch = "" }) } }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { TeaField(cw, { cw = it.filter { c -> c.isDigit() || c == '.' }.take(6) }, "寬 mm", Modifier.weight(1f)); Text("×", color = p.ink2); TeaField(ch, { ch = it.filter { c -> c.isDigit() || c == '.' }.take(6) }, "高 mm", Modifier.weight(1f)) }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(150, 300, 350, 600).forEach { d -> Chip("$d dpi", dpi == d, { dpi = d }) } }
                ToggleRow("四邊各留 3 mm 出血", bleed, { bleed = it }, icon = "grid"); ToggleRow("橫過來", turn, { turn = it }, icon = "refresh")
                val w0 = cw.toDoubleOrNull() ?: PAPERS[i].w; val h0 = ch.toDoubleOrNull() ?: PAPERS[i].h; val (w, h) = if (turn) h0 to w0 else w0 to h0; val e = if (bleed) 6 else 0; val px = ((w + e) / 25.4 * dpi).roundToInt(); val py = ((h + e) / 25.4 * dpi).roundToInt()
                Text("$px × $py 像素", style = MaterialTheme.typography.headlineMedium, fontFamily = Fredoka, color = p.ink, modifier = Modifier.padding(top = 10.dp).clickable(onClickLabel = "複製") { ShareOut.copy(ctx, "$px × $py", "畫布大小") })
                Hint(if (px.toLong() * py > 60_000_000) "這個大小會很吃記憶體，圖層少開一點，或先用一半的尺寸打草稿。" else "成品 ${w.toInt()} × ${h.toInt()} mm" + if (bleed) "，重要的東西離邊緣 5 mm 以上" else "")
            }
        }
        item(key = "contrast") {
            LifaCard {
                val ca = hexColor(a); val cb = hexColor(b); val k = contrastOf(ca, cb)
                Text("兩個顏色放在一起", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Box(Modifier.fillMaxWidth().padding(top = 10.dp).height(96.dp).clip(RoundedCornerShape(22.dp)).background(cb), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("看得清楚嗎", style = MaterialTheme.typography.headlineSmall, color = ca); Text("小一點的字也要看得到", style = MaterialTheme.typography.bodySmall, color = ca) } }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { TeaField(a, { a = it.take(7) }, "#字的顏色", Modifier.weight(1f)); IconCircleButton("refresh", "對調", { val t = a; a = b; b = t }, size = 40.dp, background = p.surface2); TeaField(b, { b = it.take(7) }, "#底色", Modifier.weight(1f)) }
                Text("對比 %.1f：".format(k) + when { k >= 7 -> "很清楚"; k >= 4.5 -> "清楚，小字也可以"; k >= 3 -> "大標題可以，小字會吃力"; else -> "太接近了，字會看不見" }, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.padding(top = 10.dp))
            }
        }
        item(key = "wheel") {
            LifaCard {
                Text("從一個顏色長出一組", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("用上面的第一個顏色當主角，點一組就收進配色")
                val x = hsl(hexColor(a)); fun c(dh: Float, s: Float = 1f, l: Float = 0f): Color { return Color.hsl((x[0] + dh).mod(360f), (x[1] * s).coerceIn(0.08f, 1f), (x[2] + l).coerceIn(0.12f, 0.94f)) }
                listOf("鄰居" to listOf(c(-40f), c(-20f), c(0f), c(20f), c(40f)), "對面" to listOf(c(0f), c(0f, .6f, .22f), c(0f, .5f, -.18f), c(180f), c(180f, .6f, .2f)), "三角" to listOf(c(0f), c(120f), c(240f), c(120f, .5f, .25f), c(240f, .5f, .25f)), "分岔" to listOf(c(0f), c(150f), c(210f), c(0f, .4f, .3f), c(180f, .3f, -.2f)), "同一色" to listOf(c(0f, 1f, -.25f), c(0f, 1f, -.12f), c(0f), c(0f, .8f, .16f), c(0f, .6f, .3f))).forEach { (n, l) -> Row(Modifier.fillMaxWidth().padding(top = 9.dp).clickable(onClickLabel = "收進配色") { vm.save(RecordEntity(TimeUtil.newId("pl"), app.everley.lifaos.data.repository.KitRec.PALETTE, "$n・${hexOf(l[0])}", l.joinToString("\n") { "$n|${hexOf(it)}" }, at = TimeUtil.nowIso())); LifaMessenger.banner("收進「配色」了", n, "palette") }, verticalAlignment = Alignment.CenterVertically) { Text(n, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.width(54.dp)); Row(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(14.dp))) { l.forEach { Box(Modifier.weight(1f).fillMaxHeight().background(it)) } } } }
            }
        }
    }
}
