// File: app/src/main/java/app/everley/lifaos/ui/theme/Shape.kt
package app.everley.lifaos.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** 全部是圓潤的形狀：沒有銳角方框。 */
val LifaShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

object LifaShape {
    val pill = CircleShape
    val tile = RoundedCornerShape(24.dp)
    val card = RoundedCornerShape(26.dp)
    val chip = RoundedCornerShape(50)
    val sheet = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    val bubble = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomEnd = 26.dp, bottomStart = 8.dp)
}
