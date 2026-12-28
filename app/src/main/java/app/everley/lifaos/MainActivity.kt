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
import androidx.lifecycle.repeatOnLifecycle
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
    private lateinit var pad: app.everley.lifaos.ui.pad.PadFocus

    override fun onCreate(savedInstanceState: Bundle?) {
        // 下面的導覽列整條透明，紙的花紋一路鋪到底；字和圖示的深淺由 BarsTone 決定。
        // Android 7 的圖示只有白色，墊一層半透明的深色才看得到
        val clear = android.graphics.Color.TRANSPARENT
        enableEdgeToEdge(
            androidx.activity.SystemBarStyle.auto(clear, clear),
            if (Build.VERSION.SDK_INT >= 26) androidx.activity.SystemBarStyle.auto(clear, clear) else androidx.activity.SystemBarStyle.dark(0x801B1B1B.toInt()),
        )
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        app.everley.lifaos.ui.art.IconArt.warmUp(this)
        app.everley.lifaos.ui.art.HeroArt.warmUp(this)
        super.onCreate(savedInstanceState)
        app.everley.lifaos.util.StartClock.watch(this); app.everley.lifaos.util.Pace.watch(this)
        // 旁邊的音量鍵直接調媒體音量，App 的聲音都接在那裡
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        // 音效等第一個畫面出來之後再讀，不跟開啟動畫搶
        window.decorView.postDelayed({ SoundFx.warmUp() }, 900)
        preferHighRefresh()
        pad = app.everley.lifaos.ui.pad.PadFocus(this).also { it.attach() }
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val prefs by vm.prefs.collectAsStateWithLifecycle()
            LaunchedEffect(prefs.hideRecents) { hideFromRecents(prefs.hideRecents) }
            LaunchedEffect(prefs.padSwap, prefs.anim) { app.everley.lifaos.ui.pad.PadBus.swapAB = prefs.padSwap; app.everley.lifaos.ui.pad.PadBus.motion = prefs.anim }
            QuickHide(prefs.quickHide) { app.everley.lifaos.audio.VoiceNotes.stopPlay(); app.everley.lifaos.audio.Speak.stop(); vm.lockHaven(); moveTaskToBack(true) }
            LifaTheme(mode = prefs.theme, lowStim = prefs.lowStim, fontScale = prefs.fontScale, anim = prefs.anim) {
                app.everley.lifaos.ui.components.BarsTone(LifaTheme.colors.isDark)
                NotificationPermissionOnce(prefs.onboarded)
                val host: @Composable () -> Unit = { LifaNavHost(vm, pendingRoute.value, onRouteHandled = { pendingRoute.value = null }) }
                if (prefs.lockAll) app.everley.lifaos.ui.components.PaperBackground { app.everley.lifaos.ui.screens.safe.PinGate(vm, host) } else host()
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

    /** 最近使用的畫面不留縮圖。Android 13 以上不影響平常截圖；更舊的系統會連截圖一起關掉。 */
    private fun hideFromRecents(on: Boolean) {
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(!on)
        else if (on) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE) else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
    }

    private var leftAt = 0L
    override fun onStop() { super.onStop(); leftAt = android.os.SystemClock.elapsedRealtime(); app.everley.lifaos.audio.Soundscape.front(false); app.everley.lifaos.ui.components.Drafts.flush(); app.everley.lifaos.util.Pace.save(this) }
    override fun onStart() {
        super.onStart()
        app.everley.lifaos.audio.Soundscape.front(true)
        val p = vm.prefs.value
        if (leftAt > 0 && p.lockEnabled && !isChangingConfigurations && android.os.SystemClock.elapsedRealtime() - leftAt > p.relockMin * 60_000L) vm.lockHaven()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        vm.onResume()
        pad.resume()
    }

    override fun onPause() { pad.pause(); super.onPause() }

    /** 畫面自己沒有用到的手把按鍵，交給 PadFocus（A 確認、B 返回、Y 工具輪、X 避難、L／R 換分頁）。 */
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean = pad.grab(event) || super.dispatchKeyEvent(event) || pad.onKey(window.decorView, event)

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
            "app.everley.lifaos.action.SAY" -> "say"
            else -> ""
        }
        val target = route.ifBlank { fromAction }
        if (target.isNotBlank()) pendingRoute.value = target
    }
}

/** 把手機翻面蓋著，或搖一搖，就馬上回到桌面並重新上鎖。 */
@Composable
private fun QuickHide(mode: String, onHide: () -> Unit) {
    val context = LocalContext.current
    val hide by androidx.compose.runtime.rememberUpdatedState(onHide)
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(mode, owner) {
        if (mode == "off") return@LaunchedEffect
        val sm = context.getSystemService(android.content.Context.SENSOR_SERVICE) as? android.hardware.SensorManager ?: return@LaunchedEffect
        val acc = sm.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER) ?: return@LaunchedEffect
        owner.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            var down = 0L; var hits = 0; var lastHit = 0L; var up = false
            val l = object : android.hardware.SensorEventListener {
                override fun onAccuracyChanged(s: android.hardware.Sensor?, a: Int) = Unit
                override fun onSensorChanged(e: android.hardware.SensorEvent) {
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (mode == "flip") {
                        if (e.values[2] > 4f) up = true
                        // 要先正面朝上看過，再蓋下去 0.5 秒才算，避免躺著用手機時誤觸
                        if (up && e.values[2] < -8.5f) { if (down == 0L) down = now else if (now - down > 500) { up = false; down = 0; hide() } } else down = 0
                    } else {
                        val g = kotlin.math.sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2]) / 9.81f
                        if (g > 2.6f && now - lastHit > 120) { hits = if (now - lastHit < 700) hits + 1 else 1; lastHit = now; if (hits >= 4) { hits = 0; hide() } }
                    }
                }
            }
            sm.registerListener(l, acc, android.hardware.SensorManager.SENSOR_DELAY_UI)
            try { kotlinx.coroutines.awaitCancellation() } finally { sm.unregisterListener(l) }
        }
    }
}

/** Android 13 以上第一次打開時問一次通知權限（計時器、肯定語、毛孩提醒都需要）。 */
@Composable
private fun NotificationPermissionOnce(ready: Boolean) {
    // 第一次打開：先說完歡迎，再問權限，一次只出現一件事
    val talking by app.everley.lifaos.ui.components.LifaMessenger.talking.collectAsStateWithLifecycle(); if (!ready || talking) return
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1200)
        val prefs = context.getSharedPreferences("lifa_nav", android.content.Context.MODE_PRIVATE)
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!granted && !prefs.getBoolean("asked_notif", false)) {
            prefs.edit().putBoolean("asked_notif", true).apply()
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
