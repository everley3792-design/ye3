// File: app/src/main/java/app/everley/lifaos/ui/screens/home/HomeScreen.kt
package app.everley.lifaos.ui.screens.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.QuestStatus
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.LifaTags
import app.everley.lifaos.data.repository.resonanceToday
import app.everley.lifaos.ui.components.AppTile
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.QuickInputBar
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.navigation.AppRegistry
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.navigation.NavMemory
import app.everley.lifaos.ui.screens.common.CostRow
import app.everley.lifaos.ui.screens.common.MiniStat
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rememberNow
import app.everley.lifaos.ui.screens.common.rewardIcon
import app.everley.lifaos.ui.screens.common.rewardText
import app.everley.lifaos.ui.screens.quests.QuestCard
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import java.time.LocalTime

/**
 * 島嶼首頁：問候、能量檔位、每日寶箱、突發奇遇、推薦任務、週進度、Boss，
 * 以及 8 個收納區與「最近用過」。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(scope: AppScope, onOpenHub: (String) -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val context = LocalContext.current
    val player by vm.player.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val quests by vm.quests.collectAsStateWithLifecycle()
    val locks by vm.locks.collectAsStateWithLifecycle()
    val title by vm.titleText.collectAsStateWithLifecycle()
    val fate by vm.activeFate.collectAsStateWithLifecycle()
    val weekly by vm.weekly.collectAsStateWithLifecycle()
    val chests by vm.chests.collectAsStateWithLifecycle()
    val bosses by vm.bosses.collectAsStateWithLifecycle()
    val pass by vm.passInfo.collectAsStateWithLifecycle()
    val fragments by vm.fragments.collectAsStateWithLifecycle()
    val items by vm.itemDefs.collectAsStateWithLifecycle()
    val skills by vm.skills.collectAsStateWithLifecycle()
    val unread by vm.unreadMail.collectAsStateWithLifecycle()
    val recent = remember(quests) { NavMemory.recent(context) }
    val hour = LocalTime.now().hour
    val greet = when (hour) { in 5..10 -> "早安"; in 11..16 -> "午安"; in 17..21 -> "晚上好"; else -> "夜深了" }
    val recommended = remember(quests, prefs.energy, locks) {
        GameMath.recommended(quests.filter { it.id !in locks && !it.hidden }, prefs.energy, 3)
    }

    ScreenList {
        item {
            Column(Modifier.padding(top = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("$greet，${player.nickname}", style = MaterialTheme.typography.headlineSmall, color = p.ink)
                        if (title.isNotBlank()) Text(title, style = MaterialTheme.typography.bodyMedium, color = p.ink2)
                    }
                    app.everley.lifaos.ui.components.IconCircleButton("umbrella", "逃離現實 3 分鐘", { scope.open("escape") }, background = p.tint(p.ice, 0.5f))
                    Spacer(Modifier.width(8.dp))
                    app.everley.lifaos.ui.components.IconCircleButton("sliders", "設定", { scope.open("settings") }, background = p.surface)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    MiniStat("bells", "%,d".format(player.bells), p.star)
                    MiniStat("ticket", "${player.tickets}", p.sakura)
                    MiniStat("seal", "${player.starSeals}", p.indigo)
                    MiniStat("stamp", "今日 ${player.stampedToday}", p.leaf)
                }
            }
        }
        if ((player.stats["g_active"] ?: 0) == 1 && !player.guideDone) item(key = "guide") { GuideCard(scope, player.guideStep) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EnergyMode.entries.forEach { m ->
                    PillToggle(m.short, prefs.energy == m, { vm.setEnergy(m) }, Modifier.weight(1f), icon = when (m) { EnergyMode.LOW -> "battery"; EnergyMode.STEADY -> "leaf"; EnergyMode.SURGE -> "bolt" },
                        accent = when (m) { EnergyMode.LOW -> p.ice; EnergyMode.STEADY -> p.mint; EnergyMode.SURGE -> p.orange })
                }
            }
        }
        player.resonanceToday()?.let { tag ->
            item {
                val t = LifaTags.get(tag)
                LifaCard(accent = t?.colorHex?.let { hexColor(it) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LifaIcon(t?.icon ?: "sparkle", null, size = 22.dp)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("今日共鳴：${LifaTags.name(tag)}", style = MaterialTheme.typography.titleMedium, color = p.ink)
                            Text("來自 ${player.resonanceSrc.ifBlank { "你的選擇" }}。這類任務技能經驗 +50%、${app.everley.lifaos.data.repository.Currency.bells} +20%。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                        }
                    }
                }
            }
        }

        item { FocusQuestCard(scope) }
        item { AffirmationCard(vm) }
        item { SavingsCard(vm) }

        // 每日寶箱
        item {
            LifaCard(accent = p.orange) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    app.everley.lifaos.ui.art.ChestArt(size = 56.dp, animated = player.chestState == "ready")
                    Spacer(Modifier.width(8.dp))
                    Text("每日寶箱", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                    Text(when (player.chestState) { "ready" -> "挑一個"; "opened" -> "收好了"; else -> "等第一個章" }, style = MaterialTheme.typography.labelLarge, color = p.ink2)
                }
                when (player.chestState) {
                    "ready" -> {
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            player.chestOptions.forEachIndexed { i, opt ->
                                NookButton(rewardText(opt, fragments, items), { vm.openChest(i) }, Modifier.fillMaxWidth(), kind = ButtonKind.WOOD, icon = rewardIcon(opt.type))
                            }
                        }
                    }
                    "opened" -> Text("今天的小禮物已經收進口袋，明天再來。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                    else -> Text("任意完成 1 件任務蓋章，寶箱就會打開，三選一。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                }
            }
        }

        // 突發奇遇
        fate?.let { af ->
            item {
                val now = rememberNow(true, 30_000)
                val left = TimeUtil.millisUntil(af.expireAt, java.time.Instant.ofEpochMilli(now))
                LifaCard(accent = p.sakura) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (af.fate.kind.isBlank() || af.fate.kind == "balloon") app.everley.lifaos.ui.art.BalloonArt(size = 44.dp)
                        else LifaIcon(af.fate.kind, null, size = 26.dp, tint = p.inkOf(p.sakura))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("突發奇遇：${af.fate.title}", style = MaterialTheme.typography.titleMedium, color = p.ink)
                            Text("${af.fate.minutes} 分鐘就好" + if (left > 0) "　還有 ${left / 60_000} 分鐘" else "", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                        }
                    }
                    if (af.fate.note.isNotBlank()) Text(af.fate.note, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 6.dp))
                    CostRow(af.fate.rewardBells, af.fate.rewardTickets, plus = true, modifier = Modifier.padding(top = 6.dp))
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (af.accepted) NookButton("做完了", { vm.completeFate() }, Modifier.weight(1f), icon = "check")
                        else NookButton("接下", { vm.acceptFate() }, Modifier.weight(1f), icon = "balloon")
                        NookButton("下次吧", { vm.dismissFate() }, Modifier.weight(1f), kind = ButtonKind.SOFT)
                    }
                }
            }
        }

        // 推薦任務
        item { SectionHeader("現在適合做的事") { NookButton("全部任務", { scope.open("guild") }, kind = ButtonKind.GHOST, icon = "flag") } }
        if (recommended.isEmpty()) item {
            LifaCard { Text("今天的任務都蓋好章了，剩下的時間是你的。", style = MaterialTheme.typography.bodyMedium, color = p.ink2) }
        }
        recommended.forEach { q -> item(key = "rec_" + q.id) { QuestCard(q, skills, player, lockReason = null, onStamp = { vm.completeQuest(q.id) }, onLater = { vm.laterQuest(q.id) }, onToggleSub = { s -> vm.toggleSubtask(q.id, s) }) } }

        // 週進度與週寶箱
        item {
            LifaCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("每週團本", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                    Text("${weekly.done}/${weekly.total}", style = MaterialTheme.typography.labelLarge, color = p.ink2)
                }
                Spacer(Modifier.height(8.dp))
                val wk = chests.filter { it.pool == "weekly" }
                LifaProgressBar(weekly.pct / 100f, color = p.leaf, marks = wk.map { it.pct / 100f })
                if (wk.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        wk.forEach { c ->
                            val claimed = c.id in player.weekClaimed
                            val ok = weekly.pct >= c.pct
                            NookButton(if (claimed) "${c.pct}% 已領" else "${c.pct}%", { vm.claimWeekly(c.id) }, kind = if (ok && !claimed) ButtonKind.WOOD else ButtonKind.SOFT, icon = "chest", enabled = ok && !claimed)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("通行證 Lv.${pass.level}　${pass.festivalName}", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f))
                    if (pass.claimable > 0) NookButton("領 ${pass.claimable} 個", { scope.open("pass") }, kind = ButtonKind.STAR, icon = "star")
                    else Text("還剩 ${pass.daysLeft} 天", style = MaterialTheme.typography.labelLarge, color = p.ink2)
                }
            }
        }

        // 目前的 Boss
        bosses.firstOrNull { it.id == player.targetBossId && it.status == "active" }?.let { b ->
            item {
                LifaCard(accent = hexColor(b.colorHex), onClick = { scope.open("boss") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LifaIcon("sword", null, size = 24.dp, tint = p.inkOf(hexColor(b.colorHex)))
                        Spacer(Modifier.width(8.dp))
                        Text(b.name + if (b.phase2) "（第二階段）" else "", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                        Text("${b.hp}/${b.hpMax}", style = MaterialTheme.typography.labelLarge, color = p.ink2)
                    }
                    Spacer(Modifier.height(8.dp))
                    LifaProgressBar(b.hp.toFloat() / b.hpMax.coerceAtLeast(1), color = p.coral)
                    Text("專注與相關任務都會讓牠掉血；牠永遠不會回血。", style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }

        // 8 個收納區
        item { SectionHeader("島上的區域") }
        item {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalArrangement = Arrangement.spacedBy(14.dp), maxItemsInEachRow = 4) {
                AppRegistry.availableHubs.forEach { h ->
                    val badge = when (h.id) {
                        "adventure" -> quests.count { it.tier == "daily" && it.status == QuestStatus.OPEN && it.id !in locks }
                        "growth" -> pass.claimable
                        "letters" -> unread + player.unseenStamps
                        else -> 0
                    }
                    AppTile(h.name, h.icon, hexColor(h.colorHex), { onOpenHub(h.id) }, badge = badge, description = "${h.name}：${h.desc}")
                }
            }
        }
        if (recent.isNotEmpty()) item {
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("最近用過", style = MaterialTheme.typography.labelMedium, color = p.ink3)
                recent.mapNotNull { AppRegistry.get(it) }.forEach { a ->
                    PillToggle(a.name, false, { scope.open(a.id) }, icon = a.icon, accent = hexColor(a.colorHex))
                }
            }
        }
        item { QuickInputBar(onSubmit = { vm.quickInput(it) }, modifier = Modifier.padding(top = 8.dp)) }
    }
}
