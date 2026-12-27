// File: app/src/main/java/app/everley/lifaos/audio/HerVoice.kt
package app.everley.lifaos.audio

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

/**
 * 電話裡她的聲音。有錄音包就放錄音，沒有就用手機內建的中文語音（離線），再沒有就只出字幕和小小的說話聲。
 */
object HerVoice {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var gate: CompletableDeferred<Unit>? = null
    private val _speaking = MutableStateFlow(false)
    val speaking: StateFlow<Boolean> = _speaking
    val hasVoice: Boolean get() = ready
    var pitch = 1.08f; var rate = 0.9f

    private fun p(c: Context) = c.getSharedPreferences("lifa_hervoice", Context.MODE_PRIVATE)
    private var spoken: Locale = Locale.TAIWAN
    fun load(c: Context) { pitch = p(c).getFloat("pitch", 1.08f); rate = p(c).getFloat("rate", 0.9f) }
    fun keep(c: Context) { p(c).edit().putFloat("pitch", pitch).putFloat("rate", rate).apply() }

    suspend fun open(c: Context): Boolean {
        load(c)
        if (ready) return true
        val ok = CompletableDeferred<Boolean>()
        val t = TextToSpeech(c.applicationContext) { s -> ok.complete(s == TextToSpeech.SUCCESS) }
        tts = t
        if (withTimeoutOrNull(4000) { ok.await() } != true) return false
        val lang = runCatching { t.setLanguage(Locale.TAIWAN) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (lang < TextToSpeech.LANG_AVAILABLE && runCatching { t.setLanguage(Locale.CHINESE) }.getOrDefault(-2) < TextToSpeech.LANG_AVAILABLE) return false
        // 能離線、品質好一點、聽起來比較柔的那一個
        runCatching { t.voices?.filter { it.locale.language == "zh" && it.locale.country == "TW" && !it.isNetworkConnectionRequired }?.maxByOrNull { it.quality * 10 + (if ("female" in it.name || it.name.endsWith("ctc-local") || it.name.contains("tw-x-ctc")) 5 else 0) }?.let { t.voice = it } }
        runCatching { t.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()) }
        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) { _speaking.value = true }
            override fun onDone(id: String?) { _speaking.value = false; gate?.complete(Unit) }
            @Deprecated("Deprecated in Java") override fun onError(id: String?) { _speaking.value = false; gate?.complete(Unit) }
        })
        ready = true
        return true
    }

    /** 說完才回來。clip 是錄音包裡的那一段。動作（括號裡的）不唸出來。 */
    suspend fun say(c: Context, text: String, clip: String = "", soft: Float = 1f) {
        val clean = app.everley.lifaos.ui.i18n.Lang.t(text).replace(Regex("（.*?）|\\(.*?\\)"), "").replace("……", "，").replace("…", "，").trim(' ', '，', '。')
        if (clip.isNotBlank()) {
            _speaking.value = true
            if (VoiceNotes.toggle(clip, soft)) { delay(200); var n = 0; while (VoiceNotes.playing.value == clip && n++ < 1200) delay(80); _speaking.value = false; return }
            _speaking.value = false
        }
        if (clean.isBlank()) { delay(1400); return }
        val t = tts
        if (!ready || t == null) { _speaking.value = true; Voices.say("霖蘅", clean, max = 14); delay(600L + clean.length * 170L); _speaking.value = false; return }
        val g = CompletableDeferred<Unit>(); gate = g
        val tongue = if (app.everley.lifaos.ui.i18n.Lang.hasHan(clean)) Locale.TAIWAN else Locale.UK
        if (tongue != spoken) runCatching { if (tongue == Locale.UK) { t.setLanguage(Locale.UK); spoken = tongue } else { t.setLanguage(Locale.TAIWAN); spoken = tongue } }
        t.setPitch(pitch); t.setSpeechRate(rate * (if (soft < 0.9f) 0.88f else 1f))
        t.speak(clean, TextToSpeech.QUEUE_FLUSH, android.os.Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, soft) }, "her")
        withTimeoutOrNull(2500L + clean.length * 420L) { g.await() }
        _speaking.value = false
    }
    fun stop() { runCatching { tts?.stop() }; VoiceNotes.stopPlay(); _speaking.value = false; gate?.complete(Unit) }
}
