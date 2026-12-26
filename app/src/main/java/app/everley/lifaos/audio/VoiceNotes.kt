// File: app/src/main/java/app/everley/lifaos/audio/VoiceNotes.kt
package app.everley.lifaos.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/** 聲音筆記：錄音與播放。檔案只放在 App 內部空間，資料表裡存 voice:檔名。 */
object VoiceNotes {
    private lateinit var app: Context
    fun init(c: Context) { app = c.applicationContext }

    val dir: File get() = File(app.filesDir, "voice").apply { mkdirs() }
    fun file(ref: String): File = File(dir, ref.removePrefix("voice:").replace(Regex("[^A-Za-z0-9._-]"), ""))

    private var rec: MediaRecorder? = null
    private var out: File? = null
    private var t0 = 0L
    /** 一段最多錄多久。 */
    const val LIMIT_MS = 10 * 60 * 1000L
    /** 離開畫面或錄滿時先收好的那一段，等人決定要留還是不要。 */
    private var held: Pair<String, Int>? = null
    private var player: MediaPlayer? = null
    private val _recording = MutableStateFlow(false)
    val recording: StateFlow<Boolean> = _recording
    private val _playing = MutableStateFlow("")
    val playing: StateFlow<String> = _playing

    /** 目前的音量 0..1，給錄音時的波紋用。 */
    fun level(): Float = runCatching { ((rec?.maxAmplitude ?: 0) / 12000f).coerceIn(0f, 1f) }.getOrDefault(0f)
    fun elapsedMs(): Long = held?.let { it.second * 1000L } ?: if (_recording.value) (SystemClock.elapsedRealtime() - t0).coerceAtMost(LIMIT_MS) else 0L
    /** 麥克風已經停了，等人按「收好」或「不要這段」。 */
    val waiting: Boolean get() = held != null

    fun start(): Boolean {
        stopPlay()
        if (_recording.value) return true
        val f = File(dir, TimeUtil.newId("v") + ".m4a")
        @Suppress("DEPRECATION") val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(app) else MediaRecorder()
        return runCatching {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44100); r.setAudioEncodingBitRate(96_000); r.setAudioChannels(1)
            r.setMaxDuration(LIMIT_MS.toInt() + 3000)
            r.setOutputFile(f.path)
            r.prepare(); r.start()
            rec = r; out = f; t0 = SystemClock.elapsedRealtime(); _recording.value = true
            true
        }.getOrElse { runCatching { r.release() }; f.delete(); false }
    }

    /** 離開這一頁、切到別的 App、或錄滿十分鐘：麥克風馬上停，錄到的先留著。 */
    fun hold() {
        if (rec == null) return
        val got = finish()
        held = got
        _recording.value = got != null
    }

    /** 回傳（voice:檔名, 秒數）；太短（不到一秒）就當作沒錄。 */
    fun stop(): Pair<String, Int>? {
        val got = held ?: finish()
        held = null; _recording.value = false
        return got
    }

    private fun finish(): Pair<String, Int>? {
        val r = rec ?: return null
        val f = out ?: return null
        val sec = ((SystemClock.elapsedRealtime() - t0).coerceAtMost(LIMIT_MS) / 1000).toInt()
        val ok = runCatching { r.stop() }.isSuccess
        runCatching { r.release() }
        rec = null; out = null
        if (!ok || sec < 1) { f.delete(); return null }
        return "voice:${f.name}" to sec
    }

    fun cancel() { val f = out ?: held?.let { file(it.first) }; runCatching { rec?.stop() }; runCatching { rec?.release() }; rec = null; out = null; held = null; _recording.value = false; f?.delete() }

    /** volume：睡前那一段放小聲一點。 */
    fun toggle(ref: String, volume: Float = 1f): Boolean {
        if (_playing.value == ref) { stopPlay(); return true }
        stopPlay()
        val f = file(ref)
        if (!f.exists()) return false
        return runCatching {
            player = MediaPlayer().apply { setAudioAttributes(SoundFx.attrs(music = true)); setDataSource(f.path); setOnCompletionListener { stopPlay() }; prepare(); setVolume(volume, volume); start() }
            _playing.value = ref; true
        }.getOrElse { stopPlay(); false }
    }

    fun progress(): Float = runCatching { player?.let { if (it.duration > 0) it.currentPosition.toFloat() / it.duration else 0f } ?: 0f }.getOrDefault(0f)
    /** 現在播到第幾毫秒；跳到某一個地方 */
    fun position(): Int = runCatching { player?.currentPosition ?: 0 }.getOrDefault(0)
    fun seek(ms: Int) { runCatching { player?.seekTo(ms.coerceAtLeast(0)) } }
    fun stopPlay() { runCatching { player?.stop() }; runCatching { player?.release() }; player = null; _playing.value = "" }
}
