// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/TeaCompose.kt
package app.everley.lifaos.ui.screens.tea

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.SocialPostEntity
import app.everley.lifaos.data.local.entity.TeaState
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.data.content.LivingBook
import app.everley.lifaos.data.repository.KitRec
import app.everley.lifaos.data.repository.TeaBook
import app.everley.lifaos.data.repository.teaCompany
import app.everley.lifaos.data.repository.teaReact
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.CropDialog
import app.everley.lifaos.ui.components.DoodleDialog
import app.everley.lifaos.ui.components.Portrait
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.DraftNote
import app.everley.lifaos.ui.components.Drafts
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.num
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.PicStore
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.ui.components.rememberPic
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.components.StickerArt
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** 濾鏡：名字與 4×5 色彩矩陣。 */
class TeaFilter(val name: String, val m: FloatArray)

val TEA_FILTERS = listOf(
    TeaFilter("原本", floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)),
    TeaFilter("晨光", floatArrayOf(1.06f, 0.04f, 0f, 0f, 14f, 0f, 1.03f, 0.02f, 0f, 10f, 0f, 0f, 0.92f, 0f, 8f, 0f, 0f, 0f, 1f, 0f)),
    TeaFilter("午後", floatArrayOf(1.14f, 0.05f, 0f, 0f, 2f, 0.02f, 1.06f, 0f, 0f, 0f, 0f, 0f, 0.84f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)),
    TeaFilter("黃昏", floatArrayOf(1.12f, 0.06f, 0.02f, 0f, 8f, 0f, 0.92f, 0.04f, 0f, 2f, 0.02f, 0.04f, 0.98f, 0f, 10f, 0f, 0f, 0f, 1f, 0f)),
    TeaFilter("雨天", floatArrayOf(0.82f, 0.10f, 0.04f, 0f, 2f, 0.06f, 0.88f, 0.06f, 0f, 4f, 0.06f, 0.10f, 0.98f, 0f, 10f, 0f, 0f, 0f, 1f, 0f)),
    TeaFilter("底片", floatArrayOf(0.90f, 0.06f, 0.02f, 0f, 20f, 0.04f, 0.88f, 0.04f, 0f, 18f, 0.04f, 0.08f, 0.76f, 0f, 24f, 0f, 0f, 0f, 1f, 0f)),
    TeaFilter("淡彩", floatArrayOf(0.84f, 0.10f, 0.06f, 0f, 26f, 0.06f, 0.86f, 0.06f, 0f, 26f, 0.06f, 0.10f, 0.84f, 0f, 26f, 0f, 0f, 0f, 1f, 0f)),
    TeaFilter("黑白", floatArrayOf(0.33f, 0.50f, 0.17f, 0f, 4f, 0.33f, 0.50f, 0.17f, 0f, 2f, 0.33f, 0.50f, 0.17f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)),
)

private fun bakeFilter(ref: String, f: TeaFilter): String {
    if (f.name == "原本" || !ref.startsWith("pic:")) return ref
    val src = BitmapFactory.decodeFile(PicStore.file(ref).path) ?: return ref
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    android.graphics.Canvas(out).drawBitmap(src, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(android.graphics.ColorMatrix(f.m)) })
    return PicStore.saveBitmap(out)
}

val PAPER_COLORS = listOf("#FFE9A8", "#CDEBE4", "#FBD3DE", "#D9D6FB", "#CFE8F5", "#D8EFC2", "#FFD6B8", "#F3E6CC", "#FFFDF4", "#E3DDEB")
private val MOODS = listOf("平靜", "開心", "閃亮", "懶懶的", "累", "低落", "焦慮", "生氣")

/** 寫到很難受的話時，把電話和平安卡輕輕推過來。 */
fun careAsk(ctx: Context, openApp: (String) -> Unit) {
    LifaMessenger.ask("我看到你寫的了。你現在不用一個人撐著，要不要我幫你打開？", listOf("我的平安卡", "撥 1925（24 小時）", "先不用"), who = "Lifa") { i ->
        if (i == 0) openApp("safety") else if (i == 1) ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:1925")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** 給相機寫檔用的暫存位置。 */
fun shotUri(ctx: Context): Uri { val f = File(ctx.cacheDir, "share").apply { mkdirs() }.let { File(it, "shot-${System.currentTimeMillis()}.jpg") }; return FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f) }

/** 從別的地方帶進來的東西（長按卡片「貼到茶話」），打開寫貼文時拿走一次。 */
object TeaShare {
    private var text = ""
    private var pics = emptyList<String>()
    fun put(t: String, p: List<String>) { text = t; pics = p }
    fun take(): Pair<String, List<String>> = (text to pics).also { text = ""; pics = emptyList() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeaCompose(d: TeaData, arg: String) {
    val p = LifaTheme.colors
    val cast = LocalCast.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var kind by rememberSaveable { mutableStateOf(if (arg.startsWith("story")) "story" else "post") }
    var asHer by rememberSaveable { mutableStateOf(arg.startsWith("her") || arg.endsWith("-her")) }
    var text by rememberSaveable { mutableStateOf("") }
    var pics by rememberSaveable { mutableStateOf(listOf<String>()) }
    var bg by rememberSaveable { mutableStateOf("#FFE9A8") }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var place by rememberSaveable { mutableStateOf("") }
    var mood by rememberSaveable { mutableStateOf("") }
    var people by rememberSaveable { mutableStateOf(listOf<String>()) }
    var tags by rememberSaveable { mutableStateOf("") }
    var stickers by rememberSaveable { mutableStateOf(listOf<String>()) }
    var poll by rememberSaveable { mutableStateOf(listOf<String>()) }
    var extra by rememberSaveable { mutableStateOf("") }
    var temp by rememberSaveable { mutableFloatStateOf(60f) }
    var card by rememberSaveable { mutableStateOf("") }
    var artOpen by remember { mutableStateOf(false) }
    var stickerOpen by remember { mutableStateOf(false) }
    var both by rememberSaveable { mutableStateOf(false) }
    var close by rememberSaveable { mutableStateOf(false) }
    var crop by remember { mutableStateOf<Int?>(null) }
    var draw by remember { mutableStateOf<Int?>(null) }
    var bring by remember { mutableStateOf(false) }
    var collage by remember { mutableStateOf(false) }
    var whenAt by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var shot by rememberSaveable { mutableStateOf<Uri?>(null) }

    // 寫到一半離開，下次打開接著寫；貼出去或按「重新寫」才清掉
    val draft = "tea:compose:$arg"
    var came by rememberSaveable { mutableStateOf(false) }
    var again by rememberSaveable { mutableStateOf(false) }
    fun fill(m: Map<String, Any?>) {
        text = m.str("text"); pics = m.list("pics"); bg = m.str("bg").ifBlank { "#FFE9A8" }; filter = m.int("filter").coerceIn(0, TEA_FILTERS.lastIndex); place = m.str("place"); mood = m.str("mood")
        people = m.list("people"); tags = m.str("tags"); stickers = m.list("stickers"); poll = m.list("poll"); extra = m.str("extra"); card = m.str("card")
        temp = if (m["temp"] == null) 60f else m.num("temp").toFloat()
    }
    LaunchedEffect(Unit) {
        if (!came) { came = true; if (arg != "share" && text.isBlank() && pics.isEmpty()) Drafts.get(draft).takeIf { it.isNotEmpty() }?.let { fill(it); again = true } }
        androidx.compose.runtime.snapshotFlow {
            mapOf<String, Any?>("text" to text, "pics" to pics, "bg" to bg, "filter" to filter.toDouble(), "place" to place, "mood" to mood, "people" to people, "tags" to tags, "stickers" to stickers, "poll" to poll, "extra" to extra, "card" to card, "temp" to temp.toDouble())
        }.collect { m -> if (!busy) Drafts.put(draft, if (text.isBlank() && pics.isEmpty() && stickers.isEmpty() && card.isBlank()) emptyMap() else m) }
    }

    LaunchedEffect(Unit) { if (arg == "share") { val (t, l) = TeaShare.take(); if (t.isNotBlank() && text.isBlank()) text = t; if (l.isNotEmpty() && pics.isEmpty()) pics = l } }
    fun take(list: List<Uri>) { scope.launch { busy = true; val got = withContext(Dispatchers.IO) { list.mapNotNull { PicStore.save(ctx, it) } }; pics = (pics + got).take(if (kind == "story") 1 else 10).ifEmpty { pics }; if (kind == "story" && got.isNotEmpty()) pics = got.take(1); busy = false } }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { if (it.isNotEmpty()) take(it) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) shot?.let { take(listOf(it)) } }
    val ocs = d.vm.rows("ocs") { it.ocDao().observeAll() }
    val pets = d.vm.rows("pets") { it.petDao().observeAll() }
    val places = d.vm.placeCards()

    fun publish() {
        if (busy || text.isBlank() && pics.isEmpty() && poll.size < 3 && extra.isBlank()) { LifaMessenger.banner("寫一個字，或放一張圖就可以了", d.meta.name, "teacup"); return }
        busy = true
        scope.launch {
            val done = withContext(Dispatchers.IO) { pics.map { bakeFilter(it, TEA_FILTERS[filter]) } }
            val now = TimeUtil.nowIso()
            val post = SocialPostEntity(
                id = TimeUtil.newId("sp"), author = if (asHer) TeaWho.HER else TeaWho.ME, kind = kind, text = text.trim(), images = done, place = place, mood = mood,
                tags = tags.split(' ', '　', ',', '，', '#').map { it.trim() }.filter { it.isNotBlank() }.distinct() + (if (close && kind == "story") listOf(app.everley.lifaos.data.repository.CLOSE) else emptyList()), people = people, bg = if (done.isEmpty()) bg else "",
                card = when (extra) { "temp" -> "temp|今天的心情溫度|${temp.toInt()}"; "ask" -> "ask|${poll.firstOrNull().orEmpty().ifBlank { "想問什麼都可以" }}"; "say" -> "say|${poll.getOrElse(0) { "" }.replace("|", " ")}|${poll.getOrElse(1) { "" }.replace("|", " ")}"; "count" -> "count|${poll.getOrElse(0) { "倒數" }}|${poll.getOrElse(1) { "" }}"; else -> card },
                poll = if (extra == "poll") poll.map { it.trim() }.filter { it.isNotBlank() }.takeIf { it.size >= 3 }.orEmpty() else emptyList(), stickers = stickers,
                state = if (whenAt.isBlank()) TeaState.LIVE else app.everley.lifaos.data.repository.TEA_LATER, source = if (asHer) "proxy" else if (both && kind == "post") "both" else "me", seen = true, at = whenAt.ifBlank { now }, expireAt = if (kind == "story") TimeUtil.isoPlusHours(24) else "", asId = if (asHer) "" else d.who.tea.id,
            )
            Drafts.clear(draft)
            d.vm.exec { save(post); if (whenAt.isNotBlank()) LifaMessenger.banner("排好了，${TimeUtil.friendly(whenAt)}會自己貼出去", d.meta.name, "clock") else if (asHer) teaCompany(2) else if (kind == "post") teaReact(post) }
            SoundFx.play(Cue.POST)
            if (!asHer && TeaBook.needsCare(post.text)) careAsk(ctx, d.openApp)
            d.nav.tab("feed")
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        TeaTop(if (kind == "story") "限時動態" else "新貼文", d) { NookButton(if (busy) "等一下" else if (whenAt.isNotBlank()) "排好" else "貼出去", { publish() }, kind = ButtonKind.LEAF, icon = "check") }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SpeakerSwitch(asHer, { asHer = it }, size = 46.dp)
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    if (asHer) Text("以${cast.her.name}的身分", style = MaterialTheme.typography.titleMedium, color = p.ink) else IdentChip(d, Modifier.offset(x = (-6).dp))
                    Text(if (asHer) "你代她寫，會算進陪伴時間" else "點名字換身份，點頭像換成她", style = MaterialTheme.typography.labelSmall, color = p.ink3)
                }
            }
            if (again) DraftNote("重新寫") { fill(emptyMap()); Drafts.clear(draft); again = false }
            SegTabs(listOf(ChipOption("post", "貼文"), ChipOption("story", "限時動態")), kind, { kind = it; if (it == "story") { pics = pics.take(1); whenAt = "" } })

            // 預覽
            Box(Modifier.fillMaxWidth(if (kind == "story") 0.72f else 1f).align(Alignment.CenterHorizontally)) {
                if (pics.isEmpty()) {
                    val short = text.length <= 6
                    Box(Modifier.fillMaxWidth().aspectRatio(if (kind == "story") 0.62f else 1.2f).clip(RoundedCornerShape(26.dp)).background(hexColor(bg)).padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(text.ifBlank { "只寫一個字也可以" }, style = MaterialTheme.typography.headlineMedium.copy(fontSize = if (text.isNotBlank() && short) 56.sp else 22.sp, lineHeight = if (text.isNotBlank() && short) 68.sp else 34.sp), color = Color(if (text.isBlank()) 0x885B4636 else 0xFF5B4636), textAlign = TextAlign.Center)
                    }
                } else Row(Modifier.fillMaxWidth().sideScroll(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pics.forEachIndexed { i, ref ->
                        Box {
                            FilteredPic(ref, TEA_FILTERS[filter], Modifier.size(if (kind == "story") 250.dp else 280.dp, if (kind == "story") 400.dp else 280.dp).clip(RoundedCornerShape(26.dp)).clickable { if (ref.startsWith("pic:")) crop = i })
                            Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(36.dp).clip(CircleShape).background(Color(0xCCFFFDF4)).clickable { pics = pics.filterIndexed { k, _ -> k != i } }, contentAlignment = Alignment.Center) { LifaIcon("x", "拿掉這張", size = 18.dp, tint = p.ink) }
                            if (i > 0) Box(Modifier.align(Alignment.BottomStart).padding(8.dp).clip(RoundedCornerShape(50)).background(Color(0xCCFFFDF4)).clickable { pics = pics.toMutableList().also { l -> val t = l[i]; l[i] = l[i - 1]; l[i - 1] = t } }.padding(horizontal = 12.dp, vertical = 6.dp)) { Text("往前移", style = MaterialTheme.typography.labelMedium, color = Color(0xFF5B4636)) }
                            if (ref.startsWith("pic:")) Row(Modifier.align(Alignment.BottomEnd).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("寫字" to { draw = i }, "裁切" to { crop = i }).forEach { (n, f) -> Text(n, Modifier.clip(RoundedCornerShape(50)).background(Color(0xB3503E24)).clickable { f() }.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium, color = Color.White) } }
                        }
                    }
                }
                stickers.forEachIndexed { i, s -> StickerArt(s, 72.dp, Modifier.align(if (i == 0) Alignment.BottomEnd else if (i == 1) Alignment.BottomStart else Alignment.TopEnd).padding(10.dp).clickable { stickers = stickers - s }) }
            }
            Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("相簿", { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, kind = ButtonKind.SOFT, icon = "image", small = true)
                NookButton("拍照", { runCatching { shotUri(ctx).also { shot = it; camera.launch(it) } }.onFailure { LifaMessenger.banner("這台手機沒有可以用的相機", d.meta.name, "camera") } }, kind = ButtonKind.SOFT, icon = "camera", small = true)
                NookButton("插畫", { artOpen = true }, kind = ButtonKind.SOFT, icon = "palette", small = true)
                NookButton("貼圖", { stickerOpen = !stickerOpen }, kind = ButtonKind.SOFT, icon = "sticker", small = true)
                NookButton("手寫", { draw = -1 }, kind = ButtonKind.SOFT, icon = "feather", small = true)
                if (pics.count { it.startsWith("pic:") } >= 2) NookButton("拼成一張", { collage = true }, kind = ButtonKind.STAR, icon = "grid", small = true)
                if (!asHer) NookButton("從生活裡拿", { bring = true }, kind = ButtonKind.SOFT, icon = "basket", small = true)
            }
            if (stickerOpen) StickerTray(d) { s -> stickers = (stickers + s).distinct().takeLast(3); stickerOpen = false }
            if (pics.any { it.startsWith("pic:") }) Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val first = pics.first { it.startsWith("pic:") }
                TEA_FILTERS.forEachIndexed { i, f ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { SoundFx.step(i); filter = i }) {
                        FilteredPic(first, f, Modifier.size(66.dp).clip(RoundedCornerShape(18.dp)).then(if (i == filter) Modifier.border(3.dp, p.sel2, RoundedCornerShape(18.dp)) else Modifier), 220)
                        Text(f.name, style = MaterialTheme.typography.labelSmall, color = if (i == filter) p.ink else p.ink3, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
            if (pics.isEmpty()) Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(9.dp)) { PAPER_COLORS.forEach { c -> Box(Modifier.size(38.dp).clip(CircleShape).background(hexColor(c)).border(if (c == bg) 3.dp else 1.dp, if (c == bg) p.sel2 else p.line2, CircleShape).clickable { bg = c }) } }
            if (card.isNotBlank()) { val c = card.split('|'); Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.mix(p.star, 0.24f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("star", null, size = 26.dp); Text("　${c.getOrElse(1) { "" }}", style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.weight(1f)); LifaIcon("x", "拿掉", Modifier.clickable { card = "" }.padding(6.dp), size = 16.dp, tint = p.ink3) } }
            TeaField(text, { text = it }, if (asHer) "她想說什麼？" else "今天發生了什麼？也可以只寫一個字。", Modifier.fillMaxWidth(), lines = 3)

            if (kind == "story") {
                app.everley.lifaos.ui.components.ToggleRow("只給摯友看", close, { close = it }, subtitle = "只有${cast.her.name}看得到，粉絲不會知道", icon = "star")
                Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("" to "什麼都不加", "poll" to "投票", "ask" to "問答", "say" to "一句話", "count" to "倒數", "temp" to "心情溫度").forEach { (k, n) ->
                        Chip(n, extra == k, { extra = k; poll = when (k) { "poll" -> TeaBook.pack.polls.randomOrNull().orEmpty(); "ask" -> listOf(TeaBook.pack.asks.randomOrNull().orEmpty()); "count" -> listOf("", TimeUtil.today().plusDays(7).toString()); else -> emptyList() } })
                    }
                }
                when (extra) {
                    "poll" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { (0 until maxOf(3, poll.size)).forEach { i -> TeaField(poll.getOrElse(i) { "" }, { v -> poll = List(maxOf(3, poll.size)) { k -> if (k == i) v else poll.getOrElse(k) { "" } } }, if (i == 0) "問題" else "選項 $i", Modifier.fillMaxWidth()) } }
                    "ask" -> TeaField(poll.firstOrNull().orEmpty(), { poll = listOf(it) }, "想問什麼", Modifier.fillMaxWidth())
                    "count" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { TeaField(poll.getOrElse(0) { "" }, { poll = listOf(it, poll.getOrElse(1) { "" }) }, "在等什麼？", Modifier.fillMaxWidth()); TeaField(poll.getOrElse(1) { "" }, { poll = listOf(poll.getOrElse(0) { "" }, it) }, "日期，例如 2027-05-01", Modifier.fillMaxWidth()) }
                    "say" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("今天讀到的一句", "今天的茶", "今天的牌", "今天學的字").forEach { s -> Chip(s, poll.getOrNull(0) == s, { poll = listOf(s, poll.getOrElse(1) { "" }) }) } }; TeaField(poll.getOrElse(1) { "" }, { poll = listOf(poll.getOrElse(0) { "" }.ifBlank { "今天的一句" }, it) }, "寫在這裡", Modifier.fillMaxWidth(), lines = 2) }
                    "temp" -> app.everley.lifaos.ui.components.RoundSlider(temp, { temp = it }, 0f..100f, p.coral, "溫度")
                }
            } else {
                if (!asHer) app.everley.lifaos.ui.components.ToggleRow("和${cast.her.name}一起發", both, { both = it }, subtitle = "兩個人的名字都在上面，也會出現在她的頁面", icon = "companion")
                Label("在哪裡")
                Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { places.forEach { c -> Chip(c.title, place == c.title, { place = if (place == c.title) "" else c.title }) }; listOf("家裡", "外面").forEach { c -> Chip(c, place == c, { place = if (place == c) "" else c }) } }
                Label("心情")
                Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { MOODS.forEach { m -> Chip(m, mood == m, { mood = if (mood == m) "" else m }) } }
                Label("標記")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { (listOf(cast.her.name, "摩爾國王") + ocs.map { it.name } + pets.filter { !it.isGroup }.map { it.name }).distinct().take(24).forEach { n -> Chip(n, n in people, { people = if (n in people) people - n else people + n }) } }
                TeaField(tags, { tags = it }, "標籤，用空白分開", Modifier.fillMaxWidth())
                if (!asHer) { Label("什麼時候貼")
                    val t = java.time.LocalDateTime.now(); val slots = listOfNotNull(if (t.hour < 20) "今晚九點" to t.toLocalDate().atTime(21, 0) else null, "明天中午" to t.toLocalDate().plusDays(1).atTime(12, 30), "明天晚上" to t.toLocalDate().plusDays(1).atTime(21, 0), "週六下午" to t.toLocalDate().with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.SATURDAY)).atTime(15, 30)); fun iso(x: java.time.LocalDateTime): String { return x.atZone(TimeUtil.zone).toOffsetDateTime().toString() }
                    Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("現在", whenAt.isBlank(), { whenAt = "" }); slots.forEach { (n, x) -> Chip(n, whenAt == iso(x), { whenAt = iso(x) }) } }
                    val wait = d.posts.filter { it.state == app.everley.lifaos.data.repository.TEA_LATER }.sortedBy { it.at }; if (wait.isNotEmpty()) { Label("排好的 ${wait.size} 則"); wait.forEach { w -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.surface2).padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) { Text("${TimeUtil.friendly(w.at)}　${w.text.ifBlank { "圖片" }.take(16)}", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f)); NookButton("不貼了", { d.vm.exec { database.socialPostDao().delete(w) } }, kind = ButtonKind.GHOST, small = true) } } } }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
    crop?.let { i -> pics.getOrNull(i)?.let { ref -> CropDialog(Uri.fromFile(PicStore.file(ref)), if (kind == "story") 0.62f else 1f, false, { r -> pics = pics.toMutableList().also { it[i] = r }; crop = null }, { crop = null }) } }
    draw?.let { i -> DoodleDialog(pics.getOrNull(i).orEmpty(), { r -> pics = if (i >= 0 && i < pics.size) pics.toMutableList().also { it[i] = r } else if (kind == "story") listOf(r) else (pics + r).take(10); draw = null }, { draw = null }, if (kind == "story") 0.62f else 1f) }
    if (bring) BringSheet(d, { bring = false }) { b -> if (b.pic.isNotBlank()) pics = if (kind == "story") listOf(b.pic) else (pics + b.pic + b.more).take(10); if (text.isBlank()) text = b.text; card = b.card; if (b.who.isNotBlank()) people = (people + b.who).distinct(); bring = false }
    if (collage) CollageSheet(pics, { collage = false }) { r -> pics = listOf(r) + pics.filterNot { it.startsWith("pic:") }; collage = false }
    if (artOpen) TeaSheet({ artOpen = false }) {
        Text("內建插畫", style = MaterialTheme.typography.titleLarge, color = p.ink)
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxWidth().height(460.dp).padding(top = 10.dp), contentPadding = PaddingValues(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items((TeaBook.pack.posts + TeaBook.pack.stories).map { it.a }.distinct()) { a -> Pic("art:$a", Modifier.aspectRatio(1f).clip(RoundedCornerShape(18.dp)).clickable { pics = if (kind == "story") listOf("art:$a") else (pics + "art:$a").take(10); artOpen = false }, edge = 220) }
        }
    }
}

@Composable
private fun Label(t: String) = Text(t, style = MaterialTheme.typography.labelLarge, color = LifaTheme.colors.ink2, modifier = Modifier.padding(start = 4.dp, top = 4.dp))

@Composable
private fun FilteredPic(ref: String, f: TeaFilter, modifier: Modifier = Modifier, edge: Int = 820) {
    val img = rememberPic(ref, edge)
    Box(modifier.background(LifaTheme.colors.surface2)) { if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = if (f.name == "原本") null else remember(f) { ColorFilter.colorMatrix(ColorMatrix(f.m)) }) }
}

/** 可以直接帶進貼文的東西。 */
class Bring(val title: String, val sub: String, val icon: String, val pic: String, val text: String, val card: String, val who: String = "", val more: List<String> = emptyList())

/** 從生活裡拿：畫好的作品、今天抽到的牌、毛孩、OC、剛做完的事，一鍵變成貼文。 */
@Composable
private fun BringSheet(d: TeaData, onDismiss: () -> Unit, onPick: (Bring) -> Unit) {
    val p = LifaTheme.colors
    val works = d.vm.rows("rec_artwork") { it.recordDao().observeKind(Rec.ARTWORK) }
    val reads = d.vm.rows("tea_reads") { it.tarotReadingDao().observeAll() }
    val cards = d.vm.rows("tea_cards") { it.tarotCardDao().observeAll() }
    val pets = d.vm.rows("pets") { it.petDao().observeAll() }
    val ocs = d.vm.rows("ocs") { it.ocDao().observeAll() }
    val bounties = d.vm.rows("bounties") { it.bountyDao().observeAll() }
    val letters = d.vm.rows("letters") { it.mailLetterDao().observeAll() }
    val today = TimeUtil.todayKey()
    val kit = d.vm.rows("records_all") { it.recordDao().observeAll() }
    fun recent(kind: String, n: Int) = kit.filter { it.kind == kind }.sortedByDescending { it.at }.take(n)
    val list = buildList {
        // 今天剛發生的放最前面
        recent(KitRec.LAMP, 1).filter { it.title == today }.forEach { r -> val names = r.d("kinds").split(',').distinct().map { LivingBook.mush(it).name }; add(Bring("床邊長了 ${r.num.toInt()} 朵蘑菇", "昨晚的睡眠小燈", "mushroom", "", "", "mush|床邊長了 ${r.num.toInt()} 朵蘑菇|${names.joinToString("、").take(40)}")) }
        recent(KitRec.STAY, 1).filter { TimeUtil.dateOf(it.at)?.toString() == today }.forEach { r -> add(Bring(r.title, "今晚的房卡", "key", r.images.lastOrNull().orEmpty(), "今晚住自己家。", "stay|${r.title}|${r.body}")) }
        works.sortedByDescending { it.at }.take(8).forEach { w -> add(Bring(w.title.ifBlank { "一張作品" }, "作品", "palette", w.images.firstOrNull().orEmpty(), w.title, "art|${w.title.ifBlank { "作品" }}|${w.body.take(40)}")) }
        reads.filter { TimeUtil.dateOf(it.at)?.toString() == today }.take(3).forEach { r -> cards.firstOrNull { it.id == r.cardId }?.let { c -> val n = c.name + if (r.reversed) "（逆位）" else ""; add(Bring(n, "今天抽到的牌", "cards", "", "今天抽到$n。", "tarot|$n|${r.question.take(40)}")) } }
        bounties.filter { TimeUtil.dateOf(it.sealedAt)?.toString() == today }.forEach { b -> add(Bring(b.title, "今天交出去的稿子", "seal", "", "交稿了。", "bounty|${b.title}|今天結案")) }
        pets.filter { it.photo.isNotBlank() }.forEach { x -> add(Bring(x.name, "毛孩", "paw", x.photo, "", "pet|${x.name}|${x.note.take(30)}", x.name)) }
        ocs.sortedByDescending { it.fav }.take(12).forEach { o -> add(Bring(o.name, "OC", "bulb", o.imageUri, "", "oc|${o.name}|${o.personality.take(40)}", o.name)) }
        recent(KitRec.COMIC, 4).filter { c -> c.images.any { it.isNotBlank() } }.forEach { c -> val pics = c.images.filter { it.isNotBlank() }; add(Bring(c.title.ifBlank { "一張四格" }, "四格漫畫", "comic", pics.first(), c.title, "art|${c.title.ifBlank { "四格漫畫" }}|${pics.size} 格", more = pics.drop(1))) }
        recent(KitRec.CONOTE, 4).forEach { n -> add(Bring("手札：${n.title.ifBlank { "一頁" }}", "你畫的，她寫的", "feather", n.images.firstOrNull().orEmpty(), "", "note|共筆手札|${n.body.take(60)}")) }
        recent(KitRec.NOVEL, 3).filter { TimeUtil.dateOf(it.updatedAt.ifBlank { it.at })?.toString() == today }.forEach { n -> add(Bring(n.title, "今天寫的小說", "train", "", "", "novel|${n.title}|寫到第 ${n.num.toInt()} 段")) }
        letters.filter { it.kind == "postcard" }.take(4).forEach { l -> add(Bring(l.subject, "明信片", "mail", "", "", "travel|${l.subject}|${l.body.take(40)}")) }
    }
    TeaSheet(onDismiss) {
        Text("從生活裡拿", style = MaterialTheme.typography.titleLarge, color = p.ink)
        if (list.isEmpty()) Text("還沒有可以帶進來的東西。畫一張、抽一張牌，或幫毛孩放張照片。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(vertical = 14.dp))
        androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().height(430.dp).padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list.size) { i ->
                val b = list[i]
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.surface).clickable { SoundFx.play(Cue.PICK); onPick(b) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Portrait(b.pic, size = 54.dp, shape = RoundedCornerShape(16.dp), background = p.surface2) { LifaIcon(b.icon, null, size = 32.dp) }
                    Spacer(Modifier.width(12.dp)); Column { Text(b.title, style = MaterialTheme.typography.titleSmall, color = p.ink); Text(b.sub, style = MaterialTheme.typography.labelSmall, color = p.ink3) }
                }
            }
        }
    }
}
