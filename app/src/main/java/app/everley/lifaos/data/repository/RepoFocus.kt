// File: app/src/main/java/app/everley/lifaos/data/repository/RepoFocus.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.content.Academy
import app.everley.lifaos.data.content.Campus
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import kotlin.math.max

/**
 * 計時器要記到哪一件事。[key] 寫在專注紀錄裡：任務是它的編號，其他用 on: 開頭。
 * [skill] 練哪一項技能；[tags] 用來找對得上的 Boss。
 */
class Subject(val key: String, val zh: String, val icon: String, val skill: String, val tags: List<String>, val group: String = "", val focus: Pair<Int, Int> = 25 to 5) {
    companion object {
        const val ON = "on:"
        /** 固定的幾種；名字短，一眼找得到 */
        val basic = listOf(
            Subject("on:art", "畫畫", "brush", "sk_art", listOf("art"), "做點什麼"), Subject("on:biz", "回訊與記帳", "chat", "sk_caravan", listOf("commission", "money", "social"), "做點什麼"),
            Subject("on:english", "英文", "feather", "sk_lang", listOf("english", "study"), "做點什麼"), Subject("on:study", "讀書", "book", "sk_write", listOf("study"), "做點什麼"),
            Subject("on:write", "寫作", "scroll", "sk_write", listOf("write"), "做點什麼"), Subject("on:home", "整理房間", "broom", "sk_home", listOf("home"), "做點什麼"),
            Subject("on:pets", "照顧兔子", "rabbit", "sk_beast", listOf("pets"), "做點什麼"), Subject("on:spirit", "塔羅與巫術", "moon", "sk_witch", listOf("tarot", "crystal"), "做點什麼"),
        )
        private val COURSE_TAGS = mapOf("drawing" to "art", "design" to "art", "arthistory" to "art", "occult" to "tarot", "money" to "money", "business" to "money", "write" to "write", "chinese" to "write", "lit" to "english", "speak" to "english", "gram" to "english", "read" to "english", "self" to "english", "exam" to "english")
        fun course(id: String): Subject = Subject("on:class:$id", Campus.name(id).first, Campus.icon(id), Ac.skill(id), listOfNotNull("study", COURSE_TAGS[id]), "今天的課", 50 to 10)
        fun job(b: BountyEntity): Subject = Subject("on:job:${b.id}", b.title, "pin", "sk_art", listOf("commission", "art"), "委託")
        /** 不用讀資料庫就認得出來的 */
        fun plain(key: String): Subject? = basic.firstOrNull { it.key == key } ?: key.takeIf { it.startsWith("on:class:") }?.let { course(it.removePrefix("on:class:")) }
    }
}

/** 一開始附的範例，名字還沒改過的 */
private val SAMPLES = mapOf("gb_oc" to "OC 角色設計（全身＋三視圖）", "gb_adopt" to "汐尾絨兔領養設計販售", "gb_01" to "狐耳旅人 OC 全身設計", "gb_02" to "Q 版頭像 ×2", "cm_01" to "狐耳旅人 OC 全身設計", "cm_02" to "Q 版頭像 ×2", "cm_03" to "貼圖風 OC 小頭像")
val BountyEntity.sample: Boolean get() = SAMPLES[id] == title
/** 真的案子：寫給自己和角色的公會委託、還有範例都不算 */
val BountyEntity.real: Boolean get() = kind != "creative" && !sample

suspend fun LifaRepository.subjectOf(key: String): Subject? {
    if (key.isBlank()) return null
    Subject.plain(key)?.let { return it }
    if (key.startsWith("on:job:")) return db.bountyDao().getById(key.removePrefix("on:job:"))?.let { Subject.job(it) }
    if (key.startsWith("on:goal:")) return db.recordDao().getById(key.removePrefix("on:goal:"))?.let { Subject(key, it.title, "target", "sk_manifest", listOf("manifest"), "大目標", 50 to 10) }
    val q = db.questDao().getById(key) ?: return null; val skills = db.lifeSkillDao().getAll()
    return Subject(q.id, q.title, "flag", q.skillId.ifBlank { Links.skillPlan(q, skills).prim.ifBlank { guessSkill(q) } }, Links.questTags(q, skills), "任務")
}

/** 專注完：委託記工時、課記出席、工作室記今天的分鐘。同一段時間只算一次。 */
internal suspend fun LifaRepository.focusSpread(key: String, minutes: Int, source: String) {
    val dao = db.recordDao(); val now = TimeUtil.nowIso(); val d = TimeUtil.today()
    if (key.startsWith("on:job:") && source != "job") {
        val id = key.removePrefix("on:job:"); val b = db.bountyDao().getById(id)
        if (b != null) { val x = dao.getById("cx_$id") ?: RecordEntity("cx_$id", Rec.COMMX, title = b.title, at = now); dao.upsert(x.copy(num = x.num + minutes / 60.0, updatedAt = now)); dao.upsert(RecordEntity(TimeUtil.newId("wl"), "worklog", b.title, refId = id, num = minutes.toDouble(), at = now)) }
    }
    // 工作室正在開工的話，那段時間收工時會一起算，這裡就不重複加
    if (key.startsWith("on:job:") || key == "on:art" || key == "on:biz") stDay().let { if (it.d("on").isBlank()) dao.upsert(it.copy(num = it.num + minutes, updatedAt = now).with("stop" to now)) }
    if (key.startsWith("on:class:") && minutes >= 20) {
        val c = key.removePrefix("on:class:"); val p = campusPeriods(d).firstOrNull { it.course == c && dao.getById("aca_${d}_${it.slot}")?.state != "done" }
        if (p != null) dao.upsert(RecordEntity("aca_${d}_${p.slot}", Ac.ATTEND, p.zh, refId = c, state = "done", at = now, updatedAt = now))
    }
}

// ───────────────────────────── Boss 對應真的大事 ─────────────────────────────

/** 哪一隻 Boss 對應哪件事。id 是 bl_加上 Boss 的編號；refId 是 [Subject] 的 key 或標籤。 */
object BossLink {
    const val KIND = "boss_link"
    fun id(boss: String) = "bl_$boss"
    /** 考試的 Boss：考前兩週出現 */
    const val AHEAD = 14L
    class Shape(val name: String, val shape: String, val color: String, val line: String)
    val exam = Shape("考卷石像", "ghost", "#8B9DF2", "牠翻到最後一頁了。你也是。"); val job = Shape("交稿巨人", "slime", "#D98F3E", "只剩收尾了，一筆一筆來。"); val goal = Shape("遠山", "fog", "#77C35B", "看得到山頂了。")
}

suspend fun LifaRepository.bossLinks(): Map<String, String> = db.recordDao().getKind(BossLink.KIND).associate { it.id.removePrefix("bl_") to it.refId }

/** 這段專注打得到哪一隻：對應同一件事的先，再來是弱點對得上的，再來是沒有指定弱點的目標。都沒有就不打。 */
internal suspend fun LifaRepository.bossFor(target: String, key: String, tags: List<String>): BossEntity? {
    val l = db.bossDao().getAll().filter { it.status == "active" && it.unit == BossUnit.MINUTES }; val links = bossLinks()
    if (key.isNotBlank()) l.firstOrNull { links[it.id] == key }?.let { return it }
    val free = l.filter { links[it.id].isNullOrBlank() }; val now = free.firstOrNull { it.id == target }
    if (tags.isEmpty()) return now ?: free.firstOrNull().takeIf { key.isBlank() }
    val names = tags.map { LifaTags.name(it) }
    fun weak(b: BossEntity) = b.weak.split(',', '，').map { it.trim() }.filter { it.isNotEmpty() }
    return now?.takeIf { weak(it).isEmpty() || weak(it).any { w -> w in names } } ?: free.firstOrNull { weak(it).any { w -> w in names } } ?: free.firstOrNull { weak(it).isEmpty() }
}

private suspend fun LifaRepository.bossMake(id: String, s: BossLink.Shape, name: String, desc: String, hp: Int, key: String, steps: List<BossStep> = emptyList(), seals: Int = 0): BossEntity {
    val now = TimeUtil.nowIso()
    val b = BossEntity(id = id, name = name, shape = s.shape, colorHex = s.color, desc = desc, unit = if (steps.isEmpty()) BossUnit.MINUTES else BossUnit.STEPS, hpMax = if (steps.isEmpty()) hp else steps.size, hp = if (steps.isEmpty()) hp else steps.size, steps = steps, rewardBells = 400, rewardTickets = 2, rewardSeals = seals, phaseLine = s.line, updatedAt = now)
    db.bossDao().upsert(b); db.recordDao().upsert(RecordEntity(BossLink.id(id), BossLink.KIND, name, refId = key, at = now, updatedAt = now))
    return b
}

/** 一件委託變成 Boss：血量照估的工時。 */
suspend fun LifaRepository.bossFromJob(b: BountyEntity, hours: Double): BossEntity = db.withTransaction { bossMake("boss_job_${b.id}", BossLink.job, b.title, "交稿之前，畫這一件的每一分鐘都算。", max(30, (hours * 60).toInt()), "on:job:${b.id}", seals = 1) }
/** 一個大目標變成 Boss：血量是專注的分鐘，隨便哪種專注都算不到，只算你選了它的時候。 */
suspend fun LifaRepository.bossFromGoal(g: RecordEntity, hours: Int): BossEntity = db.withTransaction { bossMake("boss_goal_${g.id}", BossLink.goal, g.title, "只有為了這件事的專注打得到牠。", max(1, hours) * 60, "on:goal:${g.id}", seals = 1) }

/** 考前兩週，還沒複習的單元變成一隻 Boss。沒上過課就沒有。@return 剛出現的那隻 */
suspend fun LifaRepository.examBoss(d: LocalDate = TimeUtil.today()): BossEntity? = db.withTransaction {
    val dao = db.recordDao(); val me = dao.getById(Ac.ME) ?: return@withTransaction null; if (!Ac.joined(me)) return@withTransaction null
    val e = Campus.around(d).filter { it.kind == "exam" && d <= it.to && d >= it.from.minusDays(BossLink.AHEAD) }.minByOrNull { it.from } ?: return@withTransaction null
    val id = "boss_exam_${e.from}"; if (db.bossDao().getById(id) != null || dao.getById(BossLink.id(id)) != null) return@withTransaction null
    val units = dao.getKind(Ac.LESSON).filter { it.state == "done" }.mapNotNull { r -> Academy.lesson(r.refId)?.let { it to r.num } }.groupBy { it.first.course + "|" + it.first.unit }.entries.sortedBy { x -> x.value.map { it.second }.average() }.take(8)
    if (units.isEmpty()) return@withTransaction null
    val steps = units.map { (k, l) -> BossStep(id = "u:$k", text = "複習 ${Campus.name(l[0].first.course).first}・${l[0].first.unit}", done = false) }
    bossMake(id, BossLink.exam, e.zh, "重上那個單元的任何一課，就打到牠一下。", 0, "on:exam", steps, seals = 1)
}

/** 複習了一課：考試 Boss 有這個單元就打一下。 */
internal suspend fun LifaRepository.examHit(lesson: Academy.Lesson): HitResult? {
    val k = "u:${lesson.course}|${lesson.unit}"
    val b = db.bossDao().getAll().firstOrNull { it.status == "active" && it.id.startsWith("boss_exam_") && it.steps.any { s -> s.id == k && !s.done } } ?: return null
    return bossStep(b.id, k)
}

/** 事情真的做完了：對應的 Boss 直接倒下。 */
internal suspend fun LifaRepository.bossFinish(key: String, p: PlayerStateEntity, r: GameRulesEntity, g: Gain): PlayerStateEntity {
    val id = bossLinks().entries.firstOrNull { it.value == key }?.key ?: return p
    val b = db.bossDao().getById(id)?.takeIf { it.status == "active" } ?: return p
    return defeatBossLocked(p, r, b, g).first
}
