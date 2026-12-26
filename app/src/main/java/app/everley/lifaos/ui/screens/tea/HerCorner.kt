// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/HerCorner.kt
package app.everley.lifaos.ui.screens.tea

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.MusicBox
import app.everley.lifaos.audio.NoisePlayer
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.HerCornerBook
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.preferences.NoiseKind
import app.everley.lifaos.data.repository.KitRec
import app.everley.lifaos.data.repository.kitDone
import app.everley.lifaos.data.repository.lessonDone
import app.everley.lifaos.data.repository.teaCompany
import app.everley.lifaos.data.repository.teaSet
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.DoodleDialog
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.RingProgress
import app.everley.lifaos.ui.components.quickHold
import app.everley.lifaos.ui.components.rememberLoop
import app.everley.lifaos.ui.components.rememberPhotoPick
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.components.squish
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.screens.common.rememberNow
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

private class Nook(val id: String, val name: String, val sub: String, val art: String)

private val NOOKS = listOf(
    Nook("desk", "她的書桌", "慢慢變滿", "her_desk"), Nook("brew", "泡一杯茶", "剛好三分鐘", "tea_pour"), Nook("notes", "共筆手札", "你畫，她寫一行", "note_heron"), Nook("closet", "她的衣櫃", "你畫的衣服掛進去", "wardrobe"),
    Nook("book", "學堂課本", "三門課，二十課", "class"), Nook("night", "睡前一頁", "唸完會自己變暗", "bed"), Nook("box", "八音盒", "五首小曲", "music_box"), Nook("call", "霖蘅來電", "陪你走一段路", "night_road"),
)

/** 她的角落：和霖蘅有關的八個小地方。 */
@Composable
fun TeaCorner(d: TeaData, arg: String) {
    when (arg.substringBefore('/')) {
        "desk" -> HerDesk(d); "brew" -> Brew(d); "notes" -> CoNotes(d); "closet" -> HerCloset(d)
        "book" -> Lessons(d); "night" -> Nights(d); "box" -> BoxPage(d); "call" -> Calls(d, arg.substringAfter('/', ""))
        else -> CornerHome(d)
    }
}

@Composable
private fun CornerHome(d: TeaData) {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    Column(Modifier.fillMaxSize()) {
        TeaTop("${her.name}的角落", d, icon = "fan")
        LazyVerticalGrid(GridCells.Fixed(2), contentPadding = PaddingValues(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(NOOKS, key = { it.id }) { n ->
                val src = remember { MutableInteractionSource() }
                Column(Modifier.squish(src, 0.96f).clip(RoundedCornerShape(30.dp)).background(p.surface).clickable(src, null, role = Role.Button) { SoundFx.play(Cue.OPEN); d.nav.go("corner/${n.id}") }.padding(8.dp)) {
                    Pic("art:${n.art}", Modifier.fillMaxWidth().aspectRatio(1.18f).clip(RoundedCornerShape(24.dp)), edge = 480)
                    Text(n.name, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(start = 8.dp, top = 8.dp))
                    Text(n.sub, style = MaterialTheme.typography.labelSmall, color = p.ink2, modifier = Modifier.padding(start = 8.dp, bottom = 6.dp))
                }
            }
        }
    }
}

// ───────────────────────────── 她的書桌 ─────────────────────────────

@Composable
private fun HerDesk(d: TeaData) {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    val dex = d.vm.rows("rec_dex") { it.recordDao().observeKind(Rec.DEX) }.filter { it.state == "seen" }
    val notes = d.vm.recs(KitRec.CONOTE)
    val sessions = d.vm.rows("forcing") { it.forcingSessionDao().observeAll() }
    fun of(k: String) = dex.filter { it.refId == k }.sortedByDescending { it.at }
    val feathers = of("feather"); val leaves = of("leaf"); val teas = of("tea")
    val mins = sessions.sumOf { it.minutes }
    var line by remember { mutableIntStateOf(-1) }
    val says = remember(feathers.size, leaves.size, teas.size, notes.size) {
        buildList {
            add("右邊那一格還空著，我故意留的。"); add("墨條用掉一半了，代表寫了不少字。"); add("這張椅子坐久了會有一點響，是它在打招呼。")
            if (feathers.isNotEmpty()) add("${feathers.first().title}放在最前面，因為是最近才來的。")
            if (leaves.isNotEmpty()) add("${leaves.first().title}我壓了三天，今天可以裱起來了。")
            if (teas.isNotEmpty()) add("${teas.first().title}剩半罐。你要的話先泡這個。")
            if (notes.size >= 6) add("我們的手札有 ${notes.size} 頁了。書背開始變厚，我很喜歡。") else if (notes.isNotEmpty()) add("手札已經有字了。最難寫的是第一頁，那一頁我們寫完了。")
            if (mins >= 60) add("這盞燈已經陪我們 ${mins / 60} 個小時了。")
        }
    }
    Column(Modifier.fillMaxSize()) {
        TeaTop("${her.name}的書桌", d, icon = "desk")
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(36.dp)).clickable(remember { MutableInteractionSource() }, null, onClickLabel = "聽她說一句") { SoundFx.play(Cue.TAP); line = (line + 1) % says.size }) {
                val u = maxWidth / 720f
                Pic("art:her_desk", Modifier.fillMaxSize(), edge = 1200)
                @Composable
                fun put(ref: String, x: Int, y: Int, s: Int, deg: Float = 0f) = Pic(ref, Modifier.offset(u * (x - s / 2), u * (y - s / 2)).size(u * s).graphicsLayer { rotationZ = deg }, edge = 220, background = Color.Transparent)
                // 層板上的茶
                teas.take(6).forEachIndexed { i, t -> put("art:dex/${t.d("art")}", 486 + i % 3 * 74, if (i < 3) 78 else 208, 78) }
                // 桌面：左邊羽毛、中間葉子標本、右邊手札和折扇
                feathers.take(5).forEachIndexed { i, f -> put("art:dex/${f.d("art")}", 86 + i * 44, 520 + (i % 2) * 20, 126, -28f + i * 13) }
                leaves.take(4).forEachIndexed { i, l ->
                    Box(Modifier.offset(u * (300 + i % 2 * 112), u * (490 + i / 2 * 108)).size(u * 104).graphicsLayer { rotationZ = if (i % 2 == 0) -3f else 4f }.clip(RoundedCornerShape(u * 12)).background(Color(0xFFFFFBEF)), contentAlignment = Alignment.Center) { Pic("art:dex/${l.d("art")}", Modifier.size(u * 84), edge = 220, background = Color.Transparent) }
                }
                Box(Modifier.offset(u * 566, u * 470).size(u * 120)) { LifaIcon("fan", null, size = u * 116) }
                if (notes.isNotEmpty()) Box(Modifier.offset(u * 560, u * 590).size(u * 110)) { LifaIcon("book", null, size = u * 100) }
                Box(Modifier.offset(u * 494, u * 356).size(u * 96)) { LifaIcon("lamp", null, size = u * 92) }
            }
            AnimatedVisibility(line >= 0) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.mix(her.color, 0.18f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) { FaceDot(her, 34.dp); Spacer(Modifier.width(12.dp)); Text(says.getOrElse(line.coerceAtLeast(0)) { says[0] }, style = MaterialTheme.typography.bodyLarge, color = p.ink) }
            }
            listOf(
                Triple("feather", "羽毛 ${feathers.size} 根", if (feathers.isEmpty()) "在「圖鑑・手札」看見羽毛，就會放到桌上" else "她照顏色排，放在左手邊"),
                Triple("leaf", "葉子 ${leaves.size} 片", if (leaves.isEmpty()) "看見一片葉子，她會壓成標本" else "一片一片裱在白紙上"),
                Triple("teacup", "茶 ${teas.size} 種", if (teas.isEmpty()) "喝過或聞過都算，會排到層板上" else "層板放得下六罐，其他的在櫃子裡"),
                Triple("book", "手札 ${notes.size} 頁", "你畫一頁，她寫一行"), Triple("lamp", "一起的時間 ${mins} 分鐘", "燈油還夠"),
            ).forEach { (ic, t, s) ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).clickable(role = Role.Button) { if (ic == "book") d.nav.go("corner/notes") else if (ic == "lamp") d.nav.go("together") else d.openApp("dex/" + mapOf("feather" to "feather", "leaf" to "leaf", "teacup" to "tea").getValue(ic)) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon(ic, null, size = 34.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(t, style = MaterialTheme.typography.titleSmall, color = p.ink); Text(s, style = MaterialTheme.typography.labelSmall, color = p.ink2) }
                    LifaIcon("chev", null, size = 16.dp, tint = p.ink3)
                }
            }
        }
    }
}

// ───────────────────────────── 泡茶小儀式 ─────────────────────────────

@Composable
private fun Brew(d: TeaData) {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    val teas = HerCornerBook.teas; val steps = HerCornerBook.steps
    val total = steps.sumOf { it.seconds }
    var tea by rememberSaveable { mutableStateOf(teas[0].id) }
    var start by rememberSaveable { mutableLongStateOf(0L) }
    var over by rememberSaveable { mutableStateOf(false) }
    val t = teas.first { it.id == tea }
    val now = rememberNow(start > 0 && !over, 250)
    val sec = if (start == 0L) 0f else if (over) total.toFloat() else ((now - start) / 1000f).coerceIn(0f, total.toFloat())
    var acc = 0; var idx = 0
    for ((i, s) in steps.withIndex()) { if (sec < acc + s.seconds || i == steps.lastIndex) { idx = i; break }; acc += s.seconds }
    val inStep = ((sec - acc) / steps[idx].seconds).coerceIn(0f, 1f)
    val view = LocalView.current
    val ctx = LocalContext.current
    DisposableEffect(start > 0) { view.keepScreenOn = start > 0; onDispose { view.keepScreenOn = false } }
    LaunchedEffect(start, idx) { if (start > 0 && !over) { SoundFx.play(if (idx == 0) Cue.OPEN else Cue.SOFT); Haptics.tick(ctx) } }
    LaunchedEffect(sec >= total) {
        if (start > 0 && sec >= total && !over) {
            over = true; SoundFx.play(Cue.GLOW); Haptics.success(ctx)
            d.vm.act("一起泡了${t.name}", "teacup") { teaCompany(3); kitDone("brew", 40, "sk_heal", 8, "light", "泡茶") }
        }
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        TeaTop("泡一杯茶", d, icon = "teapot")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Cup(t, idx, inStep, start > 0, over, Modifier.fillMaxWidth(0.86f).aspectRatio(1f))
            if (start == 0L) {
                Text("要泡哪一種？", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp))
                Row(Modifier.sideScroll().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { teas.forEach { x -> Chip(x.name, x.id == tea, { tea = x.id }) } }
                Text(t.say, style = MaterialTheme.typography.bodyMedium, color = p.ink2, textAlign = TextAlign.Center)
                NookButton("開始，三分鐘", { start = System.currentTimeMillis() }, Modifier.fillMaxWidth().padding(vertical = 18.dp), kind = ButtonKind.LEAF, icon = "teapot", big = true)
            } else if (!over) {
                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { steps.forEachIndexed { i, s -> Box(Modifier.clip(RoundedCornerShape(50)).background(if (i == idx) p.sel else p.surface).padding(horizontal = 14.dp, vertical = 6.dp)) { Text(s.name, style = MaterialTheme.typography.labelLarge, color = if (i == idx) p.onStar else if (i < idx) p.ink2 else p.ink3) } } }
                Crossfade(idx, label = "step") { i ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                        Text(steps[i].doIt, style = MaterialTheme.typography.titleMedium.copy(lineHeight = 28.sp), color = p.ink, textAlign = TextAlign.Center)
                        Row(Modifier.padding(top = 14.dp).clip(RoundedCornerShape(24.dp)).background(p.mix(her.color, 0.16f)).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { FaceDot(her, 30.dp); Spacer(Modifier.width(12.dp)); Text(steps[i].say, style = MaterialTheme.typography.bodyLarge, color = p.ink) }
                    }
                }
                Text(TimeUtil.mmss(((total - sec) * 1000).toLong()), style = MaterialTheme.typography.labelLarge, color = p.ink3, modifier = Modifier.padding(top = 14.dp))
                NookButton("先到這裡", { start = 0L }, Modifier.padding(top = 4.dp), kind = ButtonKind.GHOST, small = true)
            } else {
                Text(remember { HerCornerBook.done.random() }, style = MaterialTheme.typography.titleLarge.copy(lineHeight = 32.sp), color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
                Row(Modifier.padding(vertical = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("再坐一下", { d.nav.go("together") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "two")
                    NookButton("再泡一杯", { start = 0L; over = false }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "teapot")
                }
            }
        }
    }
}

/** 杯子：溫杯冒煙、葉子落下、水慢慢上升、茶色變深。外圈跟著吸氣吐氣。 */
@Composable
private fun Cup(t: HerCornerBook.Tea, step: Int, f: Float, on: Boolean, over: Boolean, modifier: Modifier) {
    val breath = rememberLoop(0f, 1f, 5000, enabled = on && !over, rest = 0.5f)
    val puff = rememberLoop(0f, 1f, 3600, reverse = false, linear = true)
    val soup = hexColor(t.soup); val leaf = hexColor(t.leaf)
    val level = when { over || step == 3 -> 1f; step == 2 -> f; else -> 0f }
    val deep = when { over -> 1f; step == 3 -> 0.25f + 0.75f * f; step == 2 -> 0.25f * f; else -> 0f }
    val ring = LifaTheme.colors.mix(soup, 0.30f)
    Canvas(modifier.semantics { contentDescription = "茶杯" }) {
        val w = size.width; val c = Offset(w / 2, w * 0.56f)
        val r = w * (0.36f + 0.07f * breath.value)
        drawCircle(ring.copy(alpha = 0.45f), r, c); drawCircle(ring.copy(alpha = 0.35f), r * 1.14f, c)
        // 熱氣
        if (on && (step == 0 || level > 0.3f)) for (i in 0..2) {
            val q = (puff.value + i / 3f) % 1f
            val x = c.x + (i - 1) * w * 0.09f + sin(q * 6 + i) * w * 0.02f
            drawLine(Color.White.copy(alpha = (1 - q) * 0.75f), Offset(x, c.y - w * (0.14f + q * 0.26f)), Offset(x + sin(q * 5f) * w * 0.02f, c.y - w * (0.20f + q * 0.28f)), w * 0.018f, StrokeCap.Round)
        }
        val body = Path().apply { moveTo(c.x - w * 0.22f, c.y - w * 0.13f); lineTo(c.x + w * 0.22f, c.y - w * 0.13f); quadraticTo(c.x + w * 0.20f, c.y + w * 0.16f, c.x + w * 0.11f, c.y + w * 0.19f); lineTo(c.x - w * 0.11f, c.y + w * 0.19f); quadraticTo(c.x - w * 0.20f, c.y + w * 0.16f, c.x - w * 0.22f, c.y - w * 0.13f); close() }
        drawOval(Color(0x335B4636), Offset(c.x - w * 0.17f, c.y + w * 0.165f), Size(w * 0.34f, w * 0.06f))
        drawPath(body, Color(0xFFFFFDF6))
        clipPath(body) {
            if (level > 0f) {
                val top = c.y + w * 0.17f - w * 0.25f * level
                drawRect(lerp(Color(0xFFEFF6F4), soup, deep).copy(alpha = 0.92f), Offset(0f, top), Size(w, w))
                drawOval(Color.White.copy(alpha = 0.25f), Offset(c.x - w * 0.16f, top + w * 0.012f), Size(w * 0.14f, w * 0.022f))
            }
            // 茶葉：先落到杯底，加水之後慢慢打開
            if (step >= 1 || over) for (i in 0 until 9) {
                val fall = if (step == 1 && !over) (f * 1.6f - i * 0.08f).coerceIn(0f, 1f) else 1f
                if (fall <= 0f) continue
                val open = if (step == 3 || over) 1f else if (step == 2) f * 0.6f else 0f
                val x = c.x + (i - 4) * w * 0.026f + sin(i * 2.3f) * w * 0.012f
                val y = c.y - w * 0.13f + fall * w * 0.285f - (if (open > 0) (i % 3) * w * 0.035f * open else 0f)
                rotate(i * 47f, Offset(x, y)) { drawOval(leaf, Offset(x - w * (0.012f + 0.014f * open), y - w * 0.006f), Size(w * (0.024f + 0.028f * open), w * (0.012f + 0.007f * open))) }
            }
            drawRect(Color(0x14000000), Offset(c.x + w * 0.12f, 0f), Size(w * 0.12f, w))
        }
        drawRoundRect(Color(0xFF8FCFC2), Offset(c.x - w * 0.215f, c.y - w * 0.02f), Size(w * 0.43f, w * 0.016f), CornerRadius(w * 0.01f))
        // 沖水
        if (on && !over && step == 2 && f < 0.92f) drawLine(Color(0xCCD9EEF2), Offset(c.x + w * 0.05f, c.y - w * 0.42f), Offset(c.x + w * 0.02f, c.y + w * 0.17f - w * 0.25f * level), w * 0.016f, StrokeCap.Round)
    }
}

// ───────────────────────────── 共筆手札 ─────────────────────────────

@Composable
private fun CoNotes(d: TeaData) {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    val list = d.vm.recs(KitRec.CONOTE).sortedByDescending { it.at }
    var kind by rememberSaveable { mutableStateOf("鳥") }
    var draw by remember { mutableStateOf(false) }
    var ref by rememberSaveable { mutableStateOf("") }
    var turn by rememberSaveable { mutableIntStateOf(0) }
    var own by remember { mutableStateOf(false) }
    val pick = rememberPhotoPick { ref = it }
    fun keep(line: String) {
        val r = RecordEntity(TimeUtil.newId("cn"), KitRec.CONOTE, title = kind, body = line, images = listOf(ref), at = TimeUtil.nowIso())
        ref = ""; own = false; SoundFx.play(Cue.STAMP)
        d.vm.act("手札多了一頁", "book") { save(r); teaCompany(2); kitDone("conote", 50, "sk_art", 10, "art", "共筆手札") }
    }
    Column(Modifier.fillMaxSize()) {
        TeaTop("共筆手札", d, icon = "book")
        LazyColumn(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item(key = "new") {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(p.mix(her.color, 0.16f)).padding(16.dp)) {
                    if (ref.isBlank()) {
                        Text("今天看到什麼？畫幾筆就好。", style = MaterialTheme.typography.titleMedium, color = p.ink)
                        Row(Modifier.sideScroll().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { HerCornerBook.noteKinds.forEach { k -> Chip(k, k == kind, { kind = k }) } }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("畫一頁", { draw = true }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "brush"); NookButton("放照片", pick, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "image") }
                    } else {
                        Pic(ref, Modifier.fillMaxWidth().aspectRatio(1.2f).clip(RoundedCornerShape(24.dp)), edge = 820)
                        Text("${her.name}看了一下，想在旁邊寫：", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                        val three = remember(kind, turn, ref) { HerCornerBook.noteLines(kind).shuffled(kotlin.random.Random(turn * 31L + ref.hashCode())).take(3) }
                        three.forEach { l -> Text(l, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(20.dp)).background(p.surface).clickable(role = Role.Button) { keep(l) }.padding(horizontal = 16.dp, vertical = 12.dp)) }
                        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { NookButton("換三句", { turn++ }, kind = ButtonKind.GHOST, icon = "refresh", small = true); NookButton("我替她寫", { own = true }, kind = ButtonKind.GHOST, icon = "edit", small = true); NookButton("不要這張", { ref = "" }, kind = ButtonKind.GHOST, icon = "x", small = true) }
                    }
                }
            }
            if (list.isEmpty()) item { TeaEmpty("book", "第一頁還空著", "畫得像不像都沒關係，她會認出來。") }
            list.forEach { r ->
                item(key = r.id) {
                    Row(Modifier.fillMaxWidth().animateItem().quickHold(r.title).clip(RoundedCornerShape(30.dp)).background(Color(0xFFFFF9EA)).border(6.dp, Color(0xFFB98A63), RoundedCornerShape(30.dp)).padding(14.dp).defaultMinSize(minHeight = 150.dp), verticalAlignment = Alignment.CenterVertically) {
                        Pic(r.images.firstOrNull().orEmpty(), Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(16.dp)), edge = 480, background = Color(0xFFFFFDF6))
                        Box(Modifier.padding(horizontal = 10.dp).width(2.dp).height(130.dp).background(Color(0x33B98A63)))
                        Column(Modifier.weight(1f)) {
                            Text("${r.title}・${TimeUtil.friendly(r.at).substringBefore(' ')}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA3825F))
                            Text(r.body, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 27.sp), color = Color(0xFF5B4636), modifier = Modifier.padding(top = 6.dp))
                            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { FaceDot(her, 22.dp); Spacer(Modifier.width(6.dp)); Text(her.name, style = MaterialTheme.typography.labelSmall, color = Color(0xFFA3825F), modifier = Modifier.weight(1f)); LifaIcon("x", "拿掉這一頁", Modifier.clip(CircleShape).clickable { LifaMessenger.ask("要把這一頁撕下來嗎？", listOf("撕下來", "留著"), who = her.name) { i -> if (i == 0) d.vm.delete(r) } }.padding(8.dp), size = 12.dp, tint = Color(0xFFC9AE8C)) }
                        }
                    }
                }
            }
        }
    }
    if (draw) DoodleDialog("", { ref = it; draw = false }, { draw = false }, aspect = 1.2f)
    if (own) TextEditSheet("她會怎麼寫？", "", "寫上去", { own = false }, lines = 2) { keep(it.trim()) }
}

// ───────────────────────────── 她的衣櫃 ─────────────────────────────

private val WEAR_SAY = listOf("她把袖子拉平，轉了一圈給你看。", "尺寸剛好。她問你怎麼知道的。", "她說今天出門會先去水邊，讓倒影也看一下。", "她把扇子換到左手，說這樣比較配。", "領口她扣到最上面一顆，看起來很精神。", "她在門口多站了一會兒，等你說好看。")

@Composable
private fun HerCloset(d: TeaData) {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    val list = d.vm.recs(KitRec.HERWEAR).sortedByDescending { it.at }
    val now = d.meta.r.d("wear")
    var draw by remember { mutableStateOf(false) }
    var ref by rememberSaveable { mutableStateOf("") }
    var say by remember { mutableStateOf("") }
    var idea by rememberSaveable { mutableStateOf(HerCornerBook.wearIdeas.random()) }
    val pick = rememberPhotoPick(0.8f) { ref = it }
    Column(Modifier.fillMaxSize()) {
        TeaTop("${her.name}的衣櫃", d, icon = "shirt")
        LazyVerticalGrid(GridCells.Fixed(2), contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 26.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "rail", span = { GridItemSpan(maxLineSpan) }) {
                BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1.05f).clip(RoundedCornerShape(36.dp))) {
                    val u = maxWidth / 720f
                    Pic("art:wardrobe", Modifier.fillMaxSize(), edge = 1200, alignment = Alignment.TopCenter)
                    list.take(3).forEachIndexed { i, w -> Pic(w.images.firstOrNull().orEmpty(), Modifier.offset(u * (112 + i * 168), u * 196).size(u * 160, u * 220).clip(RoundedCornerShape(u * 20)), edge = 480, background = Color.Transparent) }
                    if (list.isEmpty()) Text("三個衣架都空著，在等你畫的衣服", style = MaterialTheme.typography.titleSmall, color = Color(0xFF8A6A4A), modifier = Modifier.align(Alignment.Center).padding(top = 40.dp))
                }
            }
            item(key = "tools", span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (say.isNotBlank()) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.mix(her.color, 0.18f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) { FaceDot(her, 34.dp); Spacer(Modifier.width(12.dp)); Text(say, style = MaterialTheme.typography.bodyLarge, color = p.ink) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("畫一件", { draw = true }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "brush"); NookButton("放圖片", pick, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "image") }
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.HANGER); idea = HerCornerBook.wearIdeas.filter { it != idea }.random() }.padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                        LifaIcon("bulb", null, size = 28.dp)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text("不知道畫什麼的話", style = MaterialTheme.typography.labelSmall, color = p.ink3); Text(idea, style = MaterialTheme.typography.titleSmall, color = p.ink) }
                        LifaIcon("refresh", "換一題", size = 18.dp, tint = p.ink3)
                    }
                }
            }
            items(list, key = { it.id }) { w ->
                val on = w.id == now
                Column(Modifier.clip(RoundedCornerShape(28.dp)).background(if (on) p.sel else p.surface).padding(8.dp)) {
                    Pic(w.images.firstOrNull().orEmpty(), Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(22.dp)), edge = 480)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(w.title, style = MaterialTheme.typography.titleSmall, color = if (on) p.onStar else p.ink, modifier = Modifier.weight(1f).padding(8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        LifaIcon("x", "拿掉", Modifier.clip(CircleShape).clickable { d.vm.delete(w) }.padding(9.dp), size = 12.dp, tint = p.ink3)
                    }
                    NookButton(if (on) "今天穿這件" else "換這件", { SoundFx.play(Cue.HANGER); d.vm.exec { teaSet("wear" to if (on) "" else w.id) }; if (!on) say = WEAR_SAY.random() }, Modifier.fillMaxWidth(), kind = if (on) ButtonKind.LEAF else ButtonKind.SOFT, icon = if (on) "check" else "shirt", small = true)
                }
            }
        }
    }
    if (draw) DoodleDialog("", { ref = it; draw = false }, { draw = false }, aspect = 0.8f)
    if (ref.isNotBlank()) TextEditSheet("這件叫什麼？", "", "掛進去", { ref = "" }, lines = 1) { t ->
        val r = RecordEntity(TimeUtil.newId("hw"), KitRec.HERWEAR, title = t.trim().take(14), images = listOf(ref), at = TimeUtil.nowIso())
        ref = ""; d.vm.act("掛進衣櫃了", "shirt") { save(r); teaCompany(2); kitDone("herwear", 50, "sk_art", 10, "art", "她的衣櫃") }
    }
}

// ───────────────────────────── 學堂課本 ─────────────────────────────

@Composable
private fun Lessons(d: TeaData) {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    val done = d.vm.recs(KitRec.LESSON).map { it.refId }.toSet()
    var cid by rememberSaveable { mutableStateOf("money") }
    val c = HerCornerBook.courses.first { it.id == cid }
    var open by rememberSaveable(cid) { mutableStateOf(c.lessons.firstOrNull { it.id !in done }?.id ?: "") }
    var rename by remember { mutableStateOf(false) }
    val name = d.meta.r.d("course_$cid").ifBlank { c.name }
    Column(Modifier.fillMaxSize()) {
        TeaTop("學堂課本", d, icon = "school") { Text("${done.size} / ${HerCornerBook.courses.sumOf { it.lessons.size }}", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(end = 8.dp)) }
        LazyColumn(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { ChoiceChipRow(HerCornerBook.courses.map { ChipOption(it.id, d.meta.r.d("course_${it.id}").ifBlank { it.name }, it.icon, it.lessons.count { l -> l.id !in done }) }, cid, { cid = it }) }
            item(key = "lead_$cid") {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(p.mix(hexColor(c.colorHex), 0.22f)).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("《$name》", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f)); LifaIcon("edit", "改課名", Modifier.clip(CircleShape).clickable { rename = true }.padding(8.dp), size = 18.dp, tint = p.ink3) }
                    Text(c.lead, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
                    LifaProgressBar(c.lessons.count { it.id in done } / c.lessons.size.toFloat(), color = hexColor(c.colorHex))
                }
            }
            c.lessons.forEachIndexed { i, l ->
                item(key = l.id) {
                    val on = open == l.id; val ok = l.id in done
                    Column(Modifier.fillMaxWidth().animateItem().clip(RoundedCornerShape(28.dp)).background(p.surface).clickable(remember { MutableInteractionSource() }, null) { SoundFx.step(i); open = if (on) "" else l.id }.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(38.dp).clip(CircleShape).background(if (ok) p.leaf else p.mix(hexColor(c.colorHex), 0.3f)), contentAlignment = Alignment.Center) { if (ok) LifaIcon("check", null, size = 20.dp, tint = Color.White) else Text("${i + 1}", style = MaterialTheme.typography.titleSmall, color = p.ink) }
                            Text(l.title, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f).padding(start = 12.dp))
                        }
                        AnimatedVisibility(on) {
                            Column(Modifier.padding(top = 12.dp)) {
                                l.text.forEach { Text(it, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp), color = p.ink, modifier = Modifier.padding(bottom = 8.dp)) }
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface2).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("feather", null, size = 24.dp); Spacer(Modifier.width(10.dp)); Text("小練習：${l.act}", style = MaterialTheme.typography.bodyMedium, color = p.ink) }
                                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NookButton("去試試看", { d.openApp(l.route) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "chev")
                                    NookButton(if (ok) "讀過了" else "讀完了", { if (!ok) { SoundFx.play(Cue.PAGE); d.vm.act("《$name》第 ${i + 1} 課", "school") { lessonDone(l.id, l.title) }; open = c.lessons.getOrNull(i + 1)?.id.orEmpty() } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check", enabled = !ok)
                                }
                            }
                        }
                    }
                }
            }
            if (c.lessons.all { it.id in done }) item(key = "grad") { Text("這門課修完了。${her.name}在名冊上替你蓋了一個章。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(14.dp)) }
        }
    }
    if (rename) TextEditSheet("這門課叫什麼？", name, "收好", { rename = false }, lines = 1) { t -> d.vm.exec { teaSet("course_$cid" to t.trim().take(12)) }; rename = false }
}

// ───────────────────────────── 睡前一頁 ─────────────────────────────

internal fun Context.activity(): Activity? { var c: Context? = this; while (c is ContextWrapper) { if (c is Activity) return c; c = c.baseContext }; return null }

@Composable
private fun Nights(d: TeaData) {
    val p = LifaTheme.colors
    var read by rememberSaveable { mutableIntStateOf(-1) }
    var music by rememberSaveable { mutableStateOf(false) }
    val tonight = (TimeUtil.today().toEpochDay() % HerCornerBook.nights.size).toInt()
    if (read >= 0) { NightReader(HerCornerBook.nights[read], music) { read = -1 }; return }
    Column(Modifier.fillMaxSize()) {
        TeaTop("睡前一頁", d, icon = "moon")
        LazyVerticalGrid(GridCells.Fixed(3), contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 26.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                val n = HerCornerBook.nights[tonight]
                Box(Modifier.fillMaxWidth().aspectRatio(1.5f).clip(RoundedCornerShape(34.dp)).clickable(role = Role.Button) { SoundFx.play(Cue.SOFT); read = tonight }) {
                    Pic("art:${n.art}", Modifier.fillMaxSize(), edge = 820)
                    Column(Modifier.align(Alignment.BottomStart).padding(14.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xE6FFFDF4)).padding(horizontal = 16.dp, vertical = 10.dp)) { Text("今晚：${n.title}", style = MaterialTheme.typography.titleMedium, color = Color(0xFF5B4636)); Text("六行，唸完畫面會自己變暗", style = MaterialTheme.typography.labelSmall, color = Color(0xFF8A715B)) }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { Row { Chip("放「守夜燈」，十分鐘後停", music, { music = !music }, icon = "moon") } }
            items(HerCornerBook.nights.indices.toList(), key = { it }) { i ->
                val n = HerCornerBook.nights[i]
                Column(Modifier.clip(RoundedCornerShape(24.dp)).background(p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.SOFT); read = i }.padding(6.dp)) {
                    Pic("art:${n.art}", Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(19.dp)), edge = 220)
                    Text(n.title, style = MaterialTheme.typography.labelMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(6.dp))
                }
            }
        }
    }
}

/** 一行一行浮出來；唸完之後畫面在二十秒裡慢慢變暗，手機亮度也一起降，碰一下就回來。 */
@Composable
private fun NightReader(n: HerCornerBook.Night, music: Boolean, onClose: () -> Unit) {
    var shown by rememberSaveable { mutableIntStateOf(1) }
    val dark = remember { Animatable(0f) }
    val act = LocalContext.current.activity()
    val view = LocalView.current
    var bright by remember { mutableFloatStateOf(-1f) }
    BackHandler { onClose() }
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        if (music) MusicBox.play("lamp", 10)
        onDispose { view.keepScreenOn = false; act?.window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = -1f } } }
    }
    LaunchedEffect(shown) {
        if (shown < n.lines.size) { delay(6500); shown++ }
        else { delay(7000); dark.animateTo(1f, tween(20_000, easing = LinearEasing)); view.keepScreenOn = false }
    }
    // 亮度跟著畫面一起降，一格一格，不會突然變黑
    LaunchedEffect(Unit) { while (true) { val v = dark.value; if (v > 0f) { val b = (0.35f * (1 - v)).coerceAtLeast(0.01f); if (kotlin.math.abs(b - bright) > 0.01f) { bright = b; act?.window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = b } } } }; delay(250) } }
    Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { if (dark.value > 0f) onClose() else if (shown < n.lines.size) shown++ }) {
        app.everley.lifaos.ui.components.BarsTone(true)
        Pic("art:${n.art}", Modifier.fillMaxSize().bleedBars(), edge = 1200)
        Box(Modifier.fillMaxSize().bleedBars().background(Color(0xB3171527)))
        Column(Modifier.fillMaxSize().padding(horizontal = 34.dp), verticalArrangement = Arrangement.Center) {
            Text(n.title, style = MaterialTheme.typography.titleLarge, color = Color(0xFFFFE7B0), modifier = Modifier.padding(bottom = 24.dp))
            n.lines.forEachIndexed { i, l ->
                AnimatedVisibility(i < shown, enter = androidx.compose.animation.fadeIn(tween(1600))) { Text(l, style = MaterialTheme.typography.titleMedium.copy(lineHeight = 34.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = Color(0xFFFFF8E8), modifier = Modifier.padding(bottom = 14.dp)) }
            }
        }
        Box(Modifier.fillMaxSize().bleedBars().graphicsLayer { alpha = dark.value }.background(Color.Black))
    }
}

// ───────────────────────────── 八音盒 ─────────────────────────────

@Composable
private fun BoxPage(d: TeaData) {
    val p = LifaTheme.colors
    val now by MusicBox.playing.collectAsStateWithLifecycle()
    var min by rememberSaveable { mutableIntStateOf(0) }
    val ctx = LocalContext.current
    var turn by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(now) { while (now.isNotBlank()) { turn = MusicBox.progress; delay(120) }; turn = 0f }
    val bob = rememberLoop(0f, -1f, 1800, enabled = now.isNotBlank())
    Column(Modifier.fillMaxSize()) {
        TeaTop("八音盒", d, icon = "bell")
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp).padding(bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth(0.72f), contentAlignment = Alignment.Center) {
                RingProgress(turn, Modifier.fillMaxWidth(), color = LocalCast.current.her.color, stroke = 9.dp)
                Pic("art:music_box", Modifier.fillMaxWidth(0.84f).aspectRatio(1f).graphicsLayer { translationY = bob.value * 5.dp.toPx() }.clip(CircleShape), edge = 820)
            }
            Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(0 to "一直放", 10 to "10 分鐘", 20 to "20 分鐘", 40 to "40 分鐘").forEach { (m, l) -> Chip(l, m == min, { min = m; if (now.isNotBlank()) MusicBox.play(now, m) }) } }
            MusicBox.tunes.forEach { t ->
                val on = t.id == now
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(if (on) p.sel else p.surface).clickable(role = Role.Button) { Haptics.tap(ctx); if (!on) NoisePlayer.stop(); MusicBox.toggle(t.id, min) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(50.dp).clip(CircleShape).background(if (on) Color(0x66FFFFFF) else p.surface2), contentAlignment = Alignment.Center) { LifaIcon(if (on) "pause" else "play", if (on) "停" else "放", size = 24.dp, tint = if (on) p.onStar else p.ink) }
                    Column(Modifier.weight(1f).padding(start = 14.dp)) { Text(t.name, style = MaterialTheme.typography.titleMedium, color = if (on) p.onStar else p.ink); Text(t.sub, style = MaterialTheme.typography.labelSmall, color = if (on) p.onStar else p.ink2) }
                }
            }
            Text("離開這一頁也會繼續放。到時間會慢慢變小聲，再停。", style = MaterialTheme.typography.labelMedium, color = p.ink3, textAlign = TextAlign.Center)
        }
    }
}

// ───────────────────────────── 霖蘅來電 ─────────────────────────────

@Composable
private fun Calls(d: TeaData, arg: String) {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    var id by rememberSaveable { mutableStateOf(arg) }
    var ringing by rememberSaveable { mutableStateOf(true) }
    val c = HerCornerBook.calls.firstOrNull { it.id == id }
    if (c != null) {
        BackHandler { id = ""; ringing = true }
        if (ringing) Ringing(c, her, onYes = { ringing = false }, onNo = { id = "" }) else InCall(d, c, her) { id = ""; ringing = true }
        return
    }
    Column(Modifier.fillMaxSize()) {
        TeaTop("${her.name}來電", d, icon = "phone")
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp).padding(bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HerCornerBook.calls.forEach { x ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.CLOCK); ringing = true; id = x.id }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pic("art:${x.art}", Modifier.size(84.dp).clip(RoundedCornerShape(24.dp)), edge = 220)
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) { Text(x.name, style = MaterialTheme.typography.titleLarge, color = p.ink); Text(x.sub, style = MaterialTheme.typography.bodyMedium, color = p.ink2) }
                    Box(Modifier.size(50.dp).clip(CircleShape).background(p.leaf), contentAlignment = Alignment.Center) { LifaIcon("phone", null, size = 26.dp, tint = Color.White) }
                }
            }
            Text("這是 App 裡事先寫好的話，不會真的撥電話出去，也不用網路。", style = MaterialTheme.typography.labelMedium, color = p.ink3, modifier = Modifier.padding(horizontal = 8.dp))
        }
    }
}

@Composable
private fun Ringing(c: HerCornerBook.Call, her: Face, onYes: () -> Unit, onNo: () -> Unit) {
    val ctx = LocalContext.current
    val wave = rememberLoop(0f, 1f, 2200, reverse = false, linear = true)
    LaunchedEffect(Unit) { repeat(8) { SoundFx.play(Cue.R_HER); Haptics.success(ctx); delay(2300) } }
    Box(Modifier.fillMaxSize()) {
        app.everley.lifaos.ui.components.BarsTone(true)
        Pic("art:${c.art}", Modifier.fillMaxSize().bleedBars(), edge = 820)
        Box(Modifier.fillMaxSize().bleedBars().background(Color(0x99221F3A)))
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(0.7f))
            Box(contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(250.dp)) { for (k in 0..1) { val v = (wave.value + k * 0.5f) % 1f; drawCircle(her.color.copy(alpha = (1 - v) * 0.5f), 66.dp.toPx() + v * 56.dp.toPx(), style = Stroke(5.dp.toPx())) } }
                FaceDot(her, 128.dp)
            }
            Text(her.name, style = MaterialTheme.typography.displaySmall, color = Color.White)
            Text(when (c.id) { "walk" -> "想陪你走一段路"; "wake" -> "來叫你起床了"; "night" -> "聽說你睡不著"; else -> "想跟你一起收東西" }, style = MaterialTheme.typography.titleMedium, color = Color(0xE6FFFFFF), modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth().padding(bottom = 26.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf(Triple("x", "先不接", onNo), Triple("phone", "接起來", onYes)).forEachIndexed { i, (ic, l, f) ->
                    val src = remember { MutableInteractionSource() }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(84.dp).squish(src, 0.88f).clip(CircleShape).background(if (i == 0) Color(0xFFE98A82) else Color(0xFF6BBF6A)).clickable(src, null, role = Role.Button, onClick = f).semantics { contentDescription = l }, contentAlignment = Alignment.Center) { LifaIcon(ic, null, size = 38.dp, tint = Color.White) }
                        Text(l, style = MaterialTheme.typography.titleSmall, color = Color.White, modifier = Modifier.padding(top = 10.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun InCall(d: TeaData, c: HerCornerBook.Call, her: Face, onEnd: () -> Unit) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val from = rememberSaveable { System.currentTimeMillis() }
    val now = rememberNow(true, 1000)
    var i by rememberSaveable { mutableIntStateOf(-1) }
    var bye by rememberSaveable { mutableStateOf(false) }
    val all = remember { listOf(c.hi) + c.lines }
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
    LaunchedEffect(i, bye) {
        if (bye) { delay(5200); val m = ((System.currentTimeMillis() - from) / 60_000L).toInt().coerceIn(1, 60); d.vm.act("和${her.name}講了 $m 分鐘", "phone") { teaCompany(m); kitDone("call", 40, "sk_social", 6, "light", "霖蘅來電") }; onEnd(); return@LaunchedEffect }
        if (i < 0) { delay(900); i = 0; SoundFx.play(Cue.SOFT); return@LaunchedEffect }
        delay(if (c.id == "night") 17_000 else 13_000)
        // 說完一輪就從第二句再來，直到你掛電話
        i = if (i < all.lastIndex) i + 1 else 1
        SoundFx.play(Cue.SOFT)
    }
    Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null, onClickLabel = "下一句") { if (!bye) { i = if (i < all.lastIndex) i + 1 else 1; SoundFx.play(Cue.TAP) } }) {
        app.everley.lifaos.ui.components.BarsTone(true)
        Pic("art:${c.art}", Modifier.fillMaxSize().bleedBars(), edge = 820)
        Box(Modifier.fillMaxSize().bleedBars().background(Color(if (c.id == "night") 0xCC171527 else 0xA6221F3A)))
        Column(Modifier.fillMaxSize().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                FaceDot(her, 54.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Text(her.name, style = MaterialTheme.typography.titleLarge, color = Color.White); Text(TimeUtil.mmss(now - from), style = MaterialTheme.typography.labelLarge, color = Color(0xCCFFFFFF)) }
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Crossfade(if (bye) -9 else i, animationSpec = tween(900), label = "say") { k ->
                    Text(if (k == -9) c.bye else all.getOrElse(k) { "" }, style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 44.sp), color = Color(0xFFFFFDF4), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp))
                }
            }
            if (c.id == "walk") Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("覺得不對勁，撥 110", { runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:110")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }, Modifier.weight(1.4f), kind = ButtonKind.STAR, icon = "phone")
                NookButton("平安卡", { d.openApp("safety") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "buoy")
            }
            val src = remember { MutableInteractionSource() }
            Box(Modifier.size(80.dp).squish(src, 0.88f).clip(CircleShape).background(Color(0xFFE98A82)).clickable(src, null, role = Role.Button) { if (!bye) { SoundFx.play(Cue.BACK); bye = true } }.semantics { contentDescription = "掛電話" }, contentAlignment = Alignment.Center) { LifaIcon("phone", null, Modifier.graphicsLayer { rotationZ = 135f }, size = 36.dp, tint = Color.White) }
            Text("碰一下畫面，換下一句", style = MaterialTheme.typography.labelMedium, color = Color(0x99FFFFFF), modifier = Modifier.padding(top = 12.dp))
        }
    }
}
