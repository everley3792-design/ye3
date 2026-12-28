// File: app/src/main/java/app/everley/lifaos/ui/screens/academy/VideoPage.kt
package app.everley.lifaos.ui.screens.academy

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.*
import app.everley.lifaos.net.*
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.RewardPopup
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Lang
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.growth.SayButton
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.delay
import android.annotation.SuppressLint
import android.webkit.*
import androidx.compose.ui.viewinterop.AndroidView

/** 播放器的遙控：現在第幾秒、總長、跳到哪裡。Bilibili 不會回報時間，所以那邊只有播放。 */
internal class VidCtl {
    var web: WebView? = null
    var now by mutableIntStateOf(0); var len by mutableIntStateOf(0); var ix by mutableIntStateOf(-1); var title by mutableStateOf(""); var playing by mutableStateOf(false); var bad by mutableStateOf(false)
    private fun js(s: String) { web?.evaluateJavascript(s, null) }
    fun seek(s: Int) = js("if(pl&&pl.seekTo){pl.seekTo($s,true);pl.playVideo();}")
    fun pause() = js("if(pl&&pl.pauseVideo)pl.pauseVideo();"); fun play() = js("if(pl&&pl.playVideo)pl.playVideo();")
}
private const val BASE = "https://app.everley.lifaos"
private fun page(c: Videos.Clip, from: Int, ix: Int): String = """<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"><meta name="referrer" content="strict-origin-when-cross-origin"><style>html,body{margin:0;height:100%;background:#1c1a17}#p{width:100%;height:100%}</style></head><body><div id="p"></div><script>
var pl;function onYouTubeIframeAPIReady(){pl=new YT.Player('p',{width:'100%',height:'100%',${if (c.list) "" else "videoId:'${c.code}',"}playerVars:{playsinline:1,rel:0,cc_load_policy:1,cc_lang_pref:'en',origin:'$BASE',start:${if (c.list) 0 else from}${if (c.list) ",listType:'playlist',list:'${c.code}',index:${ix.coerceAtLeast(0)}" else ""}},events:{onReady:function(){${if (c.list && from > 0) "pl.seekTo($from,true);pl.pauseVideo();" else ""}},onStateChange:function(e){B.state(e.data)},onError:function(e){B.err(e.data)}}})}
setInterval(function(){try{if(pl&&pl.getCurrentTime)B.time(pl.getCurrentTime()|0,pl.getDuration()|0,(pl.getPlaylistIndex?pl.getPlaylistIndex():-1),(pl.getVideoData?pl.getVideoData().title||'':''))}catch(e){}},700)</script><script src="https://www.youtube.com/iframe_api" onerror="B.err(-1)"></script></body></html>"""

private class VidBridge(val c: VidCtl) {
    private val h = android.os.Handler(android.os.Looper.getMainLooper())
    @JavascriptInterface fun time(t: Int, l: Int, ix: Int, title: String) { h.post { c.now = t; c.len = l; c.ix = ix; if (title.isNotBlank()) c.title = title } }
    @JavascriptInterface fun state(s: Int) { h.post { c.playing = s == 1; if (s == 1) c.bad = false } }
    @JavascriptInterface fun err(e: Int) { h.post { if (e > 0) c.bad = true } }
}

/** 嵌入播放。畫面上不蓋任何東西，筆記都在下面。點標題或商標就到原本的 App。 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun Player(c: Videos.Clip, ctl: VidCtl, from: Int, ix: Int, modifier: Modifier) {
    val ctx = LocalContext.current; val act = remember(ctx) { var x: android.content.Context? = ctx; while (x is android.content.ContextWrapper && x !is android.app.Activity) x = x.baseContext; x as? android.app.Activity }
    key(c.id) {
        AndroidView({ k -> WebView(k).apply {
            setBackgroundColor(0xFF1C1A17.toInt()); settings.javaScriptEnabled = true; settings.domStorageEnabled = true; settings.mediaPlaybackRequiresUserGesture = true
            settings.allowFileAccess = false; settings.allowContentAccess = false
            webViewClient = object : WebViewClient() { override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean { if (!r.isForMainFrame) return false; val u = r.url.toString(); if (u.startsWith("https://") && r.hasGesture()) Online.open(k, u); return true } }
            webChromeClient = object : WebChromeClient() {
                var full: android.view.View? = null; var done: CustomViewCallback? = null
                override fun onShowCustomView(v: android.view.View, cb: CustomViewCallback) { val root = act?.window?.decorView as? android.view.ViewGroup ?: return cb.onCustomViewHidden(); full = v; done = cb; v.setBackgroundColor(0xFF000000.toInt()); root.addView(v, android.view.ViewGroup.LayoutParams(-1, -1)); act.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE }
                override fun onHideCustomView() { (act?.window?.decorView as? android.view.ViewGroup)?.removeView(full); full = null; done?.onCustomViewHidden(); done = null; act?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
            }
            ctl.web = this
            if (c.site == "bili") loadUrl("https://player.bilibili.com/player.html?bvid=${c.code}&autoplay=0&high_quality=1&danmaku=0")
            else { addJavascriptInterface(VidBridge(ctl), "B"); loadDataWithBaseURL(BASE, page(c, from, ix), "text/html", "utf-8", null) }
        } }, modifier, onRelease = { ctl.web = null; it.webChromeClient?.onHideCustomView(); it.loadUrl("about:blank"); it.destroy() })
    }
    // 切出去就暫停，不在背景播
    val life = androidx.lifecycle.compose.LocalLifecycleOwner.current; DisposableEffect(life) { val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) { ctl.pause(); ctl.web?.onPause() } else if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) ctl.web?.onResume() }; life.lifecycle.addObserver(o); onDispose { life.lifecycle.removeObserver(o) } }
}

/** 一課的影片：上面播、下面寫。中間停兩次問剛剛聽到什麼。 */
@Composable
internal fun VideoCard(vm: LifaViewModel, lesson: String, title: String, modifier: Modifier = Modifier, onDone: (() -> Unit)? = null) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val own = vm.recs(Vi.OWN); val dead = vm.recs(Vi.DEAD); val seen = vm.recs(Vi.SEEN); val clips = Vi.of(lesson, own, dead); var add by remember { mutableStateOf(false) }
    if (add) PasteClip(vm, lesson) { add = false }
    if (clips.isEmpty()) { NookButton(cz("貼一支影片進來", "Paste a video"), { add = true }, modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "play"); return }
    var at by rememberSaveable(lesson) { mutableStateOf(0) }; val c = clips[at.coerceIn(0, clips.lastIndex)]; var on by rememberSaveable(c.id) { mutableStateOf(false) }; val ctl = remember(c.id) { VidCtl() }; val was = seen.firstOrNull { it.id == "vs_${c.id}" }
    val from = rememberSaveable(c.id, on) { was?.num?.toInt() ?: 0 }; val ix = rememberSaveable(c.id, on) { was?.d("ix")?.toIntOrNull() ?: 0 }; val notes = vm.recs(Vi.NOTE).filter { it.refId == c.id }.sortedBy { it.num }
    var ask by rememberSaveable(c.id) { mutableStateOf(-1) }; var asked by rememberSaveable(c.id) { mutableStateOf(listOf<Int>()) }; var t by rememberDraft("vn:${c.id}")
    var say by remember { mutableStateOf("") }; notes.firstOrNull { it.id == say }?.let { LinePractice(vm, it) { say = "" } }
    fun keep() { if (ctl.now > 5) vm.exec { database.recordDao().upsert(RecordEntity("vs_${c.id}", Vi.SEEN, c.title, refId = lesson, state = if (ctl.len > 0 && ctl.now > ctl.len * 0.9) "done" else was?.state.orEmpty(), num = ctl.now.toDouble(), num2 = ctl.len.toDouble(), at = was?.at ?: TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso(), data = mapOf("ix" to "${ctl.ix}"))) } }
    fun note() { if (t.isNotBlank()) { vm.save(RecordEntity(TimeUtil.newId("vn"), Vi.NOTE, ctl.title.ifBlank { c.title }, t.trim(), refId = c.id, tag = lesson, num = ctl.now.toDouble(), at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso(), data = mapOf("ix" to "${ctl.ix}"))); t = "" }; ask = -1; ctl.play() }
    val stops = remember(ctl.len, from) { Vi.stops(ctl.len, from) }
    LaunchedEffect(ctl.now) { val s = stops.firstOrNull { it !in asked && ctl.now in it..it + 3 }; if (s != null && ctl.playing) { asked = asked + s; ask = s; ctl.pause(); SoundFx.play(Cue.POP) }; if (ctl.now % 15 == 0) keep() }
    LaunchedEffect(ctl.bad) { if (ctl.bad && Online.connected(ctx)) { vm.exec { database.recordDao().upsert(RecordEntity("vd_${c.id}", Vi.DEAD, c.title, at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso())) }; LifaMessenger.banner("這支影片打不開了，換成下一支", "影片課", "play"); ctl.bad = false } }
    DisposableEffect(c.id) { onDispose { keep() } }
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).padding(12.dp)) {
        if (on) Player(c, ctl, from, ix, Modifier.fillMaxWidth().aspectRatio(16 / 9f).clip(RoundedCornerShape(16.dp)))
        else Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.mix(p.orange, 0.22f)).clickable(role = Role.Button) { if (!c.inApp) Online.open(ctx, c.link) else if (Online.connected(ctx)) { SoundFx.play(Cue.OPEN); on = true } else LifaMessenger.banner("影片要連網路。先讀課文也可以", "影片課", "play") }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(CircleShape).background(p.orange), contentAlignment = Alignment.Center) { LifaIcon("play", null, size = 28.dp, tint = Color.White) }; Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text(if (c.list) cz("影片課・合集", "Video course · playlist") else cz("影片課", "Video lesson"), style = MaterialTheme.typography.labelMedium, color = p.ink2); Text(c.title, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis); Hint(c.by + "・" + c.zhSite + (if (c.repost) cz("・轉貼", " · repost") else "") + if ((was?.num ?: 0.0) > 5) cz("・看到 ", " · at ") + TimeUtil.mmss((was!!.num * 1000).toLong()) else "") }
        }
        if (on) {
            if (ask >= 0) { Text(cz("先停一下。剛剛講了什麼？", "Pause. What did they just say?"), style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 12.dp, start = 4.dp)) }
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { TeaField(t, { t = it }, if (ask >= 0) cz("一句話就好，不用倒回去看", "One line, no rewinding") else cz("邊看邊記", "Notes as you watch"), Modifier.weight(1f), lines = 1, background = p.surface2); Spacer(Modifier.width(8.dp)); IconCircleButton(if (ask >= 0 && t.isBlank()) "chev" else "check", if (t.isBlank()) "繼續播" else "記下來", { note() }, size = 48.dp, background = p.leaf, tint = Color.White) }
            if (c.site == "yt") Text((if (c.list && ctl.ix >= 0) cz("第 ${ctl.ix + 1} 支・", "No. ${ctl.ix + 1} · ") else "") + TimeUtil.mmss(ctl.now * 1000L) + if (ctl.len > 0) " / " + TimeUtil.mmss(ctl.len * 1000L) else "", style = MaterialTheme.typography.labelMedium, color = p.ink3, modifier = Modifier.padding(top = 6.dp, start = 6.dp))
        }
        notes.takeLast(if (on) 20 else 3).forEach { n -> Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(16.dp)).background(p.surface2).clickable(role = Role.Button) { if (on) ctl.seek(n.num.toInt()) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) { if (n.num > 0) TagChip(TimeUtil.mmss((n.num * 1000).toLong()), accent = p.orange); Text(n.body, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f).padding(horizontal = 8.dp)); if (hasLine(n)) IconCircleButton("mic", "練這句", { ctl.pause(); say = n.id }, size = 40.dp, background = Color.Transparent); IconCircleButton("x", "刪掉這則筆記", { vm.delete(n) }, size = 32.dp) } }
        Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onDone != null && on) NookButton(cz("看完了", "Watched it"), { keep(); onDone() }, kind = ButtonKind.LEAF, icon = "check", small = true)
            NookButton(when (c.site) { "yt" -> cz("用 YouTube 開", "Open YouTube"); "bili" -> cz("用 Bilibili 開", "Open Bilibili"); "netflix" -> cz("用 Netflix 開", "Open Netflix"); else -> cz("打開網頁", "Open page") }, { ctl.pause(); keep(); Online.open(ctx, c.link + if (c.site == "yt" && !c.list && ctl.now > 5) "&t=${ctl.now}s" else "") }, kind = ButtonKind.SOFT, icon = "play", small = true)
            if (clips.size > 1) NookButton(cz("換一支 ${at.coerceIn(0, clips.lastIndex) + 1}／${clips.size}", "Another ${at.coerceIn(0, clips.lastIndex) + 1}/${clips.size}"), { keep(); at = (at.coerceIn(0, clips.lastIndex) + 1) % clips.size }, kind = ButtonKind.GHOST, icon = "refresh", small = true)
            NookButton(cz("貼自己的", "Paste mine"), { add = true }, kind = ButtonKind.GHOST, icon = "plus", small = true); if (c.own.isNotBlank()) NookButton(cz("拿掉", "Remove"), { own.firstOrNull { it.id == c.own }?.let { vm.delete(it) } }, kind = ButtonKind.GHOST, icon = "x", small = true)
        }
        if (on && c.site == "yt") Hint(cz("內嵌播放可能有廣告；你有 Premium，用 YouTube 開就沒有。", "The embedded player may show ads. With Premium, open YouTube instead."), Modifier.padding(top = 6.dp, start = 4.dp))
        if (on && c.site == "bili") Hint(cz("Bilibili 不會告訴 Lifa 播到哪裡，所以不會自動停下來問。", "Bilibili doesn't report its position, so Lifa won't pause it."), Modifier.padding(top = 6.dp, start = 4.dp))
    }
}

/** 貼上連結：YouTube、Bilibili 在裡面播，Netflix 和網頁會打開原本的 App。 */
@Composable
internal fun PasteClip(vm: LifaViewModel, ref: String, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; var u by rememberSaveable { mutableStateOf("") }; var name by rememberSaveable { mutableStateOf("") }; var by by rememberSaveable { mutableStateOf("") }; val hit = Videos.parse(u)
    LaunchedEffect(hit) { if (hit?.first == "yt" && !hit.second.startsWith("PL") && name.isBlank()) Online.oembed("https://www.youtube.com/watch?v=${hit.second}")?.let { name = it.first; by = it.second } }
    TeaSheet(onClose) {
        Text(cz("貼一支影片", "Paste a video"), style = MaterialTheme.typography.headlineSmall, color = p.ink); Hint(cz("YouTube、Bilibili、Netflix 或任何網頁的連結。影片留在原本的地方，不會下載。", "A YouTube, Bilibili, Netflix or web link. Nothing is downloaded."), Modifier.padding(top = 4.dp, bottom = 10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) { TeaField(u, { u = it }, "https://", Modifier.weight(1f), background = p.surface2); Spacer(Modifier.width(8.dp)); NookButton(cz("貼上", "Paste"), { u = runCatching { (ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString() }.getOrNull().orEmpty().trim() }, kind = ButtonKind.SOFT, icon = "copy", small = true) }
        if (u.isNotBlank()) Hint(if (hit == null) cz("這一行看不出是連結。", "That doesn't look like a link.") else cz("認出來了：", "Found: ") + when (hit.first) { "yt" -> if (hit.second.startsWith("PL")) "YouTube 合集" else "YouTube"; "bili" -> "Bilibili"; "netflix" -> "Netflix"; else -> "網頁" }, Modifier.padding(top = 6.dp))
        TeaField(name, { name = it }, cz("名字", "Name"), Modifier.fillMaxWidth().padding(top = 10.dp), background = p.surface2)
        NookButton(cz("加進這一課", "Add"), { hit?.let { (s, c) -> vm.save(RecordEntity(TimeUtil.newId("vo"), Vi.OWN, name.trim().ifBlank { if (s == "yt") "YouTube 影片" else if (s == "bili") "Bilibili 影片" else "連結" }, refId = ref, at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso(), data = mapOf("site" to s, "code" to c, "by" to by)), "影片"); onClose() } }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.LEAF, icon = "check", big = true, enabled = hit != null)
    }
}

/** 影片課與放映室：全部的影片、自己加的課、看電影打遊戲也算一節。 */
@Composable
internal fun VideosPage(vm: LifaViewModel, onBack: () -> Unit) {
    val p = LifaTheme.colors; var tab by rememberSaveable { mutableStateOf("media") }; var open by rememberSaveable { mutableStateOf("") }; var make by remember { mutableStateOf<RecordEntity?>(null) }; val courses = vm.recs(Vi.COURSE); val own = vm.recs(Vi.OWN); val seen = vm.recs(Vi.SEEN); val media = vm.recs(Media.KIND)
    make?.let { OwnCourse(vm, it) { make = null } }
    courses.firstOrNull { it.id == open }?.let { c -> androidx.activity.compose.BackHandler { open = "" }; OwnCoursePage(vm, c, { make = c }) { open = "" }; return }
    if (open.startsWith("k-")) { val c = Academy.course(open.drop(2)); if (c != null) { androidx.activity.compose.BackHandler { open = "" }; ScreenList { item(key = "h") { BackHead(cz(c.zh, c.en), { open = "" }) }; item(key = "all") { VideoCard(vm, c.id, cz(c.zh, c.en)) }; c.lessons.filter { l -> Videos.all.any { it.key == l.id } }.forEach { l -> item(key = l.id) { Column { SectionHeader("${l.n}. " + cz(l.zh, l.en)); VideoCard(vm, l.id, l.zh) } } } }; return } }
    ScreenList {
        item(key = "h") { BackHead(cz("放映室", "Screening room"), onBack) }
        item(key = "tab") { SegTabs(listOf(ChipOption("media", cz("看片打遊戲", "Watch & play")), ChipOption("own", cz("自己加的課", "My courses")), ChipOption("all", cz("影片庫", "Library"))), tab, { tab = it }) }
        when (tab) {
            "media" -> { item(key = "mn") { Hint(cz("看之前先拿一個問題，看完交一件小東西，這樣就算一節課。英文影片開英文字幕。", "Take a question in, bring something small out. That makes it a class. English subtitles on."), Modifier.padding(horizontal = 6.dp)) }
                Media.types.forEach { t -> item(key = "m${t.id}") { MediaCard(vm, t, media.filter { it.tag == t.id }) } } }
            "own" -> { item(key = "new") { NookButton(cz("加一門自己的課", "Add a course"), { make = RecordEntity(TimeUtil.newId("oc"), Vi.COURSE, at = TimeUtil.nowIso()) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "plus") }
                if (courses.isEmpty()) item(key = "no") { EmptyState(cz("貼上 YouTube 或 Bilibili 的連結就是一門課。\n例如：水彩入門，三支影片，每週六早上。", "Paste a few links and it's a course."), icon = "play") }
                courses.forEach { c -> item(key = c.id) { val l = own.filter { it.refId == c.id }; ListRow(c.title, subtitle = cz("${l.count { x -> seen.any { it.id == "vs_${Vi.clip(x).id}" && it.state == "done" } }}／${l.size} 支", "${l.size} videos") + if (c.d("day").isNotBlank()) "・每週${"一二三四五六日"[c.d("day").toInt() - 1]} ${c.d("from")}" else "", icon = "play", onClick = { open = c.id }, menu = listOf(QuickItem("改", "edit") { make = c }, QuickItem("刪掉", "trash") { vm.delete(c) })) } } }
            else -> Academy.courses.filter { c -> Videos.all.any { it.key == c.id || it.key.startsWith(c.id + "-") } }.forEach { c -> item(key = "c${c.id}") { val l = Videos.all.filter { it.key == c.id || it.key.startsWith(c.id + "-") }; ListRow(cz(c.zh, c.en), subtitle = cz("${l.size} 支／合集・", "${l.size} · ") + l.map { it.by }.distinct().take(3).joinToString("、"), icon = c.icon, onClick = { open = "k-${c.id}" }) } }
        }
    }
}

@Composable
private fun MediaCard(vm: LifaViewModel, t: Media.Type, l: List<RecordEntity>) {
    val p = LifaTheme.colors; var add by remember { mutableStateOf(false) }; var name by rememberSaveable(t.id) { mutableStateOf("") }; var hand by remember { mutableStateOf<RecordEntity?>(null) }; val now = l.filter { it.state == "now" }.sortedByDescending { it.at }
    fun start(n: String) { vm.save(RecordEntity(TimeUtil.newId("am"), Media.KIND, n, tag = t.id, state = "now", at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso())); SoundFx.play(Cue.PAGE); name = ""; add = false }
    LifaCard {
        Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(t.icon, null, size = 32.dp); Spacer(Modifier.width(10.dp)); Text(cz(t.zh, t.en), style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f)); val n = l.count { it.state == "done" }; if (n > 0) TagChip(cz("交過 $n 次", "$n done"), icon = "check", accent = p.leaf) }
        Text(t.ask, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 8.dp)); Hint(cz("看完交：", "Hand in: ") + t.give, Modifier.padding(top = 2.dp))
        now.forEach { r -> Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(18.dp)).background(p.surface2).padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) { Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); NookButton(cz("交", "Hand in"), { hand = r }, kind = ButtonKind.LEAF, small = true); IconCircleButton("x", "先不看了", { vm.delete(r) }, size = 34.dp) } }
        Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { t.list.filter { n -> l.none { it.title == n } }.forEach { n -> Chip(n, false, { start(n) }) }; Chip(cz("別的", "Other"), add, { add = !add }, icon = "plus") }
        if (add) Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { TeaField(name, { name = it }, cz("名字", "Title"), Modifier.weight(1f), background = p.surface2); Spacer(Modifier.width(8.dp)); NookButton(cz("開始", "Start"), { if (name.isNotBlank()) start(name.trim()) }, kind = ButtonKind.LEAF, small = true, enabled = name.isNotBlank()) }
    }
    hand?.let { r -> HandIn(vm, r.title, t.ask + "\n" + t.give, (if (t.id == "game") "game" else if (t.id == "book") "lit" else "film") + "-m", t.staff, onSaved = { vm.save(r.copy(state = "done", updatedAt = TimeUtil.nowIso())) }) { hand = null } }
}

@Composable
private fun OwnCourse(vm: LifaViewModel, r: RecordEntity, onClose: () -> Unit) {
    val p = LifaTheme.colors; var n by rememberSaveable { mutableStateOf(r.title) }; var b by rememberSaveable { mutableStateOf(r.body) }; var day by rememberSaveable { mutableStateOf(r.d("day")) }; var from by rememberSaveable { mutableStateOf(r.d("from").ifBlank { "10:00" }) }
    TeaSheet(onClose) { Column(Modifier.verticalScroll(rememberScrollState())) {
        Text(cz("自己的課", "My course"), style = MaterialTheme.typography.headlineSmall, color = p.ink); TeaField(n, { n = it.take(24) }, cz("例如：水彩入門", "e.g. Watercolour basics"), Modifier.fillMaxWidth().padding(top = 10.dp), background = p.surface2); TeaField(b, { b = it }, cz("上完想會什麼", "What you want to be able to do"), Modifier.fillMaxWidth().padding(top = 8.dp), lines = 2, background = p.surface2)
        Hint(cz("每週哪一天（可以不選）", "Which day (optional)"), Modifier.padding(top = 12.dp, bottom = 6.dp)); Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { "一二三四五六日".forEachIndexed { i, c -> Chip("$c", day == "${i + 1}", { day = if (day == "${i + 1}") "" else "${i + 1}" }) } }
        if (day.isNotBlank()) { Hint(cz("幾點", "Time"), Modifier.padding(top = 12.dp, bottom = 6.dp)); Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("08:00", "10:00", "11:00", "14:00", "15:00", "16:00", "18:00", "19:00").forEach { h -> Chip(h, from == h, { from = h }) } } }
        NookButton(cz("收好", "Save"), { vm.save(r.copy(title = n.trim(), body = b.trim(), updatedAt = TimeUtil.nowIso()).with("day" to day, "from" to from), "課程"); onClose() }, Modifier.fillMaxWidth().padding(top = 16.dp), kind = ButtonKind.LEAF, icon = "check", big = true, enabled = n.isNotBlank())
    } }
}

@Composable
private fun OwnCoursePage(vm: LifaViewModel, c: RecordEntity, onEdit: () -> Unit, onBack: () -> Unit) {
    val p = LifaTheme.colors; val l = vm.recs(Vi.OWN).filter { it.refId == c.id }.sortedBy { it.at }; var hand by remember { mutableStateOf(false) }; val works = vm.recs(Ac.WORK).filter { it.refId == c.id }
    ScreenList {
        item(key = "h") { BackHead(c.title, onBack) { IconCircleButton("edit", "改這門課", onEdit, size = 44.dp) } }
        if (c.body.isNotBlank()) item(key = "b") { LifaCard(accent = p.star) { Hint(cz("上完想會的", "Goal")); Text(c.body, style = MaterialTheme.typography.titleMedium, color = p.ink) } }
        item(key = "v") { VideoCard(vm, c.id, c.title) }
        if (l.isNotEmpty()) item(key = "w") { LifaCard { Text(cz("用三句話說這門課教了什麼", "Three sentences: what did it teach you?"), style = MaterialTheme.typography.titleMedium, color = p.ink); NookButton(cz("寫下來交", "Hand it in"), { hand = true }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "feather"); if (works.isNotEmpty()) TagChip(cz("交過 ${works.size} 份", "${works.size} handed in"), icon = "check", accent = p.leaf, modifier = Modifier.padding(top = 8.dp)) } }
    }
    if (hand) HandIn(vm, c.title, "用三句話說這門課教了什麼，再寫一個想試試看的地方。", c.id, "all") { hand = false }
}
