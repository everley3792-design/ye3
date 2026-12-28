// File: app/src/main/java/app/everley/lifaos/ink/Panels.kt
package app.everley.lifaos.ink

import android.graphics.Bitmap

/** 找出漫畫的格子：先橫著切成一排一排，再直著切。照閱讀的方向排好。找不到就切成四塊。 */
object Panels {
    fun find(b: Bitmap, rtl: Boolean): List<FloatArray> {
        val w = 260; val h = (260f * b.height / b.width).toInt().coerceIn(120, 900); val s = Bitmap.createScaledBitmap(b, w, h, true); val px = IntArray(w * h); s.getPixels(px, 0, w, 0, 0, w, h)
        val g = BooleanArray(w * h) { val c = px[it]; ((c shr 16 and 255) * 3 + (c shr 8 and 255) * 6 + (c and 255)) / 10 > 226 }
        // 一整排都是白的才算是溝
        fun row(y: Int, x0: Int, x1: Int): Boolean { var n = 0; for (x in x0 until x1) if (g[y * w + x]) n++; return n > (x1 - x0) * 0.975f }
        fun col(x: Int, y0: Int, y1: Int): Boolean { var n = 0; for (y in y0 until y1) if (g[y * w + x]) n++; return n > (y1 - y0) * 0.975f }
        fun cut(a: Int, z: Int, blank: (Int) -> Boolean, least: Int): List<IntRange> { val o = ArrayList<IntRange>(); var i = a; while (i < z) { while (i < z && blank(i)) i++; val s0 = i; while (i < z && !blank(i)) i++; if (i - s0 >= least) o += s0 until i }; return o }
        val out = ArrayList<FloatArray>()
        cut(0, h, { row(it, 0, w) }, h / 14).forEach { r -> val cs = cut(0, w, { col(it, r.first, r.last + 1) }, w / 9); (if (rtl) cs.reversed() else cs).forEach { c -> val rs = cut(r.first, r.last + 1, { row(it, c.first, c.last + 1) }, h / 14); rs.forEach { q -> out += floatArrayOf(c.first / w.toFloat(), q.first / h.toFloat(), (c.last + 1) / w.toFloat(), (q.last + 1) / h.toFloat()) } } }
        if (out.size in 2..14) return out
        val l = floatArrayOf(0f, 0f, 0.52f, 0.52f); val r = floatArrayOf(0.48f, 0f, 1f, 0.52f); val l2 = floatArrayOf(0f, 0.48f, 0.52f, 1f); val r2 = floatArrayOf(0.48f, 0.48f, 1f, 1f); return if (rtl) listOf(r, l, r2, l2) else listOf(l, r, l2, r2)
    }
}
