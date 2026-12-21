// File: app/src/main/java/app/everley/lifaos/ui/screens/shop/ShopScreen.kt
package app.everley.lifaos.ui.screens.shop

import app.everley.lifaos.ui.components.LifaMessenger
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.draw.clip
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
    val rules by vm.rules.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val ledger by vm.ledger.collectAsStateWithLifecycle()
    Column {
        MarketBudgetStrip(used, rules.weeklyBudgetTwd)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            MiniStat("bells", "%,d".format(player.bells), p.star)
            MiniStat("ticket", "${player.tickets}", p.sakura)
            MiniStat("seal", "${player.starSeals}", p.indigo)
            MiniStat("wallet", GameMath.formatNt(ledger.available), p.wood)
        }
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
    var cat by rememberSaveable { mutableStateOf("") }
    var showHidden by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ShopItemEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    val visible = items.filter { it.enabled || showHidden }
    val cats = visible.map { it.category }.filter { it.isNotBlank() }.distinct()
    val shown = visible.filter { cat.isEmpty() || it.category == cat }.sortedWith(compareBy({ it.sortOrder }, { it.costBells }))

    ScreenList {
        item { MarketHeader(vm) }
        item { ChoiceChipRow(listOf(ChipOption("", "全部")) + cats.map { ChipOption(it, it) }, cat, { cat = it }) }
        item {
            SectionHeader("商品 ${shown.size}") {
                Row {
                    NookButton(if (showHidden) "隱藏下架" else "看下架", { showHidden = !showHidden }, kind = ButtonKind.GHOST)
                    NookButton("新增", { creating = true }, kind = ButtonKind.GHOST, icon = "plus")
                }
            }
        }
        if (shown.isEmpty()) item { EmptyState("這一類還沒有商品。", icon = "bag") }
        shown.forEach { it ->
            item(key = it.id) {
                val cooling = vault.any { v -> v.itemId == it.id && v.status == VaultStatus.COOLING }
                ShopItemCard(it, cooling, player.bells, ledger.total, onEdit = { editing = it }, onVault = { scope.open("vault") }, onBuy = { vm.buy(it) })
            }
        }
        item { Text("主題永遠免費，在設定裡隨時切換。", style = MaterialTheme.typography.bodySmall, color = p.ink3) }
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

/** 冷靜箱：等過了還想要，就安心兌換；放下也會得到一點鈴錢。 */
@Composable
fun VaultScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val vault by vm.vault.collectAsStateWithLifecycle()
    val now = rememberNow(true, 30_000)
    val cooling = vault.filter { it.status == VaultStatus.COOLING }.sortedBy { it.unlockAt }
    val history = vault.filter { it.status != VaultStatus.COOLING }.sortedByDescending { it.resolvedAt }.take(20)

    ScreenList {
        item { MarketHeader(vm) }
        item { SectionHeader("冷靜中 ${cooling.size}") }
        if (cooling.isEmpty()) item { EmptyState("冷靜箱是空的。想買但不確定的東西，可以先放進來等一等。", icon = "lock") }
        cooling.forEach { v -> item(key = v.id) { VaultCard(v, now, onRedeem = { vm.redeemVault(v) }, onRelease = { vm.releaseVault(v) }) } }
        if (history.isNotEmpty()) {
            item { SectionHeader("最近的決定") }
            history.forEach { v ->
                item(key = v.id) {
                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        LifaIcon(if (v.status == VaultStatus.REDEEMED) "gift" else "leaf", null, size = 20.dp, tint = p.ink2)
                        Spacer(Modifier.width(8.dp))
                        Text(v.title, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f))
                        Text(if (v.status == VaultStatus.REDEEMED) "兌換了" else "放下了", style = MaterialTheme.typography.labelMedium, color = p.ink3)
                    }
                }
            }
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
        Text(v.title, style = MaterialTheme.typography.titleMedium, color = p.ink)
        Text(
            if (ready) "冷靜完成，現在還想要的話就兌換吧" else if (v.reason == "budget") "這週額度用完了，下週一（${TimeUtil.friendly(v.unlockAt)}）亮起來" else "${TimeUtil.friendly(v.unlockAt)}可以兌換",
            style = MaterialTheme.typography.bodySmall, color = p.ink2,
        )
        Spacer(Modifier.height(8.dp))
        LifaProgressBar(frac, color = if (ready) p.leaf else p.ice, height = 8.dp)
        CostRow(v.costBells, 0, v.costSeals, v.realMoneyTwd, Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("兌換", onRedeem, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "gift", enabled = ready)
            NookButton("放下也很棒", onRelease, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "leaf")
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
                                    .then(if (r != null) Modifier.clickable { LifaMessenger.ask("要用掉「${r.title}」嗎？", listOf("用掉了", "先留著")) { k -> if (k == 0) vm.useRedemption(r, true) } } else Modifier),
                                contentAlignment = Alignment.Center,
                            ) { if (r != null) LifaIcon(if (r.title.contains("茶") || r.title.contains("飲")) "coffee" else "ticket", null, size = 24.dp, tint = p.inkOf(p.leaf)) }
                        }
                    }
                }
                Text("${unused.size} 張可使用・${used.size} 張已使用", style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = p.ink2, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        item { SectionHeader("口袋清單 ${unused.size}") }
        if (unused.isEmpty()) item { EmptyState("口袋空空的。去商城、扭蛋或 Boss 戰拿一張吧。", icon = "ticket") }
        unused.forEach { r -> item(key = r.id) { PocketCard(r, used = false) { vm.useRedemption(r, true) } } }
        if (used.isNotEmpty()) {
            item { SectionHeader("用過的") }
            used.forEach { r -> item(key = r.id) { PocketCard(r, used = true) { vm.useRedemption(r, false) } } }
        }
        item { Text("兌換券不會過期。", style = MaterialTheme.typography.bodySmall, color = p.ink3) }
    }
}

@Composable
private fun PocketCard(r: RedemptionEntity, used: Boolean, onToggle: () -> Unit) {
    val p = LifaTheme.colors
    LifaCard(accent = if (used) null else p.sakura) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("ticket", null, size = 24.dp, tint = if (used) p.ink3 else p.inkOf(p.sakura))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(r.title, style = MaterialTheme.typography.titleMedium, color = if (used) p.ink3 else p.ink)
                Text(
                    (when (r.source) { "gacha" -> "扭蛋"; "boss" -> "Boss 戰利品"; "craft" -> "工坊"; "chest" -> "寶箱"; "pass" -> "通行證"; else -> "商城" }) +
                        "・" + TimeUtil.friendly(if (used) r.usedAt else r.redeemedAt),
                    style = MaterialTheme.typography.bodySmall, color = p.ink3,
                )
            }
            NookButton(if (used) "還沒用" else "用掉了", onToggle, kind = if (used) ButtonKind.GHOST else ButtonKind.LEAF, icon = if (used) "back" else "check")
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
private fun ShopItemCard(it: ShopItemEntity, cooling: Boolean, bells: Int, assets: Long, onEdit: () -> Unit, onVault: () -> Unit, onBuy: () -> Unit) {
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
                IconCircleButton("edit", "編輯 ${it.title}", onEdit, size = 36.dp, background = androidx.compose.ui.graphics.Color.Transparent, tint = p.ink2)
            }
            if (it.description.isNotBlank()) Text(it.description, style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = p.ink2)
            androidx.compose.foundation.layout.FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PricePill("bells", "%,d".format(it.costBells))
                if (it.costSeals > 0) PricePill("star", "${it.costSeals}")
                if (it.realMoneyTwd > 0) app.everley.lifaos.ui.components.TagChip("預算 NT$${it.realMoneyTwd}") else app.everley.lifaos.ui.components.TagChip("免花錢", accent = p.leaf)
                if (it.needsCooling) app.everley.lifaos.ui.components.TagChip("冷靜 ${it.coolingHours}h", icon = "hourglass", accent = p.ice)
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
                else -> NookButton(if (it.needsCooling) "放進冷靜箱" else "兌換", onBuy, Modifier.fillMaxWidth(), icon = if (it.needsCooling) "hourglass" else "gift", small = true)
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
