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
    val color = hexColor(hub.colorHex); val hidden = AppRegistry.hubApps(hub.id).filter { !NavMemory.isHidden(ctx, it.id) }; val order = NavMemory.ordered(ctx, hub.id, true).map { it.id }; val apps = hidden.sortedBy { order.indexOf(it.id) }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(hub.name, hub.icon, onBack, accent = color, trailing = { IconCircleButton("search", "找東西", onSeek); if (!LocalWide.current) Umbrella { open("escape") } })
        ScreenList {
            if (rows.isNotEmpty()) item(key = "peek") {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(38.dp)).background(p.mix(color, if (p.isDark) 0.26f else 0.2f)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.forEachIndexed { i, r ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(if (i == 0) p.surface else p.surface.copy(alpha = 0.55f)).clickable(role = Role.Button) { open(r.route) }.padding(horizontal = 14.dp, vertical = if (i == 0) 14.dp else 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(if (i == 0) 48.dp else 38.dp).clip(CircleShape).background(p.mix(color, 0.22f)), contentAlignment = Alignment.Center) { LifaIcon(r.icon, null, size = if (i == 0) 30.dp else 23.dp) }
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(r.title, style = if (i == 0) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis); if (r.sub.isNotBlank()) Text(r.sub, style = MaterialTheme.typography.bodyMedium, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            LifaIcon("chev", null, size = 16.dp, tint = p.ink3)
                        }
                    }
                }
            }
            item(key = "apps") {
                Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    apps.chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth()) {
                            row.forEachIndexed { i, a -> AppTile(a.name, a.icon, hexColor(a.colorHex), { open(a.id) }, Modifier.weight(1f), badge = badges[a.id] ?: 0, tileSize = 60.dp, phase = i, menu = listOf(QuickItem("放進首頁的資料夾", "folder", p.star) { app.everley.lifaos.ui.screens.home.FolderPick.app = a.id }, QuickItem("往前排一格", "list", p.leaf) { NavMemory.moveUp(ctx, hub.id, a.id) }, QuickItem("收起來", "eye", p.ice) { NavMemory.setHidden(ctx, a.id, true); LifaMessenger.banner("收起來了，搜尋還是找得到。要放回來，到首頁的「整理 App」", a.name, "leaf") })) }
                            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}
