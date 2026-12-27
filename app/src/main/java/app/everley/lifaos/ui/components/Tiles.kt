// File: app/src/main/java/app/everley/lifaos/ui/components/Tiles.kt
package app.everley.lifaos.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import app.everley.lifaos.ui.i18n.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.readableOn

/**
 * NookPhone 圓潤 App 圖示：彩色圓角方塊＋圖示＋名稱＋徽章。
 * 用在首頁 8 個區域與區域內的 App 格。
 */
@Composable
fun AppTile(
    label: String,
    icon: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: Int = 0,
    tileSize: Dp = 62.dp,
    description: String = label,
    phase: Int = 0,
    /** 彩色方塊專用的插畫圖示（assets/icons.json 的 tile） */
    art: String = "",
    /** 長按的選單 */
    menu: List<QuickItem> = emptyList(),
) {
    val p = LifaTheme.colors
    val source = remember { MutableInteractionSource() }
    val spot = remember { arrayOf(Offset.Zero) }
    val feedback = rememberTapFeedback(Cue.TAP)
    val idle = rememberLoop(0f, 1f, 4400, reverse = false, linear = true, delayMs = listOf(400, 1700, 3000)[phase % 3])
    val quick = if (menu.isEmpty()) null else rememberQuick(label, menu, common = false)
    Column(
        modifier
            .then(if (quick != null) Modifier.quickDraw(quick) else Modifier)
            .clickable(interactionSource = source, indication = null, role = Role.Button) {
                feedback()
                if (art.isEmpty()) onClick() else Launcher.req.value = Launcher.Req(spot[0], color, art, onClick)
            }
            .then(if (quick != null) Modifier.quickTouch(quick) else Modifier)
            .semantics { contentDescription = app.everley.lifaos.ui.i18n.Lang.t(description) }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Box(
                Modifier.graphicsLayer { translationY = -3.dp.toPx() * ((1 - kotlin.math.cos(idle.value * 2 * Math.PI).toFloat()) / 2f) }.size(tileSize).onGloballyPositioned { val o = it.positionInRoot(); spot[0] = Offset(o.x + it.size.width / 2f, o.y + it.size.height / 2f) }.squish(source, 0.86f).focusRing(source, tileSize * 0.37f).clip(RoundedCornerShape(tileSize * 0.37f)).background(color)
                    .drawBehind {
                        drawCircle(Color.White.copy(alpha = 0.22f), radius = 23.dp.toPx(), center = Offset(size.width + 14.dp.toPx() - 23.dp.toPx(), size.height + 14.dp.toPx() - 23.dp.toPx()))
                        drawCircle(Color.Black.copy(alpha = 0.09f), radius = 12.dp.toPx(), center = Offset(4.dp.toPx(), 4.dp.toPx()))
                    },
                contentAlignment = Alignment.Center,
            ) {
                val ctx = androidx.compose.ui.platform.LocalContext.current
                val img = if (art.isEmpty()) null else (app.everley.lifaos.ui.art.IconArt.painter(ctx, art, true) ?: app.everley.lifaos.ui.art.IconArt.painter(ctx, icon))
                if (img != null) androidx.compose.foundation.Image(img, null, Modifier.size(tileSize * 0.70f)) else LifaIcon(icon, null, size = tileSize * 0.5f, tint = Color.White)
            }
            if (badge > 0) CountBadge(badge, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-6).dp))
        }
        Spacer(Modifier.height(7.dp))
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Black), color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

/**
 * Switch 風格焦點卡：被選中時外框變粗、上下輕輕呼吸；可以橫向滑動、自動吸附。
 */
@Composable
fun FocusCard(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 280.dp,
    accent: Color = LifaTheme.colors.focus,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LifaTheme.colors
    val motion = LifaTheme.motion
    val bob = rememberLoop(0f, 1f, 1400, enabled = selected)
    val border by animateFloatAsState(if (selected) 4f else 1f, tween(motion.ms(220)), label = "border")
    Column(
        modifier
            .width(width)
            .bobY(bob, -3f)
            .clip(RoundedCornerShape(26.dp))
            .background(p.surface)
            .border(border.dp, if (selected) accent else p.line, RoundedCornerShape(26.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        content = content,
    )
}

/** 焦點卡橫向列：滑動後自動吸附到最近一張卡。 */
@Composable
fun FocusCardRow(modifier: Modifier = Modifier, content: LazyListScope.() -> Unit) {
    val state = rememberLazyListState()
    LazyRow(
        modifier = modifier,
        state = state,
        flingBehavior = rememberSnapFlingBehavior(lazyListState = state),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}
