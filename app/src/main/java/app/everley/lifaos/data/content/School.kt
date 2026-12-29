// File: app/src/main/java/app/everley/lifaos/data/content/School.kt
package app.everley.lifaos.data.content

import java.time.LocalDate

/**
 * 學校這一層：選課手冊、課綱的週次、作業、申論題、老師同學、社團。
 * 課文本身還是 Academy.Course，所以上課、複習、錯題本都用同一套。
 * 一門課的檔案多了三種行：@ 每週主題、% 作業、& 申論題（題目|範文|評分標準）。
 */
object School {
    /** 期中期末照這個順序，一晚一科 */
    val SPRING = listOf("guowen", "alg2", "bio", "world", "eng11")
    val FALL = listOf("guowen2", "precalc", "chem", "civics", "eng12")
    /** 春季結束之後看到的就是秋季的五門；過完年再換回來 */
    fun autumn(d: LocalDate): Boolean = d.year >= 2027 && d.monthValue * 100 + d.dayOfMonth >= 607
    fun core(d: LocalDate): List<String> = if (autumn(d)) FALL else SPRING
    /** 這學期的五門 */
    val CORE: List<String> get() = core(app.everley.lifaos.util.TimeUtil.today())
    val CORES = SPRING + FALL
    val ELECT_SPRING = listOf("chardes", "tarotsym", "occhist", "compmyth", "wonder", "filmst", "cwrite", "gamedes")
    /** 秋季才開的 */
    val LATER = listOf("psych", "animal", "micro", "startup")
    val ELECT = ELECT_SPRING + LATER
    fun elect(d: LocalDate): List<String> = if (autumn(d)) LATER + ELECT_SPRING else ELECT_SPRING
    fun hs(id: String): Boolean = id in CORES || id in ELECT
    const val GRADUATE = 24

    class Week(val n: Int, val zh: String, val en: String)
    class Frq(val lesson: String, val q: String, val model: String, val rubric: List<String>)
    class Task(val course: String, val n: Int, val week: Int, val type: String, val zh: String, val en: String, val body: String, val rubric: List<String>) {
        val id: String get() = "$course-hw$n"
        /** 論文、實驗、作品：算在另外一格 */
        val big: Boolean get() = type in setOf("draft", "final", "lab", "dbq", "model", "essay", "paper", "design", "sheet", "story", "map", "proto", "retell")
        val icon: String get() = when (type) { "lab" -> "leaf"; "pset", "model" -> "calc"; "design", "sheet", "sketch", "colour" -> "palette"; "map" -> "globe"; "log" -> "companion"; "look" -> "cards"; "cut" -> "image"; "break", "proto" -> "gamepad"; else -> "feather" }
        val visual: Boolean get() = type in setOf("design", "sheet", "sketch", "colour", "map", "lab", "pset", "model", "proto")
        /** 每科的交件日錯開，不會全部擠在星期日：數學四、國文五、生物六、歷史日、英文下週一、選修下週三。當天晚上都算準時 */
        fun due(t: Campus.Term): LocalDate? = Campus.monday(t, week)?.plusDays(when (CORES.indexOf(course).let { if (it < 0) -1 else it % 5 }) { 1 -> 3L; 0 -> 4L; 2 -> 5L; 3 -> 6L; 4 -> 7L; else -> if (course == Campus.electives(t.from).first) 9L else 8L })?.let { d -> var x = d; while (Campus.holiday(x) != null || Campus.around(x).any { it.kind == "exam" && it.on(x) }) x = x.plusDays(1); x }
    }
    class Extra(val weeks: List<Week>, val tasks: List<Task>, val frqs: List<Frq>)
    private val memo = HashMap<String, Extra>()
    fun extra(id: String): Extra = synchronized(memo) { memo.getOrPut(id) { read(id) } }
    private fun read(id: String): Extra {
        val w = ArrayList<Week>(); val t = ArrayList<Task>(); val f = ArrayList<Frq>(); var n = 0
        if (hs(id)) Academy.raw(id).lineSequence().forEach { l ->
            when {
                l.startsWith("=") -> n++
                l.startsWith("@") -> l.drop(1).split('|').let { w += Week(it[0].toInt(), it[1], it[2]) }
                l.startsWith("%") -> l.drop(1).split('|').let { a -> t += Task(id, t.size + 1, a[0].toInt(), a[1], a[2], a[3], a[4], a[5].split(';')) }
                l.startsWith("&") -> l.drop(1).split('|').let { a -> f += Frq("$id-$n", a[0], a[1], a[2].split(';')) }
            }
        }
        return Extra(w, t, f)
    }
    fun task(id: String): Task? = extra(id.substringBefore("-hw")).tasks.firstOrNull { it.id == id }

    // ── 人 ──
    class Person(val kind: Char, val id: String, val zh: String, val en: String, val icon: String, val color: String, val of: List<String>, val hours: String, val about: String, val aboutEn: String, val says: List<String>, val saysEn: List<String>) {
        fun line(seed: Long): Pair<String, String> { val i = Math.floorMod(seed, says.size.toLong()).toInt(); return says[i] to saysEn.getOrElse(i) { "" } }
        val short: String get() = zh.substringBefore('・').substringBefore(' ')
    }
    /** 校園的地方：地圖上看得到，點了就去；[who] 是常在那裡的人 */
    class Place(val zh: String, val en: String, val icon: String, val x: Float, val y: Float, val route: String, val who: List<String>, val note: String, val noteEn: String, /** 她在這些地方的時候也算在這裡 */ val also: List<String> = emptyList())
    val places: List<Place> = listOf(
        Place("教室大樓", "Main Hall", "school", 0.50f, 0.34f, "academy", listOf("thorne", "vale", "lind", "shen", "morrow"), "晚上六點開始上課，走廊的燈比月亮早亮。", "Classes start at six. The corridor lights beat the moon.", listOf("教室", "大教室", "走廊", "綠蔭禮儀學堂", "學院")),
        Place("圖書館", "Library", "book", 0.24f, 0.27f, "books", listOf("ivy", "rosalind", "thorne"), "三層樓。安靜的在三樓，會笑出聲的在一樓。", "Three floors. Silent on three, giggling on one.", listOf("圖書館三樓")),
        Place("溫室", "Greenhouse", "leaf", 0.78f, 0.52f, "academy/bio", listOf("fenn", "milo", "benji"), "二十四度。薄荷有逃跑的前科。", "Twenty-four degrees. The mint has a record of escaping."),
        Place("舊鐘樓", "Old Bell Tower", "clock", 0.55f, 0.14f, "academy/tarotsym", listOf("rowe", "ivy"), "神秘學在樓下上課，樓上住著一隻貓頭鷹。", "Occult classes below; an owl lives above.", listOf("鐘樓")),
        Place("屋頂天文台", "Observatory", "star", 0.84f, 0.15f, "academy/clubs", listOf("priya"), "二百一十四階。上去以後，沒有人會先說話。", "Two hundred and fourteen steps. No one speaks first.", listOf("屋頂")),
        Place("畫室", "Studio", "palette", 0.22f, 0.50f, "academy/chardes", listOf("marchetti", "emil"), "地板上有四十年的顏料。", "Forty years of paint on the floor."),
        Place("河邊教室", "Riverside Room", "door", 0.80f, 0.32f, "academy/wonder", listOf("halloway", "rosalind"), "沒有課桌，只有墊子和一條河。", "No desks. Cushions, and a river.", listOf("湖邊", "河邊")),
        Place("遊戲櫃", "Game Shelf", "gamepad", 0.46f, 0.56f, "academy/gamedes", listOf("okafor", "kai"), "桌遊可以借回宿舍，骰子不行，它們會迷路。", "Borrow the games, not the dice. They get lost."),
        Place("社團小屋", "Club House", "flag", 0.68f, 0.70f, "academy/clubs", listOf("noor", "lucia", "arthur", "juno", "sato"), "十四個社團共用一個茶壺。", "Fourteen clubs share one teapot."),
        Place("禮堂", "Great Hall", "star", 0.28f, 0.72f, "academy/exams", listOf("theo"), "考試在這裡，舞會也在這裡。", "Exams happen here. So do the balls.", listOf("禮堂門口")),
        Place("導師室", "Adviser", "cup", 0.42f, 0.86f, "academy/life", listOf("lowell"), "門開著就可以進去，不用先想好要說什麼。", "If the door is open, come in. You needn't know what to say."),
        Place("宿舍", "Dorm", "sofa", 0.66f, 0.88f, "room", emptyList(), "你的房間在這裡，窗戶看得到鐘樓。", "Your room. The window looks at the bell tower."),
    )
    val people: List<Person> by lazy { Academy.raw("people").lineSequence().filter { it.isNotBlank() && !it.startsWith("#") }.map { l -> l.split('|').let { a -> Person(a[0][0], a[1], a[2], a[3], a[4], a[5], a[6].split(','), a[7], a[8], a[9], a[10].split('；'), a[11].split(';').map { it.trim() }) } }.toList() }
    val teachers: List<Person> get() = people.filter { it.kind == 'T' }
    val adviser: Person get() = people.first { it.kind == 'A' }
    val mates: List<Person> get() = people.filter { it.kind == 'S' }
    fun teacher(course: String): Person? = teachers.firstOrNull { course in it.of }

    // ── 社團 ──
    val clubs: List<Campus.Club> by lazy {
        val out = ArrayList<Campus.Club>(); var h: List<String>? = null; val w = ArrayList<Pair<String, String>>()
        fun flush() { h?.let { a -> out += Campus.Club(a[0], a[1], a[2], a[3], a[4], w.toList(), a[5], a[6], a[7]) }; w.clear() }
        Academy.raw("clubs").lineSequence().forEach { l -> if (l.startsWith("=")) { flush(); h = l.drop(1).split('|') } else if (l.isNotBlank() && !l.startsWith("#")) l.split('|').let { w += it[0] to it.getOrElse(1) { "" } } }
        flush(); out
    }

    // ── 難度 ──
    /** 0 標準、1 榮譽、2 大學先修 */
    val LEVELS = listOf("標準" to "Standard", "榮譽" to "Honors", "大學先修" to "College Prep")
    @Volatile var levels: Map<String, Int> = emptyMap()
    fun level(course: String): Int = if (hs(course)) levels[course] ?: 0 else 2
}
