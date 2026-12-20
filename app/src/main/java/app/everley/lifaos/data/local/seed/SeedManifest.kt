// File: app/src/main/java/app/everley/lifaos/data/local/seed/SeedManifest.kt
package app.everley.lifaos.data.local.seed

import app.everley.lifaos.data.local.entity.*

/** 現實覆寫面板 6 大分類與滑桿、肯定語資料夾。 */
internal object SeedManifest {

    fun domains(now: String): List<RealityDomainEntity> = listOf(
        RealityDomainEntity("d_look", "外貌重塑", "heart", "#FDC0C7", 0, now),
        RealityDomainEntity("d_wealth", "財富與接案", "wallet", "#C48D3F", 1, now),
        RealityDomainEntity("d_home", "理想居所與家庭", "home", "#56BA5A", 2, now),
        RealityDomainEntity("d_mind", "智商、學業與技能", "book", "#81F1F7", 3, now),
        RealityDomainEntity("d_love", "戀愛、人際與防護罩", "shield", "#8B9DF2", 4, now),
        RealityDomainEntity("d_super", "超自然天賦樹", "wand", "#B39CE6", 5, now),
    )

    private var order = 0

    private fun s(
        id: String, domain: String, label: String, unit: String, min: Double, max: Double, step: Double,
        baseline: Double, current: Double, target: Double, s3: String, s4: String, aff: String, now: String,
    ) = RealityOverrideEntity(
        id = id, domainId = domain, label = label, mode = OverrideMode.SLIDER, unit = unit, min = min, max = max, step = step,
        baseline = baseline, current = current, target = target, story3d = s3, story4d = s4, affirmation = aff,
        sortOrder = order++, updatedAt = now,
    )

    private fun pct(id: String, domain: String, label: String, base: Int, cur: Int, s3: String, s4: String, aff: String, now: String) =
        s(id, domain, label, "%", 0.0, 100.0, 1.0, base.toDouble(), cur.toDouble(), 100.0, s3, s4, aff, now)

    private fun choice(
        id: String, domain: String, label: String, options: List<String>, current: String, target: String,
        s3: String, s4: String, aff: String, now: String,
    ) = RealityOverrideEntity(
        id = id, domainId = domain, label = label, mode = OverrideMode.CHOICE, unit = "", options = options,
        choiceCurrent = current, choiceTarget = target, story3d = s3, story4d = s4, affirmation = aff,
        sortOrder = order++, updatedAt = now,
    )

    fun overrides(now: String): List<RealityOverrideEntity> {
        order = 0
        return listOf(
            // ── 外貌重塑 ──
            pct("ro_skin", "d_look", "膚質淨化與光滑度", 35, 62, "毛孔悶塞、摸起來粗粗的。", "皮膚像剛洗完澡一樣乾淨細緻，摸起來柔滑。", "我的皮膚每天都更清透，這就是我自然的樣子。", now),
            pct("ro_acne", "d_look", "粉刺痘痘清空", 30, 55, "下巴和額頭常常冒痘。", "臉上乾乾淨淨，偶爾冒一顆也很快消失。", "我的皮膚很會自我修復。", now),
            pct("ro_tone", "d_look", "膚色透亮", 40, 60, "看起來有點暗沉、沒睡飽。", "膚色透亮均勻，自帶好氣色。", "我天生就有好氣色。", now),
            pct("ro_teeth", "d_look", "牙齒整齊與嘴凸視覺改善", 30, 50, "笑的時候會想遮嘴。", "牙齒整齊，側臉線條柔和，笑起來很自在。", "我喜歡自己笑起來的樣子。", now),
            pct("ro_teeth_white", "d_look", "齒色亮白", 40, 60, "牙齒有點黃。", "牙齒乾淨亮白。", "我的笑容乾淨又明亮。", now),
            pct("ro_breath", "d_look", "口氣清新", 50, 70, "擔心口氣，不太敢靠近說話。", "口氣一直清新，說話很放鬆。", "我的氣息清新又自在。", now),
            pct("ro_nose", "d_look", "鼻翼與鼻樑立體感", 35, 50, "鼻翼比較寬。", "鼻樑和鼻翼線條立體精緻。", "我的五官比例剛剛好。", now),
            pct("ro_firm", "d_look", "臉部緊緻度", 45, 60, "下顎線不太明顯。", "臉部緊緻，下顎線清楚。", "我的輪廓清晰又柔和。", now),
            pct("ro_hair_root", "d_look", "髮根蓬鬆控油", 30, 50, "髮根容易扁塌出油。", "頭髮蓬鬆、清爽一整天。", "我的頭髮總是蓬鬆好看。", now),
            pct("ro_scalp", "d_look", "頭皮零屑零癢", 40, 60, "頭皮會癢、有屑。", "頭皮清爽舒服，完全不癢。", "我的頭皮健康又平靜。", now),
            pct("ro_pear", "d_look", "梨形身材比例", 40, 55, "下半身比例讓我不自在。", "身形比例協調，穿什麼都順眼。", "我的身體比例很好看。", now),
            s("ro_weight", "d_look", "目標體重", "kg", 30.0, 120.0, 0.5, 55.0, 55.0, 55.0,
                "第一次打開時，請自己把三個數字改成你想要的樣子。", "已經是想要的體態，身體輕盈、有力氣。", "我的身體正在變成我喜歡的樣子。", now),
            choice("ro_gender", "d_look", "今日心理性別光譜與形象", listOf("少年感", "中性酷感", "柔美精緻"), "中性酷感", "中性酷感",
                "要符合某一種固定的樣子。", "每一天都可以選擇今天的自己，每一種都是我。", "流動的我，每一面都真實又好看。", now),
            // ── 財富與接案 ──
            s("ro_savings", "d_wealth", "存款水位", "NT\$", 0.0, 300_000.0, 500.0, 1_000.0, 1_000.0, 100_000.0,
                "存款只有 NT\$1,000，會擔心意外。", "存款穩穩地長大，飯店基金和新家基金都很充足。", "錢喜歡我，而且一直留在我身邊。", now),
            s("ro_price_mult", "d_wealth", "設計與 OC 單價倍率", "×", 1.0, 5.0, 0.1, 1.0, 1.2, 3.0,
                "不太敢開價。", "作品值得的價格，客人也開心地付。", "我的作品值得被好好付費。", now),
            s("ro_orders", "d_wealth", "排單量", "件／月", 0.0, 30.0, 1.0, 1.0, 2.0, 8.0,
                "接案量不穩定。", "排單穩定，而且都是喜歡的委託。", "喜歡我畫風的客人一直找到我。", now),
            pct("ro_reach", "d_wealth", "社群觸及", 10, 25, "發文好像沒人看見。", "作品被對的人看見、收藏、分享。", "我的作品自然地被看見。", now),
            pct("ro_money_field", "d_wealth", "變現磁場", 20, 35, "覺得靠畫畫賺錢很難。", "畫畫自然地帶來穩定收入。", "做我喜歡的事，錢就會來。", now),
            // ── 理想居所與家庭 ──
            s("ro_ac", "d_home", "恆溫冷氣房", "°C", 18.0, 36.0, 0.5, 33.0, 30.0, 23.0,
                "房間悶熱，沒有冷氣。", "房間恆溫 23°C，涼爽安靜，睡得很好。", "我的房間一直涼爽舒適。", now),
            pct("ro_hotwater", "d_home", "大水壓穩定熱水浴室", 10, 25, "沒有熱水，水壓很小。", "熱水穩定、水壓很大，洗澡是享受。", "我每天都能洗一個舒服的熱水澡。", now),
            pct("ro_noleak", "d_home", "無漏水採光乾淨空間", 15, 30, "天花板漏水、牆壁有破洞。", "天花板乾燥、牆面完整，房間明亮乾淨。", "我住在乾淨明亮又安全的地方。", now),
            pct("ro_desk", "d_home", "專屬繪圖桌", 30, 45, "沒有固定的畫畫位置。", "有一張只屬於我的繪圖桌，燈光剛好。", "我有一個安心創作的角落。", now),
            pct("ro_pet_zone", "d_home", "約 20 隻毛孩安全分區", 30, 45, "毛孩擠在一起，清潔很吃力。", "貓、狗、兔各有乾淨安全的空間。", "我的毛孩們都住得安全又舒服。", now),
            s("ro_pet_budget", "d_home", "毛孩飼料預算", "NT\$／月", 0.0, 20_000.0, 500.0, 3_000.0, 4_000.0, 8_000.0,
                "飼料錢要很省。", "飼料、牧草、醫療預算都充足。", "照顧毛孩的錢一直都夠。", now),
            pct("ro_family_calm", "d_home", "爸爸與弟弟身心平穩", 40, 55, "擔心爸爸和弟弟太累。", "爸爸和弟弟身體健康、心情平穩。", "我的家人平安又輕鬆。", now),
            choice("ro_reunion", "d_home", "媽媽與阿姨平安歸來時間線", listOf("還在路上", "正在回家的路上", "2028 年底平安歸來，家裡重回寬裕自由"),
                "正在回家的路上", "2028 年底平安歸來，家裡重回寬裕自由",
                "暫時聯絡不上。", "2028 年底，媽媽和阿姨平安回家，家裡的經濟重回寬裕自由。", "我們一家人會在對的時間團聚。", now),
            // ── 智商、學業與技能 ──
            pct("ro_focus", "d_mind", "理解專注力", 35, 50, "很難開始，也很難專心。", "想做的時候就能進入狀態。", "我的專注力隨時都在。", now),
            pct("ro_en_level", "d_mind", "英文程度進度（劍橋 A1→C2）", 20, 30, "國中程度，看英文會緊張。", "可以輕鬆讀英文小說、看懂角色設定的英文留言。", "英文對我來說越來越自然。", now),
            s("ro_reading", "d_mind", "閱讀累積", "本", 0.0, 200.0, 1.0, 0.0, 1.0, 24.0,
                "很久沒有讀完一本書。", "書架上有一整排讀完的書。", "閱讀讓我每天都更豐富。", now),
            pct("ro_art_struct", "d_mind", "畫技：結構", 40, 55, "人體和透視會卡住。", "結構很穩，想畫什麼角度都可以。", "我的手知道怎麼畫。", now),
            pct("ro_art_line", "d_mind", "畫技：線稿", 50, 60, "線條會抖。", "線條乾淨俐落，一筆就到位。", "我的線條流暢又有自信。", now),
            pct("ro_art_color", "d_mind", "畫技：色彩", 45, 55, "配色常常卡住。", "配色和諧，一眼就有氛圍。", "顏色會主動來找我。", now),
            pct("ro_art_finish", "d_mind", "畫技：完稿率", 25, 40, "很多圖畫到一半。", "想完成的作品都順利完稿。", "我總是能把作品完成。", now),
            // ── 戀愛、人際與防護罩 ──
            pct("ro_resonance", "d_love", "同頻、尊重邊界的人際磁場", 30, 45, "怕被打擾，也怕被誤會。", "身邊都是同頻、尊重我邊界的人。", "我只吸引溫柔又尊重我的人。", now),
            pct("ro_filter", "d_love", "低社交電量過濾", 40, 60, "訊息一多就很累。", "需要安靜的時候，世界會自動安靜下來。", "我可以安心地充電。", now),
            pct("ro_accept", "d_love", "自我接納度", 35, 50, "常常覺得自己不夠好。", "接納每一個狀態的自己，包括低電量的那天。", "我本來就值得被愛，包括現在。", now),
            // ── 超自然天賦樹 ──
            s("ro_sats", "d_super", "假設法則 SATS 次數", "次", 0.0, 1000.0, 1.0, 0.0, 3.0, 365.0,
                "偶爾才想起來做。", "SATS 是每天睡前自然的習慣。", "每天晚上我都走進已實現的場景。", now),
            pct("ro_sats_resist", "d_super", "抗 3D 雜訊值", 30, 45, "看到 3D 就動搖。", "3D 只是舊的回音，我的假設很穩。", "我的假設比 3D 更真實。", now),
            pct("ro_tk", "d_super", "念力熟練度", 10, 20, "Psi Wheel 還沒有動靜。", "Psi Wheel 隨心轉動。", "我的意念和世界連在一起。", now),
            pct("ro_witch_energy", "d_super", "巫術能量筆記", 30, 40, "儀式常常忘記紀錄。", "每一次儀式都有溫柔的紀錄與回應。", "我的直覺越來越清楚。", now),
        )
    }

    fun affirmationFolders(now: String): List<AffirmationFolderEntity> = listOf(
        AffirmationFolderEntity("af_money", "財富", "wallet", "#C48D3F", true, 0, now),
        AffirmationFolderEntity("af_look", "外貌", "heart", "#FDC0C7", true, 1, now),
        AffirmationFolderEntity("af_home", "居所", "home", "#56BA5A", true, 2, now),
        AffirmationFolderEntity("af_family", "毛孩與家庭", "paw", "#F7B267", true, 3, now),
        AffirmationFolderEntity("af_skill", "畫技英文", "brush", "#81F1F7", true, 4, now),
        AffirmationFolderEntity("af_self", "自我接納", "sparkle", "#9DFFB0", true, 5, now),
        AffirmationFolderEntity("af_boundary", "人際邊界", "shield", "#8B9DF2", true, 6, now),
    )

    fun affirmations(now: String): List<AffirmationEntity> {
        val data = mapOf(
            "af_money" to listOf("錢喜歡我，也一直穩穩地流向我。", "我的存款每天都在長大，安全感很厚實。", "我的作品值得被好好付費。", "飯店基金正在悄悄裝滿。", "我很會留住錢。"),
            "af_look" to listOf("我的皮膚每天都更清透。", "我喜歡自己笑起來的樣子。", "我的頭髮蓬鬆清爽。", "我的身體正在變成我喜歡的樣子。", "今天的我，不管是哪一種樣子，都很好看。"),
            "af_home" to listOf("我的房間涼爽、乾淨又安靜。", "我每天都能洗一個舒服的熱水澡。", "我有一張只屬於我的繪圖桌。", "我住在明亮又安全的地方。", "我的家一直在變得更舒服。"),
            "af_family" to listOf("Momo 和 Lingo 都健康又開心。", "我的毛孩們都住得安全又舒服。", "爸爸和弟弟平安又輕鬆。", "我們一家人會在對的時間團聚。", "照顧毛孩的錢一直都夠。"),
            "af_skill" to listOf("我的線條流暢又有自信。", "我總是能把作品完成。", "英文對我來說越來越自然。", "我的作品被對的人看見。", "每畫一張，我就更厲害一點。"),
            "af_self" to listOf("我已經是被好好照顧的人了。", "低電量的我也值得被愛。", "慢慢來也是前進。", "我可以休息，休息不是偷懶。", "今天做到哪裡都算數。"),
            "af_boundary" to listOf("我可以說不，這是給自己的溫柔。", "我只吸引溫柔又尊重我的人。", "安靜是被允許的。", "我的邊界很清楚，也很安全。", "不回訊息的時間，是我在充電。"),
        )
        return data.flatMap { (folder, texts) ->
            texts.mapIndexed { i, t -> AffirmationEntity("${folder}_$i", folder, t, fav = i == 0, updatedAt = now) }
        }
    }
}
