// File: app/src/main/java/app/everley/lifaos/data/repository/Agenda.kt
package app.everley.lifaos.data.repository

import app.everley.lifaos.data.content.Period
import android.content.Context
import androidx.room.withTransaction
import app.everley.lifaos.data.content.Almanac
import app.everley.lifaos.data.content.Campus
import app.everley.lifaos.data.content.Rhythm
import app.everley.lifaos.data.local.entity.BountyEntity
import app.everley.lifaos.data.local.entity.BountyStage
import app.everley.lifaos.data.local.entity.CalendarEventEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.LocalDateTime

/** 日曆的五層，每一層都能單獨關掉。手機日曆那一層在 PhoneCal。 */
enum class Layer(val zh: String, val icon: String, val color: String) { STUDY("學院", "school", "#6FAE9C"), WORK("工作", "desk", "#D98F3E"), LIFE("生活", "leaf", "#56BA5A"), DAILY("作息", "clock", "#4FCBD0"), HER("霖蘅的約", "fan", "#F2A3BE"), PHONE("手機日曆", "phone", "#8B9DF2") }

/**
 * 一份時間表：課、考試、發售、截稿、繳費、回診，全部從各自的紀錄讀出來，不另外存一份。
 * 變成日曆看得懂的樣子，id 用 [TAG] 開頭；點了去原本的地方，不在日曆裡編輯。
 */
object Agenda {
    const val TAG = "ag:"
    fun mine(e: CalendarEventEntity): Boolean = e.id.startsWith(TAG)
    /** 點下去要去哪裡 */
    fun route(e: CalendarEventEntity): String = e.petId
    /** 課：哪一天第幾節 */
    fun period(e: CalendarEventEntity): Pair<LocalDate, Int>? = e.id.removePrefix(TAG + "class_").takeIf { e.id.startsWith(TAG + "class_") }?.split('_')?.let { a -> runCatching { LocalDate.parse(a[0]) to a[1].toInt() }.getOrNull() }
    fun layer(e: CalendarEventEntity): Layer = when { mine(e) -> Layer.entries.firstOrNull { it.name == e.categoryId } ?: Layer.LIFE; e.id.startsWith("ev_hd") -> Layer.HER; e.kind == "commission" -> Layer.WORK; else -> Layer.LIFE }

    private fun hm(m: Int) = "%02d:%02d".format((m / 60) % 24, m % 60)
    private fun ev(id: String, l: Layer, title: String, d: LocalDate, from: Int? = null, to: Int? = null, route: String, color: String = l.color, note: String = "", end: LocalDate? = null, done: Boolean = false) = CalendarEventEntity(
        TAG + id, title = title, kind = "agenda", date = d.toString(), time = from?.let(::hm).orEmpty(), endTime = to?.let { if (it >= 1440) "23:59" else hm(it) }.orEmpty(), petId = route, categoryId = l.name, allDay = from == null, remind = false, colorHex = color, note = note,
        endDate = end?.takeIf { it > d }?.toString().orEmpty(), lastDoneDate = if (done) d.toString() else "",
    )

    /** 用到的紀錄種類，畫面要跟著這些一起更新 */
    val KINDS = listOf(Ac.WORK, Homework.KIND, ThemeWeek.KIND, Rec.FRIEND, HerRec.DATE, Alm.KIND, Ac.ME, Ac.SWAP, Ac.SICK, Ac.ATTEND, Ac.LESSON, St.LAUNCH, Rec.BILL, Rec.REMIND, Rec.PAPER, Rec.TODO, PLANPOST, Rec.DESIGN)

    fun build(from: LocalDate, to: LocalDate, recs: Map<String, List<RecordEntity>>, jobs: List<BountyEntity>, /** 今天是低電量的話，課只剩第一節 */ lowOn: LocalDate? = null,own:List<CalendarEventEntity> = emptyList()): List<CalendarEventEntity> {
        fun k(s: String): List<RecordEntity> = recs[s].orEmpty()
        val out = ArrayList<CalendarEventEntity>()
        val me = Ac.me(k(Ac.ME));val mode=me.d("rhythmMode");Alm.apply(k(Alm.KIND).firstOrNull{it.id==Alm.SET}); val sick = k(Ac.SICK).map { it.id }.toSet(); val att = k(Ac.ATTEND).filter { it.state == "done" }.map { it.id }.toSet(); val swaps = k(Ac.SWAP); val lessons = k(Ac.LESSON)
        val since = runCatching { LocalDate.parse(me.d("since")) }.getOrNull()
        if (since != null) {
            var d = maxOf(from, since)
            while (d <= to) { Ac.day(d, me, swaps, "acs_$d" in sick, d == lowOn).forEach { p -> out += ev("class_${d}_${p.slot}", Layer.STUDY, p.zh, d, p.from, p.to, Ac.route(p.course, lessons), Campus.color(p.course), "第 ${p.slot + 1} 節", done = "aca_${d}_${p.slot}" in att) }; d = d.plusDays(1) }
            Campus.around(from).plus(Campus.around(to)).distinctBy { it.en + it.from }.filter { it.from <= to && it.to >= from && it.kind != "off" && it.en != "Theme Week" }.forEach { e -> out += ev("campus_${e.from}_${e.en.hashCode()}", Layer.STUDY, e.zh, e.from, route = if (e.kind == "exam") "academy/exam" else "academy", color = if (e.kind == "exam") "#7F8CE0" else Layer.STUDY.color, note = e.note, end = e.to) }
        }
        // 作業、專題週、年曆作業的交件日
        if (since != null) Homework.school(from, me, k(Homework.KIND), k(Ac.WORK)).ifEmpty { Homework.school(to, me, k(Homework.KIND), k(Ac.WORK)) }.forEach { h -> h.due?.takeIf { it in from..to }?.let { out += ev("hw_${h.id}", Layer.STUDY, "交：${h.zh}", it, route = h.route, color = h.color, note = Campus.name(h.course).first, done = h.done) } }
        if (Joins.on("theme_week")) (ThemeWeek.mondays(from.year) + ThemeWeek.mondays(to.year)).distinct().forEach { m -> val r = k(ThemeWeek.KIND).firstOrNull { it.id == ThemeWeek.id(m) }; ThemeWeek.steps.forEachIndexed { i, s -> val x = ThemeWeek.dates(m,mode)[i]; if (x in from..to) out += ev("tw_$x", Layer.STUDY, "專題週・${s.zh}", x, route = "academy/week", color = "#5FA85B", done = r?.d("d$i").orEmpty().isNotBlank()) } }
        // 島上的活動
        var fd = from; val fest = LinkedHashMap<String, Triple<app.everley.lifaos.data.content.IslandEvent, LocalDate, LocalDate>>(); while (fd <= to) { app.everley.lifaos.data.content.IslandEvents.running(fd, 0, emptySet()).forEach { r -> val old = fest[r.key]; fest[r.key] = Triple(r.event, old?.second ?: fd, fd) }; fd = fd.plusDays(1) }
        fest.forEach { (key, e) -> out += ev("isle_$key", Layer.HER, "島上：${e.first.name}", e.second, route = "dex/events", color = e.first.colorHex, note = "自由參加，活動限定收藏", end = e.third) }
        // Seasonal pass uses the same computed season key seen in the pass screen.
        var seasonDate=from
        val seenSeasons=HashSet<String>()
        while(seasonDate<=to){
            val s=TimeUtil.seasonOf(seasonDate)
            if(seenSeasons.add(s.key)){
                val end=generateSequence(seasonDate){it.plusDays(1)}.takeWhile{TimeUtil.seasonOf(it).key==s.key}.last()
                out+=ev("pass_${s.key}",Layer.HER,"季節通行證",seasonDate,route="pass",note="累積進度，選用活動",end=end)
            }
            seasonDate=seasonDate.plusDays(1)
        }
        // 朋友的生日
        k(Rec.FRIEND).forEach { f -> Drawers.birthday(f.d("bday"), from)?.takeIf { it in from..to }?.let { out += ev("bday_${f.id}", Layer.LIFE, "${f.title}的生日", it, route = "people/friends", color = "#F2A3BE") } }
        k(St.LAUNCH).forEach { l ->
            val a = St.iso(l.at) ?: return@forEach; val b = St.iso(l.until) ?: return@forEach
            St.steps(a, b).forEachIndexed { i, s -> val d = s.at.toLocalDate(); if (d in from..to) { val m = s.at.hour * 60 + s.at.minute; out += ev("launch_${l.id}_$i", Layer.WORK, "${s.zh}：${l.title}", d, m, m + 30, "atelier/launch", if (s.zh == "開標" || s.zh == "結標") "#EF6F61" else Layer.WORK.color, done = l.d("s$i") == "1") } }
        }
        jobs.filter { it.sealedAt.isBlank() && it.stage != BountyStage.POSTED && it.due.isNotBlank() }.forEach { b -> runCatching { LocalDate.parse(b.due.take(10)) }.getOrNull()?.takeIf { it in from..to }?.let { out += ev("due_${b.id}", Layer.WORK, "交稿：${b.title}", it, route = "bounty/${b.id}", color = "#C98F4E") } }
        k(Rec.BILL).filter { it.state != "off" }.forEach { b ->
            var m = from.withDayOfMonth(1)
            while (m <= to) { val x = m.withDayOfMonth(BillMath.dayOf(b).coerceAtMost(m.lengthOfMonth())); if (x in from..to) out += ev("bill_${b.id}_$x", Layer.LIFE, "繳${b.title}", x, route = "wallet", color = "#E3B52E", note = if (b.num > 0) GameMath.formatNt(b.num.toLong()) else "", done = b.d("last") >= BillMath.ym(x)); m = m.plusMonths(1) }
        }
        k(Rec.REMIND).filter { it.tag == "visit" && it.state != "off" }.forEach { r -> runCatching { LocalDate.parse(r.d("date")) }.getOrNull()?.takeIf { it in from..to }?.let { d -> val m = runCatching { java.time.LocalTime.parse(r.d("times").substringBefore(',').trim().padStart(5, '0')) }.getOrNull()?.let { it.hour * 60 + it.minute }; out += ev("visit_${r.id}", Layer.LIFE, "回診：${r.title}", d, m, m?.plus(60), "remind", "#5EB9E8") } }
        if (Joins.on("alm_today") && to.year >= Almanac.YEAR && from.year <= Almanac.YEAR) Almanac.all.filter { it.from <= to && it.to >= from }.forEach { e -> out += ev("alm_${e.key}", Layer.HER, e.zh, e.from, route = "almanac/${e.key}", color = e.cat.color, note = when (e.where) { 'W' -> "島上"; 'R' -> "現實"; else -> "島上和現實" }, end = e.to, done = k(Alm.KIND).any { it.id == Alm.id(e.key) && it.state == "done" }) }.also { val l = Almanac.all; val got = k(Ac.WORK).map { it.refId }.toSet(); val due = Almanac.dues(l, Alm.load(own,mode)); l.forEach { e -> due[e.key]?.day?.takeIf { it in from..to }?.let { x -> out += ev("almw_${e.key}", Layer.HER, "自主練習：${e.zh}", x, route = "almanac/${e.key}", color = e.cat.color, note = "想晚一點也可以", done = Alm.handed(e, k(Alm.KIND).firstOrNull { it.id == Alm.id(e.key) }, got)) } } }
        // 重要的東西放在鎖後面，日曆上不寫是哪一份
        k(Rec.PAPER).forEach { r -> runCatching { LocalDate.parse(r.d("until")) }.getOrNull()?.takeIf { it in from..to }?.let { out += ev("paper_${r.id}", Layer.LIFE, "有一份重要的東西到期", it, route = "papers", color = "#C98F4E") } }
        // 週六早上的選修館
        if (Ac.joined(Ac.me(k(Ac.ME)))) { var e = from; while (e <= to) { Campus.elective(e)?.let { c -> out += ev("elect_$e", Layer.STUDY, if (c == "game") "選修館：遊戲課" else "選修館：戶外寫生", e, 600, 720, "academy/${Ac.next(c, k(Ac.LESSON))?.let { "lesson-${it.id}" } ?: "course"}", Campus.color(c), "想去才去，不記出席") }; e = e.plusDays(1) } }
        // 自己加的課
        k(Vi.COURSE).forEach { c -> val w = c.d("day").toIntOrNull() ?: return@forEach; val m = c.d("from").split(':').let { (it.getOrNull(0)?.toIntOrNull() ?: 10) * 60 + (it.getOrNull(1)?.toIntOrNull() ?: 0) }; var e = from; while (e <= to) { if (e.dayOfWeek.value == w) out += ev("own_${c.id}_$e", Layer.STUDY, c.title, e, m, m + 50, "academy/videos", "#D9694F", "自己加的課"); e = e.plusDays(1) } }
        // 答應自己的小事：沒做完的跟著你三天，再久就回到籃子裡，不留在過去
        val today = TimeUtil.today()
        k(Rec.TODO).forEach { r -> val d0 = DayMath.day(r) ?: return@forEach; val done = r.state == "done"; if (!done && (r.state.isNotBlank() || d0 < today.minusDays(DayMath.KEEP_DAYS))) return@forEach
            val d = if (done || d0 >= today) d0 else today; if (d in from..to) { val m = mins(r.d("time")); out += ev("td_${r.id}", Layer.LIFE, r.title, d, m, m?.plus(30), "today", "#56BA5A", done = done) } }
        // 排好的貼文
        k(PLANPOST).forEach { r -> val a = St.iso(r.at) ?: return@forEach; val d = a.toLocalDate(); if (d in from..to) { val m = a.hour * 60 + a.minute; out += ev("post_${r.id}", Layer.WORK, "貼文：${r.title}", d, m, m + 30, "atelier/plan", "#8B9DF2", note = r.tag.replace(",", "、"), done = r.state == "done") } }
        // 單獨結標的孩子；跟著一整批發售的，上面已經有了
        val batch = k(St.LAUNCH).map { it.refId }.filter { it.isNotBlank() }.toSet()
        k(Rec.DESIGN).filter { it.state == "上架" && it.refId !in batch }.forEach { r -> val b = St.iso(r.d("end")) ?: return@forEach; val d = b.toLocalDate(); if (d in from..to) { val m = b.hour * 60 + b.minute; out += ev("end_${r.id}", Layer.WORK, "結標：${app.everley.lifaos.data.content.Adopt.name(r).ifBlank { "還沒取名" }}", d, m, m + 30, "atelier/sell:${r.id}", "#EF6F61") } }
        var cd = from.withDayOfMonth(1); while (cd <= to) { val x = (0L..6L).map { cd.withDayOfMonth(cd.lengthOfMonth()).minusDays(it) }.first { closeDay(it) }; if (x in from..to) out += ev("close_$x", Layer.WORK, "決算日", x, route = "atelier/shop", color = "#C98F4E"); cd = cd.plusMonths(1) }
        return out
    }
    private fun mins(s: String): Int? = runCatching { java.time.LocalTime.parse(s.trim().padStart(5, '0')) }.getOrNull()?.let { it.hour * 60 + it.minute }

    /** 一天的作息，墊在日曆底下：上班、吃飯、兔子、散步、睡前。課已經在行程裡了，這裡不重複。[low] 只看今天的電量 */
    fun bands(d: LocalDate, ry: RyPlan.In, low: Boolean, layers: Set<Layer>): List<Rhythm.Block> =
        ry.blocks(d, low).filter { b -> b.kind != "class" && (if (b.kind == "work") Layer.WORK else Layer.DAILY) in layers }
    fun tone(kind: String): String = when (kind) { "work" -> "#D98F3E"; "eat" -> "#F5A44C"; "care" -> "#4FCBD0"; else -> "#8B9DF2" }

    /** 在日曆裡直接改日期或時間：小事和貼文可以；其他的回傳 false，去原本的地方改 */
    fun moved(e: CalendarEventEntity, r: RecordEntity, to: LocalDate, time: String): RecordEntity? = when {
        e.id.startsWith(TAG + "td_") -> r.with("day" to "$to", "time" to if (e.allDay) r.d("time") else time)
        e.id.startsWith(TAG + "post_") -> St.iso(r.at)?.let { a -> r.copy(at = LocalDateTime.of(to, mins(time)?.let { java.time.LocalTime.of(it / 60, it % 60) } ?: a.toLocalTime()).atZone(TimeUtil.zone).toOffsetDateTime().toString()) }
        else -> null
    }
    fun ref(e: CalendarEventEntity): String = e.id.removePrefix(TAG).substringAfter('_')

    // ── 開關 ──
    private fun sp(c: Context) = c.getSharedPreferences("lifa_layers", Context.MODE_PRIVATE)
    fun on(c: Context): Set<Layer> = Layer.entries.filter { sp(c).getBoolean(it.name, true) }.toSet()
    fun set(c: Context, l: Layer, v: Boolean) = sp(c).edit().putBoolean(l.name, v).apply()
}

/** 作息：現在第幾階段、從哪天開始、要不要顯示。 */
object Ry {
    const val ID = "rhythm"
    fun of(l: List<RecordEntity>): RecordEntity = l.firstOrNull { it.id == ID } ?: RecordEntity(ID, "meta")
    fun stage(r: RecordEntity): Int = r.d("stage").toIntOrNull()?.coerceIn(1, 3) ?: 1
    fun on(r: RecordEntity): Boolean = r.d("on") != "0"
    fun days(r: RecordEntity): Int = runCatching { TimeUtil.daysBetween(LocalDate.parse(r.d("since")), TimeUtil.today()).toInt() }.getOrDefault(0)
}

/** 換階段：晚課的節數跟著一起換。 */
suspend fun LifaRepository.stageSet(n: Int) = db.withTransaction {
    val dao = db.recordDao(); val now = TimeUtil.nowIso(); val r = dao.getById(Ry.ID) ?: RecordEntity(Ry.ID, "meta", at = now)
    dao.upsert(r.with("stage" to "$n", "since" to TimeUtil.todayKey(), "on" to "1").copy(updatedAt = now))
    dao.getById(Ac.ME)?.let { dao.upsert(it.with("load" to "${Rhythm.stage(n).load}").copy(updatedAt = now)) }
}

/** 18.5：照你的決定，作息直接排到最滿（上班 7 小時、晚課 4 節）。只做一次，之後自己換階段都不會被改回來。 */
suspend fun LifaRepository.fullDay() { val dao = db.recordDao(); val r = dao.getById(Ry.ID); if (r?.d("full") == "1") return; if (r == null || Ry.stage(r) < 3) stageSet(3); (dao.getById(Ry.ID) ?: RecordEntity(Ry.ID, "meta", at = TimeUtil.nowIso())).let { dao.upsert(it.with("full" to "1")) } }

/** 今天的作息 */
suspend fun LifaRepository.rhythmToday(now: LocalDateTime = LocalDateTime.now()): List<Rhythm.Block> {
    val d = now.toLocalDate(); val dao = db.recordDao(); val low = St.mode(prefs.current().energy) == St.Mode.LOW; val me = dao.getById(Ac.ME) ?: RecordEntity(Ac.ME, Ac.ME)
    return RyPlan.In(dao.getById(Ry.ID) ?: RecordEntity(Ry.ID, "meta"), listOfNotNull(dao.getById("ryd_$d")), dao.getKind(RyPlan.SET), me, listOfNotNull(dao.getById("acx_$d")), listOf("off_$d", "acs_$d").filter { dao.getById(it) != null }.toSet()).blocks(d, low)
}

/** 今天請假：一顆鈕把課、工作和小事收成最小版。沒做的放到明天，不記缺席；取消就全部回來。 */
suspend fun LifaRepository.dayOff(on: Boolean, d: LocalDate = TimeUtil.today()): Unit = db.withTransaction {
    val dao = db.recordDao(); val now = TimeUtil.nowIso(); val id = "off_$d"
    if (on) {
        val moved = dao.getKind(Rec.TODO).filter { it.state.isBlank() && it.d("day") == "$d" }; moved.forEach { dao.upsert(it.with("day" to "${d.plusDays(1)}").copy(updatedAt = now)) }
        val was = prefs.current().energy.name; val sick = dao.getById("acs_$d") != null
        dao.upsert(RecordEntity("acs_$d", Ac.SICK, at = now, updatedAt = now))
        dao.upsert(RecordEntity(id, "dayoff", at = now, updatedAt = now, data = mapOf("todo" to moved.joinToString(",") { it.id }, "energy" to was, "sick" to if (sick) "1" else "")))
        prefs.setEnergy(app.everley.lifaos.data.preferences.EnergyMode.LOW)
    } else dao.getById(id)?.let { r ->
        r.d("todo").split(',').filter { it.isNotBlank() }.forEach { t -> dao.getById(t)?.takeIf { it.state.isBlank() }?.let { dao.upsert(it.with("day" to "$d").copy(updatedAt = now)) } }
        if (r.d("sick") != "1") dao.deleteById("acs_$d"); runCatching { prefs.setEnergy(app.everley.lifaos.data.preferences.EnergyMode.valueOf(r.d("energy"))) }; dao.deleteById(id)
    }
}

/** 某一段日子的全部：自己寫的行程，加上課、作業、考試、年曆、委託、發售、繳費、生日。首頁、摘要、搜尋、匯出都從這裡讀。 */
suspend fun LifaRepository.timeline(from: LocalDate, to: LocalDate = from): List<CalendarEventEntity> {
    val dao = db.recordDao(); val low = if (St.mode(prefs.current().energy) == St.Mode.LOW) TimeUtil.today() else null; val own = db.calendarEventDao().getAll().flatMap { e -> generateSequence(from) { it.plusDays(1) }.takeWhile { it <= to }.filter { GameMath.isDueOn(e, it) }.map { d -> if (e.date == d.toString()) e else e.copy(date = d.toString()) }.toList() }
    return (own + Agenda.build(from, to, Agenda.KINDS.associateWith { dao.getKind(it) }, db.bountyDao().getAll(), low,own)).sortedWith(compareBy({ it.date }, { it.time.ifBlank { "00:00" } }))
}
