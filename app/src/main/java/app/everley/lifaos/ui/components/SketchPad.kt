// File: app/src/main/java/app/everley/lifaos/ui/components/SketchPad.kt
package app.everley.lifaos.ui.components

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import app.everley.lifaos.ui.i18n.Text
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
import androidx.compose.ui.graphics.graphicsLayer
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
    /** 復原掉的，可以再畫回來；畫了新的一筆就算了 */
    val gone = mutableStateListOf<Ink>()
    fun undo() { if (done.isNotEmpty()) gone += done.removeAt(done.lastIndex) }
    fun redo() { if (gone.isNotEmpty()) done += gone.removeAt(gone.lastIndex) }
    fun clear() { gone.clear(); for (i in done.lastIndex downTo 0) gone += done[i]; done.clear() }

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
                st.done += Ink(path, st.color, st.width); st.gone.clear(); st.live = null; st.tick.intValue++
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

val INKS = listOf("#5B4636", "#FFFDF4", "#F08FA8", "#F2A65A", "#FFD65E", "#7CC98A", "#5CC0B4", "#6FA3E8", "#8B7FE0", "#2B2640", "#C98A5B", "#F6C9A8", "#A9DDF0", "#E2574C")

/** 顏色、粗細、復原排成兩排，都在大拇指搆得到的地方。 */
@Composable
fun SketchTools(st: SketchState, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp)).background(p.surface).padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.sideScroll().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            INKS.forEach { h ->
                val c = hexColor(h); val on = st.color == c
                Box(Modifier.size(42.dp).clip(CircleShape).background(if (on) p.sel2 else p.line2).clickable(onClickLabel = "換這個顏色") { SoundFx.play(Cue.TAP); st.color = c }.padding(if (on) 5.dp else 2.dp).clip(CircleShape).background(c))
            }
        }
        Row(Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) { Box(Modifier.size((6 + st.width * 480).dp.coerceAtMost(36.dp)).clip(CircleShape).background(st.color).border(1.dp, p.line2, CircleShape)) }
            RoundSlider(st.width, { st.width = it }, 0.004f..0.06f, p.star, "筆的粗細", Modifier.weight(1f), sound = false)
            IconCircleButton("undo", "復原一筆", { if (st.count > 0) SoundFx.play(Cue.UNDO); st.undo() }, size = 46.dp, background = p.cream2, tint = if (st.count > 0) p.ink else p.ink3)
            IconCircleButton("undo", "再畫回來", { st.redo() }, Modifier.graphicsLayer { scaleX = -1f }, size = 46.dp, background = p.cream2, tint = if (st.gone.isNotEmpty()) p.ink else p.ink3)
            IconCircleButton("broom", "全部擦掉", { if (st.count > 0) SoundFx.play(Cue.BROOM); st.clear() }, size = 46.dp, background = p.cream2)
        }
    }
}

/** 整個螢幕都是紙。上面只有收起來和畫好了，工具在最下面；收起來再打開，剛剛畫的還在。 */
@Composable
fun FullSketch(st: SketchState, title: String, note: String, paper: Color, ok: String, onOk: () -> Unit, onClose: () -> Unit, onStroke: () -> Unit = {}, extra: @Composable () -> Unit = {}) {
    val p = LifaTheme.colors
    Dialog({ SoundFx.play(Cue.SHEET_DOWN); onClose() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarsTone(false)
        app.everley.lifaos.ui.components.HoldPopups()
        Box(Modifier.fillMaxSize().background(paper)) {
            SketchCanvas(st, Modifier.fillMaxSize(), onStroke)
            if (st.count == 0) Text(note, style = MaterialTheme.typography.titleMedium, color = Color(0x665B4636), textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.align(Alignment.Center).padding(40.dp))
            Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconCircleButton("x", "先收起來", { SoundFx.play(Cue.SHEET_DOWN); onClose() }, size = 48.dp)
                Column(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(p.surface.copy(alpha = 0.92f)).padding(horizontal = 16.dp, vertical = 9.dp)) { Text(title, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 1); extra() }
                NookButton(ok, onOk, kind = ButtonKind.LEAF, icon = "check")
            }
            SketchTools(st, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(12.dp))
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
