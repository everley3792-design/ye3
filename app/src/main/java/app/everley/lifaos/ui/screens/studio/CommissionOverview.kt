package app.everley.lifaos.ui.screens.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.local.entity.BountyEntity
import app.everley.lifaos.data.local.entity.BountyStage
import app.everley.lifaos.data.repository.real
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

/** A work dashboard, separate from game rewards and sales forecasts. */
@Composable
internal fun CommissionOverview(all: List<BountyEntity>, onJob: (String) -> Unit, onLedger: () -> Unit) {
    val p = LifaTheme.colors
    val today = TimeUtil.today()
    val realJobs = remember(all) { all.filter { it.real } }
    val live = remember(realJobs) { realJobs.filter { it.stage != BountyStage.POSTED && it.sealedAt.isBlank() && it.stage != BountyStage.DELIVERED } }
    val awaiting = remember(realJobs) { realJobs.filter { !it.finalPaid && it.priceTwd > 0 && (it.depositPaid || it.acceptedAt.isNotBlank() || it.stage in listOf(BountyStage.DRAWING, BountyStage.CONFIRM, BountyStage.FINAL, BountyStage.DELIVERED)) } }
    val outstanding = awaiting.sumOf { (it.priceTwd - if (it.depositPaid) it.depositTwd.coerceAtLeast(0L) else 0L).coerceAtLeast(0L) }
    val date = live.mapNotNull { b -> runCatching { LocalDate.parse(b.due.take(10)) }.getOrNull()?.let { b to it } }.sortedBy { it.second }
    val urgent = date.filter { it.second <= today.plusDays(7) }
    LifaCard(accent = p.wood) {
        Text("工作概況", style = MaterialTheme.typography.titleLarge, color = p.ink)
        Hint("依接案紀錄整理；預計款項不是已入帳的收入。", Modifier.padding(top = 4.dp))
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(p.surface).padding(12.dp)) {
                Text("進行中", style = MaterialTheme.typography.labelMedium, color = p.ink2)
                Text("${live.size} 件", style = MaterialTheme.typography.headlineSmall, color = p.ink)
            }
            Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(p.surface).padding(12.dp)) {
                Text("預計未收", style = MaterialTheme.typography.labelMedium, color = p.ink2)
                Text("NT$%,d".format(outstanding), style = MaterialTheme.typography.titleMedium, color = p.ink)
            }
        }
        if (urgent.isNotEmpty()) {
            Text("需要留意的交件日期", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 14.dp))
            urgent.take(3).forEach { (b, day) ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).clickable { onJob(b.id) }.padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LifaIcon("calendar", null, size = 20.dp, tint = if (day < today) p.inkOf(p.coral) else p.inkOf(p.wood))
                    Column(Modifier.weight(1f)) {
                        Text(b.title, style = MaterialTheme.typography.bodyMedium, color = p.ink)
                        Text(if (day < today) "已超過約定日期，可確認是否需改期" else if (day == today) "約定今天交付" else "${day.monthValue}/${day.dayOfMonth}・${BountyStage.label(b.stage)}", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                    }
                    LifaIcon("chev", null, size = 16.dp, tint = p.ink3)
                }
            }
        } else Hint(if (live.any { it.due.isBlank() }) "有案子還沒寫下期限，確認後再補上即可。" else "目前沒有已登記的近期交件日。", Modifier.padding(top = 10.dp))
        val unpaidDelivered = awaiting.count { it.stage == BountyStage.DELIVERED || it.sealedAt.isNotBlank() }
        if (unpaidDelivered > 0) Hint("$unpaidDelivered 件已交件但還沒記錄完整收款，可確認付款狀態。", Modifier.padding(top = 8.dp))
        NookButton("看實際收支", onLedger, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.SOFT, icon = "wallet")
    }
}
