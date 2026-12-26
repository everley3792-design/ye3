// File: app/src/main/java/app/everley/lifaos/net/Songs.kt
package app.everley.lifaos.net

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder

data class Song(val title: String, val artist: String = "", val yt: String = "", val link: String = "")

object Songs {
    private val YT = Regex("(?:youtu\\.be/|youtube\\.com/(?:watch\\?(?:[^\\s]*&)?v=|shorts/|embed/|live/)|music\\.youtube\\.com/watch\\?(?:[^\\s]*&)?v=)([A-Za-z0-9_-]{11})")
    private val SP = Regex("https://open\\.spotify\\.com/[^\\s]+|https://spotify\\.link/[^\\s]+")
    fun ytId(s: String): String = YT.find(s)?.groupValues?.get(1).orEmpty()
    fun spotify(s: String): String = SP.find(s)?.value.orEmpty()
    fun isSong(s: String): Boolean = ytId(s).isNotEmpty() || spotify(s).isNotEmpty()
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun plain(s: String) = s.replace("&amp;", "&").replace("&#39;", "'").replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">")

    /** 貼進來的連結是哪一首：問 YouTube／Spotify 公開的 oEmbed，拿不到就用原本的字 */
    suspend fun lookup(text: String): Song? {
        val y = ytId(text); val s = spotify(text)
        val url = if (y.isNotEmpty()) "https://www.youtube.com/oembed?format=json&url=" + enc("https://www.youtube.com/watch?v=$y") else if (s.isNotEmpty()) "https://open.spotify.com/oembed?url=" + enc(s) else return null
        val o = Online.get(url)?.let { runCatching { Json.parseToJsonElement(it).jsonObject }.getOrNull() }
        val t = o?.get("title")?.jsonPrimitive?.content.orEmpty(); val a = o?.get("author_name")?.jsonPrimitive?.content.orEmpty()
        val left = text.replace(Regex("https?://\\S+"), "").trim()
        return Song(t.ifBlank { left.ifBlank { "一首歌" } }, a.removeSuffix(" - Topic"), y, if (y.isNotEmpty()) "https://youtu.be/$y" else s)
    }

    /** 在 App 裡搜尋（要有自己的金鑰）。null 是沒成功，空清單是找不到。 */
    suspend fun search(q: String, key: String): List<Song>? {
        val j = Online.get("https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&videoEmbeddable=true&maxResults=15&relevanceLanguage=zh-Hant&regionCode=TW&q=${enc(q)}&key=${enc(key)}") ?: return null
        return runCatching {
            Json.parseToJsonElement(j).jsonObject.getValue("items").jsonArray.mapNotNull { e ->
                val o = e.jsonObject; val id = (o["id"] as? JsonObject)?.get("videoId")?.jsonPrimitive?.content ?: return@mapNotNull null; val s = o.getValue("snippet").jsonObject
                Song(plain(s["title"]?.jsonPrimitive?.content.orEmpty()), plain(s["channelTitle"]?.jsonPrimitive?.content.orEmpty()).removeSuffix(" - Topic"), id, "https://youtu.be/$id")
            }
        }.getOrNull()
    }

    fun has(c: Context, pkg: String): Boolean = runCatching { c.packageManager.getPackageInfo(pkg, 0); true }.getOrDefault(false)

    /** Spotify：有連結就打開那首；沒有就請它「播放這首歌」，Premium 會直接開始放 */
    fun spotify(c: Context, s: Song): Boolean {
        if ("spotify" in s.link) return Online.open(c, s.link)
        val i = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).setPackage("com.spotify.music").putExtra(MediaStore.EXTRA_MEDIA_FOCUS, MediaStore.Audio.Media.ENTRY_CONTENT_TYPE)
            .putExtra(MediaStore.EXTRA_MEDIA_TITLE, s.title).putExtra(MediaStore.EXTRA_MEDIA_ARTIST, s.artist).putExtra(SearchManager.QUERY, "${s.title} ${s.artist}".trim()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { c.startActivity(i); true }.getOrDefault(false)) return true
        val q = Uri.encode("${s.title} ${s.artist}".trim())
        return runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("spotify:search:$q")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false) || Online.open(c, "https://open.spotify.com/search/$q")
    }
    fun youtube(c: Context, s: Song): Boolean = Online.open(c, if (s.yt.isNotEmpty()) "https://www.youtube.com/watch?v=${s.yt}" else "https://www.youtube.com/results?search_query=" + enc("${s.title} ${s.artist}".trim()))
}
