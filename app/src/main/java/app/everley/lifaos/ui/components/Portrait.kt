// File: app/src/main/java/app/everley/lifaos/ui/components/Portrait.kt
package app.everley.lifaos.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max

/**
 * 圖片倉庫。資料表裡只存一個短字串：
 *  - pic:檔名      使用者的照片（App 內部空間，備份時一起打包）
 *  - art:名字      內建插畫（assets/tea；帶斜線的放在自己的資料夾，例如 art:dex/b01）
 *  - data:image…   舊版存在資料表裡的小圖，照樣看得到
 *  - emblem:圖案:底色  內建頭像
 */
object PicStore {
    private lateinit var app: Context
    private val cache = object : LruCache<String, ImageBitmap>(48 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = (value.width * value.height / 256).coerceAtLeast(1)
    }

    fun init(context: Context) { app = context.applicationContext }

    /** 照片最長邊留多少（設定裡的「照片留大一點」） */
    @Volatile var maxEdge = 1440

    val dir: File get() = File(app.filesDir, "pics").apply { mkdirs() }
    fun file(uri: String): File = File(dir, uri.removePrefix("pic:").replace(Regex("[^A-Za-z0-9._-]"), ""))

    private fun key(uri: String, edge: Int) = if (edge <= 0) uri else "$uri@${bucket(edge)}"
    private fun bucket(edge: Int) = when { edge <= 0 -> 0; edge <= 220 -> 220; edge <= 480 -> 480; edge <= 820 -> 820; else -> 1440 }

    fun cached(uri: String, edge: Int = 0): ImageBitmap? = cache.get(key(uri, edge))

    fun decode(uri: String, edge: Int = 0): ImageBitmap? {
        val k = key(uri, edge)
        cache.get(k)?.let { return it }
        return runCatching {
            val open: () -> ByteArray? = {
                when {
                    uri.startsWith("data:image") -> Base64.decode(uri.substringAfter("base64,"), Base64.DEFAULT)
                    uri.startsWith("pic:") -> file(uri).takeIf { it.exists() }?.readBytes()
                    uri.startsWith("art:") -> uri.removePrefix("art:").let { n -> app.assets.open(if ('/' in n) "$n.webp" else "tea/$n.webp") }.use { it.readBytes() }
                    else -> null
                }
            }
            val bytes = open() ?: return null
            val opt = BitmapFactory.Options()
            val want = bucket(edge)
            if (want > 0) {
                val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, b)
                var s = 1
                while (minOf(b.outWidth, b.outHeight) / (s * 2) >= want) s *= 2
                opt.inSampleSize = s
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opt)?.asImageBitmap()
        }.getOrNull()?.also { it.prepareToDraw(); cache.put(k, it) }
    }

    /** 讀相片並照拍攝方向轉正，最長邊大約縮到 [edge]。 */
    fun load(context: Context, uri: Uri, edge: Int): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { d, info, _ ->
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val m = max(info.size.width, info.size.height)
                if (m > edge) { val k = edge.toFloat() / m; d.setTargetSize((info.size.width * k).toInt().coerceAtLeast(1), (info.size.height * k).toInt().coerceAtLeast(1)) }
            }
        } else {
            val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, b) }
            var s = 1
            while (max(b.outWidth, b.outHeight) / (s * 2) >= edge) s *= 2
            val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) } ?: return null
            val o = context.contentResolver.openInputStream(uri)?.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) } ?: 1
            val deg = when (o) { ExifInterface.ORIENTATION_ROTATE_90 -> 90f; ExifInterface.ORIENTATION_ROTATE_180 -> 180f; ExifInterface.ORIENTATION_ROTATE_270 -> 270f; else -> 0f }
            if (deg == 0f) raw else Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, Matrix().apply { postRotate(deg) }, true)
        }
    }.getOrNull()

    /** 存成檔案，回傳 pic:檔名。 */
    fun saveBitmap(bmp: Bitmap, quality: Int = 86): String {
        val name = TimeUtil.newId("p") + ".jpg"
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, quality, it) }
        return "pic:$name"
    }

    fun save(context: Context, uri: Uri, edge: Int = maxEdge): String? = load(context, uri, edge)?.let { saveBitmap(it) }

    /** 小頭像：置中裁成正方形，直接放在資料表裡（毛孩、OC、居民用）。 */
    fun encode(context: Context, uri: Uri, edge: Int = 420): String? = runCatching {
        val raw = load(context, uri, edge * 3) ?: return null
        val side = minOf(raw.width, raw.height)
        val sq = Bitmap.createBitmap(raw, (raw.width - side) / 2, (raw.height - side) / 4, side, side)
        val out = if (side > edge) Bitmap.createScaledBitmap(sq, edge, edge, true) else sq
        val bos = ByteArrayOutputStream()
        out.compress(Bitmap.CompressFormat.JPEG, 82, bos)
        "data:image/jpeg;base64," + Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()
}

/** 在背景把圖讀進來。 */
@Composable
fun rememberPic(uri: String, edge: Int = 0): ImageBitmap? {
    val img by produceState(PicStore.cached(uri, edge), uri, edge) { value = PicStore.cached(uri, edge) ?: if (uri.isBlank()) null else withContext(Dispatchers.IO) { PicStore.decode(uri, edge) } }
    return img
}

/** 一張圖：讀好之後輕輕浮出來；讀不到就留一塊紙色。 */
@Composable
fun Pic(uri: String, modifier: Modifier = Modifier, edge: Int = 820, contentScale: ContentScale = ContentScale.Crop, description: String? = null, background: Color = LifaTheme.colors.surface2, alignment: Alignment = Alignment.Center) {
    val hit = remember(uri) { PicStore.cached(uri, edge) != null }
    val img = rememberPic(uri, edge)
    val a = remember(uri) { Animatable(if (hit) 1f else 0f) }
    val motion = LifaTheme.motion.enabled
    LaunchedEffect(img != null) { if (img != null && a.value < 1f) { if (motion) a.animateTo(1f, tween(220)) else a.snapTo(1f) } }
    Box(modifier.background(background)) { img?.let { Image(it, description?.let { d -> app.everley.lifaos.ui.i18n.Lang.t(d) }, Modifier.fillMaxSize().graphicsLayer { alpha = a.value }, alignment = alignment, contentScale = contentScale) } }
}

/** 內建頭像的圖案。 */
val EMBLEMS = listOf("cat", "rabbit", "mushroom", "moon", "leaf", "book", "star", "flower", "heart", "gem", "feather", "umbrella", "teacup", "bird", "paw", "fan")
val EMBLEM_COLORS = listOf("#FFE3A8", "#CDEBE4", "#FBD3DE", "#D9D6FB", "#CFE8F5", "#D8EFC2", "#FFD6B8", "#F3E6CC")

/** 頭像／立繪：有圖就顯示圖，沒有就顯示 fallback（名字的第一個字、圖示……）。 */
@Composable
fun Portrait(uri: String, modifier: Modifier = Modifier, size: Dp = 56.dp, shape: Shape = CircleShape, background: Color, fallback: @Composable () -> Unit) {
    if (uri.startsWith("emblem:")) {
        val part = uri.split(':')
        Box(modifier.size(size).clip(shape).background(hexColor(part.getOrElse(2) { "#CDEBE4" })), contentAlignment = Alignment.Center) { LifaIcon(part.getOrElse(1) { "leaf" }, null, size = size * 0.66f) }
        return
    }
    val img = rememberPic(uri, if (size <= 80.dp) 220 else 480)
    Box(modifier.size(size).clip(shape).background(background), contentAlignment = Alignment.Center) {
        if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else fallback()
    }
}

/** 表單裡的選圖列：選了之後先裁切，再收進來。 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun PicPickerRow(value: String, round: Boolean = true, onChange: (String) -> Unit) {
    var crop by remember { mutableStateOf<Uri?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) crop = uri }
    val shoot = rememberPhotoShot(round = round) { onChange(it) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Portrait(value, size = if (round) 76.dp else 88.dp, shape = if (round) CircleShape else androidx.compose.foundation.shape.RoundedCornerShape(24.dp), background = LifaTheme.colors.surface2) { LifaIcon("image", null, size = 28.dp, tint = LifaTheme.colors.ink3) }
        androidx.compose.foundation.layout.FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("拍一張", { shoot() }, kind = ButtonKind.SOFT, icon = "camera", small = true)
            NookButton("從相簿選", { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, kind = ButtonKind.SOFT, icon = "image", small = true)
            if (value.isNotBlank()) NookButton("拿掉", { onChange("") }, kind = ButtonKind.GHOST, icon = "x", small = true)
        }
    }
    crop?.let { u -> CropDialog(u, aspect = 1f, round = round, onDone = { onChange(it); crop = null }, onDismiss = { crop = null }) }
}
