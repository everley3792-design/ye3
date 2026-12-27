// File: app/src/main/java/app/everley/lifaos/net/Meta.kt
package app.everley.lifaos.net

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Threads 和 Instagram：用你自己的權杖，只碰你自己的帳號。
 * 權杖在保險箱裡（[Safe]），60 天會到期，用過四十天就自動續。圖片不經過這裡，走系統分享。
 */
object Meta {
    enum class Place(val key: String, val zh: String, val host: String, val icon: String) { THREADS("threads", "Threads", "https://graph.threads.net/v1.0/", "chat"), IG("ig", "Instagram", "https://graph.instagram.com/v23.0/", "image") }
    class Post(val id: String, val text: String, val at: String, val link: String)
    class Reply(val id: String, val who: String, val text: String, val at: String, val post: String)
    class Out<T>(val v: T?, val why: String = "")
    private val tick = mutableIntStateOf(0)
    @Composable fun watch() { tick.intValue }
    private fun p(c: Context) = c.getSharedPreferences("lifa_meta", Context.MODE_PRIVATE)
    fun name(c: Context, w: Place): String = p(c).getString("${w.key}_name", "").orEmpty()
    fun ready(c: Context, w: Place): Boolean = name(c, w).isNotBlank() && Online.on(c, Wire.SOCIAL)
    fun until(c: Context, w: Place): Long = p(c).getLong("${w.key}_until", 0L)
    fun off(c: Context, w: Place) { Safe.put(c, w.key, ""); p(c).edit().remove("${w.key}_name").remove("${w.key}_id").remove("${w.key}_until").remove("${w.key}_at").apply(); tick.intValue++ }
    private fun why(code: Int, j: JsonObject?): String { val e = j?.get("error")?.jsonObject; val n = e?.get("code")?.jsonPrimitive?.intOrNull ?: 0; return when { n == 190 || code == 401 -> "權杖過期或不對，重新產生一個貼上。"; n == 10 || n == 200 || code == 403 -> "這個權杖少了權限，產生的時候把需要的都勾起來。"; n == 4 || n == 17 || n == 32 || code == 429 -> "今天問得太多次了，晚一點再試。"; code == 0 -> "連不上，等一下再試。"; else -> "沒有成功（$code）。" } }

    /** 權杖放在標頭送，不寫在網址裡；對方說沒收到，才照官方文件放進表單或網址 */
    private fun call(url: String, token: String, form: Map<String, String>?, plain: Boolean = false): Pair<Int, JsonObject?> {
        var c: HttpURLConnection? = null
        return try {
            val f = if (form != null && plain) form + ("access_token" to token) else form; val u = if (form == null && plain) url + (if ('?' in url) "&" else "?") + "access_token=" + URLEncoder.encode(token, "UTF-8") else url
            c = (URL(u).openConnection() as HttpURLConnection).apply { connectTimeout = 10_000; readTimeout = 15_000; setRequestProperty("Accept", "application/json"); if (!plain) setRequestProperty("Authorization", "Bearer $token"); if (f != null) { requestMethod = "POST"; doOutput = true; setRequestProperty("Content-Type", "application/x-www-form-urlencoded"); outputStream.use { o -> o.write(f.entries.joinToString("&") { "${it.key}=${URLEncoder.encode(it.value, "UTF-8")}" }.toByteArray()) } } }
            val code = c.responseCode; val s = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty(); code to runCatching { Json.parseToJsonElement(s).jsonObject }.getOrNull()
        } catch (_: Exception) { 0 to null } finally { c?.disconnect() }
    }
    private fun ask(url: String, token: String, form: Map<String, String>? = null): Pair<Int, JsonObject?> { val a = call(url, token, form); val said = a.second?.get("error")?.jsonObject; val none = a.first in 400..401 && said?.get("message")?.jsonPrimitive?.contentOrNull.orEmpty().contains("access token", true) && said?.get("code")?.jsonPrimitive?.intOrNull != 190; val r = if (none) call(url, token, form, true) else a; Online.mark(Wire.SOCIAL, r.first in 200..299); return r }
    private fun JsonObject.s(k: String) = this[k]?.jsonPrimitive?.contentOrNull.orEmpty()

    /** 貼上權杖：先問它是誰的，對了才收進保險箱 */
    suspend fun connect(c: Context, w: Place, token: String): Out<String> = withContext(Dispatchers.IO) {
        if (!Online.connected(c)) return@withContext Out(null, "現在沒有網路。"); val (code, j) = ask(w.host + "me?fields=" + if (w == Place.IG) "user_id,username" else "id,username", token.trim()); val n = j?.s("username").orEmpty(); val id = j?.s("user_id").orEmpty().ifBlank { j?.s("id").orEmpty() }
        if (code !in 200..299 || n.isBlank()) return@withContext Out(null, why(code, j)); if (!Safe.put(c, w.key, token.trim())) return@withContext Out(null, "手機的保險箱現在不能用，重開機再試。")
        p(c).edit().putString("${w.key}_name", n).putString("${w.key}_id", id).putLong("${w.key}_at", System.currentTimeMillis()).putLong("${w.key}_until", System.currentTimeMillis() + 60 * 86_400_000L).apply(); renew(c, w, true); withContext(Dispatchers.Main) { tick.intValue++ }; Out(n)
    }
    /** 用過四十天就換一次新的；短效的權杖換不了，會留著原本的 */
    private fun renew(c: Context, w: Place, now: Boolean = false) {
        val at = p(c).getLong("${w.key}_at", 0L); if (!now && System.currentTimeMillis() - at < 40 * 86_400_000L) return; val t = Safe.get(c, w.key); if (t.isBlank()) return
        val u = if (w == Place.THREADS) "https://graph.threads.net/refresh_access_token?grant_type=th_refresh_token" else "https://graph.instagram.com/refresh_access_token?grant_type=ig_refresh_token"; val (code, j) = ask(u, t); val n = j?.s("access_token").orEmpty()
        if (code in 200..299 && n.isNotBlank()) { Safe.put(c, w.key, n); p(c).edit().putLong("${w.key}_at", System.currentTimeMillis()).putLong("${w.key}_until", System.currentTimeMillis() + (j?.s("expires_in")?.toLongOrNull() ?: 5_184_000L) * 1000).apply() }
    }
    private suspend fun <T> run(c: Context, w: Place, f: (String, String) -> Out<T>): Out<T> = withContext(Dispatchers.IO) { if (!Online.on(c, Wire.SOCIAL)) return@withContext Out(null, "「Threads 與 Instagram」的連網開關是關著的。"); if (!Online.connected(c)) return@withContext Out(null, "現在沒有網路。"); renew(c, w); val t = Safe.get(c, w.key); if (t.isBlank()) Out(null, "還沒放權杖。") else f(t, p(c).getString("${w.key}_id", "").orEmpty()) }

    /** 直接發一則純文字到 Threads；[to] 是要回覆的那一則 */
    suspend fun publish(c: Context, text: String, to: String = ""): Out<String> = run(c, Place.THREADS) { t, id ->
        val (a, j) = ask(Place.THREADS.host + "$id/threads", t, buildMap { put("media_type", "TEXT"); put("text", text.take(500)); if (to.isNotBlank()) put("reply_to_id", to) }); val box = j?.s("id").orEmpty(); if (box.isBlank()) return@run Out(null, why(a, j))
        // 官方說容器要一點時間才準備好
        Thread.sleep(1500); var last: Pair<Int, JsonObject?> = 0 to null; repeat(3) { last = ask(Place.THREADS.host + "$id/threads_publish", t, mapOf("creation_id" to box)); val n = last.second?.s("id").orEmpty(); if (n.isNotBlank()) return@run Out(n); if (last.first == 0) return@run Out(null, "送出去之後斷線了。先到 Threads 看看有沒有發成功，再決定要不要重發。"); Thread.sleep(2500) }; Out(null, why(last.first, last.second))
    }
    suspend fun answer(c: Context, w: Place, reply: String, text: String): Out<String> = if (w == Place.THREADS) publish(c, text, reply) else run(c, w) { t, _ -> val (a, j) = ask(w.host + "$reply/replies", t, mapOf("message" to text)); j?.s("id")?.takeIf { it.isNotBlank() }?.let { Out(it) } ?: Out(null, why(a, j)) }

    suspend fun posts(c: Context, w: Place): Out<List<Post>> = run(c, w) { t, _ ->
        val (a, j) = ask(w.host + if (w == Place.THREADS) "me/threads?fields=id,text,timestamp,permalink&limit=25" else "me/media?fields=id,caption,timestamp,permalink&limit=25", t); val l = j?.get("data")?.jsonArray ?: return@run Out(null, why(a, j)); Out(l.map { it.jsonObject }.map { Post(it.s("id"), it.s("text").ifBlank { it.s("caption") }, it.s("timestamp"), it.s("permalink")) })
    }
    /** 一則的數字：views reach likes replies shares saved */
    suspend fun numbers(c: Context, w: Place, id: String): Out<Map<String, Int>> = run(c, w) { t, _ -> val (a, j) = ask(w.host + "$id/insights?metric=" + if (w == Place.THREADS) "views,likes,replies,reposts,quotes,shares" else "reach,views,likes,comments,shares,saved", t); val l = j?.get("data")?.jsonArray ?: return@run Out(null, why(a, j)); Out(l.map { it.jsonObject }.associate { o -> o.s("name") to (runCatching { o["values"]!!.jsonArray[0].jsonObject["value"]!!.jsonPrimitive.int }.getOrNull() ?: 0) }) }
    suspend fun replies(c: Context, w: Place, id: String): Out<List<Reply>> = run(c, w) { t, _ -> val (a, j) = ask(w.host + if (w == Place.THREADS) "$id/replies?fields=id,text,username,timestamp" else "$id/comments?fields=id,text,username,timestamp", t); val l = j?.get("data")?.jsonArray ?: return@run Out(null, why(a, j)); val me = name(c, w); Out(l.map { it.jsonObject }.map { Reply(it.s("id"), it.s("username"), it.s("text"), it.s("timestamp"), id) }.filter { !it.who.equals(me, true) && it.text.isNotBlank() }) }
}
