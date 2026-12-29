package app.everley.lifaos.ui.screens.academy

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.content.Academy
import app.everley.lifaos.data.content.StudySessionPlan
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.Ac
import app.everley.lifaos.data.repository.Rev
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.theme.LifaTheme
import java.time.LocalDate

/** On-demand planning: uses the real course records; no simulated completion or mandatory streaks. */
@Composable
internal fun StudySessionCard(
    today: LocalDate,
    lessons: List<RecordEntity>,
    scheduled: List<String>,
    low: Boolean,
    onReview: () -> Unit,
    onLesson: (String) -> Unit,
    onCourses: () -> Unit,
) {
    val p = LifaTheme.colors
    var mins by rememberSaveable(today, low) { mutableIntStateOf(if (low) 5 else 30) }
    val completed = remember(lessons) { Ac.done(lessons) }
    val due = remember(today, lessons) { lessons.count { it.state == "done" && Rev.at(it)?.let { at -> at <= today } == true && it.d("rvd") != today.toString() } }
    val next = remember(completed, scheduled) { scheduled.distinct().mapNotNull { id -> Academy.course(id) }.firstNotNullOfOrNull { c -> c.lessons.firstOrNull { it.id !in completed } } }
    val plan = remember(mins, due, next) { StudySessionPlan.blocks(mins, due > 0, next != null) }
    val labels = mapOf("recall" to cz("不看筆記回想", "Recall from memory"),"learn" to cz("讀一小節、看示例", "Study a worked example"),"apply" to cz("自己做一道題", "Try without help"),"practice" to cz("修正錯題", "Correct mistakes"),"preview" to cz("預習：找一個想懂的問題", "Preview one question"),"reflect" to cz("記下下次要補的地方", "Choose what to revisit"))
    LifaCard(accent = p.leaf) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(16.dp)).background(p.surface), contentAlignment = Alignment.Center) { LifaIcon("book", null, size = 30.dp, tint = p.inkOf(p.leaf)) }
            Column(Modifier.weight(1f)) {
                Text(cz("今天想讀多久？", "Make time to learn"), style = MaterialTheme.typography.titleLarge, color = p.ink)
                Text(cz("到期複習：$due 課", "Review due: $due lessons"), style = MaterialTheme.typography.bodyMedium, color = p.ink2)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(5, 15, 30, 45).forEach { m ->
                NookButton("$m 分", { mins = m }, Modifier.weight(1f), kind = if (m == mins) ButtonKind.LEAF else ButtonKind.SOFT, small = true)
            }
        }
        Spacer(Modifier.height(12.dp))
        plan.forEachIndexed { i, block ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(26.dp).clip(RoundedCornerShape(9.dp)).background(p.surface), contentAlignment = Alignment.Center) { Text("${i + 1}", color = p.ink2, style = MaterialTheme.typography.labelLarge) }
                Text(labels[block.kind].orEmpty(), Modifier.weight(1f).padding(start = 10.dp), color = p.ink, style = MaterialTheme.typography.bodyMedium)
                Text("${block.minutes} 分", color = p.ink2, style = MaterialTheme.typography.labelMedium)
            }
        }
        next?.let { Text(cz("接下來：${it.zh}", "Next: ${it.en}"), color = p.ink2, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp)) }
        Hint(cz("選一段就好。時間到了便可以停下，沒有完成也不必補做。", "One small block is enough. Stop when you need to."), Modifier.padding(top = 8.dp))
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (due > 0) NookButton(cz("先複習", "Review first"), onReview, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "cards")
            NookButton(cz(if (next != null) "打開下一課" else "選想學的課", if (next != null) "Open lesson" else "Choose a course"), { if (next != null) onLesson(next.id) else onCourses() }, Modifier.weight(1f), kind = if (due > 0) ButtonKind.SOFT else ButtonKind.LEAF, icon = "book")
        }
    }
}
