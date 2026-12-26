// File: app/src/main/java/app/everley/lifaos/audio/Voices.kt
package app.everley.lifaos.audio

import android.os.SystemClock

/**
 * 每個人說話的聲音。同一個字永遠是同一個音，聽久了認得出是誰。
 * Lifa 輕快、霖蘅慢而柔、摩爾國王圓圓低低，信箱居民各有各的；你自己的聲音六選一。
 */
object Voices {
    /** gap：兩個音至少隔多久；pace：打字機一個字幾毫秒。 */
    class Spec(val id: String, val gap: Int, val pace: Long, val rate: Float = 1f)

    /** 你可以選的聲音 */
    val mineAll = listOf("bell" to "鈴鐺", "log" to "木頭", "bubble" to "泡泡", "flute" to "長笛", "cat" to "小貓", "wind" to "晚風")
    private val gaps = mapOf("lifa" to 66, "her" to 124, "king" to 100, "bell" to 82, "log" to 78, "bubble" to 80, "flute" to 106, "cat" to 110, "wind" to 110)
    private fun spec(id: String, rate: Float = 1f, pace: Long = 38) = Spec(id, ((gaps[id] ?: 90) / rate).toInt(), pace, rate)

    const val ME = "@me"
    /** 現在這個身份的聲音 */
    @Volatile var mine = "bell"

    private val lifa = spec("lifa", pace = 32)
    private val her = spec("her", pace = 56)
    private val king = spec("king", pace = 46)
    private val folks = listOf(
        "露米" to spec("bubble", 1.12f), "阿栗" to spec("log", 1.14f, 34), "毛孩" to spec("cat", 1.16f, 36), "師傅" to spec("log", 0.80f, 48), "Wren" to spec("flute", 0.88f, 46),
        "蒔蒔" to spec("bell", 0.90f, 40), "阿楠" to spec("log", 0.90f, 44), "小汐" to spec("bell", 1.10f, 34), "詩人" to spec("flute", 0.94f, 46), "大臣" to spec("log", 1.25f, 30),
    )

    fun of(who: String): Spec = when {
        // 試聽：「@v:聲音」直接用那一種
        who.startsWith("@v:") -> spec(who.drop(3), pace = 42)
        who == ME || who.contains("未來的自己") -> spec(mine, if (who == ME) 1f else 0.94f, 42)
        who.contains("霖蘅") || who.contains("Rainne") || who.contains("綠蔭") -> her
        who.contains("摩爾") || who.contains("國王") -> king
        else -> folks.firstOrNull { it.first in who }?.second ?: lifa
    }

    private const val SILENT = " \t\n，。、！？…「」『』（）：；,.!?()~—-"
    private var lastAt = 0L
    private var lastK = -1

    private fun pick(ch: Char): Int {
        var h = ch.code * -0x61c88647
        h = (h xor (h ushr 15)) and 0x7FFFFFFF
        var k = h % 12
        if (k == lastK) k = (k + 5) % 12
        lastK = k
        return k
    }

    private fun bend(next: Char?): Float = when (next) { '？', '?' -> 1.19f; '！', '!' -> 1.07f; '。', '…' -> 0.95f; else -> 1f }

    /** 打字機每出現一個字叫一次；太密的自己跳過。 */
    fun tick(who: String, ch: Char, next: Char? = null) {
        if (ch in SILENT) return
        val s = of(who)
        val now = SystemClock.uptimeMillis()
        if (now - lastAt < s.gap - 6) return
        lastAt = now
        SoundFx.voice("v_${s.id}_${pick(ch)}", s.rate * bend(next))
    }

    /** 沒有打字機的地方（私訊、留言）也說一小句：最多 [max] 個音，等 [from] 毫秒再開口。 */
    fun say(who: String, text: String, max: Int = 9, from: Long = 0) {
        val s = of(who)
        var at = from; var n = 0
        text.forEachIndexed { i, ch ->
            if (n >= max) return
            if (ch in SILENT) { at += s.gap; return@forEachIndexed }
            SoundFx.voiceLater(at, "v_${s.id}_${pick(ch)}", s.rate * bend(text.getOrNull(i + 1)))
            at += s.gap; n++
        }
    }
}
