// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/ArtScreens.kt
package app.everley.lifaos.ui.screens.studio

import app.everley.lifaos.ui.components.viewable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.ArtDesk
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.SocialPostEntity
import app.everley.lifaos.data.local.entity.TeaState
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.addIncome
import app.everley.lifaos.data.repository.artPractice
import app.everley.lifaos.data.repository.teaReact
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.PicStore
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.SketchState
import app.everley.lifaos.ui.components.FullSketch
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.num
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val ART_KINDS = listOf("完成", "草稿", "OC", "委託", "練習", "設計", "同人")

/** 作品：一張圖只要上傳一次，OC、委託、作品集、茶話都用同一張。 */
@Composable
fun ArtScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    val works = vm.rows("rec_artwork") { it.recordDao().observeKind(Rec.ARTWORK) }.sortedByDescending { it.at }
    var kind by rememberSaveable { mutableStateOf("all") }
    var open by rememberSaveable { mutableStateOf(scope.sub) }
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { l ->
        if (l.isNotEmpty()) co.launch { val got = withContext(Dispatchers.IO) { l.mapNotNull { PicStore.save(ctx, it, 2000) } }; if (got.isNotEmpty()) edit = RecordEntity(TimeUtil.newId("aw"), Rec.ARTWORK, images = got, tag = if (kind == "all" || kind == "fav") "完成" else kind, at = TimeUtil.nowIso()) }
    }
    val shown = works.filter { kind == "all" || kind == "fav" && it.fav || it.tag == kind }
    ScreenList {
        item { NookButton("放一張作品進來", { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.fillMaxWidth(), kind = ButtonKind.STAR, icon = "image", big = true) }
        item { ChoiceChipRow(listOf(ChipOption("all", "全部", count = works.size), ChipOption("fav", "作品集", "star", works.count { it.fav })) + ART_KINDS.map { k -> ChipOption(k, k, count = works.count { it.tag == k }) }, kind, { kind = it }) }
        if (shown.isEmpty()) item { EmptyState(if (works.isEmpty()) "第一張不用是最好的那張。舊圖、草稿、三條線都可以。" else "這一類還沒有。", icon = "palette", action = { NookButton("去畫三條線", { scope.open("practice") }, kind = ButtonKind.SOFT, icon = "brush") }) }
        shown.chunked(3).forEach { r ->
            item(key = "r_" + r.first().id) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    r.forEach { w ->
                        Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(20.dp)).clickable { SoundFx.play(Cue.TAP); open = w.id }) {
                            Pic(w.images.firstOrNull().orEmpty(), Modifier.fillMaxSize(), edge = 480, description = w.title)
                            if (w.fav) LifaIcon("star", "在作品集裡", Modifier.align(Alignment.TopEnd).padding(6.dp), size = 24.dp)
                            if (w.images.size > 1) LifaIcon("grid", null, Modifier.align(Alignment.TopStart).padding(6.dp), size = 20.dp)
                        }
                    }
                    repeat(3 - r.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        item { Hint("點星星就會放進作品集，最多 12 張，在接案桌可以輸出成一頁。") }
    }
    works.firstOrNull { it.id == open }?.let { w -> ArtDetail(scope, w, { open = "" }) { edit = w } }
    edit?.let { w -> ArtEditor(vm, w, works.none { it.id == w.id }) { edit = null } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArtDetail(scope: AppScope, w: RecordEntity, onClose: () -> Unit, onEdit: () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val ocs = vm.rows("ocs") { it.ocDao().observeAll() }
    val sps = vm.rows("species") { it.speciesDao().observeAll() }
    val bts = vm.rows("bounties") { it.bountyDao().observeAll() }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        app.everley.lifaos.ui.components.BarsTone(p.isDark)
        Column(Modifier.fillMaxSize().background(p.paper).statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconCircleButton("back", "返回", onClose)
                Text(w.title.ifBlank { "沒有名字的一張" }, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f).padding(horizontal = 10.dp), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                IconCircleButton("star", if (w.fav) "從作品集拿掉" else "放進作品集", { SoundFx.play(Cue.PICK); vm.save(w.copy(fav = !w.fav)) }, tint = if (w.fav) p.star else p.ink3)
                IconCircleButton("edit", "編輯", onEdit, Modifier.padding(start = 6.dp))
            }
            val pager = rememberPagerState { w.images.size.coerceAtLeast(1) }
            HorizontalPager(pager, Modifier.fillMaxWidth().padding(top = 14.dp).height(400.dp).clip(RoundedCornerShape(28.dp))) { i -> Pic(w.images.getOrElse(i) { "" }, Modifier.fillMaxSize().viewable(w.images, i, w.title), edge = 1440, contentScale = ContentScale.Fit, background = p.surface) }
            if (w.images.size > 1) Text("${pager.currentPage + 1} / ${w.images.size}", style = MaterialTheme.typography.labelMedium, color = p.ink3, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp))
            FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TagChip(w.tag, accent = p.sakura)
                ocs.firstOrNull { it.id == w.d("oc") }?.let { TagChip(it.name, icon = "bulb", accent = p.orange) }
                sps.firstOrNull { it.id == w.d("species") }?.let { TagChip(it.name, icon = "leaf", accent = p.leaf) }
                bts.firstOrNull { it.id == w.d("bounty") }?.let { TagChip(it.title, icon = "seal", accent = p.wood) }
                if (w.num > 0) TagChip("%.1f 小時".format(w.num), icon = "timer")
                if (w.num2 > 0) TagChip(GameMath.formatNt(w.num2.toLong()), icon = "wallet", accent = p.leaf)
                if (w.num > 0 && w.num2 > 0) TagChip("時薪 ${GameMath.formatNt((w.num2 / w.num).toLong())}", accent = p.star)
            }
            if (w.body.isNotBlank()) Text(w.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 12.dp))
            Text(TimeUtil.friendly(w.at), style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.padding(top = 6.dp))
            Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("貼到茶話", {
                    val x = SocialPostEntity(TimeUtil.newId("sp"), TeaWho.ME, text = w.body.ifBlank { w.title }, images = w.images, tags = listOf(w.tag), people = listOfNotNull(ocs.firstOrNull { it.id == w.d("oc") }?.name), card = "art|${w.title.ifBlank { "作品" }}|", state = TeaState.LIVE, at = TimeUtil.nowIso(), asId = vm.who.value.tea.id)
                    vm.exec { save(x); teaReact(x) }; onClose(); scope.open("tea")
                }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "teacup")
                NookButton("幫這張寫貼文", { onClose(); scope.open("desk/post:${w.id}") }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "feather")
            }
        }
    }
}

@Composable
private fun ArtEditor(vm: LifaViewModel, w: RecordEntity, isNew: Boolean, onClose: () -> Unit) {
    val ocs = vm.rows("ocs") { it.ocDao().observeAll() }
    val sps = vm.rows("species") { it.speciesDao().observeAll() }
    val bts = vm.rows("bounties") { it.bountyDao().observeAll() }
    CrudSheet(
        if (isNew) "新作品" else "編輯作品",
        listOf(
            FieldSpec.Text("title", "名字", placeholder = "沒有名字也可以"), FieldSpec.Pick("tag", "類型", ART_KINDS.map { Option(it, it) }),
            FieldSpec.Pick("oc", "畫的是哪個 OC", listOf(Option("", "不連")) + ocs.map { Option(it.id, it.name) }), FieldSpec.Pick("species", "物種", listOf(Option("", "不連")) + sps.map { Option(it.id, it.name) }),
            FieldSpec.Pick("bounty", "哪一張委託", listOf(Option("", "不連")) + bts.filter { it.kind == "commission" }.map { Option(it.id, it.title) }),
            FieldSpec.Number("hours", "畫了幾小時", decimals = 1, max = 999.0), FieldSpec.Number("price", "賣了多少（沒賣就空著）", max = 1_000_000.0), FieldSpec.Text("body", "想記的話", multiline = true),
        ),
        mapOf("title" to w.title, "tag" to w.tag, "oc" to w.d("oc"), "species" to w.d("species"), "bounty" to w.d("bounty"), "hours" to w.num, "price" to w.num2, "body" to w.body),
        onDismiss = onClose, icon = "palette", isNew = isNew,
        onSave = { v ->
            val x = w.copy(title = v.str("title").trim(), tag = v.str("tag").ifBlank { "完成" }, num = v.num("hours"), num2 = v.num("price"), body = v.str("body").trim()).with("oc" to v.str("oc"), "species" to v.str("species"), "bounty" to v.str("bounty"))
            if (isNew) vm.act("作品收好了", "palette") { save(x); artPractice(12, "作品") } else vm.save(x)
            null
        },
        onDelete = if (isNew) null else ({ vm.delete(w) }),
    )
}

// ───────────────────────────── 三條線 ─────────────────────────────

/** 三條線練習：每天一題，從三條線開始，畫完三條就算完成。 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun PracticeScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val co = rememberCoroutineScope()
    val logs = vm.rows("rec_practice") { it.recordDao().observeKind(Rec.PRACTICE) }.sortedByDescending { it.at }
    var skip by rememberSaveable { mutableIntStateOf(0) }
    val q = remember(skip) { ArtDesk.prompt(TimeUtil.today().toEpochDay(), skip) }
    val st = remember { SketchState() }
    var busy by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(false) }
    val month = logs.filter { TimeUtil.dateOf(it.at)?.month == TimeUtil.today().month }
    fun keep(asArt: Boolean) {
        if (busy) return
        if (st.count < 3) { LifaMessenger.banner("再 ${3 - st.count} 條就好", "三條線", "brush"); return }
        busy = true
        co.launch {
            val ref = withContext(Dispatchers.IO) { PicStore.saveBitmap(st.render(1080, null, Color(0xFFFFFDF4))) }
            val now = TimeUtil.nowIso()
            val n = st.count
            vm.act("今天的三條線", "brush") {
                save(RecordEntity(TimeUtil.newId("pr"), Rec.PRACTICE, title = q.name, images = listOf(ref), num = n.toDouble(), at = now))
                if (asArt) save(RecordEntity(TimeUtil.newId("aw"), Rec.ARTWORK, title = "練習：${q.name}", images = listOf(ref), tag = "練習", at = now))
                artPractice(if (n > 12) 16 else 10, "三條線")
            }
            SoundFx.play(Cue.STAMP); st.clear(); skip++; busy = false
        }
    }
    if (open) FullSketch(
        st, q.name, q.lines.mapIndexed { i, l -> "${i + 1}. $l" }.joinToString("\n"), Color(0xFFFFFDF4), if (st.count < 3) "再 ${3 - st.count} 條" else "畫好了",
        onOk = { if (st.count < 3) LifaMessenger.banner("再 ${3 - st.count} 條就好", "三條線", "brush") else open = false }, onClose = { open = false }, onStroke = { if (st.count <= 3) SoundFx.step(st.count) },
    ) { Text(q.lines.getOrNull(st.count) ?: "還想畫的話：${q.more}", style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 2) }
    ScreenList(Modifier) {
        item {
            LifaCard(accent = p.orange) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon(q.icon, null, size = 46.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text("今天畫「${q.name}」", style = MaterialTheme.typography.titleLarge, color = p.ink); Text("三條就算完成", style = MaterialTheme.typography.bodySmall, color = p.ink2) }
                    NookButton("換一題", { skip++; st.clear() }, kind = ButtonKind.GHOST, icon = "refresh", small = true)
                }
                FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    q.lines.forEachIndexed { i, l ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(24.dp).clip(CircleShape).background(if (st.count > i) p.leaf else p.surface2), contentAlignment = Alignment.Center) { if (st.count > i) LifaIcon("check", null, size = 15.dp, tint = Color.White) else Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = p.ink2) }
                            Text(l, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(start = 7.dp))
                        }
                    }
                }
                NookButton(if (st.count == 0) "攤開紙來畫" else "接著畫（${st.count} 條）", { SoundFx.play(Cue.PAGE); open = true }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "brush", big = true)
                if (st.count >= 3) Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NookButton("畫好了", { keep(false) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "check")
                    NookButton("也收進作品", { keep(true) }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "palette")
                }
            }
        }
        item { Hint("還想畫的話：${q.more}") }
        item { NookButton("我畫在別的地方，三條畫完了", { vm.act("今天的三條線", "brush") { save(RecordEntity(TimeUtil.newId("pr"), Rec.PRACTICE, title = q.name, num = 3.0, at = TimeUtil.nowIso())); artPractice(10, "三條線") }; skip++ }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST) }
        if (logs.isNotEmpty()) {
            item { SectionHeader("畫過 ${logs.size} 次・這個月 ${month.size} 次") }
            item { Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { logs.filter { it.images.isNotEmpty() }.take(30).forEach { r -> Column(horizontalAlignment = Alignment.CenterHorizontally) { Pic(r.images.first(), Modifier.size(104.dp).clip(RoundedCornerShape(20.dp)).viewable(r.images, 0, r.title), edge = 220); Text(r.title, style = MaterialTheme.typography.labelSmall, color = p.ink2, modifier = Modifier.padding(top = 4.dp)) } } } }
        }
    }
}

// ───────────────────────────── 設計批次 ─────────────────────────────

private val D_STATES = listOf("想法", "草稿", "上色", "上架", "保留", "賣出")

/** 設計批次：一次開五隻角色設計，每一隻的狀態、價格、買家和付款方式都記在一起。 */
@Composable
fun BatchScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val batches = vm.rows("rec_batch") { it.recordDao().observeKind(Rec.BATCH) }.sortedByDescending { it.at }
    val designs = vm.rows("rec_design") { it.recordDao().observeKind(Rec.DESIGN) }
    var newB by remember { mutableStateOf(false) }
    var editB by remember { mutableStateOf<RecordEntity?>(null) }
    var editD by remember { mutableStateOf<RecordEntity?>(null) }
    val sold = designs.filter { it.state == "賣出" }
    ScreenList {
        item {
            LifaCard(accent = p.indigo) {
                Text("一次開五隻", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Text("同一個主題畫五隻，配色和姿勢可以共用，上架也只要寫一次。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                if (sold.isNotEmpty()) Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { TagChip("賣出 ${sold.size} 隻", icon = "seal", accent = p.leaf); TagChip(GameMath.formatNt(sold.sumOf { it.num2 }.toLong()), icon = "wallet", accent = p.star) }
                NookButton("開新的一批", { newB = true }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.STAR, icon = "plus")
            }
        }
        if (batches.isEmpty()) item { EmptyState("第一批想畫什麼？例如「茶點」「雨天」「深海」。", icon = "grid") }
        batches.forEach { b ->
            val mine = designs.filter { it.refId == b.id }.sortedBy { it.sortOrder }
            item(key = b.id) {
                LifaCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(b.title, style = MaterialTheme.typography.titleLarge, color = p.ink); Text("${mine.count { D_STATES.indexOf(it.state) >= 3 }} 隻上架・${mine.count { it.state == "賣出" }} 隻找到主人", style = MaterialTheme.typography.labelMedium, color = p.ink2) }
                        IconCircleButton("edit", "編輯這一批", { editB = b }, size = 40.dp)
                    }
                    LifaProgressBar(mine.sumOf { D_STATES.indexOf(it.state).coerceAtLeast(0) } / (5f * mine.size.coerceAtLeast(1)), Modifier.padding(vertical = 10.dp), color = p.indigo)
                    Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        mine.forEach { d ->
                            Column(Modifier.width(118.dp).clip(RoundedCornerShape(22.dp)).background(p.paper).clickable { editD = d }.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                if (d.images.isNotEmpty()) Pic(d.images.first(), Modifier.size(102.dp).clip(RoundedCornerShape(16.dp)), edge = 220) else Box(Modifier.size(102.dp).clip(RoundedCornerShape(16.dp)).background(p.surface2), contentAlignment = Alignment.Center) { LifaIcon("rabbit", null, size = 54.dp) }
                                Text(d.title.ifBlank { "第 ${d.sortOrder + 1} 隻" }, style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                                Text(d.state + if (d.num2 > 0) "・${GameMath.formatNt(d.num2.toLong())}" else "", style = MaterialTheme.typography.labelSmall, color = if (d.state == "賣出") p.inkOf(p.leaf) else p.ink2, textAlign = TextAlign.Center)
                                val i = D_STATES.indexOf(d.state)
                                if (i in 0..3) NookButton("→ ${D_STATES[if (i == 3) 5 else i + 1]}", { if (i == 3) editD = d.copy(state = "賣出") else vm.save(d.copy(state = D_STATES[i + 1])) }, kind = ButtonKind.GHOST, small = true)
                            }
                        }
                        Box(Modifier.size(70.dp, 150.dp).clip(RoundedCornerShape(22.dp)).background(p.surface2).clickable { vm.save(RecordEntity(TimeUtil.newId("ds"), Rec.DESIGN, refId = b.id, state = "想法", sortOrder = mine.size, num2 = b.num2, at = TimeUtil.nowIso())) }, contentAlignment = Alignment.Center) { LifaIcon("plus", "再加一隻", size = 26.dp, tint = p.ink3) }
                    }
                    if (b.body.isNotBlank()) Hint(b.body, Modifier.padding(top = 8.dp))
                }
            }
        }
    }
    if (newB || editB != null) {
        val b = editB ?: RecordEntity(TimeUtil.newId("ba"), Rec.BATCH, at = TimeUtil.nowIso(), num2 = 500.0)
        CrudSheet(
            if (editB == null) "開新的一批" else "編輯這一批", listOf(FieldSpec.Text("title", "主題", required = true, placeholder = "例如：茶點、雨天、深海"), FieldSpec.Number("price", "一隻大概賣多少", max = 100_000.0), FieldSpec.Text("body", "共同的規則或靈感", multiline = true)),
            mapOf("title" to b.title, "price" to b.num2, "body" to b.body), onDismiss = { newB = false; editB = null }, icon = "grid", isNew = editB == null, note = if (editB == null) "會先開五個空位，可以再加。" else "",
            onSave = { v ->
                val x = b.copy(title = v.str("title").trim(), num2 = v.num("price"), body = v.str("body").trim()); val fresh = editB == null
                vm.exec { save(x); if (fresh) repeat(5) { i -> save(RecordEntity(TimeUtil.newId("ds"), Rec.DESIGN, refId = x.id, state = "想法", sortOrder = i, num2 = x.num2, at = TimeUtil.nowIso())) } }; null
            },
            onDelete = editB?.let { e -> { vm.exec { database.recordDao().getKind(Rec.DESIGN).filter { it.refId == e.id }.forEach { delete(it) }; delete(e) } } },
        )
    }
    editD?.let { d ->
        val saved = designs.firstOrNull { it.id == d.id }
        CrudSheet(
            d.title.ifBlank { "第 ${d.sortOrder + 1} 隻" },
            listOf(
                FieldSpec.Picture("pic", "圖", round = false), FieldSpec.Text("title", "名字或編號"), FieldSpec.Pick("state", "狀態", D_STATES.map { Option(it, it) }), FieldSpec.Number("price", "價格", max = 1_000_000.0),
                FieldSpec.Text("buyer", "買家"), FieldSpec.Pick("pay", "付款方式", listOf("賣貨便", "duidui", "轉帳", "PayPal", "其他").map { Option(it, it) }), FieldSpec.Number("hours", "畫了幾小時", decimals = 1, max = 999.0), FieldSpec.Text("body", "備註", multiline = true),
            ),
            mapOf("pic" to d.images.firstOrNull().orEmpty(), "title" to d.title, "state" to d.state, "price" to d.num2, "buyer" to d.d("buyer"), "pay" to d.d("pay").ifBlank { "賣貨便" }, "hours" to d.num, "body" to d.body),
            onDismiss = { editD = null }, icon = "palette", isNew = false,
            onSave = { v ->
                val x = d.copy(images = listOf(v.str("pic")).filter { it.isNotBlank() }, title = v.str("title").trim(), state = v.str("state").ifBlank { "想法" }, num2 = v.num("price"), num = v.num("hours"), body = v.str("body")).with("buyer" to v.str("buyer"), "pay" to v.str("pay"))
                val justSold = x.state == "賣出" && saved?.state != "賣出" && x.num2 > 0
                vm.exec { save(x) }
                if (justSold) LifaMessenger.ask("「${x.title.ifBlank { "這一隻" }}」找到主人了！要把 ${GameMath.formatNt(x.num2.toLong())} 記到帳本嗎？", listOf("記到帳本", "還沒收到錢"), who = "設計批次") { i -> if (i == 0) vm.act("賣出一隻", "seal", popup = true, title = "找到主人了！") { addIncome(x.num2.toLong(), "角色設計：${x.title.ifBlank { "第 ${x.sortOrder + 1} 隻" }}", if (x.d("pay") in setOf("賣貨便", "duidui")) x.d("pay") else "委託收入", x.d("pay")); artPractice(25, "賣出設計") } }
                null
            },
            onDelete = { vm.delete(saved ?: d) },
        )
    }
}
