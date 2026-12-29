// File: app/src/main/java/app/everley/lifaos/data/local/seed/SeedCore.kt
package app.everley.lifaos.data.local.seed

import app.everley.lifaos.data.local.entity.*

/** 核心遊戲種子：玩家、規則、寶箱、六階任務、奇遇、通行證、慶典、Boss、技能、計時器。 */
internal object SeedCore {

    fun player(now: String) = PlayerStateEntity(
        bells = 500, tickets = 3, starSeals = 3, bellsLifetime = 500, sealsLifetime = 3,
        targetBossId = "bs_slime", titlePrefixId = "tp_pre_morning", titleSuffixId = "tp_suf_manifest",
        subJobId = "tp_job_designer", socialBattery = 60, genderImage = "neutral", updatedAt = now,
    )

    fun rules(now: String) = GameRulesEntity(updatedAt = now)

    fun chests(now: String): List<ChestRewardEntity> = listOf(
        ChestRewardEntity("dc_01", "daily", weight = 30, type = RewardType.BELLS, amount = 120, updatedAt = now),
        ChestRewardEntity("dc_02", "daily", weight = 20, type = RewardType.TICKETS, amount = 1, updatedAt = now),
        ChestRewardEntity("dc_03", "daily", weight = 18, type = RewardType.FRAGMENT, amount = 1, fragmentId = "fr_feather", updatedAt = now),
        ChestRewardEntity("dc_04", "daily", weight = 14, type = RewardType.FRAGMENT, amount = 1, fragmentId = "fr_cocoa", updatedAt = now),
        ChestRewardEntity("dc_05", "daily", weight = 10, type = RewardType.REAL, text = "無糖紅茶一杯", updatedAt = now),
        ChestRewardEntity("dc_06", "daily", weight = 6, type = RewardType.FRAGMENT, amount = 1, fragmentId = "fr_hotel", updatedAt = now),
        ChestRewardEntity("dc_07", "daily", weight = 4, type = RewardType.SEALS, amount = 1, updatedAt = now),
        ChestRewardEntity("wc_25", "weekly", pct = 25, type = RewardType.BELLS, amount = 150, updatedAt = now),
        ChestRewardEntity("wc_50", "weekly", pct = 50, type = RewardType.TICKETS, amount = 1, updatedAt = now),
        ChestRewardEntity("wc_75", "weekly", pct = 75, type = RewardType.FRAGMENT, amount = 2, fragmentId = "fr_cocoa", updatedAt = now),
        ChestRewardEntity("wc_100", "weekly", pct = 100, type = RewardType.REAL, text = "冰淇淋奶茶（雪藏奶茶）加你喜歡的配料", updatedAt = now),
    )

    private fun q(
        id: String, title: String, tier: String, now: String,
        minutes: Int = 5, bells: Int = 60, tickets: Int = 0, category: String = "", energy: String = "any",
        note: String = "", target: Int = 1, moon: String = "any", season: String = "", rolling: Boolean = false,
        skill: String = "", drop: String = "", dropQty: Int = 1, dropChance: Int = 35, subtasks: List<String> = emptyList(),
        seals: Int = 0, order: Int = 0,
    ) = QuestEntity(
        id = id, title = title, tier = tier, category = category, note = note, durationMin = minutes,
        rewardBells = bells, rewardTickets = tickets, rewardSeals = seals, energy = energy, target = target, moon = moon,
        season = season, rolling = rolling, skillId = skill, dropFragmentId = drop, dropQty = dropQty, dropChance = dropChance,
        subtasks = subtasks.mapIndexed { i, t -> Subtask("${id}_s$i", t) }, sortOrder = order, createdAt = now, updatedAt = now,
    )

    fun quests(now: String): List<QuestEntity> = listOf(
        // ── 低電量微任務（鬱期也做得到；做完照樣給滿分） ──
        q("q_low_wipe", "用濕紙巾擦臉或漱口 30 秒", QuestTier.LOW, now, 1, 80, 1, "自我照顧", "low", "沒有熱水也沒關係，這樣就算完成。", skill = "sk_heal", subtasks = listOf("拿一張濕紙巾或倒半杯漱口水", "擦臉／含 30 秒", "吐掉，好了")),
        q("q_low_water", "喝兩口水", QuestTier.LOW, now, 1, 50, 0, "自我照顧", "low", skill = "sk_heal", order = 1),
        q("q_low_dryshampoo", "乾洗髮抓一抓頭髮", QuestTier.LOW, now, 2, 70, 0, "自我照顧", "low", skill = "sk_heal", order = 2),
        q("q_low_air", "打開窗戶或電風扇，讓臉吹 1 分鐘風", QuestTier.LOW, now, 1, 50, 0, "環境", "low", "悶熱的時候，先讓身體涼一點點。", skill = "sk_heal", order = 3),
        q("q_low_pet", "摸一下 Momo 或 Lingo", QuestTier.LOW, now, 1, 60, 0, "毛孩", "low", skill = "sk_beast", drop = "fr_clover", order = 4),
        q("q_low_line", "畫一條線就好（任何線都算）", QuestTier.LOW, now, 1, 80, 1, "創作", "low", "一條線也是作品的開始。", skill = "sk_art", drop = "fr_feather", order = 5),
        q("q_low_aff", "躺著念一句肯定語", QuestTier.LOW, now, 1, 50, 0, "顯化", "low", skill = "sk_manifest", order = 6),
        q("q_low_bite", "吃一口有營養的東西", QuestTier.LOW, now, 2, 60, 0, "自我照顧", "low", "一片吐司、一顆蛋、一根香蕉都可以。", skill = "sk_heal", order = 7),
        // ── 每日日課 ──
        q("q_da_pets", "兔子早晚巡一圈：牧草、水、食慾與便便", QuestTier.DAILY, now, 15, 120, 0, "毛孩", skill = "sk_beast", subtasks = listOf("補牧草與換水", "分別看 Momo 和 Lingo 的食慾與便便", "清潔便盆"), order = 10),
        q("q_da_sketch", "速寫或線稿 15 分鐘", QuestTier.DAILY, now, 15, 120, 1, "創作", "steady", skill = "sk_art", drop = "fr_feather", order = 11),
        q("q_da_read", "讀 10 分鐘書（中文或英文都算）", QuestTier.DAILY, now, 10, 90, 0, "閱讀", skill = "sk_lang", drop = "fr_scroll", order = 12),
        q("q_da_vocab", "複習 3 張單字卡", QuestTier.DAILY, now, 5, 80, 0, "英文", skill = "sk_lang", drop = "fr_scroll", order = 13),
        q("q_da_sats", "睡前 SATS 10 分鐘", QuestTier.DAILY, now, 10, 90, 0, "顯化", skill = "sk_manifest", order = 14),
        q("q_da_skin", "局部護膚：臉＋手＋身體乳", QuestTier.DAILY, now, 5, 80, 0, "自我照顧", skill = "sk_heal", order = 15),
        q("q_da_reply", "回覆一則委託或粉絲訊息", QuestTier.DAILY, now, 5, 100, 0, "接案", "steady", "沒回完會自動留到明天，不會過期。", rolling = true, skill = "sk_caravan", order = 16),
        // ── 每週團本 ──
        q("q_wk_oc", "完成一張 OC 半身或完稿", QuestTier.WEEKLY, now, 120, 400, 2, "創作", "surge", skill = "sk_art", drop = "fr_feather", dropQty = 2, dropChance = 80, order = 20),
        q("q_wk_post", "發 2 篇社群貼文", QuestTier.WEEKLY, now, 30, 250, 1, "社群", target = 2, skill = "sk_caravan", order = 21),
        q("q_wk_desk", "整理繪圖桌的一角", QuestTier.WEEKLY, now, 15, 200, 1, "環境", skill = "sk_heal", order = 22),
        q("q_wk_ledger", "記帳回顧 10 分鐘", QuestTier.WEEKLY, now, 10, 180, 1, "財務", skill = "sk_caravan", drop = "fr_clover", order = 23),
        q("q_wk_tarot", "抽一張本週塔羅並寫一句筆記", QuestTier.WEEKLY, now, 10, 180, 1, "巫術", skill = "sk_witch", order = 24),
        q("q_wk_petclean", "毛孩區大清潔一次（貓砂、兔籠、狗窩）", QuestTier.WEEKLY, now, 60, 350, 2, "毛孩", skill = "sk_beast", subtasks = listOf("貓砂全換", "兔籠墊料", "狗窩拍一拍曬一曬"), order = 25),
        // ── 每月遠征（新月／滿月；沒做完原封不動繼承到下個月） ──
        q("q_mo_newmoon", "新月許願清單：寫下這個月想被實現的 3 件事", QuestTier.MONTHLY, now, 20, 500, 2, "顯化", moon = "new", skill = "sk_witch", order = 30),
        q("q_mo_fullmoon", "滿月感恩與釋放：寫 5 個謝謝、放下 1 件事", QuestTier.MONTHLY, now, 20, 500, 2, "顯化", moon = "full", skill = "sk_witch", order = 31),
        q("q_mo_shop", "上架 1 個 OC 或物種設計販售", QuestTier.MONTHLY, now, 180, 800, 3, "接案", "surge", skill = "sk_caravan", drop = "fr_hotel", dropChance = 60, order = 32),
        q("q_mo_book", "讀完一本書（每讀完一章 +1）", QuestTier.MONTHLY, now, 20, 600, 2, "閱讀", target = 8, skill = "sk_lang", order = 33),
        q("q_mo_save", "飯店基金存入 NT\$1,000（每存 NT\$250 +1）", QuestTier.MONTHLY, now, 5, 700, 2, "財務", target = 4, skill = "sk_caravan", drop = "fr_hotel", dropChance = 70, order = 34),
        // ── 每季慶典 ──
        q("q_se_spring", "芽萌顯化祭：設計一隻新的幻絨或汐尾絨兔", QuestTier.SEASONAL, now, 240, 1200, 5, "創作", season = "spring", skill = "sk_art", order = 40),
        q("q_se_summer", "沁涼避暑季：喝水＋冰敷 30 次（不用連續）", QuestTier.SEASONAL, now, 2, 1000, 4, "自我照顧", target = 30, season = "summer", skill = "sk_heal", order = 41),
        q("q_se_autumn", "豐收創作祭：整理一份 OC 委託作品集", QuestTier.SEASONAL, now, 180, 1200, 5, "接案", season = "autumn", skill = "sk_caravan", order = 42),
        q("q_se_winter", "星夜溫眠祭：在 1 點前躺下 14 次（不用連續）", QuestTier.SEASONAL, now, 1, 1000, 4, "自我照顧", target = 14, season = "winter", skill = "sk_heal", order = 43),
        q("q_se_winter2", "星夜溫眠祭：畫一張雲隙游龍的冬夜插圖", QuestTier.SEASONAL, now, 180, 1200, 5, "創作", season = "winter", skill = "sk_art", order = 44),
        // ── 年度史詩 ──
        q("q_ye_hotel", "飯店與新家基金：一年 12 章", QuestTier.YEARLY, now, 10, 3000, 10, "財務", target = 12, skill = "sk_caravan", order = 50),
        q("q_ye_english", "英文升級：讀完一本英文小說（12 章）", QuestTier.YEARLY, now, 30, 3000, 10, "英文", target = 12, skill = "sk_lang", order = 51),
        q("q_ye_social", "社群經營：作品被好好看見（12 章）", QuestTier.YEARLY, now, 30, 3000, 10, "社群", target = 12, skill = "sk_caravan", order = 52),
        // ── 主線目標 ──
        q("q_main_home", "理想居所藍圖：23°C、熱水、乾淨、自己的繪圖桌", QuestTier.MAIN, now, 30, 800, 3, "居所", skill = "sk_manifest", subtasks = listOf("寫下理想房間的 5 個細節", "存一張參考圖", "SATS 時走進去一次"), order = 60),
        q("q_main_glow", "外貌全方位精修：每天做一個小保養", QuestTier.MAIN, now, 10, 600, 2, "外貌", target = 30, skill = "sk_heal", order = 61),
        q("q_main_income", "畫技變現：月收 NT\$10,000", QuestTier.MAIN, now, 60, 1500, 5, "接案", target = 10, skill = "sk_caravan", note = "每收 NT\$1,000 就 +1。", order = 62),
    )

    fun fates(now: String): List<FateEntity> = listOf(
        FateEntity("ft_01", "把肩膀往後轉 5 圈", "balloon", minutes = 1, rewardBells = 60, updatedAt = now),
        FateEntity("ft_02", "對 Momo 或 Lingo 說一句謝謝", "pigeon", minutes = 1, rewardBells = 60, dropFragmentId = "fr_clover", updatedAt = now),
        FateEntity("ft_03", "喝一口水", "balloon", minutes = 1, rewardBells = 40, updatedAt = now),
        FateEntity("ft_04", "在日記寫一句話給 2028 年的自己", "pigeon", minutes = 2, rewardBells = 80, rewardTickets = 1, updatedAt = now),
        FateEntity("ft_05", "把手機亮度調暗一格，讓眼睛休息", "balloon", minutes = 1, rewardBells = 40, updatedAt = now),
        FateEntity("ft_06", "看窗外 30 秒，找一個綠色的東西", "balloon", minutes = 1, rewardBells = 50, dropFragmentId = "fr_feather", updatedAt = now),
        FateEntity("ft_07", "存 NT\$10 進飯店基金", "pigeon", minutes = 1, rewardBells = 80, dropFragmentId = "fr_hotel", updatedAt = now),
        FateEntity("ft_08", "閉眼 1 分鐘，想像 23°C 的冷氣吹在臉上", "balloon", minutes = 1, rewardBells = 60, updatedAt = now),
    )

    fun passLevels(now: String): List<PassLevelEntity> {
        fun b(lv: Int, n: Int) = PassLevelEntity("pl_%02d".format(lv), lv, RewardType.BELLS, n, updatedAt = now)
        fun t(lv: Int, n: Int) = PassLevelEntity("pl_%02d".format(lv), lv, RewardType.TICKETS, n, updatedAt = now)
        fun s(lv: Int, n: Int) = PassLevelEntity("pl_%02d".format(lv), lv, RewardType.SEALS, n, updatedAt = now)
        fun f(lv: Int, fid: String, n: Int) = PassLevelEntity("pl_%02d".format(lv), lv, RewardType.FRAGMENT, n, fragmentId = fid, updatedAt = now)
        fun r(lv: Int, text: String) = PassLevelEntity("pl_%02d".format(lv), lv, RewardType.REAL, text = text, updatedAt = now)
        fun ti(lv: Int, text: String, kind: String) = PassLevelEntity("pl_%02d".format(lv), lv, RewardType.TITLE, text = text, partKind = kind, updatedAt = now)
        return listOf(
            b(1, 100), f(2, "fr_feather", 1), r(3, "無糖紅茶一杯"), b(4, 150), t(5, 1),
            f(6, "fr_cocoa", 1), r(7, "無罪惡感純玩遊戲 1 小時"), b(8, 200), ti(9, "星夜的", "prefix"), s(10, 1),
            r(11, "冰淇淋奶茶（雪藏奶茶）加波霸"), f(12, "fr_hotel", 1), b(13, 250), t(14, 2), r(15, "熱壓吐司早餐"),
            f(16, "fr_cocoa", 2), ti(17, "島嶼守護者", "suffix"), b(18, 300), r(19, "巧克力冰砂"), s(20, 2),
            f(21, "fr_feather", 2), r(22, "小籠湯包一籠"), t(23, 3), f(24, "fr_hotel", 2), r(25, "一碗想吃的拉麵"),
            b(26, 500), ti(27, "四季流轉的", "prefix"), s(28, 3), r(29, "喜歡的角色週邊一個（NT\$300 內）"), f(30, "fr_hotel", 3),
        )
    }

    fun festivals(now: String): List<FestivalEntity> = listOf(
        FestivalEntity("spring", "芽萌顯化祭", "春天的新芽冒出來了，適合播種一個新的假設，也適合設計新物種。", "#9DFFB0", 10, now),
        FestivalEntity("summer", "沁涼避暑季", "天氣熱，就把任務切小一點。多喝水、多躲涼，做一點點就很好。", "#81F1F7", 15, now),
        FestivalEntity("autumn", "豐收創作祭", "秋天是收成的季節，把畫到一半的作品一件件完成。", "#C48D3F", 10, now),
        FestivalEntity("winter", "星夜溫眠祭", "日子變短了，就多睡一點、多暖一點，在星空下慢慢相信。", "#8B9DF2", 10, now),
    )

    fun bosses(now: String): List<BossEntity> = listOf(
        BossEntity(
            "bs_slime", "拖延史萊姆王", "slime", "#8FD66B",
            "軟綿綿、黏答答，會小聲說「等一下再做嘛～」。每一分鐘專注都會讓牠縮小一點，而且牠永遠不會長回來。",
            BossUnit.MINUTES, hpMax = 90, hp = 90, rewardBells = 500, rewardTickets = 2, rewardSeals = 1,
            dropFragmentId = "fr_feather", dropQty = 3, realReward = "巧克力一盒", updatedAt = now,
        ),
        BossEntity(
            "bs_heat", "悶熱混沌怪", "fog", "#F7B267",
            "一團黏在房間裡的熱空氣。專注 45 分鐘就能把牠吹散，獎勵是一杯冰涼的巧克力冰砂。",
            BossUnit.MINUTES, hpMax = 45, hp = 45, rewardBells = 400, rewardTickets = 1, rewardSeals = 1,
            dropFragmentId = "fr_cocoa", dropQty = 2, realReward = "巧克力冰砂一杯", updatedAt = now,
        ),
        BossEntity(
            "bs_maze", "雜亂迷宮怪", "maze", "#8B9DF2",
            "房間裡的雜物堆成的小迷宮。一次拆一面牆就好，拆完的牆不會再長回來。",
            BossUnit.STEPS, hpMax = 6, hp = 6,
            steps = listOf("把地上的衣服放進籃子", "清空桌面的一角", "丟掉 3 個垃圾", "擦一下繪圖桌", "把充電線捲好", "開窗通風 5 分鐘")
                .mapIndexed { i, t -> BossStep("bs_maze_s$i", t) },
            rewardBells = 450, rewardTickets = 2, rewardSeals = 1, dropFragmentId = "fr_clover", dropQty = 2, updatedAt = now,
        ),
    )

    fun skills(now: String): List<LifeSkillEntity> = listOf(
        LifeSkillEntity("sk_art", "繪藝鍛造", "brush", "#FDC0C7", desc = "線稿、上色、角色與物種設計。", perk = "升級時推進「畫技：線稿」", linkedOverrideId = "ro_art_line", keywords = listOf("畫", "線稿", "速寫", "OC", "上色", "設計", "完稿", "插圖"), sortOrder = 0, updatedAt = now),
        LifeSkillEntity("sk_manifest", "顯化秘法", "wand", "#0CC6B8", desc = "假設法則、SATS、現實覆寫。", perk = "升級時推進「抗 3D 雜訊值」", linkedOverrideId = "ro_sats_resist", keywords = listOf("SATS", "顯化", "假設", "肯定語", "覆寫", "許願"), sortOrder = 1, updatedAt = now),
        LifeSkillEntity("sk_shift", "幻境穿梭", "swirl", "#8B9DF2", desc = "Reality Shifting、Tulpamancy、念力訓練。", perk = "升級時推進「念力熟練度」", linkedOverrideId = "ro_tk", keywords = listOf("shift", "DR", "穿梭", "Tulpa", "念力", "Forcing", "Wonderland"), sortOrder = 2, updatedAt = now),
        LifeSkillEntity("sk_witch", "星辰巫術與塔羅", "cards", "#B39CE6", desc = "塔羅、月相儀式、水晶。", perk = "升級時推進「巫術能量筆記」", linkedOverrideId = "ro_witch_energy", keywords = listOf("塔羅", "月", "水晶", "巫術", "儀式", "占卜"), sortOrder = 3, updatedAt = now),
        LifeSkillEntity("sk_lang", "語言鍊金", "book", "#81F1F7", desc = "英文單字卡、閱讀、寫作。", perk = "升級時推進「英文程度進度」", linkedOverrideId = "ro_en_level", keywords = listOf("英文", "單字", "讀", "書", "閱讀"), sortOrder = 4, updatedAt = now),
        LifeSkillEntity("sk_heal", "療癒調理", "heart", "#9DFFB0", desc = "洗護保養、飲水、睡眠、環境整理。", perk = "升級時推進「膚質淨化」", linkedOverrideId = "ro_skin", keywords = listOf("洗", "保養", "護膚", "喝水", "睡", "漱口", "整理", "清潔"), sortOrder = 5, updatedAt = now),
        LifeSkillEntity("sk_caravan", "商隊金幣學", "wallet", "#C48D3F", desc = "接案、販售、記帳、社群經營。", perk = "升級時推進「設計與 OC 單價倍率」", linkedOverrideId = "ro_price_mult", keywords = listOf("委託", "接案", "記帳", "販售", "上架", "社群", "存"), sortOrder = 6, updatedAt = now),
        LifeSkillEntity("sk_beast", "守護獸飼育", "paw", "#F7B267", desc = "照顧兔子的日常與健康記錄。", perk = "升級時推進「毛孩安全分區」", linkedOverrideId = "ro_pet_zone", keywords = listOf("毛孩", "貓", "狗", "兔", "Momo", "Lingo", "飼料", "牧草", "驅蟲"), sortOrder = 7, updatedAt = now),
    )

    fun timers(now: String): List<TimerPresetEntity> = listOf(
        TimerPresetEntity("tm_starter", "ADHD 5 分鐘起步鐘", "starter", 5, 0, 1, "bolt", "#0CC6B8", sortOrder = 0, updatedAt = now),
        TimerPresetEntity("tm_pomo25", "番茄鐘 25／5", "pomodoro", 25, 5, 4, "timer", "#FDC0C7", sortOrder = 1, updatedAt = now),
        TimerPresetEntity("tm_pomo45", "番茄鐘 45／15", "pomodoro", 45, 15, 2, "timer", "#C48D3F", sortOrder = 2, updatedAt = now),
        TimerPresetEntity("tm_sats", "SATS 入睡冥想", "spirit", 15, 0, 1, "moon", "#8B9DF2", "sk_manifest", 3, now),
        TimerPresetEntity("tm_tk", "念力 Psi Wheel", "spirit", 10, 0, 1, "swirl", "#B39CE6", "sk_shift", 4, now),
        TimerPresetEntity("tm_forcing", "Tulpa Forcing", "spirit", 15, 0, 1, "heart", "#81F1F7", "sk_shift", 5, now),
        TimerPresetEntity("tm_care", "洗護保養", "life", 20, 0, 1, "drop", "#9DFFB0", "sk_heal", 6, now),
        TimerPresetEntity("tm_noodle", "泡麵 3 分鐘", "life", 3, 0, 1, "cup", "#F7B267", "", 7, now),
    )
}
