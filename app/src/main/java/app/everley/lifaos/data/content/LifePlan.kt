// File: app/src/main/java/app/everley/lifaos/data/content/LifePlan.kt
package app.everley.lifaos.data.content

import kotlinx.serialization.Serializable
import java.time.LocalDate
import kotlin.math.exp
import kotlin.random.Random

@Serializable data class HerAct(val id: String, val name: String, val icon: String, val art: String, val place: String = "", val busy: Int = 0, val kind: String = "any", val say: List<String> = emptyList(), val note: List<String> = emptyList(), val story: List<String> = emptyList(), val post: List<String> = emptyList(), val ask: List<String> = emptyList(), val back: List<String> = emptyList())
@Serializable data class HerChain(val id: String, val q: String, val a: List<List<String>> = emptyList())
@Serializable data class HerInvite(val id: String, val name: String, val act: String, val icon: String, val place: String, val min: Int, val ask: String, val yes: String, val no: String, val go: String, val done: String, val story: String)
@Serializable data class CallLine(val t: String, val q: Int = 0, val r: List<List<String>> = emptyList())
@Serializable data class HerCall(val id: String, val name: String, val sub: String, val icon: String, val art: String, val who: String = "any", val lines: List<CallLine> = emptyList())
@Serializable data class Fan(val id: String, val name: String, val color: String = "#CFC1F7", val icon: String = "leaf", val tone: String = "")
@Serializable
data class LifePack(
    val acts: List<HerAct> = emptyList(), val talk: Map<String, List<String>> = emptyMap(), val chains: List<HerChain> = emptyList(), val invites: List<HerInvite> = emptyList(), val calls: List<HerCall> = emptyList(),
    val fans: List<Fan> = emptyList(), val folk: List<List<String>> = emptyList(), val comments: Map<String, List<String>> = emptyMap(), val her: List<String> = emptyList(), val subs: List<String> = emptyList(), val shares: List<List<String>> = emptyList(), val duet: List<List<String>> = emptyList(),
) { val byId: Map<String, HerAct> by lazy { acts.associateBy { it.id } } }

/** 一段時間：從幾分到幾分，她在做什麼 */
data class Span(val from: Int, val to: Int, val act: String)
/** 一個動靜：第幾分鐘、哪一種（note、story、post、dm、hello、chain、invite、call）、當時在做什麼 */
data class Beat(val min: Int, val kind: String, val act: String, val pick: Int, val slot: String = "")

/**
 * 霖蘅的一天。每一天都先排好（同一天怎麼算都一樣），所以就算你三天沒打開，她還是照自己的步調過。
 * 平日有課、週末比較散，下雨就不去湖邊。
 */
object LifePlan {
    private const val HOME = "read,music,tidy,sewing,press,paint,practice,game"
    private val WEEK = mapOf(
        1 to "brew,wake|birds,walk|market|cook|nap,clouds,read|green|$HOME|cook|letter,flute|bath|lantern,nightread",
        2 to "brew,wake|birds|class|cook|class|library|walk,shop|cook|notes,music|bath|nightread,tarotx",
        3 to "brew,wake|green,birds|library|cook|king|walk,photo|$HOME|cook|letter|bath|nightread,crystal",
        4 to "brew,wake|birds|class|cook|class|green|$HOME|cook|flute,music|bath|nightread",
        5 to "brew,wake|walk,birds|market,shop|cook|nap,read|paint,practice|baking,tidy|cook|music,game|bath|lantern,nightread",
        6 to "wake|brew|birds,photo,boat|cook|shop,market,photo|clouds,boat,walk|baking,paint|cook|game,music,tarotx|bath|nightread",
        7 to "wake|brew|walk,boat,green|cook|nap,clouds|paint,press,$HOME|baking,letter|cook|notes,flute|bath|crystal,nightread",
    )
    /** 每一段大概幾點開始（分鐘） */
    private val START = intArrayOf(400, 455, 545, 690, 780, 890, 980, 1080, 1160, 1255, 1305)
    private const val SLEEP = 1425
    private val OUTSIDE = setOf("birds", "walk", "boat", "clouds", "photo", "nap", "flute")

    fun day(d: LocalDate, wet: Boolean = false, off: Boolean = false): List<Span> {
        val rnd = Random(d.toEpochDay() * 7919 + 17)
        val dow = if (off && d.dayOfWeek.value < 6) 6 else d.dayOfWeek.value
        val blocks = WEEK.getValue(dow).split('|')
        val used = HashSet<String>()
        val late = if (dow >= 6) 35 else 0
        val t = IntArray(START.size) { i -> START[i] + (if (i < 3) late else 0) + rnd.nextInt(-14, 15) }
        val bed = SLEEP + rnd.nextInt(-20, 6)
        val out = ArrayList<Span>()
        out += Span(0, t[0], "sleeping")
        blocks.forEachIndexed { i, b ->
            var c = b.split(','); val end = if (i + 1 < t.size) t[i + 1] else bed
            if (i == 0) {
                // 早上第一段：先醒，再燒水
                if (c.size == 1) { out += Span(t[0], end, "wake"); return@forEachIndexed }
                val mid = (t[0] + 25 + rnd.nextInt(12)).coerceAtMost(end - 6)
                out += Span(t[0], mid, "wake"); out += Span(mid, end, "brew"); used += "brew"; return@forEachIndexed
            }
            if (wet) { val dry = c.filter { it !in OUTSIDE }; c = dry.ifEmpty { if ("rainy" !in used) listOf("rainy", "music", "read") else HOME.split(',') } }
            val fresh = c.filter { it !in used || it == "cook" || it == "class" }.ifEmpty { c }
            val a = fresh[rnd.nextInt(fresh.size)]; used += a
            out += Span(t[i], end, a)
        }
        out += Span(bed, 1440, "sleeping")
        return out
    }

    fun at(spans: List<Span>, min: Int): Span = spans.first { min in it.from until it.to }

    /** 這一天會發生的動靜，照時間排好。 */
    fun beats(d: LocalDate, spans: List<Span>, pack: LifePack, wet: Boolean = false): List<Beat> {
        val r = Random(d.toEpochDay() * 104_729 + 5)
        val out = ArrayList<Beat>(); var posts = 0; var stories = 0; var dms = 0
        fun p(x: Double) = r.nextDouble() < x
        spans.forEach { s ->
            val a = pack.byId[s.act] ?: return@forEach
            val len = s.to - s.from
            fun m(f: Double) = (s.from + len * f).toInt().coerceIn(s.from + 1, s.to - 1)
            val n = r.nextInt(1000)
            if (a.note.isNotEmpty() && p(if (a.id == "sleeping") 1.0 else 0.42)) out += Beat(m(0.05), "note", a.id, n)
            if (a.id == "sleeping") return@forEach
            if (a.story.isNotEmpty() && stories < 5 && p(0.55)) { out += Beat(m(0.3 + r.nextDouble() * 0.2), "story", a.id, n); stories++ }
            if (a.post.isNotEmpty() && posts < 2 && p(0.3)) { out += Beat(m(0.7), "post", a.id, n); posts++ }
            if (a.ask.isNotEmpty() && dms < 2 && a.busy < 2 && p(0.2)) { out += Beat(m(0.55), "dm", a.id, n); dms++ }
        }
        fun near(min: Int, spread: Int) = min + r.nextInt(-spread, spread + 1)
        val up = spans[0].to
        if (p(0.6)) out += Beat(up + 12 + r.nextInt(25), "hello", "wake", r.nextInt(1000), "morning")
        if (wet && p(0.8)) out += Beat(near(660, 90), "hello", "rainy", r.nextInt(1000), "rain")
        else when (r.nextInt(4)) { 0 -> out += Beat(near(745, 20), "hello", "cook", r.nextInt(1000), "noon"); 1 -> out += Beat(near(930, 40), "hello", "brew", r.nextInt(1000), "afternoon"); 2 -> out += Beat(near(1130, 30), "hello", "cook", r.nextInt(1000), "evening"); else -> Unit }
        if (p(0.5)) out += Beat(near(1345, 30), "hello", "nightread", r.nextInt(1000), "night")
        if (p(0.6)) out += Beat(near(1185, 45), "chain", "brew", r.nextInt(1000))
        val e = d.toEpochDay()
        if (e % 2 == 0L && p(0.65)) out += Beat(if (d.dayOfWeek.value >= 6) near(620, 40) else near(1020, 50), "invite", "brew", r.nextInt(1000))
        if (e % 3 == 1L && p(0.7)) out += Beat(near(1215, 40), "call", "music", r.nextInt(1000))
        return out.sortedBy { it.min }
    }
}

/** 追蹤的人：全部是算出來的。只看貼文，不看你有沒有上線，所以永遠不會因為休息而變少。 */
object FanSim {
    data class Said(val fan: Fan, val text: String, val min: Int, val reply: String = "", /** 另一個人接的話 */ val by: Fan? = null, val byText: String = "")
    private fun seed(id: String) = Random(id.hashCode().toLong() * 31 + 7)

    /** 一則貼文現在有幾片葉子：一開始衝得快，之後慢慢平 */
    fun likes(id: String, followers: Int, minutes: Long, mine: Boolean): Int {
        if (minutes <= 0) return 0
        val r = seed(id); val share = 0.05 + r.nextDouble() * 0.11
        val top = followers * share * (if (mine) 1.05 else 1.0)
        return (top * (1 - exp(-minutes / (150.0 + r.nextInt(240)))) + (if (minutes > 4) 1 + r.nextInt(3) else 0)).toInt()
    }

    /** 底下的留言：熟面孔先到，路人慢慢來；霖蘅偶爾會回。 */
    fun comments(id: String, kind: String, minutes: Long, pack: LifePack, mine: Boolean, cp: Boolean): List<Said> {
        if (pack.fans.isEmpty()) return emptyList()
        val r = seed("c$id")
        val soft = kind == "low"
        val own = if (mine && !soft) pack.comments["mine"].orEmpty() else pack.comments[kind].orEmpty()
        val any = if (soft) emptyList() else pack.comments["any"].orEmpty()
        val love = if (cp && !soft) pack.comments["cp"].orEmpty() else emptyList()
        val lines = LinkedHashSet<String>()
        val n = if (soft) 3 + r.nextInt(3) else 4 + r.nextInt(8)
        repeat(n * 3) { if (lines.size < n) { val k = r.nextInt(10); val src = if (k < 5 && own.isNotEmpty()) own else if (k < 8 && love.isNotEmpty()) love else any.ifEmpty { own }; if (src.isNotEmpty()) lines += src[r.nextInt(src.size)] } }
        val who = (pack.fans.shuffled(r).take(5) + pack.folk.shuffled(r).map { Fan(it[0], it[1], COLORS[Math.floorMod(it[0].hashCode(), COLORS.size)], "") }).toMutableList()
        var t = 1
        // 每個人有自己的口氣：愛開玩笑的、安靜的、會畫畫的、養貓的
        val tone = lines.mapIndexed { i, s -> val o = who.getOrNull(i)?.tone.orEmpty().let { pack.comments["t:$it"] }.orEmpty(); if (!soft && o.isNotEmpty() && r.nextInt(5) < 2) o[r.nextInt(o.size)] else s }.toMutableList()
        // 三則裡大概有一則，會有兩個人聊起來
        val talk = if (soft || pack.duet.isEmpty() || r.nextInt(3) != 0 || tone.size < 4) null else (1 + r.nextInt(tone.size - 2)) to pack.duet[r.nextInt(pack.duet.size)]
        talk?.let { tone[it.first] = it.second[0] }
        return tone.mapIndexedNotNull { i, s ->
            t += 1 + r.nextInt(3 + i * 14)
            val rep = if (!mine && r.nextInt(5) == 0 && pack.her.isNotEmpty()) pack.her[r.nextInt(pack.her.size)] else ""
            if (t > minutes || i >= who.size) null else if (talk != null && talk.first == i && t + 6 < minutes) Said(who[i], s, t, by = who.getOrNull(lines.size + 1) ?: who[0], byText = talk.second.getOrElse(1) { "" }) else Said(who[i], s, t, if (t + 9 < minutes) rep else "")
        }
    }
    /** 限時動態有多少人看過：前三個小時最多，滿一天就停 */
    fun views(id: String, followers: Int, minutes: Long, close: Boolean): Int { if (minutes <= 0) return 0; if (close) return 1; val r = seed("v$id"); return (followers * (0.2 + r.nextDouble() * 0.16) * (1 - exp(-minutes.coerceAtMost(1440) / 210.0))).toInt() }
    /** 看過的人（列得出名字的），和有沒有按葉子 */
    fun viewers(id: String, minutes: Long, pack: LifePack): List<Pair<Fan, Boolean>> { val r = seed("w$id"); val all = pack.fans.shuffled(r).map { it to (r.nextInt(3) > 0) } + pack.folk.shuffled(r).map { Fan(it[0], it[1], COLORS[Math.floorMod(it[0].hashCode(), COLORS.size)], "") to (r.nextInt(4) == 0) }; return all.take((minutes / 3).toInt().coerceIn(0, all.size)) }
    /** 投票：看過的人裡大概四成會投，回傳每個選項的百分比 */
    fun votes(id: String, options: Int): List<Int> { val r = seed("p$id"); val w = List(options.coerceAtLeast(1)) { 1.0 + r.nextDouble() * 3 }; val o = w.map { (it * 100 / w.sum()).toInt() }.toMutableList(); o[0] += 100 - o.sum(); return o }
    private val ASKS = listOf("你最近在畫什麼？", "你們是怎麼認識的？", "今天吃了什麼？", "可以看桌面嗎！", "最喜歡的季節是？", "你的筆刷是哪一支？", "你們誰比較會賴床？", "推薦一首歌", "有沒有一直沒畫完的圖？", "你的角色有新故事嗎？", "累的時候會做什麼？", "可以教我怎麼配色嗎？", "最近一次大笑是為什麼？", "下雨天適合做什麼？", "你最喜歡霖蘅的哪一點？", "養貓還是養狗？", "想去哪裡旅行？", "睡前會聊什麼？")
    /** 問答貼紙：粉絲慢慢丟進來的問題 */
    fun asks(id: String, minutes: Long, pack: LifePack): List<Pair<Fan, String>> { val r = seed("q$id"); val who = pack.fans.shuffled(r) + pack.folk.shuffled(r).map { Fan(it[0], it[1], COLORS[Math.floorMod(it[0].hashCode(), COLORS.size)], "") }; return ASKS.shuffled(r).take(7).mapIndexedNotNull { i, q -> if (minutes < 4 + i * i * 9 || i >= who.size) null else who[i] to q } }
    private val COLORS = listOf("#F9A7BC", "#8FD8E8", "#8FD19E", "#CFC1F7", "#FFD77F", "#F7A48B", "#A9DCEB")

    /** 過了一天，多了或少了幾個人。大多是多，偶爾有人整理名單，少幾個。 */
    fun drift(day: LocalDate, followers: Int, posts: Int, who: String): Int {
        val r = Random(day.toEpochDay() * 31 + who.hashCode())
        val base = 2 + r.nextInt(9) + (followers * 0.0012).toInt()
        val gain = posts.coerceAtMost(4) * (6 + r.nextInt(18))
        val lost = if (r.nextInt(5) == 0) 3 + r.nextInt(12) else r.nextInt(4)
        return base + gain - lost
    }
    /** 逢這些數字，熟面孔會來恭喜 */
    val MARKS = listOf(1000, 1500, 2000, 2500, 3000, 4000, 5000, 7500, 10_000, 15_000, 20_000, 30_000, 50_000, 100_000)
    fun crossed(a: Int, b: Int): Int? = MARKS.lastOrNull { a < it && b >= it }
    fun short(n: Int): String = if (n >= 10_000) "%.1f 萬".format(java.util.Locale.US, n / 10_000.0) else "%,d".format(java.util.Locale.US, n)
}

/** 你說了什麼 → 她怎麼回。全部照規則挑，不連網。 */
object HerMind {
    class Answer(val lines: List<String>, val react: String = "", val invite: HerInvite? = null, val kind: String = "", /** 回完之後接著問的下一題 */ val next: HerChain? = null, /** 接在後面的卡片 */ val cards: List<String> = emptyList())
    private val WHAT = Regex("在(幹嘛|幹麻|做什麼|做啥|哪|忙什麼|忙嗎)|(幹嘛|做什麼)呢|妳在哪|你在哪|有空嗎|今天做了什麼")
    private val WANT = Regex("一起|要不要|想不想|陪我|來嗎|去嗎|好不好|出去|約")
    private val KEYS = mapOf("lake" to "湖|看鳥|賞鳥", "tea" to "喝茶|下午茶|泡茶", "draw" to "畫畫|畫圖", "walk" to "散步|走走|出門", "movie" to "電影|追劇|看劇", "library" to "圖書館", "cook" to "煮飯|煮|晚餐|吃飯", "stars" to "星星|星空|看夜景", "night" to "睡前|陪睡|睡不著", "bake" to "烤|蛋糕", "photo" to "拍照", "market" to "市場|買菜", "rain" to "聽雨", "trpg" to "跑團|開團|骰", "tarot" to "塔羅|抽牌|占卜", "study" to "念書|讀書|唸書|背單字|英文").mapValues { Regex(it.value) }

    fun wantsInvite(t: String, pack: LifePack): HerInvite? = TeaEn.invite(t)?.let { k -> pack.invites.firstOrNull { it.id == k } } ?: if (!WANT.containsMatchIn(t)) null else KEYS.entries.firstOrNull { it.value.containsMatchIn(t) }?.let { k -> pack.invites.firstOrNull { it.id == k.key } }
    fun asksNow(t: String): Boolean = WHAT.containsMatchIn(t) || TeaEn.asksNow(t)

    /** 上一句是她問的二選一（或三選一）：看你打的字比較像哪一個 */
    fun chain(id: String, t: String, pack: LifePack): List<String>? {
        val c = pack.chains.firstOrNull { it.id == id } ?: return null
        val s = t.trim()
        c.a.firstOrNull { it[0] == s }?.let { return it }
        return c.a.firstOrNull { a -> val k = a[0]; k in s || s.length >= 2 && s in k || k.windowed(2).count { it in s } >= maxOf(1, k.length / 3) } ?: c.a.firstOrNull { TeaEn.picks(it[0], s) }
    }

    /** 一長句拆成兩段傳，比較像真的在打字 */
    fun split(t: String, r: Random): List<String> {
        if (app.everley.lifaos.ui.i18n.Lang.en) return listOf(t)
        val cut = t.indexOf('。')
        if (cut in 3 until t.length - 4 && t.length > 14 && r.nextInt(100) < 55) return listOf(t.substring(0, cut), t.substring(cut + 1).trim()).map { it.removeSuffix("。").ifBlank { "…" } }
        return listOf(t)
    }
    /** 打這句話要多久（毫秒） */
    fun typing(t: String, r: Random): Long = (500L + t.length * (70L + r.nextInt(45))).coerceIn(900L, 6500L)
    fun react(t: String, r: Random): String = if (r.nextInt(100) >= 24) "" else if (Regex("謝|愛|喜歡|想你|抱|thank|love|miss you|hug", RegexOption.IGNORE_CASE).containsMatchIn(t)) "heart" else if (Regex("哈|笑|XD|好笑|www|haha|lol|funny", RegexOption.IGNORE_CASE).containsMatchIn(t)) "smile" else if (Regex("完成|做完|好了|畫完|成功|finished|did it|\\bdone\\b", RegexOption.IGNORE_CASE).containsMatchIn(t)) "star" else "leaf"
}
