// File: app/src/main/java/app/everley/lifaos/ui/components/ShareCard.kt
package app.everley.lifaos.ui.components

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** 把畫面上的一塊（名片、月冊、價目表……）存成圖片。 */
class Snapper(val layer: GraphicsLayer) {
    suspend fun bitmap(): Bitmap? = runCatching {
        val b = layer.toImageBitmap().asAndroidBitmap()
        if (Build.VERSION.SDK_INT >= 26 && b.config == Bitmap.Config.HARDWARE) b.copy(Bitmap.Config.ARGB_8888, false) else b
    }.getOrNull()
}

@Composable
fun rememberSnapper(): Snapper { val l = rememberGraphicsLayer(); return remember(l) { Snapper(l) } }

fun Modifier.snap(s: Snapper): Modifier = drawWithContent { s.layer.record { this@drawWithContent.drawContent() }; drawLayer(s.layer) }

/** 分享：圖片與檔案只放在暫存區，交給系統的分享選單，由你決定要給誰。 */
object ShareOut {
    private fun dir(ctx: Context) = File(ctx.cacheDir, "share").apply { mkdirs() }
    fun uri(ctx: Context, f: File): Uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)

    suspend fun png(ctx: Context, bmp: Bitmap, name: String): File = withContext(Dispatchers.IO) {
        File(dir(ctx), safe(name) + ".png").also { f -> f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }

    fun file(ctx: Context, name: String): File = File(dir(ctx), safe(name))
    private fun safe(n: String) = n.replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_").take(60)

    fun send(ctx: Context, f: File, mime: String, title: String) {
        val u = uri(ctx, f)
        val i = Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).apply { clipData = ClipData.newRawUri(title, u) }
        runCatching { ctx.startActivity(Intent.createChooser(i, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)) }.onFailure { LifaMessenger.banner("這台手機沒有可以分享的 App", "分享", "send") }
    }

    fun text(ctx: Context, body: String, title: String) {
        runCatching { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, body), title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    fun copy(ctx: Context, body: String, label: String = "Lifa") {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, body))
        LifaMessenger.banner("複製好了，可以直接貼上", label, "check")
    }

    fun dial(ctx: Context, number: String) {
        runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { copy(ctx, number, "電話") }
    }
}
