// File: app/src/main/java/app/everley/lifaos/ui/screens/quests/GuildScreen.kt
package app.everley.lifaos.ui.screens.quests

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import app.everley.lifaos.ui.components.bool
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.CostRow
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.TagPill
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

private const val TAB_CHAINS = "chains"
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
    var tab by rememberSaveable { mutableStateOf(QuestTier.DAILY) }
    var editing by remember { mutableStateOf<QuestEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var showDone by rememberSaveable { mutableStateOf(false) }

    val tierOptions = QuestTier.pyramid.filter { it != QuestTier.FATE }.map { t ->
        ChipOption(t, QuestTier.label(t), count = quests.count { it.tier == t && it.status == QuestStatus.OPEN && it.id !in locks })
    } + ChipOption(TAB_CHAINS, "主線鏈", "flag", chains.count { it.completedAt.isBlank() }) +
        ChipOption(TAB_LATER, "改天再試", "leaf", quests.count { it.status == QuestStatus.LATER })

    Column {
        ChoiceChipRow(tierOptions, tab, { tab = it }, Modifier.padding(horizontal = 8.dp))
        ScreenList {
            if (player.resonanceToday() == null && tab != TAB_LATER) item { ResonancePicker(vm) }
            when (tab) {
                TAB_CHAINS -> chainSection(quests, chains, locks, vm) { editing = it }
                TAB_LATER -> {
                    val later = quests.filter { it.status == QuestStatus.LATER }
                    if (later.isEmpty()) item { EmptyState("改天再試籃是空的。放進來的任務不會過期，也不會扣任何東西。", icon = "leaf") }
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
                    val inTier = quests.filter { it.tier == tab }
                    val open = inTier.filter { it.status == QuestStatus.OPEN && it.id !in locks }
                    val locked = inTier.filter { it.status == QuestStatus.OPEN && it.id in locks }
                    val done = inTier.filter { it.status == QuestStatus.DONE }
                    item { TierHeader(tab, scope) }
                    item {
                        SectionHeader("${QuestTier.label(tab)}　${done.size}/${inTier.count { it.status != QuestStatus.LATER }}") {
                            NookButton("新增", { creating = true }, kind = ButtonKind.GHOST, icon = "plus")
                        }
                    }
                    if (open.isEmpty() && locked.isEmpty()) item { EmptyState(if (done.isEmpty()) "這一階還沒有任務，點「新增」放一個進來。" else "這一階都蓋好章了！", icon = "flag") }
                    open.forEach { q ->
                        item(key = q.id) {
                            QuestCard(q, skills, player, null, onStamp = { vm.completeQuest(q.id) }, onLater = { vm.laterQuest(q.id) }, onToggleSub = { vm.toggleSubtask(q.id, it) }, onEdit = { editing = q }, chainName = chains.firstOrNull { it.id == q.chainId }?.name)
                        }
                    }
                    if (locked.isNotEmpty()) {
                        item { SectionHeader("還沒解鎖") }
                        locked.forEach { q -> item(key = q.id) { LockedQuestCard(q, locks[q.id].orEmpty(), onEdit = { editing = q }) } }
                    }
                    if (done.isNotEmpty()) {
                        item {
                            SectionHeader("已蓋章 ${done.size}") { NookButton(if (showDone) "收起" else "展開", { showDone = !showDone }, kind = ButtonKind.GHOST) }
                        }
                        if (showDone) done.forEach { q -> item(key = q.id) { DoneQuestRow(q, onUndo = { vm.undoQuest(q.id) }, onEdit = { editing = q }) } }
                    }
                }
            }
        }
    }

    if (creating || editing != null) {
        QuestEditor(vm, editing, if (tab == TAB_CHAINS || tab == TAB_LATER) QuestTier.DAILY else tab, skills, onClose = { creating = false; editing = null })
    }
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

/** 一張可以蓋章的任務卡（首頁推薦與公會共用）。 */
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
) {
    val p = LifaTheme.colors
    val plan = remember(q, skills) { Links.skillPlan(q, skills) }
    val res = player.resonanceToday()
    val skill = skills.firstOrNull { it.id == plan.prim }
    LifaCard(accent = if (res != null && res in plan.tags) p.star else null) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(QuestTier.label(q.tier), style = MaterialTheme.typography.labelSmall, color = p.ink3)
                    if (chainName != null) { Spacer(Modifier.width(6.dp)); Text("・$chainName 第 ${q.chainStep} 步", style = MaterialTheme.typography.labelSmall, color = p.ink3) }
                }
                Text(q.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                Text("約 ${q.durationMin} 分鐘" + (skill?.let { "・${it.name} Lv.${it.level}" } ?: ""), style = MaterialTheme.typography.bodySmall, color = p.ink2)
            }
            if (onEdit != null) IconCircleButton("edit", "編輯「${q.title}」", onEdit, size = 40.dp, background = p.surface2)
        }
        if (q.note.isNotBlank()) Text(q.note, style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 4.dp))
        if (plan.tags.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { plan.tags.forEach { TagPill(it, glow = it == res) } }
        }
        if (q.target > 1) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LifaProgressBar(q.progress.toFloat() / q.target, Modifier.weight(1f), height = 8.dp)
                Spacer(Modifier.width(8.dp))
                Text("${q.progress}/${q.target}", style = MaterialTheme.typography.labelMedium, color = p.ink2)
            }
        }
        if (q.subtasks.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            q.subtasks.forEach { s -> SubtaskRow(s) { onToggleSub(s.id) } }
        }
        CostRow(q.rewardBells, q.rewardTickets, q.rewardSeals, plus = true, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(10.dp))
        if (lockReason != null) {
            Text("還鎖著：$lockReason", style = MaterialTheme.typography.bodySmall, color = p.ink2)
        } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton(if (q.target > 1) "+1 進度" else "蓋章", onStamp, Modifier.weight(2f), kind = ButtonKind.LEAF, icon = "stamp", cue = app.everley.lifaos.audio.Cue.STAMP)
            NookButton("改天", onLater, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "leaf")
        }
    }
}

@Composable
private fun SubtaskRow(s: Subtask, onToggle: () -> Unit) {
    val p = LifaTheme.colors
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Checkbox, onClick = onToggle).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(if (s.done) p.leaf else p.surface2), contentAlignment = Alignment.Center) {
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
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.surface).clickable(role = Role.Button, onClick = onEdit).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LifaIcon("stamp", null, size = 20.dp, tint = p.leaf)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(q.title, style = MaterialTheme.typography.bodyMedium, color = p.ink2)
            if (q.doneAt.isNotBlank()) Text(TimeUtil.friendly(q.doneAt), style = MaterialTheme.typography.bodySmall, color = p.ink3)
        }
        NookButton("取消", onUndo, kind = ButtonKind.GHOST, icon = "back")
    }
}

/** 「今天想和什麼共鳴？」：選一個標籤，這類任務今天加成。 */
@Composable
private fun ResonancePicker(vm: LifaViewModel) {
    val p = LifaTheme.colors
    var open by rememberSaveable { mutableStateOf(false) }
    LifaCard(accent = p.star) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("sparkle", null, size = 22.dp, tint = p.inkOf(p.star))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("今天想和什麼共鳴？", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Text("選一類，今天這類任務技能經驗 +50%、鈴錢 +20%。塔羅與道具也能決定。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
            }
            NookButton(if (open) "收起" else "選擇", { open = !open }, kind = ButtonKind.GHOST)
        }
        if (open) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LifaTags.all.forEach { t -> PillToggle(t.name, false, { vm.setResonance(t.id, "今日心意"); open = false }, icon = t.icon, accent = hexColor(t.colorHex)) }
            }
        }
    }
}

/** 任務的新增／編輯表單。 */
@Composable
private fun QuestEditor(vm: LifaViewModel, q: QuestEntity?, defaultTier: String, skills: List<LifeSkillEntity>, onClose: () -> Unit) {
    val fragments by vm.fragments.collectAsStateWithLifecycle()
    val fields = listOf(
        FieldSpec.Text("title", "任務名稱", required = true, placeholder = "例如：喝一杯水"),
        FieldSpec.Pick("tier", "放在哪一階", Opts.tiers.filter { it.value != QuestTier.FATE }),
        FieldSpec.Text("note", "備註", multiline = true),
        FieldSpec.Number("durationMin", "大約幾分鐘", min = 1.0, max = 600.0),
        FieldSpec.Pick("energy", "適合的能量", Opts.energy),
        FieldSpec.Chips("tags", "標籤（連動技能與共鳴）", Opts.tags, hint = "不選就依名稱自動判斷"),
        FieldSpec.Pick("skillId", "主要技能", Opts.skills(skills)),
        FieldSpec.Number("target", "需要幾次才算完成", min = 1.0, max = 999.0),
        FieldSpec.Lines("subtasks", "小步驟", hint = "一行一個；全部勾完不會自動蓋章，最後按一次就好"),
        FieldSpec.Number("rewardBells", "鈴錢", max = 99_999.0),
        FieldSpec.Number("rewardTickets", "扭蛋券", max = 99.0),
        FieldSpec.Number("rewardSeals", "星輝印章", max = 99.0),
        FieldSpec.Pick("dropFragmentId", "可能掉落的碎片", Opts.fragments(fragments)),
        FieldSpec.Number("dropChance", "掉落機率（%）", max = 100.0),
        FieldSpec.Text("category", "分類", placeholder = "例如：創作、家務、身體"),
        FieldSpec.Toggle("rolling", "滾動任務（完成後隔幾天再出現）"),
        FieldSpec.Number("rollDays", "滾動間隔天數", max = 365.0),
    )
    val base = q ?: QuestEntity(id = TimeUtil.newId("q"), title = "", tier = defaultTier, createdAt = TimeUtil.nowIso())
    val initial: FormValues = mapOf(
        "title" to base.title, "tier" to base.tier, "note" to base.note, "durationMin" to base.durationMin, "energy" to base.energy,
        "tags" to base.tags, "skillId" to base.skillId, "target" to base.target, "subtasks" to base.subtasks.map { it.text },
        "rewardBells" to base.rewardBells, "rewardTickets" to base.rewardTickets, "rewardSeals" to base.rewardSeals,
        "dropFragmentId" to base.dropFragmentId, "dropChance" to base.dropChance, "category" to base.category,
        "rolling" to base.rolling, "rollDays" to base.rollDays,
    )
    CrudSheet(
        title = if (q == null) "新增任務" else "編輯任務",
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
                    subtasks = subs, rewardBells = v.int("rewardBells"), rewardTickets = v.int("rewardTickets"), rewardSeals = v.int("rewardSeals"),
                    dropFragmentId = v.str("dropFragmentId"), dropChance = v.int("dropChance"), category = v.str("category"),
                    rolling = v.bool("rolling"), rollDays = v.int("rollDays"),
                ),
                title,
            )
            null
        },
        icon = "flag",
        isNew = q == null,
        onDelete = q?.let { { vm.delete(it); onClose() } },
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
                if (player.chestState == "ready") NookButton("開寶箱", { scope.home() }, kind = ButtonKind.WOOD, icon = "chest")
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
                if (wk.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        wk.forEach { c ->
                            val claimed = c.id in player.weekClaimed
                            val ok = weekly.pct >= c.pct
                            NookButton(if (claimed) "${c.pct}% 已領" else "${c.pct}%", { vm.claimWeekly(c.id) }, kind = if (ok && !claimed) ButtonKind.WOOD else ButtonKind.SOFT, icon = if (claimed) "check" else "chest", enabled = ok && !claimed)
                        }
                    }
                }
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
