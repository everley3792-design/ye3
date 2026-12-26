// File: app/src/main/java/app/everley/lifaos/ui/components/CropDialog.kt
package app.everley.lifaos.ui.components

import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

/**
 * 裁切：拖曳移動、兩指縮放、滑桿微調、一次轉 90 度。圖永遠蓋滿裁切框，不會露出空白。
 * onDone 回傳 pic:檔名。
 */
@Composable
fun CropDialog(uri: Uri, aspect: Float, round: Boolean, onDone: (String) -> Unit, onDismiss: () -> Unit, outEdge: Int = if (round) 640 else 1440) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var turns by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    val src by produceState<Bitmap?>(null, uri, turns) {
        val base = withContext(Dispatchers.IO) { PicStore.load(ctx, uri, 1800) }
        if (base == null) { failed = true; return@produceState }
        value = if (turns % 4 == 0) base else withContext(Dispatchers.Default) { Bitmap.createBitmap(base, 0, 0, base.width, base.height, Matrix().apply { postRotate(90f * (turns % 4)) }, true) }
    }
    LaunchedEffect(failed) { if (failed) { LifaMessenger.banner("這張圖讀不出來，換一張試試", "圖片", "image"); onDismiss() } }
    var box by remember { mutableStateOf(IntSize.Zero) }
    var zoom by remember(uri, turns) { mutableFloatStateOf(1f) }
    var off by remember(uri, turns) { mutableStateOf(Offset.Zero) }
    var busy by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarsTone(true)
        Column(Modifier.fillMaxSize().background(Color(0xFF2B2318)).statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("拖一拖、捏一捏，放到剛好的位置", style = MaterialTheme.typography.titleMedium, color = Color(0xFFFFF6DC), modifier = Modifier.padding(top = 18.dp, bottom = 10.dp))
            Box(Modifier.fillMaxWidth().weight(1f).onSizeChanged { box = it }.clipToBounds(), contentAlignment = Alignment.Center) {
                val bmp = src
                val pad = 24.dp
                if (bmp != null && box.width > 0) {
                    val img = remember(bmp) { bmp.asImageBitmap() }
                    val padPx = with(androidx.compose.ui.platform.LocalDensity.current) { pad.toPx() }
                    val fw = min(box.width - padPx * 2, (box.height - padPx * 2) * aspect)
                    val fh = fw / aspect
                    val base = max(fw / bmp.width, fh / bmp.height)
                    fun clampOff(o: Offset, z: Float): Offset {
                        val mx = max(0f, (bmp.width * base * z - fw) / 2f); val my = max(0f, (bmp.height * base * z - fh) / 2f)
                        return Offset(o.x.coerceIn(-mx, mx), o.y.coerceIn(-my, my))
                    }
                    Canvas(
                        Modifier.fillMaxSize()
                            .pointerInput(bmp, fw) { detectTransformGestures { _, pan, z, _ -> zoom = (zoom * z).coerceIn(1f, 6f); off = clampOff(off + pan, zoom) } }
                            .pointerInput(bmp) { detectTapGestures(onDoubleTap = { zoom = if (zoom > 1.4f) 1f else 2f; off = clampOff(off, zoom) }) },
                    ) {
                        val c = Offset(size.width / 2, size.height / 2)
                        val k = base * zoom
                        withTransform({ translate(c.x + off.x - bmp.width * k / 2, c.y + off.y - bmp.height * k / 2); scale(k, k, Offset.Zero) }) { drawImage(img) }
                        val frame = Rect(c.x - fw / 2, c.y - fh / 2, c.x + fw / 2, c.y + fh / 2)
                        val hole = Path().apply {
                            fillType = PathFillType.EvenOdd
                            addRect(Rect(0f, 0f, size.width, size.height))
                            if (round) addOval(frame) else addRoundRect(RoundRect(frame, CornerRadius(22.dp.toPx())))
                        }
                        drawPath(hole, Color(0xB32B2318))
                        val st = Stroke(3.dp.toPx())
                        if (round) drawOval(Color(0xFFFFDD57), frame.topLeft, frame.size, style = st) else drawRoundRect(Color(0xFFFFDD57), frame.topLeft, frame.size, CornerRadius(22.dp.toPx()), style = st)
                        listOf(1f / 3, 2f / 3).forEach { t ->
                            drawLine(Color.White.copy(alpha = 0.22f), Offset(frame.left + frame.width * t, frame.top), Offset(frame.left + frame.width * t, frame.bottom), 1.dp.toPx())
                            drawLine(Color.White.copy(alpha = 0.22f), Offset(frame.left, frame.top + frame.height * t), Offset(frame.right, frame.top + frame.height * t), 1.dp.toPx())
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LifaIcon("image", null, tint = Color.White.copy(alpha = 0.7f))
                Slider(zoom, { zoom = it; app.everley.lifaos.audio.SoundFx.slide((it - 1f) / 5f) }, Modifier.weight(1f), valueRange = 1f..6f, colors = SliderDefaults.colors(thumbColor = Color(0xFFFFDD57), activeTrackColor = Color(0xFFFFDD57), inactiveTrackColor = Color(0x55FFF6DC)))
                IconCircleButton("refresh", "轉 90 度", { turns++ }, tint = Color(0xFF5B4636), background = Color(0xFFFFF6DC))
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NookButton("取消", onDismiss, Modifier.weight(1f), kind = ButtonKind.WOOD)
                NookButton(if (busy) "收好中…" else "就用這樣", {
                    val bmp = src
                    if (bmp != null && !busy && box.width > 0) {
                        busy = true
                        scope.launch {
                            val padPx = 24f * ctx.resources.displayMetrics.density
                            val fw = min(box.width - padPx * 2, (box.height - padPx * 2) * aspect)
                            val fh = fw / aspect
                            val base = max(fw / bmp.width, fh / bmp.height)
                            val mx = max(0f, (bmp.width * base * zoom - fw) / 2f); val my = max(0f, (bmp.height * base * zoom - fh) / 2f)
                            val o = Offset(off.x.coerceIn(-mx, mx), off.y.coerceIn(-my, my))
                            val out = withContext(Dispatchers.IO) {
                                val k = base * zoom
                                val w = (fw / k); val h = (fh / k)
                                val x = (bmp.width / 2f - o.x / k - w / 2f).coerceIn(0f, (bmp.width - w).coerceAtLeast(0f))
                                val y = (bmp.height / 2f - o.y / k - h / 2f).coerceIn(0f, (bmp.height - h).coerceAtLeast(0f))
                                val cut = Bitmap.createBitmap(bmp, x.toInt(), y.toInt(), w.toInt().coerceIn(1, bmp.width - x.toInt()), h.toInt().coerceIn(1, bmp.height - y.toInt()))
                                val m = max(cut.width, cut.height)
                                PicStore.saveBitmap(if (m > outEdge) Bitmap.createScaledBitmap(cut, cut.width * outEdge / m, cut.height * outEdge / m, true) else cut)
                            }
                            onDone(out)
                        }
                    }
                }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "check")
            }
        }
    }
}
