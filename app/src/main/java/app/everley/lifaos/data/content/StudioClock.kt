package app.everley.lifaos.data.content

/** Actual minutes, never auto-crediting a forgotten cross-day session. */
object StudioClock {
    const val MAX_UNCLOSED_MINUTES=600.0
    fun elapsedMillis(start:Long,now:Long):Double {
        if(start<=0L||now<=start)return 0.0
        return ((now.toDouble()-start.toDouble())/60_000.0).coerceIn(0.0,MAX_UNCLOSED_MINUTES)
    }
    fun addConfirmed(existing:Double,minutes:Int):Double =
        (existing.takeIf{it.isFinite()&&it>=0}?:0.0)+minutes.coerceIn(0,MAX_UNCLOSED_MINUTES.toInt())
}
