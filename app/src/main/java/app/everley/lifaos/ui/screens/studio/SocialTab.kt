// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/SocialTab.kt
package app.everley.lifaos.ui.screens.studio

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

/** 貼文數據上面那張：抓一次、什麼有效。 */
@Composable
internal fun SocialTop(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors; val ctx = LocalContext.current; Meta.watch(); val on = Meta.Place.entries.filter { Meta.ready(ctx, it) }; var busy by remember { mutableStateOf(false) }; var say by remember { mutableStateOf("") }; var by by rememberSaveable { mutableStateOf("kind") }; val posts = vm.recs(St.POST); val jobs = vm.rows("bounties") { it.bountyDao().observeAll() }; val ex = vm.recs(Rec.COMMX); val l = remember(by, posts, jobs, ex) { whatWorks(by, posts, jobs, ex) }
    fun sync() { busy = true; vm.exec { say = socialSync(ctx); Online.put(ctx, "metasync", TimeUtil.nowIso()); busy = false } }
    LaunchedEffect(on.size) { if (on.isNotEmpty() && Online.connected(ctx) && TimeUtil.parse(Online.text(ctx, "metasync"))?.isAfter(java.time.Instant.now().minusSeconds(6 * 3600)) != true) sync() }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LifaCard(accent = if (on.isEmpty()) null else p.leaf) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(if (on.isEmpty()) "數字可以自己進來" else "連著 ${on.joinToString("、") { it.zh }}", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(if (busy) "正在抓……" else say.ifBlank { if (on.isEmpty()) "連上 Threads 或 Instagram，就不用手動填" else Online.text(ctx, "metasync").let { if (it.isBlank()) "還沒抓過" else "上次 ${TimeUtil.friendly(it)}" } }) }; NookButton(if (on.isEmpty()) "去連接" else "抓一次", { if (on.isEmpty()) scope.open("settings/links") else if (!busy) sync() }, kind = if (on.isEmpty()) ButtonKind.SOFT else ButtonKind.LEAF, icon = if (on.isEmpty()) "globe" else "refresh", small = true, enabled = !busy) } }
        if (l.sumOf { it.n } >= 3) LifaCard { Text("什麼有效", style = MaterialTheme.typography.titleLarge, color = p.ink); SegTabs(listOf(ChipOption("kind", "類型"), ChipOption("hour", "時段"), ChipOption("place", "平台")), by, { by = it }, Modifier.padding(top = 8.dp)); Row(Modifier.fillMaxWidth().padding(top = 10.dp)) { Spacer(Modifier.weight(1f)); listOf("觸及／瀏覽", "詢問", "收款").forEach { Text(it, style = MaterialTheme.typography.labelMedium, color = p.ink2, textAlign = TextAlign.End, modifier = Modifier.width(72.dp)) } }
            l.take(6).forEachIndexed { i, x -> Row(Modifier.fillMaxWidth().padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically) { Text(x.name, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("　${x.n} 則", Modifier.weight(1f)); Text(if(x.reach.isFinite())"%.0f".format(x.reach) else "未記", style = MaterialTheme.typography.bodyLarge, color = p.ink, textAlign = TextAlign.End, modifier = Modifier.width(72.dp)); Text("%.1f".format(x.asks), style = MaterialTheme.typography.bodyLarge, color = p.ink, textAlign = TextAlign.End, modifier = Modifier.width(72.dp)); Text(if (x.money > 0) GameMath.formatNt(x.money.toLong()) else "—", style = MaterialTheme.typography.titleSmall, color = if (i == 0 && x.money > 0) p.inkOf(p.leaf) else p.ink, textAlign = TextAlign.End, modifier = Modifier.width(72.dp)) } }
            Hint("只計已取得的觸及或瀏覽；各平台統計口徑可能不同。收款只計已收款或結案的委託。", Modifier.padding(top = 10.dp)) }
    }
}

/** 待回清單：留言和詢問收成一列，套一句就能回，也能直接變成案子。 */
@Composable
internal fun ReplyTab(scope: AppScope, tabs: @Composable () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val all = vm.recs(REPLY).sortedByDescending { it.at }; val l = all.filter { it.state.isBlank() }; val posts = vm.recs(St.POST); var open by remember { mutableStateOf<RecordEntity?>(null) }
    ScreenList { item(key = "tabs") { tabs() }; item(key = "top") { SocialTop(scope) }
        if (l.isEmpty()) item(key = "no") { EmptyState("沒有等你回的。慢慢來，隔一天再回也沒關係。", icon = "chat") } else item(key = "h") { SectionHeader("還沒回的 ${l.size}") }
        l.take(60).forEach { r -> item(key = r.id) { LifaCard(onClick = { open = r }) { Row { Text("@${r.title}", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); Hint(TimeUtil.friendly(r.at)) }; Text(r.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp)); Hint((Meta.Place.entries.firstOrNull { it.key == r.tag }?.zh ?: "") + (posts.firstOrNull { it.id == r.d("post") }?.let { "・${it.title}" } ?: ""), Modifier.padding(top = 4.dp)); if (ASKING.containsMatchIn(r.body)) TagChip("看起來在問委託", icon = "seal", accent = p.star, modifier = Modifier.padding(top = 6.dp)) } } }
        val done = all.filter { it.state == "done" }; if (done.isNotEmpty()) { item(key = "dh") { SectionHeader("回過的") }; done.take(10).forEach { r -> item(key = r.id) { ListRow("@${r.title}", subtitle = r.d("said").ifBlank { r.body }, icon = "check") } } } }
    open?.let { r -> ReplySheet(vm, r) { open = null } }
}
private val ASKING = Regex("委託|多少|價|怎麼買|還有嗎|想要|接案|可以約|報價|commission|price|how much|open", RegexOption.IGNORE_CASE)
private val QUICK = listOf("謝謝你喜歡！" to "謝謝你喜歡牠！畫的時候我也很開心 🫶", "想委託" to "謝謝你的詢問！可以私訊跟我說想要的角色和大概的用途嗎？我會把價格和時間整理給你。", "還有嗎" to "還在喔！想帶牠回家的話，在這裡留言或私訊我都可以。", "已經有家了" to "這一隻已經找到家了，謝謝你！下一批開標前會先發預告。")
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReplySheet(vm: LifaViewModel, r: RecordEntity, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; var t by remember { mutableStateOf("") }; var why by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }; val w = Meta.Place.entries.firstOrNull { it.key == r.tag } ?: Meta.Place.THREADS
    TeaSheet(onClose) { Text("@${r.title}", style = MaterialTheme.typography.titleLarge, color = p.ink); Text(r.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(vertical = 8.dp)); FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { QUICK.forEach { (n, s) -> Chip(n, t == s, { t = s }) } }; TeaField(t, { t = it.take(500) }, "回一句", Modifier.fillMaxWidth().padding(top = 10.dp), lines = 3); if (why.isNotBlank()) Text(why, style = MaterialTheme.typography.bodyMedium, color = p.inkOf(p.coral), modifier = Modifier.padding(top = 6.dp))
        NookButton(if (busy) "送出中……" else "回到 ${w.zh}", { busy = true; vm.exec { val o = Meta.answer(ctx, w, r.refId, t.trim()); busy = false; if (o.v != null) { save(r.copy(state = "done", updatedAt = TimeUtil.nowIso()).with("said" to t.trim())); SoundFx.play(Cue.MSG_IN); onClose() } else why = o.why } }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "send", enabled = t.isNotBlank() && !busy && Meta.ready(ctx, w))
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("變成案子", { vm.exec { replyToCase(r.id) }; LifaMessenger.banner("放進案件的「詢問」了", "工作室", "pin"); onClose() }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "seal", small = true); NookButton("不用回", { vm.save(r.copy(state = "skip", updatedAt = TimeUtil.nowIso())); onClose() }, Modifier.weight(1f), kind = ButtonKind.GHOST, small = true) } }
}
