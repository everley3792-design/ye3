// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/TeaCollage.kt
package app.everley.lifaos.ui.screens.tea

import android.graphics.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.theme.LifaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 拼貼版型：每一格是 0–1 的位置，最後一個數字是歪幾度。 */
private class Lay(val name: String, val need: Int, val round: Float, val tape: Boolean, val cells: List<FloatArray>)
private fun c(x: Float, y: Float, w: Float, h: Float, a: Float = 0f) = floatArrayOf(x, y, w, h, a)
private val LAYS = listOf(
    Lay("左右", 2, .03f, false, listOf(c(.03f, .03f, .455f, .94f), c(.515f, .03f, .455f, .94f))), Lay("上下", 2, .03f, false, listOf(c(.03f, .03f, .94f, .455f), c(.03f, .515f, .94f, .455f))), Lay("兩張照片", 2, .01f, true, listOf(c(.07f, .08f, .5f, .56f, -6f), c(.44f, .37f, .5f, .56f, 5f))),
    Lay("一大兩小", 3, .03f, false, listOf(c(.03f, .03f, .94f, .56f), c(.03f, .62f, .455f, .35f), c(.515f, .62f, .455f, .35f))), Lay("三張照片", 3, .01f, true, listOf(c(.05f, .06f, .46f, .52f, -5f), c(.5f, .13f, .45f, .5f, 6f), c(.25f, .46f, .47f, .5f, -2f))), Lay("直條", 3, .03f, false, listOf(c(.03f, .03f, .3f, .94f), c(.35f, .03f, .3f, .94f), c(.67f, .03f, .3f, .94f))),
    Lay("四格", 4, .03f, false, listOf(c(.03f, .03f, .455f, .455f), c(.515f, .03f, .455f, .455f), c(.03f, .515f, .455f, .455f), c(.515f, .515f, .455f, .455f))), Lay("故事條", 4, .02f, false, (0..3).map { c(.03f, .03f + it * .2375f, .94f, .2275f) }), Lay("九宮格", 9, .02f, false, (0..8).map { c(.03f + it % 3 * .3167f, .03f + it / 3 * .3167f, .3067f, .3067f) }),
)
private fun load(ref: String, max: Int): Bitmap? = runCatching { val f = PicStore.file(ref).path; val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(f, o); BitmapFactory.decodeFile(f, BitmapFactory.Options().apply { inSampleSize = maxOf(1, maxOf(o.outWidth, o.outHeight) / max) }) }.getOrNull()
private fun bake(l: Lay, pics: List<Bitmap?>, size: Int, bg: Int): Bitmap {
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888); val cv = Canvas(out); cv.drawColor(bg); val ink = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    l.cells.forEachIndexed { i, k -> val b = pics.getOrNull(i) ?: return@forEachIndexed; val r = RectF(k[0] * size, k[1] * size, (k[0] + k[2]) * size, (k[1] + k[3]) * size); cv.save(); cv.rotate(k[4], r.centerX(), r.centerY())
        if (l.tape) { cv.drawRect(r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 253, 246); setShadowLayer(size * .014f, 0f, size * .006f, 0x55503E24) }); val e = size * .022f; r.set(r.left + e, r.top + e, r.right - e, r.bottom - e * 3.4f) }
        val path = Path().apply { addRoundRect(r, l.round * size, l.round * size, Path.Direction.CW) }; cv.save(); cv.clipPath(path); val s = maxOf(r.width() / b.width, r.height() / b.height); val w = b.width * s; val h = b.height * s; cv.drawBitmap(b, null, RectF(r.centerX() - w / 2, r.centerY() - h / 2, r.centerX() + w / 2, r.centerY() + h / 2), ink); cv.restore()
        if (l.tape) { cv.rotate(-3f, r.centerX(), r.top); cv.drawRect(r.centerX() - size * .07f, r.top - size * .045f, r.centerX() + size * .07f, r.top + size * .005f, Paint().apply { color = 0xB3CDEBE4.toInt() }) }; cv.restore() }
    return out
}

/** 把幾張拼成一張。原本的照片不動。 */
@Composable
fun CollageSheet(pics: List<String>, onClose: () -> Unit, onDone: (String) -> Unit) {
    val p = LifaTheme.colors; val co = rememberCoroutineScope(); val own = remember(pics) { pics.filter { it.startsWith("pic:") } }; val lays = LAYS.filter { it.need <= own.size }; var at by remember { mutableIntStateOf(lays.indexOfFirst { it.need == own.size && !it.tape }.coerceAtLeast(0)) }; var bg by remember { mutableStateOf("#FFFDF4") }; val small by produceState<List<Bitmap?>>(emptyList(), own) { value = withContext(Dispatchers.IO) { own.take(9).map { load(it, 420) } } }
    TeaSheet(onClose) { Text("拼成一張", style = MaterialTheme.typography.titleLarge, color = p.ink)
        val l = lays.getOrNull(at); if (l != null && small.isNotEmpty()) { val v = remember(at, bg, small) { bake(l, small, 640, Color.parseColor(bg)).asImageBitmap() }; Image(v, "拼貼預覽", Modifier.padding(vertical = 12.dp).fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(22.dp))) }
        Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { lays.forEachIndexed { i, x -> Chip(x.name, i == at, { at = i }) } }
        Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(9.dp)) { (listOf("#FFFDF4", "#FFFFFF") + PAPER_COLORS).distinct().forEach { h -> Box(Modifier.size(if (h == bg) 40.dp else 34.dp).clip(androidx.compose.foundation.shape.CircleShape).background(app.everley.lifaos.ui.theme.hexColor(h)).clickable(onClickLabel = "底色") { bg = h }) } }
        NookButton("就這樣拼", { val x = l; if (x != null) co.launch { onDone(withContext(Dispatchers.IO) { PicStore.saveBitmap(bake(x, own.take(x.need).map { load(it, 1400) }, 1440, Color.parseColor(bg))) }) } }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "check", enabled = l != null) }
}
