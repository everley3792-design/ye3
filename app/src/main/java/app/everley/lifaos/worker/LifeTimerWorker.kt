// File: app/src/main/java/app/everley/lifaos/worker/LifeTimerWorker.kt
package app.everley.lifaos.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** 生活計時卡時間到：主要靠準時的鬧鐘（[LifeTimerReceiver]），這個背景工作是備案，手機重開機之後也還在。 */
class LifeTimerWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        LifeTimerReceiver.ring(applicationContext)
        return Result.success()
    }

    companion object {
        private const val PREFIX = "lifa_life_timer_"

        fun schedule(context: Context, id: String, endAtMs: Long) {
            Sharp.set(context, endAtMs + 300, LifeTimerReceiver.intent(context, id))
            val delay = (endAtMs - System.currentTimeMillis()).coerceAtLeast(0) + 20_000
            val req = OneTimeWorkRequestBuilder<LifeTimerWorker>().setInitialDelay(delay, TimeUnit.MILLISECONDS).build()
            WorkManager.getInstance(context).enqueueUniqueWork(PREFIX + id, ExistingWorkPolicy.REPLACE, req)
        }

        fun cancel(context: Context, id: String) {
            Sharp.cancel(context, LifeTimerReceiver.intent(context, id))
            WorkManager.getInstance(context).cancelUniqueWork(PREFIX + id)
        }
    }
}
