package es.davidadrianrg.atril.ui.navigation

import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.domain.model.DownloadTask

/** Descargas activas (en curso o en cola); excluye completadas y fallidas. */
internal fun activeDownloadCount(tasks: List<DownloadTask>): Int =
    tasks.count { it.isRunning || it.isQueued }

/** Texto del badge de la pestaña Descargas; null si no hay descargas activas. */
internal fun downloadBadgeText(count: Int): String? = when {
    count <= 0 -> null
    count > 99 -> "99+"
    else -> "$count"
}

/** Descripción accesible del icono de Descargas, con el nº de activas si las hay. */
internal fun downloadsTabDescription(active: Int): String =
    if (active > 0) {
        tr("nav.downloads") + " · " + tr("downloads.in_progress", active)
    } else {
        tr("nav.downloads")
    }
