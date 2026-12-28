// File: app/src/main/java/app/everley/lifaos/data/repository/RepoPeek.kt
package app.everley.lifaos.data.repository

import app.everley.lifaos.data.content.Adopt
import app.everley.lifaos.data.content.GardenCatalog
import app.everley.lifaos.data.local.entity.BountyStage
import app.everley.lifaos.data.local.entity.QuestStatus
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.LocalDateTime

/** 打開一個資料夾，最上面先說現在的狀況：最多三行，點了就到。 */
class Peek(val icon: String, val title: String, val sub: String, val route: String)

suspend fun LifaRepository.peek(hub: String, now: LocalDateTime = LocalDateTime.now()): List<Peek> {
    val dao = db.recordDao(); val d = now.toLocalDate(); val night = TimeUtil.nightDay(); val m = now.hour * 60 + now.minute; val o = ArrayList<Peek>()
    fun hm(x: Int) = "%02d:%02d".format(x / 60, x % 60)
    when (hub) {
        "life" -> {
            val all = timeline(d).filter { it.lastDoneDate != "$d" }; val ev = all.filter { it.time.isNotBlank() }.filter { runCatching { java.time.LocalTime.parse(it.time) }.getOrNull()?.isAfter(now.toLocalTime()) == true }.sortedBy { it.time }
            ev.take(2).forEach { o += Peek(if (Agenda.mine(it)) "calendar" else DayMath.eventIcon(it), it.title, it.time, if (Agenda.mine(it)) Agenda.route(it).ifBlank { "calendar" } else "calendar") }; if (ev.size < 2) all.firstOrNull { it.time.isBlank() }?.let { o += Peek("calendar", it.title, "今天", if (Agenda.mine(it)) Agenda.route(it).ifBlank { "calendar" } else "calendar") }
            if (o.isEmpty()) o += Peek("calendar", "今天接下來沒有行程", "", "calendar")
            dao.getKind(Rec.BILL).filter { it.state != "off" }.minByOrNull { BillMath.days(it, d) }?.takeIf { BillMath.days(it, d) in 0..7 }?.let { o += Peek("mail", "${it.title}要繳了", "還有 ${BillMath.days(it, d)} 天", "wallet") }
        }
        "haven" -> {
            val meal = dao.getKind(MEAL).filter { TimeUtil.dateOf(it.at) == d }.maxByOrNull { it.at }
            o += if (meal == null) Peek("rice", "今天還沒記過吃的", "手邊有什麼，就怎麼配", "food") else Peek("rice", "上一餐：${meal.title}", TimeUtil.friendly(meal.at), "food")
            val j = db.journalDao().getAll().filter { it.mood.isNotBlank() && TimeUtil.nightOf(it.at) == night }.maxByOrNull { it.at }
            o += if (j == null) Peek("heart", "現在感覺怎麼樣？", "點一下就好，不用寫字", "sanctuary") else Peek("heart", "今天的心情：${moodName(j.mood)}", TimeUtil.friendly(j.at), "moodHistory")
            o += Peek("boat", "想喝一杯的時候", "小船在這裡", "boat")
        }
        "campus" -> {
            if (dao.getById(Ac.ME) == null) return listOf(Peek("mail", "你的錄取通知", "打開學院就看得到", "academy"))
            val l = campusPeriods(d); val on = l.firstOrNull { m in it.from until it.to }; val nx = l.firstOrNull { it.from > m }
            if (on != null) o += Peek("bell", "現在：${on.zh}", "到 ${hm(on.to)}", "academy") else if (nx != null) o += Peek("timer", "下一節：${nx.zh}", hm(nx.from), "academy")
            else { val t = (1L..14L).map { d.plusDays(it) }.firstOrNull { campusPeriods(it).isNotEmpty() }; o += Peek("cup", "今天沒有課了", t?.let { x -> "下一次是 ${x.monthValue}/${x.dayOfMonth} ${hm(campusPeriods(x).first().from)}" } ?: "", "academy") }
            o += Peek("abc", "背熟 ${knownWords()} 個單字", "今天翻幾張卡", "vocab")
            db.bookDao().getAll().firstOrNull { it.status == "reading" }?.let { o += Peek("book", "正在讀：${it.title}", "", "books") }
        }
        "workshop" -> {
            val day = dao.getById("std_$d"); val k = (1..3).firstNotNullOfOrNull { i -> day?.d("k$i")?.takeIf { it.isNotBlank() && day.d("d$i") != "1" } }
            o += Peek("brush", k ?: "今天畫什麼？", if (k == null) "挑三件，開工" else "今天畫這個", "atelier")
            val jobs = db.bountyDao().getAll().filter { it.real && it.sealedAt.isBlank() && it.stage != BountyStage.POSTED }; val who = jobs.filter { it.due.isNotBlank() }.minByOrNull { it.due }
            o += if (who != null) Peek("person", "${who.client.ifBlank { "有人" }}在等「${who.title}」", runCatching { LocalDate.parse(who.due.take(10)) }.getOrNull()?.let { x -> "${x.monthValue}/${x.dayOfMonth} 交" } ?: "", "bounty/${who.id}") else Peek("person", "現在沒有人在等你", "", "bounty")
            val pay = Sell.open(dao.getKind(Rec.DESIGN)); val owe = pay.filter { Sell.step(it) != Sell.PAID }
            o += if (pay.isEmpty()) Peek("bells", "款項都收齊了", "", "atelier/sell") else if (owe.isEmpty()) Peek("gift", "有 ${pay.size} 隻等著交件", "", "atelier/sell") else Peek("bells", "還有 ${Adopt.nt(owe.sumOf { Adopt.total(it) })} 沒收到", owe.joinToString("、") { it.d("buyer") }.take(20), "atelier/sell")
        }
        "manifest" -> {
            val line = DayLine.of(dao.getKind("meta")); o += Peek("sun", line.ifBlank { "挑今天的一句" }, if (line.isBlank()) "首頁、白天的提醒和睡前都用它" else "今天的一句", "affirm")
            o += Peek("cards", "抽一張今天的牌", "", "tarot"); if (now.hour >= 21 || now.hour < 4) o += Peek("moon", "睡前流程", "大約五分鐘", "sats") else dao.getKind(Rec.GOAL).firstOrNull { it.state != "done" && it.state != "off" }?.let { o += Peek("target", it.title, "大目標", "goals") }
        }
        "nest" -> {
            val c = dao.getKind(Rec.PETREC).mineChores(); val left = c.count { it.d("day") != "$night" }
            if (c.isNotEmpty()) o += if (left == 0) Peek("rabbit", "Momo 和 Lingo 今天都照顧到了", "", "pets") else Peek("rabbit", "兔子還有 $left 件", c.filter { it.d("day") != "$night" }.take(2).joinToString("、") { it.title }, "pets")
            val pl = db.gardenPlotDao().getAll(); val ripe = pl.count { x -> GardenCatalog.seed(x.seedId)?.let { x.growth >= it.need } == true }
            o += if (ripe > 0) Peek("flower", "有 $ripe 朵開好了", "可以收成", "garden") else if (pl.any { it.seedId.isBlank() }) Peek("leaf", "花園還有空地", "種一顆種子", "garden") else Peek("leaf", "花園都在長", "不澆水也會長", "garden")
            o += Peek("sofa", "回小屋坐坐", "", "room")
        }
        "growth" -> {
            val q = db.questDao().getAll(); val n = q.count { it.status == QuestStatus.DONE && it.doneAt.startsWith("$d") }
            o += Peek("flag", if (n == 0) "今天三件，從最小的開始" else "今天蓋了 $n 個章", "", "guild")
            db.bossDao().getAll().firstOrNull { it.id == loadPlayer().targetBossId && it.defeatedAt.isBlank() }?.let { o += Peek("sword", it.name, "還剩 ${it.hp}", "boss") }
            loadPlayer().let { o += Peek("bells", "${it.bells} 鈴錢・${it.tickets} 張券", "逛逛商城和扭蛋", "shop") }
        }
        "letters" -> {
            val h = herLetterIds(); val n = db.mailLetterDao().getAll().count { !it.read && !isHerLetter(it, h) }; o += if (n > 0) Peek("mail", "有 $n 封信還沒拆", "", "mailbox") else Peek("mail", "信都看完了", "寫一封回信也可以", "mailbox")
            o += Peek("wheel", "骰桌開著", "擲一把，或繼續上次的故事", "dice"); o += Peek("compass", "心靈遠征", "", "expedition")
        }
    }
    return o.take(3)
}

/** 心情存的字不變，畫面上寫得中性一點，旁邊有人看到也沒關係 */
fun moodName(s: String): String = when (s) { "鬱期" -> "低低的"; "輕躁" -> "很有電"; "高張力" -> "繃很緊"; else -> s }
