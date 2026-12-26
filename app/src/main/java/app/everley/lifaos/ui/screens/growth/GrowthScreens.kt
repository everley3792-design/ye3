// File: app/src/main/java/app/everley/lifaos/ui/screens/growth/GrowthScreens.kt
package app.everley.lifaos.ui.screens.growth

import app.everley.lifaos.ui.components.bool
import androidx.compose.foundation.border
import app.everley.lifaos.data.repository.resonanceToday
import app.everley.lifaos.data.repository.collectionOverview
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
import app.everley.lifaos.data.repository.SRS_MAX
import app.everley.lifaos.data.repository.reviewWord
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
import app.everley.lifaos.ui.theme.calmer
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

// ───────────────────────────── 圖鑑 ─────────────────────────────

/** 遊戲收藏：扭蛋獎品、道具、碎片的收集進度。還沒遇到的只顯示問號。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DexCollection(scope: AppScope, tabs: @Composable () -> Unit) {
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
    val overview by androidx.compose.runtime.produceState(emptyList<Triple<String, Int, Int>>(), pulls.size, fragments, bag) { value = vm.repo.collectionOverview() }

    ScreenList {
        item { tabs() }
        if (overview.isNotEmpty()) item(key = "overview") {
            LifaCard(accent = p.star) {
                Text("收藏總覽", style = MaterialTheme.typography.titleLarge, color = p.ink)
                Hint("每一格都只會增加，不會減少。慢慢收就好。", Modifier.padding(bottom = 8.dp))
                overview.chunked(2).forEach { row ->
                    Row(Modifier.padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        row.forEach { (name, n, total) ->
                            Column(Modifier.weight(1f)) {
                                Row { Text(name, style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.weight(1f)); Text("$n/$total", style = MaterialTheme.typography.labelMedium, color = p.ink2) }
                                LifaProgressBar(if (total == 0) 0f else n.toFloat() / total, Modifier.padding(top = 4.dp), color = if (n >= total && total > 0) p.leaf else p.orange, height = 7.dp)
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        item { ChoiceChipRow(listOf(ChipOption("gacha", "扭蛋獎品", "gacha"), ChipOption("items", "道具", "gift"), ChipOption("frag", "碎片", "gem")), tab, { tab = it }) }
        when (tab) {
            "gacha" -> machines.forEach { m ->
                val pool = prizes.filter { it.machineId == m.id }
                val n = pool.count { it.id in got }
                item(key = "dex_" + m.id) {
                    LifaCard(accent = hexColor(m.colorHex).calmer()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(m.name, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                            Text("$n/${pool.size}", style = MaterialTheme.typography.labelLarge, color = p.ink2)
                        }
                        LifaProgressBar(if (pool.isEmpty()) 0f else n.toFloat() / pool.size, color = hexColor(m.colorHex).calmer(), height = 8.dp, modifier = Modifier.padding(vertical = 6.dp))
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
                        ListRow(if (has) d.name else "？？？", subtitle = if (has) d.desc else "還沒遇到。合成、扭蛋或遠征可能會拿到。", icon = if (has) d.icon else "eye", iconTint = hexColor(d.colorHex).calmer())
                    }
                }
            }
            else -> fragments.forEach { f ->
                item(key = f.id) { ListRow(f.name, subtitle = f.desc.ifBlank { "目前 ${f.count} 個" }, icon = f.icon, iconTint = hexColor(f.colorHex).calmer(), trailing = { Text("×${f.count}", style = MaterialTheme.typography.labelLarge, color = p.ink) }) }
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
    val player by vm.player.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    var editMs by remember { mutableStateOf<app.everley.lifaos.data.local.entity.StampMilestoneEntity?>(null) }
    var newMs by remember { mutableStateOf(false) }
    val days = remember(stamps) { stamps.map { it.id }.toSet() }
    val next = milestones.filter { stamps.size < it.atDays }.minByOrNull { it.atDays }
    val today = remember { TimeUtil.today() }

    ScreenList {
        item {
            LifaCard(accent = p.star) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${stamps.size}", style = MaterialTheme.typography.displayMedium.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka), color = p.inkOf(p.wood))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("累計登入天數", style = MaterialTheme.typography.titleMedium, color = p.ink)
                        Hint("只增不減。中斷幾天不會歸零，下次回來照樣蓋上今天的章。")
                    }
                    LifaIcon("stamp", null, size = 34.dp, tint = p.inkOf(p.wood))
                }
            }
        }
        if (player.comebackRemaining > 0) item {
            LifaCard(accent = p.sakura) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon("cup", null, size = 28.dp, tint = p.inkOf(p.sakura))
                    Spacer(Modifier.width(10.dp))
                    Column { Text("休養歸來 Buff", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("接下來 ${player.comebackRemaining} 個任務的鈴錢與扭蛋券 ×${rules.comebackMult}。") }
                }
            }
        }
        item {
            LifaCard {
                // 最近 8 週的小章格
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (7 downTo 0).forEach { wk ->
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            (0..6).forEach { d ->
                                val day = today.minusDays((wk * 7 + 6 - d).toLong())
                                val on = day.toString() in days
                                Box(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(6.dp)).background(if (on) p.wood else p.paper).then(if (day == today) Modifier.border(2.dp, p.coral, RoundedCornerShape(6.dp)) else Modifier))
                            }
                        }
                    }
                }
                Row(Modifier.padding(top = 8.dp)) { Hint("最近 8 週", Modifier.weight(1f)); Hint(next?.let { "下一個里程碑：第 ${it.atDays} 天（還差 ${it.atDays - stamps.size} 天）" } ?: "所有里程碑都達成了") }
            }
        }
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
        item { SectionHeader("里程碑獎勵") { NookButton("新增", { newMs = true }, kind = ButtonKind.SOFT, icon = "plus", small = true) } }
        milestones.sortedBy { it.atDays }.forEach { m ->
            item(key = m.id) {
                val reach = stamps.size >= m.atDays
                ListRow(
                    "累計 ${m.atDays} 天", subtitle = rewardText(RewardSpec(type = m.rewardType, amount = m.amount, text = m.text), fragments),
                    icon = rewardIcon(m.rewardType), iconTint = if (reach) p.star else p.line, onClick = { editMs = m },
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
        item { Hint("想知道回歸 Buff 怎麼觸發？離開超過 ${rules.comebackDays} 天再打開，就會有一杯溫柔茶飲等你。") }
    }
    if (newMs || editMs != null) {
        val base = editMs ?: app.everley.lifaos.data.local.entity.StampMilestoneEntity(id = TimeUtil.newId("lm"), atDays = 50, amount = 300)
        CrudSheet(
            title = if (editMs == null) "新增里程碑" else "編輯里程碑",
            fields = listOf(
                FieldSpec.Number("atDays", "累計登入天數", min = 1.0, max = 10_000.0),
                FieldSpec.Pick("rewardType", "獎勵類型", Opts.rewardTypes.filter { it.value in setOf("bells", "tickets", "seals", "real") }),
                FieldSpec.Number("amount", "數量", max = 99_999.0), FieldSpec.Text("text", "現實獎勵內容（類型為現實時）"),
            ),
            initial = mapOf("atDays" to base.atDays, "rewardType" to base.rewardType, "amount" to base.amount, "text" to base.text),
            onDismiss = { newMs = false; editMs = null }, icon = "stamp", isNew = editMs == null,
            onSave = { v -> vm.save(base.copy(atDays = v.int("atDays").coerceAtLeast(1), rewardType = v.str("rewardType").ifBlank { "bells" }, amount = v.int("amount"), text = v.str("text")), "里程碑"); null },
            onDelete = editMs?.let { e -> { vm.delete(e) } },
        )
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
    val face by vm.face.collectAsStateWithLifecycle()
    val title by vm.titleText.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<TitlePartEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var newKind by remember { mutableStateOf("prefix") }

    ScreenList {
        item {
            LifaCard(accent = p.star) {
                Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    LifaIcon("crown", null, size = 28.dp, tint = p.inkOf(p.star))
                    Text(title.ifBlank { face.nickname }, style = MaterialTheme.typography.headlineMedium, color = p.ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        val job = parts.firstOrNull { it.id == player.subJobId }
                        if (job != null) { LifaIcon(job.icon, null, size = 16.dp, tint = p.ink2); Spacer(Modifier.width(4.dp)); Text("${job.text}　·　", style = MaterialTheme.typography.labelLarge, color = p.ink2) }
                        Text(face.nickname, style = MaterialTheme.typography.labelLarge, color = p.ink2)
                    }
                }
            }
        }
        item { WeatherCard(vm) }
        listOf("prefix" to "前綴", "suffix" to "後綴", "subjob" to "副職業").forEach { (kind, label) ->
            val list = parts.filter { it.kind == kind }
            val selected = when (kind) { "prefix" -> player.titlePrefixId; "suffix" -> player.titleSuffixId; else -> player.subJobId }
            item { AddHeader("$label ${list.count { !it.locked }}/${list.size}", { newKind = kind; creating = true }) }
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
        val base = editing ?: TitlePartEntity(id = TimeUtil.newId("tp"), kind = newKind, text = "")
        CrudSheet(
            title = if (editing == null) "新增稱號詞彙" else "編輯稱號詞彙",
            fields = listOf(FieldSpec.Text("text", "詞彙", required = true), FieldSpec.Pick("kind", "放在哪裡", listOf(Option("prefix", "前綴"), Option("suffix", "後綴"), Option("subjob", "副職業"))), FieldSpec.Pick("icon", "圖示", Opts.icons), FieldSpec.Toggle("locked", "設為上鎖（需要解鎖）"), FieldSpec.Text("hint", "解鎖方式說明")),
            initial = mapOf("text" to base.text, "kind" to base.kind, "icon" to base.icon, "locked" to base.locked, "hint" to base.hint),
            onDismiss = { creating = false; editing = null }, icon = "crown", isNew = editing == null,
            onSave = { v -> vm.save(base.copy(text = v.str("text").trim(), kind = v.str("kind").ifBlank { "prefix" }, icon = v.str("icon").ifBlank { "star" }, locked = v.bool("locked"), hint = v.str("hint")), v.str("text").trim()); null },
            onDelete = editing?.let { e -> { vm.delete(e) } },
        )
    }
}

/** 天氣 Buff：依能量檔位、社交電量和目前狀態自動變化，沒有任何批評。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeatherCard(vm: app.everley.lifaos.ui.LifaViewModel) {
    val p = LifaTheme.colors
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val buffs by vm.buffs.collectAsStateWithLifecycle()
    val defs by vm.itemDefs.collectAsStateWithLifecycle()
    val (icon, label) = when (prefs.energy) {
        app.everley.lifaos.data.preferences.EnergyMode.LOW -> "rain" to "毛毛雨・適合窩著"
        app.everley.lifaos.data.preferences.EnergyMode.SURGE -> "rainbow" to "彩虹・靈感很多，先存起來"
        else -> if (player.socialBattery < 20) "cloud" to "薄雲・今天少說一點話也可以" else "sun" to "晴時多雲・照自己的節奏"
    }
    val tags = buildList {
        if (player.comebackRemaining > 0) add(Triple("cup", "歸來茶飲 ×${player.comebackRemaining}", p.sakura))
        if (player.restedExp > 0) add(Triple("bed", "休息存摺 ${player.restedExp}", p.star))
        if (player.socialBattery >= 70) add(Triple("chat", "社交電量充足", p.leaf))
        if (player.socialBattery < 20) add(Triple("shield", "獨處保護中", p.indigo))
        player.resonanceToday()?.let { add(Triple("sparkle", "共鳴：${app.everley.lifaos.data.repository.LifaTags.name(it)}", p.leaf)) }
        if (TimeUtil.isNewMoonWindow()) add(Triple("moon", "新月播種", p.indigo))
        if (TimeUtil.isFullMoonWindow()) add(Triple("moon", "滿月收成", p.star))
        buffs.filter { it.uses != 0 && (it.until.isBlank() || !TimeUtil.isPast(it.until)) }.forEach { b -> defs.firstOrNull { it.id == b.itemId }?.let { d -> add(Triple(d.icon, d.name, hexColor(d.colorHex).calmer())) } }
    }
    LifaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon(icon, null, size = 28.dp, tint = p.ink)
            Spacer(Modifier.width(10.dp))
            Column { Text(label, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("依你的能量檔位、社交電量與目前狀態自動變化，沒有任何批評。") }
        }
        if (tags.isEmpty()) Hint("目前沒有額外 Buff。", Modifier.padding(top = 8.dp))
        else FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { tags.forEach { (i, t, c) -> app.everley.lifaos.ui.components.TagChip(t, icon = i, accent = c) } }
    }
}

// ───────────────────────────── 單字卡 ─────────────────────────────

/** 語言鍊金：Leitner 五盒複習。忘記只退一盒，不會打回原點。 */
@Composable
fun VocabCards(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val cards = vm.rows("vocab") { it.vocabCardDao().observeAll() }
    val today = TimeUtil.todayKey()
    val all = cards.filter { it.nextReview.isBlank() || it.nextReview <= today }
    val metas = vm.rows("rec_meta") { it.recordDao().observeKind("meta") }
    val did = metas.firstOrNull { it.id == "srs" }?.takeIf { it.d("day") == today }?.num?.toInt() ?: 0
    var deck by rememberSaveable { mutableStateOf("") }
    var extra by rememberSaveable { mutableStateOf(0) }
    // 複習過的先來，新的排後面；一天最多五張，想多看才加
    val due = all.filter { deck.isBlank() || it.source == deck }.sortedWith(compareBy({ it.nextReview.isBlank() }, { it.nextReview }, { it.id })).take((SRS_MAX + extra - did).coerceAtLeast(0))
    var flipped by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<VocabCardEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    val c = due.firstOrNull()

    ScreenList {
        item { tabs() }
        if (cards.any { it.source == "game" }) item { ChoiceChipRow(listOf(ChipOption("", "全部"), ChipOption("game", "遊戲英文", "gamepad"), ChipOption("book", "書裡的", "book"), ChipOption("oc", "OC", "heart")).filter { o -> o.value.isBlank() || cards.any { it.source == o.value } }, deck, { deck = it }) }
        item {
            LifaCard(accent = p.ice) {
                Text(if (c == null) "今天的 $did 張看完了" else "今天還有 ${due.size} 張", style = MaterialTheme.typography.titleMedium, color = p.ink)
                if (c == null) {
                    Hint("一天最多 $SRS_MAX 張，其他的明天再來。")
                    if (all.isNotEmpty()) NookButton("今天想多看五張", { extra += 5 }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, small = true)
                } else {
                    Spacer(Modifier.height(8.dp))
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) { Text(c.word, style = MaterialTheme.typography.headlineMedium, color = p.ink, modifier = Modifier.weight(1f, fill = false)); Spacer(Modifier.width(10.dp)); SayButton(c.word, 38.dp) }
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
                        NookButton("記得", { val id = c.id; vm.exec { reviewWord(id, true) }; flipped = false }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check")
                        NookButton("再看一次", { val id = c.id; vm.exec { reviewWord(id, false) }; flipped = false }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh")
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
    var wordFor by remember { mutableStateOf<BookEntity?>(null) }
    wordFor?.let { b ->
        CrudSheet(
            "《${b.title}》的生字", listOf(FieldSpec.Text("word", "英文", required = true), FieldSpec.Text("zh", "中文"), FieldSpec.Text("line", "書裡的那一句", multiline = true)), mapOf("word" to "", "zh" to "", "line" to ""), onDismiss = { wordFor = null }, icon = "feather", isNew = true,
            onSave = { v -> vm.save(VocabCardEntity(id = TimeUtil.newId("vc"), word = v.str("word").trim(), zh = v.str("zh"), examples = listOf(v.str("line")).filter { it.isNotBlank() }, imagery = "《${b.title}》", source = "book", createdAt = TimeUtil.nowIso()), v.str("word").trim()); null },
        )
    }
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
                            if (b.status == "reading") {
                                Spacer(Modifier.height(6.dp)); LifaProgressBar(b.progress / 100f, height = 8.dp)
                                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Hint("${b.progress}%", Modifier.weight(1f))
                                    NookButton("+5%", { val n = (b.progress + 5).coerceAtMost(100); vm.save(b.copy(progress = n, status = if (n >= 100) "done" else b.status)) }, kind = ButtonKind.SOFT, small = true)
                                    NookButton("記一個生字", { wordFor = b }, kind = ButtonKind.LEAF, icon = "feather", small = true)
                                }
                            }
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
