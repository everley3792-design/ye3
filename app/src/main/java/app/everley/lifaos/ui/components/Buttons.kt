// File: app/src/main/java/app/everley/lifaos/ui/components/Buttons.kt
package app.everley.lifaos.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.ui.theme.LifaPalette
import app.everley.lifaos.ui.theme.LifaTheme

/** NIGHT 給深色的畫面用（睡眠小燈、來電）：淡淡的奶油底、亮字。 */
enum class ButtonKind { PRIMARY, SOFT, GHOST, STAR, LEAF, WOOD, INDIGO, SAKURA, NIGHT }

private data class ButtonColors(val bg: Color, val fg: Color)

/** 網頁版 flat.css 的 .btn 色塊：飽和純色、白字；soft 是 App 色 18% 的淺底。 */
private fun colorsFor(kind: ButtonKind, p: LifaPalette, app: Color): ButtonColors = when (kind) {
    ButtonKind.PRIMARY -> ButtonColors(p.leaf, if (p.isDark) p.paper else Color.White)
    ButtonKind.SOFT -> ButtonColors(p.mix(app, if (p.isDark) 0.3f else 0.18f), p.ink)
    ButtonKind.GHOST -> ButtonColors(Color.Transparent, p.ink)
    ButtonKind.STAR -> ButtonColors(p.star, p.onStar)
    ButtonKind.LEAF -> ButtonColors(p.leaf, if (p.isDark) p.paper else Color.White)
    ButtonKind.WOOD -> ButtonColors(p.wood, if (p.isDark) p.paper else Color.White)
    ButtonKind.INDIGO -> ButtonColors(p.indigo, if (p.isDark) p.paper else Color.White)
    ButtonKind.SAKURA -> ButtonColors(p.sakura, if (p.isDark) p.paper else Color.White)
    ButtonKind.NIGHT -> ButtonColors(Color(0x29FFF6DC), Color(0xFFFFF0CF))
}

/** 點擊共用回饋：音效＋輕震動（設定可關）。 */
@Composable
fun rememberTapFeedback(cue: Cue = Cue.TAP): () -> Unit {
    val ctx = LocalContext.current
    return remember(cue) { { SoundFx.play(cue); Haptics.tap(ctx) } }
}

/**
 * 島嶼手機按鈕（網頁版 .btn）：純色膠囊、沒有陰影，按下去縮到 94% 再彈回來。
 * 一般高度 44dp（低刺激模式 56dp）；big 56dp。
 */
@Composable
fun NookButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.PRIMARY,
    icon: String? = null,
    big: Boolean = false,
    enabled: Boolean = true,
    cue: Cue = Cue.TAP,
    small: Boolean = false,
) {
    val p = LifaTheme.colors
    val c = colorsFor(kind, p, LifaTheme.app)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val motion = LifaTheme.motion
    val sc = animateFloatAsState(if (pressed && enabled && motion.enabled) 0.94f else 1f, if (motion.enabled) (if (pressed) spring(dampingRatio = 0.9f, stiffness = 1800f) else spring(dampingRatio = 0.4f, stiffness = 520f)) else tween(0), label = "press")
    val minH = if (big) LifaTheme.sizes.bigTouch else if (small) 36.dp else LifaTheme.sizes.minTouch
    val ctx = LocalContext.current
    val snd = if (cue == Cue.TAP) cueFor(icon) else cue
    // 字太長放不下：縮邊、收圖示、字小一點，還是不行才用「…」
    var fit by remember(text, icon, LocalDensity.current.fontScale, MaterialTheme.typography.labelLarge.fontSize) { mutableIntStateOf(0) }
    Row(
        modifier = modifier
            .semantics { contentDescription = text }
            // 還不能按的時候整顆一起淡掉。透明度放在最外層、一直都在；要是放在底色後面、只在停用時才加，變回可以按的那一刻底色會不見
            .graphicsLayer { scaleX = sc.value; scaleY = sc.value; alpha = if (enabled) 1f else 0.45f }
            .defaultMinSize(minHeight = minH)
            .clip(RoundedCornerShape(50))
            .drawBehind {
                // 像軟糖一樣有一點厚度：下緣深一階，按下去就扁掉
                val lip = if (kind == ButtonKind.GHOST || kind == ButtonKind.NIGHT || small) 0f else (if (pressed) 1.dp else 3.dp).toPx()
                val r = androidx.compose.ui.geometry.CornerRadius(size.height / 2)
                if (lip > 0f) drawRoundRect(androidx.compose.ui.graphics.lerp(c.bg, Color(0xFF5B4636), 0.22f), cornerRadius = r)
                drawRoundRect(c.bg, size = androidx.compose.ui.geometry.Size(size.width, size.height - lip), cornerRadius = r)
                if (lip > 0f) drawRoundRect(Color.White.copy(alpha = 0.22f), topLeft = androidx.compose.ui.geometry.Offset(size.height * 0.36f, 4.dp.toPx()), size = androidx.compose.ui.geometry.Size((size.width - size.height * 0.72f).coerceAtLeast(0f), 3.dp.toPx()), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
            }
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button) { Haptics.tap(ctx); SoundFx.tap(snd) { onClick() } }
            .padding(horizontal = if (fit > 0) 9.dp else if (big) 24.dp else if (small) 12.dp else 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null && (fit == 0 || text.length < 4)) {
            LifaIcon(icon, null, size = if (big) 23.dp else if (small) 17.dp else 20.dp, tint = c.fg)
            if (text.isNotEmpty()) Spacer(Modifier.width(6.dp))
        }
        val style = if (big) MaterialTheme.typography.titleMedium else if (small) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge
        if (text.isNotEmpty()) Text(
            text, color = c.fg, maxLines = 1, overflow = TextOverflow.Ellipsis, onTextLayout = { if (fit == 0 && it.isLineEllipsized(0)) fit = 1 },
            style = if (fit == 0) style else style.copy(fontSize = style.fontSize * 0.8f),
        )
    }
}

/** 圓形圖示按鈕（返回、編輯、音效開關…）；熱區 48dp。 */
@Composable
fun IconCircleButton(
    icon: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LifaTheme.colors.ink,
    background: Color = LifaTheme.colors.surface,
    size: Dp = LifaTheme.sizes.minTouch,
) {
    // 再小也按得到
    val size = size.coerceAtLeast(40.dp)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed && LifaTheme.motion.enabled) 0.86f else 1f, if (pressed) spring(dampingRatio = 0.9f, stiffness = 1800f) else spring(dampingRatio = 0.4f, stiffness = 520f), label = "press")
    val ctx = LocalContext.current
    Box(
        modifier = modifier
            .size(size)
            .scale(s)
            .clip(CircleShape)
            .background(background)
            .clickable(interactionSource = source, indication = null, role = Role.Button) { Haptics.tap(ctx); SoundFx.tap(cueFor(icon)) { onClick() } }
            .semantics { this.contentDescription = app.everley.lifaos.ui.i18n.Lang.t(contentDescription) },
        contentAlignment = Alignment.Center,
    ) {
        LifaIcon(icon, null, size = size * 0.46f, tint = tint)
    }
}

/** 膠囊開關按鈕（網頁版 .chip）：白底灰字；選中時變成深色墨色塊、白字。 */
@Composable
fun PillToggle(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: String? = null,
    accent: Color = LifaTheme.colors.mint,
) = Chip(text, selected, onClick, modifier, icon)

@Composable
fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: String? = null,
    count: Int = 0,
    /** 底色由外面的滑動膠囊來畫 */
    bare: Boolean = false,
    /** 選中時是白底深字 */
    quiet: Boolean = false,
    /** 長按的選單；空的就沒有 */
    menu: List<QuickItem> = emptyList(),
) {
    val p = LifaTheme.colors
    val source = remember { MutableInteractionSource() }
    val ctx = LocalContext.current
    val bg by animateColorAsState(if (bare) Color.Transparent else if (selected) chipOnColor() else if (LocalOnWhite.current) p.mix(LifaTheme.app, if (p.isDark) 0.20f else 0.13f) else p.surface, tween(LifaTheme.motion.ms(140)), label = "bg")
    val fg = if (selected && quiet) p.ink else if (selected) (if (p.isDark) p.onStar else Color.White) else p.ink2
    val quick = if (menu.isEmpty()) null else rememberQuick(text, menu, common = false)
    Row(
        modifier = modifier
            .then(if (quick != null) Modifier.quickDraw(quick) else Modifier)
            .squish(source, 0.92f)
            .defaultMinSize(minHeight = 38.dp)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(interactionSource = source, indication = null, role = Role.Tab) { if (bare) { Haptics.tick(ctx); onClick() } else { Haptics.tap(ctx); SoundFx.tap(Cue.PICK) { onClick() } } }
            .then(if (quick != null) Modifier.quickTouch(quick) else Modifier)
            .semantics { this.selected = selected }
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) { LifaIcon(icon, null, size = 19.dp, tint = fg); Spacer(Modifier.width(5.dp)) }
        Text(text, color = fg, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        if (count > 0) {
            Spacer(Modifier.width(5.dp))
            Text(
                count.toString(), color = fg, style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (selected) p.surface.copy(alpha = 0.18f) else p.ink.copy(alpha = 0.10f)).padding(horizontal = 6.dp),
            )
        }
    }
}

/** 選中的膠囊：目前區域的顏色壓深一階，白字才清楚。 */
@Composable
fun chipOnColor(): Color {
    val p = LifaTheme.colors
    if (p.isDark) return p.sel
    val app = LifaTheme.app
    return remember(app) {
        // 保持原本的色相，一點一點壓深，直到白字看得清楚
        var c = app
        var i = 0
        while (i < 14 && 1.05f / (c.luminance() + 0.05f) < 3.3f) { c = Color(c.red * 0.94f, c.green * 0.93f, c.blue * 0.94f); i++ }
        c
    }
}
