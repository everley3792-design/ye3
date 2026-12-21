// File: app/src/main/java/app/everley/lifaos/ui/screens/growth/GrowthScreens.kt
package app.everley.lifaos.ui.screens.growth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.BookEntity
import app.everley.lifaos.data.local.entity.RewardSpec
import app.everley.lifaos.data.local.entity.TitlePartEntity
import app.everley.lifaos.data.local.entity.VocabCardEntity
import app.everley.lifaos.data.repository.ClaimOutcome
import app.everley.lifaos.data.repository.reviewVocab
import app.everley.lifaos.data.repository.selectTitlePart
import app.everley.lifaos.ui.RewardPopup
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.AddHeader
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rarityColorHex
import app.everley.lifaos.ui.screens.common.rewardIcon
import app.everley.lifaos.ui.screens.common.rewardText
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

// ───────────────────────────── 圖鑑 ─────────────────────────────

/** 圖鑑：扭蛋獎品、道具、碎片的收集進度。還沒遇到的只顯示剪影。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DexScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val machines by vm.machines.collectAsStateWithLifecycle()
    val prizes by vm.prizes.collectAsStateWithLifecycle()
    val pulls by vm.pulls.collectAsStateWithLifecycle()
    val items by vm.itemDefs.collectAsStateWithLifecycle()
    val bag by vm.bag.collectAsStateWithLifecycle()
    val fragments by vm.fragments.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf("gacha") }
    val got = pulls.map { it.prizeId }.toSet()

    ScreenList {
        item { ChoiceChipRow(listOf(ChipOption("gacha", "扭蛋獎品", "gacha"), ChipOption("items", "道具", "gift"), ChipOption("frag", "碎片", "gem")), tab, { tab = it }) }
        when (tab) {
            "gacha" -> machines.forEach { m ->
                val pool = prizes.filter { it.machineId == m.id }
                val n = pool.count { it.id in got }
                item(key = "dex_" + m.id) {
                    LifaCard(accent = hexColor(m.colorHex)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(m.name, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                            Text("$n/${pool.size}", style = MaterialTheme.typography.labelLarge, color = p.ink2)
                        }
                        LifaProgressBar(if (pool.isEmpty()) 0f else n.toFloat() / pool.size, color = hexColor(m.colorHex), height = 8.dp, modifier = Modifier.padding(vertical = 6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            pool.sortedByDescending { listOf("N", "R", "SR", "SSR").indexOf(it.rarity) }.forEach { pz ->
                                val has = pz.id in got
                                Box(Modifier.clip(RoundedCornerShape(12.dp)).background(if (has) p.tint(hexColor(rarityColorHex(pz.rarity)), 0.45f) else p.surface2).padding(horizontal = 8.dp, vertical = 4.dp)) {
                                    Text(if (has) pz.title else "？？？", style = MaterialTheme.typography.labelMedium, color = if (has) p.ink else p.ink3)
                                }
                            }
                        }
                    }
                }
            }
            "items" -> {
                val seen = bag.map { it.itemId }.toSet()
                item { Hint("拿到過的道具 ${items.count { it.id in seen }}/${items.size}") }
                items.forEach { d ->
                    item(key = d.id) {
                        val has = d.id in seen
                        ListRow(if (has) d.name else "？？？", subtitle = if (has) d.desc else "還沒遇到。合成、扭蛋或遠征可能會拿到。", icon = if (has) d.icon else "eye", iconTint = hexColor(d.colorHex))
                    }
                }
            }
            else -> fragments.forEach { f ->
                item(key = f.id) { ListRow(f.name, subtitle = f.desc.ifBlank { "目前 ${f.count} 個" }, icon = f.icon, iconTint = hexColor(f.colorHex), trailing = { Text("×${f.count}", style = MaterialTheme.typography.labelLarge, color = p.ink) }) }
            }
        }
    }
}

// ───────────────────────────── 集章 ─────────────────────────────

/** 登入集章：只增不減，沒有連續天數的壓力。累計到了就能領里程碑。 */
@Composable
fun StampsScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val stamps = vm.rows("loginStamps") { it.loginStampDao().observeAll() }
    val milestones = vm.rows("milestones") { it.stampMilestoneDao().observeAll() }
    val fragments by vm.fragments.collectAsStateWithLifecycle()
    var month by remember { mutableStateOf(TimeUtil.today().withDayOfMonth(1)) }
    val days = stamps.map { it.id }.toSet()

    ScreenList {
        item {
            LifaCard(accent = p.wood) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    app.everley.lifaos.ui.components.IconCircleButton("back", "上個月", { month = month.minusMonths(1) }, background = p.surface)
                    Text("${month.year} 年 ${month.monthValue} 月", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    app.everley.lifaos.ui.components.IconCircleButton("chev", "下個月", { month = month.plusMonths(1) }, background = p.surface)
                }
                MonthGrid(month) { d ->
                    val on = d.toString() in days
                    Box(Modifier.fillMaxWidth().aspectRatio(1f).padding(2.dp).clip(CircleShape).background(if (on) p.wood else p.surface2), contentAlignment = Alignment.Center) {
                        if (on) LifaIcon("stamp", "${d.dayOfMonth} 日已蓋章", size = 16.dp, tint = p.surface)
                        else Text("${d.dayOfMonth}", style = MaterialTheme.typography.labelSmall, color = p.ink3)
                    }
                }
                Hint("累計 ${stamps.size} 天。中間休息多久都沒關係，章只會越來越多。", Modifier.padding(top = 6.dp))
            }
        }
        item { SectionHeader("集章里程碑") }
        milestones.sortedBy { it.atDays }.forEach { m ->
            item(key = m.id) {
                val reach = stamps.size >= m.atDays
                ListRow(
                    "累計 ${m.atDays} 天", subtitle = rewardText(RewardSpec(type = m.rewardType, amount = m.amount, text = m.text), fragments),
                    icon = rewardIcon(m.rewardType), iconTint = if (reach) p.star else p.line,
                    trailing = {
                        when {
                            m.claimed -> LifaIcon("check", "已領取", size = 22.dp, tint = p.leaf)
                            reach -> NookButton("領取", {
                                vm.exec {
                                    when (val o = claimMilestone(m.id)) {
                                        is ClaimOutcome.Claimed -> vm.popup(RewardPopup("集章 ${m.atDays} 天", "謝謝你一次次回來", "stamp", "#C98F4E", o.gain, "集章"))
                                        is ClaimOutcome.NotYet -> LifaMessenger.banner(o.reason, "集章", "stamp")
                                        else -> Unit
                                    }
                                }
                            }, kind = ButtonKind.STAR)
                            else -> Text("還差 ${m.atDays - stamps.size} 天", style = MaterialTheme.typography.labelMedium, color = p.ink3)
                        }
                    },
                )
            }
        }
    }
}

/** 月曆格子：週一開頭，每格內容由 cell 決定。 */
@Composable
fun MonthGrid(month: LocalDate, cell: @Composable (LocalDate) -> Unit) {
    val p = LifaTheme.colors
    val first = month.withDayOfMonth(1)
    val lead = first.dayOfWeek.value - 1
    val total = first.lengthOfMonth()
    Column {
        Row { listOf("一", "二", "三", "四", "五", "六", "日").forEach { Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = p.ink3, textAlign = androidx.compose.ui.text.style.TextAlign.Center) } }
        val cells = (0 until lead).map { null } + (1..total).map { first.withDayOfMonth(it) }
        cells.chunked(7).forEach { week ->
            Row {
                week.forEach { d -> Box(Modifier.weight(1f)) { if (d != null) cell(d) } }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// ───────────────────────────── 稱號 ─────────────────────────────

/** 稱號：前綴＋後綴＋副職業自由組合。鎖著的詞彙會告訴你怎麼拿到。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TitlesScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val parts = vm.rows("titleParts") { it.titlePartDao().observeAll() }
    val player by vm.player.collectAsStateWithLifecycle()
    val title by vm.titleText.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<TitlePartEntity?>(null) }
    var creating by remember { mutableStateOf(false) }

    ScreenList {
        item {
            LifaCard(accent = p.star) {
                Text("現在的稱號", style = MaterialTheme.typography.labelMedium, color = p.ink2)
                Text(title.ifBlank { player.nickname }, style = MaterialTheme.typography.headlineSmall, color = p.ink)
            }
        }
        listOf("prefix" to "前綴", "suffix" to "後綴", "subjob" to "副職業").forEach { (kind, label) ->
            val list = parts.filter { it.kind == kind }
            val selected = when (kind) { "prefix" -> player.titlePrefixId; "suffix" -> player.titleSuffixId; else -> player.subJobId }
            item { AddHeader("$label ${list.count { !it.locked }}/${list.size}", if (kind == "prefix") ({ creating = true }) else null) }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    list.forEach { t ->
                        if (t.locked) PillToggle("？？？", false, { LifaMessenger.banner(t.hint.ifBlank { "繼續冒險就會解鎖" }, "稱號", "lock") }, icon = "lock")
                        else PillToggle(t.text, t.id == selected, { vm.exec { selectTitlePart(kind, t.id) } }, icon = t.icon, accent = p.star)
                    }
                }
            }
        }
        item { Hint("想改字或刪掉詞彙，點下面的清單。") }
        parts.filter { !it.locked }.forEach { t -> item(key = t.id) { ListRow(t.text, subtitle = when (t.kind) { "prefix" -> "前綴"; "suffix" -> "後綴"; else -> "副職業" }, icon = t.icon, onClick = { editing = t }) } }
    }

    if (creating || editing != null) {
        val base = editing ?: TitlePartEntity(id = TimeUtil.newId("tp"), kind = "prefix", text = "")
        CrudSheet(
            title = if (editing == null) "新增稱號詞彙" else "編輯稱號詞彙",
            fields = listOf(FieldSpec.Text("text", "詞彙", required = true), FieldSpec.Pick("kind", "放在哪裡", listOf(Option("prefix", "前綴"), Option("suffix", "後綴"), Option("subjob", "副職業"))), FieldSpec.Pick("icon", "圖示", Opts.icons)),
            initial = mapOf("text" to base.text, "kind" to base.kind, "icon" to base.icon),
            onDismiss = { creating = false; editing = null }, icon = "crown", isNew = editing == null,
            onSave = { v -> vm.save(base.copy(text = v.str("text").trim(), kind = v.str("kind").ifBlank { "prefix" }, icon = v.str("icon").ifBlank { "star" }, locked = false), v.str("text").trim()); null },
            onDelete = editing?.let { e -> { vm.delete(e) } },
        )
    }
}

// ───────────────────────────── 單字卡 ─────────────────────────────

/** 語言鍊金：Leitner 五盒複習。忘記只退一盒，不會打回原點。 */
@Composable
fun VocabScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val cards = vm.rows("vocab") { it.vocabCardDao().observeAll() }
    val today = TimeUtil.todayKey()
    val due = cards.filter { it.nextReview.isBlank() || it.nextReview <= today }
    var flipped by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<VocabCardEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    val c = due.firstOrNull()

    ScreenList {
        item {
            LifaCard(accent = p.ice) {
                Text("今天要複習 ${due.size} 張", style = MaterialTheme.typography.titleMedium, color = p.ink)
                if (c == null) Hint("今天的卡片都複習完了。")
                else {
                    Spacer(Modifier.height(8.dp))
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(c.word, style = MaterialTheme.typography.headlineMedium, color = p.ink)
                        if (c.partOfSpeech.isNotBlank()) Text(c.partOfSpeech, style = MaterialTheme.typography.labelMedium, color = p.ink3)
                        if (flipped) {
                            Spacer(Modifier.height(8.dp))
                            Text(c.zh, style = MaterialTheme.typography.titleMedium, color = p.ink)
                            if (c.enDef.isNotBlank()) Text(c.enDef, style = MaterialTheme.typography.bodySmall, color = p.ink2)
                            c.examples.take(2).forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 4.dp)) }
                            if (c.imagery.isNotBlank()) Text("畫面：${c.imagery}", style = MaterialTheme.typography.bodySmall, color = p.ink3, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (!flipped) NookButton("翻面", { flipped = true }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "refresh")
                    else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NookButton("記得", { val id = c.id; vm.exec { reviewVocab(id, true) }; flipped = false }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check")
                        NookButton("再看一次", { val id = c.id; vm.exec { reviewVocab(id, false) }; flipped = false }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh")
                    }
                    Hint("第 ${c.box} 盒", Modifier.padding(top = 6.dp))
                }
            }
        }
        item { AddHeader("全部單字 ${cards.size}", { creating = true }) }
        if (cards.isEmpty()) item { EmptyState("還沒有單字卡。遠征和扭蛋也會帶回來。", icon = "book") }
        cards.sortedByDescending { it.createdAt }.forEach { v -> item(key = v.id) { ListRow(v.word, subtitle = "${v.zh}・第 ${v.box} 盒", icon = "feather", iconTint = p.ice, onClick = { editing = v }) } }
    }

    if (creating || editing != null) {
        val base = editing ?: VocabCardEntity(id = TimeUtil.newId("vc"), word = "", createdAt = TimeUtil.nowIso())
        CrudSheet(
            title = if (editing == null) "新增單字卡" else "編輯單字卡",
            fields = listOf(
                FieldSpec.Text("word", "單字", required = true), FieldSpec.Text("partOfSpeech", "詞性"), FieldSpec.Text("zh", "中文"),
                FieldSpec.Text("enDef", "英文解釋", multiline = true), FieldSpec.Lines("examples", "例句"), FieldSpec.Lines("synonyms", "同義詞"),
                FieldSpec.Lines("antonyms", "反義詞"), FieldSpec.Text("imagery", "聯想畫面"),
            ),
            initial = mapOf("word" to base.word, "partOfSpeech" to base.partOfSpeech, "zh" to base.zh, "enDef" to base.enDef, "examples" to base.examples, "synonyms" to base.synonyms, "antonyms" to base.antonyms, "imagery" to base.imagery),
            onDismiss = { creating = false; editing = null }, icon = "feather", isNew = editing == null,
            onSave = { v -> vm.save(base.copy(word = v.str("word").trim(), partOfSpeech = v.str("partOfSpeech"), zh = v.str("zh"), enDef = v.str("enDef"), examples = v.list("examples"), synonyms = v.list("synonyms"), antonyms = v.list("antonyms"), imagery = v.str("imagery")), v.str("word").trim()); null },
            onDelete = editing?.let { e -> { vm.delete(e) } },
        )
    }
}

// ───────────────────────────── 書架 ─────────────────────────────

private val BOOK_STATUS = listOf(Option("want", "想讀"), Option("reading", "在讀"), Option("done", "讀完"), Option("paused", "先放著"))

@Composable
fun BooksScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val books = vm.rows("books") { it.bookDao().observeAll() }
    var editing by remember { mutableStateOf<BookEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    ScreenList {
        item { AddHeader("書架 ${books.size}", { creating = true }) }
        if (books.isEmpty()) item { EmptyState("書架還空著。", icon = "book") }
        BOOK_STATUS.forEach { st ->
            val list = books.filter { it.status == st.value }
            if (list.isNotEmpty()) {
                item { SectionHeader("${st.label} ${list.size}") }
                list.forEach { b ->
                    item(key = b.id) {
                        LifaCard(onClick = { editing = b }) {
                            Text(b.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                            if (b.author.isNotBlank()) Hint(b.author)
                            if (b.status == "reading") { Spacer(Modifier.height(6.dp)); LifaProgressBar(b.progress / 100f, height = 8.dp); Hint("${b.progress}%") }
                            if (b.note.isNotBlank()) Text(b.note, style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
        }
    }
    if (creating || editing != null) {
        val base = editing ?: BookEntity(id = TimeUtil.newId("bk"), title = "")
        CrudSheet(
            title = if (editing == null) "放一本書上架" else "編輯書",
            fields = listOf(FieldSpec.Text("title", "書名", required = true), FieldSpec.Text("author", "作者"), FieldSpec.Pick("status", "狀態", BOOK_STATUS), FieldSpec.Number("progress", "進度（%）", max = 100.0), FieldSpec.Text("note", "心得", multiline = true)),
            initial = mapOf("title" to base.title, "author" to base.author, "status" to base.status, "progress" to base.progress, "note" to base.note),
            onDismiss = { creating = false; editing = null }, icon = "book", isNew = editing == null,
            onSave = { v -> vm.save(base.copy(title = v.str("title").trim(), author = v.str("author"), status = v.str("status").ifBlank { "want" }, progress = v.int("progress").coerceIn(0, 100), note = v.str("note")), v.str("title").trim()); null },
            onDelete = editing?.let { e -> { vm.delete(e) } },
        )
    }
}
