package app.everley.lifaos.ui.art

import androidx.compose.ui.graphics.lerp
import android.content.Context
import androidx.compose.ui.graphics.Color
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** 首頁橫幅的風景（山坡、果樹、小屋，原創）：依季節換顏色，依時段打光，晚上窗戶會亮。 */
object HeroArt {
    @Volatile private var root: JsonObject? = null
    private val TOKEN = Regex("\\$([a-z]+[0-9]?)")
    private val HEX = Regex("#[0-9A-Fa-f]{6}\\b|#[0-9A-Fa-f]{3}\\b")

    private val cache = java.util.concurrent.ConcurrentHashMap<String, String>()

    /** 某個時間點的光：天空上緣、天空下緣、打在地上的光、有多「夜」（0～1）。 */
    class Light(val top: Color, val bottom: Color, val land: Color, val night: Float)

    private val day = listOf(
        0f to Light(hexColor("#232A5C"), hexColor("#454C92"), Color(0.47f, 0.52f, 0.80f), 1f),
        4.3f to Light(hexColor("#2B3066"), hexColor("#555CA4"), Color(0.50f, 0.55f, 0.82f), 1f),
        5.4f to Light(hexColor("#6D6FB0"), hexColor("#F0B7A0"), Color(0.74f, 0.70f, 0.86f), 0.55f),
        6.3f to Light(hexColor("#FFC7AC"), hexColor("#FFE3BE"), Color(1f, 0.90f, 0.84f), 0.08f),
        8f to Light(hexColor("#C6E5EC"), hexColor("#FFF2D6"), Color(1f, 0.96f, 0.91f), 0f),
        10f to Light(hexColor("#93DBF3"), hexColor("#DDF6F6"), Color(1f, 1f, 1f), 0f),
        15f to Light(hexColor("#93DBF3"), hexColor("#E6F5EA"), Color(1f, 1f, 1f), 0f),
        16.6f to Light(hexColor("#F3C08F"), hexColor("#FFE6B4"), Color(1f, 0.93f, 0.82f), 0f),
        17.6f to Light(hexColor("#F9A285"), hexColor("#FFD6A0"), Color(1f, 0.83f, 0.72f), 0.12f),
        18.5f to Light(hexColor("#8069AE"), hexColor("#F2A38F"), Color(0.76f, 0.67f, 0.80f), 0.6f),
        19.6f to Light(hexColor("#343A76"), hexColor("#6A6AB2"), Color(0.53f, 0.57f, 0.83f), 1f),
        24f to Light(hexColor("#232A5C"), hexColor("#454C92"), Color(0.47f, 0.52f, 0.80f), 1f),
    )

    fun light(hr: Float): Light {
        val i = day.indexOfLast { it.first <= hr }.coerceIn(0, day.size - 2)
        val (h0, a) = day[i]; val (h1, b) = day[i + 1]
        val k = ((hr - h0) / (h1 - h0)).coerceIn(0f, 1f)
        return Light(lerp(a.top, b.top, k), lerp(a.bottom, b.bottom, k), lerp(a.land, b.land, k), a.night + (b.night - a.night) * k)
    }

    /**
     * 首頁用的「風景時間」：6 點日出、18 點日落。手機時區在台灣（UTC+8）時照台中真正的日出日落換算，
     * 所以冬天五點多天就黑了，夏天快七點還亮著。
     */
    fun sceneHour(at: java.time.LocalDateTime): Float {
        val t = at.hour + at.minute / 60.0
        if (java.time.ZoneId.systemDefault().rules.getOffset(at).totalSeconds != 8 * 3600) return t.toFloat()
        val (rise, set) = sunTimes(at.dayOfYear)
        return when {
            t in rise..set -> 6 + (t - rise) / (set - rise) * 12
            else -> { val past = if (t > set) t - set else t + 24 - set; (18 + past / (24 - (set - rise)) * 12) % 24 }
        }.toFloat()
    }

    /** 日出日落（小時），緯度 24.15、經度 120.67。誤差大約兩分鐘，看風景夠用。 */
    fun sunTimes(dayOfYear: Int): Pair<Double, Double> {
        val b = 2 * Math.PI * (dayOfYear - 81) / 364
        val eot = 9.87 * kotlin.math.sin(2 * b) - 7.53 * kotlin.math.cos(b) - 1.5 * kotlin.math.sin(b)
        val dec = Math.toRadians(23.44) * kotlin.math.sin(2 * Math.PI * (284 + dayOfYear) / 365)
        val lat = Math.toRadians(24.15)
        val w = Math.toDegrees(kotlin.math.acos((kotlin.math.sin(Math.toRadians(-0.83)) - kotlin.math.sin(lat) * kotlin.math.sin(dec)) / (kotlin.math.cos(lat) * kotlin.math.cos(dec)))) / 15
        val noon = 12 - (120.67 - 120) / 15 - eot / 60
        return noon - w to noon + w
    }

    /** 每十分鐘換一次光 */
    fun step(hr: Float): Int = (hr * 6).toInt()

    fun phaseOf(hr: Float) = if (hr >= 6 && hr < 18) (if (hr < 8.5f) "dawn" else if (hr < 16) "day" else "dusk") else "night"

    fun cached(season: String, step: Int): String? = cache["$season/$step"]

    /** 組好風景並連形狀一起解析；可以在背景呼叫。只留最近兩張，前面的收掉。 */
    fun land(context: Context, season: String, step: Int): String {
        cache["$season/$step"]?.let { return it }
        val svg = build(context, season, light(step / 6f))
        SvgParser.parse(svg)
        cache.keys.filter { it != "$season/${step - 1}" }.forEach { k -> cache.remove(k)?.let { if (it != svg) SvgParser.forget(it) } }
        cache["$season/$step"] = svg
        return svg
    }

    fun warmUp(context: Context) {
        val app = context.applicationContext
        Thread({ runCatching { land(app, TimeUtil.seasonOf().id, step(sceneHour(java.time.LocalDateTime.now()))) } }, "lifa-hero").apply { isDaemon = true }.start()
    }

    private fun build(context: Context, season: String, l: Light): String {
        val r = root ?: Json.parseToJsonElement(context.assets.open("hero.json").use { it.readBytes().toString(Charsets.UTF_8) }).jsonObject.also { root = it }
        val colors = HashMap<String, String>()
        r["seasons"]!!.jsonObject.let { it[season] ?: it["summer"]!! }.jsonObject.forEach { (k, v) -> colors[k] = v.jsonPrimitive.content }
        r["fix"]!!.jsonObject.forEach { (k, v) -> colors[k] = v.jsonPrimitive.content }
        val body = r[if (season == "winter") "bodySnow" else "body"]!!.jsonPrimitive.content
        val light = l.land
        val lamps = l.night > 0.35f
        fun lit(hex: String): String {
            val c = hexColor(hex)
            return "#%02X%02X%02X".format((c.red * light.red * 255).toInt(), (c.green * light.green * 255).toInt(), (c.blue * light.blue * 255).toInt())
        }
        val shaded = HEX.replace(TOKEN.replace(body) { m -> val k = m.groupValues[1]; if (lamps && k.startsWith("win")) "@$k" else colors[k] ?: "#FFFFFF" }) { lit(it.value) }
        return """<svg viewBox="0 0 358 122">${shaded.replace("@win2", "#FFF3C4").replace("@win", "#FFDE86")}</svg>"""
    }
}
