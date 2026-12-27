// File: app/src/main/java/app/everley/lifaos/data/repository/TeaBook.kt
package app.everley.lifaos.data.repository

import app.everley.lifaos.data.content.TeaEn
import app.everley.lifaos.data.content.More1
import app.everley.lifaos.data.content.TeaMore
import android.content.Context
import app.everley.lifaos.data.local.LifaJson
import app.everley.lifaos.util.TimeUtil
import kotlinx.serialization.Serializable
import java.time.LocalDateTime

/** 內容庫的一則（貼文或限時動態）。 */
@Serializable
data class TeaLine(
    val id: String,
    /** 插畫 */ val a: String = "",
    /** 內文 */ val t: String = "",
    /** 標籤 */ val g: List<String> = emptyList(),
    /** 時段 [起, 迄)，超過 24 代表隔天凌晨 */ val h: List<Int> = emptyList(),
    /** 季節 */ val s: String = "",
    /** 事件 */ val on: String = "",
    val moon: String = "",
    val date: List<String> = emptyList(),
    val first: Int = 0,
    /** 路過的留言：[[K（摩爾國王）, 內文]] */ val n: List<List<String>> = emptyList(),
    /** 只有這一則才用的，你可以回的話 */ val r: List<String> = emptyList(),
    /** 1：講的就是你，貼出來會標記你 */ val me: Int = 0,
)

@Serializable data class TeaReply(val k: String, val q: List<String> = emptyList(), val t: List<String> = emptyList())

@Serializable
data class TeaPack(
    val posts: List<TeaLine> = emptyList(), val stories: List<TeaLine> = emptyList(),
    val comments: Map<String, List<List<String>>> = emptyMap(), val replies: List<TeaReply> = emptyList(),
    /** 標籤 → 你可以回的話是哪一類；mineArlo 是用「艾洛」這個身份才會出現的 */
    val mineOf: Map<String, String> = emptyMap(), val mine: Map<String, List<String>> = emptyMap(), val mineArlo: Map<String, List<String>> = emptyMap(),
    val forms: List<List<String>> = emptyList(), val polls: List<List<String>> = emptyList(), val asks: List<String> = emptyList(),
)

/** 茶話的內容庫：全部事先寫好、放在 assets/tea.json，照規則挑，不連網、不用 AI。 */
object TeaBook {
    private lateinit var app: Context
    fun init(context: Context) { app = context.applicationContext }
    val pack: TeaPack by lazy { runCatching { LifaJson.decodeFromString(TeaPack.serializer(), app.assets.open("tea.json").use { it.readBytes().toString(Charsets.UTF_8) }) }.getOrDefault(TeaPack()).let { p ->
        fun of(l: List<More1>, k: String) = l.mapIndexed { i, x -> TeaLine("$k$i", x.art, x.t, listOf(x.tag).filter { it.isNotBlank() }, x.h, x.s) }
        val m = TeaMore.more; p.copy(posts = p.posts + of(m.posts, "mp"), stories = p.stories + of(m.stories, "ms"))
    } }

    /** 現在這個時間，這一則適不適合出現。 */
    fun fits(l: TeaLine, now: LocalDateTime = LocalDateTime.now()): Boolean {
        if (l.h.size == 2) { val h = now.hour; if (!(h in l.h[0] until l.h[1] || h + 24 in l.h[0] until l.h[1])) return false }
        if (l.s.isNotEmpty() && l.s != TimeUtil.seasonOf(now.toLocalDate()).id) return false
        if (l.date.isNotEmpty() && "%02d-%02d".format(now.monthValue, now.dayOfMonth) !in l.date) return false
        if (l.moon == "full" && !TimeUtil.isFullMoonWindow()) return false
        if (l.moon == "new" && !TimeUtil.isNewMoonWindow()) return false
        return true
    }

    /** 條件越特別，越優先出現。 */
    fun weight(l: TeaLine): Int = 2 + (if (l.date.isNotEmpty()) 60 else 0) + (if (l.moon.isNotEmpty()) 12 else 0) + (if (l.h.isNotEmpty()) 3 else 0) + (if (l.s.isNotEmpty()) 3 else 0)

    /** 你說了什麼 → 對到哪一種情境。需要小心的字眼永遠優先。 */
    fun intentOf(text: String): TeaReply {
        val t = text.lowercase()
        val list = pack.replies
        list.firstOrNull { it.k == "crisis" }?.takeIf { r -> r.q.any { it in t } || TeaEn.crisis(t) }?.let { return it }
        val en = TeaEn.hits(t)
        val order = listOf("selfblame", "alcohol", "dad", "insomnia", "sick", "anxious", "sad", "nothing", "angry")
        val hits = list.filter { it.k != "crisis" && it.k != "fallback" }.map { r -> r to r.q.filter { it.lowercase() in t }.maxOfOrNull { it.length }.let { maxOf(it ?: 0, en[r.k] ?: 0) } }.filter { it.second > 0 }
        if (hits.isEmpty()) return list.first { it.k == "fallback" }
        // 單一個字（好、嗯、早）只有在整句很短的時候才算
        val ok = hits.filter { (r, n) -> n >= 2 && !(r.k in setOf("yes", "no", "hello") && t.trim().length > 14 && r.k in en) || t.trim().length <= 4 || r.k in setOf("tea", "pets", "bird", "rain", "food") }
        if (ok.isEmpty()) return list.first { it.k == "fallback" }
        return ok.maxWith(compareBy({ it.second + if (it.first.k in order) 2 else 0 }, { -order.indexOf(it.first.k).let { i -> if (i < 0) 99 else i } })).first
    }

    /** 霖蘅的貼文下面，你可以回的三句：先放只屬於那一則的，再從同一類裡挑。[turn] 每按一次「換三句」加一。 */
    fun mineFor(p: app.everley.lifaos.data.local.entity.SocialPostEntity, arlo: Boolean, turn: Int): List<String> {
        val l = if (p.lineId.isBlank()) null else pack.posts.firstOrNull { it.id == p.lineId } ?: pack.stories.firstOrNull { it.id == p.lineId }
        val kinds = (l?.g ?: p.tags).mapNotNull { pack.mineOf[it] }.distinct()
        fun of(k: String) = pack.mine[k].orEmpty() + if (arlo) pack.mineArlo[k].orEmpty() else emptyList()
        val rnd = kotlin.random.Random(p.id.hashCode())
        // 難過的日子和小船底下，不放開玩笑的句子
        val soft = kinds.any { it == "low" || it == "boat" }
        val all = (l?.r.orEmpty() + kinds.flatMap { of(it) }.shuffled(rnd) + if (soft) emptyList() else of("any").shuffled(rnd)).distinct()
        return if (all.isEmpty()) emptyList() else List(minOf(3, all.size)) { all[(turn * 3 + it) % all.size] }
    }

    fun replies(kind: String): List<String> = pack.replies.firstOrNull { it.k == kind }?.t.orEmpty()

    /** 寫到很難受的字眼時，把平安卡輕輕放到旁邊（茶話、日記共用）。 */
    fun needsCare(text: String): Boolean = pack.replies.firstOrNull { it.k == "crisis" }?.q.orEmpty().any { it in text } || TeaEn.crisis(text)
    fun wantsDrink(text: String): Boolean = pack.replies.firstOrNull { it.k == "alcohol" }?.q.orEmpty().any { it in text } || TeaEn.wantsDrink(text)

    fun moonName(): String = TimeUtil.moonPhase(TimeUtil.moonAge()).zh
}
