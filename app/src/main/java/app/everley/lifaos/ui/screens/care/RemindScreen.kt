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
import app.everley.lifaos.ui.i18n.Text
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
import app.everley.lifaos.ui.components.int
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
import app.everley.lifaos.worker.LifaNotifications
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
    var count by remember { mutableStateOf<RecordEntity?>(null) }
    val words = vm.rows("rec_docsaid") { it.recordDao().observeKind(Rec.DOCSAID) }
    var said by remember { mutableStateOf<RecordEntity?>(null) }
    said?.let { w ->
        CrudSheet(
            "醫師說了什麼", listOf(FieldSpec.Text("t", "看哪一科"), FieldSpec.Text("b", "說了什麼", required = true, multiline = true, placeholder = "例如：晚上那顆減半，兩週後再看"), FieldSpec.Text("q", "下次想問的", multiline = true)),
            mapOf("t" to w.title, "b" to w.body, "q" to w.d("ask")), onDismiss = { said = null }, icon = "memo", isNew = words.none { it.id == w.id },
            onSave = { v ->
                vm.save(w.with("ask" to v.str("q").trim()).copy(title = v.str("t").trim(), body = v.str("b").trim(), updatedAt = TimeUtil.nowIso()))
                // 下次想問的，直接排進「看診時想說的」
                if (v.str("q").isNotBlank() && v.str("q").trim() != w.d("ask")) vm.save(RecordEntity("ask_${w.id}", Rec.CAPTURE, body = v.str("q").trim(), tag = "doctor", at = TimeUtil.nowIso())); null
            }, onDelete = if (words.none { it.id == w.id }) null else ({ vm.delete(w) }),
        )
    }
    count?.let { r ->
        app.everley.lifaos.ui.components.NumberPick("「${r.title}」現在一共有幾顆？", (app.everley.lifaos.data.repository.MedMath.left(r, logs) ?: 0).toDouble(), 0, 0.0, 2000.0, { count = null }) { n ->
            vm.undoable("${r.title}有 ${n.toInt()} 顆", "pill") { save(r.with("stock" to n.toInt().toString(), "stockAt" to TimeUtil.nowIso()).copy(updatedAt = TimeUtil.nowIso())) }
        }
    }
    LaunchedEffect(list) { Reminders.reschedule(ctx) }
    val mute = rememberNotifyOff()
    val today = TimeUtil.today()
    // 過了十二點還沒睡：昨晚那一次還在這裡，記下去算昨晚的，今天晚上照樣會提醒
    val night = TimeUtil.nightDay()
    val due = remember(list, night) { list.filter { it.tag != "visit" }.flatMap { r -> Reminders.awake(r, night).map { r to it } }.sortedBy { it.second } }
    val done = logs.map { it.id }.toSet()
    val visits = list.filter { it.tag == "visit" }.mapNotNull { r -> runCatching { LocalDate.parse(r.d("date")) }.getOrNull()?.let { r to it } }.sortedBy { it.second }
    ScreenList {
        if (mute) item(key = "gate") { NotifyOffCard() }
        item { AddHeader(if (night == today) "今天" else "昨晚到現在", { edit = RecordEntity(TimeUtil.newId("rm"), Rec.REMIND, tag = "med", at = TimeUtil.nowIso()) }) }
        if (due.isEmpty()) item { EmptyState("今天沒有要記的。", icon = "bell", action = { NookButton("加一個提醒", { edit = RecordEntity(TimeUtil.newId("rm"), Rec.REMIND, tag = "med", at = TimeUtil.nowIso()) }, icon = "plus") }) }
        due.forEach { (r, at) ->
            val key = Reminders.logId(r, at)
            item(key = key) {
                Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 64.dp).clip(RoundedCornerShape(30.dp)).background(p.surface).padding(start = 10.dp, end = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    QCheck(key in done) { if (key in done) logs.firstOrNull { it.id == key }?.let { vm.delete(it) } else { app.everley.lifaos.audio.SoundFx.play(if (r.tag == "med") app.everley.lifaos.audio.Cue.PILL else app.everley.lifaos.audio.Cue.CHECK); vm.exec { Reminders.done(this, key) } } }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Text((if (at.toLocalDate() < today) "昨天 " else if (at.toLocalDate() > today) "明天 " else "") + "%02d:%02d".format(at.hour, at.minute) + if (r.body.isNotBlank()) "・${r.body}" else "", style = MaterialTheme.typography.labelMedium, color = p.ink2) }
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
        item(key = "said_h") { AddHeader("醫師說了什麼", { said = RecordEntity(TimeUtil.newId("ds"), Rec.DOCSAID, title = visits.lastOrNull { (_, d) -> !d.isAfter(today) }?.first?.title.orEmpty(), at = TimeUtil.nowIso()) }, "記一次") }
        if (words.isEmpty()) item { Hint("走出診間的那一刻最記得。換了什麼藥、要注意什麼、下次想問的，寫一兩句就好。") }
        words.sortedByDescending { it.at }.take(12).forEach { w -> item(key = w.id) { ListRow(w.body.lineSequence().firstOrNull().orEmpty().ifBlank { "一次看診" }, subtitle = listOf(w.title, TimeUtil.dateOf(w.at)?.let { "${it.monthValue}/${it.dayOfMonth}" }.orEmpty()).filter { it.isNotBlank() }.joinToString("・"), icon = "memo", onClick = { said = w }) } }
        val rest = list.filter { it.tag != "visit" && it.tag != "once" }
        val meds = rest.filter { it.tag == "med" && it.state != "off" }
        if (meds.isNotEmpty()) {
            item(key = "stock_h") { AddHeader("藥還剩多少", null) }
            meds.forEach { r -> item(key = "stock_" + r.id) { StockRow(r, app.everley.lifaos.data.repository.MedMath.left(r, logs), app.everley.lifaos.data.repository.MedMath.days(r, logs, night)) { count = r } } }
        }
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
                FieldSpec.Number("per", "一次幾顆（包）", min = 1.0, max = 30.0, hint = "只用來算還剩幾天"), FieldSpec.Text("body", "備註"), FieldSpec.Toggle("off", "先停著"),
            ),
            mapOf("title" to r.title, "tag" to r.tag, "date" to r.d("date"), "time" to r.d("times").ifBlank { "10:00" }, "times" to r.d("times").split(',', '\n').filter { it.isNotBlank() }.ifEmpty { listOf("22:00") }, "per" to app.everley.lifaos.data.repository.MedMath.per(r), "days" to r.d("days").split(',').filter { it.isNotBlank() }, "body" to r.body, "off" to (r.state == "off")),
            onDismiss = { edit = null }, icon = if (visit) "calendar" else "pill", isNew = isNew,
            onSave = { v ->
                val times = if (visit) listOf(v.str("time")) else v.list("times").map { it.trim().replace('：', ':') }
                if (times.any { t -> runCatching { java.time.LocalTime.parse(t.padStart(5, '0')) }.isFailure }) "時間寫成 22:30 這樣就可以" else {
                    vm.save(r.copy(title = v.str("title").trim(), tag = if (visit) "visit" else v.str("tag").ifBlank { "med" }, body = v.str("body").trim(), state = if (v.bool("off")) "off" else "").with("per" to if (visit) "" else v.int("per").coerceAtLeast(1).toString()).with("times" to times.joinToString(",") { it.padStart(5, '0') }, "days" to if (visit) "" else v.list("days").joinToString(","), "date" to v.str("date")), v.str("title").trim()); null
                }
            },
            onDelete = if (isNew) null else ({ vm.delete(r) }),
        )
    }
}

/** 一種藥還剩多少：吃一次扣一次。點一下重新數。 */
@Composable
private fun StockRow(r: RecordEntity, left: Int?, days: Long?, onClick: () -> Unit) {
    val p = LifaTheme.colors
    val low = days != null && days <= app.everley.lifaos.data.repository.MedMath.LOW
    Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 64.dp).clip(RoundedCornerShape(30.dp)).background(if (low) p.mix(p.star, 0.3f) else p.surface).padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        LifaIcon("pill", null, size = 30.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
            Text(when { left == null -> "數一次，之後吃一次扣一次"; days == null -> "還有 $left 顆"; days <= 0 -> "剩 $left 顆，今天就不夠了"; else -> "還有 $left 顆，夠 $days 天" }, style = MaterialTheme.typography.bodySmall, color = p.ink2)
        }
        NookButton(if (left == null) "數一次" else if (low) "拿到新的了" else "重新數", onClick, kind = if (low) ButtonKind.LEAF else ButtonKind.SOFT, small = true)
    }
}

/** 通知是不是關著；從系統設定回來的時候會再看一次。 */
@Composable
fun rememberNotifyOff(): Boolean {
    val ctx = LocalContext.current
    var off by remember { mutableStateOf(!LifaNotifications.canPost(ctx)) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) { off = !LifaNotifications.canPost(ctx); onPauseOrDispose { } }
    return off
}

/** 通知沒打開的話，所有提醒都不會響，先說清楚。 */
@Composable
fun NotifyOffCard() {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    app.everley.lifaos.ui.components.LifaCard(accent = p.coral) {
        Text("通知沒有打開，到時間不會響", style = MaterialTheme.typography.titleMedium, color = p.ink)
        Hint("吃藥、回診和「等一下提醒我」都要靠通知。只有你設定的才會響。")
        NookButton("去打開通知", { openNotifySettings(ctx) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "bell")
    }
}

fun openNotifySettings(ctx: android.content.Context) {
    val i = if (android.os.Build.VERSION.SDK_INT >= 26) android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
    else android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + ctx.packageName))
    runCatching { ctx.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** 排好一個提醒之後說一聲；通知沒打開就老實講，直接問要不要去開。 */
fun remindSaid(ctx: android.content.Context, title: String, text: String) {
    if (LifaNotifications.canPost(ctx)) app.everley.lifaos.ui.components.LifaMessenger.banner(text, title, "bell")
    else app.everley.lifaos.ui.components.LifaMessenger.ask("提醒排好了，可是通知沒有打開，到時候不會響。要現在去打開嗎？", listOf("去打開", "先不用")) { if (it == 0) openNotifySettings(ctx) }
}
