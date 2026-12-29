package app.everley.lifaos.data.content

/** Learning completion is not a numerical assessment. Missing evidence stays missing. */
object AssessmentMath {
    fun fraction(correct:Int,count:Int):Double?=if(count<=0)null else correct.coerceIn(0,count).toDouble()/count
    fun valid(x:Double?):Double?=x?.takeIf{it.isFinite()&&it in 0.0..1.0}
    fun weighted(parts:List<Pair<Double?,Int>>):Double?{
        val known=parts.mapNotNull{(score,weight)->valid(score)?.takeIf{weight>0}?.let{it to weight}}
        if(known.isEmpty())return null
        return known.sumOf{it.first*it.second}/known.sumOf{it.second}
    }
    /** Existing historical rows have no flag; preserve their score. New unassessed rows are null. */
    fun recorded(score:Double,assessment:String):Double?=if(assessment=="0")null else valid(score)
    fun sufficient(parts:List<Pair<Double?,Int>>,minWeight:Int=60):Boolean=
        parts.sumOf{(score,weight)->if(weight>0&&valid(score)!=null)weight else 0}>=minWeight
}
