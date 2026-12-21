// File: app/src/main/java/app/everley/lifaos/ui/navigation/AppRegistry.kt
package app.everley.lifaos.ui.navigation

import app.everley.lifaos.ui.screens.adventure.BountyScreen
import app.everley.lifaos.ui.screens.growth.BooksScreen
import app.everley.lifaos.ui.screens.growth.DexScreen
import app.everley.lifaos.ui.screens.growth.StampsScreen
import app.everley.lifaos.ui.screens.growth.TitlesScreen
import app.everley.lifaos.ui.screens.growth.VocabScreen
import app.everley.lifaos.ui.screens.letters.ChronicleScreen
import app.everley.lifaos.ui.screens.letters.MailboxScreen
import app.everley.lifaos.ui.screens.letters.PassportScreen
import app.everley.lifaos.ui.screens.letters.SlipListScreen
import app.everley.lifaos.ui.screens.life.AffirmScreen
import app.everley.lifaos.ui.screens.life.CalendarScreen
import app.everley.lifaos.ui.screens.life.LedgerScreen
import app.everley.lifaos.ui.screens.life.PetsScreen
import app.everley.lifaos.ui.screens.manifest.OcScreen
import app.everley.lifaos.ui.screens.manifest.OverrideScreen
import app.everley.lifaos.ui.screens.safe.EscapeScreen
import app.everley.lifaos.ui.screens.safe.MoodHistoryScreen
import app.everley.lifaos.ui.screens.safe.SanctuaryScreen
import app.everley.lifaos.ui.screens.spirit.CrystalsScreen
import app.everley.lifaos.ui.screens.spirit.ShiftingScreen
import app.everley.lifaos.ui.screens.spirit.TarotScreen
import app.everley.lifaos.ui.screens.spirit.TelekinesisScreen
import app.everley.lifaos.ui.screens.tulpa.ExpeditionScreen
import app.everley.lifaos.ui.screens.tulpa.TulpaScreen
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
 * 收納區只顯示已經有 App 的區。順序就是每區分頁列的順序。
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
        AppDef("bounty", "委託告示板", "scroll", "#C98A3F", "adventure") { BountyScreen(it) },
        AppDef("boss", "Boss 討伐", "sword", "#FF7366", "adventure") { BossScreen(it) },
        AppDef("shop", "商城", "bag", "#77C35B", "market") { ShopScreen(it) },
        AppDef("gacha", "扭蛋機", "gacha", "#8B9DF2", "market") { GachaScreen(it) },
        AppDef("vault", "冷靜箱", "lock", "#7FCBEA", "market") { VaultScreen(it) },
        AppDef("pockets", "口袋", "ticket", "#FDC0C7", "market") { PocketsScreen(it) },
        AppDef("fortune", "轉盤籤詩", "wheel", "#E8C27A", "market") { FortuneScreen(it) },
        AppDef("craft", "鍊金工坊", "hammer", "#D98F3E", "workshop") { CraftScreen(it) },
        AppDef("bag", "道具袋", "gift", "#E0A048", "workshop") { BagScreen(it) },
        AppDef("expedition", "遠征", "compass", "#4FB6E8", "workshop") { ExpeditionScreen(it) },
        AppDef("skills", "技能樹", "tree", "#5CC24E", "growth") { SkillsScreen(it) },
        AppDef("pass", "季節通行證", "star", "#E3B52E", "growth") { PassScreen(it) },
        AppDef("dex", "圖鑑", "book", "#17C3AD", "growth") { DexScreen(it) },
        AppDef("stamps", "登入集章", "stamp", "#C98F4E", "growth") { StampsScreen(it) },
        AppDef("titles", "稱號", "crown", "#E3B52E", "growth") { TitlesScreen(it) },
        AppDef("vocab", "單字卡", "feather", "#5EB9E8", "growth") { VocabScreen(it) },
        AppDef("books", "書架", "book", "#C48D3F", "growth") { BooksScreen(it) },
        AppDef("override", "現實覆寫", "sliders", "#A58BE8", "manifest") { OverrideScreen(it) },
        AppDef("shifting", "穿梭", "swirl", "#6FA3E8", "manifest") { ShiftingScreen(it) },
        AppDef("telekinesis", "念力", "pinwheel", "#7FCBEA", "manifest") { TelekinesisScreen(it) },
        AppDef("tarot", "塔羅", "cards", "#7F8CE0", "manifest") { TarotScreen(it) },
        AppDef("tulpa", "夥伴", "companion", "#81F1F7", "manifest") { TulpaScreen(it) },
        AppDef("crystals", "水晶月相", "gem", "#B39CE6", "manifest") { CrystalsScreen(it) },
        AppDef("oc", "OC 工作室", "brush", "#F7A27C", "manifest") { OcScreen(it) },
        AppDef("calendar", "日曆", "calendar", "#5EB9E8", "life") { CalendarScreen(it) },
        AppDef("wallet", "記帳本", "wallet", "#56BA5A", "life") { LedgerScreen(it) },
        AppDef("pets", "毛孩", "paw", "#77C35B", "life") { PetsScreen(it) },
        AppDef("affirm", "肯定語", "bubble", "#FDC0C7", "life") { AffirmScreen(it) },
        AppDef("mailbox", "神秘信箱", "mail", "#F28FB0", "letters") { MailboxScreen(it) },
        AppDef("chronicle", "吟遊詩人", "feather", "#E59BB5", "letters") { ChronicleScreen(it) },
        AppDef("passport", "護照", "stamp", "#C98F4E", "letters") { PassportScreen(it) },
        AppDef("slipList", "籤詩紀錄", "list", "#8E7BEF", "letters") { SlipListScreen(it) },
        AppDef("sanctuary", "安全屋", "shield", "#5FBF8F", "haven") { SanctuaryScreen(it) },
        AppDef("moodHistory", "心情紀錄", "heart", "#5FBF8F", "haven") { MoodHistoryScreen(it) },
        AppDef("escape", "避難小島", "umbrella", "#4CC4C9", "haven") { EscapeScreen(it) },
    )
}
