// File: app/src/main/java/app/everley/lifaos/ui/screens/spirit/TarotStage.kt
package app.everley.lifaos.ui.screens.spirit

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.TarotReadingEntity
import app.everley.lifaos.data.repository.TarotDraw
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.BarsTone
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

/** 牌背：斜紋和一顆星。 */
@Composable
fun TarotBack(w: Dp, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    Box(modifier.size(w, w * 1.5f).clip(RoundedCornerShape(w * 0.11f)).background(p.mix(p.indigo, 0.45f)).border(w * 0.03f, Color(0xFFFFF6DC), RoundedCornerShape(w * 0.11f)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(w * 0.07f)) {
            val step = size.width / 7
            var x = -size.height
            while (x < size.width) { drawLine(Color(0x66FFFFFF), Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = step * 0.3f); x += step }
        }
        Box(Modifier.size(w * 0.4f).clip(CircleShape).background(p.star), contentAlignment = Alignment.Center) { LifaIcon("star", null, size = w * 0.22f, tint = p.indigo) }
    }
}

@Composable
private fun TarotFace(d: TarotDraw, w: Dp, modifier: Modifier = Modifier) {
    Column(modifier.size(w, w * 1.5f).clip(RoundedCornerShape(w * 0.11f)).background(Color(0xFFFFFBEC)).border(w * 0.03f, Color(0xFFD9B878), RoundedCornerShape(w * 0.11f)).padding(w * 0.08f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(if (d.reading.reversed) "逆位" else "正位", style = MaterialTheme.typography.labelMedium, color = Color(0xFF9A8468))
        LifaIcon(d.card.art.ifBlank { "cards" }, null, Modifier.padding(vertical = w * 0.09f).graphicsLayer { rotationZ = if (d.reading.reversed) 180f else 0f }, size = w * 0.44f)
        Text(d.card.name, style = MaterialTheme.typography.titleLarge, color = Color(0xFF4A3A2C), textAlign = TextAlign.Center, maxLines = 2)
        Text(d.card.nameEn, style = MaterialTheme.typography.labelMedium, color = Color(0xFF9A8468), textAlign = TextAlign.Center, maxLines = 1)
    }
}

/**
 * 抽牌：洗牌 → 切牌 → 自己從扇形裡挑 → 一張一張翻開。
 * [onDraw] 在挑完最後一張時叫一次；抽到的牌從 [got] 進來。看牌的時候可以直接寫下想到的事。
 */
@Composable
fun TarotStage(vm: LifaViewModel, spots: List<String>, got: List<TarotDraw>, history: List<TarotReadingEntity>, onDraw: () -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val moving = LifaTheme.motion.enabled
    var step by remember { mutableIntStateOf(0) }
    Dialog({ SoundFx.play(Cue.SHEET_DOWN); onClose() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarsTone(true)
        app.everley.lifaos.ui.components.HoldPopups()
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF3A3566), Color(0xFF574C86), Color(0xFF6E5C8E)))).statusBarsPadding().navigationBarsPadding()) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconCircleButton("x", "收起來", { SoundFx.play(Cue.SHEET_DOWN); onClose() }, size = 48.dp)
                    Text(listOf("洗牌", "切牌", if (spots.size > 1) "挑 ${spots.size} 張" else "挑一張", "翻牌")[step], style = MaterialTheme.typography.headlineSmall, color = Color(0xFFFFF6DC), textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(48.dp))
                }
                when (step) {
                    0 -> Shuffle(moving) { step = 1 }
                    1 -> Cut { SoundFx.play(Cue.CUT); Haptics.stamp(ctx); step = 2 }
                    2 -> Fan(spots) { onDraw(); step = 3 }
                    else -> if (got.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { TarotBack(150.dp) } else Reveal(vm, spots, got, history, moving, onClose)
                }
            }
        }
    }
}

@Composable
private fun Shuffle(moving: Boolean, onNext: () -> Unit) {
    val ctx = LocalContext.current
    val n = 13
    val at = remember { mutableStateListOf(*Array(n) { Offset.Zero }) }
    var times by remember { mutableIntStateOf(0) }
    var way by remember { mutableFloatStateOf(0f) }
    var last by remember { mutableStateOf(0L) }
    fun mix() {
        val now = System.currentTimeMillis()
        if (now - last < 300) return
        last = now; times++
        SoundFx.play(Cue.SHUFFLE, rate = 0.95f + Random.nextFloat() * 0.12f, gain = 0.8f); Haptics.tick(ctx)
        for (i in 0 until n) at[i] = Offset(Random.nextInt(-86, 87).toFloat(), Random.nextInt(-56, 57).toFloat())
    }
    // 手停下來，牌自己疊回去
    LaunchedEffect(times) { if (times > 0) { delay(520); for (i in 0 until n) at[i] = Offset.Zero } }
    Column(Modifier.fillMaxSize().pointerInput(Unit) { detectDragGestures { c, d -> c.consume(); way += abs(d.x) + abs(d.y); if (way > 150f) { way = 0f; mix() } } }, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("手指在牌上抹來抹去", style = MaterialTheme.typography.bodyLarge, color = Color(0xCCFFF6DC))
        Box(Modifier.weight(1f).fillMaxWidth().clickable(null, null, onClickLabel = "洗牌") { mix() }.semantics { contentDescription = "牌堆，點一下洗一次" }, contentAlignment = Alignment.Center) {
            for (i in 0 until n) {
                val x by animateFloatAsState(at[i].x, spring(dampingRatio = 0.7f, stiffness = 260f), label = "x")
                val y by animateFloatAsState(at[i].y, spring(dampingRatio = 0.7f, stiffness = 260f), label = "y")
                TarotBack(150.dp, Modifier.graphicsLayer { translationX = if (moving) x.dp.toPx() else 0f; translationY = (if (moving) y.dp.toPx() else 0f) - i * 1.2.dp.toPx(); rotationZ = if (moving) x * 0.2f else 0f }.shadow(3.dp, RoundedCornerShape(16.dp)))
            }
        }
        NookButton(if (times == 0) "先洗一下" else "好了，切牌", { if (times == 0) mix() else { SoundFx.play(Cue.TURN); onNext() } }, Modifier.fillMaxWidth().padding(20.dp), kind = ButtonKind.STAR, icon = "cards", big = true)
    }
}

@Composable
private fun Cut(onPick: () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("分成三疊，選一疊放最上面", style = MaterialTheme.typography.bodyLarge, color = Color(0xCCFFF6DC))
        Row(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            repeat(3) { k ->
                Box(Modifier.clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClickLabel = "選這一疊", onClick = onPick).semantics { contentDescription = "第 ${k + 1} 疊" }.padding(6.dp)) {
                    repeat(4) { i -> TarotBack(96.dp, Modifier.graphicsLayer { translationY = -i * 3.dp.toPx(); rotationZ = (k - 1) * 3f }.shadow(3.dp, RoundedCornerShape(11.dp))) }
                }
            }
        }
        Spacer(Modifier.height(90.dp))
    }
}

/** 扇形攤開，自己挑。挑過的再點一下可以放回去。 */
@Composable
private fun Fan(spots: List<String>, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val picked = remember { mutableStateListOf<Int>() }
    val full = picked.size >= spots.size
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(if (full) "挑好了" else spots.getOrNull(picked.size)?.ifBlank { null } ?: "想著那件事，挑一張", style = MaterialTheme.typography.bodyLarge, color = Color(0xCCFFF6DC))
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopStart) {
            // 兩排，每排十一張，都點得到
            val w = 82.dp; val cols = 11
            val gap = (maxWidth - w - 24.dp) / (cols - 1)
            for (i in 0 until cols * 2) {
                val r = i / cols; val c = i % cols
                val on = i in picked
                val lift by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 420f), label = "lift")
                val bend = abs(c - (cols - 1) / 2f)
                Box(
                    Modifier.offset(12.dp + gap * c, maxHeight * (if (r == 0) 0.14f else 0.56f) + (bend * bend * 1.6f).dp)
                        .graphicsLayer { translationY = -lift * 34.dp.toPx(); rotationZ = (c - (cols - 1) / 2f) * 2.6f }.shadow(4.dp, RoundedCornerShape(9.dp)).clip(RoundedCornerShape(9.dp))
                        .clickable(role = Role.Button) { if (on) { picked -= i; SoundFx.play(Cue.DROP) } else if (!full) { picked += i; SoundFx.play(Cue.DRAG); Haptics.tick(ctx) } }.semantics { contentDescription = if (on) "挑好的，第 ${picked.indexOf(i) + 1} 張" else "一張牌" },
                ) { TarotBack(w); if (on) Box(Modifier.align(Alignment.TopCenter).padding(top = 8.dp).size(28.dp).clip(CircleShape).background(Color(0xFFFFD65E)), contentAlignment = Alignment.Center) { Text("${picked.indexOf(i) + 1}", style = MaterialTheme.typography.labelLarge, color = Color(0xFF4A3A2C)) } }
            }
        }
        NookButton(if (full) "翻開" else "還差 ${spots.size - picked.size} 張", onDone, Modifier.fillMaxWidth().padding(20.dp), kind = ButtonKind.STAR, icon = "star", big = true, enabled = full)
    }
}

@Composable
private fun Reveal(vm: LifaViewModel, spots: List<String>, got: List<TarotDraw>, history: List<TarotReadingEntity>, moving: Boolean, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    var at by remember { mutableIntStateOf(0) }
    val open = remember { mutableStateListOf<Int>() }
    val notes = remember { mutableStateListOf(*Array(got.size) { "" }) }
    fun keep(i: Int) { val t = notes[i].trim(); if (t.isNotBlank()) vm.save(got[i].reading.copy(note = t)) }
    // 寫到一半按叉叉離開，寫的也留著
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { if (at in got.indices) keep(at) } }
    val d = got[at.coerceIn(got.indices)]
    val up = at in open
    val rot by animateFloatAsState(if (up) 180f else 0f, tween(if (moving) 620 else 0), label = "flip$at")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (got.size > 1) Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            got.indices.forEach { i -> Box(Modifier.size(if (i == at) 32.dp else 26.dp).clip(CircleShape).background(if (i in open) Color(0xFFFFD65E) else Color(0x55FFF6DC)).clickable(role = Role.Button) { keep(at); at = i }, contentAlignment = Alignment.Center) { Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = if (i in open) Color(0xFF4A3A2C) else Color(0xFFFFF6DC)) } }
        }
        spots.getOrNull(at)?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.titleLarge, color = Color(0xFFFFF6DC), modifier = Modifier.padding(bottom = 10.dp)) }
        Box(
            Modifier.graphicsLayer { rotationY = rot; cameraDistance = 16f * density }.clip(RoundedCornerShape(20.dp)).clickable(enabled = !up, role = Role.Button, onClickLabel = "翻開") { open += at; SoundFx.play(Cue.FLIP); Haptics.stamp(ctx) }.semantics { contentDescription = if (up) d.card.name else "蓋著的牌，點一下翻開" },
        ) { if (rot <= 90f) TarotBack(184.dp) else TarotFace(d, 184.dp, Modifier.graphicsLayer { rotationY = 180f }) }
        if (!up) Text("點一下翻開", style = MaterialTheme.typography.bodyLarge, color = Color(0xCCFFF6DC), modifier = Modifier.padding(16.dp))
        else {
            val before = history.filter { it.cardId == d.card.id && it.id != d.reading.id }.sortedByDescending { it.at }
            Column(Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(34.dp)).background(p.surface).padding(18.dp)) {
                Text(d.card.name + if (d.reading.reversed) "（逆位）" else "", style = MaterialTheme.typography.headlineSmall, color = p.ink)
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { d.card.keywords.take(4).forEach { TagChip(it) } }
                Text(if (d.reading.reversed) d.card.reversed else d.card.upright, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp))
                SeenBefore(before)
                TeaField(notes[at], { notes[at] = it }, "想到什麼就寫一點", Modifier.fillMaxWidth().padding(top = 12.dp), lines = 2, background = p.cream2)
            }
            val next = got.indices.firstOrNull { it !in open }
            NookButton(if (next != null) "下一張" else "收好", { keep(at); if (next != null) { SoundFx.play(Cue.TURN); at = next } else { SoundFx.play(Cue.SAVE); onClose() } }, Modifier.fillMaxWidth().padding(vertical = 18.dp), kind = ButtonKind.STAR, icon = if (next != null) "chev" else "check", big = true)
        }
    }
}

/** 這張牌抽過幾次、上次寫了什麼。 */
@Composable
fun SeenBefore(before: List<TarotReadingEntity>) {
    val p = LifaTheme.colors
    if (before.isEmpty()) { Hint("第一次遇到這張。", Modifier.padding(top = 8.dp)); return }
    val said = before.firstOrNull { it.note.isNotBlank() && !(it.note.length < 24 && '・' in it.note) }
    Column(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(22.dp)).background(p.mix(p.indigo, 0.16f)).padding(12.dp)) {
        Text("第 ${before.size + 1} 次遇到，上次是${TimeUtil.friendly(before.first().at)}", style = MaterialTheme.typography.labelLarge, color = p.ink2)
        if (said != null) Text("${TimeUtil.friendly(said.at)}你寫：「${said.note}」", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp))
    }
}
