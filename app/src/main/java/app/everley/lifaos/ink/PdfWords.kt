// File: app/src/main/java/app/everley/lifaos/ink/PdfWords.kt
package app.everley.lifaos.ink

import android.annotation.SuppressLint
import android.graphics.Point
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.graphics.pdf.PdfRendererPreV
import android.graphics.pdf.content.PdfPageTextContent
import android.graphics.pdf.models.selection.SelectionBoundary
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.ext.SdkExtensions

/** PDF 裡的字。Android 15 直接有；Android 12 以上要系統更新過。掃描的 PDF 沒有字，選不到是正常的。 */
@SuppressLint("NewApi")
object PdfWords {
    /** 位置都是 0 到 1，對著整頁 */
    class Sel(val text: String, val boxes: List<RectF>)
    private val new get() = Build.VERSION.SDK_INT >= 35
    val able: Boolean by lazy { new || runCatching { Build.VERSION.SDK_INT >= 31 && SdkExtensions.getExtensionVersion(Build.VERSION_CODES.S) >= 13 }.getOrDefault(false) }
    private var ref = ""; private var a: PdfRenderer? = null; private var b: PdfRendererPreV? = null
    private fun open(r: String) { if (r == ref) return; close(); val fd = ParcelFileDescriptor.open(Docs.file(r), ParcelFileDescriptor.MODE_READ_ONLY); if (new) a = PdfRenderer(fd) else b = PdfRendererPreV(fd); ref = r }
    @Synchronized fun close() { runCatching { a?.close() }; runCatching { b?.close() }; a = null; b = null; ref = "" }
    private fun pack(l: List<PdfPageTextContent>, w: Int, h: Int) = Sel(l.joinToString("") { it.text }.trim(), l.flatMap { it.bounds }.map { RectF(it.left / w, it.top / h, it.right / w, it.bottom / h) })
    private fun pt(x: Float, y: Float, w: Int, h: Int) = SelectionBoundary(Point((x * w).toInt().coerceIn(0, w), (y * h).toInt().coerceIn(0, h)))
    /** 從一點選到另一點；兩點一樣就是選那個字 */
    @Synchronized fun select(r: String, i: Int, x0: Float, y0: Float, x1: Float, y1: Float): Sel? = if (!able) null else runCatching {
        open(r); val flip = y1 < y0 - 0.008f || kotlin.math.abs(y1 - y0) <= 0.008f && x1 < x0; val (ax, ay) = if (flip) x1 to y1 else x0 to y0; val (bx, by) = if (flip) x0 to y0 else x1 to y1
        val s = if (new) a!!.openPage(i).use { p -> p.selectContent(pt(ax, ay, p.width, p.height), pt(bx, by, p.width, p.height))?.let { pack(it.selectedTextContents, p.width, p.height) } }
        else b!!.openPage(i).use { p -> p.selectContent(pt(ax, ay, p.width, p.height), pt(bx, by, p.width, p.height))?.let { pack(it.selectedTextContents, p.width, p.height) } }
        s?.takeIf { it.text.isNotBlank() }
    }.getOrNull()
    /** 整頁的字，用來找前後文和朗讀 */
    @Synchronized fun text(r: String, i: Int): String = if (!able) "" else runCatching { open(r); (if (new) a!!.openPage(i).use { p -> p.textContents.joinToString(" ") { it.text } } else b!!.openPage(i).use { p -> p.textContents.joinToString(" ") { it.text } }).replace(Regex("\\s+"), " ").trim() }.getOrDefault("")
}
