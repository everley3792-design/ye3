package app.everley.lifaos.ui.island

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.CritterCatalog
import app.everley.lifaos.data.content.CritterDef
import app.everley.lifaos.data.repository.IslandFind
import app.everley.lifaos.data.repository.catchCritter
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.art.SvgArt
import app.everley.lifaos.ui.components.ButtonKind
import app.everley.lifaos.ui.components.HoldPopups
import app.everley.lifaos.ui.components.NookButton
import app.everley.lifaos.ui.components.TagChip
import app.everley.lifaos.ui.theme.LifaTheme
import java.time.LocalDateTime
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

val RARITY = listOf("", "常見", "少見", "很稀有")

/** 生物小卡：插畫、名字、稀有度、一句小知識。 */
@Composable
fun CritterCard(def: CritterDef, first: Boolean, lines: List<String>, note: String = "", modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val tint = when (def.kind) { "fish" -> p.ice; "bug" -> p.leaf; else -> p.sakura }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (first) TagChip("第一次遇見！", icon = "sparkle", accent = p.star)
            TagChip(RARITY[def.rarity], accent = tint)
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.size(150.dp).clip(CircleShape).background(p.mix(tint, 0.30f)).border(5.dp, p.surface, CircleShape), contentAlignment = Alignment.Center) {
            SvgArt(remember(def.id) { IslandArt.critter(ctx, def.id) }, Modifier.size(118.dp), description = def.name)
        }
        Spacer(Modifier.height(10.dp))
        Text(def.name, style = MaterialTheme.typography.headlineMedium, color = p.ink)
        Text(note.ifBlank { def.fact }, style = MaterialTheme.typography.bodyMedium, color = p.ink2, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
        if (lines.isNotEmpty()) Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { lines.take(3).forEach { TagChip(it, accent = p.star) } }
    }
}

@Composable
fun CatchDialog(f: IslandFind, onClose: () -> Unit) {
    val def = CritterCatalog.get(f.critterId) ?: return
    val p = LifaTheme.colors
    val motion = LifaTheme.motion.enabled
    val pop = remember { Animatable(if (motion) 0.5f else 1f) }
    HoldPopups()
    LaunchedEffect(Unit) { SoundFx.play(Cue.FANFARE); if (motion) pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 320f)) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.padding(26.dp).widthIn(max = 380.dp).scale(pop.value).clip(RoundedCornerShape(38.dp)).background(p.paper).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            CritterCard(def, f.first, f.gain.lines(), if (def.id == "s_bottle") CritterCatalog.notes.random() else "")
            Spacer(Modifier.height(16.dp))
            NookButton("放進小博物館", onClose, Modifier.fillMaxWidth(), kind = ButtonKind.STAR, icon = "book", big = true)
        }
    }
}

/**
 * 釣魚：等魚影靠近 → 浮標輕輕點幾下（試吃）→ 整個沉下去時點一下。
 * 太早點只會提醒「還在試吃」，沒趕上魚也會自己再來，不會扣任何東西；低刺激模式等得更久。
 */
@Composable
fun FishingDialog(vm: LifaViewModel, place: String, onClose: () -> Unit) {
    val p = LifaTheme.colors
    val ctx = LocalContext.current
    val motion = LifaTheme.motion.enabled
    var round by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf("wait") } // wait｜nibble｜bite｜pull｜got
    var dip by remember { mutableFloatStateOf(0f) }
    var approach by remember { mutableFloatStateOf(1f) }
    var tip by remember { mutableStateOf("魚影靠近了，先別急……") }
    var got by remember { mutableStateOf<IslandFind?>(null) }
    var t by remember { mutableFloatStateOf(0f) }
    var fish by remember { mutableStateOf(CritterCatalog.pick("fish", place, LocalDateTime.now(), Random)) }
    HoldPopups()

    LaunchedEffect(Unit) { var last = 0L; while (true) withFrameNanos { ns -> if (last != 0L) t += (ns - last) / 1e9f; last = ns } }
    LaunchedEffect(round) {
        got = null; phase = "wait"; dip = 0f; approach = 1f
        fish = CritterCatalog.pick("fish", place, LocalDateTime.now(), Random)
        val total = 1500 + Random.nextInt(1800)
        repeat(30) { approach = 1f - (it + 1) / 30f; delay(total / 30L) }
        phase = "nibble"; tip = "浮標動了，是試吃……"
        repeat(Random.nextInt(0, 4)) {
            delay(500L + Random.nextInt(700)); dip = 0.35f; SoundFx.play(Cue.TAP); Haptics.tap(ctx); delay(160); dip = 0f
        }
        delay(400L + Random.nextInt(700))
        phase = "bite"; dip = 1f; tip = "就是現在，拉！"; SoundFx.play(Cue.POP); Haptics.stamp(ctx)
        delay(if (motion) 1900 else 5000)
        if (phase == "bite") { phase = "wait"; tip = "牠吃飽就走了，沒關係，下一隻馬上來。"; dip = 0f; delay(1500); round++ }
    }
    fun pull() {
        when (phase) {
            "bite" -> {
                phase = "pull"
                vm.exec { val f = catchCritter(fish.id); got = f; phase = "got"; SoundFx.play(Cue.FANFARE); Haptics.success(ctx) }
            }
            "wait", "nibble" -> { tip = "還沒咬住，等浮標整個沉下去再點。"; Haptics.tap(ctx) }
        }
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.padding(18.dp).widthIn(max = 420.dp).clip(RoundedCornerShape(38.dp)).background(p.paper).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val g = got
            if (phase == "got" && g != null) {
                CritterCard(fish, g.first, g.gain.lines())
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("收工", onClose, Modifier.weight(1f), kind = ButtonKind.SOFT, big = true)
                    NookButton("再釣一次", { tip = "魚影靠近了，先別急……"; round++ }, Modifier.weight(1f), icon = "refresh", big = true)
                }
            } else {
                Text(if (place == "river") "小河邊" else "海邊", style = MaterialTheme.typography.titleLarge, color = p.ink)
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(30.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { pull() }
                        .semantics { contentDescription = "水面，浮標沉下去時點一下" },
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val u = size.width / 340f
                        drawRect(if (place == "river") Color(0xFF6CC9D3) else Color(0xFF5CC3D2))
                        for (i in 0 until 6) { val y = (30f + i * 46f) * u; drawPath(Path().apply { moveTo(-20f, y); var x = -20f; while (x < size.width + 20f) { lineTo(x, y + sin(x / (34f * u) + t * 0.9f + i) * 5f * u); x += 12f * u } }, Color.White.copy(alpha = 0.16f), style = Stroke(7f * u, cap = StrokeCap.Round)) }
                        val c = Offset(size.width / 2, size.height * 0.52f)
                        // 魚影
                        val from = Offset(size.width * 0.05f, size.height * 0.86f)
                        val k = approach
                        val wob = sin(t * 3f) * 5f * u
                        val f = Offset(c.x + 30f * u + (from.x - c.x) * k + (if (phase == "nibble" && dip > 0) -12f * u else 0f), c.y + 24f * u + (from.y - c.y) * k + wob)
                        val big = 1f + fish.rarity * 0.18f
                        val shadow = Color(0xFF1B4E63).copy(alpha = 0.42f)
                        drawOval(shadow, f - Offset(34f * big * u, 13f * big * u), Size(68f * big * u, 26f * big * u))
                        drawPath(Path().apply { moveTo(f.x - 28f * big * u, f.y); lineTo(f.x - 52f * big * u, f.y - 14f * big * u + wob); lineTo(f.x - 52f * big * u, f.y + 14f * big * u + wob); close() }, shadow)
                        // 漣漪與釣線
                        for (i in 0 until 2) { val r = ((t * 0.5f + i * 0.5f) % 1f); drawOval(Color.White.copy(alpha = 0.5f * (1 - r)), c - Offset((14f + 34f * r) * u, (5f + 13f * r) * u), Size((28f + 68f * r) * u, (10f + 26f * r) * u), style = Stroke(2.6f * u)) }
                        val by = c.y + dip * 16f * u + (if (dip == 0f) sin(t * 2.2f) * 2f * u else 0f)
                        drawPath(Path().apply { moveTo(size.width * 0.96f, -4f); quadraticTo(size.width * 0.72f, c.y * (if (dip >= 1f) 0.35f else 0.8f), c.x, by - 24f * u) }, Color.White.copy(alpha = 0.85f), style = Stroke(1.8f * u))
                        if (dip < 1f) {
                            drawLine(Color.White, Offset(c.x, by - 26f * u), Offset(c.x, by - 10f * u), 3f * u, StrokeCap.Round)
                            drawArc(Color(0xFFFF7366), 180f, 180f, true, Offset(c.x - 11f * u, by - 13f * u), Size(22f * u, 24f * u)); drawArc(Color.White, 0f, 180f, true, Offset(c.x - 11f * u, by - 13f * u), Size(22f * u, 24f * u))
                        } else for (i in 0 until 9) { val (dx, dy) = Folk.ring(i, 9, 26f + 7f * sin(t * 22f + i)); drawCircle(Color.White.copy(alpha = 0.9f), (3f + i % 3) * u, c + Offset(dx * u, dy * 0.55f * u - 8f * u)) }
                    }
                    if (phase == "bite" || phase == "pull") Text("！", style = MaterialTheme.typography.displayMedium, color = Color(0xFFFF7366), modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp))
                }
                Text(tip, style = MaterialTheme.typography.titleMedium, color = p.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NookButton("收工", onClose, Modifier.weight(1f), kind = ButtonKind.SOFT, big = true)
                    NookButton("拉起來", { pull() }, Modifier.weight(1.4f), kind = if (phase == "bite") ButtonKind.STAR else ButtonKind.PRIMARY, big = true)
                }
            }
        }
    }
}
