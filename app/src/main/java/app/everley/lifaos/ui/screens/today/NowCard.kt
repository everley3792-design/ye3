// File: app/src/main/java/app/everley/lifaos/ui/screens/today/NowCard.kt
package app.everley.lifaos.ui.screens.today

import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.data.repository.dayOff
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.Rhythm
import app.everley.lifaos.data.repository.Ac
import app.everley.lifaos.data.repository.Brain
import app.everley.lifaos.data.repository.Ry
import app.everley.lifaos.data.repository.RyPlan
import app.everley.lifaos.data.repository.kitSet
import app.everley.lifaos.data.repository.St
import app.everley.lifaos.data.repository.Subject
import app.everley.lifaos.data.repository.stageSet
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.ui.components.ToggleRow
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.minToHm
import app.everley.lifaos.ui.screens.common.rememberMinute
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor

private fun tint(kind: String): Color = hexColor(when (kind) { "work" -> "#D98F3E"; "class" -> "#6FAE9C"; "eat" -> "#F5A44C"; "care" -> "#4FCBD0"; else -> "#8B9DF2" })
private fun left(m: Int) = if (m >= 60) "${m / 60} 小時" + (if (m % 60 > 0) " ${m % 60} 分" else "") else "$m 分鐘"

@Composable
private fun blocks(vm: LifaViewModel): List<Rhythm.Block> {
    val prefs by vm.prefs.collectAsStateWithLifecycle(); val t = rememberMinute(); val d = t.toLocalDate(); val low = St.mode(prefs.energy) == St.Mode.LOW
    val ry = ryIn(vm); return remember(d, low, ry) { ry.blocks(d, low) }
}

/** 作息要看的紀錄，一次拿齊 */
@Composable
internal fun ryIn(vm: LifaViewModel): RyPlan.In {
    val meta = Ry.of(vm.recs("meta")); val days = vm.recs(RyPlan.DAY); val sets = vm.recs(RyPlan.SET); val me = Ac.me(vm.recs(Ac.ME)); val swaps = vm.recs(Ac.SWAP); val sick = vm.recs(Ac.SICK); val offs = vm.recs("dayoff")
    return remember(meta, days, sets, me, swaps, sick, offs) { RyPlan.In(meta, days, sets, me, swaps, (sick + offs).map { it.id }.toSet()) }
}

/** 現在做這一件：照作息看現在走到哪裡，一按就開始。空檔就說下一件是什麼、還有多久。 */
@Composable
fun NowCard(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors; val ry = Ry.of(vm.recs("meta")); if (!Ry.on(ry)) return
    val t = rememberMinute(); val m = t.hour * 60 + t.minute; val l = blocks(vm); val now = Rhythm.now(l, m); val next = Rhythm.next(l, m); var open by remember { mutableStateOf(false) }
    val c = tint(now?.kind ?: next?.kind ?: "rest")
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp)).background(p.mix(c, if (p.isDark) 0.34f else 0.24f)).clickable(role = Role.Button, onClickLabel = "看整天的作息") { SoundFx.play(Cue.OPEN); open = true }.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(20.dp)).background(p.surface), contentAlignment = Alignment.Center) { LifaIcon(now?.icon ?: "cup", null, size = 34.dp) }; Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (now != null) "現在，到 ${minToHm(now.to)}" else "現在是空檔", style = MaterialTheme.typography.labelLarge, color = p.ink2)
                Text(now?.zh ?: "休息一下，什麼都不用做", style = MaterialTheme.typography.titleLarge, color = p.ink); if (!now?.note.isNullOrBlank()) Hint(now!!.note)
            }
        }
        val f = now?.focus
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (now != null && f != null) NookButton("開始 ${f.first} 分鐘", { val key = Subject.ON + now.key; val rounds = ((now.to - m) / (f.first + f.second)).coerceIn(1, 4); vm.startPomodoro(f.first, f.second, rounds, key, now.zh); scope.open("timers") }, Modifier.weight(1.3f), kind = ButtonKind.LEAF, icon = "play")
            if (now != null && now.route.isNotBlank()) NookButton("去看看", { scope.open(now.route) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "chev")
        }
        if (next != null) Text("接下來 ${minToHm(next.from)}　${next.zh}" + if (now == null) "，還有 ${left(next.from - m)}" else "", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 10.dp))
    }
    if (open) RhythmSheet(scope, l, m) { open = false }
}

/** 整天的作息，還有現在是第幾階段。 */
@Composable
fun RhythmSheet(scope: AppScope, l: List<Rhythm.Block>, m: Int, onClose: () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val ry = Ry.of(vm.recs("meta")); val n = Ry.stage(ry); val s = Rhythm.stage(n); val b by Brain.now.collectAsStateWithLifecycle()
    val two = b.looks.takeLast(14); val move = Rhythm.move(n, Ry.days(ry), two.takeLast(7).mapNotNull { it.sleep }, two.count { it.energy == "LOW" || it.mood == "鬱期" }, b.heed != null)
    fun put(k: Int) { SoundFx.play(Cue.STAMP); vm.exec { stageSet(k) }; vm.reschedule() }
    TeaSheet(onClose) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("今天的作息", style = MaterialTheme.typography.headlineSmall, color = p.ink); Hint("${s.zh}：平日工作 ${s.hours} 小時、晚課 ${s.load} 節。${s.say}。")
            SegTabs(Rhythm.stages.map { ChipOption("${it.n}", "${it.hours} 小時＋${it.load} 節") }, "$n", { put(it.toInt()) }, Modifier.padding(top = 12.dp))
            if (move > 0) Row(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(22.dp)).background(p.mix(p.leaf, 0.24f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Text("這兩週睡得穩，也沒有太累。想的話可以往上一階。", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f)); NookButton("往上", { put(n + 1) }, kind = ButtonKind.LEAF, small = true) }
            if (move < 0) Row(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(22.dp)).background(p.mix(p.ice, 0.3f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Text("最近比較累，先退一階也很好，之後隨時能回來。", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f)); NookButton("退一階", { put(n - 1) }, kind = ButtonKind.SOFT, small = true) }
            val off = vm.recs("dayoff").any { it.id == "off_${app.everley.lifaos.util.TimeUtil.today()}" }
            NookButton(if (off) "取消請假，照原本的來" else "今天請假", { SoundFx.play(if (off) Cue.UNDO else Cue.MOON); vm.exec { dayOff(!off) }; vm.reschedule(); if (!off) LifaMessenger.banner("課、工作和小事都順延了，今天好好休息", "請假", "bed") }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = if (off) ButtonKind.STAR else ButtonKind.SOFT, icon = if (off) "sun" else "bed")
            val today = app.everley.lifaos.util.TimeUtil.today(); val input = ryIn(vm); val half = input.kit(today) == "half"; var edit by remember { mutableStateOf(false) }; if (edit) app.everley.lifaos.ui.screens.life.RhythmEdit(vm, today, input) { edit = false }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!off) NookButton(if (half) "恢復整天" else "今天減半", { SoundFx.play(if (half) Cue.UNDO else Cue.MOON); vm.exec { kitSet(today, if (half) "" else "half") }; vm.reschedule(); if (!half) LifaMessenger.banner("工作剩一半，課只上前兩節", "減半", "leaf") }, Modifier.weight(1f), kind = if (half) ButtonKind.STAR else ButtonKind.SOFT, icon = "leaf")
                NookButton("改作息", { edit = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "edit")
            }
            Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                l.forEach { x -> val on = m in x.from until x.to; val gone = x.to <= m
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(if (on) p.mix(p.star, 0.4f) else p.mix(tint(x.kind), if (gone) 0.06f else 0.16f)).clickable(role = Role.Button, enabled = x.route.isNotBlank()) { onClose(); scope.open(x.route) }.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(minToHm(x.from), style = MaterialTheme.typography.labelLarge, color = if (gone) p.ink3 else p.ink2, modifier = Modifier.width(50.dp)); LifaIcon(x.icon, null, size = 24.dp); Spacer(Modifier.width(10.dp))
                        Text(x.zh, style = MaterialTheme.typography.bodyLarge, color = if (gone) p.ink3 else p.ink, modifier = Modifier.weight(1f)); x.focus?.let { Text("${it.first}／${it.second}", style = MaterialTheme.typography.labelMedium, color = p.ink2) }
                    } }
            }
            ToggleRow("首頁顯示「現在做這一件」", Ry.on(ry), { v -> vm.save(ry.with("on" to if (v) "1" else "0", "stage" to "$n")) }, Modifier.padding(top = 10.dp), icon = "clock")
            Hint("週末不排工作和必修。低電量的日子，工作只留一件最小的，晚課只留第一節。", Modifier.padding(top = 6.dp))
        }
    }
}
