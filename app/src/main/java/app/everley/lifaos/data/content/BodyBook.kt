// File: app/src/main/java/app/everley/lifaos/data/content/BodyBook.kt
package app.everley.lifaos.data.content

import kotlin.math.roundToInt

/** 身體小站的內容：不用浴室的清潔、溫水步驟、三條路線、熱天、動一動。全部都可以只做最懶的那一版。 */
object BodyBook {
    data class Clean(val id: String, val name: String, val icon: String, val colorHex: String, val steps: List<String>, val lazy: String, val warn: String = "")

    val cleans = listOf(
        Clean("towel", "濕毛巾擦澡", "bubble", "#8CD3E6", listOf("毛巾沾溫水擰乾，先擦臉和脖子", "換一面，擦腋下、背後、手和腳", "最後擦私密處，毛巾直接丟進洗衣籃"), "只擦臉和腋下"),
        Clean("dry", "乾洗髮", "wind", "#D9C6F2", listOf("離頭皮大約 20 公分，分區噴在髮根", "等 2 分鐘，讓它把油吸走", "用手指抓鬆，再梳開"), "只噴瀏海和頭頂", "噴霧不要靠近火源，毛孩先到別的房間。"),
        Clean("face", "只洗臉", "drop", "#CFE8F5", listOf("臉打濕，洗面乳搓出泡再上臉", "停 20 秒，用水沖乾淨", "趁臉還有一點濕，擦一層保濕"), "濕紙巾擦一遍，再擦乳液"),
        Clean("feet", "只洗腳", "soap", "#CDEBE4", listOf("臉盆裝溫水，泡 3 分鐘", "腳趾中間也洗一下", "擦乾，腳趾中間要最乾"), "濕毛巾擦腳底和腳趾中間"),
        Clean("clothes", "只換衣服", "shirt", "#FBD3DE", listOf("換內褲和襪子", "換一件乾淨的上衣", "換下來的直接進籃子，不用摺"), "只換內褲"),
    )

    val waterSteps = listOf(
        "東西先放好" to "大盆子、勺子、毛巾、乾淨衣服，全部放在伸手拿得到的地方。毛孩先請出去。",
        "先放冷水" to "盆子裡先裝冷水。順序很重要：先冷後熱，才不會燙到。",
        "再加熱水" to "把熱水慢慢倒進冷水裡，一邊倒一邊攪。水壺用完就放回桌上，不要拿著洗。",
        "試溫度" to "用手肘內側碰一下，溫溫的就好，大約 38 到 40 度。覺得燙就再加冷水。",
        "開始洗" to "先洗頭，再洗身體，最後沖腳。水不夠的時候，頭和腋下優先。",
        "收尾" to "擦乾、穿好衣服、喝幾口水。地板是濕的，走慢一點。",
    )

    /** 要幾公升、冷水幾度 → 冷水和滾水各多少（目標 39 度，熱水當成 95 度）。 */
    fun mix(total: Int, cold: Int, target: Int = 39, hot: Int = 95): Pair<Double, Double> {
        val h = total.toDouble() * (target - cold) / (hot - cold)
        return ((total - h) * 10).roundToInt() / 10.0 to (h * 10).roundToInt() / 10.0
    }

    data class Route(val id: String, val name: String, val icon: String, val colorHex: String, val steps: List<String>, val lazy: String, val note: String)
    val routes = listOf(
        Route("scalp", "頭皮", "sparkle", "#D9C6F2", listOf("洗之前先把頭髮梳開", "洗髮精搓在頭皮，用指腹按 1 分鐘", "吹乾髮根再睡"), "只洗頭皮，髮尾不用管", "很癢、很多屑或發紅，超過兩個星期都沒好，可以掛皮膚科。"),
        Route("skin", "皮膚", "drop", "#CFE8F5", listOf("臉和小腿擦一層保濕，那裡最乾", "白天要出門就擦防曬", "嘴唇和手也一點點"), "只擦保濕，一種就好", "新的產品先擦在手臂內側一天，沒有發紅再上臉。"),
        Route("teeth", "牙齒", "tooth", "#F4F9F9", listOf("刷兩分鐘，牙齦邊緣也刷到", "牙線一次，從一顆開始也行", "吐掉泡沫就好，不用漱很多次"), "不沾牙膏乾刷 1 分鐘", "健保洗牙一般是每半年一次；懷孕、糖尿病、口乾症等情況是每三個月一次。付的是掛號費和部分負擔。"),
    )

    data class Move(val id: String, val name: String, val icon: String, val how: String)
    val moves = listOf(
        Move("queue", "等配對的時候伸展", "gamepad", "手往上伸，數到十。配對到了就停。"), Move("walk", "寶可夢散步", "paw", "走到下一個補給站就算完成。"), Move("song", "跟著一首歌動", "sound", "動到副歌也可以，不用整首。"),
        Move("legs", "躺著把腳抬到牆上", "bed", "躺三分鐘，什麼都不用想。"), Move("shake", "甩手甩腳", "wind", "甩二十下，像剛洗完手。"), Move("stretch", "伸懶腰十下", "cat", "向貓學的，牠們很專業。"),
        Move("floor", "擦一小塊地板", "broom", "一塊磁磚大就好。"), Move("chair", "坐著轉一轉", "sofa", "肩膀往後轉五圈，脖子左右各看一次。"), Move("dog", "陪狗走到巷口", "paw", "狗決定速度。"), Move("dance", "霖蘅的祭祀舞第一式", "fan", "手慢慢抬起來，再慢慢放下。她說這樣就對了。"),
    )
    val feelings = listOf("舒服" to "smile", "好玩" to "star", "還好" to "leaf", "有點累" to "sleep")

    val heat = listOf(
        "喝幾口水，不用等到口渴" to "drop", "把冰的東西放在手邊" to "popsicle", "濕毛巾放在脖子後面" to "bubble", "窗簾拉起來，擋住直射的太陽" to "window",
        "換到家裡最涼的地方待著" to "wind", "去有冷氣的地方坐一下：便利商店、圖書館" to "home", "毛孩的水換成涼的，多放一碗" to "paw",
    )
    val heatLying = listOf("躺著背 3 張單字卡", "躺著看一章書", "躺著聽完一首歌", "躺著回一則訊息", "躺著想一句今天的 OC", "躺著把手機裡 5 張截圖刪掉", "躺著跟霖蘅說一句話", "躺著選明天要穿的衣服")
    const val heatWarn = "頭暈、想吐、講話怪怪的、身體很熱卻不流汗：先到涼的地方，鬆開衣服，用水擦身體加搧風。人不清醒、一直吐或體溫降不下來，打 119。"

    val mirrorAsk = listOf(
        "今天頭髮的顏色看起來是……", "手現在的溫度是……", "這雙腳今天走到了……", "哪一個角度最像你畫的角色？", "眼睛裡面有什麼顏色？", "今天穿的衣服摸起來……", "肩膀現在的高度是……",
        "如果幫鏡子裡的人取一個今天的綽號……", "霖蘅會先注意到哪裡？", "今天的聲音聽起來像……", "指甲現在的樣子……", "哪一件事是這個身體今天幫你做的？",
    )
}

/** 衣櫃的分類。 */
object ClosetBook {
    val types = listOf("上衣", "下身", "連身", "外套", "鞋子", "配件")
    val vibes = listOf("女孩", "男孩", "中性", "精靈", "慵懶", "帥", "可愛", "工作", "睡衣")
    val warm = listOf("熱", "剛好", "涼", "冷")
    val icons = mapOf("上衣" to "shirt", "下身" to "shirt", "連身" to "lotus", "外套" to "wind", "鞋子" to "paw", "配件" to "gem")
}

/** 住處：五分鐘角落、新家條件。 */
object HouseBook {
    val corners = listOf(
        "床邊那一小塊" to "bed", "桌面的左上角" to "desk", "洗手台" to "drop", "門口的鞋子" to "door", "一個抽屜" to "box", "冰箱的一層" to "snow", "包包裡面" to "bag", "手機桌面第一頁" to "phone",
        "毛孩的碗旁邊" to "bowl", "窗台" to "window", "一堆充電線" to "bolt", "垃圾桶" to "trash", "畫具的那一區" to "palette", "一件掛在椅子上的衣服" to "shirt",
    )
    val must = listOf("有熱水", "有冷氣或能裝冷氣", "可以養毛孩", "門鎖是好的", "窗戶關得緊", "不漏水", "手機收得到訊號")
    val nice = listOf("有浴缸", "有陽台", "離便利商店近", "有大窗戶", "隔音好", "有書桌的位置", "垃圾有地方放", "樓下很安靜")
    val duoAsk = listOf("一起把一袋垃圾拿下去", "一起洗碗，一個洗一個擦", "一起摺衣服，邊看影片", "一起整理冰箱", "一起去買一樣東西", "一起幫兔兔換墊料", "一起掃客廳", "一起打一場遊戲")
    val duoReward = listOf("一起吃泡麵加蛋", "一起喝一杯手搖", "一起看一集動畫", "各選一首歌輪流放", "一起玩三十分鐘遊戲", "叫一份鹹酥雞分著吃")
}

/** 人際：慢慢回的開頭、退一步的句子。 */
object PeopleBook {
    val openers = listOf(
        "慢慢回你，看到的時候沒力氣打字。", "抱歉隔了很久，我有看到，一直記著。", "今天終於有電了，來回你。", "先回一句：我看到了，謝謝你跟我說。", "你說的那件事，我想了幾天才想好怎麼回。",
        "我還在，只是最近話比較少。", "先丟一個貼圖，字晚點補。", "這則我讀了三次，現在回你。",
    )
    data class Away(val when_: String, val soft: String, val short: String, val firm: String)
    val away = listOf(
        Away("想消失一陣子", "我最近沒什麼電，會安靜一陣子。跟你沒有關係，我充好電就回來。", "最近沒電，過陣子回你。", "我接下來兩週會很少看訊息，急事請直接打電話。"),
        Away("不想出門了", "今天狀況不太好，想改天再約。我還是很想見你。", "今天先不去了，改天約。", "我今天沒辦法到，請不用等我。"),
        Away("不想講電話", "我現在不方便講電話，打字可以嗎？我會看。", "先打字好嗎？", "我不接電話，有事請傳文字。"),
        Away("被問很私人的事", "這個我還在想，想好了再跟你說。", "還沒想好，先不聊這個。", "這件事我不想談，請不要再問。"),
        Away("對方情緒很滿", "我有在聽，可是我現在接不住這麼多。我們明天再說好嗎？", "我需要先休息，明天聊。", "我現在幫不上忙，你可以先打 1925，二十四小時都有人接。"),
        Away("借錢或幫忙", "我這陣子自己也很緊，這次幫不了你。", "這次沒辦法，抱歉。", "我不借錢，這是我固定的原則。"),
        Away("訊息太多", "群組訊息我先關通知，有指定找我的事再標我。", "我關通知，急事標我。", "我會退出這個群組，之後請私訊我。"),
        Away("需要有人陪", "我今天不太好，你可以陪我講十分鐘的話嗎？不用給建議。", "可以陪我一下嗎？", "我現在一個人不安全，請你打給我，或過來找我。"),
    )
}

/** 小魔法配方：用家裡有的東西就能做。 */
object SpellBook {
    data class Spell(val id: String, val name: String, val icon: String, val need: String, val steps: List<String>, val say: String, val warn: String = "")
    private const val FIRE = "點火的時候人不要離開，睡前確認熄掉，毛孩先關在門外。"
    val all = listOf(
        Spell("water", "月光水", "moon", "一杯水、窗台", listOf("把水放在窗邊過一個晚上", "早上拿來澆植物或擦桌子"), "昨天的已經放下了。", "放了一夜的水拿來澆花，不要喝。"),
        Spell("salt", "鹽的門檻", "door", "一小撮鹽、小碟子", listOf("把鹽放在小碟子裡", "放在門邊高一點的地方，一週後丟掉"), "不好的先留在門外。", "鹽對貓狗兔都不好，放在牠們碰不到的高度。"),
        Spell("name", "寫名字", "edit", "紙、筆", listOf("寫下你想被叫的名字", "摺成小方塊，放進手機殼後面"), "我是這個人，已經是了。"),
        Spell("bay", "月桂葉許願", "leaf", "一片月桂葉、筆", listOf("在葉子上寫一個詞", "夾進常看的書裡，忘記它"), "它知道路。", "想用燒的話，用金屬盤子在通風處燒。$FIRE"),
        Spell("tea", "攪拌的方向", "teacup", "一杯茶、湯匙", listOf("順時針攪三圈：想要的進來", "逆時針攪三圈：不要的離開"), "喝下去就是真的了。"),
        Spell("mirror", "擦鏡子", "mirror", "一塊布", listOf("把鏡子擦亮一小塊", "對著那一塊眨一次眼睛"), "看見你了。"),
        Spell("coin", "口袋裡的硬幣", "bells", "一枚十元硬幣", listOf("把硬幣握熱", "放進平常不會用的口袋"), "錢認得回來的路。"),
        Spell("thread", "打三個結", "tag", "一條線", listOf("第一個結：說你要的東西", "第二個結：說它已經在路上", "第三個結：不說話，把線收好"), "一、二、好了。", "線收進盒子裡，貓很愛吃線，吞下去很危險。"),
        Spell("candle", "一分鐘的火", "flame", "小蠟燭、盤子", listOf("點起來，看著火一分鐘", "想一個畫面，吹熄"), "煙帶去，結果帶回來。", FIRE),
        Spell("orange", "橘子皮的太陽", "sun", "橘子皮", listOf("把橘子皮剝成一整條", "掛在通風的地方晾乾"), "房間裡有太陽了。", "乾了發霉就丟掉。精油濃度高的東西離毛孩遠一點。"),
        Spell("wash", "洗手的魔法", "soap", "肥皂、水", listOf("洗手的時候想著今天黏在身上的事", "看著泡泡流走"), "流走了。"),
        Spell("crystal", "口袋石頭", "gem", "一顆水晶或喜歡的石頭", listOf("早上放進口袋，摸到就想起一句話", "晚上拿出來，放回原位"), "今天辛苦你了。", "有些礦石遇水會壞或掉粉，擦一擦就好。"),
        Spell("bell", "搖一搖", "bell", "鈴鐺或鑰匙", listOf("在房間四個角各搖一下", "最後在床邊搖一下"), "醒來，歸位。"),
        Spell("letter", "寄給明天", "mail", "便條紙", listOf("寫一句話給明天的自己", "貼在牙刷旁邊"), "明天的我收得到。"),
        Spell("window", "開窗換氣", "window", "一扇窗", listOf("打開窗戶三分鐘", "關上的時候說一句謝謝"), "舊的空氣請慢走。"),
        Spell("bread", "一口食物的感謝", "bowl", "正在吃的東西", listOf("第一口先不看手機", "想一下它從哪裡來"), "我收到了。"),
    )
}

/** 二十四節氣：太陽走到哪裡，配一顆水晶和一杯茶。 */
object SolarTerms {
    data class Term(val name: String, val line: String, val crystal: String, val tea: String)
    /** 從春分（0 度）開始，每 15 度一個 */
    val all = listOf(
        Term("春分", "白天和晚上一樣長。", "綠東陵", "四季春"), Term("清明", "雨細細的，風箏剛好。", "白水晶", "文山包種"), Term("穀雨", "雨落在田裡，也落在花盆裡。", "橄欖石", "薄荷茶"),
        Term("立夏", "夏天敲門了。", "黃水晶", "金萱"), Term("小滿", "剛好，還沒有太滿。", "太陽石", "冬瓜茶"), Term("芒種", "很忙的日子，先喝水。", "東菱玉", "麥茶"),
        Term("夏至", "一年裡白天最長的一天。", "琥珀", "洛神花茶"), Term("小暑", "熱開始有重量。", "海藍寶", "冰的四季春"), Term("大暑", "什麼都不做也是一種智慧。", "月光石", "冰麥茶"),
        Term("立秋", "名字是秋天，天氣還是夏天。", "紅瑪瑙", "東方美人"), Term("處暑", "熱慢慢收行李。", "虎眼石", "煎茶"), Term("白露", "早上的草會濕。", "珍珠", "白毫銀針"),
        Term("秋分", "又一樣長了，這次換晚上慢慢變多。", "煙晶", "桂花烏龍"), Term("寒露", "手要放進口袋了。", "石榴石", "凍頂烏龍"), Term("霜降", "柿子變甜。", "赤鐵礦", "焙茶"),
        Term("立冬", "吃一點熱的。", "黑曜石", "木柵鐵觀音"), Term("小雪", "山上可能會，這裡不會。", "拉長石", "紅玉"), Term("大雪", "棉被是今天的主角。", "月光石", "普洱"),
        Term("冬至", "最長的一個晚上，過了就慢慢變亮。湯圓有兩種顏色。", "紫水晶", "蜜香紅茶"), Term("小寒", "冷得很認真。", "粉晶", "玄米茶"), Term("大寒", "最冷的日子到了，也快要過完。", "紅碧玉", "高山烏龍"),
        Term("立春", "春天先在日曆上出現。", "綠幽靈", "抹茶"), Term("雨水", "傘放在門口。", "天河石", "茉莉綠茶"), Term("驚蟄", "睡著的東西都醒了，你可以晚一點。", "血石", "薄荷綠茶"),
    )

    /** 太陽視黃經（度），誤差大約 0.01 度，算日期夠用。 */
    private fun sunLon(jd: Double): Double {
        val t = (jd - 2451545.0) / 36525.0
        val l0 = 280.46646 + 36000.76983 * t + 0.0003032 * t * t
        val m = Math.toRadians(357.52911 + 35999.05029 * t - 0.0001537 * t * t)
        val c = (1.914602 - 0.004817 * t) * Math.sin(m) + (0.019993 - 0.000101 * t) * Math.sin(2 * m) + 0.000289 * Math.sin(3 * m)
        val om = Math.toRadians(125.04 - 1934.136 * t)
        return ((l0 + c - 0.00569 - 0.00478 * Math.sin(om)) % 360 + 360) % 360
    }

    /** 台灣時間某一天的零點是第幾格（0＝春分）。 */
    private fun slot(d: java.time.LocalDate): Int = (sunLon(d.toEpochDay() + 2440587.5 - 8.0 / 24.0) / 15.0).toInt() % 24

    /** 今天是不是節氣；是的話回傳它。 */
    fun on(d: java.time.LocalDate): Term? { val a = slot(d); val b = slot(d.plusDays(1)); return if (a != b) all[b] else null }

    /** 下一個節氣（不含今天）和日期。 */
    fun next(d: java.time.LocalDate): Pair<java.time.LocalDate, Term> { var x = d.plusDays(1); while (true) { on(x)?.let { return x to it }; x = x.plusDays(1) } }
}
