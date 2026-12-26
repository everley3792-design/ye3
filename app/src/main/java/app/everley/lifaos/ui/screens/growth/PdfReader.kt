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
import android.graphics.Bitmap
import android.net.Uri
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
    val vm = scope.vm; val p = LifaTheme.colors; val ref = x.d("file"); var n by remember { mutableIntStateOf(-1) }; var ratios by remember { mutableStateOf<List<Float>>(emptyList()) }; var bar by remember { mutableStateOf(true) }; var night by rememberSaveable { mutableStateOf(false) }; val co = rememberCoroutineScope()
    LaunchedEffect(ref) { withContext(Dispatchers.IO) { val c = Docs.pages(ref); ratios = List(c) { Docs.ratio(ref, it) }; n = c } }
    val ls = rememberLazyListState(ShelfPos.page(x)); var zoom by remember { mutableFloatStateOf(1f) }; var pan by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(ls.firstVisibleItemIndex, n) { if (n > 0) { delay(600); val i = ls.firstVisibleItemIndex + 1; vm.exec { bookPage(b.id, i, n); database.recordDao().getById("bx_${b.id}")?.let { database.recordDao().upsert(it.with("pos" to "${i - 1}")) } } } }
    val marks = vm.recs(MARK).filter { it.refId == b.id && it.tag == "bm" }
    Dialog({ onClose() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { BarsTone(true); HoldPopups()
        Box(Modifier.fillMaxSize().background(Color(0xFF3A3742))) {
            if (n == 0) Text("這個檔案打不開，可能有密碼，或已經不在這支手機上了。", color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center).padding(30.dp))
            LazyColumn(Modifier.fillMaxSize().pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false); do { val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial); if (e.changes.count { it.pressed } >= 2) { zoom = (zoom * e.calculateZoom()).coerceIn(1f, 5f); val m = size.width * (zoom - 1) / 2; pan = (pan + e.calculatePan().x).coerceIn(-m, m); e.changes.forEach { it.consume() } } else if (zoom > 1.02f) { val m = size.width * (zoom - 1) / 2; pan = (pan + e.calculatePan().x).coerceIn(-m, m) } } while (e.changes.any { it.pressed }) } }.pointerInput(Unit) { detectTapGestures(onDoubleTap = { if (zoom > 1.1f) { zoom = 1f; pan = 0f } else zoom = 2.2f }) { bar = !bar } }.graphicsLayer { translationX = pan }, state = ls, contentPadding = PaddingValues(vertical = 90.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(n.coerceAtLeast(0)) { i -> val hi = zoom > 1.4f; BoxWithConstraints(Modifier.fillMaxWidth()) { val w = maxWidth; var bm by remember(i) { mutableStateOf<Bitmap?>(Docs.cached(ref, i, 1100)) }; LaunchedEffect(i, hi) { bm = withContext(Dispatchers.IO) { Docs.page(ref, i, if (hi) 2400 else 1100) } ?: bm }
                    Box(Modifier.requiredSize(w * zoom, w * zoom * ratios.getOrElse(i) { 1.414f }).align(Alignment.Center).background(if (night) Color(0xFF1B1A20) else Color.White)) { bm?.let { androidx.compose.foundation.Image(it.asImageBitmap(), "第 ${i + 1} 頁", Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, colorFilter = if (night) ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(-0.85f, 0f, 0f, 0f, 235f, 0f, -0.85f, 0f, 0f, 232f, 0f, 0f, -0.85f, 0f, 225f, 0f, 0f, 0f, 1f, 0f))) else null) } } } }
            }
            androidx.compose.animation.AnimatedVisibility(bar, Modifier.align(Alignment.TopCenter), enter = slideInVertically { -it }, exit = slideOutVertically { -it }) { Row(Modifier.fillMaxWidth().background(p.surface).statusBarsPadding().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { IconCircleButton("back", "回到書架", onClose, size = 44.dp); Column(Modifier.weight(1f)) { Text(b.title, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("${ls.firstVisibleItemIndex + 1} / ${n.coerceAtLeast(1)} 頁", style = MaterialTheme.typography.labelSmall, color = p.ink2) }; IconCircleButton("moon", "夜間", { night = !night }, size = 44.dp, background = if (night) p.star else p.surface2); val i = ls.firstVisibleItemIndex; val bk = marks.firstOrNull { it.d("a") == "$i" }; IconCircleButton("pin", "書籤", { if (bk != null) vm.delete(bk) else vm.save(RecordEntity(TimeUtil.newId("bm"), MARK, "第 ${i + 1} 頁", refId = b.id, tag = "bm", at = TimeUtil.nowIso(), data = mapOf("ch" to "0", "a" to "$i"))); SoundFx.play(Cue.STAMP) }, size = 44.dp, background = if (bk != null) p.star else p.surface2)
                IconCircleButton("edit", "在上面寫字", { val id = "nb_${b.id}"; vm.exec { if (database.recordDao().getById(id) == null) { save(RecordEntity(id, NoteRec.BOOK, b.title, at = TimeUtil.nowIso(), data = mapOf("color" to "#7FB3E6", "pdf" to ref))); ratios.take(400).forEachIndexed { k, r -> database.recordDao().upsert(RecordEntity("${id}_$k", NoteRec.PAGE, refId = id, tag = "BLANK", sortOrder = k, at = TimeUtil.nowIso(), data = mapOf("h" to "${r * 1000}", "pdf" to ref, "pdfi" to "$k"))) } } }; onClose(); scope.open("notes/b/$id") }, size = 44.dp, background = p.surface2) } }
            androidx.compose.animation.AnimatedVisibility(bar && n > 1, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it }, exit = slideOutVertically { it }) { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)).background(p.surface).navigationBarsPadding().padding(16.dp)) { var c by remember(ls.firstVisibleItemIndex) { mutableFloatStateOf(ls.firstVisibleItemIndex.toFloat()) }; RoundSlider(c, { c = it }, 0f..(n - 1).coerceAtLeast(1).toFloat(), p.star, "第幾頁", step = 1f) { co.launch { ls.scrollToItem(c.toInt()) } }; if (marks.isNotEmpty()) Row(Modifier.padding(top = 8.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { marks.sortedBy { it.d("a").toIntOrNull() ?: 0 }.forEach { m -> Chip(m.title, false, { co.launch { ls.scrollToItem(m.d("a").toIntOrNull() ?: 0) } }, icon = "pin") } } } }
        }
    }
}
internal object ShelfPos { fun page(x: RecordEntity) = x.d("pos").substringBefore(":").toIntOrNull() ?: 0 }

/** 把 EPUB、PDF、TXT 收上書架：書名、作者、封面都自己讀出來 */
@Composable
internal fun rememberImport(vm: LifaViewModel, onDone: (String) -> Unit): () -> Unit {
    val ctx = LocalContext.current; val co = rememberCoroutineScope(); val done by rememberUpdatedState(onDone)
    suspend fun one(u: Uri): String? {
        val name = Docs.name(ctx, u); val low = name.lowercase(); val mime = ctx.contentResolver.getType(u).orEmpty(); val ext = when { low.endsWith(".epub") || "epub" in mime -> "epub"; low.endsWith(".pdf") || "pdf" in mime -> "pdf"; low.endsWith(".txt") || mime.startsWith("text/plain") -> "txt"; else -> { LifaMessenger.banner("「${name.take(30)}」不是 EPUB、PDF 或 TXT", "書架", "book"); return null } }
        val ref = Docs.take(ctx, u, ext) ?: run { LifaMessenger.banner("這個檔案讀不到，再選一次看看", "書架", "book"); return null }
        val base = name.substringBeforeLast('.').take(80).ifBlank { "一本書" }; var title = base; var author = ""; var cover = ""; var pages = 0
        try { if (ext == "epub") EpubBook(Docs.file(ref), base).let { e -> title = e.title; author = e.author; e.cover?.let { c -> android.graphics.BitmapFactory.decodeByteArray(c, 0, c.size)?.let { bm -> val k = 700f / maxOf(bm.width, bm.height); cover = PicStore.saveBitmap(if (k < 1) Bitmap.createScaledBitmap(bm, (bm.width * k).toInt().coerceAtLeast(1), (bm.height * k).toInt().coerceAtLeast(1), true) else bm) } }; e.close() } else if (ext == "pdf") { pages = Docs.pages(ref); if (pages == 0) error("pdf"); Docs.page(ref, 0, 600)?.let { cover = PicStore.saveBitmap(it) } } }
        catch (_: LockedBook) { Docs.file(ref).delete(); LifaMessenger.banner("《$base》有版權保護（DRM），只能在買的那個 App 裡讀", "書架", "lock"); return null } catch (_: Exception) { Docs.file(ref).delete(); LifaMessenger.banner("《$base》打不開，可能沒有下載完整，或有密碼", "書架", "book"); return null }
        val id = TimeUtil.newId("bk"); vm.repo.database.run { bookDao().upsert(BookEntity(id, title, author, "want", updatedAt = TimeUtil.nowIso())); recordDao().upsert(RecordEntity("bx_$id", Rec.BOOKX, title, images = listOf(cover).filter { it.isNotBlank() }, refId = id, at = TimeUtil.nowIso(), data = mapOf("file" to ref, "fmt" to ext, "pages" to if (pages > 0) "$pages" else ""))) }; return id
    }
    val l = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { us -> if (us.isNotEmpty()) co.launch { LifaMessenger.banner("正在把書放上書架……", "書架", "book"); val got = withContext(Dispatchers.IO) { us.mapNotNull { one(it) } }; if (got.isNotEmpty()) { SoundFx.play(Cue.STAMP); LifaMessenger.banner("${got.size} 本上架了", "書架", "book"); if (got.size == 1) done(got[0]) } } }
    return { l.launch(arrayOf("application/epub+zip", "application/pdf", "text/plain", "application/octet-stream")) }
}
