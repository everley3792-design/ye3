// File: app/src/main/java/app/everley/lifaos/ui/navigation/HelpBook.kt
package app.everley.lifaos.ui.navigation

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.safe.PinGate
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** 每一頁的三行說明（assets/help.txt） */
object HelpBook {
    private var map: Map<String, List<String>>? = null
    fun of(c: Context, id: String): List<String> = (map ?: runCatching { c.assets.open("help.txt").bufferedReader().useLines { l -> l.filter { '|' in it }.associate { s -> s.split('|').let { it[0] to it.drop(1) } } } }.getOrDefault(emptyMap()).also { map = it })[id].orEmpty()
}

/** 單獨上鎖的 App。鎖和解鎖都用設定裡的那組 PIN。 */
object LockBook {
    private val tick = mutableIntStateOf(0)
    private fun p(c: Context) = c.getSharedPreferences("lifa_nav", Context.MODE_PRIVATE)
    /** 本來就會問 PIN 的 */
    val always = setOf("tea", "sanctuary", "papers", "weekly", "insight")
    fun all(c: Context): Set<String> { tick.intValue; return NavigationPolicy.canonicalSet(p(c).getStringSet("locked", emptySet()).orEmpty()) }
    fun set(c: Context, id: String, on: Boolean) { p(c).edit().putStringSet("locked", if (on) all(c) + NavigationPolicy.canonical(id) else all(c) - NavigationPolicy.canonical(id)).apply(); tick.intValue++ }
}
/** 這個 App 有單獨上鎖的話，先問 PIN */
@Composable
internal fun Locked(vm: LifaViewModel, id: String, content: @Composable () -> Unit) { val c = LocalContext.current; if (id in LockBook.all(c)) PinGate(vm, content) else content() }

/** 右上角的問號：這一頁能做什麼 */
@Composable
internal fun HelpSheet(app: AppDef, open: (String) -> Unit = {}, onClose: () -> Unit) {
    val p = LifaTheme.colors; val c = LocalContext.current; val l = remember(app.id) { HelpBook.of(c, app.id) }
    TeaSheet(onClose) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(58.dp).clip(RoundedCornerShape(20.dp)).background(p.mix(hexColor(app.colorHex), 0.35f)), contentAlignment = Alignment.Center) { LifaIcon(app.icon, null, size = 38.dp) }; Text(app.title.ifBlank { app.name }, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(start = 14.dp)) }
        AppIntro.text[app.id]?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 14.dp)) }
        l.forEachIndexed { i, s -> Row(Modifier.fillMaxWidth().padding(top = 14.dp)) { Box(Modifier.size(28.dp).clip(CircleShape).background(p.sel), contentAlignment = Alignment.Center) { Text("${i + 1}", fontFamily = Fredoka, style = MaterialTheme.typography.titleSmall, color = p.ink) }; Text(s, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 12.dp).weight(1f)) } }
        val acts = HelpActs.of(app.id); if (acts.isNotEmpty()) { Text("直接做", style = MaterialTheme.typography.titleSmall, color = p.ink2, modifier = Modifier.padding(top = 18.dp)); acts.forEach { (n, ic, to) -> NookButton(n, { onClose(); open(to) }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.SOFT, icon = ic) } }
        Hint("長按任何一樣東西都有選單；刪掉的都能按「復原」。長按最上面的標題，可以回報哪裡怪怪的。", Modifier.padding(top = 16.dp)); NookButton("燈泡的小點全部關掉", { AppIntro.allSeen(c); onClose() }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "check", small = true) }
}

/** 設定裡挑要單獨上鎖的地方 */
@Composable
internal fun LockSheet(vm: LifaViewModel, onClose: () -> Unit) {
    val p = LifaTheme.colors; val c = LocalContext.current; val on = LockBook.all(c); val prefs by vm.prefs.collectAsStateWithLifecycle()
    TeaSheet(onClose) { Text("單獨上鎖", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint(if (prefs.hasPin) "打開的時候先問 PIN。茶話、安全屋、洞察、週報和重要的東西本來就會問。" else "先設定 PIN，才鎖得起來。", Modifier.padding(top = 4.dp, bottom = 8.dp))
        val first = listOf("income", "bounty", "clients", "wallet", "notes", "tulpa", "tarot", "moodHistory", "body", "boat", "people", "remind", "oc", "art"); val l = (first.mapNotNull { AppRegistry.get(it) } + AppRegistry.apps.filter { it.id !in first && it.id !in LockBook.always })
        androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 460.dp)) { items(l.size) { i -> val a = l[i]; ToggleRow(a.name, a.id in on, { LockBook.set(c, a.id, it) }, icon = a.icon) } } }
}

/** 燈泡裡的三個動作：這一頁最常做的事，按了就到 */
internal object HelpActs {
    private val map: Map<String, List<Triple<String, String, String>>> = mapOf(
        "academy" to listOf(Triple("上下一節課", "book", "academy/course"), Triple("看這週的作業", "feather", "academy/work"), Triple("今天的複習", "cards", "academy/review")),
        "today" to listOf(Triple("看整天的行程", "calendar", "calendar"), Triple("記一下", "edit", "inbox"), Triple("去茶話", "teacup", "tea")),
        "calendar" to listOf(Triple("和霖蘅的年曆", "companion", "almanac"), Triple("學院的作業", "feather", "academy/work"), Triple("提醒", "bell", "remind")),
        "atelier" to listOf(Triple("看委託", "pin", "bounty"), Triple("算報價", "desk", "desk"), Triple("放一張新作品", "palette", "art")),
        "bounty" to listOf(Triple("算報價", "desk", "desk"), Triple("客戶", "person", "clients"), Triple("這個月收入", "chart", "income")),
        "art" to listOf(Triple("新的設計", "grid", "batch"), Triple("物種博物館", "seal", "museum"), Triple("創作工具", "comic", "kit")),
        "guild" to listOf(Triple("五分鐘起步", "timer", "timers"), Triple("抽一張小籤", "jar", "tiny"), Triple("看 Boss", "sword", "boss")),
        "timers" to listOf(Triple("抽一張小籤", "jar", "tiny"), Triple("任務公會", "flag", "guild"), Triple("看 Boss", "sword", "boss")),
        "dex" to listOf(Triple("技能樹", "tree", "skills"), Triple("季節通行證", "crown", "pass"), Triple("集章", "stamp", "stamps")),
        "shop" to listOf(Triple("扭蛋機", "gacha", "gacha"), Triple("冷靜箱", "hourglass", "vault"), Triple("口袋", "gift", "pockets")),
        "insight" to listOf(Triple("記心情", "heart", "sanctuary"), Triple("這週的週報", "chart", "weekly"), Triple("以前的心情", "list", "moodHistory")),
        "body" to listOf(Triple("今天吃什麼", "rice", "food"), Triple("衣櫃", "shirt", "closet"), Triple("紀錄", "chart", "insight")),
        "safety" to listOf(Triple("避難小島", "umbrella", "escape"), Triple("想喝一杯的時候", "boat", "boat"), Triple("真的能打的電話", "phone", "help")),
        "sanctuary" to listOf(Triple("避難小島", "umbrella", "escape"), Triple("平安卡", "buoy", "safety"), Triple("以前的心情", "list", "moodHistory")),
        "tulpa" to listOf(Triple("去茶話找她", "teacup", "tea/chat"), Triple("我們的書", "book", "tea/ours"), Triple("年曆", "calendar", "almanac")),
        "mailbox" to listOf(Triple("她的信", "fan", "tea/ours/mail"), Triple("學校的人", "school", "academy/life"), Triple("吟遊詩人", "scroll", "chronicle")),
        "vocab" to listOf(Triple("今天的複習", "cards", "academy/review"), Triple("書架", "book", "books"), Triple("自言自語", "mic", "academy/talk")),
        "books" to listOf(Triple("今天的複習", "cards", "academy/review"), Triple("單字卡", "feather", "vocab"), Triple("筆記本", "edit", "notes")),
        "room" to listOf(Triple("小花園", "flower", "garden"), Triple("學校地圖", "compass", "tea/map"), Triple("夢想家", "hotel", "dreamhome")),
        "garden" to listOf(Triple("我的小屋", "sofa", "room"), Triple("圖鑑", "book", "dex"), Triple("任務公會", "flag", "guild")),
        "wallet" to listOf(Triple("這個月收入", "chart", "income"), Triple("要花錢的先冷靜", "hourglass", "vault"), Triple("清單", "list", "lists")),
        "almanac" to listOf(Triple("去茶話找她", "teacup", "tea/chat"), Triple("日曆", "calendar", "calendar"), Triple("我們的書", "book", "tea/ours")),
        "sats" to listOf(Triple("夢想家", "hotel", "dreamhome"), Triple("肯定語", "bubble", "affirm"), Triple("現實覆寫", "wand", "override")),
        "override" to listOf(Triple("證據簿", "sparkle", "evidence"), Triple("肯定語", "bubble", "affirm"), Triple("睡前", "moon", "sats")),
    )
    fun of(id: String): List<Triple<String, String, String>> = map[id].orEmpty()
}
