// File: app/src/main/java/app/everley/lifaos/net/Dict.kt
package app.everley.lifaos.net

import android.content.Context
import app.everley.lifaos.data.content.EnglishPack
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.*
import java.io.File
import java.net.URLEncoder

/** 查單字：先看 App 裡有沒有，再問開放字典（dictionaryapi.dev，資料來自維基詞典）；中文用 MyMemory。查過的會留著，沒網路也看得到。 */
class Sense(val pos: String, val def: String, val ex: String)
class WordInfo(val word: String, val phon: String, val uk: String, val us: String, val senses: List<Sense>, val syn: List<String>, val ant: List<String>, val zh: String, /** 離線字典裡的那一頁 */ val off: OffDict.Entry? = null)

object Dict {
    private fun f(c: Context, w: String) = File(File(c.filesDir, "dict").apply { mkdirs() }, w.trim().replace(Regex("\\s+"), "_").filter { it.isLetter() || it == '-' || it == '_' }.take(40) + ".json")
    fun cambridge(w: String) = "https://dictionary.cambridge.org/dictionary/english-chinese-traditional/" + URLEncoder.encode(w.trim().lowercase().replace(' ', '-'), "UTF-8")
    private fun JsonElement?.s() = (this as? JsonPrimitive)?.contentOrNull.orEmpty()
    private fun JsonElement?.l() = (this as? JsonArray).orEmpty()

    /** 看不懂的相近字：大寫開頭的專有名詞、數字、符號、縮寫都不要 */
    private fun clean(s: String) = s.length in 2..24 && s.all { it in 'a'..'z' || it == ' ' || it == '-' || it == '\'' } && s.count { it == ' ' } <= 2 && s.any { it in "aeiouy" }
    private val ODD = Regex("^(Alternative|Obsolete|Misspelling|Initialism|Abbreviation|Eye dialect|A surname|A town|A city)\\b"); private val RARE = Regex("\\((obsolete|archaic|dated|rare|historical|nautical|heraldry|slang|vulgar)|obsolete", RegexOption.IGNORE_CASE)

    fun parse(raw: String, zh: String): WordInfo? = runCatching {
        val a = Json.parseToJsonElement(raw).jsonArray.map { it.jsonObject }; val ph = a.flatMap { it["phonetics"].l() }.map { it.jsonObject }; val aud = ph.map { it["audio"].s() }.filter { it.startsWith("https") }
        val me = a.flatMap { it["meanings"].l() }.map { it.jsonObject }
        WordInfo(a[0]["word"].s(), a.firstNotNullOfOrNull { it["phonetic"].s().ifBlank { null } } ?: ph.firstNotNullOfOrNull { it["text"].s().ifBlank { null } }.orEmpty(), aud.firstOrNull { "-uk" in it }.orEmpty(), aud.firstOrNull { "-us" in it }.orEmpty().ifBlank { aud.firstOrNull { "-uk" !in it }.orEmpty() },
            me.flatMap { m -> m["definitions"].l().take(3).map { d -> d.jsonObject.let { Sense(m["partOfSpeech"].s(), it["definition"].s(), it["example"].s()) } } }.filter { it.def.isNotBlank() && !ODD.containsMatchIn(it.def) }.sortedBy { s -> if (RARE.containsMatchIn(s.def)) 1 else 0 }.take(6),
            me.flatMap { m -> m["synonyms"].l().map { it.s() } + m["definitions"].l().flatMap { it.jsonObject["synonyms"].l().map { s -> s.s() } } }.filter { clean(it) && !it.equals(a[0]["word"].s(), true) }.distinct().take(8), me.flatMap { m -> m["antonyms"].l().map { it.s() } }.filter { clean(it) }.distinct().take(6), zh)
    }.getOrNull()

    /** 片語的後半：take off、look after 這種，查字的時候順便問要不要一起查 */
    internal val AFTER = setOf("off", "in", "out", "up", "down", "on", "over", "away", "back", "through", "into", "along", "around", "about", "after", "for", "to", "with", "by", "across", "apart", "forward", "together", "of", "at", "from")
    fun phrase(word: String, rest: String): String { val n = rest.trimStart(' ').takeWhile { it.isLetter() }.lowercase(); return if (rest.startsWith(" ") && n in AFTER && word.none { it == ' ' }) "${word.lowercase()} $n" else "" }
    /** 變化形還原成原形；片語只還原第一個字（took off → take off） */
    fun tries(word: String): List<String> { val w = word.trim().lowercase().replace(Regex("\\s+"), " "); if (' ' !in w) return EnglishPack.bases(w); val r = w.substringAfter(' '); return (listOf(w) + EnglishPack.bases(w.substringBefore(' ')).map { "$it $r" }).distinct() }

    /** 不用網路，馬上有的那一份 */
    suspend fun quick(c: Context, word: String): WordInfo? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { OffDict.find(c, word)?.let(::plain) }
    private fun plain(e: OffDict.Entry) = WordInfo(e.word, e.phon.let { if (it.isBlank()) "" else "/$it/" }, "", "", e.defs.map { d -> Sense(d.substringBefore(". ", "").trim(), d.substringAfter(". ").trim(), "") }, emptyList(), emptyList(), e.short, e)
    private fun WordInfo.plus(e: OffDict.Entry?) = if (e == null) this else WordInfo(word, phon.ifBlank { if (e.phon.isBlank()) "" else "/${e.phon}/" }, uk, us, senses, syn, ant, e.short.ifBlank { zh }, e)

    /** 先有離線的，再把網路上的英英解釋和真人發音補上去 */
    suspend fun look(c: Context, word: String): WordInfo? {
        val off = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { OffDict.find(c, word) }; val on = online(c, word, off)
        // 網路上的把整個片語縮成一個字的話，就用離線的
        return if (on != null && (off == null || on.word.any { it == ' ' } == off.word.any { it == ' ' })) on.plus(off) else off?.let(::plain) ?: on
    }
    private suspend fun online(c: Context, word: String, off: OffDict.Entry?): WordInfo? {
        val tries = tries(word)
        val own = EnglishPack.pack.words.firstOrNull { it.word in tries }
        for (t in tries) { val x = f(c, t); if (x.exists()) runCatching { val o = Json.parseToJsonElement(x.readText()).jsonObject; parse(o["en"].s(), o["zh"].s()) }.getOrNull()?.takeIf { it.word.any { ch -> ch == ' ' } == t.any { ch -> ch == ' ' } }?.let { return it } }
        if (Online.on(c, Wire.DICT) && Online.connected(c)) for (t in tries.take(4)) {
            // 英文和中文一起問，不用等完一個再問一個
            val (raw, zh) = coroutineScope { val z = async { own?.zh ?: off?.short?.ifBlank { null } ?: zh(t) }; val r = Online.get("https://api.dictionaryapi.dev/api/v2/entries/en/" + URLEncoder.encode(t, "UTF-8").replace("+", "%20")); if (r == null) { z.cancel(); null to "" } else r to z.await() }
            val i = parse(raw ?: continue, zh) ?: continue
            runCatching { f(c, t).writeText(buildJsonObject { put("en", raw); put("zh", zh) }.toString()) }; return i
        }
        return own?.let { WordInfo(it.word, "", "", "", listOf(Sense(it.pos, it.zh, it.line)), emptyList(), emptyList(), it.zh) }
    }
    /** 一個字或一句話的中文 */
    private val said = android.util.LruCache<String, String>(200)
    suspend fun zh(t: String): String { said.get(t)?.let { return it }; val r = Online.get("https://api.mymemory.translated.net/get?q=" + URLEncoder.encode(t.take(400), "UTF-8") + "&langpair=en%7Czh-TW") ?: return ""; return runCatching { Json.parseToJsonElement(r).jsonObject["responseData"]!!.jsonObject["translatedText"].s() }.getOrDefault("").takeIf { !it.startsWith("MYMEMORY") && !it.equals(t, true) }.orEmpty().also { if (it.isNotBlank()) said.put(t, it) } }
}
