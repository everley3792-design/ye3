// File: app/src/main/java/app/everley/lifaos/ui/screens/shop/CraftScreen.kt
package app.everley.lifaos.ui.screens.shop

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
@Composable
private fun FragmentChip(f: FragmentEntity, onClick: () -> Unit) {
    val p = LifaTheme.colors
    val c = hexColor(f.colorHex)
    Row(
        Modifier.clip(RoundedCornerShape(16.dp)).background(p.tint(c, 0.3f)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LifaIcon(f.icon, null, size = 18.dp, tint = p.inkOf(c))
        Spacer(Modifier.width(6.dp))
        Text("${f.name} ×${f.count}", style = MaterialTheme.typography.labelLarge, color = p.ink)
    }
}

/**
 * 鍊金工坊：任務、遠征、扭蛋重複掉的碎片在這裡合成兌換券、扭蛋券或道具。
 * 有些配方要先把相關技能練到某個等級。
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
    val fragById = fragments.associateBy { it.id }

    ScreenList {
        item { SectionHeader("我的碎片") { NookButton("新增碎片", { newFrag = true }, kind = ButtonKind.GHOST, icon = "plus") } }
        item {
            if (fragments.isEmpty()) EmptyState("還沒有碎片。蓋章、遠征和扭蛋重複都會掉。", icon = "gem")
            else FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fragments.forEach { f -> FragmentChip(f) { editFrag = f } }
            }
        }
        item { SectionHeader("配方 ${recipes.size}") { NookButton("新增配方", { creating = true }, kind = ButtonKind.GHOST, icon = "plus") } }
        val sorted = recipes.sortedByDescending { rc -> rc.inputs.all { (fragById[it.fragmentId]?.count ?: 0) >= it.qty } && Links.skillGateOk(rc.needSkill, skills) }
        sorted.forEach { rc ->
            item(key = rc.id) {
                val gateOk = Links.skillGateOk(rc.needSkill, skills)
                val enough = rc.inputs.all { (fragById[it.fragmentId]?.count ?: 0) >= it.qty }
                val outText = when (rc.outType) {
                    RecipeOut.ITEM -> "道具：${items.firstOrNull { it.id == rc.outItemId }?.name ?: rc.outTitle}"
                    RecipeOut.TICKETS -> "扭蛋券 ×${rc.outAmount}"
                    RecipeOut.BELLS -> "鈴錢 ×${rc.outAmount}"
                    RecipeOut.SEALS -> "星輝印章 ×${rc.outAmount}"
                    RecipeOut.FRAGMENT -> "${fragById[rc.outFragmentId]?.name ?: "碎片"} ×${rc.outAmount}"
                    else -> "兌換券：${rc.outTitle}"
                }
                LifaCard(accent = if (enough && gateOk) p.wood else null) {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text(rc.name, style = MaterialTheme.typography.titleMedium, color = p.ink)
                            if (rc.desc.isNotBlank()) Text(rc.desc, style = MaterialTheme.typography.bodySmall, color = p.ink2)
                        }
                        IconCircleButton("edit", "編輯 ${rc.name}", { editing = rc }, size = 40.dp, background = p.surface2)
                    }
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        rc.inputs.forEach { inp ->
                            val f = fragById[inp.fragmentId]
                            val have = f?.count ?: 0
                            Text("${f?.name ?: inp.fragmentId} $have/${inp.qty}", style = MaterialTheme.typography.labelLarge, color = if (have >= inp.qty) p.inkOf(p.leaf) else p.ink3)
                        }
                    }
                    Text("→ $outText", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 4.dp))
                    if (rc.crafted > 0) Text("合成過 ${rc.crafted} 次", style = MaterialTheme.typography.labelSmall, color = p.ink3)
                    if (!gateOk) Text("需要 ${Links.skillGateText(rc.needSkill, skills)}", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                    Spacer(Modifier.height(8.dp))
                    NookButton("合成", { vm.craft(rc.id) }, kind = ButtonKind.WOOD, icon = "hammer", enabled = enough && gateOk)
                }
            }
        }
    }

    if (creating || editing != null) RecipeEditor(vm, editing, fragments, items, skills.map { Option(it.id, it.name) }) { creating = false; editing = null }
    if (newFrag || editFrag != null) FragmentEditor(vm, editFrag) { newFrag = false; editFrag = null }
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
        if (list.isEmpty()) item { EmptyState("道具袋是空的。去工坊合成，或在扭蛋、遠征裡碰碰運氣。", icon = "gift") }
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
