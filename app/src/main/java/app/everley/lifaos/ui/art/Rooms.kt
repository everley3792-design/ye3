// File: app/src/main/java/app/everley/lifaos/ui/art/Rooms.kt
package app.everley.lifaos.ui.art

import android.content.Context
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.everley.lifaos.ui.theme.LifaTheme
import java.time.LocalTime

/** 有場景的房間：辦公室、教室、一到六月的小屋。圖是原創的 SVG，光線照手機的時間換。 */
object Rooms {
    private val raw = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val KEY = Regex("\\$([a-z]+[0-9]?)")
    private fun load(c: Context, f: String) = raw.getOrPut(f) { runCatching { c.assets.open("art/$f.svg").bufferedReader().use { it.readText() } }.getOrDefault("<svg viewBox=\"0 0 360 180\"></svg>") }
    private fun fill(s: String, t: Map<String, String>) = KEY.replace(s) { m -> t[m.groupValues[1]] ?: "" }
    private fun safe(s: String) = s.replace("&", "＆").replace("<", "〈").replace(">", "〉").replace("\"", "”")
    /** 中文算一格、英文半格，超過就收成「…」 */
    fun clip(s: String, n: Int): String { var w = 0f; val b = StringBuilder(); for (ch in s.replace('\n', ' ').trim()) { w += if (ch.code < 0x2E80) 0.56f else 1f; if (w > n) return b.append("…").toString(); b.append(ch) }; return b.toString() }

    /** 窗外的光：早上、白天、黃昏、晚上 */
    private fun light(h: Int, dark: Boolean): Map<String, String> {
        val sky = when (h) {
            in 6..8 -> mapOf("s1" to "#FFD9B5", "s2" to "#FFF1D8", "sun" to "#FFC96B", "sx" to "50", "sy" to "46", "night" to "0", "cloud" to "#FFFFFF", "hill1" to "#C9DFA6", "hill2" to "#A9D08E", "tree" to "#7DBB72")
            in 9..15 -> mapOf("s1" to "#93DBF3", "s2" to "#DDF6F6", "sun" to "#FFD96B", "sx" to "112", "sy" to "40", "night" to "0", "cloud" to "#FFFFFF", "hill1" to "#B9DFA0", "hill2" to "#97CE86", "tree" to "#6DB56B")
            in 16..17 -> mapOf("s1" to "#F9A285", "s2" to "#FFD6A0", "sun" to "#FFE08A", "sx" to "118", "sy" to "52", "night" to "0", "cloud" to "#FFE6D2", "hill1" to "#C7B98A", "hill2" to "#A5A673", "tree" to "#7F9A63")
            else -> mapOf("s1" to "#343A76", "s2" to "#6A6AB2", "sun" to "#FFF1C4", "sx" to "112", "sy" to "36", "night" to "1", "cloud" to "#8D93C8", "hill1" to "#5C6AA0", "hill2" to "#4B588C", "tree" to "#3E4C7C")
        }
        val room = if (dark) mapOf("wall" to "#6B5B4B", "wallb" to "#655546", "dado" to "#56483B", "trim" to "#7D6A56") else if (h in 6..17) mapOf("wall" to "#FBEFD8", "wallb" to "#F8E8CB", "dado" to "#EAD3AC", "trim" to "#D9BB8C") else mapOf("wall" to "#EBDAC0", "wallb" to "#E5D2B5", "dado" to "#CDB291", "trim" to "#B3956F")
        return sky + room
    }
    private fun season(m: Int) = when (m) { 12, 1, 2 -> "#BFDDF0"; 3, 4 -> "#F9C6CF"; 5, 6 -> "#BFE3B4"; 7, 8 -> "#A9DFE6"; else -> "#F4C48A" }

    /** [cards]：釘在牆上的案子，名字和顏色，最多三張 */
    /** 牆上的小卡一行五個字，寫兩行；英文一行放得下九個字母 */
    private fun two(n: String): Pair<String, String> { val k = if (n.all { it.code < 0x250 }) 9 else 5; val t = n.trim(); if (t.length <= k) return t to ""; val sp = t.take(k + 1).lastIndexOf(' ').takeIf { it > 2 } ?: k; val rest = t.drop(sp).trim(); return t.take(sp).trim() to (if (rest.length <= k) rest else rest.take(k - 1) + "…") }
    fun office(c: Context, on: Boolean, cards: List<Pair<String, String>>, dark: Boolean, now: LocalTime, month: Int): String {
        val t = HashMap(light(now.hour, dark)); (1..3).forEach { i -> val x = cards.getOrNull(i - 1); t["o$i"] = if (x == null) "0" else "1"; val nm = two(x?.first.orEmpty()); t["n$i"] = safe(nm.first); t["q$i"] = safe(nm.second); t["c$i"] = x?.second ?: "#FFFFFF" }
        t["oe"] = if (cards.isEmpty()) "1" else "0"; val m = now.minute / 5 * 5; t["hh"] = "${(now.hour % 12) * 30 + m / 2}"; t["mm"] = "${m * 6}"; t["cloth"] = season(month); t["chair"] = "#EF9F7F"
        t["lamp"] = if (on) "1" else "0"; t["scr"] = if (on) "#CFF1EA" else "#6E6257"; t["bulb"] = if (on) "#FFF6C8" else "#E8DCC8"
        val en = app.everley.lifaos.ui.i18n.Lang.en; t["e1"] = if (en) "No cases today" else "今天沒有案子"; t["e2"] = if (en) "Draw for yourself" else "畫自己的也很好"; return fill(load(c, "office"), t)
    }
    fun classroom(c: Context, tag: String, title: String, g1: String, g2: String, color: String, dark: Boolean, h: Int): String {
        val t = HashMap(light(h, dark)); val n = clip(title, 99).let { s -> s.sumOf { if (it.code < 0x2E80) 0.56 else 1.0 } }
        t["fs"] = when { n <= 11 -> "15"; n <= 13 -> "13"; else -> "11.500" }; t["board"] = if (dark) "#2F5E4D" else "#3E7A63"; t["acc"] = color; t["tag"] = safe(clip(tag, 20)); t["title"] = safe(clip(title, 15)); t["g1"] = safe(clip(g1, 19)); t["g2"] = safe(clip(g2, 15)); return fill(load(c, "classroom"), t)
    }
    fun month(c: Context, m: Int): String = load(c, "m${m.coerceIn(1, 12)}")
}

@Composable
fun OfficeArt(on: Boolean, cards: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    val c = LocalContext.current; val dark = LifaTheme.colors.isDark; val t = app.everley.lifaos.ui.screens.common.rememberMinute()
    Crossfade(on, modifier.fillMaxWidth().aspectRatio(360f / 196f), tween(LifaTheme.motion.ms(600)), label = "lamp") { x ->
        val svg = remember(x, cards, dark, t.hour, t.minute / 5) { Rooms.office(c, x, cards, dark, t.toLocalTime(), t.monthValue) }
        SvgArt(svg, Modifier.fillMaxWidth().aspectRatio(360f / 196f), periodMs = 8000, fill = true)
    }
}

@Composable
fun ClassArt(tag: String, title: String, g1: String, g2: String, color: String, modifier: Modifier = Modifier) {
    val c = LocalContext.current; val dark = LifaTheme.colors.isDark; val h = app.everley.lifaos.ui.screens.common.rememberMinute().hour
    val svg = remember(tag, title, g1, g2, color, dark, h) { Rooms.classroom(c, tag, title, g1, g2, color, dark, h) }
    SvgArt(svg, modifier.fillMaxWidth().aspectRatio(360f / 184f), description = "$title　$g1", periodMs = 8000, fill = true)
}

@Composable
fun MonthArt(month: Int, modifier: Modifier = Modifier) { val c = LocalContext.current; SvgArt(remember(month) { Rooms.month(c, month) }, modifier.fillMaxWidth().aspectRatio(2f), periodMs = 8000, fill = true) }
