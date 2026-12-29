// File: app/src/main/java/app/everley/lifaos/data/content/Tiny.kt
package app.everley.lifaos.data.content

/** 小籤筒：你記下來的那些小習慣。抽到哪一張就做哪一張，換一張也可以。 */
object Tiny {
    class Set(val id: String, val zh: String, val icon: String, val say: String, val items: List<Pair<String, String>>)
    val sets = listOf(
        Set("d", "今天", "sun", "十五分鐘以內的事", listOf(
            "讀十頁平常不會看的主題" to "book", "查一個突然想到的問題" to "search", "有人問近況時，說一件具體的事" to "chat", "把今天學到的一件事講給人聽" to "bubble", "寫三件感謝的事" to "heart", "走一條沒走過的路線" to "compass", "十五分鐘創作，手機放旁邊" to "palette")),
        Set("w", "這週", "calendar", "找一個有空的半天", listOf(
            "看一場不熟主題的 TED 演講" to "play", "研究一件日常用品的歷史" to "scroll", "用六十秒解釋一件複雜的事" to "timer", "主動跟一個新的人聊幾句" to "chat", "逛一個沒去過的社區" to "train", "花一小時學一個新技能" to "hammer", "學一個新單字，這週用三次" to "abc", "請朋友教你他的小眾專長" to "friends")),
        Set("m", "這個月", "moon", "可以先約好時間的事", listOf(
            "聽一場講座或作家分享" to "ear", "去一間沒去過的博物館" to "image", "辦一次有話題卡的聚餐" to "rice", "約一個欣賞的人喝咖啡" to "coffee", "試一件完全新手的事" to "sparkle")),
        Set("f", "專注前", "timer", "開工之前抽一張", listOf(
            "先靜坐一分鐘，手機不要拿在手上" to "lotus", "把手機放到別的房間" to "phone", "先想清楚「完成」長什麼樣子" to "target", "把目標縮小到今天做得完" to "minus", "開始前暖身十分鐘" to "flame", "先做一小段，留一個接得上的開頭" to "feather", "第一版不用好" to "edit", "先做難的，再用有趣的當獎勵" to "gift", "用一個小完成收尾" to "check", "休息時只起來喝水" to "cup", "最終目標只選一次，不要一直換路線" to "compass")),
    )
    fun set(id: String) = sets.first { it.id == id }

    /** 分心的時候最常跑出來的幾種 */
    class Slip(val id: String, val zh: String, val icon: String, val tip: String)
    val slips = listOf(
        Slip("msg", "想看訊息", "chat", "開始前把手機放到伸手拿不到的地方，結束再一起回。"), Slip("look", "想查東西", "search", "先寫在分心紙上，結束再查。通常只剩一半還想查。"), Slip("buy", "想到要買", "bag", "丟進冷靜箱就好，它會幫你記著。"),
        Slip("chore", "想到雜事", "broom", "寫下來就等於放好了，不用現在站起來。"), Slip("idea", "別的點子", "bulb", "點子很好，先放進籃子，別換軌道。"), Slip("tired", "累了", "bed", "累的時候先休息五分鐘，硬撐通常更久。"),
    )
    /** 休息卡：一次一張，都不用手機 */
    val rests = listOf(Triple("cup", "起來裝一杯水", "順便站一下，喝完再回來。"), Triple("window", "看窗外最遠的東西", "二十秒就好，眼睛會鬆開。"), Triple("lotus", "肩膀往後轉十圈", "再把兩隻手舉高伸一次。"), Triple("rabbit", "去看一眼兔子", "確認水是滿的，摸兩下。"))
    val shrink = listOf("只做第一步", "做 10 分鐘的份", "只要草稿", "只列清單")
    val stuck = listOf("有一個詞看不懂", "步驟跳太快", "例子對不上", "不知道為什麼要這樣做")
}
