// File: app/src/main/java/app/everley/lifaos/ui/navigation/HubHome.kt
package app.everley.lifaos.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.repository.Peek
import app.everley.lifaos.data.repository.peek
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor

/** 資料夾打開的樣子：最上面說現在的狀況，下面是裡面的 App。 */
@Composable
internal fun HubHome(vm: LifaViewModel, hub: HubDef, open: (String) -> Unit, onBack: () -> Unit, onSeek: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; NavMemory.watch(ctx); val badges by vm.badges.collectAsStateWithLifecycle(); val day by vm.day.collectAsStateWithLifecycle(); var rows by remember(hub.id) { mutableStateOf<List<Peek>>(emptyList()) }
    LaunchedEffect(hub.id, day) { rows = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { runCatching { vm.repo.peek(hub.id) }.getOrDefault(emptyList()) } }
    val color=hexColor(hub.colorHex)
    val sealed=app.everley.lifaos.ui.screens.safe.sealedNow(vm);val locked=LockBook.all(ctx)
    val leads=NavMemory.ordered(ctx,hub.id)
    val shown=rows.filter{r->!NavMemory.isHidden(ctx,r.route.substringBefore('/'))&&NavigationPolicy.previewAllowed(r.route,sealed,locked)}
    val publicBadges=badges.filterKeys{NavigationPolicy.previewAllowed(it,sealed,locked)&&!NavMemory.isHidden(ctx,it)}
    var arrange by remember { mutableStateOf(false) }
    if(arrange)app.everley.lifaos.ui.screens.home.ArrangeSheet(vm){arrange=false}
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(hub.name, hub.icon, onBack, accent = color, trailing = { IconCircleButton("search", "找東西", onSeek); if (!LocalWide.current) Umbrella { open("escape") } })
        ScreenList {
            if (shown.isNotEmpty()) item(key = "peek") {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(38.dp)).background(p.mix(color, if (p.isDark) 0.26f else 0.2f)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    shown.forEachIndexed { i, r ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(if (i == 0) p.surface else p.surface.copy(alpha = 0.55f)).clickable(role = Role.Button) { open(r.route) }.padding(horizontal = 14.dp, vertical = if (i == 0) 14.dp else 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(if (i == 0) 48.dp else 38.dp).clip(CircleShape).background(p.mix(color, 0.22f)), contentAlignment = Alignment.Center) { LifaIcon(r.icon, null, size = if (i == 0) 30.dp else 23.dp) }
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(r.title, style = if (i == 0) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis); if (r.sub.isNotBlank()) Text(r.sub, style = MaterialTheme.typography.bodyMedium, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            LifaIcon("chev", null, size = 16.dp, tint = p.ink3)
                        }
                    }
                }
            }
            if(leads.isEmpty())item(key="empty"){LifaCard{Text("這個資料夾目前沒有顯示中的 App。",style=MaterialTheme.typography.bodyLarge,color=p.ink);NookButton("整理 App",{arrange=true},Modifier.fillMaxWidth().padding(top=8.dp),kind=ButtonKind.SOFT,icon="list")}}
            item(key = "apps") {
                Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    // 一格是一個地方；住在一起的，名字排在下面，按了直接到那一頁
                    // 左右兩欄各自往下排，高的旁邊不會留一塊空白
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(0, 1).forEach { k -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) { leads.filterIndexed { i, _ -> i % 2 == k }.forEach { a -> HubCard(hub, a, publicBadges, Modifier.fillMaxWidth(), open) } } }
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun HubCard(hub: HubDef, a: AppDef, badges: Map<String, Int>, modifier: Modifier, open: (String) -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val suite = AppRegistry.suites[AppRegistry.lead(a.id)]; val mates = AppRegistry.mates(a.id).filter { !NavMemory.isHidden(ctx, it.id) }; val c = hexColor(a.colorHex); val name = suite?.first ?: a.name
    val n = if (mates.isEmpty()) badges[a.id] ?: 0 else mates.sumOf { badges[it.id] ?: 0 }; val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val quick = app.everley.lifaos.ui.components.rememberQuick(name, listOf(QuickItem("放進首頁的資料夾", "folder", p.star) { app.everley.lifaos.ui.screens.home.FolderPick.app = a.id }, QuickItem("往前排一格", "list", p.leaf) { NavMemory.moveUp(ctx, hub.id, a.id) }, QuickItem("收起來", "eye", p.ice) { NavMemory.setHidden(ctx, a.id, true); LifaMessenger.banner("收起來了，搜尋還是找得到。要放回來，到首頁的「整理 App」", a.name, "leaf") }), common = false)
    Column(modifier.quickDraw(quick).squish(src, 0.97f).clip(RoundedCornerShape(30.dp)).background(p.surface).clickable(src, null, role = Role.Button) { app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.OPEN); open(a.id) }.quickTouch(quick).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(19.dp)).background(c), contentAlignment = Alignment.Center) { LifaIcon(suite?.second ?: a.icon, null, size = 32.dp, tint = androidx.compose.ui.graphics.Color.White) }
            Text(name, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 2, modifier = Modifier.weight(1f).padding(start = 10.dp))
            if (n > 0) app.everley.lifaos.ui.components.CountBadge(n)
        }
        if (mates.size > 1) androidx.compose.foundation.layout.FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            mates.forEach { m -> Text(m.name, style = MaterialTheme.typography.labelLarge, color = p.ink2, maxLines = 1, modifier = Modifier.clip(RoundedCornerShape(50)).background(p.mix(c, 0.16f)).clickable(role = Role.Button) { open(m.id) }.padding(horizontal = 10.dp, vertical = 9.dp)) }
        }
    }
}
