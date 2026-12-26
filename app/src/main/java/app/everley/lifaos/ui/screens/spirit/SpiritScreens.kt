// File: app/src/main/java/app/everley/lifaos/ui/screens/spirit/SpiritScreens.kt
package app.everley.lifaos.ui.screens.spirit

import app.everley.lifaos.ui.screens.daily.recs
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.CrystalEntity
import app.everley.lifaos.data.local.entity.ShiftAnchorEntity
import app.everley.lifaos.data.local.entity.ShiftLogEntity
import app.everley.lifaos.data.local.entity.ShiftMethodEntity
import app.everley.lifaos.data.local.entity.ShiftScriptEntity
import app.everley.lifaos.data.local.entity.TarotCardEntity
import app.everley.lifaos.data.local.entity.TarotDeckEntity
import app.everley.lifaos.data.local.entity.TkLogEntity
import app.everley.lifaos.data.repository.LifaTags
import app.everley.lifaos.data.repository.TarotDraw
import app.everley.lifaos.data.repository.cleanseCrystal
import app.everley.lifaos.data.repository.logMoonRitual
import app.everley.lifaos.data.repository.logShift
import app.everley.lifaos.data.repository.logTk
import app.everley.lifaos.data.repository.resonanceToday
import app.everley.lifaos.data.repository.selectDeck
import app.everley.lifaos.data.repository.setCarryCrystal
import app.everley.lifaos.data.repository.todaysCard
import app.everley.lifaos.ui.art.Pinwheel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.MoonGlyph
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.Stepper
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.DexProgress
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

// ───────────────────────────── 穿梭 ─────────────────────────────

private val SHIFT_SIGNS = listOf("身體刺麻", "漂浮感", "聽到聲音", "看到光點", "心跳加快", "很想睡", "嗅到氣味", "時間感變慢")

/** 穿梭（Reality Shifting）：腳本、方法與練習紀錄。每次練習都算數，有沒有成功不影響獎勵。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShiftingScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val scripts = vm.rows("shiftScripts") { it.shiftScriptDao().observeAll() }
    val methods = vm.rows("shiftMethods") { it.shiftMethodDao().observeAll() }
    val logs = vm.rows("shiftLogs") { it.shiftLogDao().observeAll() }
    var method by rememberSaveable { mutableStateOf("") }
    var script by rememberSaveable { mutableStateOf("") }
    var minutes by rememberSaveable { mutableIntStateOf(20) }
    var depth by rememberSaveable { mutableIntStateOf(3) }
    var signs by remember { mutableStateOf(setOf<String>()) }
    var note by app.everley.lifaos.ui.components.rememberDraft("shift:note")
    var editScript by remember { mutableStateOf<ShiftScriptEntity?>(null) }
    var newScript by remember { mutableStateOf(false) }
    var editMethod by remember { mutableStateOf<ShiftMethodEntity?>(null) }
    var newMethod by remember { mutableStateOf(false) }
    val m = methods.firstOrNull { it.id == method }
    // 開始的時間存著，離開畫面、關掉 App 都還在算；超過十小時就當作忘了按
    val run = vm.recs("shiftnow").firstOrNull()
    val started = run?.d("t0")?.toLongOrNull()?.takeIf { System.currentTimeMillis() - it < 10 * 3_600_000L } ?: 0L
    fun setStart(t: Long) = vm.exec { if (t == 0L) database.recordDao().deleteById("shift_now") else save(app.everley.lifaos.data.local.entity.RecordEntity("shift_now", "shiftnow", title = "穿梭練習", at = TimeUtil.nowIso(), data = mapOf("t0" to t.toString()))) }
    val anchors = vm.rows("shiftAnchors") { it.shiftAnchorDao().observeAll() }
    var seg by rememberSaveable { mutableStateOf("practice") }
    var folder by rememberSaveable { mutableStateOf("") }
    var editAnchor by remember { mutableStateOf<ShiftAnchorEntity?>(null) }
    val folders = scripts.map { it.folder }.filter { it.isNotBlank() }.distinct().sorted()

    ScreenList {
        item(key = "dex_progress") { DexProgress(vm, "穿梭練習", "次", logs.size, "sk_shift", listOf(10, 30, 100), "記一次練習就算，不需要成功。") }
        item { ChoiceChipRow(listOf(ChipOption("practice", "練習", "swirl"), ChipOption("scripts", "腳本 ${scripts.size}", "scroll"), ChipOption("anchors", "錨點 ${anchors.size}", "anchor"), ChipOption("notes", "筆記", "memo")), seg, { seg = it }) }
        if (seg == "notes") item(key = "notes") { ShiftNotes(vm, logs, methods, scripts) { editScript = it } }
        if (seg == "practice") item {
            LifaCard(accent = p.indigo) {
                Text("記一次練習", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Spacer(Modifier.height(6.dp))
                ChoiceChipRow(listOf(ChipOption("", "不指定方法")) + methods.map { ChipOption(it.id, it.name) }, method, { method = it; methods.firstOrNull { x -> x.id == it }?.let { x -> minutes = x.defaultMinutes } })
                m?.steps?.forEachIndexed { i, s -> Text("${i + 1}. $s", style = MaterialTheme.typography.bodySmall, color = p.ink2) }
                ChoiceChipRow(listOf(ChipOption("", "不指定腳本")) + scripts.map { ChipOption(it.id, it.title) }, script, { script = it })
                // 按開始就計時，回來按「我回來了」，幾分鐘自己填好
                if (started > 0) {
                    val t = app.everley.lifaos.ui.screens.common.rememberNow(true, 1000)
                    val sec = ((t - started) / 1000).coerceAtLeast(0)
                    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(34.dp)).background(p.mix(p.indigo, 0.28f)).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("%02d:%02d".format(sec / 60, sec % 60), style = MaterialTheme.typography.displayLarge, color = p.ink)
                        Text("可以把手機蓋著，它會繼續算", style = MaterialTheme.typography.bodyMedium, color = p.ink2)
                        NookButton("我回來了", { minutes = ((sec + 30) / 60).toInt().coerceIn(1, 480); setStart(0L); app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.GLOW) }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.STAR, icon = "check", big = true)
                        NookButton("這次不算", { setStart(0L) }, kind = ButtonKind.GHOST, small = true)
                    }
                    return@LifaCard
                }
                NookButton("開始", { setStart(System.currentTimeMillis()) }, Modifier.fillMaxWidth().padding(vertical = 10.dp), kind = ButtonKind.INDIGO, icon = "play", big = true, cue = app.everley.lifaos.audio.Cue.MOON)
                Hint("已經練完了也可以直接記：")
                Stepper(minutes, { minutes = it }, Modifier.fillMaxWidth(), min = 1, max = 480, step = 5, label = "分鐘")
                Stepper(depth, { depth = it }, Modifier.fillMaxWidth(), min = 0, max = 10, label = "放鬆深度（0–10）")
                Text("感覺到的徵兆", style = MaterialTheme.typography.labelLarge, color = p.ink2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SHIFT_SIGNS.forEach { s -> PillToggle(s, s in signs, { signs = if (s in signs) signs - s else signs + s }) }
                }
                OutlinedTextField(note, { app.everley.lifaos.audio.SoundFx.type(); note = it }, Modifier.fillMaxWidth(), minLines = 2, label = { Text("想記下的事（可空白）") })
                Spacer(Modifier.height(8.dp))
                NookButton("記下來", {
                    val log = ShiftLogEntity(id = "", methodId = method, scriptId = script, minutes = minutes, signs = signs.toList(), depth = depth, note = note.trim())
                    vm.act("穿梭練習 $minutes 分鐘", "swirl") { logShift(log) }
                    note = ""; signs = emptySet()
                }, Modifier.fillMaxWidth(), kind = ButtonKind.INDIGO, icon = "swirl")
            }
        }
        if (seg == "scripts") {
            item { AddHeader("腳本 ${scripts.size}", { newScript = true }) }
            if (folders.isNotEmpty()) item { ChoiceChipRow(listOf(ChipOption("", "全部")) + folders.map { ChipOption(it, it, "folder") }, folder, { folder = it }) }
            scripts.filter { folder.isBlank() || it.folder == folder }.sortedByDescending { it.favorite }.forEach { s ->
                item(key = s.id) {
                    ListRow(s.title + if (s.favorite) " ★" else "", subtitle = listOfNotNull(s.kind, s.world.ifBlank { null }, s.identity.ifBlank { null }?.let { "身分：$it" }, s.safeword.ifBlank { null }?.let { "安全詞：$it" }).joinToString("・"), icon = "scroll", iconTint = p.indigo, onClick = { editScript = s })
                }
            }
            item { AddHeader("方法 ${methods.size}", { newMethod = true }) }
            methods.forEach { x -> item(key = x.id) { ListRow(x.name, subtitle = "${x.steps.size} 步・預設 ${x.defaultMinutes} 分鐘", icon = "list", onClick = { editMethod = x }) } }
        }
        if (seg == "anchors") {
            item { AddHeader("回到 CR 的錨點", { editAnchor = ShiftAnchorEntity(id = TimeUtil.newId("sa"), title = "") }) }
            item { Hint("錨點是你醒來後第一眼確認的小東西：一首歌、一個氣味、一句話。") }
            if (anchors.isEmpty()) item { EmptyState("還沒有錨點。", icon = "anchor") }
            anchors.forEach { a -> item(key = a.id) { ListRow(a.title, subtitle = a.detail, icon = "anchor", iconTint = p.ice, onClick = { editAnchor = a }) } }
        }
        if (seg == "practice" && logs.isNotEmpty()) {
            if (logs.size >= 2) item {
                val last = logs.sortedBy { it.at }.takeLast(12)
                LifaCard {
                    Row { Text("最近接近度", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); Hint("平均 ${"%.1f".format(last.map { it.depth }.average())}/10") }
                    app.everley.lifaos.ui.components.BarChart(last.map { app.everley.lifaos.ui.components.BarDatum(TimeUtil.dateOf(it.at)?.dayOfMonth?.toString().orEmpty(), it.depth.toDouble()) }, Modifier.fillMaxWidth().padding(top = 8.dp), height = 110.dp, color = p.ice)
                    Hint("練習不是考試，每一次放鬆都是在靠近。", Modifier.padding(top = 6.dp))
                }
            }
            item { SectionHeader("練習紀錄 ${logs.size}") }
            item {
                LifaCard {
                    Hint("累計 ${logs.sumOf { it.minutes }} 分鐘")
                    logs.sortedByDescending { it.at }.take(15).forEach { l ->
                        Column(Modifier.padding(vertical = 4.dp)) {
                            Text("${TimeUtil.friendly(l.at)}・${l.minutes} 分鐘・深度 ${l.depth}", style = MaterialTheme.typography.bodyMedium, color = p.ink)
                            if (l.signs.isNotEmpty() || l.note.isNotBlank()) Text((l.signs + listOfNotNull(l.note.takeIf { it.isNotBlank() })).joinToString("、"), style = MaterialTheme.typography.bodySmall, color = p.ink2)
                        }
                    }
                }
            }
        }
    }

    if (newScript || editScript != null) {
        val base = editScript ?: ShiftScriptEntity(id = TimeUtil.newId("ss"), title = "")
        CrudSheet(
            title = if (editScript == null) "新增腳本" else "編輯腳本",
            fields = listOf(
                FieldSpec.Text("title", "腳本名稱", required = true), FieldSpec.Pick("kind", "種類", listOf(Option("DR", "目標現實 DR"), Option("WR", "等待室 WR"), Option("CR", "原本現實 CR"))),
                FieldSpec.Text("folder", "資料夾"), FieldSpec.Text("world", "世界觀"), FieldSpec.Text("identity", "我在那裡的身分"),
                FieldSpec.Text("body", "內容", multiline = true), FieldSpec.Lines("anchors", "錨點"), FieldSpec.Text("safeword", "安全詞"), FieldSpec.Toggle("favorite", "收藏"),
            ),
            initial = mapOf("title" to base.title, "kind" to base.kind, "folder" to base.folder.ifBlank { folder }, "world" to base.world, "identity" to base.identity, "body" to base.body, "anchors" to base.anchors, "safeword" to base.safeword, "favorite" to base.favorite),
            onDismiss = { newScript = false; editScript = null }, icon = "scroll", isNew = editScript == null,
            onSave = { v -> vm.save(base.copy(title = v.str("title").trim(), kind = v.str("kind").ifBlank { "DR" }, folder = v.str("folder").trim(), world = v.str("world").trim(), identity = v.str("identity").trim(), body = v.str("body"), anchors = v.list("anchors"), safeword = v.str("safeword"), favorite = v["favorite"] as? Boolean ?: false), v.str("title").trim()); null },
            onDelete = editScript?.let { e -> { vm.delete(e) } },
        )
    }
    editAnchor?.let { a ->
        CrudSheet(
            title = if (a.title.isBlank()) "新增錨點" else "編輯錨點", fields = listOf(FieldSpec.Text("title", "錨點", required = true), FieldSpec.Text("detail", "說明", multiline = true)),
            initial = mapOf("title" to a.title, "detail" to a.detail), onDismiss = { editAnchor = null }, icon = "anchor", isNew = a.title.isBlank(),
            onSave = { v -> vm.save(a.copy(title = v.str("title").trim(), detail = v.str("detail")), v.str("title").trim()); null },
            onDelete = if (a.title.isBlank()) null else ({ vm.delete(a) }),
        )
    }
    if (newMethod || editMethod != null) {
        val base = editMethod ?: ShiftMethodEntity(id = TimeUtil.newId("sm"), name = "")
        CrudSheet(
            title = if (editMethod == null) "新增方法" else "編輯方法",
            fields = listOf(FieldSpec.Text("name", "方法名稱", required = true), FieldSpec.Lines("steps", "步驟"), FieldSpec.Number("defaultMinutes", "預設分鐘", min = 1.0, max = 240.0)),
            initial = mapOf("name" to base.name, "steps" to base.steps, "defaultMinutes" to base.defaultMinutes),
            onDismiss = { newMethod = false; editMethod = null }, icon = "list", isNew = editMethod == null,
            onSave = { v -> vm.save(base.copy(name = v.str("name").trim(), steps = v.list("steps"), defaultMinutes = v.int("defaultMinutes").coerceAtLeast(1)), v.str("name").trim()); null },
            onDelete = editMethod?.let { e -> { vm.delete(e) } },
        )
    }
}

// ───────────────────────────── 念力 ─────────────────────────────

private val TK_TOOLS = listOf("Psi Wheel", "Psi Ball", "羽毛", "蠟燭火焰", "鐘擺", "其他")
private val TK_DIRS = listOf(Option("cw", "順時針"), Option("ccw", "逆時針"), Option("wobble", "搖晃"))
private val TK_RESULTS = listOf(Option("none", "沒動靜也很好"), Option("subtle", "好像有一點"), Option("moved", "有動了！"))

/** 念力練習：工具、時間、結果。沒動靜也一樣有經驗。 */
@Composable
fun TelekinesisScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val logs = vm.rows("tkLogs") { it.tkLogDao().observeAll() }
    var tool by rememberSaveable { mutableStateOf(TK_TOOLS.first()) }
    var minutes by rememberSaveable { mutableIntStateOf(10) }
    var result by rememberSaveable { mutableStateOf("none") }
    var note by app.everley.lifaos.ui.components.rememberDraft("tk:note")
    var editing by remember { mutableStateOf<TkLogEntity?>(null) }
    var direction by rememberSaveable { mutableStateOf("") }
    var feeling by app.everley.lifaos.ui.components.rememberDraft("tk:feel")
    var cond by remember { mutableStateOf(mapOf<String, String>()) }
    val conds = vm.rows("rec_tkx") { it.recordDao().observeKind("tkx") }
    var startAt by rememberSaveable { mutableLongStateOf(0L) }
    var elapsed by remember { mutableLongStateOf(0L) }
    LaunchedEffect(startAt) { while (startAt > 0) { elapsed = System.currentTimeMillis() - startAt; kotlinx.coroutines.delay(500) } }
    val total = logs.sumOf { it.minutes }

    ScreenList {
        item(key = "dex_progress") { DexProgress(vm, "念力練習", "次", logs.size, "sk_shift", listOf(10, 30, 100), "重點是放鬆和專注，記一次就算一次。") }
        item {
            LifaCard(accent = p.ice) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Pinwheel(spinning = startAt > 0 || result == "moved", clockwise = direction != "ccw", size = 150.dp)
                    Text(
                        if (startAt > 0) "%02d:%02d".format(elapsed / 60000, (elapsed / 1000) % 60) else "00:00",
                        style = MaterialTheme.typography.displayMedium.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka), color = p.ink, modifier = Modifier.padding(top = 6.dp),
                    )
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (TK_DIRS + Option("still", "靜止")).forEach { o -> app.everley.lifaos.ui.components.Chip(o.label, direction == o.value, { direction = if (direction == o.value) "" else o.value }) }
                    }
                    if (startAt > 0) NookButton("結束並帶入時間", {
                        minutes = ((System.currentTimeMillis() - startAt) / 60000L).toInt().coerceAtLeast(1); startAt = 0L
                    }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.SOFT, icon = "pause", big = true)
                    else NookButton("開始意念聚焦", { startAt = System.currentTimeMillis(); elapsed = 0 }, Modifier.fillMaxWidth().padding(top = 12.dp), icon = "eye", big = true)
                    Text("放鬆眉心，把注意力輕輕放在葉片邊緣。觀察就好，不需要用力。", style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = p.ink2, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        item {
            val common = logs.groupBy { it.direction }.filterKeys { it.isNotBlank() }.maxByOrNull { it.value.size }?.key
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("練習次數" to "${logs.size}", "累積時間" to "$total 分", "最常見" to (TK_DIRS.firstOrNull { it.value == common }?.label ?: "—")).forEach { (k, v) ->
                    Column(Modifier.weight(1f).clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp)).background(p.surface).padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(k, style = MaterialTheme.typography.labelSmall, color = p.ink2)
                        Text(v, style = MaterialTheme.typography.titleLarge.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka), color = p.ink)
                    }
                }
            }
        }
        item {
            LifaCard(accent = p.ice) {
                Text("記一次練習", style = MaterialTheme.typography.titleMedium, color = p.ink)
                ChoiceChipRow(TK_TOOLS.map { ChipOption(it, it) }, tool, { tool = it })
                Stepper(minutes, { minutes = it }, Modifier.fillMaxWidth(), min = 1, max = 120, step = 5, label = "分鐘")
                ChoiceChipRow(TK_RESULTS.map { ChipOption(it.value, it.label) }, result, { result = it })
                TkConditions(cond) { cond = it }
                OutlinedTextField(feeling, { app.everley.lifaos.audio.SoundFx.type(); feeling = it }, Modifier.fillMaxWidth(), label = { Text("手上的感覺（溫熱、刺麻、壓力…）") })
                OutlinedTextField(note, { app.everley.lifaos.audio.SoundFx.type(); note = it }, Modifier.fillMaxWidth(), label = { Text("備註（可空白）") })
                Spacer(Modifier.height(8.dp))
                NookButton("記下來", {
                    val log = TkLogEntity(id = TimeUtil.newId("tk"), tool = tool, minutes = minutes, result = result, note = note.trim(), direction = direction, feeling = feeling.trim())
                    vm.act("念力 $tool $minutes 分鐘", "pinwheel") { logTk(log) }
                    if (cond.values.any { it.isNotBlank() }) vm.save(app.everley.lifaos.data.local.entity.RecordEntity("tkx_" + log.id, "tkx", refId = log.id, data = cond, at = TimeUtil.nowIso()))
                    note = ""; feeling = ""
                }, Modifier.fillMaxWidth(), kind = ButtonKind.PRIMARY, icon = "pinwheel")
            }
        }
        item(key = "tkstats") { TkStats(logs, conds) }
        item { SectionHeader("紀錄 ${logs.size}") }
        if (logs.isEmpty()) item { EmptyState("還沒有紀錄。", icon = "pinwheel") }
        logs.sortedByDescending { it.at }.take(30).forEach { l ->
            item(key = l.id) {
                val dir = TK_DIRS.firstOrNull { it.value == l.direction }?.label
                ListRow("${l.tool}・${l.minutes} 分鐘", subtitle = listOfNotNull(TK_RESULTS.firstOrNull { it.value == l.result }?.label ?: l.result, dir, l.feeling.ifBlank { null }, TimeUtil.friendly(l.at), l.note.ifBlank { null }).joinToString("・"), icon = "pinwheel", onClick = { editing = l })
            }
        }
    }
    editing?.let { e ->
        CrudSheet(
            title = "編輯紀錄",
            fields = listOf(FieldSpec.Pick("tool", "工具", TK_TOOLS.map { Option(it, it) }), FieldSpec.Number("minutes", "分鐘", min = 1.0, max = 240.0), FieldSpec.Pick("result", "結果", TK_RESULTS), FieldSpec.Pick("direction", "方向", listOf(Option("", "沒注意")) + TK_DIRS), FieldSpec.Text("feeling", "手上的感覺"), FieldSpec.Text("note", "備註", multiline = true)),
            initial = mapOf("tool" to e.tool, "minutes" to e.minutes, "result" to e.result, "direction" to e.direction, "feeling" to e.feeling, "note" to e.note),
            onDismiss = { editing = null }, icon = "pinwheel", isNew = false,
            onSave = { v -> vm.save(e.copy(tool = v.str("tool"), minutes = v.int("minutes").coerceAtLeast(1), result = v.str("result"), direction = v.str("direction"), feeling = v.str("feeling"), note = v.str("note"))); null },
            onDelete = { vm.delete(e) },
        )
    }
}

// ───────────────────────────── 塔羅 ─────────────────────────────

/** 塔羅：抽一張牌，牌面會決定今天的共鳴類別（也會讓「塔羅」技能成長）。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TarotScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val decks = vm.rows("tarotDecks") { it.tarotDeckDao().observeAll() }
    val cards = vm.rows("tarotCards") { it.tarotCardDao().observeAll() }
    val readings = vm.rows("tarotReadings") { it.tarotReadingDao().observeAll() }
    val player by vm.player.collectAsStateWithLifecycle()
    var question by rememberSaveable { mutableStateOf("") }
    var last by remember { mutableStateOf<TarotDraw?>(null) }
    var editDeck by remember { mutableStateOf<TarotDeckEntity?>(null) }
    var noteFor by remember { mutableStateOf<app.everley.lifaos.data.local.entity.TarotReadingEntity?>(null) }
    var newDeck by remember { mutableStateOf(false) }
    var editCard by remember { mutableStateOf<TarotCardEntity?>(null) }
    var showCards by rememberSaveable { mutableStateOf(false) }
    var three by remember { mutableStateOf<List<TarotDraw>>(emptyList()) }
    // 抽之前先洗牌、切牌、自己挑；0 是沒在抽
    var stage by remember { mutableIntStateOf(0) }
    var got by remember { mutableStateOf<List<TarotDraw>>(emptyList()) }
    if (stage > 0) TarotStage(vm, if (stage == 3) listOf("過去", "現在", "未來") else listOf(""), got, readings, onDraw = { if (stage == 3) vm.tarotThree(question.trim()) else vm.tarot(question.trim()) }) { stage = 0; got = emptyList() }
    LaunchedEffect(Unit) { vm.tarotDraws.collect { last = it; three = emptyList(); if (stage > 0) got = listOf(it) } }
    LaunchedEffect(Unit) { vm.tarotSpreads.collect { three = it; last = null; if (stage > 0) got = it } }
    LaunchedEffect(Unit) { if (last == null) last = vm.repo.todaysCard() }
    val selected = decks.firstOrNull { it.selected } ?: decks.firstOrNull()

    var seg by rememberSaveable(scope.sub) { mutableStateOf(scope.sub.ifBlank { "daily" }) }
    ScreenList {
        item { app.everley.lifaos.ui.components.SegTabs(listOf(ChipOption("daily", "每日", "cards"), ChipOption("spread", "牌陣", "grid"), ChipOption("spell", "小魔法", "wand")), seg, { seg = it }) }
        if (seg == "spread") { item(key = "spread") { SpreadTab(vm, decks) }; return@ScreenList }
        if (seg == "spell") { item(key = "spell") { SpellTab(vm) }; return@ScreenList }
        item(key = "dex_progress") { DexProgress(vm, "塔羅圖鑑", "張", readings.map { it.cardId }.distinct().size, "sk_witch", listOf(22, 39, 78), "每日一牌和三張牌陣抽到的牌都會收進來。", total = cards.size) }
        item { ChoiceChipRow(decks.map { ChipOption(it.id, it.name, "cards") }, selected?.id.orEmpty(), { id -> vm.exec { selectDeck(id) } }) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("新增牌組", { newDeck = true }, kind = ButtonKind.GHOST, icon = "plus")
                selected?.let { d -> NookButton("編輯牌組", { editDeck = d }, kind = ButtonKind.GHOST, icon = "edit") }
            }
        }
        item { DailyTarotCard(last) { got = emptyList(); stage = 1 } }
        item {
            LifaCard(accent = selected?.colorHex?.let { hexColor(it) } ?: p.indigo) {
                OutlinedTextField(question, { app.everley.lifaos.audio.SoundFx.type(); question = it }, Modifier.fillMaxWidth(), label = { Text("想問的事（可空白）") })
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("抽一張", { got = emptyList(); stage = 1 }, Modifier.weight(1f), kind = ButtonKind.INDIGO, icon = "cards", big = true)
                    NookButton("三張牌", { got = emptyList(); stage = 3 }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "cards", big = true)
                }
                if (app.everley.lifaos.data.repository.tarotSerious(question)) Hint("重要的決定再多問一個人：家人、醫師，或懂這件事的人。", Modifier.padding(top = 6.dp))
                Hint("一張牌決定今天的共鳴；三張牌看過去、現在、未來。", Modifier.padding(top = 4.dp))
                player.resonanceToday()?.let { Hint("今日共鳴：${LifaTags.name(it)}（${player.resonanceSrc}）", Modifier.padding(top = 6.dp)) }
            }
        }
        if (three.isNotEmpty()) item(key = "three") {
            LifaCard(accent = p.indigo) {
                Text("三張牌", style = MaterialTheme.typography.titleMedium, color = p.ink)
                three.forEachIndexed { i, d ->
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.Top) {
                        LifaIcon(d.card.art.ifBlank { "cards" }, null, size = 24.dp, tint = p.inkOf(p.indigo))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${listOf("過去", "現在", "未來")[i]}・${d.card.name}${if (d.reading.reversed) "（逆位）" else ""}", style = MaterialTheme.typography.titleSmall, color = p.ink)
                            Text(if (d.reading.reversed) d.card.reversed else d.card.upright, style = MaterialTheme.typography.bodySmall, color = p.ink2)
                        }
                    }
                }
            }
        }
        last?.let { d ->
            item(key = "draw_" + d.reading.id) {
                LifaCard(accent = p.star) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LifaIcon("cards", null, size = 28.dp, tint = p.inkOf(p.star))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${d.card.name}${if (d.reading.reversed) "（逆位）" else ""}", style = MaterialTheme.typography.titleLarge, color = p.ink)
                            Text(d.card.nameEn, style = MaterialTheme.typography.labelMedium, color = p.ink3)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) { d.card.keywords.forEach { TagChip(it) } }
                    Text(if (d.reading.reversed) d.card.reversed else d.card.upright, style = MaterialTheme.typography.bodyLarge, color = p.ink)
                    SeenBefore(readings.filter { it.cardId == d.card.id && it.id != d.reading.id }.sortedByDescending { it.at })
                    Hint("今天的共鳴換成「${LifaTags.name(app.everley.lifaos.data.repository.tarotResonance(d.card.number, d.card.nameEn))}」了。", Modifier.padding(top = 6.dp))
                }
            }
        }
        if (readings.isNotEmpty()) {
            item { SectionHeader("抽牌紀錄 ${readings.size}") }
            readings.sortedByDescending { it.at }.take(20).forEach { r ->
                item(key = r.id) {
                    val c = cards.firstOrNull { it.id == r.cardId }
                    ListRow((c?.name ?: "一張牌") + if (r.reversed) "（逆位）" else "", subtitle = TimeUtil.friendly(r.at) + (if (r.question.isNotBlank()) "・${r.question}" else "") + if (r.note.isNotBlank()) "\n${r.note}" else "", icon = "cards", iconTint = p.indigo, onClick = { noteFor = r })
                }
            }
        }
        val drawn = readings.map { it.cardId }.toSet()
        item { SectionHeader("塔羅圖鑑 ${cards.count { it.id in drawn }}/${cards.size}") { NookButton(if (showCards) "收起" else "展開", { showCards = !showCards }, kind = ButtonKind.GHOST) } }
        if (showCards) cards.sortedBy { it.number }.forEach { c ->
            item(key = c.id) {
                val got = c.id in drawn
                val seen = readings.count { it.cardId == c.id }
                ListRow(if (got) "${c.name}　${c.nameEn}" else "？？？（${if (c.minor) "小阿爾克那" else "大阿爾克那"}）", subtitle = if (seen > 0) "遇到過 $seen 次・${c.upright}" else "抽到過一次就會收進圖鑑", icon = if (got) c.art.ifBlank { "cards" } else "lock", iconTint = if (got) p.indigo else p.line, onClick = { editCard = c })
            }
        }
    }

    noteFor?.let { r ->
        val c = cards.firstOrNull { it.id == r.cardId }
        CrudSheet(
            title = (c?.name ?: "一張牌") + if (r.reversed) "（逆位）" else "", fields = listOf(FieldSpec.Text("note", "解讀筆記", multiline = true, placeholder = "這張牌想對我說…"), FieldSpec.Text("question", "當時想問的事")),
            initial = mapOf("note" to r.note, "question" to r.question), onDismiss = { noteFor = null }, icon = "cards", isNew = false,
            note = if (r.reversed) "逆位在假設法則裡，代表舊劇本正在退場：我允許它離開。" else "這張牌正在確認：我已經走在 4D 的時間線上。",
            onSave = { v -> vm.save(r.copy(note = v.str("note").trim(), question = v.str("question").trim()), "解讀筆記"); null }, onDelete = { vm.delete(r) },
        )
    }
    if (newDeck || editDeck != null) {
        val base = editDeck ?: TarotDeckEntity(id = TimeUtil.newId("td"), name = "")
        CrudSheet(
            title = if (editDeck == null) "新增牌組" else "編輯牌組",
            fields = listOf(FieldSpec.Text("name", "牌組名稱", required = true), FieldSpec.Text("note", "備註"), FieldSpec.ColorPick("colorHex", "顏色")),
            initial = mapOf("name" to base.name, "note" to base.note, "colorHex" to base.colorHex),
            onDismiss = { newDeck = false; editDeck = null }, icon = "cards", isNew = editDeck == null,
            onSave = { v -> vm.save(base.copy(name = v.str("name").trim(), note = v.str("note"), colorHex = v.str("colorHex").ifBlank { base.colorHex }), v.str("name").trim()); null },
            onDelete = editDeck?.let { e -> { vm.delete(e) } },
        )
    }
    editCard?.let { c ->
        CrudSheet(
            title = "編輯牌義",
            fields = listOf(FieldSpec.Text("name", "名稱", required = true), FieldSpec.Text("nameEn", "英文名"), FieldSpec.Lines("keywords", "關鍵字"), FieldSpec.Text("upright", "正位", multiline = true), FieldSpec.Text("reversed", "逆位", multiline = true)),
            initial = mapOf("name" to c.name, "nameEn" to c.nameEn, "keywords" to c.keywords, "upright" to c.upright, "reversed" to c.reversed),
            onDismiss = { editCard = null }, icon = "cards", isNew = false,
            onSave = { v -> vm.save(c.copy(name = v.str("name").trim(), nameEn = v.str("nameEn"), keywords = v.list("keywords"), upright = v.str("upright"), reversed = v.str("reversed")), v.str("name").trim()); null },
        )
    }
}

// ───────────────────────────── 水晶與月相 ─────────────────────────────

/** 水晶與月相：今天的月相、淨化提醒，以及新月／滿月儀式紀錄。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrystalsScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val crystals = vm.rows("crystals") { it.crystalDao().observeAll() }
    val rituals = vm.rows("moonRituals") { it.moonRitualDao().observeAll() }
    val ritualTemplates = vm.rows("ritualTemplates") { it.ritualTemplateDao().observeAll() }
    val playerState by vm.player.collectAsStateWithLifecycle()
    val carry = playerState.carryCrystalId
    var intention by app.everley.lifaos.ui.components.rememberDraft("ritual:will")
    var ritual by app.everley.lifaos.ui.components.rememberDraft("ritual:did")
    var editing by remember { mutableStateOf<CrystalEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    val age = TimeUtil.moonAge()
    val phase = TimeUtil.moonPhase(age)
    val today = TimeUtil.today()

    ScreenList {
        item(key = "solar") { SolarCard() }
        item(key = "dex_progress") { DexProgress(vm, "水晶收藏", "顆", crystals.size, "sk_star", listOf(5, 10, 20), "新增一顆水晶，觀星技能也會一起成長。") }
        item {
            LifaCard(accent = p.indigo) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MoonGlyph(age, size = 56.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("今天是${phase.zh}", style = MaterialTheme.typography.titleLarge, color = p.ink)
                        Text("下一個新月 ${TimeUtil.nextPhaseDate(false)}・滿月 ${TimeUtil.nextPhaseDate(true)}", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                    }
                }
                when {
                    TimeUtil.isNewMoonWindow(age) -> Hint("新月前後適合許願、寫下新的意圖。", Modifier.padding(top = 6.dp))
                    TimeUtil.isFullMoonWindow(age) -> Hint("滿月前後適合感謝、放下，也適合淨化水晶。", Modifier.padding(top = 6.dp))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(intention, { app.everley.lifaos.audio.SoundFx.type(); intention = it }, Modifier.fillMaxWidth(), label = { Text("意圖") })
                OutlinedTextField(ritual, { app.everley.lifaos.audio.SoundFx.type(); ritual = it }, Modifier.fillMaxWidth(), label = { Text("做了什麼小儀式") })
                if (ritualTemplates.isNotEmpty()) FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ritualTemplates.filter { it.moon == "任何月相" || it.moon == phase.zh || (it.moon.contains("新月") && TimeUtil.isNewMoonWindow(age)) || (it.moon.contains("滿月") && TimeUtil.isFullMoonWindow(age)) }
                        .forEach { r -> PillToggle(r.name, ritual == r.name, { ritual = r.name }, icon = "moon", accent = p.indigo) }
                }
                Spacer(Modifier.height(8.dp))
                NookButton("記下這次儀式", {
                    if (intention.isNotBlank() || ritual.isNotBlank()) {
                        val i = intention.trim(); val r = ritual.trim()
                        vm.exec { logMoonRitual(i, r) }
                        intention = ""; ritual = ""
                    }
                }, Modifier.fillMaxWidth(), kind = ButtonKind.INDIGO, icon = "moon")
            }
        }
        if (crystals.isNotEmpty()) item {
            LifaCard(accent = p.sakura) {
                Text("今天帶哪一顆出門？", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    crystals.forEach { c -> PillToggle(c.name, carry == c.id, { val id = if (carry == c.id) "" else c.id; if (id.isNotBlank()) app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.CRYSTAL); vm.exec { setCarryCrystal(id) } }, icon = "gem", accent = hexColor(c.colorHex)) }
                }
                crystals.firstOrNull { it.id == carry }?.let { Hint("今天陪著你的是${it.name}：${it.meaning}", Modifier.padding(top = 6.dp)) }
            }
        }
        item { AddHeader("水晶 ${crystals.size}", { creating = true }) }
        if (crystals.isEmpty()) item { EmptyState("還沒有水晶。", icon = "gem", action = { NookButton("放一顆進來", { creating = true }, icon = "plus") }) }
        crystals.forEach { c ->
            item(key = c.id) {
                val last = runCatching { java.time.LocalDate.parse(c.lastCleansedAt) }.getOrNull()
                val dueIn = last?.let { c.cleanseEveryDays - TimeUtil.daysBetween(it, today).toInt() }
                LifaCard(accent = hexColor(c.colorHex), onClick = { editing = c }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        app.everley.lifaos.ui.art.GemArt(c.colorHex, size = 40.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.name + if (carry == c.id) "・今天帶著" else "", style = MaterialTheme.typography.titleMedium, color = p.ink)
                            if (c.meaning.isNotBlank()) Hint(c.meaning)
                        }
                    }
                    Text(
                        when { last == null -> "還沒淨化過"; dueIn != null && dueIn <= 0 -> "可以淨化了"; else -> "$dueIn 天後再淨化" },
                        style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    NookButton("淨化好了", { val id = c.id; vm.exec { cleanseCrystal(id) } }, kind = ButtonKind.SOFT, icon = "drop", cue = app.everley.lifaos.audio.Cue.CRYSTAL)
                }
            }
        }
        if (rituals.isNotEmpty()) {
            item { SectionHeader("儀式紀錄") }
            rituals.sortedByDescending { it.date }.take(20).forEach { r ->
                item(key = r.id) { ListRow("${r.date}・${r.phase}", subtitle = listOf(r.intention, r.ritual).filter { it.isNotBlank() }.joinToString("・"), icon = "moon", iconTint = p.indigo) }
            }
        }
    }
    if (creating || editing != null) {
        val base = editing ?: CrystalEntity(id = TimeUtil.newId("cy"), name = "", acquiredAt = TimeUtil.todayKey())
        CrudSheet(
            title = if (editing == null) "新增水晶" else "編輯水晶",
            fields = listOf(
                FieldSpec.Text("name", "名稱", required = true), FieldSpec.Text("meaning", "意義"), FieldSpec.ColorPick("colorHex", "顏色"),
                FieldSpec.Text("size", "大小"), FieldSpec.Number("cleanseEveryDays", "幾天淨化一次", min = 1.0, max = 365.0),
                FieldSpec.Date("acquiredAt", "入手日"), FieldSpec.Text("note", "備註", multiline = true),
            ),
            initial = mapOf("name" to base.name, "meaning" to base.meaning, "colorHex" to base.colorHex, "size" to base.size, "cleanseEveryDays" to base.cleanseEveryDays, "acquiredAt" to base.acquiredAt, "note" to base.note),
            onDismiss = { creating = false; editing = null }, icon = "gem", isNew = editing == null,
            onSave = { v -> vm.save(base.copy(name = v.str("name").trim(), meaning = v.str("meaning"), colorHex = v.str("colorHex").ifBlank { base.colorHex }, size = v.str("size"), cleanseEveryDays = v.int("cleanseEveryDays").coerceAtLeast(1), acquiredAt = v.str("acquiredAt"), note = v.str("note")), v.str("name").trim()); null },
            onDelete = editing?.let { e -> { vm.delete(e) } },
        )
    }
}

/** 每日一牌（網頁版）：還沒抽時是一張斜紋牌背，點一下翻面；翻開後是木框牌面。低刺激模式不翻轉。 */
@Composable
private fun DailyTarotCard(d: TarotDraw?, onDraw: () -> Unit) {
    val p = LifaTheme.colors
    val motion = LifaTheme.motion
    val rot by androidx.compose.animation.core.animateFloatAsState(if (d != null) 180f else 0f, androidx.compose.animation.core.tween(if (motion.enabled) 600 else 0), label = "flip")
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(168.dp, 252.dp).graphicsLayer { rotationY = rot; cameraDistance = 16f * density }
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
                .background(if (rot <= 90f) p.mix(p.indigo, 0.35f) else p.surface)
                .border(4.dp, p.wood, androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
                .clickable(enabled = d == null, onClick = onDraw),
            contentAlignment = Alignment.Center,
        ) {
            if (rot <= 90f) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                    val step = 16.dp.toPx()
                    var x = -size.height
                    while (x < size.width) {
                        drawLine(p.surface.copy(alpha = 0.55f), androidx.compose.ui.geometry.Offset(x, size.height), androidx.compose.ui.geometry.Offset(x + size.height, 0f), strokeWidth = 5.dp.toPx())
                        x += step
                    }
                }
                Box(Modifier.size(64.dp).clip(androidx.compose.foundation.shape.CircleShape).background(p.star), contentAlignment = Alignment.Center) { LifaIcon("star", null, size = 34.dp, tint = p.indigo) }
            } else if (d != null) {
                Column(Modifier.graphicsLayer { rotationY = 180f }.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (d.reading.reversed) "逆位" else "正位", style = MaterialTheme.typography.labelSmall, color = p.ink3)
                    LifaIcon(d.card.art.ifBlank { "cards" }, null, size = 64.dp, tint = p.inkOf(p.indigo), modifier = Modifier.padding(vertical = 14.dp).graphicsLayer { rotationZ = if (d.reading.reversed) 180f else 0f })
                    Text(d.card.name, style = MaterialTheme.typography.titleLarge, color = p.ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Text(d.card.nameEn, style = MaterialTheme.typography.labelSmall, color = p.ink3, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
        Text(if (d == null) "點一下翻開今天的牌・每天一張，慢慢收集。" else "今天的牌已經翻開了，明天再來。", style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = p.ink2, modifier = Modifier.padding(top = 10.dp))
    }
}
