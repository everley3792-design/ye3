// File: app/src/main/java/app/everley/lifaos/data/content/Academy.kt
package app.everley.lifaos.data.content

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** 學院的課本（assets/academy）。課文、關鍵詞、作業、小考都自己寫的；圖片是芝加哥藝術博物館的公版收藏。 */
object Academy {
    class Ask(val q: String, val picks: List<String>, val right: Int, val why: String)
    class Term(val zh: String, val en: String)
    class Lesson(val course: String, val n: Int, val unit: String, val unitEn: String, val zh: String, val en: String, val art: String, val book: String, val text: List<String>, val eng: String, val terms: List<Term>, val task: String, val asks: List<Ask>) {
        val id: String get() = "$course-$n"
        /** 這一課全部的題目：課本的小考、題庫，再加上從關鍵詞長出來的中英對照 */
        val all: List<Ask> by lazy {
            fun en(t: Term) = if (t.zh.any { it in 'a'..'z' }) t.zh else t.en
            fun zh(t: Term) = if (t.zh.any { it in 'a'..'z' }) t.en else t.zh
            val mates = Academy.course(course)?.lessons.orEmpty().flatMap { it.terms }.filter { en(it).isNotBlank() && zh(it).isNotBlank() }.distinctBy { zh(it) }.distinctBy { en(it) }; val word = track(course) == "eng"
            asks + bank[id].orEmpty() + terms.filter { en(it).isNotBlank() && zh(it).isNotBlank() }.take(3).mapNotNull { t -> val o = mates.filter { en(it) != en(t) && zh(it) != zh(t) }.sortedBy { (en(it) + en(t)).hashCode() }.take(2); if (o.size < 2) null else if (word) Ask("「${en(t)}」的意思是？", listOf(zh(t)) + o.map { zh(it) }, 0, "${en(t)}：${zh(t)}") else Ask("「${zh(t)}」的英文是？", listOf(en(t)) + o.map { en(it) }, 0, "${en(t)}：${zh(t)}") }
        }
        val minutes: Int get() = (text.sumOf { it.length } / 55 + 12).coerceIn(15, 45)
    }
    /** track：ged 高中學力、eng 英文、art 藝術、craft 神秘學、biz 商業 */
    class Course(val id: String, val zh: String, val en: String, val icon: String, val color: String, val track: String, val about: String, val aboutEn: String, val lessons: List<Lesson>)
    class Art(val id: String, val zh: String, val en: String, val byZh: String, val by: String, val year: String, val ref: String) { val uri: String get() = "art:gal/$id" }
    /** kind：book 公版書、pdf 課本、pod 播客、web 網頁 */
    class Source(val group: String, val groupEn: String, val kind: String, val id: String, val title: String, val by: String, val level: String, val url: String) {
        val link: String get() = if (url.startsWith("gut:")) "https://www.gutenberg.org/ebooks/${url.drop(4)}.epub3.images" else url
        val page: String get() = if (url.startsWith("gut:")) "https://www.gutenberg.org/ebooks/${url.drop(4)}" else url
    }

    /** 用到的時候才讀，開 App 不用等它 */
    @Volatile var source: ((String) -> String)? = null
    private val FILES = listOf("math", "chinese", "science", "social", "lit", "write", "speak", "drawing", "design", "arthistory", "occult", "money", "business", "nature", "myth", "film", "game", "study")
    private fun raw(f: String): String = runCatching { source!!(f) }.getOrDefault("")

    val courses: List<Course> by lazy { FILES.mapNotNull { parse(raw(it)) } }
    private val byId by lazy { courses.associateBy { it.id } }
    private val lessonById by lazy { courses.flatMap { it.lessons }.associateBy { it.id } }
    /** 題庫（bank1、bank2）：=課的 id，下面一行一題 */
    val bank: Map<String, List<Ask>> by lazy { val m = HashMap<String, ArrayList<Ask>>(); listOf("bank1", "bank2", "bank3").forEach { f -> var cur = ""; raw(f).lines().forEach { l -> if (l.startsWith("=")) cur = l.drop(1).trim() else if (l.startsWith("?")) ask(l)?.let { m.getOrPut(cur) { ArrayList() } += it } } }; m }
    private fun track(id: String): String = byId[id]?.track.orEmpty()
    fun course(id: String): Course? = byId[id]
    fun lesson(id: String): Lesson? = lessonById[id]
    val gallery: List<Art> by lazy { raw("gallery").lines().filter { it.isNotBlank() }.map { l -> l.split('|').let { Art(it[0], it[1], it[2], it[3], it[4], it[5], it[6]) } } }
    fun art(id: String): Art? = gallery.firstOrNull { it.id == id }
    val library: List<Source> by lazy {
        var g = "" to ""; raw("library").lines().filter { it.isNotBlank() }.mapNotNull { l -> val a = l.split('|'); if (l.startsWith("#")) { g = a[1] to a[2]; null } else Source(g.first, g.second, a[0], a[1], a[2], a[3], a[4], a.drop(5).joinToString("|")) }
    }

    fun parse(raw: String): Course? {
        val l = raw.lines(); val h = l.firstOrNull { it.startsWith("#") }?.drop(1)?.split('|') ?: return null
        val out = ArrayList<Lesson>(); var unit = "" to ""
        var head: List<String>? = null; val text = ArrayList<String>(); var eng = ""; val terms = ArrayList<Term>(); var task = ""; val asks = ArrayList<Ask>()
        fun flush() {
            head?.let { a -> val extra = a.getOrElse(2) { "" }; out += Lesson(h[0], out.size + 1, unit.first, unit.second, a[0], a.getOrElse(1) { a[0] }, if (extra.startsWith("lib:")) "" else extra, extra.removePrefix("lib:").takeIf { extra.startsWith("lib:") }.orEmpty(), text.toList(), eng, terms.toList(), task, asks.toList()) }
            head = null; text.clear(); eng = ""; terms.clear(); task = ""; asks.clear()
        }
        l.drop(1).forEach { s ->
            when {
                s.isBlank() || s.startsWith("#") && !s.startsWith("##") -> Unit
                s.startsWith("##") -> { flush(); unit = s.drop(2).split('|').let { it[0] to it.getOrElse(1) { "" } } }
                s.startsWith("=") -> { flush(); head = s.drop(1).split('|') }
                s.startsWith("e:") -> eng = s.drop(2).trim()
                s.startsWith("*") -> s.drop(1).split('|').let { terms += Term(it[0], it.getOrElse(1) { "" }) }
                s.startsWith("!") -> task = s.drop(1).trim()
                s.startsWith("?") -> ask(s)?.let { asks += it }
                else -> text += s
            }
        }
        flush()
        return Course(h[0], h[1], h[2], h[3], h[4], h[5], h[6], h.getOrElse(7) { "" }, out)
    }
    /** ?題目|選項|選項|選項|對的是第幾個|為什麼 */
    fun ask(s: String): Ask? { val a = s.drop(1).split('|'); if (a.size < 5) return null; val r = a[a.size - 2].trim().toIntOrNull() ?: return null; return Ask(a[0], a.subList(1, a.size - 2), r, a.last()) }

    /** 選項打散；同一題每次打開的順序一樣，才不會一直跳 */
    fun mixed(a: Ask, seed: Int): List<Pair<String, Boolean>> = a.picks.mapIndexed { i, s -> s to (i == a.right) }.shuffled(kotlin.random.Random(a.q.hashCode() * 31 + seed))
}

/** 一節課：幾點、哪一門、第幾節。 */
class Period(val slot: Int, val from: Int, val to: Int, val course: String, val zh: String, val en: String, val note: String = "")

/** 校園的時間：課表、學期、節慶。全部用日期算出來，不用存。 */
object Campus {
    /** 週一到週五的四節晚課：難的放前兩節，第四節不燒腦。有「/」的是每週輪流 */
    private val WEEK = listOf(
        listOf("math", "chinese", "lit", "nature"), listOf("science", "gram", "arthistory", "film"), listOf("math", "social", "write", "occult"),
        listOf("science", "chinese", "speak", "design/drawing"), listOf("math", "social", "money/business", "myth"),
    )
    /** 考前總複習：前三節都是考試科目，最後一節還是留給喜歡的 */
    private val REVIEW = listOf(
        listOf("math", "chinese", "social", "nature"), listOf("science", "lit", "math", "film"), listOf("chinese", "social", "gram", "occult"),
        listOf("math", "science", "write", "design/drawing"), listOf("social", "chinese", "science", "myth"),
    )
    /** 週六早上的選修館：一週戶外寫生，一週遊戲課。想去才去 */
    fun elective(d: LocalDate): String? = if (d.dayOfWeek != DayOfWeek.SATURDAY || holiday(d) != null || breakTime(d)) null else if (Math.floorMod(ChronoUnit.WEEKS.between(LocalDate.of(2026, 12, 28), d).toInt(), 2) == 1) "drawing" else "game"
    fun breakTime(d: LocalDate): Boolean = term(d).en.let { "Break" in it || "Between" in it }
    const val MAX = 4
    val SLOTS = listOf(18 * 60 to 18 * 60 + 50, 19 * 60 to 19 * 60 + 50, 20 * 60 + 10 to 21 * 60, 21 * 60 + 10 to 22 * 60)
    /** 換課的時候可以選的 */
    val PICKS = listOf("math", "chinese", "science", "social", "lit", "write", "speak", "gram", "read", "drawing", "design", "arthistory", "occult", "nature", "myth", "film", "game", "money", "business", "exam", "self", "club", "study")

    fun name(id: String): Pair<String, String> = when (id) {
        "exam" -> "托福與雅思" to "TOEFL & IELTS"; "read" -> "英文泛讀" to "Extensive Reading"; "pod" -> "Podcast 時間" to "Podcast Hour"; "game" -> "遊戲英文" to "Games in English"; "quiz" -> "小考與週回顧" to "Weekly Quiz"
        "gram" -> "英文文法" to "English Grammar"; "self" -> "自習：錯題與單字" to "Study Hall"; "club" -> "班會與社團" to "Homeroom & Clubs"; "lit" -> "英文精讀" to "Close Reading"; "write" -> "英文寫作" to "English Writing"; "speak" -> "英文聽說" to "Listening & Speaking"
        else -> Academy.course(id).let { (it?.zh ?: id) to (it?.en ?: id) }
    }
    fun icon(id: String): String = when (id) { "exam" -> "crown"; "read" -> "book"; "pod" -> "ear"; "game" -> "gamepad"; "quiz" -> "list"; "gram" -> "abc"; "self" -> "cards"; "club" -> "flag"; else -> Academy.course(id)?.icon ?: "school" }
    fun color(id: String): String = when (id) { "exam" -> "#5EB9E8"; "read" -> "#C48D3F"; "pod" -> "#F5A44C"; "game" -> "#77C35B"; "quiz" -> "#A58BE8"; "gram" -> "#7F8CE0"; "self" -> "#F5A44C"; "club" -> "#6FAE9C"; else -> Academy.course(id)?.color ?: "#6FAE9C" }

    private fun period(slot: Int, id: String): Period { val s = SLOTS[slot]; val n = name(id); return Period(slot, s.first, s.second, id, n.first, n.second) }
    /** 課表上那一格原本是什麼課 */
    fun cell(d: LocalDate, slot: Int): String { val w = d.dayOfWeek.value - 1; val week = Math.floorMod(ChronoUnit.WEEKS.between(LocalDate.of(2026, 12, 28), d.minusDays(w.toLong())).toInt(), 12); return (if (term(d).en == "Final Review") REVIEW else WEEK)[w][slot].split('/').let { it[week % it.size] } }

    /**
     * 那一天的課。[load] 一天幾節（1～4），從第一節開始算；只上一節的時候，前兩節每週輪流。週末和放假沒有課。
     * [swap] 是這一天換過的課：第幾節 → 換成哪一科，"off" 是那一節不上。
     */
    fun day(d: LocalDate, load: Int, swap: Map<Int, String> = emptyMap()): List<Period> {
        if (d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.SUNDAY || holiday(d) != null) return emptyList()
        val n = load.coerceIn(1, MAX); val turn = if (n == 1) Math.floorMod(ChronoUnit.WEEKS.between(LocalDate.of(2026, 12, 28), d).toInt(), 2) else 0
        return (0 until n).mapNotNull { k -> val id = swap[k] ?: cell(d, if (n == 1) turn else k); if (id == "off") null else period(k, id) }
    }

    class Term(val zh: String, val en: String, val from: LocalDate, val to: LocalDate) { val weeks: Int get() = (ChronoUnit.DAYS.between(from, to) / 7 + 1).toInt() }
    /** 學年：八月底開學，中間分兩學期；暑假是學力衝刺班 */
    /** 2027 照學力鑑定往回排：兩個十四週的學期，再加總複習 */
    private val Y27 = listOf(
        Term("第一學期", "First Term", LocalDate.of(2027, 1, 4), LocalDate.of(2027, 4, 11)), Term("春假", "Spring Break", LocalDate.of(2027, 4, 12), LocalDate.of(2027, 4, 18)),
        Term("第二學期", "Second Term", LocalDate.of(2027, 4, 19), LocalDate.of(2027, 7, 25)), Term("暑假", "Summer Break", LocalDate.of(2027, 7, 26), LocalDate.of(2027, 8, 1)),
        Term("總複習", "Final Review", LocalDate.of(2027, 8, 2), LocalDate.of(2027, 10, 10)), Term("秋季學期", "Fall Term", LocalDate.of(2027, 10, 11), LocalDate.of(2027, 12, 20)),
    )
    fun term(d: LocalDate): Term {
        Y27.firstOrNull { d in it.from..it.to }?.let { return it }
        val y = if (d.monthValue >= 8) d.year else d.year - 1
        val fall = Term("秋季學期", "Fall Term", monday(LocalDate.of(y, 9, 1)), LocalDate.of(y, 12, 20)); val spring = Term("春季學期", "Spring Term", LocalDate.of(y + 1, 1, 4), LocalDate.of(y + 1, 6, 12))
        return when { d < fall.from -> Term("暑期衝刺班", "Summer Session", LocalDate.of(d.year, 6, 28), fall.from.minusDays(1)); d <= fall.to -> fall; d < spring.from -> Term("寒假與新生週", "Winter Break & Orientation", fall.to.plusDays(1), spring.from.minusDays(1)); d <= spring.to -> spring; d < LocalDate.of(y + 1, 6, 28) -> Term("學期結束週", "Between Terms", spring.to.plusDays(1), LocalDate.of(y + 1, 6, 27)); else -> Term("暑期衝刺班", "Summer Session", LocalDate.of(y + 1, 6, 28), monday(LocalDate.of(y + 1, 9, 1)).minusDays(1)) }
    }
    private fun monday(d: LocalDate): LocalDate = d.plusDays(((8 - d.dayOfWeek.value) % 7).toLong())
    fun week(d: LocalDate): Int = term(d).let { (ChronoUnit.DAYS.between(it.from, d) / 7 + 1).toInt() }

    /** 校園的大日子。kind：exam 考試、fest 節慶、off 放假、club 活動 */
    class Event(val from: LocalDate, val to: LocalDate, val kind: String, val zh: String, val en: String, val icon: String, val note: String, val noteEn: String) { fun on(d: LocalDate) = d in from..to }
    fun events(year: Int): List<Event> {
        fun d(m: Int, x: Int) = LocalDate.of(year, m, x)
        fun e(a: LocalDate, b: LocalDate, k: String, zh: String, en: String, i: String, n: String, ne: String) = Event(a, b, k, zh, en, i, n, ne)
        val thanks = d(11, 1).let { it.plusDays(((11 - it.dayOfWeek.value) % 7).toLong() + 21) }
        val all = listOf(
            e(d(1, 1), d(1, 1), "off", "元旦", "New Year's Day", "sparkle", "寫一句給今年的自己", "Write one line to this year's you"),
            e(d(1, 4), d(1, 8), "fest", "新生週", "Orientation Week", "school", "霖蘅帶你認識校園，分班測驗這週做", "Rainne shows you around; take the placement test"),
            e(d(2, 12), d(2, 14), "fest", "紙條週末", "Paper Heart Weekend", "heart", "寫一張匿名的稱讚，給誰都可以", "Leave someone an anonymous compliment"),
            e(d(3, 8), d(3, 12), "exam", "春季期中考", "Spring Midterms", "crown", "一天一科，考過的可以重考", "One subject a day; retakes are always allowed"),
            e(d(3, 22), d(3, 26), "off", "春假", "Spring Break", "flower", "沒有課，去看一次展或一次海", "No classes. See an exhibition, or the sea"),
            e(d(4, 19), d(4, 23), "fest", "藝術與科學展", "Arts & Science Fair", "palette", "把這學期的一件作品貼上展板", "Pin one piece from this term to the board"),
            e(d(5, 24), d(5, 28), "exam", "春季期末考", "Spring Finals", "crown", "考前一週只複習，不上新課", "Review week first, no new lessons"),
            e(d(6, 4), d(6, 5), "fest", "Prom 之夜", "Prom Night", "star", "挑一套衣服、一首歌、一個舞伴（可以是自己）", "An outfit, a song, a partner (yourself counts)"),
            e(d(6, 11), d(6, 12), "fest", "結業典禮", "Commencement", "crown", "領這一年的成績單和證書", "Collect this year's transcript and certificate"),
            e(monday(LocalDate.of(year, 9, 1)), monday(LocalDate.of(year, 9, 1)).plusDays(4), "fest", "開學典禮", "Convocation Week", "school", "新課表、新社團、新制服別針", "New timetable, new clubs, a new pin"),
            e(d(10, 12), d(10, 16), "fest", "返校週", "Homecoming Spirit Week", "flag", "每天一個主題穿搭", "A dress-up theme every day"),
            e(d(10, 30), d(10, 31), "fest", "萬聖夜舞會", "Halloween Ball", "moon", "神秘學課和文學課合辦的鬼故事之夜", "Ghost stories, hosted by Occult Studies and Literature"),
            e(d(11, 2), d(11, 6), "exam", "秋季期中考", "Fall Midterms", "crown", "一天一科，考過的可以重考", "One subject a day; retakes are always allowed"),
            e(thanks, thanks.plusDays(1), "off", "感恩節", "Thanksgiving Recess", "leaf", "寫三件想謝的事，寄給其中一個人", "Three thank-yous; send one of them"),
            e(d(12, 7), d(12, 11), "exam", "秋季期末考", "Fall Finals", "crown", "考完就是冬季舞會", "The Winter Ball is right after"),
            e(d(12, 18), d(12, 19), "fest", "冬季舞會", "Winter Ball", "sparkle", "禮堂掛滿燈，霖蘅會在門口等你", "Lights in the hall; Rainne will be waiting at the door"),
            e(d(12, 21), LocalDate.of(year + 1, 1, 3), "off", "寒假", "Winter Break", "cup", "沒有課。想提早開始的話，先逛校園和圖書館", "No classes. Wander the campus or the library if you like"),
        )
        val week = app.everley.lifaos.data.repository.ThemeWeek.mondays(year).map { m -> e(m, m.plusDays(4), "fest", "專題週", "Theme Week", "leaf", "五科都在做同一隻生物，一天一小塊", "Five subjects build one creature, a little each day") }
        if (year != 2027) return all + week
        // 這一年照考試往回排，考試和放假換成自己的
        return all.filter { !(it.kind == "exam" && it.from.monthValue < 9) && it.en !in setOf("Spring Break", "Commencement", "Arts & Science Fair", "Convocation Week") } + listOf(
            e(d(2, 5), d(2, 10), "off", "農曆新年", "Lunar New Year", "flower", "不上課。看煙火、吃年糕，書可以等", "No classes. Fireworks first, books later"),
            e(d(2, 15), d(2, 19), "exam", "第一學期期中考", "First Term Midterms", "crown", "一天一科，考過的可以重考", "One subject a day; retakes are always allowed"),
            e(d(4, 5), d(4, 9), "exam", "第一學期期末考", "First Term Finals", "crown", "考完放一週春假", "Spring break follows"),
            e(d(4, 12), d(4, 16), "off", "春假", "Spring Break", "leaf", "沒有課，去看一次展或一次海", "No classes. See an exhibition, or the sea"),
            e(d(4, 19), d(4, 23), "fest", "開學典禮", "Convocation Week", "school", "第二學期開始，換一枚新的制服別針", "Second term begins, with a new pin"),
            e(d(5, 17), d(5, 21), "fest", "藝術與科學展", "Arts & Science Fair", "palette", "把這學期的一件作品貼上展板", "Pin one piece from this term to the board"),
            e(d(5, 31), d(6, 4), "exam", "第二學期期中考", "Second Term Midterms", "crown", "一天一科，考過的可以重考", "One subject a day; retakes are always allowed"),
            e(d(7, 19), d(7, 23), "exam", "第二學期期末考", "Second Term Finals", "crown", "考完就是成果展", "The showcase comes right after"),
            e(d(7, 24), d(7, 25), "fest", "成果展與結業典禮", "Showcase & Commencement", "crown", "選五件作品掛出來，領成績單", "Hang five pieces and collect your transcript"),
            e(d(7, 26), d(7, 30), "off", "暑假", "Summer Break", "sun", "休息一週再進總複習", "One week off before the final review"),
            e(d(8, 14), d(8, 14), "fest", "模擬考 第一次", "Mock Exam 1", "crown", "照真的時間考一天，早上八點開始", "A full day on the real timetable, from 8 a.m."),
            e(d(8, 28), d(8, 28), "fest", "模擬考 第二次", "Mock Exam 2", "crown", "考完只看最弱的兩個單元", "Afterwards, look only at your two weakest units"),
            e(d(9, 1), d(9, 5), "fest", "早起練習", "Earlier Mornings", "sun", "每三天提早十五分鐘起床，睡覺也跟著提早", "Fifteen minutes earlier every three days, bedtime too"),
            e(d(9, 11), d(9, 11), "fest", "模擬考 第三次", "Mock Exam 3", "crown", "把鉛筆、水、外套都照正式的準備", "Pack exactly what you will take"),
            e(d(9, 25), d(9, 25), "fest", "模擬考 第四次", "Mock Exam 4", "crown", "最後一次。之後只複習，不學新的", "The last one. Review only after this"),
        ) + week
    }
    fun around(d: LocalDate): List<Event> = events(d.year - 1) + events(d.year) + events(d.year + 1)
    fun today(d: LocalDate): Event? = around(d).firstOrNull { it.on(d) }
    fun holiday(d: LocalDate): Event? = around(d).firstOrNull { it.kind == "off" && it.on(d) }
    fun next(d: LocalDate, n: Int = 4): List<Event> = around(d).filter { it.from > d }.sortedBy { it.from }.take(n)

    /** 高中學力鑑定：一年一次，十月。日期以正式簡章為準，這裡只抓大概 */
    fun gedYear(d: LocalDate): LocalDate = LocalDate.of(if (d.monthValue >= 10) d.year + 1 else d.year, 10, 1)

    class Club(val id: String, val zh: String, val en: String, val icon: String, val color: String, val weeks: List<Pair<String, String>>)
    val clubs = listOf(
        Club("film", "電影社", "Film Society", "image", "#8B9DF2", listOf(
            "看一場戲，關字幕看 10 分鐘，猜三個人物的關係" to "Watch ten minutes without subtitles and guess who is what to whom", "選一個畫面，畫它的三個明度草圖" to "Thumbnail one shot in three values", "抄一句台詞，用三種情緒唸" to "Say one line in three moods",
            "看《魔戒》或《哈利波特》的一段，比較書和電影少了什麼" to "Compare a scene in the book and the film", "用三句英文寫影評：情節、感覺、推薦給誰" to "Three-sentence review: plot, feeling, for whom", "看 Arcane 一段，記下兩個顏色代表什麼" to "Two colours in Arcane and what they stand for")),
        Club("game", "遊戲社", "Game Club", "gamepad", "#77C35B", listOf(
            "把遊戲換成英文玩 20 分鐘，抄 5 個字" to "Switch the game to English for 20 minutes; keep five words", "用英文寫下 Stardew Valley 這一季的計畫" to "Plan a Stardew Valley season in English", "算一次農場的成本和利潤" to "Work out your farm's costs and profit",
            "向新手解釋一條規則，錄音 1 分鐘" to "Explain one rule to a beginner, one minute, recorded", "畫一隻你自己的寶可夢風格原創生物，寫圖鑑說明" to "Invent a creature and write its field entry", "寫一段 NPC 對話，三個選項" to "Write an NPC line with three replies")),
        Club("occult", "神秘學社", "Occult Society", "moon", "#8E7BEF", listOf(
            "全社一起抽一張牌，用英文說三句" to "One card for the whole club; three sentences in English", "查一個符號最早的出處" to "Trace one symbol to its earliest source", "設計一個 5 分鐘的考前儀式" to "Design a five-minute pre-exam ritual",
            "比較兩個文化的月亮神話" to "Compare two moon myths", "寫一頁影子書，附圖" to "One illustrated page for your Book of Shadows", "用煉金術三階段形容一件作品的誕生" to "Describe a painting's birth in three alchemical stages")),
        Club("art", "美術社", "Art Club", "palette", "#F08FA8", listOf(
            "20 張 30 秒速寫" to "Twenty 30-second sketches", "臨摹一張名畫的構圖，只用色塊" to "Copy a master's composition in flat shapes", "交換題目：用三種形狀設計角色" to "Design a character from three shapes",
            "畫你的校園一角" to "Draw a corner of your campus", "同一個角色畫三種光" to "One character, three lights", "把這個月的作品排成一面牆" to "Hang this month's work on one wall")),
        Club("book", "讀書會", "Reading Circle", "book", "#C48D3F", listOf(
            "讀一章，畫線三句" to "Read a chapter, mark three lines", "替一個角色寫一封信" to "Write a letter to a character", "找出一個你不同意的地方" to "Find one thing you disagree with",
            "用 60 秒英文說大意" to "Summarise it in 60 seconds", "選一句當這週的座右銘" to "Pick a line as this week's motto", "推薦一本書給霖蘅" to "Recommend a book to Rainne")),
    )
    fun club(id: String): Club? = clubs.firstOrNull { it.id == id }
}

/** 自言自語、英文思考的題目：每天一題，三個難度。 */
object SelfTalk {
    val name = listOf("Name ten things you can see without moving.", "Name everything on your desk and one thing that shouldn't be there.", "Name five sounds you can hear right now.", "Name the colours in this room, using at least three words that aren't simple colours.", "Name six things in your bag or pocket and what each is for.", "Name four textures near you and touch each one.")
    val tell = listOf("Narrate making a drink, step by step.", "Describe the weather as if you were on the radio.", "Tell the story of an object you own.", "Explain your job to a ten-year-old.", "Describe your last meal to someone who has never tasted it.", "Talk through what your hands are doing for one minute.", "Describe your pet as if it ran a small company.", "Tell yesterday as a story in which you are the hero.")
    val think = listOf("You can keep only one app on your phone. Which one, and why?", "Would you rather be admired or understood?", "Argue that cats would make better teachers than humans.", "What would you teach if you could open any course tomorrow?", "Is a copy of a beautiful thing also beautiful?", "Convince yourself to start the thing you have been avoiding, kindly.", "What should schools stop teaching?", "If you moved abroad next year, what would you miss first?", "Defend an unpopular colour.", "Can a character you invented teach you something you didn't know?")
    fun of(day: Long, level: Int): String = (when (level) { 0 -> name; 1 -> tell; else -> think }).let { it[Math.floorMod(day, it.size.toLong()).toInt()] }
}

/** 學姊霖蘅在校園裡說的話。沒有性別的代稱都避開，只叫「學姊」。 */
object Senpai {
    class Line(val zh: String, val en: String)
    private fun l(z: String, e: String) = Line(z, e)
    /** 說完三句，學姊追問一個還沒提到的地方 */
    fun followUp(said: String, l: Academy.Lesson): String? {
        val t = l.terms.firstOrNull { x -> x.zh.isNotBlank() && !said.contains(x.zh, true) && (x.en.isBlank() || !said.contains(x.en, true)) }
        return when { "例如" !in said && "像是" !in said && "example" !in said.lowercase() -> "可以給我一個例子嗎？什麼都行，貓也可以。"; t != null -> "你還沒說到「${t.zh}」。它在這裡做什麼？"; "因為" !in said && "所以" !in said && "because" !in said.lowercase() -> "為什麼會這樣？猜的也算。"; else -> null }
    }
    val hello = listOf(
        l("書包很重嗎？給我一邊的背帶。", "Is that bag heavy? Give me one strap."), l("你的位子我留好了，靠窗那個。", "I saved your seat, the one by the window."), l("今天不用全部聽懂。聽懂一句，抄下來給我看。", "You don't have to catch it all today. Catch one line and show me."),
        l("走廊好安靜，像還沒翻開的書。", "The corridor is quiet, like a book nobody has opened yet."), l("我第一年也常常走錯教室。走錯的那間後來變成我最喜歡的。", "I kept walking into the wrong room in my first year. It became my favourite."), l("遲到也沒關係，門沒有鎖。", "Late is fine. The door isn't locked."),
        l("我把筆記分你一半，字有點歪。", "Half my notes are yours. The writing is a bit crooked."), l("放學後圖書館見？不讀書也可以，我們坐著。", "Library after class? We don't have to study. We can just sit."), l("你穿這件制服外套很像本來就屬於這裡。因為你本來就是。", "That blazer looks as if you've always belonged here. You have."),
    )
    val before = listOf(
        l("考前我會把手泡在溫水裡一下，手指就不緊張了。", "Before exams I hold my hands in warm water. It calms the fingers."), l("寫不出來的先跳過，它會自己想通。", "Skip the stuck one. It'll sort itself out while you're away."), l("考差了可以重考。我陪你走去辦公室。", "If it goes badly, you can retake it. I'll walk to the office with you."),
    )
    val good = listOf(l("這一題我當年錯了。你沒有。", "I got that one wrong in my year. You didn't."), l("我把你的成績單夾在我的書裡，當書籤。", "I'm using your report card as a bookmark."), l("老師在走廊提到你，我假裝不認識，心裡很得意。", "A teacher mentioned you in the hall. I pretended not to know you, very proudly."))
    val soft = listOf(l("不會的地方圈起來就好，圈起來就不會跑掉。", "Just circle what you don't know. Once it's circled it can't run away."), l("這一課很難，不是你慢。", "This lesson is hard. You're not slow."), l("我們再看一次，這次我唸，你聽。", "Once more. I'll read, you listen."))
    val sick = listOf(l("今天請假。我跟老師說了，理由寫『需要』。", "You're excused today. I told the teacher; the reason says 'needed'."), l("被子裡也算校園的一部分。", "Under the blanket counts as campus."))
    fun pick(l: List<Line>, seed: Long): Line = l[Math.floorMod(seed, l.size.toLong()).toInt()]
}
