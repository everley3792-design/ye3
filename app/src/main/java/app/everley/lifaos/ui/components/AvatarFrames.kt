// File: app/src/main/java/app/everley/lifaos/ui/components/AvatarFrames.kt
package app.everley.lifaos.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import app.everley.lifaos.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.everley.lifaos.data.local.entity.PlayerStateEntity
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import kotlin.math.cos
import kotlin.math.sin

/** 頭像框：一圈顏色加上幾個小圖案。全部免費。icons = 圖案、角度（0 是右邊，順時針）、大小比例。 */
class FrameDef(val id: String, val name: String, val ring: String, val icons: List<Triple<String, Float, Float>> = emptyList(), val dots: Boolean = false)

val AVATAR_FRAMES = listOf(
    FrameDef("", "白邊", "#FFFFFF"),
    FrameDef("leaf", "葉子", "#8FCB6B", listOf(Triple("leaf", 128f, 0.34f), Triple("leaf", 158f, 0.26f))),
    FrameDef("flower", "小花", "#F6A6BD", listOf(Triple("flower", -48f, 0.32f), Triple("flower", 138f, 0.36f))),
    FrameDef("star", "星星", "#FFD65E", listOf(Triple("star", -52f, 0.34f), Triple("sparkle", 150f, 0.28f))),
    FrameDef("moon", "月亮", "#8B8FE0", listOf(Triple("moon", -46f, 0.36f), Triple("star", 28f, 0.2f))),
    FrameDef("feather", "羽毛", "#7CC9C0", listOf(Triple("feather", 136f, 0.42f))),
    FrameDef("fan", "青竹折扇", "#4FB3A5", listOf(Triple("fan", 48f, 0.42f))),
    FrameDef("mushroom", "蘑菇", "#E38B6B", listOf(Triple("mushroom", 132f, 0.38f), Triple("mushroom", 160f, 0.24f))),
    FrameDef("cat", "貓", "#E8B36A", listOf(Triple("paw", 48f, 0.32f), Triple("paw", 22f, 0.22f))),
    FrameDef("rabbit", "兔子", "#F2C2CF", listOf(Triple("rabbit", 50f, 0.42f))),
    FrameDef("snow", "雪", "#A9D8EE", listOf(Triple("snow", -50f, 0.3f), Triple("snow", 140f, 0.24f)), dots = true),
    FrameDef("gem", "水晶", "#B79CE8", listOf(Triple("gem", 50f, 0.34f), Triple("sparkle", -140f, 0.24f))),
    FrameDef("teacup", "茶", "#CDA57A", listOf(Triple("teacup", 52f, 0.38f))),
    FrameDef("ribbon", "點點", "#FF9FB4", dots = true),
)

@Composable
fun AvatarFrame(frame: String, size: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val f = AVATAR_FRAMES.firstOrNull { it.id == frame } ?: AVATAR_FRAMES.first()
    val ring = if (f.id.isEmpty()) LifaTheme.colors.surface else hexColor(f.ring)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        content()
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.minDimension * (if (f.id.isEmpty()) 0.045f else 0.065f)
            drawCircle(ring, this.size.minDimension / 2 - w / 2, style = Stroke(w))
            if (f.dots) for (i in 0 until 20) { val a = Math.toRadians(i * 18.0); val r = this.size.minDimension / 2 - w / 2; drawCircle(Color.White, w * 0.26f, Offset(center.x + r * cos(a).toFloat(), center.y + r * sin(a).toFloat())) }
        }
        f.icons.forEach { (ic, deg, k) ->
            val a = Math.toRadians(deg.toDouble()); val r = size.value * 0.47f
            LifaIcon(ic, null, Modifier.offset((cos(a) * r).dp, (sin(a) * r).dp), size = size * k)
        }
    }
}

/** 「我」的頭像：照片或圖案，加上選好的框。 */
@Composable
fun MeAvatar(player: PlayerStateEntity, size: Dp, modifier: Modifier = Modifier, frame: String = player.avatarFrame) {
    val p = LifaTheme.colors
    AvatarFrame(frame, size, modifier) {
        Portrait(player.avatar, size = size * 0.93f, background = p.mint) { Text(app.everley.lifaos.ui.i18n.Lang.t(player.nickname).take(1).uppercase(), color = Color.White, style = MaterialTheme.typography.titleMedium.copy(fontSize = (size.value * 0.44f).sp)) }
    }
}
