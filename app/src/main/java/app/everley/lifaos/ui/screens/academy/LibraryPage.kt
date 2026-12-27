// File: app/src/main/java/app/everley/lifaos/ui/screens/academy/LibraryPage.kt
package app.everley.lifaos.ui.screens.academy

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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 圖書館：公版書、課本、Podcast。按一下就下載，自己放上書架。 */
@Composable
internal fun LibraryPage(scope: AppScope, tabs: @Composable () -> Unit, go: (String) -> Unit) {
    val p = LifaTheme.colors; val c = LocalContext.current; var g by rememberSaveable { mutableStateOf("") }; val all = Academy.library; val groups = all.map { it.group to it.groupEn }.distinct(); val on = Online.on(c, Wire.LIBRARY); val now by Pod.now.collectAsStateWithLifecycle()
    ScreenList {
        item(key = "tabs") { tabs() }
        if (!on) item(key = "off") { LifaCard(accent = p.star) { Text("圖書館的連網是關著的", style = MaterialTheme.typography.titleMedium, color = p.ink); NookButton("打開", { Online.set(c, Wire.LIBRARY, true) }, Modifier.padding(top = 8.dp), kind = ButtonKind.LEAF, icon = "globe") } }
        now.ep?.let { item(key = "now") { PlayerCard() } }
        item(key = "g") { ChoiceChipRow(listOf(ChipOption("", cz("全部", "All"), "scroll")) + groups.map { ChipOption(it.first, cz(it.first, it.second)) }, g, { g = it }) }
        groups.filter { g.isBlank() || it.first == g }.forEach { (n, e) -> item(key = "h$n") { SectionHeader(cz(n, e)) }; all.filter { it.group == n }.forEach { s -> item(key = s.id) { if (s.kind == "pod") ListRow(s.title, subtitle = "${s.by}・${s.level}", icon = "ear", onClick = { SoundFx.play(Cue.OPEN); go("pod-${s.id}") }) else SourceRow(scope, s) } } }
        item(key = "src") { Hint(cz("書來自 Project Gutenberg（美國公版），課本來自 OpenStax（CC 授權，僅供個人非商業使用），節目的版權屬於各電台，下載只給自己離線聽。", "Books: Project Gutenberg (public domain in the US). Textbooks: OpenStax (Creative Commons, personal non-commercial use). Podcasts belong to their makers; downloads are for your own offline listening."), Modifier.padding(horizontal = 6.dp)) }
    }
}

/** 一份教材：下載、進度、打開。 */
@Composable
internal fun SourceRow(scope: AppScope, s: Academy.Source) {
    val vm = scope.vm; val p = LifaTheme.colors; val c = LocalContext.current; val parts by Fetch.part.collectAsStateWithLifecycle(); val part = parts[s.id]; val have = vm.recs(Rec.BOOKX).firstOrNull { it.d("src") == s.id }; val web = s.kind == "web"
    fun get() { if (!Online.on(c, Wire.LIBRARY)) { LifaMessenger.banner("圖書館的連網是關著的，到設定的「連網」打開", "圖書館", "globe"); return }; if (!Online.connected(c)) { LifaMessenger.banner("現在沒有網路，等一下再按", "圖書館", "globe"); return }; SoundFx.play(Cue.PAGE); Fetch.book(c, vm.repo, s) { _, t -> LifaMessenger.banner("《$t》放上書架了", "圖書館", "book") } }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.surface).clickable(role = Role.Button) { when { web -> Online.open(c, s.link); have != null -> scope.open("books/${have.refId}"); part == null || part == -2f -> get() } }.padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LifaIcon(if (web) "globe" else if (s.kind == "pdf") "scroll" else "book", null, size = 32.dp); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text(s.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("${s.by}・${s.level}" + if (part == -2f) "・沒下載成功，再按一次" else "") }
            if (part != null && part >= -1f) IconCircleButton("x", "停止下載", { Fetch.stop(s.id) }, size = 40.dp, background = p.surface2) else LifaIcon(if (web) "chev" else if (have != null) "check" else "download", if (have != null) "已在書架" else "下載", size = 22.dp, tint = if (have != null) p.leaf else p.ink2)
        }
        if (part != null && part >= -1f) { if (part >= 0f) LifaProgressBar(part, Modifier.padding(top = 10.dp), color = p.leaf) ; Hint(if (part >= 0f) "${(part * 100).toInt()}%" else "下載中…", Modifier.padding(top = 4.dp)) }
    }
}

/** 一個節目的集數 */
@Composable
internal fun PodPage(vm: LifaViewModel, id: String, onBack: () -> Unit) {
    val p = LifaTheme.colors; val c = LocalContext.current; val co = rememberCoroutineScope(); val s = Academy.library.firstOrNull { it.id == id } ?: return onBack(); var l by remember { mutableStateOf<List<Episode>?>(null) }; var fail by remember { mutableStateOf(false) }; var again by remember { mutableStateOf(0) }; val now by Pod.now.collectAsStateWithLifecycle(); val parts by Fetch.part.collectAsStateWithLifecycle(); val heard = vm.recs("ac_pod"); var tick by remember { mutableStateOf(0) }
    LaunchedEffect(again) { fail = false; if (Online.on(c, Wire.LIBRARY)) { l = Pod.load(s.url); fail = l == null } else fail = true }
    ScreenList {
        item(key = "h") { BackHead(s.title, onBack) }; item(key = "how") { LifaCard { Text(cz("怎麼聽", "How to listen"), style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(cz("先聽一次不停。第二次聽到不懂就倒退五秒，用 A–B 重複那一段。聽完寫三句大意。", "Once through without stopping. Then go back five seconds whenever you lose it, and loop A–B. Finish with a three-sentence summary."), style = MaterialTheme.typography.bodyMedium, color = p.ink) } }
        if (now.ep != null) item(key = "now") { PlayerCard() }
        if (l == null && !fail) item(key = "wait") { Hint("讀取節目單…", Modifier.padding(16.dp)) }
        if (fail) item(key = "fail") { EmptyState("節目單讀不到。看一下網路，再試一次。", icon = "ear", action = { NookButton("再試一次", { again++ }, icon = "refresh") }) }
        l.orEmpty().forEach { e -> item(key = e.id) { var open by remember { mutableStateOf(false) }; val got = remember(tick, parts[e.id]) { Pod.has(c, e.id) }; val on = now.ep?.id == e.id; val did = heard.firstOrNull { it.id == "ap_${e.id}" }; var note by rememberDraft("pod:${e.id}")
            LifaCard(accent = if (on) p.star else null, onClick = { open = !open }) {
                Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton(if (on && now.playing) "pause" else "play", "播放", { if (on) Pod.toggle(c) else Pod.play(c, e) }, background = p.mix(p.star, 0.5f)); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(e.title, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(e.day + (if (e.sec > 0) "・${e.sec / 60} 分鐘" else "") + (if (did != null) "・聽過了" else "")) }
                    val part = parts[e.id]; if (part != null && part >= -1f) Text(if (part >= 0) "${(part * 100).toInt()}%" else "…", style = MaterialTheme.typography.labelLarge, color = p.ink2) else IconCircleButton(if (got) "check" else "download", if (got) "已下載，再按一次刪掉" else "下載", { if (got) { Pod.file(c, e.id).delete(); tick++ } else co.launch { Fetch.toFile(e.id, e.url, Pod.file(c, e.id)); if (Fetch.part.value[e.id] != -2f) Fetch.stop(e.id); tick++ } }, size = 40.dp, background = p.surface2) }
                if (open) { if (e.note.isNotBlank()) Text(e.note, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(top = 8.dp)); if (did != null) Text(did.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 8.dp)) else { TeaField(note, { note = it }, cz("聽完寫三句大意", "Three sentences on what you heard"), Modifier.fillMaxWidth().padding(top = 10.dp), lines = 3, background = LifaTheme.colors.surface2); NookButton(cz("聽完了", "Finished"), { vm.save(RecordEntity("ap_${e.id}", "ac_pod", e.title, note.trim(), tag = s.id, num = e.sec.toDouble(), at = TimeUtil.nowIso())); Drafts.clear("pod:${e.id}"); vm.act(s.title, "ear") { practiceSkill("sk_lang", 20) } }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.LEAF, icon = "check") } }
            } } }
    }
}

/** 播放器：倒退五秒、快進、速度、A–B 重複 */
@Composable
internal fun PlayerCard() {
    val p = LifaTheme.colors; val c = LocalContext.current; val now by Pod.now.collectAsStateWithLifecycle(); val t = rememberNow(now.playing, 400); val loop by Pod.loop.collectAsStateWithLifecycle(); val e = now.ep ?: return; val len = Pod.length(); val at = remember(t, now.playing) { Pod.position() }; var sp by remember { mutableStateOf(Pod.speed) }
    LifaCard(accent = p.star) {
        Text(e.title, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis); Hint(if (now.fail) "播不出來，可能是這一集的連結壞了" else if (!now.ready) "連線中…" else e.show)
        if (len > 0) { LifaSlider(at / len.toFloat(), { v -> Pod.seek((v * len).toInt()) }, p.star, "播放位置", Modifier.padding(top = 6.dp)); Row { Hint(TimeUtil.mmss(at.toLong())); Spacer(Modifier.weight(1f)); Hint(TimeUtil.mmss(len.toLong())) } }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            NookButton("−5 秒", { Pod.seek(Pod.position() - 5000) }, kind = ButtonKind.SOFT, small = true); IconCircleButton(if (now.playing) "pause" else "play", if (now.playing) "暫停" else "播放", { Pod.toggle(c) }, size = 60.dp, background = p.mix(p.star, 0.7f)); NookButton("+15 秒", { Pod.seek(Pod.position() + 15000) }, kind = ButtonKind.SOFT, small = true)
        }
        Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { Chip(when { loop.first < 0 -> "A–B 重複"; loop.second < 0 -> "再按一次設 B"; else -> "重複中，按一下取消" }, loop.first >= 0, { Pod.mark() }, icon = "refresh"); listOf(0.7f, 0.85f, 1f, 1.2f).forEach { v -> Chip("${v}×", sp == v, { sp = v; Pod.speed(v) }) }; Chip("關掉", false, { Pod.stop(c) }, icon = "x") }
    }
}
