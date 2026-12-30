package es.davidadrianrg.atril.core.library

/**
 * Búsqueda de plataformas por nombre o slug, sin distinguir mayúsculas
 * ni tildes (delega la normalización en [TitleSearch]).
 *
 * [aliases] permite seguir encontrando una plataforma por su nombre original
 * de RomM cuando la UI muestra el nombre ES-DE (p. ej. buscar «Nintendo 3DS»
 * o «3ds» y ver «Nintendo 3DS»).
 */
object PlatformSearch {

    fun matches(
        name: String,
        slug: String,
        query: String,
        aliases: List<String> = emptyList(),
    ): Boolean =
        TitleSearch.matches(name, query) ||
            TitleSearch.matches(slug, query) ||
            aliases.any { TitleSearch.matches(it, query) }

    fun <T> filter(
        items: List<T>,
        query: String,
        name: (T) -> String,
        slug: (T) -> String,
        aliases: (T) -> List<String> = { emptyList() },
    ): List<T> {
        if (query.isBlank()) return items
        return items.filter { matches(name(it), slug(it), query, aliases(it)) }
    }
}
