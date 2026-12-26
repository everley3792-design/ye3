// File: app/src/main/java/app/everley/lifaos/data/preferences/UserPrefsDataStore.kt
package app.everley.lifaos.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.lifaPrefs: DataStore<Preferences> by preferencesDataStore(name = "lifa_prefs")

/** 三種護眼主題，一律免費，絕不放進商城。 */
enum class ThemeMode(val label: String) { NOOK("島嶼晨光"), SWITCH("蜜桃午後"), TWILIGHT("黃昏星空") }

/** 三檔能量：低電量求生（鬱期）／穩定推進／躁期能量導流。 */
enum class EnergyMode(val label: String, val short: String) {
    LOW("低電量求生模式", "低電量"), STEADY("穩定推進", "穩定"), SURGE("躁期能量導流模式", "導流")
}

/** 白噪音種類（程式合成，無外部音檔）。 */
enum class NoiseKind(val label: String) { OFF("關閉"), RAIN("微雨"), BREEZE("微風"), STREAM("小溪"), FOREST("森林"), FIRE("暖爐"), BROWN("深沉白噪") }

data class UserPrefs(
    val theme: ThemeMode = ThemeMode.NOOK,
    val lowStim: Boolean = false,
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val noise: NoiseKind = NoiseKind.OFF,
    val energy: EnergyMode = EnergyMode.STEADY,
    val coolingLock: Boolean = false,
    val lockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val affEnabled: Boolean = true,
    val affIntervalMin: Int = 120,
    /** 清醒時段（以「一天第幾分鐘」表示） */
    val wakeStartMin: Int = 9 * 60,
    val wakeEndMin: Int = 23 * 60,
    /** 勿擾時段（可跨午夜） */
    val dndStartMin: Int = 0,
    val dndEndMin: Int = 0,
    /** 間隔小於 15 分鐘時，改用 AlarmManager 單次鏈接 */
    val affUseAlarmChain: Boolean = false,
    val petReminders: Boolean = true,
    val backupReminder: Boolean = true,
    val lastBackupAt: String = "",
    val onboarded: Boolean = false,
    val widgetAffirmationId: String = "",
    /** 1.0 標準、1.15 大、1.3 特大 */
    val fontScale: Float = 1f,
    /** 最近使用的 App 畫面裡不顯示內容 */
    val hideRecents: Boolean = false,
    /** 通知只說「有新消息」，不顯示內容 */
    val quietNotify: Boolean = false,
    /** 茶話、回診與吃藥這些私密的通知，只寫「有一封信」 */
    val privateNotify: Boolean = true,
    /** 快速藏起來：off｜flip（翻面）｜shake（搖一搖） */
    val quickHide: String = "off",
    /** 離開幾分鐘後重新上鎖；0 是馬上 */
    val relockMin: Int = 5,
    /** 動畫；低刺激模式打開時會先一起關掉，之後可以單獨打開 */
    val anim: Boolean = true,
    /** 打開 App 時各自的小音 */
    val appSounds: Boolean = true,
    /** 首頁下雨的日子有很小聲的雨聲 */
    val rainSound: Boolean = true,
    /** 任天堂手把：A 在右邊確認、B 在下面返回 */
    val padSwap: Boolean = false,
    /** 每天自動備份到你選的資料夾（系統給的資料夾網址；空字串＝沒有） */
    val backupTree: String = "",
    val backupTreeAt: String = "",
    /** 整個 App 都要解鎖才能看（預設只鎖茶話、日記、安全屋） */
    val lockAll: Boolean = false,
    /** 新放進來的照片留大一點的尺寸 */
    val bigPhotos: Boolean = false,
    /** 音色：wood 木琴｜glass 玻璃｜felt 毛氈 */
    val sndTone: String = "wood",
    /** 五條音量（0～1），都疊在手機的媒體音量上面 */
    val sndTap: Float = 0.70f,
    val sndTalk: Float = 0.60f,
    val sndAmb: Float = 0.38f,
    val sndMusic: Float = 0.30f,
    val sndAlert: Float = 0.80f,
    /** 島上的音樂 */
    val sndMusicOn: Boolean = true,
    /** 晚上十點到早上七點自動小聲 */
    val sndNight: Boolean = true,
    /** 手機開靜音的時候跟著安靜（預設不跟，和遊戲一樣看媒體音量） */
    val sndFollow: Boolean = false,
) {
    val hasPin: Boolean get() = pinHash.isNotBlank()
}

class UserPrefsDataStore(private val context: Context) {
    private object K {
        val theme = stringPreferencesKey("theme")
        val lowStim = booleanPreferencesKey("low_stim")
        val sound = booleanPreferencesKey("sound")
        val haptics = booleanPreferencesKey("haptics")
        val noise = stringPreferencesKey("noise")
        val energy = stringPreferencesKey("energy")
        val coolingLock = booleanPreferencesKey("cooling_lock")
        val lockEnabled = booleanPreferencesKey("lock_enabled")
        val biometric = booleanPreferencesKey("biometric")
        val pinHash = stringPreferencesKey("pin_hash")
        val pinSalt = stringPreferencesKey("pin_salt")
        val affEnabled = booleanPreferencesKey("aff_enabled")
        val affInterval = intPreferencesKey("aff_interval")
        val wakeStart = intPreferencesKey("wake_start")
        val wakeEnd = intPreferencesKey("wake_end")
        val dndStart = intPreferencesKey("dnd_start")
        val dndEnd = intPreferencesKey("dnd_end")
        val alarmChain = booleanPreferencesKey("alarm_chain")
        val petReminders = booleanPreferencesKey("pet_reminders")
        val backupReminder = booleanPreferencesKey("backup_reminder")
        val lastBackup = stringPreferencesKey("last_backup")
        val onboarded = booleanPreferencesKey("onboarded")
        val widgetAff = stringPreferencesKey("widget_aff")
        val fontScale = floatPreferencesKey("font_scale")
        val hideRecents = booleanPreferencesKey("hide_recents")
        val quietNotify = booleanPreferencesKey("quiet_notify")
        val privateNotify = booleanPreferencesKey("private_notify")
        val quickHide = stringPreferencesKey("quick_hide")
        val relockMin = intPreferencesKey("relock_min")
        val anim = booleanPreferencesKey("anim")
        val beforeLow = stringPreferencesKey("before_low")
        val appSounds = booleanPreferencesKey("app_sounds")
        val rainSound = booleanPreferencesKey("rain_sound")
        val padSwap = booleanPreferencesKey("pad_swap")
        val backupTree = stringPreferencesKey("backup_tree")
        val backupTreeAt = stringPreferencesKey("backup_tree_at")
        val lockAll = booleanPreferencesKey("lock_all")
        val bigPhotos = booleanPreferencesKey("big_photos")
        val sndTone = stringPreferencesKey("snd_tone")
        val sndTap = floatPreferencesKey("snd_tap")
        val sndTalk = floatPreferencesKey("snd_talk")
        val sndAmb = floatPreferencesKey("snd_amb")
        val sndMusic = floatPreferencesKey("snd_music")
        val sndAlert = floatPreferencesKey("snd_alert")
        val sndMusicOn = booleanPreferencesKey("snd_music_on")
        val sndNight = booleanPreferencesKey("snd_night")
        val sndFollow = booleanPreferencesKey("snd_follow")
        val legacyFolders = stringSetPreferencesKey("aff_folders")
    }

    val prefs: Flow<UserPrefs> = context.lifaPrefs.data.map { p ->
        UserPrefs(
            theme = p[K.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.NOOK,
            lowStim = p[K.lowStim] ?: false,
            // 舊版的低刺激模式會直接蓋掉音效；還沒存過「動畫」開關的，就照舊版的樣子
            sound = (p[K.sound] ?: true) && !((p[K.lowStim] ?: false) && p[K.anim] == null),
            haptics = p[K.haptics] ?: true,
            noise = p[K.noise]?.let { runCatching { NoiseKind.valueOf(it) }.getOrNull() } ?: NoiseKind.OFF,
            energy = p[K.energy]?.let { runCatching { EnergyMode.valueOf(it) }.getOrNull() } ?: EnergyMode.STEADY,
            coolingLock = p[K.coolingLock] ?: false,
            lockEnabled = p[K.lockEnabled] ?: false,
            biometricEnabled = p[K.biometric] ?: false,
            pinHash = p[K.pinHash] ?: "",
            pinSalt = p[K.pinSalt] ?: "",
            affEnabled = p[K.affEnabled] ?: true,
            affIntervalMin = p[K.affInterval] ?: 120,
            wakeStartMin = p[K.wakeStart] ?: (9 * 60),
            wakeEndMin = p[K.wakeEnd] ?: (23 * 60),
            dndStartMin = p[K.dndStart] ?: 0,
            dndEndMin = p[K.dndEnd] ?: 0,
            affUseAlarmChain = p[K.alarmChain] ?: false,
            petReminders = p[K.petReminders] ?: true,
            backupReminder = p[K.backupReminder] ?: true,
            lastBackupAt = p[K.lastBackup] ?: "",
            onboarded = p[K.onboarded] ?: false,
            widgetAffirmationId = p[K.widgetAff] ?: "",
            fontScale = p[K.fontScale] ?: 1f,
            hideRecents = p[K.hideRecents] ?: false,
            quietNotify = p[K.quietNotify] ?: false,
            privateNotify = p[K.privateNotify] ?: true,
            quickHide = p[K.quickHide] ?: "off",
            relockMin = p[K.relockMin] ?: 5,
            anim = p[K.anim] ?: !(p[K.lowStim] ?: false),
            appSounds = p[K.appSounds] ?: true,
            rainSound = p[K.rainSound] ?: true,
            padSwap = p[K.padSwap] ?: false,
            backupTree = p[K.backupTree] ?: "",
            backupTreeAt = p[K.backupTreeAt] ?: "",
            lockAll = p[K.lockAll] ?: false,
            bigPhotos = p[K.bigPhotos] ?: false,
            sndTone = p[K.sndTone] ?: "wood",
            sndTap = p[K.sndTap] ?: 0.70f,
            sndTalk = p[K.sndTalk] ?: 0.60f,
            sndAmb = p[K.sndAmb] ?: 0.38f,
            sndMusic = p[K.sndMusic] ?: 0.30f,
            sndAlert = p[K.sndAlert] ?: 0.80f,
            sndMusicOn = p[K.sndMusicOn] ?: true,
            sndNight = p[K.sndNight] ?: true,
            sndFollow = p[K.sndFollow] ?: false,
        )
    }

    suspend fun current(): UserPrefs = prefs.first()

    suspend fun setTheme(v: ThemeMode) = context.lifaPrefs.edit { it[K.theme] = v.name }
    /** 低刺激是一個起點：打開時動畫、震動、音效一起關，之後每一項都可以單獨打開；關掉時回到原本的樣子。 */
    suspend fun setLowStim(v: Boolean) = context.lifaPrefs.edit {
        if (v == (it[K.lowStim] ?: false)) return@edit
        if (v) {
            it[K.beforeLow] = listOf(it[K.anim] ?: true, it[K.sound] ?: true, it[K.haptics] ?: true).joinToString("") { b -> if (b) "1" else "0" }
            it[K.anim] = false; it[K.sound] = false; it[K.haptics] = false
        } else {
            val was = it[K.beforeLow] ?: "111"
            it[K.anim] = was.getOrNull(0) != '0'; it[K.sound] = was.getOrNull(1) != '0'; it[K.haptics] = was.getOrNull(2) != '0'
        }
        it[K.lowStim] = v
    }
    suspend fun setAnim(v: Boolean) = context.lifaPrefs.edit { it[K.anim] = v }
    suspend fun setAppSounds(v: Boolean) = context.lifaPrefs.edit { it[K.appSounds] = v }
    suspend fun setRainSound(v: Boolean) = context.lifaPrefs.edit { it[K.rainSound] = v }
    suspend fun setPadSwap(v: Boolean) = context.lifaPrefs.edit { it[K.padSwap] = v }
    suspend fun setBackupTree(v: String) = context.lifaPrefs.edit { it[K.backupTree] = v; if (v.isBlank()) it.remove(K.backupTreeAt) }
    suspend fun setLockAll(v: Boolean) = context.lifaPrefs.edit { it[K.lockAll] = v }
    suspend fun setBigPhotos(v: Boolean) = context.lifaPrefs.edit { it[K.bigPhotos] = v }
    suspend fun setTone(v: String) = context.lifaPrefs.edit { it[K.sndTone] = v }
    suspend fun setSndVolume(g: app.everley.lifaos.audio.SndGroup, v: Float) = context.lifaPrefs.edit {
        it[when (g) {
            app.everley.lifaos.audio.SndGroup.TAP -> K.sndTap
            app.everley.lifaos.audio.SndGroup.TALK -> K.sndTalk
            app.everley.lifaos.audio.SndGroup.AMB -> K.sndAmb
            app.everley.lifaos.audio.SndGroup.MUSIC -> K.sndMusic
            app.everley.lifaos.audio.SndGroup.ALERT -> K.sndAlert
        }] = v.coerceIn(0f, 1f)
    }
    suspend fun setMusicOn(v: Boolean) = context.lifaPrefs.edit { it[K.sndMusicOn] = v }
    suspend fun setSndNight(v: Boolean) = context.lifaPrefs.edit { it[K.sndNight] = v }
    suspend fun setSndFollow(v: Boolean) = context.lifaPrefs.edit { it[K.sndFollow] = v }
    suspend fun markTreeBackup() = context.lifaPrefs.edit { it[K.backupTreeAt] = TimeUtil.nowIso() }
    suspend fun setSound(v: Boolean) = context.lifaPrefs.edit { it[K.sound] = v }
    suspend fun setHaptics(v: Boolean) = context.lifaPrefs.edit { it[K.haptics] = v }
    suspend fun setNoise(v: NoiseKind) = context.lifaPrefs.edit { it[K.noise] = v.name }
    suspend fun setEnergy(v: EnergyMode) = context.lifaPrefs.edit { it[K.energy] = v.name }
    suspend fun setCoolingLock(v: Boolean) = context.lifaPrefs.edit { it[K.coolingLock] = v }
    suspend fun setLockEnabled(v: Boolean) = context.lifaPrefs.edit { it[K.lockEnabled] = v }
    suspend fun setBiometric(v: Boolean) = context.lifaPrefs.edit { it[K.biometric] = v }
    suspend fun setFontScale(v: Float) = context.lifaPrefs.edit { it[K.fontScale] = v.coerceIn(0.85f, 1.4f) }
    suspend fun setHideRecents(v: Boolean) = context.lifaPrefs.edit { it[K.hideRecents] = v }
    suspend fun setPrivateNotify(v: Boolean) = context.lifaPrefs.edit { it[K.privateNotify] = v }
    suspend fun setQuietNotify(v: Boolean) = context.lifaPrefs.edit { it[K.quietNotify] = v }
    suspend fun setQuickHide(v: String) = context.lifaPrefs.edit { it[K.quickHide] = v }
    suspend fun setRelockMin(v: Int) = context.lifaPrefs.edit { it[K.relockMin] = v }
    suspend fun setOnboarded(v: Boolean) = context.lifaPrefs.edit { it[K.onboarded] = v }
    suspend fun setPetReminders(v: Boolean) = context.lifaPrefs.edit { it[K.petReminders] = v }
    suspend fun setBackupReminder(v: Boolean) = context.lifaPrefs.edit { it[K.backupReminder] = v }
    suspend fun markBackupDone() = context.lifaPrefs.edit { it[K.lastBackup] = TimeUtil.nowIso() }
    suspend fun setWidgetAffirmation(id: String) = context.lifaPrefs.edit { it[K.widgetAff] = id }

    /** 推播設定。小於 15 分鐘時自動切到 AlarmManager 鏈接模式（WorkManager Periodic 最短 15 分鐘）。 */
    suspend fun setAffirmationSchedule(
        enabled: Boolean,
        intervalMin: Int,
        wakeStartMin: Int,
        wakeEndMin: Int,
        dndStartMin: Int,
        dndEndMin: Int,
    ) = context.lifaPrefs.edit {
        val iv = intervalMin.coerceIn(1, 24 * 60)
        it[K.affEnabled] = enabled
        it[K.affInterval] = iv
        it[K.wakeStart] = wakeStartMin.coerceIn(0, 24 * 60 - 1)
        it[K.wakeEnd] = wakeEndMin.coerceIn(0, 24 * 60 - 1)
        it[K.dndStart] = dndStartMin.coerceIn(0, 24 * 60 - 1)
        it[K.dndEnd] = dndEndMin.coerceIn(0, 24 * 60 - 1)
        it[K.alarmChain] = iv < 15
        it.remove(K.legacyFolders)
    }

    /** 設定 4 碼（或更長）PIN；傳空字串代表清除 PIN 並關閉鎖。 */
    suspend fun setPin(pin: String) = context.lifaPrefs.edit {
        if (pin.isBlank()) {
            it.remove(K.pinHash); it.remove(K.pinSalt); it[K.lockEnabled] = false; it[K.biometric] = false
        } else {
            val salt = ByteArray(16).also { b -> SecureRandom().nextBytes(b) }
            it[K.pinSalt] = salt.toHex()
            it[K.pinHash] = hashPin(pin, salt).toHex()
            it[K.lockEnabled] = true
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val p = current()
        if (!p.hasPin) return true
        val salt = p.pinSalt.hexToBytes() ?: return false
        val expected = p.pinHash.hexToBytes() ?: return false
        return MessageDigest.isEqual(hashPin(pin, salt), expected)
    }

    private fun hashPin(pin: String, salt: ByteArray): ByteArray {
        // PBKDF2WithHmacSHA1 在 API 24 就有；PIN 本身熵很低，重點是不以明文存放。
        val spec = PBEKeySpec(pin.toCharArray(), salt, 12_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
    private fun String.hexToBytes(): ByteArray? =
        if (length % 2 != 0) null else runCatching { chunked(2).map { it.toInt(16).toByte() }.toByteArray() }.getOrNull()

    companion object {
        /** 現在是否落在「可推播」時段（清醒時段內、勿擾時段外） */
        fun inPushWindow(p: UserPrefs, minuteOfDay: Int): Boolean {
            fun within(start: Int, end: Int, m: Int): Boolean =
                if (start == end) false else if (start < end) m in start until end else (m >= start || m < end)
            val awake = if (p.wakeStartMin == p.wakeEndMin) true else within(p.wakeStartMin, p.wakeEndMin, minuteOfDay)
            val dnd = within(p.dndStartMin, p.dndEndMin, minuteOfDay)
            return awake && !dnd
        }
    }
}
