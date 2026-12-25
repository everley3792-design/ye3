// File: app/src/main/java/app/everley/lifaos/worker/NotificationActionReceiver.kt
package app.everley.lifaos.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.everley.lifaos.LifaApp
import app.everley.lifaos.data.repository.markEventDone
import app.everley.lifaos.data.repository.receiveAffirmation
import app.everley.lifaos.widget.LifaQuickWidgetProvider
import kotlinx.coroutines.launch

/** 通知按鈕的處理：不需要打開 App 就能打卡、標記完成、控制計時器。 */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
        val id = intent.getStringExtra(EXTRA_ID).orEmpty()
        when (intent.action) {
            ACTION_TIMER_PAUSE -> TimerController.pause(app)
            ACTION_TIMER_RESUME -> TimerController.resume(app)
            ACTION_TIMER_COMPLETE -> TimerController.complete(app)
            ACTION_TIMER_STOP -> TimerController.stop(app)
            ACTION_AFF_RECEIVE, ACTION_CARE_DONE, ACTION_BACKUP_LATER, ACTION_REMIND_DONE, ACTION_REMIND_LATER -> {
                val pending = goAsync()
                val c = LifaApp.container(app)
                c.appScope.launch {
                    try {
                        when (intent.action) {
                            ACTION_AFF_RECEIVE -> if (id.isNotEmpty()) {
                                c.repository.receiveAffirmation(id)
                                c.prefs.setWidgetAffirmation(id)
                                LifaQuickWidgetProvider.refreshAll(app)
                            }
                            ACTION_CARE_DONE -> if (id.isNotEmpty()) c.repository.markEventDone(id)
                            ACTION_BACKUP_LATER -> CareMemo.snoozeBackup(app, days = 3)
                            ACTION_REMIND_DONE -> if (id.isNotEmpty()) Reminders.done(c.repository, id)
                            ACTION_REMIND_LATER -> WorkScheduler.remindLater(app, 30)
                        }
                        if (notifId != 0) LifaNotifications.cancel(app, notifId)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_ID = "app.everley.lifaos.extra.ID"
        const val EXTRA_NOTIF_ID = "app.everley.lifaos.extra.NOTIF_ID"
        const val ACTION_AFF_RECEIVE = "app.everley.lifaos.notif.AFF_RECEIVE"
        const val ACTION_CARE_DONE = "app.everley.lifaos.notif.CARE_DONE"
        const val ACTION_BACKUP_LATER = "app.everley.lifaos.notif.BACKUP_LATER"
        const val ACTION_REMIND_DONE = "app.everley.lifaos.notif.REMIND_DONE"
        const val ACTION_REMIND_LATER = "app.everley.lifaos.notif.REMIND_LATER"
        const val ACTION_TIMER_PAUSE = "app.everley.lifaos.notif.TIMER_PAUSE"
        const val ACTION_TIMER_RESUME = "app.everley.lifaos.notif.TIMER_RESUME"
        const val ACTION_TIMER_COMPLETE = "app.everley.lifaos.notif.TIMER_COMPLETE"
        const val ACTION_TIMER_STOP = "app.everley.lifaos.notif.TIMER_STOP"
    }
}
