// File: app/src/main/java/app/everley/lifaos/ui/screens/manifest/OverrideScreen.kt
package app.everley.lifaos.ui.screens.manifest

import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import app.everley.lifaos.data.local.entity.ManifestLogEntity
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.ListRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.local.entity.OverrideMode
import app.everley.lifaos.data.local.entity.RealityDomainEntity
import app.everley.lifaos.data.local.entity.RealityOverrideEntity
import app.everley.lifaos.data.repository.logSats
import app.everley.lifaos.data.repository.overrideNow
import app.everley.lifaos.data.repository.overrideTo
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.Stepper
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.num
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

private fun fmt(v: Double): String = if (v % 1.0 == 0.0) v.toLong().toString() else "%.1f".format(v)

/**
 * 現實覆寫：每個領域有幾條參數，從 3D 舊狀態滑向 4D 已實現。
 * 「立即覆寫至現實」把目前值直接設成目標，留下一枚覆寫印記。
 */
@Composable
fun OverrideScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val domains = vm.rows("domains") { it.realityDomainDao().observeAll() }
    val overrides = vm.rows("overrides") { it.realityOverrideDao().observeAll() }
    val logs = vm.rows("manifestLogs") { it.manifestLogDao().observeAll() }
    var dom by rememberSaveable { mutableStateOf("") }
    var satsMin by rememberSaveable { mutableIntStateOf(10) }
    var editing by remember { mutableStateOf<RealityOverrideEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var editDomain by remember { mutableStateOf<RealityDomainEntity?>(null) }
    var newDomain by remember { mutableStateOf(false) }
    val shown = overrides.filter { dom.isEmpty() || it.domainId == dom }.sortedBy { it.sortOrder }
    var seg by rememberSaveable { mutableStateOf("params") }
    var editLog by remember { mutableStateOf<ManifestLogEntity?>(null) }
    var quickForm by remember { mutableStateOf(false) }
    var ritual by remember { mutableStateOf<RealityOverrideEntity?>(null) }

    ScreenList {
        item { ChoiceChipRow(listOf(ChipOption("params", "覆寫參數", "sliders"), ChipOption("log", "顯化日誌 ${logs.size}", "scroll"), ChipOption("sats", "SATS", "moon")), seg, { seg = it }) }
        if (seg == "log") {
            item { AddHeader("顯化日誌", { editLog = ManifestLogEntity(id = TimeUtil.newId("ml"), overrideId = "", at = TimeUtil.nowIso()) }) }
            item { Hint("每次覆寫都會自動留下一筆。現實裡出現的徵兆、巧合，也可以自己補記。") }
            if (logs.isEmpty()) item { EmptyState("還沒有紀錄。", icon = "scroll") }
            logs.sortedByDescending { it.at }.forEach { l ->
                item(key = l.id) {
                    ListRow(
                        l.label.ifBlank { "顯化紀錄" } + if (l.fromValue.isNotBlank() || l.toValue.isNotBlank()) "：${l.fromValue} → ${l.toValue}" else "",
                        subtitle = TimeUtil.friendly(l.at) + if (l.note.isNotBlank()) "・${l.note}" else "", icon = "wand", iconTint = p.indigo, onClick = { editLog = l },
                    )
                }
            }
        }
        if (seg == "params") item {
            // 網頁版的「LAW OF ASSUMPTION 現實覆寫面板」頂部卡
            val sliders = overrides.filter { it.mode != OverrideMode.CHOICE && it.target != it.baseline }
            val avg = if (sliders.isEmpty()) 0f else sliders.map { ((it.current - it.baseline) / (it.target - it.baseline)).toFloat().coerceIn(0f, 1f) }.average().toFloat()
            val all4d = overrides.count { it.showSide == "4D" } >= overrides.size / 2
            LifaCard(accent = p.indigo) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("LAW OF ASSUMPTION", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp), color = p.ink2)
                        Text("現實覆寫面板", style = MaterialTheme.typography.headlineMedium, color = p.ink)
                        Text("按一下就是確認：它已經是我的現實。", style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = p.ink2, modifier = Modifier.padding(top = 4.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    app.everley.lifaos.ui.components.RingProgress(avg, Modifier.size(58.dp), color = p.star, stroke = 7.dp) {
                        Text("${(avg * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = p.ink)
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(50)).background(p.mix(p.ink, if (p.isDark) 0.2f else 0.08f)).padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    listOf("3D" to "3D 舊劇本", "4D" to "4D 已實現設定").forEach { (k, l) ->
                        val on = (k == "4D") == all4d
                        Text(
                            l, style = MaterialTheme.typography.labelLarge, color = if (on) p.surface else p.ink2, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(50)).background(if (on) p.ink else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable { overrides.filter { it.showSide != k }.forEach { o -> vm.save(o.copy(showSide = k)) } }.padding(vertical = 10.dp),
                        )
                    }
                }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("立即覆寫", { if (overrides.isEmpty()) LifaMessenger.banner("先新增一個覆寫參數吧", "現實覆寫", "wand") else quickForm = true }, Modifier.weight(1f), kind = ButtonKind.INDIGO, icon = "wand")
                    NookButton("顯化紀錄 ${logs.size}", { seg = "log" }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "list")
                }
            }
        }
        if (seg == "params") item { ChoiceChipRow(listOf(ChipOption("", "全部", count = overrides.size)) + domains.map { d -> ChipOption(d.id, d.name, d.icon, overrides.count { it.domainId == d.id }) }, dom, { dom = it }) }
        if (seg == "params") {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("新增領域", { newDomain = true }, kind = ButtonKind.GHOST, icon = "plus")
                domains.firstOrNull { it.id == dom }?.let { d -> NookButton("編輯「${d.name}」", { editDomain = d }, kind = ButtonKind.GHOST, icon = "edit") }
            }
        }
        item { AddHeader("覆寫參數 ${shown.size}", { creating = true }) }
        if (shown.isEmpty()) item { EmptyState("這個領域還沒有參數。", icon = "sliders") }
        shown.forEach { o -> item(key = o.id) { OverrideCard(vm, o, domains.firstOrNull { it.id == o.domainId }, onEdit = { editing = o }, onRitual = { ritual = o }) } }
        }
        if (seg == "sats") item {
            LifaCard(accent = p.indigo) {
                Hint("睡前用已經實現的畫面入睡。記一次就會讓 SATS 參數往前一格。")
                Stepper(satsMin, { satsMin = it }, Modifier.fillMaxWidth(), min = 1, max = 120, step = 5, label = "分鐘")
                NookButton("記一次 SATS", { val m = satsMin; vm.act("SATS $m 分鐘", "moon") { logSats(m) } }, Modifier.fillMaxWidth(), kind = ButtonKind.INDIGO, icon = "moon")
            }
        }
    }

    if (quickForm && overrides.isNotEmpty()) CrudSheet(
        title = "立即顯化覆寫",
        fields = listOf(
            FieldSpec.Pick("id", "覆寫參數", overrides.sortedBy { o -> domains.indexOfFirst { it.id == o.domainId } }.map { o -> Option(o.id, "${domains.firstOrNull { it.id == o.domainId }?.name.orEmpty()}｜${o.label}") }),
            FieldSpec.Text("value", "覆寫後數值（留空＝直接寫入目標值）", placeholder = "例如 100"), FieldSpec.Text("note", "我的假設語（選填）", multiline = true, placeholder = "用第一人稱現在式：我已經…"),
        ),
        initial = mapOf("id" to (shown.firstOrNull() ?: overrides.first()).id, "value" to "", "note" to ""), onDismiss = { quickForm = false }, icon = "wand", isNew = true,
        note = "選一個參數，寫下你的假設，它就會被蓋上 4D 已實現印章。",
        onSave = { v ->
            val o = overrides.firstOrNull { it.id == v.str("id") } ?: return@CrudSheet "選一個參數"
            val n = v.str("value").trim().toDoubleOrNull(); val nt = v.str("note").trim()
            vm.act("覆寫：${o.label}", "wand") { overrideTo(o.id, n, nt) }; ritual = o; null
        },
    )
    ritual?.let { o -> RitualDialog(o) { ritual = null } }
    editLog?.let { l ->
        val isNew = logs.none { it.id == l.id }
        CrudSheet(
            title = if (isNew) "補記一筆" else "編輯紀錄",
            fields = listOf(FieldSpec.Text("label", "標題", required = true, placeholder = "例如：收到意外的委託"), FieldSpec.Text("fromValue", "原本"), FieldSpec.Text("toValue", "現在"), FieldSpec.Text("note", "細節", multiline = true), FieldSpec.Date("date", "日期")),
            initial = mapOf("label" to l.label, "fromValue" to l.fromValue, "toValue" to l.toValue, "note" to l.note, "date" to (TimeUtil.dateOf(l.at)?.toString() ?: TimeUtil.todayKey())),
            onDismiss = { editLog = null }, icon = "wand", isNew = isNew,
            onSave = { v ->
                val d = runCatching { java.time.LocalDate.parse(v.str("date")) }.getOrNull()
                val at = if (d != null && d != TimeUtil.dateOf(l.at)) TimeUtil.startOfDayIso(d) else l.at.ifBlank { TimeUtil.nowIso() }
                vm.save(l.copy(label = v.str("label").trim(), fromValue = v.str("fromValue"), toValue = v.str("toValue"), note = v.str("note"), at = at), v.str("label").trim()); null
            },
            onDelete = if (isNew) null else ({ vm.delete(l) }),
        )
    }

    if (creating || editing != null) OverrideEditor(vm, editing, domains, dom) { creating = false; editing = null }
    if (newDomain || editDomain != null) {
        val base = editDomain ?: RealityDomainEntity(id = TimeUtil.newId("rd"), name = "")
        CrudSheet(
            title = if (editDomain == null) "新增領域" else "編輯領域",
            fields = listOf(FieldSpec.Text("name", "領域名稱", required = true), FieldSpec.Pick("icon", "圖示", Opts.icons), FieldSpec.ColorPick("colorHex", "顏色")),
            initial = mapOf("name" to base.name, "icon" to base.icon, "colorHex" to base.colorHex),
            onDismiss = { newDomain = false; editDomain = null }, icon = "sparkle", isNew = editDomain == null,
            note = "刪除領域時，裡面的參數會移到第一個領域，不會遺失。",
            onSave = { v -> vm.save(base.copy(name = v.str("name").trim(), icon = v.str("icon").ifBlank { "sparkle" }, colorHex = v.str("colorHex").ifBlank { base.colorHex }), v.str("name").trim()); null },
            onDelete = editDomain?.let { e -> { vm.delete(e); dom = "" } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverrideCard(vm: LifaViewModel, o: RealityOverrideEntity, d: RealityDomainEntity?, onEdit: () -> Unit, onRitual: () -> Unit) {
    val p = LifaTheme.colors
    val c = d?.colorHex?.let { hexColor(it) } ?: p.indigo
    var side by remember(o.id, o.showSide) { mutableStateOf(o.showSide) }
    var cur by remember(o.id, o.current) { mutableFloatStateOf(o.current.toFloat()) }
    LifaCard(accent = c) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(o.label, style = MaterialTheme.typography.titleMedium, color = p.ink)
                if (o.overriddenAt.isNotBlank()) Text("已覆寫・${TimeUtil.friendly(o.overriddenAt)}", style = MaterialTheme.typography.labelSmall, color = p.inkOf(c))
            }
            IconCircleButton("edit", "編輯 ${o.label}", onEdit, size = 40.dp, background = p.surface)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            PillToggle("3D 舊故事", side == "3D", { side = "3D"; vm.save(o.copy(showSide = "3D")) }, Modifier.weight(1f))
            PillToggle("4D 已實現", side == "4D", { side = "4D"; vm.save(o.copy(showSide = "4D")) }, Modifier.weight(1f), accent = c)
        }
        val motion = LifaTheme.motion
        val rot by androidx.compose.animation.core.animateFloatAsState(if (side == "4D") 180f else 0f, androidx.compose.animation.core.tween(if (motion.enabled) 420 else 0), label = "flip")
        val showing4d = rot > 90f
        val story = if (showing4d) o.story4d else o.story3d
        if (o.story3d.isNotBlank() || o.story4d.isNotBlank()) {
            Box(
                Modifier.fillMaxWidth().graphicsLayer { rotationY = rot; cameraDistance = 14f * density }
                    .clip(RoundedCornerShape(18.dp)).background(if (showing4d) p.tint(c, 0.22f) else p.surface2)
                    .clickable { app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.FLIP); val n = if (side == "3D") "4D" else "3D"; side = n; vm.save(o.copy(showSide = n)) }
                    .padding(12.dp),
            ) {
                // 裡面這層要和外面一樣寬，翻回來的時候字才會回到左邊
                Column(Modifier.fillMaxWidth().graphicsLayer { rotationY = if (showing4d) 180f else 0f }) {
                    Text(if (showing4d) "4D・已實現" else "3D・舊故事", style = MaterialTheme.typography.labelSmall, color = if (showing4d) p.inkOf(c) else p.ink3)
                    Text(story.ifBlank { "（還沒寫）" }, style = MaterialTheme.typography.bodyMedium, color = if (showing4d) p.ink else p.ink3)
                }
            }
        }
        if (o.mode == OverrideMode.CHOICE) {
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                o.options.forEach { opt -> PillToggle(opt, opt == o.choiceCurrent, { vm.save(o.copy(choiceCurrent = opt)) }, accent = c) }
            }
            if (o.choiceTarget.isNotBlank()) Hint("4D：${o.choiceTarget}", Modifier.padding(top = 4.dp))
        } else {
            Spacer(Modifier.height(6.dp))
            val lo = minOf(o.min, o.max).toFloat()
            val hi = maxOf(o.min, o.max).toFloat().let { if (it <= lo) lo + 1f else it }
            Slider(
                value = cur.coerceIn(lo, hi), onValueChange = { cur = it; app.everley.lifaos.audio.SoundFx.slide((it - lo) / (hi - lo)) }, valueRange = lo..hi,
                onValueChangeFinished = {
                    val st = o.step.takeIf { it > 0 } ?: 1.0
                    val snapped = (Math.round(cur / st) * st)
                    cur = snapped.toFloat()
                    vm.save(o.copy(current = snapped))
                },
                colors = SliderDefaults.colors(thumbColor = c, activeTrackColor = c),
            )
            Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text("3D ${fmt(o.baseline)}${o.unit}", style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.weight(1f))
                Text("現在 ${fmt(cur.toDouble())}${o.unit}", style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Text("4D ${fmt(o.target)}${o.unit}", style = MaterialTheme.typography.labelSmall, color = p.inkOf(c), modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
            }
        }
        if (o.anchorDate.isNotBlank()) app.everley.lifaos.ui.components.TagChip("時間線錨點 ${o.anchorDate}", Modifier.padding(top = 6.dp), icon = "calendar", accent = p.indigo)
        if (o.affirmation.isNotBlank()) Text("「${o.affirmation}」", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(8.dp))
        NookButton("立即覆寫至現實", { val id = o.id; vm.act("覆寫：${o.label}", "wand") { overrideNow(id) }; onRitual() }, Modifier.fillMaxWidth(), kind = ButtonKind.INDIGO, icon = "wand")
    }
}

@Composable
private fun OverrideEditor(vm: LifaViewModel, o: RealityOverrideEntity?, domains: List<RealityDomainEntity>, defaultDomain: String, onClose: () -> Unit) {
    val base = o ?: RealityOverrideEntity(id = TimeUtil.newId("ro"), domainId = defaultDomain.ifBlank { domains.firstOrNull()?.id.orEmpty() }, label = "")
    CrudSheet(
        title = if (o == null) "新增覆寫參數" else "編輯覆寫參數",
        fields = listOf(
            FieldSpec.Text("label", "參數名稱", required = true, placeholder = "例如：存款、作品數、睡眠品質"),
            FieldSpec.Pick("domainId", "領域", domains.map { Option(it.id, it.name) }),
            FieldSpec.Pick("mode", "形式", listOf(Option(OverrideMode.SLIDER, "數值滑桿"), Option(OverrideMode.CHOICE, "選項"))),
            FieldSpec.Text("unit", "單位", placeholder = "%、元、張……"),
            FieldSpec.Number("min", "最小值", min = -1_000_000_000.0, decimals = 1),
            FieldSpec.Number("max", "最大值", min = -1_000_000_000.0, decimals = 1),
            FieldSpec.Number("step", "每格", decimals = 1),
            FieldSpec.Number("baseline", "3D 舊狀態", min = -1_000_000_000.0, decimals = 1),
            FieldSpec.Number("current", "目前", min = -1_000_000_000.0, decimals = 1),
            FieldSpec.Number("target", "4D 已實現", min = -1_000_000_000.0, decimals = 1),
            FieldSpec.Lines("options", "選項（形式為選項時）"),
            FieldSpec.Text("choiceTarget", "4D 選項"),
            FieldSpec.Text("story3d", "3D 舊故事", multiline = true),
            FieldSpec.Text("story4d", "4D 已實現的故事", multiline = true),
            FieldSpec.Text("affirmation", "專屬假設語", multiline = true, placeholder = "我已經…"),
            FieldSpec.Date("anchorDate", "時間線錨點日期（選填）"),
        ),
        initial = mapOf(
            "label" to base.label, "domainId" to base.domainId, "mode" to base.mode, "unit" to base.unit, "min" to base.min, "max" to base.max,
            "step" to base.step, "baseline" to base.baseline, "current" to base.current, "target" to base.target, "options" to base.options,
            "choiceTarget" to base.choiceTarget, "story3d" to base.story3d, "story4d" to base.story4d, "affirmation" to base.affirmation, "anchorDate" to base.anchorDate,
        ),
        onDismiss = onClose, icon = "sliders", isNew = o == null,
        onSave = { v ->
            if (v.str("domainId").isBlank()) return@CrudSheet "先新增一個領域"
            val mode = v.str("mode").ifBlank { OverrideMode.SLIDER }
            if (mode == OverrideMode.CHOICE && v.list("options").size < 2) return@CrudSheet "選項形式至少要兩個選項"
            vm.save(
                base.copy(
                    label = v.str("label").trim(), domainId = v.str("domainId"), mode = mode, unit = v.str("unit"), min = v.num("min"), max = v.num("max"),
                    step = v.num("step").takeIf { it > 0 } ?: 1.0, baseline = v.num("baseline"), current = v.num("current"), target = v.num("target"),
                    options = v.list("options"), choiceTarget = v.str("choiceTarget"), choiceCurrent = base.choiceCurrent.ifBlank { v.list("options").firstOrNull().orEmpty() },
                    story3d = v.str("story3d"), story4d = v.str("story4d"), affirmation = v.str("affirmation"), anchorDate = v.str("anchorDate"),
                ),
                v.str("label").trim(),
            )
            null
        },
        onDelete = o?.let { e -> { vm.delete(e) } },
    )
}

/** 「寫入完成」儀式：4D 印章蓋下、光芒展開。低刺激模式只淡入。 */
@Composable
private fun RitualDialog(o: RealityOverrideEntity, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val motion = LifaTheme.motion
    var shown by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { shown = true; app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.WRITE_IN) }
    val sc by androidx.compose.animation.core.animateFloatAsState(if (shown || !motion.enabled) 1f else 2.2f, androidx.compose.animation.core.spring(dampingRatio = 0.45f, stiffness = 320f), label = "seal")
    val al by androidx.compose.animation.core.animateFloatAsState(if (shown) 1f else 0f, androidx.compose.animation.core.tween(if (motion.enabled) 260 else 0), label = "a")
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.paper).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (motion.enabled) app.everley.lifaos.ui.components.Sparkles(Modifier.size(180.dp))
                app.everley.lifaos.ui.art.SealArt(size = 120.dp, modifier = Modifier.graphicsLayer { scaleX = sc; scaleY = sc; alpha = al })
            }
            Text("Reality Override・寫入完成", style = MaterialTheme.typography.labelMedium, color = p.ink3, modifier = Modifier.padding(top = 6.dp))
            Text(o.label, style = MaterialTheme.typography.headlineSmall, color = p.ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            if (o.mode != OverrideMode.CHOICE) Text("${fmt(o.target)} ${o.unit}", style = MaterialTheme.typography.titleLarge, color = p.inkOf(p.leaf))
            else if (o.choiceTarget.isNotBlank()) Text(o.choiceTarget, style = MaterialTheme.typography.titleLarge, color = p.inkOf(p.leaf))
            if (o.story4d.isNotBlank()) Text(o.story4d, style = MaterialTheme.typography.bodyMedium, color = p.ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
            if (o.affirmation.isNotBlank()) Text("「${o.affirmation}」", style = MaterialTheme.typography.titleSmall, color = p.inkOf(p.indigo), textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
            Text(TimeUtil.friendly(TimeUtil.nowIso()), style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(12.dp))
            NookButton("收下這個現實", onClose, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "check", big = true)
        }
    }
}
