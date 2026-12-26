// File: app/src/main/java/app/everley/lifaos/ui/screens/manifest/ManifestPlus.kt
package app.everley.lifaos.ui.screens.manifest

import app.everley.lifaos.ui.components.viewable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.audio.VoiceNotes
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.logSats
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.AddTile
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.PhotoStrip
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.LeadCard
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ───────────────────────────── 夢想家 ─────────────────────────────

private val PLACES = listOf("臥室" to "bed", "浴室" to "drop", "畫室" to "palette", "廚房" to "teapot", "客廳" to "sofa", "窗戶" to "window", "冷氣" to "snow", "陽台" to "flower", "毛孩房" to "paw", "門口" to "door")

/** 夢想家設計簿：一間一間用文字和圖片拼出來，睡前可以直接走進去。 */
@Composable
fun DreamHomeScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val all = vm.recs(Rec.DREAMHOME)
    var open by remember { mutableStateOf<RecordEntity?>(null) }
    ScreenList {
        item(key = "lead") { LeadCard("home", "夢想家", "一次只想一個地方。摸得到的東西先寫：木頭的溫度、水龍頭的顏色。", p.sakura) { if (all.isNotEmpty()) TagChip("拼好 ${all.size} 個地方", Modifier.padding(top = 10.dp), icon = "check", accent = p.leaf) } }
        PLACES.chunked(2).forEach { row ->
            item(key = "pl_" + row.first().first) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (n, ic) ->
                        val r = all.firstOrNull { it.title == n }
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(28.dp)).background(if (r != null) p.mix(p.sakura, 0.16f) else p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.DOOR); open = r ?: RecordEntity(TimeUtil.newId("dh"), Rec.DREAMHOME, title = n, tag = ic) }.padding(8.dp)) {
                            Box(Modifier.fillMaxWidth().aspectRatio(1.25f).clip(RoundedCornerShape(22.dp)).background(p.surface2), contentAlignment = Alignment.Center) { if (r?.images?.isNotEmpty() == true) Pic(r.images.first(), Modifier.fillMaxSize(), edge = 480) else LifaIcon(ic, null, size = 52.dp) }
                            Text(n, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
                            Hint(r?.body?.lineSequence()?.firstOrNull()?.take(22).orEmpty().ifBlank { "還是空的" }, Modifier.padding(start = 4.dp, bottom = 4.dp))
                        }
                    }
                }
            }
        }
        all.filter { r -> PLACES.none { it.first == r.title } }.forEach { r -> item(key = r.id) { LifaCard(onClick = { open = r }) { Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(r.body.take(60)) } } }
        item { AddTile("加一個自己的地方", { open = RecordEntity(TimeUtil.newId("dh"), Rec.DREAMHOME, tag = "home") }) }
        item { NookButton("今晚睡前走進去", { scope.open("sats") }, Modifier.fillMaxWidth(), kind = ButtonKind.INDIGO, icon = "moon", big = true) }
    }
    open?.let { r ->
        val known = all.firstOrNull { it.id == r.id }
        val dk = if (known == null) "new" else r.id
        var name by app.everley.lifaos.ui.components.rememberDraft("dream:$dk:name", r.title)
        var t by app.everley.lifaos.ui.components.rememberDraft("dream:$dk:text", r.body)
        var pics by rememberSaveable(r.id) { mutableStateOf(r.images) }
        TeaSheet({ open = null }) {
            Column {
                if (PLACES.none { it.first == r.title }) TeaField(name, { name = it }, "這是哪裡", Modifier.fillMaxWidth()) else Text(r.title, style = MaterialTheme.typography.headlineSmall, color = p.ink)
                PhotoStrip(pics, { pics = it }, Modifier.padding(top = 12.dp), size = 96.dp)
                TeaField(t, { t = it }, "我推開門，先看到……\n摸起來……\n聞起來……", Modifier.fillMaxWidth().padding(top = 12.dp), lines = 6)
                NookButton("收好", { vm.save(r.copy(title = name.trim().ifBlank { "一個地方" }, body = t.trim(), images = pics, at = TimeUtil.nowIso()), name); app.everley.lifaos.ui.components.Drafts.clear("dream:$dk:name"); app.everley.lifaos.ui.components.Drafts.clear("dream:$dk:text"); open = null }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.SAKURA, icon = "check", big = true)
                if (known != null) NookButton("清空這裡", { vm.delete(known); open = null }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.GHOST, icon = "x")
            }
        }
    }
}

// ───────────────────────────── 睡前（SATS） ─────────────────────────────

private data class NightScene(val title: String, val body: String, val pic: String, val tag: String = "", val voice: String = "")

/** 睡前流程：呼吸、場景、一句話、關燈，一鍵跑完。睡著就是完成。 */
@Composable
fun SatsScreen(scope: AppScope) {
    val vm = scope.vm
    var tab by rememberSaveable(scope.sub) { mutableStateOf(if (scope.sub == "lamp") "lamp" else "run") }
    val tabs: @Composable () -> Unit = { app.everley.lifaos.ui.components.SegTabs(listOf(app.everley.lifaos.ui.components.ChipOption("run", "睡前流程", "moon"), app.everley.lifaos.ui.components.ChipOption("lamp", "睡眠小燈", "mushroom")), tab, { tab = it }) }
    if (tab == "lamp") { LampTab(scope, tabs); return }
    val p = LifaTheme.colors
    val homes = vm.recs(Rec.DREAMHOME)
    val cards = vm.rows("wonderland") { it.wonderlandCardDao().observeAll() }
    val affs = vm.rows("affirmations") { it.affirmationDao().observeAll() }
    val nights = vm.recs("sats")
    val meta = vm.recs("meta").firstOrNull { it.id == "sats_meta" }
    // 白天那一格，晚上就從那裡睡著：場景和那句話都先放好了，想換再換
    val room = rememberOverrideRoom(scope)
    val cell = room.today
    val scenes = listOfNotNull(cell?.takeIf { it.story4d.isNotBlank() }?.let { NightScene(it.label, it.story4d, "", "今天這一格", it.voiceRef) }) +
        homes.map { NightScene("夢想家的${it.title}", it.body, it.images.firstOrNull().orEmpty()) } + cards.map { NightScene(it.title, (listOf(it.description) + it.senses).filter { x -> x.isNotBlank() }.joinToString("\n"), "") }
    var pick by rememberSaveable { mutableStateOf("") }
    val sc = scenes.firstOrNull { it.title == pick } ?: scenes.firstOrNull()
    val night = TimeUtil.nightDay().toString()
    val given = if (meta?.d("day") == night) meta.d("line") else cell?.let { app.everley.lifaos.data.repository.OverrideMath.headline(it) } ?: meta?.d("line").orEmpty()
    var line by rememberSaveable(given) { mutableStateOf(given) }
    var run by remember { mutableStateOf(false) }
    ScreenList {
        item { tabs() }
        item(key = "lead") {
            LeadCard("moon", "睡前", "躺好再按。流程跑完螢幕會自己變暗，睡著了就算完成。", p.indigo) {
                NookButton("開始，大約五分鐘", { if (line.isNotBlank() && line != given) vm.save(RecordEntity("sats_meta", "meta", data = mapOf("line" to line.trim(), "day" to night))); run = true }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.INDIGO, icon = "moon", big = true, cue = Cue.MOON)
                if (nights.isNotEmpty()) Hint("一起走過 ${nights.size} 個晚上", Modifier.padding(top = 8.dp))
            }
        }
        item(key = "line") {
            LifaCard {
                Text("今晚的一句話", style = MaterialTheme.typography.titleMedium, color = p.ink)
                TeaField(line, { line = it }, "例如：我住在有大窗戶的房間裡。", Modifier.fillMaxWidth().padding(top = 8.dp), lines = 2, background = p.surface2)
                NookButton("從肯定語挑一句", { affs.randomOrNull()?.let { line = it.text } }, Modifier.padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "refresh", small = true)
            }
        }
        item { SectionHeader("要走進哪裡") }
        if (scenes.isEmpty()) item { EmptyState("先到夢想家拼一個地方。", icon = "home", action = { NookButton("去夢想家", { scope.open("dreamhome") }, icon = "home") }) }
        scenes.forEach { s ->
            item(key = "sc_" + s.title) {
                val on = s.title == sc?.title
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(if (on) p.mix(p.indigo, 0.26f) else p.surface).clickable(role = Role.RadioButton) { pick = s.title; SoundFx.play(Cue.PICK) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (s.pic.isNotBlank()) Pic(s.pic, Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)), edge = 220) else LifaIcon(if (s.tag.isNotBlank()) "wand" else "lotus", null, Modifier.padding(12.dp), size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { if (s.tag.isNotBlank()) TagChip(s.tag, Modifier.padding(bottom = 3.dp), accent = p.indigo); Text(s.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(s.body.replaceFirst("\n", "").replace("\n", "、").let { if (it.length > 46) it.take(45) + "……" else it }) }
                    if (on) LifaIcon("check", null, size = 22.dp, tint = p.leaf)
                }
            }
        }
    }
    if (run && sc != null) NightRun(vm, sc, line.ifBlank { "我已經在這裡了。" }) { run = false }
}

@Composable
private fun NightRun(vm: LifaViewModel, s: NightScene, line: String, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        app.everley.lifaos.ui.components.BarsTone(true)
        app.everley.lifaos.ui.components.HoldPopups()
        DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false; VoiceNotes.stopPlay() } }
        BackHandler { onClose() }
        var phase by remember { mutableStateOf(0) }
        var word by remember { mutableStateOf("吸氣") }
        val ball = remember { Animatable(0.5f) }
        val dark = remember { Animatable(0f) }
        val lines = remember(s) { s.body.split('\n', '。').map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("你已經在${s.title}了", "看一圈，慢慢走") } }
        var li by remember { mutableStateOf(0) }
        val motion = LifaTheme.motion.enabled
        LaunchedEffect(Unit) {
            // 1 呼吸：吸 4、停 2、吐 6，五輪。秒數照時鐘走，手機關掉動畫的時候節奏也不會跑掉
            suspend fun breathe(to: Float, ms: Int) = kotlinx.coroutines.coroutineScope { if (motion) launch { ball.animateTo(to, tween(ms, easing = LinearEasing)) }; delay(ms.toLong()) }
            repeat(5) {
                word = "吸氣"; SoundFx.play(Cue.INHALE); breathe(1f, 4000)
                word = "停一下"; delay(2000)
                word = "慢慢吐"; SoundFx.play(Cue.EXHALE); breathe(0.5f, 6000)
            }
            phase = 1
            // 2 場景：一句一句帶進去
            for (i in 0 until minOf(8, lines.size * 2)) { li = i % lines.size; delay(9000) }
            phase = 2
            // 有自己錄的那句話，就輕輕放一次
            if (s.voice.isNotBlank()) { delay(2_500); VoiceNotes.toggle(s.voice, 0.5f) }
            delay(24_000)
            phase = 3
            SoundFx.play(Cue.LAMP_OFF)
            // 記在今晚；獎勵明天再看，現在什麼都不跳出來
            vm.exec { save(RecordEntity("sats_${TimeUtil.nightDay()}", "sats", title = s.title, body = line, at = TimeUtil.nowIso())); logSats(5) }
            dark.animateTo(1f, tween(70_000, easing = LinearEasing))
            view.keepScreenOn = false
        }
        Box(Modifier.fillMaxSize().background(Color(0xFF141832)).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { if (phase == 3) onClose() }, contentAlignment = Alignment.Center) {
            if (s.pic.isNotBlank()) Pic(s.pic, Modifier.fillMaxSize().graphicsLayer { alpha = if (phase == 0) 0.10f else 0.34f * (1f - dark.value) }, edge = 1440, background = Color.Transparent)
            Column(Modifier.padding(horizontal = 36.dp).graphicsLayer { alpha = 1f - dark.value * 0.94f }, horizontalAlignment = Alignment.CenterHorizontally) {
                when (phase) {
                    0 -> {
                        Box(Modifier.size(210.dp).graphicsLayer { scaleX = 0.55f + ball.value * 0.45f; scaleY = scaleX }.clip(CircleShape).background(Color(0xFF8FA0E8).copy(alpha = 0.42f)), contentAlignment = Alignment.Center) { Box(Modifier.size(120.dp).clip(CircleShape).background(Color(0xFFD9DEFF).copy(alpha = 0.45f))) }
                        Text(word, style = MaterialTheme.typography.headlineSmall, color = Color(0xFFE6E9FF), modifier = Modifier.padding(top = 30.dp))
                    }
                    1 -> { Text(s.title, style = MaterialTheme.typography.titleMedium, color = Color(0xFFB9C1F0)); Text(lines[li], style = MaterialTheme.typography.headlineMedium, color = Color(0xFFF4F5FF), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 18.dp)) }
                    2 -> { Text(line, style = MaterialTheme.typography.headlineMedium, color = Color(0xFFFFF1C2), textAlign = TextAlign.Center); Text("在心裡唸，唸到自己都相信", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF9AA3D6), modifier = Modifier.padding(top = 18.dp)) }
                    else -> Text("燈關了，晚安。", style = MaterialTheme.typography.headlineSmall, color = Color(0xFFC9CFF6), textAlign = TextAlign.Center)
                }
            }
            if (phase < 3) Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { Text("先停在這裡", style = MaterialTheme.typography.labelLarge, color = Color(0xFF8E97C9), modifier = Modifier.clip(RoundedCornerShape(50)).clickable(role = Role.Button) { onClose() }.padding(horizontal = 18.dp, vertical = 12.dp)) }
        }
    }
}
