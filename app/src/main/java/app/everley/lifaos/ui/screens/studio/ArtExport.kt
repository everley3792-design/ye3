// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/ArtExport.kt
package app.everley.lifaos.ui.screens.studio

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
import android.graphics.Paint
import android.graphics.Typeface
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class Cut1(val name: String, val sub: String, val w: Int, val h: Int)
private val CUTS = listOf(Cut1("原圖比例", "長邊 2048", 0, 0), Cut1("Instagram 直式", "1080 × 1350", 1080, 1350), Cut1("Instagram 方形", "1080 × 1080", 1080, 1080), Cut1("限時動態", "1080 × 1920", 1080, 1920), Cut1("X／橫式", "1600 × 900", 1600, 900), Cut1("賣貨便主圖", "1000 × 1000", 1000, 1000))

/** 把一張作品排成要傳出去的樣子：尺寸、留邊、浮水印。原圖不動。 */
fun bake(src: Bitmap, w: Int, h: Int, fill: Boolean, bg: Int, mark: String, tile: Boolean, dark: Float): Bitmap {
    val k0 = if (w == 0) minOf(1f, 2048f / maxOf(src.width, src.height)) else 1f; val ow = if (w == 0) (src.width * k0).toInt() else w; val oh = if (h == 0) (src.height * k0).toInt() else h
    val out = Bitmap.createBitmap(ow, oh, Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(out); c.drawColor(bg)
    val k = if (w == 0) k0 else if (fill) maxOf(ow.toFloat() / src.width, oh.toFloat() / src.height) else minOf(ow * 0.94f / src.width, oh * 0.94f / src.height)
    val dw = src.width * k; val dh = src.height * k; c.drawBitmap(src, null, android.graphics.RectF((ow - dw) / 2, (oh - dh) / 2, (ow + dw) / 2, (oh + dh) / 2), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
    if (mark.isNotBlank()) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = minOf(ow, oh) * (if (tile) 0.05f else 0.034f); typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); color = android.graphics.Color.argb((dark * 255).toInt(), 255, 255, 255); setShadowLayer(textSize * 0.12f, 0f, textSize * 0.04f, android.graphics.Color.argb((dark * 190).toInt(), 40, 30, 50)) }
        if (tile) { c.save(); c.rotate(-24f, ow / 2f, oh / 2f); val tw = p.measureText(mark) + p.textSize * 2.2f; var y = -oh * 0.3f; var r = 0; while (y < oh * 1.4f) { var x = -ow * 0.4f + (r % 2) * tw / 2; while (x < ow * 1.4f) { c.drawText(mark, x, y, p); x += tw }; y += p.textSize * 4.4f; r++ }; c.restore() }
        else c.drawText(mark, ow - p.measureText(mark) - p.textSize, oh - p.textSize, p)
    }
    return out
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportSheet(vm: LifaViewModel, ref: String, title: String, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); val desk = vm.recs("meta").firstOrNull { it.id == "desk" } ?: RecordEntity("desk", "meta"); val player by vm.player.collectAsStateWithLifecycle()
    var cut by rememberSaveable { mutableIntStateOf(0) }; var fill by rememberSaveable { mutableStateOf(false) }; var on by rememberSaveable { mutableStateOf(true) }; var tile by rememberSaveable { mutableStateOf(false) }; var dark by rememberSaveable { mutableFloatStateOf(0.55f) }; var bg by rememberSaveable { mutableStateOf("#FFFDF4") }; var mark by remember(desk.d("mark")) { mutableStateOf(desk.d("mark").ifBlank { "© " + player.signature.ifBlank { player.nickname } }) }
    val c = CUTS[cut]; val small by produceState<Bitmap?>(null, ref) { value = withContext(Dispatchers.IO) { runCatching { android.graphics.BitmapFactory.decodeFile(PicStore.file(ref).path, android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 }) }.getOrNull() } }
    val view by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, small, cut, fill, on, tile, dark, bg, mark) { delay(60); value = small?.let { s -> withContext(Dispatchers.Default) { bake(s, c.w / 2, c.h / 2, fill, android.graphics.Color.parseColor(bg), if (on) mark else "", tile, dark).asImageBitmap() } } }
    TeaSheet(onClose) {
        Text("匯出", style = MaterialTheme.typography.titleLarge, color = p.ink)
        Box(Modifier.fillMaxWidth().padding(vertical = 10.dp).height(260.dp).clip(RoundedCornerShape(22.dp)).background(p.surface2), contentAlignment = Alignment.Center) { view?.let { androidx.compose.foundation.Image(it, "預覽", Modifier.fillMaxSize().padding(8.dp), contentScale = ContentScale.Fit) } ?: Hint("正在準備……") }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { CUTS.forEachIndexed { i, x -> Chip("${x.name}　${x.sub}", cut == i, { cut = i }) } }
        if (cut > 0) { ToggleRow("填滿（會裁掉邊邊）", fill, { fill = it }, icon = "image"); if (!fill) Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) { listOf("#FFFDF4", "#FFFFFF", "#F4E9D3", "#CDEBE4", "#F7D9E0", "#2E2A40").forEach { h -> Box(Modifier.size(36.dp).clip(CircleShape).background(hexColor(h)).border(if (bg == h) 3.dp else 1.dp, if (bg == h) p.star else p.line2, CircleShape).clickable(onClickLabel = "底色") { bg = h }) } } }
        ToggleRow("浮水印", on, { on = it }, icon = "feather")
        if (on) { TeaField(mark, { mark = it; vm.save(desk.with("mark" to it)) }, "要寫什麼", Modifier.fillMaxWidth()); ToggleRow("鋪滿整張（草稿用）", tile, { tile = it }, icon = "grid"); LifaSlider(dark, { dark = it }, p.sakura, "浮水印深淺", Modifier.fillMaxWidth()) }
        NookButton("匯出 PNG", { co.launch { val f = withContext(Dispatchers.IO) { runCatching { val b = android.graphics.BitmapFactory.decodeFile(PicStore.file(ref).path); bake(b, c.w, c.h, fill, android.graphics.Color.parseColor(bg), if (on) mark else "", tile, dark) }.getOrNull() }; if (f == null) LifaMessenger.banner("這張讀不到，換一張試試", "匯出", "image") else ShareOut.send(ctx, ShareOut.png(ctx, f, title.ifBlank { "作品" }), "image/png", title) } }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "send", big = true)
    }
}

/** 角色販售圖：一批設計自動排成一張，編號、價格、狀態都在上面。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SaleSheet(vm: LifaViewModel, b: RecordEntity, l: List<RecordEntity>, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); val snap = rememberSnapper(); val player by vm.player.collectAsStateWithLifecycle(); val desk = vm.recs("meta").firstOrNull { it.id == "desk" } ?: RecordEntity("desk", "meta")
    var en by rememberSaveable { mutableStateOf(false) }; var cols by rememberSaveable { mutableIntStateOf(if (l.size <= 4) 2 else 3) }; var tone by rememberSaveable { mutableStateOf("#F7D9E0") }; var rules by remember(desk.d("saleRules")) { mutableStateOf(desk.d("saleRules").ifBlank { "先留言先保留，保留 24 小時\n付款後給完整檔案與可編輯配色\n可以改名、改設定，可以轉讓，請附上原作者\n不可用於 AI 訓練，不可宣稱為自己畫的" }) }
    val ink = Color(0xFF4A3A2C); val soft = Color(0xFF86725E); val show = l.filter { it.images.isNotEmpty() }
    fun st(s: String) = when (s) { "賣出" -> if (en) "SOLD" else "已售出"; "保留" -> if (en) "ON HOLD" else "保留中"; else -> "" }
    TeaSheet(onClose) {
        Text("販售圖", style = MaterialTheme.typography.titleLarge, color = p.ink)
        if (show.isEmpty()) { EmptyState("每一隻放上圖之後，這裡就會自己排好。", icon = "image"); return@TeaSheet }
        Column(Modifier.padding(top = 10.dp).clip(RoundedCornerShape(20.dp)).snap(snap).fillMaxWidth().background(hexColor(tone)).padding(14.dp)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFFFFFDF4)).padding(16.dp)) {
                Text(b.title, style = MaterialTheme.typography.headlineMedium, color = ink); Text((if (en) "Character designs by " else "角色設計　") + player.signature.ifBlank { player.nickname }, style = MaterialTheme.typography.bodyMedium, color = soft)
                show.chunked(cols).forEach { row -> Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { row.forEach { d -> val off = st(d.state)
                    Column(Modifier.weight(1f)) {
                        Box(Modifier.fillMaxWidth().aspectRatio(0.82f).clip(RoundedCornerShape(16.dp)).background(Color(0xFFF4ECDB))) {
                            Pic(d.images.first(), Modifier.fillMaxSize().graphicsLayer { alpha = if (d.state == "賣出") 0.45f else 1f }, edge = 820, contentScale = ContentScale.Fit, background = Color(0xFFF4ECDB))
                            Box(Modifier.padding(6.dp).size(26.dp).clip(CircleShape).background(hexColor(tone)), contentAlignment = Alignment.Center) { Text("${l.indexOf(d) + 1}", style = MaterialTheme.typography.labelLarge, color = ink) }
                            if (off.isNotEmpty()) Text(off, style = MaterialTheme.typography.titleSmall, color = Color.White, modifier = Modifier.align(Alignment.Center).graphicsLayer { rotationZ = -10f }.clip(RoundedCornerShape(12.dp)).background(if (d.state == "賣出") Color(0xFFD9668A) else Color(0xFF8B9DF2)).padding(horizontal = 14.dp, vertical = 5.dp))
                        }
                        Text(d.title.ifBlank { "No.${l.indexOf(d) + 1}" }, style = MaterialTheme.typography.titleSmall, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp)); if (off.isEmpty() && d.num2 > 0) Text(GameMath.formatNt(d.num2.toLong()), style = MaterialTheme.typography.labelLarge, color = soft)
                    } }; repeat(cols - row.size) { Spacer(Modifier.weight(1f)) } } }
                Text(if (en) "Rules" else "規約", style = MaterialTheme.typography.titleSmall, color = ink, modifier = Modifier.padding(top = 14.dp)); rules.lines().filter { it.isNotBlank() }.forEach { Text("・$it", style = MaterialTheme.typography.bodySmall, color = ink, modifier = Modifier.padding(top = 2.dp)) }
            }
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) { listOf("#F7D9E0", "#CDEBE4", "#F7E6B5", "#DCD7F5", "#CFE4F7", "#E3D3BC").forEach { h -> Box(Modifier.size(36.dp).clip(CircleShape).background(hexColor(h)).border(if (tone == h) 3.dp else 0.dp, p.ink, CircleShape).clickable(onClickLabel = "換底色") { tone = h }) } }
        Stepper(cols, { cols = it }, Modifier.fillMaxWidth(), min = 1, max = 4, label = "一排幾隻"); ToggleRow("英文", en, { en = it }, icon = "globe")
        TeaField(rules, { rules = it; vm.save(desk.with("saleRules" to it)) }, "規約，一行一條", Modifier.fillMaxWidth().padding(top = 6.dp), lines = 4)
        NookButton("存成圖片", { co.launch { snap.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, "販售圖_${b.title}"), "image/png", b.title) } } }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "send", big = true)
    }
}
