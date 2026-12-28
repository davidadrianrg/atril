package es.davidadrianrg.atril.ui.viewmodel

import android.os.StatFs
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import es.davidadrianrg.atril.core.storage.StorageSummary
import es.davidadrianrg.atril.data.local.SettingsDataStore
import es.davidadrianrg.atril.data.repository.RomRepository
import es.davidadrianrg.atril.download.DownloadManager
import es.davidadrianrg.atril.domain.model.DownloadTask
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

/** Estado de la tarjeta de almacenamiento de Descargas (Android). */
data class DownloadStorageState(
    val primary: StorageSummary,
    val secondary: StorageSummary?,
    val dualEnabled: Boolean,
) {
    val lowSpace: Boolean
        get() = primary.lowSpace || (dualEnabled && secondary?.lowSpace == true)

    companion object {
        val Empty = DownloadStorageState(
            primary = StorageSummary(downloadedCount = 0, downloadedBytes = 0L, freeBytes = null),
            secondary = null,
            dualEnabled = false,
        )
    }
}

/**
 * Espacio libre del volumen que contiene [rawPath], tirando del ancestro
 * existente más cercano. Devuelve null si la ruta es inválida o StatFs falla.
 */
internal fun readAvailableBytes(rawPath: String): Long? {
    if (rawPath.isBlank()) return null
    return runCatching {
        var current: File? = File(rawPath)
        while (current != null && !current.exists()) current = current.parentFile
        current?.let { StatFs(it.absolutePath).availableBytes }
    }.getOrNull()
}

class DownloadQueueViewModel(
    private val downloadManager: DownloadManager,
    romRepository: RomRepository,
    settingsDataStore: SettingsDataStore,
) : ViewModel() {

    val downloads: StateFlow<List<DownloadTask>> = downloadManager.observeDownloads()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    /**
     * Resumen de almacenamiento para la tarjeta de Descargas. Se recalcula al
     * cambiar las ROMs descargadas, los ajustes de rutas y la cola (terminar /
     * cancelar / limpiar descargas).
     */
    val storage: StateFlow<DownloadStorageState> = combine(
        romRepository.observeAllDownloadedRoms(),
        settingsDataStore.settings,
        downloads,
    ) { roms, settings, _ ->
        val sizes = roms.map { it.fileSizeBytes }
        val dual = settings.dualRomsPathsEnabled
        val primaryFree = readAvailableBytes(settings.romsRootPath)
        val secondaryFree = if (dual) readAvailableBytes(settings.secondaryRomsPath) else null
        DownloadStorageState(
            primary = StorageSummary.from(sizes, primaryFree),
            secondary = if (dual) StorageSummary.from(sizes, secondaryFree) else null,
            dualEnabled = dual,
        )
    }
        .flowOn(Dispatchers.IO)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DownloadStorageState.Empty,
        )

    fun cancelDownload(romId: Int) {
        downloadManager.cancelDownload(romId)
    }

    fun cancelAll() {
        downloadManager.cancelAllDownloads()
    }

    /**
     * Prunes all SUCCEEDED and FAILED work from the WorkManager queue.
     * The downloads StateFlow will automatically update after prune.
     */
    fun clearCompleted() {
        downloadManager.pruneCompletedWork()
    }

    /**
     * Re-enqueues a failed download as a new work request, keeping the
     * original destination root (so a partial file on the SD card resumes
     * there instead of restarting on internal storage).
     */
    fun retryDownload(task: DownloadTask) {
        downloadManager.retryDownload(
            romId = task.romId,
            romName = task.romName,
            fileName = task.fileName,
            platformSlug = task.platformSlug,
            romsRootPath = task.romsRootPath,
        )
    }
}
