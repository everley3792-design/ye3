// File: app/src/main/java/app/everley/lifaos/audio/NoisePlayer.kt
package app.everley.lifaos.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import app.everley.lifaos.data.preferences.NoiseKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * 白噪音合成器：微雨、微風、小溪、森林、暖爐、深沉白噪。
 * 全部即時產生（AudioTrack 串流模式），不需要任何音檔；淡入淡出，避免突然的聲音嚇到人。
 */
object NoisePlayer : NoiseEngine("lifa-noise", 0.6f)

/** 首頁雨天的背景雨聲，和白噪音分開，音量很小、慢慢進來。 */
object RainAmbience : NoiseEngine("lifa-rain", 0.13f, slow = 6.0)

open class NoiseEngine(private val label: String, level: Float, private val slow: Double = 1.0) {
    private val _playing = MutableStateFlow(NoiseKind.OFF)
    val playing: StateFlow<NoiseKind> = _playing.asStateFlow()
    @Volatile private var target = NoiseKind.OFF
    @Volatile var volume: Float = level
    private var thread: Thread? = null
    /** 還有聲音在出（包含正在淡出） */
    val alive: Boolean get() = thread?.isAlive == true

    fun play(kind: NoiseKind) {
        if (kind == NoiseKind.OFF) { stop(); return }
        target = kind
        _playing.value = kind
        if (thread?.isAlive == true) return
        thread = Thread({ loop() }, label).apply { isDaemon = true; start() }
    }

    fun stop() {
        target = NoiseKind.OFF
        _playing.value = NoiseKind.OFF
    }

    fun toggle(kind: NoiseKind) = if (_playing.value == kind) stop() else play(kind)

    private fun loop() {
        val minBuf = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(CHUNK * 4)
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return
        val gen = Generator()
        val out = ShortArray(CHUNK)
        var gain = 0.0
        var current = target
        try {
            track.play()
            while (true) {
                val want = target
                if (want != current && want != NoiseKind.OFF && gain <= 0.001) current = want
                val goal = if (want == current && want != NoiseKind.OFF) volume.toDouble() else 0.0
                for (i in 0 until CHUNK) {
                    gain += (goal - gain) * 0.00035 / slow
                    val s = gen.sample(current) * gain
                    out[i] = (s * 26000).toInt().coerceIn(-32767, 32767).toShort()
                }
                track.write(out, 0, CHUNK)
                if (want == NoiseKind.OFF && gain <= 0.001) break
            }
        } finally {
            runCatching { track.stop() }
            track.release()
        }
    }

    /** 各種噪音的產生器：粉紅、棕色噪音加上濾波與低頻起伏，偶爾加入雨滴、鳥鳴、木柴爆裂。 */
    private class Generator {
        private val rnd = Random(System.nanoTime())
        private var b0 = 0.0; private var b1 = 0.0; private var b2 = 0.0; private var b3 = 0.0; private var b4 = 0.0; private var b5 = 0.0; private var b6 = 0.0
        private var brown = 0.0
        private var lp = 0.0
        private var lp2 = 0.0
        private var t = 0L
        private var dropLeft = 0; private var dropFreq = 0.0; private var dropPhase = 0.0
        private var birdLeft = 0; private var birdFreq = 0.0; private var birdPhase = 0.0
        private var crackLeft = 0

        private fun white() = rnd.nextDouble() * 2 - 1

        private fun pink(): Double {
            val w = white()
            b0 = 0.99886 * b0 + w * 0.0555179; b1 = 0.99332 * b1 + w * 0.0750759; b2 = 0.96900 * b2 + w * 0.1538520
            b3 = 0.86650 * b3 + w * 0.3104856; b4 = 0.55000 * b4 + w * 0.5329522; b5 = -0.7616 * b5 - w * 0.0168980
            val p = b0 + b1 + b2 + b3 + b4 + b5 + b6 + w * 0.5362
            b6 = w * 0.115926
            return p * 0.11
        }

        private fun brownNoise(): Double {
            brown = (brown + white() * 0.02) / 1.02
            return brown * 3.5
        }

        fun sample(kind: NoiseKind): Double {
            t++
            val sec = t.toDouble() / RATE
            return when (kind) {
                NoiseKind.RAIN -> {
                    var s = pink() * 0.8
                    if (dropLeft <= 0 && rnd.nextDouble() < 0.0009) { dropLeft = (RATE * 0.03).toInt(); dropFreq = 1800 + rnd.nextDouble() * 2400; dropPhase = 0.0 }
                    if (dropLeft > 0) { dropPhase += 2 * PI * dropFreq / RATE; s += sin(dropPhase) * 0.18 * (dropLeft.toDouble() / (RATE * 0.03)); dropLeft-- }
                    s
                }
                NoiseKind.BREEZE -> {
                    lp += (pink() - lp) * 0.04
                    val swell = 0.55 + 0.45 * sin(2 * PI * sec / 9.0) * sin(2 * PI * sec / 23.0 + 1.3)
                    lp * 3.2 * swell
                }
                NoiseKind.STREAM -> {
                    lp += (white() - lp) * 0.22
                    lp2 += (lp - lp2) * 0.35
                    val gurgle = 0.75 + 0.25 * sin(2 * PI * sec * (2.3 + sin(sec * 0.7)))
                    (lp - lp2) * 2.6 * gurgle + pink() * 0.15
                }
                NoiseKind.FOREST -> {
                    lp += (pink() - lp) * 0.08
                    var s = lp * 2.2
                    if (birdLeft <= 0 && rnd.nextDouble() < 0.00006) { birdLeft = (RATE * (0.12 + rnd.nextDouble() * 0.2)).toInt(); birdFreq = 2400 + rnd.nextDouble() * 1800; birdPhase = 0.0 }
                    if (birdLeft > 0) {
                        val wobble = birdFreq + 380 * sin(birdLeft * 0.006)
                        birdPhase += 2 * PI * wobble / RATE
                        s += sin(birdPhase) * 0.12 * sin(PI * birdLeft / (RATE * 0.3)).let { abs(it) }
                        birdLeft--
                    }
                    s
                }
                NoiseKind.FIRE -> {
                    var s = brownNoise() * 0.55
                    if (crackLeft <= 0 && rnd.nextDouble() < 0.0012) crackLeft = (RATE * (0.004 + rnd.nextDouble() * 0.01)).toInt()
                    if (crackLeft > 0) { s += white() * 0.6 * exp(-0.2 * ((RATE * 0.01) - crackLeft).coerceAtLeast(0.0) / 20); crackLeft-- }
                    s
                }
                NoiseKind.BROWN -> brownNoise() * 0.8
                NoiseKind.OFF -> 0.0
            }
        }
    }

    private companion object {
        const val RATE = 22050
        const val CHUNK = 1024
    }
}
