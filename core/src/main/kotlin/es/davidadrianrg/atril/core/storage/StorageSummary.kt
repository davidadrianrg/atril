package es.davidadrianrg.atril.core.storage

/**
 * Resumen del almacenamiento de la biblioteca descargada: cuántos juegos hay,
 * cuánto ocupan y cuánto espacio libre queda en el volumen destino.
 *
 * Compartido por Android y escritorio para que la tarjeta de Descargas muestre
 * la misma información y el mismo umbral de aviso.
 */
data class StorageSummary(
    val downloadedCount: Int,
    val downloadedBytes: Long,
    val freeBytes: Long?,
) {
    /** Aviso de poco espacio: sólo cuando el espacio libre es conocido y < 2 GiB. */
    val lowSpace: Boolean get() = freeBytes != null && freeBytes < LOW_SPACE_BYTES

    companion object {
        /** Umbral de aviso de poco espacio: 2 GiB. */
        const val LOW_SPACE_BYTES: Long = 2L * 1024 * 1024 * 1024

        fun from(sizes: List<Long>, freeBytes: Long?): StorageSummary =
            StorageSummary(
                downloadedCount = sizes.size,
                downloadedBytes = sizes.sum(),
                freeBytes = freeBytes,
            )
    }
}
