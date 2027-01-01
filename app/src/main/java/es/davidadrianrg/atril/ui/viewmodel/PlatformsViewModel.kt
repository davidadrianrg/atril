package es.davidadrianrg.atril.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import es.davidadrianrg.atril.core.bios.BiosFile
import es.davidadrianrg.atril.core.download.PathMapper
import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.core.platform.PlatformNaming
import es.davidadrianrg.atril.data.repository.RomRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import es.davidadrianrg.atril.domain.model.ApiResult
import es.davidadrianrg.atril.domain.model.ErrorKind
import es.davidadrianrg.atril.domain.model.Platform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estadísticas de la biblioteca local descargada. */
data class LibraryStats(
    val totalRoms: Int,
    val totalBytes: Long,
    val byPlatform: List<PlatformStat>,
)

data class PlatformStat(
    val platformSlug: String,
    val romCount: Int,
    val totalBytes: Long,
)

/** Resultado de cambiar la carpeta de descarga de una plataforma. */
sealed interface DownloadFolderChangeResult {
    data object Saved : DownloadFolderChangeResult
    data class Error(val message: String) : DownloadFolderChangeResult
}

class PlatformsViewModel(
    private val romRepository: RomRepository,
    private val biosRepository: es.davidadrianrg.atril.data.bios.BiosRepository,
) : ViewModel() {

    val platforms: StateFlow<List<Platform>> = romRepository.getCachedPlatforms()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    /** Estadísticas locales de la biblioteca descargada. */
    val libraryStats: StateFlow<LibraryStats?> = romRepository.observeAllDownloadedRoms()
        .map { roms ->
            if (roms.isEmpty()) null
            else LibraryStats(
                totalRoms = roms.size,
                totalBytes = roms.sumOf { it.fileSizeBytes },
                byPlatform = roms.groupBy { it.platformSlug }
                    .map { (slug, list) -> PlatformStat(slug, list.size, list.sumOf { it.fileSizeBytes }) }
                    .sortedByDescending { it.romCount },
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    /** BIOS disponibles por plataforma (`platform_id -> ficheros`). */
    private val _biosByPlatform = MutableStateFlow<Map<Int, List<BiosFile>>>(emptyMap())
    val biosByPlatform = _biosByPlatform.asStateFlow()

    /** Recarga los BIOS del servidor para decidir qué acciones mostrar. */
    fun loadBios() {
        viewModelScope.launch {
            _biosByPlatform.value = runCatching { biosRepository.listByPlatform() }.getOrDefault(emptyMap())
        }
    }

    fun refreshPlatforms(serverUrl: String, apiKey: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            romRepository.configureApi(serverUrl, apiKey)
            when (val result = romRepository.fetchAndCachePlatforms()) {
                is ApiResult.Success -> {
                    // platforms flow auto-refreshes from Room
                    loadBios()
                }
                is ApiResult.Error -> {
                    _error.value = result.kind.toUserMessage()
                }
            }
            _isLoading.value = false
        }
    }

    fun togglePlatformVisibility(platform: Platform) {
        viewModelScope.launch {
            romRepository.updatePlatformVisibility(platform.id, !platform.visible)
        }
    }

    fun updatePlatformEmulator(platformId: Int, emulatorId: String?) {
        viewModelScope.launch {
            romRepository.updatePlatformEmulator(platformId, emulatorId)
        }
    }

    fun updatePlatformSavesPath(platformId: Int, path: String?) {
        viewModelScope.launch {
            romRepository.updatePlatformSavesPath(platformId, path?.takeIf { it.isNotBlank() })
        }
    }

    fun updatePlatformDownloadStorage(
        platformId: Int,
        storage: es.davidadrianrg.atril.domain.model.PlatformDownloadStorage,
    ) {
        viewModelScope.launch {
            romRepository.updatePlatformDownloadStorage(platformId, storage)
        }
    }

    /**
     * Cambia (o restablece) la carpeta de descarga de una plataforma.
     *
     * - [rawFolder] vacío/null → restablece la carpeta ES-DE por defecto.
     * - Valor inválido (`/`, `\`, `..`) → error de validación, no guarda nada.
     * - Si la carpeta actual existe y la nueva no, la renombra dentro de cada
     *   raíz para conservar lo descargado; si la nueva existe con contenido,
     *   avisa y no pisa ni guarda el override.
     */
    fun updatePlatformDownloadFolder(
        platform: Platform,
        rawFolder: String?,
        romsRootPaths: List<String>,
        onResult: (DownloadFolderChangeResult) -> Unit,
    ) {
        val trimmed = rawFolder?.trim().orEmpty()
        val defaultFolder = PlatformNaming.esdeFolder(platform.slug, platform.name)
        val sanitized = if (trimmed.isEmpty()) {
            null
        } else {
            PlatformNaming.sanitizeFolderOverride(trimmed)
        }
        if (trimmed.isNotEmpty() && sanitized == null) {
            onResult(DownloadFolderChangeResult.Error(tr("android.platforms.folder_invalid")))
            return
        }
        val newOverride = sanitized?.takeIf { it != defaultFolder }
        val effectiveFolder = newOverride ?: defaultFolder
        viewModelScope.launch {
            val plannedMoves = romsRootPaths.map { root ->
                val oldDir = PathMapper.getPlatformDir(
                    root,
                    platform.slug,
                    platform.downloadFolderOverride,
                    platform.name,
                )
                val newDir = java.io.File(root, effectiveFolder)
                oldDir.absolutePath to newDir.absolutePath
            }.filter { it.first != it.second }
            val moveResult = withContext(Dispatchers.IO) {
                PathMapper.movePlatformFolderInRoots(
                    romsRootPaths = romsRootPaths,
                    platformSlug = platform.slug,
                    oldOverride = platform.downloadFolderOverride,
                    newOverride = newOverride,
                    rommName = platform.name,
                )
            }
            when (moveResult) {
                PathMapper.FolderMoveResult.TargetNotEmpty -> {
                    onResult(
                        DownloadFolderChangeResult.Error(
                            tr("android.platforms.folder_conflict", effectiveFolder),
                        ),
                    )
                }
                is PathMapper.FolderMoveResult.Failed -> {
                    onResult(DownloadFolderChangeResult.Error(tr("android.platforms.folder_move_failed")))
                }
                else -> {
                    if (moveResult is PathMapper.FolderMoveResult.Moved) {
                        withContext(Dispatchers.IO) {
                            romRepository.relocatePlatformDownloadFolderPaths(platform.slug, plannedMoves)
                        }
                    }
                    val saved = romRepository.updatePlatformDownloadFolder(platform.id, newOverride)
                    if (saved) {
                        onResult(DownloadFolderChangeResult.Saved)
                    } else {
                        onResult(DownloadFolderChangeResult.Error(tr("android.platforms.folder_invalid")))
                    }
                }
            }
        }
    }

    fun setAllVisible(visible: Boolean) {
        viewModelScope.launch {
            platforms.value.forEach { platform ->
                if (platform.visible != visible) {
                    romRepository.updatePlatformVisibility(platform.id, visible)
                }
            }
        }
    }
}

/**
 * Maps [ErrorKind] to user-facing Spanish messages.
 */
private fun ErrorKind.toUserMessage(): String = when (this) {
    ErrorKind.NETWORK -> tr("android.platforms.error.network")
    ErrorKind.AUTH -> tr("android.platforms.error.auth")
    ErrorKind.NOT_FOUND -> tr("android.platforms.error.not_found")
    ErrorKind.SERVER -> tr("android.platforms.error.server")
    ErrorKind.UNKNOWN -> tr("android.platforms.error.unknown")
}
