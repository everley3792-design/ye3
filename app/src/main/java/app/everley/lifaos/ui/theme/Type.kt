// File: app/src/main/java/app/everley/lifaos/ui/theme/Type.kt
package app.everley.lifaos.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * 字體：完全離線，使用系統內建字型（中文會用手機內建的思源黑體／Noto Sans CJK）。
 * 字重偏粗、行高寬鬆，躺著看也不吃力。scale 對應設定裡的「標準／大／特大」。
 */
fun lifaTypography(scale: Float = 1f): Typography {
    val f = FontFamily.SansSerif
    fun s(size: Int, weight: FontWeight, line: Int, track: Double = 0.0) = TextStyle(
        fontFamily = f, fontWeight = weight, fontSize = (size * scale).sp, lineHeight = (line * scale).sp,
        letterSpacing = if (track == 0.0) TextUnit.Unspecified else track.sp,
    )
    return Typography(
        displayLarge = s(46, FontWeight.Black, 52, -0.5),
        displayMedium = s(38, FontWeight.Black, 44, -0.3),
        displaySmall = s(30, FontWeight.ExtraBold, 36),
        headlineLarge = s(26, FontWeight.ExtraBold, 32),
        headlineMedium = s(22, FontWeight.ExtraBold, 28),
        headlineSmall = s(20, FontWeight.Bold, 26),
        titleLarge = s(19, FontWeight.ExtraBold, 25),
        titleMedium = s(16, FontWeight.Bold, 22),
        titleSmall = s(14, FontWeight.Bold, 20),
        bodyLarge = s(16, FontWeight.Medium, 24),
        bodyMedium = s(14, FontWeight.Medium, 21),
        bodySmall = s(12, FontWeight.Medium, 18),
        labelLarge = s(15, FontWeight.Bold, 20),
        labelMedium = s(13, FontWeight.Bold, 18),
        labelSmall = s(11, FontWeight.Bold, 15),
    )
}

/** 大數字（鈴錢、倒數時間）用等寬數字，跳動時不會左右晃。 */
val TabularNumbers = TextStyle(fontFeatureSettings = "tnum")
