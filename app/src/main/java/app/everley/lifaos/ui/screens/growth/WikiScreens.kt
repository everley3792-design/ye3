// File: app/src/main/java/app/everley/lifaos/ui/screens/growth/WikiScreens.kt
package app.everley.lifaos.ui.screens.growth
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
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import java.time.LocalDate

/** 大百科：五大冊，每一頁都有真的、傳說、魔法、我的四面。 */
@Composable
internal fun WikiPage(scope: AppScope, tabs: @Composable () -> Unit, start: String) {
    val vm = scope.vm; var at by rememberSaveable(start) { mutableStateOf(listOf(start).filter { it.isNotBlank() }) }; val cur = at.lastOrNull().orEmpty(); fun go(r: String) { SoundFx.play(Cue.PAGE); at = at + r }; val back = { at = at.dropLast(1) }
    if (cur.isNotBlank()) androidx.activity.compose.BackHandler { back() }
    when { cur.startsWith("w:") -> Wiki.page(cur.drop(2))?.let { p -> Entry(vm, scope, p, at.filter { it.startsWith("w:") }.map { it.drop(2) }, back, { n -> at = at.dropLastWhile { it != "w:$n" } }) { go("w:$it") } } ?: Home(vm, tabs, ::go)
        cur.startsWith("v:") -> VolPage(vm, Wiki.vols.first { it.id == cur.drop(2) }, back) { go("w:$it") }; cur == "game" -> GuessPage(vm, back) { go("w:$it") }; cur == "mix" -> MixPage(vm, back) { go("w:$it") }; cur == "walk" -> WalkPage(vm, back); cur == "herbs" -> HerbPage(vm, back) { go("w:$it") }; cur == "table" -> TablePage(vm, back) { go("w:$it") }; cur == "notes" -> NaturePage(vm, back); else -> Home(vm, tabs, ::go) }
}
@Composable private fun Top(t: String, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) { Row(verticalAlignment = Alignment.CenterVertically) { IconCircleButton("back", "回上一頁", onBack, size = 46.dp); Text(t, style = MaterialTheme.typography.headlineSmall, color = LifaTheme.colors.ink, modifier = Modifier.weight(1f).padding(start = 12.dp)); trailing() } }

@Composable
private fun Home(vm: LifaViewModel, tabs: @Composable () -> Unit, go: (String) -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); var q by rememberSaveable { mutableStateOf("") }; val mine = vm.recs(Wk.MINE); val read = remember(mine) { mine.map { it.title }.toSet() }; val today = Wiki.today(d); val herbs = vm.recs(Wk.HERB).filter { it.state != "over" }; val hits = remember(q) { Wiki.search(q) }
    ScreenList {
        item(key = "tabs") { tabs() }
        item(key = "q") { TeaField(q, { q = it }, "找動物、植物、神話、符號", Modifier.fillMaxWidth()) }
        if (q.isNotBlank()) { if (hits.isEmpty()) item(key = "no") { Hint("沒有找到。換一個短一點的字。", Modifier.padding(8.dp)) }; hits.forEach { x -> item(key = "h${x.name}") { Leaf(x, x.name in read) { go("w:${x.name}") } } } }
        else {
            if (today != null) item(key = "today") { LifaCard(accent = hexColor(today.vol.color), onClick = { go("w:${today.name}") }) { Hint("今天的一頁"); Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(today.icon, null, size = 52.dp); Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { Text(if (app.everley.lifaos.ui.i18n.Lang.en) today.en else today.name, style = MaterialTheme.typography.headlineSmall, color = p.ink); Text(if (app.everley.lifaos.ui.i18n.Lang.en) today.name else today.en, style = MaterialTheme.typography.bodyMedium, color = p.ink2) } }; Text(today.real, style = MaterialTheme.typography.bodyLarge, color = p.ink, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp)) } }
            item(key = "play") { val l = listOf(Triple("walk", "散步任務", "leaf"), Triple("game", "真的還是傳說", "chat"), Triple("mix", "三樣做一隻", "sparkle"), Triple("herbs", if (herbs.any { Wk.due(it, d) }) "花園要澆水" else "女巫的花園", "drop"), Triple("table", "季節桌", "flower"), Triple("notes", "自然筆記", "feather")); Column(verticalArrangement = Arrangement.spacedBy(9.dp)) { l.chunked(3).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) { row.forEach { (k, n, i) -> Column(Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(if (k == "herbs" && n.startsWith("花園")) p.mix(p.ice, 0.5f) else p.surface).clickable(role = Role.Button) { go(k) }.padding(vertical = 13.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) { LifaIcon(i, null, size = 30.dp); Text(n, style = MaterialTheme.typography.labelLarge, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 5.dp)) } } } } } }
            Wiki.vols.forEach { v -> item(key = v.id) { val l = Wiki.pages.filter { it.vol.id == v.id }; val n = l.count { it.name in read }; LifaCard(accent = hexColor(v.color), onClick = { go("v:${v.id}") }) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(54.dp, 66.dp).clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 18.dp, bottomEnd = 18.dp)).background(p.mix(hexColor(v.color), 0.55f)), contentAlignment = Alignment.Center) { LifaIcon(v.icon, null, size = 32.dp) }; Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { Text(v.zh, style = MaterialTheme.typography.titleLarge, color = p.ink); LifaProgressBar(if (l.isEmpty()) 0f else n / l.size.toFloat(), Modifier.padding(top = 6.dp), color = hexColor(v.color), height = 8.dp) }; Text("$n/${l.size}", style = MaterialTheme.typography.titleMedium, color = p.ink2, modifier = Modifier.padding(start = 10.dp)) } } } }
            item(key = "say") { Hint("真的、傳說、魔法一定分開寫。傳說可以盡情喜歡，事實就照事實。", Modifier.padding(horizontal = 8.dp)) }
        }
    }
}
@Composable private fun Leaf(x: Wiki.Page, read: Boolean, go: () -> Unit) { val p = LifaTheme.colors; Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.surface).clickable(role = Role.Button) { go() }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(46.dp).clip(RoundedCornerShape(16.dp)).background(p.mix(hexColor(x.vol.color), 0.3f)), contentAlignment = Alignment.Center) { LifaIcon(x.icon, null, size = 28.dp) }; Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(x.name, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(x.en + if (x.sci.isNotBlank()) "・${x.sci}" else "") }; if (x.danger) TagChip("有毒", icon = "skull", accent = p.coral); if (read) LifaIcon("check", "讀過", Modifier.padding(start = 6.dp), size = 18.dp, tint = p.leaf) } }

@Composable
private fun VolPage(vm: LifaViewModel, v: Wiki.Vol, onBack: () -> Unit, go: (String) -> Unit) {
    val mine = vm.recs(Wk.MINE); val read = remember(mine) { mine.map { it.title }.toSet() }; var f by rememberSaveable { mutableStateOf("") }; val all = remember(v.id) { Wiki.pages.filter { it.vol.id == v.id } }; val got = mine.filter { it.state == "mine" }.map { it.title }.toSet()
    val opts = listOf(ChipOption("", "全部"), ChipOption("new", "還沒讀"), ChipOption("mine", "收進來的")) + when (v.id) { "plant" -> listOf(ChipOption("bad", "有毒的"), ChipOption("cat", "對貓沒有毒")); "beast", "god" -> all.map { it.sci }.groupingBy { it }.eachCount().filter { it.value >= 3 }.keys.map { ChipOption("s:$it", it) }; else -> emptyList() }
    val l = all.filter { x -> when { f == "new" -> x.name !in read; f == "mine" -> x.name in got; f == "bad" -> x.danger || 'P' in x.flag; f == "cat" -> 'N' in x.flag; f.startsWith("s:") -> x.sci == f.drop(2); else -> true } }
    ScreenList { item(key = "h") { Top(v.zh, onBack) { Hint("${all.count { it.name in read }}/${all.size}") } }; item(key = "f") { ChoiceChipRow(opts, f, { f = it }) }; if (l.isEmpty()) item(key = "no") { EmptyState("這裡還沒有。", icon = v.icon) }; l.forEach { x -> item(key = x.name) { Leaf(x, x.name in read) { go(x.name) } } } }
}

/** 一頁：四面分開寫。 */
@Composable
private fun Entry(vm: LifaViewModel, scope: AppScope, x: Wiki.Page, trail: List<String>, onBack: () -> Unit, jump: (String) -> Unit, go: (String) -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val r = vm.recs(Wk.MINE).firstOrNull { it.id == Wk.id(x.name) } ?: RecordEntity(Wk.id(x.name), Wk.MINE, x.name, state = "read", at = TimeUtil.nowIso()); val note = rememberDraft("wk:${x.name}", r.body); val c = hexColor(x.vol.color)
    LaunchedEffect(x.name) { vm.exec { wikiRead(x.name) } }; val shot = rememberPhotoPick(1.33f) { u -> vm.save(r.copy(images = listOf(u) + r.images, state = "mine", updatedAt = TimeUtil.nowIso())); SoundFx.play(Cue.STAMP) }; val links = remember(x.name) { Wiki.links(x) }; val ls = androidx.compose.foundation.lazy.rememberLazyListState(); LaunchedEffect(x.name) { ls.scrollToItem(0) }
    ScreenList(state = ls) {
        item(key = "h") { Top(x.name, onBack) { SayButton(x.en, 42.dp) } }
        if (trail.size > 1) item(key = "tr") { Row(Modifier.sideScroll(), verticalAlignment = Alignment.CenterVertically) { trail.takeLast(8).forEachIndexed { i, n -> if (i > 0) LifaIcon("chev", null, Modifier.padding(horizontal = 4.dp), size = 14.dp); Text(n, style = MaterialTheme.typography.labelLarge, color = if (n == x.name) p.ink else p.ink2, modifier = Modifier.clip(CircleShape).background(if (n == x.name) p.mix(c, 0.35f) else p.surface).clickable(role = Role.Button) { jump(n) }.padding(horizontal = 12.dp, vertical = 6.dp)) } } }
        item(key = "id") { Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.mix(c, 0.24f)).padding(18.dp), verticalAlignment = Alignment.CenterVertically) { if (r.images.isNotEmpty()) Pic(r.images.first(), Modifier.size(84.dp).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button) { Viewer.show(r.images, 0) }, edge = 300) else LifaIcon(x.icon, null, size = 64.dp); Spacer(Modifier.width(16.dp)); Column(Modifier.weight(1f)) { HoldText(x.en, style = MaterialTheme.typography.titleLarge, from = "大百科"); Text(x.sci, style = MaterialTheme.typography.bodyMedium.copy(fontStyle = if (x.vol.id in setOf("animal", "plant")) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal), color = p.ink2) } } }
        if (x.danger || x.vol.id == "plant") item(key = "safe") { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(if (x.danger) p.mix(p.coral, 0.28f) else p.surface).padding(16.dp)) { if (x.danger) Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon("skull", null, size = 26.dp); Text("有毒，只看不碰，也不要吃", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(start = 10.dp)) }; if (x.cat.isNotBlank()) { Row(Modifier.padding(top = if (x.danger) 10.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("cat", null, size = 24.dp); Text(x.cat, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp)) }; Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("rabbit", null, size = 24.dp); Text(if (x.danger || 'P' in x.flag) "兔子也不要給" else "兔子：不確定，先別給", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp)) } } } }
        listOf(Triple(x.vol.real, x.real, "eye"), Triple("傳說", x.tale, "scroll"), Triple("魔法", x.magic, "moon")).filter { it.second.isNotBlank() }.forEachIndexed { i, (t, s, ic) -> item(key = "f$i$t") { val bg = listOf(p.surface, p.mix(p.star, 0.20f), p.mix(hexColor("#9B7FD4"), 0.18f))[when (t) { "傳說" -> 1; "魔法" -> 2; else -> 0 }]; Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(bg).padding(18.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(ic, null, size = 22.dp); Text(t, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(start = 8.dp)) }; HoldText(s, Modifier.padding(top = 8.dp), MaterialTheme.typography.titleMedium.copy(lineHeight = androidx.compose.ui.unit.TextUnit(29f, androidx.compose.ui.unit.TextUnitType.Sp)), from = "大百科：${x.name}") } } }
        if (x.vol.id == "plant" || x.vol.id == "craft") if (x.magic.isNotBlank() && x.vol.id == "plant") item(key = "med") { Hint("這裡只講歷史和文化，不是藥方。", Modifier.padding(horizontal = 8.dp)) }
        if (links.isNotEmpty()) item(key = "ln") { Column { SectionHeader("連到"); FlowChips(links) { go(it) } } }
        item(key = "mine") { LifaCard(accent = p.leaf) { Text("我的", style = MaterialTheme.typography.titleLarge, color = p.ink); if (r.images.size > 1) Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { r.images.forEachIndexed { i, u -> Pic(u, Modifier.size(84.dp).clip(RoundedCornerShape(18.dp)).clickable(role = Role.Button) { Viewer.show(r.images, i) }, edge = 240) } }
            TeaField(note.value, { note.value = it }, "你看到的、想到的、想拿來設計什麼", Modifier.fillMaxWidth().padding(top = 10.dp), lines = 3, background = p.surface); Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { if (note.value != r.body) NookButton("記下來", { vm.save(r.copy(body = note.value.trim(), state = "mine", updatedAt = TimeUtil.nowIso()), x.name); Drafts.clear("wk:${x.name}") }, kind = ButtonKind.LEAF, icon = "check", small = true); NookButton("貼照片或速寫", { shot() }, kind = ButtonKind.SOFT, icon = "camera", small = true); NookButton("用牠設計一隻", { vm.save(OcIdeaEntity(TimeUtil.newId("oi"), "${x.name}變成的一隻", source = "wiki", note = "大百科：${x.name}\n" + listOf(x.real, x.tale, x.magic).filter { it.isNotBlank() }.joinToString("\n"), at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso()), "靈感匣"); SoundFx.play(Cue.STAMP) }, kind = ButtonKind.SOFT, icon = "bulb", small = true) } } }
        item(key = "out") { val u = java.net.URLEncoder.encode(if (x.vol.id in setOf("animal", "plant")) x.sci else x.en, "UTF-8"); Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { (when (x.vol.id) { "animal", "plant" -> listOf("看照片（iNaturalist）" to "https://www.inaturalist.org/search?q=$u") + if (x.vol.id == "plant") listOf("查毒性（ASPCA）" to "https://www.aspca.org/pet-care/animal-poison-control/toxic-and-non-toxic-plants") else emptyList(); "god" -> if (x.sci == "希臘") listOf("古代原文（Theoi）" to "https://www.theoi.com/") else emptyList(); "beast" -> if ("歐洲" in x.sci || "中世紀" in x.sci) listOf("手抄本（Medieval Bestiary）" to "https://bestiary.ca/") else emptyList(); else -> emptyList() } + listOf("維基百科" to "https://zh.wikipedia.org/w/index.php?search=" + java.net.URLEncoder.encode(x.name, "UTF-8"))).forEach { (n, l) -> NookButton(n, { Online.open(ctx, l) }, kind = ButtonKind.GHOST, icon = "globe", small = true) } } }
        item(key = "src") { Hint(when (x.vol.id) { "plant" -> "內文是重新寫的。對貓的毒性照 ASPCA 的清單，它沒有收兔子。"; "god" -> "內文是重新寫的。現在還有人信仰的神，用在作品裡之前先多了解一點。"; else -> "內文是重新寫的，想確認的話用上面的連結查。" }, Modifier.padding(horizontal = 8.dp)) }
    }
}
@OptIn(ExperimentalLayoutApi::class) @Composable private fun FlowChips(l: List<Wiki.Page>, go: (String) -> Unit) { FlowRow(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { l.forEach { x -> Chip(x.name, false, { go(x.name) }, icon = x.icon) } } }

/** 真的還是傳說：八句，每週一組。 */
@Composable
private fun GuessPage(vm: LifaViewModel, onBack: () -> Unit, go: (String) -> Unit) {
    val p = LifaTheme.colors; val w = TimeUtil.weekStart(TimeUtil.today()); var seed by rememberSaveable { mutableIntStateOf(w.toEpochDay().toInt()) }; val l = remember(seed) { Wiki.guesses(seed) }; var got by rememberSaveable(seed) { mutableStateOf(listOf<Boolean>()) }; val n = got.size; val ok = got.indices.count { got[it] == l[it].real }; val best = vm.recs(Wk.GAME).maxOfOrNull { it.num.toInt() }
    LaunchedEffect(n) { if (n == l.size && l.isNotEmpty()) vm.act("真的還是傳說", "chat") { database.recordDao().let { d -> val old = d.getById("wg_$w"); d.upsert(RecordEntity("wg_$w", Wk.GAME, num = maxOf(old?.num ?: 0.0, ok.toDouble()), num2 = l.size.toDouble(), at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso())); if (old == null) practiceSkill("sk_star", 12) else null } } }
    ScreenList {
        item(key = "h") { Top("真的還是傳說", onBack) }; item(key = "b") { LifaProgressBar(if (l.isEmpty()) 0f else n / l.size.toFloat(), color = p.star) }
        if (n < l.size) { val g = l[n]; item(key = "q$n") { LifaCard { Hint("${g.page.name}・${g.page.en}"); Text(g.line, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(vertical = 14.dp)); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { listOf(true to "真的", false to "傳說").forEach { (v, t) -> NookButton(t, { got = got + v; SoundFx.play(if (v == g.real) Cue.CHECK else Cue.POP) }, Modifier.weight(1f), kind = if (v) ButtonKind.LEAF else ButtonKind.LEAF, icon = if (v) "eye" else "scroll", big = true) } } } } }
        else item(key = "end") { LifaCard(accent = p.leaf) { Text("猜對 $ok／${l.size}", style = MaterialTheme.typography.headlineMedium, color = p.ink); Hint("最好 ${maxOf(best ?: 0, ok)}。猜錯的那幾頁最值得讀。"); NookButton("換一組", { seed = kotlin.random.Random.nextInt(1, 99_999) }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.SOFT, icon = "refresh") } }
        (n - 1 downTo 0).forEach { i -> val g = l[i]; item(key = "a$i") { val right = got[i] == g.real; LifaCard(accent = if (right) p.leaf else p.star, onClick = { go(g.page.name) }) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(if (right) "check" else "book", null, size = 22.dp); Text("這是${if (g.real) "真的" else "傳說"}", style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.weight(1f).padding(start = 8.dp)); Text(g.page.name, style = MaterialTheme.typography.labelLarge, color = p.ink2) }; Text(g.line, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 4.dp)) } } }
    }
}

/** 三樣做一隻：動物＋植物＋神話，設計成新的物種。 */
@Composable
private fun MixPage(vm: LifaViewModel, onBack: () -> Unit, go: (String) -> Unit) {
    val p = LifaTheme.colors
    fun roll(k: Int) = Wiki.pages.filter { it.vol.id in listOf(setOf("animal"), setOf("plant"), setOf("beast", "god", "craft"))[k] }.random().name
    var l by rememberSaveable { mutableStateOf(List(3) { roll(it) }) }; var lock by rememberSaveable { mutableStateOf(setOf<Int>()) }; var spin by remember { mutableIntStateOf(0) }; var t by rememberDraft("mix"); var hand by remember { mutableStateOf(false) }; val x = l.mapNotNull { Wiki.page(it) }; val name = l.joinToString("＋")
    val ask = listOf("牠最先讓人看到的是哪一樣？", "哪一個特徵是為了活下來才有的？", "牠怕什麼？", "牠住在哪裡，早上第一件事做什麼？", "如果只能用三個顏色，是哪三個？")[Math.floorMod(name.hashCode(), 5)]
    ScreenList {
        item(key = "h") { Top("三樣做一隻", onBack) }
        item(key = "three") { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { x.forEachIndexed { i, w -> val turn by animateFloatAsState(spin * 360f * if (i in lock) 0f else 1f, tween(480 + i * 120), label = "m$i"); Column(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(p.mix(hexColor(w.vol.color), if (i in lock) 0.5f else 0.25f)).clickable(role = Role.Button) { go(w.name) }.padding(vertical = 16.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) { LifaIcon(w.icon, null, Modifier.graphicsLayer { rotationY = turn }, size = 52.dp); Text(w.name, style = MaterialTheme.typography.titleMedium, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp)); Hint(w.vol.zh); IconCircleButton(if (i in lock) "lock" else "unlock", if (i in lock) "放開" else "留著這個", { lock = if (i in lock) lock - i else lock + i; SoundFx.play(Cue.TAP) }, size = 38.dp, background = p.surface) } } } }
        item(key = "go") { NookButton("再抽一次", { spin++; l = l.mapIndexed { i, n -> if (i in lock) n else roll(i) }; SoundFx.play(Cue.PAGE) }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "refresh", big = true) }
        x.forEach { w -> item(key = "c${w.name}") { LifaCard { Hint(w.name); Text(listOf(w.real, w.tale).first { it.isNotBlank() }, style = MaterialTheme.typography.bodyLarge, color = p.ink) } } }
        item(key = "a") { LifaCard(accent = p.star) { Text(ask, style = MaterialTheme.typography.titleLarge, color = p.ink); TeaField(t, { t = it }, "先寫三個字也可以", Modifier.fillMaxWidth().padding(top = 10.dp), lines = 3, background = p.surface); Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("放進靈感匣", { vm.save(OcIdeaEntity(TimeUtil.newId("oi"), name, source = "wiki", note = t.trim(), at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso()), "靈感匣"); Drafts.clear("mix"); t = ""; SoundFx.play(Cue.STAMP) }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "bulb"); NookButton("畫完當作業交", { hand = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "feather") } } }
    }
    if (hand) app.everley.lifaos.ui.screens.academy.HandIn(vm, name, "用「$name」設計一隻新的原創物種。$ask", "design-mix", "art") { hand = false }
}

/** 散步任務：一次一個，拍不拍照都可以。 */
@Composable
private fun WalkPage(vm: LifaViewModel, onBack: () -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); val done = vm.recs(Wk.WALK).sortedByDescending { it.at }; var k by rememberSaveable { mutableIntStateOf(d.dayOfYear) }; val sky = app.everley.lifaos.ui.screens.life.rememberSky(); val wet = app.everley.lifaos.data.content.Rain.wetOn(sky, d) && app.everley.lifaos.data.repository.Joins.on("rain_plan"); var inside by rememberSaveable(wet) { mutableStateOf(wet) }; val pool = if (inside) app.everley.lifaos.data.content.Rain.walks else Wiki.walks; val task = pool[Math.floorMod(k, pool.size)]; var pic by rememberSaveable { mutableStateOf("") }; var t by rememberDraft("walk"); val shot = rememberPhotoPick(1.33f) { pic = it }
    ScreenList {
        item(key = "h") { Top("散步任務", onBack) }
        item(key = "io") { SegTabs(listOf(ChipOption("out", "外面的", "leaf"), ChipOption("in", "室內的", "home")), if (inside) "in" else "out", { inside = it == "in" }) }; if (wet && inside) item(key = "wet") { Hint("今天會下雨，先換成在家也能做的。", Modifier.padding(horizontal = 8.dp)) }
        item(key = "t") { LifaCard(accent = p.leaf) { Text(task, style = MaterialTheme.typography.headlineSmall, color = p.ink); if (!inside) Hint("野外的東西只看只畫，不吃。", Modifier.padding(top = 4.dp)); if (pic.isNotBlank()) Pic(pic, Modifier.padding(top = 12.dp).fillMaxWidth().height(190.dp).clip(RoundedCornerShape(22.dp)), edge = 900); TeaField(t, { t = it }, "找到了什麼？可以寫「像是……」", Modifier.fillMaxWidth().padding(top = 12.dp), lines = 2, background = p.surface)
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("換一個", { k++; SoundFx.play(Cue.PAGE) }, Modifier.weight(0.8f), kind = ButtonKind.GHOST, icon = "refresh", small = true); NookButton("拍下來", { shot() }, Modifier.weight(0.8f), kind = ButtonKind.SOFT, icon = "camera", small = true); NookButton("找到了", { val r = RecordEntity(TimeUtil.newId("wo"), Wk.WALK, task, t.trim(), images = listOf(pic).filter { it.isNotBlank() }, at = TimeUtil.nowIso(), updatedAt = TimeUtil.nowIso()).with("say" to Wiki.notes[Math.floorMod(System.currentTimeMillis() / 1000, Wiki.notes.size.toLong()).toInt()]); vm.act("散步任務", "leaf") { database.recordDao().upsert(r); practiceSkill("sk_star", 14) }; SoundFx.play(Cue.STAMP); pic = ""; Drafts.clear("walk"); t = ""; k++ }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check", small = true) } } }
        if (done.isNotEmpty()) item(key = "dh") { SectionHeader("找到過的 ${done.size}") }
        done.take(40).forEach { r -> item(key = r.id) { LifaCard(menu = listOf(QuickItem("刪掉", "trash") { vm.delete(r) })) { Row { r.images.firstOrNull()?.let { Pic(it, Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)).clickable(role = Role.Button) { Viewer.show(r.images, 0) }, edge = 220); Spacer(Modifier.width(12.dp)) }; Column(Modifier.weight(1f)) { Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink); if (r.body.isNotBlank()) Text(r.body, style = MaterialTheme.typography.bodyMedium, color = p.ink); Hint(TimeUtil.friendly(r.at)); if (r.d("say").isNotBlank()) Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon("fan", null, size = 20.dp); Text(r.d("say"), style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.padding(start = 6.dp)) } } } } } }
    }
}

/** 女巫的花園：真的種。澆水、觀察、採收。 */
@Composable
private fun HerbPage(vm: LifaViewModel, onBack: () -> Unit, go: (String) -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); val l = vm.recs(Wk.HERB).filter { it.state != "over" }.sortedBy { it.at }; var add by remember { mutableStateOf(false) }; var open by rememberSaveable { mutableStateOf("") }
    ScreenList {
        item(key = "h") { Top("女巫的花園", onBack) { IconCircleButton("plus", "種一種", { add = true }, size = 46.dp, background = p.leaf, tint = Color.White) } }
        if (l.isEmpty()) item(key = "no") { EmptyState("陽台一盆就夠。\n薄荷最好養，剪一段插在水裡就會長根。", icon = "leaf", starter = "herb", action = { NookButton("種一種", { add = true }, icon = "plus") }) }
        l.forEach { h -> item(key = h.id) { val hb = Wiki.herbs.firstOrNull { it.name == h.title }; val pg = Wiki.page(h.title); val dry = Wk.due(h, d); val age = TimeUtil.dateOf(h.at)?.let { TimeUtil.daysBetween(it, d).toInt() } ?: 0; LifaCard(accent = if (dry) p.ice else null, onClick = { open = if (open == h.id) "" else h.id }) { Row(verticalAlignment = Alignment.CenterVertically) { LifaIcon(pg?.icon ?: "leaf", null, size = 40.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(h.title, style = MaterialTheme.typography.titleLarge, color = p.ink); Hint("第 ${age + 1} 天・澆過 ${h.num.toInt()} 次・大約 ${h.d("days")} 天一次") }; NookButton(if (dry) "澆水" else "澆過了", { vm.act("澆水：${h.title}", "drop") { herbWater(h.id) }; SoundFx.play(Cue.CHECK) }, kind = if (dry) ButtonKind.LEAF else ButtonKind.GHOST, icon = "drop", small = true) }
            if (open == h.id) { hb?.let { Text(it.light, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 10.dp)); Hint("採收：${it.pick}") }; if (pg != null) Hint("貓：${pg.cat}。兔子：先別給。", Modifier.padding(top = 4.dp)); var t by rememberDraft("herb:${h.id}"); h.body.lines().filter { it.isNotBlank() }.takeLast(6).forEach { Text("・$it", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 6.dp)) }
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { TeaField(t, { t = it.take(80) }, "今天長怎麼樣", Modifier.weight(1f), background = p.surface2); Spacer(Modifier.width(8.dp)); IconCircleButton("check", "記下來", { if (t.isNotBlank()) { vm.save(h.copy(body = (h.body + "\n${d.monthValue}/${d.dayOfMonth} " + t.trim()).trim(), updatedAt = TimeUtil.nowIso())); Drafts.clear("herb:${h.id}"); t = "" } }, size = 44.dp, background = p.leaf, tint = Color.White) }
                Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { if (pg != null) NookButton("看這一頁", { go(h.title) }, kind = ButtonKind.SOFT, icon = "book", small = true); NookButton("澆少一點", { vm.save(h.with("days" to "${((h.d("days").toIntOrNull() ?: 3) + 1).coerceAtMost(30)}")) }, kind = ButtonKind.GHOST, small = true); NookButton("澆多一點", { vm.save(h.with("days" to "${((h.d("days").toIntOrNull() ?: 3) - 1).coerceAtLeast(1)}")) }, kind = ButtonKind.GHOST, small = true); NookButton("收起來", { vm.save(h.copy(state = "over", updatedAt = TimeUtil.nowIso())) }, kind = ButtonKind.GHOST, icon = "folder", small = true) } } } } }
        if (l.isNotEmpty()) item(key = "n") { Hint("天數是大概的。先摸摸土，還濕就不用澆。觀察夠五行，可以當博物學的作業交。", Modifier.padding(horizontal = 8.dp)) }
    }
    if (add) TeaSheet({ add = false }) { Column(Modifier.verticalScroll(rememberScrollState())) { Text("種哪一種？", style = MaterialTheme.typography.headlineSmall, color = p.ink); Wiki.herbs.forEach { h -> val pg = Wiki.page(h.name); ListRow(h.name, subtitle = "${h.days} 天澆一次・${h.light}", icon = pg?.icon ?: "leaf", modifier = Modifier.padding(top = 8.dp), onClick = { val n = TimeUtil.nowIso(); vm.save(RecordEntity(TimeUtil.newId("hb"), Wk.HERB, h.name, at = n, until = n, updatedAt = n).with("days" to "${h.days}"), h.name); SoundFx.play(Cue.STAMP); add = false }, trailing = { if (pg != null && 'P' in pg.flag) TagChip("貓別碰", icon = "cat", accent = p.orange) }) } } }
}

/** 季節桌：每個節氣換一次。 */
@Composable
private fun TablePage(vm: LifaViewModel, onBack: () -> Unit, go: (String) -> Unit) {
    val p = LifaTheme.colors; val d = TimeUtil.today(); val (day, term) = remember(d) { var x = d; var t: String? = null; while (t == null) { t = Lunar.terms(x.year)[x]; if (t == null) x = x.minusDays(1) }; x to t!! }; val t = Wiki.table[term]!!; val nx = remember(d) { var x = d.plusDays(1); while (Lunar.terms(x.year)[x] == null) x = x.plusDays(1); x to Lunar.terms(x.year)[x]!! }; val all = vm.recs(Wk.TABLE).sortedByDescending { it.at }; val r = all.firstOrNull { it.id == "st_$day" } ?: RecordEntity("st_$day", Wk.TABLE, term, at = TimeUtil.nowIso()); val note = rememberDraft("tb:$day", r.body); val shot = rememberPhotoPick(1.33f) { vm.save(r.copy(images = listOf(it) + r.images, updatedAt = TimeUtil.nowIso())); SoundFx.play(Cue.STAMP) }
    ScreenList {
        item(key = "h") { Top("季節桌", onBack) }
        item(key = "t") { LifaCard(accent = p.star) { Hint("${day.monthValue}/${day.dayOfMonth} 起"); Text(term, style = MaterialTheme.typography.headlineLarge, color = p.ink); if (r.images.isNotEmpty()) Pic(r.images.first(), Modifier.padding(top = 12.dp).fillMaxWidth().height(200.dp).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button) { Viewer.show(r.images, 0) }, edge = 900)
            listOf(Triple("擺上", t.plant, "flower"), Triple("故事", t.page, "book"), Triple("小儀式", t.rite, "moon")).forEach { (a, b, i) -> Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(20.dp)).background(p.surface).clickable(role = Role.Button, enabled = a == "故事") { go(t.page) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { LifaIcon(i, null, size = 28.dp); Column(Modifier.weight(1f).padding(start = 12.dp)) { Hint(a); Text(b, style = MaterialTheme.typography.titleMedium, color = p.ink) }; if (a == "故事") LifaIcon("chev", null, size = 18.dp) } }
            TeaField(note.value, { note.value = it }, "這次桌上有什麼", Modifier.fillMaxWidth().padding(top = 12.dp), background = p.surface); Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("拍桌子", { shot() }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "camera"); NookButton(if (r.state == "done") "擺好了" else "擺好", { vm.save(r.copy(body = note.value.trim(), state = "done", updatedAt = TimeUtil.nowIso())); Drafts.clear("tb:$day"); if (r.state != "done") vm.act("季節桌：$term", "flower") { practiceSkill("sk_witch", 14) } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check") } } }
        item(key = "nx") { Hint("下一個是${nx.second}，${nx.first.monthValue}/${nx.first.dayOfMonth}：${Wiki.table[nx.second]?.plant.orEmpty()}", Modifier.padding(horizontal = 8.dp)) }
        val old = all.filter { it.id != r.id }; if (old.isNotEmpty()) { item(key = "oh") { SectionHeader("以前的桌子") }; old.forEach { x -> item(key = x.id) { LifaCard { Row(verticalAlignment = Alignment.CenterVertically) { x.images.firstOrNull()?.let { Pic(it, Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)), edge = 220); Spacer(Modifier.width(12.dp)) }; Column { Text(x.title, style = MaterialTheme.typography.titleMedium, color = p.ink); if (x.body.isNotBlank()) Text(x.body, style = MaterialTheme.typography.bodyMedium, color = p.ink2) } } } } } }
    }
}

/** 自然筆記：畫、量、記天氣。左邊看到的，右邊猜的。一季可以做成一本。 */
@Composable
private fun NaturePage(vm: LifaViewModel, onBack: () -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val l = vm.recs(Wk.NOTE).sortedByDescending { it.at }; var add by remember { mutableStateOf<RecordEntity?>(null) }; val q = app.everley.lifaos.data.repository.Of.quarter(TimeUtil.today()); val here = l.filter { TimeUtil.dateOf(it.at)?.let { d -> d in q.first..q.second } == true }
    ScreenList {
        item(key = "h") { Top("自然筆記", onBack) { IconCircleButton("plus", "寫一則", { add = RecordEntity(TimeUtil.newId("nn"), Wk.NOTE, at = TimeUtil.nowIso()) }, size = 46.dp, background = p.leaf, tint = Color.White) } }
        if (l.isEmpty()) item(key = "no") { EmptyState("一則只要三樣：看到什麼、今天天氣、一個還不知道的問題。\n畫得不像沒關係，畫的時候會看得更仔細。", icon = "feather", starter = "nature", action = { NookButton("寫第一則", { add = RecordEntity(TimeUtil.newId("nn"), Wk.NOTE, at = TimeUtil.nowIso()) }, icon = "plus") }) }
        if (here.size >= 3) item(key = "bk") { ListRow("做成這一季的植物誌", subtitle = "${here.size} 則，存成 PDF", icon = "scroll", onClick = { vm.exec { ShareOut.send(ctx, NatureBook.make(ctx, here.sortedBy { it.at }, q.first, q.second), "application/pdf", "自然筆記") } }) }
        l.forEach { r -> item(key = r.id) { LifaCard(onClick = { add = r }, menu = listOf(QuickItem("刪掉", "trash") { vm.delete(r) })) { Row { r.images.firstOrNull()?.let { Pic(it, Modifier.size(84.dp).clip(RoundedCornerShape(20.dp)), edge = 260); Spacer(Modifier.width(12.dp)) }; Column(Modifier.weight(1f)) { Text(r.title.ifBlank { "還不知道是什麼" }, style = MaterialTheme.typography.titleMedium, color = p.ink); Hint(listOf(TimeUtil.friendly(r.at), r.d("weather"), r.d("size")).filter { it.isNotBlank() }.joinToString("・")); if (r.body.isNotBlank()) Text(r.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp)); if (r.d("guess").isNotBlank()) Text("想知道：${r.d("guess")}", style = MaterialTheme.typography.bodyMedium, color = p.ink2) } } } } }
    }
    add?.let { r -> CrudSheet("自然筆記", listOf(FieldSpec.Picture("pic", "速寫或照片", round = false), FieldSpec.Text("title", "看到什麼", placeholder = "不確定就寫「像是……」"), FieldSpec.Text("body", "看到的（只寫眼睛看到的）", multiline = true, placeholder = "葉子對生、背面有毛、三隻螞蟻"), FieldSpec.Text("guess", "猜的、想知道的", placeholder = "為什麼只長在牆的這一邊？"), FieldSpec.Text("size", "多大", placeholder = "大約 4 公分"), FieldSpec.Text("weather", "天氣", placeholder = "陰、24 度、有風")), mapOf("pic" to r.images.firstOrNull().orEmpty(), "title" to r.title, "body" to r.body, "guess" to r.d("guess"), "size" to r.d("size"), "weather" to r.d("weather")), { add = null },
        { v -> val new = r.title.isBlank() && r.body.isBlank(); vm.save(r.copy(title = v.str("title").trim(), body = v.str("body").trim(), images = listOf(v.str("pic")).filter { it.isNotBlank() }, updatedAt = TimeUtil.nowIso()).with("guess" to v.str("guess").trim(), "size" to v.str("size").trim(), "weather" to v.str("weather").trim())); if (new) vm.act("自然筆記", "feather") { practiceSkill("sk_star", 12) }; null }, onDelete = if (r.title.isBlank()) null else ({ vm.delete(r) }), icon = "feather", isNew = r.title.isBlank()) }
}

/** 一季的植物誌：一頁兩則 */
private object NatureBook {
    suspend fun make(ctx: android.content.Context, l: List<RecordEntity>, a: LocalDate, b: LocalDate): java.io.File = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val doc = android.graphics.pdf.PdfDocument(); val ink = android.graphics.Color.rgb(74, 58, 44); val soft = android.graphics.Color.rgb(134, 114, 94)
        fun pt(s: Float, c: Int, bold: Boolean = false) = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textSize = s; color = c; typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, if (bold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL) }
        fun wrap(s: String, q: android.graphics.Paint, w: Float): List<String> { val o = ArrayList<String>(); s.split('\n').forEach { x0 -> var x = x0; while (x.isNotEmpty()) { val n = q.breakText(x, true, w, null).coerceAtLeast(1); o += x.take(n); x = x.drop(n) } }; return o }
        l.chunked(2).forEachIndexed { k, two -> val pg = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, k + 1).create()); val c = pg.canvas; c.drawColor(android.graphics.Color.rgb(255, 253, 244)); if (k == 0) c.drawText("自然筆記　$a – $b", 48f, 52f, pt(13f, soft))
            two.forEachIndexed { i, r -> var y = 90f + i * 370f; val title = pt(20f, ink, true); val body = pt(12f, ink); r.images.firstOrNull()?.let { u -> runCatching { val m = android.graphics.BitmapFactory.decodeFile(PicStore.file(u).path); val z = minOf(230f / m.width, 230f / m.height); c.drawBitmap(m, null, android.graphics.RectF(48f, y, 48f + m.width * z, y + m.height * z), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)) } }
                val x = if (r.images.isEmpty()) 48f else 300f; val w = 547f - x; c.drawText(r.title.ifBlank { "還不知道是什麼" }.take(16), x, y + 18f, title); y += 40f; c.drawText(listOf(r.at.take(10), r.d("weather"), r.d("size")).filter { it.isNotBlank() }.joinToString("・").take(40), x, y, pt(10f, soft)); y += 24f; wrap(r.body, body, w).take(9).forEach { c.drawText(it, x, y, body); y += 18f }; if (r.d("guess").isNotBlank()) { y += 8f; wrap("想知道：" + r.d("guess"), body, w).take(4).forEach { c.drawText(it, x, y, pt(12f, soft)); y += 18f } } }; doc.finishPage(pg) }
        val f = ShareOut.file(ctx, "自然筆記_$a.pdf"); f.outputStream().use { doc.writeTo(it) }; doc.close(); f
    }
}
