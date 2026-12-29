// File: app/src/main/java/app/everley/lifaos/data/repository/RepoAcademy.kt
package app.everley.lifaos.data.repository

import app.everley.lifaos.data.content.Period
import app.everley.lifaos.data.content.DawnPlan
import androidx.room.withTransaction
import app.everley.lifaos.data.content.Academy
import app.everley.lifaos.data.content.Campus
import app.everley.lifaos.data.content.School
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
    const val SWAP = "ac_swap"      // 換課（id acx_日期，data：第幾節 → 哪一科，off 是不上）
    fun me(l: List<RecordEntity>): RecordEntity = (l.firstOrNull { it.id == ME } ?: RecordEntity(ME, ME)).also(::sync)
    fun maxLoad(me:RecordEntity)=if(me.d("rhythmMode")==DawnPlan.FULL)4 else Campus.MAX
    fun load(me: RecordEntity): Int { sync(me); return me.d("load").toIntOrNull()?.coerceIn(1,maxLoad(me)) ?: 2 }
    fun periods(d:LocalDate,me:RecordEntity,load:Int,swap:Map<Int,String>):List<Period>{
        val mode=me.d("rhythmMode")
        if(DawnPlan.active(mode)&&!DawnPlan.workday(d,mode))return emptyList()
        if(DawnPlan.active(mode)&&(Campus.holiday(d)!=null||DawnPlan.holiday(d,mode)))return emptyList()
        val source=DawnPlan.sourceDay(d,mode)
        val base=if(!DawnPlan.active(mode)||Campus.around(source).any{it.kind=="exam"&&it.on(source)})Campus.day(source,load,swap)
         else if(Campus.breakTime(d))emptyList() else (0 until load.coerceIn(1,4)).mapNotNull{slot->
          val item=swap[slot]?:Campus.cell(source,slot)
          val id=when{swap.containsKey(slot)->item;slot==2&&d.dayOfWeek.value==4&&!Campus.term(d).en.startsWith("Summer")->Campus.electives(d).second;slot==2&&d.dayOfWeek.value==5&&mode==DawnPlan.FULL&&!Campus.term(d).en.startsWith("Summer")->"off";else->item}
          if(id=="off")null else {val n=Campus.name(id);val t=Campus.SLOTS[slot];Period(slot,t.first,t.second,id,n.first,n.second)}
         }
        if(!DawnPlan.active(mode))return base
        val more=base.toMutableList()
        // On a regular weekday, fill explicitly selected four-session mode with
        // independent practice, never on holidays/exam days or manually skipped slots.
        if(mode==DawnPlan.FULL&&base.isNotEmpty()&&base.none{it.course.startsWith("exam-")}){
            val extras=listOf(if(School.autumn(d))"eng12plus" else "eng11plus","math","science","social","chinese")
            for(slot in 0 until load.coerceIn(1,4)){
                if(more.any{it.slot==slot}||swap[slot]=="off")continue
                val x=extras.firstOrNull{c->more.none{it.course==c}&&me.d("wd_$c")!="1"&&Academy.course(c)!=null}?:continue
                val n=Campus.name(x);val t=Campus.SLOTS[slot]
                more+=Period(slot,t.first,t.second,x,n.first,n.second,"自主加修")
            }
        }
        return more.map{DawnPlan.move(it,mode)}.sortedBy{it.from}
    }
    /** 選修和難度寫在學生證上；讀到學生證就讓課表跟上 */
    fun sync(me: RecordEntity) {
        if (me.id != ME) return
        fun two(x: String, y: String, one: String, other: String): Pair<String, String> { val a = me.d(x).ifBlank { one }; return a to me.d(y).ifBlank { if (a == other) one else other } }
        val p = two("elA", "elB", "chardes", "tarotsym") to two("elA2", "elB2", "psych", "animal"); if (Campus.picks != p) Campus.picks = p
        val lv = School.CORES.plus(School.ELECT).associateWith { me.d("lv_$it").toIntOrNull() ?: 0 }; if (School.levels != lv) School.levels = lv
    }
    fun joined(me: RecordEntity): Boolean = me.d("since").isNotBlank()
    fun swap(l: List<RecordEntity>, d: LocalDate): Map<Int, String> = l.firstOrNull { it.id == "acx_$d" }?.data.orEmpty().mapNotNull { (k, v) -> k.toIntOrNull()?.takeIf { v.isNotBlank() }?.let { it to v } }.toMap()
    /** 這一天真的要上的課：低電量只留第一節，請假就沒有 */
    fun day(d: LocalDate, me: RecordEntity, swaps: List<RecordEntity>, sick: Boolean = false, low: Boolean = false): List<Period> = if (!joined(me) || sick) emptyList() else periods(d,me,load(me),swap(swaps,d)).filter { me.d("wd_${it.course}") != "1" }.let { if (low) it.take(1) else it }
    /** 這一科上課要去哪裡 */
    fun route(course: String, lessons: List<RecordEntity>, slot: Int = -1): String = if (course.startsWith("exam-")) "academy/paper-${course.drop(5)}" else if (course == "club") "academy/clubs" else next(course, lessons)?.let { if (slot >= 0) "academy/class-$slot" else "academy/lesson-${it.id}" } ?: when (course) { "exam", "quiz" -> "academy/exam"; "read" -> "books"; "pod" -> "academy/library"; "gram" -> "vocab/use"; "self" -> "academy/miss"; else -> "academy" }
    /** 英文程度：自己選的優先，再來是最近一次程度小測；都沒有就從國中程度開始 */
    val LEVELS = listOf("A2" to "國中", "B1" to "高中", "B2" to "中高級", "C1" to "高級")
    fun level(me: RecordEntity, tests: List<RecordEntity>): String = me.d("en").ifBlank { tests.maxByOrNull { it.at }?.let { t -> ((t.num + t.num2) / 2).let { if (it < 0.4) "A2" else if (it < 0.65) "B1" else if (it < 0.88) "B2" else "C1" } } ?: me.d("enSuggested").ifBlank { "A2" } }
    fun done(l: List<RecordEntity>): Set<String> = l.filter { it.state == "done" }.map { it.refId }.toSet()
    /** 這一門下一課上哪裡：還沒上過的第一課；都上完就從分數最低的開始複習 */
    fun next(course: String, l: List<RecordEntity>): Academy.Lesson? { val c = Academy.course(course) ?: return null; val d = done(l); return c.lessons.firstOrNull { it.id !in d } ?: c.lessons.minByOrNull { x -> l.firstOrNull { it.refId == x.id }?.num ?: 1.0 } }
    fun skill(course: String): String = when (course) { "drawing", "design", "arthistory", "film", "game", "chardes", "filmst", "gamedes" -> "sk_art"; "occult", "myth", "tarotsym", "occhist", "compmyth" -> "sk_witch"; "wonder" -> "sk_shift"; "eng11", "eng12", "eng11plus", "eng12plus" -> "sk_lang"; "alg2", "precalc", "micro", "startup" -> "sk_caravan"; "psych" -> "sk_heal"; "animal" -> "sk_beast"; "civics" -> "sk_social"; "chem", "bio" -> "sk_star"; "world", "club" -> "sk_social"; "nature" -> "sk_star"; "money", "business", "math" -> "sk_caravan"; "lit", "speak", "exam", "gram", "read", "self" -> "sk_lang"; "write", "chinese" -> "sk_write"; "science" -> "sk_star"; "social" -> "sk_social"; else -> "sk_write" }
}

/** 上完一課：第一次有經驗值；重上會留下比較好的分數。每十課自動收進證據簿一次。 */
suspend fun LifaRepository.lessonDone(id: String, share: Float, note: String = "", assessed: Boolean = true): Gain? = db.withTransaction {
    val x = Academy.lesson(id) ?: return@withTransaction null; val dao = db.recordDao(); val now = TimeUtil.nowIso()
    val old = dao.getById("al_$id"); val first = old?.state != "done"; val prior = old?.let { app.everley.lifaos.data.content.AssessmentMath.recorded(it.num,it.d("assessed")) }; val current = if(assessed) app.everley.lifaos.data.content.AssessmentMath.valid(share.toDouble()) else null; val best = listOfNotNull(prior,current).maxOrNull()
    dao.upsert((old ?: RecordEntity("al_$id", Ac.LESSON, refId = id)).copy(title = x.zh, tag = x.course, state = "done", num = best ?: 0.0, num2 = (old?.num2 ?: 0.0) + 1, at = if (first) now else old!!.at, updatedAt = now, body = note.ifBlank { old?.body.orEmpty() }).with("last" to now,"assessed" to if(best==null)"0" else "1"))
    // 考前的 Boss：這個單元複習到了就少一格
    val hit = examHit(x); fun Gain.tell() = also { g -> hit?.let { g.notes += if (it.defeated) "擊敗了「${it.bossName}」！" else "「${it.bossName}」少了一格" } }
    if (!first) return@withTransaction practiceSkill(Ac.skill(x.course), 6, "學院：${x.zh}", "lesson").tell()
    val n = dao.getKind(Ac.LESSON).count { it.state == "done" }
    if (n % 10 == 0) dao.upsert(RecordEntity("ev_ac_$n", Rec.EVIDENCE, "在學院上完第 $n 課", "我是這裡的學生。最近一課是《${x.zh}》。", at = now, updatedAt = now))
    val today = (campusPeriods(TimeUtil.today()) + campusPeriods(TimeUtil.today(), all = true)).firstOrNull { it.course == x.course }
    if (today != null && dao.getById("aca_${TimeUtil.today()}_${today.slot}") == null) today.let { dao.upsert(RecordEntity("aca_${TimeUtil.today()}_${it.slot}", Ac.ATTEND, x.zh, refId = it.course, state = "done", at = now, updatedAt = now)) }
    practiceSkill(Ac.skill(x.course), 14 + x.minutes / 3, "學院：${x.zh}", "lesson").tell()
}

/** 出席一節課；再點一次是取消。 */
suspend fun LifaRepository.attend(ref: String): Gain? {
    val dao = db.recordDao(); if (dao.getById(ref)?.state == "done") { dao.deleteById(ref); return null }
    val course = ref.substringAfterLast('_').toIntOrNull()?.let { s -> LocalDate.parse(ref.split('_')[1]).let { d -> campusPeriods(d) + campusPeriods(d, all = true) }.firstOrNull { it.slot == s } }; val now = TimeUtil.nowIso()
    dao.upsert(RecordEntity(ref, Ac.ATTEND, course?.zh.orEmpty(), refId = course?.course.orEmpty(), state = "done", at = now, updatedAt = now))
    return practiceSkill(Ac.skill(course?.course.orEmpty()), 8, "學院：${course?.zh.orEmpty()}", "lesson")
}

/** 那一天的課表，換過的課也算。[all] 四節都看，不管現在一天上幾節 */
suspend fun LifaRepository.campusPeriods(d: LocalDate, all: Boolean = false): List<Period> {
    val dao = db.recordDao(); val me = dao.getById(Ac.ME) ?: return emptyList(); val swap = Ac.swap(listOfNotNull(dao.getById("acx_$d")), d)
    return if (!Ac.joined(me) || !all && dao.getById("acs_$d") != null) emptyList() else Ac.periods(d,me,if (all) Ac.maxLoad(me) else if (saleWeek(d)) minOf(2, Ac.load(me)) else Ac.load(me), swap).filter { p -> me.d("wd_${p.course}") != "1" }.let { if (!all && d == TimeUtil.today() && St.mode(prefs.current().energy) == St.Mode.LOW) it.take(1) else it }
}

/** 開標或結標的那一天，課最多兩節，空出來的當商業實習 */
private suspend fun LifaRepository.saleWeek(d: LocalDate): Boolean = Joins.on("sale_light") && db.recordDao().getKind(St.LAUNCH).any { l -> l.state != "over" && listOf(l.at, l.until).any { St.iso(it)?.toLocalDate() == d } }

/** 換課：這一節改上別的；空白就是換回原本的 */
suspend fun LifaRepository.classSwap(d: LocalDate, slot: Int, to: String) {
    val dao = db.recordDao(); val now = TimeUtil.nowIso(); val r = dao.getById("acx_$d") ?: RecordEntity("acx_$d", Ac.SWAP, at = now)
    dao.upsert(r.with("$slot" to to).copy(updatedAt = now))
}

/** 調課：兩節互換。@return 換到哪一節；那天沒有課就是 null */
suspend fun LifaRepository.classMove(from: LocalDate, slot: Int, to: LocalDate, minute: Int): Period? = db.withTransaction {
    val a = campusPeriods(from).firstOrNull { it.slot == slot } ?: return@withTransaction null
    val b = campusPeriods(to).minByOrNull { kotlin.math.abs(it.from - minute) } ?: return@withTransaction null
    if (from == to && a.slot == b.slot) return@withTransaction null
    classSwap(from, a.slot, b.course); classSwap(to, b.slot, a.course); b
}

/** 今天的課，排進「今天」。沒註冊、請假、放假就沒有。 */
suspend fun LifaRepository.campusToday(d: LocalDate): List<DayItem> {
    if (!Joins.on("class_today")) return emptyList()
    val dao = db.recordDao(); val me = dao.getById(Ac.ME) ?: return emptyList()
    if (!Ac.joined(me) || me.d("today") == "0" || dao.getById("acs_$d") != null) return emptyList()
    val done = dao.getKind(Ac.ATTEND).filter { it.state == "done" }.map { it.id }.toSet(); val lessons = dao.getKind(Ac.LESSON)
    return campusPeriods(d).let { if (St.mode(prefs.current().energy) == St.Mode.LOW) it.take(1) else it }.map { p ->
        val k = "aca_${d}_${p.slot}"; val nx = Syllabus.tonight(p.course, d, Ac.load(me), lessons)?.first
        DayItem("ac:$k", DayKind.CLASS, k, Campus.icon(p.course), if (p.course.startsWith("exam-")) p.zh else "上課：${p.zh}", nx?.zh ?: "", LocalTime.of(p.from / 60, p.from % 60), k in done, route = Ac.route(p.course, lessons, p.slot))
    }.let { l -> l + schoolToday(d, l.isNotEmpty()) }
}

/** 考試成績 */
suspend fun LifaRepository.examDone(tag: String, title: String, share: Float, parts: Map<String, Float>, extra: Map<String, String> = emptyMap()): Gain? {
    val now = TimeUtil.nowIso()
    db.recordDao().upsert(RecordEntity(TimeUtil.newId("ex"), Ac.EXAM, title, tag = tag, num = share.toDouble(), at = now, updatedAt = now, data = mapOf("part" to if (tag == "term") examPart(TimeUtil.today()) else "") + parts.map { "p_" + it.key to "%.3f".format(java.util.Locale.US, it.value) }.toMap() + extra))
    return practiceSkill("sk_lang", 30, "考試：$title", "exam")
}

/** Change timetable without replacing the student record or attendance. */
suspend fun LifaRepository.setRhythmMode(mode:String)=db.withTransaction {
 val dao=db.recordDao();val now=TimeUtil.nowIso();val old=dao.getById(Ac.ME)?:RecordEntity(Ac.ME,Ac.ME,at=now)
 val safe=mode.takeIf(DawnPlan::active).orEmpty()
 val prior=old.d("rhythmMode");if(prior==safe)return@withTransaction
 val meta=dao.getById(Ry.ID)?:RecordEntity(Ry.ID,"meta",at=now)
 val originalStage=if(prior.isBlank())meta.d("stage") else meta.d("rhythmStageBefore")
 val chosenStage=when(safe){DawnPlan.FULL->"3";DawnPlan.BALANCED->"2";else->originalStage.ifBlank{"1"}}
 dao.upsert(meta.with("stage" to chosenStage,"rhythmStageBefore" to if(safe.isBlank())"" else originalStage,"on" to "1").copy(updatedAt=now))
 val original=if(prior.isBlank())old.d("load") else old.d("rhythmLoadBefore")
 val load=when(safe){DawnPlan.FULL->"4";DawnPlan.BALANCED->"3";else->original.ifBlank{"2"}}
 dao.upsert(old.with("rhythmMode" to safe,"rhythmLoadBefore" to if(safe.isBlank())"" else original,"load" to load).copy(updatedAt=now))
}
