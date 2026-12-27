// File: app/src/main/java/app/everley/lifaos/data/content/Gym.kt
package app.everley.lifaos.data.content

import kotlin.math.abs
import kotlin.random.Random

/** 數學練習場：題目現場出，永遠不會用完，每題都附過程。 */
object Gym {
    class Q(val ask: String, val answer: String, val steps: String, val also: List<String> = emptyList())
    class Kind(val id: String, val zh: String, val en: String, val lesson: Int, val make: (Random, Int) -> Q)

    private fun gcd(a: Int, b: Int): Int = if (b == 0) abs(a) else gcd(b, a % b)
    private fun frac(n: Int, d: Int): String { val g = gcd(n, d).coerceAtLeast(1); val s = if (d < 0) -1 else 1; val a = n / g * s; val b = d / g * s; return if (b == 1) "$a" else "$a/$b" }
    private fun par(n: Int) = if (n < 0) "($n)" else "$n"
    private fun dec(v: Double): String = if (abs(v - Math.round(v)) < 1e-9) "${Math.round(v)}" else "%.4f".format(java.util.Locale.US, v).trimEnd('0').trimEnd('.')
    private fun lin(a: Int, b: Int, v: String = "x"): String = (when (a) { 1 -> v; -1 -> "−$v"; else -> "$a$v" }) + if (b > 0) " + $b" else if (b < 0) " − ${-b}" else ""
    private fun nz(r: Random, k: Int): Int { var x = 0; while (x == 0) x = r.nextInt(-k, k + 1); return x }

    val kinds = listOf(
        Kind("int", "正負數四則", "Integers", 1) { r, lv ->
            val a = nz(r, 6 + lv * 4); val b = nz(r, 6 + lv * 2); val c = nz(r, 5 + lv * 2)
            if (lv == 0) Q("$a + ${par(b)} = ?", "${a + b}", "$a 往${if (b > 0) "右" else "左"}走 ${abs(b)}，到 ${a + b}") else if (lv == 1) Q("$a − ${par(b)} × ${par(c)} = ?", "${a - b * c}", "先乘：$b×${par(c)}＝${b * c}，再 $a−${par(b * c)}＝${a - b * c}") else { val d = nz(r, 5); Q("$a + ${par(b)} × ($c − ${par(d)}) = ?", "${a + b * (c - d)}", "括號：${c - d}；乘：${b * (c - d)}；加：${a + b * (c - d)}") }
        },
        Kind("frac", "分數", "Fractions", 2) { r, lv ->
            val b = r.nextInt(2, 7 + lv); val d = r.nextInt(2, 7 + lv); val a = r.nextInt(1, b + lv + 1); val c = r.nextInt(1, d + lv + 1)
            when (r.nextInt(if (lv == 0) 2 else 4)) { 0 -> Q("$a/$b + $c/$d = ?", frac(a * d + c * b, b * d), "通分成 ${b * d}：${a * d}/${b * d} + ${c * b}/${b * d}，再約分"); 1 -> Q("$a/$b − $c/$d = ?", frac(a * d - c * b, b * d), "通分成 ${b * d}：${a * d}/${b * d} − ${c * b}/${b * d}"); 2 -> Q("$a/$b × $c/$d = ?", frac(a * c, b * d), "上乘上 ${a * c}、下乘下 ${b * d}，再約分"); else -> Q("$a/$b ÷ $c/$d = ?", frac(a * d, b * c), "乘以倒數：$a/$b × $d/$c") }
        },
        Kind("pct", "百分比與價格", "Percentages", 2) { r, lv ->
            val p = r.nextInt(2, 31) * 100
            if (lv == 0) { val k = listOf(5, 10, 20, 25, 50).random(r); Q("$p 元的 $k% 是多少？", dec(p * k / 100.0), "$p × ${k / 100.0}") }
            else if (lv == 1) { val k = listOf(7, 8, 9).random(r); Q("原價 $p 元打 $k 折，多少錢？", dec(p * k / 10.0), "$p × 0.$k") }
            else { val a = listOf(10, 20, 25).random(r); val f = listOf(5, 8, 10).random(r); Q("$p 元先漲 $a%，平台再抽 $f%，實收多少？", dec(p * (100 + a) / 100.0 * (100 - f) / 100.0), "$p × ${(100 + a) / 100.0} × ${(100 - f) / 100.0}") }
        },
        Kind("ratio", "比例與速率", "Ratio and rate", 3) { r, lv ->
            val a = r.nextInt(2, 9); val b = r.nextInt(2, 9); val k = r.nextInt(2, 6 + lv)
            if (lv == 0) Q("$a：$b ＝ ${a * k}：x，x ＝ ?", "${b * k}", "左邊乘了 $k 倍，右邊也乘 $k") else { val h = r.nextInt(2, 9); val w = r.nextInt(6, 20) * 25; Q("畫 $h 小時賺 ${h * w} 元，時薪是？照這樣畫 $k 小時賺多少？（寫總共）", "${w * k}", "時薪 ${h * w}÷$h＝$w，$w×$k＝${w * k}") }
        },
        Kind("exp", "指數律", "Exponents", 4) { r, lv -> val b = listOf(2, 3, 5, 10).random(r); val m = r.nextInt(1, 5); val n = r.nextInt(1, 4); if (lv == 0 || b > 3) Q("$b 的 $m 次方 × $b 的 $n 次方 ＝ $b 的幾次方？", "${m + n}", "底數一樣，指數相加：$m＋$n") else Q("$b 的 ${m + n} 次方 ÷ $b 的 $n 次方 ＝ ?（寫數字）", "${Math.pow(b.toDouble(), m.toDouble()).toInt()}", "指數相減剩 $m 次方") },
        Kind("lin", "一元一次方程式", "Linear equations", 5) { r, lv ->
            val x = nz(r, 9); val a = r.nextInt(2, 8); val b = nz(r, 12)
            if (lv < 2) Q("${lin(a, b)} = ${a * x + b}，x = ?", "$x", "移項：${a}x ＝ ${a * x}，除以 $a") else { val c = r.nextInt(1, a); Q("${lin(a, b)} = ${lin(c, (a - c) * x + b)}，x = ?", "$x", "把 x 移到左邊：${a - c}x ＝ ${(a - c) * x}") }
        },
        Kind("sys", "二元一次聯立", "Simultaneous equations", 6) { r, _ -> val x = nz(r, 7); val y = nz(r, 7); val a = r.nextInt(1, 4); val b = a + r.nextInt(1, 4); Q("${lin(a, 0)} + y = ${a * x + y}；${lin(b, 0)} + y = ${b * x + y}。x = ?", "$x", "下減上：${b - a}x ＝ ${(b - a) * x}，x ＝ $x（y ＝ $y）") },
        Kind("fact", "因式分解", "Factoring", 7) { r, lv ->
            val p = nz(r, 6 + lv); val q = nz(r, 6 + lv); val s = p + q; val m = p * q
            val ex = "x²" + (if (s == 0) "" else (if (s > 0) " + " else " − ") + (if (abs(s) == 1) "" else "${abs(s)}") + "x") + (if (m > 0) " + $m" else " − ${-m}")
            Q("$ex = 0 的兩個解？（小的在前，用逗號隔開）", listOf(-p, -q).sorted().distinct().joinToString(","), "找相乘 $m、相加 $s 的兩數：$p、$q → (${lin(1, p)})(${lin(1, q)})")
        },
        Kind("pyth", "畢氏定理", "Pythagoras", 8) { r, _ -> val t = listOf(Triple(3, 4, 5), Triple(5, 12, 13), Triple(8, 15, 17), Triple(7, 24, 25)).random(r); val k = r.nextInt(1, 4); if (r.nextBoolean()) Q("兩股 ${t.first * k}、${t.second * k}，斜邊？", "${t.third * k}", "${t.first * k}²＋${t.second * k}² 開根號") else Q("斜邊 ${t.third * k}、一股 ${t.first * k}，另一股？", "${t.second * k}", "${t.third * k}²−${t.first * k}² 開根號") },
        Kind("slope", "斜率", "Slope", 10) { r, _ -> val x = r.nextInt(-4, 5); val y = r.nextInt(-5, 6); val dx = r.nextInt(1, 6); val dy = nz(r, 8); Q("過 ($x, $y) 和 (${x + dx}, ${y + dy}) 的斜率？", frac(dy, dx), "上下差 $dy ÷ 左右差 $dx") },
        Kind("vert", "二次函數頂點", "Vertex", 11) { r, _ -> val h = nz(r, 5); val k = r.nextInt(-9, 10); val c = h * h + k; Q("y = x² ${if (h > 0) "− ${2 * h}" else "+ ${-2 * h}"}x ${if (c >= 0) "+ $c" else "− ${-c}"} 的最小值？", "$k", "配方：(x ${if (h > 0) "− $h" else "+ ${-h}"})² ${if (k >= 0) "+ $k" else "− ${-k}"}") },
        Kind("log", "對數", "Logarithms", 12) { r, _ -> val b = listOf(2, 3, 5, 10).random(r); val n = r.nextInt(1, if (b == 2) 8 else 5); Q("log${if (b == 10) "" else " 以 $b 為底"} ${Math.pow(b.toDouble(), n.toDouble()).toInt()} = ?", "$n", "$b 的 $n 次方") },
        Kind("seq", "數列", "Sequences", 13) { r, lv -> val a = nz(r, 9); val d = nz(r, 6); val n = r.nextInt(6, 16); if (lv < 2) Q("等差數列 $a, ${a + d}, ${a + 2 * d}… 第 $n 項？", "${a + (n - 1) * d}", "$a ＋ ${n - 1}×${par(d)}") else Q("等差數列首項 $a、公差 $d，前 $n 項的和？", "${n * (2 * a + (n - 1) * d) / 2}", "末項 ${a + (n - 1) * d}，和 ＝ $n×(首＋末)÷2") },
        Kind("comb", "排列組合", "Counting", 14) { r, _ -> val n = r.nextInt(4, 9); val k = r.nextInt(2, 4); var p = 1; for (i in 0 until k) p *= n - i; val f = if (k == 2) 2 else 6; if (r.nextBoolean()) Q("$n 個人選 $k 個當代表（不分職務），幾種？", "${p / f}", "C($n,$k) ＝ $p ÷ $f") else Q("$n 個人排 $k 個不同的職務，幾種？", "$p", "順序有差：從 $n 開始往下乘 $k 個數") },
        Kind("stat", "平均與中位數", "Mean and median", 15) { r, _ -> val l = List(5) { r.nextInt(1, 20) }; if (r.nextBoolean()) Q("${l.joinToString("、")} 的中位數？", "${l.sorted()[2]}", "排好：${l.sorted().joinToString("、")}，正中間") else Q("${l.joinToString("、")} 的平均？", dec(l.sum() / 5.0), "總和 ${l.sum()} ÷ 5") },
        Kind("mat", "矩陣乘法", "Matrices", 20) { r, _ -> val m = List(4) { r.nextInt(-3, 6) }; val v = List(2) { r.nextInt(-3, 6) }; Q("[${m[0]} ${m[1]}; ${m[2]} ${m[3]}] 乘 [${v[0]}; ${v[1]}]，上面那個數字？", "${m[0] * v[0] + m[1] * v[1]}", "第一列乘：${m[0]}×${par(v[0])}＋${m[1]}×${par(v[1])}") },
    )
    fun kind(id: String): Kind = kinds.firstOrNull { it.id == id } ?: kinds[0]
    /** 寫法不一樣也算對：全形、空白、−、小數和分數 */
    fun same(got: String, want: String): Boolean {
        fun n(s: String) = s.trim().replace('−', '-').replace('－', '-').replace('，', ',').replace('、', ',').replace(" ", "").map { if (it in '０'..'９') '0' + (it - '０') else it }.joinToString("").removeSuffix("元")
        fun v(s: String): Double? = if ('/' in s) s.split('/').let { a -> val x = a.getOrNull(0)?.toDoubleOrNull(); val y = a.getOrNull(1)?.toDoubleOrNull(); if (a.size == 2 && x != null && y != null && y != 0.0) x / y else null } else s.toDoubleOrNull()
        val a = n(got).split(',').filter { it.isNotEmpty() }; val b = n(want).split(',')
        if (a.size != b.size) return false
        val x = a.map { v(it) ?: return false }.sorted(); val y = b.map { v(it) ?: return false }.sorted()
        return x.zip(y).all { abs(it.first - it.second) < 0.005 }
    }
}
