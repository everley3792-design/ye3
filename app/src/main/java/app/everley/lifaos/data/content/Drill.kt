// File: app/src/main/java/app/everley/lifaos/data/content/Drill.kt
package app.everley.lifaos.data.content

import kotlin.math.abs
import kotlin.math.min

/** 一張卡的三個方向：看英文想中文、看中文想英文、聽聲音。會認不等於會用，所以各自排程。 */
enum class Way(val key: String, val label: String) { READ("", "英 → 中"), RECALL("W", "中 → 英"), LISTEN("L", "聽") }

/** 排隊中的一張 */
data class Slot(val id: String, val way: Way) { fun raw() = "$id~${way.key}"; companion object { fun of(s: String): Slot { val i = s.lastIndexOf('~'); return Slot(s.substring(0, i), Way.entries.first { it.key == s.substring(i + 1) }) } } }
class CardNow(val slot: Slot, val word: String, val zh: String, val fresh: Boolean, val due: String, val stable: Double, val hold: Boolean = false, val at: String = "")

/** 等一下再來的：第幾張之後、或幾點之後 */
class Again(val slot: Slot, val after: Int, val time: Long) { fun raw() = "${slot.raw()}@$after@$time" }

/** 今天練到哪裡 */
class Today1(val day: String, val seen: Int = 0, val news: Int = 0, val revs: Int = 0, val again: List<Again> = emptyList(), val last: List<String> = emptyList()) {
    fun save(): Map<String, String> = mapOf("day" to day, "seen" to "$seen", "news" to "$news", "revs" to "$revs", "again" to again.joinToString(";") { it.raw() }, "last" to last.joinToString(";"))
    companion object {
        /** 換天的時候：還沒過的那幾張帶到今天，其他歸零 */
        fun load(m: Map<String, String>, today: String): Today1 {
            val again = m["again"].orEmpty().split(';').filter { it.isNotBlank() }.mapNotNull { s -> val a = s.split('@'); if (a.size == 3) runCatching { Again(Slot.of(a[0]), a[1].toInt(), a[2].toLong()) }.getOrNull() else null }
            if (m["day"] != today) return Today1(today, again = again.map { Again(it.slot, 0, 0) })
            return Today1(today, m["seen"]?.toIntOrNull() ?: 0, m["news"]?.toIntOrNull() ?: 0, m["revs"]?.toIntOrNull() ?: 0, again, m["last"].orEmpty().split(';').filter { it.isNotBlank() })
        }
    }
}

/**
 * 排卡的規則：
 * 忘了的至少隔 5 張或 5 分鐘才回來；新字和複習分開算，重來的不佔額度；
 * 長得像或意思像的不排在前後；每四張複習放一個新字。
 */
object Drill {
    const val GAP = 5; const val WAIT = 300L; const val LEECH = 4
    fun edit(a: String, b: String): Int { val d = IntArray(b.length + 1) { it }; for (i in 1..a.length) { var p = d[0]; d[0] = i; for (j in 1..b.length) { val t = d[j]; d[j] = min(min(d[j] + 1, d[j - 1] + 1), p + if (a[i - 1] == b[j - 1]) 0 else 1); p = t } }; return d[b.length] }
    /** 會搞混：拼字很近，或中文有一個共同的意思 */
    fun alike(a: String, az: String, b: String, bz: String): Boolean {
        val x = a.lowercase(); val y = b.lowercase(); if (x == y) return true
        if (min(x.length, y.length) >= 4 && abs(x.length - y.length) <= 2 && edit(x, y) <= (if (min(x.length, y.length) >= 7) 2 else 1) + (if (x.take(1) != y.take(1) && x.drop(1) == y.drop(1)) 1 else 0)) return true
        fun p(s: String) = s.split('；', ';', '、', '，', ',', '/', ' ').map { it.trim().removeSuffix("的").removeSuffix("地") }.filter { it.length >= 2 }.toSet()
        return p(az).intersect(p(bz)).isNotEmpty()
    }

    class Pick(val card: CardNow?, val early: Boolean, val left: Int, val news: Int, val revs: Int, val again: Int)
    fun next(all: List<CardNow>, t: Today1, today: String, now: Long, maxNew: Int, maxRev: Int, extra: Int = 0): Pick {
        val by = all.associateBy { it.slot }; val wait = t.again.filter { by[it.slot]?.hold == false }; val waiting = wait.map { it.slot }.toSet()
        val revs = all.filter { !it.fresh && !it.hold && it.due <= today && it.slot !in waiting }.sortedWith(compareBy({ it.due }, { it.stable }, { it.slot.id })); val news = all.filter { it.fresh && !it.hold && it.slot !in waiting && it.slot.way == Way.READ }.sortedWith(compareBy({ it.at }, { it.slot.id }))
        val nr = revs.take((maxRev + extra - t.revs).coerceAtLeast(0)); val nn = news.take((maxNew + (extra + 1) / 2 - t.news).coerceAtLeast(0))
        val left = nr.size + nn.size + wait.size
        fun pick(c: CardNow?, early: Boolean = false) = Pick(c, early, left, nn.size, nr.size, wait.size)
        val lately = t.last.takeLast(3).mapNotNull { by[Slot.of(it)] }
        fun calm(c: CardNow) = lately.none { it.slot.id == c.slot.id || alike(it.word, it.zh, c.word, c.zh) }
        wait.filter { it.after <= t.seen || it.time <= now }.minByOrNull { it.time }?.let { return pick(by[it.slot]) }
        val fresh = nn.isNotEmpty() && (nr.isEmpty() || t.seen % 4 == 3); val main = if (fresh) nn else nr; val side = if (fresh) nr else nn
        (main.firstOrNull { calm(it) } ?: side.firstOrNull { calm(it) } ?: main.firstOrNull() ?: side.firstOrNull())?.let { return pick(it) }
        // 只剩等一下再來的：先給隔最久的那張，畫面會說「提早一點」
        return pick(wait.minByOrNull { it.after }?.let { by[it.slot] }, true)
    }
    /** 答完一張。[again] 是忘了。 */
    fun done(t: Today1, c: CardNow, again: Boolean, now: Long): Today1 {
        val was = t.again.any { it.slot == c.slot }; val seen = t.seen + 1; val rest = t.again.filter { it.slot != c.slot }
        return Today1(t.day, seen, t.news + if (!was && c.fresh) 1 else 0, t.revs + if (!was && !c.fresh) 1 else 0, if (again) rest + Again(c.slot, seen + GAP, now + WAIT) else rest, (t.last + c.slot.raw()).takeLast(6))
    }
}
