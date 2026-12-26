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
    @Synchronized fun pages(ref: String): Int = pdf(ref)?.pageCount ?: 0
    /** 第 i 頁的高 ÷ 寬 */
    @Synchronized fun ratio(ref: String, i: Int): Float = runCatching { pdf(ref)!!.openPage(i).use { it.height / it.width.toFloat() } }.getOrDefault(1.414f)
    fun cached(ref: String, i: Int, w: Int): Bitmap? = cache.get("$ref#$i@$w")
    @Synchronized fun page(ref: String, i: Int, w: Int): Bitmap? { cached(ref, i, w)?.let { return it }; return runCatching { pdf(ref)!!.openPage(i).use { p -> val h = (w * p.height / p.width.toFloat()).toInt().coerceIn(1, 6000); val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); b.eraseColor(android.graphics.Color.WHITE); p.render(b, null, Matrix().apply { setScale(w / p.width.toFloat(), h / p.height.toFloat()) }, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY); cache.put("$ref#$i@$w", b); b } }.getOrNull() }
}
