// File: app/src/main/java/app/everley/lifaos/audio/Soundscape.kt
package app.everley.lifaos.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Build
import android.os.Handler
import android.os.Looper
import app.everley.lifaos.data.preferences.NoiseKind
import app.everley.lifaos.data.preferences.UserPrefs
import app.everley.lifaos.worker.TimerController
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/** 島上的一段音樂。 */
data class IslandTune(val id: String, val name: String, val note: String, val icon: String, val from: Int)

/**
 * 島上現在該有什麼聲音：看時間挑音樂，看天氣和時段挑環境音；
 * 你在聽歌、錄音、開白噪音或八音盒的時候自己讓開；安全屋和睡前只留最輕的。
 */
object Soundscape {
    val tunes = listOf(
        IslandTune("dawn", "天快亮了", "凌晨四點到七點", "cloud", 4),
        IslandTune("morning", "晨光", "早上七點到十點", "sun", 7),
        IslandTune("late", "曬被子", "十點到下午一點", "bed", 10),
        IslandTune("afternoon", "午後的窗邊", "一點到四點", "window", 13),
        IslandTune("road", "回家的路", "四點到六點", "leaf", 16),
        IslandTune("supper", "晚飯香", "六點到八點", "bowl", 18),
        IslandTune("night", "夜裡的小屋", "八點到十一點", "lamp", 20),
        IslandTune("moon", "月亮掛好了", "十一點到凌晨四點", "moon", 23),
    )
    /** 有些時候和地方有自己的一首 */
    val places = listOf(
        IslandTune("eaves", "屋簷下", "下雨的時候", "rain", -1), IslandTune("teahouse", "角落的茶", "茶話和霖蘅的角落", "teacup", -1),
        IslandTune("paper", "一張紙", "計時器在跑的時候", "timer", -1), IslandTune("slime", "史萊姆來了", "Boss 討伐", "sword", -1),
    )
    private fun place(id: String) = places.first { it.id == id }
    fun tuneAt(hour: Int): IslandTune = tunes.lastOrNull { hour >= it.from } ?: tunes.last()

    private val main = Handler(Looper.getMainLooper())
    private var app: Context? = null
    private val am by lazy { app?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    @Volatile private var front = false
    private var hub = "home"
    private var page = ""
    private var others = false
    private var watching = false
    private var prefs = UserPrefs()
    /** 首頁的天氣是不是在下雨 */
    private var rain = false
    /** 在設定的聲音頁試聽某一段；空字串就是照時間 */
    private val _trial = MutableStateFlow("")
    val trial: StateFlow<String> = _trial
    private val _now = MutableStateFlow<IslandTune?>(null)
    /** 現在正在放的那一段；沒有就是 null */
    val now: StateFlow<IslandTune?> = _now
    private val _why = MutableStateFlow("")
    /** 為什麼現在沒有音樂（給聲音頁說明用） */
    val why: StateFlow<String> = _why
    private var peekAmb = false
    private var peekTune = false

    /** 這些地方要安靜：只留環境音，點按的聲音也小一點。 */
    private val calmHubs = setOf("haven")
    private val calmPages = setOf("sats", "lamp", "nightlamp", "sleep", "sanctuary", "escape", "journal", "safety", "grief")

    fun init(c: Context) {
        app = c.applicationContext
        SoundFx.init(c); LoopMixer.init(c)
        // 錄音、聽聲音筆記、開白噪音或八音盒：一變就重新決定，不用等下一次整理
        scope.launch { combine(VoiceNotes.recording, VoiceNotes.playing, NoisePlayer.playing, MusicBox.playing) { _, _, _, _ -> }.collect { refresh() } }
    }
    private val scope = MainScope()
    /** App 現在是不是在前面；通知靠它決定要不要自己響 */
    val inFront: Boolean get() = front

    /** App 到前景／離開。離開就全部停，不在背景放音樂。 */
    fun front(on: Boolean) {
        front = on
        if (on) { watch(); main.postDelayed(beat, 700) } else { main.removeCallbacks(beat); _trial.value = ""; refresh() }
    }

    private val beat = object : Runnable { override fun run() { main.removeCallbacks(this); refresh(); if (front) main.postDelayed(this, 20_000) } }

    /** 在聽別的 App 的歌時，島上的音樂自己停；我們自己的聲音都標成遊戲，不會認錯。 */
    private fun watch() {
        if (watching) return
        watching = true
        if (Build.VERSION.SDK_INT >= 26) runCatching {
            am?.registerAudioPlaybackCallback(object : AudioManager.AudioPlaybackCallback() {
                override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>) { hear(configs) }
            }, main)
            am?.activePlaybackConfigurations?.let { hear(it) }
        }
    }

    private fun hear(l: List<AudioPlaybackConfiguration>) {
        val o = l.any { it.audioAttributes.usage == AudioAttributes.USAGE_MEDIA }
        if (o != others) { others = o; main.removeCallbacks(beat); main.postDelayed(beat, if (o) 0 else 2500) }
    }

    fun use(p: UserPrefs) {
        prefs = p
        SoundFx.enabled = p.sound; SoundFx.appSounds = p.appSounds; SoundFx.followRinger = p.sndFollow
        SoundFx.setTone(p.sndTone)
        SoundFx.setVolume(SndGroup.TAP, p.sndTap); SoundFx.setVolume(SndGroup.TALK, p.sndTalk); SoundFx.setVolume(SndGroup.AMB, p.sndAmb)
        SoundFx.setVolume(SndGroup.MUSIC, p.sndMusic); SoundFx.setVolume(SndGroup.ALERT, p.sndAlert)
        refresh()
    }

    fun at(hubId: String, appId: String) { if (hub != hubId || page != appId) { hub = hubId; page = appId; refresh() } }
    fun weather(rainy: Boolean) { if (rain != rainy) { rain = rainy; refresh() } }
    /** 試聽一段（再按一次就停，回到照時間）。 */
    fun trial(id: String) { _trial.value = if (_trial.value == id) "" else id; refresh() }

    private val unpeek = Runnable { peekAmb = false; peekTune = false; refresh() }
    /** 調音量的時候，就算現在沒有環境音或音樂，也先放幾秒給你聽大小。 */
    fun peek(music: Boolean) {
        if (music) peekTune = true else peekAmb = true
        main.removeCallbacks(unpeek); main.postDelayed(unpeek, 5000)
        refresh()
    }

    fun refresh() {
        if (Looper.myLooper() != Looper.getMainLooper()) { main.post { refresh() }; return }
        val t = LocalDateTime.now()
        val h = t.hour
        val quietPlace = hub in calmHubs || page in calmPages
        SoundFx.quiet = if (prefs.sndNight && (h >= 22 || h < 7)) 0.5f else 1f
        SoundFx.calm = if (quietPlace) 0.6f else 1f
        SoundFx.hush = VoiceNotes.recording.value
        if (Build.VERSION.SDK_INT < 26 && !LoopMixer.alive) others = runCatching { am?.isMusicActive == true }.getOrDefault(false)
        val try1 = (tunes + places).firstOrNull { it.id == _trial.value }
        val stop = when {
            !front -> "沒有打開 App"
            !prefs.sound -> "App 的喇叭關著"
            SoundFx.hush -> "正在錄音"
            VoiceNotes.playing.value.isNotBlank() -> "正在聽聲音筆記"
            runCatching { am?.mode ?: AudioManager.MODE_NORMAL }.getOrDefault(AudioManager.MODE_NORMAL) != AudioManager.MODE_NORMAL -> "正在通話"
            prefs.sndFollow && runCatching { am?.ringerMode != AudioManager.RINGER_MODE_NORMAL }.getOrDefault(false) -> "手機開著靜音"
            NoisePlayer.playing.value != NoiseKind.OFF -> "正在放白噪音"
            MusicBox.playing.value.isNotBlank() -> "正在放八音盒"
            others -> "你正在聽別的聲音"
            else -> ""
        }
        val tune = when {
            stop.isNotEmpty() -> null
            try1 != null -> try1
            peekTune -> tuneAt(h)
            !prefs.sndMusicOn || prefs.sndMusic < 0.02f || prefs.lowStim -> null
            quietPlace -> null
            page == "boss" -> place("slime")
            app?.let { TimerController.load(it).running } == true -> place("paper")
            page == "tea" || hub == "tea" -> place("teahouse")
            rain -> place("eaves")
            else -> tuneAt(h)
        }
        _why.value = stop.ifEmpty { if (tune != null) "" else if (!prefs.sndMusicOn || prefs.sndMusic < 0.02f) "音樂關著" else if (prefs.lowStim) "低刺激模式不放音樂" else "這裡只留最輕的聲音" }
        val amb = if (peekAmb && stop.isEmpty()) (if (rain || h !in 5..9) "rain" else "birds") else if (stop.isNotEmpty() || prefs.sndAmb < 0.02f || prefs.lowStim) null else when {
            rain && prefs.rainSound -> "rain"
            // 每一區的空氣不一樣
            quietPlace -> "haven"
            page in setOf("shop", "gacha", "vault", "pockets", "bag", "craft") -> "market"
            hub == "workshop" -> "studio"
            h in 5..9 -> "birds"
            // 蟲鳴只在暖的月份
            h in 18..23 && t.monthValue in 4..11 -> "crickets"
            h in 18..23 -> "wind"
            else -> null
        }
        _now.value = tune
        LoopMixer.set(buildSet { tune?.let { add("m_${it.id}_${SoundFx.tone.first()}") }; amb?.let { add("a_$it") } })
    }
}
