// File: app/src/main/java/app/everley/lifaos/ui/LifaViewModel.kt
package app.everley.lifaos.ui

import app.everley.lifaos.ui.i18n.cut
import app.everley.lifaos.audio.Speak
import app.everley.lifaos.ui.components.PicStore
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.everley.lifaos.LifaApp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.NoisePlayer
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.audio.Soundscape
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.data.preferences.NoiseKind
import app.everley.lifaos.data.preferences.ThemeMode
import app.everley.lifaos.data.preferences.UserPrefs
import app.everley.lifaos.data.repository.guideCheck
import app.everley.lifaos.data.repository.guideEnsureInit
import app.everley.lifaos.data.repository.guideSkip
import app.everley.lifaos.data.repository.guideStart
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.Undo
import app.everley.lifaos.widget.LifaWidgets
import app.everley.lifaos.worker.TimerController
import app.everley.lifaos.worker.TimerEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 需要畫面跳出來的回饋：獲得物品彈窗。（一般小訊息走 LifaMessenger 的橫幅。） */
data class RewardPopup(val title: String, val subtitle: String = "", val icon: String = "gift", val colorHex: String = "#FFF563", val gain: Gain? = null, val who: String = "", val cue: Cue = Cue.FANFARE)

class LifaViewModel(app: Application) : AndroidViewModel(app) {
    private val container = LifaApp.container(app)
    val repo: LifaRepository = container.repository
    private val db = repo.db
    private val ctx: Application get() = getApplication()

    private fun <T> Flow<T>.state(initial: T): StateFlow<T> = stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    val prefs: StateFlow<UserPrefs> = container.prefs.prefs.state(UserPrefs())
    val player: StateFlow<PlayerStateEntity> = repo.player.state(PlayerStateEntity())
    private val whoFlow: Flow<Who> = combine(repo.player, db.recordDao().observeKind(Rec.IDENT), db.recordDao().observeKind("meta"), db.ocDao().observeAll()) { p, ids, m, ocs -> Me.who(p, ids, m.firstOrNull { it.id == Me.NOW }, ocs) }
    /** 我的幾個身份，和現在是哪一個：平常一個，茶話裡一個。 */
    val who: StateFlow<Who> = whoFlow.state(Who(listOf(Ident(Me.MAIN, "", main = true)), "", ""))
    /** 現在這個身份看起來的樣子。只拿來顯示名字和頭像，存東西還是用 [player]。 */
    val face: StateFlow<PlayerStateEntity> = combine(repo.player, whoFlow) { p, w -> p.seen(w.app) }.state(PlayerStateEntity())
    val rules: StateFlow<GameRulesEntity> = repo.rules.state(GameRulesEntity())
    val quests: StateFlow<List<QuestEntity>> = repo.quests.state(emptyList())
    val skills: StateFlow<List<LifeSkillEntity>> = db.lifeSkillDao().observeAll().state(emptyList())
    val chains: StateFlow<List<QuestChainEntity>> = db.questChainDao().observeAll().state(emptyList())
    val passInfo: StateFlow<PassInfo> = repo.passInfo.state(PassInfo())
    val passLevels: StateFlow<List<PassLevelEntity>> = db.passLevelDao().observeAll().state(emptyList())
    val weekly: StateFlow<WeeklyProgress> = repo.weekly.state(WeeklyProgress())
    val activeFate: StateFlow<ActiveFate?> = repo.activeFate.state(null)
    val ledger: StateFlow<LedgerSummary> = repo.ledger.state(LedgerSummary())
    val titleText: StateFlow<String> = repo.titleText.state("")
    val unreadMail: StateFlow<Int> = repo.unreadMail.state(0)
    val bosses: StateFlow<List<BossEntity>> = db.bossDao().observeAll().state(emptyList())
    val chests: StateFlow<List<ChestRewardEntity>> = db.chestRewardDao().observeAll().state(emptyList())
    val omikujiSlips: StateFlow<List<OmikujiSlipEntity>> = db.omikujiSlipDao().observeAll().state(emptyList())
    val presets: StateFlow<List<TimerPresetEntity>> = db.timerPresetDao().observeAll().state(emptyList())
    val shop: StateFlow<List<ShopItemEntity>> = db.shopItemDao().observeAll().state(emptyList())
    val vault: StateFlow<List<CoolingVaultEntity>> = db.coolingVaultDao().observeAll().state(emptyList())
    val redemptions: StateFlow<List<RedemptionEntity>> = db.redemptionDao().observeAll().state(emptyList())
    val machines: StateFlow<List<GachaMachineEntity>> = db.gachaMachineDao().observeAll().state(emptyList())
    val prizes: StateFlow<List<GachaPrizeEntity>> = db.gachaPrizeDao().observeAll().state(emptyList())
    val pulls: StateFlow<List<GachaPullEntity>> = db.gachaPullDao().observeAll().state(emptyList())
    val wheels: StateFlow<List<WheelEntity>> = db.wheelDao().observeAll().state(emptyList())
    val recipes: StateFlow<List<CraftRecipeEntity>> = db.craftRecipeDao().observeAll().state(emptyList())
    val fragments: StateFlow<List<FragmentEntity>> = db.fragmentDao().observeAll().state(emptyList())
    val itemDefs: StateFlow<List<ItemDefEntity>> = db.itemDefDao().observeAll().state(emptyList())
    val bag: StateFlow<List<BagEntity>> = db.bagDao().observeAll().state(emptyList())
    val buffs: StateFlow<List<BuffEntity>> = db.buffDao().observeAll().state(emptyList())
    val timer = TimerController.state

    /** 有門檻的任務目前還鎖著的原因（任務、技能、玩家狀態變動時重新計算）。 */
    val locks: StateFlow<Map<String, String>> = combine(repo.quests, db.lifeSkillDao().observeAll(), repo.player) { _, _, _ -> repo.questLocks() }.state(emptyMap())

    /** 這週已兌換的真實獎勵金額（市集頂端的預算條）。 */
    val rewardWeek: StateFlow<Int> = combine(db.redemptionDao().observeAll(), repo.rules) { _, _ -> repo.rewardWeekTwd() }.state(0)

    /** 每週獎勵額度（跟著最近 30 天收入走，或固定金額）。 */
    val budget: StateFlow<RewardBudget> = combine(repo.rules, db.transactionDao().observeAll()) { r, t -> MoneyMath.budget(r, t) }.state(RewardBudget())

    /** 這週還能花多少。 */
    val safe: StateFlow<MoneyMath.Safe> = combine(repo.rules, db.accountDao().observeAll(), db.transactionDao().observeAll(), db.recordDao().observeKind(Rec.BILL)) { r, a, t, b -> MoneyMath.safe(r, a, t, bills = b) }.state(MoneyMath.Safe(0, 0, 0, 0, 0))

    /** 每個 App 圖示上的小數字。 */
    val badges: StateFlow<Map<String, Int>> = badgeFlow(repo, container.prefs.prefs).state(emptyMap())

    /** 「今天」那一條：相關的表動了、過了一分鐘、換了電量，就重新排一次。null 是還在讀。 */
    val day: StateFlow<List<DayItem>?> = combine(
        db.invalidationTracker.createFlow("calendar_events", "records", "quests", "bounties", "social_posts", "social_messages", "reality_overrides"),
        kotlinx.coroutines.flow.flow { while (true) { emit(Unit); kotlinx.coroutines.delay(60_000L - System.currentTimeMillis() % 60_000L + 30L) } },
        container.prefs.prefs.map { it.energy }.distinctUntilChanged(),
    ) { _, _, _ -> }.conflate().map<Unit, List<DayItem>?> { repo.dayItems() }.distinctUntilChanged().flowOn(kotlinx.coroutines.Dispatchers.Default).state(null)

    private val _popup = MutableSharedFlow<RewardPopup>(extraBufferCapacity = 8)
    val popups: SharedFlow<RewardPopup> = _popup.asSharedFlow()

    private var lastLocks: Set<String>? = null

    // ───────────────────────────── Batch 4：通用資料表、動作、鎖 ─────────────────────────────

    /** 給畫面直接讀任何資料表（每張表只建一次 StateFlow，避免重組時重複訂閱）。 */
    val database: app.everley.lifaos.data.local.LifaDatabase get() = db
    private val tableCache = HashMap<String, StateFlow<List<*>>>()
    @Suppress("UNCHECKED_CAST")
    fun <T> table(key: String, source: (app.everley.lifaos.data.local.LifaDatabase) -> Flow<List<T>>): StateFlow<List<T>> =
        tableCache.getOrPut(key) { source(db).state(emptyList()) } as StateFlow<List<T>>

    /** 跑一個會給獎勵的動作；有獎勵就出橫幅。popup = true 時改用「獲得物品」彈窗。 */
    fun act(who: String, icon: String = "check", popup: Boolean = false, title: String = "", block: suspend LifaRepository.() -> Gain?) {
        launch {
            val g = kotlinx.coroutines.withContext(app.everley.lifaos.data.repository.Why(who)) { repo.block() }
            if (g != null) {
                if (popup) _popup.tryEmit(RewardPopup(title.ifBlank { who }, "", icon, "#9DFFB0", g, who)) else gainBanner(g, who, icon)
            }
            refreshAfterChange()
        }
    }

    /** 寫進現實：章蓋在畫面上，獎勵寫在上面的紙條；回呼給的是「第幾天」。 */
    fun writeDown(o: app.everley.lifaos.data.local.entity.RealityOverrideEntity, onDay: (Int) -> Unit = {}) {
        SoundFx.play(Cue.WRITE_IN)
        launch {
            val (g, n) = repo.overrideWrite(o.id)
            onDay(n)
            gainBanner(g, if (n <= 1) "「${o.label}」寫進現實了" else "「${o.label}」寫進現實，第 $n 天", "stamp")
            // 章落下來的那一刻先留給它，別的獎勵等一下再出來
            kotlinx.coroutines.delay(2200)
            refreshAfterChange()
        }
    }

    /** 跑一個沒有獎勵的資料動作。 */
    fun exec(block: suspend LifaRepository.() -> Unit) { launch { repo.block(); refreshAfterChange() } }

    fun popup(p: RewardPopup) { _popup.tryEmit(p) }

    /** 生活計時卡：start／pause／reset，並排好時間到的通知。 */
    fun lifeTimer(id: String, op: String) {
        launch {
            when (op) {
                "start" -> repo.lifeTimerStart(id)?.let { app.everley.lifaos.worker.LifeTimerWorker.schedule(ctx, it.id, it.endAtMs); SoundFx.play(Cue.CLOCK) }
                "pause" -> { repo.lifeTimerPause(id); app.everley.lifaos.worker.LifeTimerWorker.cancel(ctx, id) }
                else -> { repo.lifeTimerReset(id); app.everley.lifaos.worker.LifeTimerWorker.cancel(ctx, id) }
            }
        }
    }

    /** 安全屋（私密空間）這次開啟 App 是否已經解鎖。 */
    private val _havenUnlocked = kotlinx.coroutines.flow.MutableStateFlow(false)
    val havenUnlocked: StateFlow<Boolean> = _havenUnlocked
    fun unlockHaven() { _havenUnlocked.value = true }
    /** 重新上鎖。蓋在最上面的照片和選單也一起收掉，不會留在畫面上。 */
    fun lockHaven() { _havenUnlocked.value = false; app.everley.lifaos.ui.components.Viewer.close(); app.everley.lifaos.ui.components.QuickMenu.close() }
    suspend fun verifyPin(pin: String): Boolean = container.prefs.verifyPin(pin).also { if (it) _havenUnlocked.value = true }

    val prefsStore get() = container.prefs
    val backup get() = container.backup

    /** 改了推播或提醒設定之後，重新排背景工作。 */
    fun reschedule() { launch { app.everley.lifaos.worker.WorkScheduler.scheduleAll(ctx, container.prefs.current()); runCatching { app.everley.lifaos.worker.Reminders.reschedule(ctx) } } }

    fun tarot(question: String) {
        launch {
            val d = repo.drawTarot(question)
            if (d == null) { LifaMessenger.banner("牌庫是空的，先新增幾張牌吧", "塔羅", "cards"); return@launch }
            val tag = d.card.tag.ifBlank { tarotResonance(d.card.number, d.card.nameEn) }
            repo.setResonance(tag, "塔羅：${d.card.name}")
            SoundFx.play(Cue.FLIP)
            _tarot.tryEmit(d)
            refreshAfterChange()
        }
    }
    private val _spread = MutableSharedFlow<List<TarotDraw>>(extraBufferCapacity = 2)
    val tarotSpreads: SharedFlow<List<TarotDraw>> = _spread.asSharedFlow()
    fun tarotThree(question: String) {
        launch {
            val list = repo.threeCardSpread(question)
            if (list.isEmpty()) { LifaMessenger.banner("牌庫至少要有三張牌", "塔羅", "cards"); return@launch }
            repo.setResonance(tarotResonance(list[1].card.number, list[1].card.nameEn).let { t -> list[1].card.tag.ifBlank { t } }, "塔羅三張牌：${list[1].card.name}")
            SoundFx.play(Cue.FLIP)
            _spread.tryEmit(list)
            refreshAfterChange()
        }
    }
    private val _tarot = MutableSharedFlow<TarotDraw>(extraBufferCapacity = 2)
    val tarotDraws: SharedFlow<TarotDraw> = _tarot.asSharedFlow()

    fun sendExpedition(locationId: String, unitType: String, unitId: String, unitName: String, sleepTimer: Boolean) {
        launch {
            when (val o = repo.sendExpedition(locationId, unitType, unitId, unitName)) {
                is ExpeditionOutcome.Sent -> {
                    SoundFx.play(Cue.SHIP_GO)
                    app.everley.lifaos.worker.WorkScheduler.scheduleExpeditionReturn(ctx, o.run.id, o.run.endAt)
                    if (sleepTimer) TimerController.startSleepExpedition(ctx, o.run.id, "$unitName 出發遠征", app.everley.lifaos.util.TimeUtil.parse(o.run.endAt)?.toEpochMilli() ?: System.currentTimeMillis())
                    LifaMessenger.banner("$unitName 出發了，${app.everley.lifaos.util.TimeUtil.friendly(o.run.endAt)}回來", "遠征", "compass")
                }
                is ExpeditionOutcome.Busy -> LifaMessenger.banner("${o.unitName} 已經在路上了", "遠征", "compass")
                else -> Unit
            }
        }
    }
    fun claimExpedition(runId: String) {
        launch {
            when (val o = repo.claimExpedition(runId)) {
                is ExpeditionOutcome.Returned -> {
                    SoundFx.play(Cue.SHIP_BACK)
                    val place = db.expeditionLocationDao().getById(o.run.locationId)?.name ?: "遠方"
                    LifaMessenger.say("${o.run.unitName} 揉著眼睛回來了：「我回來囉！」", "這趟「$place」帶回了：\n" + o.loot.joinToString("\n") { "・$it" }, who = o.run.unitName)
                }
                ExpeditionOutcome.NotReady -> LifaMessenger.banner("還在路上，再等一下", "遠征", "compass")
                else -> Unit
            }
            refreshAfterChange()
        }
    }

    init {
        viewModelScope.launch { repo.rules.collect { Currency.apply(it) } }
        TimerController.load(app)
        viewModelScope.launch {
            prefs.collect { p ->
                Soundscape.use(p)
                PicStore.maxEdge = if (p.bigPhotos) 2600 else 1440
                Haptics.enabled = p.haptics
                if (p.noise != NoiseKind.OFF && NoisePlayer.playing.value != p.noise) NoisePlayer.play(p.noise)
            }
        }
        // 好感度升級時說一聲
        viewModelScope.launch {
            var prev: Map<String, Int>? = null
            db.mailNpcDao().observeAll().collect { list ->
                val now = list.associate { it.id to (it.affinity / 20 + 1).coerceIn(1, 5) }
                prev?.let { old -> list.filter { (now[it.id] ?: 0) > (old[it.id] ?: 99) }.forEach { LifaMessenger.banner("${it.name} 的好感度升到 Lv.${now[it.id]}", "神秘信箱", "heart") } }
                prev = now
            }
        }
        viewModelScope.launch {
            locks.collect { now ->
                val prev = lastLocks
                lastLocks = now.keys
                if (prev == null) return@collect
                val opened = prev - now.keys
                if (opened.isNotEmpty()) {
                    val titles = quests.value.filter { it.id in opened }.map { it.title }
                    LifaMessenger.banner(if (titles.size == 1) "新任務解鎖：「${titles.first()}」" else "解鎖了 ${opened.size} 個新任務", "任務公會", "flag")
                }
            }
        }
        viewModelScope.launch {
            TimerController.events.collect { e ->
                when (e) {
                    is TimerEvent.FocusDone -> {
                        val hit = e.result.hit
                        LifaMessenger.banner(
                            "專注 ${e.minutes} 分鐘完成" + (hit?.let { "，${it.bossName} 受到 ${it.damage} 點傷害${if (it.crit) "（會心一擊！）" else ""}" } ?: ""),
                            if (e.source == "starter") "起步鐘" else "番茄鐘", "timer",
                        )
                        // 綁了任務的番茄鐘：問要不要順便蓋章
                        quests.value.firstOrNull { it.id == e.questId && it.status == QuestStatus.OPEN }?.let { q ->
                            LifaMessenger.ask("專注完成！要順便把「${q.title}」蓋上完成章嗎？", listOf("蓋章！", "還沒做完"), who = "番茄鐘") { k -> if (k == 0) completeQuest(q.id) }
                        }
                        if (hit?.defeated == true) _popup.tryEmit(RewardPopup("擊敗了 ${hit.bossName}！", hit.loot.joinToString("、"), "sword", "#FF7366", e.result.gain, "Boss 討伐", Cue.BOSS_DOWN))
                        refreshAfterChange()
                    }
                    is TimerEvent.Finished -> LifaMessenger.banner(e.text, e.title, "check")
                    is TimerEvent.PhaseChanged -> Unit
                }
            }
        }
    }

    private fun launch(block: suspend () -> Unit) = viewModelScope.launch { block() }

    /** 資料變動後：自動進度、桌面小工具一起更新。 */
    private suspend fun refreshAfterChange() {
        repo.trackSweep().forEach { LifaMessenger.banner("「$it」只差最後一步，去蓋章吧", "任務公會", "flag") }
        val m = repo.milestoneSweep()
        if (m.stamps.isNotEmpty()) {
            val one = m.stamps.singleOrNull()
            _popup.tryEmit(
                if (one != null) RewardPopup("${one.title}印章", one.desc, one.icon, one.colorHex, m.gain, "印章護照", Cue.STAMP_BIG)
                else RewardPopup("蓋了 ${m.stamps.size} 枚新印章", m.stamps.take(6).joinToString("、") { it.title }, "stamp", "#C98F4E", m.gain, "印章護照", Cue.STAMP_BIG),
            )
        }
        m.letters.forEach { (who, subject) -> LifaMessenger.banner("$who 寄來一封信：「$subject」", "神秘信箱", "mail") }
        guideAdvance()
        runCatching { repo.tidy21() }
        runCatching { repo.teaScan() }
        runCatching { repo.think() }
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { LifaWidgets.refreshAll(ctx) }
    }

    private suspend fun guideAdvance() {
        val (step, gain) = repo.guideCheck() ?: return
        if (gain != null) {
            _popup.tryEmit(RewardPopup("島嶼導覽完成！", "之後想重看，設定裡可以再開一次。", "compass", "#17C3AD", gain, IslandGuide.NPC, Cue.ACHIEVE))
        } else {
            val next = IslandGuide.steps.getOrNull(step)
            LifaMessenger.banner("導覽 $step/${IslandGuide.steps.size} 完成！" + (next?.let { "下一步：${it.title}" } ?: ""), IslandGuide.NPC, "compass")
        }
    }

    fun guideTick() = launch { guideAdvance() }

    /** 工具輪「接收暗示」：抽一句肯定語，用宇宙暗示的對話框說出來，並記一次接收。 */
    fun pushAffirmationToSay() = launch {
        val all = db.affirmationDao().getAll()
        val a = all.randomOrNull()
        if (a == null) { LifaMessenger.say("先在肯定語裡放一句喜歡的話吧。", who = "宇宙暗示"); return@launch }
        LifaMessenger.say(a.text, who = "宇宙暗示")
        runCatching { repo.receiveAffirmation(a.id) }
        refreshAfterChange()
    }
    fun guideSkip() = launch { repo.guideSkip() }
    fun guideRestart() = launch { repo.guideStart(); LifaMessenger.banner("島嶼導覽重新開始了，回首頁就能看到。", IslandGuide.NPC, "compass") }

    private fun gainBanner(g: Gain, who: String, icon: String = "check") {
        val lines = g.lines()
        if (lines.isNotEmpty()) LifaMessenger.banner(lines.take(3).joinToString("、"), who, icon)
        if (g.bells > 0) SoundFx.later(300, Cue.COIN_IN, gain = 0.6f)
        if (g.passLevelUp > 0) SoundFx.later(760, Cue.LEVEL)
        g.stickers.lastOrNull()?.let { s -> val d = app.everley.lifaos.data.content.StickerBook.def(s); LifaMessenger.banner(if (d?.word.isNullOrBlank()) "一張新貼紙，收進貼紙簿了" else "新貼紙「${d?.word}」", "貼紙簿", "stk:$s") }
        g.notes.filter { it.startsWith("解鎖被動") || it.startsWith("主線鏈完成") || it.contains("第二階段") }.forEach { n ->
            _popup.tryEmit(RewardPopup(n.substringBefore("（"), n.substringAfter("（", "").removeSuffix("）"), if (n.startsWith("主線鏈")) "flag" else if (n.contains("第二階段")) "sword" else "tree", "#9DFFB0", null, if (n.startsWith("主線鏈")) "任務公會" else "技能樹"))
        }
        if (g.chestUnlocked) LifaMessenger.banner("今天的第一個章！每日寶箱打開了", "島嶼", "chest")
        if (g.passLevelUp > 0) LifaMessenger.banner("季節通行證升到 Lv.${g.passLevelUp}", "通行證", "star")
    }

    /** 匯入或還原之後：提醒、冷靜箱、遠征照新的資料重新排好，換手機的第一天也會準時叫。 */
    fun afterImport() = launch {
        val w = app.everley.lifaos.worker.WorkScheduler
        fun ahead(iso: String) = app.everley.lifaos.util.TimeUtil.millisUntil(iso) > 0
        runCatching { app.everley.lifaos.worker.Reminders.reschedule(ctx) }
        runCatching { repo.database.coolingVaultDao().getAll().filter { it.status == app.everley.lifaos.data.local.entity.VaultStatus.COOLING && ahead(it.unlockAt) }.forEach { w.scheduleVaultUnlock(ctx, it.title, it.unlockAt) } }
        runCatching { repo.database.expeditionRunDao().getAll().filter { it.state == app.everley.lifaos.data.local.entity.RunState.AWAY && ahead(it.endAt) }.forEach { w.scheduleExpeditionReturn(ctx, it.id, it.endAt) } }
        onResume()
    }

    /** 回到前景：跨日整理、奇遇刷新、遠征檢查；有歡迎訊息就播一次。 */
    fun onResume() = launch {
        Speak.retry()
        repo.rollover()
        repo.tickFate()
        repo.tickExpeditions()
        runCatching { repo.teaTick() }
        runCatching { repo.peek() }
        TimerController.reattach(ctx)
        viewModelScope.launch { kotlinx.coroutines.delay(8_000); runCatching { backup.snapshotIfNeeded() }; runCatching { backup.folderBackupIfNeeded() }; runCatching { if (app.everley.lifaos.util.TimeUtil.today().dayOfWeek == java.time.DayOfWeek.MONDAY) backup.cleanMedia() } }  // 每日快照等畫面穩了再寫
        repo.guideEnsureInit()
        val p = repo.player.first()
        if (p.pendingWelcome.isNotBlank()) {
            _popup.tryEmit(RewardPopup(p.pendingWelcome, p.pendingWelcomeText, "leaf", "#9DFFB0", null, "島嶼"))
            repo.consumeWelcome()
        }
        refreshAfterChange()
    }

    // ───────────────────────────── 任務 ─────────────────────────────

    fun completeQuest(id: String) = launch {
        val (out, t) = repo.undoable { this.completeQuest(id) }
        when (val o = out) {
            is QuestOutcome.Completed -> { SoundFx.play(streak()); Haptics.stamp(ctx); gainBanner(o.gain, "蓋章成功：${o.quest.title}", "stamp"); offerUndo("蓋章了「${o.quest.title.cut(14)}」", "stamp", t) }
            is QuestOutcome.Progressed -> { SoundFx.play(Cue.STEP); LifaMessenger.banner("${o.quest.progress}/${o.quest.target}，一步一步來", o.quest.title, "flag") }
            is QuestOutcome.Locked -> LifaMessenger.banner("這個任務還鎖著：${o.reason}", "任務公會", "lock")
            QuestOutcome.AlreadyDone, QuestOutcome.NotFound -> Unit
        }
        refreshAfterChange()
    }
    private var doneRow = 0
    private var doneAt = 0L
    /** 半小時內連著做完，每到第三件就換成比較長的那一聲。 */
    private fun streak(): Cue {
        val now = System.currentTimeMillis()
        doneRow = if (now - doneAt < 30 * 60_000L) doneRow + 1 else 1
        doneAt = now
        return if (doneRow % 3 == 0) Cue.STREAK else Cue.STAMP
    }
    fun undoQuest(id: String) = launch { repo.undoQuest(id); SoundFx.play(Cue.UNDO) }

    /** 在「今天」打勾，再點一次是取消；十秒內可以復原。任務走原本的蓋章。 */
    fun tickDay(i: DayItem) {
        if (i.kind == DayKind.QUEST && !i.done) { completeQuest(i.ref); return }
        SoundFx.play(when { i.done -> Cue.UNCHECK; i.kind == DayKind.CHORES -> Cue.KIBBLE; i.kind == DayKind.MED -> Cue.PILL; else -> Cue.CHECK })
        if (!i.done) Haptics.stamp(ctx)
        launch {
            val (g, t) = repo.undoable { this.dayTick(i) }
            if (g != null) gainBanner(g, i.title, "stamp")
            if (!i.done) offerUndo("做好了「${i.title.cut(14)}」", i.icon, t)
            refreshAfterChange()
        }
    }
    /** 改天：往左滑，或在選單裡點。 */
    fun laterDay(i: DayItem) {
        SoundFx.play(Cue.BASKET)
        launch { val (_, t) = repo.undoable { this.dayLater(i) }; offerUndo(if (i.kind == DayKind.QUEST) "放進「改天再試」了" else "「${i.title.cut(12)}」明天再說", "leaf", t); refreshAfterChange() }
    }
    fun laterQuest(id: String) = launch { val (_, t) = repo.undoable { setQuestStatus(id, QuestStatus.LATER) }; SoundFx.play(Cue.BASKET); offerUndo("放進「改天再試」了", "leaf", t) }
    fun reviveQuest(id: String) = launch { repo.setQuestStatus(id, QuestStatus.OPEN) }
    fun toggleSubtask(q: String, s: String) = launch {
        repo.toggleSubtask(q, s)
        val quest = db.questDao().getById(q) ?: return@launch
        SoundFx.play(if (quest.subtasks.firstOrNull { it.id == s }?.done == false) Cue.UNCHECK else Cue.CHECK)
        if (quest.status == QuestStatus.OPEN && quest.subtasks.isNotEmpty() && quest.subtasks.all { it.done })
            LifaMessenger.ask("「${quest.title}」的小步驟都勾完了！要把整個任務蓋上完成章嗎？", listOf("蓋章！", "再等等"), who = "任務公會") { k -> if (k == 0) completeQuest(q) }
    }
    fun setEnergy(m: EnergyMode) = launch { repo.setEnergy(m); repo.logEnergy(m); SoundFx.play(Cue.BATTERY) }
    /** 一句話放好：有聲音、十秒內可以復原；有時間的順便把鬧鈴排好。 */
    fun say(s: app.everley.lifaos.util.Said) = say(listOf(s))
    fun say(l: List<app.everley.lifaos.util.Said>) = launch {
        if (l.isEmpty()) return@launch
        val (done, t) = repo.undoable { applyMany(l) }
        SoundFx.play(when (l[0].kind) { app.everley.lifaos.util.SaidKind.SPEND, app.everley.lifaos.util.SaidKind.EARN -> Cue.RECEIPT; app.everley.lifaos.util.SaidKind.DONE -> streak(); else -> Cue.SAVE })
        done.gain?.let { gainBanner(it, done.text, "stamp") }
        offerUndo(done.text, done.icon, t)
        runCatching { app.everley.lifaos.worker.Reminders.reschedule(ctx) }
        refreshAfterChange()
    }

    suspend fun samples(): Samples = repo.samples()
    /** 範例問過了：不要的收走，十秒內可以拿回來。 */
    fun samplesDone(drop: Set<String>, quiet: Boolean = false) = launch {
        val (_, t) = repo.undoable { this.samplesDone(drop) }
        if (!quiet && drop.isNotEmpty()) { SoundFx.play(Cue.BROOM); offerUndo("收走了 ${drop.size} 件範例", "basket", t) }
        runCatching { app.everley.lifaos.worker.Reminders.reschedule(ctx) }
        refreshAfterChange()
    }
    fun firstFill(f: FirstFill) = launch {
        val (_, t) = repo.undoable { this.firstFill(f) }
        SoundFx.play(Cue.STAMP_BIG); offerUndo("填好了", "check", t)
        runCatching { app.everley.lifaos.worker.Reminders.reschedule(ctx) }
        refreshAfterChange()
    }

    /** 一次丟掉好幾筆（整塊板子、整間聊天室）：能復原，也會留在「最近刪除」。 */
    fun bin(name: String, text: String = "丟掉了「${name.take(14)}」", block: suspend LifaRepository.() -> Unit) = launch { val t = repo.bin(name, block); SoundFx.play(Cue.DELETE); offerUndo(text, "x", t); refreshAfterChange() }
    fun unbin(i: app.everley.lifaos.data.local.Trash.Item) = launch {
        val ok = runCatching { repo.unbin(i) }.getOrDefault(false); if (ok) SoundFx.play(Cue.UNDO)
        LifaMessenger.banner(if (ok) "放回原本的地方了" else "這一筆放不回去，它的格式和現在的版本不一樣", i.name.ifBlank { "最近刪除" }, if (ok) "check" else "x")
        runCatching { app.everley.lifaos.worker.Reminders.reschedule(ctx) }; refreshAfterChange()
    }

    /** 做一件事，十秒內可以復原；聲音由呼叫的人先放。 */
    fun undoable(text: String, icon: String = "check", block: suspend LifaRepository.() -> Unit) = launch {
        val (_, t) = repo.undoable { block() }
        offerUndo(text, icon, t); refreshAfterChange()
    }

    /** 空白頁：放一份範例進來改 */
    fun starter(id: String) = launch { val l = app.everley.lifaos.ui.components.Starter.of(id); if (l.isEmpty()) return@launch; val (_, t) = repo.undoable { l.forEach { save(it) } }; SoundFx.play(Cue.SAVE); offerUndo("放了一份範例，點它就能改成你的", "copy", t); refreshAfterChange() }

    /** 放進一筆新的東西，十秒內可以拿回來。 */
    fun put(item: Any, text: String, icon: String = "check") = launch {
        val (_, t) = repo.undoable { save(item) }
        alarms(item); SoundFx.play(Cue.SAVE); offerUndo(text, icon, t)
        refreshAfterChange()
    }

    // ───────────────────────────── 寶箱、通行證、奇遇、Boss ─────────────────────────────

    fun openChest(index: Int) = launch {
        when (val o = repo.openDailyChest(index)) {
            is ClaimOutcome.Claimed -> _popup.tryEmit(RewardPopup("每日寶箱", "今天的你值得這份小禮物", "chest", "#FFB84D", o.gain, "島嶼", Cue.CHEST))
            is ClaimOutcome.NotYet -> LifaMessenger.banner(o.reason, "每日寶箱", "chest")
            else -> Unit
        }
    }
    fun claimWeekly(id: String) = launch { (repo.claimWeeklyChest(id) as? ClaimOutcome.Claimed)?.let { _popup.tryEmit(RewardPopup("週寶箱", "這週辛苦了", "chest", "#C98A3F", it.gain, "每週進度", Cue.CHEST)) } }
    fun claimPass(id: String) = launch { (repo.claimPassLevel(id) as? ClaimOutcome.Claimed)?.let { SoundFx.play(Cue.PASS); gainBanner(it.gain, "通行證獎勵", "star") } }
    fun claimAllPass() = launch { val g = repo.claimAllPass(); if (!g.isEmpty) _popup.tryEmit(RewardPopup("一次領完通行證獎勵", "", "star", "#FFF563", g, "季節通行證", Cue.PASS)) }
    fun acceptFate() = launch { repo.acceptFate(); SoundFx.play(Cue.PICK) }
    fun spawnFate() = launch {
        val f = repo.spawnFateNow()
        if (f == null) LifaMessenger.banner("奇遇卡池是空的，先新增或啟用一個吧", "突發奇遇", "balloon")
        else { SoundFx.play(Cue.FATE); LifaMessenger.banner("一${if (f.kind == "pigeon") "隻信鴿" else "顆氣球"}飄過來了：「${f.title}」", "突發奇遇", if (f.kind == "pigeon") "send" else "balloon") }
    }
    fun dismissFate() = launch { repo.dismissFate() }
    fun completeFate() = launch { repo.completeFate()?.let { gainBanner(it, "奇遇完成", "balloon") }; refreshAfterChange() }
    fun bossStep(bossId: String, stepId: String) = launch {
        val hit = repo.bossStep(bossId, stepId) ?: return@launch
        if (!hit.defeated) SoundFx.play(if (hit.crit) Cue.HIT_BIG else Cue.HIT)
        if (hit.defeated) _popup.tryEmit(RewardPopup("擊敗了 ${hit.bossName}！", hit.loot.joinToString("、"), "sword", "#FF7366", null, "Boss 討伐", Cue.BOSS_DOWN))
        else LifaMessenger.banner("${hit.bossName} 還剩 ${hit.hpLeft}/${hit.hpMax}", "Boss 討伐", "sword")
    }
    fun setTargetBoss(id: String) = launch { repo.setTargetBoss(id); LifaMessenger.banner("鎖定新的目標了，專注與相關任務都會打牠", "Boss 討伐", "sword") }
    fun rematchBoss(id: String) = launch { repo.rematchBoss(id) }

    // ───────────────────────────── 計時器 ─────────────────────────────

    fun startStarter(questId: String = "", label: String = "") { TimerController.startStarter(ctx, questId, label); SoundFx.play(Cue.CLOCK) }
    fun startPomodoro(work: Int, rest: Int, rounds: Int, questId: String = "", label: String = "") { TimerController.startPomodoro(ctx, work, rest, rounds, questId, label); SoundFx.play(Cue.CLOCK) }
    fun startPreset(p: TimerPresetEntity) {
        if (p.kind == "pomodoro") startPomodoro(p.workMin, p.breakMin, p.rounds, label = p.name)
        else { TimerController.startLife(ctx, p.name, p.workMin); SoundFx.play(Cue.CLOCK) }
    }
    fun pauseTimer() = TimerController.pause(ctx)
    fun resumeTimer() = TimerController.resume(ctx)
    fun skipTimer() = TimerController.skip(ctx)
    fun stopTimer() = TimerController.stop(ctx)
    fun completeTimer() = TimerController.complete(ctx)

    // ───────────────────────────── 市集 ─────────────────────────────

    fun buy(item: ShopItemEntity) = launch {
        when (val o = repo.buyItem(item.id)) {
            is BuyOutcome.Redeemed -> { SoundFx.play(Cue.COIN_OUT); _popup.tryEmit(RewardPopup(o.title, "兌換券放進口袋了，想用的時候再用", "gift", "#FDC0C7", null, "商城", Cue.GIFT)) }
            is BuyOutcome.Cooling -> LifaMessenger.banner(
                if (o.reason == "budget") "這週的獎勵額度到了，「${item.title}」先放進冷靜箱，下週一亮起來" else "「${item.title}」先放進冷靜箱，${app.everley.lifaos.util.TimeUtil.friendly(o.unlockAt)}可以兌換",
                "冷靜箱", "lock",
            ).also { app.everley.lifaos.worker.WorkScheduler.scheduleVaultUnlock(ctx, item.title, o.unlockAt) }
            is BuyOutcome.NeedBells -> LifaMessenger.banner("鈴錢還差 ${o.missing}，再蓋幾個章就到了", "商城", "bells")
            is BuyOutcome.NeedSeals -> LifaMessenger.banner("星輝印章還差 ${o.missing} 枚", "商城", "star")
            is BuyOutcome.NeedDeposit -> LifaMessenger.banner("要先存到 ${GameMath.formatNt(o.goal)}（現在 ${GameMath.formatNt(o.have)}），慢慢來", "商城", "bells")
            is BuyOutcome.LedgerShort -> LifaMessenger.banner("帳本可用餘額 ${GameMath.formatNt(o.available)}，先不急", "商城", "wallet")
            BuyOutcome.AlreadyCooling -> LifaMessenger.banner("它已經在冷靜箱裡等你了", "冷靜箱", "lock")
            is BuyOutcome.StillCooling -> LifaMessenger.banner("還在冷靜中，${app.everley.lifaos.util.TimeUtil.friendly(o.unlockAt)}可以兌換", "冷靜箱", "lock")
            is BuyOutcome.AboveWeeklyCap -> LifaMessenger.banner("這項需 NT$ ${o.cost}，高於每週額度 NT$ ${o.limit}。可先收藏，不必兌換。", "每週預算", "wallet")
            BuyOutcome.NotFound -> Unit
        }
    }
    fun redeemVault(v: CoolingVaultEntity) = launch {
        when (val o = repo.redeemVault(v.id)) {
            is BuyOutcome.Redeemed -> { SoundFx.play(Cue.COIN_OUT); _popup.tryEmit(RewardPopup(o.title, "等過了還是想要，那就安心兌換", "gift", "#FDC0C7", null, "冷靜箱", Cue.GIFT)) }
            is BuyOutcome.StillCooling -> LifaMessenger.banner("還在冷靜中，${app.everley.lifaos.util.TimeUtil.friendly(o.unlockAt)}可以兌換", "冷靜箱", "lock")
            is BuyOutcome.NeedBells -> LifaMessenger.banner("鈴錢還差 ${o.missing}", "冷靜箱", "bells")
            is BuyOutcome.AboveWeeklyCap -> LifaMessenger.banner("仍高於每週額度 NT$ ${o.limit}，保留願望即可。", "每週預算", "wallet")
            else -> LifaMessenger.banner("現在還不能兌換這一項", "冷靜箱", "lock")
        }
    }
    /** 慢慢買：從哪一頁放進冷靜箱都一樣，時間到會通知一次。 */
    fun putSlow(title: String, price: Int, image: String, note: String) = exec { val x = slowBuy(title, price, image, note); app.everley.lifaos.worker.WorkScheduler.scheduleVaultUnlock(ctx, x.title, x.unlockAt) }
    fun slowAgain(id: String) = exec { slowBuyLater(id); database.coolingVaultDao().getById(id)?.let { app.everley.lifaos.worker.WorkScheduler.scheduleVaultUnlock(ctx, it.title, it.unlockAt) } }
    fun releaseVault(v: CoolingVaultEntity) = launch { app.everley.lifaos.worker.WorkScheduler.cancelVaultUnlock(ctx, v.title); val g = repo.releaseVault(v.id); gainBanner(g, "放下也很棒：${v.title}", "leaf") }
    fun useRedemption(r: RedemptionEntity, used: Boolean, actualPaid:Long? = null) = launch {
        val result=repo.markRedemptionUsed(r.id,used,r.usedAt.isNotBlank(),actualPaid)
        if(result.changed){
            if(used) SoundFx.play(Cue.TICKET)
            val note=when{
                result.expenseRecorded -> "已使用，實際支出也記好了。"
                used&&result.existingExpense -> "已使用，原本的支出紀錄保留，沒有重複記帳。"
                used -> "已標記使用。"
                result.existingExpense -> "改回未使用；原本的支出紀錄仍保留。"
                else -> "已改回未使用。"
            }
            LifaMessenger.banner(note,"口袋","ticket")
        }
        refreshAfterChange()
    }

    private val _pullResult = MutableSharedFlow<PullOutcome.Pulled>(extraBufferCapacity = 2)
    val pullResults: SharedFlow<PullOutcome.Pulled> = _pullResult.asSharedFlow()
    private val _pullPending=MutableStateFlow(false)
    val pullPending:StateFlow<Boolean> = _pullPending.asStateFlow()
    fun pull(machineId: String, count: Int) = launch {
        if(!_pullPending.compareAndSet(false,true))return@launch
        try{when (val o = repo.pullGacha(machineId, count)) {
            is PullOutcome.Pulled -> { SoundFx.play(Cue.GACHA_TURN); _pullResult.tryEmit(o) }
            is PullOutcome.NotEnough -> LifaMessenger.banner(o.reason, "扭蛋機", "gacha")
        }
        refreshAfterChange()}finally{_pullPending.value=false}
    }

    private val _spin = MutableSharedFlow<SpinOutcome.Spun>(extraBufferCapacity = 2)
    val spins: SharedFlow<SpinOutcome.Spun> = _spin.asSharedFlow()
    fun spin(wheelId: String) = launch {
        when (val o = repo.spinWheel(wheelId)) {
            is SpinOutcome.Spun -> _spin.tryEmit(o)
            is SpinOutcome.Empty -> LifaMessenger.banner(o.reason, "命運轉盤", "wheel")
        }
    }
    private val _omikuji = MutableSharedFlow<OmikujiOutcome.Drawn>(extraBufferCapacity = 1)
    val omikujiDraws: SharedFlow<OmikujiOutcome.Drawn> = _omikuji.asSharedFlow()
    fun omikuji() = launch {
        when (val o = repo.drawOmikuji()) {
            is OmikujiOutcome.Drawn -> _omikuji.tryEmit(o)
            is OmikujiOutcome.NeedBells -> LifaMessenger.banner("再抽一次需要 ${o.cost} 鈴錢", "神社籤詩", "bells")
            OmikujiOutcome.Empty -> LifaMessenger.banner("籤筒是空的，先新增幾張籤詩吧", "神社籤詩", "scroll")
        }
    }

    // ───────────────────────────── 工坊與道具 ─────────────────────────────

    fun craft(id: String) = launch {
        when (val o = repo.craft(id)) {
            is CraftOutcome.Crafted -> _popup.tryEmit(RewardPopup(o.recipe.name, "合成成功！", "hammer", "#D98F3E", o.gain, "鍊金工坊", Cue.BREW_DONE))
            is CraftOutcome.Missing -> LifaMessenger.banner(o.lines.joinToString("、"), "鍊金工坊", "hammer")
            is CraftOutcome.NeedDeposit -> LifaMessenger.banner("要先存到 ${GameMath.formatNt(o.goal)}", "鍊金工坊", "bells")
            CraftOutcome.NotFound -> Unit
        }
        refreshAfterChange()
    }

    private val _needTag = MutableSharedFlow<ItemDefEntity>(extraBufferCapacity = 1)
    val needTag: SharedFlow<ItemDefEntity> = _needTag.asSharedFlow()
    fun useItem(id: String, tag: String = "") = launch {
        when (val o = repo.useItem(id, tag)) {
            is ItemUseOutcome.Used -> _popup.tryEmit(RewardPopup("使用了「${o.item.name}」", o.item.desc, o.item.icon, o.item.colorHex, o.gain, "道具袋", Cue.GLOW))
            is ItemUseOutcome.NeedTag -> _needTag.tryEmit(o.item)
            ItemUseOutcome.Empty -> LifaMessenger.banner("這個道具用完了", "道具袋", "gift")
        }
    }
    fun setResonance(tag: String, source: String) = launch {
        repo.setResonance(tag, source)
        LifaMessenger.banner("今日共鳴：${LifaTags.name(tag)}（$source）。這類任務今天技能經驗 +50%、鈴錢 +20%", "今日共鳴", LifaTags.get(tag)?.icon ?: "sparkle")
    }

    // ───────────────────────────── 萬用 CRUD ─────────────────────────────

    fun save(item: Any, label: String = "") { launch { repo.save(item); alarms(item); if (label.isNotEmpty()) LifaMessenger.banner("收好了：$label", "", "check"); refreshAfterChange() } }
    fun delete(item: Any) {
        launch {
            val name = repo.nameOf(item)
            val t = repo.bin(name) { delete(item) }
            alarms(item); SoundFx.play(Cue.DELETE)
            offerUndo(if (name.isBlank()) "丟掉了" else "丟掉了「${name.take(14)}」", "x", t)
        }
    }

    /** 在下面停十秒「復原」。號碼是 0 就代表這次不能反悔，什麼都不顯示。 */
    fun offerUndo(text: String, icon: String, token: Int) { if (token != 0) Undo.offer(text, icon) { undoNow(token) } }
    private fun undoNow(token: Int) = launch {
        if (repo.undo(token)) { SoundFx.play(Cue.UNDO); runCatching { app.everley.lifaos.worker.Reminders.reschedule(ctx) }; LifaWidgets.refreshAll(ctx) }
        else LifaMessenger.banner("中間又做了別的事，這一件回不去了", "復原", "refresh")
    }

    /** 跑一個會給獎勵、而且十秒內可以反悔的動作。 */
    fun actUndo(who: String, icon: String = "check", text: String = who, block: suspend LifaRepository.() -> Gain?) {
        launch {
            val (g, t) = kotlinx.coroutines.withContext(app.everley.lifaos.data.repository.Why(who)) { repo.undoable { block() } }
            if (g != null) gainBanner(g, who, icon)
            offerUndo(text, icon, t)
            refreshAfterChange()
        }
    }
    /** 做完就回流：一張小卡說記到哪裡了，可以去看，也可以復原。[block] 回 null 代表這次沒有新東西，就安靜。 */
    fun did(text: String, icon: String, where: String, route: String, popup: String = "", block: suspend LifaRepository.() -> Gain?) {
        launch {
            val (g, t) = kotlinx.coroutines.withContext(app.everley.lifaos.data.repository.Why(text)) { repo.undoable { block() } }
            if (g == null) { refreshAfterChange(); return@launch }
            if (popup.isNotBlank()) _popup.tryEmit(RewardPopup(popup, "", icon, "#9DFFB0", g, text)) else gainBanner(g, text, icon)
            app.everley.lifaos.ui.components.Undo.done(text, icon, where, route, if (t != 0) ({ undoNow(t); Unit }) else null)
            refreshAfterChange()
        }
    }
    /** 提醒改了就重新排下一次的鬧鈴，不管是從哪一頁改的。 */
    private suspend fun alarms(item: Any) {
        if (item is app.everley.lifaos.data.local.entity.CalendarEventEntity || item is app.everley.lifaos.data.local.entity.RecordEntity && item.kind == app.everley.lifaos.data.local.entity.Rec.REMIND) runCatching { app.everley.lifaos.worker.Reminders.reschedule(ctx) }
    }

    // ───────────────────────────── 設定（主題永遠免費） ─────────────────────────────

    fun setTheme(t: ThemeMode) = launch { container.prefs.setTheme(t) }
    fun setLowStim(v: Boolean) = launch { container.prefs.setLowStim(v) }
    fun setNoise(n: NoiseKind) = launch { container.prefs.setNoise(n); if (n == NoiseKind.OFF) NoisePlayer.stop() else NoisePlayer.play(n) }
}
