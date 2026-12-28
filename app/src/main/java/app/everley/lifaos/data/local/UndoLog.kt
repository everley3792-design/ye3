// File: app/src/main/java/app/everley/lifaos/data/local/UndoLog.kt
package app.everley.lifaos.data.local

import android.util.Log
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.concurrent.atomic.AtomicInteger

/**
 * 每個動作都能反悔：在每張表上掛暫時的觸發器，記下「怎麼改回去」的 SQL（SQLite 官方文件的 undo/redo 寫法）。
 * 平常不記，只有 [record] 跑的那一段才記；[revert] 倒著執行一次，刪掉的、改過的、多出來的全部回到剛剛的樣子。
 * 觸發器和紀錄都放在 TEMP，不會寫進資料庫檔案，也不影響備份。
 */
class UndoLog(private val db: LifaDatabase) {
    private val turn = AtomicInteger(0)

    /** 跑一段會改資料的動作，回傳結果和這一次的號碼（反悔時要用；記不了的時候是 0）。 */
    suspend fun <T> record(block: suspend () -> T): Pair<T, Int> = db.withTransaction {
        val s = db.openHelper.writableDatabase
        val on = ready && runCatching { s.execSQL("DELETE FROM $LOG"); s.execSQL("UPDATE $GATE SET v=1") }.isSuccess
        try {
            val r = block()
            r to if (on) turn.incrementAndGet() else 0
        } finally { if (on) runCatching { s.execSQL("UPDATE $GATE SET v=0") } }
    }

    /** 剛剛那一段刪掉了哪些：放進「最近刪除」用的，只在 [record] 之後馬上讀才準 */
    suspend fun removed(): List<String> = db.withTransaction { val out = ArrayList<String>(); if (ready) db.openHelper.writableDatabase.query("SELECT sql FROM $LOG WHERE sql LIKE 'INSERT INTO%' ORDER BY seq").use { c -> while (c.moveToNext()) out += c.getString(0) }; out }

    /** 從「最近刪除」放回來。 */
    suspend fun restore(sql: List<String>): Boolean = db.withTransaction { val s = db.openHelper.writableDatabase; sql.filter { it.startsWith("INSERT OR IGNORE INTO `") }.also { l -> l.forEach { s.execSQL(it) } }.isNotEmpty() }

    /** 回到那個動作之前。中間又做了別的事（號碼不同）就不動，免得把新的也蓋掉。 */
    suspend fun revert(token: Int): Boolean = db.withTransaction {
        if (token == 0 || token != turn.get()) return@withTransaction false
        val s = db.openHelper.writableDatabase
        val back = ArrayList<String>()
        s.query("SELECT sql FROM $LOG ORDER BY seq DESC").use { c -> while (c.moveToNext()) back += c.getString(0) }
        back.forEach { s.execSQL(it) }
        s.execSQL("DELETE FROM $LOG")
        turn.incrementAndGet()
        back.isNotEmpty()
    }

    companion object {
        private const val LOG = "lifa_undo_log"
        private const val GATE = "lifa_undo_gate"
        @Volatile private var ready = false

        /** 資料庫打開時掛上去；掛不上就當作沒有「復原」，其他功能照常。 */
        fun install(s: SupportSQLiteDatabase) {
            ready = runCatching {
                s.execSQL("CREATE TEMP TABLE IF NOT EXISTS $LOG(seq INTEGER PRIMARY KEY, sql TEXT NOT NULL)")
                s.execSQL("CREATE TEMP TABLE IF NOT EXISTS $GATE(v INTEGER NOT NULL)")
                s.execSQL("DELETE FROM $GATE"); s.execSQL("INSERT INTO $GATE VALUES(0)")
                val tables = ArrayList<String>()
                s.query("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'room_%' AND name<>'android_metadata'").use { c -> while (c.moveToNext()) tables += c.getString(0) }
                tables.forEach { t ->
                    val cols = ArrayList<String>()
                    s.query("PRAGMA table_info(`$t`)").use { c -> val i = c.getColumnIndexOrThrow("name"); while (c.moveToNext()) cols += c.getString(i) }
                    if (cols.isEmpty()) return@forEach
                    val gate = "WHEN (SELECT v FROM $GATE)=1"
                    val set = cols.joinToString("||','||") { "'`$it`='||quote(OLD.`$it`)" }
                    val vals = cols.joinToString("||','||") { "quote(OLD.`$it`)" }
                    s.execSQL("CREATE TEMP TRIGGER IF NOT EXISTS lifa_undo_i_$t AFTER INSERT ON `$t` $gate BEGIN INSERT INTO $LOG(sql) VALUES('DELETE FROM `$t` WHERE rowid='||NEW.rowid); END")
                    s.execSQL("CREATE TEMP TRIGGER IF NOT EXISTS lifa_undo_u_$t AFTER UPDATE ON `$t` $gate BEGIN INSERT INTO $LOG(sql) VALUES('UPDATE `$t` SET '||$set||' WHERE rowid='||OLD.rowid); END")
                    s.execSQL("CREATE TEMP TRIGGER IF NOT EXISTS lifa_undo_d_$t BEFORE DELETE ON `$t` $gate BEGIN INSERT INTO $LOG(sql) VALUES('INSERT INTO `$t`(rowid,${cols.joinToString(",") { "`$it`" }}) VALUES('||OLD.rowid||','||$vals||')'); END")
                }
                true
            }.onFailure { Log.w("LifaUndo", "undo is off: $it") }.getOrDefault(false)
        }
    }
}
