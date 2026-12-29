// File: app/src/main/java/app/everley/lifaos/data/repository/RepoSocial.kt
package app.everley.lifaos.data.repository

import android.content.Context
import app.everley.lifaos.data.content.Adopt
import app.everley.lifaos.data.content.Campus
import app.everley.lifaos.data.local.entity.BountyEntity
import app.everley.lifaos.data.local.entity.BountyStage
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.net.Meta
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

/** 待回的留言（kind meta_reply）：title 誰、body 說了什麼、refId 那邊的 id、tag 平台、state 空白待回、done 回了、skip 不用回；data：post */
const val REPLY = "meta_reply"

/** 抓一次：最近二十五則的數字填回「貼文數據」，新的留言收成待回清單。@return 一句話的結果 */
suspend fun LifaRepository.socialSync(c: Context): String {
    val dao = db.recordDao(); var n = 0; var r = 0; var bad = ""; val now = TimeUtil.nowIso(); val cut = LocalDate.now().minusDays(45)
    Meta.Place.entries.filter { Meta.ready(c, it) }.forEach { w ->
        val got = Meta.posts(c, w); if (got.v == null) { bad = "${w.zh}：${got.why}"; return@forEach }; val all = dao.getKind(St.POST)
        got.v.filter { (TimeUtil.dateOf(it.at) ?: cut) >= cut }.forEachIndexed { i, x ->
            val old=all.firstOrNull{it.tag==w.zh&&it.d("mid")==x.id}?:all.firstOrNull{it.tag==w.zh&&x.link.isNotBlank()&&it.d("link")==x.link}
            val m = Meta.numbers(c, w, x.id).v; val base = old ?: RecordEntity("mt_${w.key}_${x.id}", St.POST, x.text.lineSequence().firstOrNull().orEmpty().take(40).ifBlank { "圖片貼文" }, tag = w.zh, at = x.at, updatedAt = now)
            val reach=m?.let{if(w==Meta.Place.THREADS)it["views"]else it["reach"]}
            var row=base.copy(at=x.at.ifBlank{base.at},num=reach?.toDouble()?:base.num,updatedAt=now).with("mid" to x.id,"link" to x.link,"auto" to "1")
            if(reach!=null)row=row.with("reachKnown" to "1","reachType" to if(w==Meta.Place.THREADS)"views" else "reach")
            m?.get("likes")?.let{row=row.with("likes" to "$it")};(m?.get("replies")?:m?.get("comments"))?.let{row=row.with("back" to "$it")}
            if(m?.containsKey("shares")==true||m?.containsKey("reposts")==true)row=row.with("share" to "${(m?.get("shares")?:0)+(m?.get("reposts")?:0)}")
            m?.get("saved")?.let{row=row.with("saved" to "$it")};dao.upsert(row);n++
            if (i < 12) Meta.replies(c, w, x.id).v.orEmpty().forEach { y -> val id = "mr_${w.key}_${y.id}"; if (dao.getById(id) == null) { r++; dao.upsert(RecordEntity(id, REPLY, y.who, y.text, refId = y.id, tag = w.key, at = y.at, updatedAt = now).with("post" to base.id)) } }
        }
    }
    return if (n == 0) bad.ifBlank { "還沒有連任何平台" } else "更新 $n 則" + (if (r > 0) "，$r 則新的留言" else "") + (if (bad.isNotBlank()) "。$bad" else "")
}

/** 把一則留言變成案子：那則貼文多一個詢問，之後成交的錢也算得回來 */
suspend fun LifaRepository.replyToCase(id: String) {
    val dao = db.recordDao(); val r = dao.getById(id) ?: return; val now = TimeUtil.nowIso(); val b = TimeUtil.newId("bt"); val place = Meta.Place.entries.firstOrNull { it.key == r.tag }?.zh ?: r.tag
    db.bountyDao().upsert(BountyEntity(b, r.body.lineSequence().first().take(24), r.title, platform = place, note = r.body, updatedAt = now)); dao.upsert(RecordEntity("cx_$b", Rec.COMMX, title = r.title, at = now, updatedAt = now).with("post" to r.d("post")))
    dao.getById(r.d("post"))?.let { dao.upsert(it.copy(num2 = it.num2 + 1, updatedAt = now)) }; dao.upsert(r.copy(state = "done", updatedAt = now).with("case" to b))
}

/** 什麼有效：按類型、時段、平台，平均觸及、詢問，和接到的錢 */
class Works(val name: String, val n: Int, val reach: Double, val asks: Double, val money: Double)
suspend fun LifaRepository.whatWorks(by: String): List<Works> = db.recordDao().let { d -> whatWorks(by, d.getKind(St.POST), db.bountyDao().getAll(), d.getKind(Rec.COMMX)) }
fun whatWorks(by: String, all: List<RecordEntity>, bounties: List<BountyEntity>, extra: List<RecordEntity>): List<Works> {
    val posts=all.filter{app.everley.lifaos.data.content.SocialEvidence.actualRecorded(it)||it.num2>0}; val jobs = bounties.associateBy { it.id }; val paid = extra.filter { it.d("post").isNotBlank() }.groupBy({ it.d("post") }, { x -> jobs[x.id.removePrefix("cx_")]?.takeIf { it.stage == BountyStage.PAID || it.stage == BountyStage.DELIVERED }?.priceTwd ?: 0L }).mapValues { it.value.sum() }
    return posts.groupBy { p -> when (by) { "place" -> p.tag; "hour" -> when (TimeUtil.parse(p.at)?.atZone(TimeUtil.zone)?.hour ?: 12) { in 5..10 -> "早上"; in 11..13 -> "中午"; in 14..17 -> "下午"; in 18..21 -> "晚上"; else -> "深夜" }; else -> p.d("kind").ifBlank { "沒分類" } } }.map { (k, l) -> Works(k, l.size, l.mapNotNull { app.everley.lifaos.data.content.SocialEvidence.actualReach(it) }.average(), l.map { it.num2 }.average(), l.sumOf { paid[it.id] ?: 0L }.toDouble()) }.sortedWith(compareByDescending<Works> { it.money }.thenByDescending { it.asks }.thenByDescending { if(it.reach.isFinite())it.reach else -1.0 })
}

/** 交接包：給 Muse 或任何助理看的一頁。只有這幾種，日記、身體、心情、安全屋和茶話沒有選項。 */
enum class Pack(val zh: String, val icon: String) { CASE("手上的案件", "seal"), LAUNCH("發售", "flag"), POSTS("要發的貼文", "feather"), CLASSES("課表和考試", "school"), READ("讀書進度", "book") }
suspend fun LifaRepository.handoff(on: Set<Pack>, names: Boolean, d: LocalDate = TimeUtil.today()): String {
    val dao = db.recordDao(); val out = ArrayList<String>(); fun day(x: LocalDate) = "${x.monthValue}/${x.dayOfMonth}（${"一二三四五六日"[x.dayOfWeek.value - 1]}）"
    out += "這是我這週的工作和學習安排（${day(d)} 起七天）。請幫我：排出每天最重要的一件、找出撞在一起的、列出可以先往後的。寄信、付款、改行程之前都先問我。回覆請用「- 日期 事情」一行一件。"
    if (Pack.CASE in on) Cases.of(db.bountyDao().getAll(), dao.getKind(Rec.DESIGN), dao.getKind(Rec.COMMX), dao.getKind(St.LAUNCH)).filter { it.lane != Lane.BACK && it.lane != Lane.SHELF }.takeIf { it.isNotEmpty() }?.let { l -> out += "\n【案件】\n" + l.joinToString("\n") { c -> "- ${c.lane.zh}：${if (names) c.title else if (c.job) "委託" else "設計"}" + (if (names && c.who.isNotBlank()) "（${c.who}）" else "") + "，下一步：${c.next}" + (c.due?.let { "，${day(it)}前" } ?: "") } }
    if (Pack.LAUNCH in on) dao.getKind(St.LAUNCH).filter { it.state != "over" }.mapNotNull { l -> val a = St.iso(l.at) ?: return@mapNotNull null; val b = St.iso(l.until) ?: return@mapNotNull null; St.steps(a, b).filter { it.at.toLocalDate() in d..d.plusDays(7) }.takeIf { it.isNotEmpty() }?.joinToString("\n") { "- ${day(it.at.toLocalDate())} %02d:%02d ${it.zh}：${l.title}".format(it.at.hour, it.at.minute) } }.takeIf { it.isNotEmpty() }?.let { out += "\n【發售】\n" + it.joinToString("\n") }
    if (Pack.POSTS in on) dao.getKind(PLANPOST).filter { it.state != "done" && TimeUtil.dateOf(it.at)?.let { x -> x in d..d.plusDays(7) } == true }.sortedBy { it.at }.takeIf { it.isNotEmpty() }?.let { l -> out += "\n【貼文】\n" + l.joinToString("\n") { "- ${day(TimeUtil.dateOf(it.at)!!)} ${it.title}（${it.tag.replace(",", "、")}）" } }
    if (Pack.CLASSES in on) { val l = (0L..7L).mapNotNull { i -> val x = d.plusDays(i); campusPeriods(x).takeIf { it.isNotEmpty() }?.let { p -> "- ${day(x)} %02d:%02d–%02d:%02d ".format(p.first().from / 60, p.first().from % 60, p.last().to / 60, p.last().to % 60) + p.joinToString("、") { it.zh } } }; val ev = Campus.next(d, 2).filter { it.kind == "exam" }.map { "- ${day(it.from)} ${it.zh}" }; if ((l + ev).isNotEmpty()) out += "\n【課】\n" + (l + ev).joinToString("\n") }
    if (Pack.READ in on) db.bookDao().getAll().filter { it.status == "reading" }.takeIf { it.isNotEmpty() }?.let { l -> out += "\n【正在讀】\n" + l.joinToString("\n") { "- ${it.title}" } }
    return out.joinToString("\n")
}
/** 貼回來的回覆，拆成一行一件：日期認得出來就放那一天，不然放今天 */
class Back(val title: String, val day: LocalDate)
fun handback(raw: String, d: LocalDate = TimeUtil.today()): List<Back> = raw.lines().map { it.trim() }.filter { Regex("^([-*•・□]|\\d+[.、)]) ?").containsMatchIn(it) }.mapNotNull { l ->
    var t = l.replace(Regex("^([-*•・□]|\\d+[.、)]) ?"), "").replace("**", "").trim(); var day = d
    Regex("^(\\d{1,2})/(\\d{1,2})(?:[（(][一二三四五六日][)）])?[ ：:]*").find(t)?.let { m -> runCatching { LocalDate.of(d.year, m.groupValues[1].toInt(), m.groupValues[2].toInt()).let { if (it < d.minusDays(60)) it.plusYears(1) else it } }.getOrNull()?.let { day = it; t = t.removePrefix(m.value) } } ?: Regex("^(今天|明天|後天|週([一二三四五六日]))[ ：:，]*").find(t)?.let { m -> day = when (m.groupValues[1]) { "今天" -> d; "明天" -> d.plusDays(1); "後天" -> d.plusDays(2); else -> { val w = "一二三四五六日".indexOf(m.groupValues[2]) + 1; d.plusDays(((w - d.dayOfWeek.value + 7) % 7).toLong()) } }; t = t.removePrefix(m.value) }
    if (t.length < 2) null else Back(t.take(60), if (day < d) d else day)
}.take(30)

/** 日曆橋要放進去的：未來三週。[names] 關著就只寫「交件」「開標」，不寫是誰的 */
suspend fun LifaRepository.bridgeItems(on: Set<String>, names: Boolean, d: LocalDate = TimeUtil.today()): List<app.everley.lifaos.util.PhoneCal.Item> {
    val dao = db.recordDao(); val out = ArrayList<app.everley.lifaos.util.PhoneCal.Item>(); fun add(k: String, t: String, a: java.time.LocalDateTime, min: Long) { if (a.toLocalDate() in d..d.plusDays(21)) out += app.everley.lifaos.util.PhoneCal.Item(k, t, a, a.plusMinutes(min)) }
    if ("sale" in on) dao.getKind(St.LAUNCH).filter { it.state != "over" }.forEach { l -> St.iso(l.at)?.let { add("${l.id}-a", if (names) "開標：${l.title}" else "開標", it, 30) }; St.iso(l.until)?.let { add("${l.id}-b", if (names) "結標：${l.title}" else "結標", it, 30) } }
    if ("case" in on) db.bountyDao().getAll().filter { it.real && it.sealedAt.isBlank() && it.due.isNotBlank() }.forEach { b -> runCatching { LocalDate.parse(b.due.take(10)) }.getOrNull()?.let { add("due-${b.id}", if (names) "交件：${b.title}" else "交件", it.atTime(17, 0), 30) } }
    if ("class" in on) (0L..14L).forEach { i -> val x = d.plusDays(i); campusPeriods(x).forEach { p -> add("c-$x-${p.slot}", "上課：${p.zh}", x.atTime(p.from / 60, p.from % 60), (p.to - p.from).toLong()) } }
    if ("post" in on) dao.getKind(PLANPOST).filter { it.state != "done" }.forEach { r -> TimeUtil.parse(r.at)?.atZone(TimeUtil.zone)?.toLocalDateTime()?.let { add(r.id, "發文：${r.title}", it, 15) } }
    return out
}
