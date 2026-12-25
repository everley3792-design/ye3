// File: app/src/main/java/app/everley/lifaos/ui/screens/tea/TeaPaper.kt
package app.everley.lifaos.ui.screens.tea

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import kotlin.math.cos
import kotlin.math.sin

/** 私訊的信紙：底色兩段漸層、一種小花樣。[dark] 的時間字要用淺色。 */
class LetterPaper(val id: String, val name: String, val top: String, val bottom: String, val ink: String, val dark: Boolean = false, val draw: DrawScope.(Color) -> Unit)

/** 把一個小圖案鋪成錯開的格子。 */
private fun DrawScope.scatter(cell: Float, body: DrawScope.(Offset, Int) -> Unit) {
    val rows = (size.height / cell).toInt() + 2
    val cols = (size.width / cell).toInt() + 2
    for (r in 0 until rows) for (c in 0 until cols) body(Offset(c * cell + (if (r % 2 == 1) cell / 2 else 0f), r * cell + cell * 0.4f), r * 7 + c * 3)
}

private fun DrawScope.leaf(at: Offset, len: Float, deg: Float, c: Color) = rotate(deg, at) {
    drawPath(Path().apply { moveTo(at.x, at.y); quadraticTo(at.x + len / 2, at.y - len * 0.34f, at.x + len, at.y); quadraticTo(at.x + len / 2, at.y + len * 0.34f, at.x, at.y); close() }, c)
}

val PAPERS: List<LetterPaper> = listOf(
    LetterPaper("plain", "素紙", "#00FFFFFF", "#00FFFFFF", "#00FFFFFF") { },
    LetterPaper("lake", "湖水", "#DDF2EE", "#C6E6E4", "#8CC9C3") { c ->
        val u = density
        scatter(64 * u) { o, i -> for (k in 0..1) drawArc(c.copy(alpha = 0.34f - k * 0.12f), 200f, 140f, false, Offset(o.x, o.y + k * 7 * u), Size((26 + i % 3 * 6) * u, 10 * u), style = Stroke(2 * u, cap = StrokeCap.Round)) }
    },
    LetterPaper("bamboo", "竹影", "#EAF3DC", "#D6E8C8", "#8DB77A") { c ->
        val u = density
        listOf(0.08f, 0.30f, 0.72f, 0.93f).forEachIndexed { n, f ->
            val x = size.width * f; val w = (7 + n % 2 * 3) * u
            var y = -20 * u - n * 26 * u
            while (y < size.height) { drawRoundRect(c.copy(alpha = 0.20f), Offset(x, y), Size(w, 84 * u), CornerRadius(4 * u)); y += 88 * u }
            y = 40 * u + n * 70 * u
            while (y < size.height) { leaf(Offset(x + w, y), 46 * u, 24f + n * 6, c.copy(alpha = 0.26f)); leaf(Offset(x + w, y), 38 * u, -18f, c.copy(alpha = 0.20f)); y += 230 * u }
        }
    },
    LetterPaper("osmanthus", "桂花", "#FFF4D8", "#FBE6BC", "#EBA93A") { c ->
        val u = density
        scatter(58 * u) { o, i ->
            val r = (3.2f + i % 3 * 0.8f) * u
            for (k in 0 until 4) { val a = Math.PI / 2 * k + 0.4 + i; drawCircle(c.copy(alpha = 0.36f), r, Offset(o.x + (cos(a) * r).toFloat(), o.y + (sin(a) * r).toFloat())) }
            drawCircle(Color.White.copy(alpha = 0.7f), r * 0.42f, o)
        }
    },
    LetterPaper("gingham", "格紋桌布", "#FFF1F0", "#FFE7E6", "#F3A9AE") { c ->
        val s = 26 * density
        var x = 0f; while (x < size.width) { drawRect(c.copy(alpha = 0.16f), Offset(x, 0f), Size(s, size.height)); x += s * 2 }
        var y = 0f; while (y < size.height) { drawRect(c.copy(alpha = 0.16f), Offset(0f, y), Size(size.width, s)); y += s * 2 }
    },
    LetterPaper("rain", "雨窗", "#D8E4EE", "#C1D2E2", "#7F9DBB") { c ->
        val u = density
        scatter(40 * u) { o, i -> val l = (12 + i % 4 * 5) * u; drawLine(c.copy(alpha = 0.30f), o, Offset(o.x - l * 0.28f, o.y + l), 2 * u, StrokeCap.Round) }
    },
    LetterPaper("feather", "羽毛", "#EEEBFA", "#DDD8F4", "#9A8FD6") { c ->
        val u = density
        scatter(86 * u) { o, i ->
            rotate(-38f + i % 5 * 17f, o) {
                leaf(o, 40 * u, 0f, c.copy(alpha = 0.20f))
                drawLine(c.copy(alpha = 0.42f), Offset(o.x - 9 * u, o.y), Offset(o.x + 38 * u, o.y), 1.6f * u, StrokeCap.Round)
            }
        }
    },
    LetterPaper("night", "夜讀", "#2C3158", "#41457A", "#F6E7B0", dark = true) { c ->
        val u = density
        scatter(52 * u) { o, i -> drawCircle(c.copy(alpha = 0.22f + i % 4 * 0.12f), (1.1f + i % 3 * 0.5f) * u, Offset(o.x + i % 5 * 5 * u, o.y + i % 4 * 6 * u)) }
        drawCircle(c.copy(alpha = 0.14f), 90 * u, Offset(size.width * 0.86f, 60 * u)); drawCircle(c.copy(alpha = 0.20f), 56 * u, Offset(size.width * 0.86f, 60 * u))
    },
    LetterPaper("mushroom", "蘑菇國", "#FDEFE2", "#F8DFCB", "#D98663") { c ->
        val u = density
        scatter(76 * u) { o, _ ->
            drawRoundRect(c.copy(alpha = 0.16f), Offset(o.x - 4 * u, o.y), Size(8 * u, 12 * u), CornerRadius(4 * u))
            drawArc(c.copy(alpha = 0.30f), 180f, 180f, true, Offset(o.x - 13 * u, o.y - 12 * u), Size(26 * u, 24 * u))
            drawCircle(Color.White.copy(alpha = 0.6f), 2.2f * u, Offset(o.x - 4 * u, o.y - 6 * u)); drawCircle(Color.White.copy(alpha = 0.6f), 1.7f * u, Offset(o.x + 5 * u, o.y - 4 * u))
        }
    },
)

fun paperOf(id: String): LetterPaper = PAPERS.firstOrNull { it.id == id } ?: PAPERS[0]

fun Modifier.letterPaper(lp: LetterPaper): Modifier = if (lp.id == "plain") this else {
    val top = hexColor(lp.top); val bottom = hexColor(lp.bottom); val ink = hexColor(lp.ink)
    val body = lp.draw
    drawBehind { drawRect(Brush.verticalGradient(listOf(top, bottom))); body(this, ink) }
}

/** 換信紙：一排小張的，點了馬上換。 */
@Composable
fun PaperTray(now: String, onPick: (String) -> Unit) {
    val p = LifaTheme.colors
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PAPERS.forEachIndexed { i, lp ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(role = Role.Button) { SoundFx.step(i); onPick(lp.id) }.semantics { contentDescription = "信紙：${lp.name}" }) {
                Box(Modifier.size(58.dp, 72.dp).clip(RoundedCornerShape(18.dp)).background(p.surface).letterPaper(lp).then(if (lp.id == now) Modifier.border(3.5.dp, p.sel2, RoundedCornerShape(18.dp)) else Modifier))
                Text(lp.name, style = MaterialTheme.typography.labelSmall, color = if (lp.id == now) p.ink else p.ink3, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}
