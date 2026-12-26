// File: app/src/main/java/app/everley/lifaos/ui/screens/shop/CraftScreen.kt
package app.everley.lifaos.ui.screens.shop

import androidx.compose.ui.unit.sp
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.components.dashedBorder
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.SegTabs
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.BagEntity
import app.everley.lifaos.data.local.entity.CraftRecipeEntity
import app.everley.lifaos.data.local.entity.FragmentEntity
import app.everley.lifaos.data.local.entity.ItemDefEntity
import app.everley.lifaos.data.local.entity.RecipeInput
import app.everley.lifaos.data.local.entity.RecipeOut
import app.everley.lifaos.data.repository.LifaTags
import app.everley.lifaos.data.repository.Links
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.num
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rememberNow
import app.everley.lifaos.ui.theme.LifaShape
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlin.math.roundToInt

/** 碎片小格：圖示＋數量，點一下可以編輯。 */
/** 素材背包的一格：圓形素材、數量、名字。 */
@Composable
private fun FragmentTile(f: FragmentEntity, modifier: Modifier, onClick: () -> Unit) {
    val p = LifaTheme.colors
    val c = hexColor(f.colorHex)
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(if (f.count > 0) p.mix(c, 0.18f) else p.paper).clickable(role = Role.Button, onClick = onClick).padding(vertical = 10.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(if (f.count > 0) c else p.line2), contentAlignment = Alignment.Center) { LifaIcon(f.icon, null, size = 22.dp, tint = androidx.compose.ui.graphics.Color.White) }
        Text("${f.count}", style = MaterialTheme.typography.titleMedium.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka), color = p.ink)
        Text(f.name, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp), color = p.ink2, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/**
 * 鍊金工坊（網頁版）：上面是素材背包，下面分「配方」和「合成紀錄」。
 * 配方卡直接排出「素材＋素材 → 成品」，夠了就亮起來。有些配方要先把相關技能練到某個等級。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CraftScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val recipes by vm.recipes.collectAsStateWithLifecycle()
    val fragments by vm.fragments.collectAsStateWithLifecycle()
    val items by vm.itemDefs.collectAsStateWithLifecycle()
    val skills by vm.skills.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<CraftRecipeEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var editFrag by remember { mutableStateOf<FragmentEntity?>(null) }
    var newFrag by remember { mutableStateOf(false) }
    var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("recipes") }
    var only by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("all") }
    val fragById = remember(fragments) { fragments.associateBy { it.id } }
    fun enough(rc: CraftRecipeEntity) = rc.inputs.all { (fragById[it.fragmentId]?.count ?: 0) >= it.qty }
    fun ok(rc: CraftRecipeEntity) = enough(rc) && Links.skillGateOk(rc.needSkill, skills)
    val ready = recipes.count { ok(it) }

    ScreenList {
        item {
            LifaCard {
                Text("素材背包", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Hint("小任務、Boss、遠征、花園、扭蛋重複物都會掉落。點一格可以編輯。", Modifier.padding(bottom = 10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    (fragments.map { it as FragmentEntity? } + null).chunked(4).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { f ->
                                if (f != null) FragmentTile(f, Modifier.weight(1f)) { editFrag = f }
                                else Column(Modifier.weight(1f).dashedBorder(p.line2, 18.dp).clip(RoundedCornerShape(18.dp)).clickable { newFrag = true }.padding(vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    LifaIcon("plus", "新增素材", size = 22.dp, tint = p.ink3); Hint("新素材")
                                }
                            }
                            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        item { SegTabs(listOf(ChipOption("recipes", "配方", "hammer", ready), ChipOption("log", "合成紀錄", "clock")), tab, { tab = it }) }
        if (tab == "recipes") {
            item { ChoiceChipRow(listOf(ChipOption("all", "全部", count = recipes.size), ChipOption("ready", "現在能合", "check", ready), ChipOption("real", "兌換券", "gift"), ChipOption("item", "道具", "chest"), ChipOption("coin", "貨幣與素材", "bells")), only, { only = it }) }
            val shown = recipes.filter {
                when (only) { "ready" -> ok(it); "real" -> it.outType == RecipeOut.REAL; "item" -> it.outType == RecipeOut.ITEM; "coin" -> it.outType != RecipeOut.REAL && it.outType != RecipeOut.ITEM; else -> true }
            }.sortedByDescending { if (ok(it)) 2 else if (enough(it)) 1 else 0 }
            if (shown.isEmpty()) item { EmptyState(if (only == "ready") "素材再收集一下，很快就能合了。" else "還沒有配方。", icon = "hammer") }
            shown.forEach { rc ->
                item(key = rc.id) {
                    val gateOk = Links.skillGateOk(rc.needSkill, skills)
                    val can = enough(rc) && gateOk
                    LifaCard(accent = if (can) p.star else null) {
                        Row(verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f)) {
                                Text(rc.name, style = MaterialTheme.typography.titleMedium, color = p.ink)
                                if (rc.desc.isNotBlank()) Hint(rc.desc)
                            }
                            IconCircleButton("edit", "編輯 ${rc.name}", { editing = rc }, size = 38.dp, background = androidx.compose.ui.graphics.Color.Transparent, tint = p.ink3)
                        }
                        FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                            rc.inputs.forEachIndexed { i, inp ->
                                val f = fragById[inp.fragmentId]
                                val have = f?.count ?: 0
                                val fc = f?.colorHex?.let { hexColor(it) } ?: p.ink3
                                if (i > 0) Text("＋", style = MaterialTheme.typography.titleMedium, color = p.ink3)
                                Row(Modifier.clip(RoundedCornerShape(50)).background(if (have >= inp.qty) p.mix(fc, 0.32f) else p.paper).padding(start = 5.dp, end = 10.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(28.dp).clip(androidx.compose.foundation.shape.CircleShape).background(fc), contentAlignment = Alignment.Center) { LifaIcon(f?.icon ?: "gem", null, size = 16.dp, tint = androidx.compose.ui.graphics.Color.White) }
                                    Spacer(Modifier.width(6.dp))
                                    Column {
                                        Text("$have/${inp.qty}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka), color = if (have >= inp.qty) p.ink else p.ink3)
                                        Text(f?.name ?: "？", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 11.sp), color = p.ink2)
                                    }
                                }
                            }
                            LifaIcon("chev", "合成出", size = 18.dp, tint = p.ink3)
                            TagChip(outText(rc, fragById, items), icon = outIcon(rc, items), accent = p.star)
                        }
                        NookButton(
                            if (!gateOk) "${Links.skillGateText(rc.needSkill, skills)} 解鎖" else if (can) "合成" else "素材還不夠", { vm.craft(rc.id) }, Modifier.fillMaxWidth().padding(top = 12.dp),
                            kind = if (can) ButtonKind.PRIMARY else ButtonKind.SOFT, icon = if (gateOk) "hammer" else "lock", enabled = can, cue = app.everley.lifaos.audio.Cue.BREW,
                        )
                    }
                }
            }
            item { app.everley.lifaos.ui.components.AddTile("新增配方", { creating = true }) }
        } else {
            val made = recipes.filter { it.crafted > 0 }.sortedByDescending { it.updatedAt }
            if (made.isEmpty()) item { EmptyState("還沒合成過任何東西。", icon = "hammer") }
            else item { Hint("一共合成了 ${made.sumOf { it.crafted }} 次，解開 ${made.size}/${recipes.size} 種配方。") }
            made.forEach { rc -> item(key = "log_" + rc.id) { app.everley.lifaos.ui.components.ListRow(rc.name, subtitle = "共合成 ${rc.crafted} 次・${outText(rc, fragById, items)}", icon = outIcon(rc, items), iconTint = p.wood) } }
        }
    }

    if (creating || editing != null) RecipeEditor(vm, editing, fragments, items, skills.map { Option(it.id, it.name) }) { creating = false; editing = null }
    if (newFrag || editFrag != null) FragmentEditor(vm, editFrag) { newFrag = false; editFrag = null }
}

private fun outText(rc: CraftRecipeEntity, fr: Map<String, FragmentEntity>, items: List<ItemDefEntity>): String = when (rc.outType) {
    RecipeOut.ITEM -> "${items.firstOrNull { it.id == rc.outItemId }?.name ?: rc.outTitle.ifBlank { "道具" }} ×${rc.outAmount}"
    RecipeOut.TICKETS -> "扭蛋券 ×${rc.outAmount}"
    RecipeOut.BELLS -> "${rc.outAmount} 鈴錢"
    RecipeOut.SEALS -> "星輝印章 ×${rc.outAmount}"
    RecipeOut.FRAGMENT -> "${fr[rc.outFragmentId]?.name ?: "碎片"} ×${rc.outAmount}"
    else -> rc.outTitle.ifBlank { rc.name }
}

private fun outIcon(rc: CraftRecipeEntity, items: List<ItemDefEntity>): String = when (rc.outType) {
    RecipeOut.ITEM -> items.firstOrNull { it.id == rc.outItemId }?.icon ?: "chest"; RecipeOut.TICKETS -> "ticket"; RecipeOut.BELLS -> "bells"; RecipeOut.SEALS -> "star"; RecipeOut.FRAGMENT -> "gem"; else -> "gift"
}

@Composable
private fun RecipeEditor(vm: LifaViewModel, rc: CraftRecipeEntity?, fragments: List<FragmentEntity>, items: List<ItemDefEntity>, skillOpts: List<Option>, onClose: () -> Unit) {
    val base = rc ?: CraftRecipeEntity(id = TimeUtil.newId("cr"), name = "")
    val byName = fragments.associateBy { it.name }
    val byId = fragments.associateBy { it.id }
    val needId = base.needSkill.substringBefore(':')
    val needLv = base.needSkill.substringAfter(':', "").toIntOrNull() ?: 0
    CrudSheet(
        title = if (rc == null) "新增配方" else "編輯配方",
        fields = listOf(
            FieldSpec.Text("name", "配方名稱", required = true),
            FieldSpec.Text("desc", "說明", multiline = true),
            FieldSpec.Lines("inputs", "需要的碎片", hint = "一行一種，寫「碎片名稱*數量」，例如：星塵*3"),
            FieldSpec.Pick("outType", "合成出什麼", listOf(Option(RecipeOut.REAL, "兌換券"), Option(RecipeOut.ITEM, "道具"), Option(RecipeOut.TICKETS, "扭蛋券"), Option(RecipeOut.BELLS, "鈴錢"), Option(RecipeOut.SEALS, "星輝印章"), Option(RecipeOut.FRAGMENT, "其他碎片"))),
            FieldSpec.Text("outTitle", "兌換券內容（選兌換券時）"),
            FieldSpec.Pick("outItemId", "道具（選道具時）", Opts.items(items)),
            FieldSpec.Pick("outFragmentId", "碎片（選其他碎片時）", Opts.fragments(fragments)),
            FieldSpec.Number("outAmount", "數量", min = 1.0, max = 9999.0),
            FieldSpec.Number("requiresDepositTwd", "需先存到多少（台幣）", max = 1_000_000.0),
            FieldSpec.Pick("needSkillId", "需要的技能", listOf(Option("", "（不需要）")) + skillOpts),
            FieldSpec.Number("needSkillLv", "技能等級", max = 50.0),
            FieldSpec.Pick("skillId", "合成時給哪個技能經驗", listOf(Option("", "（不給）")) + skillOpts),
        ),
        initial = mapOf(
            "name" to base.name, "desc" to base.desc, "inputs" to base.inputs.map { "${byId[it.fragmentId]?.name ?: it.fragmentId}*${it.qty}" },
            "outType" to base.outType, "outTitle" to base.outTitle, "outItemId" to base.outItemId, "outFragmentId" to base.outFragmentId,
            "outAmount" to base.outAmount, "requiresDepositTwd" to base.requiresDepositTwd, "needSkillId" to needId, "needSkillLv" to needLv, "skillId" to base.skillId,
        ),
        onDismiss = onClose, icon = "hammer", isNew = rc == null,
        onSave = { v ->
            val inputs = mutableListOf<RecipeInput>()
            for (line in v.list("inputs")) {
                val name = line.substringBefore('*').substringBefore('×').trim()
                val qty = line.substringAfter('*', line.substringAfter('×', "1")).trim().toIntOrNull() ?: 1
                val f = byName[name] ?: byId[name] ?: return@CrudSheet "找不到碎片「$name」，先在上面新增它"
                inputs += RecipeInput(f.id, qty.coerceAtLeast(1))
            }
            if (inputs.isEmpty()) return@CrudSheet "至少需要一種碎片"
            val outType = v.str("outType").ifBlank { RecipeOut.REAL }
            if (outType == RecipeOut.REAL && v.str("outTitle").isBlank()) return@CrudSheet "寫一下兌換券的內容"
            if (outType == RecipeOut.ITEM && v.str("outItemId").isBlank()) return@CrudSheet "選一個要合成的道具"
            val need = v.str("needSkillId").let { if (it.isBlank()) "" else "$it:${v.int("needSkillLv").coerceAtLeast(1)}" }
            vm.save(
                base.copy(
                    name = v.str("name").trim(), desc = v.str("desc"), inputs = inputs, outType = outType, outTitle = v.str("outTitle"),
                    outItemId = v.str("outItemId"), outFragmentId = v.str("outFragmentId"), outAmount = v.int("outAmount").coerceAtLeast(1),
                    requiresDepositTwd = v.int("requiresDepositTwd"), needSkill = need, skillId = v.str("skillId"),
                ),
                v.str("name").trim(),
            )
            null
        },
        onDelete = rc?.let { { vm.delete(it) } },
    )
}

@Composable
private fun FragmentEditor(vm: LifaViewModel, f: FragmentEntity?, onClose: () -> Unit) {
    val base = f ?: FragmentEntity(id = TimeUtil.newId("fr"), name = "")
    CrudSheet(
        title = if (f == null) "新增碎片" else "編輯碎片",
        fields = listOf(
            FieldSpec.Text("name", "名稱", required = true),
            FieldSpec.Pick("icon", "圖示", Opts.icons),
            FieldSpec.ColorPick("colorHex", "顏色"),
            FieldSpec.Text("desc", "說明"),
            FieldSpec.Number("count", "目前數量", max = 99_999.0),
        ),
        initial = mapOf("name" to base.name, "icon" to base.icon, "colorHex" to base.colorHex, "desc" to base.desc, "count" to base.count),
        onDismiss = onClose, icon = "gem", isNew = f == null,
        onSave = { v -> vm.save(base.copy(name = v.str("name").trim(), icon = v.str("icon").ifBlank { "gem" }, colorHex = v.str("colorHex").ifBlank { base.colorHex }, desc = v.str("desc"), count = v.int("count")), v.str("name").trim()); null },
        onDelete = f?.let { { vm.delete(it) } },
    )
}

private val ITEM_FX = listOf(
    Option("bells", "直接給鈴錢"), Option("focusDmg", "專注傷害 +%"), Option("bossWeak", "弱點傷害 +%"), Option("drop", "掉落機率 +%"),
    Option("skillUp", "技能經驗 ×2（次數）"), Option("expSpeed", "遠征加速 %"), Option("expLoot", "遠征多帶回"), Option("fateDouble", "奇遇鈴錢翻倍"),
    Option("chest4", "寶箱多一個選項"), Option("resonance", "自選今日共鳴"), Option("rested", "休息存摺 +"), Option("affinity", "NPC 好感 +"),
)

private fun fxLabel(fx: String): String = ITEM_FX.firstOrNull { it.value == fx }?.label ?: fx

/** 道具袋：合成、扭蛋、遠征拿到的道具；使用後的效果會列在下面。 */
@Composable
fun BagScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val defs by vm.itemDefs.collectAsStateWithLifecycle()
    val bag by vm.bag.collectAsStateWithLifecycle()
    val buffs by vm.buffs.collectAsStateWithLifecycle()
    var tagFor by remember { mutableStateOf<ItemDefEntity?>(null) }
    var editing by remember { mutableStateOf<ItemDefEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var showAll by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.needTag.collect { tagFor = it } }
    val counts = bag.associate { it.itemId to it.count }
    val owned = defs.filter { (counts[it.id] ?: 0) > 0 }
    val now = rememberNow(true, 60_000)
    val active = buffs.filter { b -> (b.until.isBlank() || (TimeUtil.parse(b.until)?.toEpochMilli() ?: 0) > now) && b.uses != 0 }

    ScreenList {
        item { SectionHeader("身上的道具 ${owned.sumOf { counts[it.id] ?: 0 }}") { NookButton(if (showAll) "只看擁有的" else "道具圖鑑", { showAll = !showAll }, kind = ButtonKind.GHOST, icon = "book") } }
        val list = if (showAll) defs else owned
        if (list.isEmpty()) item { EmptyState("道具袋是空的。去工坊合成，或在扭蛋、遠征裡碰碰運氣。", icon = "gift", action = { NookButton("去工坊", { scope.open("craft") }, icon = "hammer") }) }
        list.forEach { d ->
            item(key = d.id) {
                val n = counts[d.id] ?: 0
                val c = hexColor(d.colorHex)
                LifaCard(accent = if (n > 0) c else null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(p.tint(c, 0.45f)), contentAlignment = Alignment.Center) { LifaIcon(d.icon, null, size = 24.dp, tint = p.inkOf(c)) }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${d.name}　×$n", style = MaterialTheme.typography.titleMedium, color = if (n > 0) p.ink else p.ink3)
                            if (d.desc.isNotBlank()) Text(d.desc, style = MaterialTheme.typography.bodySmall, color = p.ink2)
                        }
                        IconCircleButton("edit", "編輯 ${d.name}", { editing = d }, size = 40.dp, background = p.surface2)
                    }
                    if (n > 0) {
                        Spacer(Modifier.height(8.dp))
                        NookButton("使用", { vm.useItem(d.id) }, kind = ButtonKind.WOOD, icon = "sparkle")
                    }
                }
            }
        }
        item { NookButton("新增道具", { creating = true }, kind = ButtonKind.GHOST, icon = "plus") }
        item { SectionHeader("生效中的效果 ${active.size}") }
        if (active.isEmpty()) item { Text("目前沒有生效中的效果。", style = MaterialTheme.typography.bodySmall, color = p.ink3) }
        active.forEach { b ->
            item(key = "buff_" + b.id) {
                val d = defs.firstOrNull { it.id == b.itemId }
                val left = TimeUtil.parse(b.until)?.toEpochMilli()?.let { ((it - now) / 60_000).coerceAtLeast(0) }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.surface).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon(d?.icon ?: "sparkle", null, size = 20.dp, tint = p.ink2)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(d?.name ?: fxLabel(b.fx), style = MaterialTheme.typography.bodyMedium, color = p.ink)
                        Text(
                            fxLabel(b.fx) + (if (b.v != 0.0) " ${b.v.roundToInt()}" else "") +
                                (if (left != null) "・還有 ${if (left >= 60) "${left / 60} 小時" else "$left 分鐘"}" else "") +
                                (if (b.uses > 0) "・剩 ${b.uses} 次" else ""),
                            style = MaterialTheme.typography.bodySmall, color = p.ink2,
                        )
                    }
                }
            }
        }
    }

    tagFor?.let { d -> TagPickDialog(d, onPick = { t -> vm.useItem(d.id, t); tagFor = null }, onDismiss = { tagFor = null }) }
    if (creating || editing != null) ItemEditor(vm, editing, counts[editing?.id] ?: 0) { creating = false; editing = null }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagPickDialog(d: ItemDefEntity, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val p = LifaTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.widthIn(max = 440.dp).fillMaxWidth().clip(LifaShape.card).background(p.paper).padding(18.dp)) {
            Text("「${d.name}」：今天想和什麼共鳴？", style = MaterialTheme.typography.titleMedium, color = p.ink)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LifaTags.all.forEach { t -> PillToggle(t.name, false, { onPick(t.id) }, icon = t.icon, accent = hexColor(t.colorHex)) }
            }
            Spacer(Modifier.height(12.dp))
            NookButton("先不用", onDismiss, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT)
        }
    }
}

@Composable
private fun ItemEditor(vm: LifaViewModel, d: ItemDefEntity?, count: Int, onClose: () -> Unit) {
    val base = d ?: ItemDefEntity(id = TimeUtil.newId("it"), name = "")
    CrudSheet(
        title = if (d == null) "新增道具" else "編輯道具",
        fields = listOf(
            FieldSpec.Text("name", "名稱", required = true),
            FieldSpec.Text("desc", "說明", multiline = true),
            FieldSpec.Pick("icon", "圖示", Opts.icons),
            FieldSpec.ColorPick("colorHex", "顏色"),
            FieldSpec.Pick("fx", "效果", ITEM_FX),
            FieldSpec.Number("v", "數值", max = 100_000.0),
            FieldSpec.Number("hours", "持續幾小時（0＝用次數計）", max = 720.0),
            FieldSpec.Number("uses", "可用幾次（-1＝立即生效）", min = -1.0, max = 99.0),
            FieldSpec.Number("count", "道具袋裡有幾個", max = 999.0),
        ),
        initial = mapOf("name" to base.name, "desc" to base.desc, "icon" to base.icon, "colorHex" to base.colorHex, "fx" to base.fx, "v" to base.v, "hours" to base.hours, "uses" to base.uses, "count" to count),
        onDismiss = onClose, icon = "gift", isNew = d == null,
        onSave = { v ->
            val item = base.copy(name = v.str("name").trim(), desc = v.str("desc"), icon = v.str("icon").ifBlank { "gift" }, colorHex = v.str("colorHex").ifBlank { base.colorHex }, fx = v.str("fx").ifBlank { "bells" }, v = v.num("v"), hours = v.int("hours"), uses = v.int("uses"))
            vm.save(item, item.name)
            vm.save(BagEntity(item.id, v.int("count").coerceAtLeast(0)))
            null
        },
        onDelete = d?.let { { vm.delete(it) } },
    )
}
