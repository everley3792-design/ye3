package app.everley.lifaos.data.content

import java.security.MessageDigest

/** New ink records use lossless bounded chunks; old line-based records remain readable. */
object NotePersistence {
    const val LIMIT=180_000
    const val MAX_TEXT=32_000_000
    fun chunks(text:String,max:Int=LIMIT):List<String>{
        require(max>=2);require(text.length<=MAX_TEXT)
        if(text.isEmpty())return listOf("")
        val parts=ArrayList<String>()
        var i=0
        while(i<text.length){
            var end=(i+max).coerceAtMost(text.length)
            if(end<text.length&&Character.isHighSurrogate(text[end-1])&&Character.isLowSurrogate(text[end]))end--
            parts+=text.substring(i,end);i=end
        }
        return parts
    }
    fun digest(text:String):String=MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8)).joinToString(""){(it.toInt() and 255).toString(16).padStart(2,'0')}
    fun join(parts:List<String>,expected:Int,sha:String):String?{
        if(expected<1||parts.size!=expected||sha.length!=64||parts.sumOf{it.length.toLong()}>MAX_TEXT)return null
        return parts.joinToString("").takeIf{digest(it)==sha}
    }
    fun pageHeight(raw:String?):Float=raw?.toFloatOrNull()?.takeIf{it.isFinite()}?.coerceIn(250f,12000f)?:1414f
    fun renderWidth(requested:Int,height:Float,maxPixels:Long=12_000_000):Int {
        val h=height.takeIf{it.isFinite()&&it>0}?:1414f
        val safe=kotlin.math.sqrt(maxPixels.coerceAtLeast(1).toDouble()*1000.0/h).toInt().coerceAtLeast(1)
        return requested.coerceAtLeast(1).coerceAtMost(safe).coerceAtMost(3000)
    }
    fun accept(ticket:Long,committed:Long?):Boolean=committed==null||ticket>committed
    fun voices(current:String,new:String):String=(current.split(",").filter{it.isNotBlank()}+listOf(new).filter{it.isNotBlank()}).distinct().joinToString(",")
}
