// File: app/src/main/java/app/everley/lifaos/audio/SoundFx.kt
package app.everley.lifaos.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** 介面音效的種類（全部即時合成，零外部音檔）。 */
enum class Cue { TAP, POP, XYLO, CHORD, STAMP, FANFARE, BACK, OPEN, COIN, GACHA, SOFT }

/**
 * 木琴、氣泡、和弦等短音效：開機時用正弦波與衰減包絡合成成 PCM，
 * 每個音效一個 AudioTrack（MODE_STATIC），播放時從頭重播，不卡主執行緒。
 */
object SoundFx {
    private const val RATE = 22050
    private val executor = Executors.newSingleThreadExecutor { r -> Thread(r, "lifa-sfx").apply { isDaemon = true } }
    private val tracks = HashMap<Cue, AudioTrack>()
    @Volatile var enabled: Boolean = true
    @Volatile var volume: Float = 0.55f

    private data class Note(val freq: Double, val startSec: Double, val durSec: Double, val amp: Double = 1.0, val decay: Double = 9.0, val sweepTo: Double = 0.0, val bright: Double = 0.35)

    private fun score(cue: Cue): List<Note> = when (cue) {
        Cue.TAP -> listOf(Note(1046.5, 0.0, 0.07, 0.5, 40.0))
        Cue.POP -> listOf(Note(520.0, 0.0, 0.12, 0.8, 26.0, sweepTo = 980.0, bright = 0.1))
        Cue.XYLO -> listOf(Note(784.0, 0.0, 0.35, 0.8, 11.0), Note(1046.5, 0.08, 0.35, 0.7, 11.0))
        Cue.CHORD -> listOf(Note(523.3, 0.0, 0.9, 0.55, 4.0), Note(659.3, 0.05, 0.9, 0.5, 4.0), Note(784.0, 0.1, 0.9, 0.45, 4.0), Note(1046.5, 0.15, 0.9, 0.35, 4.5))
        Cue.STAMP -> listOf(Note(180.0, 0.0, 0.18, 0.9, 22.0, sweepTo = 120.0, bright = 0.6), Note(880.0, 0.02, 0.1, 0.25, 30.0))
        Cue.FANFARE -> listOf(Note(523.3, 0.0, 0.18, 0.7, 10.0), Note(659.3, 0.14, 0.18, 0.7, 10.0), Note(784.0, 0.28, 0.18, 0.7, 10.0), Note(1046.5, 0.42, 0.6, 0.75, 5.0))
        Cue.BACK -> listOf(Note(660.0, 0.0, 0.12, 0.55, 22.0, sweepTo = 440.0, bright = 0.1))
        Cue.OPEN -> listOf(Note(440.0, 0.0, 0.14, 0.55, 18.0, sweepTo = 880.0, bright = 0.1))
        Cue.COIN -> listOf(Note(1318.5, 0.0, 0.1, 0.6, 22.0), Note(1760.0, 0.07, 0.3, 0.6, 12.0))
        Cue.GACHA -> listOf(Note(392.0, 0.0, 0.08, 0.6, 30.0), Note(523.3, 0.08, 0.08, 0.6, 30.0), Note(392.0, 0.16, 0.08, 0.6, 30.0), Note(659.3, 0.26, 0.5, 0.7, 7.0))
        Cue.SOFT -> listOf(Note(587.3, 0.0, 0.5, 0.4, 6.0, bright = 0.05))
    }

    private fun synth(cue: Cue): ShortArray {
        val notes = score(cue)
        val total = notes.maxOf { it.startSec + it.durSec } + 0.02
        val n = (total * RATE).toInt()
        val buf = DoubleArray(n)
        notes.forEach { note ->
            val start = (note.startSec * RATE).toInt()
            val len = (note.durSec * RATE).toInt()
            var phase = 0.0
            var phase2 = 0.0
            for (i in 0 until len) {
                val idx = start + i
                if (idx >= n) break
                val t = i.toDouble() / RATE
                val f = if (note.sweepTo > 0) note.freq + (note.sweepTo - note.freq) * (i.toDouble() / len) else note.freq
                phase += 2 * PI * f / RATE
                phase2 += 2 * PI * f * 3.0 / RATE
                val attack = min(1.0, t / 0.004)
                val env = attack * exp(-note.decay * t)
                buf[idx] += note.amp * env * (sin(phase) + note.bright * sin(phase2) * exp(-note.decay * 2 * t))
            }
        }
        val peak = buf.maxOf { kotlin.math.abs(it) }.coerceAtLeast(1e-6)
        val scale = 0.8 / peak
        return ShortArray(n) { (buf[it] * scale * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort() }
    }

    private fun track(cue: Cue): AudioTrack? = tracks[cue] ?: runCatching {
        val pcm = synth(cue)
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        t.write(pcm, 0, pcm.size)
        tracks[cue] = t
        t
    }.getOrNull()

    /** App 啟動時在背景先合成好，之後播放零延遲。 */
    fun warmUp() { executor.execute { Cue.entries.forEach { track(it) } } }

    fun play(cue: Cue) {
        if (!enabled) return
        executor.execute {
            val t = track(cue) ?: return@execute
            runCatching {
                if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop()
                t.reloadStaticData()
                t.setVolume(volume)
                t.play()
            }
        }
    }

    // ───────── 對話框的「小動物說話聲」：9 個音高的短方波，依字元挑一個（與網頁版 babble 相同的算法） ─────────
    private val babbleTracks = arrayOfNulls<AudioTrack>(9)
    private const val SILENT = " \t\n，。、！？…「」『』（）：；,.!?()~—-"

    private fun babblePcm(k: Int): ShortArray {
        val f0 = 260.0 * Math.pow(2.0, k / 12.0)
        val n = (0.085 * RATE).toInt()
        var phase = 0.0
        var lp = 0.0
        return ShortArray(n) { i ->
            val t = i.toDouble() / RATE
            val f = f0 * (1.15 - 0.15 * min(1.0, t / 0.05))
            phase += f / RATE
            val sq = if ((phase % 1.0) < 0.5) 1.0 else -1.0
            lp += (sq - lp) * 0.28            // 柔化方波，比較像「嗶嚕」不刺耳
            val env = min(1.0, t / 0.008) * exp(-t * 46.0)
            (lp * env * 0.42 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun babbleTrack(k: Int): AudioTrack? = babbleTracks[k] ?: runCatching {
        val pcm = babblePcm(k)
        AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(pcm.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
            .also { it.write(pcm, 0, pcm.size); babbleTracks[k] = it }
    }.getOrNull()

    /** 對話框打一個字就叫一聲；標點和空白不出聲。 */
    fun babble(ch: Char) {
        if (!enabled || ch in SILENT) return
        val k = ((ch.code * 7) % 9)
        executor.execute {
            val t = babbleTrack(k) ?: return@execute
            runCatching {
                if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop()
                t.reloadStaticData(); t.setVolume(volume * 0.8f); t.play()
            }
        }
    }

    // ───────── 分頁一格一格的音階：越右邊越高，切分頁像在彈木琴 ─────────
    private val stepTracks = arrayOfNulls<AudioTrack>(8)
    private val stepScale = intArrayOf(0, 2, 4, 7, 9, 12, 14, 16)

    fun step(index: Int) {
        if (!enabled) return
        val k = index.coerceAtLeast(0) % stepTracks.size
        executor.execute {
            val t = stepTracks[k] ?: runCatching {
                val f = 659.3 * Math.pow(2.0, stepScale[k] / 12.0)
                val n = (0.16 * RATE).toInt()
                val pcm = ShortArray(n) { i -> val s = i.toDouble() / RATE; ((sin(2 * PI * f * s) + 0.22 * sin(2 * PI * f * 4 * s) * exp(-s * 60)) * min(1.0, s / 0.003) * exp(-s * 26) * 0.42 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort() }
                AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(n * 2).setTransferMode(AudioTrack.MODE_STATIC).build().also { it.write(pcm, 0, n); stepTracks[k] = it }
            }.getOrNull() ?: return@execute
            runCatching { if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop(); t.reloadStaticData(); t.setVolume(volume * 0.8f); t.play() }
        }
    }

    // ───────── 每個 App 自己的打開音：三個音的小動機，由名字決定，同一個 App 永遠是同一段 ─────────
    @Volatile var appSounds = true
    private val appTracks = object : LinkedHashMap<String, AudioTrack>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AudioTrack>): Boolean = (size > 14).also { if (it) runCatching { eldest.value.release() } }
    }
    private val penta = intArrayOf(0, 2, 4, 7, 9, 12, 14, 16)

    private fun appPcm(id: String): ShortArray {
        var h = 17
        id.forEach { h = h * 31 + it.code }
        h = h and 0x7FFFFFFF
        val root = 392.0 * Math.pow(2.0, ((h shr 9) % 5) / 12.0)
        // 起點、往上或往下、最後落在哪裡，都從名字來
        val a = h % 5; val b = (a + 1 + (h shr 3) % 3) % penta.size; val c = if ((h shr 6) % 3 == 0) a else (b + 1 + (h shr 7) % 2) % penta.size
        val gap = 0.075 + ((h shr 11) % 3) * 0.012
        val soft = (h shr 13) % 3
        val n = ((gap * 2 + 0.34) * RATE).toInt()
        val buf = DoubleArray(n)
        intArrayOf(a, b, c).forEachIndexed { k, deg ->
            val f = root * Math.pow(2.0, penta[deg] / 12.0)
            val start = (gap * k * RATE).toInt()
            for (i in 0 until n - start) {
                val t = i.toDouble() / RATE
                val env = min(1.0, t / 0.004) * exp(-t * (if (k == 2) 11.0 else 17.0))
                if (env < 0.0008 && i > 400) break
                val x = 2 * PI * f * t
                // 三種音色：木琴、小鈴、吹管
                buf[start + i] += env * when (soft) { 0 -> sin(x) + 0.28 * sin(4 * x) * exp(-t * 60); 1 -> sin(x) + 0.32 * sin(2.76 * x) * exp(-t * 24); else -> sin(x) + 0.18 * sin(2 * x) + 0.09 * sin(3 * x) } * (0.62 + 0.14 * k)
            }
        }
        val peak = buf.maxOf { kotlin.math.abs(it) }.coerceAtLeast(1e-6)
        return ShortArray(n) { (buf[it] / peak * 0.5 * Short.MAX_VALUE).toInt().toShort() }
    }

    /** 打開 App 的時候放它自己的音；關掉「App 小音」就用共同的那一聲。 */
    fun app(id: String) {
        if (!enabled) return
        if (!appSounds) { play(Cue.OPEN); return }
        executor.execute {
            val t = appTracks[id] ?: runCatching {
                val pcm = appPcm(id)
                AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(pcm.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build().also { it.write(pcm, 0, pcm.size); appTracks[id] = it }
            }.getOrNull() ?: return@execute
            runCatching { if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop(); t.reloadStaticData(); t.setVolume(volume * 0.9f); t.play() }
        }
    }

    fun release() {
        executor.execute {
            tracks.values.forEach { runCatching { it.release() } }
            tracks.clear()
            babbleTracks.forEachIndexed { i, t -> runCatching { t?.release() }; babbleTracks[i] = null }
        }
    }
}
