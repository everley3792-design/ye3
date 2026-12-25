package app.everley.lifaos.ui.art

import android.content.Context
import androidx.compose.ui.graphics.Color
import app.everley.lifaos.ui.theme.hexColor
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** 首頁橫幅的風景（山坡、果樹、小屋，原創）：依季節換顏色，依時段打光，晚上窗戶會亮。 */
object HeroArt {
    @Volatile private var root: JsonObject? = null
    private val TOKEN = Regex("\\$([a-z]+[0-9]?)")
    private val HEX = Regex("#[0-9A-Fa-f]{6}\\b|#[0-9A-Fa-f]{3}\\b")

    fun land(context: Context, season: String, phase: String): String {
        val r = root ?: Json.parseToJsonElement(context.assets.open("hero.json").use { it.readBytes().toString(Charsets.UTF_8) }).jsonObject.also { root = it }
        val colors = HashMap<String, String>()
        r["seasons"]!!.jsonObject.let { it[season] ?: it["summer"]!! }.jsonObject.forEach { (k, v) -> colors[k] = v.jsonPrimitive.content }
        r["fix"]!!.jsonObject.forEach { (k, v) -> colors[k] = v.jsonPrimitive.content }
        val body = r[if (season == "winter") "bodySnow" else "body"]!!.jsonPrimitive.content
        val light = when (phase) { "dawn" -> Color(1f, 0.92f, 0.85f); "dusk" -> Color(1f, 0.83f, 0.72f); "night" -> Color(0.50f, 0.55f, 0.82f); else -> null }
        fun lit(hex: String): String {
            if (light == null) return hex
            val c = hexColor(hex)
            return "#%02X%02X%02X".format((c.red * light.red * 255).toInt(), (c.green * light.green * 255).toInt(), (c.blue * light.blue * 255).toInt())
        }
        val shaded = HEX.replace(TOKEN.replace(body) { m -> val k = m.groupValues[1]; if (phase == "night" && k.startsWith("win")) "@$k" else colors[k] ?: "#FFFFFF" }) { lit(it.value) }
        return """<svg viewBox="0 0 358 122">${shaded.replace("@win2", "#FFF3C4").replace("@win", "#FFDE86")}</svg>"""
    }
}
