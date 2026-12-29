// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/TeaAlbum.kt
package app.everley.lifaos.ui.screens.tea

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.zIndex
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
import app.everley.lifaos.data.content.LifeBook
import app.everley.lifaos.ui.screens.daily.recs
import java.time.LocalDate

/** 相簿裡的一張：圖、哪一天、從哪裡來 */
private class Shot(val ref: String, val at: String, val from: String, val open: String)

/** 相簿：貼文、限動、私訊裡的圖全部放在一起，照月份翻 */
@Composable
internal fun TeaAlbum(d: TeaData, bare: Boolean = false) {
    val p = LifaTheme.colors; var k by rememberSaveable { mutableStateOf("all") }; val cast = LocalCast.current
    val art = d.vm.recs(app.everley.lifaos.data.local.entity.Rec.ARTWORK); val dates = d.vm.recs(app.everley.lifaos.data.repository.HerRec.DATE); val camps = d.vm.recs("trpg_camp"); val bits = d.vm.recs("trpg_bit")
    val all = remember(d.posts, d.messages, art, dates, camps, bits) {
        (app.everley.lifaos.data.repository.memories(art, dates, camps, bits).map { Shot(it.ref, it.at, it.from, it.open) } + d.posts.filter { it.state == TeaState.LIVE && !app.everley.lifaos.data.repository.ClassBook.isMate(it.author) }.flatMap { x -> x.images.filter { it.isNotBlank() }.map { Shot(it, x.at, if (x.source == "both") "both" else if (x.author == TeaWho.HER) "her" else "me", "post/${x.id}") } } + d.messages.filter { it.image.isNotBlank() }.map { Shot(it.image, it.at, "chat", "chat") }).distinctBy { it.ref + it.at.take(10) }.sortedByDescending { it.at }
    }
    val l = all.filter { k == "all" || it.from == k || k == "photo" && !it.ref.startsWith("art:") }; val by = remember(l) { l.groupBy { it.at.take(7) } }
    Column(Modifier.fillMaxSize()) {
        if (!bare) TeaTop("相簿", d, icon = "image")
        ChoiceChipRow(listOf(ChipOption("all", "全部", count = all.size), ChipOption("photo", "照片"), ChipOption("me", "我的"), ChipOption("her", cast.her.name), ChipOption("both", "一起發的"), ChipOption("chat", "私訊"), ChipOption("art", "作品"), ChipOption("date", "約會"), ChipOption("trpg", "跑團")), k, { k = it }, Modifier.padding(horizontal = 14.dp))
        if (l.isEmpty()) TeaEmpty("image", "這一格還沒有圖", "貼文、私訊、作品、約會和跑團的圖都會自己收進來。") else LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize().padding(top = 8.dp), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 30.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            by.forEach { (m, x) ->
                item(key = "m_$m", span = { GridItemSpan(maxLineSpan) }) { Row(Modifier.padding(top = 10.dp, start = 4.dp), verticalAlignment = Alignment.Bottom) { Text("${m.takeLast(2).trimStart('0')} 月", style = MaterialTheme.typography.headlineSmall, color = p.ink); Text("　${m.take(4)}・${x.size} 張", style = MaterialTheme.typography.labelLarge, color = p.ink3) } }
                // 每個月的第一張放大，其他照格子排
                itemsIndexedSafe(x) { i, s -> Pic(s.ref, Modifier.aspectRatio(if (i == 0 && x.size > 3) 2.05f else 1f).clip(RoundedCornerShape(18.dp)).clickable { SoundFx.play(Cue.TAP); if (s.from == "art") Viewer.show(x.filter { it.from == "art" }.map { it.ref }, x.filter { it.from == "art" }.indexOf(s)) else if (s.from == "trpg") Viewer.show(listOf(s.ref)) else d.nav.go(s.open) }, edge = if (i == 0) 700 else 320) }
            }
        }
    }
}
private fun androidx.compose.foundation.lazy.grid.LazyGridScope.itemsIndexedSafe(x: List<Shot>, content: @Composable (Int, Shot) -> Unit) = items(x.size, span = { i -> GridItemSpan(if (i == 0 && x.size > 3) 2 else 1) }) { i -> content(i, x[i]) }

/** 地點地圖：你們去過的地方，按住可以搬到喜歡的位置；她現在在哪裡也看得到 */
@Composable
internal fun TeaMap(d: TeaData) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val vm = d.vm; val saved = vm.recs("tea_place"); val now = rememberHerNow(vm); val cast = LocalCast.current; val cards = vm.placeCards()
    val stay = remember(cards) { cards.map { it.title }.toSet() }; val homey = setOf("家裡", "桌邊", "門口", "窗台"); var layer by rememberSaveable { mutableStateOf("isle") }; var spot by remember { mutableStateOf<app.everley.lifaos.data.content.School.Place?>(null) }
    val campus = app.everley.lifaos.data.content.School.places; fun inSchool(n: String) = n.isNotBlank() && campus.any { it.zh == n || n in it.also }
    val names0 = remember(cards, d.feed) { (cards.map { it.title } + d.feed.map { it.place }.filter { it.isNotBlank() } + LifeBook.pack.acts.map { it.place }.filter { it.isNotBlank() }).distinct() }
    // 三張圖是同一座島：島上、學校、仙境。她在哪一張，那一張就會亮
    val names = when (layer) { "school" -> emptyList(); "land" -> names0.filter { it in stay }.take(24); else -> names0.filter { it !in stay && !inSchool(it) }.take(24) }; val herLayer = if (inSchool(now.act.place)) "school" else if (now.act.place in stay) "land" else "isle"
    LaunchedEffect(Unit) { if (herLayer == "school") layer = "school" }
    spot?.let { x -> PlaceSheet(x, inSchool(now.act.place) && (now.act.place == x.zh || now.act.place in x.also), now, { spot = null }) { spot = null; d.openApp(x.route) } }
    Column(Modifier.fillMaxSize()) {
        TeaTop("地圖", d, icon = "compass")
        SegTabs(listOf(ChipOption("isle", if (app.everley.lifaos.ui.i18n.Lang.en) "Island" else "島上", "leaf"), ChipOption("school", "學校", "school"), ChipOption("land", "仙境", "door")), layer, { layer = it }, Modifier.padding(horizontal = 14.dp))
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(14.dp).clip(RoundedCornerShape(36.dp)).background(Brush.verticalGradient(listOf(Color(0xFFBFE6E8), Color(0xFF9AD3DC))))) {
            val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val den = LocalDensity.current
            val grass = when (layer) { "school" -> Color(0xFFA9D3A8); "land" -> Color(0xFFCBBFE6); else -> Color(0xFFB9DDA0) }; val sand = Color(0xFFF3E3B8); val path = Color(0xFFE2C896)
            Canvas(Modifier.fillMaxSize()) {
                // 一座手剪的島：沙、草、一條小路和一個湖
                fun island(k: Float) = Path().apply { val cx = size.width / 2; val cy = size.height / 2; for (i in 0..48) { val a = i / 48f * 6.2832f; val r = 0.47f * k * (1f + 0.05f * kotlin.math.sin(a * 3f + 1f) + 0.035f * kotlin.math.sin(a * 5f + 2f)); val x = cx + kotlin.math.cos(a) * r * size.width; val y = cy + kotlin.math.sin(a) * r * size.height; if (i == 0) moveTo(x, y) else lineTo(x, y) }; close() }
                drawPath(island(1.05f), Color(0x55FFFFFF)); drawPath(island(1f), sand); drawPath(island(0.93f), grass)
                drawOval(Color(0xFF8FD0DC), Offset(size.width * 0.58f, size.height * 0.20f), Size(size.width * 0.27f, size.height * 0.13f)); drawOval(Color(0x55FFFFFF), Offset(size.width * 0.62f, size.height * 0.225f), Size(size.width * 0.10f, size.height * 0.03f))
                val road = Path().apply { moveTo(size.width * 0.5f, size.height * 0.94f); cubicTo(size.width * 0.2f, size.height * 0.7f, size.width * 0.8f, size.height * 0.55f, size.width * 0.42f, size.height * 0.36f); quadraticTo(size.width * 0.3f, size.height * 0.24f, size.width * 0.4f, size.height * 0.1f) }
                drawPath(road, path, style = Stroke(18.dp.toPx(), cap = StrokeCap.Round))
                for (i in 0 until 26) { val a = (i * 137.5f) % 360f; val r = 0.12f + (i * 53 % 100) / 100f * 0.28f; val c = Offset(size.width / 2 + kotlin.math.cos(Math.toRadians(a.toDouble())).toFloat() * r * size.width, size.height / 2 + kotlin.math.sin(Math.toRadians(a.toDouble())).toFloat() * r * size.height); drawCircle(Color(0xFF93C67D), 9.dp.toPx(), c); drawCircle(Color(0xFFA9D694), 6.dp.toPx(), c + Offset(-2.dp.toPx(), -3.dp.toPx())) }
            }
            if (layer == "school") campus.forEach { x -> key("c" + x.zh) { val here = inSchool(now.act.place) && (now.act.place == x.zh || now.act.place in x.also); val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                Column(Modifier.offset { IntOffset((x.x * w - 44.dp.toPx()).toInt(), (x.y * h - 34.dp.toPx()).toInt()) }.width(88.dp).squish(src, 0.92f).clickable(src, null) { SoundFx.play(Cue.TAP); spot = x }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box { Box(Modifier.size(50.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFFFFFDF4)).padding(4.dp).clip(RoundedCornerShape(15.dp)).background(Color(0xFFDCEBDD)), contentAlignment = Alignment.Center) { LifaIcon(x.icon, null, size = 30.dp) }; if (here) FaceDot(cast.her, 28.dp, Modifier.align(Alignment.TopEnd).offset(x = 11.dp, y = (-9).dp)) }
                    Text(if (app.everley.lifaos.ui.i18n.Lang.en) x.en else x.zh, style = MaterialTheme.typography.labelMedium, color = Color(0xFF4A3B28), maxLines = 1, modifier = Modifier.padding(top = 3.dp).clip(RoundedCornerShape(50)).background(Color(0xCCFFFDF4)).padding(horizontal = 8.dp, vertical = 2.dp)) } } }
            if (layer != "school" && names.isEmpty()) Text(if (layer == "land") "仙境還沒有地方。到「陪伴」的仙境寫下第一扇門。" else "一起出門之後，去過的地方會長在這裡。", style = MaterialTheme.typography.titleMedium, color = Color(0xFF4A3B28), modifier = Modifier.align(Alignment.Center).padding(60.dp))
            names.forEachIndexed { i, n -> key(n) {
                val r = saved.firstOrNull { it.id == "plm_$n" }; val col = i % 4; val row = i / 4; val rows = ((names.size + 3) / 4).coerceAtLeast(1)
                var x by remember(r?.num) { mutableFloatStateOf(r?.num?.toFloat() ?: (0.16f + col * 0.215f + (row % 2) * 0.05f)) }; var y by remember(r?.num2) { mutableFloatStateOf(r?.num2?.toFloat() ?: (0.13f + (row + 0.35f * (col % 2)) * 0.74f / rows)) }; var up by remember { mutableStateOf(false) }
                val cnt = d.feed.count { it.place == n }; val c = cards.firstOrNull { it.title == n }?.let { hexColor(it.colorHex) } ?: p.mint; val here = now.act.place == n
                Column(Modifier.offset { IntOffset((x * w - 40.dp.toPx()).toInt(), (y * h - 30.dp.toPx()).toInt()) }.width(80.dp).graphicsLayer { val s = if (up) 1.15f else 1f; scaleX = s; scaleY = s; translationY = if (up) -8.dp.toPx() else 0f }
                    .pointerInput(n) { detectDragGesturesAfterLongPress({ up = true; Haptics.tap(ctx); SoundFx.play(Cue.DRAG) }, { up = false; Haptics.stamp(ctx); vm.save(RecordEntity("plm_$n", "tea_place", n, num = x.toDouble(), num2 = y.toDouble())) }, { up = false }) { ch, o -> ch.consume(); x = (x + o.x / w).coerceIn(0.08f, 0.92f); y = (y + o.y / h).coerceIn(0.05f, 0.94f) } }
                    .clip(RoundedCornerShape(18.dp)).clickable { SoundFx.play(Cue.TAP); d.nav.go("place/$n") }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box { Box(Modifier.size(42.dp).clip(CircleShape).background(p.surface).padding(4.dp).clip(CircleShape).background(p.mix(c, 0.45f)), contentAlignment = Alignment.Center) { if (cnt > 0) Text("$cnt", fontFamily = Fredoka, style = MaterialTheme.typography.titleMedium, color = p.ink) else LifaIcon("pin", null, size = 20.dp) }; if (here) FaceDot(cast.her, 26.dp, Modifier.align(Alignment.TopEnd).offset(10.dp, (-8).dp)) }
                    Text(n, style = MaterialTheme.typography.labelMedium, color = Color(0xFF4A3B28), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp).clip(RoundedCornerShape(50)).background(Color(0xCCFFFDF4)).padding(horizontal = 7.dp, vertical = 1.dp))
                }
            } }
        }
        Hint(if (now.act.place.isNotBlank()) "${cast.her.name}現在在${if (layer == "school" && campus.none { it.zh == now.act.place }) "學校裡" else now.act.place}。" + if (layer == "school") "" else "按住地點可以搬家。" else if (layer == "school") "點一個地方，看誰在那裡。" else "按住地點可以搬家，點一下看那裡的回憶。", Modifier.padding(horizontal = 22.dp).padding(bottom = 18.dp))
    }
}

/** 通話小記：聊了什麼、多久，自己也能補一句 */
@Composable
internal fun CallNotes(d: TeaData) {
    val p = LifaTheme.colors; val l = d.vm.recs(app.everley.lifaos.data.repository.HerRec.CALL).filter { it.state == "done" && it.num >= 20 }.sortedByDescending { it.at }.take(12); var edit by remember { mutableStateOf<RecordEntity?>(null) }; if (l.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("最近的通話", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(start = 6.dp, top = 8.dp))
        l.forEach { r -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.note).clickable { edit = r }.padding(14.dp)) { LifaIcon("phone", null, size = 22.dp); Column(Modifier.padding(start = 12.dp).weight(1f)) { Text("${r.title}・${TimeUtil.mmss((r.num * 1000).toLong())}", style = MaterialTheme.typography.titleSmall, color = p.ink); Text(TimeUtil.friendly(r.at), style = MaterialTheme.typography.labelSmall, color = p.ink3); Text(r.body.ifBlank { "點一下，補一句今天聊了什麼" }, style = MaterialTheme.typography.bodyMedium, color = if (r.body.isBlank()) p.ink3 else p.ink2, modifier = Modifier.padding(top = 3.dp)) } } } }
    edit?.let { r -> TextEditSheet("通話小記", r.body, "收好", { edit = null }, lines = 4) { t -> d.vm.save(r.copy(body = t.trim())); edit = null } }
}

/** 校園的一個地方：那裡是什麼樣子、誰常在、她在不在 */
@Composable
private fun PlaceSheet(x: app.everley.lifaos.data.content.School.Place, her: Boolean, now: app.everley.lifaos.data.repository.HerNow, onClose: () -> Unit, onGo: () -> Unit) {
    val p = LifaTheme.colors; val en = app.everley.lifaos.ui.i18n.Lang.en; val cast = LocalCast.current
    TeaSheet(onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(x.icon, null, size = 46.dp); Column(Modifier.padding(start = 12.dp)) { Text(if (en) x.en else x.zh, style = MaterialTheme.typography.headlineSmall, color = p.ink); Text(if (en) x.noteEn else x.note, style = MaterialTheme.typography.bodyLarge, color = p.ink2) } }
        if (her) Row(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(24.dp)).background(p.mix(cast.her.color, 0.22f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { FaceDot(cast.her, 44.dp); Text("${cast.her.name}在這裡。${now.line}", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 12.dp)) }
        x.who.mapNotNull { id -> app.everley.lifaos.data.content.School.people.firstOrNull { it.id == id } }.forEach { w -> Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { app.everley.lifaos.ui.art.Face(w.id, hexColor(w.color), Modifier.size(44.dp)); Column(Modifier.padding(start = 12.dp)) { Text(if (en) w.en else w.zh, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(if (en) w.aboutEn else w.about) } } }
        NookButton("過去", onGo, Modifier.fillMaxWidth().padding(top = 16.dp), kind = ButtonKind.LEAF, icon = "chev")
    }
}
