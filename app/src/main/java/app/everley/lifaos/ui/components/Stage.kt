// File: app/src/main/java/app/everley/lifaos/ui/components/Stage.kt
package app.everley.lifaos.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.everley.lifaos.ui.theme.LifaTheme

/** 等寬分頁（網頁版 .seg）：一整條淺色膠囊，選到的那格浮起來變黃。 */
@Composable
fun SegTabs(options: List<ChipOption>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier, /** 外層的分頁：白色膠囊，不和裡面的搶 */ quiet: Boolean = false) {
    val p = LifaTheme.colors
    val feedback = rememberTapFeedback()
    val spots = remember { androidx.compose.runtime.mutableStateMapOf<String, Pair<Int, Int>>() }
    val pill = rememberPill(spots[selected])
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(p.mix(LifaTheme.app, if (p.isDark) 0.24f else 0.14f)).padding(4.dp).drawBehind {
            val at = spots[selected]
            if (at != null) { val l = if (pill.ready) pill.left.value else at.first.toFloat(); val r = if (pill.ready) pill.right.value else (at.first + at.second).toFloat(); drawRoundRect(if (quiet) p.surface else p.sel, androidx.compose.ui.geometry.Offset(l, 0f), androidx.compose.ui.geometry.Size((r - l).coerceAtLeast(1f), size.height), androidx.compose.ui.geometry.CornerRadius(size.height / 2)) }
        },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { o ->
            val on = o.value == selected
            val source = remember { MutableInteractionSource() }
            val fg = if (on) (if (quiet) p.ink else Color(0xFF5A4520)) else p.ink2
            Row(
                Modifier.weight(1f).onPlaced { c -> val at = c.positionInParent().x.toInt() to c.size.width; if (spots[o.value] != at) spots[o.value] = at }.defaultMinSize(minHeight = 44.dp).squish(source, 0.94f)
                    .clickable(source, null, role = Role.Tab) { feedback(); onSelect(o.value) }.semantics { this.selected = on },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                if (o.icon != null && !(options.size > 3 && app.everley.lifaos.ui.i18n.Lang.en)) { LifaIcon(o.icon, null, size = 18.dp, tint = fg); Spacer(Modifier.width(5.dp)) }
                Text(o.label + if (o.count > 0) " ${o.count}" else "", style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = (10f / androidx.compose.ui.platform.LocalDensity.current.fontScale).sp, maxFontSize = MaterialTheme.typography.labelLarge.fontSize, stepSize = 0.5.sp))
            }
        }
    }
}

/** 全螢幕小舞台：揭榜、蠟印、籤筒、收成這些儀式動畫都在這裡演。點空白處或按返回就收起來。 */
@Composable
fun StageOverlay(onDismiss: () -> Unit, tint: Color = Color(0xFF2B2640), hold: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    if (hold) HoldPopups()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarsTone(true)
        val inn = remember { Animatable(0f) }
        val motion = LifaTheme.motion
        LaunchedEffect(Unit) { if (motion.enabled) inn.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)) else inn.snapTo(1f) }
        Box(Modifier.fillMaxSize().background(tint.copy(alpha = 0.78f)).clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss), contentAlignment = Alignment.Center) {
            Column(
                Modifier.padding(24.dp).graphicsLayer { val v = inn.value; scaleX = 0.8f + 0.2f * v; scaleY = 0.8f + 0.2f * v; alpha = v.coerceIn(0f, 1f) },
                horizontalAlignment = Alignment.CenterHorizontally, content = content,
            )
        }
    }
}
