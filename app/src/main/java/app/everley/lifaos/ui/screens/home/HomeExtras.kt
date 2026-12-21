// File: app/src/main/java/app/everley/lifaos/ui/screens/home/HomeExtras.kt
package app.everley.lifaos.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.QuestStatus
import app.everley.lifaos.data.local.entity.QuestTier
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.receiveAffirmation
import app.everley.lifaos.data.repository.setMainQuest
import app.everley.lifaos.data.repository.setSavingsGoal
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.long
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaShape
import app.everley.lifaos.ui.theme.LifaTheme

/** 今日焦點：一個你現在最在意的主線目標，首頁一打開就看得到。 */
@Composable
fun FocusQuestCard(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val player by vm.player.collectAsStateWithLifecycle()
    val quests by vm.quests.collectAsStateWithLifecycle()
    var picking by remember { mutableStateOf(false) }
    val big = quests.filter { it.tier in setOf(QuestTier.MAIN, QuestTier.YEARLY, QuestTier.SEASONAL, QuestTier.MONTHLY) && it.status != QuestStatus.LATER }
    val q = quests.firstOrNull { it.id == player.mainQuestId } ?: big.firstOrNull { it.tier == QuestTier.MAIN && it.status == QuestStatus.OPEN }
    LifaCard(accent = p.indigo, onClick = { picking = true }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("target", null, size = 22.dp, tint = p.inkOf(p.indigo))
            Spacer(Modifier.width(8.dp))
            Text("今日焦點", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.weight(1f))
            Text("換一個", style = MaterialTheme.typography.labelMedium, color = p.ink3)
        }
        if (q == null) Hint("點一下，從主線目標裡挑一個放在這裡。")
        else {
            Text(q.title, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 4.dp))
            if (q.target > 1) {
                LifaProgressBar(q.progress.toFloat() / q.target, color = p.indigo, height = 8.dp, modifier = Modifier.padding(top = 6.dp))
                Hint("${q.progress}/${q.target}" + if (q.status == QuestStatus.DONE) "・完成了！" else "")
            } else if (q.status == QuestStatus.DONE) Hint("完成了！可以換下一個焦點。")
            else if (q.note.isNotBlank()) Hint(q.note)
        }
    }
    if (picking) {
        Dialog(onDismissRequest = { picking = false }) {
            Column(Modifier.widthIn(max = 440.dp).fillMaxWidth().clip(LifaShape.card).background(p.paper).padding(16.dp)) {
                Text("選一個今日焦點", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(big, key = { it.id }) { x ->
                        ListRow(x.title, subtitle = QuestTier.label(x.tier) + if (x.status == QuestStatus.DONE) "・已完成" else "", icon = if (x.id == q?.id) "check" else "flag",
                            iconTint = if (x.id == q?.id) p.leaf else p.indigo, onClick = { val id = x.id; vm.exec { setMainQuest(id) }; picking = false })
                    }
                }
                NookButton("關閉", { picking = false }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT)
            }
        }
    }
}

/** 首頁的肯定語卡：點「下一句」換，點「接收」打卡（+鈴錢）。 */
@Composable
fun AffirmationCard(vm: LifaViewModel) {
    val p = LifaTheme.colors
    val affs = vm.rows("affirmations") { it.affirmationDao().observeAll() }
    var idx by rememberSaveable { mutableIntStateOf((System.currentTimeMillis() / 3_600_000L).toInt()) }
    if (affs.isEmpty()) return
    val pool = affs.sortedWith(compareByDescending<app.everley.lifaos.data.local.entity.AffirmationEntity> { it.fav }.thenBy { it.id })
    val a = pool[((idx % pool.size) + pool.size) % pool.size]
    LifaCard(accent = p.sakura) {
        Row(verticalAlignment = Alignment.Top) {
            LifaIcon("sparkle", null, size = 20.dp, tint = p.inkOf(p.sakura))
            Spacer(Modifier.width(8.dp))
            Text(a.text, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("接收", { val id = a.id; vm.act("接收肯定語", "sparkle") { receiveAffirmation(id) }; idx++ }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check")
            NookButton("下一句", { idx++ }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh")
        }
    }
}

/** 存款目標：記帳本的總資產對上目標，到了會在任務裡自動打勾。 */
@Composable
fun SavingsCard(vm: LifaViewModel) {
    val p = LifaTheme.colors
    val ledger by vm.ledger.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }
    val goal = player.savingsGoalTwd.coerceAtLeast(1)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface).clickable(role = Role.Button) { editing = true }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LifaIcon("wallet", null, size = 20.dp, tint = p.inkOf(p.leaf))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text("存款 ${GameMath.formatNt(ledger.total)} / ${GameMath.formatNt(goal)}", style = MaterialTheme.typography.labelLarge, color = p.ink)
            LifaProgressBar((ledger.total.toFloat() / goal).coerceIn(0f, 1f), color = p.leaf, height = 6.dp, modifier = Modifier.padding(top = 4.dp))
        }
        Spacer(Modifier.width(8.dp))
        IconCircleButton("edit", "改存款目標", { editing = true }, size = 36.dp, background = p.surface2)
    }
    if (editing) {
        CrudSheet(
            title = "存款目標", fields = listOf(FieldSpec.Number("goal", "目標金額（台幣）", max = 100_000_000.0)), initial = mapOf("goal" to player.savingsGoalTwd),
            onDismiss = { editing = false }, icon = "wallet", isNew = false,
            onSave = { v -> val g = v.long("goal"); vm.exec { setSavingsGoal(g) }; null },
        )
    }
}


/**
 * 島嶼導覽卡：導覽員用打字機一句一句說（附一點點「說話聲」），下面是五個小點和「帶我去」。
 * 低刺激模式整句直接出現、不出聲。
 */
@Composable
fun GuideCard(scope: AppScope, step: Int) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val motion = LifaTheme.motion
    val steps = app.everley.lifaos.data.repository.IslandGuide.steps
    val st = steps.getOrNull(step) ?: return
    var shown by remember(step) { mutableIntStateOf(0) }
    var skipAsk by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(step) {
        vm.guideTick()
        if (!motion.enabled) { shown = st.npcLine.length; return@LaunchedEffect }
        while (shown < st.npcLine.length) {
            kotlinx.coroutines.delay(32)
            shown++
            if (shown % 4 == 0) app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.TAP)
        }
    }
    LifaCard(accent = p.mint) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.layout.Box(
                Modifier.padding(end = 10.dp).clip(androidx.compose.foundation.shape.CircleShape).background(p.tint(p.mint, 0.5f)).padding(8.dp),
            ) { LifaIcon("compass", null, size = 26.dp, tint = p.inkOf(p.mint)) }
            Column(Modifier.weight(1f)) {
                Text(app.everley.lifaos.data.repository.IslandGuide.NPC, style = MaterialTheme.typography.labelLarge, color = p.inkOf(p.mint))
                Text("島嶼導覽 $step/${steps.size}", style = MaterialTheme.typography.labelSmall, color = p.ink3)
            }
            NookButton("略過", { skipAsk = true }, kind = ButtonKind.GHOST)
        }
        Spacer(Modifier.height(8.dp))
        Column(
            Modifier.fillMaxWidth().clip(LifaShape.bubble).background(p.note).clickable(role = Role.Button) { shown = st.npcLine.length }.padding(14.dp),
        ) {
            Text(st.npcLine.take(shown), style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.heightIn(min = 48.dp))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            steps.forEachIndexed { i, _ ->
                androidx.compose.foundation.layout.Box(
                    Modifier.height(8.dp).width(if (i == step) 22.dp else 8.dp).clip(RoundedCornerShape(4.dp))
                        .background(if (i < step) p.leaf else if (i == step) p.mint else p.line),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon(st.icon, null, size = 22.dp, tint = p.ink2)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(st.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                Text(st.hint, style = MaterialTheme.typography.bodySmall, color = p.ink2)
            }
        }
        Spacer(Modifier.height(8.dp))
        NookButton("帶我去", { if (st.route == "home") vm.guideTick() else scope.open(st.route) }, Modifier.fillMaxWidth(), icon = "chev")
    }
    if (skipAsk) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { skipAsk = false }, containerColor = p.paper,
            title = { Text("略過導覽嗎？", color = p.ink) },
            text = { Text("之後在「設定」裡隨時可以重新開始。", color = p.ink2) },
            confirmButton = { NookButton("略過", { skipAsk = false; vm.guideSkip() }, kind = ButtonKind.PRIMARY) },
            dismissButton = { NookButton("繼續導覽", { skipAsk = false }, kind = ButtonKind.GHOST) },
        )
    }
}
