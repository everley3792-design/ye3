package app.everley.lifaos.data.repository

/** Pocket checkmarks are not payments. A confirmed real expense may be linked once. */
object RedemptionPolicy {
    fun expenseId(redemptionId: String): String = "tx_reward_" + redemptionId
    fun amount(input: String): Long? {
        val raw=input.trim()
        if (!raw.matches(Regex("[0-9]{1,10}"))) return null
        return raw.toLongOrNull()?.takeIf { it in 1..1_000_000_000 }
    }
    fun decision(exists: Boolean, alreadyUsed: Boolean, expectedUsed: Boolean, desiredUsed: Boolean, paid: Long?, linked: Boolean): Decision {
        if (!exists || alreadyUsed != expectedUsed || alreadyUsed == desiredUsed) return Decision(false, false)
        if (paid != null && (paid !in 1..1_000_000_000 || !desiredUsed)) return Decision(false,false)
        return Decision(true, desiredUsed && paid != null && !linked)
    }
    data class Decision(val change: Boolean, val createExpense: Boolean)
}
