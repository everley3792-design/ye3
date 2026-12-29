// File: app/src/main/java/app/everley/lifaos/ui/screens/quests/PassScreen.kt
package app.everley.lifaos.ui.screens.quests

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.FestivalEntity
import app.everley.lifaos.data.local.entity.PassLevelEntity
import app.everley.lifaos.data.local.entity.QuestEntity
import app.everley.lifaos.data.local.entity.QuestStatus
import app.everley.lifaos.data.local.entity.QuestTier
import app.everley.lifaos.data.local.entity.RewardType
import app.everley.lifaos.data.repository.guideMarkPassSeen
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.art.SvgArt
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rewardIcon
import app.everley.lifaos.ui.screens.common.rewardText
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/** 季節通行證（網頁版三分頁）：獎勵格、慶典任務與四季設定、往季紀錄。 */
@Composable
fun PassScreen(scope: AppScope) {
    val vm = scope.vm
    LaunchedEffect(Unit) { vm.exec { guideMarkPassSeen() } }
    val p = LifaTheme.colors
    val info by vm.passInfo.collectAsStateWithLifecycle()
    val levels by vm.passLevels.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    val quests by vm.quests.collectAsStateWithLifecycle()
    val skills by vm.skills.collectAsStateWithLifecycle()
    val fragments by vm.fragments.collectAsStateWithLifecycle()
    val items by vm.itemDefs.collectAsStateWithLifecycle()
    val festivals = vm.rows("festivals") { it.festivalDao().observeAll() }
    val history = vm.rows("seasonHistory") { it.seasonHistoryDao().observeAll() }
    val ss = remember { TimeUtil.seasonOf() }
    val fest = festivals.firstOrNull { it.id == ss.id }
    val sc = hexColor(fest?.colorHex ?: ss.colorHex)
    var tab by rememberSaveable { mutableStateOf("track") }
    var edit by rememberSaveable { mutableStateOf(false) }
    var editLv by remember { mutableStateOf<PassLevelEntity?>(null) }
    var newLv by remember { mutableStateOf(false) }
    var editFest by remember { mutableStateOf<FestivalEntity?>(null) }
    var editQuest by remember { mutableStateOf<QuestEntity?>(null) }
    var newQuest by remember { mutableStateOf(false) }
    val maxed = info.level >= info.maxLevel
    val sorted = remember(levels) { levels.sortedBy { it.lv } }

    ScreenList {
        item {
            LifaCard(accent = sc) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(64.dp).clip(RoundedCornerShape(22.dp)).background(sc), contentAlignment = Alignment.Center) { LifaIcon(seasonIcon(ss.id), null, size = 34.dp, tint = if (p.isDark) p.paper else Color.White) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("本季節・剩 ${info.daysLeft} 天", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                        Text(fest?.name?.ifBlank { ss.name } ?: ss.name, style = MaterialTheme.typography.headlineMedium, color = p.ink)
                        Hint(fest?.desc?.ifBlank { ss.desc } ?: ss.desc)
                    }
                }
            }
        }
        item {
            LifaCard {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text("目前等級", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("Lv.${info.level}", style = MaterialTheme.typography.displaySmall.copy(fontFamily = Fredoka), color = p.ink)
                            Text(" / ${info.maxLevel}", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(bottom = 6.dp))
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("賽季 EXP", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                        Text("${info.totalExp}", style = MaterialTheme.typography.titleLarge.copy(fontFamily = Fredoka), color = p.ink)
                        if ((fest?.expBonus ?: 0) > 0) TagChip("慶典 +${fest?.expBonus}%", accent = p.star)
                    }
                }
                if (maxed) Hint("已經滿級了，剩下的 EXP 都是純粹的成就感。", Modifier.padding(top = 8.dp))
                else {
                    LifaProgressBar(info.expIntoLevel.toFloat() / info.expPerLevel.coerceAtLeast(1), color = p.star, modifier = Modifier.padding(top = 8.dp))
                    Hint("再 ${info.expPerLevel - info.expIntoLevel} EXP 升到 Lv.${info.level + 1}。完成任務、專注、討伐 Boss 都會累積。", Modifier.padding(top = 6.dp))
                }
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val soft = rules.passDailySoft
                    if (soft > 0) { val full = player.passDayExp >= soft; TagChip("今日日常 ${player.passDayExp.coerceAtMost(soft)}/$soft", icon = if (full) "check" else "sun", accent = if (full) p.leaf else null) }
                    if (player.restedExp > 0) TagChip("休息存摺 ${player.restedExp}：接下來 EXP 加倍", icon = "cup", accent = p.star)
                }
                if (info.claimable > 0) NookButton("一次領取 ${info.claimable} 份獎勵", { vm.claimAllPass() }, Modifier.padding(top = 12.dp), kind = ButtonKind.STAR, icon = "gift")
            }
        }
        item { SegTabs(listOf(ChipOption("track", "獎勵", "crown"), ChipOption("quests", "慶典", "leaf"), ChipOption("rest", "休息", "moon"), ChipOption("past", "往季", "clock")), tab, { tab = it }, Modifier.padding(top = 4.dp)) }
        when (tab) {
            "track" -> {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Hint(if (edit) "點任何一格就能改內容" else "點亮的獎勵可以領取；每一級都能自訂", Modifier.weight(1f))
                        NookButton(if (edit) "編輯中" else "編輯獎勵", { edit = !edit }, kind = if (edit) ButtonKind.LEAF else ButtonKind.SOFT, icon = "edit", small = true)
                    }
                }
                val chapter = sorted.indexOfFirst { it.lv >= 31 }.let { if (it < 0) -1 else it / 5 }
                sorted.chunked(5).forEachIndexed { ci, row ->
                    if (ci == chapter) item(key = "chapter2") { ChapterTwo(info.level) }
                    item(key = "row_" + row.first().id) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { lv ->
                                val claimed = lv.id in player.passClaimed
                                val ready = lv.lv <= info.level && !claimed
                                PassTile(lv, claimed, ready, edit, rewardText(lv.toRewardSpec(), fragments, items), Modifier.weight(1f)) {
                                    when {
                                        edit -> editLv = lv
                                        ready -> vm.claimPass(lv.id)
                                        claimed -> LifaMessenger.banner("這份已經領過了", "通行證", "crown")
                                        else -> LifaMessenger.banner("Lv.${lv.lv} 才會解鎖，還差 ${((lv.lv - 1) * rules.expPerLevel - player.passExp).coerceAtLeast(0)} EXP", "通行證", "crown")
                                    }
                                }
                            }
                            repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                item { AddTile("加一級獎勵（Lv.${info.maxLevel + 1}）", { newLv = true }) }
            }
            "rest" -> item(key = "rest") { RestRoad(player.stats["restSteps"] ?: 0) { scope.home() } }
            "quests" -> {
                val sq = quests.filter { it.tier == QuestTier.SEASONAL && it.season == ss.id && it.status != QuestStatus.LATER }.sortedBy { it.status == QuestStatus.DONE }
                item { SectionHeader("${ss.name}任務") }
                if (sq.isEmpty()) item { EmptyState("這個季節還沒有慶典任務。", icon = "leaf") }
                sq.forEach { q ->
                    item(key = q.id) {
                        if (q.status == QuestStatus.DONE) ListRow(q.title, subtitle = "完成 " + TimeUtil.friendly(q.doneAt), icon = "stamp", iconTint = p.leaf, onClick = { editQuest = q })
                        else QuestCard(q, skills, player, null, onStamp = { vm.completeQuest(q.id) }, onLater = { vm.laterQuest(q.id) }, onToggleSub = { vm.toggleSubtask(q.id, it) }, onEdit = { editQuest = q })
                    }
                }
                item { AddTile("新增慶典任務", { newQuest = true }) }
                item { SectionHeader("四季慶典") { Hint("可改名、改說明、改 EXP 加成") } }
                festivals.forEach { f ->
                    item(key = "f_" + f.id) {
                        ListRow(f.name, subtitle = (if (f.id == ss.id) "進行中・" else "") + "EXP 加成 ${f.expBonus}%", icon = seasonIcon(f.id), iconTint = hexColor(f.colorHex), onClick = { editFest = f }, trailing = { LifaIcon("edit", null, size = 18.dp, tint = p.ink3) })
                    }
                }
            }
            else -> {
                if (history.isEmpty()) item { EmptyState("這是第一個賽季，往季紀錄會出現在這裡。", icon = "clock") }
                history.sortedByDescending { it.id }.forEach { h ->
                    item(key = h.id) { ListRow("${h.id.substringBefore('-')} ${seasonName(h.id.substringAfter('-'))}", subtitle = "最高到 Lv.${h.level}・${h.exp} EXP" + if (h.autoClaimed > 0) "・自動領了 ${h.autoClaimed} 份" else "", icon = "crown", iconTint = hexColor(seasonHex(h.id.substringAfter('-')))) }
                }
                if (history.isNotEmpty()) item { Hint("換季時，沒領的獎勵會自動幫你領走，不會浪費。") }
            }
        }
    }

    if (newLv || editLv != null) PassLevelEditor(vm, editLv, info.maxLevel + 1) { newLv = false; editLv = null }
    if (newQuest || editQuest != null) QuestEditor(vm, editQuest, QuestTier.SEASONAL, skills) { newQuest = false; editQuest = null }
    editFest?.let { f ->
        CrudSheet(
            title = "編輯慶典",
            fields = listOf(FieldSpec.Text("name", "慶典名稱", required = true), FieldSpec.Text("desc", "說明", multiline = true), FieldSpec.ColorPick("colorHex", "代表色"), FieldSpec.Number("expBonus", "EXP 加成（%）", max = 200.0)),
            initial = mapOf("name" to f.name, "desc" to f.desc, "colorHex" to f.colorHex, "expBonus" to f.expBonus),
            onDismiss = { editFest = null }, icon = "leaf", isNew = false,
            onSave = { v -> vm.save(f.copy(name = v.str("name").trim(), desc = v.str("desc"), colorHex = v.str("colorHex").ifBlank { f.colorHex }, expBonus = v.int("expBonus")), v.str("name").trim()); null },
        )
    }
}

@Composable
private fun PassLevelEditor(vm: LifaViewModel, l: PassLevelEntity?, nextLv: Int, onClose: () -> Unit) {
    val fragments by vm.fragments.collectAsStateWithLifecycle()
    val base = l ?: PassLevelEntity(id = TimeUtil.newId("pl"), lv = nextLv, amount = 100)
    CrudSheet(
        title = if (l == null) "新增一級獎勵" else "Lv.${l.lv} 的獎勵",
        fields = listOf(
            FieldSpec.Number("lv", "等級", min = 1.0, max = 200.0), FieldSpec.Pick("type", "獎勵類型", Opts.rewardTypes.filter { it.value != RewardType.ITEM && it.value != RewardType.ROOM }),
            FieldSpec.Text("label", "顯示名稱（可留空自動產生）", placeholder = "例如：喝一杯想喝的飲料"), FieldSpec.Number("amount", "數量", max = 99_999.0),
            FieldSpec.Pick("fragmentId", "碎片（類型選碎片時）", Opts.fragments(fragments)), FieldSpec.Text("text", "現實獎勵內容／稱號詞彙", placeholder = "現實小獎勵要做什麼"),
            FieldSpec.Pick("partKind", "稱號詞彙位置", listOf(Option("prefix", "前綴"), Option("suffix", "後綴"))),
        ),
        initial = mapOf("lv" to base.lv, "type" to base.type, "label" to base.label, "amount" to base.amount, "fragmentId" to base.fragmentId, "text" to base.text, "partKind" to base.partKind),
        onDismiss = onClose, icon = "crown", isNew = l == null,
        onSave = { v ->
            vm.save(base.copy(lv = v.int("lv").coerceAtLeast(1), type = v.str("type").ifBlank { RewardType.BELLS }, label = v.str("label"), amount = v.int("amount"), fragmentId = v.str("fragmentId"), text = v.str("text"), partKind = v.str("partKind").ifBlank { "prefix" }), "通行證獎勵")
            null
        },
        onDelete = l?.let { { vm.delete(it) } },
    )
}

/** 31 級開始是冬季資料片。沒到之前先看得到，也不會有任何倒數。 */
@Composable
private fun ChapterTwo(level: Int) {
    val p = LifaTheme.colors
    Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(26.dp)).background(p.mix(hexColor("#8BB9E8"), 0.26f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        SvgArt(app.everley.lifaos.data.content.RoomCatalog.item("rm12_table")!!.svg, Modifier.size(104.dp, 60.dp), description = "雪夜茶席")
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("雪夜茶會", style = MaterialTheme.typography.titleLarge, color = p.ink)
            Hint(if (level >= 31) "霖蘅和國王都到了，你的杯子在中間。" else "31 級開始。霖蘅在燒水，還早，慢慢走。")
        }
    }
}

@Composable
private fun PassTile(lv: PassLevelEntity, claimed: Boolean, ready: Boolean, edit: Boolean, text: String, modifier: Modifier, onTap: () -> Unit) {
    val p = LifaTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val milestone = lv.lv % 5 == 0
    Column(
        modifier.height(98.dp + 13.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale).clip(shape)
            .background(when { ready -> p.mix(p.star, 0.45f); claimed -> p.mix(p.leaf, 0.16f); milestone -> p.mix(p.indigo, 0.12f); else -> p.surface })
            .then(if (edit) Modifier.border(2.dp, p.mint, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onTap).padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("${lv.lv}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontFamily = Fredoka), color = p.ink2, modifier = Modifier.align(Alignment.Start))
        Box(Modifier.size(30.dp).clip(CircleShape).background(if (ready) p.star else p.mix(p.star, 0.2f)), contentAlignment = Alignment.Center) {
            LifaIcon(if (claimed) "check" else rewardIcon(lv.type), null, size = 17.dp, tint = if (claimed) p.leaf else p.inkOf(p.wood))
        }
        Text(text, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 12.sp, fontWeight = FontWeight.Medium), color = if (ready || claimed) p.ink else p.ink2, maxLines = 3,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
    }
}

private fun PassLevelEntity.toRewardSpec() = app.everley.lifaos.data.local.entity.RewardSpec(type = type, amount = amount, fragmentId = fragmentId, text = text, label = label, partKind = partKind)
