// File: app/src/main/java/app/everley/lifaos/audio/MusicBox.kt
package app.everley.lifaos.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * 古曲八音盒：五首自己寫的五聲音階小曲，音色也是現場合成的，沒有任何音檔。
 * 簡譜寫法：1～7 是音高，' 高八度、, 低八度，- 多一拍，_ 半拍，0 休息，| 只是分小節。
 */
object MusicBox {
    class Tune(val id: String, val name: String, val sub: String, internal val key: Double, internal val beat: Double, internal val bar: Int, internal val notes: String, internal val roots: String)

    val tunes = listOf(
        Tune("lake", "湖畔木屋", "三拍子，慢慢搖", 392.0, 0.62, 3,
            "5- 3 | 2- 1 | 2 3 5 | 3-- | 5- 6 | 1'- 6 | 5 3 2 | 2-- | 5- 3 | 2- 1 | 6, 1 2 | 1-- | 6- 1' | 6- 5 | 3 5 6 | 5-- | 6- 1' | 2'- 1' | 6 5 3 | 2-- | 5- 3 | 2- 1 | 6, 1 2 | 1--",
            "1 1 5 1 1 6 5 5 1 1 5 1 6 6 3 1 6 5 6 5 1 1 5 1"),
        Tune("heron", "白鷺過水", "像踩著淺水走", 349.2, 0.70, 4,
            "6, 1 2 3 | 5- 3 2 | 3 2 1 6, | 6,--- | 1 2 3 5 | 6- 5 3 | 5 3 2 1 | 2--- | 6- 5 3 | 2 3 5- | 3 2 1 6, | 5,- 6,- | 1 2 3 2 | 1 6, 5, 6, | 6,--- | 0---",
            "6 1 6 6 1 6 5 5 6 5 6 5 1 6 6 6"),
        Tune("lamp", "守夜燈", "最慢的一首，適合睡前", 293.7, 0.86, 4,
            "3- 5- | 2- 3- | 1 2 3 5 | 2--- | 3- 5- | 6- 5- | 3 2 1 2 | 1--- | 5- 6- | 1'- 6- | 5 6 5 3 | 5--- | 3- 5- | 2- 3- | 1 2 6, 2 | 1---",
            "1 5 1 5 1 6 5 1 1 6 1 5 1 5 6 1"),
        Tune("osmanthus", "桂花落下來", "輕一點，畫畫的時候聽", 440.0, 0.34, 6,
            "5 3 5 6 5 3 | 2 1 2 3-- | 5 3 5 6 1' 6 | 5--- 0 0 | 1' 6 1' 2' 1' 6 | 5 3 5 6-- | 5 3 2 1 2 3 | 1--- 0 0 | 3 5 6 1' 6 5 | 3 2 3 5-- | 6 5 3 2 3 1 | 2--- 0 0 | 5 3 5 6 5 3 | 2 1 2 3-- | 2 3 5 6, 1 2 | 1--- 0 0",
            "1 5 1 1 6 1 5 1 1 1 6 5 1 5 5 1"),
        Tune("after", "雨停以後", "音很少，留很多空白", 523.3, 0.90, 4,
            "5-- 3 | 6-- 5 | 3- 2- | 1--- | 2-- 3 | 5-- 6 | 3--- | 0--- | 1'-- 6 | 5-- 3 | 2- 3- | 5--- | 6,-- 1 | 2-- 3 | 1--- | 0---",
            "1 6 5 1 5 1 6 6 1 1 5 5 6 5 1 1"),
    )

    private const val RATE = 22050
    private const val CHUNK = 1024
    private val steps = intArrayOf(0, 2, 4, 5, 7, 9, 11)
    private val cache = HashMap<String, ShortArray>()
    private val _playing = MutableStateFlow("")
    val playing: StateFlow<String> = _playing.asStateFlow()
    /** 這首走到哪裡（0～1），畫面用來轉滾筒 */
    @Volatile var progress = 0f
        private set
    @Volatile private var want = ""
    @Volatile private var stopAt = 0L
    /** 時間到自己停的：收尾要很慢；自己按停的一秒就安靜 */
    @Volatile private var soft = false
    private var thread: Thread? = null

    private class Hit(val at: Double, val freq: Double, val amp: Double, val decay: Double)

    private fun freq(key: Double, tok: String): Double {
        val d = tok[0] - '1'
        val oct = tok.count { it == '\'' } - tok.count { it == ',' }
        return key * 2.0.pow(steps[d] / 12.0 + oct)
    }

    /** 每個音佔幾拍；給測試核對小節用。 */
    internal fun beats(tok: String): Double = if ('_' in tok) 0.5 else 1.0 + tok.count { it == '-' }

    private fun render(t: Tune): ShortArray {
        val rnd = Random(t.id.hashCode())
        val hits = ArrayList<Hit>()
        var pos = 0.0
        t.notes.split(' ').filter { it.isNotBlank() && it != "|" }.forEach { tok ->
            // 稍微不準一點點，才像真的滾筒
            if (tok[0] != '0') hits += Hit(pos * t.beat + rnd.nextDouble() * 0.014, freq(t.key, tok), 0.80 + rnd.nextDouble() * 0.12, 2.3)
            pos += beats(tok)
        }
        t.roots.split(' ').filter { it.isNotBlank() }.forEachIndexed { b, r ->
            val at = b * t.bar * t.beat
            hits += Hit(at, freq(t.key / 4, r), 0.46, 1.5)
            // 後面兩拍輕輕點五度和八度
            val a = if (t.bar == 3) 1.0 else if (t.bar == 6) 3.0 else 2.0
            hits += Hit(at + a * t.beat, freq(t.key / 4, r) * 1.5, 0.20, 2.4)
            if (t.bar != 6) hits += Hit(at + (a + 1) * t.beat, freq(t.key / 2, r), 0.17, 2.6)
        }
        val n = ((pos * t.beat) * RATE).toInt()
        val buf = DoubleArray(n)
        hits.forEach { h ->
            val start = (h.at * RATE).toInt()
            val len = (RATE * min(3.4, 7.0 / h.decay)).toInt()
            val w = 2 * PI * h.freq / RATE
            for (i in 0 until len) {
                val s = i.toDouble() / RATE
                val env = min(1.0, s / 0.003) * exp(-h.decay * s)
                val v = sin(w * i) + 0.30 * sin(2 * w * i) * exp(-3 * s) + 0.14 * sin(3.01 * w * i) * exp(-7 * s) + 0.07 * sin(5.4 * w * i) * exp(-26 * s)
                // 尾音繞回開頭，循環時才不會斷掉
                buf[(start + i) % n] += h.amp * env * v
            }
        }
        // 兩段很短的回音，像放在木桌上
        val out = buf.copyOf()
        for ((d, g) in listOf(0.113 to 0.22, 0.197 to 0.14)) { val k = (d * RATE).toInt(); for (i in 0 until n) out[i] += buf[(i - k + n) % n] * g }
        val peak = out.maxOf { abs(it) }.coerceAtLeast(1e-6)
        return ShortArray(n) { (out[it] / peak * 0.62 * Short.MAX_VALUE).toInt().toShort() }
    }

    fun play(id: String, minutes: Int = 0) {
        soft = false; want = id; _playing.value = id
        stopAt = if (minutes > 0) System.currentTimeMillis() + minutes * 60_000L else 0L
        if (thread?.isAlive == true) return
        thread = Thread({ loop() }, "lifa-musicbox").apply { isDaemon = true; start() }
    }

    fun stop() { soft = false; want = ""; _playing.value = "" }
    fun toggle(id: String, minutes: Int = 0) = if (_playing.value == id) stop() else play(id, minutes)

    private fun loop() {
        val buf = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(CHUNK * 4)
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(buf).setTransferMode(AudioTrack.MODE_STREAM).build()
        }.getOrNull() ?: run { _playing.value = ""; return }
        val out = ShortArray(CHUNK)
        var cur = want
        var pcm = wave(cur)
        var pos = 0
        var gain = 0.0
        try {
            track.play()
            while (true) {
                if (stopAt > 0 && System.currentTimeMillis() > stopAt && want.isNotBlank()) { soft = true; want = ""; _playing.value = "" }
                val w = want
                val slow = if (w.isBlank() && soft) 0.00001 else 0.00022
                val goal = if (w == cur && w.isNotBlank()) 0.7 else 0.0
                for (i in 0 until CHUNK) { gain += (goal - gain) * slow; out[i] = (pcm[pos] * gain).toInt().toShort(); pos = (pos + 1) % pcm.size }
                progress = pos.toFloat() / pcm.size
                track.write(out, 0, CHUNK)
                if (goal == 0.0 && gain < 0.004) {
                    if (w.isBlank()) break
                    cur = w; pcm = wave(cur); pos = 0
                }
            }
        } finally { runCatching { track.stop() }; track.release(); progress = 0f }
    }

    private fun wave(id: String): ShortArray = synchronized(cache) { cache.getOrPut(id) { render(tunes.firstOrNull { it.id == id } ?: tunes[0]) } }
}
