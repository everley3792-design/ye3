// File: app/src/main/java/app/everley/lifaos/net/Gem.kt
package app.everley.lifaos.net

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import app.everley.lifaos.util.TimeUtil

/**
 * Gemini 模式：你按了才送，送之前先看過。心情、身體、日記、安全屋和茶話在這裡沒有開關，也沒有路可以送出去。
 * 數字由手機算好，AI 只負責說明和改文字。
 */
object Gem {
    enum class Kind(val zh: String, val icon: String, val note: String) { STUDY("課業", "school", "作業、課文和練習"), COPY("作品文案", "feather", "售設貼文、圖鑑筆記和規章"), PUBLIC("公開貼文", "globe", "準備公開發出去的字"), WORK("工作數字", "chart", "張數、金額和時數，不帶人名") }
    private val tick = mutableIntStateOf(0)
    @Composable fun watch() { tick.intValue }
    private fun p(c: Context) = c.getSharedPreferences("lifa_gem", Context.MODE_PRIVATE)
    fun set(c: Context, k: String, v: String) { p(c).edit().putString(k, v).apply(); tick.intValue++ }
    fun on(c: Context): Boolean = p(c).getString("on", "0") == "1"
    fun paid(c: Context): Boolean = p(c).getString("paid", "0") == "1"
    fun allows(c: Context, k: Kind): Boolean = p(c).getString("k_${k.name}", if (k == Kind.WORK) "0" else "1") == "1"
    fun cap(c: Context): Int = p(c).getString("cap", "200")!!.toIntOrNull() ?: 200
    fun ready(c: Context): Boolean = on(c) && Professor.key(c).isNotBlank()
    private fun month() = TimeUtil.todayKey().take(7)
    /** 這個月：次數、大約多少 token */
    fun usage(c: Context): Pair<Int, Int> { val a = p(c).getString("use_${month()}", "0,0")!!.split(','); return (a[0].toIntOrNull() ?: 0) to (a.getOrNull(1)?.toIntOrNull() ?: 0) }

    /** 送免費金鑰之前：帳號、電話、信箱、@名字、「某某的委託」裡的人名先拿掉 */
    fun clean(s: String): String = s.replace(Regex("[\\w.+-]+@[\\w-]+\\.[\\w.]+"), "（信箱）").replace(Regex("<@!?\\d+>|@[\\w\\u4e00-\\u9fff.]+"), "（名字）").replace(Regex("\\d[\\d -]{7,}\\d"), "（號碼）").replace(Regex("(客戶是|客戶：|買家：|宿主：)\\s*[^，。\\n]+"), "$1（名字）")

    suspend fun ask(c: Context, k: Kind, what: String, body: String): Professor.Reply {
        if (!on(c)) return Professor.Reply("", "Gemini 模式關著。"); if (!allows(c, k)) return Professor.Reply("", "「${k.zh}」這一種沒有打開。"); val (n, t) = usage(c); if (n >= cap(c)) return Professor.Reply("", "這個月的 ${cap(c)} 次用完了，可以在洞察裡改上限。")
        val role = "You help Everley, an adult artist in Taiwan who runs a one-person character-design studio. Answer in Traditional Chinese used in Taiwan unless asked for another language. Be brief, warm and concrete. Use only the numbers given; never invent figures. No diagnosis, no health advice, no pressure to buy anything. Use gender-neutral language."
        val r = Professor.plain(c, role, "$what\n\n【內容】\n$body"); if (r.ok) set(c, "use_${month()}", "${n + 1},${t + (what.length + body.length + r.text.length) * 3 / 2}"); return r
    }
}
