// File: app/src/main/java/app/everley/lifaos/ui/components/Feedback.kt
package app.everley.lifaos.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.repository.Gain
import app.everley.lifaos.ui.theme.LifaShape
import app.everley.lifaos.ui.theme.LifaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** 一則從上方滑下來的小橫幅（例如「蓋章成功」「Boss 受到 12 點傷害」）。 */
data class BannerMsg(val text: String, val who: String = "", val icon: String = "leaf", val id: Long = System.nanoTime())

/** 全域訊息匯流排：畫面、ViewModel、計時器都可以丟訊息進來，由 BannerHost 依序顯示。 */
object LifaMessenger {
    private val _banners = MutableSharedFlow<BannerMsg>(extraBufferCapacity = 16)
    val banners: SharedFlow<BannerMsg> = _banners.asSharedFlow()
    fun banner(text: String, who: String = "", icon: String = "leaf") { _banners.tryEmit(BannerMsg(text, who, icon)) }
}

/** 放在最上層的橫幅區：一次一則，2.6 秒後自己收起，點一下也能收。 */
@Composable
fun BannerHost(modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    val queue = remember { ArrayDeque<BannerMsg>() }
    var current by remember { mutableStateOf<BannerMsg?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { LifaMessenger.banners.collect { queue.addLast(it); tick++ } }
    LaunchedEffect(tick, current) {
        if (current == null && queue.isNotEmpty()) current = queue.removeFirst()
        val c = current ?: return@LaunchedEffect
        delay(2600)
        if (current?.id == c.id) current = null
    }
    Box(modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = current != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
        ) {
            val b = current ?: BannerMsg("")
            Row(
                Modifier.widthIn(max = 520.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(p.surface).border(2.dp, p.mint, RoundedCornerShape(22.dp))
                    .clickable { current = null }.padding(horizontal = 14.dp, vertical = 10.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(p.tint(p.mint)), contentAlignment = Alignment.Center) { LifaIcon(b.icon, null, size = 20.dp, tint = p.inkOf(p.mint)) }
                Spacer(Modifier.size(10.dp))
                Column(Modifier.weight(1f)) {
                    if (b.who.isNotEmpty()) Text(b.who, style = MaterialTheme.typography.labelSmall, color = p.ink2)
                    Text(b.text, style = MaterialTheme.typography.bodyMedium, color = p.ink)
                }
            }
        }
    }
}

/**
 * 「獲得物品」彈窗：寶箱、Boss 戰利品、合成、扭蛋共用。
 * 低刺激模式不放光芒、不彈跳，只淡入。
 */
@Composable
fun ItemGetDialog(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String = "",
    icon: String = "gift",
    color: Color = LifaTheme.colors.star,
    gain: Gain? = null,
    who: String = "",
    confirmText: String = "收下",
) {
    val p = LifaTheme.colors
    val motion = LifaTheme.motion
    val pop = remember { Animatable(if (motion.enabled) 0.4f else 1f) }
    LaunchedEffect(Unit) {
        SoundFx.play(Cue.FANFARE)
        if (motion.enabled) pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f))
    }
    val spin = if (motion.enabled) {
        val t = rememberInfiniteTransition(label = "rays")
        t.animateFloat(0f, 360f, infiniteRepeatable(tween(12000)), label = "spin").value
    } else 0f
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss), contentAlignment = Alignment.Center) {
            if (motion.enabled) Canvas(Modifier.size(360.dp).rotate(spin)) {
                val c = Offset(size.width / 2, size.height / 2)
                for (i in 0 until 12) {
                    val a = Math.toRadians(i * 30.0)
                    drawLine(color.copy(alpha = 0.35f), c, Offset(c.x + cos(a).toFloat() * size.width / 2, c.y + sin(a).toFloat() * size.height / 2), strokeWidth = 18.dp.toPx())
                }
            }
            Column(
                Modifier.padding(24.dp).widthIn(max = 360.dp).fillMaxWidth().scale(pop.value).clip(RoundedCornerShape(32.dp)).background(p.paper)
                    .border(3.dp, color, RoundedCornerShape(32.dp)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (who.isNotEmpty()) TagChip(who, accent = color)
                Spacer(Modifier.height(10.dp))
                Box(Modifier.size(88.dp).clip(CircleShape).background(p.tint(color, 0.35f)), contentAlignment = Alignment.Center) { LifaIcon(icon, null, size = 46.dp, tint = p.inkOf(color)) }
                Spacer(Modifier.height(12.dp))
                Text(title, style = MaterialTheme.typography.headlineSmall, color = p.ink, textAlign = TextAlign.Center)
                if (subtitle.isNotEmpty()) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                val lines = gain?.lines().orEmpty()
                if (lines.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface2).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        lines.forEach { l -> Text("・$l", style = MaterialTheme.typography.bodyMedium, color = p.ink) }
                    }
                }
                Spacer(Modifier.height(16.dp))
                NookButton(confirmText, onClick = onDismiss, modifier = Modifier.fillMaxWidth(), kind = ButtonKind.STAR, icon = "check", big = true)
            }
            if (motion.enabled) Sparkles(Modifier.size(320.dp), color)
        }
    }
}

/** 閃閃小星點（只在動畫開啟時出現）。 */
@Composable
fun Sparkles(modifier: Modifier = Modifier, color: Color = LifaTheme.colors.star, count: Int = 14) {
    val seeds = remember { List(count) { Triple(Random.nextFloat(), Random.nextFloat(), Random.nextFloat()) } }
    val t = rememberInfiniteTransition(label = "sparkle")
    val ph by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2000), RepeatMode.Restart), label = "ph")
    Canvas(modifier) {
        seeds.forEach { (x, y, o) ->
            val a = ((ph + o) % 1f).let { if (it < 0.5f) it * 2 else (1 - it) * 2 }
            drawCircle(color.copy(alpha = a), radius = (2 + 4 * a) * density, center = Offset(x * size.width, y * size.height))
        }
    }
}

/**
 * NPC 對話氣泡：打字機效果（低刺激模式直接整句出現）；點一下跳到整句，再點一下下一句。
 * choices 不為空時，最後一句顯示選項按鈕。
 */
@Composable
fun DialogueBubble(
    who: String,
    lines: List<String>,
    onFinish: (choice: Int) -> Unit,
    modifier: Modifier = Modifier,
    choices: List<String> = emptyList(),
    accent: Color = LifaTheme.colors.wood,
) {
    val p = LifaTheme.colors
    val motion = LifaTheme.motion
    var index by remember { mutableIntStateOf(0) }
    var shown by remember { mutableIntStateOf(0) }
    val line = lines.getOrElse(index) { "" }
    LaunchedEffect(index) {
        shown = 0
        if (!motion.enabled) { shown = line.length; return@LaunchedEffect }
        while (shown < line.length) { delay(28); shown++; if (shown % 3 == 0) SoundFx.play(Cue.TAP) }
    }
    val last = index >= lines.lastIndex
    Column(
        modifier.fillMaxWidth().padding(12.dp).clip(LifaShape.bubble).background(p.note).border(2.dp, accent, LifaShape.bubble)
            .clickable(enabled = !(last && choices.isNotEmpty() && shown >= line.length)) {
                if (shown < line.length) shown = line.length
                else if (!last) index++
                else onFinish(-1)
            }
            .padding(16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        TagChip(who, accent = accent)
        Spacer(Modifier.height(8.dp))
        Text(line.take(shown), style = MaterialTheme.typography.bodyLarge, color = p.ink)
        Spacer(Modifier.height(10.dp))
        if (last && choices.isNotEmpty() && shown >= line.length) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                choices.forEachIndexed { i, c -> NookButton(c, onClick = { onFinish(i) }, modifier = Modifier.fillMaxWidth(), kind = if (i == 0) ButtonKind.PRIMARY else ButtonKind.SOFT) }
            }
        } else {
            Text(if (last) "點一下關閉" else "點一下繼續", style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.align(Alignment.End))
        }
    }
}
