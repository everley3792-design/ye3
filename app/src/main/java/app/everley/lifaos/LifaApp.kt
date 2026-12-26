// File: app/src/main/java/app/everley/lifaos/LifaApp.kt
package app.everley.lifaos

import app.everley.lifaos.data.local.seed.ContentPack
import android.app.Application
import android.content.Context
import app.everley.lifaos.data.repository.oneSelf
import app.everley.lifaos.data.repository.tidy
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
        app.everley.lifaos.util.CrashNote.install(this)
        app.everley.lifaos.ui.components.PicStore.init(this)
        app.everley.lifaos.audio.VoiceNotes.init(this)
        app.everley.lifaos.audio.Soundscape.init(this)
        app.everley.lifaos.ui.components.Drafts.init(this)
        app.everley.lifaos.data.repository.TeaBook.init(this)
        container = AppContainer(this)
        LifaNotifications.ensureChannels(this)
        container.appScope.launch {
            container.repository.bootstrap()
            val pack = ContentPack.applied(this@LifaApp)
            if (pack in 1 until ContentPack.VERSION) runCatching { container.backup.snapshotTagged("v$pack") }
            ContentPack.apply(this@LifaApp, container.database)
            runCatching { app.everley.lifaos.data.local.seed.PackNext.apply(this@LifaApp, container.repository) }
            runCatching { oneSelf(this@LifaApp, container.repository) }
            runCatching { tidy(this@LifaApp, container.repository) }
            WorkScheduler.scheduleAll(this@LifaApp, container.prefs.current())
            runCatching { app.everley.lifaos.worker.Reminders.reschedule(this@LifaApp) }
        }
    }

    companion object {
        /** 把舊版「另一個艾洛」收掉；開 App 和匯入備份之後都會檢查。 */
        suspend fun oneSelf(context: Context, repo: app.everley.lifaos.data.repository.LifaRepository): Int = repo.oneSelf(context.assets.open("oneself.json").use { it.readBytes().toString(Charsets.UTF_8) })

        /** 兩份內建內容裡重複的合成一件（13.1）。做過一次就不再讀那份原稿；again 是匯入之後再檢查一次。 */
        suspend fun tidy(context: Context, repo: app.everley.lifaos.data.repository.LifaRepository, again: Boolean = false): Int {
            val rec = repo.database.recordDao()
            val mark = rec.getById(app.everley.lifaos.data.repository.TIDY)
            if (mark?.d("v") == "1") { if (!again) return 0; rec.upsert(mark.with("v" to "")) }
            return repo.tidy(app.everley.lifaos.data.content.OverrideBook.load(context), ContentPack.load(context))
        }

        fun container(context: Context): AppContainer = (context.applicationContext as LifaApp).container
    }
}
