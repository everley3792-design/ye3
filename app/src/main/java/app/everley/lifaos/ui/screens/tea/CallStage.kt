// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/CallStage.kt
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
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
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
import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.zIndex
import app.everley.lifaos.audio.Ear
import app.everley.lifaos.audio.HerVoice
import app.everley.lifaos.audio.MusicBox
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.screens.daily.recs
import java.time.LocalDateTime
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** 全部可以講的電話：新的八通，加上以前的「走夜路、叫你起床……」 */
internal val CALLS: List<HerCall> by lazy { LifeBook.pack.calls + HerCornerBook.calls.map { c -> HerCall(c.id, c.name, c.sub, c.icon, c.art, "me", (listOf(c.hi) + c.lines + c.bye).map { CallLine(it) }) } }

private val GLASS = Color(0x33FFFFFF)

/** 她在的地方當背景：慢慢推近、上面壓一層夜色，字才看得清楚。 */
@Composable
private fun Backdrop(art: String, dark: Float) {
    val z = rememberLoop(1.04f, 1.14f, 16_000)
    BarsTone(true)
    Pic("art:$art", Modifier.fillMaxSize().bleedBars().graphicsLayer { scaleX = z.value; scaleY = z.value }, edge = 900)
    Box(Modifier.fillMaxSize().bleedBars().background(Brush.verticalGradient(listOf(Color(0xFF1C1930).copy(alpha = dark * 0.75f), Color(0xFF1C1930).copy(alpha = dark * 0.55f), Color(0xFF14121F).copy(alpha = (dark * 1.25f).coerceAtMost(0.96f))))))
}

/** 來電：整個畫面響起來。把聽筒往右滑接起來，往左滑先不接（點兩邊的字也可以）。 */
@Composable
fun RingStage(vm: LifaViewModel, r: RecordEntity, onYes: () -> Unit, onNo: () -> Unit) {
    val c = LocalContext.current
    val her = rememberHerFace(vm)
    val now = remember { HerClock.at(LocalDateTime.now()) }
    val wave = rememberLoop(0f, 1f, 2400, reverse = false, linear = true)
    LaunchedEffect(Unit) { MusicBox.stop(); repeat(20) { SoundFx.play(Cue.R_HER); Haptics.success(c); delay(2600) } }
    BackHandler { onNo() }
    Box(Modifier.fillMaxSize().zIndex(40f).catchTaps()) {
        Backdrop(CALLS.firstOrNull { it.id == r.refId }?.art ?: now.act.art, 0.62f)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(36.dp))
            Text(her.name, style = MaterialTheme.typography.displayMedium, color = Color.White)
            Text("來電中", style = MaterialTheme.typography.titleMedium, color = Color(0xE6FFFFFF), modifier = Modifier.padding(top = 6.dp))
            if (now.act.place.isNotBlank()) Text("在${now.act.place}", style = MaterialTheme.typography.bodyLarge, color = Color(0xB3FFFFFF))
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(300.dp)) { for (k in 0..2) { val v = (wave.value + k / 3f) % 1f; drawCircle(her.color.copy(alpha = (1 - v) * 0.42f), 78.dp.toPx() + v * 70.dp.toPx()) } }
                val shake = rememberLoop(-1f, 1f, 160)
                FaceDot(her, 148.dp, Modifier.graphicsLayer { rotationZ = if (wave.value < 0.35f) shake.value * 2.2f else 0f })
            }
            AnswerSlider(onYes, onNo)
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun AnswerSlider(onYes: () -> Unit, onNo: () -> Unit) {
    val c = LocalContext.current
    val co = rememberCoroutineScope()
    val x = remember { Animatable(0f) }
    val hint = rememberLoop(-1f, 1f, 1300)
    BoxWithConstraints(Modifier.fillMaxWidth().widthIn(max = 420.dp).height(86.dp).clip(RoundedCornerShape(50)).background(GLASS)) {
        val lim = constraints.maxWidth / 2f - with(LocalDensity.current) { 43.dp.toPx() }
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Text("先不接", Modifier.weight(1f).clickable(role = Role.Button, onClick = onNo).padding(vertical = 26.dp).graphicsLayer { alpha = 0.6f + (-x.value / lim).coerceIn(0f, 0.4f) }, color = Color.White, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.width(86.dp))
            Text("接起來", Modifier.weight(1f).clickable(role = Role.Button, onClick = onYes).padding(vertical = 26.dp).graphicsLayer { alpha = 0.6f + (x.value / lim).coerceIn(0f, 0.4f) }, color = Color.White, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        }
        Box(
            Modifier.align(Alignment.Center).offset { IntOffset((x.value + if (x.isRunning || x.value != 0f) 0f else hint.value * 9.dp.toPx()).roundToInt(), 0) }.size(74.dp).clip(CircleShape)
                .drawBehind { drawRect(lerp(lerp(Color(0xFF6BBF6A), Color(0xFFE98A82), (-x.value / lim * 1.6f).coerceIn(0f, 1f)), Color(0xFF6BBF6A), (x.value / lim).coerceIn(0f, 1f))) }
                .semantics { contentDescription = "接聽，往右滑接起來，往左滑先不接"; onClick { onYes(); true } }
                .pointerInput(lim) {
                    detectHorizontalDragGestures(onDragEnd = { co.launch { if (x.value > lim * 0.62f) { Haptics.success(c); onYes() } else if (x.value < -lim * 0.62f) { Haptics.tap(c); onNo() } else x.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 420f)) } }) { ch, d -> ch.consume(); co.launch { x.snapTo((x.value + d).coerceIn(-lim, lim)) } }
                }, contentAlignment = Alignment.Center,
        ) { LifaIcon("phone", null, Modifier.graphicsLayer { rotationZ = (x.value / lim).coerceIn(-1f, 0f) * -135f }, size = 34.dp, tint = Color.White) }
    }
}

@Composable
internal fun rememberHerFace(vm: LifaViewModel): Face {
    val t = vm.rows("tulpas") { it.tulpaDao().observeAll() }.let { l -> l.firstOrNull { "霖蘅" in it.name || it.name.contains("rainne", true) } ?: l.firstOrNull() }
    return Face(TeaWho.HER, t?.name?.substringBefore(' ')?.ifBlank { "霖蘅" } ?: "霖蘅", t?.imageUri.orEmpty(), hexColor(t?.colorHex ?: "#4FB3A5"), "fan", "", t?.note.orEmpty())
}

/** 打給她：挑想聊什麼 */
@Composable
fun CallPick(d: TeaData) {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    val c = LocalContext.current
    fun dial(k: HerCall) { val id = TimeUtil.newId("hc"); d.vm.exec { save(RecordEntity(id, HerRec.CALL, k.name, refId = k.id, tag = "out", state = "dial", at = TimeUtil.nowIso())) }; d.nav.go("talk/$id") }
    Column(Modifier.fillMaxSize()) {
        TeaTop("打給${her.name}", d, icon = "phone") { TeaIcon("mic", "她的聲音") { d.nav.go("pack") } }
        androidx.compose.foundation.lazy.LazyColumn(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { CallNotes(d) }
            items(CALLS.size) { i ->
                val x = CALLS[i]; val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                Row(Modifier.fillMaxWidth().squish(src, 0.97f).clip(RoundedCornerShape(30.dp)).background(p.surface).clickable(src, null, role = Role.Button) { SoundFx.play(Cue.OPEN); dial(x) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pic("art:${x.art}", Modifier.size(74.dp).clip(RoundedCornerShape(22.dp)), edge = 220)
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) { Text(x.name, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(x.sub, style = MaterialTheme.typography.bodyMedium, color = p.ink2) }
                    Box(Modifier.size(46.dp).clip(CircleShape).background(p.leaf), contentAlignment = Alignment.Center) { LifaIcon("phone", null, size = 24.dp, tint = Color.White) }
                }
            }
            item { Hint("不會真的撥電話出去。她會等你講完才接話：聲音只在手機裡判斷大小聲，不存檔也不上傳。" + if (Ear.smart(c)) "這支手機有離線辨識，所以有幾個字她聽得懂。" else "") }
        }
    }
}

private class Sub(val text: String, val mine: Boolean = false)

/** 通話中。 */
@Composable
fun TalkStage(d: TeaData, id: String) {
    val c = LocalContext.current
    val view = LocalView.current
    val co = rememberCoroutineScope()
    val her = LocalCast.current.her
    val rec = d.vm.recs(HerRec.CALL).firstOrNull { it.id == id }
    val clips = d.vm.recs("hervoice").associate { it.refId to it.body }
    val call = remember(rec?.refId) { CALLS.firstOrNull { it.id == rec?.refId } }
    if (rec == null || call == null) { Box(Modifier.fillMaxSize().background(Color(0xFF1C1930))); return }
    val here = remember { HerClock.at(LocalDateTime.now()) }
    var up by rememberSaveable { mutableStateOf(rec.tag != "out") }
    var from by rememberSaveable { mutableLongStateOf(if (rec.tag != "out") System.currentTimeMillis() else 0L) }
    var over by rememberSaveable { mutableStateOf("") }
    var mute by rememberSaveable { mutableStateOf(!Ear.allowed(c)) }
    var subs by rememberSaveable { mutableStateOf(true) }
    var quiet by rememberSaveable { mutableStateOf(false) }
    var sub by remember { mutableStateOf<Sub?>(null) }
    var ask by remember { mutableStateOf<CallLine?>(null) }
    var skip by remember { mutableIntStateOf(0) }
    val speaking by HerVoice.speaking.collectAsStateWithLifecycle()
    val ear by Ear.level.collectAsStateWithLifecycle()
    var listening by remember { mutableStateOf(false) }
    var said by remember { mutableStateOf<String?>(null) }
    val mine = remember { ArrayList<String>() }
    val clock = rememberNow(up, 1000)
    val micAsk = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> mute = !ok; if (!ok) LifaMessenger.banner("沒關係，用點的也可以跟她說話", "通話", "mic") }
    DisposableEffect(Unit) { view.keepScreenOn = true; MusicBox.stop(); onDispose { view.keepScreenOn = false; HerVoice.stop() } }
    val left = rememberUpdatedState(Triple(up, over, from))
    DisposableEffect(Unit) { onDispose { val (u, o, t) = left.value; if (o.isEmpty()) d.vm.exec { if (u) endCall(id, ((System.currentTimeMillis() - t) / 1000).toInt()) else callNote(id, "cancel", 0) } } }
    fun hang(why: String) { if (over.isNotEmpty()) return; over = why; HerVoice.stop(); SoundFx.play(Cue.BACK); Haptics.tap(c); val s = if (from > 0) ((System.currentTimeMillis() - from) / 1000).toInt() else 0; d.vm.exec { if (up) { endCall(id, s); val told = mine.filter { it.length > 1 }.distinct().takeLast(6); if (told.isNotEmpty()) database.recordDao().getById(id)?.let { save(it.copy(body = "你說：" + told.joinToString("、"))) }; if (s >= 60) kitDone("call", 40, "sk_social", 6, "light", "霖蘅來電") } else callNote(id, "cancel", 0) } }
    LaunchedEffect(over) { if (over.isNotEmpty()) { delay(1500); if (!d.nav.back()) d.exit() } }
    BackHandler { hang("通話結束") }

    // 撥出去：嘟——嘟——，她走過來接
    LaunchedEffect(Unit) {
        if (up) return@LaunchedEffect
        val rings = if (call.id in setOf("sad", "walk", "night") || !here.asleep && here.busy < 2) 2 + (id.hashCode() and 1) else 5
        repeat(rings) { SoundFx.play(Cue.SOFT, rate = 0.7f, gain = 0.7f); delay(2100) }
        if (over.isNotEmpty()) return@LaunchedEffect
        if (rings >= 5) { over = if (here.asleep) "她睡著了" else "她正在忙"; d.vm.exec { callNote(id, "none", 0); save(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.HER, if (here.asleep) "我睡著了，手機在桌上。醒來第一個回你。" else "我在${here.act.name}，手上走不開。等一下打給你。", source = "late", seen = false, at = here.until.plusMinutes(3).atZone(TimeUtil.zone).toOffsetDateTime().toString())); app.everley.lifaos.worker.HerAlarm.schedule(c) }; return@LaunchedEffect }
        Haptics.success(c); up = true; from = System.currentTimeMillis()
    }
    // 對話本身
    LaunchedEffect(up) {
        if (!up || over.isNotEmpty()) return@LaunchedEffect
        launch { HerVoice.open(c) }
        delay(900)
        val soft = if (call.id == "sleep" || call.id == "night") 0.55f else 1f
        suspend fun speak(t: String) { sub = Sub(t); val clip = clips[voiceKey(t)].orEmpty(); if (quiet) delay(1200L + t.length * 150L) else HerVoice.say(c, t, clip, soft) }
        val lines = call.lines
        var i = 0
        while (over.isEmpty()) {
            val l = lines.getOrNull(i)
            if (l == null) {
                // 腳本講完了也不會掛：她留在線上，偶爾說一句
                delay(if (call.id in setOf("sleep", "company")) 40_000 else 15_000)
                if (call.id != "sleep") (here.act.story + LifeBook.pack.talk["afternoon"].orEmpty()).randomOrNull()?.let { speak(it) }
                continue
            }
            speak(l.t)
            if (l.q == 1 || call.id !in setOf("sleep", "company") && call.who != "me" && l.t.length < 6) {
                ask = l; said = null; listening = true
                val heard = coroutineRace(co, { if (mute) null else Ear.listen(c, 11_000) }, { said }, { skip })
                listening = false; ask = null
                val t = heard.orEmpty()
                if (t.isNotBlank()) { sub = Sub(t, true); mine += t }
                val r = l.r.firstOrNull { a -> app.everley.lifaos.data.content.TeaEn.hears(a[0], t) }?.get(1) ?: if (t.isNotBlank() || heard == "") l.r.randomOrNull()?.takeIf { l.r.size == 1 }?.get(1) ?: listOf("嗯，我聽到了。", "這樣啊。", "嗯嗯。").random().takeIf { l.r.isNotEmpty() } else null
                delay(420)
                if (r != null) speak(r)
            } else { val s0 = skip; var w = 0; val gap = if (l.t.startsWith("……") || call.id == "company") 5200 else if (call.id == "sleep" || call.id == "night") 2600 else 900; while (w < gap && skip == s0) { delay(100); w += 100 } }
            i++
        }
    }

    Box(Modifier.fillMaxSize().catchTaps().pointerInput(Unit) { detectTapGestures { skip++; HerVoice.stop() } }) {
        Backdrop(if (up) call.art else here.act.art, if (call.id == "sleep" || call.id == "night") 0.86f else 0.58f)
        Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(her.name, style = MaterialTheme.typography.headlineMedium, color = Color.White, modifier = Modifier.padding(top = 22.dp))
            Text(if (over.isNotEmpty()) over else if (!up) "撥號中……" else TimeUtil.mmss(clock - from), style = MaterialTheme.typography.titleMedium.copy(fontFamily = Fredoka), color = Color(0xCCFFFFFF), modifier = Modifier.padding(top = 4.dp))
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val pulse by animateFloatAsState(if (speaking) 1f else 0f, tween(260), label = "pulse")
                val beat = rememberLoop(0.2f, 1f, 260)
                val breath = rememberLoop(0.985f, 1.015f, 2600)
                Canvas(Modifier.size(300.dp)) {
                    drawCircle(her.color.copy(alpha = 0.22f + pulse * beat.value * 0.14f), 92.dp.toPx() + pulse * beat.value * 18.dp.toPx())
                    drawCircle(her.color.copy(alpha = 0.14f * pulse), 106.dp.toPx() + pulse * beat.value * 34.dp.toPx())
                }
                FaceDot(her, 168.dp, Modifier.graphicsLayer { scaleX = breath.value; scaleY = breath.value })
                if (listening && !mute) Canvas(Modifier.align(Alignment.BottomCenter).size(190.dp, 46.dp)) { for (k in 0 until 21) { val f = 1f - kotlin.math.abs(k - 10) / 11f; val h = (4.dp.toPx() + ear * f * size.height * (0.7f + 0.3f * sin((k * 0.9f + clock / 90f) * PI.toFloat() / 3))); drawRoundRect(Color(0xE6FFFFFF), Offset(k * size.width / 21, (size.height - h) / 2), Size(5.dp.toPx(), h), CornerRadius(3.dp.toPx())) } }
            }
            if (subs && up) Crossfade(sub, animationSpec = tween(320), label = "sub", modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp)) { s ->
                Text(if (s == null) "" else if (s.mine) "「${s.text}」" else s.text, style = MaterialTheme.typography.titleLarge.copy(lineHeight = 32.sp), color = if (s?.mine == true) Color(0xB3FFFFFF) else Color(0xFFFFFDF4), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            } else Spacer(Modifier.height(96.dp))
            AnimatedVisibility(ask != null) {
                Row(Modifier.fillMaxWidth().sideScroll().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    val opts = ask?.r?.map { it[0].substringBefore(',') }.orEmpty() + listOf("嗯")
                    opts.forEach { o -> Text(o, style = MaterialTheme.typography.titleSmall, color = Color.White, modifier = Modifier.clip(RoundedCornerShape(50)).background(GLASS).clickable(role = Role.Button) { said = o }.padding(horizontal = 18.dp, vertical = 11.dp)) }
                }
            }
            if (call.id == "walk" && up) Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NookButton("覺得不對勁，撥 110", { runCatching { c.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:110")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }, Modifier.weight(1.4f), kind = ButtonKind.LEAF, icon = "phone")
                NookButton("平安卡", { d.openApp("safety") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "buoy")
            }
            Row(Modifier.fillMaxWidth().widthIn(max = 420.dp).padding(bottom = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Knob(if (mute) "mute" else "mic", if (mute) "麥克風關" else "麥克風開", !mute) { if (mute && !Ear.allowed(c)) micAsk.launch(Manifest.permission.RECORD_AUDIO) else mute = !mute }
                Knob("bubble", "字幕", subs) { subs = !subs }
                val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                Box(Modifier.size(78.dp).squish(src, 0.88f).clip(CircleShape).background(Color(0xFFE5736A)).clickable(src, null, role = Role.Button) { hang("通話結束") }.semantics { contentDescription = "掛電話" }, contentAlignment = Alignment.Center) { LifaIcon("phone", null, Modifier.graphicsLayer { rotationZ = 135f }, size = 34.dp, tint = Color.White) }
                Knob(if (quiet) "mute" else "sound", if (quiet) "只看字" else "聽聲音", !quiet) { quiet = !quiet; if (quiet) HerVoice.stop() }
                Knob("chat", "傳訊息", false) { d.nav.go("chat") }
            }
        }
    }
}

/** 三件事誰先到就用誰：講完話、點了選項、碰了畫面 */
private suspend fun coroutineRace(co: kotlinx.coroutines.CoroutineScope, listen: suspend () -> String?, tapped: () -> String?, skip: () -> Int): String? {
    val s0 = skip(); var out: String? = null; var done = false
    val job = co.launch { out = listen(); if (out != null) done = true }
    var t = 0
    try { while (!done && t < 60_000) { tapped()?.let { return it }; if (skip() != s0) return null; if (job.isCompleted && t > 12_000) return null; delay(80); t += 80 } } finally { job.cancel() }
    return out
}

@Composable
private fun Knob(icon: String, label: String, on: Boolean, onClick: () -> Unit) {
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(56.dp).squish(src, 0.88f).clip(CircleShape).background(if (on) Color(0xE6FFFDF4) else GLASS).clickable(src, null, role = Role.Button) { SoundFx.play(Cue.TAP); onClick() }.semantics { contentDescription = label }, contentAlignment = Alignment.Center) { LifaIcon(icon, null, size = 26.dp, tint = if (on) Color(0xFF5B4636) else Color.White) }
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xCCFFFFFF), modifier = Modifier.padding(top = 5.dp))
    }
}

internal fun voiceKey(t: String): String = "v" + t.trim().hashCode().toUInt().toString(36)

/** 她的聲音：調手機語音，或一句一句錄成語音包。 */
@Composable
fun VoicePackPage(d: TeaData) {
    val p = LifaTheme.colors
    val c = LocalContext.current
    val co = rememberCoroutineScope()
    val her = LocalCast.current.her
    val have = d.vm.recs("hervoice").associateBy { it.refId }
    var pick by rememberSaveable { mutableStateOf("chat") }
    var on by remember { mutableStateOf("") }
    var pitch by remember { mutableFloatStateOf(1.08f) }; var rate by remember { mutableFloatStateOf(0.9f) }
    var ok by remember { mutableStateOf<Boolean?>(null) }
    val mic = rememberMic()
    val recording by app.everley.lifaos.audio.VoiceNotes.recording.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { ok = HerVoice.open(c); pitch = HerVoice.pitch; rate = HerVoice.rate }
    DisposableEffect(Unit) { onDispose { HerVoice.stop() } }
    val call = CALLS.first { it.id == pick }
    val lines = (call.lines.flatMap { l -> listOf(l.t) + l.r.map { it[1] } }).filter { it.replace("……", "").isNotBlank() }.distinct()
    Column(Modifier.fillMaxSize()) {
        TeaTop("${her.name}的聲音", d, icon = "mic")
        androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                LifaCard(accent = her.color) {
                    Text("手機的聲音", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Hint(when (ok) { null -> "正在找……"; true -> "離線也能用。調到比較像她的樣子。"; else -> "這支手機還沒有中文語音。到系統設定搜尋「文字轉語音」，下載中文（台灣）就好。" })
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("高低", color = p.ink2, modifier = Modifier.width(44.dp)); RoundSlider(pitch, { pitch = it; HerVoice.pitch = it }, 0.7f..1.5f, her.color, "聲音高低", Modifier.weight(1f), onDone = { HerVoice.keep(c) }) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("快慢", color = p.ink2, modifier = Modifier.width(44.dp)); RoundSlider(rate, { rate = it; HerVoice.rate = it }, 0.5f..1.3f, her.color, "說話快慢", Modifier.weight(1f), onDone = { HerVoice.keep(c) }) }
                    NookButton("聽聽看", { co.launch { HerVoice.say(c, "水開了。你那邊今天怎麼樣？") } }, Modifier.fillMaxWidth().padding(top = 6.dp), kind = ButtonKind.SOFT, icon = "play", small = true)
                }
            }
            item {
                Text("語音包 ${have.size} 句", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
                Hint("錄過的句子，通話時就放錄音；沒錄的用手機的聲音。你錄，或請聲音像她的人錄都可以。", Modifier.padding(start = 4.dp))
                Row(Modifier.sideScroll().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { CALLS.forEach { x -> Chip(x.name, x.id == pick, { pick = x.id; on = "" }) } }
            }
            items(lines.size, key = { voiceKey(lines[it]) + it }) { i ->
                val t = lines[i]; val k = voiceKey(t); val r = have[k]
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(if (r != null) p.mix(her.color, 0.16f) else p.surface).padding(14.dp)) {
                    Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink)
                    if (on == k && recording) RecordBar(Modifier.padding(top = 8.dp)) { got -> on = ""; if (got != null) d.vm.exec { save(RecordEntity("hv_$k", "hervoice", t, got.first, refId = k, num = got.second.toDouble(), at = TimeUtil.nowIso())) } }
                    else Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (r != null) VoicePill(r.body, r.num.toInt(), her.color)
                        NookButton(if (r == null) "錄這句" else "重錄", { on = k; mic() }, kind = ButtonKind.GHOST, icon = "mic", small = true)
                        if (r != null) IconCircleButton("trash", "拿掉這段", { d.vm.delete(r) }, size = 40.dp)
                    }
                }
            }
        }
    }
}
