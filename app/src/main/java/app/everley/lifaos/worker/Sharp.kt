// File: app/src/main/java/app/everley/lifaos/worker/Sharp.kt
package app.everley.lifaos.worker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import app.everley.lifaos.LifaApp
import app.everley.lifaos.data.repository.lifeTimersDue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 準時響的鬧鐘。Android 12 以後，一般的鬧鐘可能晚一個小時才響；
 * 吃藥、回診、「十分鐘後提醒我」和泡麵都不能晚，所以用準時的那一種。
 * 系統不給準時權限的時候退回一般的，至少還會響。
 */
object Sharp {
    fun set(c: Context, at: Long, pi: PendingIntent) {
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        runCatching {
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }.onFailure { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) }
    }

    fun cancel(c: Context, pi: PendingIntent) { c.getSystemService(AlarmManager::class.java)?.cancel(pi) }
}

/** 番茄鐘、起步鐘、睡眠遠征的時間到了：螢幕關著也會準時叫醒一下，把這一段收尾。 */
class TimerTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val pending = goAsync()
        // 收尾要寫資料庫、發通知，多留幾秒再讓手機睡回去
        LifaApp.container(app).appScope.launch { try { TimerController.onTick(app); delay(2500) } finally { pending.finish() } }
    }

    companion object {
        fun intent(c: Context): PendingIntent = PendingIntent.getBroadcast(c, 7705, Intent(c, TimerTickReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}

/**
 * 到時間說一句話的小通知：小船靠岸了、一起待著的時間到了。
 * 人還在那個畫面看著的話，畫面會先取消它，不會響兩次。
 */
class PingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        fun x(k: String) = intent.getStringExtra(k).orEmpty()
        LifaNotifications.postTimerDone(context.applicationContext, x("title"), x("text"), x("route"))
    }

    companion object {
        private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        private fun intent(c: Context, id: String) = Intent(c, PingReceiver::class.java).setData(Uri.parse("lifa://ping/$id"))

        /** 晚兩秒才響，讓開著的畫面有機會先取消 */
        fun at(c: Context, id: String, at: Long, title: String, text: String, route: String) =
            Sharp.set(c, at + 2_000, PendingIntent.getBroadcast(c, 7706, intent(c, id).putExtra("title", title).putExtra("text", text).putExtra("route", route), FLAGS))

        fun cancel(c: Context, id: String) = Sharp.cancel(c, PendingIntent.getBroadcast(c, 7706, intent(c, id), FLAGS))
    }
}

/** 生活計時卡時間到（泡麵好了、該收衣服了）。每張卡一個鬧鐘，用網址的樣子分辨是哪一張。 */
class LifeTimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val pending = goAsync()
        LifaApp.container(app).appScope.launch { try { ring(app) } finally { pending.finish() } }
    }

    companion object {
        /** 鬧鐘和背景工作都會來問一次；先到的那個通知，後到的就沒事做。 */
        suspend fun ring(c: Context) {
            LifaApp.container(c).repository.lifeTimersDue().forEach { t ->
                LifaNotifications.postTimerDone(c, "${t.name} 時間到了", "${t.workMin} 分鐘到囉，慢慢來就好。", "timers")
            }
        }

        fun intent(c: Context, id: String): PendingIntent = PendingIntent.getBroadcast(
            c, 7704, Intent(c, LifeTimerReceiver::class.java).setData(Uri.parse("lifa://timer/" + Uri.encode(id))), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
