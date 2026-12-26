// File: app/src/main/java/app/everley/lifaos/ui/components/Drafts.kt
package app.everley.lifaos.ui.components

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.local.LifaJson
import app.everley.lifaos.ui.theme.LifaTheme
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * 打到一半、還沒收好的字。紙片滑掉、按返回、App 被系統收走都還在；
 * 收好了或自己清掉才會不見。只放在這支手機裡，不進備份檔。
 */
object Drafts {
    private const val AT = "@"
    private const val MAX = 80
    private const val DAYS = 45
    private var sp: SharedPreferences? = null
    private val mem = HashMap<String, Map<String, Any?>>()
    private val dirty = HashSet<String>()
    private val main = Handler(Looper.getMainLooper())
    private val later = Runnable { flush() }

    fun init(c: Context) {
        val s = c.getSharedPreferences("lifa_drafts", Context.MODE_PRIVATE)
        sp = s
        // 太久沒動的自己收掉，檔案才不會越來越大
        Thread {
            runCatching {
                val all = s.all.mapNotNull { (k, v) -> (v as? String)?.let { k to (runCatching { LifaJson.parseToJsonElement(it).jsonObject[AT]?.jsonPrimitive?.doubleOrNull }.getOrNull() ?: 0.0) } }
                val old = System.currentTimeMillis() - DAYS * 86_400_000.0
                val drop = all.filter { it.second < old } + all.filter { it.second >= old }.sortedByDescending { it.second }.drop(MAX)
                if (drop.isNotEmpty()) s.edit().apply { drop.forEach { remove(it.first) } }.apply()
            }
        }.apply { isDaemon = true; start() }
    }

    private fun id(key: String) = key.length.toString() + "_" + key.hashCode().toString(36)

    fun get(key: String): Map<String, Any?> = mem.getOrPut(key) { sp?.getString(id(key), null)?.let { runCatching { decode(it) }.getOrNull() }.orEmpty() }
    fun has(key: String): Boolean = get(key).isNotEmpty()

    /** 只放和原本不一樣的欄位；空的就等於沒有草稿。 */
    fun put(key: String, diff: Map<String, Any?>) {
        if (diff.isEmpty()) { clear(key); return }
        mem[key] = diff; dirty += key
        main.removeCallbacks(later); main.postDelayed(later, 700)
    }

    fun clear(key: String) {
        mem[key] = emptyMap(); dirty -= key
        val s = sp ?: return
        if (s.contains(id(key))) s.edit().remove(id(key)).apply()
    }

    /** 離開 App 的時候馬上寫下去，不等那零點幾秒。 */
    fun flush() {
        main.removeCallbacks(later)
        if (dirty.isEmpty()) return
        val e = sp?.edit() ?: return
        dirty.forEach { k -> mem[k]?.takeIf { it.isNotEmpty() }?.let { e.putString(id(k), encode(it)) } }
        dirty.clear()
        e.apply()
    }

    /** 草稿裡用到的照片和錄音，清理檔案時不要刪掉。 */
    fun raw(): String = sp?.all?.values?.joinToString(" ") { it.toString() }.orEmpty()

    private fun encode(m: Map<String, Any?>): String = JsonObject(m.mapValues { (_, v) -> toJson(v) } + (AT to JsonPrimitive(System.currentTimeMillis()))).toString()
    private fun toJson(v: Any?): JsonElement = when (v) {
        null -> JsonNull
        is Boolean -> JsonPrimitive(v)
        is Number -> JsonPrimitive(v)
        is List<*> -> JsonArray(v.map { JsonPrimitive(it.toString()) })
        else -> JsonPrimitive(v.toString())
    }
    private fun decode(s: String): Map<String, Any?> = LifaJson.parseToJsonElement(s).jsonObject.filterKeys { it != AT }.mapValues { (_, v) ->
        when {
            v is JsonNull -> null
            v is JsonArray -> v.jsonArray.map { it.jsonPrimitive.content }
            v is JsonPrimitive && v.isString -> v.content
            v is JsonPrimitive -> v.booleanOrNull ?: v.doubleOrNull ?: v.content
            else -> null
        }
    }

    /** 兩個欄位值算不算一樣：空白、沒填、零、沒打開都當作同一回事。 */
    internal fun same(a: Any?, b: Any?): Boolean {
        fun empty(x: Any?) = x == null || x == "" || x == false || x is Collection<*> && x.isEmpty() || x is Number && x.toDouble() == 0.0
        if (empty(a) && empty(b)) return true
        if (a is Number && b is Number) return a.toDouble() == b.toDouble()
        return a == b
    }
}

/** 一格會自己留草稿的文字。清成空白或改回原本的樣子，草稿就自己不見；存好之後呼叫 [Drafts.clear]。 */
@Composable
fun rememberDraft(key: String, initial: String = ""): MutableState<String> = remember(key) { DraftText(key, initial) }

private class DraftText(private val key: String, private val initial: String) : MutableState<String> {
    private val s = mutableStateOf(Drafts.get(key)["t"] as? String ?: initial)
    override var value: String
        get() = s.value
        set(v) { s.value = v; if (v == initial || v.isBlank()) Drafts.clear(key) else Drafts.put(key, mapOf("t" to v)) }
    override fun component1(): String = value
    override fun component2(): (String) -> Unit = { value = it }
}

/** 打開時接著上次寫到一半的：說一聲，也可以重新來。 */
@Composable
fun DraftNote(again: String, modifier: Modifier = Modifier, onAgain: () -> Unit) {
    val p = LifaTheme.colors
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.mix(p.star, 0.26f)).padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        LifaIcon("feather", null, size = 22.dp, tint = p.ink)
        Spacer(Modifier.width(8.dp))
        Text("上次寫到一半的還在", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f))
        NookButton(again, onAgain, kind = ButtonKind.GHOST, icon = "refresh", small = true)
    }
}
