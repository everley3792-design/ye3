// File: app/src/main/java/app/everley/lifaos/ui/screens/care/WeeklyScreen.kt
package app.everley.lifaos.ui.screens.care

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.JournalEntity
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.data.repository.DayFacts
import app.everley.lifaos.data.repository.WeekMath
import app.everley.lifaos.data.repository.logSleep
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.ui.components.ShareOut
import app.everley.lifaos.ui.components.rememberSnapper
import app.everley.lifaos.ui.components.snap
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.safe.PinGate
import app.everley.lifaos.ui.screens.tea.TextEditSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import kotlin.math.max

val MOOD_PICK = listOf(listOf("鬱期", "cloud", "#8B9DF2", "1"), listOf("平穩", "leaf", "#56BA5A", "2"), listOf("輕躁", "sun", "#FFB84D", "3"), listOf("高張力", "bolt", "#F7A48B", "4"))

@Composable
fun rememberFacts(vm: LifaViewModel, days: Int): List<DayFacts> {
    val recs = vm.rows("records_all") { it.recordDao().observeAll() }
    val jn = vm.rows("journals") { it.journalDao().observeAll() }
    val tx = vm.rows("transactions") { it.transactionDao().observeAll() }
    val logs = vm.rows("skillLogs") { it.skillLogDao().observeAll() }
    val quests by vm.quests.collectAsStateWithLifecycle()
    return remember(recs, jn, tx, logs, quests, days) { WeekMath.facts(days, TimeUtil.today(), recs, jn, tx, quests, logs) }
}

/** 週報：心情、睡眠、電量、花費放在同一張圖。只寫看到的，不下結論。 */
@Composable
fun WeeklyScreen(scope: AppScope) { PinGate(scope.vm) { WeeklyBody(scope) } }

@Composable
private fun WeeklyBody(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    var days by rememberSaveable { mutableStateOf("7") }
    val f = rememberFacts(vm, days.toInt())
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val notes = vm.rows("rec_capture") { it.recordDao().observeKind(Rec.CAPTURE) }.filter { it.tag == "doctor" }
    val today = f.last()
    var sleep by remember(today.sleep) { mutableFloatStateOf((today.sleep ?: 7.0).toFloat()) }
    var q by remember(today.sleepQ) { mutableStateOf(today.sleepQ ?: 0) }
    var write by remember { mutableStateOf<RecordEntity?>(null) }
    var export by rememberSaveable { mutableStateOf(false) }
    ScreenList {
        item {
            LifaCard {
                Text("今天的三格", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    LifaIcon("sleep", null, size = 28.dp); Spacer(Modifier.width(8.dp))
                    Text("昨晚睡了 %.1f 小時".format(sleep), style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.weight(1f))
                    if (today.sleep != null) Text("記好了", style = MaterialTheme.typography.labelSmall, color = p.inkOf(p.leaf))
                }
                app.everley.lifaos.ui.components.RoundSlider(sleep, { sleep = it }, 0f..14f, p.indigo, "睡了幾小時", step = 0.5f) { vm.exec { logSleep(TimeUtil.today(), sleep.toDouble(), q) } }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(1 to "很難睡", 2 to "普通", 3 to "睡得好").forEach { (k, n) -> Chip(n, q == k, { q = k; vm.exec { logSleep(TimeUtil.today(), sleep.toDouble(), k) } }) } }
                Text("心情", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                MOOD_PICK.chunked(2).forEach { pair -> Row(Modifier.padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { pair.forEach { m -> PillToggle(app.everley.lifaos.data.repository.moodName(m[0]), today.moodName == m[0], { vm.save(JournalEntity(id = TimeUtil.newId("jn"), at = TimeUtil.nowIso(), mood = m[0], moodLevel = m[3].toInt(), genderFlow = vm.player.value.genderImageId, updatedAt = TimeUtil.nowIso())) }, Modifier.weight(1f), icon = m[1], accent = hexColor(m[2])) } } }
                Text("電量", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { EnergyMode.entries.forEach { m -> PillToggle(m.short, prefs.energy == m, { vm.setEnergy(m) }, Modifier.weight(1f)) } }
            }
        }
        item { SegTabs(listOf(ChipOption("7", "7 天"), ChipOption("14", "14 天"), ChipOption("30", "30 天")), days, { days = it }) }
        if (f.any { it.sleep != null || it.spent > 0 || it.moodName.isNotBlank() }) item { LifaCard { FactChart(f, ink = p.ink, soft = p.ink3, line = p.line) } } else item { app.everley.lifaos.ui.components.EmptyState("記一格睡眠或心情，明天這裡就會有線。", icon = "chart") }
        item {
            LifaCard {
                Text("看到的事", style = MaterialTheme.typography.titleMedium, color = p.ink)
                val o = WeekMath.observe(f)
                if (o.isEmpty()) Hint("記幾天之後，這裡會寫出看到的起伏。", Modifier.padding(top = 4.dp))
                o.forEach { Text("・$it", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 6.dp)) }
                Hint("只寫看到的，不解釋原因，也不打分數。沒記的日子就空著。", Modifier.padding(top = 8.dp))
            }
        }
        item { SectionHeader("看診時想說的") { NookButton("寫一句", { write = RecordEntity(TimeUtil.newId("rc"), Rec.CAPTURE, tag = "doctor", at = TimeUtil.nowIso()) }, kind = ButtonKind.GHOST, icon = "plus", small = true) } }
        if (notes.isEmpty()) item { Hint("想到就先寫下來，看診那天直接給醫師看，不用當場回想。") }
        notes.forEach { n -> item(key = n.id) { ListRow(n.body, subtitle = TimeUtil.friendly(n.at), icon = "memo", onClick = { write = n }, trailing = { IconCircleButton("x", "拿掉", { vm.delete(n) }, size = 34.dp, background = Color.Transparent, tint = p.ink3) }) } }
        item { NookButton("排成一頁給醫師", { export = true }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "scroll", big = true) }
        item { NookButton("回診與吃藥提醒", { scope.open("remind") }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "bell") }
    }
    write?.let { n -> TextEditSheet("想跟醫師說", n.body, "收好", { write = null }) { t -> vm.save(n.copy(body = t.trim())); write = null } }
    if (export) DoctorPage(vm, f, notes) { export = false }
}

private class Lane(val name: String, val icon: String, val color: Color)

/** 四條線道疊在同一張圖：睡眠、心情、電量、花費，下面是完成的事。空白代表沒有記。 */
@Composable
fun FactChart(f: List<DayFacts>, ink: Color, soft: Color, line: Color, laneH: Dp = 58.dp) {
    val lanes = listOf(Lane("睡眠", "sleep", Color(0xFF8B9DF2)), Lane("心情", "heart", Color(0xFFF08FA8)), Lane("電量", "battery", Color(0xFF7CC98A)), Lane("花費", "wallet", Color(0xFFE3B04B)), Lane("完成", "check", Color(0xFF5CC0B4)))
    val maxSpent = max(1L, f.maxOf { it.spent }); val maxDone = max(1, f.maxOf { it.done })
    val desc = f.joinToString("；") { "${it.day.monthValue}月${it.day.dayOfMonth}日 " + listOfNotNull(it.sleep?.let { s -> "睡 $s 小時" }, app.everley.lifaos.data.repository.moodName(it.moodName).ifBlank { null }, if (it.spent > 0) "花 ${it.spent} 元" else null).joinToString("、") }
    Column(Modifier.fillMaxWidth().semantics { contentDescription = desc }) {
        lanes.forEachIndexed { k, l ->
            Row(Modifier.fillMaxWidth().height(laneH), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.width(44.dp)) { Text(l.name, style = MaterialTheme.typography.labelMedium, color = ink); Text(when (k) { 0 -> "小時"; 3 -> "最高 ${maxSpent}"; 4 -> "最多 $maxDone"; else -> "" }, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = soft, maxLines = 1) }
                Canvas(Modifier.weight(1f).height(laneH - 12.dp)) {
                    val n = f.size; val w = size.width / n; val h = size.height
                    drawLine(line, Offset(0f, h), Offset(size.width, h), 1.5.dp.toPx())
                    if (k == 0) drawLine(line, Offset(0f, h * (1 - 8f / 12f)), Offset(size.width, h * (1 - 8f / 12f)), 1.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
                    var prev: Offset? = null
                    f.forEachIndexed { i, d ->
                        val cx = w * (i + 0.5f); val bw = (w * 0.56f).coerceAtMost(26.dp.toPx())
                        fun bar(v: Float) { if (v > 0) drawRoundRect(l.color, Offset(cx - bw / 2, h * (1 - v)), Size(bw, h * v), CornerRadius(bw * 0.32f)) }
                        when (k) {
                            0 -> d.sleep?.let { bar((it / 12).toFloat().coerceIn(0.03f, 1f)) }
                            1 -> { val m = d.mood; if (m != null) { val o = Offset(cx, h * (1 - (m - 0.5f) / 4f)); prev?.let { drawLine(l.color.copy(alpha = 0.55f), it, o, 2.4.dp.toPx(), StrokeCap.Round) }; drawCircle(MOOD_PICK.firstOrNull { it[0] == d.moodName }?.let { hexColor(it[2]) } ?: l.color, 5.dp.toPx(), o); prev = o } else prev = null }
                            2 -> if (d.energy.isNotBlank()) drawRoundRect(when (d.energy) { "LOW" -> Color(0xFF9FB7D9); "SURGE" -> Color(0xFFF2A65A); else -> l.color }, Offset(cx - bw / 2, h * (if (d.energy == "SURGE") 0.08f else if (d.energy == "LOW") 0.7f else 0.4f)), Size(bw, h * 0.24f), CornerRadius(bw * 0.3f))
                            3 -> bar(d.spent.toFloat() / maxSpent)
                            else -> bar(d.done.toFloat() / maxDone)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 44.dp)) { f.forEachIndexed { i, d -> Text(if (f.size <= 7 || i % (f.size / 7) == 0) "${d.day.monthValue}/${d.day.dayOfMonth}" else "", style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = soft, textAlign = TextAlign.Center, modifier = Modifier.weight(1f), maxLines = 1, softWrap = false) } }
    }
}

/** 一頁給醫師：選要放什麼，存成圖片或 PDF。 */
@Composable
private fun DoctorPage(vm: LifaViewModel, f: List<DayFacts>, notes: List<RecordEntity>, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snapper = rememberSnapper()
    var spend by rememberSaveable { mutableStateOf(true) }
    var boat by rememberSaveable { mutableStateOf(true) }
    var mine by rememberSaveable { mutableStateOf(true) }
    var body by rememberSaveable { mutableStateOf(true) }
    val aches = vm.rows("rec_ache") { it.recordDao().observeKind(Rec.ACHE) }.filter { a -> TimeUtil.dateOf(a.at)?.isBefore(f.first().day) == false }.sortedBy { it.at }
    val reminds = vm.rows("rec_remind") { it.recordDao().observeKind(Rec.REMIND) }.filter { it.tag == "med" }
    val ink = Color(0xFF4A3A2C); val soft = Color(0xFF86725E)
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        app.everley.lifaos.ui.components.BarsTone(p.isDark)
        Column(Modifier.fillMaxSize().background(p.paper).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconCircleButton("back", "返回", onClose); Text("給醫師的一頁", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f).padding(start = 10.dp))
            }
            Row(Modifier.padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("花費", spend, { spend = !spend }); Chip("喝酒的衝動", boat, { boat = !boat }); Chip("不舒服", body, { body = !body }); Chip("我想說的", mine, { mine = !mine }) }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp)) {
                Column(Modifier.snap(snapper).fillMaxWidth().background(Color.White).padding(22.dp)) {
                    Text("自我紀錄", style = MaterialTheme.typography.headlineSmall, color = ink)
                    Text("${f.first().day} ～ ${f.last().day}（${f.size} 天）　製表 ${LocalDate.now()}", style = MaterialTheme.typography.bodySmall, color = soft)
                    Spacer(Modifier.height(12.dp))
                    FactChart(if (spend) f else f.map { it.copy(spent = 0) }, ink, soft, Color(0xFFE7DCC6), 52.dp)
                    Text("觀察", style = MaterialTheme.typography.titleSmall, color = ink, modifier = Modifier.padding(top = 14.dp))
                    WeekMath.observe(f.map { if (spend) it else it.copy(spent = 0) }.map { if (boat) it else it.copy(waves = 0) }).forEach { Text("・$it", style = MaterialTheme.typography.bodySmall, color = ink, modifier = Modifier.padding(top = 4.dp)) }
                    if (reminds.isNotEmpty()) { Text("目前設定的用藥提醒", style = MaterialTheme.typography.titleSmall, color = ink, modifier = Modifier.padding(top = 14.dp)); reminds.forEach { Text("・${it.title}　${it.d("times").replace('\n', '、').replace(",", "、")}${if (it.body.isNotBlank()) "　${it.body}" else ""}", style = MaterialTheme.typography.bodySmall, color = ink, modifier = Modifier.padding(top = 4.dp)) } }
                    val sleepNotes = f.flatMap { d -> d.notes.map { "${d.day.monthValue}/${d.day.dayOfMonth} $it" } }
                    if (sleepNotes.isNotEmpty()) { Text("睡眠備註", style = MaterialTheme.typography.titleSmall, color = ink, modifier = Modifier.padding(top = 14.dp)); sleepNotes.forEach { Text("・$it", style = MaterialTheme.typography.bodySmall, color = ink, modifier = Modifier.padding(top = 4.dp)) } }
                    if (body && aches.isNotEmpty()) { Text("不舒服的紀錄", style = MaterialTheme.typography.titleSmall, color = ink, modifier = Modifier.padding(top = 14.dp)); aches.forEach { a -> Text("・${TimeUtil.dateOf(a.at)?.let { "${it.monthValue}/${it.dayOfMonth}" }} ${app.everley.lifaos.ui.screens.daily.acheLine(a)}" + if (a.body.isNotBlank()) "：${a.body}" else "", style = MaterialTheme.typography.bodySmall, color = ink, modifier = Modifier.padding(top = 3.dp)) } }
                    if (mine && notes.isNotEmpty()) { Text("這次想說的", style = MaterialTheme.typography.titleSmall, color = ink, modifier = Modifier.padding(top = 14.dp)); notes.forEach { Text("・${it.body}", style = MaterialTheme.typography.bodyMedium, color = ink, modifier = Modifier.padding(top = 4.dp)) } }
                    Text("本人自行記錄，空白代表當天沒有記。心情 1 到 4 分別是鬱期、平穩、輕躁、高張力。", style = MaterialTheme.typography.labelSmall, color = soft, modifier = Modifier.padding(top = 16.dp))
                }
            }
            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NookButton("存成圖片", { scope.launch { snapper.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, "給醫師_${f.last().day}"), "image/png", "給醫師的一頁") } } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "image")
                NookButton("存成 PDF", { scope.launch { val b = snapper.bitmap(); if (b == null) LifaMessenger.banner("這次沒有存成功，再試一次", "週報", "scroll") else ShareOut.send(ctx, pdfOf(ctx, listOf(b), "給醫師_${f.last().day}.pdf"), "application/pdf", "給醫師的一頁") } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "scroll")
            }
        }
    }
}

/** 把畫面圖片放進 A4 PDF；太長就自動分頁。 */
suspend fun pdfOf(ctx: Context, pages: List<Bitmap>, name: String): File = withContext(Dispatchers.IO) {
    val doc = PdfDocument()
    val w = 595; val h = 842; val m = 28f
    val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    var no = 1
    pages.forEach { b ->
        val k = (w - 2 * m) / b.width
        val per = ((h - 2 * m) / k).toInt()
        var y = 0
        while (y < b.height) {
            val part = minOf(per, b.height - y)
            val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, no++).create())
            page.canvas.drawBitmap(b, android.graphics.Rect(0, y, b.width, y + part), RectF(m, m, w - m, m + part * k), paint)
            doc.finishPage(page)
            y += part
        }
    }
    ShareOut.file(ctx, name).also { f -> f.outputStream().use { doc.writeTo(it) }; doc.close() }
}
