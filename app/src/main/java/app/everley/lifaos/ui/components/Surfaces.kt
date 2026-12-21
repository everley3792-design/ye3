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

/** 奶油紙底：極淡圓點與斜紋，避免刺眼的死白。 */
@Composable
fun PaperBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val p = LifaTheme.colors
    Box(modifier.fillMaxSize().background(p.paper)) {
        Canvas(Modifier.fillMaxSize()) {
            val step = 22.dp.toPx()
            val r = 1.6.dp.toPx()
            var y = step / 2
            var row = 0
            while (y < size.height) {
                var x = if (row % 2 == 0) step / 2 else step
                while (x < size.width) { drawCircle(p.paperDot, r, Offset(x, y)); x += step }
                y += step; row++
            }
        }
        content()
    }
}

/** 基本卡片：圓角 26dp、淡淡的底影；accent 會給卡片一點點色調。 */
@Composable
fun LifaCard(
    modifier: Modifier = Modifier,
    accent: Color? = null,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LifaTheme.colors
    val bg = accent?.let { p.tint(it) } ?: p.surface
    Column(
        modifier
            .fillMaxWidth()
            .clip(LifaShape.card)
            .background(bg)
            .border(1.dp, p.line.copy(alpha = 0.7f), LifaShape.card)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

/** 區塊標題：左邊標題，右邊可放一個小動作。 */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    val p = LifaTheme.colors
    Row(modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 6.dp, height = 18.dp).clip(RoundedCornerShape(3.dp)).background(p.leaf))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** 小標籤（分類、時間、獎勵）。 */
@Composable
fun TagChip(text: String, modifier: Modifier = Modifier, icon: String? = null, accent: Color? = null) {
    val p = LifaTheme.colors
    val bg = accent?.let { p.tint(it, if (p.isDark) 0.35f else 0.22f) } ?: p.surface2
    val fg = accent?.let { p.inkOf(it) } ?: p.ink2
    Row(
        modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { LifaIcon(icon, null, size = 14.dp, tint = fg); Spacer(Modifier.width(4.dp)) }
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
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Spacer(Modifier.width(4.dp))
        options.forEach { o ->
            PillToggle(text = if (o.count > 0) "${o.label} ${o.count}" else o.label, selected = o.value == selected, onClick = { onSelect(o.value) }, icon = o.icon, accent = accent)
        }
        Spacer(Modifier.width(4.dp))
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
        drawRoundRect(p.line, cornerRadius = r)
        if (f > 0f) drawRoundRect(color, size = Size((size.width * f).coerceAtLeast(size.height), size.height), cornerRadius = r)
        marks.forEach { m -> val x = size.width * m; drawLine(p.surface, Offset(x, 2f), Offset(x, size.height - 2f), strokeWidth = 2.dp.toPx()) }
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
    Row(modifier.clip(RoundedCornerShape(50)).background(p.surface2), verticalAlignment = Alignment.CenterVertically) {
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
        modifier.fillMaxWidth().clip(LifaShape.card).background(p.surface2).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(56.dp).clip(CircleShape).background(p.tint(p.leaf)), contentAlignment = Alignment.Center) { LifaIcon(icon, null, size = 28.dp, tint = p.inkOf(p.leaf)) }
        Spacer(Modifier.height(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = p.ink2, textAlign = TextAlign.Center)
        if (action != null) { Spacer(Modifier.height(12.dp)); action() }
    }
}

/** 紅點徽章（未讀、可領取）。顏色是溫和的珊瑚色，不是警告紅。 */
@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    if (count <= 0) return
    val p = LifaTheme.colors
    Box(
        modifier.defaultMinSize(minWidth = 22.dp, minHeight = 22.dp).clip(CircleShape).background(p.coral).border(2.dp, p.surface, CircleShape)
            .padding(horizontal = 6.dp).semantics { contentDescription = "$count 個新項目" },
        contentAlignment = Alignment.Center,
    ) {
        Text(if (count > 99) "99+" else count.toString(), color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
    }
}

/** 一列「標題＋說明＋右側內容」的清單項目，整列可點。 */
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
    Row(
        modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).clip(RoundedCornerShape(20.dp)).background(p.surface)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(p.tint(iconTint)), contentAlignment = Alignment.Center) { LifaIcon(icon, null, size = 22.dp, tint = p.inkOf(iconTint)) }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = p.ink)
            if (subtitle.isNotEmpty()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = p.ink2)
        }
        trailing?.invoke()
    }
}
