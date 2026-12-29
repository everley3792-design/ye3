// File: app/src/main/java/app/everley/lifaos/data/repository/RepoToday.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.BountyEntity
import app.everley.lifaos.data.local.entity.BountyStage
import app.everley.lifaos.data.local.entity.CalendarEventEntity
import app.everley.lifaos.data.local.entity.JournalEntity
import app.everley.lifaos.data.local.entity.QuestEntity
import app.everley.lifaos.data.local.entity.QuestStatus
import app.everley.lifaos.data.local.entity.QuestTier
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.TeaState
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.util.TimeUtil
import app.everley.lifaos.worker.Reminders
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** 「今天」裡的一件事是從哪裡來的。 */
enum class DayKind { EVENT, MED, VISIT, CHORES, QUEST, TODO, DUE, BILL, STOCK, FEED, HER, ROUTINE, GOAL, PAPER, BDAY, CLASS, STUDIO }

data class DayItem(
    val key: String, val kind: DayKind, val ref: String, val icon: String, val title: String, val sub: String = "",
    /** 幾點；沒寫就是今天什麼時候都可以 */ val at: LocalTime? = null, val done: Boolean = false,
    /** 右邊按鈕寫什麼；空白就是一個打勾的圈 */ val act: String = "",
    /** 點字會去哪一頁 */ val route: String = "",
    /** 要做好幾次的：1/3 */ val count: String = "",
    /** 每天、每週都會來的那種 */ val often: Boolean = false,
) {
    /** 可以直接在這裡打勾的 */
    val tick: Boolean get() = act.isBlank() || kind == DayKind.CHORES
    /** 可以說「改天」的 */
    val movable: Boolean get() = !done && (kind == DayKind.QUEST || kind == DayKind.TODO || kind == DayKind.EVENT || kind == DayKind.ROUTINE)
}

/** 把一天排成一條：做好的在上面，現在可以做的在中間，晚一點的在下面。純計算。 */
object DayMath {
    const val SLOTS = 3
    /** 沒做的小事最多跟著你幾天，再久就安靜地放回籃子 */
    const val KEEP_DAYS = 3L

    fun day(r: RecordEntity): LocalDate? = runCatching { LocalDate.parse(r.d("day")) }.getOrNull()
    private fun time(s: String): LocalTime? = runCatching { LocalTime.parse(s.trim().padStart(5, '0')) }.getOrNull()

    /** 今天的三件：前一晚先放好的優先，再來是照電量推薦的。做掉幾件，就少排幾件。 */
    fun three(quests: List<QuestEntity>, locks: Set<String>, energy: EnergyMode, plan: RecordEntity?): List<QuestEntity> {
        val today = TimeUtil.todayKey()
        val picked = plan?.d("q").orEmpty().split(',').filter { it.isNotBlank() }
        val free = quests.filter { it.status == QuestStatus.OPEN && !it.hidden && it.id !in locks }
        val doneToday = quests.count { it.status == QuestStatus.DONE && it.doneAt.startsWith(today) && (it.tier == QuestTier.DAILY || it.id in picked) }
        val slots = (SLOTS - doneToday).coerceAtLeast(0)
        val first = picked.mapNotNull { id -> free.firstOrNull { it.id == id } }
        val daily = free.filter { it.tier == QuestTier.DAILY && it.id !in picked }
        val rec = GameMath.recommended(daily, energy, 3)
        val rest = rec + (daily - rec.toSet())
        val skip = plan?.d("skip")?.toIntOrNull() ?: 0
        val at = if (rest.isEmpty()) 0 else Math.floorMod(skip, rest.size)
        return (first + rest.drop(at) + rest.take(at)).take(slots)
    }

    fun eventIcon(e: CalendarEventEntity): String = when (e.kind) { "pet" -> "paw"; "care" -> "lotus"; "commission" -> "brush"; "social" -> "chat"; "moon" -> "moon"; else -> "calendar" }

    @Suppress("LongParameterList")
    fun build(
        now: LocalDateTime, events: List<CalendarEventEntity>, reminds: List<RecordEntity>, cares: Set<String>, chores: List<RecordEntity>, quests: List<QuestEntity>, locks: Set<String>, energy: EnergyMode,
        plan: RecordEntity?, todos: List<RecordEntity>, bounties: List<BountyEntity>, feeds: List<RecordEntity>, waiting: Int, cells: Map<String, String> = emptyMap(),
        bills: List<RecordEntity> = emptyList(), logs: List<RecordEntity> = emptyList(), drawers: List<RecordEntity> = emptyList(), extra: List<DayItem> = emptyList(),
    ): List<DayItem> {
        val night = if (now.hour < 5) now.toLocalDate().minusDays(1) else now.toLocalDate()
        val out = ArrayList<DayItem>()
        events.filter { GameMath.isDueOn(it, now.toLocalDate()) }.forEach { e ->
            out += DayItem("ev:${e.id}", DayKind.EVENT, e.id, eventIcon(e), e.title, listOf(if (e.endTime.isNotBlank()) "到 ${e.endTime}" else "", e.note).filter { it.isNotBlank() }.joinToString("・"), if (e.allDay) null else time(e.time), e.lastDoneDate == now.toLocalDate().toString(), route = "calendar", often = e.repeatDays != 0)
        }
        // 毛孩的驅蟲、打針過了幾天還沒做：一直留在這裡，不會因為過了那天就不見
        events.filter { it.kind == "pet" && (it.repeatDays == 0 || it.repeatDays < 0 || it.repeatDays >= 7) && !GameMath.isDueOn(it, now.toLocalDate()) }.forEach { e ->
            val back = (1L..21L).firstOrNull { GameMath.isDueOn(e, now.toLocalDate().minusDays(it)) } ?: return@forEach
            if (e.lastDoneDate == now.toLocalDate().toString()) out += DayItem("ev:${e.id}", DayKind.EVENT, e.id, "paw", e.title, done = true, route = "calendar")
            else if (e.lastDoneDate < now.toLocalDate().minusDays(back).toString()) out += DayItem("ev:${e.id}", DayKind.EVENT, e.id, "paw", e.title, "$back 天前到的，這幾天找時間", route = "calendar")
        }
        reminds.filter { it.tag != "visit" }.forEach { r ->
            Reminders.awake(r, night).forEach { at -> val k = Reminders.logId(r, at); out += DayItem("md:$k", DayKind.MED, k, if (r.tag == "med") "pill" else "bell", r.title, r.body, at.toLocalTime(), k in cares, route = "remind") }
        }
        reminds.filter { it.tag == "visit" && it.state != "off" && it.d("date") == now.toLocalDate().toString() }.forEach { r ->
            out += DayItem("vs:${r.id}", DayKind.VISIT, r.id, "calendar", "回診：${r.title}", r.body, time(r.d("times").substringBefore(',')), act = "看看", route = "remind")
        }
        if (chores.isNotEmpty()) {
            val left = chores.filter { it.d("day") != night.toString() }
            val names = (left.ifEmpty { chores }).map { it.title.substringBefore('、') }
            out += DayItem("ch", DayKind.CHORES, "", "rabbit", "兔子：" + names.take(3).joinToString("、") { it.substringBefore('：') } + if (names.size > 3) "等 ${names.size} 件" else "", if (left.isNotEmpty() && left.size < chores.size) "已經做了 ${chores.size - left.size} 件" else "", done = left.isEmpty(), act = if (left.size > 1) "都做了" else "", route = "pets/today")
        }
        val today = now.toLocalDate().toString()
        val picked = plan?.d("q").orEmpty().split(',').toSet()
        three(quests, locks, energy, plan).forEach { q ->
            out += DayItem("q:${q.id}", DayKind.QUEST, q.id, "flag", q.title, if (q.durationMin > 0 && "分鐘" !in q.title) "${q.durationMin} 分鐘" else "", route = "guild", count = if (q.target > 1) "${q.progress}/${q.target}" else "")
        }
        quests.filter { it.status == QuestStatus.DONE && it.doneAt.startsWith(today) && (it.tier == QuestTier.DAILY || it.tier == QuestTier.LOW || it.id in picked) }.forEach { q -> out += DayItem("q:${q.id}", DayKind.QUEST, q.id, "flag", q.title, done = true, route = "guild") }
        todos.forEach { t ->
            val d = day(t) ?: return@forEach
            val fin = t.state == "done"
            if (if (fin) TimeUtil.nightOf(t.until) != night else d.isAfter(night) || d.isBefore(night.minusDays(KEEP_DAYS))) return@forEach
            out += DayItem("td:${t.id}", DayKind.TODO, t.id, t.tag.ifBlank { "check" }, t.title, cells[t.refId] ?: if (!fin && d.isBefore(night)) "${TimeUtil.daysBetween(d, night)} 天前放的" else "", time(t.d("time")), fin, route = if (t.refId.isNotBlank()) "override" else "")
        }
        bounties.filter { it.sealedAt.isBlank() && it.stage != BountyStage.POSTED && it.stage != BountyStage.DELIVERED && it.due.isNotBlank() }.forEach { b ->
            val n = runCatching { TimeUtil.daysBetween(now.toLocalDate(), LocalDate.parse(b.due.take(10))) }.getOrNull() ?: return@forEach
            if (n in -3..3) out += DayItem("bd:${b.id}", DayKind.DUE, b.id, "brush", "交稿：${b.title}", when { n > 1 -> "還有 $n 天"; n == 1L -> "明天"; n == 0L -> "就是今天"; else -> "晚了一點也沒關係，先說一聲就好" }, act = "看看", route = "bounty")
        }
        out += Drawers.today(drawers, now.toLocalDate(), night)
        val date = now.toLocalDate()
        bills.forEach { b ->
            val n = BillMath.days(b, date)
            if (BillMath.justPaid(b, date)) out += DayItem("bl:${b.id}", DayKind.BILL, b.id, b.tag.ifBlank { "mail" }, "繳${b.title}", done = true, route = "wallet")
            else if (BillMath.soon(b, date)) out += DayItem("bl:${b.id}", DayKind.BILL, b.id, b.tag.ifBlank { "mail" }, "繳${b.title}", listOf(if (b.num > 0) GameMath.formatNt(b.num.toLong()) else "", when { n > 1 -> "還有 $n 天"; n == 1L -> "明天"; n == 0L -> "今天"; else -> "過了 ${-n} 天，有空再繳" }).filter { it.isNotBlank() }.joinToString("・"), route = "wallet")
        }
        reminds.forEach { r ->
            val n = MedMath.days(r, logs, night) ?: return@forEach
            if (n <= MedMath.LOW) out += DayItem("st:${r.id}", DayKind.STOCK, r.id, "pill", if (n <= 0) "${r.title}今天就沒了" else "${r.title}還有 $n 天份", "記得去拿新的", act = "拿到了", route = "remind")
        }
        feeds.mapNotNull { f -> feedDays(f, now.toLocalDate())?.let { f to it } }.filter { it.second <= 3 }.forEach { (f, n) -> out += DayItem("fd:${f.id}", DayKind.FEED, f.id, "bag", "${f.title}快沒了", if (n <= 0) "今天要補" else "還能吃 $n 天", act = "看看", route = "pets/feed") }
        if (waiting > 0) out += DayItem("her", DayKind.HER, "", "fan", if (waiting == 1) "霖蘅寫了一則給你" else "霖蘅寫了 $waiting 則給你", act = "看看", route = "tea/feed+drafts")
        out += extra
        return sort(out, now.toLocalTime())
    }

    private val ORDER = listOf(DayKind.MED, DayKind.VISIT, DayKind.EVENT, DayKind.CHORES, DayKind.BDAY, DayKind.TODO, DayKind.STUDIO, DayKind.CLASS, DayKind.GOAL, DayKind.QUEST, DayKind.ROUTINE, DayKind.STOCK, DayKind.BILL, DayKind.PAPER, DayKind.DUE, DayKind.FEED, DayKind.HER)

    /** 半夜還沒睡：早上那些不要又排到「晚一點」 */
    private fun place(t: LocalTime, now: LocalTime) = if (now.hour < 5 && t.hour >= 5) t.toSecondOfDay() - 86_400 else if (now.hour >= 5 && t.hour < 5) t.toSecondOfDay() + 86_400 else t.toSecondOfDay()
    fun isLater(t: LocalTime, now: LocalTime): Boolean = place(t, now) > now.toSecondOfDay()

    /** 今天最要緊的三件。四節課算一件，兔子的事算一件；其他的都先收起來 */
    fun vital(open: List<DayItem>, now: LocalTime): List<DayItem> {
        val classes = open.filter { it.key.startsWith("ac:") }
        fun score(i: DayItem): Int = when {
            i.kind == DayKind.VISIT -> 100; i.kind == DayKind.MED && (i.at == null || !isLater(i.at, now.plusHours(1))) -> 96; i.key.startsWith("ac:") && i.title.startsWith("期") -> 95
            i.kind == DayKind.DUE && Regex("今天|明天|晚了").containsMatchIn(i.sub) -> 92; i.kind == DayKind.STUDIO && Regex("開標|結標").containsMatchIn(i.title) -> 90; i.key.startsWith("hw:") && Regex("今天|明天").containsMatchIn(i.sub) -> 86
            i.kind == DayKind.EVENT -> if (i.often) 30 else 82; i.kind == DayKind.BDAY -> 78; i.key.startsWith("alm:") && "生日" in i.title -> 50; i.key.startsWith("ac:") -> 74; i.kind == DayKind.TODO -> 66; i.kind == DayKind.CHORES -> 58; i.key.startsWith("alm:") -> 12; i.kind == DayKind.BILL && "今天" in i.sub -> 70; i.kind == DayKind.GOAL -> 40; i.kind == DayKind.QUEST -> 34; else -> 10
        }
        val one = open.filter { !it.key.startsWith("ac:") || it === classes.firstOrNull() }
        return one.sortedWith(compareByDescending<DayItem> { score(it) }.thenBy { it.at ?: LocalTime.MAX }).take(3).sortedBy { it.at?.let { t -> place(t, now) } ?: 0 }.map { i -> if (classes.size > 1 && i.key.startsWith("ac:")) i.copy(sub = listOf(i.sub, "之後還有 ${classes.size - 1} 節").filter { it.isNotBlank() }.joinToString("・")) else i }
    }

    /** 時間過了一個半小時以上的，收成一列；藥和回診不收 */
    fun past(i: DayItem, now: LocalTime): Boolean = !i.done && i.at != null && i.kind != DayKind.MED && i.kind != DayKind.VISIT && now.toSecondOfDay() - place(i.at, now) > 5400
    /** 做好的 → 現在可以做的（時間到了的先，再來是沒寫時間的）→ 晚一點的。 */
    fun sort(l: List<DayItem>, now: LocalTime): List<DayItem> {
        fun rank(t: LocalTime) = place(t, now)
        val n = now.toSecondOfDay()
        val done = l.filter { it.done }.sortedBy { it.at?.let(::rank) ?: Int.MIN_VALUE }
        val open = l.filter { !it.done }
        val (gone, due) = open.filter { it.at != null && rank(it.at) <= n }.sortedBy { rank(it.at!!) }.partition { past(it, now) }
        val free = open.filter { it.at == null }.sortedBy { ORDER.indexOf(it.kind) }
        val later = open.filter { it.at != null && rank(it.at) > n }.sortedBy { rank(it.at!!) }
        return done + due + free + later + gone
    }
}

/** 讀一次今天的全部（首頁、整頁的「今天」和桌面小工具用同一份）。 */
suspend fun LifaRepository.dayItems(now: LocalDateTime = LocalDateTime.now()): List<DayItem> {
    val rec = db.recordDao()
    val pets = rec.getKind(Rec.PETREC)
    val cares = rec.getKind(Rec.CARE)
    val tea = db.socialPostDao().getAll().count { it.state == TeaState.DRAFT } + db.socialMessageDao().getAll().count { it.author == TeaWho.HER && !it.seen }
    return DayMath.build(
        now, db.calendarEventDao().getAll(), rec.getKind(Rec.REMIND), cares.map { it.id }.toSet(), pets.mineChores(), db.questDao().getAll(), questLocks().keys, prefs.current().energy,
        rec.getById(planId(now.toLocalDate())), rec.getKind(Rec.TODO), db.bountyDao().getAll(), rec.getKind(Rec.FEED), tea, db.realityOverrideDao().getAll().associate { it.id to it.label },
        rec.getKind(Rec.BILL), cares, listOf(Rec.ROUTINE, Rec.GOAL, Rec.PAPER, Rec.FRIEND).flatMap { rec.getKind(it) }, campusToday(now.toLocalDate()) + studioToday(now.toLocalDate()) + wikiToday(now.toLocalDate()) + themeToday(now.toLocalDate()) + homeworkToday(now.toLocalDate()) + almanacToday(now.toLocalDate()) + deskToday(now.toLocalDate()),
    ).let { wetNote(it, app.everley.lifaos.net.SkyStore.now.value, now.toLocalDate()) }
}

fun planId(d: LocalDate) = "plan_$d"

/** 在「今天」打勾；再點一次是取消，不會扣回任何東西。回傳獎勵（取消時是 null）。 */
suspend fun LifaRepository.dayTick(item: DayItem): Gain? = when (item.kind) {
    DayKind.EVENT -> if (item.done) { db.calendarEventDao().getById(item.ref)?.let { db.calendarEventDao().upsert(it.copy(lastDoneDate = "", updatedAt = TimeUtil.nowIso())) }; null } else markEventDone(item.ref)
    DayKind.MED -> if (item.done) { db.recordDao().deleteById(item.ref); null } else { Reminders.done(this, item.ref); Gain() }
    DayKind.CHORES -> db.withTransaction {
        val g = Gain()
        val night = TimeUtil.nightDay().toString()
        db.recordDao().getKind(Rec.PETREC).mineChores().filter { it.d("day") != night }.forEach { c -> petChore(c.id, "我",true,night)?.let { x -> g.bells += x.bells; g.stickers += x.stickers } }
        g
    }
    DayKind.QUEST -> if (item.done) { undoQuest(item.ref); null } else when (val o = completeQuest(item.ref)) { is QuestOutcome.Completed -> o.gain; is QuestOutcome.Progressed -> o.gain; else -> null }
    DayKind.TODO -> todoDone(item.ref)
    DayKind.BILL -> { billPay(item.ref); null }
    DayKind.ROUTINE -> routineDone(item.ref)
    DayKind.GOAL -> goalStep(item.ref)
    DayKind.CLASS -> attend(item.ref)
    else -> null
}

/** 改天：行程往後一天、小事明天再出現、任務放回籃子。 */
suspend fun LifaRepository.dayLater(item: DayItem) = db.withTransaction {
    val now = TimeUtil.nowIso()
    when (item.kind) {
        DayKind.QUEST -> setQuestStatus(item.ref, QuestStatus.LATER)
        DayKind.ROUTINE -> db.recordDao().getById(item.ref)?.let { db.recordDao().upsert(it.with("next" to TimeUtil.nightDay().plusDays(1).toString()).copy(updatedAt = now)) }
        DayKind.TODO -> db.recordDao().getById(item.ref)?.let { db.recordDao().upsert(it.with("day" to TimeUtil.nightDay().plusDays(1).toString()).copy(updatedAt = now)) }
        // 會重複的行程只跳過這一次；單次的挪到明天
        DayKind.EVENT -> db.calendarEventDao().getById(item.ref)?.let { e ->
            db.calendarEventDao().upsert(if (e.repeatDays != 0) e.copy(lastDoneDate = TimeUtil.todayKey(), updatedAt = now) else e.copy(date = TimeUtil.today().plusDays(1).toString(), lastDoneDate = "", updatedAt = now))
        }
        else -> Unit
    }
}

// ───────────────────────────── 順手的小事 ─────────────────────────────

suspend fun LifaRepository.todoAdd(title: String, icon: String = "check", day: LocalDate = TimeUtil.nightDay(), time: String = "", refId: String = ""): RecordEntity = db.withTransaction {
    val now = TimeUtil.nowIso()
    val clean=title.trim().take(60).ifBlank{"一件小事"}; if(refId.isNotBlank())db.recordDao().getKind(Rec.TODO).firstOrNull{it.refId==refId&&it.d("day")==day.toString()&&it.title==clean}?.let{return@withTransaction it}
    val r = RecordEntity(TimeUtil.newId("td"), Rec.TODO, title = clean, tag = icon, refId = refId, at = now, updatedAt = now, data = mapOf("day" to day.toString(), "time" to time))
    db.recordDao().upsert(r)
    r
}

/** 做完一件小事；再點一次是取消。 */
suspend fun LifaRepository.todoDone(id: String): Gain? = db.withTransaction {
    val r = db.recordDao().getById(id) ?: return@withTransaction null
    val now = TimeUtil.nowIso()
    if (r.state == "done") { db.recordDao().upsert(r.copy(state = "", until = "", updatedAt = now)); return@withTransaction null }
    val g = Gain()
    db.recordDao().upsert(r.with("paid" to "1").copy(state = "done", until = now, updatedAt = now))
    if (r.d("paid") != "1") {
        storePlayer(stamp(award(loadPlayer(), loadRules(), 30, 0, g, raw = true), g).bump("todosDone"))
        val skill=when{r.refId.startsWith("ad_")->"sk_write";r.refId.startsWith("sl") -> "sk_witch";r.refId.isNotBlank()->"sk_manifest";else->"sk_home"};skillGain(skill,if(r.refId.isBlank())4 else 8,r.title,g)
    }
    g
}

// ───────────────────────────── 前一晚先放好三件 ─────────────────────────────

suspend fun LifaRepository.planSet(day: LocalDate, ids: List<String>) {
    val r = db.recordDao().getById(planId(day)) ?: RecordEntity(planId(day), Rec.PLAN, tag = day.toString(), at = TimeUtil.nowIso())
    db.recordDao().upsert(r.with("q" to ids.joinToString(",")).copy(updatedAt = TimeUtil.nowIso()))
}

/** 今天三件「換一批」：記著換過幾件，任務公會、首頁和小工具看到的是同一批。 */
suspend fun LifaRepository.planSkip(n: Int) {
    val d = TimeUtil.today()
    val r = db.recordDao().getById(planId(d)) ?: RecordEntity(planId(d), Rec.PLAN, tag = d.toString(), at = TimeUtil.nowIso())
    db.recordDao().upsert(r.with("q" to "", "skip" to ((r.d("skip").toIntOrNull() ?: 0) + n).toString()).copy(updatedAt = TimeUtil.nowIso()))
}

/** 晚上收尾：明天先放哪幾件。任務記在計畫裡，順手的小事直接挪到明天。 */
suspend fun LifaRepository.planTomorrow(quests: List<String>, todos: List<String>, fresh: List<String>) = db.withTransaction {
    val d = TimeUtil.nightDay().plusDays(1)
    planSet(d, quests)
    todos.forEach { id -> db.recordDao().getById(id)?.let { db.recordDao().upsert(it.with("day" to d.toString()).copy(updatedAt = TimeUtil.nowIso())) } }
    fresh.filter { it.isNotBlank() }.forEach { todoAdd(it, day = d) }
}

// ───────────────────────────── 心情、電量、睡眠一次記好 ─────────────────────────────

/** 心情：一天可以記好幾次。日曆那天還沒有貼紙的話，順便貼一張。 */
suspend fun LifaRepository.moodNow(mood: String, level: Int) = db.withTransaction {
    val now = TimeUtil.nowIso()
    db.journalDao().upsert(JournalEntity(id = TimeUtil.newId("jn"), at = now, mood = mood, moodLevel = level, genderFlow = loadPlayer().genderImageId.ifBlank { "neutral" }, updatedAt = now))
    val d = TimeUtil.nightDay().toString()
    if (db.moodStickerDao().getAll().none { it.id == d }) setMoodSticker(d, when (level) { 1 -> "rainy"; 2 -> "sunny"; 3 -> "rainbow"; else -> "storm" })
}
