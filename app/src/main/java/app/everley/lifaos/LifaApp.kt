// File: app/src/main/java/app/everley/lifaos/LifaApp.kt
package app.everley.lifaos

import app.everley.lifaos.data.local.seed.ContentPackV6
import android.app.Application
import android.content.Context
import app.everley.lifaos.di.AppContainer
import app.everley.lifaos.worker.LifaNotifications
import app.everley.lifaos.worker.WorkScheduler
import kotlinx.coroutines.launch

/**
 * Application：建立依賴容器、通知頻道，啟動時做一次跨日整理並排好背景工作。
 * 第一次啟動（或內容包更新）時，把網頁版 v6 內容包合併進資料庫。
 */
class LifaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        LifaNotifications.ensureChannels(this)
        container.appScope.launch {
            container.repository.bootstrap()
            ContentPackV6.apply(this@LifaApp, container.database)
            WorkScheduler.scheduleAll(this@LifaApp, container.prefs.current())
        }
    }

    companion object {
        fun container(context: Context): AppContainer = (context.applicationContext as LifaApp).container
    }
}
