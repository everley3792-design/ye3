// File: app/src/main/java/app/everley/lifaos/ui/screens/home/HomeScreen.kt
package app.everley.lifaos.ui.screens.home

import app.everley.lifaos.ui.screens.daily.recs
import androidx.compose.ui.input.nestedscroll.nestedScroll
import app.everley.lifaos.util.TimeUtil
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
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
import kotlinx.coroutines.launch
import app.everley.lifaos.ui.components.focusRing
import app.everley.lifaos.ui.components.squish
import app.everley.lifaos.ui.components.wrongOnLong
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.semantics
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
import app.everley.lifaos.ui.art.HeroArt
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
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.navigation.AppRegistry
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.common.rememberMinute
import app.everley.lifaos.ui.screens.common.rewardText
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import java.time.LocalDateTime

/** 首頁的風景最多往下拉開多少 */
private val PULL_MAX = 200.dp

/**
 * 島嶼首頁（與網頁版相同的排版）：
 * 時間風景橫幅 → 大時鐘 → Lifa 的肯定語泡泡 → 島嶼導覽 → 印章／寶箱／通行證／星輝印章 → 奇遇與 Boss →
 * 8 個區域圖示與最近用過 → 今日焦點（左右滑）→ 推薦給現在的你。
 */
@Composable
fun HomeScreen(scope: AppScope, onOpenHub: (String) -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    // 橫放時，時鐘和八個區域在左邊那一欄，這裡就不重複
    val wide = app.everley.lifaos.ui.navigation.LocalWide.current
    val context = LocalContext.current
    val player by vm.player.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val title by vm.titleText.collectAsStateWithLifecycle()
    val fate by vm.activeFate.collectAsStateWithLifecycle()
    val bosses by vm.bosses.collectAsStateWithLifecycle()
    val pass by vm.passInfo.collectAsStateWithLifecycle()
    val fragments by vm.fragments.collectAsStateWithLifecycle()
    val items by vm.itemDefs.collectAsStateWithLifecycle()
    val unread by vm.unreadMail.collectAsStateWithLifecycle()
    val rawBadges by vm.badges.collectAsStateWithLifecycle();val sealed=app.everley.lifaos.ui.screens.safe.sealedNow(vm);val locked=app.everley.lifaos.ui.navigation.LockBook.all(context);val badges=rawBadges.filterKeys{app.everley.lifaos.ui.navigation.NavigationPolicy.previewAllowed(it,sealed,locked)&&!app.everley.lifaos.ui.navigation.NavMemory.isHidden(context,it)}
    val face by vm.face.collectAsStateWithLifecycle()
    val dt = rememberMinute()
    // 從通知或小工具跳去別頁再回來時，搜尋和整理的紙片不會又自己打開
    var search by remember { mutableStateOf(false) }
    var arrange by remember { mutableStateOf(false) }
    if (search) HomeSearch(scope) { search = false }
    if (arrange) ArrangeSheet(vm) { arrange = false }
    RainSound(prefs.energy == EnergyMode.LOW && prefs.sound && prefs.rainSound)

    // 低電量：首頁只留一句話、一件小事、一個「今天先這樣」
    var whole by rememberSaveable { mutableStateOf(false) }
    val quiet = prefs.energy == EnergyMode.LOW && !whole
    val facts = app.everley.lifaos.ui.screens.care.rememberFacts(vm, 21)
    val lampRows = vm.rows("rec_lamp") { it.recordDao().observeKind(app.everley.lifaos.data.local.entity.Rec.LAMP) }
    val lamp = remember(facts, lampRows, prefs.energy, prefs.coolingLock) {
        val asked = lampRows.maxOfOrNull { it.tag }.orEmpty()
        if (prefs.coolingLock || asked.isNotBlank() && asked > TimeUtil.today().minusDays(3).toString()) emptyList() else app.everley.lifaos.data.repository.WeekMath.lamp(facts, prefs.energy)
    }
    fun lampSeen(state: String) = vm.exec { val d = TimeUtil.todayKey(); save(app.everley.lifaos.data.local.entity.RecordEntity("lamp_$d", app.everley.lifaos.data.local.entity.Rec.LAMP, tag = d, state = state, at = TimeUtil.nowIso())) }

    // 在最上面再往下拉，風景會打開；放手彈回去
    val pull = remember { androidx.compose.animation.core.Animatable(0f) }
    val co = androidx.compose.runtime.rememberCoroutineScope()
    val limit = with(androidx.compose.ui.platform.LocalDensity.current) { PULL_MAX.toPx() }
    val opened = remember(limit) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            var rang = false
            override fun onPreScroll(available: Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): Offset {
                if (pull.value <= 0f || available.y >= 0f) return Offset.Zero
                val to = (pull.value + available.y).coerceAtLeast(0f); val used = to - pull.value
                co.launch { pull.snapTo(to) }
                return Offset(0f, used)
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): Offset {
                if (available.y <= 0f || source != androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) return Offset.Zero
                val to = (pull.value + available.y * 0.62f * (1f - pull.value / limit * 0.7f)).coerceIn(0f, limit)
                if (!rang && to > limit * 0.35f) { rang = true; app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.PULL) }
                co.launch { pull.snapTo(to) }
                return Offset(0f, available.y)
            }
            override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                rang = false
                if (pull.value <= 0f) return androidx.compose.ui.unit.Velocity.Zero
                co.launch { pull.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.72f, stiffness = 220f)) }
                return available
            }
        }
    }
    ScreenList(Modifier.nestedScroll(opened)) {
        item { HeroScene(scope, dt, face.nickname, title, prefs.energy, unread, player.socialBattery, player.comebackRemaining, fate?.takeIf { !it.accepted }?.fate?.kind, pull) }
        if (!wide) item { ClockBox(dt) }
        item(key = "daily_dock") { HomeDailyDock(scope, quiet) }
        item(key = "morning") { MorningCard(scope) }
        item { AffCard(scope, face.appCall.ifBlank { face.nickname }, dt.hour) }
        if (lamp.isNotEmpty()) item(key = "lamp") {
            app.everley.lifaos.ui.screens.care.LampCard(lamp, onLock = { lampSeen("lock"); vm.exec { vm.prefsStore.setCoolingLock(true) }; LifaMessenger.banner("冷靜鎖打開了，想買的先放三天", "冷靜箱", "lock") }, onNo = { lampSeen("no") })
        }
        if (quiet) {
            item(key = "one") { app.everley.lifaos.ui.screens.care.OneThingCard(scope) }
            // 藥和毛孩還是要記得，其他的今天都不用看
            item(key = "low_today") { app.everley.lifaos.ui.screens.today.TodayCard(scope, low = true) }
            item(key = "quiet_row") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("平安卡", { scope.open("safety") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "buoy")
                    NookButton("避難小島", { scope.open("escape") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "umbrella")
                }
            }
            item(key = "often_low") { OftenRow(scope, { search = true }, { arrange = true }) }
            item(key = "whole") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    NookButton("打開完整的首頁", { whole = true }, kind = ButtonKind.GHOST, small = true)
                    NookButton("今天有電了", { vm.setEnergy(EnergyMode.STEADY) }, kind = ButtonKind.GHOST, icon = "leaf", small = true)
                }
            }
            return@ScreenList
        }
        item(key = "now") { app.everley.lifaos.ui.screens.today.NowCard(scope) }
        item(key = "today") { app.everley.lifaos.ui.screens.today.TodayCard(scope) }
        // 8 個區域（網頁版 hub-grid）；長按可以直接跳進裡面的 App
        if (!wide) item(key = "hubs") {
            Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                AppRegistry.availableHubs.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        row.forEachIndexed { i, h ->
                            val badge = AppRegistry.hubApps(h.id).sumOf { badges[it.id] ?: 0 }
                            AppTile(h.name, h.icon, hexColor(h.colorHex), { onOpenHub(h.id) }, Modifier.weight(1f), badge = badge, tileSize = 64.dp, description = "${h.name}：${h.desc}", phase = i, art = h.art, menu = app.everley.lifaos.ui.navigation.hubMenu(context, h.id, scope.open))
                        }
                    }
                }
            }
        }
        item(key = "week_garden") { WeekGarden(scope) }
        item(key = "words") { SmartNotes(scope) }
        item(key = "best") { BestPick(scope) }
        item(key = "samples") { app.everley.lifaos.ui.screens.today.SampleCard(scope) }
        item(key = "tea") { TeaHomeCard(scope) }
        if (prefs.energy == EnergyMode.LOW) item(key = "fold") { NookButton("收回去，只看一件事", { whole = false }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "moon") }
        if ((player.stats["g_active"] ?: 0) == 1 && !player.guideDone) item(key = "guide") { GuideCard(scope, player.guideStep) }
        if ((player.stats["g_active"] ?: 0) != 1 || player.guideDone) item(key = "news") { NewsCard(scope) }
        item(key = "notes") { app.everley.lifaos.ui.screens.daily.HomeNotes(scope) }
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
        item(key = "safe") { app.everley.lifaos.ui.screens.life.SafeSpendCard(vm, compact = true) }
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

        item(key = "folders") { FolderRow(scope) }
        item(key = "often") { OftenRow(scope, { search = true }, { arrange = true }) }

        item(key = "events") { app.everley.lifaos.ui.screens.island.EventCards(scope) }
        item(key = "island") { app.everley.lifaos.ui.screens.island.IslandTiles(scope) }

        // 今日焦點
        item { SectionHeader("今日焦點") { Text("左右滑動", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink3) } }
        item { FocusCards(scope) }
    }
}

/** 完成圈：奶油色圓圈。按下去縮一下，完成時綠章蓋下來、噴出一圈小葉子。 */
@Composable
fun QCheck(done: Boolean, count: String = "", onClick: () -> Unit) {
    val p = LifaTheme.colors
    val motion = LifaTheme.motion.enabled
    val ctx = LocalContext.current
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pop = remember { androidx.compose.animation.core.Animatable(1f) }
    val burst = remember { androidx.compose.animation.core.Animatable(1f) }
    val before = remember { booleanArrayOf(done) }
    androidx.compose.runtime.LaunchedEffect(done) {
        if (done && !before[0] && motion) {
            launch { burst.snapTo(0f); burst.animateTo(1f, tween(520)) }
            pop.snapTo(1.5f); pop.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.42f, stiffness = 620f))
        }
        before[0] = done
    }
    Box(
        Modifier.size(46.dp).drawBehind {
            val v = burst.value
            if (v < 1f) for (i in 0 until 8) {
                val a = i * Math.PI / 4
                val r = size.minDimension * (0.45f + 0.55f * v)
                drawCircle(if (i % 2 == 0) p.star else p.leaf, (1 - v) * 5.dp.toPx(), Offset(center.x + (kotlin.math.cos(a) * r).toFloat(), center.y + (kotlin.math.sin(a) * r).toFloat()))
            }
        }.graphicsLayer { scaleX = pop.value; scaleY = pop.value }.squish(source, 0.82f).clip(CircleShape).background(if (done) p.leaf else p.paper)
            .then(if (done) Modifier else Modifier.border(4.dp, p.line2, CircleShape))
            .clickable(source, null, role = Role.Checkbox) { app.everley.lifaos.audio.Haptics.stamp(ctx); onClick() }
            .semantics { contentDescription = if (done) "已經打勾" else "打勾" },
        contentAlignment = Alignment.Center,
    ) {
        if (done) LifaIcon("check", null, size = 26.dp, tint = Color.White)
        else if (count.isNotEmpty()) Text(count, style = MaterialTheme.typography.titleMedium.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka), color = p.ink2)
    }
}

/** 時間風景（網頁版 heroScene）：依現在的時段換天色、太陽／月亮的位置，雲與鳥慢慢飛過。 */
@Composable
private fun HeroScene(scope: AppScope, dt: LocalDateTime, name: String, title: String, energy: EnergyMode, unread: Int, social: Int, comeback: Int, fateKind: String?, pull: androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D>) {
    val p = LifaTheme.colors
    // 光、天空和雲都照時間慢慢變，日出日落跟著台灣的季節走
    val hr = HeroArt.sceneHour(dt)
    val step = HeroArt.step(hr)
    val light = remember(step) { HeroArt.light(hr) }
    val ph = HeroArt.phaseOf(hr)
    val ctx = LocalContext.current
    val season = TimeUtil.seasonOf().id
    val sky = remember((hr * 12).toInt()) { heroSky(hr, light) }
    val move = remember((light.night * 5).toInt()) { heroMove(light.night) }
    val land by androidx.compose.runtime.produceState(HeroArt.cached(season, step), season, step) {
        value = HeroArt.cached(season, step) ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { HeroArt.land(ctx, season, step) }
    }
    val periods = mapOf("cl1" to 42f, "cl2" to 58f)
    val delays = mapOf("cl1" to -8f, "cl2" to -30f, "bd1" to -4f, "bd2" to -9f)
    var pick by remember { mutableStateOf(false) }
    if (pick) EnergyPick(energy, { scope.vm.setEnergy(it); pick = false }, { pick = false })
    // 往下拉多少：天空往上長，房子和樹跟著慢慢靠近一點
    val more = with(androidx.compose.ui.platform.LocalDensity.current) { pull.value.toDp() }
    val f = (more / PULL_MAX).coerceIn(0f, 1f)
    Box(Modifier.fillMaxWidth().height(134.dp + more).clip(RoundedCornerShape(topStart = 40.dp, topEnd = 36.dp, bottomEnd = 42.dp, bottomStart = 34.dp)).background(p.surface).padding(4.dp).clip(RoundedCornerShape(topStart = 36.dp, topEnd = 32.dp, bottomEnd = 38.dp, bottomStart = 30.dp)).background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(light.top, light.bottom)))) {
        SvgArt(
            sky, Modifier.fillMaxWidth().height(126.dp * (1f + 0.5f * f)).align(Alignment.TopCenter), periodMs = 13_000, fill = true,
            anim = { cls, t ->
                when (cls) {
                    "sunb" -> { val k = 1f + 0.10f * (kotlin.math.sin(t / 6.5f * Math.PI * 2).toFloat() * 0.5f + 0.5f); SvgAnim(scaleX = k, scaleY = k) }
                    "tw" -> SvgAnim(alpha = 0.25f + 0.75f * (kotlin.math.sin(t / 2.6f * Math.PI * 2).toFloat() * 0.5f + 0.5f))
                    else -> null
                }
            },
        )
        SvgArt(
            move, Modifier.fillMaxWidth().height(126.dp * (1f + 0.5f * f)).align(Alignment.TopCenter), periodMs = 1_218_000, fill = true,
            anim = { cls, t ->
                when (cls) {
                    "cl1", "cl2" -> { val per = periods.getValue(cls); val f = (((t - delays.getValue(cls)) % per) + per) % per / per; SvgAnim(dx = -90f + f * 540f) }
                    "bd1", "bd2" -> { val f = (((t - delays.getValue(cls)) % 15f) + 15f) % 15f / 15f; SvgAnim(dx = -40f + f * 470f, dy = -26f * f) }
                    "fl" -> SvgAnim(scaleY = 1f - 0.55f * ((kotlin.math.sin(t * Math.PI * 2).toFloat() * 0.5f) + 0.5f), pivot = Offset(10f, -3f))
                    else -> null
                }
            },
        )
        land?.let { SvgArt(it, Modifier.fillMaxWidth().height(126.dp * (1f + 0.42f * f)).align(Alignment.BottomCenter).graphicsLayer {}, animated = false, fill = true) }
        if (LifaTheme.motion.enabled) { if (energy == EnergyMode.LOW) RainFx(Modifier.fillMaxSize()) else SeasonFx(TimeUtil.seasonOf().id, ph == "night", Modifier.fillMaxSize()) }
        if (app.everley.lifaos.ui.art.Dress.on(ctx)) app.everley.lifaos.ui.art.Garland(Modifier.fillMaxWidth().height(48.dp).align(Alignment.TopCenter), night = ph == "night")
        val chipBg = p.surface.copy(alpha = 0.88f)
        SkyChip(scope.open, Modifier.align(Alignment.TopStart).padding(top = 8.dp, start = 10.dp))
        // 天氣（點了選今天的電量）
        Row(
            Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 10.dp).clip(RoundedCornerShape(50)).background(chipBg)
                .clickable(role = Role.Button) { pick = true }.padding(horizontal = 10.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val (ic, label) = when (energy) { EnergyMode.LOW -> "rain" to "低電量休養雨天"; EnergyMode.SURGE -> "storm" to "高能閃電風暴"; else -> "sun" to "穩穩的晴天" }
            LifaIcon(ic, null, size = 14.dp, tint = p.ink)
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = p.ink)
        }
        if (unread > 0) Box(Modifier.align(Alignment.TopEnd).padding(top = 44.dp, end = 10.dp)) {
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(p.surface.copy(alpha = 0.9f)).clickable(role = Role.Button) { scope.open(if ((scope.vm.badges.value["mailbox"] ?: 0) > 0) "mailbox" else "tea/ours/mail") },
                contentAlignment = Alignment.Center,
            ) { LifaIcon("mail", null, size = 18.dp, tint = p.ink) }
            CountBadge(unread, Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-4).dp))
        }
        val buffs = buildList {
            if (social <= 25) add("shield" to hexColor("#5FBF8F"))
            if (comeback > 0) add("cup" to hexColor("#FF93B0"))
        }
        if (buffs.isNotEmpty()) Row(Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            buffs.forEach { (ic, c) -> Box(Modifier.size(22.dp).clip(CircleShape).background(c), contentAlignment = Alignment.Center) { LifaIcon(ic, null, size = 13.dp, tint = Color.White) } }
        }
        // 名牌
        Row(
            Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 8.dp).clip(RoundedCornerShape(50)).wrongOnLong("首頁").background(chipBg).padding(horizontal = 10.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(name, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = p.ink)
            if (title.isNotBlank()) { Spacer(Modifier.width(6.dp)); Text(title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        // 奇遇氣球／信鴿
        if (fateKind != null) {
            val t = app.everley.lifaos.ui.components.rememberLoop(-1f, 1f, 2500)
            Box(
                Modifier.align(Alignment.TopStart).padding(start = 132.dp, top = 6.dp).graphicsLayer { translationY = t.value * 4.dp.toPx(); rotationZ = t.value * 4f }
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

/** 低電量的雨天會下很小聲的雨；要不要真的出聲，由 Soundscape 一起決定（在聽歌、錄音、關掉音效的時候都不會）。 */
@Composable
private fun RainSound(on: Boolean) = androidx.compose.runtime.LaunchedEffect(on) { app.everley.lifaos.audio.Soundscape.weather(on) }

/** 點天氣選今天的電量：天空、推薦的任務和 App 的樣子都跟著換。 */
@Composable
private fun EnergyPick(now: EnergyMode, onPick: (EnergyMode) -> Unit, onClose: () -> Unit) {
    val p = LifaTheme.colors
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(p.paper).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("今天的電量", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(start = 6.dp, top = 2.dp))
            EnergyMode.entries.forEach { m ->
                val on = m == now
                val c = when (m) { EnergyMode.LOW -> p.ice; EnergyMode.STEADY -> p.star; EnergyMode.SURGE -> p.indigo }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(if (on) p.mix(c, 0.42f) else p.surface)
                        .then(if (on) Modifier.border(3.dp, p.sel2, RoundedCornerShape(26.dp)) else Modifier)
                        .clickable(role = Role.RadioButton) { onPick(m) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(p.mix(c, 0.35f)), contentAlignment = Alignment.Center) { LifaIcon(when (m) { EnergyMode.LOW -> "rain"; EnergyMode.STEADY -> "sun"; EnergyMode.SURGE -> "storm" }, null, size = 28.dp, tint = p.ink) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.label, style = MaterialTheme.typography.titleMedium, color = p.ink)
                        Text(energyTip(m), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2)
                    }
                }
            }
        }
    }
}

@Composable
private fun RainFx(modifier: Modifier) {
    val time = app.everley.lifaos.ui.components.rememberLoop(0f, 1f, 900, reverse = false, linear = true)
    Canvas(modifier) {
        val t = time.value
        for (i in 0 until 14) {
            val x = size.width * (0.04f + i * 0.07f)
            val y = ((t + i * 0.13f) % 1f) * (size.height + 20.dp.toPx()) - 20.dp.toPx()
            drawLine(Color.White.copy(alpha = 0.7f), Offset(x, y), Offset(x - 3.dp.toPx(), y + 12.dp.toPx()), strokeWidth = 2.dp.toPx())
        }
    }
}

/** 跟著季節飄的東西：冬天的雪、春天的花瓣、夏夜的螢火蟲、秋天的葉子。 */
@Composable
private fun SeasonFx(season: String, night: Boolean, modifier: Modifier) {
    if (season == "summer" && !night) return
    val time = app.everley.lifaos.ui.components.rememberLoop(0f, 1f, 14_000, reverse = false, linear = true)
    val color = when (season) { "winter" -> Color.White; "spring" -> Color(0xFFFBC6D4); "autumn" -> Color(0xFFF0A868); else -> Color(0xFFFFF29A) }
    Canvas(modifier) {
        val t = time.value
        for (i in 0 until 16) {
            val seed = (i * 0.618f) % 1f
            val sway = kotlin.math.sin((t * 4 + seed * 6) * Math.PI * 2 / 2).toFloat()
            if (season == "summer") {
                val a = (kotlin.math.sin((t * 5 + seed * 7) * Math.PI * 2).toFloat() * 0.5f + 0.5f)
                if (i < 9) drawCircle(color.copy(alpha = a * 0.9f), 2.2.dp.toPx(), Offset(size.width * ((seed + sway * 0.02f + 1f) % 1f), size.height * (0.45f + (i * 0.37f % 1f) * 0.5f)))
                continue
            }
            val speed = 1 + i % 3
            val y = ((t * speed + seed) % 1f) * (size.height + 16.dp.toPx()) - 8.dp.toPx()
            val x = size.width * ((i * 0.377f) % 1f) + sway * 10.dp.toPx()
            if (season == "winter") drawCircle(color.copy(alpha = 0.85f), (1.4f + i % 3 * 0.7f).dp.toPx(), Offset(x, y))
            else rotate((t * 360f * speed + i * 40f) % 360f, Offset(x, y)) { drawOval(color.copy(alpha = 0.9f), Offset(x - 3.5.dp.toPx(), y - 2.dp.toPx()), androidx.compose.ui.geometry.Size(7.dp.toPx(), 4.dp.toPx())) }
        }
    }
}

private fun hexOf(c: Color) = "#%02X%02X%02X".format(java.util.Locale.US, (c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt())

/** 月亮亮著的那一塊：外圈半圓，加上明暗交界的半個橢圓。f 是月相，0 是新月、0.5 是滿月；滿月之前右邊亮，之後左邊亮。 */
internal fun moonPath(f: Float, r: Float = 15f): String {
    val c = kotlin.math.cos(2 * Math.PI * f).toFloat()
    val rx = "%.2f".format(java.util.Locale.US, (r * kotlin.math.abs(c)).coerceAtLeast(0.3f))
    val waxing = f < 0.5f
    val limb = if (waxing) 1 else 0
    val back = if (waxing == (c > 0)) 0 else 1
    return "M0 ${-r}A$r $r 0 0 $limb 0 ${r}A$rx $r 0 0 $back 0 ${-r}Z"
}

/** 太陽、月亮和星星（358×122）。月亮照今天真正的月相畫。 */
private fun heroSky(hr: Float, light: HeroArt.Light): String {
    val day = hr >= 6 && hr < 18
    val tt = if (day) (hr - 6) / 12 else ((if (hr >= 18) hr - 18 else hr + 6) / 12)
    val fx = "%.1f".format(java.util.Locale.US, 36 + tt * 286)
    val fy = "%.1f".format(java.util.Locale.US, minOf(82f, (104 - kotlin.math.sin(Math.PI * tt) * 76).toFloat()))
    val stars = if (light.night < 0.15f) "" else """<g opacity="%.2f">""".format(java.util.Locale.US, light.night) + listOf(40 to 24, 98 to 12, 160 to 34, 230 to 16, 300 to 30, 330 to 52, 70 to 48, 190 to 14, 268 to 46, 20 to 58, 128 to 50, 212 to 40).joinToString("") { (a, b) -> """<circle class="tw" cx="$a" cy="$b" r="1.7" fill="#FFF6C8"/>""" } + "</g>"
    val orb = if (day) """<g transform="translate($fx $fy)"><circle r="29" fill="#FFF0B5" opacity=".5"/><circle class="sunb" r="17" fill="${hexOf(androidx.compose.ui.graphics.lerp(Color(0xFFFFD65E), Color(0xFFFF9E57), (kotlin.math.abs(hr - 12f) / 6f).let { it * it * it * it }))}"/></g>"""
    else {
        val f = (TimeUtil.moonAge() / 29.530588853).toFloat()
        val lit = ((1 - kotlin.math.cos(2 * Math.PI * f)) / 2).toFloat()
        """<g transform="translate($fx $fy)"><circle r="26" fill="#FFF6C8" opacity="${"%.3f".format(java.util.Locale.US, 0.04f + 0.13f * lit)}"/><circle r="15" fill="#FFF3C0" opacity=".12"/><path d="${moonPath(f)}" fill="#FFF3C0"/></g>"""
    }
    return """<svg viewBox="0 0 358 122">$stars$orb</svg>"""
}

private fun heroMove(night: Float): String {
    val tone = hexOf(androidx.compose.ui.graphics.lerp(Color.White, Color(0xFF6A70B4), night))
    // 整朵雲是同一條路徑：半透明的時候才不會看到一顆一顆疊在一起
    fun ball(x: Int, y: Int, r: Int) = "M${x - r} ${y}a$r $r 0 1 1 ${2 * r} 0a$r $r 0 1 1 ${-2 * r} 0Z"
    val puff = "M-20.5 0H20.5a7.5 7.5 0 0 1 0 15H-20.5a7.5 7.5 0 0 1 0 -15Z" + ball(-13, 1, 11) + ball(3, -4, 14) + ball(17, 3, 9)
    fun cloud(cls: String, cx: Int, cy: Int, k: Float) =
        """<g class="$cls"><g transform="translate($cx $cy) scale($k)" fill="$tone" opacity="${"%.2f".format(java.util.Locale.US, 0.96f - 0.34f * night)}"><path d="$puff"/></g></g>"""
    fun bird(cls: String, yy: Int) = """<g class="$cls"><g transform="translate(0 $yy)"><path class="fl" d="M0 0q5 -7 10 0q5 -7 10 0" fill="none" stroke="#8A6E58" stroke-width="2.2" stroke-linecap="round"/></g></g>"""
    return """<svg viewBox="0 0 358 122">${cloud("cl1", 40, 30, 1f)}${cloud("cl2", 220, 46, .75f)}${if (night > 0.5f) "" else bird("bd1", 40) + bird("bd2", 62)}</svg>"""
}

/** 大時鐘（網頁版 .clockbox）：Fredoka 58sp，旁邊小小的 AM／PM。 */
@Composable
private fun ClockBox(dt: LocalDateTime) {
    val p = LifaTheme.colors
    val h12 = (dt.hour % 12).let { if (it == 0) 12 else it }
    val wk = listOf("一", "二", "三", "四", "五", "六", "日")[dt.dayOfWeek.value - 1]
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$h12:%02d".format(dt.minute), style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Black), color = p.ink)
            Spacer(Modifier.width(6.dp))
            Text(if (dt.hour < 12) "AM" else "PM", style = MaterialTheme.typography.titleLarge.copy(fontFamily = Fredoka, fontWeight = FontWeight.Bold), color = p.ink, modifier = Modifier.padding(bottom = 6.dp))
        }
        Text("${dt.monthValue} 月 ${dt.dayOfMonth} 日 ・ 星期$wk", style = MaterialTheme.typography.titleMedium, color = p.ink2, modifier = Modifier.padding(top = 6.dp))
    }
}

/** Lifa 的肯定語泡泡（網頁版 .aff-card）：點一下換一句，長按「接收」這一句。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AffCard(scope: AppScope, name: String, hour: Int) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val affAll = vm.rows("affirmations") { it.affirmationDao().observeAll() }; val brain by app.everley.lifaos.data.repository.Brain.now.collectAsStateWithLifecycle()
    // 照最近的心情排：低的時候先給接住的，高的時候先給安靜的
    val affs = remember(affAll, brain, TimeUtil.todayKey()) { val m = app.everley.lifaos.data.repository.moodNow(); val r = kotlin.random.Random(TimeUtil.today().toEpochDay()); affAll.map { it to app.everley.lifaos.data.content.Fit.affirm(it.text, m) * (0.6 + r.nextDouble() * 0.8) }.sortedByDescending { it.second }.map { it.first } }
    // 第一句是今天的那一格（和現實覆寫、桌面小工具是同一句），點一下才換成肯定語
    val cell = app.everley.lifaos.ui.screens.manifest.rememberTodayCell(vm)
    var turn by rememberSaveable { mutableIntStateOf(0) }
    val onCell = cell != null && turn == 0
    val idx = java.time.LocalTime.now().hour + turn
    val mine = app.everley.lifaos.data.repository.DayLine.of(vm.recs("meta"))
    val text = if (turn == 0 && mine.isNotBlank()) mine else if (onCell) app.everley.lifaos.data.repository.OverrideMath.headline(cell!!.first) else if (affs.isEmpty()) "我已經被好好地接住了。" else affs[((idx % affs.size) + affs.size) % affs.size].text
    val bob = app.everley.lifaos.ui.components.rememberLoop(0f, 1f, 500)
    Box(Modifier.fillMaxWidth().padding(top = 18.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 40.dp, topEnd = 36.dp, bottomEnd = 42.dp, bottomStart = 38.dp)).background(p.note)
                .combinedClickable(
                    onClick = { app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.POP); turn++ },
                    onLongClick = {
                        if (onCell) { app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.OPEN); scope.open("override"); return@combinedClickable }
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
                Text("${when { hour < 5 -> "夜深了"; hour < 12 -> "早安"; hour < 18 -> "午安"; else -> "晚安" }}，$name。" + (if (!onCell) "點一下換一句，長按接收" else if (cell!!.second) "今天寫進現實了" else "點一下換一句，長按去寫進現實"), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2, modifier = Modifier.padding(top = 2.dp))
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
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val fb = app.everley.lifaos.ui.components.rememberTapFeedback()
    Row(
        modifier.defaultMinSize(minHeight = 62.dp).squish(source).focusRing(source, 24.dp, 1.dp).clip(RoundedCornerShape(24.dp)).background(bg).clickable(source, null, role = Role.Button) { fb(); onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp).then(if (dim) Modifier.background(Color.Transparent) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LifaIcon(icon, null, size = 32.dp, tint = when { on -> p.leaf; ready -> p.inkOf(p.star); else -> p.ink2 }, modifier = Modifier.graphicsLayer { translationY = -bob.value * 3.dp.toPx() })
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = if (dim) p.ink2 else p.ink, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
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
    Row(Modifier.fillMaxWidth().sideScroll().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
