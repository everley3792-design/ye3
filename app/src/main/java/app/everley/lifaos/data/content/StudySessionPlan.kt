package app.everley.lifaos.data.content

/** Session size is time the learner chooses, not an attendance target. */
object StudySessionPlan {
    data class Block(val kind: String, val minutes: Int)
    fun blocks(minutes: Int, due: Boolean, fresh: Boolean): List<Block> {
        val time = minutes.coerceIn(5, 60)
        if (time <= 5) return listOf(Block(if (due) "recall" else if (fresh) "preview" else "reflect", time))
        if (!due && !fresh) return listOf(Block("reflect", 5))
        val result = mutableListOf<Block>()
        val recall = if (due) minOf(8, time / 3) else 0
        if (recall > 0) result += Block("recall", recall)
        val reflect = 2
        val remaining = time - recall - reflect
        if (fresh && remaining >= 8) {
            val learn = (remaining * 2 / 3).coerceAtLeast(4)
            result += Block("learn", learn)
            result += Block("apply", remaining - learn)
        } else {
            result += Block(if (due) "practice" else "preview", remaining)
        }
        result += Block("reflect", reflect)
        return result
    }
}
