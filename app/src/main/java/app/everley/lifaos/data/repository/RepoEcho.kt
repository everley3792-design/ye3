// File: app/src/main/java/app/everley/lifaos/data/repository/RepoEcho.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.content.Academy
import app.everley.lifaos.data.content.Campus
import app.everley.lifaos.data.local.entity.QuestStatus
import app.everley.lifaos.data.local.entity.QuestTier
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

/** 技能紀錄要寫「從哪裡來」。畫面呼叫時順手帶著那件事的名字，不用每個地方都再寫一次。 */
class Why(val text: String) : AbstractCoroutineContextElement(Why) { companion object Key : CoroutineContext.Key<Why> }

/** 在學院、工作室、書架真的做完一件事，任務公會聽得到。 */
object Echo {
    /** [once] 相同的算同一種：讀完一章和讀了十分鐘，不會各打一個勾。[skill] 空白是看當下那一門課 */
    class Act(val id: String, val zh: String, val icon: String, val skill: String, val route: String, val words: Regex, val once: String = id)
    private val READING = Regex("閱讀|看書|讀書|讀.{0,4}(章|頁|本|書)|[Rr]ead")
    val all = listOf(
        Act("lesson", "上完一課", "school", "", "academy", Regex("上.{0,2}(一堂|一節|一)課|學院上課|去上課")),
        Act("work", "交一份作業", "feather", "", "academy/work", Regex("(寫|交|做).{0,3}作業")),
        Act("review", "複習一次", "refresh", "sk_write", "academy/review", Regex("複習(?!.{0,4}單字)|錯題")),
        Act("exam", "考完一份卷子", "crown", "", "academy/exam", Regex("模擬考|寫.{0,3}(考卷|卷子)")),
        Act("word", "背十個單字", "abc", "sk_lang", "vocab", Regex("單字|背.{0,3}字")),
        Act("chapter", "讀完一章", "book", "sk_write", "books", READING, "read"),
        Act("read", "讀書十分鐘", "book", "sk_write", "books", READING, "read"),
        Act("focus", "專注十五分鐘", "timer", "", "timers", Regex("專注|番茄")),
        Act("studio", "工作室收工", "moon", "sk_art", "atelier/office", Regex("工作室|打卡")),
        Act("step", "作品往前一步", "brush", "sk_art", "atelier/case", Regex("作品.{0,4}(一步|進度)|委託.{0,4}(一步|進度)")),
        Act("job", "交件", "pin", "sk_caravan", "bounty", Regex("交件|交稿")),
        Act("post", "發一則宣傳", "chat", "sk_caravan", "atelier/plan", Regex("宣傳|發.{0,3}貼文")),
        Act("tiny", "做一張小籤", "jar", "sk_star", "tiny", Regex("小籤|小習慣")),
    )
    private const val TAG = "do:"
    fun key(id: String) = TAG + id
    fun act(id: String) = all.firstOrNull { it.id == id }
    /** 這個任務綁了哪件事 */
    fun of(stat: String): Act? = if (stat.startsWith(TAG)) act(stat.removePrefix(TAG)) else null
    private val TIERS = setOf(QuestTier.DAILY, QuestTier.WEEKLY, QuestTier.LOW)
    /** 沒綁的時候看名字猜，只猜每天、每週和低電量這三階 */
    fun guess(title: String, tier: String): Act? = if (tier in TIERS) all.firstOrNull { it.words.containsMatchIn(title) } else null

    /** 哪些事會養大這個技能：這學期的課，和做得到的事。(名字, 圖示, 去哪裡) */
    fun feeds(skill: String, courses: Collection<String>): List<Triple<String, String, String>> =
        courses.distinct().filter { Academy.course(it) != null && Ac.skill(it) == skill }.map { Triple(Campus.name(it).first, Campus.icon(it), "academy/course-$it") } + all.filter { it.skill == skill && it.id != "read" }.map { Triple(it.zh, it.icon, it.route) }
}

/**
 * 做完一件事：綁著它的任務都往前一格；一個都沒綁的話，名字對得上的那一個打勾，一天一次。
 * 打勾走原本的蓋章，獎勵、寶箱、主線鏈都照舊。
 */
suspend fun LifaRepository.echo(act: String, g: Gain? = null): List<String> {
    val a = Echo.act(act) ?: return emptyList(); if (!Joins.on(if (a.once == "read") "read_quest" else "act_quest")) return emptyList()
    val dao = db.recordDao(); val open = db.questDao().getAll().filter { q -> q.status == QuestStatus.OPEN && q.subtasks.all { it.done } }
    val keys = Echo.all.filter { it.id == act }.map { Echo.key(it.id) }; val bound = open.filter { it.trackStat in keys }; val mark = "ec_${TimeUtil.todayKey()}_${a.once}"
    val pick = bound.ifEmpty { if (dao.getById(mark) != null) emptyList() else listOfNotNull(open.filter { it.trackStat.isBlank() && Echo.guess(it.title, it.tier)?.once == a.once }.minByOrNull { it.sortOrder }) }
    val out = ArrayList<String>()
    pick.forEach { q -> when (val r = runCatching { completeQuest(q.id) }.getOrNull()) {
        is QuestOutcome.Completed -> { out += q.title; g?.notes?.add("任務「${q.title}」打勾了") }
        is QuestOutcome.Progressed -> { out += q.title; g?.notes?.add("任務「${q.title}」${r.quest.progress}/${r.quest.target}") }
        else -> Unit
    } }
    if (out.isNotEmpty() && bound.isEmpty()) { val now = TimeUtil.nowIso(); dao.upsert(RecordEntity(mark, "echo", a.zh, at = now, updatedAt = now)) }
    return out
}

// ───────────── 這週的學院和工作 ─────────────

/** 一格：做了幾次、這週想要幾次。數字都從原本的紀錄算，不用另外記。 */
class WeekRow(val id: String, val zh: String, val icon: String, val have: Int, val want: Int, val unit: String, val route: String, val skill: String, val got: Boolean) { val full get() = have >= want }
const val WEEKBOARD = "week_board"
fun weekBoardId(d: LocalDate) = "wk_${TimeUtil.weekStart(d)}"

suspend fun LifaRepository.weekBoard(d: LocalDate = TimeUtil.today()): List<WeekRow> {
    val dao = db.recordDao(); val a = TimeUtil.weekStart(d); val z = a.plusDays(6); val low = prefs.current().energy == EnergyMode.LOW; val got = dao.getById(weekBoardId(d))
    fun inn(s: String) = TimeUtil.dateOf(s)?.let { it in a..z } == true
    fun want(n: Int) = if (low) ((n + 1) / 2).coerceAtLeast(1) else n
    val out = ArrayList<WeekRow>(); fun row(id: String, zh: String, icon: String, have: Int, n: Int, unit: String, route: String, skill: String) { out += WeekRow(id, zh, icon, have, want(n), unit, route, skill, got?.d(id) == "1") }
    val me = dao.getById(Ac.ME)
    if (me != null && Ac.joined(me)) {
        val n = (0L..6L).sumOf { i -> Campus.day(a.plusDays(i), Ac.load(me)).count { !it.course.startsWith("exam-") } }
        if (n > 0) {
            val done = dao.getKind(CLASSLOG).filter { it.state == "done" && inn(it.at) }.map { it.refId } + dao.getKind(Ac.LESSON).filter { it.state == "done" && inn(it.d("last").ifBlank { it.at }) }.map { it.refId }
            row("lesson", "上課", "school", done.distinct().size, ((n + 1) / 2).coerceIn(2, 8), "課", "academy", "sk_write")
            row("work", "交作業", "feather", dao.getKind(Ac.WORK).count { inn(it.at) && it.d("kind") != "chat" }, 2, "份", "academy/work", "sk_write")
        }
    }
    row("read", "讀書", "book", dao.getKind("bk_ch").count { it.state == "done" && inn(it.at) }, 2, "章", "books", "sk_lang")
    row("studio", "工作室", "brush", dao.getKind(St.DAY).count { it.num >= 60 && inn(it.at) }, 4, "天", "atelier/office", "sk_art")
    row("post", "宣傳", "chat", dao.getKind(St.POST).filter { inn(it.at) }.distinctBy { it.d("plan").ifBlank { it.id } }.size, 2, "則", "atelier/plan", "sk_caravan")
    row("tiny", "小習慣", "jar", dao.getKind(Desk.DRAW).count { it.state == "done" && it.tag != "f" && inn(it.updatedAt.ifBlank { it.at }) }, 3, "張", "tiny", "sk_star")
    return out
}

/** 一格滿了，蓋章領獎。全部蓋完多一張扭蛋券。 */
suspend fun LifaRepository.weekClaim(id: String): Gain? = db.withTransaction {
    val d = TimeUtil.today(); val l = weekBoard(d); val x = l.firstOrNull { it.id == id } ?: return@withTransaction null; if (!x.full || x.got) return@withTransaction null
    val dao = db.recordDao(); val now = TimeUtil.nowIso(); val r = dao.getById(weekBoardId(d)) ?: RecordEntity(weekBoardId(d), WEEKBOARD, "這週的學院和工作", at = now); dao.upsert(r.with(id to "1").copy(updatedAt = now))
    val g = Gain(); val last = l.all { it.got || it.id == id }; storePlayer(stamp(award(loadPlayer(), loadRules(), 120, if (last) 1 else 0, g), g)); skillGain(x.skill, 10, "這週的${x.zh}", g); if (last) g.notes += "這週的都蓋完了"; g
}

/** 這學期排在課表上的科目 */
suspend fun LifaRepository.termCourses(d: LocalDate = TimeUtil.today()): List<String> {
    val me = db.recordDao().getById(Ac.ME) ?: return emptyList(); if (!Ac.joined(me)) return emptyList(); val a = TimeUtil.weekStart(d)
    for (w in 0L..5L) { val l = (0L..6L).flatMap { i -> Campus.day(a.plusDays(w * 7 + i), Campus.MAX).map { it.course } }.filter { !it.startsWith("exam-") && it != "club" }.distinct(); if (l.size > 2) return l }
    return emptyList()
}
