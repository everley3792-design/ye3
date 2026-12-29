// File: app/src/main/java/app/everley/lifaos/ui/screens/notes/NotePage.kt
package app.everley.lifaos.ui.screens.notes

import app.everley.lifaos.ui.screens.daily.recs
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.util.VelocityTracker
import app.everley.lifaos.audio.VoiceNotes
import app.everley.lifaos.ink.*
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

enum class Tool(val label: String, val icon: String) { PEN("筆", "edit"), ERASE("橡皮擦", "broom"), LASSO("套索", "yarn"), TEXT("文字", "quote"), NOTE("便利貼", "sticker"), TAPE("膠帶", "scroll"), LOOK("看", "eye") }
private val COLORS = listOf("#3A3040", "#5B6BC0", "#3E8FD0", "#2FA39A", "#5BA55B", "#E0A21B", "#E5793A", "#DB4F5C", "#D86FA5", "#8B6BC8", "#8A6A4F", "#FFFDF4")
private val HILITES = listOf("#FFE45C", "#FFB3C7", "#9FE3B0", "#9AD5F5", "#D3B8F5", "#FFC48A")
private val TAPES = listOf("#F9B4C4", "#8FD8C8", "#FFD977", "#B9C6F2", "#D9B38C")

/** 套索剪下來的東西：可以貼到別頁、別本 */
object NoteClip { var items by mutableStateOf<List<NbItem>>(emptyList()) }
internal fun NbItem.fresh(m: Move): NbItem { val id = TimeUtil.newId("k"); return when (val mv = moved(m)) { is InkStroke -> InkStroke(id, mv.pen, mv.color, mv.pts); is NbText -> NbText(id, mv.kind, mv.x, mv.y, mv.w, mv.h, mv.text, mv.size, mv.color); is NbPic -> NbPic(id, mv.ref, mv.x, mv.y, mv.w, mv.h, mv.rot) } }

/** 正在編輯的這一頁：東西、復原、工具、畫面在哪裡 */
class NoteState(val w: Float, val h: Float) {
    val items = mutableStateListOf<NbItem>(); private val undo = ArrayList<List<NbItem>>(); private val redo = ArrayList<List<NbItem>>(); var steps by mutableIntStateOf(0); var redos by mutableIntStateOf(0)
    var dirty by mutableIntStateOf(0)
    var tool by mutableStateOf(Tool.PEN); var pen by mutableStateOf(Pen.BALL); val color = mutableStateMapOf<Pen, String>(); val size = mutableStateMapOf<Pen, Float>(); var stroke by mutableStateOf(false); var ruler by mutableStateOf(false); var tape by mutableStateOf(TAPES[0]); var note by mutableStateOf("#FFE9A0")
    var zoom by mutableFloatStateOf(0f); var pan by mutableStateOf(Offset.Zero); var fit = 1f; var view = IntSize.Zero
    val sel = mutableStateListOf<String>(); var move by mutableStateOf<Move?>(null)
    var live: Ink.Live? = null; var shape by mutableStateOf<InkStroke?>(null); var lasso by mutableStateOf<List<Offset>>(emptyList()); var tick by mutableIntStateOf(0); var rub by mutableStateOf<Offset?>(null)
    fun ink(p: Pen = pen) = color[p] ?: if (p == Pen.HILITE) HILITES[0] else COLORS[0]
    fun wide(p: Pen = pen) = size[p] ?: (p.thin + (p.thick - p.thin) * (if (p == Pen.HILITE) 0.35f else 0.22f))
    fun mark() { undo += items.toList(); if (undo.size > 80) undo.removeAt(0); redo.clear(); steps = undo.size; redos = 0 }
    fun set(l: List<NbItem>) { items.clear(); items.addAll(l); dirty++; tick++ }
    fun undo() { if (undo.isEmpty()) return; redo += items.toList(); sel.clear(); set(undo.removeAt(undo.size - 1)); steps = undo.size; redos = redo.size }
    fun redo() { if (redo.isEmpty()) return; undo += items.toList(); sel.clear(); set(redo.removeAt(redo.size - 1)); steps = undo.size; redos = redo.size }
    fun put(i: NbItem) { items += i; dirty++; tick++ }
    fun swap(id: String, i: NbItem?) { val k = items.indexOfFirst { it.id == id }; if (k >= 0) { if (i == null) items.removeAt(k) else items[k] = i; dirty++; tick++ } }
    fun page(o: Offset) = Offset((o.x - pan.x) / zoom, (o.y - pan.y) / zoom)
    fun screen(o: Offset) = Offset(o.x * zoom + pan.x, o.y * zoom + pan.y)
    fun clampPan(p: Offset): Offset { val pw = w * zoom; val ph = h * zoom; val m = 60f; fun one(v: Float, size: Float, vw: Float): Float { return if (size <= vw - m) (vw - size) / 2 else v.coerceIn(vw - size - m * 3, m) }
        return Offset(one(p.x, pw, view.width.toFloat()), if (ph <= view.height - m) p.y.coerceIn(m, (view.height - ph).coerceAtLeast(m)) else p.y.coerceIn(view.height - ph - m * 4, m)) }
    fun zoomTo(k: Float, c: Offset) { val z = k.coerceIn(fit * 0.5f, fit * 9f); val q = page(c); zoom = z; pan = clampPan(Offset(c.x - q.x * z, c.y - q.y * z)) }
}

/**
 * 一頁筆記。一根手指寫，兩根手指移動和放大；兩根手指點一下復原、三根手指點一下重做。
 * 畫完圖形停著不放，它會自己變整齊。
 */
@Composable
fun NotePage(vm: LifaViewModel, page: RecordEntity, title: String, onClose: () -> Unit, onTurn: (Int) -> Unit, onExport: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope()
    val st = remember(page.id) { NoteState(1000f, app.everley.lifaos.data.content.NotePersistence.pageHeight(page.d("h"))) }
    var ready by remember(page.id) { mutableStateOf(false) }
    var lastSaved by remember(page.id){mutableIntStateOf(0)}
    var saveError by remember(page.id){mutableStateOf("")}
    var loadError by remember(page.id){mutableStateOf(false)}
    var navigating by remember(page.id){mutableStateOf(false)}
    val penR = vm.recs("meta").firstOrNull { it.id == "penset" } ?: RecordEntity("penset", "meta"); val favs = penR.d("fav").split(";").filter { it.isNotBlank() }; val top = penR.d("top") == "1"; fun pref(k: String, v: String) { vm.exec { save((database.recordDao().getById("penset") ?: RecordEntity("penset", "meta")).with(k to v)) } }
    // 上次用的筆、顏色和粗細都記得
    LaunchedEffect(page.id, penR.data.isEmpty()) { penR.d("last").split(",").takeIf { it.size == 3 }?.let { a -> runCatching { Pen.valueOf(a[0]) }.getOrNull()?.let { x -> st.pen = x; st.color[x] = a[1]; a[2].toFloatOrNull()?.let { st.size[x] = it } } } }
    DisposableEffect(page.id) { onDispose { pref("last", "${st.pen.name},${st.ink()},${st.wide()}") } }
    LaunchedEffect(page.id) {
        try{val items=NoteStore.load(vm,page.id);st.items.clear();st.items.addAll(items);st.tick++;ready=true}
        catch(e:kotlinx.coroutines.CancellationException){throw e}
        catch(e:Exception){loadError=true}
    }
    // 停筆不到一秒就存一次；離開再存一次
    val latest by rememberUpdatedState(page)
    LaunchedEffect(page.id,st.dirty,ready,navigating){
        if(ready&&!navigating&&st.dirty>lastSaved){
            delay(350);val revision=st.dirty
            try{if(NoteStore.flush(vm,latest,st.items.toList())){lastSaved=revision;saveError=""}}
            catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(e:Exception){saveError="存檔沒有完成，仍保留畫面上的內容。"}
        }
    }
    var edit by remember { mutableStateOf<NbText?>(null) }; var pad by remember { mutableStateOf(false) }; var colors by remember { mutableStateOf(false) }; var task by remember { mutableStateOf("") }; var stick by remember { mutableStateOf(false) }
    // 錄音
    val rec by VoiceNotes.recording.collectAsStateWithLifecycle(); val playing by VoiceNotes.playing.collectAsStateWithLifecycle(); var pos by remember { mutableIntStateOf(-1) }
    LaunchedEffect(playing) { while (playing.isNotEmpty()) { pos = VoiceNotes.position(); delay(80) }; pos = -1 }
    val voices = page.d("voice").split(",").filter { it.isNotBlank() }
    fun at() = if (rec) VoiceNotes.elapsedMs().toInt() else -1
    val mic = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok -> if (ok) { VoiceNotes.start(); SoundFx.play(Cue.ON) } else LifaMessenger.banner("沒有麥克風權限就不能邊錄邊寫", title, "mic") }
    /** 錄好了：剛剛寫的每一筆都對到這段錄音 */
    fun wrap(): String? { val g = VoiceNotes.stop() ?: return null; st.set(st.items.map { i -> if (i.rec != "cur") i else when (i) { is InkStroke -> InkStroke(i.id, i.pen, i.color, i.pts, i.at, g.first, i.fill); is NbText -> NbText(i.id, i.kind, i.x, i.y, i.w, i.h, i.text, i.size, i.color, i.at, g.first, i.open); is NbPic -> NbPic(i.id, i.ref, i.x, i.y, i.w, i.h, i.rot, i.at, g.first) } }); NoteStore.save(vm, latest, st.items.toList(), g.first); return g.first }
    fun record() { if(!ready||navigating)return;if (rec) { wrap(); SoundFx.play(Cue.OFF) } else if (androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) { VoiceNotes.start(); SoundFx.play(Cue.ON) } else mic.launch(android.Manifest.permission.RECORD_AUDIO) }
    // 錄到一半翻頁或收起來：先把錄音收好，不會不見
    DisposableEffect(page.id) { onDispose { if(ready&&VoiceNotes.recording.value)wrap(); if(ready&&st.dirty>lastSaved)NoteStore.save(vm,latest,st.items.toList());VoiceNotes.stopPlay() } }
    fun flushThen(action:()->Unit){
        if(navigating)return
        if(!ready){action();return}
        navigating=true
        co.launch{
            val voice=if(VoiceNotes.recording.value)wrap().orEmpty() else ""
            try{
                val revision=st.dirty
                if(st.dirty>lastSaved||voice.isNotBlank()){
                    if(!NoteStore.flush(vm,latest,st.items.toList(),voice)){saveError="這一頁未能更新；請先不要關閉。";navigating=false;return@launch}
                    lastSaved=revision
                }
                saveError="";navigating=false;action()
            }catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(e:Exception){saveError="存檔沒有完成，仍保留畫面上的內容。";navigating=false}
        }
    }
    val pick = rememberRawPick { ref -> co.launch { val b = withContext(Dispatchers.IO) { PicStore.decode(ref, 480) }; val r = if (b != null) b.height / b.width.toFloat() else 1f; val c = st.page(Offset(st.view.width / 2f, st.view.height / 2.6f)); val w = 460f; st.mark(); val i = NbPic(TimeUtil.newId("i"), ref, c.x - w / 2, c.y - w * r / 2, w, w * r, 0f, at(), if (rec) "cur" else ""); st.put(i); st.tool = Tool.LASSO; st.sel.clear(); st.sel += i.id } }
    Dialog({ flushThen(onClose) }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnClickOutside = false)) {
        BarsTone(p.isDark); HoldPopups()
        Column(Modifier.fillMaxSize().background(p.mix(p.ink, if (p.isDark) 0.06f else 0.1f)).statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconCircleButton("back", "收起來", {flushThen(onClose)}, size = 44.dp)
                Column(Modifier.weight(1f)) { Text(page.title.ifBlank { title }, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(if (rec) "正在錄音，寫下的每一筆都記得時間" else if(loadError)"無法讀取原稿" else if(saveError.isNotBlank())"尚未完成存檔" else if(navigating||st.dirty>lastSaved)"儲存中…" else if(st.dirty>0)"已儲存" else title, style = MaterialTheme.typography.labelSmall, color = p.ink2, maxLines = 1) }
                IconCircleButton("undo", "復原", { st.undo(); SoundFx.play(Cue.UNDO) }, size = 42.dp, tint = if (st.steps > 0) p.ink else p.ink3); IconCircleButton("undo", "重做", { st.redo() }, Modifier.graphicsLayer { scaleX = -1f }, size = 42.dp, tint = if (st.redos > 0) p.ink else p.ink3)
                IconCircleButton(if (rec) "stop" else "mic", if (rec) "停止錄音" else "邊錄音邊寫", { record() }, size = 42.dp, background = if (rec) p.coral else p.surface); IconCircleButton("download", "匯出", {if(ready)flushThen(onExport)}, size = 42.dp)
            }
            if (voices.isNotEmpty() && !rec) Row(Modifier.sideScroll().padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { voices.forEachIndexed { i, v -> Chip("錄音 ${i + 1}" + if (playing == v) "　${pos.coerceAtLeast(0) / 1000 / 60}:${"%02d".format(pos.coerceAtLeast(0) / 1000 % 60)}" else "", playing == v, { VoiceNotes.toggle(v); st.tool = Tool.LOOK }, icon = if (playing == v) "stop" else "play") }; if (playing.isNotEmpty()) Hint("點筆跡，聲音會跳到寫那個字的時候", Modifier.align(Alignment.CenterVertically)) }
            val bar: @Composable () -> Unit = { ToolBar(st, favs, top, { l -> pref("fav", l.joinToString(";")) }, { pref("top", if (top) "" else "1") }, { colors = true }, { pick() }, { stick = true }, pad) { pad = !pad; if (pad) st.tool = Tool.PEN } }
            if (top&&ready&&!navigating) bar()
            Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                val nowAt: Pair<String, Int>? = if (playing.isNotEmpty() && pos >= 0) Pair(playing, pos) else null
                if(ready&&!navigating)PageCanvas(st, page, nowAt, { at() }, rec, { d -> flushThen{onTurn(d)} }, { edit = it }, { i -> if (i.rec.isNotBlank() && i.rec != "cur" && i.at >= 0) { if (VoiceNotes.playing.value != i.rec) VoiceNotes.toggle(i.rec); VoiceNotes.seek(i.at - 600); Haptics.tap(ctx) } })
                if(ready&&!navigating)SelectionBox(st) { task = it }
                if(!ready||navigating)Text(if(loadError)"原稿讀取失敗，沒有覆蓋原本內容。" else if(navigating)"儲存中…" else "打開中……",color=p.ink2,modifier=Modifier.align(Alignment.Center))
                if(saveError.isNotBlank())Text(saveError,color=p.ink,modifier=Modifier.align(Alignment.TopCenter).padding(10.dp).background(p.surface).padding(8.dp))
                Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp).clip(RoundedCornerShape(50)).background(p.surface.copy(alpha = 0.92f)).padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "上一頁", {flushThen{onTurn(-1)}}, size = 40.dp); Text("${(st.zoom / st.fit.coerceAtLeast(0.01f) * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, fontFamily = Fredoka, color = p.ink2, modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClickLabel = "回到整頁") { st.zoom = st.fit; st.pan = st.clampPan(Offset.Zero) }.padding(8.dp)); IconCircleButton("play", "下一頁", {flushThen{onTurn(1)}}, size = 40.dp) }
            }
            if (pad) EasyPad(st, page, { at() }, rec) { pad = false }
            if (!top&&ready&&!navigating) bar()
        }
        if (colors) InkSheet(st) { colors = false }
        if (stick) TeaSheet({ stick = false }) {
            Text("貼紙", style = MaterialTheme.typography.titleLarge, color = p.ink)
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(androidx.compose.foundation.lazy.grid.GridCells.Fixed(5), Modifier.fillMaxWidth().height(420.dp).padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val l = app.everley.lifaos.data.content.StickerBook.DEX
                items(l.size) { i -> val a = "art:dex/${l[i]}"; DieCut(a, 62.dp, Modifier.clickable(onClickLabel = "貼上") { val c = st.page(Offset(st.view.width / 2f, st.view.height / 2.6f)); st.mark(); val x = NbPic(TimeUtil.newId("i"), a, c.x - 90f, c.y - 90f, 180f, 180f, 0f, at(), if (rec) "cur" else ""); st.put(x); st.tool = Tool.LASSO; st.sel.clear(); st.sel += x.id; stick = false; SoundFx.play(Cue.STAMP) }) }
            }
        }
        edit?.let { t -> TextSheet(t, st.items.any { it.id == t.id }, { edit = null }, { st.mark(); st.swap(t.id, null); edit = null }) { n -> st.mark(); val lay = InkPaint.layout(n); val f = n.copy(h = if (n.kind == "note") maxOf(n.h, lay.height + 56f) else lay.height.toFloat().coerceAtLeast(n.size * 1.3f)); if (st.items.any { it.id == n.id }) st.swap(n.id, f) else st.put(f); edit = null } }
        if (task.isNotBlank()) TaskSheet(vm, task) { task = "" }
    }
}

/** 畫布本體。底下是寫好的（只有改變時才重畫），上面是正在寫的那一筆。 */
@Composable
private fun PageCanvas(st: NoteState, page: RecordEntity, now: Pair<String, Int>?, at: () -> Int, rec: Boolean, onTurn: (Int) -> Unit, onEdit: (NbText) -> Unit, onSeek: (NbItem) -> Unit) {
    val ctx = LocalContext.current; val co = rememberCoroutineScope(); val p = LifaTheme.colors
    val paper = runCatching { Paper.valueOf(page.tag) }.getOrDefault(Paper.BLANK); val pdf = page.d("pdf"); val isRec by rememberUpdatedState(rec); val edit by rememberUpdatedState(onEdit); val seek by rememberUpdatedState(onSeek)
    var back by remember(page.id) { mutableStateOf<Bitmap?>(null) }; LaunchedEffect(page.id) { if (pdf.isNotBlank()) back = withContext(Dispatchers.IO) { Docs.page(pdf, page.d("pdfi").toIntOrNull() ?: 0, 1500) } }
    val pics = remember(page.id) { mutableStateMapOf<String, Bitmap>() }
    LaunchedEffect(st.tick) { st.items.filterIsInstance<NbPic>().forEach { i -> if (i.ref !in pics) withContext(Dispatchers.IO) { PicStore.decode(i.ref, 1440) }?.let { pics[i.ref] = it.asAndroidBitmap() } } }
    // 拉過頁底或頁頂再放手，就翻到下一頁、上一頁
    val turn by rememberUpdatedState(onTurn); var over by remember(page.id) { mutableFloatStateOf(0f) }
    fun pull(dy: Float, raw: Float) { val lo = st.clampPan(Offset(st.pan.x, -1e9f)).y; val hi = st.clampPan(Offset(st.pan.x, 1e9f)).y; if (raw <= lo && dy < 0 || raw >= hi && dy > 0 || over != 0f) { val was = over; over = (over + dy).let { if (was < 0) it.coerceAtMost(0f) else if (was > 0) it.coerceAtLeast(0f) else it }; if (abs(was) < 210f && abs(over) >= 210f) Haptics.stamp(ctx) } }
    fun release(): Boolean { val o = over; over = 0f; if (abs(o) >= 210f) { turn(if (o < 0) 1 else -1); return true }; return false }
    val fling = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    Canvas(Modifier.fillMaxSize().onSizeChanged { s -> st.view = s; val f = (s.width - 24f) / st.w; if (st.zoom == 0f || abs(st.zoom - st.fit) < 0.001f) { st.fit = f; st.zoom = f; st.pan = st.clampPan(Offset(12f, 12f)) } else st.fit = f }.semantics { contentDescription = "筆記頁面" }.pointerInput(page.id) {
        awaitEachGesture {
            val d = awaitFirstDown(requireUnconsumed = false); d.consume(); co.launch { fling.stop() }
            val t0 = d.uptimeMillis; val start = d.position; var moved = 0f; var mode = 0; var fingers = 1; var last = d.position; var prevC = Offset.Zero; var prevD = 0f; val vt = VelocityTracker(); var marked = false
            val stylus = d.type == PointerType.Stylus || d.type == PointerType.Eraser
            val q0 = st.page(d.position); var holdAt = d.uptimeMillis; var tidied = false; var grabbed = false; var strokeCut = false
            fun begin() { when (st.tool) { Tool.PEN -> { st.sel.clear(); st.live = Ink.Live(st.pen, st.ink(), st.wide()).also { it.add(q0.x, q0.y, d.uptimeMillis, if (stylus) d.pressure else -1f) }; st.tick++ }; Tool.LASSO, Tool.TAPE -> { st.sel.clear(); st.lasso = listOf(q0) }; else -> Unit } }
            fun rub(o: Offset) { val q = st.page(o); st.rub = o; val r = 26f / (st.zoom / st.fit).coerceAtLeast(0.5f); val l = st.items.toList(); var ch = false; val out = ArrayList<NbItem>(l.size)
                for (i in l) { if (i !is InkStroke) { out += i; continue }; val b = i.box(); if (q.x < b[0] - r || q.x > b[2] + r || q.y < b[1] - r || q.y > b[3] + r) { out += i; continue }; if (st.stroke) { if (i.dist(q.x, q.y) < r) ch = true else out += i } else { val s = i.split(q.x, q.y, r) { TimeUtil.newId("k") }; if (s != null) { ch = true; out.addAll(s) } else out.add(i) } }
                if (ch) { if (!marked) { st.mark(); marked = true }; st.set(out); if (!strokeCut) { strokeCut = true; SoundFx.play(Cue.BROOM, gain = 0.4f) } } }
            begin(); if (st.tool == Tool.ERASE) rub(d.position)
            while (true) {
                // 筆停著不動：看看是不是圖形
                val e = if (mode == 0 && st.tool == Tool.PEN && !tidied && st.pen != Pen.HILITE) withTimeoutOrNull(90) { awaitPointerEvent() } else awaitPointerEvent()
                if (e == null) { val lv = st.live; if (lv != null && lv.size > 9 && android.os.SystemClock.uptimeMillis() - holdAt > 430) { tidied = true; Ink.tidy(InkStroke("x", st.pen, st.ink(), lv.raw()))?.let { st.shape = it; Haptics.stamp(ctx); SoundFx.play(Cue.POP, 1.2f, 0.6f) } ; if (st.shape == null) tidied = false; holdAt = android.os.SystemClock.uptimeMillis() + 100_000 }; continue }
                val on = e.changes.filter { it.pressed }; fingers = maxOf(fingers, on.size)
                if (mode != 2 && on.size >= 2 && !stylus && (d.uptimeMillis + 260 > e.changes[0].uptimeMillis || moved < 22f || st.tool == Tool.LOOK)) { mode = 2; st.live = null; st.shape = null; st.lasso = emptyList(); st.rub = null; st.tick++; prevC = Offset.Zero }
                if (mode == 2) {
                    if (on.size >= 2) { val c = Offset(on.sumOf { it.position.x.toDouble() }.toFloat() / on.size, on.sumOf { it.position.y.toDouble() }.toFloat() / on.size); val dd = hypot(on[0].position.x - on[1].position.x, on[0].position.y - on[1].position.y)
                        if (prevC != Offset.Zero && prevD > 10f && on.size == e.changes.size) { val k = dd / prevD; moved += (c - prevC).getDistance() + abs(dd - prevD); val dy = c.y - prevC.y; if (abs(k - 1f) < 0.02f) pull(dy, st.pan.y + dy); st.pan = st.pan + (c - prevC); st.zoomTo(st.zoom * k, c); vt.addPosition(e.changes[0].uptimeMillis, c) }; prevC = c; prevD = dd } else prevC = Offset.Zero
                    e.changes.forEach { it.consume() }; if (on.isEmpty()) break else continue
                }
                val ch = e.changes.firstOrNull { it.id == d.id } ?: break; val step = (ch.position - last).getDistance(); moved += step; if (step > 1.6f) holdAt = ch.uptimeMillis
                if (ch.pressed) when (st.tool) {
                    Tool.PEN -> if (!tidied) { val lv = st.live; if (lv != null) { if (st.ruler) { val q = st.page(ch.position); var a = atan2(q.y - q0.y, q.x - q0.x); val sn = Math.round(a / (Math.PI.toFloat() / 12)) * (Math.PI.toFloat() / 12); if (abs(a - sn) < 0.07f) a = sn; val l = hypot(q.x - q0.x, q.y - q0.y); st.shape = InkStroke("x", st.pen, st.ink(), FloatArray(36) { i -> val k = (i / 3) / 11f; when (i % 3) { 0 -> q0.x + kotlin.math.cos(a) * l * k; 1 -> q0.y + kotlin.math.sin(a) * l * k; else -> st.wide() } }) } else { ch.historical.forEach { hc -> val q = st.page(hc.position); lv.add(q.x, q.y, hc.uptimeMillis, if (stylus) ch.pressure else -1f) }; val q = st.page(ch.position); lv.add(q.x, q.y, ch.uptimeMillis, if (stylus) ch.pressure else -1f) }; st.tick++ } }
                    Tool.ERASE -> rub(ch.position)
                    Tool.LASSO -> st.lasso = st.lasso + st.page(ch.position)
                    Tool.TAPE -> st.lasso = listOf(q0, st.page(ch.position))
                    Tool.LOOK -> { grabbed = true; vt.addPosition(ch.uptimeMillis, ch.position); val dm = ch.position - last; pull(dm.y, st.pan.y + dm.y); st.pan = st.clampPan(st.pan + dm) }
                    else -> Unit
                }
                last = ch.position; ch.consume(); if (!ch.pressed) break
            }
            st.rub = null
            if ((mode == 2 || st.tool == Tool.LOOK) && release()) return@awaitEachGesture
            if (mode == 2) { if (moved < 26f && android.os.SystemClock.uptimeMillis() - t0 < 320) { if (fingers == 2) { st.undo(); SoundFx.play(Cue.UNDO) } else { st.redo() }; Haptics.tick(ctx) } else { val v = vt.calculateVelocity(); co.launch { fling.snapTo(st.pan); fling.animateDecay(Offset(v.x, v.y), exponentialDecay(2.2f)) { st.pan = st.clampPan(value) } } }; return@awaitEachGesture }
            val q = st.page(last); val tap = moved < 12f
            when (st.tool) {
                Tool.PEN -> { val lv = st.live; val sh = st.shape; st.live = null; st.shape = null; if (lv != null) { st.mark(); val r = if (isRec) "cur" else ""; st.put(if (sh != null) InkStroke(TimeUtil.newId("k"), sh.pen, sh.color, sh.pts, at(), r) else lv.end(q.x, q.y, TimeUtil.newId("k"), at(), r)) } }
                Tool.LASSO -> { val poly = st.lasso; st.lasso = emptyList(); st.sel.clear(); if (tap) st.items.lastOrNull { i -> i !is InkStroke && i.box().let { b -> q.x in b[0]..b[2] && q.y in b[1]..b[3] } || i is InkStroke && i.dist(q.x, q.y) < 14f }?.let { st.sel += it.id; Haptics.tap(ctx) } else { st.sel.addAll(Ink.caught(st.items, poly.map { it.x to it.y })); if (st.sel.isNotEmpty()) { SoundFx.play(Cue.PICK); Haptics.stamp(ctx) } } }
                Tool.TAPE -> { st.lasso = emptyList(); val a = minOf(q0.x, q.x); val b = maxOf(q0.x, q.x); if (b - a > 24f) { st.mark(); st.put(NbText(TimeUtil.newId("t"), "tape", a, q0.y - 24f, b - a, 48f, "", 0f, st.tape, at(), if (isRec) "cur" else "")); SoundFx.play(Cue.CUT, 1.3f, 0.6f) } else st.items.lastOrNull { it is NbText && it.kind == "tape" && it.box().let { bx -> q.x in bx[0]..bx[2] && q.y in bx[1]..bx[3] } }?.let { st.swap(it.id, (it as NbText).copy(open = !it.open)); SoundFx.play(Cue.FLIP) } }
                Tool.TEXT, Tool.NOTE -> if (tap) { val hit = st.items.lastOrNull { it is NbText && it.kind != "tape" && it.box().let { b -> q.x in b[0]..b[2] && q.y in b[1]..b[3] } } as? NbText; edit(hit ?: if (st.tool == Tool.NOTE) NbText(TimeUtil.newId("t"), "note", (q.x - 150f).coerceIn(10f, st.w - 320f), q.y - 40f, 310f, 230f, "", 32f, st.note, at(), if (isRec) "cur" else "") else NbText(TimeUtil.newId("t"), "text", q.x.coerceAtMost(st.w - 260f), q.y - 24f, (st.w - q.x - 40f).coerceIn(240f, 860f), 60f, "", 38f, st.ink(Pen.BALL), at(), if (isRec) "cur" else "")) }
                Tool.LOOK -> if (tap) { val t = st.items.lastOrNull { it is NbText && it.box().let { b -> q.x in b[0]..b[2] && q.y in b[1]..b[3] } } as? NbText; if (t?.kind == "tape") { st.swap(t.id, t.copy(open = !t.open)); SoundFx.play(Cue.FLIP) } else (st.items.lastOrNull { it.rec.isNotBlank() && (it is InkStroke && it.dist(q.x, q.y) < 22f || it !is InkStroke && it.box().let { b -> q.x in b[0]..b[2] && q.y in b[1]..b[3] }) })?.let { seek(it) } } else { val v = vt.calculateVelocity(); co.launch { fling.snapTo(st.pan); fling.animateDecay(Offset(v.x, v.y), exponentialDecay(2.2f)) { st.pan = st.clampPan(value) } } }
                Tool.ERASE -> Unit
            }
            st.tick++
        }
    }) {
        st.tick; if (st.zoom == 0f) return@Canvas
        val skip = if (st.move != null) st.sel.toSet() else emptySet()
        withTransform({ translate(st.pan.x, st.pan.y); scale(st.zoom, st.zoom, Offset.Zero) }) {
            drawRoundRect(Color.Black, Offset(4f, 8f), Size(st.w, st.h), CornerRadius(14f), alpha = 0.12f)
            clipRect(0f, 0f, st.w, st.h) {
                drawIntoCanvas { c -> val n = c.nativeCanvas; if (pdf.isNotBlank()) { n.drawColor(-1); back?.let { n.drawBitmap(it, null, android.graphics.RectF(0f, 0f, st.w, st.h), null) } } else InkPaint.paper(n, paper, st.w, st.h, page.d("bg").ifBlank { "#FFFDF6" }); InkPaint.items(n, st.items, now, skip) { pics[it] }
                    st.move?.let { m -> InkPaint.items(n, st.items.filter { it.id in skip }.map { it.moved(m) }) { pics[it] } } }
                st.shape?.let { s -> drawIntoCanvas { InkPaint.stroke(it.nativeCanvas, s) } } ?: st.live?.let { lv -> if (lv.size > 0) drawIntoCanvas { InkPaint.stroke(it.nativeCanvas, InkStroke("live", lv.pen, lv.color, lv.raw())) } }
                if (st.lasso.size > 1) { if (st.tool == Tool.TAPE) { val a = st.lasso.first(); val b = st.lasso.last(); drawRoundRect(hexColor(st.tape), Offset(minOf(a.x, b.x), a.y - 24f), Size(abs(b.x - a.x), 48f), CornerRadius(5f), alpha = 0.7f) } else { val pa = Path().apply { moveTo(st.lasso[0].x, st.lasso[0].y); st.lasso.drop(1).forEach { lineTo(it.x, it.y) } }; drawPath(pa, p.indigo, alpha = 0.1f); drawPath(pa, p.indigo, style = Stroke(3f / st.zoom * 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f / st.zoom, 10f / st.zoom)))) } }
            }
        }
        if (over != 0f) { val k = (abs(over) / 210f).coerceAtMost(1f); val y = if (over < 0) size.height - 90.dp.toPx() else 34.dp.toPx(); drawCircle(if (k >= 1f) p.star else p.surface, 22.dp.toPx() * (0.7f + 0.3f * k), Offset(size.width / 2, y)); drawArc(p.ink, -90f, 360f * k, false, Offset(size.width / 2 - 14.dp.toPx(), y - 14.dp.toPx()), Size(28.dp.toPx(), 28.dp.toPx()), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)) }
        st.rub?.let { drawCircle(Color.White, 26f * st.fit, it, alpha = 0.5f); drawCircle(p.ink2, 26f * st.fit, it, style = Stroke(2.dp.toPx())) }
    }
}

/** 選起來的東西外面那個框：拖著走、拉角落放大、轉、改顏色、複製、刪掉 */
@Composable
private fun BoxScope.SelectionBox(st: NoteState, onTask: (String) -> Unit) {
    if (st.sel.isEmpty() || st.tool != Tool.LASSO) return
    val p = LifaTheme.colors; val ctx = LocalContext.current; st.tick
    val l = st.items.filter { it.id in st.sel }; val b = Ink.bounds(l) ?: return; val a = st.screen(Offset(b[0], b[1])); val z = st.screen(Offset(b[2], b[3])); val m = st.move
    var k by remember { mutableFloatStateOf(1f) }; var r by remember { mutableFloatStateOf(0f) }; var o by remember { mutableStateOf(Offset.Zero) }
    val cx = (b[0] + b[2]) / 2; val cy = (b[1] + b[3]) / 2; val d = LocalDensity.current; val pad = 10.dp
    fun push() { st.move = Move(o.x / st.zoom, o.y / st.zoom, k, r, cx, cy); st.tick++ }
    fun drop() { val mv = st.move ?: return; st.mark(); st.move = null; k = 1f; r = 0f; o = Offset.Zero; st.set(st.items.map { if (it.id in st.sel) it.moved(mv) else it }); SoundFx.play(Cue.DROP, gain = 0.6f); Haptics.tick(ctx) }
    val w = with(d) { (z.x - a.x).toDp() + pad * 2 }; val h = with(d) { (z.y - a.y).toDp() + pad * 2 }
    Box(Modifier.offset { IntOffset((a.x + o.x - pad.toPx()).toInt(), (a.y + o.y - pad.toPx()).toInt()) }.size(w.coerceAtLeast(44.dp), h.coerceAtLeast(44.dp)).graphicsLayer { scaleX = k; scaleY = k; rotationZ = r }.drawBehind { drawRoundRect(p.indigo, style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 11f))), cornerRadius = CornerRadius(14.dp.toPx())) }.pointerInput(st.sel.toList()) { detectDragGestures(onDragEnd = { drop() }) { c, x -> c.consume(); o += Offset(x.x, x.y) * k; push() } }) {
        Box(Modifier.align(Alignment.BottomEnd).offset(16.dp, 16.dp).size(40.dp).clip(CircleShape).background(p.surface).border(2.dp, p.indigo, CircleShape).pointerInput(st.sel.toList()) { detectDragGestures(onDragEnd = { drop() }) { c, x -> c.consume(); k = (k * (1f + (x.x + x.y) / (size.width * 7f))).coerceIn(0.2f, 6f); push() } }, contentAlignment = Alignment.Center) { Text("⤡", style = MaterialTheme.typography.titleLarge, color = p.ink) }
        if (l.none { it is NbText }) Box(Modifier.align(Alignment.TopStart).offset((-16).dp, (-16).dp).size(40.dp).clip(CircleShape).background(p.surface).border(2.dp, p.indigo, CircleShape).pointerInput(st.sel.toList()) { detectDragGestures(onDragEnd = { drop() }) { c, x -> c.consume(); r += x.x * 0.5f - x.y * 0.5f; if (abs(r % 90f) < 2f) Haptics.tick(ctx); push() } }, contentAlignment = Alignment.Center) { LifaIcon("refresh", "旋轉", size = 20.dp) }
    }
    if (m == null) Row(Modifier.align(Alignment.TopCenter).padding(8.dp).sideScroll().clip(RoundedCornerShape(26.dp)).background(p.surface).padding(horizontal = 8.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        COLORS.take(8).forEach { c -> Box(Modifier.size(28.dp).clip(CircleShape).background(hexColor(c)).clickable(onClickLabel = "換顏色") { st.mark(); st.set(st.items.map { i -> if (i.id !in st.sel) i else when (i) { is InkStroke -> InkStroke(i.id, i.pen, c, i.pts, i.at, i.rec, i.fill); is NbText -> if (i.kind == "text") i.copy(color = c) else i; else -> i } }) }) }
        Chip("剪下", false, { NoteClip.items = l; st.mark(); st.set(st.items.filter { it.id !in st.sel }); st.sel.clear(); SoundFx.play(Cue.CUT); LifaMessenger.banner("剪下來了，到別頁按「貼上」", "筆記本", "copy") }); Chip("拷貝到別頁", false, { NoteClip.items = l; SoundFx.play(Cue.POP); LifaMessenger.banner("拷貝好了，到別頁按「貼上」", "筆記本", "copy") })
        Chip("多一份", false, { st.mark(); val n = l.map { it.fresh(Move(34f, 34f)) }; st.set(st.items + n); st.sel.clear(); st.sel.addAll(n.map { it.id }); SoundFx.play(Cue.POP) })
        Chip("移到最上面", false, { st.mark(); st.set(st.items.filter { it.id !in st.sel } + l); SoundFx.play(Cue.TURN) }); Chip("移到最下面", false, { st.mark(); st.set(l + st.items.filter { it.id !in st.sel }); SoundFx.play(Cue.TURN) })
        if (Ink.words(l).isNotBlank()) Chip("變成任務", false, { onTask(Ink.words(l)) }, icon = "stamp")
        Chip("刪掉", false, { st.mark(); st.set(st.items.filter { it.id !in st.sel }); st.sel.clear(); SoundFx.play(Cue.DELETE) }, icon = "trash")
    }
}

@Composable
private fun ToolBar(st: NoteState, favs: List<String>, top: Boolean, onFavs: (List<String>) -> Unit, onSide: () -> Unit, onColor: () -> Unit, onPic: () -> Unit, onSticker: () -> Unit, pad: Boolean, onPad: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val shape = if (top) RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp) else RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    var small by rememberSaveable { mutableStateOf(false) }; var pull by remember { mutableFloatStateOf(0f) }
    Column(Modifier.fillMaxWidth().clip(shape).background(p.surface).then(if (top) Modifier else Modifier.navigationBarsPadding()).padding(top = if (top) 8.dp else 0.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // 把手：往外拉收成一條，往裡拉打開；點一下換到上面或下面
        val grip: @Composable () -> Unit = { Box(Modifier.fillMaxWidth().height(20.dp).pointerInput(top) { detectVerticalDragGestures(onDragStart = { pull = 0f }, onDragEnd = { if (abs(pull) > 24f) { small = (pull > 0) != top; SoundFx.play(Cue.SHEET_DOWN, gain = 0.5f); Haptics.tap(ctx) } }) { c, d -> c.consume(); pull += d } }.clickable(onClickLabel = if (top) "工具列放到下面" else "工具列放到上面") { onSide() }, contentAlignment = Alignment.Center) { Box(Modifier.width(44.dp).height(5.dp).clip(CircleShape).background(p.line)) } }
        if (!top) grip()
        // 常用的筆：點一下就換過去，按住拿掉
        Row(Modifier.sideScroll().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            favs.forEach { f -> val a = f.split(","); val x = runCatching { Pen.valueOf(a[0]) }.getOrNull() ?: return@forEach; val w = a.getOrNull(2)?.toFloatOrNull() ?: x.thin; val on = st.tool == Tool.PEN && st.pen == x && st.ink() == a[1] && abs(st.wide() - w) < 0.3f
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(16.dp)).background(if (on) p.sel else p.surface2).combinedClickable(onClickLabel = "換成這支筆", onLongClickLabel = "拿掉這支筆", onLongClick = { onFavs(favs - f); SoundFx.play(Cue.DELETE, gain = 0.5f) }) { st.tool = Tool.PEN; st.sel.clear(); st.pen = x; st.color[x] = a[1]; st.size[x] = w; SoundFx.play(Cue.PICK) }, contentAlignment = Alignment.Center) { Canvas(Modifier.size(30.dp)) { val k = ((w - x.thin) / (x.thick - x.thin).coerceAtLeast(0.1f)).coerceIn(0f, 1f); val q = Path().apply { moveTo(size.width * 0.08f, size.height * 0.72f); cubicTo(size.width * 0.3f, size.height * 0.05f, size.width * 0.6f, size.height * 1.1f, size.width * 0.92f, size.height * 0.3f) }; drawPath(q, hexColor(a[1]), alpha = if (x == Pen.HILITE) 0.5f else 1f, style = Stroke((3f + k * 9f).dp.toPx() * 0.6f, cap = StrokeCap.Round)) } } }
            val me = "${st.pen.name},${st.ink()},${st.wide()}"; if (st.tool == Tool.PEN && me !in favs && favs.size < 10) Chip("把這支留下來", false, { onFavs(favs + me); SoundFx.play(Cue.STAMP) }, icon = "pin")
            if (NoteClip.items.isNotEmpty()) Chip("貼上", false, { val b = Ink.bounds(NoteClip.items); val c = st.page(Offset(st.view.width / 2f, st.view.height / 2.4f)); if (b != null) { st.mark(); val n = NoteClip.items.map { it.fresh(Move(c.x - (b[0] + b[2]) / 2, c.y - (b[1] + b[3]) / 2)) }; st.set(st.items + n); st.tool = Tool.LASSO; st.sel.clear(); st.sel.addAll(n.map { it.id }); SoundFx.play(Cue.STAMP) } }, icon = "copy")
        }
        if (small) { if (top) grip(); return@Column }
        Row(Modifier.height(44.dp).sideScroll().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            when (st.tool) {
                Tool.PEN -> { Pen.entries.forEach { x -> val on = st.pen == x; Row(Modifier.clip(RoundedCornerShape(50)).background(if (on) p.sel else p.surface2).clickable { if (on) onColor() else { st.pen = x; SoundFx.play(Cue.PICK) } }.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(16.dp).clip(CircleShape).background(hexColor(st.ink(x)))); Text(" ${x.label}", style = MaterialTheme.typography.labelLarge, color = p.ink) } } }
                Tool.ERASE -> { Chip("擦哪裡消哪裡", !st.stroke, { st.stroke = false }); Chip("整筆擦掉", st.stroke, { st.stroke = true }); Chip("整頁清空", false, { if (st.items.isNotEmpty()) { st.mark(); st.set(emptyList()); SoundFx.play(Cue.BROOM) } }, icon = "trash") }
                Tool.LASSO -> Hint("圈起來，或點一下圖片和文字")
                Tool.TAPE -> { TAPES.forEach { c -> Box(Modifier.size(34.dp).clip(CircleShape).background(hexColor(c)).border(if (st.tape == c) 3.dp else 0.dp, p.ink, CircleShape).clickable { st.tape = c }) }; Hint("把答案貼起來，點一下掀開") }
                Tool.NOTE -> { listOf("#FFE9A0", "#FFD0DC", "#CDEBD8", "#CFE4F7", "#E4D8F5").forEach { c -> Box(Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(hexColor(c)).border(if (st.note == c) 3.dp else 0.dp, p.ink, RoundedCornerShape(9.dp)).clickable { st.note = c }) }; Hint("點頁面貼一張") }
                Tool.TEXT -> Hint("點頁面打字，點打過的字可以改")
                Tool.LOOK -> Hint("一根手指移動，拉過頁底會翻頁")
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Tool.entries.forEach { t -> val on = st.tool == t; Column(Modifier.clip(RoundedCornerShape(18.dp)).background(if (on) p.sel else Color.Transparent).clickable { SoundFx.play(Cue.TAB); st.tool = t; if (t != Tool.LASSO) st.sel.clear() }.padding(horizontal = 5.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) { LifaIcon(t.icon, null, size = 23.dp); Text(t.label, style = MaterialTheme.typography.labelSmall, color = p.ink) } }
        }
        Row(Modifier.sideScroll().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("放大書寫框", pad, onPad, icon = "search"); Chip("尺", st.ruler, { st.ruler = !st.ruler }, icon = "minus"); Chip("放圖片", false, onPic, icon = "image"); Chip("貼紙", false, onSticker, icon = "sticker"); Chip("顏色和粗細", false, onColor, icon = "palette") }
        if (top) grip()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InkSheet(st: NoteState, onClose: () -> Unit) {
    val p = LifaTheme.colors
    TeaSheet(onClose) {
        Text(st.pen.label, style = MaterialTheme.typography.titleLarge, color = p.ink)
        Canvas(Modifier.fillMaxWidth().height(70.dp)) { val lv = Ink.Live(st.pen, st.ink(), st.wide() * 1.6f, 1f); for (i in 0..60) lv.add(size.width * (0.06f + 0.88f * i / 60f), size.height / 2 + kotlin.math.sin(i / 60f * 9f) * size.height * 0.22f, (i * (8 + 9 * (1 + kotlin.math.sin(i / 7f)))).toLong()); drawIntoCanvas { InkPaint.stroke(it.nativeCanvas, InkStroke("demo", st.pen, st.ink(), lv.raw())) } }
        RoundSlider(st.wide(), { st.size[st.pen] = it }, st.pen.thin..st.pen.thick, p.star, "粗細", sound = false)
        FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { (if (st.pen == Pen.HILITE) HILITES else COLORS).forEach { c -> Box(Modifier.size(44.dp).clip(CircleShape).background(hexColor(c)).border(if (st.ink() == c) 4.dp else 1.dp, if (st.ink() == c) p.star else p.line, CircleShape).clickable(onClickLabel = "換顏色") { st.color[st.pen] = c; SoundFx.play(Cue.PICK) }) } }
        var hex by remember { mutableStateOf("") }; TeaField(hex, { hex = it.take(7); val h = if (it.startsWith("#")) it else "#$it"; if (Regex("^#[0-9A-Fa-f]{6}$").matches(h)) st.color[st.pen] = h }, "自己的色碼，例如 #7A9E7E", Modifier.fillMaxWidth().padding(top = 12.dp))
    }
}

@Composable
private fun TextSheet(t: NbText, had: Boolean, onClose: () -> Unit, onDelete: () -> Unit, onOk: (NbText) -> Unit) {
    val p = LifaTheme.colors; var s by remember { mutableStateOf(t.text) }; var size by remember { mutableFloatStateOf(t.size) }
    TeaSheet(onClose) {
        Text(if (t.kind == "note") "便利貼" else "文字", style = MaterialTheme.typography.titleLarge, color = p.ink); TeaField(s, { s = it }, "寫在這裡", Modifier.fillMaxWidth().padding(vertical = 10.dp), lines = 4)
        RoundSlider(size, { size = it }, 22f..90f, p.star, "字的大小", sound = false)
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { if (had) NookButton("拿掉", onDelete, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "trash"); NookButton("放上去", { if (s.isBlank() && t.kind == "text") onClose() else onOk(t.copy(text = s, size = size)) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check") }
    }
}

/** 放大書寫框：手指很粗也能寫小字。寫到右邊會自己往前走，到底會換行。 */
@Composable
private fun EasyPad(st: NoteState, page: RecordEntity, at: () -> Int, rec: Boolean, onClose: () -> Unit) {
    val p = LifaTheme.colors; val co = rememberCoroutineScope(); val span = 300f; val line = 52f
    var o by remember(page.id) { mutableStateOf(Offset(110f, 92f)) }; val paper = runCatching { Paper.valueOf(page.tag) }.getOrDefault(Paper.BLANK); var live by remember { mutableStateOf<Ink.Live?>(null) }; var tk by remember { mutableIntStateOf(0) }; var go by remember { mutableIntStateOf(0) }
    val isRec by rememberUpdatedState(rec); val shift = remember { Animatable(0f) }
    fun next(d: Float) { co.launch { shift.snapTo(d); shift.animateTo(0f, tween(260)) }; var x = o.x + d; var y = o.y; if (x > st.w - span * 0.4f) { x = 110f; y += line * 1.0f }; if (x < 0f) x = 0f; o = Offset(x, y.coerceIn(0f, st.h - 120f)) }
    LaunchedEffect(go) { if (go > 0) { delay(620); next(span * 0.62f) } }
    Column(Modifier.fillMaxWidth().background(p.surface).padding(horizontal = 10.dp, vertical = 8.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(22.dp)).border(2.dp, p.indigo, RoundedCornerShape(22.dp))) {
            val k = constraints.maxWidth / span
            Canvas(Modifier.fillMaxSize().pointerInput(page.id) { awaitEachGesture { val d = awaitFirstDown(); go = 0; fun q(x: Offset): Offset { return Offset(o.x + x.x / k, o.y + x.y / k) }
                val s = q(d.position); val lv = Ink.Live(st.pen, st.ink(), st.wide()); lv.add(s.x, s.y, d.uptimeMillis); live = lv; tk++; var l = d.position; while (true) { val e = awaitPointerEvent(); val c = e.changes.firstOrNull { it.id == d.id } ?: break; c.historical.forEach { val z = q(it.position); lv.add(z.x, z.y, it.uptimeMillis) }; val z = q(c.position); lv.add(z.x, z.y, c.uptimeMillis); l = c.position; c.consume(); tk++; if (!c.pressed) break }; val z = q(l); live = null; st.mark(); st.put(lv.end(z.x, z.y, TimeUtil.newId("k"), at(), if (isRec) "cur" else "")); if (l.x > size.width * 0.72f) go++ } }) {
                st.tick; tk; withTransform({ scale(k, k, Offset.Zero); translate(-o.x + shift.value, -o.y) }) { clipRect(0f, 0f, st.w, st.h) { drawIntoCanvas { InkPaint.paper(it.nativeCanvas, if (page.d("pdf").isBlank()) paper else Paper.BLANK, st.w, st.h, page.d("bg").ifBlank { "#FFFDF6" }); InkPaint.items(it.nativeCanvas, st.items) { null }; live?.let { lv -> InkPaint.stroke(it.nativeCanvas, InkStroke("l", lv.pen, lv.color, lv.raw())) } } } }
                drawRect(p.star, Offset(size.width * 0.72f, 0f), Size(size.width * 0.28f, size.height), alpha = 0.1f)
            }
        }
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { NookButton("往左", { next(-span * 0.5f) }, Modifier.weight(1f), kind = ButtonKind.SOFT, small = true); NookButton("往右", { next(span * 0.5f) }, Modifier.weight(1f), kind = ButtonKind.SOFT, small = true); NookButton("換行", { o = Offset(110f, (o.y + line).coerceAtMost(st.h - 120f)) }, Modifier.weight(1f), kind = ButtonKind.SOFT, small = true); NookButton("收起", onClose, Modifier.weight(1f), kind = ButtonKind.GHOST, small = true) }
    }
}
