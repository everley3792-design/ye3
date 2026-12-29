package app.everley.lifaos.data.content

/** Learning UX guardrails, not clinical or neuroscience claims. */
object ReviewPolicy {
    const val STUDY="study"
    const val FAILURES_BEFORE_PAUSE=4
    fun nextFailure(previous:Int,grade:Fsrs.Grade):Int=if(grade==Fsrs.Grade.AGAIN)(previous.coerceIn(0,FAILURES_BEFORE_PAUSE)+1).coerceAtMost(FAILURES_BEFORE_PAUSE) else 0
    fun needsStudy(streak:Int)=streak>=FAILURES_BEFORE_PAUSE
    fun gradedChoice(grade:Fsrs.Grade,usedHint:Boolean,guessed:Boolean):Fsrs.Grade=when{
        guessed->Fsrs.Grade.AGAIN
        usedHint&&grade!=Fsrs.Grade.AGAIN->Fsrs.Grade.HARD
        else->grade
    }
    fun canSchedule(state:String)=state!="off"&&state!=STUDY
}
/** Best-effort local pattern redaction, not a promise of anonymization. */
object TutorPrivacy{
    private val patterns=listOf(
        Regex("(?i)[A-Z0-9._%+\\-]+@[A-Z0-9.\\-]+\\.[A-Z]{2,}"),
        Regex("(?<![0-9])(?:\\+886[ -]?9|09)[0-9]{2}[ -]?[0-9]{3}[ -]?[0-9]{3}(?![0-9])"),
        Regex("(?i)(?<![A-Z0-9])[A-Z][12][0-9]{8}(?![0-9])"),
        Regex("(?im)^(?:password|passcode|密碼|驗證碼)\\s*[:：=]\\s*.+$")
    )
    fun redact(s:String):String=patterns.fold(s){acc,re->re.replace(acc,"[已隱藏]")}
}
