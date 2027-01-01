package es.davidadrianrg.atril.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import es.davidadrianrg.atril.core.bios.BiosFile
import es.davidadrianrg.atril.core.bios.BiosLayout
import es.davidadrianrg.atril.core.bios.BiosProgress
import es.davidadrianrg.atril.core.bios.BiosResult
import es.davidadrianrg.atril.data.bios.BiosRepository
import es.davidadrianrg.atril.domain.model.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Estado del diálogo de descarga de BIOS. */
data class BiosUiState(
    val loading: Boolean = false,
    val files: List<BiosFile> = emptyList(),
    val loadError: String? = null,
    val layout: BiosLayout = BiosLayout.ROMM,
    val running: Boolean = false,
    val progress: BiosProgress? = null,
    val result: BiosResult? = null,
    val error: String? = null,
) {
    val totalBytes: Long get() = files.sumOf { it.sizeBytes }
}

class BiosViewModel(
    private val repository: BiosRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(BiosUiState())
    val state: StateFlow<BiosUiState> = _state.asStateFlow()

    /** Carga la lista de BIOS de una plataforma o de todas (null). */
    fun load(platformId: Int?) {
        _state.value = BiosUiState(loading = true)
        viewModelScope.launch {
            runCatching { repository.list(platformId) }
                .onSuccess { files -> _state.value = BiosUiState(files = files) }
                .onFailure { e -> _state.value = BiosUiState(loadError = e.toUserMessage()) }
        }
    }

    fun setLayout(layout: BiosLayout) {
        _state.value = _state.value.copy(layout = layout)
    }

    fun start(platformSlugs: Map<Int, String>, treeUri: Uri) {
        val current = _state.value
        if (current.running || current.files.isEmpty()) return
        _state.value = current.copy(running = true, progress = null, result = null, error = null)
        viewModelScope.launch {
            runCatching {
                repository.download(
                    files = current.files,
                    platformSlugs = platformSlugs,
                    layout = current.layout,
                    treeUri = treeUri,
                    onProgress = { p -> _state.value = _state.value.copy(progress = p) },
                )
            }
                .onSuccess { result ->
                    _state.value = _state.value.copy(running = false, result = result, progress = null)
                }
                .onFailure { e ->
                    _state.value = _state.value.copy(
                        running = false,
                        progress = null,
                        error = e.toUserMessage(),
                    )
                }
        }
    }
}
