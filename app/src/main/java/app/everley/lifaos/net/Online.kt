// File: app/src/main/java/app/everley/lifaos/net/Online.kt
package app.everley.lifaos.net

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.compose.runtime.mutableIntStateOf
import app.everley.lifaos.BuildConfig
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** 每一種會連出去的功能，各有自己的開關。關掉就一個位元組都不會送出去。 */
enum class Wire(val key: String, val label: String, val icon: String, val note: String, val sends: String) {
    WEATHER("weather", "即時天氣", "cloud", "Open-Meteo 的預報和空氣品質", "只送出一組大概的座標（取到小數第二位）"),
    DICT("dict", "字典", "abc", "查英文單字的解釋和發音，也能打開劍橋辭典", "只送出你查的那個字"),
    WEB("web", "上網找", "globe", "在 App 裡開 Google 搜尋", "只送出你打的關鍵字"),
    LIBRARY("library", "圖書館與 Podcast", "book", "下載公版書、課本和節目", "只連到你按的那個網站"),
    PROF("prof", "AI 教授", "school", "用你自己的 Gemini 金鑰批改作業", "只送出你按「交給教授」的那一篇或那段錄音"),
    SOCIAL("social", "Threads 與 Instagram", "chat", "用你自己的權杖發文字、抓自己貼文的數字和留言", "只送出你按「直接發」和「回覆」的那段文字"),
}

object Online {
    private const val PREFS = "lifa_online"
    private val tick = mutableIntStateOf(0)
    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun on(c: Context, w: Wire): Boolean { tick.intValue; return p(c).getBoolean(w.key, true) }
    fun set(c: Context, w: Wire, v: Boolean) { p(c).edit().putBoolean(w.key, v).apply(); tick.intValue++ }
    fun text(c: Context, k: String, d: String = ""): String { tick.intValue; return p(c).getString("t_$k", d) ?: d }
    fun put(c: Context, k: String, v: String) { p(c).edit().putString("t_$k", v).apply(); tick.intValue++ }

    /** 每條線上次通了沒：時間、有沒有成功 */
    @Volatile private var app: Context? = null
    fun init(c: Context) { app = c.applicationContext }
    fun mark(w: Wire, ok: Boolean) { val c = app ?: return; p(c).edit().putString("l_${w.key}", "${if (ok) 1 else 0}|${TimeUtil.nowIso()}").apply() }
    fun last(c: Context, w: Wire): Pair<String, Boolean>? = p(c).getString("l_${w.key}", null)?.split('|')?.let { it[1] to (it[0] == "1") }
    private fun wire(url: String): Wire? = when { "open-meteo" in url -> Wire.WEATHER; "dictionaryapi" in url || "wiktionary" in url -> Wire.DICT; "generativelanguage" in url -> Wire.PROF; else -> Wire.LIBRARY }

    fun connected(c: Context): Boolean = runCatching {
        val m = c.getSystemService(ConnectivityManager::class.java)
        m.getNetworkCapabilities(m.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }.getOrDefault(false)

    /** 只用 https，八秒沒回就算了；失敗回 null，畫面自己決定要怎麼說。 */
    suspend fun get(url: String, max: Int = 2_000_000): String? = pull(url, max).also { s -> wire(url)?.let { mark(it, s != null) } }
    private suspend fun pull(url: String, max: Int): String? = withContext(Dispatchers.IO) {
        if (!url.startsWith("https://")) return@withContext null
        var c: HttpURLConnection? = null
        try {
            c = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000; readTimeout = 8000; setRequestProperty("User-Agent", "LifaOS/${BuildConfig.VERSION_NAME}"); setRequestProperty("Accept", "application/json")
            }
            if (c.responseCode !in 200..299) return@withContext null
            c.inputStream.use { s ->
                val out = java.io.ByteArrayOutputStream(); val b = ByteArray(16_384)
                while (true) { val n = s.read(b); if (n < 0) break; out.write(b, 0, n); if (out.size() > max) return@withContext null }
                out.toString("UTF-8")
            }
        } catch (_: Exception) { null } finally { c?.disconnect() }
    }

    /** 影片的標題和作者：YouTube 官方的公開資訊 */
    suspend fun oembed(url: String): Pair<String, String>? = get("https://www.youtube.com/oembed?format=json&url=" + java.net.URLEncoder.encode(url, "UTF-8"))?.let { r -> runCatching { org.json.JSONObject(r).let { it.optString("title") to it.optString("author_name") } }.getOrNull() }

    /** 交給手機上的瀏覽器或對應的 App */
    fun open(c: Context, url: String): Boolean = runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
}
