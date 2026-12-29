package app.everley.lifaos.data.repository

/** A care action records a real observation. Stale controls must never invert it. */
object CareActionPolicy {
    fun target(already: Boolean, desired: Boolean?, active: Boolean, currentDay: String, expectedDay: String?): Boolean? {
        if (!active || (expectedDay != null && expectedDay != currentDay)) return null
        val next = desired ?: !already
        return next.takeIf { it != already }
    }

    fun incrementForCompletion(alreadyPaid: Boolean): Int = if (alreadyPaid) 0 else 1

    /** Old widget buttons lacking a day no longer record today's care. Refresh instead. */
    fun widgetDesired(action: String, currentDay: String): Boolean? {
        if (action.substringAfter(":", "") != currentDay) return null
        return when (action.substringBefore(":")) {
            "row" -> true
            "undo" -> false
            else -> null
        }
    }
}
