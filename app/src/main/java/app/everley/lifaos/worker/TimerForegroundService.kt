// File: app/src/main/java/app/everley/lifaos/worker/TimerForegroundService.kt
package app.everley.lifaos.worker

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 番茄鐘／起步鐘／生活計時卡／睡眠遠征的前景服務。
 * 通知列與鎖定畫面可以直接暫停、繼續、完成領獎或停下來；倒數用系統計時器顯示。
 * 前景服務類型為 specialUse（Android 14 以上需要），在 AndroidManifest 已宣告用途說明。
 */
class TimerForegroundService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var ticker: Job? = null
    private var lastShownRunning: Boolean? = null
    private var lastShownPhase = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val snap = TimerController.load(this)
        if (!snap.active) {
            stopSelf()
            return START_NOT_STICKY
        }
        val notification = LifaNotifications.timerOngoing(this, snap).build()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        try {
            ServiceCompat.startForeground(this, LifaNotifications.ID_TIMER, notification, type)
        } catch (_: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        lastShownRunning = snap.running
        lastShownPhase = snap.phase + snap.round
        if (ticker?.isActive != true) {
            ticker = scope.launch {
                while (isActive) {
                    TimerController.onTick(this@TimerForegroundService)
                    val s = TimerController.state.value
                    if (!s.active) break
                    val key = s.phase + s.round
                    if (s.running != lastShownRunning || key != lastShownPhase) {
                        lastShownRunning = s.running
                        lastShownPhase = key
                        if (LifaNotifications.canPost(this@TimerForegroundService)) {
                            try {
                                NotificationManagerCompat.from(this@TimerForegroundService)
                                    .notify(LifaNotifications.ID_TIMER, LifaNotifications.timerOngoing(this@TimerForegroundService, s).build())
                            } catch (_: SecurityException) { }
                        }
                    }
                    delay(1000)
                }
                stopSelf()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
