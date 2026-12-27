// File: app/src/main/java/app/everley/lifaos/ui/screens/care/OneThing.kt
package app.everley.lifaos.ui.screens.care

import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.QuestStatus
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.dayDone
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.HoldPopups
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.rememberLoop
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 一分鐘就能做完、躺著也行的小事；任務庫裡沒有適合的時候用。 */
private val TINY = listOf("喝三口水", "把窗戶或簾子打開一點點", "換一個舒服的姿勢", "用濕紙巾擦擦臉", "把一個杯子放回水槽", "深呼吸三次，吐氣長一點", "摸一下 Momo 或 Lingo", "把手機亮度調低", "吃一口東西", "換掉身上最不舒服的那件", "把腳放到涼的地方", "跟自己說一句：我在")

/** 低電量首頁：一句話、一件一分鐘的事、一個「今天先這樣」。 */
@Composable
fun OneThingCard(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val quests by vm.quests.collectAsStateWithLifecycle()
    val locks by vm.locks.collectAsStateWithLifecycle()
    val days = vm.rows("rec_daydone") { it.recordDao().observeKind(Rec.DAYDONE) }
    val night = TimeUtil.nightDay().toString()
    val over = days.any { it.tag == night }
    var skip by rememberSaveable { mutableIntStateOf(0) }
    var start by remember { mutableStateOf(false) }
    var rest by remember { mutableStateOf(false) }
    val pool = remember(quests, locks) { GameMath.recommended(quests.filter { it.id !in locks && !it.hidden && it.durationMin <= 5 && it.status == QuestStatus.OPEN }, EnergyMode.LOW, 12) }
    val n = pool.size + TINY.size
    val at = ((TimeUtil.today().toEpochDay() * 5 + skip) % n).toInt()
    // 先給任務庫裡的，換幾次之後混進不用打勾的小事
    val quest = if (skip % 3 != 2 && pool.isNotEmpty()) pool[skip % pool.size] else null
    val title = quest?.title ?: TINY[at % TINY.size]
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 44.dp, topEnd = 38.dp, bottomEnd = 46.dp, bottomStart = 40.dp)).background(p.surface).padding(horizontal = 22.dp, vertical = 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (over) {
            LifaIcon("moon", null, size = 64.dp)
            Text("今天已經過完了", style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(top = 12.dp))
            Text("其他的事，明天的你會接手。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 6.dp))
            NookButton("看看那盞燈", { rest = true }, Modifier.padding(top = 16.dp), kind = ButtonKind.SOFT, icon = "lamp")
        } else {
            Text("只做這一件就好", style = MaterialTheme.typography.labelLarge, color = p.ink2)
            Text(title, style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 36.sp), color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp, bottom = 20.dp))
            HoldStart(150.dp) { start = true }
            Text("按住三秒開始", style = MaterialTheme.typography.labelMedium, color = p.ink3, modifier = Modifier.padding(top = 10.dp))
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NookButton("換一件", { skip++ }, kind = ButtonKind.GHOST, icon = "refresh")
                NookButton("做完了", { if (quest != null) vm.completeQuest(quest.id) else { SoundFx.play(Cue.STAMP); LifaMessenger.banner("做到了，這樣就夠", "今天", "check") }; skip++ }, kind = ButtonKind.SOFT, icon = "check")
            }
            NookButton("今天先這樣", { rest = true }, Modifier.fillMaxWidth().padding(top = 16.dp), kind = ButtonKind.INDIGO, icon = "moon")
        }
    }
    if (start) StartStage(title, { start = false }) { start = false; if (quest != null) vm.completeQuest(quest.id) else LifaMessenger.banner("做到了，這樣就夠", "今天", "check"); skip++ }
    if (rest) DayDoneStage(vm, over) { rest = false }
}

/** 按住三秒的大按鈕：外圈慢慢填滿，放手就取消。讀螢幕時點兩下也能開始。 */
@Composable
fun HoldStart(size: Dp, modifier: Modifier = Modifier, label: String = "開始", onStart: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val fill = remember { Animatable(0f) }
    val breathe = rememberLoop(0f, 1f, 1900)
    Box(
        modifier.size(size).semantics { contentDescription = "按住三秒開始"; onClick { onStart(); true } }
            // 用手把或鍵盤的時候，選到它按一下就開始
            .onKeyEvent { e -> if (e.type == KeyEventType.KeyUp && (e.key == Key.DirectionCenter || e.key == Key.Enter)) { onStart(); true } else false }.focusable()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    var done = false
                    val job: Job = scope.launch {
                        Haptics.tap(ctx)
                        launch { repeat(5) { delay(600); Haptics.tick(ctx) } }
                        // 用真的時間數三秒。手機把動畫關掉的時候也要按滿，不會一碰就開始
                        val ms = ((1f - fill.value) * 3000).toInt()
                        launch { fill.animateTo(1f, tween(ms, easing = LinearEasing)) }
                        delay(ms.toLong())
                        done = true
                        Haptics.success(ctx); SoundFx.play(Cue.GLOW)
                        onStart()
                        // 外圈歸零；不然下一次只是滑過去碰到，就會馬上開始
                        fill.snapTo(0f)
                    }
                    waitForUpOrCancellation()
                    if (!done) { job.cancel(); scope.launch { fill.animateTo(0f, spring(stiffness = Spring.StiffnessLow)) } }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val s = 12.dp.toPx()
            drawCircle(p.mix(p.star, 0.3f), this.size.minDimension / 2 * (0.93f + 0.07f * breathe.value))
            drawCircle(p.star, this.size.minDimension / 2 - s * 1.4f)
            drawArc(p.leaf, -90f, 360f * fill.value, false, androidx.compose.ui.geometry.Offset(s, s), androidx.compose.ui.geometry.Size(this.size.width - 2 * s, this.size.height - 2 * s), style = Stroke(s, cap = StrokeCap.Round))
        }
        Text(label, style = MaterialTheme.typography.headlineMedium, color = p.onStar, modifier = Modifier.graphicsLayer { val k = 1f + 0.08f * fill.value; scaleX = k; scaleY = k })
    }
}

/** 5、4、3、2、1，然後兩分鐘。時間到就停，不追問要不要繼續。 */
@Composable
fun StartStage(title: String, onClose: () -> Unit, onDone: () -> Unit) {
    HoldPopups()
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    var n by rememberSaveable { mutableIntStateOf(5) }
    var endAt by rememberSaveable { mutableLongStateOf(0L) }
    var left by remember { mutableLongStateOf(120_000L) }
    val pop = remember { Animatable(1f) }
    val motion = LifaTheme.motion.enabled
    LaunchedEffect(Unit) {
        while (n > 0) {
            SoundFx.play(Cue.TURN); Haptics.stamp(ctx)
            if (motion) { pop.snapTo(0.4f); pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 700f)) }
            delay(560); n--
        }
        if (endAt == 0L) { endAt = System.currentTimeMillis() + 120_000; SoundFx.play(Cue.CLOCK) }
        while (true) { left = endAt - System.currentTimeMillis(); if (left <= 0) break; delay(200) }
        SoundFx.play(Cue.R_TIMER); Haptics.success(ctx)
    }
    val view = LocalView.current
    androidx.compose.runtime.DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        app.everley.lifaos.ui.components.BarsTone(p.isDark && n <= 0)
        Column(Modifier.fillMaxSize().background(if (n > 0) p.star else p.paper).statusBarsPadding().navigationBarsPadding().padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (n > 0) {
                Text("$n", fontFamily = Fredoka, fontSize = 190.sp, color = p.onStar, modifier = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value })
                Text("不用想，數完就動", style = MaterialTheme.typography.titleLarge, color = p.onStar)
            } else {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = p.ink, textAlign = TextAlign.Center)
                Spacer(Modifier.height(26.dp))
                val over = left <= 0
                app.everley.lifaos.ui.components.RingProgress(if (over) 1f else 1f - left / 120_000f, Modifier.size(236.dp), color = if (over) p.leaf else p.mint, stroke = 16.dp) {
                    if (over) LifaIcon("check", null, size = 84.dp) else Text(TimeUtil.mmss(left + 999), style = MaterialTheme.typography.displaySmall.copy(fontFamily = Fredoka), color = p.ink)
                }
                Text(if (over) "兩分鐘到了。停在這裡也算完成。" else "只要兩分鐘，做多少都算。", style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 22.dp), textAlign = TextAlign.Center)
                NookButton(if (over) "蓋章" else "做完了", onDone, Modifier.fillMaxWidth().padding(top = 24.dp), kind = ButtonKind.LEAF, icon = "stamp", big = true)
                NookButton("先收起來", onClose, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST)
            }
        }
    }
}

private val REST_LINES = listOf("燈留著。你可以不用回頭看今天。", "杯子我洗。你先去躺。", "今天的你已經走到這裡了。這裡就是終點，不用再走。", "門鎖好了，窗也關了。明天的事放在門外。", "沒做完的東西不會生氣。它們只是東西。", "毯子的角我拉平了。晚安。")

/** 今天先這樣：一盞燈、一句話，這一天就算過完了。 */
@Composable
fun DayDoneStage(vm: LifaViewModel, already: Boolean, onClose: () -> Unit) {
    HoldPopups()
    val line = remember { REST_LINES[(TimeUtil.today().toEpochDay() % REST_LINES.size).toInt()] }
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) { SoundFx.play(Cue.DAY_END); if (!already) vm.act("今天先這樣", "moon") { dayDone() }; fade.animateTo(1f, tween(1400)) }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        app.everley.lifaos.ui.components.BarsTone(true)
        Box(Modifier.fillMaxSize().background(Color(0xFF2E2A45)).clickable(role = Role.Button, onClick = onClose)) {
            Pic("art:lamp_only", Modifier.align(Alignment.Center).size(320.dp).clip(CircleShape).graphicsLayer { alpha = fade.value }, edge = 820, background = Color.Transparent)
            Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 34.dp, vertical = 54.dp).graphicsLayer { alpha = fade.value }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("今天過完了", style = MaterialTheme.typography.headlineMedium, color = Color(0xFFFFE9B8))
                Text(line, style = MaterialTheme.typography.bodyLarge, color = Color(0xFFEDE6FF), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
                Text("點一下畫面，回到首頁", style = MaterialTheme.typography.labelSmall, color = Color(0x99EDE6FF), modifier = Modifier.padding(top = 26.dp))
            }
        }
    }
}

/** 高能量小燈：看到幾個跡象就問一句，三天最多一次，答不要也沒關係。 */
@Composable
fun LampCard(signs: List<String>, onLock: () -> Unit, onNo: () -> Unit) {
    val p = LifaTheme.colors
    val glow = rememberLoop(0f, 1f, 1700)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(p.mix(p.orange, 0.2f)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center) { Box(Modifier.size(58.dp).graphicsLayer { alpha = 0.25f + 0.35f * glow.value }.clip(CircleShape).background(p.star)); LifaIcon("lamp", null, size = 42.dp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("我看到幾件事", style = MaterialTheme.typography.titleMedium, color = p.ink)
                signs.forEach { Text("・$it", style = MaterialTheme.typography.bodySmall, color = p.ink2) }
            }
        }
        Text("要不要先把冷靜鎖打開？想買的東西會多等三天，隨時可以關。", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(vertical = 10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("打開冷靜鎖", onLock, Modifier.weight(1f), kind = ButtonKind.PRIMARY, icon = "lock")
            NookButton("不用，我知道", onNo, Modifier.weight(1f), kind = ButtonKind.SOFT)
        }
    }
}
