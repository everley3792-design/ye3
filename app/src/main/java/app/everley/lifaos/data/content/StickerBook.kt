// File: app/src/main/java/app/everley/lifaos/data/content/StickerBook.kt
package app.everley.lifaos.data.content

data class StickerDef(val id: String, val icon: String, val word: String, val color: String, val set: String = "base")
data class StickerSet(val id: String, val name: String, val icon: String, val colorHex: String, val how: String)

/**
 * 貼紙簿：生活裡做的事會掉貼紙，拿到就一直是你的，貼幾次都不會用完。
 * 手札收進的東西（dex:編號）也會變成一張去背貼紙。
 */
object StickerBook {
    val sets: List<StickerSet> = listOf(
        StickerSet("base", "基本", "sticker", "#4FB3A5", "一開始就有"),
        StickerSet("bubble", "泡泡", "soap", "#4FCBD0", "洗臉、洗頭、換衣服之後"),
        StickerSet("paint", "顏料", "palette", "#F7A27C", "畫三條線、畫完一張"),
        StickerSet("gold", "金色", "bells", "#F2B23A", "交出一筆委託"),
        StickerSet("calm", "冷靜", "leaf", "#5FBF8F", "忍過一次想買的衝動"),
        StickerSet("paw", "毛孩", "paw", "#D9A55A", "幫毛孩換水、餵飯"),
        StickerSet("rest", "休息", "moon", "#7F8CE0", "按下「今天先這樣」"),
        StickerSet("school", "學堂", "school", "#8B9DF2", "把學堂修好一間"),
        StickerSet("season", "四季", "flower", "#F49AB5", "四季活動和季節通行證"),
        StickerSet("lucky", "扭蛋", "gacha", "#F2A3BE", "扭到重複的獎品"),
        StickerSet("field", "手札", "feather", "#6CC97A", "在五本手札收進一種新的"),
    )

    private fun s(set: String, vararg rows: String): List<StickerDef> = rows.mapIndexed { i, r -> r.split('|').let { StickerDef("${set}_${i + 1}", it[0], it[1], it[2], set) } }

    val base: List<StickerDef> = listOf(
        StickerDef("tea", "teacup", "喝茶", "#CDEBE4"), StickerDef("two", "two", "一起", "#FBD3DE"), StickerDef("morning", "sun", "早安", "#FFE9A8"), StickerDef("night", "moon", "晚安", "#D9D6FB"),
        StickerDef("hug", "heart", "抱抱", "#FBD3DE"), StickerDef("ok", "leaf", "好", "#D8EFC2"), StickerDef("bird", "bird", "啾", "#CFE8F5"), StickerDef("grant", "mushroom", "准奏", "#FFD6B8"),
        StickerDef("cat", "cat", "……", "#E3DDEB"), StickerDef("hop", "rabbit", "跳", "#FFE3E0"), StickerDef("umb", "umbrella", "帶傘", "#CFE8F5"), StickerDef("star", "star", "好棒", "#FFE9A8"),
        StickerDef("flat", "sleep", "躺平", "#D9D6FB"), StickerDef("eat", "noodle", "開飯", "#FFD6B8"), StickerDef("flower", "flower", "送你", "#FBD3DE"), StickerDef("rain", "rain", "陪你", "#CFE8F5"),
        StickerDef("go", "flame", "加油", "#FFD6B8"), StickerDef("shine", "gem", "閃亮", "#E3DDEB"), StickerDef("read", "book", "讀書中", "#CDEBE4"), StickerDef("draw", "palette", "畫畫中", "#FFE3A8"),
        StickerDef("coin", "bells", "存到了", "#FFE9A8"), StickerDef("tear", "drop", "嗚", "#CFE8F5"), StickerDef("milk", "bubbletea", "奶茶", "#F3E6CC"), StickerDef("gift", "gift", "驚喜", "#FBD3DE"),
    )

    val extra: List<StickerDef> =
        s("bubble", "soap|香香的|#D6F1F4", "drop|擦過臉了|#CFE8F5", "shirt|換好衣服|#FFE3E0", "tooth|牙齒亮亮|#F4F9F9", "lotus|很清爽|#FBD3DE", "bubble|咕嚕咕嚕|#D9F0EE", "mirror|好看|#FFE9A8", "wind|吹乾了|#DCEBF5") +
            s("paint", "palette|上色中|#FFE3A8", "brush|三條線|#FFD6B8", "image|畫完一張|#CFE8F5", "sparkle|有靈感|#FFF0B8", "edit|草稿也算|#F3E6CC", "folder|開工|#FFE0C2", "star|手感很好|#FBD3DE", "heart|喜歡這張|#FFE3E0") +
            s("gold", "bells|入帳|#FFE9A8", "seal|蓋章|#FFD9D0", "scroll|成交|#F7E3B4", "portfolio|交件|#FFE3A8", "crown|繪師|#FFEDB0", "mail|謝謝惠顧|#FFF0D0", "wallet|有收到|#F6DDB4", "stamp|老主顧|#FFE0C2") +
            s("calm", "leaf|水面很靜|#D8EFC2", "hourglass|再等等|#E6E3F6", "shield|擋下來了|#CDEBE4", "jar|放進罐子|#D6F1F4", "lock|先鎖著|#E3DDEB", "cloud|飄走了|#E4EFF6", "eye|看看就好|#D9F0EE", "bag|已經有了|#E4F2D2") +
            s("paw", "paw|蹭蹭|#F3E0C6", "cat|喵|#E3DDEB", "rabbit|蹦蹦|#FFE3E0", "bowl|開飯啦|#FFE0C2", "drop|水滿了|#CFE8F5", "bed|一起睡|#D9D6FB", "heart|呼嚕呼嚕|#FBD3DE", "eye|盯——|#D8EFC2") +
            s("rest", "moon|好好睡|#D9D6FB", "bed|不起來|#E3DDEB", "sofa|什麼都不做|#D8EFC2", "lamp|留一盞燈|#FFE9A8", "cloud|放空|#E4EFF6", "battery|充電中|#CDEBE4", "pause|暫停|#FFE3E0", "window|看窗外|#CFE8F5") +
            s("school", "school|開學了|#CDEBE4", "book|上課|#D9D6FB", "bell|下課|#FFE9A8", "abc|老師好|#FBD3DE", "teapot|茶室見|#D9F0EE", "tree|操場|#D8EFC2", "scroll|功課免了|#F3E6CC", "mushroom|國王到校|#FFD6B8") +
            s("season", "flower|春天到了|#FBD3DE", "popsicle|冰的|#D6F1F4", "leaf|桂花開了|#FFE3A8", "snow|下雪了|#E4EFF6", "lamp|守夜|#FFE0C2", "balloon|慶典|#FFD9D0", "fan|涼涼的|#CDEBE4", "cake|生日快樂|#FFE3E0") +
            s("lucky", "gacha|叩咚|#FFE3E0", "two|又是你|#FBD3DE", "gift|雙倍|#FFE9A8", "sparkle|閃一下|#FFF0B8", "star|幸運|#FFEDB0", "ticket|再一張|#D9D6FB", "wheel|轉轉|#CDEBE4", "gem|隱藏版|#E3DDEB")

    private val byId = (base + extra).associateBy { it.id }
    val DEX = listOf("b" to 24, "f" to 14, "l" to 18, "t" to 24, "s" to 18).flatMap { (k, n) -> (1..n).map { "%s%02d".format(k, it) } }
    val total: Int get() = extra.size + DEX.size

    fun def(id: String): StickerDef? = byId[id] ?: if (id.startsWith("dex:")) StickerDef(id, "art:dex/${id.removePrefix("dex:")}", "", "#FFFDF4", "field") else null
    fun ofSet(set: String): List<StickerDef> = if (set == "base") base else extra.filter { it.set == set }
    fun setOf(id: String): StickerSet? = sets.firstOrNull { it.id == id }
}

/** 學堂的六種材料：哪一類的生活小事會變成哪一種。 */
object SchoolMat {
    data class Mat(val id: String, val name: String, val icon: String, val colorHex: String, val from: String)
    val all: List<Mat> = listOf(
        Mat("wood", "木料", "plank", "#C49A6C", "整理環境、照顧毛孩"), Mat("glass", "玻璃", "window", "#8CCBDB", "清潔、喝水、動一動"), Mat("paint", "顏料", "palette", "#F7A27C", "畫畫、接案"),
        Mat("paper", "紙張", "scroll", "#E8C98A", "讀書、英文、寫字"), Mat("brick", "磚瓦", "home", "#D98C64", "記帳、存錢、人際"), Mat("light", "燈火", "lamp", "#F2B23A", "心情、睡眠、顯化"),
    )
    fun get(id: String): Mat? = all.firstOrNull { it.id == id }
    fun ofTag(tag: String): String = when (tag) {
        "home", "pets" -> "wood"; "care", "body" -> "glass"; "art", "commission" -> "paint"; "study", "english", "write" -> "paper"; "money", "social" -> "brick"; else -> "light"
    }
    /** 「wood:4,brick:3」 */
    fun parse(s: String): Map<String, Int> = s.split(',').mapNotNull { x -> x.split(':').takeIf { it.size == 2 }?.let { it[0].trim() to (it[1].toIntOrNull() ?: 0) } }.filter { it.first.isNotBlank() }.toMap()
    fun text(m: Map<String, Int>): String = m.entries.joinToString(",") { "${it.key}:${it.value}" }
}

/** 霖蘅坐在窗邊時說的話。 */
object WindowLines {
    val any = listOf(
        "雲有三層，最下面那層走得最快。", "我坐一下就走。你忙你的。", "這裡的風有木頭的味道，我喜歡。", "剛剛有一隻鳥看了我們一眼，好像有事要說，又算了。",
        "茶還是熱的。你要的話，杯子在右邊。", "你的床看起來很好睡。我沒有試，我看得出來。", "這盞燈很好。不刺眼，也不多話。", "影子走到地毯邊緣了。再一會兒就傍晚。",
        "今天我想坐在這裡發呆。人類發呆要買票嗎？", "那株植物多了一片葉子。我替你謝過它了。", "安靜的時候，房間會發出一點聲音。你聽，咔。是木頭。", "我帶了一片葉子放在窗台，它想看看外面。",
        "你不用陪我說話。我們各做各的，這樣也是一起。", "剛剛那陣風很有禮貌，先敲了窗戶。", "我在想晚餐。想到第三種的時候就餓了。", "你累了就躺著，窗外我幫你看。",
        "艾洛問我在做什麼。我說，在看你的窗戶。她說那叫偷看。", "你回來了。鞋子擺好了，我看到了。", "這個位置很好，看得到你，也看得到樹。", "今天的作業改完了。蘑菇學生的字越來越圓。",
    )
    val rain = listOf("下雨了。傘我帶了，你不用出門。", "雨打在玻璃上，一滴追另一滴。左邊那滴贏了。", "這種雨適合泡深一點的茶。")
    val snow = listOf("雪沒有聲音。可是下雪的時候，每個人都會講到它。", "我在窗上畫了一隻鷺鷥，一下就化開了。", "外面零度，這裡二十二度。我查過了。")
    val night = listOf("我在數對面的燈。剛剛亮了一盞，現在是七。", "月亮今天靠左邊。", "很晚了。你先睡，燈我來關。")
    val hot = listOf("我把窗戶關小一點，冷氣才不會跑掉。", "外面很熱，樹也不動。你躺著就好。")
}

/** 霖蘅「折一小角」：把 Boss 的第一步折小。 */
object TinySteps {
    val minutes = listOf("把要用的檔案打開，看十秒就好。", "坐到位子上，喝一口水。", "開兩分鐘，時間到就停，不用收尾。", "寫下第一步叫什麼名字，一行就好。", "把桌上清出一張紙的大小。", "先畫一條線，歪的也算。")
    fun step(t: String): List<String> = listOf("只做「$t」的前一分鐘。", "把「$t」要用的東西拿出來，放著就好。", "看「$t」三十秒，看完就可以走。", "把「$t」唸出來一次，唸給我聽。")
}

/** 毛孩寄來的明信片。{n} 是牠的名字。 */
object PetPostcards {
    val water = listOf("今天的水很新鮮。我用鼻子檢查過了，也用腳檢查了一下。", "水碗滿了。我坐在旁邊看水面，裡面有一隻跟我很像的。", "謝謝你換水。我喝了三口，第四口是裝的。", "水的位置很好，離我睡覺的地方七步。")
    val feed = listOf("飯吃完了。碗還在，我推到比較好看的位置。", "今天的飯跟昨天一樣好吃。我每天都很驚訝。", "我聽到袋子的聲音就來了。不是我餓，是我耳朵很好。")
    val any = listOf("你坐著的時候，腿是一張床。站起來的時候，我就等。", "我今天巡邏了三次，家裡沒有壞人。有一隻小蟲，牠道歉了。", "你畫畫的時候我都知道，因為很安靜。那種安靜很好睡。", "門口有你的味道，所以我睡門口。", "我不知道什麼是星期一。聽起來不能吃。")
}
