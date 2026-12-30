package es.davidadrianrg.atril.core.library

import kotlin.math.floor

/**
 * Densidad de la rejilla de la Biblioteca, compartida por Android y escritorio.
 *
 * La cabecera (selector de plataforma + buscador + filtros) ya es compacta;
 * aquí solo se decide el tamaño mínimo de tarjeta para exprimir el ancho
 * disponible: en ventanas compactas en horizontal (portátiles 16:9/4:3) una
 * tarjeta algo más pequeña permite una columna más sin volver ilegibles las
 * carátulas, y el alto reducido de la cabecera deja ver una fila más.
 */
object LibraryGridDensity {

    /** Tamaño mínimo de tarjeta (dp) según el tipo de ventana. */
    fun minCardSizeDp(
        isCompactLandscape: Boolean,
        isCompactPortrait: Boolean,
        isLandscape: Boolean,
    ): Int = when {
        isCompactLandscape -> 80
        isCompactPortrait -> 112
        isLandscape -> 104
        else -> 132
    }

    /**
     * Columnas que produce `GridCells.Adaptive(minSize)` para un ancho y un
     * espaciado dados (réplica de su cálculo: floor((ancho + gap) / (min + gap)),
     * mínimo 1). Se usa en tests para verificar la ganancia de columnas.
     */
    fun columnCount(availableWidthDp: Float, minCardSizeDp: Float, spacingDp: Float): Int {
        if (availableWidthDp <= 0f || minCardSizeDp <= 0f) return 1
        val gap = spacingDp.coerceAtLeast(0f)
        return maxOf(1, floor((availableWidthDp + gap) / (minCardSizeDp + gap)).toInt())
    }
}
