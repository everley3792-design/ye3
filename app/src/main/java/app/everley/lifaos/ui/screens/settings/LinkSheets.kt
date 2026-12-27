// File: app/src/main/java/app/everley/lifaos/ui/screens/settings/LinkSheets.kt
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
import app.everley.lifaos.util.PhoneCal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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

/** Threads、Instagram：連著誰、還有幾天、怎麼拿權杖。 */
@Composable
internal fun MetaCard(vm: LifaViewModel, w: Meta.Place) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; Meta.watch(); val who = Meta.name(ctx, w); var ask by remember { mutableStateOf(false) }; val left = ((Meta.until(ctx, w) - System.currentTimeMillis()) / 86_400_000L).toInt()
    LifaCard { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(w.icon, null, size = 30.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(w.zh, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(if (who.isBlank()) (if (w == Meta.Place.THREADS) "直接發文字、看回覆、抓數據" else "抓貼文數據和留言；發圖走分享") else "@$who・權杖還有 ${left.coerceAtLeast(0)} 天，會自己續") }; NookButton(if (who.isBlank()) "連接" else "斷開", { if (who.isBlank()) ask = true else LifaMessenger.ask("斷開 ${w.zh}？手機裡的權杖會刪掉，抓過的數字留著。", listOf("斷開", "先不要"), who = "連接中心") { if (it == 0) Meta.off(ctx, w) } }, kind = if (who.isBlank()) ButtonKind.LEAF else ButtonKind.GHOST, small = true) } }
    if (ask) TokenSheet(vm, w) { ask = false }
}
@Composable
private fun TokenSheet(vm: LifaViewModel, w: Meta.Place, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; var t by remember { mutableStateOf("") }; var why by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    val steps = if (w == Meta.Place.THREADS) listOf("到 developers.facebook.com 用自己的帳號登入，開一個應用程式，使用案例選 Threads。", "在「應用程式角色」把自己的 Threads 帳號加成測試人員，再到 Threads 的網站權限裡按接受。", "權限勾 threads_basic、threads_content_publish、threads_manage_insights、threads_read_replies、threads_manage_replies。", "用使用案例設定裡的權杖產生器產生一個長效權杖，複製，貼到下面。") else listOf("先在 Instagram 把帳號切成創作者或商業帳號，一般個人帳號連不了。", "到 developers.facebook.com 開一個應用程式，加入 Instagram（用 Instagram 登入的那一種）。", "把自己的帳號加成測試人員，權限勾 instagram_business_basic、instagram_business_manage_insights、instagram_business_manage_comments。", "產生存取權杖，複製，貼到下面。")
    TeaSheet(onClose) { Column(Modifier.heightIn(max = 640.dp).verticalScroll(rememberScrollState())) { Text("連接 ${w.zh}", style = MaterialTheme.typography.titleLarge, color = p.ink); steps.forEachIndexed { i, s -> Row(Modifier.padding(top = 10.dp)) { Text("${i + 1}", style = MaterialTheme.typography.titleMedium, color = p.inkOf(p.leaf), modifier = Modifier.width(24.dp)); Text(s, style = MaterialTheme.typography.bodyLarge, color = p.ink) } }
        NookButton("打開開發者網站", { Online.open(ctx, "https://developers.facebook.com/apps") }, Modifier.padding(top = 12.dp), kind = ButtonKind.SOFT, icon = "globe", small = true); TeaField(t, { t = it.trim() }, "貼上權杖", Modifier.fillMaxWidth().padding(top = 12.dp)); Hint("權杖等於這個帳號的鑰匙，不要傳給任何人。這裡會加密收在手機裡，不進備份。", Modifier.padding(top = 6.dp)); if (why.isNotBlank()) Text(why, style = MaterialTheme.typography.bodyMedium, color = p.inkOf(p.coral), modifier = Modifier.padding(top = 8.dp))
        NookButton(if (busy) "確認中……" else "連接", { busy = true; vm.exec { val r = Meta.connect(ctx, w, t); busy = false; if (r.v != null) { SoundFx.play(Cue.KEY); LifaMessenger.banner("連上 @${r.v} 了", w.zh, "check"); onClose() } else why = r.why } }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "key", enabled = t.length > 30 && !busy) } }
}

/** 日曆橋：挑一本，挑要放什麼。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BridgeCard(vm: LifaViewModel) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; PhoneCal.tick.intValue; val id = PhoneCal.bridge(ctx); var pick by remember { mutableStateOf(false) }; var cals by remember { mutableStateOf<List<app.everley.lifaos.util.PhoneCalendar>>(emptyList()) }; val on = Online.text(ctx, "bridgeon", "sale,case,class").split(',').filter { it.isNotBlank() }.toSet(); val names = Online.text(ctx, "bridgename", "0") == "1"
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r -> if (r.values.all { it }) pick = true else LifaMessenger.banner("沒有日曆權限就放不進去。到手機設定可以再打開", "日曆橋", "calendar") }
    LaunchedEffect(pick, id) { cals = PhoneCal.writable(ctx) }; val mine = cals.firstOrNull { it.id == id }
    fun sync() = vm.exec { val n = PhoneCal.push(ctx, bridgeItems(on, names)); LifaMessenger.banner(if (n < 0) "這本日曆現在寫不進去" else "放了 $n 件進「${mine?.name ?: "日曆"}」", "日曆橋", "calendar") }
    LifaCard { Text("日曆橋", style = MaterialTheme.typography.titleLarge, color = p.ink); Text("把開標、交件、上課寫進 Google 日曆裡獨立的一本，Muse 或其他助理從那裡讀。", style = MaterialTheme.typography.bodyMedium, color = p.ink2)
        if (id == 0L || mine == null) NookButton("挑一本日曆", { if (PhoneCal.canWrite(ctx)) pick = true else ask.launch(arrayOf(android.Manifest.permission.READ_CALENDAR, android.Manifest.permission.WRITE_CALENDAR)) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "calendar")
        else { TagChip("寫進「${mine.name}」・${mine.account}", icon = "check", accent = p.leaf, modifier = Modifier.padding(top = 10.dp)); FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { listOf("sale" to "開標結標", "case" to "交件日", "class" to "上課", "post" to "發文").forEach { (k, n) -> Chip(n, k in on, { Online.put(ctx, "bridgeon", (if (k in on) on - k else on + k).joinToString(",")) }) } }; ToggleRow("寫出案件的名字", names, { Online.put(ctx, "bridgename", if (it) "1" else "0") }, subtitle = "關著只寫「交件」「開標」", icon = "eye")
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("拿回來，不再寫", { vm.exec { PhoneCal.push(ctx, emptyList()); PhoneCal.setBridge(ctx, 0L) } }, Modifier.weight(1f), kind = ButtonKind.GHOST, small = true); NookButton("現在放一次", { sync() }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "refresh", small = true) } }
        Hint("只動自己放進去的那幾筆，你的其他行程一筆都不碰。", Modifier.padding(top = 8.dp)) }
    if (pick) TeaSheet({ pick = false }) { Text("寫進哪一本", style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("建議先在電腦的 Google 日曆新增一本，取名「Lifa」，等手機同步到就會出現在這裡。", Modifier.padding(vertical = 8.dp)); if (cals.isEmpty()) Hint("現在沒有可以寫的日曆。"); cals.sortedBy { if (it.name.contains("lifa", true)) 0 else 1 }.forEach { c -> ListRow(c.name, subtitle = c.account, icon = "calendar", onClick = { PhoneCal.setBridge(ctx, c.id); pick = false; SoundFx.play(Cue.CHECK) }) } }
}

/** 交接包：先看過，再複製或分享出去；回覆貼回來，一行變一件。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HandoffCard(vm: LifaViewModel) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; var open by remember { mutableStateOf(false) }; var back by remember { mutableStateOf(false) }
    LifaCard(accent = p.indigo) { Text("交接包", style = MaterialTheme.typography.titleLarge, color = p.ink); Text("把這週的工作和課整理成一頁，交給 Muse 或任何助理；它的回覆貼回來，就變成任務。", style = MaterialTheme.typography.bodyMedium, color = p.ink2); Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("包一份", { open = true }, Modifier.weight(1f), kind = ButtonKind.INDIGO, icon = "send", small = true); NookButton("貼回來", { back = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "tray", small = true) } }
    if (open) { var on by remember { mutableStateOf(Pack.entries.toSet()) }; var names by remember { mutableStateOf(false) }; var t by remember { mutableStateOf("") }; LaunchedEffect(on, names) { t = vm.repo.handoff(on, names) }
        TeaSheet({ open = false }) { Column(Modifier.heightIn(max = 660.dp).verticalScroll(rememberScrollState())) { Text("這些會交出去", style = MaterialTheme.typography.titleLarge, color = p.ink); FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { Pack.entries.forEach { k -> Chip(k.zh, k in on, { on = if (k in on) on - k else on + k }, icon = k.icon) } }; ToggleRow("寫出客戶和作品的名字", names, { names = it }, icon = "eye"); TeaField(t, { t = it }, "", Modifier.fillMaxWidth().padding(top = 8.dp), lines = 10); Hint("日記、身體、心情、安全屋和茶話不在裡面。想拿掉的字直接刪。", Modifier.padding(top = 6.dp)); Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("複製", { ShareOut.copy(ctx, t, "交接包") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "copy"); NookButton("分享出去", { ShareOut.text(ctx, t, "交接包") }, Modifier.weight(1f), kind = ButtonKind.INDIGO, icon = "send") } } } }
    if (back) { var t by remember { mutableStateOf("") }; val l = remember(t) { handback(t) }; var skip by remember(t) { mutableStateOf(setOf<Int>()) }
        TeaSheet({ back = false }) { Column(Modifier.heightIn(max = 660.dp).verticalScroll(rememberScrollState())) { Text("把回覆貼進來", style = MaterialTheme.typography.titleLarge, color = p.ink); TeaField(t, { t = it }, "一行一件的那種最好認", Modifier.fillMaxWidth().padding(top = 10.dp), lines = 5); l.forEachIndexed { i, x -> val y = i !in skip; Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(if (y) p.mix(p.leaf, .25f) else p.surface2).clickable { skip = if (y) skip + i else skip - i }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(if (y) "check" else "x", null, size = 20.dp); Text(x.title, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f).padding(horizontal = 10.dp)); Hint("${x.day.monthValue}/${x.day.dayOfMonth}") } }
            if (t.isNotBlank() && l.isEmpty()) Hint("沒有認出一行一件的清單。可以請它用「- 日期 事情」再回一次。", Modifier.padding(top = 8.dp)); val n = l.size - skip.size; NookButton(if (n > 0) "放進 $n 件" else "放進去", { val put = l.filterIndexed { i, _ -> i !in skip }; vm.exec { put.forEach { todoAdd(it.title, "check", it.day) } }; back = false; SoundFx.play(Cue.STAMP); LifaMessenger.banner("放好 ${put.size} 件了", "交接包", "check") }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "check", enabled = n > 0) } } }
}
