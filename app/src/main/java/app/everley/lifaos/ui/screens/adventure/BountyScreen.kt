// File: app/src/main/java/app/everley/lifaos/ui/screens/adventure/BountyScreen.kt
package app.everley.lifaos.ui.screens.adventure

import app.everley.lifaos.data.repository.sample
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.everley.lifaos.ui.components.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.LifaShape
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

/**
 * 公會木板（網頁版）：釘在軟木板上的委託單。揭榜時紙會撕開，交件時蓋上蠟印，
 * 尾款自動記進帳本、發放星輝印章。原生版多了定金與「畫圖中」兩個階段。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BountyScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val whole = vm.rows("bounties") { it.bountyDao().observeAll() }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val pr = remember { ctx.getSharedPreferences("lifa_jobs", 0) }
    var view by remember { mutableStateOf(pr.getString("view", "kanban") ?: "kanban") }
    // 看板和照截稿是真的案子；木板是公會委託，寫給自己和角色的
    val list = whole.filter { if (view == "wood") it.kind == "creative" else it.kind != "creative" }; val samples = whole.filter { it.sample }
    val player by vm.player.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<BountyEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var tearing by remember { mutableStateOf<BountyEntity?>(null) }
    var sealing by remember { mutableStateOf<BountyEntity?>(null) }
    val posted = list.filter { it.stage == BountyStage.POSTED && it.sealedAt.isBlank() }.sortedBy { it.due.ifBlank { "9999" } }
    val doing = list.filter { it.stage != BountyStage.POSTED && it.sealedAt.isBlank() }.sortedBy { it.due.ifBlank { "9999" } }
    var flow by rememberSaveable { mutableStateOf(scope.sub) }
    val sealed = list.filter { it.sealedAt.isNotBlank() }.sortedByDescending { it.sealedAt }

    val walk = app.everley.lifaos.ui.screens.common.walkOn(vm, app.everley.lifaos.ui.screens.common.FirstWalk.JOB)
    app.everley.lifaos.ui.components.Thumb("新的案子") { creating = true }
    ScreenList {
        item(key = "view") { SegTabs(listOf(ChipOption("kanban", "真的案子", "grid"), ChipOption("due", "照截稿", "calendar"), ChipOption("wood", "公會委託", "pin")), view, { view = it; pr.edit().putString("view", it).apply() }) }
        if (view != "wood") {
            item(key = "commission_overview") { app.everley.lifaos.ui.screens.studio.CommissionOverview(whole, { flow = it }, { scope.open("wallet") }) }
            val live = list.filter { it.sealedAt.isBlank() }
            if (samples.isNotEmpty()) item(key = "kb_sample") { LifaCard(accent = p.star) { Text("有 ${samples.size} 件是一開始附的範例", style = MaterialTheme.typography.titleMedium, color = p.ink); Hint("範例不算進客戶和收入。看懂怎麼用之後，可以一次收掉。"); NookButton("收掉範例", { vm.undoable("收掉 ${samples.size} 件範例", "x") { samples.forEach { delete(it) } } }, Modifier.padding(top = 10.dp), kind = ButtonKind.SOFT, icon = "x", small = true) } }
            if (walk) item(key = "walk") { app.everley.lifaos.ui.screens.common.FirstSteps(vm, app.everley.lifaos.ui.screens.common.FirstWalk.JOB, scope.open) }
            if (live.isEmpty()) item(key = "kb_none") { EmptyState("手上沒有案子，可以休息，也可以去作品集整理一下。", icon = "seal") }
            else if (view == "kanban") item(key = "kb") { app.everley.lifaos.ui.screens.studio.JobKanban(vm, list, { flow = it.id }, { editing = it }, { sealing = it }) }
            else live.sortedBy { it.due.ifBlank { "9999" } }.forEach { b -> item(key = "du_" + b.id) { ListRow(b.title, subtitle = listOf(b.client, BountyStage.label(b.stage), if (b.due.isBlank()) "沒寫截稿" else b.due).filter { it.isNotBlank() }.joinToString("・"), icon = "seal", iconTint = p.wood, onClick = { flow = b.id }, trailing = { IconCircleButton("edit", "編輯", { editing = b }, size = 38.dp, background = p.surface2) }) } }
            if (live.isNotEmpty() && view == "kanban") item(key = "kb_hint") { Hint("按住卡片，拖到下一欄。點一下看這個階段要做什麼、可以直接複製的訊息。") }
            if (sealed.isNotEmpty()) { item(key = "kb_sealed") { SectionHeader("結案的 ${sealed.size}") { NookButton("看收入", { scope.open("income") }, kind = ButtonKind.GHOST, small = true) } }; sealed.take(8).forEach { b -> item(key = "sd_" + b.id) { ListRow(b.title, subtitle = listOf(b.client, TimeUtil.friendly(b.sealedAt)).filter { it.isNotBlank() }.joinToString("・"), icon = "check", iconTint = p.leaf, onClick = { editing = b }, trailing = { if (b.priceTwd > 0) Text(GameMath.formatNt(b.priceTwd), style = MaterialTheme.typography.titleSmall, color = p.inkOf(p.leaf)) }) } } }
            return@ScreenList
        }
        item {
            LifaCard(accent = p.wood) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LifaIcon("pin", null, size = 26.dp, tint = p.inkOf(p.wood))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("公會委託", style = MaterialTheme.typography.titleMedium, color = p.ink)
                        Hint("寫給自己、角色和霖蘅的創作邀請。揭榜接下，完成後蓋上蠟印，會發放${Currency.seals}。真的案子在「真的案子」那一格。")
                    }
                }
                if (sealed.isNotEmpty()) Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TagChip("累計 ${player.stats["bountiesSealed"] ?: sealed.size} 件", icon = "seal", accent = p.sakura)
                    TagChip("累計收入 ${GameMath.formatNt(sealed.sumOf { if (it.finalPaid) it.priceTwd else if (it.depositPaid) it.depositTwd else 0L })}", icon = "wallet", accent = p.leaf)
                }
            }
        }
        item { SectionHeader("公告欄（待揭榜）") { Hint("${posted.size} 張") } }
        item { Board(posted, "木板空空的，貼一張新的吧。") { b, i -> Notice(vm, b, i, { editing = b }, onTear = { tearing = b }, onSeal = {}) } }
        item { SectionHeader("進行中") { Hint("${doing.size} 張") } }
        item { Board(doing, "還沒有接下的委託。") { b, i -> Notice(vm, b, i, { editing = b }, onTear = {}, onSeal = { sealing = b }, onFlow = { flow = b.id }) } }
        item { AddTile("貼一張新委託單", { creating = true }) }
        if (sealed.isNotEmpty()) {
            item { SectionHeader("蠟印存檔") { Hint("累計 ${sealed.size} 件") } }
            item { Board(sealed.take(12), "") { b, i -> Notice(vm, b, i, { editing = b }, onTear = {}, onSeal = {}) } }
        }
    }

    list.firstOrNull { it.id == flow }?.let { b -> app.everley.lifaos.ui.screens.studio.CommissionFlow(vm, b) { flow = "" } }
    tearing?.let { b -> TearStage(b.title) { tearing = null; vm.exec { acceptBounty(b.id); LifaMessenger.banner("接下「${b.title}」，加油，慢慢來", "公會木板", "pin") } } }
    sealing?.let { b -> WaxStage { sealing = null; vm.act("蠟印交件：${b.title}", "seal", popup = true, title = "蠟印送達！") { sealBounty(b.id) } } }
    if (creating || editing != null) BountyEditor(vm, editing, view == "wood") { creating = false; editing = null }
}

/** 軟木板：兩欄釘滿紙條。 */
@Composable
private fun Board(list: List<BountyEntity>, empty: String, note: @Composable (BountyEntity, Int) -> Unit) {
    val p = LifaTheme.colors
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.mix(p.wood, if (p.isDark) 0.35f else 0.42f)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (list.isEmpty()) Text(empty, style = MaterialTheme.typography.bodySmall, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp))
        list.chunked(2).forEachIndexed { r, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEachIndexed { c, b -> Box(Modifier.weight(1f)) { note(b, r * 2 + c) } }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Notice(vm: LifaViewModel, b: BountyEntity, i: Int, onEdit: () -> Unit, onTear: () -> Unit, onSeal: () -> Unit, onFlow: () -> Unit = {}) {
    val p = LifaTheme.colors
    val rot = ((i * 37) % 7 - 3) * 0.7f
    val done = b.sealedAt.isNotBlank()
    val paper = if (p.isDark) p.surface else if (b.kind == "commission") Color(0xFFFFFBF0) else Color(0xFFFFF3F7)
    Column(Modifier.graphicsLayer { rotationZ = rot }.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(paper).clickable(role = Role.Button, onClick = onEdit).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Box(Modifier.align(Alignment.CenterHorizontally).size(14.dp).clip(CircleShape).background(if (done) p.leaf else p.coral)) { Box(Modifier.padding(3.dp).size(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.7f))) }
        Text(if (b.kind == "commission") "委託" else if (b.kind == "adopt") "領養" else if (b.kind == "species") "物種" else "創作", style = MaterialTheme.typography.labelSmall, color = p.inkOf(p.wood))
        Text(b.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, lineHeight = 20.sp), color = p.ink, maxLines = 3, overflow = TextOverflow.Ellipsis)
        val meta = listOf(b.client, b.platform, if (b.due.isNotBlank()) "截止 ${b.due.drop(5)}" else "").filter { it.isNotBlank() }.joinToString("・")
        if (meta.isNotBlank()) Hint(meta, Modifier.padding(top = 2.dp))
        FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (b.priceTwd > 0) TagChip(GameMath.formatNt(b.priceTwd), icon = "wallet", accent = p.leaf)
            TagChip("${b.rewardBells}", icon = "bells", accent = p.wood)
            if (b.rewardSeals > 0) TagChip("${b.rewardSeals}", icon = "star", accent = p.star)
            if (b.depositPaid && !done) TagChip("定金已收", icon = "check", accent = p.leaf)
            if (!done && b.stage != BountyStage.POSTED) TagChip("${BountyStage.flow.indexOf(b.stage) + 1}/8", icon = "brush", accent = p.sakura)
        }
        Spacer(Modifier.height(8.dp))
        when {
            done -> Row(verticalAlignment = Alignment.CenterVertically) { app.everley.lifaos.ui.art.SealArt(size = 34.dp); Spacer(Modifier.width(6.dp)); Hint("已送達\n${TimeUtil.friendly(b.sealedAt)}") }
            b.stage == BountyStage.POSTED -> NookButton("揭榜", onTear, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "check", small = true, cue = Cue.TAP)
            else -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (b.depositTwd > 0 && !b.depositPaid) NookButton("收到定金", { vm.exec { val n = receiveDeposit(b.id); if (n > 0) LifaMessenger.banner("定金 ${GameMath.formatNt(n)} 入帳", "公會木板", "wallet") } }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "wallet", small = true)
                NookButton("${BountyStage.label(b.stage)}・看下一步", onFlow, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "chat", small = true)
                NookButton("交件・蓋蠟印", onSeal, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "seal", small = true)
            }
        }
    }
}

/** 揭榜：紙從中間撕開。 */
@Composable
private fun TearStage(title: String, onDone: () -> Unit) {
    val p = LifaTheme.colors
    val t = remember { Animatable(0f) }
    val on = LifaTheme.motion.enabled
    LaunchedEffect(Unit) { SoundFx.play(Cue.BOUNTY); if (on) { kotlinx.coroutines.delay(320); t.animateTo(1f, tween(760, easing = FastOutSlowInEasing)); kotlinx.coroutines.delay(260) } else kotlinx.coroutines.delay(500); onDone() }
    StageOverlay({}) {
        Row(Modifier.width(240.dp).height(170.dp)) {
            listOf(-1f, 1f).forEach { side ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().graphicsLayer { translationX = side * t.value * 90.dp.toPx(); rotationZ = side * t.value * 16f; alpha = 1f - t.value * 0.6f }
                        .clip(if (side < 0) RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp) else RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp)).background(Color(0xFFFFF7E3)),
                    contentAlignment = if (side < 0) Alignment.CenterEnd else Alignment.CenterStart,
                ) { Text(title, style = MaterialTheme.typography.titleLarge, color = Color(0xFF5A4520), maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 6.dp)) }
            }
        }
        Text("揭榜！", style = MaterialTheme.typography.displaySmall, color = p.star, modifier = Modifier.padding(top = 18.dp))
    }
}

/** 交件：蠟印從上面落下來，啪一聲壓在信封上。 */
@Composable
private fun WaxStage(onDone: () -> Unit) {
    val p = LifaTheme.colors
    val t = remember { Animatable(0f) }
    val on = LifaTheme.motion.enabled
    LaunchedEffect(Unit) {
        if (on) { kotlinx.coroutines.delay(260); t.animateTo(1f, tween(420, easing = FastOutLinearInEasing)); SoundFx.play(Cue.STAMP); kotlinx.coroutines.delay(850) } else { t.snapTo(1f); SoundFx.play(Cue.STAMP); kotlinx.coroutines.delay(700) }
        onDone()
    }
    StageOverlay({}) {
        Box(Modifier.size(260.dp, 180.dp), contentAlignment = Alignment.Center) {
            app.everley.lifaos.ui.art.SvgArt("""<svg viewBox="0 0 260 180"><rect x="6" y="10" width="248" height="160" rx="16" fill="#FFF7E3"/><path d="M8 26l122 76L252 26" fill="none" stroke="#E9D2B1" stroke-width="5" stroke-linejoin="round"/><path d="M8 162l88-74M252 162l-88-74" stroke="#F2E2C6" stroke-width="4"/></svg>""", Modifier.fillMaxSize(), animated = false)
            app.everley.lifaos.ui.art.SealArt(WAX_SIZE, Modifier.graphicsLayer { val v = t.value; scaleX = 2.6f - 1.6f * v; scaleY = scaleX; alpha = v; rotationZ = (1f - v) * -40f })
        }
        Text("蓋下蠟印，交件完成", style = MaterialTheme.typography.titleLarge, color = p.star, modifier = Modifier.padding(top = 18.dp))
    }
}
private val WAX_SIZE = 84.dp

@Composable
private fun BountyEditor(vm: LifaViewModel, b: BountyEntity?, board: Boolean, onClose: () -> Unit) {
    val accounts = vm.rows("accounts") { it.accountDao().observeAll() }
    val base = b ?: BountyEntity(id = TimeUtil.newId("bt"), title = "", kind = if (board) "creative" else "commission")
    CrudSheet(
        title = if (b == null) "貼一張委託" else "編輯委託",
        fields = listOf(
            FieldSpec.Text("title", "委託名稱", required = true, placeholder = "例如：半身 Q 版角色設計"),
            FieldSpec.Text("client", "委託人／來源", placeholder = "客人名字或「自己」"),
            FieldSpec.Pick("kind", "類型", listOf(Option("commission", "接案委託"), Option("adopt", "領養／設計"), Option("species", "物種設計"), Option("creative", "自發創作"), Option("other", "其他"))),
            FieldSpec.Text("platform", "平台", placeholder = "賣貨便、duidui……"),
            FieldSpec.Number("priceTwd", "總價（台幣）", max = 1_000_000.0), FieldSpec.Number("depositTwd", "定金（台幣）", max = 1_000_000.0),
            FieldSpec.Toggle("depositPaid", "定金已收"), FieldSpec.Date("due", "希望交件日"),
            FieldSpec.Pick("accountId", "入帳帳戶", listOf(Option("", "預設帳戶"), Option(app.everley.lifaos.data.repository.SPLIT_JARS, "照比例分進三個罐子")) + accounts.map { Option(it.id, it.name) }),
            FieldSpec.Number("rewardBells", "獎勵鈴錢", max = 99_999.0), FieldSpec.Number("rewardTickets", "獎勵扭蛋券", max = 99.0), FieldSpec.Number("rewardSeals", "獎勵星輝印章", max = 99.0),
            FieldSpec.Text("note", "備註", multiline = true),
        ),
        initial = mapOf(
            "title" to base.title, "client" to base.client, "kind" to base.kind, "platform" to base.platform, "priceTwd" to base.priceTwd, "depositTwd" to base.depositTwd, "due" to base.due,
            "accountId" to base.accountId, "rewardBells" to base.rewardBells, "rewardTickets" to base.rewardTickets, "rewardSeals" to base.rewardSeals, "depositPaid" to base.depositPaid, "note" to base.note,
        ),
        onDismiss = onClose, icon = "pin", isNew = b == null, form = if (board) "bounty_board" else "bounty", recall = setOf("kind", "platform", "priceTwd", "depositTwd", "accountId", "rewardBells", "rewardTickets", "rewardSeals"),
        onSave = { v ->
            vm.save(
                base.copy(
                    title = v.str("title").trim(), client = v.str("client"), kind = v.str("kind").ifBlank { "commission" }, platform = v.str("platform"), priceTwd = v.long("priceTwd"), depositTwd = v.long("depositTwd"),
                    due = v.str("due"), accountId = v.str("accountId"), rewardBells = v.int("rewardBells"), rewardTickets = v.int("rewardTickets"), rewardSeals = v.int("rewardSeals"), depositPaid = v.bool("depositPaid"), note = v.str("note"),
                ),
                v.str("title").trim(),
            )
            null
        },
        onDelete = b?.let { { vm.delete(it) } },
    )
}
