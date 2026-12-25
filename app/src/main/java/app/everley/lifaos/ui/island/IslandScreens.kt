package app.everley.lifaos.ui.island

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.IslandMusic
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.CritterCatalog
import app.everley.lifaos.data.content.CritterDef
import app.everley.lifaos.data.repository.islandMask
import app.everley.lifaos.data.repository.saveLook
import app.everley.lifaos.ui.art.SvgArt
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.PillToggle
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.rememberLoop
import app.everley.lifaos.ui.navigation.AppRegistry
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rememberNow
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import java.time.LocalDateTime
import kotlin.math.sin

private val WEEK = listOf("一", "二", "三", "四", "五", "六", "日")

/** 走進建築：先收成圓形，再打開對應的地方。 */
fun enterPlace(scope: AppScope, id: String, at: androidx.compose.ui.geometry.Offset, openHub: (String) -> Unit) {
    Iris.enter(at) { if (id == "museum" || AppRegistry.get(id) != null) scope.open(id) else openHub(id) }
}

/** 島嶼時鐘牌：星期、日期、時間，放在風景左下角。 */
@Composable
fun ClockPlaque(modifier: Modifier = Modifier, big: Boolean = true) {
    val p = LifaTheme.colors
    val now = rememberNow(true, 10_000)
    val dt = remember(now / 60_000) { LocalDateTime.now() }
    val h12 = (dt.hour % 12).let { if (it == 0) 12 else it }
    Column(modifier.clip(RoundedCornerShape(topStart = 26.dp, topEnd = 30.dp, bottomEnd = 24.dp, bottomStart = 30.dp)).background(p.surface.copy(alpha = 0.93f)).padding(horizontal = 16.dp, vertical = 7.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("%d:%02d".format(h12, dt.minute), style = MaterialTheme.typography.displaySmall.copy(fontFamily = app.everley.lifaos.ui.theme.Fredoka, fontSize = if (big) 32.sp else 26.sp, lineHeight = 34.sp), color = p.ink)
            Text(if (dt.hour < 12) " AM" else " PM", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(bottom = 4.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${dt.monthValue} 月 ${dt.dayOfMonth} 日", style = MaterialTheme.typography.labelLarge, color = p.ink)
            Spacer(Modifier.width(6.dp))
            Box(Modifier.size(20.dp).clip(CircleShape).background(p.star), contentAlignment = Alignment.Center) { Text(WEEK[dt.dayOfWeek.value - 1], style = MaterialTheme.typography.labelSmall, color = p.onStar) }
        }
    }
}

/** 全畫面的小島。 */
@Composable
fun IslandScreen(scope: AppScope, openHub: (String) -> Unit) {
    val p = LifaTheme.colors
    val music by IslandMusic.on.collectAsStateWithLifecycle()
    val player by scope.vm.player.collectAsStateWithLifecycle()
    val left = 11 - Integer.bitCount(player.islandMask())
    IslandView(
        scope, true, Modifier.fillMaxSize().padding(horizontal = 8.dp).clip(RoundedCornerShape(30.dp)), onEnter = { id, at -> enterPlace(scope, id, at, openHub) },
        overlay = {
            ClockPlaque(Modifier.align(Alignment.BottomStart).padding(12.dp))
            Column(Modifier.align(Alignment.TopEnd).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.End) {
                TagChip(if (left > 0) "今天還有 $left 個小發現" else "今天的小發現都找到了", icon = "sparkle", accent = p.star)
                IconCircleButton(if (music) "sound" else "mute", if (music) "關掉島上的音樂" else "播放島上的音樂", { IslandMusic.toggle(java.time.LocalTime.now().hour) }, background = if (music) p.star else p.surface)
                IconCircleButton("book", "小博物館", { scope.open("museum") })
                IconCircleButton("tag", "換裝鏡", { scope.open("wardrobe") })
            }
        },
    )
}

// ───────────────────────────── 小博物館 ─────────────────────────────

@Composable
fun MuseumScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val player by vm.player.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf("fish") }
    var nowOnly by rememberSaveable { mutableStateOf(false) }
    var show by remember { mutableStateOf<CritterDef?>(null) }
    val got: (String) -> Int = { player.stats["cat_$it"] ?: 0 }
    val list = CritterCatalog.of(tab)
    val have = list.filter { got(it.id) > 0 }
    val dt = LocalDateTime.now()
    val shown = if (nowOnly) list.filter { it.inMonth(dt.monthValue) && it.inHour(dt.hour) } else list

    ScreenList {
        item {
            SegTabs(listOf("fish" to "水族箱", "bug" to "蟲蟲屋", "shell" to "貝殼架").map { (k, n) -> ChipOption(k, n, count = CritterCatalog.of(k).count { got(it.id) > 0 }) }, tab, { tab = it })
        }
        item(key = "tank_$tab") { Tank(tab, have) }
        item {
            LifaCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("已經遇見 ${have.size} / ${list.size} 種", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                    PillToggle("現在遇得到", nowOnly, { nowOnly = !nowOnly }, icon = "timer")
                }
                LifaProgressBar(have.size.toFloat() / list.size, Modifier.padding(top = 8.dp), color = p.star)
                Text(when (tab) { "fish" -> "在島上點海邊或小河就能釣魚。"; "bug" -> "花叢旁邊飛的、爬的，點一下就會走過去。"; else -> "沙灘上每天會漂來三個貝殼，偶爾還有漂流瓶。" }, style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("去島上找找", { scope.open("island") }, icon = "compass", small = false) }
            }
        }
        shown.chunked(3).forEach { row ->
            item(key = tab + row.first().id) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { c -> CritterTile(c, got(c.id), Modifier.weight(1f)) { SoundFx.play(Cue.POP); show = c } }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    show?.let { c ->
        Dialog(onDismissRequest = { show = null }) {
            Column(Modifier.clip(RoundedCornerShape(38.dp)).background(p.paper).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val n = got(c.id)
                if (n > 0) CritterCard(c, false, listOf("遇見 $n 次"))
                else {
                    Text("還沒遇見", style = MaterialTheme.typography.headlineSmall, color = p.ink)
                    Text("Wren：「這格我先留著，它很好看。」", style = MaterialTheme.typography.bodyMedium, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
                }
                Spacer(Modifier.height(10.dp))
                TagChip(c.whenText(), icon = "timer", accent = p.ice)
                Spacer(Modifier.height(14.dp))
                NookButton("好", { show = null }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT)
            }
        }
    }
}

@Composable
private fun CritterTile(c: CritterDef, n: Int, modifier: Modifier, onClick: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val tint = when (c.kind) { "fish" -> p.ice; "bug" -> p.leaf; else -> p.sakura }
    Column(
        modifier.clip(RoundedCornerShape(24.dp)).background(if (n > 0) p.surface else p.surface.copy(alpha = 0.55f)).clickable(role = Role.Button, onClick = onClick).padding(8.dp)
            .semantics { contentDescription = if (n > 0) c.name else "還沒遇見的生物" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.15f).clip(RoundedCornerShape(18.dp)).background(p.mix(tint, if (n > 0) 0.22f else 0.10f)), contentAlignment = Alignment.Center) {
            SvgArt(
                remember(c.id) { IslandArt.critter(ctx, c.id) }, Modifier.fillMaxSize().padding(8.dp).graphicsLayer { alpha = if (n > 0) 1f else 0.30f },
                colorOverride = { col -> if (n > 0 || col == "none") null else "#8A7B66" },
            )
        }
        Text(if (n > 0) c.name else "？？？", style = MaterialTheme.typography.labelLarge, color = if (n > 0) p.ink else p.ink3, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
        Text("★".repeat(c.rarity), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = p.inkOf(p.star))
    }
}

/** 展示間：魚會游、蟲會輕輕動、貝殼排在木架上。 */
@Composable
private fun Tank(kind: String, have: List<CritterDef>) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val bg = when (kind) {
        "fish" -> Brush.verticalGradient(listOf(Color(0xFF8FE0EA), Color(0xFF3E9FC0)))
        "bug" -> Brush.verticalGradient(listOf(Color(0xFFDDF3C4), Color(0xFF9BCF86)))
        else -> Brush.verticalGradient(listOf(Color(0xFFF7E3BF), Color(0xFFE2BC86)))
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(34.dp)).border(7.dp, Color(0xFFC98F5B), RoundedCornerShape(34.dp)).padding(7.dp).clip(RoundedCornerShape(28.dp)).background(bg)) {
        val w = maxWidth
        SvgArt(
            when (kind) {
                "fish" -> """<svg viewBox="0 0 360 206"><path d="M0 176q60-18 130-6t130-4 100 4v40H0z" fill="#F2DDAE"/><path d="M34 180q-12-30 4-52q10 24 4 52zM52 182q-6-22 8-38q8 20 0 38zM318 178q-14-34 2-60q14 28 6 60z" fill="#4FB08A"/><path d="M286 180v-26M286 166l-14-14M286 160l12-12" stroke="#FF8F8F" stroke-width="9" stroke-linecap="round" fill="none"/><circle cx="170" cy="182" r="14" fill="#A9AEB4"/><circle cx="190" cy="186" r="9" fill="#C9CED2"/><circle class="steam" cx="90" cy="120" r="5" fill="#fff" opacity=".6"/><circle class="steam" cx="246" cy="140" r="4" fill="#fff" opacity=".6"/></svg>"""
                "bug" -> """<svg viewBox="0 0 360 206"><path d="M0 170q90-26 180-8t180-6v50H0z" fill="#7CC257"/><path d="M40 176V96M40 130l-20-18M40 118l22-20" stroke="#8E6240" stroke-width="7" stroke-linecap="round" fill="none"/><circle cx="18" cy="106" r="15" fill="#6DB653"/><circle cx="64" cy="92" r="18" fill="#7CCB5E"/><circle cx="40" cy="86" r="17" fill="#8FD66B"/><g fill="#FF9CB6"><circle cx="300" cy="160" r="7"/><circle cx="312" cy="164" r="7"/><circle cx="306" cy="152" r="7"/></g><circle cx="306" cy="160" r="4" fill="#FFE48A"/></svg>"""
                else -> """<svg viewBox="0 0 360 206"><rect x="14" y="92" width="332" height="12" rx="5" fill="#B9824F"/><rect x="14" y="184" width="332" height="12" rx="5" fill="#B9824F"/></svg>"""
            }, Modifier.fillMaxSize(), fill = true,
        )
        if (have.isEmpty()) Text(when (kind) { "fish" -> "水已經放好了，等第一位房客。"; "bug" -> "花開好了，等第一位訪客。"; else -> "架子擦乾淨了。" }, style = MaterialTheme.typography.titleMedium, color = Color(0xFF4A382E), modifier = Modifier.align(Alignment.Center))
        val picks = have.sortedByDescending { it.rarity }.take(if (kind == "shell") 10 else 9)
        picks.forEachIndexed { i, c ->
            val art = remember(c.id) { IslandArt.critter(ctx, c.id) }
            when (kind) {
                "fish" -> {
                    val lp = rememberLoop(0f, 1f, 16_000 + i * 2_300, reverse = false, linear = true, delayMs = i * 900, rest = 0.25f)
                    val size = (46 + c.rarity * 12).dp
                    SvgArt(art, Modifier.offset(y = (8 + (i * 47) % 120).dp).size(size, size * 0.73f).graphicsLayer {
                        val f = (lp.value + i * 0.37f) % 1f
                        val go = if (f < 0.5f) f * 2 else 2 - f * 2
                        translationX = go * (w - size).toPx(); translationY = sin(f * 6.28f * 3 + i) * 7.dp.toPx(); scaleX = if (f < 0.5f) -1f else 1f
                    }, animated = false)
                }
                "bug" -> {
                    val lp = rememberLoop(-1f, 1f, 1500 + i * 230)
                    SvgArt(art, Modifier.offset(x = (w - 60.dp) * ((i * 0.373f + 0.08f) % 1f), y = (16 + (i * 53) % 110).dp).size((44 + c.rarity * 5).dp).graphicsLayer { translationY = lp.value * 4.dp.toPx(); rotationZ = lp.value * 5f }, animated = false)
                }
                else -> SvgArt(art, Modifier.offset(x = (w - 50.dp) * ((i % 5) / 4.2f) + 4.dp, y = if (i < 5) 36.dp else 130.dp).size(52.dp), animated = false)
            }
        }
    }
}

// ───────────────────────────── 換裝鏡 ─────────────────────────────

@Composable
fun WardrobeScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val player by vm.player.collectAsStateWithLifecycle()
    var look by remember(player.stats["look_hair"], player.stats["look_fit"], player.stats["look_hat"]) { mutableStateOf(Look.of(player.stats)) }
    var pose by remember { mutableStateOf(0) }
    fun set(l: Look) { look = l; SoundFx.play(Cue.POP); vm.exec { saveLook(l.toStats()) } }
    val bob = rememberLoop(0f, 1f, 1300)
    ScreenList {
        item {
            Box(Modifier.fillMaxWidth().height(270.dp).clip(RoundedCornerShape(36.dp)).background(Brush.verticalGradient(listOf(Color(0xFFCDEFF6), Color(0xFFF7EFD2)))), contentAlignment = Alignment.BottomCenter) {
                Box(Modifier.padding(bottom = 6.dp).size(210.dp, 34.dp).clip(CircleShape).background(Color(0xFFA3DE7E)))
                SvgArt(remember(look, pose) { Folk.player(look, pose) }, Modifier.padding(bottom = 12.dp).size(186.dp, 250.dp).graphicsLayer { translationY = -bob.value * 3.dp.toPx() }.clickable(role = Role.Button) { pose = if (pose == 4) 0 else 4; SoundFx.play(Cue.POP) }, description = "現在的樣子")
                Row(Modifier.align(Alignment.TopEnd).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconCircleButton("refresh", "隨機搭配", {
                        set(Look(look.skin, Look.hairs.indices.random(), Look.hairColors.indices.random(), Look.outfits.indices.random(), Look.colors.indices.random(), Look.hats.indices.random(), Look.colors.indices.random()))
                    })
                }
                TagChip("想當誰都可以，隨時能換", Modifier.align(Alignment.TopStart).padding(14.dp), icon = "sparkle", accent = p.sakura)
            }
        }
        item { Names("髮型", Look.hairs.map { it.second }, look.hair) { set(look.copy(hair = it)) } }
        item { Swatches("髮色", Look.hairColors, look.hairColor) { set(look.copy(hairColor = it)) } }
        item { Names("衣服", Look.outfits.map { it.second }, look.outfit) { set(look.copy(outfit = it)) } }
        item { Swatches("衣服顏色", Look.colors, look.outfitColor) { set(look.copy(outfitColor = it)) } }
        item { Names("頭上", Look.hats.map { it.second }, look.hat) { set(look.copy(hat = it)) } }
        item { Swatches("頭飾顏色", Look.colors, look.hatColor) { set(look.copy(hatColor = it)) } }
        item { Swatches("膚色", Look.skins, look.skin) { set(look.copy(skin = it)) } }
    }
}

@Composable
private fun Names(title: String, names: List<String>, sel: Int, onPick: (Int) -> Unit) {
    Column {
        SectionHeader(title)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { names.forEachIndexed { i, n -> PillToggle(n, i == sel, { onPick(i) }) } }
    }
}

@Composable
private fun Swatches(title: String, colors: List<String>, sel: Int, onPick: (Int) -> Unit) {
    val p = LifaTheme.colors
    Column {
        Text(title, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(bottom = 6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            colors.forEachIndexed { i, c ->
                Box(Modifier.size(46.dp).clip(CircleShape).background(if (i == sel) p.sel else p.surface).clickable(role = Role.RadioButton) { onPick(i) }.semantics { contentDescription = "$title ${i + 1}" }, contentAlignment = Alignment.Center) { Box(Modifier.size(34.dp).clip(CircleShape).background(hexColor(c))) }
            }
        }
    }
}
