// File: app/src/main/java/app/everley/lifaos/ui/components/LifaSlider.kt
package app.everley.lifaos.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.everley.lifaos.ui.theme.LifaTheme

/** 胖胖的滑桿：粗的軌道、一顆有顏色圈的白色圓鈕，按住會長大一點。0～1。 */
@Composable
fun LifaSlider(value: Float, onChange: (Float) -> Unit, color: Color, label: String, modifier: Modifier = Modifier, onDone: () -> Unit = {}) {
    val p = LifaTheme.colors
    val source = remember { MutableInteractionSource() }
    val drag by source.collectIsDraggedAsState()
    val press by source.collectIsPressedAsState()
    val grow by animateFloatAsState(if (drag || press) 1.18f else 1f, spring(dampingRatio = 0.5f, stiffness = 700f), label = "thumb")
    val rail = p.line2
    Slider(
        value = value, onValueChange = onChange, onValueChangeFinished = onDone, interactionSource = source, modifier = modifier.semantics { contentDescription = label },
        thumb = {
            Canvas(Modifier.size(28.dp).graphicsLayer { scaleX = grow; scaleY = grow }) {
                drawCircle(color)
                drawCircle(Color.White, size.minDimension / 2 - 6.dp.toPx())
            }
        },
        track = { st ->
            val k = st.value.coerceIn(0f, 1f)
            Canvas(Modifier.fillMaxWidth().height(12.dp)) {
                val r = CornerRadius(size.height / 2)
                drawRoundRect(rail, cornerRadius = r)
                if (k > 0.01f) drawRoundRect(color, size = Size(size.width * k, size.height), cornerRadius = r)
            }
        },
    )
}
