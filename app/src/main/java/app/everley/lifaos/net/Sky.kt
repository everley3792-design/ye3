// File: app/src/main/java/app/everley/lifaos/net/Sky.kt
package app.everley.lifaos.net

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt

data class Spot(val name: String, val lat: Double, val lon: Double)

/** 天空長什麼樣子：畫面、貼文和提醒都看這個。 */
enum class SkyKind(val label: String, val icon: String) { CLEAR("晴", "sun"), PARTLY("多雲時晴", "cloud"), CLOUDY("陰", "cloud"), FOG("起霧", "wind"), DRIZZLE("毛毛雨", "rain"), RAIN("下雨", "rain"), POUR("大雨", "rain"), SNOW("下雪", "snow"), STORM("打雷", "storm") }

data class HourSky(val at: LocalDateTime, val temp: Double, val rain: Int, val kind: SkyKind)
data class DaySky(val date: LocalDate, val hi: Double, val lo: Double, val rain: Int, val kind: SkyKind, val sunrise: String, val sunset: String, val uv: Double)
data class SkyNow(val place: String, val at: Long, val temp: Double, val feels: Double, val humid: Int, val wind: Double, val kind: SkyKind, val day: Boolean, val hours: List<HourSky>, val days: List<DaySky>, val pm25: Double? = null, val aqi: Int? = null, /** 那個地方和格林威治差幾秒 */ val off: Int = java.util.TimeZone.getDefault().getOffset(at) / 1000) {
    /** 那個地方現在幾點（看外國天氣的時候會和手機不一樣） */
    fun local(): LocalDateTime = LocalDateTime.now(java.time.ZoneOffset.ofTotalSeconds(off))
    val today: DaySky? get() = days.firstOrNull()
    /** 接下來幾小時最高的降雨機率 */
    fun rainSoon(now: LocalDateTime, h: Long = 8): Int = hours.filter { it.at >= now.minusHours(1) && it.at <= now.plusHours(h) }.maxOfOrNull { it.rain } ?: 0
}

object Sky {
    /** 台中二十九區，再加各縣市和她常會想看的幾個地方。 */
    val SPOTS: List<Spot> = """
        台中東區 24.137 120.697|台中中區 24.142 120.681|台中西區 24.141 120.664|台中南區 24.121 120.664|台中北區 24.160 120.682|台中西屯 24.182 120.627|台中南屯 24.138 120.643|台中北屯 24.182 120.687|太平 24.126 120.718|大里 24.099 120.678|霧峰 24.061 120.700|烏日 24.104 120.623|豐原 24.254 120.723|后里 24.305 120.711|石岡 24.275 120.780|東勢 24.258 120.828|和平 24.250 120.997|新社 24.234 120.809|潭子 24.209 120.705|大雅 24.229 120.648|神岡 24.258 120.661|大肚 24.153 120.541|沙鹿 24.233 120.566|龍井 24.193 120.546|梧棲 24.255 120.532|清水 24.268 120.560|大甲 24.349 120.622|外埔 24.332 120.654|大安 24.346 120.586
        |台北 25.038 121.564|新北板橋 25.014 121.462|基隆 25.128 121.739|桃園 24.994 121.301|新竹 24.804 120.971|苗栗 24.560 120.821|彰化 24.081 120.538|南投 23.910 120.684|日月潭 23.857 120.916|雲林斗六 23.707 120.543|嘉義 23.480 120.449|台南 22.999 120.227|高雄 22.627 120.301|屏東 22.673 120.488|宜蘭 24.757 121.753|花蓮 23.987 121.601|台東 22.758 121.144|澎湖 23.571 119.579|金門 24.437 118.318|馬祖 26.160 119.950
        |London 51.507 -0.128|Edinburgh 55.953 -3.188|Cambridge 52.205 0.119|Oxford 51.752 -1.258|New York 40.713 -74.006|Seattle 47.606 -122.332|Los Angeles 34.052 -118.244|Portland 45.515 -122.678|京都 35.012 135.768|東京 35.676 139.650
    """.split('|').mapNotNull { s -> val t = s.trim(); if (t.isEmpty()) return@mapNotNull null; val a = t.split(' '); Spot(a.dropLast(2).joinToString(" "), a[a.size - 2].toDouble(), a.last().toDouble()) }
    val HOME = SPOTS.first()

    /** 最近的地名；超過五十公里就說「附近」 */
    fun nearest(lat: Double, lon: Double): Spot {
        fun km(s: Spot) = hypot((s.lat - lat) * 111.0, (s.lon - lon) * 111.0 * cos(Math.toRadians(lat)))
        val s = SPOTS.minBy { km(it) }
        return Spot(if (km(s) < 50) s.name else "你這裡", lat, lon)
    }

    fun kindOf(code: Int): SkyKind = when (code) {
        0, 1 -> SkyKind.CLEAR; 2 -> SkyKind.PARTLY; 3 -> SkyKind.CLOUDY; 45, 48 -> SkyKind.FOG; in 51..57 -> SkyKind.DRIZZLE
        61, 63, 66, 80, 81 -> SkyKind.RAIN; 65, 67, 82 -> SkyKind.POUR; in 71..77, 85, 86 -> SkyKind.SNOW; in 95..99 -> SkyKind.STORM; else -> SkyKind.CLOUDY
    }

    private fun f(v: Double) = "%.2f".format(java.util.Locale.US, v)
    fun url(s: Spot): String = "https://api.open-meteo.com/v1/forecast?latitude=${f(s.lat)}&longitude=${f(s.lon)}&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m&hourly=temperature_2m,precipitation_probability,weather_code&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset,uv_index_max&timezone=auto&forecast_days=10"
    fun airUrl(s: Spot): String = "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=${f(s.lat)}&longitude=${f(s.lon)}&current=pm2_5,us_aqi&timezone=auto"

    private fun JsonElement?.num(): Double? = (this as? JsonPrimitive)?.doubleOrNull
    private fun JsonObject.arr(k: String): JsonArray = this[k]?.jsonArray ?: JsonArray(emptyList())
    private fun JsonElement?.str(): String = (this as? JsonPrimitive)?.content.orEmpty()

    fun parse(json: String, air: String?, place: String, at: Long): SkyNow? = runCatching {
        val r = Json.parseToJsonElement(json).jsonObject
        val c = r.getValue("current").jsonObject; val h = r.getValue("hourly").jsonObject; val d = r.getValue("daily").jsonObject
        val a = air?.let { runCatching { Json.parseToJsonElement(it).jsonObject["current"]?.jsonObject }.getOrNull() }
        SkyNow(
            place, at, c["temperature_2m"].num()!!, c["apparent_temperature"].num() ?: c["temperature_2m"].num()!!, c["relative_humidity_2m"].num()?.roundToInt() ?: 0, c["wind_speed_10m"].num() ?: 0.0, kindOf(c["weather_code"].num()?.toInt() ?: 3), c["is_day"].num() != 0.0,
            h.arr("time").mapIndexedNotNull { i, t -> h.arr("temperature_2m").getOrNull(i).num()?.let { HourSky(LocalDateTime.parse(t.str()), it, h.arr("precipitation_probability").getOrNull(i).num()?.toInt() ?: 0, kindOf(h.arr("weather_code").getOrNull(i).num()?.toInt() ?: 3)) } },
            d.arr("time").mapIndexedNotNull { i, t -> d.arr("temperature_2m_max").getOrNull(i).num()?.let { DaySky(LocalDate.parse(t.str()), it, d.arr("temperature_2m_min").getOrNull(i).num() ?: it, d.arr("precipitation_probability_max").getOrNull(i).num()?.toInt() ?: 0, kindOf(d.arr("weather_code").getOrNull(i).num()?.toInt() ?: 3), d.arr("sunrise").getOrNull(i).str().substringAfter('T'), d.arr("sunset").getOrNull(i).str().substringAfter('T'), d.arr("uv_index_max").getOrNull(i).num() ?: 0.0) } },
            a?.get("pm2_5").num(), a?.get("us_aqi").num()?.toInt(), r["utc_offset_seconds"].num()?.toInt() ?: 28_800,
        )
    }.getOrNull()

    /** 出門前的一兩句：只說用得到的。 */
    fun tips(s: SkyNow, now: LocalDateTime): List<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>(); val t = s.today
        val rain = s.rainSoon(now)
        if (rain >= 60) out += "umbrella" to "等一下很可能下雨，傘放在門邊" else if (rain >= 35) out += "umbrella" to "可能會飄一點雨，包包有位置就帶把小傘"
        if (s.feels >= 33) out += "drop" to "悶熱，冷氣先開、水多倒一杯" else if (s.feels <= 14) out += "shirt" to "冷，外套加一條圍巾剛好" else if (s.feels <= 20) out += "shirt" to "薄外套的溫度"
        if (t != null && t.hi - t.lo >= 9) out += "shirt" to "早晚差 ${(t.hi - t.lo).roundToInt()} 度，穿脫方便的比較舒服"
        if (t != null && t.uv >= 8 && now.hour in 9..15) out += "sun" to "紫外線強，走有影子的那一邊"
        s.aqi?.let { if (it > 150) out += "wind" to "空氣不太好，窗戶先關著，出門戴口罩" else if (it > 100) out += "wind" to "空氣普通偏差，對味道敏感的話戴個口罩" }
        if (rain < 20 && s.kind == SkyKind.CLEAR && s.humid < 75) out += "shirt" to "是可以曬衣服的天氣"
        return out.take(3)
    }
}
