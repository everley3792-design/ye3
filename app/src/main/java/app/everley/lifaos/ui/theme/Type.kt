// File: app/src/main/java/app/everley/lifaos/ui/theme/Type.kt
package app.everley.lifaos.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import app.everley.lifaos.R

/**
 * 字體：和網頁版一樣用 Fredoka（圓潤的英文與數字，開源 OFL 授權，打包在 App 裡），
 * 中文自動退回手機內建的思源黑體／Noto Sans CJK。完全離線。
 * 字級對應網頁版：xs 11.5、sm 13、md 15、lg 18、xl 23、2xl 30、3xl 46；標題字重 900。
 */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val Fredoka: FontFamily = FontFamily(
    Font(R.font.fredoka, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.fredoka, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.fredoka, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.fredoka, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.fredoka, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.fredoka, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
)

/** 介面主字體：jf open 粉圓 2.1（justfont，OFL 授權，原檔打包）——圓圓的繁體中文，像手寫在貼紙上。粗體由系統加粗。 */
val Huninn: FontFamily = FontFamily(Font(R.font.huninn, FontWeight.Normal))

fun lifaTypography(scale: Float = 1f): Typography {
    val f = Huninn
    fun s(size: Double, weight: FontWeight, line: Double, track: Double = 0.0) = TextStyle(
        fontFamily = f, fontWeight = weight, fontSize = (size * scale).sp, lineHeight = (line * scale).sp,
        letterSpacing = if (track == 0.0) TextUnit.Unspecified else track.sp,
        // 粉圓的字框比較矮：行高上下都保留、字放正中間，標題和小字才不會黏在一起
        lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.None),
    )
    return Typography(
        displayLarge = s(58.0, FontWeight.Bold, 60.0, 1.0),
        displayMedium = s(46.0, FontWeight.Black, 50.0),
        displaySmall = s(30.0, FontWeight.Black, 36.0),
        headlineLarge = s(26.0, FontWeight.Black, 32.0),
        headlineMedium = s(23.0, FontWeight.Black, 29.0),
        headlineSmall = s(20.0, FontWeight.Black, 26.0),
        titleLarge = s(18.0, FontWeight.Black, 24.0),
        titleMedium = s(15.0, FontWeight.Bold, 21.0),
        titleSmall = s(14.0, FontWeight.Bold, 20.0),
        bodyLarge = s(16.0, FontWeight.Medium, 25.0),
        bodyMedium = s(14.5, FontWeight.Medium, 23.0),
        bodySmall = s(13.0, FontWeight.Medium, 20.0),
        labelLarge = s(13.0, FontWeight.Bold, 18.0),
        labelMedium = s(12.0, FontWeight.Bold, 17.0),
        labelSmall = s(12.0, FontWeight.Bold, 16.0),
    )
}

/** 大數字（鈴錢、倒數時間）用等寬數字，跳動時不會左右晃。 */
val TabularNumbers = TextStyle(fontFeatureSettings = "tnum")
