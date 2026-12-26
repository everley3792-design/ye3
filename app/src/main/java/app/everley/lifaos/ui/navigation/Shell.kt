package app.everley.lifaos.ui.navigation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.data.repository.Currency
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.CountBadge
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.rememberTapFeedback
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.pad.PadGrip
import app.everley.lifaos.ui.pad.PadMove
import app.everley.lifaos.ui.pad.padMode
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.ui.screens.common.rows
import kotlin.math.cos
import kotlin.math.sin

/** 按下會縮一下的通用小工具。 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun Modifier.pressable(onClick: () -> Unit, cue: Cue = Cue.TAP, role: Role = Role.Button, onLong: (() -> Unit)? = null): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val sc = animateFloatAsState(if (pressed && LifaTheme.motion.enabled) 0.90f else 1f, if (pressed) spring(dampingRatio = 0.9f, stiffness = 1800f) else spring(dampingRatio = 0.4f, stiffness = 520f), label = "p")
    val fb = rememberTapFeedback(cue)
    val g = this.graphicsLayer { scaleX = sc.value; scaleY = sc.value }
    return if (onLong != null) g.combinedClickable(interactionSource = source, indication = null, role = role, onLongClick = onLong) { fb(); onClick() } else g.clickable(interactionSource = source, indication = null, role = role) { fb(); onClick() }
}

val ENERGY_ICON = mapOf(EnergyMode.LOW to "battery", EnergyMode.STEADY to "leaf", EnergyMode.SURGE to "bolt")

/**
 * 頂欄（網頁版 .topbar）：左邊是「我」的膠囊（頭像、名字、今日形象、能量檔位，點了開護照），
 * 右邊是鈴錢、扭蛋券、音效開關、逃離現實。每個畫面都在。
 */
@Composable
fun LifaTopBar(vm: LifaViewModel, onMe: () -> Unit, onEscape: () -> Unit, modifier: Modifier = Modifier, onMeLong: () -> Unit = onMe, onSound: () -> Unit = {}) {
    val p = LifaTheme.colors
    val player by vm.face.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val images = vm.rows("genderImages") { it.genderImageDao().observeAll() }
    val gi = images.firstOrNull { it.id == player.genderImageId } ?: images.firstOrNull()
    Row(modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).defaultMinSize(minHeight = 44.dp).clip(RoundedCornerShape(50)).background(p.surface)
                .pressable(onMe, onLong = onMeLong).padding(start = 3.dp, end = 10.dp, top = 3.dp, bottom = 3.dp)
                .semantics { contentDescription = "我的護照，長按換頭像" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            app.everley.lifaos.ui.components.MeAvatar(player, 40.dp)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(player.nickname, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 2.dp)) {
                    if (gi != null) MiniTag(gi.name, hexColor(gi.colorHex, p.sakura))
                    MiniTag(prefs.energy.short, when (prefs.energy) { EnergyMode.LOW -> p.ice; EnergyMode.STEADY -> p.leaf; EnergyMode.SURGE -> p.indigo }, ENERGY_ICON[prefs.energy])
                }
            }
        }
        Spacer(Modifier.width(5.dp))
        CurrencyPill("bells", player.bells, p.orange, p.inkOf(p.wood), Currency.bells)
        Spacer(Modifier.width(5.dp))
        CurrencyPill("ticket", player.tickets, p.indigo, p.inkOf(p.indigo), Currency.tickets)
        Spacer(Modifier.width(5.dp))
        SoundRound(vm, prefs.sound, onSound)
        Spacer(Modifier.width(5.dp))
        SmallRound("umbrella", "逃離現實 3 分鐘", p.mix(p.ice, 0.22f), p.inkOf(p.ice), onClick = onEscape)
    }
}

@Composable
private fun MiniTag(text: String, color: Color, icon: String? = null) {
    val p = LifaTheme.colors
    val conf = androidx.compose.ui.platform.LocalConfiguration.current
    // 字放不下就只留圖示，不會剩下半個詞
    var cut by androidx.compose.runtime.remember(text, conf.screenWidthDp, conf.fontScale) { androidx.compose.runtime.mutableStateOf(false) }
    Row(Modifier.clip(RoundedCornerShape(50)).background(p.mix(color, 0.30f)).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) LifaIcon(icon, if (cut) text else null, size = if (cut) 13.dp else 10.dp, tint = p.inkOf(color))
        if (!cut) Text(
            text, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), color = p.inkOf(color), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = if (icon != null) 3.dp else 0.dp), onTextLayout = { if (icon != null && it.hasVisualOverflow) cut = true },
        )
    }
}

@Composable
private fun CurrencyPill(icon: String, value: Int, iconColor: Color, textColor: Color, label: String) {
    val p = LifaTheme.colors
    val pop = remember { androidx.compose.animation.core.Animatable(1f) }
    var last by remember { mutableIntStateOf(value) }
    val motion = LifaTheme.motion.enabled
    LaunchedEffect(value) {
        if (value != last) { last = value; if (motion) { pop.snapTo(1.22f); pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f)) } }
    }
    Row(
        Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }.clip(RoundedCornerShape(50)).background(p.surface)
            .padding(start = 6.dp, end = 8.dp, top = 5.dp, bottom = 5.dp).semantics { contentDescription = "$label $value" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LifaIcon(icon, null, size = 18.dp, tint = iconColor)
        Spacer(Modifier.width(3.dp))
        val shown by androidx.compose.animation.core.animateIntAsState(value, tween(if (motion) 650 else 0), label = "roll")
        Text("%,d".format(shown), style = MaterialTheme.typography.labelLarge.copy(fontFamily = Fredoka), color = textColor)
    }
}

/** 右上角的喇叭：點一下全部安靜，再點一下回來；按住打開聲音設定。 */
@Composable
private fun SoundRound(vm: LifaViewModel, on: Boolean, onMore: () -> Unit) {
    val p = LifaTheme.colors
    SmallRound(if (on) "sound" else "mute", if (on) "關掉聲音，按住打開聲音設定" else "打開聲音，按住打開聲音設定", p.surface, p.ink, onLong = onMore) {
        // 打開的那一下先放一聲，馬上知道有沒有聲音
        if (!on) { SoundFx.enabled = true; SoundFx.play(Cue.GLOW) }
        vm.exec { vm.prefsStore.setSound(!on) }
    }
}

@Composable
private fun SmallRound(icon: String, label: String, bg: Color, tint: Color, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(CircleShape).background(bg).pressable(onClick, onLong = onLong).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { LifaIcon(icon, null, size = 22.dp, tint = tint) }
}

/**
 * 底部按鍵指引（網頁版 .guide）：像掌機一樣的「B 返回／Y 工具輪／首頁」。
 * 在首頁時左邊是淡淡的「A 開啟」提示，右邊是「X 避難」。
 */
@Composable
fun GuideBar(inApp: Boolean, onBack: () -> Unit, onRing: () -> Unit, onHome: () -> Unit, onEscape: () -> Unit, homeBadge: Int = 0, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (inApp) GuideKey("B", "返回", onBack, cue = Cue.BACK) else GuideKey("A", "開啟", null)
        Spacer(Modifier.weight(1f))
        GuideKey("Y", "工具輪", onRing, cue = Cue.TURN)
        Spacer(Modifier.width(6.dp))
        if (inApp) GuideKey("", "首頁", onHome, icon = "home", badge = homeBadge) else GuideKey("X", "避難", onEscape)
    }
}

@Composable
private fun GuideKey(key: String, label: String, onClick: (() -> Unit)?, icon: String? = null, badge: Int = 0, cue: Cue = Cue.TAP) {
    val p = LifaTheme.colors
    val hint = onClick == null
    Row(
        Modifier.defaultMinSize(minHeight = 46.dp).clip(RoundedCornerShape(50)).background(if (hint) Color.Transparent else p.surface)
            .then(if (onClick != null) Modifier.pressable(onClick, cue) else Modifier)
            .padding(start = 6.dp, end = if (LocalWide.current) 9.dp else 14.dp)
            .graphicsLayer { alpha = if (hint) 0.85f else 1f },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(p.ink), contentAlignment = Alignment.Center) {
            if (icon != null) LifaIcon(icon, null, size = 16.dp, tint = p.surface)
            else Text(key, color = p.surface, style = MaterialTheme.typography.labelLarge.copy(fontFamily = Fredoka, fontWeight = FontWeight.Bold))
        }
        Spacer(Modifier.width(7.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = p.ink)
        if (badge > 0) { Spacer(Modifier.width(4.dp)); CountBadge(badge) }
    }
}

/** 橫放（或平板）時左右分欄：左邊是固定的一欄，右邊是目前的 App。 */
val LocalWide = androidx.compose.runtime.staticCompositionLocalOf { false }

/** 長按區域圖示：直接列出裡面的 App。 */
fun hubMenu(ctx: android.content.Context, hubId: String, open: (String) -> Unit): List<app.everley.lifaos.ui.components.QuickItem> =
    NavMemory.ordered(ctx, hubId).map { a -> app.everley.lifaos.ui.components.QuickItem(a.name, a.icon, hexColor(a.colorHex)) { open(a.id) } }

/**
 * 橫放時左邊那一欄，像掌機的主選單：名片、錢、時鐘、八個區域，最下面是按鍵指引。
 * 右邊換 App 的時候這一欄不動。
 */
@Composable
fun SideDock(
    vm: LifaViewModel, currentHub: String?, inApp: Boolean, homeBadge: Int, badges: Map<String, Int>,
    onHub: (String) -> Unit, open: (String) -> Unit, onBack: () -> Unit, onRing: () -> Unit, onHome: () -> Unit,
) {
    val p = LifaTheme.colors
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val player by vm.face.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val dt = app.everley.lifaos.ui.screens.common.rememberMinute()
    Column(Modifier.width(262.dp).padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(p.surface).pressable({ open("passport") }, onLong = { open("passport/avatar") })
                .padding(start = 3.dp, end = 12.dp, top = 3.dp, bottom = 3.dp).semantics { contentDescription = "我的護照，長按換頭像" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            app.everley.lifaos.ui.components.MeAvatar(player, 38.dp)
            Spacer(Modifier.width(8.dp))
            Text(player.nickname, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text("%d:%02d".format(dt.hour, dt.minute), style = MaterialTheme.typography.titleLarge.copy(fontFamily = Fredoka, fontWeight = FontWeight.Bold), color = p.ink)
        }
        Row(Modifier.fillMaxWidth().padding(top = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            CurrencyPill("bells", player.bells, p.orange, p.inkOf(p.wood), Currency.bells)
            CurrencyPill("ticket", player.tickets, p.indigo, p.inkOf(p.indigo), Currency.tickets)
            Spacer(Modifier.weight(1f))
            SoundRound(vm, prefs.sound) { open("settings/sound") }
            SmallRound("umbrella", "逃離現實 3 分鐘", p.mix(p.ice, 0.22f), p.inkOf(p.ice)) { open("escape") }
        }
        Column(Modifier.weight(1f).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(top = 6.dp), verticalArrangement = Arrangement.Center) {
            AppRegistry.availableHubs.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEachIndexed { i, h ->
                        val n = AppRegistry.hubApps(h.id).sumOf { badges[it.id] ?: 0 }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                            if (h.id == currentHub) Box(Modifier.padding(top = 1.dp).size(58.dp).border(3.5.dp, p.sel2, RoundedCornerShape(21.dp)))
                            app.everley.lifaos.ui.components.AppTile(h.name, h.icon, hexColor(h.colorHex), { onHub(h.id) }, badge = n, tileSize = 48.dp, description = "${h.name}：${h.desc}", phase = i, art = h.id, menu = hubMenu(ctx, h.id, open))
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            if (inApp) GuideKey("B", "返回", onBack, cue = Cue.BACK)
            GuideKey("Y", "工具", onRing, cue = Cue.TURN)
            if (inApp) GuideKey("", "首頁", onHome, icon = "home", badge = homeBadge) else GuideKey("X", "避難", { open("escape") })
        }
    }
}

data class RingItem(val label: String, val icon: String, val bg: Color, val fg: Color, val action: () -> Unit)

/**
 * 工具輪（網頁版 .tring）：八顆圓形捷徑圍成一圈，中間顯示目前選到的名字；點外面或中間關閉。
 */
@Composable
fun ToolRing(items: List<RingItem>, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val motion = LifaTheme.motion
    var sel by remember { mutableIntStateOf(0) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true; SoundFx.play(Cue.RING) }
    androidx.activity.compose.BackHandler { onClose() }
    val byPad = padMode()
    PadGrip { m ->
        when (m) {
            PadMove.NEXT -> { sel = (sel + 1) % items.size.coerceAtLeast(1); SoundFx.play(Cue.TURN) }
            PadMove.PREV -> { sel = (sel - 1 + items.size) % items.size.coerceAtLeast(1); SoundFx.play(Cue.TURN) }
            PadMove.OK -> { onClose(); items.getOrNull(sel)?.action?.invoke() }
            PadMove.BACK -> { SoundFx.play(Cue.BACK); onClose() }
        }
    }
    val open by animateFloatAsState(if (shown || !motion.enabled) 1f else 0f, if (motion.enabled) spring(dampingRatio = 0.55f, stiffness = 380f) else tween(0), label = "ring")
    Box(
        Modifier.fillMaxSize().background(p.scrim.copy(alpha = 0.25f * open))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        val ring: Dp = 318.dp
        Box(
            Modifier.size(ring).graphicsLayer { scaleX = open; scaleY = open; alpha = open.coerceIn(0f, 1f) }.clip(CircleShape).background(p.surface.copy(alpha = 0.9f)),
            contentAlignment = Alignment.Center,
        ) {
            items.forEachIndexed { i, it ->
                val a = -Math.PI / 2 + i * 2 * Math.PI / items.size
                val on = i == sel
                val sc by animateFloatAsState(if (on) 1.2f else 1f, spring(dampingRatio = 0.45f, stiffness = 600f), label = "ri")
                Box(
                    Modifier.offset(x = (114 * cos(a)).dp, y = (114 * sin(a)).dp).size(58.dp).scale(sc)
                        .then(if (on) Modifier.border(4.dp, p.sel, CircleShape) else Modifier)
                        .clip(CircleShape).background(it.bg)
                        .clickable { if (sel != i) { sel = i; SoundFx.play(Cue.TURN) } else { onClose(); it.action() } }
                        .semantics { contentDescription = it.label },
                    contentAlignment = Alignment.Center,
                ) { LifaIcon(it.icon, null, size = 26.dp, tint = it.fg) }
            }
            Column(
                Modifier.size(118.dp).clip(CircleShape).background(p.surface).clickable { onClose(); items.getOrNull(sel)?.action?.invoke() },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Text(items.getOrNull(sel)?.label.orEmpty(), style = MaterialTheme.typography.titleMedium, color = p.ink, textAlign = TextAlign.Center)
                Text(if (byPad) "按 A 打開" else "再點一次就打開", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium), color = p.ink3, textAlign = TextAlign.Center)
            }
        }
    }
}
