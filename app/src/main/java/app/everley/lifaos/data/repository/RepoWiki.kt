// File: app/src/main/java/app/everley/lifaos/data/repository/RepoWiki.kt
package app.everley.lifaos.data.repository

import app.everley.lifaos.data.content.Wiki
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.LocalTime

/** 大百科裡屬於自己的那一面。 */
object Wk {
    const val MINE = "wiki"       // id wk_名字：state read 讀過 mine 收進來，body 筆記，images 照片，data：size weather
    const val WALK = "wiki_walk"  // 散步任務：title 任務，images，body，data：say 霖蘅寫的
    const val GAME = "wiki_game"  // 真的還是傳說，id wg_週一：num 對幾題，num2 幾題
    const val HERB = "herb"       // 女巫的花園：title 哪一種，at 種下的日子，until 上次澆水，body 觀察，data：days log
    const val NOTE = "nat_note"   // 自然筆記：title 看到什麼，body 看到的，images，data：guess size weather
    const val TABLE = "season_tb" // 季節桌，id st_日期：title 節氣，images，body
    fun id(n: String) = "wk_$n"
    fun due(h: RecordEntity, d: LocalDate): Boolean { val last = TimeUtil.dateOf(h.until.ifBlank { h.at }) ?: return true; return last.plusDays(h.d("days").toLongOrNull() ?: 3) <= d }
}
suspend fun LifaRepository.wikiRead(name: String) { val dao = db.recordDao(); val now = TimeUtil.nowIso(); val r = dao.getById(Wk.id(name)); dao.upsert((r ?: RecordEntity(Wk.id(name), Wk.MINE, name, state = "read", at = now)).copy(updatedAt = now)) }
suspend fun LifaRepository.herbWater(id: String): Gain? { val dao = db.recordDao(); val h = dao.getById(id) ?: return null; val now = TimeUtil.nowIso(); val today = TimeUtil.todayKey(); if (h.until.take(10) == today) return null; dao.upsert(h.copy(until = now, num = h.num + 1, updatedAt = now)); return practiceSkill("sk_witch", 5) }
suspend fun LifaRepository.wikiToday(d: LocalDate): List<DayItem> {
    if (!Joins.on("wiki_today")) return emptyList(); val dao = db.recordDao(); val out = ArrayList<DayItem>()
    // 沒打開過大百科的人先不排，第一次翻開之後才每天一頁
    val mine = dao.getKind(Wk.MINE); if (mine.isNotEmpty()) Wiki.today(d)?.let { p -> val ok = mine.any { it.title == p.name && TimeUtil.dateOf(it.updatedAt) == d }; out += DayItem("wk:$d", DayKind.CLASS, "", p.icon, "今天的一頁：${p.name}", p.vol.zh + "・三十秒讀完", LocalTime.of(8, 50), ok, act = if (ok) "" else "翻開", route = "dex/w:${p.name}") }
    val dry = dao.getKind(Wk.HERB).filter { it.state != "over" && Wk.due(it, d) }; if (dry.isNotEmpty()) out += DayItem("hb:$d", DayKind.CLASS, "", "drop", "澆水：${dry.joinToString("、") { it.title }}", "先摸摸土，濕的就不用", act = "去看看", route = "dex/herbs")
    return out
}
