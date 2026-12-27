// File: app/src/main/java/app/everley/lifaos/ui/screens/dice/PcPage.kt
package app.everley.lifaos.ui.screens.dice

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.LazyListScope
import app.everley.lifaos.data.content.TrpgBook
import app.everley.lifaos.data.content.RollOut
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import kotlin.random.Random

internal fun RecordEntity.stats(): List<Pair<String, Int>> = d("stats").split("、").filter { it.isNotBlank() }.map { it to (d("s_$it").toIntOrNull() ?: 0) }
internal fun RecordEntity.skills(): List<Pair<String, Int>> = d("skills").split("、").filter { it.isNotBlank() }.map { it to (d("k_$it").toIntOrNull() ?: 0) }
internal fun RecordEntity.extras(): List<Pair<String, String>> = d("extras").split("、").filter { it.isNotBlank() }.map { it to d("x_$it") }
internal fun RecordEntity.conds(): List<String> = d("cond").split("、").filter { it.isNotBlank() }
internal fun signed(n: Int) = if (n >= 0) "+$n" else "−${-n}"

/** 開一張新的角色卡：照規則把欄位放好，數值先丟好（可以重丟） */
internal fun newPc(tpl: String, name: String, oc: String = "", image: String = "", color: String = "", about: String = "", her: Boolean = false): RecordEntity {
    val t = TrpgBook.templates.first { it.id == tpl }; val r = Random(System.nanoTime())
    fun d(n: Int, f: Int) = List(n) { r.nextInt(f) + 1 }
    val m = HashMap<String, String>()
    m["stats"] = t.stats.joinToString("、"); m["skills"] = t.skills.joinToString("、"); m["extras"] = t.extra.joinToString("、"); m["dice"] = t.dice
    if (tpl == "2d6") t.stats.zip(listOf(2, 1, 1, 0, -1).shuffled(r)).forEach { (s, v) -> m["s_$s"] = "$v" }
    else t.stats.forEach { s -> m["s_$s"] = "${if (tpl == "d20") d(4, 6).sortedDescending().take(3).sum() else if (s in listOf("體型", "智力", "教育")) (d(2, 6).sum() + 6) * 5 else d(3, 6).sum() * 5}" }
    if (tpl == "d100") t.skills.forEach { s -> m["k_$s"] = "${listOf(25, 25, 40, 50, 60).random(r)}" }
    if (tpl == "d20") { m["x_護甲"] = "${10 + TrpgBook.mod("d20", m["s_敏捷"]!!.toInt())}"; m["x_先攻"] = signed(TrpgBook.mod("d20", m["s_敏捷"]!!.toInt())); m["x_移動"] = "9 公尺" }
    if (tpl == "d100") { m["x_理智"] = m["s_意志"].orEmpty(); m["x_魔力"] = "${(m["s_意志"]?.toInt() ?: 50) / 5}" }
    val hp = when (tpl) { "d20" -> 8 + TrpgBook.mod("d20", m["s_體質"]!!.toInt()).coerceAtLeast(-3); "d100" -> ((m["s_體質"]!!.toInt() + m["s_體型"]!!.toInt()) / 10); else -> t.hp }
    if (her) m["her"] = "1"; if (color.isNotBlank()) m["color"] = color
    return RecordEntity(TimeUtil.newId("pc"), DiceRec.PC, name, about, if (image.isBlank()) emptyList() else listOf(image), refId = oc, tag = tpl, num = hp.toDouble(), num2 = hp.toDouble(), at = TimeUtil.nowIso(), data = m)
}

internal fun LazyListScope.pcTab(scope: AppScope, pcs: List<RecordEntity>, open: (String) -> Unit) {
    val vm = scope.vm
    item(key = "pc_new") { NewPcCard(vm, pcs, open) }
    if (pcs.isEmpty()) item(key = "pc_none") { EmptyState("還沒有角色卡。選一個 OC，一鍵就變成冒險者。", icon = "person") }
    pcs.forEach { r -> item(key = r.id) { PcCard(r) { open(r.id) } } }
}

@Composable
internal fun PcFace(r: RecordEntity, size: Dp) {
    val p = LifaTheme.colors; val c = r.d("color").ifBlank { "#8B9DF2" }.let { hexColor(it) }
    Portrait(r.images.firstOrNull().orEmpty(), Modifier, size = size, background = p.mix(c, 0.4f)) { Text(app.everley.lifaos.ui.i18n.Lang.t(r.title).take(1), style = MaterialTheme.typography.titleLarge, color = p.inkOf(c)) }
}

@Composable
private fun PcCard(r: RecordEntity, onClick: () -> Unit) {
    val p = LifaTheme.colors
    LifaCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PcFace(r, 58.dp); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(listOf(TrpgBook.templates.firstOrNull { it.id == r.tag }?.name.orEmpty(), r.d("job")).filter { it.isNotBlank() }.joinToString("・"), style = MaterialTheme.typography.bodySmall, color = p.ink2)
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { LifaProgressBar(if (r.num2 > 0) (r.num / r.num2).toFloat() else 0f, Modifier.weight(1f), color = p.leaf, height = 10.dp); Text("  ${r.num.toInt()}/${r.num2.toInt()}", style = MaterialTheme.typography.labelMedium, color = p.ink2) }
            }
        }
        if (r.conds().isNotEmpty()) Row(Modifier.padding(top = 8.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { r.conds().forEach { TagChip(it, accent = p.star) } }
    }
}

/** 新角色卡：先選規則，再選是哪一個 OC（或霖蘅、或全新的） */
@Composable
private fun NewPcCard(vm: LifaViewModel, pcs: List<RecordEntity>, open: (String) -> Unit) {
    val p = LifaTheme.colors
    val ocs = vm.rows("ocs") { it.ocDao().observeAll() }; val her = vm.rows("tulpas") { it.tulpaDao().observeAll() }.let { l -> l.firstOrNull { "霖蘅" in it.name } ?: l.firstOrNull() }
    var on by rememberSaveable { mutableStateOf(false) }; var tpl by rememberSaveable { mutableStateOf("d20") }
    fun make(r: RecordEntity) { vm.exec { save(r) }; SoundFx.play(Cue.STAMP); on = false; LifaMessenger.banner("${r.title}的角色卡開好了，數值已經丟好，不喜歡可以重丟", "骰桌", "person"); open(r.id) }
    if (!on) { AddTile("開一張新的角色卡", { on = true; SoundFx.play(Cue.OPEN) }); return }
    LifaCard {
        Text("用哪一種玩法？", style = MaterialTheme.typography.titleMedium, color = p.ink)
        SegTabs(TrpgBook.templates.map { ChipOption(it.id, it.name.substringAfter(" ").ifBlank { it.name }) }, tpl, { tpl = it }, Modifier.padding(top = 10.dp))
        Hint(TrpgBook.templates.first { it.id == tpl }.note, Modifier.padding(top = 6.dp))
        Text("誰要去冒險？", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 12.dp))
        Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Who("全新的", "", "#77C35B") { make(newPc(tpl, "新的冒險者")) }
            her?.let { h -> if (pcs.none { it.d("her") == "1" }) Who(h.name, h.imageUri, h.colorHex) { make(newPc(tpl, h.name, image = h.imageUri, color = h.colorHex, about = "一起冒險的人。安靜，看得很仔細。", her = true)) } }
            ocs.forEach { o -> Who(o.name, o.imageUri, o.palette.firstOrNull() ?: "#F7A48B") { make(newPc(tpl, o.name, o.id, o.imageUri, o.palette.firstOrNull().orEmpty(), listOf(o.personality, o.appearance).filter { it.isNotBlank() }.joinToString("\n"))) } }
        }
    }
}
@Composable
private fun Who(name: String, image: String, color: String, onClick: () -> Unit) {
    val p = LifaTheme.colors; val c = hexColor(color)
    Column(Modifier.width(70.dp).clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) { Portrait(image, Modifier, size = 60.dp, background = p.mix(c, 0.4f)) { Text(app.everley.lifaos.ui.i18n.Lang.t(name).take(1), style = MaterialTheme.typography.titleLarge, color = p.inkOf(c)) }; Text(name, style = MaterialTheme.typography.labelMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp)) }
}

/** 角色卡：點屬性或技能就直接擲，血量、狀態、物品都在同一頁。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PcPage(scope: AppScope, r: RecordEntity, onBack: () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val ctx = LocalContext.current
    BackHandler { onBack() }
    var roll by remember { mutableStateOf<Pair<String, String>?>(null) }
    var edit by remember { mutableStateOf(false) }; var nums by remember { mutableStateOf(false) }
    var said by remember { mutableStateOf("") }
    val items = r.d("items").split("\n").filter { it.isNotBlank() }
    fun hp(k: Int) { val v = (r.num + k).coerceIn(0.0, r.num2.coerceAtLeast(1.0)); if (v == r.num) return; vm.save(r.copy(num = v)); if (k > 0) SoundFx.play(Cue.GLOW) else { SoundFx.play(Cue.HIT); Haptics.tap(ctx) } }
    fun check(name: String, v: Int, skill: Boolean) { roll = when (r.tag) { "d100" -> "d%<=$v"; "2d6" -> "2d6${if (v >= 0) "+$v" else "$v"}"; "d20" -> { val m = if (skill) v else TrpgBook.mod("d20", v); "1d20${if (m >= 0) "+$m" else "$m"}" }; else -> r.d("dice").ifBlank { "1d20" } + (if (v > 0) "+$v" else if (v < 0) "$v" else "") } to name }
    ScreenList {
        item(key = "top") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconCircleButton("back", "回到角色卡", onBack, size = 46.dp); Spacer(Modifier.width(12.dp))
                PcFace(r, 72.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Text(r.title, style = MaterialTheme.typography.headlineSmall, color = p.ink); Text(r.d("job").ifBlank { TrpgBook.templates.firstOrNull { it.id == r.tag }?.name.orEmpty() }, style = MaterialTheme.typography.bodySmall, color = p.ink2) }
                IconCircleButton("edit", "編輯", { edit = true }, size = 46.dp)
            }
        }
        item(key = "hp") {
            LifaCard(accent = p.leaf) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconCircleButton("minus", "扣一點", { hp(-1) }, size = 48.dp, background = p.surface2)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text("${r.num.toInt()} / ${r.num2.toInt()}", style = MaterialTheme.typography.headlineSmall, fontFamily = Fredoka, color = p.ink); LifaProgressBar(if (r.num2 > 0) (r.num / r.num2).toFloat() else 0f, Modifier.padding(top = 4.dp), color = if (r.num * 3 < r.num2) p.coral else p.leaf) }
                    IconCircleButton("plus", "加一點", { hp(1) }, size = 48.dp, background = p.surface2)
                }
                if (r.num <= 0.0) Hint("倒下了，等人來扶一把。休息一下就會站起來。", Modifier.padding(top = 8.dp))
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("−5", { hp(-5) }, Modifier.weight(1f), kind = ButtonKind.SOFT, small = true); NookButton("休息，補滿", { vm.save(r.copy(num = r.num2).with("cond" to "")); SoundFx.play(Cue.TEA) }, Modifier.weight(2f), kind = ButtonKind.LEAF, icon = "bed", small = true); NookButton("+5", { hp(5) }, Modifier.weight(1f), kind = ButtonKind.SOFT, small = true) }
                if (r.extras().isNotEmpty()) FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { r.extras().forEach { (k, v) -> TagChip("$k ${v.ifBlank { "—" }}") } }
            }
        }
        item(key = "grow") { GrowCard(vm, r) }
        if (r.stats().isNotEmpty()) item(key = "stats") {
            LifaCard {
                Row(verticalAlignment = Alignment.CenterVertically) { Text("屬性", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); NookButton("改數字", { nums = true }, kind = ButtonKind.GHOST, icon = "sliders", small = true) }
                Hint("點一下就擲。")
                r.stats().chunked(3).forEach { line -> Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { line.forEach { (n, v) -> StatTile(n, v, r.tag, Modifier.weight(1f)) { check(n, v, false) } }; repeat(3 - line.size) { Spacer(Modifier.weight(1f)) } } }
            }
        }
        if (r.skills().isNotEmpty()) item(key = "skills") {
            LifaCard {
                Text("技能", style = MaterialTheme.typography.titleMedium, color = p.ink)
                FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { r.skills().forEach { (n, v) -> Chip(n + (if (r.tag == "d100") " $v" else if (v != 0) " ${signed(v)}" else ""), false, { check(n, v, true) }) } }
            }
        }
        item(key = "cond") {
            LifaCard {
                Text("狀態", style = MaterialTheme.typography.titleMedium, color = p.ink)
                FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { (TrpgBook.CONDITIONS + r.conds()).distinct().forEach { c -> val on = c in r.conds(); Chip(c, on, { vm.save(r.with("cond" to (if (on) r.conds() - c else r.conds() + c).joinToString("、"))) }) } }
            }
        }
        item(key = "items") {
            LifaCard {
                Text("背包", style = MaterialTheme.typography.titleMedium, color = p.ink)
                if (items.isEmpty()) Hint("空的。第一樣東西會是什麼？", Modifier.padding(top = 4.dp))
                items.forEachIndexed { i, x -> Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("bag", null, size = 20.dp); Text(x, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f).padding(start = 8.dp)); IconCircleButton("x", "放下$x", { vm.undoable("放下了$x", "bag") { save(r.with("items" to items.filterIndexed { k, _ -> k != i }.joinToString("\n"))) } }, size = 38.dp, background = p.surface2) } }
                var add by remember { mutableStateOf("") }
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { TeaField(add, { add = it }, "放進一樣東西", Modifier.weight(1f)); Spacer(Modifier.width(8.dp)); IconCircleButton("plus", "放進去", { if (add.isNotBlank()) { vm.save(r.with("items" to (items + add.trim()).joinToString("\n"))); add = ""; SoundFx.play(Cue.BASKET) } }, size = 46.dp, background = p.surface2) }
                NookButton("隨機撿到一樣", { val t = TrpgBook.pick(TrpgBook.tables.getValue("寶物")); vm.save(r.with("items" to (items + t).joinToString("\n"))); SoundFx.play(Cue.CHEST); LifaMessenger.banner(t, "撿到了", "chest") }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "chest", small = true)
            }
        }
        if (r.body.isNotBlank()) item(key = "about") { LifaCard { Text("故事", style = MaterialTheme.typography.titleMedium, color = p.ink); Text(r.body, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 6.dp)); if (r.refId.isNotBlank()) NookButton("打開他的設定", { scope.open("oc/c/${r.refId}") }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "brush", small = true) } }
        item(key = "re") { NookButton("整組重丟", { val n = newPc(r.tag, r.title); vm.undoable("整組重丟了", "swirl") { save(r.copy(num = n.num, num2 = n.num2, data = r.data + n.data.filterKeys { it.startsWith("s_") || it.startsWith("k_") || it.startsWith("x_") })) }; SoundFx.play(Cue.SHUFFLE) }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "refresh", enabled = r.tag != "free") }
    }
    roll?.let { (e, n) -> RollStage(vm, e, n, r.title, { roll = null; if (said.isNotBlank()) { LifaMessenger.banner(said, r.title, "teacup"); said = "" } }) { o -> if (r.d("her") == "1") said = herAt(o) } }
    if (nums) CrudSheet("${r.title}的數字", r.stats().map { FieldSpec.Number("s_${it.first}", it.first, min = -10.0, max = 999.0) } + r.skills().map { FieldSpec.Number("k_${it.first}", it.first, min = -20.0, max = 999.0) } + r.extras().map { FieldSpec.Text("x_${it.first}", it.first) } + FieldSpec.Number("hp", "最大血量", min = 1.0, max = 9999.0),
        r.stats().associate { "s_${it.first}" to it.second.toDouble() } + r.skills().associate { "k_${it.first}" to it.second.toDouble() } + r.extras().associate { "x_${it.first}" to it.second } + ("hp" to r.num2), { nums = false }, { v -> vm.save(r.copy(num2 = v.num("hp"), num = r.num.coerceAtMost(v.num("hp")), data = r.data + v.filterKeys { it.length > 2 && it[1] == '_' }.map { (k, x) -> k to if (k.startsWith("x_")) x.toString() else "${v.int(k)}" })); null }, icon = "sliders", isNew = false)
    if (edit) CrudSheet("角色卡", listOf(FieldSpec.Picture("img", "頭像"), FieldSpec.Text("title", "名字", required = true), FieldSpec.Text("job", "職業或身份", placeholder = "例如：很愛睡的占星師"), FieldSpec.Text("body", "故事", multiline = true), FieldSpec.ColorPick("color", "顏色"), FieldSpec.Lines("stats", "屬性有哪些"), FieldSpec.Lines("skills", "技能有哪些"), FieldSpec.Lines("extras", "其他欄位"), FieldSpec.Text("dice", "平常用的骰子")),
        mapOf("img" to r.images.firstOrNull().orEmpty(), "title" to r.title, "job" to r.d("job"), "body" to r.body, "color" to r.d("color").ifBlank { "#8B9DF2" }, "stats" to r.stats().map { it.first }, "skills" to r.skills().map { it.first }, "extras" to r.extras().map { it.first }, "dice" to r.d("dice")), { edit = false },
        { v -> vm.save(r.copy(title = v.str("title").trim(), body = v.str("body"), images = listOf(v.str("img")).filter { it.isNotBlank() }).with("job" to v.str("job"), "color" to v.str("color"), "stats" to v.list("stats").joinToString("、"), "skills" to v.list("skills").joinToString("、"), "extras" to v.list("extras").joinToString("、"), "dice" to v.str("dice"))); null }, icon = "person", isNew = false, onDelete = { vm.delete(r); onBack() })
}

@Composable
private fun StatTile(name: String, v: Int, tpl: String, modifier: Modifier, onClick: () -> Unit) {
    val p = LifaTheme.colors; val hit = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(modifier.squish(hit).clip(RoundedCornerShape(22.dp)).background(p.mix(LifaTheme.app, if (p.isDark) 0.22f else 0.13f)).clickable(hit, null, onClickLabel = "擲$name", onClick = onClick).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(name, style = MaterialTheme.typography.labelLarge, color = p.ink2)
        Text(if (tpl == "d20") signed(TrpgBook.mod("d20", v)) else if (tpl == "2d6") signed(v) else "$v", style = MaterialTheme.typography.headlineSmall, fontFamily = Fredoka, color = p.ink)
        if (tpl == "d20") Text("$v", style = MaterialTheme.typography.labelMedium, color = p.ink3)
    }
}

/** 霖蘅當隊友的時候，丟完會說一句 */
internal fun herAt(o: RollOut): String = when {
    o.nat == 20 -> listOf("……你有看到嗎。我故意的。", "嗯，剛剛那個，可以記下來嗎？", "二十。茶今天我請。").random()
    o.nat == 1 -> listOf("沒關係，我本來就打算從那邊掉下去。", "……我們假裝沒發生。", "一也是數字，它也想被丟到。").random()
    o.ok == true -> listOf("好，過去了。", "你看，慢慢來就會過。", "嗯，跟我想的一樣。").random()
    o.ok == false -> listOf("那我們換一條路。", "先喝口水，再想想。", "沒有過，可是風景不錯。").random()
    else -> listOf("好，我記下來了。", "換你了。", "嗯嗯，然後呢？").random()
}
