// File: app/src/main/java/app/everley/lifaos/data/content/WorldBook.kt
package app.everley.lifaos.data.content

import kotlin.math.hypot
import kotlin.random.Random

/** OC 和世界觀：百科的分類、性格軸、訪問題目、產生器，還有解讀 [[連結]] 的小工具。 */
object WorldBook {
    class Kind(val id: String, val name: String, val icon: String, val ask: List<String>)
    val kinds = listOf(
        Kind("place", "地點", "pin", listOf("聞起來像什麼", "誰住在這裡", "最近發生的事", "不能做的事")), Kind("race", "種族", "leaf", listOf("長什麼樣子", "壽命和成長", "習慣和禮儀", "別人對他們的誤會")),
        Kind("group", "勢力", "flag", listOf("想要什麼", "誰說了算", "怎麼加入", "敵人和朋友")), Kind("past", "歷史", "scroll", listOf("發生了什麼", "誰記得", "誰假裝忘了", "留下了什麼")),
        Kind("time", "曆法", "calendar", listOf("一年有幾個月", "一天怎麼算", "節日", "季節的名字")), Kind("word", "詞彙", "quote", listOf("意思", "怎麼唸", "什麼時候用", "例句")),
        Kind("rule", "規則", "wand", listOf("怎麼運作", "代價", "做不到的事", "例外")), Kind("item", "物品", "gem", listOf("樣子", "從哪裡來", "誰拿著", "有什麼用")),
    )
    fun kind(id: String) = kinds.firstOrNull { it.id == id } ?: kinds[0]

    /** 性格軸：左右兩邊都沒有比較好 */
    val axes = listOf("安靜" to "熱鬧", "想清楚再做" to "先做再說", "相信別人" to "先觀察", "心軟" to "堅定", "喜歡熟悉的" to "喜歡新的", "藏起來" to "寫在臉上", "照規矩" to "自己來", "現實" to "做夢")

    /** 圖鑑裡的 [[名字]]：找出所有連結 */
    val LINK = Regex("\\[\\[([^\\[\\]|]{1,40})(?:\\|([^\\[\\]]{1,40}))?]]")
    fun links(t: String): List<String> = LINK.findAll(t).map { it.groupValues[1].trim() }.distinct().toList()
    /** 切成一段一段：文字，或連結（顯示的字、指到誰） */
    fun cut(t: String): List<Pair<String, String?>> { val o = ArrayList<Pair<String, String?>>(); var at = 0; for (m in LINK.findAll(t)) { if (m.range.first > at) o += t.substring(at, m.range.first) to null; o += m.groupValues[2].ifBlank { m.groupValues[1] }.trim() to m.groupValues[1].trim(); at = m.range.last + 1 }; if (at < t.length) o += t.substring(at) to null; return o }

    val questions = listOf(
        "你早上醒來第一件事是什麼？", "你最常說的謊是哪一句？", "有人把最後一塊蛋糕留給你，你會怎麼做？", "你的口袋裡現在有什麼？", "你怕別人發現你的哪一件事？", "哪一種天氣讓你想起一個人？", "你上一次大笑是因為什麼？", "如果可以跟十歲的自己說一句話？", "你收過最好的禮物是什麼？", "你討厭別人碰你的什麼？",
        "你睡不著的時候在想什麼？", "你怎麼跟別人和好？", "有一扇門你一直沒有打開，裡面是什麼？", "你最喜歡自己身上的哪裡？", "誰叫你的名字，你會立刻回頭？", "你丟掉過什麼，後來後悔了？", "一天只能說十個字，你會說哪十個？", "你煮得最好的一道菜？", "你相信命運嗎？為什麼？", "你最珍惜的東西，看起來值多少錢？",
        "你在人群裡會站在哪裡？", "有人哭了，你會先做什麼？", "你最不擅長的是什麼？誰知道這件事？", "你家的味道是什麼？", "你想要被怎麼記得？", "你最後一次道歉是跟誰？", "你會為了什麼事情破例？", "你的房間最亂的角落在哪裡？", "聽到自己的名字，你會想到什麼顏色？", "你跟自己的倒影說過話嗎？",
        "你做過最勇敢的事，有人看見嗎？", "你最想去、但一直沒去的地方？", "你有什麼小動作，自己都沒發現？", "如果明天放假，你會做什麼？", "你覺得愛是一種什麼感覺？", "你聽過最傷人的一句話？你現在怎麼看它？", "你願意跟誰交換一天？", "你在什麼時候會突然安靜？", "你最常借給別人什麼？", "你的敵人說你的好話，會說哪一句？",
        "你小時候相信過什麼奇怪的事？", "有一封信沒有寄出去，是寫給誰的？", "你會怎麼佈置自己的生日？", "誰教會你現在最厲害的那件事？", "你在什麼地方睡得最好？", "你怎麼知道自己累了？", "有一種聲音會讓你停下來，是什麼？", "你覺得自己像哪一種動物？別人覺得呢？", "你有沒有原諒過一個沒有道歉的人？", "故事結束的那天，你想在哪裡？",
        "你下雨天會帶傘嗎？會幫誰撐？", "你數過最多的東西是什麼？", "你的筆跡長什麼樣子？", "有人跟你告白，你的第一個反應？", "你最怕吃到什麼？", "如果你的作者聽得見，你想跟他說什麼？", "你家鄉的星星比較多還是比較少？", "你養過什麼活的東西？", "你會修理什麼？", "你唱歌給誰聽過？",
    )

    // ───────── 產生器 ─────────
    private val A = listOf("星", "霧", "灰", "銀", "苔", "潮", "燈", "鐘", "雪", "鹿", "鏡", "霜", "茶", "月", "羽", "石", "雲", "鹽", "暮", "霞"); private val B = listOf("落", "眠", "迴", "渡", "棲", "沉", "聲", "織", "歸", "守"); private val C = listOf("谷", "港", "鎮", "丘", "塔", "灣", "森", "橋", "井", "原", "庭", "巷")
    private val syl = listOf("艾", "洛", "薇", "伊", "諾", "芙", "蘭", "希", "米", "拉", "維", "奧", "雷", "妮", "卡", "莉", "席", "恩", "塔", "璐", "菲", "索", "克", "雅", "尤", "拜", "溫", "德", "琳", "瑟")
    private val herb = listOf("會發光的", "只在下雨天醒來的", "把影子存在瓶子裡的", "用鈴鐺說話的", "住在樹裡面的", "記得每一個夢的", "沒有名字、只有顏色的", "一生只能說一百句話的", "倒著長大的", "用眼淚澆花的")
    private val body = listOf("兔子耳朵的", "長著苔蘚的", "半透明的", "有四隻手的", "背上有小翅膀的", "像陶瓷一樣的", "毛很蓬的", "只有掌心那麼大的", "走路會留下星星的", "眼睛像玻璃珠的")
    private val want = listOf("想把一座城市搬到海邊", "想阻止春天太早來", "想找到第一個說謊的人", "想讓所有的鐘停在同一刻", "想買回自己賣掉的名字", "想證明月亮是人做的", "想保護一個還沒出生的人", "想把戰爭結束在今天")
    private val hook = listOf("可是他們的首領其實是個小孩", "可是他們欠了海一筆債", "可是每一年都有一個人不見", "可是真正的敵人在他們之中", "可是他們找錯人了", "可是答案三十年前就寫在牆上", "可是做到的那天，他們就會被忘記")
    private val rule = listOf("魔法要用一段記憶去換", "說出口的承諾會變成看得見的線", "死去的人可以寫一封信回來，只有一封", "鏡子裡的世界慢七秒", "名字被叫滿三次就會醒", "顏色是一種貨幣，紅色最貴", "所有的門在午夜會交換位置", "唱走音的歌會下雨", "影子可以借給別人，但是要在天亮前還", "誰都不能一個人過橋")
    private val stuff = listOf("一把打不開任何門的鑰匙，它會發熱", "倒水永遠倒不滿的杯子", "會自己走回主人身邊的手套", "寫錯字就會咳嗽的筆", "裝著一秒鐘的沙漏", "走到哪都指著同一個人的指南針", "還在長大的王冠", "只有哭的時候才看得見字的書")
    val makers: List<Pair<String, String>> = listOf("name" to "人名", "place" to "地名", "race" to "種族", "group" to "勢力", "rule" to "世界規則", "item" to "物品", "plot" to "一段劇情")
    fun make(k: String, r: Random = Random.Default): Pair<String, String> {
        val spot = A.random(r) + B.random(r) + C.random(r); val name = List(2 + r.nextInt(2)) { syl.random(r) }.joinToString("")
        return when (k) {
            "name" -> name + "・" + A.random(r) + C.random(r) to "姓氏的意思是「${A.random(r)}的孩子」"
            "place" -> spot to "一個${TrpgBook.pick(TrpgBook.tables.getValue("天氣"), r).substringBefore("，")}的地方。${TrpgBook.pick(TrpgBook.tables.getValue("地城房間"), r)}。"
            "race" -> A.random(r) + listOf("族", "民", "裔", "獸").random(r) to body.random(r) + herb.random(r) + "種族"
            "group" -> A.random(r) + B.random(r) + listOf("會", "商會", "騎士團", "學院", "家族", "劇團").random(r) to want.random(r) + "，" + hook.random(r) + "。"
            "rule" -> "規則" to rule.random(r) + "。"
            "item" -> "一樣東西" to stuff.random(r) + "。"
            else -> "一段劇情" to "${name}到了$spot，${want.random(r)}。那裡有一條規則：${rule.random(r)}。${hook.random(r).removePrefix("可是")}。"
        }
    }

    /** 關係圖自己排好：連在一起的靠近一點，沒關係的離遠一點。位置是 0～1。 */
    class Springs(val ids: List<String>, private val ties: List<Pair<String, String>>, start: Map<String, Pair<Float, Float>>) {
        val x = FloatArray(ids.size) { start[ids[it]]?.first ?: Random.nextFloat() }; val y = FloatArray(ids.size) { start[ids[it]]?.second ?: Random.nextFloat() }; private val vx = FloatArray(ids.size); private val vy = FloatArray(ids.size); private val ix = ids.withIndex().associate { it.value to it.index }
        fun step(dt: Float): Float {
            val n = ids.size; val fx = FloatArray(n); val fy = FloatArray(n)
            for (i in 0 until n) { for (j in i + 1 until n) { var dx = x[i] - x[j]; var dy = (y[i] - y[j]) * 1.15f; val d = hypot(dx, dy).coerceAtLeast(0.02f); val f = 0.055f / (d * d); dx /= d; dy /= d; fx[i] += dx * f; fy[i] += dy * f; fx[j] -= dx * f; fy[j] -= dy * f }; fx[i] += (0.5f - x[i]) * 2.2f; fy[i] += (0.48f - y[i]) * 2.2f }
            for ((a, b) in ties) { val i = ix[a] ?: continue; val j = ix[b] ?: continue; val dx = x[j] - x[i]; val dy = y[j] - y[i]; val d = hypot(dx, dy).coerceAtLeast(0.01f); val f = (d - 0.27f) * 9f; fx[i] += dx / d * f; fy[i] += dy / d * f; fx[j] -= dx / d * f; fy[j] -= dy / d * f }
            var e = 0f; for (i in 0 until n) { vx[i] = (vx[i] + fx[i] * dt) * 0.9f; vy[i] = (vy[i] + fy[i] * dt) * 0.9f; x[i] = (x[i] + vx[i] * dt).coerceIn(0.1f, 0.9f); y[i] = (y[i] + vy[i] * dt).coerceIn(0.09f, 0.86f); e += vx[i] * vx[i] + vy[i] * vy[i] }; return e / n.coerceAtLeast(1)
        }
    }
}
