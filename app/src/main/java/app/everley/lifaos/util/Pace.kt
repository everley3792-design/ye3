// File: app/src/main/java/app/everley/lifaos/util/Pace.kt
package app.everley.lifaos.util

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.view.FrameMetrics
import android.view.Window

/**
 * 每一頁順不順：數畫面更新的次數，還有慢到眼睛看得出來的有幾次。只記在手機裡，不會傳出去。
 * 慢的定義是超過螢幕更新一次時間的兩倍（60 Hz 是 33 毫秒，120 Hz 是 17 毫秒）。
 */
object Pace {
    class Page(val name: String, val frames: Int, val slow: Int, val worst: Int) { val share: Float get() = if (frames == 0) 0f else slow / frames.toFloat() }
    private class Tally { var n = 0; var slow = 0; var worst = 0 }
    private val book = HashMap<String, Tally>()
    @Volatile private var budget = 33_000_000L

    fun watch(a: Activity) {
        val hz = runCatching { if (Build.VERSION.SDK_INT >= 30) a.display?.refreshRate else @Suppress("DEPRECATION") a.windowManager.defaultDisplay.refreshRate }.getOrNull()?.takeIf { it in 30f..240f } ?: 60f
        budget = (2_000_000_000.0 / hz).toLong(); load(a)
        val th = HandlerThread("lifa-pace").apply { start() }
        val l = Window.OnFrameMetricsAvailableListener { _, m, _ -> add(CrashNote.page, m.getMetric(FrameMetrics.TOTAL_DURATION), m.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 1L) }
        runCatching { a.window.addOnFrameMetricsAvailableListener(l, Handler(th.looper)) }
    }
    internal fun add(page: String, ns: Long, first: Boolean = false) {
        // 剛打開那一格一定慢，算在開啟時間裡，這裡不重複算
        if (first || page.isBlank() || ns <= 0) return
        synchronized(book) { val t = book.getOrPut(page) { Tally() }; t.n++; if (ns > budget) t.slow++; val ms = (ns / 1_000_000).toInt(); if (ms in (t.worst + 1)..5000) t.worst = ms }
    }
    fun all(): List<Page> = synchronized(book) { book.map { (k, t) -> Page(k, t.n, t.slow, t.worst) } }.filter { it.frames >= 60 }.sortedByDescending { it.share }
    fun reset(c: Context) { synchronized(book) { book.clear() }; save(c) }
    fun save(c: Context) { val s = synchronized(book) { book.entries.joinToString("\n") { (k, t) -> "$k\t${t.n}\t${t.slow}\t${t.worst}" } }; c.getSharedPreferences("lifa_start", 0).edit().putString("pace", s).apply() }
    private fun load(c: Context) { val s = c.getSharedPreferences("lifa_start", 0).getString("pace", "").orEmpty(); synchronized(book) { if (book.isEmpty()) s.lines().forEach { l -> val a = l.split('\t'); if (a.size == 4) book[a[0]] = Tally().apply { n = a[1].toIntOrNull() ?: 0; slow = a[2].toIntOrNull() ?: 0; worst = a[3].toIntOrNull() ?: 0 } } } }
}
