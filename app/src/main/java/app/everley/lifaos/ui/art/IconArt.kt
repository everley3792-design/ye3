package app.everley.lifaos.ui.art

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import java.util.concurrent.ConcurrentHashMap
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * 原創填色圖示（assets/icons.json，48×48 的胖胖色塊）。每種尺寸只烤一次成點陣圖，
 * 之後清單捲動時只是貼圖，不會重算路徑。
 */
object IconArt {
    @Volatile private var color: Map<String, String> = emptyMap()
    @Volatile private var tile: Map<String, String> = emptyMap()
    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    private fun ensure(context: Context) {
        if (color.isNotEmpty()) return
        synchronized(this) {
            if (color.isNotEmpty()) return
            val root = Json.parseToJsonElement(context.assets.open("icons.json").use { it.readBytes().toString(Charsets.UTF_8) }).jsonObject
            fun JsonObject.flat() = mapValues { it.value.jsonPrimitive.content }
            tile = root["tile"]!!.jsonObject.flat()
            color = root["color"]!!.jsonObject.flat()
        }
    }

    fun has(context: Context, name: String): Boolean { ensure(context); return name in color }
    fun hasTile(context: Context, name: String): Boolean { ensure(context); return name in tile }

    fun bitmap(context: Context, name: String, px: Int, onTile: Boolean = false): ImageBitmap? {
        ensure(context)
        val body = (if (onTile) tile else color)[name] ?: return null
        val p = px.coerceIn(12, 420)
        return cache.getOrPut("$name@$p$onTile") { bakeSvg("""<svg viewBox="0 0 48 48">$body</svg>""", p / 48f) }
    }

    /** 啟動時在背景先烤好常用尺寸，第一次打開頁面就不會頓。 */
    fun warmUp(context: Context, density: Float) {
        Thread({
            runCatching {
                ensure(context)
                tile.keys.forEach { bitmap(context, it, (44 * density).toInt(), true) }
                listOf(12, 15, 17, 22, 24, 26).forEach { dp -> color.keys.forEach { bitmap(context, it, (dp * density).toInt()) } }
            }
        }, "lifa-icons").apply { isDaemon = true; priority = Thread.MIN_PRIORITY; start() }
    }
}
