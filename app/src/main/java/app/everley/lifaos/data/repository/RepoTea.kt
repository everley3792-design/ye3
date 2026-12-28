// File: app/src/main/java/app/everley/lifaos/data/repository/RepoTea.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.local.seed.RainneSetup
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.min

/** 茶話的設定與小帳本，存在 records 裡的一筆（kind = meta）。 */
data class TeaMeta(val r: RecordEntity) {
    /** review：先給你看過｜auto：自動貼出但標示草稿｜self：全部由你寫 */
    val mode: String get() = r.d("mode").ifBlank { "review" }
    val morel: Boolean get() = r.d("morel") != "0"
    val seenAt: String get() = r.d("seenAt")
    val lastScan: String get() = r.d("lastScan")
    val started: Boolean get() = r.d("started") == "1"
    val name: String get() = r.d("name").ifBlank { "茶話" }
    val theme: String get() = r.d("theme").ifBlank { "paper" }
    /** 我的生日 */
    val birthday: String get() = app.everley.lifaos.data.content.Almanac.mine
    /** 我們的紀念日；還沒寫就是空的 */
    val anniv: String get() = r.d("anniv")
    val quiet: Boolean get() = r.d("quiet") == "1"
}

const val TEA_META = "tea_meta"

suspend fun LifaRepository.teaMeta(): TeaMeta = TeaMeta(db.recordDao().getById(TEA_META) ?: RecordEntity(TEA_META, "meta"))
suspend fun LifaRepository.teaSet(vararg kv: Pair<String, String>) { db.recordDao().upsert(teaMeta().r.with(*kv).copy(updatedAt = TimeUtil.nowIso())) }

/** 把茶話需要的資料收成一份快照（畫面用）。 */
data class TeaDraftCount(val posts: Int, val comments: Int) { val total get() = posts + comments }

private suspend fun LifaRepository.usedLines(): Map<String, RecordEntity> = db.recordDao().getKind(Rec.TEALINE).associateBy { it.refId }

private suspend fun LifaRepository.markLine(line: String, tag: String, state: String) {
    if (line.isBlank()) return
    db.recordDao().upsert(RecordEntity("tl_$line", Rec.TEALINE, refId = line, tag = tag, state = state, at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso()))
}

/** 挑一則：沒用過的優先，用完一輪才重來；被你說「她不會這樣說」的不再出現，同一類也會變少。 */
private suspend fun LifaRepository.pickLine(all: List<TeaLine>, extra: (TeaLine) -> Boolean): TeaLine? {
    val used = usedLines()
    val pend = db.socialPostDao().getAll().filter { it.state == TeaState.DRAFT }.map { it.lineId }.toSet()
    val dislike = used.values.filter { it.state == "rejected" }.groupingBy { it.tag }.eachCount()
    val pool = all.filter { TeaBook.fits(it) && extra(it) && it.id !in pend && used[it.id]?.state != "rejected" }
    if (pool.isEmpty()) return null
    val fresh = pool.filter { it.id !in used }
    val from = fresh.ifEmpty { pool.sortedBy { used[it.id]?.at.orEmpty() }.take((pool.size / 3).coerceAtLeast(1)) }
    val w = from.map { l -> l to (TeaBook.weight(l).toDouble() / (1 + 0.6 * (dislike[l.g.firstOrNull().orEmpty()] ?: 0))) }
    var x = random.nextDouble() * w.sumOf { it.second }
    for ((l, k) in w) { x -= k; if (x <= 0) return l }
    return w.last().first
}

private suspend fun LifaRepository.addDraft(l: TeaLine, kind: String) {
    val now = TimeUtil.nowIso()
    val auto = teaMeta().mode == "auto"
    val place = db.wonderlandCardDao().getAll().firstOrNull { c -> placeOf(l.a)?.let { it in c.title } == true }?.title.orEmpty()
    val p = SocialPostEntity(
        id = TimeUtil.newId("sp"), author = TeaWho.HER, kind = kind, text = l.t, images = listOf("art:" + l.a), place = if (kind == "post") place else "",
        tags = if (kind == "post") l.g else emptyList(), people = if (l.me == 1 && kind == "post") listOf(who().tea.name) else emptyList(), state = if (auto) TeaState.LIVE else TeaState.DRAFT, source = "draft", lineId = l.id, seen = false,
        at = now, expireAt = if (kind == "story") TimeUtil.isoPlusHours(24) else "", updatedAt = now,
    )
    db.socialPostDao().upsert(p)
    if (auto) { markLine(l.id, l.g.firstOrNull().orEmpty(), "used"); npcComments(p.id, l.n) }
}

private fun placeOf(art: String): String? = when {
    art.startsWith("cabin") || art.startsWith("heron") || art == "boat" -> "湖畔"
    art == "library" -> "圖書館"; art == "greenhouse" -> "溫室"; art == "school" || art == "class" -> "學堂"; art in setOf("meadow", "nap", "clouds") -> "草坡"
    else -> null
}

/** 國王不是 Tulpa，直接留言；過幾分鐘才出現，比較像真的有人路過。 */
private suspend fun LifaRepository.npcComments(postId: String, lines: List<List<String>>) {
    val m = teaMeta()
    lines.forEachIndexed { i, x ->
        if (x.getOrNull(0) != "K" || !m.morel) return@forEachIndexed
        val at = TimeUtil.isoPlusMinutes((1 + i * 3 + random.nextInt(4)).toLong())
        db.socialCommentDao().upsert(SocialCommentEntity(TimeUtil.newId("sc"), postId, TeaWho.MOREL, x.getOrElse(1) { "" }, source = "npc", at = at, updatedAt = at))
    }
}

/** 打開 App 或有新動靜時呼叫：收起過期的限時動態、看看今天要不要擬新的草稿。 */
/** 排好時間、還沒貼的 */
const val TEA_LATER = "later"
suspend fun LifaRepository.teaTick() { runCatching { classTick() }; val due = db.socialPostDao().getAll().filter { it.state == TEA_LATER && TimeUtil.isPast(it.at) }; due.forEach { p -> val x = p.copy(state = TeaState.LIVE); db.socialPostDao().upsert(x); if (x.author == TeaWho.ME && x.kind == "post") teaReact(x) }; teaTick0() }
private suspend fun LifaRepository.teaTick0() = db.withTransaction {
    val m = teaMeta()
    val today = TimeUtil.todayKey()
    val posts = db.socialPostDao().getAll()
    posts.filter { it.kind == "story" && it.state == TeaState.LIVE && it.expireAt.isNotBlank() && TimeUtil.isPast(it.expireAt) }
        .forEach { db.socialPostDao().upsert(it.copy(state = TeaState.ARCHIVED, updatedAt = TimeUtil.nowIso())) }
    // 過期還沒看的限時草稿就讓它安靜地走
    posts.filter { it.kind == "story" && it.state == TeaState.DRAFT && it.expireAt.isNotBlank() && TimeUtil.isPast(it.expireAt) }.forEach { db.socialPostDao().delete(it) }
    if (m.mode == "self") return@withTransaction
    if (!m.started) {
        // 第一次：先準備五則，讓你挑哪些像她
        TeaBook.pack.posts.firstOrNull { it.first == 1 }?.let { addDraft(it, "post") }
        repeat(4) { pickLine(TeaBook.pack.posts) { it.on.isEmpty() && it.first == 0 && it.date.isEmpty() }?.let { addDraft(it, "post") } }
        pickLine(TeaBook.pack.stories) { true }?.let { addDraft(it, "story") }
        teaSet("started" to "1", "day" to today, "made" to "5", "ev" to "", "lastScan" to TimeUtil.nowIso())
        return@withTransaction
    }
    if (m.r.d("day") != today) teaSet("day" to today, "made" to "0", "ev" to "")
    val meta = teaMeta()
    val made = meta.r.d("made").toIntOrNull() ?: 0
    val pending = db.socialPostDao().getAll().count { it.state == TeaState.DRAFT }
    val h = LocalDateTime.now().hour
    // 一天兩則貼文、一則限時，分開出現；草稿堆太多就先不寫
    val want = if (h < 14 || meta.mode == "auto") 1 else 2
    if (made < want && pending < 8) {
        pickLine(TeaBook.pack.posts) { it.on.isEmpty() && it.first == 0 }?.let { addDraft(it, "post") }
        if (made == 0) pickLine(TeaBook.pack.stories) { true }?.let { addDraft(it, "story") }
        teaSet("made" to (made + 1).toString())
    }
    val md = "%02d-%02d".format(LocalDate.now().monthValue, LocalDate.now().dayOfMonth)
    Alm.apply(db.recordDao().getById(Alm.SET)); if (md == teaMeta().birthday) teaEventLocked("birthday")
    bigDay(LocalDate.now())
    if (md == meta.anniv) teaEventLocked("anniv")
}

/** 生活裡發生了一件事 → 她可能會想貼一則。同一種事一天最多一次，一天最多兩件。 */
private suspend fun LifaRepository.teaEventLocked(type: String) {
    val m = teaMeta()
    if (m.mode == "self") return
    val ev = m.r.d("ev").split(',').filter { it.isNotBlank() }
    if (type in ev || ev.size >= 2 && type !in setOf("birthday", "anniv", "commission")) return
    if (db.socialPostDao().getAll().count { it.state == TeaState.DRAFT } >= 10) return
    pickLine(TeaBook.pack.posts) { it.on == type }?.let { addDraft(it, "post"); teaSet("ev" to (ev + type).joinToString(",")) }
}

suspend fun LifaRepository.teaEvent(type: String) = db.withTransaction { teaEventLocked(type) }

/** 掃一次「上次之後發生了什麼」，不用在每個功能裡各自通知。 */
suspend fun LifaRepository.teaScan() {
    val m = teaMeta()
    if (!m.started) return
    val last = TimeUtil.parse(m.lastScan) ?: return teaSet("lastScan" to TimeUtil.nowIso())
    fun new(iso: String) = TimeUtil.parse(iso)?.isAfter(last) == true
    val ev = LinkedHashSet<String>()
    val skills = db.lifeSkillDao().getAll()
    db.questDao().getAll().filter { it.doneAt.isNotBlank() && new(it.doneAt) }.forEach { q ->
        for (t in Links.questTags(q, skills)) when (t) {
            "commission" -> Unit
            "art" -> ev += "art"; "write" -> ev += "write"; "english", "study" -> ev += "study"; "manifest" -> ev += "affirm"; "shift", "dream" -> ev += "shift"
            "tarot" -> ev += "tarot"; "care" -> ev += "care"; "pets" -> ev += "pet"; "home" -> ev += "clean"; "money" -> ev += "save"; "social" -> ev += "social"
            "body" -> ev += if (Regex("吃|喝水|湯|餐").containsMatchIn(q.title)) "eat" else "move"
        }
    }
    if (db.bountyDao().getAll().any { new(it.sealedAt) }) ev += "commission"
    if (db.bossDao().getAll().any { new(it.defeatedAt) }) ev += "boss"
    if (db.coolingVaultDao().getAll().any { it.status == VaultStatus.RELEASED && new(it.resolvedAt) }) ev += "resist"
    if (db.tarotReadingDao().getAll().any { new(it.at) }) ev += "tarot"
    if (db.shiftLogDao().getAll().any { new(it.at) }) ev += "shift"
    if (db.tkLogDao().getAll().any { new(it.at) }) ev += "tk"
    if (db.petCareLogDao().getAll().any { new(it.at) }) ev += "pet"
    if (db.selfCareLogDao().getAll().any { new(it.at) }) ev += "care"
    db.journalDao().getAll().filter { new(it.at) }.forEach { j -> if (j.mood == "鬱期" || j.moodLevel <= 1) ev += "moodlow" else if (j.mood == "平穩") ev += "moodgood" }
    db.recordDao().getLight().filter { new(it.at) }.forEach { r ->
        when (r.kind) {
            Rec.CRAVE -> if (r.state == "passed") ev += "boat"
            Rec.DAYDONE -> ev += "rest"; Rec.SCHOOL -> if (r.state == "built") ev += "school"; Rec.DEX -> ev += "dex"
            // 點子庫：每天第一次做的那一下會留一筆 kitday
            "kitday" -> when (r.tag) { "comic" -> ev += "comic"; "novel" -> ev += "novel"; "palette" -> ev += "color"; "stay" -> ev += "stay"; "lamp" -> ev += "mush"; "place" -> ev += "outing"; "food" -> ev += "eat" }
            Ac.LESSON, Ac.ATTEND, CLASSLOG -> if (r.state == "done") ev += "class"
            Ac.WORK, Ac.EXAM, Homework.KIND -> ev += "study"; Ac.CLUB -> ev += "social"; Alm.KIND -> if (r.state == "done") ev += "rest"
            Rec.ARTWORK, Rec.PRACTICE -> ev += "art"; Rec.CORNER -> ev += "clean"; Rec.EVIDENCE -> ev += "affirm"; Rec.CARE -> ev += "care"
        }
    }
    if (db.recordDao().getKind(Rec.DESIGN).any { it.state == "賣出" && new(it.d("soldAt")) }) ev += "sold"
    if (db.recordDao().getById("std_${TimeUtil.today()}")?.let { it.num >= 60 && new(it.d("stop")) } == true) ev += "work"
    val ch = db.recordDao().getKind(Rec.PETREC).mineChores(); if (ch.isNotEmpty() && ch.all { it.d("day") == TimeUtil.nightDay().toString() } && ch.any { new(it.updatedAt) }) ev += "rabbit"
    if (ev.isEmpty()) return
    teaSet("lastScan" to TimeUtil.nowIso())
    db.withTransaction { ev.forEach { teaEventLocked(it) } }
}

/** 你點頭：貼出去。改過字就算你代她寫的。 */
suspend fun LifaRepository.teaApprove(id: String, text: String? = null) = db.withTransaction {
    val p = db.socialPostDao().getById(id) ?: return@withTransaction
    val now = TimeUtil.nowIso()
    val edited = text != null && text.trim() != p.text
    db.socialPostDao().upsert(p.copy(state = TeaState.LIVE, text = text?.trim() ?: p.text, source = if (edited) "proxy" else p.source, seen = true, at = now, expireAt = if (p.kind == "story") TimeUtil.isoPlusHours(24) else "", updatedAt = now))
    markLine(p.lineId, p.tags.firstOrNull().orEmpty(), "used")
    if (!edited) TeaBook.pack.posts.firstOrNull { it.id == p.lineId }?.let { npcComments(id, it.n) }
    teaCompanyLocked(if (edited) 2 else 1)
}

/** 「她不會這樣說」：這一句以後不再出現，同一類也會變少。 */
suspend fun LifaRepository.teaReject(id: String) = db.withTransaction {
    val p = db.socialPostDao().getById(id) ?: return@withTransaction
    markLine(p.lineId, p.tags.firstOrNull().orEmpty(), "rejected")
    db.socialPostDao().delete(p)
}

suspend fun LifaRepository.teaLater(id: String) { db.socialPostDao().getById(id)?.let { db.socialPostDao().delete(it) } }

suspend fun LifaRepository.teaMoreDrafts(): Int = db.withTransaction {
    var n = 0
    repeat(3) { pickLine(TeaBook.pack.posts) { it.on.isEmpty() && it.first == 0 }?.let { l -> addDraft(l, "post"); n++ } }
    n
}

/** 這則貼文大概是哪一種，留言才對得上。 */
fun teaKind(p: SocialPostEntity): String {
    val t = (p.text + " " + p.tags.joinToString(" ") + " " + p.card)
    fun has(vararg k: String) = k.any { it in t }
    return when {
        p.kind == "live" -> "live"
        TeaBook.needsCare(p.text) || p.mood in setOf("低落", "很低", "焦慮", "累") || has("好累", "難過", "想哭", "好煩", "撐") -> "low"
        p.card.startsWith("bounty") || has("委託", "交稿", "賣出") -> "commission"
        p.people.any { it.isNotBlank() } || has("OC", "角色", "物種", "茸兔", "幻絨") -> "oc"
        p.card.startsWith("art") || has("畫", "線稿", "草稿", "上色") -> "art"
        p.card.startsWith("tarot") || has("塔羅", "水晶", "月亮", "儀式", "顯化") -> "magic"
        has("貓", "兔", "狗", "毛孩", "Momo", "Lingo") -> "pet"
        has("吃", "喝", "餐", "麵", "鍋", "茶", "甜點", "奶茶") -> "food"
        has("今天的我", "穿", "頭髮", "自拍") -> "look"
        has("斯普拉遁", "寶可夢", "星露谷", "遊戲", "Toram") -> "game"
        has("英文", "單字", "讀書", "書") -> "study"
        has("整理", "打掃", "房間") -> "clean"
        has("寫", "小說", "故事") -> "write"
        has("天空", "散步", "風景", "公園", "雲", "樹") -> "scenery"
        p.mood in setOf("開心", "平靜", "閃亮") || has("開心", "太好了", "耶") -> "good"
        p.images.isEmpty() && p.text.trim().length in 1..4 -> "word"
        else -> "any"
    }
}

/** 你貼文之後：霖蘅擬一句留言等你看，國王有時候路過。 */
suspend fun LifaRepository.teaReact(post: SocialPostEntity) = db.withTransaction {
    val m = teaMeta()
    val kind = teaKind(post)
    val recent = db.socialCommentDao().getAll().takeLast(80).map { it.text }.toSet()
    fun pool(who: String, k: String) = TeaBook.pack.comments[k].orEmpty().filter { it[0] == who }.map { it[1] }.filter { it !in recent }
    val now = TimeUtil.nowIso()
    if (m.mode != "self") {
        val mine = pool("h", kind).ifEmpty { pool("h", "any") }
        val line = if (kind !in setOf("low", "live", "word", "any") && random.nextInt(5) == 0) pool("h", "any").randomOrNull(random) else mine.randomOrNull(random)
        if (line != null) {
            val auto = m.mode == "auto"
            db.socialCommentDao().upsert(SocialCommentEntity(TimeUtil.newId("sc"), post.id, TeaWho.HER, line, state = if (auto) TeaState.LIVE else TeaState.DRAFT, source = "draft", lineId = "c", at = now, updatedAt = now))
            if (auto) db.socialPostDao().getById(post.id)?.let { db.socialPostDao().upsert(it.copy(likedHer = true, updatedAt = now)) }
        }
    }
    val list = mutableListOf<List<String>>()
    if (m.morel && random.nextInt(100) < (if (kind == "low") 15 else 32)) (pool("K", kind).ifEmpty { pool("K", "any") }).randomOrNull(random)?.let { list += listOf("K", it) }
    npcComments(post.id, list); if (post.author == TeaWho.ME) mateComment(post, kind)
}

suspend fun LifaRepository.teaApproveComment(id: String, text: String? = null) = db.withTransaction {
    val c = db.socialCommentDao().getById(id) ?: return@withTransaction
    val now = TimeUtil.nowIso()
    val edited = text != null && text.trim() != c.text
    db.socialCommentDao().upsert(c.copy(state = TeaState.LIVE, text = text?.trim() ?: c.text, source = if (edited) "proxy" else c.source, at = now, updatedAt = now))
    db.socialPostDao().getById(c.postId)?.let { db.socialPostDao().upsert(it.copy(likedHer = true, updatedAt = now)) }
    teaCompanyLocked(1)
}

/** 換一句她可能會說的。 */
suspend fun LifaRepository.teaRerollComment(id: String) = db.withTransaction {
    val c = db.socialCommentDao().getById(id) ?: return@withTransaction
    val p = db.socialPostDao().getById(c.postId) ?: return@withTransaction
    val k = teaKind(p)
    val all = (TeaBook.pack.comments[k].orEmpty() + if (k == "low") emptyList() else TeaBook.pack.comments["any"].orEmpty()).filter { it[0] == "h" && it[1] != c.text }
    all.randomOrNull(random)?.let { db.socialCommentDao().upsert(c.copy(text = it[1], updatedAt = TimeUtil.nowIso())) }
}

/** 私訊：看你說了什麼，給三句她可能會說的話。 */
suspend fun LifaRepository.teaSuggest(text: String, kind: String = ""): Pair<String, List<String>> {
    val r = if (kind.isNotBlank()) TeaReply(kind, emptyList(), TeaBook.replies(kind)) else TeaBook.intentOf(text)
    val recent = db.socialMessageDao().getAll().takeLast(60).map { it.text }.toSet()
    val pool = r.t.filter { it !in recent }.ifEmpty { r.t }
    if (r.k == "crisis") return r.k to pool.take(3)
    // 偶爾先叫你的名字，再說話
    val call = who().tea.let { it.call.ifBlank { it.name } }
    fun named(t: String) = if (call.isNotBlank() && t.length > 7 && !t.startsWith("…") && !t.startsWith("「") && random.nextInt(4) == 0) "$call，$t" else t
    val more = if (pool.size >= 3) emptyList() else TeaBook.replies("fallback")
    return r.k to (pool.shuffled(random) + more.shuffled(random)).distinct().take(3).map { named(it) }
}

/** 代她寫、聊天、一起待著都算陪伴時間：一天合成一筆，親密度慢慢長。 */
suspend fun LifaRepository.teaCompany(minutes: Int) = db.withTransaction { teaCompanyLocked(minutes) }

private suspend fun LifaRepository.teaCompanyLocked(minutes: Int) {
    val t = db.tulpaDao().getAll().firstOrNull { RainneSetup.isRainne(it.name) } ?: db.tulpaDao().getAll().firstOrNull() ?: return
    val id = "fs_tea_" + TimeUtil.todayKey()
    val now = TimeUtil.nowIso()
    val old = db.forcingSessionDao().getById(id)
    val total = (old?.minutes ?: 0) + minutes
    db.forcingSessionDao().upsert((old ?: ForcingSessionEntity(id, t.id, "active", 0, "茶話", now, now)).copy(minutes = total, updatedAt = now))
    val up = total / 10 - (old?.minutes ?: 0) / 10 + if (old == null) 1 else 0
    if (up > 0) { db.tulpaDao().upsert(t.copy(intimacy = min(100, t.intimacy + up), updatedAt = now)); oneBond() }
}

/** 舊的雙人日記搬進茶話，一篇都不少（只做一次）。 */
suspend fun LifaRepository.teaImportDuo(): Int = db.withTransaction {
    if (teaMeta().r.d("duo") == "1") return@withTransaction 0
    val list = db.duoJournalDao().getAll().filter { it.id != "dg_r1" }.sortedBy { it.at }
    list.forEach { d -> db.socialMessageDao().upsert(SocialMessageEntity("dj_" + d.id, if (d.author == "me") TeaWho.ME else TeaWho.HER, d.text, source = if (d.author == "me") "me" else "proxy", at = d.at, updatedAt = TimeUtil.nowIso())) }
    teaSet("duo" to "1")
    list.size
}

/** 茶話想說的一句消息；沒有新的就是 null。 */
object TeaNotice {
    suspend fun LifaRepository.next(): String? {
        val m = teaMeta()
        if (!m.started || m.r.d("notify") == "0") return null
        teaTick()
        val said = m.r.d("said").split(',').filter { it.isNotBlank() }
        val today = TimeUtil.today()
        val posts = db.socialPostDao().getAll()
        val memory = posts.firstOrNull { p -> p.state == TeaState.LIVE && p.kind != "story" && TimeUtil.dateOf(p.at)?.let { it != today && (it == today.minusMonths(1) || it.year < today.year && it.monthValue == today.monthValue && it.dayOfMonth == today.dayOfMonth) } == true }
        val pick = listOfNotNull(
            memory?.let { "mem_$today" to "以前的今天，你們在這裡留了一則" },
            posts.filter { it.state == TeaState.DRAFT }.maxByOrNull { it.at }?.let { it.id to "她想貼一則新的，等你看過" },
            db.socialCommentDao().getAll().lastOrNull { it.author != TeaWho.ME && it.state == TeaState.LIVE && it.at > m.seenAt && TimeUtil.isPast(it.at) }?.let { it.id to "有人在你的貼文留言" },
        ).firstOrNull { it.first !in said } ?: return null
        teaSet("said" to (said + pick.first).takeLast(12).joinToString(","))
        return pick.second
    }
}

/** 大日子她會先傳一則：她的生日、考試週、Prom、成績出來。一件只說一次。 */
private suspend fun LifaRepository.bigDay(d: LocalDate) {
    val c = app.everley.lifaos.data.content.Campus; val md = "%02d-%02d".format(d.monthValue, d.dayOfMonth); val ev = c.today(d); val school = Ac.joined(Ac.me(db.recordDao().getKind(Ac.ME)))
    val say = when {
        md == app.everley.lifaos.data.content.Almanac.her -> "今天是我的生日。不用準備東西，晚上來小屋就好，我會留一塊有葉子的蛋糕給你。"
        !school -> null
        ev?.kind == "exam" && ev.from == d -> "考試週開始了。一晚只有一科，考完我在走廊等你，熱可可我帶。"
        ev?.en == "Orientation Week" && ev.from == d -> "這週不用上課，只要選課。選修你先挑，挑好給我看，我跟你說哪位老師的窗戶最大。"
        ev?.en == "Prom Night" && ev.from == d -> "今天晚上。你穿什麼都可以，我會認得。門口右邊那盞燈下面，我在那裡。"
        ev?.en == "Commencement" -> "這學期結束了。成績單先放著，跟我說你最喜歡的一堂課。"
        else -> null
    } ?: return
    val dao = db.socialMessageDao(); val id = "big_$d"; if (dao.getById(id) != null) return; val now = TimeUtil.nowIso(); dao.upsert(app.everley.lifaos.data.local.entity.SocialMessageEntity(id, TeaWho.HER, say, source = "life", seen = false, at = now, updatedAt = now))
}
