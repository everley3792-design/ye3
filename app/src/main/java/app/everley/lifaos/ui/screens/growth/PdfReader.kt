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
import app.everley.lifaos.ink.PdfWords
import app.everley.lifaos.reader.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.notes.NoteRec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** PDF：一頁一頁往下，兩根手指放大；放大之後會用更高的解析度重畫。 */
@Composable
fun PdfScreen(scope: AppScope, b: BookEntity, x: RecordEntity, onClose: () -> Unit) {
    val vctx = LocalContext.current; val vm = scope.vm; val p = LifaTheme.colors; val ref = x.d("file"); var n by remember { mutableIntStateOf(-1) }; var ratios by remember { mutableStateOf<List<Float>>(emptyList()) }; var bar by remember { mutableStateOf(true) }; var night by rememberSaveable { mutableStateOf(x.d("night") == "1") }; var crop by rememberSaveable { mutableStateOf(x.d("crop") == "1") }; var ink by rememberSaveable { mutableStateOf("") }; val boxes = remember { mutableStateMapOf<Int, FloatArray>() }; val co = rememberCoroutineScope()
    LaunchedEffect(ref) { withContext(Dispatchers.IO) { val c = Docs.pages(ref); ratios = List(c) { Docs.ratio(ref, it) }; n = c } }
    val ls = rememberLazyListState(ShelfPos.page(x)); var zoom by remember { mutableFloatStateOf(x.d("zoom").toFloatOrNull() ?: 1f) }; var pan by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(ls.firstVisibleItemIndex, n) { if (n > 0) { delay(600); val i = ls.firstVisibleItemIndex + 1; vm.exec { bookPage(b.id, i, n); database.recordDao().getById("bx_${b.id}")?.let { database.recordDao().upsert(it.with("pos" to "${i - 1}")) } } } }
    LaunchedEffect(zoom, night, crop) { delay(900); vm.exec { database.recordDao().getById("bx_${b.id}")?.let { database.recordDao().upsert(it.with("zoom" to "%.2f".format(java.util.Locale.US, zoom), "night" to if (night) "1" else "", "crop" to if (crop) "1" else "")) } } }
    val hls = vm.recs(MARK).filter { it.refId == b.id && it.tag == "pdfhl" }
    val marks = vm.recs(MARK).filter { it.refId == b.id && it.tag == "bm" }
    // 漫畫：右翻左或左翻右，還可以一格一格看
    var comic by rememberSaveable { mutableStateOf(x.d("comic").ifBlank { if (Docs.comic(ref)) "rtl" else "" }) }; var pick by remember { mutableStateOf<Triple<Int, PdfWords.Sel, Boolean>?>(null) }; var zh by remember { mutableStateOf("") }
    LaunchedEffect(comic) { vm.exec { database.recordDao().getById("bx_${b.id}")?.let { if (it.d("comic") != comic) database.recordDao().upsert(it.with("comic" to comic)) } } }; DisposableEffect(ref) { onDispose { PdfWords.close() } }
    Dialog({ onClose() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { BarsTone(!bar && night); HoldPopups()
        Box(Modifier.fillMaxSize().background(Color(0xFF3A3742))) {
            if (n == 0) Text("這個檔案打不開，可能有密碼，或已經不在這支手機上了。", color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center).padding(30.dp))
            if (comic in setOf("rtl", "ltr") && n > 0) ComicPages(ref, n, ls.firstVisibleItemIndex, comic == "rtl", night, { i -> co.launch { ls.scrollToItem(i) } }) { bar = !bar }
            else LazyColumn(Modifier.fillMaxSize().pointerInput(ink) { if (ink.isNotBlank()) return@pointerInput; awaitEachGesture { awaitFirstDown(requireUnconsumed = false); do { val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial); if (e.changes.count { it.pressed } >= 2) { zoom = (zoom * e.calculateZoom()).coerceIn(1f, 5f); val m = size.width * (zoom - 1) / 2; pan = (pan + e.calculatePan().x).coerceIn(-m, m); e.changes.forEach { it.consume() } } else if (zoom > 1.02f) { val m = size.width * (zoom - 1) / 2; pan = (pan + e.calculatePan().x).coerceIn(-m, m) } } while (e.changes.any { it.pressed }) } }.pointerInput(ink) { if (ink.isNotBlank()) return@pointerInput; detectTapGestures(onDoubleTap = { if (zoom > 1.1f) { zoom = 1f; pan = 0f } else zoom = 2.2f }) { bar = !bar } }.graphicsLayer { translationX = pan }, state = ls, userScrollEnabled = ink.isBlank(), contentPadding = PaddingValues(vertical = 90.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(n.coerceAtLeast(0)) { i -> val hi = zoom > 1.4f; BoxWithConstraints(Modifier.fillMaxWidth()) { val w = maxWidth; var bm by remember(i) { mutableStateOf<Bitmap?>(Docs.cached(ref, i, 1100)) }; LaunchedEffect(i, hi) { bm = withContext(Dispatchers.IO) { Docs.page(ref, i, if (hi) 2400 else 1100) } ?: bm; if (crop && i !in boxes) bm?.let { m -> boxes[i] = withContext(Dispatchers.Default) { edges(m) } } }
                    LaunchedEffect(crop, bm) { if (crop && i !in boxes) bm?.let { m -> boxes[i] = withContext(Dispatchers.Default) { edges(m) } } }
                    val c = if (crop) boxes[i] ?: WHOLE else WHOLE; val ratio = ratios.getOrElse(i) { 1.414f } * (c[3] - c[1]) / (c[2] - c[0]); var from by remember { mutableStateOf<Offset?>(null) }; var to by remember { mutableStateOf(Offset.Zero) }
                    Canvas(Modifier.requiredSize(w * zoom, w * zoom * ratio).align(Alignment.Center).background(if (night) Color(0xFF1B1A20) else Color.White).semantics { contentDescription = "第 ${i + 1} 頁" }.pointerInput(ink, c, i) {
                        if (ink.isNotBlank() || !PdfWords.able) return@pointerInput
                        // 按住選一個字，拖就多選
                        fun un(o: Offset) = Offset(c[0] + o.x / size.width * (c[2] - c[0]), c[1] + o.y / size.height * (c[3] - c[1]))
                        var a = Offset.Zero; var last = Offset.Zero; var far = false
                        detectDragGesturesAfterLongPress(onDragStart = { o -> a = o; last = o; far = false; val u = un(o); co.launch { val s = withContext(Dispatchers.IO) { PdfWords.select(ref, i, u.x, u.y, u.x, u.y) }; if (s != null) { app.everley.lifaos.audio.Haptics.stamp(vctx); zh = ""; pick = Triple(i, s, false) } } }, onDragEnd = { val s = pick; if (s != null && s.first == i) { val t = s.second.text.trim('.', ',', '"', '“', '”', '!', '?', ';', ':', '(', ')'); if (!far && WordLook.askable(t)) { co.launch { val full = withContext(Dispatchers.IO) { PdfWords.text(ref, i) }; val at = Regex("\\b" + Regex.escape(t) + "\\b").find(full); WordLook.open(t, at?.let { WordLook.sentence(full, it.range) }.orEmpty().take(260), "《${b.title}》"); pick = null } } else pick = Triple(i, s.second, true) } }, onDragCancel = {}) { ch, _ -> ch.consume(); if ((ch.position - a).getDistance() > 24.dp.toPx()) far = true; if (far && (ch.position - last).getDistance() > 8.dp.toPx()) { last = ch.position; val u = un(a); val v = un(last); co.launch { withContext(Dispatchers.IO) { PdfWords.select(ref, i, u.x, u.y, v.x, v.y) }?.let { pick = Triple(i, it, false) } } } }
                    }.pointerInput(ink, c) {
                        if (ink.isBlank()) return@pointerInput
                        fun un(o: Offset) = Offset(c[0] + o.x / size.width * (c[2] - c[0]), c[1] + o.y / size.height * (c[3] - c[1]))
                        if (ink == "off") detectTapGestures { o -> val q = un(o); hls.lastOrNull { it.d("p") == "$i" && q.x in it.d("x0").toFloat() - 0.01f..it.d("x1").toFloat() + 0.01f && q.y in it.d("y0").toFloat() - 0.01f..it.d("y1").toFloat() + 0.01f }?.let { vm.delete(it); SoundFx.play(Cue.BROOM) } }
                        else detectDragGestures(onDragStart = { from = it; to = it; SoundFx.play(Cue.PENCIL, gain = 0.6f) }, onDragCancel = { from = null }, onDragEnd = { val s0 = from; from = null; if (s0 != null) { val a = un(s0); val z = un(to); val thin = kotlin.math.abs(z.y - a.y) < 0.014f; val y0 = if (thin) (a.y + z.y) / 2 - 0.009f else minOf(a.y, z.y); val y1 = if (thin) (a.y + z.y) / 2 + 0.009f else maxOf(a.y, z.y); if (kotlin.math.abs(z.x - a.x) > 0.01f) vm.save(RecordEntity(TimeUtil.newId("bm"), MARK, "第 ${i + 1} 頁的畫線", refId = b.id, tag = "pdfhl", at = TimeUtil.nowIso(), data = mapOf("p" to "$i", "x0" to "${minOf(a.x, z.x)}", "x1" to "${maxOf(a.x, z.x)}", "y0" to "$y0", "y1" to "$y1", "color" to ink))) } }) { ch, _ -> ch.consume(); to = ch.position }
                    }) {
                        bm?.let { m -> drawImage(m.asImageBitmap(), IntOffset((c[0] * m.width).toInt(), (c[1] * m.height).toInt()), IntSize(((c[2] - c[0]) * m.width).toInt().coerceAtLeast(1), ((c[3] - c[1]) * m.height).toInt().coerceAtLeast(1)), dstSize = IntSize(size.width.toInt(), size.height.toInt()), colorFilter = if (night) ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(-0.85f, 0f, 0f, 0f, 235f, 0f, -0.85f, 0f, 0f, 232f, 0f, 0f, -0.85f, 0f, 225f, 0f, 0f, 0f, 1f, 0f))) else null) }
                        fun pt(px: Float, py: Float) = Offset((px - c[0]) / (c[2] - c[0]) * size.width, (py - c[1]) / (c[3] - c[1]) * size.height)
                        hls.forEach { h -> if (h.d("p") == "$i") { val a = pt(h.d("x0").toFloat(), h.d("y0").toFloat()); val z = pt(h.d("x1").toFloat(), h.d("y1").toFloat()); drawRoundRect(hexColor(h.d("color").ifBlank { "#FFE27A" }), a, Size(z.x - a.x, z.y - a.y), CornerRadius(6f), alpha = 0.55f, blendMode = if (night) BlendMode.Screen else BlendMode.Multiply) } }
                        pick?.takeIf { it.first == i }?.second?.boxes?.forEach { q -> val a = pt(q.left, q.top); val z = pt(q.right, q.bottom); drawRoundRect(p.indigo, a, Size(z.x - a.x, z.y - a.y), CornerRadius(5f), alpha = 0.32f) }
                        from?.let { a -> val hh = if (kotlin.math.abs(to.y - a.y) < size.height * 0.014f) size.height * 0.018f else kotlin.math.abs(to.y - a.y); drawRoundRect(hexColor(ink), Offset(minOf(a.x, to.x), if (kotlin.math.abs(to.y - a.y) < size.height * 0.014f) (a.y + to.y) / 2 - hh / 2 else minOf(a.y, to.y)), Size(kotlin.math.abs(to.x - a.x), hh), CornerRadius(6f), alpha = 0.5f) }
                    } } }
            }
            pick?.takeIf { it.third }?.let { (i, s, _) -> Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(12.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.surface).pointerInput(Unit) { detectTapGestures { } }.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Text(s.text, style = MaterialTheme.typography.bodyMedium, color = p.ink, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)); IconCircleButton("x", "收起來", { pick = null }, size = 36.dp, background = p.surface2) }; if (zh.isNotBlank()) Text(zh, style = MaterialTheme.typography.titleMedium, color = p.ink)
                Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { if (WordLook.askable(s.text)) Chip("字典", true, { WordLook.open(s.text, "", "《${b.title}》"); pick = null }, icon = "search") else if (WordLook.english(s.text)) Chip("翻成中文", true, { zh = "翻譯中……"; co.launch { zh = app.everley.lifaos.net.Dict.zh(s.text).ifBlank { "現在翻不了，等有網路再試一次" } } }, icon = "globe"); listOf("#FFE27A", "#FFB9C9", "#A9E3B4", "#A9D6F5").forEach { c -> Box(Modifier.size(36.dp).clip(CircleShape).background(hexColor(c)).clickable(onClickLabel = "畫線") { s.boxes.forEach { q -> vm.save(RecordEntity(TimeUtil.newId("bm"), MARK, s.text.take(400), refId = b.id, tag = "pdfhl", at = TimeUtil.nowIso(), data = mapOf("p" to "$i", "x0" to "${q.left}", "x1" to "${q.right}", "y0" to "${q.top}", "y1" to "${q.bottom}", "color" to c))) }; SoundFx.play(Cue.PENCIL); pick = null }) }; Chip("抄下來", false, { vm.save(RecordEntity(TimeUtil.newId("qt"), app.everley.lifaos.data.local.entity.Rec.QUOTE, s.text, refId = b.id, at = TimeUtil.nowIso(), data = mapOf("page" to "${i + 1}")), "抄好了"); pick = null }, icon = "quote"); Chip("複製", false, { ShareOut.copy(vctx, s.text); pick = null }, icon = "copy"); Chip("唸", false, { app.everley.lifaos.audio.Speak.read(vctx, listOf(s.text), 0.95f, onFail = {}) {} }, icon = "sound") } } }
            if (ink.isNotBlank()) Row(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).clip(CircleShape).background(p.surface).padding(horizontal = 14.dp, vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { listOf("#FFE27A", "#FFB9C9", "#A9E3B4", "#A9D6F5").forEach { c -> Box(Modifier.size(38.dp).clip(CircleShape).background(hexColor(c)).border(if (ink == c) 3.dp else 0.dp, p.ink, CircleShape).clickable(onClickLabel = "換顏色") { ink = c; SoundFx.play(Cue.PICK) }) }; Chip("點一下擦掉", ink == "off", { ink = if (ink == "off") "#FFE27A" else "off" }, icon = "broom"); IconCircleButton("check", "畫好了", { ink = "" }, size = 44.dp, background = p.leaf) }
            androidx.compose.animation.AnimatedVisibility(bar, Modifier.align(Alignment.TopCenter), enter = slideInVertically { -it }, exit = slideOutVertically { -it }) { Column(Modifier.fillMaxWidth().background(p.surface).statusBarsPadding().padding(10.dp)) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { IconCircleButton("back", "回到書架", onClose, size = 44.dp); Column(Modifier.weight(1f)) { Text(b.title, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("${ls.firstVisibleItemIndex + 1} / ${n.coerceAtLeast(1)} 頁", style = MaterialTheme.typography.labelSmall, color = p.ink2) } }; Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) { if (comic !in setOf("rtl", "ltr")) IconCircleButton("quote", "畫線", { ink = "#FFE27A"; bar = false }, size = 44.dp, background = p.surface2); if (comic !in setOf("rtl", "ltr")) IconCircleButton("scale", "裁掉白邊", { crop = !crop; SoundFx.play(Cue.CUT) }, size = 44.dp, background = if (crop) p.star else p.surface2); IconCircleButton("comic", "漫畫模式", { comic = when (comic) { "rtl" -> "ltr"; "ltr" -> "off"; else -> "rtl" }; LifaMessenger.banner(when (comic) { "rtl" -> "漫畫模式：從右翻到左。連點兩下，一格一格看"; "ltr" -> "漫畫模式：從左翻到右"; else -> "回到往下捲" }, b.title, "comic"); SoundFx.play(Cue.PAGE) }, size = 44.dp, background = if (comic in setOf("rtl", "ltr")) p.star else p.surface2); IconCircleButton("moon", "夜間", { night = !night }, size = 44.dp, background = if (night) p.star else p.surface2); val i = ls.firstVisibleItemIndex; val bk = marks.firstOrNull { it.d("a") == "$i" }; IconCircleButton("pin", "書籤", { if (bk != null) vm.delete(bk) else vm.save(RecordEntity(TimeUtil.newId("bm"), MARK, "第 ${i + 1} 頁", refId = b.id, tag = "bm", at = TimeUtil.nowIso(), data = mapOf("ch" to "0", "a" to "$i"))); SoundFx.play(Cue.STAMP) }, size = 44.dp, background = if (bk != null) p.star else p.surface2)
                IconCircleButton("edit", "在上面寫字", { val id = "nb_${b.id}"; vm.exec { if (database.recordDao().getById(id) == null) { save(RecordEntity(id, NoteRec.BOOK, b.title, at = TimeUtil.nowIso(), data = mapOf("color" to "#7FB3E6", "pdf" to ref))); ratios.take(400).forEachIndexed { k, r -> database.recordDao().upsert(RecordEntity("${id}_$k", NoteRec.PAGE, refId = id, tag = "BLANK", sortOrder = k, at = TimeUtil.nowIso(), data = mapOf("h" to "${r * 1000}", "pdf" to ref, "pdfi" to "$k"))) } } }; onClose(); scope.open("notes/b/$id") }, size = 44.dp, background = p.surface2) } } }
            androidx.compose.animation.AnimatedVisibility(bar && n > 1, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it }, exit = slideOutVertically { it }) { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)).background(p.surface).navigationBarsPadding().padding(16.dp)) { var c by remember(ls.firstVisibleItemIndex) { mutableFloatStateOf(ls.firstVisibleItemIndex.toFloat()) }; RoundSlider(c, { c = it }, 0f..(n - 1).coerceAtLeast(1).toFloat(), p.star, "第幾頁", step = 1f) { co.launch { ls.scrollToItem(c.toInt()) } }; if (marks.isNotEmpty()) Row(Modifier.padding(top = 8.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { marks.sortedBy { it.d("a").toIntOrNull() ?: 0 }.forEach { m -> Chip(m.title, false, { co.launch { ls.scrollToItem(m.d("a").toIntOrNull() ?: 0) } }, icon = "pin") } } } }
        }
    }
}
/** 漫畫：一次一頁，左右翻。連點兩下進到一格一格，點一下看下一格。 */
@Composable
private fun ComicPages(ref: String, n: Int, start: Int, rtl: Boolean, night: Boolean, onPage: (Int) -> Unit, onBar: () -> Unit) {
    val co = rememberCoroutineScope(); val ps = androidx.compose.foundation.pager.rememberPagerState(start.coerceIn(0, n - 1)) { n }; var step by remember { mutableIntStateOf(-1) }; var list by remember { mutableStateOf<List<FloatArray>>(emptyList()) }
    LaunchedEffect(ps.settledPage) { onPage(ps.settledPage) }; LaunchedEffect(ps.settledPage, step >= 0, rtl) { if (step >= 0) { list = withContext(Dispatchers.Default) { Docs.page(ref, ps.settledPage, 1100)?.let { app.everley.lifaos.ink.Panels.find(it, rtl) }.orEmpty() }; if (step > list.lastIndex) step = 0 } }
    fun turn(d: Int) { co.launch { SoundFx.play(Cue.PAGE, 1f, 0.5f); ps.animateScrollToPage((ps.currentPage + d).coerceIn(0, n - 1)) } }
    fun more(d: Int) { val t = step + d; if (t in list.indices) { step = t; SoundFx.play(Cue.TAP, 1f, 0.5f) } else if (d > 0 && ps.currentPage < n - 1) { list = emptyList(); step = 0; turn(1) } else if (d < 0 && ps.currentPage > 0) { list = emptyList(); step = 0; turn(-1) } }
    androidx.compose.foundation.pager.HorizontalPager(ps, Modifier.fillMaxSize().pointerInput(rtl) { detectTapGestures(onDoubleTap = { step = if (step < 0) 0 else -1 }) { o -> val z = o.x / size.width; val fwd = if (rtl) z < 0.3f else z > 0.7f; val bwd = if (rtl) z > 0.7f else z < 0.3f; if (step >= 0) { if (bwd) more(-1) else more(1) } else if (fwd) turn(1) else if (bwd) turn(-1) else onBar() } }, reverseLayout = rtl, userScrollEnabled = step < 0) { i ->
        var bm by remember(i) { mutableStateOf<Bitmap?>(Docs.cached(ref, i, 1100)) }; LaunchedEffect(i, step >= 0) { bm = withContext(Dispatchers.IO) { Docs.page(ref, i, if (step >= 0) 2000 else 1100) } ?: bm }
        val box = if (step >= 0 && i == ps.settledPage) list.getOrNull(step) else null; val c = List(4) { k -> androidx.compose.animation.core.animateFloatAsState(box?.get(k) ?: WHOLE[k], tween(320, easing = FastOutSlowInEasing), label = "p$k").value }
        Canvas(Modifier.fillMaxSize().background(if (night) Color(0xFF14131A) else Color(0xFF2B2833)).semantics { contentDescription = "第 ${i + 1} 頁" }) { val m = bm ?: return@Canvas; val pw = (c[2] - c[0]) * m.width; val ph = (c[3] - c[1]) * m.height; val z = minOf(size.width / pw, size.height / ph) * if (box != null) 0.97f else 1f; val ox = (size.width - pw * z) / 2 - c[0] * m.width * z; val oy = (size.height - ph * z) / 2 - c[1] * m.height * z
            drawImage(m.asImageBitmap(), dstOffset = IntOffset(ox.toInt(), oy.toInt()), dstSize = IntSize((m.width * z).toInt(), (m.height * z).toInt()), alpha = if (night) 0.82f else 1f) }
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
    return { l.launch(arrayOf("application/epub+zip", "application/pdf", "text/plain", "application/octet-stream", "application/zip", "application/vnd.comicbook+zip", "application/x-cbz")) }
}
