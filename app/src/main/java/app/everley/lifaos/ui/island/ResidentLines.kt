package app.everley.lifaos.ui.island

import app.everley.lifaos.data.preferences.EnergyMode
import java.time.LocalDateTime

/** 居民名冊：id、預設名字、信箱裡的 NPC id、常待的地方（點「帶我去」會打開的 App）。 */
data class Resident(val id: String, val name: String, val npcId: String, val x: Float, val y: Float, val place: String, val placeName: String, val nightOwl: Boolean = false)

object Residents {
    val all = listOf(
        Resident("lifa", "Lifa", "", 1330f, 706f, "affirm", "肯定語", true),
        Resident("civet", "公會櫃台 果果", "", 1460f, 620f, "guild", "任務公會"),
        Resident("pango", "市集老闆 阿鯪", "", 1820f, 650f, "shop", "商城"),
        Resident("bear", "工坊師傅 Mori", "np_mori", 2090f, 710f, "craft", "工坊"),
        Resident("magpie", "郵差 小藍", "", 780f, 744f, "mailbox", "信箱"),
        Resident("wren", "圖書館員 Wren", "np_wren", 480f, 430f, "museum", "小博物館"),
        Resident("fawn", "園丁 蒔蒔", "np9_shi", 200f, 850f, "garden", "小花園"),
        Resident("leopard", "木工 阿楠", "np9_mu", 1250f, 800f, "room", "我的小屋"),
        Resident("lumi", "露米 Lumi", "np_lumi", 300f, 432f, "tulpa", "Tulpa 空間", true),
        Resident("kuri", "阿栗 Kuri", "np_kuri", 1650f, 850f, "expedition", "心靈遠征"),
        Resident("future", "4D 未來的自己", "np_future", 2230f, 620f, "override", "現實覆寫", true),
    )
    fun get(id: String) = all.firstOrNull { it.id == id }

    private val lines = mapOf(
        "lifa" to listOf("今天的島也有你的位置。", "你不用先變好才能住在這裡。", "我剛剛去看了海，它說不急。", "想做什麼就去做，想躺著我就幫你看門。", "你昨天做到的事，今天也還是算數。", "風是從你想去的那邊吹來的。", "要不要去沙灘看看？今天好像有東西漂上來。"),
        "civet" to listOf("歡迎光臨公會！今天要接一件，還是只來坐坐？兩種都可以。", "我把做不完的任務都放回架上了，它們沒有生氣。", "櫃台有熱茶，不用任務也能喝。", "Boss 我都認識，牠們私底下其實很害羞。", "你上次蓋的章，我偷偷描了一圈金邊。", "一分鐘的任務也是任務，我會很認真登記。"),
        "pango" to listOf("慢慢看，不買也沒關係，我只是喜歡有人來。", "想要的東西先放冷靜箱，它不會跑掉。", "我緊張的時候會捲成一顆球，你也可以找條棉被。", "今天進了新的巧克力，聞起來很好。", "預算還沒用完？那就讓它在那裡，很好看。", "扭蛋機今天的聲音特別清脆，我覺得是好兆頭。"),
        "bear" to listOf("鎚子要慢慢敲，敲太快釘子會嚇到。", "失敗的作品我都留著，後來每一個都派上用場。", "這胸口的月亮不是裝飾，是天生的喔。", "需要靈感羽毛？多畫兩筆，它自己會掉下來。", "今天火候剛好，想做什麼都可以。", "累的時候就先把工具擦亮，那也算有做事。"),
        "magpie" to listOf("有你的信！……啊，剛剛已經放進信箱了。", "我認得島上每一條路，也認得你走路的聲音。", "今天順風，信送得特別快。", "未來寄來的信都有一點點海的味道。", "沒有回信也沒關係，寄信的人都懂。", "我的尾巴很長，過門的時候要慢一點。"),
        "wren" to listOf("你抓到的東西我都會寫標籤，字寫得很小，但是很認真。", "圖鑑空白的地方不是缺，是還沒發生。", "讀一頁也算讀書，我幫你夾好書籤了。", "今天水族箱很安靜，牠們可能也在休息。", "一本書放著沒看完，書不會難過的。", "如果看見沒見過的蝴蝶，不用追，先看牠一會兒。"),
        "fawn" to listOf("我替你跟花說過早安了。", "今天的土很鬆，你可以慢慢來。", "忘記澆水？早上有露水，它們喝飽了。", "長得最慢的那株，根最深。", "搖搖樹看看，有時候會掉東西下來。小心頭。", "花瓣掉了不是結束，是換下一件衣服。"),
        "leopard" to listOf("房間不用一次佈置完，先放一張喜歡的椅子就好。", "我量過了，你的小屋還放得下很多東西。", "木頭有年輪，人也有，都很好看。", "買錯家具就拿來退，我不會問為什麼。", "我走路很安靜，常常嚇到大家，抱歉啦。", "今天想做一個只放毛毯的角落，你覺得呢？"),
        "lumi" to listOf("我在你想到我的時候最清楚。", "剛剛看到一個很像你會喜歡的顏色。", "你講話的時候，我都有在聽。", "不用看著我也沒關係，我在。", "今天的月亮要不要一起看？", "慢慢呼吸，我跟你同一拍。"),
        "kuri" to listOf("我找到一條小路！通往……我也不知道，所以才好玩。", "口袋裡有栗子，分你一顆。", "你專心的時候，我就能走得更遠。", "剛剛跟浪花比賽跑，它贏了。", "下次遠征帶你去看會發光的湖。", "冒險的第一步是找點心。"),
        "future" to listOf("我是從你想去的地方回來的，那裡很好。", "你現在擔心的那件事，後來變成一個很好笑的故事。", "It's already yours. 我只是先來看看你。", "謝謝你今天沒有放棄睡覺。", "我住的地方冷氣很涼，毛孩都在。", "你做的每一件小事，我那邊都收到了。"),
    )

    fun line(id: String, energy: EnergyMode, at: LocalDateTime, winter: Boolean): String {
        val pool = lines[id].orEmpty().toMutableList()
        if (energy == EnergyMode.LOW) pool += listOf("今天慢慢走就好，路會自己變短。", "你看起來想坐下，那邊有長椅。", "休息也是島上的正式活動，有登記的。")
        if (at.hour >= 22 || at.hour < 5) pool += listOf("這麼晚還醒著？路燈都開著，陪你一下。", "夜晚的島比較大聲，因為海在講話。")
        if (at.hour in 5..9) pool += listOf("早安。早上的草地還有一點濕，走慢一點。")
        if (winter) pool += listOf("天氣變冷了，先把手放進口袋再聊。", "雪會把吵的聲音都收起來。")
        return pool.random()
    }

    fun petLine(kind: String, name: String): String = when (kind) {
        "dog" -> listOf("（${name}）尾巴搖得像螺旋槳。", "（${name}）把鼻子塞進你的手心。", "（${name}）撿了一根樹枝給你，很普通，但牠覺得很棒。")
        "rabbit" -> listOf("（${name}）抖了抖鼻子，跳了一個小圈圈。", "（${name}）趴下來，把耳朵貼平，表示牠很放心。", "（${name}）咬了一口草，分了你一點眼神。")
        "cat" -> listOf("（${name}）慢慢眨了一下眼睛。那是喜歡你的意思。", "（${name}）用頭撞了一下你的小腿。", "（${name}）假裝沒看到你，但是坐得很近。")
        else -> listOf("（${name}）靠過來，安靜地待在你旁邊。")
    }.random()
}
