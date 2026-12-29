// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/TeaBits.kt
package app.everley.lifaos.ui.screens.tea

import androidx.compose.ui.semantics.semantics
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.background
import app.everley.lifaos.data.repository.teaSet
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.SocialPostEntity
import app.everley.lifaos.data.local.entity.TeaState
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

/** 給朗讀螢幕的名字；英文模式自己會換 */
private fun Modifier.named(n: String) = if (n.isBlank()) this else semantics { contentDescription = n }

/** 圓角文字框（沒有外框線，像寫在紙條上）。 */
@Composable
fun TeaField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, lines: Int = 1, onSend: (() -> Unit)? = null, background: Color = LifaTheme.colors.surface, /** 只收數字的時候，直接跳出數字鍵盤 */ number: Boolean = false) {
    val p = LifaTheme.colors

    BasicTextField(
        value, { app.everley.lifaos.audio.SoundFx.type(); onChange(it) }, modifier.clip(RoundedCornerShape(24.dp)).background(background).named(hint),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = p.ink), cursorBrush = SolidColor(p.mint), minLines = lines, maxLines = if (lines > 1) 12 else 4,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) androidx.compose.ui.text.input.KeyboardType.Number else androidx.compose.ui.text.input.KeyboardType.Unspecified, imeAction = if (onSend != null && lines == 1) ImeAction.Send else ImeAction.Default), keyboardActions = KeyboardActions(onSend = { onSend?.invoke() }),
        decorationBox = { inner -> Box(Modifier.defaultMinSize(minHeight = 48.dp).padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.CenterStart) { if (value.isEmpty()) Text(hint, style = MaterialTheme.typography.bodyLarge, color = p.ink3); inner() } },
    )
}

/** 背景畫到狀態列和導覽列底下；裡面的東西不受影響。 */
@Composable
fun Modifier.bleedBars(): Modifier {
    val d = androidx.compose.ui.platform.LocalDensity.current
    val top = androidx.compose.foundation.layout.WindowInsets.statusBars.getTop(d)
    val bottom = androidx.compose.foundation.layout.WindowInsets.navigationBars.getBottom(d)
    return this.layout { m, c ->
        val h = c.maxHeight + top + bottom
        val pl = m.measure(c.copy(minHeight = h, maxHeight = h))
        layout(pl.width, c.maxHeight) { pl.place(0, -top) }
    }
}

/** 底部紙片。 */
@Composable
fun TeaSheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val p = LifaTheme.colors
    androidx.compose.runtime.LaunchedEffect(Unit) { app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.SHEET_UP) }
    ModalBottomSheet(onDismissRequest = { app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.SHEET_DOWN); onDismiss() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp), containerColor = p.paper) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 18.dp).padding(bottom = 18.dp)) { content() }
    }
}

@Composable
fun TextEditSheet(title: String, initial: String, ok: String, onDismiss: () -> Unit, lines: Int = 3, onOk: (String) -> Unit) {
    val p = LifaTheme.colors
    val key = "text:$title:${initial.hashCode()}"
    var again by remember { mutableStateOf(app.everley.lifaos.ui.components.Drafts.has(key)) }
    var t by app.everley.lifaos.ui.components.rememberDraft(key, initial)
    TeaSheet(onDismiss) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = p.ink)
        if (again) app.everley.lifaos.ui.components.DraftNote(if (initial.isBlank()) "重新寫" else "回到原本的", Modifier.padding(top = 10.dp)) { t = initial; again = false }
        TeaField(t, { t = it }, "寫在這裡", Modifier.fillMaxWidth().padding(vertical = 12.dp), lines = lines)
        NookButton(ok, { if (t.isNotBlank()) { val done = t; app.everley.lifaos.ui.components.Drafts.clear(key); onOk(done) } }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "check")
    }
}

@Composable
fun StickerTray(d: TeaData, modifier: Modifier = Modifier, onPick: (String) -> Unit) {
    val mine = d.vm.rows("rec_sticker") { it.recordDao().observeKind(app.everley.lifaos.data.local.entity.Rec.STICKER) }
    app.everley.lifaos.ui.components.StickerPicker(mine.map { it.refId }, modifier.padding(horizontal = 12.dp), onPick = onPick)
}

@Composable
fun PostMenu(post: SocialPostEntity, d: TeaData, onClose: () -> Unit) {
    val p = LifaTheme.colors
    var sure by remember { mutableStateOf(false) }
    var edit by remember { mutableStateOf(false) }
    var hl by remember { mutableStateOf(false) }
    if (edit) { TextEditSheet("改一下內文", post.text, "收好", onClose, lines = 4) { t -> d.vm.exec { save(post.copy(text = t.trim())) }; onClose() }; return }
    if (hl) { HighlightPick(d, post, onClose); return }
    // 同學的貼文：只能收藏、分享、不看；內文是他自己的
    if (app.everley.lifaos.data.repository.ClassBook.isMate(post.author)) { TeaSheet(onClose) { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ListRow(if (post.saved.isBlank()) "放進小籃子" else "從籃子拿出來", icon = "basket", onClick = { d.vm.exec { save(post.copy(saved = if (post.saved.isBlank()) "全部" else "")) }; onClose() })
        ListRow("認識他", subtitle = "學院・同學", icon = "school", onClick = { onClose(); d.openApp("academy/life") })
        ListRow("不看這則", icon = "eye", onClick = { d.vm.undoable("收走一則同學的貼文", "eye") { save(post.copy(state = TeaState.ARCHIVED)) }; onClose() })
        ListRow("以後都不要同學的貼文", subtitle = "茶話設定裡可以再打開", icon = "x", onClick = { d.vm.exec { teaSet("mates" to "0") }; onClose() }) } }; return }
    TeaSheet(onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ListRow(if (post.pinned) "取消置頂" else "放到個人頁最上面", icon = "pin", onClick = { d.vm.exec { save(post.copy(pinned = !post.pinned)) }; onClose() })
            ListRow("收進精選", subtitle = post.highlight.ifBlank { "例如「茶」「羽毛」「OC」" }, icon = "star", onClick = { hl = true })
            ListRow("換一個籃子", subtitle = "目前：${post.saved.ifBlank { "沒有收藏" }}", icon = "basket", onClick = { d.nav.go("saved"); d.vm.exec { if (post.saved.isBlank()) save(post.copy(saved = "全部")) }; onClose() })
            if (post.author == TeaWho.ME && post.text.isNotBlank()) ListRow("改成 Threads 或 IG 的版本", subtitle = "只帶文字過去，發之前還能改", icon = "globe", onClick = { val id = TimeUtil.newId("pp"); d.vm.exec { save(app.everley.lifaos.data.local.entity.RecordEntity(id, app.everley.lifaos.data.repository.PLANPOST, post.text.lineSequence().first().take(24), post.text, tag = "Threads,Instagram", at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso(), data = mapOf("kind" to "日常", "tags" to post.tags.filter { it != app.everley.lifaos.data.repository.CLOSE }.joinToString(" ")))) }; onClose(); d.openApp("atelier/plan:$id") })
            ListRow("改內文", icon = "edit", onClick = { edit = true })
            if (post.author == TeaWho.HER && !post.likedHer || post.author == TeaWho.ME) ListRow(if (post.likedHer) "收回她的喜歡" else "她也喜歡這則", icon = "fan", onClick = { d.vm.exec { save(post.copy(likedHer = !post.likedHer)) }; onClose() })
            ListRow(if (sure) "再按一次就拿掉" else "拿掉這則", subtitle = "留言也會一起收走", icon = "x", iconTint = p.coral, onClick = {
                if (sure) { d.vm.bin("茶話的一則貼文", "拿掉一則了") { database.socialCommentDao().deleteForPost(post.id); delete(post) }; if (d.nav.top == "post/${post.id}") d.nav.back(); onClose() } else sure = true
            })
        }
    }
}

@Composable
private fun HighlightPick(d: TeaData, post: SocialPostEntity, onClose: () -> Unit) {
    val names = d.posts.map { it.highlight }.filter { it.isNotBlank() }.distinct()
    var name by rememberSaveable { mutableStateOf(post.highlight) }
    TeaSheet(onClose) {
        Text("收進哪一組精選？", style = MaterialTheme.typography.titleLarge, color = LifaTheme.colors.ink)
        if (names.isNotEmpty()) ChoiceChipRow(names.map { ChipOption(it, it, "star") }, name, { name = it }, Modifier.padding(top = 8.dp))
        TeaField(name, { name = it }, "新的一組，例如：茶", Modifier.fillMaxWidth().padding(vertical = 12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (post.highlight.isNotBlank()) NookButton("拿出來", { d.vm.exec { save(post.copy(highlight = "")) }; onClose() }, Modifier.weight(1f), kind = ButtonKind.SOFT)
            NookButton("收好", { if (name.isNotBlank()) { d.vm.exec { save(post.copy(highlight = name.trim())) }; onClose() } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check")
        }
    }
}

/** 三欄九宮格。 */
@Composable
fun PostGrid(posts: List<SocialPostEntity>, d: TeaData, modifier: Modifier = Modifier, header: (@Composable () -> Unit)? = null, empty: (@Composable () -> Unit)? = null) {
    LazyVerticalGrid(GridCells.Fixed(3), modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (header != null) item(span = { GridItemSpan(maxLineSpan) }) { header() }
        if (posts.isEmpty() && empty != null) item(span = { GridItemSpan(maxLineSpan) }) { empty() }
        items(posts, key = { it.id }) { x -> GridCell(x) { SoundFx.play(Cue.TAP); d.nav.go("post/${x.id}") } }
    }
}

@Composable
fun GridCell(x: SocialPostEntity, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LifaTheme.colors
    Box(modifier.aspectRatio(1f).clip(RoundedCornerShape(18.dp)).background(app.everley.lifaos.ui.theme.hexColor(x.bg.ifBlank { "#FFE9A8" })).clickable(onClick = onClick)) {
        if (x.images.isNotEmpty()) Pic(x.images.first(), Modifier.fillMaxSize(), edge = 220, description = x.text.take(20))
        else Text(x.text, Modifier.align(Alignment.Center).padding(10.dp), style = if (x.text.length <= 6) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.labelMedium, color = Color(0xFF5B4636), maxLines = 5, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        if (x.images.size > 1) LifaIcon("grid", null, Modifier.align(Alignment.TopEnd).padding(7.dp), size = 18.dp)
        if (x.kind == "live") LifaIcon("two", null, Modifier.align(Alignment.TopEnd).padding(7.dp), size = 20.dp)
        if (x.pinned) LifaIcon("pin", null, Modifier.align(Alignment.TopStart).padding(7.dp), size = 18.dp)
        if (x.author == TeaWho.HER) Box(Modifier.align(Alignment.BottomStart).padding(6.dp)) { FaceDot(LocalCast.current.her, 22.dp) }
        Spacer(Modifier.width(1.dp).background(p.line))
    }
}

/** 很小的貼文縮圖：有圖放圖；只有字的放開頭幾個字，不會變成一塊空白。 */
@Composable
fun PostThumb(x: SocialPostEntity, size: Dp, modifier: Modifier = Modifier) {
    val t = x.text.trim()
    Box(modifier.size(size).clip(RoundedCornerShape(size * 0.26f)).background(app.everley.lifaos.ui.theme.hexColor(x.bg.ifBlank { "#FFE9A8" })), contentAlignment = Alignment.Center) {
        if (x.images.isNotEmpty()) Pic(x.images.first(), Modifier.fillMaxSize(), edge = 220, description = t.take(20))
        else Text(t.take(if (size < 60.dp) 6 else 10), Modifier.padding(5.dp), style = MaterialTheme.typography.labelSmall, color = Color(0xFF5B4636), maxLines = 2, textAlign = TextAlign.Center)
    }
}

@Composable
fun TeaGridPage(d: TeaData, title: String, posts: List<SocialPostEntity>) {
    Column(Modifier.fillMaxSize()) { TeaTop(title, d); PostGrid(posts, d, empty = { TeaEmpty("leaf", "還沒有", "貼文的時候加上標籤，就會出現在這裡。") }) }
}

@Composable
fun TeaSaved(d: TeaData) {
    val folders = listOf("全部") + d.posts.map { it.saved }.filter { it.isNotBlank() && it != "全部" }.distinct()
    var sel by rememberSaveable { mutableStateOf("全部") }
    var naming by remember { mutableStateOf<SocialPostEntity?>(null) }
    val list = d.feed.filter { it.saved.isNotBlank() && (sel == "全部" || it.saved == sel) }
    Column(Modifier.fillMaxSize()) {
        TeaTop("小籃子", d, icon = "basket")
        ChoiceChipRow(folders.map { ChipOption(it, it, "basket", if (it == "全部") d.feed.count { x -> x.saved.isNotBlank() } else d.feed.count { x -> x.saved == it }) }, sel, { sel = it }, Modifier.padding(horizontal = 12.dp))
        LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (list.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { TeaEmpty("basket", "籃子是空的", "看到想留著的，按右下角的小籃子。") }
            items(list, key = { it.id }) { x ->
                Column(Modifier.clip(RoundedCornerShape(22.dp)).background(LifaTheme.colors.surface).padding(8.dp)) {
                    GridCell(x) { d.nav.go("post/${x.id}") }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(x.saved, style = MaterialTheme.typography.labelMedium, color = LifaTheme.colors.ink2, modifier = Modifier.weight(1f).padding(start = 6.dp), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        NookButton("換籃子", { naming = x }, kind = ButtonKind.GHOST, small = true)
                    }
                }
            }
        }
    }
    naming?.let { x -> TextEditSheet("放進哪個籃子？", if (x.saved == "全部") "" else x.saved, "放好", { naming = null }, lines = 1) { t -> d.vm.exec { save(x.copy(saved = t.trim())) }; naming = null; LifaMessenger.banner("放進「${t.trim()}」了", d.meta.name, "basket") } }
}

@Composable
fun TeaPlacePage(d: TeaData, place: String) {
    val p = LifaTheme.colors
    val cards = d.vm.placeCards()
    val card = cards.firstOrNull { it.title == place }
    val list = d.feed.filter { it.place == place }
    Column(Modifier.fillMaxSize()) {
        TeaTop(place, d, icon = "pin")
        PostGrid(list, d, header = {
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(26.dp)).background(p.surface).padding(16.dp)) {
                Text(card?.description?.ifBlank { null } ?: "你們去過 ${list.size} 次的地方。", style = MaterialTheme.typography.bodyLarge, color = p.ink)
                if (card != null && card.senses.isNotEmpty()) Text(card.senses.joinToString("・"), style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 6.dp))
                Text("在這裡留下 ${list.size} 則", style = MaterialTheme.typography.labelMedium, color = p.ink3, modifier = Modifier.padding(top = 8.dp))
            }
        }, empty = { TeaEmpty("compass", "還沒有人在這裡打卡", "貼文的時候選這個地點，回憶會慢慢累積。") })
    }
}

/** 仙境卡就是地點清單。 */
@Composable
fun app.everley.lifaos.ui.LifaViewModel.placeCards(): List<app.everley.lifaos.data.local.entity.WonderlandCardEntity> = rows("wonderland") { it.wonderlandCardDao().observeAll() }

fun livePosts(l: List<SocialPostEntity>) = l.filter { it.state == TeaState.LIVE && !TimeUtil.isPast(it.expireAt.ifBlank { "9999-01-01T00:00:00+08:00" }) }
