// File: app/src/main/java/app/everley/lifaos/data/content/Fit.kt
package app.everley.lifaos.data.content

/** 依狀態調整分量和語氣的小規則：任務大小、肯定語、吃的、技能的下一步。都是純邏輯。 */
object Fit {
    /** 一件事的小份：今天電少的時候做這樣就算完成 */
    fun small(title: String, minutes: Int, firstStep: String?): String {
        if (!firstStep.isNullOrBlank()) return "只做「$firstStep」就算完成"
        STEPS.firstOrNull { (k, _) -> k.any { it in title } }?.let { return it.second }
        return if (minutes <= 3) "想到就算開始了" else "只做前 ${minOf(5, minutes / 3).coerceAtLeast(2)} 分鐘也算完成"
    }
    /** 有餘裕的那天可以多做一點 */
    fun big(title: String, minutes: Int): String = MORE.firstOrNull { (k, _) -> k.any { it in title } }?.second ?: if (minutes >= 40) "做完記得休息，不用再加" else "還有電的話，做到 ${minutes * 2} 分鐘就停"
    private val STEPS = listOf(
        listOf("洗澡") to "沖一下水，或用濕毛巾擦過就算完成", listOf("洗頭") to "用乾洗髮或只洗瀏海就算完成", listOf("刷牙") to "漱口也算完成", listOf("洗碗") to "只洗兩個，其他泡著就算完成", listOf("洗衣") to "把衣服丟進洗衣機就算完成", listOf("折衣", "摺衣", "收衣") to "只收明天要穿的就算完成",
        listOf("整理", "收拾", "打掃", "掃地") to "只清一個手掌大的地方就算完成", listOf("倒垃圾") to "把垃圾袋綁好放門口就算完成", listOf("畫", "作品", "草稿") to "打開檔案、畫一條線就算完成", listOf("寫", "日記") to "寫一句話就算完成", listOf("英文", "單字", "背") to "看三張單字卡就算完成", listOf("看書", "讀書", "閱讀") to "翻開、讀一段就算完成",
        listOf("運動", "散步", "走路", "伸展") to "站起來伸一下手臂就算完成", listOf("回信", "回訊", "聯絡", "打電話") to "先打好草稿，不用寄出去就算完成", listOf("煮", "做飯", "吃") to "吃一點現成的就算完成", listOf("冥想", "呼吸") to "跟著吸三口氣就算完成", listOf("買", "採買") to "把要買的寫下來就算完成", listOf("繳", "帳單") to "把帳單拍照放進記帳本就算完成", listOf("塔羅", "抽牌") to "抽一張，不解讀也算完成",
    )
    private val MORE = listOf(
        listOf("畫", "作品", "草稿") to "還有電的話，把線稿收完再停", listOf("英文", "單字") to "還有電的話，加一篇短文", listOf("整理", "收拾", "打掃") to "還有電的話，順手把旁邊那一格也收了", listOf("散步", "走路") to "還有電的話，換一條沒走過的路", listOf("看書", "讀書", "閱讀") to "還有電的話，讀完這一章，抄一句", listOf("洗碗") to "還有電的話，把流理台也擦一擦", listOf("寫", "日記") to "還有電的話，寫滿一頁",
    )

    // ───────── 肯定語 ─────────
    private val SOFT = listOf("休息", "慢", "累", "安全", "接住", "抱", "溫柔", "呼吸", "不用", "可以不", "照顧", "陪", "沒關係", "原諒", "活著", "夠了")
    private val STEADY = listOf("安靜", "穩", "家", "睡", "平靜", "一步", "現在", "地", "界線", "決定", "慢慢")
    private val BRIGHT = listOf("喜歡", "創作", "作品", "漂亮", "錢", "客戶", "旅行", "房子", "愛", "成功", "已經", "值得", "選擇")
    /** 1 是鬱期、2 平穩、3 輕躁、4 高張力。低的時候給接住的句子，高的時候給安靜的句子。 */
    fun affirm(text: String, mood: Int): Double = when (mood) {
        1 -> 1.0 + SOFT.count { it in text } * 1.6 - (if (text.length > 34) 0.3 else 0.0)
        3 -> 1.0 + STEADY.count { it in text } * 1.4 - (if ("錢" in text || "買" in text) 0.7 else 0.0)
        4 -> 1.0 + SOFT.count { it in text } * 1.2 + STEADY.count { it in text } * 1.2
        else -> 1.0 + BRIGHT.count { it in text } * 0.5
    }.coerceAtLeast(0.15)
    fun moodOf(name: String): Int = when { "鬱" in name -> 1; "躁" in name -> 3; "張力" in name -> 4; name.isBlank() -> 0; else -> 2 }

    // ───────── 吃什麼 ─────────
    private val HOT = listOf("湯", "鍋", "粥", "燉", "麵", "咖哩", "燴", "拉麵", "烏龍"); private val COOL = listOf("涼", "冰", "沙拉", "冷", "壽司", "三明治", "水果", "蕎麥")
    fun dish(name: String, feels: Double?, rain: Boolean): Double { if (feels == null) return 1.0; val h = HOT.any { it in name }; val c = COOL.any { it in name }; return when { feels <= 17 || rain -> if (h) 1.7 else if (c) 0.5 else 1.0; feels >= 30 -> if (c) 1.7 else if (h) 0.6 else 1.0; else -> 1.0 } }

    // ───────── 技能的下一個小練習 ─────────
    private val NEXT = mapOf(
        "sk_art" to listOf("art" to "挑一張舊圖，放大看一個角落", "kit/color" to "抽一組三色，畫五分鐘", "art" to "只畫一隻手，不用畫完"), "sk_lang" to listOf("vocab/today" to "走今天三站裡最短的那一站", "vocab/hear" to "聽寫一句", "vocab/use" to "用一個新的字寫一句"),
        "sk_witch" to listOf("tarot" to "抽一張今天的牌", "witch" to "做一個不用材料的小魔法", "witch/book" to "把上次的感覺寫進影子書"), "sk_heal" to listOf("escape" to "待在避難小島三分鐘", "sanctuary" to "寫一件今天還可以的事", "body" to "照顧身體的一小步"),
        "sk_home" to listOf("house" to "收一個手掌大的角落", "lists" to "丟掉一樣不用的東西"), "sk_beast" to listOf("pets" to "跟毛孩玩五分鐘", "pets" to "拍一張今天的牠"), "sk_shift" to listOf("tulpa/do" to "和霖蘅坐下來三分鐘", "shifting" to "讀一次你的劇本"), "sk_dream" to listOf("sats" to "睡前走一次流程", "lists" to "記下昨晚的夢"),
        "sk_write" to listOf("notes" to "寫一頁，不用有主題", "books" to "讀一段，抄一句"), "sk_body" to listOf("body" to "站起來伸展一分鐘", "outing" to "出門走一條短的路"), "sk_social" to listOf("people" to "慢慢回一封訊息", "tea" to "在茶話回一則留言"), "sk_caravan" to listOf("outing" to "挑一個近的地方，先列要帶的", "calendar" to "看一眼這週有什麼"), "sk_manifest" to listOf("override" to "讀一次今天那一格", "evidence" to "記一件已經成真的小事"), "sk_star" to listOf("affirm" to "聽三句肯定語", "goals" to "把大目標拆出一步"),
    )
    /** (去哪裡, 做什麼) */
    fun next(skillId: String, day: Long): Pair<String, String>? = NEXT[skillId]?.let { it[Math.floorMod(day.toInt(), it.size)] }

    /** 花園收成 → 巫術素材櫃裡的哪幾樣 */
    val HERB = mapOf("sd_mint" to listOf("mint"), "sd_lavender" to listOf("lavender", "petal"), "sd_daisy" to listOf("chamomile", "petal"), "sd_rose" to listOf("petal"), "sd_tulip" to listOf("petal"), "sd_shell" to listOf("shell"), "sd_clover" to listOf("pot"))
}
