// File: app/src/main/java/app/everley/lifaos/ui/screens/settings/StorageScreen.kt
package app.everley.lifaos.ui.screens.settings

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
import androidx.compose.ui.zIndex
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
import app.everley.lifaos.ink.Docs
import app.everley.lifaos.ui.screens.daily.recs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private class Pile(val name: String, val sub: String, val icon: String, val bytes: Long, val n: Int, val color: Color, val clean: (() -> Unit)? = null, val word: String = "清掉")
private fun size(f: File): Pair<Long, Int> = f.walkBottomUp().filter { it.isFile }.fold(0L to 0) { a, x -> a.first + x.length() to a.second + 1 }
internal fun mb(b: Long): String = when { b < 1024 * 100 -> "不到 0.1 MB"; b < 1024L * 1024 * 1000 -> "%.1f MB".format(b / 1048576.0); else -> "%.2f GB".format(b / 1073741824.0) }

/** 儲存空間：什麼佔了多少，哪些可以放心清掉 */
@Composable
internal fun StorageScreen(vm: LifaViewModel, onBack: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); var tick by remember { mutableIntStateOf(0) }; var ask by remember { mutableStateOf<Pile?>(null) }; val prefs = ctx.getSharedPreferences("lifa_nav", android.content.Context.MODE_PRIVATE); var withBooks by remember { mutableStateOf(prefs.getBoolean("zipbooks", false)) }
    fun wipe(d: File) { co.launch { withContext(Dispatchers.IO) { d.listFiles()?.forEach { it.deleteRecursively() } }; tick++; LifaMessenger.banner("清好了", "儲存空間", "check") } }
    val piles by produceState(emptyList<Pile>(), tick) { value = withContext(Dispatchers.IO) { val f = ctx.filesDir; val (pb, pn) = size(File(f, "pics")); val (vb, vn) = size(File(f, "voice")); val (db, dn) = size(Docs.dir); val (sb, sn) = size(File(f, "snapshots")); val (wb, wn) = size(File(f, "dict")); val (cb, _) = size(ctx.cacheDir); val data = ctx.getDatabasePath("x").parentFile?.let { size(it).first } ?: 0L
        listOf(Pile("照片和圖", "$pn 張。作品、毛孩、茶話、牌組都在這裡", "image", pb, pn, Color(0xFFF49AB5), { co.launch { val n = vm.backup.cleanMedia(); tick++; LifaMessenger.banner(if (n > 0) "清掉 $n 個沒有在用的檔案" else "全部都還有用到，不用清", "儲存空間", "check") } }, "清掉沒在用的"),
            Pile("錄音", "$vn 段。語音、英文口說、筆記的錄音", "mic", vb, vn, Color(0xFFF5A44C)), Pile("電子書和 PDF", "$dn 本", "book", db, dn, Color(0xFFC48D3F)), Pile("寫的字和手寫", "任務、日記、筆記的筆跡，全部的紀錄", "feather", data, 0, Color(0xFF5EB9E8)),
            Pile("自動快照", "最近 $sn 天，還原用的", "clock", sb, sn, Color(0xFF8B9DF2)), Pile("查過的字典", "$wn 個字，沒網路也查得到", "list", wb, wn, Color(0xFF77C35B), { wipe(File(f, "dict")) }), Pile("暫存", "縮圖和播過的聲音，會自己再長出來", "refresh", cb, 0, Color(0xFFB9B2A3), { wipe(ctx.cacheDir) })) } }
    Column(Modifier.fillMaxSize()) { ScreenHeader("儲存空間", "folder", onBack = onBack)
        ScreenList {
            item(key = "sum") { val all = piles.sumOf { it.bytes }.coerceAtLeast(1); LifaCard { Text(mb(all), fontFamily = Fredoka, style = MaterialTheme.typography.displaySmall, color = p.ink); Text("Lifa OS 放在這支手機裡的東西", style = MaterialTheme.typography.bodyMedium, color = p.ink2); Row(Modifier.fillMaxWidth().padding(top = 14.dp).height(20.dp).clip(CircleShape).background(p.surface2)) { piles.filter { it.bytes * 100 / all >= 1 }.forEach { Box(Modifier.fillMaxHeight().weight((it.bytes.toFloat() / all).coerceAtLeast(0.01f)).background(it.color)) } } } }
            item(key = "start") { val l = remember { app.everley.lifaos.util.StartClock.last(ctx) }; if (l.isNotEmpty()) LifaCard { Text("打開 App 要多久", style = MaterialTheme.typography.titleMedium, color = p.ink); Text("最近一次 ${"%.1f".format(l.first() / 1000.0)} 秒，最近 ${l.size} 次平均 ${"%.1f".format(l.average() / 1000.0)} 秒", style = MaterialTheme.typography.bodyMedium, color = p.ink2); Hint("從點下圖示算到第一個畫面。目標是 1.5 秒；一直超過的話，可以用「哪裡怪怪的」回報。", Modifier.padding(top = 4.dp)) } }
            piles.forEach { x -> item(key = x.name) { LifaCard { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(46.dp).clip(RoundedCornerShape(16.dp)).background(p.mix(x.color, 0.4f)), contentAlignment = Alignment.Center) { LifaIcon(x.icon, null, size = 28.dp) }; Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(x.name, style = MaterialTheme.typography.titleMedium, color = p.ink); Text(x.sub, style = MaterialTheme.typography.bodySmall, color = p.ink2) }; Text(mb(x.bytes), style = MaterialTheme.typography.titleSmall, color = p.ink) }; if (x.clean != null && x.bytes > 200_000) NookButton(x.word, { ask = x }, Modifier.padding(top = 8.dp), kind = ButtonKind.SOFT, small = true) } } }
            item(key = "zip") { LifaCard { ToggleRow("備份的時候連書一起", withBooks, { withBooks = it; prefs.edit().putBoolean("zipbooks", it).apply() }, subtitle = piles.firstOrNull { it.icon == "book" }?.let { "會多 ${mb(it.bytes)}。平常只記得是哪一本、讀到哪裡，不帶檔案" }.orEmpty(), icon = "book") } }
        }
    }
    ask?.let { x -> TeaSheetAsk("${x.word}：${x.name}？", if (x.word == "清掉") "會空出 ${mb(x.bytes)}。你的紀錄不會動。" else "只清超過 35 天、而且沒有任何地方在用的。", x.word, { ask = null }) { x.clean?.invoke(); ask = null } }
}
@Composable
private fun TeaSheetAsk(t: String, s: String, ok: String, onClose: () -> Unit, onOk: () -> Unit) = app.everley.lifaos.ui.screens.tea.TeaSheet(onClose) { Text(t, style = MaterialTheme.typography.titleLarge, color = LifaTheme.colors.ink); Hint(s, Modifier.padding(top = 6.dp)); Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("先不要", onClose, Modifier.weight(1f), kind = ButtonKind.SOFT); NookButton(ok, onOk, Modifier.weight(1f), kind = ButtonKind.LEAF) } }
