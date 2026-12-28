// File: app/src/main/java/app/everley/lifaos/ui/art/Face.kt
package app.everley.lifaos.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/** 老師和同學的小頭像：髮型、膚色、髮色、配件都從名字長出來，同一個人每次都一樣。 */
@Composable
fun Face(id: String, color: Color, modifier: Modifier = Modifier) = Canvas(modifier.clip(CircleShape)) { face(id, color) }

private class Look(val skin: Long, val hair: Long, val cut: Int, val extra: Int)
private val LOOKS = mapOf(
    "thorne" to Look(0xFFF3D3BC, 0xFFB9B4B0, 3, 1), "vale" to Look(0xFF9A6A4A, 0xFF2E2622, 0, 2), "fenn" to Look(0xFFD9A07A, 0xFF5B3A29, 2, 3), "lind" to Look(0xFFF1CDB2, 0xFFC99A5B, 1, 1), "shen" to Look(0xFFF5D9C0, 0xFF2A2430, 3, 0), "marchetti" to Look(0xFFE9BE9C, 0xFF7A2F3B, 4, 4),
    "rowe" to Look(0xFF6F4A36, 0xFFDAD6D2, 0, 1), "halloway" to Look(0xFFF4D6C3, 0xFF7CB8A6, 1, 0), "okafor" to Look(0xFF7B4F38, 0xFF1F1A18, 5, 0), "lowell" to Look(0xFFF0CBB0, 0xFF8A5A3C, 4, 1),
    "juno" to Look(0xFF8A5A40, 0xFF241C1A, 5, 4), "milo" to Look(0xFFF2D0B4, 0xFFB5733C, 1, 3), "priya" to Look(0xFFB57F5A, 0xFF211B22, 2, 0), "emil" to Look(0xFFF7DDCB, 0xFFE3C27A, 0, 0), "noor" to Look(0xFFDDAE88, 0xFF5C7F9C, 6, 0), "theo" to Look(0xFFE8B992, 0xFF3A2A22, 5, 0),
    "ivy" to Look(0xFFF6DCCB, 0xFF3C3050, 2, 4), "kai" to Look(0xFFF3D2B3, 0xFF26242C, 1, 2), "rosalind" to Look(0xFFF5D8C6, 0xFFA8492F, 2, 1), "benji" to Look(0xFFEFC7A6, 0xFF6B4A30, 0, 3), "lucia" to Look(0xFFD79F78, 0xFF2F211E, 4, 4), "arthur" to Look(0xFFF4D3BA, 0xFF8C6A48, 1, 1),
)

private fun DrawScope.face(id: String, bg: Color) {
    val s = size.minDimension; val k = LOOKS[id] ?: Look(0xFFF3D3BC, 0xFF5B3A29, id.hashCode().mod(6), 0); val skin = Color(k.skin); val hair = Color(k.hair); val ink = Color(0xFF4A3A34); fun o(x: Float, y: Float) = Offset(s * x, s * y)
    drawRect(Color(0xFFFFF8EC)); drawRect(bg.copy(alpha = 0.45f))
    // 後面的頭髮
    when (k.cut) { 2 -> drawRoundRect(hair, o(0.2f, 0.24f), Size(s * 0.6f, s * 0.68f), androidx.compose.ui.geometry.CornerRadius(s * 0.28f)); 4 -> { drawCircle(hair, s * 0.33f, o(0.5f, 0.45f)); drawCircle(hair, s * 0.13f, o(0.5f, 0.13f)) }; 3 -> drawRoundRect(hair, o(0.21f, 0.24f), Size(s * 0.58f, s * 0.42f), androidx.compose.ui.geometry.CornerRadius(s * 0.24f)); 5 -> { listOf(0.27f to 0.36f, 0.36f to 0.24f, 0.5f to 0.19f, 0.64f to 0.24f, 0.73f to 0.36f).forEach { (x, y) -> drawCircle(hair, s * 0.14f, o(x, y)) } }; 6 -> drawRoundRect(hair, o(0.18f, 0.17f), Size(s * 0.64f, s * 0.8f), androidx.compose.ui.geometry.CornerRadius(s * 0.32f)) }
    // 制服
    drawRoundRect(bg.copy(red = bg.red * 0.62f, green = bg.green * 0.62f, blue = bg.blue * 0.66f), o(0.16f, 0.78f), Size(s * 0.68f, s * 0.4f), androidx.compose.ui.geometry.CornerRadius(s * 0.2f))
    drawPath(Path().apply { moveTo(s * 0.4f, s * 0.77f); lineTo(s * 0.5f, s * 0.9f); lineTo(s * 0.6f, s * 0.77f); close() }, Color(0xFFFFFBF4))
    drawRect(skin, o(0.43f, 0.66f), Size(s * 0.14f, s * 0.14f)); drawOval(skin, o(0.27f, 0.25f), Size(s * 0.46f, s * 0.5f))
    // 前面的頭髮
    val front = Path(); when (k.cut) {
        0 -> front.apply { moveTo(s * 0.25f, s * 0.46f); cubicTo(s * 0.22f, s * 0.16f, s * 0.78f, s * 0.14f, s * 0.75f, s * 0.46f); cubicTo(s * 0.7f, s * 0.34f, s * 0.58f, s * 0.33f, s * 0.46f, s * 0.35f); cubicTo(s * 0.36f, s * 0.37f, s * 0.3f, s * 0.38f, s * 0.25f, s * 0.46f) }
        1 -> front.apply { moveTo(s * 0.24f, s * 0.52f); cubicTo(s * 0.18f, s * 0.16f, s * 0.8f, s * 0.1f, s * 0.77f, s * 0.48f); lineTo(s * 0.7f, s * 0.38f); lineTo(s * 0.6f, s * 0.42f); lineTo(s * 0.52f, s * 0.34f); lineTo(s * 0.4f, s * 0.43f); lineTo(s * 0.33f, s * 0.37f); close() }
        6 -> front.apply { moveTo(s * 0.25f, s * 0.5f); cubicTo(s * 0.26f, s * 0.2f, s * 0.74f, s * 0.2f, s * 0.75f, s * 0.5f); cubicTo(s * 0.7f, s * 0.32f, s * 0.3f, s * 0.32f, s * 0.25f, s * 0.5f) }
        5 -> front.apply { moveTo(s * 0.27f, s * 0.42f); cubicTo(s * 0.32f, s * 0.22f, s * 0.68f, s * 0.22f, s * 0.73f, s * 0.42f); cubicTo(s * 0.62f, s * 0.32f, s * 0.38f, s * 0.32f, s * 0.27f, s * 0.42f) }
        else -> front.apply { moveTo(s * 0.24f, s * 0.54f); cubicTo(s * 0.2f, s * 0.16f, s * 0.8f, s * 0.16f, s * 0.76f, s * 0.54f); cubicTo(s * 0.74f, s * 0.42f, s * 0.68f, s * 0.35f, s * 0.56f, s * 0.3f); cubicTo(s * 0.48f, s * 0.38f, s * 0.32f, s * 0.4f, s * 0.24f, s * 0.54f) }
    }; drawPath(front, hair)
    // 臉
    val st = Stroke(s * 0.02f, cap = StrokeCap.Round); listOf(0.41f, 0.59f).forEach { x -> drawCircle(ink, s * 0.022f, o(x, 0.51f)); drawCircle(Color(0xFFEF8F8A).copy(alpha = 0.35f), s * 0.042f, o(if (x < 0.5f) 0.355f else 0.645f, 0.585f)) }
    drawArc(ink, 25f, 130f, false, o(0.45f, 0.55f), Size(s * 0.1f, s * 0.07f), style = st)
    when (k.extra) { 1 -> { listOf(0.41f, 0.59f).forEach { x -> drawCircle(ink, s * 0.07f, o(x, 0.51f), style = Stroke(s * 0.016f)) }; drawLine(ink, o(0.48f, 0.505f), o(0.52f, 0.505f), s * 0.016f) }; 2 -> drawArc(ink.copy(alpha = 0.5f), 20f, 140f, false, o(0.4f, 0.56f), Size(s * 0.2f, s * 0.17f), style = Stroke(s * 0.03f)); 3 -> { drawOval(Color(0xFF5FA85B), o(0.66f, 0.24f), Size(s * 0.13f, s * 0.07f)); drawOval(Color(0xFF7CC97E), o(0.62f, 0.2f), Size(s * 0.08f, s * 0.1f)) }; 4 -> listOf(0.275f, 0.725f).forEach { x -> drawCircle(Color(0xFFF2C14E), s * 0.022f, o(x, 0.6f)) } }
}
