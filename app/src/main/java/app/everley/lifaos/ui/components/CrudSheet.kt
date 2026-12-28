// File: app/src/main/java/app/everley/lifaos/ui/components/CrudSheet.kt
package app.everley.lifaos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.ui.theme.LifaShape
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import java.time.LocalDate
import java.time.LocalTime

data class Option(val value: String, val label: String)

/** 表單欄位描述：每張資料表的新增／編輯畫面都由這份清單產生。 */
sealed interface FieldSpec {
    val key: String
    val label: String
    val hint: String

    data class Text(override val key: String, override val label: String, override val hint: String = "", val placeholder: String = "", val required: Boolean = false, val multiline: Boolean = false) : FieldSpec
    data class Number(override val key: String, override val label: String, override val hint: String = "", val min: Double = 0.0, val max: Double = 1_000_000_000.0, val decimals: Int = 0) : FieldSpec
    data class Toggle(override val key: String, override val label: String, override val hint: String = "") : FieldSpec
    /** 單選（選項少時排成膠囊，多時排成清單） */
    data class Pick(override val key: String, override val label: String, val options: List<Option>, override val hint: String = "") : FieldSpec
    /** 多選膠囊 */
    data class Chips(override val key: String, override val label: String, val options: List<Option>, override val hint: String = "") : FieldSpec
    data class ColorPick(override val key: String, override val label: String, val palette: List<String> = DEFAULT_SWATCHES, override val hint: String = "") : FieldSpec
    /** 一行一項的清單（例如明信片語錄、轉盤選項） */
    data class Lines(override val key: String, override val label: String, override val hint: String = "一行一項") : FieldSpec
    data class Date(override val key: String, override val label: String, override val hint: String = "") : FieldSpec
    /** 拍一張或從相簿選。頭像裁成圓的；東西的照片（[round] = false）留方的，也留得比較大張 */
    data class Picture(override val key: String, override val label: String, override val hint: String = "", val round: Boolean = true) : FieldSpec
    data class Time(override val key: String, override val label: String, override val hint: String = "") : FieldSpec

    companion object {
        val DEFAULT_SWATCHES = listOf("#0CC6B8", "#56BA5A", "#9DFFB0", "#81F1F7", "#C48D3F", "#FDC0C7", "#FFF563", "#8B9DF2", "#F7A48B", "#B8A7E8", "#7FCBEA", "#E8C27A")
    }
}

/** 表單的值：String／Double／Boolean／List<String>。 */
typealias FormValues = Map<String, Any?>

fun FormValues.str(k: String): String = (this[k] as? String).orEmpty()
fun FormValues.num(k: String): Double = when (val v = this[k]) { is Number -> v.toDouble(); is String -> v.toDoubleOrNull() ?: 0.0; else -> 0.0 }
fun FormValues.int(k: String): Int = num(k).toInt()
fun FormValues.long(k: String): Long = num(k).toLong()
fun FormValues.bool(k: String): Boolean = this[k] as? Boolean ?: false
@Suppress("UNCHECKED_CAST")
fun FormValues.list(k: String): List<String> = (this[k] as? List<String>).orEmpty()

/**
 * 萬用新增／編輯／刪除底部表單（拇指區優先、所有按鈕 ≥ 48dp）。
 * onSave 回傳錯誤訊息（null 代表成功並關閉）；刪除要再按一次確認，語氣溫和，沒有紅色警告。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrudSheet(
    title: String,
    fields: List<FieldSpec>,
    initial: FormValues,
    onDismiss: () -> Unit,
    onSave: (FormValues) -> String?,
    modifier: Modifier = Modifier,
    icon: String = "edit",
    note: String = "",
    isNew: Boolean = true,
    onDelete: (() -> Unit)? = null,
    /** 滑掉的時候要不要留草稿；PIN 這種不該留在手機裡的就不留 */
    keep: Boolean = true,
    /** 記得上次填的：哪幾格。新增的時候自動帶進來，可以一鍵不要 */
    recall: Set<String> = emptySet(),
    /** 這張表單叫什麼（記上次填的用）；不寫就用標題 */
    form: String = title,
    /** 要不要把上次填的帶進來；預設只有新增的時候 */
    fill: Boolean = isNew,
) {
    val p = LifaTheme.colors
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // 打到一半滑掉也不會不見：和原本不一樣的欄位一直留著，下次打開接著寫
    val draft = remember { draftKey(title, fields, initial, isNew) }
    val left = remember { if (!keep) emptyMap<String, Any?>() else Drafts.get(draft).filterKeys { k -> fields.any { it.key == k } } }
    var again by remember { mutableStateOf(left.isNotEmpty()) }
    var round by remember { mutableIntStateOf(0) }
    // 上次填的：只補還沒有內容、或只是預設值的那幾格
    val last = remember { if (!fill || recall.isEmpty()) emptyMap() else FormMemory.get(form).filter { (k, v) -> k in recall && !FormMemory.blank(v) && !Drafts.same(v, initial[k]) && fields.any { it.key == k } } }
    var brought by remember { mutableStateOf(last.keys - left.keys) }
    val values = remember { mutableStateMapOf<String, Any?>().apply { putAll(initial); putAll(last); putAll(left) } }
    var all by remember { mutableStateOf(fields.size <= 6) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { SoundFx.play(Cue.SHEET_UP) }

    ModalBottomSheet(
        onDismissRequest = {
            SoundFx.play(Cue.SHEET_DOWN)
            if (Drafts.has(draft)) LifaMessenger.banner("寫到一半的先留著，再打開就在", title, "feather")
            onDismiss()
        },
        sheetState = state,
        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
        containerColor = p.surface,
        modifier = modifier,
    ) {
        // 「收好」固定在最下面，鍵盤打開也在手邊；欄位自己捲
        Column(Modifier.fillMaxWidth().imePadding().navigationBarsPadding().padding(horizontal = LifaTheme.sizes.gutter).padding(bottom = 14.dp)) {
        Column(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState())) {
            val app = LifaTheme.app
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(p.mix(app, 0.16f)).padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(app), contentAlignment = Alignment.Center) { LifaIcon(icon, null, size = 19.dp, tint = androidx.compose.ui.graphics.Color.White) }
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, color = p.ink)
            }
            if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = p.ink2, modifier = Modifier.padding(top = 10.dp))
            if (again) DraftNote(if (isNew) "重新寫" else "回到原本的", Modifier.padding(top = 12.dp)) { Drafts.clear(draft); values.clear(); values.putAll(initial); again = false; round++ }
            if (brought.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(20.dp)).background(p.mix(p.leaf, 0.2f)).padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                LifaIcon("refresh", null, size = 20.dp)
                Text("照上次的填好了：" + fields.filter { it.key in brought }.joinToString("、") { it.label.substringBefore('（').substringBefore('，') }, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                NookButton("不要", { brought.forEach { values[it] = initial[it] }; brought = emptySet(); round++ }, kind = ButtonKind.GHOST, small = true)
            }
            var hidden = 0
            // 紙片是白底：選項要有自己的底色，才看得出來可以點
            androidx.compose.runtime.CompositionLocalProvider(LocalOnWhite provides true) {
                androidx.compose.runtime.key(round) {
                    fields.forEachIndexed { i, f ->
                        // 欄位多的表單：先露前四個和必填、已經有內容的，其他按一下再打開
                        val has = when (val x = values[f.key]) { null, "", false -> false; is Number -> x.toDouble() != 0.0 && !isNew; is Collection<*> -> x.isNotEmpty(); is String -> !isNew && f !is FieldSpec.Pick && f !is FieldSpec.ColorPick; else -> !isNew }
                        if (!all && i > 3 && f.key !in brought && (f as? FieldSpec.Text)?.required != true && !has) { hidden++; return@forEachIndexed }
                        Spacer(Modifier.size(14.dp))
                        FieldEditor(f, values[f.key]) { v ->
                            values[f.key] = v; error = null
                            if (keep) Drafts.put(draft, values.filter { (k, x) -> !Drafts.same(x, if (k in brought) last[k] else initial[k]) })
                        }
                    }
                }
            }
            if (hidden > 0) NookButton("還有 $hidden 個可以填", { all = true }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.GHOST, icon = "plus")
            Spacer(Modifier.size(6.dp))
            }
            if (error != null) {
                Spacer(Modifier.size(8.dp))
                Text(error.orEmpty(), color = p.inkOf(p.orange), style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.tint(p.orange)).padding(12.dp))
            }
            Spacer(Modifier.size(10.dp))
            NookButton("收好", onClick = {
                val missing = fields.filterIsInstance<FieldSpec.Text>().firstOrNull { it.required && values.str(it.key).isBlank() }
                if (missing != null) { SoundFx.play(Cue.NOPE); error = "「${missing.label}」還空著，填一點點就好。"; return@NookButton }
                val msg = onSave(values.toMap())
                if (msg == null) { if (recall.isNotEmpty()) FormMemory.put(form, values.filterKeys { it in recall }); Drafts.clear(draft); onDismiss() } else { SoundFx.play(Cue.NOPE); error = msg }
            }, modifier = Modifier.fillMaxWidth(), icon = "check", big = true, cue = Cue.SAVE)
            if (onDelete != null) {
                Spacer(Modifier.size(10.dp))
                if (!confirmDelete) {
                    NookButton("不需要了，放下它", onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "trash")
                } else {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface2).padding(14.dp)) {
                        Text("要放下這一筆嗎？放下之後就不會再出現了。", style = MaterialTheme.typography.bodyMedium, color = p.ink)
                        Spacer(Modifier.size(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NookButton("放下", onClick = { Drafts.clear(draft); onDelete(); onDismiss() }, modifier = Modifier.weight(1f), kind = ButtonKind.WOOD)
                            NookButton("留著", onClick = { confirmDelete = false }, modifier = Modifier.weight(1f), kind = ButtonKind.SOFT)
                        }
                    }
                }
            }
        }
    }
}

/**
 * 同一張表單的草稿要找得回來：編輯舊的看原本的內容；新增的看標題和欄位，
 * 日期、時間、顏色這些每次預設都不一樣的不算。
 */
private fun draftKey(title: String, fields: List<FieldSpec>, initial: FormValues, isNew: Boolean): String {
    val base = fields.filter { !isNew || it is FieldSpec.Text || it is FieldSpec.Lines || it is FieldSpec.Chips }.joinToString("|") { f -> f.key + "=" + (initial[f.key]?.toString().orEmpty()) }
    return "form:$title:${fields.joinToString(",") { it.key }}:${base.hashCode()}"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FieldEditor(f: FieldSpec, value: Any?, onChange: (Any?) -> Unit) {
    val p = LifaTheme.colors
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = p.sel2, unfocusedBorderColor = p.line2, focusedContainerColor = p.paper, unfocusedContainerColor = p.paper,
        focusedTextColor = p.ink, unfocusedTextColor = p.ink, cursorColor = p.ink, focusedLabelColor = p.ink2, unfocusedLabelColor = p.ink2,
    )
    Column(Modifier.fillMaxWidth()) {
        if (f !is FieldSpec.Text && f !is FieldSpec.Number && f !is FieldSpec.Lines && f !is FieldSpec.Toggle) {
            Text(f.label, style = MaterialTheme.typography.labelLarge, color = p.ink2)
            Spacer(Modifier.size(6.dp))
        }
        when (f) {
            is FieldSpec.Text -> OutlinedTextField(
                value = value as? String ?: "", onValueChange = { SoundFx.type(); onChange(it) }, label = { Text(f.label) },
                placeholder = { if (f.placeholder.isNotEmpty()) Text(f.placeholder, color = p.ink3) },
                singleLine = !f.multiline, minLines = if (f.multiline) 3 else 1, shape = RoundedCornerShape(20.dp), colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            is FieldSpec.Number -> {
                val n = (value as? Number)?.toDouble() ?: 0.0
                var open by remember { mutableStateOf(false) }
                val step = if (f.decimals > 0) 0.5 else 1.0
                Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 60.dp).clip(RoundedCornerShape(24.dp)).background(p.surface).clickable(role = Role.Button, onClickLabel = "打數字") { open = true }.padding(start = 18.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(f.label, style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.weight(1f))
                    // 小數字用加減就好，大的數字才開數字盤
                    val small = f.max <= 1000
                    if (small) IconCircleButton("minus", "${f.label}少一點", { if (n > f.min) { SoundFx.play(Cue.TURN); onChange((n - step).coerceAtLeast(f.min)) } }, background = p.cream2)
                    Text(formatNumber(n, f.decimals).ifBlank { "0" }, style = MaterialTheme.typography.headlineSmall, color = p.ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(horizontal = 10.dp).defaultMinSize(minWidth = 44.dp))
                    if (small) IconCircleButton("plus", "${f.label}多一點", { if (n < f.max) { SoundFx.play(Cue.TURN); onChange((n + step).coerceAtMost(f.max)) } }, background = p.cream2)
                    else LifaIcon("edit", null, Modifier.padding(end = 10.dp), size = 18.dp, tint = p.ink3)
                }
                if (open) NumberPick(f.label, n, f.decimals, f.min, f.max, { open = false }) { onChange(it) }
            }
            is FieldSpec.Toggle -> ToggleRow(f.label, value as? Boolean ?: false, { onChange(it) }, subtitle = f.hint)
            is FieldSpec.Pick -> {
                val cur = value as? String ?: ""
                // 字短的就排成膠囊一眼看完；字長或太多才用清單
                if (f.options.size <= 6 || f.options.size <= 16 && f.options.all { it.label.length <= 7 }) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        f.options.forEach { o -> PillToggle(o.label, o.value == cur, { onChange(o.value) }) }
                    }
                } else {
                    val at = rememberScrollState()
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    LaunchedEffect(Unit) { val i = f.options.indexOfFirst { it.value == cur }; if (i > 2) at.scrollTo(with(density) { (48.dp * (i - 1)).roundToPx() }) }
                    Column(Modifier.fillMaxWidth().heightIn(max = 260.dp).clip(RoundedCornerShape(20.dp)).background(p.paper).border(1.dp, p.line2, RoundedCornerShape(20.dp)).verticalScroll(at)) {
                        f.options.forEach { o ->
                            val on = o.value == cur
                            Row(
                                Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).clickable(role = Role.RadioButton) { onChange(o.value) }
                                    .background(if (on) p.tint(p.mint) else Color.Transparent).padding(horizontal = 14.dp).semantics { selected = on },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(o.label, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f))
                                if (on) LifaIcon("check", null, size = 18.dp, tint = p.inkOf(p.mint))
                            }
                        }
                    }
                }
            }
            is FieldSpec.Chips -> {
                @Suppress("UNCHECKED_CAST") val cur = (value as? List<String>).orEmpty()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    f.options.forEach { o -> PillToggle(o.label, o.value in cur, { onChange(if (o.value in cur) cur - o.value else cur + o.value) }) }
                }
            }
            is FieldSpec.ColorPick -> {
                val cur = value as? String ?: ""
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    f.palette.forEach { hex ->
                        val on = hex.equals(cur, ignoreCase = true)
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(hexColor(hex)).border(if (on) 4.dp else 1.dp, if (on) p.ink else p.line, CircleShape)
                                .clickable(role = Role.RadioButton) { onChange(hex) }.semantics { contentDescription = "顏色 $hex"; selected = on },
                        )
                    }
                }
            }
            is FieldSpec.Lines -> {
                @Suppress("UNCHECKED_CAST") val cur = (value as? List<String>).orEmpty()
                var text by remember { mutableStateOf(cur.joinToString("\n")) }
                OutlinedTextField(
                    value = text, onValueChange = { t -> SoundFx.type(); text = t; onChange(t.lines().map { it.trim() }.filter { it.isNotEmpty() }) },
                    label = { Text(f.label) }, minLines = 3, shape = RoundedCornerShape(20.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth(),
                )
            }
            is FieldSpec.Picture -> PicPickerRow(value as? String ?: "", f.round) { onChange(it) }
            is FieldSpec.Date -> {
                val cur = value as? String ?: ""
                val d = runCatching { LocalDate.parse(cur) }.getOrNull() ?: LocalDate.now()
                var open by remember { mutableStateOf(false) }
                PickerRow(if (cur.isEmpty()) "選一天" else "${d.year} 年 ${d.monthValue} 月 ${d.dayOfMonth} 日・週${"一二三四五六日"[d.dayOfWeek.value - 1]}", "calendar", if (cur.isEmpty()) null else ({ onChange("") })) { open = true }
                if (open) DatePick(d, { open = false }, f.label) { onChange(it.toString()) }
            }
            is FieldSpec.Time -> {
                val cur = value as? String ?: ""
                val t = runCatching { LocalTime.parse(cur) }.getOrNull() ?: LocalTime.of(9, 0)
                var open by remember { mutableStateOf(false) }
                PickerRow(if (cur.isEmpty()) "選時間" else cur, "clock", if (cur.isEmpty()) null else ({ onChange("") })) { open = true }
                if (open) TimePick(t, { open = false }, f.label) { onChange("%02d:%02d".format(it.hour, it.minute)) }
            }
        }
        if (f.hint.isNotEmpty() && f !is FieldSpec.Toggle) Text(f.hint, style = MaterialTheme.typography.bodySmall, color = p.ink3, modifier = Modifier.padding(top = 4.dp, start = 4.dp))
    }
}

@Composable
private fun PickerRow(text: String, icon: String, onClear: (() -> Unit)? = null, onClick: () -> Unit) {
    val p = LifaTheme.colors
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp).clip(RoundedCornerShape(24.dp)).background(p.surface)
            .clickable(role = Role.Button, onClick = onClick).padding(start = 18.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LifaIcon(icon, null, size = 20.dp, tint = p.ink2)
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f))
        if (onClear != null) LifaIcon("x", "不選了", Modifier.clip(CircleShape).clickable { SoundFx.play(Cue.UNCHECK); onClear() }.padding(12.dp), size = 14.dp, tint = p.ink3)
    }
}

private fun formatNumber(v: Any?, decimals: Int): String = when (v) {
    null -> ""
    is Number -> if (decimals == 0) v.toLong().toString() else "%.${decimals}f".format(v.toDouble())
    else -> v.toString()
}
