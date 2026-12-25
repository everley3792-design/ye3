// File: app/src/main/java/app/everley/lifaos/data/content/LivingBook.kt
package app.everley.lifaos.data.content

/** 日常三件：吃什麼、去哪裡、睡眠小燈。 */
object LivingBook {
    /** 冰箱常見的東西。天數只是先幫你估的，包裝上寫的比較準。 */
    class Stock(val name: String, val days: Int, val icon: String, val where: String)
    val stocks = listOf(
        Stock("蛋", 14, "egg", "冷藏"), Stock("白飯", 2, "rice", "冷藏"), Stock("牛奶", 7, "milk", "冷藏"), Stock("吐司", 5, "toast", "常溫"), Stock("起司", 21, "cheese", "冷藏"),
        Stock("泡麵", 180, "noodle", "常溫"), Stock("水餃", 60, "bun", "冷凍"), Stock("泡菜", 30, "jar", "冷藏"), Stock("海苔", 90, "onigiri", "常溫"), Stock("香蕉", 4, "leaf", "常溫"),
        Stock("蘋果", 14, "apple", "冷藏"), Stock("番茄", 6, "apple", "冷藏"), Stock("高麗菜", 10, "leaf", "冷藏"), Stock("優格", 10, "milk", "冷藏"), Stock("鮪魚罐頭", 365, "jar", "常溫"),
        Stock("玉米", 5, "leaf", "冷藏"), Stock("地瓜", 14, "leaf", "常溫"), Stock("蟹肉棒", 30, "sushi", "冷凍"), Stock("培根", 7, "fries", "冷藏"), Stock("咖哩包", 365, "rice", "常溫"),
        Stock("冷凍炒飯", 90, "rice", "冷凍"), Stock("冷凍披薩", 60, "pizza", "冷凍"), Stock("年糕", 30, "rice", "冷凍"), Stock("無糖紅茶", 5, "coffee", "冷藏"),
    )

    /** 不花錢的飯店感：做三樣就能入住。 */
    val stay = listOf(
        "換一個乾淨的枕頭套" to "bed", "桌面清出一本書的大小" to "desk", "關大燈，只留一盞小的" to "lamp", "手機轉靜音，放遠一點" to "mute", "放一首慢的歌" to "sound", "泡一杯熱的或倒一杯冰的" to "teacup",
        "用濕毛巾擦臉和脖子" to "drop", "換上最舒服的那件" to "shirt", "泡麵加一顆蛋，用真的碗裝" to "noodle", "窗簾拉好，或打開看夜景" to "window", "看一集想看的" to "play", "跟毛孩說今天飯店可以帶寵物" to "paw",
    )
    val rooms = listOf("302 號房，窗外有一棵很高的樹", "頂樓的小閣樓，屋頂是斜的", "靠湖的那一間，早上會有鳥", "走廊最裡面，最安靜的一間", "圖書室樓上的房間", "有苔蘚味道的 105 號房", "面向庭院，雨打在石頭上", "207 號房，床頭燈是蘑菇", "書比衣服多的房間", "海邊的木屋，地板會響", "雲層上面的那一間", "廚房旁邊，聞得到烤吐司")
    val keepers = listOf("早餐沒有時間限制。", "退房時間由你決定。", "今晚沒有人會敲門。", "枕頭有兩種，軟的在左邊。", "有事按鈴，沒事也可以按。", "這裡不用跟任何人打招呼。")

    /** 睡眠小燈長出來的蘑菇。形狀：0 圓帽、1 尖帽、2 平帽、3 鈴鐺。 */
    class Mush(val id: String, val name: String, val cap: String, val spot: String, val stem: String, val shape: Int, val line: String)
    val mushrooms = listOf(
        Mush("milk", "奶油圓帽", "#F6DFA4", "#FFF8E4", "#FFF6E0", 0, "聞起來像剛烤好的吐司。"),
        Mush("moon", "月白菇", "#E6ECF4", "#FFFFFF", "#F3F6FA", 0, "只在很安靜的時候冒出來。"),
        Mush("lantern", "橘燈籠", "#F2A05A", "#FFD9A6", "#FFEBCF", 3, "裡面真的有一點光。"),
        Mush("bluebell", "藍鈴小菇", "#8FB4E8", "#D7E6FB", "#EDF4FF", 3, "風一吹會叮一聲，很小聲。"),
        Mush("dew", "露珠傘", "#9ED6C4", "#E3F7F0", "#F1FBF7", 2, "帽子上那一顆水不會掉下來。"),
        Mush("berry", "莓果尖帽", "#E58AA6", "#FFD7E2", "#FFF0F4", 1, "看起來很甜，請不要吃。"),
        Mush("moss", "苔蘚菇", "#8FAE6B", "#C9DDA9", "#F0F4DF", 0, "長在你的鞋子旁邊，很客氣。"),
        Mush("plum", "紫夜帽", "#8C7FC4", "#D5CDF2", "#EFEBFB", 1, "晚睡的蘑菇，陪晚睡的人。"),
        Mush("honey", "蜂蜜平帽", "#E3A43A", "#FCE1A4", "#FFF3D6", 2, "很平，可以放一杯茶。"),
        Mush("rose", "胭脂傘", "#D96C6C", "#FFE3DC", "#FFF4EE", 0, "三個點是它自己畫的。"),
        Mush("snow", "雪頂菇", "#CFE3EE", "#FFFFFF", "#F6FBFE", 1, "摸起來冰冰的，夏天很受歡迎。"),
        Mush("cocoa", "可可菇", "#8A5A40", "#D9B79C", "#F2E2D3", 0, "蘑菇王國的點心部長。"),
        Mush("mint", "薄荷鈴", "#7FD0BE", "#D8F5EC", "#F0FCF8", 3, "走過去會覺得房間變涼一點。"),
        Mush("star", "星星平帽", "#5E6BA8", "#F6DF8A", "#E7EAF7", 2, "點點連起來是一個星座，還沒有名字。"),
        Mush("peach", "桃子傘", "#F6B79C", "#FFE8DC", "#FFF6F0", 0, "早上看會比較粉。"),
        Mush("king", "小國王", "#F2C230", "#C0394B", "#FFF6E0", 1, "摩爾國王說他們沒有親戚關係。"),
    )
    fun mush(id: String): Mush = mushrooms.firstOrNull { it.id == id } ?: mushrooms.first()
    val lampLines = listOf("燈開著。手機放在床頭就好。", "它們會自己長。你不用看著。", "半夜醒來看一眼也沒關係，蘑菇不會少。", "今天的事放在門外，門關好了。")
}
