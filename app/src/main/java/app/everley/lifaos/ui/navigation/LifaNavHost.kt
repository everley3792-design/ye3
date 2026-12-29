// File: app/src/main/java/app/everley/lifaos/ui/navigation/LifaNavHost.kt
package app.everley.lifaos.ui.navigation

import app.everley.lifaos.ui.screens.safe.sealedNow

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.ui.screens.home.FolderPick
import app.everley.lifaos.ui.components.QuickItem
import app.everley.lifaos.ui.pad.PadKey
import app.everley.lifaos.ui.pad.PadBus
import androidx.compose.animation.togetherWith
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import app.everley.lifaos.ui.components.DialogueHost
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.theme.LocalAppColor
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.RewardPopup
import app.everley.lifaos.ui.components.BannerHost
import app.everley.lifaos.ui.components.HubTabRow
import app.everley.lifaos.ui.components.StageOverlay
import app.everley.lifaos.ui.components.StageHold
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.FoldBars
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.art.SvgArt
import app.everley.lifaos.ui.components.ThumbHost
import app.everley.lifaos.ui.components.foldUp
import app.everley.lifaos.ui.components.ItemGetDialog
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.PaperBackground
import app.everley.lifaos.ui.components.ScreenHeader
import app.everley.lifaos.ui.components.TabItem
import app.everley.lifaos.ui.screens.home.HomeScreen
import app.everley.lifaos.ui.screens.settings.SettingsScreen
import app.everley.lifaos.ui.screens.common.rememberNow
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch

/**
 * 整個 App 的骨架（網頁版島嶼手機）：App 色的點點背景、頂欄、內容、底部按鍵指引（B 返回／Y 工具輪／首頁），
 * 工具輪、計時中的迷你膠囊、橫幅、Lifa 對話框與「獲得物品」彈窗。
 * pendingRoute：通知／捷徑要求打開的 App（處理完會呼叫 onRouteHandled）。
 */
@Composable
fun LifaNavHost(vm: LifaViewModel, pendingRoute: String?, onRouteHandled: () -> Unit, nav: NavHostController = rememberNavController()) {
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route.orEmpty()
    val currentHub = entry?.arguments?.getString(Routes.ARG_HUB)
    var currentApp by remember { mutableStateOf("") }
    var ring by remember { mutableStateOf(false) }
    var ringEdit by remember { mutableStateOf(false) }
    val fold = app.everley.lifaos.ui.components.rememberFoldBars()
    var seek by remember { mutableStateOf(false) }
    val inApp = route.isNotEmpty() && route != Routes.HOME
    val full = route.startsWith("tea")

    // 從哪一頁跳過來，返回就回到哪一頁，捲到哪也還在；同一格連點兩下不會疊兩層
    val lastGo = remember { longArrayOf(0L) }
    fun go(r: String) {
        val e = nav.currentBackStackEntry
        val here = when (e?.destination?.route) {
            Routes.HUB -> Routes.hub(e.arguments?.getString(Routes.ARG_HUB).orEmpty(), e.arguments?.getString(Routes.ARG_TAB).orEmpty())
            Routes.SETTINGS -> Routes.settings(e.arguments?.getString(Routes.ARG_SUB).orEmpty())
            else -> ""
        }
        val now = android.os.SystemClock.uptimeMillis()
        if (here == r && (r.startsWith("settings") || now - lastGo[0] < 700)) return
        lastGo[0] = now
        // 走得太遠（十幾頁）就把前面的收掉，記得太多反而會讓系統存不下
        @android.annotation.SuppressLint("RestrictedApi") val far = nav.currentBackStack.value.size > 14
        nav.navigate(r) { if (far) popUpTo(Routes.HOME); if (r.startsWith("tea")) launchSingleTop = true }
    }
    val goHome: () -> Unit = { nav.popBackStack(Routes.HOME, inclusive = false) }
    val openApp: (String) -> Unit = { id ->
        val r = Routes.resolve(id)
        when {
            r == Routes.HOME -> goHome()
            // 已經在茶話裡：直接翻到那一頁，不要再開一個茶話
            r.startsWith("tea") && nav.currentBackStackEntry?.destination?.route == Routes.TEA -> app.everley.lifaos.ui.screens.tea.TeaJump.want.value = id.substringAfter('/', "").ifBlank { "feed" }
            else -> go(r)
        }
    }

    LaunchedEffect(pendingRoute) {
        val r = pendingRoute ?: return@LaunchedEffect
        if (r == "say") app.everley.lifaos.ui.screens.home.SayBox.open() else openApp(r)
        onRouteHandled()
    }

    val target = when {
        route.startsWith("settings") -> hexColor("#A89B86")
        full -> hexColor("#4FB3A5")
        currentHub != null -> AppRegistry.get(currentApp)?.let { hexColor(it.colorHex) } ?: Hubs.get(currentHub)?.let { hexColor(it.colorHex) } ?: hexColor("#3CC7B5")
        else -> hexColor("#3CC7B5")
    }
    val appColor by androidx.compose.animation.animateColorAsState(target, androidx.compose.animation.core.tween(if (LifaTheme.motion.enabled) 500 else 0), label = "app")
    val p = LifaTheme.colors
    MotionFlag.on = LifaTheme.motion.enabled
    val rawHomeBadges by vm.badges.collectAsStateWithLifecycle();val privacyContext=LocalContext.current;val privacySealed=sealedNow(vm);val privacyLocked=LockBook.all(privacyContext);val homeBadges=rawHomeBadges.filterKeys{NavigationPolicy.previewAllowed(it,privacySealed,privacyLocked)&&!NavMemory.isHidden(privacyContext,it)}

    // 手把：Y 工具輪、X 避難、Start 首頁、Select 搜尋；L／R 換分頁由收納區自己處理
    LaunchedEffect(Unit) {
        app.everley.lifaos.ui.pad.PadBus.keys.collect { k ->
            // 有人在說話的時候，只有避難鍵有用
            if (LifaMessenger.talking.value && k != app.everley.lifaos.ui.pad.PadKey.ESCAPE) return@collect
            when (k) {
                app.everley.lifaos.ui.pad.PadKey.RING -> ring = !ring
                app.everley.lifaos.ui.pad.PadKey.ESCAPE -> { ring = false; openApp("escape") }
                app.everley.lifaos.ui.pad.PadKey.HOME -> { ring = false; goHome() }
                app.everley.lifaos.ui.pad.PadKey.SEARCH -> { ring = false; seek = true }
                else -> Unit
            }
        }
    }
    // 畫面上的返回鍵和手機的返回手勢走同一條路：先收掉開著的東西，再回上一頁
    val press = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val back: () -> Unit = { press?.onBackPressed() }
    val leave: () -> Unit = { if (!nav.popBackStack()) goHome() }
    val who by vm.who.collectAsStateWithLifecycle()
    LaunchedEffect(full, who) { app.everley.lifaos.audio.Voices.mine = (if (full) who.tea else who.app).voice }
    // 換一頁就把收起來的那幾排放回來
    fold.on = inApp && !full
    LaunchedEffect(route, currentHub, currentApp) { fold.open() }
    LaunchedEffect(route, currentHub, currentApp) {
        app.everley.lifaos.util.CrashNote.at(if (full) "茶話" else if (currentHub != null) AppRegistry.get(currentApp)?.name.orEmpty() else if (route.startsWith("settings")) "設定" else "首頁")
        app.everley.lifaos.audio.Soundscape.at(if (full) "tea" else currentHub ?: if (route.startsWith("settings")) "settings" else "home", if (currentHub != null) currentApp else "")
    }

    val starter = remember(vm) { { id: String -> vm.starter(id); Unit } }
    CompositionLocalProvider(LocalAppColor provides appColor, app.everley.lifaos.ui.components.LocalStarter provides starter) {
        val cfg = androidx.compose.ui.platform.LocalConfiguration.current
        val wide = cfg.screenWidthDp >= 640 && cfg.screenWidthDp > cfg.screenHeightDp
        Box(Modifier.fillMaxSize()) {
            app.everley.lifaos.ui.components.IdleClock()
            CompositionLocalProvider(LocalWide provides wide, app.everley.lifaos.ui.components.LocalGuide provides !full) {
                PaperBackground(Modifier.fillMaxSize(), motif = if (full) "tea" else currentHub ?: "growth") {
                    Row(Modifier.fillMaxSize().then(if (wide) Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)) else Modifier)) {
                        if (wide) Box(Modifier.fillMaxHeight().statusBarsPadding().navigationBarsPadding()) {
                            SideDock(vm, currentHub, inApp, homeBadges["vault"] ?: 0, homeBadges, onHub = { go(Routes.hub(it)) }, open = openApp, onBack = back, onRing = { ring = true }, onHome = goHome, onSay = { app.everley.lifaos.ui.screens.home.SayBox.open() })
                        }
                        Column(Modifier.weight(1f).fillMaxHeight().statusBarsPadding().navigationBarsPadding().nestedScroll(fold)) {
                            // 錢包和頭像只有首頁要看；進了 App 就只留標題那一排，位子讓給內容
                            if (!full && !wide && !inApp) LifaTopBar(vm, modifier = Modifier.foldUp(fold, "top"), onMe = { openApp("passport") }, onMeLong = { openApp("passport/avatar") }, onSound = { openApp("settings/sound") }, onEscape = { openApp("escape") }, slim = inApp)
                            NavHost(
                                nav, startDestination = Routes.HOME, modifier = Modifier.weight(1f),
                                enterTransition = { if (motionOn) fadeIn(tween(130)) + scaleIn(androidx.compose.animation.core.spring(dampingRatio = 0.86f, stiffness = 520f), initialScale = 0.94f) else EnterTransition.None },
                                exitTransition = { if (motionOn) fadeOut(tween(90)) else ExitTransition.None },
                                popEnterTransition = { if (motionOn) fadeIn(tween(130)) + scaleIn(androidx.compose.animation.core.spring(dampingRatio = 0.86f, stiffness = 520f), initialScale = 1.04f) else EnterTransition.None },
                                popExitTransition = { if (motionOn) fadeOut(tween(110)) + scaleOut(tween(140), targetScale = 0.92f) else ExitTransition.None },
                            ) {
                                composable(Routes.HOME) {
                                    HomeScreen(AppScope(vm, openApp, goHome), onOpenHub = { go(Routes.hub(it)) })
                                }
                                composable(
                                    Routes.SETTINGS,
                                    arguments = listOf(navArgument(Routes.ARG_SUB) { type = NavType.StringType; defaultValue = "" }),
                                ) { e ->
                                    SettingsScreen(vm, e.arguments?.getString(Routes.ARG_SUB).orEmpty(), openApp, onBack = back)
                                }
                                composable(
                                    Routes.TEA,
                                    arguments = listOf(navArgument(Routes.ARG_SUB) { type = NavType.StringType; defaultValue = "" }),
                                ) { entryArgs ->
                                    val ctx = LocalContext.current
                                    var rang by rememberSaveable { mutableStateOf(false) }
                                    LaunchedEffect(Unit) { NavMemory.noteOpen(ctx, "tea"); if (!rang) { rang = true; app.everley.lifaos.audio.SoundFx.app("tea") } }
                                    val sub = entryArgs.arguments?.getString(Routes.ARG_SUB).orEmpty()
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                        Box(Modifier.fillMaxHeight().widthIn(max = 640.dp)) { app.everley.lifaos.ui.screens.tea.TeaApp(vm, sub, onExit = leave, openApp = openApp) }
                                    }
                                }
                                composable(
                                    Routes.HUB,
                                    arguments = listOf(
                                        navArgument(Routes.ARG_HUB) { type = NavType.StringType },
                                        navArgument(Routes.ARG_TAB) { type = NavType.StringType; defaultValue = "" },
                                    ),
                                ) { e ->
                                    val hubId = e.arguments?.getString(Routes.ARG_HUB).orEmpty()
                                    val tab = e.arguments?.getString(Routes.ARG_TAB).orEmpty()
                                    HubScreen(vm, hubId, tab, openApp, fold, onHome = goHome, onBack = back, onSeek = { seek = true }, onShown = { currentApp = it })
                                }
                            }
                            app.everley.lifaos.ui.screens.settings.TryPill(vm)
                            if (!full) TodayPill(hidden = !inApp || currentApp == "today") { openApp("today") }
                            if (!full) TimerMiniPill(vm, hidden = currentHub != null && currentApp == "timers", onOpen = { openApp("timers") })
                            if (!full && !wide) GuideBar(
                                inApp = inApp,
                                onBack = back,
                                onRing = { ring = true },
                                onHome = goHome,
                                onEscape = { openApp("escape") }, onSay = { app.everley.lifaos.ui.screens.home.SayBox.open() }, homeBadge = homeBadges["vault"] ?: 0,
                            )
                        }
                    }
                }
            }
            BannerHost(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 56.dp))
            app.everley.lifaos.ui.components.UndoHost(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(bottom = if (wide) 14.dp else if (full) 86.dp else 74.dp), openApp)
            val ringAll = remember(p, openApp) {
                listOf(
                    RingItem("say", "記一下", "edit", p.mint, Color.White) { app.everley.lifaos.ui.screens.home.SayBox.open() },
                    RingItem("starter", "5 分鐘起步", "timer", p.star, Color(0xFF5A4300)) { vm.startStarter(); openApp("timers") },
                    RingItem("inbox", "先丟一件", "tray", Color(0xFFF7C873), Color(0xFF5A4300)) { openApp("inbox") },
                    RingItem("escape", "逃離現實", "umbrella", p.sakura, Color(0xFF0B4C52)) { openApp("escape") },
                    RingItem("affirm", "接收暗示", "bubble", p.orange, Color.White) { vm.pushAffirmationToSay() },
                ) + AppRegistry.apps.filter { it.id != "escape" && it.id != "inbox" }.map { a -> RingItem("app:${a.id}", a.name, a.icon, hexColor(a.colorHex), Color.White) { openApp(a.id) } }
            }
            val here = LocalContext.current
            if (ring) ToolRing(RingBook.pick(ringAll, NavMemory.ring(here)), onClose = { ring = false }, onEdit = { ringEdit = true })
            if (ringEdit) RingEditor(ringAll, RingBook.pick(ringAll, NavMemory.ring(here)), onSave = { NavMemory.setRing(here, it) }) { ringEdit = false }
            app.everley.lifaos.ui.screens.home.SayHost(vm, openApp); app.everley.lifaos.ui.screens.growth.LookHost(vm)
            app.everley.lifaos.ui.screens.today.FillHost(vm)
            if (seek) app.everley.lifaos.ui.screens.home.HomeSearch(AppScope(vm, openApp, goHome)) { seek = false }
            app.everley.lifaos.ui.screens.home.FolderPickHost(vm)
            NightDim()
            app.everley.lifaos.ui.components.LauncherHost()
            val co = androidx.compose.runtime.rememberCoroutineScope()
            app.everley.lifaos.ui.components.QuickMenuHost(
                remind = { t, m ->
                    vm.save(app.everley.lifaos.worker.Reminders.once(t, m))
                    val at = java.time.LocalDateTime.now().plusMinutes(m.toLong())
                    app.everley.lifaos.ui.screens.care.remindSaid(here, "提醒", (if (at.toLocalDate() == TimeUtil.today()) "" else "明天 ") + "%d:%02d 會提醒你".format(at.hour, at.minute))
                },
                toTea = { t, b ->
                    co.launch {
                        val pic = b?.let { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { app.everley.lifaos.ui.components.PicStore.saveBitmap(it) }.getOrNull() } }
                        app.everley.lifaos.ui.screens.tea.TeaShare.put(if (pic == null) t else "", listOfNotNull(pic))
                        openApp("tea/compose/share")
                    }
                },
            )
            app.everley.lifaos.ui.components.ViewerHost()
            app.everley.lifaos.ui.screens.tea.HerHost(vm, openApp)
            app.everley.lifaos.ui.components.WrongHost()
            DialogueHost()
            PopupHost(vm)
            OnboardingHost(vm)
        }
    }
}

private val motionOn: Boolean get() = MotionFlag.on

/** 晚上十點到清晨五點，整個畫面慢慢暗一點、暖一點；碰得到下面的東西 */
@Composable
private fun NightDim() {
    val ctx = LocalContext.current; if (!NavMemory.dim(ctx)) return
    val t = rememberNow(true, 60_000).let { java.time.LocalTime.now() }; val k = when (t.hour) { 22 -> 0.3f + 0.4f * t.minute / 60f; 23 -> 0.7f; in 0..4 -> 1f; else -> 0f }
    val a by androidx.compose.animation.core.animateFloatAsState(k, androidx.compose.animation.core.tween(1200), label = "dim"); if (a > 0f) androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { drawRect(androidx.compose.ui.graphics.lerp(Color.White, Color(0xFFFFE6CB), a), blendMode = androidx.compose.ui.graphics.BlendMode.Multiply) }
}

/** NavHost 的轉場 lambda 不是 Composable，透過這個旗標讀低刺激設定。 */
object MotionFlag { @Volatile var on: Boolean = true }

/** 收納區：App 色膠囊標題＋分頁列（深色是目前這頁），下面是被選中的 App。 */
@Composable
private fun HubScreen(vm: LifaViewModel, hubId: String, tabArg: String, openApp: (String) -> Unit, fold: FoldBars, onHome: () -> Unit, onBack: () -> Unit, onSeek: () -> Unit, onShown: (String) -> Unit) {
    val context = LocalContext.current
    val hub = Hubs.get(hubId)
    if (hub != null && tabArg.isBlank() && hubId != "outer") { HubHome(vm, hub, openApp, onBack, onSeek); return }
    val argId = tabArg.substringBefore('/')
    // 收起來的 App 從搜尋打開時，還是照樣顯示
    val apps = NavMemory.ordered(context, hubId).let { l -> if (argId.isNotBlank() && l.none { AppRegistry.lead(it.id)==AppRegistry.lead(argId) }) l + listOfNotNull(AppRegistry.get(argId)?.takeIf { it.hubId == hubId }) else l }
    // 這一區只剩全螢幕的 App（或全收起來了）：直接打開它，沒有就回首頁
    val first = apps.firstOrNull { !it.full }
    if (hub == null || first == null) { LaunchedEffect(hubId) { onHome(); apps.firstOrNull()?.let { openApp(it.id) } }; return }
    val argApp = tabArg.substringBefore('/')
    val argSub = if (tabArg.contains('/')) tabArg.substringAfter('/') else ""
    fun has(a: String) = AppRegistry.get(a)?.let { d -> !d.full && d.hubId == hubId && apps.any { AppRegistry.lead(it.id)==AppRegistry.lead(a) } && (!NavMemory.isHidden(context,a)||a==argApp) } == true
    var current by rememberSaveable(hubId, tabArg) {
        mutableStateOf(argApp.takeIf { a -> has(a) } ?: NavMemory.hubLast(context, hubId).takeIf { a -> has(a) } ?: first.id)
    }
    LaunchedEffect(current) { NavMemory.noteOpen(context, current); onShown(current) }
    // 從這一區的某個 App 跳去同一區的另一個：返回先回到剛剛那個。自己按分頁切換的不算
    val trail = rememberSaveable(saver = androidx.compose.runtime.saveable.listSaver<androidx.compose.runtime.snapshots.SnapshotStateList<String>, String>(save = { it.toList() }, restore = { l -> mutableStateListOf<String>().apply { addAll(l) } })) { mutableStateListOf<String>() }
    fun jump(id: String) { if (id != current) { if (trail.size > 11) trail.removeAt(0); trail.add(current); current = id } }
    androidx.activity.compose.BackHandler(trail.isNotEmpty()) { current = trail.removeAt(trail.lastIndex) }
    // 帶進來的子頁（例如「護照／換頭像」）只用一次，回來的時候不會又自己打開
    var fresh by rememberSaveable { mutableStateOf(true) }
    val keep = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    var rang by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (!rang) { rang = true; SoundFx.app(current) } }
    val app = AppRegistry.get(current)?.takeIf { it.hubId == hubId } ?: first; val lead = AppRegistry.lead(current); val mates = AppRegistry.mates(lead).filter{!NavMemory.isHidden(context,it.id)||it.id==current}
    val rawBadges by vm.badges.collectAsStateWithLifecycle();val sealed=sealedNow(vm);val locked=LockBook.all(context);val badges=rawBadges.filterKeys{NavigationPolicy.previewAllowed(it,sealed,locked)&&!NavMemory.isHidden(context,it)}
    // 手把的 L／R：換到左右邊的分頁
    val tabs = apps.filter { !it.full }
    LaunchedEffect(tabs.map{it.id}, mates.map{it.id}, hubId) {
        PadBus.keys.collect { k ->
            val d = if (LifaMessenger.talking.value) 0 else when (k) { PadKey.PREV -> -1; PadKey.NEXT -> 1; else -> 0 }
            val l = AppRegistry.mates(AppRegistry.lead(current)).filter{!NavMemory.isHidden(context,it.id)||it.id==current}.takeIf { it.size > 1 } ?: tabs; val i = l.indexOfFirst { it.id == current }
            if (d != 0 && i >= 0 && l.size > 1) { val j = (i + d + l.size) % l.size; SoundFx.step(j); trail.clear(); current = l[j].id }
        }
    }
    val p = LifaTheme.colors
    Column(Modifier.fillMaxSize()) {
        var help by remember { mutableStateOf(false) }; if (help) HelpSheet(app, { id -> if (has(id) && !id.contains('/')) jump(AppRegistry.get(id)!!.id) else openApp(id) }) { help = false }
        // 在標題上左右滑，就換到隔壁的分頁
        ScreenHeader(app.header, app.icon, onBack = onBack, modifier = Modifier.pointerInput(hubId) { var sum = 0f; detectHorizontalDragGestures(onDragStart = { sum = 0f }, onDragEnd = { if (kotlin.math.abs(sum) > 60.dp.toPx()) PadBus.send(if (sum < 0) PadKey.NEXT else PadKey.PREV) }) { c, d -> c.consume(); sum += d } }, trailing = { BulbButton(current) { help = true }; IconCircleButton("search", "找東西", onSeek); if (!LocalWide.current && current != "escape") Umbrella { openApp("escape") } })
        // 住在一起的 App（日曆、天氣、提醒）只排它們自己；要換到別的，按最前面那顆回資料夾
        if (mates.size > 1) androidx.compose.foundation.layout.Row(Modifier.foldUp(fold, "mates:$hubId").padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconCircleButton("grid", "回到「${hub.name}」", { SoundFx.play(Cue.BACK); openApp(hubId) }, size = 44.dp, background = p.surface); Spacer(Modifier.width(8.dp))
            val pick: (String) -> Unit = { id -> if (id != current) { trail.clear(); current = id } }
            // 四頁以上就改成可以往旁邊滑的，字才不會擠在一起
            if (mates.size > 3) HubTabRow(mates.map { TabItem(it.id, it.name, it.icon, badges[it.id] ?: 0) }, current, pick, Modifier.weight(1f))
            else SegTabs(mates.map { ChipOption(it.id, it.name, it.icon, badges[it.id] ?: 0) }, current, pick, Modifier.weight(1f), quiet = true)
        }
        else if (apps.size > 1) HubTabRow(
            modifier = Modifier.foldUp(fold, "tabs:$hubId"), tabs = apps.map { a -> AppRegistry.suites[AppRegistry.lead(a.id)]?.let { (n, ic) -> TabItem(a.id, n, ic, AppRegistry.mates(a.id).sumOf { badges[it.id] ?: 0 }) } ?: TabItem(a.id, a.name, a.icon, badges[a.id] ?: 0) }, selected = apps.firstOrNull{AppRegistry.lead(it.id)==lead}?.id?:current, onSelect = { id -> if (apps.any { it.id == id && it.full }) openApp(id) else { trail.clear(); current = id } },
            menu = { id ->
                listOf(
                    QuickItem("放進首頁的資料夾", "folder", p.star) { FolderPick.app = id },
                    QuickItem("往前排一格", "list", p.leaf) { NavMemory.moveUp(context, hubId, id) },
                    QuickItem("收起來", "eye", p.ice) {
                        if (tabs.size > 1) { NavMemory.setHidden(context, id, true); if (current == id) NavMemory.ordered(context,hubId).firstOrNull{!it.full}?.let{current=it.id} ?: openApp(hubId); LifaMessenger.banner("收起來了，搜尋還是找得到。要放回來，到首頁的「整理 App」", AppRegistry.get(id)?.name.orEmpty(), "leaf") }
                    },
                )
            },
        )
        val motion = LifaTheme.motion
        Box(Modifier.weight(1f)) {
        androidx.compose.animation.AnimatedContent(
            targetState = current, modifier = Modifier.fillMaxSize(), label = "app",
            transitionSpec = {
                // 往右邊的分頁切，內容就從右邊推進來；往左則相反
                fun spot(x: String) = apps.indexOfFirst { it.id == AppRegistry.lead(x) } * 10 + AppRegistry.mates(x).indexOfFirst { it.id == x }
                val dir = if (spot(targetState) >= spot(initialState)) 1 else -1
                val glide = androidx.compose.animation.core.spring(dampingRatio = 0.88f, stiffness = 480f, visibilityThreshold = androidx.compose.ui.unit.IntOffset(1, 1))
                if (motion.enabled) (fadeIn(tween(140)) + androidx.compose.animation.slideInHorizontally(glide) { dir * it / 5 }).togetherWith(fadeOut(tween(80)) + androidx.compose.animation.slideOutHorizontally(glide) { -dir * it / 6 })
                else EnterTransition.None.togetherWith(ExitTransition.None)
            },
        ) { cur ->
            val a = AppRegistry.get(cur) ?: app
            // 每個分頁各自記得打到一半的字和捲到哪裡
            keep.SaveableStateProvider(cur) {
                val sub = remember { if (cur == argApp && fresh) argSub else "" }
                LaunchedEffect(Unit) { if (cur == argApp) fresh = false }
                Box(Modifier.fillMaxSize()) {
                    Locked(vm, a.id) { a.content(AppScope(vm, open = { id -> if (has(id)) jump(AppRegistry.get(id)!!.id) else openApp(id) }, home = onHome, sub = sub)) }
                }
            }
        }
        ThumbHost(Modifier.align(Alignment.BottomEnd), small = fold.away || androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 480)
        }
    }
}

/** 從「今天」點出去做的那一趟：做完一按就回去接下一件 */
object TodayTrip { var left by mutableStateOf(-1); fun go(n: Int) { left = n } }
@Composable
private fun TodayPill(hidden: Boolean, onOpen: () -> Unit) {
    val n = TodayTrip.left; var away by remember { mutableStateOf(false) }
    LaunchedEffect(hidden, n) { if (n >= 0) { if (!hidden) away = true else if (away) { kotlinx.coroutines.delay(400); away = false; TodayTrip.left = -1 } } }
    if (n < 0 || hidden) return
    val p = LifaTheme.colors
    Row(Modifier.padding(start = 14.dp, top = 4.dp).clip(RoundedCornerShape(50)).background(p.mix(p.star, 0.55f)).clickable(role = Role.Button) { SoundFx.play(Cue.BACK); TodayTrip.left = -1; onOpen() }.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("sun", null, size = 18.dp); Spacer(Modifier.width(7.dp)); Text(if (n > 1) "做完了就回到今天，還有 ${n - 1} 件" else "做完了就回到今天", style = MaterialTheme.typography.labelLarge, color = p.ink) }
}

/** 計時中、但不在計時器畫面時，膠囊列上方顯示剩餘時間；點一下回到計時器。 */
@Composable
private fun TimerMiniPill(vm: LifaViewModel, hidden: Boolean, onOpen: () -> Unit) {
    val snap by vm.timer.collectAsStateWithLifecycle()
    if (!snap.active || hidden) return
    val now = rememberNow(snap.running)
    val p = LifaTheme.colors
    Row(
        Modifier.padding(start = 16.dp, top = 4.dp).clip(RoundedCornerShape(50)).background(p.surface).clickable(role = Role.Button, onClick = onOpen).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LifaIcon(if (snap.running) "timer" else "pause", null, size = 20.dp, tint = p.inkOf(p.ice))
        Spacer(Modifier.width(8.dp))
        Text("${snap.title()}　${TimeUtil.mmss(snap.leftMs(now))}", style = MaterialTheme.typography.labelLarge, color = p.ink)
    }
}

/** 寶箱、合成、扭蛋大獎、主線鏈完成……依序一個一個跳出來。 */
@Composable
private fun PopupHost(vm: LifaViewModel) {
    val queue = remember { mutableStateListOf<RewardPopup>() }
    LaunchedEffect(Unit) { vm.popups.collect { queue.add(it) } }
    // 第一次打開時先看完歡迎導覽，獎勵彈窗排隊等著，不要疊在一起
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val talking by LifaMessenger.talking.collectAsStateWithLifecycle()
    val held by StageHold.count.collectAsStateWithLifecycle()
    // 「復原」還在畫面上的時候先不要蓋住它
    val undo by app.everley.lifaos.ui.components.Undo.now.collectAsStateWithLifecycle()
    if (!prefs.onboarded || talking || held > 0 || undo != null) return
    val top = queue.firstOrNull() ?: return
    // 休養歸來：不是獎勵彈窗，是一杯真的在冒煙的茶
    if (top.title == "comeback") {
        StageOverlay({ if (queue.isNotEmpty()) queue.removeAt(0) }, tint = Color(0xFF6B4A55), hold = false) {
            SvgArt("""<svg viewBox="0 0 160 150"><ellipse cx="80" cy="132" rx="56" ry="8" fill="#000" opacity=".12"/><g class="steam"><path d="M62 40q-8 -12 0 -22M80 36q-8 -12 0 -22M98 40q-8 -12 0 -22" fill="none" stroke="#fff" stroke-width="5" stroke-linecap="round"/></g><path d="M126 66h8a16 16 0 0 1 0 32h-12" fill="none" stroke="#FF93B0" stroke-width="9" stroke-linecap="round"/><path d="M34 54h92v40a40 40 0 0 1-40 40h-12a40 40 0 0 1-40-40z" fill="#FF93B0"/><ellipse cx="80" cy="54" rx="46" ry="9" fill="#FFD9A8"/><circle cx="64" cy="92" r="5" fill="#fff" opacity=".5"/></svg>""", Modifier.size(220.dp, 206.dp))
            Text("歡迎回來", style = MaterialTheme.typography.displaySmall, color = Color.White)
            Text(top.subtitle, style = MaterialTheme.typography.bodyLarge, color = Color.White, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
            NookButton("喝一口茶", { if (queue.isNotEmpty()) queue.removeAt(0) }, Modifier.padding(top = 18.dp), kind = ButtonKind.LEAF, big = true, icon = "cup")
        }
        return
    }
    ItemGetDialog(
        title = top.title,
        onDismiss = { if (queue.isNotEmpty()) queue.removeAt(0) },
        subtitle = top.subtitle,
        icon = top.icon,
        color = hexColor(top.colorHex),
        gain = top.gain,
        who = top.who,
        cue = top.cue,
    )
}
