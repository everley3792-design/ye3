// File: app/src/main/java/app/everley/lifaos/data/local/seed/SeedLife.kt
package app.everley.lifaos.data.local.seed

import app.everley.lifaos.data.local.entity.*
import java.time.LocalDate

/** 生活種子：三帳戶、委託木板、毛孩、日曆、單字卡、書單、自我照顧、稱號、集章里程碑。 */
internal object SeedLife {

    /** 預設資產 NT$1,000，依 50／30／20 放進三帳戶。 */
    fun accounts(now: String): List<AccountEntity> = listOf(
        AccountEntity("acc_survival", "毛孩與生存底線", "survival", 50, "#56BA5A", 500, 3_000, true, 0, now),
        AccountEntity("acc_hotel", "飯店與新家基金", "hotel", 30, "#8B9DF2", 300, 10_000, false, 1, now),
        AccountEntity("acc_fun", "快樂零用金", "fun", 20, "#FDC0C7", 200, 0, false, 2, now),
    )

    fun bounties(now: String, today: LocalDate): List<BountyEntity> = listOf(
        BountyEntity("gb_oc", "OC 角色設計（全身＋三視圖）", "賣貨便訂單", "commission", "賣貨便", 1200, 400, false, false,
            BountyStage.POSTED, today.plusDays(14).toString(), "acc_hotel", 300, 1, 2, note = "先收定金再開始畫。", updatedAt = now),
        BountyEntity("gb_adopt", "汐尾絨兔領養設計販售", "duidui 收款", "commission", "duidui", 800, 0, false, false,
            BountyStage.POSTED, today.plusDays(21).toString(), "acc_hotel", 250, 1, 1, note = "封閉物種，記得附上領養規範。", updatedAt = now),
        BountyEntity("gb_scene", "自發創作：赫堤爾界的雲隙場景圖", "自己", "creative", "", 0, 0, false, false,
            BountyStage.POSTED, "", "acc_hotel", 300, 2, 1, note = "不用接案也能蓋蠟印。", updatedAt = now),
    )

    fun pets(now: String): List<PetEntity> = listOf(
        PetEntity("pet_cats", "貓咪們", "cat", "", true, 8, "數量和名字都可以改。", "#F7B267", now),
        PetEntity("pet_dogs", "狗狗們", "dog", "", true, 5, "", "#C48D3F", now),
        PetEntity("pet_rabbits", "兔兔們", "rabbit", "", true, 7, "包含 Momo 和 Lingo。", "#FDC0C7", now),
        PetEntity("pet_momo", "Momo", "rabbit", "母兔", false, 1, "", "#FFFFFA", now),
        PetEntity("pet_lingo", "Lingo", "rabbit", "母兔", false, 1, "", "#E8D8C0", now),
    )

    fun calendar(now: String, today: LocalDate): List<CalendarEventEntity> = listOf(
        CalendarEventEntity("ev_rabbit_hay", "兔兔區換墊料＋補提摩西草", "pet", today.toString(), "18:00", 7, "pet_rabbits", true, "", "順便檢查牙齒與指甲", "#FDC0C7", now),
        CalendarEventEntity("ev_momo_lingo", "Momo 與 Lingo 剪指甲＋檢查牙齒", "pet", today.plusDays(3).toString(), "19:00", 30, "pet_momo", true, "", "", "#FDC0C7", now),
        CalendarEventEntity("ev_dog_heart", "狗狗心絲蟲預防藥", "pet", today.plusDays(1).toString(), "20:00", 30, "pet_dogs", true, "", "包在肉泥裡", "#C48D3F", now),
        CalendarEventEntity("ev_cat_deworm", "貓咪體內外驅蟲", "pet", today.plusDays(10).toString(), "20:00", 90, "pet_cats", true, "", "", "#F7B267", now),
        CalendarEventEntity("ev_litter", "貓砂清潔", "care", today.toString(), "10:00", 2, "pet_cats", true, "", "", "#F7B267", now),
        CalendarEventEntity("ev_food_restock", "飼料與牧草補貨檢查", "pet", today.plusDays(5).toString(), "", 14, "", true, "", "", "#56BA5A", now),
        CalendarEventEntity("ev_post", "社群發文", "social", today.plusDays(1).toString(), "21:00", 3, "", true, "", "一張小圖也可以", "#8B9DF2", now),
    )

    fun vocab(now: String, today: LocalDate): List<VocabCardEntity> = listOf(
        VocabCardEntity("vc_serene", "serene", "adj.", "寧靜的、安詳的", "calm, peaceful and untroubled",
            listOf("calm", "peaceful", "tranquil"), listOf("chaotic", "noisy"),
            listOf("The forest was serene after the rain.", "She gave me a serene smile.", "I want a serene room with soft light."),
            "想像雨後的森林，連空氣都靜下來：se-RENE → 「是 Rain（雨）過後的寧靜」。", 1, today.toString(), "seed", now, now),
        VocabCardEntity("vc_cozy", "cozy", "adj.", "溫暖舒適的", "giving a feeling of comfort, warmth and relaxation",
            listOf("snug", "comfortable", "homey"), listOf("cold", "uncomfortable"),
            listOf("My room feels cozy and cool.", "We had a cozy evening with hot cocoa.", "The library has a cozy reading corner."),
            "黑貓縮在毛毯裡「扣起來（co-zy）」，暖呼呼的。", 1, today.toString(), "seed", now, now),
        VocabCardEntity("vc_resilient", "resilient", "adj.", "有韌性的、能復原的", "able to recover quickly from difficulties",
            listOf("tough", "strong", "adaptable"), listOf("fragile", "weak"),
            listOf("Plants are resilient after a storm.", "She is more resilient than she thinks.", "Small habits make me resilient."),
            "像被踩過又彈回來的小草：re（再）＋ silient（彈）→ 再彈回來。", 1, today.toString(), "seed", now, now),
    )

    fun books(now: String): List<BookEntity> = listOf(
        BookEntity("bk_hp1", "哈利波特：神秘的魔法石", "J.K. 羅琳", "want", 0, "", now),
        BookEntity("bk_lotr1", "魔戒首部曲：魔戒現身", "J.R.R. 托爾金", "want", 0, "", now),
        BookEntity("bk_hobbit", "哈比人", "J.R.R. 托爾金", "want", 0, "", now),
        BookEntity("bk_pj1", "波西傑克森：神火之賊", "雷克．萊爾頓", "want", 0, "", now),
        BookEntity("bk_zh", "中文小說（自己挑一本）", "", "want", 0, "可以從最近想讀的開始。", now),
    )

    fun selfCare(now: String): List<SelfCareItemEntity> = listOf(
        SelfCareItemEntity("sc_1_wipe", 1, "用濕紙巾擦臉、脖子和腋下", 0, now),
        SelfCareItemEntity("sc_1_dry", 1, "乾洗髮抓一抓", 1, now),
        SelfCareItemEntity("sc_1_mouth", 1, "漱口水含 30 秒", 2, now),
        SelfCareItemEntity("sc_1_skin", 1, "局部護膚（臉＋手）", 3, now),
        SelfCareItemEntity("sc_1_shirt", 1, "換一件乾淨上衣", 4, now),
        SelfCareItemEntity("sc_2_shower", 2, "完整洗澡洗頭", 0, now),
        SelfCareItemEntity("sc_2_face", 2, "全臉保養", 1, now),
        SelfCareItemEntity("sc_2_teeth", 2, "刷牙＋牙線", 2, now),
        SelfCareItemEntity("sc_2_lotion", 2, "身體乳", 3, now),
        SelfCareItemEntity("sc_2_sheet", 2, "換枕頭套或床單", 4, now),
    )

    fun titles(now: String): List<TitlePartEntity> = listOf(
        TitlePartEntity("tp_pre_morning", "prefix", "晨光的", "sun", updatedAt = now),
        TitlePartEntity("tp_pre_forest", "prefix", "森林裡的", "leaf", updatedAt = now),
        TitlePartEntity("tp_pre_blackcat", "prefix", "黑貓陪伴的", "paw", updatedAt = now),
        TitlePartEntity("tp_pre_slow", "prefix", "慢慢來的", "leaf", updatedAt = now),
        TitlePartEntity("tp_pre_library", "prefix", "雨後圖書館的", "book", updatedAt = now),
        TitlePartEntity("tp_pre_starnight", "prefix", "星夜的", "moon", true, "季節通行證 Lv.9", now),
        TitlePartEntity("tp_pre_seasons", "prefix", "四季流轉的", "leaf", true, "季節通行證 Lv.27", now),
        TitlePartEntity("tp_suf_manifest", "suffix", "顯化師", "wand", updatedAt = now),
        TitlePartEntity("tp_suf_artist", "suffix", "繪師", "brush", updatedAt = now),
        TitlePartEntity("tp_suf_islander", "suffix", "島主", "home", updatedAt = now),
        TitlePartEntity("tp_suf_tarot", "suffix", "塔羅讀者", "cards", updatedAt = now),
        TitlePartEntity("tp_suf_traveler", "suffix", "幻境旅人", "swirl", updatedAt = now),
        TitlePartEntity("tp_suf_keeper", "suffix", "毛孩守護者", "paw", updatedAt = now),
        TitlePartEntity("tp_suf_guardian", "suffix", "島嶼守護者", "shield", true, "季節通行證 Lv.17", now),
        TitlePartEntity("tp_job_designer", "subjob", "角色設計師", "brush", updatedAt = now),
        TitlePartEntity("tp_job_reader", "subjob", "塔羅占卜師", "cards", updatedAt = now),
        TitlePartEntity("tp_job_linguist", "subjob", "語言鍊金師", "book", updatedAt = now),
        TitlePartEntity("tp_job_beast", "subjob", "守護獸飼育員", "paw", updatedAt = now),
    )

    fun milestones(now: String): List<StampMilestoneEntity> = listOf(
        StampMilestoneEntity("lm_3", 3, RewardType.BELLS, 200, "", false, now),
        StampMilestoneEntity("lm_7", 7, RewardType.TICKETS, 2, "", false, now),
        StampMilestoneEntity("lm_14", 14, RewardType.REAL, 0, "巧克力冰砂一杯", false, now),
        StampMilestoneEntity("lm_30", 30, RewardType.SEALS, 2, "", false, now),
        StampMilestoneEntity("lm_60", 60, RewardType.REAL, 0, "一碗想吃的拉麵", false, now),
        StampMilestoneEntity("lm_100", 100, RewardType.SEALS, 5, "", false, now),
        StampMilestoneEntity("lm_365", 365, RewardType.REAL, 0, "喜歡的角色週邊一個", false, now),
    )
}
