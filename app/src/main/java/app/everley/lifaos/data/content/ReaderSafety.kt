package app.everley.lifaos.data.content

/** Shared reader validation and exact character offsets for the rendered chapter stream. */
object ReaderSafety {
    fun safeFloat(raw:String?,fallback:Float,min:Float,max:Float):Float = raw?.toFloatOrNull()?.takeIf{it.isFinite()}?.coerceIn(min,max)?:fallback
    fun chapter(raw:Int,count:Int):Int = if(count<=0)0 else raw.coerceIn(0,count-1)
    fun offset(raw:Int,length:Int):Int = raw.coerceIn(0,length.coerceAtLeast(0))
    fun width(raw:Int):Int=raw.coerceAtLeast(32)
    fun height(raw:Int):Int=raw.coerceAtLeast(40)
    fun bodyOffset(start:Int,isList:Boolean):Int=start+if(isList)1 else 0
    fun nextOffset(start:Int,contentLength:Int):Int=if(contentLength<=0)start else start+contentLength+2
    fun accept(receipt:Long,committed:Long?):Boolean=committed==null||receipt>committed
}
