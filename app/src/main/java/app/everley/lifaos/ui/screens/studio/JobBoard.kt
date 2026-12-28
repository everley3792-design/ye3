// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/JobBoard.kt
package app.everley.lifaos.ui.screens.studio

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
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
import app.everley.lifaos.data.repository.*
import app.everley.lifaos.ui.screens.daily.recs
import app.everley.lifaos.ui.screens.tea.TeaField
import app.everley.lifaos.ui.screens.tea.TeaSheet
import kotlinx.coroutines.CoroutineStart
import kotlin.math.abs

/** 委託的時數、修改次數、語言都在同一筆；[JOBTIMER] 是正在跑的碼表。 */
private const val JOBTIMER = "jobtimer"
fun jobExtra(l: List<RecordEntity>, b: BountyEntity): RecordEntity = l.firstOrNull { it.id == "cx_${b.id}" } ?: RecordEntity("cx_${b.id}", Rec.COMMX, title = b.title, at = TimeUtil.nowIso())

/** 正在畫哪一張、從幾點開始。一次只跑一個。 */
suspend fun LifaRepository.jobTimer(b: BountyEntity): Double {
    val dao = database.recordDao(); val run = dao.getById(JOBTIMER)?.takeIf { it.state == "on" }; val now = TimeUtil.nowIso(); var min = 0.0
    if (run != null) {
        min = TimeUtil.parse(run.at)?.let { java.time.Duration.between(it, java.time.Instant.now()).toMinutes().toDouble() } ?: 0.0
        // 忘了關的時候，最多算十小時
        min = min.coerceAtMost(600.0)
        if (min >= 1) { val x = dao.getById("cx_${run.refId}") ?: RecordEntity("cx_${run.refId}", Rec.COMMX, title = run.title, at = now); dao.upsert(x.copy(num = x.num + min / 60, updatedAt = now)); dao.upsert(RecordEntity(TimeUtil.newId("wl"), "worklog", run.title, refId = run.refId, num = min, at = now)); recordFocus(min.toInt(), "job", "on:job:${run.refId}") }
        dao.upsert(run.copy(state = "off"))
    }
    if (run?.refId != b.id) dao.upsert(RecordEntity(JOBTIMER, "meta", b.title, refId = b.id, state = "on", at = now, updatedAt = now))
    return min
}

private fun money(v: Long) = GameMath.formatNt(v)
private fun dueText(b: BountyEntity): Pair<String, Int>? = runCatching { TimeUtil.daysBetween(TimeUtil.today(), java.time.LocalDate.parse(b.due.take(10))).toInt() }.getOrNull()?.let { n -> (when { n < 0 -> "原訂 ${b.due.drop(5)}"; n == 0 -> "今天交"; n == 1 -> "明天交"; else -> "還有 $n 天" }) to n }

/**
 * 案件看板：八個階段各一欄。按住卡片拖到別欄就換階段，拖到左右邊緣會自己捲。
 * 收訂金、結案這種會動到錢的，放手之後會先問一句。
 */
@Composable
fun JobKanban(vm: LifaViewModel, list: List<BountyEntity>, onOpen: (BountyEntity) -> Unit, onEdit: (BountyEntity) -> Unit, onSeal: (BountyEntity) -> Unit) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val co = rememberCoroutineScope(); val scroll = rememberScrollState()
    val live = list.filter { it.sealedAt.isBlank() }; val extras = vm.recs(Rec.COMMX); val run = vm.recs("meta").firstOrNull { it.id == JOBTIMER && it.state == "on" }
    var held by remember { mutableStateOf<BountyEntity?>(null) }; var at by remember { mutableStateOf(Offset.Zero) }; var grab by remember { mutableStateOf(Offset.Zero) }; var over by remember { mutableStateOf("") }
    val cols = remember { HashMap<String, Rect>() }; val cards = remember { HashMap<String, Rect>() }; var root by remember { mutableStateOf<LayoutCoordinates?>(null) }; var width by remember { mutableIntStateOf(1) }
    fun move(b: BountyEntity, to: String) {
        if (to == b.stage || to.isBlank()) return
        SoundFx.play(Cue.RECEIPT)
        when {
            to == BountyStage.DELIVERED -> onSeal(b)
            b.depositTwd > 0 && !b.depositPaid && BountyStage.flow.indexOf(to) >= 2 -> LifaMessenger.ask("「${b.title}」的訂金 ${money(b.depositTwd)} 收到了嗎？", listOf("收到了，記進帳本", "還沒，先移過去"), who = "接案") { i -> vm.exec { if (i == 0) receiveDeposit(b.id); setBountyStage(b.id, to) } }
            else -> vm.undoable("「${b.title}」到${BountyStage.label(to)}", "seal") { if (b.stage == BountyStage.POSTED) acceptBounty(b.id); setBountyStage(b.id, to) }
        }
    }
    LaunchedEffect(held) { while (held != null) { val x = at.x; val v = if (x < width * 0.14f) -14f else if (x > width * 0.86f) 14f else 0f; if (v != 0f) scroll.scrollBy(v); over = cols.entries.firstOrNull { it.value.contains(at) }?.key ?: cols.entries.minByOrNull { abs(it.value.center.x - at.x) }?.key.orEmpty(); delay(12) } }
    Box(Modifier.fillMaxWidth().onPlaced { root = it; width = it.size.width }) {
        Row(Modifier.horizontalScroll(scroll).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BountyStage.flow.forEachIndexed { i, st ->
                val l = live.filter { it.stage == st }.sortedBy { it.due.ifBlank { "9999" } }
                Column(
                    Modifier.width(188.dp).fillMaxHeight().heightIn(min = 220.dp).onGloballyPositioned { c -> root?.takeIf { it.isAttached }?.let { r -> cols[st] = r.localBoundingBoxOf(c, false) } }.clip(RoundedCornerShape(26.dp)).background(if (held != null && over == st) p.mix(p.star, 0.4f) else p.mix(p.wood, if (p.isDark) 0.28f else 0.24f)).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(24.dp).clip(CircleShape).background(p.surface), contentAlignment = Alignment.Center) { Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = p.ink2) }; Text(BountyStage.label(st), style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f).padding(start = 8.dp)); if (l.isNotEmpty()) Text(money(l.sumOf { it.priceTwd }), style = MaterialTheme.typography.labelSmall, color = p.ink2) }
                    l.forEach { b ->
                        key(b.id) {
                            val now by rememberUpdatedState(b); val ex = jobExtra(extras, b); val on = run?.refId == b.id
                            Box(
                                Modifier.fillMaxWidth().onGloballyPositioned { c -> root?.takeIf { it.isAttached }?.let { r -> cards[b.id] = r.localBoundingBoxOf(c, false) } }.graphicsLayer { alpha = if (held?.id == b.id) 0.25f else 1f }
                                    .semantics { customActions = listOfNotNull(BountyStage.flow.getOrNull(i + 1)?.let { n -> CustomAccessibilityAction("移到${BountyStage.label(n)}") { move(now, n); true } }) }
                                    .pointerInput(b.id) { detectDragGesturesAfterLongPress(onDragStart = { o -> Haptics.stamp(ctx); SoundFx.play(Cue.DRAG); grab = o; at = (cards[now.id]?.topLeft ?: Offset.Zero) + o; held = now }, onDrag = { c, d -> c.consume(); at += d }, onDragEnd = { val h = held; held = null; h?.let { move(it, over) } }, onDragCancel = { held = null }) },
                            ) { JobCard(b, ex, on, { onOpen(b) }) }
                        }
                    }
                    if (l.isEmpty()) Text(if (held != null) "放這裡" else "", style = MaterialTheme.typography.labelMedium, color = p.ink3, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 26.dp))
                }
            }
        }
        held?.let { b -> val den = LocalDensity.current; val lean by animateFloatAsState(-2.5f, label = "lean"); Box(Modifier.zIndex(3f).width(with(den) { (cards[b.id]?.width ?: 400f).toDp() }).graphicsLayer { translationX = at.x - grab.x; translationY = at.y - grab.y; rotationZ = lean; scaleX = 1.05f; scaleY = 1.05f }) { JobCard(b, jobExtra(extras, b), false, {}) } }
    }
}

@Composable
private fun JobCard(b: BountyEntity, x: RecordEntity, on: Boolean, onClick: () -> Unit) {
    val p = LifaTheme.colors; val d = dueText(b); val rev = x.d("rev").toIntOrNull() ?: 0
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (p.isDark) p.surface else Color(0xFFFFFBF0)).clickable(role = Role.Button, onClick = onClick).padding(12.dp)) {
        Text(b.title, style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (b.client.isNotBlank()) Hint(b.client + if (b.platform.isNotBlank()) "・${b.platform}" else "")
        if (d != null) Text(d.first, style = MaterialTheme.typography.labelMedium, color = if (d.second in 0..2) p.inkOf(p.orange) else p.ink2, modifier = Modifier.padding(top = 4.dp))
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Text(if (b.priceTwd > 0) money(b.priceTwd) else "還沒報價", style = MaterialTheme.typography.labelLarge, color = p.inkOf(p.leaf), modifier = Modifier.weight(1f)); if (on) LifaIcon("timer", "正在計時", size = 16.dp, tint = p.inkOf(p.orange)); if (x.num > 0) Text(" %.1f 時".format(x.num), style = MaterialTheme.typography.labelSmall, color = p.ink2); if (rev > 0) Text("　改 $rev", style = MaterialTheme.typography.labelSmall, color = p.ink2) }
    }
}

/** 委託頁裡的工作區：碼表、修改次數、報價單。 */
@Composable
fun JobTools(vm: LifaViewModel, b: BountyEntity, x: RecordEntity) {
    val p = LifaTheme.colors; val ctx = LocalContext.current; val run = vm.recs("meta").firstOrNull { it.id == JOBTIMER && it.state == "on" && it.refId == b.id }; val now = rememberNow(run != null, 1000)
    val sec = run?.let { r -> TimeUtil.parse(r.at)?.let { (now - it.toEpochMilli()) / 1000 } } ?: 0L; val rev = x.d("rev").toIntOrNull() ?: 0; val max = x.d("revMax").toIntOrNull() ?: 2; var quote by remember { mutableStateOf(false) }
    LifaCard(accent = if (run != null) p.orange else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(if (run != null) TimeUtil.mmss(sec * 1000) else "%.1f 小時".format(x.num), style = MaterialTheme.typography.headlineSmall, fontFamily = Fredoka, color = p.ink); Hint(if (x.num > 0.2 && b.priceTwd > 0) "目前每小時約 ${money((b.priceTwd / (x.num + sec / 3600.0)).toLong())}" else "按開始，畫完再按一次，時間會自己加起來") }
            NookButton(if (run != null) "停" else "開始畫", { vm.exec { val m = jobTimer(b); if (m >= 1) LifaMessenger.banner("記下 ${m.toInt()} 分鐘", b.title, "timer") }; SoundFx.play(if (run != null) Cue.OFF else Cue.ON) }, kind = if (run != null) ButtonKind.LEAF else ButtonKind.LEAF, icon = if (run != null) "pause" else "play")
        }
        Stepper((x.num * 2).toInt(), { v -> vm.save(x.copy(num = v / 2.0)) }, Modifier.fillMaxWidth().padding(top = 8.dp), min = 0, max = 800, label = "手動改時數")
    }
    LifaCard(accent = if (rev > max) p.coral else null) {
        Stepper(rev, { v -> vm.save(x.with("rev" to "$v")) }, Modifier.fillMaxWidth(), min = 0, max = 30, label = "改過 $rev 次（說好 $max 次）")
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(1, 2, 3, 5).forEach { n -> Chip("說好 $n 次", max == n, { vm.save(x.with("revMax" to "$n")) }) } }
        if (rev >= max) { val say = if (rev == max) "這是說好的最後一次修改了，之後再改會另外計算費用，先跟你說一聲。這次想調整的地方可以一次列給我，我會一起處理。" else "這次的修改超過原本說好的 $max 次了，追加的部分會另外收費。我先整理好要改的地方和金額給你看，你確認之後我再開始。"; Text(say, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.surface2).padding(12.dp)); NookButton("複製這段", { ShareOut.copy(ctx, say, "修改次數") }, Modifier.padding(top = 8.dp), kind = ButtonKind.SOFT, icon = "copy", small = true) }
    }
    var file by remember { mutableStateOf(false) }
    NookButton("專案夾：需求、修改、交件、結案", { file = true }, Modifier.fillMaxWidth(), kind = ButtonKind.LEAF, icon = "folder")
    NookButton("報價單／收款單", { quote = true }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, icon = "scroll")
    if (file) CaseFileDialog(vm, b.id) { file = false }
    if (quote) QuoteSheet(vm, b) { quote = false }
}
