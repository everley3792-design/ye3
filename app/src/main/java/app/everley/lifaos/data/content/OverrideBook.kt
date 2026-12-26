// File: app/src/main/java/app/everley/lifaos/data/content/OverrideBook.kt
package app.everley.lifaos.data.content

import android.content.Context
import app.everley.lifaos.data.local.LifaJson
import kotlinx.serialization.Serializable

/**
 * 現實覆寫的內容：每一格的一句話、睡前場景、今天會順手做的小事、一開始的四個組合。
 * 原稿在 tools/content/override.py，跑一次就會重寫 assets/override.json。
 */
object OverrideBook {
    @Serializable data class Cell(val id: String, val web: String = "", val icon: String = "sparkle", val line: String, val scene: String, val link: String = "", val acts: List<String> = emptyList())
    @Serializable data class Combo(val id: String, val name: String, val icon: String, val ids: List<String>)
    @Serializable data class Book(val cells: List<Cell>, val sets: List<Combo>, val guess: Map<String, List<String>>, val short: Map<String, String>)

    /** 「圖示|文字」拆成兩半。 */
    data class Act(val icon: String, val text: String)
    fun act(s: String): Act = if ('|' in s) Act(s.substringBefore('|').ifBlank { "check" }, s.substringAfter('|')) else Act("check", s)

    @Volatile private var book: Book? = null
    fun load(c: Context): Book = book ?: synchronized(this) {
        book ?: LifaJson.decodeFromString(Book.serializer(), c.applicationContext.assets.open("override.json").use { it.readBytes().toString(Charsets.UTF_8) }).also { book = it }
    }

    /** 沒有寫小事的格子（自己新增的）用這些。 */
    val COMMON = listOf("memo|把它寫在紙上，貼在看得到的地方", "wind|閉上眼睛，待在那個畫面裡三個呼吸", "smile|用已經實現的心情喝一口水", "sparkle|找一件今天的小證據", "mail|寫一句話謝謝自己", "broom|整理一小塊地方，讓它住進來")

    /** 一句「我已經……」最像哪一個領域。 */
    fun guess(b: Book, text: String): String = b.guess.maxByOrNull { (_, w) -> w.count { it in text } }?.takeIf { (_, w) -> w.any { it in text } }?.key.orEmpty()
}
