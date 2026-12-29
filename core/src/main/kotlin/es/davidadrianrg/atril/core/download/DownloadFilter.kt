package es.davidadrianrg.atril.core.download

/** Filtro de la cola de descargas por estado (compartido por Android y escritorio). */
enum class DownloadFilter { ALL, ACTIVE, FAILED, COMPLETED }

/**
 * Aplica [filter] a [items] manteniendo el orden de entrada.
 *
 * @param active elementos en curso o en cola.
 * @param failed elementos con error.
 * @param completed elementos ya terminados con éxito.
 */
fun <T> filterDownloads(
    items: List<T>,
    filter: DownloadFilter,
    active: (T) -> Boolean,
    failed: (T) -> Boolean,
    completed: (T) -> Boolean,
): List<T> = when (filter) {
    DownloadFilter.ALL -> items
    DownloadFilter.ACTIVE -> items.filter(active)
    DownloadFilter.FAILED -> items.filter(failed)
    DownloadFilter.COMPLETED -> items.filter(completed)
}
