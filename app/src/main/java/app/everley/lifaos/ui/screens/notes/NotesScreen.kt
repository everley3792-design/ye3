// File: app/src/main/java/app/everley/lifaos/ui/screens/notes/NotesScreen.kt
package app.everley.lifaos.ui.screens.notes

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
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import app.everley.lifaos.data.local.LifaDatabase
import androidx.room.withTransaction
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import app.everley.lifaos.data.content.NotePersistence as NP
import app.everley.lifaos.ink.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/** 筆記本：資料夾 → 本 → 頁。筆跡另外存成一筆，翻目錄的時候不用全部讀進來。 */
object NoteRec { const val BOOK = "nb_book"; const val PAGE = "nb_page"; const val INK = "nb_ink" }

object NoteStore {
    private val sequence=java.util.concurrent.atomic.AtomicLong()
    private val committed=java.util.concurrent.ConcurrentHashMap<String,Long>()
    private val gate=Mutex()

    suspend fun read(db:LifaDatabase,id:String):List<NbItem> {
        val raw=db.withTransaction {
            val first=db.recordDao().getById("ink_$id#0")?:return@withTransaction ""
            if(first.d("chunkMode")=="raw"){
                val count=first.d("count").toIntOrNull()?.takeIf{it in 1..512}?:error("invalid ink chunk count")
                val parts=ArrayList<String>(count)
                parts+=first.body
                for(i in 1 until count)parts+=db.recordDao().getById("ink_$id#$i")?.body?:error("missing ink chunk")
                NP.join(parts,count,first.d("digest"))?:error("ink checksum mismatch")
            }else{
                val sb=StringBuilder(first.body);var i=1
                while(true){val r=db.recordDao().getById("ink_$id#$i")?:break;if(sb.isNotEmpty())sb.append('\n');sb.append(r.body);i++}
                sb.toString()
            }
        }
        return withContext(Dispatchers.Default){Ink.load(raw)}
    }
    suspend fun load(vm:LifaViewModel,id:String):List<NbItem> = read(vm.repo.database,id)

    /** All chunks and deletion of obsolete parts belong to a single transaction. */
    suspend fun write(db:LifaDatabase,id:String,l:List<NbItem>) {
        val packed=withContext(Dispatchers.Default){val raw=Ink.save(l);NP.chunks(raw) to NP.digest(raw)}
        db.withTransaction{
            val parts=packed.first
            parts.forEachIndexed{i,body->
                var r=RecordEntity("ink_$id#$i",NoteRec.INK,body=body,refId=id)
                if(i==0)r=r.with("chunkMode" to "raw","count" to parts.size.toString(),"digest" to packed.second)
                db.recordDao().upsert(r)
            }
            var i=parts.size
            while(db.recordDao().getById("ink_$id#$i")!=null){db.recordDao().deleteById("ink_$id#$i");i++}
        }
    }

    private suspend fun persist(db:LifaDatabase,page:RecordEntity,l:List<NbItem>,voice:String,ticket:Long):Boolean=gate.withLock{
        val changed=db.withTransaction{
            val r=db.recordDao().getById(page.id)?:return@withTransaction false
            if(r.kind!=NoteRec.PAGE||r.state=="bin")return@withTransaction false
            val latest=NP.accept(ticket,committed[page.id])
            val voiceList=NP.voices(r.d("voice"),voice)
            val now=TimeUtil.nowIso()
            if(latest){
                write(db,page.id,l)
                db.recordDao().upsert(r.with("voice" to voiceList).copy(body=Ink.words(l),num=l.size.toDouble(),updatedAt=now,images=l.filterIsInstance<NbPic>().map{it.ref}.distinct()))
                db.recordDao().getById(page.refId)?.let{db.recordDao().upsert(it.copy(at=now))}
            }else if(voiceList!=r.d("voice")){
                // A superseded drawing snapshot must not overwrite newer ink; its audio link still belongs to the page.
                db.recordDao().upsert(r.with("voice" to voiceList).copy(updatedAt=now))
            }
            latest
        }
        if(changed){committed[page.id]=ticket;Thumbs.drop(page.id)}
        changed
    }
    /** Assign the ticket at the time the user saves, not after an async command starts. */
    fun save(vm:LifaViewModel,page:RecordEntity,l:List<NbItem>,voice:String=""){
        val ticket=sequence.incrementAndGet();val copy=l.toList()
        vm.exec{try{persist(database,page,copy,voice,ticket)}catch(e:kotlinx.coroutines.CancellationException){throw e}catch(e:Exception){LifaMessenger.banner("筆記暫時無法存檔，請再開啟確認。","筆記本","book")}}
    }
    suspend fun flush(vm:LifaViewModel,page:RecordEntity,l:List<NbItem>,voice:String=""):Boolean{
        val ticket=sequence.incrementAndGet()
        return persist(vm.repo.database,page,l.toList(),voice,ticket)
    }

    /** 畫成一張圖 */
    suspend fun render(vm: LifaViewModel, page: RecordEntity, w: Int): Bitmap = withContext(Dispatchers.Default) {
        val h=NP.pageHeight(page.d("h"));val width=NP.renderWidth(w,h);val k=width/1000f;val b=Bitmap.createBitmap(width,(h*k).roundToInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888);val c=android.graphics.Canvas(b);c.scale(k,k);paint(c,page,load(vm,page.id),h,width);b
    }
    fun paint(c: android.graphics.Canvas, page: RecordEntity, l: List<NbItem>, h: Float, w: Int) {
        val pdf = page.d("pdf"); if (pdf.isNotBlank()) { c.drawColor(-1); Docs.page(pdf, page.d("pdfi").toIntOrNull() ?: 0, if (w > 700) 1500 else 480)?.let { c.drawBitmap(it, null, android.graphics.RectF(0f, 0f, 1000f, h), null) } } else InkPaint.paper(c, runCatching { Paper.valueOf(page.tag) }.getOrDefault(Paper.BLANK), 1000f, h, page.d("bg").ifBlank { "#FFFDF6" })
        InkPaint.items(c, l) { PicStore.decode(it, if (w > 700) 1440 else 220)?.asAndroidBitmap() }
    }
    /** 匯出 PDF：線條是向量的，放很大也不會糊 */
    suspend fun pdf(vm: LifaViewModel, ctx: android.content.Context, pages: List<RecordEntity>, name: String): File = withContext(Dispatchers.IO) {
        val doc=PdfDocument()
        try{
            pages.forEachIndexed{i,p->val h=NP.pageHeight(p.d("h"));val items=load(vm,p.id);val k=595f/1000f;val pg=doc.startPage(PdfDocument.PageInfo.Builder(595,(h*k).roundToInt(),i+1).create());try{pg.canvas.scale(k,k);paint(pg.canvas,p,items,h,1500)}finally{doc.finishPage(pg)}}
            ShareOut.file(ctx,"$name.pdf").also{f->f.outputStream().use{doc.writeTo(it)}}
        }finally{doc.close()}
    }
}
object Thumbs { private val m = object : android.util.LruCache<String, ImageBitmap>(60) {}; val tick = mutableIntStateOf(0); fun get(id: String) = m.get(id); fun put(id: String, b: ImageBitmap) { m.put(id, b) }; fun drop(id: String) { m.remove(id); tick.intValue++ } }

/** 不裁切，原圖放進來 */
@Composable
internal fun rememberRawPick(onDone: (String) -> Unit): () -> Unit {
    val ctx = LocalContext.current; val co = rememberCoroutineScope(); val done by rememberUpdatedState(onDone)
    val l = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) co.launch { withContext(Dispatchers.IO) { PicStore.save(ctx, u, 1440) }?.let { done(it) } } }
    return { l.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

private val COVERS = listOf("#F28FA0", "#F5B971", "#F7D774", "#93CF9A", "#6FC3C0", "#7FB3E6", "#9A95E0", "#C79ADB", "#B98B63", "#5B5F7A")

@Composable
fun NotesScreen(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope()
    val books = vm.recs(NoteRec.BOOK); val pages = vm.recs(NoteRec.PAGE); val live = books.filter { it.state != "bin" }
    var folder by rememberSaveable { mutableStateOf("") }; var book by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.substringAfter("b/", "")) }; var q by rememberSaveable { mutableStateOf("") }
    var edit by remember { mutableStateOf<RecordEntity?>(null) }; val opened = remember { mutableStateListOf<String>() }; var want by remember { mutableStateOf("") }
    val gate = rememberGate(vm) { opened += want; book = want }
    fun enter(b: RecordEntity) { if (b.d("lock") == "1" && b.id !in opened) { want = b.id; gate() } else { SoundFx.play(Cue.PAGE); book = b.id } }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u: Uri? -> if (u != null) co.launch { LifaMessenger.banner("正在把 PDF 收進來……", "筆記本", "scroll"); val name = Docs.name(ctx, u).removeSuffix(".pdf"); val ref = withContext(Dispatchers.IO) { Docs.take(ctx, u, "pdf") }; val n = if (ref == null) 0 else withContext(Dispatchers.IO) { Docs.pages(ref) }; if (ref == null || n == 0) LifaMessenger.banner("這個檔案打不開，可能有密碼保護", "筆記本", "scroll") else { val b = RecordEntity(TimeUtil.newId("nb"), NoteRec.BOOK, name.take(60), tag = folder, at = TimeUtil.nowIso(), data = mapOf("color" to COVERS.random(), "pdf" to ref)); val hs = withContext(Dispatchers.IO) { List(n.coerceAtMost(400)) { Docs.ratio(ref, it) * 1000f } }; vm.exec { save(b); hs.forEachIndexed { i, h -> database.recordDao().upsert(RecordEntity(TimeUtil.newId("np") + "_$i", NoteRec.PAGE, refId = b.id, tag = "BLANK", sortOrder = i, at = TimeUtil.nowIso(), data = mapOf("h" to "$h", "pdf" to ref, "pdfi" to "$i"))) } }; book = b.id } } }
    books.firstOrNull { it.id == book }?.takeIf { it.d("lock") != "1" || it.id in opened }?.let { b -> BookPage(vm, b, pages.filter { it.refId == b.id }.sortedBy { it.sortOrder }) { book = "" }; return }
    // 回收桶放超過三十天的，真的丟掉
    LaunchedEffect(books.size) { val old = TimeUtil.today().minusDays(30).toString(); val dead = books.filter { it.state == "bin" && it.until.isNotBlank() && it.until < old } + pages.filter { it.state == "bin" && it.until.isNotBlank() && it.until < old }; if (dead.isNotEmpty()) vm.exec { dead.forEach { d -> (if (d.kind == NoteRec.BOOK) pages.filter { it.refId == d.id } else listOf(d)).forEach { x -> NoteStore.write(database, x.id, emptyList()); database.recordDao().deleteById("ink_${x.id}#0"); database.recordDao().deleteById(x.id) }; database.recordDao().deleteById(d.id) } } }
    val folders = live.map { it.tag }.filter { it.isNotBlank() }.distinct()
    val bin = books.count { it.state == "bin" }
    app.everley.lifaos.ui.components.Thumb("新的一本") { edit = RecordEntity(TimeUtil.newId("nb"), NoteRec.BOOK, tag = folder.takeIf { it != "bin" }.orEmpty(), data = mapOf("color" to COVERS.random(), "paper" to "LINE")) }
    ScreenList {
        item(key = "top") { TeaField(q, { q = it }, "找筆記本、打字過的內容", Modifier.fillMaxWidth()) }
        item(key = "new") { NookButton("匯入 PDF 來寫", { pdf.launch(arrayOf("application/pdf")) }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "scroll") }
        item(key = "fold") { ChoiceChipRow(listOf(ChipOption("", "全部", "book", live.size)) + folders.map { ChipOption(it, it, "folder", live.count { b -> b.tag == it }) } + (if (bin > 0) listOf(ChipOption("bin", "回收桶", "trash", bin)) else emptyList()), folder, { folder = it }) }
        val hits = if (q.isBlank()) emptyList() else pages.filter { pg -> pg.state != "bin" && (q.trim() in pg.body || q.trim() in pg.title || q.trim() in pg.d("words")) && live.any { it.id == pg.refId && it.d("lock") != "1" } }.take(20)
        if (hits.isNotEmpty()) item(key = "hits") { LifaCard { Text("寫在頁面裡的", style = MaterialTheme.typography.titleMedium, color = p.ink); hits.forEach { h -> val b = live.first { it.id == h.refId }; val i = h.body.indexOf(q.trim()); ListRow(h.title.ifBlank { b.title }, subtitle = if (i < 0) h.d("words").ifBlank { b.title } else "……" + h.body.drop((i - 12).coerceAtLeast(0)).take(50), icon = "book", onClick = { enter(b) }) } } }
        val l = (if (folder == "bin") books.filter { it.state == "bin" } else live.filter { folder.isBlank() || it.tag == folder }).filter { q.isBlank() || q.trim() in it.title }.sortedWith(compareByDescending<RecordEntity> { it.fav }.thenByDescending { it.at })
        if (l.isEmpty() && hits.isEmpty()) item(key = "none") { EmptyState(if (q.isBlank()) "桌上還沒有筆記本。第一本要寫什麼？" else "沒有找到。手寫的字搜不到；按住那一頁可以替它寫幾個關鍵字。", icon = "book") }
        l.chunked(3).forEachIndexed { k, row -> item(key = "b$k") { Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { row.forEach { b -> Column(Modifier.weight(1f).quickHold(b.title, if (b.state == "bin") listOf(QuickItem("拿回來", "undo") { vm.save(b.copy(state = "", until = "")) }) else listOf(QuickItem("改封面和名字", "edit") { edit = b }, QuickItem(if (b.fav) "取消釘選" else "釘在最前面", "pin") { vm.save(b.copy(fav = !b.fav)) }, QuickItem(if (b.d("lock") == "1") "不用鎖了" else "上鎖", "lock") { vm.save(b.with("lock" to if (b.d("lock") == "1") "" else "1")) }, QuickItem("丟進回收桶", "trash") { vm.undoable("「${b.title}」放進回收桶了", "trash") { save(b.copy(state = "bin", until = TimeUtil.today().toString())) } }))) { Cover(b, pages.count { it.refId == b.id && it.state != "bin" }) { if (b.state == "bin") vm.save(b.copy(state = "", until = "")) else enter(b) } } }; repeat(3 - row.size) { Spacer(Modifier.weight(1f)) } } } }
        if (folder == "bin") item(key = "binh") { Hint("點一下就拿回來。放超過三十天才會真的丟掉。") }
    }
    edit?.let { b -> val new = books.none { it.id == b.id }
        CrudSheet(if (new) "新的一本" else "筆記本", listOf(FieldSpec.Text("title", "名字", required = true), FieldSpec.Picture("img", "封面圖片（可以不放）", round = false), FieldSpec.ColorPick("color", "封面顏色", COVERS), FieldSpec.Pick("paper", "平常用的紙", Paper.entries.map { Option(it.name, it.label) }), FieldSpec.Text("tag", "放在哪個資料夾", placeholder = "例如：角色設定"), FieldSpec.Toggle("lock", "這本要上鎖")),
            mapOf("title" to b.title, "img" to b.images.firstOrNull().orEmpty(), "color" to b.d("color"), "paper" to b.d("paper").ifBlank { "LINE" }, "tag" to b.tag, "lock" to (b.d("lock") == "1")), { edit = null },
            { v -> val n = b.copy(title = v.str("title").trim(), images = listOf(v.str("img")).filter { it.isNotBlank() }, tag = v.str("tag").trim(), at = TimeUtil.nowIso()).with("color" to v.str("color"), "paper" to v.str("paper"), "lock" to if (v.bool("lock")) "1" else ""); vm.exec { save(n); if (new) database.recordDao().upsert(RecordEntity(TimeUtil.newId("np"), NoteRec.PAGE, refId = n.id, tag = v.str("paper"), sortOrder = 0, at = TimeUtil.nowIso())) }; null }, icon = "book", isNew = new, form = "notebook", recall = setOf("paper", "color"), onDelete = if (new) null else ({ vm.save(b.copy(state = "bin", until = TimeUtil.today().toString())) })) }
}

/** 一本的樣子：書背、橡皮筋、貼在上面的名字 */
@Composable
private fun Cover(b: RecordEntity, n: Int, onClick: () -> Unit) {
    val p = LifaTheme.colors; val c = hexColor(b.d("color").ifBlank { "#93CF9A" }); val hit = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(Modifier.fillMaxWidth().squish(hit).clickable(hit, null, onClickLabel = b.title, onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.74f).clip(RoundedCornerShape(topStart = 7.dp, bottomStart = 7.dp, topEnd = 16.dp, bottomEnd = 16.dp)).background(c)) {
            b.images.firstOrNull()?.let { Pic(it, Modifier.fillMaxSize(), edge = 480, description = b.title) }
            Canvas(Modifier.fillMaxSize()) { drawRect(Color.Black, size = Size(size.width * 0.09f, size.height), alpha = 0.14f); drawRect(Color.White, Offset(size.width * 0.105f, 0f), Size(size.width * 0.012f, size.height), alpha = 0.35f); drawRect(lerp(c, Color.Black, 0.35f), Offset(size.width * 0.86f, 0f), Size(size.width * 0.045f, size.height), alpha = 0.8f) }
            if (b.images.isEmpty()) Box(Modifier.align(Alignment.TopCenter).padding(top = 20.dp, start = 10.dp).fillMaxWidth(0.66f).clip(RoundedCornerShape(8.dp)).background(Color(0xFFFFFBEC)).padding(6.dp), contentAlignment = Alignment.Center) { Text(b.title, style = MaterialTheme.typography.labelMedium, color = Color(0xFF4A3A2C), textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis) }
            if (b.d("lock") == "1") LifaIcon("lock", "上鎖了", Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp), size = 26.dp)
            if (b.fav) LifaIcon("pin", null, Modifier.align(Alignment.TopEnd).padding(3.dp), size = 20.dp)
        }
        Text(b.title, style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp)); Text("$n 頁", style = MaterialTheme.typography.labelSmall, color = p.ink2)
    }
}

/** 打開一本：所有頁面的縮圖。點一頁開始寫。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookPage(vm: LifaViewModel, b: RecordEntity, all: List<RecordEntity>, onBack: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); BackHandler { onBack() }
    val pages = all.filter { it.state != "bin" }; val bin = all.filter { it.state == "bin" }; var open by rememberSaveable { mutableStateOf("") }; var add by remember { mutableStateOf(false) }; var name by remember { mutableStateOf<RecordEntity?>(null) }; var out by remember { mutableStateOf<List<RecordEntity>?>(null) }; val sel = remember { mutableStateListOf<String>() }; var many by remember { mutableStateOf(false) }; var go by remember { mutableStateOf(false) }; var flow by rememberSaveable { mutableStateOf(false) }
    if (go) { val books = vm.recs(NoteRec.BOOK).filter { it.state != "bin" && it.id != b.id }; TeaSheet({ go = false }) { Text("搬到哪一本？", style = MaterialTheme.typography.titleLarge, color = p.ink); if (books.isEmpty()) Hint("還沒有別本。先到書櫃開一本新的。"); books.forEach { x -> ListRow(x.title, icon = "book", onClick = { val l = pages.filter { it.id in sel }; val s0 = vm.repo; vm.undoable("${l.size} 頁搬到「${x.title}」", "book") { val base = s0.database.recordDao().getKind(NoteRec.PAGE).filter { it.refId == x.id }.maxOfOrNull { it.sortOrder } ?: -1; l.forEachIndexed { i, pg -> save(pg.copy(refId = x.id, sortOrder = base + 1 + i)) } }; sel.clear(); many = false; go = false }) } } }
    fun new(tag: String, h: Float = 1414f) { val r = RecordEntity(TimeUtil.newId("np"), NoteRec.PAGE, refId = b.id, tag = tag, sortOrder = (all.maxOfOrNull { it.sortOrder } ?: -1) + 1, at = TimeUtil.nowIso(), data = if (h != 1414f) mapOf("h" to "$h") else emptyMap()); vm.exec { save(r) }; open = r.id; SoundFx.play(Cue.PAGE) }
    pages.firstOrNull { it.id == open }?.let { pg -> NotePage(vm, pg, b.title, { open = ""; SoundFx.play(Cue.SHEET_DOWN) }, { d -> val i = pages.indexOf(pg) + d; if (i in pages.indices) { SoundFx.play(Cue.PAGE); open = pages[i].id } else if (d > 0) new(pg.tag) }) { out = listOf(pg) } }
    ScreenList {
        item(key = "h") { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "回到書櫃", onBack, size = 46.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(b.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis); Text("${pages.size} 頁" + if (b.tag.isNotBlank()) "・${b.tag}" else "", style = MaterialTheme.typography.labelMedium, color = p.ink2) }; IconCircleButton(if (flow) "grid" else "scroll", if (flow) "一格一格看" else "一頁接一頁往下看", { flow = !flow; SoundFx.play(Cue.PAGE) }, size = 46.dp); Spacer(Modifier.width(8.dp)); IconCircleButton("download", "匯出整本", { out = pages }, size = 46.dp) } }
        item(key = "add") { NookButton("加一頁", { add = true }, Modifier.fillMaxWidth(), icon = "plus") }
        fun menuOf(pg: RecordEntity, i: Int) = listOf(QuickItem("選好幾頁", "check") { sel += pg.id; many = true }, QuickItem("取名字和關鍵字", "edit") { name = pg }, QuickItem("複製一頁", "copy") { vm.exec { val n = pg.copy(id = TimeUtil.newId("np"), sortOrder = (all.maxOf { it.sortOrder }) + 1, title = pg.title); NoteStore.write(database, n.id, NoteStore.read(database, pg.id)); save(n) } }, QuickItem("匯出這一頁", "download") { out = listOf(pg) }, QuickItem("丟進回收桶", "trash") { vm.undoable("這一頁放進回收桶了", "trash") { save(pg.copy(state = "bin", until = TimeUtil.today().toString())) } })
        val cell: @Composable (RecordEntity) -> Unit = { pg -> val i = pages.indexOf(pg); Column(Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = if (many) "選這一頁" else "打開第 ${i + 1} 頁") { if (many) { if (pg.id in sel) sel -= pg.id else sel += pg.id; SoundFx.play(Cue.PICK) } else { SoundFx.play(Cue.PAGE); open = pg.id } }) { Box { Thumb(vm, pg); if (many) Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(30.dp).clip(CircleShape).background(if (pg.id in sel) p.leaf else p.surface).border(2.dp, p.line, CircleShape), contentAlignment = Alignment.Center) { if (pg.id in sel) LifaIcon("check", "選了", size = 18.dp) } }; Text(pg.title.ifBlank { "第 ${i + 1} 頁" }, style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp)); if (pg.d("words").isNotBlank()) Text(pg.d("words"), style = MaterialTheme.typography.labelSmall, color = p.ink3, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
        if (many) item(key = "many") { LifaCard(accent = p.star) { Text("選了 ${sel.size} 頁", style = MaterialTheme.typography.titleMedium, color = p.ink); FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val l = pages.filter { it.id in sel }; Chip(if (l.size == pages.size) "都不選" else "全選", false, { if (l.size == pages.size) sel.clear() else { sel.clear(); sel.addAll(pages.map { it.id }) } }); Chip("匯出", false, { if (l.isNotEmpty()) out = l }, icon = "download"); Chip("搬到別本", false, { if (l.isNotEmpty()) go = true }, icon = "book")
            Chip("丟進回收桶", false, { if (l.isNotEmpty()) { vm.undoable("${l.size} 頁放進回收桶了", "trash") { l.forEach { save(it.copy(state = "bin", until = TimeUtil.today().toString())) } }; sel.clear(); many = false } }, icon = "trash"); Chip("好了", false, { sel.clear(); many = false }, icon = "check") } } }
        else if (pages.size > 1) item(key = "tip") { Hint("按住一頁拖著走就能換順序；按住不動有更多。", Modifier.padding(start = 6.dp)) }
        if (flow && !many) pages.forEachIndexed { i, pg -> item(key = "f${pg.id}") { Column { BigPage(vm, pg) { SoundFx.play(Cue.PAGE); open = pg.id }; Text(pg.title.ifBlank { "第 ${i + 1} 頁" }, style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) } } }
        else if (pages.size <= 80 && !many) item(key = "grid") { DragGrid(pages, { it.id }, { l -> val so = pages.map { it.sortOrder }.sorted(); vm.exec { l.forEachIndexed { i, x -> if (x.sortOrder != so[i]) save(x.copy(sortOrder = so[i])) } } }, columns = 2, gap = 14.dp, menuTitle = { "第 ${pages.indexOf(it) + 1} 頁" }, menu = { menuOf(it, pages.indexOf(it)) }) { pg, _ -> cell(pg) } }
        else pages.chunked(2).forEachIndexed { k, row -> item(key = "p$k") { Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { row.forEach { pg -> Box(Modifier.weight(1f).then(if (many) Modifier else Modifier.quickHold("第 ${pages.indexOf(pg) + 1} 頁", menuOf(pg, 0)))) { cell(pg) } }; if (row.size == 1) Spacer(Modifier.weight(1f)) } } }
        if (bin.isNotEmpty()) item(key = "bin") { LifaCard { Text("這本的回收桶", style = MaterialTheme.typography.titleMedium, color = p.ink); bin.forEach { x -> ListRow(x.title.ifBlank { "一頁（${x.until.takeLast(5).replace("-", "/")} 丟的）" }, icon = "trash", onClick = { vm.save(x.copy(state = "", until = "")) }, subtitle = "點一下拿回來") } } }
    }
    if (add) TeaSheet({ add = false }) { Text("要哪一種紙？", style = MaterialTheme.typography.titleLarge, color = p.ink); FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { Paper.entries.forEach { x -> Column(Modifier.width(76.dp).clickable { add = false; new(x.name) }, horizontalAlignment = Alignment.CenterHorizontally) { Canvas(Modifier.fillMaxWidth().aspectRatio(0.72f).clip(RoundedCornerShape(10.dp)).border(2.dp, if (b.d("paper") == x.name) p.star else p.line, RoundedCornerShape(10.dp))) { drawIntoCanvas { it.nativeCanvas.save(); it.nativeCanvas.scale(size.width / 1000f, size.width / 1000f); InkPaint.paper(it.nativeCanvas, x, 1000f, 1414f); it.nativeCanvas.restore() } }; Text(x.label, style = MaterialTheme.typography.labelMedium, color = p.ink, modifier = Modifier.padding(top = 4.dp)) } } }; NookButton("超長的一張（點陣，可以一直往下寫）", { add = false; new("DOT", 9000f) }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.SOFT, icon = "scroll") }
    name?.let { x -> CrudSheet("這一頁", listOf(FieldSpec.Text("t", "名字"), FieldSpec.Text("w", "關鍵字（搜尋找得到）", placeholder = "手寫的字搜不到，在這裡寫幾個關鍵字")), mapOf("t" to x.title, "w" to x.d("words")), { name = null }, { v -> vm.save(x.copy(title = v.str("t").trim()).with("words" to v.str("w").trim())); null }, icon = "edit", isNew = false) }
    out?.let { l -> TeaSheet({ out = null }) { Text(if (l.size == 1) "匯出這一頁" else "匯出 ${l.size} 頁", style = MaterialTheme.typography.titleLarge, color = p.ink); val nm = b.title.ifBlank { "筆記" }
        NookButton("PDF（筆跡保留向量）", { out = null; co.launch { delay(900); try{val f=NoteStore.pdf(vm,ctx,l,nm);ShareOut.send(ctx,f,"application/pdf",nm)}catch(e:kotlinx.coroutines.CancellationException){throw e}catch(e:Exception){out=l;LifaMessenger.banner("無法完成 PDF，原稿仍保留。","筆記本","book")} } }, Modifier.fillMaxWidth().padding(top = 14.dp), icon = "scroll")
        if (l.size == 1) NookButton("PNG 圖片", { out = null; co.launch { delay(900); try{val f=ShareOut.png(ctx,NoteStore.render(vm,l[0],2000),"$nm.png");ShareOut.send(ctx,f,"image/png",nm)}catch(e:kotlinx.coroutines.CancellationException){throw e}catch(e:Exception){out=l;LifaMessenger.banner("無法完成圖片，原稿仍保留。","筆記本","book")} } }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "image") } }
}

@Composable
private fun Thumb(vm: LifaViewModel, pg: RecordEntity) {
    val p = LifaTheme.colors; val t = Thumbs.tick.intValue; var b by remember(pg.id) { mutableStateOf(Thumbs.get(pg.id)) }
    LaunchedEffect(pg.id, t, pg.updatedAt) { b = Thumbs.get(pg.id) ?: runCatching { NoteStore.render(vm, if ((pg.d("h").toFloatOrNull() ?: 0f) > 1500f) pg.with("h" to "1414") else pg, 420).asImageBitmap() }.getOrNull()?.also { Thumbs.put(pg.id, it) } }
    Box(Modifier.fillMaxWidth().aspectRatio(0.707f).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFFDF6)).border(1.5.dp, p.line, RoundedCornerShape(14.dp))) { b?.let { androidx.compose.foundation.Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter) } }
}

/** 一頁接一頁往下看的時候，那一整頁；點一下就能寫 */
@Composable
private fun BigPage(vm: LifaViewModel, pg: RecordEntity, onOpen: () -> Unit) {
    val p = LifaTheme.colors; var b by remember(pg.id) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }; val h = (pg.d("h").toFloatOrNull() ?: 1414f)
    LaunchedEffect(pg.id, pg.updatedAt) { b = runCatching { NoteStore.render(vm, pg, 1000).asImageBitmap() }.getOrNull() }
    Box(Modifier.fillMaxWidth().aspectRatio(1000f / h).clip(RoundedCornerShape(16.dp)).background(Color(0xFFFFFDF6)).border(1.5.dp, p.line, RoundedCornerShape(16.dp)).clickable(onClickLabel = "打開這一頁來寫", onClick = onOpen)) { b?.let { androidx.compose.foundation.Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) } }
}

/** 上鎖的東西：先用手機的指紋或螢幕鎖；沒有設定就用 Lifa 的 PIN */
@Composable
internal fun rememberGate(vm: LifaViewModel, onOk: () -> Unit): () -> Unit {
    val ctx = LocalContext.current; val ok by rememberUpdatedState(onOk); val co = rememberCoroutineScope(); val prefs by vm.prefs.collectAsStateWithLifecycle(); var pin by remember { mutableStateOf(false) }
    if (pin) { var t by remember { mutableStateOf("") }; var bad by remember { mutableStateOf(false) }; TeaSheet({ pin = false }) { Text("輸入 Lifa 的 PIN", style = MaterialTheme.typography.titleLarge, color = LifaTheme.colors.ink); TeaField(t, { t = it.filter { c -> c.isDigit() }; bad = false }, "PIN", Modifier.fillMaxWidth().padding(vertical = 12.dp)); if (bad) Hint("不太對，再試一次。"); NookButton("打開", { co.launch { if (vm.verifyPin(t)) { pin = false; ok() } else bad = true } }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "unlock") } }
    return {
        val act = ctx as? androidx.fragment.app.FragmentActivity ?: (ctx as? android.content.ContextWrapper)?.baseContext as? androidx.fragment.app.FragmentActivity
        val kind = androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK or androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (act != null && androidx.biometric.BiometricManager.from(ctx).canAuthenticate(kind) == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS)
            androidx.biometric.BiometricPrompt(act, androidx.core.content.ContextCompat.getMainExecutor(act), object : androidx.biometric.BiometricPrompt.AuthenticationCallback() { override fun onAuthenticationSucceeded(result: androidx.biometric.BiometricPrompt.AuthenticationResult) { ok() } }).authenticate(androidx.biometric.BiometricPrompt.PromptInfo.Builder().setTitle("打開上鎖的筆記本").setAllowedAuthenticators(kind).build())
        else if (prefs.hasPin) pin = true else { LifaMessenger.banner("手機還沒有設螢幕鎖，這次先幫你打開", "筆記本", "lock"); ok() }
    }
}

/** 把選起來的字變成任務 */
@Composable
internal fun TaskSheet(vm: LifaViewModel, text: String, onClose: () -> Unit) {
    val lines = text.split("\n").map { it.trim().trimStart('・', '-', '•', '□', '*', ' ') }.filter { it.isNotBlank() }.take(20); val on = remember { mutableStateListOf(*lines.toTypedArray()) }; val p = LifaTheme.colors
    TeaSheet(onClose) {
        Text("變成任務", style = MaterialTheme.typography.titleLarge, color = p.ink); lines.forEach { l -> ToggleRow(l.take(60), l in on, { if (it) on += l else on -= l }) }
        NookButton("放進任務（${on.size}）", { val l = on.toList(); vm.exec { l.forEach { save(QuestEntity(TimeUtil.newId("q"), it.take(80), category = "life", note = "從筆記本來的", updatedAt = TimeUtil.nowIso())) } }; SoundFx.play(Cue.STAMP); LifaMessenger.banner("${l.size} 件事放進任務了", "筆記本", "stamp"); onClose() }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "stamp", enabled = on.isNotEmpty())
    }
}
