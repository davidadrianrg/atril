package es.davidadrianrg.atril.download

import es.davidadrianrg.atril.core.i18n.tr

/** Título y texto de la notificación de resultado de una descarga. */
internal data class DownloadResultNotice(val title: String, val text: String)

/**
 * Construye el contenido de la notificación que avisa de que una descarga ha
 * terminado, replicando el aviso del escritorio:
 * - éxito: «Descarga completada» + nombre del juego;
 * - fallo: «Descarga fallida» + nombre del juego · motivo (si falta el motivo
 *   se usa el texto genérico `android.downloads.error`).
 */
internal fun downloadResultNotice(success: Boolean, romName: String, error: String?): DownloadResultNotice =
    if (success) {
        DownloadResultNotice(
            title = tr("common.download_completed"),
            text = romName,
        )
    } else {
        val reason = error?.takeIf { it.isNotBlank() } ?: tr("android.downloads.error")
        DownloadResultNotice(
            title = tr("android.notif.download_failed_title"),
            text = "$romName · $reason",
        )
    }
