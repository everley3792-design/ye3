// File: app/src/main/java/app/everley/lifaos/audio/WordVoice.kt
package app.everley.lifaos.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import app.everley.lifaos.net.Online

/** 真人念的單字。沒有錄音、沒有網路，或放不出來的時候，就用手機的聲音。 */
object WordVoice {
    private var now: MediaPlayer? = null
    fun word(c: Context, url: String, text: String, british: Boolean, onFail: () -> Unit) {
        fun robot() = Speak.say(c, text, 0.85f, british, onFail)
        runCatching { now?.release() }; now = null
        if (!url.startsWith("https://") || !Online.connected(c)) return robot()
        try { now = MediaPlayer().apply { setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()); setDataSource(url); setOnPreparedListener { it.start() }; setOnCompletionListener { it.release(); if (now === it) now = null }; setOnErrorListener { m, _, _ -> m.release(); if (now === m) now = null; robot(); true }; prepareAsync() } } catch (_: Exception) { now = null; robot() }
    }
}
