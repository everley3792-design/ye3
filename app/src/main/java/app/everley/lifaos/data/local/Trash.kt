// File: app/src/main/java/app/everley/lifaos/data/local/Trash.kt
package app.everley.lifaos.data.local

import android.content.Context
import kotlinx.serialization.Serializable
import java.io.File

/**
 * 最近刪除：刪掉的每一筆留三十天，隨時可以放回去。
 * 存的是「怎麼放回去」那幾句 SQL（和「復原」同一份），一次刪除一個檔案，放在 App 自己的資料夾裡，不進備份。
 */
object Trash {
    const val DAYS = 30
    @Serializable class Item(val name: String, val table: String, val kind: String = "", val at: Long, val sql: List<String>) { val id: String get() = "$at" }

    private var dir: File? = null
    fun init(c: Context) { dir = File(c.filesDir, "trash").apply { mkdirs() } }
    val tick = androidx.compose.runtime.mutableIntStateOf(0)

    private val ROW = Regex("^INSERT INTO `([a-z_]+)`\\(rowid,(.*?)\\) VALUES\\((-?\\d+),", RegexOption.DOT_MATCHES_ALL)
    /** 拿掉 rowid：那個號碼可能已經給了別人。已經有同一筆的話就不動。 */
    private fun soft(s: String): String? { val m = ROW.find(s) ?: return null; return "INSERT OR IGNORE INTO `${m.groupValues[1]}`(${m.groupValues[2]}) VALUES(" + s.substring(m.range.last + 1) }

    /** @return 這一次的編號；沒有真的刪掉東西就是空的 */
    fun put(name: String, undo: List<String>, now: Long = System.currentTimeMillis()): String {
        val d = dir ?: return ""; val l = undo.filter { it.startsWith("INSERT INTO `") }.mapNotNull(::soft); if (l.isEmpty()) return ""
        val first = undo.last { it.startsWith("INSERT INTO `") }; val table = ROW.find(first)!!.groupValues[1]
        val kind = if (table == "records") ROW.find(first)!!.let { m -> val cols = m.groupValues[2].split(',').map { it.trim('`') }; vals(first.substring(m.range.last + 1).dropLast(1)).getOrNull(cols.indexOf("kind"))?.trim('\'').orEmpty() } else ""
        var at = now; while (File(d, "$at.json").exists()) at++
        runCatching { File(d, "$at.json").writeText(LifaJson.encodeToString(Item.serializer(), Item(name.trim().take(60), table, kind, at, l))) }.onFailure { return "" }
        clean(now); tick.intValue++; return "$at"
    }
    /** 把 SQL 的值一個一個切開：字串裡的逗號不算 */
    private fun vals(s: String): List<String> { val o = ArrayList<String>(); val b = StringBuilder(); var q = false; s.forEach { c -> if (c == '\'') q = !q; if (c == ',' && !q) { o += b.toString(); b.setLength(0) } else b.append(c) }; o += b.toString(); return o }

    fun all(): List<Item> = dir?.listFiles().orEmpty().mapNotNull { f -> runCatching { LifaJson.decodeFromString(Item.serializer(), f.readText()) }.getOrNull() }.sortedByDescending { it.at }
    fun drop(id: String) { if (id.isNotBlank()) { File(dir ?: return, "$id.json").delete(); tick.intValue++ } }
    fun empty() { dir?.listFiles()?.forEach { it.delete() }; tick.intValue++ }
    private fun clean(now: Long) { dir?.listFiles()?.forEach { f -> val t = f.nameWithoutExtension.toLongOrNull() ?: 0; if (now - t > DAYS * 86_400_000L) f.delete() } }
    /** 清沒在用的照片時要一起看，不然放回來會沒有圖 */
    fun raw(): String = dir?.listFiles().orEmpty().joinToString(" ") { runCatching { it.readText() }.getOrDefault("") }
}
