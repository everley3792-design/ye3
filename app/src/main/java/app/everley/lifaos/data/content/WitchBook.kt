// File: app/src/main/java/app/everley/lifaos/data/content/WitchBook.kt
package app.everley.lifaos.data.content

import java.time.LocalDate

/** 巫術書（assets/witch.txt）：六十五個配方、四十九種材料，加上原本的十六個。全部自己寫的；毛孩安全的說明查過來源。 */
object WitchBook {
    /** [pet] 0 放心、1 小心、2 對毛孩危險 */
    class Mat(val id: String, val name: String, val icon: String, val about: String, val pet: Int, val note: String)
    /** [go] 這一步要做的動作：stir knot fire breath write hold tap waitN */
    class Step(val text: String, val go: String = "") { val wait: Int get() = go.removePrefix("wait").toIntOrNull() ?: 0 }
    class Spell(val id: String, val aim: String, val name: String, val icon: String, val mats: List<String>, val steps: List<Step>, val say: String, val moon: String = "any", val need: String = "", val warn: String = "", val mine: Boolean = false)
    val AIMS = listOf("保護" to "shield", "淨化" to "soap", "好眠" to "sleep", "靈感" to "bulb", "金錢" to "bells", "關係" to "heart", "送走" to "wind")
    @Volatile var source: (() -> String)? = null
    private val raw: Pair<List<Mat>, List<Spell>> by lazy { runCatching { parse(source!!()) }.getOrDefault(emptyList<Mat>() to emptyList()) }
    val mats: List<Mat> get() = raw.first
    val byMat: Map<String, Mat> by lazy { mats.associateBy { it.id } }
    fun step(s: String): Step { val i = s.lastIndexOf('~'); return if (i < 0) Step(s.trim()) else Step(s.substring(0, i).trim(), s.substring(i + 1).trim()) }
    fun parse(s: String): Pair<List<Mat>, List<Spell>> {
        val m = ArrayList<Mat>(); val l = ArrayList<Spell>(); var k = ""
        s.lines().forEach { x -> if (x.startsWith("#")) k = x.drop(1).trim() else if (x.isNotBlank()) { val a = x.split('|'); if (k == "mats" && a.size >= 6) m += Mat(a[0], a[1], a[2], a[3], a[4].toInt(), a[5]) else if (k == "spells" && a.size >= 8) l += Spell(a[0], a[1], a[2], a[3], a[4].split(','), a[5].split(';').map { step(it) }, a[6], a[7]) } }
        return m to l
    }
    /** 原本的十六個配方也放進來 */
    private val OLD = mapOf(
        "water" to ("淨化" to "water,window"), "salt" to ("保護" to "salt"), "name" to ("保護" to "paper,pen"), "bay" to ("靈感" to "bay,pen,book"), "tea" to ("靈感" to "tea,spoon"), "mirror" to ("淨化" to "mirror,cloth"), "coin" to ("金錢" to "coin"), "thread" to ("靈感" to "thread"),
        "candle" to ("靈感" to "candle"), "orange" to ("淨化" to "orange"), "wash" to ("送走" to "soap,water"), "crystal" to ("保護" to "stone"), "bell" to ("淨化" to "bell"), "letter" to ("關係" to "paper,pen"), "window" to ("淨化" to "window"), "bread" to ("金錢" to "bowl"),
    )
    val spells: List<Spell> by lazy { raw.second + SpellBook.all.map { s -> val (a, n) = OLD[s.id] ?: ("保護" to ""); Spell(s.id, a, s.name, s.icon, n.split(',').filter { it.isNotBlank() }, s.steps.map { t -> Step(t, when { "攪" in t -> "stir"; "結：" in t -> "knot"; "火一分鐘" in t || "點起來" in t -> "fire"; "寫下" in t || "寫一" in t -> "write"; "搖" in t -> "tap"; "握" in t -> "hold"; else -> "" }) }, s.say, need = s.need, warn = s.warn) } }

    /** 毛孩危險的材料可以換成什麼 */
    val SWAP = mapOf("salt" to "一顆石頭或一句話", "bay" to "一片撿來的乾樹葉", "thread" to "一條寬鞋帶", "candle" to "畫面上的火或小燈", "orange" to "黃色的紙", "lavender" to "乾的百里香或紫色的布", "chamomile" to "乾的羅勒或黃色的紙", "mint" to "新鮮的迷迭香", "garlic" to "一張寫著「請回」的紙", "eucalyptus" to "開窗", "oil" to "新鮮的迷迭香，搓一搓就有味道", "ribbon" to "紙條")

    // ───────── 巫曆 ─────────
    class Planet(val day: String, val name: String, val color: String, val about: String, val aim: String)
    /** 星期一開始 */
    val PLANETS = listOf(
        Planet("一", "月亮", "#CFE4F7", "感覺、夢、家裡的事", "好眠"), Planet("二", "火星", "#F7A48B", "開始、勇氣、把話說出口", "保護"), Planet("三", "水星", "#F7E6B5", "寫字、學習、傳訊息", "靈感"),
        Planet("四", "木星", "#C9BDF0", "長大、錢、好運", "金錢"), Planet("五", "金星", "#F7C9D9", "愛、美、畫畫", "關係"), Planet("六", "土星", "#B9B2A3", "界線、收尾、整理", "送走"), Planet("日", "太陽", "#FFD977", "精神、看見自己", "淨化"),
    )
    fun planet(d: LocalDate) = PLANETS[d.dayOfWeek.value - 1]
    /** 今天適合的：月相對得上的優先，再看星期；同一天每次看都一樣 */
    fun today(d: LocalDate, moon: String, have: Set<String>, low: Boolean, pets: Boolean): List<Spell> {
        val aim = planet(d).aim
        fun score(s: Spell): Double = (if (s.moon == moon) 3.0 else if (s.moon != "any") -3.0 else 0.0) + (if (s.aim == aim) 2.0 else 0.0) + (if (s.mats.all { it in have || it in FREE }) 1.5 else 0.0) + (if (low && s.steps.size > 3) -2.0 else 0.0) + (if (pets && s.mats.any { (byMat[it]?.pet ?: 0) == 2 }) -1.2 else 0.0) + Math.floorMod((s.id.hashCode() * 31L + d.toEpochDay() * 977).hashCode(), 100) / 60.0
        return spells.sortedByDescending { score(it) }.distinctBy { it.aim }.take(3)
    }
    /** 每個家都有的 */
    val FREE = setOf("water", "paper", "pen", "window", "phone", "cup", "cloth", "soap", "pillow", "sock", "bowl", "spoon", "book", "mirror", "key", "lamp", "ice")

    // ───────── 盧恩 ─────────
    /** [draw] 是線段：x1,y1,x2,y2，座標 0～10 */
    class Rune(val name: String, val word: String, val up: String, val down: String, val draw: String)
    val RUNES = listOf(
        Rune("Fehu", "牛群", "手上已經有的東西，比你以為的多。", "先數一次，不急著花。", "3,0,3,10 3,5,8,2 3,7,8,4"), Rune("Uruz", "野牛", "力氣回來了一點，先用在身體上。", "累是真的，不用硬撐。", "2,10,2,0 2,0,8,3 8,3,8,10"), Rune("Thurisaz", "刺", "門口有刺，是在保護你。", "先退一步，看清楚是誰的刺。", "3,0,3,10 3,3,7,5 7,5,3,7"),
        Rune("Ansuz", "聲音", "有人要跟你說話，也可能是你自己。", "這句話還沒聽懂，先不要回。", "3,0,3,10 3,0,8,3 3,3,8,6"), Rune("Raidho", "旅程", "往前一小段路就好。", "計畫會改，路還在。", "3,0,3,10 3,0,7,2.5 7,2.5,3,5 3,5,8,10"), Rune("Kenaz", "火把", "你看得見下一步了。", "光先留給自己。", "7,1,3,5 3,5,7,9"),
        Rune("Gebo", "禮物", "給和收一樣重。", "收下就好，不用馬上還。", "1,1,9,9 9,1,1,9"), Rune("Wunjo", "開心", "小小的開心也算。", "它晚一點到，沒有迷路。", "3,0,3,10 3,0,8,2.5 8,2.5,3,5"), Rune("Hagalaz", "冰雹", "下完就停了，先躲進來。", "", "2,0,2,10 8,0,8,10 2,4,8,6"),
        Rune("Nauthiz", "需要", "說出你需要什麼，這不丟臉。", "缺的東西，也許不是你想的那個。", "5,0,5,10 2.5,3.5,7.5,6.5"), Rune("Isa", "冰", "停住也是一種動作。", "", "5,0,5,10"), Rune("Jera", "收成", "時間到了就會熟。", "", "5,1,2,4 2,4,5,7 5,3,8,6 8,6,5,9"),
        Rune("Eihwaz", "紫杉", "你比看起來更撐得住。", "", "5,0,5,10 5,0,8,3 5,10,2,7"), Rune("Perthro", "籤筒", "還有你不知道的事，那也可能是好事。", "先不要偷看答案。", "3,0,3,10 3,0,6,3 6,3,8,1 3,10,6,7 6,7,8,9"), Rune("Algiz", "麋鹿", "有東西擋在你前面，是好的那種。", "該拿的外套要拿。", "5,0,5,10 5,5,1.5,1 5,5,8.5,1"),
        Rune("Sowilo", "太陽", "方向對了。", "", "7,0,3,4 3,4,7,6 7,6,3,10"), Rune("Tiwaz", "箭", "做你覺得公平的那件事。", "公平也包括對自己。", "5,0,5,10 5,0,1.5,3.5 5,0,8.5,3.5"), Rune("Berkano", "樺樹", "新的正在長，先不要挖出來看。", "慢一點長，根比較深。", "3,0,3,10 3,0,7,2.5 7,2.5,3,5 3,5,7,7.5 7,7.5,3,10"),
        Rune("Ehwaz", "馬", "和你一起走的，正在配合你的步伐。", "先對一下方向。", "2,10,2,0 8,10,8,0 2,0,5,3 5,3,8,0"), Rune("Mannaz", "人", "找一個人說說看。", "先跟自己和好。", "2,10,2,0 8,10,8,0 2,0,8,4 8,0,2,4"), Rune("Laguz", "水", "跟著感覺流一下。", "先回到岸上，站穩。", "3,0,3,10 3,0,7,3.5"),
        Rune("Ingwaz", "種子", "裡面準備好了。", "", "5,1,1.5,5 1.5,5,5,9 5,9,8.5,5 8.5,5,5,1"), Rune("Dagaz", "天亮", "天要亮了，你已經醒著。", "", "2,1,2,9 8,1,8,9 2,1,8,9 8,1,2,9"), Rune("Othala", "家", "回到讓你像自己的地方。", "家也可以重新選。", "5,0,1.5,3.5 1.5,3.5,8,10 5,0,8.5,3.5 8.5,3.5,2,10"),
    )
    /** 茶葉裡看得到的樣子 */
    val LEAVES = listOf("鳥" to "有消息在路上。", "船" to "可以離開一下，也回得來。", "鑰匙" to "有一扇門你忘了可以開。", "山" to "看起來很大，走進去是一步一步的。", "心" to "有人想到你。", "貓" to "你的直覺今天很準。", "樹" to "根比你想的深。", "月亮" to "先不用做決定，等它變圓。", "圓" to "快要完成一件事了。", "十字路" to "兩條都可以，選比較好走的。", "羽毛" to "這件事比你拿著的輕。", "魚" to "錢或靈感，會游過來。", "花" to "有東西開了，去看一下。", "手" to "可以請人幫忙。", "星星" to "你許過的那個，還算數。", "蛇" to "換一層皮的時候會癢，忍一下。", "傘" to "有人幫你留了位子。", "字母" to "想一個名字開頭是它的人。", "雲" to "還沒成形，先不要抓。", "門" to "敲敲看。")
}
