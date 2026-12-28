package es.davidadrianrg.atril.core.download

/**
 * Estimación de una descarga masiva: cuántas ROMs se encolarían, cuánto ocupan
 * entre todas y si caben en el volumen destino.
 *
 * [fits] es null cuando no se conoce el espacio libre (StatFs falló o la ruta
 * aún no existe): en ese caso no se bloquea la confirmación.
 */
data class BatchDownloadEstimate(
    val count: Int,
    val totalBytes: Long,
    val fits: Boolean?,
)

/**
 * Suma los tamaños de las ROMs a encolar y compara con [freeBytes] si se conoce.
 * La suma es una sola pasada para que sea barata incluso con listas grandes.
 */
fun estimateBatchDownload(sizes: List<Long>, freeBytes: Long?): BatchDownloadEstimate {
    val totalBytes = sizes.sumOf { it }
    return BatchDownloadEstimate(
        count = sizes.size,
        totalBytes = totalBytes,
        fits = freeBytes?.let { totalBytes <= it },
    )
}
