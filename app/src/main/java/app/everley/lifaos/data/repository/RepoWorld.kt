// File: app/src/main/java/app/everley/lifaos/data/repository/RepoWorld.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min

/*
 * 世界與靈境流程：心靈遠征、神秘信箱、現實覆寫、肯定語、塔羅、單字卡、自我照顧、練習紀錄、
 * 稱號、社交電量、日曆照護、吟遊詩人。
 */

// ───────────────────────────── 心靈遠征 ─────────────────────────────

suspend fun LifaRepository.sendExpedition(locationId: String, unitType: String, unitId: String, unitName: String): ExpeditionOutcome =
    db.withTransaction {
        val loc = db.expeditionLocationDao().getById(locationId) ?: return@withTransaction ExpeditionOutcome.NotFound
        val active = db.expeditionRunDao().getActive()
        if (active.any { it.unitType == unitType && it.unitId == unitId }) return@withTransaction ExpeditionOutcome.Busy(unitName)
        if (active.any { it.locationId == loc.id }) return@withTransaction ExpeditionOutcome.Busy(loc.name)
        val now = TimeUtil.nowIso()
        // v6：「輕裝旅人」「清醒夢」被動與輕便遠行背包縮短遠征時間（最多 60%）
        val pct = (Links.perkSum(db.lifeSkillDao().getAll(), "expSpeed") + buffUse("expSpeed")).coerceAtMost(60.0)
        val minutes = (loc.minutes.coerceAtLeast(1) * (1 - pct / 100.0)).toLong().coerceAtLeast(1)
        val run = ExpeditionRunEntity(
            TimeUtil.newId("er"), loc.id, unitType, unitId, unitName, now,
            TimeUtil.isoPlusMinutes(minutes), RunState.AWAY, emptyList(), now,
        )
        db.expeditionRunDao().upsert(run)
        ExpeditionOutcome.Sent(run)
    }

/** 把時間到的遠征標成「回來了」，回傳這次剛回來的（給通知用）。 */
suspend fun LifaRepository.tickExpeditions(): List<ExpeditionRunEntity> = db.withTransaction {
    val ready = db.expeditionRunDao().getActive().filter { it.state == RunState.AWAY && TimeUtil.isPast(it.endAt) }
    ready.forEach { db.expeditionRunDao().upsert(it.copy(state = RunState.READY, updatedAt = TimeUtil.nowIso())) }
    ready
}

suspend fun LifaRepository.recallExpedition(runId: String) {
    val run = db.expeditionRunDao().getById(runId) ?: return
    if (run.state != RunState.AWAY) return
    db.expeditionRunDao().upsert(run.copy(state = RunState.RECALLED, updatedAt = TimeUtil.nowIso()))
}

suspend fun LifaRepository.claimExpedition(runId: String): ExpeditionOutcome = db.withTransaction {
    val run0 = db.expeditionRunDao().getById(runId) ?: return@withTransaction ExpeditionOutcome.NotFound
    val run = if (run0.state == RunState.AWAY && TimeUtil.isPast(run0.endAt)) run0.copy(state = RunState.READY) else run0
    if (run.state != RunState.READY) return@withTransaction ExpeditionOutcome.NotReady
    val loc = db.expeditionLocationDao().getById(run.locationId)
    val r = loadRules()
    val loot = mutableListOf<String>()
    val now = TimeUtil.nowIso()
    val npc = if (run.unitType == "tulpa") db.mailNpcDao().getAll().firstOrNull { it.tulpaId == run.unitId } else null
    if (loc != null) {
        if (loc.postcards.isNotEmpty()) {
            val text = loc.postcards.random(random)
            db.mailLetterDao().upsert(
                MailLetterEntity(TimeUtil.newId("ml"), npc?.id ?: "", run.unitName, "postcard", "${run.unitName} 的明信片（${loc.name}）", text, now, false, "", now),
            )
            loot += "一張明信片"
        }
        if (loc.ocPrompts.isNotEmpty() && random.nextDouble() < 0.7) {
            val prompt = loc.ocPrompts.random(random)
            db.ocIdeaDao().upsert(OcIdeaEntity(TimeUtil.newId("oi"), prompt, "expedition", "來自遠征「${loc.name}」的靈感題", false, now, now))
            loot += "OC 靈感題：$prompt"
        }
        if (loc.words.isNotEmpty() && random.nextDouble() < 0.6) {
            val spec = loc.words.random(random)
            val card = addWordCard(spec, "expedition")
            if (card != null) {
                val parts = spec.split('|')
                db.mailLetterDao().upsert(
                    MailLetterEntity(TimeUtil.newId("ml"), npc?.id ?: "", run.unitName, "word", "英文單字卡：${card.word}", parts.joinToString("\n"), now, false, "", now),
                )
                skillGain("sk_lang", 10, "遠征單字卡", null)
                loot += "單字卡：${card.word}"
            }
        }
        if (loc.fragmentId.isNotBlank() && random.nextDouble() * 100 < loc.fragChance * r.dropMult) {
            val lo = min(loc.fragMin, loc.fragMax).coerceAtLeast(1)
            val hi = max(loc.fragMin, loc.fragMax).coerceAtLeast(lo)
            val qty = random.nextInt(lo, hi + 1)
            grantFragment(loc.fragmentId, qty, null)?.let { loot += "${it.name} ×$qty" }
        }
        // v6：「夢境口袋」「雙語旅人」被動與伴手禮袋：多帶回素材；地點綁定的技能也會成長
        val extra = (Links.perkSum(db.lifeSkillDao().getAll(), "expLoot") + buffUse("expLoot")).toInt()
        if (extra > 0 && loc.fragmentId.isNotBlank()) grantFragment(loc.fragmentId, extra, null)?.let { loot += "伴手禮 ${it.name} ×$extra" }
        if (loc.skillId.isNotBlank()) skillGain(loc.skillId, 15, "遠征：${loc.name}", null)
    }
    if (npc != null) db.mailNpcDao().upsert(npc.copy(affinity = min(100, npc.affinity + 2), updatedAt = now))
    if (run.unitType == "tulpa") db.tulpaDao().getById(run.unitId)?.let { db.tulpaDao().upsert(it.copy(intimacy = min(100, it.intimacy + 1), updatedAt = now)) }
    val g = Gain()
    var p = addPassExp(loadPlayer(), r, 10, g)
    p = award(p, r, 50, 0, g)
    storePlayer(p.bump("expeditionsDone"))
    loot += "${g.bells} 鈴錢"
    val done = run.copy(state = RunState.CLAIMED, loot = loot, updatedAt = now)
    db.expeditionRunDao().upsert(done)
    ExpeditionOutcome.Returned(done, loot)
}

// ───────────────────────────── 神秘信箱 ─────────────────────────────

suspend fun LifaRepository.readLetter(id: String) = db.withTransaction {
    val l = db.mailLetterDao().getById(id) ?: return@withTransaction
    if (l.read) return@withTransaction
    db.mailLetterDao().upsert(l.copy(read = true, updatedAt = TimeUtil.nowIso()))
    db.mailNpcDao().getById(l.npcId)?.let { db.mailNpcDao().upsert(it.copy(affinity = min(100, it.affinity + 1), updatedAt = TimeUtil.nowIso())) }
    storePlayer(loadPlayer().bump("mailRead"))
}

suspend fun LifaRepository.replyLetter(id: String, reply: String) = db.withTransaction {
    val l = db.mailLetterDao().getById(id) ?: return@withTransaction
    if (reply.isBlank()) return@withTransaction
    db.mailLetterDao().upsert(l.copy(reply = reply, read = true, updatedAt = TimeUtil.nowIso()))
    db.mailNpcDao().getById(l.npcId)?.let { db.mailNpcDao().upsert(it.copy(affinity = min(100, it.affinity + 2), updatedAt = TimeUtil.nowIso())) }
}

/** 和 NPC 聊天：每天第一次 +2 好感度；回傳一句已解鎖的小劇場台詞。 */
suspend fun LifaRepository.chatNpc(npcId: String): String = db.withTransaction {
    val npc = db.mailNpcDao().getById(npcId) ?: return@withTransaction ""
    val today = TimeUtil.todayKey()
    var n = npc
    if (npc.lastChatDate != today) {
        n = npc.copy(affinity = min(100, npc.affinity + 2), lastChatDate = today, updatedAt = TimeUtil.nowIso())
        db.mailNpcDao().upsert(n)
    }
    val lines = db.theaterLineDao().getForNpc(npcId).filter { it.need <= n.affinity }
    if (lines.isEmpty()) "${n.name}對你笑了笑。" else lines.random(random).text
}

// ───────────────────────────── 現實覆寫 ─────────────────────────────

/** 「立即覆寫至現實」：目前值直接跳到 4D 目標，留下蓋章紀錄。 */
suspend fun LifaRepository.overrideNow(id: String, note: String = ""): Gain = db.withTransaction {
    val g = Gain()
    val o = db.realityOverrideDao().getById(id) ?: return@withTransaction g
    val now = TimeUtil.nowIso()
    val (from, to) = if (o.mode == OverrideMode.CHOICE) o.choiceCurrent to o.choiceTarget else fmtNum(o.current) to fmtNum(o.target)
    val updated = if (o.mode == OverrideMode.CHOICE) o.copy(choiceCurrent = o.choiceTarget, overriddenAt = now, showSide = "4D")
    else o.copy(current = o.target, overriddenAt = now, showSide = "4D")
    db.realityOverrideDao().upsert(updated.copy(updatedAt = now))
    db.manifestLogDao().upsert(ManifestLogEntity(TimeUtil.newId("mlg"), o.id, o.label, from, to, note, now, now))
    val r = loadRules()
    var p = addPassExp(loadPlayer(), r, 8, g)
    p = award(p, r, 30, 0, g)
    storePlayer(p.bump("overrides"))
    skillGain("sk_manifest", 15, "立即覆寫：${o.label}", g)
    g
}

private fun fmtNum(v: Double): String = if (v % 1.0 == 0.0) v.toLong().toString() else "%.1f".format(v)

// ───────────────────────────── 肯定語 ─────────────────────────────

suspend fun LifaRepository.randomPushAffirmation(): AffirmationEntity? {
    val all = db.affirmationDao().getPushable()
    if (all.isEmpty()) return null
    // 收到次數越少越容易被抽到，讓每一句都有機會
    return GameMath.weightedPick(all, random) { 1.0 / (1 + it.receivedCount) }
}

/** 通知上的「已接收暗示」按鈕：打卡 + 20 鈴錢。 */
suspend fun LifaRepository.receiveAffirmation(id: String): Gain = db.withTransaction {
    val g = Gain()
    val a = db.affirmationDao().getById(id) ?: return@withTransaction g
    val now = TimeUtil.nowIso()
    db.affirmationDao().upsert(a.copy(receivedCount = a.receivedCount + 1, lastReceivedAt = now, updatedAt = now))
    storePlayer(award(loadPlayer(), loadRules(), 20, 0, g).bump("affirmationsReceived"))
    skillGain("sk_manifest", 3, "接收肯定語", null)
    g
}

// ───────────────────────────── 塔羅、水晶、月相 ─────────────────────────────

suspend fun LifaRepository.drawTarot(question: String = ""): TarotDraw? = db.withTransaction {
    val cards = db.tarotCardDao().getAll()
    if (cards.isEmpty()) return@withTransaction null
    val deck = db.tarotDeckDao().getAll().let { d -> d.firstOrNull { it.selected } ?: d.firstOrNull() }
    val card = cards.random(random)
    val now = TimeUtil.nowIso()
    val reading = TarotReadingEntity(TimeUtil.newId("tr"), deck?.id ?: "", card.id, random.nextDouble() < 0.3, question, "", now, now)
    db.tarotReadingDao().upsert(reading)
    val g = Gain()
    storePlayer(addPassExp(loadPlayer(), loadRules(), 4, g).bump("tarotDraws"))
    skillGain("sk_witch", 12, "塔羅：${card.name}", null)
    TarotDraw(reading, card, deck)
}

suspend fun LifaRepository.selectDeck(deckId: String) = db.withTransaction {
    val now = TimeUtil.nowIso()
    db.tarotDeckDao().getAll().forEach { d -> db.tarotDeckDao().upsert(d.copy(selected = d.id == deckId, updatedAt = now)) }
}

suspend fun LifaRepository.cleanseCrystal(id: String) {
    val c = db.crystalDao().getById(id) ?: return
    db.crystalDao().upsert(c.copy(lastCleansedAt = TimeUtil.todayKey(), updatedAt = TimeUtil.nowIso()))
    skillGain("sk_witch", 5, "淨化水晶：${c.name}", null)
}

suspend fun LifaRepository.logMoonRitual(intention: String, ritual: String, note: String = ""): MoonRitualEntity {
    val today = TimeUtil.today()
    val now = TimeUtil.nowIso()
    val e = MoonRitualEntity(TimeUtil.newId("mr"), today.toString(), TimeUtil.moonPhase(TimeUtil.moonAgeOn(today)).zh, intention, ritual, note, now)
    db.moonRitualDao().upsert(e)
    skillGain("sk_witch", 15, "月相儀式", null)
    return e
}

// ───────────────────────────── 語言鍊金：單字卡 ─────────────────────────────

/** Leitner 複習：記得 → 升一盒；不記得 → 只退一盒（溫柔版，不會直接打回第 1 盒）。 */
suspend fun LifaRepository.reviewVocab(id: String, remembered: Boolean) {
    val c = db.vocabCardDao().getById(id) ?: return
    val box = if (remembered) min(5, c.box + 1) else max(1, c.box - 1)
    val days = listOf(1L, 2L, 4L, 7L, 14L)[box - 1]
    db.vocabCardDao().upsert(c.copy(box = box, nextReview = TimeUtil.today().plusDays(days).toString(), updatedAt = TimeUtil.nowIso()))
    val g = Gain()
    storePlayer(award(loadPlayer(), loadRules(), 5, 0, g).bump("vocabReviews"))
    skillGain("sk_lang", 4, "複習：${c.word}", null)
}

// ───────────────────────────── 自我照顧（Lv.1 照樣滿分） ─────────────────────────────

suspend fun LifaRepository.logSelfCare(level: Int, itemIds: List<String>): Gain = db.withTransaction {
    rolloverLocked()
    val g = Gain()
    val now = TimeUtil.nowIso()
    db.selfCareLogDao().upsert(SelfCareLogEntity(TimeUtil.newId("sc"), TimeUtil.todayKey(), level, itemIds, now, now))
    val r = loadRules()
    var p = award(loadPlayer(), r, 120, 1, g)
    p = addPassExp(p, r, r.passExp["low"] ?: 8, g)
    p = stamp(p, g).bump("selfCare")
    storePlayer(p)
    skillGain("sk_heal", 15, if (level <= 1) "Lv.1 極簡救急" else "Lv.2 完整洗護", g)
    schoolGain("care", 1, g)
    giveSticker("bubble", g, daily = true)
    if (level <= 1) g.notes += "沒熱水、很累的時候，做完 Lv.1 就是滿分。"
    g
}

// ───────────────────────────── 靈境練習紀錄 ─────────────────────────────

suspend fun LifaRepository.logForcing(tulpaId: String, mode: String, minutes: Int, note: String = ""): Gain = db.withTransaction {
    val now = TimeUtil.nowIso()
    db.forcingSessionDao().upsert(ForcingSessionEntity(TimeUtil.newId("fs"), tulpaId, mode, minutes, note, now, now))
    db.tulpaDao().getById(tulpaId)?.let { db.tulpaDao().upsert(it.copy(intimacy = min(100, it.intimacy + max(1, minutes / 10)), updatedAt = now)) }
    db.mailNpcDao().getAll().firstOrNull { it.tulpaId == tulpaId }?.let { db.mailNpcDao().upsert(it.copy(affinity = min(100, it.affinity + 1), updatedAt = now)) }
    practiceReward("sk_shift", minutes, "Forcing $minutes 分鐘")
}

suspend fun LifaRepository.logShift(log: ShiftLogEntity): Gain = db.withTransaction {
    val now = TimeUtil.nowIso()
    db.shiftLogDao().upsert(log.copy(id = log.id.ifBlank { TimeUtil.newId("sh") }, at = log.at.ifBlank { now }, updatedAt = now))
    practiceReward("sk_shift", log.minutes, "Shifting 練習")
}

suspend fun LifaRepository.logTk(log: TkLogEntity): Gain = db.withTransaction {
    val now = TimeUtil.nowIso()
    db.tkLogDao().upsert(log.copy(id = log.id.ifBlank { TimeUtil.newId("tk") }, at = log.at.ifBlank { now }, updatedAt = now))
    practiceReward("sk_shift", log.minutes, "念力 ${log.tool}")
}

suspend fun LifaRepository.logSats(minutes: Int): Gain = db.withTransaction {
    val sats = db.realityOverrideDao().getById("ro_sats")
    if (sats != null) {
        db.realityOverrideDao().upsert(sats.copy(current = min(sats.max, sats.current + 1), updatedAt = TimeUtil.nowIso()))
    }
    practiceReward("sk_manifest", minutes, "SATS $minutes 分鐘")
}

private suspend fun LifaRepository.practiceReward(skillId: String, minutes: Int, why: String): Gain {
    val g = Gain()
    val r = loadRules()
    var p = award(loadPlayer(), r, 20 + minutes * 2, 0, g)
    p = addPassExp(p, r, max(3, minutes / 3), g)
    storePlayer(p.bump("practice"))
    skillGain(skillId, max(5, (minutes * r.skillPerMin).toInt()), why, g)
    return g
}

// ───────────────────────────── 稱號、社交電量、心理性別 ─────────────────────────────

suspend fun LifaRepository.selectTitlePart(kind: String, id: String) {
    val part = db.titlePartDao().getById(id) ?: return
    if (part.locked) return
    val p = loadPlayer()
    storePlayer(
        when (kind) {
            "prefix" -> p.copy(titlePrefixId = id)
            "suffix" -> p.copy(titleSuffixId = id)
            else -> p.copy(subJobId = id)
        },
    )
}

suspend fun LifaRepository.setSocialBattery(value: Int) = storePlayer(loadPlayer().copy(socialBattery = value.coerceIn(0, 100)))

suspend fun LifaRepository.setGenderImage(value: String) = db.withTransaction {
    storePlayer(loadPlayer().copy(genderImage = value))
    val label = when (value) { "boyish" -> "少年感"; "soft" -> "柔美精緻"; else -> "中性酷感" }
    db.realityOverrideDao().getById("ro_gender")?.let {
        db.realityOverrideDao().upsert(it.copy(choiceCurrent = label, updatedAt = TimeUtil.nowIso()))
    }
}

// ───────────────────────────── 日曆照護 ─────────────────────────────

suspend fun LifaRepository.dueEvents(date: LocalDate = TimeUtil.today()): List<CalendarEventEntity> =
    db.calendarEventDao().getAll().filter { GameMath.isDueOn(it, date) && it.lastDoneDate != date.toString() }

suspend fun LifaRepository.markEventDone(id: String): Gain = db.withTransaction {
    val g = Gain()
    val ev = db.calendarEventDao().getById(id) ?: return@withTransaction g
    db.calendarEventDao().upsert(ev.copy(lastDoneDate = TimeUtil.todayKey(), updatedAt = TimeUtil.nowIso()))
    if (ev.kind == "pet" || ev.kind == "care") {
        storePlayer(award(loadPlayer(), loadRules(), 60, 0, g).bump("petCare"))
        skillGain("sk_beast", 10, ev.title, g)
    }
    g
}

suspend fun LifaRepository.setMoodSticker(date: String, sticker: String, note: String = "") {
    db.moodStickerDao().upsert(MoodStickerEntity(date, sticker, note, TimeUtil.nowIso()))
}

// ───────────────────────────── 吟遊詩人（只讚美高光） ─────────────────────────────

suspend fun LifaRepository.generateChronicle(kind: String): ChronicleEntity = db.withTransaction {
    val today = TimeUtil.today()
    val from: LocalDate = when (kind) {
        "month" -> TimeUtil.monthStart(today)
        "year" -> TimeUtil.yearStart(today)
        else -> TimeUtil.weekStart(today)
    }
    val periodKey = when (kind) {
        "month" -> TimeUtil.monthKey(today)
        "year" -> today.year.toString()
        else -> TimeUtil.weekKey(today)
    }
    fun inRange(iso: String): Boolean = TimeUtil.dateOf(iso)?.let { !it.isBefore(from) } ?: false

    val quests = db.questDao().getAll().count { it.status == QuestStatus.DONE && inRange(it.doneAt) }
    val stamps = db.loginStampDao().getAll().count { runCatching { !LocalDate.parse(it.id).isBefore(from) }.getOrDefault(false) }
    val overrides = db.manifestLogDao().getAll().count { inRange(it.at) }
    val bosses = db.bossDao().getAll().count { inRange(it.defeatedAt) }
    val hits = db.bossHitDao().getAll().filter { inRange(it.at) }.sumOf { it.dmg }
    val exps = db.expeditionRunDao().getAll().count { it.state == RunState.CLAIMED && inRange(it.updatedAt) }
    val bounties = db.bountyDao().getAll().count { inRange(it.sealedAt) }
    val skillLogs = db.skillLogDao().getAll().count { inRange(it.at) }
    val tarot = db.tarotReadingDao().getAll().count { inRange(it.at) }
    val txs = db.transactionDao().getAll().count { inRange(it.at) }
    val focus = db.focusLogDao().getAll().filter { inRange(it.at) }.sumOf { it.minutes }
    val selfCare = db.selfCareLogDao().getAll().count { inRange(it.at) }
    val crafted = db.redemptionDao().getAll().count { it.source == "craft" && inRange(it.redeemedAt) }
    val words = db.vocabCardDao().getAll().count { inRange(it.createdAt) }

    val hl = mutableListOf<String>()
    fun add(n: Int, text: (Int) -> String) { if (n > 0) hl += text(n) }
    add(quests) { "完成了 $it 件任務，每一件都有被好好蓋章。" }
    add(stamps) { "$it 天回到這座島，每一天都算數。" }
    add(focus) { "累積專注 $it 分鐘，比想像中多很多。" }
    add(hits) { "對 Boss 造成 $it 點傷害，而且牠們一次都沒有回血。" }
    add(bosses) { "擊敗了 $it 隻 Boss。" }
    add(overrides) { "做了 $it 次現實覆寫，把想要的樣子一次次確認。" }
    add(selfCare) { "照顧了自己 $it 次，Lv.1 也是滿分。" }
    add(exps) { "迎接了 $it 次遠征歸來，信箱裡多了好多明信片。" }
    add(bounties) { "送出 $it 份蠟印委託，作品被好好交到對方手上。" }
    add(skillLogs) { "技能樹累積了 $it 次練習，悄悄變強。" }
    add(tarot) { "抽了 $it 次塔羅，和直覺聊了很久。" }
    add(words) { "收集了 $it 張新單字卡。" }
    add(crafted) { "合成了 $it 張現實兌換券。" }
    add(txs) { "記了 $it 筆帳，看清楚錢的去向也是一種溫柔。" }
    if (hl.isEmpty()) hl += "這段時間你選擇了休息。休息也是冒險的一部分，詩人把它記下來了。"

    val title = when (kind) { "month" -> "${today.monthValue} 月的冒險紀"; "year" -> "${today.year} 年的史詩"; else -> "本週的冒險紀" }
    val best = hl.first()
    val poem = listOf(
        "風從森林那頭吹來，\n帶著你這段日子的腳步聲。\n不快也不慢，剛剛好。",
        "黑貓在窗台打了個呵欠，\n說：今天的你，也很好。\n詩人點點頭，把這句寫進書裡。",
        "星星一顆一顆亮起來，\n就像你做完的每一件小事。\n合起來，就是一整片夜空。",
        "雨停了，圖書館的燈還亮著。\n你翻過的每一頁，\n都在書架上發著光。",
    ).random(random)
    val now = TimeUtil.nowIso()
    val c = ChronicleEntity(TimeUtil.newId("ch"), kind, periodKey, title, best, hl, poem, now, now)
    db.chronicleDao().upsert(c)
    storePlayer(loadPlayer().bump("chroniclesRead"))
    c
}
