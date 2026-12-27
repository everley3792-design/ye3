// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/TeaTogether.kt
package app.everley.lifaos.ui.screens.tea

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.NoisePlayer
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.SocialPostEntity
import app.everley.lifaos.data.local.entity.TeaState
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.data.preferences.NoiseKind
import app.everley.lifaos.data.repository.practiceSkill
import app.everley.lifaos.data.repository.teaCompany
import app.everley.lifaos.data.repository.teaReact
import app.everley.lifaos.data.repository.teaSet
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.RingProgress
import app.everley.lifaos.ui.components.rememberLoop
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.screens.common.rememberNow
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

/** 一起做的事：圖、場景、她在旁邊會說的話、連動的技能。 */
class TeaDo(val id: String, val name: String, val art: String, val noise: NoiseKind, val skill: String, private val base: List<String>) { val lines: List<String> get() = base + app.everley.lifaos.data.content.TeaMore.more.sit[id].orEmpty() }

val TEA_DOS = listOf(
    TeaDo("tea", "喝茶", "tea_two", NoiseKind.FIRE, "sk_heal", listOf("水剛好。第一泡我先倒掉了，這一杯是你的。", "杯子轉過來的這一面比較不燙。", "第二泡開始有桂花的味道了。", "你可以不用說話，茶也不會問。", "葉子沉下去三片，還有一片在考慮。", "涼了我再添。")),
    TeaDo("read", "看書", "library", NoiseKind.BROWN, "sk_write", listOf("我翻到一百二十六頁。你呢？", "這一頁的插圖，畫了一隻不存在的鳥。", "書籤借你一張，是去年的葉子。", "遇到不會的字，先跳過去也可以。", "剛才那一段，我看了兩次。", "翻頁的聲音很好聽。")),
    TeaDo("draw", "畫畫", "desk", NoiseKind.STREAM, "sk_art", listOf("你先畫，我把顏料蓋子收到不會打翻的地方。", "線歪了也是線，它還在。", "我畫了一隻翠鳥。現在是一顆有嘴巴的青椒。", "手腕先轉兩圈，再繼續。", "喝的水和洗筆的水，我分開放了。", "停下來看的時候，也算在畫。")),
    TeaDo("rain", "聽雨", "tea_rain", NoiseKind.RAIN, "sk_heal", listOf("屋簷的雨比較重，葉子上的比較輕。", "我數到第四十滴就亂了，重來。", "窗留了一條縫，味道進得來。", "雨停之前，我們哪裡都不用去。", "遠的那一聲是雷。它不靠近。", "傘在門邊，兩把。")),
    TeaDo("bird", "看鳥", "bird_branch", NoiseKind.FOREST, "sk_beast", listOf("先不要動。左邊第二根樹枝。", "是白頭翁。牠的頭沒有白得很均勻。", "牠看到我們了。牠決定不在意。", "手札上我寫：今天，兩個人，一隻鳥。", "剛剛那個聲音，我查過了，是門。", "飛走了。牠知道路。")),
    TeaDo("walk", "散步", "path", NoiseKind.BREEZE, "sk_body", listOf("走慢一點，這條路沒有趕時間的理由。", "前面有水窪，從右邊過。", "你走內側。", "我撿到一片葉子，邊緣像地圖。", "累了就坐那顆石頭，它是平的。", "轉彎之後有風。")),
    TeaDo("idle", "發呆", "clouds", NoiseKind.BREEZE, "sk_heal", listOf("那朵雲像一個沒有蓋好的盒子。", "什麼都沒想，也算一件事做完了。", "我也在發呆。效率很高。", "草有一點扎，我把毯子攤開了。", "雲走得比我們慢。", "你的肩膀放下來了。")),
    TeaDo("clean", "收拾", "towel", NoiseKind.STREAM, "sk_home", listOf("先收桌面的一個角就好。", "我拿袋子，你負責說丟或不丟。", "這個杯子洗好了，倒扣在布上。", "不知道放哪裡的，先放這個籃子。", "已經看得到桌子的顏色了。", "剩下的明天再說，它們不會跑掉。")),
    TeaDo("night", "睡前", "lamp_only", NoiseKind.RAIN, "sk_dream", listOf("燈調到最小了，眼睛不會刺。", "你躺著就好，我在椅子上。", "窗關了，門也看過了。", "明天的事，明天的我們會看到。", "呼吸不用數，有在動就好。", "睡著也沒關係，時間到了我自己記。")),
)

/** 一起待著：選一件事和時間，然後就真的只是待著。離開 App 時間照樣走。 */
@Composable
fun TeaTogether(d: TeaData) {
    val r = d.meta.r
    val start = TimeUtil.parse(r.d("liveStart"))?.toEpochMilli() ?: 0L
    val act = TEA_DOS.firstOrNull { it.id == r.d("liveAct") }
    if (start > 0L && act != null) Sitting(d, act, start, r.d("liveMin").toIntOrNull() ?: 10) else PickDo(d)
}

@Composable
private fun PickDo(d: TeaData) {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    var sel by rememberSaveable { mutableStateOf("tea") }
    var min by rememberSaveable { mutableIntStateOf(10) }
    var noise by rememberSaveable { mutableStateOf(true) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Column(Modifier.fillMaxSize()) {
        TeaTop("一起待著", d, icon = "two")
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.weight(1f), contentPadding = PaddingValues(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(span = { GridItemSpan(maxLineSpan) }) { Text("選一件事，${her.name}會在旁邊做同一件。做多少都算。", style = MaterialTheme.typography.bodyMedium, color = p.ink2) }
            items(TEA_DOS, key = { it.id }) { x ->
                val on = x.id == sel
                Column(Modifier.clip(RoundedCornerShape(24.dp)).background(if (on) p.sel else p.surface).clickable { SoundFx.play(Cue.PICK); sel = x.id }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Pic("art:${x.art}", Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(19.dp)), edge = 220)
                    Text(x.name, style = MaterialTheme.typography.titleSmall, color = if (on) p.onStar else p.ink, modifier = Modifier.padding(vertical = 6.dp))
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Text("待多久", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 6.dp, bottom = 6.dp))
                    Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(2, 5, 10, 15, 25, 45, 60).forEach { m -> Chip("$m 分鐘", min == m, { min = m }) } }
                    Row(Modifier.padding(top = 10.dp)) { Chip("放一點背景的聲音", noise, { noise = !noise }, icon = "rain") }
                }
            }
        }
        NookButton("坐下來", {
            val x = TEA_DOS.first { it.id == sel }
            SoundFx.play(Cue.TEA)
            if (noise) NoisePlayer.play(x.noise)
            app.everley.lifaos.worker.PingReceiver.at(ctx, "together", System.currentTimeMillis() + min * 60_000L, "$min 分鐘到了", "想繼續就繼續，想停也可以。", "tea/together")
            d.vm.exec { teaSet("liveStart" to TimeUtil.nowIso(), "liveMin" to min.toString(), "liveAct" to x.id) }
        }, Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), kind = ButtonKind.LEAF, icon = "two", big = true)
    }
}

@Composable
private fun Sitting(d: TeaData, act: TeaDo, start: Long, minutes: Int) {
    val p = LifaTheme.colors
    val cast = LocalCast.current
    val now = rememberNow(true, 1000)
    val total = minutes * 60_000L
    val gone = (now - start).coerceAtLeast(0L)
    val done = gone >= total
    var early by remember { mutableStateOf(false) }
    val view = LocalView.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(done, early) { if (done || early) app.everley.lifaos.worker.PingReceiver.cancel(ctx, "together") }
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
    if (done || early) { Finish(d, act, if (done) minutes else (gone / 60_000L).toInt().coerceAtLeast(1)); return }
    val talk = remember(start) { act.lines.shuffled(kotlin.random.Random(start)) }
    val zoom = rememberLoop(1f, 1.07f, 26_000)
    val bob = rememberLoop(0f, -1f, 2600)
    val bob2 = rememberLoop(0f, -1f, 2600, delayMs = 900)
    Box(Modifier.fillMaxSize()) {
        Pic("art:${act.art}", Modifier.fillMaxSize().bleedBars().graphicsLayer { scaleX = zoom.value; scaleY = zoom.value }, edge = 1200)
        Box(Modifier.fillMaxSize().bleedBars().background(Brush.verticalGradient(0f to Color(0x66FFFDF4), 0.35f to Color.Transparent, 0.62f to Color(0x99FFFDF4), 1f to Color(0xF2FFFDF4))))
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundBack { if (!d.nav.back()) d.exit() }
            Text("一起${act.name}", Modifier.weight(1f).padding(start = 12.dp), style = MaterialTheme.typography.titleLarge, color = Color(0xFF5B4636))
            val playing by NoisePlayer.playing.collectAsStateWithLifecycle()
            TeaIcon("rain", "背景的聲音", dim = playing == NoiseKind.OFF) { NoisePlayer.toggle(act.noise) }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val i = ((gone / (if (minutes <= 5) 40_000L else 120_000L)) % talk.size).toInt()
            androidx.compose.animation.Crossfade(i, label = "line") { k ->
                Row(Modifier.padding(horizontal = 26.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xF2FFFDF4)).padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    FaceDot(cast.her, 30.dp); Spacer(Modifier.width(12.dp)); Text(talk[k.coerceIn(0, talk.lastIndex)], style = MaterialTheme.typography.bodyLarge, color = Color(0xFF5B4636), modifier = Modifier.weight(1f, fill = false))
                }
            }
            Box(Modifier.padding(top = 18.dp).size(196.dp), contentAlignment = Alignment.Center) {
                RingProgress(gone / total.toFloat(), Modifier.fillMaxSize(), color = cast.her.color, stroke = 9.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        FaceDot(cast.me, 66.dp, Modifier.graphicsLayer { translationY = bob.value * 5.dp.toPx() })
                        FaceDot(cast.her, 66.dp, Modifier.graphicsLayer { translationY = bob2.value * 5.dp.toPx(); translationX = -8.dp.toPx() })
                    }
                    Text(TimeUtil.mmss(total - gone), style = MaterialTheme.typography.titleLarge, color = Color(0xFF5B4636), modifier = Modifier.padding(top = 8.dp))
                }
            }
            NookButton("先到這裡", { early = true }, Modifier.padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "check")
        }
    }
}

@Composable
private fun Finish(d: TeaData, act: TeaDo, minutes: Int) {
    val p = LifaTheme.colors
    val cast = LocalCast.current
    var text by rememberSaveable { mutableStateOf("") }
    fun close(post: Boolean) {
        NoisePlayer.stop()
        SoundFx.play(Cue.GLOW)
        val now = TimeUtil.nowIso()
        d.vm.act("和${cast.her.name}一起${act.name} $minutes 分鐘", "two") {
            teaSet("liveStart" to "", "liveMin" to "", "liveAct" to "")
            teaCompany(minutes)
            if (post) {
                val x = SocialPostEntity(TimeUtil.newId("sp"), TeaWho.ME, "live", text.trim().ifBlank { "一起${act.name}。" }, listOf("art:${act.art}"), tags = listOf("一起待著", act.name), state = TeaState.LIVE, minutes = minutes, at = now, asId = d.who.tea.id)
                save(x); teaReact(x)
            }
            practiceSkill(act.skill, (minutes / 3).coerceIn(1, 15))
        }
        d.nav.tab("feed")
    }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(20.dp))
        Box {
            Pic("art:${act.art}", Modifier.size(230.dp).clip(RoundedCornerShape(34.dp)), edge = 480)
            Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)) { FaceDot(cast.me, 54.dp); FaceDot(cast.her, 54.dp, Modifier.graphicsLayer { translationX = -8.dp.toPx() }) }
        }
        Text("一起${act.name}了 $minutes 分鐘", style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(top = 18.dp))
        Text("要不要留一句，貼在牆上？不留也算數。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.padding(6.dp))
        TeaField(text, { text = it }, "剛剛的感覺，一個字也可以", Modifier.fillMaxWidth().padding(vertical = 12.dp), lines = 3)
        NookButton("貼在牆上", { close(true) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "check", big = true)
        NookButton("收在心裡就好", { close(false) }, Modifier.padding(top = 8.dp), kind = ButtonKind.GHOST)
        LifaIcon("teacup", null, Modifier.padding(top = 20.dp), size = 56.dp)
    }
}
