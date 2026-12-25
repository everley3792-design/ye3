package app.everley.lifaos.ui.island

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import app.everley.lifaos.ui.art.bakeSvg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.float
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** 烤好的一張圖：w／h 是世界單位，ax／ay 是腳底錨點。 */
class Sprite(val img: ImageBitmap, val w: Float, val h: Float, val ax: Float, val ay: Float)

/** 島上的一個擺設；id 空白代表純裝飾，shake 開頭是可以搖的樹，其他是建築入口。 */
class Place(val sprite: String, val x: Float, val y: Float, val id: String)

class IslandPack(val key: String, val ground: Sprite, val sprites: Map<String, Sprite>, val places: List<Place>)

/** 一個角色的 7 格動作。 */
class Sheet(val frames: List<ImageBitmap>, val w: Float, val h: Float, val ax: Float, val ay: Float)

/**
 * 島嶼美術：assets/island.json 裡是原創 SVG，顏色用 ${'$'}token，依季節與日夜換色後烤成點陣圖。
 * 只烤一次、放在記憶體裡重複使用；換季或天黑才重烤。
 */
object IslandArt {
    const val W = 2400f
    const val H = 1000f
    private val lock = Mutex()
    @Volatile private var root: JsonObject? = null
    @Volatile var current: IslandPack? = null
        private set
    private val sheets = HashMap<String, Sheet>()
    private val TOKEN = Regex("\\$([a-z]+[0-9]?)")

    private fun load(context: Context): JsonObject = root ?: Json.parseToJsonElement(context.assets.open("island.json").use { it.readBytes().toString(Charsets.UTF_8) }).jsonObject.also { root = it }

    private fun JsonObject.str(k: String) = this[k]?.jsonPrimitive?.content.orEmpty()
    private fun JsonObject.num(k: String) = this[k]?.jsonPrimitive?.float ?: 0f

    /** 生物與貝殼的插畫（給小博物館、釣魚與彈窗用）。 */
    fun critter(context: Context, id: String): String {
        val body = load(context)["critters"]?.jsonObject?.str(id).orEmpty()
        return if (id.startsWith("f_")) """<svg viewBox="-6 -8 132 96">$body</svg>""" else """<svg viewBox="-2 -2 104 104">$body</svg>"""
    }

    suspend fun pack(context: Context, season: String, night: Boolean, xmas: Boolean): IslandPack = withContext(Dispatchers.Default) {
        lock.withLock {
            val key = "$season-$night-$xmas"
            current?.takeIf { it.key == key } ?: run {
                val r = load(context)
                val colors = HashMap<String, String>()
                (r["seasons"]!!.jsonObject[season] ?: r["seasons"]!!.jsonObject["summer"]!!).jsonObject.forEach { (k, v) -> colors[k] = v.jsonPrimitive.content }
                r["fix"]!!.jsonObject.forEach { (k, v) -> colors[k] = v.jsonPrimitive.content }
                colors["lamp"] = if (night) "#FFE36E" else "#FFF6D8"
                if (night) { colors["win"] = "#FFE08A"; colors["win2"] = "#FFF3C4" }
                fun paint(s: String) = TOKEN.replace(s) { colors[it.groupValues[1]] ?: "#FF00FF" }
                fun bake(o: JsonObject, scale: Float): Sprite {
                    val w = o.num("w"); val h = o.num("h")
                    // 樹冠、煙囪會超出一點點，上下左右多留 12
                    val pad = if (scale < 1.6f) 0f else 12f
                    val body = paint(o.str("svg")) + if (season == "winter") o.str("snow") else ""
                    return Sprite(bakeSvg("""<svg viewBox="${-pad} ${-pad} ${w + pad * 2} ${h + pad * 2}">$body</svg>""", scale), w + pad * 2, h + pad * 2, o.num("ax") + pad, o.num("ay") + pad)
                }
                val defs = r["sprites"]!!.jsonObject
                val places = r["place"]!!.jsonArray.map { a -> val l = a.jsonArray; Place(l[0].jsonPrimitive.content, l[1].jsonPrimitive.float, l[2].jsonPrimitive.float, l[3].jsonPrimitive.content) }.toMutableList()
                if (xmas) places += Place("xmas", 1400f, 648f, "event")
                val used = places.map { it.sprite }.toSet()
                val ground = bake(defs["ground"]!!.jsonObject, 1.5f)
                val sprites = used.associateWith { bake(defs[it]!!.jsonObject, 2f) }
                IslandPack(key, ground, sprites, places).also { current = it }
            }
        }
    }

    suspend fun resident(id: String): Sheet = sheet("r:$id") { f -> Folk.resident(id, f) }
    suspend fun player(look: Look): Sheet = sheet("p:$look") { f -> Folk.player(look, f) }
    suspend fun pet(kind: String, color: String): Sheet = withContext(Dispatchers.Default) {
        lock.withLock { sheets.getOrPut("t:$kind:$color") { Sheet((0..3).map { bakeSvg(Folk.pet(kind, color, it), 2f) }, 70f, 66f, 35f, 60f) } }
    }

    private suspend fun sheet(key: String, make: (Int) -> String): Sheet = withContext(Dispatchers.Default) {
        lock.withLock { sheets.getOrPut(key) { Sheet((0..6).map { bakeSvg(make(it), 1.5f) }, Folk.W, Folk.H, 50f - Folk.OX, 122f - Folk.OY) } }
    }

    /** 記憶體吃緊時放掉，需要再重烤。 */
    fun trim() { sheets.clear(); current = null }
}
