// File: app/src/main/java/app/everley/lifaos/audio/NoisePlayer.kt
package app.everley.lifaos.audio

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
/** 雨的三層各自多大聲（0～1.5），還有柔和（0）到清脆（1）。調過就記得。 */
object RainMix {
    @Volatile var far = 1f; @Volatile var roof = 0.8f; @Volatile var leaf = 0.7f; @Volatile var bright = 0.35f
    private fun p(c: android.content.Context) = c.getSharedPreferences("lifa_rain", android.content.Context.MODE_PRIVATE)
    fun load(c: android.content.Context) { val p = p(c); far = p.getFloat("far", far); roof = p.getFloat("roof", roof); leaf = p.getFloat("leaf", leaf); bright = p.getFloat("bright", bright) }
    fun save(c: android.content.Context) { p(c).edit().putFloat("far", far).putFloat("roof", roof).putFloat("leaf", leaf).putFloat("bright", bright).apply() }
}

object NoisePlayer : NoiseEngine("lifa-noise", 0.6f)

open class NoiseEngine(private val label: String, level: Float) {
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
                .setAudioAttributes(SoundFx.attrs(music = true))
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
                    gain += (goal - gain) * 0.00035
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
        private var birdLeft = 0; private var birdLen = 1.0; private var birdFreq = 0.0; private var birdPhase = 0.0
        private var crackLeft = 0; private var crackLp = 0.0; private var crackAge = 0
        private var dc = 0.0; private var low1 = 0.0; private var low2 = 0.0; private var leafLp = 0.0; private var leafEnv = 0.0; private var leafGoal = 0.0
        private val dropF = DoubleArray(5); private val dropA = DoubleArray(5); private val dropT = DoubleArray(5) { 9.0 }; private val dropD = DoubleArray(5) { 0.05 }
        /** 清脆一點就多留高頻，柔和一點就再削 */
        private fun soft(k: Double) = k * (0.55 + 0.9 * RainMix.bright)
        private fun eaves(): Double {
            if (rnd.nextDouble() < 0.00016) { val i = dropT.indices.maxBy { dropT[it] / dropD[it] }; dropF[i] = 190 + rnd.nextDouble() * (150 + 260 * RainMix.bright); dropA[i] = 0.05 + rnd.nextDouble() * 0.09; dropD[i] = 0.035 + rnd.nextDouble() * 0.05; dropT[i] = 0.0 }
            var s = 0.0
            for (i in dropT.indices) if (dropT[i] < 0.5) { val x = dropT[i]; s += sin(2 * PI * dropF[i] * (x - 0.9 * x * x)) * (1 - exp(-x / 0.003)) * exp(-x / dropD[i]) * dropA[i]; dropT[i] += 1.0 / RATE }
            return s
        }
        private fun leaves(): Double {
            if (rnd.nextDouble() < 0.0011) leafGoal = 0.25 + rnd.nextDouble() * 0.75
            leafEnv += (leafGoal - leafEnv) * 0.012; leafGoal *= 0.9965; leafLp += (white() - leafLp) * soft(0.16)
            return leafLp * leafEnv * 0.16
        }

        private fun white() = rnd.nextDouble() * 2 - 1

        private fun pink(): Double {
            val w = white()
            b0 = 0.99886 * b0 + w * 0.0555179; b1 = 0.99332 * b1 + w * 0.0750759; b2 = 0.96900 * b2 + w * 0.1538520
            b3 = 0.86650 * b3 + w * 0.3104856; b4 = 0.55000 * b4 + w * 0.5329522; b5 = -0.7616 * b5 - w * 0.0168980
            val p = b0 + b1 + b2 + b3 + b4 + b5 + b6 + w * 0.5362
            b6 = w * 0.115926
            return p * 0.11
        }

        /** 拿掉手機喇叭放不出來、只會悶悶的超低頻 */
        private fun air(): Double { val n = pink(); dc += (n - dc) * 0.025; return n - dc }

        private fun brownNoise(): Double {
            brown = (brown + white() * 0.02) / 1.02
            return brown * 3.5
        }

        fun sample(kind: NoiseKind): Double {
            t++
            val sec = t.toDouble() / RATE
            return when (kind) {
                NoiseKind.RAIN -> {
                    // 三層：遠遠的雨幕、屋簷滴下來的、打在葉子上的。每一滴都有漸入，低低圓圓的，不會刺
                    val n0 = pink(); dc += (n0 - dc) * 0.035; val n = n0 - dc; low1 += (n - low1) * soft(0.26); low2 += (low1 - low2) * soft(0.42)
                    val swell = 0.9 + 0.1 * sin(2 * PI * sec / 17.0) + 0.06 * sin(2 * PI * sec / 7.3 + 0.8)
                    low2 * 1.9 * swell * RainMix.far + eaves() * RainMix.roof + leaves() * RainMix.leaf
                }
                NoiseKind.BREEZE -> {
                    lp += (air() - lp) * 0.10
                    val swell = 0.55 + 0.45 * sin(2 * PI * sec / 9.0) * sin(2 * PI * sec / 23.0 + 1.3)
                    lp * 3.2 * swell
                }
                NoiseKind.STREAM -> {
                    lp += (white() - lp) * soft(0.2)
                    lp2 += (lp - lp2) * 0.35
                    val gurgle = 0.75 + 0.25 * sin(2 * PI * sec * (2.3 + sin(sec * 0.7)))
                    low1 += ((lp - lp2) - low1) * soft(0.3)
                    low1 * 3.4 * gurgle + pink() * 0.08
                }
                NoiseKind.FOREST -> {
                    lp += (air() - lp) * 0.14
                    var s = lp * 2.2
                    if (birdLeft <= 0 && rnd.nextDouble() < 0.00006) { birdLeft = (RATE * (0.12 + rnd.nextDouble() * 0.2)).toInt(); birdLen = birdLeft.toDouble(); birdFreq = 1500 + rnd.nextDouble() * 900; birdPhase = 0.0 }
                    if (birdLeft > 0) {
                        val wobble = birdFreq + 220 * sin(birdLeft * 0.006)
                        birdPhase += 2 * PI * wobble / RATE
                        s += sin(birdPhase) * 0.055 * sin(PI * birdLeft / birdLen)
                        birdLeft--
                    }
                    s
                }
                NoiseKind.FIRE -> {
                    var s = brownNoise() * 0.55
                    if (crackLeft <= 0 && rnd.nextDouble() < 0.0006) { crackLeft = (RATE * (0.006 + rnd.nextDouble() * 0.014)).toInt(); crackAge = 0 }
                    crackLp += ((if (crackLeft > 0) white() else 0.0) - crackLp) * soft(0.2)
                    if (crackLeft > 0) { crackLeft--; crackAge++ }
                    s += crackLp * 0.5 * (crackAge / 60.0).coerceAtMost(1.0)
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
