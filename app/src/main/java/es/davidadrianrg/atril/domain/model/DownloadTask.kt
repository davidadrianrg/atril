package es.davidadrianrg.atril.domain.model

import es.davidadrianrg.atril.core.download.formatEtaFor
import es.davidadrianrg.atril.core.ui.Format

/**
 * Represents a download task in the WorkManager queue.
 */
data class DownloadTask(
    val romId: Int,
    val romName: String,
    val fileName: String,
    val platformSlug: String,
    /** Ruta raíz destino de esta descarga (null = la principal configurada). */
    val romsRootPath: String? = null,
    val workId: String,
    val progress: Int = 0,
    val isIndeterminate: Boolean = false,
    val progressText: String? = null,
    val isRunning: Boolean = false,
    val isCompleted: Boolean = false,
    val isFailed: Boolean = false,
    val errorMessage: String? = null,
    /** Bytes ya descargados (incluye tramos reanudados). */
    val downloadedBytes: Long = 0L,
    /** Tamaño total del fichero, si el servidor lo informó. */
    val totalBytes: Long = 0L,
    /** Velocidad de transferencia en bytes/segundo. */
    val speedBps: Long = 0L,
) {
    /**
     * Tarea aún no ejecutada y no fallida (WorkManager ENQUEUED o BLOCKED:
     * esperando WiFi, hueco de concurrencia, etc.).
     */
    val isQueued: Boolean
        get() = !isRunning && !isCompleted && !isFailed

    /** Texto listo para UI: "1.2 GB / 4.7 GB · 3.1 MB/s · ~4 min restantes". Vacío si sin datos. */
    val byteDetail: String
        get() = buildString {
            if (totalBytes > 0L) {
                append(formatBytesForUi(downloadedBytes))
                append(" / ")
                append(formatBytesForUi(totalBytes))
                if (speedBps > 0L) {
                    append(" · ")
                    append(formatBytesForUi(speedBps))
                    append("/s")
                    if (isRunning) {
                        formatEtaFor(downloadedBytes, totalBytes, speedBps)?.let {
                            append(" · ")
                            append(it)
                        }
                    }
                }
            }
        }
}

/** Formatea bytes de forma legible (KB/MB/GB) con el formato canónico de :core. */
fun formatBytesForUi(bytes: Long): String = Format.formatBytes(bytes)
