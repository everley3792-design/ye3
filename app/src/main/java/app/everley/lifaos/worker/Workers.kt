// File: app/src/main/java/app/everley/lifaos/worker/Workers.kt
package app.everley.lifaos.worker

import app.everley.lifaos.data.repository.pushLine
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import app.everley.lifaos.LifaApp
import app.everley.lifaos.data.preferences.UserPrefs
import app.everley.lifaos.data.repository.dueEvents
import app.everley.lifaos.data.repository.randomPushAffirmation
import app.everley.lifaos.data.repository.tickExpeditions
import app.everley.lifaos.util.TimeUtil
import app.everley.lifaos.widget.LifaWidgets
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/** 推送一句肯定語（會避開勿擾時段與清醒時段以外的時間），同時更新桌面小工具。 */
class AffirmationWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = LifaApp.container(applicationContext)
        val prefs = c.prefs.current()
        if (!prefs.affEnabled || !AffirmationWindow.allowed(prefs)) return Result.success()
        val aff = c.repository.pushLine() ?: return Result.success()
        LifaNotifications.postAffirmation(applicationContext, aff)
        c.prefs.setWidgetAffirmation(aff.id)
        LifaWidgets.refreshAll(applicationContext)
        return Result.success()
    }
}

/**
 * 沒寫時間的毛孩照護與今日行程（每 6 小時看一次），順便檢查每週備份提醒。
 * 同一件照護一天只提醒一次；已經在 App 裡按「做完了」的不會再跳。
 */
class PetReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = LifaApp.container(applicationContext)
        val prefs = c.prefs.current()
        val ctx = applicationContext
        // 有寫時間的由 Reminders 準時叫；這裡只管沒寫時間的，而且只在白天說
        if (prefs.petReminders && java.time.LocalTime.now().hour in 9..20) {
            val today = TimeUtil.todayKey()
            c.repository.dueEvents()
                .filter { it.remind && (it.time.isBlank() || it.allDay) && !CareMemo.alreadyNotified(ctx, today, it.id) }
                .sortedBy { it.time.ifBlank { "99:99" } }
                .take(3)
                .forEach {
                    LifaNotifications.postCare(ctx, it)
                    CareMemo.markNotified(ctx, today, it.id)
                }
        }
        if (prefs.backupReminder && prefs.onboarded && CareMemo.backupDue(ctx, prefs.lastBackupAt)) {
            LifaNotifications.postBackupReminder(ctx)
            CareMemo.markBackupReminded(ctx)
        }
        ExpeditionWorker.checkNow(ctx)
        runCatching { Reminders.fire(ctx); Reminders.reschedule(ctx); Reminders.tea(ctx) }
        HerAlarm.run(ctx)
        runCatching { c.backup.folderBackupIfNeeded() }
        LifaWidgets.refreshAll(ctx)
        return Result.success()
    }
}

/** 遠征歸來：派出去的時候排一次，到點就把狀態改成「回來了」並發通知。 */
class ExpeditionWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        checkNow(applicationContext)
        return Result.success()
    }

    companion object {
        suspend fun checkNow(context: Context) {
            val c = LifaApp.container(context)
            c.repository.tickExpeditions().forEach { LifaNotifications.postExpeditionReturn(context, it.id, it.unitName) }
        }
    }
}

/** 冷靜期結束：輕輕說一聲，不催促。 */
class VaultWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        // 已經決定不買、或整個清空重來了，就不用再問
        val t = inputData.getString("title").orEmpty()
        if (LifaApp.container(applicationContext).database.coolingVaultDao().getAll().none { it.title == t && it.status == app.everley.lifaos.data.local.entity.VaultStatus.COOLING }) return Result.success()
        LifaNotifications.postTimerDone(applicationContext, "冷靜期結束了", "「${inputData.getString("title").orEmpty()}」：如果還想要，就去兌換吧；不想要了也很棒。", "vault")
        return Result.success()
    }
}

/** 舊版排的「晚點再說」：更新之後可能還在排隊，留著讓它能跑完。 */
class RemindLaterWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result { Reminders.fire(applicationContext); return Result.success() }
}

/**
 * 頻率小於 15 分鐘時（WorkManager 週期任務的系統下限），改用 AlarmManager 單次鏈接：
 * 每次響完再排下一次。用 setAndAllowWhileIdle，不需要「精準鬧鐘」特殊權限；省電模式下可能晚幾分鐘。
 */
class AlarmChainReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val pending = goAsync()
        val c = LifaApp.container(app)
        c.appScope.launch {
            try {
                val prefs = c.prefs.current()
                if (!prefs.affEnabled || !prefs.affUseAlarmChain) return@launch
                if (AffirmationWindow.allowed(prefs)) {
                    c.repository.randomPushAffirmation()?.let {
                        LifaNotifications.postAffirmation(app, it)
                        c.prefs.setWidgetAffirmation(it.id)
                        LifaWidgets.refreshAll(app)
                    }
                }
                WorkScheduler.scheduleAlarmChain(app, prefs.affIntervalMin)
            } finally {
                pending.finish()
            }
        }
    }
}

/** 統一排程入口：啟動、改設定、開機、更新 App 之後都呼叫 scheduleAll。 */
object WorkScheduler {
    private const val WORK_AFF = "lifa_affirmation"
    private const val WORK_CARE = "lifa_care"
    private const val WORK_EXPEDITION = "lifa_expedition_"
    private const val ALARM_RC = 7701
    const val MIN_PERIODIC_MIN = 15

    fun scheduleAll(context: Context, prefs: UserPrefs) {
        val wm = WorkManager.getInstance(context)
        if (prefs.affEnabled && !prefs.affUseAlarmChain && prefs.affIntervalMin >= MIN_PERIODIC_MIN) {
            cancelAlarmChain(context)
            val req = PeriodicWorkRequestBuilder<AffirmationWorker>(prefs.affIntervalMin.toLong(), TimeUnit.MINUTES)
                .setInitialDelay(prefs.affIntervalMin.toLong(), TimeUnit.MINUTES)
                .build()
            wm.enqueueUniquePeriodicWork(WORK_AFF, ExistingPeriodicWorkPolicy.UPDATE, req)
        } else if (prefs.affEnabled) {
            wm.cancelUniqueWork(WORK_AFF)
            scheduleAlarmChain(context, prefs.affIntervalMin)
        } else {
            wm.cancelUniqueWork(WORK_AFF)
            cancelAlarmChain(context)
        }
        val care = PeriodicWorkRequestBuilder<PetReminderWorker>(6, TimeUnit.HOURS).build()
        wm.enqueueUniquePeriodicWork(WORK_CARE, ExistingPeriodicWorkPolicy.KEEP, care)
    }

    /** 派遣遠征時呼叫：時間到自動標記歸來並發通知。 */
    fun scheduleExpeditionReturn(context: Context, runId: String, endAtIso: String) {
        val delay = TimeUtil.millisUntil(endAtIso).coerceAtLeast(0L) + 5_000L
        val req = OneTimeWorkRequestBuilder<ExpeditionWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf("runId" to runId))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_EXPEDITION + runId, ExistingWorkPolicy.REPLACE, req)
    }

    fun scheduleVaultUnlock(context: Context, title: String, unlockAtIso: String) {
        val req = OneTimeWorkRequestBuilder<VaultWorker>().setInitialDelay(TimeUtil.millisUntil(unlockAtIso).coerceAtLeast(0L) + 5_000L, TimeUnit.MILLISECONDS).setInputData(workDataOf("title" to title)).build()
        WorkManager.getInstance(context).enqueueUniqueWork("lifa_vault_$title", ExistingWorkPolicy.REPLACE, req)
    }

    fun cancelVaultUnlock(context: Context, title: String) { WorkManager.getInstance(context).cancelUniqueWork("lifa_vault_$title") }

    fun cancelExpeditionReturn(context: Context, runId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_EXPEDITION + runId)
    }

    private fun chainIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, ALARM_RC, Intent(context, AlarmChainReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun scheduleAlarmChain(context: Context, intervalMin: Int) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val at = System.currentTimeMillis() + intervalMin.coerceIn(1, 24 * 60) * 60_000L
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, chainIntent(context))
    }

    fun cancelAlarmChain(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(chainIntent(context))
    }
}

/** 開機或 App 更新之後：重排背景工作，把還在跑的計時器接回來。 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val clock = action == Intent.ACTION_TIMEZONE_CHANGED || action == Intent.ACTION_TIME_CHANGED
        if (!clock && action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val app = context.applicationContext
        val pending = goAsync()
        val c = LifaApp.container(app)
        c.appScope.launch {
            try {
                if (!clock) {
                    WorkScheduler.scheduleAll(app, c.prefs.current())
                    TimerController.reattach(app)
                    ExpeditionWorker.checkNow(app)
                }
                // 關機的時候錯過的，九十分鐘內都補響一次
                Reminders.fire(app); Reminders.reschedule(app)
                LifaWidgets.refreshAll(app)
            } finally {
                pending.finish()
            }
        }
    }
}
