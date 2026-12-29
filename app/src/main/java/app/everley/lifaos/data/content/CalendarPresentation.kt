package app.everley.lifaos.data.content

import java.time.LocalDate
import java.time.LocalTime

/** Calendar presentation only; never invents timings or changes actual event records. */
object CalendarPresentation {
    enum class DayGroup { ALL_DAY, TIMED, UNSCHEDULED, OPTIONAL }
    fun optional(id:String):Boolean=listOf("ag:isle_","ag:pass_","ag:alm_","ag:almw_","ag:elect_").any{ id.startsWith(it) }
    fun group(allDay:Boolean,start:String):DayGroup = if(allDay) DayGroup.ALL_DAY else if(minutes(start)!=null) DayGroup.TIMED else DayGroup.UNSCHEDULED
    fun minutes(value:String):Int? = runCatching { LocalTime.parse(value.trim().padStart(5,'0')) }.getOrNull()?.let{it.hour*60+it.minute}
    fun timeText(allDay:Boolean,start:String,end:String):String {
        if(allDay)return "全天"
        val a=minutes(start)?:return "未定時間"
        val b=minutes(end)
        return hm(a)+(if(b!=null&&b>a)"–"+hm(b) else "")
    }
    private fun hm(m:Int) = "%02d:%02d".format(java.util.Locale.ROOT,m/60,m%60)
    fun monday(d:LocalDate)=d.minusDays(d.dayOfWeek.value-1L)
    fun week(d:LocalDate):List<LocalDate> = (0L..6L).map{monday(d).plusDays(it)}
    fun month(d:LocalDate):List<LocalDate> {
        val first=d.withDayOfMonth(1)
        val start=monday(first)
        val cells=((first.dayOfWeek.value-1+first.lengthOfMonth()+6)/7)*7
        return (0 until cells).map{start.plusDays(it.toLong())}
    }
    fun shift(d:LocalDate,view:String,direction:Long):LocalDate=when(view){
        "month" -> d.plusMonths(direction)
        "week","weeklist" -> d.plusWeeks(direction)
        "three" -> d.plusDays(3*direction)
        else -> d.plusDays(direction)
    }
    fun intersects(from:LocalDate,to:LocalDate,windowStart:LocalDate,windowEnd:LocalDate):Boolean = from<=to&&windowStart<=windowEnd&&from<=windowEnd&&to>=windowStart
    fun distinctDays(days:List<LocalDate>,year:Int,month:Int):Int=days.filter{it.year==year&&it.monthValue==month}.distinct().size
    fun weekday(d:LocalDate)="一二三四五六日"[d.dayOfWeek.value-1]
}
