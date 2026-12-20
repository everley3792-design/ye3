// File: app/src/main/java/app/everley/lifaos/data/backup/BackupManager.kt
package app.everley.lifaos.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import app.everley.lifaos.BuildConfig
import app.everley.lifaos.data.local.LifaJson
import app.everley.lifaos.data.local.seed.EverleySeed
import app.everley.lifaos.data.repository.LifaRepository
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class ImportReport(
    /** native｜stage1 */
    val kind: String,
    val tables: Int,
    val rows: Int,
    val skipped: List<String> = emptyList(),
)

/**
 * 一鍵 JSON 備份／還原。
 * - 匯出：所有資料表 → {"app":"lifaos","schema":N,"exportedAt":...,"tables":{表名:[...]}}
 * - 匯入：原生備份可選「覆寫」或「合併」；也能直接讀階段一網頁原型匯出的 JSON（交給 [Stage1Importer]）。
 * 透過 Storage Access Framework 的 Uri 讀寫，完全不需要廣域檔案權限。
 */
class BackupManager(private val context: Context, private val repo: LifaRepository) {

    suspend fun exportJson(): String {
        // exportJson() 是 suspend，先在 suspend 範圍內收集，再交給（非 suspend 的）buildJsonObject
        val exported = repo.tables.map { it.name to it.exportJson() }
        val tablesObj = buildJsonObject {
            exported.forEach { (name, element) -> put(name, element) }
        }
        val root = buildJsonObject {
            put("app", APP_TAG)
            put("schema", SCHEMA_VERSION)
            put("appVersion", BuildConfig.VERSION_NAME)
            put("exportedAt", TimeUtil.nowIso())
            put("tables", tablesObj)
        }
        return LifaJson.encodeToString(JsonObject.serializer(), root)
    }

    /** @return 匯出的資料表數 */
    suspend fun exportTo(uri: Uri): Int {
        val text = exportJson()
        withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                ?: throw IllegalStateException("無法寫入這個位置")
        }
        repo.prefs.markBackupDone()
        return repo.tables.size
    }

    suspend fun importFrom(uri: Uri, replace: Boolean = true): ImportReport {
        val text = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                ?: throw IllegalStateException("無法讀取這個檔案")
        }
        return importText(text, replace)
    }

    suspend fun importText(text: String, replace: Boolean = true): ImportReport {
        val root = LifaJson.parseToJsonElement(text.trim().removePrefix("\uFEFF")).jsonObject
        val report = if (root["app"]?.jsonPrimitive?.content == APP_TAG && root["tables"] is JsonObject) {
            importNative(root, replace)
        } else if (Stage1Importer.looksLikeStage1(root)) {
            Stage1Importer(repo).import(root)
        } else {
            throw IllegalArgumentException("這不是 Lifa OS 的備份檔。")
        }
        EverleySeed.ensureCoreRows(repo.database)
        repo.rollover()
        return report
    }

    private suspend fun importNative(root: JsonObject, replace: Boolean): ImportReport {
        val schema = root["schema"]?.jsonPrimitive?.intOrNull ?: 1
        if (schema > SCHEMA_VERSION) throw IllegalArgumentException("這份備份來自較新版本的 Lifa OS（schema $schema），請先更新 App。")
        val tables = root["tables"]!!.jsonObject
        var rows = 0
        var count = 0
        val skipped = mutableListOf<String>()
        repo.database.withTransaction {
            for (io in repo.tables) {
                val el = tables[io.name] ?: continue
                try {
                    rows += io.importJson(el, replace)
                    count++
                } catch (e: Exception) {
                    skipped += "${io.name}：${e.message ?: "格式不符"}"
                }
            }
        }
        val known = repo.tables.map { it.name }.toSet()
        tables.keys.filter { it !in known }.forEach { skipped += "$it：這個版本不認得，已略過" }
        return ImportReport("native", count, rows, skipped)
    }

    fun suggestedFileName(): String =
        "LifaOS-backup-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm")) + ".json"

    companion object {
        const val APP_TAG = "lifaos"
        const val SCHEMA_VERSION = 1
        const val MIME = "application/json"
    }
}
