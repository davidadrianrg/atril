package es.davidadrianrg.atril.core.library

/** Criterios de ordenación de la Estantería (Android y escritorio). */
enum class ShelfSort(val labelKey: String) {
    NAME_ASC("shelf.sort.name"),
    SIZE_DESC("shelf.sort.size"),
    RECENT_DESC("shelf.sort.recent"),
}

/**
 * Ordena la Estantería por nombre normalizado (sin tildes ni mayúsculas), por
 * tamaño de mayor a menor o por fecha de descarga más reciente primero, con el
 * nombre normalizado como desempate. En RECENT_DESC las entradas con fecha
 * desconocida (0) van al final. El orden es estable: dos elementos empatados
 * conservan su posición original.
 */
object ShelfSorter {

    fun <T> sort(
        items: List<T>,
        sort: ShelfSort,
        name: (T) -> String,
        size: (T) -> Long,
        time: (T) -> Long,
    ): List<T> = when (sort) {
        ShelfSort.NAME_ASC -> items.sortedWith(
            compareBy { TitleSearch.normalize(name(it)) },
        )
        ShelfSort.SIZE_DESC -> items.sortedWith(
            compareByDescending<T> { size(it) }
                .thenBy { TitleSearch.normalize(name(it)) },
        )
        ShelfSort.RECENT_DESC -> items.sortedWith(
            compareBy<T> { if (time(it) == 0L) 1 else 0 }
                .thenByDescending { time(it) }
                .thenBy { TitleSearch.normalize(name(it)) },
        )
    }
}
