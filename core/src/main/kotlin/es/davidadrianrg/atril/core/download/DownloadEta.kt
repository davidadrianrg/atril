package es.davidadrianrg.atril.core.download

import es.davidadrianrg.atril.core.i18n.tr

/**
 * Tiempo restante estimado (ETA) de una descarga en curso a partir de los bytes
 * que faltan y la velocidad actual. Lógica única para Android y escritorio.
 */

/**
 * ETA legible redondeando siempre hacia arriba (nunca «0 s»). Devuelve null si
 * no hay datos suficientes ([speedBps] <= 0 o [remainingBytes] <= 0).
 *
 * - menos de 60 s → `download.eta_seconds`
 * - menos de 60 min → `download.eta_minutes`
 * - 60 min o más → `download.eta_hours` (o `download.eta_hours_exact` si el
 *   resto de minutos es 0)
 */
fun formatEta(remainingBytes: Long, speedBps: Long): String? {
    if (remainingBytes <= 0L || speedBps <= 0L) return null
    val seconds = ceilDiv(remainingBytes, speedBps)
    if (seconds < 60L) return tr("download.eta_seconds", seconds)
    val totalMinutes = ceilDiv(seconds, 60L)
    if (totalMinutes < 60L) return tr("download.eta_minutes", totalMinutes)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (minutes == 0L) {
        tr("download.eta_hours_exact", hours)
    } else {
        tr("download.eta_hours", hours, minutes)
    }
}

/**
 * Envoltorio para una descarga con tamaño total conocido: ETA de los bytes que
 * faltan. Null si el total es desconocido (zip en streaming), ya se descargó
 * todo o no hay velocidad.
 */
fun formatEtaFor(downloadedBytes: Long, totalBytes: Long, speedBps: Long): String? {
    if (totalBytes <= 0L) return null
    return formatEta(totalBytes - downloadedBytes, speedBps)
}

/** División entera hacia arriba para positivos, sin desbordar con `a + b - 1`. */
private fun ceilDiv(a: Long, b: Long): Long = (a - 1L) / b + 1L
