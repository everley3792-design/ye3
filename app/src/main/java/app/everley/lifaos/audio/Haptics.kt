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

    /** 手機有內建的細緻觸感就用內建的（清脆、短），沒有再退回一般震動。 */
    private fun crisp(context: Context, effect: Int, ms: Long, amplitude: Int) {
        if (!enabled) return
        val v = vibrator(context) ?: return
        if (!v.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) runCatching { v.vibrate(VibrationEffect.createPredefined(effect)) } else buzz(context, ms, amplitude)
    }

    /** 切分頁、滑過一格 */
    fun tick(context: Context) = crisp(context, 2 /* EFFECT_TICK */, 8, 40)
    fun tap(context: Context) = crisp(context, 0 /* EFFECT_CLICK */, 12, 60)
    fun stamp(context: Context) = crisp(context, 5 /* EFFECT_HEAVY_CLICK */, 28, 140)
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
