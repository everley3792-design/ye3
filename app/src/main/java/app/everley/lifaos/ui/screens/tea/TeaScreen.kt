// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/TeaScreen.kt
package app.everley.lifaos.ui.screens.tea

import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.data.repository.HerRec
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.SocialCommentEntity
import app.everley.lifaos.data.local.entity.SocialMessageEntity
import app.everley.lifaos.data.local.entity.SocialPostEntity
import app.everley.lifaos.data.local.entity.TeaState
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.data.repository.TEA_META
import app.everley.lifaos.data.repository.TeaMeta
import app.everley.lifaos.data.repository.teaApproveComment
import app.everley.lifaos.data.repository.teaCompany
import app.everley.lifaos.data.repository.teaImportDuo
import app.everley.lifaos.data.repository.teaMoreDrafts
import app.everley.lifaos.data.repository.teaRerollComment
import app.everley.lifaos.data.repository.teaSet
import app.everley.lifaos.data.repository.mateReply
import app.everley.lifaos.data.repository.teaTick
import app.everley.lifaos.data.repository.herSet
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.CountBadge
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.squish
import app.everley.lifaos.ui.components.wrongOnLong
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.safe.PinGate
import app.everley.lifaos.ui.screens.tulpa.RainneDay
import app.everley.lifaos.ui.components.StickerArt
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import androidx.lifecycle.viewModelScope

/** 茶話裡面的路：feed、explore、chat、me、her、post/…、drafts、compose/…、story/…、notif、saved、together、forms、voices、book、set、tag/…、place/… */
class TeaNav(start: List<String> = listOf("feed")) {
    val stack = mutableStateListOf<String>().apply { addAll(start) }
    val top: String get() = stack.last()
    var forward by mutableStateOf(true)
    /** 打開過幾次寫貼文 */
    var trips = 0
        private set
    fun go(r: String) { if (stack.last() != r) { forward = true; if (r.startsWith("compose")) trips++; stack.add(r) } }
    fun tab(r: String) { forward = true; stack.clear(); if (r != "feed") stack.add("feed"); stack.add(r) }
    fun back(): Boolean { if (stack.size <= 1) return false; forward = false; stack.removeAt(stack.lastIndex); return true }
}

/** 已經在茶話裡的時候，從通知或搜尋要跳去的那一頁。 */
object TeaJump { val want = kotlinx.coroutines.flow.MutableStateFlow("") }

private val NavSaver = listSaver<TeaNav, String>(save = { it.stack.toList() }, restore = { TeaNav(it) })

/** 畫面共用的一包資料。 */
class TeaData(
    val vm: LifaViewModel, val nav: TeaNav, val meta: TeaMeta, val posts: List<SocialPostEntity>, val comments: Map<String, List<SocialCommentEntity>>, val messages: List<SocialMessageEntity>,
    val act: PostActions, val openApp: (String) -> Unit, val exit: () -> Unit, val who: app.everley.lifaos.data.repository.Who,
) {
    val scope: kotlinx.coroutines.CoroutineScope get() = vm.viewModelScope
    /** 牆上看得到的全部，包括同學貼的 */
    val wall: List<SocialPostEntity> get() = posts.filter { it.state == TeaState.LIVE && it.kind != "story" }
    /** 只有你和她的；相簿、月冊、探索、數字都用這個 */
    val feed: List<SocialPostEntity> get() = wall.filter { !app.everley.lifaos.data.repository.ClassBook.isMate(it.author) }
    val drafts: List<SocialPostEntity> get() = posts.filter { it.state == TeaState.DRAFT }
    fun stories(who: String): List<SocialPostEntity> = posts.filter { it.kind == "story" && it.author == who && it.state == TeaState.LIVE && !TimeUtil.isPast(it.expireAt) }.sortedBy { it.at }
}

/** 茶話：只有你和霖蘅兩個人的社群。整個畫面都給它，所以有自己的頂列和底列。 */
@Composable
fun TeaApp(vm: LifaViewModel, sub: String, onExit: () -> Unit, openApp: (String) -> Unit) {
    PinGate(vm) { TeaInner(vm, sub, onExit, openApp) }
}

@Composable
private fun TeaInner(vm: LifaViewModel, sub: String, onExit: () -> Unit, openApp: (String) -> Unit) {
    val p = LifaTheme.colors
    val who by vm.who.collectAsStateWithLifecycle()
    val tulpas = vm.rows("tulpas") { it.tulpaDao().observeAll() }
    val posts = vm.rows("tea_posts") { it.socialPostDao().observeAll() }
    val comments = vm.rows("tea_comments") { it.socialCommentDao().observeAll() }
    val messages = vm.rows("tea_messages") { it.socialMessageDao().observeAll() }
    val metaRows = vm.rows("rec_meta") { it.recordDao().observeKind("meta") }
    val meta = remember(metaRows) { TeaMeta(metaRows.firstOrNull { it.id == TEA_META } ?: app.everley.lifaos.data.local.entity.RecordEntity(TEA_META, "meta")) }
    val nav = rememberSaveable(saver = NavSaver) { TeaNav() }
    fun jump(to: String) { if (to.isNotBlank()) { nav.tab("feed"); to.split('+').filter { it != "feed" }.forEach { nav.go(it) } } }
    // 帶進來的那一頁只跳一次；從別的 App 返回的時候，停在剛剛看的地方
    var came by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (!came) { came = true; jump(sub) } }
    val want by TeaJump.want.collectAsStateWithLifecycle()
    LaunchedEffect(want) { if (want.isNotBlank()) { jump(want); TeaJump.want.value = "" } }
    val ctxApp = androidx.compose.ui.platform.LocalContext.current.applicationContext
    LaunchedEffect(Unit) { vm.exec { teaImportDuo(); teaTick() }; app.everley.lifaos.worker.HerAlarm.run(ctxApp) }
    val fans = rememberHerMeta(vm)
    val her = tulpas.firstOrNull { RainneDay.isRainne(it.name) } ?: tulpas.firstOrNull()
    val cast = remember(who, her) {
        TeaCast(
            me = faceOf(who.tea),
            her = Face(TeaWho.HER, her?.name?.substringBefore(' ')?.ifBlank { "霖蘅" } ?: "霖蘅", her?.imageUri.orEmpty(), hexColor(her?.colorHex ?: "#4FB3A5"), "fan", "", her?.note.orEmpty()),
            morel = Face(TeaWho.MOREL, "摩爾國王", "", hexColor("#C98B6B"), "mushroom"), mine = { id -> faceOf(who.of(id)) },
        )
    }
    var editC by remember { mutableStateOf<SocialCommentEntity?>(null) }
    var menuFor by remember { mutableStateOf<SocialPostEntity?>(null) }
    val byPost = remember(comments) { comments.groupBy { it.postId } }
    val act = remember(nav) {
        PostActions(
            open = { nav.go("post/$it") }, profile = { if (it.startsWith("me:")) { val w = vm.who.value; val i = w.of(it.drop(3)); nav.go(if (i.id == w.tea.id) "me" else "me/${i.id}") } else if (it == TeaWho.HER) nav.go("her") else if (app.everley.lifaos.data.repository.ClassBook.isMate(it)) openApp("academy/life") else LifaMessenger.banner("國王正在上朝。大臣都在花盆裡。", "茶話", "teacup") },
            like = { vm.exec { save(it.copy(likedMe = !it.likedMe)) } },
            save = { vm.exec { save(it.copy(saved = if (it.saved.isBlank()) "全部" else "")) }; if (it.saved.isBlank()) LifaMessenger.banner("放進小籃子了", "茶話", "basket") },
            share = { post -> vm.exec { save(SocialMessageEntity(TimeUtil.newId("sm"), TeaWho.ME, postId = post.id, at = TimeUtil.nowIso(), asId = vm.who.value.tea.id)) }; nav.go("chat") },
            menu = { menuFor = it }, tag = { nav.go("tag/$it") }, place = { nav.go("place/$it") },
            approve = { c -> SoundFx.play(Cue.COMMENT); vm.exec { teaApproveComment(c.id) } }, reroll = { c -> SoundFx.play(Cue.TURN); vm.exec { teaRerollComment(c.id) } },
            edit = { editC = it }, drop = { c -> vm.bin("茶話的一句留言", "拿掉一句了") { delete(c) } },
            vote = { post, i -> SoundFx.play(Cue.PICK); vm.exec { save(if (post.author == TeaWho.HER || post.pollMine != i && post.pollMine < 0) post.copy(pollMine = i) else post.copy(pollHers = i)) } },
        )
    }
    val d = TeaData(vm, nav, meta, posts, byPost, messages, act, openApp, onExit, who)
    val keep = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    BackHandler { if (!nav.back()) onExit() }

    CompositionLocalProvider(LocalCast provides cast, LocalFans provides fans) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                val bare = nav.top.startsWith("story/") || nav.top.startsWith("compose") || nav.top == "chat" || nav.top.startsWith("talk/") || nav.top.startsWith("together") || nav.top.startsWith("corner/")
                val motion = LifaTheme.motion.enabled
                AnimatedContent(
                    nav.top, Modifier.weight(1f).fillMaxWidth(), label = "tea",
                    transitionSpec = {
                        val glide = spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = 0.9f, stiffness = 460f)
                        val up = targetState.startsWith("compose") || targetState.startsWith("story/") || initialState.startsWith("compose") || initialState.startsWith("story/")
                        if (!motion) EnterTransition.None.togetherWith(ExitTransition.None)
                        else if (up && nav.forward) (fadeIn(tween(140)) + slideInVertically(glide) { it / 5 }).togetherWith(fadeOut(tween(120)))
                        else if (up) fadeIn(tween(140)).togetherWith(fadeOut(tween(140)) + slideOutVertically(glide) { it / 4 })
                        else { val k = if (nav.forward) 1 else -1; (fadeIn(tween(130)) + slideInHorizontally(glide) { k * it / 7 }).togetherWith(fadeOut(tween(90)) + slideOutHorizontally(glide) { -k * it / 9 }) }
                    },
                ) { r ->
                    // 牆捲到哪、打到一半的回覆，翻去別頁再回來都還在；寫貼文的草稿另外存，每次打開都是新的一張
                    keep.SaveableStateProvider(if (r.startsWith("compose")) "$r#${nav.trips}" else r) { TeaRoute(r, d) }
                }
                if (!bare) TeaBar(d)
            }
        }
        editC?.let { c -> TextEditSheet("她會怎麼說？", c.text, "讓她說", onDismiss = { editC = null }) { t -> vm.exec { teaApproveComment(c.id, t) }; editC = null } }
        menuFor?.let { post -> PostMenu(post, d) { menuFor = null } }
    }
}

@Composable
private fun TeaRoute(r: String, d: TeaData) {
    val arg = r.substringAfter('/', "")
    when (r.substringBefore('/')) {
        "explore" -> TeaExplore(d)
        "tag" -> TeaGridPage(d, "#$arg", d.feed.filter { arg in it.tags })
        "place" -> TeaPlacePage(d, arg)
        "saved" -> TeaSaved(d)
        "chat" -> TeaChat(d)
        "rooms" -> TeaRooms(d)
        "room" -> RoomChat(d, arg)
        "ours" -> TeaOurs(d, arg)
        "memory" -> TeaOurs(d, "memory")
        "me" -> TeaProfile(d, TeaWho.ME, arg)
        "her" -> TeaProfile(d, TeaWho.HER)
        "post" -> TeaPostPage(d, arg)
        "drafts" -> TeaDrafts(d)
        "compose" -> TeaCompose(d, arg)
        "story" -> TeaStory(d, arg)
        "notif" -> TeaNotif(d)
        "together" -> TeaTogether(d)
        "corner" -> TeaCorner(d, arg)
        "forms" -> TeaForms(d)
        "voices" -> TeaVoices(d)
        "book" -> TeaOurs(d, "month")
        "set" -> TeaSettings(d)
        "import" -> TeaImport(d)
        "call", "ring" -> CallPick(d)
        "talk" -> TalkStage(d, arg)
        "pack" -> VoicePackPage(d)
        "album" -> TeaOurs(d, "album")
        "map" -> TeaMap(d)
        "date" -> DatePage(d, arg)
        "day" -> HerDayPage(d)
        "fans" -> FansPage(d, arg.ifBlank { TeaWho.HER })
        else -> TeaFeed(d)
    }
}

/** 底列：牆、探索、貼文、一起待著、我。 */
@Composable
private fun TeaBar(d: TeaData) {
    val p = LifaTheme.colors
    val cast = LocalCast.current
    val top = d.nav.top
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp).clip(RoundedCornerShape(34.dp)).background(p.surface).padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) {
        BarItem("home", "牆", top == "feed") { d.nav.tab("feed") }
        BarItem("search", "探索", top == "explore") { d.nav.tab("explore") }
        val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        Box(Modifier.size(56.dp).squish(src, 0.86f).clip(CircleShape).background(cast.her.color).clickable(src, null, role = Role.Button) { SoundFx.play(Cue.OPEN); d.nav.go("compose/post") }.semantics { contentDescription = "貼文" }, contentAlignment = Alignment.Center) { LifaIcon("plus", null, size = 30.dp, tint = androidx.compose.ui.graphics.Color.White) }
        BarItem("two", "一起", top == "together") { d.nav.go("together") }
        val on = top.startsWith("me") || top == "her"
        Box(Modifier.size(56.dp).clip(CircleShape).background(if (on) p.sel else androidx.compose.ui.graphics.Color.Transparent).clickable(role = Role.Button) { SoundFx.play(Cue.TAP); d.nav.tab("me") }.semantics { contentDescription = "我的頁面" }, contentAlignment = Alignment.Center) { FaceDot(cast.me, 38.dp) }
    }
}

@Composable
private fun BarItem(icon: String, label: String, on: Boolean, onClick: () -> Unit) {
    val p = LifaTheme.colors
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(
        Modifier.size(62.dp, 56.dp).squish(src, 0.84f).clip(RoundedCornerShape(26.dp)).background(if (on) p.sel else androidx.compose.ui.graphics.Color.Transparent).clickable(src, null, role = Role.Tab) { SoundFx.play(Cue.TAB); onClick() },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        LifaIcon(icon, null, size = 27.dp)
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = if (on) p.onStar else p.ink2)
    }
}

/** 內頁共用的頂列。 */
@Composable
fun TeaTop(title: String, d: TeaData, modifier: Modifier = Modifier, icon: String = "", trailing: @Composable () -> Unit = {}) {
    val p = LifaTheme.colors
    Row(modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundBack { if (!d.nav.back()) d.exit() }
        Spacer(Modifier.width(10.dp))
        if (icon.isNotEmpty()) { LifaIcon(icon, null, size = 26.dp); Spacer(Modifier.width(6.dp)) }
        Text(title, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f).wrongOnLong("茶話・$title"), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        trailing()
    }
}

@Composable
fun RoundBack(onClick: () -> Unit) {
    val p = LifaTheme.colors
    Box(Modifier.size(44.dp).clip(CircleShape).background(p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.BACK); onClick() }.semantics { contentDescription = "返回" }, contentAlignment = Alignment.Center) { LifaIcon("back", null, size = 22.dp, tint = p.ink) }
}

@Composable
private fun TopBadge(icon: String, label: String, n: Int, onClick: () -> Unit) {
    val p = LifaTheme.colors
    Box {
        Box(Modifier.size(44.dp).clip(CircleShape).background(p.surface).clickable(role = Role.Button) { SoundFx.play(Cue.TAP); onClick() }.semantics { contentDescription = label }, contentAlignment = Alignment.Center) { LifaIcon(icon, null, size = 25.dp) }
        if (n > 0) CountBadge(n, Modifier.align(Alignment.TopEnd))
    }
}

/** 還沒看過的動靜：NPC 留言、她的新貼文。 */
fun teaNews(d: TeaData): Int {
    val since = d.meta.seenAt
    return d.comments.values.flatten().count { it.author != TeaWho.ME && it.state == TeaState.LIVE && it.at > since && !isFuture(it.at) }
}

// ───────────────────────────── 動態牆 ─────────────────────────────

@Composable
private fun TeaFeed(d: TeaData) {
    val p = LifaTheme.colors
    val cast = LocalCast.current
    val feed = d.feed; val mail = herLetters(d.vm).filter { !it.read }
    val state = rememberLazyListState()
    val waiting = d.drafts.size + d.comments.values.flatten().count { it.state == TeaState.DRAFT }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundBack(d.exit)
            Row(Modifier.weight(1f).padding(start = 12.dp).wrongOnLong("茶話"), verticalAlignment = Alignment.CenterVertically) {
                LifaIcon("teacup", null, size = 32.dp)
                Text(" ${d.meta.name}", style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 2.sp), color = p.ink)
            }
            if (d.meta.mode == "review") { TopBadge("tray", "草稿匣", d.drafts.size) { d.nav.go("drafts") }; Spacer(Modifier.width(7.dp)) }
            TopBadge("bell", "動靜", teaNews(d)) { d.nav.go("notif") }
            Spacer(Modifier.width(7.dp))
            TopBadge("chat", "私訊", d.messages.count { !it.seen && !isFuture(it.at) }) { d.nav.go("rooms") }
        }
        LazyColumn(Modifier.fillMaxSize(), state, contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            item(key = "stories") { StoryRow(d) }
            item(key = "hernow") { HerNowRow(d) }
            if (d.meta.mode == "review" && (d.drafts.isNotEmpty() || waiting > 0 && feed.isEmpty())) item(key = "drafts") { DraftInvite(d) }
            if (mail.isNotEmpty()) item(key = "mail") {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.mix(cast.her.color, 0.22f)).clickable(role = Role.Button) { SoundFx.play(Cue.PAGE); d.nav.go("ours/mail") }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon("mail", null, size = 38.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text("${cast.her.name}寄了 ${mail.size} 封信", style = MaterialTheme.typography.titleMedium, color = p.ink); Text(mail.first().subject, style = MaterialTheme.typography.bodyMedium, color = p.ink2, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }; LifaIcon("chev", null, size = 16.dp, tint = p.ink3)
                }
            }
            memoryOf(d)?.let { m -> item(key = "memory") { MemoryCard(m, d) } }
            if (feed.isEmpty() && d.drafts.isEmpty()) item(key = "empty") {
                Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    LifaIcon("two", null, size = 84.dp)
                    Text("牆上還空空的", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 12.dp))
                    Text("貼第一則，一個字也可以。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(4.dp))
                    NookButton("貼文", { d.nav.go("compose/post") }, Modifier.padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "plus")
                }
            }
            // 她最新的幾則、你還沒回過的，下面直接放三句可以回的話
            val fresh = feed.asSequence().filter { it.author == TeaWho.HER && it.kind == "post" && d.comments[it.id].orEmpty().none { c -> c.author == TeaWho.ME } }.take(2).map { it.id }.toSet()
            items(d.wall.take(120), key = { it.id }) { post -> PostCard(post, d.comments[post.id].orEmpty(), d.act, Modifier.animateItem()) { if (post.id in fresh) MineReplies(post, d, Modifier.padding(top = 12.dp)) } }
            if (feed.isNotEmpty()) item(key = "end") {
                Column(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    LifaIcon("teacup", null, size = 46.dp)
                    Text("今天看完了", style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Text("${cast.her.name}在這裡放了一杯茶，給你收尾用。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                }
            }
        }
    }
}

@Composable
private fun StoryRow(d: TeaData) {
    val p = LifaTheme.colors
    val cast = LocalCast.current
    val mine = d.stories(TeaWho.ME)
    val hers = d.stories(TeaWho.HER)
    val hm = LocalFans.current ?: app.everley.lifaos.data.repository.HerMeta(app.everley.lifaos.data.local.entity.RecordEntity("x", "meta"))
    var noteOf by remember { mutableStateOf("") }
    if (noteOf == "me") MyNoteSheet(d, hm) { noteOf = "" }
    if (noteOf == "her") HerNoteSheet(d, hm) { noteOf = "" }
    val myFresh = hm.myNoteAt.isNotBlank() && (TimeUtil.parse(hm.myNoteAt)?.toEpochMilli() ?: 0L) > System.currentTimeMillis() - 86_400_000L
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp), verticalAlignment = Alignment.Bottom) {
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
            NoteBubble(if (myFresh) hm.myNote else "寫一句…", if (myFresh) hm.mySub else "", cast.me.color, Modifier.padding(bottom = 4.dp)) { noteOf = "me" }
            StoryDot("你的動態", {
                Box {
                    Wreath(76.dp, cast.me.color, mine.any { !it.seen }) { FaceDot(cast.me, 60.dp) }
                    if (mine.isEmpty()) Box(Modifier.align(Alignment.BottomEnd).size(26.dp).clip(CircleShape).background(p.surface).padding(2.dp).clip(CircleShape).background(p.mint), contentAlignment = Alignment.Center) { LifaIcon("plus", null, size = 15.dp, tint = androidx.compose.ui.graphics.Color.White) }
                }
            }) { d.nav.go(if (mine.isEmpty()) "compose/story" else "story/${TeaWho.ME}") } }
        }
        item { Column(horizontalAlignment = Alignment.CenterHorizontally) { NoteBubble(hm.note, hm.sub, cast.her.color, Modifier.padding(bottom = 4.dp)) { noteOf = "her" }; StoryDot(cast.her.name, { Wreath(76.dp, if (hers.any { !it.seen && app.everley.lifaos.data.repository.CLOSE in it.tags }) androidx.compose.ui.graphics.Color(0xFF5CB26A) else cast.her.color, hers.any { !it.seen }) { FaceDot(cast.her, 60.dp) } }) { if (hers.isNotEmpty()) d.nav.go("story/${TeaWho.HER}") else d.nav.go("her") } } }
        item { StoryDot("一起待著", { Box(Modifier.size(76.dp).clip(CircleShape).background(p.mix(p.star, 0.35f)), contentAlignment = Alignment.Center) { LifaIcon("two", null, size = 46.dp) } }) { d.nav.go("together") } }
        item { StoryDot("角落", { Box(Modifier.size(76.dp).clip(CircleShape).background(p.mix(p.leaf, 0.26f)), contentAlignment = Alignment.Center) { LifaIcon("desk", null, size = 44.dp) } }) { d.nav.go("corner") } }
        item { StoryDot("形象卡", { Box(Modifier.size(76.dp).clip(CircleShape).background(p.mix(p.indigo, 0.24f)), contentAlignment = Alignment.Center) { LifaIcon("feather", null, size = 44.dp) } }) { d.nav.go("forms") } }
        item { StoryDot("我們的書", { Box(Modifier.size(76.dp).clip(CircleShape).background(p.mix(p.sakura, 0.28f)), contentAlignment = Alignment.Center) { LifaIcon("book", null, size = 44.dp) } }) { d.nav.go("ours") } }
    }
}

@Composable
private fun StoryDot(label: String, dot: @Composable () -> Unit, onClick: () -> Unit) {
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(Modifier.squish(src, 0.9f).clickable(src, null, role = Role.Button) { SoundFx.play(Cue.STORY); onClick() }, horizontalAlignment = Alignment.CenterHorizontally) {
        dot()
        Text(label, style = MaterialTheme.typography.labelMedium, color = LifaTheme.colors.ink2, modifier = Modifier.padding(top = 4.dp))
    }
}

/** 她寫好了，等你看。 */
@Composable
private fun DraftInvite(d: TeaData) {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.mix(her.color, 0.2f)).clickable(role = Role.Button) { SoundFx.play(Cue.OPEN); d.nav.go("drafts") }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LifaIcon("tray", null, size = 52.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("${her.name}有 ${d.drafts.size} 則想貼", style = MaterialTheme.typography.titleMedium, color = p.ink)
            Text(if (d.feed.isEmpty()) "先看看哪幾則像她說的話，像的才貼出去。" else "看過、點頭，才會貼出去。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
        }
        LifaIcon("chev", null, size = 20.dp, tint = p.ink2)
    }
}

private fun memoryOf(d: TeaData): SocialPostEntity? {
    val t = TimeUtil.today()
    return d.feed.firstOrNull { x -> val y = TimeUtil.dateOf(x.at) ?: return@firstOrNull false; y != t && (y == t.minusMonths(1) || y == t.minusMonths(6) || y.monthValue == t.monthValue && y.dayOfMonth == t.dayOfMonth && y.year < t.year) }
}

@Composable
private fun MemoryCard(m: SocialPostEntity, d: TeaData) {
    val p = LifaTheme.colors
    val y = TimeUtil.dateOf(m.at) ?: return
    val gap = java.time.Period.between(y, TimeUtil.today())
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.note).clickable { d.nav.go("post/${m.id}") }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        PostThumb(m, 74.dp)
        Column(Modifier.padding(start = 14.dp).weight(1f)) {
            Text(if (gap.years > 0) "${gap.years} 年前的今天" else "${gap.months} 個月前的今天", style = MaterialTheme.typography.titleSmall, color = p.ink)
            Text(m.text, style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
    }
}

// ───────────────────────────── 單篇、動靜、草稿匣 ─────────────────────────────

@Composable
private fun TeaPostPage(d: TeaData, id: String) {
    val post = d.posts.firstOrNull { it.id == id }
    if (post == null) { TeaTop("這則不在了", d); return }
    val p = LifaTheme.colors
    val comments = d.comments[id].orEmpty()
    var asHer by rememberSaveable(id) { mutableStateOf(false) }
    var text by app.everley.lifaos.ui.components.rememberDraft("tea:cmt:$id")
    var stickers by remember { mutableStateOf(false) }
    val live = comments.filter { it.state == TeaState.LIVE && !isFuture(it.at) }
    fun send(t: String, sticker: String = "") {
        if (t.isBlank() && sticker.isBlank()) return
        SoundFx.play(Cue.COMMENT)
        val now = TimeUtil.nowIso()
        val who = if (asHer) TeaWho.HER else TeaWho.ME
        d.vm.exec {
            save(SocialCommentEntity(TimeUtil.newId("sc"), id, who, t.trim(), sticker, source = if (asHer) "proxy" else "me", at = now, asId = if (asHer) "" else d.who.tea.id))
            if (who == TeaWho.HER) teaCompany(1) else if (app.everley.lifaos.data.repository.ClassBook.isMate(post?.author.orEmpty())) mateReply(id)
        }
        text = ""; stickers = false
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        TeaTop("貼文", d)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item(key = "card") { PostCard(post, comments, d.act, full = true) }
            if (live.isNotEmpty()) item { Text("留言 ${live.size}", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 8.dp, start = 6.dp)) }
            items(live, key = { it.id }) { c -> CommentRow(c, d, onReply = { text = "@${it} " }) }
            item(key = "fans") { val lk = (LocalFans.current?.r?.d("fanLikes").orEmpty()).split(',').filter { it.isNotBlank() }; FanThread(post, lk.associateWith { true }, { k -> d.vm.exec { herSet("fanLikes" to (if (k in lk) lk - k else lk + k).takeLast(200).joinToString(",")) } }) { text = "@$it " } }
            if (post.author == TeaWho.HER && !asHer) item(key = "mine") { MineReplies(post, d, Modifier.padding(top = 4.dp)) }
            item { Spacer(Modifier.height(10.dp)) }
        }
        if (stickers) StickerTray(d) { send("", it) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            SpeakerSwitch(asHer, { asHer = it })
            Spacer(Modifier.width(8.dp))
            TeaField(text, { text = it }, if (asHer) "以${LocalCast.current.her.name}的身分留言" else "留一句話", Modifier.weight(1f), onSend = { send(text) })
            Spacer(Modifier.width(6.dp))
            TeaIcon("sticker", "貼圖") { stickers = !stickers }
            TeaIcon("send", "送出", mono = true) { send(text) }
        }
    }
}

@Composable
private fun CommentRow(c: SocialCommentEntity, d: TeaData, onReply: (String) -> Unit) {
    val p = LifaTheme.colors
    val f = LocalCast.current.of(c.author, c.asId)
    var ask by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.Top) {
        FaceDot(f, 36.dp); Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Column(Modifier.clip(RoundedCornerShape(topStart = 6.dp, topEnd = 22.dp, bottomEnd = 22.dp, bottomStart = 22.dp)).background(if (c.author == TeaWho.ME) p.surface else p.mix(f.color, 0.2f)).padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(f.name, style = MaterialTheme.typography.labelMedium, color = p.inkOf(f.color))
                if (c.sticker.isNotBlank()) StickerArt(c.sticker, 84.dp) else Text(c.text, style = MaterialTheme.typography.bodyLarge, color = p.ink)
            }
            Row(Modifier.padding(start = 8.dp, top = 3.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(teaAgo(c.at), style = MaterialTheme.typography.labelSmall, color = p.ink3)
                Text("回覆", style = MaterialTheme.typography.labelSmall, color = p.ink2, modifier = Modifier.clickable { onReply(f.name) })
                Text(if (c.liked) "已喜歡" else "喜歡", style = MaterialTheme.typography.labelSmall, color = if (c.liked) p.inkOf(p.leaf) else p.ink2, modifier = Modifier.clickable { SoundFx.play(Cue.LIKE); d.vm.exec { save(c.copy(liked = !c.liked)) } })
                Text(if (ask) "確定拿掉" else "拿掉", style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.clickable { if (ask) d.vm.bin("茶話的一句留言", "拿掉一句了") { delete(c) } else ask = true })
            }
        }
    }
}

@Composable
private fun TeaNotif(d: TeaData) {
    val p = LifaTheme.colors
    val cast = LocalCast.current
    val since = remember { d.meta.seenAt }
    LaunchedEffect(Unit) { d.vm.exec { teaSet("seenAt" to TimeUtil.nowIso()) } }
    // 留言、愛心、邀約、沒接到的電話、粉絲數，全部照時間排
    class Bit(val key: String, val at: String, val title: String, val body: String, val route: String, val icon: String = "", val face: Face? = null, val post: SocialPostEntity? = null)
    val her = cast.her; val recs = d.vm.recs(HerRec.DATE); val calls = d.vm.recs(HerRec.CALL); val fans = d.vm.recs(HerRec.FANS); val old = TimeUtil.today().minusDays(30).toString()
    val list = remember(d.comments, d.posts, recs, calls, fans) {
        val o = ArrayList<Bit>()
        d.comments.values.flatten().filter { it.author != TeaWho.ME && it.state == TeaState.LIVE }.forEach { c -> val f = cast.of(c.author, c.asId); o += Bit("c" + c.id, c.at, "${f.name}留言了", c.text.ifBlank { "（貼圖）" }, "post/${c.postId}", face = f, post = d.posts.firstOrNull { it.id == c.postId }) }
        d.posts.filter { it.author == TeaWho.ME && it.likedHer && it.state == TeaState.LIVE }.forEach { x -> o += Bit("l" + x.id, x.updatedAt.ifBlank { x.at }, "${her.name}喜歡你的貼文", x.text.take(40), "post/${x.id}", "leaf", post = x) }
        recs.filter { it.tag == "her" }.forEach { r -> o += Bit("d" + r.id, r.at.takeIf { r.state == "asked" } ?: r.updatedAt.ifBlank { r.at }, when (r.state) { "asked" -> "${her.name}約你"; "yes" -> "和${her.name}約好了"; "done" -> "和${her.name}一起待過了"; else -> "${her.name}的邀約" }, r.title, "chat", "leaf") }
        calls.filter { it.state == "miss" && it.tag == "in" }.forEach { r -> o += Bit("p" + r.id, r.at, "沒接到${her.name}的電話", "想回撥的時候再撥就好", "chat", "phone") }
        fans.filter { it.tag.isNotBlank() }.forEach { r -> r.tag.split(',').forEach { t -> val (w, n) = t.split(':').let { it[0] to it.getOrElse(1) { "" } }; o += Bit("f" + r.id + w, r.at, if (w == "me") "你有 $n 位粉絲了" else "${her.name}有 $n 位粉絲了", "謝謝大家來坐坐", "fans/" + if (w == "me") TeaWho.ME else TeaWho.HER, "heart") } }
        o.filter { !isFuture(it.at) && it.at > old }.sortedByDescending { it.at }.take(80)
    }
    Column(Modifier.fillMaxSize()) {
        TeaTop("動靜", d, icon = "bell")
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (list.isEmpty()) item { TeaEmpty("teacup", "現在很安靜", "留言、愛心、邀約和沒接到的電話都會出現在這裡。") }
            items(list, key = { it.key }) { c ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(if (c.at > since) p.mix(p.star, 0.22f) else p.surface).clickable { d.nav.go(c.route) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (c.face != null) FaceDot(c.face, 42.dp) else Box(Modifier.size(42.dp).clip(CircleShape).background(p.mix(her.color, 0.26f)), contentAlignment = Alignment.Center) { LifaIcon(c.icon, null, size = 24.dp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.title, style = MaterialTheme.typography.titleSmall, color = p.ink)
                        if (c.body.isNotBlank()) Text(c.body, style = MaterialTheme.typography.bodySmall, color = p.ink2, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(teaAgo(c.at), style = MaterialTheme.typography.labelSmall, color = p.ink3)
                    }
                    if (c.post != null) PostThumb(c.post, 52.dp)
                }
            }
        }
    }
}

@Composable
fun TeaEmpty(icon: String, title: String, sub: String, action: (@Composable () -> Unit)? = null) {
    val p = LifaTheme.colors
    Column(Modifier.fillMaxWidth().padding(vertical = 44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        LifaIcon(icon, null, size = 80.dp)
        Text(title, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(top = 12.dp))
        Text(sub, style = MaterialTheme.typography.bodyMedium, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 30.dp, vertical = 4.dp))
        action?.invoke()
    }
}

/** 需要有人在的時候：電話放最前面，不說教。 */
@Composable
fun CareCard(openApp: (String) -> Unit, modifier: Modifier = Modifier, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).drawBehind { drawRoundRect(p.leaf, cornerRadius = androidx.compose.ui.geometry.CornerRadius(26.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx())) }.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon("buoy", null, size = 34.dp); Spacer(Modifier.width(10.dp))
            Text("先不要一個人撐", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
            LifaIcon("x", "收起來", Modifier.clip(CircleShape).clickable(onClick = onClose).padding(8.dp), size = 18.dp, tint = p.ink3)
        }
        Text("1925 安心專線，24 小時有人接，免費。如果你現在有危險，打 119 或 110，或到有人的地方。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(vertical = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NookButton("撥 1925", { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:1925")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }, kind = ButtonKind.LEAF, icon = "phone")
            NookButton("我的平安卡", { openApp("safety") }, kind = ButtonKind.SOFT, icon = "shield")
        }
    }
}

/** 牆的最上面：她現在在做什麼。點一下看她的一天。 */
@Composable
private fun HerNowRow(d: TeaData) {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    val now = rememberHerNow(d.vm)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.mix(her.color, 0.16f)).clickable(role = Role.Button, onClickLabel = "看她的一天") { d.nav.go(now.date?.let { "date/${it.id}" } ?: "day") }.padding(start = 14.dp, end = 8.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(now.color(p))); Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(now.line, style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Text(now.word() + if (now.act.place.isNotBlank()) "・${now.act.place}" else "", style = MaterialTheme.typography.labelSmall, color = p.ink2)
        }
        TeaIcon("phone", "打給她") { d.nav.go("call") }
        TeaIcon("chat", "傳訊息") { d.nav.go("chat") }
    }
}
