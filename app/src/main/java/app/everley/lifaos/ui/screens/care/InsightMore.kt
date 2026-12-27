// File: app/src/main/java/app/everley/lifaos/ui/screens/care/InsightMore.kt
package app.everley.lifaos.ui.screens.care

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.Insight2
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.net.Gem
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.i18n.Text
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.util.TimeUtil

/** 打字問：手機自己算；聽不懂的、想聽長一點的，才輪到 Gemini（要你開、要你看過）。 */
@Composable
internal fun AskBox(scope: AppScope) {
    val vm = scope.vm; val p = LifaTheme.colors; val ctx = LocalContext.current; var q by rememberSaveable { mutableStateOf("") }; var a by remember { mutableStateOf<AskBook.Answer?>(null) }; var gem by remember { mutableStateOf<Pair<String, String>?>(null) }
    fun ask(s: String) { q = s; SoundFx.play(Cue.SAVE); vm.exec { a = askFree(s) } }
    LifaCard(accent = p.indigo) {
        TeaField(q, { q = it }, "例如：上個月哪種設計賣最好", Modifier.fillMaxWidth(), onSend = { if (q.isNotBlank()) ask(q) })
        Row(Modifier.padding(top = 8.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { AskBook.HINTS.forEach { h -> Chip(h, false, { ask(h) }) } }
        a?.let { x ->
            Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.surface).padding(16.dp)) {
                Text(x.title, style = MaterialTheme.typography.titleLarge, color = p.ink); x.lines.filter { it.isNotBlank() }.forEach { Text(it, style = MaterialTheme.typography.bodyLarge, color = p.ink2, modifier = Modifier.padding(top = 4.dp)) }
                if (x.bars.size > 1) BarChart(x.bars.map { BarDatum(it.first, it.second) }, Modifier.padding(top = 12.dp), color = p.indigo, height = 120.dp)
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { Hint(if (x.based.isBlank()) "" else "根據${x.based}", Modifier.weight(1f)); if (x.route.isNotBlank()) NookButton("去看看", { scope.open(x.route) }, kind = ButtonKind.GHOST, icon = "chev", small = true); if (Gem.ready(ctx) && x.based.isNotBlank()) NookButton("說給我聽", { gem = "insight" to (listOf(x.title) + x.lines + x.bars.map { "${it.first}：${"%.0f".format(it.second)}" }).joinToString("\n") }, kind = ButtonKind.SOFT, icon = "sparkle", small = true) }
            }
        }
    }
    gem?.let { (k, t) -> GemSheet(vm, Gem.Kind.WORK, "用 Everley 的工作數字說明重點，指出一件可以先試的事。", t) { gem = null } }
}

/** 跟平常的你比、預測、一週實驗。 */
internal fun androidx.compose.foundation.lazy.LazyListScope.aheadCards(scope: AppScope, a: Ahead, refresh: () -> Unit) {
    val vm = scope.vm
    if (a.shift != null) item(key = "shift") { val p = LifaTheme.colors; LifaCard(accent = p.sakura) { Row { LifaIcon("heart", null, size = 30.dp); Text(a.shift, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 12.dp)) }; NookButton("排成一頁給醫師", { scope.open("weekly") }, Modifier.padding(top = 10.dp), kind = ButtonKind.STAR, icon = "scroll", small = true) } }
    if (a.guess.isNotEmpty()) { item(key = "gh") { SectionHeader("接下來大概會怎樣") }
        a.guess.forEach { g -> item(key = "g_" + g.title) { val p = LifaTheme.colors; var done by remember { mutableStateOf("") }
            LifaCard { Text(g.title, style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(g.big, style = MaterialTheme.typography.headlineSmall, color = p.ink); Text(g.range, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 2.dp)); Hint("根據${g.base}。會猜錯，當參考就好。", Modifier.padding(top = 4.dp))
                if (done.isNotBlank()) Hint(done, Modifier.padding(top = 8.dp)) else if (g.act.isNotBlank()) NookButton(g.label, { if (g.act == "due") scope.open("bounty") else { SoundFx.play(Cue.STAMP); vm.exec { done = guessDo(g.act); refresh() }; vm.reschedule() } }, Modifier.padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "check", small = true) } } } }
    if (a.drift.isNotEmpty()) { item(key = "dh") { SectionHeader("跟平常的你比") }
        item(key = "drift") { val p = LifaTheme.colors; LifaCard { a.drift.forEach { d -> val big = kotlin.math.abs(d.z) >= 1.5; Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(36.dp).clip(CircleShape).background(if (big) p.mix(p.star, 0.4f) else p.surface2), contentAlignment = Alignment.Center) { LifaIcon(d.icon, null, size = 22.dp) }; Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(d.name, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("平常 ${d.say(d.usual)}") }; Column(horizontalAlignment = Alignment.End) { Text(d.say(d.now), style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(if (big) (if (d.up) "比平常多" else "比平常少") else "差不多") } } }; Hint("最近三天，跟你自己前三十天比。只跟自己比，不跟別人比。", Modifier.padding(top = 8.dp)) } } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TrialCard(vm: LifaViewModel, b: Now1) {
    val p = LifaTheme.colors; val all = vm.recs(TRIAL); val r = all.filter { it.state.isBlank() }.maxByOrNull { it.at }; val today = TimeUtil.nightDay(); var pick by remember { mutableStateOf(false) }
    LifaCard {
        Text("一週實驗", style = MaterialTheme.typography.titleLarge, color = p.ink)
        if (r == null) { Text("挑一件小事連續試七天，七天後看看有沒有差。", style = MaterialTheme.typography.bodyMedium, color = p.ink2); if (!pick) NookButton("挑一件來試", { pick = true }, Modifier.padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "bulb", small = true) else FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Insight2.TRIALS.forEach { t -> Chip(t.name, false, { pick = false; SoundFx.play(Cue.STAMP); vm.exec { trialStart(t.key) } }, icon = t.icon) } }
            all.filter { it.state == "done" }.maxByOrNull { it.at }?.let { x -> Hint("上一次「${x.title}」：${x.body}", Modifier.padding(top = 10.dp)) } }
        else { val from = runCatching { java.time.LocalDate.parse(r.d("from")) }.getOrDefault(today); val t = Insight2.TRIALS.firstOrNull { it.key == r.tag }; val hand = r.d("days").split(',').filter { it.isNotBlank() }.mapNotNull { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }.toSet(); val auto = b.looks.filter { t?.act?.isNotBlank() == true && it.day >= from && it.has(t.act) && t.act != "SLEEP" }.map { it.day }.toSet(); val did = hand + auto; val n = java.time.temporal.ChronoUnit.DAYS.between(from, today).toInt()
            Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 4.dp))
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { (0..6).forEach { i -> val d = from.plusDays(i.toLong()); val ok = d in did; Box(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(14.dp)).background(if (ok) p.mix(p.leaf, 0.5f) else if (d == today) p.mix(p.star, 0.35f) else p.surface2), contentAlignment = Alignment.Center) { if (ok) LifaIcon("check", null, size = 18.dp) else Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = p.ink3) } } }
            if (n < 7) NookButton(if (today in hand) "今天先不算" else if (today in did) "今天有做，已經算進去了" else "今天做了", { SoundFx.play(Cue.CHECK); vm.exec { trialTick(r.id) } }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = if (today in did) ButtonKind.SOFT else ButtonKind.LEAF, icon = "check", small = true)
            else { val l = remember(b.looks, did) { Insight2.trial(b.looks, from, did) }; l.forEach { Text("・$it", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp)) }; Hint("一週很短，剛好碰巧也有可能。喜歡就留著，不用看數字。", Modifier.padding(top = 6.dp)); NookButton("收進紀錄", { vm.save(r.copy(state = "done", body = l.first(), updatedAt = TimeUtil.nowIso())) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.LEAF, small = true) } }
    }
}

/** Gemini：金鑰、哪幾種可以送、用量、每月上限、一鍵關掉。 */
@Composable
internal fun GemCard(vm: LifaViewModel) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; Gem.watch(); val on = Gem.on(ctx); val hasKey = app.everley.lifaos.net.Professor.key(ctx).isNotBlank(); var cap by remember { mutableStateOf(false) }
    LifaCard {
        ToggleRow("Gemini 模式", on, { Gem.set(ctx, "on", if (it) "1" else "0") }, subtitle = if (hasKey) "只在你按的時候送出，送之前先給你看" else "先到學院的教授辦公室放金鑰", icon = "sparkle")
        if (on) {
            Text("可以送出的", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 8.dp)); Gem.Kind.entries.forEach { k -> ToggleRow(k.zh, Gem.allows(ctx, k), { v -> Gem.set(ctx, "k_${k.name}", if (v) "1" else "0") }, subtitle = k.note, icon = k.icon) }
            Hint("心情、身體、日記、安全屋和茶話，免費和付費金鑰都不送。", Modifier.padding(top = 4.dp))
            Text("金鑰是哪一種", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 10.dp)); SegTabs(listOf(ChipOption("free", "免費"), ChipOption("paid", "付費")), if (Gem.paid(ctx)) "paid" else "free", { Gem.set(ctx, "paid", if (it == "paid") "1" else "0") }, Modifier.padding(top = 6.dp))
            Hint(if (Gem.paid(ctx)) "付費的內容不會拿去改進產品，只短期留存查濫用。" else "免費的內容 Google 可以拿去改進產品，也可能有人工審閱。所以工作數字會先拿掉名字。", Modifier.padding(top = 4.dp))
            val u = Gem.usage(ctx); Text("這個月", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 10.dp)); LifaProgressBar((u.first / Gem.cap(ctx).toFloat()).coerceIn(0f, 1f), Modifier.padding(top = 6.dp), color = p.indigo); Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) { Hint("用了 ${u.first} 次，大約 ${u.second / 1000} 千 token。上限 ${Gem.cap(ctx)} 次", Modifier.weight(1f)); NookButton("改上限", { cap = true }, kind = ButtonKind.GHOST, small = true) }
        }
    }
    if (cap) CrudSheet("每月最多幾次", listOf(FieldSpec.Number("n", "次數", min = 5.0, max = 3000.0)), mapOf("n" to Gem.cap(ctx)), { cap = false }, { v -> Gem.set(ctx, "cap", "${v.num("n").toInt()}"); null }, icon = "sliders", isNew = false)
}

/** 送出之前先攤開給你看；回來的標明是 AI 寫的。 */
@Composable
fun GemSheet(vm: LifaViewModel, kind: Gem.Kind, ask: String, body: String, onUse: ((String) -> Unit)? = null, onClose: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; var text by remember { mutableStateOf(if (Gem.paid(ctx)) body else Gem.clean(body)) }; var out by remember { mutableStateOf("") }; var why by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }; val ok = Gem.ready(ctx) && Gem.allows(ctx, kind)
    TeaSheet(onClose) { Column(Modifier.heightIn(max = 620.dp).verticalScroll(rememberScrollState())) {
        Text(if (out.isBlank()) "這些會送給 Gemini" else "Gemini 說", style = MaterialTheme.typography.titleLarge, color = p.ink)
        if (out.isBlank()) { Hint("$ask\n不想給的字可以直接刪掉。", Modifier.padding(vertical = 8.dp)); TeaField(text, { text = it }, "", Modifier.fillMaxWidth(), lines = 6); if (why.isNotBlank()) Hint(why, Modifier.padding(top = 8.dp))
            if (!ok) Hint("還沒打開：到洞察最下面的「Gemini 模式」，打開「${kind.zh}」。", Modifier.padding(top = 8.dp))
            NookButton(if (busy) "等一下……" else "送出", { busy = true; vm.exec { val r = Gem.ask(ctx, kind, ask, text); busy = false; if (r.ok) { out = r.text; SoundFx.play(Cue.SAVE) } else why = r.why } }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.INDIGO, icon = "send", enabled = ok && !busy && text.isNotBlank()) }
        else { TagChip("AI 寫的，數字以 App 為準", Modifier.padding(vertical = 8.dp), icon = "sparkle", accent = p.indigo); androidx.compose.foundation.text.selection.SelectionContainer { androidx.compose.material3.Text(out, style = MaterialTheme.typography.bodyLarge, color = p.ink) }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("複製", { ShareOut.copy(ctx, out, "Gemini") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "copy", small = true); if (onUse != null) NookButton("用這個", { onUse(out); onClose() }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check", small = true) } }
    } }
}
