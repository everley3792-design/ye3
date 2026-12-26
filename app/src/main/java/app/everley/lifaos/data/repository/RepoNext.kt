// File: app/src/main/java/app/everley/lifaos/data/repository/RepoNext.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.ui.screens.notes.NoteRec
import app.everley.lifaos.util.TimeUtil

private const val NEXT = "next15"

/** 從 14 升上來：拿掉的功能，東西先搬到找得到的地方。做過一次就不再做；匯入舊備份之後會再檢查。 */
suspend fun LifaRepository.moveTo15(): Unit = db.withTransaction {
    val dao = db.recordDao(); val now = TimeUtil.nowIso()
    // 點唱機存過的歌 → 筆記本裡的一頁
    val songs = dao.getKind("song")
    if (songs.isNotEmpty()) {
        val book = dao.getById("nb_songs") ?: RecordEntity("nb_songs", NoteRec.BOOK, "歌單", tag = "收藏", at = now, updatedAt = now, data = mapOf("color" to "#F49AB5", "paper" to "LINE"))
        dao.upsert(book.copy(state = "", at = now))
        val old = dao.getKind(NoteRec.PAGE).count { it.refId == book.id }
        songs.chunked(18).forEachIndexed { i, l ->
            val pg = "np_songs_${old + i}"; val text = l.joinToString("\n") { s -> "・${s.title}" + (if (s.body.isNotBlank()) "　${s.body}" else "") + (if (s.tag.isNotBlank()) "\n　${s.tag}" else "") }
            dao.upsert(RecordEntity(pg, NoteRec.PAGE, "點唱機的歌", text, refId = book.id, tag = "LINE", sortOrder = old + i, at = now, updatedAt = now, num = 1.0))
            app.everley.lifaos.ui.screens.notes.NoteStore.write(db, pg, listOf(app.everley.lifaos.ink.NbText("t_$pg", "text", 80f, 90f, 840f, 1200f, text, 26f, "#4A3A2C")))
        }
        songs.forEach { dao.deleteById(it.id) }
    }
    // 三條線的練習圖 → 作品（標籤「練習」）
    val works = dao.getKind(Rec.ARTWORK).flatMap { it.images }.toSet()
    dao.getKind("practice").forEach { x ->
        if (x.images.isNotEmpty() && x.images.first() !in works) dao.upsert(RecordEntity("aw_${x.id}", Rec.ARTWORK, "練習：${x.title}", images = x.images, tag = "練習", at = x.at, updatedAt = now))
        dao.deleteById(x.id)
    }
    val mark = dao.getById(NEXT) ?: RecordEntity(NEXT, "meta")
    if (mark.d("v") != "1") {
        db.questDao().getAll().filter { "三條線" in it.title || "三條線" in it.note }.forEach { q -> db.questDao().upsert(q.copy(title = q.title.replace("畫三條線", "隨手畫幾筆").replace("三條線", "隨手幾筆"), note = q.note.replace("畫三條線", "隨手畫幾筆").replace("三條線", "隨手幾筆"), updatedAt = now)) }
        db.timerPresetDao().getAll().filter { "三條線" in it.name }.forEach { t -> db.timerPresetDao().upsert(t.copy(name = t.name.replace("三條線", "隨手幾筆"), updatedAt = now)) }
        // 資料夾裡已經不在的 App 換成新的位置
        dao.getKind("folder").forEach { f -> val l = f.body.split(',').map { it.trim() }.map { app.everley.lifaos.ui.navigation.AppRegistry.moved[it] ?: it }.filter { it.isNotBlank() }.distinct().joinToString(","); if (l != f.body) dao.upsert(f.copy(body = l, updatedAt = now)) }
        dao.upsert(mark.with("v" to "1").copy(updatedAt = now))
    }
}
