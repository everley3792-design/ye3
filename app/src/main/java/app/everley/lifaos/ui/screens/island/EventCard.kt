// File: app/src/main/java/app/everley/lifaos/ui/screens/island/EventCard.kt
package app.everley.lifaos.ui.screens.island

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
import app.everley.lifaos.data.content.IslandEvents
import app.everley.lifaos.data.content.RoomCatalog
import app.everley.lifaos.data.content.RunningEvent
import app.everley.lifaos.ui.art.SvgArt
import app.everley.lifaos.ui.screens.home.QCheck

/** 首頁的節日活動卡：三件小事、限定家具。做完會自己收起來，錯過明年還會再來。 */
@Composable
fun EventCards(scope: AppScope,compact:Boolean=false) {
    val vm = scope.vm
    val player by vm.player.collectAsStateWithLifecycle()
    val flags = remember(player.eventFlags) { player.flags() }
    val running = remember(player.dayKey, player.loginTotal, flags) { IslandEvents.running(TimeUtil.today(), player.loginTotal, flags).filter { "${it.key}:done" !in flags } }
    if (running.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { (if(compact)running else running.sortedByDescending { it.key.endsWith("-replay") }.take(2)).forEach { r -> key(r.key) { EventCard(scope, r, flags,compact) } } }
}

@Composable
private fun EventCard(scope: AppScope, r: RunningEvent, flags: Set<String>,compact:Boolean=false) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val ev = r.event
    val c = hexColor(ev.colorHex)
    val done = ev.tasks.indices.count { "${r.key}:$it" in flags }
    val gift = RoomCatalog.item(ev.giftId)
    var open by rememberSaveable(r.key,compact) { mutableStateOf(!compact) }
    // 第一次遇到這個活動，Lifa 會先說一次
    LaunchedEffect(r.key,compact) {
        if(compact)return@LaunchedEffect
        val sp = ctx.getSharedPreferences("lifa_events", android.content.Context.MODE_PRIVATE)
        if (!sp.getBoolean(r.key, false)) {
            kotlinx.coroutines.delay(1600)
            if (!LifaMessenger.talking.value) { sp.edit().putBoolean(r.key, true).apply(); LifaMessenger.say(*ev.greet.toTypedArray(), who = ev.who) }
        }
    }
    LifaCard(accent = c) {
        Row(Modifier.clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
            if (gift != null) SvgArt(gift.svg, Modifier.size(68.dp), description = gift.name)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(ev.name, style = MaterialTheme.typography.titleLarge, color = p.ink)
                Hint("自由參加，完成活動後，「${gift?.name}」就搬進你的小屋" + (r.until?.let { "・到 ${it.monthValue}/${it.dayOfMonth}" } ?: ""))
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) { ev.tasks.indices.forEach { i -> Box(Modifier.size(28.dp, 7.dp).clip(RoundedCornerShape(4.dp)).background(if (i < done) c else p.line2)) } }
            }
        }
        if (open) ev.tasks.forEachIndexed { i, t ->
            val ok = "${r.key}:$i" in flags
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                QCheck(ok) {
                    if (!ok) vm.exec {
                        val (g, all) = doEventTask(r.key, i) ?: return@exec
                        joinDay("isle"); SoundFx.play(Cue.STAMP)
                        if (all) vm.popup(app.everley.lifaos.ui.RewardPopup("${gift?.name}搬進來了！", "已經放在你的小屋裡，隨時可以去看看。", ev.icon, ev.colorHex, g, ev.name))
                        else LifaMessenger.banner(g.lines().take(2).joinToString("、"), ev.name, "stamp")
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(t, style = MaterialTheme.typography.bodyLarge, color = if (ok) p.ink3 else p.ink, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** 首頁的「我的島」兩格：花園現在的樣子、小屋的一角。 */
@Composable
fun IslandTiles(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val plots = vm.rows("gardenPlots") { it.gardenPlotDao().observeAll() }
    val ripe = plots.count { pl -> GardenCatalog.seed(pl.seedId)?.let { pl.growth >= it.need } == true }
    val growing = plots.count { it.seedId.isNotBlank() }
    val top = plots.filter { it.seedId.isNotBlank() }.maxByOrNull { pl -> pl.growth.toFloat() / (GardenCatalog.seed(pl.seedId)?.need ?: 1) }
    val art = remember(top?.seedId, top?.growth) { top?.let { t -> GardenCatalog.seed(t.seedId)?.let { GardenCatalog.art(it, t.growth) } } ?: GardenCatalog.art(GardenCatalog.seeds.first(), 2) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Tile("小花園", when { ripe > 0 -> "$ripe 朵可以收成"; growing > 0 -> "$growing 株正在長"; else -> "種下第一顆種子" }, p.leaf, ripe > 0, Modifier.weight(1f), { SvgArt(art, Modifier.size(46.dp, 56.dp)) }) { scope.open("garden") }
        Tile("我的小屋", "佈置想要的房間", p.sakura, false, Modifier.weight(1f), { SvgArt(RoomCatalog.item("rm_moonlamp")!!.svg, Modifier.size(46.dp, 56.dp)) }) { scope.open("room") }
    }
}

@Composable
private fun Tile(title: String, sub: String, color: Color, hot: Boolean, modifier: Modifier, art: @Composable () -> Unit, onClick: () -> Unit) {
    val p = LifaTheme.colors
    val feedback = rememberTapFeedback()
    Row(modifier.clip(RoundedCornerShape(22.dp)).background(if (hot) p.mix(p.star, 0.4f) else p.mix(color, 0.2f)).clickable(role = Role.Button) { feedback(); onClick() }.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        art()
        Spacer(Modifier.width(8.dp))
        Column { Text(title, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(sub, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2) }
    }
}
