// File: app/src/main/java/app/everley/lifaos/ui/screens/quests/BossAllies.kt
package app.everley.lifaos.ui.screens.quests

import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.BossEntity
import app.everley.lifaos.data.local.entity.BossUnit
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.repository.allyFold
import app.everley.lifaos.data.repository.allyFoldDone
import app.everley.lifaos.data.repository.allyGuard
import app.everley.lifaos.data.repository.allyOf
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.RewardPopup
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.rememberLoop
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor

/** 共鬥：霖蘅把第一步折小，摩爾國王派大臣站崗，兩邊都是一天幫一次。「換我站前面」是你自己的招式，什麼時候都能用。 */
@Composable
fun AllyRow(vm: LifaViewModel, b: BossEntity) {
    val p = LifaTheme.colors
    val recs = vm.rows("rec_ally") { it.recordDao().observeKind(Rec.ALLY) }
    val a = allyOf(recs.firstOrNull { it.refId == b.id })
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (a.tiny.isNotBlank()) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.mix(hexColor("#7CCABB"), 0.24f)).padding(14.dp)) {
            Text("霖蘅把第一步折成這麼小", style = MaterialTheme.typography.labelMedium, color = p.ink2)
            Text(a.tiny, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 2.dp))
            if (a.tinyDone) TagChip("做過了，今天可以停在這裡", Modifier.padding(top = 8.dp), icon = "check", accent = p.leaf)
            else Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("做了", {
                    vm.exec {
                        val (g, hit) = allyFoldDone(b.id) ?: return@exec
                        if (hit?.defeated != true) SoundFx.play(if (hit?.crit == true) Cue.HIT_BIG else Cue.HIT)
                        if (hit?.defeated == true) vm.popup(RewardPopup("擊敗「${b.name}」！", "最後一下是折小的那一步。", "crown", "#FFB84D", g, "共鬥", Cue.BOSS_DOWN))
                        else LifaMessenger.banner(if (hit != null) "${b.name}受到 ${hit.damage} 點傷害" else g.lines().take(2).joinToString("、"), "霖蘅", "fan")
                    }
                }, kind = ButtonKind.LEAF, icon = "check", small = true)
                NookButton("換一種折法", { vm.exec { allyFold(b.id) } }, kind = ButtonKind.SOFT, icon = "refresh", small = true)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Ally("霖蘅", "折一小角", if (a.rainneUsed) "今天折過了" else "把第一步變小", "fan", "#7CCABB", !a.rainneUsed, Modifier.weight(1f)) { vm.exec { allyFold(b.id)?.let { SoundFx.play(Cue.ALLY) } } }
            Ally("摩爾國王", "派大臣站崗", if (a.kingUsed) "大臣站好了" else if (b.unit == BossUnit.STEPS) "挑最短的一步" else "守一晚，下次更痛", "mushroom", "#F2A07E", !a.kingUsed, Modifier.weight(1f)) {
                vm.exec { allyGuard(b.id)?.let { t -> SoundFx.play(Cue.ALLY); LifaMessenger.say(t, who = "摩爾國王") } }
            }
        }
        NookButton("換我站前面，先五分鐘", {
            SoundFx.play(Cue.ALLY)
            if (b.unit == BossUnit.MINUTES) vm.exec { setTargetBoss(b.id) }
            vm.startStarter()
            LifaMessenger.banner("五分鐘，站著就算數。要停隨時可以停。", "起步鐘", "bolt")
        }, Modifier.fillMaxWidth(), kind = ButtonKind.STAR, icon = "shield", cue = Cue.ALLY)
    }
}

@Composable
private fun Ally(name: String, move: String, note: String, icon: String, hex: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LifaTheme.colors
    val c = hexColor(hex)
    Row(modifier.clip(RoundedCornerShape(24.dp)).background(p.mix(c, if (on) 0.34f else 0.12f)).clickable(enabled = on, role = Role.Button, onClick = onClick).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(p.surface), contentAlignment = Alignment.Center) { LifaIcon(icon, null, size = 24.dp) }
        Spacer(Modifier.width(8.dp))
        Column { Text(name, style = MaterialTheme.typography.labelSmall, color = p.ink2); Text(move, style = MaterialTheme.typography.titleSmall, color = p.ink); Text(note, style = MaterialTheme.typography.labelSmall, color = p.ink2) }
    }
}

/** 休息之路：按下「今天先這樣」就前進一格。每七格一枚印章，路走不完也沒關係，它會自己接下去。 */
@Composable
fun RestRoad(steps: Int, onHome: () -> Unit) {
    val p = LifaTheme.colors
    val glow = rememberLoop(0.6f, 1f, 1600, rest = 1f)
    LifaCard(accent = p.indigo) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text("休息之路", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("在低電量的首頁按「今天先這樣」，就往前一格。") }
            Text("$steps 格", style = MaterialTheme.typography.titleLarge, color = p.ink)
        }
        val base = (steps / 21) * 21
        (0 until 3).forEach { r ->
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                (0 until 7).map { if (r % 2 == 0) it else 6 - it }.forEach { k ->
                    val n = base + r * 7 + k + 1
                    val done = n <= steps
                    val here = n == steps + 1
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).graphicsLayer { if (here) { scaleX = 0.92f + 0.08f * glow.value; scaleY = scaleX } }.clip(RoundedCornerShape(40)).background(if (done) p.mix(p.indigo, 0.5f) else if (here) p.sel else p.surface2),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (n % 7 == 0) LifaIcon("seal", null, size = 22.dp, tint = if (done) p.ink else p.ink3) else if (done) LifaIcon("moon", null, size = 18.dp) else Text("$n", style = MaterialTheme.typography.labelSmall, color = p.ink3)
                    }
                }
            }
        }
        LifaProgressBar((steps % 7) / 7f, Modifier.padding(top = 12.dp), color = p.indigo, height = 8.dp)
        Hint("再 ${7 - steps % 7} 格是下一枚印章。沒有期限，也不會倒退。", Modifier.padding(top = 6.dp))
        NookButton("回首頁", onHome, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "home")
    }
}
