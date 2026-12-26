// File: app/src/main/java/app/everley/lifaos/ink/Ink.kt
package app.everley.lifaos.ink

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** 筆的種類。頁面寬固定是 1000，粗細和座標都用這個單位，放大縮小不會變形。 */
enum class Pen(val label: String, val icon: String, val alpha: Float, val thin: Float, val thick: Float, val vary: Boolean) {
    BALL("原子筆", "edit", 1f, 1.5f, 12f, false), FOUNTAIN("鋼筆", "feather", 1f, 2f, 18f, true), PENCIL("鉛筆", "brush", 0.72f, 1.5f, 14f, true), MARKER("麥克筆", "palette", 1f, 6f, 46f, false), HILITE("螢光筆", "sparkle", 0.38f, 14f, 70f, false)
}

/** 頁面上的一樣東西。at 是錄音開始後幾毫秒寫的（-1 是沒有錄音），rec 是哪一段錄音。 */
sealed class NbItem { abstract val id: String; abstract val at: Int; abstract val rec: String; abstract fun box(): FloatArray; abstract fun moved(m: Move): NbItem }

/** 套索選起來之後的移動：先以 (cx, cy) 為中心縮放旋轉，再平移 */
class Move(val dx: Float = 0f, val dy: Float = 0f, val k: Float = 1f, val rot: Float = 0f, val cx: Float = 0f, val cy: Float = 0f) {
    private val c = cos(rot * PI.toFloat() / 180); private val s = sin(rot * PI.toFloat() / 180)
    fun x(x: Float, y: Float) = cx + dx + ((x - cx) * c - (y - cy) * s) * k; fun y(x: Float, y: Float) = cy + dy + ((x - cx) * s + (y - cy) * c) * k
}

/** 一筆。pts 是 x、y、粗細，三個一組。 */
class InkStroke(override val id: String, val pen: Pen, val color: String, val pts: FloatArray, override val at: Int = -1, override val rec: String = "", val fill: Boolean = false) : NbItem() {
    val n: Int get() = pts.size / 3
    private val bx: FloatArray by lazy { var a = Float.MAX_VALUE; var b = Float.MAX_VALUE; var c = -Float.MAX_VALUE; var d = -Float.MAX_VALUE; for (i in 0 until n) { val w = pts[i * 3 + 2] / 2; a = minOf(a, pts[i * 3] - w); b = minOf(b, pts[i * 3 + 1] - w); c = maxOf(c, pts[i * 3] + w); d = maxOf(d, pts[i * 3 + 1] + w) }; floatArrayOf(a, b, c, d) }
    override fun box() = bx
    override fun moved(m: Move): InkStroke { val o = FloatArray(pts.size); for (i in 0 until n) { val x = pts[i * 3]; val y = pts[i * 3 + 1]; o[i * 3] = m.x(x, y); o[i * 3 + 1] = m.y(x, y); o[i * 3 + 2] = pts[i * 3 + 2] * m.k }; return InkStroke(id, pen, color, o, at, rec, fill) }
    /** 有粗細變化的筆：左右兩邊的輪廓線，繞一圈 */
    fun outline(): FloatArray {
        if (n < 2) return FloatArray(0); val l = FloatArray(n * 2); val r = FloatArray(n * 2)
        for (i in 0 until n) { val a = maxOf(0, i - 1); val b = minOf(n - 1, i + 1); var dx = pts[b * 3] - pts[a * 3]; var dy = pts[b * 3 + 1] - pts[a * 3 + 1]; val q = hypot(dx, dy).coerceAtLeast(1e-4f); dx /= q; dy /= q; val w = pts[i * 3 + 2] / 2; l[i * 2] = pts[i * 3] - dy * w; l[i * 2 + 1] = pts[i * 3 + 1] + dx * w; r[i * 2] = pts[i * 3] + dy * w; r[i * 2 + 1] = pts[i * 3 + 1] - dx * w }
        val o = FloatArray(n * 4); l.copyInto(o); for (i in 0 until n) { o[n * 2 + i * 2] = r[(n - 1 - i) * 2]; o[n * 2 + i * 2 + 1] = r[(n - 1 - i) * 2 + 1] }; return o
    }
    /** 離一個點多近（減掉筆的粗細） */
    fun dist(x: Float, y: Float): Float { var best = Float.MAX_VALUE; for (i in 0 until maxOf(1, n - 1)) { val a = i * 3; val b = minOf(i + 1, n - 1) * 3; val dx = pts[b] - pts[a]; val dy = pts[b + 1] - pts[a + 1]; val q = dx * dx + dy * dy; val t = if (q < 1e-6f) 0f else (((x - pts[a]) * dx + (y - pts[a + 1]) * dy) / q).coerceIn(0f, 1f); best = minOf(best, hypot(x - pts[a] - dx * t, y - pts[a + 1] - dy * t) - pts[a + 2] / 2) }; return best }
    /** 只擦掉碰到的那一段，剩下的變成好幾筆 */
    fun split(x: Float, y: Float, r: Float, newId: () -> String): List<InkStroke>? {
        val b = box(); if (x < b[0] - r || x > b[2] + r || y < b[1] - r || y > b[3] + r) return null
        // 點太疏的地方先補點，才擦得乾淨
        val d = ArrayList<Float>(); for (i in 0 until n) { d += pts[i * 3]; d += pts[i * 3 + 1]; d += pts[i * 3 + 2]; if (i < n - 1) { val s = hypot(pts[i * 3 + 3] - pts[i * 3], pts[i * 3 + 4] - pts[i * 3 + 1]); val k = (s / (r * 0.5f)).toInt().coerceAtMost(200); for (j in 1 until k) { val t = j / k.toFloat(); for (c in 0..2) d += pts[i * 3 + c] + (pts[i * 3 + 3 + c] - pts[i * 3 + c]) * t } } }
        val out = ArrayList<InkStroke>(); var cur = ArrayList<Float>(); var hit = false
        fun flush() { if (cur.size >= 6) out += InkStroke(newId(), pen, color, cur.toFloatArray(), at, rec); cur = ArrayList() }
        for (i in 0 until d.size / 3) { val gone = hypot(d[i * 3] - x, d[i * 3 + 1] - y) < r + d[i * 3 + 2] / 2; if (gone) { hit = true; flush() } else { cur += d[i * 3]; cur += d[i * 3 + 1]; cur += d[i * 3 + 2] } }
        flush(); return if (hit) out else null
    }
}
/** 文字框、便利貼、膠帶。kind：text、note、tape */
class NbText(override val id: String, val kind: String, val x: Float, val y: Float, val w: Float, val h: Float, val text: String, val size: Float, val color: String, override val at: Int = -1, override val rec: String = "", val open: Boolean = false) : NbItem() {
    override fun box() = floatArrayOf(x, y, x + w, y + h)
    override fun moved(m: Move): NbText { val a = m.x(x, y); val b = m.y(x, y); return NbText(id, kind, if (m.rot == 0f) a else x + m.dx, if (m.rot == 0f) b else y + m.dy, w * m.k, h * m.k, text, size * m.k, color, at, rec, open) }
    fun copy(x: Float = this.x, y: Float = this.y, w: Float = this.w, h: Float = this.h, text: String = this.text, size: Float = this.size, color: String = this.color, open: Boolean = this.open) = NbText(id, kind, x, y, w, h, text, size, color, at, rec, open)
}
class NbPic(override val id: String, val ref: String, val x: Float, val y: Float, val w: Float, val h: Float, val rot: Float = 0f, override val at: Int = -1, override val rec: String = "") : NbItem() {
    override fun box() = floatArrayOf(x, y, x + w, y + h)
    override fun moved(m: Move): NbPic { val cx = x + w / 2; val cy = y + h / 2; val nx = m.x(cx, cy); val ny = m.y(cx, cy); return NbPic(id, ref, nx - w * m.k / 2, ny - h * m.k / 2, w * m.k, h * m.k, rot + m.rot, at, rec) }
}

object Ink {
    // ───────── 存檔：一行一樣東西，座標只記和上一點的差，很省空間 ─────────
    private fun esc(s: String) = s.replace("\\", "\\\\").replace("|", "\\p").replace("\n", "\\n")
    private fun une(s: String): String { val b = StringBuilder(); var i = 0; while (i < s.length) { if (s[i] == '\\' && i + 1 < s.length) { b.append(when (s[i + 1]) { 'p' -> '|'; 'n' -> '\n'; else -> s[i + 1] }); i += 2 } else b.append(s[i++]) }; return b.toString() }
    @OptIn(ExperimentalEncodingApi::class) fun pack(p: FloatArray): String { val o = ArrayList<Byte>(p.size); val last = IntArray(3); for (i in p.indices) { val k = i % 3; val v = (p[i] * (if (k == 2) 20 else 10)).roundToInt(); val d = v - last[k]; last[k] = v; var z = (d shl 1) xor (d shr 31); while (z and 0x7F.inv() != 0) { o += ((z and 0x7F) or 0x80).toByte(); z = z ushr 7 }; o += z.toByte() }; return Base64.Default.encode(o.toByteArray()) }
    @OptIn(ExperimentalEncodingApi::class) fun unpack(s: String): FloatArray { val b = Base64.Default.decode(s); val o = ArrayList<Float>(b.size); val last = IntArray(3); var i = 0; var k = 0; while (i < b.size) { var z = 0; var sh = 0; while (true) { val c = b[i++].toInt(); z = z or ((c and 0x7F) shl sh); sh += 7; if (c and 0x80 == 0) break }; last[k] += (z ushr 1) xor -(z and 1); o += last[k] / (if (k == 2) 20f else 10f); k = (k + 1) % 3 }; return o.toFloatArray() }
    fun save(l: List<NbItem>): String = l.joinToString("\n") { when (it) {
        is InkStroke -> "S|${it.id}|${it.pen.name}|${it.color}|${it.at}|${it.rec}|${if (it.fill) 1 else 0}|${pack(it.pts)}"
        is NbText -> "T|${it.id}|${it.kind}|${it.x}|${it.y}|${it.w}|${it.h}|${it.size}|${it.color}|${it.at}|${it.rec}|${if (it.open) 1 else 0}|${esc(it.text)}"
        is NbPic -> "P|${it.id}|${it.ref}|${it.x}|${it.y}|${it.w}|${it.h}|${it.rot}|${it.at}|${it.rec}"
    } }
    fun load(s: String): List<NbItem> = s.split("\n").mapNotNull { l -> runCatching { val a = l.split("|"); when (a[0]) {
        "S" -> InkStroke(a[1], Pen.valueOf(a[2]), a[3], unpack(a[7]), a[4].toInt(), a[5], a[6] == "1")
        "T" -> NbText(a[1], a[2], a[3].toFloat(), a[4].toFloat(), a[5].toFloat(), a[6].toFloat(), une(a[12]), a[7].toFloat(), a[8], a[9].toInt(), a[10], a[11] == "1")
        "P" -> NbPic(a[1], a[2], a[3].toFloat(), a[4].toFloat(), a[5].toFloat(), a[6].toFloat(), a[7].toFloat(), a[8].toInt(), a[9])
        else -> null } }.getOrNull() }
    /** 這一頁打字的部分（搜尋用） */
    fun words(l: List<NbItem>): String = l.filterIsInstance<NbText>().joinToString(" ") { it.text }

    // ───────── 手在畫的時候 ─────────
    /** 邊畫邊把線修順：手指抖一點點不會看得出來，鋼筆和鉛筆會跟著速度變細 */
    class Live(val pen: Pen, val color: String, private val width: Float, private val smooth: Float = 0.55f) {
        private val p = ArrayList<Float>(512); private var fx = 0f; private var fy = 0f; private var w = width; private var lt = 0L
        val size: Int get() = p.size / 3
        fun x(i: Int) = p[i * 3]; fun y(i: Int) = p[i * 3 + 1]; fun w(i: Int) = p[i * 3 + 2]
        fun add(x: Float, y: Float, t: Long, press: Float = -1f) {
            if (p.isEmpty()) { fx = x; fy = y; lt = t; w = if (pen.vary) width * 0.55f else width; p += x; p += y; p += w; return }
            val dt = (t - lt).coerceAtLeast(1); val v = hypot(x - fx, y - fy) / dt
            fx += (x - fx) * smooth; fy += (y - fy) * smooth
            if (pen.vary) { val goal = if (press >= 0) width * (0.35f + press * 1.1f) else width * (1.32f - v * 0.3f).coerceIn(0.42f, 1.32f); w += (goal - w) * 0.22f }
            val n = p.size - 3; if (hypot(fx - p[n], fy - p[n + 1]) < 1.1f) return
            lt = t; p += fx; p += fy; p += w
        }
        fun end(x: Float, y: Float, id: String, at: Int, rec: String): InkStroke { val n = p.size - 3; if (size < 2 || hypot(x - p[n], y - p[n + 1]) > 0.8f) { p += if (size == 1 && x == p[0] && y == p[1]) x + 0.6f else x; p += y; p += w }; if (pen.vary && size > 5) for (i in 0..3) { val k = (size - 1 - i) * 3 + 2; p[k] = p[k] * (0.4f + i * 0.15f) }; return InkStroke(id, pen, color, p.toFloatArray(), at, rec) }
        fun raw(): FloatArray = p.toFloatArray()
    }

    // ───────── 畫完停一下，圖形自己變漂亮 ─────────
    fun tidy(s: InkStroke): InkStroke? {
        val n = s.n; if (n < 8) return null; val w = (0 until n).map { s.pts[it * 3 + 2] }.sorted()[n / 2]
        val x = FloatArray(n) { s.pts[it * 3] }; val y = FloatArray(n) { s.pts[it * 3 + 1] }
        var len = 0f; for (i in 1 until n) len += hypot(x[i] - x[i - 1], y[i] - y[i - 1]); if (len < 40f) return null
        fun make(l: List<Pair<Float, Float>>, close: Boolean = false): InkStroke { val o = ArrayList<Float>(); val q = if (close) l + l.first() else l; for (i in 0 until q.size - 1) { val (a, b) = q[i]; val (c, d) = q[i + 1]; val k = (hypot(c - a, d - b) / 14f).roundToInt().coerceAtLeast(1); for (j in 0 until k) { o += a + (c - a) * j / k; o += b + (d - b) * j / k; o += w } }; o += q.last().first; o += q.last().second; o += w; return InkStroke(s.id, s.pen, s.color, o.toFloatArray(), s.at, s.rec, s.fill) }
        val chord = hypot(x[n - 1] - x[0], y[n - 1] - y[0])
        if (chord > len * 0.93f) { // 直線，接近水平垂直就扶正
            var a = atan2(y[n - 1] - y[0], x[n - 1] - x[0]) * 180 / PI.toFloat(); val snap = (a / 45f).roundToInt() * 45f; if (abs(a - snap) < 5f) a = snap; val r = a * PI.toFloat() / 180
            return make(listOf(x[0] to y[0], (x[0] + cos(r) * chord) to (y[0] + sin(r) * chord)))
        }
        if (chord < len * 0.2f) {
            val l = x.min(); val r = x.max(); val t = y.min(); val b = y.max(); val cx = (l + r) / 2; val cy = (t + b) / 2; var rx = (r - l) / 2; var ry = (b - t) / 2; if (rx < 8 || ry < 8) return null
            var err = 0f; for (i in 0 until n) err += abs(sqrt(((x[i] - cx) / rx) * ((x[i] - cx) / rx) + ((y[i] - cy) / ry) * ((y[i] - cy) / ry)) - 1f); err /= n
            if (err < 0.085f) { if (abs(rx - ry) < maxOf(rx, ry) * 0.16f) { rx = (rx + ry) / 2; ry = rx }; return make((0 until 72).map { i -> val a = i * PI.toFloat() / 36; (cx + cos(a) * rx) to (cy + sin(a) * ry) }, true) }
            val c = corners(x, y, hypot(r - l, b - t) * 0.075f, true)
            if (c.size == 4) { val sq = c.indices.all { i -> val (ax, ay) = c[i]; val (bx, by) = c[(i + 1) % 4]; val a = abs(atan2(by - ay, bx - ax) * 180 / PI.toFloat()) % 90f; a < 13f || a > 77f }; return if (sq) { var ww = r - l; var hh = b - t; if (abs(ww - hh) < maxOf(ww, hh) * 0.1f) { ww = (ww + hh) / 2; hh = ww }; make(listOf(cx - ww / 2 to cy - hh / 2, cx + ww / 2 to cy - hh / 2, cx + ww / 2 to cy + hh / 2, cx - ww / 2 to cy + hh / 2), true) } else make(c, true) }
            if (c.size == 3 || c.size in 5..6) return make(c, true)
            return null
        }
        val c = corners(x, y, len * 0.03f, false); return if (c.size in 3..5) make(c) else null
    }
    private fun corners(x: FloatArray, y: FloatArray, eps: Float, closed: Boolean): List<Pair<Float, Float>> {
        val keep = sortedSetOf(0, x.size - 1)
        fun dp(a: Int, b: Int) { if (b - a < 2) return; val dx = x[b] - x[a]; val dy = y[b] - y[a]; val q = hypot(dx, dy); var m = 0f; var k = -1; for (i in a + 1 until b) { val d = if (q < 1e-3f) hypot(x[i] - x[a], y[i] - y[a]) else abs((x[i] - x[a]) * dy - (y[i] - y[a]) * dx) / q; if (d > m) { m = d; k = i } }; if (m > eps && k > 0) { keep += k; dp(a, k); dp(k, b) } }
        if (closed) { var far = 0; for (i in x.indices) if (hypot(x[i] - x[0], y[i] - y[0]) > hypot(x[far] - x[0], y[far] - y[0])) far = i; keep += far; dp(0, far); dp(far, x.size - 1) } else dp(0, x.size - 1)
        var l = keep.map { x[it] to y[it] }
        if (closed && l.size > 3 && hypot(l.first().first - l.last().first, l.first().second - l.last().second) < eps * 3.4f) l = l.dropLast(1)
        // 起筆點剛好在邊的中間，不算角
        if (closed && l.size > 3) l = l.filterIndexed { i, q -> val a = l[(i + l.size - 1) % l.size]; val b = l[(i + 1) % l.size]; val u = hypot(b.first - a.first, b.second - a.second); u < 1e-3f || abs((q.first - a.first) * (b.second - a.second) - (q.second - a.second) * (b.first - a.first)) / u > eps * 1.1f }
        return l
    }

    // ───────── 套索 ─────────
    fun inside(poly: List<Pair<Float, Float>>, px: Float, py: Float): Boolean { var c = false; var j = poly.size - 1; for (i in poly.indices) { val (xi, yi) = poly[i]; val (xj, yj) = poly[j]; if ((yi > py) != (yj > py) && px < (xj - xi) * (py - yi) / (yj - yi) + xi) c = !c; j = i }; return c }
    fun caught(l: List<NbItem>, poly: List<Pair<Float, Float>>): Set<String> = if (poly.size < 3) emptySet() else l.filter { it -> if (it is InkStroke) { val k = (0 until it.n).count { i -> inside(poly, it.pts[i * 3], it.pts[i * 3 + 1]) }; k * 10 >= it.n * 6 } else { val b = it.box(); inside(poly, (b[0] + b[2]) / 2, (b[1] + b[3]) / 2) } }.map { it.id }.toSet()
    fun bounds(l: List<NbItem>): FloatArray? = if (l.isEmpty()) null else l.map { it.box() }.let { b -> floatArrayOf(b.minOf { it[0] }, b.minOf { it[1] }, b.maxOf { it[2] }, b.maxOf { it[3] }) }
}
