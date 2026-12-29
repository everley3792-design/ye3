// File: app/src/main/java/app/everley/lifaos/data/content/Videos.kt
package app.everley.lifaos.data.content

/**
 * 影片課（assets/academy/videos.txt）：課或科目｜平台｜代號｜標題｜誰做的｜r 是轉貼。
 * 只放連結，影片在原本的平台播，不下載。
 */
object Videos {
    class Clip(val key: String, val site: String, val code: String, val title: String, val by: String, val repost: Boolean = false, val own: String = "") {
        val list: Boolean get() = site == "yt" && code.startsWith("PL")
        val id: String get() = "$site-$code"
        val link: String get() = when (site) { "yt" -> if (list) "https://www.youtube.com/playlist?list=$code" else "https://www.youtube.com/watch?v=$code"; "bili" -> "https://www.bilibili.com/video/$code"; else -> code }
        val zhSite: String get() = when (site) { "yt" -> "YouTube"; "bili" -> "Bilibili"; "netflix" -> "Netflix"; else -> "網頁" }
        val inApp: Boolean get() = site == "yt" || site == "bili"
    }
    val all: List<Clip> by lazy { runCatching { Academy.source!!("videos") }.getOrDefault("").lines().mapNotNull { l -> val a = l.split('|'); if (a.size < 5) null else Clip(a[0], a[1], a[2], a[3], a[4], a.getOrNull(5) == "r") } }
    /** 這一課的影片在前，整科的合集在後。連結壞了就往下一支 */
    fun of(lesson: String, dead: Set<String> = emptySet()): List<Clip> { val c = lesson.substringBeforeLast('-'); return (all.filter { it.key == lesson } + all.filter { it.key == c }).filter { it.id !in dead } }

    /** 貼上來的連結認不認得 */
    fun parse(raw: String): Pair<String, String>? {
        val s = raw.trim(); if (s.isBlank()) return null
        Regex("[?&]list=(PL[A-Za-z0-9_-]{10,})").find(s)?.takeIf { "watch?v=" !in s }?.let { return "yt" to it.groupValues[1] }
        Regex("(?:youtu\\.be/|[?&]v=|youtube\\.com/(?:embed|shorts|live)/)([A-Za-z0-9_-]{11})").find(s)?.let { return "yt" to it.groupValues[1] }
        Regex("(BV[A-Za-z0-9]{10})").find(s)?.let { return "bili" to it.groupValues[1] }
        val u = Regex("https?://\\S+").find(s)?.value ?: return null
        return (if ("netflix." in u) "netflix" else "web") to u
    }
}

/** 交出去之前自己先看一遍的表。打勾是給自己看的，不影響能不能交。 */
object Rubric {
    fun of(staff: String): List<String> = when (staff) {
        "write" -> listOf("第一句就說出重點", "每段只講一件事", "唸過一次，拗口的改掉了", "檢查了時態和單複數")
        "speak" -> listOf("先說答案，再說原因", "有一個具體的例子", "錄完聽過一次", "沒有一直說 um")
        "art" -> listOf("縮到很小也看得懂", "有一個最想讓人看的地方", "光從同一邊來", "有一個地方是照今天的課做的")
        "lore" -> listOf("分清楚史料和我的感覺", "寫了出處", "沒有把別人的信仰當素材亂用")
        else -> listOf("回答了題目問的", "有一個例子或數字", "用自己的話寫")
    }
}

/** 學力鑑定的一天：照公告的節次和時間 */
object Ged {
    class Paper(val id: String, val zh: String, val en: String, val from: Int, val minutes: Int, val courses: List<String>)
    val papers = listOf(
        Paper("chinese", "國文", "Chinese", 8 * 60, 80, listOf("chinese")), Paper("math", "數學", "Mathematics", 9 * 60 + 50, 70, listOf("math")), Paper("eng", "英文", "English", 11 * 60 + 30, 60, listOf("write", "lit", "speak")),
        Paper("science", "自然", "Science", 13 * 60 + 30, 70, listOf("science")), Paper("social", "社會", "Social Studies", 15 * 60 + 10, 70, listOf("social")),
    )
    const val COUNT = 40
    /** 每科都 60，或每科都 50 而且平均 60 */
    fun pass(l: Collection<Double>): Boolean = l.size == papers.size && (l.all { it >= 60 } || l.all { it >= 50 } && l.average() >= 60)
    /** 一科的題目：地球科學不在範圍裡；平均分到每一課，盡量不連著出同一課 */
    fun pick(p: Paper, seed: Int): List<Pair<Academy.Lesson, Academy.Ask>> {
        val r = kotlin.random.Random(seed); val by = p.courses.flatMap { Academy.course(it)?.lessons.orEmpty() }.filter { it.unit != "地球科學" }.map { l -> l to l.all.shuffled(r).toMutableList() }.shuffled(r); val out = ArrayList<Pair<Academy.Lesson, Academy.Ask>>()
        while (out.size < COUNT && by.any { it.second.isNotEmpty() }) by.forEach { (l, q) -> if (out.size < COUNT && q.isNotEmpty()) out += l to q.removeAt(0) }
        return out
    }
}
