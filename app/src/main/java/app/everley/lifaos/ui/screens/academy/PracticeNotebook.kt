package app.everley.lifaos.ui.screens.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.content.Academy
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

/** Same notebook in classes and self-study. No remote API and no automated grading. */
@Composable
internal fun PracticeNotebook(vm: LifaViewModel, lesson: Academy.Lesson) {
    val p = LifaTheme.colors
    val history = vm.recs(PRACTICE_NOTE).filter { it.refId == lesson.id }.sortedByDescending { it.at }
    var open by rememberSaveable(lesson.id) { mutableStateOf(false) }
    var hint by rememberSaveable(lesson.id) { mutableStateOf(false) }
    var usedHint by rememberSaveable(lesson.id) { mutableStateOf(false) }
    var body by rememberSaveable(lesson.id) { mutableStateOf("") }
    var choice by rememberSaveable(lesson.id) { mutableStateOf("later") }
    val task = lesson.task.ifBlank { "用自己的話說出這一課的一個概念，舉一個生活中的例子。" }
    LifaCard(accent = p.leaf) {
        Text("練習筆記", style = MaterialTheme.typography.titleLarge, color = p.ink)
        Hint("先試著做，再看提示。練習和答對是不同的紀錄，不會把筆記自動算成學會。")
        NookButton(if (open) "收起練習" else "做個小練習", { open = !open }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "feather")
        if (open) {
            Text(task, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 12.dp))
            TeaField(body, { body = it.take(2000) }, "寫下你的答案或想法，不用完美", Modifier.fillMaxWidth().padding(top = 8.dp), lines = 5, background = p.surface2)
            NookButton(if (hint) "收起提示" else "看一個提示", { hint = !hint; if (hint) usedHint = true }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "bulb")
            if (hint) Hint(lesson.terms.take(3).joinToString("、") { it.zh }.ifBlank { lesson.text.firstOrNull()?.take(220) ?: "先找出問題中最重要的一個條件。" }, Modifier.padding(top = 5.dp))
            ChoiceChipRow(listOf(ChipOption("later", "明天再試"), ChipOption("ok", "這次先記下")), choice, { choice = it })
            NookButton("儲存練習", {
                val answer = body.trim(); val looked = usedHint; val again = choice == "later"
                vm.exec {
                    savePracticeNote(lesson.id, lesson.zh, task, answer, looked, again)
                }
                body = ""; hint = false; usedHint = false; open = false
            }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "check", enabled = body.isNotBlank())
        }
        history.firstOrNull()?.let { n ->
            Hint("上次：" + TimeUtil.friendly(n.at) + "・" + if (n.d("hint") == "1") "有看提示" else "自己試過", Modifier.padding(top = 10.dp))
            Text(n.body, style = MaterialTheme.typography.bodyMedium, color = p.ink2, maxLines = 3)
        }
    }
}
