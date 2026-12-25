// File: app/src/main/java/app/everley/lifaos/ui/components/PhotoViewer.kt
package app.everley.lifaos.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.ui.pad.PadBus
import app.everley.lifaos.ui.pad.PadKey
import app.everley.lifaos.ui.theme.LifaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 看大圖。任何地方的照片點一下就會到這裡，看的是整張，不裁切。 */
object Viewer {
    class Shots(val images: List<String>, val at: Int, val title: String)
    var now by mutableStateOf<Shots?>(null)
        private set

    fun show(images: List<String>, at: Int = 0, title: String = "") {
        val list = images.filter { it.isNotBlank() }
        if (list.isEmpty()) return
        val want = images.getOrNull(at)
        now = Shots(list, list.indexOf(want).coerceAtLeast(0), title)
    }
    fun close() { now = null }
}

/** 這張圖點一下可以看整張。 */
fun Modifier.viewable(images: List<String>, at: Int = 0, title: String = ""): Modifier = clickable(onClickLabel = "看大圖", role = Role.Image) { Viewer.show(images, at, title) }

@Composable
fun ViewerHost() {
    val s = Viewer.now ?: return
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    Dialog({ Viewer.close() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarsTone(true)
        val pager = rememberPagerState(s.at) { s.images.size }
        var zoomed by remember { mutableStateOf(false) }
        LaunchedEffect(pager.currentPage) { zoomed = false }
        // 手把的 L／R 換上一張、下一張
        LaunchedEffect(pager) { PadBus.keys.collect { k -> val to = pager.currentPage + when (k) { PadKey.LEFT -> -1; PadKey.RIGHT -> 1; else -> 0 }; if (to != pager.currentPage && to in s.images.indices) { SoundFx.play(Cue.TAP); pager.animateScrollToPage(to) } } }
        Box(Modifier.fillMaxSize().background(Color(0xF21E1812))) {
            HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = !zoomed) { i ->
                ZoomPic(s.images[i], active = i == pager.currentPage, onTap = { Viewer.close() }) { zoomed = it }
            }
            Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (s.images.size > 1) "${pager.currentPage + 1} / ${s.images.size}" else "", style = MaterialTheme.typography.labelLarge, color = Color(0xE6FFF6DC), modifier = Modifier.weight(1f).padding(start = 8.dp))
                Round("send", "傳出去") {
                    co.launch {
                        val ref = s.images[pager.currentPage]
                        val name = s.title.ifBlank { "照片" }.take(24)
                        val f = withContext(Dispatchers.IO) {
                            runCatching {
                                if (ref.startsWith("pic:")) ShareOut.file(ctx, "$name.jpg").also { PicStore.file(ref).copyTo(it, overwrite = true) }
                                else PicStore.decode(ref)?.asAndroidBitmap()?.let { ShareOut.png(ctx, it, name) }
                            }.getOrNull()
                        }
                        if (f != null) ShareOut.send(ctx, f, if (f.name.endsWith(".png")) "image/png" else "image/jpeg", name) else LifaMessenger.banner("這張圖拿不出來", "圖片", "image")
                    }
                }
                Box(Modifier.size(10.dp))
                Round("x", "關掉") { Viewer.close() }
            }
            if (s.images.size > 1) Row(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 22.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                s.images.take(12).indices.forEach { i -> Box(Modifier.size(if (i == pager.currentPage) 9.dp else 7.dp).clip(CircleShape).background(if (i == pager.currentPage) Color(0xFFFFDD57) else Color(0x66FFF6DC))) }
            }
        }
    }
}

@Composable
private fun Round(icon: String, label: String, onClick: () -> Unit) =
    Box(Modifier.size(46.dp).clip(CircleShape).background(Color(0x59000000)).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) { LifaIcon(icon, label, size = 20.dp, tint = Color.White) }

/** 一張可以放大的圖：兩指縮放、放大後單指移動、點兩下放大或還原。沒放大時手勢留給左右換頁。 */
@Composable
private fun ZoomPic(ref: String, active: Boolean, onTap: () -> Unit, onZoom: (Boolean) -> Unit) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var off by remember { mutableStateOf(Offset.Zero) }
    var box by remember { mutableStateOf(IntSize.Zero) }
    val co = rememberCoroutineScope()
    val motion = LifaTheme.motion.enabled
    fun fit(o: Offset, z: Float): Offset { val mx = box.width * (z - 1f) / 2f; val my = box.height * (z - 1f) / 2f; return Offset(o.x.coerceIn(-mx, mx), o.y.coerceIn(-my, my)) }
    fun glide(toZoom: Float, toOff: Offset) = co.launch {
        val z0 = zoom; val o0 = off
        if (!motion) { zoom = toZoom; off = toOff } else animate(0f, 1f, animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)) { t, _ -> zoom = (z0 + (toZoom - z0) * t).coerceIn(1f, 6f); off = Offset(o0.x + (toOff.x - o0.x) * t, o0.y + (toOff.y - o0.y) * t) }
        onZoom(toZoom > 1.01f)
    }
    // 換到別張之後，這張恢復原本大小
    LaunchedEffect(active) { if (!active) { zoom = 1f; off = Offset.Zero } }
    Pic(
        ref,
        Modifier.fillMaxSize().onSizeChanged { box = it }
            .pointerInput(ref) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val e = awaitPointerEvent()
                        if (e.changes.count { it.pressed } >= 2 || zoom > 1.01f) {
                            val z0 = zoom
                            val mid = e.calculateCentroid()
                            val at = if (mid.isSpecified) mid - Offset(box.width / 2f, box.height / 2f) else Offset.Zero
                            zoom = (z0 * e.calculateZoom()).coerceIn(1f, 6f)
                            off = if (zoom <= 1.01f) Offset.Zero else fit((off - at) * (zoom / z0) + at + e.calculatePan(), zoom)
                            onZoom(zoom > 1.01f)
                            e.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (e.changes.any { it.pressed })
                }
            }
            .pointerInput(ref) {
                detectTapGestures(
                    onDoubleTap = { p -> if (zoom > 1.2f) glide(1f, Offset.Zero) else glide(2.6f, fit(Offset(box.width / 2f - p.x, box.height / 2f - p.y) * 1.6f, 2.6f)) },
                    onTap = { if (zoom > 1.2f) glide(1f, Offset.Zero) else onTap() },
                )
            }
            .graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = off.x; translationY = off.y },
        edge = 1440, contentScale = ContentScale.Fit, description = "照片", background = Color.Transparent,
    )
}
