// File: app/src/main/java/app/everley/lifaos/ui/screens/quests/GuildScreen.kt
package app.everley.lifaos.ui.screens.quests

import app.everley.lifaos.ui.components.growSoft
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.data.repository.DayMath
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.planId
import app.everley.lifaos.data.repository.planSkip
import app.everley.lifaos.data.repository.saidQuest
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.home.SayAsk
import app.everley.lifaos.ui.screens.home.SayBox
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.screens.common.rewardText
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.LifeSkillEntity
import app.everley.lifaos.data.local.entity.PlayerStateEntity
import app.everley.lifaos.data.local.entity.QuestChainEntity
import app.everley.lifaos.data.local.entity.QuestEntity
import app.everley.lifaos.data.local.entity.QuestStatus
import app.everley.lifaos.data.local.entity.QuestTier
import app.everley.lifaos.data.local.entity.Subtask
import app.everley.lifaos.data.repository.LifaTags
import app.everley.lifaos.data.repository.Links
import app.everley.lifaos.data.repository.resonanceToday
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.FormValues
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.quickHold
import app.everley.lifaos.ui.components.bool
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.CostRow
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.TagPill
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

private val TIER_ICON = mapOf(
    QuestTier.FATE to "balloon", QuestTier.DAILY to "sun", QuestTier.WEEKLY to "sword", QuestTier.MONTHLY to "moon",
    QuestTier.SEASONAL to "leaf", QuestTier.YEARLY to "crown", QuestTier.MAIN to "flag", QuestTier.LOW to "bed",
)
private const val TAB_CHAINS = "chains"
private const val TAB_THIRTY = "thirty"
private const val TAB_LATER = "later"

/**
 * 任務公會：六階金字塔（＋主線目標、低電量微任務）、主線鏈、改天再試籃。
 * 鎖著的任務會寫清楚「差什麼」；隱藏任務只露出提示。
 */
@Composable
fun GuildScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val quests by vm.quests.collectAsStateWithLifecycle()
    val skills by vm.skills.collectAsStateWithLifecycle()
    val chains by vm.chains.collectAsStateWithLifecycle()
    val locks by vm.locks.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    var tab by rememberSaveable(scope.sub) { mutableStateOf(if (scope.sub == "main30") TAB_THIRTY else if (scope.sub == "week") QuestTier.WEEKLY else QuestTier.DAILY) }
    var editing by remember { mutableStateOf<QuestEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    val fates = vm.rows("fates") { it.fateDao().observeAll() }
    val activeFate by vm.activeFate.collectAsStateWithLifecycle()
    val fragments by vm.fragments.collectAsStateWithLifecycle()
    var editFate by remember { mutableStateOf<app.everley.lifaos.data.local.entity.FateEntity?>(null) }
    var newFate by remember { mutableStateOf(false) }
    val seasonId = remember { TimeUtil.seasonOf().id }
    var more by rememberSaveable(tab) { mutableStateOf(false) }
    // 今天三件和首頁、桌面小工具是同一批：前一晚先放好的優先，換一批也一起換
    val plan = vm.recs(app.everley.lifaos.data.local.entity.Rec.PLAN).firstOrNull { it.id == planId(TimeUtil.today()) }
    var swap by rememberSaveable(tab) { androidx.compose.runtime.mutableIntStateOf(0) }
    var draft by remember { mutableStateOf<QuestEntity?>(null) }
    fun ask() { val t = if (tab in QuestTier.pyramid && tab != QuestTier.FATE) tab else QuestTier.DAILY; SayBox.open(SayAsk("quest", tier = t, onMore = { s -> draft = saidQuest(s, t) })) }

    val tierOptions = QuestTier.pyramid.map { t ->
        ChipOption(t, QuestTier.label(t), TIER_ICON[t])
    } + ChipOption(TAB_THIRTY, "三十天", "seal") + ChipOption(TAB_CHAINS, "主線鏈", "flag") +
        ChipOption(TAB_LATER, "改天再試", "leaf", quests.count { it.status == QuestStatus.LATER })

    app.everley.lifaos.ui.components.Thumb("新任務") { creating = true }
    val board = rememberWeekBoard(scope)
    Column {
        ScreenList {
            item { ChoiceChipRow(tierOptions, tab, { tab = it }) }
            when (tab) {
                TAB_THIRTY -> item(key = "m30") { ThirtyBoard(scope) }
                TAB_CHAINS -> chainSection(quests, chains, locks, vm) { editing = it }
                QuestTier.FATE -> fateSection(vm, fates, activeFate, player.fateNextAt, player.stats["fatesDone"] ?: 0, { newFate = true }) { editFate = it }
                TAB_LATER -> {
                    val later = quests.filter { it.status == QuestStatus.LATER }
                    if (later.isEmpty()) item { EmptyState("改天再試籃是空的。放進來的任務不會過期，也不會扣任何東西。", icon = "leaf", action = { NookButton("看今天的", { tab = QuestTier.DAILY }, icon = "flag") }) }
                    later.forEach { q ->
                        item(key = q.id) {
                            LifaCard {
                                Text(q.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                                Text(QuestTier.label(q.tier), style = MaterialTheme.typography.bodySmall, color = p.ink2)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NookButton("拿回來", { vm.reviveQuest(q.id) }, Modifier.weight(1f), icon = "refresh")
                                    NookButton("編輯", { editing = q }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "edit")
                                }
                            }
                        }
                    }
                }
                else -> {
                    val whole = quests.filter { it.tier == tab }
                    val otherSeason = if (tab == QuestTier.SEASONAL) whole.filter { it.season.isNotBlank() && it.season != seasonId } else emptyList()
                    val inTier = if (otherSeason.isEmpty()) whole else whole - otherSeason.toSet()
                    val later = inTier.filter { it.status == QuestStatus.LATER }
                    val open = inTier.filter { it.status == QuestStatus.OPEN && it.id !in locks }
                    val locked = inTier.filter { it.status == QuestStatus.OPEN && it.id in locks }
                    val done = inTier.filter { it.status == QuestStatus.DONE }
                    if (tab == QuestTier.WEEKLY) item(key = "board") { WeekBoardCard(scope, board) }
                    // 一次只放三件在眼前，其他的收在「還想看」裡
                    val few = open.size > 4
                    val doneToday = if (tab == QuestTier.DAILY) done.count { it.doneAt.startsWith(TimeUtil.todayKey()) } else 0
                    val slots = if (!few) open.size else (3 - doneToday).coerceAtLeast(0)
                    item {
                        SectionHeader(if (few && tab == QuestTier.DAILY) "今天三件" else "${QuestTier.label(tab)}　${done.size}/${open.size + done.size}") {
                            if (few && slots > 0) NookButton("換一批", { if (tab == QuestTier.DAILY) vm.exec { planSkip(slots) } else swap += slots }, kind = ButtonKind.GHOST, icon = "refresh", small = true)
                        }
                    }
                    if (open.isEmpty() && locked.isEmpty()) item { EmptyState(if (done.isEmpty()) "這一階還沒有任務，點「新增」放一個進來。" else "這一階都蓋好章了！", icon = "flag") }
                    val recIds = GameMath.recommended(open, prefs.energy, 3).map { it.id }.toSet()
                    val recLabel = when (prefs.energy) { app.everley.lifaos.data.preferences.EnergyMode.LOW -> "低門檻推薦"; app.everley.lifaos.data.preferences.EnergyMode.SURGE -> "導流推薦"; else -> "推薦" }
                    val ordered = open.sortedBy { if (it.id in recIds) 0 else 1 }
                    val first = if (few && tab == QuestTier.DAILY) DayMath.three(quests, locks.keys, prefs.energy, plan).filter { it.tier == tab } else emptyList()
                    val at = if (few && tab != QuestTier.DAILY && ordered.isNotEmpty()) swap % ordered.size else 0
                    val spun = first + (ordered.drop(at) + ordered.take(at)).filter { q -> first.none { it.id == q.id } }
                    val rest = if (few) spun.drop(slots) else emptyList()
                    if (few && slots == 0) item(key = "three_done") {
                        LifaCard(accent = p.leaf) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                LifaIcon("teacup", null, size = 46.dp); Spacer(Modifier.width(12.dp))
                                Column { Text("今天的三件做完了", style = MaterialTheme.typography.titleMedium, color = p.ink); Text("剩下的時間都是你的。還有力氣的話，下面還有。", style = MaterialTheme.typography.bodySmall, color = p.ink2) }
                            }
                        }
                    }
                    (if (more) spun else spun.take(slots)).forEach { q ->
                        item(key = q.id) {
                            // 往右滑是蓋章，往左滑是改天，五秒內可以復原
                            app.everley.lifaos.ui.screens.today.SwipeRow({ vm.completeQuest(q.id) }, { vm.laterQuest(q.id) }, 26.dp) { QuestCard(
                                q, skills, player, null, onStamp = { vm.completeQuest(q.id) }, onLater = { vm.laterQuest(q.id) }, onToggleSub = { vm.toggleSubtask(q.id, it) }, onEdit = { editing = q },
                                chainName = chains.firstOrNull { it.id == q.chainId }?.name, recommended = if (q.id in recIds) recLabel else null,
                                onStarter = { vm.startStarter(q.id); scope.open("timers") }, dropName = fragments.firstOrNull { it.id == q.dropFragmentId }?.name,
                            ) }
                        }
                    }
                    if (rest.isNotEmpty()) item(key = "more") {
                        app.everley.lifaos.ui.components.ListRow(if (more) "收回去，只看三件" else "還想看（${rest.size} 件）", subtitle = if (more) "" else "沒看也沒關係，它們不會過期", icon = "basket", onClick = { more = !more })
                    }
                    // 電量、共鳴、寶箱排在今天要做的下面
                    if (tab == QuestTier.DAILY && board.isNotEmpty()) item(key = "board") { val can = board.count { it.full && !it.got }; app.everley.lifaos.ui.components.ListRow("這週的學院和工作", subtitle = if (can > 0) "有 $can 格可以蓋章" else "蓋了 ${board.count { it.got }}/${board.size} 格", icon = "school", onClick = { tab = QuestTier.WEEKLY }) }
                    item(key = "energy") { EnergyCard(vm, prefs.energy) }
                    if (player.resonanceToday() == null) item(key = "resonance") { ResonancePicker(vm) }
                    item(key = "tier_head") { TierHeader(tab, scope) }
                    if (done.isNotEmpty()) {
                        item { SectionHeader("已蓋章 ${done.size}") { Text("點圓圈可以取消", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink3) } }
                        done.forEach { q -> item(key = q.id) { DoneQuestRow(q, onUndo = { vm.undoQuest(q.id) }, onEdit = { editing = q }) } }
                    }
                    if (later.isNotEmpty()) {
                        item { SectionHeader("改天再試籃") { Text("零懲罰・想做再拿回來", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink3) } }
                        later.forEach { q -> item(key = q.id) {
                            app.everley.lifaos.ui.components.ListRow(q.title, subtitle = "${q.durationMin} 分・+${q.rewardBells} 鈴錢", icon = "leaf", iconTint = p.leaf, onClick = { editing = q }, trailing = { NookButton("放回清單", { vm.reviveQuest(q.id) }, kind = ButtonKind.SOFT, icon = "refresh", small = true) })
                        } }
                    }
                    if (locked.isNotEmpty()) {
                        item { SectionHeader("即將解鎖") { Text("${locked.size} 個・只會打開，不會關上", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink3) } }
                        locked.forEach { q -> item(key = q.id) { LockedQuestCard(q, locks[q.id].orEmpty(), onEdit = { editing = q }) } }
                    }
                    if (otherSeason.isNotEmpty()) {
                        item { SectionHeader("其他季節的慶典") { Text("輪到那個季節才會亮起來", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink3) } }
                        otherSeason.sortedBy { it.season }.forEach { q -> item(key = q.id) {
                            app.everley.lifaos.ui.components.ListRow(q.title, subtitle = seasonName(q.season), icon = seasonIcon(q.season), iconTint = hexColor(seasonHex(q.season)), onClick = { editing = q })
                        } }
                    }
                }
            }
        }
    }

    draft?.let { d -> QuestEditor(vm, d, d.tier, skills, fresh = true, onClose = { draft = null }) }
    if (creating || editing != null) {
        QuestEditor(vm, editing, if (tab == TAB_CHAINS || tab == TAB_LATER || tab == QuestTier.FATE) QuestTier.DAILY else tab, skills, onClose = { creating = false; editing = null })
    }
    if (newFate || editFate != null) FateEditor(vm, editFate) { newFate = false; editFate = null }
}

private fun androidx.compose.foundation.lazy.LazyListScope.chainSection(
    quests: List<QuestEntity>, chains: List<QuestChainEntity>, locks: Map<String, String>,
    vm: LifaViewModel, onEdit: (QuestEntity) -> Unit,
) {
    if (chains.isEmpty()) item { EmptyState("還沒有主線鏈。", icon = "flag") }
    chains.forEach { ch ->
        val steps = quests.filter { it.chainId == ch.id }.sortedBy { it.chainStep }
        val done = steps.count { it.status == QuestStatus.DONE || it.doneCount > 0 }
        item(key = "chain_" + ch.id) {
            val c = hexColor(ch.colorHex)
            val p = LifaTheme.colors
            LifaCard(accent = c) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon(ch.icon, null, size = 24.dp, tint = p.inkOf(c))
                    Spacer(Modifier.width(8.dp))
                    Text(ch.name, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                    Text(if (ch.completedAt.isNotBlank()) "完成" else "$done/${steps.size}", style = MaterialTheme.typography.labelLarge, color = p.ink2)
                }
                Spacer(Modifier.height(8.dp))
                LifaProgressBar(if (steps.isEmpty()) 0f else done.toFloat() / steps.size, color = c)
                if (ch.completedAt.isNotBlank() && ch.doneText.isNotBlank()) Text(ch.doneText, style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(8.dp))
                steps.forEach { q ->
                    val st = when {
                        q.status == QuestStatus.DONE || q.doneCount > 0 -> "check"
                        q.id in locks -> "lock"
                        else -> "flag"
                    }
                    Row(
                        Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button) { onEdit(q) }.padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LifaIcon(st, null, size = 18.dp, tint = if (st == "check") p.leaf else p.ink2)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${q.chainStep}. ${if (q.hidden && q.id in locks) "？？？" else q.title}", style = MaterialTheme.typography.bodyMedium, color = p.ink)
                            if (q.id in locks) Text(locks[q.id].orEmpty(), style = MaterialTheme.typography.bodySmall, color = p.ink3)
                        }
                        if (st == "flag" && q.status == QuestStatus.OPEN) NookButton("蓋章", { vm.completeQuest(q.id) }, kind = ButtonKind.LEAF, icon = "stamp")
                    }
                }
            }
        }
    }
}

/**
 * 任務卡（網頁版 .quest）：左邊 44dp 完成圈、左緣一條標籤色的細條，標題、時間／獎勵／標籤小膠囊，
 * 下面是「5 分鐘起步／改天再試／編輯」。推薦的任務有黃色外框和頂端的「推薦」小牌。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestCard(
    q: QuestEntity,
    skills: List<LifeSkillEntity>,
    player: PlayerStateEntity,
    lockReason: String?,
    onStamp: () -> Unit,
    onLater: () -> Unit,
    onToggleSub: (String) -> Unit,
    onEdit: (() -> Unit)? = null,
    chainName: String? = null,
    recommended: String? = null,
    onStarter: (() -> Unit)? = null,
    dropName: String? = null,
) {
    val p = LifaTheme.colors
    val plan = remember(q, skills) { Links.skillPlan(q, skills) }
    val res = player.resonanceToday()
    val skill = skills.firstOrNull { it.id == plan.prim }
    val strip = plan.tags.firstOrNull()?.let { LifaTags.get(it)?.colorHex }?.let { app.everley.lifaos.ui.theme.hexColor(it) } ?: LifaTheme.app
    val shape = RoundedCornerShape(26.dp)
    val menu = if (lockReason != null) emptyList() else buildList {
        add(app.everley.lifaos.ui.components.QuickItem(if (q.target > 1) "進度 +1" else "做完了", "check", p.leaf, onStamp))
        if (onStarter != null) add(app.everley.lifaos.ui.components.QuickItem("陪我開始 5 分鐘", "bolt", p.star, onStarter))
        add(app.everley.lifaos.ui.components.QuickItem("改天再試", "leaf", p.ice, onLater))
        if (onEdit != null) add(app.everley.lifaos.ui.components.QuickItem("編輯", "edit", p.orange, onEdit))
    }
    var more by androidx.compose.runtime.saveable.rememberSaveable(q.id) { androidx.compose.runtime.mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().growSoft().quickHold(q.title, menu).then(if (recommended != null) Modifier.border(3.dp, p.sel, shape) else Modifier).clip(shape).background(if (res != null && res in plan.tags) p.mix(p.star, 0.14f) else p.surface)) {
        Box(Modifier.padding(top = 14.dp).width(6.dp).height(48.dp).clip(RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp)).background(strip.copy(alpha = 0.9f)))
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
            if (lockReason == null) app.everley.lifaos.ui.screens.home.QCheck(false, if (q.target > 1) "${q.progress}" else "", onStamp)
            else Box(Modifier.size(44.dp).clip(CircleShape).background(p.paper), contentAlignment = Alignment.Center) { LifaIcon("lock", null, size = 20.dp, tint = p.ink3) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                if (chainName != null) Text("$chainName・第 ${q.chainStep} 步", style = MaterialTheme.typography.labelSmall, color = p.ink3)
                Text(q.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp), color = p.ink, modifier = Modifier.padding(end = if (recommended != null) 34.dp else 0.dp))
                if (q.note.isNotBlank()) Text(q.note, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2, modifier = Modifier.padding(top = 2.dp))
                val brain by app.everley.lifaos.data.repository.Brain.now.collectAsStateWithLifecycle()
                if (lockReason == null && brain.on && brain.load != 1 && q.tier in setOf(QuestTier.DAILY, QuestTier.WEEKLY, QuestTier.LOW)) Text(if (brain.load == 0) "小份：" + app.everley.lifaos.data.content.Fit.small(q.title, q.durationMin, q.subtasks.firstOrNull { !it.done }?.text) else "大份：" + app.everley.lifaos.data.content.Fit.big(q.title, q.durationMin), style = MaterialTheme.typography.labelMedium, color = p.inkOf(if (brain.load == 0) p.ice else p.leaf), modifier = Modifier.padding(top = 3.dp))
                FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (q.durationMin > 0) TagChip("${q.durationMin} 分", icon = "timer")
                    TagChip("+${q.rewardBells}", icon = "bells", accent = p.star)
                    if (more && q.rewardTickets > 0) TagChip("+${q.rewardTickets}", icon = "ticket", accent = p.indigo)
                    if (more && q.rewardSeals > 0) TagChip("+${q.rewardSeals}", icon = "star", accent = p.orange)
                    if (more && q.category.isNotBlank()) TagChip(q.category)
                    if (q.tier == QuestTier.SEASONAL && q.season.isNotBlank()) TagChip(seasonName(q.season), icon = seasonIcon(q.season), accent = hexColor(seasonHex(q.season)))
                    if (q.moon != "any" && q.moon.isNotBlank()) TagChip((if (q.moon == "new") "新月" else "滿月") + if (moonMatches(q.moon)) "・現在就是！" else "", icon = "moon", accent = p.indigo)
                    if (q.rolling) TagChip("滾動" + if (q.rollDays > 0) " 第 ${q.rollDays + 1} 天" else "", icon = "refresh")
                    if (q.carried > 0) TagChip("已繼承 ${q.carried} 個月", icon = "leaf", accent = p.leaf)
                    if (res != null && res in plan.tags) TagChip("共鳴", icon = "sparkle", accent = p.leaf)
                    if (more && dropName != null) TagChip("可能掉落$dropName", icon = "gem", accent = p.sakura)
                    if (more) plan.tags.forEach { TagPill(it, glow = it == res) }
                    app.everley.lifaos.data.repository.Echo.of(q.trackStat)?.let { a -> TagChip("${a.zh}就打勾", icon = a.icon, accent = p.mint) }
                    if (more && skill != null) TagChip("${skill.name} Lv.${skill.level}", icon = "tree", accent = p.leaf)
                }
                if (q.target > 1) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                        LifaProgressBar(q.progress.toFloat() / q.target, Modifier.weight(1f), height = 8.dp, color = p.orange)
                        Spacer(Modifier.width(8.dp))
                        Text("${q.progress}/${q.target}", style = MaterialTheme.typography.labelMedium, color = p.ink2)
                    }
                }
                if (q.subtasks.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    q.subtasks.forEach { s -> SubtaskRow(s) { onToggleSub(s.id) } }
                }
                if (lockReason != null) Text("還鎖著：$lockReason", style = MaterialTheme.typography.labelSmall, color = p.ink2, modifier = Modifier.padding(top = 6.dp))
                else FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (onStarter != null) NookButton("5 分鐘起步", onStarter, kind = ButtonKind.SOFT, icon = "bolt", small = true)
                    if (q.target > 1) NookButton("+1 進度", onStamp, kind = ButtonKind.SOFT, icon = "plus", small = true, cue = app.everley.lifaos.audio.Cue.TAP)
                    NookButton("改天再試", onLater, kind = ButtonKind.GHOST, icon = "leaf", small = true)
                    if (more && onEdit != null) NookButton("編輯", onEdit, kind = ButtonKind.GHOST, icon = "edit", small = true)
                    if (!more) NookButton("更多", { more = true }, kind = ButtonKind.GHOST, icon = "chev", small = true)
                }
            }
        }
        if (recommended != null) Text(
            recommended, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = Color(0xFF5A4520),
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 16.dp).clip(RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp)).background(p.sel).padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun SubtaskRow(s: Subtask, onToggle: () -> Unit) {
    val p = LifaTheme.colors
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Checkbox, onClick = onToggle).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(if (s.done) p.leaf else p.paper).then(if (s.done) Modifier else Modifier.border(2.5.dp, p.line2, CircleShape)), contentAlignment = Alignment.Center) {
            if (s.done) LifaIcon("check", null, size = 16.dp, tint = p.surface)
        }
        Spacer(Modifier.width(10.dp))
        Text(s.text, style = MaterialTheme.typography.bodyMedium.copy(textDecoration = if (s.done) TextDecoration.LineThrough else null), color = if (s.done) p.ink3 else p.ink)
    }
}

@Composable
private fun LockedQuestCard(q: QuestEntity, reason: String, onEdit: () -> Unit) {
    val p = LifaTheme.colors
    val mystery = q.hidden
    LifaCard(onClick = onEdit) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon(if (mystery) "eye" else "lock", null, size = 22.dp, tint = p.ink3)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(if (mystery) "？？？" else q.title, style = MaterialTheme.typography.titleMedium, color = p.ink2)
                Text(if (mystery) q.revealHint.ifBlank { reason } else reason, style = MaterialTheme.typography.bodySmall, color = p.ink3)
            }
        }
    }
}

@Composable
private fun DoneQuestRow(q: QuestEntity, onUndo: () -> Unit, onEdit: () -> Unit) {
    val p = LifaTheme.colors
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.mix(p.leaf, 0.1f)).clickable(role = Role.Button, onClick = onEdit)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            app.everley.lifaos.ui.screens.home.QCheck(true, onClick = onUndo)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).padding(end = 92.dp)) {
                Text(q.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp), color = p.ink2)
                Text("+${q.rewardBells} 鈴錢" + if (q.rewardTickets > 0) "・+${q.rewardTickets} 券" else "", style = MaterialTheme.typography.labelSmall, color = p.ink3)
            }
        }
        // 斜斜蓋上去的完成章
        Box(
            Modifier.align(Alignment.CenterEnd).padding(end = 14.dp).graphicsLayer { rotationZ = -9f }.border(2.5.dp, p.leaf, RoundedCornerShape(12.dp)).padding(horizontal = 9.dp, vertical = 5.dp),
        ) { Text("完成 " + if (q.doneAt.isNotBlank()) TimeUtil.friendly(q.doneAt) else "", style = MaterialTheme.typography.labelSmall, color = p.leaf, maxLines = 1) }
    }
}

/** 「今天想和什麼共鳴？」：選一個標籤，這類任務今天加成。 */
@Composable
private fun ResonancePicker(vm: LifaViewModel) {
    val p = LifaTheme.colors
    var open by rememberSaveable { mutableStateOf(false) }
    LifaCard(accent = p.star, padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("sparkle", null, size = 22.dp, tint = p.inkOf(p.star))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("今天想和什麼共鳴？", style = MaterialTheme.typography.titleMedium, color = p.ink)
            }
            NookButton(if (open) "收起" else "選擇", { open = !open }, kind = ButtonKind.GHOST)
        }
        if (open) {
            Text("選一類，今天這類任務技能經驗 +50%、鈴錢 +20%。塔羅與道具也能決定。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LifaTags.all.forEach { t -> PillToggle(t.name, false, { vm.setResonance(t.id, "今日心意"); open = false }, icon = t.icon, accent = hexColor(t.colorHex)) }
            }
        }
    }
}

/** 任務的新增／編輯表單。 */
@Composable
internal fun QuestEditor(vm: LifaViewModel, q: QuestEntity?, defaultTier: String, skills: List<LifeSkillEntity>, /** 從一句話帶過來、還沒存過的 */ fresh: Boolean = false, onClose: () -> Unit) {
    val fragments by vm.fragments.collectAsStateWithLifecycle()
    val overrides = vm.rows("overrides") { it.realityOverrideDao().observeAll() }
    val base0 = q?.trackStat.orEmpty()
    val fields = listOf(
        FieldSpec.Text("title", "任務名稱", required = true, placeholder = "例如：喝一杯水"),
        FieldSpec.Pick("tier", "放在哪一階", Opts.tiers.filter { it.value != QuestTier.FATE }),
        FieldSpec.Text("note", "備註", multiline = true),
        FieldSpec.Number("durationMin", "大約幾分鐘", min = 1.0, max = 600.0),
        FieldSpec.Pick("energy", "適合的能量", Opts.energy),
        FieldSpec.Chips("tags", "標籤（連動技能與共鳴）", Opts.tags, hint = "不選就依名稱自動判斷"),
        FieldSpec.Pick("skillId", "主要技能", Opts.skills(skills)),
        FieldSpec.Number("target", "需要幾次才算完成", min = 1.0, max = 999.0),
        FieldSpec.Pick("track", "做了什麼會自己打勾", listOf(Option("", "看名字判斷")) + app.everley.lifaos.data.repository.Echo.all.map { Option(app.everley.lifaos.data.repository.Echo.key(it.id), it.zh) } + Option("none", "都自己勾") + (if (base0.isNotBlank() && app.everley.lifaos.data.repository.Echo.of(base0) == null && base0 != "none") listOf(Option(base0, "照原本的自動計數")) else emptyList()), hint = "在學院、工作室、書架做完，這裡就會往前一格"),
        FieldSpec.Lines("subtasks", "小步驟", hint = "一行一個；全部勾完不會自動蓋章，最後按一次就好"),
        FieldSpec.Number("rewardBells", "鈴錢", max = 99_999.0),
        FieldSpec.Number("rewardTickets", "扭蛋券", max = 99.0),
        FieldSpec.Number("rewardSeals", "星輝印章", max = 99.0),
        FieldSpec.Pick("dropFragmentId", "可能掉落的碎片", Opts.fragments(fragments)),
        FieldSpec.Number("dropChance", "掉落機率（%）", max = 100.0),
        FieldSpec.Text("category", "分類", placeholder = "例如：創作、家務、身體"),
        FieldSpec.Number("dropQty", "掉落數量", min = 1.0, max = 99.0),
        FieldSpec.Number("progress", "目前進度", max = 999.0),
        FieldSpec.Toggle("rolling", "滾動任務（沒做完自動留到明天）"),
        FieldSpec.Pick("moon", "月相標記（每月遠征）", listOf(Option("any", "不限"), Option("new", "新月"), Option("full", "滿月"))),
        FieldSpec.Pick("season", "所屬季節（每季慶典）", SEASON_OPTIONS),
        FieldSpec.Pick("linkedOverrideId", "綁定顯化參數加成", listOf(Option("", "（不綁定）")) + overrides.map { Option(it.id, it.label) }, hint = "完成任務時，這個參數會往目標走一小步"),
    )
    val base = q ?: QuestEntity(id = TimeUtil.newId("q"), title = "", tier = defaultTier, createdAt = TimeUtil.nowIso(), season = if (defaultTier == QuestTier.SEASONAL) TimeUtil.seasonOf().id else "")
    val initial: FormValues = mapOf(
        "title" to base.title, "tier" to base.tier, "note" to base.note, "durationMin" to base.durationMin, "energy" to base.energy,
        "tags" to base.tags, "skillId" to base.skillId, "target" to base.target, "track" to base.trackStat, "subtasks" to base.subtasks.map { it.text },
        "rewardBells" to base.rewardBells, "rewardTickets" to base.rewardTickets, "rewardSeals" to base.rewardSeals,
        "dropFragmentId" to base.dropFragmentId, "dropChance" to base.dropChance, "category" to base.category,
        "rolling" to base.rolling, "dropQty" to base.dropQty, "progress" to base.progress, "moon" to base.moon, "season" to base.season, "linkedOverrideId" to base.linkedOverrideId,
    )
    CrudSheet(
        title = if (q == null || fresh) "新增任務" else "編輯任務",
        fields = fields,
        initial = initial,
        onDismiss = onClose,
        onSave = { v ->
            val title = v.str("title").trim()
            if (title.isEmpty()) return@CrudSheet "幫任務取個名字吧"
            val old = base.subtasks.associateBy { it.text }
            val subs = v.list("subtasks").mapIndexed { i, t -> old[t] ?: Subtask("st_${System.currentTimeMillis()}_$i", t) }
            vm.save(
                base.copy(
                    title = title, tier = v.str("tier").ifBlank { defaultTier }, note = v.str("note"), durationMin = v.int("durationMin").coerceAtLeast(1),
                    energy = v.str("energy").ifBlank { "any" }, tags = v.list("tags"), skillId = v.str("skillId"), target = v.int("target").coerceAtLeast(1),
                    subtasks = subs, trackStat = v.str("track"), rewardBells = v.int("rewardBells"), rewardTickets = v.int("rewardTickets"), rewardSeals = v.int("rewardSeals"),
                    dropFragmentId = v.str("dropFragmentId"), dropChance = v.int("dropChance"), category = v.str("category"),
                    rolling = v.bool("rolling"), dropQty = v.int("dropQty").coerceAtLeast(1), progress = v.int("progress").coerceIn(0, v.int("target").coerceAtLeast(1)),
                    moon = v.str("moon").ifBlank { "any" }, season = v.str("season"), linkedOverrideId = v.str("linkedOverrideId"),
                ),
                title,
            )
            null
        },
        icon = "flag",
        isNew = q == null || fresh,
        onDelete = q?.takeIf { !fresh }?.let { { vm.delete(it); onClose() } },
        note = "任務沒有截止懲罰；不想做就放進「改天再試」。",
    )
}

/** 每一階頂端的小看板：日課的保底印章、週團本寶箱、月相、季節、年度史詩。 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun TierHeader(tier: String, scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val player by vm.player.collectAsStateWithLifecycle()
    val frs by vm.fragments.collectAsStateWithLifecycle()
    val its by vm.itemDefs.collectAsStateWithLifecycle()
    when (tier) {
        QuestTier.DAILY -> LifaCard(accent = p.leaf) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val on = player.stampedToday > 0
                androidx.compose.foundation.layout.Box(
                    Modifier.size(48.dp).clip(androidx.compose.foundation.shape.CircleShape)
                        .background(if (on) p.tint(p.leaf, 0.5f) else p.surface2),
                    contentAlignment = Alignment.Center,
                ) { LifaIcon("stamp", null, size = 26.dp, tint = if (on) p.inkOf(p.leaf) else p.ink3) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("今日保底印章", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Text(if (on) "今天已蓋 ${player.stampedToday} 枚。寶箱${when (player.chestState) { "ready" -> "等你挑"; "opened" -> "收好了"; else -> "" }}。" else "任意完成 1 件任務（任何分類都算）就蓋章，並打開每日寶箱。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                }
                NookButton(
                    when (player.chestState) { "ready" -> "開寶箱"; "opened" -> "已開"; else -> "鎖著" },
                    {
                        when (player.chestState) {
                            "ready" -> LifaMessenger.ask("今天的寶箱打開了，三樣裡挑一樣帶走。", player.chestOptions.map { rewardText(it, frs, its) }, who = "每日寶箱") { i -> vm.openChest(i) }
                            "opened" -> LifaMessenger.banner("今天的寶箱收好了，明天再來", "每日寶箱", "chest")
                            else -> LifaMessenger.banner("先蓋一個章就會打開，哪個任務都算", "每日寶箱", "chest")
                        }
                    }, kind = if (player.chestState == "ready") ButtonKind.LEAF else ButtonKind.SOFT, icon = "chest", small = true,
                )
            }
            Text("沒做完的日課會自動留到明天，不用補，也沒有期限。", style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.padding(top = 6.dp))
        }
        QuestTier.WEEKLY -> {
            val weekly by vm.weekly.collectAsStateWithLifecycle()
            val chests by vm.chests.collectAsStateWithLifecycle()
            val wk = chests.filter { it.pool == "weekly" }
            LifaCard(accent = p.orange) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("本週團本進度", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                    Text("${weekly.done}/${weekly.total}・${weekly.pct}%", style = MaterialTheme.typography.labelLarge, color = p.ink2)
                }
                Spacer(Modifier.height(6.dp))
                LifaProgressBar(weekly.pct / 100f, color = p.orange, marks = wk.map { it.pct / 100f })
                if (wk.isNotEmpty()) WeeklyMilestones(vm, wk, player.weekClaimed, weekly.pct)
                Text("每週一重新開始。沒領的寶箱不會消失，每週各領一次。", style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.padding(top = 6.dp))
            }
        }
        QuestTier.MONTHLY -> LifaCard(accent = p.indigo) {
            val age = TimeUtil.moonAge()
            Row(verticalAlignment = Alignment.CenterVertically) {
                app.everley.lifaos.ui.components.MoonGlyph(age, size = 44.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("${TimeUtil.moonPhase(age).zh}・${TimeUtil.today().monthValue} 月遠征", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Text("新月播種、滿月收成。月底沒做完的任務原封不動帶到下個月，進度不歸零。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                }
            }
        }
        QuestTier.SEASONAL -> {
            val ss = TimeUtil.seasonOf()
            val c = hexColor(ss.colorHex)
            LifaCard(accent = c) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(ss.name, style = MaterialTheme.typography.titleMedium, color = p.ink)
                        Text("${ss.desc}　還有 ${TimeUtil.seasonDaysLeft()} 天。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                    }
                    NookButton("通行證", { scope.open("pass") }, kind = ButtonKind.SOFT, icon = "crown")
                }
            }
        }
        QuestTier.YEARLY -> LifaCard(accent = p.star) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LifaIcon("crown", null, size = 26.dp, tint = p.inkOf(p.star))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("年度史詩主線", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Text("把一整年的大夢想拆成章節，每完成一章 +1。完成才會得到${app.everley.lifaos.data.repository.Currency.seals}。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                }
            }
        }
        QuestTier.LOW -> LifaCard(accent = p.ice) {
            Text("低電量也算數", style = MaterialTheme.typography.titleMedium, color = p.ink)
            Text("一分鐘就能完成的小事。做一件就會蓋保底章、打開今天的寶箱。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
        }
        else -> Unit
    }
}

/** 能量檔位卡（網頁版公會頂端）：低電量是冰藍、穩定是嫩綠、導流是靛紫。 */
@Composable
private fun EnergyCard(vm: LifaViewModel, m: app.everley.lifaos.data.preferences.EnergyMode) {
    val p = LifaTheme.colors
    val c = when (m) { app.everley.lifaos.data.preferences.EnergyMode.LOW -> p.ice; app.everley.lifaos.data.preferences.EnergyMode.SURGE -> p.indigo; else -> p.leaf }
    LifaCard(accent = c, padding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(p.surface), contentAlignment = Alignment.Center) {
                LifaIcon(app.everley.lifaos.ui.navigation.ENERGY_ICON.getValue(m), null, size = 22.dp, tint = p.ink)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(m.label, style = MaterialTheme.typography.titleMedium, color = p.ink)
                Text(
                    when (m) {
                        app.everley.lifaos.data.preferences.EnergyMode.LOW -> "低電量的日子，只留下 1～5 分鐘的小事。休息也算數。"
                        app.everley.lifaos.data.preferences.EnergyMode.SURGE -> "能量很多的時候，把它導進創作；花錢的事先放進冷靜箱。"
                        else -> "照著自己的節奏，一步一步就好。"
                    }, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2,
                )
            }
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            app.everley.lifaos.data.preferences.EnergyMode.entries.forEach { e ->
                app.everley.lifaos.ui.components.Chip(e.short, e == m, { vm.setEnergy(e) }, icon = app.everley.lifaos.ui.navigation.ENERGY_ICON.getValue(e))
            }
        }
    }
}
