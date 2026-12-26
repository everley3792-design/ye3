// File: app/src/main/java/app/everley/lifaos/audio/SoundFx.kt
package app.everley.lifaos.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Process
import android.os.SystemClock
import android.util.Log
import app.everley.lifaos.data.local.LifaJson
import app.everley.lifaos.ui.components.Idle
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.pow

/**
 * 音效與說話聲。聲音檔是自己算出來的（tools/sound），放在 assets/snd；
 * 全部走同一個 SoundPool（最多同時 [MAX] 聲），接在「媒體音量」上，手機開靜音或震動時照樣聽得到。
 */
object SoundFx {
    private const val MAX = 12
    private const val TAG = "LifaSnd"

    /** 遊戲用的音訊屬性：走媒體音量，不搶別的 App 的聲音。 */
    fun attrs(music: Boolean = false): AudioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(if (music) AudioAttributes.CONTENT_TYPE_MUSIC else AudioAttributes.CONTENT_TYPE_SONIFICATION).build()

    private val exec = Executors.newSingleThreadScheduledExecutor { r ->
        Thread({ runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO) }; r.run() }, "lifa-sfx").apply { isDaemon = true }
    }
    private var app: Context? = null
    private val am by lazy { app?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }

    @Volatile var enabled = true
    /** 打開 App 時各自的小音 */
    @Volatile var appSounds = true
    /** 錄音的時候全部安靜 */
    @Volatile var hush = false
    /** 晚上、安全屋和睡前會自動變小聲 */
    @Volatile var quiet = 1f
    @Volatile var calm = 1f
    /** 手機開靜音的時候要不要跟著安靜（預設不要，跟遊戲一樣） */
    @Volatile var followRinger = false
    private val level = floatArrayOf(0.70f, 0.60f, 0.38f, 0.30f, 0.80f)

    fun setVolume(g: SndGroup, v: Float) { level[g.ordinal] = v.coerceIn(0f, 1f) }
    fun volume(g: SndGroup): Float = level[g.ordinal]

    /** 滑桿的位置換成實際大小：音樂和環境直接算，其他的低一點的地方調得細。 */
    fun gain(g: SndGroup): Float {
        val v = level[g.ordinal]
        val base = if (g == SndGroup.MUSIC || g == SndGroup.AMB) v * 1.1f else min1(v.pow(1.4f) * 1.15f)
        return if (g == SndGroup.ALERT) base else base * quiet * (if (g == SndGroup.MUSIC) 1f else calm)
    }
    private fun min1(x: Float) = if (x > 1f) 1f else x

    /** 到目前為止放過幾聲。點按的共用元件靠它知道「這一下已經有自己的聲音了」。 */
    @Volatile var plays = 0
        private set
    /** 最後一次出聲是什麼時候；橫幅靠它決定要不要自己補一聲 */
    @Volatile var playedAt = 0L
        private set
    /** 最後放的是哪一聲（「聽不到？」和測試用） */
    @Volatile var last = ""
        private set

    // ───────────────────────────── 音色與檔案 ─────────────────────────────

    val tones = listOf("wood" to "木琴", "glass" to "玻璃", "felt" to "毛氈")
    @Volatile private var toneKey = 'w'
    val tone: String get() = when (toneKey) { 'g' -> "glass"; 'f' -> "felt"; else -> "wood" }

    private class Slot(val id: Int) { var ready = false; var since = 0L; var gain = 0f; var rate = 1f }
    private var pool: SoundPool? = null
    private val slots = HashMap<String, Slot>()
    private val byId = HashMap<Int, Slot>()
    private val recent = HashMap<String, Long>()
    private val live = HashMap<Cue, Int>()
    private var shared: Set<String> = emptySet()
    private var turn = 0
    private var warmed = false

    fun init(c: Context) { app = c.applicationContext }

    fun setTone(t: String) {
        val k = when (t) { "glass" -> 'g'; "felt" -> 'f'; else -> 'w' }
        if (k == toneKey) return
        toneKey = k
        exec.execute {
            // 換音色：舊的那套先放掉，不佔記憶體
            slots.keys.filter { it[0] in "wgf" && it[0] != k }.forEach { n -> slots.remove(n)?.let { byId.remove(it.id); pool?.unload(it.id) } }
            if (warmed) preload()
        }
    }

    private fun ensure(): SoundPool? {
        pool?.let { return it }
        val c = app ?: return null
        shared = runCatching {
            LifaJson.parseToJsonElement(c.assets.open("snd/index.json").use { it.readBytes().toString(Charsets.UTF_8) }).jsonObject["cues"]!!.jsonObject.filterValues { it.jsonPrimitive.content == "x" }.keys.toHashSet()
        }.getOrDefault(emptySet())
        val p = SoundPool.Builder().setMaxStreams(MAX).setAudioAttributes(attrs()).build()
        p.setOnLoadCompleteListener { sp, id, status ->
            exec.execute {
                val s = byId[id] ?: return@execute
                if (status != 0) return@execute
                s.ready = true
                // 剛剛按的時候還沒讀好：不到半秒就補放，太久就算了
                if (s.since > 0 && SystemClock.uptimeMillis() - s.since < 500) sp.play(id, s.gain, s.gain, 1, 0, s.rate)
                s.since = 0
            }
        }
        pool = p
        return p
    }

    private fun key(file: String): String = if (file in shared) "x_$file" else "${toneKey}_$file"

    private fun slot(key: String): Slot? {
        slots[key]?.let { return it }
        val p = ensure() ?: return null
        val id = runCatching { app!!.assets.openFd("snd/$key.ogg").use { p.load(it, 1) } }.getOrDefault(0)
        return if (id == 0) null else Slot(id).also { slots[key] = it; byId[id] = it }
    }

    /** App 打開後在背景先讀好：最常用的先讀，其他的慢慢讀，不跟畫面搶。 */
    fun warmUp() { exec.execute { warmed = true; ensure(); preload() } }

    private fun preload() {
        val core = listOf(Cue.TAP, Cue.BACK, Cue.OPEN, Cue.POP, Cue.TAB, Cue.PICK, Cue.ON, Cue.OFF, Cue.SHEET_UP, Cue.SHEET_DOWN, Cue.CHECK, Cue.STEP, Cue.STAMP, Cue.GLOW, Cue.SOFT, Cue.HOLD)
        val files = listOf("notes", "note") + (core + (Cue.entries - core.toSet())).flatMap { c -> (0 until c.vars).map { c.file(it) } }
        val k = toneKey
        files.forEachIndexed { i, f -> exec.schedule({ if (k == toneKey) slot(key(f)) }, if (i < 24) i * 12L else 1500L + i * 45L, TimeUnit.MILLISECONDS) }
    }

    // ───────────────────────────── 播放 ─────────────────────────────

    /** 現在 App 自己叫得出聲音嗎（開著、沒在錄音、媒體音量不是零） */
    fun canRing(): Boolean = !silentNow() && level[SndGroup.ALERT.ordinal] > 0.02f && runCatching { (am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0) > 0 }.getOrDefault(false)

    private fun silentNow(): Boolean = !enabled || hush || followRinger && runCatching { am?.ringerMode != AudioManager.RINGER_MODE_NORMAL }.getOrDefault(false)

    private fun fire(key: String, gain: Float, rate: Float): Int {
        if (gain <= 0.004f) return 0
        val now = SystemClock.uptimeMillis()
        if (now - (recent[key] ?: 0L) < 28) return 0
        recent[key] = now
        last = key
        if (Log.isLoggable(TAG, Log.DEBUG)) Log.d(TAG, "play $key ${"%.2f".format(gain)} ${"%.2f".format(rate)}")
        val s = slot(key) ?: return 0
        if (!s.ready) { s.since = now; s.gain = gain; s.rate = rate; return 0 }
        return pool?.play(s.id, gain, gain, 1, 0, rate.coerceIn(0.5f, 2f)) ?: 0
    }

    /** 放一聲。rate 是音高（1 是原本的），gain 是這一次要多大聲。 */
    fun play(cue: Cue, rate: Float = 1f, gain: Float = 1f) { mark(); emit(cue, rate, gain) }
    private fun mark() { plays++; playedAt = SystemClock.uptimeMillis() }

    private fun emit(cue: Cue, rate: Float, gain: Float) {
        if (silentNow()) return
        val n = turn++
        // 常按的那幾種每次差一點點，才不會像機器
        val wob = if (cue.vars > 1) 1f + ((n * 7) % 5 - 2) * 0.006f else 1f
        exec.execute { val id = fire(key(cue.file(n)), gain(cue.group) * cue.gain * gain, rate * wob); if (id != 0) live[cue] = id }
    }

    /** 晚一點再放（跟動畫對拍子用）。 */
    fun later(ms: Long, cue: Cue, rate: Float = 1f, gain: Float = 1f) { plays++; exec.schedule({ emit(cue, rate, gain) }, ms, TimeUnit.MILLISECONDS) }

    /** 按住的聲音放手時收掉，不會硬切。 */
    fun stop(cue: Cue) {
        exec.execute {
            val id = live.remove(cue) ?: return@execute
            val v = gain(cue.group) * cue.gain
            for (i in 1..6) exec.schedule({ pool?.setVolume(id, v * (6 - i) / 6f, v * (6 - i) / 6f); if (i == 6) pool?.stop(id) }, i * 14L, TimeUnit.MILLISECONDS)
        }
    }

    private val scale = intArrayOf(-7, -5, -3, 0, 2, 5, 7, 9)
    private fun semi(n: Int) = 2f.pow(n / 12f)

    /** 一格一格的音階：分頁、圖示列、滑桿，越右邊越高，像在彈木琴。 */
    fun step(index: Int, gain: Float = 1f) {
        mark()
        if (silentNow()) return
        exec.execute { fire(key("notes"), gain(SndGroup.TAP) * 0.95f * gain, semi(scale[Math.floorMod(index, scale.size)])) }
    }

    /** 連著彈幾個音（試聽音色用）；剛換的音色要先讀檔，所以等一下再彈。 */
    fun riff(notes: IntArray, gap: Long = 118, wait: Long = 0) {
        mark()
        if (silentNow()) return
        notes.forEachIndexed { i, n -> exec.schedule({ fire(key("notes"), gain(SndGroup.TAP), semi(scale[Math.floorMod(n, scale.size)])) }, wait + i * gap, TimeUnit.MILLISECONDS) }
    }

    /** 全部重來一次：把播放器丟掉、重新讀檔（「聽不到？」按了「沒有」的時候）。 */
    fun reset() = exec.execute {
        runCatching { pool?.release() }
        pool = null; slots.clear(); byId.clear(); live.clear(); recent.clear()
        ensure(); if (warmed) preload()
    }

    private var slot8 = -1
    /** 滑桿走過一格：x 是 0～1 的位置，只在換格的時候叫。 */
    fun slide(x: Float) {
        val i = (x.coerceIn(0f, 1f) * (scale.size - 1) + 0.5f).toInt()
        if (i != slot8) { slot8 = i; step(i, 0.7f) }
    }

    /** 打開 App 的時候放它自己的三個音，由名字決定，同一個 App 永遠是同一段；關掉「App 小音」就用共同的那一聲。 */
    fun app(id: String) {
        if (!appSounds) { play(Cue.OPEN); return }
        mark()
        if (silentNow()) return
        var h = 17
        id.forEach { h = h * 31 + it.code }
        h = h and 0x7FFFFFFF
        val a = h % 5; val b = (a + 1 + (h shr 3) % 3) % 8; val c = if ((h shr 6) % 3 == 0) a else (b + 1 + (h shr 7) % 2) % 8
        val gap = 78L + (h shr 11) % 3 * 10
        val g = gain(SndGroup.TAP)
        exec.execute { fire(key("notes"), g * 0.7f, semi(scale[a])) }
        exec.schedule({ fire(key("notes"), g * 0.8f, semi(scale[b])) }, gap, TimeUnit.MILLISECONDS)
        exec.schedule({ fire(key("note"), g * 0.95f, semi(scale[c])) }, gap * 2, TimeUnit.MILLISECONDS)
    }

    /** 說話聲的一個音（檔名 v_誰_第幾個）。 */
    internal fun voice(file: String, rate: Float) {
        if (silentNow()) return
        exec.execute { fire(file, gain(SndGroup.TALK), rate) }
    }
    internal fun voiceLater(ms: Long, file: String, rate: Float) { exec.schedule({ if (!silentNow()) fire(file, gain(SndGroup.TALK), rate) }, ms, TimeUnit.MILLISECONDS) }

    /** 對話框打一個字就叫一聲；每個人的聲音不一樣。 */
    fun babble(ch: Char, who: String = "Lifa", next: Char? = null) = Voices.tick(who, ch, next)

    private var typedAt = 0L
    /** 打字：一下一聲，打得很快也不會糊成一片。 */
    fun type() {
        Idle.typing()
        val now = SystemClock.uptimeMillis()
        if (now - typedAt < 42) return
        typedAt = now
        play(Cue.TYPE)
    }

    /** 有自己的聲音就用自己的，沒有才補一聲輕的「點」。 */
    inline fun tap(cue: Cue = Cue.TAP, action: () -> Unit) { val n = plays; action(); if (plays == n) play(cue) }
}
