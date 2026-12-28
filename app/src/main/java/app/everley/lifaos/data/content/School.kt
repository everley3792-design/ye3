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
    val CORE = listOf("guowen", "alg2", "bio", "world", "eng11")
    val ELECT = listOf("chardes", "tarotsym", "occhist", "compmyth", "wonder", "filmst", "cwrite", "gamedes")
    /** 秋季才開的 */
    val LATER = listOf("心理學導論" to "Introduction to Psychology", "動物行為與保育" to "Animal Behaviour & Conservation", "個體經濟學" to "Microeconomics", "創業與行銷" to "Entrepreneurship & Marketing")
    fun hs(id: String): Boolean = id in CORE || id in ELECT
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
        fun due(t: Campus.Term): LocalDate? = Campus.weeks(t).getOrNull(week - 1)?.plusDays(when (course) { "alg2" -> 3L; "guowen" -> 4L; "bio" -> 5L; "world" -> 6L; "eng11" -> 7L; else -> if (course == Campus.elective.first) 9L else 8L })?.let { d -> var x = d; while (Campus.holiday(x) != null || Campus.around(x).any { it.kind == "exam" && it.on(x) }) x = x.plusDays(1); x }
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
