// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/DeskScreen.kt
package app.everley.lifaos.ui.screens.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.ArtDesk
import app.everley.lifaos.data.local.entity.BountyEntity
import app.everley.lifaos.data.local.entity.BountyStage
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.acceptBounty
import app.everley.lifaos.data.repository.artPractice
import app.everley.lifaos.data.repository.receiveDeposit
import app.everley.lifaos.data.repository.receiveFinalPayment
import app.everley.lifaos.data.repository.sealBounty
import app.everley.lifaos.data.repository.setBountyStage
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.Chip
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.MeAvatar
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Pic
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.SegTabs
import app.everley.lifaos.ui.components.ShareOut
import app.everley.lifaos.ui.components.Stepper
import app.everley.lifaos.ui.components.ToggleRow
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.rememberSnapper
import app.everley.lifaos.ui.components.snap
import app.everley.lifaos.ui.components.num
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.components.sideScroll
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.care.pdfOf
import app.everley.lifaos.ui.screens.common.Hint
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rows
import app.everley.lifaos.ui.screens.me.ME_CARD
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.ZonedDateTime

/** 接案桌：定價小算盤、開不了口句庫、貼文小幫手、作品集頁、海外接案。 */
@Composable
fun DeskScreen(scope: AppScope) {
    var tab by rememberSaveable { mutableStateOf(when { scope.sub.startsWith("post") -> "post"; scope.sub in setOf("say", "folio", "abroad", "price") -> scope.sub; else -> "price" }) }
    val works = scope.vm.rows("rec_artwork") { it.recordDao().observeKind(Rec.ARTWORK) }
    ScreenList {
        item { ChoiceChipRow(listOf(ChipOption("price", "定價", "calc"), ChipOption("say", "句庫", "quote"), ChipOption("post", "貼文", "feather"), ChipOption("folio", "作品集", "portfolio"), ChipOption("abroad", "海外", "globe")), tab, { tab = it }) }
        when (tab) {
            "price" -> item(key = "price") { PriceTool(scope, works) }
            "say" -> item(key = "say") { SayTool(scope.vm) }
            "post" -> item(key = "post") { PostTool(scope, works, scope.sub.substringAfter("post:", "")) }
            "folio" -> item(key = "folio") { FolioTool(scope, works.filter { it.fav }) }
            else -> abroad(scope)
        }
    }
}

// ───────────────────────────── 定價 ─────────────────────────────

@Composable
private fun PriceTool(scope: AppScope, works: List<RecordEntity>) {
    val p = LifaTheme.colors
    val vm = scope.vm
    val metas = vm.rows("rec_meta") { it.recordDao().observeKind("meta") }
    val cfg = metas.firstOrNull { it.id == "desk" } ?: RecordEntity("desk", "meta")
    val rate = cfg.d("rate").toIntOrNull() ?: 250
    var hours by rememberSaveable { mutableFloatStateOf(4f) }
    var level by rememberSaveable { mutableIntStateOf(2) }
    var use by rememberSaveable { mutableIntStateOf(0) }
    var extra by rememberSaveable { mutableIntStateOf(0) }
    var bg by rememberSaveable { mutableStateOf(false) }
    var rush by rememberSaveable { mutableStateOf(false) }
    val q = ArtDesk.quote(hours.toDouble(), level, use, rate, extra, bg, rush)
    val real = works.filter { it.num > 0 && it.num2 > 0 }
    var deal by remember { mutableStateOf(false) }
    if (deal) CrudSheet(
        "變成委託", listOf(
            FieldSpec.Text("title", "畫什麼", required = true, placeholder = "例如：狐耳旅人全身"), FieldSpec.Text("client", "誰的"), FieldSpec.Number("price", "講好的價錢", max = 9_999_999.0),
            FieldSpec.Number("dep", "訂金", max = 9_999_999.0, hint = "收到的時候在木板上按一下，錢會自己進罐子"), FieldSpec.Date("due", "什麼時候交"),
            FieldSpec.Pick("to", "錢進哪裡", listOf(app.everley.lifaos.ui.components.Option(app.everley.lifaos.data.repository.SPLIT_JARS, "照比例分進三個罐子"), app.everley.lifaos.ui.components.Option("", "平常那一罐"))),
        ),
        mapOf("title" to "", "client" to "", "price" to q.high, "dep" to (q.high / 2 / 50 * 50), "due" to TimeUtil.today().plusDays(14).toString(), "to" to app.everley.lifaos.data.repository.SPLIT_JARS),
        onDismiss = { deal = false }, icon = "pin", isNew = true,
        onSave = { v ->
            val now = TimeUtil.nowIso()
            val b = BountyEntity(TimeUtil.newId("bt"), v.str("title").trim(), v.str("client").trim(), priceTwd = v.num("price").toLong(), depositTwd = v.num("dep").toLong(), stage = BountyStage.ACCEPTED, due = v.str("due"), accountId = v.str("to"), acceptedAt = now, updatedAt = now, note = "預計 ${"%.1f".format(hours)} 小時")
            vm.put(b, "「${b.title}」釘在木板上了", "pin"); scope.open("bounty"); null
        },
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LifaCard(accent = p.star) {
            Text("建議報價", style = MaterialTheme.typography.labelLarge, color = p.ink2)
            Text("${GameMath.formatNt(q.low.toLong())} ～ ${GameMath.formatNt(q.high.toLong())}", style = MaterialTheme.typography.headlineMedium, color = p.ink)
            q.steps.forEach { Text("・$it", style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 3.dp)) }
            Text("低的那個是底價，再低就等於送畫。", style = MaterialTheme.typography.bodySmall, color = p.ink, modifier = Modifier.padding(top = 8.dp))
            NookButton("對方答應了，變成委託", { deal = true }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.LEAF, icon = "pin", big = true)
        }
        LifaCard {
            Text("大概畫 ${"%.1f".format(hours)} 小時", style = MaterialTheme.typography.titleSmall, color = p.ink)
            app.everley.lifaos.ui.components.RoundSlider(hours, { hours = it }, 0.5f..40f, p.sakura, "預計幾小時", step = 0.5f)
            Text("複雜度", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 6.dp, bottom = 6.dp))
            Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("很簡單", "普通", "有細節", "很多細節", "爆炸多").forEachIndexed { i, n -> Chip(n, level == i + 1, { level = i + 1 }) } }
            Text("用途", style = MaterialTheme.typography.labelLarge, color = p.ink2, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
            Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("個人收藏", "小量商用", "買斷").forEachIndexed { i, n -> Chip(n, use == i, { use = i }) } }
            Stepper(extra, { extra = it }, Modifier.fillMaxWidth().padding(top = 8.dp), min = 0, max = 9, label = "多畫幾個角色")
            ToggleRow("有背景", bg, { bg = it }, icon = "image")
            ToggleRow("趕件", rush, { rush = it }, icon = "bolt")
        }
        LifaCard {
            Stepper(rate, { r -> vm.save(cfg.with("rate" to r.toString())) }, Modifier.fillMaxWidth(), min = 50, max = 5000, step = 10, label = "我的時薪")
            Hint(if (rate < ArtDesk.MIN_HOUR) "2027 年的基本工資時薪是 NT\$${ArtDesk.MIN_HOUR}。畫圖是工作，至少不要比它低。" else "2027 年的基本工資時薪是 NT\$${ArtDesk.MIN_HOUR}，你比它高 ${rate - ArtDesk.MIN_HOUR}。", Modifier.padding(top = 4.dp))
        }
        if (real.isNotEmpty()) LifaCard(accent = p.leaf) {
            Text("你實際的時薪", style = MaterialTheme.typography.titleMedium, color = p.ink)
            val avg = real.sumOf { it.num2 } / real.sumOf { it.num }
            Text("${real.size} 張賣出的作品，平均每小時 ${GameMath.formatNt(avg.toLong())}", style = MaterialTheme.typography.bodyMedium, color = p.ink2)
            real.take(5).forEach { w -> Text("・${w.title.ifBlank { "作品" }}　${GameMath.formatNt((w.num2 / w.num).toLong())}／小時", style = MaterialTheme.typography.bodySmall, color = p.ink, modifier = Modifier.padding(top = 4.dp)) }
        } else Hint("在「作品」裡填上時數和賣價，這裡就會算出你實際的時薪。")
    }
}

// ───────────────────────────── 句庫 ─────────────────────────────

@Composable
private fun SayTool(vm: LifaViewModel) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val mine = vm.rows("rec_phrase") { it.recordDao().observeKind(Rec.PHRASE) }.filter { it.tag == "work" }
    var kind by rememberSaveable { mutableStateOf("催款") }
    var en by rememberSaveable { mutableStateOf(false) }
    var edit by remember { mutableStateOf<RecordEntity?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("開不了口的時候，先複製，再決定要不要傳。", style = MaterialTheme.typography.bodyMedium, color = p.ink2)
        ChoiceChipRow(ArtDesk.SAY_KINDS.map { ChipOption(it, it) }, kind, { kind = it })
        SegTabs(listOf(ChipOption("zh", "中文"), ChipOption("en", "English")), if (en) "en" else "zh", { en = it == "en" })
        ArtDesk.SAYS.filter { it.kind == kind }.forEach { s ->
            val t = ArtDesk.fill(if (en) s.en else s.zh, if (en) "(title)" else "（作品名）", "", "", if (en) "(amount)" else "（金額）", if (en) "(date)" else "（日期）").replace(" （", "（").replace("） ", "）")
            LifaCard {
                Row(verticalAlignment = Alignment.CenterVertically) { Text(s.tone, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.weight(1f)); NookButton("複製", { ShareOut.copy(ctx, t, "句庫") }, kind = ButtonKind.LEAF, icon = "memo", small = true); NookButton("改成我的", { edit = RecordEntity(TimeUtil.newId("ph"), Rec.PHRASE, title = "$kind・${s.tone}", body = t, tag = "work", at = TimeUtil.nowIso()) }, kind = ButtonKind.GHOST, small = true) }
                Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp))
            }
        }
        SectionHeader("我自己的句子") { NookButton("寫一句", { edit = RecordEntity(TimeUtil.newId("ph"), Rec.PHRASE, tag = "work", at = TimeUtil.nowIso()) }, kind = ButtonKind.GHOST, icon = "plus", small = true) }
        mine.forEach { m -> ListRow(m.title.ifBlank { m.body.take(16) }, subtitle = m.body, icon = "quote", onClick = { ShareOut.copy(ctx, m.body, "句庫") }, trailing = { IconCircleButton("edit", "編輯", { edit = m }, size = 36.dp, background = Color.Transparent, tint = p.ink3) }) }
    }
    edit?.let { m ->
        val isNew = mine.none { it.id == m.id }
        CrudSheet("我的句子", listOf(FieldSpec.Text("title", "什麼時候用"), FieldSpec.Text("body", "內容", required = true, multiline = true)), mapOf("title" to m.title, "body" to m.body), onDismiss = { edit = null }, icon = "quote", isNew = isNew,
            onSave = { v -> vm.save(m.copy(title = v.str("title").trim(), body = v.str("body").trim())); null }, onDelete = if (isNew) null else ({ vm.delete(m) }))
    }
}

// ───────────────────────────── 貼文小幫手 ─────────────────────────────

@Composable
private fun PostTool(scope: AppScope, works: List<RecordEntity>, start: String) {
    val p = LifaTheme.colors
    val vm = scope.vm
    val ctx = LocalContext.current
    val logs = vm.rows("rec_socialpost") { it.recordDao().observeKind(Rec.SOCIALPOST) }
    var id by rememberSaveable { mutableStateOf(start) }
    val w = works.firstOrNull { it.id == id }
    var kind by rememberSaveable(id) { mutableStateOf(when (w?.tag) { "OC" -> "OC"; "練習" -> "練習"; "草稿" -> "草稿"; "委託" -> "委託"; "設計" -> "販售"; else -> "完成" }) }
    var word by rememberSaveable { mutableStateOf("") }
    var en by rememberSaveable { mutableStateOf(false) }
    val week = logs.any { (TimeUtil.dateOf(it.at) ?: TimeUtil.today().minusYears(1)) >= TimeUtil.weekStart() }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.mix(if (week) p.leaf else p.star, 0.22f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            LifaIcon(if (week) "check" else "calendar", null, size = 32.dp); Spacer(Modifier.width(12.dp))
            Column { Text(if (week) "這週貼過了" else "一週一則就好", style = MaterialTheme.typography.titleSmall, color = p.ink); Text(if (week) "剩下的日子不用再想這件事。" else "漏掉的那週不用補，下週再貼一則。", style = MaterialTheme.typography.bodySmall, color = p.ink2) }
        }
        Text("選一張圖", style = MaterialTheme.typography.labelLarge, color = p.ink2)
        if (works.isEmpty()) NookButton("先放一張作品進來", { scope.open("art") }, kind = ButtonKind.SOFT, icon = "image")
        Row(Modifier.sideScroll(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { works.take(30).forEach { x -> Pic(x.images.firstOrNull().orEmpty(), Modifier.size(92.dp).clip(RoundedCornerShape(20.dp)).then(if (x.id == id) Modifier.border(4.dp, p.sel2, RoundedCornerShape(20.dp)) else Modifier).clickable { SoundFx.play(Cue.TAP); id = x.id }, edge = 220) } }
        ChoiceChipRow(ArtDesk.TAGS.keys.map { ChipOption(it, it) }, kind, { kind = it })
        TeaField(word, { word = it }, "想補充的一句（可以空著）", Modifier.fillMaxWidth())
        SegTabs(listOf(ChipOption("zh", "中文"), ChipOption("en", "English")), if (en) "en" else "zh", { en = it == "en" })
        ArtDesk.CAPTIONS.filter { it.kind == kind }.forEach { c ->
            val t = (if (en) c.en else c.zh).replace("{名}", w?.title?.removePrefix("練習：")?.ifBlank { null } ?: if (c.zh.startsWith("{名}\n")) (if (en) "Untitled" else "未命名") else if (en) "this piece" else "這張").replace("{字}", word.trim()).replace(Regex("\n{2,}"), "\n").replace(Regex("\\n$"), "").trim()
            LifaCard {
                Text(c.title, style = MaterialTheme.typography.titleSmall, color = p.ink)
                Text(t, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp))
                Text(ArtDesk.TAGS[kind].orEmpty(), style = MaterialTheme.typography.bodySmall, color = p.inkOf(p.mint), modifier = Modifier.padding(top = 6.dp))
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("複製", { ShareOut.copy(ctx, t + "\n\n" + ArtDesk.TAGS[kind].orEmpty(), "貼文") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "memo", small = true)
                    NookButton("貼出去了", { vm.act("這週的一則", "send") { save(RecordEntity(TimeUtil.newId("so"), Rec.SOCIALPOST, title = c.title, body = t, refId = id, tag = kind, at = TimeUtil.nowIso())); artPractice(8, "貼文") } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "check", small = true)
                }
            }
        }
        if (logs.isNotEmpty()) Hint("到現在貼了 ${logs.size} 則。最近一次是${TimeUtil.friendly(logs.maxOf { it.at })}。")
    }
}

// ───────────────────────────── 作品集頁 ─────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FolioTool(scope: AppScope, favs: List<RecordEntity>) {
    val p = LifaTheme.colors
    val vm = scope.vm
    val ctx = LocalContext.current
    val co = rememberCoroutineScope()
    val snapper = rememberSnapper()
    val player by vm.player.collectAsStateWithLifecycle()
    val metas = vm.rows("rec_meta") { it.recordDao().observeKind("meta") }
    val card = metas.firstOrNull { it.id == ME_CARD } ?: RecordEntity(ME_CARD, "meta")
    val cfg = metas.firstOrNull { it.id == "desk" } ?: RecordEntity("desk", "meta")
    var en by rememberSaveable { mutableStateOf(false) }
    var edit by remember { mutableStateOf(false) }
    val ink = Color(0xFF4A3A2C); val soft = Color(0xFF86725E)
    val show = favs.sortedWith(compareBy<RecordEntity> { it.d("ford").toIntOrNull() ?: 999 }.thenByDescending { it.at }).take(12)
    val prices = cfg.d(if (en) "prices_en" else "prices").lines().filter { it.isNotBlank() }
    val terms = cfg.d(if (en) "terms_en" else "terms").lines().filter { it.isNotBlank() }.ifEmpty { if (en) ArtDesk.TERMS_EN else ArtDesk.TERMS_ZH }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SegTabs(listOf(ChipOption("zh", "中文版"), ChipOption("en", "English")), if (en) "en" else "zh", { en = it == "en" })
        if (show.isEmpty()) { EmptyState("在「作品」裡幫喜歡的圖點星星，這裡就會自動排好。", icon = "portfolio", action = { NookButton("去挑作品", { scope.open("art") }, kind = ButtonKind.SOFT, icon = "palette") }) }
        Column(Modifier.clip(RoundedCornerShape(20.dp)).snap(snapper).fillMaxWidth().background(hexColor(card.d("color").ifBlank { "#CDEBE4" })).padding(12.dp)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFFFFFDF4)).padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MeAvatar(player, 66.dp); Spacer(Modifier.width(14.dp))
                    Column { Text(card.d("name").ifBlank { player.nickname }, style = MaterialTheme.typography.headlineSmall, color = ink); if (player.signature.isNotBlank()) Text(player.signature, style = MaterialTheme.typography.labelLarge, color = soft); Text(card.d("line").ifBlank { if (en) "Character art and design" else "角色插畫與設計" }, style = MaterialTheme.typography.bodySmall, color = soft) }
                }
                show.chunked(3).forEach { r -> Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { r.forEach { w -> Pic(w.images.firstOrNull().orEmpty(), Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(16.dp)), edge = 480) }; repeat(3 - r.size) { Spacer(Modifier.weight(1f)) } } }
                Text(if (en) "Prices" else "價目", style = MaterialTheme.typography.titleMedium, color = ink, modifier = Modifier.padding(top = 16.dp))
                if (prices.isEmpty()) Text(if (en) "Ask me for a quote." else "來信詢價", style = MaterialTheme.typography.bodyMedium, color = soft)
                prices.forEach { l -> val k = l.split(Regex("[|｜:：]"), 2); Row(Modifier.padding(top = 4.dp)) { Text(k[0].trim(), style = MaterialTheme.typography.bodyMedium, color = ink, modifier = Modifier.weight(1f)); Text(k.getOrElse(1) { "" }.trim(), style = MaterialTheme.typography.titleSmall, color = ink) } }
                Text(if (en) "How it works" else "委託說明", style = MaterialTheme.typography.titleMedium, color = ink, modifier = Modifier.padding(top = 14.dp))
                terms.forEach { Text("・$it", style = MaterialTheme.typography.bodySmall, color = ink, modifier = Modifier.padding(top = 3.dp)) }
                val links = card.d("links").lines().filter { it.isNotBlank() }
                if (links.isNotEmpty()) FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { links.forEach { Text(it, style = MaterialTheme.typography.labelLarge, color = ink, modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFF3E6CC)).padding(horizontal = 12.dp, vertical = 5.dp)) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("改價目與說明", { edit = true }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "edit")
            NookButton("改名片", { scope.open("passport/card") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "cards")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NookButton("存成圖片", { co.launch { snapper.bitmap()?.let { ShareOut.send(ctx, ShareOut.png(ctx, it, "作品集_${player.nickname}"), "image/png", "作品集") } } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "image")
            NookButton("存成 PDF", { co.launch { snapper.bitmap()?.let { ShareOut.send(ctx, pdfOf(ctx, listOf(it), "作品集_${player.nickname}.pdf"), "application/pdf", "作品集") } } }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = "scroll")
        }
    }
    if (edit) CrudSheet(
        "價目與說明", listOf(
            FieldSpec.Lines("prices", "價目（中文）", hint = "一行一項，用 | 分開，例如：半身 | NT\$1,200 起"), FieldSpec.Lines("terms", "委託說明（中文）"),
            FieldSpec.Lines("prices_en", "價目（英文）", hint = "例如：Half body | USD 45+"), FieldSpec.Lines("terms_en", "委託說明（英文）"),
        ),
        mapOf(
            "prices" to cfg.d("prices").lines().filter { it.isNotBlank() }.ifEmpty { ArtDesk.PRICE_ROWS.map { "${it.second} | " } }, "terms" to cfg.d("terms").lines().filter { it.isNotBlank() }.ifEmpty { ArtDesk.TERMS_ZH },
            "prices_en" to cfg.d("prices_en").lines().filter { it.isNotBlank() }.ifEmpty { ArtDesk.PRICE_ROWS.map { "${it.first} | " } }, "terms_en" to cfg.d("terms_en").lines().filter { it.isNotBlank() }.ifEmpty { ArtDesk.TERMS_EN },
        ),
        onDismiss = { edit = false }, icon = "wallet", isNew = false,
        onSave = { v ->
            val j = { k: String -> v.list(k).filter { !it.trim().endsWith("|") }.joinToString("\n") }
            vm.save(cfg.with("prices" to j("prices"), "terms" to j("terms"), "prices_en" to j("prices_en"), "terms_en" to j("terms_en")))
            null
        },
    )
}

// ───────────────────────────── 海外 ─────────────────────────────

private fun LazyListScope.abroad(scope: AppScope) {
    item(key = "zones") {
        val p = LifaTheme.colors
        val now = app.everley.lifaos.ui.screens.common.rememberNow(true, 30_000)
        LifaCard {
            Text("現在幾點", style = MaterialTheme.typography.titleMedium, color = p.ink)
            ArtDesk.ZONES.forEach { z ->
                val t = remember(now / 60_000) { ZonedDateTime.now(ZoneId.of(z.id)) }
                val h = t.hour
                val ok = h in 9..20
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon(if (h in 6..17) "sun" else "moon", null, size = 26.dp); Text("　${z.city}", style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.weight(1f))
                    Text("%02d:%02d".format(t.hour, t.minute), style = MaterialTheme.typography.titleMedium, color = p.ink)
                    Text(if (ok) "可以傳" else "在睡覺", style = MaterialTheme.typography.labelSmall, color = if (ok) p.inkOf(p.leaf) else p.ink3, textAlign = TextAlign.End, modifier = Modifier.width(64.dp))
                }
            }
            Hint("對方醒著的時候傳，比較快收到回覆。美國的早上，大約是台灣的晚上九點到十二點。", Modifier.padding(top = 10.dp))
        }
    }
    item(key = "flow_en") {
        val p = LifaTheme.colors
        val ctx = LocalContext.current
        var open by rememberSaveable { mutableIntStateOf(-1) }
        LifaCard {
            Text("英文委託訊息，一步一句", style = MaterialTheme.typography.titleMedium, color = p.ink)
            ArtDesk.STEPS.forEachIndexed { i, s ->
                Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(p.paper).clickable { open = if (open == i) -1 else i }.padding(12.dp)) {
                    Text("${i + 1}. ${BountyStage.label(s.stage)}", style = MaterialTheme.typography.titleSmall, color = p.ink)
                    if (open == i) s.en.forEachIndexed { k, t -> val x = ArtDesk.fill(t, "(title)", "(price)", "(deposit)", "(balance)", "(date)"); Text(x, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 6.dp)); Text(s.zh.getOrElse(k) { "" }, style = MaterialTheme.typography.bodySmall, color = p.ink3, modifier = Modifier.padding(top = 4.dp)); NookButton("複製", { ShareOut.copy(ctx, x, "英文訊息") }, Modifier.padding(top = 6.dp), kind = ButtonKind.LEAF, icon = "memo", small = true) }
                }
            }
        }
    }
    item(key = "abroad_tip") {
        val p = LifaTheme.colors
        LifaCard {
            Text("第一次接海外委託", style = MaterialTheme.typography.titleMedium, color = p.ink)
            listOf("價錢用美金寫，記得把手續費和匯差加進去。", "PayPal 用「商品與服務」收款，手續費比較高，但兩邊都有保障。", "一定先收訂金，再開始畫。", "檔案給雲端連結，寫清楚保留多久。", "把第一次的客人當作老師，他們問的問題就是委託頁該補的說明。").forEach { Text("・$it", style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 6.dp)) }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { NookButton("英文價目表", { scope.open("desk/folio") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "portfolio"); NookButton("情境英文", { scope.open("vocab/talk") }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = "abc") }
        }
    }
}

// ───────────────────────────── 委託流程 ─────────────────────────────

/** 一張委託的八個步驟：現在該做什麼、可以直接複製的訊息、下一步。 */
@Composable
fun CommissionFlow(vm: LifaViewModel, b: BountyEntity, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val extra = vm.rows("rec_commx") { it.recordDao().observeKind(Rec.COMMX) }.firstOrNull { it.id == "cx_${b.id}" } ?: RecordEntity("cx_${b.id}", Rec.COMMX, title = b.title, at = TimeUtil.nowIso())
    val flow = BountyStage.flow
    val now = flow.indexOf(b.stage).coerceAtLeast(0)
    var look by rememberSaveable(b.id, now) { mutableIntStateOf(now) }
    var en by rememberSaveable { mutableStateOf(extra.d("lang") == "en") }
    val s = ArtDesk.STEPS[look]
    val due = b.due.ifBlank { if (en) "(date)" else "（日期）" }
    fun fill(t: String) = ArtDesk.fill(t, b.title, GameMath.formatNt(b.priceTwd), GameMath.formatNt(if (b.depositTwd > 0) b.depositTwd else b.priceTwd / 2), GameMath.formatNt((b.priceTwd - if (b.depositPaid) b.depositTwd else 0).coerceAtLeast(0)), due)
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        app.everley.lifaos.ui.components.BarsTone(p.isDark)
        Column(Modifier.fillMaxSize().background(p.paper).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                IconCircleButton("back", "返回", onClose)
                Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(b.title, style = MaterialTheme.typography.titleLarge, color = p.ink, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis); Text(listOf(b.client, b.platform, if (b.due.isNotBlank()) "交件 ${b.due}" else "").filter { it.isNotBlank() }.joinToString("・").ifBlank { "委託流程" }, style = MaterialTheme.typography.labelMedium, color = p.ink2) }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                flow.chunked(4).forEachIndexed { r, row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEachIndexed { c, st ->
                            val i = r * 4 + c
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(if (i == look) p.sel else Color.Transparent).clickable { SoundFx.step(i); look = i }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(36.dp).clip(CircleShape).background(if (i < now) p.leaf else if (i == now) p.star else p.surface2), contentAlignment = Alignment.Center) { if (i < now) LifaIcon("check", null, size = 20.dp, tint = Color.White) else Text("${i + 1}", style = MaterialTheme.typography.titleSmall, color = if (i == now) p.onStar else p.ink3) }
                                Text(BountyStage.label(st), style = MaterialTheme.typography.labelMedium, color = if (i == look) p.onStar else p.ink2, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
                LifaCard(accent = if (look == now) p.star else null) {
                    Text(BountyStage.label(s.stage), style = MaterialTheme.typography.titleLarge, color = p.ink)
                    Text(s.todo, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 4.dp))
                }
                SegTabs(listOf(ChipOption("zh", "中文訊息"), ChipOption("en", "English")), if (en) "en" else "zh", { en = it == "en"; vm.save(extra.with("lang" to it)) })
                (if (en) s.en else s.zh).forEach { t -> val x = fill(t); LifaCard { Text(x, style = MaterialTheme.typography.bodyLarge, color = p.ink); NookButton("複製", { ShareOut.copy(ctx, x, "委託訊息") }, Modifier.padding(top = 10.dp), kind = ButtonKind.LEAF, icon = "memo", small = true) } }
                JobTools(vm, b, extra)
                Spacer(Modifier.height(8.dp))
            }
            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (now > 0 && b.sealedAt.isBlank()) NookButton("退回上一步", { vm.exec { setBountyStage(b.id, flow[now - 1]) } }, kind = ButtonKind.GHOST, small = true)
                if (b.sealedAt.isBlank()) NookButton(
                    when (flow[now]) { BountyStage.ACCEPTED -> if (b.depositTwd <= 0L || b.depositPaid) "下一步" else "收到訂金了"; BountyStage.PAID -> "結案，蓋蠟印"; BountyStage.FINAL -> "收到尾款了"; else -> "到「${BountyStage.label(flow[now + 1])}」" },
                    {
                        SoundFx.play(Cue.RECEIPT)
                        when (flow[now]) {
                            BountyStage.POSTED -> vm.exec { acceptBounty(b.id) }
                            BountyStage.ACCEPTED -> vm.exec { if (b.depositTwd <= 0 || b.depositPaid) setBountyStage(b.id, BountyStage.DEPOSIT); val n = receiveDeposit(b.id); if (n > 0) LifaMessenger.banner("定金 ${GameMath.formatNt(n)} 入帳", "公會木板", "wallet") }
                            BountyStage.FINAL -> vm.exec { receiveFinalPayment(b.id); setBountyStage(b.id, BountyStage.PAID) }
                            BountyStage.PAID -> { vm.act("交件：" + b.title, "seal", popup = true, title = "已記下交件") { sealBounty(b.id) }; onClose() }
                            else -> vm.exec { setBountyStage(b.id, flow[now + 1]) }
                        }
                    }, Modifier.weight(1f), kind = ButtonKind.LEAF, icon = if (flow[now] == BountyStage.PAID) "seal" else "chev", big = true,
                )
            }
        }
    }
}
