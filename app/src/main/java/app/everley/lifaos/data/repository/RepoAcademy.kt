// File: app/src/main/java/app/everley/lifaos/data/repository/RepoAcademy.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.content.Academy
import app.everley.lifaos.data.content.Campus
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.LocalTime

/** 學院的紀錄。全部放在通用紀錄表，所以備份、還原、復原都自動有份。 */
object Ac {
    const val ME = "ac_me"          // 學生證（data：load 一天幾節、club、pin、since、evening）
    const val LESSON = "ac_lesson"  // 上過的課（refId 課的 id，num 小考對的比例）
    const val ATTEND = "ac_att"     // 出席（id aca_日期_節次）
    const val EXAM = "ac_exam"      // 考試（tag：place quiz mid final mock，num 比例，data 每科）
    const val WORK = "ac_work"      // 作業（body 內容，data：back 教授的話、by、voice）
    const val TALK = "ac_talk"      // 自言自語（num 秒數，data：voice、said）
    const val CLUB = "ac_club"      // 社團活動
    const val SICK = "ac_sick"      // 請假
    fun me(l: List<RecordEntity>): RecordEntity = l.firstOrNull { it.id == ME } ?: RecordEntity(ME, ME)
    fun load(me: RecordEntity): Int = me.d("load").toIntOrNull()?.coerceIn(1, 3) ?: 1
    fun joined(me: RecordEntity): Boolean = me.d("since").isNotBlank()
    fun evening(me: RecordEntity): Boolean = me.d("evening") != "0"
    fun done(l: List<RecordEntity>): Set<String> = l.filter { it.state == "done" }.map { it.refId }.toSet()
    /** 這一門下一課上哪裡：還沒上過的第一課；都上完就從分數最低的開始複習 */
    fun next(course: String, l: List<RecordEntity>): Academy.Lesson? { val c = Academy.course(course) ?: return null; val d = done(l); return c.lessons.firstOrNull { it.id !in d } ?: c.lessons.minByOrNull { x -> l.firstOrNull { it.refId == x.id }?.num ?: 1.0 } }
    fun skill(course: String): String = when (course) { "drawing", "design", "arthistory" -> "sk_art"; "occult" -> "sk_witch"; "money", "business", "math" -> "sk_caravan"; "lit", "speak", "exam" -> "sk_lang"; "write", "chinese" -> "sk_write"; "science" -> "sk_star"; "social" -> "sk_social"; else -> "sk_write" }
}

/** 上完一課：第一次有經驗值；重上會留下比較好的分數。每十課自動收進證據簿一次。 */
suspend fun LifaRepository.lessonDone(id: String, share: Float, note: String = ""): Gain? = db.withTransaction {
    val x = Academy.lesson(id) ?: return@withTransaction null; val dao = db.recordDao(); val now = TimeUtil.nowIso()
    val old = dao.getById("al_$id"); val first = old?.state != "done"
    dao.upsert((old ?: RecordEntity("al_$id", Ac.LESSON, refId = id)).copy(title = x.zh, tag = x.course, state = "done", num = maxOf(old?.num ?: 0.0, share.toDouble()), num2 = (old?.num2 ?: 0.0) + 1, at = if (first) now else old!!.at, updatedAt = now, body = note.ifBlank { old?.body.orEmpty() }).with("last" to now))
    if (!first) return@withTransaction practiceSkill(Ac.skill(x.course), 6)
    val n = dao.getKind(Ac.LESSON).count { it.state == "done" }
    if (n % 10 == 0) dao.upsert(RecordEntity("ev_ac_$n", Rec.EVIDENCE, "在學院上完第 $n 課", "我是這裡的學生。最近一課是《${x.zh}》。", at = now, updatedAt = now))
    db.recordDao().getById("aca_${TimeUtil.today()}_${Campus.day(TimeUtil.today(), 3).firstOrNull { it.course == x.course }?.slot}") ?: Campus.day(TimeUtil.today(), 3).firstOrNull { it.course == x.course }?.let { dao.upsert(RecordEntity("aca_${TimeUtil.today()}_${it.slot}", Ac.ATTEND, x.zh, refId = it.course, state = "done", at = now, updatedAt = now)) }
    practiceSkill(Ac.skill(x.course), 14 + x.minutes / 3)
}

/** 出席一節課；再點一次是取消。 */
suspend fun LifaRepository.attend(ref: String): Gain? {
    val dao = db.recordDao(); if (dao.getById(ref)?.state == "done") { dao.deleteById(ref); return null }
    val course = ref.substringAfterLast('_').toIntOrNull()?.let { s -> Campus.day(LocalDate.parse(ref.split('_')[1]), 3).firstOrNull { it.slot == s } }; val now = TimeUtil.nowIso()
    dao.upsert(RecordEntity(ref, Ac.ATTEND, course?.zh.orEmpty(), refId = course?.course.orEmpty(), state = "done", at = now, updatedAt = now))
    return practiceSkill(Ac.skill(course?.course.orEmpty()), 8)
}

/** 今天的課，排進「今天」。沒註冊、請假、放假就沒有。 */
suspend fun LifaRepository.campusToday(d: LocalDate): List<DayItem> {
    if (!Joins.on("class_today")) return emptyList()
    val dao = db.recordDao(); val me = dao.getById(Ac.ME) ?: return emptyList()
    if (!Ac.joined(me) || me.d("today") == "0" || dao.getById("acs_$d") != null) return emptyList()
    val done = dao.getKind(Ac.ATTEND).filter { it.state == "done" }.map { it.id }.toSet(); val lessons = dao.getKind(Ac.LESSON)
    return Campus.day(d, Ac.load(me), Ac.evening(me)).map { p ->
        val k = "aca_${d}_${p.slot}"; val nx = Ac.next(p.course, lessons)
        DayItem("ac:$k", DayKind.CLASS, k, Campus.icon(p.course), "上課：${p.zh}", nx?.zh ?: "", LocalTime.of(p.from / 60, p.from % 60), k in done, route = if (nx != null) "academy/lesson-${nx.id}" else "academy")
    }
}

/** 考試成績 */
suspend fun LifaRepository.examDone(tag: String, title: String, share: Float, parts: Map<String, Float>, extra: Map<String, String> = emptyMap()): Gain? {
    val now = TimeUtil.nowIso()
    db.recordDao().upsert(RecordEntity(TimeUtil.newId("ex"), Ac.EXAM, title, tag = tag, num = share.toDouble(), at = now, updatedAt = now, data = parts.map { "p_" + it.key to "%.3f".format(java.util.Locale.US, it.value) }.toMap() + extra))
    return practiceSkill("sk_lang", 30)
}
