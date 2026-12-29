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

    /** 搬過家或拿掉的，舊的捷徑、通知、資料夾還是帶得到地方 */
    val moved = mapOf("practice" to "art", "music" to "notes", "spell" to "witch")
    fun get(id: String): AppDef? = byId[moved[id] ?: id]
    fun hubOf(appId: String): String? = get(appId)?.hubId
    /** 住在一起的 App：分頁列只出現一格，進去之後再切換 */
    val suites: Map<String, Pair<String, String>> = mapOf("atelier" to ("工作室" to "desk"), "art" to ("作品" to "palette"), "body" to ("身體" to "soap"), "safety" to ("平安" to "buoy"), "timers" to ("計時器" to "timer"), "dex" to ("冒險手冊" to "book"), "shop" to ("商店街" to "bag"), "witch" to ("魔女小屋" to "wand"), "outing" to ("出門" to "train"), "calendar" to ("日曆" to "calendar"), "insight" to ("生活分析" to "chart"), "academy" to ("學習中心" to "school"), "goals" to ("目標與顯化" to "target"), "shifting" to ("想像與專注" to "swirl"), "house" to ("住處與夢想家" to "home"), "guild" to ("任務與挑戰" to "flag"))
    fun lead(id: String): String = get(id)?.suite?.ifBlank { null } ?: id
    fun mates(id: String): List<AppDef> = get(id)?.suite?.takeIf { it.isNotBlank() }?.let { k -> apps.filter { it.suite == k }.sortedBy { if (it.id == k) 0 else 1 } }.orEmpty()
    fun hubApps(hubId: String): List<AppDef> = apps.filter { it.hubId == hubId }
    /** 資料夾裡看得到的格子數（住在一起的算一格） */
    fun spots(hubId: String): Int = hubApps(hubId).map { lead(it.id) }.distinct().size
    val availableHubs: List<HubDef> get() = Hubs.all.filter { h -> apps.any { it.hubId == h.id } }

    private fun coreApps(): List<AppDef> = listOf(
        AppDef("calendar", "日曆", "calendar", "#5EB9E8", "life", "日曆與行程", suite = "calendar") { CalendarScreen(it) },
        AppDef("almanac", "年曆", "companion", "#7CCABB", "life", "和霖蘅的年曆", suite = "calendar") { app.everley.lifaos.ui.screens.life.AlmanacScreen(it) },
        AppDef("weather", "天氣", "cloud", "#5CC6E4", "life", "天氣", suite = "calendar") { app.everley.lifaos.ui.screens.life.WeatherScreen(it) },
        AppDef("remind", "提醒", "bell", "#F2B23A", "life", "回診與吃藥提醒", suite = "calendar") { app.everley.lifaos.ui.screens.care.RemindScreen(it) },
        AppDef("notes", "筆記本", "feather", "#6FC3C0", "life", "筆記本") { app.everley.lifaos.ui.screens.notes.NotesScreen(it) },
        AppDef("lists", "清單", "list", "#77C35B", "life", "清單與固定的事") { app.everley.lifaos.ui.screens.drawers.ListsScreen(it) },
        AppDef("inbox", "快速收集", "tray", "#F2B23A", "life", "先丟進來") { app.everley.lifaos.ui.screens.daily.InboxScreen(it) },
        AppDef("wallet", "記帳本", "wallet", "#E3B52E", "life", "記帳與接案帳本") { LedgerScreen(it) },
        AppDef("outing", "要出門", "train", "#6FA3E8", "life", "要出門", suite = "outing") { app.everley.lifaos.ui.screens.daily.OutingScreen(it) },
        AppDef("closet", "衣櫃", "shirt", "#B39CE6", "life", "衣櫃與鏡子", suite = "outing") { app.everley.lifaos.ui.screens.daily.ClosetScreen(it) },
        AppDef("people", "人際", "chat", "#F2A3BE", "life", "人際與界線") { app.everley.lifaos.ui.screens.daily.PeopleScreen(it) },
        AppDef("papers", "重要的東西", "folder", "#C98F4E", "life", "重要的東西") { app.everley.lifaos.ui.screens.drawers.PapersScreen(it) },
        AppDef("insight", "洞察", "chart", "#8B9DF2", "haven", "洞察", suite = "insight") { app.everley.lifaos.ui.screens.care.InsightScreen(it) },
        AppDef("weekly", "週報", "memo", "#8B9DF2", "haven", "週報", suite = "insight") { app.everley.lifaos.ui.screens.care.WeeklyScreen(it) },
        AppDef("moodHistory", "心情", "heart", "#5FBF8F", "haven", "情緒紀錄", suite = "insight") { MoodHistoryScreen(it) },
        AppDef("body", "身體小站", "soap", "#4FCBD0", "haven", "身體小站", suite = "body") { app.everley.lifaos.ui.screens.daily.BodyScreen(it) },
        AppDef("food", "吃什麼", "rice", "#F5A44C", "haven", "今天吃什麼", suite = "body") { app.everley.lifaos.ui.screens.daily.FoodScreen(it) },
        AppDef("safety", "平安卡", "buoy", "#6FBF8A", "haven", "我的平安卡", suite = "safety") { app.everley.lifaos.ui.screens.care.SafetyScreen(it) },
        AppDef("boat", "小船", "boat", "#5EB9E8", "haven", "想喝一杯的時候", suite = "safety") { app.everley.lifaos.ui.screens.care.BoatScreen(it) },
        AppDef("sanctuary", "安全屋", "shield", "#5FBF8F", "haven", "身心安全屋") { SanctuaryScreen(it) },
        AppDef("help", "資源", "phone", "#F28F7F", "haven", "真的能用的資源", suite = "safety") { app.everley.lifaos.ui.screens.care.HelpScreen(it) },
        AppDef("escape", "避難小島", "umbrella", "#4CC4C9", "haven", "避難小島") { EscapeScreen(it) },
        AppDef("academy", "學院", "school", "#6FAE9C", "campus", "Lifa Academy", suite = "academy") { app.everley.lifaos.ui.screens.academy.AcademyScreen(it) },
        AppDef("school", "禮儀與生活技能", "teapot", "#6FAE9C", "campus", "綠蔭禮儀學堂", suite = "academy") { app.everley.lifaos.ui.screens.life.SchoolScreen(it) },
        AppDef("vocab", "英文學習", "abc", "#5EB9E8", "campus", "英文與單字卡", suite = "academy") { VocabScreen(it) },
        AppDef("books", "書架", "book", "#C48D3F", "campus", "書架", suite = "academy") { BooksScreen(it) },
        AppDef("atelier", "工作室", "desk", "#D98F3E", "workshop", "工作室", suite = "atelier") { app.everley.lifaos.ui.screens.studio.AtelierScreen(it) },
        AppDef("art", "作品", "palette", "#F08FA8", "workshop", "作品", suite = "art") { app.everley.lifaos.ui.screens.studio.ArtScreen(it) },
        AppDef("batch", "設計", "grid", "#8B9DF2", "workshop", "設計", suite = "art") { app.everley.lifaos.ui.screens.studio.BatchScreen(it) },
        AppDef("museum", "物種博物館", "seal", "#8B9DF2", "workshop", "物種博物館") { app.everley.lifaos.ui.screens.studio.MuseumScreen(it) },
        AppDef("bounty", "接案", "pin", "#B9824A", "workshop", "接案", suite = "atelier") { BountyScreen(it) },
        AppDef("desk", "報價", "calc", "#C98F4E", "workshop", "報價與貼文", suite = "atelier") { app.everley.lifaos.ui.screens.studio.DeskScreen(it) },
        AppDef("clients", "客戶", "person", "#B9824A", "workshop", "客戶", suite = "atelier") { app.everley.lifaos.ui.screens.studio.ClientsScreen(it) },
        AppDef("income", "收入", "bells", "#77A35B", "workshop", "收入報表", suite = "atelier") { app.everley.lifaos.ui.screens.studio.IncomeScreen(it) },
        AppDef("oc", "OC", "bulb", "#F7A27C", "workshop", "OC 與世界觀") { OcScreen(it) },
        AppDef("kit", "創作工具", "comic", "#F49AB5", "workshop", "創作工具") { app.everley.lifaos.ui.screens.studio.KitScreen(it) },
        AppDef("affirm", "肯定語", "bubble", "#F48C7F", "manifest", "肯定語", suite = "goals") { AffirmScreen(it) },
        AppDef("override", "現實覆寫", "wand", "#A58BE8", "manifest", "現實覆寫", suite = "goals") { OverrideScreen(it) },
        AppDef("evidence", "證據簿", "sparkle", "#F2B23A", "manifest", "證據簿", suite = "goals") { app.everley.lifaos.ui.screens.manifest.EvidenceScreen(it) },
        AppDef("goals", "大目標", "target", "#F5A44C", "manifest", "大目標", suite = "goals") { app.everley.lifaos.ui.screens.drawers.GoalsScreen(it) },
        AppDef("sats", "睡前", "moon", "#7F8CE0", "manifest", "睡前流程", suite = "goals") { app.everley.lifaos.ui.screens.manifest.SatsScreen(it) },
        AppDef("tulpa", "Tulpa", "companion", "#F2A3BE", "manifest", "Tulpamancy 空間") { TulpaScreen(it) },
        AppDef("witch", "魔女屋", "mushroom", "#8E7BEF", "manifest", "魔女小屋", suite = "witch") { app.everley.lifaos.ui.screens.spirit.WitchScreen(it) },
        AppDef("tarot", "塔羅", "cards", "#7F8CE0", "manifest", "塔羅", suite = "witch") { TarotScreen(it) },
        AppDef("fortune", "抽籤轉盤", "wheel", "#8E7BEF", "manifest", "抽籤與轉盤", suite = "witch") { FortuneScreen(it) },
        AppDef("slipList", "籤詩本", "list", "#8E7BEF", "manifest", "籤詩本", suite = "witch") { SlipListScreen(it) },
        AppDef("crystals", "水晶", "gem", "#B39CE6", "manifest", "水晶收藏櫃", suite = "witch") { CrystalsScreen(it) },
        AppDef("shifting", "Shifting", "swirl", "#6FA3E8", "manifest", "Reality Shifting", suite = "shifting") { ShiftingScreen(it) },
        AppDef("telekinesis", "念力", "pinwheel", "#4FCBD0", "manifest", "念力訓練", suite = "shifting") { TelekinesisScreen(it) },
        AppDef("room", "我的小屋", "sofa", "#F2A3BE", "nest", "我的小屋") { RoomScreen(it) },
        AppDef("garden", "小花園", "flower", "#6CC97A", "nest", "小花園") { GardenScreen(it) },
        AppDef("house", "家", "home", "#C98F4E", "nest", "住處與家", suite = "house") { app.everley.lifaos.ui.screens.daily.HouseScreen(it) },
        AppDef("pets", "毛孩", "paw", "#77C35B", "nest", "毛孩照護") { PetsScreen(it) },
        AppDef("dreamhome", "夢想家", "hotel", "#F49AB5", "nest", "夢想家設計簿", suite = "house") { app.everley.lifaos.ui.screens.manifest.DreamHomeScreen(it) },
        AppDef("guild", "任務公會", "flag", "#3CC7B5", "growth", "任務公會", suite = "guild") { GuildScreen(it) },
        AppDef("timers", "計時器", "timer", "#F5A44C", "growth", "番茄與計時", suite = "timers") { TimersScreen(it) },
        AppDef("tiny", "小籤筒", "jar", "#F2B23A", "growth", "小籤筒", suite = "timers") { app.everley.lifaos.ui.screens.timers.TinyScreen(it) },
        AppDef("boss", "Boss 討伐", "sword", "#EF6F61", "growth", "Boss 討伐", suite = "guild") { BossScreen(it) },
        AppDef("skills", "技能樹", "tree", "#5CC24E", "growth", "技能樹", suite = "dex") { SkillsScreen(it) },
        AppDef("pass", "季節通行證", "crown", "#F2B23A", "growth", "季節通行證", suite = "dex") { PassScreen(it) },
        AppDef("stamps", "永久集章", "stamp", "#17C3AD", "growth", "永久集章", suite = "dex") { StampsScreen(it) },
        AppDef("dex", "圖鑑", "book", "#17C3AD", "growth", "圖鑑", suite = "dex") { DexScreen(it) },
        AppDef("titles", "稱號機", "tag", "#7C83FD", "growth", "稱號機", suite = "dex") { TitlesScreen(it) },
        AppDef("shop", "現實商城", "bag", "#77C35B", "growth", "現實商城", suite = "shop") { ShopScreen(it) },
        AppDef("gacha", "扭蛋機", "gacha", "#F49AB5", "growth", "扭蛋機", suite = "shop") { GachaScreen(it) },
        AppDef("vault", "冷靜箱", "hourglass", "#66CFE0", "growth", "冷靜願望箱", suite = "shop") { VaultScreen(it) },
        AppDef("pockets", "口袋", "gift", "#D9A55A", "growth", "口袋", suite = "shop") { PocketsScreen(it) },
        AppDef("bag", "道具袋", "chest", "#E0A048", "growth", "道具袋", suite = "shop") { BagScreen(it) },
        AppDef("craft", "鍊金工坊", "hammer", "#D98F3E", "growth", "鍊金工坊", suite = "shop") { CraftScreen(it) },
        AppDef("genesis", "設定與偏好", "sliders", "#8E7BEF", "settings", "創世調校") { GenesisScreen(it) },
        AppDef("mailbox", "信箱", "mail", "#F28FB0", "letters", "神秘信箱") { MailboxScreen(it) },
        AppDef("chronicle", "生活紀事", "scroll", "#C9A24A", "letters", "吟遊詩人") { ChronicleScreen(it) },
        AppDef("passport", "護照", "passport", "#C98F4E", "letters", "我的護照") { PassportScreen(it) },
        AppDef("dice", "骰桌", "gamepad", "#8C8AF0", "letters", "骰桌") { app.everley.lifaos.ui.screens.dice.DiceScreen(it) },
        AppDef("expedition", "心靈遠征", "compass", "#4FB6E8", "letters", "心靈遠征") { ExpeditionScreen(it) },
        AppDef("today", "今天", "sun", "#F2B23A", "outer", "今天") { app.everley.lifaos.ui.screens.today.TodayScreen(it) },
        AppDef("tea", "茶話", "teacup", "#4FB3A5", "outer", "茶話", full = true) { },
    )
}
