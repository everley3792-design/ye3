package app.everley.lifaos.data.content

import java.time.LocalDate

/** Suggestions use only user-reported items, not assumed access or health status. */
object FoodAvailability {
    fun names(raw:String):Set<String> = raw.split('、',',','，','\n',';','；').map{it.trim()}.filter{it.isNotEmpty()}.take(30).toSet()
    fun usable(expiry:String,today:LocalDate):Boolean {
        if(expiry.isBlank())return true // date unknown: not assumed expired; UI asks to check condition.
        val date=runCatching{LocalDate.parse(expiry.take(10))}.getOrNull()?:return false
        return !date.isBefore(today)
    }
    private fun normalized(x:String)=x.trim().lowercase().replace(" ","").replace("　","")
    fun match(a:String,b:String):Boolean {
        val n=normalized(a);val f=normalized(b)
        return n.isNotEmpty()&&f.isNotEmpty()&&(n==f||n.length>=2&&f.length>=2&&(n.contains(f)||f.contains(n)))
    }
    /** An explicit prepared meal name or all listed ingredients are needed in strict mode. */
    fun eligible(title:String,home:Boolean,needs:List<String>,reported:Set<String>,pantry:Set<String>,strict:Boolean):Boolean{
        if(!strict)return true
        if(reported.any{normalized(it)==normalized(title)})return true
        return home&&needs.isNotEmpty()&&needs.all{n->(reported+pantry).any{match(n,it)}}
    }
    fun withinBudget(home:Boolean,price:Double,max:Double?):Boolean {
        if(max==null)return true
        if(!max.isFinite()||max<0)return false
        if(home)return true // availability check separate; existing ingredient cost is not a new purchase.
        return price.isFinite()&&price>0&&price<=max
    }
}
