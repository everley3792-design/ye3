// File: app/src/main/java/app/everley/lifaos/audio/Ear.kt
package app.everley.lifaos.audio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.coroutineContext
import kotlin.math.sqrt

/**
 * 講電話時的耳朵：聽得出你開始講、講完了，所以她會等你。
 * 聲音只在手機裡即時判斷大小聲，不存檔、不上傳；手機有裝離線辨識的話，也能聽懂幾個關鍵字。
 */
object Ear {
    private val _level = MutableStateFlow(0f)
    /** 你現在多大聲（0～1），畫面上的聲波用 */
    val level: StateFlow<Float> = _level
    fun allowed(c: Context) = ContextCompat.checkSelfPermission(c, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    fun smart(c: Context): Boolean = Build.VERSION.SDK_INT >= 33 && runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(c) }.getOrDefault(false)

    /** @return null：你沒有出聲；空字串：有講話但沒聽懂；其他：聽到的字 */
    suspend fun listen(c: Context, waitMs: Long = 9000, maxMs: Long = 45_000): String? {
        if (!allowed(c)) return null
        if (smart(c)) recognize(c, waitMs, maxMs)?.let { return it.takeIf { s -> s != NONE } }
        return hear(waitMs, maxMs)
    }

    private const val NONE = "\u0000"
    private suspend fun recognize(c: Context, waitMs: Long, maxMs: Long): String? = withContext(Dispatchers.Main) {
        val out = CompletableDeferred<String?>()
        if (Build.VERSION.SDK_INT < 33) return@withContext null
        val r = runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(c) }.getOrNull() ?: return@withContext null
        r.setRecognitionListener(object : RecognitionListener {
            var spoke = false
            override fun onReadyForSpeech(b: Bundle?) = Unit
            override fun onBeginningOfSpeech() { spoke = true }
            override fun onRmsChanged(v: Float) { _level.value = ((v + 2f) / 12f).coerceIn(0f, 1f) }
            override fun onBufferReceived(b: ByteArray?) = Unit
            override fun onEndOfSpeech() { _level.value = 0f }
            override fun onError(e: Int) { out.complete(when (e) { SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> NONE; SpeechRecognizer.ERROR_NO_MATCH -> if (spoke) "" else NONE; else -> null }) }
            override fun onResults(b: Bundle?) { out.complete(b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()) }
            override fun onPartialResults(b: Bundle?) = Unit
            override fun onEvent(t: Int, b: Bundle?) = Unit
        })
        try {
            r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (app.everley.lifaos.ui.i18n.Lang.en) "en-US" else "zh-TW").putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1300L))
            withTimeoutOrNull(waitMs + maxMs) { out.await() }
        } catch (_: Exception) { null } finally { _level.value = 0f; runCatching { r.cancel(); r.destroy() } }
    }

    /** 按住說話：一邊講一邊把聽到的字送回來；放開手就收尾。手機沒有語音輸入的話回傳 false。 */
    class Talk internal constructor(private val r: SpeechRecognizer) { fun done() { runCatching { r.stopListening() } }; fun drop() { runCatching { r.cancel(); r.destroy() }; _level.value = 0f } }
    fun talk(c: Context, onText: (String) -> Unit, onEnd: (String?) -> Unit): Talk? {
        if (!allowed(c) || !SpeechRecognizer.isRecognitionAvailable(c)) return null
        val r = runCatching { if (smart(c) && Build.VERSION.SDK_INT >= 33) SpeechRecognizer.createOnDeviceSpeechRecognizer(c) else SpeechRecognizer.createSpeechRecognizer(c) }.getOrNull() ?: return null
        val t = Talk(r)
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(b: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(v: Float) { _level.value = ((v + 2f) / 12f).coerceIn(0f, 1f) }
            override fun onBufferReceived(b: ByteArray?) = Unit
            override fun onEndOfSpeech() { _level.value = 0f }
            override fun onError(e: Int) { t.drop(); onEnd(if (e == SpeechRecognizer.ERROR_NO_MATCH || e == SpeechRecognizer.ERROR_SPEECH_TIMEOUT || e == SpeechRecognizer.ERROR_CLIENT) "" else null) }
            override fun onResults(b: Bundle?) { val s = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty(); t.drop(); onEnd(s) }
            override fun onPartialResults(b: Bundle?) { b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf { it.isNotBlank() }?.let(onText) }
            override fun onEvent(t: Int, b: Bundle?) = Unit
        })
        return runCatching { r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (app.everley.lifaos.ui.i18n.Lang.en) "en-US" else "zh-TW").putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true).putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 4000L)); t }.getOrElse { t.drop(); null }
    }

    @SuppressLint("MissingPermission")
    private suspend fun hear(waitMs: Long, maxMs: Long): String? = withContext(Dispatchers.IO) {
        val rate = 16_000
        val n = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(3200)
        val rec = runCatching { AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, n * 2) }.getOrNull()?.takeIf { it.state == AudioRecord.STATE_INITIALIZED } ?: return@withContext null
        try {
            rec.startRecording()
            val b = ShortArray(800)
            var floor = 0f; var k = 0; var loud = 0; var hush = 0L; var spoke = false
            val t0 = System.currentTimeMillis()
            while (coroutineContext.isActive) {
                val got = rec.read(b, 0, b.size); if (got <= 0) break
                var s = 0.0; for (i in 0 until got) s += b[i].toDouble() * b[i]
                val rms = sqrt(s / got).toFloat(); k++
                if (k <= 6) { floor = if (k == 1) rms else (floor * 0.7f + rms * 0.3f); continue }
                val gate = maxOf(floor * 2.6f, 420f)
                _level.value = ((rms - floor) / 3200f).coerceIn(0f, 1f)
                if (rms > gate) { loud++; hush = 0L; if (loud >= 4) spoke = true } else { if (!spoke) { loud = 0; floor = floor * 0.97f + rms * 0.03f } else { if (hush == 0L) hush = System.currentTimeMillis(); if (System.currentTimeMillis() - hush > 1250) return@withContext "" } }
                val t = System.currentTimeMillis() - t0
                if (!spoke && t > waitMs) return@withContext null
                if (t > maxMs) return@withContext if (spoke) "" else null
            }
            null
        } finally { _level.value = 0f; runCatching { rec.stop() }; rec.release() }
    }
}
