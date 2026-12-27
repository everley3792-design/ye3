// File: app/src/main/java/app/everley/lifaos/net/Fetch.kt
package app.everley.lifaos.net

import android.content.Context
import app.everley.lifaos.BuildConfig
import app.everley.lifaos.data.content.Academy
import app.everley.lifaos.data.repository.LifaRepository
import app.everley.lifaos.ink.Docs
import app.everley.lifaos.reader.BookIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/** 下載：只走 https，轉址到 http 的也改成 https。離開畫面會繼續，一次一本。 */
object Fetch {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = HashMap<String, Job>()
    /** id → 進度 0..1；-1 是不知道多大；-2 是失敗了 */
    private val _part = MutableStateFlow<Map<String, Float>>(emptyMap())
    val part: StateFlow<Map<String, Float>> = _part
    private fun put(id: String, v: Float?) = _part.update { m -> if (v == null) m - id else m + (id to v) }

    /** 跟著轉址走到最後，回傳已經連上的連線 */
    fun connect(url: String, hops: Int = 8, accept: String = "*/*"): HttpURLConnection {
        var u = url.replace(Regex("^http://"), "https://"); var n = 0
        while (true) {
            val c = URL(u).openConnection() as HttpURLConnection
            c.connectTimeout = 15_000; c.readTimeout = 30_000; c.instanceFollowRedirects = false; c.setRequestProperty("User-Agent", "LifaOS/${BuildConfig.VERSION_NAME} (personal study app)"); c.setRequestProperty("Accept", accept)
            val code = c.responseCode
            if (code in 300..399 && n++ < hops) { val to = c.getHeaderField("Location") ?: error("轉址不見了"); c.disconnect(); u = URL(URL(u), to).toString().replace(Regex("^http://"), "https://"); continue }
            if (code !in 200..299) { c.disconnect(); error("$code") }
            return c
        }
    }
    /** 最後真正的網址，播放器用 */
    suspend fun resolve(url: String): String = withContext(Dispatchers.IO) { runCatching { connect(url).let { c -> c.url.toString().also { runCatching { c.disconnect() } } } }.getOrDefault(url.replace(Regex("^http://"), "https://")) }

    suspend fun toFile(id: String, url: String, f: File): Boolean = withContext(Dispatchers.IO) {
        val tmp = File(f.path + ".part")
        try {
            put(id, 0f); val c = connect(url); val size = c.contentLengthLong
            c.inputStream.use { i -> tmp.outputStream().use { o -> copy(i, o, size) { put(id, it) } } }
            c.disconnect(); if (size > 0 && tmp.length() < size) error("沒下載完"); f.delete(); tmp.renameTo(f)
        } catch (e: Exception) { tmp.delete(); put(id, if (e is kotlinx.coroutines.CancellationException) null else -2f); false }
    }
    private suspend fun copy(i: InputStream, o: java.io.OutputStream, size: Long, on: (Float) -> Unit) {
        val b = ByteArray(64 * 1024); var n = 0L; var last = 0L
        while (true) { if (!currentCoroutineContext().isActive) throw kotlinx.coroutines.CancellationException(); val k = i.read(b); if (k < 0) break; o.write(b, 0, k); n += k; if (n - last > 256 * 1024) { last = n; on(if (size > 0) (n.toFloat() / size).coerceIn(0f, 1f) else -1f) } }
    }

    fun stop(id: String) { jobs.remove(id)?.cancel(); put(id, null) }
    fun busy(id: String): Boolean = jobs[id]?.isActive == true

    /** 圖書館：下載一本，自己放上書架。做完會叫 [done]（書的 id）。 */
    fun book(c: Context, repo: LifaRepository, s: Academy.Source, done: (String, String) -> Unit) {
        if (busy(s.id)) return
        val app = c.applicationContext
        jobs[s.id] = scope.launch {
            Docs.init(app); val ext = if (s.kind == "pdf") "pdf" else "epub"; val f = File(Docs.dir, "lib_${s.id}.$ext")
            val ok = f.exists() && f.length() > 0 || toFile(s.id, s.link, f)
            if (ok) { val b = BookIn.adopt(repo.database, "doc:${f.name}", ext, s.title, s.by.substringBefore('・'), s.id); if (b.id.isBlank()) put(s.id, -2f) else { put(s.id, null); withContext(Dispatchers.Main) { done(b.id, b.title) } } }
        }
    }
}
