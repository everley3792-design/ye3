// File: app/src/main/java/app/everley/lifaos/worker/LifeTimerWorker.kt
package app.everley.lifaos.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.everley.lifaos.LifaApp
import app.everley.lifaos.data.repository.lifeTimersDue
import java.util.concurrent.TimeUnit

/** 生活計時卡時間到：發通知（「泡麵好了」「該收衣服了」）。每張卡各自排一個工作。 */
class LifeTimerWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repo = LifaApp.container(applicationContext).repository
        repo.lifeTimersDue().forEach { t ->
            LifaNotifications.postTimerDone(applicationContext, "${t.name} 時間到了", "${t.workMin} 分鐘到囉，慢慢來就好。", "timers")
        }
        return Result.success()
    }

    companion object {
        private const val PREFIX = "lifa_life_timer_"

        fun schedule(context: Context, id: String, endAtMs: Long) {
            val delay = (endAtMs - System.currentTimeMillis()).coerceAtLeast(0) + 500
            val req = OneTimeWorkRequestBuilder<LifeTimerWorker>().setInitialDelay(delay, TimeUnit.MILLISECONDS).build()
            WorkManager.getInstance(context).enqueueUniqueWork(PREFIX + id, ExistingWorkPolicy.REPLACE, req)
        }

        fun cancel(context: Context, id: String) {
            WorkManager.getInstance(context).cancelUniqueWork(PREFIX + id)
        }
    }
}
