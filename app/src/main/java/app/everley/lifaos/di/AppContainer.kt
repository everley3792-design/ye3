// File: app/src/main/java/app/everley/lifaos/di/AppContainer.kt
package app.everley.lifaos.di

import android.content.Context
import app.everley.lifaos.data.backup.BackupManager
import app.everley.lifaos.data.local.LifaDatabase
import app.everley.lifaos.data.preferences.UserPrefsDataStore
import app.everley.lifaos.data.repository.LifaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** 手動依賴注入容器（不引入 Hilt，減少編譯變數）。整個 App 只有一份。 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: LifaDatabase = LifaDatabase.get(appContext)
    val prefs: UserPrefsDataStore = UserPrefsDataStore(appContext)
    val repository: LifaRepository = LifaRepository(database, prefs)
    val backup: BackupManager = BackupManager(appContext, repository)
    /** 跟著 App 存活的背景範圍（啟動資料整理、排程） */
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
