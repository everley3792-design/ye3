// File: app/src/main/java/app/everley/lifaos/data/content/Rooms.kt
package app.everley.lifaos.data.content

/** 其他聊天室。訊息是紀錄（refId 哪一間、tag 誰說的、body 內容），國王的話在 tea_king.txt。 */
object Rooms {
    const val ROOM = "tea_room"; const val MSG = "tea_roommsg"
    private var load: (String) -> String = { "" }
    fun init(f: (String) -> String) { load = f }
    class Pool(val keys: List<String>, val say: List<String>)
    val king: List<Pool> by lazy { val o = ArrayList<Pool>(); var k = emptyList<String>(); var l = ArrayList<String>(); runCatching { load("tea_king.txt") }.getOrDefault("").lineSequence().forEach { s -> if (s.isBlank() || s.startsWith("#")) return@forEach; if (s.startsWith("=")) { if (l.isNotEmpty()) o += Pool(k, l); k = s.drop(1).split(',').filter { it.isNotBlank() }; l = ArrayList() } else l += s.substringBefore('^') }; if (l.isNotEmpty()) o += Pool(k, l); o }
    fun kingSays(t: String, seen: Set<String>, r: kotlin.random.Random): String? { val p = king.filter { it.keys.isNotEmpty() }.firstOrNull { p -> p.keys.any { it.lowercase() in t.lowercase() } } ?: king.firstOrNull { it.keys.isEmpty() } ?: return null; return p.say.filter { it !in seen }.ifEmpty { p.say }.randomOrNull(r) }
}
