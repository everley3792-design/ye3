// File: app/src/main/java/app/everley/lifaos/audio/Speak.kt
package app.everley.lifaos.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Locale

/** 朗讀：用手機內建的文字轉語音，不連網。沒有裝語音時會說一聲，不會當掉。 */
object Speak {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var broken = false
    private var wait: (() -> Unit)? = null
    /** 英式還是美式 */
    @Volatile var uk = false

    private fun with(context: Context, onFail: () -> Unit, go: (TextToSpeech) -> Unit) {
        if (broken) { onFail(); return }
        val t = tts; if (t != null && ready) { go(t); return }
        wait = { tts?.let(go) }; if (t != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            val e = tts
            if (status == TextToSpeech.SUCCESS && e != null) { ready = true; e.setOnUtteranceProgressListener(ears); wait?.invoke() } else { broken = true; onFail() }
            wait = null
        }
    }
    private fun lang(e: TextToSpeech, l: Locale): Boolean = runCatching { e.setLanguage(l) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED) >= TextToSpeech.LANG_AVAILABLE

    /** rate 不寫就是平常的速度；british 不寫就照設定 */
    fun say(context: Context, text: String, slow: Boolean = false, onFail: () -> Unit = {}) = say(context, text, if (slow) 0.6f else 0.9f, uk, onFail)
    fun say(context: Context, text: String, rate: Float, british: Boolean, onFail: () -> Unit = {}) = with(context, onFail) { e -> _at.value = -1; if (lang(e, if (british) Locale.UK else Locale.US) || lang(e, Locale.ENGLISH)) { e.setSpeechRate(rate); e.speak(text, TextToSpeech.QUEUE_FLUSH, null, "lifa") } else onFail() }

    // ───────── 一句一句唸一整段（書架） ─────────
    private val _at = MutableStateFlow(-1)
    /** 現在唸到第幾句；-1 是沒有在唸 */
    val at: kotlinx.coroutines.flow.StateFlow<Int> = _at
    @Volatile private var total = 0; @Volatile private var onEnd: (() -> Unit)? = null
    private val ears = object : UtteranceProgressListener() {
        override fun onStart(id: String?) { id?.removePrefix("r")?.toIntOrNull()?.let { if (id.startsWith("r")) _at.value = it } }
        override fun onDone(id: String?) { if (id == "shape") { shaped?.invoke(true); return }; if (id == "r${total - 1}") { _at.value = -1; onEnd?.let { android.os.Handler(android.os.Looper.getMainLooper()).post(it) } } }
        @Deprecated("Deprecated in Java") override fun onError(id: String?) { if (id == "shape") { shaped?.invoke(false); return }; _at.value = -1 }
    }
    /** 中文還是英文看哪一種字比較多 */
    fun read(context: Context, lines: List<String>, rate: Float, from: Int = 0, onFail: () -> Unit = {}, end: () -> Unit) = with(context, onFail) { e ->
        val all = lines.joinToString("").take(2000); val zh = all.count { it in '\u4e00'..'\u9fff' } * 3 > all.count { it.isLetter() }
        if (lang(e, if (zh) Locale.TAIWAN else if (uk) Locale.UK else Locale.US) || lang(e, if (zh) Locale.CHINESE else Locale.ENGLISH)) { e.stop(); e.setSpeechRate(rate); total = lines.size; onEnd = end; lines.drop(from).forEachIndexed { i, s -> e.speak(s, if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, "r${i + from}") } } else onFail()
    }

    /** 唸出來的聲音長什麼樣子：唸成檔案再量大小聲，給跟讀對照用；做不到就回空的 */
    suspend fun shape(context: Context, text: String, british: Boolean, bars: Int = 72): List<Float> {
        val f = java.io.File(context.cacheDir, "say_shape.wav"); f.delete(); val done = kotlinx.coroutines.CompletableDeferred<Boolean>(); shaped = { done.complete(it) }
        with(context, { done.complete(false) }) { e -> if (lang(e, if (british) Locale.UK else Locale.US) || lang(e, Locale.ENGLISH)) { e.setSpeechRate(0.9f); if (e.synthesizeToFile(text, null, f, "shape") != TextToSpeech.SUCCESS) done.complete(false) } else done.complete(false) }
        if (kotlinx.coroutines.withTimeoutOrNull(6000) { done.await() } != true) return emptyList()
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { wav(f.readBytes(), bars) }.getOrDefault(emptyList()).also { f.delete() } }
    }
    private fun wav(b: ByteArray, bars: Int): List<Float> {
        var at = 12; while (at + 8 < b.size && String(b, at, 4, Charsets.US_ASCII) != "data") { val n = (b[at + 4].toInt() and 255) or (b[at + 5].toInt() and 255 shl 8) or (b[at + 6].toInt() and 255 shl 16) or (b[at + 7].toInt() and 255 shl 24); if (n < 0) return emptyList(); at += 8 + n }
        at += 8; val n = (b.size - at) / 2; if (n < bars * 4) return emptyList(); val each = n / bars
        val l = List(bars) { k -> var s = 0.0; for (i in 0 until each) { val o = at + (k * each + i) * 2; val v = ((b[o + 1].toInt() shl 8) or (b[o].toInt() and 255)).toDouble(); s += v * v }; kotlin.math.sqrt(s / each).toFloat() }; val top = l.max().coerceAtLeast(1f); return l.map { (it / top).coerceIn(0f, 1f) }
    }
    @Volatile private var shaped: ((Boolean) -> Unit)? = null

    fun stop() { onEnd = null; _at.value = -1; runCatching { tts?.stop() } }

    /** 重新打開 App 後再試一次（可能剛去系統設定下載好語音）。 */
    fun retry() { if (broken) { runCatching { tts?.shutdown() }; tts = null; ready = false; broken = false } }
}
