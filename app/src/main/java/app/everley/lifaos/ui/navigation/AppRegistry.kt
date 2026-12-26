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
import app.everley.lifaos.ui.screens.island.GardenScreen
import app.everley.lifaos.ui.screens.island.RoomScreen
import app.everley.lifaos.ui.screens.settings.GenesisScreen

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
        AppDef("guild", "任務公會", "flag", "#3CC7B5", "adventure", "任務公會") { GuildScreen(it) },
        AppDef("timers", "計時器", "timer", "#F5A44C", "adventure", "番茄與計時") { TimersScreen(it) },
        AppDef("bounty", "公會木板", "pin", "#B9824A", "adventure", "公會木板") { BountyScreen(it) },
        AppDef("boss", "Boss 討伐", "sword", "#EF6F61", "adventure", "Boss 討伐") { BossScreen(it) },
        AppDef("shop", "現實商城", "bag", "#77C35B", "market", "現實商城") { ShopScreen(it) },
        AppDef("gacha", "扭蛋機", "gacha", "#F49AB5", "market", "扭蛋機") { GachaScreen(it) },
        AppDef("vault", "冷靜箱", "hourglass", "#66CFE0", "market", "冷靜願望箱") { VaultScreen(it) },
        AppDef("pockets", "口袋", "gift", "#D9A55A", "market", "口袋") { PocketsScreen(it) },
        AppDef("fortune", "神社轉盤", "wheel", "#8E7BEF", "market", "神社轉盤") { FortuneScreen(it) },
        AppDef("practice", "三條線", "brush", "#F5A44C", "workshop", "三條線練習") { app.everley.lifaos.ui.screens.studio.PracticeScreen(it) },
        AppDef("art", "作品", "palette", "#F08FA8", "workshop", "作品") { app.everley.lifaos.ui.screens.studio.ArtScreen(it) },
        AppDef("batch", "設計批次", "grid", "#8B9DF2", "workshop", "設計批次") { app.everley.lifaos.ui.screens.studio.BatchScreen(it) },
        AppDef("desk", "接案桌", "desk", "#C98F4E", "workshop", "接案桌") { app.everley.lifaos.ui.screens.studio.DeskScreen(it) },
        AppDef("kit", "創作工具箱", "comic", "#F49AB5", "workshop", "創作工具箱") { app.everley.lifaos.ui.screens.studio.KitScreen(it) },
        AppDef("craft", "鍊金工坊", "hammer", "#D98F3E", "workshop", "鍊金工坊") { CraftScreen(it) },
        AppDef("bag", "道具袋", "gift", "#E0A048", "workshop", "道具袋") { BagScreen(it) },
        AppDef("expedition", "心靈遠征", "compass", "#4FB6E8", "workshop", "心靈遠征") { ExpeditionScreen(it) },
        AppDef("skills", "技能樹", "tree", "#5CC24E", "growth", "技能樹") { SkillsScreen(it) },
        AppDef("pass", "季節通行證", "crown", "#F2B23A", "growth", "季節通行證") { PassScreen(it) },
        AppDef("dex", "圖鑑", "book", "#17C3AD", "growth", "圖鑑") { DexScreen(it) },
        AppDef("stamps", "永久集章", "stamp", "#17C3AD", "growth", "永久集章") { StampsScreen(it) },
        AppDef("titles", "稱號機", "tag", "#7C83FD", "growth", "稱號機") { TitlesScreen(it) },
        AppDef("genesis", "創世調校", "sliders", "#8E7BEF", "growth", "創世調校") { GenesisScreen(it) },
        AppDef("vocab", "單字卡", "feather", "#5EB9E8", "growth", "單字卡") { VocabScreen(it) },
        AppDef("books", "書架", "book", "#C48D3F", "growth", "書架") { BooksScreen(it) },
        AppDef("override", "現實覆寫", "wand", "#A58BE8", "manifest", "現實覆寫") { OverrideScreen(it) },
        AppDef("evidence", "證據簿", "sparkle", "#F2B23A", "manifest", "證據簿") { app.everley.lifaos.ui.screens.manifest.EvidenceScreen(it) },
        AppDef("sats", "睡前", "moon", "#7F8CE0", "manifest", "睡前流程") { app.everley.lifaos.ui.screens.manifest.SatsScreen(it) },
        AppDef("dreamhome", "夢想家", "hotel", "#F49AB5", "manifest", "夢想家設計簿") { app.everley.lifaos.ui.screens.manifest.DreamHomeScreen(it) },
        AppDef("shifting", "Shifting", "swirl", "#6FA3E8", "manifest", "Reality Shifting") { ShiftingScreen(it) },
        AppDef("telekinesis", "念力", "pinwheel", "#4FCBD0", "manifest", "念力訓練") { TelekinesisScreen(it) },
        AppDef("tarot", "塔羅巫術", "cards", "#7F8CE0", "manifest", "塔羅與巫術工作台") { TarotScreen(it) },
        AppDef("dice", "骰桌", "wheel", "#8C8AF0", "adventure", "骰桌") { app.everley.lifaos.ui.screens.dice.DiceScreen(it) },
        AppDef("tea", "茶話", "teacup", "#4FB3A5", "manifest", "茶話", full = true) { },
        AppDef("tulpa", "Tulpa", "companion", "#F2A3BE", "manifest", "Tulpamancy 空間") { TulpaScreen(it) },
        AppDef("crystals", "水晶圖鑑", "gem", "#B39CE6", "manifest", "水晶收藏櫃") { CrystalsScreen(it) },
        AppDef("oc", "OC 靈感", "bulb", "#F7A27C", "manifest", "OC 靈感產生器") { OcScreen(it) },
        AppDef("today", "今天", "sun", "#F2B23A", "life", "今天") { app.everley.lifaos.ui.screens.today.TodayScreen(it) },
        AppDef("calendar", "日曆", "calendar", "#5EB9E8", "life", "日曆與行程") { CalendarScreen(it) },
        AppDef("weather", "天氣", "cloud", "#5CC6E4", "life", "天氣") { app.everley.lifaos.ui.screens.life.WeatherScreen(it) },
        AppDef("music", "點唱機", "sparkle", "#F49AB5", "life", "點唱機") { app.everley.lifaos.ui.screens.life.MusicScreen(it) },
        AppDef("notes", "筆記本", "feather", "#6FC3C0", "life", "筆記本") { app.everley.lifaos.ui.screens.notes.NotesScreen(it) },
        AppDef("lists", "清單", "list", "#77C35B", "life", "清單與固定的事") { app.everley.lifaos.ui.screens.drawers.ListsScreen(it) },
        AppDef("goals", "大目標", "target", "#F5A44C", "manifest", "大目標") { app.everley.lifaos.ui.screens.drawers.GoalsScreen(it) },
        AppDef("papers", "重要的東西", "folder", "#C98F4E", "haven", "重要的東西") { app.everley.lifaos.ui.screens.drawers.PapersScreen(it) },
        AppDef("wallet", "記帳本", "wallet", "#E3B52E", "life", "記帳與接案帳本") { LedgerScreen(it) },
        AppDef("inbox", "先丟進來", "tray", "#F2B23A", "life", "先丟進來") { app.everley.lifaos.ui.screens.daily.InboxScreen(it) },
        AppDef("food", "吃什麼", "rice", "#F5A44C", "life", "今天吃什麼") { app.everley.lifaos.ui.screens.daily.FoodScreen(it) },
        AppDef("pets", "毛孩", "paw", "#77C35B", "life", "毛孩照護") { PetsScreen(it) },
        AppDef("house", "家", "home", "#C98F4E", "life", "住處與家") { app.everley.lifaos.ui.screens.daily.HouseScreen(it) },
        AppDef("people", "人際", "chat", "#F2A3BE", "life", "人際與界線") { app.everley.lifaos.ui.screens.daily.PeopleScreen(it) },
        AppDef("closet", "衣櫃", "shirt", "#B39CE6", "life", "衣櫃與鏡子") { app.everley.lifaos.ui.screens.daily.ClosetScreen(it) },
        AppDef("outing", "要出門", "train", "#6FA3E8", "life", "要出門") { app.everley.lifaos.ui.screens.daily.OutingScreen(it) },
        AppDef("garden", "小花園", "flower", "#6CC97A", "life", "小花園") { GardenScreen(it) },
        AppDef("room", "我的小屋", "sofa", "#F2A3BE", "life", "我的小屋") { RoomScreen(it) },
        AppDef("school", "學堂", "school", "#6FAE9C", "life", "綠蔭禮儀學堂") { app.everley.lifaos.ui.screens.life.SchoolScreen(it) },
        AppDef("affirm", "肯定語", "bubble", "#F48C7F", "life", "肯定語推送中心") { AffirmScreen(it) },
        AppDef("mailbox", "神秘信箱", "mail", "#F28FB0", "letters", "神秘信箱") { MailboxScreen(it) },
        AppDef("chronicle", "吟遊詩人", "scroll", "#C9A24A", "letters", "吟遊詩人") { ChronicleScreen(it) },
        AppDef("passport", "護照", "passport", "#C98F4E", "letters", "我的護照") { PassportScreen(it) },
        AppDef("slipList", "籤詩", "list", "#8E7BEF", "letters", "籤詩列表") { SlipListScreen(it) },
        AppDef("sanctuary", "安全屋", "shield", "#5FBF8F", "haven", "身心安全屋") { SanctuaryScreen(it) },
        AppDef("body", "身體小站", "soap", "#4FCBD0", "haven", "身體小站") { app.everley.lifaos.ui.screens.daily.BodyScreen(it) },
        AppDef("safety", "平安卡", "buoy", "#6FBF8A", "haven", "我的平安卡") { app.everley.lifaos.ui.screens.care.SafetyScreen(it) },
        AppDef("weekly", "週報", "chart", "#8B9DF2", "haven", "週報") { app.everley.lifaos.ui.screens.care.WeeklyScreen(it) },
        AppDef("remind", "提醒", "bell", "#F2B23A", "haven", "回診與吃藥提醒") { app.everley.lifaos.ui.screens.care.RemindScreen(it) },
        AppDef("boat", "小船", "boat", "#5EB9E8", "haven", "想喝一杯的時候") { app.everley.lifaos.ui.screens.care.BoatScreen(it) },
        AppDef("help", "資源", "phone", "#F28F7F", "haven", "真的能用的資源") { app.everley.lifaos.ui.screens.care.HelpScreen(it) },
        AppDef("moodHistory", "心情紀錄", "heart", "#5FBF8F", "haven", "情緒紀錄") { MoodHistoryScreen(it) },
        AppDef("escape", "避難小島", "umbrella", "#4CC4C9", "haven", "避難小島") { EscapeScreen(it) },
    )
}
