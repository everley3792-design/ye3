// File: app/src/main/java/app/everley/lifaos/ui/screens/shop/GachaScreen.kt
package app.everley.lifaos.ui.screens.shop

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.data.local.entity.GachaMachineEntity
import app.everley.lifaos.data.local.entity.GachaPrizeEntity
import app.everley.lifaos.data.repository.Links
import app.everley.lifaos.data.repository.PullOutcome
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.ChipOption
import app.everley.lifaos.ui.components.ChoiceChipRow
import app.everley.lifaos.ui.components.CrudSheet
import app.everley.lifaos.ui.components.EmptyState
import app.everley.lifaos.ui.components.FieldSpec
import app.everley.lifaos.ui.components.IconCircleButton
import app.everley.lifaos.ui.components.LifaCard
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.ListRow
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.Option
import app.everley.lifaos.ui.components.SectionHeader
import app.everley.lifaos.ui.components.Sparkles
import app.everley.lifaos.ui.components.bool
import app.everley.lifaos.ui.components.int
import app.everley.lifaos.ui.components.str
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.Opts
import app.everley.lifaos.ui.screens.common.ScreenList
import app.everley.lifaos.ui.screens.common.rarityColorHex
import app.everley.lifaos.ui.theme.LifaShape
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlin.math.roundToInt

private val PRIZE_KINDS = listOf(
    Option("affirmation", "宇宙提示／肯定語"), Option("reward", "真實獎勵（兌換券）"), Option("fragment", "碎片"),
    Option("word", "單字卡"), Option("oc", "OC 靈感"), Option("item", "道具或其他獎勵"),
)

/** 扭蛋機：免費次數、保底、重複轉成星塵；花錢的獎品算進每週額度，額度滿了這台下週一再亮。 */
@Composable
fun GachaScreen(scope: AppScope) {
    val vm = scope.vm
    val p = LifaTheme.colors
    val machines by vm.machines.collectAsStateWithLifecycle()
    val prizes by vm.prizes.collectAsStateWithLifecycle()
    val pulls by vm.pulls.collectAsStateWithLifecycle()
    val skills by vm.skills.collectAsStateWithLifecycle()
    var sel by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf<PullOutcome.Pulled?>(null) }
    var editPrize by remember { mutableStateOf<GachaPrizeEntity?>(null) }
    var newPrize by remember { mutableStateOf(false) }
    var editMachine by remember { mutableStateOf<GachaMachineEntity?>(null) }
    var newMachine by remember { mutableStateOf(false) }
    var showPool by rememberSaveable { mutableStateOf(false) }
    val quick = !LifaTheme.motion.enabled
    // 先看它轉完那一圈，蛋才掉下來
    LaunchedEffect(quick) { vm.pullResults.collect { if (!quick) kotlinx.coroutines.delay(640); result = it } }

    val m = machines.firstOrNull { it.id == sel } ?: machines.firstOrNull()
    val pool = prizes.filter { it.machineId == m?.id }

    ScreenList {
        item { MarketHeader(vm) }
        item {
            ChoiceChipRow(machines.map { ChipOption(it.id, it.shortName.ifBlank { it.name }, it.icon) }, m?.id.orEmpty(), { sel = it })
        }
        if (m == null) item { EmptyState("還沒有扭蛋機。", icon = "gacha", action = { NookButton("新增一台", { newMachine = true }, icon = "plus") }) }
        m?.let { mc ->
            item(key = "machine_" + mc.id) {
                val c = hexColor(mc.colorHex)
                val today = TimeUtil.todayKey()
                val freeTotal = mc.freeDaily + if (mc.track == "hint" && mc.freeDaily > 0) Links.perkSum(skills, "freePull").roundToInt() else 0
                val freeLeft = (freeTotal - if (mc.freeUsedDate == today) mc.freeUsedCount else 0).coerceAtLeast(0)
                val pityEvery = (mc.pityEvery - Links.perkSum(skills, "pity").roundToInt()).coerceAtLeast(3)
                val costText = when (mc.costType) { "bells" -> "${mc.cost} ${app.everley.lifaos.data.repository.Currency.bells}"; "free" -> "只有免費次數"; else -> "${mc.cost} 張${app.everley.lifaos.data.repository.Currency.tickets}" }
                var turns by remember(mc.id) { androidx.compose.runtime.mutableIntStateOf(0) }
                val knob by androidx.compose.animation.core.animateFloatAsState(turns * 360f, androidx.compose.animation.core.tween(if (LifaTheme.motion.enabled) 700 else 0), label = "knob")
                LifaCard(accent = c) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        app.everley.lifaos.ui.art.SvgArt(
                            remember(mc.colorHex, mc.cost, mc.costType) { app.everley.lifaos.ui.art.Art.gacha(mc.colorHex, if (mc.costType == "bells") "${mc.cost}" else if (mc.costType == "free") "FREE" else "${mc.cost}券") },
                            Modifier.size(180.dp, 216.dp), description = "${mc.name} 扭蛋機",
                            anim = { cls, t ->
                                when (cls) {
                                    "knob" -> app.everley.lifaos.ui.art.SvgAnim(rotate = knob, pivot = androidx.compose.ui.geometry.Offset(110f, 194f))
                                    "drop" -> { val f = (knob % 360f) / 360f; app.everley.lifaos.ui.art.SvgAnim(dy = if (f > 0f) -18f * (1f - f) else 0f, alpha = if (turns == 0) 0f else 1f) }
                                    else -> app.everley.lifaos.ui.art.DefaultAnims.of(cls, t)
                                }
                            },
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(mc.name, style = MaterialTheme.typography.titleLarge, color = p.ink)
                            if (mc.desc.isNotBlank()) Text(mc.desc, style = MaterialTheme.typography.bodySmall, color = p.ink2)
                        }
                        IconCircleButton("edit", "編輯扭蛋機", { editMachine = mc }, size = 40.dp, background = p.surface)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("進度", style = MaterialTheme.typography.labelMedium, color = p.ink2)
                        app.everley.lifaos.ui.components.LifaProgressBar(mc.pityCounter.toFloat() / pityEvery, Modifier.weight(1f).padding(horizontal = 8.dp), color = p.indigo, height = 8.dp)
                        Text("${mc.pityCounter}/$pityEvery", style = MaterialTheme.typography.labelMedium, color = p.ink2)
                    }
                    Text("第 $pityEvery 次之前一定會遇到 ${mc.pityRarity} 以上，次數會留著，不用急・每抽 $costText" + (if (freeTotal > 0) "・今日免費剩 $freeLeft 次" else ""), style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 4.dp))
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NookButton(if (freeLeft > 0) "免費抽 1 次" else "抽 1 次", { turns++; vm.pull(mc.id, 1) }, Modifier.weight(1f), kind = ButtonKind.STAR, icon = "gacha", big = true, cue = if (freeLeft > 0) app.everley.lifaos.audio.Cue.TAP else if (mc.costType == "bells") app.everley.lifaos.audio.Cue.COIN_OUT else app.everley.lifaos.audio.Cue.TICKET)
                        if (mc.costType != "free") NookButton("抽 10 次", { turns += 3; vm.pull(mc.id, 10) }, Modifier.weight(1f), kind = ButtonKind.INDIGO, icon = "sparkle", big = true, cue = if (mc.costType == "bells") app.everley.lifaos.audio.Cue.COIN_OUT else app.everley.lifaos.audio.Cue.TICKET)
                    }
                }
            }
            val totalW = pool.filter { it.enabled }.sumOf { it.weight }.coerceAtLeast(1)
            item(key = "odds_" + mc.id) {
                val odds = listOf("N", "R", "SR", "SSR").map { rar -> rar to pool.filter { it.enabled && it.rarity == rar }.sumOf { it.weight }.toFloat() / totalW }
                val got = remember(pulls, mc.id) { pulls.filter { it.machineId == mc.id }.map { it.prizeId }.toSet() }
                LifaCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("機率一覽", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                        NookButton(if (showPool) "收起獎池" else "獎池編輯器", { showPool = !showPool }, kind = ButtonKind.SOFT, icon = "edit", small = true)
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp).height(16.dp).clip(RoundedCornerShape(8.dp)).background(p.paper)) {
                        odds.filter { it.second > 0f }.forEach { (rar, f) -> Box(Modifier.weight(f).fillMaxHeight().background(hexColor(rarityColorHex(rar)))) }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        odds.forEach { (rar, f) -> app.everley.lifaos.ui.components.TagChip("$rar ${"%.1f".format(f * 100)}%", accent = hexColor(rarityColorHex(rar))) }
                    }
                    Text("收集 ${pool.count { it.id in got }}/${pool.size} 種，沒抽過的會在圖鑑裡留著位置。", style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 8.dp))
                }
            }
            if (showPool) item { SectionHeader("獎池 ${pool.size}") { NookButton("新增獎品", { newPrize = true }, kind = ButtonKind.GHOST, icon = "plus") } }
            if (showPool) listOf("SSR", "SR", "R", "N").forEach { rar ->
                val list = pool.filter { it.rarity == rar }
                if (list.isNotEmpty()) item(key = "rar_$rar") {
                    LifaCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.clip(RoundedCornerShape(50)).background(hexColor(rarityColorHex(rar))).padding(horizontal = 10.dp, vertical = 2.dp)) {
                                Text(rar, style = MaterialTheme.typography.labelLarge, color = p.ink)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("約 ${"%.1f".format(list.filter { it.enabled }.sumOf { it.weight } * 100.0 / totalW)}%", style = MaterialTheme.typography.labelMedium, color = p.ink2)
                        }
                        Spacer(Modifier.height(6.dp))
                        list.forEach { pz ->
                            ListRow(
                                pz.title + if (!pz.enabled) "（停用）" else "",
                                subtitle = pz.detail.take(40) + if (pz.budgetTwd > 0) "・NT\$${pz.budgetTwd}" else "",
                                onClick = { editPrize = pz },
                            )
                        }
                    }
                }
            }
            if (pulls.any { it.machineId == mc.id }) {
                item { SectionHeader("最近抽到") }
                item {
                    LifaCard {
                        pulls.filter { it.machineId == mc.id }.sortedByDescending { it.at }.take(10).forEach { h ->
                            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(hexColor(rarityColorHex(h.rarity))))
                                Spacer(Modifier.width(8.dp))
                                Text(h.title, style = MaterialTheme.typography.bodyMedium, color = p.ink, modifier = Modifier.weight(1f))
                                Text(TimeUtil.friendly(h.at), style = MaterialTheme.typography.labelSmall, color = p.ink3)
                            }
                        }
                    }
                }
            }
        }
        item { NookButton("新增扭蛋機", { newMachine = true }, kind = ButtonKind.GHOST, icon = "plus") }
    }

    result?.let { r -> PullResultDialog(r) { result = null } }
    if (newPrize || editPrize != null) m?.let { PrizeEditor(vm, it.id, editPrize) { newPrize = false; editPrize = null } }
    if (newMachine || editMachine != null) MachineEditor(vm, editMachine) { newMachine = false; editMachine = null }
}

/** 原創扭蛋球：上半透明、下半機身色，中間一條封口線。 */
@Composable
private fun GachaGlobe(color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    Box(modifier.clip(CircleShape).background(p.surface).border(3.dp, p.ink.copy(alpha = 0.5f), CircleShape), contentAlignment = Alignment.BottomCenter) {
        Box(Modifier.fillMaxWidth().fillMaxHeight(0.5f).background(color))
        Box(Modifier.align(Alignment.Center).fillMaxWidth().height(4.dp).background(p.ink.copy(alpha = 0.5f)))
        Box(Modifier.align(Alignment.Center).size(16.dp).clip(CircleShape).background(p.surface).border(3.dp, p.ink.copy(alpha = 0.5f), CircleShape))
    }
}

@Composable
private fun PullResultDialog(r: PullOutcome.Pulled, onDismiss: () -> Unit) {
    val p = LifaTheme.colors
    app.everley.lifaos.ui.components.HoldPopups()
    val best = r.results.maxOfOrNull { listOf("N", "R", "SR", "SSR").indexOf(it.prize.rarity) } ?: 0
    val motion = LifaTheme.motion
    val pop = remember { Animatable(if (motion.enabled) 0.7f else 1f) }
    
    var opened by remember { mutableStateOf(!motion.enabled) }
    if (!opened) {
        CapsuleStage(best) { opened = true }
        return
    }
    LaunchedEffect(Unit) { pop.animateTo(1f, tween(motion.ms(320))) }
    LaunchedEffect(opened) { app.everley.lifaos.audio.SoundFx.play(if (best == 3) app.everley.lifaos.audio.Cue.GACHA_RARE else if (best == 2) app.everley.lifaos.audio.Cue.GACHA_GOOD else app.everley.lifaos.audio.Cue.GACHA_OPEN); if (best >= 2) app.everley.lifaos.audio.LoopMixer.dip(2200) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.widthIn(max = 440.dp).fillMaxWidth().scale(pop.value).clip(LifaShape.card).background(p.paper).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (best >= 2 && motion.enabled) Sparkles(Modifier.size(120.dp), color = hexColor(rarityColorHex(if (best == 3) "SSR" else "SR")))
                LifaIcon("gacha", null, size = 48.dp, tint = p.inkOf(hexColor(rarityColorHex(listOf("N", "R", "SR", "SSR")[best]))))
            }
            Text(if (r.results.size > 1) "抽了 ${r.results.size} 次" else "叩咚！", style = MaterialTheme.typography.titleLarge, color = p.ink)
            Spacer(Modifier.height(10.dp))
            LazyColumn(Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(r.results) { i, res ->
                    val c = hexColor(rarityColorHex(res.prize.rarity))
                    val a = remember { Animatable(if (motion.enabled) 0f else 1f) }
                    LaunchedEffect(Unit) { a.animateTo(1f, tween(motion.ms(220), delayMillis = motion.ms(60 * i))) }
                    Column(Modifier.fillMaxWidth().alpha(a.value).clip(RoundedCornerShape(18.dp)).background(p.tint(c, 0.35f)).padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(res.prize.rarity, style = MaterialTheme.typography.labelLarge, color = p.inkOf(c))
                            Spacer(Modifier.width(8.dp))
                            Text(res.prize.title, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                        }
                        if (res.prize.detail.isNotBlank() && res.prize.kind != "fragment") Text(res.prize.detail, style = MaterialTheme.typography.bodySmall, color = p.ink2)
                        if (res.duplicate) Row(verticalAlignment = Alignment.CenterVertically) {
                            res.sticker?.let { app.everley.lifaos.ui.components.StickerArt(it, 44.dp, Modifier.padding(end = 8.dp)) }
                            Text("重複了，換成${if (res.sticker != null) "一張貼紙和" else ""}${res.fragmentName ?: "星塵"}", style = MaterialTheme.typography.labelSmall, color = p.ink2)
                        }
                        if (res.prize.kind == "reward") Text("兌換券放進口袋了", style = MaterialTheme.typography.labelSmall, color = p.ink3)
                    }
                }
            }
            val extra = r.gain.lines()
            if (extra.isNotEmpty()) Text(extra.take(4).joinToString("、"), style = MaterialTheme.typography.bodySmall, color = p.ink2, modifier = Modifier.padding(top = 8.dp))
            Spacer(Modifier.height(12.dp))
            NookButton("收下", onDismiss, Modifier.fillMaxWidth(), icon = "check", big = true)
        }
    }
}

/**
 * 膠囊落下、搖幾下、打開。
 * 每搖一下就往上亮一級顏色；越稀有搖得越多下，最好的那種會先安靜一下才打開。點一下直接打開。
 */
@Composable
private fun CapsuleStage(best: Int, onOpen: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val drop = remember { Animatable(0f) }
    val tilt = remember { Animatable(0f) }
    val open = remember { Animatable(0f) }
    var level by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val shell by androidx.compose.animation.animateColorAsState(if (level == 0) androidx.compose.ui.graphics.Color(0xFFFFF3D2) else hexColor(rarityColorHex(listOf("N", "R", "SR", "SSR")[level - 1])), tween(260), label = "shell")
    val calm = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.35f, stiffness = 900f)
    LaunchedEffect(Unit) {
        drop.animateTo(1f, tween(460, easing = androidx.compose.animation.core.FastOutLinearInEasing))
        app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.DROP); app.everley.lifaos.audio.Haptics.stamp(ctx)
        kotlinx.coroutines.delay(380)
        for (i in 0..best) {
            level = i + 1
            app.everley.lifaos.audio.SoundFx.play(app.everley.lifaos.audio.Cue.STEP, rate = 1f + i * 0.13f); app.everley.lifaos.audio.Haptics.tick(ctx)
            tilt.animateTo(if (i % 2 == 0) 15f else -15f, tween(110)); tilt.animateTo(0f, calm)
            kotlinx.coroutines.delay(140L + 70L * i)
        }
        // 最稀有的：整個安靜下來，再打開
        if (best == 3) kotlinx.coroutines.delay(900) else if (best == 2) kotlinx.coroutines.delay(420)
        open.animateTo(1f, tween(260))
        onOpen()
    }
    app.everley.lifaos.ui.components.StageOverlay(onOpen) {
        Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(230.dp).graphicsLayer { val k = 0.7f + level * 0.1f + open.value * 0.5f; scaleX = k; scaleY = k; alpha = if (level == 0) 0f else (1f - open.value) }.clip(CircleShape).background(shell.copy(alpha = 0.24f)))
            if (level >= 3) Sparkles(Modifier.size(250.dp), color = shell)
            Column(Modifier.graphicsLayer {
                translationY = -(1f - drop.value) * 460.dp.toPx()
                rotationZ = tilt.value
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                scaleX = 1f + open.value * 0.25f; scaleY = scaleX; alpha = 1f - open.value * 0.7f
            }) {
                Box(Modifier.size(130.dp, 65.dp).graphicsLayer { translationY = -open.value * 60.dp.toPx() }.clip(RoundedCornerShape(topStart = 65.dp, topEnd = 65.dp)).background(shell))
                Box(Modifier.size(130.dp, 65.dp).graphicsLayer { translationY = open.value * 60.dp.toPx() }.clip(RoundedCornerShape(bottomStart = 65.dp, bottomEnd = 65.dp)).background(androidx.compose.ui.graphics.Color.White))
            }
        }
        Text(if (level == 0) "叩咚！" else "…", style = MaterialTheme.typography.headlineMedium, color = androidx.compose.ui.graphics.Color.White)
    }
}

@Composable
private fun PrizeEditor(vm: LifaViewModel, machineId: String, pz: GachaPrizeEntity?, onClose: () -> Unit) {
    val base = pz ?: GachaPrizeEntity(id = TimeUtil.newId("gp"), machineId = machineId, title = "")
    CrudSheet(
        title = if (pz == null) "新增獎品" else "編輯獎品",
        fields = listOf(
            FieldSpec.Text("title", "獎品名稱", required = true),
            FieldSpec.Text("detail", "內容／說明", multiline = true, hint = "碎片獎品寫「碎片id*數量」，例如 fr_stardust*2"),
            FieldSpec.Pick("rarity", "稀有度", Opts.rarities),
            FieldSpec.Number("weight", "權重（越大越常出現）", min = 1.0, max = 1000.0),
            FieldSpec.Pick("kind", "種類", PRIZE_KINDS),
            FieldSpec.Number("budgetTwd", "實際花費（台幣，0＝免費）", max = 10_000.0, hint = "大於 0 會算進每週額度"),
            FieldSpec.Toggle("noDup", "不算重複（可以一直抽到）"),
            FieldSpec.Toggle("enabled", "放進獎池"),
        ),
        initial = mapOf("title" to base.title, "detail" to base.detail, "rarity" to base.rarity, "weight" to base.weight, "kind" to base.kind, "budgetTwd" to base.budgetTwd, "noDup" to base.noDup, "enabled" to base.enabled),
        onDismiss = onClose, icon = "gacha", isNew = pz == null,
        onSave = { v ->
            if (Regex("酒|啤酒|紅酒|調酒|beer|wine", RegexOption.IGNORE_CASE).containsMatchIn(v.str("title") + v.str("detail"))) return@CrudSheet "換一個不含酒精的獎品吧。"
            vm.save(base.copy(title = v.str("title").trim(), detail = v.str("detail"), rarity = v.str("rarity").ifBlank { "N" }, weight = v.int("weight").coerceAtLeast(1), kind = v.str("kind").ifBlank { "affirmation" }, budgetTwd = v.int("budgetTwd"), noDup = v.bool("noDup"), enabled = v.bool("enabled")), v.str("title").trim())
            null
        },
        onDelete = pz?.let { { vm.delete(it) } },
    )
}

@Composable
private fun MachineEditor(vm: LifaViewModel, m: GachaMachineEntity?, onClose: () -> Unit) {
    val base = m ?: GachaMachineEntity(id = TimeUtil.newId("gm"), name = "")
    CrudSheet(
        title = if (m == null) "新增扭蛋機" else "編輯扭蛋機",
        fields = listOf(
            FieldSpec.Text("name", "名稱", required = true),
            FieldSpec.Text("shortName", "分頁上的短名"),
            FieldSpec.Text("desc", "說明", multiline = true),
            FieldSpec.Pick("icon", "圖示", Opts.icons + Option("gacha", "gacha")),
            FieldSpec.ColorPick("colorHex", "機身顏色"),
            FieldSpec.Pick("costType", "用什麼抽", listOf(Option("ticket", "扭蛋券"), Option("bells", "鈴錢"), Option("free", "只有免費次數"))),
            FieldSpec.Number("cost", "每抽花費", min = 0.0, max = 99_999.0),
            FieldSpec.Number("freeDaily", "每天免費次數", max = 20.0),
            FieldSpec.Number("pityEvery", "幾抽保底", min = 3.0, max = 200.0),
            FieldSpec.Pick("pityRarity", "保底稀有度", Opts.rarities),
        ),
        initial = mapOf("name" to base.name, "shortName" to base.shortName, "desc" to base.desc, "icon" to base.icon, "colorHex" to base.colorHex, "costType" to base.costType, "cost" to base.cost, "freeDaily" to base.freeDaily, "pityEvery" to base.pityEvery, "pityRarity" to base.pityRarity),
        onDismiss = onClose, icon = "gacha", isNew = m == null,
        note = "刪除扭蛋機會一併放下它的獎池。",
        onSave = { v ->
            vm.save(base.copy(name = v.str("name").trim(), shortName = v.str("shortName"), desc = v.str("desc"), icon = v.str("icon").ifBlank { "gacha" }, colorHex = v.str("colorHex").ifBlank { base.colorHex }, costType = v.str("costType").ifBlank { "ticket" }, cost = v.int("cost"), freeDaily = v.int("freeDaily"), pityEvery = v.int("pityEvery").coerceAtLeast(3), pityRarity = v.str("pityRarity").ifBlank { "SR" }), v.str("name").trim())
            null
        },
        onDelete = m?.let { { vm.delete(it) } },
    )
}
