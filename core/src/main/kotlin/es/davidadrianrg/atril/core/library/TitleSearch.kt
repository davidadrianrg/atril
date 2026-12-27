package es.davidadrianrg.atril.core.library

import java.text.Normalizer
import java.util.Locale

/**
 * Búsqueda local por título: sin distinguir mayúsculas ni tildes
 * («Pokémon» coincide con «pokemon» y «ñ» con «n»).
 */
object TitleSearch {

    private val combiningMarks = Regex("\\p{M}+")

    /** Minúsculas, sin diacríticos y sin espacios en los extremos. */
    fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
        return combiningMarks.replace(decomposed, "").lowercase(Locale.ROOT).trim()
    }

    /** `true` si la consulta está en blanco o el título normalizado la contiene. */
    fun matches(title: String, query: String): Boolean {
        if (query.isBlank()) return true
        return normalize(title).contains(normalize(query))
    }

    /** Con la consulta en blanco devuelve la misma lista; si no, los títulos que coinciden. */
    fun <T> filter(items: List<T>, query: String, title: (T) -> String): List<T> {
        if (query.isBlank()) return items
        return items.filter { matches(title(it), query) }
    }
}
