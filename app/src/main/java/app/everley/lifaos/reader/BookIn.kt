// File: app/src/main/java/app/everley/lifaos/reader/BookIn.kt
package app.everley.lifaos.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import app.everley.lifaos.data.local.LifaDatabase
import app.everley.lifaos.data.local.entity.BookEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.ink.Docs
import app.everley.lifaos.ui.components.PicStore
import app.everley.lifaos.util.TimeUtil

/** 把一個檔案收上書架：書名、作者、封面都自己讀出來。[id] 是書；讀不了的時候 [why] 會說原因。 */
class BookIn(val id: String, val title: String, val why: String = "") {
    companion object {
        fun kind(c: Context, u: Uri, name: String): String { val low = name.lowercase(); val mime = runCatching { c.contentResolver.getType(u) }.getOrNull().orEmpty(); return when { low.endsWith(".epub") || "epub" in mime -> "epub"; low.endsWith(".pdf") || "pdf" in mime -> "pdf"; low.endsWith(".cbz") || low.endsWith(".zip") || "comicbook" in mime || "cbz" in mime -> "cbz"; low.endsWith(".txt") || mime.startsWith("text/plain") -> "txt"; else -> "" } }
        suspend fun take(c: Context, db: LifaDatabase, u: Uri): BookIn {
            val name = Docs.name(c, u); val base = name.substringBeforeLast('.').take(80).ifBlank { "一本書" }; val ext = kind(c, u, name)
            if (ext.isEmpty()) return BookIn("", base, "「${name.take(30)}」不是 EPUB、PDF、TXT 或 CBZ")
            val ref = Docs.take(c, u, ext) ?: return BookIn("", base, "這個檔案讀不到，再選一次看看")
            return adopt(db, ref, ext, base)
        }

        /** 已經放進 docs 的檔案收上書架（匯入和圖書館下載共用） */
        suspend fun adopt(db: LifaDatabase, ref: String, ext: String, base: String, by: String = "", src: String = ""): BookIn {
            var title = base; var author = by; var cover = ""; var pages = 0
            try {
                if (ext == "epub") { val e = EpubBook(Docs.file(ref), base); title = e.title; author = e.author; e.cover?.let { b -> BitmapFactory.decodeByteArray(b, 0, b.size)?.let { bm -> val k = 700f / maxOf(bm.width, bm.height); cover = PicStore.saveBitmap(if (k < 1) Bitmap.createScaledBitmap(bm, (bm.width * k).toInt().coerceAtLeast(1), (bm.height * k).toInt().coerceAtLeast(1), true) else bm) } }; e.close() }
                else if (ext == "pdf" || ext == "cbz") { pages = Docs.pages(ref); check(pages > 0); Docs.page(ref, 0, 600)?.let { cover = PicStore.saveBitmap(it) } }
            } catch (_: LockedBook) { Docs.file(ref).delete(); return BookIn("", base, "《$base》有版權保護（DRM），只能在買的那個 App 裡讀") } catch (_: Exception) { Docs.file(ref).delete(); return BookIn("", base, "《$base》打不開，可能沒有下載完整，或有密碼") }
            if (src.isNotBlank()) { title = base; author = by }; val id = TimeUtil.newId("bk"); val now = TimeUtil.nowIso()
            db.bookDao().upsert(BookEntity(id, title, author, "want", updatedAt = now))
            db.recordDao().upsert(RecordEntity("bx_$id", Rec.BOOKX, title, images = listOf(cover).filter { it.isNotBlank() }, refId = id, at = now, data = mapOf("file" to ref, "fmt" to ext, "pages" to if (pages > 0) "$pages" else "", "src" to src)))
            return BookIn(id, title)
        }
    }
}
