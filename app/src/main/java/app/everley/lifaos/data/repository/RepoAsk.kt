// File: app/src/main/java/app/everley/lifaos/data/repository/RepoAsk.kt
package app.everley.lifaos.data.repository
import app.everley.lifaos.data.content.Side1

import app.everley.lifaos.data.content.Adopt
import app.everley.lifaos.data.content.DayLook
import app.everley.lifaos.data.content.Deed
import app.everley.lifaos.data.content.DeedKind
import app.everley.lifaos.data.content.Drift
import app.everley.lifaos.data.content.Guess
import app.everley.lifaos.data.content.Insight2
import app.everley.lifaos.data.local.entity.BountyStage
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.data.local.entity.TxType
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** 自由發問：「上個月哪種設計賣最好」「這週睡了多久」。聽得懂時間、主題和你想比什麼；數字全部在手機裡算。 */
object AskBook {
    class Span(val from: LocalDate, val to: LocalDate, val label: String)
    class Answer(val title: String, val lines: List<String>, val bars: List<Pair<String, Double>> = emptyList(), val route: String = "", val based: String = "")
    enum class Subject(val zh: String, val rx: String) {
        POST("貼文", "貼文|觸及|發文|詢問|平台"), DESIGN("設計", "設計|幻絨|獸設|布偶靈|遊龍|茸兔|空殼|賣|競標|開標"), JOB("委託", "委託|案子|接案|客戶|客人"), INCOME("收入", "收入|賺|進帳"), SPEND("花費", "花了|花費|花錢|支出|錢|買了"), SLEEP("睡眠", "睡"), CLASS("上課", "上課|課|學院|作業"),
        WORK("工作", "工作|開工|工時|工作室"), MOOD("心情", "心情|情緒|電量|累"), WORD("英文", "單字|英文"), READ("閱讀", "書|讀|看書"), DRAW("畫畫", "畫"), OUT("出門", "出門|散步|走路"), PET("兔子", "兔|毛孩|momo|lingo"), FOCUS("專注", "專注|番茄|計時")
    }
    val HINTS = listOf("上個月哪種設計賣最好", "這週睡了多久", "這個月花最多在哪裡", "我都什麼時候畫畫", "哪個平台帶來最多詢問", "最近三十天上了幾節課")
    fun span(q: String, d: LocalDate): Span {
        val ws = TimeUtil.weekStart(d); val ms = d.withDayOfMonth(1)
        Regex("(?:最近|過去)\\s*(\\d{1,3}|[一二兩三四五六七八九十]+)\\s*(天|週|個禮拜|個月)").find(q)?.let { m -> val n = m.groupValues[1].toIntOrNull() ?: cn(m.groupValues[1]); val days = when (m.groupValues[2]) { "天" -> n; "個月" -> n * 30; else -> n * 7 }.coerceIn(1, 365); return Span(d.minusDays(days - 1L), d, "最近 $days 天") }
        return when { "昨天" in q -> Span(d.minusDays(1), d.minusDays(1), "昨天"); "今天" in q -> Span(d, d, "今天"); Regex("上週|上禮拜|上星期").containsMatchIn(q) -> Span(ws.minusDays(7), ws.minusDays(1), "上週"); Regex("這週|這禮拜|這星期|本週").containsMatchIn(q) -> Span(ws, d, "這週"); "上個月" in q || "上月" in q -> Span(ms.minusMonths(1), ms.minusDays(1), "上個月"); Regex("這個月|本月").containsMatchIn(q) -> Span(ms, d, "這個月"); "去年" in q -> Span(d.withDayOfYear(1).minusYears(1), d.withDayOfYear(1).minusDays(1), "去年"); "今年" in q -> Span(d.withDayOfYear(1), d, "今年"); else -> Span(d.minusDays(89), d, "最近 90 天") }
    }
    private fun cn(s: String): Int { val m = "一二三四五六七八九".withIndex().associate { it.value to it.index + 1 } + ('兩' to 2); return if (s == "十") 10 else if (s.startsWith("十")) 10 + (m[s[1]] ?: 0) else if (s.length >= 2 && s[1] == '十') (m[s[0]] ?: 1) * 10 + (s.getOrNull(2)?.let { m[it] } ?: 0) else m[s[0]] ?: 7 }
    fun subject(q: String): Subject? = Subject.entries.map { s -> s to (Regex(s.rx, RegexOption.IGNORE_CASE).findAll(q).maxOfOrNull { it.value.length } ?: 0) }.filter { it.second > 0 }.maxByOrNull { it.second * 10 - it.first.ordinal }?.first
}

suspend fun LifaRepository.askFree(q: String): AskBook.Answer {
    val d = TimeUtil.today(); val sp = AskBook.span(q, d); val s = AskBook.subject(q) ?: return AskBook.Answer("我沒聽懂要看哪一種", listOf("可以問設計、收入、花費、睡眠、上課、貼文、畫畫、單字……前面加上時間，像「上個月」「這週」。"))
    val dao = db.recordDao(); fun inn(iso: String): Boolean { return TimeUtil.dateOf(iso)?.let { it in sp.from..sp.to } == true }; fun nt(v: Double): String { return Adopt.nt(v) }; val best = Regex("最|哪").containsMatchIn(q); val hour = Regex("什麼時候|幾點|時段").containsMatchIn(q)
    fun none(t: String) = AskBook.Answer("${sp.label}沒有${t}的紀錄", listOf("沒有記不代表沒有做。想看比較久的話，前面加「今年」。"))
    fun clock(l: List<Deed>, name: String, route: String): AskBook.Answer { val g = l.groupBy { when (it.at.hour) { in 5..10 -> "早上"; in 11..16 -> "下午"; in 17..20 -> "傍晚"; else -> "晚上" } }.mapValues { it.value.size.toDouble() }.toList().sortedByDescending { it.second }; val w = l.groupBy { it.day.dayOfWeek.value }.maxByOrNull { it.value.size }
        return AskBook.Answer("你最常在${g.first().first}$name", listOfNotNull("${sp.label}一共 ${l.size} 次", w?.let { "星期${"一二三四五六日"[it.key - 1]}最多，有 ${it.value.size} 次" }), g, route, "${l.size} 筆紀錄") }
    suspend fun deeds(vararg k: DeedKind) = dayBook(sp.from, sp.to).filter { it.kind in k }
    suspend fun plain(k: DeedKind, verb: String, route: String): AskBook.Answer { val l = deeds(k); if (l.isEmpty()) return none(verb); if (hour) return clock(l, verb, route); val days = l.map { it.day }.distinct().size; val wk = l.groupBy { "${it.day.with(java.time.DayOfWeek.MONDAY).monthValue}/${it.day.with(java.time.DayOfWeek.MONDAY).dayOfMonth}" }.map { it.key to it.value.size.toDouble() }; return AskBook.Answer("${sp.label}${verb} ${l.size} 次", listOf("分在 $days 天", "最近一次：${TimeUtil.friendly(l.maxOf { it.at }.atZone(TimeUtil.zone).toOffsetDateTime().toString())}"), if (wk.size > 1) wk.takeLast(10) else emptyList(), route, "${l.size} 筆紀錄") }
    return when (s) {
        AskBook.Subject.DESIGN -> { val l = dao.getKind(Rec.DESIGN).filter { it.state == "賣出" && inn(it.d("soldAt").ifBlank { it.updatedAt }) }; if (l.isEmpty()) none("賣出設計") else { val g = l.groupBy { Adopt.kind(it).zh }; val by = if (Regex("數量|幾隻|多少隻").containsMatchIn(q)) g.mapValues { it.value.size.toDouble() } else g.mapValues { e -> e.value.sumOf { Adopt.total(it) } }; val o = by.toList().sortedByDescending { it.second }; val top = o.first(); val x = g.getValue(top.first)
            AskBook.Answer(if (best) "${sp.label}賣得最好的是${top.first}" else "${sp.label}賣出 ${l.size} 隻，一共 ${nt(l.sumOf { Adopt.total(it) })}", listOfNotNull("${top.first}賣了 ${x.size} 隻，一共 ${nt(x.sumOf { Adopt.total(it) })}，平均 ${nt(x.map { it.num2 }.average())}", l.maxByOrNull { Adopt.total(it) }?.let { "最高的一隻是「${Adopt.name(it)}」${nt(Adopt.total(it))}" }, x.filter { it.num > 0 }.takeIf { it.size >= 2 }?.let { y -> "平均每小時 ${nt(y.sumOf { Adopt.total(it) } / y.sumOf { it.num })}" }), o, "atelier/sell", "賣出的 ${l.size} 隻") } }
        AskBook.Subject.JOB -> { val l = db.bountyDao().getAll().filter { it.real && inn(it.sealedAt) }; if (l.isEmpty()) none("結案") else { val g = l.groupBy { it.client.ifBlank { "沒寫名字" } }.mapValues { e -> e.value.sumOf { it.priceTwd }.toDouble() }.toList().sortedByDescending { it.second }; AskBook.Answer("${sp.label}結案 ${l.size} 件，一共 ${nt(l.sumOf { it.priceTwd }.toDouble())}", listOf("最大的客戶是${g.first().first}，${nt(g.first().second)}", "手上還有 ${db.bountyDao().getAll().count { it.real && it.sealedAt.isBlank() && it.stage != BountyStage.POSTED }} 件"), g.take(6), "income", "${l.size} 件結案") } }
        AskBook.Subject.INCOME, AskBook.Subject.SPEND -> { val inc = s == AskBook.Subject.INCOME; val l = db.transactionDao().getAll().filter { it.type == (if (inc) TxType.INCOME else TxType.EXPENSE) && inn(it.at) }; if (l.isEmpty() && inc) { val x = dao.getKind(Rec.DESIGN).filter { it.state == "賣出" && Sell.step(it) in setOf(Sell.PAID, Sell.SENT) && inn(it.d("soldAt").ifBlank { it.updatedAt }) }.sumOf { Adopt.total(it) }; val y = db.bountyDao().getAll().filter { it.real && inn(it.sealedAt) }.sumOf { it.priceTwd }.toDouble(); if (x + y <= 0) none("收入") else AskBook.Answer("${sp.label}賺了 ${nt(x + y)}", listOf("設計 ${nt(x)}、委託 ${nt(y)}", "帳本裡還沒記到，所以是從賣出和結案算的"), listOf("設計" to x, "委託" to y), "income", "賣出和結案的紀錄") } else if (l.isEmpty()) none("花費") else { val g = l.groupBy { it.category.ifBlank { "其他" } }.mapValues { e -> e.value.sumOf { it.amount }.toDouble() }.toList().sortedByDescending { it.second }; val sum = l.sumOf { it.amount }.toDouble(); val days = (ChronoUnit.DAYS.between(sp.from, sp.to) + 1).coerceAtLeast(1)
            AskBook.Answer("${sp.label}${if (inc) "進來" else "花了"} ${nt(sum)}", listOf("${if (inc) "最多來自" else "最多花在"}${g.first().first}，${nt(g.first().second)}（${(g.first().second / sum * 100).toInt()}%）", "平均一天 ${nt(sum / days)}", l.maxByOrNull { it.amount }?.let { "最大的一筆：${it.note.ifBlank { it.category }} ${nt(it.amount.toDouble())}" }.orEmpty()).filter { it.isNotBlank() }, g.take(6), "wallet", "${l.size} 筆帳") } }
        AskBook.Subject.SLEEP -> { val l = looks((ChronoUnit.DAYS.between(sp.from, d) + 1).toInt().coerceIn(1, 365)).first.filter { it.day in sp.from..sp.to && it.sleep != null }; if (l.isEmpty()) none("睡眠") else AskBook.Answer("${sp.label}平均睡 %.1f 小時".format(l.map { it.sleep!! }.average()), listOf("最長 %.1f，最短 %.1f 小時".format(l.maxOf { it.sleep!! }, l.minOf { it.sleep!! }), "睡滿 7 小時的有 ${l.count { it.sleep!! >= 7 }} 天"), l.takeLast(10).map { "${it.day.monthValue}/${it.day.dayOfMonth}" to it.sleep!! }, "insight", "${l.size} 天的睡眠") }
        AskBook.Subject.MOOD -> { val l = looks((ChronoUnit.DAYS.between(sp.from, d) + 1).toInt().coerceIn(1, 365)).first.filter { it.day in sp.from..sp.to && it.mood.isNotBlank() }; if (l.isEmpty()) none("心情") else { val g = l.groupBy { moodName(it.mood) }.mapValues { it.value.size.toDouble() }.toList().sortedByDescending { it.second }; AskBook.Answer("${sp.label}最多的是「${g.first().first}」", listOf("記了 ${l.size} 天，其中 ${g.first().second.toInt()} 天"), g, "moodHistory", "${l.size} 天的心情") } }
        AskBook.Subject.CLASS -> { val a = dao.getKind(Ac.ATTEND).filter { it.state == "done" && inn(it.at.ifBlank { it.updatedAt }) }; val l = dao.getKind(Ac.LESSON).filter { it.state == "done" && inn(it.at) }; if (a.isEmpty() && l.isEmpty()) none("上課") else { val g = (a.map { it.tag.ifBlank { it.refId } } + if (a.isEmpty()) l.map { it.refId.substringBefore('-') } else emptyList()).filter { it.isNotBlank() }.groupingBy { app.everley.lifaos.data.content.Campus.name(it).first }.eachCount().map { it.key to it.value.toDouble() }.sortedByDescending { it.second }; AskBook.Answer("${sp.label}上了 ${maxOf(a.size, l.size)} 節課", listOfNotNull("上完 ${l.size} 課", g.firstOrNull()?.let { "最多的是${it.first}" }), g.take(6), "academy", "${a.size + l.size} 筆紀錄") } }
        AskBook.Subject.WORK -> { val l = dao.getKind(St.DAY).filter { it.num > 0 && inn(it.at) }; if (l.isEmpty()) none("開工") else AskBook.Answer("${sp.label}工作 %.1f 小時".format(l.sumOf { it.num } / 60), listOf("分在 ${l.size} 天，平均一天 %.1f 小時".format(l.sumOf { it.num } / 60 / l.size), "真的在畫的有 %.1f 小時".format(l.sumOf { it.num2 } / 60)), l.takeLast(10).map { (TimeUtil.dateOf(it.at) ?: d).let { x -> "${x.monthValue}/${x.dayOfMonth}" } to it.num / 60 }, "atelier", "${l.size} 個工作天") }
        AskBook.Subject.POST -> { val l = dao.getKind(St.POST).filter { inn(it.at) }; if (l.isEmpty()) none("貼文數據") else { val ask = Regex("詢問|問").containsMatchIn(q); val kind = Regex("哪種|哪一種|類型").containsMatchIn(q); val g = l.groupBy { if (kind) it.d("kind").ifBlank { "沒寫" } else it.tag }.mapValues { e -> e.value.map { if (ask) it.num2 else it.num }.average() }.toList().sortedByDescending { it.second }; AskBook.Answer("${sp.label}${if (ask) "帶來最多詢問" else "觸及最高"}的是${g.first().first}", listOf("平均一則 ${"%.0f".format(g.first().second)}${if (ask) " 個詢問" else " 次觸及"}", "一共 ${l.size} 則，詢問 ${l.sumOf { it.num2 }.toInt()} 個"), g.take(6), "atelier/post", "${l.size} 則貼文") } }
        AskBook.Subject.WORD -> plain(DeedKind.WORD, "練英文", "vocab"); AskBook.Subject.READ -> plain(DeedKind.READ, "讀書", "books"); AskBook.Subject.DRAW -> plain(DeedKind.ART, "畫畫", "art"); AskBook.Subject.OUT -> plain(DeedKind.OUT, "出門", "outing"); AskBook.Subject.PET -> plain(DeedKind.PET, "照顧兔子", "pets"); AskBook.Subject.FOCUS -> plain(DeedKind.FOCUS, "專注", "timers")
    }
}

/** 洞察頁上面那幾張：跟平常的你比、預測。 */
class Ahead(val drift: List<Drift> = emptyList(), val shift: String? = null, val guess: List<Guess> = emptyList())
suspend fun LifaRepository.ahead(b: Now1): Ahead {
    val set = museSet(); if (!set.on || !b.on) return Ahead()
    val d = TimeUtil.today(); val dao = db.recordDao(); val msgs = db.socialMessageDao().getAll().filter { it.author == TeaWho.ME }.mapNotNull { TimeUtil.dateOf(it.at) }.groupingBy { it }.eachCount(); val dr = Insight2.drift(b.looks, msgs, d).filter { x -> when (x.key) { "sleep" -> Side1.BODY; "spend" -> Side1.LIFE; "msg" -> Side1.SPIRIT; "make" -> Side1.MAKE; "class" -> Side1.STUDY; else -> Side1.MIND } !in set.off }; val g = ArrayList<Guess>()
    val tmr = db.calendarEventDao().getAll().count { it.kind !in setOf("pet", "care", "moon") && GameMath.isDueOn(it, d.plusDays(1)) }; if (Side1.MIND !in set.off && Side1.BODY !in set.off) Insight2.battery(b.looks, d, tmr)?.let { g += it }
    val need = db.bountyDao().getAll().filter { it.real && it.sealedAt.isBlank() && it.stage != BountyStage.POSTED && it.stage != BountyStage.DELIVERED && runCatching { LocalDate.parse(it.due.take(10)) }.getOrNull()?.let { x -> x <= d.plusDays(7) } == true }.sumOf { j -> val x = dao.getById("cx_${j.id}")?.num ?: 0.0; (Regex("預計 ([\\d.]+) 小時").find(j.note)?.groupValues?.get(1)?.toDoubleOrNull() ?: 6.0) - x }.coerceAtLeast(0.0)
    val hrs = dao.getKind(St.DAY).filter { (TimeUtil.dateOf(it.at) ?: d) > d.minusDays(28) }.map { it.num / 60 }; if (Side1.MAKE !in set.off) Insight2.week(need, hrs, (0L..6L).count { d.plusDays(it).dayOfWeek.value < 6 })?.let { g += it }
    val ds = if (Side1.MAKE in set.off) emptyList() else dao.getKind(Rec.DESIGN); val sold = ds.filter { it.state == "賣出" && it.num2 > 0 }; ds.filter { it.state in setOf("上色", "上架") }.map { Adopt.kind(it) }.distinctBy { it.key }.take(2).forEach { k -> val cur = ds.firstOrNull { it.state in setOf("上色", "上架") && Adopt.kind(it).key == k.key }; Insight2.price(sold.filter { Adopt.kind(it).key == k.key }.map { it.num2 }, k.zh, cur?.num2 ?: 0.0)?.let { x -> g += if (x.act.isBlank() || cur == null) x else Guess(x.title, x.big, x.range, x.base, x.n, x.act + ":" + cur.id, x.label) } }
    return Ahead(dr, if (Side1.MIND in set.off) null else Insight2.shift(dr), g)
}
suspend fun LifaRepository.guessDo(act: String): String = when {
    act == "light" -> { val d = TimeUtil.today().plusDays(1); val l = campusPeriods(d); val last = l.lastOrNull(); if (last == null) "明天本來就沒有課" else { classSwap(d, last.slot, "off"); "明天第 ${last.slot + 1} 節「${last.zh}」先不上" } }
    act.startsWith("price:") -> { val (_, v, id) = act.split(':'); db.recordDao().getById(id)?.let { db.recordDao().upsert(it.copy(num2 = v.toDouble(), updatedAt = TimeUtil.nowIso())); "「${Adopt.name(it)}」改成 ${Adopt.nt(v.toDouble())}" } ?: "" }
    else -> ""
}

/** 一週實驗（kind trial）：tag 哪一個、at 開始、state 空白進行中｜done */
const val TRIAL = "trial"
suspend fun LifaRepository.trialStart(key: String) { val t = Insight2.TRIALS.firstOrNull { it.key == key } ?: return; val now = TimeUtil.nowIso(); db.recordDao().getKind(TRIAL).filter { it.state.isBlank() }.forEach { db.recordDao().upsert(it.copy(state = "off")) }; db.recordDao().upsert(RecordEntity(TimeUtil.newId("tr"), TRIAL, t.name, tag = key, at = now, updatedAt = now, data = mapOf("from" to TimeUtil.todayKey()))) }
suspend fun LifaRepository.trialTick(id: String) { val r = db.recordDao().getById(id) ?: return; val k = TimeUtil.nightDay().toString(); val on = r.d("days").split(',').filter { it.isNotBlank() }; db.recordDao().upsert(r.with("days" to (if (k in on) on - k else on + k).joinToString(",")).copy(updatedAt = TimeUtil.nowIso())) }
