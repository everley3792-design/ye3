// File: app/src/main/java/app/everley/lifaos/ui/screens/home/Folders.kt
package app.everley.lifaos.ui.screens.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.AppTile
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.QuickItem
import app.everley.lifaos.ui.components.quickDraw
import app.everley.lifaos.ui.components.quickTouch
import app.everley.lifaos.ui.components.rememberQuick
import app.everley.lifaos.ui.components.squish
import app.everley.lifaos.ui.navigation.AppDef
import app.everley.lifaos.ui.navigation.AppRegistry
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.navigation.Hubs
import app.everley.lifaos.ui.pad.padTrap
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/** 首頁的資料夾：自己分組的 App。存在紀錄表裡，備份會一起帶走。 */
const val FOLDER = "folder"
private val FOLDER_COLORS = listOf("#3CC7B5", "#F5A951", "#F28FB0", "#A58BE8", "#5EB9E8", "#77C35B", "#EDC23A", "#D98F3E")

fun RecordEntity.folderApps(): List<AppDef> = body.split(',').mapNotNull { AppRegistry.get(it.trim()) }
private fun RecordEntity.folderColor() = d("color").ifBlank { FOLDER_COLORS[0] }
private fun newFolder(name: String, apps: List<String>, color: String, order: Int) =
    RecordEntity(TimeUtil.newId("fd"), FOLDER, title = name, body = apps.joinToString(","), sortOrder = order, at = TimeUtil.nowIso()).with("color" to color)

@Composable
fun folders(vm: LifaViewModel): List<RecordEntity> = vm.rows("rec_folder") { it.recordDao().observeKind(FOLDER) }

/** 首頁區域圖示下面的那一排。沒有資料夾就不佔位置。 */
@Composable
fun FolderRow(scope: AppScope, tile: Dp = 64.dp) {
    val list = folders(scope.vm)
    var open by remember { mutableStateOf<String?>(null) }
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    if (list.isNotEmpty()) Column(Modifier.fillMaxWidth()) {
        list.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                row.forEach { f -> FolderTile(f, tile, Modifier.weight(1f), { open = f.id }, folderMenu(scope, f) { edit = f }) }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    list.firstOrNull { it.id == open }?.let { f -> FolderPanel(scope, f, { open = null }) { open = null; edit = f } }
    edit?.let { f -> FolderEditor(scope.vm, f, isNew = false) { edit = null } }
}

@Composable
private fun folderMenu(scope: AppScope, f: RecordEntity, onEdit: () -> Unit): List<QuickItem> {
    val p = LifaTheme.colors
    return f.folderApps().take(6).map { a -> QuickItem(a.name, a.icon, hexColor(a.colorHex)) { scope.open(a.id) } } + QuickItem("改資料夾", "edit", p.star, onEdit)
}

@Composable
private fun FolderTile(f: RecordEntity, tile: Dp, modifier: Modifier, onOpen: () -> Unit, menu: List<QuickItem>) {
    val p = LifaTheme.colors
    val c = hexColor(f.folderColor())
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val quick = rememberQuick(f.title, menu, common = false)
    Column(
        modifier.quickDraw(quick).squish(src, 0.92f).clickable(src, null, role = Role.Button) { SoundFx.play(Cue.POP); onOpen() }.quickTouch(quick)
            .semantics(mergeDescendants = true) { contentDescription = "資料夾 ${f.title}" }.padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(tile).clip(RoundedCornerShape(22.dp)).background(p.mix(c, if (p.isDark) 0.34f else 0.30f)).padding(8.dp)) {
            val apps = f.folderApps().take(4)
            Column(Modifier.align(Alignment.Center), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                apps.chunked(2).forEach { r ->
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        r.forEach { a -> Box(Modifier.size((tile - 19.dp) / 2).clip(RoundedCornerShape(8.dp)).background(hexColor(a.colorHex)), contentAlignment = Alignment.Center) { LifaIcon(a.icon, null, size = (tile - 19.dp) / 2 * 0.72f, tint = androidx.compose.ui.graphics.Color.White) } }
                    }
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(f.title, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Black), color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

/** 打開的資料夾：一個彈出來的盒子，裡面是 App。 */
@Composable
private fun FolderPanel(scope: AppScope, f: RecordEntity, onClose: () -> Unit, onEdit: () -> Unit) {
    val p = LifaTheme.colors
    val c = hexColor(f.folderColor())
    val motion = LifaTheme.motion.enabled
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        val pop = remember { Animatable(if (motion) 0.82f else 1f) }
        LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 460f)) }
        Column(
            Modifier.padding(22.dp).widthIn(max = 420.dp).fillMaxWidth().graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                .clip(RoundedCornerShape(40.dp)).background(p.mix(c, if (p.isDark) 0.26f else 0.20f)).padding(horizontal = 14.dp, vertical = 16.dp).padTrap(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp, end = 4.dp, bottom = 8.dp)) {
                Text(f.title, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.weight(1f))
                IconCircleButton("edit", "改資料夾", onEdit, size = 42.dp)
            }
            val apps = f.folderApps()
            if (apps.isEmpty()) Text("還是空的。按右上角的筆，把 App 放進來。", style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(16.dp))
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                apps.chunked(4).forEachIndexed { r, row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEachIndexed { i, a -> AppTile(a.name, a.icon, hexColor(a.colorHex), { onClose(); scope.open(a.id) }, Modifier.weight(1f), tileSize = 58.dp, phase = r + i) }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** 新增或修改資料夾：名字、顏色、要放哪些 App。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FolderEditor(vm: LifaViewModel, f: RecordEntity, isNew: Boolean, onClose: () -> Unit) {
    val p = LifaTheme.colors
    var name by remember { mutableStateOf(f.title) }
    var color by remember { mutableStateOf(f.folderColor()) }
    var apps by remember { mutableStateOf(f.folderApps().map { it.id }) }
    var sure by remember { mutableStateOf(false) }
    TeaSheet(onClose) {
        Text(if (isNew) "新的資料夾" else "改資料夾", style = MaterialTheme.typography.titleLarge, color = p.ink)
        TeaField(name, { name = it.take(10) }, "名字，例如「早上」", Modifier.fillMaxWidth().padding(vertical = 10.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FOLDER_COLORS.forEach { h -> Box(Modifier.size(38.dp).clip(CircleShape).background(hexColor(h)).then(if (h == color) Modifier.border(4.dp, p.sel2, CircleShape) else Modifier).clickable { color = h; SoundFx.play(Cue.TAP) }.semantics { contentDescription = "顏色" }) }
        }
        Text("放了 ${apps.size} 個，照點的順序排。", style = MaterialTheme.typography.labelMedium, color = p.ink2)
        LazyColumn(Modifier.heightIn(max = 340.dp).fillMaxHeight(0.5f).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Hubs.all.forEach { h ->
                item(key = h.id) {
                    Column {
                        Text(h.name, style = MaterialTheme.typography.labelLarge, color = p.ink3, modifier = Modifier.padding(bottom = 6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            AppRegistry.hubApps(h.id).forEach { a -> Chip(a.name, a.id in apps, { apps = if (a.id in apps) apps - a.id else apps + a.id }, icon = a.icon) }
                        }
                    }
                }
            }
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!isNew) NookButton(if (sure) "再按一次就拿掉" else "拿掉", { if (sure) { vm.delete(f); onClose() } else sure = true }, Modifier.weight(1f), kind = ButtonKind.GHOST, icon = "x")
            NookButton("收好", {
                if (name.isBlank()) LifaMessenger.banner("先幫它取個名字", "資料夾", "folder")
                else { vm.save(f.copy(title = name.trim(), body = apps.joinToString(",")).with("color" to color)); onClose() }
            }, Modifier.weight(1.4f), kind = ButtonKind.LEAF, icon = "check")
        }
    }
}

/** 「整理 App」裡的資料夾分頁。 */
@Composable
fun FolderShelf(vm: LifaViewModel) {
    val p = LifaTheme.colors
    val list = folders(vm)
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    var fresh by remember { mutableStateOf(false) }
    Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        list.forEachIndexed { i, f ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.surface).clickable { fresh = false; edit = f }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(15.dp)).background(p.mix(hexColor(f.folderColor()), 0.4f)), contentAlignment = Alignment.Center) { LifaIcon("folder", null, size = 26.dp, tint = p.ink) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(f.title, style = MaterialTheme.typography.titleSmall, color = p.ink)
                    Text(f.folderApps().joinToString("、") { it.name }.ifBlank { "還是空的" }, style = MaterialTheme.typography.labelSmall, color = p.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (i > 0) NookButton("往前", { val o = list[i - 1]; vm.save(f.copy(sortOrder = i - 1)); vm.save(o.copy(sortOrder = i)) }, kind = ButtonKind.GHOST, small = true)
            }
        }
        if (list.isEmpty()) {
            Text("把常一起用的 App 放在同一格，會出現在首頁八個區域的下面。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
            NookButton("先放三個試試看：早上、畫畫、沒力氣", {
                listOf(
                    newFolder("早上", listOf("body", "pets", "closet", "timers"), "#F5A951", 0),
                    newFolder("畫畫", listOf("art", "practice", "kit", "batch", "desk"), "#F28FB0", 1),
                    newFolder("沒力氣", listOf("inbox", "food", "escape", "safety"), "#5EB9E8", 2),
                ).forEach { vm.save(it) }
            }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "folder")
        }
        NookButton("新的資料夾", { fresh = true; edit = newFolder("", emptyList(), FOLDER_COLORS[list.size % FOLDER_COLORS.size], list.size) }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "plus")
    }
    edit?.let { f -> FolderEditor(vm, f, fresh) { edit = null } }
}

/** 長按 App 分頁「放進資料夾」時問要放哪一個。 */
object FolderPick { var app by mutableStateOf("") }

@Composable
fun FolderPickHost(vm: LifaViewModel) {
    val a = AppRegistry.get(FolderPick.app) ?: return
    val p = LifaTheme.colors
    val list = folders(vm)
    TeaSheet({ FolderPick.app = "" }) {
        Text("把「${a.name}」放進哪裡？", style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(bottom = 10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            list.forEach { f ->
                val has = f.folderApps().any { it.id == a.id }
                NookButton(if (has) "${f.title}（已經在裡面）" else f.title, { if (!has) { vm.save(f.copy(body = (f.folderApps().map { it.id } + a.id).joinToString(","))); LifaMessenger.banner("放進「${f.title}」了", "資料夾", "folder") }; FolderPick.app = "" }, Modifier.fillMaxWidth(), kind = if (has) ButtonKind.GHOST else ButtonKind.SOFT, icon = "folder")
            }
            NookButton("開一個新的", { vm.save(newFolder(a.name, listOf(a.id), FOLDER_COLORS[list.size % FOLDER_COLORS.size], list.size)); LifaMessenger.banner("開好了，名字可以在「整理 App」改", "資料夾", "folder"); FolderPick.app = "" }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "plus")
        }
    }
}
