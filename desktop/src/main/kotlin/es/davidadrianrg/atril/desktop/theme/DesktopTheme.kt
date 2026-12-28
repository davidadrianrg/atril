package es.davidadrianrg.atril.desktop.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import es.davidadrianrg.atril.theme.TextStyleTokens
import es.davidadrianrg.atril.theme.ThemeColorTokens
import es.davidadrianrg.atril.theme.ThemeFontWeight
import es.davidadrianrg.atril.theme.ThemeTokens

// ─────────────────────────────────────────────────────────────────────────
// Tema de escritorio "Midnight Arcade".
//
// La paleta y la tipografía vienen de :core (ThemeTokens), la misma fuente
// que usa la app Android. El escritorio sigue el tema del sistema
// (claro/oscuro) en lugar de quedarse siempre en oscuro.
// ─────────────────────────────────────────────────────────────────────────

private fun ThemeColorTokens.toDarkColorScheme(): ColorScheme = darkColorScheme(
    primary = Color(primary),
    onPrimary = Color(onPrimary),
    primaryContainer = Color(primaryContainer),
    onPrimaryContainer = Color(onPrimaryContainer),
    secondary = Color(secondary),
    onSecondary = Color(onSecondary),
    secondaryContainer = Color(secondaryContainer),
    onSecondaryContainer = Color(onSecondaryContainer),
    tertiary = Color(tertiary),
    onTertiary = Color(onTertiary),
    tertiaryContainer = Color(tertiaryContainer),
    onTertiaryContainer = Color(onTertiaryContainer),
    error = Color(error),
    onError = Color(onError),
    errorContainer = Color(errorContainer),
    onErrorContainer = Color(onErrorContainer),
    background = Color(background),
    onBackground = Color(onBackground),
    surface = Color(surface),
    onSurface = Color(onSurface),
    surfaceVariant = Color(surfaceVariant),
    onSurfaceVariant = Color(onSurfaceVariant),
    outline = Color(outline),
    outlineVariant = Color(outlineVariant),
    scrim = Color(scrim),
    inverseSurface = Color(inverseSurface),
    inverseOnSurface = Color(inverseOnSurface),
    inversePrimary = Color(inversePrimary),
    surfaceDim = Color(surfaceDim),
    surfaceBright = Color(surfaceBright),
    surfaceContainerLowest = Color(surfaceContainerLowest),
    surfaceContainerLow = Color(surfaceContainerLow),
    surfaceContainer = Color(surfaceContainer),
    surfaceContainerHigh = Color(surfaceContainerHigh),
    surfaceContainerHighest = Color(surfaceContainerHighest),
)

private fun ThemeColorTokens.toLightColorScheme(): ColorScheme = lightColorScheme(
    primary = Color(primary),
    onPrimary = Color(onPrimary),
    primaryContainer = Color(primaryContainer),
    onPrimaryContainer = Color(onPrimaryContainer),
    secondary = Color(secondary),
    onSecondary = Color(onSecondary),
    secondaryContainer = Color(secondaryContainer),
    onSecondaryContainer = Color(onSecondaryContainer),
    tertiary = Color(tertiary),
    onTertiary = Color(onTertiary),
    tertiaryContainer = Color(tertiaryContainer),
    onTertiaryContainer = Color(onTertiaryContainer),
    error = Color(error),
    onError = Color(onError),
    errorContainer = Color(errorContainer),
    onErrorContainer = Color(onErrorContainer),
    background = Color(background),
    onBackground = Color(onBackground),
    surface = Color(surface),
    onSurface = Color(onSurface),
    surfaceVariant = Color(surfaceVariant),
    onSurfaceVariant = Color(onSurfaceVariant),
    outline = Color(outline),
    outlineVariant = Color(outlineVariant),
    scrim = Color(scrim),
    inverseSurface = Color(inverseSurface),
    inverseOnSurface = Color(inverseOnSurface),
    inversePrimary = Color(inversePrimary),
    surfaceDim = Color(surfaceDim),
    surfaceBright = Color(surfaceBright),
    surfaceContainerLowest = Color(surfaceContainerLowest),
    surfaceContainerLow = Color(surfaceContainerLow),
    surfaceContainer = Color(surfaceContainer),
    surfaceContainerHigh = Color(surfaceContainerHigh),
    surfaceContainerHighest = Color(surfaceContainerHighest),
)

val DarkColorScheme: ColorScheme =
    ThemeTokens.colors(darkTheme = true).toDarkColorScheme()

val LightColorScheme: ColorScheme =
    ThemeTokens.colors(darkTheme = false).toLightColorScheme()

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

private fun desktopTypography(): Typography {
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

val DesktopTypography: Typography = desktopTypography()

@Composable
fun AtrilDesktopTheme(
    // Sigue el tema del sistema (claro/oscuro), igual que la app Android.
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = DesktopTypography,
        content = content,
    )
}
