// File: app/src/main/java/app/everley/lifaos/ui/screens/letters/LettersScreens.kt
package app.everley.lifaos.ui.screens.letters

import androidx.compose.foundation.background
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
import app.everley.lifaos.data.repository.replyLetter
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

    ScreenList {
        item { ChoiceChipRow(listOf(ChipOption("mail", "信件", "mail", letters.count { !it.read }), ChipOption("npc", "島上居民", "person")), tab, { tab = it }) }
        if (tab == "mail") {
            if (letters.isEmpty()) item { EmptyState("信箱空空的。遠征回來、居民想你的時候都會寄信。", icon = "mail") }
            letters.sortedWith(compareBy<app.everley.lifaos.data.local.entity.MailLetterEntity> { it.read }.thenByDescending { it.at }).forEach { l ->
                item(key = l.id) {
                    val npc = npcs.firstOrNull { it.id == l.npcId }
                    val isOpen = open == l.id
                    LifaCard(accent = if (!l.read) npc?.colorHex?.let { hexColor(it) } ?: p.sakura else null, onClick = {
                        open = if (isOpen) "" else l.id
                        reply = l.reply
                        if (!l.read) { val id = l.id; vm.exec { readLetter(id) } }
                    }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LifaIcon(when (l.kind) { "postcard" -> "image"; "word" -> "feather"; else -> "mail" }, null, size = 22.dp, tint = p.ink2)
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

/** 護照印章：(統計鍵, 名稱, 圖示, 門檻)。很多印章只要回來就會慢慢蓋滿。 */
private data class PassportStamp(val key: String, val name: String, val icon: String, val need: Int)

private val PASSPORT: List<PassportStamp> = buildList {
    fun tier(key: String, icon: String, vararg pairs: Pair<Int, String>) = pairs.forEach { (n, name) -> add(PassportStamp(key, name, icon, n)) }
    tier("days", "stamp", 1 to "第一次登島", 7 to "島上一週", 30 to "島民一個月", 100 to "百日島民", 365 to "一年的島")
    tier("questsDone", "flag", 1 to "第一個章", 50 to "公會常客", 200 to "公會支柱", 500 to "傳說冒險者")
    tier("focusMinutes", "timer", 25 to "第一顆番茄", 600 to "專注十小時", 3000 to "專注五十小時")
    tier("bossesDefeated", "sword", 1 to "初次討伐", 5 to "Boss 獵人", 15 to "島的守護者")
    tier("selfCare", "drop", 1 to "照顧自己", 30 to "溫柔的習慣", 100 to "自己的好朋友")
    tier("petCares", "paw", 10 to "毛孩小幫手", 100 to "毛孩守護者", 500 to "毛孩之家")
    tier("gachaPulls", "gacha", 1 to "第一顆扭蛋", 50 to "扭蛋收藏家")
    tier("ssrPulls", "star", 1 to "金光閃閃")
    tier("crafted", "hammer", 1 to "第一次合成", 20 to "工坊師傅")
    tier("expeditionsDone", "compass", 1 to "第一張明信片", 20 to "旅行家")
    tier("overrides", "wand", 1 to "第一次覆寫", 30 to "現實編輯者")
    tier("affirmationsReceived", "sparkle", 10 to "聽見宇宙", 100 to "宇宙的頻道")
    tier("tarotDraws", "cards", 1 to "第一張牌", 30 to "直覺的朋友")
    tier("bountiesSealed", "seal", 1 to "第一枚蠟印", 10 to "接案職人", 50 to "工作室")
    tier("coolingReleased", "leaf", 1 to "放下也很棒", 10 to "溫柔的取捨")
    tier("chainsDone", "flag", 1 to "主線完成")
    tier("perksUnlocked", "tree", 1 to "第一個被動", 10 to "技能大師")
    tier("resonanceDays", "sparkle", 1 to "第一次共鳴", 30 to "共鳴之人")
    tier("escapes", "umbrella", 1 to "去避難小島", 10 to "知道怎麼休息")
    tier("vocabReviews", "feather", 20 to "單字學徒", 200 to "語言鍊金師")
    tier("practice", "swirl", 1 to "第一次練習", 50 to "穩定的練習者")
    tier("petFullDays", "heart", 1 to "毛孩滿分日", 30 to "毛孩的家人")
}

/** 成就印章護照：只會越蓋越多。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PassportScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val player by vm.player.collectAsStateWithLifecycle()
    val stamps = vm.rows("loginStamps") { it.loginStampDao().observeAll() }
    fun value(key: String): Int = if (key == "days") stamps.size else player.stats[key] ?: 0
    val earned = PASSPORT.count { value(it.key) >= it.need }

    ScreenList {
        item {
            LifaCard(accent = p.wood) {
                Text("${player.nickname} 的護照", style = MaterialTheme.typography.titleLarge, color = p.ink)
                Text("已蓋 $earned / ${PASSPORT.size} 枚", style = MaterialTheme.typography.bodyMedium, color = p.ink2)
                LifaProgressBar(earned.toFloat() / PASSPORT.size, color = p.wood, modifier = Modifier.padding(top = 6.dp))
            }
        }
        item {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), maxItemsInEachRow = 3) {
                PASSPORT.forEach { s ->
                    val v = value(s.key)
                    val on = v >= s.need
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(if (on) p.tint(p.wood, 0.35f) else p.surface).padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        LifaIcon(if (on) s.icon else "lock", null, size = 26.dp, tint = if (on) p.inkOf(p.wood) else p.ink3)
                        Text(s.name, style = MaterialTheme.typography.labelMedium, color = if (on) p.ink else p.ink3, textAlign = TextAlign.Center)
                        Text(if (on) "已蓋章" else "${v.coerceAtMost(s.need)}/${s.need}", style = MaterialTheme.typography.labelSmall, color = p.ink3)
                    }
                }
            }
        }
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
