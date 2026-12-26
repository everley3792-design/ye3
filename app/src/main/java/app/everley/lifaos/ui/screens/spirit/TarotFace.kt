// File: app/src/main/java/app/everley/lifaos/ui/screens/spirit/TarotFace.kt
package app.everley.lifaos.ui.screens.spirit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.Haptics
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.local.entity.*
import app.everley.lifaos.ui.LifaViewModel
import app.everley.lifaos.ui.components.*
import app.everley.lifaos.ui.navigation.AppScope
import app.everley.lifaos.ui.screens.common.*
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.Fredoka
import app.everley.lifaos.ui.theme.hexColor
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import app.everley.lifaos.data.content.TarotBook
import app.everley.lifaos.ui.art.SvgArt
import app.everley.lifaos.ui.art.TarotArt

/** 牌背：斜紋、月亮和一顆星。畫在畫布上，洗牌的時候七十八張一起動也不會卡。 */
internal fun DrawScope.drawTarotBack(tint: Color, star: Color) {
    val w = size.width; val h = size.height; val r = CornerRadius(w * 0.11f)
    drawRoundRect(Color(0xFFFFF6DC), cornerRadius = r); val m = w * 0.045f
    clipPath(Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(m, m, w - m, h - m, CornerRadius(w * 0.08f))) }) {
        drawRect(tint); val st = w / 7; var x = -h; while (x < w) { drawLine(Color.White, Offset(x, h), Offset(x + h, 0f), st * 0.26f, alpha = 0.16f); x += st }
        drawRoundRect(Color(0xFFFFF6DC), Offset(m * 2.3f, m * 2.3f), Size(w - m * 4.6f, h - m * 4.6f), CornerRadius(w * 0.05f), alpha = 0.75f, style = Stroke(w * 0.014f))
        val c = Offset(w / 2, h / 2); drawCircle(Color(0xFFFFF6DC), w * 0.23f, c); drawCircle(tint, w * 0.19f, c + Offset(w * 0.075f, -w * 0.03f))
        val p = Path(); for (i in 0 until 10) { val a = -Math.PI / 2 + i * Math.PI / 5; val q = if (i % 2 == 0) w * 0.085f else w * 0.038f; val px = c.x + w * 0.07f + (q * kotlin.math.cos(a)).toFloat(); val py = c.y - w * 0.01f + (q * kotlin.math.sin(a)).toFloat(); if (i == 0) p.moveTo(px, py) else p.lineTo(px, py) }; p.close(); drawPath(p, star)
        for (k in listOf(Offset(w * 0.2f, h * 0.14f), Offset(w * 0.8f, h * 0.14f), Offset(w * 0.2f, h * 0.86f), Offset(w * 0.8f, h * 0.86f))) drawCircle(star, w * 0.03f, k)
    }
}
@Composable
internal fun rememberBack(wPx: Int, hPx: Int, tint: Color): ImageBitmap { val star = Color(0xFFFFE08A); return remember(wPx, hPx, tint) { ImageBitmap(wPx.coerceAtLeast(2), hPx.coerceAtLeast(2)).also { b -> CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(b), Size(b.width.toFloat(), b.height.toFloat())) { drawTarotBack(tint, star) } } } }

@Composable
fun TarotBack(w: Dp, modifier: Modifier = Modifier, tint: Color = Color(0xFF6E66B8)) = Canvas(modifier.size(w, w * 1.5f)) { drawTarotBack(tint, Color(0xFFFFE08A)) }

/** 牌面：插畫、名字、元素。own 是自己畫的牌（照片），有的話就用你的。 */
@Composable
fun TarotCardFace(card: TarotCardEntity, reversed: Boolean, w: Dp, modifier: Modifier = Modifier, own: String = "", names: Boolean = true) {
    val c = LocalContext.current; val art = remember(card.nameEn) { TarotArt.svg(c, card.nameEn) }
    Column(modifier.size(w, w * 1.5f).graphicsLayer { rotationZ = if (reversed) 180f else 0f }.clip(RoundedCornerShape(w * 0.11f)).background(Color(0xFFFFFBEC)).border(w * 0.02f, Color(0xFFD9B878), RoundedCornerShape(w * 0.11f)).padding(w * 0.05f), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(w * 0.075f)).background(Color(0xFFF3E9D0)), contentAlignment = Alignment.Center) {
            if (own.isNotBlank()) Pic(own, Modifier.fillMaxSize(), edge = 700, description = card.name) else if (art != null) SvgArt(art, Modifier.fillMaxSize(), animated = false, fill = true) else LifaIcon(card.art.ifBlank { "cards" }, null, size = w * 0.44f)
        }
        if (names) Text(card.name, style = MaterialTheme.typography.titleMedium, fontSize = with(LocalDensity.current) { (w * 0.105f).toSp() }, lineHeight = with(LocalDensity.current) { (w * 0.13f).toSp() }, color = Color(0xFF4A3A2C), textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.padding(top = w * 0.025f))
    }
}

/** 反光：手機傾斜或翻牌的時候，亮的那一條會滑過牌面 */
internal fun Modifier.glare(x: () -> Float): Modifier = drawWithContent {
    drawContent(); val k = x().coerceIn(-1.4f, 1.4f); val cx = size.width * (0.5f + k * 0.9f)
    drawRoundRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.34f), Color(0x55FFE9F5), Color.Transparent), Offset(cx - size.width * 0.42f, 0f), Offset(cx + size.width * 0.42f, size.height * 0.4f)), cornerRadius = CornerRadius(size.width * 0.11f))
}
