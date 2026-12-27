// File: app/src/main/java/app/everley/lifaos/ui/screens/shop/FortuneScreen.kt
package app.everley.lifaos.ui.screens.shop

import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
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
import app.everley.lifaos.ui.theme.calmer
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil

private val WHEEL_COLORS = listOf("#9DFFB0", "#81F1F7", "#FFF563", "#FDC0C7", "#B8A7E8", "#F7A48B", "#7FCBEA", "#E8C27A")

/** 神社轉盤（網頁版同一頁）：上面是每日一籤的神社，下面是幸運轉盤，再下面是最近的決定。 */
@Composable
fun FortuneScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val player by vm.player.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    val slips by vm.omikujiSlips.collectAsStateWithLifecycle()
    val wheels by vm.wheels.collectAsStateWithLifecycle()
    val spins = vm.rows("wheelSpins") { it.wheelSpinDao().observeAll() }
    var sel by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<WheelEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var drawn by remember { mutableStateOf<OmikujiOutcome.Drawn?>(null) }
    val drewToday = player.omikujiDate == TimeUtil.todayKey()
    val slip = slips.firstOrNull { it.id == player.omikujiSlipId }.takeIf { drewToday }
    val w = wheels.firstOrNull { it.id == sel } ?: wheels.firstOrNull()
    LaunchedEffect(Unit) { vm.omikujiDraws.collect { SoundFx.play(Cue.STAMP); drawn = it } }

    ScreenList {
        item {
            LifaCard(accent = p.coral) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    app.everley.lifaos.ui.art.SvgArt(TORII, Modifier.size(64.dp, 56.dp), animated = false)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("神社抽籤", style = MaterialTheme.typography.titleLarge, color = p.ink)
                        Hint("每天一次免費。結果只有「好」和「更好」，抽到什麼都是祝福。")
                    }
                }
                NookButton(if (drewToday) "再抽（${rules.omikujiRetry} ${rules.bellsName}）" else "抽今日籤", { vm.omikuji() }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = if (drewToday) ButtonKind.SOFT else ButtonKind.PRIMARY, icon = "sparkle", big = !drewToday)
                if (slip != null) SlipPaper(slip, Modifier.padding(top = 12.dp))
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    NookButton("籤詩列表", { scope.open("slipList") }, kind = ButtonKind.GHOST, icon = "list", small = true)
                    Spacer(Modifier.weight(1f))
                    Hint("累計抽籤 ${player.stats["fortuneDraws"] ?: 0} 次")
                }
            }
        }
        item { SectionHeader("幸運轉盤") { NookButton("新轉盤", { creating = true }, kind = ButtonKind.SOFT, icon = "plus", small = true) } }
        if (wheels.isNotEmpty()) item { ChoiceChipRow(wheels.map { ChipOption(it.id, it.name) }, w?.id.orEmpty(), { sel = it }) }
        if (w == null) item { EmptyState("還沒有轉盤。", icon = "wheel") }
        else item(key = "wheel") { WheelCard(vm, w, rules) { editing = w } }
        if (spins.isNotEmpty()) {
            item { SectionHeader("最近的決定") }
            spins.sortedByDescending { it.at }.take(6).forEach { h -> item(key = h.id) { ListRow(h.result, subtitle = "${h.wheelName}・${TimeUtil.friendly(h.at)}", icon = "wheel", iconTint = p.star) } }
        }
    }

    drawn?.let { d -> OmikujiStage(d) { drawn = null } }
    if (creating || editing != null) WheelEditor(vm, editing) { creating = false; editing = null }
}

private const val TORII = """<svg viewBox="0 0 80 70"><path d="M4 12q36 8 72 0l2 9q-38 7-76 0z" fill="#EF6F61"/><rect x="10" y="30" width="60" height="7" rx="3" fill="#EF6F61"/><path d="M20 20l-4 46h9l3-46zM60 20l4 46h-9l-3-46z" fill="#D9534A"/><rect x="34" y="20" width="12" height="13" rx="3" fill="#FFD93D"/></svg>"""

/** 一張籤詩：左邊一條籤等色，中間直排的籤等。 */
@Composable
private fun SlipPaper(s: OmikujiSlipEntity, modifier: Modifier = Modifier, big: Boolean = false) {
    val p = LifaTheme.colors
    val c = hexColor(s.colorHex)
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (p.isDark) p.surface2 else Color(0xFFFFFDF6)).border(3.dp, p.mix(c, 0.6f), RoundedCornerShape(18.dp)).padding(if (big) 20.dp else 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(s.rank, style = if (big) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineMedium, color = p.inkOf(c))
        if (s.text.isNotBlank()) Text(s.text, style = MaterialTheme.typography.bodyLarge, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        if (s.advice.isNotBlank()) Text(s.advice, style = MaterialTheme.typography.bodySmall, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
    }
}

/** 搖籤筒：先晃一秒，籤詩再從下面浮上來。 */
@Composable
private fun OmikujiStage(d: OmikujiOutcome.Drawn, onDone: () -> Unit) {
    val on = LifaTheme.motion.enabled
    val shake = remember { Animatable(0f) }
    var shown by remember { mutableStateOf(!on) }
    LaunchedEffect(Unit) {
        if (on) { SoundFx.play(Cue.SHUFFLE); SoundFx.later(420, Cue.SHUFFLE, rate = 1.06f, gain = 0.8f); shake.animateTo(1f, tween(1100, easing = LinearEasing)); shown = true }
        SoundFx.play(Cue.CHEST)
    }
    StageOverlay(onDone) {
        val k = shake.value
        app.everley.lifaos.ui.art.SvgArt(
            """<svg viewBox="0 0 120 150"><g class="sticks"><rect x="44" y="10" width="5" height="50" rx="2" fill="#F7E3B2"/><rect x="56" y="4" width="5" height="56" rx="2" fill="#F7E3B2"/><rect x="68" y="12" width="5" height="48" rx="2" fill="#F7E3B2"/></g><rect x="30" y="40" width="60" height="100" rx="10" fill="#E0A048"/><rect x="30" y="40" width="60" height="16" rx="8" fill="#C98A3F"/><text x="60" y="104" text-anchor="middle" font-size="22" font-weight="900" fill="#fff">籤</text></svg>""",
            Modifier.size(120.dp, 150.dp).graphicsLayer { rotationZ = if (k in 0.001f..0.999f) kotlin.math.sin(k * 40f) * 14f else 0f }, animated = false,
        )
        if (shown) {
            SlipPaper(d.slip, Modifier.widthIn(max = 340.dp).padding(top = 14.dp), big = true)
            NookButton("收下籤詩（+${d.bells} 鈴錢）", onDone, Modifier.padding(top = 16.dp), kind = ButtonKind.STAR, big = true, icon = "check")
        } else Text("嘩啦、嘩啦……", style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.padding(top = 18.dp))
    }
}

@Composable
private fun WheelCard(vm: LifaViewModel, w: WheelEntity, rules: GameRulesEntity, onEdit: () -> Unit) {
    val p = LifaTheme.colors
    var shown by remember(w.id) { mutableStateOf<List<String>>(emptyList()) }
    var last by remember(w.id) { mutableStateOf<SpinOutcome.Spun?>(null) }
    var spinning by remember { mutableStateOf(false) }
    val angle = remember(w.id) { Animatable(0f) }
    val motion = LifaTheme.motion
    val parsed = remember(w.items) { w.items.map { GameMath.parseWheelItem(it) } }
    val slices = remember(parsed, shown) { if (shown.isEmpty()) parsed else shown.map { s -> parsed.firstOrNull { it.first == s } ?: (s to 1) } }

    LaunchedEffect(w.id, parsed) {
        vm.spins.collect { r ->
            shown = r.shown
            val ws = r.shown.map { s -> (parsed.firstOrNull { it.first == s }?.second ?: 1).toFloat() }
            val total = ws.sum().coerceAtLeast(1f)
            val center = (ws.take(r.index).sum() + (ws.getOrNull(r.index) ?: 1f) / 2) / total * 360f
            val target = angle.value - angle.value.mod(360f) + 360f * 6 + (360f - center).mod(360f)
            spinning = true
            if (motion.enabled) coroutineScope {
                // 指針每掃過一格就「喀」一聲，越轉越慢
                val edges = ws.runningFold(0f) { a, b -> a + b }.drop(1).map { it / total * 360f }
                val ticks = launch {
                    var was = -1
                    snapshotFlow { val at = (360f - angle.value.mod(360f)).mod(360f); edges.indexOfFirst { at < it } }.collect { if (it != was) { if (was >= 0) SoundFx.play(Cue.WHEEL_TICK, rate = 1f + (it % 3) * 0.05f); was = it } }
                }
                angle.animateTo(target, tween(4200, easing = CubicBezierEasing(.12f, .7f, .1f, 1f)))
                ticks.cancel()
            } else angle.snapTo(target)
            spinning = false
            last = r
            SoundFx.play(Cue.WHEEL_STOP)
            LifaMessenger.say("轉盤停在了：\n「${r.label}」\n就這個吧！（+${r.bells} 鈴錢）", who = "幸運轉盤")
        }
    }
    LifaCard {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            WheelDial(slices, { angle.value }, Modifier.widthIn(max = 320.dp).fillMaxWidth().aspectRatio(1f).padding(top = 14.dp))
            Pointer(Modifier.width(28.dp).height(30.dp))
        }
        NookButton(if (spinning) "轉動中…" else "轉！", { if (!spinning) vm.spin(w.id) }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.PRIMARY, icon = "refresh", big = true, enabled = !spinning, cue = Cue.CLOCK)
        last?.takeIf { it.filteredOut.isNotEmpty() }?.let { Hint("已避開：${it.filteredOut.joinToString("、")}", Modifier.padding(top = 6.dp)) }
        Hint("選擇癱瘓的時候，交給轉盤決定。每次附贈 ${rules.wheelMin}～${rules.wheelMax} ${rules.bellsName}。轉過 ${w.spins} 次${if (w.filterFoods) "，會避開排除清單裡的食物" else ""}。", Modifier.padding(top = 8.dp))
        NookButton("編輯選項", onEdit, Modifier.align(Alignment.CenterHorizontally), kind = ButtonKind.GHOST, icon = "edit", small = true)
    }
}

/** 依權重分格的轉盤；角度只在繪製時讀，轉動時不重組。 */
@Composable
private fun WheelDial(slices: List<Pair<String, Int>>, angle: () -> Float, modifier: Modifier) {
    val p = LifaTheme.colors
    val measurer = rememberTextMeasurer()
    val total = slices.sumOf { it.second }.coerceAtLeast(1)
    val n = slices.size
    val ink = Color(0xFF352F55)
    val texts = remember(slices, app.everley.lifaos.ui.i18n.Lang.en) { slices.map { (raw, _) -> val l = app.everley.lifaos.ui.i18n.Lang.t(raw); measurer.measure(if (l.length > 7) l.take(6) + "…" else l, TextStyle(fontSize = if (n > 8) 11.sp else 13.sp, fontWeight = FontWeight.Bold, color = ink), maxLines = 1) } }
    Canvas(modifier.semantics { contentDescription = "轉盤：" + slices.joinToString("、") { it.first } }) {
        val r = size.minDimension / 2
        val c = Offset(size.width / 2, size.height / 2)
        val box = Offset(c.x - r, c.y - r)
        val sz = Size(r * 2, r * 2)
        rotate(angle(), c) {
            var a = -90f
            slices.forEachIndexed { i, (_, wt) ->
                val sweep = wt * 360f / total
                drawArc(hexColor(WHEEL_COLORS[i % WHEEL_COLORS.size]).calmer(), a, sweep, true, box, sz)
                drawArc(Color.White, a, sweep, true, box, sz, style = Stroke(3.dp.toPx()))
                rotate(a + sweep / 2 + 90f, c) {
                    // 字比這一格寬就縮小一點，不會壓到隔壁
                    val t = texts[i]; val top = c.y - r * 0.84f
                    val room = 2f * (r * 0.84f - t.size.height) * kotlin.math.tan(Math.toRadians((sweep / 2.0).coerceAtMost(80.0))).toFloat() * 0.88f
                    scale((room / t.size.width).coerceIn(0.55f, 1f), Offset(c.x, top)) { drawText(t, topLeft = Offset(c.x - t.size.width / 2f, top)) }
                }
                a += sweep
            }
        }
        drawCircle(p.surface, r * 0.14f, c)
        drawCircle(ink, r * 0.14f, c, style = Stroke(3.dp.toPx()))
        drawCircle(p.mix(p.star, 0.7f), r, c, style = Stroke(6.dp.toPx()))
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
