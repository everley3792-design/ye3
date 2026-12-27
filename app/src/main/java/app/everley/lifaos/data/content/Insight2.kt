// File: app/src/main/java/app/everley/lifaos/data/content/Insight2.kt
package app.everley.lifaos.data.content

import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** 跟平常的你比：一種數字，最近三天和前三十天。 */
class Drift(val key: String, val name: String, val icon: String, val usual: Double, val now: Double, val unit: String, val z: Double, val n: Int) { val up: Boolean get() = now > usual; fun say(v: Double): String = if (unit == "小時") "%.1f 小時".format(v) else if (unit == "元") "%,d 元".format(v.roundToInt()) else "%.1f %s".format(v, unit) }
/** 一個預測：說得出範圍，和根據幾筆 */
class Guess(val title: String, val big: String, val range: String, val base: String, val n: Int, val act: String = "", val label: String = "")

/** 看得更遠：隔幾天的影響、自己的基準線、預測、一週實驗。全部是數數和比較，只在手機裡算。 */
object Insight2 {
    private fun mean(l: List<Double>) = if (l.isEmpty()) 0.0 else l.average()
    private fun sd(l: List<Double>): Double { val m = mean(l); return if (l.size < 2) 0.0 else sqrt(l.sumOf { (it - m) * (it - m) } / (l.size - 1)) }

    /** 做了這件事，影響的是明天還是後天 */
    fun lag(all: List<DayLook>, today: LocalDate): List<Finding> {
        val l = all.filter { it.seen && it.day <= today }; val by = l.associateBy { it.day }; val out = ArrayList<Finding>()
        val marks = listOf<Triple<String, String, (DayLook) -> Boolean?>>(
            Triple("low", "電量偏低") { d -> d.energy.takeIf { it.isNotBlank() }?.let { it == "LOW" } }, Triple("calm", "心情是平穩") { d -> d.mood.takeIf { it.isNotBlank() }?.let { it == "平穩" } }, Triple("sleep", "睡滿 7 小時") { d -> d.sleep?.let { it >= 7 } })
        for ((k, name) in Insight.ACT) for ((mk, mark, f) in marks) {
            fun rate(gap: Long): Triple<Double, Int, List<LocalDate>>? { val a = l.filter { it.has(k) }.mapNotNull { d -> by[d.day.plusDays(gap)]?.let(f)?.let { d.day to it } }; val b = l.filter { !it.has(k) }.mapNotNull { d -> by[d.day.plusDays(gap)]?.let(f) }; if (a.size < 6 || b.size < 6) return null
                val p1 = a.count { it.second }.toDouble() / a.size; val p2 = b.count { it }.toDouble() / b.size; val p = (a.count { it.second } + b.count { it }).toDouble() / (a.size + b.size); val se = sqrt(p * (1 - p) * (1.0 / a.size + 1.0 / b.size)); if (se < 1e-9 || abs(p1 - p2) < 0.28) return null; val z = (p1 - p2) / se; return if (abs(z) < 2.5) null else Triple(z, a.size, a.map { it.first }) }
            val two = rate(2) ?: continue; val one = rate(1); if (one != null && abs(one.first) >= abs(two.first)) continue
            out += Finding("lag2_${k}_$mk", if (mk == "sleep") Side1.BODY else Side1.MIND, "${name}之後，影響比較明顯的是後天：${mark}的日子${if (two.first > 0) "變多" else "變少"}了（看了 ${two.second} 次）。", two.third, abs(two.first), if (mk == "low" && two.first > 0) "後天先留一點空白。" else "")
        }
        return out.sortedByDescending { it.weight }.take(3)
    }

    /** [msgs]：每天在茶話打了幾句 */
    fun drift(all: List<DayLook>, msgs: Map<LocalDate, Int>, today: LocalDate): List<Drift> {
        val near = all.filter { it.day > today.minusDays(4) && it.day < today.plusDays(1) }; val past = all.filter { it.day <= today.minusDays(4) && it.day > today.minusDays(34) }
        fun of(key: String, name: String, icon: String, unit: String, small: Double, f: (DayLook) -> Double?): Drift? { val a = near.mapNotNull(f); val b = past.mapNotNull(f); if (a.size < 2 || b.size < 10) return null; val s = sd(b).coerceAtLeast(small); return Drift(key, name, icon, mean(b), mean(a), unit, (mean(a) - mean(b)) / s, b.size) }
        return listOfNotNull(
            of("sleep", "睡眠", "sleep", "小時", 0.6) { it.sleep }, of("spend", "花費", "wallet", "元", 120.0) { d -> if (d.seen) d.spent else null }, of("msg", "跟霖蘅說的話", "bubble", "句", 4.0) { d -> if (d.seen || (msgs[d.day] ?: 0) > 0) (msgs[d.day] ?: 0).toDouble() else null },
            of("make", "創作和工作", "palette", "次", 0.8) { d -> if (d.seen) listOf("ART", "JOB", "STUDIO", "OC").sumOf { d.did[it] ?: 0 }.toDouble() else null }, of("class", "上課", "school", "節", 0.8) { d -> if (d.seen) (d.did["CLASS"] ?: 0).toDouble() else null },
        ).filter { it.usual > 0.05 || it.now > 0.05 }
    }
    /** 好幾樣一起變的時候，早一點說。不是診斷。 */
    fun shift(l: List<Drift>): String? {
        val by = l.associateBy { it.key }; val less = (by["sleep"]?.z ?: 0.0) <= -1.5; val more = listOf("spend", "msg", "make").count { (by[it]?.z ?: 0.0) >= 1.5 }; val quiet = listOf("msg", "make", "class").count { (by[it]?.z ?: 0.0) <= -1.3 }
        return if (less && more >= 1) "這三天睡得比你平常少，" + listOf("spend" to "花費", "msg" to "說的話", "make" to "做的事").filter { (by[it.first]?.z ?: 0.0) >= 1.5 }.joinToString("和") { it.second } + "卻變多了。今天先把睡覺時間守住，大的決定留到明天早上。睡不著或停不下來的話，早一點聯絡你的醫師。"
        else if ((by["sleep"]?.z ?: 0.0) >= 1.8 && quiet >= 2) "這三天睡得比平常久，做的事和說的話都變少了。不用急著補回來，今天一件就好。如果一直這樣，把這一頁帶去給醫師看。" else null
    }

    /** 明天大概的電量：找跟今天最像的那幾天，看它們的隔天 */
    fun battery(all: List<DayLook>, today: LocalDate, events: Int): Guess? {
        val l = all.filter { it.energy.isNotBlank() && it.day <= today }; val by = l.associateBy { it.day }; val now = l.lastOrNull { it.day >= today.minusDays(1) } ?: return null
        fun e(s: String) = when (s) { "LOW" -> 0.0; "SURGE" -> 2.0; else -> 1.0 }
        val pairs = l.filter { it.day < now.day }.mapNotNull { d -> by[d.day.plusDays(1)]?.let { n -> Triple(d, n, abs(e(d.energy) - e(now.energy)) * 1.2 + abs((d.sleep ?: 7.0) - (now.sleep ?: 7.0)) * 0.6 + abs(n.events - events) * 0.25 + (if ((d.day.dayOfWeek.value >= 6) != (now.day.dayOfWeek.value >= 6)) 0.4 else 0.0)) } }
        if (pairs.size < 12) return null; val near = pairs.sortedBy { it.third }.take(maxOf(7, pairs.size / 4)); val low = near.count { it.second.energy == "LOW" }.toDouble() / near.size; val pc = (low * 100).roundToInt(); val pm = (100 * 1.0 * sqrt((low * (1 - low)).coerceAtLeast(0.04) / near.size)).roundToInt()
        return Guess("明天的電量", when { low >= 0.55 -> "可能偏低"; low <= 0.2 -> "大概不錯"; else -> "跟平常差不多" }, "偏低的機會約 ${(pc - pm).coerceAtLeast(0)}–${(pc + pm).coerceAtMost(100)}%", "跟今天最像的 ${near.size} 天，隔天的樣子", near.size, if (low >= 0.5) "light" else "", if (low >= 0.5) "明天少一節課" else "")
    }
    /** 這一隻大概賣多少：同一種、賣掉的那些 */
    fun price(sold: List<Double>, name: String, now: Double): Guess? { val l = sold.filter { it > 0 }.sorted(); if (l.size < 4) return null; fun q(p: Double): Double { return l[((l.size - 1) * p).roundToInt()] }; val m = q(0.5); return Guess("「$name」大概賣多少", "NT$%,d".format(m.roundToInt()), "多半落在 NT$%,d–%,d".format(q(0.25).roundToInt(), q(0.75).roundToInt()), "同一種賣掉的 ${l.size} 隻", l.size, if (now > 0 && now < q(0.25)) "price:${m.roundToInt()}" else "", "定價改成這個") }
    /** 這週的工作做不做得完 */
    fun week(needH: Double, dayH: List<Double>, leftDays: Int): Guess? { val l = dayH.filter { it > 0.4 }; if (needH <= 0 || l.size < 4) return null; val m = mean(l); val s = sd(l); val can = m * leftDays; val lo = ((m - s).coerceAtLeast(0.3) * leftDays); return Guess("手上的案子這週做不做得完", if (lo >= needH) "做得完" else if (can >= needH) "剛好，有點緊" else "排不下", "還要約 %.0f 小時，這週大概能做 %.0f–%.0f 小時".format(needH, lo, (m + s) * leftDays), "你最近 ${l.size} 個工作天的時數", l.size, if (can < needH) "due" else "", "看哪一件能往後") }

    // ───────────── 一週實驗 ─────────────
    class Trial(val key: String, val name: String, val icon: String, /** 看得到有沒有做：事件代號 */ val act: String)
    val TRIALS = listOf(Trial("walk", "早上走一段路", "leaf", "OUT"), Trial("bed", "十一點半前熄燈", "moon", "SLEEP"), Trial("draw", "每天畫十五分鐘", "palette", "ART"), Trial("bun", "早上先照顧兔子", "rabbit", "PET"), Trial("word", "每天翻單字", "feather", "WORD"), Trial("read", "睡前看書不看手機", "book", "READ"), Trial("quiet", "晚上不看社群數字", "bell", ""))
    /** 七天之後：這七天和前十四天比。做不到四天就不下結論。 */
    fun trial(all: List<DayLook>, from: LocalDate, did: Set<LocalDate>): List<String> {
        val on = all.filter { it.day >= from && it.day < from.plusDays(7) }; val before = all.filter { it.day < from && it.day >= from.minusDays(14) && it.seen }; val out = ArrayList<String>(); if (did.size < 4) return listOf("做了 ${did.size} 天，太少了，還看不出來。想的話再試一輪，不想也沒關係。")
        val a = on.mapNotNull { it.sleep }; val b = before.mapNotNull { it.sleep }; if (a.size >= 4 && b.size >= 5) { val d = a.average() - b.average(); out += if (abs(d) < 0.4) "睡眠差不多（平均 %.1f 小時）".format(a.average()) else "睡眠%s了 %.1f 小時，平均 %.1f 小時".format(if (d > 0) "多" else "少", abs(d), a.average()) }
        fun r(l: List<DayLook>, f: (DayLook) -> Boolean?): List<Boolean> { return l.mapNotNull(f) }; val c1 = r(on) { d -> d.mood.takeIf { it.isNotBlank() }?.let { it == "平穩" } }; val c0 = r(before) { d -> d.mood.takeIf { it.isNotBlank() }?.let { it == "平穩" } }
        if (c1.size >= 4 && c0.size >= 5) out += "平穩的日子：這週 ${c1.count { it }}/${c1.size}，之前 ${c0.count { it }}/${c0.size}"; val e1 = r(on) { d -> d.energy.takeIf { it.isNotBlank() }?.let { it == "LOW" } }; val e0 = r(before) { d -> d.energy.takeIf { it.isNotBlank() }?.let { it == "LOW" } }
        if (e1.size >= 4 && e0.size >= 5) out += "電量偏低的日子：這週 ${e1.count { it }}/${e1.size}，之前 ${e0.count { it }}/${e0.size}"
        return out.ifEmpty { listOf("這週的紀錄不夠比較，不過你做了 ${did.size} 天。喜歡就留著。") }
    }
    fun sure(w: Double): String = if (w >= 3.3) "很明顯" else if (w >= 2.6) "滿明顯" else "有一點"
}
