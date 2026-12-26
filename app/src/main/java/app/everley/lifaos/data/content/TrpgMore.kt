// File: app/src/main/java/app/everley/lifaos/data/content/TrpgMore.kt
package app.everley.lifaos.data.content

import kotlin.random.Random

/** 怪物：全部是自己想的，每一隻都有想要的東西，也都有不用打的辦法 */
class Foe(val name: String, val lands: List<String>, val lv: Int, val hp: Int, val ac: Int, val atk: Int, val dmg: String, val how: String, val weak: String, val want: String, val peace: String)

object TrpgMore {
    @Volatile var foeSrc: () -> String = { "" }; @Volatile var taleSrc: () -> String = { "" }
    val LANDS = listOf("森林", "城鎮", "地下", "水邊", "雪地", "荒野", "夢裡")
    val foes: List<Foe> by lazy { foeSrc().lineSequence().filter { it.isNotBlank() && it[0] != '#' }.mapNotNull { l -> val a = l.split('|'); if (a.size < 11) null else Foe(a[0], a[1].split(' '), a[2].toInt(), a[3].toInt(), a[4].toInt(), a[5].toInt(), a[6], a[7], a[8], a[9], a[10]) }.toList() }
    fun foe(name: String) = foes.firstOrNull { name.startsWith(it.name) }

    val tales: List<TrpgBook.Tale> by lazy { TrpgBook.tales + runCatching { parse(taleSrc()) }.getOrDefault(emptyList()) }
    private fun parse(s: String): List<TrpgBook.Tale> {
        val out = ArrayList<TrpgBook.Tale>(); var t = ""; var o = ""; var sc = ArrayList<TrpgBook.Scene>(); var say = ""; var ways = ArrayList<TrpgBook.Way>(); var g = ""; var k = ""; var end = ""
        s.lineSequence().filter { it.length > 2 && it[0] != '#' }.forEach { l -> val x = l.substring(2)
            when (l[0]) { 'T' -> { t = x.substringBefore('|'); o = x.substringAfter('|'); sc = ArrayList() }; 'S' -> { say = x; ways = ArrayList() }; 'W' -> { val a = x.split('|'); ways += TrpgBook.Way(a[0], a[1], a[2].trim().toInt()) }; 'G' -> g = x; 'O' -> k = x; 'C' -> sc += TrpgBook.Scene(say, ways, g, k, x); 'E' -> end = x; 'D' -> out += TrpgBook.Tale(t, o, sc, end, x) } }
        return out
    }

    /** 湊一場剛好的遭遇：隊伍人數乘等級當預算，輕鬆花四成、剛好花六成多、很難幾乎花完 */
    fun fight(n: Int, lv: Int, hard: Int, land: String, r: Random = Random(System.nanoTime())): List<Pair<Foe, Int>> {
        var left = (n.coerceAtLeast(1) * lv.coerceAtLeast(1) * listOf(0.4, 0.65, 0.95)[hard.coerceIn(0, 2)]).coerceAtLeast(1.0)
        val pool = foes.filter { (land.isBlank() || land in it.lands) && it.lv <= maxOf(1, lv + hard) }.ifEmpty { foes.filter { it.lv <= 2 } }; if (pool.isEmpty()) return emptyList()
        val lead = pool.filter { it.lv <= left + 0.5 }.ifEmpty { pool.filter { it.lv == pool.minOf { x -> x.lv } } }.let { l -> val top = l.maxOf { it.lv }; l.filter { it.lv >= top - 1 }.random(r) }
        val out = LinkedHashMap<Foe, Int>(); out[lead] = 1; left -= lead.lv
        while (left >= 1 && out.values.sum() < 8) { val c = pool.filter { it.lv <= left }.let { l -> l.filter { it in out.keys || out.size < 2 } }; if (c.isEmpty()) break; val x = c.random(r); out[x] = (out[x] ?: 0) + 1; left -= x.lv }
        return out.toList()
    }
    /** 每升一級要多少經驗 */
    fun need(lv: Int) = lv * 100
    val DIFF = listOf(5 to "閉著眼睛也會", 10 to "平常人可以", 13 to "有點難", 15 to "很難", 18 to "專家才會", 20 to "傳說", 25 to "幾乎不可能")
    private val AGAIN = listOf("可以，但是要付出一點東西", "不行，而且情況變了", "可以，還多了一個消息", "先等一下，有人來了", "可以，不過只有一次")
    fun rule(): String = AGAIN.random()
}
