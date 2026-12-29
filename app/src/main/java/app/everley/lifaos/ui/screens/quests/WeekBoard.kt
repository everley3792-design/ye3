// File: app/src/main/java/app/everley/lifaos/ui/screens/quests/WeekBoard.kt
package app.everley.lifaos.ui.screens.quests

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.LifeSkillEntity
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor

@Composable
internal fun rememberWeekBoard(scope: AppScope): List<WeekRow> {
    val vm = scope.vm; val a = vm.recs(WEEKBOARD); val b = vm.recs(CLASSLOG); val c = vm.recs(Ac.WORK); val d = vm.recs(St.DAY); val e = vm.recs(Desk.DRAW); val f = vm.recs("bk_ch"); val g = vm.recs(St.POST); val h = vm.recs(Ac.LESSON)
    val l by produceState(emptyList<WeekRow>(), a, b, c, d, e, f, g, h) { value = vm.repo.weekBoard() }; return l
}

/** 這週的學院和工作：做了就會自己往前，滿一排蓋一個章。沒滿也只是換下一週。 */
@Composable
internal fun WeekBoardCard(scope: AppScope, l: List<WeekRow>) {
    val vm = scope.vm; val p = LifaTheme.colors; if (l.isEmpty()) return
    LifaCard(accent = p.mint) {
        Row(verticalAlignment = Alignment.CenterVertically) { Text("這週的學院和工作", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f)); TagChip("${l.count { it.got }}/${l.size}", icon = "stamp", accent = p.mint) }
        Hint("做了就會自己往前，沒滿也只是換下一週", Modifier.padding(top = 2.dp, bottom = 6.dp))
        l.forEach { x ->
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(if (x.got) p.mix(p.leaf, 0.24f) else p.surface).clickable(role = Role.Button, onClickLabel = "去做") { SoundFx.play(Cue.OPEN); scope.open(x.route) }.heightIn(min = 60.dp).padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                LifaIcon(x.icon, null, size = 30.dp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Row { Text(x.zh, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.weight(1f)); Text("${x.have.coerceAtMost(x.want)}/${x.want} ${x.unit}", style = MaterialTheme.typography.labelLarge, color = p.ink2) }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) { repeat(x.want) { i -> Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(if (i < x.have) p.leaf else p.line)) } } }
                if (x.got) LifaIcon("check", "蓋過章了", size = 24.dp, tint = p.leaf) else if (x.full) NookButton("蓋章", { vm.act("這週的${x.zh}", "stamp") { weekClaim(x.id) }; SoundFx.play(Cue.STAMP_BIG) }, kind = ButtonKind.LEAF, icon = "stamp", small = true) else LifaIcon("chev", null, size = 18.dp, tint = p.ink3)
            }
        }
    }
}

/** 養大這個技能的事：這學期的課和做得到的事，點了就去。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FeedRow(scope: AppScope, skill: String) {
    val p = LifaTheme.colors; val courses by produceState(emptyList<String>()) { value = scope.vm.repo.termCourses() }; val l = remember(courses, skill) { Echo.feeds(skill, courses) }; if (l.isEmpty()) return
    Text("做這些會長大", style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { l.take(9).forEach { (n, ic, to) -> Chip(n, false, { SoundFx.play(Cue.OPEN); scope.open(to) }, icon = ic) } }
}

/** 一小條：這門課、這份工作正在養哪個技能，現在幾級。 */
@Composable
internal fun SkillStrip(scope: AppScope, skill: String, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors; val vm = scope.vm; val s = vm.skills.collectAsState().value.firstOrNull { it.id == skill } ?: return; val rules by vm.rules.collectAsState(); val c = hexColor(s.colorHex)
    val part = if (s.level >= rules.skillMax) 1f else s.exp.toFloat() / GameMath.skillNeed(s.level, rules).coerceAtLeast(1)
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(p.surface).clickable(role = Role.Button, onClickLabel = "看技能") { SoundFx.play(Cue.OPEN); scope.open("skills/${s.id}") }.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        LifaIcon(s.icon, null, size = 26.dp, tint = p.inkOf(c)); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text("${s.name} Lv.${s.level}", style = MaterialTheme.typography.titleSmall, color = p.ink); LifaProgressBar(part, Modifier.padding(top = 5.dp), color = c, height = 7.dp) }; LifaIcon("chev", null, size = 18.dp, tint = p.ink3)
    }
}
