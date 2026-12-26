// File: app/src/main/java/app/everley/lifaos/ui/art/TarotArt.kt
package app.everley.lifaos.ui.art

import android.content.Context
import app.everley.lifaos.data.content.TarotBook
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** 塔羅牌面的插畫（assets/tarot.json，由 tools/art/tarot.py 產生）：大牌二十二張、宮廷牌十六張，數字牌用花色排出來。 */
object TarotArt {
    @Volatile private var j: JsonObject? = null
    private val cache = HashMap<String, String>()
    private val majors = listOf("The Fool", "The Magician", "The High Priestess", "The Empress", "The Emperor", "The Hierophant", "The Lovers", "The Chariot", "Strength", "The Hermit", "Wheel of Fortune", "Justice", "The Hanged Man", "Death", "Temperance", "The Devil", "The Tower", "The Star", "The Moon", "The Sun", "Judgement", "The World")
    private val bg = mapOf("WANDS" to ("#FFE9D2" to "#FBCFA6"), "CUPS" to ("#E3F4FB" to "#BFE3F3"), "SWORDS" to ("#ECEEF8" to "#CDD3EA"), "COINS" to ("#F8F0D4" to "#DCE6B0"))
    // 每個數字的排法：x、y、大小
    private val lay = mapOf(
        1 to listOf(Triple(50f, 66f, 2.3f)), 2 to listOf(Triple(50f, 42f, 1.35f), Triple(50f, 98f, 1.35f)), 3 to listOf(Triple(50f, 36f, 1.25f), Triple(28f, 94f, 1.25f), Triple(72f, 94f, 1.25f)),
        4 to listOf(Triple(30f, 42f, 1.2f), Triple(70f, 42f, 1.2f), Triple(30f, 98f, 1.2f), Triple(70f, 98f, 1.2f)), 5 to listOf(Triple(28f, 36f, 1.1f), Triple(72f, 36f, 1.1f), Triple(50f, 70f, 1.1f), Triple(28f, 104f, 1.1f), Triple(72f, 104f, 1.1f)),
        6 to listOf(28f, 72f).flatMap { x -> listOf(32f, 70f, 108f).map { Triple(x, it, 1.05f) } }, 7 to listOf(26f, 74f).flatMap { x -> listOf(34f, 72f, 110f).map { Triple(x, it, .95f) } } + Triple(50f, 52f, .95f),
        8 to listOf(26f, 74f).flatMap { x -> listOf(34f, 72f, 110f).map { Triple(x, it, .92f) } } + Triple(50f, 50f, .92f) + Triple(50f, 94f, .92f), 9 to listOf(22f, 50f, 78f).flatMap { x -> listOf(34f, 72f, 110f).map { Triple(x, it, .88f) } },
        10 to listOf(24f, 76f).flatMap { x -> listOf(27f, 55f, 83f, 111f).map { Triple(x, it, .8f) } } + Triple(50f, 41f, .8f) + Triple(50f, 97f, .8f),
    )
    fun svg(c: Context, en: String): String? {
        cache[en]?.let { return it }
        val root = j ?: runCatching { Json.parseToJsonElement(c.applicationContext.assets.open("tarot.json").bufferedReader().use { it.readText() }).jsonObject }.getOrNull()?.also { j = it } ?: return null
        val s = TarotBook.suit(en); val r = TarotBook.rank(en)
        val body = if (s == null) { val i = majors.indexOf(en); if (i < 0) return null; root["major"]!!.jsonObject["$i"]!!.jsonPrimitive.content }
        else if (r > 10) root["court"]!!.jsonObject["${s.name}$r"]!!.jsonPrimitive.content
        else if (r < 1) return null
        else { val sym = root["suit"]!!.jsonObject[s.name]!!.jsonPrimitive.content; val (a, b) = bg.getValue(s.name); "<rect width=\"100\" height=\"140\" fill=\"$a\"/><path d=\"M0 100q50-22 100 0v40H0z\" fill=\"$b\"/>" + (if (r == 1) "<circle cx=\"50\" cy=\"68\" r=\"40\" fill=\"#FFFFFF\" opacity=\".6\"/>" else "") + lay.getValue(r).joinToString("") { (x, y, k) -> "<g transform=\"translate($x $y) scale($k)\">$sym</g>" } }
        return "<svg viewBox=\"0 0 100 140\">$body</svg>".also { cache[en] = it }
    }
}
