// File: app/src/main/java/app/everley/lifaos/ui/theme/Color.kt
package app.everley.lifaos.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import app.everley.lifaos.data.preferences.ThemeMode

/**
 * 島嶼手機色票（與網頁版 flat.css 相同）。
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
    /** 島嶼手機的黃色選取框 */
    val sel: Color = Color(0xFFFFD93D),
    val sel2: Color = Color(0xFFF5BC00),
    val line2: Color = Color(0xFFE3D5AF),
    val cream2: Color = Color(0xFFFFF0C8),
    /** 紅點徽章 */
    val dot: Color = Color(0xFFF2756A),
    /** 各 App 底色的基底（網頁版 #FFFBEF） */
    val appBase: Color = Color(0xFFFFFBEF),
) {
    /** 給「深色字」用的同色系墨色：在淺色底的標籤上保持可讀 */
    fun inkOf(accent: Color): Color = lerp(accent, ink, if (isDark) 0.15f else 0.62f)
    /** 給「彩色淺底」用：卡片、標籤、選中狀態 */
    fun tint(accent: Color, amount: Float = if (isDark) 0.28f else 0.18f): Color = lerp(surface, accent, amount)
    /** 網頁版 color-mix(in srgb, accent X%, base) */
    fun mix(accent: Color, amount: Float, base: Color = surface): Color = lerp(base, accent, amount)
}

/** 島嶼手帳：奶油紙、木頭棕的字、海水藍綠與花朵色。 */
val NookPalette = LifaPalette(
    isDark = false,
    paper = Color(0xFFFBF4DC), paperDot = Color(0xFFEFE4C6), note = Color(0xFFFFF6DA), mintBg = Color(0xFFD5F3EA),
    surface = Color(0xFFFFFDF4), surface2 = Color(0xFFF7EDCF), line = Color(0xFFEFE3C6),
    ink = Color(0xFF5B4636), ink2 = Color(0xFF7A6552), ink3 = Color(0xFF86725E),
    mint = Color(0xFF12B5A2), leaf = Color(0xFF62BE54), sprout = Color(0xFFB4EE8E), ice = Color(0xFF5CC6E4),
    wood = Color(0xFFD9994A), sakura = Color(0xFFFB93AE), star = Color(0xFFFFD04A), indigo = Color(0xFF8C8AF0),
    coral = Color(0xFFF97A68), orange = Color(0xFFFDA04E),
    onMint = Color(0xFF102D27), onStar = Color(0xFF5B4018), onIce = Color(0xFF0B4C52),
    focus = Color(0xFFF5BC00), shadow = Color(0x4D8A6A3A), scrim = Color(0x73503E24),
    sel = Color(0xFFFFDD57), sel2 = Color(0xFFF5BC00), line2 = Color(0xFFE2D2AA), cream2 = Color(0xFFF9EFD0),
    dot = Color(0xFFF2756A), appBase = Color(0xFFFCF6E2),
)

/** 暖桃色版本（同一套元件，只換紙色）。 */
val SwitchPalette = NookPalette.copy(
    paper = Color(0xFFFFEFE4), paperDot = Color(0xFFF6DCCB), note = Color(0xFFFFE3C2), surface2 = Color(0xFFFFE8D8),
    line = Color(0xFFF3DCC9), line2 = Color(0xFFE8C9B0), cream2 = Color(0xFFFFE8D8), appBase = Color(0xFFFFF6EE),
)

/** 黃昏（網頁版 dusk）。 */
val TwilightPalette = LifaPalette(
    isDark = true,
    paper = Color(0xFF2A2540), paperDot = Color(0xFF443D63), note = Color(0xFF4C4366), mintBg = Color(0xFF24403E),
    surface = Color(0xFF3A3459), surface2 = Color(0xFF443D63), line = Color(0xFF4A4370),
    ink = Color(0xFFF6EFE0), ink2 = Color(0xFFCFC6E6), ink3 = Color(0xFFBAB2D9),
    mint = Color(0xFF4ED0BF), leaf = Color(0xFF6CCB6F), sprout = Color(0xFF8FE3A2), ice = Color(0xFF7FDCE6),
    wood = Color(0xFFD6A15A), sakura = Color(0xFFF2A3BE), star = Color(0xFFFFE07A), indigo = Color(0xFFA3B1FF),
    coral = Color(0xFFFF8A7E), orange = Color(0xFFFFB066),
    onMint = Color(0xFF0B2A28), onStar = Color(0xFF3A2C00), onIce = Color(0xFF0B3236),
    focus = Color(0xFFFFE07A), shadow = Color(0x66000000), scrim = Color(0xB3120E1C),
    sel = Color(0xFFFFD93D), sel2 = Color(0xFFF5BC00), line2 = Color(0xFF5B5384), cream2 = Color(0xFF443D63),
    appBase = Color(0xFF2A2540),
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

/** 很深的顏色先提亮再拿去染卡片，不然奶油紙會變成灰的。 */
fun Color.lifted(): Color {
    val m = maxOf(red, green, blue)
    if (m >= 0.45f || m < 0.02f) return this
    val k = 0.72f / m
    return Color((red * k).coerceAtMost(1f), (green * k).coerceAtMost(1f), (blue * k).coerceAtMost(1f), alpha)
}

/** 太亮的螢光色收斂一點，像畫在紙上的顏色；本來就柔的顏色不動。 */
fun Color.calmer(): Color {
    val max = maxOf(red, green, blue); val min = minOf(red, green, blue)
    val sat = if (max <= 0f) 0f else (max - min) / max
    if (max < 0.96f || sat < 0.3f) return this
    // 往灰一點的方向退兩成，再把亮度壓下來一點
    val top = max * 0.95f
    fun ch(v: Float) = (top - (max - v) * 0.8f).coerceIn(0f, 1f)
    return Color(ch(red), ch(green), ch(blue), alpha)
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
