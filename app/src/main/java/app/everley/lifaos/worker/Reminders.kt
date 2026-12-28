// File: app/src/main/java/app/everley/lifaos/worker/Reminders.kt
package app.everley.lifaos.worker

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import app.everley.lifaos.LifaApp
import app.everley.lifaos.R
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.data.local.entity.CalendarEventEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.dayItems
import app.everley.lifaos.data.repository.BillMath
import app.everley.lifaos.data.repository.campusPeriods
import app.everley.lifaos.data.repository.LifaRepository
import app.everley.lifaos.data.repository.MedMath
import app.everley.lifaos.data.repository.dueEvents
import app.everley.lifaos.data.repository.timeline
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** 回診與吃藥提醒：只負責提醒和記錄。鬧鐘一次只排最近的一個，響完再排下一個。 */
object Reminders {
    const val CH = "lifa_remind2"
    const val CH_TEA = "lifa_tea2"
    private const val RC = 7702
    private const val ID_BASE = 6000
    private const val ID_TEA = 6900

    class Due(val r: RecordEntity, val at: LocalDateTime)
    /** 不是自己設的、排好日子響一次的那幾種 */
    private val PINGS = setOf("bill", "stock", "paper", "bday", "class", "sale", "digest", "exam", "hw", "big", "due")

    private fun times(r: RecordEntity): List<LocalTime> = r.d("times").split(',', '\n').mapNotNull { t -> runCatching { LocalTime.parse(t.trim().padStart(5, '0')) }.getOrNull() }.distinct().sorted()

    /** 某一天要提醒的時間點。回診會在前一天晚上和當天早上各提醒一次。 */
    fun on(r: RecordEntity, d: LocalDate): List<LocalDateTime> {
        if (r.state == "off") return emptyList()
        if (r.tag == "visit") {
            val day = runCatching { LocalDate.parse(r.d("date")) }.getOrNull() ?: return emptyList()
            return when (d) { day.minusDays(1) -> listOf(d.atTime(20, 0)); day -> listOf(d.atTime((times(r).firstOrNull() ?: LocalTime.of(11, 0)).minusHours(2).let { if (it.hour < 7) LocalTime.of(7, 0) else it })); else -> emptyList() }
        }
        // 「等一下提醒我」：只響一次
        if (r.tag == "once" || r.tag in PINGS) return if (r.d("date") == d.toString()) times(r).map { d.atTime(it) } else emptyList()
        val days = r.d("days").split(',').filter { it.isNotBlank() }
        if (days.isNotEmpty() && d.dayOfWeek.value.toString() !in days) return emptyList()
        return times(r).map { d.atTime(it) }
    }

    /** 要響的全部：自己設的提醒，加上固定支出前三天、藥剩七天各一次（早上十點）。 */
    private suspend fun all(c: Context): List<RecordEntity> {
        val dao = LifaApp.container(c).database.recordDao()
        val mine = dao.getKind(Rec.REMIND)
        val today = LocalDate.now()
        val cares = dao.getKind(Rec.CARE)
        fun ping(id: String, tag: String, title: String, body: String, d: LocalDate) = RecordEntity(id, Rec.REMIND, title = title, body = body, tag = tag, at = "").with("date" to d.toString(), "times" to "10:00")
        val bills = dao.getKind(Rec.BILL).filter { it.state != "off" }.map { b -> val d = BillMath.next(b, today); ping("bill-${b.id}", "bill", "${b.title}要繳了", "${d.monthValue} 月 ${d.dayOfMonth} 日之前" + if (b.num > 0) "，${app.everley.lifaos.data.repository.GameMath.formatNt(b.num.toLong())}" else "", d.minusDays(BillMath.AHEAD)) }
        val low = mine.mapNotNull { r -> if (r.tag != "med" || r.state == "off") null else MedMath.until(r, cares, today)?.let { ping("stock-${r.id}", "stock", "${r.title}剩 ${MedMath.LOW} 天份", "這幾天去拿新的", it.minusDays(MedMath.LOW)) } }
        // 重要的東西放在鎖後面，通知也不寫是哪一份
        val papers = dao.getKind(Rec.PAPER).mapNotNull { r -> runCatching { LocalDate.parse(r.d("until")) }.getOrNull()?.let { r to it } }.flatMap { (r, d) -> listOf(30L, 7L).map { n -> ping("paper-${r.id}-$n", "paper", "有一份重要的東西快到期", "還有 $n 天，點開看是哪一份", d.minusDays(n)) } }
        val bdays = dao.getKind(Rec.FRIEND).mapNotNull { f -> app.everley.lifaos.data.repository.Drawers.birthday(f.d("bday"), today)?.let { ping("bday-${f.id}", "bday", "今天是${f.title}的生日", "傳一句也很好", it) } }
        // 考試前三天和前一天、作業和交稿前一天、大日子當天。只看接下來八天，和早上的那一則合在一起
        val line = runCatching { LifaApp.container(c).repository.timeline(today, today.plusDays(8)) }.getOrDefault(emptyList()).filter { app.everley.lifaos.data.repository.Agenda.mine(it) && it.lastDoneDate.isBlank() }.distinctBy { it.id }
        val big = line.mapNotNull { e -> val d = runCatching { LocalDate.parse(e.date) }.getOrNull() ?: return@mapNotNull null; val id = e.id.substringAfter(':'); when {
            id.startsWith("campus_") && "考" in e.title -> listOf(3L, 1L).map { n -> ping("exam-$id-$n", "exam", if (n == 1L) "明天開始${e.title}" else "${e.title}還有三天", "一晚一科，今天看一課就好", d.minusDays(n)) }
            id.startsWith("campus_") -> listOf(ping("big-$id", "big", e.title, e.note, d))
            id.startsWith("hw_") -> listOf(ping("hw-$id", "hw", "明天要交「${e.title.removePrefix("交：")}」", "寫三成也可以交", d.minusDays(1)))
            id.startsWith("due_") -> listOf(ping("due-$id", "due", "明天${e.title}", "先看一眼還差什麼", d.minusDays(1)))
            id.startsWith("alm_") && (e.title.contains("生日") || app.everley.lifaos.data.repository.Agenda.route(e).endsWith(app.everley.lifaos.data.content.Almanac.her)) -> listOf(ping("big-$id", "big", e.title, "和霖蘅的一天", d))
            else -> null } }.flatten().distinctBy { it.id }
        // 上課前十分鐘、開標和結標前十分鐘。只排這兩天，響完再排下一個
        val me = dao.getById(app.everley.lifaos.data.repository.Ac.ME); val low1 = LifaApp.container(c).prefs.current().energy.name == "LOW"
        fun at(id: String, tag: String, title: String, body: String, t: LocalDateTime) = ping(id, tag, title, body, t.toLocalDate()).with("date" to t.toLocalDate().toString(), "times" to "%02d:%02d".format(t.hour, t.minute))
        val classes = if (me == null || me.d("bell") == "0") emptyList() else (0L..3L).flatMap { i -> val d = today.plusDays(i); if (dao.getById("acs_$d") != null) emptyList() else LifaApp.container(c).repository.campusPeriods(d).let { if (low1 && i == 0L) it.take(1) else it }.map { p -> at("class-$d-${p.slot}", "class", "第 ${p.slot + 1} 節：${p.zh}", "十分鐘後上課，去裝杯水。", d.atTime(p.from / 60, p.from % 60).minusMinutes(10)) } }
        val sales = dao.getKind(app.everley.lifaos.data.repository.St.LAUNCH).filter { it.state != "over" }.flatMap { l -> listOf("開標" to l.at, "結標" to l.until).mapNotNull { (n, x) -> app.everley.lifaos.data.repository.St.iso(x)?.let { t -> at("sale-${l.id}-$n", "sale", "十分鐘後$n：${l.title}", if (n == "結標") "最後十分鐘有人出價就順延。" else "貼文和留言樓先準備好。", t.minusMinutes(10)) } } }
        val ends = dao.getKind(Rec.DESIGN).filter { it.state != "賣出" && it.d("end").isNotBlank() }.mapNotNull { g -> app.everley.lifaos.data.repository.St.iso(g.d("end"))?.let { t -> at("sale-${g.id}-${g.d("end")}", "sale", "十分鐘後結標：${app.everley.lifaos.data.content.Adopt.name(g)}", "最後十分鐘有人出價就順延。", t.minusMinutes(10)) } }
        val soft = big + bills + low + papers + bdays; val am = app.everley.lifaos.data.repository.Joins.on("digest_am")
        return mine + (if (am) emptyList() else soft) + classes + sales + ends + digests(c, today, soft, am)
    }

    /** 早晚各一則：早上說今天，晚上說明天第一件。沒有事情的那天就不響。 */
    private suspend fun digests(c: Context, today: LocalDate, soft: List<RecordEntity>, am: Boolean): List<RecordEntity> {
        val repo = LifaApp.container(c).repository; val out = ArrayList<RecordEntity>()
        fun one(id: String, title: String, body: String, d: LocalDate, t: String) = RecordEntity(id, Rec.REMIND, title = title, body = body, tag = "digest", at = "").with("date" to d.toString(), "times" to t)
        if (am) (0L..1L).forEach { i -> val d = today.plusDays(i); val l = runCatching { repo.dayItems(d.atTime(10, 0)) }.getOrDefault(emptyList()).filter { !it.done }; val s = soft.filter { it.d("date") == d.toString() }.map { it.title }
            val main = l.sortedBy { it.at ?: LocalTime.MAX }.take(3).joinToString("、") { x -> (x.at?.let { "%02d:%02d ".format(it.hour, it.minute) } ?: "") + x.title }
            if (l.isNotEmpty() || s.isNotEmpty()) out += one("digest-am-$d", if (l.isEmpty()) "早安" else "早安，今天 ${l.size} 件", (s.take(3) + main).filter { it.isNotBlank() }.joinToString("。"), d, "10:00") }
        if (app.everley.lifaos.data.repository.Joins.on("digest_pm")) { val d = today.plusDays(1); val f = runCatching { repo.dayItems(d.atTime(6, 0)) }.getOrDefault(emptyList()).filter { it.at != null && !it.done }.minByOrNull { it.at!! }; if (f != null) out += one("digest-pm-$today", "今天到這裡就好", "明天第一件：%02d:%02d %s".format(f.at!!.hour, f.at.minute, f.title), today, "22:20") }
        return out
    }

    fun next(list: List<RecordEntity>, from: LocalDateTime): Due? = (0L..60L).firstNotNullOfOrNull { i -> val d = from.toLocalDate().plusDays(i); list.flatMap { r -> on(r, d).filter { it.isAfter(from) }.map { Due(r, it) } }.minByOrNull { it.at } }

    /** 幾分鐘後提醒一次。 */
    fun once(title: String, minutes: Int): RecordEntity {
        val at = LocalDateTime.now().plusMinutes(minutes.toLong())
        return RecordEntity(TimeUtil.newId("rm"), Rec.REMIND, title = title.trim().take(40).ifBlank { "剛剛那件事" }, tag = "once", at = TimeUtil.nowIso()).with("date" to at.toLocalDate().toString(), "times" to "%02d:%02d".format(at.hour, at.minute))
    }

    fun logId(r: RecordEntity, at: LocalDateTime) = "md_${r.id}_${at.toLocalDate()}_${"%02d%02d".format(at.hour, at.minute)}"

    /** 這筆紀錄是哪一天的提醒。半夜十二點過後才記的，還是算在它原本那一天。 */
    fun dayOf(logId: String): LocalDate? = if (!logId.startsWith("md_")) null else runCatching { LocalDate.parse(logId.substringBeforeLast('_').substringAfterLast('_')) }.getOrNull()

    /** 「還沒睡之前都算今天」的一天：當天早上五點到隔天凌晨五點以前。 */
    fun awake(r: RecordEntity, d: LocalDate): List<LocalDateTime> = on(r, d).filter { it.hour >= 5 } + on(r, d.plusDays(1)).filter { it.hour < 5 }

    private fun intent(c: Context) = PendingIntent.getBroadcast(c, RC, Intent(c, RemindReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private class Bell(val ev: CalendarEventEntity, val day: LocalDate, val at: LocalDateTime)

    /** 日曆裡寫了時間、開著通知的事：毛孩和照顧自己的準時叫，其他行程提早一小時。只看今天和明天，響完再排下一個。 */
    private suspend fun bells(c: Context): List<Bell> {
        val k = LifaApp.container(c)
        if (!k.prefs.current().petReminders) return emptyList()
        return (0L..1L).flatMap { i ->
            val d = LocalDate.now().plusDays(i)
            k.repository.dueEvents(d).filter { it.remind && !it.allDay }.mapNotNull { e ->
                val t = runCatching { LocalTime.parse(e.time.trim().padStart(5, '0')) }.getOrNull() ?: return@mapNotNull null
                Bell(e, d, d.atTime(t).minusMinutes(if (e.kind == "pet" || e.kind == "care") 0L else 60L))
            }
        }
    }

    suspend fun reschedule(c: Context) {
        val now = LocalDateTime.now()
        fun ms(t: LocalDateTime) = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val due = next(all(c), now)?.let { ms(it.at) }
        val cal = bells(c).filter { it.at.isAfter(now) }.minOfOrNull { ms(it.at) }
        val back = memo(c).all.values.filterIsInstance<Long>().filter { it > System.currentTimeMillis() && it != Long.MAX_VALUE }.minOrNull()
        val at = listOfNotNull(due, cal, back).minOrNull()
        if (at == null) Sharp.cancel(c, intent(c)) else Sharp.set(c, at, intent(c))
        runCatching { HerAlarm.schedule(c) }
    }

    /** 哪些已經響過、哪些說了晚點再說。值是「什麼時候才能再響」；響過就是永遠不再響。 */
    private fun memo(c: Context) = c.getSharedPreferences("lifa_remind", Context.MODE_PRIVATE)

    /** 「晚點再說」：過 [min] 分鐘再響一次。 */
    suspend fun later(c: Context, key: String, min: Long) {
        memo(c).edit().putLong(key, System.currentTimeMillis() + min * 60_000L).apply()
        reschedule(c)
    }

    fun channels(c: Context) = LifaNotifications.ensureChannels(c)

    /** 響鈴：把剛到時間、還沒記的發出去。同一個時間只響一次。 */
    suspend fun fire(c: Context) {
        channels(c); runCatching { NightBox.open(c) }
        val old = LocalDate.now().minusDays(1).toString()
        memo(c).all.keys.filter { it != "night" && it.substringBeforeLast('_').substringAfterLast('_') < old }.takeIf { it.isNotEmpty() }?.let { gone -> memo(c).edit().apply { gone.forEach { remove(it) } }.apply() }
        val k = LifaApp.container(c)
        val now = LocalDateTime.now()
        val hide = k.prefs.current().privateNotify
        val dao = k.database.recordDao()
        val box = memo(c)
        val ms = System.currentTimeMillis()
        all(c).forEach { r ->
            // 昨天深夜說了「晚點再說」的，過了十二點也要記得
            (on(r, now.toLocalDate().minusDays(1)) + on(r, now.toLocalDate())).filter { !it.isAfter(now) && it.isAfter(now.minusHours(6)) }.forEach { at ->
                val id = logId(r, at)
                val gate = box.getLong(id, 0L)
                // 沒響過的只補九十分鐘內的；說過「晚點再說」的到時間就再響一次
                val ready = if (gate == 0L) at.isAfter(now.minusMinutes(90)) else gate <= ms + 5_000
                if (ready && dao.getById(id) == null) { post(c, r, at, hide); box.edit().putLong(id, Long.MAX_VALUE).apply() }
            }
            // 響過的一次性提醒，隔兩天自己收走
            if (r.tag == "once" && runCatching { LocalDate.parse(r.d("date")) }.getOrNull()?.isBefore(now.toLocalDate().minusDays(1)) == true) dao.delete(r)
        }
        ring(c, now)
    }

    /** 日曆上剛到時間的事。同一天同一件只叫一次。 */
    private suspend fun ring(c: Context, now: LocalDateTime) = bells(c).filter { !it.at.isAfter(now) && it.at.isAfter(now.minusMinutes(90)) }.forEach { b ->
        val day = b.day.toString()
        if (!CareMemo.alreadyNotified(c, day, b.ev.id)) { LifaNotifications.postCare(c, b.ev); CareMemo.markNotified(c, day, b.ev.id) }
    }

    private fun post(c: Context, r: RecordEntity, at: LocalDateTime, hide: Boolean) {
        val id = ID_BASE + (r.id.hashCode() and 0x1FF)
        val visit = r.tag == "visit"
        val quiet = visit || r.tag in PINGS
        val key = logId(r, at)
        val b = NotificationCompat.Builder(c, CH).setSmallIcon(R.drawable.ic_stat_lifa).setAutoCancel(true).setOnlyAlertOnce(true).setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentTitle(app.everley.lifaos.ui.i18n.Lang.t(if (hide) "Lifa" else if (visit) "回診提醒" else r.title))
            .setContentText(app.everley.lifaos.ui.i18n.Lang.t(if (hide) "有一件小事要記得" else if (visit) "${if (r.d("date") == at.toLocalDate().toString()) "今天" else "明天"} ${r.d("times")}　${r.title}" else r.body.ifBlank { "時間到了" }))
            .setVisibility(if (hide) NotificationCompat.VISIBILITY_SECRET else NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(LifaNotifications.openApp(c, LifaNotifications.ACTION_AFFIRMATION, route = when (r.tag) { "exam" -> "academy/exam"; "hw" -> "academy/work"; "big" -> "calendar"; "due" -> "bounty"; "bill" -> "wallet"; "paper" -> "papers"; "bday" -> "people/friends"; "class" -> "academy"; "sale" -> "atelier/sell"; "digest" -> "today"; else -> "remind" }, requestCode = id))
        if (!quiet) {
            b.addAction(0, "記好了", LifaNotifications.actionIntent(c, NotificationActionReceiver.ACTION_REMIND_DONE, id, mapOf(NotificationActionReceiver.EXTRA_ID to key), id))
            b.addAction(0, "晚點再說", LifaNotifications.actionIntent(c, NotificationActionReceiver.ACTION_REMIND_LATER, id + 1000, mapOf(NotificationActionReceiver.EXTRA_ID to key), id))
        }
        LifaNotifications.notify(c, id, b, Cue.R_PILL, (if (hide) "Lifa" else if (visit) "回診提醒" else "提醒") to (if (hide) "有一件小事要記得" else r.title))
    }

    suspend fun done(repo: LifaRepository, key: String) {
        val rid = key.removePrefix("md_").substringBeforeLast('_').substringBeforeLast('_')
        val r = repo.database.recordDao().getById(rid)
        if (r?.tag == "once") repo.save(r.copy(state = "off"))
        repo.save(RecordEntity(key, Rec.CARE, title = r?.title.orEmpty(), refId = rid, tag = if (r?.tag == "med") "med" else "remind", at = TimeUtil.nowIso()))
    }

    /** 茶話的消息：白天才說、一天最多兩則，預設不寫內容。 */
    suspend fun tea(c: Context) {
        val k = LifaApp.container(c)
        val h = LocalTime.now().hour
        if (h < 10 || h >= 22) return
        val box = c.getSharedPreferences("lifa_nav", Context.MODE_PRIVATE)
        val today = TimeUtil.todayKey()
        val n = if (box.getString("tea_day", "") == today) box.getInt("tea_n", 0) else 0
        if (n >= 2) return
        val text = with(app.everley.lifaos.data.repository.TeaNotice) { k.repository.next() } ?: return
        channels(c)
        val hide = k.prefs.current().privateNotify
        val b = NotificationCompat.Builder(c, CH_TEA).setSmallIcon(R.drawable.ic_stat_lifa).setAutoCancel(true)
            .setContentTitle(app.everley.lifaos.ui.i18n.Lang.t(if (hide) "Lifa" else "茶話")).setContentText(app.everley.lifaos.ui.i18n.Lang.t(if (hide) "有一封信" else text))
            .setVisibility(if (hide) NotificationCompat.VISIBILITY_SECRET else NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(LifaNotifications.openApp(c, LifaNotifications.ACTION_AFFIRMATION, route = "tea", requestCode = ID_TEA))
        LifaNotifications.notify(c, ID_TEA, b, Cue.R_HER)
        box.edit().putString("tea_day", today).putInt("tea_n", n + 1).apply()
    }
}

class RemindReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val pending = goAsync()
        LifaApp.container(app).appScope.launch { try { Reminders.fire(app); Reminders.reschedule(app) } finally { pending.finish() } }
    }
}
