// File: app/src/main/java/app/everley/lifaos/data/content/DiceExpr.kt
package app.everley.lifaos.data.content

/** 一組同樣的骰子：4d6 取高 3、爆骰（!）、2d20 取低 1…… */
data class DiceTerm(val count: Int, val sides: Int, val sign: Int = 1, val keep: Int = 0, val boom: Boolean = false) {
    val text: String get() = "${count}d${if (sides == 100) "%" else "$sides"}" + (if (boom) "!" else "") + (if (keep > 0) "kh$keep" else if (keep < 0) "kl${-keep}" else "")
}
data class Rolled(val value: Int, val used: Boolean, val boom: Boolean = false)
data class RollOut(val expr: String, val terms: List<Pair<DiceTerm, List<Rolled>>>, val mod: Int, val total: Int, val target: Int?, val under: Boolean) {
    val ok: Boolean? get() = target?.let { if (under) total <= it else total >= it }
    /** 只丟一顆二十面（或取高取低）的時候，20 和 1 特別說一聲 */
    val nat: Int? get() = terms.singleOrNull()?.takeIf { it.first.sides == 20 }?.second?.singleOrNull { it.used }?.value?.takeIf { it == 20 || it == 1 }
    fun detail(): String = terms.joinToString(" ") { (t, l) -> (if (t.sign < 0) "− " else "") + "[" + l.joinToString("、") { (if (it.used) "${it.value}" else "(${it.value})") + if (it.boom) "✦" else "" } + "]" } + (if (mod > 0) " + $mod" else if (mod < 0) " − ${-mod}" else "")
}

/**
 * 看得懂的寫法：2d6+3、d20 優勢、4d6kh3、3d6!、d%、1d20+5>=15、d100<=45。
 * 中文也可以：「優勢」「劣勢」「取高」「取低」「爆」。
 */
class DiceExpr(val terms: List<DiceTerm>, val mod: Int, val target: Int?, val under: Boolean, val text: String) {
    val count: Int get() = terms.sumOf { it.count }

    /** pick：把每一顆真的骰子的點數給我（物理引擎或亂數）。爆骰的加骰也會來要。 */
    fun eval(pick: (DiceTerm) -> Int): RollOut {
        var sum = mod
        val out = terms.map { t ->
            val l = ArrayList<Rolled>()
            repeat(t.count) { var v = pick(t); l += Rolled(v, true); var n = 0; while (t.boom && v == t.sides && n++ < 10) { v = pick(t); l += Rolled(v, true, true) } }
            val kept = if (t.keep == 0) l.indices.toSet() else l.indices.sortedByDescending { l[it].value * (if (t.keep > 0) 1 else -1) }.take(kotlin.math.abs(t.keep)).toSet()
            val r = l.mapIndexed { i, x -> x.copy(used = i in kept) }; sum += t.sign * r.filter { it.used }.sumOf { it.value }; t to r
        }
        return RollOut(text, out, mod, sum, target, under)
    }

    companion object {
        private val TERM = Regex("([+-]?)(\\d{0,3})d(\\d{1,4}|%)(!)?(?:(kh|kl)(\\d{0,2}))?|([+-]?)(\\d{1,5})")
        fun parse(raw: String): DiceExpr? {
            var s = raw.trim().lowercase().replace('＋', '+').replace('－', '-').replace("−", "-").replace("優勢", "adv").replace("劣勢", "dis").replace("取高", "kh").replace("取低", "kl").replace("爆", "!").replace(" ", "")
            var goal: Int? = null; var under = false
            Regex("(>=|≥|>|<=|≤|<|dc|難度)(\\d{1,5})$").find(s)?.let { m -> val n = m.groupValues[2].toInt(); when (m.groupValues[1]) { "<=", "≤" -> { goal = n; under = true }; "<" -> { goal = n - 1; under = true }; ">" -> goal = n + 1; else -> goal = n }; s = s.removeRange(m.range) }
            val adv = if ("adv" in s) 1 else if ("dis" in s) -1 else 0; s = s.replace("adv", "").replace("dis", "")
            if (adv != 0 && 'd' !in s) s = "d20$s"
            if (s.isEmpty()) return null
            val terms = ArrayList<DiceTerm>(); var mod = 0; var at = 0
            for (m in TERM.findAll(s)) {
                if (m.range.first != at) return null
                at = m.range.last + 1; val g = m.groupValues
                if (g[3].isNotEmpty()) {
                    val n = g[2].ifEmpty { "1" }.toInt(); val f = if (g[3] == "%") 100 else g[3].toInt(); if (n !in 1..100 || f !in 2..1000) return null
                    val k = if (g[5].isEmpty()) 0 else (g[6].ifEmpty { "1" }.toInt().coerceIn(1, n)) * (if (g[5] == "kh") 1 else -1)
                    terms += DiceTerm(n, f, if (g[1] == "-") -1 else 1, k, g[4] == "!" && f > 1)
                } else mod += g[8].toInt() * (if (g[7] == "-") -1 else 1)
            }
            if (at != s.length || terms.isEmpty() || terms.sumOf { it.count } > 100) return null
            if (adv != 0) { val i = terms.indexOfFirst { it.sides == 20 && it.count == 1 }; if (i >= 0) terms[i] = terms[i].copy(count = 2, keep = adv) }
            val text = terms.withIndex().joinToString("") { (i, t) -> (if (t.sign < 0) "-" else if (i > 0) "+" else "") + t.text } + (if (mod > 0) "+$mod" else if (mod < 0) "$mod" else "") + (goal?.let { (if (under) "≤" else "≥") + it } ?: "")
            return DiceExpr(terms, mod, goal, under, text)
        }
    }
}
