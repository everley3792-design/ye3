// File: app/src/main/java/app/everley/lifaos/ui/screens/growth/FieldDex.kt
package app.everley.lifaos.ui.screens.growth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.IslandEvents
import app.everley.lifaos.data.content.RoomCatalog
import app.everley.lifaos.data.content.StickerBook
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.flags
import app.everley.lifaos.data.repository.replayEvent
import app.everley.lifaos.data.repository.seeDex
import app.everley.lifaos.data.repository.setMoodSticker
import app.everley.lifaos.data.repository.stickRoom
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.RewardPopup
import app.everley.lifaos.ui.art.SvgArt
import app.everley.lifaos.ui.components.AddTile
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.ui.components.StickerArt
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.rememberPhotoPick
import app.everley.lifaos.ui.components.rememberPic
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.screens.tea.TextEditSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

data class FieldBook(val id: String, val name: String, val icon: String, val colorHex: String, val hint: String)

val FIELD_BOOKS = listOf(
    FieldBook("bird", "鳥", "bird", "#7CC97E", "聽到叫聲也算看見"), FieldBook("feather", "羽毛", "feather", "#8FB4D9", "看完放回原位"),
    FieldBook("leaf", "葉子", "leaf", "#6CC97A", "掉在地上的那種最好"), FieldBook("tea", "茶", "teacup", "#D9A058", "喝過、聞過都算"), FieldBook("sky", "天氣", "cloud", "#7FC0E6", "從窗戶看就可以"),
)

/** 某些東西只有某幾個月比較容易遇到（只影響「今天可能看得到」的建議）。 */
private val MONTHS = mapOf(
    "s04" to 5..9, "s18" to 6..9, "b07" to 3..8, "b08" to 3..10, "l09" to 5..8, "l10" to 3..4, "l11" to 3..4, "l14" to 9..11, "l06" to 9..11,
)
private val WINTER = setOf("s16", "s17", "l04", "l05", "l13")

/** 圖鑑：五本手札、貼紙簿、遊戲收藏、紀念屋。 */
@Composable
fun DexScreen(scope: AppScope) {
    val vm = scope.vm
    val first = scope.sub.substringBefore('/'); val wiki = first.startsWith("w:") || first.startsWith("v:") || first in setOf("herbs", "walk", "game", "mix", "table", "notes")
    var tab by rememberSaveable(scope.sub) { mutableStateOf(if (first in setOf("stickers", "events", "items", "field")) first else if (FIELD_BOOKS.any { it.id == first }) "field" else "wiki") }
    var book by rememberSaveable(scope.sub) { mutableStateOf(if (FIELD_BOOKS.any { it.id == first }) first else "") }
    val all = vm.rows("rec_dex") { it.recordDao().observeKind(Rec.DEX) }
    val tabs: @Composable () -> Unit = { SegTabs(listOf(ChipOption("wiki", "百科", "book"), ChipOption("field", "手札", "feather"), ChipOption("stickers", "貼紙", "sticker"), ChipOption("items", "收藏", "gacha"), ChipOption("events", "紀念屋", "home")), tab, { tab = it }) }
    val b = FIELD_BOOKS.firstOrNull { it.id == book }
    when {
        b != null -> BookPage(scope, b, all.filter { it.refId == b.id }) { book = "" }
        tab == "wiki" -> WikiPage(scope, tabs, if (wiki) scope.sub else "")
        tab == "stickers" -> StickerPage(scope, tabs)
        tab == "events" -> EventHall(scope, tabs)
        tab == "items" -> DexCollection(scope, tabs)
        else -> Shelf(scope, tabs, all) { book = it }
    }
}

/** 手札的插畫。還沒看見的只有影子。 */
@Composable
fun DexArt(r: RecordEntity, size: Dp, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    val seen = r.state == "seen"
    val art = r.d("art")
    val uri = if (art.isNotBlank()) "art:dex/$art" else r.images.lastOrNull().orEmpty()
    if (uri.isBlank()) { Box(modifier.size(size), contentAlignment = Alignment.Center) { LifaIcon(r.tag.ifBlank { "leaf" }, null, size = size * 0.6f, tint = if (seen) p.ink else p.ink3) }; return }
    val img = rememberPic(uri, if (size > 120.dp) 480 else 220)
    Box(modifier.size(size).then(if (art.isBlank()) Modifier.clip(RoundedCornerShape(size * 0.22f)) else Modifier)) {
        // 天氣是整張圓角小圖，塗成影子會變一塊方塊，所以改成淡淡的灰階
        val whole = art.startsWith("s") && art.drop(1).all { it.isDigit() }
        if (img != null) Image(
            img, app.everley.lifaos.ui.i18n.Lang.t(r.title), Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = if (!seen && whole) 0.4f else 1f,
            colorFilter = when { seen -> null; whole -> ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0.08f) }); else -> ColorFilter.tint(p.mix(p.ink, 0.22f)) },
        )
    }
}

@Composable
private fun Shelf(scope: AppScope, tabs: @Composable () -> Unit, all: List<RecordEntity>, onOpen: (String) -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    var pick by remember { mutableStateOf<String?>(null) }
    val today = TimeUtil.todayKey()
    val month = TimeUtil.today().monthValue
    val hints = remember(all.size, today) {
        val rnd = kotlin.random.Random(today.hashCode())
        fun ok(r: RecordEntity): Boolean { val a = r.d("art"); return MONTHS[a]?.let { month in it } ?: if (a in WINTER) month in setOf(11, 12, 1, 2) else true }
        listOf("sky", if (rnd.nextBoolean()) "bird" else "leaf", "tea").mapNotNull { bk -> val l = all.filter { it.refId == bk && ok(it) }; l.filter { it.state != "seen" }.ifEmpty { l }.randomOrNull(rnd)?.id }
    }
    ScreenList {
        item { tabs() }
        item(key = "today") {
            LifaCard(accent = p.leaf) {
                Text("今天可能看得到", style = MaterialTheme.typography.titleLarge, color = p.ink)
                Hint("沒出門也可以，窗外和杯子裡都有。看到別的東西也能直接收。")
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    hints.mapNotNull { id -> all.firstOrNull { it.id == id } }.forEach { r -> DexCell(r, Modifier.weight(1f)) { pick = r.id } }
                }
            }
        }
        FIELD_BOOKS.forEach { b ->
            item(key = "book_" + b.id) {
                val list = all.filter { it.refId == b.id }
                val n = list.count { it.state == "seen" }
                val c = hexColor(b.colorHex)
                LifaCard(accent = c, onClick = { SoundFx.play(Cue.PAGE); onOpen(b.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(58.dp, 72.dp).clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 20.dp, bottomEnd = 20.dp)).background(p.mix(c, 0.55f)), contentAlignment = Alignment.Center) {
                            Box(Modifier.align(Alignment.CenterStart).size(8.dp, 72.dp).background(p.ink.copy(alpha = 0.10f)))
                            LifaIcon(b.icon, null, size = 34.dp)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${b.name}的手札", style = MaterialTheme.typography.titleLarge, color = p.ink)
                            Hint(b.hint)
                            LifaProgressBar(if (list.isEmpty()) 0f else n.toFloat() / list.size, Modifier.padding(top = 6.dp), color = c, height = 8.dp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text("$n/${list.size}", style = MaterialTheme.typography.titleMedium, color = p.ink2)
                    }
                }
            }
        }
        item { Hint("收進手札的每一樣，都會多一張貼紙，還有霖蘅寫的一行觀察。", Modifier.padding(horizontal = 6.dp)) }
    }
    pick?.let { id -> all.firstOrNull { it.id == id }?.let { EntrySheet(vm, it) { pick = null } } }
}

@Composable
private fun DexCell(r: RecordEntity, modifier: Modifier, onClick: () -> Unit) {
    val p = LifaTheme.colors
    val seen = r.state == "seen"
    Column(
        modifier.clip(RoundedCornerShape(24.dp)).background(if (seen) p.mix(hexColor(r.d("color").ifBlank { "#CDEBE4" }), 0.22f) else p.surface2).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DexArt(r, 78.dp)
        Text(r.title, style = MaterialTheme.typography.labelLarge, color = if (seen) p.ink else p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun BookPage(scope: AppScope, b: FieldBook, list: List<RecordEntity>, onBack: () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    BackHandler { onBack() }
    var pick by remember { mutableStateOf<String?>(null) }
    var add by remember { mutableStateOf(false) }
    val n = list.count { it.state == "seen" }
    ScreenList {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconCircleButton("back", "回到書架", onBack)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("${b.name}的手札", style = MaterialTheme.typography.headlineSmall, color = p.ink)
                    Hint("收了 $n 種。還有 ${list.size - n} 種影子在等，不急。")
                }
            }
        }
        list.chunked(3).forEach { row ->
            item(key = row.first().id) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { r -> DexCell(r, Modifier.weight(1f)) { pick = r.id } }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        item { AddTile("加一種自己看到的", { add = true }) }
    }
    pick?.let { id -> list.firstOrNull { it.id == id }?.let { EntrySheet(vm, it) { pick = null } } }
    if (add) EntryEditor(vm, RecordEntity(TimeUtil.newId("dex_u"), Rec.DEX, refId = b.id, tag = b.icon, sortOrder = 900 + list.size, data = mapOf("mine" to "1", "color" to b.colorHex)), true) { add = false }
}

private val HOW = listOf("窗邊", "外面", "家裡", "照片或影片", "夢裡")

/** 一種東西的那一頁：還沒看見時是圖鑑說明，看見之後多出霖蘅的一行字和你的照片。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EntrySheet(vm: LifaViewModel, r: RecordEntity, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val seen = r.state == "seen"
    var how by rememberSaveable(r.id) { mutableStateOf(r.d("how").ifBlank { HOW[0] }) }
    var edit by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf(false) }
    val pick = rememberPhotoPick { ref -> vm.save(r.copy(images = listOf(ref) + r.images), r.title) }
    if (edit) { EntryEditor(vm, r, false) { edit = false; onClose() }; return }
    if (note) { TextEditSheet("在旁邊寫一句", r.d("note"), "寫好了", { note = false }) { t -> vm.save(r.with("note" to t.trim()), r.title); note = false }; return }
    TeaSheet(onClose) {
        Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(216.dp).clip(RoundedCornerShape(48.dp)).background(p.mix(hexColor(r.d("color").ifBlank { "#CDEBE4" }), 0.20f)), contentAlignment = Alignment.Center) { DexArt(r, 190.dp) }
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(r.title, style = MaterialTheme.typography.headlineSmall, color = p.ink)
                IconCircleButton("edit", "編輯", { edit = true }, size = 38.dp)
            }
            if (r.body.isNotBlank()) Text(r.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, textAlign = TextAlign.Center)
            if (r.d("where").isNotBlank()) TagChip(r.d("where"), Modifier.padding(top = 8.dp), icon = "pin", accent = p.leaf)
            if (!seen) {
                Text("在哪裡看到的？", style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) { HOW.forEach { h -> app.everley.lifaos.ui.components.Chip(h, how == h, { how = h }) } }
                NookButton("我看到了", {
                    val h = how
                    vm.exec { seeDex(r.id, h)?.let { g -> SoundFx.play(Cue.FANFARE); vm.popup(RewardPopup("${r.title}，收進手札了", r.d("line").let { if (it.isBlank()) "" else "霖蘅寫了一行：$it" }, "stk:dex:${r.d("art")}".takeIf { r.d("art").isNotBlank() } ?: r.tag.ifBlank { "leaf" }, r.d("color").ifBlank { "#6CC97A" }, g, "五本手札")) } }
                    onClose()
                }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "check", big = true, cue = Cue.STAMP)
            } else {
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TagChip("第一次 ${TimeUtil.friendly(r.at)}", icon = "calendar", accent = p.star)
                    TagChip("${r.num.toInt()} 次", icon = "eye")
                    if (r.d("how").isNotBlank()) TagChip(r.d("how"))
                }
                if (r.d("line").isNotBlank()) Row(Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(24.dp)).background(p.mix(hexColor("#7CCABB"), 0.20f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon("fan", null, size = 30.dp)
                    Spacer(Modifier.width(10.dp))
                    Column { Text("霖蘅的觀察", style = MaterialTheme.typography.labelMedium, color = p.ink2); Text(r.d("line"), style = MaterialTheme.typography.bodyLarge, color = p.ink) }
                }
                if (r.d("note").isNotBlank()) Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(24.dp)).background(p.surface).clickable { note = true }.padding(14.dp)) { Text(r.d("note"), style = MaterialTheme.typography.bodyLarge, color = p.ink) }
                if (r.images.isNotEmpty()) FlowRow(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    r.images.forEachIndexed { i, img -> Pic(img, Modifier.size(96.dp).rotate(if (i % 2 == 0) -2f else 2f).clip(RoundedCornerShape(16.dp)), edge = 480, description = "你拍的") }
                }
                NookButton("又看到一次", { vm.act(r.title, r.tag.ifBlank { "leaf" }) { seeDex(r.id, "") }; onClose() }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "eye")
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("放照片", { pick() }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "camera")
                    NookButton(if (r.d("note").isBlank()) "寫一句" else "改那一句", { note = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "edit")
                }
            }
        }
    }
}

@Composable
private fun EntryEditor(vm: LifaViewModel, r: RecordEntity, isNew: Boolean, onClose: () -> Unit) {
    CrudSheet(
        if (isNew) "新的一頁" else "編輯這一頁",
        listOf(
            FieldSpec.Text("title", "名字", required = true, placeholder = "例如：早餐店那隻三花"), FieldSpec.Text("body", "長什麼樣子", multiline = true), FieldSpec.Text("where", "哪裡看得到"),
            FieldSpec.Text("line", "霖蘅會寫的一行", multiline = true), FieldSpec.ColorPick("color", "代表色"),
        ) + if (r.d("art").isBlank()) listOf(FieldSpec.Picture("pic", "照片", round = false)) else emptyList(),
        mapOf("title" to r.title, "body" to r.body, "where" to r.d("where"), "line" to r.d("line"), "color" to r.d("color"), "pic" to r.images.lastOrNull().orEmpty()),
        onDismiss = onClose, icon = r.tag.ifBlank { "leaf" }, isNew = isNew,
        onSave = { v ->
            val pic = if (r.d("art").isBlank()) v.str("pic") else ""
            vm.save(r.with("where" to v.str("where"), "line" to v.str("line"), "color" to v.str("color")).copy(title = v.str("title").trim(), body = v.str("body"), images = if (pic.isBlank()) r.images else (r.images - pic) + pic), v.str("title").trim())
            null
        },
        onDelete = if (isNew) null else ({ vm.delete(r) }),
    )
}

// ───────────────────────────── 貼紙簿 ─────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StickerPage(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val mine = vm.rows("rec_sticker") { it.recordDao().observeKind(Rec.STICKER) }
    val by = remember(mine) { mine.associateBy { it.refId } }
    var pick by remember { mutableStateOf<RecordEntity?>(null) }
    var allField by rememberSaveable { mutableStateOf(false) }
    ScreenList {
        item { tabs() }
        item(key = "head") {
            LifaCard(accent = p.sakura) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text("貼紙簿", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("貼幾次都不會用完。可以貼在日曆、茶話和小屋的牆上。") }
                    Text("${mine.size}/${StickerBook.total}", style = MaterialTheme.typography.titleLarge, color = p.ink)
                }
                LifaProgressBar(mine.size.toFloat() / StickerBook.total, Modifier.padding(top = 8.dp), color = p.sakura, height = 8.dp)
            }
        }
        StickerBook.sets.filter { it.id != "base" }.forEach { s ->
            item(key = "set_" + s.id) {
                val field = s.id == "field"
                val got = mine.filter { it.tag == s.id }
                val defs = StickerBook.ofSet(s.id)
                LifaCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LifaIcon(s.icon, null, size = 26.dp)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) { Text(s.name, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(s.how) }
                        Text("${got.size}/${if (field) StickerBook.DEX.size else defs.size}", style = MaterialTheme.typography.labelLarge, color = p.ink2)
                    }
                    FlowRow(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), maxItemsInEachRow = 4) {
                        if (field) {
                            if (got.isEmpty()) Hint("去手札收第一種，這裡就會多一張。")
                            (if (allField) got else got.take(12)).forEach { g -> Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button) { pick = g }, contentAlignment = Alignment.Center) { StickerArt(g.refId, 74.dp) } }
                            if (got.isNotEmpty()) repeat((4 - (if (allField) got.size else minOf(12, got.size)) % 4) % 4) { Spacer(Modifier.weight(1f)) }
                        } else defs.forEach { d ->
                            val g = by[d.id]
                            Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(20.dp)).background(if (g == null) p.surface2 else androidx.compose.ui.graphics.Color.Transparent).then(if (g != null) Modifier.clickable(role = Role.Button) { pick = g } else Modifier), contentAlignment = Alignment.Center) {
                                if (g != null) StickerArt(d.id, 74.dp) else LifaIcon(d.icon, null, size = 28.dp, tint = p.ink3)
                                if ((g?.num ?: 0.0) > 1) Box(Modifier.align(Alignment.TopEnd).padding(4.dp)) { TagChip("×${g!!.num.toInt()}") }
                            }
                        }
                    }
                    if (field && got.size > 12) NookButton(if (allField) "收起來" else "看全部 ${got.size} 張", { allField = !allField }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST, small = true)
                }
            }
        }
    }
    pick?.let { r ->
        TeaSheet({ pick = null }) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                StickerArt(r.refId, 176.dp)
                Text(r.title.ifBlank { "手札貼紙" }, style = MaterialTheme.typography.headlineSmall, color = p.ink)
                Hint("第一次拿到 ${TimeUtil.friendly(r.at)}・一共 ${r.num.toInt()} 張")
                NookButton("貼到小屋的牆上", { val id = r.refId; vm.exec { stickRoom(id); LifaMessenger.banner("貼上去了，去小屋拖到喜歡的位置", "我的小屋", "stk:$id") }; pick = null; scope.open("room") }, Modifier.fillMaxWidth().padding(top = 16.dp), kind = ButtonKind.LEAF, icon = "sofa")
                NookButton("貼在今天的日曆", { val id = r.refId; vm.exec { setMoodSticker(TimeUtil.todayKey(), "stk:$id"); LifaMessenger.banner("今天貼好了", "日曆", "stk:$id") }; pick = null }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "calendar")
                NookButton("去茶話貼給霖蘅", { pick = null; scope.open("tea/chat") }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "teacup")
            }
        }
    }
}

// ───────────────────────────── 紀念屋 ─────────────────────────────

/** 所有節日的紀念品。錯過的可以現在補玩，明年它也會自己再來。 */
@Composable
private fun EventHall(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val player by vm.player.collectAsStateWithLifecycle()
    val items = vm.rows("roomItems") { it.roomItemDao().observeAll() }
    val flags = remember(player.eventFlags) { player.flags() }
    val running = remember(flags, player.dayKey) { IslandEvents.running(TimeUtil.today(), player.loginTotal, flags) }
    ScreenList {
        item { tabs() }
        item { Hint("節日每年都會再來。等不到的話，點「現在玩」就能補玩一次。", Modifier.padding(horizontal = 6.dp)) }
        IslandEvents.all.forEach { e ->
            item(key = "ev_" + e.id) {
                val gift = RoomCatalog.item(e.giftId)
                val own = items.any { it.defId == e.giftId }
                val now = running.firstOrNull { it.event.id == e.id && "${it.key}:done" !in flags }
                val replayed = "${e.id}-replay:done" in flags
                LifaCard(accent = hexColor(e.colorHex)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(86.dp).clip(RoundedCornerShape(26.dp)).background(p.surface.copy(alpha = 0.7f)).padding(8.dp), contentAlignment = Alignment.Center) { if (gift != null) SvgArt(gift.svg, Modifier.fillMaxSize(), description = gift.name, animated = false) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(e.name, style = MaterialTheme.typography.titleLarge, color = p.ink)
                            Hint("${IslandEvents.whenOf(e)}・${gift?.name}")
                            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (own) TagChip("收藏了", icon = "check", accent = p.leaf)
                                when {
                                    now != null -> NookButton("進行中，回首頁", { scope.home() }, kind = ButtonKind.STAR, icon = e.icon, small = true)
                                    e.id == "day30" || replayed -> if (!own) TagChip("還沒到")
                                    else -> NookButton(if (own) "再玩一次" else "現在玩", { val id = e.id; vm.exec { if (replayEvent(id)) LifaMessenger.banner("${e.name}搬到首頁了", "紀念屋", e.icon) } }, kind = ButtonKind.SOFT, icon = "play", small = true)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
