package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.content.Fsrs
import app.everley.lifaos.data.content.ReviewPolicy
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.temporal.ChronoUnit

const val CONCEPT_CARD = "concept_card"

/** Use the same FSRS engine as vocabulary, but keep concept and vocabulary histories independent. */
object ConceptCards {
    const val DAILY_LIMIT = 25
    fun due(rows: List<RecordEntity>, day: LocalDate): List<RecordEntity> {
        val date=day.toString()
        val gradedToday=rows.count{it.d("last")==date}
        val remaining=(DAILY_LIMIT-gradedToday).coerceAtLeast(0)
        return rows.filter { ReviewPolicy.canSchedule(it.state) && it.d("last")!=date && runCatching { LocalDate.parse(it.until.ifBlank { date }) <= day }.getOrDefault(false) }
            .sortedWith(compareBy<RecordEntity>{it.until.ifBlank{date}}.thenBy{it.at}).take(remaining)
    }
    fun next(card:RecordEntity, date:LocalDate, grade:Fsrs.Grade, now:String):RecordEntity {
        val last=runCatching{LocalDate.parse(card.d("last"))}.getOrNull()
        if(last==date||!ReviewPolicy.canSchedule(card.state))return card
        val elapsed=last?.let{ChronoUnit.DAYS.between(it,date).coerceAtLeast(0).toDouble()}?:0.0
        val m=Fsrs.next(if(card.num>0&&card.num2 in 1.0..10.0) Fsrs.Mem(card.num,card.num2) else null,elapsed,grade)
        // One scheduled assessment per day; a miss returns tomorrow. Optional practice is never a second grade.
        val interval=Fsrs.days(m,grade).coerceAtLeast(1)
        val reps=(card.d("reps").toIntOrNull()?:0)+1
        val lapses=(card.d("lapses").toIntOrNull()?:0)+if(grade==Fsrs.Grade.AGAIN)1 else 0
        val streak=ReviewPolicy.nextFailure(card.d("failureStreak").toIntOrNull()?:0,grade)
        val pause=ReviewPolicy.needsStudy(streak)
        return card.with("last" to date.toString(),"reps" to reps.toString(),"lapses" to lapses.toString(),"grade" to grade.name,"target" to "0.90","failureStreak" to streak.toString(),"studyReason" to if(pause)"repeated" else "")
            .copy(state=if(pause)ReviewPolicy.STUDY else card.state,num=m.s,num2=m.d,until=date.plusDays(interval.toLong()).toString(),updatedAt=now)
    }
}
suspend fun LifaRepository.addConceptCard(lesson:String,question:String,answer:String,hint:String=""):Boolean=db.withTransaction {
    val q=question.trim().take(350);val a=answer.trim().take(700)
    if(q.isBlank()||a.isBlank())return@withTransaction false
    val dao=db.recordDao()
    if(dao.getKind(CONCEPT_CARD).any{it.refId==lesson&&it.title==q&&it.body==a&&it.state!="off"})return@withTransaction false
    val now=TimeUtil.nowIso()
    dao.upsert(RecordEntity(TimeUtil.newId("cc"),CONCEPT_CARD,q,a,refId=lesson,until=TimeUtil.todayKey(),at=now,updatedAt=now,data=mapOf("hint" to hint.trim().take(250),"target" to "0.90")))
    true
}
suspend fun LifaRepository.gradeConceptCard(id:String,grade:Fsrs.Grade):Boolean=db.withTransaction {
    val dao=db.recordDao();val card=dao.getById(id)?:return@withTransaction false
    if(card.kind!=CONCEPT_CARD||ConceptCards.due(dao.getKind(CONCEPT_CARD),TimeUtil.today()).none{it.id==id})return@withTransaction false
    val changed=ConceptCards.next(card,TimeUtil.today(),grade,TimeUtil.nowIso())
    dao.upsert(changed)
    true
}

suspend fun LifaRepository.archiveConceptCard(id:String,hide:Boolean):Boolean=db.withTransaction {
    val dao=db.recordDao(); val card=dao.getById(id)?:return@withTransaction false
    if(card.kind!=CONCEPT_CARD)return@withTransaction false
    dao.upsert(card.copy(state=if(hide)"off" else card.d("beforeArchive").takeIf{it==ReviewPolicy.STUDY}.orEmpty(),updatedAt=TimeUtil.nowIso()).with("beforeArchive" to if(hide)card.state else ""))
    true
}


/** Pause to understand, without grading or deleting original progress. */
suspend fun LifaRepository.pauseConceptCard(id:String):Boolean=db.withTransaction{
    val dao=db.recordDao();val r=dao.getById(id)?:return@withTransaction false
    if(r.kind!=CONCEPT_CARD||!ReviewPolicy.canSchedule(r.state))return@withTransaction false
    dao.upsert(r.copy(state=ReviewPolicy.STUDY,updatedAt=TimeUtil.nowIso()).with("studyReason" to "understanding"))
    true
}
suspend fun LifaRepository.reviseConceptCard(id:String,question:String,answer:String,hint:String):Boolean=db.withTransaction{
    val dao=db.recordDao();val r=dao.getById(id)?:return@withTransaction false
    val q=question.trim().take(350);val a=answer.trim().take(700)
    if(r.kind!=CONCEPT_CARD||r.state!=ReviewPolicy.STUDY||q.isBlank()||a.isBlank())return@withTransaction false
    val changed=q!=r.title||a!=r.body
    val today=TimeUtil.today();val due=if(r.d("last")==today.toString())today.plusDays(1) else today
    var next=r.copy(title=q,body=a,state="",num=if(changed)0.0 else r.num,num2=if(changed)0.0 else r.num2,until=due.toString(),updatedAt=TimeUtil.nowIso())
        .with("hint" to hint.trim().take(250),"studyReason" to "","failureStreak" to "0","revision" to TimeUtil.nowIso())
    if(changed)next=next.with("reps" to "0","lapses" to "0","grade" to "")
    dao.upsert(next);true
}
