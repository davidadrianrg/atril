package es.davidadrianrg.atril.theme

// ─────────────────────────────────────────────────────────────────────────
// Tokens de tema "Midnight Arcade" — única fuente de verdad para Android y
// escritorio.
//
// Kotlin/JVM puro (sin Compose ni Android): los colores se guardan como ARGB
// de 32 bits (0xAARRGGBB) y la tipografía en sp. Cada capa de UI construye su
// ColorScheme / Typography / Shapes a partir de aquí, sin repetir hex.
//
// Dark-first (pantallas OLED de consolas portátiles) con esquema claro
// completo de respaldo. Azul eléctrico como primario, verde de éxito como
// secundario y ámbar cálido como acento terciario. Todos los roles de
// Material 3 están definidos para que ningún componente caiga en colores por
// defecto que desentonen.
// ─────────────────────────────────────────────────────────────────────────

/** Paleta semántica completa de Material 3 para un modo (claro u oscuro). */
data class ThemeColorTokens(
    val primary: Long,
    val onPrimary: Long,
    val primaryContainer: Long,
    val onPrimaryContainer: Long,
    val secondary: Long,
    val onSecondary: Long,
    val secondaryContainer: Long,
    val onSecondaryContainer: Long,
    val tertiary: Long,
    val onTertiary: Long,
    val tertiaryContainer: Long,
    val onTertiaryContainer: Long,
    val error: Long,
    val onError: Long,
    val errorContainer: Long,
    val onErrorContainer: Long,
    val background: Long,
    val onBackground: Long,
    val surface: Long,
    val onSurface: Long,
    val surfaceVariant: Long,
    val onSurfaceVariant: Long,
    val outline: Long,
    val outlineVariant: Long,
    val scrim: Long,
    val inverseSurface: Long,
    val inverseOnSurface: Long,
    val inversePrimary: Long,
    val surfaceDim: Long,
    val surfaceBright: Long,
    val surfaceContainerLowest: Long,
    val surfaceContainerLow: Long,
    val surfaceContainer: Long,
    val surfaceContainerHigh: Long,
    val surfaceContainerHighest: Long,
) {
    /** Todos los roles con su nombre, en el orden de Material 3. */
    fun roles(): Map<String, Long> = linkedMapOf(
        "primary" to primary,
        "onPrimary" to onPrimary,
        "primaryContainer" to primaryContainer,
        "onPrimaryContainer" to onPrimaryContainer,
        "secondary" to secondary,
        "onSecondary" to onSecondary,
        "secondaryContainer" to secondaryContainer,
        "onSecondaryContainer" to onSecondaryContainer,
        "tertiary" to tertiary,
        "onTertiary" to onTertiary,
        "tertiaryContainer" to tertiaryContainer,
        "onTertiaryContainer" to onTertiaryContainer,
        "error" to error,
        "onError" to onError,
        "errorContainer" to errorContainer,
        "onErrorContainer" to onErrorContainer,
        "background" to background,
        "onBackground" to onBackground,
        "surface" to surface,
        "onSurface" to onSurface,
        "surfaceVariant" to surfaceVariant,
        "onSurfaceVariant" to onSurfaceVariant,
        "outline" to outline,
        "outlineVariant" to outlineVariant,
        "scrim" to scrim,
        "inverseSurface" to inverseSurface,
        "inverseOnSurface" to inverseOnSurface,
        "inversePrimary" to inversePrimary,
        "surfaceDim" to surfaceDim,
        "surfaceBright" to surfaceBright,
        "surfaceContainerLowest" to surfaceContainerLowest,
        "surfaceContainerLow" to surfaceContainerLow,
        "surfaceContainer" to surfaceContainer,
        "surfaceContainerHigh" to surfaceContainerHigh,
        "surfaceContainerHighest" to surfaceContainerHighest,
    )
}

/** Pesos tipográficos permitidos, en unidades CSS/Compose (400–700). */
enum class ThemeFontWeight(val weight: Int) {
    Normal(400),
    Medium(500),
    SemiBold(600),
    Bold(700),
}

/** Un estilo de la escala tipográfica, con medidas en sp. */
data class TextStyleTokens(
    val fontSizeSp: Float,
    val lineHeightSp: Float,
    val letterSpacingSp: Float,
    val fontWeight: ThemeFontWeight,
)

/** Escala tipográfica de Atril (los 12 estilos estándar de Material 3). */
data class ThemeTypographyTokens(
    val headlineLarge: TextStyleTokens,
    val headlineMedium: TextStyleTokens,
    val headlineSmall: TextStyleTokens,
    val titleLarge: TextStyleTokens,
    val titleMedium: TextStyleTokens,
    val titleSmall: TextStyleTokens,
    val bodyLarge: TextStyleTokens,
    val bodyMedium: TextStyleTokens,
    val bodySmall: TextStyleTokens,
    val labelLarge: TextStyleTokens,
    val labelMedium: TextStyleTokens,
    val labelSmall: TextStyleTokens,
)

object ThemeTokens {

    /** Esquema oscuro "Midnight Arcade". */
    val darkColors: ThemeColorTokens = ThemeColorTokens(
        primary = 0xFF9FCAFF,
        onPrimary = 0xFF003258,
        primaryContainer = 0xFF00497D,
        onPrimaryContainer = 0xFFD2E4FF,
        secondary = 0xFF7FD98C,
        onSecondary = 0xFF00390F,
        secondaryContainer = 0xFF005319,
        onSecondaryContainer = 0xFF9BF6A6,
        tertiary = 0xFFFFB877,
        onTertiary = 0xFF4D2700,
        tertiaryContainer = 0xFF6E3900,
        onTertiaryContainer = 0xFFFFDCC1,
        error = 0xFFFFB4AB,
        onError = 0xFF690005,
        errorContainer = 0xFF93000A,
        onErrorContainer = 0xFFFFDAD6,
        background = 0xFF0B0F14,
        onBackground = 0xFFDFE3E8,
        surface = 0xFF0B0F14,
        onSurface = 0xFFDFE3E8,
        surfaceVariant = 0xFF40484F,
        onSurfaceVariant = 0xFFBFC8D2,
        outline = 0xFF89929C,
        outlineVariant = 0xFF3E464F,
        scrim = 0xFF000000,
        inverseSurface = 0xFFDFE3E8,
        inverseOnSurface = 0xFF2C3137,
        inversePrimary = 0xFF0B5FA5,
        surfaceDim = 0xFF0B0F14,
        surfaceBright = 0xFF31363D,
        surfaceContainerLowest = 0xFF060A0E,
        surfaceContainerLow = 0xFF12171D,
        surfaceContainer = 0xFF161C23,
        surfaceContainerHigh = 0xFF20262E,
        surfaceContainerHighest = 0xFF2B313A,
    )

    /** Esquema claro "Midnight Arcade". */
    val lightColors: ThemeColorTokens = ThemeColorTokens(
        primary = 0xFF0B5FA5,
        onPrimary = 0xFFFFFFFF,
        primaryContainer = 0xFFD2E4FF,
        onPrimaryContainer = 0xFF001D36,
        secondary = 0xFF1E6B2E,
        onSecondary = 0xFFFFFFFF,
        secondaryContainer = 0xFF9BF6A6,
        onSecondaryContainer = 0xFF00210A,
        tertiary = 0xFF8B5000,
        onTertiary = 0xFFFFFFFF,
        tertiaryContainer = 0xFFFFDCC1,
        onTertiaryContainer = 0xFF2C1600,
        error = 0xFFBA1A1A,
        onError = 0xFFFFFFFF,
        errorContainer = 0xFFFFDAD6,
        onErrorContainer = 0xFF410002,
        background = 0xFFF7F9FC,
        onBackground = 0xFF181C20,
        surface = 0xFFF7F9FC,
        onSurface = 0xFF181C20,
        surfaceVariant = 0xFFDDE3EA,
        onSurfaceVariant = 0xFF41484D,
        outline = 0xFF71787E,
        outlineVariant = 0xFFC1C7CE,
        scrim = 0xFF000000,
        inverseSurface = 0xFF2C3137,
        inverseOnSurface = 0xFFEEF1F6,
        inversePrimary = 0xFF9FCAFF,
        surfaceDim = 0xFFD7DADF,
        surfaceBright = 0xFFF7F9FC,
        surfaceContainerLowest = 0xFFFFFFFF,
        surfaceContainerLow = 0xFFF1F4F9,
        surfaceContainer = 0xFFEBEEF3,
        surfaceContainerHigh = 0xFFE5E8ED,
        surfaceContainerHighest = 0xFFDFE3E8,
    )

    /** Selecciona la paleta según el modo activo (claro/oscuro). */
    fun colors(darkTheme: Boolean): ThemeColorTokens =
        if (darkTheme) darkColors else lightColors

    /** Escala tipográfica compartida por ambas plataformas. */
    val typography: ThemeTypographyTokens = ThemeTypographyTokens(
        headlineLarge = TextStyleTokens(
            fontSizeSp = 30f,
            lineHeightSp = 38f,
            letterSpacingSp = -0.5f,
            fontWeight = ThemeFontWeight.Bold,
        ),
        headlineMedium = TextStyleTokens(
            fontSizeSp = 24f,
            lineHeightSp = 30f,
            letterSpacingSp = -0.25f,
            fontWeight = ThemeFontWeight.SemiBold,
        ),
        headlineSmall = TextStyleTokens(
            fontSizeSp = 20f,
            lineHeightSp = 26f,
            letterSpacingSp = 0f,
            fontWeight = ThemeFontWeight.SemiBold,
        ),
        titleLarge = TextStyleTokens(
            fontSizeSp = 20f,
            lineHeightSp = 26f,
            letterSpacingSp = -0.2f,
            fontWeight = ThemeFontWeight.Bold,
        ),
        titleMedium = TextStyleTokens(
            fontSizeSp = 16f,
            lineHeightSp = 22f,
            letterSpacingSp = 0.1f,
            fontWeight = ThemeFontWeight.SemiBold,
        ),
        titleSmall = TextStyleTokens(
            fontSizeSp = 14f,
            lineHeightSp = 20f,
            letterSpacingSp = 0.1f,
            fontWeight = ThemeFontWeight.Medium,
        ),
        bodyLarge = TextStyleTokens(
            fontSizeSp = 16f,
            lineHeightSp = 24f,
            letterSpacingSp = 0.5f,
            fontWeight = ThemeFontWeight.Normal,
        ),
        bodyMedium = TextStyleTokens(
            fontSizeSp = 14f,
            lineHeightSp = 20f,
            letterSpacingSp = 0.25f,
            fontWeight = ThemeFontWeight.Normal,
        ),
        bodySmall = TextStyleTokens(
            fontSizeSp = 12f,
            lineHeightSp = 16f,
            letterSpacingSp = 0.3f,
            fontWeight = ThemeFontWeight.Normal,
        ),
        labelLarge = TextStyleTokens(
            fontSizeSp = 14f,
            lineHeightSp = 20f,
            letterSpacingSp = 0.1f,
            fontWeight = ThemeFontWeight.SemiBold,
        ),
        labelMedium = TextStyleTokens(
            fontSizeSp = 12f,
            lineHeightSp = 16f,
            letterSpacingSp = 0.5f,
            fontWeight = ThemeFontWeight.Medium,
        ),
        labelSmall = TextStyleTokens(
            fontSizeSp = 11f,
            lineHeightSp = 16f,
            letterSpacingSp = 0.5f,
            fontWeight = ThemeFontWeight.Medium,
        ),
    )

    /**
     * Radio de esquina (dp) de las formas compartidas. Las pantallas siguen
     * usando `MaterialTheme.shapes`; estos valores documentan y fijan la
     * escala común (ver `DESIGN.md`).
     */
    object Radii {
        const val extraSmall = 4
        const val small = 8
        const val medium = 12
        const val large = 16
        const val extraLarge = 28
        const val card = 20
        const val navItem = 14
        const val input = 10
        const val full = 999
    }

    /** Escala de espaciado (dp) sobre base de 4. */
    object Spacing {
        const val xxs = 2
        const val xs = 4
        const val sm = 8
        const val md = 12
        const val lg = 16
        const val xl = 24
        const val xxl = 32
    }
}
