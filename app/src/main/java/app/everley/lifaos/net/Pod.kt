// File: app/src/main/java/app/everley/lifaos/net/Pod.kt
package app.everley.lifaos.net

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.util.Xml
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.worker.NowPlay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.InputStream

/** 一集節目 */
class Episode(val id: String, val show: String, val title: String, val note: String, val day: String, val url: String, val sec: Int)

/** Podcast：讀訂閱來源、播放、下載。可以調速、倒退五秒、A–B 重複。 */
object Pod {
    private fun sec(s: String): Int = s.split(':').mapNotNull { it.trim().toIntOrNull() }.fold(0) { a, b -> a * 60 + b }
    private fun day(s: String): String = runCatching { java.time.ZonedDateTime.parse(s.trim().replace("GMT", "+0000").replace("PDT", "-0700").replace("PST", "-0800").replace("EDT", "-0400").replace("EST", "-0500"), java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM yyyy HH:mm:ss Z", java.util.Locale.US)).toLocalDate().toString() }.getOrDefault("")
    fun parse(i: InputStream, max: Int = 30): List<Episode> {
        val x = Xml.newPullParser(); x.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false); x.setInput(i, null)
        val out = ArrayList<Episode>(); var show = ""; var item = false; var t = ""; var d = ""; var at = ""; var u = ""; var s = 0; var e = x.eventType
        while (e != XmlPullParser.END_DOCUMENT && out.size < max) {
            if (e == XmlPullParser.START_TAG) when (x.name) {
                "item" -> { item = true; t = ""; d = ""; at = ""; u = ""; s = 0 }
                "title" -> x.nextText().trim().let { if (item) t = it else if (show.isEmpty()) show = it }
                "description" -> if (item) d = android.text.Html.fromHtml(x.nextText(), 0).toString().trim().take(900)
                "pubDate" -> if (item) at = day(x.nextText())
                "itunes:duration" -> if (item) s = sec(x.nextText())
                "enclosure" -> if (item) u = x.getAttributeValue(null, "url").orEmpty()
            } else if (e == XmlPullParser.END_TAG && x.name == "item") { item = false; if (u.isNotBlank()) out += Episode("e" + Integer.toHexString((show + t + at).hashCode()), show, t, d, at, u, s) }
            e = x.next()
        }
        return out
    }
    suspend fun load(url: String): List<Episode>? = withContext(Dispatchers.IO) { runCatching { val c = Fetch.connect(url, accept = "application/rss+xml, application/xml, text/xml"); c.inputStream.use { parse(it) }.also { c.disconnect() } }.getOrNull() }

    private fun dir(c: Context) = File(c.filesDir, "pod").apply { mkdirs() }
    fun file(c: Context, id: String) = File(dir(c), "$id.mp3")
    fun has(c: Context, id: String) = file(c, id).let { it.exists() && it.length() > 0 }

    /** 播放器的樣子：哪一集、有沒有在播、準備好了沒 */
    class Now(val ep: Episode?, val playing: Boolean, val ready: Boolean, val fail: Boolean = false)
    private val _now = MutableStateFlow(Now(null, false, false)); val now: StateFlow<Now> = _now
    private var mp: MediaPlayer? = null; private var job: Job? = null; private val scope: CoroutineScope = MainScope()
    var speed = 1f; private set
    /** A–B 重複；-1 是還沒設 */
    val loop = MutableStateFlow(-1 to -1)
    fun position(): Int = runCatching { mp?.currentPosition ?: 0 }.getOrDefault(0)
    fun length(): Int = runCatching { if (_now.value.ready) mp?.duration ?: 0 else 0 }.getOrDefault(0)

    fun play(c: Context, ep: Episode, from: Int = 0) {
        stop(c); app.everley.lifaos.audio.Speak.stop(); app.everley.lifaos.audio.VoiceNotes.stopPlay(); val app = c.applicationContext; _now.value = Now(ep, false, false)
        job = scope.launch {
            val src = if (has(app, ep.id)) file(app, ep.id).path else Fetch.resolve(ep.url)
            runCatching {
                val m = MediaPlayer().apply { setAudioAttributes(SoundFx.attrs(music = true)); setDataSource(src) }; mp = m
                m.setOnPreparedListener { if (mp === it) { runCatching { it.seekTo(from); it.playbackParams = PlaybackParams().setSpeed(speed) }; it.start(); set(app, ep, true) } }
                m.setOnErrorListener { _, _, _ -> _now.value = Now(ep, false, false, true); NowPlay.stop(app); true }; m.setOnCompletionListener { set(app, ep, false) }; m.prepareAsync()
            }.onFailure { _now.value = Now(ep, false, false, true) }
            while (true) { delay(200); val (a, b) = loop.value; if (a >= 0 && b > a && _now.value.playing && position() >= b) seek(a) }
        }
    }
    private fun set(c: Context, ep: Episode, on: Boolean) {
        _now.value = Now(ep, on, true)
        NowPlay.show(c, NowPlay.Card(ep.title, ep.show, on, "vocab", toggle = { toggle(c) }, next = { seek(position() + 15_000) }, prev = { seek(position() - 5_000) }, stop = { stop(c) }))
    }
    fun toggle(c: Context) { val m = mp ?: return; val n = _now.value; if (!n.ready) return; runCatching { if (m.isPlaying) { m.pause(); set(c, n.ep!!, false) } else { m.start(); runCatching { m.playbackParams = PlaybackParams().setSpeed(speed) }; set(c, n.ep!!, true) } } }
    fun seek(ms: Int) { runCatching { mp?.seekTo(ms.coerceIn(0, (length() - 200).coerceAtLeast(0))) } }
    fun speed(v: Float) { speed = v; runCatching { mp?.let { if (it.isPlaying) it.playbackParams = PlaybackParams().setSpeed(v) } } }
    /** 第一次按記 A，第二次記 B，第三次取消 */
    fun mark() { val (a, b) = loop.value; val at = position(); loop.value = when { a < 0 -> at to -1; b < 0 && at > a + 500 -> a to at; else -> -1 to -1 } }
    fun stop(c: Context) { job?.cancel(); job = null; runCatching { mp?.stop() }; runCatching { mp?.release() }; mp = null; loop.value = -1 to -1; if (_now.value.ep != null) NowPlay.stop(c.applicationContext); _now.value = Now(null, false, false) }
}
