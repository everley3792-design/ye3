// File: app/src/main/java/app/everley/lifaos/ui/components/Undo.kt
package app.everley.lifaos.ui.components

import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.ui.theme.LifaTheme
import kotlinx.coroutines.flow.MutableStateFlow

/** 十秒內可以反悔：刪掉、蓋章、改天之後，下面停一條小紙條。一次只留最新的那一件。 */
object Undo {
    class Offer(val text: String, val icon: String, /** 記到哪裡了 */ val where: String = "", /** 點「看看」去哪一頁 */ val route: String = "", val back: (() -> Unit)? = null)

    val now = MutableStateFlow<Offer?>(null)
    fun offer(text: String, icon: String = "refresh", back: () -> Unit) { now.value = Offer(text, icon, back = back) }
    /** 做完一件事的回流小卡：說它記到哪裡了，可以去看，也可以復原 */
    fun done(text: String, icon: String, where: String, route: String, back: (() -> Unit)?) { now.value = Offer(text, icon, where, route, back) }
    fun close() { now.value = null }
}

private const val STAY = 10_000

/** 那條小紙條：左邊寫做了什麼，右邊的圈圈倒數十秒，點了就回到剛剛。 */
@Composable
fun UndoHost(modifier: Modifier = Modifier, open: (String) -> Unit = {}) {
    val offer by Undo.now.collectAsStateWithLifecycle()
    var shown by remember { mutableStateOf<Undo.Offer?>(null) }
    val left = remember { Animatable(1f) }
    val ctx = LocalContext.current
    LaunchedEffect(offer) {
        val o = offer ?: return@LaunchedEffect
        shown = o
        // 開著輔助功能的時候，照手機設定的時間多留一會兒
        val ms = if (android.os.Build.VERSION.SDK_INT >= 29) runCatching { (ctx.getSystemService(android.content.Context.ACCESSIBILITY_SERVICE) as AccessibilityManager).getRecommendedTimeoutMillis(STAY, AccessibilityManager.FLAG_CONTENT_CONTROLS or AccessibilityManager.FLAG_CONTENT_TEXT) }.getOrDefault(STAY) else STAY
        val t = android.os.SystemClock.uptimeMillis()
        left.snapTo(1f)
        // 動畫被關掉的手機也要停滿十秒，所以用時鐘數
        while (true) {
            val k = 1f - (android.os.SystemClock.uptimeMillis() - t) / ms.toFloat()
            if (k <= 0f) break
            left.snapTo(k); kotlinx.coroutines.delay(33)
        }
        if (Undo.now.value === o) Undo.close()
    }
    val p = LifaTheme.colors
    AnimatedVisibility(
        offer != null, modifier,
        enter = slideInVertically(spring(dampingRatio = 0.72f, stiffness = 460f)) { it } + fadeIn(tween(120)), exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(160, easing = LinearEasing)),
    ) {
        val o = shown ?: return@AnimatedVisibility
        Row(
            Modifier.padding(horizontal = 16.dp).widthIn(max = 460.dp).shadow(8.dp, RoundedCornerShape(30.dp), ambientColor = p.shadow, spotColor = p.shadow).clip(RoundedCornerShape(30.dp)).background(p.ink)
                .semantics { liveRegion = LiveRegionMode.Polite }.padding(start = 14.dp, end = 5.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LifaIcon(o.icon, null, size = 24.dp, tint = if (o.icon == "check") p.star else p.surface)
            Spacer(Modifier.width(9.dp))
            androidx.compose.foundation.layout.Column(Modifier.weight(1f, fill = false)) {
                Text(o.text, style = MaterialTheme.typography.labelLarge, color = p.surface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (o.where.isNotBlank()) Text(o.where, style = MaterialTheme.typography.labelMedium, color = p.surface.copy(alpha = 0.82f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            if (o.route.isNotBlank()) { Text("看看", style = MaterialTheme.typography.labelLarge, color = p.surface, modifier = Modifier.clip(RoundedCornerShape(50)).clickable(role = Role.Button) { Undo.close(); open(o.route) }.padding(horizontal = 12.dp, vertical = 14.dp)); Spacer(Modifier.width(2.dp)) }
            if (o.back != null) Row(
                Modifier.clip(RoundedCornerShape(50)).background(p.star).clickable(role = Role.Button) { o.back.invoke(); Undo.close() }.padding(start = 9.dp, end = 15.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(20.dp)) {
                    val s = 3.2.dp.toPx()
                    drawCircle(p.onStar.copy(alpha = 0.18f), size.minDimension / 2 - s / 2, style = Stroke(s))
                    drawArc(p.onStar, -90f, 360f * left.value, false, Offset(s / 2, s / 2), Size(size.width - s, size.height - s), style = Stroke(s, cap = StrokeCap.Round))
                }
                Spacer(Modifier.width(7.dp))
                Text("復原", style = MaterialTheme.typography.labelLarge, color = p.onStar)
            }
        }
    }
}
