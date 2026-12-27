// File: app/src/main/java/app/everley/lifaos/ui/screens/settings/SoundScreen.kt
package app.everley.lifaos.ui.screens.settings

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.LoopMixer
import app.everley.lifaos.audio.SndGroup
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.audio.Soundscape
import app.everley.lifaos.audio.VoiceNotes
import app.everley.lifaos.audio.Voices
import app.everley.lifaos.data.preferences.UserPrefs
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaSlider
import app.everley.lifaos.ui.components.LocalOnWhite
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.ScreenHeader
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.ToggleRow
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.me.VoicePick
import app.everley.lifaos.ui.theme.LifaTheme
import kotlinx.coroutines.delay
import java.time.LocalTime

/** 設定裡的「聲音」：五條音量、音色、自己的聲音、現在播的音樂，還有一顆「聽不到？」。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoundScreen(vm: LifaViewModel, open: (String) -> Unit, onBack: () -> Unit) {
    val p = LifaTheme.colors
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val who by vm.who.collectAsStateWithLifecycle()
    val store = vm.prefsStore
    var check by rememberSaveable { mutableStateOf(false) }
    fun speaker(on: Boolean) { if (on) { SoundFx.enabled = true; SoundFx.play(Cue.GLOW) }; vm.exec { store.setSound(on) } }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("聲音", "sound", onBack = onBack) { NookButton("聽不到？", { check = true }, kind = ButtonKind.STAR) }
        ScreenList {
            if (!prefs.sound) item(key = "off") {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.mix(p.orange, 0.26f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon("mute", null, size = 32.dp); Spacer(Modifier.width(12.dp))
                    Text("App 的喇叭關著", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                    NookButton("打開", { speaker(true) }, kind = ButtonKind.PRIMARY, icon = "sound")
                }
            }
            item(key = "volume") {
                LifaCard {
                    VolumeRow(vm, SndGroup.TAP, prefs.sndTap, p.mint)
                    VolumeRow(vm, SndGroup.TALK, prefs.sndTalk, p.orange)
                    VolumeRow(vm, SndGroup.AMB, prefs.sndAmb, p.leaf)
                    VolumeRow(vm, SndGroup.MUSIC, prefs.sndMusic, p.indigo)
                    VolumeRow(vm, SndGroup.ALERT, prefs.sndAlert, Color(0xFFF2B23A))
                    Hint("五條都疊在手機的媒體音量上面；手機旁邊的音量鍵可以一次調全部。", Modifier.padding(top = 4.dp, start = 4.dp))
                }
            }
            item(key = "rain") { RainCard(vm) }
            item { SectionHeader("音色") }
            item(key = "tone") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SoundFx.tones.forEach { (id, n) ->
                        val on = prefs.sndTone == id
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(28.dp)).background(p.mix(when (id) { "glass" -> p.ice; "felt" -> p.sakura; else -> p.star }, 0.34f))
                                .then(if (on) Modifier.border(4.dp, p.sel2, RoundedCornerShape(28.dp)) else Modifier)
                                .clickable(role = Role.RadioButton) { SoundFx.setTone(id); SoundFx.riff(intArrayOf(2, 4, 5, 7), wait = 130); vm.exec { store.setTone(id) } }
                                .semantics { selected = on }.padding(top = 14.dp, bottom = 11.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) { ToneArt(id); Text(n, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 4.dp)) }
                    }
                }
            }
            item(key = "voice") { VoicePick(vm, who.app) }
            if (who.tea.id != who.app.id) item(key = "voice_tea") { VoicePick(vm, who.tea) }
            item { SectionHeader("島上的音樂") }
            item(key = "tune") { TuneCard(prefs) { v -> vm.exec { store.setMusicOn(v) } } }
            item(key = "more") {
                LifaCard {
                    ToggleRow("App 的喇叭", prefs.sound, { speaker(it) }, subtitle = "右上角那顆喇叭也是同一個開關", icon = "sound")
                    ToggleRow("晚上自動小聲", prefs.sndNight, { v -> vm.exec { store.setSndNight(v) } }, subtitle = "22:00 到 07:00，只剩一半大聲", icon = "moon")
                    ToggleRow("手機靜音時跟著安靜", prefs.sndFollow, { v -> vm.exec { store.setSndFollow(v) } }, subtitle = "關著的時候和遊戲一樣，只看媒體音量", icon = "phone")
                    ToggleRow("每個 App 有自己的開門聲", prefs.appSounds, { v -> vm.exec { store.setAppSounds(v) } }, icon = "door")
                    ToggleRow("雨天的雨聲", prefs.rainSound, { v -> vm.exec { store.setRainSound(v) } }, subtitle = "低電量的日子，島上會下很小聲的雨", icon = "rain")
                }
            }
            item { SectionHeader("全部聽一遍") }
            item(key = "all") { Hint("點哪一個就放哪一個。每一種都是自己寫的，不用下載。", Modifier.padding(start = 4.dp)) }
            Cue.entries.groupBy { it.set }.forEach { (set, cues) -> item(key = "set_$set") { CueSet(set, cues) } }
        }
    }
    if (check) SoundCheck(vm, prefs, { speaker(true) }, { open("settings") }) { check = false }
}

@Composable
private fun VolumeRow(vm: LifaViewModel, g: SndGroup, saved: Float, color: Color) {
    val p = LifaTheme.colors
    var v by remember(saved) { mutableFloatStateOf(saved) }
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        LifaIcon(g.icon, null, size = 28.dp)
        Text(g.label, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(start = 10.dp).width(54.dp))
        LifaSlider(
            v, { x ->
                v = x; SoundFx.setVolume(g, x)
                // 邊調邊聽：點按用音階，環境和音樂放一小段，其他的放手才說話
                when (g) { SndGroup.TAP -> SoundFx.slide(x); SndGroup.AMB -> Soundscape.peek(false); SndGroup.MUSIC -> Soundscape.peek(true); else -> Unit }
            }, color, "${g.label}的音量", Modifier.weight(1f),
            onDone = {
                val x = v
                vm.exec { vm.prefsStore.setSndVolume(g, x) }
                when (g) { SndGroup.TALK -> Voices.say("Lifa", "大概這麼大聲", 7); SndGroup.ALERT -> SoundFx.play(Cue.R_PILL); else -> Unit }
            },
        )
    }
}

/** 三種音色的小圖：木琴、玻璃杯、毛氈球。 */
@Composable
private fun ToneArt(id: String) {
    Canvas(Modifier.size(58.dp, 42.dp)) {
        val w = size.width; val h = size.height; val u = w / 58f
        when (id) {
            "glass" -> {
                val edge = Path().apply { moveTo(16 * u, 4 * u); lineTo(42 * u, 4 * u); lineTo(38.5f * u, 35 * u); quadraticTo(38 * u, 39 * u, 34 * u, 39 * u); lineTo(24 * u, 39 * u); quadraticTo(20 * u, 39 * u, 19.5f * u, 35 * u); close() }
                drawPath(edge, Color.White)
                drawPath(Path().apply { moveTo(17.8f * u, 19 * u); lineTo(40.2f * u, 19 * u); lineTo(38.4f * u, 35 * u); quadraticTo(38 * u, 38 * u, 34 * u, 38 * u); lineTo(24 * u, 38 * u); quadraticTo(20 * u, 38 * u, 19.6f * u, 35 * u); close() }, Color(0xFF9ED8EA))
                drawPath(edge, Color(0xFF6BB8D2), style = Stroke(3 * u))
            }
            "felt" -> {
                drawCircle(Color(0xFFF0A6BC), 17 * u, Offset(w / 2, h / 2))
                val c = Color.White.copy(alpha = 0.85f); val s = Stroke(2.8f * u, cap = StrokeCap.Round)
                listOf(Triple(-13f, -5f, -12f), Triple(-15.5f, 3f, -8f), Triple(-11.5f, 11f, -7f)).forEach { (x, y, k) ->
                    drawPath(Path().apply { moveTo(w / 2 + x * u, h / 2 + y * u); quadraticTo(w / 2, h / 2 + (y + k) * u, w / 2 - x * u, h / 2 + (y + 1) * u) }, c, style = s)
                }
            }
            else -> listOf(Color(0xFFE27D6D) to 32f, Color(0xFFF2B24C) to 27f, Color(0xFF6BBE6A) to 22f, Color(0xFF5FB4DC) to 17f).forEachIndexed { i, (c, l) ->
                drawRoundRect(c, Offset((8 + i * 12) * u, h / 2 - l * u / 2), Size(8 * u, l * u), CornerRadius(4 * u))
            }
        }
    }
}

/** 現在播的那一段；一天八段，加上下雨、茶話、計時器、Boss 各一段，都可以先聽。 */
@Composable
private fun TuneCard(prefs: UserPrefs, onSwitch: (Boolean) -> Unit) {
    val p = LifaTheme.colors
    val now by Soundscape.now.collectAsStateWithLifecycle()
    val why by Soundscape.why.collectAsStateWithLifecycle()
    val trial by Soundscape.trial.collectAsStateWithLifecycle()
    val byClock = Soundscape.tuneAt(LocalTime.now().hour)
    val t = now ?: byClock
    var at by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(now?.id) { while (now != null) { at = LoopMixer.progress; delay(400) }; at = 0f }
    LifaCard(accent = p.indigo) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(50.dp).clip(CircleShape).background(p.surface), contentAlignment = Alignment.Center) { LifaIcon(t.icon, null, size = 32.dp) }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(t.name, style = MaterialTheme.typography.titleMedium, color = p.ink)
                Text(
                    when { now == null -> why.ifBlank { "先安靜著" }; trial.isNotBlank() -> "試聽中，再點一下就停"; else -> "現在這一段・" + nextTune(t.id) },
                    style = MaterialTheme.typography.labelMedium, color = p.ink2,
                )
            }
            Switch(
                prefs.sndMusicOn, { v -> SoundFx.play(if (v) Cue.ON else Cue.OFF); onSwitch(v) },
                colors = SwitchDefaults.colors(checkedTrackColor = p.mint, checkedThumbColor = p.surface, uncheckedTrackColor = p.surface2, uncheckedThumbColor = p.ink3, uncheckedBorderColor = p.line),
            )
        }
        (Soundscape.tunes + Soundscape.places).chunked(4).forEach { row -> Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { x ->
                val on = now?.id == x.id
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(if (on) p.sel else p.surface).clickable(role = Role.Button) { Soundscape.trial(x.id) }.padding(vertical = 9.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    LifaIcon(if (trial == x.id) "stop" else x.icon, null, size = 24.dp)
                    Text(x.name, style = MaterialTheme.typography.labelMedium, color = if (on) p.onStar else p.ink, maxLines = 1, modifier = Modifier.padding(top = 3.dp))
                    Canvas(Modifier.padding(top = 5.dp).fillMaxWidth(0.72f).height(5.dp)) {
                        val r = CornerRadius(size.height / 2)
                        drawRoundRect(p.ink.copy(alpha = 0.14f), cornerRadius = r)
                        if (on) drawRoundRect(p.ink.copy(alpha = 0.55f), size = Size(size.width * at.coerceIn(0.04f, 1f), size.height), cornerRadius = r)
                    }
                }
            }
        } }
        Hint("聽歌、錄音、開白噪音的時候會自己讓開。安全屋和睡前也不放。", Modifier.padding(top = 10.dp))
    }
}

private fun nextTune(id: String): String { val l = Soundscape.tunes; val i = l.indexOfFirst { it.id == id }; return if (i < 0) "離開這裡就換回來" else l[(i + 1) % l.size].let { "${it.from} 點換「${it.name}」" } }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CueSet(set: String, cues: List<Cue>) {
    val p = LifaTheme.colors
    var openIt by rememberSaveable { mutableStateOf(false) }
    val icon = when (set) { "做完" -> "stamp"; "遊戲" -> "gacha"; "生活" -> "paw"; "顯化" -> "wand"; "茶話" -> "teacup"; "提醒" -> "bell"; else -> "bubble" }
    LifaCard {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(role = Role.Button) { SoundFx.play(if (openIt) Cue.FOLD_CLOSE else Cue.FOLD_OPEN); openIt = !openIt }, verticalAlignment = Alignment.CenterVertically) {
            LifaIcon(icon, null, size = 28.dp)
            Text(set, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(start = 10.dp).weight(1f))
            Text("${cues.size} 種", style = MaterialTheme.typography.labelMedium, color = p.ink3)
            LifaIcon(if (openIt) "down" else "chev", if (openIt) "收起來" else "打開", Modifier.padding(start = 8.dp), size = 18.dp, tint = p.ink3)
        }
        if (openIt) androidx.compose.runtime.CompositionLocalProvider(LocalOnWhite provides true) {
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { cues.forEach { c -> Chip(c.label, false, { SoundFx.play(c) }) } }
        }
    }
}

// ───────────────────────────── 聽不到？ ─────────────────────────────

private class Probe(val icon: String, val title: String, val sub: String, val ok: Boolean, val fix: String = "", val act: () -> Unit = {})

/** 一項一項檢查聲音卡在哪裡，能修的直接修。 */
@Composable
private fun SoundCheck(vm: LifaViewModel, prefs: UserPrefs, onSpeaker: () -> Unit, onSettings: () -> Unit, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    val tick by produceState(0) { while (true) { delay(700); value++ } }
    /** 0 還沒試｜1 放了，等你說｜2 還是沒聽到 */
    var ask by rememberSaveable { mutableIntStateOf(0) }
    val list = remember(tick, prefs) { probes(ctx, am, vm, prefs, onSpeaker) }
    val bad = list.filter { !it.ok }
    LaunchedEffect(Unit) { if (list.all { it.ok }) { SoundFx.play(Cue.GLOW); ask = 1 } }
    Dialog(onDismissRequest = onClose) {
        Box {
            Column(Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(topStart = 38.dp, topEnd = 34.dp, bottomEnd = 40.dp, bottomStart = 36.dp)).background(p.note).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 18.dp)) {
                Text(
                    when { ask == 2 -> "那可能卡在手機那邊"; bad.isEmpty() && ask == 1 -> "都開著。剛剛放了一聲，有聽到嗎？"; bad.isEmpty() -> "都開著，應該聽得到"; else -> "找到了，" + bad.first().sub.let { if (bad.first().title == "媒體音量") "手機的媒體音量是 0。" else "${bad.first().title}：$it。" } },
                    style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(horizontal = 6.dp),
                )
                if (ask == 2) Text(
                    "先拔掉耳機或關掉藍牙再試一次。還是沒有的話，回到這一頁長按最上面的「聲音」，就叫得出「哪裡怪怪的」，傳給我看是哪裡。",
                    style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                )
                Spacer(Modifier.size(8.dp))
                list.forEach { r ->
                    Row(
                        Modifier.fillMaxWidth().padding(top = 7.dp).defaultMinSize(minHeight = 54.dp).clip(RoundedCornerShape(27.dp)).background(if (r.ok) p.mix(p.leaf, 0.14f) else p.mix(p.orange, 0.30f)).padding(start = 13.dp, end = 9.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LifaIcon(r.icon, null, size = 28.dp); Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) { Text(r.title, style = MaterialTheme.typography.titleSmall, color = p.ink); Text(r.sub, style = MaterialTheme.typography.labelMedium, color = p.ink2) }
                        if (r.ok) Box(Modifier.size(30.dp).clip(CircleShape).background(p.leaf), contentAlignment = Alignment.Center) { LifaIcon("check", "沒問題", size = 17.dp, tint = Color.White) }
                        else if (r.fix.isNotBlank()) NookButton(r.fix, { r.act() }, kind = ButtonKind.STAR, small = true)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    if (ask == 1 && bad.isEmpty()) {
                        NookButton("沒有", { SoundFx.reset(); ask = 2 }, Modifier.weight(1f), kind = ButtonKind.SOFT)
                        NookButton("聽到了", onClose, Modifier.weight(1f), kind = ButtonKind.PRIMARY, icon = "check")
                    } else {
                        NookButton("放一聲聽聽", { SoundFx.play(Cue.GLOW); ask = 1 }, Modifier.weight(1f), kind = ButtonKind.SOFT, cue = Cue.GLOW)
                        NookButton("好了", onClose, Modifier.weight(1f), kind = ButtonKind.PRIMARY)
                    }
                }
            }
            Text("Lifa", style = MaterialTheme.typography.titleSmall, color = Color(0xFF4A2C10), modifier = Modifier.offset(x = 22.dp).rotate(-4f).clip(RoundedCornerShape(50)).background(p.orange).padding(horizontal = 16.dp, vertical = 4.dp))
        }
    }
}

private fun probes(ctx: Context, am: AudioManager?, vm: LifaViewModel, prefs: UserPrefs, onSpeaker: () -> Unit): List<Probe> = buildList {
    val store = vm.prefsStore
    val vol = runCatching { am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0 }.getOrDefault(0)
    val max = runCatching { am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15 }.getOrDefault(15).coerceAtLeast(1)
    add(Probe("phone", "媒體音量", if (vol == 0) "現在是 0" else "現在是 ${vol * 100 / max}%", vol > 0, "幫我調到一半") { runCatching { am?.setStreamVolume(AudioManager.STREAM_MUSIC, max / 2, 0) }; SoundFx.play(Cue.GLOW) })
    add(Probe("sound", "App 的喇叭", if (prefs.sound) "開著" else "關著", prefs.sound, "打開", onSpeaker))
    add(Probe("moon", "低刺激模式", if (prefs.lowStim) "開著，音樂和環境音會停" else "沒有開", !prefs.lowStim, "關掉") { vm.setLowStim(false) })
    val silent = runCatching { am?.ringerMode != AudioManager.RINGER_MODE_NORMAL }.getOrDefault(false)
    if (silent) add(Probe("bell", "手機開著靜音", if (prefs.sndFollow) "App 跟著安靜" else "沒關係，App 照媒體音量出聲", !prefs.sndFollow, "不要跟") { vm.exec { store.setSndFollow(false) } })
    val zen = runCatching { (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.currentInterruptionFilter }.getOrNull()
    if (zen == NotificationManager.INTERRUPTION_FILTER_NONE) add(Probe("lock", "勿擾", "開在「完全靜音」", false, "去看看") { runCatching { ctx.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } })
    if (prefs.sndTap < 0.05f) add(Probe("stamp", "點按的音量", "拉到底了", false, "拉回來") { vm.exec { store.setSndVolume(SndGroup.TAP, 0.7f) } })
    if (VoiceNotes.recording.value) add(Probe("mic", "正在錄音", "錄完就會有聲音了", false))
    val (name, away) = outlet(am)
    add(Probe("mic", "聲音從哪裡出來", name, !away))
    if (prefs.sndNight && LocalTime.now().hour.let { it >= 22 || it < 7 }) add(Probe("moon", "晚上自動小聲", "現在只有一半大聲", true))
}

/** 聲音現在會從哪裡出來；第二個值是「不在手機本身」。 */
private fun outlet(am: AudioManager?): Pair<String, Boolean> {
    val all = runCatching {
        if (Build.VERSION.SDK_INT >= 33) am?.getAudioDevicesForAttributes(SoundFx.attrs()).orEmpty() else am?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.toList().orEmpty()
    }.getOrDefault(emptyList())
    val blue = setOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO, 26, 27, 30)
    val wire = setOf(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE)
    all.firstOrNull { it.type in blue }?.let { return "藍牙：${it.productName?.toString()?.ifBlank { null } ?: "耳機或喇叭"}，聲音跑去那邊了" to true }
    if (all.any { it.type in wire }) return "耳機" to false
    if (all.any { it.type == AudioDeviceInfo.TYPE_HDMI || it.type == AudioDeviceInfo.TYPE_DOCK }) return "外接的螢幕或底座" to true
    return "手機喇叭，不是藍牙耳機" to false
}

/** 雨聲三層分開調，邊調邊聽。 */
@Composable
private fun RainCard(vm: LifaViewModel) {
    val p = LifaTheme.colors; val ctx = androidx.compose.ui.platform.LocalContext.current; val mix = app.everley.lifaos.audio.RainMix
    val on by app.everley.lifaos.audio.NoisePlayer.playing.collectAsStateWithLifecycle(); val rain = on == app.everley.lifaos.data.preferences.NoiseKind.RAIN
    var far by remember { mutableFloatStateOf(mix.far) }; var roof by remember { mutableFloatStateOf(mix.roof) }; var leaf by remember { mutableFloatStateOf(mix.leaf) }; var tone by remember { mutableFloatStateOf(mix.bright) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { mix.save(ctx) } }
    LifaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("rain", null, size = 30.dp); Column(Modifier.weight(1f).padding(start = 10.dp)) { Text("雨聲", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("避難小島、計時器和陪伴裡的雨都用這一份") }
            app.everley.lifaos.ui.components.NookButton(if (rain) "停" else "聽聽看", { vm.setNoise(if (rain) app.everley.lifaos.data.preferences.NoiseKind.OFF else app.everley.lifaos.data.preferences.NoiseKind.RAIN) }, kind = app.everley.lifaos.ui.components.ButtonKind.SOFT, small = true)
        }
        @Composable fun row(n: String, v: Float, max: Float, set: (Float) -> Unit) = Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) { Text(n, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.width(76.dp)); LifaSlider(v / max, { set(it * max) }, p.ice, n, Modifier.weight(1f), onDone = { mix.save(ctx) }) }
        row("遠遠的雨", far, 1.5f) { far = it; mix.far = it }; row("屋簷滴水", roof, 1.5f) { roof = it; mix.roof = it }; row("葉子上", leaf, 1.5f) { leaf = it; mix.leaf = it }; row("清脆一點", tone, 1f) { tone = it; mix.bright = it }
    }
}
