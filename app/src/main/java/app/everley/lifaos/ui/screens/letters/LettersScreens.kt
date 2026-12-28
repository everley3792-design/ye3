// File: app/src/main/java/app/everley/lifaos/ui/screens/letters/LettersScreens.kt
package app.everley.lifaos.ui.screens.letters

import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import app.everley.lifaos.ui.components.dashedBorder
import app.everley.lifaos.ui.components.AddTile
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.data.local.entity.OmikujiSlipEntity
import app.everley.lifaos.data.local.entity.MailLetterEntity
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.catchTaps
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.MailNpcEntity
import app.everley.lifaos.data.local.entity.TheaterLineEntity
import app.everley.lifaos.data.repository.chatNpc
import app.everley.lifaos.data.repository.generateChronicle
import app.everley.lifaos.data.repository.readLetter
import app.everley.lifaos.data.repository.achievementProgress
import app.everley.lifaos.data.repository.markStampsSeen
import app.everley.lifaos.data.repository.toggleManualStamp
import app.everley.lifaos.data.repository.replyLetter
import app.everley.lifaos.data.repository.writeLetter
import app.everley.lifaos.ui.RewardPopup
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.bool
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.calmer
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

// ───────────────────────────── 信箱 ─────────────────────────────

private fun letterIcon(kind: String) = when (kind) { "postcard" -> "image"; "word" -> "feather"; "self" -> "send"; "milestone" -> "crown"; else -> "mail" }

private fun affLevel(a: Int): Int = (a / 20 + 1).coerceIn(1, 5)
private fun npcKind(k: String) = when (k) { "future" -> "4D 未來的自己"; "tulpa" -> "Tulpa 夥伴"; "wonder" -> "仙境居民"; "pets" -> "毛孩守護隊"; else -> "島上居民" }

/** 神秘信箱（網頁版）：上排居民頭像與好感點點，信件與好感度兩頁；信打開是一張信紙，聊天用對話框說。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MailboxScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    // 霖蘅的信收在茶話「我們的書」，這裡是島上居民和未來的自己
    val letters0 = vm.rows("letters") { it.mailLetterDao().observeAll() }; val npcs0 = vm.rows("npcs") { it.mailNpcDao().observeAll() }
    val hers = remember(npcs0) { npcs0.filter { app.everley.lifaos.data.repository.isHerNpc(it) }.map { it.id }.toSet() }
    val letters = remember(letters0, hers) { letters0.filter { !app.everley.lifaos.data.repository.isHerLetter(it, hers) } }; val npcs = remember(npcs0) { npcs0.filter { it.id !in hers } }; val herNew = letters0.count { !it.read && app.everley.lifaos.data.repository.isHerLetter(it, hers) }
    val lines = vm.rows("theaterLines") { it.theaterLineDao().observeAll() }
    val tulpas = vm.rows("tulpas") { it.tulpaDao().observeAll() }
    var tab by rememberSaveable { mutableStateOf("inbox") }
    var sel by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf("all") }
    var open by rememberSaveable { mutableStateOf("") }
    var queue by rememberSaveable { mutableStateOf(listOf<String>()) }
    var editNpc by remember { mutableStateOf<MailNpcEntity?>(null) }
    var newNpc by remember { mutableStateOf(false) }
    var editLine by remember { mutableStateOf<TheaterLineEntity?>(null) }
    var newLineFor by remember { mutableStateOf<String?>(null) }
    var writing by remember { mutableStateOf(false) }
    var editLetter by remember { mutableStateOf<MailLetterEntity?>(null) }
    val unreadBy = remember(letters) { letters.filter { !it.read }.groupingBy { it.npcId }.eachCount() }
    val unread = letters.count { !it.read }
    val npc = npcs.firstOrNull { it.id == sel } ?: npcs.firstOrNull()

    ScreenList {
        item {
            Row(Modifier.fillMaxWidth().sideScroll(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                npcs.forEach { n -> NpcAvatar(n, tab == "npc" && npc?.id == n.id, (unreadBy[n.id] ?: 0) > 0) { sel = n.id; tab = "npc" } }
                Column(Modifier.width(64.dp).clickable { newNpc = true }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(54.dp).dashedBorder(p.line2, 27.dp), contentAlignment = Alignment.Center) { LifaIcon("plus", "新增居民", size = 22.dp, tint = p.ink3) }
                    Text("新增", style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        item { SegTabs(listOf(ChipOption("inbox", "信件", "mail", unread), ChipOption("npc", "居民", "heart")), tab, { tab = it }) }
        if (tab == "inbox") {
            val shown0 = letters.filter { !it.read }.sortedByDescending { it.at }
            if (unread > 0) item {
                Column(Modifier.padding(horizontal = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { app.everley.lifaos.ui.art.PigeonArt(size = 58.dp); Spacer(Modifier.width(10.dp)); Text("信鴿送來 $unread 封新信。", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)) }
                    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NookButton("連著讀", { queue = shown0.map { it.id }; open = shown0.first().id }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "mail", small = true)
                        NookButton("一鍵收好", { vm.exec { letters.filter { !it.read }.forEach { l -> readLetter(l.id) } } }, Modifier.weight(1f), kind = ButtonKind.GHOST, small = true)
                    }
                }
            }
            if (hers.isNotEmpty()) item(key = "hers") { ListRow("霖蘅的信", subtitle = if (herNew > 0) "$herNew 封還沒拆，在茶話「我們的書」" else "收在茶話「我們的書」", icon = "fan", iconTint = p.mint, onClick = { scope.open("tea/ours/mail") }) }
            item(key = "capsule") { CapsuleCard(vm) }
            item { ChoiceChipRow(listOf(ChipOption("all", "全部"), ChipOption("letter", "信與明信片", "mail"), ChipOption("word", "單字卡", "book")), kind, { kind = it }) }
            val shown = letters.filter { kind == "all" || (it.kind == "word") == (kind == "word") }.sortedWith(compareBy<MailLetterEntity> { it.read }.thenByDescending { it.at })
            if (shown.isEmpty()) item { EmptyState("信箱空空的，信會慢慢飄來。", icon = "mail", action = { NookButton("寫給未來的自己", { writing = true }, icon = "feather") }) }
            shown.forEach { l ->
                item(key = l.id) {
                    val n = npcs.firstOrNull { it.id == l.npcId }
                    ListRow(
                        l.subject, subtitle = "${n?.name ?: l.fromName.ifBlank { "夥伴" }}・${TimeUtil.friendly(l.at)}", icon = letterIcon(l.kind), iconTint = n?.colorHex?.let { hexColor(it).calmer() } ?: p.sakura,
                        onClick = { queue = shown.map { it.id }; open = l.id; app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.PAGE) },
                        trailing = { if (!l.read) Box(Modifier.size(12.dp).clip(RoundedCornerShape(6.dp)).background(p.coral)) else if (l.reply.isNotBlank()) LifaIcon("send", "已回信", size = 16.dp, tint = p.ink3) else LifaIcon("chev", null, size = 18.dp, tint = p.ink3) },
                    )
                }
            }
            item { AddTile("寫一張明信片（給自己或夥伴）", { writing = true }) }
        } else if (npc == null) item { EmptyState("還沒有居民。", icon = "heart", action = { NookButton("請一位來住", { newNpc = true }, icon = "plus") }) }
        else {
            val c = hexColor(npc.colorHex).calmer()
            val canChat = npc.lastChatDate != TimeUtil.todayKey()
            item(key = "npc_" + npc.id) {
                LifaCard(accent = c) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        app.everley.lifaos.ui.components.Portrait(npc.avatar, size = 64.dp, background = c) { LifaIcon(npc.icon, null, size = 34.dp, tint = androidx.compose.ui.graphics.Color.White) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(npc.name, style = MaterialTheme.typography.titleLarge, color = p.ink)
                            Hint("${npcKind(npc.kind)}・好感度 Lv.${affLevel(npc.affinity)}")
                        }
                        IconCircleButton("edit", "編輯 ${npc.name}", { editNpc = npc }, size = 40.dp, background = p.surface)
                    }
                    LifaProgressBar(npc.affinity / 100f, color = c, modifier = Modifier.padding(top = 10.dp))
                    Row(Modifier.padding(top = 4.dp)) { Text("${npc.affinity}/100", style = MaterialTheme.typography.labelSmall, color = p.ink2, modifier = Modifier.weight(1f)); Hint("回信、聊天、遠征都會增加好感度") }
                    NookButton(if (canChat) "聊聊天（今日 +2）" else "今天聊過了，再聽一段小劇場", {
                        val id = npc.id; val who = npc.name
                        vm.exec { val t = chatNpc(id); if (t.isNotBlank()) LifaMessenger.say(t, who = who) }
                    }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = if (canChat) ButtonKind.LEAF else ButtonKind.SOFT, icon = "chat")
                }
            }
            item { SectionHeader("小劇場語錄") { NookButton("新增", { newLineFor = npc.id }, kind = ButtonKind.SOFT, icon = "plus", small = true) } }
            val mine = lines.filter { it.npcId == npc.id }.sortedBy { it.need }
            if (mine.isEmpty()) item { EmptyState("還沒有小劇場語錄。", icon = "chat", action = { NookButton("寫一句", { newLineFor = npc.id }, icon = "plus") }) }
            mine.forEach { ln ->
                item(key = ln.id) {
                    val ok = npc.affinity >= ln.need
                    ListRow(
                        if (ok) ln.text else "好感度 ${ln.need} 解鎖", subtitle = "需要好感度 ${ln.need}", icon = if (ok) "chat" else "lock", iconTint = if (ok) c else p.ink3,
                        onClick = { if (ok) LifaMessenger.say(ln.text, who = npc.name) else editLine = ln }, trailing = { IconCircleButton("edit", "編輯台詞", { editLine = ln }, size = 36.dp, background = androidx.compose.ui.graphics.Color.Transparent, tint = p.ink3) },
                    )
                }
            }
        }
        // 島上和學校是同一群鄰居：同學、老師也住在這份名冊裡
        if (tab == "npc") { item(key = "mates_h") { SectionHeader("學校的人") { NookButton("學校生活", { scope.open("academy/life") }, kind = ButtonKind.GHOST, small = true) } }
            (listOf(app.everley.lifaos.data.content.School.adviser) + app.everley.lifaos.data.content.School.mates + app.everley.lifaos.data.content.School.teachers).forEach { x -> item(key = "sp_" + x.id) { app.everley.lifaos.ui.screens.academy.PersonRow(x, if (app.everley.lifaos.ui.i18n.Lang.en) x.aboutEn else x.about) } } }
    }

    val whys = vm.rows("rec_why") { it.recordDao().observeKind("why") }
    if (open.isNotBlank()) androidx.compose.runtime.CompositionLocalProvider(LocalWhy provides whys.associateBy { it.id }) { LetterReader(
        queue.ifEmpty { listOf(open) }, open, letters, npcs, onSeen = { id -> if (letters.any { it.id == id && !it.read }) vm.exec { readLetter(id) } },
        onClose = { open = "" }, onEdit = { l -> open = ""; editLetter = l }, onDelete = { l -> vm.delete(l) },
    ) { l, r -> vm.exec { replyLetter(l.id, r); LifaMessenger.banner("回信送出了", "神秘信箱", "send") } } }
    if (writing || editLetter != null) {
        val e = editLetter
        CrudSheet(
            title = if (e == null) "寫一張明信片" else "編輯信件",
            fields = if (e == null) listOf(
                FieldSpec.Pick("to", "寄給", listOf(app.everley.lifaos.ui.components.Option("", "未來的自己")) + npcs.map { app.everley.lifaos.ui.components.Option(it.name, it.name) }),
                FieldSpec.Text("subject", "標題"), FieldSpec.Text("body", "內容", multiline = true, required = true),
            ) else listOf(FieldSpec.Text("subject", "標題", required = true), FieldSpec.Text("body", "內容", multiline = true)),
            initial = mapOf("to" to "", "subject" to (e?.subject ?: ""), "body" to (e?.body ?: "")), onDismiss = { writing = false; editLetter = null }, icon = "feather", isNew = e == null,
            note = if (e == null) "寫給未來的自己的信會收在信箱裡，想看的時候再打開。" else "",
            onSave = { v ->
                val sub = v.str("subject").trim(); val body = v.str("body").trim(); val to = v.str("to")
                if (e != null) vm.save(e.copy(subject = sub, body = body), sub) else vm.exec { writeLetter(to, sub, body); LifaMessenger.banner("信寫好了", to.ifBlank { "給未來的自己" }, "send") }
                null
            },
            onDelete = e?.let { l -> { vm.delete(l) } },
        )
    }
    if (newNpc || editNpc != null) {
        val base = editNpc ?: MailNpcEntity(id = TimeUtil.newId("np"), name = "")
        CrudSheet(
            title = if (editNpc == null) "新增居民" else "編輯居民",
            fields = listOf(
                FieldSpec.Picture("avatar", "照片"), FieldSpec.Text("name", "名字", required = true),
                FieldSpec.Pick("kind", "類型", listOf("future" to "未來的自己", "tulpa" to "Tulpa", "wonder" to "仙境居民", "pets" to "毛孩", "custom" to "自訂").map { app.everley.lifaos.ui.components.Option(it.first, it.second) }),
                FieldSpec.Pick("tulpaId", "對應 Tulpa（可選）", listOf(app.everley.lifaos.ui.components.Option("", "（無）")) + tulpas.map { app.everley.lifaos.ui.components.Option(it.id, it.name) }),
                FieldSpec.Pick("icon", "圖示", Opts.icons + listOf("companion", "fan", "person", "crown").map { app.everley.lifaos.ui.components.Option(it, it) }), FieldSpec.ColorPick("colorHex", "代表色"),
                FieldSpec.Number("affinity", "好感度（0～100）", max = 100.0), FieldSpec.Toggle("autoLetters", "每天自動寄一張小紙條"), FieldSpec.Lines("pool", "小紙條語錄", hint = "一行一則，每天隨機寄一則"),
            ),
            initial = mapOf("avatar" to base.avatar, "name" to base.name, "kind" to base.kind, "tulpaId" to base.tulpaId, "icon" to base.icon, "colorHex" to base.colorHex, "affinity" to base.affinity, "autoLetters" to base.autoLetters, "pool" to base.pool),
            onDismiss = { newNpc = false; editNpc = null }, icon = "person", isNew = editNpc == null, note = "放下居民會一併清掉他的台詞。",
            onSave = { v ->
                vm.save(base.copy(avatar = v.str("avatar"), name = v.str("name").trim(), kind = v.str("kind").ifBlank { "custom" }, tulpaId = v.str("tulpaId"), icon = v.str("icon").ifBlank { "star" }, colorHex = v.str("colorHex").ifBlank { base.colorHex }, affinity = v.int("affinity").coerceIn(0, 100), autoLetters = v.bool("autoLetters"), pool = v.list("pool")), v.str("name").trim())
                null
            },
            onDelete = editNpc?.let { e -> { vm.delete(e) } },
        )
    }
    if (newLineFor != null || editLine != null) {
        val base = editLine ?: TheaterLineEntity(id = TimeUtil.newId("tl"), npcId = newLineFor.orEmpty(), text = "")
        CrudSheet(
            title = if (editLine == null) "新增台詞" else "編輯台詞",
            fields = listOf(FieldSpec.Text("text", "台詞／小劇場", required = true, multiline = true), FieldSpec.Number("need", "解鎖所需好感度", max = 100.0)),
            initial = mapOf("text" to base.text, "need" to base.need),
            onDismiss = { newLineFor = null; editLine = null }, icon = "chat", isNew = editLine == null,
            onSave = { v -> vm.save(base.copy(text = v.str("text").trim(), need = v.int("need").coerceIn(0, 100))); null },
            onDelete = editLine?.let { e -> { vm.delete(e) } },
        )
    }
}

@Composable
private fun NpcAvatar(n: MailNpcEntity, on: Boolean, unread: Boolean, onClick: () -> Unit) {
    val p = LifaTheme.colors
    val c = hexColor(n.colorHex).calmer()
    Column(Modifier.width(64.dp).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            app.everley.lifaos.ui.components.Portrait(n.avatar, size = 54.dp, background = if (on) c else p.mix(c, 0.35f)) { LifaIcon(n.icon, null, size = 28.dp, tint = if (on) androidx.compose.ui.graphics.Color.White else p.inkOf(c)) }
            if (unread) Box(Modifier.align(Alignment.TopEnd).size(14.dp).clip(androidx.compose.foundation.shape.CircleShape).background(p.coral))
        }
        Text(n.name.substringBefore(' '), style = MaterialTheme.typography.labelSmall, color = p.ink, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        Row(Modifier.padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(5) { i -> Box(Modifier.size(6.dp).clip(androidx.compose.foundation.shape.CircleShape).background(if (i < affLevel(n.affinity)) c else p.line2)) }
        }
    }
}

/** 一張攤開的信紙：橫線、署名、三個快速回信，也能自己寫。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LetterPaper(l: MailLetterEntity, n: MailNpcEntity?, onClose: () -> Unit, onEdit: (() -> Unit)?, onDelete: () -> Unit, onReply: (String) -> Unit) {
    val p = LifaTheme.colors
    val c = n?.colorHex?.let { hexColor(it).calmer() } ?: p.sakura
    var text by app.everley.lifaos.ui.components.rememberDraft("mail:${l.id}")
    var own by remember(l.id) { mutableStateOf(text.isNotBlank()) }
    Box(Modifier.fillMaxWidth()) {
        val rule = p.mix(c, 0.22f)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.paper).catchTaps()
                .border(4.dp, p.mix(c, 0.5f), RoundedCornerShape(26.dp)).padding(22.dp),
        ) {
            Hint("${n?.name ?: l.fromName.ifBlank { "夥伴" }}・${TimeUtil.friendly(l.at)}")
            Text(l.subject, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
            Text(
                l.body, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 32.sp), color = p.ink,
                modifier = Modifier.fillMaxWidth().drawBehind { val h = 32.sp.toPx(); var y = h; while (y <= size.height + 1f) { drawLine(rule, androidx.compose.ui.geometry.Offset(0f, y - 3.dp.toPx()), androidx.compose.ui.geometry.Offset(size.width, y - 3.dp.toPx()), 1.5.dp.toPx()); y += h } },
            )
            Text("— ${n?.name ?: l.fromName.ifBlank { "夥伴" }}", style = MaterialTheme.typography.labelLarge, color = p.inkOf(c), textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            LocalWhy.current["why_${l.body.hashCode()}"]?.let { w -> var show by remember(l.id) { mutableStateOf(false) }; Text(if (show) "因為${w.body}。" else "為什麼寄這封？", style = MaterialTheme.typography.labelMedium, color = p.ink3, modifier = Modifier.clickable { show = true }.padding(vertical = 6.dp)) }
            Spacer(Modifier.height(12.dp))
            if (l.reply.isNotBlank()) Text("你回了：${l.reply}", style = MaterialTheme.typography.bodySmall, color = p.ink2)
            else if (l.kind != "word") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("謝謝你，我收到了", "我會好好的", "我也想你").forEach { t -> NookButton(t, { onReply(t) }, kind = ButtonKind.SOFT, small = true, cue = app.everley.lifaos.audio.Cue.MSG_OUT) }
                    NookButton("自己寫", { own = !own }, kind = ButtonKind.GHOST, icon = "feather", small = true)
                }
                if (own) {
                    OutlinedTextField(text, { app.everley.lifaos.audio.SoundFx.type(); text = it }, Modifier.fillMaxWidth().padding(top = 8.dp), minLines = 2, label = { Text("回信") })
                    NookButton("寄出", { onReply(text.trim()); text = "" }, Modifier.padding(top = 8.dp), kind = ButtonKind.LEAF, icon = "send", enabled = text.isNotBlank())
                }
            }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onEdit != null) NookButton("編輯", onEdit, kind = ButtonKind.GHOST, icon = "edit", small = true)
                NookButton("丟掉", onDelete, kind = ButtonKind.GHOST, icon = "trash", small = true)
                Spacer(Modifier.weight(1f))
                NookButton("收好", onClose, kind = ButtonKind.SOFT, icon = "check", small = true)
            }
        }
    }
}

/** 一封接一封讀：往上滑就是下一封，翻到哪封就算讀過哪封。順序在打開的那一刻排好，讀的時候不會跳來跳去。 */
@Composable
internal fun LetterReader(ids: List<String>, start: String, letters: List<MailLetterEntity>, npcs: List<MailNpcEntity>, onSeen: (String) -> Unit, onClose: () -> Unit, onEdit: ((MailLetterEntity) -> Unit)?, onDelete: (MailLetterEntity) -> Unit, onReply: (MailLetterEntity, String) -> Unit) {
    val p = LifaTheme.colors
    val co = androidx.compose.runtime.rememberCoroutineScope()
    val pager = androidx.compose.foundation.pager.rememberPagerState(ids.indexOf(start).coerceAtLeast(0)) { ids.size }
    var first by remember { mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(pager.settledPage) { ids.getOrNull(pager.settledPage)?.let(onSeen); if (!first) app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.PAGE); first = false }
    androidx.compose.ui.window.Dialog({ app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.SHEET_DOWN); onClose() }, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        app.everley.lifaos.ui.components.BarsTone(p.isDark)
        app.everley.lifaos.ui.components.HoldPopups()
        Column(Modifier.fillMaxSize().background(p.mix(p.sakura, 0.14f, p.appBase)).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                IconCircleButton("x", "收好", { app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.SHEET_DOWN); onClose() }, size = 48.dp)
                Text("${pager.currentPage + 1} / ${ids.size}", style = MaterialTheme.typography.titleMedium, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(48.dp))
            }
            androidx.compose.foundation.pager.VerticalPager(pager, Modifier.weight(1f).fillMaxWidth(), key = { ids[it] }) { i ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val l = letters.firstOrNull { it.id == ids[i] }
                    if (l == null) Hint("這封收走了。", Modifier.padding(40.dp))
                    else LetterPaper(l, npcs.firstOrNull { it.id == l.npcId }, onClose, onEdit?.let { f -> { f(l) } }, { onDelete(l) }) { r -> onReply(l, r) }
                }
            }
            val rest = ids.size - 1 - pager.currentPage
            NookButton(if (rest > 0) "下一封（還有 $rest 封）" else "都讀完了", { if (rest > 0) co.launch { pager.animateScrollToPage(pager.currentPage + 1) } else onClose() }, Modifier.fillMaxWidth().padding(16.dp), kind = if (rest > 0) ButtonKind.LEAF else ButtonKind.SOFT, icon = if (rest > 0) "down" else "check")
        }
    }
}

// ───────────────────────────── 吟遊詩人 ─────────────────────────────

/** 吟遊詩人（網頁版冒險紀）：週報、月報、年報。只記錄高光與累積，沒有缺點欄。 */
@Composable
fun ChronicleScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val list = vm.rows("chronicles") { it.chronicleDao().observeAll() }
    var kind by rememberSaveable { mutableStateOf("week") }
    val mine = list.filter { it.kind == kind }.sortedByDescending { it.at }

    ScreenList {
        item {
            LifaCard(accent = p.star) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon("scroll", null, size = 28.dp, tint = p.inkOf(p.wood))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("冒險紀", style = MaterialTheme.typography.titleMedium, color = p.ink)
                        Hint("吟遊詩人只記錄你的高光與累積，沒有缺點欄，也沒有「沒做到」。")
                    }
                }
            }
        }
        item { SegTabs(listOf(ChipOption("week", "週報"), ChipOption("month", "月報"), ChipOption("year", "年報")), kind, { kind = it }) }
        item {
            val label = when (kind) { "month" -> "本月"; "year" -> "今年"; else -> "本週" }
            NookButton("翻開${label}的冒險紀", { vm.exec { generateChronicle(kind); LifaMessenger.banner("詩人寫好了，你今天也值得被好好記錄", "吟遊詩人", "scroll") } }, Modifier.fillMaxWidth(), icon = "scroll", big = true, cue = app.everley.lifaos.audio.Cue.PAGE)
        }
        if (mine.isEmpty()) item { EmptyState("還沒有這一類的紀錄，按上面的按鈕讓詩人寫一篇。", icon = "scroll") }
        mine.firstOrNull()?.let { c -> item(key = c.id) { ChronCard(c, true) { vm.delete(c) } } }
        if (mine.size > 1) {
            item { SectionHeader("往期") { Hint("${mine.size - 1} 篇") } }
            mine.drop(1).take(24).forEach { c -> item(key = c.id) { ChronCard(c, false) { vm.delete(c) } } }
        }
    }
}

private fun hlIcon(t: String): String = when {
    "專注" in t -> "timer"; "任務" in t || "蓋" in t -> "flag"; "Boss" in t || "擊敗" in t -> "sword"; "肯定" in t || "覆寫" in t -> "sparkle"; "信" in t -> "mail"
    "扭蛋" in t -> "gacha"; "遠征" in t -> "compass"; "毛孩" in t || "照顧" in t -> "paw"; "存" in t || "收入" in t || "入帳" in t -> "wallet"; "塔羅" in t -> "cards"; "技能" in t -> "tree"; else -> "star"
}

@Composable
private fun ChronCard(c: app.everley.lifaos.data.local.entity.ChronicleEntity, startOpen: Boolean, onDelete: () -> Unit) {
    val p = LifaTheme.colors
    var open by rememberSaveable(c.id) { mutableStateOf(startOpen) }
    LifaCard(accent = if (open) p.wood else null, onClick = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Hint(c.periodKey.ifBlank { TimeUtil.friendly(c.at) })
                Text(c.title, style = MaterialTheme.typography.titleLarge, color = p.ink)
            }
            IconCircleButton("trash", "刪除 ${c.title}", onDelete, size = 38.dp, background = androidx.compose.ui.graphics.Color.Transparent, tint = p.ink3)
        }
        if (c.best.isNotBlank()) Text("「${c.best}」", style = MaterialTheme.typography.titleMedium, color = p.inkOf(p.wood), modifier = Modifier.padding(top = 6.dp))
        if (open) {
            Spacer(Modifier.height(8.dp))
            c.highlights.forEach { h ->
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(28.dp).clip(RoundedCornerShape(10.dp)).background(p.mix(p.star, 0.35f)), contentAlignment = Alignment.Center) { LifaIcon(hlIcon(h), null, size = 16.dp, tint = p.inkOf(p.wood)) }
                    Spacer(Modifier.width(10.dp))
                    Text(h, style = MaterialTheme.typography.bodyMedium, color = p.ink)
                }
            }
            if (c.poem.isNotBlank()) Text(c.poem, style = MaterialTheme.typography.bodyLarge, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
        }
    }
}

// ───────────────────────────── 護照 ─────────────────────────────

/** 成就印章護照：統計值到了就自動蓋章（每枚附一點鈴錢），只會越蓋越多。沒有自動條件的印章可以自己蓋。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PassportScreen(scope: AppScope) {
    var page by rememberSaveable { mutableStateOf(if (scope.sub == "stamps") "stamps" else "me") }
    val tabs: @Composable () -> Unit = { SegTabs(listOf(ChipOption("me", "我", "person"), ChipOption("stamps", "印章", "stamp")), page, { page = it }) }
    if (page == "me") app.everley.lifaos.ui.screens.me.MePage(scope, tabs) else StampPage(scope, tabs)
}

/** 成就印章。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StampPage(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val player by vm.player.collectAsStateWithLifecycle()
    val face by vm.face.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    val list = vm.rows("achievements") { it.achievementDao().observeAll() }
    val progress by androidx.compose.runtime.produceState(emptyMap<String, Int>(), list.size, list.count { it.unlockedAt.isNotBlank() }) { value = vm.repo.achievementProgress() }
    var filter by rememberSaveable { mutableStateOf("all") }
    var editing by remember { mutableStateOf<app.everley.lifaos.data.local.entity.AchievementEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { vm.exec { markStampsSeen() } }
    val earned = list.count { it.unlockedAt.isNotBlank() }
    // 隱藏的印章：沒蓋上之前只看得到「？？？」，而且排在最後面
    fun secret(a: app.everley.lifaos.data.local.entity.AchievementEntity) = a.id.startsWith("hd_") && a.unlockedAt.isBlank()
    val hiddenLeft = list.count { secret(it) }
    val shown = when (filter) { "got" -> list.filter { it.unlockedAt.isNotBlank() }; "next" -> list.filter { it.unlockedAt.isBlank() && !secret(it) }.sortedByDescending { a -> if (a.gte <= 0) 0f else (progress[a.stat] ?: 0).toFloat() / a.gte }; else -> list.filterNot { secret(it) } + list.filter { secret(it) } }

    ScreenList {
        item { tabs() }
        item {
            LifaCard(accent = p.wood) {
                Text("${face.nickname} 的護照", style = MaterialTheme.typography.titleLarge, color = p.ink)
                Text("已蓋 $earned / ${list.size} 枚・每枚 +${rules.stampBells} ${rules.bellsName}", style = MaterialTheme.typography.bodyMedium, color = p.ink2)
                LifaProgressBar(if (list.isEmpty()) 0f else earned.toFloat() / list.size, color = p.wood, modifier = Modifier.padding(top = 6.dp))
            }
        }
        item { ChoiceChipRow(listOf(ChipOption("all", "全部"), ChipOption("next", "快蓋到了", "flag"), ChipOption("got", "已蓋", "stamp", earned)), filter, { filter = it }) }
        item { AddHeader("印章", { creating = true }) }
        item {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), maxItemsInEachRow = 3) {
                shown.forEach { a ->
                    val on = a.unlockedAt.isNotBlank()
                    val v = progress[a.stat] ?: 0
                    val c = hexColor(a.colorHex).calmer()
                    val sec = secret(a)
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(if (on) p.tint(c, 0.35f) else p.surface)
                            .clickable { if (sec) LifaMessenger.banner("不知道什麼時候會蓋上。它自己知道。", "隱藏的印章", "seal") else if (a.stat.isBlank()) vm.exec { toggleManualStamp(a.id) } else editing = a }.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        LifaIcon(if (on) a.icon else "lock", null, size = 26.dp, tint = if (on) p.inkOf(c) else p.ink3)
                        Text(if (sec) "？？？" else a.title, style = MaterialTheme.typography.labelMedium, color = if (on) p.ink else p.ink3, textAlign = TextAlign.Center, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(
                            when { on -> "已蓋章"; sec -> "隱藏"; a.stat.isBlank() -> "點一下自己蓋"; else -> "${v.coerceAtMost(a.gte)}/${a.gte}" },
                            style = MaterialTheme.typography.labelSmall, color = p.ink3,
                        )
                    }
                }
            }
        }
        item { Hint("點印章可以看說明或編輯；沒有自動條件的印章，點一下就能自己蓋。" + if (hiddenLeft > 0) "還有 $hiddenLeft 枚隱藏的，會在某一天自己出現。" else "") }
    }

    if (creating || editing != null) {
        val base = editing ?: app.everley.lifaos.data.local.entity.AchievementEntity(id = TimeUtil.newId("ach"), title = "", sortOrder = list.size)
        CrudSheet(
            title = if (editing == null) "新增印章" else base.title,
            fields = listOf(
                FieldSpec.Text("title", "印章名稱", required = true), FieldSpec.Text("desc", "說明"),
                FieldSpec.Pick("icon", "圖示", Opts.icons + app.everley.lifaos.ui.components.Option("stamp", "stamp")), FieldSpec.ColorPick("colorHex", "顏色"),
                FieldSpec.Text("stat", "自動條件（統計名稱，留空就是自己蓋）", hint = "例如 questsDone、petCares、tarotDexAll、loginDays"),
                FieldSpec.Number("gte", "達到多少", max = 100_000.0),
            ),
            initial = mapOf("title" to base.title, "desc" to base.desc, "icon" to base.icon, "colorHex" to base.colorHex, "stat" to base.stat, "gte" to base.gte),
            onDismiss = { creating = false; editing = null }, icon = "stamp", isNew = editing == null,
            note = if (base.unlockedAt.isNotBlank()) "${TimeUtil.friendly(base.unlockedAt)}蓋章" else "",
            onSave = { v -> vm.save(base.copy(title = v.str("title").trim(), desc = v.str("desc"), icon = v.str("icon").ifBlank { "stamp" }, colorHex = v.str("colorHex").ifBlank { base.colorHex }, stat = v.str("stat").trim(), gte = v.int("gte").coerceAtLeast(0)), v.str("title").trim()); null },
            onDelete = editing?.let { e -> { vm.delete(e) } },
        )
    }
}

// ───────────────────────────── 籤詩與轉盤紀錄 ─────────────────────────────

/** 籤詩列表：整本籤詩（可新增、編輯），另外兩頁是抽籤與轉盤的紀錄。 */
@Composable
fun SlipListScreen(scope: AppScope) {
    val vm = scope.vm
    val draws = vm.rows("omikujiDraws") { it.omikujiDrawDao().observeAll() }
    val slips by vm.omikujiSlips.collectAsStateWithLifecycle()
    val spins = vm.rows("wheelSpins") { it.wheelSpinDao().observeAll() }
    var tab by rememberSaveable { mutableStateOf("book") }
    var editing by remember { mutableStateOf<OmikujiSlipEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    val got = remember(draws) { draws.groupingBy { it.slipId }.eachCount() }
    ScreenList {
        item { SegTabs(listOf(ChipOption("book", "籤詩本", "book"), ChipOption("slip", "抽到的", "scroll"), ChipOption("wheel", "轉盤", "wheel")), tab, { tab = it }) }
        when (tab) {
            "book" -> {
                item { Hint("籤筒裡有 ${slips.size} 支籤，抽到過 ${slips.count { it.id in got }} 支。") }
                slips.forEach { sl -> item(key = sl.id) { ListRow(sl.rank + (got[sl.id]?.let { "　×$it" } ?: ""), subtitle = sl.text, icon = "sparkle", iconTint = hexColor(sl.colorHex).calmer(), onClick = { editing = sl }) } }
                item { AddTile("新增籤詩", { creating = true }) }
            }
            "slip" -> {
                if (draws.isEmpty()) item { EmptyState("還沒抽過籤。", icon = "scroll", action = { NookButton("去抽一支", { scope.open("fortune") }, icon = "sparkle") }) }
                draws.sortedByDescending { it.at }.take(80).forEach { d -> item(key = d.id) {
                    val sl = slips.firstOrNull { it.id == d.slipId }
                    ListRow(d.rank + (sl?.text?.let { "　$it" } ?: ""), subtitle = TimeUtil.friendly(d.at), icon = "scroll", iconTint = sl?.colorHex?.let { hexColor(it).calmer() } ?: LifaTheme.colors.star)
                } }
            }
            else -> {
                if (spins.isEmpty()) item { EmptyState("還沒轉過轉盤。", icon = "wheel", action = { NookButton("去轉一下", { scope.open("fortune") }, icon = "wheel") }) }
                spins.sortedByDescending { it.at }.take(80).forEach { r -> item(key = r.id) { ListRow(r.result, subtitle = "${r.wheelName}・${TimeUtil.friendly(r.at)}", icon = "wheel", iconTint = LifaTheme.colors.star) } }
            }
        }
    }
    if (creating || editing != null) {
        val base = editing ?: OmikujiSlipEntity(id = TimeUtil.newId("os"), rank = "吉")
        CrudSheet(
            title = if (editing == null) "新增籤詩" else "編輯籤詩",
            fields = listOf(FieldSpec.Text("rank", "籤等", required = true, placeholder = "大吉／中吉／星吉"), FieldSpec.Text("text", "籤詩", multiline = true), FieldSpec.Text("advice", "今日小建議", multiline = true), FieldSpec.ColorPick("colorHex", "顏色")),
            initial = mapOf("rank" to base.rank, "text" to base.text, "advice" to base.advice, "colorHex" to base.colorHex),
            onDismiss = { creating = false; editing = null }, icon = "sparkle", isNew = editing == null,
            onSave = { v -> vm.save(base.copy(rank = v.str("rank").trim(), text = v.str("text"), advice = v.str("advice"), colorHex = v.str("colorHex").ifBlank { base.colorHex }), v.str("rank").trim()); null },
            onDelete = editing?.let { e -> { vm.delete(e) } },
        )
    }
}
