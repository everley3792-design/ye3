// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/TeaStory.kt
package app.everley.lifaos.ui.screens.tea

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import app.everley.lifaos.ui.components.sideScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.SocialMessageEntity
import app.everley.lifaos.data.local.entity.SocialPostEntity
import app.everley.lifaos.data.local.entity.TeaState
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import app.everley.lifaos.data.repository.CLOSE

/** 看限時動態：點右邊下一則、左邊上一則、按住暫停、往下滑關掉。who 也可以是「hl:精選名稱」。 */
@Composable
fun TeaStory(d: TeaData, who: String) {
    val list = remember(who) { if (who.startsWith("hl:")) d.posts.filter { it.highlight == who.removePrefix("hl:") && it.state != TeaState.DRAFT }.sortedBy { it.at } else d.stories(who) }
    if (list.isEmpty()) { LaunchedEffect(Unit) { d.nav.back() }; return }
    val cast = LocalCast.current
    val p = LifaTheme.colors
    var i by remember { mutableIntStateOf(list.indexOfFirst { !it.seen }.coerceAtLeast(0)) }
    var hold by remember { mutableStateOf(false) }
    var reply by rememberSaveable { mutableStateOf("") }
    var typing by remember { mutableStateOf(reply.isNotEmpty()) }
    var pull by remember { mutableFloatStateOf(0f) }
    var menu by remember { mutableStateOf(false) }
    val x = d.posts.firstOrNull { it.id == list[i].id } ?: list[i]
    val bar = remember(i) { Animatable(0f) }
    fun next() { if (i < list.lastIndex) i++ else d.nav.back() }
    LaunchedEffect(i, hold, typing, menu) {
        if (!x.seen) d.vm.exec { save(x.copy(seen = true)) }
        if (hold || typing || menu) return@LaunchedEffect
        bar.animateTo(1f, tween(((1f - bar.value) * 6500).toInt().coerceAtLeast(1), easing = LinearEasing))
        next()
    }
    val f = cast.of(x.author, x.asId)
    Box(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp).graphicsLayer { translationY = pull; alpha = 1f - (pull / 1400f).coerceIn(0f, 0.6f) }.clip(RoundedCornerShape(34.dp)).background(hexColor(x.bg.ifBlank { "#5B4636" }))) {
        if (x.images.isNotEmpty()) {
            Pic(x.images.first(), Modifier.fillMaxSize().blur(26.dp), edge = 220)
            Box(Modifier.fillMaxSize().background(Color(0x33402F20)))
            Pic(x.images.first(), Modifier.fillMaxWidth().align(Alignment.Center).padding(horizontal = 14.dp).height(400.dp).clip(RoundedCornerShape(26.dp)), edge = 1200)
        }
        Box(Modifier.fillMaxSize().pointerInput(list.size) {
            detectTapGestures(onPress = { hold = true; tryAwaitRelease(); hold = false }, onTap = { o -> if (o.x < size.width * 0.3f) { if (i > 0) i-- } else next() })
        }.pointerInput(Unit) { detectVerticalDragGestures(onDragEnd = { if (pull > 260f) d.nav.back() else pull = 0f }, onDragCancel = { pull = 0f }) { _, dy -> pull = (pull + dy).coerceAtLeast(0f) } })
        Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0x66402F20), Color.Transparent))).padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                list.indices.forEach { k -> Box(Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(50)).background(Color(0x66FFFFFF))) { Box(Modifier.fillMaxHeight().fillMaxWidth(if (k < i) 1f else if (k == i) bar.value else 0f).clip(RoundedCornerShape(50)).background(Color(0xFFFFFDF4))) } }
            }
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                FaceDot(f, 40.dp); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) { Text(f.name, style = MaterialTheme.typography.titleMedium, color = Color(0xFFFFFDF4)); Row(verticalAlignment = Alignment.CenterVertically) { Text(teaAgo(x.at), style = MaterialTheme.typography.labelSmall, color = Color(0xDDFFFDF4)); if (CLOSE in x.tags) Text("★ 摯友", Modifier.padding(start = 8.dp).clip(RoundedCornerShape(50)).background(Color(0xFF5CB26A)).padding(horizontal = 8.dp, vertical = 1.dp), style = MaterialTheme.typography.labelSmall, color = Color.White) } }
                Box(Modifier.size(44.dp).clip(CircleShape).clickable { menu = true }, contentAlignment = Alignment.Center) { LifaIcon("dots", "更多", size = 22.dp, tint = Color.White) }
                Box(Modifier.size(44.dp).clip(CircleShape).clickable { SoundFx.play(Cue.BACK); d.nav.back() }, contentAlignment = Alignment.Center) { LifaIcon("x", "關閉", size = 22.dp, tint = Color.White) }
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().imePadding().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (x.text.isNotBlank()) Text(
                x.text, Modifier.padding(bottom = 12.dp).clip(RoundedCornerShape(22.dp)).background(if (x.images.isEmpty()) Color.Transparent else Color(0xE6FFFDF4)).padding(horizontal = 18.dp, vertical = 12.dp),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = if (x.images.isEmpty() && x.text.length <= 6) 60.sp else 20.sp, lineHeight = if (x.images.isEmpty() && x.text.length <= 6) 74.sp else 30.sp), color = Color(0xFF5B4636), textAlign = TextAlign.Center,
            )
            StoryExtra(x, d) { hold = it }
            if (x.author == TeaWho.ME) SeenBy(x) { hold = it } else if (reply.isEmpty()) Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("好可愛", "哈哈哈", "抱一個", "想去！", "再多拍一點", "我也要").forEach { t -> Text(t, Modifier.clip(RoundedCornerShape(50)).background(Color(0xCCFFFDF4)).clickable { sendReply(d, x, t) }.padding(horizontal = 14.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge, color = Color(0xFF5B4636)) } }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TeaField(reply, { reply = it; typing = it.isNotEmpty() }, if (x.author == TeaWho.ME) "她會怎麼回你？" else "回她一句", Modifier.weight(1f), background = Color(0xE6FFFDF4), onSend = { sendReply(d, x, reply); reply = ""; typing = false })
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(50.dp).clip(CircleShape).background(Color(0xE6FFFDF4)).clickable { SoundFx.play(Cue.LIKE); d.vm.exec { save(if (x.author == TeaWho.ME) x.copy(likedHer = !x.likedHer) else x.copy(likedMe = !x.likedMe)) } }, contentAlignment = Alignment.Center) {
                    LifaIcon("leaf", "喜歡", Modifier.graphicsLayer { alpha = if (x.likedMe || x.likedHer) 1f else 0.4f }, size = 28.dp)
                }
                if (reply.isNotBlank()) { Spacer(Modifier.width(8.dp)); Box(Modifier.size(50.dp).clip(CircleShape).background(p.leaf).clickable { sendReply(d, x, reply); reply = ""; typing = false }, contentAlignment = Alignment.Center) { LifaIcon("send", "送出", size = 24.dp, tint = Color.White) } }
            }
        }
    }
    if (menu) PostMenu(x, d) { menu = false }
}

private fun sendReply(d: TeaData, x: SocialPostEntity, t: String) {
    if (t.isBlank()) return
    SoundFx.play(Cue.MSG_OUT)
    d.vm.exec { save(SocialMessageEntity(TimeUtil.newId("sm"), if (x.author == TeaWho.ME) TeaWho.HER else TeaWho.ME, t.trim(), postId = x.id, source = if (x.author == TeaWho.ME) "proxy" else "me", at = TimeUtil.nowIso(), asId = if (x.author == TeaWho.ME) "" else d.who.tea.id)) }
    d.nav.go("chat")
}

@Composable
private fun StoryExtra(x: SocialPostEntity, d: TeaData, onHold: (Boolean) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val cast = LocalCast.current
    val ink = Color(0xFF5B4636)
    val box = Modifier.padding(bottom = 12.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xF2FFFDF4)).padding(16.dp)
    val fm = LocalFans.current; val fans = fm != null && fm.crowd && CLOSE !in x.tags; val pct = remember(x.id) { app.everley.lifaos.data.content.FanSim.votes(x.id, x.poll.size - 1) }
    if (x.poll.size >= 3) Column(box, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(x.poll[0], style = MaterialTheme.typography.titleMedium, color = ink)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            x.poll.drop(1).forEachIndexed { k, o ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(if (x.pollMine == k || x.pollHers == k) Color(0xFFFFDD57) else Color(0xFFF7EDCF)).clickable { SoundFx.play(Cue.PICK); d.act.vote(x, k) }.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(o, style = MaterialTheme.typography.titleSmall, color = ink); if (fans && x.pollMine >= 0) Text("${pct.getOrElse(k) { 0 }}%", style = MaterialTheme.typography.labelMedium, color = Color(0xFF86725E))
                    Row { if (x.pollMine == k) FaceDot(cast.me, 22.dp); if (x.pollHers == k) FaceDot(cast.her, 22.dp) }
                }
            }
        }
        Text(if (x.pollMine < 0) "先選你的" else if (x.pollHers < 0) "再替${cast.her.name}選一個" else "兩個人都選好了", style = MaterialTheme.typography.labelSmall, color = Color(0xFF86725E))
    }
    val c = x.card.split('|')
    when (c[0]) {
        "song" -> Row(box.clickable { SoundFx.play(Cue.OPEN); app.everley.lifaos.ui.screens.life.NowPlaying.play(ctx, app.everley.lifaos.net.Song(c.getOrElse(1) { "" }, c.getOrElse(2) { "" }, c.getOrElse(3) { "" }, "")) }, verticalAlignment = Alignment.CenterVertically) { app.everley.lifaos.ui.screens.life.Disc(48, c.getOrElse(1) { "" }, true); Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(c.getOrElse(1) { "" }, style = MaterialTheme.typography.titleMedium, color = ink); Text(c.getOrElse(2) { "" }, style = MaterialTheme.typography.bodySmall, color = Color(0xFF86725E)) }; LifaIcon("play", "放這首歌", size = 24.dp) }
        "temp" -> Column(box) { Text(c.getOrElse(1) { "" }, style = MaterialTheme.typography.titleSmall, color = ink); val v = (c.getOrNull(2)?.toIntOrNull() ?: 50) / 100f; Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(20.dp).clip(RoundedCornerShape(50)).background(Color(0xFFCFE8F5))) { Box(Modifier.fillMaxHeight().fillMaxWidth(v).clip(RoundedCornerShape(50)).background(Brush.horizontalGradient(listOf(Color(0xFF8CCBE0), Color(0xFFF9A3B8), Color(0xFFF97A68))))) } }
        "ask" -> Column(box) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("bubble", null, size = 24.dp); Text("　" + c.getOrElse(1) { "" }, style = MaterialTheme.typography.titleMedium, color = ink) }; if (x.author == TeaWho.ME && fans) Asked(x, d, onHold) else Text("在下面回一句，會送到私訊。", style = MaterialTheme.typography.labelSmall, color = Color(0xFF86725E), modifier = Modifier.padding(top = 4.dp)) }
        "count" -> Column(box, horizontalAlignment = Alignment.CenterHorizontally) {
            val day = runCatching { java.time.LocalDate.parse(c.getOrElse(2) { "" }) }.getOrNull()
            Text(c.getOrElse(1) { "" }.ifBlank { "那一天" }, style = MaterialTheme.typography.titleMedium, color = ink)
            Text(if (day == null) "日期還沒填" else TimeUtil.daysBetween(TimeUtil.today(), day).let { n -> if (n > 0) "還有 $n 天" else if (n == 0L) "就是今天" else "已經到了" }, style = MaterialTheme.typography.headlineMedium, color = ink)
        }
    }
}

/** 自己的限時動態：誰看過了 */
@Composable
private fun SeenBy(x: SocialPostEntity, onHold: (Boolean) -> Unit) {
    val m = LocalFans.current ?: return; if (!m.crowd) return; val p = LifaTheme.colors; val t = app.everley.lifaos.ui.screens.common.rememberMinute(); val min = remember(x.id, t) { minutesSince(x.at) }; val close = CLOSE in x.tags; var open by remember { mutableStateOf(false) }
    val n = app.everley.lifaos.data.content.FanSim.views(x.id, m.myFans, min, close); val l = remember(x.id, min) { if (close) emptyList() else app.everley.lifaos.data.content.FanSim.viewers(x.id, min, app.everley.lifaos.data.content.LifeBook.pack) }; val her = LocalCast.current.her
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(50)).clickable { open = true }.padding(4.dp), verticalAlignment = Alignment.CenterVertically) { FaceDot(her, 28.dp); l.take(3).forEach { (f, _) -> FaceDot(fanFace(f), 28.dp, Modifier.offset(x = (-8).dp)) }; Text("  $n 個人看過", style = MaterialTheme.typography.labelLarge, color = Color.White) }
    // 打開名單的時候，限動先停住
    LaunchedEffect(open) { onHold(open) }
    if (open) { TeaSheet({ open = false }) { Text("$n 個人看過", style = MaterialTheme.typography.titleLarge, color = p.ink); androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().height(420.dp).padding(top = 10.dp)) { item { Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { FaceDot(her, 44.dp); Text(her.name, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f).padding(start = 12.dp)); if (x.likedHer) LifaIcon("leaf", "按了葉子", size = 22.dp) } }; items(l.size) { i -> val (f, k) = l[i]; Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { FaceDot(fanFace(f), 44.dp); Text(f.name, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f).padding(start = 12.dp)); if (k) LifaIcon("leaf", "按了葉子", size = 22.dp) } }; if (n > l.size + 1) item { app.everley.lifaos.ui.screens.common.Hint("還有 ${n - l.size - 1} 個人，悄悄看完就走了。") } } } }
}

/** 問答貼紙收到的問題，點一題就能用新的限動回答 */
@Composable
private fun Asked(x: SocialPostEntity, d: TeaData, onHold: (Boolean) -> Unit) {
    val t = app.everley.lifaos.ui.screens.common.rememberMinute(); val l = remember(x.id, t) { app.everley.lifaos.data.content.FanSim.asks(x.id, minutesSince(x.at), app.everley.lifaos.data.content.LifeBook.pack) }; var pick by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(pick) { onHold(pick != null) }
    if (l.isEmpty()) Text("等一下就會有人來問。", style = MaterialTheme.typography.labelMedium, color = Color(0xFF86725E), modifier = Modifier.padding(top = 6.dp))
    Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { l.forEach { (f, q) -> Column(Modifier.width(150.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFFF7EDCF)).clickable { pick = q }.padding(12.dp)) { Text(f.name, style = MaterialTheme.typography.labelSmall, color = Color(0xFF86725E), maxLines = 1); Text(q, style = MaterialTheme.typography.titleSmall, color = Color(0xFF5B4636)) } } }
    pick?.let { q -> TextEditSheet(q, "", "貼成限動回答", { pick = null }, 3) { a -> val now = TimeUtil.nowIso(); d.vm.exec { save(SocialPostEntity(TimeUtil.newId("sp"), TeaWho.ME, "story", "Q：$q\n\n${a.trim()}", bg = "#FFE9A8", state = TeaState.LIVE, source = "me", seen = true, at = now, expireAt = TimeUtil.isoPlusHours(24), asId = d.who.tea.id)) }; SoundFx.play(Cue.POST); pick = null } }
}
