// File: app/src/main/java/app/everley/lifaos/ui/screens/settings/GenesisScreen.kt
package app.everley.lifaos.ui.screens.settings

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.LifaShape
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

private class Rule(val label: String, val get: (GameRulesEntity) -> Double, val step: Double, val min: Double, val max: Double, val set: (GameRulesEntity, Double) -> GameRulesEntity)

private fun fmt(v: Double): String = if (kotlin.math.abs(v - Math.rint(v)) < 1e-6) "${Math.rint(v).toLong()}" else "%.2f".format(v).trimEnd('0')

private val PASS_KEYS = listOf("fate" to "奇遇", "low" to "低能量", "daily" to "每日", "weekly" to "每週", "main" to "主線", "monthly" to "每月", "seasonal" to "每季", "yearly" to "年度", "boss" to "Boss", "craft" to "合成", "bounty" to "交件")

private val GROUPS: List<Triple<String, String, List<Rule>>> = listOf(
    Triple("掉落倍率", "", listOf(
        Rule("鈴錢倍率", { it.bellsMult }, .1, 0.0, 20.0) { r, v -> r.copy(bellsMult = v) }, Rule("扭蛋券倍率", { it.ticketMult }, .1, 0.0, 20.0) { r, v -> r.copy(ticketMult = v) },
        Rule("星輝印章倍率", { it.sealMult }, .1, 0.0, 20.0) { r, v -> r.copy(sealMult = v) }, Rule("經驗倍率", { it.expMult }, .1, 0.0, 20.0) { r, v -> r.copy(expMult = v) },
        Rule("碎片掉落倍率", { it.dropMult }, .1, 0.0, 20.0) { r, v -> r.copy(dropMult = v) },
    )),
    Triple("戰鬥與賽季", "", listOf(
        Rule("靈感爆擊機率（0～1）", { it.critChance }, .05, 0.0, 1.0) { r, v -> r.copy(critChance = v) }, Rule("爆擊倍數", { it.critMult }, .5, 1.0, 20.0) { r, v -> r.copy(critMult = v) },
        Rule("每專注 1 分鐘的傷害", { it.dmgPerMin }, .5, .5, 20.0) { r, v -> r.copy(dmgPerMin = v) }, Rule("每級所需賽季 EXP", { it.expPerLevel.toDouble() }, 10.0, 10.0, 5000.0) { r, v -> r.copy(expPerLevel = v.toInt()) },
    )),
    Triple("賽季 EXP 節奏", "日常來源每天前幾點全額，之後按折算計；月、季、年任務、主線、Boss、交件不受限。休息存摺會讓之後的 EXP 加倍，直到用完。", listOf(
        Rule("每天全額的日常 EXP", { it.passDailySoft.toDouble() }, 5.0, 0.0, 500.0) { r, v -> r.copy(passDailySoft = v.toInt()) }, Rule("超過後的折算（0～1）", { it.passOverflowRate }, .05, 0.0, 1.0) { r, v -> r.copy(passOverflowRate = v) },
        Rule("沒打開的日子每天存入", { it.restedPerDay.toDouble() }, 5.0, 0.0, 500.0) { r, v -> r.copy(restedPerDay = v.toInt()) }, Rule("休息存摺上限", { it.restedMax.toDouble() }, 10.0, 0.0, 5000.0) { r, v -> r.copy(restedMax = v.toInt()) },
    )),
    Triple("技能樹", "", listOf(
        Rule("Lv.1 升級所需 EXP", { it.skillBase.toDouble() }, 10.0, 10.0, 5000.0) { r, v -> r.copy(skillBase = v.toInt()) }, Rule("每級增加", { it.skillStep.toDouble() }, 5.0, 0.0, 5000.0) { r, v -> r.copy(skillStep = v.toInt()) },
        Rule("等級上限", { it.skillMax.toDouble() }, 1.0, 1.0, 200.0) { r, v -> r.copy(skillMax = v.toInt()) }, Rule("每分鐘練習經驗", { it.skillPerMin }, .5, .5, 50.0) { r, v -> r.copy(skillPerMin = v) },
    )),
    Triple("扭蛋掉落機率", "所有機台的稀有度權重倍率。", listOf("N", "R", "SR", "SSR").map { k -> Rule("$k 權重 ×", { it.rarityScale[k] ?: 1.0 }, .1, 0.0, 50.0) { r, v -> r.copy(rarityScale = r.rarityScale + (k to v)) } }),
    Triple("歸來與奇遇", "", listOf(
        Rule("幾天沒開算「歸來」", { it.comebackDays.toDouble() }, 1.0, 1.0, 60.0) { r, v -> r.copy(comebackDays = v.toInt()) }, Rule("Buff 持續任務數", { it.comebackQuests.toDouble() }, 1.0, 1.0, 20.0) { r, v -> r.copy(comebackQuests = v.toInt()) },
        Rule("Buff 獎勵倍數", { it.comebackMult }, .5, 1.0, 10.0) { r, v -> r.copy(comebackMult = v) }, Rule("奇遇最短間隔（分）", { it.fateMinMin.toDouble() }, 5.0, 1.0, 1440.0) { r, v -> r.copy(fateMinMin = v.toInt()) },
        Rule("奇遇最長間隔（分）", { it.fateMaxMin.toDouble() }, 5.0, 1.0, 2880.0) { r, v -> r.copy(fateMaxMin = v.toInt()) }, Rule("奇遇停留時間（分）", { it.fateExpireMin.toDouble() }, 10.0, 10.0, 4320.0) { r, v -> r.copy(fateExpireMin = v.toInt()) },
    )),
    Triple("星輝印章來源", "", listOf(
        Rule("每週 100% 團本", { it.sealWeeklyFull.toDouble() }, 1.0, 0.0, 99.0) { r, v -> r.copy(sealWeeklyFull = v.toInt()) }, Rule("完成每月遠征", { it.sealMonthly.toDouble() }, 1.0, 0.0, 99.0) { r, v -> r.copy(sealMonthly = v.toInt()) },
        Rule("完成每季慶典", { it.sealSeasonal.toDouble() }, 1.0, 0.0, 99.0) { r, v -> r.copy(sealSeasonal = v.toInt()) }, Rule("完成年度史詩", { it.sealYearly.toDouble() }, 1.0, 0.0, 99.0) { r, v -> r.copy(sealYearly = v.toInt()) },
        Rule("蠟印交件（未指定時）", { it.sealBounty.toDouble() }, 1.0, 0.0, 99.0) { r, v -> r.copy(sealBounty = v.toInt()) },
    )),
    Triple("賽季 EXP 對照", "", PASS_KEYS.map { (k, l) -> Rule(l, { (it.passExp[k] ?: 0).toDouble() }, 1.0, 0.0, 999.0) { r, v -> r.copy(passExp = r.passExp + (k to v.toInt())) } }),
    Triple("轉盤與抽籤", "", listOf(
        Rule("轉盤獎勵最少", { it.wheelMin.toDouble() }, 1.0, 0.0, 999.0) { r, v -> r.copy(wheelMin = v.toInt()) }, Rule("轉盤獎勵最多", { it.wheelMax.toDouble() }, 1.0, 0.0, 999.0) { r, v -> r.copy(wheelMax = v.toInt()) },
        Rule("再抽一次籤的鈴錢", { it.omikujiRetry.toDouble() }, 5.0, 0.0, 999.0) { r, v -> r.copy(omikujiRetry = v.toInt()) }, Rule("扭蛋重複物 → 碎片數量", { it.dupFragmentQty.toDouble() }, 1.0, 0.0, 99.0) { r, v -> r.copy(dupFragmentQty = v.toInt()) },
    )),
)

/** 創世主調校面板（網頁版整頁）：所有規則都能按加減直接調，馬上生效，也能一鍵恢復預設。 */
@Composable
fun GenesisScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val rules by vm.rules.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val machines by vm.machines.collectAsStateWithLifecycle()
    var editSeals by remember { mutableStateOf(false) }
    ScreenList {
        item {
            LifaCard(accent = p.star) {
                Row { Text("雙貨幣", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f)); Hint("不會爆炸的經濟") }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Coin("bells", "%,d".format(player.bells), "${rules.bellsName}・累計 ${"%,d".format(player.bellsLifetime)}", p.orange, Modifier.weight(1f))
                    Coin("star", "${player.starSeals}", "${rules.sealsName}・累計 ${player.sealsLifetime}", p.star, Modifier.weight(1f))
                }
                Hint("${rules.bellsName}來自每天的小事，拿來換日常快樂；${rules.sealsName}只從大里程碑來，拿來換大獎。大獎兌換會同時核對帳本餘額與冷靜箱。", Modifier.padding(top = 8.dp))
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("前往商城", { scope.open("shop") }, kind = ButtonKind.SOFT, icon = "bag", small = true)
                    NookButton("調整印章", { editSeals = true }, kind = ButtonKind.SOFT, icon = "edit", small = true)
                    NookButton("命名與寶箱", { scope.open("settings") }, kind = ButtonKind.GHOST, icon = "sliders", small = true)
                }
            }
        }
        GROUPS.forEach { (name, hint, list) ->
            item(key = "g_$name") {
                Column {
                    SectionHeader(name)
                    LifaCard {
                        list.forEachIndexed { i, r ->
                            if (i > 0) Spacer(Modifier.height(4.dp))
                            RuleRow(r, r.get(rules)) { v -> vm.save(r.set(rules, v)) }
                        }
                        if (hint.isNotEmpty()) Hint(hint, Modifier.padding(top = 8.dp))
                    }
                }
            }
        }
        item { ToggleRow("啟用氣球／信鴿奇遇", rules.fateEnabled, { vm.save(rules.copy(fateEnabled = it)) }, Modifier.background(p.surface, RoundedCornerShape(24.dp)).padding(4.dp), icon = "balloon") }
        item { SectionHeader("扭蛋機台") { Hint("保底與花費在機台裡改") } }
        machines.forEach { m -> item(key = m.id) { ListRow(m.name, subtitle = "保底 ${m.pityEvery} 抽・" + when (m.costType) { "bells" -> "${m.cost} ${rules.bellsName}"; "free" -> "免費 ${m.freeDaily} 次/日"; else -> "${m.cost} 券" }, icon = "gacha", iconTint = hexColor(m.colorHex), onClick = { scope.open("gacha") }) } }
        item {
            NookButton("全部規則恢復預設", {
                LifaMessenger.ask("要把創世主調校面板恢復成預設值嗎？你的資料不會被刪除。", listOf("恢復預設", "先不要"), who = "創世調校") { k ->
                    if (k == 0) vm.save(GameRulesEntity(bellsName = rules.bellsName, ticketsName = rules.ticketsName, sealsName = rules.sealsName, weeklyBudgetTwd = rules.weeklyBudgetTwd, weeklySpendLimitTwd = rules.weeklySpendLimitTwd), "預設規則")
                }
            }, Modifier.padding(top = 10.dp), kind = ButtonKind.GHOST, icon = "refresh")
        }
    }
    if (editSeals) CrudSheet(
        title = "調整${rules.sealsName}", fields = listOf(FieldSpec.Number("n", "現在有幾枚", max = 9999.0)), initial = mapOf("n" to player.starSeals), onDismiss = { editSeals = false }, icon = "star", isNew = false,
        onSave = { v -> vm.save(player.copy(starSeals = v.int("n"))); null },
    )
}

@Composable
private fun Coin(icon: String, n: String, label: String, color: Color, modifier: Modifier) {
    val p = LifaTheme.colors
    Column(modifier.clip(RoundedCornerShape(22.dp)).background(p.surface).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) { LifaIcon(icon, null, size = 24.dp, tint = Color.White) }
        Text(n, style = MaterialTheme.typography.titleLarge.copy(fontFamily = Fredoka), color = p.ink)
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2, textAlign = TextAlign.Center)
    }
}

@Composable
private fun RuleRow(r: Rule, v: Double, onSet: (Double) -> Unit) {
    val p = LifaTheme.colors
    fun go(d: Double) = onSet((Math.rint((v + d) / r.step) * r.step).coerceIn(r.min, r.max))
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(r.label, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f))
        IconCircleButton("minus", "${r.label} 減少", { go(-r.step) }, size = 40.dp, background = p.paper)
        Text(fmt(v), style = MaterialTheme.typography.titleMedium.copy(fontFamily = Fredoka), color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.width(58.dp))
        IconCircleButton("plus", "${r.label} 增加", { go(r.step) }, size = 40.dp, background = p.paper)
    }
}
