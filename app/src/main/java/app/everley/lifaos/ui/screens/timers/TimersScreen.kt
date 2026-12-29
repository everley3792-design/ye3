// File: app/src/main/java/app/everley/lifaos/ui/screens/timers/TimersScreen.kt
package app.everley.lifaos.ui.screens.timers

import app.everley.lifaos.ui.i18n.cut
import app.everley.lifaos.ui.components.LifaIcon
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.NoisePlayer
import app.everley.lifaos.data.local.entity.TimerPresetEntity
import app.everley.lifaos.data.preferences.NoiseKind
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.BigNumber
import app.everley.lifaos.ui.components.BreathingHalo
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.RingProgress
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.Stepper
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.data.repository.deskStart
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rememberNow
import app.everley.lifaos.ui.theme.calmer
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import app.everley.lifaos.worker.TimerSnapshot

/**
 * 計時器：5 分鐘起步鐘（只要開始就好）、番茄鐘（專注打 Boss、累積技能）、
 * 生活計時（泡麵、曬衣服……）與白噪音。鎖定畫面的通知列也能暫停與完成。
 */
@Composable
fun TimersScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val snap by vm.timer.collectAsStateWithLifecycle()
    val presets by vm.presets.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val noise by NoisePlayer.playing.collectAsStateWithLifecycle()
    val last = remember(snap.active) { app.everley.lifaos.worker.TimerController.last(vm.getApplication()) }
    var work by rememberSaveable { mutableIntStateOf(last?.work ?: 25) }
    var rest by rememberSaveable { mutableIntStateOf(last?.rest ?: 5) }
    var rounds by rememberSaveable { mutableIntStateOf(last?.rounds ?: 2) }
    var bind by rememberSaveable(scope.sub) { mutableStateOf(scope.sub) }; var label by rememberSaveable(scope.sub) { mutableStateOf(app.everley.lifaos.data.repository.Subject.plain(scope.sub)?.zh.orEmpty()) }
    var goal by rememberSaveable { mutableStateOf("") }; var treat by rememberSaveable { mutableStateOf("") }; var tune by rememberSaveable { mutableStateOf(false) }
    val quests by vm.quests.collectAsStateWithLifecycle()
    val locks by vm.locks.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<TimerPresetEntity?>(null) }
    var creating by remember { mutableStateOf(false) }

    ScreenList {
        if (snap.active) { item { ActiveTimerCard(vm, snap) }; if (snap.kind == TimerSnapshot.KIND_POMODORO || snap.kind == TimerSnapshot.KIND_STARTER) item(key = "paper") { if (snap.phase == TimerSnapshot.PHASE_BREAK) RestCard(snap.round) else DeskPaper(vm, snap.questId, snap.label) } }
        else {
            item(key = "after") { AfterCard(vm) }
            last?.let { l ->
                item(key = "again") {
                    // 上次那一組排第一顆；綁過的任務還沒做完的話一起接回去
                    val q = quests.firstOrNull { it.id == l.quest && it.status == app.everley.lifaos.data.local.entity.QuestStatus.OPEN }
                    LifaCard(accent = p.mint) {
                        Text(l.label.ifBlank { q?.title ?: "和上次一樣" }, style = MaterialTheme.typography.titleLarge, color = p.ink)
                        Text("專注 ${l.work} 分" + (if (l.rest > 0) "，休息 ${l.rest} 分" else "") + if (l.rounds > 1) "，${l.rounds} 輪" else "", style = MaterialTheme.typography.bodyMedium, color = p.ink2)
                        NookButton("開始", { vm.startPomodoro(l.work, l.rest, l.rounds, q?.id ?: l.quest.takeIf { it.startsWith(app.everley.lifaos.data.repository.Subject.ON) }.orEmpty(), l.label) }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "play", big = true)
                    }
                }
            }
            item { StarterCard { vm.startStarter(bind, label) } }
        }

        if (!snap.active) {
            item { SectionHeader("番茄鐘") }
            item {
                LifaCard {
                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        app.everley.lifaos.ui.components.RingProgress(0.25f, Modifier.size(200.dp), color = p.mint, stroke = 14.dp) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("%d:00".format(work), style = MaterialTheme.typography.displayMedium.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka), color = p.ink)
                                Text("專注一下下", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(50)).background(p.mix(p.ink, if (p.isDark) 0.2f else 0.08f)).padding(5.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        listOf(25 to 5, 45 to 15, 50 to 10).forEach { (w, r) ->
                            val on = !tune && work == w && rest == r
                            Text(
                                "$w/$r", style = MaterialTheme.typography.labelLarge, color = if (on) p.surface else p.ink2, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(50)).background(if (on) p.ink else androidx.compose.ui.graphics.Color.Transparent)
                                    .clickable { work = w; rest = r; tune = false }.padding(vertical = 10.dp),
                            )
                        }
                        Text("自己調", style = MaterialTheme.typography.labelLarge, color = if (tune) p.surface else p.ink2, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.weight(1f).clip(RoundedCornerShape(50)).background(if (tune) p.ink else androidx.compose.ui.graphics.Color.Transparent).clickable { tune = !tune }.padding(vertical = 10.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    if (tune) { Stepper(work, { work = it }, Modifier.fillMaxWidth(), min = 5, max = 90, step = 5, label = "專注（分鐘）")
                    Spacer(Modifier.height(6.dp))
                    Stepper(rest, { rest = it }, Modifier.fillMaxWidth(), min = 0, max = 30, step = 1, label = "休息（分鐘）")
                    Spacer(Modifier.height(6.dp))
                    Stepper(rounds, { rounds = it }, Modifier.fillMaxWidth(), min = 1, max = 8, step = 1, label = "循環數") }
                    WarmRow(goal)
                    GoalField(vm, bind, label, goal) { goal = it }
                    if (goal.isNotBlank()) app.everley.lifaos.ui.screens.tea.TeaField(treat, { treat = it.take(40) }, "做完要玩什麼當獎勵（可以空著）", Modifier.fillMaxWidth().padding(top = 8.dp), background = p.surface2)
                    Text("這段時間要記到哪裡", style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.padding(top = 14.dp))
                    SubjectPick(vm, bind) { x -> bind = x?.key.orEmpty(); label = x?.zh.orEmpty(); if (x != null) { work = x.focus.first; rest = x.focus.second } }
                    NookButton("開始專注", { val g = goal; val t = treat; vm.exec { deskStart(bind, label, g, t) }; goal = ""; treat = ""; vm.startPomodoro(work, rest, rounds, bind, label) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "play", big = true)
                }
            }
        }

        if (!snap.active) { item(key = "slip") { SlipTip(vm) }; item(key = "tiny") { ListRow("小籤筒", subtitle = "開工前抽一張暖身", icon = "jar", onClick = { scope.open("tiny/f") }) } }
        item { SectionHeader("常用計時") { NookButton("新增", { creating = true }, kind = ButtonKind.GHOST, icon = "plus") } }
        val lifeCards = presets.filter { it.kind != "pomodoro" }
        if (lifeCards.isNotEmpty()) item { LifeTimerGrid(vm, lifeCards) { editing = it } }
        presets.filter { it.kind == "pomodoro" }.forEach { pr ->
            item(key = pr.id) {
                ListRow(
                    pr.name,
                    subtitle = if (pr.kind == "pomodoro") "番茄鐘 ${pr.workMin}+${pr.breakMin} 分 × ${pr.rounds}" else "生活計時 ${pr.workMin} 分鐘",
                    icon = pr.icon, iconTint = hexColor(pr.colorHex).calmer(),
                    onClick = { editing = pr },
                    trailing = { IconCircleButton("play", "開始 ${pr.name}", { vm.startPreset(pr) }, background = p.mint, tint = p.onMint, size = 44.dp) },
                )
            }
        }

        item { SectionHeader("白噪音") }
        item {
            Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NoiseKind.entries.forEach { n ->
                    val on = noise == n
                    PillToggle(n.label, on, { vm.setNoise(n) }, icon = when (n) {
                        NoiseKind.OFF -> "mute"; NoiseKind.RAIN -> "rain"; NoiseKind.BREEZE -> "wind"; NoiseKind.STREAM -> "drop"
                        NoiseKind.FOREST -> "tree"; NoiseKind.FIRE -> "flame"; NoiseKind.BROWN -> "cloud"
                    })
                }
            }
        }
        if (prefs.lowStim) item { Text("低刺激模式中：計時器不會跑動畫，只保留數字。", style = MaterialTheme.typography.bodySmall, color = p.ink3) }
    }

    if (creating || editing != null) PresetEditor(vm, editing) { creating = false; editing = null }
}

@Composable
private fun ActiveTimerCard(vm: LifaViewModel, snap: TimerSnapshot) {
    val p = LifaTheme.colors
    val now = rememberNow(snap.running, 500)
    val left = snap.leftMs(now)
    val isBreak = snap.phase == TimerSnapshot.PHASE_BREAK
    val color = if (isBreak) p.sprout else p.ice
    LifaCard(accent = color) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(snap.title(), style = MaterialTheme.typography.titleLarge, color = p.ink)
            Text(snap.subtitle(), style = MaterialTheme.typography.bodySmall, color = p.ink2)
            Spacer(Modifier.height(12.dp))
            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                if (isBreak && snap.running) BreathingHalo(color = color, size = 230.dp, showText = false)
                RingProgress(snap.progress(now), Modifier.widthIn(max = 220.dp).fillMaxWidth(0.7f), color = color, stroke = 14.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BigNumber(TimeUtil.mmss(left))
                        Text(if (!snap.running) "暫停中" else if (isBreak) "休息一下" else "專注中", style = MaterialTheme.typography.labelLarge, color = p.ink2)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (snap.running) NookButton("暫停", { vm.pauseTimer() }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "pause")
                else NookButton("繼續", { vm.resumeTimer() }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "play")
                NookButton(if (snap.kind == TimerSnapshot.KIND_STARTER) "我開始了！" else "完成", { vm.completeTimer() }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check")
            }
            Spacer(Modifier.height(8.dp))
            if (snap.kind == TimerSnapshot.KIND_POMODORO) NookButton("跳過這段", { vm.skipTimer() }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "chev", small = true)
            NookButton("先放下", { vm.stopTimer() }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "stop")
            Text("提早結束也會記下已經專注的分鐘。", style = MaterialTheme.typography.bodySmall, color = p.ink3, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun PresetEditor(vm: LifaViewModel, pr: TimerPresetEntity?, onClose: () -> Unit) {
    val base = pr ?: TimerPresetEntity(id = TimeUtil.newId("tp"), name = "")
    CrudSheet(
        title = if (pr == null) "新增常用計時" else "編輯常用計時",
        fields = listOf(
            FieldSpec.Text("name", "名稱", required = true, placeholder = "例如：泡麵、曬衣服、畫圖衝刺"),
            FieldSpec.Pick("kind", "種類", listOf(Option("life", "生活計時"), Option("pomodoro", "番茄鐘"))),
            FieldSpec.Number("workMin", "分鐘數（番茄鐘＝專注）", min = 1.0, max = 600.0),
            FieldSpec.Number("breakMin", "休息分鐘（番茄鐘）", max = 60.0),
            FieldSpec.Number("rounds", "輪數（番茄鐘）", min = 1.0, max = 12.0),
            FieldSpec.Pick("icon", "圖示", Opts.icons),
            FieldSpec.ColorPick("colorHex", "顏色"),
        ),
        initial = mapOf("name" to base.name, "kind" to base.kind, "workMin" to base.workMin, "breakMin" to base.breakMin, "rounds" to base.rounds, "icon" to base.icon, "colorHex" to base.colorHex),
        onDismiss = onClose, icon = "timer", isNew = pr == null,
        onSave = { v ->
            vm.save(base.copy(name = v.str("name").trim(), kind = v.str("kind").ifBlank { "life" }, workMin = v.int("workMin").coerceAtLeast(1), breakMin = v.int("breakMin"), rounds = v.int("rounds").coerceAtLeast(1), icon = v.str("icon").ifBlank { "timer" }, colorHex = v.str("colorHex").ifBlank { base.colorHex }), v.str("name").trim())
            null
        },
        onDelete = pr?.let { { vm.delete(it) } },
    )
}


/** 生活計時卡：泡麵、曬衣服、SATS……每張各自倒數，可以同時跑好幾張；時間到會發通知。 */
@Composable
private fun LifeTimerGrid(vm: LifaViewModel, cards: List<TimerPresetEntity>, onEdit: (TimerPresetEntity) -> Unit) {
    val p = LifaTheme.colors
    val anyRunning = cards.any { it.endAtMs > 0 }
    val now = rememberNow(anyRunning, 1000)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("生活計時卡（可以同時跑好幾張）", style = MaterialTheme.typography.labelLarge, color = p.ink2)
        cards.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { t ->
                    val c = hexColor(t.colorHex).calmer()
                    val running = t.endAtMs > 0
                    val paused = t.pausedLeftMs >= 0
                    val total = t.workMin * 60_000L
                    val left = when { running -> (t.endAtMs - now).coerceAtLeast(0); paused -> t.pausedLeftMs; else -> total }
                    LifaCard(Modifier.weight(1f), accent = if (running) c else null, onClick = { onEdit(t) }) {
                        Text(t.name, style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(TimeUtil.mmss(left), style = MaterialTheme.typography.headlineSmall, color = if (running) p.inkOf(c) else p.ink)
                        app.everley.lifaos.ui.components.LifaProgressBar(if (total <= 0) 0f else 1f - left.toFloat() / total, color = c, height = 6.dp)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (running) IconCircleButton("pause", "暫停 ${t.name}", { vm.lifeTimer(t.id, "pause") }, size = 40.dp, background = p.surface)
                            else IconCircleButton("play", "開始 ${t.name}", { vm.lifeTimer(t.id, "start") }, size = 40.dp, background = p.mint, tint = p.onMint)
                            if (running || paused) IconCircleButton("refresh", "重設 ${t.name}", { vm.lifeTimer(t.id, "reset") }, size = 40.dp, background = p.surface)
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** 起步鐘（網頁版 .starter-btn）：星黃色卡片中間一顆會呼吸的大黃按鈕。 */
@Composable
private fun StarterCard(onStart: () -> Unit) {
    val p = LifaTheme.colors
    val motion = LifaTheme.motion
    val br = app.everley.lifaos.ui.components.rememberLoop(1f, 1.04f, 1600, rest = 1f)
    LifaCard(accent = p.star) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("起步鐘", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp), color = p.ink2)
            Box(Modifier.padding(vertical = 18.dp).size(212.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(212.dp).graphicsLayer { scaleX = br.value; scaleY = br.value }.clip(CircleShape).background(p.star.copy(alpha = 0.14f)))
                Box(Modifier.size(184.dp).graphicsLayer { scaleX = br.value; scaleY = br.value }.clip(CircleShape).background(p.star.copy(alpha = 0.30f)))
                Column(
                    Modifier.size(160.dp).graphicsLayer { scaleX = br.value; scaleY = br.value }.clip(CircleShape).background(p.star).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onStart),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    LifaIcon("bolt", null, size = 26.dp, tint = p.onStar)
                    Text("5", style = MaterialTheme.typography.displayMedium.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka), color = p.onStar)
                    Text("分鐘啟動鐘", style = MaterialTheme.typography.labelLarge, color = p.onStar)
                }
            }
            Text("只要開始 5 分鐘，時間到想停就停，開始本身就值得獎勵。", style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = p.ink2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}
