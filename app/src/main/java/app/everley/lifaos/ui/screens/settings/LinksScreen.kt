// File: app/src/main/java/app/everley/lifaos/ui/screens/settings/LinksScreen.kt
package app.everley.lifaos.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.*
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.net.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

private class Plug(val name: String, val icon: String, val state: String, val ok: Boolean?, val note: String, val route: String = "", val off: (() -> Unit)? = null, val act: String = "", val go: (() -> Unit)? = null)

/** 連接中心：App 跟外面的每一條線，現在通不通、上次是什麼時候、一鍵拔掉。 */
@Composable
internal fun LinksScreen(vm: LifaViewModel, open: (String) -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val prefs by vm.prefs.collectAsState(); Gem.watch()
    fun has(x: String) = ctx.checkSelfPermission(x) == android.content.pm.PackageManager.PERMISSION_GRANTED
    fun app() { runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", ctx.packageName, null)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    val key = Professor.key(ctx).isNotBlank(); val tree = prefs.backupTree.isNotBlank(); val late = tree && (TimeUtil.dateOf(prefs.backupTreeAt)?.isBefore(TimeUtil.today().minusDays(3)) != false)
    val phone = listOf(
        Plug("自動備份", "folder", if (!tree) "還沒選資料夾" else if (late) "三天沒放進去了" else "正常", if (!tree) null else !late, if (prefs.backupTreeAt.isBlank()) "選好以後，每天第一次打開會放一份" else "上次：${TimeUtil.friendly(prefs.backupTreeAt)}", act = "設定", go = { open("settings/backup") }),
        Plug("手機日曆", "calendar", if (has(android.Manifest.permission.READ_CALENDAR)) "看得到" else "沒有連", if (has(android.Manifest.permission.READ_CALENDAR)) true else null, "Google 和 Samsung 的行程會一起出現在 App 的日曆", act = "打開日曆", go = { open("calendar") }),
        Plug("通知", "bell", if (android.os.Build.VERSION.SDK_INT < 33 || has(android.Manifest.permission.POST_NOTIFICATIONS)) "開著" else "被手機關掉了", android.os.Build.VERSION.SDK_INT < 33 || has(android.Manifest.permission.POST_NOTIFICATIONS), "吃藥、上課、開標都靠它", act = "手機設定", go = ::app),
        Plug("麥克風", "mic", if (has(android.Manifest.permission.RECORD_AUDIO)) "可以用" else "沒有開", if (has(android.Manifest.permission.RECORD_AUDIO)) true else null, "錄語音和口說練習才會用", act = "手機設定", go = ::app),
    )
    ScreenList {
        item(key = "top") { val n = Wire.entries.count { Online.on(ctx, it) }; LifaCard(accent = p.leaf) { Text(if (n == 0) "全部拔掉了" else "開著 $n 條線", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("沒有網路的時候，Lifa 照樣能用。日記、心情、安全屋和茶話，沒有任何一條線送得出去。", Modifier.padding(top = 4.dp)); NookButton(if (n == 0) "全部接回來" else "全部斷開", { Wire.entries.forEach { Online.set(ctx, it, n == 0) }; if (n > 0) Gem.set(ctx, "on", "0"); SoundFx.play(if (n == 0) Cue.ON else Cue.OFF) }, Modifier.padding(top = 10.dp), kind = ButtonKind.SOFT, icon = if (n == 0) "globe" else "lock", small = true) } }
        item(key = "nh") { SectionHeader("網路") }
        Wire.entries.forEach { w -> item(key = w.key) { val on = Online.on(ctx, w); val last = Online.last(ctx, w); LifaCard { ToggleRow(w.label, on, { Online.set(ctx, w, it) }, subtitle = w.sends, icon = w.icon); Status(if (!on) null else if (last == null) null else last.second, if (!on) "關著，一個字都不會送出去" else if (last == null) "還沒用過" else if (last.second) "通的・上次 ${TimeUtil.friendly(last.first)}" else "上次連不上・${TimeUtil.friendly(last.first)}") } } }
        item(key = "gem") { app.everley.lifaos.ui.screens.care.GemCard(vm) }
        if (!key) item(key = "key") { NookButton("去放 Gemini 金鑰", { open("academy") }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "school") }
        item(key = "mh") { SectionHeader("社群") }
        Meta.Place.entries.forEach { w -> item(key = "m_${w.key}") { MetaCard(vm, w) } }
        item(key = "fb") { Hint("Facebook 的個人動態不開放連接，發文走「分享出去」。", Modifier.padding(horizontal = 8.dp)) }
        item(key = "ah") { SectionHeader("交給助理") }
        item(key = "pack") { HandoffCard(vm) }
        item(key = "bridge") { BridgeCard(vm) }
        item(key = "ph") { SectionHeader("手機") }
        phone.forEach { x -> item(key = x.name) { LifaCard { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(x.icon, null, size = 30.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(x.name, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(x.note) }; x.go?.let { NookButton(x.act, it, kind = ButtonKind.GHOST, small = true) } }; Status(x.ok, x.state) } } }
        item(key = "end") { Hint("金鑰和權杖用手機的保險箱加密，不會進備份檔，所以換手機要重新貼一次。", Modifier.padding(horizontal = 8.dp)) }
    }
}
@Composable
private fun Status(ok: Boolean?, text: String) { val p = LifaTheme.colors; Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(12.dp).clip(CircleShape).background(when (ok) { true -> p.leaf; false -> p.coral; null -> p.line2 })); Text(text, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(start = 8.dp)) } }
