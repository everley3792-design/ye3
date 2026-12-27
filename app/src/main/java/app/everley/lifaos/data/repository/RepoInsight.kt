// File: app/src/main/java/app/everley/lifaos/data/repository/RepoInsight.kt
package app.everley.lifaos.data.repository

import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.random.Random

const val MUSE = "muse"

/** 智能分析的開關和最近說過的話，存在一筆 meta。 */
class MuseSet(val r: RecordEntity) {
    val said: Said get() = Said.load(r.d("said"), r.d("mute"))
    /** 不想被分析的面向 */
    val off: Set<Side1> get() = r.d("off").split(',').mapNotNull { n -> Side1.entries.firstOrNull { it.name == n } }.toSet()
    /** 霖蘅看不到的種類（預設全部都看得到） */
    val hidden: Set<DeedKind> get() = r.d("hide").split(',').mapNotNull { n -> DeedKind.entries.firstOrNull { it.name == n } }.toSet()
    val on: Boolean get() = r.d("on") != "0"
}
suspend fun LifaRepository.museSet(): MuseSet = MuseSet(database.recordDao().getById(MUSE) ?: RecordEntity(MUSE, "meta"))
suspend fun LifaRepository.museSave(vararg kv: Pair<String, String>) { database.recordDao().upsert(museSet().r.with(*kv).copy(updatedAt = TimeUtil.nowIso())) }
suspend fun LifaRepository.museSaid(w: Word1) { val (a, b) = museSet().said.plus(w, TimeUtil.today()).save(); museSave("said" to a, "mute" to b) }
suspend fun LifaRepository.museMute(topic: String, on: Boolean = true) { val (a, b) = museSet().said.mute(topic, on).save(); museSave("said" to a, "mute" to b) }

/** 現在看得出來的事，和今天適合的分量 */
class Now1(val looks: List<DayLook> = emptyList(), val deeds: List<Deed> = emptyList(), val finds: List<Finding> = emptyList(), val heed: String? = null, val load: Int = 1, val recall: Double? = null, val on: Boolean = true) {
    val newWords: Int get() = Insight.newWords(load, recall)
    val reviews: Int get() = Insight.reviews(load)
    val loadName: String get() = when (load) { 0 -> "少一點"; 1 -> "剛剛好"; else -> "可以多一點" }
}

/** 全 App 共用的一份分析結果；打開 App、換狀態、進洞察的時候重新算。 */
object Brain { val now = MutableStateFlow(Now1()); @Volatile var at = 0L }

suspend fun LifaRepository.looks(days: Int = 90): Pair<List<DayLook>, List<Deed>> {
    val end = TimeUtil.today(); val from = end.minusDays(days - 1L); val db = database
    val recs = db.recordDao().getLight(); val deeds = dayBook(from, end); val by = deeds.groupBy { it.day }
    val f = WeekMath.facts(days, end, recs, db.journalDao().getAll(), db.transactionDao().getAll(), emptyList(), emptyList())
    val words = recs.filter { it.kind == "word_day" }.associateBy { it.tag }; val ev = db.calendarEventDao().getAll()
    return f.map { x ->
        val d = by[x.day].orEmpty(); val w = words[x.day.toString()]
        DayLook(
            x.day, x.sleep, x.sleepQ, x.moodName, x.energy, x.spent.toDouble(), ev.count { it.kind !in setOf("pet", "care", "moon") && GameMath.isDueOn(it, x.day) }, d.any { it.kind == DeedKind.ACHE }, x.meds, x.medsPlan,
            d.groupingBy { it.kind.name }.eachCount(), d.groupBy { it.kind.name }.mapValues { e -> e.value.sumOf { it.num } }, w?.num?.toInt() ?: 0, w?.num2?.toInt() ?: 0,
        )
    } to deeds
}

/** 重新看一次。十五秒內不重算。 */
suspend fun LifaRepository.think(force: Boolean = false): Now1 {
    val t = System.currentTimeMillis(); if (!force && t - Brain.at < 15_000) return Brain.now.value
    Brain.at = t
    val set = museSet(); val energy = prefs.current().energy
    val out = withContext(Dispatchers.Default) {
        val (l, deeds) = looks(); val today = TimeUtil.today()
        val heed = if (set.on && Side1.MIND !in set.off) Insight.heed(l, today) else null
        val w = l.filter { it.words >= 5 }.takeLast(7); val recall = if (w.size >= 3) 1 - w.sumOf { it.missed }.toDouble() / w.sumOf { it.words } else null
        val social = database.recordDao().getKind(Rec.SOCIALCOST).filter { it.state == "done" }.map { Triple(it.title, it.num.toInt(), it.num2.toInt()) }
        val finds = if (!set.on) emptyList() else (Insight.find(l, today, set.off) + app.everley.lifaos.data.content.Insight2.lag(l, today).filter { it.side !in set.off } + if (Side1.PEOPLE in set.off) emptyList() else Insight.social(social)).filter { it.id !in set.r.d("bad").split(',') }.sortedByDescending { it.weight }
        Now1(l, deeds, finds, heed, Insight.load(l.lastOrNull(), energy.name, heed != null), recall, set.on)
    }
    Brain.now.value = out
    return out
}

/** 每天的信和小紙條：照每個人關心的事寫。沒有合適的，才用他們平常的話。 */
internal suspend fun LifaRepository.museLetter(npc: MailNpcEntity, away: Int): Word1? {
    val set = museSet(); if (!set.on) return null
    val b = think(); val v = Muse.voiceOf(npc.id, npc.kind); val hide = set.hidden
    if (v == "her") return Muse.her(b.deeds.filter { it.kind !in hide }, TimeUtil.today(), b.load, set.said, random)
    return Muse.letter(v, b.deeds, TimeUtil.today(), b.load, away, set.said, random)
}

/** 霖蘅想到的一句。[pub] 是公開的地方。 */
suspend fun LifaRepository.herThought(pub: Boolean = false): Word1? {
    val set = museSet(); if (!set.on) return null
    val b = think(); return Muse.her(b.deeds, TimeUtil.today(), b.load, set.said, random, DeedKind.entries.toSet() - set.hidden, pub)
}

// ───────────────────────────── 首頁的小紙條 ─────────────────────────────

/** 今天值得提起的幾件事，最要緊的在前面。每一張都說得出為什麼。 */
suspend fun LifaRepository.homeWords(): List<Word1> {
    val set = museSet(); if (!set.on) return emptyList()
    val b = think(); val db = database; val today = TimeUtil.today(); val recs = db.recordDao().getLight(); val out = ArrayList<Word1>()
    fun left(s: String) = runCatching { ChronoUnit.DAYS.between(today, LocalDate.parse(s.take(10))) }.getOrNull()
    b.heed?.let { out += Word1("heed_${today.toEpochDay() / 7}", "heed", "想跟你說一件事", it, "insight", 9.0, "heart", it) }
    db.bountyDao().getAll().filter { it.sealedAt.isBlank() && it.due.isNotBlank() }.forEach { x -> left(x.due)?.let { n -> if (n in 0..3) out += Word1("due_${x.id}_$n", "due", "「${x.title}」${if (n == 0L) "今天" else if (n == 1L) "明天" else "還有 $n 天"}交", "接案裡的截稿日是 ${x.due.take(10)}", "bounty", 6.0 - n, "desk", if (b.load == 0) "今天先回一句「會準時給」就好" else "先做一小段，剩下的比較不重") } }
    val last = b.looks.lastOrNull { it.sleep != null }
    if (last != null && last.day == today && (last.sleep ?: 9.0) < 5.5) out += Word1("tired_$today", "sleep", "昨晚只睡了 %.1f 小時".format(last.sleep), "你今天記的睡眠", "today", 4.0, "sleep", "今天的分量已經自動變少了，照著做就好")
    // 你說過想做的事
    recs.filter { it.kind == Rec.GOAL && it.state != "done" && it.d("step").isNotBlank() }.take(3).forEach { g -> if (b.load > 0) out += Word1("goal_${g.id}", "goal", "你說過想要「${g.title}」", "大目標裡寫的下一小步", "goals", 1.6, "target", "現在的一小步：${g.d("step")}") }
    recs.filter { it.kind == Rec.FRIEND && it.d("bday").length >= 5 }.forEach { f -> val k = f.d("bday").takeLast(5); for (n in 0L..3L) if (today.plusDays(n).toString().endsWith(k)) out += Word1("bd_${f.id}_${today.year}", "people", "${f.title}${if (n == 0L) "今天" else if (n == 1L) "明天" else " $n 天後"}生日", "朋友小卡上的生日", "people/friends", 5.0, "gift", if (n == 0L) "傳一句生日快樂就很好" else "要準備什麼可以先想，不準備也行") }
    // 正在讀、停在一半的書
    val reading = db.bookDao().getAll().filter { it.status == "reading" }; val readLog = recs.filter { it.kind == Rec.READ }
    reading.firstOrNull { k -> val l = readLog.filter { it.refId == k.id }.maxByOrNull { it.at }; l != null && TimeUtil.dateOf(l.at)?.let { ChronoUnit.DAYS.between(it, today) in 3..20 } == true }?.let { k -> val pg = recs.firstOrNull { it.id == "bx_${k.id}" }?.d("page").orEmpty(); out += Word1("book_${k.id}", "book", "《${k.title}》還夾著書籤", "你幾天前讀過這本", "books/${k.id}", 1.4, "book", if (pg.isBlank()) "想回去的時候，它會打開在同一頁" else "停在第 $pg 頁") }
    // 幾週前的牌：後來呢
    recs.filter { it.kind == "tarot_read" && it.d("later").isBlank() }.firstOrNull { TimeUtil.dateOf(it.at)?.let { d -> ChronoUnit.DAYS.between(d, today) in 14..28 } == true }?.let { x -> out += Word1("later_${x.id}", "tarot", "那次抽牌，後來呢？", "${x.at.take(10)} 的牌陣還沒寫後來", "tarot/log", 1.2, "cards", x.title.ifBlank { x.body.take(24) }) }
    b.finds.firstOrNull { it.weight >= 2.4 }?.let { f -> out += Word1("find_${f.id}", "insight", f.text, "洞察從最近的紀錄看出來的", "insight", 1.5, f.side.icon, f.tip) }
    val said = set.said
    return out.filter { it.topic !in said.mute && (it.weight >= 4 || said.ok(it, today, 5)) }.sortedByDescending { it.weight }
}

/** 今天最適合做的一件事，附理由。 */
class Pick1(val quest: QuestEntity, val why: String, val small: String)
suspend fun LifaRepository.bestQuest(skip: Set<String> = emptySet()): Pick1? {
    val b = think(); val hour = java.time.LocalTime.now().hour; val today = TimeUtil.today(); val skills = database.lifeSkillDao().getAll()
    val open = database.questDao().getAll().filter { it.status == QuestStatus.OPEN && it.id !in skip && it.tier !in setOf(QuestTier.YEARLY, QuestTier.SEASONAL) }
    if (open.isEmpty()) return null
    val recent = b.deeds.filter { ChronoUnit.DAYS.between(it.day, today) <= 2 }.map { it.title }.toSet()
    val calm = b.finds.filter { it.id.startsWith("calm_") }.map { it.id.removePrefix("calm_") }.toSet()
    fun kind(q: QuestEntity) = Links.questTags(q, skills).mapNotNull { t -> when (t) { "art" -> "ART"; "english", "study" -> "WORD"; "tarot" -> "TAROT"; "pets" -> "PET"; "home" -> "HOME"; "care", "body" -> "CARE"; "shift", "manifest" -> "MAGIC"; "social" -> "PEOPLE"; else -> null } }
    var why = ""
    val best = open.maxByOrNull { q ->
        var s = 0.0
        s += when (b.load) { 0 -> if (q.tier == QuestTier.LOW) 5.0 else if (q.durationMin <= 5) 3.0 else -q.durationMin / 10.0; 1 -> if (q.durationMin in 5..30) 2.0 else 0.0; else -> if (q.durationMin in 15..60) 2.0 else 1.0 }
        if (q.progress > 0) s += 1.5
        if (kind(q).any { it in calm }) s += 2.0
        if (q.title in recent) s -= 1.5
        if (hour >= 21 && q.durationMin > 20) s -= 2.0
        s - q.sortOrder * 0.002
    } ?: return null
    why = when {
        kind(best).any { it in calm } -> "做這類事的日子，你的心情比較常是平穩"
        best.progress > 0 -> "已經做到一半了（${best.progress}/${best.target}）"
        b.load == 0 -> "今天電量不多，這件最短"
        hour >= 21 -> "晚了，挑一件短的"
        else -> "大約 ${best.durationMin} 分鐘，剛好放得進現在"
    }
    val step = best.subtasks.firstOrNull { !it.done }?.text; val small = if (b.load >= 2) app.everley.lifaos.data.content.Fit.big(best.title, best.durationMin) else app.everley.lifaos.data.content.Fit.small(best.title, best.durationMin, step)
    return Pick1(best, why, small)
}
