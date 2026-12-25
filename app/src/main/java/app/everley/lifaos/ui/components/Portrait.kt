// File: app/src/main/java/app/everley/lifaos/ui/components/Portrait.kt
package app.everley.lifaos.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/** 圖片一律縮小後存成 data URI（和網頁版同一種格式），備份檔裡就帶著，不需要任何儲存權限。 */
object PicStore {
    private val cache = LruCache<String, ImageBitmap>(24)

    fun cached(uri: String): ImageBitmap? = cache.get(uri)

    fun decode(uri: String): ImageBitmap? {
        if (!uri.startsWith("data:image")) return null
        cache.get(uri)?.let { return it }
        return runCatching {
            val bytes = Base64.decode(uri.substringAfter("base64,"), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()?.also { cache.put(uri, it) }
    }

    /** 讀相片 → 置中裁成正方形 → 最長邊 420px → JPEG。 */
    fun encode(context: Context, uri: Uri, edge: Int = 420): String? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= edge) sample *= 2
        val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return null
        val side = minOf(raw.width, raw.height)
        val sq = Bitmap.createBitmap(raw, (raw.width - side) / 2, (raw.height - side) / 4, side, side)
        val out = if (side > edge) Bitmap.createScaledBitmap(sq, edge, edge, true) else sq
        val bos = ByteArrayOutputStream()
        out.compress(Bitmap.CompressFormat.JPEG, 82, bos)
        "data:image/jpeg;base64," + Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()
}

/** 頭像／立繪：有圖就顯示圖，沒有就顯示 fallback（名字的第一個字、圖示……）。 */
@Composable
fun Portrait(uri: String, modifier: Modifier = Modifier, size: Dp = 56.dp, shape: Shape = CircleShape, background: Color, fallback: @Composable () -> Unit) {
    val img by produceState(PicStore.cached(uri), uri) { if (value == null && uri.isNotBlank()) value = withContext(Dispatchers.Default) { PicStore.decode(uri) } }
    Box(modifier.size(size).clip(shape).background(background), contentAlignment = Alignment.Center) {
        val b = img
        if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else fallback()
    }
}

/** 表單裡的選圖列：目前的圖、從相簿選、拿掉。 */
@Composable
fun PicPickerRow(value: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val s = withContext(Dispatchers.IO) { PicStore.encode(context, uri) }
            if (s != null) onChange(s) else LifaMessenger.banner("這張圖讀不出來，換一張試試", "圖片", "image")
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Portrait(value, size = 72.dp, background = app.everley.lifaos.ui.theme.LifaTheme.colors.surface2) { LifaIcon("image", null, size = 28.dp, tint = app.everley.lifaos.ui.theme.LifaTheme.colors.ink3) }
        Spacer(Modifier.width(4.dp))
        NookButton("從相簿選", { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, kind = ButtonKind.SOFT, icon = "image", small = true)
        if (value.isNotBlank()) NookButton("拿掉", { onChange("") }, kind = ButtonKind.GHOST, icon = "x", small = true)
    }
}
