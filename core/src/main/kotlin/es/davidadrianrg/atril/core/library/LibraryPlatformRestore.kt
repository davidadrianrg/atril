package es.davidadrianrg.atril.core.library

/**
 * Decide qué plataforma restaurar al abrir la Biblioteca a partir de la última
 * guardada y de las plataformas visibles actuales.
 *
 * Si la plataforma guardada ya no existe o está oculta, se ignora (null) y la
 * pantalla mantiene el comportamiento de siempre (sin selección).
 */
object LibraryPlatformRestore {

    fun resolve(savedId: Int?, visibleIds: Collection<Int>): Int? {
        if (savedId == null) return null
        if (visibleIds.isEmpty()) return null
        return if (savedId in visibleIds) savedId else null
    }
}
