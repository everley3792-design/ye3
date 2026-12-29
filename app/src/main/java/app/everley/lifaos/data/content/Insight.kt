// File: app/src/main/java/app/everley/lifaos/data/content/Insight.kt
package app.everley.lifaos.data.content

import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.sqrt

/** 看得出來的一件事屬於哪一面 */
enum class Side1(val label: String, val icon: String, val color: String) {
    MIND("情緒與精神", "heart", "#5FBF8F"), BODY("身體", "soap", "#4FCBD0"), STUDY("學習", "feather", "#5EB9E8"), PEOPLE("人際與出門", "chat", "#F2A3BE"), LIFE("生活與金錢", "wallet", "#E3B52E"), MAKE("創作與工作", "palette", "#F08FA8"), SPIRIT("陪伴與神秘學", "cards", "#8E7BEF")
}

/** 一天的樣子。沒有記的就是 null，不會當成 0。 */
class DayLook(
    val day: LocalDate, val sleep: Double? = null, val sleepQ: Int? = null, val mood: String = "", val energy: String = "", val spent: Double = 0.0, val events: Int = 0, val ache: Boolean = false, val meds: Int = 0, val medsPlan: Int = 0,
    /** 這天做過的事：種類代號 → 次數、分鐘 */
    val did: Map<String, Int> = emptyMap(), val minutes: Map<String, Double> = emptyMap(), val words: Int = 0, val missed: Int = 0,
) {
    /** 有沒有留下任何紀錄；整天空白的日子不拿來比 */
    val seen: Boolean get() = sleep != null || mood.isNotBlank() || energy.isNotBlank() || did.isNotEmpty() || words > 0 || ache || spent > 0 || meds > 0
    fun has(k: String) = (did[k] ?: 0) > 0
}

/** 一句看得出來的話。[days] 是根據哪幾天，點開就能看。 */
class Finding(val id: String, val side: Side1, val text: String, val days: List<LocalDate>, val weight: Double, val tip: String = "", val route: String = "", val soft: Boolean = false)

/**
 * 智能分析：只用手機裡自己的紀錄，用數數和比較找出一起出現的事。
 * 不到十天的資料不下結論；兩邊各要有四天以上；只說「一起出現」，不說「因為」。沒有分數、沒有排名。
 */
object Insight {
    const val NEED = 10
    private const val EACH = 4

    /** 種類代號 → 句子裡怎麼說、沒做的時候怎麼說 */
    val ACT = linkedMapOf(
        "ART" to "畫畫", "READ" to "讀書", "TULPA" to "跟霖蘅相處", "OUT" to "出門", "PET" to "照顧毛孩", "WORD" to "練英文", "TAROT" to "抽牌", "SPELL" to "做小魔法", "TRPG" to "跑團", "GARDEN" to "顧花園", "HOME" to "整理家裡",
        "NOTE" to "寫筆記", "JOB" to "接案工作", "PEOPLE" to "見人或回訊息", "OC" to "寫 OC", "FOCUS" to "用計時器", "MAGIC" to "做顯化練習", "CARE" to "好好照顧身體", "CLASS" to "上課", "STUDIO" to "工作室開工",
    )
    private fun md(d: LocalDate) = "${d.monthValue}/${d.dayOfMonth}"

    /** 兩組比例差得夠不夠明顯：差兩成五以上，而且不太像剛好碰巧。一次比很多件事，門檻要高一點，不然隨便都會「看出」什麼。 */
    private fun clear(a: Int, n: Int, b: Int, m: Int): Double {
        if (n < EACH || m < EACH) return 0.0
        val p1 = a.toDouble() / n; val p2 = b.toDouble() / m; val d = p1 - p2
        val p = (a + b).toDouble() / (n + m); val se = sqrt(p * (1 - p) * (1.0 / n + 1.0 / m)); if (se < 1e-9) return 0.0
        val z = d / se; return if (abs(d) >= 0.25 && abs(z) >= 2.2) z else 0.0
    }

    /** 有這件事的日子，和沒有的日子，比一種結果 */
    private fun pair(l: List<DayLook>, id: String, side: Side1, act: String, no: String, on: (DayLook) -> Boolean, ok: (DayLook) -> Boolean?, good: String, tip: String = "", route: String = "", wantUp: Boolean = true): Finding? {
        val x = l.mapNotNull { d -> ok(d)?.let { d to it } }; if (x.size < NEED) return null
        val (y, n) = x.partition { on(it.first) }; val a = y.count { it.second }; val b = n.count { it.second }
        val z = clear(a, y.size, b, n.size); if (z == 0.0 || (z > 0) != wantUp) return null
        // 前半和後半都要是同一個方向，只在某一週剛好湊在一起的不算
        val mid = x[x.size / 2].first.day
        for (part in x.partition { it.first.day < mid }.toList()) { val (p, q) = part.partition { on(it.first) }; if (p.size < 2 || q.size < 2) return null; if (((p.count { it.second }.toDouble() / p.size) > (q.count { it.second }.toDouble() / q.size)) != (z > 0)) return null }
        return Finding(id, side, "${act}的 ${y.size} 天裡，有 $a 天$good；${no}的 ${n.size} 天裡是 $b 天。", y.map { it.first.day }, abs(z), tip, route)
    }

    fun find(all: List<DayLook>, today: LocalDate, off: Set<Side1> = emptySet()): List<Finding> {
        val l = all.filter { it.seen && it.day <= today }.sortedBy { it.day }; val out = ArrayList<Finding>(); if (l.isEmpty()) return out
        val by = l.associateBy { it.day }
        val calm: (DayLook) -> Boolean? = { d -> d.mood.takeIf { it.isNotBlank() }?.let { it == "平穩" } }
        val low: (DayLook) -> Boolean? = { d -> d.energy.takeIf { it.isNotBlank() }?.let { it == "LOW" } }
        fun next(f: (DayLook) -> Boolean?): (DayLook) -> Boolean? = { d -> by[d.day.plusDays(1)]?.let(f) }

        // 做了什麼的日子，心情比較平穩、電量比較夠
        for ((k, name) in ACT) {
            val side = when (k) { "ART", "JOB", "OC", "STUDIO" -> Side1.MAKE; "WORD", "READ", "CLASS" -> Side1.STUDY; "OUT", "PEOPLE" -> Side1.PEOPLE; "TULPA", "TAROT", "SPELL", "MAGIC" -> Side1.SPIRIT; else -> Side1.MIND }
            pair(l, "calm_$k", side, "有記錄$name", "沒有相關紀錄", { it.has(k) }, calm, "心情是平穩", tip = "想安穩一點的時候，可以先試試$name。")?.let { out += it }
            pair(l, "low_$k", side, "有記錄$name", "沒有相關紀錄", { it.has(k) }, next(low), "隔天電量偏低", tip = "$name 之後，隔天留一點空白。")?.let { out += it }
        }
        // 睡眠
        pair(l, "sleep_calm", Side1.BODY, "睡滿 7 小時", "睡得比較少", { (it.sleep ?: 0.0) >= 7 }, { d -> if (d.sleep == null) null else calm(d) }, "心情是平穩", "睡前流程可以幫你早一點收尾。", "sats")?.let { out += it }
        pair(l, "sleep_low", Side1.BODY, "睡不到 6 小時", "睡得比較多", { (it.sleep ?: 9.0) < 6 }, { d -> if (d.sleep == null) null else low(d) }, "電量偏低", "這種日子只排一件事就好。")?.let { out += it }
        pair(l, "sleep_ache", Side1.BODY, "睡不到 6 小時", "睡得比較多", { (it.sleep ?: 9.0) < 6 }, { d -> if (d.sleep == null) null else d.ache }, "身體不舒服", "", "body")?.let { out += it }
        // 行程排得滿
        pair(l, "busy_low", Side1.LIFE, "排了 3 件以上", "行程比較空", { it.events >= 3 }, next(low), "隔天電量偏低", "滿的那天後面，留一天空的。", "calendar")?.let { out += it }
        // 花費和精神
        pair(l, "surge_spend", Side1.LIFE, "精神特別高", "精神普通", { it.energy == "SURGE" }, { d -> if (d.energy.isBlank()||d.spent<=0) null else d.spent >= 500 }, "記錄支出達 500 元", "這種日子想買的，先放冷靜箱。", "vault")?.let { out += it }

        val end = l.last().day; val week = l.filter { it.day > end.minusDays(7) }; val before = l.filter { it.day <= end.minusDays(7) && it.day > end.minusDays(35) }
        // 這週和前幾週
        val s1 = week.mapNotNull { it.sleep }; val s0 = before.mapNotNull { it.sleep }
        if (s1.size >= 4 && s0.size >= 7 && abs(s1.average() - s0.average()) >= 0.8) { val d = s1.average() - s0.average(); out += Finding("sleep_week", Side1.BODY, "最近 7 天平均睡 %.1f 小時，比前幾週%s %.1f 小時。".format(s1.average(), if (d > 0) "多" else "少", abs(d)), week.filter { it.sleep != null }.map { it.day }, 2.2) }
        val we = l.filter { it.sleep != null && it.day.dayOfWeek.value >= 6 }; val wd = l.filter { it.sleep != null && it.day.dayOfWeek.value < 6 }
        if (we.size >= 4 && wd.size >= 8) { val d = we.map { it.sleep!! }.average() - wd.map { it.sleep!! }.average(); if (abs(d) >= 1) out += Finding("sleep_weekend", Side1.BODY, "週末平均比平日%s睡 %.1f 小時。".format(if (d > 0) "多" else "少", abs(d)), we.map { it.day }, 1.6) }
        val done = ACT.keys.associateWith { k -> l.count { it.has(k) } }.filter { it.value >= 3 }.maxByOrNull { it.value }
        if (done != null && l.size >= NEED) out += Finding("most", Side1.LIFE, "這 ${l.size} 個有紀錄的日子，最常記錄的是${ACT[done.key]}，一共 ${done.value} 天。", l.filter { it.has(done.key) }.map { it.day }, 1.0)
        val sp = l.filter { it.spent > 0 }
        if (sp.size >= NEED) sp.groupBy { it.day.dayOfWeek }.filter { it.value.size >= 4 && sp.size-it.value.size>=4 }.maxByOrNull { e -> e.value.map { it.spent }.average() }?.let { e -> val avg = e.value.map { it.spent }.average(); val all0 = sp.map { it.spent }.average(); if (avg > all0 * 1.6) out += Finding("spend_day", Side1.LIFE, "週${"一二三四五六日"[e.key.value - 1]}花得比較多，平均 ${avg.toInt()} 元，其他日子大約 ${sp.filter { it.day.dayOfWeek != e.key }.map { it.spent }.average().toInt()} 元。", e.value.map { it.day }, 1.4, "", "wallet") }
        // 單字
        val w = l.filter { it.words >= 5 }
        if (w.size >= NEED) {
            val rate = (1 - w.sumOf { it.missed.coerceIn(0,it.words) }.toDouble() / w.sumOf { it.words }).coerceIn(0.0,1.0)
            out += Finding("recall", Side1.STUDY, "最近複習的 ${w.sumOf { it.words }} 張單字卡，記得的有 ${(rate * 100).toInt()}%。" + if (rate < 0.75) "這週新字少一點，會比較輕鬆。" else if (rate > 0.93) "很穩，可以多放幾個新字。" else "剛剛好，照這樣就行。", w.map { it.day }, 1.8, "", "vocab")
            val (slept, tired) = w.filter { it.sleep != null }.partition { it.sleep!! >= 7 }
            if (slept.size >= EACH && tired.size >= EACH) { val a = 1 - slept.sumOf { it.missed }.toDouble() / slept.sumOf { it.words }; val b = 1 - tired.sumOf { it.missed }.toDouble() / tired.sumOf { it.words }; if (a - b > 0.08) out += Finding("recall_sleep", Side1.STUDY, "睡滿 7 小時的日子記得 ${(a * 100).toInt()}%，睡比較少的日子是 ${(b * 100).toInt()}%。", slept.map { it.day }, 2.0, "沒睡好的那天，只複習、不學新的。") }
        }
        return out.filter { it.side !in off }.distinctBy { it.id }.sortedByDescending { it.weight }
    }

    /** 見誰、做什麼，實際花掉的電和你估的差多少。(名字, 估, 實際) */
    fun social(l: List<Triple<String, Int, Int>>): List<Finding> = l.filter { it.first.isNotBlank() }.groupBy { it.first }.filter { it.value.size >= 3 }.mapNotNull { (n, x) ->
        val a = x.map { it.second }.average(); val b = x.map { it.third }.average(); if (abs(a - b) < 0.8) null
        else Finding("social_$n", Side1.PEOPLE, "「$n」你通常估 %.0f 格，實際大約花 %.0f 格。".format(a, b), emptyList(), 1.5 + abs(a - b) / 2, if (b < a) "比想像中不累，可以放心答應。" else "下次多留一點電，或排短一點。", "people")
    }

    /** 溫柔的提醒：不是診斷，只是和你平常不太一樣。null 就是沒有。 */
    fun heed(all: List<DayLook>, today: LocalDate): String? {
        val l = all.filter { it.seen && it.day <= today }; val last = l.filter { it.day > today.minusDays(5) }; val past = l.filter { it.day <= today.minusDays(5) }
        val s = last.mapNotNull { it.sleep }; val s0 = past.mapNotNull { it.sleep }
        val hi = last.count { it.energy == "SURGE" || it.mood in setOf("輕躁", "高張力") }
        if (s.size >= 3 && s.average() < 5.5 && (s0.size < 7 || s0.average() - s.average() > 1.2) && hi >= 2) return "最近幾天睡得比平常少很多，精神卻很高。你可能覺得狀態很好，也可能只是身體在加速。要不要把這幾天的紀錄給醫師看一眼？"
        val two = l.filter { it.day > today.minusDays(14) }; val dn = two.count { it.mood == "鬱期" || it.mood.isBlank() && it.energy == "LOW" }
        if (two.size >= 8 && dn >= two.size * 0.7) return "這兩週低的日子比平常多。不是你不夠努力。可以把這一頁帶去給醫師看，讓別人一起分擔。"
        return null
    }

    /** 今天適合的分量：0 很少、1 普通、2 可以多一點。狀態特別高的時候也有上限，不會越推越多。 */
    fun load(today: DayLook?, energy: String, heed: Boolean): Int = when { energy == "LOW" || today?.mood == "鬱期" -> 0; (today?.sleep ?: 7.0) < 5.0 -> 0; heed -> 1; energy == "SURGE" -> 1; else -> 1 }
    fun newWords(load: Int, recall: Double?): Int = when (load) { 0 -> 3; 1 -> 8; else -> 12 }.let { if (recall != null && recall < 0.75) (it / 2).coerceAtLeast(2) else it }
    fun reviews(load: Int): Int = when (load) { 0 -> 15; else -> 25 }
}
