// File: app/src/main/java/app/everley/lifaos/ui/screens/adventure/BountyScreen.kt
package app.everley.lifaos.ui.screens.adventure

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.local.entity.BountyEntity
import app.everley.lifaos.data.local.entity.BountyStage
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.acceptBounty
import app.everley.lifaos.data.repository.receiveDeposit
import app.everley.lifaos.data.repository.sealBounty
import app.everley.lifaos.data.repository.setBountyStage
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.bool
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.long
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.CostRow
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

/**
 * 委託告示板：接案從揭榜、收定金、繪製到蠟印交件。
 * 交件時尾款自動入帳（依三帳戶比例分配），並發鈴錢、印章。
 */
@Composable
fun BountyScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val list = vm.rows("bounties") { it.bountyDao().observeAll() }
    val accounts = vm.rows("accounts") { it.accountDao().observeAll() }
    var editing by remember { mutableStateOf<BountyEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    val active = list.filter { it.sealedAt.isBlank() }.sortedWith(compareBy({ BountyStage.flow.indexOf(it.stage) }, { it.due.ifBlank { "9999" } }))
    val sealed = list.filter { it.sealedAt.isNotBlank() }.sortedByDescending { it.sealedAt }

    ScreenList {
        item { AddHeader("進行中的委託 ${active.size}", { creating = true }) }
        item { Hint("每往前一步都會記下來；交件時尾款自動入帳。截止日只是提醒，不會扣任何東西。") }
        if (active.isEmpty()) item { EmptyState("告示板空空的。有新委託就貼上來。", icon = "scroll") }
        active.forEach { b -> item(key = b.id) { BountyCard(vm, b, onEdit = { editing = b }) } }
        if (sealed.isNotEmpty()) {
            item { SectionHeader("已蠟印交件 ${sealed.size}") }
            item {
                LifaCard {
                    sealed.take(20).forEach { b ->
                        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(b.title, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f))
                            Text(GameMath.formatNt(b.priceTwd), style = MaterialTheme.typography.labelMedium, color = p.ink2)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Hint("累計收入 ${GameMath.formatNt(sealed.sumOf { it.priceTwd })}")
                }
            }
        }
    }

    if (creating || editing != null) {
        val base = editing ?: BountyEntity(id = TimeUtil.newId("bt"), title = "")
        CrudSheet(
            title = if (editing == null) "貼一張委託" else "編輯委託",
            fields = listOf(
                FieldSpec.Text("title", "委託內容", required = true, placeholder = "例如：半身 Q 版角色設計"),
                FieldSpec.Text("client", "委託人"),
                FieldSpec.Pick("kind", "種類", listOf(Option("commission", "委託繪"), Option("adopt", "領養／設計"), Option("species", "物種設計"), Option("other", "其他"))),
                FieldSpec.Text("platform", "平台", placeholder = "賣貨便、duidui……"),
                FieldSpec.Number("priceTwd", "總價（台幣）", max = 1_000_000.0),
                FieldSpec.Number("depositTwd", "定金（台幣）", max = 1_000_000.0),
                FieldSpec.Date("due", "希望交件日"),
                FieldSpec.Pick("accountId", "入帳帳戶", listOf(Option("", "預設帳戶")) + accounts.map { Option(it.id, it.name) }),
                FieldSpec.Number("rewardBells", "交件鈴錢", max = 99_999.0),
                FieldSpec.Number("rewardSeals", "交件星輝印章", max = 99.0),
                FieldSpec.Toggle("depositPaid", "定金已收"),
                FieldSpec.Text("note", "備註", multiline = true),
            ),
            initial = mapOf(
                "title" to base.title, "client" to base.client, "kind" to base.kind, "platform" to base.platform, "priceTwd" to base.priceTwd,
                "depositTwd" to base.depositTwd, "due" to base.due, "accountId" to base.accountId, "rewardBells" to base.rewardBells,
                "rewardSeals" to base.rewardSeals, "depositPaid" to base.depositPaid, "note" to base.note,
            ),
            onDismiss = { creating = false; editing = null }, icon = "scroll", isNew = editing == null,
            onSave = { v ->
                vm.save(
                    base.copy(
                        title = v.str("title").trim(), client = v.str("client"), kind = v.str("kind").ifBlank { "commission" }, platform = v.str("platform"),
                        priceTwd = v.long("priceTwd"), depositTwd = v.long("depositTwd"), due = v.str("due"), accountId = v.str("accountId"),
                        rewardBells = v.int("rewardBells"), rewardSeals = v.int("rewardSeals"), depositPaid = v.bool("depositPaid"), note = v.str("note"),
                    ),
                    v.str("title").trim(),
                )
                null
            },
            onDelete = editing?.let { e -> { vm.delete(e) } },
        )
    }
}

@Composable
private fun BountyCard(vm: LifaViewModel, b: BountyEntity, onEdit: () -> Unit) {
    val p = LifaTheme.colors
    val idx = BountyStage.flow.indexOf(b.stage).coerceAtLeast(0)
    LifaCard(accent = if (b.stage == BountyStage.DRAWING) p.wood else null) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(b.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                Text(
                    listOf(b.client, b.platform, if (b.due.isNotBlank()) "希望 ${b.due} 交件" else "").filter { it.isNotBlank() }.joinToString("・"),
                    style = MaterialTheme.typography.bodySmall, color = p.ink2,
                )
            }
            IconCircleButton("edit", "編輯 ${b.title}", onEdit, size = 40.dp, background = p.surface2)
        }
        Spacer(Modifier.height(8.dp))
        LifaProgressBar((idx + 1f) / BountyStage.flow.size, color = p.wood, height = 8.dp)
        Text("目前：${BountyStage.label(b.stage)}", style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp))
        Text("總價 ${GameMath.formatNt(b.priceTwd)}" + if (b.depositTwd > 0) "・定金 ${GameMath.formatNt(b.depositTwd)}${if (b.depositPaid) "（已收）" else ""}" else "", style = MaterialTheme.typography.bodySmall, color = p.ink2)
        CostRow(b.rewardBells, b.rewardTickets, b.rewardSeals, plus = true, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when (b.stage) {
                BountyStage.POSTED -> NookButton("揭榜接單", { vm.exec { acceptBounty(b.id) } }, Modifier.weight(1f), kind = ButtonKind.WOOD, icon = "check")
                BountyStage.ACCEPTED -> {
                    if (b.depositTwd > 0 && !b.depositPaid) NookButton("收到定金", {
                        vm.exec { val n = receiveDeposit(b.id); if (n > 0) LifaMessenger.banner("定金 ${GameMath.formatNt(n)} 入帳", "委託", "wallet") }
                    }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "wallet")
                    NookButton("開始畫", { vm.exec { setBountyStage(b.id, BountyStage.DRAWING) } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "brush")
                }
                BountyStage.DEPOSIT -> NookButton("開始畫", { vm.exec { setBountyStage(b.id, BountyStage.DRAWING) } }, Modifier.weight(1f), kind = ButtonKind.WOOD, icon = "brush")
                else -> NookButton("蠟印交件", { vm.act("蠟印交件：${b.title}", "seal", popup = true, title = "交件完成！") { sealBounty(b.id) } }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "seal")
            }
        }
    }
}
