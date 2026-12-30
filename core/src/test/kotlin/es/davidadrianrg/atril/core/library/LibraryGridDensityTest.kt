package es.davidadrianrg.atril.core.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryGridDensityTest {

    @Test
    fun `compact landscape gana al menos una columna frente a la densidad anterior`() {
        // AVD romm_test en horizontal: 914dp de ancho - rail 80dp - padding 2x8dp.
        val available = 914f - 80f - 16f
        val before = LibraryGridDensity.columnCount(available, 96f, 8f)
        val after = LibraryGridDensity.columnCount(
            available,
            LibraryGridDensity.minCardSizeDp(
                isCompactLandscape = true,
                isCompactPortrait = false,
                isLandscape = true,
            ).toFloat(),
            spacingDp = 6f,
        )
        assertTrue("antes=$before despues=$after", after >= before + 1)
        assertTrue("la tarjeta sigue siendo legible (>=80dp)", available / after >= 80f)
    }

    @Test
    fun `valores por tipo de ventana`() {
        assertEquals(80, LibraryGridDensity.minCardSizeDp(true, false, true))
        assertEquals(112, LibraryGridDensity.minCardSizeDp(false, true, false))
        assertEquals(104, LibraryGridDensity.minCardSizeDp(false, false, true))
        assertEquals(132, LibraryGridDensity.minCardSizeDp(false, false, false))
    }

    @Test
    fun `columnas con entradas degeneradas devuelve al menos una`() {
        assertEquals(1, LibraryGridDensity.columnCount(0f, 80f, 6f))
        assertEquals(1, LibraryGridDensity.columnCount(100f, 0f, 6f))
        assertEquals(1, LibraryGridDensity.columnCount(10f, 80f, 6f))
        assertEquals(1, LibraryGridDensity.columnCount(Float.NaN, 80f, 6f))
    }
}
