// File: app/src/main/java/app/everley/lifaos/ui/screens/manifest/DreamBoard.kt
package app.everley.lifaos.ui.screens.manifest

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.LifaJson
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.BarsTone
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.StickerArt
import app.everley.lifaos.ui.components.StickerPicker
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.rememberPhotoPick
import app.everley.lifaos.ui.components.rememberPhotoShot
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.screens.tea.TextEditSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

/** 貼在板子上的一樣東西。x、y 是中心點，用板子的寬高當 1；s 是大小，r 是轉幾度。 */
@Serializable
data class Piece(val id: String, val kind: String, val v: String, val x: Float = 0.5f, val y: Float = 0.5f, val s: Float = 1f, val r: Float = 0f)

object Boards {
    private val list = ListSerializer(Piece.serializer())
    val PAPERS = listOf("#FFF8E4", "#E6F3E3", "#E4EEF8", "#FBE6E6", "#EFE7F7", "#4A4470")
    /** 直接擺得上去的東西：家裡會有的、窗外會有的 */
    val THINGS = listOf("bed", "lamp", "flame", "book", "teacup", "coffee", "tree", "leaf", "flower", "lotus", "cat", "rabbit", "paw", "sun", "moon", "star", "rainbow", "cloud", "drop", "basket", "gift", "camera", "brush", "palette", "gem", "mushroom", "heart", "home")

    /** 以前放的照片沒有位置，第一次打開時先散著擺好 */
    fun of(r: RecordEntity): List<Piece> {
        r.d("board").takeIf { it.isNotBlank() }?.let { b -> runCatching { return LifaJson.decodeFromString(list, b) } }
        return r.images.mapIndexed { i, u -> Piece("p$i", "pic", u, 0.3f + 0.4f * (i % 2), 0.24f + 0.26f * (i / 2 % 3), 1.1f, listOf(-5f, 4f, -3f, 6f)[i % 4]) }
    }

    /** 照片也列在 images 裡，備份和清理才找得到 */
    fun put(r: RecordEntity, l: List<Piece>, paper: String): RecordEntity = r.with("board" to LifaJson.encodeToString(list, l), "paper" to paper).copy(images = l.filter { it.kind == "pic" }.map { it.v }.distinct(), at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso())
}

@Composable
private fun PieceArt(p: Piece, w: Dp) {
    when (p.kind) {
        "pic" -> Box(Modifier.size(w * 0.40f * p.s, w * 0.44f * p.s).shadow(3.dp, RoundedCornerShape(w * 0.02f)).clip(RoundedCornerShape(w * 0.02f)).background(Color(0xFFFFFDF6)).padding(w * 0.014f * p.s)) { Pic(p.v, Modifier.fillMaxSize().clip(RoundedCornerShape(w * 0.012f)), edge = 480) }
        "stk" -> StickerArt(p.v, w * 0.24f * p.s)
        "word" -> Box(Modifier.shadow(2.dp, RoundedCornerShape(4.dp)).background(Color(0xFFFFFDF2)).padding(horizontal = w * 0.035f * p.s, vertical = w * 0.02f * p.s)) { Text(p.v, style = MaterialTheme.typography.titleMedium.copy(fontSize = (w.value * 0.05f * p.s).sp, lineHeight = (w.value * 0.07f * p.s).sp), color = Color(0xFF4A3A2C), textAlign = TextAlign.Center) }
        else -> LifaIcon(p.v, null, size = w * 0.24f * p.s)
    }
}

/** 板子的紙：淡淡的點點，和頁面同一種質感。 */
@Composable
private fun Paper(hex: String) {
    val c = app.everley.lifaos.ui.theme.hexColor(hex)
    val dot = if (hex == Boards.PAPERS.last()) Color(0x33FFFFFF) else Color(0x16604020)
    Canvas(Modifier.fillMaxSize().background(c)) { val g = size.width / 14; var y = g / 2; while (y < size.height) { var x = g / 2; while (x < size.width) { drawCircle(dot, g * 0.07f, Offset(x, y)); x += g }; y += g } }
}

/** 只看的板子：列表、睡前、現實覆寫都用這一個。 */
@Composable
fun BoardView(r: RecordEntity, modifier: Modifier = Modifier) {
    val l = remember(r.data, r.images) { Boards.of(r) }
    BoxWithConstraints(modifier.clip(RoundedCornerShape(22.dp))) {
        val w = maxWidth; val h = maxHeight
        Paper(r.d("paper").ifBlank { Boards.PAPERS.first() })
        l.forEach { p -> key(p.id) { Box(Modifier.offset(w * (p.x - 0.5f), h * (p.y - 0.5f)).align(Alignment.Center).graphicsLayer { rotationZ = p.r }) { PieceArt(p, w) } } }
        if (l.isEmpty()) LifaIcon(r.tag.ifBlank { "home" }, null, Modifier.align(Alignment.Center), size = 52.dp)
    }
}

/** 自由拼貼：一根手指搬，兩根手指放大和轉。放開就存好了。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BoardEditor(vm: LifaViewModel, r0: RecordEntity, saved: Boolean, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val l = remember(r0.id) { mutableStateListOf<Piece>().apply { addAll(Boards.of(r0)) } }
    var paper by remember(r0.id) { mutableStateOf(r0.d("paper").ifBlank { Boards.PAPERS.first() }) }
    var name by remember(r0.id) { mutableStateOf(r0.title) }
    var body by remember(r0.id) { mutableStateOf(r0.body) }
    var sel by remember { mutableStateOf("") }
    var tray by remember { mutableStateOf("") }
    var dirty by remember { mutableIntStateOf(0) }
    val mine = vm.recs(Rec.STICKER).map { it.refId }
    fun keep() { if (dirty > 0) vm.save(Boards.put(r0, l.toList(), paper).copy(title = name.trim().ifBlank { "一個地方" }, body = body.trim())) }
    // 動了什麼，停手一下就存；關掉時再存一次
    LaunchedEffect(dirty) { if (dirty > 0) { delay(900); keep() } }
    val last by rememberUpdatedState { keep() }
    DisposableEffect(Unit) { onDispose { last() } }
    fun add(kind: String, v: String) { val i = l.size; val n = Piece(TimeUtil.newId("pc"), kind, v, 0.36f + 0.28f * (i % 2), 0.3f + 0.1f * (i % 4), 1f, listOf(-4f, 3f, -2f, 5f)[i % 4]); l += n; sel = n.id; dirty++; SoundFx.play(Cue.DROP); Haptics.tick(ctx); tray = "" }
    fun change(id: String, f: (Piece) -> Piece) { val i = l.indexOfFirst { it.id == id }; if (i >= 0) { l[i] = f(l[i]); dirty++ } }
    val pick = rememberPhotoPick { add("pic", it) }
    val shoot = rememberPhotoShot { add("pic", it) }
    Dialog({ SoundFx.play(Cue.DOOR); onClose() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarsTone(p.isDark)
        app.everley.lifaos.ui.components.HoldPopups()
        Column(Modifier.fillMaxSize().background(p.paper).statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconCircleButton("back", "收好", { SoundFx.play(Cue.DOOR); onClose() }, size = 48.dp)
                TeaField(name, { name = it; dirty++ }, "這是哪裡", Modifier.weight(1f))
                NookButton("寫", { tray = "body" }, kind = ButtonKind.SOFT, icon = "feather", small = true)
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                BoxWithConstraints(Modifier.aspectRatio(0.75f, matchHeightConstraintsFirst = false).clip(RoundedCornerShape(28.dp)).border(3.dp, p.line2, RoundedCornerShape(28.dp)).pointerInput(Unit) { detectTapGestures { sel = "" } }) {
                    val w = maxWidth; val h = maxHeight
                    Paper(paper)
                    if (l.isEmpty()) Text("下面選照片、貼紙、東西，或寫一句話\n放上來以後，用手指搬到喜歡的地方", style = MaterialTheme.typography.bodyLarge, color = Color(0x99604A34), textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center).padding(30.dp))
                    l.forEach { pc ->
                        key(pc.id) {
                            val on = sel == pc.id
                            val pop = remember { Animatable(0.7f) }
                            LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 500f)) }
                            Box(
                                Modifier.align(Alignment.Center).offset(w * (pc.x - 0.5f), h * (pc.y - 0.5f))
                                    .pointerInput(pc.id) { detectTapGestures(onPress = { if (sel != pc.id) { sel = pc.id; SoundFx.play(Cue.DRAG) } }) }
                                    .pointerInput(pc.id) {
                                        val bw = w.toPx(); val bh = h.toPx()
                                        detectTransformGestures { _, pan, zoom, rot -> if (sel != pc.id) sel = pc.id; change(pc.id) { it.copy(x = (it.x + pan.x / bw).coerceIn(0f, 1f), y = (it.y + pan.y / bh).coerceIn(0f, 1f), s = (it.s * zoom).coerceIn(0.35f, 3.2f), r = it.r + rot) } }
                                    }
                                    .graphicsLayer { rotationZ = pc.r; scaleX = pop.value; scaleY = pop.value }
                                    .then(if (on) Modifier.border(2.5.dp, p.sel2, RoundedCornerShape(10.dp)).padding(3.dp) else Modifier).semantics { contentDescription = if (pc.kind == "word") pc.v else "板子上的東西" },
                            ) { PieceArt(pc, w) }
                        }
                    }
                }
            }
            val cur = l.firstOrNull { it.id == sel }
            Spacer(Modifier.height(10.dp))
            if (cur != null) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp)).background(p.surface).padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconCircleButton("minus", "小一點", { SoundFx.play(Cue.TURN); change(cur.id) { it.copy(s = (it.s * 0.87f).coerceAtLeast(0.35f)) } }, size = 48.dp, background = p.cream2)
                IconCircleButton("plus", "大一點", { SoundFx.play(Cue.TURN); change(cur.id) { it.copy(s = (it.s * 1.15f).coerceAtMost(3.2f)) } }, size = 48.dp, background = p.cream2)
                IconCircleButton("refresh", "轉一點", { SoundFx.play(Cue.TURN); change(cur.id) { it.copy(r = it.r + 15f) } }, size = 48.dp, background = p.cream2)
                IconCircleButton("chev", "放到最上面", { val i = l.indexOfFirst { it.id == cur.id }; if (i >= 0) { l += l.removeAt(i); dirty++; SoundFx.play(Cue.STEP) } }, Modifier.graphicsLayer { rotationZ = -90f }, size = 48.dp, background = p.cream2)
                if (cur.kind == "word") IconCircleButton("edit", "改這句話", { tray = "edit" }, size = 48.dp, background = p.cream2)
                IconCircleButton("x", "拿掉", { l.removeAll { it.id == cur.id }; sel = ""; dirty++; SoundFx.play(Cue.DELETE) }, size = 48.dp, background = p.cream2)
            } else Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(Triple("相簿", "image", pick), Triple("拍一張", "camera", shoot), Triple("貼紙", "sticker", { tray = "stk" }), Triple("東西", "home", { tray = "thing" }), Triple("一句話", "quote", { tray = "word" })).forEach { (n, ic, go) -> NookButton(n, go, kind = ButtonKind.SOFT, icon = ic) }
                Boards.PAPERS.forEach { hex -> Box(Modifier.size(44.dp).clip(CircleShape).background(if (paper == hex) p.sel2 else p.line2).clickable(onClickLabel = "換這張紙") { paper = hex; dirty++; SoundFx.play(Cue.PAGE) }.padding(3.dp).clip(CircleShape).background(app.everley.lifaos.ui.theme.hexColor(hex))) }
            }
            if (cur == null && saved) Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.Center) { NookButton("收掉這個地方", { dirty = 0; vm.delete(r0); onClose() }, kind = ButtonKind.GHOST, small = true) }
            Spacer(Modifier.height(12.dp))
        }
        when (tray) {
            "stk" -> TeaSheet({ tray = "" }) { StickerPicker(mine, rows = 340.dp) { add("stk", it) } }
            "thing" -> TeaSheet({ tray = "" }) { FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { Boards.THINGS.forEach { t -> Box(Modifier.size(66.dp).clip(RoundedCornerShape(22.dp)).background(p.surface).clickable { add("icon", t) }, contentAlignment = Alignment.Center) { LifaIcon(t, "放上去", size = 42.dp) } } } }
            "word" -> TextEditSheet("放一句話", "", "貼上去", { tray = "" }, lines = 2) { add("word", it.trim()) }
            "edit" -> l.firstOrNull { it.id == sel }?.let { c -> TextEditSheet("改這句話", c.v, "好了", { tray = "" }, lines = 2) { t -> change(c.id) { it.copy(v = t.trim()) }; tray = "" } }
            "body" -> TeaSheet({ tray = "" }) {
                Column {
                    Text("摸得到的東西先寫", style = MaterialTheme.typography.titleLarge, color = p.ink)
                    TeaField(body, { body = it; dirty++ }, "我推開門，先看到……\n摸起來……\n聞起來……", Modifier.fillMaxWidth().padding(top = 12.dp), lines = 7)
                    NookButton("好了", { SoundFx.play(Cue.SAVE); tray = "" }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "check", big = true)
                }
            }
        }
    }
}

/** 走進去：整個螢幕慢慢靠近那塊板子，寫下的句子一句一句浮上來。點一下離開。 */
@Composable
fun WalkIn(r: RecordEntity, onClose: () -> Unit) {
    val moving = LifaTheme.motion.enabled
    val near = remember { Animatable(0f) }
    val lines = remember(r.id) { r.body.split('\n', '。').map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("你已經在${r.title}了") } }
    var at by remember { mutableIntStateOf(0) }
    Dialog({ SoundFx.play(Cue.DOOR); onClose() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarsTone(true)
        app.everley.lifaos.ui.components.HoldPopups()
        val view = LocalView.current
        DisposableEffect(Unit) { SoundFx.play(Cue.DOOR); view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
        LaunchedEffect(Unit) { if (moving) near.animateTo(1f, tween(48_000, easing = LinearEasing)) }
        LaunchedEffect(Unit) { while (true) { delay(7_000); at = (at + 1) % lines.size } }
        Box(Modifier.fillMaxSize().background(Color(0xFF2B2640)).clickable(null, null, onClickLabel = "離開") { SoundFx.play(Cue.DOOR); onClose() }, contentAlignment = Alignment.Center) {
            BoardView(r, Modifier.fillMaxWidth().aspectRatio(0.75f).graphicsLayer { val k = 1f + near.value * 0.35f; scaleX = k; scaleY = k })
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD2B2640)))).navigationBarsPadding().padding(start = 30.dp, end = 30.dp, top = 80.dp, bottom = 44.dp)) {
                androidx.compose.animation.Crossfade(at, animationSpec = tween(1200), label = "line") { i -> Text(lines[i], style = MaterialTheme.typography.headlineSmall, color = Color(0xFFFFF6DC), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
            }
        }
    }
}
