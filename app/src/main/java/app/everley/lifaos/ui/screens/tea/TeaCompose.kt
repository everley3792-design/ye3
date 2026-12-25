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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import app.everley.lifaos.data.repository.TeaBook
import app.everley.lifaos.data.repository.teaCompany
import app.everley.lifaos.data.repository.teaReact
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.CropDialog
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.PicStore
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.ui.components.rememberPic
import app.everley.lifaos.ui.screens.common.rows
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
    var artOpen by remember { mutableStateOf(false) }
    var stickerOpen by remember { mutableStateOf(false) }
    var crop by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    var shot by remember { mutableStateOf<Uri?>(null) }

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
                tags = tags.split(' ', '　', ',', '，', '#').map { it.trim() }.filter { it.isNotBlank() }.distinct(), people = people, bg = if (done.isEmpty()) bg else "",
                card = when (extra) { "temp" -> "temp|今天的心情溫度|${temp.toInt()}"; "ask" -> "ask|${poll.firstOrNull().orEmpty().ifBlank { "想問什麼都可以" }}"; "count" -> "count|${poll.getOrElse(0) { "倒數" }}|${poll.getOrElse(1) { "" }}"; else -> "" },
                poll = if (extra == "poll") poll.map { it.trim() }.filter { it.isNotBlank() }.takeIf { it.size >= 3 }.orEmpty() else emptyList(), stickers = stickers,
                state = TeaState.LIVE, source = if (asHer) "proxy" else "me", seen = true, at = now, expireAt = if (kind == "story") TimeUtil.isoPlusHours(24) else "",
            )
            d.vm.exec { save(post); if (asHer) teaCompany(2) else if (kind == "post") teaReact(post) }
            SoundFx.play(Cue.FANFARE)
            if (!asHer && TeaBook.needsCare(post.text)) careAsk(ctx, d.openApp)
            d.nav.tab("feed")
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        TeaTop(if (kind == "story") "限時動態" else "新貼文", d) { NookButton(if (busy) "等一下" else "貼出去", { publish() }, kind = ButtonKind.LEAF, icon = "check") }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SpeakerSwitch(asHer, { asHer = it }, size = 46.dp)
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(if (asHer) "以${cast.her.name}的身分" else cast.me.name, style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Text(if (asHer) "你代她寫，會算進陪伴時間" else "點頭像可以換成她", style = MaterialTheme.typography.labelSmall, color = p.ink3)
                }
            }
            SegTabs(listOf(ChipOption("post", "貼文"), ChipOption("story", "限時動態")), kind, { kind = it; if (it == "story") pics = pics.take(1) })

            // 預覽
            Box(Modifier.fillMaxWidth(if (kind == "story") 0.72f else 1f).align(Alignment.CenterHorizontally)) {
                if (pics.isEmpty()) {
                    val short = text.length <= 6
                    Box(Modifier.fillMaxWidth().aspectRatio(if (kind == "story") 0.62f else 1.2f).clip(RoundedCornerShape(26.dp)).background(hexColor(bg)).padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(text.ifBlank { "只寫一個字也可以" }, style = MaterialTheme.typography.headlineMedium.copy(fontSize = if (text.isNotBlank() && short) 56.sp else 22.sp, lineHeight = if (text.isNotBlank() && short) 68.sp else 34.sp), color = Color(if (text.isBlank()) 0x885B4636 else 0xFF5B4636), textAlign = TextAlign.Center)
                    }
                } else Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pics.forEachIndexed { i, ref ->
                        Box {
                            FilteredPic(ref, TEA_FILTERS[filter], Modifier.size(if (kind == "story") 250.dp else 280.dp, if (kind == "story") 400.dp else 280.dp).clip(RoundedCornerShape(26.dp)).clickable { if (ref.startsWith("pic:")) crop = i })
                            Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(36.dp).clip(CircleShape).background(Color(0xCCFFFDF4)).clickable { pics = pics.filterIndexed { k, _ -> k != i } }, contentAlignment = Alignment.Center) { LifaIcon("x", "拿掉這張", size = 18.dp, tint = p.ink) }
                            if (i > 0) Box(Modifier.align(Alignment.BottomStart).padding(8.dp).clip(RoundedCornerShape(50)).background(Color(0xCCFFFDF4)).clickable { pics = pics.toMutableList().also { l -> val t = l[i]; l[i] = l[i - 1]; l[i - 1] = t } }.padding(horizontal = 12.dp, vertical = 6.dp)) { Text("往前移", style = MaterialTheme.typography.labelMedium, color = Color(0xFF5B4636)) }
                            if (ref.startsWith("pic:")) Text("點圖裁切", Modifier.align(Alignment.BottomEnd).padding(10.dp).clip(RoundedCornerShape(50)).background(Color(0x99503E24)).padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }
                stickers.forEachIndexed { i, s -> StickerArt(s, 72.dp, Modifier.align(if (i == 0) Alignment.BottomEnd else if (i == 1) Alignment.BottomStart else Alignment.TopEnd).padding(10.dp).clickable { stickers = stickers - s }) }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("相簿", { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, kind = ButtonKind.SOFT, icon = "image", small = true)
                NookButton("拍照", { runCatching { shotUri(ctx).also { shot = it; camera.launch(it) } }.onFailure { LifaMessenger.banner("這台手機沒有可以用的相機", d.meta.name, "camera") } }, kind = ButtonKind.SOFT, icon = "camera", small = true)
                NookButton("插畫", { artOpen = true }, kind = ButtonKind.SOFT, icon = "palette", small = true)
                NookButton("貼圖", { stickerOpen = !stickerOpen }, kind = ButtonKind.SOFT, icon = "sticker", small = true)
            }
            if (stickerOpen) StickerTray { s -> stickers = (stickers + s).distinct().takeLast(3); stickerOpen = false }
            if (pics.any { it.startsWith("pic:") }) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val first = pics.first { it.startsWith("pic:") }
                TEA_FILTERS.forEachIndexed { i, f ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { SoundFx.step(i); filter = i }) {
                        FilteredPic(first, f, Modifier.size(66.dp).clip(RoundedCornerShape(18.dp)).then(if (i == filter) Modifier.border(3.dp, p.sel2, RoundedCornerShape(18.dp)) else Modifier), 220)
                        Text(f.name, style = MaterialTheme.typography.labelSmall, color = if (i == filter) p.ink else p.ink3, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
            if (pics.isEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(9.dp)) { PAPER_COLORS.forEach { c -> Box(Modifier.size(38.dp).clip(CircleShape).background(hexColor(c)).border(if (c == bg) 3.dp else 1.dp, if (c == bg) p.sel2 else p.line2, CircleShape).clickable { bg = c }) } }
            TeaField(text, { text = it }, if (asHer) "她想說什麼？" else "今天發生了什麼？也可以只寫一個字。", Modifier.fillMaxWidth(), lines = 3)

            if (kind == "story") {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("" to "什麼都不加", "poll" to "投票", "ask" to "問答", "count" to "倒數", "temp" to "心情溫度").forEach { (k, n) ->
                        Chip(n, extra == k, { extra = k; poll = when (k) { "poll" -> TeaBook.pack.polls.randomOrNull().orEmpty(); "ask" -> listOf(TeaBook.pack.asks.randomOrNull().orEmpty()); "count" -> listOf("", TimeUtil.today().plusDays(7).toString()); else -> emptyList() } })
                    }
                }
                when (extra) {
                    "poll" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { (0 until maxOf(3, poll.size)).forEach { i -> TeaField(poll.getOrElse(i) { "" }, { v -> poll = List(maxOf(3, poll.size)) { k -> if (k == i) v else poll.getOrElse(k) { "" } } }, if (i == 0) "問題" else "選項 $i", Modifier.fillMaxWidth()) } }
                    "ask" -> TeaField(poll.firstOrNull().orEmpty(), { poll = listOf(it) }, "想問什麼", Modifier.fillMaxWidth())
                    "count" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { TeaField(poll.getOrElse(0) { "" }, { poll = listOf(it, poll.getOrElse(1) { "" }) }, "在等什麼？", Modifier.fillMaxWidth()); TeaField(poll.getOrElse(1) { "" }, { poll = listOf(poll.getOrElse(0) { "" }, it) }, "日期，例如 2027-04-15", Modifier.fillMaxWidth()) }
                    "temp" -> Slider(temp, { temp = it }, valueRange = 0f..100f, colors = SliderDefaults.colors(thumbColor = p.coral, activeTrackColor = p.coral, inactiveTrackColor = p.surface2))
                }
            } else {
                Label("在哪裡")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { places.forEach { c -> Chip(c.title, place == c.title, { place = if (place == c.title) "" else c.title }) }; listOf("家裡", "外面").forEach { c -> Chip(c, place == c, { place = if (place == c) "" else c }) } }
                Label("心情")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { MOODS.forEach { m -> Chip(m, mood == m, { mood = if (mood == m) "" else m }) } }
                Label("標記")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { (listOf("艾洛", "摩爾國王") + ocs.map { it.name } + pets.filter { !it.isGroup }.map { it.name }).distinct().take(24).forEach { n -> Chip(n, n in people, { people = if (n in people) people - n else people + n }) } }
                TeaField(tags, { tags = it }, "標籤，用空白分開", Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(10.dp))
        }
    }
    crop?.let { i -> pics.getOrNull(i)?.let { ref -> CropDialog(Uri.fromFile(PicStore.file(ref)), if (kind == "story") 0.62f else 1f, false, { r -> pics = pics.toMutableList().also { it[i] = r }; crop = null }, { crop = null }) } }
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
