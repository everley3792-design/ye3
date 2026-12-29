package app.everley.lifaos.data.content

/** Optional personal timetable, not an obligation or a medical recommendation.
 * Slot numbers stay stable when the clock changes, so attendance and swaps survive. */
object DawnPlan {
    const val BALANCED = "dawn"
    const val FULL = "dawn_full"
    fun active(mode:String)=mode==BALANCED||mode==FULL
    fun workday(d:java.time.LocalDate,mode:String):Boolean=if(active(mode))d.dayOfWeek.value in setOf(1,2,4,5,6) else d.dayOfWeek.value<=5
    fun sourceDay(d:java.time.LocalDate,mode:String):java.time.LocalDate=if(active(mode)&&d.dayOfWeek.value in 4..6)d.minusDays(1) else d
    fun holiday(d:java.time.LocalDate,mode:String):Boolean {
        if(!active(mode))return Holidays.isOff(d)
        if(Holidays.year(d.year).any{it.date==d&&it.off&&it.set==HolidaySet.TW})return true
        if(d.year!=2027)return false
        val extra=listOf("02-04:02-10","02-27:03-01","04-03:04-06","04-30:05-02","10-09:10-11","10-23:10-25","12-24:12-26")
        return extra.any{r->val a=r.split(':');d in java.time.LocalDate.parse("2027-"+a[0])..java.time.LocalDate.parse("2027-"+a[1])}
    }
    fun displayDays(mode:String)=if(active(mode))listOf(0,1,3,4,5) else listOf(0,1,2,3,4)
    fun slots(mode:String):List<Pair<Int,Int>> = if(!active(mode)) Campus.SLOTS else listOf(330 to 380,390 to 440,(if(mode==FULL)1050 else 960).let{it to it+50},1110 to 1160)
    fun move(p:Period,mode:String):Period {
        if(!active(mode))return p
        val t=slots(mode).getOrNull(p.slot)?:return p
        return Period(p.slot,t.first,if(p.course.startsWith("exam-"))t.first+(p.to-p.from) else t.second,p.course,p.zh,p.en,p.note)
    }
    fun plan(stage:Int,work:Boolean,low:Boolean,classes:List<Period>,mode:String,outing:Boolean=false):List<Rhythm.Block>{
        val full=mode==FULL&&stage>=2&&!low
        val o=ArrayList<Rhythm.Block>()
        fun b(a:Int,z:Int,id:String,title:String,icon:String,kind:String,route:String="",note:String="",focus:Pair<Int,Int>?=null,key:String=""){
            if(z>a)o+=Rhythm.Block(a,z,id,title,icon,kind,route,note,focus,key)
        }
        b(0,300,"sleep_am","睡眠時段","sleep","rest","sats")
        b(300,315,"wake","起床、喝水、盥洗","sun","care","body")
        b(315,330,"bun_am","兔子：水、牧草、便盆","rabbit","care","pets/today")
        classes.forEach{c->b(c.from,c.to,"c${c.slot}",c.zh,Campus.icon(c.course),"class","academy",if(c.note.isNotBlank())c.note else "第 ${c.slot+1} 節",50 to 10,"class:${c.course}")}
        b(450,510,"breakfast","早餐、休息","rice","eat","food","有食物就先吃，不必等斷食時間")
        if(work&&low)b(510,570,"work_low","只做今天最小的一件","leaf","work","atelier","需要休息就停",25 to 5,"art")
        else if(work){
            if(full){
                b(510,720,"make1","創作：構思、草稿及製作","brush","work","atelier","包含短休息",50 to 10,"art")
                b(780,960,"make2","創作：完稿、精修與接案","palette","work","atelier","包含短休息",50 to 10,"art")
                b(960,990,"wrap","回覆、記帳、備份","folder","work","atelier","到時間收工",25 to 5,"biz")
            }else{
                b(510,if(stage==1)690 else 720,"make1","創作：構思、草稿","brush","work","atelier","包含短休息",50 to 10,"art")
                b(780,if(stage==1)840 else 900,"make2","完稿、接案與整理","palette","work","atelier","包含短休息",50 to 10,"art")
                if(stage>=2)b(900,930,"wrap","回覆、記帳、備份","folder","work","atelier","到時間收工",25 to 5,"biz")
            }
        }
        if(outing&&!work&&classes.isEmpty())b(540,660,"outing","出門走走（可選）","compass","rest","outing","太熱、下雨或累了就留在家")
        b(720,780,"lunch","午餐及休息","rice","eat","food")
        if(work&&!low&&!full)b(930,960,"walk","伸展、散個步","leaf","rest","outing")
        val dinner=if(mode==FULL)990 else 1020
        b(dinner,dinner+30,"dinner","晚餐","rice","eat","food","吃得到、吃得舒服比時間窗重要")
        b(dinner+30,dinner+60,"bun_pm","兔子放風、補水和清理","rabbit","care","pets/today")
        b(1170,1230,"bed","休息、盥洗、關燈準備睡覺","moon","care","sats")
        b(1230,1440,"sleep","睡眠時段","sleep","rest","sats")
        return o.sortedBy{it.from}
    }
}
