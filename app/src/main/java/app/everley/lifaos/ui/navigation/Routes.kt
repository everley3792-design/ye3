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
    val content: @Composable (AppScope) -> Unit,
) {
    val header: String get() = title.ifBlank { name }
}

object Hubs {
    val all: List<HubDef> = listOf(
        HubDef("adventure", "冒險", "flag", "#3CC7B5", "任務、計時、委託與 Boss"),
        HubDef("market", "市集", "bag", "#77C35B", "商城、扭蛋、冷靜箱與口袋"),
        HubDef("workshop", "工坊", "hammer", "#D98F3E", "合成、道具與遠征"),
        HubDef("growth", "成長", "tree", "#5CC24E", "技能、通行證、圖鑑與稱號"),
        HubDef("manifest", "顯化", "wand", "#A58BE8", "覆寫、穿梭、塔羅與夥伴"),
        HubDef("life", "生活", "calendar", "#5EB9E8", "日曆、記帳、花園與小屋"),
        HubDef("letters", "信箱回憶", "mail", "#F28FB0", "信件、詩篇、護照與籤詩"),
        HubDef("haven", "安心", "shield", "#5FBF8F", "安全屋、心情與避難小島"),
    )
    private val byId = all.associateBy { it.id }
    fun get(id: String): HubDef? = byId[id]

    /** 底部膠囊列固定的四個區（其他從首頁進）。 */
    val bottom = listOf("adventure", "manifest", "market", "life")
}

object Routes {
    const val HOME = "home"
    /** 全畫面的小島 */
    const val ISLAND = "island"
    const val HUB = "hub/{hubId}?tab={tab}"
    const val ARG_HUB = "hubId"
    const val ARG_TAB = "tab"
    const val SETTINGS = "settings?sub={sub}"
    const val ARG_SUB = "sub"
    fun settings(sub: String = ""): String = if (sub.isEmpty()) "settings" else "settings?sub=$sub"
    fun hub(hubId: String, tab: String = ""): String = if (tab.isEmpty()) "hub/$hubId" else "hub/$hubId?tab=$tab"

    /**
     * 通知與捷徑傳進來的路由是「App id」或「App id/子頁」（例如 timers、settings/backup）。
     * 換算成收納區路由；找不到（例如還沒裝好的 App）就回首頁。
     */
    fun resolve(route: String): String {
        if (route.isBlank() || route == HOME) return HOME
        if (route == ISLAND) return ISLAND
        val app = route.substringBefore('/')
        if (app == "settings") return settings(route.substringAfter('/', ""))
        if (Hubs.get(app) != null) return hub(app)
        val hubId = AppRegistry.hubOf(app) ?: return HOME
        return hub(hubId, route)
    }
}

/** 記住每個收納區上次停在哪個 App，以及首頁的「最近用過」。 */
object NavMemory {
    private const val PREFS = "lifa_nav"
    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun hubLast(c: Context, hubId: String): String = prefs(c).getString("last_$hubId", "").orEmpty()

    fun recent(c: Context): List<String> = prefs(c).getString("recent", "").orEmpty().split(',').filter { it.isNotBlank() && AppRegistry.get(it) != null }.take(4)

    fun noteOpen(c: Context, appId: String) {
        val hubId = AppRegistry.hubOf(appId) ?: return
        val list = (listOf(appId) + recent(c).filter { it != appId }).take(4)
        prefs(c).edit().putString("last_$hubId", appId).putString("recent", list.joinToString(",")).apply()
    }
}
