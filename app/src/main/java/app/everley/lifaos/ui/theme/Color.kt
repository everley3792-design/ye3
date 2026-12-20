// File: app/src/main/java/app/everley/lifaos/ui/theme/Color.kt
package app.everley.lifaos.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import app.everley.lifaos.data.preferences.ThemeMode

/**
 * NookPhone 療癒掌機色票（社群整理參考值，非官方色碼）。
 * 文字一律用高對比深暖棕；三種主題免費切換，永遠不會出現在商城。
 * 所有文字色在各自的底色上都 ≥ 4.5:1（WCAG AA）。
 */
@Immutable
data class LifaPalette(
    val isDark: Boolean,
    val paper: Color,
    val paperDot: Color,
    val note: Color,
    val mintBg: Color,
    val surface: Color,
    val surface2: Color,
    val line: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val mint: Color,
    val leaf: Color,
    val sprout: Color,
    val ice: Color,
    val wood: Color,
    val sakura: Color,
    val star: Color,
    val indigo: Color,
    val coral: Color,
    val orange: Color,
    /** 放在彩色按鈕上的字色（白或深色，依按鈕底色決定） */
    val onMint: Color,
    val onStar: Color,
    val onIce: Color,
    val focus: Color,
    val shadow: Color,
    val scrim: Color,
) {
    /** 給「深色字」用的同色系墨色：在淺色底的標籤上保持可讀 */
    fun inkOf(accent: Color): Color = lerp(accent, ink, if (isDark) 0.15f else 0.62f)
    /** 給「彩色淺底」用：卡片、標籤、選中狀態 */
    fun tint(accent: Color, amount: Float = if (isDark) 0.28f else 0.18f): Color = lerp(surface, accent, amount)
}

val NookPalette = LifaPalette(
    isDark = false,
    paper = Color(0xFFFFFFFA), paperDot = Color(0xFFF1ECD9), note = Color(0xFFF8F4C7), mintBg = Color(0xFFEBFBF8),
    surface = Color(0xFFFFFFFF), surface2 = Color(0xFFF7F3E6), line = Color(0xFFE7DFC9),
    ink = Color(0xFF5B4630), ink2 = Color(0xFF725D44), ink3 = Color(0xFF7A6650),
    mint = Color(0xFF0CC6B8), leaf = Color(0xFF56BA5A), sprout = Color(0xFF9DFFB0), ice = Color(0xFF81F1F7),
    wood = Color(0xFFC48D3F), sakura = Color(0xFFFDC0C7), star = Color(0xFFFFF563), indigo = Color(0xFF8B9DF2),
    coral = Color(0xFFFF7366), orange = Color(0xFFF5A44C),
    onMint = Color(0xFF0B3F3A), onStar = Color(0xFF5A4300), onIce = Color(0xFF0B4C52),
    focus = Color(0xFF0CC6B8), shadow = Color(0x26775A2E), scrim = Color(0x8C3B2E1E),
)

val SwitchPalette = LifaPalette(
    isDark = false,
    paper = Color(0xFFFFF1E6), paperDot = Color(0xFFF6DFCC), note = Color(0xFFFFE6C7), mintBg = Color(0xFFFFE9DF),
    surface = Color(0xFFFFFAF4), surface2 = Color(0xFFFCEBDD), line = Color(0xFFF0D7C2),
    ink = Color(0xFF4A3428), ink2 = Color(0xFF66493A), ink3 = Color(0xFF715243),
    mint = Color(0xFF13B7AA), leaf = Color(0xFF4FAE52), sprout = Color(0xFFA8F0B8), ice = Color(0xFF8EE3EE),
    wood = Color(0xFFC07A3A), sakura = Color(0xFFFFB3A8), star = Color(0xFFFFD86B), indigo = Color(0xFF8E8FE6),
    coral = Color(0xFFFF6F5E), orange = Color(0xFFFF9A55),
    onMint = Color(0xFF0B3F3A), onStar = Color(0xFF5A3800), onIce = Color(0xFF0B4C52),
    focus = Color(0xFFFF7A52), shadow = Color(0x2E8A4A2A), scrim = Color(0x8C3A2318),
)

val TwilightPalette = LifaPalette(
    isDark = true,
    paper = Color(0xFF231F33), paperDot = Color(0xFF2C2640), note = Color(0xFF3A3352), mintBg = Color(0xFF223A40),
    surface = Color(0xFF302A45), surface2 = Color(0xFF3B3454), line = Color(0xFF4A4266),
    ink = Color(0xFFF3EAD8), ink2 = Color(0xFFD9CDB8), ink3 = Color(0xFFBAB2D9),
    mint = Color(0xFF2BD4C6), leaf = Color(0xFF6CCB6F), sprout = Color(0xFF8FE3A2), ice = Color(0xFF7FDCE6),
    wood = Color(0xFFD6A15A), sakura = Color(0xFFF2A3BE), star = Color(0xFFFFE07A), indigo = Color(0xFFA3B1FF),
    coral = Color(0xFFFF8A7E), orange = Color(0xFFFFB066),
    onMint = Color(0xFF0B2A28), onStar = Color(0xFF3A2C00), onIce = Color(0xFF0B3236),
    focus = Color(0xFFFFE07A), shadow = Color(0x66000000), scrim = Color(0xB3120E1C),
)

fun paletteFor(mode: ThemeMode): LifaPalette = when (mode) {
    ThemeMode.NOOK -> NookPalette
    ThemeMode.SWITCH -> SwitchPalette
    ThemeMode.TWILIGHT -> TwilightPalette
}

/** 低刺激模式：把強調色往灰階拉 35%，降低飽和度，但文字對比不變。 */
fun LifaPalette.calmed(): LifaPalette {
    val gray = if (isDark) Color(0xFF8C8799) else Color(0xFFBDB6A6)
    fun c(x: Color) = lerp(x, gray, 0.35f)
    return copy(mint = c(mint), leaf = c(leaf), sprout = c(sprout), ice = c(ice), wood = c(wood), sakura = c(sakura), star = c(star), indigo = c(indigo), coral = c(coral), orange = c(orange))
}

/** 把資料庫裡的 #RRGGBB 字串轉成顏色；格式錯誤時退回薄荷青。 */
fun hexColor(hex: String, fallback: Color = Color(0xFF0CC6B8)): Color {
    val h = hex.trim().removePrefix("#")
    val v = h.toLongOrNull(16) ?: return fallback
    return when (h.length) {
        6 -> Color(0xFF000000 or v)
        8 -> Color(v)
        3 -> {
            val r = (v shr 8) and 0xF; val g = (v shr 4) and 0xF; val b = v and 0xF
            Color(0xFF000000 or (r * 17 shl 16) or (g * 17 shl 8) or (b * 17))
        }
        else -> fallback
    }
}

/** 依底色決定字要用深色還是白色（WCAG 相對亮度）。 */
fun readableOn(bg: Color, light: Color = Color.White, dark: Color = Color(0xFF3B2E1E)): Color {
    fun ch(c: Float) = if (c <= 0.03928f) c / 12.92f else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    val lum = 0.2126f * ch(bg.red) + 0.7152f * ch(bg.green) + 0.0722f * ch(bg.blue)
    return if (lum > 0.42f) dark else light
}
