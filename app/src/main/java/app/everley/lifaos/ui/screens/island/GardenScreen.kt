// File: app/src/main/java/app/everley/lifaos/ui/screens/island/GardenScreen.kt
package app.everley.lifaos.ui.screens.island

import kotlinx.coroutines.launch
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
import app.everley.lifaos.data.content.GardenCatalog
import app.everley.lifaos.data.content.SeedDef
import app.everley.lifaos.ui.art.SvgArt

/**
 * 小花園：種下種子，蓋章和專注會讓它們長大。不會枯、不會過期，
 * 休息的日子它們也只是在原地等你。
 */
@Composable
fun GardenScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val plots = vm.rows("gardenPlots") { it.gardenPlotDao().observeAll() }
    val player by vm.player.collectAsStateWithLifecycle()
    val fragments by vm.fragments.collectAsStateWithLifecycle()
    var planting by remember { mutableStateOf<GardenPlotEntity?>(null) }
    var looking by remember { mutableStateOf<GardenPlotEntity?>(null) }
    var got by remember { mutableStateOf<Harvest?>(null) }
    LaunchedEffect(Unit) { vm.exec { gardenEnsure() } }
    val today = TimeUtil.todayKey()
    val thirsty = plots.count { pl -> pl.wateredDay != today && GardenCatalog.seed(pl.seedId)?.let { pl.growth < it.need } == true }
    val ripe = plots.count { pl -> GardenCatalog.seed(pl.seedId)?.let { pl.growth >= it.need } == true }
    val kinds = GardenCatalog.seeds.count { (player.stats["harvest_${it.id}"] ?: 0) > 0 }

    ScreenList {
        item {
            app.everley.lifaos.ui.art.GardenField(Modifier.fillMaxWidth()) { Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Spacer(Modifier.height(150.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("小花園", style = MaterialTheme.typography.titleLarge, color = p.ink)
                        Text(when { ripe > 0 -> "有 $ripe 朵開好了，可以收成。"; plots.all { it.seedId.isBlank() } -> "點一塊空地，種下第一顆種子。"; else -> "蓋章、專注都會讓它們長大。" }, style = MaterialTheme.typography.labelSmall, color = p.ink2)
                    }
                    if (thirsty > 0) NookButton("澆水", { vm.exec { val n = waterGarden(); if (n > 0) { SoundFx.play(Cue.SPRINKLE); LifaMessenger.banner("澆了 $n 塊地，喝飽的泥土聞起來很舒服", "小花園", "drop") } } }, kind = ButtonKind.LEAF, icon = "drop", small = true)
                    else if (plots.any { it.seedId.isNotBlank() }) TagChip("今天喝飽了", icon = "drop", accent = p.ice)
                }
                Spacer(Modifier.height(8.dp))
                val cells: List<GardenPlotEntity?> = plots + if (plots.size in 1 until GardenCatalog.MAX_PLOTS) listOf(null) else emptyList()
                cells.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { pl ->
                            if (pl == null) LandForSale(GardenCatalog.plotPrice(plots.size), Modifier.weight(1f)) {
                                val price = GardenCatalog.plotPrice(plots.size)
                                LifaMessenger.ask("要花 $price ${Currency.bells}再開一塊地嗎？開了就永遠是你的。", listOf("開墾！", "先不用"), who = "小花園") { k ->
                                    if (k == 0) vm.exec { val r = expandGarden(); if (r > 0) LifaMessenger.banner("${Currency.bells}還差 $r", "小花園", "bells") else SoundFx.play(Cue.FANFARE) }
                                }
                            } else Plot(pl, Modifier.weight(1f)) {
                                val s = GardenCatalog.seed(pl.seedId)
                                when {
                                    s == null -> planting = pl
                                    pl.growth >= s.need -> vm.exec { harvest(pl.id)?.let { got = it; SoundFx.play(if (it.shiny) Cue.FANFARE else Cue.HARVEST) } }
                                    else -> looking = pl
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
                TagChip("收成 ${player.stats["harvests"] ?: 0} 次", icon = "flower", accent = p.sakura)
                TagChip("閃亮 ${player.stats["harvestShiny"] ?: 0} 朵", icon = "sparkle", accent = p.star)
                TagChip("圖鑑 $kinds/${GardenCatalog.seeds.size}", icon = "book", accent = p.mint)
            }
        }
        item { Hint("蓋一個章 +1、每專注 10 分鐘 +1、每天澆水 +1。忘記澆水完全沒有影響，花不會枯。") }
        item { SectionHeader("花草圖鑑") { Hint("收成過就會亮起來") } }
        GardenCatalog.seeds.chunked(3).forEach { row ->
            item(key = "dex_" + row.first().id) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { s ->
                        val n = player.stats["harvest_${s.id}"] ?: 0
                        val shiny = player.stats["harvestShiny_${s.id}"] ?: 0
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(if (n > 0) p.mix(hexColor(s.colorHex), 0.2f) else p.surface).clickable(role = Role.Button) { LifaMessenger.banner(if (n > 0) s.desc else "還沒種過。需要 ${s.need} 點成長，種下去就知道了。", if (n > 0) s.name else "？？？", "flower") }.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            SvgArt(remember(s.id) { GardenCatalog.art(s, s.need) }, Modifier.size(62.dp, 76.dp).graphicsLayer { alpha = if (n > 0) 1f else 0.18f }, animated = false)
                            Text(if (n > 0) s.name else "？？？", style = MaterialTheme.typography.labelLarge, color = if (n > 0) p.ink else p.ink3)
                            Hint(if (n > 0) "×$n" + if (shiny > 0) " ✦$shiny" else "" else "未收成")
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }

    planting?.let { pl -> SeedPicker(player.bells, player.stats, fragments, onDismiss = { planting = null }) { s ->
        planting = null
        vm.exec { val r = plantSeed(pl.id, s.id); if (r > 0) LifaMessenger.banner("${Currency.bells}還差 $r，蓋一個章就快到了", "小花園", "bells") else if (r == 0) { SoundFx.play(Cue.SEED); LifaMessenger.banner("${s.name}種好了，大約 ${s.need} 點成長就會開", "小花園", "flower") } }
    } }
    looking?.let { l0 ->
        val pl = plots.firstOrNull { it.id == l0.id } ?: l0
        val s = GardenCatalog.seed(pl.seedId)
        if (s == null) looking = null
        else StageOverlay({ looking = null }) {
            Column(Modifier.widthIn(max = 340.dp).fillMaxWidth().clip(LifaShape.card).background(p.paper).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                SvgArt(GardenCatalog.art(s, pl.growth), Modifier.size(140.dp, 175.dp))
                Text(s.name, style = MaterialTheme.typography.headlineSmall, color = p.ink)
                Hint(listOf("種子", "剛發芽", "長葉子", "有花苞了", "盛開")[GardenCatalog.stage(s, pl.growth)] + "・種於 ${TimeUtil.friendly(pl.plantedAt)}")
                LifaProgressBar(pl.growth.toFloat() / s.need, Modifier.padding(vertical = 10.dp), color = p.leaf)
                Text("${pl.growth}/${s.need} 點成長", style = MaterialTheme.typography.labelLarge.copy(fontFamily = Fredoka), color = p.ink2)
                Text(s.desc, style = MaterialTheme.typography.bodyMedium, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("去蓋個章", { looking = null; scope.open("guild") }, kind = ButtonKind.LEAF, icon = "stamp", small = true)
                    NookButton("換別的種", { val id = pl.id; looking = null; vm.exec { val back = digUp(id); LifaMessenger.banner("種子收回來了，退回 $back ${Currency.bells}", "小花園", "refresh") } }, kind = ButtonKind.GHOST, icon = "refresh", small = true)
                }
            }
        }
    }
    got?.let { h ->
        StageOverlay({ got = null }, tint = if (h.shiny) Color(0xFF6B5410) else Color(0xFF234034)) {
            Box(contentAlignment = Alignment.Center) {
                Sparkles(Modifier.size(260.dp), color = if (h.shiny) p.star else hexColor(h.seed.colorHex))
                SvgArt(remember(h) { GardenCatalog.art(h.seed, h.seed.need) }, Modifier.size(180.dp, 225.dp))
            }
            Text((if (h.shiny) "閃亮的" else "") + h.seed.name, style = MaterialTheme.typography.displaySmall, color = Color.White)
            if (h.first) TagChip("新收進圖鑑！", Modifier.padding(top = 6.dp), icon = "book", accent = p.star)
            Text(h.gain.lines().filter { !it.startsWith("賽季") }.joinToString("　"), style = MaterialTheme.typography.titleMedium, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
            Text(h.seed.desc, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 300.dp).padding(top = 6.dp))
            if (h.herbs > 0) Text("也放進巫術的素材櫃了", style = MaterialTheme.typography.titleMedium, color = Color(0xFFFFF6DC), modifier = Modifier.padding(top = 10.dp))
            NookButton("收下", { got = null }, Modifier.padding(top = 18.dp), kind = ButtonKind.STAR, icon = "check", big = true)
        }
    }
}

@Composable
private fun Plot(pl: GardenPlotEntity, modifier: Modifier, onClick: () -> Unit) {
    val p = LifaTheme.colors
    val s = GardenCatalog.seed(pl.seedId)
    val ripe = s != null && pl.growth >= s.need
    val svg = remember(pl.seedId, s?.let { GardenCatalog.stage(it, pl.growth) }) { s?.let { GardenCatalog.art(it, pl.growth) } ?: GardenCatalog.empty }
    val feedback = rememberTapFeedback(); val sway = remember { androidx.compose.animation.core.Animatable(0f) }; val co = androidx.compose.runtime.rememberCoroutineScope()
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(if (ripe) p.star.copy(alpha = 0.35f) else Color.Transparent).clickable(role = Role.Button) { feedback(); co.launch { sway.snapTo(1f); sway.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.18f, stiffness = 160f)) }; onClick() }.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        SvgArt(svg, Modifier.fillMaxWidth().height(104.dp).graphicsLayer { transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.95f); rotationZ = sway.value * 7f }, description = s?.name ?: "空地", animated = s != null)
        if (s == null) Text("空地", style = MaterialTheme.typography.labelSmall, color = p.ink2)
        else if (ripe) Text("可以收成！", style = MaterialTheme.typography.labelSmall, color = p.ink)
        else LifaProgressBar(pl.growth.toFloat() / s.need, Modifier.width(62.dp).padding(vertical = 4.dp), color = p.leaf, height = 7.dp)
    }
}

@Composable
private fun LandForSale(price: Int, modifier: Modifier, onClick: () -> Unit) {
    val p = LifaTheme.colors
    Column(modifier.height(128.dp).dashedBorder(p.ink.copy(alpha = 0.25f), 20.dp).clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        LifaIcon("plus", "開一塊新的地", size = 24.dp, tint = p.ink2)
        Text("$price ${Currency.bells}", style = MaterialTheme.typography.labelSmall, color = p.ink2)
    }
}

@Composable
private fun SeedPicker(bells: Int, stats: Map<String, Int>, fragments: List<FragmentEntity>, onDismiss: () -> Unit, onPick: (SeedDef) -> Unit) {
    val p = LifaTheme.colors
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().clip(LifaShape.card).background(p.paper).padding(16.dp)) {
            Text("今天想種什麼？", style = MaterialTheme.typography.titleLarge, color = p.ink)
            Hint("需要的成長點越少，開得越快。", Modifier.padding(bottom = 8.dp))
            androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GardenCatalog.seeds.forEach { s ->
                    item(key = s.id) {
                        val fr = fragments.firstOrNull { it.id == s.fragmentId }
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.surface).clickable(role = Role.Button) { onPick(s) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            SvgArt(remember(s.id) { GardenCatalog.art(s, s.need) }, Modifier.size(48.dp, 60.dp), animated = false)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(s.name + if ((stats["harvest_${s.id}"] ?: 0) == 0) "　新" else "", style = MaterialTheme.typography.titleMedium, color = p.ink)
                                Hint("${s.need} 點成長・收成 ${s.bells} ${Currency.bells}" + (fr?.let { "、${it.name} ×${s.fragmentQty}" } ?: ""))
                            }
                            TagChip("${s.price}", icon = "bells", accent = if (bells >= s.price) p.star else null)
                        }
                    }
                }
            }
            NookButton("先不種", onDismiss, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.SOFT)
        }
    }
}
