// File: app/src/main/java/app/everley/lifaos/MainActivity.kt
package app.everley.lifaos

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.navigation.LifaNavHost
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.worker.LifaNotifications

/**
 * 唯一的 Activity：全螢幕（edge-to-edge）、依偏好套用主題與低刺激模式，
 * 接住通知／捷徑／小工具帶進來的 action 與路由。
 * 用 FragmentActivity 是為了之後的生物辨識鎖。
 */
class MainActivity : FragmentActivity() {
    private val vm: LifaViewModel by viewModels()
    private val pendingRoute = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        app.everley.lifaos.ui.art.IconArt.warmUp(this)
        app.everley.lifaos.ui.art.HeroArt.warmUp(this)
        super.onCreate(savedInstanceState)
        // 音效等第一個畫面出來之後再合成，不跟開啟動畫搶 CPU
        window.decorView.postDelayed({ SoundFx.warmUp() }, 1800)
        preferHighRefresh()
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val prefs by vm.prefs.collectAsStateWithLifecycle()
            LifaTheme(mode = prefs.theme, lowStim = prefs.lowStim, fontScale = prefs.fontScale) {
                NotificationPermissionOnce()
                LifaNavHost(vm, pendingRoute.value, onRouteHandled = { pendingRoute.value = null })
            }
        }
    }

    /** 螢幕支援 90／120Hz 就用最高的更新率，滑動和動畫會明顯更順。 */
    private fun preferHighRefresh() {
        runCatching {
            @Suppress("DEPRECATION") val d = windowManager.defaultDisplay
            val now = d.mode
            val best = d.supportedModes.filter { it.physicalWidth == now.physicalWidth && it.physicalHeight == now.physicalHeight }.maxByOrNull { it.refreshRate } ?: return
            window.attributes = window.attributes.apply { preferredDisplayModeId = best.modeId }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        vm.onResume()
    }

    /** 把 action／路由換成要打開的 App；有些 action 會順手做一件事（例如直接開起步鐘）。 */
    private fun handleIntent(intent: Intent?) {
        intent ?: return
        val route = intent.getStringExtra(LifaNotifications.EXTRA_ROUTE).orEmpty()
        val fromAction = when (intent.action) {
            LifaNotifications.ACTION_STARTER -> { vm.startStarter(); "timers" }
            LifaNotifications.ACTION_LOW_ENERGY -> { vm.setEnergy(EnergyMode.LOW); "guild" }
            LifaNotifications.ACTION_AFFIRMATION -> "affirm"
            LifaNotifications.ACTION_QUICK_LEDGER -> "wallet"
            LifaNotifications.ACTION_ESCAPE -> "escape"
            LifaNotifications.ACTION_TAROT -> "tarot"
            else -> ""
        }
        val target = route.ifBlank { fromAction }
        if (target.isNotBlank()) pendingRoute.value = target
    }
}

/** Android 13 以上第一次打開時問一次通知權限（計時器、肯定語、毛孩提醒都需要）。 */
@Composable
private fun NotificationPermissionOnce() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("lifa_nav", android.content.Context.MODE_PRIVATE)
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!granted && !prefs.getBoolean("asked_notif", false)) {
            prefs.edit().putBoolean("asked_notif", true).apply()
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
