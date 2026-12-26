// File: app/src/main/java/app/everley/lifaos/audio/LoopMixer.kt
package app.everley.lifaos.audio

import android.content.Context
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.Process
import android.util.Log
import app.everley.lifaos.data.local.LifaJson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.ByteOrder
import java.util.concurrent.Executors
import kotlin.math.tanh

/**
 * 島上的音樂和環境音：一段先整個解開放在記憶體裡，一直繞圈（接縫淡接，聽不出來）；
 * 全部混在同一條輸出，換曲、換地方都用淡入淡出。
 */
object LoopMixer {
    private const val RATE = 32000
    private const val CHUNK = 1024
    private const val SEAM = 960
    private const val TAG = "LifaSnd"

    private class Pcm(val data: ShortArray, val pre: Int, val len: Int)
    private class Lane(val name: String, val pcm: Pcm) {
        val music = name.startsWith("m_")
        var pos = 0; var lap = false; var gain = 0f
        @Volatile var goal = 1f
    }

    private val lock = Any()
    private val lanes = ArrayList<Lane>()
    private val loader = Executors.newSingleThreadExecutor { r -> Thread({ runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND) }; r.run() }, "lifa-loops").apply { isDaemon = true } }
    @Volatile private var want: Set<String> = emptySet()
    private var thread: Thread? = null
    private var app: Context? = null
    /** 有人在說話、放大獎的時候，音樂先讓一讓 */
    @Volatile var talking = false
    @Volatile private var dipUntil = 0L
    fun dip(ms: Long) { dipUntil = android.os.SystemClock.uptimeMillis() + ms }

    private val _playing = MutableStateFlow<Set<String>>(emptySet())
    val playing: StateFlow<Set<String>> = _playing
    /** 現在這段音樂走到哪裡（0～1） */
    @Volatile var progress = 0f
        private set
    val alive: Boolean get() = thread != null

    fun init(c: Context) { app = c.applicationContext }

    /** 現在應該有哪些聲音；沒列到的淡出，新的淡入。 */
    fun set(names: Set<String>) {
        if (names == want) return
        want = names
        if (Log.isLoggable(TAG, Log.DEBUG)) Log.d(TAG, "loops ${names.joinToString("+").ifBlank { "none" }}")
        synchronized(lock) { lanes.forEach { it.goal = if (it.name in names) 1f else 0f } }
        val have = synchronized(lock) { lanes.map { it.name }.toSet() }
        (names - have).forEach { n ->
            loader.execute {
                if (n !in want || synchronized(lock) { lanes.any { it.name == n } }) return@execute
                val pcm = runCatching { decode(n) }.onFailure { Log.w(TAG, "loop $n: $it") }.getOrNull() ?: return@execute
                if (n !in want) return@execute
                synchronized(lock) { lanes += Lane(n, pcm); if (thread == null) thread = Thread({ run() }, "lifa-mix").apply { isDaemon = true; start() } }
            }
        }
        _playing.value = names
    }

    private fun run() {
        runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO) }
        val min = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(CHUNK * 8)
        val track = runCatching {
            AudioTrack.Builder().setAudioAttributes(SoundFx.attrs(music = true))
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
                .setBufferSizeInBytes(min * 2).setTransferMode(AudioTrack.MODE_STREAM).build()
        }.getOrNull() ?: run { synchronized(lock) { thread = null; lanes.clear() }; want = emptySet(); return }
        val mix = FloatArray(CHUNK * 2)
        val out = ShortArray(CHUNK * 2)
        var gm = 0f; var ga = 0f
        // 測試時每兩秒報一次最大聲是多少，看得出是真的有聲音，不是空轉
        val chat = Log.isLoggable(TAG, Log.DEBUG)
        var peak = 0; var turns = 0
        try {
            track.play()
            while (true) {
                // 沒有聲音要放了就收工；在同一把鎖裡決定，不會漏掉剛好這時候加進來的
                val list = synchronized(lock) { lanes.removeAll { it.goal == 0f && it.gain < 0.0008f }; if (lanes.isEmpty()) { thread = null; null } else lanes.toList() } ?: break
                mix.fill(0f)
                val duck = if (android.os.SystemClock.uptimeMillis() < dipUntil) 0.35f else if (talking) 0.6f else 1f
                val tm = SoundFx.gain(SndGroup.MUSIC) * duck; val ta = SoundFx.gain(SndGroup.AMB)
                val gm0 = gm; val ga0 = ga
                for (l in list) {
                    val d = l.pcm.data; val pre = l.pcm.pre; val len = l.pcm.len
                    // 進來慢一點，離開快一點
                    val k = 1f / (RATE * (if (l.goal <= l.gain) 0.35f else if (l.music) 1.0f else 0.7f))
                    var v = if (l.music) gm0 else ga0
                    val t = if (l.music) tm else ta
                    for (i in 0 until CHUNK) {
                        v += (t - v) * 0.00022f
                        l.gain += (l.goal - l.gain) * k
                        val a = (pre + l.pos) * 2
                        var x = d[a].toFloat(); var y = d[a + 1].toFloat()
                        if (l.lap && l.pos < SEAM) { val w = l.pos / SEAM.toFloat(); val b = a + len * 2; x = x * w + d[b] * (1 - w); y = y * w + d[b + 1] * (1 - w) }
                        val g = l.gain * v
                        mix[i * 2] += x * g; mix[i * 2 + 1] += y * g
                        if (++l.pos >= len) { l.pos = 0; l.lap = true }
                    }
                    if (l.music) { gm = v; if (l.goal > 0f) progress = l.pos / len.toFloat() } else ga = v
                }
                for (i in mix.indices) { val s = mix[i] / 32768f; out[i] = ((if (s > 0.7f || s < -0.7f) tanh(s) else s) * 32767f).toInt().toShort() }
                if (chat) { out.forEach { s -> if (s > peak) peak = s.toInt() else if (-s > peak) peak = -s }; if (++turns >= 62) { Log.d(TAG, "mix ${list.joinToString("+") { it.name }} peak $peak"); peak = 0; turns = 0 } }
                if (track.write(out, 0, out.size) < 0) { synchronized(lock) { thread = null; lanes.clear() }; want = emptySet(); break }
            }
        } finally {
            runCatching { track.pause(); track.flush() }; track.release(); progress = 0f
        }
    }

    private val index by lazy { LifaJson.parseToJsonElement(app!!.assets.open("snd/index.json").use { it.readBytes().toString(Charsets.UTF_8) }).jsonObject["loops"]!!.jsonObject }

    /** 把 ogg 整段解成 16-bit 立體聲。 */
    private fun decode(name: String): Pcm {
        val o = index[name]!!.jsonObject
        val pre = o["pre"]!!.jsonPrimitive.int; val len = o["len"]!!.jsonPrimitive.int
        // 結尾多留一點，解碼器少給幾個取樣也不會讀過頭
        val data = ShortArray((pre + len + SEAM * 4) * 2)
        val ex = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            app!!.assets.openFd("snd/$name.ogg").use { ex.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            ex.selectTrack(0)
            val f = ex.getTrackFormat(0)
            val c = MediaCodec.createDecoderByType(f.getString(MediaFormat.KEY_MIME)!!).also { codec = it }
            c.configure(f, null, null, 0); c.start()
            val info = MediaCodec.BufferInfo()
            var n = 0; var fed = false; var idle = 0
            while (n < data.size && idle < 400) {
                if (!fed) {
                    val i = c.dequeueInputBuffer(4000)
                    if (i >= 0) { val s = ex.readSampleData(c.getInputBuffer(i)!!, 0); if (s < 0) { c.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); fed = true } else { c.queueInputBuffer(i, 0, s, ex.sampleTime, 0); ex.advance() } }
                }
                val j = c.dequeueOutputBuffer(info, 4000)
                if (j >= 0) {
                    idle = 0
                    val b = c.getOutputBuffer(j)!!.order(ByteOrder.nativeOrder())
                    b.position(info.offset); b.limit(info.offset + info.size)
                    val s = b.asShortBuffer(); val k = minOf(s.remaining(), data.size - n)
                    s.get(data, n, k); n += k
                    c.releaseOutputBuffer(j, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                } else if (fed) idle++
            }
            // 解得不夠長就當作壞掉，寧可安靜也不要放出怪聲音
            check(n >= (pre + len) * 2) { "短了 $n / ${data.size}" }
            return Pcm(data, pre, len)
        } finally { runCatching { codec?.stop() }; runCatching { codec?.release() }; ex.release() }
    }
}
