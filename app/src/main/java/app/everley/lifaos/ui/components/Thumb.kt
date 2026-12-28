// File: app/src/main/java/app/everley/lifaos/ui/components/Thumb.kt
package app.everley.lifaos.ui.components

import app.everley.lifaos.ui.theme.LifaTheme
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** 右下角的大按鈕：每一頁最常做的那一件，放在拇指本來就在的地方。 */
object ThumbSpot {
    class Act(val label: String, val icon: String, /** 一步一步的流程：捲動時也不縮小 */ val stay: Boolean = false) { var go: () -> Unit = {} }
    var now by mutableStateOf<Act?>(null)
}

/** 在一頁裡登記它的主要動作；離開那頁就自己收走。 */
@Composable
fun Thumb(label: String, icon: String = "plus", stay: Boolean = false, go: () -> Unit) {
    val a = remember(label, icon) { ThumbSpot.Act(label, icon, stay) }
    SideEffect { a.go = go }
    DisposableEffect(a) { ThumbSpot.now = a; onDispose { if (ThumbSpot.now === a) ThumbSpot.now = null } }
}

@Composable
fun ThumbHost(modifier: Modifier = Modifier, small: Boolean = false) {
    val now = ThumbSpot.now; var last by remember { mutableStateOf<ThumbSpot.Act?>(null) }; if (now != null && last !== now) last = now
    val pop = spring<Float>(dampingRatio = 0.62f, stiffness = 620f)
    AnimatedVisibility(now != null, modifier, enter = fadeIn() + scaleIn(pop, 0.7f), exit = fadeOut() + scaleOut(targetScale = 0.8f)) {
        last?.let { a ->
            androidx.compose.animation.AnimatedContent(small && !a.stay, label = "thumb", contentAlignment = androidx.compose.ui.Alignment.BottomEnd, transitionSpec = { (fadeIn() + scaleIn(pop, 0.7f)) togetherWith fadeOut() }) { s ->
                if (s) IconCircleButton(a.icon, a.label, { a.go() }, Modifier.padding(end = 14.dp, bottom = 8.dp), size = 54.dp, background = LifaTheme.colors.leaf, tint = androidx.compose.ui.graphics.Color.White)
                else NookButton(a.label, { a.go() }, Modifier.padding(end = 14.dp, bottom = 6.dp), kind = ButtonKind.LEAF, icon = a.icon, big = true)
            }
        }
    }
}
