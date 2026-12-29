// File: app/src/main/java/app/everley/lifaos/ui/screens/shop/Storefront.kt
package app.everley.lifaos.ui.screens.shop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import app.everley.lifaos.data.content.Aisle
import app.everley.lifaos.data.content.PriceBook
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.data.repository.Currency
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.ui.art.Goods
import app.everley.lifaos.ui.navigation.MotionFlag
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

internal fun aisleOf(x: ShopItemEntity): Aisle = PriceBook.aisle(x.category, x.title, x.realMoneyTwd, x.requiresDepositTwd)
internal fun artOf(x: ShopItemEntity): String = PriceBook.art(x.title, x.realMoneyTwd)

private const val WISH = "wish"
private const val HAVE = "have"

/** 櫥窗上面的條紋遮雨棚：進門的時候輕輕晃一下。 */
@Composable
private fun Awning(c: Color, modifier: Modifier = Modifier) {
    val sway = remember { Animatable(1f) }; var poke by remember { mutableStateOf(0) }
    val calm = !LifaTheme.motion.enabled
    LaunchedEffect(c, poke) { if (!calm) { sway.snapTo(1f); sway.animateTo(0f, spring(dampingRatio = 0.22f, stiffness = 90f)) } else sway.snapTo(0f) }
    val p = LifaTheme.colors
    Canvas(modifier.clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClickLabel = "碰一下遮雨棚") { poke++; SoundFx.play(Cue.DOOR, gain = 0.6f) }) {
        val n = 9; val w = size.width / n; val h = size.height
        for (i in 0 until n) {
            val col = if (i % 2 == 0) c else p.surface
            val dy = sin(i * 0.8f + sway.value * 9f) * sway.value * h * 0.16f
            drawRect(col, Offset(w * i, 0f), Size(w + 1f, h * 0.62f + dy))
            drawArc(col, 0f, 180f, true, Offset(w * i, h * 0.62f + dy - w / 2), Size(w, w))
        }
        drawRect(Color.Black.copy(alpha = 0.06f), Offset(0f, 0f), Size(size.width, h * 0.12f))
    }
}

/** 一張價目牌：掛在商品下面，有打洞的小圓點。 */
@Composable
private fun Tag(icon: String, text: String, c: Color, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    Row(modifier.clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = 8.dp, bottomEnd = 8.dp)).background(p.mix(c, 0.3f)).padding(start = 8.dp, end = 10.dp, top = 3.dp, bottom = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        LifaIcon(icon, null, size = 16.dp); Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontFamily = Fredoka), color = p.ink)
    }
}

private class Fly(val art: String, val from: Offset, val id: Long = System.nanoTime())

/**
 * 商城：八條走道，左右滑就換一條。每樣東西站在木頭層板上，點一下看清楚，按住叫出選單。
 * 要花台幣的一律先看帳本、每週額度和冷靜箱，這些規則和以前一樣。
 */
@Composable
fun ShopScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val co = rememberCoroutineScope()
    val items by vm.shop.collectAsStateWithLifecycle()
    val vault by vm.vault.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val ledger by vm.ledger.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    val used by vm.rewardWeek.collectAsStateWithLifecycle()
    val budget by vm.budget.collectAsStateWithLifecycle()
    val coolAll = prefs.coolingLock || prefs.energy == EnergyMode.SURGE || budget.near(used, rules.autoCoolRatio)
    val pinRows = vm.recs(Rec.PIN)
    val pins = remember(pinRows) { pinRows.map { it.refId }.toSet() }
    var editing by remember { mutableStateOf<ShopItemEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var look by rememberSaveable { mutableStateOf("") }
    var versus by rememberSaveable { mutableStateOf("") }
    var find by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var showHidden by rememberSaveable { mutableStateOf(false) }
    var prices by rememberSaveable { mutableStateOf(false) }
    var flies by remember { mutableStateOf(listOf<Fly>()) }
    var bagAt by remember { mutableStateOf(Offset.Zero) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val bagPop = remember { Animatable(1f) }

    fun pin(x: ShopItemEntity) {
        val r = pinRows.firstOrNull { it.refId == x.id }
        SoundFx.play(if (r == null) Cue.STEP else Cue.UNCHECK)
        if (r != null) vm.exec { delete(r) } else vm.exec { save(RecordEntity("pin_${x.id}", Rec.PIN, refId = x.id, at = TimeUtil.nowIso())) }
    }
    val room = if (budget.limit < 0) Int.MAX_VALUE else (budget.limit - used).coerceAtLeast(0)
    fun willCool(x: ShopItemEntity) = x.realMoneyTwd > 0 && (x.needsCooling || coolAll)
    fun inVault(x: ShopItemEntity) = vault.any { v -> v.itemId == x.id && v.status == VaultStatus.COOLING }
    fun ready(x: ShopItemEntity) = x.enabled && player.bells >= x.costBells && player.starSeals >= x.costSeals && (x.requiresDepositTwd <= 0 || ledger.total >= x.requiresDepositTwd) && x.realMoneyTwd <= room && (x.realMoneyTwd <= 0 || ledger.available >= x.realMoneyTwd) && !inVault(x)
    fun buy(x: ShopItemEntity, at: Offset) {
        if (ready(x) && MotionFlag.on) flies = flies + Fly(artOf(x), at)
        vm.buy(x)
    }

    val seen = remember(items, showHidden) { items.filter { it.enabled || showHidden } }
    val byAisle = remember(seen, pins) { seen.groupBy { aisleOf(it) }.mapValues { (_, l) -> l.sortedWith(compareBy({ if (it.id in pins) 0 else 1 }, { it.realMoneyTwd }, { it.sortOrder }, { it.costBells })) } }
    val tabs = remember(byAisle, pins, seen, player.bells, player.starSeals, room, vault) {
        buildList {
            add(Triple(HAVE, "現在就買得起", "bells")); if (pins.isNotEmpty()) add(Triple(WISH, "願望", "pin"))
            Aisle.entries.filter { byAisle[it].orEmpty().isNotEmpty() }.forEach { add(Triple(it.name, it.label, it.icon)) }
        }
    }
    val pager = rememberPagerState { tabs.size }
    val stale = remember(items) { items.filter { it.enabled && PriceBook.better(it.title, it.realMoneyTwd) != null } }

    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        Column(Modifier.fillMaxSize()) {
            // ── 店面 ──
            val aisle = Aisle.entries.firstOrNull { it.name == tabs.getOrNull(pager.currentPage)?.first }
            val tone by animateColorAsState(aisle?.let { hexColor(it.colorHex) } ?: p.coral, tween(360), label = "tone")
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp).clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 30.dp, bottomEnd = 30.dp)).background(p.mix(tone, 0.16f))) {
                Awning(tone, Modifier.fillMaxWidth().height(34.dp))
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, bottom = 10.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LifaIcon("bells", "鈴錢", size = 24.dp); Spacer(Modifier.width(6.dp))
                            Text("%,d".format(player.bells), style = MaterialTheme.typography.headlineSmall.copy(fontFamily = Fredoka), color = p.ink)
                            if (player.starSeals > 0) { Spacer(Modifier.width(12.dp)); LifaIcon("seal", "星輝印章", size = 20.dp); Spacer(Modifier.width(4.dp)); Text("${player.starSeals}", style = MaterialTheme.typography.titleMedium.copy(fontFamily = Fredoka), color = p.ink) }
                        }
                        val say = when { budget.limit < 0 -> "這週的獎勵不設上限"; budget.limit == 0 -> "這週先拿不用錢的，也很好"; room == 0 -> "這週的額度用完了，下週一再亮"; else -> "這週還能花 NT\$$room" }
                        Text(say, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 2.dp))
                        if (budget.limit > 0) LifaProgressBar(used.toFloat() / budget.limit, Modifier.padding(top = 6.dp).fillMaxWidth(0.9f), color = if (budget.near(used, rules.autoCoolRatio)) p.ice else p.leaf, height = 9.dp)
                    }
                    IconCircleButton("search", "找商品", { searching = !searching; if (!searching) find = "" }, size = 44.dp)
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.onGloballyPositioned { bagAt = it.positionInRoot() - origin + Offset(it.size.width / 2f, it.size.height / 2f) }.graphicsLayer { scaleX = bagPop.value; scaleY = 2f - bagPop.value; transformOrigin = TransformOrigin(0.5f, 1f) }) {
                        IconCircleButton("bag", "打開口袋", { scope.open("pockets") }, size = 52.dp, background = p.star)
                    }
                }
                AnimatedVisibility(searching) { TeaField(find, { find = it }, "找商品、分類、說明", Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) }
            }
            if (find.isNotBlank()) {
                val kw = find.trim()
                Shelf(seen.filter { it.title.contains(kw, true) || it.description.contains(kw, true) || it.category.contains(kw, true) || aisleOf(it).label.contains(kw) }, "找不到「$kw」。可以自己上架一樣。", p.coral, pins, ::ready, ::willCool, ::inVault, player.bells, onLook = { look = it.id }, onPin = ::pin, onEdit = { editing = it }, onVersus = { versus = it.id }, onBuy = ::buy, foot = {})
            } else {
                HubTabRow(tabs.map { TabItem(it.first, it.second, it.third) }, tabs.getOrNull(pager.currentPage)?.first.orEmpty(), { id -> co.launch { pager.animateScrollToPage(tabs.indexOfFirst { it.first == id }.coerceAtLeast(0)) } })
                HorizontalPager(pager, Modifier.weight(1f), beyondViewportPageCount = 0, key = { tabs.getOrNull(it)?.first ?: "p$it" }) { i ->
                    val id = tabs.getOrNull(i)?.first
                    val a = Aisle.entries.firstOrNull { it.name == id }
                    val list = when (id) {
                        HAVE -> items.filter { ready(it) }.sortedWith(compareBy({ if (it.id in pins) 0 else 1 }, { if (it.realMoneyTwd == 0) 1 else 0 }, { -it.costBells }))
                        WISH -> items.filter { it.id in pins }; else -> byAisle[a].orEmpty()
                    }
                    Shelf(
                        list, if (id == HAVE) "再蓋幾個章，這裡就會有東西亮起來。" else "這條走道還空著。", a?.let { hexColor(it.colorHex) } ?: p.coral, pins, ::ready, ::willCool, ::inVault, player.bells,
                        onLook = { look = it.id }, onPin = ::pin, onEdit = { editing = it }, onVersus = { versus = it.id }, onBuy = ::buy,
                        head = {
                            if (i == 0 && stale.isNotEmpty()) PriceNote(stale.size) { prices = true }
                            if (a != null) Hint(a.sign, Modifier.padding(start = 6.dp))
                            if (id == WISH) Hint("想要的先釘在這裡，不急著帶走。", Modifier.padding(start = 6.dp))
                        },
                        foot = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AddTile("自己上架一樣", { creating = true })
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NookButton(if (showHidden) "藏起下架的" else "看下架的", { showHidden = !showHidden }, Modifier.weight(1f), kind = ButtonKind.GHOST, small = true)
                                    NookButton("冷靜箱", { scope.open("vault") }, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "hourglass", small = true)
                                }
                            }
                        },
                    )
                }
            }
        }
        flies.forEach { f -> key(f.id) { Flying(f, origin, bagAt) { flies = flies - f; co.launch { bagPop.animateTo(1.18f, tween(90)); bagPop.animateTo(1f, spring(dampingRatio = 0.32f, stiffness = 500f)) } } } }
    }

    items.firstOrNull { it.id == look }?.let { x ->
        ItemSheet(vm, x, room, used, budget.limit, player.bells, ledger.total, x.id in pins, ready(x), willCool(x), inVault(x), onPin = { pin(x) }, onEdit = { look = ""; editing = x }, onVersus = { look = ""; versus = x.id }, onBuy = { look = ""; buy(x, Offset(origin.x + 200f, origin.y + 900f)) }, onVault = { look = ""; scope.open("vault") }, onGoal = {
            look = ""
            vm.exec { save(RecordEntity(TimeUtil.newId("gl"), Rec.GOAL, title = x.title, body = x.description, tag = "target", at = TimeUtil.nowIso()).with("step" to "先存第一筆，多少都可以", "price" to "${x.realMoneyTwd}")) }
            LifaMessenger.banner("放進大目標了，存錢的事慢慢來", "商城", "target")
        }) { look = "" }
    }
    items.firstOrNull { it.id == versus }?.let { x -> VersusSheet(x, items.filter { it.enabled && it.id != x.id }, { look = it.id; versus = "" }) { versus = "" } }
    if (prices) PriceSheet(vm, stale) { prices = false }
    if (creating || editing != null) ShopEditor(vm, editing) { creating = false; editing = null }
}

@Composable
private fun PriceNote(n: Int, onOpen: () -> Unit) {
    val p = LifaTheme.colors
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.mix(p.star, 0.35f)).clickable(role = Role.Button, onClick = onOpen).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        LifaIcon("tag", null, size = 30.dp); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text("$n 樣的價錢跟台中現在不太一樣", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("看一眼，要換哪幾樣由你決定") }
        LifaIcon("chev", null, size = 18.dp, tint = p.ink3)
    }
}

/** 一整條走道：兩格一層，下面是木頭層板。 */
@Composable
private fun Shelf(
    list: List<ShopItemEntity>, empty: String, tone: Color, pins: Set<String>, ready: (ShopItemEntity) -> Boolean, cool: (ShopItemEntity) -> Boolean, inVault: (ShopItemEntity) -> Boolean, bells: Int,
    onLook: (ShopItemEntity) -> Unit, onPin: (ShopItemEntity) -> Unit, onEdit: (ShopItemEntity) -> Unit, onVersus: (ShopItemEntity) -> Unit, onBuy: (ShopItemEntity, Offset) -> Unit, head: @Composable () -> Unit = {}, foot: @Composable () -> Unit,
) {
    LazyVerticalGrid(GridCells.Adaptive(158.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp), horizontalArrangement = Arrangement.spacedBy(0.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item(key = "head", span = { GridItemSpan(maxLineSpan) }) { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { head() } }
        if (list.isEmpty()) item(key = "none", span = { GridItemSpan(maxLineSpan) }) { EmptyState(empty, icon = "bag") }
        items(list, key = { it.id }) { x -> Product(x, tone, x.id in pins, ready(x), cool(x), inVault(x), bells, { onLook(x) }, { onPin(x) }, { onEdit(x) }, { onVersus(x) }) { onBuy(x, it) } }
        item(key = "foot", span = { GridItemSpan(maxLineSpan) }) { foot() }
    }
}

@Composable
private fun Product(x: ShopItemEntity, tone: Color, pinned: Boolean, ready: Boolean, cool: Boolean, inVault: Boolean, bells: Int, onLook: () -> Unit, onPin: () -> Unit, onEdit: () -> Unit, onVersus: () -> Unit, onBuy: (Offset) -> Unit) {
    val p = LifaTheme.colors
    var at by remember { mutableStateOf(Offset.Zero) }
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val menu = listOf(QuickItem("打開看說明和存錢進度", "search", p.mint, onLook), QuickItem(if (pinned) "從願望拿下來" else "放進願望", "pin", p.star, onPin), QuickItem("跟另一樣比比看", "scale", p.ice, onVersus), QuickItem("改價錢或說明", "edit", p.leaf, onEdit))
    val q = rememberQuick(x.title, menu)
    Column(
        Modifier.fillMaxWidth().quickDraw(q).quickTouch(q).squish(source, 0.96f).clip(RoundedCornerShape(24.dp)).clickable(source, null, role = Role.Button, onClickLabel = "看這一樣", onClick = onLook)
            .semantics(mergeDescendants = true) { contentDescription = "${x.title}，${x.costBells} 鈴錢" + if (x.realMoneyTwd > 0) "，約 ${x.realMoneyTwd} 元" else "" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(116.dp).padding(horizontal = 8.dp).drawBehind {
            // 背後一塊軟軟的光
            drawCircle(tone.copy(alpha = 0.18f), size.height * 0.46f, Offset(size.width / 2, size.height * 0.46f))
        }, contentAlignment = Alignment.BottomCenter) {
            Goods(artOf(x), 98.dp, Modifier.onGloballyPositioned { at = it.positionInRoot() }.graphicsLayer { alpha = if (x.enabled) 1f else 0.4f })
            if (pinned) LifaIcon("pin", "在願望裡", Modifier.align(Alignment.TopEnd).padding(end = 6.dp, top = 4.dp), size = 22.dp)
            if (inVault) TagChip("冷靜中", Modifier.align(Alignment.TopStart).padding(start = 2.dp, top = 4.dp), icon = "hourglass", accent = p.ice)
        }
        // 層板
        Canvas(Modifier.fillMaxWidth().height(13.dp)) { drawRect(p.mix(p.wood, 0.62f)); drawRect(p.mix(p.wood, 0.85f), Offset(0f, size.height * 0.62f), Size(size.width, size.height * 0.38f)) }
        Text(x.title, style = MaterialTheme.typography.titleSmall, color = p.ink, textAlign = TextAlign.Center, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 8.dp).padding(top = 7.dp))
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Tag("bells", "%,d".format(x.costBells), p.star)
            if (x.realMoneyTwd > 0) Tag("wallet", "${x.realMoneyTwd}", p.wood) else Tag("leaf", "免費", p.leaf)
        }
        Spacer(Modifier.height(7.dp))
        when {
            inVault -> NookButton("等一下就好", onLook, Modifier.fillMaxWidth(0.88f), kind = ButtonKind.SOFT, small = true)
            ready -> NookButton(if (cool) "先冷靜" else "兌換", { onBuy(at) }, Modifier.fillMaxWidth(0.88f), icon = if (cool) "hourglass" else "gift", small = true)
            bells < x.costBells -> NookButton("差 %,d".format(x.costBells - bells), onLook, Modifier.fillMaxWidth(0.88f), kind = ButtonKind.SOFT, icon = "bells", small = true)
            else -> NookButton("看看", onLook, Modifier.fillMaxWidth(0.88f), kind = ButtonKind.SOFT, small = true)
        }
    }
}

/** 東西沿著一道弧線飛進提袋，越靠近越小，最後「咚」一下。 */
@Composable
private fun Flying(f: Fly, origin: Offset, bag: Offset, onDone: () -> Unit) {
    val t = remember { Animatable(0f) }
    val px = with(LocalDensity.current) { 98.dp.toPx() }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(620, easing = CubicBezierEasing(0.35f, 0f, 0.65f, 1f))); onDone() }
    val a = f.from - origin
    Goods(f.art, 98.dp, Modifier.graphicsLayer {
        val v = t.value; val b = bag - Offset(px / 2, px / 2)
        val mid = Offset((a.x + b.x) / 2, minOf(a.y, b.y) - 90.dp.toPx())
        val x = (1 - v) * (1 - v) * a.x + 2 * (1 - v) * v * mid.x + v * v * b.x; val y = (1 - v) * (1 - v) * a.y + 2 * (1 - v) * v * mid.y + v * v * b.y
        translationX = x; translationY = y; rotationZ = v * 200f
        val k = 1f + sin(v * PI.toFloat()) * 0.12f - v * 0.68f; scaleX = k; scaleY = k; alpha = if (v > 0.96f) 0f else 1f
    })
}

/** 商品頁：插畫、台中參考價、查價日期、對這週額度的影響，全部一頁看完。 */
@Composable
private fun ItemSheet(
    vm: LifaViewModel, x: ShopItemEntity, room: Int, used: Int, limit: Int, bells: Int, saved: Long, pinned: Boolean, ready: Boolean, cool: Boolean, inVault: Boolean,
    onPin: () -> Unit, onEdit: () -> Unit, onVersus: () -> Unit, onBuy: () -> Unit, onVault: () -> Unit, onGoal: () -> Unit, onClose: () -> Unit,
) {
    val p = LifaTheme.colors
    val a = aisleOf(x); val tone = hexColor(a.colorHex)
    val price = remember(x.title) { if (x.realMoneyTwd > 0) PriceBook.find(x.title) else null }
    val redeemed by vm.redemptions.collectAsStateWithLifecycle()
    val times = redeemed.count { it.title == x.title }
    TeaSheet(onClose) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().height(172.dp).clip(RoundedCornerShape(32.dp)).background(Brush.verticalGradient(listOf(p.mix(tone, 0.34f), p.mix(tone, 0.12f)))), contentAlignment = Alignment.Center) {
                val b = rememberLoop(-1f, 1f, 2600)
                Goods(artOf(x), 144.dp, Modifier.bobY(b, 4f), alive = true)
                Row(Modifier.align(Alignment.TopEnd).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconCircleButton("pin", if (pinned) "從願望拿下來" else "放進願望", onPin, size = 42.dp, background = if (pinned) p.star else p.surface)
                    IconCircleButton("edit", "編輯", onEdit, size = 42.dp)
                }
                TagChip(a.label, Modifier.align(Alignment.TopStart).padding(12.dp), icon = a.icon, accent = tone)
            }
            Text(x.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 14.dp))
            if (x.description.isNotBlank()) Text(x.description, style = MaterialTheme.typography.bodyLarge, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
            Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tag("bells", "%,d".format(x.costBells), p.star); if (x.costSeals > 0) Tag("seal", "${x.costSeals}", p.indigo); if (x.realMoneyTwd > 0) Tag("wallet", "NT\$${x.realMoneyTwd}", p.wood) else Tag("leaf", "不用花錢", p.leaf)
            }
            if (price != null) LifaCard(accent = p.star) {
                Text("台中大概多少", style = MaterialTheme.typography.titleMedium, color = p.ink)
                PriceRange(price.low, price.high, price.usual, x.realMoneyTwd, Modifier.padding(top = 10.dp))
                Hint(price.where, Modifier.padding(top = 6.dp))
                Hint(if (price.checked.isNotBlank()) "${price.source}（查價 ${price.checked}）" else "這個是估的，還沒查到公開的價目。買過之後改成真的數字，之後就準了。")
            }
            if (x.realMoneyTwd > 0) {
                Spacer(Modifier.height(10.dp))
                LifaCard {
                    Text(if (limit < 0) "這週不設上限" else if (x.realMoneyTwd <= room) "帶走之後，這週還剩 NT\$${room - x.realMoneyTwd}" else "這週剩 NT\$$room，這樣下週一再帶走剛好", style = MaterialTheme.typography.titleSmall, color = p.ink)
                    if (limit > 0) Box(Modifier.padding(top = 8.dp)) {
                        LifaProgressBar((used + x.realMoneyTwd).toFloat() / limit, color = p.mix(p.wood, 0.45f), height = 12.dp); LifaProgressBar(used.toFloat() / limit, color = p.leaf, height = 12.dp)
                    }
                    if (cool) Hint("暫存 ${x.coolingHours} 小時，屆時再檢查預算和想不想買。", Modifier.padding(top = 6.dp))
                }
            }
            if (x.requiresDepositTwd > 0) {
                Spacer(Modifier.height(10.dp))
                LifaCard(accent = p.leaf) { Text("存款 ${GameMath.formatNt(minOf(saved, x.requiresDepositTwd.toLong()))} / ${GameMath.formatNt(x.requiresDepositTwd.toLong())}", style = MaterialTheme.typography.titleSmall, color = p.ink); LifaProgressBar(saved.toFloat() / x.requiresDepositTwd, Modifier.padding(top = 8.dp), color = p.leaf) }
            }
            if (times > 0) Hint("以前換過 $times 次", Modifier.padding(top = 10.dp))
            Spacer(Modifier.height(14.dp))
            when {
                inVault -> NookButton("在冷靜箱裡等你", onVault, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "hourglass", big = true)
                ready -> NookButton(if (cool) "放進冷靜箱" else "兌換", onBuy, Modifier.fillMaxWidth(), kind = ButtonKind.STAR, icon = if (cool) "hourglass" else "gift", big = true)
                bells < x.costBells -> NookButton("還差 %,d ${Currency.bells}".format(x.costBells - bells), {}, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "bells", big = true, enabled = false)
                else -> NookButton("這週先不帶走", onClose, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, big = true)
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("比比看", onVersus, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "scale", small = true)
                if (x.realMoneyTwd >= 300) NookButton("變成大目標", onGoal, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "target", small = true)
            }
        }
    }
}

/** 價錢的範圍：淺色是便宜到貴，深色小旗是大家常花的，圓點是你寫的。 */
@Composable
private fun PriceRange(low: Int, high: Int, usual: Int, mine: Int, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    val lo = minOf(low, mine) * 0.9f; val hi = maxOf(high, mine) * 1.05f
    fun f(v: Int) = ((v - lo) / (hi - lo)).coerceIn(0f, 1f)
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(26.dp)) {
            val y = size.height * 0.6f; val r = 7.dp.toPx()
            drawLine(p.surface, Offset(r, y), Offset(size.width - r, y), 12.dp.toPx(), StrokeCap.Round)
            drawLine(p.mix(p.leaf, 0.7f), Offset(size.width * f(low) + r, y), Offset((size.width * f(high) - r).coerceAtLeast(size.width * f(low) + r), y), 12.dp.toPx(), StrokeCap.Round)
            drawCircle(p.surface, r * 1.35f, Offset((size.width * f(mine)).coerceIn(r * 1.4f, size.width - r * 1.4f), y)); drawCircle(p.coral, r, Offset((size.width * f(mine)).coerceIn(r * 1.4f, size.width - r * 1.4f), y))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("便宜 $low", style = MaterialTheme.typography.labelMedium, color = p.ink3); Text("常見 $usual", style = MaterialTheme.typography.labelLarge, color = p.ink); Text("貴一點 $high", style = MaterialTheme.typography.labelMedium, color = p.ink3)
        }
        if (abs(mine - usual) > usual * 0.15f) Hint("你寫的是 $mine（紅點）")
    }
}

/** 兩樣放在一起比 */
@Composable
private fun VersusSheet(x: ShopItemEntity, others: List<ShopItemEntity>, onLook: (ShopItemEntity) -> Unit, onClose: () -> Unit) {
    val p = LifaTheme.colors
    var y by remember { mutableStateOf<ShopItemEntity?>(null) }
    val near = remember(x, others) { others.sortedWith(compareBy({ if (aisleOf(it) == aisleOf(x)) 0 else 1 }, { abs(it.realMoneyTwd - x.realMoneyTwd) })).take(14) }
    TeaSheet(onClose) {
        Column(Modifier.fillMaxWidth()) {
            Text("放在一起看", style = MaterialTheme.typography.titleLarge, color = p.ink)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(x, y).forEach { i ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(28.dp)).background(p.surface).then(if (i != null) Modifier.clickable(role = Role.Button) { onLook(i) } else Modifier).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (i == null) { Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) { LifaIcon("plus", null, size = 34.dp, tint = p.ink3) }; Hint("從下面挑一樣") }
                        else {
                            Goods(artOf(i), 92.dp); Text(i.title, style = MaterialTheme.typography.titleSmall, color = p.ink, textAlign = TextAlign.Center, minLines = 2, maxLines = 3)
                            Spacer(Modifier.height(6.dp)); Tag("bells", "%,d".format(i.costBells), p.star); Spacer(Modifier.height(4.dp)); if (i.realMoneyTwd > 0) Tag("wallet", "NT\$${i.realMoneyTwd}", p.wood) else Tag("leaf", "免費", p.leaf)
                        }
                    }
                }
            }
            y?.let { b ->
                val d = b.realMoneyTwd - x.realMoneyTwd
                Text(if (d == 0) "花的錢一樣，挑現在比較想要的那個。" else "差 NT\$${abs(d)}。" + (if (d > 0) "先拿「${x.title}」，" else "先拿「${b.title}」，") + "省下來的可以存進罐子。", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 12.dp))
            }
            Row(Modifier.sideScroll().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                near.forEach { i -> Column(Modifier.width(96.dp).clip(RoundedCornerShape(22.dp)).background(if (i == y) p.mix(p.star, 0.4f) else p.surface2).clickable(role = Role.Button) { y = i }.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) { Goods(artOf(i), 58.dp); Text(i.title, style = MaterialTheme.typography.labelSmall, color = p.ink, maxLines = 2, minLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis) } }
            }
        }
    }
}

/** 把價錢換成台中現在的：一樣一樣勾，按錯可以復原。 */
@Composable
private fun PriceSheet(vm: LifaViewModel, list: List<ShopItemEntity>, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val on = remember { mutableStateMapOf<String, Boolean>().apply { list.forEach { put(it.id, PriceBook.better(it.title, it.realMoneyTwd)?.checked?.isNotBlank() == true) } } }
    TeaSheet(onClose) {
        Column(Modifier.fillMaxWidth()) {
            Text("換成台中的價錢", style = MaterialTheme.typography.titleLarge, color = p.ink)
            Hint("先勾好的是真的查到價目的。沒勾的是估的，你比較清楚的話就不用動。")
            list.forEach { x ->
                val q = PriceBook.better(x.title, x.realMoneyTwd) ?: return@forEach
                Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(20.dp)).background(if (on[x.id] == true) p.mix(p.leaf, 0.2f) else p.surface).clickable(role = Role.Checkbox) { on[x.id] = on[x.id] != true }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Goods(artOf(x), 46.dp); Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) { Text(x.title, style = MaterialTheme.typography.titleSmall, color = p.ink); Hint(if (q.checked.isNotBlank()) q.source else "估的・${q.where}") }
                    Text("${x.realMoneyTwd}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = Fredoka), color = p.ink3); Text(" → ", color = p.ink3); Text("${q.usual}", style = MaterialTheme.typography.titleMedium.copy(fontFamily = Fredoka), color = p.ink)
                    Spacer(Modifier.width(8.dp)); LifaIcon(if (on[x.id] == true) "check" else "plus", null, size = 22.dp, tint = if (on[x.id] == true) p.leaf else p.ink3)
                }
            }
            val n = on.count { it.value }
            NookButton(if (n == 0) "都先不換" else "換這 $n 樣", {
                val pick = list.filter { on[it.id] == true }
                if (pick.isNotEmpty()) vm.undoable("換好 ${pick.size} 樣的價錢了", "tag") { pick.forEach { x -> PriceBook.better(x.title, x.realMoneyTwd)?.let { q -> save(x.copy(realMoneyTwd = q.usual, costBells = if (x.costBells == x.realMoneyTwd * 3) q.usual * 3 else x.costBells)) } } }
                onClose()
            }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.STAR, big = true)
        }
    }
}
