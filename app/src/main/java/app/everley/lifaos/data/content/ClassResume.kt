package app.everley.lifaos.data.content

object ClassResume {
    fun choices(raw:String,count:Int,maxOption:Int=2):List<Int>{
        val l=raw.split(',').map{it.toIntOrNull()}
        return List(count.coerceIn(0,200)){i->l.getOrNull(i)?.takeIf{it in -1..maxOption}?:-1}
    }
    fun signature(drill:List<Academy.Ask>,exit:List<Academy.Ask>):String=(drill.map{it.q+"|" + it.picks.joinToString("|")}+listOf("--")+exit.map{it.q+"|"+it.picks.joinToString("|")}).joinToString("\n").hashCode().toString()
    fun encode(values:List<Int>):String=values.joinToString(",")
    fun stage(raw:String):Int=raw.toIntOrNull()?.coerceIn(0,4)?:0
}
