package es.davidadrianrg.atril.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTokensTest {

    private fun luminance(argb: Long): Double {
        fun channel(shift: Int): Double {
            val c = ((argb shr shift) and 0xFF) / 255.0
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    private fun contrast(a: Long, b: Long): Double {
        val la = luminance(a)
        val lb = luminance(b)
        val lighter = maxOf(la, lb)
        val darker = minOf(la, lb)
        return (lighter + 0.05) / (darker + 0.05)
    }

    @Test
    fun `theme selection picks dark or light palette`() {
        assertSame(ThemeTokens.darkColors, ThemeTokens.colors(darkTheme = true))
        assertSame(ThemeTokens.lightColors, ThemeTokens.colors(darkTheme = false))
    }

    @Test
    fun `both palettes define every Material 3 role with an opaque ARGB color`() {
        val dark = ThemeTokens.darkColors.roles()
        val light = ThemeTokens.lightColors.roles()
        assertEquals(35, dark.size)
        assertEquals(35, light.size)
        assertEquals(dark.keys, light.keys)
        for ((name, value) in dark + light) {
            val alpha = (value shr 24) and 0xFF
            assertEquals("$name debe ser opaco", 0xFFL, alpha)
            assertTrue("$name debe ser ARGB de 32 bits", value in 0..0xFFFFFFFFL)
        }
    }

    @Test
    fun `light and dark palettes really differ on the load-bearing roles`() {
        val dark = ThemeTokens.darkColors
        val light = ThemeTokens.lightColors
        listOf(
            "primary" to (dark.primary to light.primary),
            "onPrimary" to (dark.onPrimary to light.onPrimary),
            "secondary" to (dark.secondary to light.secondary),
            "tertiary" to (dark.tertiary to light.tertiary),
            "error" to (dark.error to light.error),
            "surface" to (dark.surface to light.surface),
            "onSurface" to (dark.onSurface to light.onSurface),
            "surfaceContainer" to (dark.surfaceContainer to light.surfaceContainer),
            "outline" to (dark.outline to light.outline),
        ).forEach { (name, pair) ->
            assertNotEquals("$name debe cambiar entre claro y oscuro", pair.first, pair.second)
        }
    }

    @Test
    fun `semantic color pairs meet WCAG AA text contrast in both themes`() {
        val pairs: List<Pair<String, (ThemeColorTokens) -> Pair<Long, Long>>> = listOf(
            "onPrimary sobre primary" to { it.onPrimary to it.primary },
            "onPrimaryContainer sobre primaryContainer" to { it.onPrimaryContainer to it.primaryContainer },
            "onSecondary sobre secondary" to { it.onSecondary to it.secondary },
            "onSecondaryContainer sobre secondaryContainer" to { it.onSecondaryContainer to it.secondaryContainer },
            "onTertiary sobre tertiary" to { it.onTertiary to it.tertiary },
            "onError sobre error" to { it.onError to it.error },
            "onErrorContainer sobre errorContainer" to { it.onErrorContainer to it.errorContainer },
            "onSurface sobre surface" to { it.onSurface to it.surface },
            "onSurface sobre surfaceContainer" to { it.onSurface to it.surfaceContainer },
            "onSurface sobre surfaceContainerLow" to { it.onSurface to it.surfaceContainerLow },
            "onSurface sobre surfaceContainerHigh" to { it.onSurface to it.surfaceContainerHigh },
            "onSurfaceVariant sobre surface" to { it.onSurfaceVariant to it.surface },
            "onSurfaceVariant sobre surfaceContainerLow" to { it.onSurfaceVariant to it.surfaceContainerLow },
            "onSurfaceVariant sobre surfaceContainerHighest" to { it.onSurfaceVariant to it.surfaceContainerHighest },
        )
        for (themeName in listOf("dark", "light")) {
            val palette = ThemeTokens.colors(darkTheme = themeName == "dark")
            for ((label, pair) in pairs) {
                val (text, background) = pair(palette)
                val ratio = contrast(text, background)
                assertTrue(
                    "$themeName: $label contrast ${"%.2f".format(ratio)} < 4.5",
                    ratio >= 4.5,
                )
            }
        }
    }

    @Test
    fun `typography scale is complete and preserves the Midnight Arcade hierarchy`() {
        val t = ThemeTokens.typography
        val styles = listOf(
            t.headlineLarge, t.headlineMedium, t.headlineSmall,
            t.titleLarge, t.titleMedium, t.titleSmall,
            t.bodyLarge, t.bodyMedium, t.bodySmall,
            t.labelLarge, t.labelMedium, t.labelSmall,
        )
        assertEquals(12, styles.size)
        for (style in styles) {
            assertTrue(style.fontSizeSp > 0f)
            assertTrue(style.lineHeightSp >= style.fontSizeSp)
            assertTrue(style.fontWeight.weight in 400..700)
        }
        assertEquals(30f, t.headlineLarge.fontSizeSp, 0.001f)
        assertEquals(ThemeFontWeight.Bold, t.headlineLarge.fontWeight)
        assertEquals(16f, t.bodyLarge.fontSizeSp, 0.001f)
        assertEquals(14f, t.bodyMedium.fontSizeSp, 0.001f)
        assertEquals(ThemeFontWeight.Normal, t.bodyMedium.fontWeight)
        assertEquals(11f, t.labelSmall.fontSizeSp, 0.001f)
        assertEquals(-0.5f, t.headlineLarge.letterSpacingSp, 0.001f)
    }

    @Test
    fun `shared shape and spacing scales keep the 4dp baseline`() {
        assertEquals(0, ThemeTokens.Spacing.xxs % 2)
        assertEquals(0, ThemeTokens.Spacing.xs % 4)
        assertEquals(0, ThemeTokens.Spacing.sm % 4)
        assertEquals(0, ThemeTokens.Spacing.md % 4)
        assertEquals(0, ThemeTokens.Spacing.lg % 4)
        assertEquals(0, ThemeTokens.Spacing.xl % 4)
        assertEquals(0, ThemeTokens.Spacing.xxl % 4)
        assertTrue(ThemeTokens.Radii.extraSmall < ThemeTokens.Radii.small)
        assertTrue(ThemeTokens.Radii.small < ThemeTokens.Radii.medium)
        assertTrue(ThemeTokens.Radii.medium < ThemeTokens.Radii.large)
        assertTrue(ThemeTokens.Radii.large < ThemeTokens.Radii.extraLarge)
        assertTrue(ThemeTokens.Radii.extraLarge < ThemeTokens.Radii.full)
    }
}
