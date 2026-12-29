package app.everley.lifaos.data.content

/** Open-ended bank; rubric is a self-check, not a machine-generated score. */
object OpenQuestions {
    data class Prompt(val id:String,val lesson:String,val level:String,val track:String,val question:String,val guide:String,val rubric:String)
    fun parse(raw:String):List<Prompt> = raw.lineSequence().filter{it.isNotBlank()&&!it.startsWith("#")}.mapNotNull { line ->
        val p=line.split('|'); if(p.size!=7||p.any{it.isBlank()}||p[2] !in setOf("L2","L3","L4","L5","L6"))null
        else Prompt(p[0],p[1],p[2],p[3],p[4],p[5],p[6])
    }.distinctBy{it.id}.toList()
    val all:List<Prompt> by lazy{(parse(Academy.raw("open_bank")) + parse(Academy.raw("open_bridge"))).distinctBy{it.id}}
    fun of(lesson:String)=all.filter{it.lesson==lesson}
}
