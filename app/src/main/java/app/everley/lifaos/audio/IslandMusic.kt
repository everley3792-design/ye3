package app.everley.lifaos.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * 島上的整點小曲：每個小時一首，全部即時作曲、即時合成（木吉他撥弦＋鐘琴），沒有任何現成音樂。
 * 同一個小時永遠是同一首，早上輕快、下午慵懶、晚上慢下來。
 */
object IslandMusic {
    private const val RATE = 22050
    private val _on = MutableStateFlow(false)
    val on: StateFlow<Boolean> = _on
    @Volatile private var hour = 12
    @Volatile private var paused = false
    private var thread: Thread? = null

    fun toggle(h: Int) { if (_on.value) stop() else start(h) }

    fun start(h: Int) {
        hour = h; paused = false; _on.value = true
        if (thread?.isAlive == true) return
        thread = Thread({ loop() }, "lifa-music").apply { isDaemon = true; start() }
    }

    fun stop() { _on.value = false }

    /** App 退到背景就安靜，回來再繼續。 */
    fun onBackground() { paused = true }
    fun onForeground(h: Int) { if (_on.value && paused) start(h) }

    /** 串流播放：淡入淡出，換小時就換下一首。 */
    private fun loop() {
        val min = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(8192)
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(min).setTransferMode(AudioTrack.MODE_STREAM).build()
        }.getOrNull() ?: run { _on.value = false; return }
        try {
            track.play()
            var now = hour
            var pcm = compose(now)
            var pos = 0
            var gain = 0.0
            val out = ShortArray(1024)
            while (true) {
                val alive = _on.value && !paused
                if (alive && hour != now && gain < 0.01) { now = hour; pcm = compose(now); pos = 0 }
                val goal = if (alive && hour == now) 0.42 else 0.0
                for (i in out.indices) { gain += (goal - gain) * 0.0004; out[i] = (pcm[pos] * gain).toInt().toShort(); pos = (pos + 1) % pcm.size }
                if (track.write(out, 0, out.size) < 0) break
                if (!alive && gain < 0.004) break
            }
        } finally { runCatching { track.stop() }; track.release() }
    }

    private fun compose(hour: Int): ShortArray {
        val r = Random(hour * 977 + 13)
        val bpm = when (hour) { in 6..10 -> 104; in 11..16 -> 92; in 17..20 -> 82; else -> 66 }
        val beat = 60.0 / bpm
        val bars = 16
        val total = (bars * 4 * beat * RATE).toInt()
        val mix = DoubleArray(total)
        val root = listOf(48, 50, 53, 55, 45, 52)[hour % 6]
        val prog = listOf(
            listOf(0, 9, 5, 7), listOf(0, 4, 5, 7), listOf(5, 7, 4, 9), listOf(0, 5, 2, 7), listOf(9, 5, 0, 7),
        )
        val a = prog[r.nextInt(prog.size)]; val b = prog[r.nextInt(prog.size)]
        val minor = setOf(2, 4, 9)
        fun hz(m: Int) = 440.0 * 2.0.pow((m - 69) / 12.0)
        fun pluck(at: Double, midi: Int, dur: Double, amp: Double, bell: Boolean) {
            val s0 = (at * RATE).toInt(); val n = (dur * RATE).toInt(); val f = hz(midi)
            for (i in 0 until n) {
                val t = i.toDouble() / RATE
                val e = min(1.0, t / 0.005) * exp(-t * if (bell) 3.2 else 2.6)
                val v = if (bell) sin(2 * PI * f * t) + 0.32 * sin(2 * PI * f * 3.01 * t) * exp(-t * 7) + 0.12 * sin(2 * PI * f * 5.4 * t) * exp(-t * 14)
                else sin(2 * PI * f * t) + 0.5 * sin(4 * PI * f * t) * exp(-t * 4) + 0.25 * sin(6 * PI * f * t) * exp(-t * 7) + 0.1 * sin(8 * PI * f * t) * exp(-t * 11)
                mix[(s0 + i) % total] += v * e * amp // 尾音繞回開頭，循環時聽不出接縫
            }
        }
        val scale = listOf(0, 2, 4, 7, 9)
        // 主旋律動機：兩小節一句，重複與變化
        val motif = List(8) { if (r.nextInt(100) < 26) -1 else r.nextInt(5) + if (r.nextInt(4) == 0) 5 else 0 }
        for (bar in 0 until bars) {
            val deg = (if ((bar / 4) % 2 == 0) a else b)[bar % 4]
            val chord = listOf(0, if (deg in minor) 3 else 4, 7, if (deg in minor) 10 else 11)
            val t0 = bar * 4 * beat
            pluck(t0, root + deg - 12, 1.8, 0.34, false)
            pluck(t0 + 2 * beat, root + deg - 5, 1.4, 0.22, false)
            val pattern = if (bpm > 85) listOf(1.0, 1.5, 2.5, 3.0, 3.5) else listOf(1.0, 2.0, 3.0)
            pattern.forEachIndexed { i, q -> pluck(t0 + q * beat + 0.012 * r.nextDouble(), root + deg + 12 + chord[(i + 1) % 4], 1.3, 0.13, false) }
            // 每四小節留一小節空白，讓它呼吸
            if (bar % 4 != 3 || bar == bars - 1) for (k in 0 until 4) {
                val m = motif[(bar % 2) * 4 + k]
                if (m < 0) continue
                val vary = if ((bar / 4) % 2 == 1 && k == 3) 1 else 0
                val idx = m + vary
                val note = root + 24 + scale[idx % 5] + 12 * (idx / 5)
                pluck(t0 + (k + if (k % 2 == 1 && bpm > 85) 0.5 else 0.0) * beat, note, 1.7, 0.20, true)
            }
        }
        val peak = mix.maxOf { kotlin.math.abs(it) }.coerceAtLeast(1e-6)
        return ShortArray(total) { (mix[it] / peak * 0.72 * Short.MAX_VALUE).toInt().toShort() }
    }
}
