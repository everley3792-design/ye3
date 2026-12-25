// File: app/src/main/java/app/everley/lifaos/ui/screens/home/HomeScreen.kt
package app.everley.lifaos.ui.screens.home

import app.everley.lifaos.util.TimeUtil
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.QuestStatus
import app.everley.lifaos.data.local.entity.QuestTier
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.data.repository.Currency
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.receiveAffirmation
import app.everley.lifaos.data.repository.setMainQuest
import app.everley.lifaos.ui.art.MonsterArt
import app.everley.lifaos.ui.art.SvgAnim
import app.everley.lifaos.ui.art.SvgArt
import app.everley.lifaos.ui.components.AppTile
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CountBadge
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.navigation.AppRegistry
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.navigation.NavMemory
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.common.rememberNow
import app.everley.lifaos.ui.screens.common.rewardText
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import java.time.LocalDateTime

/**
 * 島嶼首頁（與網頁版相同的排版）：
 * 活的小島（時鐘、天氣、居民、建築入口）→ Lifa 的肯定語泡泡 → 8 個區域圖示與最近用過 → 島嶼導覽 →
 * 印章／寶箱／通行證／星輝印章 → 奇遇與 Boss → 節日活動 → 今日焦點（左右滑）→ 推薦給現在的你。
 */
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
    val bosses by vm.bosses.collectAsStateWithLifecycle()
    val pass by vm.passInfo.collectAsStateWithLifecycle()
    val fragments by vm.fragments.collectAsStateWithLifecycle()
    val items by vm.itemDefs.collectAsStateWithLifecycle()
    val unread by vm.unreadMail.collectAsStateWithLifecycle()
    val badges by vm.badges.collectAsStateWithLifecycle()
    val recent = remember(quests) { NavMemory.recent(context) }
    val recommended = remember(quests, prefs.energy, locks) {
        GameMath.recommended(quests.filter { it.id !in locks && !it.hidden }, prefs.energy, 3)
    }
    val now = rememberNow(true, 15_000)
    val dt = remember(now / 60_000) { LocalDateTime.now() }

    ScreenList {
        item(key = "island_view") {
            Box(Modifier.fillMaxWidth().height(392.dp).clip(RoundedCornerShape(topStart = 38.dp, topEnd = 42.dp, bottomEnd = 36.dp, bottomStart = 44.dp)).background(p.surface).padding(5.dp).clip(RoundedCornerShape(topStart = 34.dp, topEnd = 38.dp, bottomEnd = 32.dp, bottomStart = 40.dp))) {
                app.everley.lifaos.ui.island.IslandView(
                    scope, false, Modifier.fillMaxSize(), onEnter = { id, at -> app.everley.lifaos.ui.island.enterPlace(scope, id, at, onOpenHub) },
                    overlay = { IslandHud(scope, player.nickname, title, prefs.energy, unread, player.socialBattery, player.comebackRemaining, fate?.takeIf { !it.accepted }?.fate?.kind) },
                )
            }
        }
        item { AffCard(scope, player.nickname, dt.hour) }

        // 8 個區域（網頁版 hub-grid）
        item {
            Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                AppRegistry.availableHubs.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        row.forEachIndexed { i, h ->
                            val badge = AppRegistry.hubApps(h.id).sumOf { badges[it.id] ?: 0 }
                            AppTile(h.name, h.icon, hexColor(h.colorHex), { onOpenHub(h.id) }, Modifier.weight(1f), badge = badge, tileSize = 60.dp, description = "${h.name}：${h.desc}", phase = i)
                        }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val apps = recent.mapNotNull { AppRegistry.get(it) }.take(4)
                    if (apps.isEmpty()) Text("打開過的 App 會出現在這裡，方便直接回去。", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink3)
                    else {
                        Text("最近用過", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink3)
                        apps.forEach { a ->
                            val c = hexColor(a.colorHex)
                            Row(
                                Modifier.clip(RoundedCornerShape(50)).background(p.mix(c, 0.16f)).clickable(role = Role.Button) { scope.open(a.id) }.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LifaIcon(a.icon, null, size = 16.dp, tint = p.mix(c, 0.7f, p.ink))
                                Spacer(Modifier.width(5.dp))
                                Text(a.name, style = MaterialTheme.typography.labelSmall, color = p.ink, maxLines = 1)
                            }
                        }
                    }
                }
                app.everley.lifaos.ui.components.IconCircleButton("sliders", "創世調校", { scope.open("genesis") }, size = 36.dp, background = Color.Transparent)
                app.everley.lifaos.ui.components.IconCircleButton("dots", "設定", { scope.open("settings") }, size = 36.dp, background = Color.Transparent)
            }
        }

        if ((player.stats["g_active"] ?: 0) == 1 && !player.guideDone) item(key = "guide") { GuideCard(scope, player.guideStep) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RpgTile("stamp", "今日印章", if (player.stampedToday > 0) "已蓋 ${player.stampedToday} 枚" else "任意完成 1 件", Modifier.weight(1f), on = player.stampedToday > 0) { scope.open("guild") }
                    RpgTile(
                        "chest", "每日寶箱", when (player.chestState) { "ready" -> "可以開了！"; "opened" -> "今天開過了"; else -> "做 1 件就開" }, Modifier.weight(1f),
                        ready = player.chestState == "ready", dim = player.chestState == "opened",
                    ) {
                        when (player.chestState) {
                            "ready" -> LifaMessenger.ask("寶箱打開了！三個選一個，不管選哪個都不會錯。", player.chestOptions.map { rewardText(it, fragments, items) }, who = "Lifa") { i -> vm.openChest(i) }
                            "opened" -> LifaMessenger.say("今天的小禮物已經收好了，明天再來。")
                            else -> LifaMessenger.say("任意完成 1 件任務蓋章，寶箱就會打開。")
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RpgTile("crown", "Lv.${pass.level}", pass.festivalName, Modifier.weight(1f), bar = pass.expIntoLevel.toFloat() / pass.expPerLevel.coerceAtLeast(1)) { scope.open("pass") }
                    RpgTile("star", "${player.starSeals}", Currency.seals, Modifier.weight(1f)) { scope.open("genesis") }
                }
            }
        }
        fate?.takeIf { it.accepted }?.let { af ->
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface).padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LifaIcon(if (af.fate.kind == "pigeon") "send" else "balloon", null, size = 22.dp, tint = p.ink2)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(af.fate.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                            Text("奇遇進行中・做完再回來蓋章就好", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        NookButton("做完了", { vm.completeFate() }, Modifier.weight(1f), icon = "check", small = true)
                        NookButton("先放下", { vm.dismissFate() }, Modifier.weight(1f), kind = ButtonKind.GHOST, small = true)
                    }
                }
            }
        }
        bosses.firstOrNull { it.id == player.targetBossId && it.status == "active" }?.let { b ->
            item {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.mix(p.coral, 0.16f))
                        .clickable(role = Role.Button) { scope.open("boss") }.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MonsterArt(b.shape, b.colorHex, size = 54.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(b.name, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        LifaProgressBar(b.hp.toFloat() / b.hpMax.coerceAtLeast(1), color = p.coral, height = 8.dp, modifier = Modifier.padding(top = 3.dp))
                        Text("HP ${b.hp}/${b.hpMax}${if (b.unit == "min") " 分鐘" else " 步"}・永不回血", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2, modifier = Modifier.padding(top = 3.dp))
                    }
                    LifaIcon("chev", null, size = 18.dp, tint = p.ink3)
                }
            }
        }

        item(key = "events") { app.everley.lifaos.ui.screens.island.EventCards(scope) }
        item(key = "island") { app.everley.lifaos.ui.screens.island.IslandTiles(scope) }

        // 今日焦點
        item { SectionHeader("今日焦點") { Text("左右滑動", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink3) } }
        item { FocusCards(scope) }

        if (recommended.isNotEmpty()) {
            item {
                SectionHeader(when (prefs.energy) { EnergyMode.LOW -> "1～5 分鐘就好"; EnergyMode.SURGE -> "適合導流的創作任務"; else -> "推薦給現在的你" }) {
                    NookButton("全部", { scope.open("guild") }, kind = ButtonKind.GHOST, icon = "chev", small = true)
                }
            }
            recommended.forEach { q ->
                item(key = "rec_" + q.id) {
                    Row(
                        Modifier.fillMaxWidth().defaultMinSize(minHeight = 58.dp).clip(RoundedCornerShape(29.dp)).background(p.surface).padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        QCheck(false) { vm.completeQuest(q.id) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(q.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                            Text(
                                listOfNotNull(if (q.durationMin > 0) "${q.durationMin} 分鐘" else null, "+${q.rewardBells} ${Currency.bells}", if (q.rewardTickets > 0) "+${q.rewardTickets} 券" else null).joinToString("・"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 完成圈（網頁版 .qcheck）：44dp 奶油色圓圈，完成後變成綠底白勾。 */
@Composable
fun QCheck(done: Boolean, count: String = "", onClick: () -> Unit) {
    val p = LifaTheme.colors
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(if (done) p.leaf else p.paper)
            .then(if (done) Modifier else Modifier.border(3.dp, p.line2, CircleShape))
            .clickable(role = Role.Checkbox, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (done) LifaIcon("check", null, size = 24.dp, tint = Color.White)
        else if (count.isNotEmpty()) Text(count, style = MaterialTheme.typography.titleMedium.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka), color = p.ink2)
    }
}

/** 小島上的看板：左下時鐘、右上天氣與信件、奇遇氣球、全畫面散步。 */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.IslandHud(scope: AppScope, name: String, title: String, energy: EnergyMode, unread: Int, social: Int, comeback: Int, fateKind: String?) {
    val p = LifaTheme.colors
    Box(Modifier.fillMaxSize()) {
        app.everley.lifaos.ui.island.ClockPlaque(Modifier.align(Alignment.BottomStart).padding(10.dp))
        Row(
            Modifier.align(Alignment.BottomEnd).padding(10.dp).clip(RoundedCornerShape(50)).background(p.star).clickable(role = Role.Button) { scope.open("island") }.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { LifaIcon("compass", null, size = 17.dp, tint = p.onStar); Spacer(Modifier.width(5.dp)); Text("出門散步", style = MaterialTheme.typography.labelLarge, color = p.onStar) }
        val chipBg = p.surface.copy(alpha = 0.88f)
        // 天氣（點了看稱號）
        Row(
            Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 10.dp).clip(RoundedCornerShape(50)).background(chipBg)
                .clickable(role = Role.Button) { scope.open("titles") }.padding(horizontal = 10.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val (ic, label) = when (energy) { EnergyMode.LOW -> "rain" to "低電量休養雨天"; EnergyMode.SURGE -> "storm" to "高能閃電風暴"; else -> "sun" to "穩穩的晴天" }
            LifaIcon(ic, null, size = 14.dp, tint = p.ink)
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = p.ink)
        }
        if (unread > 0) Box(Modifier.align(Alignment.TopEnd).padding(top = 44.dp, end = 10.dp)) {
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(p.surface.copy(alpha = 0.9f)).clickable(role = Role.Button) { scope.open("mailbox") },
                contentAlignment = Alignment.Center,
            ) { LifaIcon("mail", null, size = 18.dp, tint = p.ink) }
            CountBadge(unread, Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-4).dp))
        }
        val buffs = buildList {
            if (social <= 25) add("shield" to hexColor("#5FBF8F"))
            if (comeback > 0) add("cup" to hexColor("#FF93B0"))
        }
        if (buffs.isNotEmpty()) Row(Modifier.align(Alignment.TopEnd).padding(end = 52.dp, top = 48.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            buffs.forEach { (ic, c) -> Box(Modifier.size(22.dp).clip(CircleShape).background(c), contentAlignment = Alignment.Center) { LifaIcon(ic, null, size = 13.dp, tint = Color.White) } }
        }
        // 名牌
        Row(
            Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 8.dp).clip(RoundedCornerShape(50)).background(chipBg).padding(horizontal = 10.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(name, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = p.ink)
            if (title.isNotBlank()) { Spacer(Modifier.width(6.dp)); Text(title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        // 奇遇氣球／信鴿
        if (fateKind != null) {
            val t = app.everley.lifaos.ui.components.rememberLoop(-1f, 1f, 2500)
            Box(
                Modifier.align(Alignment.TopStart).padding(start = 60.dp, top = 40.dp).graphicsLayer { translationY = t.value * 4.dp.toPx(); rotationZ = t.value * 4f }
                    .clickable(role = Role.Button) {
                        val af = scope.vm.activeFate.value ?: return@clickable
                        LifaMessenger.ask("${if (af.fate.kind == "pigeon") "信鴿" else "氣球"}帶來一個小小的奇遇：${af.fate.title}${if (af.fate.note.isNotBlank()) "。" + af.fate.note else ""}", listOf("接下", "下次吧"), who = "宇宙暗示") { i ->
                            if (i == 0) scope.vm.acceptFate() else scope.vm.dismissFate()
                        }
                    },
            ) { if (fateKind == "pigeon") app.everley.lifaos.ui.art.PigeonArt(size = 54.dp) else app.everley.lifaos.ui.art.BalloonArt(size = 54.dp) }
        }
    }
}

/** Lifa 的肯定語泡泡（網頁版 .aff-card）：點一下換一句，長按「接收」這一句。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AffCard(scope: AppScope, name: String, hour: Int) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val affs = vm.rows("affirmations") { it.affirmationDao().observeAll() }
    var idx by rememberSaveable { mutableIntStateOf((System.currentTimeMillis() / 3_600_000L).toInt()) }
    val text = if (affs.isEmpty()) "我已經被好好地接住了。" else affs[((idx % affs.size) + affs.size) % affs.size].text
    val bob = app.everley.lifaos.ui.components.rememberLoop(0f, 1f, 500)
    Box(Modifier.fillMaxWidth().padding(top = 18.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 40.dp, topEnd = 36.dp, bottomEnd = 42.dp, bottomStart = 38.dp)).background(p.note)
                .combinedClickable(
                    onClick = { app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.POP); idx++ },
                    onLongClick = {
                        val a = affs.getOrNull(((idx % affs.size.coerceAtLeast(1)) + affs.size) % affs.size.coerceAtLeast(1)) ?: return@combinedClickable
                        val id = a.id; vm.act("接收肯定語", "sparkle") { receiveAffirmation(id) }
                    },
                )
                .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 20.dp),
            verticalAlignment = Alignment.Top,
        ) {
            LifaIcon("sparkle", null, size = 22.dp, tint = p.orange, modifier = Modifier.padding(top = 2.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(text, style = MaterialTheme.typography.titleMedium.copy(lineHeight = 24.sp), color = p.ink)
                Text("${when { hour < 5 -> "夜深了"; hour < 11 -> "早安"; hour < 18 -> "午安"; else -> "晚安" }}，$name。點一下換一句，長按接收", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2, modifier = Modifier.padding(top = 2.dp))
            }
        }
        Text(
            "Lifa", style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Black), color = Color(0xFF4A2A00),
            modifier = Modifier.offset(x = 20.dp, y = (-14).dp).rotate(-4f).clip(RoundedCornerShape(50)).background(p.orange).padding(horizontal = 16.dp, vertical = 3.dp),
        )
        Canvas(Modifier.align(Alignment.BottomEnd).padding(end = 22.dp, bottom = 10.dp).graphicsLayer { translationY = bob.value * 3.dp.toPx() }.size(14.dp, 9.dp)) {
            drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2, size.height); close() }, p.orange)
        }
    }
}

/** 印章／寶箱／通行證／星輝印章的小格子（網頁版 .rs）。 */
@Composable
private fun RpgTile(icon: String, title: String, sub: String, modifier: Modifier, on: Boolean = false, ready: Boolean = false, dim: Boolean = false, bar: Float? = null, onClick: () -> Unit) {
    val p = LifaTheme.colors
    val bg = when { on -> p.mix(p.leaf, 0.2f); ready -> p.mix(p.star, 0.45f); else -> p.surface }
    val bob = app.everley.lifaos.ui.components.rememberLoop(0f, 1f, 600, enabled = ready)
    Row(
        modifier.defaultMinSize(minHeight = 56.dp).clip(RoundedCornerShape(20.dp)).background(bg).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp).then(if (dim) Modifier.background(Color.Transparent) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LifaIcon(icon, null, size = 26.dp, tint = when { on -> p.leaf; ready -> p.inkOf(p.star); else -> p.ink2 }, modifier = Modifier.graphicsLayer { translationY = -bob.value * 3.dp.toPx() })
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = if (dim) p.ink2 else p.ink, maxLines = 1)
            Text(sub, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (bar != null) LifaProgressBar(bar, color = p.star, height = 6.dp, modifier = Modifier.padding(top = 3.dp))
        }
    }
}

/** 今日焦點（網頁版 .hscroll .fcard）：主線、能量檔位、存款里程碑、今日小結，左右滑動，選中的有黃框。 */
@Composable
private fun FocusCards(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val player by vm.player.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val quests by vm.quests.collectAsStateWithLifecycle()
    val ledger by vm.ledger.collectAsStateWithLifecycle()
    var sel by rememberSaveable { mutableIntStateOf(0) }
    var editSavings by remember { mutableStateOf(false) }
    val mains = quests.filter { it.tier == QuestTier.MAIN && it.status != QuestStatus.DONE }
    val main = quests.firstOrNull { it.id == player.mainQuestId } ?: mains.firstOrNull()
    val today = java.time.LocalDate.now().toString()
    val doneToday = quests.count { it.status == QuestStatus.DONE && it.doneAt.startsWith(today) }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FCard(0, sel, { sel = it }, "flag", "進行中的主線目標") {
            if (main == null) {
                Text("還沒有主線目標。", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium), color = p.ink2)
                NookButton("設定主線", { scope.open("guild") }, Modifier.padding(top = 12.dp), icon = "plus", small = true)
            } else {
                Text(main.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, lineHeight = 24.sp), color = p.ink)
                val tot = main.target.coerceAtLeast(1)
                LifaProgressBar(main.progress.toFloat() / tot, color = p.orange, modifier = Modifier.padding(top = 12.dp))
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${main.progress}/${main.target} 個里程碑", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2, modifier = Modifier.weight(1f))
                    Row(Modifier.clip(RoundedCornerShape(50)).background(p.mix(p.star, 0.35f)).padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        LifaIcon("bells", null, size = 13.dp, tint = p.orange); Spacer(Modifier.width(3.dp))
                        Text("+%,d".format(main.rewardBells), style = MaterialTheme.typography.labelSmall.copy(fontFamily = Fredoka), color = p.inkOf(p.wood))
                    }
                }
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("查看", { scope.open("guild") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "chev", small = true)
                    NookButton("換一個", {
                        if (mains.isEmpty()) LifaMessenger.say("目前沒有其他主線目標。")
                        else { val i = mains.indexOfFirst { it.id == main.id }; val nx = mains[(i + 1) % mains.size].id; vm.exec { setMainQuest(nx) } }
                    }, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "refresh", small = true)
                }
            }
        }
        FCard(1, sel, { sel = it }, "bolt", "今日能量檔位") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EnergyMode.entries.forEach { m ->
                    val on = prefs.energy == m
                    Column(
                        Modifier.weight(1f).offset(y = if (on) (-3).dp else 0.dp).clip(RoundedCornerShape(20.dp))
                            .background(if (on) p.ink else p.mix(when (m) { EnergyMode.LOW -> p.star; EnergyMode.STEADY -> p.leaf; EnergyMode.SURGE -> p.indigo }, 0.22f))
                            .clickable(role = Role.Button) { vm.setEnergy(m); LifaMessenger.say(energyTip(m), who = m.label) }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        LifaIcon(app.everley.lifaos.ui.navigation.ENERGY_ICON.getValue(m), null, size = 20.dp, tint = if (on) p.surface else p.ink)
                        Text(m.short, style = MaterialTheme.typography.labelSmall, color = if (on) p.surface else p.ink, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
            Text(energyTip(prefs.energy), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2, modifier = Modifier.padding(top = 12.dp))
        }
        FCard(2, sel, { sel = it }, "bells", "存款里程碑") {
            val goal = player.savingsGoalTwd.coerceAtLeast(1)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(GameMath.formatNt(ledger.total), style = MaterialTheme.typography.displaySmall.copy(fontFamily = Fredoka, fontSize = 28.sp), color = p.inkOf(p.wood), modifier = Modifier.weight(1f))
                Text("目標 ${GameMath.formatNt(goal)}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2)
            }
            LifaProgressBar(ledger.total.toFloat() / goal, color = p.leaf, height = 14.dp, marks = listOf(0.2f, 0.5f, 0.8f), modifier = Modifier.padding(top = 8.dp))
            Text(if (ledger.total >= goal) "已經達標了！存款門檻亮起來了。" else "再 ${GameMath.formatNt(goal - ledger.total)} 就到了，每一塊都算數。", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2, modifier = Modifier.padding(top = 8.dp))
            NookButton("修改存款目標", { editSavings = true }, Modifier.padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "edit", small = true)
        }
        FCard(3, sel, { sel = it }, "sun", "今日小結") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                    app.everley.lifaos.ui.components.RingProgress(minOf(1f, doneToday / 5f), Modifier.size(58.dp), color = p.orange, stroke = 7.dp)
                    Text("$doneToday", style = MaterialTheme.typography.titleLarge.copy(fontFamily = Fredoka), color = p.ink)
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("今天完成 $doneToday 個任務", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Text("沒完成的都在「改天再試」，不扣分。", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2)
                }
            }
            app.everley.lifaos.ui.components.SoftDivider()
            Text("今天剩下的時間都是你的", style = MaterialTheme.typography.labelLarge, color = p.ink)
        }
    }
    if (editSavings) SavingsEditor(vm) { editSavings = false }
}

private fun energyTip(m: EnergyMode) = when (m) {
    EnergyMode.LOW -> "低電量的日子，只留下 1～5 分鐘的小事。休息也算數。"
    EnergyMode.STEADY -> "照著自己的節奏，一步一步就好。"
    EnergyMode.SURGE -> "能量很多的時候，把它導進創作；花錢的事先放進冷靜箱。"
}

@Composable
private fun FCard(i: Int, sel: Int, onSel: (Int) -> Unit, icon: String, head: String, content: @Composable () -> Unit) {
    val p = LifaTheme.colors
    val on = i == sel
    val lift by androidx.compose.animation.core.animateDpAsState(if (on && LifaTheme.motion.enabled) (-4).dp else 0.dp, label = "lift")
    Column(
        Modifier.width(270.dp).offset(y = lift).then(if (on) Modifier.border(4.dp, p.sel, RoundedCornerShape(34.dp)) else Modifier)
            .clip(RoundedCornerShape(34.dp)).background(p.surface).clickable(role = Role.Button) { onSel(i) }.padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
            LifaIcon(icon, null, size = 16.dp, tint = p.orange)
            Spacer(Modifier.width(6.dp))
            Text(head, style = MaterialTheme.typography.labelSmall, color = p.ink2)
        }
        content()
    }
}
