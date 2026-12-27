// File: app/src/main/java/app/everley/lifaos/ui/screens/quests/SkillTree.kt
package app.everley.lifaos.ui.screens.quests

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.local.entity.LifeSkillEntity
import app.everley.lifaos.ui.components.LifaIcon
import app.everley.lifaos.ui.components.clickable
import app.everley.lifaos.ui.components.rememberLoop
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sin

private val ROW = 82.dp
private val BUB = 50.dp

/** 一根枝：從樹幹哪裡長出來、往哪邊、長到哪裡。單位都是 dp。 */
private class Limb(val from: Offset, val mid: Offset, val tip: Offset, val side: Int) {
    fun at(t: Float): Offset { val u = 1 - t; return Offset(u * u * from.x + 2 * u * t * mid.x + t * t * tip.x, u * u * from.y + 2 * u * t * mid.y + t * t * tip.y) }
    fun dir(t: Float): Float { val a = at((t - 0.02f).coerceAtLeast(0f)); val b = at((t + 0.02f).coerceAtMost(1f)); return (atan2(b.y - a.y, b.x - a.x) * 180 / PI).toFloat() }
}

private fun limb(i: Int, n: Int, w: Float, h: Float, level: Int): Limb {
    val side = if (i % 2 == 0) -1 else 1
    val row = i / 2
    // 右邊的枝比左邊低半格，看起來才像長出來的，不像梯子
    val y = h - 84f - row * ROW.value - if (side > 0) ROW.value * 0.42f else 0f
    val room = w / 2 - BUB.value / 2 - 14f
    val len = room * (0.52f + 0.48f * (level.coerceAtMost(10) / 10f)) * (1f - 0.08f * row * (if (n > 8) 0.6f else 1f))
    val from = Offset(w / 2, y + 18f)
    val tip = Offset(w / 2 + side * len, y - 26f)
    return Limb(from, Offset(w / 2 + side * len * 0.45f, y + 10f), tip, side)
}

private fun DrawScope.leaf(at: Offset, deg: Float, len: Float, c: Color) = rotate(deg, at) {
    val w = len * 0.36f
    drawPath(Path().apply { moveTo(at.x, at.y); quadraticTo(at.x + len * 0.45f, at.y - w * 1.5f, at.x + len, at.y); quadraticTo(at.x + len * 0.45f, at.y + w * 1.5f, at.x, at.y); close() }, c)
    drawLine(lerp(c, Color.White, 0.45f), Offset(at.x + len * 0.12f, at.y), Offset(at.x + len * 0.78f, at.y), len * 0.06f, StrokeCap.Round)
}

private fun DrawScope.flower(at: Offset, r: Float, c: Color) {
    repeat(5) { k -> val a = k * 72.0 * PI / 180 - PI / 2; drawCircle(lerp(c, Color.White, 0.42f), r * 0.55f, Offset(at.x + (r * 0.62f * kotlin.math.cos(a)).toFloat(), at.y + (r * 0.62f * sin(a)).toFloat())) }
    drawCircle(Color(0xFFFFD65E), r * 0.42f, at)
}

/**
 * 一棵真的樹：一項技能是一根枝。升級枝就變長、葉子變多；解鎖一個被動，枝上開一朵花。
 * 一級也有嫩葉，這一級練得越多，枝頭的小葉子越多片。今天練過的那根枝會亮著。
 */
@Composable
fun SkillTree(skills: List<LifeSkillEntity>, need: (LifeSkillEntity) -> Int, today: Set<String>, modifier: Modifier = Modifier, onPick: (LifeSkillEntity) -> Unit) {
    val p = LifaTheme.colors
    val motion = LifaTheme.motion
    val sway = rememberLoop(-1f, 1f, 4200, rest = 0f)
    val grow = remember { Animatable(if (motion.enabled) 0f else 1f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    val rows = (skills.size + 1) / 2
    val tall: Dp = ROW * rows + 150.dp
    val bark = if (p.isDark) Color(0xFF9A7B5C) else Color(0xFFA9835A)
    BoxWithConstraints(modifier.fillMaxWidth().height(tall)) {
        val w = maxWidth.value; val h = tall.value
        Canvas(Modifier.fillMaxSize()) {
            val d = density
            val g = grow.value
            fun o(x: Offset) = Offset(x.x * d, x.y * d)
            // 後面一團淡淡的樹冠
            listOf(Triple(0.5f, 0.16f, 0.30f), Triple(0.26f, 0.32f, 0.27f), Triple(0.74f, 0.34f, 0.27f), Triple(0.3f, 0.58f, 0.25f), Triple(0.7f, 0.6f, 0.25f), Triple(0.5f, 0.46f, 0.34f)).forEach { (x, y, r) -> drawCircle(p.leaf.copy(alpha = if (p.isDark) 0.10f else 0.12f), size.width * r * (0.6f + 0.4f * g), Offset(size.width * x, size.height * y)) }
            // 地上一塊草、樹幹
            drawOval(p.mix(p.leaf, 0.4f), Offset(size.width * 0.16f, size.height - 44f * d), androidx.compose.ui.geometry.Size(size.width * 0.68f, 34f * d))
            val top = h - 60f - rows * ROW.value - 26f
            val tx = w / 2 * d; val by = (h - 30f) * d; val ty = by + ((top * d) - by) * g
            drawPath(Path().apply {
                moveTo(tx - 25 * d, by); quadraticTo(tx - 10 * d, by - 34 * d, tx - 10 * d, (by + ty) / 2); quadraticTo(tx - 8 * d, ty + 40 * d, tx - 2 * d, ty)
                lineTo(tx + 3 * d, ty); quadraticTo(tx + 9 * d, ty + 40 * d, tx + 11 * d, (by + ty) / 2); quadraticTo(tx + 12 * d, by - 34 * d, tx + 28 * d, by); close()
            }, bark)
            drawLine(lerp(bark, Color.White, 0.25f), Offset(tx - 4 * d, by - 40 * d), Offset(tx - 3 * d, ty + 60 * d), 3 * d, StrokeCap.Round)
            repeat(5) { k -> leaf(Offset(tx, ty + 4 * d), -90f + (k - 2) * 34f + sway.value * 3f, 22 * d * g, lerp(p.leaf, Color.White, 0.12f * (k % 2))) }
            skills.forEachIndexed { i, s ->
                val l = limb(i, skills.size, w, h, s.level)
                val c = hexColor(s.colorHex)
                val lit = s.id in today
                val steps = 18
                var a = l.at(0f)
                for (k in 1..steps) { val t = k / steps.toFloat(); if (t > g) break; val b = l.at(t); drawLine(bark, o(a), o(b), (9f - 5.5f * t) * d, StrokeCap.Round); a = b }
                // 葉子：等級越高越多；枝頭那幾片是這一級練到哪裡
                val n = (3 + s.level * 2).coerceAtMost(26)
                for (k in 0 until n) {
                    val t = 0.24f + 0.70f * (k + 0.5f) / n
                    if (t > g) break
                    val up = if (k % 2 == 0) -1 else 1
                    leaf(o(l.at(t)), l.dir(t) + up * (52f + (k * 37 % 17)) * (if (l.side < 0) -1 else 1) + sway.value * (2.5f + k % 3), (13f + (k * 13 % 7)) * d, lerp(c, if (k % 3 == 0) Color.White else p.leaf, if (k % 3 == 0) 0.22f else 0.14f))
                }
                val part = (s.exp.toFloat() / need(s).coerceAtLeast(1) * 5).toInt().coerceIn(0, 4)
                if (g > 0.95f) repeat(part) { k -> leaf(o(l.at(1f)), (k - (part - 1) / 2f) * 30f + (if (l.side < 0) 180f else 0f) + sway.value * 4f, 34 * d, lerp(c, Color.White, 0.3f)) }
                val fl = s.perks.count { s.level >= it.lv }.coerceAtMost(4)
                repeat(fl) { k -> val t = 0.36f + 0.16f * k; if (t < g) flower(o(l.at(t)) + Offset(0f, -9f * d), 9.5f * d, c) }
                if (lit) drawCircle(p.star.copy(alpha = 0.26f + 0.08f * sway.value), 38 * d, o(l.tip))
            }
        }
        skills.forEachIndexed { i, s ->
            val l = limb(i, skills.size, w, h, s.level)
            val c = hexColor(s.colorHex)
            Box(
                Modifier.offset(l.tip.x.dp - BUB / 2, l.tip.y.dp - BUB / 2).size(BUB + 8.dp).graphicsLayer { val k = ((grow.value - 0.6f) / 0.4f).coerceIn(0f, 1f); scaleX = k; scaleY = k }
                    .clip(CircleShape).clickable(role = Role.Button) { onPick(s) }.semantics { contentDescription = "${s.name}，${s.level} 級" },
            ) {
                Box(Modifier.size(BUB).clip(CircleShape).background(p.surface).padding(3.dp).clip(CircleShape).background(p.mix(c, 0.38f)), contentAlignment = Alignment.Center) { LifaIcon(s.icon, null, size = 28.dp) }
                Box(Modifier.align(Alignment.BottomEnd).size(23.dp).clip(CircleShape).background(p.surface).padding(2.dp).clip(CircleShape).background(c), contentAlignment = Alignment.Center) {
                    Text("${s.level}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF3E2F22))
                }
            }
        }
    }
}
