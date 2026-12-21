// File: app/src/main/java/app/everley/lifaos/ui/navigation/LifaNavHost.kt
package app.everley.lifaos.ui.navigation

import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.everley.lifaos.data.preferences.EnergyMode
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.RewardPopup
import app.everley.lifaos.ui.components.BannerHost
import app.everley.lifaos.ui.components.CapsuleTabBar
import app.everley.lifaos.ui.components.HubTabRow
import app.everley.lifaos.ui.components.ItemGetDialog
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.PaperBackground
import app.everley.lifaos.ui.components.QuickAction
import app.everley.lifaos.ui.components.QuickFab
import app.everley.lifaos.ui.components.ScreenHeader
import app.everley.lifaos.ui.components.TabItem
import app.everley.lifaos.ui.screens.home.HomeScreen
import app.everley.lifaos.ui.screens.settings.SettingsScreen
import app.everley.lifaos.ui.screens.common.rememberNow
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/**
 * 整個 App 的骨架：點點紙背景、首頁＋8 個收納區、底部膠囊列、閃電快捷鈕、
 * 計時中的迷你膠囊、橫幅與「獲得物品」彈窗。
 * pendingRoute：通知／捷徑要求打開的 App（處理完會呼叫 onRouteHandled）。
 */
@Composable
fun LifaNavHost(vm: LifaViewModel, pendingRoute: String?, onRouteHandled: () -> Unit, nav: NavHostController = rememberNavController()) {
    val context = LocalContext.current
    val entry by nav.currentBackStackEntryAsState()
    val currentHub = entry?.arguments?.getString(Routes.ARG_HUB)
    val passInfo by vm.passInfo.collectAsStateWithLifecycle()
    var currentApp by remember { mutableStateOf("") }

    fun go(route: String) {
        nav.navigate(route) {
            popUpTo(Routes.HOME) { saveState = false }
            launchSingleTop = true
        }
    }
    val openApp: (String) -> Unit = { id ->
        val r = Routes.resolve(id)
        if (r == Routes.HOME) nav.popBackStack(Routes.HOME, inclusive = false) else go(r)
    }

    LaunchedEffect(pendingRoute) {
        val r = pendingRoute ?: return@LaunchedEffect
        openApp(r)
        onRouteHandled()
    }

    Box(Modifier.fillMaxSize()) {
        PaperBackground(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.weight(1f)) {
                    composable(Routes.HOME) {
                        HomeScreen(AppScope(vm, openApp, { nav.popBackStack(Routes.HOME, false) }), onOpenHub = { go(Routes.hub(it)) })
                    }
                    composable(
                        Routes.SETTINGS,
                        arguments = listOf(navArgument(Routes.ARG_SUB) { type = NavType.StringType; defaultValue = "" }),
                    ) { back ->
                        SettingsScreen(vm, back.arguments?.getString(Routes.ARG_SUB).orEmpty(), onBack = { nav.popBackStack(Routes.HOME, false) })
                    }
                    composable(
                        Routes.HUB,
                        arguments = listOf(
                            navArgument(Routes.ARG_HUB) { type = NavType.StringType },
                            navArgument(Routes.ARG_TAB) { type = NavType.StringType; defaultValue = "" },
                        ),
                    ) { back ->
                        val hubId = back.arguments?.getString(Routes.ARG_HUB).orEmpty()
                        val tab = back.arguments?.getString(Routes.ARG_TAB).orEmpty()
                        HubScreen(vm, hubId, tab, openApp, onHome = { nav.popBackStack(Routes.HOME, false) }, onShown = { currentApp = it })
                    }
                }
            }
        }

        val tabs = buildList {
            add(TabItem(Routes.HOME, "島嶼", "home"))
            Hubs.bottom.mapNotNull { Hubs.get(it) }.filter { h -> AppRegistry.hubApps(h.id).isNotEmpty() }.forEach { h ->
                add(TabItem(h.id, h.name, h.icon, badge = if (h.id == "growth") passInfo.claimable else 0))
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            TimerMiniPill(vm, hidden = currentHub != null && currentApp == "timers", onOpen = { openApp("timers") })
            CapsuleTabBar(tabs, current = currentHub ?: Routes.HOME, onSelect = { r -> if (r == Routes.HOME) nav.popBackStack(Routes.HOME, false) else go(Routes.hub(r)) })
        }
        val p = LifaTheme.colors
        QuickFab(
            listOf(
                QuickAction("5 分鐘起步鐘", "timer", p.ice) { vm.startStarter(); openApp("timers") },
                QuickAction("切到低電量模式", "battery", p.sprout) { vm.setEnergy(EnergyMode.LOW); openApp("guild") },
                QuickAction("轉一下命運轉盤", "wheel", p.star) { openApp("fortune") },
                QuickAction("看看道具袋", "gift", p.sakura) { openApp("bag") },
            ),
            Modifier.align(Alignment.BottomEnd),
        )
        BannerHost(Modifier.align(Alignment.TopCenter))
        PopupHost(vm)
        OnboardingHost(vm)
    }
}

/** 收納區：頂部標題＋分頁列，下面是被選中的 App。 */
@Composable
private fun HubScreen(vm: LifaViewModel, hubId: String, tabArg: String, openApp: (String) -> Unit, onHome: () -> Unit, onShown: (String) -> Unit) {
    val context = LocalContext.current
    val hub = Hubs.get(hubId)
    val apps = AppRegistry.hubApps(hubId)
    if (hub == null || apps.isEmpty()) { LaunchedEffect(hubId) { onHome() }; return }
    val argApp = tabArg.substringBefore('/')
    val argSub = if (tabArg.contains('/')) tabArg.substringAfter('/') else ""
    var current by rememberSaveable(hubId, tabArg) {
        mutableStateOf(argApp.takeIf { a -> apps.any { it.id == a } } ?: NavMemory.hubLast(context, hubId).takeIf { a -> apps.any { it.id == a } } ?: apps.first().id)
    }
    LaunchedEffect(current) { NavMemory.noteOpen(context, current); onShown(current) }
    val app = apps.first { it.id == current }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(app.name, app.icon, onBack = onHome, accent = hexColor(hub.colorHex))
        if (apps.size > 1) HubTabRow(apps.map { TabItem(it.id, it.name, it.icon) }, selected = current, onSelect = { current = it })
        AppIntroCard(current)
        val motion = LifaTheme.motion
        androidx.compose.animation.AnimatedContent(
            targetState = current, modifier = Modifier.weight(1f), label = "app",
            transitionSpec = {
                if (motion.enabled) (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)) + androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(220), initialScale = 0.97f))
                    .togetherWith(androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)))
                else androidx.compose.animation.EnterTransition.None.togetherWith(androidx.compose.animation.ExitTransition.None)
            },
        ) { cur ->
            val a = apps.firstOrNull { it.id == cur } ?: app
            Box(Modifier.fillMaxSize()) {
                a.content(
                    AppScope(vm, open = { id -> if (AppRegistry.hubOf(id.substringBefore('/')) == hubId) current = id.substringBefore('/') else openApp(id) }, home = onHome, sub = if (cur == argApp) argSub else ""),
                )
            }
        }
    }
}

/** 計時中、但不在計時器畫面時，膠囊列上方顯示剩餘時間；點一下回到計時器。 */
@Composable
private fun TimerMiniPill(vm: LifaViewModel, hidden: Boolean, onOpen: () -> Unit) {
    val snap by vm.timer.collectAsStateWithLifecycle()
    if (!snap.active || hidden) return
    val now = rememberNow(snap.running)
    val p = LifaTheme.colors
    Row(
        Modifier.padding(start = 16.dp, bottom = 6.dp).shadow(6.dp, RoundedCornerShape(50), ambientColor = p.shadow, spotColor = p.shadow)
            .clip(RoundedCornerShape(50)).background(p.surface).clickable(role = Role.Button, onClick = onOpen).padding(horizontal = 14.dp, vertical = 10.dp),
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
    if (!prefs.onboarded) return
    val top = queue.firstOrNull() ?: return
    ItemGetDialog(
        title = top.title,
        onDismiss = { if (queue.isNotEmpty()) queue.removeAt(0) },
        subtitle = top.subtitle,
        icon = top.icon,
        color = hexColor(top.colorHex),
        gain = top.gain,
        who = top.who,
    )
}
