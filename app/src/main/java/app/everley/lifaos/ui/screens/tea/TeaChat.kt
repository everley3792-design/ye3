// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/TeaChat.kt
package app.everley.lifaos.ui.screens.tea

import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.components.IconCircleButton
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import app.everley.lifaos.audio.MusicBox
import app.everley.lifaos.ui.components.Viewer
import app.everley.lifaos.data.repository.teaSet
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.audio.VoiceNotes
import app.everley.lifaos.audio.Voices
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.SocialMessageEntity
import app.everley.lifaos.data.local.entity.SocialPostEntity
import app.everley.lifaos.data.local.entity.TeaState
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.data.repository.TeaBook
import app.everley.lifaos.data.repository.teaCompany
import app.everley.lifaos.data.repository.teaSuggest
import app.everley.lifaos.data.repository.herSet
import app.everley.lifaos.data.repository.herMeta
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.PicStore
import app.everley.lifaos.ui.components.ShareOut
import app.everley.lifaos.ui.components.rememberLoop
import app.everley.lifaos.ui.components.squish
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.tulpa.RainneDay
import app.everley.lifaos.ui.components.StickerArt
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val REACTIONS = listOf("leaf", "heart", "smile", "star", "drop", "mushroom")

private val LINK = Regex("https://\\S+")

/** 私訊：你說一句，她可能會說的三句放在下面給你挑；也可以直接換成她來寫。 */
@Composable
fun TeaChat(d: TeaData) {
    val p = LifaTheme.colors
    val cast = LocalCast.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var asHer by rememberSaveable { mutableStateOf(false) }
    var text by app.everley.lifaos.ui.components.rememberDraft("tea:chat")
    var tray by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf<SocialMessageEntity?>(null) }
    var care by rememberSaveable { mutableStateOf(false) }
    var boat by rememberSaveable { mutableStateOf(false) }
    var sug by remember { mutableStateOf<List<String>>(emptyList()) }
    var again by remember { mutableStateOf(0) }
    var more by remember { mutableStateOf(false) }
    val recording by VoiceNotes.recording.collectAsStateWithLifecycle()
    // 排在以後才會到的先不顯示；快到的那幾秒顯示她正在打字
    val tick = app.everley.lifaos.ui.screens.common.rememberNow(true, 1000)
    fun ms(m: SocialMessageEntity) = TimeUtil.parse(m.at)?.toEpochMilli() ?: 0L
    val list = remember(d.messages, tick / 1000) { d.messages.filter { ms(it) <= tick + 400 } }
    val comingSoon = d.messages.any { it.author == TeaWho.HER && ms(it) in (tick + 401)..(tick + 5000) }
    val hm = LocalFans.current
    val hnow = rememberHerNow(d.vm)
    val typing by HerTyping.typing.collectAsStateWithLifecycle()
    var quote by remember { mutableStateOf<SocialMessageEntity?>(null) }
    var invite by remember { mutableStateOf(false) }; var find by remember { mutableStateOf(false) }; val pins = d.vm.recs(MSG_PIN)
    // 進來的那一刻，從哪一句開始是新的
    var newFrom by remember { mutableStateOf("?") }; if (newFrom == "?" && d.messages.isNotEmpty()) newFrom = d.messages.firstOrNull { it.author == TeaWho.HER && !it.seen && ms(it) <= tick + 400 }?.id.orEmpty()
    var glow by remember { mutableStateOf("") }
    if (invite) InviteSheet(d) { invite = false }
    DisposableEffect(Unit) { ChatOpen.on = true; onDispose { ChatOpen.on = false } }
    val last = list.lastOrNull()
    val state = rememberLazyListState()
    val auto = d.meta.mode == "auto"

    fun send(m: SocialMessageEntity) {
        SoundFx.play(if (m.author == TeaWho.ME) Cue.MSG_OUT else Cue.MSG_IN)
        if (m.text.isNotBlank()) Voices.say(if (m.author == TeaWho.ME) Voices.ME else "霖蘅", m.text, from = 190)
        val out = m.copy(at = TimeUtil.nowIso(), source = quote?.takeIf { m.author == TeaWho.ME }?.let { q -> "q:${q.id}" } ?: m.source); quote = null
        d.vm.exec { save(out); if (m.author == TeaWho.HER) teaCompany(1) }
        if (auto && m.author == TeaWho.ME) { if (m.audio.isNotBlank() && app.everley.lifaos.audio.Scribe.ok(ctx)) d.scope.launch { val s = app.everley.lifaos.audio.Scribe.read(ctx.applicationContext, m.audio).orEmpty(); val got = out.copy(text = s); if (s.isNotBlank()) d.vm.repo.save(got); if (TeaBook.needsCare(s)) care = true; HerTyping.answer(d.vm, d.scope, ctx.applicationContext, got) } else HerTyping.answer(d.vm, d.scope, ctx.applicationContext, out) }
        if (m.author == TeaWho.ME) { if (TeaBook.needsCare(m.text)) care = true else if (TeaBook.wantsDrink(m.text)) boat = true }
        tray = ""
    }
    fun blank(who: String = if (asHer) TeaWho.HER else TeaWho.ME) = SocialMessageEntity(TimeUtil.newId("sm"), who, source = if (who == TeaWho.HER) "proxy" else "me", asId = if (who == TeaWho.HER) "" else d.who.tea.id)
    fun sendText() { if (text.isNotBlank()) { send(blank().copy(text = text.trim())); text = "" } }

    LaunchedEffect(last?.id, last?.text, again) {
        sug = emptyList()
        val m = last ?: return@LaunchedEffect
        if (m.author != TeaWho.ME || d.meta.mode != "review") return@LaunchedEffect
        val kind = when { m.sticker.isNotBlank() -> "sticker"; m.audio.isNotBlank() -> "voice"; m.image.isNotBlank() -> "photo"; m.postId.isNotBlank() -> "photo"; else -> "" }
        val (k, three) = d.vm.repo.teaSuggest(m.text, kind)
        if (k == "crisis") care = true
        sug = three
    }
    var born by remember { mutableStateOf(true) }
    LaunchedEffect(list.size) { if (list.isEmpty()) return@LaunchedEffect; val i = if (born && newFrom.length > 1) list.asReversed().indexOfFirst { it.id == newFrom } else -1; born = false; if (i > 6) state.scrollToItem(i) else if (i >= 0 || list.last().author == TeaWho.ME || state.firstVisibleItemIndex < 4) state.animateScrollToItem(0) }
    fun jump(id: String) { val i = list.asReversed().indexOfFirst { it.id == id }; if (i >= 0) scope.launch { state.scrollToItem((i + 1).coerceAtLeast(0)); glow = id; delay(1800); glow = "" } }
    if (find) ChatSearch(d, list, { find = false }) { id -> find = false; jump(id) }
    LaunchedEffect(Unit) { d.vm.exec { database.socialMessageDao().getAll().filter { !it.seen }.forEach { save(it.copy(seen = true)) } } }
    LaunchedEffect(list.size) { d.vm.exec { database.socialMessageDao().getAll().filter { !it.seen && ms(it) <= System.currentTimeMillis() + 500 }.forEach { save(it.copy(seen = true)) } } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(9)) { us -> if (us.isNotEmpty()) scope.launch { us.forEach { u -> withContext(Dispatchers.IO) { PicStore.save(ctx, u) }?.let { send(blank().copy(image = it)); delay(120) } } } }
    val mic = rememberMic()

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundBack { if (!d.nav.back()) d.exit() }
            Spacer(Modifier.width(10.dp))
            Row(Modifier.weight(1f).clip(RoundedCornerShape(50)).clickable(role = Role.Button) { d.nav.go("her") }.padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box { FaceDot(cast.her, 44.dp); Box(Modifier.align(Alignment.BottomEnd).size(15.dp).clip(CircleShape).background(p.paper).padding(2.5.dp).clip(CircleShape).background(hnow.color(p))) }; Spacer(Modifier.width(10.dp))
                Column {
                    Text(cast.her.name, style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Text(if (typing || comingSoon) "角色回覆準備中…" else "角色互動・" + hnow.line, style = MaterialTheme.typography.labelSmall, color = if (typing || comingSoon) p.inkOf(cast.her.color) else p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            TeaIcon("search", "找對話", mono = true) { find = true }
            TeaIcon("phone", "打給她") { d.nav.go("call") }
            TeaIcon("list", "更多", mono = true) { more = true }
        }
        pins.maxByOrNull { it.at }?.let { x -> d.messages.firstOrNull { it.id == x.refId } }?.let { m -> Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp).clip(RoundedCornerShape(20.dp)).background(p.mix(p.star, 0.24f)).clickable(role = Role.Button) { jump(m.id) }.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("pin", null, size = 18.dp); Text(m.text, style = MaterialTheme.typography.bodyMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 8.dp)); TeaIcon("x", "拿下來", mono = true, size = 14.dp) { d.vm.exec { database.recordDao().getKind(MSG_PIN).filter { it.refId == m.id }.forEach { delete(it) } } } } }
        if (tray == "paper") PaperTray(d.meta.r.d("paper").ifBlank { "plain" }) { k -> d.vm.exec { teaSet("paper" to k) } }
        val paper = paperOf(d.meta.r.d("paper"))
        Box(Modifier.weight(1f).fillMaxWidth()) {
        LazyColumn(Modifier.fillMaxSize().then(if (paper.id == "plain") Modifier else Modifier.clip(RoundedCornerShape(28.dp)).letterPaper(paper)), state, reverseLayout = true, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val rev = list.asReversed()
if (typing || comingSoon) item(key = "typing") { Typing() }
            // 已讀：她看到最後一句了，還沒回
            if (auto && last?.author == TeaWho.ME && !typing) item(key = "read") { Text(if ((hm?.readAt.orEmpty()) >= last.at) "已讀" else if (hnow.asleep) "她睡著了，醒來就會看到" else "已送達", style = MaterialTheme.typography.labelSmall, color = if (paper.dark) Color(0xCCFFF8E4) else p.ink3, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.fillMaxWidth().padding(end = 6.dp)) }
            itemsIndexed(rev, key = { _, m -> m.id }) { i, m ->
                val older = rev.getOrNull(i + 1)
                val gap = older == null || (TimeUtil.parse(m.at)?.toEpochMilli() ?: 0L) - (TimeUtil.parse(older.at)?.toEpochMilli() ?: 0L) > 40 * 60_000L
                Column(Modifier.fillMaxWidth().animateItem().then(if (glow == m.id) Modifier.clip(RoundedCornerShape(24.dp)).background(p.mix(p.star, 0.4f)) else Modifier)) {
                    if (m.id == newFrom && i > 0) Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.weight(1f).height(2.dp).background(p.mix(p.coral, 0.5f))); Text("　從這裡開始是新的　", style = MaterialTheme.typography.labelSmall, color = p.inkOf(p.coral)); Box(Modifier.weight(1f).height(2.dp).background(p.mix(p.coral, 0.5f))) }
                    if (gap) Text(TimeUtil.friendly(m.at), style = MaterialTheme.typography.labelSmall, color = if (paper.dark) Color(0xCCFFF8E4) else if (paper.id == "plain") p.ink3 else Color(0xB35B4636), modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 10.dp))
                    if (m.postId.startsWith("call:")) CallLog(m, paper.dark) { d.nav.go("call") }
                    else SwipeQuote(m.author == TeaWho.ME, { quote = m }) { Bubble(m, d, first = gap || older?.author != m.author) { Haptics.tick(ctx); menu = m } }
                }
            }
            if (list.isEmpty()) item { TeaEmpty("chat", "還沒有說過話", if (auto) "說什麼都可以，她會自己回你。" else "說什麼都可以。下面會有三句她可能會說的話，你覺得像她，才讓她說。") }
        }
        if (state.firstVisibleItemIndex > 5) IconCircleButton("down", "回到最新", { scope.launch { state.scrollToItem(0) } }, Modifier.align(Alignment.BottomEnd).padding(12.dp), size = 46.dp, background = p.surface)
        }
        if (care) CareCard(d.openApp, Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) { care = false }
        if (boat && !care) Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp).clip(RoundedCornerShape(24.dp)).background(p.mix(p.ice, 0.32f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("boat", null, size = 40.dp); Spacer(Modifier.width(10.dp))
            Text("如果現在很想喝酒，可以先休息十五分鐘，再決定接下來怎麼做。", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f))
            NookButton("上船", { boat = false; d.openApp("boat") }, kind = ButtonKind.LEAF, small = true)
            LifaIcon("x", "收起來", Modifier.clip(CircleShape).clickable { boat = false }.padding(8.dp), size = 16.dp, tint = p.ink3)
        }
        AnimatedVisibility(sug.isNotEmpty() && !recording) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(RoundedCornerShape(26.dp)).background(p.mix(cast.her.color, 0.12f)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FaceDot(cast.her, 24.dp)
                    Text("　她可能會說", style = MaterialTheme.typography.labelMedium, color = p.inkOf(cast.her.color), modifier = Modifier.weight(1f))
                    NookButton("換三句", { again++ }, kind = ButtonKind.GHOST, icon = "refresh", small = true)
                    NookButton("我替她寫", { asHer = true; sug = emptyList() }, kind = ButtonKind.GHOST, icon = "edit", small = true)
                }
                sug.forEach { s ->
                    val src = remember(s) { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    Text(
                        s, Modifier.fillMaxWidth().squish(src, 0.97f).clip(RoundedCornerShape(20.dp)).background(p.surface).clickable(src, null, role = Role.Button) { Haptics.stamp(ctx); send(blank(TeaWho.HER).copy(text = s, source = "draft")) }.padding(horizontal = 16.dp, vertical = 11.dp),
                        style = MaterialTheme.typography.bodyLarge, color = p.ink,
                    )
                }
            }
        }
        // 她問了一個有選項的問題：點一下就回，也可以自己打
        val chain = last?.takeIf { auto && it.author == TeaWho.HER && it.source.startsWith("chain:") }?.let { x -> app.everley.lifaos.data.content.LifeBook.pack.chains.firstOrNull { it.id == x.source.removePrefix("chain:") } }
        AnimatedVisibility(chain != null && text.isBlank() && tray.isEmpty() && !recording) {
            Row(Modifier.fillMaxWidth().sideScroll().padding(horizontal = 12.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { chain?.a.orEmpty().forEach { o -> app.everley.lifaos.ui.components.Chip(o[0], false, { send(blank(TeaWho.ME).copy(text = o[0])) }) } }
        }
        quote?.let { q -> Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp).clip(RoundedCornerShape(18.dp)).background(p.surface).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(4.dp).height(30.dp).clip(CircleShape).background(cast.of(q.author, q.asId).color)); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) { Text("回覆${if (q.author == TeaWho.ME) "自己" else cast.her.name}", style = MaterialTheme.typography.labelSmall, color = p.ink3); Text(q.text.ifBlank { "一則訊息" }, style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            TeaIcon("x", "不回這句了", mono = true, size = 16.dp) { quote = null }
        } }
        if (tray == "sticker") StickerTray(d) { s -> send(blank().copy(sticker = s)) }
        if (tray == "more") Row(Modifier.fillMaxWidth().sideScroll().padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("照片", { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, kind = ButtonKind.SOFT, icon = "image", small = true)
            NookButton("錄一段", { tray = ""; mic() }, kind = ButtonKind.SOFT, icon = "mic", small = true)
            NookButton("貼圖", { tray = "sticker" }, kind = ButtonKind.SOFT, icon = "sticker", small = true)
            NookButton("一起待著", { d.nav.go("together") }, kind = ButtonKind.SOFT, icon = "two", small = true)
        }
        if (recording && !HoldMicState.on) RecordBar { got -> if (got != null) send(blank().copy(audio = got.first, seconds = got.second)) }
        else Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            SpeakerSwitch(asHer, { asHer = it })
            Spacer(Modifier.width(8.dp))
            TeaField(text, { text = it }, if (asHer) "以${cast.her.name}的身分說" else "說點什麼", Modifier.weight(1f), onSend = { sendText() })
            Spacer(Modifier.width(6.dp))
            if (text.isBlank()) { HoldMic(mic) { got -> if (got != null) send(blank().copy(audio = got.first, seconds = got.second)) }; TeaIcon("plus", "更多", mono = true) { tray = if (tray.isEmpty()) "more" else "" } }
            else Box(Modifier.size(48.dp).clip(CircleShape).background(if (asHer) cast.her.color else p.mint).clickable(role = Role.Button) { sendText() }.semantics { contentDescription = "送出" }, contentAlignment = Alignment.Center) { LifaIcon("send", null, size = 23.dp, tint = Color.White) }
        }
    }
    if (more) TeaSheet({ more = false }) { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ListRow("約她", subtitle = "現在，或選個時間", icon = "leaf", onClick = { more = false; invite = true }); ListRow("記憶本", subtitle = "她記得你說過什麼，都可以改", icon = "memo", onClick = { more = false; d.nav.go("ours/memory") })
        ListRow("聊天室", subtitle = "摩爾國王、你的角色、大家一起", icon = "chat", onClick = { more = false; d.nav.go("rooms") }); ListRow("換信紙", icon = "palette", onClick = { more = false; tray = "paper" })
    } }
    menu?.let { m -> MessageMenu(m, d, onQuote = { quote = m; menu = null }) { menu = null } }
}

/** 按下去才問麥克風的使用權；答應了就開始錄。離開這一頁或切去別的 App，麥克風就停，錄到的先留著，回來再決定。 */
@Composable
fun rememberMic(): () -> Unit {
    val ctx = LocalContext.current
    val act = remember(ctx) { ctx.activity() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { if (act?.isChangingConfigurations != true) VoiceNotes.hold() }
    DisposableEffect(act) { onDispose { if (act?.isChangingConfigurations != true) VoiceNotes.hold() } }
    // 開始錄的時候只震一下，不出聲，才不會把提示音錄進去；音樂盒也先停
    fun go() { MusicBox.stop(); Haptics.tick(ctx); if (!VoiceNotes.start()) LifaMessenger.banner("現在錄不了，麥克風可能正被別的 App 用著", "聲音筆記", "mic") }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) go() else LifaMessenger.banner("沒關係，想錄的時候再打開就好", "聲音筆記", "mic") }
    return { if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) go() else ask.launch(Manifest.permission.RECORD_AUDIO) }
}

/** 錄音中：聲波、秒數、取消、收好。 */
@Composable
fun RecordBar(modifier: Modifier = Modifier, onDone: (Pair<String, Int>?) -> Unit) {
    val p = LifaTheme.colors
    val bars = remember { mutableStateListOf<Float>() }
    var ms by remember { mutableLongStateOf(0L) }
    var still by remember { mutableStateOf(VoiceNotes.waiting) }
    // 錄的時候螢幕不要自己暗掉；暗掉會被當成離開，錄音就停了
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(still) { view.keepScreenOn = !still; onDispose { view.keepScreenOn = false } }
    LaunchedEffect(Unit) {
        while (true) {
            if (!VoiceNotes.waiting) { bars += VoiceNotes.level(); if (bars.size > 34) bars.removeAt(0) }
            ms = VoiceNotes.elapsedMs(); still = VoiceNotes.waiting
            if (!still && ms >= VoiceNotes.LIMIT_MS) VoiceNotes.hold()
            delay(90)
        }
    }
    Row(modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).clip(RoundedCornerShape(30.dp)).background(p.surface).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        TeaIcon("x", "不要這段", mono = true) { VoiceNotes.cancel(); onDone(null) }
        Row(Modifier.weight(1f).height(40.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            if (still) Text("錄到這裡停了，要收好嗎？", style = MaterialTheme.typography.labelMedium, color = p.ink2) else bars.forEach { v -> Box(Modifier.weight(1f).fillMaxHeight(0.12f + 0.88f * v).clip(RoundedCornerShape(50)).background(p.coral)) }
        }
        Text(TimeUtil.mmss(ms), style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.padding(horizontal = 10.dp))
        NookButton("收好", { onDone(VoiceNotes.stop()) }, kind = ButtonKind.LEAF, icon = "check", small = true)
    }
}

@Composable
private fun Typing() {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    Row(verticalAlignment = Alignment.Bottom) {
        FaceDot(her, 32.dp); Spacer(Modifier.width(8.dp))
        Row(Modifier.clip(RoundedCornerShape(22.dp)).background(p.mix(her.color, 0.2f)).padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { i -> val v = rememberLoop(0f, 1f, 420, delayMs = i * 140); Box(Modifier.size(9.dp).graphicsLayer { translationY = -v.value * 5.dp.toPx() }.clip(CircleShape).background(p.inkOf(her.color))) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Bubble(m: SocialMessageEntity, d: TeaData, first: Boolean, onLong: () -> Unit) {
    val p = LifaTheme.colors
    val cast = LocalCast.current
    val mine = m.author == TeaWho.ME
    val f = cast.of(m.author, m.asId)
    val ctxB = LocalContext.current
    val quoted = if (m.source.startsWith("q:")) d.messages.firstOrNull { it.id == m.source.removePrefix("q:") }?.text else if (m.source.startsWith("note:")) m.source.removePrefix("note:") else null
    if (!quoted.isNullOrBlank()) Text(quoted, style = MaterialTheme.typography.labelMedium, color = p.ink3, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = if (mine) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start, modifier = Modifier.fillMaxWidth().padding(start = if (mine) 60.dp else 48.dp, end = if (mine) 10.dp else 60.dp, bottom = 2.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start, verticalAlignment = Alignment.Bottom) {
        if (!mine) { if (first) FaceDot(f, 32.dp) else Spacer(Modifier.width(32.dp)); Spacer(Modifier.width(8.dp)) }
        Box {
            val shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = if (mine) 22.dp else 6.dp, bottomEnd = if (mine) 6.dp else 22.dp)
            val tap = Modifier.combinedClickable(onClick = { if (m.postId.isNotBlank() && !m.postId.contains(':')) d.nav.go("post/${m.postId}") else if (LINK.containsMatchIn(m.text)) app.everley.lifaos.net.Online.open(ctxB, LINK.find(m.text)!!.value) else if (m.image.isNotBlank()) Viewer.show(listOf(m.image), title = m.text) }, onLongClick = onLong, onDoubleClick = { SoundFx.play(Cue.LIKE); d.vm.exec { save(m.copy(reaction = if (m.reaction == "heart") "" else "heart")) } })
            when {
                m.sticker.isNotBlank() -> StickerArt(m.sticker, 118.dp, Modifier.clip(RoundedCornerShape(30.dp)).then(tap))
                m.image.isNotBlank() -> Pic(m.image, Modifier.size(210.dp).clip(shape).then(tap), edge = 480)
                m.audio.isNotBlank() -> Box(Modifier.clip(shape).background(if (mine) p.mix(p.sakura, 0.42f) else p.mix(f.color, 0.24f)).then(tap)) { Column { VoicePill(m.audio, m.seconds, if (mine) p.sakura else f.color); if (m.text.isNotBlank()) Text(m.text, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.widthIn(max = 250.dp).padding(start = 14.dp, end = 14.dp, bottom = 10.dp)) } }
                m.postId.startsWith("date:") -> Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
                    if (m.text.isNotBlank()) { Text(m.text, Modifier.widthIn(max = 280.dp).clip(shape).background(if (mine) p.mix(p.sakura, 0.42f) else p.mix(f.color, 0.24f)).then(tap).padding(horizontal = 16.dp, vertical = 11.dp), style = MaterialTheme.typography.bodyLarge, color = p.ink); Spacer(Modifier.height(6.dp)) }
                    DateCard(d, m.postId.removePrefix("date:"))
                }
                m.postId.startsWith("do:") || m.postId.startsWith("mem:") || m.postId.startsWith("go:") -> ActCard(d, m.postId)
                m.postId.isNotBlank() -> SharedPost(d.posts.firstOrNull { it.id == m.postId }, Modifier.clip(shape).background(p.surface).then(tap))
                else -> Text(m.text, Modifier.widthIn(max = 280.dp).clip(shape).background(if (mine) p.mix(p.sakura, 0.42f) else p.mix(f.color, 0.24f)).then(tap).padding(horizontal = 16.dp, vertical = 11.dp), style = MaterialTheme.typography.bodyLarge, color = p.ink)
            }
            if (m.reaction.isNotBlank()) Box(Modifier.align(if (mine) Alignment.BottomStart else Alignment.BottomEnd).offset(x = if (mine) (-10).dp else 10.dp, y = 8.dp).size(28.dp).clip(CircleShape).background(p.surface), contentAlignment = Alignment.Center) { LifaIcon(m.reaction, null, size = 19.dp) }
        }
    }
    if (m.reaction.isNotBlank()) Spacer(Modifier.height(10.dp))
}

@Composable
private fun SharedPost(post: SocialPostEntity?, modifier: Modifier) {
    val p = LifaTheme.colors
    if (post == null) { Text("這則貼文不在了", modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium, color = p.ink3); return }
    val f = LocalCast.current.of(post.author, post.asId)
    Column(modifier.width(210.dp).padding(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) { FaceDot(f, 24.dp); Text("　${f.name}", style = MaterialTheme.typography.labelLarge, color = p.ink) }
        if (post.images.isNotEmpty()) Pic(post.images.first(), Modifier.size(194.dp).clip(RoundedCornerShape(16.dp)), edge = 480)
        Text(post.text, style = MaterialTheme.typography.bodyMedium, color = p.ink, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(6.dp))
    }
}

/** 一段聲音：播放鈕、聲波、秒數。 */
@Composable
fun VoicePill(ref: String, seconds: Int, color: Color, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    val playing by VoiceNotes.playing.collectAsStateWithLifecycle()
    val on = playing == ref
    var prog by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(on) { if (!on) prog = 0f; while (on) { prog = VoiceNotes.progress(); delay(80) } }
    val shape = remember(ref) { val r = kotlin.random.Random(ref.hashCode()); List(22) { 0.25f + r.nextFloat() * 0.75f } }
    Row(modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(p.mix(color, 0.85f)).clickable(role = Role.Button) { if (!VoiceNotes.toggle(ref)) LifaMessenger.banner("這段錄音的檔案不在了", "聲音筆記", "mic") }.semantics { contentDescription = if (on) "停止" else "播放" }, contentAlignment = Alignment.Center) { LifaIcon(if (on) "pause" else "play", null, size = 20.dp, tint = Color.White) }
        Row(Modifier.padding(horizontal = 10.dp).size(118.dp, 28.dp), horizontalArrangement = Arrangement.spacedBy(2.5.dp), verticalAlignment = Alignment.CenterVertically) {
            shape.forEachIndexed { i, v -> Box(Modifier.weight(1f).fillMaxHeight(v).clip(RoundedCornerShape(50)).background(if (on && i <= prog * shape.size) p.inkOf(color) else p.ink3.copy(alpha = 0.45f))) }
        }
        Text("%d:%02d".format(seconds / 60, seconds % 60), style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(end = 8.dp))
    }
}

@Composable
private fun MessageMenu(m: SocialMessageEntity, d: TeaData, onQuote: () -> Unit = {}, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    var edit by remember { mutableStateOf(false) }
    var sure by remember { mutableStateOf(false) }
    if (edit) { TextEditSheet("改一下這句", m.text, "收好", onClose, lines = 3) { t -> d.vm.exec { save(m.copy(text = t.trim())) }; onClose() }; return }
    TeaSheet(onClose) {
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            REACTIONS.forEach { r ->
                Box(Modifier.size(50.dp).clip(CircleShape).background(if (m.reaction == r) p.sel else p.surface).clickable { SoundFx.play(Cue.LIKE); d.vm.exec { save(m.copy(reaction = if (m.reaction == r) "" else r)) }; onClose() }, contentAlignment = Alignment.Center) { LifaIcon(r, null, size = 30.dp) }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ListRow("回覆這句", icon = "bubble", onClick = onQuote)
            if (m.text.isNotBlank()) { val pin = d.vm.recs(MSG_PIN).firstOrNull { it.refId == m.id }; ListRow(if (pin == null) "釘起來" else "拿下來", subtitle = if (pin == null) "放在最上面，找對話也找得到" else "", icon = "pin", onClick = { d.vm.exec { if (pin == null) save(RecordEntity(TimeUtil.newId("mp"), MSG_PIN, m.text.take(40), refId = m.id, at = TimeUtil.nowIso())) else delete(pin) }; onClose() }) }
            if (m.audio.isNotBlank() && app.everley.lifaos.audio.Scribe.ok(ctx)) ListRow(if (m.text.isBlank()) "轉成文字" else "重新轉一次", icon = "feather", onClick = { onClose(); d.vm.exec { val s = app.everley.lifaos.audio.Scribe.read(ctx.applicationContext, m.audio); if (s.isNullOrBlank()) LifaMessenger.banner("這一段聽不清楚，或手機還沒下載語音辨識", "轉成文字", "mic") else save(m.copy(text = s)) } })
            if (m.author == TeaWho.HER && m.text.isNotBlank()) ListRow("這不像她", subtitle = "拿掉，而且以後不會再說這一句", icon = "x", onClick = { d.vm.exec { herSet("never" to (herMeta().never + m.text.trim()).distinct().joinToString("\n")); delete(m) }; onClose() })
            if (m.text.isNotBlank()) {
                ListRow("貼到牆上", subtitle = "變成一則貼文", icon = "leaf", onClick = {
                    d.vm.exec { save(SocialPostEntity(TimeUtil.newId("sp"), m.author, text = m.text, bg = if (m.author == TeaWho.HER) "#CDEBE4" else "#FBD3DE", state = TeaState.LIVE, source = if (m.author == TeaWho.HER) m.source else "me", at = TimeUtil.nowIso(), asId = m.asId)) }
                    LifaMessenger.banner("貼到牆上了", d.meta.name, "leaf"); onClose()
                })
                ListRow("複製", icon = "memo", onClick = { ShareOut.copy(ctx, m.text, d.meta.name); onClose() })
                ListRow("改字", icon = "edit", onClick = { edit = true })
            }
            if (m.audio.isNotBlank()) ListRow("收進聲音筆記", icon = "mic", onClick = {
                d.vm.exec { save(RecordEntity(TimeUtil.newId("rc"), Rec.VOICE, title = if (m.author == TeaWho.HER) "她的聲音" else "我的聲音", refId = m.audio, tag = m.author, num = m.seconds.toDouble(), at = TimeUtil.nowIso())) }; onClose()
            })
            ListRow(if (sure) "再按一次就拿掉" else "拿掉這句", icon = "x", iconTint = p.coral, onClick = { if (sure) { d.vm.bin("茶話的一句", "拿掉一句了") { delete(m) }; onClose() } else sure = true })
        }
    }
}

/** 聲音筆記：她聽起來像什麼、想留給她的話，都可以錄下來。 */
@Composable
fun TeaVoices(d: TeaData) {
    val p = LifaTheme.colors
    val cast = LocalCast.current
    val list = d.vm.rows("rec_voice") { it.recordDao().observeKind(Rec.VOICE) }
    var asHer by rememberSaveable { mutableStateOf(false) }
    var rename by remember { mutableStateOf<RecordEntity?>(null) }
    val recording by VoiceNotes.recording.collectAsStateWithLifecycle()
    val mic = rememberMic()
    Column(Modifier.fillMaxSize()) {
        TeaTop("聲音筆記", d, icon = "mic")
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.surface).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    SpeakerSwitch(asHer, { asHer = it }, size = 64.dp)
                    Text(if (asHer) "錄下${cast.her.name}說話的樣子" else "錄一段想說的話", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 10.dp))
                    Text(if (asHer) "速度、停頓、尾音，用你的嗓子試著學一次。錄音只留在這支手機。" else "給她的，或給以後的自己。錄音只留在這支手機。", style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(4.dp))
                    if (recording) RecordBar { got ->
                        if (got != null) d.vm.exec { save(RecordEntity(TimeUtil.newId("rc"), Rec.VOICE, title = if (asHer) "她的聲音" else "我的聲音", refId = got.first, tag = if (asHer) TeaWho.HER else TeaWho.ME, num = got.second.toDouble(), at = TimeUtil.nowIso())); if (asHer) teaCompany(2) }
                    } else NookButton("錄一段", { mic() }, Modifier.padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "mic", big = true)
                }
            }
            if (list.isEmpty()) item { TeaEmpty("mic", "還沒有聲音", "第一段可以只錄一句「早」。") }
            list.sortedByDescending { it.at }.forEach { r ->
                item(key = r.id) {
                    val f = cast.of(r.tag)
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.mix(f.color, 0.16f)).padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FaceDot(f, 34.dp); Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) { Text(r.title, style = MaterialTheme.typography.titleSmall, color = p.ink); Text(teaAgo(r.at), style = MaterialTheme.typography.labelSmall, color = p.ink3) }
                            TeaIcon("send", "傳到私訊", mono = true) { d.vm.exec { save(SocialMessageEntity(TimeUtil.newId("sm"), r.tag, audio = r.refId, seconds = r.num.toInt(), source = if (r.tag == TeaWho.HER) "proxy" else "me", at = TimeUtil.nowIso(), asId = if (r.tag == TeaWho.HER) "" else d.who.tea.id)) }; d.nav.go("chat") }
                            TeaIcon("edit", "改名字", mono = true) { rename = r }
                            TeaIcon("x", "拿掉", mono = true) { LifaMessenger.ask("要拿掉「${r.title}」嗎？", listOf("拿掉", "先留著"), d.meta.name) { i -> if (i == 0) d.vm.exec { delete(r) } } }
                        }
                        VoicePill(r.refId, r.num.toInt(), f.color)
                    }
                }
            }
        }
    }
    rename?.let { r -> TextEditSheet("這段叫什麼？", r.title, "收好", { rename = null }, lines = 1) { t -> d.vm.exec { save(r.copy(title = t.trim())) }; rename = null } }
}

/** 通話紀錄：小小一行，點了就回撥 */
@Composable
private fun CallLog(m: SocialMessageEntity, dark: Boolean, onCall: () -> Unit) {
    val p = LifaTheme.colors
    val st = m.postId.removePrefix("call:"); val out = m.author == TeaWho.ME
    val t = when (st) { "done" -> "通話 " + TimeUtil.mmss(m.seconds * 1000L); "miss" -> "你沒接到"; "cancel" -> "你掛掉了"; else -> "她沒接到" }
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.Center) {
        Row(Modifier.clip(RoundedCornerShape(50)).background(if (dark) Color(0x33FFFFFF) else p.surface).clickable(role = Role.Button, onClickLabel = "打給她", onClick = onCall).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("phone", null, Modifier.graphicsLayer { rotationZ = if (out) -45f else 135f }, size = 18.dp); Text("　$t・${TimeUtil.hm(m.at)}", style = MaterialTheme.typography.labelLarge, color = if (dark) Color(0xE6FFF8E4) else p.ink2)
        }
    }
}

/** 往旁邊一拉就引用那句 */
@Composable
private fun SwipeQuote(mine: Boolean, onQuote: () -> Unit, content: @Composable () -> Unit) {
    val x = remember { androidx.compose.animation.core.Animatable(0f) }
    val co = rememberCoroutineScope(); val c = LocalContext.current
    val go by androidx.compose.runtime.rememberUpdatedState(onQuote)
    Box(Modifier.fillMaxWidth().graphicsLayer { translationX = x.value }.pointerInput(mine) {
        val lim = 64.dp.toPx(); var hit = false
        detectHorizontalDragGestures(onDragStart = { hit = false }, onDragEnd = { if (hit) go(); co.launch { x.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.5f, stiffness = 500f)) } }, onDragCancel = { co.launch { x.animateTo(0f) } }) { ch, dx ->
            ch.consume(); val v = (x.value + dx * 0.6f).let { if (mine) it.coerceIn(-lim, 0f) else it.coerceIn(0f, lim) }
            if (!hit && kotlin.math.abs(v) > lim * 0.8f) { hit = true; Haptics.tick(c) }
            co.launch { x.snapTo(v) }
        }
    }) { content() }
}

/** 按住錄音的狀態：按著的時候不顯示那一整列錄音欄 */
internal object HoldMicState { var on by mutableStateOf(false) }

/** 按住講話，放開就送出；往左滑開是不要。點一下就是原本的錄音欄。 */
@Composable
private fun HoldMic(tap: () -> Unit, onDone: (Pair<String, Int>?) -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; var away by remember { mutableStateOf(false) }; val on = HoldMicState.on; val done by rememberUpdatedState(onDone)
    DisposableEffect(Unit) { onDispose { if (HoldMicState.on) { HoldMicState.on = false; VoiceNotes.cancel() } } }
    Box(Modifier.size(if (on) 64.dp else 46.dp).clip(CircleShape).background(if (!on) Color.Transparent else if (away) p.ink3 else p.coral).pointerInput(Unit) {
        awaitEachGesture {
            val a = awaitFirstDown(); val t0 = System.currentTimeMillis(); val up = withTimeoutOrNull(280) { waitForUpOrCancellation() }
            if (up != null) { tap(); return@awaitEachGesture }
            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) { tap(); return@awaitEachGesture }
            MusicBox.stop(); Haptics.stamp(ctx); if (!VoiceNotes.start()) return@awaitEachGesture; HoldMicState.on = true; away = false
            while (true) { val e = awaitPointerEvent(); val c = e.changes.first(); away = c.position.x - a.position.x < -90.dp.toPx(); c.consume(); if (!c.pressed) break }
            HoldMicState.on = false; val short = System.currentTimeMillis() - t0 < 900
            if (away || short) { VoiceNotes.cancel(); done(null) } else done(VoiceNotes.stop()); away = false
        }
    }.semantics { contentDescription = "按住錄音" }, contentAlignment = Alignment.Center) { LifaIcon("mic", null, size = if (on) 30.dp else 22.dp, tint = if (on) Color.White else p.ink2) }
}
