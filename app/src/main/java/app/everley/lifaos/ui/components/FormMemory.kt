// File: app/src/main/java/app/everley/lifaos/ui/components/FormMemory.kt
package app.everley.lifaos.ui.components

import android.content.Context
import android.content.SharedPreferences
import app.everley.lifaos.data.local.LifaJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject

/** 表單記得你上次填的：價格、尺寸、授權範圍這種每次都差不多的，下次新增自動帶進來。只記指定的那幾格，名字和內容不記。 */
object FormMemory {
    private var sp: SharedPreferences? = null
    fun init(c: Context) { sp = c.applicationContext.getSharedPreferences("lifa_form", Context.MODE_PRIVATE) }

    fun get(form: String): Map<String, Any?> = sp?.getString(form, null)?.let { s -> runCatching { LifaJson.parseToJsonElement(s).jsonObject.mapValues { (_, v) -> when (v) { is JsonArray -> v.map { (it as JsonPrimitive).content }; is JsonPrimitive -> if (v.isString) v.content else v.booleanOrNull ?: v.doubleOrNull; else -> null } } }.getOrNull() }.orEmpty()
    fun put(form: String, m: Map<String, Any?>) {
        val o = JsonObject((get(form) + m.filterValues { it != null && it != "" }).mapValues { (_, v) -> when (v) { is Boolean -> JsonPrimitive(v); is Number -> JsonPrimitive(v.toDouble()); is Collection<*> -> JsonArray(v.map { JsonPrimitive("$it") }); else -> JsonPrimitive("${v ?: ""}") } })
        sp?.edit()?.putString(form, o.toString())?.apply()
    }
    fun forget(form: String) { sp?.edit()?.remove(form)?.apply() }
    internal fun blank(v: Any?): Boolean = v == null || v == "" || v is Number && v.toDouble() == 0.0 || v is Collection<*> && v.isEmpty()
}
