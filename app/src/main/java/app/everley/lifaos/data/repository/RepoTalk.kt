// File: app/src/main/java/app/everley/lifaos/data/repository/RepoTalk.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.content.Campus
import app.everley.lifaos.data.content.DeedKind
import app.everley.lifaos.data.content.HerTalk
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.SocialMessageEntity
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.util.Said
import app.everley.lifaos.util.SaidKind
import app.everley.lifaos.util.SayMore
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.random.Random

/** 記憶本：她記得的事。每一條你都看得到，能改、能刪；健康和家裡的事，你點頭才記。 */
object HerMem {
    const val KIND = "hermem"   // title 重點、body 你原本說的、tag 種類、state：空白 記著｜ask 等你點頭｜told 問過了
    const val ACT = "heract"    // 對話裡的一張動作卡（body 你原本說的，state ask/done/no）
    val TYPES = listOf("plan" to ("打算" to "target"), "like" to ("喜歡" to "heart"), "dislike" to ("不喜歡" to "x"), "date" to ("約定" to "calendar"), "note" to ("記著" to "memo"))
    fun of(l: List<RecordEntity>) = l.filter { it.state != "ask" }.sortedByDescending { it.at }
}

private fun RecordEntity.mem() = HerTalk.Mem(id, tag, title, body.ifBlank { title }, TimeUtil.dateOf(at) ?: TimeUtil.today(), runCatching { LocalDate.parse(until) }.getOrNull())

/** 今天真的發生的事，照主題排好。她只知道 App 裡有的，其他的會問你。 */
suspend fun LifaRepository.talkFacts(d: LocalDate = TimeUtil.today()): Map<String, Map<String, String>> {
    val dao = db.recordDao(); val out = HashMap<String, HashMap<String, String>>(); fun put(topic: String, k: String, v: String = "") { out.getOrPut(topic) { HashMap() }[k] = v }
    val day = dayBook(d, d)
    fun n(k: DeedKind) = day.filter { it.kind == k }
    val sum = ArrayList<String>()
    val att = dao.getKind(Ac.ATTEND).count { it.state == "done" && it.id.startsWith("aca_$d") }; val less = dao.getKind(Ac.LESSON).count { it.state == "done" && TimeUtil.dateOf(it.at) == d }; val cl = maxOf(att, less)
    if (cl > 0) { put("class", "know_class", cn(cl)); put("exam", "know_class", cn(cl)); sum += "上了${cn(cl)}" }
    val min = (dao.getById("std_$d")?.num ?: 0.0) + dao.getKind("worklog").filter { TimeUtil.dateOf(it.at) == d }.sumOf { it.num }.let { if ((dao.getById("std_$d")?.num ?: 0.0) > 0) 0.0 else it }
    if (min >= 30) { val h = if (min >= 60) "%.1f".format(min / 60).removeSuffix(".0") + " 小時" else "${min.toInt()} 分鐘"; put("work", "know_work", h); sum += "工作了 $h" }
    val ds = dao.getKind(Rec.DESIGN); ds.filter { it.state == "賣出" && TimeUtil.dateOf(it.d("soldAt")) == d }.let { l -> if (l.isNotEmpty()) { val v = l.joinToString("、") { it.title.ifBlank { "那一隻" } }; put("sold", "know_sold", v); put("good", "know_sold", v); sum += "幫「$v」找到家" } }
    dao.getKind(St.LAUNCH).firstOrNull { it.state != "over" && St.iso(it.until)?.toLocalDate() == d }?.let { put("launch", "know_sale", it.title) }
    n(DeedKind.ART).firstOrNull()?.let { put("draw", "know_art", it.title.take(14)); sum += "畫了東西" }
    val ch = dao.getKind(Rec.PETREC).mineChores(); val left = ch.count { it.d("day") != TimeUtil.nightDay().toString() }; if (ch.isNotEmpty()) { if (left == 0) { put("rabbit", "know_rabbit"); sum += "把兔子照顧好" } else if (LocalDateTime.now().hour >= 18) put("rabbit", "know_rabbit_left", "$left") }
    if (n(DeedKind.OUT).isNotEmpty()) { put("out", "know_out"); sum += "出了門" }; if (n(DeedKind.WORD).isNotEmpty()) { put("english", "know_word"); sum += "翻了單字" }; if (n(DeedKind.READ).isNotEmpty()) { put("book", "know_book"); sum += "讀了書" }
    dao.getKind(MEAL).filter { TimeUtil.dateOf(it.at) == d }.maxByOrNull { it.at }?.let { put("food", "know_meal", it.title.take(12)) }
    (0L..30L).firstOrNull { i -> Campus.around(d.plusDays(i)).any { it.kind == "exam" && it.from == d.plusDays(i) } }?.takeIf { it > 0 && Ac.joined(Ac.me(dao.getKind(Ac.ME))) }?.let { put("exam", "know_exam", "$it") }
    // 這三天要交的作業、今天和她一起的活動、社團、她的生日
    homework(d).filter { it.task != null && !it.done && (it.left(d) ?: 99) in 0L..3L }.let { l -> l.firstOrNull()?.let { h -> listOf("class", "exam", "work").forEach { k -> if (out[k]?.keys?.any { it.startsWith("know_exam") } != true || k != "exam") put(k, "know_hw", h.zh.substringBefore('：')) } } }
    db.recordDao().getById("alm_$d")?.takeIf { it.state == "done" }?.let { r -> sum += "一起做了${app.everley.lifaos.data.content.Almanac.of("$d")?.zh ?: "年曆的事"}" }; Alm.apply(dao.getById(Alm.SET)); app.everley.lifaos.data.content.Almanac.all.firstOrNull { it.on(d) }?.let { put("day", "know_alm", it.zh); put("good", "know_alm", it.zh) }
    n(DeedKind.CLASS).firstOrNull { it.title.startsWith("社團") }?.let { put("class", "know_club", it.title.removePrefix("社團：")); sum += "去了社團" }
    if ("%02d-%02d".format(d.monthValue, d.dayOfMonth) == app.everley.lifaos.data.content.Almanac.her) listOf("day", "good", "birthday", "love").forEach { put(it, "know_hers") }
    Brain.now.value.looks.lastOrNull { it.day == d || it.day == d.minusDays(1) }?.sleep?.let { s -> if (s < 5.5) listOf("tired", "morning", "high").forEach { put(it, "know_sleep_less") } else if (s >= 7.5) put("morning", "know_sleep_ok") }
    if (sum.isNotEmpty()) put("day", "x", sum.joinToString("、"))
    return out
}

private fun cn(n: Int) = (if (n in 1..10) listOf("一", "兩", "三", "四", "五", "六", "七", "八", "九", "十")[n - 1] else "$n") + "節課"

class TalkOut(val reply: HerTalk.Reply, /** 接在她的話後面的卡片：postId 的值 */ val cards: List<String>)

/** 看著整段對話想好要說什麼，順便記下值得記的、準備好能幫忙做的。 */
suspend fun LifaRepository.talk(msg: SocialMessageEntity, all: List<SocialMessageEntity>, m: HerMeta, r: Random): TalkOut {
    val dao = db.recordDao(); HerClock.school = Ac.joined(Ac.me(dao.getKind(Ac.ME))); val now = LocalDateTime.now(); val t0 = TimeUtil.parse(msg.at)?.toEpochMilli() ?: System.currentTimeMillis()
    val past = all.filter { it.id != msg.id && it.text.isNotBlank() && it.at < msg.at }.takeLast(400).map { HerTalk.Line(it.author == TeaWho.ME, it.text, (t0 - (TimeUtil.parse(it.at)?.toEpochMilli() ?: t0)) / 60_000) }
    val mems = dao.getKind(HerMem.KIND); val ago = TimeUtil.parse(m.r.d("tpAt"))?.let { (t0 - it.toEpochMilli()) / 60_000 } ?: 99_999
    val w = HerTalk.World(past, HerMem.of(mems).map { it.mem() }, talkFacts(), m.r.d("tp"), m.r.d("tpWord"), ago, m.never.toSet(), all.filter { it.author == TeaWho.HER && it.text.isNotBlank() }.takeLast(140).map { it.text }, now.toLocalDate(), now.hour)
    val a = HerTalk.reply(msg.text, w, r); val iso = TimeUtil.nowIso(); val cards = ArrayList<String>(); val extra = ArrayList<String>()
    if (a.kind !in setOf("clarify", "recall", "recall_miss", "memlist", "dayfull", "dayempty", "script") && !a.kind.startsWith("ans_")) herSet("tp" to a.kind, "tpWord" to a.word, "tpAt" to iso)
    if (a.kind == "vet" || a.kind == "memlist" || a.kind == "alcohol" || Regex("打開|帶我去|去哪裡(?:記|看)|怎麼記").containsMatchIn(msg.text) && a.route.isNotBlank()) cards += "go:${a.route}|${a.label}"
    // 有時間、有金額、要買的：她問一聲，你點頭才放進去
    if (a.kind != "vet") doable(msg.text)?.let { (k, l) -> val id = TimeUtil.newId("ha"); dao.upsert(RecordEntity(id, HerMem.ACT, l.joinToString("、") { it.title }, msg.text, state = "ask", tag = k, at = iso, updatedAt = iso)); cards += "do:$id"; HerTalk.book["act_$k"]?.say?.randomOrNull(r)?.let { extra += it } }
    HerTalk.notes(msg.text)?.takeIf { n -> mems.none { it.title == n.title } }?.let { n -> val id = TimeUtil.newId("hm")
        dao.upsert(RecordEntity(id, HerMem.KIND, n.title, msg.text, tag = if (Regex("明天|後天|下週|下禮拜|週末").containsMatchIn(msg.text)) "date" else n.type, state = if (n.tender) "ask" else "", at = iso, until = whenOf(msg.text, now.toLocalDate())?.toString().orEmpty(), updatedAt = iso)); if (n.tender && cards.isEmpty()) cards += "mem:$id" }
    return TalkOut(if (extra.isEmpty()) a else HerTalk.Reply((a.lines.take(1).takeIf { a.sure && !a.kind.startsWith("new") && a.kind != "work" }.orEmpty() + extra), a.kind, a.word, a.route, a.label, true), cards)
}
private fun whenOf(t: String, d: LocalDate): LocalDate? = when { "明天" in t -> d.plusDays(1); "後天" in t -> d.plusDays(2); "週末" in t -> d.plusDays(((6 - d.dayOfWeek.value).coerceAtLeast(0)).toLong()); "下週" in t || "下禮拜" in t -> d.plusDays(7); else -> null }

/** 這句話裡有沒有她能幫忙放好的事 */
private suspend fun LifaRepository.doable(t: String): Pair<String, List<Said>>? {
    if (t.length > 50 || Regex("[？?]$|嗎|昨天|上次|以前|如果").containsMatchIn(t)) return null
    val l = runCatching { SayMore.many(t, sayWorld()) }.getOrDefault(emptyList()).ifEmpty { return null }; val s = l[0]
    return when {
        l.all { it.kind == SaidKind.SPEND || it.kind == SaidKind.EARN } && l.all { it.amount > 0 } -> "money" to l
        s.kind == SaidKind.BUY && Regex("^(?:要|記得|得|去)?(?:買|補)|用完|沒了").containsMatchIn(t) && "想買" !in t -> "buy" to l
        s.kind in setOf(SaidKind.EVENT, SaidKind.VISIT, SaidKind.REMIND, SaidKind.MED) && (s.time != null || s.date != null) -> "event" to l
        s.kind == SaidKind.TODO && (s.date != null || Regex("^(?:我)?(?:記得|等一下要|待會要|今天要|晚上要)").containsMatchIn(t)) -> "todo" to l
        else -> null
    }
}
/** 群聊裡的一句：國王有自己的本子，霖蘅用平常那一套 */
suspend fun LifaRepository.roomLine(who: String, t: String, seen: Set<String>, r: Random): String? = if (who == TeaWho.MOREL) app.everley.lifaos.data.content.Rooms.kingSays(t, seen, r) else {
    val m = herMeta(); HerTalk.reply(t, HerTalk.World(emptyList(), emptyList(), emptyMap(), "", "", 99_999, m.never.toSet(), seen.toList(), TimeUtil.today(), LocalDateTime.now().hour), r).lines.firstOrNull() }
suspend fun LifaRepository.actDo(id: String, yes: Boolean): String = db.withTransaction {
    val dao = db.recordDao(); val r = dao.getById(id)?.takeIf { it.state == "ask" } ?: return@withTransaction ""
    if (yes) applyMany(SayMore.many(r.body, sayWorld())); dao.upsert(r.copy(state = if (yes) "done" else "no", updatedAt = TimeUtil.nowIso()))
    if (yes) HerTalk.book["act_ok"]?.say?.randomOrNull(random).orEmpty() else ""
}
suspend fun LifaRepository.memKeep(id: String, yes: Boolean): String { val dao = db.recordDao(); val r = dao.getById(id) ?: return ""; if (yes) dao.upsert(r.copy(state = "", updatedAt = TimeUtil.nowIso())) else dao.delete(r); return if (yes) HerTalk.book["mem_ok"]?.say?.randomOrNull(random).orEmpty() else "" }

/** 過了幾天，她會提起你說過的事。一件只提一次，兩天最多一次。 */
internal suspend fun LifaRepository.memTalk(t: LocalDateTime, never: List<String>): String? {
    val dao = db.recordDao(); val l = HerMem.of(dao.getKind(HerMem.KIND)); if (l.any { TimeUtil.dateOf(it.d("toldAt"))?.let { d -> ChronoUnit.DAYS.between(d, t.toLocalDate()) < 2 } == true }) return null
    val d = t.toLocalDate(); fun age(r: RecordEntity) = TimeUtil.dateOf(r.at)?.let { ChronoUnit.DAYS.between(it, d) } ?: 0
    val due = l.firstOrNull { it.state.isBlank() && it.until.isNotBlank() && runCatching { LocalDate.parse(it.until) }.getOrNull()?.let { u -> ChronoUnit.DAYS.between(u, d) in 1..3 } == true }
    val r = due ?: l.filter { it.state.isBlank() && it.until.isBlank() && it.tag in setOf("plan", "like") && age(it) in 3..40 }.randomOrNull(random) ?: return null
    val pool = HerTalk.book[if (due != null) "mem_date" else if (r.tag == "like") "mem_like" else "mem_plan"]?.say.orEmpty(); val s = pool.randomOrNull(random)?.replace("{x}", r.title) ?: return null; if (s in never) return null
    dao.upsert(r.with("toldAt" to TimeUtil.nowIso()).copy(state = "told", updatedAt = TimeUtil.nowIso())); return s
}

/** 從通知回的話：先存你說的，她的回覆排在一會兒之後 */
suspend fun LifaRepository.herAnswerLater(t: String): app.everley.lifaos.data.content.HerMind.Answer {
    val dao = db.socialMessageDao(); val now = TimeUtil.nowIso(); val m = SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.ME, t, at = now, updatedAt = now, asId = who().tea.id); dao.getAll().filter { !it.seen && (TimeUtil.parse(it.at)?.toEpochMilli() ?: 0) <= System.currentTimeMillis() }.forEach { dao.upsert(it.copy(seen = true)) }; dao.upsert(m)
    val a = herAnswer(m); val quick = a.kind == "crisis"; val n = HerClock.at(LocalDateTime.now(), db.recordDao().getKind(HerRec.DATE))
    val base = if (quick) LocalDateTime.now().plusSeconds(1) else if (n.busy == 2 || n.asleep) n.until.plusMinutes(3) else LocalDateTime.now().plusSeconds(50L + random.nextInt(90))
    fun iso(i: Int) = base.plusSeconds(i * 5L).atZone(TimeUtil.zone).toOffsetDateTime().toString()
    a.lines.forEachIndexed { i, s -> dao.upsert(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, s, source = if (quick) "care" else "late", seen = false, at = iso(i), updatedAt = now)) }
    a.cards.forEachIndexed { i, k -> dao.upsert(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, "", postId = k, source = "late", seen = false, at = iso(a.lines.size + i), updatedAt = now)) }
    return a
}
