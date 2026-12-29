// File: app/src/main/java/app/everley/lifaos/data/repository/RepoCase.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.content.Adopt
import app.everley.lifaos.data.content.Posting
import app.everley.lifaos.data.content.Thirty
import app.everley.lifaos.data.local.entity.BountyEntity
import app.everley.lifaos.data.local.entity.BountyStage
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** 一個案子：委託和售設排在同一條線上。 */
class Case(val id: String, val job: Boolean, val title: String, val who: String, val sum: Double, val lane: Lane, val next: String, val act: String, val route: String, val due: LocalDate? = null, val pic: String = "", val since: LocalDate? = null) {
    /** 現在輪到誰 */
    val mine: Boolean get() = act.isNotBlank()
}
enum class Lane(val zh: String, val icon: String) { ASK("詢問", "chat"), QUOTE("報價", "scroll"), PAY1("訂金", "bells"), LINE("線稿", "edit"), COLOR("上色", "brush"), SHELF("在架上", "seal"), PAY2("收款", "wallet"), SEND("交件", "gift"), BACK("回訪", "heart") }

object Cases {
    private fun day(s: String): LocalDate? = TimeUtil.dateOf(s) ?: runCatching { LocalDate.parse(s.take(10)) }.getOrNull()
    /** 交件後第十天到第四十天，問一聲就好；問過或說不用就不再出現 */
    private fun visit(done: LocalDate?, d: LocalDate): Boolean = done != null && ChronoUnit.DAYS.between(done, d) in 10..40
    fun of(jobs: List<BountyEntity>, designs: List<RecordEntity>, extra: List<RecordEntity>, launches: List<RecordEntity>, d: LocalDate = TimeUtil.today()): List<Case> {
        val asked = extra.filter { it.d("back") == "1" }.map { it.id }.toSet()
        val a = jobs.filter { it.real }.mapNotNull { b ->
            val due = day(b.due); fun c(l: Lane, next: String, act: String) = Case(b.id, true, b.title, b.client, b.priceTwd.toDouble(), l, next, act, "bounty/${b.id}", due, since = day(b.updatedAt))
            if (b.sealedAt.isNotBlank()) return@mapNotNull if (visit(day(b.sealedAt), d) && "cx_${b.id}" !in asked) c(Lane.BACK, "問問用得順不順", "回訪") else null
            when (b.stage) {
                BountyStage.POSTED -> c(Lane.ASK, if (b.priceTwd > 0) "報價給對方" else "問清楚要什麼，再開價", "報價"); BountyStage.ACCEPTED -> c(Lane.QUOTE, "等對方點頭", "")
                BountyStage.DEPOSIT -> if (b.depositTwd > 0 && !b.depositPaid) c(Lane.PAY1, "等訂金 ${GameMath.formatNt(b.depositTwd)}", "收到訂金") else c(Lane.PAY1, "可以開始畫了", "開始畫")
                BountyStage.DRAWING -> c(Lane.LINE, "畫線稿", "線稿好了"); BountyStage.CONFIRM -> c(Lane.LINE, "等對方看線稿", ""); BountyStage.FINAL -> c(Lane.COLOR, "上色、完稿", "畫好了")
                BountyStage.PAID -> if (b.finalPaid || b.priceTwd <= b.depositTwd && b.depositPaid) c(Lane.SEND, "交檔案", "交件") else c(Lane.PAY2, "等尾款", "收到，交件"); else -> null
            }
        }
        val b = designs.mapNotNull { x ->
            fun c(l: Lane, next: String, act: String) = Case(x.id, false, Adopt.name(x).ifBlank { "還沒取名" }, x.d("buyer"), if (x.state == "賣出") Adopt.total(x) else x.num2, l, next, act, "atelier/sell:${x.id}", day(x.d("end")), x.images.firstOrNull().orEmpty(), day(x.updatedAt))
            when (Sell.step(x)) { Sell.WAIT -> return@mapNotNull c(Lane.PAY2, "傳匯款資訊", "打開"); Sell.CHECK -> return@mapNotNull c(Lane.PAY2, "看款項進來了沒", "打開"); Sell.PAID -> return@mapNotNull c(Lane.SEND, "背景圖檔和透明圖檔", "交件"); Sell.SENT -> return@mapNotNull if (visit(day(x.d("sentAt")), d) && x.d("back") != "1") c(Lane.BACK, "問問孩子過得好不好", "回訪") else null }
            when (x.state) { "草稿" -> c(Lane.LINE, "畫線稿", "線稿好了"); "上色" -> c(Lane.COLOR, "上色", "可以上架"); "上架", "保留" -> { val live = St.iso(x.d("end"))?.isAfter(LocalDateTime.now()) == true; c(Lane.SHELF, if (live) "競標中" else if (launches.any { it.refId == x.refId && x.refId.isNotBlank() && it.state != "over" }) "等開標" else if (x.state == "保留") "幫人留著" else "等人來", "") }; else -> null }
        }
        return (a + b).sortedWith(compareBy<Case> { it.lane.ordinal }.thenBy { if (it.mine) 0 else 1 }.thenBy { it.due ?: LocalDate.MAX })
    }
    fun hello(c: Case): String = if (c.job) "嗨${c.who}，上次的「${c.title}」用起來還順嗎？如果有哪裡想微調，或想到下一張，隨時跟我說就好。" else "嗨${c.who}，「${c.title}」到你家一陣子了，牠過得好嗎？如果有取新的名字或畫了牠，很想看看！圖鑑上的宿主紀錄我也可以幫你更新。"
}

/** 案件往前一步。會動到錢或要貼文字的那幾種，由畫面先問過。 */
suspend fun LifaRepository.caseNext(c: Case) {
    val dao = db.recordDao(); val now = TimeUtil.nowIso()
    if (c.job) { val b = db.bountyDao().getById(c.id) ?: return
        when (c.lane) { Lane.ASK -> { acceptBounty(c.id); setBountyStage(c.id, BountyStage.ACCEPTED) }; Lane.QUOTE -> setBountyStage(c.id, if (b.depositTwd > 0) BountyStage.DEPOSIT else BountyStage.DRAWING); Lane.PAY1 -> { if (b.depositTwd > 0 && !b.depositPaid) receiveDeposit(c.id); setBountyStage(c.id, BountyStage.DRAWING) }; Lane.LINE -> setBountyStage(c.id, if (b.stage == BountyStage.DRAWING) BountyStage.CONFIRM else BountyStage.FINAL); Lane.COLOR -> setBountyStage(c.id, BountyStage.PAID); else -> {} }
    } else { val d = dao.getById(c.id) ?: return; when (c.lane) { Lane.LINE -> dao.upsert(d.copy(state = "上色", updatedAt = now)); Lane.COLOR -> dao.upsert(d.copy(state = "上架", updatedAt = now).with("shelfAt" to now)); else -> {} } }
    if (c.lane == Lane.LINE || c.lane == Lane.COLOR) practiceSkill("sk_art", 10, "工作室：${c.title}", "step")
}
suspend fun LifaRepository.caseVisited(c: Case) { val dao = db.recordDao(); val now = TimeUtil.nowIso(); if (c.job) { val x = dao.getById("cx_${c.id}") ?: RecordEntity("cx_${c.id}", Rec.COMMX, title = c.title, at = now); dao.upsert(x.with("back" to "1").copy(updatedAt = now)) } else dao.getById(c.id)?.let { dao.upsert(it.with("back" to "1").copy(updatedAt = now)) } }

/** 經營：這個月到哪、照現在的成交率還要幾隻。 */
class Shop(val income: Double, val goal: Double, val coming: Double, val rate: Double, val price: Double, val hourly: Double, val shelf: Double, val listed: Int, val sold: Int, val hours: Double, val weeks: Double, val need: Int, val perWeek: Double, val based: Int, val save: Double, val kinds: List<Triple<String, Double, Int>>)
suspend fun LifaRepository.shop(d: LocalDate = TimeUtil.today()): Shop {
    val dao = db.recordDao(); val set = St.set(dao.getKind(St.SET)); val goal = St.n(set, "goal", 30_000.0); val save = St.n(set, "save", 3_000.0); val from = d.withDayOfMonth(1); val m = stSum(from, d); val ds = dao.getKind(Rec.DESIGN); val cut = d.minusDays(90)
    fun day(r: RecordEntity) = TimeUtil.dateOf(r.d("soldAt").ifBlank { r.updatedAt.ifBlank { r.at } }) ?: d
    val sold = ds.filter { it.state == "賣出" && day(it) >= cut }; val up = ds.filter { it.state in setOf("上架", "保留") }; val rate = if (sold.size + up.size >= 4) sold.size.toDouble() / (sold.size + up.size) else St.n(set, "rate", 60.0) / 100
    val price = if (sold.size >= 3) sold.map { Adopt.total(it) }.average() else St.n(set, "price", 800.0); val timed = sold.filter { it.num > 0 }; val jobs = db.bountyDao().getAll().filter { it.real }; val open = jobs.filter { it.sealedAt.isBlank() && it.stage != BountyStage.POSTED && it.stage != BountyStage.ACCEPTED }.sumOf { it.priceTwd }.toDouble() + Sell.open(ds).filter { it.d("booked").isBlank() && day(it) < from }.sumOf { Adopt.total(it) }
    val jx = jobs.filter { it.sealedAt.isNotBlank() && (TimeUtil.dateOf(it.sealedAt) ?: d) >= cut }.mapNotNull { j -> dao.getById("cx_${j.id}")?.num?.takeIf { it > 0 }?.let { j.priceTwd to it } }; val h = timed.sumOf { it.num } + jx.sumOf { it.second }
    val shelf = sold.mapNotNull { x -> TimeUtil.dateOf(x.d("shelfAt").ifBlank { x.at })?.let { ChronoUnit.DAYS.between(it, day(x)).toDouble() } }.filter { it >= 0 }; val weeks = ((d.lengthOfMonth() - d.dayOfMonth + 1) / 7.0).coerceAtLeast(0.6); val left = (goal - m.income - open).coerceAtLeast(0.0); val need = if (price * rate <= 0) 0 else kotlin.math.ceil(left / (price * rate)).toInt()
    return Shop(m.income, goal, open, rate, price, if (h > 0) (timed.sumOf { Adopt.total(it) } + jx.sumOf { it.first }) / h else 0.0, if (shelf.isEmpty()) -1.0 else shelf.average(), up.size, sold.size, m.hours, weeks, need, if (weeks < 1.2) goal / (price * rate).coerceAtLeast(1.0) / 4.3 else need / weeks, sold.size + up.size, save, sold.groupBy { Adopt.kind(it).zh }.map { (k, v) -> Triple(k, v.sumOf { Adopt.total(it) }, v.size) }.sortedByDescending { it.second })
}
private fun LocalDate.lengthOfMonth(): Int = java.time.YearMonth.from(this).lengthOfMonth()

/** 月結日：每個月最後一個工作天 */
fun closeDay(d: LocalDate): Boolean = Of.monthEnd(d) == d

/** 內容行事曆（kind st_plan）：at 哪天幾點、title 主題、body 文案、tag 平台（逗號）、state 空白或 done、data：kind tags */
const val PLANPOST = "st_plan"
/** 把接下來兩週空著的位子補滿：發售那幾步優先，其他輪流。已經排的不動。 */
suspend fun LifaRepository.planFill(from: LocalDate = TimeUtil.today()): Int {
    val dao = db.recordDao(); val have = dao.getKind(PLANPOST).mapNotNull { TimeUtil.dateOf(it.at) }.toHashSet(); val now = TimeUtil.nowIso(); var n = 0
    suspend fun put(id: String, at: LocalDateTime, kind: String, title: String, hint: String) { if (at.toLocalDate() in have || at.isBefore(LocalDateTime.now())) return; have += at.toLocalDate(); n++; dao.upsert(RecordEntity(id, PLANPOST, title, tag = "Threads,Instagram", at = at.atZone(TimeUtil.zone).toOffsetDateTime().toString(), updatedAt = now).with("kind" to kind, "hint" to hint)) }
    dao.getKind(St.LAUNCH).filter { it.state != "over" }.forEach { l -> val a = St.iso(l.at) ?: return@forEach; val b = St.iso(l.until) ?: return@forEach; St.steps(a, b).filter { "發" in it.zh || "公開" in it.zh }.forEach { s -> if (s.at.toLocalDate() in from..from.plusDays(13)) put("pp_${l.id}_${s.at.toLocalDate()}", s.at, if ("過程" in s.zh) "過程" else "預告", "${s.zh}：${l.title}", "") } }
    val turn = listOf("過程", "成品", "日常")
    (0L..13L).forEach { i -> val d = from.plusDays(i); Posting.SLOTS.indexOfFirst { it.first == d.dayOfWeek.value }.takeIf { it >= 0 }?.let { k -> val kind = if (k == 1 && d.dayOfMonth <= 7) "委託" else turn[k]; val x = Posting.idea(kind, d.dayOfYear / 7 + k); put("pp_$d", LocalDateTime.of(d, java.time.LocalTime.parse(Posting.SLOTS[k].second)), kind, x.zh, x.hint) } }
    return n
}
/** 發出去了：記成一則貼文，兩天後問數字 */
suspend fun LifaRepository.planDone(id:String,platform:String,remoteId:String=""):Gain?=db.withTransaction{
 val dao=db.recordDao();val r=dao.getById(id)?:return@withTransaction null;val proof=app.everley.lifaos.data.content.SocialEvidence
 val targets=r.tag.split(',').filter{it.isNotBlank()}.toSet();val before=proof.confirmedPlatforms(r)
 if(r.kind!=PLANPOST||r.state=="done"||platform !in targets||platform in before)return@withTransaction null
 val now=TimeUtil.nowIso();val all=before+platform;val key="sp_${r.id}_$platform"
 val post=dao.getById(key)?:RecordEntity(key,St.POST,r.title,tag=platform,at=now,updatedAt=now).with("kind" to r.d("kind"),"plan" to r.id)
 dao.upsert(if(remoteId.isNotBlank())post.with("mid" to remoteId) else post)
 dao.upsert(r.copy(state=if(proof.completePlatforms(r,all))"done" else "",updatedAt=now).with("publishedPlatforms" to all.sorted().joinToString(",")))
 if(before.isEmpty())practiceSkill("sk_caravan",8,"宣傳：${r.title}","post") else null
}

/** 三十天主線（kind main30，一筆） */
const val MAIN30 = "main30"
suspend fun LifaRepository.thirtyDone(n: Int): Gain? = db.withTransaction { if(Thirty.STEPS.none{it.n==n})return@withTransaction null;val dao = db.recordDao(); val now = TimeUtil.nowIso(); val r = dao.getById(MAIN30) ?: RecordEntity(MAIN30, MAIN30, "三十天主線", at = now); if (r.d("s$n").isNotBlank()) return@withTransaction null; dao.upsert(r.with("s$n" to TimeUtil.todayKey()).copy(num = r.num + 1, state = if (r.num + 1 >= Thirty.STEPS.size) "done" else "on", updatedAt = now)); practiceSkill("sk_caravan", if (n % 10 == 0) 40 else 12, "三十天主線：第 $n 天") }
fun thirtyNext(r: RecordEntity?): Thirty.Step? = Thirty.STEPS.firstOrNull { r?.d("s${it.n}").isNullOrBlank() }

/** 今天的：要發的貼文、兩天前那則的數字、決算日、主線那一件 */
internal suspend fun LifaRepository.workToday(d: LocalDate): List<DayItem> {
    val dao = db.recordDao(); val out = ArrayList<DayItem>();val mode=dao.getById(Ac.ME)?.d("rhythmMode").orEmpty();val rest=app.everley.lifaos.data.content.DawnPlan.active(mode)&&(!app.everley.lifaos.data.content.DawnPlan.workday(d,mode)||app.everley.lifaos.data.content.DawnPlan.holiday(d,mode))
    dao.getKind(PLANPOST).filter { TimeUtil.dateOf(it.at) == d }.forEach { r -> out += DayItem("pp:${r.id}", DayKind.STUDIO, r.id, "feather", "發文：${r.title}", r.tag.replace(",", "、"), at = TimeUtil.parse(r.at)?.atZone(TimeUtil.zone)?.toLocalTime(), done = r.state == "done", act = if (r.state == "done") "" else "看看", route = "atelier/plan") }
    if(rest)return out
    val wait=dao.getKind(St.POST).filter{r->r.d("plan").isNotBlank()&&TimeUtil.dateOf(r.at)?.let{app.everley.lifaos.data.content.SocialEvidence.due(r,it,d)!=null}==true};if(wait.isNotEmpty())out+=DayItem("pd:$d",DayKind.STUDIO,"","chart","可記錄 ${wait.size} 則貼文成效",wait.first().title,act="看看",route="atelier/post")
    if (closeDay(d)) { val ok = dao.getById("sr_m_${d.withDayOfMonth(1)}") != null; out += DayItem("cl:$d", DayKind.STUDIO, "", "scroll", "這個月的決算", "三題，寫一句就好", done = ok, act = if (ok) "" else "打開", route = "atelier/review:m") }
    if (closeDay(d)) { val ok = dao.getById("pay_${d.toString().take(7)}") != null; out += DayItem("py:$d", DayKind.STUDIO, "", "wallet", "發這個月的薪資單", "公司留的、存的、你可以花的", done = ok, act = if (ok) "" else "打開", route = "atelier/pay") }
    val m = dao.getById(MAIN30); if (m != null && m.state == "on" && m.data.values.none { it == d.toString() } && app.everley.lifaos.data.content.DawnPlan.workday(d,mode)) thirtyNext(m)?.let { s -> out += DayItem("m30:${s.n}", DayKind.STUDIO, "${s.n}", "flag", s.zh, "主線第 ${s.n} 件・約 ${s.min} 分", act = "看看", route = "guild/main30") }
    return out
}
