@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.davidadrianrg.atril.ui.screens

import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.distinctUntilChanged
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import coil.compose.AsyncImage
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.davidadrianrg.atril.RomMSyncApplication
import com.davidadrianrg.atril.core.i18n.tr
import androidx.compose.ui.geometry.isSpecified
import com.davidadrianrg.atril.core.library.CoverRatio
import com.davidadrianrg.atril.core.library.CoverStyle
import com.davidadrianrg.atril.core.library.LetterIndex
import com.davidadrianrg.atril.core.library.LibrarySource
import com.davidadrianrg.atril.core.library.LibraryViewPreferences
import com.davidadrianrg.atril.core.library.LibraryViewMode
import com.davidadrianrg.atril.core.library.PlatformAbbreviation
import com.davidadrianrg.atril.core.playstats.GamePlayStats
import com.davidadrianrg.atril.core.playstats.PlayStatsLogic
import com.davidadrianrg.atril.domain.model.DownloadStatus
import com.davidadrianrg.atril.domain.model.formatBytesForUi
import com.davidadrianrg.atril.domain.model.Platform
import com.davidadrianrg.atril.domain.model.Rom
import com.davidadrianrg.atril.domain.model.RomWithStatus
import com.davidadrianrg.atril.ui.components.FilledTonalIconButton
import com.davidadrianrg.atril.ui.theme.glassPanel
import com.davidadrianrg.atril.ui.viewmodel.LibraryEvent
import com.davidadrianrg.atril.ui.viewmodel.LibraryViewModel
import com.davidadrianrg.atril.ui.viewmodel.RomSort

private enum class RomFilter(val labelKey: String) {
    ALL("library.filter.all"),
    MISSING("library.filter.missing"),
    DOWNLOADED("library.filter.downloaded"),
    FAVORITES("library.filter.favorites"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(onOpenDownloads: () -> Unit = {}) {
    val context = LocalContext.current
    val container = (context.applicationContext as RomMSyncApplication).container
    val windowInfo = com.davidadrianrg.atril.ui.components.rememberWindowInfo()

    val viewModel: LibraryViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                LibraryViewModel(
                    romRepository = container.romRepository,
                    downloadManager = container.downloadManager,
                    playStats = container.playStats,
                    settingsRepository = container.settingsRepository,
                    romLaunchService = container.romLaunchService,
                    romFileImportService = container.romFileImportService,
                )
            }
        }
    )

    val settings by container.settingsRepository.settings.collectAsState(
        initial = com.davidadrianrg.atril.data.local.ServerConfig("", "", "", 2)
    )
    val platforms by container.romRepository.getVisiblePlatforms().collectAsState(initial = emptyList())
    // La sección de sync del detalle de juego solo aparece si la función está
    // activada en Configuración.
    val saveSyncEnabled by container.settingsRepository.saveSyncEnabled.collectAsState(initial = true)
    val romsWithStatus by viewModel.romsWithStatus.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val loadError by viewModel.error.collectAsState()
    val selectedPlatformId by viewModel.selectedPlatformId.collectAsState()

    // Preferencias persistentes de la biblioteca (vista, orden, origen y tamaño).
    // Es la única fuente de verdad: el panel escribe aquí y la lista reacciona.
    val viewPrefs by container.settingsRepository.libraryViewPreferences
        .collectAsState(initial = LibraryViewPreferences.DEFAULT)
    var showViewOptions by remember { mutableStateOf(false) }
    // R1 abre el panel solo si el buscador no tiene el foco (no debe robar teclas).
    var searchFocused by remember { mutableStateOf(false) }
    LaunchedEffect(viewPrefs.sort) { viewModel.setSort(viewPrefs.sort) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(RomFilter.ALL) }
    var platformMenuExpanded by remember { mutableStateOf(false) }

    // ── Server-side search with debounce ──────────────────────────────
    LaunchedEffect(selectedPlatformId) {
        snapshotFlow { searchQuery }
            .debounce(400)
            .distinctUntilChanged()
            .collect { query ->
                if (selectedPlatformId != null) {
                    viewModel.searchRoms(query, settings.serverUrl, settings.apiKey)
                }
            }
    }

    // Bottom sheet state for long-press game details
    var selectedRom by remember { mutableStateOf<Rom?>(null) }
    val insertion = remember { InsertionState() }
    var insertJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    InsertionDialogLayer(insertion) { insertJob?.cancel() }

    // D3: B/Esc cierra primero el panel de opciones; después, el detalle (que
    // gestiona su propia hoja); después, la navegación normal de la app.
    BackHandler(enabled = showViewOptions) { showViewOptions = false }

    // R1 (PadEvents.page +1) abre las opciones de vista solo en la Biblioteca.
    // L1 (-1) no tiene significado aquí y el resto de guardas evita robar la
    // pulsación al buscador, al detalle o a la propia hoja.
    LaunchedEffect(Unit) {
        com.davidadrianrg.atril.ui.input.PadEvents.page.collect { dir ->
            if (dir > 0 && !searchFocused && selectedRom == null && !showViewOptions) {
                showViewOptions = true
            }
        }
    }

    val manualIds by viewModel.manualDownloadedIds.collectAsState()
    // ROM pendiente de confirmación de borrado
    var romToDelete by remember { mutableStateOf<Rom?>(null) }
    val sheetState = rememberModalBottomSheetState()
    // En pantallas compactas el sheet a media altura no deja ver los menús:
    // lo llevamos a pantalla completa con skipPartiallyExpanded.
    val isCompactSheet = com.davidadrianrg.atril.ui.components.rememberWindowInfo().isCompact

    // Snackbar for download feedback
    val snackbarHostState = remember { SnackbarHostState() }

    // Collect one-shot events
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is LibraryEvent.DownloadStarted -> {
                    snackbarHostState.showSnackbar(
                        message = tr("app.snackbar.downloading", event.romName),
                        duration = SnackbarDuration.Short,
                    )
                }
                is LibraryEvent.BatchDownloadStarted -> {
                    snackbarHostState.showSnackbar(
                        message = tr("app.snackbar.downloads_queued", event.count),
                        duration = SnackbarDuration.Short,
                    )
                }
                is LibraryEvent.DownloadDeleted -> {
                    snackbarHostState.showSnackbar(
                        message = tr("app.snackbar.deleted", event.romName),
                        duration = SnackbarDuration.Short,
                    )
                }
                is LibraryEvent.RomMoved -> {
                    snackbarHostState.showSnackbar(
                        message = tr("android.library.rom_moved", event.romName, event.targetPath),
                        duration = SnackbarDuration.Short,
                    )
                }
                is LibraryEvent.Error -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = SnackbarDuration.Long,
                    )
                }
            }
        }
    }

    // Filter ROMs by download status only (search is server-side)
    val platformDownloaded by viewModel.platformDownloadedCards.collectAsState()
    val playStats by container.playStats.stats.collectAsState()
    val filteredRoms by remember(romsWithStatus, selectedFilter, platformDownloaded, playStats) {
        derivedStateOf {
            when (selectedFilter) {
                RomFilter.ALL -> romsWithStatus
                RomFilter.MISSING -> romsWithStatus.filter { it.status == DownloadStatus.NOT_DOWNLOADED }
                // Descargados de TODA la plataforma, no solo las páginas cargadas.
                RomFilter.DOWNLOADED -> platformDownloaded.ifEmpty {
                    romsWithStatus.filter { it.status == DownloadStatus.DOWNLOADED }
                }
                // Favoritos del grupo completo (multidisco incluido).
                RomFilter.FAVORITES -> romsWithStatus.filter { romStatus ->
                    PlayStatsLogic.aggregate(romStatus.groupRomIds + romStatus.rom.id, playStats).favorite
                }
            }
        }
    }

    // Missing across the WHOLE platform (all server pages), not only the pages
    // scrolled so far. Fallback to the local list while the full fetch runs.
    val platformMissing by viewModel.platformMissingRoms.collectAsState()
    val localMissing = remember(filteredRoms) {
        filteredRoms.filter { it.status == DownloadStatus.NOT_DOWNLOADED }.map { it.rom }
    }
    val missingRoms: List<Rom> = platformMissing.ifEmpty { localMissing }

    LaunchedEffect(selectedPlatformId, settings.serverUrl, settings.apiKey) {
        if (selectedPlatformId != null) viewModel.loadAllPlatformRoms()
    }

    // State for the batch download confirmation dialog.
    var showBatchDialog by remember { mutableStateOf(false) }

    // State for the "upload game" dialog.
    var showUploadGame by remember { mutableStateOf(false) }

    /**
     * Destino inicial de los chips del diálogo batch: el default de la
     * plataforma seleccionada (si tiene) o "Interna" como antes.
     */
    val batchDefaultRoot: String? = remember(selectedPlatformId, settings.dualRomsPathsEnabled) {
        if (!settings.dualRomsPathsEnabled) return@remember null
        val platform = platforms.find { it.id == selectedPlatformId }
        when (platform?.downloadStorage) {
            com.davidadrianrg.atril.domain.model.PlatformDownloadStorage.INTERNAL -> null
            com.davidadrianrg.atril.domain.model.PlatformDownloadStorage.SD -> settings.secondaryRomsPath
            else -> null
        }
    }

    // ── Modo dos rutas: destino pendiente de elección ────────────────
    // ROM individual esperando que el usuario elija interna/SD.
    var romPendingDestination by remember { mutableStateOf<Rom?>(null) }
    // Destino elegido en el diálogo batch (null = interna; ruta = SD).
    var batchSelectedRoot by remember { mutableStateOf<String?>(null) }

    // Al abrir el diálogo batch, arranca con el destino por defecto de la
    // plataforma (o Interna si la plataforma está en "Preguntar").
    LaunchedEffect(showBatchDialog) {
        if (showBatchDialog) {
            batchSelectedRoot = batchDefaultRoot
        }
    }

    /** Encola la descarga de un juego (con destino explícito o el principal). */
    val enqueueSingleDownload: (Rom, String?) -> Unit = { rom, rootPath ->
        if (settings.isConfigured) {
            // Grupo completo del juego: multi-disc llega de la API como varias
            // ROMs (mismo igdbId) y deben descargarse todas juntas.
            val group = romsWithStatus.firstOrNull { it.rom.id == rom.id }?.groupRomIds ?: listOf(rom.id)
            val groupRoms = romsWithStatus.map { it.rom }.filter { it.id in group }
            val romsToEnqueue = groupRoms.ifEmpty { listOf(rom) }
            romsToEnqueue.forEach { r ->
                container.downloadManager.enqueueDownload(
                    rom = r,
                    serverUrl = settings.serverUrl,
                    romsRootPath = rootPath,
                    wifiOnly = settings.wifiOnlyDownloads,
                )
            }
            viewModel.onDownloadEnqueued(rom.name)
        }
    }

    /**
     * Inicia la descarga de un juego resolviendo el destino: si el modo dos
     * rutas está activo y la plataforma tiene un destino por defecto
     * (Interna/SD), descarga directo ahí; si no (Preguntar), abre el diálogo.
     */
    val startDownload: (Rom) -> Unit = { rom ->
        if (settings.isConfigured) {
            if (settings.dualRomsPathsEnabled) {
                val platform = platforms.find { it.id == rom.platformId }
                when (platform?.downloadStorage) {
                    com.davidadrianrg.atril.domain.model.PlatformDownloadStorage.INTERNAL ->
                        enqueueSingleDownload(rom, settings.romsRootPath)
                    com.davidadrianrg.atril.domain.model.PlatformDownloadStorage.SD ->
                        enqueueSingleDownload(rom, settings.secondaryRomsPath)
                    else -> romPendingDestination = rom
                }
            } else {
                enqueueSingleDownload(rom, null)
            }
        }
    }

    // Densidad de la rejilla adaptada al tamaño de ventana: en portátiles
    // compactos (4" 16:9/4:3) buscamos ~3 columnas en horizontal y 2 en
    // vertical; en móviles normales subimos el tamaño mínimo de tarjeta.
    val minCardSize = when {
        windowInfo.isCompactLandscape -> 96.dp
        windowInfo.isCompactPortrait -> 120.dp
        windowInfo.isLandscape -> 110.dp
        else -> 140.dp
    }
    // D6: el tamaño elegido multiplica la base (Mediano = la de siempre).
    val gridCardSize = minCardSize * viewPrefs.cardSize.scale

    val isLandscape = windowInfo.isLandscape

    // ── Infinite scroll state ──────────────────────────────────────────
    val gridState = rememberLazyGridState()
    val isLoadingMore by viewModel.isLoadingMore.collectAsState()
    val hasMore by viewModel.hasMore.collectAsState()

    // ── Cover flow: comparte la lista filtrada con la rejilla ──────────
    // El pager vive aquí (y no dentro del composable) para que el botón de
    // volver arriba y el salto del índice alfabético puedan moverlo.
    val coverFlowState = rememberPagerState(pageCount = { filteredRoms.size })
    val coverFlowFocus = remember { FocusRequester() }

    // ── Índice alfabético (A-Z + #) ────────────────────────────────────
    // Se construye sobre la MISMA lista filtrada que se pinta (búsqueda,
    // filtros de estado y región incluidos), nunca sobre la lista completa.
    val letterIndex = remember(filteredRoms) {
        LetterIndex.of(filteredRoms) { it.rom.name }
    }
    val letterBarVisible = LetterIndex.isVisible(filteredRoms.size)
    val letterBarFocus = remember { FocusRequester() }
    // Foco de la lista para devolverlo desde la barra (Arriba) sin depender de
    // la búsqueda de foco de Compose, que no alcanza una superposición.
    val gridFocus = remember { FocusRequester() }
    var listFocused by remember { mutableStateOf(false) }
    // El contenedor de la rejilla también es enfocable (para devolverle el foco
    // desde la barra). Mientras lo esté, Abajo debe mover el foco a una tarjeta
    // en vez de volver a entrar en la barra: si no, se crearía un bucle.
    var gridContainerFocused by remember { mutableStateOf(false) }
    val currentLetter by remember(filteredRoms, viewPrefs.viewMode) {
        derivedStateOf {
            val name = when (viewPrefs.viewMode) {
                LibraryViewMode.GRID -> filteredRoms.getOrNull(gridState.firstVisibleItemIndex)?.rom?.name
                LibraryViewMode.COVER_FLOW -> filteredRoms.getOrNull(coverFlowState.currentPage)?.rom?.name
            }
            name?.let { LetterIndex.initialOf(it) }
        }
    }

    // Detect when user scrolls near the bottom -> trigger loadMore
    val reachedBottom by remember {
        derivedStateOf {
            val lastVisibleIndex = gridState.layoutInfo.visibleItemsInfo.maxOfOrNull { it.index } ?: -1
            val totalItems = filteredRoms.size
            totalItems > 0 && lastVisibleIndex >= totalItems - 8
        }
    }
    LaunchedEffect(reachedBottom, selectedPlatformId) {
        if (reachedBottom && hasMore && !isLoadingMore && selectedPlatformId != null) {
            viewModel.loadMore(settings.serverUrl, settings.apiKey)
        }
    }

    // Toolbar unificada: una sola fila en horizontal (portátiles) y hasta dos
    // en vertical, con alturas reducidas en ventanas compactas.
    val compact = windowInfo.isCompact
    val fieldShape = RoundedCornerShape(12.dp)

    val scope = rememberCoroutineScope()

    // "Localizar archivo": el picker vive aquí y el detalle solo dispara la acción.
    var locateTarget by remember { mutableStateOf<Pair<Rom, List<Int>>?>(null) }
    var appPickTarget by remember { mutableStateOf<Pair<Rom, List<Int>>?>(null) }

    appPickTarget?.let { (rom, groupIds) ->
        com.davidadrianrg.atril.ui.components.InstalledAppPickerDialog(
            title = tr("library.mark_with_app"),
            onPick = { app ->
                appPickTarget = null
                viewModel.markDownloadedWithApp(rom, groupIds, app.packageName)
            },
            onDismiss = { appPickTarget = null },
        )
    }
    val locateFilePicker = com.davidadrianrg.atril.ui.components.rememberLocateFilePicker(
        onPicked = { uri, overwrite ->
            val target = locateTarget
            if (target == null) {
                com.davidadrianrg.atril.data.repository.LocateOutcome.InvalidFile
            } else {
                viewModel.locateFile(target.first, target.second, uri, overwrite).also { outcome ->
                    if (outcome == com.davidadrianrg.atril.data.repository.LocateOutcome.Linked) {
                        locateTarget = null
                    }
                }
            }
        },
        onMessage = { message -> scope.launch { snackbarHostState.showSnackbar(message) } },
    )

    val showScrollToTop by remember(viewPrefs.viewMode) {
        derivedStateOf {
            if (viewPrefs.viewMode == LibraryViewMode.COVER_FLOW) {
                coverFlowState.currentPage > 6
            } else {
                gridState.firstVisibleItemIndex > 6
            }
        }
    }

    // Estado del header colapsable. La conexión nestedScroll se instala en la
    // Column que contiene TANTO el header como la rejilla: los deltas de
    // scroll de un contenedor lazy suben hacia sus ancestros, y la rejilla es
    // hermana del header, no su hija.
    val headerState = com.davidadrianrg.atril.ui.components.rememberCollapsingHeaderState()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            androidx.compose.animation.AnimatedVisibility(
                visible = showScrollToTop,
                enter = androidx.compose.animation.fadeIn() +
                    androidx.compose.animation.scaleIn(initialScale = 0.6f),
                exit = androidx.compose.animation.fadeOut() +
                    androidx.compose.animation.scaleOut(targetScale = 0.6f),
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        if (viewPrefs.viewMode == LibraryViewMode.COVER_FLOW) {
                            scope.launch { coverFlowState.animateScrollToPage(0) }
                        } else {
                            scope.launch { gridState.animateScrollToItem(0) }
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = CircleShape,
                ) {
                    Icon(Icons.Filled.ExpandLess, contentDescription = tr("library.back_to_top"))
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp)
                .nestedScroll(headerState.connection)
                // Entrega de foco explícita a la barra alfabética: Abajo entra
                // cuando la rejilla ya no puede desplazarse (o siempre en el
                // carrusel, donde Abajo no tiene otro uso); en el resto de casos
                // no se consume y la navegación normal sigue intacta.
                .onPreviewKeyEvent { ev ->
                    if (ev.type != KeyEventType.KeyDown ||
                        ev.key != Key.DirectionDown ||
                        !letterBarVisible ||
                        !listFocused
                    ) {
                        return@onPreviewKeyEvent false
                    }
                    val canEnter = if (viewPrefs.viewMode == LibraryViewMode.COVER_FLOW) {
                        true
                    } else {
                        !gridContainerFocused && !gridState.canScrollForward
                    }
                    if (canEnter) {
                        runCatching { letterBarFocus.requestFocus() }
                        true
                    } else {
                        false
                    }
                },
        ) {
            // Header colapsable: en pantallas pequeñas recupera ~140dp para
            // la rejilla al hacer scroll hacia abajo. El contenido queda
            // anclado arriba, así que el selector de plataforma es lo último
            // en ocultarse (y siempre accesible tras expandir).
            com.davidadrianrg.atril.ui.components.CollapsingHeader(state = headerState) {
                Column {
            // ── Fila 1: selector de plataforma + acciones ────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (compact) 4.dp else 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Sin rail ni barra inferior: hamburguesa para abrir el menú de la app.
                IconButton(onClick = com.davidadrianrg.atril.ui.components.LocalOpenAppMenu.current) {
                    Icon(Icons.Filled.Menu, contentDescription = tr("launcher.menu.open"))
                }
                Box(
                    modifier = if (isLandscape) Modifier else Modifier.weight(1f),
                ) {
                    val currentName = platforms.find { it.id == selectedPlatformId }?.name
                        ?: tr("android.library.select_platform")
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .then(if (isLandscape) Modifier.widthIn(max = 320.dp) else Modifier.fillMaxWidth())
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                                RoundedCornerShape(50),
                            )
                            .clickable { platformMenuExpanded = true }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            currentName,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Icon(
                            Icons.Filled.ArrowDropDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(
                        expanded = platformMenuExpanded,
                        onDismissRequest = { platformMenuExpanded = false },
                    ) {
                        platforms.forEach { platform ->
                            DropdownMenuItem(
                                text = { Text("${platform.name} (${platform.romCount})") },
                                onClick = {
                                    searchQuery = ""
                                    viewModel.selectPlatform(platform.id, settings.serverUrl, settings.apiKey)
                                    platformMenuExpanded = false
                                },
                            )
                        }
                    }
                }
                if (isLandscape) {
                    LibrarySearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        compact = compact,
                        onSearchFocusChange = { searchFocused = it },
                        modifier = Modifier.weight(1f),
                    )
                }
                // Descargar faltantes (batch)
                if (selectedPlatformId != null && missingRoms.isNotEmpty()) {
                    FilledTonalIconButton(
                        onClick = { showBatchDialog = true },
                        size = if (compact) 46.dp else 52.dp,
                        badge = "${missingRoms.size}",
                    ) {
                        Icon(
                            Icons.Outlined.Download,
                            contentDescription = tr("library.download_missing", missingRoms.size),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            // ── Fila 2: búsqueda (solo en vertical; en horizontal va al lado) ──
            if (!isLandscape) {
                LibrarySearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    compact = compact,
                    onSearchFocusChange = { searchFocused = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                )
            }

            // ── Fila 3: filtros + orden + región + aleatorio ────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RomFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                tr(filter.labelKey),
                                style = if (compact) MaterialTheme.typography.labelSmall
                                        else MaterialTheme.typography.labelMedium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                    )
                }
                Spacer(Modifier.weight(1f))

                val sort = viewPrefs.sort
                val regionFilter by viewModel.regionFilter.collectAsState()
                val availableRegions by viewModel.availableRegions.collectAsState()

                // Juego aleatorio de la vista actual
                if (romsWithStatus.isNotEmpty()) {
                    IconButton(onClick = { selectedRom = romsWithStatus.random().rom }) {
                        Icon(Icons.Outlined.Casino, contentDescription = tr("library.random_game"))
                    }
                }

                // Cola de descargas (ya no es una pestaña propia)
                com.davidadrianrg.atril.ui.components.DownloadQueueButton(onClick = onOpenDownloads)

                // Subir juego al servidor
                IconButton(onClick = { showUploadGame = true }) {
                    Icon(Icons.Outlined.Upload, contentDescription = tr("library.upload.title"))
                }

                // Opciones de vista: orden, origen, vista y tamaño (persistidas).
                IconButton(onClick = { showViewOptions = true }) {
                    Icon(
                        Icons.Filled.Tune,
                        contentDescription = tr("library.view_options.title"),
                        tint = if (viewPrefs != LibraryViewPreferences.DEFAULT) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }

                // Filtro por región
                if (availableRegions.isNotEmpty()) {
                    var regionMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { regionMenu = true }) {
                            Icon(
                                Icons.Filled.Public,
                                contentDescription = tr("library.filter_region"),
                                tint = if (regionFilter != null) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DropdownMenu(expanded = regionMenu, onDismissRequest = { regionMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(tr("library.all_regions")) },
                                onClick = { viewModel.setRegionFilter(null); regionMenu = false },
                            )
                            availableRegions.forEach { r ->
                                DropdownMenuItem(
                                    text = { Text(if (r == regionFilter) "● $r" else r) },
                                    onClick = { viewModel.setRegionFilter(r); regionMenu = false },
                                )
                            }
                        }
                    }
                }

                // Orden
                var sortMenu by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { sortMenu = true }) {
                        Icon(
                            Icons.Filled.Sort,
                            contentDescription = tr("android.library.sort"),
                            tint = if (sort != RomSort.NAME_ASC) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        RomSort.entries.forEach { s ->
                            DropdownMenuItem(
                                text = { Text(if (s == sort) "● " + tr(s.labelKey) else tr(s.labelKey)) },
                                onClick = {
                                    // El panel y este menú comparten la misma preferencia persistida.
                                    viewModel.setSort(s)
                                    scope.launch { container.settingsRepository.setLibrarySort(s) }
                                    sortMenu = false
                                },
                            )
                        }
                    }
                }
            }
                }
            }

            // ── Grid of games ───────────────────────────────────────────
            // D1: la Biblioteca solo lista juegos de RomM. Origen=Local no
            // filtra una lista vacía: explica dónde viven los juegos locales.
            if (viewPrefs.source == LibrarySource.LOCAL) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    com.davidadrianrg.atril.ui.components.EmptyState(
                        icon = Icons.Outlined.SportsEsports,
                        title = tr("library.source.local_empty.title"),
                        description = tr("library.source.local_empty.desc"),
                    )
                }
                return@Column
            }

            if (isLoading && romsWithStatus.isEmpty()) {
                // Estado de carga diseñado: esqueleto de tarjetas en vez de un spinner solitario.
                com.davidadrianrg.atril.ui.components.SkeletonGrid(
                    minCardSize = gridCardSize,
                    cardAspectRatio = UNIFORM_CARD_RATIO,
                )
                return@Column
            }

            if (selectedPlatformId == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    com.davidadrianrg.atril.ui.components.EmptyState(
                        icon = Icons.Outlined.GridView,
                        title = tr("android.library.select_platform_hint"),
                        description = tr("android.library.select_platform_desc"),
                    )
                }
                return@Column
            }

            // ── Empty state ─────────────────────────────────────────────
            if (filteredRoms.isEmpty() && !isLoading && !isLoadingMore) {
                val (icon, title, message) = when {
                    // Error de carga (RomM caído, red…): estado propio con "Reintentar".
                    loadError != null -> Triple(
                        Icons.Outlined.CloudOff,
                        tr("library.error.title"),
                        loadError!!,
                    )
                    searchQuery.isNotBlank() -> Triple(
                        Icons.Filled.Search,
                        tr("library.empty.no_results.title"),
                        tr("android.library.empty.no_results.description", searchQuery),
                    )
                    selectedFilter == RomFilter.MISSING -> Triple(
                        Icons.Outlined.DownloadDone,
                        tr("library.empty.all_downloaded.title"),
                        tr("android.library.empty.all_downloaded.description"),
                    )
                    selectedFilter == RomFilter.DOWNLOADED -> Triple(
                        Icons.Outlined.Download,
                        tr("library.empty.no_downloads.title"),
                        tr("android.library.empty.no_downloads.description"),
                    )
                    else -> Triple(
                        Icons.Outlined.SportsEsports,
                        tr("library.empty.no_games.title"),
                        tr("android.library.empty.no_games.description"),
                    )
                }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    com.davidadrianrg.atril.ui.components.EmptyState(
                        icon = icon,
                        title = title,
                        description = message,
                        actionLabel = if (loadError != null) tr("downloads.retry") else null,
                        onAction = if (loadError != null) {
                            { viewModel.refresh(settings.serverUrl, settings.apiKey) }
                        } else null,
                    )
                }
                return@Column
            }

            PullToRefreshBox(
                isRefreshing = isLoading && romsWithStatus.isNotEmpty(),
                onRefresh = {
                    if (selectedPlatformId != null) {
                        viewModel.refresh(settings.serverUrl, settings.apiKey)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            ) {
                // La barra alfabética se superpone al borde final de la lista,
                // pero el contenido reserva su ancho para que nunca tape una
                // tarjeta de forma permanente (D8/AC7).
                Box(Modifier.fillMaxSize()) {
                    when (viewPrefs.viewMode) {
                        LibraryViewMode.GRID -> {
                // Rejilla por filas, no escalonada: el ancho de las columnas difiere en 1 px por
                // redondeo y una escalonada colocaría cada tarjeta en la columna más corta,
                // desordenando la fila siguiente.
                var gridSelected by remember(filteredRoms.size) { mutableStateOf(0) }
                androidx.compose.runtime.LaunchedEffect(gridSelected) {
                    runCatching { gridState.animateScrollToItem(gridSelected) }
                }
                // Al entrar en la pestaña, el foco va a la rejilla: sin esto el
                // mando se queda en la cabecera y las flechas no llegan a los juegos.
                androidx.compose.runtime.LaunchedEffect(filteredRoms.isNotEmpty()) {
                    if (filteredRoms.isNotEmpty()) runCatching { gridFocus.requestFocus() }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = gridCardSize),
                    state = gridState,
                    modifier = Modifier
                        .fillMaxSize()
                        // Foco propio de la lista para poder devolverlo desde la
                        // barra con Arriba (la búsqueda de foco no llega).
                        .focusRequester(gridFocus)
                        .focusable()
                        .onPreviewKeyEvent { ev ->
                            if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            val cols = run {
                                val info = gridState.layoutInfo.visibleItemsInfo
                                if (info.isEmpty()) 1 else {
                                    val y = info.first().offset.y
                                    info.count { it.offset.y == y }.coerceAtLeast(1)
                                }
                            }
                            when (ev.key) {
                                Key.Enter, Key.DirectionCenter -> {
                                    filteredRoms.getOrNull(gridSelected)?.let { selectedRom = it.rom }
                                    true
                                }
                                Key.DirectionDown -> {
                                    val next = gridSelected + cols
                                    if (next in filteredRoms.indices) { gridSelected = next; true }
                                    else false // deja pasar al resto (barra alfabética)
                                }
                                Key.DirectionUp -> {
                                    val next = gridSelected - cols
                                    if (next in filteredRoms.indices) { gridSelected = next; true } else false
                                }
                                Key.DirectionLeft -> {
                                    val next = gridSelected - 1
                                    if (next in filteredRoms.indices) { gridSelected = next; true } else false
                                }
                                Key.DirectionRight -> {
                                    val next = gridSelected + 1
                                    if (next in filteredRoms.indices) { gridSelected = next; true } else false
                                }
                                else -> false
                            }
                        }
                        .onFocusChanged {
                            listFocused = it.hasFocus
                            gridContainerFocused = it.isFocused
                        },
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(
                        top = 12.dp,
                        bottom = 12.dp,
                        end = if (letterBarVisible) LETTER_BAR_TRAILING_INSET else 0.dp,
                    ),
                ) {
                    itemsIndexed(filteredRoms, key = { _, it -> it.rom.id }) { index, romStatus ->
                        Box(
                            Modifier.then(
                                if (index == gridSelected) {
                                    Modifier.border(
                                        3.dp,
                                        MaterialTheme.colorScheme.primary,
                                        RoundedCornerShape(16.dp),
                                    )
                                } else Modifier,
                            ),
                        ) {
                            RomCard(
                                romWithStatus = romStatus,
                                favorite = PlayStatsLogic.aggregate(romStatus.groupRomIds + romStatus.rom.id, playStats).favorite,
                                coverStyle = viewPrefs.coverStyle,
                                onDownload = { startDownload(romStatus.rom) },
                                onLongPress = { selectedRom = romStatus.rom },
                            )
                        }
                    }
                    // Loading more footer
                    if (isLoadingMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                            }
                        }
                    }
                }
                }
                    LibraryViewMode.COVER_FLOW -> LibraryCoverFlow(
                        items = filteredRoms,
                        pagerState = coverFlowState,
                        cardScale = viewPrefs.cardSize.scale,
                        coverStyle = viewPrefs.coverStyle,
                        focusRequester = coverFlowFocus,
                        isFavorite = {
                            PlayStatsLogic.aggregate(it.groupRomIds + it.rom.id, playStats).favorite
                        },
                        onOpenDetail = { selectedRom = it.rom },
                        onDownload = { startDownload(it.rom) },
                        onLoadMore = {
                            if (hasMore && !isLoadingMore && selectedPlatformId != null) {
                                viewModel.loadMore(settings.serverUrl, settings.apiKey)
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = if (letterBarVisible) LETTER_BAR_TRAILING_INSET else 0.dp)
                            .onFocusChanged { listFocused = it.hasFocus },
                    )
                    }

                    if (letterBarVisible) {
                        LibraryLetterBar(
                            index = letterIndex,
                            currentLetter = currentLetter,
                            focusRequester = letterBarFocus,
                            onJump = { letter ->
                                letterIndex.firstIndexFor(letter)?.let { target ->
                                    if (viewPrefs.viewMode == LibraryViewMode.COVER_FLOW) {
                                        scope.launch { coverFlowState.animateScrollToPage(target) }
                                    } else {
                                        scope.launch { gridState.animateScrollToItem(target) }
                                    }
                                }
                            },
                            onExit = {
                                listFocused = false
                                runCatching {
                                    if (viewPrefs.viewMode == LibraryViewMode.COVER_FLOW) {
                                        coverFlowFocus.requestFocus()
                                    } else {
                                        gridFocus.requestFocus()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }

    // ── Panel de opciones de vista ─────────────────────────────────────
    // Escribe las preferencias persistidas; la lista y la propia hoja se
    // repintan solas y la hoja sigue abierta mientras se cambian valores.
    if (showViewOptions) {
        LibraryViewOptionsSheet(
            preferences = viewPrefs,
            showYearSort = romsWithStatus.any { it.rom.igdbMetadata?.firstReleaseDate != null },
            onSort = { s ->
                viewModel.setSort(s)
                scope.launch { container.settingsRepository.setLibrarySort(s) }
            },
            onSource = { s -> scope.launch { container.settingsRepository.setLibrarySource(s) } },
            onViewMode = { m -> scope.launch { container.settingsRepository.setLibraryViewMode(m) } },
            onCardSize = { c -> scope.launch { container.settingsRepository.setLibraryCardSize(c) } },
            onCoverStyle = { s -> scope.launch { container.settingsRepository.setLibraryCoverStyle(s) } },
            onDismiss = { showViewOptions = false },
        )
    }

    // ── Bottom sheet: game details ─────────────────────────────────────
    if (selectedRom != null) {
        val rom = selectedRom!!
        val romStatus = romsWithStatus.firstOrNull { it.rom.id == rom.id }
        val isDownloaded = romStatus != null && romStatus.status == DownloadStatus.DOWNLOADED
        val isDownloading = romStatus != null && romStatus.status == DownloadStatus.DOWNLOADING
        val syncGroupIds = romStatus?.groupRomIds ?: listOf(rom.id)
        val retroArchBasePath by container.settingsRepository.retroArchBasePath.collectAsState(
            initial = com.davidadrianrg.atril.data.local.SettingsDataStore.DEFAULT_RETROARCH_PATH,
        )
        val syncConfig by viewModel.observeRomSyncConfig(rom.id)
            .collectAsState(initial = null)
        val isMovingRom by viewModel.isMovingRom.collectAsState()
        val movingProgress by viewModel.movingProgress.collectAsState()
        // Volumen actual del juego: true si su ruta local está bajo la ruta
        // secundaria (SD).
        val isOnSd = remember(syncConfig?.localPath, settings.secondaryRomsPath) {
            val p = syncConfig?.localPath ?: ""
            val sd = settings.secondaryRomsPath.trimEnd('/')
            p.isNotBlank() && sd.isNotBlank() && (p == sd || p.startsWith("$sd/"))
        }
        // Ruta de saves que hereda de la plataforma (la que se sobreescribe por juego)
        val platform = platforms.find { it.id == rom.platformId }
        val platformSavesPath = remember(platform, retroArchBasePath) {
            platform?.savesPathOverride?.takeIf { it.isNotBlank() }
                ?: com.davidadrianrg.atril.core.sync.platform.SaveHandlerRegistry.getDefaultSavesPath(
                    emulatorId = platform?.emulatorId
                        ?: com.davidadrianrg.atril.core.sync.platform.SaveHandlerRegistry
                            .getDefaultEmulator(rom.platformSlug).id,
                    platformSlug = rom.platformSlug,
                    retroArchBase = retroArchBasePath,
                )
        }
        val manualGroupIds = romStatus?.groupRomIds ?: listOf(rom.id)
        val manualDownloaded = manualGroupIds.all { it in manualIds }
        ModalBottomSheet(
            onDismissRequest = { selectedRom = null },
            sheetState = if (isCompactSheet) {
                rememberModalBottomSheetState(skipPartiallyExpanded = true)
            } else {
                sheetState
            },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            RomDetailSheet(
                rom = rom,
                wide = isLandscape,
                platformName = platform?.name,
                isDownloaded = isDownloaded,
                isDownloading = isDownloading,
                discCount = romStatus?.discCount ?: 1,
                stats = PlayStatsLogic.aggregate(syncGroupIds + rom.id, playStats),
                onToggleFavorite = { container.playStats.toggleFavorite(syncGroupIds + rom.id) },
                syncEnabled = saveSyncEnabled,
                savesPathOverride = syncConfig?.savesPathOverride,
                excludedFromSync = syncConfig?.excludedFromSync ?: false,
                platformSavesPath = platformSavesPath,
                onSavesPathOverrideChange = { path -> viewModel.setRomSavesPathOverride(rom.id, path) },
                onExcludedFromSyncChange = { excluded -> viewModel.setRomExcludedFromSync(rom.id, excluded) },
                onDownload = {
                    startDownload(rom)
                    selectedRom = null
                },
                onDelete = {
                    romToDelete = selectedRom
                    selectedRom = null
                },
                onClose = { selectedRom = null },
                serverUrl = settings.serverUrl,
                apiKey = settings.apiKey,
                isManualDownloaded = manualDownloaded,
                onMarkDownloaded = {
                    viewModel.markDownloadedManually(rom, manualGroupIds)
                    selectedRom = null
                },
                onUnmarkDownloaded = {
                    viewModel.unmarkDownloadedManually(rom, manualGroupIds)
                    selectedRom = null
                },
                onLocateFile = {
                    locateTarget = rom to manualGroupIds
                    locateFilePicker()
                },
                onPickFile = {
                    locateTarget = rom to manualGroupIds
                    locateFilePicker()
                },
                isAndroidGame = com.davidadrianrg.atril.core.launch.LaunchPlatforms
                    .canonical(rom.platformSlug) in com.davidadrianrg.atril.core.launch.LaunchTargetResolver.APK_PLATFORMS,
                onMarkWithApp = { appPickTarget = rom to manualGroupIds },
                showMoveOption = settings.dualRomsPathsEnabled,
                isOnSd = isOnSd,
                isMoving = isMovingRom,
                moveProgress = movingProgress?.second,
                onMove = { toSd ->
                    val targetRoot = if (toSd) settings.secondaryRomsPath else settings.romsRootPath
                    viewModel.moveDownloadedRom(rom, targetRoot)
                },
                launcherControls = if (isDownloaded) {
                    val localPath = syncConfig?.localPath.orEmpty()
                    val platformLabel = platform?.name ?: rom.platformSlug.uppercase()
                    rememberLauncherDetailControls(
                        rom = rom,
                        platformLabel = platformLabel,
                        platformEmulatorId = platform?.emulatorId,
                        // Un juego manual sin ruta también se puede lanzar: el
                        // servicio lo busca al pulsar (resolución perezosa).
                        launchable = localPath.isNotBlank() || manualDownloaded,
                        onPlay = {
                            // Misma secuencia que en Play: preparar → overlay de inserción → lanzar.
                            selectedRom = null // la hoja es otra ventana: cerrarla para ver el overlay
                            insertJob = scope.launch {
                                // Pull de saves con tope de 8 s: si tarda o falla,
                                // el lanzamiento continúa igualmente.
                                val pull = container.preLaunchSaveSync.run(rom.id) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            message = tr("sync.before_launch.updating"),
                                            duration = SnackbarDuration.Short,
                                        )
                                    }
                                }
                                if (pull is com.davidadrianrg.atril.core.sync.SavePullResult.Failed ||
                                    pull is com.davidadrianrg.atril.core.sync.SavePullResult.TimedOut
                                ) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            message = tr("sync.before_launch.failed"),
                                            duration = SnackbarDuration.Short,
                                        )
                                    }
                                }
                                val plan = viewModel.prepareLaunch(
                                    rom = rom,
                                    localPath = localPath,
                                    platformLabel = platformLabel,
                                    platformEmulatorId = platform?.emulatorId,
                                    overrideFamilyId = container.settingsRepository.launchEmulatorOverrides
                                        .first()[com.davidadrianrg.atril.core.launch.LaunchPlatforms.canonical(rom.platformSlug)],
                                )
                                val spec = InsertionSpec(
                                    rom.name,
                                    rom.coverUrlLarge ?: rom.coverUrlSmall,
                                    com.davidadrianrg.atril.core.launch.LaunchPlatforms.isOptical(rom.platformSlug),
                                )
                                val error = when (plan) {
                                    is com.davidadrianrg.atril.launch.GameLaunchPlan.Failed -> plan.message
                                    is com.davidadrianrg.atril.launch.GameLaunchPlan.Ready ->
                                        insertion.run(spec) { viewModel.startLaunch(context, plan) }
                                    is com.davidadrianrg.atril.launch.GameLaunchPlan.Apk ->
                                        insertion.run(spec) { viewModel.startLaunch(context, plan) }
                                    is com.davidadrianrg.atril.launch.GameLaunchPlan.InstalledApp ->
                                        insertion.run(spec) { viewModel.startLaunch(context, plan) }
                                }
                                // Si no había fichero, se reabre el detalle para
                                // que "Localizar archivo" quede a mano.
                                if (plan is com.davidadrianrg.atril.launch.GameLaunchPlan.Failed &&
                                    plan.needsLocate
                                ) {
                                    selectedRom = rom
                                }
                                error?.let { android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show() }
                            }
                        },
                    )
                } else {
                    null
                },
                coverStyle = viewPrefs.coverStyle,
            )
        }
    }

    // ── Batch download confirmation dialog ────────────────────────────────
    if (showUploadGame) {
        com.davidadrianrg.atril.ui.components.UploadGameDialog(
            platforms = platforms,
            onDismiss = { showUploadGame = false },
        )
    }

    if (showBatchDialog && missingRoms.isNotEmpty()) {
        val platformName = platforms.find { it.id == selectedPlatformId }?.name
            ?: tr("android.library.platform_fallback")
        AlertDialog(
            onDismissRequest = { showBatchDialog = false },
            icon = {
                Icon(
                    Icons.Filled.DownloadDone,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = { Text(tr("android.library.download_missing_title")) },
            text = {
                Column {
                    Text(
                        tr("android.library.batch.confirm", missingRoms.size, platformName),
                    )
                    if (settings.dualRomsPathsEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            tr("android.library.destination"),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = batchSelectedRoot == null,
                                onClick = { batchSelectedRoot = null },
                                label = { Text(tr("android.library.storage_internal")) },
                            )
                            FilterChip(
                                selected = batchSelectedRoot != null,
                                onClick = { batchSelectedRoot = settings.secondaryRomsPath },
                                label = { Text(tr("android.library.storage_sd")) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.enqueueBatchDownload(
                            roms = missingRoms,
                            serverUrl = settings.serverUrl,
                            romsRootPath = batchSelectedRoot,
                        )
                        showBatchDialog = false
                    },
                ) {
                    Text(tr("common.download"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDialog = false }) {
                    Text(tr("common.cancel"))
                }
            },
        )
    }

    // ── Dual-path destination picker (single ROM) ─────────────────────────
    romPendingDestination?.let { rom ->
        AlertDialog(
            onDismissRequest = { romPendingDestination = null },
            icon = {
                Icon(
                    Icons.Filled.Folder,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = { Text(tr("android.library.where_to_download")) },
            text = {
                Column {
                    Text(rom.name, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        settings.romsRootPath,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        settings.secondaryRomsPath,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        enqueueSingleDownload(rom, null)
                        romPendingDestination = null
                    },
                ) {
                    Text(tr("android.library.storage_internal_memory"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        enqueueSingleDownload(rom, settings.secondaryRomsPath)
                        romPendingDestination = null
                    },
                ) {
                    Text(tr("android.library.storage_sd"))
                }
            },
        )
    }

    // ── Delete download confirmation dialog ───────────────────────────────
    romToDelete?.let { rom ->
        AlertDialog(
            onDismissRequest = { romToDelete = null },
            icon = {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = { Text(tr("game.delete_download")) },
            text = {
                val discs = romsWithStatus.firstOrNull { it.rom.id == rom.id }?.discCount ?: 1
                Text(
                    if (discs > 1) {
                        tr("android.library.delete_confirm_multi", rom.name, discs)
                    } else {
                        tr("android.library.delete_confirm_single", rom.name)
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val groupIds = romsWithStatus.firstOrNull { it.rom.id == rom.id }?.groupRomIds ?: listOf(rom.id)
                        viewModel.deleteDownloadedRom(rom, groupIds)
                        romToDelete = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(tr("game.delete.confirm"))
                }
            },
            dismissButton = {
                TextButton(onClick = { romToDelete = null }) {
                    Text(tr("common.cancel"))
                }
            },
        )
    }
}

// ── Game card with long-press ──────────────────────────────────────────
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RomCard(
    romWithStatus: RomWithStatus,
    favorite: Boolean,
    coverStyle: CoverStyle,
    onDownload: (RomWithStatus) -> Unit,
    onLongPress: (RomWithStatus) -> Unit,
) {
    val context = LocalContext.current
    val coverUrl = romWithStatus.rom.coverUrlFor(coverStyle)

    val painter = rememberAsyncImagePainter(
        model = ImageRequest.Builder(context)
            .data(coverUrl)
            .crossfade(true)
            .build(),
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            // Rejilla uniforme 3:4: la carátula se ajusta (Fit) con franjas en vez de recortarse o
            // cambiar la altura de la tarjeta (mejor para D-pad).
            .aspectRatio(UNIFORM_CARD_RATIO)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.surfaceContainerHighest,
                    ),
                ),
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
            )
            .combinedClickable(
                onClick = {},
                onLongClick = { onLongPress(romWithStatus) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Placeholder mientras decodifica el cover
        if (painter.state is coil.compose.AsyncImagePainter.State.Loading ||
            painter.state is coil.compose.AsyncImagePainter.State.Error
        ) {
            // Decorativo: el título de la tarjeta ya identifica el juego.
            Text(
                text = PlatformAbbreviation.of(romWithStatus.rom.platformSlug),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                maxLines = 1,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        Image(
            painter = painter,
            contentDescription = romWithStatus.rom.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )

        // Scrim degradado inferior para legibilidad del título
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.55f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.78f),
                    ),
                ),
        )

        // Título superpuesto en la parte inferior
        Text(
            text = romWithStatus.rom.name,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 8.dp),
        )

        // Badge de descargado
        if (romWithStatus.status == DownloadStatus.DOWNLOADED) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(26.dp)
                    .background(MaterialTheme.colorScheme.secondary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = tr("common.downloaded"),
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Badge multi-disc: nº de discos agrupados en esta card (esquina
        // superior izquierda). Los juegos de un disco no muestran nada.
        if (romWithStatus.discCount > 1 || favorite) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .background(
                        MaterialTheme.colorScheme.scrim.copy(alpha = 0.7f),
                        RoundedCornerShape(10.dp),
                    )
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (favorite) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = tr("launcher.badge.favorite"),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp),
                    )
                }
                if (romWithStatus.discCount > 1) {
                    Icon(
                        Icons.Outlined.Album,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        tr("library.card.discs", romWithStatus.discCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }
            }
        }

        // Botón de descarga (solo si no descargado)
        if (romWithStatus.status == DownloadStatus.NOT_DOWNLOADED) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(34.dp)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                        CircleShape,
                    )
                    .combinedClickable(onClick = { onDownload(romWithStatus) }),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Download,
                    contentDescription = tr("common.download"),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Overlay de descarga en curso
        if (romWithStatus.status == DownloadStatus.DOWNLOADING) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(30.dp),
                    strokeWidth = 3.dp,
                    color = Color.White,
                )
            }
        }
    }
}

// ── Bottom sheet: game detail ──────────────────────────────────────────
@Composable
internal fun RomDetailSheet(
    rom: Rom,
    platformName: String? = null,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    discCount: Int = 1,
    /** Agregado del grupo: favorito, última partida y tiempo jugado. */
    stats: GamePlayStats = GamePlayStats(listOf(rom.id), favorite = false, lastPlayedAt = null, totalPlayedMs = 0L),
    /** Invierte el favorito del juego completo (todos sus discos). */
    onToggleFavorite: () -> Unit = {},
    syncEnabled: Boolean,
    savesPathOverride: String?,
    excludedFromSync: Boolean,
    platformSavesPath: String,
    onSavesPathOverrideChange: (String?) -> Unit,
    onExcludedFromSyncChange: (Boolean) -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    serverUrl: String = "",
    apiKey: String = "",
    isManualDownloaded: Boolean = false,
    onMarkDownloaded: () -> Unit = {},
    onUnmarkDownloaded: () -> Unit = {},
    /** Abre el selector para asociar un fichero al juego marcado a mano. */
    onLocateFile: (() -> Unit)? = null,
    /** Abre el selector de ficheros ANTES de marcar (asociar sin descargar). */
    onPickFile: (() -> Unit)? = null,
    /** true si la plataforma usa APK (Android): marcar con la app instalada. */
    isAndroidGame: Boolean = false,
    onMarkWithApp: (() -> Unit)? = null,
    showMoveOption: Boolean = false,
    isOnSd: Boolean = false,
    isMoving: Boolean = false,
    moveProgress: Pair<Long, Long>? = null,
    onMove: (toSd: Boolean) -> Unit = {},
    wide: Boolean = false,
    /** Controles del launcher (Jugar, carta / medio físico, emulador). Solo juegos descargados. */
    launcherControls: LauncherDetailControls? = null,
    /** Estilo de carátula elegido en las opciones de vista. */
    coverStyle: CoverStyle = CoverStyle.DEFAULT,
) {
    var expanded by remember { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var showMatchDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState())
            .padding(top = 8.dp, bottom = 48.dp)
            .navigationBarsPadding(),
    ) {
        // Cabecera: en horizontal portada, título y acciones en una fila; en
        // vertical el título ocupa todo el ancho para que no se parta letra a letra.
        var coverRatio by remember(rom.id) { mutableStateOf(CoverRatio.DEFAULT) }
        val onCoverLoaded: (coil.compose.AsyncImagePainter.State.Success) -> Unit = { st ->
            val sz = st.painter.intrinsicSize
            if (sz.isSpecified) coverRatio = CoverRatio.of(sz.width.toInt(), sz.height.toInt())
        }

        if (wide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                AsyncImage(
                    model = rom.coverUrlFor(coverStyle),
                    contentDescription = rom.name,
                    contentScale = ContentScale.Fit,
                    onSuccess = onCoverLoaded,
                    modifier = Modifier
                        .sizeIn(maxWidth = 216.dp, maxHeight = 216.dp)
                        .aspectRatio(coverRatio)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = rom.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val metadata = rom.metadataLine(platformName)
                    if (metadata != null) {
                        Text(
                            text = metadata,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    MetaParts(rom)
                    if (!isDownloaded && !isDownloading) {
                        androidx.compose.material3.Button(onClick = onDownload) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text("  " + tr("common.download"))
                        }
                    }
                    rom.summary?.takeIf { it.isNotBlank() }?.let { summary ->
                        Spacer(Modifier.size(10.dp))
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = if (expanded) Int.MAX_VALUE else 6,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (summary.length > 120) {
                            TextButton(
                                onClick = { expanded = !expanded },
                                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                            ) {
                                Icon(
                                    if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    if (expanded) " " + tr("game.summary.show_less")
                                    else " " + tr("game.summary.show_more"),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }
                FavoriteStar(favorite = stats.favorite, onClick = onToggleFavorite)
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = tr("game.viewer.close"))
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                FavoriteStar(favorite = stats.favorite, onClick = onToggleFavorite)
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = tr("game.viewer.close"))
                }
            }
            Spacer(Modifier.size(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AsyncImage(
                    model = rom.coverUrlFor(coverStyle),
                    contentDescription = rom.name,
                    contentScale = ContentScale.Fit,
                    onSuccess = onCoverLoaded,
                    modifier = Modifier
                        .sizeIn(maxWidth = 120.dp, maxHeight = 150.dp)
                        .aspectRatio(coverRatio)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val metadata = rom.metadataLine(platformName)
                    if (metadata != null) {
                        Text(
                            text = metadata,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    MetaParts(rom)
                    if (!isDownloaded && !isDownloading) {
                        Spacer(Modifier.size(4.dp))
                        androidx.compose.material3.Button(onClick = onDownload) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text("  " + tr("common.download"))
                        }
                    }
                }
            }
            Spacer(Modifier.size(12.dp))
            Text(
                text = rom.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Summary with expandable text (en horizontal ya va junto a la portada)
        if (!wide) rom.summary?.takeIf { it.isNotBlank() }?.let { summary ->
            Spacer(modifier = Modifier.size(16.dp))
            val maxLines = if (expanded) Int.MAX_VALUE else 3
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
            )
            // Show "ver más/menos" button only if text is long enough
            if (summary.length > 120) {
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.padding(top = 0.dp),
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                ) {
                    Icon(
                        if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        if (expanded) " " + tr("game.summary.show_less") else " " + tr("game.summary.show_more"),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.size(24.dp))

        launcherControls?.let { controls ->
            com.davidadrianrg.atril.ui.components.SectionLabel(
                tr("game.section.play"),
                Modifier.padding(start = 4.dp, bottom = 10.dp),
            )
            com.davidadrianrg.atril.ui.components.Panel(modifier = Modifier.fillMaxWidth()) {
                LauncherControlsSection(controls)
            }
            Spacer(modifier = Modifier.size(24.dp))
        }

        // ── Multimedia: capturas y tráiler ──────────────────────────
        val hasMedia = rom.screenshots.isNotEmpty() || rom.youtubeVideoId != null
        if (hasMedia) {
            com.davidadrianrg.atril.ui.components.SectionLabel(
                tr("game.media.title"),
                Modifier.padding(start = 4.dp, bottom = 10.dp),
            )
            if (rom.screenshots.isNotEmpty()) {
                var selectedShot by remember { mutableStateOf<Int?>(null) }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(rom.screenshots.size) { index ->
                        AsyncImage(
                            model = rom.screenshots[index],
                            contentDescription = tr("android.library.screenshot_n", index + 1),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 128.dp, height = 72.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { selectedShot = index },
                        )
                    }
                }
                if (selectedShot != null) {
                    ScreenshotViewerDialog(
                        screenshots = rom.screenshots,
                        initialIndex = selectedShot!!,
                        onDismiss = { selectedShot = null },
                    )
                }
                if (rom.screenshots.size > 1) {
                    Text(
                        text = tr("android.library.screenshot_tap_hint"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            rom.youtubeVideoId?.takeIf { it.isNotBlank() }?.let { videoId ->
                if (rom.screenshots.isNotEmpty()) Spacer(modifier = Modifier.size(10.dp))
                val context = LocalContext.current
                FilledTonalButton(
                    onClick = {
                        openTrailer(context, videoId)
                    },
                ) {
                    Icon(
                        Icons.Filled.PlayCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Text("  " + tr("game.media.watch_trailer"))
                }
            }
            Spacer(modifier = Modifier.size(28.dp))
        }

        // Metadata rows
        com.davidadrianrg.atril.ui.components.SectionLabel(
            tr("game.section.info"),
            Modifier.padding(start = 4.dp, bottom = 10.dp),
        )
        com.davidadrianrg.atril.ui.components.Panel(modifier = Modifier.fillMaxWidth()) {
            Column {
                GameStatsRows(stats)
                rom.fileExtension?.let { DetailRow(tr("game.info.extension"), it) }
                if (rom.isMulti) DetailRow(tr("game.info.multi_file"), tr("game.info.multi_file_value", rom.files.size))
                rom.igdbId?.let { DetailRow("IGDB ID", it.toString()) }

                // Idiomas y géneros como chips visuales
                if (rom.languages.isNotEmpty() || rom.genres.isNotEmpty()) {
                    Spacer(modifier = Modifier.size(10.dp))
                    androidx.compose.foundation.layout.FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rom.languages.forEach { lang ->
                            AssistChipLike("${rom.platformSlug.uppercase()} · $lang".substringAfter(" · "))
                        }
                        rom.genres.forEach { genre ->
                            AssistChipLike(genre)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.size(32.dp))

        // ── RomM: guardados del servidor y emparejado (plegable) ──
        if (serverUrl.isNotBlank() && apiKey.isNotBlank()) DetailGroup(tr("game.group.romm")) {
            RomMStatusRows(serverUrl)

            // Descargar / marcar como descargado vive aquí: es una acción de RomM,
            // no de los ficheros locales del juego.
            if (!wide && !isDownloaded && !isDownloading) {
                Spacer(modifier = Modifier.size(16.dp))
                androidx.compose.material3.Button(
                    onClick = onDownload,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text("  " + tr("common.download"))
                }
            }

            // ── Buscar coincidencia (si el escaneo no reconoció el juego) ──
            Spacer(modifier = Modifier.size(20.dp))
            OutlinedButton(
                onClick = { showMatchDialog = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(tr("library.match.title")) }
            if (showMatchDialog) {
                com.davidadrianrg.atril.ui.components.MatchRomDialog(
                    romId = rom.id,
                    initialName = rom.name,
                    serverUrl = serverUrl,
                    apiKey = apiKey,
                    onDismiss = { showMatchDialog = false },
                )
            }
        }

        // Action button: ficheros de lo descargado o acciones de asociado manual
        if (true) {
        Spacer(modifier = Modifier.size(16.dp))
        DetailGroup(tr("game.section.files")) {
        when {
            isDownloaded -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.DownloadDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            "  " + tr("common.downloaded"),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    DetailRow(tr("game.info.file"), rom.fileName)
                    DetailRow(tr("game.info.size"), formatFileSize(rom.fileSizeBytes))
                    rom.fileNameNoTags?.let { DetailRow(tr("game.info.clean_name"), it) }
                    if (isManualDownloaded) {
                        OutlinedButton(
                            onClick = onUnmarkDownloaded,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(tr("library.unmark_downloaded"))
                        }
                        onLocateFile?.let { locate ->
                            OutlinedButton(
                                onClick = locate,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(tr("library.locate_file"))
                            }
                        }
                    }
                    // ── Mover entre almacenamientos (modo dos rutas) ─────
                    // Solo para juegos descargados con el modo dual activo.
                    if (showMoveOption) {
                        OutlinedButton(
                            onClick = { onMove(!isOnSd) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isMoving,
                        ) {
                            if (isMoving) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    Icons.Filled.SwapHoriz,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Text(
                                if (isMoving) "  " + tr("android.library.moving")
                                else if (isOnSd) "  " + tr("android.library.move_to_internal")
                                else "  " + tr("android.library.move_to_sd")
                            )
                        }
                        // Barra de progreso de la copia (bytes + %)
                        if (isMoving && moveProgress != null && moveProgress.second > 0L) {
                            val (copied, total) = moveProgress
                            val pct = (copied * 100f / total).coerceIn(0f, 100f)
                            Spacer(modifier = Modifier.size(8.dp))
                            LinearProgressIndicator(
                                progress = { pct / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    "${formatBytesForUi(copied)} / ${formatBytesForUi(total)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "${pct.toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            isDownloading -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(
                        "  " + tr("android.library.downloading"),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            else -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!wide && serverUrl.isNotBlank()) androidx.compose.material3.Button(
                        onClick = onDownload,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text("  " + tr("common.download"))
                    }
                    OutlinedButton(
                        onClick = onMarkDownloaded,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.DownloadDone, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text("  " + tr("library.mark_downloaded"))
                    }
                    onPickFile?.let {
                        OutlinedButton(
                            onClick = it,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(tr("library.pick_file")) }
                    }
                    if (isAndroidGame) {
                        onMarkWithApp?.let {
                            OutlinedButton(
                                onClick = it,
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(tr("library.mark_with_app")) }
                        }
                    }
                }
            }
        }
        }
        }

        // ── Configuración de sincronización de partidas ────────────────
        // Solo tiene sentido para juegos descargados (son los que se sincronizan)
        // y si la función de sync no está desactivada en Configuración.
        if ((isDownloaded && syncEnabled) || (serverUrl.isNotBlank() && apiKey.isNotBlank())) {
            Spacer(modifier = Modifier.size(16.dp))
            DetailGroup(tr("game.group.saves")) {
                if (isDownloaded && syncEnabled) {

            // Toggle de exclusión
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        tr("game.sync.exclude"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        tr("android.library.sync_exclude_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                androidx.compose.material3.Switch(
                    checked = excludedFromSync,
                    onCheckedChange = onExcludedFromSyncChange,
                )
            }

            // Ruta de saves específica (deshabilitada si está excluido)
            if (!excludedFromSync) {
                Spacer(modifier = Modifier.size(16.dp))
                val hasOverride = !savesPathOverride.isNullOrBlank()
                val displayedPath = savesPathOverride?.takeIf { it.isNotBlank() } ?: platformSavesPath
                var manualPath by remember(savesPathOverride, platformSavesPath) {
                    mutableStateOf(displayedPath)
                }

                Text(
                    tr("android.library.saves_location"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    if (hasOverride) tr("android.library.saves_path_custom")
                    else tr("android.library.saves_path_inherited"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.size(8.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = manualPath,
                    onValueChange = { manualPath = it },
                    label = { Text(tr("android.library.saves_path_label")) },
                    placeholder = { Text(tr("android.library.saves_path_placeholder")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        androidx.compose.material3.IconButton(
                            onClick = { showFolderPicker = true },
                        ) {
                            Icon(
                                Icons.Filled.Folder,
                                contentDescription = tr("common.select_folder"),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                )
                Spacer(modifier = Modifier.size(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    androidx.compose.material3.FilledTonalButton(
                        onClick = { showFolderPicker = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            Icons.Filled.Folder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(tr("common.select_folder"))
                    }
                    if (manualPath != displayedPath) {
                        androidx.compose.material3.Button(
                            onClick = { onSavesPathOverrideChange(manualPath.trim()) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(tr("game.sync.save_path"))
                        }
                    } else if (hasOverride) {
                        TextButton(onClick = { onSavesPathOverrideChange(null) }) {
                            Text(tr("game.sync.reset"))
                        }
                    }
                }
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    tr("android.library.saves_path_hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // ── Historial de copias de seguridad (versionado de saves) ──
            val sheetContext = androidx.compose.ui.platform.LocalContext.current
            val restorer = remember {
                (sheetContext.applicationContext as com.davidadrianrg.atril.RomMSyncApplication)
                    .container.saveBackupRestorer
            }
            val backups = remember(rom.id) { restorer.versions(rom.id) }
            if (backups.isNotEmpty()) {
                Spacer(modifier = Modifier.size(16.dp))
                Text(
                    tr("game.backups.title", backups.size),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    tr("game.backups.hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val restoreScope = androidx.compose.runtime.rememberCoroutineScope()
                var restoring by remember { mutableStateOf(false) }
                backups.take(5).forEach { v ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                v.fileName,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${
                                    java.text.SimpleDateFormat(
                                        "d MMM yyyy HH:mm",
                                        com.davidadrianrg.atril.core.i18n.I18n.textLocale,
                                    ).format(java.util.Date(v.timestamp))
                                } · ${formatFileSize(v.sizeBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            enabled = !restoring,
                            onClick = {
                                restoreScope.launch {
                                    restoring = true
                                    restorer.restore(v.romId, v.fileName, v.backupFile)
                                    restoring = false
                                }
                            },
                        ) { Text(if (restoring) "…" else tr("game.backups.restore")) }
                    }
                }
            }
            }
                if (serverUrl.isNotBlank() && apiKey.isNotBlank()) {
                    com.davidadrianrg.atril.ui.components.ServerAssetsSection(
                        romId = rom.id,
                        platformId = rom.platformId,
                        serverUrl = serverUrl,
                        apiKey = apiKey,
                    )
                }
            }
        }

        // ── Eliminar descarga: siempre al final y con confirmación (el diálogo lo abre onDelete) ──
        if (isDownloaded) {
            Spacer(modifier = Modifier.size(32.dp))
            androidx.compose.material3.HorizontalDivider()
            Spacer(modifier = Modifier.size(20.dp))
            OutlinedButton(
                onClick = onDelete,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            ) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Text("  " + tr("game.delete_download"))
            }
        }

    }

    if (showFolderPicker) {
        com.davidadrianrg.atril.ui.components.FolderPickerDialog(
            initialPath = savesPathOverride?.takeIf { it.isNotBlank() } ?: platformSavesPath,
            onDismiss = { showFolderPicker = false },
            onSelect = { path ->
                onSavesPathOverrideChange(path)
                showFolderPicker = false
            },
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

/**
 * Visor de capturas a pantalla completa: pager horizontal con zoom por doble
 * toque (pinch-zoom quedará para una iteración futura), contador "n / total",
 * cierre por botón o toque fuera. Las imágenes se cargan a resolución completa
 * desde el servidor de RomM (con la caché de disco de Coil).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScreenshotViewerDialog(
    screenshots: List<String>,
    initialIndex: Int,
    onDismiss: () -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = initialIndex) { screenshots.size }
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f)),
        ) {
            HorizontalPager(state = pagerState) { page ->
                var zoomed by remember(page) { mutableStateOf(false) }
                AsyncImage(
                    model = screenshots[page],
                    contentDescription = tr("android.library.screenshot_n", page + 1),
                    contentScale = if (zoomed) ContentScale.FillBounds else ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .combinedClickable(
                            onClick = { zoomed = !zoomed },
                            onLongClick = { zoomed = !zoomed },
                        ),
                )
            }
            // Contador de página
            Text(
                text = "${pagerState.currentPage + 1} / ${screenshots.size}",
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp),
            )
            // Botón cerrar
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = tr("game.viewer.close"),
                    tint = Color.White,
                )
            }
        }
    }
}

/** Abre el tráiler del juego en YouTube (app o navegador). */
private fun openTrailer(context: Context, videoId: String) {
    val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube:$videoId"))
    val webIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://www.youtube.com/watch?v=$videoId"),
    )
    runCatching {
        context.startActivity(appIntent)
    }.onFailure {
        runCatching { context.startActivity(webIntent) }
    }
}
/** Chip compacto para metadatos tipo idioma/género. */
@Composable
private fun AssistChipLike(text: String) {
    Box(
        modifier = Modifier
            .background(
                MaterialTheme.colorScheme.surfaceContainerHigh,
                RoundedCornerShape(8.dp),
            )
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                RoundedCornerShape(8.dp),
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "—"
    val units = arrayOf("B", "KB", "MB", "GB")
    var size = bytes.toDouble()
    var unitIndex = 0
    while (size >= 1024 && unitIndex < units.lastIndex) {
        size /= 1024
        unitIndex++
    }
    return if (unitIndex == 0) "${bytes}B" else String.format("%.1f %s", size, units[unitIndex])
}

@Composable
private fun LibrarySearchField(
    value: String,
    onValueChange: (String) -> Unit,
    compact: Boolean,
    onSearchFocusChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    androidx.compose.material3.TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(tr("android.library.search_all_placeholder"), style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
        singleLine = true,
        shape = RoundedCornerShape(50),
        textStyle = MaterialTheme.typography.bodyMedium,
        colors = androidx.compose.material3.TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
            unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
        ),
        modifier = modifier
            .height(48.dp)
            .onFocusChanged { onSearchFocusChange(it.isFocused) },
    )
}

/** Proporción de las tarjetas de la rejilla de Biblioteca (3:4, ancho/alto). */
private const val UNIFORM_CARD_RATIO = 0.75f

/** Regiones y revisión, una línea discreta bajo los metadatos. */
@Composable
private fun MetaParts(rom: Rom) {
    val parts = buildList {
        if (rom.regions.isNotEmpty()) addAll(rom.regions)
        rom.revision?.takeIf { it.isNotBlank() }?.let { add("Rev $it") }
    }
    if (parts.isNotEmpty()) {
        Text(
            text = parts.joinToString(" • "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
