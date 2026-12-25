// File: app/src/main/java/app/everley/lifaos/data/local/seed/PackNext.kt
package app.everley.lifaos.data.local.seed

import android.content.Context
import androidx.room.withTransaction
import app.everley.lifaos.data.local.LifaJson
import app.everley.lifaos.data.repository.LifaRepository
import app.everley.lifaos.data.repository.upgradeTo12
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * 11 版之後的新內容：assets/next/1.json、2.json……，每份只套用一次。
 * 格式就是資料表名稱 → 資料列；只補沒有的 id，你改過、刪過的不會被蓋回來。
 */
object PackNext {
    private const val PREFS = "lifa_content"
    private const val KEY = "next_version"

    suspend fun apply(context: Context, repo: LifaRepository): Int {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val from = sp.getInt(KEY, 0)
        val files = context.assets.list("next").orEmpty().mapNotNull { it.removeSuffix(".json").toIntOrNull() }.filter { it > from }.sorted()
        var added = 0
        files.forEach { n ->
            val root = LifaJson.parseToJsonElement(context.assets.open("next/$n.json").use { it.readBytes().toString(Charsets.UTF_8) }).jsonObject
            repo.database.withTransaction {
                root.forEach { (table, el) ->
                    val io = repo.tables.firstOrNull { it.name == table } ?: return@forEach
                    val key = "id"
                    val have = io.exportJson().jsonArray.mapNotNull { it.jsonObject[key]?.jsonPrimitive?.content }.toHashSet()
                    val fresh = el.jsonArray.filter { it.jsonObject[key]?.jsonPrimitive?.content !in have }
                    if (fresh.isNotEmpty()) added += io.importJson(JsonArray(fresh), replace = false)
                }
            }
            if (n == 2) repo.upgradeTo12()
            sp.edit().putInt(KEY, n).apply()
        }
        return added
    }
}
