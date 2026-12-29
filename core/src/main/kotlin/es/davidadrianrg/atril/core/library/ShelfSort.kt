package es.davidadrianrg.atril.core.library

/** Criterios de ordenación de la Estantería (Android y escritorio). */
enum class ShelfSort(val labelKey: String) {
    NAME_ASC("shelf.sort.name"),
    SIZE_DESC("shelf.sort.size"),
}

/**
 * Ordena la Estantería por nombre normalizado (sin tildes ni mayúsculas) o por
 * tamaño de mayor a menor, con el nombre normalizado como desempate. El orden
 * es estable: dos elementos empatados conservan su posición original.
 */
object ShelfSorter {

    fun <T> sort(
        items: List<T>,
        sort: ShelfSort,
        name: (T) -> String,
        size: (T) -> Long,
    ): List<T> = when (sort) {
        ShelfSort.NAME_ASC -> items.sortedWith(
            compareBy { TitleSearch.normalize(name(it)) },
        )
        ShelfSort.SIZE_DESC -> items.sortedWith(
            compareByDescending<T> { size(it) }
                .thenBy { TitleSearch.normalize(name(it)) },
        )
    }
}
