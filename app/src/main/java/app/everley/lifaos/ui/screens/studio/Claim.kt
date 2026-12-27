// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/Claim.kt
package app.everley.lifaos.ui.screens.studio

import app.everley.lifaos.ui.screens.daily.recs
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
import app.everley.lifaos.ui.i18n.contentDescription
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
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import java.time.LocalDateTime

/** 一隻設計的排隊名單：誰先喊、出多少、怎麼聯絡 */
internal class Claim(val name: String, val way: String, val price: Long, val at: String, val state: String) { fun raw() = listOf(name, way, "$price", at, state).joinToString("｜") { it.replace("｜", " ").replace("\n", " ") }
    companion object { fun list(d: RecordEntity) = d.d("claims").split("\n").filter { it.isNotBlank() }.map { l -> val a = l.split("｜"); Claim(a[0], a.getOrElse(1) { "" }, a.getOrNull(2)?.toLongOrNull() ?: 0, a.getOrElse(3) { "" }, a.getOrElse(4) { "" }) } } }
/** 換過手的紀錄：從誰到誰、哪一天 */
internal class Hand(val from: String, val to: String, val day: String, val note: String) { fun raw() = listOf(from, to, day, note).joinToString("｜") { it.replace("｜", " ").replace("\n", " ") }
    companion object { fun list(d: RecordEntity) = d.d("hands").split("\n").filter { it.isNotBlank() }.map { l -> val a = l.split("｜"); Hand(a[0], a.getOrElse(1) { "" }, a.getOrElse(2) { "" }, a.getOrElse(3) { "" }) } } }

/** 喊單和歸屬：先後順序一眼看到；給出去之後印一張歸屬卡，日後轉手也接著記。 */
@Composable
internal fun ClaimSheet(vm: LifaViewModel, d: RecordEntity, onSold: (RecordEntity) -> Unit, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); val l = Claim.list(d); val h = Hand.list(d); var name by remember { mutableStateOf("") }; var way by remember { mutableStateOf("") }; var price by remember { mutableStateOf("") }; var tab by rememberSaveable { mutableStateOf(if (d.state == "賣出") "own" else "line") }; val snap = rememberSnapper(); var hand by remember { mutableStateOf(false) }
    fun put(n: List<Claim>) = vm.save(d.with("claims" to n.joinToString("\n") { it.raw() }))
    TeaSheet(onClose) {
        Text(d.title.ifBlank { "第 ${d.sortOrder + 1} 隻" }, style = MaterialTheme.typography.titleLarge, color = p.ink); SegTabs(listOf(ChipOption("line", "排隊 ${l.size}"), ChipOption("own", "歸屬 ${h.size}")), tab, { tab = it }, Modifier.padding(vertical = 10.dp))
        if (tab == "line") {
            if (l.isEmpty()) Hint("有人喊了就記下來，先後順序就不用往回翻訊息。")
            DragGrid(l, { it.at + it.name }, { put(it) }, gap = 8.dp) { c, _ -> val i = l.indexOf(c); val win = i == 0
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(if (win) p.mix(p.star, 0.35f) else p.surface).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Text("${i + 1}", fontFamily = Fredoka, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.width(30.dp)); Column(Modifier.weight(1f)) { Text(c.name, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(listOf(if (c.price > 0) GameMath.formatNt(c.price) else "", c.way, TimeUtil.friendly(c.at)).filter { it.isNotBlank() }.joinToString("・"), style = MaterialTheme.typography.labelMedium, color = p.ink2) }
                    if (win) NookButton("給他", { onSold(d.copy(state = "賣出", num2 = if (c.price > 0) c.price.toDouble() else d.num2).with("buyer" to c.name, "hands" to (h + Hand("埃verley", c.name, TimeUtil.todayKey(), "第一次出售")).joinToString("\n") { it.raw() })); onClose() }, kind = ButtonKind.LEAF, small = true); IconCircleButton("x", "拿掉", { put(l - c) }, size = 38.dp, background = Color.Transparent) } }
            TeaField(name, { name = it }, "誰", Modifier.fillMaxWidth().padding(top = 12.dp)); Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { TeaField(way, { way = it }, "在哪裡喊的", Modifier.weight(1f)); TeaField(price, { price = it.filter { c -> c.isDigit() } }, "出多少", Modifier.weight(1f)) }
            NookButton("排進去", { put(l + Claim(name.trim(), way.trim(), price.toLongOrNull() ?: 0, LocalDateTime.now().toString(), "")); name = ""; way = ""; price = ""; SoundFx.play(Cue.STAMP) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "plus", enabled = name.isNotBlank())
            if (l.isNotEmpty()) NookButton("複製排隊名單", { ShareOut.copy(ctx, l.mapIndexed { i, c -> "${i + 1}. ${c.name}" }.joinToString("\n"), "排隊名單") }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "copy")
        } else {
            val now = h.lastOrNull()?.to ?: d.d("buyer"); val ink = Color(0xFF4A3A2C)
            Column(Modifier.fillMaxWidth().snap(snap).clip(RoundedCornerShape(26.dp)).background(Color(0xFFFFFBEF)).border(4.dp, Color(0xFFE8C98C), RoundedCornerShape(26.dp)).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("設計歸屬卡", style = MaterialTheme.typography.labelLarge, color = ink.copy(alpha = 0.6f)); d.images.firstOrNull()?.let { Pic(it, Modifier.padding(vertical = 12.dp).size(190.dp).clip(RoundedCornerShape(22.dp)), edge = 700, description = d.title) }; Text(d.title.ifBlank { "第 ${d.sortOrder + 1} 隻" }, style = MaterialTheme.typography.headlineSmall, color = ink); Text("現在的主人：${now.ifBlank { "還在等" }}", style = MaterialTheme.typography.titleMedium, color = ink, modifier = Modifier.padding(top = 6.dp)); Text("設計：埃verley", style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = 0.7f))
                h.forEach { x -> Text("${x.day.replace("-", "/")}　${x.from} → ${x.to}", style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.7f), modifier = Modifier.padding(top = 4.dp)) }
                Text("轉手的時候請告訴設計者一聲；可以改造型，不可以拿去印成商品，也不可以拿去訓練模型。", style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.6f), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("存成圖片", { co.launch { snap.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, "歸屬卡.png"), "image/png", "歸屬卡") } } }, Modifier.weight(1f), icon = "image"); NookButton("記一次轉手", { hand = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh") }
        }
    }
    if (hand) CrudSheet("轉手", listOf(FieldSpec.Text("to", "新的主人", required = true), FieldSpec.Date("day", "哪一天"), FieldSpec.Text("note", "備註")), mapOf("to" to "", "day" to TimeUtil.todayKey(), "note" to ""), { hand = false }, { v -> vm.save(d.with("hands" to (h + Hand(h.lastOrNull()?.to ?: d.d("buyer").ifBlank { "埃verley" }, v.str("to").trim(), v.str("day").ifBlank { TimeUtil.todayKey() }, v.str("note"))).joinToString("\n") { it.raw() }).with("buyer" to v.str("to").trim())); null }, icon = "refresh")
}

/** 兩個版本疊在一起，拉中間那條線比較 */
@Composable
internal fun CompareView(a: String, b: String, la: String, lb: String, modifier: Modifier = Modifier) {
    var k by remember(a, b) { mutableFloatStateOf(0.5f) }; val p = LifaTheme.colors; val ctx = LocalContext.current
    Box(modifier.clip(RoundedCornerShape(28.dp)).background(p.surface).pointerInput(Unit) { detectHorizontalDragGestures(onDragStart = { k = (it.x / size.width).coerceIn(0f, 1f); Haptics.tick(ctx) }) { c, d -> c.consume(); k = (k + d / size.width).coerceIn(0f, 1f) } }.semantics { contentDescription = "左右拉，比較 $la 和 $lb" }) {
        Pic(b, Modifier.fillMaxSize(), edge = 1440, contentScale = ContentScale.Fit, background = p.surface)
        Box(Modifier.fillMaxSize().drawWithContent { clipRect(0f, 0f, size.width * k, size.height) { this@drawWithContent.drawContent() }; drawLine(Color.White, Offset(size.width * k, 0f), Offset(size.width * k, size.height), 4.dp.toPx()); drawCircle(Color.White, 17.dp.toPx(), Offset(size.width * k, size.height / 2)); drawCircle(p.indigo, 13.dp.toPx(), Offset(size.width * k, size.height / 2)) }) { Pic(a, Modifier.fillMaxSize(), edge = 1440, contentScale = ContentScale.Fit, background = p.surface) }
        Text(la, style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.align(Alignment.TopStart).padding(12.dp).clip(CircleShape).background(Color(0x99000000)).padding(horizontal = 10.dp, vertical = 4.dp)); Text(lb, style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).clip(CircleShape).background(Color(0x99000000)).padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

/** 小說的章節：大綱、狀態、誰出場。按住拖著換順序。 */
@Composable
internal fun ChapterSheet(vm: LifaViewModel, n: RecordEntity, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val l = vm.recs("nv_ch").filter { it.refId == n.id }.sortedBy { it.sortOrder }; val ocs = vm.rows("ocs") { it.ocDao().observeAll() }; var edit by remember { mutableStateOf<RecordEntity?>(null) }; var tab by rememberSaveable { mutableStateOf("list") }
    val st = listOf("想法", "大綱", "草稿", "修過", "完成"); val col = listOf(p.ink3, p.ice, p.star, p.indigo, p.leaf); fun cast(r: RecordEntity) = r.d("cast").split(",").filter { it.isNotBlank() }
    TeaSheet(onClose) {
        Text(n.title, style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("${l.size} 章・${l.sumOf { it.num }.toInt()} 字・完成 ${l.count { it.state == "完成" }} 章"); SegTabs(listOf(ChipOption("list", "章節"), ChipOption("cast", "誰出場")), tab, { tab = it }, Modifier.padding(vertical = 10.dp))
        if (tab == "list") {
            DragGrid(l, { it.id }, { o -> vm.exec { o.forEachIndexed { i, x -> if (x.sortOrder != i) save(x.copy(sortOrder = i)) } } }, gap = 8.dp, menuTitle = { it.title }, menu = { c -> listOf(QuickItem("下一個狀態", "check") { vm.save(c.copy(state = st[(st.indexOf(c.state) + 1).coerceAtMost(4)])) }, QuickItem("刪掉", "trash") { vm.undoable("刪掉「${c.title}」", "trash") { delete(c) } }) }) { c, _ ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(p.surface).clickable { edit = c }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Text("${l.indexOf(c) + 1}", fontFamily = Fredoka, style = MaterialTheme.typography.titleLarge, color = p.ink2, modifier = Modifier.width(34.dp)); Column(Modifier.weight(1f)) { Text(c.title, style = MaterialTheme.typography.titleMedium, color = p.ink); if (c.body.isNotBlank()) Text(c.body, style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 2, overflow = TextOverflow.Ellipsis); val who = cast(c).mapNotNull { id -> ocs.firstOrNull { it.id == id }?.name }; if (who.isNotEmpty()) Text(who.joinToString("、"), style = MaterialTheme.typography.labelMedium, color = p.ink3) }; TagChip(c.state.ifBlank { "想法" }, accent = col[st.indexOf(c.state).coerceAtLeast(0)]) }
            }
            NookButton("加一章", { edit = RecordEntity(TimeUtil.newId("nc"), "nv_ch", refId = n.id, state = "想法", sortOrder = l.size, at = TimeUtil.nowIso()) }, Modifier.fillMaxWidth().padding(top = 10.dp), icon = "plus"); if (l.isNotEmpty()) NookButton("複製大綱", { ShareOut.text(ctx, "《${n.title}》\n\n" + l.mapIndexed { i, c -> "${i + 1}. ${c.title}\n${c.body}" }.joinToString("\n\n"), n.title) }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "copy")
        } else {
            val all = l.flatMap { cast(it) }.distinct().mapNotNull { id -> ocs.firstOrNull { it.id == id } }
            if (all.isEmpty()) Hint("在每一章裡勾角色，這裡會排成一張表，看得出誰很久沒出場。") else Row(Modifier.sideScroll()) { Column { Spacer(Modifier.height(30.dp)); all.forEach { Text(it.name, style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 1, modifier = Modifier.width(92.dp).height(34.dp)) } }
                l.forEachIndexed { i, c -> Column(Modifier.width(34.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text("${i + 1}", style = MaterialTheme.typography.labelMedium, fontFamily = Fredoka, color = p.ink2, modifier = Modifier.height(30.dp)); all.forEach { o -> val on = o.id in cast(c); Box(Modifier.size(34.dp).padding(4.dp).clip(RoundedCornerShape(9.dp)).background(if (on) o.palette.firstOrNull()?.let { hexColor(it) } ?: p.sakura else p.surface2).clickable(onClickLabel = "第 ${i + 1} 章 ${o.name}") { vm.save(c.with("cast" to (if (on) cast(c) - o.id else cast(c) + o.id).joinToString(","))); SoundFx.play(Cue.PICK) }) } } } }
        }
    }
    edit?.let { c -> val new = l.none { it.id == c.id }; CrudSheet(if (new) "新的一章" else "第 ${l.indexOfFirst { it.id == c.id } + 1} 章", listOf(FieldSpec.Text("t", "章名", required = true), FieldSpec.Text("b", "發生什麼", multiline = true), FieldSpec.Pick("s", "狀態", st.map { Option(it, it) }), FieldSpec.Chips("c", "誰出場", ocs.map { Option(it.id, it.name) }), FieldSpec.Text("v", "誰的眼睛（視角）"), FieldSpec.Number("n", "字數", max = 999999.0), FieldSpec.Text("h", "留下的伏筆", multiline = true)), mapOf("t" to c.title, "b" to c.body, "s" to c.state.ifBlank { "想法" }, "c" to cast(c), "v" to c.d("pov"), "n" to c.num, "h" to c.d("hook")), { edit = null }, { v -> vm.save(c.copy(title = v.str("t").trim(), body = v.str("b").trim(), state = v.str("s"), num = v.num("n")).with("cast" to v.list("c").joinToString(","), "pov" to v.str("v"), "hook" to v.str("h"))); null }, icon = "feather", isNew = new, onDelete = if (new) null else ({ vm.delete(c) })) }
}
