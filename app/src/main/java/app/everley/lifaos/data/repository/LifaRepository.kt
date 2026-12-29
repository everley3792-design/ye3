// File: app/src/main/java/app/everley/lifaos/data/repository/LifaRepository.kt
package app.everley.lifaos.data.repository

import androidx.room.withTransaction
import app.everley.lifaos.data.local.LifaDatabase
import app.everley.lifaos.data.local.TableIo
import app.everley.lifaos.data.local.TableRegistry
import app.everley.lifaos.data.local.UndoLog
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.local.seed.EverleySeed
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.data.preferences.UserPrefsDataStore
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * 單一資料入口。所有「一個動作要同時改好幾張表」的遊戲規則都在這裡用交易完成：
 * 完成任務 → 鈴錢／賽季 EXP／技能 EXP／蓋章／掉落；專注 → 扣 Boss HP；兌換 → 扣貨幣／冷靜箱；交件 → 記帳入帳。
 * 經濟、遠征、信箱等其餘流程寫在同套件的 RepoEconomy.kt、RepoWorld.kt（擴充函式）。
 *
 * 零懲罰原則：任何流程都不會扣掉已累積的經驗、集章、等級，也不會因為中斷而歸零。
 */
class LifaRepository(internal val db: LifaDatabase, val prefs: UserPrefsDataStore) {

    val tables: List<TableIo<*>> = TableRegistry.build(db)
    val database: LifaDatabase get() = db
    internal val random: Random = Random(System.nanoTime())

    private val undoLog = UndoLog(db)
    /** 做一件五秒內可以反悔的事：回傳結果和號碼，號碼給 [undo] 用（0 就是不能反悔）。 */
    suspend fun <T> undoable(block: suspend LifaRepository.() -> T): Pair<T, Int> = undoLog.record { block() }
    suspend fun undo(token: Int): Boolean = undoLog.revert(token).also { if (it) app.everley.lifaos.data.local.Trash.drop(binned.remove(token).orEmpty()) }
    private val binned = java.util.concurrent.ConcurrentHashMap<Int, String>()
    /** 刪東西：和 [undoable] 一樣能復原，另外留一份在「最近刪除」。@return 復原用的號碼 */
    suspend fun bin(name: String, block: suspend LifaRepository.() -> Unit): Int { val (_, t) = undoable(block); if (t != 0) app.everley.lifaos.data.local.Trash.put(name, undoLog.removed()).let { if (it.isNotBlank()) binned[t] = it }; return t }
    suspend fun unbin(i: app.everley.lifaos.data.local.Trash.Item): Boolean = undoLog.restore(i.sql).also { if (it) app.everley.lifaos.data.local.Trash.drop(i.id) }
    fun nameOf(item: Any): String = tables.firstOrNull { it.accepts(item) }?.titleOf(item).orEmpty()

    // ───────────────────────────── 觀察 ─────────────────────────────

    val player: Flow<PlayerStateEntity> = db.playerStateDao().observePlayer().map { it ?: PlayerStateEntity() }
    val rules: Flow<GameRulesEntity> = db.gameRulesDao().observeRules().map { it ?: GameRulesEntity() }
    val quests: Flow<List<QuestEntity>> = db.questDao().observeAll()
    val unreadMail: Flow<Int> = db.mailLetterDao().observeUnread()
    val activeRuns: Flow<List<ExpeditionRunEntity>> = db.expeditionRunDao().observeActive()

    val ledger: Flow<LedgerSummary> =
        combine(db.accountDao().observeAll(), db.transactionDao().observeAll()) { a, t -> GameMath.ledger(a, t) }

    val weekly: Flow<WeeklyProgress> = db.questDao().observeTier(QuestTier.WEEKLY).map { GameMath.weekly(it) }

    val passInfo: Flow<PassInfo> = combine(
        player, rules, db.passLevelDao().observeAll(), db.festivalDao().observeAll(),
    ) { p, r, levels, fests ->
        val season = TimeUtil.seasonOf()
        val maxLv = levels.maxOfOrNull { it.lv } ?: 30
        val lv = GameMath.passLevel(p.passExp, r.expPerLevel, maxLv)
        PassInfo(
            seasonKey = season.key,
            festivalName = fests.firstOrNull { it.id == season.id }?.name ?: season.name,
            level = lv,
            maxLevel = maxLv,
            expIntoLevel = if (lv >= maxLv) r.expPerLevel else p.passExp % r.expPerLevel.coerceAtLeast(1),
            expPerLevel = r.expPerLevel,
            totalExp = p.passExp,
            claimable = levels.count { it.lv <= lv && it.id !in p.passClaimed },
            daysLeft = TimeUtil.seasonDaysLeft(),
        )
    }

    val activeFate: Flow<ActiveFate?> = combine(player, db.fateDao().observeAll()) { p, fates ->
        if (p.fateActiveId.isBlank()) null
        else fates.firstOrNull { it.id == p.fateActiveId }?.let { ActiveFate(it, p.fateAccepted, p.fateExpireAt) }
    }

    val titleText: Flow<String> = combine(player, db.titlePartDao().observeAll()) { p, parts ->
        GameMath.titleText(parts.firstOrNull { it.id == p.titlePrefixId }, parts.firstOrNull { it.id == p.titleSuffixId })
    }

    // ───────────────────────────── Universal CRUD ─────────────────────────────

    /** 新增或更新任何一張表的任何一筆資料（自動寫入 updatedAt）。 */
    suspend fun save(item: Any) {
        val io = tables.firstOrNull { it.accepts(item) }
            ?: throw IllegalArgumentException("Lifa OS 不認得這種資料：${item::class.simpleName}")
        io.upsertAny(item, TimeUtil.nowIso())
    }

    /** 刪除一筆資料。玩家狀態、規則、登入集章、四季慶典受保護不可刪；有子資料的會一併清掉。 */
    suspend fun delete(item: Any) {
        if (item is PlayerStateEntity || item is GameRulesEntity || item is LoginStampEntity || item is FestivalEntity) return
        db.withTransaction {
            tables.firstOrNull { it.accepts(item) }?.deleteAny(item)
            when (item) {
                is GachaMachineEntity -> db.gachaPrizeDao().getForMachine(item.id).forEach { db.gachaPrizeDao().delete(it) }
                is MailNpcEntity -> db.theaterLineDao().getForNpc(item.id).forEach { db.theaterLineDao().delete(it) }
                is BossEntity -> {
                    db.bossHitDao().clearForBoss(item.id)
                    val p = loadPlayer()
                    if (p.targetBossId == item.id) storePlayer(p.copy(targetBossId = nextActiveBossId(exclude = item.id)))
                }
                is RealityDomainEntity -> {
                    // 領域刪掉，裡面的參數搬到第一個領域，不會遺失
                    val to = db.realityDomainDao().getAll().firstOrNull { it.id != item.id }?.id
                    db.realityOverrideDao().getAll().filter { it.domainId == item.id }.forEach { if (to != null) db.realityOverrideDao().upsert(it.copy(domainId = to)) else db.realityOverrideDao().delete(it) }
                }
                is AffirmationFolderEntity -> db.affirmationDao().getAll().filter { it.folderId == item.id }.forEach { db.affirmationDao().delete(it) }
                is TulpaEntity -> db.forcingSessionDao().getAll().filter { it.tulpaId == item.id }.forEach { db.forcingSessionDao().delete(it) }
                else -> Unit
            }
        }
    }

    // ───────────────────────────── 啟動與跨日 ─────────────────────────────

    /** App 打開、回到前景、或背景 Worker 執行時呼叫。 */
    suspend fun bootstrap(): RolloverReport {
        EverleySeed.seedIfEmpty(db)
        EverleySeed.ensureCoreRows(db)
        fullDay()
        return rollover()
    }

    suspend fun rollover(): RolloverReport = db.withTransaction { rolloverLocked() }

    /** 歡迎訊息播完後清掉。 */
    suspend fun consumeWelcome() {
        val p = loadPlayer()
        if (p.pendingWelcome.isNotBlank()) storePlayer(p.copy(pendingWelcome = "", pendingWelcomeText = ""))
    }

    suspend fun setEnergy(mode: EnergyMode) {
        prefs.setEnergy(mode)
        // 躁期導流：自動打開冷靜鎖，守護辛苦賺來的存款（使用者可隨時在設定關掉）。
        if (mode == EnergyMode.SURGE) prefs.setCoolingLock(true)
    }

    internal suspend fun rolloverLocked(): RolloverReport {
        var p = loadPlayer()
        val r = loadRules()
        val today = TimeUtil.today()
        val tk = today.toString()
        if (p.dayKey == tk) return RolloverReport()
        val now = TimeUtil.nowIso()

        // 1) 永久集章（只增不減）
        if (db.loginStampDao().getById(tk) == null) db.loginStampDao().upsert(LoginStampEntity(tk, now))
        val total = db.loginStampDao().total()
        db.recordDao().pruneKit(today.minusDays(45).toString())

        // 2) 休養歸來 Buff
        var welcome = p.pendingWelcome
        var welcomeText = p.pendingWelcomeText
        val last = runCatching { LocalDate.parse(p.lastOpenDate) }.getOrNull()
        if (last != null && TimeUtil.daysBetween(last, today) > r.comebackDays) {
            p = p.copy(comebackRemaining = r.comebackQuests)
            welcome = "comeback"
            welcomeText = "歡迎回來。你不用解釋，也不用補回什麼。接下來 ${r.comebackQuests} 個任務的獎勵都是 ${fmtMult(r.comebackMult)} 倍。"
        }

        // 休息存摺：沒打開的每一天都存一點，不是懲罰而是禮物
        if (last != null) {
            val gap = TimeUtil.daysBetween(last, today)
            if (gap >= 2 && r.restedPerDay > 0) {
                val cap = r.restedMax + Links.perkSum(db.lifeSkillDao().getAll(), "restedMax").roundToInt()
                p = p.copy(restedExp = max(p.restedExp, min(cap, p.restedExp + ((gap - 1).coerceAtMost(60).toInt() * r.restedPerDay))))
            }
        }

        // 隱藏印章用的：什麼都沒做也還在的天數、離開很多天又回來
        if (last != null) {
            val gap = TimeUtil.daysBetween(last, today)
            val run = if (gap == 1L && p.stampedToday == 0) (p.stats["stillRun"] ?: 0) + 1 else 0
            p = p.copy(stats = p.stats + ("stillRun" to run))
            if (run == 3) p = p.bump("still3")
            if (gap >= 14) p = p.bump("backAgain")
        }

        // 3) 任務週期
        val weekKey = TimeUtil.weekKey(today)
        val monthKey = TimeUtil.monthKey(today)
        val season = TimeUtil.seasonOf(today)
        val newWeek = p.weekKey != weekKey
        val newMonth = p.monthKey.isNotBlank() && p.monthKey != monthKey
        val newYear = p.monthKey.isNotBlank() && p.monthKey.take(4) != monthKey.take(4)
        val newSeason = p.passSeasonKey.isNotBlank() && p.passSeasonKey != season.key
        var carried = 0
        val changed = db.questDao().getAll().mapNotNull { q ->
            val nq = when (q.tier) {
                QuestTier.DAILY, QuestTier.LOW -> when {
                    q.status == QuestStatus.DONE -> q.resetCycle()
                    q.status == QuestStatus.OPEN && q.rolling -> q.copy(rollDays = q.rollDays + 1)
                    else -> q
                }
                QuestTier.WEEKLY -> if (newWeek && q.status == QuestStatus.DONE) q.resetCycle() else q
                QuestTier.MONTHLY -> when {
                    !newMonth -> q
                    q.status == QuestStatus.DONE -> q.resetCycle().copy(carried = 0)
                    else -> { carried++; q.copy(carried = q.carried + 1) }
                }
                QuestTier.SEASONAL -> if (newSeason && q.status == QuestStatus.DONE) q.resetCycle() else q
                QuestTier.YEARLY -> if (newYear && q.status == QuestStatus.DONE) q.resetCycle() else q
                else -> q
            }
            if (nq != q) nq.copy(updatedAt = now) else null
        }
        if (changed.isNotEmpty()) db.questDao().upsertAll(changed)
        if (carried > 0 && welcome.isBlank()) {
            welcome = "carry"
            welcomeText = "新的一個月！$carried 個月度任務的進度都原封不動帶過來了。"
        }

        // 4) 換季：沒領的通行證獎勵自動幫忙領走，絕不浪費
        if (p.passSeasonKey.isBlank()) {
            p = p.copy(passSeasonKey = season.key)
        } else if (newSeason) {
            val g = Gain()
            val levels = db.passLevelDao().getAll()
            val maxLv = levels.maxOfOrNull { it.lv } ?: 30
            val lvl = GameMath.passLevel(p.passExp, r.expPerLevel, maxLv)
            var auto = 0
            for (lv in levels.filter { it.lv <= lvl && it.id !in p.passClaimed }) {
                p = applyReward(p, r, lv.toSpec(), "pass", g)
                auto++
            }
            db.seasonHistoryDao().upsert(SeasonHistoryEntity(p.passSeasonKey, lvl, p.passExp, auto, now))
            p = p.copy(passSeasonKey = season.key, passExp = 0, passClaimed = emptyList())
            val fest = db.festivalDao().getById(season.id)?.name ?: season.name
            if (welcome != "comeback") {
                welcome = "season"
                welcomeText = "新的賽季開始了：$fest。" + if (auto > 0) "上一季還沒領的 $auto 份獎勵，已經自動幫你收好了。" else ""
            }
        }

        // 5) 每日狀態
        p = p.copy(
            dayKey = tk, stampedToday = 0, passDayExp = 0, chestState = "locked", chestOptions = emptyList(),
            weekKey = weekKey, weekClaimed = if (newWeek) emptyList() else p.weekClaimed,
            monthKey = monthKey, lastOpenDate = tk, loginTotal = total,
            pendingWelcome = welcome, pendingWelcomeText = welcomeText,
        )

        // 6) 神秘信箱每日小紙條
        val delivered = deliverDailyLetters(tk)

        // 7) 奇遇排程
        if (r.fateEnabled && p.fateActiveId.isBlank() && p.fateNextAt.isBlank()) {
            p = p.copy(fateNextAt = TimeUtil.isoPlusMinutes(nextFateDelay(r).toLong()))
        }
        storePlayer(p)
        return RolloverReport(true, welcome, welcomeText, delivered)
    }

    private suspend fun deliverDailyLetters(today: String): Int {
        var n = 0
        // 時間膠囊到了就送，不算在每天的份裡
        db.recordDao().getKind("capsule").filter { it.state != "open" && it.until.take(10) <= today }.forEach { c ->
            db.mailLetterDao().upsert(MailLetterEntity(TimeUtil.newId("ml"), "", "${c.at.take(10).replace('-', '/')} 的你", "self", c.title, c.body, TimeUtil.nowIso(), false, "", TimeUtil.nowIso()))
            db.recordDao().upsert(c.copy(state = "open", updatedAt = TimeUtil.nowIso())); n++
        }
        val letters = db.mailLetterDao().getAll()
        // 一天最多寄幾封（預設 3），居民輪流寫；信箱裡沒看的已經很多，就先不寄
        val cap = loadRules().mailPerDay.coerceIn(0, 20)
        if (letters.count { !it.read } >= cap * 3) return n
        val turn = db.mailNpcDao().getAll().filter { x -> x.autoLetters && x.lastLetterDate != today && x.pool.isNotEmpty() && letters.count { it.npcId == x.id && !it.read } < 2 }.shuffled(random).sortedBy { it.lastLetterDate }.take(cap)
        val away = letters.maxOfOrNull { it.at }?.let { TimeUtil.dateOf(it) }?.let { TimeUtil.daysBetween(it, TimeUtil.today()).toInt() } ?: 0
        for (npc in turn) {
            // 先看最近發生了什麼；沒有合適的才用平常的話
            val w = runCatching { museLetter(npc, away) }.getOrNull()
            if (w != null) {
                db.mailLetterDao().upsert(MailLetterEntity(TimeUtil.newId("ml"), npc.id, npc.name, "letter", noteTitle(npc.name), w.text, TimeUtil.nowIso(), false, "", TimeUtil.nowIso()))
                db.recordDao().upsert(RecordEntity("why_" + w.text.hashCode(), "why", body = w.why, tag = w.topic, at = TimeUtil.nowIso())); museSaid(w)
                db.mailNpcDao().upsert(npc.copy(lastLetterDate = today, updatedAt = TimeUtil.nowIso())); n++; continue
            }
            val said = letters.filter { it.npcId == npc.id }.takeLast(npc.pool.size / 2).map { it.body }.toSet()
            db.mailLetterDao().upsert(
                MailLetterEntity(
                    TimeUtil.newId("ml"), npc.id, npc.name, "letter", noteTitle(npc.name),
                    npc.pool.filter { it !in said }.ifEmpty { npc.pool }.random(random), TimeUtil.nowIso(), false, "", TimeUtil.nowIso(),
                ),
            )
            db.mailNpcDao().upsert(npc.copy(lastLetterDate = today, updatedAt = TimeUtil.nowIso()))
            n++
        }
        return n
    }

    // ───────────────────────────── 任務 ─────────────────────────────

    suspend fun completeQuest(id: String): QuestOutcome = db.withTransaction {
        rolloverLocked()
        var q = db.questDao().getById(id) ?: return@withTransaction QuestOutcome.NotFound
        if (q.status == QuestStatus.DONE) return@withTransaction QuestOutcome.AlreadyDone
        val cycle=app.everley.lifaos.data.content.RewardCycle.key(q.id,q.tier,TimeUtil.today())
        if(db.recordDao().getById(cycle)!=null){
            val now=TimeUtil.nowIso()
            q=q.copy(status=QuestStatus.DONE,doneAt=now,progress=q.target,subtasks=q.subtasks.map{it.copy(done=true)},updatedAt=now)
            db.questDao().upsert(q)
            return@withTransaction QuestOutcome.Completed(q,Gain())
        }
        var p = loadPlayer()
        val r = loadRules()
        val g = Gain()
        val now = TimeUtil.nowIso()
        questLockReason(q, db.questDao().getAll(), db.lifeSkillDao().getAll(), StatReader(this, p))?.let { return@withTransaction QuestOutcome.Locked(q, it) }

        // 多次型任務：先 +1，達標才算完成
        if (q.target > 1 && q.progress + 1 < q.target) {
            q = q.copy(progress = q.progress + 1, status = QuestStatus.OPEN)
            p = award(p, r, max(5, q.rewardBells / q.target), 0, g)
            p = addPassExp(p, r, 2, g)
            linkedSkillGain(q, max(3, q.durationMin), p, g)
            p = stamp(p, g).bump("questSteps")
            db.questDao().upsert(q.copy(updatedAt = now))
            storePlayer(p)
            return@withTransaction QuestOutcome.Progressed(q, g)
        }

        q = q.copy(status = QuestStatus.DONE, doneAt = now, progress = q.target, subtasks = q.subtasks.map { it.copy(done = true) }, doneCount = q.doneCount + 1)
        var mult = 1.0
        if (p.comebackRemaining > 0) {
            mult = r.comebackMult
            p = p.copy(comebackRemaining = p.comebackRemaining - 1)
            g.comebackApplied = true
        }
        // 低電量的日子還做得到最小版任務：鈴錢多 25%
        if (q.tier == QuestTier.LOW && prefs.current().energy == EnergyMode.LOW) { mult *= 1.25; g.notes += "低電量也做到了，額外加碼" }
        p = award(p, r, (q.rewardBells * mult).roundToInt(), (q.rewardTickets * mult).roundToInt(), g)
        val tierSeals = when (q.tier) {
            QuestTier.MONTHLY -> r.sealMonthly
            QuestTier.SEASONAL -> r.sealSeasonal
            QuestTier.YEARLY -> r.sealYearly
            else -> 0
        }
        p = addSeals(p, r, tierSeals + q.rewardSeals, g)
        p = addPassExp(p, r, r.passExp[q.tier] ?: 10, g, milestone = q.tier in setOf(QuestTier.MONTHLY, QuestTier.SEASONAL, QuestTier.YEARLY, QuestTier.MAIN))
        linkedSkillGain(q, max(5, (q.durationMin * r.skillPerMin).roundToInt()), p, g)
        if (q.dropFragmentId.isNotBlank() && random.nextDouble() * 100 < q.dropChance * r.dropMult) {
            grantFragment(q.dropFragmentId, q.dropQty.coerceAtLeast(1), g)
        }
        p = afterQuestLinks(p, r, q, g)
        p = stamp(p, g).bump("questsDone").bump("done_${q.tier}")
        db.questDao().upsert(q.copy(updatedAt = now))
        db.recordDao().upsert(RecordEntity(cycle,"quest_reward_cycle",q.title,refId=q.id,at=now,updatedAt=now))
        storePlayer(p)
        QuestOutcome.Completed(q, g)
    }

    /** 更正完成記錄；已發放獎勵保留，當週期不重複發放。 */
    suspend fun undoQuest(id: String) = db.withTransaction {
        val q = db.questDao().getById(id) ?: return@withTransaction
        if (q.status != QuestStatus.DONE) return@withTransaction
        val day=TimeUtil.dateOf(q.doneAt)?:TimeUtil.today()
        val cycle=app.everley.lifaos.data.content.RewardCycle.key(q.id,q.tier,day)
        val now=TimeUtil.nowIso()
        if(db.recordDao().getById(cycle)==null)db.recordDao().upsert(RecordEntity(cycle,"quest_reward_cycle",q.title,refId=q.id,at=now,updatedAt=now))
        db.questDao().upsert(
            q.copy(status = QuestStatus.OPEN, doneAt = "", progress = if (q.target > 1) q.target - 1 else 0, updatedAt = TimeUtil.nowIso()),
        )
    }

    suspend fun setQuestStatus(id: String, status: String) {
        val q = db.questDao().getById(id) ?: return
        db.questDao().upsert(q.copy(status = status, updatedAt = TimeUtil.nowIso()))
    }

    suspend fun toggleSubtask(questId: String, subtaskId: String) {
        val q = db.questDao().getById(questId) ?: return
        db.questDao().upsert(
            q.copy(subtasks = q.subtasks.map { if (it.id == subtaskId) it.copy(done = !it.done) else it }, updatedAt = TimeUtil.nowIso()),
        )
    }

    // ───────────────────────────── 每日／每週寶箱 ─────────────────────────────

    suspend fun openDailyChest(index: Int): ClaimOutcome = db.withTransaction {
        rolloverLocked()
        var p = loadPlayer()
        when (p.chestState) {
            "locked" -> return@withTransaction ClaimOutcome.NotYet("任意完成 1 件任務蓋章，每日寶箱就會打開。")
            "opened" -> return@withTransaction ClaimOutcome.AlreadyClaimed
        }
        val opt = p.chestOptions.getOrNull(index) ?: return@withTransaction ClaimOutcome.NotFound
        val g = Gain()
        p = applyReward(p, loadRules(), opt, "chest", g).copy(chestState = "opened").bump("chestsOpened")
        storePlayer(p)
        ClaimOutcome.Claimed(g)
    }

    suspend fun claimWeeklyChest(id: String): ClaimOutcome = db.withTransaction {
        rolloverLocked()
        var p = loadPlayer()
        val r = loadRules()
        val chest = db.chestRewardDao().getById(id) ?: return@withTransaction ClaimOutcome.NotFound
        if (chest.id in p.weekClaimed) return@withTransaction ClaimOutcome.AlreadyClaimed
        val wk = GameMath.weekly(db.questDao().getAll())
        if (wk.pct < chest.pct) return@withTransaction ClaimOutcome.NotYet("達到 ${chest.pct}% 就能開，現在 ${wk.pct}%，慢慢來。")
        val g = Gain()
        p = applyReward(p, r, chest.toSpec(), "chest", g)
        if (chest.pct >= 100) {
            p = addSeals(p, r, r.sealWeeklyFull, g)
            p = addPassExp(p, r, r.passExp["weekly"] ?: 20, g, milestone = true)
        }
        storePlayer(p.copy(weekClaimed = p.weekClaimed + chest.id).bump("chestsOpened"))
        ClaimOutcome.Claimed(g)
    }

    // ───────────────────────────── 季節通行證 ─────────────────────────────

    suspend fun claimPassLevel(id: String): ClaimOutcome = db.withTransaction {
        var p = loadPlayer()
        val r = loadRules()
        val lv = db.passLevelDao().getById(id) ?: return@withTransaction ClaimOutcome.NotFound
        if (lv.id in p.passClaimed) return@withTransaction ClaimOutcome.AlreadyClaimed
        val maxLv = db.passLevelDao().getAll().maxOfOrNull { it.lv } ?: 30
        val cur = GameMath.passLevel(p.passExp, r.expPerLevel, maxLv)
        if (lv.lv > cur) {
            val need = (lv.lv - 1) * r.expPerLevel - p.passExp
            return@withTransaction ClaimOutcome.NotYet("Lv.${lv.lv} 才會解鎖，還差 $need EXP。")
        }
        val g = Gain()
        p = applyReward(p, r, lv.toSpec(), "pass", g)
        storePlayer(p.copy(passClaimed = p.passClaimed + lv.id))
        ClaimOutcome.Claimed(g)
    }

    suspend fun claimAllPass(): Gain = db.withTransaction {
        var p = loadPlayer()
        val r = loadRules()
        val levels = db.passLevelDao().getAll()
        val maxLv = levels.maxOfOrNull { it.lv } ?: 30
        val cur = GameMath.passLevel(p.passExp, r.expPerLevel, maxLv)
        val g = Gain()
        val claimed = p.passClaimed.toMutableList()
        for (lv in levels.filter { it.lv <= cur && it.id !in p.passClaimed }) {
            p = applyReward(p, r, lv.toSpec(), "pass", g)
            claimed += lv.id
        }
        storePlayer(p.copy(passClaimed = claimed))
        g
    }

    // ───────────────────────────── 突發奇遇 FATE ─────────────────────────────

    /** 每分鐘由 UI 或 Worker 呼叫：到時間就放一顆氣球；沒接的氣球到期就安靜飄走（沒有任何損失）。 */
    suspend fun tickFate(): FateEntity? = db.withTransaction {
        var p = loadPlayer()
        val r = loadRules()
        if (!r.fateEnabled) return@withTransaction null
        if (p.fateActiveId.isNotBlank() && !p.fateAccepted && TimeUtil.isPast(p.fateExpireAt)) {
            p = p.copy(fateActiveId = "", fateAccepted = false, fateExpireAt = "", fateNextAt = TimeUtil.isoPlusMinutes(nextFateDelay(r).toLong()))
            storePlayer(p)
            return@withTransaction null
        }
        if (p.fateActiveId.isBlank() && p.fateNextAt.isNotBlank() && TimeUtil.isPast(p.fateNextAt)) {
            val f = spawnFateLocked(p, r)
            return@withTransaction f
        }
        null
    }

    suspend fun spawnFateNow(): FateEntity? = db.withTransaction {
        val p = loadPlayer().copy(fateActiveId = "", fateAccepted = false)
        spawnFateLocked(p, loadRules())
    }

    private suspend fun spawnFateLocked(p0: PlayerStateEntity, r: GameRulesEntity): FateEntity? {
        val skills = db.lifeSkillDao().getAll()
        val energy = prefs.current().energy
        val pool = db.fateDao().getAll().filter { Links.fateOk(it, skills, energy) }
        val f = if (pool.isEmpty()) null else pool.random(random)
        val p = if (f == null) p0.copy(fateNextAt = TimeUtil.isoPlusMinutes(nextFateDelay(r).toLong()))
        else p0.copy(fateActiveId = f.id, fateAccepted = false, fateExpireAt = TimeUtil.isoPlusMinutes(r.fateExpireMin.toLong()), fateNextAt = "")
        storePlayer(p)
        return f
    }

    suspend fun acceptFate() {
        val p = loadPlayer()
        if (p.fateActiveId.isNotBlank()) storePlayer(p.copy(fateAccepted = true))
    }

    suspend fun dismissFate() {
        val r = loadRules()
        storePlayer(loadPlayer().copy(fateActiveId = "", fateAccepted = false, fateExpireAt = "", fateNextAt = TimeUtil.isoPlusMinutes(nextFateDelay(r).toLong())))
    }

    suspend fun completeFate(): Gain? = db.withTransaction {
        rolloverLocked()
        var p = loadPlayer()
        val r = loadRules()
        val f = db.fateDao().getById(p.fateActiveId) ?: return@withTransaction null
        val g = Gain()
        p = award(p, r, f.rewardBells, f.rewardTickets, g)
        p = addPassExp(p, r, r.passExp["fate"] ?: 6, g)
        if (f.dropFragmentId.isNotBlank()) grantFragment(f.dropFragmentId, f.dropQty.coerceAtLeast(1), g)
        // v6：「命運之輪」等被動、奇遇小燈籠；奇遇的標籤也會練對應技能
        val skills = db.lifeSkillDao().getAll()
        val extra = (f.rewardBells * Links.perkSum(skills, "fateBells") / 100.0).roundToInt() + (if (buffUse("fateDouble") > 0) f.rewardBells else 0)
        if (extra > 0) p = award(p, r, extra, 0, g, raw = true)
        f.tags.firstNotNullOfOrNull { t -> skills.firstOrNull { t in it.tags } }?.let { skillGain(it.id, 6, f.title, g) }
        p = stamp(p, g).bump("fatesDone")
        storePlayer(p.copy(fateActiveId = "", fateAccepted = false, fateExpireAt = "", fateNextAt = TimeUtil.isoPlusMinutes(nextFateDelay(r).toLong())))
        g
    }

    private fun nextFateDelay(r: GameRulesEntity): Int {
        val lo = min(r.fateMinMin, r.fateMaxMin).coerceAtLeast(1)
        val hi = max(r.fateMinMin, r.fateMaxMin).coerceAtLeast(lo)
        return random.nextInt(lo, hi + 1)
    }

    // ───────────────────────────── 專注與 Boss ─────────────────────────────

    /** 番茄鐘、5 分鐘起步鐘、手動補記都走這裡：扣 Boss HP、加賽季 EXP、加技能經驗。 */
    suspend fun recordFocus(minutes: Int, source: String, questId: String = ""): FocusResult = db.withTransaction {
        rolloverLocked()
        val m = minutes.coerceIn(1, 600)
        var p = loadPlayer()
        val r = loadRules()
        val g = Gain()
        db.focusLogDao().upsert(FocusLogEntity(TimeUtil.newId("fl"), m, source, questId, TimeUtil.nowIso(), TimeUtil.nowIso()))
        // 記到哪一件事：技能、Boss、工時、出席都跟著它走。沒選的時候只算專注，不猜你在做什麼
        val on = subjectOf(questId)
        val (p2, hit) = bossHitLocked(p, r, m, source, g, questId, on?.tags.orEmpty())
        p = addPassExp(p2, r, max(3, m / 3), g)
        on?.skill?.takeIf { it.isNotBlank() }?.let { skillGain(it, (m * r.skillPerMin).roundToInt(), "專注 $m 分鐘", g) }
        focusSpread(questId, m, source)
        db.gardenPlotDao().growAll(max(1, m / 10))
        storePlayer(p.bump("focusMinutes", m).bump("focusSessions"))
        if (m >= 15) echo("focus", g)
        FocusResult(g, hit)
    }

    internal suspend fun bossHitLocked(p0: PlayerStateEntity, r: GameRulesEntity, minutes: Int, source: String, g: Gain, key: String = "", tags: List<String> = emptyList()): Pair<PlayerStateEntity, HitResult?> {
        var p = p0
        val b = bossFor(p.targetBossId, key, tags) ?: return p to null
        if (b.unit != BossUnit.MINUTES) return p to null
        // v6：弱點傷害吃「整潔結界」等被動與安神花草茶；一般專注吃「體力回復」與專注薄荷糖
        val skills = db.lifeSkillDao().getAll()
        val pct = if (source.startsWith("弱點")) Links.perkSum(skills, "bossWeak") + buffVal("bossWeak") else Links.perkSum(skills, "focusDmg") + buffVal("focusDmg")
        var dmg = max(1, (minutes * r.dmgPerMin * (1 + pct / 100.0)).roundToInt())
        val crit = random.nextDouble() < r.critChance
        if (crit) dmg = (dmg * r.critMult).roundToInt()
        dmg = min(dmg, b.hp)
        val nb = b.copy(hp = b.hp - dmg)
        db.bossHitDao().upsert(BossHitEntity(TimeUtil.newId("bh"), b.id, dmg, crit, source, TimeUtil.nowIso(), TimeUtil.nowIso()))
        p = p.bump("bossHits").let { if (crit) it.bump("critHits") else it }
        var loot = emptyList<String>()
        if (nb.hp <= 0) {
            val res = defeatBossLocked(p, r, nb, g)
            p = res.first
            loot = res.second
        } else {
            // v5：血量剩一半進入第二階段
            val enterPhase2 = !b.phase2 && nb.hp * 2 <= b.hpMax
            if (enterPhase2) g.notes += "${b.name} 進入第二階段：${b.phaseLine.ifBlank { "牠開始認真了，但你也是。" }}"
            db.bossDao().upsert(nb.copy(phase2 = b.phase2 || enterPhase2, updatedAt = TimeUtil.nowIso()))
        }
        return p to HitResult(b.id, b.name, dmg, crit, max(0, nb.hp), b.hpMax, nb.hp <= 0, loot)
    }

    suspend fun bossStep(bossId: String, stepId: String): HitResult? = db.withTransaction {
        var p = loadPlayer()
        val r = loadRules()
        val b = db.bossDao().getById(bossId) ?: return@withTransaction null
        if (b.status != "active") return@withTransaction null
        val step = b.steps.firstOrNull { it.id == stepId } ?: return@withTransaction null
        if (step.done) return@withTransaction null
        val steps = b.steps.map { if (it.id == stepId) it.copy(done = true) else it }
        val nb = b.copy(steps = steps, hp = steps.count { !it.done })
        db.bossHitDao().upsert(BossHitEntity(TimeUtil.newId("bh"), b.id, 1, false, step.text, TimeUtil.nowIso(), TimeUtil.nowIso()))
        val g = Gain()
        p = stamp(p.bump("bossHits"), g)
        var loot = emptyList<String>()
        if (nb.hp <= 0) {
            val res = defeatBossLocked(p, r, nb, g)
            p = res.first
            loot = res.second
        } else {
            db.bossDao().upsert(nb.copy(updatedAt = TimeUtil.nowIso()))
        }
        storePlayer(p)
        HitResult(b.id, b.name, 1, false, nb.hp, b.hpMax, nb.hp <= 0, loot)
    }

    internal suspend fun defeatBossLocked(p0: PlayerStateEntity, r: GameRulesEntity, b: BossEntity, g: Gain): Pair<PlayerStateEntity, List<String>> {
        var p = p0
        val loot = mutableListOf<String>()
        val defeated = b.copy(hp = 0, status = "defeated", defeatedAt = TimeUtil.nowIso(), defeatCount = b.defeatCount + 1, updatedAt = TimeUtil.nowIso())
        db.bossDao().upsert(defeated)
        p = award(p, r, b.rewardBells, b.rewardTickets, g)
        loot += "${b.rewardBells} 鈴錢"
        if (b.rewardTickets > 0) loot += "扭蛋券 ×${b.rewardTickets}"
        if (b.rewardSeals > 0) { p = addSeals(p, r, b.rewardSeals, g); loot += "星輝印章 ×${b.rewardSeals}" }
        if (b.dropFragmentId.isNotBlank()) grantFragment(b.dropFragmentId, b.dropQty.coerceAtLeast(1), g)?.let { loot += "${it.name} ×${b.dropQty}" }
        if (b.realReward.isNotBlank()) { grantReal(b.realReward, "boss", g); loot += b.realReward }
        p = addPassExp(p, r, r.passExp["boss"] ?: 80, g, milestone = true)
        p = p.bump("bossesDefeated").copy(targetBossId = nextActiveBossId(exclude = b.id))
        g.notes += "擊敗了「${b.name}」！"
        return p to loot
    }

    suspend fun rematchBoss(id: String) = db.withTransaction {
        val b = db.bossDao().getById(id) ?: return@withTransaction
        db.bossDao().upsert(b.copy(status = "active", hp = b.hpMax, steps = b.steps.map { it.copy(done = false) }, updatedAt = TimeUtil.nowIso()))
        db.bossHitDao().clearForBoss(id)
        storePlayer(loadPlayer().copy(targetBossId = id))
    }

    suspend fun setTargetBoss(id: String) = storePlayer(loadPlayer().copy(targetBossId = id))

    private suspend fun nextActiveBossId(exclude: String): String =
        db.bossDao().getAll().firstOrNull { it.status == "active" && it.id != exclude }?.id ?: ""

    // ───────────────────────────── 集章里程碑 ─────────────────────────────

    suspend fun claimMilestone(id: String): ClaimOutcome = db.withTransaction {
        val m = db.stampMilestoneDao().getById(id) ?: return@withTransaction ClaimOutcome.NotFound
        if (m.claimed) return@withTransaction ClaimOutcome.AlreadyClaimed
        val total = db.loginStampDao().total()
        if (total < m.atDays) return@withTransaction ClaimOutcome.NotYet("累計 ${m.atDays} 天就能領，現在 $total 天。")
        val g = Gain()
        storePlayer(applyReward(loadPlayer(), loadRules(), m.toSpec(), "stamp", g))
        db.stampMilestoneDao().upsert(m.copy(claimed = true, updatedAt = TimeUtil.nowIso()))
        ClaimOutcome.Claimed(g)
    }

    // ───────────────────────────── 內部：獎勵與經驗 ─────────────────────────────

    internal suspend fun loadPlayer(): PlayerStateEntity =
        db.playerStateDao().getPlayer() ?: PlayerStateEntity(updatedAt = TimeUtil.nowIso()).also { db.playerStateDao().upsert(it) }

    internal suspend fun loadRules(): GameRulesEntity =
        db.gameRulesDao().getRules() ?: GameRulesEntity(updatedAt = TimeUtil.nowIso()).also { db.gameRulesDao().upsert(it) }

    /** 技能被動解鎖時附帶的印章與計數；在下一次 storePlayer 時一起入帳，避免被呼叫端手上的舊玩家狀態覆蓋。 */
    internal val pendingSeals = java.util.concurrent.atomic.AtomicInteger(0)
    internal val pendingPerks = java.util.concurrent.atomic.AtomicInteger(0)

    internal suspend fun storePlayer(p: PlayerStateEntity) {
        val seals = pendingSeals.getAndSet(0)
        val perks = pendingPerks.getAndSet(0)
        var np = p
        if (seals > 0) np = np.copy(starSeals = np.starSeals + seals, sealsLifetime = np.sealsLifetime + seals)
        if (perks > 0) np = np.bump("perksUnlocked", perks)
        db.playerStateDao().upsert(np.copy(updatedAt = TimeUtil.nowIso()))
    }

    internal fun PlayerStateEntity.bump(key: String, by: Int = 1): PlayerStateEntity =
        copy(stats = stats + (key to ((stats[key] ?: 0) + by)))

    internal fun QuestEntity.resetCycle(): QuestEntity =
        copy(status = QuestStatus.OPEN, doneAt = "", progress = 0, rollDays = 0, subtasks = subtasks.map { it.copy(done = false) })

    /** 發鈴錢與扭蛋券。raw = true 代表固定數量（寶箱、通行證），不套用倍率。 */
    internal fun award(p: PlayerStateEntity, r: GameRulesEntity, bells: Int, tickets: Int, g: Gain, raw: Boolean = false): PlayerStateEntity {
        val b = if (raw) bells else (bells * r.bellsMult).roundToInt()
        val t = if (raw) tickets else (tickets * r.ticketMult).roundToInt()
        g.bells += b
        g.tickets += t
        return p.copy(bells = max(0, p.bells + b), tickets = max(0, p.tickets + t), bellsLifetime = p.bellsLifetime + max(0, b))
    }

    internal fun addSeals(p: PlayerStateEntity, r: GameRulesEntity, n: Int, g: Gain, raw: Boolean = false): PlayerStateEntity {
        if (n <= 0) return p
        val s = if (raw) n else max(1, (n * r.sealMult).roundToInt())
        g.seals += s
        return p.copy(starSeals = p.starSeals + s, sealsLifetime = p.sealsLifetime + s).bump("sealsEarned", s)
    }

    /**
     * 賽季 EXP。日常來源每天前 passDailySoft 點全額，之後按 passOverflowRate 折算（至少 1 點）；
     * 月／季／年任務、主線、Boss、交件這些大里程碑（milestone）不受限。休息存摺裡的 EXP 會讓拿到的量加倍，直到用完。
     */
    internal suspend fun addPassExp(p: PlayerStateEntity, r: GameRulesEntity, base: Int, g: Gain, milestone: Boolean = false): PlayerStateEntity {
        if (base <= 0) return p
        val season = TimeUtil.seasonOf()
        val bonus = db.festivalDao().getById(season.id)?.expBonus ?: 0
        var n = base * r.expMult * (1 + bonus / 100.0)
        var day = p.passDayExp
        if (!milestone && r.passDailySoft > 0) {
            val full = min(n, (r.passDailySoft - day).toDouble().coerceAtLeast(0.0))
            day += n.roundToInt()
            n = full + (n - full) * r.passOverflowRate
        }
        val rest = min(p.restedExp.toDouble(), n)
        val amount = max(1, (n + rest).roundToInt())
        val maxLv = db.passLevelDao().getAll().maxOfOrNull { it.lv } ?: 30
        val before = GameMath.passLevel(p.passExp, r.expPerLevel, maxLv)
        val after = GameMath.passLevel(p.passExp + amount, r.expPerLevel, maxLv)
        if (after > before) g.passLevelUp = after
        g.passExp += amount
        return p.copy(passExp = p.passExp + amount, passDayExp = day, restedExp = (p.restedExp - rest.roundToInt()).coerceAtLeast(0))
    }

    internal suspend fun grantFragment(id: String, qty: Int, g: Gain?): FragmentEntity? {
        if (id.isBlank() || qty <= 0) return null
        val f = db.fragmentDao().getById(id) ?: return null
        val nf = f.copy(count = f.count + qty, updatedAt = TimeUtil.nowIso())
        db.fragmentDao().upsert(nf)
        g?.fragments?.add(f.name to qty)
        return nf
    }

    internal suspend fun grantReal(text: String, source: String, g: Gain?, realMoneyTwd: Int = 0) {
        if (text.isBlank()) return
        val now = TimeUtil.nowIso()
        db.redemptionDao().upsert(RedemptionEntity(TimeUtil.newId("rd"), "", text, source, realMoneyTwd = realMoneyTwd, redeemedAt = now, updatedAt = now))
        g?.realRewards?.add(text)
    }

    internal suspend fun unlockTitle(text: String, kind: String, g: Gain?) {
        if (text.isBlank()) return
        val k = if (kind == "suffix") "suffix" else "prefix"
        val existing = db.titlePartDao().getAll().firstOrNull { it.text == text && it.kind == k }
        if (existing != null) db.titlePartDao().upsert(existing.copy(locked = false, updatedAt = TimeUtil.nowIso()))
        else db.titlePartDao().upsert(TitlePartEntity(TimeUtil.newId("tp"), k, text, "star", false, "", TimeUtil.nowIso()))
        g?.notes?.add("解鎖稱號詞彙：$text")
    }

    internal suspend fun applyReward(p: PlayerStateEntity, r: GameRulesEntity, spec: RewardSpec, source: String, g: Gain): PlayerStateEntity =
        when (spec.type) {
            RewardType.BELLS -> award(p, r, spec.amount, 0, g, raw = true)
            RewardType.TICKETS -> award(p, r, 0, spec.amount, g, raw = true)
            RewardType.SEALS -> addSeals(p, r, spec.amount, g, raw = true)
            RewardType.FRAGMENT -> { grantFragment(spec.fragmentId, max(1, spec.amount), g); p }
            RewardType.REAL -> { grantReal(spec.text.ifBlank { spec.label }, source, g); p }
            RewardType.TITLE -> { unlockTitle(spec.text, spec.partKind, g); p }
            RewardType.ITEM -> { bagAdd(spec.itemId, max(1, spec.amount), g); p }
            RewardType.STICKER -> { repeat(max(1, spec.amount)) { giveSticker(spec.text.ifBlank { "season" }, g) }; p }
            RewardType.ROOM -> { grantRoomItem(spec.text); g.notes += "家具「${app.everley.lifaos.data.content.RoomCatalog.nameOf(spec.text)}」搬進小屋了"; p }
            else -> p
        }

    /** 技能經驗；升級時把綁定的現實覆寫參數往 4D 目標推一格。回傳升級訊息。 */
    internal suspend fun skillGain(skillId: String, exp: Int, why: String, g: Gain?): List<String> {
        if (skillId.isBlank() || exp <= 0) return emptyList()
        val s = db.lifeSkillDao().getById(skillId) ?: return emptyList()
        val r = loadRules()
        var level = s.level
        var e = s.exp + max(1, (exp * r.expMult).roundToInt())
        val ups = mutableListOf<String>()
        while (level < r.skillMax && e >= GameMath.skillNeed(level, r)) {
            e -= GameMath.skillNeed(level, r)
            level++
            ups += "${s.name} Lv.$level"
            if (s.linkedOverrideId.isNotBlank()) stepOverride(s.linkedOverrideId)
        }
        if (level >= r.skillMax) e = min(e, GameMath.skillNeed(level, r))
        // v6：跨過 Lv.3／5／8／10 時解鎖被動，附帶的獎勵立刻發放（印章經由 storePlayer 統一入帳）
        s.perks.filter { it.lv > s.level && it.lv <= level }.forEach { perk ->
            g?.notes?.add("解鎖被動：${perk.name}（${perk.text}）")
            pendingPerks.incrementAndGet()
            perk.reward?.let { rw ->
                when (rw.type) {
                    RewardType.SEALS -> pendingSeals.addAndGet(rw.amount)
                    RewardType.TITLE -> unlockTitle(rw.text, rw.partKind, g)
                    RewardType.ITEM -> bagAdd(rw.itemId, max(1, rw.amount), g)
                    RewardType.FRAGMENT -> grantFragment(rw.fragmentId, max(1, rw.amount), g)
                    else -> Unit
                }
            }
        }
        val now = TimeUtil.nowIso()
        db.lifeSkillDao().upsert(s.copy(level = level, exp = e, updatedAt = now))
        db.skillLogDao().upsert(SkillLogEntity(TimeUtil.newId("sl"), s.id, exp, why, now, now))
        g?.skillLevelUps?.addAll(ups)
        return ups
    }

    internal suspend fun stepOverride(id: String) {
        val o = db.realityOverrideDao().getById(id) ?: return
        if (o.mode != OverrideMode.SLIDER) return
        db.realityOverrideDao().upsert(o.copy(current = GameMath.stepToward(o.current, o.target, o.step), updatedAt = TimeUtil.nowIso()))
    }

    /** 依任務關鍵字自動判斷技能。 */
    internal suspend fun guessSkill(q: QuestEntity): String {
        val text = q.title + " " + q.category + " " + q.note
        return db.lifeSkillDao().getAll().firstOrNull { s -> s.keywords.any { k -> k.isNotBlank() && text.contains(k, ignoreCase = true) } }?.id ?: ""
    }

    /** 蓋章：今天第一個章會解鎖每日 3 選 1 寶箱。 */
    internal suspend fun stamp(p: PlayerStateEntity, g: Gain): PlayerStateEntity {
        val first = p.stampedToday == 0
        db.gardenPlotDao().growAll(1)
        var q = p.copy(stampedToday = p.stampedToday + 1)
        if (first && p.chestState == "locked") {
            q = q.copy(chestState = "ready", chestOptions = rollChest())
            g.chestUnlocked = true
        }
        return q
    }

    private suspend fun rollChest(): List<RewardSpec> {
        val pool = db.chestRewardDao().getPool("daily").toMutableList()
        val out = mutableListOf<RewardSpec>()
        repeat(3) {
            val pick = GameMath.weightedPick(pool, random) { it.weight.toDouble() } ?: return@repeat
            pool.remove(pick)
            out += pick.toSpec()
        }
        if (out.isEmpty()) out += RewardSpec(RewardType.BELLS, 100)
        return out
    }

    private fun fmtMult(m: Double): String = if (m % 1.0 == 0.0) m.toInt().toString() else "%.1f".format(m)
}

/** 英文字母後面才空一格 */
fun noteTitle(n: String): String = n + (if (n.last().code < 0x250) " " else "") + "的小紙條"
