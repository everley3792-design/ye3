// File: app/src/main/java/app/everley/lifaos/audio/Scribe.kt
package app.everley.lifaos.audio

import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

/** 把錄好的聲音轉成文字：全部在手機裡做，不上傳。需要 Android 13 以上和手機裝好的離線語音辨識。 */
object Scribe {
    fun ok(c: Context): Boolean = Build.VERSION.SDK_INT >= 33 && Ear.smart(c) && Ear.allowed(c)

    suspend fun read(c: Context, ref: String): String? {
        if (Build.VERSION.SDK_INT < 33) return null
        val src = VoiceNotes.file(ref); if (!src.exists()) return null
        val pcm = File(c.cacheDir, "scribe.pcm"); val rate = withContext(Dispatchers.IO) { runCatching { decode(src, pcm) }.getOrNull() } ?: return null
        return try { withContext(Dispatchers.Main) { listen(c, pcm, rate) } } finally { pcm.delete() }
    }

    /** m4a → 單聲道 16 位元 PCM，回傳取樣率 */
    private fun decode(src: File, out: File): Int {
        val ex = MediaExtractor(); ex.setDataSource(src.path); val i = (0 until ex.trackCount).first { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/") }; val f = ex.getTrackFormat(i); ex.selectTrack(i)
        var rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); var ch = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT); val codec = MediaCodec.createDecoderByType(f.getString(MediaFormat.KEY_MIME)!!); codec.configure(f, null, null, 0); codec.start(); val info = MediaCodec.BufferInfo(); var end = false
        out.outputStream().buffered().use { o ->
            while (true) {
                if (!end) { val k = codec.dequeueInputBuffer(10_000); if (k >= 0) { val n = ex.readSampleData(codec.getInputBuffer(k)!!, 0); if (n < 0) { codec.queueInputBuffer(k, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); end = true } else { codec.queueInputBuffer(k, 0, n, ex.sampleTime, 0); ex.advance() } } }
                val k = codec.dequeueOutputBuffer(info, 10_000)
                if (k == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { rate = codec.outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE); ch = codec.outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT) }
                else if (k >= 0) { val b = codec.getOutputBuffer(k)!!; val a = ByteArray(info.size); b.position(info.offset); b.get(a); if (ch <= 1) o.write(a) else { var j = 0; while (j + 1 < a.size) { o.write(a, j, 2); j += 2 * ch } }; codec.releaseOutputBuffer(k, false); if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break }
            }
        }
        codec.stop(); codec.release(); ex.release(); return rate
    }

    private suspend fun listen(c: Context, pcm: File, rate: Int): String? {
        if (Build.VERSION.SDK_INT < 33) return null
        val out = CompletableDeferred<String?>(); val r = runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(c) }.getOrNull() ?: return null; var best = ""
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(b: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(v: Float) = Unit
            override fun onBufferReceived(b: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onError(e: Int) { out.complete(best.ifBlank { null }) }
            override fun onResults(b: Bundle?) { out.complete(b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.ifBlank { null } ?: best.ifBlank { null }) }
            override fun onPartialResults(b: Bundle?) { b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf { it.length >= best.length }?.let { best = it } }
            override fun onEvent(t: Int, b: Bundle?) = Unit
        })
        val fd = ParcelFileDescriptor.open(pcm, ParcelFileDescriptor.MODE_READ_ONLY)
        return try {
            r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (app.everley.lifaos.ui.i18n.Lang.en) "en-US" else "zh-TW").putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, fd).putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1).putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT).putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, rate))
            withTimeoutOrNull(60_000) { out.await() }
        } catch (_: Exception) { null } finally { runCatching { fd.close() }; runCatching { r.cancel(); r.destroy() } }
    }
}
