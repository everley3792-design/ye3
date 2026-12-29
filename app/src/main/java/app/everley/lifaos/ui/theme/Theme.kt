// File: app/src/main/java/app/everley/lifaos/ui/theme/Theme.kt
package app.everley.lifaos.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.everley.lifaos.data.preferences.ThemeMode

/** 動態令牌：低刺激模式會關掉大部分動畫、彈跳與閃爍。 */
@Immutable
data class LifaMotion(
    val enabled: Boolean,
    /** 動畫時間倍率：0 代表直接跳到結果 */
    val scale: Float,
) {
    fun ms(base: Int): Int = if (!enabled) 0 else (base * scale).toInt()
}

/** 尺寸令牌：觸控熱區永遠 ≥ 48dp；低刺激模式再放大到 56dp。 */
@Immutable
data class LifaSizes(
    val minTouch: Dp,
    val bigTouch: Dp,
    val gutter: Dp,
    val gap: Dp,
)

val LocalLifaColors = staticCompositionLocalOf { NookPalette }
val LocalLifaMotion = staticCompositionLocalOf { LifaMotion(enabled = true, scale = 1f) }
/** 目前打開的 App 的代表色（網頁版的 --app）：背景、卡片角落、柔和按鈕、區塊小葉子都跟著它。 */
val LocalAppColor = androidx.compose.runtime.compositionLocalOf { androidx.compose.ui.graphics.Color(0xFF3CC7B5) }
val LocalLifaSizes = staticCompositionLocalOf { LifaSizes(minTouch = 48.dp, bigTouch = 56.dp, gutter = 16.dp, gap = 12.dp) }

/**
 * Lifa OS 主題：三種免費主題（島嶼晨光／蜜桃午後／黃昏星空）＋低刺激模式。
 * fontScale：1.0 標準、1.15 大、1.3 特大。anim：動畫可以和低刺激模式分開關。
 */
@Composable
fun LifaTheme(
    mode: ThemeMode = ThemeMode.NOOK,
    lowStim: Boolean = false,
    fontScale: Float = 1f,
    anim: Boolean = !lowStim,
    content: @Composable () -> Unit,
) {
    val base = paletteFor(mode)
    val colors = remember(mode, lowStim) { if (lowStim) base.calmed() else base }
    val motion = remember(anim) { LifaMotion(enabled = anim, scale = if (anim) 1f else 0f) }
    val sizes = remember(lowStim) {
        if (lowStim) LifaSizes(minTouch = 56.dp, bigTouch = 64.dp, gutter = 18.dp, gap = 14.dp)
        else LifaSizes(minTouch = 48.dp, bigTouch = 56.dp, gutter = 16.dp, gap = 12.dp)
    }
    val scheme = remember(colors) {
        if (colors.isDark) darkColorScheme(
            primary = colors.mint, onPrimary = colors.onMint, primaryContainer = colors.tint(colors.mint), onPrimaryContainer = colors.ink,
            secondary = colors.leaf, onSecondary = colors.paper, tertiary = colors.indigo, onTertiary = colors.paper,
            background = colors.paper, onBackground = colors.ink, surface = colors.surface, onSurface = colors.ink,
            surfaceVariant = colors.surface2, onSurfaceVariant = colors.ink2, outline = colors.line, outlineVariant = colors.line,
            error = colors.coral, onError = colors.paper, scrim = colors.scrim,
            surfaceContainer = colors.surface, surfaceContainerHigh = colors.surface2, surfaceContainerLow = colors.surface,
            surfaceContainerLowest = colors.paper, surfaceContainerHighest = colors.surface2,
        ) else lightColorScheme(
            primary = colors.mint, onPrimary = colors.onMint, primaryContainer = colors.tint(colors.mint), onPrimaryContainer = colors.ink,
            secondary = colors.leaf, onSecondary = colors.surface, tertiary = colors.indigo, onTertiary = colors.surface,
            background = colors.paper, onBackground = colors.ink, surface = colors.surface, onSurface = colors.ink,
            surfaceVariant = colors.surface2, onSurfaceVariant = colors.ink2, outline = colors.line, outlineVariant = colors.line,
            error = colors.coral, onError = colors.surface, scrim = colors.scrim,
            surfaceContainer = colors.surface, surfaceContainerHigh = colors.surface2, surfaceContainerLow = colors.surface,
            surfaceContainerLowest = colors.paper, surfaceContainerHighest = colors.surface2,
        )
    }
    CompositionLocalProvider(
        LocalLifaColors provides colors,
        LocalLifaMotion provides motion,
        LocalLifaSizes provides sizes,
    ) {
        MaterialTheme(colorScheme = scheme, typography = lifaTypography(fontScale), shapes = LifaShapes, content = content)
    }
}

/** 在畫面裡取用令牌：LifaTheme.colors.mint、LifaTheme.motion.enabled… */
object LifaTheme {
    val colors: LifaPalette
        @Composable @ReadOnlyComposable get() = LocalLifaColors.current
    val motion: LifaMotion
        @Composable @ReadOnlyComposable get() = LocalLifaMotion.current
    val sizes: LifaSizes
        @Composable @ReadOnlyComposable get() = LocalLifaSizes.current
    val app: androidx.compose.ui.graphics.Color
        @Composable @ReadOnlyComposable get() = LocalAppColor.current
}
