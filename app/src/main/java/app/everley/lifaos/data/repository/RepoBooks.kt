// File: app/src/main/java/app/everley/lifaos/data/repository/RepoBooks.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.BookEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil

/** 正在讀的那一次：離開畫面、關掉 App 都還在算。 */
const val READ_NOW = "read_now"

object ShelfMath {
    fun id(b: BookEntity) = "bx_${b.id}"
    fun page(x: RecordEntity?): Int = x?.d("page")?.toIntOrNull() ?: 0
    fun pages(x: RecordEntity?): Int = x?.d("pages")?.toIntOrNull() ?: 0
    /** 幾分之幾；沒寫總頁數的舊書照原本的百分比 */
    fun part(b: BookEntity, x: RecordEntity?): Float = if (pages(x) > 0) (page(x).toFloat() / pages(x)).coerceIn(0f, 1f) else b.progress / 100f
    /** 照這幾次的速度，大概還要讀多久 */
    fun left(x: RecordEntity?, logs: List<RecordEntity>): Int? {
        val l = logs.filter { it.num2 > 0 && it.num > 0 }
        val done = l.sumOf { it.num2 }
        if (pages(x) <= page(x) || done < 5) return null
        return ((pages(x) - page(x)) * l.sumOf { it.num } / done).toInt().coerceAtLeast(1)
    }
}

suspend fun LifaRepository.bookPage(bookId: String, page: Int, pages: Int? = null) = db.withTransaction {
    val b = db.bookDao().getById(bookId) ?: return@withTransaction
    val now = TimeUtil.nowIso()
    val x = db.recordDao().getById(ShelfMath.id(b)) ?: RecordEntity(ShelfMath.id(b), Rec.BOOKX, title = b.title, refId = b.id, at = now)
    val total = pages ?: ShelfMath.pages(x)
    val at = if (total > 0) page.coerceIn(0, total) else page.coerceAtLeast(0)
    db.recordDao().upsert(x.with("page" to "$at", "pages" to if (total > 0) "$total" else "", "start" to x.d("start").ifBlank { TimeUtil.todayKey() }).copy(updatedAt = now))
    db.bookDao().upsert(b.copy(progress = if (total > 0) (at * 100 / total) else b.progress, status = if (b.status == "want" || b.status == "paused") "reading" else b.status, updatedAt = now))
}

suspend fun LifaRepository.readStart(bookId: String) {
    val b = db.bookDao().getById(bookId) ?: return
    db.recordDao().upsert(RecordEntity(READ_NOW, "readnow", title = b.title, refId = bookId, at = TimeUtil.nowIso(), data = mapOf("t0" to System.currentTimeMillis().toString())))
    if (b.status != "reading") db.bookDao().upsert(b.copy(status = "reading", updatedAt = TimeUtil.nowIso()))
}

/** 手機放下、切去別的 App 的那段時間不算在讀 */
suspend fun LifaRepository.readAway(ms: Long) { val dao = db.recordDao(); val n = dao.getById(READ_NOW) ?: return; dao.upsert(n.with("t0" to "${(n.d("t0").toLongOrNull() ?: return) + ms}")) }

/** 讀到這裡：記幾分鐘、讀了幾頁。兩分鐘以上才算一次，最多算六小時（忘了按的那種）。 */
suspend fun LifaRepository.readStop(page: Int): Gain? = db.withTransaction {
    val n = db.recordDao().getById(READ_NOW) ?: return@withTransaction null
    db.recordDao().delete(n)
    val b = db.bookDao().getById(n.refId) ?: return@withTransaction null
    val min = ((System.currentTimeMillis() - (n.d("t0").toLongOrNull() ?: System.currentTimeMillis())) / 60_000).toInt().coerceIn(0, 360)
    val was = ShelfMath.page(db.recordDao().getById(ShelfMath.id(b)))
    // 剛剛才蓋章讀完的，不要被舊的頁碼拉回去
    val bx = db.recordDao().getById(ShelfMath.id(b)); if (b.status != "done" || bx?.d("done") != TimeUtil.todayKey()) bookPage(b.id, page)
    if (min < 2 && page <= was) return@withTransaction null
    db.recordDao().upsert(RecordEntity(TimeUtil.newId("rd"), Rec.READ, title = b.title, refId = b.id, num = min.toDouble(), num2 = (page - was).coerceAtLeast(0).toDouble(), at = TimeUtil.nowIso()))
    val g = Gain()
    storePlayer(stamp(award(loadPlayer(), loadRules(), (min * 2).coerceIn(10, 90), 0, g, raw = true), g).bump("readTimes"))
    skillGain(if (Regex("[a-zA-Z]{3}").containsMatchIn(b.title)) "sk_lang" else "sk_write", (min / 3).coerceIn(4, 20), "閱讀：《${b.title}》", g)
    if (min >= 10) echo("read", g)
    g
}

/** 讀完了，蓋章。 */
suspend fun LifaRepository.bookDone(bookId: String): Gain? = db.withTransaction {
    val b = db.bookDao().getById(bookId) ?: return@withTransaction null
    val now = TimeUtil.nowIso()
    val x = db.recordDao().getById(ShelfMath.id(b)) ?: RecordEntity(ShelfMath.id(b), Rec.BOOKX, title = b.title, refId = b.id, at = now)
    val first = x.d("done").isBlank()
    db.recordDao().upsert(x.with("done" to x.d("done").ifBlank { TimeUtil.todayKey() }, "page" to if (ShelfMath.pages(x) > 0) "${ShelfMath.pages(x)}" else x.d("page")).copy(updatedAt = now))
    db.bookDao().upsert(b.copy(status = "done", progress = 100, updatedAt = now))
    if (!first) return@withTransaction null
    val g = Gain()
    storePlayer(stamp(award(loadPlayer(), loadRules(), 200, 1, g, raw = true), g).bump("booksDone"))
    skillGain("sk_write", 30, "閱讀：讀完《${b.title}》", g)
    g
}
