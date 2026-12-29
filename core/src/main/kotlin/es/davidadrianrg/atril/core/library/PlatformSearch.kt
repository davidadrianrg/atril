package es.davidadrianrg.atril.core.library

/**
 * Búsqueda de plataformas por nombre o slug, sin distinguir mayúsculas
 * ni tildes (delega la normalización en [TitleSearch]).
 */
object PlatformSearch {

    fun matches(name: String, slug: String, query: String): Boolean =
        TitleSearch.matches(name, query) || TitleSearch.matches(slug, query)

    fun <T> filter(items: List<T>, query: String, name: (T) -> String, slug: (T) -> String): List<T> {
        if (query.isBlank()) return items
        return items.filter { matches(name(it), slug(it), query) }
    }
}
