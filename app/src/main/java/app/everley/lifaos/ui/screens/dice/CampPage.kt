// File: app/src/main/java/app/everley/lifaos/ui/screens/dice/CampPage.kt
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
import androidx.compose.ui.zIndex
import app.everley.lifaos.data.content.TrpgBook
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import kotlin.math.roundToInt
import kotlin.random.Random

internal fun LazyListScope.campTab(scope: AppScope, camps: List<RecordEntity>, open: (String) -> Unit) {
    item(key = "camp_new") {
        var add by remember { mutableStateOf(false) }
        AddTile("開一場新的戰役", { add = true })
        val cx = androidx.compose.ui.platform.LocalContext.current; val vm0 = scope.vm; val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { u -> if (u != null) vm0.exec { val t = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { cx.contentResolver.openInputStream(u)!!.use { it.readBytes().toString(Charsets.UTF_8) } }; val ok = runCatching { app.everley.lifaos.data.repository.CampPack.open(this, t) }.isSuccess; LifaMessenger.banner(if (ok) "戰役帶進來了，原本的不會被蓋掉" else "這個檔案不是戰役檔", "骰桌", "dice") } }
        NookButton("帶一場戰役進來", { pick.launch(arrayOf("application/json", "text/plain", "*/*")) }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "folder")
        if (add) CampEdit(scope.vm, RecordEntity(TimeUtil.newId("cp"), DiceRec.CAMP, at = TimeUtil.nowIso()), true, { add = false }) {}
    }
    if (camps.isEmpty()) item(key = "camp_none") { EmptyState("還沒有戰役。可以是一個晚上的小故事，也可以是一整年的。", icon = "flag") }
    camps.sortedByDescending { it.at }.forEach { c -> item(key = c.id) {
        val p = LifaTheme.colors
        LifaCard(accent = hexColor(c.d("color").ifBlank { "#8B9DF2" }), onClick = { open(c.id) }) {
            c.images.firstOrNull()?.let { Pic(it, Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(20.dp)), edge = 700, description = c.title); Spacer(Modifier.height(10.dp)) }
            Text(c.title, style = MaterialTheme.typography.titleLarge, color = p.ink)
            if (c.body.isNotBlank()) Text(c.body, style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (c.d("next").isNotBlank()) TagChip("下次 ${c.d("next")}", Modifier.padding(top = 8.dp), icon = "calendar", accent = p.star)
        }
    } }
}

@Composable
private fun CampEdit(vm: LifaViewModel, c: RecordEntity, isNew: Boolean, onClose: () -> Unit, onGone: () -> Unit) = CrudSheet(
    if (isNew) "新的戰役" else "戰役", listOf(FieldSpec.Picture("img", "封面", round = false), FieldSpec.Text("title", "名字", required = true), FieldSpec.Text("body", "開場或大綱", multiline = true), FieldSpec.Text("sys", "用什麼規則"), FieldSpec.ColorPick("color", "顏色")),
    mapOf("img" to c.images.firstOrNull().orEmpty(), "title" to c.title, "body" to c.body, "sys" to c.d("sys"), "color" to c.d("color").ifBlank { "#8B9DF2" }), onClose,
    { v -> vm.save(c.copy(title = v.str("title").trim(), body = v.str("body"), images = listOf(v.str("img")).filter { it.isNotBlank() }).with("sys" to v.str("sys"), "color" to v.str("color"))); null }, icon = "flag", isNew = isNew, onDelete = if (isNew) null else ({ vm.delete(c); onGone() }))

private class BitKind(val id: String, val name: String, val icon: String, val states: List<Pair<String, String>>, val empty: String)
private val BITS = listOf(
    BitKind("scene", "場次", "scroll", listOf("" to "還沒玩", "done" to "玩過了"), "第一場戲會在哪裡開始？"),
    BitKind("clue", "線索", "search", listOf("" to "還沒找到", "found" to "找到了", "used" to "用上了"), "還沒有線索。先寫一個最後的祕密，再往回放三個線索。"),
    BitKind("npc", "人物", "person", listOf("" to "還活著", "ally" to "朋友", "foe" to "對手", "gone" to "離開了"), "還沒有人物。可以自己寫，也可以讓骰子生一個。"),
)

@Composable
internal fun CampPage(scope: AppScope, c: RecordEntity, pcs: List<RecordEntity>, onBack: () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val cx = androidx.compose.ui.platform.LocalContext.current; val co = androidx.compose.runtime.rememberCoroutineScope()
    BackHandler { onBack() }
    val bits = vm.recs(DiceRec.BIT).filter { it.refId == c.id }
    var tab by rememberSaveable { mutableStateOf("gm") }; var edit by remember { mutableStateOf(false) }; var bit by remember { mutableStateOf<RecordEntity?>(null) }; var plan by remember { mutableStateOf(false) }
    val party = c.d("party").split(",").filter { it.isNotBlank() }
    ScreenList {
        item(key = "head") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconCircleButton("back", "回到戰役", onBack, size = 46.dp); Text(c.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.weight(1f).padding(horizontal = 12.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                IconCircleButton("download", "把這場戰役存成一個檔", { co.launch { val t = app.everley.lifaos.data.repository.CampPack.pack(vm.repo, c.id); val f = java.io.File(cx.cacheDir, "share").apply { mkdirs() }.let { d -> java.io.File(d, c.title.replace(Regex("[^\\p{L}\\p{N} _-]"), "").ifBlank { "戰役" } + ".lifacamp.json").apply { writeText(t) } }; app.everley.lifaos.ui.components.ShareOut.send(cx, f, "application/json", c.title) } }, size = 46.dp); Spacer(Modifier.width(8.dp)); IconCircleButton("edit", "編輯戰役", { edit = true }, size = 46.dp)
            }
        }
        item(key = "party") {
            LifaCard {
                Row(verticalAlignment = Alignment.CenterVertically) { Text("隊伍", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); NookButton("約時間", { plan = true }, kind = ButtonKind.SOFT, icon = "calendar", small = true) }
                if (pcs.isEmpty()) Hint("還沒有角色卡，先去「角色卡」開一張。", Modifier.padding(top = 6.dp)) else if (party.isEmpty()) Hint("點頭像，請他們加入這一場。")
                Row(Modifier.padding(top = 8.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pcs.forEach { x -> val on = x.id in party
                        Column(Modifier.width(66.dp).graphicsLayer { alpha = if (on) 1f else 0.42f }.clip(RoundedCornerShape(18.dp)).clickable(onClickLabel = if (on) "請他先休息" else "加進隊伍") { SoundFx.play(if (on) Cue.OFF else Cue.ON); vm.save(c.with("party" to (if (on) party - x.id else party + x.id).joinToString(","))) }, horizontalAlignment = Alignment.CenterHorizontally) { PcFace(x, 54.dp); Text(x.title, style = MaterialTheme.typography.labelMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis); if (on) Text("${x.num.toInt()}/${x.num2.toInt()}", style = MaterialTheme.typography.labelSmall, color = p.ink2) }
                    }
                }
            }
        }
        item(key = "tabs") { ChoiceChipRow(listOf(ChipOption("gm", "主持人", "crown")) + BITS.map { k -> ChipOption(k.id, k.name, k.icon, bits.count { it.tag == k.id }) } + listOf(ChipOption("turn", "先攻", "sword"), ChipOption("map", "地圖", "grid"), ChipOption("log", "日誌", "book"), ChipOption("sound", "音效", "sound")), tab, { tab = it }) }
        val k = BITS.firstOrNull { it.id == tab }
        if (k != null) {
            item(key = "add_${k.id}") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("新的${k.name}", { bit = RecordEntity(TimeUtil.newId("tb"), DiceRec.BIT, refId = c.id, tag = k.id, sortOrder = bits.size, at = TimeUtil.nowIso()) }, Modifier.weight(1f), icon = "plus")
                NookButton("丟一個出來", { val b = randomBit(k.id); vm.save(RecordEntity(TimeUtil.newId("tb"), DiceRec.BIT, b.first, b.second, refId = c.id, tag = k.id, sortOrder = bits.size, at = TimeUtil.nowIso())); SoundFx.play(Cue.SHUFFLE) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "swirl")
            } }
            val l = bits.filter { it.tag == k.id }.sortedBy { it.sortOrder }
            if (l.isEmpty()) item(key = "none_${k.id}") { EmptyState(k.empty, icon = k.icon) }
            l.forEachIndexed { i, b -> item(key = b.id) { BitCard(vm, k, b, i + 1) { bit = b } } }
        } else if (tab == "gm") item(key = "gm") { GmBoard(vm, c, bits, pcs.filter { it.id in party }) { tab = "turn" } }
        else if (tab == "log") item(key = "log") { androidx.compose.runtime.CompositionLocalProvider(LocalJump provides scope.open) { LogBoard(vm, c, pcs.filter { it.id in party }) } }
        else if (tab == "turn") item(key = "turn") { TurnBoard(vm, c, pcs.filter { it.id in party }) }
        else if (tab == "map") item(key = "map") { MapBoard(vm, c, pcs.filter { it.id in party }) }
        else item(key = "sound") { SoundBoard() }
    }
    bit?.let { b -> val kd = BITS.first { it.id == b.tag }; CrudSheet(kd.name, listOf(FieldSpec.Text("title", if (b.tag == "npc") "名字" else "標題", required = true), FieldSpec.Text("body", if (b.tag == "npc") "怪癖、想要什麼、祕密" else "內容", multiline = true), FieldSpec.Pick("state", "現在", kd.states.map { Option(it.first, it.second) }), FieldSpec.Picture("img", "圖片", round = b.tag == "npc")), mapOf("title" to b.title, "body" to b.body, "state" to b.state, "img" to b.images.firstOrNull().orEmpty()), { bit = null }, { v -> vm.save(b.copy(title = v.str("title").trim(), body = v.str("body"), state = v.str("state"), images = listOf(v.str("img")).filter { it.isNotBlank() })); null }, icon = kd.icon, isNew = bits.none { it.id == b.id }, onDelete = if (bits.any { it.id == b.id }) ({ vm.delete(b) }) else null) }
    if (edit) CampEdit(vm, c, false, { edit = false }) { onBack() }
    if (plan) CrudSheet("約下一次", listOf(FieldSpec.Date("date", "哪一天", ""), FieldSpec.Time("time", "幾點")), mapOf("date" to TimeUtil.today().toString(), "time" to "20:00"), { plan = false }, { v ->
        vm.save(CalendarEventEntity(TimeUtil.newId("ev"), "跑團：${c.title}", date = v.str("date"), time = v.str("time"), colorHex = c.d("color").ifBlank { "#8B9DF2" }, note = "骰桌", updatedAt = TimeUtil.nowIso()), "放進日曆了"); vm.save(c.with("next" to "${v.str("date").takeLast(5).replace("-", "/")} ${v.str("time")}")); null }, icon = "calendar")
}

private fun randomBit(k: String): Pair<String, String> {
    fun g(n: String) = TrpgBook.pick(TrpgBook.tables.getValue(n))
    return when (k) { "npc" -> g("人物名字") to "怪癖：${g("人物怪癖")}\n想要：${g("人物想要")}"; "clue" -> g("酒館傳聞").take(14) + "……" to "${g("酒館傳聞")}。\n轉折：${g("麻煩")}"; else -> g("地城房間").substringBefore("，") to "${g("地城房間")}。\n天氣：${g("天氣")}\n麻煩：${g("麻煩")}" } }

@Composable
private fun BitCard(vm: LifaViewModel, k: BitKind, b: RecordEntity, n: Int, onClick: () -> Unit) {
    val p = LifaTheme.colors; val st = k.states.indexOfFirst { it.first == b.state }.coerceAtLeast(0)
    LifaCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (b.images.isNotEmpty()) Pic(b.images.first(), Modifier.padding(end = 12.dp).size(58.dp).clip(if (k.id == "npc") CircleShape else RoundedCornerShape(16.dp)), edge = 200, description = b.title)
            Text(if (k.id == "scene") "$n　${b.title}" else b.title, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
            Chip(k.states[st].second, st > 0, { SoundFx.play(Cue.TURN); val to = k.states[(st + 1) % k.states.size].first; vm.save(b.copy(state = to)); if (to == "done") vm.campLog(b.refId, "玩完了「${b.title}」", "check") else if (to == "found") vm.campLog(b.refId, "找到線索：${b.title}", "search") })
        }
        if (b.body.isNotBlank()) Text(b.body, style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 6.dp))
    }
}

/** 先攻表：誰先動、第幾輪、每個人剩多少血 */
@Composable
private fun TurnBoard(vm: LifaViewModel, c: RecordEntity, party: List<RecordEntity>) {
    val p = LifaTheme.colors; val ctx = LocalContext.current
    val l = vm.recs(DiceRec.TURN).filter { it.refId == c.id }.sortedWith(compareByDescending<RecordEntity> { it.num }.thenBy { it.id })
    val now = c.d("turn"); val round = c.d("round").toIntOrNull() ?: 1
    var foe by remember { mutableStateOf(false) }; var act by remember { mutableStateOf<RecordEntity?>(null) }; var hurt by remember { mutableStateOf<RecordEntity?>(null) }
    act?.let { x -> RollStage(vm, "1d20+${x.d("atk")}", "${x.title}攻擊", x.title, { act = null }) { o -> LifaMessenger.ask("${x.title}擲出 ${o.total}。中了嗎？", listOf("中了，擲 ${x.d("dmg")}", "沒中"), who = "先攻") { i -> act = null; if (i == 0) hurt = x } } }
    if (act == null) hurt?.let { x -> RollStage(vm, x.d("dmg").ifBlank { "1d6" }, "${x.title}的傷害", x.title, { hurt = null }) }
    fun seat(name: String, ini: Int, hp: Int, max: Int, color: String, ref: String = "") = RecordEntity(TimeUtil.newId("tn"), DiceRec.TURN, name, refId = c.id, num = ini.toDouble(), num2 = hp.toDouble(), data = mapOf("max" to "$max", "color" to color, "pc" to ref))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("全隊擲先攻", {
                val r = Random(System.nanoTime())
                vm.exec { party.forEach { x -> database.recordDao().getKind(DiceRec.TURN).filter { it.refId == c.id && it.d("pc") == x.id }.forEach { delete(it) }; val m = if (x.tag == "d20") TrpgBook.mod("d20", x.d("s_敏捷").toIntOrNull() ?: 10) else (x.d("s_敏捷").toIntOrNull() ?: 0) / 10; save(seat(x.title, r.nextInt(20) + 1 + m, x.num.toInt(), x.num2.toInt(), x.d("color").ifBlank { "#8B9DF2" }, x.id)) } }
                SoundFx.play(Cue.SHUFFLE); Haptics.stamp(ctx)
            }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "swirl", enabled = party.isNotEmpty())
            NookButton("加一個對手", { foe = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "plus")
        }
        if (l.isEmpty()) EmptyState("還沒有人排隊。先讓隊伍擲先攻。", icon = "sword")
        else {
            LifaCard(accent = p.star) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text("第 $round 輪", style = MaterialTheme.typography.titleLarge, color = p.ink); Text("輪到 ${l.firstOrNull { it.id == now }?.title ?: "（按下一個開始）"}", style = MaterialTheme.typography.bodyMedium, color = p.ink2) }
                    NookButton("下一個", { val i = l.indexOfFirst { it.id == now }; val n = (i + 1) % l.size; vm.save(c.with("turn" to l[n].id, "round" to "${if (i >= 0 && n == 0) round + 1 else round}")); SoundFx.play(if (n == 0 && i >= 0) Cue.STREAK else Cue.STEP); Haptics.tap(ctx) }, icon = "play")
                }
            }
            l.forEach { x -> key(x.id) {
                val on = x.id == now; val max = x.d("max").toIntOrNull() ?: 1; val k by animateFloatAsState(if (on) 1.03f else 1f, spring(0.5f, 500f), label = "turn")
                Row(Modifier.fillMaxWidth().scale(k).clip(RoundedCornerShape(24.dp)).background(if (on) p.sel else p.surface).padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(CircleShape).background(p.mix(hexColor(x.d("color").ifBlank { "#8B9DF2" }), 0.5f)), contentAlignment = Alignment.Center) { Text("${x.num.toInt()}", fontFamily = Fredoka, style = MaterialTheme.typography.titleMedium, color = p.ink) }
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Text(x.title + if (x.num2 <= 0) "（倒下了）" else "", style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 1); LifaProgressBar((x.num2 / max).toFloat(), Modifier.padding(top = 4.dp), color = if (x.num2 * 3 < max) p.coral else p.leaf, height = 9.dp); Text("${x.num2.toInt()} / $max" + (x.d("ac").takeIf { it.isNotBlank() }?.let { "・護甲 $it" } ?: ""), style = MaterialTheme.typography.labelSmall, color = p.ink2) }
                    if (x.d("atk").isNotBlank()) { IconCircleButton("sword", "${x.title}攻擊", { act = x }, size = 40.dp, background = p.surface2); Spacer(Modifier.width(4.dp)) }
                    fun hit(n: Int) { val v = (x.num2 + n).coerceIn(0.0, max.toDouble()); SoundFx.play(if (n < 0) Cue.HIT else Cue.GLOW); if (v <= 0 && x.num2 > 0) { SoundFx.play(Cue.BOSS_DOWN, gain = 0.6f); vm.campLog(c.id, if (x.d("pc").isBlank()) "打倒了${x.title}" else "${x.title}倒下了", "sword") }; vm.exec { save(x.copy(num2 = v)); if (x.d("pc").isNotBlank()) database.recordDao().getById(x.d("pc"))?.let { save(it.copy(num = v)) } } }
                    IconCircleButton("minus", "${x.title}扣一點", { hit(-1) }, size = 40.dp, background = p.surface2); Spacer(Modifier.width(4.dp)); IconCircleButton("plus", "${x.title}加一點", { hit(1) }, size = 40.dp, background = p.surface2); Spacer(Modifier.width(4.dp)); IconCircleButton("x", "請${x.title}離開", { vm.delete(x) }, size = 40.dp, background = p.surface2)
                }
            } }
            l.firstOrNull { it.id == now }?.let { n -> app.everley.lifaos.data.content.TrpgMore.foe(n.title)?.let { FoeRow(it, 1) } }
            NookButton("戰鬥結束，收起來", { val xp = l.filter { it.d("pc").isBlank() }.sumOf { (it.d("lv").toIntOrNull() ?: 1) * 25 } / party.size.coerceAtLeast(1); if (l.any { it.d("pc").isBlank() }) vm.campLog(c.id, "戰鬥結束，每個人得到 $xp 點經驗", "crown"); vm.undoable("收好了，大家辛苦了" + if (xp > 0) "，每人 $xp 點經驗" else "", "sword") { l.forEach { delete(it) }; party.forEach { x -> database.recordDao().getById(x.id)?.let { save(it.with("xp" to "${(it.d("xp").toIntOrNull() ?: 0) + xp}")) } }; save(c.with("turn" to "", "round" to "1")) } }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "check")
        }
    }
    if (foe) CrudSheet("加一個對手", listOf(FieldSpec.Text("t", "名字", required = true, placeholder = "例如：很有禮貌的怪物"), FieldSpec.Number("n", "幾隻", min = 1.0, max = 12.0), FieldSpec.Number("hp", "血量", min = 1.0, max = 9999.0), FieldSpec.Number("m", "先攻修正", min = -10.0, max = 30.0)), mapOf("t" to "", "n" to 1.0, "hp" to 8.0, "m" to 1.0), { foe = false }, { v -> val r = Random(System.nanoTime()); vm.exec { repeat(v.int("n")) { i -> save(seat(v.str("t").trim() + if (v.int("n") > 1) " ${i + 1}" else "", r.nextInt(20) + 1 + v.int("m"), v.int("hp"), v.int("hp"), "#EF6F61")) } }; null }, icon = "sword")
}

// ───────────── 地圖和棋子 ─────────────

private val TILES = listOf("g" to "#9CCB86", "f" to "#6FA36B", "w" to "#7CC4E8", "s" to "#C9C3B8", "o" to "#C99B6A", "d" to "#E8D2A0", "x" to "#5B566B")
private val TILE_NAME = mapOf("g" to "草地", "f" to "樹林", "w" to "水", "s" to "石板", "o" to "木地板", "d" to "沙", "x" to "牆")
private class Token(val id: String, val name: String, val color: String, val image: String, val x: Int, val y: Int)
private fun tokens(m: RecordEntity) = m.d("tokens").split("\n").mapNotNull { l -> val a = l.split("|"); if (a.size < 6) null else Token(a[0], a[1], a[2], a[3], a[4].toIntOrNull() ?: 0, a[5].toIntOrNull() ?: 0) }
private fun pack(l: List<Token>) = l.joinToString("\n") { "${it.id}|${it.name}|${it.color}|${it.image}|${it.x}|${it.y}" }

@Composable
private fun MapBoard(vm: LifaViewModel, c: RecordEntity, party: List<RecordEntity>) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope()
    val cols = 10; val rows = 13
    val m = vm.recs(DiceRec.MAP).firstOrNull { it.refId == c.id } ?: remember(c.id) { RecordEntity("map_${c.id}", DiceRec.MAP, refId = c.id) }
    var cells by remember(m.id, m.d("cells")) { mutableStateOf(m.d("cells").padEnd(cols * rows, 'g').take(cols * rows)) }
    var fog by remember(m.id, m.d("fog")) { mutableStateOf(m.d("fog").padEnd(cols * rows, '0').take(cols * rows)) }; var peek by rememberSaveable { mutableStateOf(true) }
    val tk = tokens(m)
    var brush by remember { mutableStateOf("") }; var add by remember { mutableStateOf(false) }; var sel by remember { mutableStateOf("") }
    val pick = rememberPhotoPick { vm.save(m.copy(images = listOf(it))) }
    fun keep() = vm.save(m.with("cells" to cells, "fog" to fog))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface2)) {
            val cell = maxWidth / cols; val cpx = with(LocalDensity.current) { cell.toPx() }
            val cur by rememberUpdatedState(brush)
            Box(Modifier.fillMaxWidth().height(cell * rows)) {
                m.images.firstOrNull()?.let { Pic(it, Modifier.fillMaxSize(), edge = 1200, description = "地圖底圖") }
                Canvas(Modifier.fillMaxSize().pointerInput(brush.isNotEmpty()) {
                    if (cur.isEmpty()) return@pointerInput
                    fun paint(o: Offset) { val i = (o.y / cpx).toInt().coerceIn(0, rows - 1) * cols + (o.x / cpx).toInt().coerceIn(0, cols - 1); if (cur == "+" || cur == "-") { val x = i % cols; val y = i / cols; val b = StringBuilder(fog); for (dy in -1..1) for (dx in -1..1) if (x + dx in 0 until cols && y + dy in 0 until rows && (dx == 0 || dy == 0)) b[(y + dy) * cols + x + dx] = if (cur == "+") '1' else '0'; if (b.toString() != fog) { fog = b.toString(); Haptics.tick(ctx) } } else if (cells[i] != cur[0]) { cells = cells.replaceRange(i, i + 1, cur); Haptics.tick(ctx) } }
                    awaitEachGesture { val d = awaitFirstDown(); paint(d.position); d.consume(); do { val e = awaitPointerEvent(); e.changes.forEach { if (it.pressed) paint(it.position); it.consume() } } while (e.changes.any { it.pressed }); keep() }
                }) {
                    val pic = m.images.isNotEmpty()
                    for (y in 0 until rows) for (x in 0 until cols) {
                        val ch = cells[y * cols + x].toString(); if (pic && ch == "g") continue
                        val col = hexColor(TILES.firstOrNull { it.first == ch }?.second ?: "#9CCB86"); val o = Offset(x * cpx, y * cpx)
                        drawRect(if ((x + y) % 2 == 0) col else lerp(col, Color.White, 0.09f), o, Size(cpx + 1, cpx + 1))
                        if (ch == "f") { drawCircle(Color(0xFF4F8553), cpx * 0.32f, o + Offset(cpx * 0.5f, cpx * 0.45f)); drawCircle(Color(0xFF7DB873), cpx * 0.2f, o + Offset(cpx * 0.42f, cpx * 0.36f)) }
                        if (ch == "w") drawLine(Color.White, o + Offset(cpx * 0.25f, cpx * 0.5f), o + Offset(cpx * 0.6f, cpx * 0.5f), cpx * 0.06f, StrokeCap.Round, alpha = 0.6f)
                        if (ch == "x") drawRoundRect(Color(0xFF7A7490), o + Offset(cpx * 0.08f, cpx * 0.05f), Size(cpx * 0.84f, cpx * 0.7f), CornerRadius(cpx * 0.12f))
                        if (ch == "o") for (k in 1..2) drawLine(Color(0x33000000), o + Offset(0f, cpx * k / 3), o + Offset(cpx, cpx * k / 3), 1f)
                    }
                    for (x in 1 until cols) drawLine(Color(0x22000000), Offset(x * cpx, 0f), Offset(x * cpx, size.height)); for (y in 1 until rows) drawLine(Color(0x22000000), Offset(0f, y * cpx), Offset(size.width, y * cpx))
                }
                // 霧：玩家還沒看到的地方。主持人看得到一點點，玩家的畫面完全蓋住
                if ('1' in fog) Canvas(Modifier.fillMaxSize().zIndex(4f)) { for (y in 0 until rows) for (x in 0 until cols) if (fog[y * cols + x] == '1') { val a = if (peek) 0.45f else 1f; val o = Offset(x * cpx, y * cpx); drawRect(Color(0xFFDAD5E4), o, Size(cpx + 1, cpx + 1), alpha = a); if ((x * 7 + y * 3) % 3 == 0) drawCircle(Color.White, cpx * 0.42f, o + Offset(cpx * 0.5f, cpx * 0.5f), alpha = a * 0.6f) } }
                // 棋子：拿起來會浮起來，放下會吸到格子裡，走過幾格也會說
                if (brush.isEmpty()) tk.forEach { t -> key(t.id) {
                    val ax = remember { Animatable(t.x * cpx) }; val ay = remember { Animatable(t.y * cpx) }; var up by remember { mutableStateOf(false) }
                    LaunchedEffect(t.x, t.y, cpx) { if (!up) { launch { ax.animateTo(t.x * cpx, spring(0.6f, 420f)) }; ay.animateTo(t.y * cpx, spring(0.6f, 420f)) } }
                    val lift by animateFloatAsState(if (up) 1f else 0f, spring(0.5f, 600f), label = "lift"); val latest by rememberUpdatedState(t); val list by rememberUpdatedState(tk)
                    Box(Modifier.offset { androidx.compose.ui.unit.IntOffset(ax.value.roundToInt(), ay.value.roundToInt()) }.size(cell).zIndexUp(up).pointerInput(t.id, cpx) {
                        detectDragGestures(onDragStart = { up = true; sel = latest.id; SoundFx.play(Cue.DRAG); Haptics.tap(ctx) }, onDragEnd = {
                            val nx = (ax.value / cpx).roundToInt().coerceIn(0, cols - 1); val ny = (ay.value / cpx).roundToInt().coerceIn(0, rows - 1); up = false; SoundFx.play(Cue.DROP); Haptics.stamp(ctx)
                            val same = latest.x == nx && latest.y == ny; vm.save(m.with("tokens" to pack(list.map { if (it.id == latest.id) Token(it.id, it.name, it.color, it.image, nx, ny) else it }), "cells" to cells)); if (same) co.launch { ax.animateTo(nx * cpx); ay.animateTo(ny * cpx) }
                        }, onDragCancel = { up = false }) { ch, d -> ch.consume(); co.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { ax.snapTo(ax.value + d.x); ay.snapTo(ay.value + d.y) } }
                    }.clickable(onClickLabel = t.name) { sel = if (sel == t.id) "" else t.id }.graphicsLayer { scaleX = 1f + lift * 0.28f; scaleY = scaleX; translationY = -lift * cpx * 0.3f; shadowElevation = lift * 22f; shape = CircleShape; clip = false }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(cell * 0.86f).clip(CircleShape).background(hexColor(t.color)).border(if (sel == t.id) 3.dp else 2.dp, if (sel == t.id) p.star else Color.White, CircleShape), contentAlignment = Alignment.Center) { if (t.image.isNotBlank()) Portrait(t.image, Modifier, size = cell * 0.86f, background = hexColor(t.color)) { Text(app.everley.lifaos.ui.i18n.Lang.t(t.name).take(1), color = Color.White) } else Text(app.everley.lifaos.ui.i18n.Lang.t(t.name).take(1), style = MaterialTheme.typography.titleSmall, color = Color.White) }
                    }
                } }
            }
        }
        tk.firstOrNull { it.id == sel }?.let { t -> Row(verticalAlignment = Alignment.CenterVertically) { Text(t.name, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.weight(1f)); NookButton("拿下地圖", { vm.save(m.with("tokens" to pack(tk.filter { it.id != t.id }))); sel = "" }, kind = ButtonKind.GHOST, icon = "x", small = true) } }
        Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("走棋", brush.isEmpty(), { brush = "" }, icon = "person"); Chip("蓋上霧", brush == "+", { brush = "+" }, icon = "cloud"); Chip("撥開霧", brush == "-", { brush = "-" }, icon = "wind"); Chip(if (peek) "主持人看的" else "給玩家看的", !peek, { peek = !peek; SoundFx.play(Cue.FLIP) }, icon = "eye"); Chip("整張蓋住", false, { fog = "1".repeat(cols * rows); keep() }); if ('1' in fog) Chip("全部打開", false, { fog = "0".repeat(cols * rows); keep() })
            TILES.forEach { (k, h) -> Row(Modifier.clip(RoundedCornerShape(50)).background(if (brush == k) p.sel else p.surface).clickable { SoundFx.play(Cue.PICK); brush = k }.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)).background(hexColor(h))); Text(" ${TILE_NAME[k]}", style = MaterialTheme.typography.labelLarge, color = p.ink) } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("隊伍上場", { val have = tk.map { it.id }.toSet(); val new = party.filter { it.id !in have }.mapIndexed { i, x -> Token(x.id, x.title.replace("|", ""), x.d("color").ifBlank { "#8B9DF2" }, x.images.firstOrNull().orEmpty(), (3 + i) % cols, rows - 2) }; if (new.isNotEmpty()) { vm.save(m.with("tokens" to pack(tk + new), "cells" to cells)); SoundFx.play(Cue.ALLY) } }, Modifier.weight(1f), kind = ButtonKind.SOFT, small = true, enabled = party.isNotEmpty())
            NookButton("放棋子", { add = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "plus", small = true); NookButton("換底圖", { pick() }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "image", small = true)
        }
        NookButton("丟一張地圖出來", { cells = dungeon(cols, rows); keep(); SoundFx.play(Cue.SHUFFLE) }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "swirl", small = true)
    }
    if (add) CrudSheet("放一個棋子", listOf(FieldSpec.Text("t", "名字", required = true), FieldSpec.ColorPick("c", "顏色")), mapOf("t" to "", "c" to "#EF6F61"), { add = false }, { v -> vm.save(m.with("tokens" to pack(tk + Token(TimeUtil.newId("tk"), v.str("t").trim().replace("|", ""), v.str("c"), "", cols / 2, 2)), "cells" to cells)); null }, icon = "person")
}
private fun Modifier.zIndexUp(on: Boolean) = this.then(Modifier.zIndex(if (on) 5f else 1f))

/** 隨機地圖：三到五個房間，用走道接起來；或是一塊有河的野外 */
internal fun dungeon(w: Int, h: Int, r: Random = Random(System.nanoTime())): String {
    if (r.nextBoolean()) {
        val a = CharArray(w * h) { if (r.nextInt(6) == 0) 'f' else 'g' }; var x = r.nextInt(2, w - 2)
        for (y in 0 until h) { for (k in 0..1) a[y * w + (x + k).coerceAtMost(w - 1)] = 'w'; x = (x + r.nextInt(-1, 2)).coerceIn(1, w - 3) }
        val by = r.nextInt(3, h - 3); for (i in 0 until w) if (a[by * w + i] == 'w') a[by * w + i] = 'o' else a[by * w + i] = 'd'
        return String(a)
    }
    val a = CharArray(w * h) { 'x' }; val rooms = ArrayList<Pair<Int, Int>>()
    repeat(4) { i -> val rw = r.nextInt(3, 5); val rh = r.nextInt(2, 4); val x = r.nextInt(1, w - rw); val y = (1 + i * (h - 2) / 4 + r.nextInt(0, 2)).coerceAtMost(h - rh - 1); val t = if (r.nextInt(3) == 0) 'o' else 's'; for (yy in y until y + rh) for (xx in x until x + rw) a[yy * w + xx] = t; rooms += (x + rw / 2) to (y + rh / 2) }
    rooms.zipWithNext { (x1, y1), (x2, y2) -> for (x in minOf(x1, x2)..maxOf(x1, x2)) if (a[y1 * w + x] == 'x') a[y1 * w + x] = 's'; for (y in minOf(y1, y2)..maxOf(y1, y2)) if (a[y * w + x2] == 'x') a[y * w + x2] = 's' }
    return String(a)
}

private val PADS = listOf(Triple("開門", "door", Cue.DOOR), Triple("鑰匙", "key", Cue.KEY), Triple("寶箱", "chest", Cue.CHEST), Triple("打中", "sword", Cue.HIT), Triple("會心一擊", "bolt", Cue.HIT_BIG), Triple("打倒了", "crown", Cue.BOSS_DOWN), Triple("魔法", "wand", Cue.CRYSTAL), Triple("奇怪的事", "sparkle", Cue.FATE), Triple("金幣", "gem", Cue.COIN_IN), Triple("煮東西", "bowl", Cue.BREW), Triple("水聲", "drop", Cue.WATER), Triple("翻書", "book", Cue.PAGE), Triple("貓", "cat", Cue.CAT), Triple("狗", "dog", Cue.DOG), Triple("敲門", "bell", Cue.KNOCK), Triple("月亮", "moon", Cue.MOON), Triple("同伴來了", "companion", Cue.ALLY), Triple("升級", "star", Cue.LEVEL))
@Composable
private fun SoundBoard() {
    val p = LifaTheme.colors; val now by app.everley.lifaos.audio.Soundscape.trial.collectAsStateWithLifecycle()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LifaCard {
            Text("氣氛", style = MaterialTheme.typography.titleMedium, color = p.ink)
            Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("eaves" to "下雨的屋簷", "slime" to "戰鬥", "teahouse" to "酒館", "moon" to "深夜", "dawn" to "清晨", "road" to "在路上", "paper" to "安靜的調查").forEach { (id, n) -> Chip(n, now == id, { app.everley.lifaos.audio.Soundscape.trial(id) }) } }
        }
        PADS.chunked(3).forEach { l -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { l.forEach { (n, ic, cue) ->
            val hit = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Column(Modifier.weight(1f).squish(hit, 0.88f).clip(RoundedCornerShape(24.dp)).background(p.surface).clickable(hit, null) { SoundFx.play(cue) }.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) { LifaIcon(ic, null, size = 30.dp); Text(n, style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp)) }
        } } }
    }
}
