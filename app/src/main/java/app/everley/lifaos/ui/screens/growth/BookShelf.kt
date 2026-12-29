// File: app/src/main/java/app/everley/lifaos/ui/screens/growth/BookShelf.kt
package app.everley.lifaos.ui.screens.growth

import androidx.compose.ui.draw.drawBehind
import app.everley.lifaos.ui.components.snap
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.data.preferences.NoiseKind
import app.everley.lifaos.audio.NoisePlayer
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.BookEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.VocabCardEntity
import app.everley.lifaos.data.repository.READ_NOW
import app.everley.lifaos.data.repository.ShelfMath
import app.everley.lifaos.data.repository.bookDone
import app.everley.lifaos.data.repository.bookPage
import app.everley.lifaos.data.repository.readStart
import app.everley.lifaos.data.repository.readStop
import app.everley.lifaos.data.repository.readAway
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.art.SealArt
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.NumberPick
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.RoundSlider
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rememberNow
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

private val BOOK_STATUS = listOf(Option("reading", "在讀"), Option("want", "想讀"), Option("paused", "先放著"), Option("done", "讀完"))
private val COVERS = listOf(Color(0xFFE98F7E), Color(0xFF7FB79A), Color(0xFF8C9FE0), Color(0xFFE6B45C), Color(0xFF6FB7C4), Color(0xFFC492C9), Color(0xFFB98B62), Color(0xFFEFA0B6))
private val INK = Color(0xFF4A3A2C)

/** 沒有封面照片也看得出是哪一本：顏色照書名決定，讀完的蓋一個章。 */
@Composable
private fun Cover(b: BookEntity, modifier: Modifier = Modifier, x: RecordEntity? = null) {
    val c = COVERS[Math.floorMod(b.title.hashCode(), COVERS.size)]
    Box(modifier.aspectRatio(0.7f).shadow(5.dp, RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 16.dp, bottomEnd = 16.dp)).clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 16.dp, bottomEnd = 16.dp)).background(c)) {
        Box(Modifier.fillMaxHeight().width(9.dp).background(lerp(c, Color.Black, 0.16f)))
        x?.images?.firstOrNull()?.let { app.everley.lifaos.ui.components.Pic(it, Modifier.fillMaxSize(), edge = 480, description = b.title) }
        if (x?.images.isNullOrEmpty()) Column(Modifier.padding(start = 18.dp, end = 9.dp, top = 12.dp, bottom = 10.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xE6FFFBEC)).padding(9.dp)) {
            Text(b.title.replace("：", "：\n"), style = MaterialTheme.typography.titleSmall, color = INK, maxLines = 4, overflow = TextOverflow.Ellipsis)
            if (b.author.isNotBlank() && !(b.title.length > 9 && with(androidx.compose.ui.platform.LocalDensity.current) { MaterialTheme.typography.labelSmall.fontSize.toDp() } > 13.dp)) Text(b.author, style = MaterialTheme.typography.labelSmall, color = INK.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
        }
        if (b.status == "done") SealArt(54.dp, Modifier.align(Alignment.BottomEnd).padding(6.dp).graphicsLayer { rotationZ = -12f })
    }
}

/** 書架：封面排成一排一排。點一本進去，記讀到第幾頁、抄一句、邊讀邊計時，讀完蓋章。 */
@Composable
fun BooksScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val books = vm.rows("books") { it.bookDao().observeAll() }
    val xs = vm.recs(Rec.BOOKX).associateBy { it.refId }
    val logs = vm.recs(Rec.READ)
    val quotes = vm.recs(Rec.QUOTE).sortedByDescending { it.at }
    val now = vm.recs("readnow").firstOrNull { it.id == READ_NOW }
    var open by rememberSaveable { mutableStateOf(scope.sub) }
    var creating by remember { mutableStateOf(false) }
    val cur = books.firstOrNull { it.id == open }; var shelf by rememberSaveable { mutableStateOf("") }; var layer by remember { mutableStateOf<BookEntity?>(null) }; var tagOn by remember { mutableStateOf<BookEntity?>(null) }; val bc = androidx.compose.ui.platform.LocalContext.current; var rowsOn by remember { mutableStateOf(bc.getSharedPreferences("lifa_cal", 0).getBoolean("shelf_rows", false)) }; var tag by rememberSaveable { mutableStateOf("") }; fun tagsOf(id: String) = xs[id]?.d("tags").orEmpty().split(' ').filter { it.isNotBlank() }
    tagOn?.let { b -> app.everley.lifaos.ui.screens.tea.TextEditSheet("標籤（用空格分開）", tagsOf(b.id).joinToString(" "), "貼好", { tagOn = null }, 1) { t -> vm.exec { val x = database.recordDao().getById("bx_${b.id}") ?: RecordEntity("bx_${b.id}", Rec.BOOKX, b.title, refId = b.id, at = TimeUtil.nowIso()); save(x.with("tags" to t.trim().replace("#", "").replace(Regex("[\\s、，,]+"), " "))) }; tagOn = null } }
    layer?.let { b -> app.everley.lifaos.ui.screens.tea.TextEditSheet("放到哪一層", xs[b.id]?.d("shelf").orEmpty(), "放好", { layer = null }, 1) { t -> vm.exec { val x = database.recordDao().getById("bx_${b.id}") ?: RecordEntity("bx_${b.id}", Rec.BOOKX, b.title, refId = b.id, at = TimeUtil.nowIso()); save(x.with("shelf" to t.trim())) }; layer = null } }
    if (creating) BookEditor(vm, null, null) { creating = false }
    val take = rememberImport(vm) { open = it }
    if (cur != null) {
        BackHandler { SoundFx.play(Cue.BACK); open = "" }
        BookPage(scope, vm, cur, xs[cur.id], logs.filter { it.refId == cur.id }, quotes.filter { it.refId == cur.id }, now) { SoundFx.play(Cue.PAGE); open = "" }
        return
    }
    app.everley.lifaos.ui.components.Thumb("放一本") { creating = true }
    ScreenList {
        val month = logs.filter { it.at.startsWith(TimeUtil.todayKey().take(7)) }
        if (month.isNotEmpty()) item(key = "month") {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(p.surface).padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                LifaIcon("book", null, size = 32.dp)
                Text("這個月讀了 ${month.size} 次、${month.sumOf { it.num }.toInt()} 分鐘" + month.sumOf { it.num2 }.toInt().let { if (it > 0) "、$it 頁" else "" }, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(start = 12.dp))
            }
        }
        // 正在讀的那本一直排第一，一點就回去
        now?.let { n -> books.firstOrNull { it.id == n.refId } }?.let { b ->
            item(key = "now") {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(p.mix(p.star, 0.4f)).clickable(role = Role.Button) { open = b.id }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon("timer", null, size = 30.dp); Text("正在讀《${b.title}》", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f).padding(start = 10.dp)); LifaIcon("chev", null, size = 18.dp, tint = p.ink2)
                }
            }
        }
        item(key = "take") { NookButton("匯入書（EPUB、PDF、TXT、CBZ）", { take() }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "download") }
        item(key = "bh") { SectionHeader("書架 ${books.size}") { IconCircleButton(if (rowsOn) "grid" else "list", if (rowsOn) "用封面排" else "用清單排", { rowsOn = !rowsOn; bc.getSharedPreferences("lifa_cal", 0).edit().putBoolean("shelf_rows", rowsOn).apply() }, size = 42.dp) } }
        val tagAll = books.flatMap { tagsOf(it.id) }.groupingBy { it }.eachCount(); if (tagAll.isNotEmpty()) item(key = "tags") { app.everley.lifaos.ui.components.ChoiceChipRow(listOf(app.everley.lifaos.ui.components.ChipOption("", "不分標籤")) + tagAll.entries.sortedByDescending { it.value }.map { app.everley.lifaos.ui.components.ChipOption(it.key, it.key, "tag", it.value) }, tag, { tag = it }) }
        val shelves = xs.values.map { it.d("shelf") }.filter { it.isNotBlank() }.distinct().sorted(); if (shelves.isNotEmpty()) item(key = "shelves") { app.everley.lifaos.ui.components.ChoiceChipRow(listOf(app.everley.lifaos.ui.components.ChipOption("", "全部")) + shelves.map { app.everley.lifaos.ui.components.ChipOption(it, it, "folder") }, shelf, { shelf = it }) }
        if (books.isEmpty()) item { EmptyState("書架還空著。最近想看的、床邊那本，都可以先放上來。", icon = "book", action = { NookButton("放一本", { creating = true }, icon = "plus") }) }
        BOOK_STATUS.forEach { st ->
            val list = books.filter { it.status == st.value && (shelf.isBlank() || xs[it.id]?.d("shelf") == shelf) && (tag.isBlank() || tag in tagsOf(it.id)) }
            if (list.isNotEmpty()) {
                item(key = "h_${st.value}") { SectionHeader("${st.label} ${list.size}") }
                val row = list.sortedWith(compareBy({ xs[it.id]?.sortOrder ?: 0 }, { it.title }))
                if (rowsOn) { row.forEach { b -> item(key = "r_${b.id}") { Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.PAGE); open = b.id }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) { Cover(b, Modifier.width(46.dp), xs[b.id]); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(b.title, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 2); Hint((listOf(b.author) + tagsOf(b.id).map { "#$it" }).filter { it.isNotBlank() }.joinToString("　")); if (b.status == "reading") LifaProgressBar(ShelfMath.part(b, xs[b.id]), Modifier.padding(top = 6.dp), height = 6.dp) }; IconCircleButton("tag", "貼標籤", { tagOn = b }, size = 40.dp, background = p.surface2) } } }; return@forEach }
                item(key = "g_${st.value}") { val wood = p.mix(p.wood, 0.55f)
                    app.everley.lifaos.ui.components.DragGrid(row, { it.id }, { l -> vm.exec { l.forEachIndexed { i, b -> val x = database.recordDao().getById("bx_${b.id}") ?: RecordEntity("bx_${b.id}", Rec.BOOKX, b.title, refId = b.id, at = TimeUtil.nowIso()); if (x.sortOrder != i + 1) database.recordDao().upsert(x.copy(sortOrder = i + 1)) } } }, columns = 3, gap = 14.dp, menuTitle = { it.title },
                        menu = { b -> BOOK_STATUS.filter { it.value != b.status && it.value != "done" }.map { o -> app.everley.lifaos.ui.components.QuickItem("放到「${o.label}」", "book") { vm.save(b.copy(status = o.value, updatedAt = TimeUtil.nowIso())) } } + app.everley.lifaos.ui.components.QuickItem("放到哪一層", "folder") { layer = b } + app.everley.lifaos.ui.components.QuickItem("貼標籤", "tag") { tagOn = b } }) { b, lifted ->
                        Column(Modifier.drawBehind { if (!lifted) { val y = size.height - 12.dp.toPx(); drawRoundRect(wood, androidx.compose.ui.geometry.Offset(-8.dp.toPx(), y), androidx.compose.ui.geometry.Size(size.width + 16.dp.toPx(), 12.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(5.dp.toPx())) } }.clickable(role = Role.Button) { SoundFx.play(Cue.PAGE); open = b.id }.padding(bottom = 18.dp).semantics { contentDescription = "《${b.title}》" }) {
                            Cover(b, Modifier.fillMaxWidth(), xs[b.id]); if (b.status == "reading") LifaProgressBar(ShelfMath.part(b, xs[b.id]), Modifier.padding(top = 7.dp), height = 7.dp) } }
                }
            }
        }
        if (quotes.isNotEmpty()) {
            item { SectionHeader("抄下來的 ${quotes.size}") }
            quotes.take(6).forEach { q -> item(key = q.id) { QuoteStrip(vm, q, books.firstOrNull { it.id == q.refId }?.title.orEmpty()) } }
        }
    }
}

@Composable
private fun BookPage(scope: AppScope, vm: LifaViewModel, b: BookEntity, x: RecordEntity?, logs: List<RecordEntity>, quotes: List<RecordEntity>, now: RecordEntity?, onBack: () -> Unit) {
    val p = LifaTheme.colors
    var editing by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf("") }
    var copying by remember { mutableStateOf(false) }
    var word by remember { mutableStateOf(false) }; var fin by remember { mutableStateOf(false) }; if (fin) FinishCard(b, x, logs, quotes) { fin = false }
    val page = ShelfMath.page(x); val pages = ShelfMath.pages(x)
    val mine = now?.refId == b.id
    var reading by rememberSaveable(b.id) { mutableStateOf(false) }
    // 合上電子書就等於「讀到這裡」：時間和進度自己記好
    if (reading) { val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current; androidx.compose.runtime.DisposableEffect(owner) { var gone = 0L; val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_STOP) gone = System.currentTimeMillis() else if (e == androidx.lifecycle.Lifecycle.Event.ON_START && gone > 0) { val ms = System.currentTimeMillis() - gone; gone = 0; if (ms > 30_000) vm.exec { readAway(ms) } } }; owner.lifecycle.addObserver(o); onDispose { owner.lifecycle.removeObserver(o) } } }
    if (reading && x != null) { val shut = { reading = false; val at = ShelfMath.page(x); vm.act(b.title, "book") { readStop(at) } }; if (x.d("fmt") in setOf("pdf", "cbz")) PdfScreen(scope, b, x) { shut() } else ReaderScreen(vm, b, x) { shut() } }
    if (editing) BookEditor(vm, b, x) { editing = false }
    if (copying) CrudSheet(
        "抄一句", listOf(FieldSpec.Text("t", "哪一句", required = true, multiline = true), FieldSpec.Number("page", "第幾頁", max = 9999.0)), mapOf("t" to "", "page" to page), onDismiss = { copying = false }, icon = "quote", isNew = true,
        onSave = { v -> SoundFx.play(Cue.PENCIL); vm.put(RecordEntity(TimeUtil.newId("qt"), Rec.QUOTE, title = v.str("t").trim(), refId = b.id, at = TimeUtil.nowIso(), data = mapOf("page" to v.int("page").toString())), "抄好了", "quote"); null },
    )
    if (word) CrudSheet(
        "《${b.title}》的生字", listOf(FieldSpec.Text("word", "英文", required = true), FieldSpec.Text("zh", "中文"), FieldSpec.Text("line", "書裡的那一句", multiline = true)), mapOf("word" to "", "zh" to "", "line" to ""), onDismiss = { word = false }, icon = "feather", isNew = true,
        onSave = { v -> vm.save(VocabCardEntity(id = TimeUtil.newId("vc"), word = v.str("word").trim(), zh = v.str("zh"), examples = listOf(v.str("line")).filter { it.isNotBlank() }, imagery = "《${b.title}》", source = "book", createdAt = TimeUtil.nowIso()), v.str("word").trim()); null },
    )
    // stop：讀到這裡，問一下第幾頁；page：只改頁數；pages：這本一共幾頁
    if (ask.isNotEmpty()) NumberPick(
        if (ask == "pages") "這本一共幾頁？" else "讀到第幾頁？", (if (ask == "pages") pages else page).toDouble(), 0, 0.0, if (ask == "pages" || pages == 0) 9999.0 else pages.toDouble(),
        { if (ask == "stop") { val at = page; vm.act(b.title, "book") { readStop(at) } }; ask = "" },
    ) { n ->
        val v = n.toInt()
        when (ask) { "stop" -> vm.act(b.title, "book") { readStop(v) }; "pages" -> vm.exec { bookPage(b.id, page, v) }; else -> vm.exec { bookPage(b.id, v) } }
        ask = ""
    }
    ScreenList {
        item(key = "top") {
            Row(verticalAlignment = Alignment.Top) {
                Cover(b, Modifier.width(128.dp), x)
                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(b.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.weight(1f))
                        IconCircleButton("back", "回書架", onBack)
                    }
                    if (b.author.isNotBlank()) Text(b.author, style = MaterialTheme.typography.bodyMedium, color = p.ink2)
                    val total = logs.sumOf { it.num }.toInt()
                    Hint(listOf(x?.d("done").orEmpty().let { if (it.isBlank()) "" else "$it 讀完" }, if (logs.isNotEmpty()) "讀了 ${logs.size} 次、$total 分鐘" else "", ShelfMath.left(x, logs)?.takeIf { b.status == "reading" }?.let { "照你的速度，大概再 ${if (it >= 60) "${it / 60} 小時 ${it % 60} 分" else "$it 分鐘"}" }.orEmpty()).filter { it.isNotBlank() }.joinToString("\n"), Modifier.padding(top = 6.dp))
                    NookButton("編輯", { editing = true }, Modifier.padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "edit", small = true)
                }
            }
        }
        if (b.status == "done") item(key = "fin") { NookButton("做一張讀完的卡片", { fin = true }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "image") }
        val file = x?.d("file").orEmpty()
        if (file.isNotBlank()) item(key = "ebook") { NookButton(if (b.status == "done") "再讀一次" else if (x!!.d("pos").isBlank()) "翻開來讀" else "接著讀", { SoundFx.play(Cue.PAGE); if (now?.refId != b.id) vm.exec { readStart(b.id) }; reading = true }, Modifier.fillMaxWidth(), kind = if (b.status == "done") ButtonKind.SOFT else ButtonKind.LEAF, icon = "book", big = true) }
        if (mine || file.isBlank()) item(key = "read") {
            if (mine) Reading(vm, now!!) { ask = "stop" }
            else if (file.isBlank()) NookButton(if (b.status == "done") "再讀一次" else "開始讀", { vm.exec { readStart(b.id) } }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "play", big = true, cue = Cue.PAGE)
        }
        item(key = "page") {
            LifaCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).clickable(role = Role.Button, onClickLabel = "改頁數") { ask = "page" }.padding(6.dp)) {
                        Text("讀到", style = MaterialTheme.typography.labelMedium, color = p.ink2)
                        Text(if (pages > 0 || page > 0) "第 $page 頁" else "${b.progress}%", style = MaterialTheme.typography.headlineMedium, color = p.ink)
                    }
                    NookButton(if (pages > 0) "共 $pages 頁" else "一共幾頁？", { ask = "pages" }, kind = ButtonKind.SOFT, small = true)
                }
                if (pages > 0) {
                    var at by remember(page) { mutableStateOf(page.toFloat()) }
                    RoundSlider(at, { at = it }, 0f..pages.toFloat(), p.leaf, "讀到第幾頁", Modifier.padding(top = 4.dp), step = 1f) { val v = at.toInt(); vm.exec { bookPage(b.id, v) } }
                } else LifaProgressBar(b.progress / 100f, Modifier.padding(top = 10.dp), height = 10.dp)
                if (b.status != "done") NookButton("讀完了，蓋章", { vm.did("讀完《${b.title}》", "stamp", "記在書架和事件簿", "books/${b.id}", popup = "讀完一本了") { bookDone(b.id) } }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = if (pages > 0 && page >= pages) ButtonKind.LEAF else ButtonKind.GHOST, icon = "stamp", cue = Cue.STAMP_BIG)
            }
        }
        item(key = "acts") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NookButton("抄一句", { copying = true }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "quote")
                NookButton("記一個生字", { word = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "feather")
            }
        }
        item(key = "digest") { var on by remember { mutableStateOf(false) }; app.everley.lifaos.ui.components.ListRow("我的筆記整理", subtitle = "畫線、生字、摘抄、心得放在一起，可以存成檔案", icon = "memo", onClick = { SoundFx.play(Cue.OPEN); on = true }); if (on) NotesPage(vm, b, quotes) { on = false } }
        if (b.note.isNotBlank()) item(key = "note") { LifaCard { Text("心得", style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(b.note, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp)) } }
        if (quotes.isNotEmpty()) item { SectionHeader("抄下來的 ${quotes.size}") }
        quotes.forEach { q -> item(key = q.id) { QuoteStrip(vm, q, "") } }
        if (logs.isNotEmpty()) {
            item { SectionHeader("讀過的時候") }
            item(key = "logs") { Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { logs.sortedByDescending { it.at }.take(20).forEach { l -> Column(Modifier.clip(RoundedCornerShape(22.dp)).background(p.surface).padding(horizontal = 14.dp, vertical = 10.dp)) { Hint(TimeUtil.friendly(l.at)); Text("${l.num.toInt()} 分鐘" + if (l.num2 > 0) "・${l.num2.toInt()} 頁" else "", style = MaterialTheme.typography.titleSmall, color = p.ink) } } } }
        }
    }
}

/** 正在讀：只有過了多久、要不要一點聲音，和一顆「讀到這裡」。 */
@Composable
private fun Reading(vm: LifaViewModel, n: RecordEntity, onStop: () -> Unit) {
    val p = LifaTheme.colors
    val t = rememberNow(true, 1000)
    val sec = ((t - (n.d("t0").toLongOrNull() ?: t)) / 1000).coerceAtLeast(0)
    val noise by NoisePlayer.playing.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(38.dp)).background(p.mix(p.star, 0.3f)).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(if (sec >= 3600) "%d:%02d:%02d".format(sec / 3600, sec / 60 % 60, sec % 60) else "%02d:%02d".format(sec / 60, sec % 60), style = MaterialTheme.typography.displayLarge, color = p.ink)
        Text("慢慢讀，離開這一頁也會繼續算", style = MaterialTheme.typography.bodyMedium, color = p.ink2)
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(NoiseKind.OFF to "安靜", NoiseKind.RAIN to "雨聲", NoiseKind.FIRE to "爐火", NoiseKind.FOREST to "森林").forEach { (k, w) -> PillToggle(w, noise == k, { vm.setNoise(k) }) }
        }
        NookButton("讀到這裡", onStop, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "check", big = true)
    }
}

/** 抄下來的一句：像夾在書裡的紙條。點一下可以改、可以丟掉；旁邊那顆是複製。 */
@Composable
private fun QuoteStrip(vm: LifaViewModel, q: RecordEntity, book: String) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    var edit by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 26.dp, bottomEnd = 26.dp)).background(p.surface).clickable(role = Role.Button) { edit = true }, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.padding(vertical = 12.dp).width(6.dp).height(46.dp).clip(RoundedCornerShape(3.dp)).background(p.star))
        Column(Modifier.weight(1f).padding(start = 12.dp, top = 12.dp, bottom = 12.dp)) {
            Text(q.title, style = MaterialTheme.typography.bodyLarge, color = p.ink)
            Hint(listOf(if (book.isBlank()) "" else "《$book》", q.d("page").takeIf { it.isNotBlank() && it != "0" }?.let { "第 $it 頁" }.orEmpty()).filter { it.isNotBlank() }.joinToString("　"))
        }
        IconCircleButton("copy", "複製這一句", { app.everley.lifaos.ui.components.ShareOut.copy(ctx, q.title, "抄下來的") }, Modifier.padding(end = 8.dp), background = Color.Transparent, tint = p.ink3)
    }
    if (edit) CrudSheet(
        "這一句", listOf(FieldSpec.Text("t", "哪一句", required = true, multiline = true), FieldSpec.Number("page", "第幾頁", max = 9999.0)), mapOf("t" to q.title, "page" to (q.d("page").toIntOrNull() ?: 0)), onDismiss = { edit = false }, icon = "quote", isNew = false,
        onSave = { v -> vm.save(q.with("page" to v.int("page").toString()).copy(title = v.str("t").trim())); null }, onDelete = { vm.delete(q) },
    )
}

@Composable
private fun BookEditor(vm: LifaViewModel, b: BookEntity?, x: RecordEntity?, onClose: () -> Unit) {
    val base = b ?: BookEntity(id = TimeUtil.newId("bk"), title = "")
    CrudSheet(
        title = if (b == null) "放一本書上架" else "編輯書",
        fields = listOf(FieldSpec.Text("title", "書名", required = true), FieldSpec.Text("author", "作者"), FieldSpec.Pick("status", "狀態", BOOK_STATUS), FieldSpec.Number("pages", "一共幾頁（不知道就 0）", max = 9999.0), FieldSpec.Text("note", "心得", multiline = true)),
        initial = mapOf("title" to base.title, "author" to base.author, "status" to base.status, "pages" to ShelfMath.pages(x), "note" to base.note),
        onDismiss = onClose, icon = "book", isNew = b == null,
        onSave = { v ->
            val n = base.copy(title = v.str("title").trim(), author = v.str("author").trim(), status = v.str("status").ifBlank { "want" }, note = v.str("note"), updatedAt = TimeUtil.nowIso())
            val pages = v.int("pages")
            vm.exec { save(n); if (pages != ShelfMath.pages(x)) { bookPage(n.id, ShelfMath.page(x), pages); save(database.bookDao().getById(n.id)!!.copy(status = n.status)) } }; null
        },
        onDelete = b?.let { e -> { vm.delete(e) } },
    )
}

/** 讀完的那張卡：封面、讀了多久、最喜歡的一句。可以存下來，也可以拿去分享。 */
@Composable
private fun FinishCard(b: BookEntity, x: RecordEntity?, logs: List<RecordEntity>, quotes: List<RecordEntity>, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = androidx.compose.runtime.rememberCoroutineScope(); val snap = app.everley.lifaos.ui.components.rememberSnapper(); var pick by remember { mutableStateOf(0) }; val c = COVERS[Math.floorMod(b.title.hashCode(), COVERS.size)]
    app.everley.lifaos.ui.screens.tea.TeaSheet(onClose) {
        Column(Modifier.fillMaxWidth().snap(snap).clip(RoundedCornerShape(30.dp)).background(lerp(c, Color(0xFFFFFBEC), 0.72f)).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("讀完了", style = MaterialTheme.typography.labelLarge, color = INK.copy(alpha = 0.6f)); Cover(b, Modifier.padding(vertical = 14.dp).width(150.dp), x); Text(b.title, style = MaterialTheme.typography.headlineSmall, color = INK, textAlign = androidx.compose.ui.text.style.TextAlign.Center); if (b.author.isNotBlank()) Text(b.author, style = MaterialTheme.typography.bodyMedium, color = INK.copy(alpha = 0.7f))
            val a = TimeUtil.dateOf(x?.d("start").orEmpty()); val z = TimeUtil.dateOf(x?.d("done").orEmpty()); val min = logs.sumOf { it.num }.toInt()
            Text(listOfNotNull(if (a != null && z != null) "${TimeUtil.daysBetween(a, z) + 1} 天" else null, if (min > 0) (if (min >= 60) "${min / 60} 小時 ${min % 60} 分" else "$min 分鐘") else null, if (logs.isNotEmpty()) "翻開 ${logs.size} 次" else null, ShelfMath.pages(x).takeIf { it > 0 }?.let { "$it 頁" }).joinToString("・"), style = MaterialTheme.typography.titleSmall, color = INK, modifier = Modifier.padding(top = 10.dp))
            quotes.getOrNull(pick)?.let { Text("「${it.title}」", style = MaterialTheme.typography.bodyLarge, color = INK, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 6, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 14.dp)) }
        }
        if (quotes.size > 1) NookButton("換一句", { pick = (pick + 1) % quotes.size; SoundFx.play(Cue.PAGE) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "quote")
        NookButton("存成圖片", { co.launch { snap.bitmap()?.let { app.everley.lifaos.ui.components.ShareOut.send(ctx, app.everley.lifaos.ui.components.ShareOut.png(ctx, it, "讀完-${b.title.take(20)}.png"), "image/png", b.title) } } }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.LEAF, icon = "download")
    }
}
