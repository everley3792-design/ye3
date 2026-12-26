// File: app/src/main/java/app/everley/lifaos/util/NoticeLog.kt
package app.everley.lifaos.util

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import org.json.JSONArray
import org.json.JSONObject

data class Notice(val at: Long, val title: String, val text: String, val icon: String, val route: String)

/** 最近的提醒和橫幅，留三天、最多八十則。錯過了可以回來看，看過就看過，沒有「未讀 99」。 */
object NoticeLog {
    private const val PREFS = "lifa_notice"
    val tick = mutableIntStateOf(0)
    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    @Synchronized fun add(c: Context, title: String, text: String, icon: String = "bell", route: String = "") {
        if (title.isBlank() && text.isBlank()) return
        val now = System.currentTimeMillis()
        val l = (listOf(Notice(now, title, text, icon, route)) + all(c).filter { !(it.text == text && now - it.at < 60_000) }).filter { now - it.at < 3 * 86_400_000L }.take(80)
        p(c).edit().putString("l", JSONArray().apply { l.forEach { put(JSONObject().put("a", it.at).put("t", it.title).put("x", it.text).put("i", it.icon).put("r", it.route)) } }.toString()).apply()
        tick.intValue++
    }
    fun all(c: Context): List<Notice> = runCatching { val a = JSONArray(p(c).getString("l", "[]")); (0 until a.length()).map { i -> a.getJSONObject(i).let { Notice(it.getLong("a"), it.optString("t"), it.optString("x"), it.optString("i", "bell"), it.optString("r")) } } }.getOrDefault(emptyList())
    fun fresh(c: Context): Int { tick.intValue; val s = p(c).getLong("seen", 0L); return all(c).count { it.at > s && it.icon == "bell" } }
    fun seen(c: Context) { p(c).edit().putLong("seen", System.currentTimeMillis()).apply(); tick.intValue++ }
    fun clear(c: Context) { p(c).edit().remove("l").apply(); tick.intValue++ }
}
