package es.davidadrianrg.atril.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import es.davidadrianrg.atril.theme.TextStyleTokens
import es.davidadrianrg.atril.theme.ThemeFontWeight
import es.davidadrianrg.atril.theme.ThemeTokens

private fun TextStyleTokens.toTextStyle(): TextStyle = TextStyle(
    fontWeight = when (fontWeight) {
        ThemeFontWeight.Normal -> FontWeight.Normal
        ThemeFontWeight.Medium -> FontWeight.Medium
        ThemeFontWeight.SemiBold -> FontWeight.SemiBold
        ThemeFontWeight.Bold -> FontWeight.Bold
    },
    fontSize = fontSizeSp.sp,
    lineHeight = lineHeightSp.sp,
    letterSpacing = letterSpacingSp.sp,
)

private fun themeTypography(): Typography {
    val t = ThemeTokens.typography
    return Typography(
        headlineLarge = t.headlineLarge.toTextStyle(),
        headlineMedium = t.headlineMedium.toTextStyle(),
        headlineSmall = t.headlineSmall.toTextStyle(),
        titleLarge = t.titleLarge.toTextStyle(),
        titleMedium = t.titleMedium.toTextStyle(),
        titleSmall = t.titleSmall.toTextStyle(),
        bodyLarge = t.bodyLarge.toTextStyle(),
        bodyMedium = t.bodyMedium.toTextStyle(),
        bodySmall = t.bodySmall.toTextStyle(),
        labelLarge = t.labelLarge.toTextStyle(),
        labelMedium = t.labelMedium.toTextStyle(),
        labelSmall = t.labelSmall.toTextStyle(),
    )
}

val Typography: Typography = themeTypography()
