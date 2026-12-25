// File: app/src/main/java/app/everley/lifaos/ui/components/Surfaces.kt
package app.everley.lifaos.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.everley.lifaos.ui.theme.LifaShape
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.TabularNumbers

/**
 * 島嶼手機的背景（網頁版 .screen）：App 代表色調出的奶油底、兩層錯開的圓點慢慢斜向捲動，
 * 再加六個漂浮的幾何色塊（圓、方、三角、圈）。低刺激模式全部靜止。
 */
@Composable
fun PaperBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val p = LifaTheme.colors
    val app = LifaTheme.app
    val motion = LifaTheme.motion
    val bg = p.mix(app, if (p.isDark) 0.16f else 0.10f, p.appBase)
    val pat = p.mix(app, if (p.isDark) 0.20f else 0.24f, p.paper)
    val loop = rememberLoop(0f, 1f, 26_000, reverse = false, linear = true)
    Box(modifier.fillMaxSize().background(bg)) {
        // 圓點：34dp 一格、兩組錯開 17dp，半徑約 5dp。整片只畫成一條路徑，捲動時平移就好
        androidx.compose.foundation.layout.Spacer(
            Modifier.fillMaxSize().drawWithCache {
                val cell = 34.dp.toPx()
                val r = 4.6.dp.toPx()
                val dots = androidx.compose.ui.graphics.Path()
                var y = -cell
                while (y < size.height + cell) {
                    var x = -cell
                    while (x < size.width + cell) {
                        dots.addOval(androidx.compose.ui.geometry.Rect(Offset(x, y), r))
                        dots.addOval(androidx.compose.ui.geometry.Rect(Offset(x + cell / 2, y + cell / 2), r))
                        x += cell
                    }
                    y += cell
                }
                onDrawBehind { val off = loop.value * cell; translate(off, off) { drawPath(dots, pat) } }
            },
        )
        Canvas(Modifier.fillMaxSize()) {
            val t = loop.value
            // 漂浮色塊（位置、大小、顏色比例照網頁版 s1～s6）
            val w = size.width; val h = size.height
            val sec = t * 26f
            fun bob(period: Float, phase: Float) = kotlin.math.sin(((sec / period) + phase) * 2 * Math.PI).toFloat()
            fun shape(kind: Int, x: Float, y: Float, sz: Dp, c: Color, period: Float, phase: Float) {
                val s = sz.toPx()
                val dy = -bob(period, phase) * 8.dp.toPx() - 8.dp.toPx()
                val rot = (bob(period, phase) * 0.5f + 0.5f) * 14f
                val cx = x * w + s / 2; val cy = y * h + s / 2 + dy
                rotate(rot, Offset(cx, cy)) {
                    when (kind) {
                        0 -> drawCircle(c, s / 2, Offset(cx, cy))
                        1 -> drawRoundRect(c, Offset(cx - s / 2, cy - s / 2), Size(s, s), CornerRadius(s * 0.28f))
                        2 -> drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(cx, cy - s * 0.44f); lineTo(cx + s * 0.46f, cy + s * 0.42f); lineTo(cx - s * 0.46f, cy + s * 0.42f); close() }, c)
                        else -> drawCircle(c, s / 2 - 3.dp.toPx(), Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(6.dp.toPx()))
                    }
                }
            }
            shape(0, -0.12f, -0.06f, 210.dp, p.mix(app, 0.15f, bg), 17f, 0f)
            shape(0, 0.70f, 0.14f, 120.dp, p.mix(app, 0.18f, bg), 12f, 0.25f)
            shape(1, 0.06f, 0.52f, 96.dp, p.mix(p.star, 0.20f, bg), 15f, 0.4f)
            shape(0, 0.62f, 0.62f, 240.dp, p.mix(app, 0.10f, bg), 20f, 0.45f)
            shape(2, 0.36f, 0.30f, 70.dp, p.mix(p.sakura, 0.22f, bg), 11f, 0.18f)
            shape(3, 0.82f, 0.84f, 84.dp, p.mix(app, 0.26f, bg), 13f, 0.54f)
        }
        content()
    }
}

/**
 * 卡片（網頁版 .card）：純白色塊、圓角 26dp、沒有框線也沒有陰影，
 * 右上角一塊淡淡的 App 色四分之一圓。accent 會換成該色的淺底（mint-bg、sakura-bg…）。
 */
@Composable
fun LifaCard(
    modifier: Modifier = Modifier,
    accent: Color? = null,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LifaTheme.colors
    val app = LifaTheme.app
    val bg = accent?.let { p.mix(it, if (p.isDark) 0.26f else 0.20f) } ?: p.surface
    val corner = (accent ?: app).copy(alpha = 0.11f)
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed && onClick != null && LifaTheme.motion.enabled) 0.97f else 1f, tween(120), label = "card")
    Column(
        modifier
            .fillMaxWidth()
            .scale(sc)
            .clip(LifaShape.card)
            .background(bg)
            .drawBehind {
                val s = 58.dp.toPx()
                drawPath(androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width - s, 0f); lineTo(size.width, 0f); lineTo(size.width, s)
                    arcTo(androidx.compose.ui.geometry.Rect(size.width - 2 * s, -s, size.width, s), 90f, 90f, false); close()
                }, corner)
            }
            .then(if (onClick != null) Modifier.clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick) else Modifier)
            .padding(padding),
    ) { CompositionLocalProvider(LocalOnWhite provides (accent == null)) { content() } }
}

/** 是不是放在白色卡片上：是的話，沒選中的小膠囊要換成淡色底，才看得出是按鈕。 */
val LocalOnWhite = compositionLocalOf { false }

/** 區塊標題（網頁版 .sec h2）：18sp 粗體，前面一片 App 色的小葉子。 */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    val p = LifaTheme.colors
    val app = LifaTheme.app
    Row(modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(13.dp).rotate(-20f).clip(RoundedCornerShape(topStartPercent = 50, bottomEndPercent = 50)).background(app))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** 小標籤（分類、時間、獎勵）。 */
@Composable
fun TagChip(text: String, modifier: Modifier = Modifier, icon: String? = null, accent: Color? = null) {
    val p = LifaTheme.colors
    val bg = accent?.let { p.mix(it, if (p.isDark) 0.35f else 0.22f) } ?: p.cream2
    val fg = accent?.let { p.inkOf(it) } ?: p.ink2
    Row(
        modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 9.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { LifaIcon(icon, null, size = 12.dp, tint = fg); Spacer(Modifier.width(4.dp)) }
        Text(text, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

data class ChipOption(val value: String, val label: String, val icon: String? = null, val count: Int = 0)

/** 可橫向捲動的選擇列（分頁、篩選）。永遠不需要橫向捲動整個畫面。 */
@Composable
fun ChoiceChipRow(
    options: List<ChipOption>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = LifaTheme.colors.mint,
) {
    val scroll = rememberScrollState()
    val spots = remember { androidx.compose.runtime.mutableStateMapOf<String, Pair<Int, Int>>() }
    val spot = spots[selected]
    val seen = remember { booleanArrayOf(false) }
    // 選中的那一格如果在畫面外，自動捲到看得見的地方
    LaunchedEffect(selected, spot, scroll.maxValue) {
        val (x, w) = spot ?: return@LaunchedEffect
        val view = scroll.viewportSize
        if (view <= 0 || scroll.maxValue == Int.MAX_VALUE) return@LaunchedEffect
        if (x < scroll.value || x + w > scroll.value + view) {
            val to = (x + w / 2 - view / 2).coerceIn(0, scroll.maxValue)
            if (seen[0]) scroll.animateScrollTo(to) else scroll.scrollTo(to)
        }
        seen[0] = true
    }
    Row(
        modifier.fillMaxWidth().horizontalScroll(scroll).padding(top = 4.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Spacer(Modifier.width(2.dp))
        options.forEach { o ->
            Chip(
                o.label, o.value == selected, { onSelect(o.value) },
                Modifier.onPlaced { c -> val at = c.positionInParent().x.toInt() to c.size.width; if (spots[o.value] != at) spots[o.value] = at },
                icon = o.icon, count = o.count,
            )
        }
        Spacer(Modifier.width(2.dp))
    }
}

/** 圓角進度條；低刺激模式不跑動畫。 */
@Composable
fun LifaProgressBar(fraction: Float, modifier: Modifier = Modifier, color: Color = LifaTheme.colors.mint, height: Dp = 12.dp, marks: List<Float> = emptyList()) {
    val p = LifaTheme.colors
    val motion = LifaTheme.motion
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(motion.ms(600)), label = "bar")
    Canvas(modifier.fillMaxWidth().height(height).semantics { stateDescription = "${(fraction.coerceIn(0f, 1f) * 100).toInt()}%" }) {
        val r = CornerRadius(size.height / 2, size.height / 2)
        drawRoundRect(p.mix(p.ink, if (p.isDark) 0.18f else 0.09f), cornerRadius = r)
        if (f > 0f) drawRoundRect(color, size = Size((size.width * f).coerceAtLeast(size.height), size.height), cornerRadius = r)
        marks.forEach { m -> val x = size.width * m; drawLine(p.wood, Offset(x, 0f), Offset(x, size.height), strokeWidth = 3.dp.toPx()) }
    }
}

/** 大數字（等寬）：鈴錢、倒數。 */
@Composable
fun BigNumber(text: String, modifier: Modifier = Modifier, color: Color = LifaTheme.colors.ink) {
    Text(text, modifier = modifier, color = color, style = MaterialTheme.typography.displaySmall.merge(TabularNumbers), maxLines = 1)
}

/** − 數字 + 步進器（番茄鐘分鐘、循環數）。按鈕熱區 48dp。 */
@Composable
fun Stepper(value: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier, min: Int = 0, max: Int = 999, step: Int = 1, label: String = "") {
    val p = LifaTheme.colors
    Row(modifier.clip(RoundedCornerShape(50)).background(p.mix(LifaTheme.app, 0.16f)), verticalAlignment = Alignment.CenterVertically) {
        if (label.isNotEmpty()) Text(label, style = MaterialTheme.typography.bodyMedium, color = p.ink2, modifier = Modifier.weight(1f).padding(start = 16.dp), maxLines = 1)
        IconCircleButton("minus", "減少$label", { onChange((value - step).coerceAtLeast(min)) }, background = Color.Transparent)
        Text(value.toString(), style = MaterialTheme.typography.titleMedium.merge(TabularNumbers), color = p.ink, modifier = Modifier.defaultMinSize(minWidth = 36.dp), textAlign = TextAlign.Center)
        IconCircleButton("plus", "增加$label", { onChange((value + step).coerceAtMost(max)) }, background = Color.Transparent)
    }
}

/** 開關列：整列都可以點。 */
@Composable
fun ToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, subtitle: String = "", icon: String? = null) {
    val p = LifaTheme.colors
    Row(
        modifier.fillMaxWidth().defaultMinSize(minHeight = LifaTheme.sizes.minTouch).clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Switch) { onChange(!checked) }.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { LifaIcon(icon, null, tint = p.ink2); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = p.ink)
            if (subtitle.isNotEmpty()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = p.ink2)
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = p.mint, checkedThumbColor = p.surface, uncheckedTrackColor = p.surface2, uncheckedThumbColor = p.ink3, uncheckedBorderColor = p.line),
        )
    }
}

/** 空狀態：溫柔地說「這裡很適合休息」，而不是「你什麼都沒做」。 */
@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier, icon: String = "leaf", action: (@Composable () -> Unit)? = null) {
    val p = LifaTheme.colors
    Column(
        modifier.fillMaxWidth().clip(LifaShape.card).background(p.surface.copy(alpha = 0.6f)).dashedBorder(p.line2, 26.dp)
            .padding(horizontal = 16.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LifaIcon(icon, null, size = 40.dp, tint = p.ink3)
        Spacer(Modifier.height(8.dp))
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium), color = p.ink2, textAlign = TextAlign.Center)
        if (action != null) { Spacer(Modifier.height(12.dp)); action() }
    }
}

/** 紅點徽章（未讀、可領取）。顏色是溫和的珊瑚色，不是警告紅。 */
@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    if (count <= 0) return
    val p = LifaTheme.colors
    Box(
        modifier.defaultMinSize(minWidth = 22.dp, minHeight = 22.dp).clip(CircleShape).background(p.dot).border(3.dp, p.surface, CircleShape)
            .padding(horizontal = 6.dp).semantics { contentDescription = "$count 個新項目" },
        contentAlignment = Alignment.Center,
    ) {
        Text(if (count > 99) "99+" else count.toString(), color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
    }
}

/** 清單項目（網頁版 .li）：白色膠囊、42dp 圓形圖示、整列可點，按下會輕輕縮一下。 */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    icon: String? = null,
    iconTint: Color = LifaTheme.colors.mint,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val p = LifaTheme.colors
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed && onClick != null && LifaTheme.motion.enabled) 0.97f else 1f, tween(120), label = "li")
    Row(
        modifier.fillMaxWidth().scale(sc).defaultMinSize(minHeight = 58.dp).clip(RoundedCornerShape(29.dp)).background(p.surface)
            .then(if (onClick != null) Modifier.clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick) else Modifier)
            .padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(p.mix(iconTint, if (p.isDark) 0.3f else 0.2f)), contentAlignment = Alignment.Center) { LifaIcon(icon, null, size = 22.dp, tint = p.inkOf(iconTint)) }
            Spacer(Modifier.width(12.dp))
        } else Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = p.ink)
            if (subtitle.isNotEmpty()) Text(subtitle, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = p.ink2)
        }
        if (trailing != null) trailing() else if (onClick != null) LifaIcon("chev", null, size = 18.dp, tint = p.ink3)
    }
}

/** 虛線外框（空狀態、新增方塊）。 */
fun Modifier.dashedBorder(color: Color, radius: Dp, width: Dp = 3.dp): Modifier = drawBehind {
    val w = width.toPx()
    drawRoundRect(
        color, topLeft = Offset(w / 2, w / 2), size = Size(size.width - w, size.height - w), cornerRadius = CornerRadius(radius.toPx()),
        style = androidx.compose.ui.graphics.drawscope.Stroke(w, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(w * 2.2f, w * 1.6f))),
    )
}

/** 新增方塊（網頁版 .add-tile）：虛線膠囊，「＋ 新增 xxx」。 */
@Composable
fun AddTile(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LifaTheme.colors
    val feedback = rememberTapFeedback()
    Row(
        modifier.fillMaxWidth().padding(top = 12.dp).defaultMinSize(minHeight = 54.dp).clip(RoundedCornerShape(27.dp))
            .background(p.surface.copy(alpha = 0.55f)).dashedBorder(p.mix(LifaTheme.app, 0.45f, p.line2), 27.dp)
            .clickable(role = Role.Button) { feedback(); onClick() },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        LifaIcon("plus", null, size = 18.dp, tint = p.ink2)
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = p.ink2)
    }
}
