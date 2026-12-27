// File: app/src/main/java/app/everley/lifaos/ui/components/Feedback.kt
package app.everley.lifaos.ui.components

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.scaleIn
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
import app.everley.lifaos.ui.i18n.Text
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
import androidx.compose.ui.focus.focusProperties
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
import app.everley.lifaos.audio.Voices
import app.everley.lifaos.data.repository.Gain
import app.everley.lifaos.ui.theme.LifaShape
import app.everley.lifaos.ui.pad.PadGrip
import app.everley.lifaos.ui.pad.PadMove
import app.everley.lifaos.ui.pad.padMode
import app.everley.lifaos.ui.theme.LifaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** 一則從上方滑下來的小橫幅（例如「蓋章成功」「Boss 受到 12 點傷害」）。 */
data class BannerMsg(val text: String, val who: String = "", val icon: String = "leaf", val id: Long = System.nanoTime(), val cue: Cue? = null)

/** Lifa 對話框的一段話（可以有好幾頁、最後一頁可以帶選項）。 */
data class SayMsg(val pages: List<String>, val who: String = "Lifa", val choices: List<String> = emptyList(), val onPick: (Int) -> Unit = {}, val id: Long = System.nanoTime())

/** 全域訊息匯流排：畫面、ViewModel、計時器都可以丟訊息進來，由 BannerHost／DialogueHost 依序顯示。 */
object LifaMessenger {
    private val _banners = MutableSharedFlow<BannerMsg>(extraBufferCapacity = 16)
    val banners: SharedFlow<BannerMsg> = _banners.asSharedFlow()
    fun banner(text: String, who: String = "", icon: String = "leaf", cue: Cue? = null) { _banners.tryEmit(BannerMsg(text, who, icon, cue = cue)) }

    /** 對話框是否開著（開著的時候獎勵彈窗先排隊） */
    val talking = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val _says = MutableSharedFlow<SayMsg>(extraBufferCapacity = 16)
    val says: SharedFlow<SayMsg> = _says.asSharedFlow()
    /** 底部的對話框（打字機＋小動物說話聲），點一下繼續。 */
    fun say(vararg pages: String, who: String = "Lifa") { _says.tryEmit(SayMsg(pages.toList(), who)) }
    fun ask(text: String, choices: List<String>, who: String = "Lifa", onPick: (Int) -> Unit) { _says.tryEmit(SayMsg(listOf(text), who, choices, onPick)) }
}

/** 說話者名牌的顏色（網頁版 WHO_COLOR）。 */
fun whoColor(who: String): Color = when (who) {
    "Lifa", "番茄鐘結算", "計時器" -> Color(0xFFF5A951)
    "宇宙暗示" -> Color(0xFFA9A0EC)
    "任務公會" -> Color(0xFF3CC7B5)
    "起步鐘" -> Color(0xFFF8D74A)
    "冷靜願望箱", "冷靜小幫手" -> Color(0xFF8EDCF0)
    "安全屋" -> Color(0xFF7BC560)
    "印章護照" -> Color(0xFFC99A5B)
    "接案帳本" -> Color(0xFFEDC23A)
    "霖蘅", "霖蘅 Rainne", "綠蔭禮儀學堂" -> Color(0xFF7CCABB)
    "摩爾國王" -> Color(0xFFF2A07E)
    else -> Color(0xFFF5A951)
}

private val CANT = listOf("還差", "鎖著", "還不能", "還沒到", "沒有成功", "找不到", "是空的", "寫不進去", "錄不了", "還在路上", "還在冷靜")

/** 橫幅滑下來的那一聲。剛剛才出過聲的（蓋章、買東西）就不再疊一聲。 */
private fun ringBanner(b: BannerMsg) {
    if (android.os.SystemClock.uptimeMillis() - SoundFx.playedAt < 420) return
    SoundFx.play(b.cue ?: when {
        b.icon == "lock" || CANT.any { it in b.text } -> Cue.NOPE
        b.icon == "mail" -> Cue.KNOCK
        b.icon == "balloon" -> Cue.FATE
        b.icon.startsWith("stk:") -> Cue.GIFT
        else -> Cue.SOFT
    }, gain = 0.8f)
}

/** 放在最上層的橫幅區（網頁版 .banner）：白色膠囊＋黃色圓形圖示，約 3 秒後自己收起，點一下也能收。 */
@Composable
fun BannerHost(modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    val queue = remember { ArrayDeque<BannerMsg>() }
    var current by remember { mutableStateOf<BannerMsg?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    val logTo = androidx.compose.ui.platform.LocalContext.current.applicationContext
    LaunchedEffect(Unit) { LifaMessenger.banners.collect { queue.addLast(it); tick++; if (it.icon != "bell") app.everley.lifaos.util.NoticeLog.add(logTo, it.who, it.text, it.icon) } }
    LaunchedEffect(tick, current) {
        if (current == null && queue.isNotEmpty()) { current = queue.removeFirst(); current?.let { ringBanner(it) } }
        val c = current ?: return@LaunchedEffect
        delay(3000)
        if (current?.id == c.id) current = null
    }
    Box(modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = current != null,
            enter = slideInVertically { -it } + fadeIn() + scaleIn(initialScale = 0.85f),
            exit = slideOutVertically { -it / 2 } + fadeOut(),
        ) {
            val b = current ?: BannerMsg("")
            Row(
                Modifier.widthIn(max = 520.dp).clip(RoundedCornerShape(50)).background(p.surface)
                    .clickable { current = null }.padding(start = 6.dp, end = 18.dp, top = 6.dp, bottom = 6.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(38.dp).clip(CircleShape).background(p.sel), contentAlignment = Alignment.Center) { LifaIcon(b.icon, null, size = if (b.icon.startsWith("stk:")) 36.dp else 21.dp, tint = Color(0xFF6B4E00)) }
                Spacer(Modifier.size(10.dp))
                Column(Modifier.weight(1f, fill = false)) {
                    if (b.who.isNotEmpty()) Text(b.who, style = MaterialTheme.typography.labelSmall, color = whoColor(b.who).let { lerp(it, p.ink, 0.45f) })
                    Text(b.text, style = MaterialTheme.typography.labelLarge, color = p.ink)
                }
            }
        }
    }
}

/**
 * Lifa 對話框（網頁版 .dlg）：奶油黃的不規則圓角大框、斜斜的名牌、逐字出現＋小動物說話聲、
 * 打完一頁出現跳動的 ▼。點一下：還在打字就整句出現；打完就下一頁。最後一頁可以有右側選項。
 * 低刺激模式整句直接出現、不出聲。
 */
@Composable
fun DialogueHost(modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    val motion = LifaTheme.motion
    val queue = remember { ArrayDeque<SayMsg>() }
    var cur by remember { mutableStateOf<SayMsg?>(null) }
    var page by remember { mutableIntStateOf(0) }
    var shown by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { LifaMessenger.says.collect { queue.addLast(it); tick++ } }
    LaunchedEffect(tick, cur) { if (cur == null && queue.isNotEmpty()) { cur = queue.removeFirst(); page = 0; shown = 0 } }
    LaunchedEffect(cur) { LifaMessenger.talking.value = cur != null; app.everley.lifaos.audio.LoopMixer.talking = cur != null }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { LifaMessenger.talking.value = false; app.everley.lifaos.audio.LoopMixer.talking = false } }
    val msg = cur ?: return
    val text = msg.pages.getOrElse(page) { "" }
    val last = page >= msg.pages.size - 1
    val done = shown >= text.length
    LaunchedEffect(msg.id, page) {
        if (!motion.enabled) { shown = text.length; return@LaunchedEffect }
        shown = 0
        val pace = Voices.of(msg.who).pace
        while (shown < text.length) {
            val ch = text[shown]
            shown++
            SoundFx.babble(ch, msg.who, text.getOrNull(shown))
            delay(if (ch in "，。！？…") 150 else pace)
        }
    }
    val advance: () -> Unit = {
        when {
            !done -> shown = text.length
            !last -> { page++; SoundFx.play(Cue.TAP) }
            msg.choices.isNotEmpty() -> Unit
            else -> { SoundFx.play(Cue.TAP); cur = null; tick++ }
        }
    }
    // 只有一句、不用選的，讀得完的時間過了就自己收起來，不用為了繼續用而多點一下；開著螢幕報讀的時候不收
    val ctx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(msg.id, done) {
        if (!done || msg.pages.size > 1 || msg.choices.isNotEmpty()) return@LaunchedEffect
        val reader = ctx.getSystemService(android.view.accessibility.AccessibilityManager::class.java)?.isTouchExplorationEnabled == true
        if (reader) return@LaunchedEffect
        delay(2600L + 110L * text.length)
        if (cur?.id == msg.id) { cur = null; tick++ }
    }
    // 返回鍵先收起對話，不會連畫面一起離開；有選項的就當作先不選
    val leave: () -> Unit = { if (!done) shown = text.length else { SoundFx.play(Cue.BACK); cur = null; tick++ } }
    androidx.activity.compose.BackHandler { leave() }
    val asking = done && last && msg.choices.isNotEmpty()
    val choose: (Int) -> Unit = { i -> SoundFx.play(Cue.POP); val m = msg; cur = null; tick++; m.onPick(i) }
    // 手把：A 是下一句；有選項時上下選、A 決定
    val byPad = padMode()
    var pick by remember(msg.id) { mutableIntStateOf(0) }
    PadGrip { m ->
        when {
            m == PadMove.BACK -> leave()
            !asking -> if (m == PadMove.OK) advance()
            m == PadMove.OK -> choose(pick.coerceIn(msg.choices.indices))
            else -> { pick = (pick + (if (m == PadMove.NEXT) 1 else -1) + msg.choices.size) % msg.choices.size; SoundFx.play(Cue.TAP) }
        }
    }
    val bob = rememberLoop(0f, 1f, 400)
    val c = whoColor(msg.who)
    // 對話框從下面彈上來；換頁時輕輕壓一下，像翻過一頁
    val rise = remember(msg.id) { Animatable(if (motion.enabled) 0f else 1f) }
    LaunchedEffect(msg.id) { rise.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 420f)) }
    val nod = remember { Animatable(1f) }
    LaunchedEffect(page) { if (motion.enabled && page > 0) { nod.snapTo(0.975f); nod.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 600f)) } }
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().focusProperties { canFocus = false }
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color(0x42281E46)))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = advance),
        )
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().graphicsLayer { val v = rise.value; translationY = (1 - v) * 150.dp.toPx(); alpha = (v * 1.6f).coerceIn(0f, 1f); val k = (0.9f + 0.1f * v) * nod.value; scaleX = k; scaleY = k; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) }.navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 22.dp)) {
            if (done && last && msg.choices.isNotEmpty()) {
                Column(
                    Modifier.align(Alignment.End).padding(bottom = 10.dp).clip(RoundedCornerShape(26.dp)).background(p.surface).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    msg.choices.forEachIndexed { i, label ->
                        val source = remember { MutableInteractionSource() }
                        val show = remember(msg.id) { Animatable(if (motion.enabled) 0f else 1f) }
                        LaunchedEffect(msg.id) { delay(40L * i); show.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 480f)) }
                        Text(
                            label, style = MaterialTheme.typography.titleMedium, color = p.ink,
                            modifier = Modifier.graphicsLayer { val v = show.value; alpha = v.coerceIn(0f, 1f); translationX = (1 - v) * 26.dp.toPx() }
                                .defaultMinSize(minWidth = 150.dp, minHeight = 46.dp).squish(source, 0.95f).focusRing(source, 23.dp, 0.dp).clip(RoundedCornerShape(50))
                                .background(if (byPad && i == pick) p.sel else Color.Transparent)
                                .clickable(source, null) { choose(i) }
                                .padding(horizontal = 18.dp, vertical = 11.dp),
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth().padding(top = 17.dp)) {
                Column(
                    Modifier.fillMaxWidth().defaultMinSize(minHeight = 132.dp).focusProperties { canFocus = !asking }
                        .clip(RoundedCornerShape(topStart = 46.dp, topEnd = 40.dp, bottomEnd = 48.dp, bottomStart = 42.dp)).background(p.note)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = advance)
                        .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 28.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                ) {
                    Text(text.take(shown), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold), color = p.ink, modifier = Modifier.defaultMinSize(minHeight = 58.dp))
                }
                if (msg.who.isNotEmpty()) Text(
                    msg.who, style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.Black), color = Color(0xFF3D2400),
                    modifier = Modifier.offset(x = 22.dp, y = (-17).dp).rotate(-5f).clip(RoundedCornerShape(50)).background(c).padding(horizontal = 18.dp, vertical = 4.dp),
                )
                if (done && !(last && msg.choices.isNotEmpty())) androidx.compose.foundation.Canvas(
                    Modifier.align(Alignment.BottomEnd).padding(end = 28.dp, bottom = 14.dp).bobY(bob, 3f).size(18.dp, 12.dp),
                ) {
                    drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2, size.height); close() }, p.orange)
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
    cue: Cue = Cue.FANFARE,
) {
    val p = LifaTheme.colors
    val motion = LifaTheme.motion
    val pop = remember { Animatable(if (motion.enabled) 0.4f else 1f) }
    LaunchedEffect(Unit) {
        SoundFx.play(cue)
        app.everley.lifaos.audio.LoopMixer.dip(1800)
        if (motion.enabled) pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f))
    }
    val spin = rememberLoop(0f, 360f, 12000, reverse = false, linear = true)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().focusProperties { canFocus = false }.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss), contentAlignment = Alignment.Center) {
            if (motion.enabled) Canvas(Modifier.size(360.dp).graphicsLayer { rotationZ = spin.value }) {
                val c = Offset(size.width / 2, size.height / 2)
                for (i in 0 until 12) {
                    val a = Math.toRadians(i * 30.0)
                    drawLine(color.copy(alpha = 0.35f), c, Offset(c.x + cos(a).toFloat() * size.width / 2, c.y + sin(a).toFloat() * size.height / 2), strokeWidth = 18.dp.toPx())
                }
            }
            Column(
                Modifier.padding(24.dp).widthIn(max = 360.dp).fillMaxWidth().scale(pop.value).clip(RoundedCornerShape(32.dp)).background(p.paper)
                    .border(3.dp, color, RoundedCornerShape(32.dp)).focusProperties { canFocus = false }.catchTaps().padding(22.dp),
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
        val pace = Voices.of(who).pace
        while (shown < line.length) { delay(pace); val ch = line[shown]; shown++; Voices.tick(who, ch, line.getOrNull(shown)) }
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
