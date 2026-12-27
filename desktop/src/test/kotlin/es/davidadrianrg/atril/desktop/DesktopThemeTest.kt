package es.davidadrianrg.atril.desktop

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import es.davidadrianrg.atril.desktop.theme.DarkColorScheme
import es.davidadrianrg.atril.desktop.theme.DesktopTypography
import es.davidadrianrg.atril.desktop.theme.LightColorScheme
import es.davidadrianrg.atril.theme.ThemeTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopThemeTest {

    @Test
    fun `dark scheme is built from the shared Midnight Arcade tokens`() {
        val tokens = ThemeTokens.darkColors
        assertEquals(Color(tokens.primary), DarkColorScheme.primary)
        assertEquals(Color(tokens.onPrimary), DarkColorScheme.onPrimary)
        assertEquals(Color(tokens.primaryContainer), DarkColorScheme.primaryContainer)
        assertEquals(Color(tokens.secondary), DarkColorScheme.secondary)
        assertEquals(Color(tokens.tertiary), DarkColorScheme.tertiary)
        assertEquals(Color(tokens.error), DarkColorScheme.error)
        assertEquals(Color(tokens.surface), DarkColorScheme.surface)
        assertEquals(Color(tokens.onSurface), DarkColorScheme.onSurface)
        assertEquals(Color(tokens.surfaceContainerLow), DarkColorScheme.surfaceContainerLow)
        assertEquals(Color(tokens.surfaceContainerHighest), DarkColorScheme.surfaceContainerHighest)
        assertEquals(Color(tokens.outlineVariant), DarkColorScheme.outlineVariant)
    }

    @Test
    fun `light scheme is built from the shared tokens and is lighter than the dark one`() {
        val tokens = ThemeTokens.lightColors
        assertEquals(Color(tokens.primary), LightColorScheme.primary)
        assertEquals(Color(tokens.onPrimary), LightColorScheme.onPrimary)
        assertEquals(Color(tokens.primaryContainer), LightColorScheme.primaryContainer)
        assertEquals(Color(tokens.secondary), LightColorScheme.secondary)
        assertEquals(Color(tokens.tertiary), LightColorScheme.tertiary)
        assertEquals(Color(tokens.error), LightColorScheme.error)
        assertEquals(Color(tokens.surface), LightColorScheme.surface)
        assertEquals(Color(tokens.onSurface), LightColorScheme.onSurface)
        assertEquals(Color(tokens.surfaceContainerLow), LightColorScheme.surfaceContainerLow)
        assertEquals(Color(tokens.surfaceContainerHighest), LightColorScheme.surfaceContainerHighest)
        assertEquals(Color(tokens.outlineVariant), LightColorScheme.outlineVariant)

        assertNotEquals(DarkColorScheme.surface, LightColorScheme.surface)
        assertTrue(
            "El esquema claro debe tener una superficie más luminosa que el oscuro",
            LightColorScheme.surface.luminance() > DarkColorScheme.surface.luminance(),
        )
    }

    @Test
    fun `desktop typography uses the shared type scale in sp`() {
        val tokens = ThemeTokens.typography
        assertEquals(tokens.headlineLarge.fontSizeSp, DesktopTypography.headlineLarge.fontSize.value, 0.001f)
        assertEquals(tokens.bodyMedium.fontSizeSp, DesktopTypography.bodyMedium.fontSize.value, 0.001f)
        assertEquals(tokens.labelSmall.fontSizeSp, DesktopTypography.labelSmall.fontSize.value, 0.001f)
        assertEquals(tokens.headlineLarge.lineHeightSp, DesktopTypography.headlineLarge.lineHeight.value, 0.001f)
    }
}
