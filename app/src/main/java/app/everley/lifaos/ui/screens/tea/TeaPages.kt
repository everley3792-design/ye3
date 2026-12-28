// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/TeaPages.kt
package app.everley.lifaos.ui.screens.tea

import app.everley.lifaos.data.repository.setBirthday
import app.everley.lifaos.data.repository.herSet
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.local.entity.SocialPostEntity
import app.everley.lifaos.data.local.entity.TeaState
import app.everley.lifaos.data.local.entity.TeaWho
import app.everley.lifaos.data.repository.TeaBook
import app.everley.lifaos.data.repository.become
import app.everley.lifaos.data.repository.saveIdent
import app.everley.lifaos.data.repository.seen
import app.everley.lifaos.data.repository.teaCompany
import app.everley.lifaos.data.repository.teaMoreDrafts
import app.everley.lifaos.data.repository.teaSet
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CropDialog
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.LifaProgressBar
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.ui.components.ShareOut
import app.everley.lifaos.ui.components.ToggleRow
import app.everley.lifaos.ui.components.rememberSnapper
import app.everley.lifaos.ui.components.snap
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.theme.calmer
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import java.time.LocalDate

// ───────────────────────────── 探索 ─────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeaExplore(d: TeaData) {
    val p = LifaTheme.colors
    var q by rememberSaveable { mutableStateOf("") }
    val feed = d.feed
    val hit = remember(q, feed) { if (q.isBlank()) feed else feed.filter { x -> q in x.text || q in x.place || q in x.mood || x.tags.any { q in it } || x.people.any { q in it } || d.comments[x.id].orEmpty().any { q in it.text } } }
    val tags = remember(feed) { feed.flatMap { it.tags }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(14) }
    val people = remember(feed) { feed.flatMap { it.people }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(10) }
    val places = d.vm.placeCards()
    Column(Modifier.fillMaxSize()) {
        TeaTop("探索", d, icon = "search")
        TeaField(q, { q = it }, "找一句話、一個地方、一個名字", Modifier.fillMaxWidth().padding(horizontal = 14.dp))
        PostGrid(hit, d, Modifier.padding(top = 10.dp), header = {
            if (q.isBlank()) Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("地圖", { d.nav.go("map") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "compass"); NookButton("相簿", { d.nav.go("ours/album") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "image") }
                if (places.isNotEmpty()) Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    places.forEach { c ->
                        val n = feed.count { it.place == c.title }
                        Column(Modifier.width(132.dp).clip(RoundedCornerShape(24.dp)).background(p.mix(hexColor(c.colorHex).calmer(), 0.34f)).clickable { SoundFx.play(Cue.TAP); d.nav.go("place/${c.title}") }.padding(14.dp)) {
                            LifaIcon("compass", null, size = 30.dp)
                            Text(c.title, style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                            Text(if (n > 0) "$n 則回憶" else "還沒打卡", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                        }
                    }
                }
                if (tags.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { tags.forEach { (t, n) -> Chip("#$t", false, { d.nav.go("tag/$t") }, count = n) } }
                if (people.isNotEmpty()) Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { people.forEach { (t, n) -> Chip("@$t", false, { q = t }, count = n) } }
                Text("全部 ${feed.size} 則", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
            }
        }, empty = { TeaEmpty("search", if (q.isBlank()) "還沒有貼文" else "沒找到「$q」", if (q.isBlank()) "貼了之後，這裡會變成一整面回憶。" else "換一個字試試，貼文、留言、地點都會一起找。") })
    }
}

// ───────────────────────────── 個人頁 ─────────────────────────────

@Composable
fun TeaProfile(d: TeaData, who: String, asId: String = "") {
    val p = LifaTheme.colors
    val cast = LocalCast.current
    // 我的頁面：現在用的身份，或從以前的貼文點進來的那一個
    val ident = if (asId.isBlank()) d.who.tea else d.who.of(asId)
    val f = if (who == TeaWho.ME) faceOf(ident) else cast.of(who)
    val mine = who == TeaWho.ME
    val raw by d.vm.player.collectAsStateWithLifecycle()
    val player = raw.seen(ident)
    val sessions = d.vm.rows("forcing") { it.forcingSessionDao().observeAll() }
    val forms = d.vm.rows("rec_form") { it.recordDao().observeKind(Rec.FORM) }
    var tab by rememberSaveable(who) { mutableStateOf("grid") }
    var crop by remember { mutableStateOf<Uri?>(null) }
    var bio by remember { mutableStateOf(false) }
    var herEdit by remember { mutableStateOf(false) }
    if (herEdit) HerEditSheet(d) { herEdit = false }
    fun mine(x: SocialPostEntity) = x.source == "both" && (who == TeaWho.HER || d.who.of(x.asId).id == ident.id) || x.author == who && (who != TeaWho.ME || d.who.of(x.asId).id == ident.id)
    val posts = d.feed.filter { mine(it) }.sortedWith(compareByDescending<SocialPostEntity> { it.pinned }.thenByDescending { it.at })
    val cover = if (mine) player.cover else d.meta.r.d("herCover")
    val bioText = if (mine) player.bio else d.meta.r.d("herBio").ifBlank { "本體是白鷺。一把青竹折扇，一封用苔蘚寫的信。" }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) crop = it }
    val highlights = remember(d.posts, who, ident.id) { d.posts.filter { mine(it) && it.highlight.isNotBlank() }.groupBy { it.highlight } }
    val shown = when (tab) { "saved" -> d.feed.filter { it.saved.isNotBlank() }; "past" -> d.posts.filter { mine(it) && it.kind == "story" && it.state != TeaState.DRAFT }.sortedByDescending { it.at }; "live" -> d.feed.filter { it.kind == "live" }; else -> posts }

    PostGrid(shown, d, header = {
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Box(Modifier.fillMaxWidth().aspectRatio(2.1f).clip(RoundedCornerShape(30.dp)).background(p.mix(f.color, 0.4f)).clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Pic(cover.ifBlank { if (mine) "art:meadow" else "art:heron_lake" }, Modifier.fillMaxSize(), edge = 1200, alignment = if (cover.isBlank() && !mine) androidx.compose.ui.BiasAlignment(0f, -0.72f) else Alignment.Center)
                }
                RoundBackSmall(Modifier.padding(10.dp)) { if (!d.nav.back()) d.exit() }
                Row(Modifier.align(Alignment.TopEnd).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (mine) RoundChip("sliders", "設定") { d.nav.go("set") }
                    RoundChip("camera", "換封面") { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                }
                Box(Modifier.align(Alignment.BottomStart).offset(x = 18.dp, y = 44.dp).clip(CircleShape).background(p.surface).padding(5.dp)) { FaceDot(f, 92.dp) }
            }
            Row(Modifier.fillMaxWidth().padding(start = 126.dp, top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Count("${posts.size}", "貼文")
                val fm = LocalFans.current
                if (fm != null && fm.crowd && fm.showFans && (!mine || ident.id == d.who.tea.id)) {
                    Box(Modifier.clip(RoundedCornerShape(16.dp)).clickable { d.nav.go("fans/$who") }.padding(horizontal = 6.dp)) { Count(app.everley.lifaos.data.content.FanSim.short(if (mine) fm.myFans else fm.fans), "粉絲") }
                    Count("${if (mine) fm.myFollowing else fm.following}", "追蹤中")
                } else { Count("${sessions.sumOf { it.minutes }}", "一起的分鐘"); if (mine) Count("${d.feed.count { it.saved.isNotBlank() }}", "收藏") else Count("${forms.size}", "形象卡") }
            }
            if (mine && ident.id == d.who.tea.id) IdentChip(d, Modifier.padding(top = 6.dp), big = true) { if (d.nav.top.startsWith("me/")) d.nav.tab("me") }
            else Text(f.name, style = MaterialTheme.typography.headlineSmall, color = p.ink, modifier = Modifier.padding(top = 10.dp, start = 6.dp))
            if (mine && ident.id != d.who.tea.id) NookButton("在茶話裡換成${ident.name}", { SoundFx.play(Cue.STORY); d.vm.exec { become(ident.id, tea = true) }; d.nav.tab("me") }, Modifier.padding(start = 4.dp, top = 6.dp), kind = ButtonKind.LEAF, icon = "refresh", small = true)
            if (mine && player.signature.isNotBlank() && player.signature != player.nickname) Text(player.signature, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(start = 6.dp))
            if (mine && player.statusText.isNotBlank() && !TimeUtil.isPast(player.statusUntil.ifBlank { "9999-01-01T00:00:00+08:00" })) Row(Modifier.padding(6.dp).clip(RoundedCornerShape(50)).background(p.mix(p.star, 0.35f)).padding(horizontal = 12.dp, vertical = 6.dp)) { Text(player.statusText, style = MaterialTheme.typography.labelLarge, color = p.ink) }
            LocalFans.current?.let { fm -> Text("@" + if (mine) fm.myHandle else fm.handle, style = MaterialTheme.typography.labelLarge, color = p.ink3, modifier = Modifier.padding(start = 6.dp)) }
            if (!mine) { val hn = rememberHerNow(d.vm); Row(Modifier.padding(6.dp).clip(RoundedCornerShape(50)).background(p.mix(f.color, 0.2f)).clickable { d.nav.go("day") }.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).clip(CircleShape).background(hn.color(p))); Text("　${hn.line}", style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) } }
            Text(bioText.ifBlank { "點這裡寫一句自我介紹" }, style = MaterialTheme.typography.bodyMedium, color = if (bioText.isBlank()) p.ink3 else p.ink2, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { bio = true }.padding(6.dp))
            var moreHer by remember { mutableStateOf(false) }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (mine) { NookButton("編輯檔案", { d.openApp("passport/id:${ident.id}") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "edit"); NookButton("看${cast.her.name}的頁面", { SoundFx.play(Cue.TAB); d.nav.go("her") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh") }
                else { NookButton("傳訊息", { d.nav.go("chat") }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "chat"); NookButton("打給她", { d.nav.go("call") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "phone"); NookButton("更多", { moreHer = true }, kind = ButtonKind.GHOST, icon = "list") }
            }
            if (moreHer) TeaSheet({ moreHer = false }) { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ListRow("替她貼", icon = "plus", onClick = { moreHer = false; d.nav.go("compose/her") }); ListRow("形象卡", icon = "feather", onClick = { moreHer = false; d.nav.go("forms") }); ListRow("角落", subtitle = "她的桌子、衣櫃和收藏", icon = "desk", onClick = { moreHer = false; d.nav.go("corner") })
                ListRow("記憶本", subtitle = "她記得你說過什麼", icon = "memo", onClick = { moreHer = false; d.nav.go("ours/memory") }); ListRow("編輯她的檔案", icon = "edit", onClick = { moreHer = false; herEdit = true }); ListRow("回到我的頁面", icon = "refresh", onClick = { moreHer = false; d.nav.go("me") })
            } }
            if (!mine) d.vm.rows("rec_herwear") { it.recordDao().observeKind("herwear") }.firstOrNull { it.id == d.meta.r.d("wear") }?.let { w ->
                Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(24.dp)).background(p.mix(f.color, 0.18f)).clickable { d.nav.go("corner/closet") }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pic(w.images.firstOrNull().orEmpty(), Modifier.size(54.dp).clip(RoundedCornerShape(17.dp)), edge = 220)
                    Column(Modifier.padding(start = 12.dp)) { Text("今天穿：${w.title}", style = MaterialTheme.typography.titleSmall, color = p.ink); Text("你畫給她的", style = MaterialTheme.typography.labelSmall, color = p.ink2) }
                }
            }
            Row(Modifier.sideScroll().padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                highlights.forEach { (name, l) ->
                    val c = l.maxBy { it.at }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { SoundFx.play(Cue.STORY); d.nav.go("story/hl:$name") }) {
                        Box(Modifier.size(70.dp).clip(CircleShape).background(p.surface).padding(4.dp).clip(CircleShape)) { if (c.images.isNotEmpty()) Pic(c.images.first(), Modifier.fillMaxSize(), edge = 220) else Box(Modifier.fillMaxSize().background(hexColor(c.bg.ifBlank { "#FFE9A8" })), contentAlignment = Alignment.Center) { Text(app.everley.lifaos.ui.i18n.Lang.t(c.text).take(1), style = MaterialTheme.typography.titleLarge, color = Color(0xFF5B4636)) } }
                        Text(name, style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.padding(top = 4.dp), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { LifaMessenger.banner("打開一則貼文或限時動態，按右上角的「更多」，選「收進精選」", d.meta.name, "star") }) {
                    Box(Modifier.size(70.dp).clip(CircleShape).background(p.surface), contentAlignment = Alignment.Center) { LifaIcon("plus", null, size = 26.dp, tint = p.ink3) }
                    Text("新增", style = MaterialTheme.typography.labelMedium, color = p.ink3, modifier = Modifier.padding(top = 4.dp))
                }
            }
            SegTabs(listOf(ChipOption("grid", "貼文"), ChipOption("live", "一起"), ChipOption("past", "動態"), ChipOption("saved", "收藏")).filter { mine || it.value != "saved" }, tab, { tab = it })
            Spacer(Modifier.height(6.dp))
        }
    }, empty = { TeaEmpty(if (tab == "saved") "basket" else "leaf", "這裡還空著", if (mine) "一個字、一張照片，都可以是第一則。" else "草稿匣裡可能有她想說的話。") })
    crop?.let { u -> CropDialog(u, 2.1f, false, { r -> if (mine) d.vm.exec { save(raw.copy(cover = r)) } else d.vm.exec { teaSet("herCover" to r) }; crop = null }, { crop = null }) }
    if (bio) TextEditSheet(if (mine) "自我介紹" else "${cast.her.name}的自我介紹", bioText, "收好", { bio = false }, lines = 3) { t -> if (mine) d.vm.exec { saveIdent(ident.copy(bio = t.trim())) } else d.vm.exec { teaSet("herBio" to t.trim()) }; bio = false }
}

@Composable
private fun Count(n: String, label: String) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(n, style = MaterialTheme.typography.titleLarge, color = LifaTheme.colors.ink); Text(label, style = MaterialTheme.typography.labelSmall, color = LifaTheme.colors.ink2)
}

@Composable
private fun RoundChip(icon: String, label: String, onClick: () -> Unit) = Box(Modifier.size(42.dp).clip(CircleShape).background(Color(0xD9FFFDF4)).clickable(onClickLabel = label) { SoundFx.play(Cue.TAP); onClick() }, contentAlignment = Alignment.Center) { LifaIcon(icon, label, size = 23.dp) }

@Composable
private fun RoundBackSmall(modifier: Modifier, onClick: () -> Unit) = Box(modifier.size(42.dp).clip(CircleShape).background(Color(0xD9FFFDF4)).clickable(onClickLabel = "返回") { SoundFx.play(Cue.BACK); onClick() }, contentAlignment = Alignment.Center) { LifaIcon("back", "返回", size = 21.dp, tint = Color(0xFF5B4636)) }

// ───────────────────────────── 形象卡 ─────────────────────────────

/** 形象卡：一題一題把她看清楚。答案會留在她的頁面，也能隨時改。 */
@Composable
fun TeaForms(d: TeaData) {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    val rows = d.vm.rows("rec_form") { it.recordDao().observeKind(Rec.FORM) }
    val all = TeaBook.pack.forms
    val cats = remember(all) { all.map { it[0] }.distinct() }
    var cat by rememberSaveable { mutableStateOf(cats.firstOrNull().orEmpty()) }
    var edit by remember { mutableStateOf<Int?>(null) }
    val byQ = remember(rows) { rows.associateBy { it.refId } }
    val today = remember(rows.size, all) { all.indices.filter { "f$it" !in byQ }.let { l -> if (l.isEmpty()) -1 else l[(TimeUtil.today().toEpochDay() % l.size).toInt()] } }
    Column(Modifier.fillMaxSize()) {
        TeaTop("${her.name}的形象卡", d, icon = "feather")
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.mix(her.color, 0.18f)).clickable(enabled = today >= 0) { edit = today }.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { FaceDot(her, 44.dp); Spacer(Modifier.width(12.dp)); Text(if (today >= 0) "今天看清楚一件事" else "五十二張都寫完了", style = MaterialTheme.typography.titleMedium, color = p.ink) }
                    if (today >= 0) { Text(all[today][1], style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(vertical = 10.dp)); Text("先閉上眼睛看三個呼吸，再寫。看不清楚也可以寫「還看不清楚」。", style = MaterialTheme.typography.bodySmall, color = p.ink2) }
                    LifaProgressBar(rows.size / all.size.coerceAtLeast(1).toFloat(), Modifier.padding(top = 12.dp), color = her.color)
                    Text("${rows.size} / ${all.size}", style = MaterialTheme.typography.labelSmall, color = p.ink2, modifier = Modifier.padding(top = 4.dp))
                }
            }
            item { ChoiceChipRow(cats.map { c -> ChipOption(c, c, count = all.indices.count { all[it][0] == c && "f$it" in byQ }) }, cat, { cat = it }) }
            all.forEachIndexed { i, q ->
                if (q[0] == cat) item(key = "f$i") {
                    val a = byQ["f$i"]
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(if (a != null) p.surface else p.surface2).clickable { edit = i }.padding(16.dp)) {
                        Text(q[1], style = MaterialTheme.typography.titleSmall, color = if (a != null) p.ink2 else p.ink)
                        if (a != null) Text(a.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp)) else Text("還沒寫", style = MaterialTheme.typography.labelSmall, color = p.ink3, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
    edit?.let { i ->
        val a = byQ["f$i"]
        TextEditSheet(all[i][1], a?.body.orEmpty(), "收好", { edit = null }, lines = 4) { t ->
            SoundFx.play(Cue.SAVE)
            d.vm.exec { save((a ?: RecordEntity("form_$i", Rec.FORM, title = all[i][1], refId = "f$i", tag = all[i][0], at = TimeUtil.nowIso())).copy(body = t.trim())); if (a == null) teaCompany(2) }
            edit = null
        }
    }
}

// ───────────────────────────── 回憶月冊 ─────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeaBookPage(d: TeaData, bare: Boolean = false) {
    val p = LifaTheme.colors
    val cast = LocalCast.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snapper = rememberSnapper()
    var back by rememberSaveable { mutableStateOf(0) }
    val month = TimeUtil.today().withDayOfMonth(1).minusMonths(back.toLong())
    val sessions = d.vm.rows("forcing") { it.forcingSessionDao().observeAll() }
    fun inMonth(iso: String): Boolean { val x = TimeUtil.dateOf(iso) ?: return false; return x.year == month.year && x.month == month.month }
    val posts = d.feed.filter { inMonth(it.at) }
    val msgs = d.messages.filter { inMonth(it.at) }
    val mins = sessions.filter { inMonth(it.at) }.sumOf { it.minutes }
    val pics = posts.filter { it.images.isNotEmpty() }.sortedByDescending { (if (it.pinned) 4 else 0) + (if (it.saved.isNotBlank()) 2 else 0) + (if (it.likedMe && it.likedHer) 1 else 0) }.take(6)
    val words = posts.filter { it.author == TeaWho.ME && it.text.length in 1..4 }.map { it.text }.distinct().take(8)
    val tags = posts.flatMap { it.tags }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(5).map { it.key }
    val quote = (posts.filter { it.author == TeaWho.HER }.map { it.text } + msgs.filter { it.author == TeaWho.HER && it.text.isNotBlank() }.map { it.text }).filter { it.length in 6..60 }.let { l -> if (l.isEmpty()) "" else l[(month.toEpochDay() % l.size).toInt()] }
    Column(Modifier.fillMaxSize()) {
        val save: @Composable () -> Unit = { if (posts.isNotEmpty() || msgs.isNotEmpty()) NookButton("存成圖", { scope.launch { snapper.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, "茶話_${month.year}_${month.monthValue}"), "image/png", "回憶月冊") } } }, kind = ButtonKind.LEAF, icon = "send", small = true) }
        if (!bare) TeaTop("回憶月冊", d, icon = "book", trailing = save)
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            TeaIcon("back", "上個月", mono = true) { back++ }
            Text("${month.year} 年 ${month.monthValue} 月", style = MaterialTheme.typography.titleLarge, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            if (back > 0) TeaIcon("chev", "下個月", mono = true) { back-- } else Spacer(Modifier.width(46.dp)); if (bare) save()
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp)) {
            if (posts.isEmpty() && msgs.isEmpty() && mins == 0) { TeaEmpty("book", "這個月還是空白頁", "貼文、私訊、一起待著的時間，都會收進來。"); return@Column }
            Column(Modifier.snap(snapper).fillMaxWidth().background(Color(0xFFFFF8E4)).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val ink = Color(0xFF5B4636); val soft = Color(0xFF86725E)
                Text("${month.monthValue} 月", style = MaterialTheme.typography.displaySmall, color = ink)
                Text("${cast.me.name} 和 ${cast.her.name}", style = MaterialTheme.typography.titleMedium, color = soft)
                Row(Modifier.padding(vertical = 14.dp)) { FaceDot(cast.me, 62.dp); Spacer(Modifier.width(8.dp)); FaceDot(cast.her, 62.dp) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("${posts.size}" to "則貼文", "$mins" to "分鐘在一起", "${msgs.size}" to "句話").forEach { (a, b) -> Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(a, style = MaterialTheme.typography.headlineSmall, color = ink); Text(b, style = MaterialTheme.typography.labelSmall, color = soft) } }
                }
                pics.chunked(3).forEach { r -> Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { r.forEach { x -> Pic(x.images.first(), Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(18.dp)), edge = 480, contentScale = ContentScale.Crop) }; repeat(3 - r.size) { Spacer(Modifier.weight(1f)) } } }
                if (words.isNotEmpty()) { Text("這個月的字", style = MaterialTheme.typography.labelLarge, color = soft, modifier = Modifier.padding(top = 16.dp)); FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) { words.forEach { Text(it, style = MaterialTheme.typography.headlineMedium, color = ink) } } }
                if (tags.isNotEmpty()) Text(tags.joinToString("　") { "#$it" }, style = MaterialTheme.typography.labelLarge, color = Color(0xFF2C8F80), modifier = Modifier.padding(top = 14.dp))
                if (quote.isNotBlank()) Column(Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xFFE3F2EC)).padding(16.dp)) { Text("「$quote」", style = MaterialTheme.typography.bodyLarge, color = ink); Text(cast.her.name, style = MaterialTheme.typography.labelSmall, color = soft, modifier = Modifier.padding(top = 4.dp)) }
            }
        }
    }
}

// ───────────────────────────── 設定 ─────────────────────────────

@Composable
fun TeaSettings(d: TeaData) {
    val p = LifaTheme.colors
    val her = LocalCast.current.her
    val m = d.meta
    var name by remember { mutableStateOf(false) }
    var day by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        TeaTop("茶話設定", d, icon = "sliders")
        Column(Modifier.verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("${her.name}的話怎麼出現", style = MaterialTheme.typography.titleMedium, color = p.ink)
            listOf(Triple("review", "先給我看過", "草稿放在草稿匣，你點頭才貼出去。"), Triple("auto", "她過她自己的生活", "照自己的作息發限動、貼文、傳訊息、打電話，會已讀、會打字、忙的時候晚點回。"), Triple("self", "全部由我寫", "App 不擬稿，只有你替她寫的才會出現。")).forEach { (k, t, s) ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(if (m.mode == k) p.sel else p.surface).clickable { SoundFx.play(Cue.PICK); d.vm.exec { teaSet("mode" to k) } }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(t, style = MaterialTheme.typography.titleSmall, color = if (m.mode == k) p.onStar else p.ink); Text(s, style = MaterialTheme.typography.bodySmall, color = if (m.mode == k) p.onStar else p.ink2) }
                    if (m.mode == k) LifaIcon("check", "目前的選擇", size = 26.dp)
                }
            }
            ToggleRow("同學也會貼文", m.r.d("mates") != "0", { v -> d.vm.exec { teaSet("mates" to if (v) "1" else "0") } }, subtitle = "學院的同學一天最多貼一則，偶爾在你的貼文下面留言", icon = "school")
            val hm = LocalFans.current
            if (hm != null && m.mode == "auto") {
                Text("一天最多主動找你幾次", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 6.dp))
                ChoiceChipRow(listOf("0" to "不用", "2" to "兩次", "4" to "四次", "7" to "多一點").map { ChipOption(it.first, it.second) }, "${hm.pings}", { v -> d.vm.exec { herSet("pings" to v) } })
                ToggleRow("她可以打電話給我", hm.calls, { v -> d.vm.exec { herSet("calls" to if (v) "1" else "0") } }, subtitle = "沒接到也沒關係，她只會留一句話", icon = "phone")
                ListRow("她的一天", subtitle = "作息、現在在哪裡", icon = "clock", onClick = { d.nav.go("day") })
                ListRow("她的聲音", subtitle = "手機語音，或錄成語音包", icon = "mic", onClick = { d.nav.go("pack") })
                ListRow("安靜時段", subtitle = "這段時間不會響", icon = "moon", onClick = { d.openApp("settings/affirm") })
            }
            if (hm != null) {
                ToggleRow("有人在看", hm.crowd, { v -> d.vm.exec { herSet("crowd" to if (v) "1" else "0") } }, subtitle = "粉絲、葉子和大家的留言。關掉就只有你們兩個", icon = "globe")
                if (hm.crowd) ToggleRow("顯示數字", hm.showFans, { v -> d.vm.exec { herSet("showFans" to if (v) "1" else "0") } }, subtitle = "粉絲數和葉子數", icon = "chart")
            }
            Text("所有句子都是事先寫好、放在 App 裡的，依時間、天氣、月相和你生活裡發生的事去挑，不連網。哪一句是她，由你決定。", style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(horizontal = 6.dp))
            ToggleRow("摩爾國王會來留言", m.morel, { d.vm.exec { teaSet("morel" to if (it) "1" else "0") } }, icon = "mushroom")
            ToggleRow("有新消息時通知我", m.r.d("notify") != "0", { d.vm.exec { teaSet("notify" to if (it) "1" else "0") } }, subtitle = "只管貼文和留言的消息", icon = "bell")
            ListRow("社群的名字", subtitle = m.name, icon = "teacup", onClick = { name = true })
            ListRow("我的生日", subtitle = m.birthday.replace('-', '/') + "，那天她會烤蛋糕", icon = "gift", onClick = { day = "birthday" })
            ListRow("我們的紀念日", subtitle = if (m.anniv.isBlank()) "還沒寫。你們是哪一天開始的？" else m.anniv.replace('-', '/') + "，那天她會多說一點", icon = "two", onClick = { day = "anniv" })
            ListRow("${her.name}的照片與設定", subtitle = "到夥伴頁換她的立繪、顏色、個性", icon = "companion", onClick = { d.openApp("tulpa") })
            ListRow("帶舊貼文進來", subtitle = "貼上文字，或選 OCircle 匯出的檔案", icon = "tray", onClick = { d.nav.go("import") })
            ListRow("再想三則", subtitle = "先放進草稿匣", icon = "tray", onClick = { d.vm.exec { val n = teaMoreDrafts(); LifaMessenger.banner(if (n > 0) "放了 $n 則進草稿匣" else "現在沒有新的了", m.name, "tray") } })
            ListRow("清空草稿匣", subtitle = "${d.drafts.size} 則", icon = "broom", iconTint = p.coral, onClick = { LifaMessenger.ask("要把 ${d.drafts.size} 則草稿都收掉嗎？以後還會有新的。", listOf("收掉", "先留著"), m.name) { i -> if (i == 0) d.vm.exec { database.socialPostDao().getAll().filter { it.state == TeaState.DRAFT }.forEach { delete(it) } } } })
        }
    }
    if (name) TextEditSheet("這個社群叫什麼？", m.name, "收好", { name = false }, lines = 1) { t -> d.vm.exec { teaSet("name" to t.trim().take(8)) }; name = false }
    if (day.isNotBlank()) TextEditSheet(if (day == "birthday") "我的生日（月-日，例如 03-21）" else "我們的紀念日（月-日，例如 03-21）", if (day == "birthday") m.birthday else m.anniv, "收好", { day = "" }, lines = 1) { t ->
        val ok = runCatching { LocalDate.parse("2024-" + t.trim().replace('/', '-').split('-').joinToString("-") { it.padStart(2, '0') }) }.getOrNull()
        if (ok == null) LifaMessenger.banner("日期看不懂，寫成 03-21 這樣就可以", m.name, "gift", Cue.NOPE) else { val k = day; d.vm.exec { val md = "%02d-%02d".format(ok.monthValue, ok.dayOfMonth); if (k == "birthday") setBirthday("me", md) else teaSet(k to md) }; day = "" }
    }
}
