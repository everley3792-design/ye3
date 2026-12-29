package app.everley.lifaos.data.content

/** Transparent suggestions from actual local observations; never infer missing actions. */
object NextSmallStep {
    data class Step(val key:String,val title:String,val reason:String,val route:String)
    fun choose(today:DayLook?,week:WeekOverviewSummaryInput,conceptDue:Int,load:Int,enabled:Set<Side1>):List<Step>{
        val result=ArrayList<Step>()
        if(Side1.STUDY in enabled&&conceptDue>0)result+=Step("learn","複習一個觀念","今天有 ${conceptDue.coerceAtMost(25)} 張到期概念卡；先挑 1–3 張就好。","academy/concepts")
        if(Side1.BODY in enabled&&today?.sleep?.let{it<5.5}==true)result.add(0,Step("rest","把今天的安排縮小","你記錄的睡眠少於 5.5 小時。先留出吃飯和休息時間。","body"))
        if(Side1.MAKE in enabled&&week.workDays>0&&load>0)result+=Step("work","接續一件工作","近七天有 ${week.workDays} 天工作或創作紀錄；挑一件可以在短時間內推進的事。","atelier")
        if(Side1.PEOPLE in enabled&&load>0&&week.outingDays==0)result+=Step("walk","如果想出門，走一小段","近七天沒有出門紀錄；不表示沒有出門。天氣和身體狀況合適再選。","outing")
        if(Side1.BODY in enabled&&week.mealDays==0)result+=Step("meal","記下手邊方便的一餐","這週尚無飲食紀錄，不知道你實際吃了什麼。可以先選一個現有餐點。","food/meal")
        return result.distinctBy{it.key}.take(2)
    }
    data class WeekOverviewSummaryInput(val workDays:Int,val outingDays:Int,val mealDays:Int)
}
