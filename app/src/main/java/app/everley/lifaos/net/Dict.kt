// File: app/src/main/java/app/everley/lifaos/net/Dict.kt
package app.everley.lifaos.net

import android.content.Context
import app.everley.lifaos.data.content.EnglishPack
import kotlinx.serialization.json.*
import java.io.File
import java.net.URLEncoder

/** 查單字：先看 App 裡有沒有，再問開放字典（dictionaryapi.dev，資料來自維基詞典）；中文用 MyMemory。查過的會留著，沒網路也看得到。 */
class Sense(val pos: String, val def: String, val ex: String)
class WordInfo(val word: String, val phon: String, val uk: String, val us: String, val senses: List<Sense>, val syn: List<String>, val ant: List<String>, val zh: String)

object Dict {
    private fun f(c: Context, w: String) = File(File(c.filesDir, "dict").apply { mkdirs() }, w.filter { it.isLetter() || it == '-' }.take(40) + ".json")
    fun cambridge(w: String) = "https://dictionary.cambridge.org/dictionary/english-chinese-traditional/" + URLEncoder.encode(w.trim().lowercase().replace(' ', '-'), "UTF-8")
    private fun JsonElement?.s() = (this as? JsonPrimitive)?.contentOrNull.orEmpty()
    private fun JsonElement?.l() = (this as? JsonArray).orEmpty()

    fun parse(raw: String, zh: String): WordInfo? = runCatching {
        val a = Json.parseToJsonElement(raw).jsonArray.map { it.jsonObject }; val ph = a.flatMap { it["phonetics"].l() }.map { it.jsonObject }; val aud = ph.map { it["audio"].s() }.filter { it.startsWith("https") }
        val me = a.flatMap { it["meanings"].l() }.map { it.jsonObject }
        WordInfo(a[0]["word"].s(), a.firstNotNullOfOrNull { it["phonetic"].s().ifBlank { null } } ?: ph.firstNotNullOfOrNull { it["text"].s().ifBlank { null } }.orEmpty(), aud.firstOrNull { "-uk" in it }.orEmpty(), aud.firstOrNull { "-us" in it }.orEmpty().ifBlank { aud.firstOrNull { "-uk" !in it }.orEmpty() },
            me.flatMap { m -> m["definitions"].l().take(3).map { d -> d.jsonObject.let { Sense(m["partOfSpeech"].s(), it["definition"].s(), it["example"].s()) } } }.filter { it.def.isNotBlank() }.take(8),
            me.flatMap { m -> m["synonyms"].l().map { it.s() } + m["definitions"].l().flatMap { it.jsonObject["synonyms"].l().map { s -> s.s() } } }.filter { it.isNotBlank() }.distinct().take(8), me.flatMap { m -> m["antonyms"].l().map { it.s() } }.filter { it.isNotBlank() }.distinct().take(6), zh)
    }.getOrNull()

    suspend fun look(c: Context, word: String): WordInfo? {
        val tries = EnglishPack.bases(word)
        val own = EnglishPack.pack.words.firstOrNull { it.word in tries }
        for (t in tries) { val x = f(c, t); if (x.exists()) runCatching { val o = Json.parseToJsonElement(x.readText()).jsonObject; parse(o["en"].s(), o["zh"].s()) }.getOrNull()?.let { return it } }
        if (Online.on(c, Wire.DICT) && Online.connected(c)) for (t in tries.take(4)) {
            val raw = Online.get("https://api.dictionaryapi.dev/api/v2/entries/en/" + URLEncoder.encode(t, "UTF-8")) ?: continue
            val zh = own?.zh ?: zh(t); val i = parse(raw, zh) ?: continue
            runCatching { f(c, t).writeText(buildJsonObject { put("en", raw); put("zh", zh) }.toString()) }; return i
        }
        return own?.let { WordInfo(it.word, "", "", "", listOf(Sense(it.pos, it.zh, it.line)), emptyList(), emptyList(), it.zh) }
    }
    /** 一個字或一句話的中文 */
    suspend fun zh(t: String): String { val r = Online.get("https://api.mymemory.translated.net/get?q=" + URLEncoder.encode(t.take(400), "UTF-8") + "&langpair=en%7Czh-TW") ?: return ""; return runCatching { Json.parseToJsonElement(r).jsonObject["responseData"]!!.jsonObject["translatedText"].s() }.getOrDefault("").takeIf { !it.startsWith("MYMEMORY") && !it.equals(t, true) }.orEmpty() }
}
