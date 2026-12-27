// File: app/src/main/java/app/everley/lifaos/ui/screens/dice/CampMore.kt
package app.everley.lifaos.ui.screens.dice

import app.everley.lifaos.data.repository.campEnd
import app.everley.lifaos.ui.screens.daily.recs
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.zIndex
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
import app.everley.lifaos.data.content.Foe
import app.everley.lifaos.data.content.TrpgBook
import app.everley.lifaos.data.content.TrpgMore
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.screens.tea.TextEditSheet
import kotlin.random.Random

/** 戰役的流水帳：開打、打倒、找到線索、玩完一場，都自己記一筆 */
internal const val CAMPLOG = "trpg_log"
internal fun LifaViewModel.campLog(camp: String, text: String, icon: String = "scroll") = exec { save(RecordEntity(TimeUtil.newId("tl"), CAMPLOG, text, refId = camp, tag = icon, at = TimeUtil.nowIso())) }

/** 主持人的那張紙：下一場、還沒找到的線索、倒數鐘、遭遇、臨時要用的東西 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GmBoard(vm: LifaViewModel, c: RecordEntity, bits: List<RecordEntity>, party: List<RecordEntity>, onTurn: () -> Unit) {
    val p = LifaTheme.colors; val clocks = vm.recs("trpg_clock").filter { it.refId == c.id }.sortedBy { it.sortOrder }; var clock by remember { mutableStateOf<RecordEntity?>(null) }; var quick by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val next = bits.filter { it.tag == "scene" && it.state.isBlank() }.minByOrNull { it.sortOrder }; val clue = bits.filter { it.tag == "clue" && it.state.isBlank() }; val npc = bits.filter { it.tag == "npc" && it.state != "gone" }
        LifaCard(accent = p.star) {
            Text(next?.let { "接下來：${it.title}" } ?: "接下來還沒決定", style = MaterialTheme.typography.titleLarge, color = p.ink); if (next?.body?.isNotBlank() == true) Text(next.body, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 4.dp)) else Hint(if (next == null) "沒有準備也可以開始。從一個人想要一樣東西講起就好。" else "")
            if (next != null) NookButton("這場玩完了", { vm.save(next.copy(state = "done")); vm.campLog(c.id, "玩完了「${next.title}」", "check"); SoundFx.play(Cue.STAMP) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "check")
            if (clue.isNotEmpty()) { Text("還沒給出去的線索", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 14.dp)); clue.take(5).forEach { x -> Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(18.dp)).background(p.surface2).clickable(onClickLabel = "給出去了") { vm.save(x.copy(state = "found")); vm.campLog(c.id, "找到線索：${x.title}", "search"); SoundFx.play(Cue.CHEST) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("search", null, size = 20.dp); Text(x.title, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f).padding(horizontal = 10.dp)); Text("給了", style = MaterialTheme.typography.labelMedium, color = p.ink2) } } }
            if (npc.isNotEmpty()) { Text("在場的人", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 14.dp)); npc.take(4).forEach { x -> Text("${x.title}　${x.body.lines().firstOrNull().orEmpty()}", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 4.dp)) } }
        }
        LifaCard { Row(verticalAlignment = Alignment.CenterVertically) { Text("倒數鐘", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); NookButton("加一個", { clock = RecordEntity(TimeUtil.newId("ck"), "trpg_clock", refId = c.id, num2 = 6.0, sortOrder = clocks.size) }, kind = ButtonKind.SOFT, icon = "plus", small = true) }
            if (clocks.isEmpty()) Hint("一件正在逼近的事：儀式快完成了、守衛要換班了。點一下填一格，滿了就發生。") else FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { clocks.forEach { k -> val n = k.num2.toInt().coerceAtLeast(2); val on = k.num.toInt()
                Column(Modifier.width(92.dp).combinedClickable(onLongClickLabel = "改這個鐘", onLongClick = { clock = k }) { val v = if (on >= n) 0 else on + 1; vm.save(k.copy(num = v.toDouble())); SoundFx.play(if (v == n) Cue.FATE else Cue.WHEEL_TICK); if (v == n) { vm.campLog(c.id, "時間到了：${k.title}", "clock"); LifaMessenger.banner("${k.title}發生了", c.title, "clock") } }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.size(78.dp)) { val r = size.minDimension / 2; for (i in 0 until n) { val a = -90f + 360f / n * i; drawArc(if (i < on) (if (on >= n) p.coral else p.indigo) else p.surface2, a + 1.5f, 360f / n - 3f, true) }; drawCircle(p.surface, r * 0.34f); drawCircle(p.line, r - 1.dp.toPx(), style = Stroke(2.dp.toPx())) }
                    Text(k.title, style = MaterialTheme.typography.labelMedium, color = p.ink, textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.padding(top = 4.dp)); Text("$on / $n", style = MaterialTheme.typography.labelSmall, fontFamily = Fredoka, color = p.ink3) } } } }
        FightCard(vm, c, party, onTurn)
        LifaCard { Text("臨時要一個", style = MaterialTheme.typography.titleMedium, color = p.ink); FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { (TrpgBook.tables.keys.toList() + "「可以嗎？」").forEach { n -> Chip(n, false, { SoundFx.play(Cue.SHUFFLE); quick = "$n：" + if (n.startsWith("「")) TrpgMore.rule() else TrpgBook.pick(TrpgBook.tables.getValue(n)) }) } }
            if (quick.isNotBlank()) Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(20.dp)).background(p.surface2).padding(14.dp)) { Text(quick, style = MaterialTheme.typography.bodyLarge, color = p.ink); Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("記進日誌", { vm.campLog(c.id, quick, "sparkle"); quick = ""; SoundFx.play(Cue.PENCIL) }, kind = ButtonKind.SOFT, small = true); NookButton("變成人物或線索", { val npc1 = quick.startsWith("人物"); vm.save(RecordEntity(TimeUtil.newId("tb"), DiceRec.BIT, quick.substringAfter("：").take(18), quick.substringAfter("："), refId = c.id, tag = if (npc1) "npc" else "clue", sortOrder = bits.size, at = TimeUtil.nowIso())); quick = "" }, kind = ButtonKind.GHOST, small = true) } } }
        LifaCard { Text("難度小抄", style = MaterialTheme.typography.titleMedium, color = p.ink); TrpgMore.DIFF.forEach { (n, t) -> Row(Modifier.padding(top = 5.dp)) { Text("$n", fontFamily = Fredoka, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.width(44.dp)); Text(t, style = MaterialTheme.typography.bodyMedium, color = p.ink2) } } }
    }
    clock?.let { k -> val new = clocks.none { it.id == k.id }; CrudSheet("倒數鐘", listOf(FieldSpec.Text("t", "什麼事會發生", required = true), FieldSpec.Pick("n", "分成幾格", listOf("4", "6", "8", "10", "12").map { Option(it, "$it 格") })), mapOf("t" to k.title, "n" to "${k.num2.toInt()}"), { clock = null }, { v -> vm.save(k.copy(title = v.str("t").trim(), num2 = v.str("n").toDoubleOrNull() ?: 6.0, num = k.num.coerceAtMost(v.str("n").toDoubleOrNull() ?: 6.0))); null }, icon = "clock", isNew = new, onDelete = if (new) null else ({ vm.delete(k) })) }
}

@Composable
private fun FightCard(vm: LifaViewModel, c: RecordEntity, party: List<RecordEntity>, onTurn: () -> Unit) {
    val p = LifaTheme.colors; val lv = party.map { it.d("lv").toIntOrNull() ?: 1 }.ifEmpty { listOf(1) }.average().toInt().coerceAtLeast(1); var hard by rememberSaveable { mutableStateOf("1") }; var land by rememberSaveable { mutableStateOf("") }; var got by remember { mutableStateOf<List<Pair<Foe, Int>>>(emptyList()) }; var book by remember { mutableStateOf(false) }
    LifaCard(accent = p.coral) {
        Text("來一場遭遇", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("${party.size.coerceAtLeast(1)} 個人、平均 $lv 級。每一隻都有不用打的辦法。")
        SegTabs(listOf(ChipOption("0", "輕鬆"), ChipOption("1", "剛好"), ChipOption("2", "很難")), hard, { hard = it }, Modifier.padding(top = 8.dp)); ChoiceChipRow(listOf(ChipOption("", "哪裡都可以")) + TrpgMore.LANDS.map { ChipOption(it, it) }, land, { land = it }, Modifier.padding(top = 6.dp))
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("丟出來", { got = TrpgMore.fight(party.size, lv, hard.toInt(), land); SoundFx.play(Cue.SHUFFLE) }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "swirl"); NookButton("怪物圖鑑", { book = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "book") }
        got.forEach { (f, n) -> FoeRow(f, n) }
        if (got.isNotEmpty()) NookButton("請牠們上場", { val r = Random(System.nanoTime()); vm.exec { got.forEach { (f, n) -> repeat(n) { i -> save(foeSeat(c.id, f, if (n > 1) " ${i + 1}" else "", r)) } } }; vm.campLog(c.id, "遇到了" + got.joinToString("、") { "${it.first.name}${if (it.second > 1) "×${it.second}" else ""}" }, "sword"); got = emptyList(); SoundFx.play(Cue.ALLY); onTurn() }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "sword")
    }
    if (book) TeaSheet({ book = false }) { Text("怪物圖鑑 ${TrpgMore.foes.size}", style = MaterialTheme.typography.titleLarge, color = p.ink); ChoiceChipRow(listOf(ChipOption("", "全部")) + TrpgMore.LANDS.map { ChipOption(it, it) }, land, { land = it }, Modifier.padding(vertical = 8.dp)); androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().height(480.dp)) { val l = TrpgMore.foes.filter { land.isBlank() || land in it.lands }.sortedBy { it.lv }; items(l.size) { i -> Column(Modifier.clickable(onClickLabel = "加進這一場") { got = got + (l[i] to 1); book = false; SoundFx.play(Cue.PICK) }) { FoeRow(l[i], 1) } } } }
}
internal fun foeSeat(camp: String, f: Foe, no: String, r: Random) = RecordEntity(TimeUtil.newId("tn"), DiceRec.TURN, f.name + no, refId = camp, num = (r.nextInt(20) + 1 + f.lv / 2).toDouble(), num2 = f.hp.toDouble(), data = mapOf("max" to "${f.hp}", "color" to "#EF6F61", "pc" to "", "ac" to "${f.ac}", "atk" to "${f.atk}", "dmg" to f.dmg.substringBefore(' '), "lv" to "${f.lv}"))

@Composable
internal fun FoeRow(f: Foe, n: Int) {
    val p = LifaTheme.colors; var open by remember(f.name) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(p.surface2).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(f.name + if (n > 1) " ×$n" else "", style = MaterialTheme.typography.titleMedium, color = p.ink); Text("${f.lv} 級・血 ${f.hp}・護甲 ${f.ac}・+${f.atk}・${f.dmg}", style = MaterialTheme.typography.labelMedium, color = p.ink2) }; IconCircleButton(if (open) "x" else "search", if (open) "收起來" else "看${f.name}", { open = !open; SoundFx.play(Cue.FOLD_OPEN) }, size = 38.dp) }
        if (open) listOf("怎麼打" to f.how, "弱點" to f.weak, "想要" to f.want, "不打也可以" to f.peace).forEach { (k, v) -> Row(Modifier.padding(top = 5.dp)) { Text(k, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.width(78.dp)); Text(v, style = MaterialTheme.typography.bodyMedium, color = p.ink) } }
    }
}

/** 骰桌裡要跳去別的 App 時用的 */
internal val LocalJump = androidx.compose.runtime.staticCompositionLocalOf<(String) -> Unit> { {} }

/** 戰役日誌：一條一條的事，可以自己補，最後寫成一段故事 */
@Composable
internal fun LogBoard(vm: LifaViewModel, c: RecordEntity, party: List<RecordEntity>) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val l = vm.recs(CAMPLOG).filter { it.refId == c.id }.sortedByDescending { it.at }; var add by remember { mutableStateOf(false) }; var tale by remember { mutableStateOf("") }; var edit by remember { mutableStateOf<RecordEntity?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("記一句", { add = true }, Modifier.weight(1f), icon = "edit"); NookButton("寫成故事", { tale = storyOf(c, party.map { it.title }, l.asReversed()) }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "scroll", enabled = l.isNotEmpty()) }
        val go = LocalJump.current
        if (c.state == "over") LifaCard(accent = p.star) { Text("這場走完了", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("${c.d("ended").replace("-", "/")} 結團，故事收在下面。"); NookButton("貼到茶話", { val t = storyOf(c, party.map { it.title }, l.asReversed()); app.everley.lifaos.ui.screens.tea.TeaShare.put("「${c.title}」走完了。\n" + t.take(400), c.images.take(1)); go("tea/compose/share") }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.SAKURA, icon = "teacup") }
        else if (l.size >= 3) NookButton("結團，把故事收好", { val t = storyOf(c, party.map { it.title }, l.asReversed()); val ocs = party.count { it.refId.isNotBlank() }; vm.did("走完了「${c.title}」", "crown", if (ocs > 0 && app.everley.lifaos.data.repository.Joins.on("camp_oc")) "記在戰役日誌和 OC 的經歷" else "記在戰役日誌", if (ocs > 0) "oc" else "dice/camp") { campEnd(c.id, t); app.everley.lifaos.data.repository.Gain() }; SoundFx.play(Cue.FANFARE) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "crown")
        if (l.isEmpty()) EmptyState("還沒有紀錄。遇到怪物、找到線索、玩完一場，會自己記進來。", icon = "scroll")
        l.groupBy { it.at.take(10) }.forEach { (d, x) -> LifaCard { Text(d.replace("-", "/"), style = MaterialTheme.typography.labelLarge, color = p.ink2); x.asReversed().forEach { r -> Row(Modifier.fillMaxWidth().clickable { edit = r }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(r.tag.ifBlank { "scroll" }, null, size = 20.dp); Text(r.title, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(start = 10.dp)) } } } }
        val old = vm.recs("trpg_story").filter { it.refId == c.id }.sortedByDescending { it.at }; old.forEach { s -> LifaCard(accent = p.sakura, onClick = { tale = s.body }) { Text(s.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(s.body, style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 3, overflow = TextOverflow.Ellipsis) } }
    }
    if (add) TextEditSheet("發生了什麼", "", "記下來", { add = false }, 3) { t -> if (t.isNotBlank()) vm.campLog(c.id, t.trim(), "edit"); add = false }
    edit?.let { r -> CrudSheet("這一句", listOf(FieldSpec.Text("t", "發生了什麼", required = true, multiline = true)), mapOf("t" to r.title), { edit = null }, { v -> vm.save(r.copy(title = v.str("t").trim())); null }, icon = "scroll", isNew = false, onDelete = { vm.delete(r) }) }
    if (tale.isNotBlank()) { var t by remember(tale) { mutableStateOf(tale) }; TeaSheet({ tale = "" }) { Text("這一段的故事", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("照日誌串起來的草稿，改成你喜歡的樣子。"); app.everley.lifaos.ui.screens.tea.TeaField(t, { t = it }, "", Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(max = 420.dp), lines = 8)
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("收好", { vm.save(RecordEntity(TimeUtil.newId("ts"), "trpg_story", "${c.title}・${TimeUtil.today().toString().replace("-", "/")}", t, refId = c.id, at = TimeUtil.nowIso()), "這段故事"); tale = "" }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check"); NookButton("傳出去", { ShareOut.text(ctx, t, c.title) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "send") } } }
}
/** 把日誌串成一段話：同一種事情連在一起說，不會每句都從「然後」開始 */
internal fun storyOf(c: RecordEntity, who: List<String>, l: List<RecordEntity>): String {
    val days = l.groupBy { it.at.take(10) }; val open = listOf("那天的事，從這裡開始。", "後來想起來，一切都從這裡起頭。", "事情是這樣的。"); val link = listOf("接著，", "沒過多久，", "再往前走，", "這時候，", "", "後來，", "")
    val sb = StringBuilder(); if (c.body.isNotBlank()) sb.append(c.body.trim()).append("\n\n"); if (who.isNotEmpty()) sb.append("${who.joinToString("、")}在同一張桌子邊坐下。${open[Math.floorMod(c.id.hashCode(), 3)]}\n\n")
    days.values.forEachIndexed { d, x -> val p = StringBuilder(); if (d > 0) p.append("又是另一天。"); x.forEachIndexed { i, r -> val t = r.title.trim().trimEnd('。'); val s = when { t.startsWith("遇到了") -> "他們遇到了${t.removePrefix("遇到了")}。"; t.startsWith("找到線索：") -> "有人發現了一件事：${t.removePrefix("找到線索：")}。"; t.startsWith("玩完了") -> "「${t.removePrefix("玩完了").trim('「', '」')}」就這樣過去了。"; t.startsWith("打倒了") -> "最後，${t.removePrefix("打倒了")}倒了下來。"; t.startsWith("時間到了：") -> "而該來的還是來了：${t.removePrefix("時間到了：")}。"; else -> "$t。" }; p.append(if (i == 0 || s.startsWith("最後")) s else link[(i + d) % link.size] + s) }; sb.append(p).append("\n\n") }
    return sb.toString().trim()
}

/** 角色的成長：等級、經驗、休息、法術格、錢和重量 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GrowCard(vm: LifaViewModel, r: RecordEntity) {
    val p = LifaTheme.colors; val lv = r.d("lv").toIntOrNull() ?: 1; val xp = r.d("xp").toIntOrNull() ?: 0; val need = TrpgMore.need(lv); val gold = r.d("gold").toIntOrNull() ?: 0; val slot = r.d("slot").toIntOrNull() ?: 0; val max = r.d("slots").toIntOrNull() ?: 0; val spells = r.d("spells").split("\n").filter { it.isNotBlank() }; val kg = r.d("items").lines().sumOf { l -> Regex("([\\d.]+)\\s*(?:kg|公斤)").find(l)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0 }; val cap = (r.d("s_力量").toIntOrNull() ?: 10) * 7
    var edit by remember { mutableStateOf(false) }; var pay by remember { mutableStateOf(false) }
    LifaCard(accent = p.star) {
        Row(verticalAlignment = Alignment.CenterVertically) { Text("$lv 級", style = MaterialTheme.typography.headlineSmall, color = p.ink); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { LifaProgressBar(xp / need.toFloat(), color = p.star, height = 10.dp); Text("經驗 $xp / $need", style = MaterialTheme.typography.labelMedium, color = p.ink2) }; NookButton(if (xp >= need) "升級" else "+25", { if (xp >= need) { val up = Random.nextInt(8) + 1 + TrpgBook.mod("d20", r.d("s_體質").toIntOrNull() ?: 10).coerceAtLeast(0); vm.save(r.copy(num = r.num + up, num2 = r.num2 + up).with("lv" to "${lv + 1}", "xp" to "${xp - need}", "slots" to if (max > 0) "${max + 1}" else "")); SoundFx.play(Cue.LEVEL); LifaMessenger.banner("${r.title}升到 ${lv + 1} 級，血量多了 $up", "角色卡", "crown") } else { vm.save(r.with("xp" to "${xp + 25}")); SoundFx.play(Cue.COIN_IN) } }, kind = if (xp >= need) ButtonKind.STAR else ButtonKind.SOFT, small = true) }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("歇一下", { vm.save(r.copy(num = (r.num + r.num2 / 2).coerceAtMost(r.num2))); SoundFx.play(Cue.TEA) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "teacup", small = true); NookButton("睡一晚", { vm.save(r.copy(num = r.num2).with("cond" to "", "slot" to "0")); SoundFx.play(Cue.TEA) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "bed", small = true) }
        if (max > 0) Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) { Text("法術格", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.width(64.dp)); FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { (0 until max).forEach { i -> val used = i < slot; Box(Modifier.size(28.dp).rotate(45f).clip(RoundedCornerShape(7.dp)).background(if (used) p.surface2 else p.indigo).clickable(onClickLabel = if (used) "還沒用" else "用掉一格") { vm.save(r.with("slot" to "${if (used) i else i + 1}")); SoundFx.play(Cue.CRYSTAL, gain = 0.6f) }) } } }
        spells.forEach { s -> Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(p.surface2).clickable(onClickLabel = "施展") { if (max > 0 && slot >= max) LifaMessenger.banner("法術格用完了，睡一晚就會回來", r.title, "wand") else { if (max > 0) vm.save(r.with("slot" to "${slot + 1}")); SoundFx.play(Cue.CRYSTAL); LifaMessenger.banner(s.substringAfter("：", "").ifBlank { "施展了" }, s.substringBefore("："), "wand") } }.padding(12.dp)) { LifaIcon("wand", null, size = 20.dp); Column(Modifier.padding(start = 10.dp)) { Text(s.substringBefore("："), style = MaterialTheme.typography.titleSmall, color = p.ink); if ("：" in s) Text(s.substringAfter("："), style = MaterialTheme.typography.bodySmall, color = p.ink2) } } }
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("bells", null, size = 24.dp); Text(" $gold 枚", style = MaterialTheme.typography.titleMedium, fontFamily = Fredoka, color = p.ink, modifier = Modifier.weight(1f).clickable { pay = true }); if (r.tag == "d20" && kg > 0) Text("背了 %.1f / %d 公斤".format(kg, cap), style = MaterialTheme.typography.labelMedium, color = if (kg > cap) p.inkOf(p.coral) else p.ink2); NookButton("法術和招式", { edit = true }, kind = ButtonKind.GHOST, icon = "edit", small = true) }
        if (kg > cap) Hint("太重了，走路會慢一半。")
    }
    if (pay) CrudSheet("錢袋", listOf(FieldSpec.Number("n", "現在有幾枚", max = 9_999_999.0)), mapOf("n" to gold.toDouble()), { pay = false }, { v -> vm.save(r.with("gold" to "${v.int("n")}")); SoundFx.play(Cue.COIN_IN); null }, icon = "bells", isNew = false)
    if (edit) CrudSheet("法術和招式", listOf(FieldSpec.Number("slots", "一天有幾格法術（沒有就 0）", max = 30.0), FieldSpec.Lines("l", "一行一個", "名字：會發生什麼事"), FieldSpec.Number("lv", "等級", min = 1.0, max = 30.0), FieldSpec.Number("xp", "經驗", max = 99999.0)), mapOf("slots" to max.toDouble(), "l" to spells, "lv" to lv.toDouble(), "xp" to xp.toDouble()), { edit = false }, { v -> vm.save(r.with("slots" to "${v.int("slots")}", "spells" to v.list("l").joinToString("\n"), "lv" to "${v.int("lv")}", "xp" to "${v.int("xp")}")); null }, icon = "wand", isNew = false)
}
