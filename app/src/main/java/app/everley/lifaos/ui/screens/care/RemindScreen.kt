// File: app/src/main/java/app/everley/lifaos/ui/screens/care/RemindScreen.kt
package app.everley.lifaos.ui.screens.care

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.bool
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.home.QCheck
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import app.everley.lifaos.worker.Reminders
import java.time.LocalDate

/** 回診與吃藥提醒：只負責提醒和記錄，不給任何建議。沒記到就是空著，不會累積、不會變紅。 */
@Composable
fun RemindScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val list = vm.rows("rec_remind") { it.recordDao().observeKind(Rec.REMIND) }
    val logs = vm.rows("rec_care") { it.recordDao().observeKind(Rec.CARE) }
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    LaunchedEffect(list) { Reminders.reschedule(ctx) }
    val today = TimeUtil.today()
    val due = remember(list, today) { list.filter { it.tag != "visit" }.flatMap { r -> Reminders.on(r, today).map { r to it } }.sortedBy { it.second } }
    val done = logs.map { it.id }.toSet()
    val visits = list.filter { it.tag == "visit" }.mapNotNull { r -> runCatching { LocalDate.parse(r.d("date")) }.getOrNull()?.let { r to it } }.sortedBy { it.second }
    ScreenList {
        item { AddHeader("今天", { edit = RecordEntity(TimeUtil.newId("rm"), Rec.REMIND, tag = "med", at = TimeUtil.nowIso()) }) }
        if (due.isEmpty()) item { EmptyState("今天沒有要記的。", icon = "bell") }
        due.forEach { (r, at) ->
            val key = Reminders.logId(r, at)
            item(key = key) {
                Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 64.dp).clip(RoundedCornerShape(30.dp)).background(p.surface).padding(start = 10.dp, end = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    QCheck(key in done) { if (key in done) logs.firstOrNull { it.id == key }?.let { vm.delete(it) } else vm.exec { Reminders.done(this, key) } }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Text("%02d:%02d".format(at.hour, at.minute) + if (r.body.isNotBlank()) "・${r.body}" else "", style = MaterialTheme.typography.labelMedium, color = p.ink2) }
                    LifaIcon(if (r.tag == "med") "pill" else "bell", null, size = 28.dp)
                }
            }
        }
        item { AddHeader("回診", { edit = RecordEntity(TimeUtil.newId("rm"), Rec.REMIND, tag = "visit", at = TimeUtil.nowIso()).with("date" to today.plusDays(7).toString(), "times" to "10:00") }, "加一次") }
        if (visits.isEmpty()) item { Hint("前一天晚上和當天早上會各提醒一次。") }
        visits.forEach { (r, d) ->
            item(key = r.id) {
                val n = TimeUtil.daysBetween(today, d)
                ListRow(r.title, subtitle = "${d.monthValue} 月 ${d.dayOfMonth} 日 ${r.d("times")}" + if (n > 0) "・還有 $n 天" else if (n == 0L) "・今天" else "・看完了", icon = "calendar", onClick = { edit = r })
            }
        }
        val rest = list.filter { it.tag != "visit" && it.tag != "once" }
        if (rest.isNotEmpty()) item { AddHeader("所有提醒", null) }
        rest.forEach { r -> item(key = "all_" + r.id) { ListRow(r.title, subtitle = r.d("times").split(',', '\n').filter { it.isNotBlank() }.joinToString("、") + if (r.state == "off") "・先停著" else "", icon = if (r.tag == "med") "pill" else "bell", onClick = { edit = r }) } }
        item { NookButton("排成一頁給醫師", { scope.open("weekly") }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "scroll") }
        item { Hint("這裡只幫你記得。藥怎麼吃、漏了要不要補，照藥袋上寫的，或打電話問藥師。") }
    }
    edit?.let { r ->
        val isNew = list.none { it.id == r.id }
        val visit = r.tag == "visit"
        CrudSheet(
            if (visit) (if (isNew) "加一次回診" else "回診") else if (isNew) "新的提醒" else "編輯提醒",
            if (visit) listOf(FieldSpec.Text("title", "看哪一科、哪裡", required = true, placeholder = "例如：身心科"), FieldSpec.Date("date", "日期"), FieldSpec.Time("time", "時間"), FieldSpec.Text("body", "要帶什麼、注意什麼", multiline = true))
            else listOf(
                FieldSpec.Text("title", "名字", required = true, hint = "寫「晚上那包」這種只有自己懂的也可以"), FieldSpec.Pick("tag", "類型", listOf(Option("med", "吃藥"), Option("other", "其他"))),
                FieldSpec.Lines("times", "幾點提醒", hint = "一行一個，例如 22:30"), FieldSpec.Chips("days", "哪幾天（不選就是每天）", listOf("一", "二", "三", "四", "五", "六", "日").mapIndexed { i, s -> Option("${i + 1}", s) }),
                FieldSpec.Text("body", "備註"), FieldSpec.Toggle("off", "先停著"),
            ),
            mapOf("title" to r.title, "tag" to r.tag, "date" to r.d("date"), "time" to r.d("times").ifBlank { "10:00" }, "times" to r.d("times").split(',', '\n').filter { it.isNotBlank() }.ifEmpty { listOf("22:00") }, "days" to r.d("days").split(',').filter { it.isNotBlank() }, "body" to r.body, "off" to (r.state == "off")),
            onDismiss = { edit = null }, icon = if (visit) "calendar" else "pill", isNew = isNew,
            onSave = { v ->
                val times = if (visit) listOf(v.str("time")) else v.list("times").map { it.trim().replace('：', ':') }
                if (times.any { t -> runCatching { java.time.LocalTime.parse(t.padStart(5, '0')) }.isFailure }) "時間寫成 22:30 這樣就可以" else {
                    vm.save(r.copy(title = v.str("title").trim(), tag = if (visit) "visit" else v.str("tag").ifBlank { "med" }, body = v.str("body").trim(), state = if (v.bool("off")) "off" else "").with("times" to times.joinToString(",") { it.padStart(5, '0') }, "days" to if (visit) "" else v.list("days").joinToString(","), "date" to v.str("date")), v.str("title").trim()); null
                }
            },
            onDelete = if (isNew) null else ({ vm.delete(r) }),
        )
    }
}
