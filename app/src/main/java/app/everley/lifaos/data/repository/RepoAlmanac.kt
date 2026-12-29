// File: app/src/main/java/app/everley/lifaos/data/repository/RepoAlmanac.kt
package app.everley.lifaos.data.repository

import app.everley.lifaos.data.content.Almanac
import app.everley.lifaos.data.content.Campus
import app.everley.lifaos.data.local.entity.CalendarEventEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

/** 半年曆的紀錄：id alm_日期，state done 是活動做過了，body 那天留下的一句，data：work 作業、workAt 交的時間、a0… 考題的回答、tick 自己看過的項目。 */
object Alm {
    const val KIND = "almanac"; const val SET = "alm_set"
    fun id(k: String) = "alm_$k"
    fun ref(k: String) = "alm-$k"
    /** 作業交了沒：寫在這裡的，或交給教授的 */
    fun handed(e: Almanac.Event, r: RecordEntity?, works: Set<String>) = r?.d("work").orEmpty().isNotBlank() || r?.images.orEmpty().isNotEmpty() || ref(e.key) in works
    fun apply(r: RecordEntity?) { Almanac.her = r?.d("her").orEmpty().ifBlank { "03-09" }; Almanac.mine = r?.d("me").orEmpty().ifBlank { "04-15" } }
    /** 那天本來就有的事：學校考試最重，自己的行程一件算一 */
    fun load(own: List<CalendarEventEntity>,mode:String=""): (LocalDate) -> Int {
        val seen = HashMap<LocalDate, Int>()
        return { d -> seen.getOrPut(d) { (if (Campus.around(d).any { it.kind == "exam" && it.on(d) }) 5 else 0) + (if (ThemeWeek.at(d,mode) != null) 1 else 0) + own.count { it.repeatDays == 0 && GameMath.isDueOn(it, d) }.coerceAtMost(3)+(if(app.everley.lifaos.data.content.DawnPlan.workday(d,mode)&&!app.everley.lifaos.data.content.DawnPlan.holiday(d,mode))0 else 10000) } }
    }
}

/** 今天的那一件，和今天要交的作業，排進「今天」 */
internal suspend fun LifaRepository.almanacToday(d: LocalDate): List<DayItem> {
    if (!Joins.on("alm_today") || d.year != Almanac.YEAR) return emptyList(); val dao = db.recordDao(); Alm.apply(dao.getById(Alm.SET)); val l = Almanac.all;val mode=dao.getById(Ac.ME)?.d("rhythmMode").orEmpty();val rest=!app.everley.lifaos.data.content.DawnPlan.workday(d,mode)||app.everley.lifaos.data.content.DawnPlan.holiday(d,mode); val due = Almanac.dues(l, Alm.load(db.calendarEventDao().getAll(),mode)); val works = dao.getKind(Ac.WORK).map { it.refId }.toSet(); val out = ArrayList<DayItem>()
    l.filter { it.on(d) }.forEach { e -> val r = dao.getById(Alm.id(e.key)); val ok = r?.state == "done"; out += DayItem("alm:${e.key}", DayKind.HER, "", e.icon, e.zh, when (e.where) { 'W' -> "島上"; 'R' -> "現實"; else -> "島上和現實" } + "・自由參加", done = ok, act = if (ok) "" else "看看", route = "almanac/${e.key}") }
    l.filter { due[it.key]?.day == d && !rest }.forEach { e -> val ok = Alm.handed(e, dao.getById(Alm.id(e.key)), works); out += DayItem("almw:${e.key}", DayKind.HER, "", "feather", "「${e.zh}」的自主練習", "今天有空再做，日期僅供參考", done = ok, act = if (ok) "" else "寫", route = "almanac/${e.key}") }
    return out
}
