// File: app/src/main/java/app/everley/lifaos/util/StartClock.kt
package app.everley.lifaos.util

import android.app.Activity
import android.os.Process
import android.os.SystemClock
import android.view.Choreographer

/** 從點下圖示到第一個畫面出來，花了幾毫秒。只記在手機裡，設定的「儲存與備份」看得到。 */
object StartClock {
    private var done = false
    fun watch(a: Activity) {
        if (done) return; done = true
        a.window.decorView.post { Choreographer.getInstance().postFrameCallback {
            val ms = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()
            if (ms in 1..60_000) a.getSharedPreferences("lifa_start", 0).let { p -> p.edit().putString("l", (listOf(ms) + last(a)).take(10).joinToString(",")).apply() }
            runCatching { a.reportFullyDrawn() }
        } }
    }
    fun last(c: android.content.Context): List<Long> = c.getSharedPreferences("lifa_start", 0).getString("l", "").orEmpty().split(',').mapNotNull { it.toLongOrNull() }
}
