// File: app/src/main/java/app/everley/lifaos/ui/screens/quests/PassScreen.kt
package app.everley.lifaos.ui.screens.quests

import app.everley.lifaos.ui.components.LifaProgressBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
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
        // 季節卡（網頁版）：靛紫淺底、月亮圖示、節慶名稱
        item {
            LifaCard(accent = p.indigo) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(60.dp).clip(RoundedCornerShape(20.dp)).background(p.indigo), contentAlignment = Alignment.Center) { LifaIcon("moon", null, size = 32.dp, tint = androidx.compose.ui.graphics.Color.White) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("本季節・剩 ${info.daysLeft} 天", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                        Text(info.festivalName.ifBlank { "本季通行證" }, style = MaterialTheme.typography.headlineMedium, color = p.ink)
                        Text("做什麼都會累積賽季 EXP；休息的日子也會存進休息存摺。", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2)
                    }
                }
            }
        }
        // 等級卡
        item {
            LifaCard(accent = p.star) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text("目前等級", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("Lv.${info.level}", style = MaterialTheme.typography.displaySmall.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka), color = p.ink)
                            Text(" / ${info.maxLevel}", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(bottom = 6.dp))
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("賽季 EXP", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                        Text("${info.totalExp}", style = MaterialTheme.typography.titleLarge.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka), color = p.ink)
                    }
                }
                LifaProgressBar(info.expIntoLevel.toFloat() / info.expPerLevel.coerceAtLeast(1), color = p.star, modifier = Modifier.padding(top = 8.dp))
                Text("再 ${info.expPerLevel - info.expIntoLevel} EXP 升到 Lv.${info.level + 1}。蓋章、專注、開寶箱、完成奇遇都會累積。", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2, modifier = Modifier.padding(top = 6.dp))
                if (info.claimable > 0) NookButton("一次領取 ${info.claimable} 份獎勵", { vm.claimAllPass() }, Modifier.padding(top = 12.dp), kind = ButtonKind.STAR, icon = "gift")
            }
        }
        item { SectionHeader("獎勵") { Text("點亮的獎勵可以領取", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink3) } }
        // 網頁版的 5 欄獎勵格
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                levels.sortedBy { it.lv }.chunked(5).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { lv ->
                            val claimed = lv.id in player.passClaimed
                            val reachable = lv.lv <= info.level
                            PassTile(lv, claimed, reachable, rewardText(lv.toSpec(), fragments, items), Modifier.weight(1f)) { vm.claimPass(lv.id) }
                        }
                        repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PassTile(lv: PassLevelEntity, claimed: Boolean, reachable: Boolean, text: String, modifier: Modifier, onClaim: () -> Unit) {
    val p = LifaTheme.colors
    val ready = reachable && !claimed
    Column(
        modifier.height(92.dp).clip(RoundedCornerShape(16.dp))
            .background(when { ready -> p.mix(p.star, 0.4f); claimed -> p.mix(p.leaf, 0.16f); else -> p.surface })
            .then(if (ready) Modifier.clickable(onClick = onClaim) else Modifier)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("${lv.lv}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = p.ink2, modifier = Modifier.align(Alignment.Start))
        Box(Modifier.size(28.dp).clip(CircleShape).background(if (ready) p.star else p.mix(p.star, 0.2f)), contentAlignment = Alignment.Center) {
            LifaIcon(if (claimed) "check" else rewardIcon(lv.type), null, size = 16.dp, tint = if (claimed) p.leaf else p.inkOf(p.wood))
        }
        Text(text, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 12.sp, fontWeight = FontWeight.Medium), color = if (reachable) p.ink else p.ink3, maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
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
