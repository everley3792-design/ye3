// File: app/src/main/java/app/everley/lifaos/ui/screens/quests/GuildExtras.kt
package app.everley.lifaos.ui.screens.quests

import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.ChestRewardEntity
import app.everley.lifaos.data.local.entity.FateEntity
import app.everley.lifaos.data.repository.ActiveFate
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.art.BalloonArt
import app.everley.lifaos.ui.art.PigeonArt
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.bool
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.screens.common.rewardIcon
import app.everley.lifaos.ui.screens.common.rewardText
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

internal val SEASON_OPTIONS = listOf(Option("", "不限"), Option("spring", "芽萌顯化祭"), Option("summer", "沁涼避暑季"), Option("autumn", "豐收創作祭"), Option("winter", "星夜溫眠祭"))
internal fun seasonName(id: String): String = SEASON_OPTIONS.firstOrNull { it.value == id }?.label ?: id
internal fun seasonIcon(id: String): String = when (id) { "spring" -> "leaf"; "summer" -> "drop"; "autumn" -> "brush"; "winter" -> "moon"; else -> "leaf" }
internal fun seasonHex(id: String): String = when (id) { "spring" -> "#9DFFB0"; "summer" -> "#81F1F7"; "autumn" -> "#C48D3F"; else -> "#8B9DF2" }

/** 現在的月相是不是剛好對上任務的月相標記（前後約一天半）。 */
internal fun moonMatches(moon: String): Boolean = when (moon) { "new" -> TimeUtil.isNewMoonWindow(); "full" -> TimeUtil.isFullMoonWindow(); else -> false }

/** 突發奇遇分頁：說明、立刻放一顆氣球、整個奇遇卡池。 */
internal fun LazyListScope.fateSection(vm: LifaViewModel, fates: List<FateEntity>, active: ActiveFate?, nextAt: String, done: Int, onNew: () -> Unit, onEdit: (FateEntity) -> Unit) {
    item(key = "fate_head") {
        val p = LifaTheme.colors
        LifaCard(accent = p.sakura) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (active?.fate?.kind == "pigeon") PigeonArt(size = 58.dp) else BalloonArt(size = 58.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("突發奇遇", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Hint("偶爾會有氣球或信鴿飄到首頁。可以忽略，完全沒有損失。小任務通常只要 1～3 分鐘。")
                }
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("現在放一顆氣球", { vm.spawnFate() }, Modifier.weight(1f), kind = ButtonKind.PRIMARY, icon = "balloon", small = true)
                NookButton("新增奇遇", onNew, kind = ButtonKind.SOFT, icon = "plus", small = true)
            }
            if (active != null) {
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Hint(if (active.accepted) "奇遇進行中" else "首頁有一個正在飄")
                        Text(active.fate.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                    }
                    if (active.accepted) NookButton("完成了", { vm.completeFate() }, kind = ButtonKind.LEAF, icon = "check", small = true)
                    else NookButton("接下來", { vm.acceptFate() }, kind = ButtonKind.STAR, icon = "check", small = true)
                }
            } else Hint("下一次奇遇約在${if (nextAt.isBlank()) "稍後" else TimeUtil.friendly(nextAt)}。", Modifier.padding(top = 8.dp))
        }
    }
    item(key = "fate_pool") { SectionHeader("奇遇卡池") { Hint("已完成 $done 次") } }
    if (fates.isEmpty()) item(key = "fate_empty") { EmptyState("還沒有奇遇，新增一個吧。", icon = "balloon") }
    fates.forEach { f ->
        item(key = "fate_" + f.id) {
            val p = LifaTheme.colors
            ListRow(
                f.title,
                subtitle = "${f.minutes} 分・+${f.rewardBells} 鈴錢" + (if (f.rewardTickets > 0) "・+${f.rewardTickets} 券" else "") +
                    (if (f.season.isNotBlank()) "・${seasonName(f.season)}限定" else "") + (if (f.enabled) "" else "・已停用"),
                icon = if (f.kind == "pigeon") "send" else "balloon", iconTint = if (f.enabled) p.sakura else p.ink3, onClick = { onEdit(f) },
            )
        }
    }
}

@Composable
internal fun FateEditor(vm: LifaViewModel, f: FateEntity?, onClose: () -> Unit) {
    val fragments by vm.fragments.collectAsStateWithLifecycle()
    val base = f ?: FateEntity(id = TimeUtil.newId("ft"), title = "")
    CrudSheet(
        title = if (f == null) "新增奇遇" else "編輯奇遇",
        fields = listOf(
            FieldSpec.Text("title", "奇遇內容", required = true, placeholder = "氣球：把肩膀轉 5 圈"),
            FieldSpec.Pick("kind", "載具", listOf(Option("balloon", "氣球"), Option("pigeon", "信鴿"))),
            FieldSpec.Text("note", "小提示"),
            FieldSpec.Number("minutes", "大約幾分鐘", min = 1.0, max = 120.0),
            FieldSpec.Number("rewardBells", "鈴錢", max = 99_999.0),
            FieldSpec.Number("rewardTickets", "扭蛋券", max = 99.0),
            FieldSpec.Pick("dropFragmentId", "掉落碎片", Opts.fragments(fragments)),
            FieldSpec.Number("dropQty", "碎片數量", min = 1.0, max = 99.0),
            FieldSpec.Pick("season", "限定季節", SEASON_OPTIONS),
            FieldSpec.Chips("tags", "標籤（會練到對應的技能）", Opts.tags),
            FieldSpec.Toggle("enabled", "加入奇遇卡池"),
        ),
        initial = mapOf(
            "title" to base.title, "kind" to base.kind, "note" to base.note, "minutes" to base.minutes, "rewardBells" to base.rewardBells, "rewardTickets" to base.rewardTickets,
            "dropFragmentId" to base.dropFragmentId, "dropQty" to base.dropQty, "season" to base.season, "tags" to base.tags, "enabled" to base.enabled,
        ),
        onDismiss = onClose, icon = "balloon", isNew = f == null,
        onSave = { v ->
            vm.save(
                base.copy(
                    title = v.str("title").trim(), kind = v.str("kind").ifBlank { "balloon" }, note = v.str("note"), minutes = v.int("minutes").coerceAtLeast(1),
                    rewardBells = v.int("rewardBells"), rewardTickets = v.int("rewardTickets"), dropFragmentId = v.str("dropFragmentId"), dropQty = v.int("dropQty").coerceAtLeast(1),
                    season = v.str("season"), tags = v.list("tags"), enabled = v.bool("enabled"),
                ),
                v.str("title").trim(),
            )
            null
        },
        onDelete = f?.let { { vm.delete(it) } },
    )
}

/** 每週團本的三格里程碑：百分比、獎勵內容、領取狀態。還沒到也能點，會溫柔地說差多少。 */
@Composable
internal fun WeeklyMilestones(vm: LifaViewModel, chests: List<ChestRewardEntity>, claimed: List<String>, pct: Int) {
    val p = LifaTheme.colors
    val fragments by vm.fragments.collectAsStateWithLifecycle()
    val items by vm.itemDefs.collectAsStateWithLifecycle()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
        chests.sortedBy { it.pct }.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { c ->
                    val got = c.id in claimed
                    val ok = pct >= c.pct && !got
                    Column(
                        Modifier.weight(1f).height(104.dp).clip(RoundedCornerShape(18.dp)).background(if (ok) p.mix(p.star, 0.45f) else if (got) p.mix(p.leaf, 0.2f) else p.surface)
                            .clickable(role = Role.Button) {
                                when {
                                    ok -> vm.claimWeekly(c.id)
                                    got -> LifaMessenger.banner("這個寶箱本週已經領過了", "每週團本", "chest")
                                    else -> LifaMessenger.banner("達到 ${c.pct}% 就能開，現在 $pct%，慢慢來", "每週團本", "chest")
                                }
                            }.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("${c.pct}%", style = MaterialTheme.typography.titleMedium.copy(fontFamily = Fredoka), color = p.ink)
                        LifaIcon(if (got) "check" else rewardIcon(c.type), null, size = 22.dp, tint = if (got) p.leaf else p.inkOf(p.wood))
                        Text(
                            if (got) "已領取" else rewardText(c.toSpec(), fragments, items), style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium),
                            color = p.ink2, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
