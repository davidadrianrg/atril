package es.davidadrianrg.atril.ui.screens

import es.davidadrianrg.atril.core.i18n.tr

/**
 * Texto del chip de la cabecera de la Estantería: «N juegos» cuando no hay
 * tamaño que mostrar, o «N juegos · 45.3 GB» cuando se conoce el total.
 */
internal fun shelfHeaderBadge(count: Int, sizeText: String?): String {
    val countText = tr("shelf.count", count.toString())
    return if (sizeText.isNullOrBlank()) countText else "$countText · $sizeText"
}
