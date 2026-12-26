// File: app/src/main/java/app/everley/lifaos/ui/navigation/Routes.kt
package app.everley.lifaos.ui.navigation

import android.content.Context
import androidx.compose.runtime.Composable
import app.everley.lifaos.ui.LifaViewModel

/** 首頁的 8 個收納區（與網頁版 v6 同一套分區）。 */
data class HubDef(val id: String, val name: String, val icon: String, val colorHex: String, val desc: String)

/** 畫面要用的導覽能力：打開某個 App（可跨區）、返回首頁。 */
class AppScope(val vm: LifaViewModel, val open: (appId: String) -> Unit, val home: () -> Unit, val sub: String = "")

/** 一個可以被收進收納區的 App。content 是它的整個畫面。 */
data class AppDef(
    val id: String,
    val name: String,
    val icon: String,
    val colorHex: String,
    val hubId: String,
    /** 頁首的完整標題（網頁版 PAGES.title）；空白就用 name */
    val title: String = "",
    /** true：自己佔滿整個畫面（有自己的頂列與底列），不放在收納區的分頁裡 */
    val full: Boolean = false,
    /** 和哪一個 App 住在一起（寫那個 App 的 id）；空白就是自己一格 */
    val suite: String = "",
    val content: @Composable (AppScope) -> Unit,
) {
    val header: String get() = title.ifBlank { name }
}

object Hubs {
    val all: List<HubDef> = listOf(
        HubDef("adventure", "冒險", "flag", "#3CC7B5", "任務、計時、跑團與遠征"),
        HubDef("market", "市集", "bag", "#77C35B", "商城、扭蛋、鍊金與口袋"),
        HubDef("workshop", "工坊", "hammer", "#D98F3E", "作品、接案、設計與 OC"),
        HubDef("growth", "成長", "tree", "#5CC24E", "技能、通行證、圖鑑與稱號"),
        HubDef("manifest", "顯化", "wand", "#A58BE8", "覆寫、占卜、巫術與夥伴"),
        HubDef("life", "生活", "calendar", "#5EB9E8", "日曆、記帳、花園與小屋"),
        HubDef("letters", "信箱回憶", "mail", "#F28FB0", "信件、詩篇與護照"),
        HubDef("haven", "安心", "shield", "#5FBF8F", "安全屋、洞察與避難小島"),
    )
    private val byId = all.associateBy { it.id }
    fun get(id: String): HubDef? = byId[id]

    /** 底部膠囊列固定的四個區（其他從首頁進）。 */
    val bottom = listOf("adventure", "manifest", "market", "life")
}

object Routes {
    const val HOME = "home"
    const val HUB = "hub/{hubId}?tab={tab}"
    const val ARG_HUB = "hubId"
    const val ARG_TAB = "tab"
    const val SETTINGS = "settings?sub={sub}"
    const val ARG_SUB = "sub"
    const val TEA = "tea?sub={sub}"
    fun tea(sub: String = ""): String = if (sub.isEmpty()) "tea" else "tea?sub=" + android.net.Uri.encode(sub)
    fun settings(sub: String = ""): String = if (sub.isEmpty()) "settings" else "settings?sub=$sub"
    fun hub(hubId: String, tab: String = ""): String = if (tab.isEmpty()) "hub/$hubId" else "hub/$hubId?tab=" + android.net.Uri.encode(tab)

    /**
     * 通知與捷徑傳進來的路由是「App id」或「App id/子頁」（例如 timers、settings/backup）。
     * 換算成收納區路由；找不到（例如還沒裝好的 App）就回首頁。
     */
    fun resolve(route: String): String {
        if (route.isBlank() || route == HOME) return HOME
        val app = route.substringBefore('/')
        if (app == "settings") return settings(route.substringAfter('/', ""))
        if (app == "tea") return tea(route.substringAfter('/', ""))
        if (Hubs.get(app) != null) return hub(app)
        val a = AppRegistry.get(app) ?: return HOME
        return hub(a.hubId, a.id + route.removePrefix(app))
    }
}

/** 記住每個收納區上次停在哪個 App，以及首頁的「最近用過」。 */
object NavMemory {
    private const val PREFS = "lifa_nav"
    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun hubLast(c: Context, hubId: String): String = prefs(c).getString("last_$hubId", "").orEmpty()

    fun recent(c: Context): List<String> = prefs(c).getString("recent", "").orEmpty().split(',').filter { it.isNotBlank() && AppRegistry.get(it) != null }.take(4)

    /** 收起來的 App 與每一區的順序；改了之後畫面會自己更新。 */
    private val layoutTick = androidx.compose.runtime.mutableIntStateOf(0)
    fun watch(c: Context): Int = layoutTick.intValue
    private fun hiddenSet(c: Context): Set<String> = prefs(c).getStringSet("hidden", emptySet()).orEmpty()
    fun isHidden(c: Context, id: String): Boolean { layoutTick.intValue; return id in hiddenSet(c) }
    fun setHidden(c: Context, id: String, v: Boolean) { prefs(c).edit().putStringSet("hidden", if (v) hiddenSet(c) + id else hiddenSet(c) - id).apply(); layoutTick.intValue++ }
    fun ordered(c: Context, hubId: String, includeHidden: Boolean = false): List<AppDef> {
        layoutTick.intValue
        val order = prefs(c).getString("order_$hubId", "").orEmpty().split(',').filter { it.isNotBlank() }
        val all = AppRegistry.hubApps(hubId).withIndex().sortedBy { (i, a) -> order.indexOf(a.id).let { k -> if (k < 0) 100 + i else k } }.map { it.value }
        if (includeHidden) return all
        val hid = hiddenSet(c)
        // 住在一起的只留帶頭的那一格
        return all.filter { it.id !in hid && (it.suite.isBlank() || it.suite == it.id) }.ifEmpty { all.take(1) }
    }
    fun moveUp(c: Context, hubId: String, id: String) {
        val l = ordered(c, hubId, true).map { it.id }.toMutableList()
        val i = l.indexOf(id)
        if (i > 0) { l[i] = l[i - 1]; l[i - 1] = id; prefs(c).edit().putString("order_$hubId", l.joinToString(",")).apply(); layoutTick.intValue++ }
    }
    fun setOrder(c: Context, hubId: String, ids: List<String>) { prefs(c).edit().putString("order_$hubId", ids.joinToString(",")).apply(); layoutTick.intValue++ }
    fun resetLayout(c: Context) { val e = prefs(c).edit().remove("hidden"); Hubs.all.forEach { e.remove("order_${it.id}") }; e.apply(); layoutTick.intValue++ }

    /** 工具輪的十格 */
    fun ring(c: Context): List<String> { layoutTick.intValue; return prefs(c).getString("ring", "").orEmpty().split(',').filter { it.isNotBlank() }.ifEmpty { app.everley.lifaos.ui.navigation.RingBook.FIRST } }
    fun setRing(c: Context, ids: List<String>) { prefs(c).edit().putString("ring", ids.joinToString(",")).apply(); layoutTick.intValue++ }

    /** 打開過幾次：首頁的「常用」照這個排。 */
    fun often(c: Context, n: Int): List<String> = AppRegistry.apps.map { it.id to prefs(c).getInt("n_${it.id}", 0) }.filter { it.second > 0 }.sortedByDescending { it.second }.take(n).map { it.first }

    fun noteOpen(c: Context, appId: String) {
        val hubId = AppRegistry.hubOf(appId) ?: return
        val list = (listOf(appId) + recent(c).filter { it != appId }).take(4)
        val n = prefs(c).getInt("n_$appId", 0) + 1
        prefs(c).edit().putString("recent", list.joinToString(",")).putInt("n_$appId", n).apply()
        if (AppRegistry.get(appId)?.full != true) prefs(c).edit().putString("last_$hubId", appId).apply()
    }
}
