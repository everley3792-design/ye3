// File: app/src/main/java/app/everley/lifaos/data/repository/RepoOne.kt
package app.everley.lifaos.data.repository

import app.everley.lifaos.data.content.Almanac
import app.everley.lifaos.data.content.Campus
import app.everley.lifaos.data.content.HerTalk
import app.everley.lifaos.data.content.IslandEvents
import app.everley.lifaos.data.content.School
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.SocialCommentEntity
import app.everley.lifaos.data.local.entity.SocialPostEntity
import app.everley.lifaos.data.local.entity.TeaState
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.net.SkyStore
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.absoluteValue

/** 學校、島上、茶話住的是同一群人，過的是同一天。這裡把它們接起來。 */

// ───────────────────────────── 參加一次就好 ─────────────────────────────

/**
 * 同一天的節日，在年曆、學院和島上其實是同一件事：在一個地方參加了，另外兩邊也算。
 * [from]：alm 年曆、fest 學院的節慶、isle 島上的活動。回傳另外算進去的地方。
 */
suspend fun LifaRepository.joinDay(from: String, d: LocalDate = TimeUtil.today(), text: String = ""): List<String> {
    val dao = db.recordDao(); val now = TimeUtil.nowIso(); val out = ArrayList<String>()
    Alm.apply(dao.getById(Alm.SET))
    // 新生週、主題週那種連著好幾天的不算同一件事，只接一兩個晚上的節慶
    val fest = Campus.around(d).firstOrNull { it.on(d) && it.kind == "fest" && it.to <= it.from.plusDays(2) }
    val feast = Almanac.all.firstOrNull { it.on(d) && it.cat.id == "holiday" }
    if (from != "alm" && feast != null) { val r = dao.getById(Alm.id(feast.key)) ?: RecordEntity(Alm.id(feast.key), Alm.KIND, feast.zh, at = now)
        if (r.state != "done") { dao.upsert(r.with("doneAt" to now).copy(title = feast.zh, state = "done", body = r.body.ifBlank { text }, updatedAt = now)); out += "年曆" } }
    if (from != "fest" && fest != null && Ac.joined(Ac.me(dao.getKind(Ac.ME)))) { val id = "acf_${fest.from}"
        if (dao.getById(id) == null) { dao.upsert(RecordEntity(id, Ac.CLUB, fest.zh, text.ifBlank { "一起過了這一天" }, at = now, state = "done", updatedAt = now)); out += "學院" } }
    if (from != "isle") { val p = loadPlayer(); val flags = p.flags(); if (feast != null || fest != null) IslandEvents.running(d, p.loginTotal, flags).firstOrNull()?.let { r -> r.event.tasks.indices.firstOrNull { "${r.key}:$it" !in flags }?.let { i -> if (doEventTask(r.key, i) != null) out += "島上" } } }
    return out
}

// ───────────────────────────── 同學也在茶話 ─────────────────────────────

/** 同學的貼文、留言和回話，放在 assets/tea_class.txt */
object ClassBook {
    const val PRE = "p:"
    class Line(val who: String, val on: String, val art: String, val zh: String)
    private var load: () -> String = { "" }
    fun init(f: () -> String) { load = f }
    private val all: Map<Char, List<Line>> by lazy {
        val m = HashMap<Char, ArrayList<Line>>(); var k = 'p'; var a = listOf<String>()
        runCatching(load).getOrDefault("").lineSequence().forEach { l -> when { l.isBlank() || l.startsWith("#") -> Unit; l.startsWith("=") -> { k = l[1]; a = l.drop(3).split('|') }; else -> m.getOrPut(k) { ArrayList() } += Line(a[0], a.getOrElse(1) { "" }, a.getOrElse(2) { "" }, l.substringBefore('^')) } }
        m
    }
    val posts: List<Line> get() = all['p'].orEmpty()
    val comments: List<Line> get() = all['c'].orEmpty()
    val replies: List<Line> get() = all['r'].orEmpty()
    fun isMate(author: String) = author.startsWith(PRE)
    fun of(author: String): School.Person? = if (isMate(author)) School.people.firstOrNull { it.id == author.drop(2) } else null
}

/** 今天學校是什麼樣的日子 */
internal suspend fun LifaRepository.schoolMood(d: LocalDate): Set<String> {
    val s = HashSet<String>(); val ev = Campus.around(d).filter { it.on(d) }
    if (ev.any { it.kind == "exam" }) s += "exam"; if (ev.any { it.kind == "fest" }) s += "fest"
    if (ev.any { "Orientation" in it.en || "Convocation" in it.en }) s += "start"
    if (Campus.breakTime(d) || d.dayOfWeek.value < 6 && Campus.holiday(d) != null && "start" !in s) s += "off" else if (d.dayOfWeek.value >= 6) s += "sat" else if (Campus.holiday(d) == null) { s += "any"; if (d.dayOfWeek.value == 1) s += "mon"; if (d.dayOfWeek.value == 5) s += "fri"; if (Campus.week(d) == 1) s += "start"; if (Campus.day(d, Campus.MAX).any { it.course == "club" }) s += "club"; if (homework(d).any { it.task != null && !it.done && (it.left(d) ?: 99) in 0L..3L }) s += "hw" }
    if (SkyStore.now.value?.kind?.label?.let { "雨" in it || it == "打雷" } == true) s += "rain"
    return s
}

/** 同學自己的顏色，調淡成信紙 */
private fun soft(hex: String): String = runCatching {
    val n = hex.removePrefix("#").toInt(16); val l = listOf(16, 8, 0).map { s -> (((n shr s) and 0xFF) * 0.36 + 255 * 0.64).toInt() }
    "#%02X%02X%02X".format(java.util.Locale.US, l[0], l[1], l[2])
}.getOrDefault("#FFE9A8")

/** 上學日一天一則（考試週也是），週末和放假兩三天一則；貼在不同的時間。她可以在茶話設定裡關掉。 */
suspend fun LifaRepository.classTick(now: LocalDateTime = LocalDateTime.now()) {
    val dao = db.recordDao(); val m = teaMeta(); if (m.r.d("mates") == "0" || !Ac.joined(Ac.me(dao.getKind(Ac.ME)))) return
    val d = now.toLocalDate(); val id = "spc_$d"; if (db.socialPostDao().getById(id) != null) return
    val mood = schoolMood(d); val quiet = "off" in mood || "sat" in mood; val seed = d.toEpochDay(); if (quiet && seed % 3 != 0L) return
    val at = d.atTime(if (quiet) 11 + (seed % 5).toInt() else 12 + (seed % 9).toInt(), ((seed * 17) % 60).toInt()); if (at.isAfter(now)) return
    val had = db.socialPostDao().getAll().filter { ClassBook.isMate(it.author) }.sortedBy { it.at }; val said = had.map { it.text }; val last = had.lastOrNull()?.author
    // 特別的日子先說特別的事，再來才是平常的
    val l = ClassBook.posts.filter { it.on in mood && ClassBook.PRE + it.who != last }; val rare = l.filter { it.on != "any" }; val pool = (if (rare.isNotEmpty() && seed % 2 == 0L || l.none { it.on == "any" }) rare else l).ifEmpty { return }
    val x = pool.filter { it.zh !in said }.ifEmpty { pool.sortedBy { said.lastIndexOf(it.zh) }.take(3) }.let { it[(seed % it.size).toInt()] }
    val t = at.atZone(TimeUtil.zone).toOffsetDateTime().toString()
    db.socialPostDao().upsert(SocialPostEntity(id = id, author = ClassBook.PRE + x.who, text = x.zh, images = listOfNotNull(x.art.takeIf { it.isNotBlank() }?.let { "art:$it" }), bg = if (x.art.isBlank()) soft(School.people.firstOrNull { it.id == x.who }?.color.orEmpty()) else "", source = "mate", seen = false, at = t, updatedAt = t))
    // 太久以前、你沒有按過喜歡也沒留過言的，就讓它們走
    val talked = db.socialCommentDao().getAll().map { it.postId }.toSet(); had.dropLast(40).filter { !it.likedMe && it.saved.isBlank() && it.id !in talked }.forEach { db.socialPostDao().delete(it) }
}

/** 你在同學的貼文底下說話，他過幾分鐘會回你一句 */
suspend fun LifaRepository.mateReply(postId: String) {
    val post = db.socialPostDao().getById(postId) ?: return; val who = ClassBook.of(post.author) ?: return
    val near = db.socialCommentDao().getAll().filter { it.postId == postId && it.author == post.author }; if (near.size >= 2) return
    val l = ClassBook.replies.filter { it.who == who.id && near.none { c -> c.text == it.zh } }.randomOrNull(random) ?: return; val at = TimeUtil.isoPlusMinutes((1 + random.nextInt(3)).toLong())
    db.socialCommentDao().upsert(SocialCommentEntity(TimeUtil.newId("sc"), postId, post.author, l.zh, source = "npc", at = at, updatedAt = at))
}

/** 你貼文之後，偶爾有同學路過。低落的時候只有一句很輕的，而且不用回。 */
internal suspend fun LifaRepository.mateComment(post: SocialPostEntity, kind: String) {
    val m = teaMeta(); if (m.r.d("mates") == "0" || post.kind != "post" || !Ac.joined(Ac.me(db.recordDao().getKind(Ac.ME)))) return
    if (random.nextInt(100) >= (if (kind == "low") 25 else 38)) return
    val k = when (kind) { "low" -> "low"; "oc", "art", "commission" -> "art"; "magic" -> "tarot"; "study", "write" -> "school"; "scenery" -> "night".takeIf { LocalDateTime.now().hour >= 19 } ?: "any"; else -> kind }
    val recent = db.socialCommentDao().getAll().filter { ClassBook.isMate(it.author) }.map { it.text }.takeLast(24)
    val l = ClassBook.comments.filter { it.on == k }.ifEmpty { if (kind == "low") return else ClassBook.comments.filter { it.on == "any" } }.filter { it.zh !in recent }.randomOrNull(random) ?: return; val at = TimeUtil.isoPlusMinutes((3 + random.nextInt(12)).toLong())
    db.socialCommentDao().upsert(SocialCommentEntity(TimeUtil.newId("sc"), post.id, ClassBook.PRE + l.who, l.zh, source = "npc", at = at, updatedAt = at))
}

// ───────────────────────────── 她知道今天有什麼 ─────────────────────────────

/** 她主動提起今天的課、作業、考試、社團、委託或發售。一種事一天最多一次；沒有就什麼都不說。 */
internal suspend fun LifaRepository.schoolTalk(t: LocalDateTime, said: Set<String>, never: List<String>): String? {
    val dao = db.recordDao(); val d = t.toLocalDate(); val h = t.hour; val l = ArrayList<Pair<String, String>>(); fun add(k: String, x: String = "") { l += k to x }
    val m = herMeta().r; if (m.d("schoolDay") == "$d") return null
    if (Ac.joined(Ac.me(dao.getKind(Ac.ME)))) {
        if (Campus.around(d).any { it.kind == "exam" && it.on(d) }) add("pro_exam")
        homework(d).firstOrNull { it.task != null && !it.done && (it.left(d) ?: 99) in 0L..1L }?.let { add("pro_hw", it.zh.substringBefore('：')) }
        val day = campusPeriods(d); if (h < 18) day.firstOrNull { it.course != "club" && !it.course.startsWith("exam") }?.let { add("pro_class", it.zh.substringBefore('：')) }
        day.firstOrNull { it.course == "club" }?.takeIf { h < 18 }?.let { Campus.club(Ac.me(dao.getKind(Ac.ME)).d("club"))?.weeks?.getOrNull(Campus.week(d) - 1)?.let { w -> add("pro_club", w.first) } }
        // 下課以後，聊今天上過的那一科
        if (h >= 20) dao.getKind(Ac.LESSON).filter { it.state == "done" && TimeUtil.dateOf(it.d("last").ifBlank { it.at }) == d }.maxByOrNull { it.updatedAt }?.let { add("c_${it.tag}") }
    }
    runCatching { timeline(d, d.plusDays(2)) }.getOrDefault(emptyList()).firstOrNull { it.id.startsWith("bounty") || it.id.startsWith("job") }?.let { add("pro_job", it.title.substringAfter('：').take(14)) }
    dao.getKind(St.LAUNCH).firstOrNull { it.state != "over" && St.iso(it.until)?.toLocalDate() == d }?.let { add("pro_launch", it.title.take(14)) }
    Almanac.all.firstOrNull { it.on(d) && !it.exam }?.let { add("pro_alm", it.zh) }
    if (l.isEmpty()) return null
    val (k, x) = l[((d.toEpochDay() + h) % l.size).toInt().absoluteValue]
    val s = HerTalk.book[k]?.say.orEmpty().map { it.replace("{x}", x) }.filter { it !in said && it !in never }.randomOrNull(random) ?: return null
    herSet("schoolDay" to "$d"); return s
}

/** 霖蘅寫的信：收在茶話，不和島上居民的混在一起 */
suspend fun LifaRepository.herLetterIds(): Set<String> { val n = db.mailNpcDao().getAll().filter { isHerNpc(it) }.map { it.id }.toSet(); return n }
fun isHerNpc(n: app.everley.lifaos.data.local.entity.MailNpcEntity): Boolean = n.id == "np_rainne" || n.kind == "tulpa" && app.everley.lifaos.data.local.seed.RainneSetup.isRainne(n.name)
fun isHerLetter(l: app.everley.lifaos.data.local.entity.MailLetterEntity, hers: Set<String>): Boolean = l.npcId.isNotBlank() && l.npcId in hers || l.npcId.isBlank() && app.everley.lifaos.data.local.seed.RainneSetup.isRainne(l.fromName) && !l.fromName.startsWith("我 →")
