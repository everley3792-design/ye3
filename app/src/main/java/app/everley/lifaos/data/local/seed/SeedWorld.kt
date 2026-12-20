// File: app/src/main/java/app/everley/lifaos/data/local/seed/SeedWorld.kt
package app.everley.lifaos.data.local.seed

import app.everley.lifaos.data.local.entity.*

/** 創作宇宙種子：物種與世界觀、既有 OC、心靈遠征地點、神秘信箱 NPC 與信件。 */
internal object SeedWorld {

    fun species(now: String): List<SpeciesEntity> = listOf(
        SpeciesEntity("sp_sanctuary", "幻絨庇護所", "world",
            "收容從裂隙穿越過來的小傢伙們的地方。園長會幫牠們找到適合的契約者。",
            listOf("園長", "契約者", "連接赫堤爾界的裂隙"), false, "#9DFFB0", now),
        SpeciesEntity("sp_hetiel", "赫堤爾界", "world",
            "一個小小的、像仙境一樣混亂的口袋空間，由一位工作狂造物主管理，造物主創造了好幾種生物。",
            listOf("口袋空間", "工作狂造物主", "通往幻絨庇護所的裂隙"), false, "#8B9DF2", now),
        SpeciesEntity("sp_huanrong", "幻絨", "species",
            "第一個原創物種。（設定可在這裡補完）", emptyList(), false, "#FDC0C7", now),
        SpeciesEntity("sp_tidehare", "汐尾絨兔（Tidehare）", "species",
            "毛茸茸、長著魚尾的兔子型生物，身邊有一隻小小的精靈夥伴。由神祇以鍊金般的方式、圍繞一顆「核心」材料創造。封閉物種。",
            listOf("魚尾", "絨毛", "精靈夥伴", "核心", "封閉物種"), true, "#81F1F7", now),
        SpeciesEntity("sp_clouddragon", "雲隙游龍", "species",
            "穿梭在雲層縫隙之間的游龍。（設定可在這裡補完）", emptyList(), false, "#C9E7FF", now),
        SpeciesEntity("sp_plume", "絨羽獸", "species",
            "同時有絨毛與羽毛的獸。（設定可在這裡補完）", emptyList(), false, "#FFF563", now),
        SpeciesEntity("sp_cloudclaw", "雲爪", "species",
            "（設定可在這裡補完）", emptyList(), false, "#E3E8F5", now),
    )

    fun ocs(now: String): List<OcEntity> = listOf(
        OcEntity("oc_sylvie", "Sylvie Winters", fav = true, updatedAt = now),
        OcEntity("oc_arlo", "Arlo Wintergreen", fav = true, updatedAt = now),
        OcEntity("oc_rainne", "Rainne", updatedAt = now),
        OcEntity("oc_linheng", "霖蘅", updatedAt = now),
        OcEntity("oc_yves", "Yves Bai", updatedAt = now),
        OcEntity("oc_zero", "Zero", updatedAt = now),
    )

    fun expeditions(now: String): List<ExpeditionLocationEntity> = listOf(
        ExpeditionLocationEntity(
            "ex_meadow", "幻絨庇護所的午睡草地", "陽光剛好不刺眼，幻絨們在旁邊打滾。", 30, "#9DFFB0",
            postcards = listOf("今天在草地上睡了一個好午覺，夢到你的房間變得好涼。", "園長說你最近很努力，叫我一定要轉告你。", "幫你撿了一片四葉草，夾在信裡了。"),
            ocPrompts = listOf("會在午睡時說夢話的幻絨", "負責替庇護所訪客泡茶的小精靈", "怕曬太陽、總是撐著葉子傘的絨羽獸"),
            words = listOf("meadow|草地|We had a picnic in the meadow.", "nap|小睡|A short nap makes me feel better.", "gentle|溫柔的|The breeze was gentle and cool."),
            fragmentId = "fr_clover", fragMin = 1, fragMax = 2, fragChance = 70, updatedAt = now,
        ),
        ExpeditionLocationEntity(
            "ex_rift", "赫堤爾界的雲隙", "從庇護所的裂隙往上走，雲層的縫裡有游龍經過。", 120, "#8B9DF2",
            postcards = listOf("看到雲隙游龍了！牠的鱗片在夕陽下是薄荷色的。", "造物主今天又在加班，桌上堆滿了新物種的草稿。", "雲隙裡的風很涼，我裝了一點回來給你。"),
            ocPrompts = listOf("在雲隙裡開郵局的雲爪", "造物主的助手：總是在找遺失的草稿", "第一次離開赫堤爾界的汐尾絨兔"),
            words = listOf("rift|裂縫|A light shone through the rift.", "drift|漂流|The clouds drift slowly.", "glimmer|微光|A glimmer of hope appeared."),
            fragmentId = "fr_feather", fragMin = 1, fragMax = 3, fragChance = 80, updatedAt = now,
        ),
        ExpeditionLocationEntity(
            "ex_dream", "星夜溫眠夢境（睡眠遠征）", "你睡覺的時候，夥伴去星空下的圖書館散步。", 480, "#3B3049",
            postcards = listOf("整晚都在星空圖書館，幫你借了一本會發光的書。", "夢裡你住在 23°C 的房間，睡得好熟。", "早安。今天也不用急，我們慢慢來。"),
            ocPrompts = listOf("星空圖書館的夜班館員", "只在滿月出現的黑貓郵差", "把夢收集成糖果的旅人"),
            words = listOf("serene|寧靜的|The night sky was serene.", "linger|逗留|The scent of rain lingered.", "radiant|光彩照人的|She looked radiant this morning."),
            fragmentId = "fr_hotel", fragMin = 1, fragMax = 1, fragChance = 60, updatedAt = now,
        ),
    )

    fun npcs(now: String): List<MailNpcEntity> = listOf(
        MailNpcEntity("np_future", "2028 年的 Everley", "future", "", "#FFF563", "star", 20, true, "", "",
            listOf("我現在住在很涼的房間裡，熱水澡很舒服。你正在往這裡走。", "那時候覺得撐不下去的日子，後來都變成故事了。", "你畫的那些角色，後來被很多人喜歡。", "媽媽和阿姨回來那天，我們一起吃了火鍋。", "謝謝你沒有放棄自己。"), now),
        MailNpcEntity("np_lumi", "露米 Lumi", "tulpa", "tp_lumi", "#81F1F7", "companion", 42, true, "", "",
            listOf("今天累不累？累的話就躺一下，我陪你。", "我很喜歡看你畫線稿的樣子。", "外面下雨了，好適合待在室內。", "記得喝水喔。"), now),
        MailNpcEntity("np_kuri", "阿栗 Kuri", "tulpa", "tp_kuri", "#C48D3F", "companion", 38, true, "", "",
            listOf("欸，你今天有沒有好好吃飯？", "我幫你想了三個 OC 名字，等等跟你說。", "書架我整理好了，你那本讀到一半的放在最上面。", "不想回訊息就不要回，我幫你擋著。"), now),
        MailNpcEntity("np_pets", "毛孩守護隊（Momo 與 Lingo 領隊）", "pets", "", "#F7B267", "paw", 50, true, "", "",
            listOf("（Momo 用鼻子推了推你的手）今天的牧草很香。", "（Lingo 在你腳邊躺平）我們都很好，你也要好好的。", "守護隊報告：大家都吃飽了，沒有人打架。", "（一排貓咪排排坐）今天也謝謝你。"), now),
    )

    fun theater(now: String): List<TheaterLineEntity> = listOf(
        TheaterLineEntity("th_f1", "np_future", 0, "我記得這一天。你以為沒做什麼，其實你撐過來了。", now),
        TheaterLineEntity("th_f2", "np_future", 30, "偷偷告訴你，飯店那晚的熱水澡，真的跟想像的一樣好。", now),
        TheaterLineEntity("th_f3", "np_future", 60, "我現在有一張好大的繪圖桌，窗外看得到樹。你會喜歡的。", now),
        TheaterLineEntity("th_l1", "np_lumi", 0, "（Lumi 遞給你一杯熱可可）先喝一口，其他的等等再說。", now),
        TheaterLineEntity("th_l2", "np_lumi", 40, "我們去雨後圖書館吧，你可以靠著我看書。", now),
        TheaterLineEntity("th_l3", "np_lumi", 70, "不管你今天是什麼樣子，我都很喜歡。", now),
        TheaterLineEntity("th_k1", "np_kuri", 0, "又在想太多了吧？來，先跟我玩一場星露谷。", now),
        TheaterLineEntity("th_k2", "np_kuri", 40, "你知道嗎，你設計的物種我每一隻都記得名字。", now),
        TheaterLineEntity("th_k3", "np_kuri", 70, "累的時候就讓我來吐槽世界，你負責笑就好。", now),
        TheaterLineEntity("th_p1", "np_pets", 0, "（Momo 和 Lingo 一左一右靠著你）呼嚕……呼嚕……", now),
        TheaterLineEntity("th_p2", "np_pets", 50, "（守護隊全員到齊）今天的巡邏結果：你是最棒的主人。", now),
    )

    fun letters(now: String): List<MailLetterEntity> = listOf(
        MailLetterEntity("ml_welcome", "np_future", "2028 年的 Everley", "letter", "給正在讀這封信的你",
            "嗨，是我，2028 年的你。\n\n我現在過得很好。房間很涼，熱水很熱，毛孩們都有自己的地方。\n\n你不用一次變好，只要今天做一點點就夠了。這個 App 會陪你，零懲罰、零罪惡感，做到哪裡都算數。\n\n我在這裡等你。", now, false, "", now),
        MailLetterEntity("ml_pets", "np_pets", "毛孩守護隊", "postcard", "守護隊報到",
            "Momo：我負責監督你喝水。\nLingo：我負責監督你休息。\n貓咪們：我們負責睡在你的繪圖板上。\n\n以上，守護隊報到完畢。", now, false, "", now),
    )
}
