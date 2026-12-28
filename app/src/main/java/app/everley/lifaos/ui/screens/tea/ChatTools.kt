// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/ChatTools.kt
package app.everley.lifaos.ui.screens.tea

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.*
import app.everley.lifaos.data.content.Rooms
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.delay

const val MSG_PIN = "msgpin"

/** 她幫你準備好的一張卡：放進日曆、記到帳本、要不要記住、帶你去哪一頁。 */
@Composable
internal fun ActCard(d: TeaData, key: String) {
    val p = LifaTheme.colors; val her = LocalCast.current.her
    fun said(s: String) { if (s.isNotBlank()) d.vm.exec { delay(700); save(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, s, source = "life", at = TimeUtil.nowIso())); SoundFx.play(Cue.MSG_IN) } }
    if (key.startsWith("go:")) { val (r, l) = key.removePrefix("go:").split('|').let { it[0] to it.getOrElse(1) { "打開" }.ifBlank { "打開" } }; NookButton(l, { if (r.startsWith("tea/")) d.nav.go(r.removePrefix("tea/")) else d.openApp(r) }, kind = ButtonKind.LEAF, icon = "chev", small = true); return }
    val mem = key.startsWith("mem:"); val id = key.substringAfter(':'); val r = d.vm.recs(if (mem) HerMem.KIND else HerMem.ACT).firstOrNull { it.id == id }
    if (r == null) { if (mem) Hint("沒有記下來"); return }
    val icon = if (mem) "memo" else when (r.tag) { "money" -> "wallet"; "buy" -> "basket"; "todo" -> "check"; else -> "calendar" }
    Column(Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(24.dp)).background(p.surface).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(40.dp).clip(CircleShape).background(p.mix(her.color, 0.24f)), contentAlignment = Alignment.Center) { LifaIcon(icon, null, size = 24.dp) }; Column(Modifier.padding(start = 10.dp)) { Text(r.title.ifBlank { r.body }, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis); Hint(if (mem) "要記住嗎？" else when (r.tag) { "money" -> "記到帳本"; "buy" -> "放進買東西的清單"; "todo" -> "變成一件小事"; else -> r.body.take(20) }) } }
        when (r.state) {
            "ask" -> Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("不用", { d.vm.exec { if (mem) memKeep(id, false) else actDo(id, false) } }, Modifier.weight(1f), kind = ButtonKind.GHOST, small = true)
                NookButton(if (mem) "記住" else "好", { SoundFx.play(Cue.STAMP); d.vm.exec { said(if (mem) memKeep(id, true) else actDo(id, true)) }; d.vm.reschedule() }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check", small = true)
            }
            "no" -> Hint("先不用", Modifier.padding(top = 6.dp)); else -> Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("check", null, size = 16.dp, tint = p.inkOf(p.leaf)); Hint(if (mem) "記著了" else "放好了", Modifier.padding(start = 6.dp)) }
        }
    }
}

/** 找一句話：打字就找，點了跳過去。也可以直接選哪一天。 */
@Composable
internal fun ChatSearch(d: TeaData, list: List<SocialMessageEntity>, onClose: () -> Unit, onGo: (String) -> Unit) {
    val p = LifaTheme.colors; val cast = LocalCast.current; var q by rememberSaveable { mutableStateOf("") }; var day by remember { mutableStateOf(false) }; val k = q.trim()
    val pins = d.vm.recs(MSG_PIN).map { it.refId }.toSet(); val hit = remember(k, list, pins) { (if (k.isBlank()) list.filter { it.id in pins } else list.filter { k.lowercase() in it.text.lowercase() }).asReversed().take(80) }
    if (day) DatePick(TimeUtil.today(), { day = false }, title = "跳到哪一天") { x -> day = false; val t = list.firstOrNull { m -> TimeUtil.dateOf(m.at)?.let { it >= x } == true } ?: list.lastOrNull(); if (t != null) onGo(t.id) }
    TeaSheet(onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) { TeaField(q, { q = it }, "找說過的話", Modifier.weight(1f)); Spacer(Modifier.width(8.dp)); IconCircleButton("calendar", "跳到某一天", { day = true }, size = 48.dp, background = p.surface) }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 440.dp).padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (k.isBlank() && hit.isNotEmpty()) item { Hint("釘起來的話") }
            if (hit.isEmpty()) item { Hint(if (k.isBlank()) "長按一句話可以釘起來，之後在這裡找得到。" else "沒有找到「$k」", Modifier.padding(14.dp)) }
            items(hit, key = { it.id }) { m -> ListRow(m.text, subtitle = "${cast.of(m.author, m.asId).name}・${TimeUtil.friendly(m.at)}", icon = if (m.id in pins) "pin" else "bubble", onClick = { onGo(m.id) }) }
        }
    }
}

/** 記憶本：她記得的每一件事都攤開來，能改、能劃掉。 */
@Composable
internal fun MemoryPage(d: TeaData, bare: Boolean = false) {
    val p = LifaTheme.colors; val all = d.vm.recs(HerMem.KIND); val l = HerMem.of(all); val ask = all.filter { it.state == "ask" }; var tab by rememberSaveable { mutableStateOf("all") }; var edit by remember { mutableStateOf<RecordEntity?>(null) }; val her = LocalCast.current.her
    Column(Modifier.fillMaxSize()) {
        if (!bare) TeaTop("記憶本", d, icon = "memo")
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.mix(her.color, 0.16f)).padding(16.dp)) { Text("${her.name}記得 ${l.size} 件事", style = MaterialTheme.typography.titleLarge, color = p.ink); Text("你說過的打算、喜好和約定會自己寫進來，過幾天會提起一次。健康和家裡的事，要你點頭才記。全部只在這支手機裡。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp)); NookButton("自己寫一件", { edit = RecordEntity(TimeUtil.newId("hm"), HerMem.KIND, tag = "note", at = TimeUtil.nowIso()) }, Modifier.padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "plus", small = true) } }
            if (ask.isNotEmpty()) { item { SectionHeader("等你點頭") }; items(ask, key = { "a" + it.id }) { r -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.surface).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("「${r.body.take(30)}」") }; NookButton("不用", { d.vm.exec { memKeep(r.id, false) } }, kind = ButtonKind.GHOST, small = true); NookButton("記住", { SoundFx.play(Cue.STAMP); d.vm.exec { memKeep(r.id, true) } }, kind = ButtonKind.LEAF, small = true) } } }
            if (l.isNotEmpty()) item { ChoiceChipRow(listOf(ChipOption("all", "全部")) + HerMem.TYPES.filter { (k, _) -> l.any { it.tag == k } }.map { (k, v) -> ChipOption(k, v.first, v.second) }, tab, { tab = it }) }
            if (l.isEmpty() && ask.isEmpty()) item { TeaEmpty("memo", "還是新的一本", "跟她說「我想學……」「我喜歡……」，這裡就會多一行。") }
            items(l.filter { tab == "all" || it.tag == tab }, key = { it.id }) { r -> val t = HerMem.TYPES.firstOrNull { it.first == r.tag }?.second
                ListRow(r.title, subtitle = listOf(t?.first.orEmpty(), TimeUtil.friendly(r.at), if (r.state == "told") "問過你了" else "").filter { it.isNotBlank() }.joinToString("・"), icon = t?.second ?: "memo", iconTint = her.color, onClick = { edit = r }, menu = listOf(QuickItem("劃掉", "x") { d.vm.undoable("劃掉「${r.title.take(12)}」", "x") { delete(r) } })) }
        }
    }
    edit?.let { r -> val new = all.none { it.id == r.id }
        CrudSheet(if (new) "寫一件" else "改這一條", listOf(FieldSpec.Text("t", "記什麼", required = true), FieldSpec.Pick("k", "哪一種", HerMem.TYPES.map { Option(it.first, it.second.first) }), FieldSpec.Date("u", "哪一天的事（可以空著）")), mapOf("t" to r.title, "k" to r.tag, "u" to r.until), { edit = null },
            { v -> d.vm.save(r.copy(title = v.str("t").trim(), body = r.body.ifBlank { v.str("t").trim() }, tag = v.str("k"), until = v.str("u"), state = "", updatedAt = TimeUtil.nowIso())); null }, icon = "memo", isNew = new, onDelete = if (new) null else ({ d.vm.delete(r) })) }
}

/** 聊天室列表：霖蘅、摩爾國王、你的 OC，還有大家一起。 */
@Composable
internal fun TeaRooms(d: TeaData) {
    val p = LifaTheme.colors; val cast = LocalCast.current; val ocs = d.vm.rows("ocs") { it.ocDao().observeAll() }.filter { o -> !app.everley.lifaos.data.local.seed.RainneSetup.isRainne(o.name) && listOf("arlo", "艾洛", "ello ").none { it in (o.name + " ").lowercase() } }; val rooms = d.vm.recs(Rooms.ROOM).sortedByDescending { it.updatedAt }; val msgs = d.vm.recs(Rooms.MSG); var make by remember { mutableStateOf(false) }; val lastHer = d.messages.lastOrNull { it.text.isNotBlank() }; val hnow = rememberHerNow(d.vm); val unread = d.messages.count { it.author == TeaWho.HER && !it.seen && !isFuture(it.at) }
    @Composable fun row(face: @Composable () -> Unit, name: String, last: String, at: String, n: Int, go: () -> Unit, menu: List<QuickItem> = emptyList()) = Box { ListRow(name, subtitle = last.ifBlank { "還沒有說過話" }, onClick = go, menu = menu, trailing = { Column(horizontalAlignment = Alignment.End) { Text(if (at.isBlank()) "" else teaAgo(at), style = MaterialTheme.typography.labelSmall, color = p.ink3); if (n > 0) TagChip("$n", accent = p.coral) } }, icon = null, modifier = Modifier.padding(start = 52.dp)); Box(Modifier.align(Alignment.CenterStart)) { face() } }
    Column(Modifier.fillMaxSize()) {
        TeaTop("聊天室", d, icon = "chat")
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item(key = "her") { row({ FaceDot(cast.her, 46.dp) }, cast.her.name, lastHer?.let { (if (it.author == TeaWho.ME) "你：" else "") + it.text } ?: hnow.line, lastHer?.at.orEmpty(), unread, { d.nav.go("chat") }) }
            item(key = "morel") { val m = msgs.filter { it.refId == "morel" }.maxByOrNull { it.at }; row({ FaceDot(cast.of(TeaWho.MOREL), 46.dp) }, "摩爾國王", m?.body ?: "寄信之外的急事都在這裡說", m?.at.orEmpty(), 0, { d.nav.go("room/morel") }) }
            items(rooms, key = { it.id }) { r -> val m = msgs.filter { it.refId == r.id }.maxByOrNull { it.at }; row({ Box(Modifier.size(46.dp).clip(CircleShape).background(p.mix(p.indigo, 0.3f)), contentAlignment = Alignment.Center) { LifaIcon("two", null, size = 28.dp) } }, r.title, m?.body.orEmpty(), m?.at.orEmpty(), 0, { d.nav.go("room/${r.id}") }, listOf(QuickItem("刪掉這一間", "trash") { d.vm.bin(r.title) { database.recordDao().getKind(Rooms.MSG).filter { it.refId == r.id }.forEach { delete(it) }; delete(r) } })) }
            if (ocs.isNotEmpty()) { item { SectionHeader("你的角色") }
                items(ocs.take(30), key = { "oc" + it.id }) { o -> val m = msgs.filter { it.refId == "oc_${o.id}" }.maxByOrNull { it.at }; row({ Box(Modifier.size(46.dp).clip(CircleShape).background(o.palette.firstOrNull()?.let { hexColor(it) } ?: p.sakura), contentAlignment = Alignment.Center) { Text(o.name.take(1), style = MaterialTheme.typography.titleMedium, color = Color.White) } }, o.name, m?.body.orEmpty(), m?.at.orEmpty(), 0, { d.nav.go("room/oc_${o.id}") }) } }
            item { NookButton("開一間大家的", { make = true }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "plus") }
        }
    }
    if (make) CrudSheet("大家的聊天室", listOf(FieldSpec.Text("t", "叫什麼", required = true, placeholder = "例如：茶會籌備處"), FieldSpec.Chips("who", "誰在裡面", listOf(Option(TeaWho.HER, cast.her.name), Option(TeaWho.MOREL, "摩爾國王")) + ocs.map { Option("oc_${it.id}", it.name) })), mapOf("t" to "", "who" to listOf(TeaWho.HER, TeaWho.MOREL)), { make = false },
        { v -> val w = v.list("who"); if (w.isEmpty()) "至少選一位" else { val r = RecordEntity(TimeUtil.newId("rm"), Rooms.ROOM, v.str("t").trim(), data = mapOf("who" to w.joinToString(",")), at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso()); d.vm.save(r); d.nav.go("room/${r.id}"); null } }, icon = "two", isNew = true)
}

private class Seat(val id: String, val name: String, val color: Color)

/** 其他聊天室：國王和霖蘅會自己插話；角色說什麼由你寫，上面選現在換誰說。 */
@Composable
internal fun RoomChat(d: TeaData, id: String) {
    val p = LifaTheme.colors; val cast = LocalCast.current; val ocs = d.vm.rows("ocs") { it.ocDao().observeAll() }; val room = d.vm.recs(Rooms.ROOM).firstOrNull { it.id == id }; val list = d.vm.recs(Rooms.MSG).filter { it.refId == id }.sortedBy { it.at }; val scope = d.scope
    val who = if (id == "morel") listOf(TeaWho.MOREL) else if (id.startsWith("oc_")) listOf(id) else room?.d("who").orEmpty().split(',').filter { it.isNotBlank() }
    fun seat(k: String): Seat = when { k == TeaWho.ME -> Seat(k, d.who.tea.name, p.sakura); k == TeaWho.HER -> Seat(k, cast.her.name, cast.her.color); k == TeaWho.MOREL -> Seat(k, "摩爾國王", cast.of(k).color); else -> ocs.firstOrNull { "oc_${it.id}" == k }.let { o -> Seat(k, o?.name ?: "角色", o?.palette?.firstOrNull()?.let { hexColor(it) } ?: p.indigo) } }
    var me by rememberSaveable(id) { mutableStateOf(TeaWho.ME) }; var text by rememberDraft("room:$id"); var typing by remember { mutableStateOf("") }; val state = rememberLazyListState(); val title = room?.title ?: seat(who.firstOrNull() ?: TeaWho.MOREL).name; var care by remember { mutableStateOf(false) }
    LaunchedEffect(list.size) { if (list.isNotEmpty()) state.animateScrollToItem(0) }
    fun put(k: String, s: String) { d.vm.exec { val now = TimeUtil.nowIso(); save(RecordEntity(TimeUtil.newId("rq"), Rooms.MSG, body = s, refId = id, tag = k, at = now, updatedAt = now)); room?.let { save(it.copy(updatedAt = now)) } } }
    fun send() {
        val s = text.trim(); if (s.isEmpty()) return; text = ""; SoundFx.play(Cue.MSG_OUT); put(me, s); if (me == TeaWho.ME && TeaBook.needsCare(s)) { care = true; return }
        val seen = list.takeLast(40).map { it.body }.toSet(); val auto = who.filter { it == TeaWho.MOREL || it == TeaWho.HER }.filter { it != me }; if (auto.isEmpty()) return
        // 一個人的房間一定回；人多的時候不會每個人都搶著說
        val r = kotlin.random.Random(System.nanoTime()); val talk = if (who.size == 1) auto else auto.shuffled(r).take(if (r.nextInt(100) < 55) 1 else if (r.nextBoolean()) 2 else 0)
        d.vm.exec { talk.forEach { k -> val x = roomLine(k, s, seen, r) ?: return@forEach; delay(900L + r.nextInt(900)); typing = k; delay(700L + x.length * 60L); typing = ""; put(k, x); SoundFx.play(Cue.MSG_IN) } }
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        TeaTop(title, d, icon = if (who.size > 1) "two" else "chat")
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state, reverseLayout = true, contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (typing.isNotBlank()) item(key = "ty") { Hint("${seat(typing).name}正在輸入……") }
            items(list.asReversed(), key = { it.id }) { m -> val s = seat(m.tag); val mine = m.tag == TeaWho.ME; var menu by remember { mutableStateOf(false) }
                if (menu) TeaSheet({ menu = false }) { ListRow("拿掉這句", icon = "x", onClick = { menu = false; d.vm.bin("茶話的一句", "拿掉一句了") { delete(m) } }) }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
                    if (!mine) Text(s.name, style = MaterialTheme.typography.labelSmall, color = p.inkOf(s.color), modifier = Modifier.padding(start = 12.dp, bottom = 2.dp))
                    Text(m.body, Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(22.dp)).background(p.mix(s.color, if (mine) 0.42f else 0.24f)).combinedClickable(onClick = {}, onLongClick = { menu = true }).padding(horizontal = 16.dp, vertical = 11.dp), style = MaterialTheme.typography.bodyLarge, color = p.ink)
                } }
            if (list.isEmpty()) item { TeaEmpty("chat", "還沒有人說話", if (id == "morel") "國王回得很快，也很容易離題。" else "選下面的名字，換誰說就由你寫。") }
        }
        if (care) CareCard(d.openApp, Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) { care = false }
        val seats = listOf(TeaWho.ME) + who.filter { it != TeaWho.MOREL || who.size > 1 }
        if (seats.size > 1) Row(Modifier.fillMaxWidth().sideScroll().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { seats.forEach { k -> Chip(if (k == TeaWho.ME) "我" else seat(k).name, me == k, { me = k }) } }
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { TeaField(text, { text = it }, if (me == TeaWho.ME) "說點什麼" else "${seat(me).name}會說什麼", Modifier.weight(1f), onSend = { send() }); Spacer(Modifier.width(6.dp)); TeaIcon("send", "送出", mono = true) { send() } }
    }
}
