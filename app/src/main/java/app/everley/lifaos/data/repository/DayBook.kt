// File: app/src/main/java/app/everley/lifaos/data/repository/DayBook.kt
package app.everley.lifaos.data.repository

import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * 今天的事件簿。不另外存一份：每次都從各個系統自己的紀錄讀出來，
 * 所以以前的日子也查得到，改了或刪了哪一筆，這裡也會跟著對。
 */
object DayBook {
    class Raw(
        val records: List<RecordEntity>, val quests: List<QuestEntity>, val tarot: List<TarotReadingEntity>, val bounties: List<BountyEntity>, val focus: List<FocusLogEntity>,
        val forcing: List<ForcingSessionEntity>, val duo: List<DuoJournalEntity>, val shift: List<ShiftLogEntity>, val tk: List<TkLogEntity>, val petcare: List<PetCareLogEntity>, val selfcare: List<SelfCareLogEntity>,
        val journals: List<JournalEntity>, val txs: List<TransactionEntity>, val manifest: List<ManifestLogEntity>, val posts: List<SocialPostEntity>, val cardName: (String) -> String = { it }, val bookName: (String) -> String = { it },
    )

    fun build(r: Raw, from: LocalDate, to: LocalDate): List<Deed> {
        val out = ArrayList<Deed>(256)
        fun t(iso: String): LocalDateTime? = TimeUtil.parse(iso)?.atZone(TimeUtil.zone)?.toLocalDateTime()?.takeIf { it.toLocalDate() in from..to }
        fun put(iso: String, k: DeedKind, title: String, route: String = k.route, ref: String = "", num: Double = 0.0) { t(iso)?.let { out += Deed(it, k, title, route, ref, num) } }
        for (x in r.records) when (x.kind) {
            Rec.READ -> put(x.at, DeedKind.READ, "讀了《${r.bookName(x.refId)}》" + if (x.num > 0) "${x.num.toInt()} 分鐘" else "", "books/${x.refId}", x.refId, x.num)
            Rec.QUOTE, "bk_mark" -> put(x.at, DeedKind.READ, "抄了《${r.bookName(x.refId)}》的一句", "books/${x.refId}", x.refId)
            "ed_done", "en_done" -> put(x.at, DeedKind.WORD, "練了英文", ref = x.id)
            "word_day" -> t(x.at)?.let { out += Deed(it, DeedKind.WORD, "複習了 ${x.num.toInt()} 個字", num = x.num) }
            "en_write" -> put(x.at, DeedKind.WORD, "寫了一段英文", "vocab/write"); "en_talk" -> put(x.at, DeedKind.WORD, "說了一段英文", "vocab/talk"); Rec.OCEN -> put(x.at, DeedKind.WORD, "寫了 OC 英文")
            "tarot_read" -> put(x.at, DeedKind.TAROT, x.title.ifBlank { "排了一個牌陣" }, "tarot/log", x.id)
            "spelllog" -> put(x.at, DeedKind.SPELL, "做了「${x.title}」", "witch/book", x.id)
            "tulpa_reply", "tulpa_session" -> put(x.at, DeedKind.TULPA, x.title.ifBlank { "和她待了一會兒" }, "tulpa", x.id, x.num)
            HerRec.DATE -> if (x.state == "done") put(x.until, DeedKind.TULPA, "和她${x.title}", "tea", x.id, x.num2)
            HerRec.CALL -> if (x.state == "done") put(x.at, DeedKind.TULPA, "和她講電話", "tea/chat", x.id, x.num / 60)
            "trpg_turn" -> Unit
            "trpg_log" -> put(x.at, DeedKind.TRPG, x.title.ifBlank { "跑了一場" }, "dice/camp/${x.refId}", x.refId)
            "dice_solo" -> put(x.at, DeedKind.TRPG, "一個人冒險", "dice/solo")
            "oc_talk", "oc_look", "ocline", "oc_past" -> put(x.at, DeedKind.OC, x.title.ifBlank { "寫了一點 OC" }, "oc", x.refId); "oc_wiki" -> put(x.at, DeedKind.OC, "寫了世界觀「${x.title}」", "oc/world", x.id)
            Rec.ARTWORK -> put(x.at, DeedKind.ART, if (x.title.isBlank()) "畫完一張圖" else "畫完《${x.title}》", "art/${x.id}", x.id)
            "worklog" -> put(x.at, DeedKind.JOB, "畫委託 ${x.num.toInt()} 分鐘", "bounty", x.refId, x.num); Rec.SOCIALPOST -> put(x.at, DeedKind.JOB, "發了一則貼文")
            Rec.CORNER -> put(x.at, DeedKind.HOME, "整理了${x.title.ifBlank { "一個角落" }}"); Rec.REPAIR -> if (x.state == "done") put(x.until.ifBlank { x.at }, DeedKind.HOME, "修好了${x.title}")
            Rec.PETREC -> if (x.tag != "chore") put(x.at, DeedKind.PET, x.title.ifBlank { "記了毛孩的事" })
            MEAL -> put(x.at, DeedKind.CARE, "記下一餐：" + x.title, "food/meal", x.id)
            "trip" -> put(x.at, DeedKind.OUT, "去了${x.title}", "outing", x.id, x.num); Rec.SOCIALCOST -> if (x.state == "done") put(x.until, DeedKind.PEOPLE, x.title.ifBlank { "見了人" }, "people", x.id, x.num2)
            Rec.REPLYLATER -> if (x.state == "done") put(x.until, DeedKind.PEOPLE, "回了${x.title}", "people/later")
            "meet" -> put(x.at, DeedKind.PEOPLE, "和${x.title}見面", "people/friends", x.refId, x.num)
            Rec.EVIDENCE -> put(x.at, DeedKind.MAGIC, x.title.ifBlank { "收了一個證據" }, "evidence"); "sats" -> put(x.at, DeedKind.MAGIC, "做了睡前流程", "sats")
            "nb_page" -> put(x.updatedAt, DeedKind.NOTE, if (x.title.isBlank()) "寫了筆記" else "寫了「${x.title}」", "notes")
            "dream" -> put(x.at, DeedKind.NOTE, "記了一個夢", "sanctuary")
            Rec.CARE -> put(x.at, DeedKind.CARE, x.title.ifBlank { if (x.tag == "med") "吃了藥" else "照顧了自己" }, ref = x.tag)
            Rec.SLEEP -> put(x.at, DeedKind.SLEEP, "睡了 %.1f 小時".format(x.num), num = x.num)
            Rec.ACHE -> put(x.at, DeedKind.ACHE, x.title.ifBlank { x.d("where") }.ifBlank { "不太舒服" })
            "ac_lesson" -> if (x.state == "done") put(x.at, DeedKind.CLASS, "上完《${x.title}》", "academy/lesson-${x.refId}", x.refId)
            "ac_class" -> if (x.state == "done" && r.records.none { it.id == "al_${x.refId}" && it.at.take(10) == x.at.take(10) }) put(x.at, DeedKind.CLASS, "又上了一次《${x.title}》", "academy/lesson-${x.refId}", x.refId)
            Alm.KIND -> if (x.state == "done") put(x.d("doneAt").ifBlank { x.updatedAt.ifBlank { x.at } }, DeedKind.CLASS, "和霖蘅：${Almanac.of(x.id.removePrefix("alm_"))?.zh ?: "年曆的一天"}", "almanac/${x.id.removePrefix("alm_")}", x.id)
            Desk.DRAW -> if (x.state == "done") put(x.at, DeedKind.QUEST, "小籤：${x.title}", "tiny")
            PRACTICE_NOTE -> put(x.at, DeedKind.CLASS, "做了一次練習：" + x.title, "academy/lesson-" + x.refId, x.id)
            Desk.RECALL -> put(x.at, DeedKind.CLASS, "合上課本，寫出「${x.title}」", "academy/mine", x.id)
            ThemeWeek.KIND -> put(x.updatedAt.ifBlank { x.at }, DeedKind.CLASS, "專題週做了一小塊", "academy/week", x.id)
            Media.KIND -> if (x.state == "done") put(x.d("doneAt").ifBlank { x.updatedAt.ifBlank { x.at } }, DeedKind.CLASS, "看完《${x.title}》", "academy/videos", x.id)
            "of_rev" -> put(x.at, DeedKind.JOB, "改了一次：${x.title}", "bounty", x.refId)
            "ac_credit" -> put(x.at, DeedKind.CLASS, "修完「${x.title}」，一學分", "academy/transcript", x.id)
            DEED -> put(x.at, runCatching { DeedKind.valueOf(x.tag) }.getOrDefault(DeedKind.NOTE), x.title, x.refId.ifBlank { "today/page" }, x.id, x.num)
            "ac_exam" -> put(x.at, DeedKind.CLASS, "考完${x.title}", "academy/exam", x.id, x.num); "ac_talk" -> put(x.at, DeedKind.WORD, "用英文自言自語 ${x.num.toInt()} 秒", "academy/lab", x.id)
            "ac_work" -> put(x.at, DeedKind.CLASS, "交了作業「${x.title}」", "academy/works", x.id); "ac_club" -> put(x.at, DeedKind.CLASS, "社團：${x.title}", "academy")
            "st_day" -> if (x.d("stop").isNotBlank()) put(x.d("stop"), DeedKind.STUDIO, "工作室收工，做了 %.1f 小時".format(x.num / 60), "atelier", x.id, x.num)
            "st_review" -> put(x.at, DeedKind.STUDIO, "做了${x.title}", "atelier/review", x.id)
            Rec.CRAVE -> put(x.at, DeedKind.BOAT, "上了小船")
        }
        r.quests.forEach { q -> if (q.doneAt.isNotBlank()) put(q.doneAt, DeedKind.QUEST, q.title, ref = q.skillId) }
        // 牌陣會同時留一筆 tarot_read，同一分鐘的單張就不重複寫
        val spreads = out.filter { it.kind == DeedKind.TAROT }.map { it.at.withSecond(0) }.toSet()
        r.tarot.forEach { x -> t(x.at)?.let { if (it.withSecond(0) !in spreads) out += Deed(it, DeedKind.TAROT, "抽到${r.cardName(x.cardId)}${if (x.reversed) "（逆位）" else ""}", "tarot/log", x.cardId) } }
        r.bounties.forEach { if (it.sealedAt.isNotBlank()) put(it.sealedAt, DeedKind.JOB, "交件：${it.title}", "bounty", it.id) }
        r.focus.forEach { put(it.at, DeedKind.FOCUS, "專注 ${it.minutes} 分鐘" + (Subject.plain(it.questId)?.let { s -> "・" + s.zh } ?: ""), num = it.minutes.toDouble()) }
        r.forcing.forEach { put(it.at, DeedKind.TULPA, "陪伴練習 ${it.minutes} 分鐘", num = it.minutes.toDouble()) }
        r.duo.forEach { put(it.at, DeedKind.TULPA, "寫了雙人日記") }
        r.shift.forEach { put(it.at, DeedKind.MAGIC, "Shifting 練習 ${it.minutes} 分鐘", "shifting", num = it.minutes.toDouble()) }
        r.tk.forEach { put(it.at, DeedKind.MAGIC, "念力練習 ${it.minutes} 分鐘", "telekinesis") }
        r.manifest.forEach { put(it.at, DeedKind.MAGIC, "寫進現實：${it.label}", "override") }
        r.petcare.forEach { put(it.at, DeedKind.PET, it.act.ifBlank { "照顧了毛孩" }) }
        r.selfcare.forEach { put(it.at, DeedKind.CARE, "照顧了自己") }
        r.journals.forEach { put(it.at, DeedKind.MOOD, it.mood, num = it.moodLevel.toDouble()) }
        r.txs.forEach { if (it.type == TxType.EXPENSE) put(it.at, DeedKind.MONEY, it.note.ifBlank { it.category }.ifBlank { "花了一筆" }, num = it.amount.toDouble()) }
        r.posts.forEach { if (it.author == TeaWho.ME && it.state == TeaState.LIVE) put(it.at, DeedKind.TEA, if (it.kind == "story") "發了限動" else "發了貼文", "tea/post/${it.id}") }
        return out.sortedBy { it.at }
    }
}

/** 沒有自己紀錄的小事（回信、和居民聊天、儀式、練錯題）留一筆在這裡，事件簿才看得到。[key] 相同的一天只留一筆 */
const val DEED = "deed"
suspend fun LifaRepository.deed(kind: DeedKind, title: String, route: String, key: String = "", num: Double = 0.0) { val now = TimeUtil.nowIso(); db.recordDao().upsert(RecordEntity(if (key.isBlank()) TimeUtil.newId("dd") else "dd_${TimeUtil.todayKey()}_$key", DEED, title, refId = route, tag = kind.name, num = num, at = now, updatedAt = now)) }

/** 某一段日子發生過的事，早的在前面。 */
suspend fun LifaRepository.dayBook(from: LocalDate, to: LocalDate = TimeUtil.today()): List<Deed> {
    val d = db
    val cards = d.tarotCardDao().getAll().associate { it.id to it.name }; val books = d.bookDao().getAll().associate { it.id to it.title }
    return DayBook.build(
        DayBook.Raw(
            d.recordDao().getLight(), d.questDao().getAll(), d.tarotReadingDao().getAll(), d.bountyDao().getAll(), d.focusLogDao().getAll(), d.forcingSessionDao().getAll(), d.duoJournalDao().getAll(), d.shiftLogDao().getAll(), d.tkLogDao().getAll(),
            d.petCareLogDao().getAll(), d.selfCareLogDao().getAll(), d.journalDao().getAll(), d.transactionDao().getAll(), d.manifestLogDao().getAll(), d.socialPostDao().getAll(), { cards[it] ?: "一張牌" }, { books[it] ?: "一本書" },
        ), from, to,
    )
}
