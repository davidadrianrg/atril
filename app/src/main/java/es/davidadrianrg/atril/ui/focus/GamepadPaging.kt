package es.davidadrianrg.atril.ui.focus

import android.view.KeyEvent

/**
 * Paginación con el mando para visores (p. ej. el de capturas del detalle).
 *
 * LB / RB (KEYCODE_BUTTON_L1 / R1) cambian de página sin salir de rango. El
 * contrato de pestañas de [GamepadKeyMap] no cambia: allí L1/R1 siguen siendo
 * PREVIOUS_TAB/NEXT_TAB; es [Modifier.gamepadNavigation] quien decide si esos
 * botones paginan (cuando recibe `onPagePrevious`/`onPageNext`) o cambian de
 * pestaña.
 */
object GamepadPaging {
    enum class Direction { PREVIOUS, NEXT }

    /** Dirección de paginación de una tecla, o null si la tecla no pagina. */
    fun directionFor(keyCode: Int): Direction? = when (keyCode) {
        KeyEvent.KEYCODE_BUTTON_L1 -> Direction.PREVIOUS
        KeyEvent.KEYCODE_BUTTON_R1 -> Direction.NEXT
        else -> null
    }

    /**
     * Página destino (siempre dentro de `0 until pageCount`) al pulsar una
     * dirección. En los extremos se queda en la página actual (clamp) y con
     * una sola captura o lista vacía devuelve una página válida sin fallar.
     */
    fun targetPage(currentPage: Int, pageCount: Int, direction: Direction): Int {
        if (pageCount <= 0) return 0
        val last = pageCount - 1
        val current = currentPage.coerceIn(0, last)
        return when (direction) {
            Direction.PREVIOUS -> (current - 1).coerceAtLeast(0)
            Direction.NEXT -> (current + 1).coerceAtMost(last)
        }
    }
}
