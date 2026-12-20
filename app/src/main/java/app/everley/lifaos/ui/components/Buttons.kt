// File: app/src/main/java/app/everley/lifaos/ui/components/Buttons.kt
package app.everley.lifaos.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.ui.theme.LifaPalette
import app.everley.lifaos.ui.theme.LifaTheme

enum class ButtonKind { PRIMARY, SOFT, GHOST, STAR, LEAF, WOOD, INDIGO }

private data class ButtonColors(val bg: Color, val fg: Color, val edge: Color)

private fun colorsFor(kind: ButtonKind, p: LifaPalette): ButtonColors = when (kind) {
    ButtonKind.PRIMARY -> ButtonColors(p.mint, p.onMint, lerp(p.mint, Color.Black, 0.22f))
    ButtonKind.SOFT -> ButtonColors(p.tint(p.mint, if (p.isDark) 0.3f else 0.2f), p.ink, p.line)
    ButtonKind.GHOST -> ButtonColors(Color.Transparent, p.ink2, Color.Transparent)
    ButtonKind.STAR -> ButtonColors(p.star, p.onStar, lerp(p.star, Color(0xFF8A6A00), 0.35f))
    ButtonKind.LEAF -> ButtonColors(p.leaf, if (p.isDark) p.paper else Color(0xFF0F3311), lerp(p.leaf, Color.Black, 0.25f))
    ButtonKind.WOOD -> ButtonColors(p.wood, if (p.isDark) p.paper else Color(0xFF3A230A), lerp(p.wood, Color.Black, 0.25f))
    ButtonKind.INDIGO -> ButtonColors(p.indigo, if (p.isDark) p.paper else Color(0xFF1C2155), lerp(p.indigo, Color.Black, 0.25f))
}

/** 點擊共用回饋：木琴音效＋輕震動（設定可關）。 */
@Composable
fun rememberTapFeedback(cue: Cue = Cue.TAP): () -> Unit {
    val ctx = LocalContext.current
    return remember(cue) { { SoundFx.play(cue); Haptics.tap(ctx) } }
}

/**
 * NookPhone 立體圓角按鈕：底下有一層較深的「台座」，按下去整顆往下沉。
 * 高度永遠 ≥ 48dp（低刺激模式 56dp）。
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
) {
    val p = LifaTheme.colors
    val c = colorsFor(kind, p)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val motion = LifaTheme.motion
    val depth = if (kind == ButtonKind.GHOST || kind == ButtonKind.SOFT) 0.dp else 4.dp
    val sink by animateDpAsState(if (pressed && enabled) depth else 0.dp, if (motion.enabled) spring(stiffness = 900f) else tween(0), label = "sink")
    val minH = if (big) LifaTheme.sizes.bigTouch else LifaTheme.sizes.minTouch
    val feedback = rememberTapFeedback(cue)
    val shape = RoundedCornerShape(50)
    val edge = if (enabled) c.edge else p.line
    Box(
        modifier = modifier
            .semantics { contentDescription = text }
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button) { feedback(); onClick() }
            .drawBehind {
                if (depth > 0.dp) {
                    val d = depth.toPx()
                    drawRoundRect(color = edge, topLeft = Offset(0f, d), size = Size(size.width, size.height - d), cornerRadius = CornerRadius((size.height - d) / 2f))
                }
            }
            .padding(bottom = depth),
        contentAlignment = Alignment.TopCenter,
        propagateMinConstraints = true,
    ) {
        Row(
            modifier = Modifier
                .offset(y = sink)
                .defaultMinSize(minHeight = minH)
                .clip(shape)
                .background(if (enabled) c.bg else p.surface2)
                .then(if (kind == ButtonKind.SOFT) Modifier.border(1.5.dp, c.edge, shape) else Modifier)
                .padding(horizontal = if (big) 26.dp else 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                LifaIcon(icon, null, size = if (big) 22.dp else 19.dp, tint = if (enabled) c.fg else p.ink3)
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text, color = if (enabled) c.fg else p.ink3, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = if (big) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
            )
        }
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
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed && LifaTheme.motion.enabled) 0.9f else 1f, spring(stiffness = 800f), label = "press")
    val feedback = rememberTapFeedback()
    Box(
        modifier = modifier
            .size(size)
            .scale(s)
            .clip(CircleShape)
            .background(background)
            .clickable(interactionSource = source, indication = null, role = Role.Button) { feedback(); onClick() }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        LifaIcon(icon, null, size = size * 0.46f, tint = tint)
    }
}

/** 膠囊開關按鈕：選中時填色（篩選、模式切換）。 */
@Composable
fun PillToggle(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: String? = null,
    accent: Color = LifaTheme.colors.mint,
) {
    val p = LifaTheme.colors
    val feedback = rememberTapFeedback()
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = LifaTheme.sizes.minTouch)
            .clip(RoundedCornerShape(50))
            .background(if (selected) accent else p.surface)
            .border(1.5.dp, if (selected) accent else p.line, RoundedCornerShape(50))
            .clickable(role = Role.Tab) { feedback(); onClick() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val fg = if (selected) p.onMint.takeIf { accent == p.mint } ?: p.ink else p.ink
        if (icon != null) { LifaIcon(icon, null, size = 18.dp, tint = fg); Spacer(Modifier.width(6.dp)) }
        Text(text, color = fg, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}
