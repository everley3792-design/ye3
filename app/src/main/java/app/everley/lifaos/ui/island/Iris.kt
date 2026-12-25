package app.everley.lifaos.ui.island

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import kotlin.math.hypot
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

/** 走進建築的圓形轉場：畫面收成一個圓、換頁、再打開。 */
object Iris {
    class Req(val at: Offset, val go: () -> Unit)
    val req = MutableStateFlow<Req?>(null)
    fun enter(at: Offset, go: () -> Unit) { req.value = Req(at, go) }
}

@Composable
fun IrisHost(motion: Boolean) {
    val r by Iris.req.collectAsState()
    val open = remember { Animatable(1f) }
    LaunchedEffect(r) {
        val q = r ?: return@LaunchedEffect
        if (!motion) { q.go(); Iris.req.value = null; return@LaunchedEffect }
        open.snapTo(1f)
        open.animateTo(0f, tween(300, easing = FastOutSlowInEasing))
        q.go()
        delay(90)
        open.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
        Iris.req.value = null
    }
    val q = r ?: return
    if (!motion) return
    Canvas(Modifier.fillMaxSize()) {
        val max = hypot(maxOf(q.at.x, size.width - q.at.x), maxOf(q.at.y, size.height - q.at.y))
        val rad = max * open.value
        if (open.value >= 1f) return@Canvas
        drawPath(Path().apply { fillType = PathFillType.EvenOdd; addRect(Rect(0f, 0f, size.width, size.height)); addOval(Rect(q.at, rad)) }, Color(0xFF3B2F2A))
    }
}
