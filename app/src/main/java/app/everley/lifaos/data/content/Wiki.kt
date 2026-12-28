// File: app/src/main/java/app/everley/lifaos/data/content/Wiki.kt
package app.everley.lifaos.data.content

/**
 * 大百科：同一個東西，分成真的、傳說、魔法、我的四面。
 * 檔案在 assets/wiki：名字｜英文｜學名或出處｜圖示｜安全｜真的｜傳說｜魔法｜連到哪幾頁
 */
object Wiki {
    class Vol(val id: String, val zh: String, val en: String, val icon: String, val color: String, val real: String)
    val vols = listOf(
        Vol("animal", "動物", "Animals", "paw", "#F2B84B", "真的"), Vol("plant", "植物", "Plants", "leaf", "#77C35B", "真的"), Vol("beast", "神話生物", "Creatures", "sparkle", "#8B9DF2", "書上和現場"),
        Vol("god", "神祇與故事", "Gods & Stories", "sun", "#F08FA8", "史料"), Vol("craft", "巫術與符號", "Craft & Symbols", "moon", "#9B7FD4", "真的"),
    )
    class Page(val vol: Vol, val name: String, val en: String, val sci: String, val icon: String, val flag: String, val real: String, val tale: String, val magic: String, val to: List<String>) {
        /** 人碰了、吃了會出事 */
        val danger: Boolean get() = 'H' in flag
        val cat: String get() = when { 'P' in flag -> "ASPCA 列為對貓有毒"; 'N' in flag -> "ASPCA 列為對貓沒有毒，吃多了還是會不舒服"; vol.id == "plant" -> "不確定，先別給"; else -> "" }
    }
    @Volatile var source: ((String) -> String)? = null
    val pages: List<Page> by lazy { vols.flatMap { v -> runCatching { source!!(v.id) }.getOrDefault("").lines().mapNotNull { l -> val a = l.split('|'); if (a.size < 9) null else Page(v, a[0], a[1], a[2], a[3], a[4], a[5], a[6], a[7], a[8].split(',').filter { it.isNotBlank() }) } } }
    private val by: Map<String, Page> by lazy { pages.associateBy { it.name } }
    fun page(n: String): Page? = by[n]
    /** 連出去的，加上連進來的 */
    private val back: Map<String, List<String>> by lazy { val m = HashMap<String, ArrayList<String>>(); pages.forEach { p -> p.to.forEach { m.getOrPut(it) { ArrayList() } += p.name } }; m }
    fun links(p: Page): List<Page> = (p.to + back[p.name].orEmpty()).distinct().mapNotNull { by[it] }.filter { it.name != p.name }
    fun search(q: String): List<Page> { val k = q.trim(); return if (k.isBlank()) emptyList() else pages.filter { it.name.contains(k) || it.en.contains(k, true) || it.sci.contains(k, true) }.ifEmpty { pages.filter { k in it.real || k in it.tale || k in it.magic } }.take(60) }
    /** 每天一頁：照順序跳著翻，一年多才會重複 */
    fun today(d: java.time.LocalDate): Page? = if (pages.isEmpty()) null else pages[Math.floorMod(d.toEpochDay() * 137, pages.size.toLong()).toInt()]

    /** 真的還是傳說：一句話，猜它在哪一面 */
    class Guess(val page: Page, val line: String, val real: Boolean)
    private fun first(s: String): String = s.split('。', '！').first().let { if (it.length < s.length) "$it。" else it }
    fun guesses(seed: Int, n: Int = 8): List<Guess> { val r = kotlin.random.Random(seed); return pages.filter { it.vol.id in setOf("animal", "plant", "craft") && it.real.isNotBlank() && first(it.tale).let { t -> !t.startsWith("「") && LORE.containsMatchIn(t) } }.shuffled(r).take(n).map { p -> val real = r.nextBoolean(); Guess(p, first(if (real) p.real else p.tale), real) } }

    // 習俗和歷史也寫在傳說那一面，拿來猜會不公平，只挑真的是故事的
    private val LORE = Regex("傳說|相信|變成|神話|寓言|以為|女巫|仙|鬼|神|說.{3,}")
    /** 散步任務 */
    val walks = listOf("找一種邊邊有鋸齒的葉子", "找一種摸起來毛毛的葉子", "找一棵比你家房子老的樹", "聽三種不同的鳥叫", "找一朵只有米粒大的花", "找一個有人住過的蜘蛛網", "看一隻螞蟻走一分鐘", "找一片有蟲咬過的葉子，猜是誰咬的", "找一個從水泥裡長出來的東西", "找一種會黏在衣服上的種子", "找三種不同的綠色", "找一根羽毛，看完放回原位", "找一種兩片葉子面對面長的植物", "找一種葉子輪流長的植物", "找一塊有青苔的石頭", "看雲，說出它像哪一種神話生物", "找一種蜜蜂喜歡的花", "找一棵有鳥巢的樹", "找一種掉在地上的果實，只看不吃", "找月亮，畫下它今天的樣子", "找一種聞起來有味道的葉子", "找一個水邊的地方坐五分鐘", "找一隻在睡覺的動物，不要吵牠", "找一種你叫不出名字的植物，畫下來")
    val notes = listOf("你蹲下來的時候，牠也在看你。", "我把這一頁折了一個角，下次還要看。", "原來一直都在，只是今天才認識。", "這個顏色我想記住。", "你的字旁邊剛好有一點影子，很好看。", "它不知道自己被寫下來了。", "我喜歡你寫「像是」的地方。", "下次換我找，你來畫。", "放學那條路上也有，我帶你去看。", "今天的風把它吹向你這邊。")

    /** 女巫的花園：幾天澆一次水（大概的，還是要摸摸土）、喜歡什麼、怎麼採 */
    class Herb(val name: String, val days: Int, val light: String, val pick: String)
    val herbs = listOf(Herb("薄荷", 2, "半天太陽，土保持濕濕的", "剪頂端兩節，愈剪愈茂密"), Herb("迷迭香", 5, "太陽多一點，土乾了再澆", "剪軟的枝條，不要超過三分之一"), Herb("羅勒", 2, "很多太陽，怕冷", "開花前摘頂芽"), Herb("薰衣草", 5, "太陽和風，最怕悶熱潮濕", "花剛開一半的時候剪"), Herb("百里香", 4, "太陽，土乾一點", "開花前剪細枝"), Herb("鼠尾草", 5, "太陽，排水要好", "一次摘幾片就好"), Herb("洋甘菊", 3, "涼的季節種，半天太陽", "花瓣往下垂的時候摘"), Herb("蒔蘿", 3, "太陽，不喜歡搬家", "剪外側的葉子"), Herb("貓薄荷", 3, "半天太陽", "剪來曬乾，貓一次給一點點"), Herb("艾草", 3, "太陽，很好養", "春天採嫩葉"), Herb("蘆薈", 14, "亮的地方，水要很少", "切最外面的葉子"), Herb("多肉植物", 14, "亮的地方，水要很少", "掉下來的葉子放在土上，會長小苗"))

    /** 季節桌：每個節氣一樣植物、一個故事、一件小小的事 */
    class Table(val plant: String, val page: String, val rite: String)
    val table = mapOf(
        "小寒" to Table("水仙放在水盆裡", "納西瑟斯", "照鏡子時說一句好話"), "大寒" to Table("一枝梅花", "梅花", "把去年的一張紙條丟掉"), "立春" to Table("一小把青菜", "布麗姬", "點一盞小燈，把門邊掃乾淨"), "雨水" to Table("一碗雨水或清水", "龍", "聽一分鐘的雨聲"),
        "驚蟄" to Table("剛冒出來的芽", "雷鳥", "把睡在抽屜裡的一個點子拿出來"), "春分" to Table("一半開、一半沒開的花", "波瑟芬妮", "種下一顆種子，寫上日期"), "清明" to Table("柳枝或艾草", "柳樹", "說一個走了的人的好故事"), "穀雨" to Table("一杯新茶", "茶樹", "寫三個字，慢慢寫"),
        "立夏" to Table("一顆蛋，畫上圖案", "五朔節", "早上開窗，讓風走過整個房間"), "小滿" to Table("還沒全滿的一杯水", "稻", "記下一件「已經夠好」的事"), "芒種" to Table("一把草或麥穗", "聖甲蟲", "把一件拖著的事做五分鐘"), "夏至" to Table("向日葵或黃色的花", "夏至", "看太陽落下去的時間"),
        "小暑" to Table("荷葉或一片大葉子", "蓮", "冰一杯水，放一片葉子"), "大暑" to Table("切好的水果", "拉", "中午休息，什麼都不做"), "立秋" to Table("一片剛變色的葉子", "台灣欒樹", "謝謝夏天的一件事"), "處暑" to Table("乾掉的果莢", "酢漿草", "把一件衣服洗好、收好"),
        "白露" to Table("早上的露水，或噴一點水的葉子", "月桃", "手心搓熱，蓋在眼睛上"), "秋分" to Table("一顆蘋果，橫著切", "蘋果", "看看裡面的星星，再吃掉"), "寒露" to Table("菊花", "菊花", "泡一杯熱的，兩手捧著"), "霜降" to Table("南瓜或一顆橘色的東西", "薩溫節", "幫一個想念的人留一盞燈"),
        "立冬" to Table("堅果或種子", "松鼠", "收好三樣冬天要用的東西"), "小雪" to Table("白色的石頭", "白水晶", "寫一封不用寄出去的信"), "大雪" to Table("常綠的枝條", "冬青", "把被子曬一曬或抖一抖"), "冬至" to Table("一碗湯圓", "冬至", "許一個跟光有關的願"),
    )
}
