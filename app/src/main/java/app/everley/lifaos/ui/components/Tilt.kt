// File: app/src/main/java/app/everley/lifaos/ui/components/Tilt.kt
package app.everley.lifaos.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/** 手機歪向哪一邊：x 往右是正、y 往下是正，直立拿著大約是 (0, 1)。 */
class TiltState { var x by mutableFloatStateOf(0f); var y by mutableFloatStateOf(1f); /** 搖了多用力（1 是平常） */ var force = 1f }

/** 讀加速度感應器，只有畫面開著的時候。低刺激模式不讀，永遠是直立。onShake：用力搖了一下。 */
@Composable
fun rememberTilt(on: Boolean = true, onShake: ((Float) -> Unit)? = null): TiltState {
    val c = LocalContext.current
    val st = remember { TiltState() }
    val shake by rememberUpdatedState(onShake)
    val go = on && LifaTheme.motion.enabled
    androidx.lifecycle.compose.LifecycleResumeEffect(go) {
        val m = c.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val s = m?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var last = 0L
        val l = object : SensorEventListener {
            override fun onAccuracyChanged(a: Sensor?, b: Int) = Unit
            override fun onSensorChanged(e: SensorEvent) {
                val k = 0.18f
                st.x += (-e.values[0] / 9.81f - st.x) * k; st.y += (e.values[1] / 9.81f - st.y) * k
                val f = sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2]) / 9.81f
                st.force = f
                val now = android.os.SystemClock.uptimeMillis()
                if (f > 2.1f && now - last > 420) { last = now; shake?.invoke(f) }
            }
        }
        if (go && m != null && s != null) m.registerListener(l, s, SensorManager.SENSOR_DELAY_GAME)
        onPauseOrDispose { m?.unregisterListener(l) }
    }
    return st
}
