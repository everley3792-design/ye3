// File: app/src/main/java/app/everley/lifaos/ui/screens/quests/PassScreen.kt
package app.everley.lifaos.ui.screens.quests

import app.everley.lifaos.data.repository.guideMarkPassSeen
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.PassLevelEntity
import app.everley.lifaos.data.local.entity.RewardSpec
import app.everley.lifaos.ui.components.BigNumber
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.RingProgress
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rewardIcon
import app.everley.lifaos.ui.screens.common.rewardText
import app.everley.lifaos.ui.theme.LifaTheme

/** 季節通行證：蓋章、專注、寶箱都會累積賽季 EXP；每升一級領一份獎勵。 */
@Composable
fun PassScreen(scope: AppScope) {
    val vm = scope.vm
    androidx.compose.runtime.LaunchedEffect(Unit) { vm.exec { guideMarkPassSeen() } }
    val p = LifaTheme.colors
    val info by vm.passInfo.collectAsStateWithLifecycle()
    val levels by vm.passLevels.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val fragments by vm.fragments.collectAsStateWithLifecycle()
    val items by vm.itemDefs.collectAsStateWithLifecycle()

    ScreenList {
        item {
            LifaCard(accent = p.star) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RingProgress(info.expIntoLevel.toFloat() / info.expPerLevel.coerceAtLeast(1), Modifier.size(96.dp), color = p.star) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Lv.", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                            BigNumber("${info.level}")
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(info.festivalName.ifBlank { "本季通行證" }, style = MaterialTheme.typography.titleLarge, color = p.ink)
                        Text("這一級 ${info.expIntoLevel}/${info.expPerLevel} EXP", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                        Text("本季還剩 ${info.daysLeft} 天・最高 Lv.${info.maxLevel}", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                    }
                }
                if (info.claimable > 0) {
                    Spacer(Modifier.height(10.dp))
                    NookButton("一次領完 ${info.claimable} 份獎勵", { vm.claimAllPass() }, Modifier.fillMaxWidth(), kind = ButtonKind.STAR, icon = "gift", big = true)
                }
            }
        }
        item {
            Text("蓋章、專注、開寶箱、完成奇遇都會累積 EXP。沒有每日上限，也沒有漏簽懲罰。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
        }
        item { SectionHeader("獎勵一覽") }
        levels.sortedBy { it.lv }.forEach { lv ->
            item(key = lv.id) {
                val claimed = lv.id in player.passClaimed
                val reachable = lv.lv <= info.level
                PassRow(lv, claimed, reachable, rewardText(lv.toSpec(), fragments, items)) { vm.claimPass(lv.id) }
            }
        }
    }
}

private fun PassLevelEntity.toSpec() = RewardSpec(type = type, amount = amount, fragmentId = fragmentId, text = text, label = label, partKind = partKind)

@Composable
private fun PassRow(lv: PassLevelEntity, claimed: Boolean, reachable: Boolean, text: String, onClaim: () -> Unit) {
    val p = LifaTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(if (reachable && !claimed) p.tint(p.star, 0.3f) else p.surface).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(if (reachable) p.star else p.surface2), contentAlignment = Alignment.Center) {
            Text("${lv.lv}", style = MaterialTheme.typography.titleMedium, color = if (reachable) p.onStar else p.ink3)
        }
        Spacer(Modifier.width(12.dp))
        LifaIcon(rewardIcon(lv.type), null, size = 20.dp, tint = p.ink2)
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = if (reachable) p.ink else p.ink3, modifier = Modifier.weight(1f))
        when {
            claimed -> LifaIcon("check", "已領取", size = 22.dp, tint = p.leaf)
            reachable -> NookButton("領取", onClaim, kind = ButtonKind.STAR)
            else -> LifaIcon("lock", "還沒到", size = 20.dp, tint = p.ink3)
        }
    }
}
