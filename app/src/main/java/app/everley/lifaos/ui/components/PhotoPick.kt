// File: app/src/main/java/app/everley/lifaos/ui/components/PhotoPick.kt
package app.everley.lifaos.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.everley.lifaos.ui.theme.LifaTheme

/** 從相簿選一張、裁切、收進 App。呼叫回傳的函式就會打開相簿。 */
@Composable
fun rememberPhotoPick(aspect: Float = 1f, onDone: (String) -> Unit): () -> Unit {
    var crop by remember { mutableStateOf<Uri?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) crop = it }
    crop?.let { u -> CropDialog(u, aspect, false, { onDone(it); crop = null }, { crop = null }) }
    return { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

/** 現場拍一張、裁切、收進 App。相機寫在暫存檔，裁切完才會留下來。 */
@Composable
fun rememberPhotoShot(aspect: Float = 1f, round: Boolean = false, onDone: (String) -> Unit): () -> Unit {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var shot by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Uri?>(null) }
    var crop by remember { mutableStateOf<Uri?>(null) }
    val cam = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) crop = shot }
    crop?.let { u -> CropDialog(u, aspect, round, { onDone(it); crop = null }, { crop = null }) }
    return {
        runCatching {
            val f = java.io.File(java.io.File(ctx.cacheDir, "share").apply { mkdirs() }, "shot-${System.currentTimeMillis()}.jpg")
            ShareOut.uri(ctx, f).also { shot = it; cam.launch(it) }
        }.onFailure { LifaMessenger.banner("這台手機沒有可以用的相機", "相機", "camera") }
    }
}

/** 一排照片，最後兩格是拍一張和從相簿選；點照片右上角可以拿掉。 */
@Composable
fun PhotoStrip(images: List<String>, onChange: (List<String>) -> Unit, modifier: Modifier = Modifier, size: Dp = 84.dp, max: Int = 9) {
    val p = LifaTheme.colors
    val pick = rememberPhotoPick { onChange(images + it) }
    val shoot = rememberPhotoShot { onChange(images + it) }
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        images.forEach { i ->
            Box(Modifier.size(size)) {
                Pic(i, Modifier.size(size).clip(RoundedCornerShape(20.dp)), edge = 480, description = "照片")
                Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(26.dp).clip(RoundedCornerShape(50)).background(p.surface.copy(alpha = 0.86f)).clickable(role = Role.Button) { onChange(images - i) }, contentAlignment = Alignment.Center) { LifaIcon("x", "拿掉這張", size = 14.dp, tint = p.ink3) }
            }
        }
        if (images.size < max) listOf(Triple("camera", "拍一張", shoot), Triple("image", "從相簿選", pick)).forEach { (ic, label, go) ->
            Box(Modifier.size(size).clip(RoundedCornerShape(20.dp)).background(p.surface2).clickable(role = Role.Button) { go() }, contentAlignment = Alignment.Center) { LifaIcon(ic, label, size = size * 0.4f) }
        }
    }
}
