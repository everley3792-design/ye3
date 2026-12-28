// File: app/src/main/java/app/everley/lifaos/ui/screens/island/RoomScreen.kt
package app.everley.lifaos.ui.screens.island

import kotlinx.coroutines.launch
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.LifaShape
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import app.everley.lifaos.data.content.IslandEvents
import app.everley.lifaos.data.content.RoomCatalog
import app.everley.lifaos.data.content.RoomDef
import app.everley.lifaos.data.content.RoomStyle
import app.everley.lifaos.ui.art.SvgArt
import kotlin.math.roundToInt

/** 我的小屋：用鈴錢（不是真的錢）把想要的房間佈置出來。拖曳擺放、翻面、隨時全額退回。 */
@Composable
fun RoomScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val items = vm.rows("roomItems") { it.roomItemDao().observeAll() }
    val player by vm.player.collectAsStateWithLifecycle()
    val face by vm.face.collectAsStateWithLifecycle()
    var edit by rememberSaveable { mutableStateOf(false) }
    var sel by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableStateOf("shop") }
    var cat by rememberSaveable { mutableStateOf("家具") }
    LaunchedEffect(Unit) { app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.DOOR); vm.exec { roomEnsure() } }
    val furniture = items.filter { RoomCatalog.item(it.defId) != null }
    val wall = items.firstOrNull { i -> i.placed && RoomCatalog.walls.any { it.id == i.defId } }?.let { RoomCatalog.style(it.defId) } ?: RoomCatalog.walls.first()
    val floor = items.firstOrNull { i -> i.placed && RoomCatalog.floors.any { it.id == i.defId } }?.let { RoomCatalog.style(it.defId) } ?: RoomCatalog.floors.first()
    val chosen = furniture.firstOrNull { it.id == sel && it.placed }
    val stored = furniture.filter { !it.placed }
    val stuck = items.filter { it.defId.startsWith("stk:") && it.placed }
    val chosenSticker = stuck.firstOrNull { it.id == sel }
    val meta = vm.rows("rec_meta") { it.recordDao().observeKind("meta") }.firstOrNull { it.id == ROOM_META }
    val mood = vm.rows("moodStickers") { it.moodStickerDao().observeAll() }.firstOrNull { it.id == TimeUtil.todayKey() }?.sticker.orEmpty()
    val season = meta?.d("season").orEmpty().let { if (it.isBlank() || it == "auto") TimeUtil.seasonOf().id else it }
    val weather = roomWeather(meta?.d("weather").orEmpty(), mood, season)
    val wishes = vm.rows("rec_wish") { it.recordDao().observeKind(Rec.WISH) }
    var wish by remember { mutableStateOf<RecordEntity?>(null) }
    var pickSticker by remember { mutableStateOf(false) }

    ScreenList {
        item {
            RoomStage(wall, floor, furniture.filter { it.placed }, edit, sel, onSelect = { sel = it }, onMove = { it0, x, y -> if (it0.id == "her") vm.exec { roomSet("hx" to x.toString(), "hy" to y.toString()) } else vm.save(it0.copy(x = x, y = y)) },
                stuck = stuck, window = meta?.d("win") != "0", weather = weather, season = season, her = meta?.d("her").orEmpty().ifBlank { "1" }.let { it != "0" && (edit || herHere(it)) }, herPic = meta?.d("herPic").orEmpty(),
                herAt = Offset(meta?.d("hx")?.toFloatOrNull() ?: 0.52f, meta?.d("hy")?.toFloatOrNull() ?: 0.69f))
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("${face.nickname} 的小屋", style = MaterialTheme.typography.titleLarge, color = p.ink)
                    Hint(if (edit) "拖曳移動，點一下選起來" else "擺了 ${furniture.count { it.placed }} 件・收藏 ${furniture.map { it.defId }.distinct().size}/${RoomCatalog.items.size} 種")
                }
                NookButton(if (edit) "佈置好了" else "開始佈置", { edit = !edit; sel = "" }, kind = if (edit) ButtonKind.LEAF else ButtonKind.PRIMARY, icon = if (edit) "check" else "edit")
            }
        }
        if (edit && chosen != null) item(key = "tools") {
            val def = RoomCatalog.item(chosen.defId)
            LifaCard(accent = p.star, padding = PaddingValues(12.dp)) {
                Text(def?.name.orEmpty(), style = MaterialTheme.typography.titleMedium, color = p.ink)
                def?.let { Hint(it.desc) }
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NookButton("翻面", { vm.save(chosen.copy(flip = !chosen.flip)) }, kind = ButtonKind.SOFT, icon = "refresh", small = true)
                    NookButton("收起來", { vm.save(chosen.copy(placed = false)); sel = "" }, kind = ButtonKind.SOFT, icon = "chest", small = true)
                    NookButton("現實裡也想要", { wish = wishes.firstOrNull { it.refId == chosen.defId } ?: RecordEntity(TimeUtil.newId("wi"), Rec.WISH, title = def?.name.orEmpty(), refId = chosen.defId) }, kind = ButtonKind.SAKURA, icon = "heart", small = true)
                    if ((def?.price ?: 0) > 0 && chosen.id !in STARTER) NookButton("全額退回", { val id = chosen.id; sel = ""; vm.exec { val n = returnRoomItem(id); if (n > 0) LifaMessenger.banner("退回 $n ${Currency.bells}，沒有扣任何手續費", "家具店", "bells") } }, kind = ButtonKind.GHOST, icon = "back", small = true)
                }
            }
        }
        if (edit && chosenSticker != null) item(key = "sttools") {
            LifaCard(accent = p.sakura, padding = PaddingValues(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StickerArt(chosenSticker.defId.removePrefix("stk:"), 48.dp)
                    Text("牆上的貼紙", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                    NookButton("翻面", { vm.save(chosenSticker.copy(flip = !chosenSticker.flip)) }, kind = ButtonKind.SOFT, small = true)
                    NookButton("撕下來", { vm.exec { delete(chosenSticker) }; sel = "" }, kind = ButtonKind.GHOST, icon = "x", small = true)
                }
            }
        }
        if (edit) item(key = "addsticker") { NookButton("貼一張貼紙", { pickSticker = true }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "sticker") }
        if (stored.isNotEmpty()) item(key = "stored") {
            Column {
                Hint("收納箱（點一下放回房間）", Modifier.padding(start = 4.dp, bottom = 6.dp))
                Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    stored.forEach { s -> RoomCatalog.item(s.defId)?.let { d ->
                        Box(Modifier.size(72.dp).clip(RoundedCornerShape(20.dp)).background(p.surface).clickable(role = Role.Button) { vm.save(s.copy(placed = true)); SoundFx.play(Cue.DROP) }.padding(8.dp), contentAlignment = Alignment.Center) { SvgArt(d.svg, Modifier.fillMaxSize(), description = d.name, animated = false) }
                    } }
                }
            }
        }
        item { SegTabs(listOf(ChipOption("shop", "家具", "sofa"), ChipOption("style", "牆面", "image"), ChipOption("view", "窗外", "window"), ChipOption("wish", "想要", "heart")), tab, { tab = it }, Modifier.padding(top = 6.dp)) }
        if (tab == "view") item(key = "view") { WindowSettings(vm, meta) }
        else if (tab == "wish") item(key = "wish") { WishList(scope, wishes) { wish = it } }
        else if (tab == "shop") {
            item { ChoiceChipRow(RoomCatalog.cats.map { ChipOption(it, it) }, cat, { cat = it }) }
            RoomCatalog.items.filter { it.cat == cat }.chunked(3).forEach { row ->
                item(key = "shop_" + row.first().id) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { d -> ShopTile(d, furniture.count { it.defId == d.id }, player.bells, Modifier.weight(1f)) { buy(vm, d) } }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            item { Hint("這裡只收${Currency.bells}，不會碰到你真的錢包。買錯了隨時全額退回。") }
        } else {
            listOf("壁紙" to RoomCatalog.walls, "地板" to RoomCatalog.floors).forEach { (name, list) ->
                item(key = "st_$name") { SectionHeader(name) }
                list.forEach { s ->
                    item(key = s.id) {
                        val own = items.any { it.defId == s.id }
                        val on = s.id == wall.id || s.id == floor.id
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Canvas(Modifier.size(60.dp).clip(RoundedCornerShape(18.dp))) { drawPattern(s, Offset.Zero, size, 0.45f) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) { Text(s.name, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(s.desc) }
                            when {
                                on -> TagChip("使用中", icon = "check", accent = p.leaf)
                                own || s.price == 0 -> NookButton("換上", { vm.exec { if (own) useRoomStyle(s.id) else buyRoomItem(s.id) } }, kind = ButtonKind.SOFT, small = true)
                                else -> NookButton("${s.price}", { LifaMessenger.ask("把「${s.name}」貼上去？要 ${s.price} ${Currency.bells}。", listOf("就決定是它", "再看看"), who = "家具店") { k -> if (k == 0) vm.exec { val r = buyRoomItem(s.id); if (r > 0) LifaMessenger.banner("${Currency.bells}還差 $r", "家具店", "bells") else SoundFx.play(Cue.COIN_OUT) } } }, kind = ButtonKind.STAR, icon = "bells", small = true)
                            }
                        }
                    }
                }
            }
        }
    }
    RoomExtras(vm, wish, wishes.any { it.id == wish?.id }, { wish = null }, pickSticker, { pickSticker = false })
}

@Composable
private fun RoomExtras(vm: LifaViewModel, wish: RecordEntity?, known: Boolean, onWishClose: () -> Unit, pickSticker: Boolean, onStickerClose: () -> Unit) {
    if (wish != null) WishEditor(vm, wish, !known, onWishClose)
    if (pickSticker) {
        val mine = vm.rows("rec_sticker") { it.recordDao().observeKind(Rec.STICKER) }
        app.everley.lifaos.ui.screens.tea.TeaSheet(onStickerClose) {
            Text("貼在牆上", style = MaterialTheme.typography.titleLarge, color = LifaTheme.colors.ink, modifier = Modifier.padding(bottom = 10.dp))
            StickerPicker(mine.map { it.refId }, rows = 340.dp) { s -> vm.exec { stickRoom(s) }; onStickerClose() }
        }
    }
}

private val STARTER = setOf("ri_bed", "ri_lamp", "ri_plant")

private fun buy(vm: LifaViewModel, d: RoomDef) {
    if (d.cat == "節日") {
        val ev = IslandEvents.all.firstOrNull { it.giftId == d.id }
        LifaMessenger.banner(if (ev == null) "在季節通行證「雪夜茶會」那一段等你" else "「${ev.name}」期間做完三件小事就會收到，紀念屋也能補玩", d.name, "gift")
        return
    }
    LifaMessenger.ask("要把「${d.name}」帶回家嗎？\n${d.desc}\n${d.price} ${Currency.bells}", listOf("帶回家", "再看看"), who = "家具店") { k ->
        if (k == 0) vm.exec {
            val r = buyRoomItem(d.id)
            if (r > 0) LifaMessenger.banner("${Currency.bells}還差 $r，再蓋幾個章就到了", "家具店", "bells") else { SoundFx.play(Cue.COIN_OUT); LifaMessenger.banner("${d.name}搬進來了，拖一拖放到喜歡的位置", "家具店", "sofa") }
        }
    }
}

@Composable
private fun ShopTile(d: RoomDef, owned: Int, bells: Int, modifier: Modifier, onClick: () -> Unit) {
    val p = LifaTheme.colors
    val festive = d.cat == "節日"
    val feedback = rememberTapFeedback()
    Column(modifier.clip(RoundedCornerShape(24.dp)).background(if (owned > 0) p.mix(p.leaf, 0.12f) else p.surface).clickable(role = Role.Button) { feedback(); onClick() }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        SvgArt(d.svg, Modifier.fillMaxWidth().height(74.dp).graphicsLayer { alpha = if (festive && owned == 0) 0.3f else 1f }, description = d.name, animated = false)
        Text(d.name, style = MaterialTheme.typography.labelMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        if (festive) Hint(if (owned > 0) "已擁有" else if (d.id.startsWith("rm12_")) "通行證" else "活動限定") else Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("bells", null, size = 14.dp, tint = p.orange)
            Text(" ${d.price}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = Fredoka), color = if (bells >= d.price) p.ink else p.ink3)
            if (owned > 0) Text("　有 $owned", style = MaterialTheme.typography.labelSmall, color = p.inkOf(p.leaf))
        }
    }
}

private const val WALL_SHARE = 0.60f
private const val HER_W = 0.26f

@Composable
private fun RoomStage(
    wall: RoomStyle, floor: RoomStyle, placed: List<RoomItemEntity>, edit: Boolean, sel: String, onSelect: (String) -> Unit, onMove: (RoomItemEntity, Double, Double) -> Unit,
    stuck: List<RoomItemEntity>, window: Boolean, weather: String, season: String, her: Boolean, herPic: String, herAt: Offset,
) {
    val p = LifaTheme.colors
    val night = remember { java.time.LocalTime.now().hour.let { it >= 18 || it < 6 } }
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(0.96f).clip(RoundedCornerShape(34.dp)).then(if (edit) Modifier.border(4.dp, p.sel, RoundedCornerShape(34.dp)) else Modifier).then(if (edit) Modifier.pointerInput(Unit) { detectTapGestures { onSelect("") } } else Modifier)) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val density = androidx.compose.ui.platform.LocalDensity.current
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height * WALL_SHARE
            drawPattern(wall, Offset.Zero, Size(size.width, y))
            drawPattern(floor, Offset(0f, y), Size(size.width, size.height - y))
            drawRect(Color.White.copy(alpha = 0.85f), Offset(0f, y - 9.dp.toPx()), Size(size.width, 9.dp.toPx()))
            drawRect(Color.Black.copy(alpha = 0.06f), Offset(0f, y), Size(size.width, 7.dp.toPx()))
            if (night) drawRect(Color(0xFF1B2050).copy(alpha = 0.30f))
        }
        if (window) BigWindow(weather, season, hexColor(wall.accent).let { androidx.compose.ui.graphics.lerp(it, Color.White, 0.25f) }, Modifier.offset { IntOffset((w * 0.25f).roundToInt(), (h * 0.07f).roundToInt()) }.size(with(density) { (w * 0.50f).toDp() }, with(density) { (h * 0.40f).toDp() }))
        if (app.everley.lifaos.ui.art.Dress.on(androidx.compose.ui.platform.LocalContext.current)) app.everley.lifaos.ui.art.Garland(Modifier.fillMaxWidth().height(with(density) { (h * 0.13f).toDp() }), n = 11, night = night)
        stuck.sortedBy { it.z }.forEach { it0 -> key(it0.id) { Piece(it0, 0.15f, 1f, w, h, edit, sel == it0.id, onSelect, onMove) { StickerArt(it0.defId.removePrefix("stk:"), with(density) { (w * 0.15f).toDp() }) } } }
        // 牆上的先畫，地毯墊底，其餘越靠前面越後畫；晚上燈最後畫，看起來就在發光
        val order = placed.sortedWith(compareBy<RoomItemEntity> { i -> val d = RoomCatalog.item(i.defId); when { d?.id == "rm_rug" -> 0; d?.cat == "牆面" -> 1; else -> 2 } }.thenBy { it.y }.thenBy { it.z })
        val lights = if (night) order.filter { RoomCatalog.item(it.defId)?.cat == "燈光" } else emptyList()
        val list = order - lights.toSet() + lights
        val (back, front) = list.partition { i -> val d = RoomCatalog.item(i.defId); d?.id == "rm_rug" || d?.cat == "牆面" || i.y < 0.70 }
        @Composable fun draw(l: List<RoomItemEntity>) = l.forEach { it0 ->
            val d = RoomCatalog.item(it0.defId) ?: return@forEach
            key(it0.id) { Piece(it0, d.width, d.aspect, w, h, edit, sel == it0.id, onSelect, onMove) { SvgArt(d.svg, Modifier.fillMaxSize(), description = d.name, animated = !edit && "class=" in d.body) } }
        }
        draw(back)
        if (her && edit) Piece(RoomItemEntity("her", "her", true, herAt.x.toDouble(), herAt.y.toDouble()), HER_W, 0.958f, w, h, edit, sel == "her", onSelect, onMove) { Pic(herPic.ifBlank { "art:school/sit" }, Modifier.fillMaxSize(), edge = 480, contentScale = androidx.compose.ui.layout.ContentScale.Fit, description = "霖蘅", background = Color.Transparent) }
        else if (her) HerAtWindow(herPic, weather, season, true, Modifier.offset { IntOffset((herAt.x * w - w * HER_W / 2).roundToInt(), (herAt.y * h - w * HER_W / 0.958f).roundToInt()) }.size(with(density) { (w * HER_W).toDp() }, with(density) { (w * HER_W / 0.958f).toDp() }))
        draw(front)
    }
}

@Composable
private fun Piece(it0: RoomItemEntity, width: Float, aspect: Float, w: Float, h: Float, edit: Boolean, selected: Boolean, onSelect: (String) -> Unit, onMove: (RoomItemEntity, Double, Double) -> Unit, art: @Composable () -> Unit) {
    val p = LifaTheme.colors
    val density = androidx.compose.ui.platform.LocalDensity.current
    val pw = width * w
    val ph = pw / aspect
    var pos by remember(it0.id, it0.x, it0.y) { mutableStateOf(Offset(it0.x.toFloat(), it0.y.toFloat())) }
    var dragging by remember { mutableStateOf(false) }
    val latest by rememberUpdatedState(it0)
    val hop = remember { androidx.compose.animation.core.Animatable(0f) }; val co = androidx.compose.runtime.rememberCoroutineScope()
    Box(
        Modifier
            .offset { IntOffset((pos.x * w - pw / 2).roundToInt(), (pos.y * h - ph).roundToInt()) }
            .size(with(density) { pw.toDp() }, with(density) { ph.toDp() })
            .graphicsLayer { scaleX = if (it0.flip) -1f else 1f; val s = if (dragging) 1.08f else 1f; scaleX *= s * (1f + hop.value * 0.06f); scaleY = s * (1f - hop.value * 0.05f); translationY = -hop.value * 9f }
            .then(if (selected) Modifier.border(3.dp, p.sel, RoundedCornerShape(12.dp)) else Modifier)
            .then(
                if (edit) Modifier.pointerInput(it0.id, w, h) {
                    detectDragGestures(
                        onDragStart = { dragging = true; onSelect(latest.id) },
                        onDragEnd = { dragging = false; onMove(latest, pos.x.toDouble(), pos.y.toDouble()) },
                        onDragCancel = { dragging = false },
                    ) { change, amt ->
                        change.consume()
                        val dx = if (latest.flip) -amt.x else amt.x
                        pos = Offset((pos.x + dx / w).coerceIn(0.04f, 0.96f), (pos.y + amt.y / h).coerceIn(ph / h * 0.7f, 1.0f))
                    }
                }.pointerInput(it0.id) { detectTapGestures { onSelect(latest.id) } } else Modifier.pointerInput(it0.id) { detectTapGestures { SoundFx.play(if (latest.id.contains("lamp")) Cue.LAMP_ON else if (latest.id.contains("plant") || latest.id.contains("flower")) Cue.SPRINKLE else Cue.DROP, gain = 0.6f); co.launch { hop.snapTo(1f); hop.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.28f, stiffness = 420f)) } } },
            ),
    ) { art() }
}

/** 壁紙與地板的花紋。k 是縮放（預覽小圖用）。 */
private fun DrawScope.drawPattern(s: RoomStyle, at: Offset, sz: Size, k: Float = 1f) {
    val base = hexColor(s.base)
    val c = hexColor(s.accent)
    drawRect(base, at, sz)
    val u = 34.dp.toPx() * k.coerceAtLeast(0.55f)
    val right = at.x + sz.width
    val bottom = at.y + sz.height
    clipRect(at.x, at.y, right, bottom) {
        when (s.pattern) {
            "stripe" -> { var x = at.x; while (x < right) { drawRect(c, Offset(x, at.y), Size(u * 0.5f, sz.height)); x += u } }
            "plank" -> { var y = at.y; var r = 0; while (y < bottom) { drawLine(c, Offset(at.x, y), Offset(right, y), 2.5.dp.toPx()); var x = at.x + if (r % 2 == 0) u * 1.6f else u * 3f; while (x < right) { drawLine(c, Offset(x, y), Offset(x, y + u * 0.8f), 2.5.dp.toPx()); x += u * 3.4f }; y += u * 0.8f; r++ } }
            "tile" -> { var y = at.y; var r = 0; while (y < bottom) { var x = at.x + if (r % 2 == 0) 0f else u; while (x < right) { drawRect(c, Offset(x, y), Size(u, u)); x += u * 2 }; y += u; r++ } }
            "panel" -> { var x = at.x + u * 0.3f; while (x < right) { drawRoundRect(c, Offset(x, at.y + u * 0.4f), Size(u * 1.8f, sz.height - u * 0.8f), CornerRadius(10f), style = Stroke(3.dp.toPx())); x += u * 2.2f } }
            "diamond" -> { var y = at.y; var r = 0; while (y < bottom + u) { var x = at.x + if (r % 2 == 0) 0f else u; while (x < right + u) { val pth = Path().apply { moveTo(x, y - u * 0.4f); lineTo(x + u * 0.4f, y); lineTo(x, y + u * 0.4f); lineTo(x - u * 0.4f, y); close() }; drawPath(pth, c); x += u * 2 }; y += u * 0.8f; r++ } }
            "wave" -> { var y = at.y + u * 0.5f; while (y < bottom + u) { val pth = Path().apply { moveTo(at.x, y); var x = at.x; while (x < right) { quadraticTo(x + u * 0.5f, y - u * 0.45f, x + u, y); quadraticTo(x + u * 1.5f, y + u * 0.45f, x + u * 2, y); x += u * 2 } }; drawPath(pth, c, style = Stroke(3.dp.toPx())); y += u } }
            "tree" -> { var x = at.x + u * 0.5f; var i = 0; while (x < right + u) { val hh = u * (2.2f + (i % 3) * 0.7f); val pth = Path().apply { moveTo(x, bottom - hh); lineTo(x + u * 0.7f, bottom); lineTo(x - u * 0.7f, bottom); close() }; drawPath(pth, c); x += u * 1.1f; i++ } }
            else -> {
                var y = at.y + u * 0.5f; var r = 0
                while (y < bottom) {
                    var x = at.x + if (r % 2 == 0) u * 0.5f else u * 1.1f
                    while (x < right) {
                        val o = Offset(x, y)
                        when (s.pattern) {
                            "cloud" -> if ((r + (x / u).toInt()) % 3 == 0) { drawCircle(c, u * 0.22f, o); drawCircle(c, u * 0.17f, o + Offset(u * 0.24f, u * 0.05f)); drawCircle(c, u * 0.15f, o - Offset(u * 0.24f, -u * 0.06f)) }
                            "star" -> { drawCircle(c, if ((r + (x / u).toInt()) % 3 == 0) u * 0.08f else u * 0.04f, o) }
                            "flower" -> { for (a in 0 until 5) { val t = Math.toRadians(a * 72.0); drawCircle(c, u * 0.08f, o + Offset((kotlin.math.cos(t) * u * 0.11f).toFloat(), (kotlin.math.sin(t) * u * 0.11f).toFloat())) }; drawCircle(Color.White, u * 0.05f, o) }
                            else -> drawCircle(c, u * 0.08f, o)
                        }
                        x += u * 1.2f
                    }
                    y += u * 0.8f; r++
                }
            }
        }
    }
}
