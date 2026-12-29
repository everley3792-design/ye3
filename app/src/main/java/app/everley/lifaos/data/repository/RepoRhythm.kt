// File: app/src/main/java/app/everley/lifaos/data/repository/RepoRhythm.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.content.Rhythm
import app.everley.lifaos.data.content.Rhythm.Block
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

/** 改過的一段。原本就有的只記改了什麼；自己加的（my_ 開頭）整段都記。[days] 是一到七，空的是每天 */
data class Tweak(val id: String, val from: Int, val to: Int, val zh: String = "", val off: Boolean = false, val icon: String = "", val kind: String = "", val days: String = "")

/** 自己的作息：改過的時間、存好的套組、某一天要用哪一套。 */
object RyPlan {
    fun editKey(mode:String)=when(mode){ "dawn"->"editsDawn";"dawn_full"->"editsDawnFull";else->"edits"}
    const val SET = "ryset"; const val DAY = "ryday"
    fun pack(l: List<Tweak>): String = l.joinToString("\n") { t -> listOf(t.id, "${t.from}", "${t.to}", t.zh.replace("|", "／").replace("\n", " "), if (t.off) "1" else "", t.icon, t.kind, t.days).joinToString("|") }
    fun read(s: String): List<Tweak> = s.lines().mapNotNull { l -> val a = l.split('|'); if (a.size < 8) null else Tweak(a[0], a[1].toIntOrNull() ?: return@mapNotNull null, a[2].toIntOrNull() ?: return@mapNotNull null, a[3], a[4] == "1", a[5], a[6], a[7]) }

    /** 把改過的蓋上去 */
    fun shape(base: List<Block>, t: List<Tweak>, d: LocalDate): List<Block> {
        if (t.isEmpty()) return base
        val by = t.associateBy { it.id }
        val a = base.mapNotNull { b -> val x = by[b.id]; when { x == null || b.kind == "class" -> b; x.off -> null; else -> Block(x.from, x.to, b.id, x.zh.ifBlank { b.zh }, b.icon, b.kind, b.route, b.note, b.focus, b.key) } }
        val mine = t.filter { it.id.startsWith("my_") && !it.off && (it.days.isBlank() || "${d.dayOfWeek.value}" in it.days) }.map { Block(it.from, it.to, it.id, it.zh, it.icon.ifBlank { "clock" }, it.kind.ifBlank { "rest" }) }
        return (a + mine).filter { it.to > it.from }.sortedBy { it.from }
    }

    /** 內建的套組。減半：工作只留上午和一段創作，課只上前兩節 */
    class Kit(val id: String, val zh: String, val icon: String, val say: String)
    val KITS = listOf(Kit("", "平常", "sun", "照作息走"), Kit("half", "減半", "leaf", "工作剩一半，課只上前兩節"), Kit("sale", "發售日", "flag", "營業時段拉長，創作放輕"), Kit("out", "出門日", "compass", "不排工作，課只上前兩節，吃飯和兔子照舊"), Kit("work", "照常上班", "desk", "放假也想做的那天"))

    class In(val meta: RecordEntity, val days: List<RecordEntity>, val sets: List<RecordEntity>, val me: RecordEntity, val swaps: List<RecordEntity>, val rest: Set<String>) {
        fun kit(d: LocalDate): String = days.firstOrNull { it.id == "ryd_$d" }?.refId.orEmpty()
        fun blocks(d: LocalDate, low: Boolean): List<Block> {
            val k = kit(d); val exam = app.everley.lifaos.data.content.Campus.around(d).any { it.kind == "exam" && it.on(d) }; val stage = Ry.stage(meta); val work = k == "work" || app.everley.lifaos.data.content.DawnPlan.workday(d,me.d("rhythmMode")) && !app.everley.lifaos.data.content.DawnPlan.holiday(d,me.d("rhythmMode")) && "off_$d" !in rest && k != "out"
            val classes = Ac.day(d, me, swaps, "acs_$d" in rest, low)
            val scheduleMode=me.d("rhythmMode")
            val actualStage=if(k=="half"||classes.any{it.course.startsWith("exam-")})1 else stage
            var b = if(app.everley.lifaos.data.content.DawnPlan.active(scheduleMode))app.everley.lifaos.data.content.DawnPlan.plan(actualStage,work,low,classes,scheduleMode,d.dayOfWeek.value==3) else Rhythm.day(actualStage,work,low,classes)
            if (k == "sale" && work && !low && !app.everley.lifaos.data.content.DawnPlan.active(scheduleMode)) b = b.mapNotNull { x -> when (x.id) { "make2" -> Block(12 * 60 + 30, 13 * 60 + 30, x.id, x.zh, x.icon, x.kind, x.route, x.note, 25 to 5, x.key); "open" -> Block(13 * 60 + 30, 16 * 60, x.id, x.zh, x.icon, x.kind, x.route, x.note, x.focus, x.key); else -> x } }
            val set = sets.firstOrNull { it.id == k }
            return shape(b, read(if (set != null) set.body else if (k.isBlank()) meta.d(editKey(scheduleMode)) else ""), d)
        }
    }
    fun hours(l: List<Block>): Int = l.filter { it.kind == "work" }.sumOf { it.to - it.from }
}

/** 某一天換一套作息；減半的話，後兩節課也一起先不上，換回來就恢復 */
suspend fun LifaRepository.kitSet(d: LocalDate, kit: String) = db.withTransaction {
    val dao = db.recordDao(); val now = TimeUtil.nowIso(); val id = "ryd_$d"; val old = dao.getById(id)
    if (old != null && old.refId == kit) return@withTransaction
    if (old?.refId == "half" || old?.refId == "out") old.data.forEach { (k, v) -> if (k.startsWith("was")) classSwap(d, k.drop(3).toInt(), v) }
    if (kit.isBlank()) { dao.deleteById(id); return@withTransaction }
    val was = if (kit != "half" && kit != "out") emptyMap() else { val s = dao.getById("acx_$d"); (2..3).associate { "was$it" to s?.d("$it").orEmpty() } }
    if (kit == "half" || kit == "out") (2..3).forEach { classSwap(d, it, "off") }
    dao.upsert(RecordEntity(id, RyPlan.DAY, refId = kit, at = now, updatedAt = now, data = was))
}

/** 改一段作息。[set] 空的是平常這一套 */
suspend fun LifaRepository.tweak(t: Tweak, set: String = "") = db.withTransaction {
    val dao = db.recordDao(); val now = TimeUtil.nowIso()
    val r = (if (set.isBlank()) dao.getById(Ry.ID) else dao.getById(set)) ?: RecordEntity(Ry.ID, "meta", at = now)
    val key=RyPlan.editKey(dao.getById(Ac.ME)?.d("rhythmMode").orEmpty()); val l = RyPlan.read(if (set.isBlank()) r.d(key) else r.body).filter { it.id != t.id } + t
    dao.upsert((if (set.isBlank()) r.with(key to RyPlan.pack(l)) else r.copy(body = RyPlan.pack(l))).copy(updatedAt = now))
}
suspend fun LifaRepository.untweak(id: String, set: String = "") = db.withTransaction {
    val dao = db.recordDao(); val r = dao.getById(set.ifBlank { Ry.ID }) ?: return@withTransaction
    val key=RyPlan.editKey(dao.getById(Ac.ME)?.d("rhythmMode").orEmpty()); val l = if (id == "*") emptyList() else RyPlan.read(if (set.isBlank()) r.d(key) else r.body).filter { it.id != id }
    dao.upsert((if (set.isBlank()) r.with(key to RyPlan.pack(l)) else r.copy(body = RyPlan.pack(l))).copy(updatedAt = TimeUtil.nowIso()))
}

/**
 * 今天排了多少、放得下多少。只算還沒做的小事和有時間的行程；一件沒寫多久的算半小時。
 * 放不下就挑最不急的幾件，問要不要移到最近比較空的平日。
 */
object DayFit {
    class Say(val need: Int, val room: Int, val move: List<RecordEntity>, val to: LocalDate)
    fun check(d: LocalDate, todos: List<RecordEntity>, blocks: List<Block>, busy: Int, now: Int?,mode:String=""): Say? {
        val here = todos.filter { it.state.isBlank() && it.d("day") == "$d" }; if (here.size < 4) return null
        val room = blocks.filter { it.kind == "work" }.sumOf { (it.to - maxOf(it.from, now ?: 0)).coerceAtLeast(0) }; val need = here.sumOf { mins(it) } + busy
        if (need <= room || room == 0 && now != null && now > 17 * 60) return null
        var over = need - room; val out = ArrayList<RecordEntity>()
        for (t in here.filter { !it.fav && it.d("time").isBlank() }.sortedByDescending { it.sortOrder }) { if (over <= 0) break; out += t; over -= mins(t) }
        if (out.isEmpty()) return null
        val to = (1L..7L).map { d.plusDays(it) }.filter { app.everley.lifaos.data.content.DawnPlan.workday(it,mode)&&!app.everley.lifaos.data.content.DawnPlan.holiday(it,mode) }.minByOrNull { x -> todos.count { it.state.isBlank() && it.d("day") == "$x" } * 10 + TimeUtil.daysBetween(d, x) } ?: d.plusDays(1)
        return Say(need, room, out, to)
    }
    private fun mins(r: RecordEntity) = r.d("mins").toIntOrNull() ?: 30
}

/** 今天輕一點，只有這一個開關：half 減半、one 只留一件、off 整天休息、空白是照平常 */
suspend fun LifaRepository.lighter(k: String, d: LocalDate = TimeUtil.today()) {
    val low = app.everley.lifaos.data.preferences.EnergyMode.LOW; val ok = app.everley.lifaos.data.preferences.EnergyMode.STEADY
    if (k != "off" && db.recordDao().getById("off_$d")?.kind == "dayoff") dayOff(false, d)
    kitSet(d, if (k == "half") "half" else ""); if (k == "off") dayOff(true, d) else if (k == "one") prefs.setEnergy(low) else if (prefs.current().energy == low) prefs.setEnergy(ok)
}
