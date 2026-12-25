// File: app/src/main/java/app/everley/lifaos/audio/Speak.kt
package app.everley.lifaos.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/** 英文朗讀：用手機內建的文字轉語音，不連網。沒有裝英文語音時會說一聲，不會當掉。 */
object Speak {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var broken = false
    private var wait: Pair<String, Float>? = null

    fun say(context: Context, text: String, slow: Boolean = false, onFail: () -> Unit = {}) {
        val rate = if (slow) 0.6f else 0.9f
        if (broken) { onFail(); return }
        val t = tts
        if (t != null && ready) { t.setSpeechRate(rate); t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "lifa"); return }
        wait = text to rate
        if (t != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            val e = tts
            val ok = status == TextToSpeech.SUCCESS && e != null && runCatching { e.setLanguage(Locale.US) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED) >= TextToSpeech.LANG_AVAILABLE
            if (ok && e != null) {
                ready = true
                wait?.let { (s, r) -> e.setSpeechRate(r); e.speak(s, TextToSpeech.QUEUE_FLUSH, null, "lifa") }
            } else { broken = true; onFail() }
            wait = null
        }
    }

    fun stop() { runCatching { tts?.stop() } }

    /** 重新打開 App 後再試一次（可能剛去系統設定下載好語音）。 */
    fun retry() { if (broken) { runCatching { tts?.shutdown() }; tts = null; ready = false; broken = false } }
}
