package es.davidadrianrg.atril.core.library

import es.davidadrianrg.atril.core.i18n.trCount

/**
 * Texto del chip de la cabecera de la Estantería: «N juegos» cuando no hay
 * tamaño que mostrar, o «N juegos · 45.3 GB» cuando se conoce el total.
 */
fun shelfHeaderBadge(count: Int, sizeText: String?): String {
    val countText = trCount(count, "shelf.count.one", "shelf.count", count)
    return if (sizeText.isNullOrBlank()) countText else "$countText · $sizeText"
}
