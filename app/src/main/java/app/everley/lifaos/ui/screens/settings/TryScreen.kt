// File: app/src/main/java/app/everley/lifaos/ui/screens/settings/TryScreen.kt
package app.everley.lifaos.ui.screens.settings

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

/** 「請幫我試這幾個」：在電腦上試不到、要在你的手機上摸過才知道的。 */
object TryBook {
    class Item(val id: String, val icon: String, val title: String, val how: String, val route: String)
    val all = listOf(
        Item("feel", "sparkle", "整體順不順", "首頁上下滑、打開三個 App、再回來。有沒有卡一下？", "home"),
        Item("rooms", "desk", "辦公室和教室", "打開工作室，打卡上班，看燈有沒有亮。晚上再看一次窗外。", "atelier"),
        Item("back", "back", "返回只剩下面那顆", "進幾個 App 再出來。會不會一直去按左上角？", "settings"),
        Item("hold", "book", "長按查字", "課文裡長按一個英文字。要跳出字典，按著拖不會亂跑。", "academy"),
        Item("voice", "sound", "單字的真人發音", "連著網路查 lighthouse，按喇叭。是真人的聲音嗎？", "vocab"),
        Item("youtube", "play", "上課影片能不能播", "打開一節課，影片在 Lifa 裡播。有沒有廣告？會不會說不能播？", "academy"),
        Item("bili", "play", "Bilibili 影片", "貼一個 Bilibili 連結當課，看看能不能播、能不能全螢幕。", "academy/library"),
        Item("pdf", "scroll", "PDF 選字", "書架匯入一本 PDF，長按一個字。Android 版本夠新才有。", "books"),
        Item("comic", "comic", "漫畫一格一格看", "匯入 CBZ，連點兩下，看它有沒有放大到對的格子。", "books"),
        Item("speak", "mic", "口說會不會聽寫成字", "練習室錄三十秒英文，看文字有沒有出來。", "academy/lab"),
        Item("notice", "bell", "通知準不準", "加一個五分鐘後的提醒，關掉畫面等它。", "remind"),
        Item("cal", "calendar", "手機日曆有沒有同步", "日曆打開「手機的行程」，看 Google 日曆的事有沒有出現。", "calendar"),
        Item("weather", "cloud", "天氣", "打開天氣連網，看是不是你那裡的天氣。", "weather"),
        Item("dice", "dice", "骰子和塔羅的手感", "甩一次骰子、洗一次牌。重量和聲音像不像真的？", "dice"),
        Item("sound", "ear", "聲音會不會刺耳", "戴耳機聽一分鐘島上的音樂，再聽雨聲。", "home"),
        Item("note", "feather", "手寫", "筆記本用手指寫三行。線有沒有跟上手？", "notes"),
        Item("split", "comic", "半螢幕", "把 Lifa 和影片 App 上下分割，字有沒有被切掉？", "home"),
        Item("big", "abc", "大字體", "手機設定把字調到最大，再看首頁和日曆。", "home"),
    )
    const val REC = "trylist"
    /** 正在試哪一個：畫面下面會有一條小膠囊 */
    var now by mutableStateOf<Item?>(null)
}

@Composable
internal fun TryScreen(vm: LifaViewModel, open: (String) -> Unit, onBack: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val r = vm.recs("meta").firstOrNull { it.id == TryBook.REC } ?: RecordEntity(TryBook.REC, "meta"); val n = TryBook.all.count { r.d(it.id).isNotBlank() }
    val starts = remember { app.everley.lifaos.util.StartClock.last(ctx) }; var tick by remember { mutableIntStateOf(0) }; val pace = remember(tick) { app.everley.lifaos.util.Pace.all() }
    fun report(): String = buildString {
        appendLine("請幫我試這幾個"); app.everley.lifaos.util.CrashNote.facts(ctx).forEach { appendLine(it) }; appendLine()
        TryBook.all.forEach { i -> val v = r.d(i.id); appendLine(when { v.isBlank() -> "－ "; v == "ok" -> "○ "; else -> "△ " } + i.title + if (v.isNotBlank() && v != "ok") "：" + v.removePrefix("bad|").ifBlank { "怪怪的" } else "") }
        if (starts.isNotEmpty()) { appendLine(); appendLine("打開要多久：最近 ${starts.size} 次平均 ${"%.1f".format(starts.average() / 1000)} 秒，最久 ${"%.1f".format(starts.max() / 1000.0)} 秒") }
        if (pace.isNotEmpty()) { appendLine("比較慢的頁面："); pace.take(5).forEach { appendLine("${it.name}　慢了 ${"%.1f".format(it.share * 100)}%，最久一格 ${it.worst} 毫秒") } }
    }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("請幫我試這幾個", "check", onBack = onBack)
        ScreenList {
            item(key = "top") { LifaCard(accent = p.star) { Text(if (n == 0) "有些東西要在你的手機上摸過才知道" else if (n < TryBook.all.size) "試了 $n 個，還有 ${TryBook.all.size - n} 個" else "全部試過了，謝謝你", style = MaterialTheme.typography.titleLarge, color = p.ink); LifaProgressBar(n / TryBook.all.size.toFloat(), Modifier.padding(top = 10.dp), color = p.star); Hint("想到再試，一次一個就好。按「去試」之後，畫面下面會有一條小膠囊，試完按好或怪怪的。", Modifier.padding(top = 8.dp)); NookButton("把結果傳出去", { ShareOut.text(ctx, report(), "請幫我試這幾個") }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.STAR, icon = "send", enabled = n > 0 || pace.isNotEmpty()) } }
            TryBook.all.sortedBy { r.d(it.id).isNotBlank() }.forEach { i -> item(key = i.id) { val v = r.d(i.id)
                ListRow(i.title, subtitle = when { v == "ok" -> "試過了，沒問題"; v.isNotBlank() -> "怪怪的" + v.removePrefix("bad|").let { if (it.isBlank()) "" else "：$it" }; else -> i.how }, icon = if (v == "ok") "check" else i.icon, menu = if (v.isBlank()) emptyList() else listOf(QuickItem("重新試一次", "refresh") { vm.save(r.with(i.id to "").copy(updatedAt = TimeUtil.nowIso())) }), trailing = { NookButton(if (v.isBlank()) "去試" else "再試", { TryBook.now = i; open(i.route) }, kind = if (v.isBlank()) ButtonKind.LEAF else ButtonKind.GHOST, small = true) }) } }
            item(key = "sp") { SectionHeader("這支手機跑得怎麼樣") }
            item(key = "st") { LifaCard { Text(if (starts.isEmpty()) "打開 App 的時間還沒有紀錄" else "打開大約 ${"%.1f".format(starts.average() / 1000)} 秒", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(if (starts.isEmpty()) "關掉再開幾次就有了。" else "最近 ${starts.size} 次的平均。", Modifier.padding(top = 2.dp))
                if (pace.isEmpty()) Hint("用一陣子之後，這裡會列出最不順的三頁。", Modifier.padding(top = 8.dp)) else { Text("最不順的三頁", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 14.dp)); pace.take(3).forEach { x -> Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Text(x.name, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f)); Text("${"%.1f".format(x.share * 100)}% 慢・最久 ${x.worst} 毫秒", style = MaterialTheme.typography.bodyMedium, color = p.ink2) } }
                    NookButton("重新量", { app.everley.lifaos.util.Pace.reset(ctx); tick++ }, Modifier.padding(top = 10.dp), kind = ButtonKind.GHOST, icon = "refresh", small = true) } } }
            item(key = "n") { Hint("這些數字只留在手機裡。按「把結果傳出去」，由你選要給誰。", Modifier.padding(horizontal = 8.dp)) }
        }
    }
}

/** 正在試的那一個：好、怪怪的、先不試了。怪怪的會把現在的畫面拍下來。 */
@Composable
fun TryPill(vm: LifaViewModel) {
    val i = TryBook.now ?: return; val p = LifaTheme.colors; val view = androidx.compose.ui.platform.LocalView.current; val all = vm.recs("meta")
    fun mark(v: String) { val r = all.firstOrNull { it.id == TryBook.REC } ?: RecordEntity(TryBook.REC, "meta"); vm.save(r.with(i.id to v).copy(updatedAt = TimeUtil.nowIso())); TryBook.now = null }
    Row(Modifier.padding(horizontal = 14.dp, vertical = 4.dp).clip(RoundedCornerShape(28.dp)).background(p.mix(p.star, 0.5f)).padding(start = 14.dp, end = 5.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(i.title, style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        NookButton("好", { SoundFx.play(Cue.CHECK); mark("ok") }, kind = ButtonKind.LEAF, small = true); NookButton("怪怪的", { app.everley.lifaos.ui.components.Wrong.ask(view, "試試看：" + i.title); mark("bad|") }, kind = ButtonKind.SOFT, small = true); IconCircleButton("x", "先不試了", { TryBook.now = null }, size = 38.dp, background = Color.Transparent)
    }
}
