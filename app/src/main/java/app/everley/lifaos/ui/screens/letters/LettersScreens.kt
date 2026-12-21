// File: app/src/main/java/app/everley/lifaos/ui/screens/letters/LettersScreens.kt
package app.everley.lifaos.ui.screens.letters

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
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
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

// ───────────────────────────── 信箱 ─────────────────────────────

private val LETTER_KINDS = mapOf("letter" to "居民來信", "postcard" to "明信片", "word" to "單字卡", "self" to "我寫的", "milestone" to "紀念信", "system" to "島務通知")
private fun letterIcon(kind: String) = when (kind) { "postcard" -> "image"; "word" -> "feather"; "self" -> "send"; "milestone" -> "crown"; else -> "mail" }

/** 神秘信箱：居民寄來的信、遠征明信片與單字卡；可以回信、和居民聊天。 */
@Composable
fun MailboxScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val letters = vm.rows("letters") { it.mailLetterDao().observeAll() }
    val npcs = vm.rows("npcs") { it.mailNpcDao().observeAll() }
    val lines = vm.rows("theaterLines") { it.theaterLineDao().observeAll() }
    var tab by rememberSaveable { mutableStateOf("mail") }
    var open by rememberSaveable { mutableStateOf("") }
    var reply by rememberSaveable { mutableStateOf("") }
    var editNpc by remember { mutableStateOf<MailNpcEntity?>(null) }
    var newNpc by remember { mutableStateOf(false) }
    var editLine by remember { mutableStateOf<TheaterLineEntity?>(null) }
    var newLineFor by remember { mutableStateOf<String?>(null) }
    var kindFilter by rememberSaveable { mutableStateOf("") }
    var writing by remember { mutableStateOf(false) }
    val kinds = letters.map { it.kind }.distinct()

    ScreenList {
        item { ChoiceChipRow(listOf(ChipOption("mail", "信件", "mail", letters.count { !it.read }), ChipOption("npc", "島上居民", "person")), tab, { tab = it }) }
        if (tab == "mail") {
            if (letters.any { !it.read }) item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                    app.everley.lifaos.ui.art.PigeonArt(size = 64.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("信鴿送來 ${letters.count { !it.read }} 封新信。", style = MaterialTheme.typography.titleMedium, color = p.ink)
                }
            }
            item { NookButton("寫一封信", { writing = true }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "feather") }
            if (kinds.size > 1) item { ChoiceChipRow(listOf(ChipOption("", "全部")) + kinds.map { ChipOption(it, LETTER_KINDS[it] ?: it, letterIcon(it), letters.count { l -> l.kind == it && !l.read }) }, kindFilter, { kindFilter = it }) }
            if (letters.isEmpty()) item { EmptyState("信箱空空的。遠征回來、居民想你的時候都會寄信。", icon = "mail") }
            letters.filter { kindFilter.isBlank() || it.kind == kindFilter }.sortedWith(compareBy<app.everley.lifaos.data.local.entity.MailLetterEntity> { it.read }.thenByDescending { it.at }).forEach { l ->
                item(key = l.id) {
                    val npc = npcs.firstOrNull { it.id == l.npcId }
                    val isOpen = open == l.id
                    LifaCard(accent = if (!l.read) npc?.colorHex?.let { hexColor(it) } ?: p.sakura else null, onClick = {
                        open = if (isOpen) "" else l.id
                        reply = l.reply
                        if (!l.read) { val id = l.id; vm.exec { readLetter(id) } }
                    }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LifaIcon(letterIcon(l.kind), null, size = 22.dp, tint = p.ink2)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(l.subject, style = MaterialTheme.typography.titleMedium, color = p.ink)
                                Text("${l.fromName.ifBlank { npc?.name ?: "某人" }}・${TimeUtil.friendly(l.at)}", style = MaterialTheme.typography.labelSmall, color = p.ink3)
                            }
                            if (!l.read) Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(p.coral))
                        }
                        if (isOpen) {
                            Spacer(Modifier.height(8.dp))
                            Text(l.body, style = MaterialTheme.typography.bodyMedium, color = p.ink)
                            if (l.kind == "letter") {
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(reply, { reply = it }, Modifier.fillMaxWidth(), minLines = 2, label = { Text("回信") })
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NookButton("寄出", { val id = l.id; val r = reply.trim(); vm.exec { replyLetter(id, r); LifaMessenger.banner("回信寄出了", l.fromName, "send") } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "send", enabled = reply.isNotBlank())
                                    NookButton("收起來", { vm.delete(l); open = "" }, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "trash")
                                }
                            } else NookButton("收起來", { vm.delete(l); open = "" }, kind = ButtonKind.GHOST, icon = "trash")
                        }
                    }
                }
            }
        } else {
            item { AddHeader("居民 ${npcs.size}", { newNpc = true }) }
            npcs.forEach { n ->
                item(key = n.id) {
                    val c = hexColor(n.colorHex)
                    val mine = lines.filter { it.npcId == n.id }.sortedBy { it.need }
                    LifaCard(accent = c) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LifaIcon(n.icon, null, size = 26.dp, tint = p.inkOf(c))
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(n.name, style = MaterialTheme.typography.titleMedium, color = p.ink)
                                Text("好感度 ${n.affinity}/100" + if (n.autoLetters) "・會主動寫信" else "", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                            }
                            IconCircleButton("edit", "編輯 ${n.name}", { editNpc = n }, size = 40.dp, background = p.surface)
                        }
                        LifaProgressBar(n.affinity / 100f, color = c, height = 6.dp, modifier = Modifier.padding(vertical = 6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NookButton("聊聊", { val id = n.id; vm.exec { val t = chatNpc(id); if (t.isNotBlank()) LifaMessenger.banner(t, n.name, n.icon) } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "chat")
                            NookButton("新增台詞", { newLineFor = n.id }, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "plus")
                        }
                        mine.forEach { ln ->
                            ListRow(if (n.affinity >= ln.need) ln.text else "好感度 ${ln.need} 解鎖", subtitle = "需要好感 ${ln.need}", onClick = { editLine = ln }, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
        }
    }

    if (writing) {
        CrudSheet(
            title = "寫一封信",
            fields = listOf(
                FieldSpec.Pick("to", "寄給", listOf(app.everley.lifaos.ui.components.Option("", "未來的自己")) + npcs.map { app.everley.lifaos.ui.components.Option(it.name, it.name) }),
                FieldSpec.Text("subject", "標題"), FieldSpec.Text("body", "內容", multiline = true, required = true),
            ),
            initial = mapOf("to" to "", "subject" to "", "body" to ""), onDismiss = { writing = false }, icon = "feather",
            note = "寫給未來的自己的信會收在信箱裡，想看的時候再打開。",
            onSave = { v -> val to = v.str("to"); val sub = v.str("subject").trim(); val body = v.str("body").trim(); vm.exec { writeLetter(to, sub, body); LifaMessenger.banner("信寫好了", to.ifBlank { "給未來的自己" }, "send") }; null },
        )
    }
    if (newNpc || editNpc != null) {
        val base = editNpc ?: MailNpcEntity(id = TimeUtil.newId("np"), name = "")
        CrudSheet(
            title = if (editNpc == null) "新增居民" else "編輯居民",
            fields = listOf(
                FieldSpec.Text("name", "名字", required = true), FieldSpec.Pick("icon", "圖示", Opts.icons), FieldSpec.ColorPick("colorHex", "顏色"),
                FieldSpec.Toggle("autoLetters", "會主動寫信"), FieldSpec.Lines("pool", "信件內容", hint = "一行一封，會隨機寄出"),
            ),
            initial = mapOf("name" to base.name, "icon" to base.icon, "colorHex" to base.colorHex, "autoLetters" to base.autoLetters, "pool" to base.pool),
            onDismiss = { newNpc = false; editNpc = null }, icon = "person", isNew = editNpc == null,
            note = "放下居民會一併清掉他的台詞。",
            onSave = { v -> vm.save(base.copy(name = v.str("name").trim(), icon = v.str("icon").ifBlank { "star" }, colorHex = v.str("colorHex").ifBlank { base.colorHex }, autoLetters = v.bool("autoLetters"), pool = v.list("pool")), v.str("name").trim()); null },
            onDelete = editNpc?.let { e -> { vm.delete(e) } },
        )
    }
    if (newLineFor != null || editLine != null) {
        val base = editLine ?: TheaterLineEntity(id = TimeUtil.newId("tl"), npcId = newLineFor.orEmpty(), text = "")
        CrudSheet(
            title = if (editLine == null) "新增台詞" else "編輯台詞",
            fields = listOf(FieldSpec.Text("text", "台詞", required = true, multiline = true), FieldSpec.Number("need", "需要好感度", max = 100.0)),
            initial = mapOf("text" to base.text, "need" to base.need),
            onDismiss = { newLineFor = null; editLine = null }, icon = "chat", isNew = editLine == null,
            onSave = { v -> vm.save(base.copy(text = v.str("text").trim(), need = v.int("need").coerceIn(0, 100))); null },
            onDelete = editLine?.let { e -> { vm.delete(e) } },
        )
    }
}

// ───────────────────────────── 吟遊詩人 ─────────────────────────────

/** 吟遊詩人：把一週、一個月、一年的高光寫成詩。只寫做到的事。 */
@Composable
fun ChronicleScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val list = vm.rows("chronicles") { it.chronicleDao().observeAll() }
    var open by rememberSaveable { mutableStateOf("") }

    ScreenList {
        item {
            LifaCard(accent = p.sakura) {
                Text("請詩人寫一篇", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Hint("詩人只記得你做到的事。")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("week" to "這週", "month" to "這個月", "year" to "今年").forEach { (k, label) ->
                        NookButton(label, {
                            vm.exec {
                                val c = generateChronicle(k)
                                vm.popup(RewardPopup(c.title, c.best, "feather", "#F28FB0", null, "吟遊詩人"))
                            }
                        }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "feather")
                    }
                }
            }
        }
        item { SectionHeader("詩集 ${list.size}") }
        if (list.isEmpty()) item { EmptyState("還沒有詩篇。", icon = "feather") }
        list.sortedByDescending { it.at }.forEach { c ->
            item(key = c.id) {
                val isOpen = open == c.id
                LifaCard(onClick = { open = if (isOpen) "" else c.id }) {
                    Text(c.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Text(TimeUtil.friendly(c.at), style = MaterialTheme.typography.labelSmall, color = p.ink3)
                    if (isOpen) {
                        Spacer(Modifier.height(8.dp))
                        Text(c.poem, style = MaterialTheme.typography.bodyLarge, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        c.highlights.forEach { h -> Text("・$h", style = MaterialTheme.typography.bodySmall, color = p.ink2) }
                        Spacer(Modifier.height(6.dp))
                        NookButton("收起來", { vm.delete(c) }, kind = ButtonKind.GHOST, icon = "trash")
                    } else Text(c.best, style = MaterialTheme.typography.bodySmall, color = p.ink2)
                }
            }
        }
    }
}

// ───────────────────────────── 護照 ─────────────────────────────

/** 成就印章護照：統計值到了就自動蓋章（每枚附一點鈴錢），只會越蓋越多。沒有自動條件的印章可以自己蓋。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PassportScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val player by vm.player.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    val list = vm.rows("achievements") { it.achievementDao().observeAll() }
    val progress by androidx.compose.runtime.produceState(emptyMap<String, Int>(), list.size, list.count { it.unlockedAt.isNotBlank() }) { value = vm.repo.achievementProgress() }
    var filter by rememberSaveable { mutableStateOf("all") }
    var editing by remember { mutableStateOf<app.everley.lifaos.data.local.entity.AchievementEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { vm.exec { markStampsSeen() } }
    val earned = list.count { it.unlockedAt.isNotBlank() }
    val shown = when (filter) { "got" -> list.filter { it.unlockedAt.isNotBlank() }; "next" -> list.filter { it.unlockedAt.isBlank() }.sortedByDescending { a -> if (a.gte <= 0) 0f else (progress[a.stat] ?: 0).toFloat() / a.gte }; else -> list }

    ScreenList {
        item {
            LifaCard(accent = p.wood) {
                Text("${player.nickname} 的護照", style = MaterialTheme.typography.titleLarge, color = p.ink)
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
                    val c = hexColor(a.colorHex)
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(if (on) p.tint(c, 0.35f) else p.surface)
                            .clickable { if (a.stat.isBlank()) vm.exec { toggleManualStamp(a.id) } else editing = a }.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        LifaIcon(if (on) a.icon else "lock", null, size = 26.dp, tint = if (on) p.inkOf(c) else p.ink3)
                        Text(a.title, style = MaterialTheme.typography.labelMedium, color = if (on) p.ink else p.ink3, textAlign = TextAlign.Center, maxLines = 2)
                        Text(
                            when { on -> "已蓋章"; a.stat.isBlank() -> "點一下自己蓋"; else -> "${v.coerceAtMost(a.gte)}/${a.gte}" },
                            style = MaterialTheme.typography.labelSmall, color = p.ink3,
                        )
                    }
                }
            }
        }
        item { Hint("點印章可以看說明或編輯；沒有自動條件的印章，點一下就能自己蓋。") }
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

@Composable
fun SlipListScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val draws = vm.rows("omikujiDraws") { it.omikujiDrawDao().observeAll() }
    val slips by vm.omikujiSlips.collectAsStateWithLifecycle()
    val spins = vm.rows("wheelSpins") { it.wheelSpinDao().observeAll() }
    var tab by rememberSaveable { mutableStateOf("slip") }
    ScreenList {
        item { ChoiceChipRow(listOf(ChipOption("slip", "籤詩", "scroll", draws.size), ChipOption("wheel", "轉盤", "wheel", spins.size)), tab, { tab = it }) }
        if (tab == "slip") {
            if (draws.isEmpty()) item { EmptyState("還沒抽過籤。", icon = "scroll", action = { NookButton("去抽一支", { scope.open("fortune") }, icon = "scroll") }) }
            draws.sortedByDescending { it.at }.take(60).forEach { d ->
                item(key = d.id) {
                    val s = slips.firstOrNull { it.id == d.slipId }
                    ListRow("${d.rank}" + (s?.text?.let { "　$it" } ?: ""), subtitle = TimeUtil.friendly(d.at) + (s?.advice?.takeIf { it.isNotBlank() }?.let { "・$it" } ?: ""), icon = "scroll", iconTint = s?.colorHex?.let { hexColor(it) } ?: p.star)
                }
            }
        } else {
            if (spins.isEmpty()) item { EmptyState("還沒轉過轉盤。", icon = "wheel", action = { NookButton("去轉一下", { scope.open("fortune") }, icon = "wheel") }) }
            spins.sortedByDescending { it.at }.take(60).forEach { s -> item(key = s.id) { ListRow(s.result, subtitle = "${s.wheelName}・${TimeUtil.friendly(s.at)}", icon = "wheel", iconTint = p.star) } }
        }
    }
}
