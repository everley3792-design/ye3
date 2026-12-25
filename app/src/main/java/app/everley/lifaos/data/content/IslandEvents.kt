// File: app/src/main/java/app/everley/lifaos/data/content/IslandEvents.kt
package app.everley.lifaos.data.content

import java.time.LocalDate

/**
 * 島上的節日活動：到了日子自動出現，三件小事做完就拿到限定家具。
 * 錯過也沒關係——活動每年都會再回來，拿過的東西永遠是你的。
 */
data class IslandEvent(
    val id: String, val name: String, val icon: String, val colorHex: String, val who: String,
    val greet: List<String>, val tasks: List<String>, val giftId: String, val bells: Int, val tickets: Int,
    /** 每年大概什麼時候來 */ val whenText: String = "",
)

data class RunningEvent(val event: IslandEvent, val key: String, val until: LocalDate?)

object IslandEvents {
    private val xmas = IslandEvent(
        "xmas", "聖誕小夜曲", "gift", "#5FBF8F", "Lifa",
        listOf("聖誕快樂。外面冷冷的，島上點了一排燈。", "這幾天有三件很小的事，做完我把那棵小樹送到你家。", "不想過節也沒關係，光是待在暖暖的地方就算過了。"),
        listOf("喝一杯熱熱的東西", "把一個角落弄亮：檯燈、燈串、螢幕光都算", "寫一句今年想謝謝自己的話"), "ev_tree", 300, 2,
    )
    private val newYear = IslandEvent(
        "newyear", "跨年放光", "sparkle", "#FFB84D", "Lifa",
        listOf("新的一年要到了。你不用變成新的人。", "把想帶走的帶走，其他的留在去年就好。"),
        listOf("寫下一句已經成真的新年假設", "刪掉或收起一樣不想帶到明年的東西", "幫明年的自己存一點點錢，十塊也算"), "ev_firework", 300, 2,
    )
    private val cny = IslandEvent(
        "cny", "新春紅燈籠", "flame", "#EF6F61", "Lifa",
        listOf("新年快樂！島上掛起紅燈籠了。", "被問東問西的時候，回一句「還在想」就很夠。你隨時可以回房間。"),
        listOf("吃一口喜歡的年節點心", "給毛孩一份過年的小零食或摸摸", "一個人待十分鐘，誰都不用回"), "ev_lantern", 500, 3,
    )
    private val blossom = IslandEvent(
        "blossom", "花見小旅行", "leaf", "#FBC6D4", "Lifa",
        listOf("花開了。開多久都不是它在煩惱的事。", "去看一眼就好，從窗戶看也可以。"),
        listOf("找到今天看見的一種花或一片新葉子", "拍一張（或畫一筆）春天的顏色", "在花園種下一顆種子"), "ev_blossom", 300, 2,
    )
    private val dragon = IslandEvent(
        "dragon", "粽香龍舟日", "wind", "#5FBF8F", "Lifa",
        listOf("天氣熱起來了，冷氣先開。", "龍舟今年由我來划，你坐著涼就好。"),
        listOf("把電扇或冷氣濾網看一眼，髒了再約改天", "喝一大杯水", "聞一個喜歡的味道：茶、薄荷、香包都可以"), "ev_boat", 300, 2,
    )
    private val moon = IslandEvent(
        "moon", "月圓之夜", "moon", "#FFD98A", "Lifa",
        listOf("月亮今天很圓。願望不用大聲說，它聽得到。", "柚子帽準備好了，毛孩願意戴的話。"),
        listOf("抬頭看一次月亮，看不到就想像它", "吃一點喜歡的東西配茶", "讀一句肯定語，當作它已經是真的"), "ev_mooncake", 400, 2,
    )
    private val halloween = IslandEvent(
        "halloween", "不嚇人的萬聖夜", "star", "#F0913F", "Lifa",
        listOf("南瓜燈亮了。今天誰來敲門都可以不開。", "想扮成別人、扮成自己，都行。"),
        listOf("吃一塊巧克力", "選一個今天想成為的樣子：性別、物種、角色都算", "把一件拖著的事畫成小怪獸"), "ev_pumpkin", 300, 2,
    )
    private val anniversary = IslandEvent(
        "day30", "開島紀念蛋糕", "cake", "#F49AB5", "Lifa",
        listOf("你來這座島超過三十天了。", "不是連續三十天，是你回來了三十次。我覺得後面這種更厲害。"),
        listOf("想一件這段時間自己做到的事", "吃點甜的或喝杯喜歡的", "跟島上的某個人說聲嗨"), "ev_cake", 500, 3,
    )
    private val birdWeek = IslandEvent(
        "birdweek", "春天賞鳥週", "bird", "#7CC97E", "霖蘅",
        listOf("鳥來得比我早，我已經站了一會兒。", "看到一隻就好，聽到也算。不知道名字的，我們先叫牠「那位」。"),
        listOf("聽見一種鳥叫，不用知道是誰", "在手札收進一種鳥，看影片認的也算", "畫一隻圓圓的鳥，三條線就好"), "ev_birdhouse", 300, 2, "4/10～4/24",
    )
    private val iceFest = IslandEvent(
        "icefest", "夏天冰品祭", "popsicle", "#66CFE0", "摩爾國王",
        listOf("朕宣布，今天起全國吃冰。", "大臣說冰會融化。朕說，所以要快。", "不想出門的人，在家喝冰水也算參加。朕准了。"),
        listOf("吃一口冰的東西", "把冰水放在手邊，喝完一半", "在最涼的地方躺十分鐘"), "ev_icecart", 300, 2, "7/10～7/31",
    )
    private val osmanthus = IslandEvent(
        "osmanthus", "秋天桂花祭", "flower", "#F2B23A", "霖蘅",
        listOf("桂花開了。先聞到，才找到，每年都一樣。", "我撿了一碗，挑掉葉子之後剩半碗。半碗也夠兩個人喝。"),
        listOf("聞一個喜歡的味道，聞久一點", "泡一杯熱的，或買一杯熱的", "把一片落葉夾進書裡，拍下來也算"), "ev_osmanthus", 300, 2, "10/1～10/15",
    )
    private val snowTea = IslandEvent(
        "snowtea", "冬天雪夜茶會", "snow", "#8BB9E8", "艾洛",
        listOf("外面在下雪。校長小姐泡了一大壺，杯子多放了一個，是你的。", "不用帶東西來，也不用講很多話，坐著就好。", "國王也來了。他帶了椅子，因為他覺得我們的椅子太矮。"),
        listOf("泡一杯熱的，用兩隻手捧著", "關掉大燈，只留一盞小的", "跟霖蘅說一件今天的小事"), "ev_snowtea", 400, 2, "12/21～1/31",
    )
    val all = listOf(xmas, snowTea, newYear, cny, blossom, birdWeek, dragon, iceFest, moon, osmanthus, halloween, anniversary)
    private val whenText = mapOf("xmas" to "12/18～12/28", "newyear" to "12/29～1/4", "cny" to "農曆新年前後", "blossom" to "3/10～4/5", "dragon" to "端午節前後", "moon" to "中秋節前後", "halloween" to "10/20～11/1", "day30" to "來島上滿 30 天")
    fun whenOf(e: IslandEvent): String = e.whenText.ifBlank { whenText[e.id].orEmpty() }

    // 農曆節日對應的國曆日期
    private val cnyDates = mapOf(2027 to "02-06", 2028 to "01-26", 2029 to "02-13", 2030 to "02-03", 2031 to "01-23")
    private val dragonDates = mapOf(2027 to "06-09", 2028 to "05-28", 2029 to "06-16", 2030 to "06-05", 2031 to "06-24")
    private val moonDates = mapOf(2027 to "09-15", 2028 to "10-03", 2029 to "09-22", 2030 to "09-12", 2031 to "10-01")

    private fun lunar(map: Map<Int, String>, d: LocalDate, before: Long, after: Long): LocalDate? =
        map[d.year]?.let { LocalDate.parse("${d.year}-$it") }?.takeIf { !d.isBefore(it.minusDays(before)) && !d.isAfter(it.plusDays(after)) }?.plusDays(after)

    /** 今天正在進行的活動（flags 是玩家已經做過的紀錄；紀念蛋糕完成後就不再出現）。 */
    fun running(d: LocalDate, loginTotal: Int, flags: Set<String>): List<RunningEvent> = buildList {
        val y = d.year
        fun put(e: IslandEvent, key: String, until: LocalDate?) = add(RunningEvent(e, key, until))
        if (d.monthValue == 12 && d.dayOfMonth in 18..28) put(xmas, "xmas-$y", LocalDate.of(y, 12, 28))
        if (d.monthValue == 12 && d.dayOfMonth >= 29) put(newYear, "newyear-${y + 1}", LocalDate.of(y + 1, 1, 4))
        if (d.monthValue == 1 && d.dayOfMonth <= 4) put(newYear, "newyear-$y", LocalDate.of(y, 1, 4))
        lunar(cnyDates, d, 4, 7)?.let { put(cny, "cny-$y", it) }
        if (d.monthValue == 3 && d.dayOfMonth >= 10 || d.monthValue == 4 && d.dayOfMonth <= 5) put(blossom, "blossom-$y", LocalDate.of(y, 4, 5))
        lunar(dragonDates, d, 5, 3)?.let { put(dragon, "dragon-$y", it) }
        lunar(moonDates, d, 6, 3)?.let { put(moon, "moon-$y", it) }
        if (d.monthValue == 10 && d.dayOfMonth >= 20 || d.monthValue == 11 && d.dayOfMonth == 1) put(halloween, "halloween-$y", LocalDate.of(y, 11, 1))
        if (d.monthValue == 4 && d.dayOfMonth in 10..24) put(birdWeek, "birdweek-$y", LocalDate.of(y, 4, 24))
        if (d.monthValue == 7 && d.dayOfMonth >= 10) put(iceFest, "icefest-$y", LocalDate.of(y, 7, 31))
        if (d.monthValue == 10 && d.dayOfMonth <= 15) put(osmanthus, "osmanthus-$y", LocalDate.of(y, 10, 15))
        if (d.monthValue == 12 && d.dayOfMonth >= 21) put(snowTea, "snowtea-${y + 1}", LocalDate.of(y + 1, 1, 31))
        if (d.monthValue == 1) put(snowTea, "snowtea-$y", LocalDate.of(y, 1, 31))
        if (loginTotal >= 30 && "day30:done" !in flags) put(anniversary, "day30", null)
        // 在紀念屋點了「現在玩」的
        flags.filter { it.startsWith("play:") }.forEach { f -> all.firstOrNull { it.id == f.removePrefix("play:") }?.let { if ("${it.id}-replay:done" !in flags) put(it, "${it.id}-replay", null) } }
    }
}
