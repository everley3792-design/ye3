// File: app/src/main/java/app/everley/lifaos/ui/screens/tulpa/BondStage.kt
package app.everley.lifaos.ui.screens.tulpa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.data.preferences.NoiseKind
import app.everley.lifaos.audio.NoisePlayer
import app.everley.lifaos.data.content.Bond
import app.everley.lifaos.data.content.BondBook
import app.everley.lifaos.data.repository.logForcing
import app.everley.lifaos.ui.screens.daily.recs

/** 帶著做的練習：一次一句、呼吸的圓、可以慢一點或跳過；深的那種做完會一步一步回來 */
@Composable
internal fun BondStage(vm: LifaViewModel, t: TulpaEntity, b: Bond, place: String, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val c = hexColor(t.colorHex); var i by rememberSaveable { mutableIntStateOf(0) }; var hold by rememberSaveable { mutableStateOf(false) }; var phase by rememberSaveable { mutableStateOf("do") }; val t0 = rememberSaveable { System.currentTimeMillis() }; var slow by rememberSaveable { mutableStateOf(1f) }; val land = vm.rows("wonderland") { it.wonderlandCardDao().observeAll() }.firstOrNull { it.id == place }; val pic = vm.recs("wl_pic").firstOrNull { it.refId == place }?.images?.firstOrNull()
    val part = remember(i) { Animatable(0f) }; val noise by NoisePlayer.playing.collectAsStateWithLifecycle(); var used by remember { mutableStateOf(false) }; var ground by rememberSaveable { mutableIntStateOf(0) }; val live = LifaTheme.motion.enabled
    LaunchedEffect(i, hold, slow, phase) { if (phase != "do" || hold) return@LaunchedEffect; val s = b.steps[i].sec * slow; part.animateTo(1f, tween(((1f - part.value) * s * 1000).toInt().coerceAtLeast(1), easing = LinearEasing)); if (i < b.steps.size - 1) { SoundFx.play(Cue.SOFT, gain = 0.35f); Haptics.tick(ctx); i++ } else { SoundFx.play(Cue.GLOW, gain = 0.5f); Haptics.stamp(ctx); phase = if (b.deep) "back" else "say" } }
    DisposableEffect(Unit) { onDispose { if (used) vm.setNoise(NoiseKind.OFF) } }
    val v = androidx.compose.ui.platform.LocalView.current; DisposableEffect(Unit) { v.keepScreenOn = true; onDispose { v.keepScreenOn = false } }
    Dialog({ if (phase == "do") hold = true else onClose() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarsTone(true); HoldPopups()
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(lerp(c, Color(0xFF1E2036), 0.72f), Color(0xFF1E2036))))) {
            pic?.let { Pic(it, Modifier.fillMaxSize().graphicsLayer { alpha = 0.38f }, edge = 1200) }
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { IconCircleButton("x", "先停下來", onClose, size = 48.dp); Text(land?.title ?: b.name, style = MaterialTheme.typography.titleLarge, color = Color(0xFFFFF6DC), textAlign = TextAlign.Center, modifier = Modifier.weight(1f)); IconCircleButton("sound", "背景聲", { used = true; val l = listOf(NoiseKind.OFF, NoiseKind.RAIN, NoiseKind.FOREST, NoiseKind.FIRE); vm.setNoise(l[(l.indexOf(noise) + 1) % l.size]) }, size = 48.dp, background = if (noise != NoiseKind.OFF) p.star else p.surface) }
                when (phase) {
                    "do" -> {
                        val s = b.steps[i]; Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            // 呼吸：吸四秒、停一下、吐六秒
                            if (s.breath && live && !hold) { val tr = rememberInfiniteTransition(label = "breath"); val k by tr.animateFloat(0.55f, 0.55f, infiniteRepeatable(keyframes { durationMillis = 11000; 0.55f at 0 using FastOutSlowInEasing; 1f at 4200 using LinearEasing; 1f at 4900 using FastOutSlowInEasing; 0.55f at 11000 }), label = "b"); Canvas(Modifier.size(300.dp)) { for (r in 0..3) drawCircle(c, size.minDimension / 2 * k * (1f - r * 0.16f), alpha = 0.10f + r * 0.06f) } } else Canvas(Modifier.size(300.dp)) { drawCircle(c, size.minDimension * 0.36f, alpha = 0.10f) }
                            AnimatedContent(i, transitionSpec = { fadeIn(tween(700)) togetherWith fadeOut(tween(400)) }, label = "say") { k -> Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(b.steps[k].say, style = MaterialTheme.typography.headlineSmall, color = Color(0xFFFFF6DC), textAlign = TextAlign.Center); if (b.id == "room" && k in 3..6 && land != null) land.senses.getOrNull(k - 3)?.let { Text(it, style = MaterialTheme.typography.titleMedium, color = Color(0xCCFFF6DC), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 14.dp)) } } }
                        }
                        Row(Modifier.padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { b.steps.indices.forEach { k -> Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f))) { Box(Modifier.fillMaxHeight().fillMaxWidth(if (k < i) 1f else if (k == i) part.value else 0f).background(c)) } } }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton(if (hold) "繼續" else "停一下", { hold = !hold }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = if (hold) "play" else "pause"); NookButton(if (slow > 1f) "平常的速度" else "慢一點", { slow = if (slow > 1f) 1f else 1.6f }, Modifier.weight(1f), kind = ButtonKind.SOFT); NookButton("下一步", { if (i < b.steps.size - 1) i++ else phase = if (b.deep) "back" else "say"; hold = false }, Modifier.weight(1f), kind = ButtonKind.LEAF) }
                    }
                    "back" -> { Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center) { Text("慢慢回來", style = MaterialTheme.typography.headlineMedium, color = Color(0xFFFFF6DC)); Text("做一樣點一樣。", style = MaterialTheme.typography.bodyMedium, color = Color(0xCCFFF6DC)); BondBook.back.forEachIndexed { k, s -> val on = k < ground; Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(24.dp)).background(Color.White.copy(alpha = if (on) 0.26f else 0.10f)).clickable(enabled = k <= ground) { if (k == ground) { ground++; SoundFx.play(Cue.CHECK); Haptics.tap(ctx) } }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Text("${5 - k}", fontFamily = Fredoka, style = MaterialTheme.typography.headlineSmall, color = c, modifier = Modifier.width(34.dp)); Text(s, style = MaterialTheme.typography.titleMedium, color = Color(0xFFFFF6DC), modifier = Modifier.weight(1f)); if (on) LifaIcon("check", "好了", size = 20.dp, tint = Color.White) } } }
                        NookButton(if (ground >= 5) "我回來了" else "已經回來了，直接結束", { phase = "say"; SoundFx.play(Cue.SOFT) }, Modifier.fillMaxWidth(), kind = if (ground >= 5) ButtonKind.LEAF else ButtonKind.SOFT) }
                    else -> { Spacer(Modifier.weight(1f)); val min = ((System.currentTimeMillis() - t0) / 60_000L).toInt().coerceIn(1, 180); val id = t.id
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(p.surface).padding(18.dp)) { Heard(b.ask, { vm.act("和${t.call}待了 $min 分鐘", "companion") { logForcing(id, b.id, min, "") }; onClose() }) { k, s -> vm.act("和${t.call}待了 $min 分鐘", "companion") { save(RecordEntity(TimeUtil.newId("tu"), REPLY, b.name, s.ifBlank { "${b.name}：${BondBook.CLEAR.first { it.first == k }.second}" }, tag = k, at = TimeUtil.nowIso())); logForcing(id, b.id, min, "") }; onClose() } }; Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
