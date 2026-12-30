package es.davidadrianrg.atril.core.library

/**
 * Cuenta cuántos elementos de la Estantería hay por plataforma (solo las
 * plataformas presentes). El total de juegos es `items.size`.
 */
fun <T> platformCounts(items: List<T>, slug: (T) -> String): Map<String, Int> {
    val counts = LinkedHashMap<String, Int>()
    for (item in items) {
        val key = slug(item)
        counts[key] = (counts[key] ?: 0) + 1
    }
    return counts
}
