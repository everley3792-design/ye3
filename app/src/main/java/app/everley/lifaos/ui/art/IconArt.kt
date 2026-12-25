// File: app/src/main/java/app/everley/lifaos/ui/art/IconArt.kt
package app.everley.lifaos.ui.art

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.FutureTask
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * 填色小圖示（原創）：建置前就把所有圖示畫成一張圖集（tools/art/sheet.py → assets/icons.webp），
 * 啟動時在背景解一次，之後每個圖示都只是貼圖集上的一小格，不用在手機上解析或描繪任何路徑。
 */
object IconArt {
    private class Sheet(val img: ImageBitmap, val at: Map<String, IntOffset>, val size: IntSize)

    @Volatile private var app: Context? = null
    private val cache = ConcurrentHashMap<String, Painter>()
    private val task = FutureTask { load(app!!) }
    private val sheet: Sheet get() = task.get()

    /** App 一啟動就呼叫：在背景解圖集。 */
    fun warmUp(context: Context) {
        if (app != null) return
        app = context.applicationContext
        Thread(task, "lifa-icons").apply { isDaemon = true }.start()
    }

    private fun load(context: Context): Sheet {
        val o = Json.parseToJsonElement(context.assets.open("icons_sheet.json").use { it.readBytes().toString(Charsets.UTF_8) }).jsonObject
        val cell = o["cell"]!!.jsonPrimitive.int; val pad = o["pad"]!!.jsonPrimitive.int; val cols = o["cols"]!!.jsonPrimitive.int
        val names = o["color"]!!.jsonArray.map { it.jsonPrimitive.content } + o["tile"]!!.jsonArray.map { "tile:" + it.jsonPrimitive.content }
        val opt = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888; inScaled = false }
        val bmp = context.assets.open("icons.webp").use { BitmapFactory.decodeStream(it, null, opt) }!!
        bmp.setHasMipMap(true)
        bmp.prepareToDraw()
        return Sheet(bmp.asImageBitmap(), names.withIndex().associate { (i, n) -> n to IntOffset((i % cols) * cell + pad, (i / cols) * cell + pad) }, IntSize(cell - 2 * pad, cell - 2 * pad))
    }

    fun painter(context: Context, name: String, onTile: Boolean = false): Painter? {
        warmUp(context)
        val key = if (onTile) "tile:$name" else name
        cache[key]?.let { return it }
        val s = sheet
        val at = s.at[key] ?: return null
        return BitmapPainter(s.img, at, s.size, FilterQuality.Medium).also { cache[key] = it }
    }

    fun hasTile(context: Context, name: String): Boolean = painter(context, name, true) != null
}
