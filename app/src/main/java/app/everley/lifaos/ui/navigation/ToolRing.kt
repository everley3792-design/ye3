// File: app/src/main/java/app/everley/lifaos/ui/navigation/ToolRing.kt
package app.everley.lifaos.ui.navigation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.pad.PadGrip
import app.everley.lifaos.ui.pad.PadMove
import app.everley.lifaos.ui.pad.padMode
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import kotlin.math.cos
import kotlin.math.sin

/** 工具輪的一格。id 是存起來的名字：app: 開頭的就是打開那個 App。 */
class RingItem(val id: String, val label: String, val icon: String, val bg: Color, val fg: Color, val action: () -> Unit)

/** 工具輪放哪十格，自己換過就記著。 */
object RingBook {
    val FIRST = listOf("say", "starter", "inbox", "app:override", "escape", "app:guild", "app:gacha", "affirm", "app:sanctuary", "app:tea")
    fun pick(all: List<RingItem>, ids: List<String>): List<RingItem> { val by = all.associateBy { it.id }; return (ids.mapNotNull { by[it] } + FIRST.filter { it !in ids }.mapNotNull { by[it] }).distinctBy { it.id }.take(10) }
}

/** 按住 Y 不放、滑到那一格再放手：手指現在在哪裡、什麼時候放開。 */
object RingSlide {
    var at by mutableStateOf<Offset?>(null)
    var let by mutableIntStateOf(0)
}

/** 掛在 Y 那顆鍵上：點一下照舊；按住就打開工具輪，手指不用離開螢幕。 */
fun Modifier.ringSlide(onOpen: () -> Unit): Modifier = composed {
    val go by rememberUpdatedState(onOpen)
    val ctx = LocalContext.current
    val box = remember { arrayOfNulls<LayoutCoordinates>(1) }
    this.onPlaced { box[0] = it }.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val held = try {
                withTimeout(230) { while (true) { val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break; if (!c.pressed || (c.position - down.position).getDistance() > viewConfiguration.touchSlop * 2) break }; false }
            } catch (_: PointerEventTimeoutCancellationException) { true }
            if (!held) return@awaitEachGesture
            Haptics.tap(ctx); RingSlide.at = null; go()
            var moved = false
            while (true) {
                val e = awaitPointerEvent()
                val c = e.changes.firstOrNull { it.id == down.id }
                e.changes.forEach { it.consume() }
                if (c == null || !c.pressed) break
                if ((c.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                if (moved) box[0]?.takeIf { it.isAttached }?.let { RingSlide.at = it.localToRoot(c.position) }
            }
            if (moved) RingSlide.let++
        }
    }
}

/**
 * 工具輪：十格圍成一圈，點一下就開。按住 Y 滑過去放手也可以；手把用左右鍵選、A 打開。
 */
@Composable
fun ToolRing(items: List<RingItem>, onClose: () -> Unit, onEdit: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val motion = LifaTheme.motion
    val byPad = padMode()
    var sel by remember { mutableIntStateOf(if (byPad) 0 else -1) }
    var shown by remember { mutableStateOf(false) }
    var mid by remember { mutableStateOf(Offset.Zero) }
    val d = LocalDensity.current
    LaunchedEffect(Unit) { shown = true; SoundFx.play(Cue.RING) }
    androidx.activity.compose.BackHandler { onClose() }
    fun run(i: Int) { val it = items.getOrNull(i) ?: return; onClose(); it.action() }
    fun spot(i: Int): Offset { val a = -Math.PI / 2 + i * 2 * Math.PI / items.size; return Offset((R * cos(a)).toFloat(), (R * sin(a)).toFloat()) }

    // 手指滑到哪一格，那一格就跳起來；在格子上放手就是打開，在別的地方放手就留著讓你慢慢選
    val finger = RingSlide.at
    LaunchedEffect(finger, mid) {
        val f = finger ?: return@LaunchedEffect
        val hit = with(d) { items.indices.minByOrNull { i -> val s = spot(i); (Offset(mid.x + s.x.dp.toPx(), mid.y + s.y.dp.toPx()) - f).getDistance() }?.takeIf { i -> val s = spot(i); (Offset(mid.x + s.x.dp.toPx(), mid.y + s.y.dp.toPx()) - f).getDistance() < 44.dp.toPx() } ?: -1 }
        if (hit != sel) { sel = hit; if (hit >= 0) { SoundFx.play(Cue.TURN); Haptics.tick(ctx) } }
    }
    val first = remember { RingSlide.let }
    LaunchedEffect(RingSlide.let) { if (RingSlide.let != first) { RingSlide.at = null; if (sel >= 0) run(sel) } }

    PadGrip { m ->
        val n = items.size.coerceAtLeast(1)
        when (m) {
            PadMove.NEXT -> { sel = (sel + 1) % n; SoundFx.play(Cue.TURN) }
            PadMove.PREV -> { sel = (sel.coerceAtLeast(0) - 1 + n) % n; SoundFx.play(Cue.TURN) }
            PadMove.OK -> run(sel.coerceAtLeast(0))
            PadMove.BACK -> { SoundFx.play(Cue.BACK); onClose() }
        }
    }
    val open by animateFloatAsState(if (shown || !motion.enabled) 1f else 0f, if (motion.enabled) spring(dampingRatio = 0.55f, stiffness = 380f) else tween(0), label = "ring")
    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = open.coerceIn(0f, 1f) }.background(p.scrim.copy(alpha = 0.30f)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(330.dp).onGloballyPositioned { mid = it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f) }.graphicsLayer { scaleX = open; scaleY = open }.clip(CircleShape).background(p.surface.copy(alpha = 0.92f)),
            contentAlignment = Alignment.Center,
        ) {
            items.forEachIndexed { i, it ->
                val s = spot(i)
                val on = i == sel
                val sc by animateFloatAsState(if (on) 1.22f else 1f, spring(dampingRatio = 0.45f, stiffness = 600f), label = "ri")
                Box(
                    Modifier.offset(s.x.dp, s.y.dp).size(60.dp).scale(sc).then(if (on) Modifier.border(4.dp, p.sel, CircleShape) else Modifier).clip(CircleShape).background(it.bg)
                        .clickable(role = Role.Button) { sel = i; run(i) }.semantics { contentDescription = it.label },
                    contentAlignment = Alignment.Center,
                ) { LifaIcon(it.icon, null, size = 28.dp, tint = it.fg) }
            }
            Column(Modifier.size(122.dp).clip(CircleShape).background(p.surface).clickable(role = Role.Button) { if (sel >= 0) run(sel) else { onClose(); onEdit() } }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(items.getOrNull(sel)?.label ?: "想去哪裡", style = MaterialTheme.typography.titleMedium, color = p.ink, textAlign = TextAlign.Center)
                Text(if (byPad) "按 A 打開" else if (sel >= 0) "放開就去" else "點這裡換十格", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium, fontSize = 11.sp), color = p.ink3, textAlign = TextAlign.Center)
            }
        }
    }
}

private const val R = 117.0

/** 換工具輪的十格：先點上面一格，再點下面要放的。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RingEditor(all: List<RingItem>, now: List<RingItem>, onSave: (List<String>) -> Unit, onClose: () -> Unit) {
    val p = LifaTheme.colors
    var ids by remember { mutableStateOf(now.map { it.id }) }
    var at by remember { mutableIntStateOf(0) }
    val by = remember(all) { all.associateBy { it.id } }
    TeaSheet({ onSave(ids); onClose() }) {
        Text("工具輪放什麼", style = MaterialTheme.typography.headlineSmall, color = p.ink)
        Text("先點上面一格，再點下面要放進去的。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(p.surface).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ids.chunked(5).forEachIndexed { r, row -> Row(Modifier.fillMaxWidth()) { row.forEachIndexed { c, id -> by[id]?.let { Dot(it, r * 5 + c == at, Modifier.weight(1f)) { at = r * 5 + c; SoundFx.play(Cue.PICK) } } } } }
        }
        FlowRow(Modifier.padding(top = 14.dp).heightIn(max = 330.dp).verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            all.forEach { a ->
                Dot(a, false, Modifier.width(66.dp).graphicsLayer { alpha = if (a.id in ids) 0.35f else 1f }) {
                    // 已經在輪子上的就跟現在這一格對調
                    val had = ids.indexOf(a.id)
                    ids = ids.toMutableList().also { l -> if (had >= 0) l[had] = l[at]; l[at] = a.id }
                    SoundFx.play(Cue.DROP); if (had < 0 && at < ids.lastIndex) at++
                }
            }
        }
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("回到原本的", { ids = RingBook.FIRST; at = 0 }, kind = ButtonKind.GHOST, icon = "refresh")
            NookButton("就這樣", { onSave(ids); onClose() }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check")
        }
    }
}

@Composable
private fun Dot(it: RingItem, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LifaTheme.colors
    Column(modifier.clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(52.dp).then(if (on) Modifier.border(4.dp, p.sel2, CircleShape) else Modifier).padding(if (on) 5.dp else 2.dp).clip(CircleShape).background(it.bg), contentAlignment = Alignment.Center) { LifaIcon(it.icon, null, size = 24.dp, tint = it.fg) }
        Text(it.label, style = MaterialTheme.typography.labelSmall, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
    }
}
