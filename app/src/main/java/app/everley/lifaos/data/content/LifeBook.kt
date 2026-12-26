// File: app/src/main/java/app/everley/lifaos/data/content/LifeBook.kt
package app.everley.lifaos.data.content

import android.content.Context
import app.everley.lifaos.data.local.LifaJson

/** 霖蘅的生活資料庫（assets/life.json，由 tools/content/life 產生）。 */
object LifeBook {
    private lateinit var app: Context
    fun init(c: Context) { app = c.applicationContext }
    val pack: LifePack by lazy { runCatching { LifaJson.decodeFromString(LifePack.serializer(), app.assets.open("life.json").use { it.readBytes().toString(Charsets.UTF_8) }) }.getOrDefault(LifePack()).let { p -> val m = TeaMore.more; p.copy(chains = p.chains + TeaMore.talk + TeaMore.arcTalk, calls = p.calls + m.calls, comments = p.comments + m.tone.mapKeys { "t:${it.key}" }, duet = m.duet) } }
}
