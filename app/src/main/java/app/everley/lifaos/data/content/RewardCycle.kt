package app.everley.lifaos.data.content

import app.everley.lifaos.data.local.entity.QuestTier
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

/** Undo corrects completion, never takes or awards currency a second time. */
object RewardCycle{
    fun key(id:String,tier:String,date:LocalDate):String{
        val cycle=when(tier){
            QuestTier.DAILY,QuestTier.LOW->date.toString()
            QuestTier.WEEKLY->TimeUtil.weekStart(date).toString()
            QuestTier.MONTHLY->date.toString().take(7)
            QuestTier.SEASONAL->TimeUtil.seasonOf(date).key
            QuestTier.YEARLY->date.year.toString()
            else->"once"
        }
        return "paid_quest_${id}_${tier}_${cycle}"
    }
    fun cost(per:Int,draws:Int):Long=per.coerceAtLeast(0).toLong()*draws.coerceAtLeast(0)
    fun remaining(cap:Int,spent:Int):Long=if(cap<0)Long.MAX_VALUE else (cap.toLong()-spent.coerceAtLeast(0)).coerceAtLeast(0)
    fun prizeFits(cost:Int,remaining:Long,available:Long):Boolean=cost<=0||cost.toLong()<=remaining&&cost.toLong()<=available.coerceAtLeast(0)
}
