// File: app/src/main/java/app/everley/lifaos/ui/screens/manifest/NightLamp.kt
package app.everley.lifaos.ui.screens.manifest

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.LivingBook
import app.everley.lifaos.data.repository.KitRec
import app.everley.lifaos.data.repository.LAMP_NOW
import app.everley.lifaos.data.repository.LampNight
import app.everley.lifaos.data.repository.lampCollect
import app.everley.lifaos.data.repository.lampCount
import app.everley.lifaos.data.repository.lampKinds
import app.everley.lifaos.data.repository.lampMinutes
import app.everley.lifaos.data.repository.lampOn
import app.everley.lifaos.ui.components.BarsTone
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.rememberLoop
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rememberNow
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.delay

/** 畫一朵蘑菇：[x] 是中線，[base] 是腳底，[h] 是全高。silhouette 有給就只畫影子。 */
internal fun DrawScope.mush(m: LivingBook.Mush, x: Float, base: Float, h: Float, silhouette: Color? = null, onLight: Boolean = false) {
    val cap = silhouette ?: hexColor(m.cap)
    // 放在奶油色的格子上時，菇柄要深一點才看得見
    val stem = silhouette ?: hexColor(m.stem).let { if (onLight) lerp(it, hexColor(m.cap), 0.24f) else it }
    val spot = silhouette ?: hexColor(m.spot)
    val w = h * when (m.shape) { 2 -> 0.98f; 1 -> 0.70f; 3 -> 0.62f; else -> 0.82f }
    val capH = h * when (m.shape) { 2 -> 0.34f; 1 -> 0.62f; 3 -> 0.58f; else -> 0.52f }
    val top = base - h
    val rim = top + capH
    // 菇柄：下面胖一點
    val sw = h * 0.2f
    drawPath(Path().apply { moveTo(x - sw * 0.42f, rim - h * 0.05f); cubicTo(x - sw * 0.4f, rim + (base - rim) * 0.5f, x - sw * 0.85f, base - h * 0.04f, x - sw * 0.62f, base); lineTo(x + sw * 0.62f, base); cubicTo(x + sw * 0.85f, base - h * 0.04f, x + sw * 0.4f, rim + (base - rim) * 0.5f, x + sw * 0.42f, rim - h * 0.05f); close() }, stem)
    val c = Path().apply {
        when (m.shape) {
            1 -> { moveTo(x - w / 2, rim); cubicTo(x - w * 0.42f, rim - capH * 0.5f, x - w * 0.12f, top + capH * 0.02f, x, top); cubicTo(x + w * 0.12f, top + capH * 0.02f, x + w * 0.42f, rim - capH * 0.5f, x + w / 2, rim) }
            2 -> { moveTo(x - w / 2, rim); cubicTo(x - w * 0.5f, top + capH * 0.1f, x - w * 0.2f, top, x, top); cubicTo(x + w * 0.2f, top, x + w * 0.5f, top + capH * 0.1f, x + w / 2, rim) }
            3 -> { moveTo(x - w / 2, rim); cubicTo(x - w * 0.36f, rim - capH * 0.3f, x - w * 0.42f, top, x, top); cubicTo(x + w * 0.42f, top, x + w * 0.36f, rim - capH * 0.3f, x + w / 2, rim) }
            else -> { moveTo(x - w / 2, rim); cubicTo(x - w * 0.52f, top + capH * 0.28f, x - w * 0.28f, top, x, top); cubicTo(x + w * 0.28f, top, x + w * 0.52f, top + capH * 0.28f, x + w / 2, rim) }
        }
        // 帽緣往下彎一點點
        cubicTo(x + w * 0.3f, rim + h * 0.075f, x - w * 0.3f, rim + h * 0.075f, x - w / 2, rim); close()
    }
    drawPath(c, cap)
    if (silhouette != null) return
    clipPath(c) {
        drawOval(lerp(cap, Color.White, 0.34f), Offset(x - w * 0.44f, top + capH * 0.06f), Size(w * 0.5f, capH * 0.5f), alpha = 0.55f)
        drawOval(lerp(cap, Color(0xFF3A2A1C), 0.24f), Offset(x - w * 0.6f, rim - h * 0.015f), Size(w * 1.2f, h * 0.16f), alpha = 0.5f)
        drawCircle(spot, h * 0.062f, Offset(x - w * 0.16f, top + capH * 0.58f)); drawCircle(spot, h * 0.05f, Offset(x + w * 0.17f, top + capH * 0.44f)); drawCircle(spot, h * 0.036f, Offset(x + w * 0.04f, top + capH * 0.8f)); drawCircle(spot, h * 0.034f, Offset(x + w * 0.33f, top + capH * 0.82f))
    }
}

/** 十二朵的位置（0..1）和大小，前面的比較大。 */
private val SPOTS = listOf(Triple(0.24f, 0.90f, 0.30f), Triple(0.78f, 0.92f, 0.27f), Triple(0.40f, 0.97f, 0.20f), Triple(0.64f, 0.98f, 0.18f), Triple(0.12f, 0.97f, 0.18f), Triple(0.90f, 0.985f, 0.17f), Triple(0.52f, 0.985f, 0.13f), Triple(0.32f, 0.985f, 0.12f), Triple(0.71f, 0.985f, 0.12f), Triple(0.05f, 0.985f, 0.12f), Triple(0.19f, 0.99f, 0.10f), Triple(0.84f, 0.99f, 0.10f))
/** 一小片夜裡的苔蘚地。grown 是長好幾朵，next 是下一朵長到哪裡。 */
@Composable
private fun Terrarium(seed: String, seen: Set<String>, grown: Int, next: Float, modifier: Modifier) {
    val glow = rememberLoop(0.75f, 1f, 2600)
    val kinds = remember(seed, seen) { lampKinds(seed, seen).map { LivingBook.mush(it) } }
    val pop = remember { Animatable(0f) }
    val motion = LifaTheme.motion.enabled
    LaunchedEffect(Unit) { if (motion) pop.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessVeryLow)) else pop.snapTo(1f) }
    Canvas(modifier) {
        val w = size.width; val h = size.height
        // 星星
        for (i in 0 until 26) { val a = (i * 73 % 97) / 97f; val b = (i * 41 % 89) / 89f; drawCircle(Color.White, (1.2f + i % 3) * density * 0.55f, Offset(a * w, b * h * 0.55f), alpha = 0.25f + 0.4f * ((i % 5) / 5f) * glow.value) }
        // 中間那盞大蘑菇燈
        val cx = w * 0.52f; val base = h * 0.86f; val lh = h * 0.56f
        drawCircle(Brush.radialGradient(listOf(Color(0x99FFD98A), Color(0x33FFC86B), Color.Transparent), Offset(cx, base - lh * 0.55f), h * 0.62f * glow.value), h * 0.62f, Offset(cx, base - lh * 0.55f))
        mush(LivingBook.mush("lantern"), cx, base, lh)
        // 地面
        drawPath(Path().apply { moveTo(0f, h * 0.84f); cubicTo(w * 0.3f, h * 0.76f, w * 0.7f, h * 0.80f, w, h * 0.86f); lineTo(w, h); lineTo(0f, h); close() }, Color(0xFF2B3B3A))
        drawPath(Path().apply { moveTo(0f, h * 0.90f); cubicTo(w * 0.35f, h * 0.84f, w * 0.6f, h * 0.88f, w, h * 0.92f); lineTo(w, h); lineTo(0f, h); close() }, Color(0xFF34504A))
        SPOTS.take(grown + 1).forEachIndexed { i, (x, y, s) ->
            val g = if (i < grown) 1f else 0.22f + 0.6f * next
            val v = pop.value.coerceIn(0f, 1.15f)
            if (g > 0.05f && i < kinds.size) { drawOval(Color(0x55000000), Offset(x * w - s * h * 0.2f, y * h - h * 0.012f), Size(s * h * 0.4f, h * 0.026f)); mush(kinds[i], x * w, y * h, s * h * g * v) }
        }
    }
}

private fun hours(min: Int) = if (min < 60) "$min 分鐘" else "${min / 60} 小時" + (if (min % 60 > 0) " ${min % 60} 分" else "")

/** 睡眠小燈：開燈、放下手機、起床來收。中途醒來看一眼不會少。 */
@Composable
internal fun LampTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val lamp = vm.recs("meta").firstOrNull { it.id == LAMP_NOW && it.state == "on" }
    val nights = vm.recs(KitRec.LAMP).sortedByDescending { it.at }
    rememberNow(lamp != null, 20_000)
    val min = lampMinutes(lamp)
    val n = lampCount(min)
    var stage by rememberSaveable { mutableStateOf(false) }
    var got by remember { mutableStateOf<LampNight?>(null) }
    val seen = remember(nights) { nights.flatMap { it.d("kinds").split(',') }.filter { it.isNotBlank() }.groupingBy { it }.eachCount() }
    ScreenList {
        item { tabs() }
        item(key = "lamp") {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(36.dp)).background(if (lamp != null) Color(0xFF1C2240) else p.surface).padding(12.dp)) {
                if (lamp == null) Pic("art:mush_lamp", Modifier.fillMaxWidth().aspectRatio(1.45f).clip(RoundedCornerShape(28.dp)), edge = 820)
                else Terrarium(lamp.at, seen.keys, n, (min % 45) / 45f, Modifier.fillMaxWidth().aspectRatio(1.15f).clip(RoundedCornerShape(28.dp)))
                Text(if (lamp == null) "睡眠小燈" else if (n == 0) "剛冒出第一顆頭" else "長了 $n 朵", style = MaterialTheme.typography.headlineSmall, color = if (lamp != null) Color(0xFFFFE9B8) else p.ink, modifier = Modifier.padding(start = 6.dp, top = 12.dp))
                Text(if (lamp == null) "開燈、放下手機，蘑菇就會自己長。半夜拿起來看，也不會少一朵。" else "燈開了 ${hours(min)}" + if (n in 1..11) "，再 ${45 - min % 45} 分鐘長下一朵" else if (n >= 12) "，床邊已經是一片森林" else "，放下手機就好", style = MaterialTheme.typography.bodyMedium, color = if (lamp != null) Color(0xFFC9CFF6) else p.ink2, modifier = Modifier.padding(start = 6.dp, top = 2.dp, bottom = 12.dp))
                if (lamp == null) NookButton("開燈，去睡", { SoundFx.play(Cue.LAMP_ON); vm.exec { lampOn() }; stage = true }, Modifier.fillMaxWidth(), kind = ButtonKind.INDIGO, icon = "moon", big = true)
                else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("回去睡", { stage = true }, Modifier.weight(1f), kind = ButtonKind.INDIGO, icon = "moon")
                    NookButton(if (n > 0) "起床，收蘑菇" else "關燈", { vm.exec { val r = lampCollect(); if (r != null && r.kinds.isNotEmpty()) got = r } }, Modifier.weight(1.2f), kind = if (n > 0) ButtonKind.STAR else ButtonKind.NIGHT, icon = if (n > 0) "mushroom" else "lamp")
                }
            }
        }
        item { SectionHeader("長過的蘑菇 ${seen.size}/${LivingBook.mushrooms.size}") }
        LivingBook.mushrooms.chunked(3).forEachIndexed { i, r ->
            item(key = "m$i") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    r.forEach { m ->
                        val c = seen[m.id] ?: 0
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(26.dp)).background(p.surface).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            val sil = p.mix(p.ink, 0.14f)
                            Canvas(Modifier.size(74.dp)) { mush(m, size.width / 2, size.height * 0.96f, size.height * 0.86f, if (c > 0) null else sil, onLight = !p.isDark) }
                            Text(if (c > 0) m.name else "？", style = MaterialTheme.typography.labelLarge, color = if (c > 0) p.ink else p.ink3, modifier = Modifier.padding(top = 4.dp))
                            if (c > 0) Text(m.line, style = MaterialTheme.typography.labelSmall, color = p.ink2, textAlign = TextAlign.Center)
                        }
                    }
                    repeat(3 - r.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (nights.isNotEmpty()) item(key = "log") {
            LifaCard {
                Text("開過燈的晚上", style = MaterialTheme.typography.titleMedium, color = p.ink)
                nights.take(14).forEach { x -> Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Text(TimeUtil.dateOf(x.at)?.let { "${it.monthValue}/${it.dayOfMonth}" }.orEmpty(), style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.width(52.dp)); LifaProgressBar((x.num / 12).toFloat(), Modifier.weight(1f), color = p.indigo); Text("${x.num.toInt()} 朵", style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp)) } }
                Hint("只記長了幾朵，不評分睡得好不好。", Modifier.padding(top = 8.dp))
            }
        }
    }
    if (stage && lamp != null) LampStage(lamp.at, seen.keys) { stage = false }
    got?.let { r ->
        app.everley.lifaos.ui.components.StageOverlay({ got = null }, tint = Color(0xFF1C2240)) {
            Text("昨晚長了 ${r.kinds.size} 朵", style = MaterialTheme.typography.headlineMedium, color = Color(0xFFFFE9B8))
            Row(Modifier.padding(vertical = 18.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) { r.kinds.distinct().take(5).forEach { k -> Canvas(Modifier.size(66.dp)) { mush(LivingBook.mush(k), size.width / 2, size.height * 0.96f, size.height * 0.88f) } } }
            Text(if (r.fresh.isNotEmpty()) "第一次見到：${r.fresh.joinToString("、") { LivingBook.mush(it).name }}" else "都是老朋友。", style = MaterialTheme.typography.titleMedium, color = Color(0xFFF4F5FF), textAlign = TextAlign.Center)
            NookButton("早安", { got = null }, Modifier.padding(top = 20.dp), kind = ButtonKind.STAR, icon = "sun", big = true)
        }
    }
}

/** 全暗的畫面：說一句話、亮度降到最低，螢幕交給系統自己關。 */
@Composable
private fun LampStage(at: String, seen: Set<String>, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarsTone(true)
        BackHandler { onClose() }
        val win = (androidx.compose.ui.platform.LocalView.current.parent as? DialogWindowProvider)?.window
        val ctx = LocalContext.current
        var wake by remember { mutableIntStateOf(0) }
        val dim = remember { Animatable(0f) }
        val line = remember { LivingBook.lampLines.random() }
        rememberNow(true, 30_000)
        val r = lampMinutes(app.everley.lifaos.data.local.entity.RecordEntity(LAMP_NOW, "meta", at = at))
        fun light(v: Float) { win?.let { w -> w.attributes = w.attributes.apply { screenBrightness = v } } }
        LaunchedEffect(wake) { dim.snapTo(0f); light(0.12f); delay(9_000); dim.animateTo(1f, tween(9_000, easing = LinearEasing)); light(0.01f) }
        DisposableEffect(Unit) { onDispose { light(-1f) } }
        Box(Modifier.fillMaxSize().background(Color(0xFF10142A)).clickable(remember { MutableInteractionSource() }, null, onClickLabel = "亮一下") { wake++; Haptics.tick(ctx) }) {
            Terrarium(at, seen, lampCount(r), (r % 45) / 45f, Modifier.align(Alignment.Center).fillMaxWidth().aspectRatio(0.86f))
            Column(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 74.dp, start = 34.dp, end = 34.dp).graphicsLayer { alpha = 1f - dim.value * 0.9f }, horizontalAlignment = Alignment.CenterHorizontally) { Text(line, style = MaterialTheme.typography.titleLarge, color = Color(0xFFFFE9B8), textAlign = TextAlign.Center) }
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = dim.value * 0.82f }.background(Color.Black))
            NookButton("回到 App", onClose, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 26.dp).graphicsLayer { alpha = 1f - dim.value }, kind = ButtonKind.NIGHT, small = true)
        }
    }
}
