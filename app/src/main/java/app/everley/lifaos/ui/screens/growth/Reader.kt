// File: app/src/main/java/app/everley/lifaos/ui/screens/growth/Reader.kt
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
import app.everley.lifaos.data.repository.chapterDone
import app.everley.lifaos.data.repository.bookDone
import androidx.compose.foundation.focusable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.focus.*
import androidx.compose.ui.input.key.*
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
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.audio.Speak
import app.everley.lifaos.data.repository.bookPage
import app.everley.lifaos.ink.Docs
import app.everley.lifaos.net.Dict
import app.everley.lifaos.net.OffDict
import app.everley.lifaos.net.Online
import app.everley.lifaos.net.Wire
import app.everley.lifaos.reader.*
import app.everley.lifaos.data.content.ReaderSafety as RS
import androidx.room.withTransaction
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.screens.tea.TextEditSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

class Skin(val id: String, val name: String, val bg: Long, val ink: Long, val dark: Boolean = false)
private val SKINS = listOf(Skin("paper", "米紙", 0xFFFBF3DF, 0xFF43382C), Skin("white", "白紙", 0xFFFFFFFF, 0xFF2B2B2B), Skin("green", "淺綠", 0xFFE3EFDC, 0xFF33402F), Skin("dusk", "黃昏", 0xFF4A4358, 0xFFE9DFCB, true), Skin("night", "深夜", 0xFF17161C, 0xFFB9B2A6, true))
private val HLS = listOf("#FFE27A", "#FFC48A", "#FFB9C9", "#D6BDF5", "#A9D6F5", "#A9E3B4")
internal const val MARK = "bk_mark"
private val readReceipt=java.util.concurrent.atomic.AtomicLong()
private val readCommitted=java.util.concurrent.ConcurrentHashMap<String,Long>()

/** 字要怎麼排：大小、行距、邊界、字體、翻頁或捲動 */
private class Look(val r: RecordEntity) { val size = RS.safeFloat(r.d("size"),19f,12f,40f); val gap = RS.safeFloat(r.d("gap"),1.7f,1.0f,2.6f); val side = RS.safeFloat(r.d("side"),24f,4f,56f); val serif = r.d("serif") == "1"; val scroll = r.d("scroll") == "1"; /** 翻頁的樣子：紙會捲、滑過去 */ val curl = r.d("turn") != "slide"; val two = r.d("two") != "0"; val dim = RS.safeFloat(r.d("dim"),0f,0f,1f); /** 晚上九點到早上六點自動換深夜 */ val auto = r.d("auto") == "1"; val skin = if (auto && java.time.LocalTime.now(TimeUtil.zone).hour.let { it >= 21 || it < 6 }) SKINS.last() else SKINS.firstOrNull { it.id == r.d("skin") } ?: SKINS[0]; val bold = r.d("bold") == "1"; /** 音量鍵翻頁 */ val keys = r.d("keys") == "1"; /** 頁尾寫什麼：剩幾分鐘、第幾頁 */ val foot = r.d("foot"); fun pace(zh: Boolean) = RS.safeFloat(r.d(if (zh) "paceZh" else "paceEn"),if(zh)380f else 1050f,80f,4000f); val dual = r.d("dual") == "1"; val rate = RS.safeFloat(r.d("rate"),0.95f,0.5f,2f); val key get() = "$size/$gap/$side/$serif/$bold/${skin.id}" }

/** 排好的一章：整段文字、每一頁從第幾行到第幾行 */
private class Set1(val lay: StaticLayout, val pages: List<IntRange>, val anchors: Map<String, Int>) { fun start(p: Int) = lay.getLineStart(pages[p].first); fun end(p: Int) = lay.getLineEnd(pages[p].last); fun page(off: Int): Int = pages.indexOfLast { lay.getLineStart(it.first) <= off }.coerceAtLeast(0); fun top(p: Int) = lay.getLineTop(pages[p].first); val text: String by lazy { lay.text.toString() }; val zh: Boolean by lazy { text.take(600).let { t -> t.count { it in '\u4e00'..'\u9fff' } * 3 > t.length } } }

private fun setup(ctx: android.content.Context, b: BookText, ch: Int, k: Look, w: Int, h: Int, den: Float,fontScale:Float): Set1 {
    val sb = SpannableStringBuilder(); val ids = HashMap<String, Int>(); val zh = b.chapter(ch).take(30).joinToString("") { it.text }.let { t -> t.count { it in '\u4e00'..'\u9fff' } * 3 > t.length }; val em = k.size * den * fontScale.coerceIn(0.8f,3f)
    b.chapter(ch).forEach { x -> val a = sb.length; x.ids.forEach { ids[it] = a }
        fun span(o: Any) = sb.setSpan(o, a, sb.length, Spanned.SPAN_INCLUSIVE_EXCLUSIVE)
        when (x.kind) {
            Block.Kind.IMG -> { val by = b.bytes(x.img); val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }; if (by != null) { android.graphics.BitmapFactory.decodeByteArray(by, 0, by.size, o); if (o.outWidth > 0) { var s = 1; while (o.outWidth / s > w * 2) s *= 2; android.graphics.BitmapFactory.decodeByteArray(by, 0, by.size, android.graphics.BitmapFactory.Options().apply { inSampleSize = s })?.let { bm -> val r = minOf(w.toFloat() / bm.width, h * 0.92f / bm.height, if (o.outWidth < w / 3) 1.6f else 9f); sb.append("\uFFFC"); span(ImageSpan(android.graphics.drawable.BitmapDrawable(ctx.resources, bm).apply { setBounds(0, 0, (bm.width * r).toInt(), (bm.height * r).toInt()) })); span(AlignmentSpan.Standard(Layout.Alignment.ALIGN_CENTER)) } } } }
            Block.Kind.RULE -> { sb.append("＊　＊　＊"); span(AlignmentSpan.Standard(Layout.Alignment.ALIGN_CENTER)) }
            else -> { sb.append(x.text); x.marks.forEach { m -> if (m.bold || m.italic) sb.setSpan(StyleSpan(if (m.bold && m.italic) Typeface.BOLD_ITALIC else if (m.bold) Typeface.BOLD else Typeface.ITALIC), a + m.a, a + m.b, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); if (m.sup) { sb.setSpan(SuperscriptSpan(), a + m.a, a + m.b, 0); sb.setSpan(RelativeSizeSpan(0.7f), a + m.a, a + m.b, 0) } }
                when (x.kind) { Block.Kind.H1 -> { span(RelativeSizeSpan(1.5f)); span(StyleSpan(Typeface.BOLD)) }; Block.Kind.H2 -> { span(RelativeSizeSpan(1.3f)); span(StyleSpan(Typeface.BOLD)) }; Block.Kind.H3 -> { span(RelativeSizeSpan(1.12f)); span(StyleSpan(Typeface.BOLD)) }; Block.Kind.QUOTE -> span(LeadingMarginSpan.Standard((em * 1.4f).toInt())); Block.Kind.LI -> { sb.insert(a, "・"); span(LeadingMarginSpan.Standard((em * 0.4f).toInt(), (em * 1.3f).toInt())) }; Block.Kind.PRE -> span(TypefaceSpan("monospace")); else -> if (zh) span(LeadingMarginSpan.Standard((em * 2).toInt(), 0)) } }
        }
        if(x.kind==Block.Kind.IMG&&sb.length==a)sb.append("□")
        if (sb.length > a) { val e = sb.length; sb.append("\n"); val g = sb.length; sb.append("\n"); sb.setSpan(AbsoluteSizeSpan((em * (if (x.kind.name.startsWith("H")) 0.6f else 0.34f)).toInt()), g, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); e }
    }
    if (sb.isEmpty()) sb.append(" ")
    val tp = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply { textSize = em; color = k.skin.ink.toInt(); typeface = if (k.serif) Typeface.SERIF else Typeface.create("sans-serif", Typeface.NORMAL); if (k.bold) { style = android.graphics.Paint.Style.FILL_AND_STROKE; strokeWidth = em * 0.028f }; textLocale = if (zh) java.util.Locale.TRADITIONAL_CHINESE else java.util.Locale.UK }
    // 不做左右對齊：對齊會把字拉開，系統卻照沒拉開的位置算，按這個字會選到旁邊那個
    val lay = StaticLayout.Builder.obtain(sb, 0, sb.length, tp, w).setLineSpacing(0f, k.gap / 1.17f).setIncludePad(false).apply { setBreakStrategy(if (zh) Layout.BREAK_STRATEGY_SIMPLE else Layout.BREAK_STRATEGY_HIGH_QUALITY); if (!zh) setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NORMAL) }.build()
    val pages = ArrayList<IntRange>(); var a = 0; while (a < lay.lineCount) { val top = lay.getLineTop(a); var e = a; while (e + 1 < lay.lineCount && lay.getLineBottom(e + 1) - top <= h) e++; pages += a..e; a = e + 1; while (a < lay.lineCount && lay.text.subSequence(lay.getLineStart(a), lay.getLineEnd(a)).isBlank()) a++ }
    return Set1(lay, pages, ids)
}

/** 閱讀器：EPUB 和純文字。左右翻頁或往下捲，長按可以查字、畫線、抄一句、記筆記。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReaderScreen(vm: LifaViewModel, b: BookEntity, x: RecordEntity, onClose: () -> Unit) {
    val ctx = LocalContext.current; val co = rememberCoroutineScope(); val p = LifaTheme.colors; val den = LocalDensity.current.density;val fontScale=LocalDensity.current.fontScale
    var book by remember(x.d("file")) { mutableStateOf<BookText?>(null) }; var err by remember(x.d("file")) { mutableStateOf("") }
    LaunchedEffect(x.d("file")) { withContext(Dispatchers.IO) { try { val f = Docs.file(x.d("file")); book = if (x.d("fmt") == "epub") EpubBook(f, b.title) else TxtBook(f, b.title) } catch (_: LockedBook) { err = "這本書有版權保護（DRM），只能在買的那個 App 裡讀。" } catch (e: Exception) { err = if (!Docs.file(x.d("file")).exists()) "檔案不在這支手機上了，換手機的話要重新匯入。" else "這個檔案打不開，可能沒有下載完整。" } } }
    DisposableEffect(Unit) { val v = (ctx as? android.app.Activity); v?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); onDispose { v?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); Speak.stop() } }
    val opened=book;DisposableEffect(opened){onDispose{opened?.close()}}
    val prefs = vm.recs("meta").firstOrNull { it.id == "reader" } ?: remember { RecordEntity("reader", "meta") }; val k = remember(prefs) { Look(prefs) }; val marks = vm.recs(MARK).filter { it.refId == b.id }
    val bg = Color(k.skin.bg); val ink = Color(k.skin.ink)
    var ch by rememberSaveable(x.id,x.d("file")) { mutableIntStateOf(x.d("pos").substringBefore(":").toIntOrNull() ?: 0) }; var off by rememberSaveable(x.id,x.d("file")) { mutableIntStateOf(x.d("pos").substringAfter(":", "0").toIntOrNull() ?: 0) }
    var bar by remember { mutableStateOf(false) }; var sheet by remember { mutableStateOf("") }; var sel by remember { mutableStateOf<IntRange?>(null) }; var hook by remember { mutableStateOf<IntRange?>(null) }; var word by remember { mutableStateOf<Pair<String, String>?>(null) }; var note by remember { mutableStateOf<RecordEntity?>(null) }; var see by remember { mutableStateOf<RecordEntity?>(null) }; var dim by remember { mutableStateOf<Float?>(null) }; var pair by remember { mutableStateOf<IntRange?>(null) }; val at by Speak.at.collectAsStateWithLifecycle(); var lines by remember { mutableStateOf<List<Pair<Int, String>>>(emptyList()) }
    val latest by rememberUpdatedState(x)
    var jumpSequence by remember{mutableIntStateOf(0)};var len by remember { mutableIntStateOf(1) }; var again by remember { mutableStateOf(false) }; var hop by remember { mutableIntStateOf(0) }; /** 跳走之前在哪裡 */ var trail by remember { mutableStateOf<Pair<Int, Int>?>(null) }; val turn = remember { arrayOf<((Int) -> Unit)?>(null) }; val fr = remember { FocusRequester() }; var pace by remember { mutableFloatStateOf(0f) }; var paceZh by remember { mutableStateOf(true) }
    LaunchedEffect(ch, bar) { if (pace > 0f) { val v = pace; val key = if (paceZh) "paceZh" else "paceEn"; vm.exec { val r = database.recordDao().getById("reader") ?: RecordEntity("reader", "meta"); database.recordDao().upsert(r.with(key to "%.0f".format(java.util.Locale.US, v))) } } }
    /** 記住讀到哪裡。電子書沒有固定頁數，用字數估一個差不多的頁碼 */
    fun keep(o: Int) {
        val bk=book?:return
        val c0=RS.chapter(ch,bk.chapters);val o0=RS.offset(o,len)
        off=o0
        val source=latest;val receipt=readReceipt.incrementAndGet()
        val per = if (source.d("fmt") == "epub") 1800f else 520f
        val part = bk.sizes.take(c0).sum() + bk.sizes.getOrElse(c0) { 1L } * (o0 / len.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f); val all = bk.sizes.sum().coerceAtLeast(1); val total = (all / per).roundToInt().coerceAtLeast(1); val pg = (part / per).roundToInt().coerceIn(1, total); val pc = (part * 100 / all).roundToInt().coerceIn(0, 100)
        vm.exec {
            database.withTransaction {
                val r=database.recordDao().getById(source.id)?:return@withTransaction
                if(r.d("file")!=source.d("file")||!RS.accept(receipt,readCommitted[source.id]))return@withTransaction
                val n=database.bookDao().getById(b.id)?:return@withTransaction
                database.recordDao().upsert(r.with("pos" to "$c0:$o0","page" to "$pg","pages" to "$total").copy(updatedAt=TimeUtil.nowIso()))
                if(n.progress!=pc||n.status=="want"||n.status=="paused")database.bookDao().upsert(n.copy(progress=pc,status=if(n.status=="want"||n.status=="paused")"reading" else n.status,updatedAt=TimeUtil.nowIso()))
                readCommitted[source.id]=receipt
            }
        }
    }
    Dialog({ if (pair != null) pair = null else if (sel != null) sel = null else if (bar) bar = false else onClose() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarsTone(k.skin.dark && !bar); HoldPopups()
        LaunchedEffect(sheet, bar, sel, note, see, word) { if (sheet.isBlank() && note == null && see == null && word == null) { delay(80); runCatching { fr.requestFocus() } } }
        BoxWithConstraints(Modifier.fillMaxSize().background(bg).focusRequester(fr).focusable().onPreviewKeyEvent { e -> val d = when (e.key) { Key.VolumeDown -> if (k.keys && at < 0) 1 else 0; Key.VolumeUp -> if (k.keys && at < 0) -1 else 0; Key.PageDown, Key.DirectionRight, Key.Spacebar -> 1; Key.PageUp, Key.DirectionLeft -> -1; else -> 0 }; if (d == 0 || turn[0] == null) false else { if (e.type == KeyEventType.KeyDown) turn[0]?.invoke(d); true } }) {
            val full = constraints.maxWidth; val bk = book; val duo = k.two && !k.scroll && constraints.maxWidth > constraints.maxHeight * 1.15f; val g2 = if (duo) 2 else 1; val w = RS.width(if (duo) (constraints.maxWidth / 2 - 2 * k.side * den).toInt() else (constraints.maxWidth - 2 * k.side * den).toInt()); val topPad = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this) } + 34 * den; val h = RS.height((constraints.maxHeight - topPad - 62 * den).toInt())
            var set by remember(bk,ch,k.key,w,h,fontScale) { mutableStateOf<Set1?>(null) }; var back by remember { mutableStateOf(false) }
            val shelf = remember(bk, k.key, w, h,fontScale) { java.util.concurrent.ConcurrentHashMap<Int, Set1>() }
            suspend fun load(c: Int): Set1? { val b0 = bk ?: return null; if(b0.chapters<=0)return null;val i = RS.chapter(c,b0.chapters); return shelf[i] ?: withContext(Dispatchers.Default) { runCatching { setup(ctx, b0, i, k, w, h, den,fontScale) }.getOrNull() }?.also { z -> shelf[i] = z; shelf.keys.filter { abs(it - ch) > 2 && it != i }.forEach { shelf.remove(it) } } }
            // 前後一章先排好，翻過去就不用等
            LaunchedEffect(bk, ch, k.key, w, h,fontScale) { if (bk != null) { if(bk.chapters<=0){err="書中沒有可閱讀的內容。";return@LaunchedEffect};val safe=RS.chapter(ch,bk.chapters);if(safe!=ch){ch=safe;off=0;return@LaunchedEffect};val s = load(ch); if (back && s != null) { off = s.start(s.pages.size - 1); back = false }; len = s?.text?.length?.coerceAtLeast(1) ?: 1;off=RS.offset(off,len);set = s;if(s==null){err="這一章無法排版；可回書架重新開啟。";return@LaunchedEffect}; if (ch + 1 < bk.chapters) load(ch + 1); if (ch > 0) load(ch - 1) } }
            val s = set
            val act = ctx as? android.app.Activity ?: (ctx as? android.content.ContextWrapper)?.baseContext as? android.app.Activity; val view = androidx.compose.ui.platform.LocalView.current
            /** 亮度只改這一頁：1 是手機原本的亮度，往下變暗 */
            fun light(v: Float?) { val win = (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window ?: act?.window ?: return; win.attributes = win.attributes.also { it.screenBrightness = if (v == null) -1f else v.coerceIn(0.01f, 1f) } }
            LaunchedEffect(k.dim) { if (k.dim > 0f) light(k.dim) }
            if (err.isNotBlank()) Column(Modifier.align(Alignment.Center).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(err, style = MaterialTheme.typography.titleMedium, color = ink, textAlign = TextAlign.Center); NookButton("回到書架", onClose, Modifier.padding(top = 16.dp)) }
            else if (bk == null || s == null) { var slow by remember { mutableStateOf(false) }; LaunchedEffect(Unit) { delay(400); slow = true }; if (slow) Text("翻開中……", color = ink, modifier = Modifier.align(Alignment.Center)) }
            else {
                fun next(d: Int) { jumpSequence++;sel = null; pair = null; if (d > 0) { val c0 = ch; val nm = bk.name(ch); if (s.text.length > 400) vm.did(if (nm.isBlank()) "讀完一章" else "讀完：$nm", "book", "選單裡有這一章的三題", "books/${b.id}") { chapterDone(b.id, c0, nm) } }; if (ch + d in 0 until bk.chapters) { val hit = shelf[ch + d]; back = d < 0 && hit == null; off = if (d < 0 && hit != null) hit.start(hit.pages.size - 1) else 0; ch += d; if (hit != null) len = hit.text.length.coerceAtLeast(1); set = hit; keep(off) } else if (d > 0) sheet = "end" }
                /** 這一章、這個位置，是整本書的幾分之幾 */
                fun part(o: Int): Float { val all = bk.sizes.sum().coerceAtLeast(1); return ((bk.sizes.take(ch).sum() + bk.sizes.getOrElse(ch) { 1L } * (o / s.text.length.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)) / all).coerceIn(0f, 1f) }
                /** 跳去別的地方，先記住現在在哪裡 */
                fun jump(c: Int, o: Int, anchor: String = "", ratio: Float = -1f, mark: Boolean = true) { val here0 = ch to off;val request=++jumpSequence;val target=RS.chapter(c,bk.chapters);sheet = ""; bar = false; sel = null; co.launch { val z = load(target) ?: return@launch;if(request!=jumpSequence)return@launch; val to = when { anchor.isNotBlank() -> z.anchors[anchor] ?: 0; ratio >= 0f -> (z.text.length * ratio).toInt(); else -> o }.coerceIn(0, (z.text.length - 1).coerceAtLeast(0)); if (mark && (target != here0.first || abs(to - here0.second) > 400)) trail = here0 else if (!mark) trail = null; back = false; ch = target; off = to; len = z.text.length.coerceAtLeast(1); set = z; hop++; keep(to) } }
                fun jump(all: Float) { val sum = bk.sizes.sum().coerceAtLeast(1); var left = (all * sum).toLong(); var c = 0; while (c < bk.chapters - 1 && left >= bk.sizes.getOrElse(c) { 1L }) { left -= bk.sizes.getOrElse(c) { 1L }; c++ }; jump(c, 0, ratio = (left / bk.sizes.getOrElse(c) { 1L }.coerceAtLeast(1).toFloat()).coerceIn(0f, 0.999f)) }
                val speed = if (pace > 0f && paceZh == s.zh) pace else k.pace(s.zh); fun mins(o: Int) = ((s.text.length - o).coerceAtLeast(0) / speed).roundToInt()
                fun foot(i: Int): String = if (k.foot == "page") "${i * g2 + 1} / ${s.pages.size}" else { val o = s.start((i * g2).coerceIn(0, s.pages.size - 1)); val m = mins(o); (if (m < 1) "這章快讀完了" else "這章剩 $m 分") + "　${(part(o) * 100).roundToInt()}%" }
                val here = marks.filter { it.d("ch") == "$ch" }; val say = lines.getOrNull(at)
                // 按住：選整個字。拖：一次多選一個字，不會一個字母一個字母跳
                fun hold(o: Int) { val r = WordLook.unit(s.text, o) ?: return; Haptics.stamp(ctx); hook = r; sel = r }
                fun drag(o: Int) { val a = hook ?: return; val u = WordLook.unit(s.text, o) ?: return; val r = minOf(a.first, u.first)..maxOf(a.last, u.last); if (r != sel) { Haptics.tick(ctx); sel = r } }
                val page: @Composable (Int, Modifier) -> Unit = { i, m -> PageText(s, i, m, here, sel, say?.let { it.first until it.first + it.second.length } ?: pair, k.skin.dark, { hold(it) }, { drag(it) }) { r -> sel = r } }
                if (k.scroll) {
                    val ls = rememberLazyListState(s.page(off));var restoring by remember(s,hop){mutableStateOf(true)};LaunchedEffect(s, hop) { ls.scrollToItem(s.page(off));restoring=false }; SideEffect { turn[0] = { d -> if (d > 0 && !ls.canScrollForward) next(1) else if (d < 0 && !ls.canScrollBackward && ch > 0) next(-1) else co.launch { ls.animateScrollBy(d * h * 0.86f, tween(300)) } } }; LaunchedEffect(ls.firstVisibleItemIndex, s,restoring) { if(!restoring)keep(s.start(ls.firstVisibleItemIndex.coerceIn(0, s.pages.size - 1))) }
                    LazyColumn(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { if (pair != null) pair = null else if (sel != null) sel = null else bar = !bar } }, state = ls, contentPadding = PaddingValues(start = k.side.dp, end = k.side.dp, top = 74.dp, bottom = 40.dp)) { items(s.pages.size) { i -> val hh = (s.lay.getLineBottom(s.pages[i].last) - s.top(i)); page(i, Modifier.fillMaxWidth().height((hh / den).dp)) }; item { Row(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { if (ch > 0) NookButton("上一章", { next(-1) }, Modifier.weight(1f), kind = ButtonKind.SOFT); if (ch < bk.chapters - 1) NookButton("下一章", { next(1) }, Modifier.weight(1f), kind = ButtonKind.SOFT) else NookButton("讀完了", { next(1) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "stamp") } } }
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(part(s.start(ls.firstVisibleItemIndex.coerceIn(0, s.pages.size - 1))).coerceAtLeast(0.004f)).height(3.dp).background(ink.copy(alpha = 0.35f)))
                } else key(s, hop) {
                    // 前後各多一頁，翻過去就是上一章、下一章
                    val pre = if (ch > 0) 1 else 0; val spreads = (s.pages.size + g2 - 1) / g2; val ps = rememberPagerState(s.page(off) / g2 + pre) { spreads + pre + 1 }
                    LaunchedEffect(ps.settledPage) { val i = ps.settledPage - pre; if (i < 0) next(-1) else if (i >= spreads) { if (ch < bk.chapters - 1) next(1) else { next(1); ps.animateScrollToPage(spreads - 1 + pre) } } else keep(s.start(i * g2)) }
                    // 一頁讀多久：只看停 3 秒到 4 分鐘的，慢慢修正「剩幾分鐘」
                    var was by remember { mutableStateOf(-1 to 0L) }; LaunchedEffect(ps.settledPage) { val i = ps.settledPage - pre; val t = System.currentTimeMillis(); if (i in 1 until spreads && was.first == i - 1) { val sec = (t - was.second) / 1000f; val n = s.end(((i - 1) * g2 + g2 - 1).coerceAtMost(s.pages.size - 1)) - s.start((i - 1) * g2); if (sec in 3f..240f && n > 60) { val v = (n * 60 / sec).coerceIn(80f, 4000f); pace = speed * 0.8f + v * 0.2f; paceZh = s.zh } }; was = i to t }
                    SideEffect { turn[0] = { d -> co.launch { SoundFx.play(Cue.PAGE, 1f, 0.5f); ps.animateScrollToPage((ps.currentPage + d).coerceIn(0, ps.pageCount - 1), animationSpec = tween(330, easing = FastOutSlowInEasing)) } } }
                    LaunchedEffect(at) { say?.let { val t = s.page(it.first) / g2 + pre; if (t != ps.currentPage) ps.animateScrollToPage(t) } }
                    HorizontalPager(ps, Modifier.fillMaxSize().pointerInput(s) { detectTapGestures { o -> if (sel != null) { sel = null; return@detectTapGestures }; if (!bar && at < 0 && o.y > size.height - 56 * den) { vm.save(prefs.with("foot" to if (k.foot == "page") "" else "page")); SoundFx.play(Cue.TAP); return@detectTapGestures }; if (at >= 0 || k.dual) { val pi = (ps.currentPage - pre) * g2 + if (duo && o.x > size.width / 2f) 1 else 0; val lx = o.x - (if (duo && o.x > size.width / 2f) size.width / 2f else 0f) - k.side * den; val ly = o.y - topPad; if (pi in s.pages.indices && ly in 0f..h.toFloat() && lx in 0f..w.toFloat() && o.x / size.width in 0.12f..0.88f) { val c = s.lay.getOffsetForHorizontal(s.lay.getLineForVertical((ly + s.top(pi)).toInt()).coerceIn(s.pages[pi]), lx).coerceIn(0, (s.text.length - 1).coerceAtLeast(0)); val se = sentence(s.text, c); if (s.text.substring(se).isNotBlank()) { if (at >= 0) { off = se.first; again = true } else pair = if (pair == se) null else se; SoundFx.play(Cue.PICK); return@detectTapGestures } } }; pair = null
                        // 點到畫過線的地方：打開那條線和筆記
                        val col = if (duo && o.x > size.width / 2f) 1 else 0; val pi = (ps.currentPage - pre) * g2 + col; if (pi in s.pages.indices) { val lx = o.x - col * size.width / 2f - k.side * den; val ly = o.y - topPad; if (ly in 0f..h.toFloat() && lx in 0f..w.toFloat()) { val c = s.lay.getOffsetForHorizontal(s.lay.getLineForVertical((ly + s.top(pi)).toInt()).coerceIn(s.pages[pi]), lx); here.firstOrNull { it.tag == "hl" && c in (it.d("a").toIntOrNull() ?: 0)..(it.d("b").toIntOrNull() ?: 0) }?.let { m -> if (o.x / size.width in 0.12f..0.88f) { see = m; SoundFx.play(Cue.PICK); return@detectTapGestures } } } }
                        val z = o.x / size.width; if (z < 0.26f) co.launch { SoundFx.play(Cue.PAGE, 1.05f, 0.5f); ps.animateScrollToPage((ps.currentPage - 1).coerceAtLeast(0), animationSpec = tween(330, easing = FastOutSlowInEasing)) } else if (z > 0.74f) co.launch { SoundFx.play(Cue.PAGE, 1f, 0.5f); ps.animateScrollToPage((ps.currentPage + 1).coerceAtMost(ps.pageCount - 1), animationSpec = tween(330, easing = FastOutSlowInEasing)) } else bar = !bar } }, userScrollEnabled = sel == null, beyondViewportPageCount = 1) { n ->
                        val i = n - pre; val f = (ps.currentPage - n) + ps.currentPageOffsetFraction
                        // 翻走的那一頁在上面，底下那頁不動。捲的時候，翻過來的背面透出一點字，折的地方有光
                        val leaf: @Composable () -> Unit = { Box(Modifier.fillMaxSize().background(bg)) {
                            if (i in 0 until spreads) { for (c in 0 until g2) { val pi = i * g2 + c; if (pi in s.pages.indices) page(pi, Modifier.offset(x = ((if (duo) c * full / 2 / den else 0f) + k.side).dp, y = (topPad / den).dp).width((w / den).dp).height((h / den).dp)) }; if (duo) Box(Modifier.align(Alignment.Center).fillMaxHeight().width(26.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = if (k.skin.dark) 0.3f else 0.10f), Color.Transparent))))
                                Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = k.side.dp, vertical = 8.dp)) { Text(bk.name(ch), style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.5f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)); Text(foot(i), style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.5f)) } } else Text(if (i < 0) "上一章" else if (ch < bk.chapters - 1) "下一章" else "", color = ink.copy(alpha = 0.4f), modifier = Modifier.align(Alignment.Center))
                        } }
                        if (k.curl) Box(Modifier.fillMaxSize().zIndex(-n.toFloat()).graphicsLayer { translationX = f * size.width; clip = true }.drawWithContent {
                            if (f <= 0f) { drawContent(); if (f < 0f && f > -1f) drawRect(Color.Black, alpha = -f * 0.10f); return@drawWithContent }
                            if (f >= 1f) return@drawWithContent
                            val fx = size.width * (1f - f); val wide = ((size.width - fx) * 0.62f).coerceAtMost(size.width * 0.42f); val lx = fx - wide
                            clipRect(0f, 0f, fx, size.height) { this@drawWithContent.drawContent() }
                            // 投在底下那頁的影子
                            val sh = (wide * 0.5f).coerceAtMost(34.dp.toPx()); drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.26f), Color.Transparent), fx, fx + sh), Offset(fx, 0f), Size(sh, size.height)); drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.16f)), lx - 20.dp.toPx(), lx), Offset(lx - 20.dp.toPx(), 0f), Size(20.dp.toPx(), size.height))
                            // 翻過來的背面
                            clipRect(lx, 0f, fx, size.height) { drawRect(lerp(bg, if (k.skin.dark) Color.Black else Color(0xFFB9A98C), 0.12f)); withTransform({ translate(2 * fx, 0f); scale(-1f, 1f, Offset.Zero) }) { drawContext.canvas.saveLayer(Rect(0f, 0f, size.width * 2, size.height), Paint().apply { alpha = 0.10f }); this@drawWithContent.drawContent(); drawContext.canvas.restore() }; drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.10f), Color.White.copy(alpha = if (k.skin.dark) 0.05f else 0.30f), Color.Black.copy(alpha = 0.20f)), lx, fx), Offset(lx, 0f), Size(wide, size.height)) }
                        }) { leaf() }
                        else Box(Modifier.fillMaxSize().zIndex(-n.toFloat()).graphicsLayer { if (f < 0f) { translationX = f * size.width * 0.985f } }.drawWithContent { drawContent(); if (f in -1f..0f && f != 0f) drawRect(Color.Black, alpha = (-f * 0.16f).coerceIn(0f, 0.16f)); if (f > 0f) { val g = 22.dp.toPx(); drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.18f)), size.width - g, size.width), Offset(size.width - g, 0f), Size(g, size.height)) } }) { leaf() }
                    }
                }
                // 左邊緣上下滑調亮度
                if (sel == null && !bar) Box(Modifier.align(Alignment.CenterStart).width(22.dp).fillMaxHeight(0.7f).pointerInput(Unit) { detectVerticalDragGestures(onDragStart = { dim = k.dim.takeIf { it > 0f } ?: 0.5f }, onDragEnd = { dim?.let { vm.save(prefs.with("dim" to "%.2f".format(java.util.Locale.US, it))) }; dim = null }, onDragCancel = { dim = null }) { c, d -> c.consume(); val v = ((dim ?: 0.5f) - d / size.height * 1.3f).coerceIn(0.01f, 1f); dim = v; light(v) } }.semantics { contentDescription = "上下滑調整亮度" })
                dim?.let { v -> Row(Modifier.align(Alignment.TopCenter).padding(top = 90.dp).clip(CircleShape).background(p.surface.copy(alpha = 0.94f)).padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("sun", null, size = 24.dp); Box(Modifier.padding(start = 12.dp).width(130.dp).height(9.dp).clip(CircleShape).background(p.line)) { Box(Modifier.fillMaxHeight().fillMaxWidth(v).background(p.star)) } } }
                fun speak() { val o = off; val t = s.text; val l = ArrayList<Pair<Int, String>>(); Regex("[^。！？!?\\n.…]+[。！？!?.…]*[」』”’)]*").findAll(t).forEach { m -> val v = m.value.trim(); if (v.length > 1 && v != "\uFFFC") l += (m.range.first + (m.value.length - m.value.trimStart().length)) to v }; lines = l; val from = l.indexOfFirst { it.first + it.second.length > o }.coerceAtLeast(0); Speak.read(ctx, l.map { it.second }, k.rate, from, { LifaMessenger.banner("手機裡沒有這個語言的語音，到系統設定搜尋「文字轉語音」", b.title, "sound") }) { if (ch < bk.chapters - 1) next(1) } }
                LaunchedEffect(again) { if (again) { again = false; speak() } }
                pair?.let { r -> DualCard(s.text.substring(r.first.coerceIn(0, s.text.length), (r.last + 1).coerceIn(0, s.text.length)).trim(), Modifier.align(Alignment.BottomCenter), { off = r.first; pair = null; speak() }) { pair = null } }
                // 唸的時候：速度，點任何一句就從那裡唸
                if (at >= 0 && !bar && sel == null) Row(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp).clip(CircleShape).background(p.surface.copy(alpha = 0.96f)).padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) { fun rate(v: Float) { val z = (v * 100).roundToInt() / 100f; vm.save(prefs.with("rate" to "$z")); say?.let { off = it.first }; co.launch { delay(120); again = true } }; IconCircleButton("minus", "慢一點", { rate((k.rate - 0.1f).coerceAtLeast(0.7f)) }, size = 40.dp, background = p.surface2); Text("%.1f 倍".format(k.rate), style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.padding(horizontal = 10.dp)); IconCircleButton("plus", "快一點", { rate((k.rate + 0.1f).coerceAtMost(1.5f)) }, size = 40.dp, background = p.surface2); Spacer(Modifier.width(8.dp)); IconCircleButton("stop", "停", { Speak.stop() }, size = 40.dp, background = p.mix(p.coral, 0.4f)) }
                // 上下的工具列
                androidx.compose.animation.AnimatedVisibility(bar, Modifier.align(Alignment.TopCenter), enter = slideInVertically { -it }, exit = slideOutVertically { -it }) { Row(Modifier.fillMaxWidth().background(p.surface).statusBarsPadding().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { IconCircleButton("back", "回到書架", onClose, size = 44.dp); Column(Modifier.weight(1f)) { Text(b.title, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis); val t0 = vm.recs("readnow").firstOrNull()?.d("t0")?.toLongOrNull(); val sat = if (t0 == null) 0 else ((System.currentTimeMillis() - t0) / 60_000).toInt(); Text(bk.name(ch) + if (sat > 0) "・這次讀了 $sat 分鐘" else "", style = MaterialTheme.typography.labelSmall, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis) }; val bm = marks.firstOrNull { it.tag == "bm" && it.d("ch") == "$ch" && (it.d("a").toIntOrNull() ?: -1) in s.start(s.page(off))..s.end(s.page(off)) }; IconCircleButton("pin", if (bm == null) "夾書籤" else "拿掉書籤", { if (bm != null) vm.delete(bm) else vm.save(RecordEntity(TimeUtil.newId("bm"), MARK, s.text.substring(off.coerceIn(0, s.text.length), (off + 40).coerceAtMost(s.text.length)).replace("\n", " "), refId = b.id, tag = "bm", at = TimeUtil.nowIso(), data = mapOf("ch" to "$ch", "a" to "$off", "b" to "$off"))); SoundFx.play(Cue.STAMP) }, size = 44.dp, background = if (bm != null) p.star else p.surface2); IconCircleButton(if (at >= 0) "stop" else "sound", "唸給我聽", { if (at >= 0) Speak.stop() else speak() }, size = 44.dp, background = p.surface2) } }
                androidx.compose.animation.AnimatedVisibility(bar, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it }, exit = slideOutVertically { it }) { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)).background(p.surface).navigationBarsPadding().padding(16.dp)) { var c by remember(ch, hop) { mutableFloatStateOf(part(off)) }; val sizes = bk.sizes; val to = remember(c) { var left = (c * sizes.sum()).toLong(); var i = 0; while (i < bk.chapters - 1 && left >= sizes.getOrElse(i) { 1L }) { left -= sizes.getOrElse(i) { 1L }; i++ }; i }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Text(bk.name(to).ifBlank { "第 ${to + 1} 節" }, style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)); Text("${(c * 100).roundToInt()}%", style = MaterialTheme.typography.titleSmall, color = p.ink2, modifier = Modifier.padding(start = 10.dp)) }
                    Row(verticalAlignment = Alignment.CenterVertically) { if (bk.chapters > 1) IconCircleButton("back", "上一章", { if (ch > 0) jump(ch - 1, 0) }, size = 40.dp, background = p.surface2); RoundSlider(c, { c = it }, 0f..1f, p.star, "整本書的哪裡", Modifier.weight(1f).padding(horizontal = 8.dp)) { jump(c) }; if (bk.chapters > 1) IconCircleButton("chev", "下一章", { if (ch < bk.chapters - 1) jump(ch + 1, 0) }, size = 40.dp, background = p.surface2) }
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(Triple("toc", "目錄", "list"), Triple("find", "搜尋", "search"), Triple("marks", "畫線 ${marks.size}", "quote"), Triple("look", "字和紙", "sliders")).forEach { (a, n, ic) -> Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable { SoundFx.play(Cue.OPEN); sheet = a }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) { LifaIcon(ic, null, size = 26.dp); Text(n, style = MaterialTheme.typography.labelMedium, color = p.ink) } } }
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("雙語對照", k.dual, { vm.save(prefs.with("dual" to if (k.dual) "" else "1")); if (!k.dual) LifaMessenger.banner("點一句，下面就有中文；再點一次收起來", b.title, "globe") }, icon = "globe", modifier = Modifier.weight(1.2f)); Chip("這章的字", false, { sheet = "fresh" }, icon = "abc", modifier = Modifier.weight(1.1f)); Chip("三題", false, { sheet = "quiz" }, icon = "list", modifier = Modifier.weight(0.8f)) }
                    app.everley.lifaos.ui.components.NookButton("合上書，寫下這章記得的", { sheet = "recall" }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = app.everley.lifaos.ui.components.ButtonKind.SOFT, icon = "feather", small = true) } }
                // 選起來的字
                sel?.let { r -> val t = s.text.substring(r.first.coerceIn(0, s.text.length), (r.last + 1).coerceIn(0, s.text.length)).trim()
                    fun mk(c: String, nt: String = "") = RecordEntity(TimeUtil.newId("bm"), MARK, t, nt, refId = b.id, tag = "hl", at = TimeUtil.nowIso(), data = mapOf("ch" to "$ch", "a" to "${r.first}", "b" to "${r.last}", "color" to c))
                    val ask = WordLook.askable(t); val hz = remember(t) { if (!ask && t.length in 1..8 && t.any { it in '\u4e00'..'\u9fff' }) OffDict.zh(ctx, t, 1).firstOrNull { it.word == t } else null }; var more by remember(r) { mutableStateOf(false) }; var zh by remember(r) { mutableStateOf("") }; val old = here.firstOrNull { it.tag == "hl" && (it.d("a").toInt() <= r.last && it.d("b").toInt() >= r.first) }
                    fun line() = s.text.substring(sentence(s.text, r.first)).trim()
                    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp).navigationBarsPadding().clip(RoundedCornerShape(28.dp)).background(p.surface).pointerInput(Unit) { detectTapGestures { } }.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (ask) QuickWord(t, Dict.phrase(t, s.text.substring((r.last + 1).coerceAtMost(s.text.length)).take(24)), { q -> sel = r.first..(r.first + q.length - 1).coerceAtMost(s.text.length - 1) }) { word = t to line(); sel = null }
                        else { Text(t.replace("\uFFFC", ""), style = MaterialTheme.typography.bodyMedium, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis); if (zh.isNotBlank()) Text(zh, style = MaterialTheme.typography.titleMedium, color = p.ink); hz?.let { z -> Text(z.pinyin + "　" + z.en.take(3).joinToString("; "), style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.clickable { word = t to ""; sel = null }) } }
                        Row(Modifier.fillMaxWidth().sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (ask) Chip("完整字典", true, { word = t to line(); sel = null }, icon = "search") else if (WordLook.english(t)) Chip("翻成中文", true, { zh = "翻譯中……"; co.launch { zh = (if (Online.on(ctx, Wire.DICT)) Dict.zh(t) else "").ifBlank { "現在翻不了，等有網路再試一次" } } }, icon = "globe")
                            HLS.take(4).forEach { c -> Box(Modifier.size(36.dp).clip(CircleShape).background(hexColor(c)).clickable(onClickLabel = "畫線") { vm.save(mk(c)); SoundFx.play(Cue.PENCIL); sel = null }) }
                            Chip("筆記", false, { note = mk(HLS[0]) }, icon = "edit"); Chip(if (more) "收起來" else "更多", more, { more = !more })
                        }
                        if (more) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Chip("選整句", false, { sel = sentence(s.text, r.first) }); HLS.drop(4).forEach { c -> Box(Modifier.size(36.dp).clip(CircleShape).background(hexColor(c)).clickable(onClickLabel = "畫線") { vm.save(mk(c)); SoundFx.play(Cue.PENCIL); sel = null }) }
                            Chip("抄下來", false, { vm.save(RecordEntity(TimeUtil.newId("qt"), Rec.QUOTE, t, refId = b.id, at = TimeUtil.nowIso(), data = mapOf("page" to "")), "抄好了"); sel = null }, icon = "quote"); Chip("複製", false, { ShareOut.copy(ctx, t); sel = null }); Chip("收進影子書", false, { vm.save(RecordEntity(TimeUtil.newId("sx"), "spell", t.take(16), t, tag = "own", at = TimeUtil.nowIso(), data = mapOf("from" to "《${b.title}》")), "影子書"); sel = null }, icon = "wand"); Chip("變成靈感", false, { vm.save(OcIdeaEntity(TimeUtil.newId("oi"), t.take(40), source = "book", note = "《${b.title}》" + if (t.length > 40) "\n$t" else "", at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso()), "靈感匣"); sel = null }, icon = "bulb"); if (old != null) Chip("擦掉畫線", false, { vm.delete(old); sel = null }, icon = "broom"); Chip("從這裡唸", false, { off = r.first; speak(); sel = null }, icon = "sound")
                        }
                        if (!ask) Hint("拉兩邊的圓點，可以多選或少選一點。")
                    } }
                if (sheet == "toc") TeaSheet({ sheet = "" }) { Text("目錄", style = MaterialTheme.typography.titleLarge, color = p.ink); LazyColumn(Modifier.fillMaxWidth().height(460.dp).padding(top = 10.dp)) { itemsIndexed(bk.toc.ifEmpty { List(bk.chapters) { TocItem("第 ${it + 1} 節", it, "", 0) } }) { _, t -> val on = t.chapter == ch; Text(t.title, style = MaterialTheme.typography.bodyLarge, color = p.ink, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (on) p.sel else Color.Transparent).clickable { jump(t.chapter, 0, t.anchor) }.padding(start = (12 + t.depth * 16).dp, top = 12.dp, bottom = 12.dp, end = 12.dp)) } } }
                if (sheet == "marks") TeaSheet({ sheet = "" }) { Text("畫線、筆記和書籤", style = MaterialTheme.typography.titleLarge, color = p.ink); if (marks.isEmpty()) Hint("長按一句話就能畫線。", Modifier.padding(vertical = 20.dp)) else { LazyColumn(Modifier.fillMaxWidth().heightIn(max = 440.dp).padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { itemsIndexed(marks.sortedWith(compareBy({ it.d("ch").toIntOrNull() ?: 0 }, { it.d("a").toIntOrNull() ?: 0 }))) { _, m -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.surface2).clickable { jump(m.d("ch").toIntOrNull() ?: 0, m.d("a").toIntOrNull() ?: 0) }.padding(12.dp)) { Box(Modifier.width(6.dp).height(38.dp).clip(RoundedCornerShape(3.dp)).background(if (m.tag == "bm") p.star else hexColor(m.d("color").ifBlank { HLS[0] }))); Column(Modifier.weight(1f).padding(start = 10.dp)) { Text((if (m.tag == "bm") "書籤：" else "") + m.title, style = MaterialTheme.typography.bodyMedium, color = p.ink, maxLines = 3, overflow = TextOverflow.Ellipsis); if (m.body.isNotBlank()) Text(m.body, style = MaterialTheme.typography.bodySmall, color = p.ink2) } } } }; NookButton("全部複製出來", { ShareOut.text(ctx, "《${b.title}》\n\n" + marks.filter { it.tag == "hl" }.joinToString("\n\n") { "「${it.title}」" + if (it.body.isNotBlank()) "\n→ ${it.body}" else "" }, b.title) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "copy") } }
                if (sheet == "fresh") FreshSheet(vm, s.text, "《${b.title}》", { a, l -> word = a to l }) { sheet = "" }; if (sheet == "quiz") QuizSheet(vm, s.text, "《${b.title}》") { sheet = "" }; if (sheet == "recall") app.everley.lifaos.ui.screens.academy.RecallSheet(vm, "${b.id}#$ch", "《${b.title}》${bk.name(ch)}", remember(s.text) { s.text.split(Regex("\\n+")).map { it.trim() }.filter { it.length > 24 }.take(24) }, emptyList()) { sheet = "" }
                if (sheet == "find") FindSheet(bk, { sheet = "" }) { c, a -> jump(c, a) }
                if (sheet == "end") EndSheet(vm, b, { sheet = "" }, onClose)
                trail?.let { (c, o) -> LaunchedEffect(trail) { delay(20_000); trail = null }; if (!bar && sel == null && at < 0 && pair == null) Row(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 40.dp).clip(CircleShape).background(p.surface.copy(alpha = 0.96f)).clickable(onClickLabel = "回到剛才的地方") { SoundFx.play(Cue.BACK); jump(c, o, mark = false) }.padding(start = 14.dp, end = 18.dp, top = 11.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("back", null, size = 20.dp); Text("回到剛才的地方", style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.padding(start = 8.dp)) } }
                if (sheet == "look") TeaSheet({ sheet = "" }) { fun put(a: String, v: String) { vm.save(prefs.with(a to v)) }; Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("字和紙", style = MaterialTheme.typography.titleLarge, color = p.ink)
                    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { SKINS.forEach { z -> Column(Modifier.weight(1f).clickable { put("skin", z.id); SoundFx.play(Cue.PICK) }, horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(48.dp).clip(CircleShape).background(Color(z.bg)).border(if (k.skin.id == z.id) 4.dp else 1.dp, if (k.skin.id == z.id) p.star else p.line, CircleShape), contentAlignment = Alignment.Center) { Text("字", color = Color(z.ink)) }; Text(z.name, style = MaterialTheme.typography.labelSmall, color = p.ink) } } }
                    var a by remember { mutableFloatStateOf(k.size) }; var g by remember { mutableFloatStateOf(k.gap) }; var d by remember { mutableFloatStateOf(k.side) }
                    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(Triple("剛剛好", 19f, 1.7f to 24f), Triple("放鬆", 22f, 1.9f to 30f), Triple("大字", 27f, 1.7f to 20f), Triple("省頁數", 16f, 1.5f to 18f)).forEach { (n, z, q) -> val on = k.size == z && k.gap == q.first && k.side == q.second; Chip(n, on, { a = z; g = q.first; d = q.second; vm.save(prefs.with("size" to "$z", "gap" to "${q.first}", "side" to "${q.second}")) }, modifier = Modifier.weight(1f)) } }
                    Text("字的大小", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp)); RoundSlider(a, { a = it }, 13f..34f, p.star, "字的大小", step = 1f) { put("size", "$a") }; Text("行距", style = MaterialTheme.typography.labelLarge, color = p.ink2); RoundSlider(g, { g = it }, 1.2f..2.4f, p.leaf, "行距", step = 0.1f) { put("gap", "$g") }; Text("左右留白", style = MaterialTheme.typography.labelLarge, color = p.ink2); RoundSlider(d, { d = it }, 12f..48f, p.ice, "左右留白", step = 4f) { put("side", "$d") }
                    ToggleRow("明體（襯線字）", k.serif, { put("serif", if (it) "1" else "") }); ToggleRow("字粗一點", k.bold, { put("bold", if (it) "1" else "") }); ToggleRow("晚上九點自動換深夜", k.auto, { put("auto", if (it) "1" else "") }); ToggleRow("用音量鍵翻頁", k.keys, { put("keys", if (it) "1" else "") }); ToggleRow("往下捲，不翻頁", k.scroll, { put("scroll", if (it) "1" else "") }); if (!k.scroll) { ToggleRow("像紙一樣捲起來翻", k.curl, { put("turn", if (it) "" else "slide") }); ToggleRow("橫著拿的時候放兩頁", k.two, { put("two", if (it) "" else "0") }) }; if (k.dim > 0f) NookButton("亮度跟著手機", { put("dim", ""); light(null) }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "sun") } }
            }
        }
        see?.let { m -> val c0 = marks.firstOrNull { it.id == m.id } ?: m; TeaSheet({ see = null }) {
            Text("「${c0.title}」", style = MaterialTheme.typography.bodyLarge, color = p.ink); var t by remember(m.id) { mutableStateOf(c0.body) }; TeaField(t, { t = it }, "寫在旁邊的話", Modifier.fillMaxWidth().padding(top = 12.dp), lines = 3)
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { HLS.forEach { c -> Box(Modifier.size(38.dp).clip(CircleShape).background(hexColor(c)).border(if (c0.d("color") == c) 3.dp else 0.dp, p.ink, CircleShape).clickable(onClickLabel = "換顏色") { vm.save(c0.with("color" to c)); SoundFx.play(Cue.PICK) }) } }
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("擦掉", { vm.delete(c0); see = null }, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "broom"); NookButton("寫好了", { vm.save(c0.copy(body = t.trim())); see = null; SoundFx.play(Cue.PENCIL) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check") } } }
        word?.let { (a, l) -> WordSheet(vm, a, l, "《${b.title}》", "${b.id}:$ch:$off") { word = null } }
        note?.let { n -> TextEditSheet("想到什麼？", "", "寫好了", { note = null }, 3) { vm.save(n.copy(body = it.trim())); note = null; sel = null; SoundFx.play(Cue.PENCIL) } }
    }
}
/** 整本讀到底：蓋章、留一句，或只是闔上 */
@Composable
private fun EndSheet(vm: LifaViewModel, b: BookEntity, onStay: () -> Unit, onClose: () -> Unit) {
    val p = LifaTheme.colors; var t by remember { mutableStateOf(b.note) }
    TeaSheet(onStay) { Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { LifaIcon("book", null, size = 64.dp); Text("最後一頁了", style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(top = 8.dp)); Text("《${b.title}》", style = MaterialTheme.typography.titleMedium, color = p.ink2, textAlign = TextAlign.Center) }
        TeaField(t, { t = it }, "讀完最想記得的一句話（可以空著）", Modifier.fillMaxWidth().padding(top = 16.dp), lines = 3)
        NookButton(if (b.status == "done") "收好" else "讀完了，蓋章", { val n = t.trim(); if (n != b.note) vm.exec { database.bookDao().getById(b.id)?.let { database.bookDao().upsert(it.copy(note = n, updatedAt = TimeUtil.nowIso())) } }; if (b.status != "done") { SoundFx.play(Cue.STAMP_BIG); vm.did("讀完《${b.title}》", "stamp", "記在書架和事件簿", "books/${b.id}", popup = "讀完一本了") { bookDone(b.id) } }; onStay(); onClose() }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "stamp", big = true)
        NookButton("再翻一下", onStay, Modifier.fillMaxWidth().padding(top = 6.dp), kind = ButtonKind.GHOST) }
}
private fun sentence(t: String, o: Int): IntRange { val e = "。！？!?…\n"; val tail = "」』”’）"; var a = o.coerceIn(0, (t.length - 1).coerceAtLeast(0)); while (a > 0 && t[a - 1] !in e && !(t[a - 1] == ' ' && a > 1 && t[a - 2] == '.')) a--; while (a < o && a < t.length - 1 && t[a] in tail) a++; var b = o.coerceIn(0, (t.length - 1).coerceAtLeast(0)); while (b < t.length - 1 && t[b] !in e && !(t[b] == '.' && t[b + 1] == ' ')) b++; while (b < t.length - 1 && t[b + 1] in "」』”’）") b++; if (b > a && t[b] == '\n') b--; return a..b }

/** 一頁的文字，加上畫線和選取的顏色 */
@Composable
private fun PageText(s: Set1, i: Int, modifier: Modifier, marks: List<RecordEntity>, sel: IntRange?, say: IntRange?, dark: Boolean, onHold: (Int) -> Unit, onDrag: (Int) -> Unit, onSel: (IntRange) -> Unit) {
    val hold by rememberUpdatedState(onHold); val drag by rememberUpdatedState(onDrag); val p = LifaTheme.colors
    fun at(o: Offset): Int { val y = (o.y + s.top(i)).toInt(); return s.lay.getOffsetForHorizontal(s.lay.getLineForVertical(y).coerceIn(s.pages[i]), o.x) }
    val now by rememberUpdatedState(sel); val set by rememberUpdatedState(onSel); val ctx = LocalContext.current
    /** 選取的兩端各有一顆把手，可以往前往後拉 */
    fun knob(o: Int, end: Boolean): Offset? { val t = if (end) (o + 1).coerceAtMost(s.lay.text.length) else o; val l = s.lay.getLineForOffset(if (end) (t - 1).coerceAtLeast(0) else t); if (l !in s.pages[i]) return null; val x = if (end && s.lay.getLineForOffset(t) != l) s.lay.getLineRight(l) else s.lay.getPrimaryHorizontal(t); return Offset(x, s.lay.getLineBaseline(l) + s.lay.paint.fontMetrics.descent - s.top(i)) }
    Canvas(modifier.pointerInput(s, i) { awaitEachGesture {
        val d = awaitFirstDown(requireUnconsumed = false); val r = now ?: return@awaitEachGesture; val reach = 30.dp.toPx(); val a = knob(r.first, false); val b = knob(r.last, true)
        val da = a?.let { (it - d.position).getDistance() } ?: 1e9f; val db = b?.let { (it - d.position).getDistance() } ?: 1e9f; if (minOf(da, db) > reach) return@awaitEachGesture; var tail = db <= da; d.consume(); var last = -1
        while (true) { val e = awaitPointerEvent(); val c = e.changes.firstOrNull { it.id == d.id } ?: break; c.consume(); if (!c.pressed) break; val x = now ?: break; val o = at(c.position - Offset(0f, 22.dp.toPx())).coerceIn(0, s.lay.text.length - 1); if (o != last) { last = o; Haptics.tick(ctx); if (tail) { if (o < x.first) { tail = false; set(o..x.first) } else set(x.first..o) } else { if (o > x.last) { tail = true; set(x.last..o) } else set(o..x.last) } } }
    } }.pointerInput(s, i) { var from = Offset.Zero; var far = false
        // 放開手指前晃一下不算拖；真的離開這個字的範圍，才開始多選
        detectDragGesturesAfterLongPress(onDragStart = { from = it; far = false; hold(at(it)) }) { c, _ -> c.consume(); if (!far && (c.position - from).getDistance() > 24.dp.toPx()) far = true; if (far) drag(at(c.position)) } }.semantics { contentDescription = s.text.substring(s.start(i), s.end(i)) }) {
        val top = s.top(i).toFloat(); val bot = s.lay.getLineBottom(s.pages[i].last).toFloat(); val n = s.lay.text.length
        clipRect(-20f, 0f, size.width + 20f, bot - top) { translate(0f, -top) {
            fun glow(a: Int, b: Int, c: Color) { val x = a.coerceIn(0, n); val y = (b + 1).coerceIn(0, n); if (y <= x || y < s.start(i) || x > s.end(i)) return; val pa = android.graphics.Path(); s.lay.getSelectionPath(x, y, pa); drawPath(pa.asComposePath(), c) }
            marks.forEach { m -> if (m.tag == "hl") glow(m.d("a").toIntOrNull() ?: 0, m.d("b").toIntOrNull() ?: 0, hexColor(m.d("color").ifBlank { HLS[0] }).copy(alpha = if (dark) 0.32f else 0.6f)) }
            say?.let { glow(it.first, it.last, p.leaf.copy(alpha = 0.32f)) }; sel?.let { glow(it.first, it.last, p.indigo.copy(alpha = 0.32f)) }
            drawIntoCanvas { s.lay.draw(it.nativeCanvas) }
        } }
        // 寫過筆記的地方，旁邊有一個小點
        marks.forEach { m -> if (m.body.isNotBlank()) { val a = m.d("a").toIntOrNull() ?: 0; if (a in s.start(i) until s.end(i)) { val l = s.lay.getLineForOffset(a); drawCircle(hexColor(m.d("color").ifBlank { HLS[0] }), 4.dp.toPx(), Offset(size.width + 9.dp.toPx(), (s.lay.getLineTop(l) + s.lay.getLineBottom(l)) / 2f - top)) } } }
        sel?.let { r -> listOfNotNull(knob(r.first, false)?.let { it to -1 }, knob(r.last, true)?.let { it to 1 }).forEach { (o, d) -> val q = 7.dp.toPx(); val c = o + Offset(d * q, q); drawCircle(p.indigo, q, c); drawRect(p.indigo, Offset(if (d > 0) o.x else o.x - q, o.y), Size(q, q)) } }
    }
}

@Composable
private fun FindSheet(b: BookText, onClose: () -> Unit, go: (Int, Int) -> Unit) {
    val p = LifaTheme.colors; var q by remember { mutableStateOf("") }; var hits by remember { mutableStateOf<List<Triple<Int, Int, String>>>(emptyList()) }; var busy by remember { mutableStateOf(false) }
    LaunchedEffect(q) { hits = emptyList(); busy=false;val needle=q.trim();if (needle.isEmpty()) return@LaunchedEffect; delay(400); busy = true; hits = withContext(Dispatchers.Default) { val o = ArrayList<Triple<Int, Int, String>>(); for (c in 0 until b.chapters) { val bl = runCatching { b.chapter(c) }.getOrDefault(emptyList()); var at = 0; for (x in bl) { val len = if (x.kind == Block.Kind.IMG) 1 else if (x.kind == Block.Kind.RULE) 5 else x.text.length + (if (x.kind == Block.Kind.LI) 1 else 0); if (x.kind != Block.Kind.IMG) { var i = x.text.indexOf(needle, ignoreCase = true); while (i >= 0 && o.size < 100) { o += Triple(c, RS.bodyOffset(at,x.kind==Block.Kind.LI) + i, "…" + x.text.substring((i - 12).coerceAtLeast(0), (i + needle.length + 26).coerceAtMost(x.text.length)) + "…"); i = x.text.indexOf(needle, i + 1, ignoreCase = true) } }; at = RS.nextOffset(at,len) }; if (o.size >= 100) break }; o }; busy = false }
    TeaSheet(onClose) { Text("在書裡找", style = MaterialTheme.typography.titleLarge, color = p.ink); TeaField(q, { q = it }, "一個字或一句話", Modifier.fillMaxWidth().padding(vertical = 10.dp)); if (busy) Hint("翻書中……") else if (q.isNotBlank()) Hint("找到 ${hits.size}${if (hits.size >= 100) "＋" else ""} 個地方"); LazyColumn(Modifier.fillMaxWidth().height(380.dp)) { itemsIndexed(hits) { _, (c, a, t) -> Column(Modifier.fillMaxWidth().clickable { go(c, a) }.padding(vertical = 10.dp)) { Text(b.name(c), style = MaterialTheme.typography.labelMedium, color = p.ink2); Text(t, style = MaterialTheme.typography.bodyMedium, color = p.ink) } } } }
}
