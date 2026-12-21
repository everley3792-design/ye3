// File: app/src/main/java/app/everley/lifaos/ui/screens/shop/FortuneScreen.kt
package app.everley.lifaos.ui.screens.shop

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.OmikujiSlipEntity
import app.everley.lifaos.data.local.entity.WheelEntity
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.SpinOutcome
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaMessenger
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.bool
import app.everley.lifaos.ui.components.list
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

private val WHEEL_COLORS = listOf("#9DFFB0", "#81F1F7", "#FFF563", "#FDC0C7", "#B8A7E8", "#F7A48B", "#7FCBEA", "#E8C27A")

/** 轉盤與籤詩：選擇困難時交給命運；排除清單裡的食物會自動拿掉。 */
@Composable
fun FortuneScreen(scope: AppScope) {
    var tab by rememberSaveable { mutableStateOf("wheel") }
    Column {
        ChoiceChipRow(listOf(ChipOption("wheel", "命運轉盤", "wheel"), ChipOption("omikuji", "神社籤詩", "scroll")), tab, { tab = it }, Modifier.padding(horizontal = 8.dp))
        if (tab == "wheel") WheelTab(scope.vm) else OmikujiTab(scope.vm)
    }
}

@Composable
private fun WheelTab(vm: LifaViewModel) {
    val p = LifaTheme.colors
    val wheels by vm.wheels.collectAsStateWithLifecycle()
    var sel by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<WheelEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf<List<String>>(emptyList()) }
    var last by remember { mutableStateOf<SpinOutcome.Spun?>(null) }
    var spinning by remember { mutableStateOf(false) }
    val angle = remember { Animatable(0f) }
    val motion = LifaTheme.motion
    val w = wheels.firstOrNull { it.id == sel } ?: wheels.firstOrNull()
    val labels = if (last != null && shown.isNotEmpty()) shown else w?.items?.map { GameMath.parseWheelItem(it).first }.orEmpty()

    LaunchedEffect(w?.id) { last = null; shown = emptyList() }
    LaunchedEffect(Unit) {
        vm.spins.collect { r ->
            shown = r.shown
            val n = r.shown.size.coerceAtLeast(1)
            val seg = 360f / n
            // 指針在正上方：讓第 index 格的中心轉到 -90°
            val targetMod = (360f - (r.index * seg + seg / 2)).mod(360f)
            val base = angle.value - angle.value.mod(360f)
            val target = base + 360f * 5 + targetMod
            spinning = true
            if (motion.enabled) angle.animateTo(target, tween(2600, easing = FastOutSlowInEasing)) else angle.snapTo(target)
            spinning = false
            last = r
            SoundFx.play(Cue.CHORD)
            LifaMessenger.banner("轉到了：${r.label}" + if (r.bells > 0) "（+${r.bells} 鈴錢）" else "", w?.name ?: "命運轉盤", "wheel")
        }
    }

    ScreenList {
        item { ChoiceChipRow(wheels.map { ChipOption(it.id, it.name) }, w?.id.orEmpty(), { sel = it }) }
        if (w == null) item { EmptyState("還沒有轉盤。", icon = "wheel", action = { NookButton("新增轉盤", { creating = true }, icon = "plus") }) }
        w?.let { wh ->
            item(key = "wheel_" + wh.id) {
                LifaCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(wh.name, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f))
                        IconCircleButton("edit", "編輯轉盤", { editing = wh }, size = 40.dp, background = p.surface2)
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                        WheelDial(labels, angle.value, Modifier.widthIn(max = 320.dp).fillMaxWidth().aspectRatio(1f).padding(top = 14.dp))
                        Pointer(Modifier.width(28.dp).height(30.dp))
                    }
                    last?.let { r ->
                        Text("結果：${r.label}", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.padding(top = 8.dp))
                        if (r.filteredOut.isNotEmpty()) Text("已避開：${r.filteredOut.joinToString("、")}", style = MaterialTheme.typography.bodySmall, color = p.ink3)
                    }
                    Spacer(Modifier.height(10.dp))
                    NookButton(if (spinning) "轉動中…" else "轉一下", { if (!spinning) vm.spin(wh.id) }, Modifier.fillMaxWidth(), kind = ButtonKind.STAR, icon = "wheel", big = true, enabled = !spinning, cue = Cue.POP)
                    Text("轉過 ${wh.spins} 次" + if (wh.filterFoods) "・會避開排除清單裡的食物" else "", style = MaterialTheme.typography.bodySmall, color = p.ink3, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
        item { NookButton("新增轉盤", { creating = true }, kind = ButtonKind.GHOST, icon = "plus") }
    }

    if (creating || editing != null) WheelEditor(vm, editing) { creating = false; editing = null }
}

@Composable
private fun WheelDial(labels: List<String>, angle: Float, modifier: Modifier) {
    val p = LifaTheme.colors
    val measurer = rememberTextMeasurer()
    val n = labels.size.coerceAtLeast(1)
    val ink = p.ink
    Canvas(modifier.semantics { contentDescription = "轉盤：" + labels.joinToString("、") }) {
        val r = size.minDimension / 2
        val c = Offset(size.width / 2, size.height / 2)
        val seg = 360f / n
        rotate(angle, c) {
            for (i in 0 until n) {
                drawArc(hexColor(WHEEL_COLORS[i % WHEEL_COLORS.size]), -90f + i * seg, seg, true, Offset(c.x - r, c.y - r), Size(r * 2, r * 2))
            }
            for (i in 0 until n) {
                drawArc(ink.copy(alpha = 0.35f), -90f + i * seg, seg, true, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(2.dp.toPx()))
                val mid = -90f + i * seg + seg / 2
                rotate(mid + 90f, c) {
                    val txt = labels.getOrElse(i) { "" }.let { if (it.length > 7) it.take(6) + "…" else it }
                    val layout = measurer.measure(txt, TextStyle(fontSize = if (n > 8) 11.sp else 13.sp, color = ink), overflow = TextOverflow.Clip, maxLines = 1)
                    drawText(layout, topLeft = Offset(c.x - layout.size.width / 2f, c.y - r * 0.82f))
                }
            }
        }
        drawCircle(p.surface, r * 0.14f, c)
        drawCircle(ink.copy(alpha = 0.5f), r * 0.14f, c, style = Stroke(3.dp.toPx()))
        drawCircle(ink.copy(alpha = 0.5f), r, c, style = Stroke(3.dp.toPx()))
    }
}

@Composable
private fun Pointer(modifier: Modifier) {
    val p = LifaTheme.colors
    Canvas(modifier) {
        val path = Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2, size.height); close() }
        drawPath(path, p.coral)
        drawPath(path, p.ink.copy(alpha = 0.5f), style = Stroke(2.dp.toPx()))
    }
}

@Composable
private fun WheelEditor(vm: LifaViewModel, w: WheelEntity?, onClose: () -> Unit) {
    val base = w ?: WheelEntity(id = TimeUtil.newId("wh"), name = "", filterFoods = false)
    CrudSheet(
        title = if (w == null) "新增轉盤" else "編輯轉盤",
        fields = listOf(
            FieldSpec.Text("name", "轉盤名稱", required = true, placeholder = "例如：晚餐吃什麼"),
            FieldSpec.Lines("items", "選項", hint = "一行一個；想讓某個選項更常出現，在後面加 *3"),
            FieldSpec.Toggle("filterFoods", "避開排除清單裡的食物"),
        ),
        initial = mapOf("name" to base.name, "items" to base.items, "filterFoods" to base.filterFoods),
        onDismiss = onClose, icon = "wheel", isNew = w == null,
        onSave = { v ->
            val items = v.list("items")
            if (items.size < 2) return@CrudSheet "至少放兩個選項，命運才有得選"
            vm.save(base.copy(name = v.str("name").trim(), items = items, filterFoods = v.bool("filterFoods")), v.str("name").trim())
            null
        },
        onDelete = w?.let { { vm.delete(it) } },
    )
}

@Composable
private fun OmikujiTab(vm: LifaViewModel) {
    val p = LifaTheme.colors
    val player by vm.player.collectAsStateWithLifecycle()
    val slips by vm.omikujiSlips.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<OmikujiSlipEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    val drewToday = player.omikujiDate == TimeUtil.todayKey()
    val today = slips.firstOrNull { it.id == player.omikujiSlipId }.takeIf { drewToday }

    ScreenList {
        item {
            LifaCard(accent = today?.let { hexColor(it.colorHex) } ?: p.star) {
                if (today != null) {
                    Text("今天的籤：${today.rank}", style = MaterialTheme.typography.titleLarge, color = p.ink)
                    if (today.text.isNotBlank()) Text(today.text, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.padding(top = 6.dp))
                    if (today.advice.isNotBlank()) Text(today.advice, style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 4.dp))
                } else {
                    Text("搖一搖籤筒", style = MaterialTheme.typography.titleLarge, color = p.ink)
                    Text("每天第一支免費。籤詩只說好聽的、可以做的事。", style = MaterialTheme.typography.bodySmall, color = p.ink2)
                }
                Spacer(Modifier.height(10.dp))
                NookButton(if (drewToday) "再抽一次（${rules.omikujiRetry} 鈴錢）" else "抽今天的籤", { vm.omikuji() }, Modifier.fillMaxWidth(), kind = ButtonKind.STAR, icon = "scroll", big = true)
            }
        }
        item { SectionHeader("籤筒裡的籤 ${slips.size}") { NookButton("新增", { creating = true }, kind = ButtonKind.GHOST, icon = "plus") } }
        slips.forEach { s ->
            item(key = s.id) { ListRow(s.rank + "　" + s.text.take(18), subtitle = s.advice.take(30), icon = "scroll", iconTint = hexColor(s.colorHex), onClick = { editing = s }) }
        }
    }

    if (creating || editing != null) {
        val base = editing ?: OmikujiSlipEntity(id = TimeUtil.newId("os"), rank = "小吉")
        CrudSheet(
            title = if (editing == null) "新增籤詩" else "編輯籤詩",
            fields = listOf(
                FieldSpec.Text("rank", "籤等", required = true, placeholder = "大吉、中吉、小吉、末吉……"),
                FieldSpec.Text("text", "籤文", multiline = true),
                FieldSpec.Text("advice", "今天可以做的一件小事", multiline = true),
                FieldSpec.ColorPick("colorHex", "顏色"),
            ),
            initial = mapOf("rank" to base.rank, "text" to base.text, "advice" to base.advice, "colorHex" to base.colorHex),
            onDismiss = { creating = false; editing = null }, icon = "scroll", isNew = editing == null,
            onSave = { v -> vm.save(base.copy(rank = v.str("rank").trim(), text = v.str("text"), advice = v.str("advice"), colorHex = v.str("colorHex").ifBlank { base.colorHex }), v.str("rank").trim()); null },
            onDelete = editing?.let { e -> { vm.delete(e) } },
        )
    }
}
