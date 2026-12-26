// File: app/src/main/java/app/everley/lifaos/util/CrashNote.kt
package app.everley.lifaos.util

import android.content.Context
import android.os.Build
import android.os.Process
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 當掉的紙條：App 突然關掉的時候，把當下在哪一頁、錯在哪裡寫成一個小檔案；
 * 下次打開會問要不要傳出去。App 不連網，所以不會自己送到任何地方。
 */
object CrashNote {
    private const val FILE = "crash_note.txt"
    private val trail = ArrayDeque<String>()
    @Volatile var page = ""
        private set

    /** 走到哪一頁就記一下，紙條上會有最後走過的幾頁。 */
    fun at(name: String) {
        if (name.isBlank() || name == page) return
        page = name
        synchronized(trail) { trail.addLast(name); while (trail.size > 8) trail.removeFirst() }
    }
    fun walked(): String = synchronized(trail) { trail.joinToString(" → ") }

    fun version(c: Context): String = runCatching { c.packageManager.getPackageInfo(c.packageName, 0).versionName }.getOrNull().orEmpty()
    /** 找問題用得到的資料，沒有任何你寫的內容。 */
    fun facts(c: Context): List<String> {
        val m = c.resources.displayMetrics
        return listOf(
            "Lifa OS ${version(c)}", "${Build.MANUFACTURER} ${Build.MODEL}・Android ${Build.VERSION.RELEASE}", "螢幕 ${m.widthPixels}×${m.heightPixels}・字級 ${"%.2f".format(c.resources.configuration.fontScale)}",
            "時間 ${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))}",
        )
    }

    fun install(c: Context) {
        val app = c.applicationContext
        val old = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching {
                val body = buildString {
                    facts(app).forEach { appendLine(it) }
                    appendLine("在哪一頁：$page"); appendLine("走過：${walked()}"); appendLine("執行緒：${t.name}"); appendLine()
                    append(e.stackTraceToString().take(14_000))
                }
                File(app.filesDir, FILE).writeText(body)
            }
            if (old != null) old.uncaughtException(t, e) else { Process.killProcess(Process.myPid()); kotlin.system.exitProcess(10) }
        }
    }

    fun read(c: Context): String? = File(c.filesDir, FILE).takeIf { it.exists() }?.let { runCatching { it.readText() }.getOrNull() }?.ifBlank { null }
    fun clear(c: Context) { runCatching { File(c.filesDir, FILE).delete() } }
}
