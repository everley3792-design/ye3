// File: app/src/main/java/app/everley/lifaos/data/local/LifaJson.kt
package app.everley.lifaos.data.local

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

/** 全專案共用的 JSON 設定：容忍未知欄位與缺漏欄位，讓舊備份與階段一網頁版資料都能匯入。 */
@OptIn(ExperimentalSerializationApi::class)
val LifaJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    coerceInputValues = true
    explicitNulls = false
    isLenient = true
    prettyPrint = false
}
