// File: app/src/main/java/app/everley/lifaos/ui/screens/timers/SubjectPick.kt
package app.everley.lifaos.ui.screens.timers

import app.everley.lifaos.ui.i18n.cut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.BountyStage
import app.everley.lifaos.data.local.entity.QuestStatus
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.repository.Ac
import app.everley.lifaos.data.repository.Subject
import app.everley.lifaos.data.repository.real
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

/** 計時之前選一件事：今天的課、手上的委託、大目標、今天的任務，或只是一種事。選了什麼，技能、工時、出席和 Boss 就記到哪裡。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectPick(vm: LifaViewModel, now: String, onPick: (Subject?) -> Unit) {
    val d = TimeUtil.today(); val me = Ac.me(vm.recs(Ac.ME)); val classes = Ac.day(d, me, vm.recs(Ac.SWAP), vm.recs(Ac.SICK).any { it.id == "acs_$d" }).map { Subject.course(it.course) }.distinctBy { it.key }
    val jobs = vm.rows("bounties") { it.bountyDao().observeAll() }.filter { it.real && it.sealedAt.isBlank() && it.stage != BountyStage.POSTED }.take(6).map { Subject.job(it) }
    val goals = vm.recs(Rec.GOAL).filter { it.state != "done" && it.state != "off" }.take(3).map { Subject("on:goal:${it.id}", it.title, "target", "sk_manifest", listOf("manifest"), "大目標", 50 to 10) }
    val quests by vm.quests.collectAsStateWithLifecycle(); val locks by vm.locks.collectAsStateWithLifecycle()
    val todo = quests.filter { it.status == QuestStatus.OPEN && it.id !in locks && !it.hidden && it.durationMin >= 15 }.sortedBy { if (it.id == now) 0 else 1 }.take(5).map { Subject(it.id, it.title, "flag", it.skillId, emptyList(), "任務") }
    Column(Modifier.padding(top = 4.dp)) {
        (classes + jobs + goals + Subject.basic + todo).groupBy { it.group }.forEach { (g, l) ->
            Hint(g, Modifier.padding(top = 8.dp, bottom = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { l.forEach { s -> Chip(s.zh.cut(16), s.key == now, { onPick(if (s.key == now) null else s) }, icon = s.icon) } }
        }
        Text(if (now.isBlank()) "沒選也可以，只記專注的時間。" else "技能、工時和 Boss 都會記到這件事。", style = MaterialTheme.typography.bodySmall, color = LifaTheme.colors.ink2, modifier = Modifier.padding(top = 10.dp))
    }
}
