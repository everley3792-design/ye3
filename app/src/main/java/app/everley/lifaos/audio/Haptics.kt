// File: app/src/main/java/app/everley/lifaos/audio/Haptics.kt
package app.everley.lifaos.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 輕柔震動回饋。設定裡關掉就完全不震。 */
object Haptics {
    @Volatile var enabled: Boolean = true

    private fun vibrator(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        else @Suppress("DEPRECATION") (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)

    private fun buzz(context: Context, ms: Long, amplitude: Int) {
        if (!enabled) return
        val v = vibrator(context) ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) v.vibrate(VibrationEffect.createOneShot(ms, amplitude))
            else @Suppress("DEPRECATION") v.vibrate(ms)
        }
    }

    fun tap(context: Context) = buzz(context, 12, 60)
    fun stamp(context: Context) = buzz(context, 28, 140)
    fun success(context: Context) {
        if (!enabled) return
        val v = vibrator(context) ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 18, 60, 30), intArrayOf(0, 90, 0, 150), -1))
            else @Suppress("DEPRECATION") v.vibrate(longArrayOf(0, 18, 60, 30), -1)
        }
    }
}
