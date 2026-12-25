// File: app/src/main/java/app/everley/lifaos/ui/components/SketchPad.kt
package app.everley.lifaos.ui.components

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 一筆：路徑、顏色、粗細（以畫布寬度的比例記，放大存檔也一樣粗）。 */
class Ink(val path: Path, val color: Color, val width: Float)

/** 隨手畫的畫布：畫線、復原、清空、存成圖片。 */
class SketchState {
    val done = mutableStateListOf<Ink>()
    var color by mutableStateOf(Color(0xFF5B4636))
    var width by mutableFloatStateOf(0.012f)
    internal var live: Path? = null
    internal val tick = mutableIntStateOf(0)
    internal var box = IntSize.Zero
    val count: Int get() = done.size
    fun undo() { if (done.isNotEmpty()) done.removeAt(done.lastIndex) }
    fun clear() { done.clear() }

    /** 照目前的畫布比例輸出，寬 [w] 像素。 */
    fun render(w: Int, bg: Bitmap?, paper: Color): Bitmap {
        val k = w.toFloat() / box.width.coerceAtLeast(1)
        val h = (box.height * k).toInt().coerceAtLeast(1)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(out)
        c.drawColor(paper.toArgb())
        bg?.let { b ->
            // 和畫面一樣：置中裁滿
            val s = maxOf(w.toFloat() / b.width, h.toFloat() / b.height)
            val sw = (w / s).toInt().coerceIn(1, b.width); val sh = (h / s).toInt().coerceIn(1, b.height)
            val x = (b.width - sw) / 2; val y = (b.height - sh) / 2
            c.drawBitmap(b, Rect(x, y, x + sw, y + sh), Rect(0, 0, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        c.scale(k, k)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        done.forEach { i -> p.color = i.color.toArgb(); p.strokeWidth = i.width * box.width; c.drawPath(i.path.asAndroidPath(), p) }
        return out
    }
}

@Composable
fun SketchCanvas(st: SketchState, modifier: Modifier = Modifier, onStroke: () -> Unit = {}) {
    Canvas(
        modifier.onSizeChanged { st.box = it }.pointerInput(st) {
            awaitEachGesture {
                val d = awaitFirstDown()
                val path = Path().apply { moveTo(d.position.x, d.position.y); lineTo(d.position.x + 0.1f, d.position.y) }
                st.live = path; st.tick.intValue++
                var last = d.position
                d.consume()
                while (true) {
                    val e = awaitPointerEvent()
                    val c = e.changes.firstOrNull { it.id == d.id } ?: break
                    if (!c.pressed) break
                    val q = c.position
                    if ((q - last).getDistance() > 2f) { val m = Offset((q.x + last.x) / 2, (q.y + last.y) / 2); path.quadraticTo(last.x, last.y, m.x, m.y); last = q; st.tick.intValue++ }
                    c.consume()
                }
                path.lineTo(last.x, last.y)
                st.done += Ink(path, st.color, st.width); st.live = null; st.tick.intValue++
                onStroke()
            }
        },
    ) {
        st.tick.intValue
        fun ink(p: Path, c: Color, w: Float) = drawPath(p, c, style = Stroke(w * size.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
        st.done.forEach { ink(it.path, it.color, it.width) }
        st.live?.let { ink(it, st.color, st.width) }
    }
}

val INKS = listOf("#5B4636", "#FFFDF4", "#F08FA8", "#F2A65A", "#FFD65E", "#7CC98A", "#5CC0B4", "#6FA3E8", "#8B7FE0", "#2B2640")

@Composable
fun SketchTools(st: SketchState, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            INKS.forEach { h -> val c = hexColor(h); Box(Modifier.size(32.dp).clip(CircleShape).background(c).border(if (st.color == c) 4.dp else 1.dp, if (st.color == c) p.sel2 else p.line2, CircleShape).clickable { SoundFx.play(Cue.TAP); st.color = c }) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) { Box(Modifier.size((6 + st.width * 420).dp.coerceAtMost(32.dp)).clip(CircleShape).background(st.color)) }
            Slider(st.width, { st.width = it }, Modifier.weight(1f), valueRange = 0.004f..0.06f, colors = SliderDefaults.colors(thumbColor = p.star, activeTrackColor = p.star, inactiveTrackColor = p.line2))
            IconCircleButton("back", "復原一筆", { st.undo() }, size = 42.dp)
            IconCircleButton("x", "全部擦掉", { st.clear() }, Modifier.padding(start = 6.dp), size = 42.dp)
        }
    }
}

/** 在照片上寫字、畫畫；沒有照片就是一張空白的紙。onDone 回傳 pic:檔名。 */
@Composable
fun DoodleDialog(ref: String, onDone: (String) -> Unit, onDismiss: () -> Unit, aspect: Float = 1f) {
    val p = LifaTheme.colors
    val st = remember { SketchState() }
    val scope = rememberCoroutineScope()
    val bg = rememberPic(ref, 1440)
    var busy by remember { mutableStateOf(false) }
    val paper = Color(0xFFFFF8E4)
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarsTone(p.isDark)
        Column(Modifier.fillMaxSize().background(p.paper).statusBarsPadding().navigationBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconCircleButton("x", "取消", onDismiss); Text("手寫", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f).padding(start = 12.dp))
                NookButton(if (busy) "收好中" else "好了", {
                    if (!busy) { busy = true; scope.launch { onDone(withContext(Dispatchers.IO) { PicStore.saveBitmap(st.render(1440, bg?.asAndroidBitmap(), paper), 90) }) } }
                }, kind = ButtonKind.LEAF, icon = "check")
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                // 直的格子先看高度夠不夠，小手機上才不會超出畫面
                Box(Modifier.aspectRatio(aspect, matchHeightConstraintsFirst = aspect < 0.75f).clip(RoundedCornerShape(22.dp)).background(paper).border(2.dp, p.line2, RoundedCornerShape(22.dp))) {
                    bg?.let { androidx.compose.foundation.Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                    SketchCanvas(st, Modifier.fillMaxSize())
                }
            }
            SketchTools(st)
        }
    }
}
