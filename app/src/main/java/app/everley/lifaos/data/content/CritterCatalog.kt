package app.everley.lifaos.data.content

import java.time.LocalDateTime

/** 島上能遇見的生物與貝殼。kind：fish／bug／shell；place：river／sea／""；months 與 hours 空白代表全年、全天。 */
data class CritterDef(
    val id: String, val name: String, val kind: String, val place: String = "", val rarity: Int = 1,
    val from: Int = 1, val to: Int = 12, val hourFrom: Int = 0, val hourTo: Int = 24, val fact: String = "",
) {
    val bells: Int get() = when (rarity) { 3 -> 60; 2 -> 30; else -> 15 }
    fun inMonth(m: Int): Boolean = if (from <= to) m in from..to else m >= from || m <= to
    fun inHour(h: Int): Boolean = if (hourFrom <= hourTo) h in hourFrom until hourTo else h >= hourFrom || h < hourTo
    fun whenText(): String = listOf(
        if (from == 1 && to == 12) "全年" else "$from～$to 月", if (hourFrom == 0 && hourTo == 24) "整天" else "$hourFrom:00～${if (hourTo == 24) 0 else hourTo}:00",
        when (place) { "river" -> "小河"; "sea" -> "海邊"; else -> if (kind == "shell") "沙灘" else "草地與花叢" },
    ).joinToString("・")
}

/** 小博物館的收藏（以台灣常見與特有的生物為主）。沒有會消失的東西：這個月錯過，明年同一個月還會來。 */
object CritterCatalog {
    val all: List<CritterDef> = listOf(
        CritterDef("f_minnow", "溪哥", "fish", "river", 1, fact = "台灣溪流裡最常見的小魚，雄魚到了繁殖季會換上很鮮豔的顏色。"),
        CritterDef("f_kuhua", "苦花", "fish", "river", 1, fact = "嘴巴像小鏟子，整天刮石頭上的藻類吃。"),
        CritterDef("f_salmon", "櫻花鉤吻鮭", "fish", "river", 3, fact = "只住在大甲溪上游的國寶魚，是冰河時期留下來的。看看就好，我們把牠放回去了。"),
        CritterDef("f_betta", "蓋斑鬥魚", "fish", "river", 2, 4, 11, fact = "雄魚會吐泡泡築巢，自己守著寶寶。"),
        CritterDef("f_tilapia", "吳郭魚", "fish", "river", 1, fact = "名字來自把牠帶回台灣的吳振輝、郭啟彰兩位先生。"),
        CritterDef("f_koi", "錦鯉", "fish", "river", 2, fact = "鯉魚沒有胃，所以要一直慢慢吃。少量多餐，很有道理。"),
        CritterDef("f_loach", "泥鰍", "fish", "river", 1, fact = "水裡氧氣不夠的時候，牠會用腸子呼吸。"),
        CritterDef("f_eel", "鱸鰻", "fish", "river", 3, 1, 12, 17, 6, "會一路游到深海產卵，寶寶再自己漂回溪流。"),
        CritterDef("f_catfish", "鯰魚", "fish", "river", 1, 1, 12, 16, 9, "鬍鬚上長著味蕾，摸黑也找得到晚餐。"),
        CritterDef("f_ayu", "香魚", "fish", "river", 2, 5, 11, fact = "吃石頭上的藻類長大，身上聞起來有淡淡的瓜果香。"),
        CritterDef("f_milk", "虱目魚", "fish", "sea", 1, fact = "沒有牙齒，靠吃藻類就能長得很好。"),
        CritterDef("f_flying", "飛魚", "fish", "sea", 2, 3, 7, fact = "能在海面上滑翔好幾十公尺，是蘭嶼達悟族很重要的魚。"),
        CritterDef("f_mahi", "鬼頭刀", "fish", "sea", 2, 4, 9, fact = "在水裡閃著金綠色的光，最喜歡追飛魚。"),
        CritterDef("f_tuna", "黑鮪魚", "fish", "sea", 3, 4, 6, fact = "能讓體溫比海水還高，所以游得又快又遠。"),
        CritterDef("f_marlin", "旗魚", "fish", "sea", 3, 9, 1, fact = "尖尖的長嘴是用來打亂魚群的。"),
        CritterDef("f_ribbon", "白帶魚", "fish", "sea", 1, 1, 12, 17, 6, "會頭上尾下、直直地站在水裡。"),
        CritterDef("f_mullet", "烏魚", "fish", "sea", 1, 11, 2, fact = "冬至前後會游到台灣海峽，非常準時。"),
        CritterDef("f_clown", "小丑魚", "fish", "sea", 2, fact = "出生時都是雄性，需要的時候會變成雌性。大海覺得這很正常。"),
        CritterDef("f_seahorse", "海馬", "fish", "sea", 2, fact = "由爸爸負責懷孕，把寶寶裝在肚子前的育兒袋裡。"),
        CritterDef("f_puffer", "河豚", "fish", "sea", 1, fact = "緊張的時候就把自己灌成一顆球。人類緊張時可以改成深呼吸。"),
        CritterDef("f_parrot", "鸚哥魚", "fish", "sea", 1, 1, 12, 6, 19, "啃珊瑚、排出白沙；有些種類睡前會吐一個黏液泡泡當睡袋。"),
        CritterDef("f_ray", "魟魚", "fish", "sea", 2, fact = "會把自己埋進沙裡，只露出眼睛。"),
        CritterDef("f_sunfish", "曼波魚", "fish", "sea", 3, 3, 9, 8, 18, "會側躺在海面曬太陽，把身體曬暖再去潛水。"),
        CritterDef("f_whale", "鯨鯊", "fish", "sea", 3, 5, 10, fact = "世界上最大的魚，台灣人叫牠豆腐鯊，主食是小小的浮游生物。"),

        CritterDef("b_white", "紋白蝶", "bug", rarity = 1, hourFrom = 7, hourTo = 18, fact = "一年四季都看得到，常在菜園上面慢慢飛。"),
        CritterDef("b_lime", "無尾鳳蝶", "bug", "", 1, 3, 11, 7, 18, "小時候住在柑橘樹上，最愛吃橘子葉。"),
        CritterDef("b_memnon", "大鳳蝶", "bug", "", 2, 3, 11, 7, 18, "同樣是雌蝶，翅膀可以有好幾種不同的樣子。"),
        CritterDef("b_crow", "紫斑蝶", "bug", "", 2, 11, 3, 8, 17, "冬天會成群飛到南部溫暖的山谷，擠在一起過冬。"),
        CritterDef("b_birdwing", "黃裳鳳蝶", "bug", "", 3, 3, 10, 8, 17, "後翅的金黃色在陽光下像彩繪玻璃。"),
        CritterDef("b_swallow", "寬尾鳳蝶", "bug", "", 3, 4, 8, 8, 17, "台灣特有的珍貴蝴蝶，寬寬的尾突裡有兩條翅脈。拍張照就好。"),
        CritterDef("b_bee", "蜜蜂", "bug", rarity = 1, hourFrom = 7, hourTo = 17, fact = "會用跳舞告訴同伴，哪個方向有花。"),
        CritterDef("b_lady", "七星瓢蟲", "bug", rarity = 1, hourFrom = 7, hourTo = 18, fact = "一天可以吃掉好幾十隻蚜蟲，是花園的好朋友。"),
        CritterDef("b_dragon", "蜻蜓", "bug", "", 1, 4, 11, 7, 18, "前後翅可以分開動，連倒著飛都會。"),
        CritterDef("b_damsel", "豆娘", "bug", "", 1, 3, 11, 7, 18, "長得像蜻蜓，但停下來的時候大多會把翅膀收好。"),
        CritterDef("b_mantis", "螳螂", "bug", "", 1, 4, 11, 6, 19, "頭可以大幅度地轉來轉去，誰在看牠都知道。"),
        CritterDef("b_stick", "竹節蟲", "bug", "", 2, 4, 11, fact = "小時候如果斷了一隻腳，下次脫皮會慢慢長回來。"),
        CritterDef("b_cicada", "蟬", "bug", "", 1, 5, 9, 5, 19, "在地底待好幾年，只為了好好唱一個夏天。"),
        CritterDef("b_longhorn", "星天牛", "bug", "", 2, 5, 8, 6, 20, "黑底白點像星空，觸角比身體還長。"),
        CritterDef("b_rhino", "獨角仙", "bug", "", 2, 5, 8, 18, 6, "夏天的晚上會聚在樹上喝樹汁，像開派對。"),
        CritterDef("b_stag", "鍬形蟲", "bug", "", 2, 5, 9, 18, 6, "大顎看起來很兇，主要是用來跟對手比力氣。"),
        CritterDef("b_longarm", "長臂金龜", "bug", "", 3, 6, 10, 18, 6, "台灣最大的甲蟲，雄蟲的前腳長得不可思議。是保育類，打完招呼就放回去。"),
        CritterDef("b_firefly", "螢火蟲", "bug", "", 2, 3, 10, 18, 5, "一閃一閃的光，是牠們之間的訊號。"),
        CritterDef("b_atlas", "皇蛾", "bug", "", 3, 5, 9, 18, 6, "翅膀打開比你的手掌還大；變成蛾之後就不再吃東西了。"),
        CritterDef("b_cricket", "蟋蟀", "bug", "", 1, 7, 11, 17, 7, "用翅膀唱歌，用前腳聽。"),
        CritterDef("b_moth", "尺蛾", "bug", rarity = 1, hourFrom = 17, hourTo = 7, fact = "白天貼在牆上假裝自己不存在。這招大家都用過。"),
        CritterDef("b_snail", "蝸牛", "bug", rarity = 1, fact = "嘴裡有上萬顆小到看不見的牙齒。慢，但是什麼都咬得動。"),

        CritterDef("s_cherry", "櫻花蛤", "shell", rarity = 1, fact = "薄薄的、粉紅色的，很像指甲油的顏色。"),
        CritterDef("s_urchin", "海膽殼", "shell", rarity = 1, fact = "刺掉光以後，剩下排得很整齊的小點點。"),
        CritterDef("s_star", "海星", "shell", rarity = 1, fact = "少了一隻腕足也沒關係，牠會慢慢長回來。"),
        CritterDef("s_conch", "鳳螺", "shell", rarity = 1, fact = "放在耳邊聽到的聲音，其實是周圍的聲音在裡面打轉。"),
        CritterDef("s_cowrie", "寶螺", "shell", rarity = 1, fact = "很久以前，世界上好多地方都拿它當錢用。"),
        CritterDef("s_scallop", "扇貝", "shell", rarity = 1, fact = "殼的邊緣有一整排小眼睛，最多可以有兩百顆。"),
        CritterDef("s_glass", "海玻璃", "shell", rarity = 2, fact = "原本是破掉的瓶子，被海慢慢磨到不會割手。"),
        CritterDef("s_coral", "珊瑚碎片", "shell", rarity = 1, fact = "珊瑚是動物，不是植物，也不是石頭。"),
        CritterDef("s_nautilus", "鸚鵡螺", "shell", rarity = 3, fact = "殼裡有一格一格的小房間，長大了就搬到下一間。"),
        CritterDef("s_bottle", "漂流瓶", "shell", rarity = 2, fact = "裡面有一張紙條，寫給剛好撿到的人。"),
    )
    private val byId = all.associateBy { it.id }
    fun get(id: String) = byId[id]
    fun of(kind: String) = all.filter { it.kind == kind }

    /** 現在出現得到的，稀有的比較少見。 */
    fun pick(kind: String, place: String, at: LocalDateTime, rnd: kotlin.random.Random): CritterDef {
        val pool = all.filter { it.kind == kind && (place.isEmpty() || it.place == place) && it.inMonth(at.monthValue) && it.inHour(at.hour) }
        val w = pool.map { when (it.rarity) { 3 -> 1; 2 -> 4; else -> 9 } }
        var r = rnd.nextInt(w.sum().coerceAtLeast(1))
        pool.forEachIndexed { i, c -> r -= w[i]; if (r < 0) return c }
        return pool.lastOrNull() ?: all.first { it.kind == kind }
    }

    /** 漂流瓶裡的紙條。 */
    val notes = listOf(
        "「你現在走的這條路，未來的你已經走完了。她說風景不錯。」", "「撿到這個瓶子的人，今天可以少做一件事。」", "「我把煩惱塞進瓶子，結果它浮起來了，沒有沉下去。」",
        "「如果不知道要往哪裡，就先往比較涼的地方。」", "「你不需要很有用，也可以被海喜歡。」", "「假設它已經是真的，然後去吃點東西。」", "「漂了三百天，一點都不趕。」",
        "「對岸也有人在想念你，只是沒寫名字。」", "「Everything you want is already on its way. 慢慢來，它認得路。」", "「替我摸一下離你最近的那隻動物。」",
    )
}
