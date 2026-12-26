// File: app/src/main/java/app/everley/lifaos/ui/screens/shop/ShopScreen.kt
package app.everley.lifaos.ui.screens.shop

import app.everley.lifaos.data.repository.addExpense
import app.everley.lifaos.data.repository.ledgerNow
import app.everley.lifaos.data.repository.slowBuyDone
import app.everley.lifaos.data.repository.transfer
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.screens.daily.recs
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.CoolingVaultEntity
import app.everley.lifaos.data.local.entity.RedemptionEntity
import app.everley.lifaos.data.local.entity.ShopItemEntity
import app.everley.lifaos.data.local.entity.VaultStatus
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.bool
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.CostRow
import app.everley.lifaos.ui.screens.common.MarketBudgetStrip
import app.everley.lifaos.ui.screens.common.MiniStat
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rememberNow
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

/** 市集頂部：本週額度＋手上的鈴錢、印章、帳本可用餘額。 */
@Composable
fun MarketHeader(vm: LifaViewModel) {
    val p = LifaTheme.colors
    val used by vm.rewardWeek.collectAsStateWithLifecycle()
    val budget by vm.budget.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val ledger by vm.ledger.collectAsStateWithLifecycle()
    Column {
        MarketBudgetStrip(used, budget)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            MiniStat("bells", "%,d".format(player.bells), p.star)
            MiniStat("ticket", "${player.tickets}", p.sakura)
            MiniStat("seal", "${player.starSeals}", p.indigo)
            MiniStat("wallet", GameMath.formatNt(ledger.available), p.wood)
        }
    }
}

private const val PINS = "#pin"

/** 一條就看完：有多少鈴錢、這週獎勵還能花多少、冷靜鎖開著沒。點一下才展開細節。 */
@Composable
private fun ShopBar(vm: LifaViewModel) {
    val p = LifaTheme.colors
    val used by vm.rewardWeek.collectAsStateWithLifecycle()
    val budget by vm.budget.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    var open by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(p.surface).padding(6.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).clickable(role = androidx.compose.ui.semantics.Role.Button) { app.everley.lifaos.audio.SoundFx.play(if (open) app.everley.lifaos.audio.Cue.FOLD_CLOSE else app.everley.lifaos.audio.Cue.FOLD_OPEN); open = !open }.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            LifaIcon("bells", null, size = 26.dp)
            Text("%,d".format(player.bells), style = MaterialTheme.typography.titleLarge, color = p.ink)
            LifaIcon("ticket", null, Modifier.padding(start = 6.dp), size = 22.dp)
            Text("${player.tickets}", style = MaterialTheme.typography.titleMedium, color = p.ink)
            Text(if (budget.limit < 0) "" else "這週還有 ${GameMath.formatNt((budget.limit - used).coerceAtLeast(0).toLong())}", style = MaterialTheme.typography.labelLarge, color = p.ink2, textAlign = androidx.compose.ui.text.style.TextAlign.End, maxLines = 1, modifier = Modifier.weight(1f))
            if (prefs.coolingLock) LifaIcon("lock", "冷靜鎖開著", size = 22.dp)
            LifaIcon("chev", if (open) "收起來" else "看細節", Modifier.graphicsLayer { rotationZ = if (open) -90f else 90f }, size = 18.dp, tint = p.ink3)
        }
        if (open) Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { MarketHeader(vm); CoolingLockCard(vm); BudgetCard(vm) }
    }
}

/** 買得起的一樣：圖、名字、價錢，按「兌換」才會買。 */
@Composable
private fun CanTile(x: ShopItemEntity, pinned: Boolean, cool: Boolean, onEdit: () -> Unit, onBuy: () -> Unit) {
    val p = LifaTheme.colors
    val (icon, c) = shopIcon(x, p)
    Column(Modifier.width(150.dp).clip(RoundedCornerShape(30.dp)).background(p.surface).clickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "看這一樣", onClick = onEdit).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(p.mix(c, 0.26f)), contentAlignment = Alignment.Center) { LifaIcon(icon, null, size = 36.dp, tint = p.inkOf(c)) }
        Text(x.title, style = MaterialTheme.typography.titleSmall, color = p.ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center, minLines = 2, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (pinned) LifaIcon("pin", "釘選的", size = 16.dp)
            LifaIcon("bells", null, size = 18.dp); Text("%,d".format(x.costBells), style = MaterialTheme.typography.labelLarge, color = p.ink)
        }
        NookButton(if (cool) "先冷靜" else "兌換", onBuy, Modifier.fillMaxWidth(), icon = if (cool) "hourglass" else "gift", small = true)
    }
}

/**
 * 商城：鈴錢與印章換真實獎勵。花台幣的品項一律核對帳本可用餘額與每週額度；
 * 需要冷靜的先放進冷靜箱。主題永遠免費，不在這裡賣。
 */
@Composable
fun ShopScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val items by vm.shop.collectAsStateWithLifecycle()
    val vault by vm.vault.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val ledger by vm.ledger.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    val rewardUsed by vm.rewardWeek.collectAsStateWithLifecycle()
    val budget by vm.budget.collectAsStateWithLifecycle()
    val coolAll = prefs.coolingLock || prefs.energy == app.everley.lifaos.data.preferences.EnergyMode.SURGE || budget.near(rewardUsed, rules.autoCoolRatio)
    var cat by rememberSaveable { mutableStateOf("") }
    var showHidden by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ShopItemEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    val visible = items.filter { it.enabled || showHidden }
    val cats = visible.map { it.category }.filter { it.isNotBlank() }.distinct()
    var find by rememberSaveable { mutableStateOf("") }
    val pinRows = vm.recs(app.everley.lifaos.data.local.entity.Rec.PIN)
    val pins = pinRows.map { it.refId }.toSet()
    fun pin(x: ShopItemEntity) { val r = pinRows.firstOrNull { it.refId == x.id }; app.everley.lifaos.audio.SoundFx.play(if (r == null) app.everley.lifaos.audio.Cue.STEP else app.everley.lifaos.audio.Cue.UNCHECK); if (r != null) vm.exec { delete(r) } else vm.exec { save(app.everley.lifaos.data.local.entity.RecordEntity("pin_${x.id}", app.everley.lifaos.data.local.entity.Rec.PIN, title = x.title, refId = x.id, at = TimeUtil.nowIso())) } }
    fun willCool(x: ShopItemEntity) = x.realMoneyTwd > 0 && (x.needsCooling || coolAll)
    val kw = find.trim()
    val shown = visible.filter { (cat.isEmpty() || cat == PINS && it.id in pins || it.category == cat) && (kw.isEmpty() || it.title.contains(kw, true) || it.description.contains(kw, true) || it.category.contains(kw, true)) }.sortedWith(compareBy({ if (it.id in pins) 0 else 1 }, { it.sortOrder }, { it.costBells }))
    val room = if (budget.limit < 0) Int.MAX_VALUE else (budget.limit - rewardUsed).coerceAtLeast(0)
    val can = items.filter { x -> x.enabled && player.bells >= x.costBells && player.starSeals >= x.costSeals && (x.requiresDepositTwd <= 0 || ledger.total >= x.requiresDepositTwd) && x.realMoneyTwd <= room && vault.none { v -> v.itemId == x.id && v.status == VaultStatus.COOLING } }
        .sortedWith(compareBy({ if (it.id in pins) 0 else 1 }, { -it.costBells }))

    ScreenList {
        item(key = "bar") { ShopBar(vm) }
        item(key = "find") { app.everley.lifaos.ui.screens.tea.TeaField(find, { find = it }, "找商品", Modifier.fillMaxWidth()) }
        if (find.isBlank() && cat.isEmpty() && can.isNotEmpty()) item(key = "can") {
            SectionHeader("現在就買得起") { app.everley.lifaos.ui.screens.common.Hint("${can.size} 樣") }
            Row(Modifier.sideScroll().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { can.take(10).forEach { x -> CanTile(x, x.id in pins, willCool(x), { editing = x }) { vm.buy(x) } } }
        }
        item { ChoiceChipRow(listOf(ChipOption("", "全部"), ChipOption(PINS, "釘選的", "pin", pins.size)) + cats.map { ChipOption(it, it) }, cat, { cat = it }) }
        item {
            SectionHeader("商品 ${shown.size}") {
                Row {
                    NookButton(if (showHidden) "隱藏下架" else "看下架", { showHidden = !showHidden }, kind = ButtonKind.GHOST)
                    NookButton("新增", { creating = true }, kind = ButtonKind.GHOST, icon = "plus")
                }
            }
        }
        if (shown.isEmpty()) item { EmptyState(if (cat == PINS) "還沒有釘選的。商品右上角的圖釘點一下，就會排在最前面。" else if (kw.isNotEmpty()) "找不到「$kw」。" else "這一類還沒有商品。", icon = "bag") }
        val groups = if (cat.isEmpty() && kw.isEmpty()) cats.map { c -> c to shown.filter { it.category == c } } + listOf("未分類" to shown.filter { it.category.isBlank() }) else listOf("" to shown)
        groups.filter { it.second.isNotEmpty() }.forEach { (name, list) ->
            if (name.isNotEmpty()) item(key = "cat_$name") { SectionHeader(name) { app.everley.lifaos.ui.screens.common.Hint("${list.size} 項") } }
            list.forEach { it ->
                item(key = it.id) {
                    val cooling = vault.any { v -> v.itemId == it.id && v.status == VaultStatus.COOLING }
                    ShopItemCard(it, cooling, player.bells, ledger.total, willCool = willCool(it), pinned = it.id in pins, onPin = { pin(it) }, onEdit = { editing = it }, onVault = { scope.open("vault") }, onBuy = { vm.buy(it) })
                }
            }
        }
        item { app.everley.lifaos.ui.components.AddTile("新增現實獎勵", { creating = true }) }
        item { Text("商城只販售現實世界的獎勵：食物、收藏、休息與體驗。主題永遠免費，在設定裡隨時切換。", style = MaterialTheme.typography.bodySmall, color = p.ink3) }
    }

    if (creating || editing != null) ShopEditor(vm, editing) { creating = false; editing = null }
}

@Composable
private fun ShopEditor(vm: LifaViewModel, it: ShopItemEntity?, onClose: () -> Unit) {
    val base = it ?: ShopItemEntity(id = TimeUtil.newId("shop"), title = "")
    CrudSheet(
        title = if (it == null) "新增商品" else "編輯商品",
        fields = listOf(
            FieldSpec.Text("title", "商品名稱", required = true),
            FieldSpec.Text("category", "分類", placeholder = "美食飲品、休息放鬆、創作用品……"),
            FieldSpec.Text("description", "說明", multiline = true),
            FieldSpec.Number("costBells", "鈴錢", max = 999_999.0),
            FieldSpec.Number("costSeals", "星輝印章", max = 99.0),
            FieldSpec.Number("realMoneyTwd", "實際花費（台幣，0＝免費）", max = 100_000.0, hint = "會核對帳本可用餘額，並算進每週額度"),
            FieldSpec.Number("requiresDepositTwd", "需先存到多少（台幣）", max = 1_000_000.0),
            FieldSpec.Toggle("needsCooling", "一定要先冷靜"),
            FieldSpec.Number("coolingHours", "冷靜幾小時", min = 1.0, max = 720.0),
            FieldSpec.Toggle("isFood", "是食物"),
            FieldSpec.Lines("foodTags", "食材關鍵字", hint = "排除清單裡的食材會被過濾，一行一個"),
            FieldSpec.Toggle("enabled", "上架中"),
        ),
        initial = mapOf(
            "title" to base.title, "category" to base.category, "description" to base.description, "costBells" to base.costBells,
            "costSeals" to base.costSeals, "realMoneyTwd" to base.realMoneyTwd, "requiresDepositTwd" to base.requiresDepositTwd,
            "needsCooling" to base.needsCooling, "coolingHours" to base.coolingHours, "isFood" to base.isFood, "foodTags" to base.foodTags, "enabled" to base.enabled,
        ),
        onDismiss = onClose, icon = "bag", isNew = it == null,
        note = "主題不能在商城販售；酒精類獎勵不會出現在這裡。",
        onSave = { v ->
            val title = v.str("title").trim()
            if (Regex("酒|啤酒|紅酒|調酒|beer|wine", RegexOption.IGNORE_CASE).containsMatchIn(title)) return@CrudSheet "換一個不含酒精的獎勵吧，例如氣泡水或熱可可。"
            vm.save(
                base.copy(
                    title = title, category = v.str("category").ifBlank { "其他" }, description = v.str("description"),
                    costBells = v.int("costBells"), costSeals = v.int("costSeals"), realMoneyTwd = v.int("realMoneyTwd"),
                    requiresDepositTwd = v.int("requiresDepositTwd"), needsCooling = v.bool("needsCooling"), coolingHours = v.int("coolingHours").coerceAtLeast(1),
                    isFood = v.bool("isFood"), foodTags = v.list("foodTags"), enabled = v.bool("enabled"),
                ),
                title,
            )
            null
        },
        onDelete = it?.let { x -> { vm.delete(x) } },
    )
}

/** 躁期防衝動冷靜鎖（網頁版 .lock-banner）。 */
@Composable
private fun CoolingLockCard(vm: LifaViewModel) {
    val p = LifaTheme.colors
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    app.everley.lifaos.ui.components.ToggleRow(
        "躁期防衝動冷靜鎖", prefs.coolingLock,
        { on -> vm.exec { vm.prefsStore.setCoolingLock(on); LifaMessenger.banner(if (on) "冷靜鎖開啟了。不是限制你，是陪你守住想要的未來。" else "冷靜鎖關閉了。", "冷靜箱", if (on) "lock" else "unlock") } },
        Modifier.clip(RoundedCornerShape(26.dp)).background(if (prefs.coolingLock) p.mix(p.ice, 0.3f) else p.surface).padding(horizontal = 14.dp, vertical = 6.dp),
        subtitle = "開啟後，所有要花台幣的獎勵都先冷靜 ${rules.defaultCoolingHours} 小時。", icon = if (prefs.coolingLock) "lock" else "unlock",
    )
}

/** 這週花掉的：全部支出對上警戒線。獎勵額度是另一件事，寫在上面那張卡。 */
@Composable
internal fun BudgetCard(vm: LifaViewModel) {
    val p = LifaTheme.colors
    val ledger by vm.ledger.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    val limit = rules.weeklySpendLimitTwd.coerceAtLeast(1)
    val ratio = ledger.weekExpense.toFloat() / limit
    val warn = ratio >= rules.autoCoolRatio
    LifaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("這週花掉的", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
            Text("${GameMath.formatNt(ledger.weekExpense.toLong())} / ${GameMath.formatNt(limit.toLong())}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka), color = p.ink2)
        }
        LifaProgressBar(ratio.coerceIn(0f, 1f), Modifier.padding(top = 8.dp), color = if (warn) p.ice else p.leaf, marks = listOf(rules.autoCoolRatio.toFloat()))
        app.everley.lifaos.ui.screens.common.Hint(if (warn) "已接近警戒線，需要花台幣的獎勵會先進冷靜箱，幫你守住存款。" else "花到 ${GameMath.formatNt((limit * rules.autoCoolRatio).toLong())} 左右，要花台幣的獎勵就會先進冷靜箱。", Modifier.padding(top = 6.dp))
    }
}

/** 冷靜箱：等過了還想要，就安心兌換；放下也會得到一點鈴錢。 */
@Composable
fun VaultScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val vault by vm.vault.collectAsStateWithLifecycle()
    val anyCooling = vault.any { it.status == VaultStatus.COOLING }
    val now = rememberNow(anyCooling, 1_000)
    val cooling = vault.filter { it.status == VaultStatus.COOLING }.sortedBy { it.unlockAt }
    val history = vault.filter { it.status != VaultStatus.COOLING }.sortedByDescending { it.resolvedAt }.take(20)
    var slow by rememberSaveable { mutableStateOf(false) }
    if (slow) SlowSheet(vm) { slow = false }

    ScreenList {
        item { MarketHeader(vm) }
        item {
            LifaCard(accent = p.ice) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon("hourglass", null, size = 30.dp, tint = p.inkOf(p.ice))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("冷靜願望箱", style = MaterialTheme.typography.titleMedium, color = p.ink)
                        app.everley.lifaos.ui.screens.common.Hint("想要是很正常的。給它一點時間，如果明天的你還是想要，就是真的想要。")
                    }
                }
            }
        }
        item(key = "slow") { NookButton("想買的東西，先放進來", { slow = true }, Modifier.fillMaxWidth(), kind = ButtonKind.STAR, icon = "camera", big = true) }
        if (cooling.isNotEmpty()) item { SectionHeader("冷靜中 ${cooling.size}") { app.everley.lifaos.ui.screens.common.Hint("預算 ${GameMath.formatNt(cooling.sumOf { it.realMoneyTwd }.toLong())}") } }
        if (cooling.isEmpty()) item { EmptyState("冷靜箱是空的。現在的你很穩。", icon = "hourglass") }
        cooling.forEach { v -> item(key = v.id) { if (v.reason == "slow") SlowCard(v, now, vm) else VaultCard(v, now, onRedeem = { vm.redeemVault(v) }, onRelease = { vm.releaseVault(v) }) } }
        if (history.isNotEmpty()) {
            item { SectionHeader("冷靜紀錄") { app.everley.lifaos.ui.screens.common.Hint("放下 ${vault.count { it.status == VaultStatus.RELEASED }} 次，守住 ${GameMath.formatNt(vault.filter { it.status == VaultStatus.RELEASED }.sumOf { it.realMoneyTwd }.toLong())}") } }
            history.forEach { v ->
                item(key = v.id) {
                    val got = v.status == VaultStatus.REDEEMED
                    app.everley.lifaos.ui.components.ListRow(v.title, subtitle = (if (got) "冷靜後兌換" else "決定先不要，存款守住了") + "・" + TimeUtil.friendly(v.resolvedAt), icon = if (got) "gift" else "leaf", iconTint = if (got) p.sakura else p.leaf)
                }
            }
        }
    }
}

/** 慢慢買：拍下來、寫價錢，放一天（高能量時三天）。 */
@Composable
private fun SlowSheet(vm: LifaViewModel, onClose: () -> Unit) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    val h = if (prefs.energy == app.everley.lifaos.data.preferences.EnergyMode.SURGE) rules.surgeCoolingHours else 24
    app.everley.lifaos.ui.components.CrudSheet(
        "想買的東西", listOf(
            app.everley.lifaos.ui.components.FieldSpec.Picture("pic", "照片", hint = "拍架上的、截圖都可以", round = false), app.everley.lifaos.ui.components.FieldSpec.Text("title", "是什麼", required = true),
            app.everley.lifaos.ui.components.FieldSpec.Number("price", "多少錢", max = 1_000_000.0), app.everley.lifaos.ui.components.FieldSpec.Text("note", "在哪裡看到、為什麼想要", multiline = true),
        ), emptyMap(), onDismiss = onClose, icon = "camera", note = "會先放 $h 小時，時間到再問你一次。",
        onSave = { v -> vm.putSlow(v.str("title").trim(), v.int("price"), v.str("pic"), v.str("note").trim()); LifaMessenger.banner("放好了，$h 小時後再問你", "慢慢買", "hourglass"); null },
    )
}

@Composable
private fun SlowCard(v: CoolingVaultEntity, now: Long, vm: LifaViewModel) {
    val p = LifaTheme.colors
    val start = TimeUtil.parse(v.lockedAt)?.toEpochMilli() ?: now
    val end = TimeUtil.parse(v.unlockAt)?.toEpochMilli() ?: now
    val ready = now >= end
    LifaCard(accent = if (ready) p.leaf else p.ice) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (v.image.isNotBlank()) { app.everley.lifaos.ui.components.Pic(v.image, Modifier.size(84.dp).clip(RoundedCornerShape(20.dp)), edge = 220); Spacer(Modifier.width(12.dp)) }
            Column(Modifier.weight(1f)) {
                Text(v.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                if (v.realMoneyTwd > 0) Text(GameMath.formatNt(v.realMoneyTwd.toLong()), style = MaterialTheme.typography.titleSmall, color = p.ink2)
                Text(if (ready) "時間到了。現在還想要嗎？" else "${TimeUtil.friendly(v.unlockAt)}再問你", style = MaterialTheme.typography.bodySmall, color = p.ink2)
            }
        }
        if (v.itemId.isNotBlank()) app.everley.lifaos.ui.screens.common.Hint(v.itemId, Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(8.dp))
        LifaProgressBar(if (end <= start) 1f else ((now - start).toFloat() / (end - start)).coerceIn(0f, 1f), color = if (ready) p.leaf else p.ice, height = 8.dp)
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (ready) {
                NookButton("買", { LifaMessenger.ask("買「${v.title}」，記一筆 ${GameMath.formatNt(v.realMoneyTwd.toLong())} 的支出？", listOf("買，順便記帳", "再想想"), who = "慢慢買") { i -> if (i == 0) vm.exec { slowBuyDone(v.id) } } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check")
                NookButton("再放一放", { vm.slowAgain(v.id) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "hourglass")
            }
            NookButton("不買了", {
                vm.releaseVault(v)
                if (v.realMoneyTwd > 0) LifaMessenger.ask("省下了 ${GameMath.formatNt(v.realMoneyTwd.toLong())}。要不要把它放進夢想的罐子？", listOf("放進去", "留在原本的地方"), who = "慢慢買") { i ->
                    if (i == 0) vm.exec {
                        val acc = database.accountDao().getAll(); val to = acc.firstOrNull { it.kind == "hotel" || it.name == "夢想" }; val from = acc.firstOrNull { it.kind == "fun" }
                        if (to != null && from != null && ledgerNow().balances[from.id]?.let { it >= v.realMoneyTwd } == true) { transfer(from.id, to.id, v.realMoneyTwd.toLong(), "沒買「${v.title}」省下的"); LifaMessenger.banner("放進「${to.name}」了", "記帳本", "jar") }
                        else LifaMessenger.banner("${from?.name ?: "生活"}的罐子裡沒那麼多，先記在心裡就好", "記帳本", "jar")
                    }
                }
            }, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "leaf")
        }
    }
}

@Composable
private fun VaultCard(v: CoolingVaultEntity, now: Long, onRedeem: () -> Unit, onRelease: () -> Unit) {
    val p = LifaTheme.colors
    val start = TimeUtil.parse(v.lockedAt)?.toEpochMilli() ?: now
    val end = TimeUtil.parse(v.unlockAt)?.toEpochMilli() ?: now
    val ready = now >= end
    val frac = if (end <= start) 1f else ((now - start).toFloat() / (end - start)).coerceIn(0f, 1f)
    LifaCard(accent = if (ready) p.leaf else p.ice) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(v.title, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
            app.everley.lifaos.ui.components.TagChip(if (ready) "可以了" else TimeUtil.mmss(end - now), icon = if (ready) "check" else "hourglass", accent = if (ready) p.leaf else p.ice)
        }
        Text(
            if (ready) "冷靜完成，現在還想要的話就兌換吧" else if (v.reason == "budget") "這週額度用完了，下週一（${TimeUtil.friendly(v.unlockAt)}）亮起來" else "${TimeUtil.friendly(v.unlockAt)}可以兌換",
            style = MaterialTheme.typography.bodySmall, color = p.ink2,
        )
        Spacer(Modifier.height(8.dp))
        LifaProgressBar(frac, color = if (ready) p.leaf else p.ice, height = 8.dp)
        CostRow(v.costBells, 0, v.costSeals, v.realMoneyTwd, Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton(if (ready) "冷靜完了，兌換" else "冷靜中", onRedeem, Modifier.weight(1f), kind = if (ready) ButtonKind.LEAF else ButtonKind.SOFT, icon = if (ready) "gift" else "lock", enabled = ready)
            NookButton("放回願望清單", onRelease, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "leaf")
        }
    }
}

/** 口袋：兌換到的兌換券，用掉了就打勾；不小心按到也能改回來。 */
@Composable
fun PocketsScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val list by vm.redemptions.collectAsStateWithLifecycle()
    val unused = list.filter { it.usedAt.isBlank() }.sortedByDescending { it.redeemedAt }
    val used = list.filter { it.usedAt.isNotBlank() }.sortedByDescending { it.usedAt }.take(30)

    ScreenList {
        item { MarketHeader(vm) }
        item {
            // 網頁版的口袋格子：20 格圓形口袋，有券的格子亮起來，點一下就用掉
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp)).background(p.mix(p.wood, 0.14f)).border(3.dp, p.mix(p.wood, 0.35f), RoundedCornerShape(34.dp)).padding(14.dp)) {
                val slots = maxOf(20, ((unused.size + 4) / 5) * 5)
                (0 until slots).chunked(5).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        row.forEach { i ->
                            val r = unused.getOrNull(i)
                            Box(
                                Modifier.size(52.dp).clip(CircleShape).background(if (r != null) p.mix(p.leaf, 0.3f) else p.surface)
                                    .then(if (r != null) Modifier.clickable { askUse(vm, r) } else Modifier),
                                contentAlignment = Alignment.Center,
                            ) { if (r != null) LifaIcon(if (r.title.contains("茶") || r.title.contains("飲")) "coffee" else "ticket", null, size = 24.dp, tint = p.inkOf(p.leaf)) }
                        }
                    }
                }
                Text("${unused.size} 張可使用・${used.size} 張已使用", style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = p.ink2, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        item { SectionHeader("口袋清單 ${unused.size}") }
        if (unused.isEmpty()) item { EmptyState("口袋空空的。去商城、扭蛋或 Boss 戰拿一張吧。", icon = "ticket", action = { NookButton("去商城", { scope.open("shop") }, icon = "bag") }) }
        unused.forEach { r -> item(key = r.id) { PocketCard(r, used = false) { askUse(vm, r) } } }
        if (used.isNotEmpty()) {
            item { SectionHeader("使用紀錄") }
            used.forEach { r -> item(key = r.id) { PocketCard(r, used = true, onDelete = { vm.delete(r) }) { vm.useRedemption(r, false) } } }
        }
        item { Text("兌換券不會過期。", style = MaterialTheme.typography.bodySmall, color = p.ink3) }
    }
}

/** 使用兌換券：有預算的可以順手記帳，用對話框問，不會誤觸。 */
private fun askUse(vm: LifaViewModel, r: RedemptionEntity) {
    val cost = r.realMoneyTwd
    if (cost > 0) LifaMessenger.ask("要使用「${r.title}」嗎？\n可以順手把 ${GameMath.formatNt(cost.toLong())} 記到帳本。", listOf("使用並記帳", "只標記使用", "先留著"), who = "口袋") { k ->
        if (k <= 1) {
            if (k == 0) vm.exec { addExpense(cost.toLong(), "獎勵券：${r.title}", if (Regex("水晶|週邊|收藏").containsMatchIn(r.title)) "水晶週邊" else "快樂零食") }
            vm.useRedemption(r, true); LifaMessenger.banner("好好享受吧，這是你應得的。", "口袋", "heart")
        }
    } else LifaMessenger.ask("要使用「${r.title}」嗎？", listOf("現在使用", "先留著"), who = "口袋") { k -> if (k == 0) { vm.useRedemption(r, true); LifaMessenger.banner("好好享受吧，這是你應得的。", "口袋", "heart") } }
}

@Composable
private fun PocketCard(r: RedemptionEntity, used: Boolean, onDelete: (() -> Unit)? = null, onToggle: () -> Unit) {
    val p = LifaTheme.colors
    LifaCard(accent = if (used) null else p.sakura) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("ticket", null, size = 24.dp, tint = if (used) p.ink3 else p.inkOf(p.sakura))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(r.title, style = MaterialTheme.typography.titleMedium, color = if (used) p.ink3 else p.ink)
                Text(
                    (when (r.source) { "gacha" -> "扭蛋"; "boss" -> "Boss 戰利品"; "craft" -> "工坊"; "chest" -> "寶箱"; "pass" -> "通行證"; else -> "商城" }) +
                        "・" + TimeUtil.friendly(if (used) r.usedAt else r.redeemedAt) + if (r.realMoneyTwd > 0) "・預算 ${GameMath.formatNt(r.realMoneyTwd.toLong())}" else "",
                    style = MaterialTheme.typography.bodySmall, color = p.ink3,
                )
            }
            NookButton(if (used) "還沒用" else "使用", onToggle, kind = if (used) ButtonKind.GHOST else ButtonKind.LEAF, icon = if (used) "back" else "check", small = true)
            if (onDelete != null) IconCircleButton("trash", "刪除紀錄", onDelete, size = 36.dp, background = androidx.compose.ui.graphics.Color.Transparent, tint = p.ink3)
        }
    }
}

/** 網頁版 shopIcon：依名稱挑圖示與底色。 */
private fun shopIcon(it: ShopItemEntity, p: app.everley.lifaos.ui.theme.LifaPalette): Pair<String, androidx.compose.ui.graphics.Color> {
    val t = it.title
    return when {
        it.category == "終極自由體驗券" || Regex("飯店|旅行").containsMatchIn(t) -> "hotel" to p.indigo
        t.contains("遊戲") -> "gamepad" to p.ice
        t.contains("水晶") -> "gem" to p.indigo
        Regex("週邊|收藏").containsMatchIn(t) -> "gift" to p.sakura
        Regex("麵|湯包|火鍋|料理|定食|丼|披薩|海鮮").containsMatchIn(t) -> "noodle" to p.wood
        Regex("奶茶|汽水|水|飲").containsMatchIn(t) -> "coffee" to p.mint
        else -> "heart" to p.sakura
    }
}

/** 商品卡（網頁版 .shop-item）：58dp 圓形圖示、價格膠囊、預算／免花錢／冷靜標籤、整條兌換鈕。 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ShopItemCard(it: ShopItemEntity, cooling: Boolean, bells: Int, assets: Long, willCool: Boolean = it.needsCooling, pinned: Boolean = false, onPin: () -> Unit = {}, onEdit: () -> Unit, onVault: () -> Unit, onBuy: () -> Unit) {
    val p = LifaTheme.colors
    val (icon, c) = shopIcon(it, p)
    val bellOk = bells >= it.costBells
    val depOk = it.requiresDepositTwd <= 0 || assets >= it.requiresDepositTwd
    val dual = it.requiresDepositTwd > 0
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(if (dual) p.mix(p.indigo, 0.14f) else p.surface).padding(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(Modifier.size(58.dp).clip(CircleShape).background(p.mix(c, 0.22f)), contentAlignment = Alignment.Center) { LifaIcon(icon, null, size = 30.dp, tint = p.inkOf(c)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(it.title + if (!it.enabled) "（下架中）" else "", style = MaterialTheme.typography.titleMedium, color = if (it.enabled) p.ink else p.ink3, modifier = Modifier.weight(1f))
                IconCircleButton("pin", if (pinned) "不釘了" else "釘選 ${it.title}", onPin, size = 36.dp, background = if (pinned) p.mix(p.star, 0.5f) else androidx.compose.ui.graphics.Color.Transparent, tint = if (pinned) p.ink else p.ink3)
                IconCircleButton("edit", "編輯 ${it.title}", onEdit, size = 36.dp, background = androidx.compose.ui.graphics.Color.Transparent, tint = p.ink2)
            }
            if (it.description.isNotBlank()) Text(it.description, style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = p.ink2)
            androidx.compose.foundation.layout.FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PricePill("bells", "%,d".format(it.costBells))
                if (it.costSeals > 0) PricePill("star", "${it.costSeals}")
                if (it.realMoneyTwd > 0) app.everley.lifaos.ui.components.TagChip("預算 NT$${it.realMoneyTwd}") else app.everley.lifaos.ui.components.TagChip("免花錢", accent = p.leaf)
                if (willCool) app.everley.lifaos.ui.components.TagChip("冷靜 ${it.coolingHours}h", icon = "hourglass", accent = p.ice)
            }
            if (dual) {
                Spacer(Modifier.height(10.dp))
                Text("鈴錢門檻 ${minOf(bells, it.costBells)}/${it.costBells}", style = MaterialTheme.typography.labelSmall, color = p.ink)
                app.everley.lifaos.ui.components.LifaProgressBar(bells.toFloat() / it.costBells.coerceAtLeast(1), color = p.wood, height = 8.dp, modifier = Modifier.padding(vertical = 3.dp))
                Text("實際存款門檻 ${GameMath.formatNt(minOf(assets, it.requiresDepositTwd.toLong()))}/${GameMath.formatNt(it.requiresDepositTwd.toLong())}", style = MaterialTheme.typography.labelSmall, color = p.ink)
                app.everley.lifaos.ui.components.LifaProgressBar(assets.toFloat() / it.requiresDepositTwd.coerceAtLeast(1), color = p.leaf, height = 8.dp, modifier = Modifier.padding(top = 3.dp))
            }
            Spacer(Modifier.height(12.dp))
            when {
                cooling -> NookButton("在冷靜箱裡等你", onVault, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "hourglass", small = true)
                !it.enabled -> Unit
                !depOk -> NookButton("存款達標後解鎖", onBuy, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "lock", small = true)
                !bellOk -> NookButton("還差 %,d ${app.everley.lifaos.data.repository.Currency.bells}".format(it.costBells - bells), onBuy, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, small = true)
                else -> NookButton(if (willCool) "放進冷靜箱" else "兌換", onBuy, Modifier.fillMaxWidth(), icon = if (willCool) "hourglass" else "gift", small = true)
            }
        }
    }
}

@Composable
private fun PricePill(icon: String, text: String) {
    val p = LifaTheme.colors
    Row(Modifier.clip(RoundedCornerShape(50)).background(p.mix(p.star, 0.45f)).padding(start = 6.dp, end = 10.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        LifaIcon(icon, null, size = 16.dp, tint = p.orange)
        Spacer(Modifier.width(3.dp))
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka), color = p.inkOf(p.wood))
    }
}
