// File: app/src/main/java/app/everley/lifaos/data/content/TeaIntake.kt
package app.everley.lifaos.data.content

import app.everley.lifaos.util.TimeUtil
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId

/**
 * 把別的地方的貼文讀進來：OCircle 或任何社群匯出的 .json，或是直接貼上的文字。
 * 不看檔案是誰做的，只找「有內文，而且有日期或作者」的東西；認不出來的就跳過，不會亂猜。
 */
object TeaIntake {
    /** 讀到的一則。[who] 是原本的作者名字，[at] 是原本的日期（沒寫就是空白），[pics] 是圖：data:image… 或檔案裡的路徑。 */
    class Item(val text: String, val at: String, val who: String, val pics: List<String> = emptyList())

    private val TEXT = listOf("text", "full_text", "content", "caption", "body", "message", "內容", "內文", "文字")
    private val DATE = listOf("at", "date", "createdat", "created_at", "created", "datetime", "time", "timestamp", "publishedat", "postedat", "日期", "時間")
    private val WHO = listOf("author", "authorname", "user", "username", "displayname", "character", "oc", "account", "作者", "角色", "name", "名字")
    private val WHO_ID = listOf("authorid", "ocid", "characterid", "userid", "accountid", "profileid", "personaid")
    private val NAME = listOf("name", "displayname", "nickname", "username", "名字", "暱稱")
    private val PICS = listOf("images", "image", "media", "photos", "photo", "pics", "pictures", "picture", "圖片", "照片")
    /** 留言、私訊、草稿不算貼文 */
    private val SKIP = setOf("comments", "replies", "messages", "chats", "dms", "drafts", "留言", "回覆", "私訊", "草稿")
    private val POSTS = setOf("posts", "post", "tweets", "tweet", "feed", "timeline", "moments", "貼文", "動態")

    private val json = Json { isLenient = true; ignoreUnknownKeys = true }

    fun read(raw: String, known: List<String> = emptyList()): List<Item> {
        val t = raw.trim().removePrefix("\uFEFF").trim()
        if (t.isEmpty()) return emptyList()
        // 有些社群匯出的檔案前面會多一段「window.xxx = 」
        val j = if (t.startsWith("window.")) t.drop(t.indexOfFirst { it == '[' || it == '{' }.coerceAtLeast(0)) else t
        val list = if (j[0] == '{' || j[0] == '[') runCatching { fromJson(json.parseToJsonElement(j)) }.getOrDefault(emptyList()) else fromText(t, known)
        return list.distinctBy { it.who + "|" + it.at + "|" + it.text }
    }

    // ───────── 貼上的文字：空一行就是下一則 ─────────

    private val GAP = Regex("\n[ \t　]*\n+")
    private val HEAD = Regex("^([^：:\\s]{1,16})\\s*[：:]\\s*(.*)$")

    /** 每一則的第一行如果是日期，或「霖蘅：」這種認得的名字，就當成日期和作者，不放進內文。 */
    private fun fromText(t: String, known: List<String>): List<Item> = t.replace("\r\n", "\n").split(GAP).mapNotNull { chunk ->
        val lines = chunk.lines().map { it.trimEnd() }.filter { l -> l.isNotBlank() && !l.trim().all { it in "-—=＝*" } }.toMutableList()
        var at = ""
        var who = ""
        if (lines.size > 1) whenOf(lines[0])?.let { at = it; lines.removeAt(0) }
        lines.firstOrNull()?.let { HEAD.find(it) }?.let { m ->
            val n = m.groupValues[1]
            if (known.any { it.equals(n, ignoreCase = true) } && (m.groupValues[2].isNotBlank() || lines.size > 1)) {
                who = n
                if (m.groupValues[2].isBlank()) lines.removeAt(0) else lines[0] = m.groupValues[2]
            }
        }
        lines.joinToString("\n").trim().takeIf { it.isNotEmpty() }?.let { Item(it, at, who) }
    }

    // ───────── 匯出的檔案 ─────────

    private fun fromJson(root: JsonElement): List<Item> {
        // 人和貼文常常分開放，貼文裡只寫編號：先記住每個編號叫什麼名字
        val names = HashMap<String, String>()
        fun index(e: JsonElement) {
            when (e) {
                is JsonArray -> e.forEach(::index)
                is JsonObject -> {
                    val low = e.low()
                    val id = low["id"].word().ifBlank { low["_id"].word() }
                    val n = NAME.firstNotNullOfOrNull { k -> low[k].word().takeIf { it.isNotBlank() && it.length <= 40 } }
                    if (id.isNotBlank() && n != null) names[id] = n
                    e.values.forEach(::index)
                }
                else -> Unit
            }
        }
        index(root)

        val out = ArrayList<Item>()
        fun walk(e: JsonElement, key: String, owner: String) {
            when (e) {
                is JsonArray -> e.forEach { walk(it, key, owner) }
                is JsonObject -> {
                    val low = e.low()
                    val text = TEXT.firstNotNullOfOrNull { k -> low[k].word().takeIf { it.isNotBlank() } }.orEmpty()
                    val at = DATE.firstNotNullOfOrNull { k -> whenOf(low[k].word()) }
                    val mine = WHO_ID.firstNotNullOfOrNull { k -> names[low[k].word()] } ?: WHO.firstNotNullOfOrNull { k -> person(low[k], names) }
                    if (text.isNotBlank() && (at != null || mine != null || key in POSTS)) {
                        out += Item(text.trim(), at.orEmpty(), mine ?: owner, pics(low))
                        return
                    }
                    val n = NAME.firstNotNullOfOrNull { k -> low[k].word().takeIf { it.isNotBlank() } } ?: owner
                    low.forEach { (k, v) -> if (k !in SKIP) walk(v, k, n) }
                }
                else -> Unit
            }
        }
        walk(root, "", "")
        return out
    }

    private fun JsonObject.low(): Map<String, JsonElement> = entries.associate { it.key.lowercase() to it.value }
    private fun JsonElement?.word(): String = if (this is JsonPrimitive && this !is JsonNull) content.trim() else ""

    /** 作者可能直接寫名字、寫編號，或是包成一個有名字的東西。 */
    private fun person(e: JsonElement?, names: Map<String, String>): String? = when (e) {
        is JsonObject -> e.low().let { l -> NAME.firstNotNullOfOrNull { k -> l[k].word().takeIf { it.isNotBlank() } } ?: names[l["id"].word()] }
        else -> e.word().takeIf { it.isNotBlank() && it.length <= 40 }?.let { names[it] ?: it }
    }

    private fun pics(low: Map<String, JsonElement>): List<String> {
        val out = ArrayList<String>()
        fun one(e: JsonElement) {
            when (e) {
                is JsonArray -> e.forEach(::one)
                is JsonObject -> e.low().let { l -> listOf("data", "src", "url", "uri", "path", "file", "image").firstNotNullOfOrNull { k -> l[k].word().takeIf { it.isNotBlank() } } }?.let { out += it }
                else -> e.word().takeIf { it.isNotBlank() }?.let { out += it }
            }
        }
        PICS.forEach { k -> low[k]?.let(::one) }
        return out.distinct().take(10)
    }

    // ───────── 日期 ─────────

    private val DAY = Regex("^(\\d{4})\\s*[-/.年]\\s*(\\d{1,2})\\s*[-/.月]\\s*(\\d{1,2})\\s*日?(?:[ T　]+(\\d{1,2})[:：](\\d{2})(?:[:：]\\d{2})?)?$")

    /** 「Wed Oct 10 20:19:24 +0000 2018」這種 */
    private val LONG_DAY = java.time.format.DateTimeFormatter.ofPattern("EEE MMM dd HH:mm:ss Z yyyy", java.util.Locale.US)

    /** 看得懂的寫法：2026-12-01、2026/12/1 21:30、2026年12月1日、ISO、毫秒或秒的數字。看不懂就是 null。 */
    fun whenOf(s: String): String? {
        val t = s.trim()
        if (t.isEmpty() || t.length > 40) return null
        t.toLongOrNull()?.let { n ->
            return when (n) {
                in 1_000_000_000_000L..4_000_000_000_000L -> TimeUtil.isoAt(Instant.ofEpochMilli(n))
                in 1_000_000_000L..4_000_000_000L -> TimeUtil.isoAt(Instant.ofEpochSecond(n))
                else -> null
            }
        }
        runCatching { OffsetDateTime.parse(t).toInstant() }.getOrNull()?.let { return TimeUtil.isoAt(it) }
        runCatching { OffsetDateTime.parse(t, LONG_DAY).toInstant() }.getOrNull()?.let { return TimeUtil.isoAt(it) }
        val m = DAY.find(t.substringBefore('.').ifBlank { t }) ?: DAY.find(t) ?: return null
        val (y, mo, d, h, mi) = m.destructured
        return runCatching { LocalDateTime.of(y.toInt(), mo.toInt(), d.toInt(), h.ifBlank { "12" }.toInt(), mi.ifBlank { "0" }.toInt()) }.getOrNull()
            ?.let { TimeUtil.isoAt(it.atZone(ZoneId.systemDefault()).toInstant()) }
    }
}
