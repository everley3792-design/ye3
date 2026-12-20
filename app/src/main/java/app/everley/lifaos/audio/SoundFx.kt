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

    fun release() {
        executor.execute {
            tracks.values.forEach { runCatching { it.release() } }
            tracks.clear()
        }
    }
}
