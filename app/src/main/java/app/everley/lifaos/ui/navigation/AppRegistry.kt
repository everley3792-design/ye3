// File: app/src/main/java/app/everley/lifaos/ui/navigation/AppRegistry.kt
package app.everley.lifaos.ui.navigation

import app.everley.lifaos.ui.screens.quests.BossScreen
import app.everley.lifaos.ui.screens.quests.GuildScreen
import app.everley.lifaos.ui.screens.quests.PassScreen
import app.everley.lifaos.ui.screens.quests.SkillsScreen
import app.everley.lifaos.ui.screens.shop.BagScreen
import app.everley.lifaos.ui.screens.shop.CraftScreen
import app.everley.lifaos.ui.screens.shop.FortuneScreen
import app.everley.lifaos.ui.screens.shop.GachaScreen
import app.everley.lifaos.ui.screens.shop.PocketsScreen
import app.everley.lifaos.ui.screens.shop.ShopScreen
import app.everley.lifaos.ui.screens.shop.VaultScreen
import app.everley.lifaos.ui.screens.timers.TimersScreen

/**
 * App 註冊表：每個收納區裡有哪些 App、各自的畫面。
 * 收納區只顯示已經有 App 的區；Batch 4 會把顯化、生活、信箱回憶、安心等區的 App 接上。
 */
object AppRegistry {
    val apps: List<AppDef> by lazy { coreApps() }
    private val byId by lazy { apps.associateBy { it.id } }

    fun get(id: String): AppDef? = byId[id]
    fun hubOf(appId: String): String? = byId[appId]?.hubId
    fun hubApps(hubId: String): List<AppDef> = apps.filter { it.hubId == hubId }
    val availableHubs: List<HubDef> get() = Hubs.all.filter { h -> apps.any { it.hubId == h.id } }

    private fun coreApps(): List<AppDef> = listOf(
        AppDef("guild", "任務公會", "flag", "#3CC7B5", "adventure") { GuildScreen(it) },
        AppDef("timers", "計時器", "timer", "#0CC6B8", "adventure") { TimersScreen(it) },
        AppDef("boss", "Boss 討伐", "sword", "#FF7366", "adventure") { BossScreen(it) },
        AppDef("shop", "商城", "bag", "#77C35B", "market") { ShopScreen(it) },
        AppDef("gacha", "扭蛋機", "gacha", "#8B9DF2", "market") { GachaScreen(it) },
        AppDef("vault", "冷靜箱", "lock", "#7FCBEA", "market") { VaultScreen(it) },
        AppDef("pockets", "口袋", "ticket", "#FDC0C7", "market") { PocketsScreen(it) },
        AppDef("fortune", "轉盤籤詩", "wheel", "#E8C27A", "market") { FortuneScreen(it) },
        AppDef("craft", "鍊金工坊", "hammer", "#D98F3E", "workshop") { CraftScreen(it) },
        AppDef("bag", "道具袋", "gift", "#E0A048", "workshop") { BagScreen(it) },
        AppDef("skills", "技能樹", "tree", "#5CC24E", "growth") { SkillsScreen(it) },
        AppDef("pass", "季節通行證", "star", "#E3B52E", "growth") { PassScreen(it) },
    )
}
