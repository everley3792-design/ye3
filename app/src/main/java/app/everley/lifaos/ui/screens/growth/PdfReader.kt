// File: app/src/main/java/app/everley/lifaos/ui/screens/growth/PdfReader.kt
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
import app.everley.lifaos.ui.i18n.contentDescription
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
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.data.repository.bookPage
import app.everley.lifaos.ink.Docs
import app.everley.lifaos.reader.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.notes.NoteRec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** PDF：一頁一頁往下，兩根手指放大；放大之後會用更高的解析度重畫。 */
@Composable
fun PdfScreen(scope: AppScope, b: BookEntity, x: RecordEntity, onClose: () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val ref = x.d("file"); var n by remember { mutableIntStateOf(-1) }; var ratios by remember { mutableStateOf<List<Float>>(emptyList()) }; var bar by remember { mutableStateOf(true) }; var night by rememberSaveable { mutableStateOf(x.d("night") == "1") }; var crop by rememberSaveable { mutableStateOf(x.d("crop") == "1") }; var ink by rememberSaveable { mutableStateOf("") }; val boxes = remember { mutableStateMapOf<Int, FloatArray>() }; val co = rememberCoroutineScope()
    LaunchedEffect(ref) { withContext(Dispatchers.IO) { val c = Docs.pages(ref); ratios = List(c) { Docs.ratio(ref, it) }; n = c } }
    val ls = rememberLazyListState(ShelfPos.page(x)); var zoom by remember { mutableFloatStateOf(x.d("zoom").toFloatOrNull() ?: 1f) }; var pan by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(ls.firstVisibleItemIndex, n) { if (n > 0) { delay(600); val i = ls.firstVisibleItemIndex + 1; vm.exec { bookPage(b.id, i, n); database.recordDao().getById("bx_${b.id}")?.let { database.recordDao().upsert(it.with("pos" to "${i - 1}")) } } } }
    LaunchedEffect(zoom, night, crop) { delay(900); vm.exec { database.recordDao().getById("bx_${b.id}")?.let { database.recordDao().upsert(it.with("zoom" to "%.2f".format(java.util.Locale.US, zoom), "night" to if (night) "1" else "", "crop" to if (crop) "1" else "")) } } }
    val hls = vm.recs(MARK).filter { it.refId == b.id && it.tag == "pdfhl" }
    val marks = vm.recs(MARK).filter { it.refId == b.id && it.tag == "bm" }
    Dialog({ onClose() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { BarsTone(!bar && night); HoldPopups()
        Box(Modifier.fillMaxSize().background(Color(0xFF3A3742))) {
            if (n == 0) Text("這個檔案打不開，可能有密碼，或已經不在這支手機上了。", color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center).padding(30.dp))
            LazyColumn(Modifier.fillMaxSize().pointerInput(ink) { if (ink.isNotBlank()) return@pointerInput; awaitEachGesture { awaitFirstDown(requireUnconsumed = false); do { val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial); if (e.changes.count { it.pressed } >= 2) { zoom = (zoom * e.calculateZoom()).coerceIn(1f, 5f); val m = size.width * (zoom - 1) / 2; pan = (pan + e.calculatePan().x).coerceIn(-m, m); e.changes.forEach { it.consume() } } else if (zoom > 1.02f) { val m = size.width * (zoom - 1) / 2; pan = (pan + e.calculatePan().x).coerceIn(-m, m) } } while (e.changes.any { it.pressed }) } }.pointerInput(ink) { if (ink.isNotBlank()) return@pointerInput; detectTapGestures(onDoubleTap = { if (zoom > 1.1f) { zoom = 1f; pan = 0f } else zoom = 2.2f }) { bar = !bar } }.graphicsLayer { translationX = pan }, state = ls, userScrollEnabled = ink.isBlank(), contentPadding = PaddingValues(vertical = 90.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(n.coerceAtLeast(0)) { i -> val hi = zoom > 1.4f; BoxWithConstraints(Modifier.fillMaxWidth()) { val w = maxWidth; var bm by remember(i) { mutableStateOf<Bitmap?>(Docs.cached(ref, i, 1100)) }; LaunchedEffect(i, hi) { bm = withContext(Dispatchers.IO) { Docs.page(ref, i, if (hi) 2400 else 1100) } ?: bm; if (crop && i !in boxes) bm?.let { m -> boxes[i] = withContext(Dispatchers.Default) { edges(m) } } }
                    LaunchedEffect(crop, bm) { if (crop && i !in boxes) bm?.let { m -> boxes[i] = withContext(Dispatchers.Default) { edges(m) } } }
                    val c = if (crop) boxes[i] ?: WHOLE else WHOLE; val ratio = ratios.getOrElse(i) { 1.414f } * (c[3] - c[1]) / (c[2] - c[0]); var from by remember { mutableStateOf<Offset?>(null) }; var to by remember { mutableStateOf(Offset.Zero) }
                    Canvas(Modifier.requiredSize(w * zoom, w * zoom * ratio).align(Alignment.Center).background(if (night) Color(0xFF1B1A20) else Color.White).semantics { contentDescription = "第 ${i + 1} 頁" }.pointerInput(ink, c) {
                        if (ink.isBlank()) return@pointerInput
                        fun un(o: Offset) = Offset(c[0] + o.x / size.width * (c[2] - c[0]), c[1] + o.y / size.height * (c[3] - c[1]))
                        if (ink == "off") detectTapGestures { o -> val q = un(o); hls.lastOrNull { it.d("p") == "$i" && q.x in it.d("x0").toFloat() - 0.01f..it.d("x1").toFloat() + 0.01f && q.y in it.d("y0").toFloat() - 0.01f..it.d("y1").toFloat() + 0.01f }?.let { vm.delete(it); SoundFx.play(Cue.BROOM) } }
                        else detectDragGestures(onDragStart = { from = it; to = it; SoundFx.play(Cue.PENCIL, gain = 0.6f) }, onDragCancel = { from = null }, onDragEnd = { val s0 = from; from = null; if (s0 != null) { val a = un(s0); val z = un(to); val thin = kotlin.math.abs(z.y - a.y) < 0.014f; val y0 = if (thin) (a.y + z.y) / 2 - 0.009f else minOf(a.y, z.y); val y1 = if (thin) (a.y + z.y) / 2 + 0.009f else maxOf(a.y, z.y); if (kotlin.math.abs(z.x - a.x) > 0.01f) vm.save(RecordEntity(TimeUtil.newId("bm"), MARK, "第 ${i + 1} 頁的畫線", refId = b.id, tag = "pdfhl", at = TimeUtil.nowIso(), data = mapOf("p" to "$i", "x0" to "${minOf(a.x, z.x)}", "x1" to "${maxOf(a.x, z.x)}", "y0" to "$y0", "y1" to "$y1", "color" to ink))) } }) { ch, _ -> ch.consume(); to = ch.position }
                    }) {
                        bm?.let { m -> drawImage(m.asImageBitmap(), IntOffset((c[0] * m.width).toInt(), (c[1] * m.height).toInt()), IntSize(((c[2] - c[0]) * m.width).toInt().coerceAtLeast(1), ((c[3] - c[1]) * m.height).toInt().coerceAtLeast(1)), dstSize = IntSize(size.width.toInt(), size.height.toInt()), colorFilter = if (night) ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(-0.85f, 0f, 0f, 0f, 235f, 0f, -0.85f, 0f, 0f, 232f, 0f, 0f, -0.85f, 0f, 225f, 0f, 0f, 0f, 1f, 0f))) else null) }
                        fun pt(px: Float, py: Float) = Offset((px - c[0]) / (c[2] - c[0]) * size.width, (py - c[1]) / (c[3] - c[1]) * size.height)
                        hls.forEach { h -> if (h.d("p") == "$i") { val a = pt(h.d("x0").toFloat(), h.d("y0").toFloat()); val z = pt(h.d("x1").toFloat(), h.d("y1").toFloat()); drawRoundRect(hexColor(h.d("color").ifBlank { "#FFE27A" }), a, Size(z.x - a.x, z.y - a.y), CornerRadius(6f), alpha = 0.55f, blendMode = if (night) BlendMode.Screen else BlendMode.Multiply) } }
                        from?.let { a -> val hh = if (kotlin.math.abs(to.y - a.y) < size.height * 0.014f) size.height * 0.018f else kotlin.math.abs(to.y - a.y); drawRoundRect(hexColor(ink), Offset(minOf(a.x, to.x), if (kotlin.math.abs(to.y - a.y) < size.height * 0.014f) (a.y + to.y) / 2 - hh / 2 else minOf(a.y, to.y)), Size(kotlin.math.abs(to.x - a.x), hh), CornerRadius(6f), alpha = 0.5f) }
                    } } }
            }
            if (ink.isNotBlank()) Row(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).clip(CircleShape).background(p.surface).padding(horizontal = 14.dp, vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { listOf("#FFE27A", "#FFB9C9", "#A9E3B4", "#A9D6F5").forEach { c -> Box(Modifier.size(38.dp).clip(CircleShape).background(hexColor(c)).border(if (ink == c) 3.dp else 0.dp, p.ink, CircleShape).clickable(onClickLabel = "換顏色") { ink = c; SoundFx.play(Cue.PICK) }) }; Chip("點一下擦掉", ink == "off", { ink = if (ink == "off") "#FFE27A" else "off" }, icon = "broom"); IconCircleButton("check", "畫好了", { ink = "" }, size = 44.dp, background = p.leaf) }
            androidx.compose.animation.AnimatedVisibility(bar, Modifier.align(Alignment.TopCenter), enter = slideInVertically { -it }, exit = slideOutVertically { -it }) { Row(Modifier.fillMaxWidth().background(p.surface).statusBarsPadding().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { IconCircleButton("back", "回到書架", onClose, size = 44.dp); Column(Modifier.weight(1f)) { Text(b.title, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("${ls.firstVisibleItemIndex + 1} / ${n.coerceAtLeast(1)} 頁", style = MaterialTheme.typography.labelSmall, color = p.ink2) }; IconCircleButton("quote", "畫線", { ink = "#FFE27A"; bar = false }, size = 44.dp, background = p.surface2); IconCircleButton("scale", "裁掉白邊", { crop = !crop; SoundFx.play(Cue.CUT) }, size = 44.dp, background = if (crop) p.star else p.surface2); IconCircleButton("moon", "夜間", { night = !night }, size = 44.dp, background = if (night) p.star else p.surface2); val i = ls.firstVisibleItemIndex; val bk = marks.firstOrNull { it.d("a") == "$i" }; IconCircleButton("pin", "書籤", { if (bk != null) vm.delete(bk) else vm.save(RecordEntity(TimeUtil.newId("bm"), MARK, "第 ${i + 1} 頁", refId = b.id, tag = "bm", at = TimeUtil.nowIso(), data = mapOf("ch" to "0", "a" to "$i"))); SoundFx.play(Cue.STAMP) }, size = 44.dp, background = if (bk != null) p.star else p.surface2)
                IconCircleButton("edit", "在上面寫字", { val id = "nb_${b.id}"; vm.exec { if (database.recordDao().getById(id) == null) { save(RecordEntity(id, NoteRec.BOOK, b.title, at = TimeUtil.nowIso(), data = mapOf("color" to "#7FB3E6", "pdf" to ref))); ratios.take(400).forEachIndexed { k, r -> database.recordDao().upsert(RecordEntity("${id}_$k", NoteRec.PAGE, refId = id, tag = "BLANK", sortOrder = k, at = TimeUtil.nowIso(), data = mapOf("h" to "${r * 1000}", "pdf" to ref, "pdfi" to "$k"))) } } }; onClose(); scope.open("notes/b/$id") }, size = 44.dp, background = p.surface2) } }
            androidx.compose.animation.AnimatedVisibility(bar && n > 1, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it }, exit = slideOutVertically { it }) { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)).background(p.surface).navigationBarsPadding().padding(16.dp)) { var c by remember(ls.firstVisibleItemIndex) { mutableFloatStateOf(ls.firstVisibleItemIndex.toFloat()) }; RoundSlider(c, { c = it }, 0f..(n - 1).coerceAtLeast(1).toFloat(), p.star, "第幾頁", step = 1f) { co.launch { ls.scrollToItem(c.toInt()) } }; if (marks.isNotEmpty()) Row(Modifier.padding(top = 8.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { marks.sortedBy { it.d("a").toIntOrNull() ?: 0 }.forEach { m -> Chip(m.title, false, { co.launch { ls.scrollToItem(m.d("a").toIntOrNull() ?: 0) } }, icon = "pin") } } } }
        }
    }
}
private val WHOLE = floatArrayOf(0f, 0f, 1f, 1f)
/** 找出有字的範圍：四邊白白的地方切掉，留一點點邊 */
private fun edges(b: Bitmap): FloatArray { val w = b.width; val h = b.height; val st = (w / 160).coerceAtLeast(1); var x0 = w; var x1 = 0; var y0 = h; var y1 = 0; val row = IntArray(w); var y = 0
    while (y < h) { b.getPixels(row, 0, w, 0, y, w, 1); var n = 0; var x = 0; while (x < w) { val c = row[x]; if ((c shr 16 and 255) + (c shr 8 and 255) + (c and 255) < 640 && (c ushr 24) > 40) { n++; if (x < x0) x0 = x; if (x > x1) x1 = x }; x += st }; if (n > 0) { if (y < y0) y0 = y; y1 = y }; y += st }
    if (x1 - x0 < w * 0.3f || y1 - y0 < h * 0.2f) return WHOLE; val m = 0.025f; return floatArrayOf((x0 / w.toFloat() - m).coerceAtLeast(0f), (y0 / h.toFloat() - m).coerceAtLeast(0f), (x1 / w.toFloat() + m).coerceAtMost(1f), (y1 / h.toFloat() + m).coerceAtMost(1f)) }
internal object ShelfPos { fun page(x: RecordEntity) = x.d("pos").substringBefore(":").toIntOrNull() ?: 0 }

/** 把 EPUB、PDF、TXT 收上書架：書名、作者、封面都自己讀出來 */
@Composable
internal fun rememberImport(vm: LifaViewModel, onDone: (String) -> Unit): () -> Unit {
    val ctx = LocalContext.current; val co = rememberCoroutineScope(); val done by rememberUpdatedState(onDone)
    val l = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { us -> if (us.isNotEmpty()) co.launch { LifaMessenger.banner("正在把書放上書架……", "書架", "book"); val got = withContext(Dispatchers.IO) { us.map { BookIn.take(ctx, vm.repo.database, it) } }.let { r -> r.firstOrNull { it.why.isNotBlank() }?.let { LifaMessenger.banner(it.why, "書架", "book") }; r.filter { it.id.isNotBlank() }.map { it.id } }; if (got.isNotEmpty()) { SoundFx.play(Cue.STAMP); LifaMessenger.banner("${got.size} 本上架了", "書架", "book"); if (got.size == 1) done(got[0]) } } }
    return { l.launch(arrayOf("application/epub+zip", "application/pdf", "text/plain", "application/octet-stream")) }
}
