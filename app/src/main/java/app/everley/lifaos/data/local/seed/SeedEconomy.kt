// File: app/src/main/java/app/everley/lifaos/data/local/seed/SeedEconomy.kt
package app.everley.lifaos.data.local.seed

import app.everley.lifaos.data.local.entity.*

/** 經濟種子：碎片、配方、純現實商城、雙軌扭蛋、轉盤、籤詩、忌口黑名單。全部不含酒精，也不賣主題皮。 */
internal object SeedEconomy {

    fun fragments(now: String): List<FragmentEntity> = listOf(
        FragmentEntity("fr_hotel", "飯店房卡碎片", "key", "#8B9DF2", 0, "集滿 10 片，就能兌換一人獨享的舒適飯店住一晚。", now),
        FragmentEntity("fr_cocoa", "可可星塵", "cookie", "#C48D3F", 0, "3 顆換一張零食巧克力券。", now),
        FragmentEntity("fr_feather", "靈感羽毛", "feather", "#81F1F7", 0, "5 根換一個無罪惡感、純開新 OC 坑的下午。", now),
        FragmentEntity("fr_stardust", "星屑", "sparkle", "#FFF563", 0, "扭蛋抽到重複物時會變成星屑。", now),
        FragmentEntity("fr_clover", "四葉幸運草", "leaf", "#56BA5A", 0, "毛孩和小奇遇偶爾會帶回來。", now),
        FragmentEntity("fr_scroll", "古書頁", "book", "#F7B267", 0, "讀書和背單字時會飄出來。", now),
    )

    fun recipes(now: String): List<CraftRecipeEntity> = listOf(
        CraftRecipeEntity("cr_hotel", "飯店住一晚兌換券", "強冷氣、大水壓熱水澡、乾淨軟床與自由安靜。存款要先到 NT\$10,000，才不會動到生活底線。",
            listOf(RecipeInput("fr_hotel", 10)), RecipeOut.REAL, "一人獨享舒適飯店住一晚", 1, requiresDepositTwd = 10_000, updatedAt = now),
        CraftRecipeEntity("cr_choco", "零食巧克力券", "想吃甜的時候，就用星塵換。",
            listOf(RecipeInput("fr_cocoa", 3)), RecipeOut.REAL, "零食巧克力一份", 1, updatedAt = now),
        CraftRecipeEntity("cr_ocday", "純開新 OC 坑的下午", "不用完成、不用上架，單純設計一個新角色或新物種。",
            listOf(RecipeInput("fr_feather", 5)), RecipeOut.REAL, "無罪惡感純開新 OC 坑的下午", 1, updatedAt = now),
        CraftRecipeEntity("cr_tickets", "星屑換扭蛋券", "重複的東西不會浪費。",
            listOf(RecipeInput("fr_stardust", 5)), RecipeOut.TICKETS, "", 2, updatedAt = now),
        CraftRecipeEntity("cr_seal", "幸運草星輝", "把小小的幸運集起來，變成一枚星輝印章。",
            listOf(RecipeInput("fr_clover", 3), RecipeInput("fr_stardust", 2)), RecipeOut.SEALS, "", 1, updatedAt = now),
        CraftRecipeEntity("cr_book", "新書一本", "古書頁集滿，就去買一本想讀的書（NT\$350 內）。",
            listOf(RecipeInput("fr_scroll", 4)), RecipeOut.REAL, "一本想讀的新書（NT\$350 內）", 1, updatedAt = now),
    )

    private fun food(id: String, title: String, twd: Int, desc: String = "", tags: List<String> = emptyList(), order: Int) = ShopItemEntity(
        id = id, title = title, category = "美食飲品", description = desc, costBells = twd * 3, realMoneyTwd = twd,
        foodTags = tags, isFood = true, sortOrder = order,
    )

    private fun game(id: String, name: String, order: Int) = ShopItemEntity(
        id = id, title = "無罪惡感純玩遊戲券：《$name》1 小時", category = "遊戲時間",
        description = "這一小時只玩遊戲，不用想進度，也不用覺得浪費時間。", costBells = 200, sortOrder = 100 + order,
    )

    fun shop(now: String): List<ShopItemEntity> = listOf(
        food("si_ramen", "拉麵一碗", 250, tags = listOf("拉麵", "日式"), order = 0),
        food("si_sashimi", "生魚片", 300, tags = listOf("生魚片", "日式", "海鮮"), order = 1),
        food("si_pizza", "披薩", 350, tags = listOf("披薩"), order = 2),
        food("si_hotpot", "火鍋一頓", 400, "湯底和配料自己挑，避開不吃的就好。", listOf("火鍋"), 3),
        food("si_seafood", "海鮮（蛤蜊／魚／蝦）", 450, tags = listOf("海鮮", "蛤蜊", "魚", "蝦"), order = 4),
        food("si_xlb", "小籠湯包一籠", 180, tags = listOf("小籠湯包"), order = 5),
        food("si_korean", "韓式料理", 250, tags = listOf("韓式"), order = 6),
        food("si_japanese", "日式料理", 300, tags = listOf("日式"), order = 7),
        food("si_noodle", "泡麵（可以加蛋）", 40, tags = listOf("泡麵"), order = 8),
        food("si_choco", "巧克力", 60, tags = listOf("巧克力", "甜點"), order = 9),
        food("si_cookie", "餅乾零食", 50, tags = listOf("餅乾", "零食"), order = 10),
        food("si_soda", "汽水一罐", 30, tags = listOf("汽水"), order = 11),
        food("si_toast", "熱壓吐司", 80, tags = listOf("吐司"), order = 12),
        food("si_chicken", "鹹酥雞", 150, "九層塔和配料自己挑。", listOf("鹹酥雞"), 13),
        food("si_mcd", "麥當勞（無醬雞塊彩蛋）", 180, "雞塊不沾醬，就是最好吃的樣子。", listOf("麥當勞", "雞塊"), 14),
        food("si_kfc", "肯德基", 200, tags = listOf("肯德基"), order = 15),
        food("si_milktea", "冰淇淋奶茶（雪藏奶茶）", 75, "可加波霸、珍珠或布丁。", listOf("奶茶", "飲料"), 16),
        food("si_chocoice", "巧克力冰砂", 70, tags = listOf("冰砂", "巧克力", "飲料"), order = 17),
        food("si_blacktea", "無糖紅茶", 35, tags = listOf("紅茶", "飲料"), order = 18),
        game("si_g_splatoon", "斯普拉遁 3", 0),
        game("si_g_pokemon", "寶可夢", 1),
        game("si_g_toram", "Toram Online", 2),
        game("si_g_stardew", "星露谷物語", 3),
        game("si_g_acnh", "集合啦！動物森友會", 4),
        game("si_g_minecraft", "Minecraft", 5),
        game("si_g_botw", "薩爾達傳說：曠野之息", 6),
        game("si_g_sims", "The Sims 4", 7),
        game("si_g_bg3", "柏德之門 3", 8),
        game("si_g_ff14", "FFXIV", 9),
        ShopItemEntity("si_nap", "免罪惡感午睡 30 分鐘", "休息與自由", "睡飽也是一種進度。", 120, sortOrder = 200),
        ShopItemEntity("si_drama", "放空追劇一集", "休息與自由", "", 150, sortOrder = 201),
        ShopItemEntity("si_noreply", "整個晚上不回訊息", "休息與自由", "社交電量見底時，安靜是被允許的。", 200, sortOrder = 202),
        ShopItemEntity("si_crystal", "新水晶一顆", "收藏與水晶", "挑一顆和現在的自己最有共鳴的。", 1200, 2, 300, needsCooling = true, sortOrder = 300),
        ShopItemEntity("si_merch", "喜歡的角色週邊", "收藏與水晶", "壓克力、吊飾、徽章都可以。", 1500, 2, 400, needsCooling = true, sortOrder = 301),
        ShopItemEntity("si_hotel", "一人獨享舒適飯店住一晚", "體驗與大獎", "強冷氣、大水壓熱水澡、乾淨軟床與自由安靜。終極大獎：存款要先到 NT\$10,000。", 8000, 30, 3000, 10_000, needsCooling = true, coolingHours = 24, sortOrder = 400),
    ).map { it.copy(updatedAt = now) }

    fun gachaMachines(now: String): List<GachaMachineEntity> = listOf(
        GachaMachineEntity("gm_hint", "宇宙暗示與靈感機", "hint", "free", 0, freeDaily = 3, pityEvery = 8, pityRarity = "SR", colorHex = "#8B9DF2", updatedAt = now),
        GachaMachineEntity("gm_reward", "現實驚喜獎勵機", "reward", "ticket", 1, pityEvery = 10, pityRarity = "SR", colorHex = "#FDC0C7", updatedAt = now),
    )

    fun gachaPrizes(now: String): List<GachaPrizeEntity> {
        fun h(id: String, title: String, rarity: String, kind: String, detail: String = "", w: Int = 10) =
            GachaPrizeEntity(id, "gm_hint", title, detail, rarity, w, kind, updatedAt = now)
        fun r(id: String, title: String, rarity: String, twd: Int, tags: List<String> = emptyList(), w: Int = 10, kind: String = "reward", detail: String = "") =
            GachaPrizeEntity(id, "gm_reward", title, detail, rarity, w, kind, twd, tags, updatedAt = now)
        return listOf(
            h("gp_h01", "我已經是被好好照顧的人了。", "N", "affirmation", w = 14),
            h("gp_h02", "錢喜歡我，也一直穩穩地流向我。", "N", "affirmation", w = 14),
            h("gp_h03", "我的作品被對的人看見。", "N", "affirmation", w = 14),
            h("gp_h04", "我的房間涼爽、乾淨、安靜。", "N", "affirmation", w = 14),
            h("gp_h05", "OC 特徵題：汐尾絨兔＋圖書館員＋怕打雷", "R", "oc", w = 8),
            h("gp_h06", "OC 特徵題：雲爪＋郵差＋總是帶著熱可可", "R", "oc", w = 8),
            h("gp_h07", "OC 特徵題：絨羽獸＋夜間花店＋左右眼不同色", "R", "oc", w = 8),
            h("gp_h08", "塔羅微提示：星星——今天適合許一個很小的願", "R", "tarot", w = 8),
            h("gp_h09", "塔羅微提示：隱士——安靜不是退縮，是充電", "R", "tarot", w = 8),
            h("gp_h10", "單字微挑戰：serene", "SR", "word", "serene|寧靜的|The forest was serene after the rain.", 4),
            h("gp_h11", "單字微挑戰：cozy", "SR", "word", "cozy|溫暖舒適的|My room feels cozy and cool.", 4),
            h("gp_h12", "宇宙點名：今天畫一張你最喜歡的 OC", "SSR", "oc", w = 1),
            r("gp_r01", "汽水一罐", "N", 30, listOf("汽水"), 14),
            r("gp_r02", "餅乾一包", "N", 50, listOf("餅乾"), 14),
            r("gp_r03", "無糖紅茶一杯", "N", 35, listOf("紅茶"), 14),
            r("gp_r04", "純玩遊戲 30 分鐘", "N", 0, w = 14),
            r("gp_r05", "巧克力冰砂", "R", 70, listOf("冰砂", "巧克力"), 8),
            r("gp_r06", "熱壓吐司", "R", 80, listOf("吐司"), 8),
            r("gp_r07", "泡麵加蛋", "R", 45, listOf("泡麵"), 8),
            r("gp_r08", "雪藏奶茶加布丁", "R", 80, listOf("奶茶"), 8),
            r("gp_r09", "小籠湯包", "SR", 180, listOf("小籠湯包"), 4),
            r("gp_r10", "一碗拉麵", "SR", 250, listOf("拉麵"), 4),
            r("gp_r11", "鹹酥雞", "SR", 150, listOf("鹹酥雞"), 4),
            r("gp_r12", "角色週邊小物", "SR", 200, w = 3),
            r("gp_r13", "火鍋一頓", "SSR", 400, listOf("火鍋"), 1),
            r("gp_r14", "生魚片丼", "SSR", 300, listOf("生魚片"), 1),
            r("gp_r15", "飯店房卡碎片 ×2", "SSR", 0, w = 1, kind = "fragment", detail = "fr_hotel*2"),
        )
    }

    fun wheels(now: String): List<WheelEntity> = listOf(
        WheelEntity("wh_food", "今天吃什麼", listOf("拉麵", "生魚片", "披薩", "火鍋", "小籠湯包", "韓式拌飯", "日式咖哩", "鹹酥雞", "麥當勞", "肯德基", "熱壓吐司", "泡麵加蛋"), true, updatedAt = now),
        WheelEntity("wh_draw", "先畫哪張圖", listOf("Sylvie Winters", "Arlo Wintergreen", RainneSetup.NAME, "Yves Bai", "Zero", "汐尾絨兔新設計", "雲隙游龍速寫"), false, updatedAt = now),
        WheelEntity("wh_game", "玩哪款遊戲", listOf("斯普拉遁 3", "寶可夢", "Toram Online", "星露谷物語", "集合啦！動物森友會", "Minecraft", "薩爾達傳說：曠野之息", "The Sims 4", "柏德之門 3", "FFXIV"), false, updatedAt = now),
        WheelEntity("wh_low", "低電量先做哪個", listOf("喝兩口水", "濕紙巾擦臉", "乾洗髮", "吹 1 分鐘風", "摸一下兔兔", "畫一條線"), false, updatedAt = now),
    )

    fun omikuji(now: String): List<OmikujiSlipEntity> = listOf(
        OmikujiSlipEntity("om_01", "大吉", "今天的運氣像剛曬好的被子，鬆鬆軟軟。", "挑一件最想做的事，先做 5 分鐘。", "#FFF563", now),
        OmikujiSlipEntity("om_02", "中吉", "對的人正在慢慢靠近你的作品。", "發一張小圖到社群，不用完美。", "#FDC0C7", now),
        OmikujiSlipEntity("om_03", "小吉", "小小的好事會連續發生三次。", "記得把它們寫進日記。", "#9DFFB0", now),
        OmikujiSlipEntity("om_04", "吉", "今天適合安靜。安靜也是一種前進。", "社交電量低就關掉通知，沒關係。", "#81F1F7", now),
        OmikujiSlipEntity("om_05", "星吉", "夜晚的你特別有靈感。", "睡前留 10 分鐘給 SATS 或速寫。", "#8B9DF2", now),
        OmikujiSlipEntity("om_06", "森吉", "像森林一樣，慢慢長也是長。", "幫毛孩補一次水，順便也幫自己倒一杯。", "#56BA5A", now),
    )

    fun excludedFoods(now: String): List<ExcludedFoodEntity> = listOf(
        ExcludedFoodEntity("ex_offal", "內臟", listOf("大腸", "小腸", "豬肝", "雞肝", "雞胗", "腰子", "牛肚", "百頁", "豬心", "肥腸", "滷味內臟"), now),
        ExcludedFoodEntity("ex_gamey", "腥味重肉類", listOf("羊肉", "羊排", "薑母鴨", "鵝肉", "鹿肉"), now),
        ExcludedFoodEntity("ex_eggplant", "茄子", listOf("魚香茄子", "茄子煲"), now),
        ExcludedFoodEntity("ex_bittermelon", "苦瓜", emptyList(), now),
        ExcludedFoodEntity("ex_beans", "豆類", listOf("紅豆", "綠豆", "黃豆", "黑豆", "毛豆", "四季豆", "豌豆", "皇帝豆", "花豆", "豆沙"), now),
        ExcludedFoodEntity("ex_pepper", "青椒／甜椒", listOf("彩椒", "青椒", "甜椒", "紅椒", "黃椒"), now),
        ExcludedFoodEntity("ex_taro", "芋頭", listOf("芋圓", "芋泥", "芋頭酥", "芋香"), now),
        ExcludedFoodEntity("ex_durian", "榴槤", listOf("榴蓮"), now),
        ExcludedFoodEntity("ex_oat", "燕麥", listOf("燕麥奶", "燕麥片", "麥片粥"), now),
        ExcludedFoodEntity("ex_centuryegg", "皮蛋", listOf("皮蛋豆腐", "皮蛋瘦肉粥"), now),
        ExcludedFoodEntity("ex_alcohol", "酒精", listOf("酒", "啤酒", "調酒", "紅酒", "白酒", "燒酒", "清酒", "梅酒", "沙瓦", "highball", "雞尾酒", "微醺", "酒釀", "薑母鴨"), now),
    )
}
