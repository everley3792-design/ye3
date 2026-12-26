// File: app/src/main/java/app/everley/lifaos/data/content/PriceBook.kt
package app.everley.lifaos.data.content

/**
 * 台中的價錢。checked 有日期的是真的去查過的；空白的是估的，畫面會老實寫「估的」。
 * 你在商品上改過的價錢永遠優先，這裡只拿來參考。
 */
data class Price(val words: String, val low: Int, val high: Int, val usual: Int, val where: String, val checked: String = "", val source: String = "", val art: String = "gift", val aisle: Aisle = Aisle.SNACK)

/** 商城的八條走道 */
enum class Aisle(val label: String, val icon: String, val colorHex: String, val sign: String) {
    FREE("不用錢的", "leaf", "#77C35B", "時間、安靜和窗邊的位子"),
    SNACK("百元小確幸", "cup", "#F49AB5", "飲料、點心、便利商店"),
    MEAL("好好吃飯", "noodle", "#F2A07E", "一頓熱的、有座位的"),
    CREATE("畫具與書", "brush", "#8B9DF2", "筆、紙、書和素材"),
    LOVE("收藏與可愛", "gem", "#B39CE6", "水晶、扭蛋、週邊、布偶"),
    HOME("房間與毛孩", "paw", "#C98F4E", "讓家裡更像家的東西"),
    OUT("出門走走", "train", "#6FA3E8", "電影、散步、小旅行"),
    BIG("大願望", "hotel", "#A58BE8", "慢慢存，會到的"),
}

object PriceBook {
    private const val D = "2026-12-26"
    val all: List<Price> = listOf(
        // ── 名字比較細的先比對 ──
        Price("飯糰加", 70, 120, 95, "超商飯糰配熱湯", art = "onigiri"), Price("韓式炸雞", 200, 400, 280, "一人份", art = "chicken", aisle = Aisle.MEAL),
        Price("超市生魚片|生魚片一盒", 120, 280, 180, "超市傍晚常有折扣", art = "sashimi", aisle = Aisle.MEAL), Price("印成貼紙", 150, 500, 250, "少量印刷", art = "sticker", aisle = Aisle.CREATE),
        // ── 查過的 ──
        Price("珍珠|珍奶|奶茶|拿鐵茶|冰淇淋紅茶", 40, 60, 55, "手搖飲中杯到大杯", D, "50嵐中區 40／55 元；年底多家又漲 5 到 10 元", "milktea"),
        Price("紅茶|綠茶|無糖茶|青茶|茶飲", 30, 40, 35, "手搖純茶", D, "50嵐中區 30／35 元", "tea"),
        Price("美式|咖啡(?!廳)", 35, 80, 45, "便利商店中杯到大杯", D, "7-ELEVEN 35／45 元", "coffee"),
        Price("拿鐵", 45, 70, 55, "便利商店", D, "7-ELEVEN 45／55／70 元", "coffee"),
        Price("雞塊|麥當勞", 48, 109, 68, "麥當勞 6 塊", D, "6 塊 68 元、10 塊 109 元", "chicken"),
        Price("冰炫風|冰淇淋|霜淇淋", 18, 59, 49, "蛋捲冰淇淋、超商霜淇淋、冰炫風", D, "18／49／59 元", "icecream"),
        Price("飯糰", 25, 55, 39, "便利商店", D, "7-ELEVEN 25 到 55 元", "onigiri"),
        Price("布丁|甜點|豆花", 18, 135, 50, "便利商店甜點", D, "布丁 18 到 55 元，生乳包 135 元", "pudding"),
        Price("三明治|吐司|蛋餅", 29, 80, 50, "超商與早餐店", D, "超商三明治 29 到 69 元、蛋餅約 40 元起", "toast"),
        Price("拉麵", 150, 440, 240, "台中市區", D, "多數 160 到 290 元，一蘭 310 元起", "ramen", Aisle.MEAL),
        Price("小火鍋|火鍋", 249, 389, 299, "個人鍋", D, "石二鍋 269 到 389 元", "hotpot", Aisle.MEAL),
        Price("迴轉壽司|壽司", 50, 500, 400, "一盤 50 元起，一餐抓 400", D, "壽司郎每盤 50 到 160 元", "sushi", Aisle.MEAL),
        Price("便當|定食飯|排骨飯", 95, 150, 110, "池上便當類", D, "95 到 150 元，各店不同", "bento", Aisle.MEAL),
        Price("滷肉飯", 39, 70, 45, "小碗", D, "小碗 39 元起", "rice", Aisle.MEAL),
        Price("牛肉麵", 160, 220, 180, "一般店家", D, "160 到 200 元上下", "ramen", Aisle.MEAL),
        Price("湯包|小籠包", 100, 290, 145, "鼎泰豐一顆 29 元，一般店一籠約 100", D, "鼎泰豐 6/22 起每顆 29 元，五顆 145", "dumpling", Aisle.MEAL),
        Price("披薩|比薩", 185, 485, 230, "連鎖小披薩", D, "達美樂小披薩優惠價 185 到 230 元", "pizza", Aisle.MEAL),
        Price("雞排|炸雞", 90, 260, 100, "雞排一片", D, "雞排接近 100 元；韓式炸雞一份是估的", "chicken"),
        Price("看電影|電影院|電影票|威秀", 250, 330, 330, "台中三間威秀 2D 全票", D, "330 元，信用卡常有折扣", "movie", Aisle.OUT),
        // ── 估的 ──
        Price("氣泡水|汽水|可樂", 25, 45, 35, "便利商店", art = "soda"),
        Price("可可", 45, 90, 60, "超商到咖啡店", art = "cocoa"),
        Price("巧克力冰沙|冰沙", 60, 110, 80, "手搖或咖啡店", art = "icecream"),
        Price("巧克力", 35, 120, 60, "超商", art = "choco"),
        Price("餅乾|零食", 30, 80, 50, "超商", art = "cookie"),
        Price("泡麵", 30, 75, 55, "碗麵加一顆蛋", art = "noodle"),
        Price("冰棒", 15, 55, 30, "超商", art = "popsicle"),
        Price("鬆餅|雞蛋糕|蛋糕", 50, 150, 80, "路邊攤到甜點店", art = "cake"),
        Price("年糕", 90, 180, 130, "韓式小店", art = "noodle"),
        Price("韓式", 180, 350, 250, "豆腐鍋、拌飯", art = "hotpot", aisle = Aisle.MEAL),
        Price("咖哩", 150, 280, 200, "平價到百貨", art = "rice", aisle = Aisle.MEAL),
        Price("鰻魚", 280, 600, 380, "平價鰻魚飯", art = "rice", aisle = Aisle.MEAL),
        Price("生魚片丼|生魚片|海鮮丼", 150, 420, 280, "超市一盒約 150，丼飯約 300", art = "sashimi", aisle = Aisle.MEAL),
        Price("海鮮|蛤蜊|魚|蝦", 250, 700, 400, "熱炒一兩道", art = "sashimi", aisle = Aisle.MEAL),
        Price("日式", 200, 420, 300, "定食", art = "bento", aisle = Aisle.MEAL),
        Price("咖啡廳", 150, 300, 200, "一杯飲料加甜點，看低消", art = "coffee", aisle = Aisle.OUT),
        Price("扭蛋|盒玩", 60, 150, 100, "扭蛋店", art = "capsule", aisle = Aisle.LOVE),
        Price("貼紙|紙膠帶", 40, 200, 90, "文具店", art = "sticker", aisle = Aisle.CREATE),
        Price("水晶", 150, 1200, 300, "滾石到小手排", art = "crystal", aisle = Aisle.LOVE),
        Price("週邊|吊飾|壓克力", 180, 700, 350, "壓克力、徽章", art = "charm", aisle = Aisle.LOVE),
        Price("布偶|娃娃", 200, 900, 400, "小隻的", art = "plush", aisle = Aisle.LOVE),
        Price("香氛|蠟燭", 200, 900, 380, "香氛蠟燭", art = "candle", aisle = Aisle.HOME),
        Price("噴霧", 150, 500, 280, "房間噴霧", art = "spray", aisle = Aisle.HOME),
        Price("床單|抱枕|枕", 300, 1200, 500, "單人尺寸", art = "pillow", aisle = Aisle.HOME),
        Price("植物|盆栽", 60, 350, 150, "花市小盆", art = "plant", aisle = Aisle.HOME),
        Price("牧草", 150, 450, 250, "一包", art = "hay", aisle = Aisle.HOME),
        Price("毛孩|逗貓|玩具", 60, 300, 120, "寵物店", art = "pettoy", aisle = Aisle.HOME),
        Price("英文繪本|英文.*小說|原文", 250, 600, 400, "原文平裝", art = "book", aisle = Aisle.CREATE),
        Price("書(?!館)", 280, 500, 380, "中文新書 79 到 9 折", art = "book", aisle = Aisle.CREATE),
        Price("速寫本|素描本", 120, 450, 220, "A5 到 A4", art = "sketch", aisle = Aisle.CREATE),
        Price("代針筆|筆刷|素材", 50, 350, 90, "一支代針筆；素材包看平台", art = "pen", aisle = Aisle.CREATE),
        Price("繪圖設備|繪圖板|平板", 5000, 40000, 12000, "升級基金", art = "tablet", aisle = Aisle.BIG),
        Price("一套.*遊戲|遊戲片", 600, 2000, 1500, "Switch 新遊戲", art = "game", aisle = Aisle.BIG),
        Price("小木屋|露營", 2500, 7000, 4200, "山上平日", art = "cabin", aisle = Aisle.BIG),
        Price("飯店|旅館", 1800, 5500, 2800, "台中市區平日雙人房", art = "hotel", aisle = Aisle.BIG),
        Price("拍.*照片|寫真", 200, 2500, 400, "證照相亭、自助拍貼到自助攝影棚", art = "camera", aisle = Aisle.OUT),
        Price("小旅行|一日", 400, 1500, 800, "車票加一餐加門票", art = "trip", aisle = Aisle.OUT),
    )
    /** 需要換價錢的：超出查到的範圍才提議，差一點點不吵 */
    fun better(title: String, now: Int): Price? = if (now <= 0) null else find(title)?.takeIf { it.aisle != Aisle.BIG && (now < it.low || now > it.high) || it.checked.isNotBlank() && kotlin.math.abs(now - it.usual) >= maxOf(8, now / 8) }
    private val rx = all.associateWith { Regex(it.words) }

    fun find(title: String, desc: String = ""): Price? = all.firstOrNull { rx.getValue(it).containsMatchIn(title) } ?: if (desc.isBlank()) null else all.firstOrNull { it.checked.isNotBlank() && rx.getValue(it).containsMatchIn(desc) }

    /** 不用花錢的看名字挑插畫 */
    fun art(title: String, cost: Int): String {
        if (cost > 0) find(title)?.let { return it.art }
        return when {
            Regex("睡|床|毛毯|躺|自然醒").containsMatchIn(title) -> "bed"; Regex("遊戲|動森|星露谷|斯普拉遁|寶可夢|純玩").containsMatchIn(title) -> "game"
            Regex("動畫|追劇|影片|一集|電影").containsMatchIn(title) -> "tv"; Regex("洗|澡|泡澡|浴|臉|護髮").containsMatchIn(title) -> "bath"
            Regex("音樂|專輯|歌").containsMatchIn(title) -> "headphone"; Regex("畫|塗鴉").containsMatchIn(title) -> "sketch"; Regex("拍|照片").containsMatchIn(title) -> "camera"
            Regex("寫|書|圖書館|信").containsMatchIn(title) -> "book"; Regex("茶|水").containsMatchIn(title) -> "tea"; Regex("塔羅").containsMatchIn(title) -> "crystal"
            Regex("毛孩|貓|兔|Lingo").containsMatchIn(title) -> "pettoy"; Regex("散步|出門|景點|便利商店").containsMatchIn(title) -> "trip"
            Regex("不回|關門|關燈|發呆|安靜|手機|整理").containsMatchIn(title) -> "quiet"; Regex("食譜|吃").containsMatchIn(title) -> "rice"; else -> find(title)?.art ?: "gift"
        }
    }

    fun aisle(category: String, title: String, cost: Int, deposit: Int): Aisle {
        Aisle.entries.firstOrNull { it.label == category }?.let { return it }
        if (deposit > 0 || cost >= 1200 || category.contains("終極")) return Aisle.BIG
        if (cost <= 0) return Aisle.FREE
        find(title)?.let { return it.aisle }
        return when { category.contains("創作") -> Aisle.CREATE; category.contains("毛孩") || category.contains("家") -> Aisle.HOME; category.contains("收藏") -> Aisle.LOVE; category.contains("體驗") -> Aisle.OUT; cost >= 150 -> Aisle.MEAL; else -> Aisle.SNACK }
    }
}
