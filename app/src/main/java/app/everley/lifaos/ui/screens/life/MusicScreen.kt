// File: app/src/main/java/app/everley/lifaos/ui/screens/life/MusicScreen.kt
package app.everley.lifaos.ui.screens.life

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
import androidx.compose.material3.Text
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
import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import app.everley.lifaos.data.content.LifeBook
import app.everley.lifaos.net.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.roundToInt

const val SONG = "song"
fun RecordEntity.asSong() = Song(title, body, refId, tag)

/** 現在在放哪一首。小播放器浮在最上面，翻到哪一頁都還在；離開 App 會停（YouTube 的規定）。 */
object NowPlaying { val song = MutableStateFlow<Song?>(null); fun play(c: android.content.Context, s: Song) { if (s.yt.isNotEmpty() && Online.on(c, Wire.MUSIC)) { app.everley.lifaos.audio.MusicBox.stop(); song.value = s } else PlayAsk.now.value = s } }
/** 沒有影片編號的歌：問要去哪裡聽 */
object PlayAsk { val now = MutableStateFlow<Song?>(null) }

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PlayerHost() {
    val c = LocalContext.current; val p = LifaTheme.colors
    val s by NowPlaying.song.collectAsStateWithLifecycle()
    val ask by PlayAsk.now.collectAsStateWithLifecycle()
    ask?.let { x -> SongSheet(x) { PlayAsk.now.value = null } }
    val now = s ?: return
    var x by rememberSaveable { mutableFloatStateOf(0f) }; var y by rememberSaveable { mutableFloatStateOf(0f) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = 236.dp; val h = 176.dp; val d = LocalDensity.current
        val mx = with(d) { (maxWidth - w - 24.dp).toPx() }.coerceAtLeast(0f); val my = with(d) { (maxHeight - h - 190.dp).toPx() }.coerceAtLeast(0f)
        Column(Modifier.padding(start = 12.dp, top = 70.dp).offset { IntOffset(x.coerceIn(0f, mx).roundToInt(), y.coerceIn(0f, my).roundToInt()) }.width(w).shadow(14.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp)).background(p.surface)) {
            Row(Modifier.fillMaxWidth().pointerInput(mx, my) { detectDragGestures { ch, dd -> ch.consume(); x = (x + dd.x).coerceIn(0f, mx); y = (y + dd.y).coerceIn(0f, my) } }.padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(now.title, style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                IconCircleButton("x", "關掉", { NowPlaying.song.value = null }, size = 40.dp, background = Color.Transparent)
            }
            key(now.yt) {
                AndroidView({ ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true; settings.domStorageEnabled = true; settings.mediaPlaybackRequiresUserGesture = false; settings.allowFileAccess = false; settings.allowContentAccess = false
                        setBackgroundColor(0xFF000000.toInt()); webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() { override fun shouldOverrideUrlLoading(v: WebView?, r: android.webkit.WebResourceRequest?): Boolean { val u = r?.url?.toString().orEmpty(); if (r?.isForMainFrame == true && "/embed/" !in u) { Online.open(ctx, u); return true }; return false } }
                        loadUrl("https://www.youtube.com/embed/${now.yt}?autoplay=1&playsinline=1&rel=0", mapOf("Referer" to "https://app.everley.lifaos"))
                    }
                }, Modifier.fillMaxWidth().height(133.dp), onRelease = { it.stopLoading(); it.loadUrl("about:blank"); it.destroy() })
            }
        }
    }
}

/** 一首歌可以怎麼聽 */
@Composable
fun SongSheet(s: Song, onClose: () -> Unit) {
    val c = LocalContext.current; val p = LifaTheme.colors
    val on = Online.on(c, Wire.MUSIC)
    TeaSheet(onClose) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Disc(56, s.title); Text(s.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp)); if (s.artist.isNotBlank()) Text(s.artist, style = MaterialTheme.typography.titleSmall, color = p.ink2)
            if (!on) { Hint("放歌的連網關著。", Modifier.padding(top = 10.dp)); NookButton("打開", { Online.set(c, Wire.MUSIC, true) }, kind = ButtonKind.SOFT); return@Column }
            Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (s.yt.isNotEmpty()) NookButton("在這裡放", { NowPlaying.song.value = s; onClose() }, Modifier.fillMaxWidth(), kind = ButtonKind.STAR, icon = "play", big = true)
                NookButton(if (Songs.has(c, "com.spotify.music")) "用 Spotify 放" else "用 Spotify 開", { Songs.spotify(c, s); onClose() }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "sparkle")
                NookButton("去 YouTube 找", { Songs.youtube(c, s); onClose() }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "search")
            }
        }
    }
}

/** 會轉的唱片 */
@Composable
fun Disc(size: Int, seed: String, spin: Boolean = true) {
    val a = rememberLoop(0f, 360f, 5200, reverse = false, linear = true)
    val c = listOf("#F49AB5", "#7FD6C8", "#FFD04A", "#8C8AF0", "#F7A48B", "#8FD8E8")[Math.floorMod(seed.hashCode(), 6)].let { hexColor(it) }
    Canvas(Modifier.size(size.dp).graphicsLayer { if (spin) rotationZ = a.value }) {
        val r = this.size.minDimension / 2; drawCircle(Color(0xFF4A3F55), r); for (k in 1..3) drawCircle(Color(0xFF5E5269), r * (0.94f - k * 0.13f), style = Stroke(r * 0.03f)); drawCircle(c, r * 0.44f); drawCircle(Color(0xFFFFFDF4), r * 0.1f)
        drawArc(Color.White.copy(alpha = 0.25f), 200f, 34f, true, topLeft = Offset(center.x - r, center.y - r), size = Size(r * 2, r * 2)); drawCircle(c, r * 0.44f); drawCircle(Color(0xFFFFFDF4), r * 0.1f); drawCircle(Color.White.copy(alpha = 0.6f), r * 0.06f, Offset(center.x + r * 0.26f, center.y - r * 0.2f))
    }
}

/** 點唱機：收著的歌、她推薦的、貼連結或搜尋。 */
@Composable
fun MusicScreen(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors; val c = LocalContext.current; val co = rememberCoroutineScope()
    val mine = vm.recs(SONG).sortedWith(compareByDescending<RecordEntity> { it.fav }.thenByDescending { it.at })
    val playing by NowPlaying.song.collectAsStateWithLifecycle()
    var q by rememberSaveable { mutableStateOf("") }
    var found by remember { mutableStateOf<List<Song>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var mood by rememberSaveable { mutableStateOf("") }
    val key = Online.text(c, "ytkey")
    fun keep(s: Song) { if (mine.any { it.title == s.title && it.body == s.artist }) LifaMessenger.banner("這首已經在了", "點唱機", "sparkle") else vm.put(RecordEntity(TimeUtil.newId("sg"), SONG, s.title, s.artist, refId = s.yt, tag = s.link, at = TimeUtil.nowIso()), "收好了：${s.title}", "sparkle") }
    fun go() { val t = q.trim(); if (t.isBlank()) return; busy = true; co.launch {
        if (Songs.isSong(t)) { Songs.lookup(t)?.let { keep(it); NowPlaying.play(c, it) }; q = "" }
        else if (key.isNotBlank()) { found = Songs.search(t, key); if (found == null) LifaMessenger.banner("現在搜尋不到，可能沒網路，或今天的一百次用完了", "點唱機", "search") }
        else PlayAsk.now.value = Song(t)
        busy = false } }
    ScreenList {
        item(key = "now") {
            LifaCard(accent = p.sakura) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Disc(92, playing?.title ?: "lifa", spin = playing != null); Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) { Text(playing?.title ?: "現在很安靜", style = MaterialTheme.typography.titleLarge, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis); Hint(playing?.artist?.ifBlank { null } ?: "挑一首，翻到別頁也會繼續放") }
                }
            }
        }
        item(key = "find") {
            Row(verticalAlignment = Alignment.CenterVertically) { TeaField(q, { q = it; if (it.isBlank()) found = null }, if (key.isBlank()) "貼連結，或打歌名" else "搜尋，或貼連結", Modifier.weight(1f), onSend = { go() }); Spacer(Modifier.width(8.dp)); IconCircleButton(if (busy) "hourglass" else "search", "找", { go() }, size = 48.dp, background = p.star) }
            if (key.isBlank()) Hint("在 YouTube 或 Spotify 按「分享 → Lifa」也會收進來。", Modifier.padding(start = 6.dp, top = 4.dp))
        }
        found?.let { l -> if (l.isEmpty()) item { Hint("沒找到，換個字試試。") }; l.forEachIndexed { i, s -> item(key = "f$i") { SongRow(s, onPlay = { NowPlaying.play(c, s) }) { IconCircleButton("plus", "收起來", { keep(s) }, size = 42.dp, background = p.surface2) } } } }
        if (found == null) {
            item { SectionHeader("我的歌 ${mine.size}") }
            if (mine.isEmpty()) item { EmptyState("還沒有收歌。", icon = "sparkle") }
            mine.forEach { r -> item(key = r.id) { SongRow(r.asSong(), onPlay = { NowPlaying.play(c, r.asSong()) }) { Row { IconCircleButton("heart", if (r.fav) "不放最前面" else "放最前面", { vm.save(r.copy(fav = !r.fav)) }, size = 40.dp, background = if (r.fav) p.mix(p.sakura, 0.4f) else p.surface2); Spacer(Modifier.width(6.dp)); IconCircleButton("trash", "拿掉", { vm.delete(r) }, size = 40.dp, background = p.surface2) } } } }
            item { SectionHeader("霖蘅推薦") }
            item { ChoiceChipRow(listOf(ChipOption("", "都看"), ChipOption("morning", "早上", "sun"), ChipOption("walk", "走路", "umbrella"), ChipOption("rain", "下雨", "rain"), ChipOption("quiet", "安靜", "leaf"), ChipOption("love", "想你", "heart"), ChipOption("night", "晚上", "moon")), mood, { mood = it }) }
            LifeBook.pack.songs.filter { mood.isEmpty() || it.getOrNull(2) == mood }.forEach { s -> val x = Song(s[0], s.getOrElse(1) { "" }); item(key = "h_${s[0]}_${s.getOrNull(1)}") { SongRow(x, onPlay = { NowPlaying.play(c, x) }) { IconCircleButton("plus", "收起來", { keep(x) }, size = 42.dp, background = p.surface2) } } }
        }
    }
}

@Composable
private fun SongRow(s: Song, onPlay: () -> Unit, trailing: @Composable () -> Unit) {
    val p = LifaTheme.colors; val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Row(Modifier.fillMaxWidth().squish(src, 0.97f).clip(RoundedCornerShape(24.dp)).background(p.surface).clickable(src, null, role = Role.Button, onClickLabel = "放這首", onClick = onPlay).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Disc(44, s.title, spin = false); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(s.title, style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis); if (s.artist.isNotBlank()) Hint(s.artist) }; trailing()
    }
}
