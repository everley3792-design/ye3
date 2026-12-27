// File: app/src/main/java/app/everley/lifaos/ui/screens/manifest/OcPage.kt
package app.everley.lifaos.ui.screens.manifest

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
import app.everley.lifaos.ui.i18n.Text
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
import androidx.activity.compose.BackHandler
import app.everley.lifaos.data.content.WorldBook
import app.everley.lifaos.data.repository.KitRec
import app.everley.lifaos.ui.screens.care.pdfOf
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.dice.DiceRec
import app.everley.lifaos.ui.screens.notes.rememberRawPick
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import app.everley.lifaos.ui.screens.tea.TextEditSheet

/** 角色自己的一頁。多出來的資料存在 ocx_角色 這一筆，原本的角色資料不動。 */
internal object OcRec { const val MORE = "oc_more"; const val LOOK = "oc_look"; const val TALK = "oc_talk"; const val WIKI = "oc_wiki"; const val WORLD = "oc_world" }

@Composable
internal fun OcPage(scope: AppScope, o: OcEntity, ocs: List<OcEntity>, species: List<SpeciesEntity>, works: List<RecordEntity>, me: Boolean, onEdit: () -> Unit, onBack: () -> Unit) {
    val vm = scope.vm; val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); BackHandler { onBack() }
    val x = vm.recs(OcRec.MORE).firstOrNull { it.refId == o.id } ?: remember(o.id) { RecordEntity("ocx_${o.id}", OcRec.MORE, refId = o.id) }
    val looks = vm.recs(OcRec.LOOK).filter { it.refId == o.id }.sortedBy { it.sortOrder }; val talks = vm.recs(OcRec.TALK).filter { it.refId == o.id }.sortedByDescending { it.at }
    val ties = vm.recs(KitRec.OCLINK).filter { it.refId == o.id || it.d("to") == o.id }; val pcs = vm.recs(DiceRec.PC).filter { it.refId == o.id }; val wiki = vm.recs(OcRec.WIKI)
    val c = o.palette.firstOrNull()?.let { hexColor(it) } ?: p.sakura; var tab by rememberSaveable(o.id) { mutableStateOf("about") }
    var look by remember { mutableStateOf<RecordEntity?>(null) }; var say by remember { mutableStateOf(false) }; var ask by remember { mutableStateOf<String?>(null) }; var card by remember { mutableStateOf(false) }; var past by remember { mutableStateOf<Int?>(null) }
    val says = x.d("says").split("\n").filter { it.isNotBlank() }; val line = x.d("past").split("\n").filter { it.isNotBlank() }
    ScreenList {
        item(key = "hero") {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp)).background(Brush.verticalGradient(listOf(p.mix(c, 0.55f), p.mix(c, 0.2f))))) {
                Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth()) { IconCircleButton("back", "回到角色", onBack, size = 46.dp); Spacer(Modifier.weight(1f)); IconCircleButton("image", "做成設定圖", { card = true }, size = 46.dp); Spacer(Modifier.width(8.dp)); IconCircleButton("edit", "編輯", onEdit, size = 46.dp) }
                    Portrait(o.imageUri, Modifier, size = 148.dp, background = p.surface) { Text(app.everley.lifaos.ui.i18n.Lang.t(o.name).take(1), style = MaterialTheme.typography.displaySmall, color = p.inkOf(c)) }
                    Text(o.name, style = MaterialTheme.typography.headlineMedium, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp)); Text(listOf(species.firstOrNull { it.id == o.speciesId }?.name.orEmpty(), o.pronouns, if (me) "這是我" else "").filter { it.isNotBlank() }.joinToString("・"), style = MaterialTheme.typography.bodyMedium, color = p.ink2)
                    if (says.isNotEmpty()) Text("「${says[(TimeUtil.today().dayOfYear) % says.size]}」", style = MaterialTheme.typography.titleMedium, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
                    if (o.palette.isNotEmpty()) Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { o.palette.take(8).forEach { h -> Box(Modifier.size(32.dp).clip(CircleShape).background(hexColor(h)).border(2.dp, Color.White, CircleShape).clickable(onClickLabel = "複製色碼 $h") { ShareOut.copy(ctx, h); LifaMessenger.banner("$h 複製好了", o.name, "palette") }) } }
                }
            }
        }
        item(key = "tabs") { ChoiceChipRow(listOf(ChipOption("about", "關於", "person"), ChipOption("look", "造型", "shirt", looks.size), ChipOption("past", "經歷", "scroll", line.size), ChipOption("talk", "訪問", "chat", talks.size), ChipOption("tie", "關係", "yarn", ties.size)), tab, { tab = it }) }
        when (tab) {
            "look" -> {
                item(key = "la") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("加一套衣服", { look = RecordEntity(TimeUtil.newId("ol"), OcRec.LOOK, refId = o.id, tag = "outfit", sortOrder = looks.size) }, Modifier.weight(1f), icon = "shirt"); NookButton("加一個表情", { look = RecordEntity(TimeUtil.newId("ol"), OcRec.LOOK, refId = o.id, tag = "face", sortOrder = looks.size) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "smile") } }
                listOf("outfit" to "服裝", "face" to "表情差分", "ver" to "以前的版本").forEach { (k, n) -> val l = looks.filter { it.tag == k }; if (l.isNotEmpty()) { item(key = "lh$k") { SectionHeader(n) }; l.chunked(if (k == "face") 4 else 2).forEachIndexed { i, r -> val per = if (k == "face") 4 else 2; item(key = "l$k$i") { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { r.forEach { z -> Column(Modifier.weight(1f).clickable(onClickLabel = "改${z.title}") { look = z }, horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.fillMaxWidth().aspectRatio(if (k == "face") 1f else 0.76f).clip(RoundedCornerShape(22.dp)).background(p.surface2)) { z.images.firstOrNull()?.let { Pic(it, Modifier.fillMaxSize(), edge = 600, description = z.title) } }; Text(z.title, style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 1, modifier = Modifier.padding(top = 4.dp)); if (z.body.isNotBlank() && k != "face") Text(z.body, style = MaterialTheme.typography.labelSmall, color = p.ink2, maxLines = 2) } }; repeat(per - r.size) { Spacer(Modifier.weight(1f)) } } } } } }
                item(key = "lv") { NookButton("把現在的樣子存成一個版本", { vm.save(RecordEntity(TimeUtil.newId("ol"), OcRec.LOOK, "${TimeUtil.today()}", o.appearance, listOf(o.imageUri).filter { it.isNotBlank() }, refId = o.id, tag = "ver", sortOrder = looks.size), "這個版本") }, Modifier.fillMaxWidth(), kind = ButtonKind.GHOST, icon = "copy") }
                if (works.isNotEmpty()) item(key = "lw") { LifaCard { Text("作品", style = MaterialTheme.typography.titleMedium, color = p.ink); Row(Modifier.padding(top = 10.dp).sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { works.take(20).forEach { w -> Pic(w.images.first(), Modifier.size(96.dp).clip(RoundedCornerShape(20.dp)).clickable { scope.open("art/${w.id}") }, edge = 300, description = w.title) } } } }
            }
            "past" -> {
                item(key = "pa") { NookButton("加一件事", { past = -1 }, Modifier.fillMaxWidth(), icon = "plus") }
                if (line.isEmpty()) item(key = "pn") { EmptyState("他出生那天，天氣怎麼樣？", icon = "scroll") }
                line.forEachIndexed { i, l -> val (t, b) = l.substringBefore("｜") to l.substringAfter("｜", ""); item(key = "p$i") { Row(Modifier.fillMaxWidth().clickable { past = i }) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(18.dp).clip(CircleShape).background(c)); if (i < line.size - 1) Box(Modifier.width(4.dp).height(52.dp).background(p.mix(c, 0.4f))) }; Column(Modifier.padding(start = 12.dp).weight(1f)) { Text(t, style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(b, style = MaterialTheme.typography.bodyLarge, color = p.ink) } } } }
            }
            "talk" -> {
                val q = WorldBook.questions[Math.floorMod((TimeUtil.today().toEpochDay() + o.id.hashCode()).toInt(), WorldBook.questions.size)]; val did = talks.any { it.title == q }
                item(key = "ta") { LifaCard(accent = p.star) { Text(if (did) "今天已經問過了" else "今天想問 ${o.name}", style = MaterialTheme.typography.labelLarge, color = p.ink2); Text(q, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.padding(vertical = 8.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("用他的聲音回答", { ask = q }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "chat"); NookButton("換一題", { ask = WorldBook.questions.filter { z -> talks.none { it.title == z } }.randomOrNull() ?: WorldBook.questions.random() }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "refresh") } } }
                talks.forEach { t -> item(key = t.id) { LifaCard(menu = listOf(QuickItem("改回答", "edit") { ask = t.title }, QuickItem("刪掉", "trash") { vm.delete(t) })) { Text(t.title, style = MaterialTheme.typography.labelLarge, color = p.ink2); Row(Modifier.padding(top = 6.dp)) { Portrait(o.imageUri, Modifier, size = 36.dp, background = p.mix(c, 0.4f)) { Text(app.everley.lifaos.ui.i18n.Lang.t(o.name).take(1), color = p.inkOf(c)) }; Text(t.body, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(start = 10.dp)) } } } }
            }
            "tie" -> {
                if (ties.isEmpty()) item(key = "tn") { EmptyState("還沒有連線。去關係圖把線球拖到另一個人身上。", icon = "yarn") }
                ties.forEach { t -> val other = ocs.firstOrNull { it.id == (if (t.refId == o.id) t.d("to") else t.refId) }; if (other != null) item(key = t.id) { ListRow(other.name, subtitle = listOf(t.title, t.body).filter { it.isNotBlank() }.joinToString("・").ifBlank { "有關係的人" }, icon = "yarn", iconTint = hexColor(t.d("hex").ifBlank { "#4FB3A5" }), onClick = { scope.open("oc/c/${other.id}") }) } }
                item(key = "tm") { NookButton("打開關係圖", { scope.open("oc/map") }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "yarn") }
                val inw = wiki.filter { "[[${o.name}]]" in it.body || "[[${o.name}|" in it.body }; if (inw.isNotEmpty()) item(key = "tw") { LifaCard { Text("百科裡提到他的", style = MaterialTheme.typography.titleMedium, color = p.ink); inw.forEach { w -> ListRow(w.title, subtitle = WorldBook.kind(w.tag).name, icon = WorldBook.kind(w.tag).icon, onClick = { scope.open("oc/w/${w.id}") }) } } }
            }
            else -> {
                item(key = "a1") { LifaCard { Words("個性", o.personality); Words("外貌", o.appearance); Words("備註", o.note); if (o.personality.isBlank() && o.appearance.isBlank() && o.note.isBlank()) Hint("還沒寫。先寫一個小習慣就好。") } }
                item(key = "pf") { ProfileCards(scope, o, x, ocs, vm.recs(OcRec.MORE)) }
                item(key = "a2") { LifaCard { Text("性格", style = MaterialTheme.typography.titleMedium, color = p.ink); WorldBook.axes.forEachIndexed { i, (a, b) -> val v = x.d("ax$i").toFloatOrNull() ?: 0f; var t by remember(o.id, x.d("ax$i")) { mutableFloatStateOf(v) }
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Text(a, style = MaterialTheme.typography.labelMedium, color = p.ink2, modifier = Modifier.width(74.dp)); RoundSlider(t, { t = it }, -5f..5f, c, "$a 到 $b", Modifier.weight(1f), step = 1f, onDone = { vm.save(x.with("ax$i" to "$t")) }); Text(b, style = MaterialTheme.typography.labelMedium, color = p.ink2, textAlign = TextAlign.End, modifier = Modifier.width(74.dp)) } } } }
                item(key = "a3") { LifaCard { Row(verticalAlignment = Alignment.CenterVertically) { Text("口癖和台詞", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f)); NookButton("改", { say = true }, kind = ButtonKind.GHOST, icon = "edit", small = true) }; if (says.isEmpty()) Hint("他說話的時候，會忍不住加哪個字？"); says.forEach { Text("「$it」", style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp)) } } }
                item(key = "a4") { LifaCard { Text("可以一起做的事", style = MaterialTheme.typography.titleMedium, color = p.ink); listOf(Triple(if (pcs.isEmpty()) "變成跑團角色" else "打開他的角色卡", "swirl", if (pcs.isEmpty()) "dice/pc" else "dice/pc/${pcs[0].id}"), Triple("畫他（作品）", "palette", "art"), Triple("放進設計批次", "grid", "batch"), Triple("在茶話聊聊他", "teacup", "tea")).forEach { (n, ic, to) -> ListRow(n, icon = ic, onClick = { scope.open(to) }) } } }
            }
        }
    }
    look?.let { z -> CrudSheet(when (z.tag) { "face" -> "表情"; "ver" -> "版本"; else -> "一套衣服" }, listOf(FieldSpec.Picture("img", "圖", round = false), FieldSpec.Text("title", "名字", required = true, placeholder = if (z.tag == "face") "例如：忍住不笑" else "例如：下雨天的外套"), FieldSpec.Text("body", "說明", multiline = true)), mapOf("img" to z.images.firstOrNull().orEmpty(), "title" to z.title, "body" to z.body), { look = null }, { v -> vm.save(z.copy(title = v.str("title").trim(), body = v.str("body"), images = listOf(v.str("img")).filter { it.isNotBlank() })); null }, icon = "shirt", isNew = looks.none { it.id == z.id }, onDelete = if (looks.any { it.id == z.id }) ({ vm.delete(z) }) else null) }
    if (say) CrudSheet("口癖和台詞", listOf(FieldSpec.Lines("l", "一行一句")), mapOf("l" to says), { say = false }, { v -> vm.save(x.with("says" to v.list("l").joinToString("\n"))); null }, icon = "quote", isNew = false)
    ask?.let { q -> TextEditSheet(q, talks.firstOrNull { it.title == q }?.body.orEmpty(), "記下來", { ask = null }, 4) { a -> vm.save((talks.firstOrNull { it.title == q } ?: RecordEntity(TimeUtil.newId("ot"), OcRec.TALK, q, refId = o.id, at = TimeUtil.nowIso())).copy(body = a.trim())); ask = null; SoundFx.play(Cue.PENCIL) } }
    past?.let { i -> val cur = line.getOrNull(i).orEmpty(); CrudSheet("一件事", listOf(FieldSpec.Text("t", "什麼時候", required = true, placeholder = "例如：七歲那年冬天"), FieldSpec.Text("b", "發生了什麼", required = true, multiline = true), FieldSpec.Number("n", "排在第幾個", min = 1.0, max = 200.0)), mapOf("t" to cur.substringBefore("｜"), "b" to cur.substringAfter("｜", ""), "n" to (if (i < 0) line.size + 1 else i + 1).toDouble()), { past = null }, { v -> val l = line.toMutableList(); if (i >= 0) l.removeAt(i); l.add((v.int("n") - 1).coerceIn(0, l.size), v.str("t").trim().replace("｜", " ") + "｜" + v.str("b").trim().replace("\n", " ")); vm.save(x.with("past" to l.joinToString("\n"))); null }, icon = "scroll", isNew = i < 0, onDelete = if (i >= 0) ({ vm.save(x.with("past" to line.filterIndexed { k, _ -> k != i }.joinToString("\n"))) }) else null) }
    if (card) SettingCard(o, species.firstOrNull { it.id == o.speciesId }?.name.orEmpty(), x, looks, says) { card = false }
}
@Composable
private fun Words(t: String, b: String) { if (b.isBlank()) return; val p = LifaTheme.colors; Text(t, style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 6.dp)); Text(b, style = MaterialTheme.typography.bodyLarge, color = p.ink) }

/** 一頁設定圖：立繪、配色、性格、台詞排成一張，可以存成 PNG 或 PDF 給別人看 */
@Composable
private fun SettingCard(o: OcEntity, race: String, x: RecordEntity, looks: List<RecordEntity>, says: List<String>, onClose: () -> Unit) {
    val ctx = LocalContext.current; val co = rememberCoroutineScope(); val s = rememberSnapper(); val c = o.palette.firstOrNull()?.let { hexColor(it) } ?: Color(0xFFF49AB5); val ink = Color(0xFF4A3A2C); var sign by rememberSaveable { mutableStateOf("埃verley") }; var open by rememberSaveable { mutableStateOf(true) }; val rows = PROFILE.flatMap { it.second }.filter { (it.open || !open) && x.d("pf_" + it.key).isNotBlank() }
    StageOverlay(onClose) {
        Column(Modifier.fillMaxWidth().snap(s).clip(RoundedCornerShape(26.dp)).background(Color(0xFFFFFBEF)).border(5.dp, c, RoundedCornerShape(26.dp)).padding(18.dp)) {
            Row { Box(Modifier.weight(1.05f).aspectRatio(0.78f).clip(RoundedCornerShape(20.dp)).background(lerp(c, Color.White, 0.6f))) { if (o.imageUri.isNotBlank()) Pic(o.imageUri, Modifier.fillMaxSize(), edge = 900, description = o.name) else Text(app.everley.lifaos.ui.i18n.Lang.t(o.name).take(1), style = MaterialTheme.typography.displayLarge, color = lerp(c, ink, 0.35f), modifier = Modifier.align(Alignment.Center)) }
                Column(Modifier.weight(1f).padding(start = 14.dp)) { Text(o.name, style = MaterialTheme.typography.headlineSmall, color = ink); Text(listOf(race, o.pronouns).filter { it.isNotBlank() }.joinToString("・"), style = MaterialTheme.typography.labelLarge, color = ink.copy(alpha = 0.7f)); if (says.isNotEmpty()) Text("「${says[0]}」", style = MaterialTheme.typography.titleSmall, color = ink, modifier = Modifier.padding(top = 8.dp)); Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) { o.palette.take(6).forEach { h -> Box(Modifier.size(24.dp).clip(CircleShape).background(hexColor(h))) } }
                    WorldBook.axes.take(5).forEachIndexed { i, (a, b) -> val v = x.d("ax$i").toFloatOrNull() ?: 0f; Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Text(a, style = MaterialTheme.typography.labelSmall, color = ink, modifier = Modifier.weight(1f), maxLines = 1); Canvas(Modifier.width(44.dp).height(10.dp)) { drawRoundRect(ink, Offset(0f, size.height * 0.4f), Size(size.width, size.height * 0.2f), CornerRadius(9f), alpha = 0.25f); drawCircle(c, size.height / 2, Offset(size.width * (v + 5) / 10, size.height / 2)) }; Text(b, style = MaterialTheme.typography.labelSmall, color = ink, textAlign = TextAlign.End, modifier = Modifier.weight(1f), maxLines = 1) } } } }
            if (o.personality.isNotBlank()) Text(o.personality, style = MaterialTheme.typography.bodySmall, color = ink, maxLines = 5, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 12.dp)); if (o.appearance.isNotBlank()) Text(o.appearance, style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.8f), maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
            if (rows.isNotEmpty()) Column(Modifier.padding(top = 12.dp)) { rows.chunked(2).forEach { r -> Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { r.forEach { z -> Column(Modifier.weight(1f)) { Text(z.name, style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.55f)); Text(x.d("pf_" + z.key), style = MaterialTheme.typography.bodySmall, color = ink, maxLines = 3, overflow = TextOverflow.Ellipsis) } }; if (r.size == 1) Spacer(Modifier.weight(1f)) } } }
            val f = looks.filter { it.images.isNotEmpty() && it.tag != "ver" }.take(4); if (f.isNotEmpty()) Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { f.forEach { Pic(it.images.first(), Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(14.dp)), edge = 300, description = it.title) }; repeat(4 - f.size) { Spacer(Modifier.weight(1f)) } }
            if (sign.isNotBlank()) Text(sign, style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.6f), textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
        }
        ToggleRow("給別人看的版本", open, { open = it }, Modifier.padding(top = 10.dp), "不放想要的、害怕的和祕密")
        TeaField(sign, { sign = it.take(24) }, "簽名（可以空白）", Modifier.fillMaxWidth().padding(top = 12.dp))
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("存成圖片", { co.launch { val b = s.bitmap() ?: return@launch; val f = ShareOut.png(ctx, b, "${o.name}.png"); ShareOut.send(ctx, f, "image/png", o.name) } }, Modifier.weight(1f), icon = "image"); NookButton("存成 PDF", { co.launch { val b = s.bitmap() ?: return@launch; val f = pdfOf(ctx, listOf(b), "${o.name}.pdf"); ShareOut.send(ctx, f, "application/pdf", o.name) } }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "scroll") }
    }
}
