// File: app/src/main/java/app/everley/lifaos/ink/Docs.kt
package app.everley.lifaos.ink

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.LruCache
import java.io.File

/** 匯入的檔案（PDF、EPUB）放在這裡。檔案很大，不放進每天的自動備份，只記得是哪一本。 */
object Docs {
    private lateinit var app: Context
    fun init(c: Context) { app = c.applicationContext }
    val dir: File get() = File(app.filesDir, "docs").apply { mkdirs() }
    fun file(ref: String) = File(dir, ref.removePrefix("doc:").replace(Regex("[^A-Za-z0-9._-]"), ""))
    fun name(c: Context, u: Uri): String = runCatching { c.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } }.getOrNull() ?: u.lastPathSegment.orEmpty()
    fun take(c: Context, u: Uri, ext: String): String? = runCatching { val f = File(dir, "d${System.currentTimeMillis()}.$ext"); c.contentResolver.openInputStream(u)!!.use { i -> f.outputStream().use { i.copyTo(it) } }; if (f.length() == 0L) { f.delete(); null } else "doc:${f.name}" }.getOrNull()

    private val cache = object : LruCache<String, Bitmap>(48 * 1024) { override fun sizeOf(k: String, v: Bitmap) = v.byteCount / 1024 }
    private val open = HashMap<String, PdfRenderer>()
    private fun pdf(ref: String): PdfRenderer? = open[ref] ?: runCatching { if (open.size > 2) { open.values.forEach { runCatching { it.close() } }; open.clear() }; PdfRenderer(ParcelFileDescriptor.open(file(ref), ParcelFileDescriptor.MODE_READ_ONLY)).also { open[ref] = it } }.getOrNull()
    // 漫畫壓縮檔（CBZ）：裡面就是一張一張的圖
    private var zip: Pair<String, java.util.zip.ZipFile>? = null; private var names: List<String> = emptyList()
    fun comic(ref: String) = ref.endsWith(".cbz")
    private fun cbz(ref: String): java.util.zip.ZipFile? { zip?.takeIf { it.first == ref }?.let { return it.second }; return runCatching { zip?.second?.close(); val z = java.util.zip.ZipFile(file(ref)); zip = ref to z; names = z.entries().asSequence().filter { !it.isDirectory && "__MACOSX" !in it.name && it.name.substringAfterLast('.').lowercase() in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp") }.map { it.name }.sortedWith(natural).toList(); z }.getOrNull() }
    private val natural = Comparator<String> { a, b -> val r = Regex("\\d+|\\D+"); val x = r.findAll(a.lowercase()).map { it.value }.toList(); val y = r.findAll(b.lowercase()).map { it.value }.toList(); for (i in 0 until minOf(x.size, y.size)) { val p = x[i].toBigIntegerOrNull(); val q = y[i].toBigIntegerOrNull(); val c = if (p != null && q != null) p.compareTo(q) else x[i].compareTo(y[i]); if (c != 0) return@Comparator c }; x.size - y.size }
    private fun size(ref: String, i: Int): Pair<Int, Int>? { val z = cbz(ref) ?: return null; val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }; z.getInputStream(z.getEntry(names[i])).use { android.graphics.BitmapFactory.decodeStream(it, null, o) }; return if (o.outWidth > 0) o.outWidth to o.outHeight else null }
    @Synchronized fun pages(ref: String): Int = if (comic(ref)) { if (cbz(ref) == null) 0 else names.size } else pdf(ref)?.pageCount ?: 0
    /** 第 i 頁的高 ÷ 寬 */
    @Synchronized fun ratio(ref: String, i: Int): Float = if (comic(ref)) runCatching { size(ref, i)!!.let { it.second / it.first.toFloat() } }.getOrDefault(1.414f) else runCatching { pdf(ref)!!.openPage(i).use { it.height / it.width.toFloat() } }.getOrDefault(1.414f)
    fun cached(ref: String, i: Int, w: Int): Bitmap? = cache.get("$ref#$i@$w")
    @Synchronized fun page(ref: String, i: Int, w: Int): Bitmap? { cached(ref, i, w)?.let { return it }; if (comic(ref)) return runCatching { val z = cbz(ref)!!; val s = size(ref, i)!!; z.getInputStream(z.getEntry(names[i])).use { android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = generateSequence(1) { k -> k * 2 }.takeWhile { k -> k == 1 || s.first / k >= w }.last() }) }?.also { cache.put("$ref#$i@$w", it) } }.getOrNull(); return runCatching { pdf(ref)!!.openPage(i).use { p -> val h = (w * p.height / p.width.toFloat()).toInt().coerceIn(1, 6000); val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); b.eraseColor(android.graphics.Color.WHITE); p.render(b, null, Matrix().apply { setScale(w / p.width.toFloat(), h / p.height.toFloat()) }, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY); cache.put("$ref#$i@$w", b); b } }.getOrNull() }
}
