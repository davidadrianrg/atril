package es.davidadrianrg.atril.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import es.davidadrianrg.atril.AtrilApplication
import es.davidadrianrg.atril.core.bios.hasAnyBios
import es.davidadrianrg.atril.core.bios.hasBiosForPlatform
import es.davidadrianrg.atril.core.download.PathMapper
import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.core.i18n.trCount
import es.davidadrianrg.atril.core.library.PlatformSearch
import es.davidadrianrg.atril.core.platform.PlatformNaming
import es.davidadrianrg.atril.core.ui.Format
import es.davidadrianrg.atril.domain.model.Platform
import es.davidadrianrg.atril.ui.focus.InitialFocusEffect
import es.davidadrianrg.atril.ui.focus.atrilFocusVisual
import es.davidadrianrg.atril.ui.focus.gamepadNavigation
import es.davidadrianrg.atril.ui.focus.rememberDialogFocusReturn
import es.davidadrianrg.atril.ui.focus.requestFocusWhenReady
import es.davidadrianrg.atril.ui.viewmodel.DownloadFolderChangeResult
import es.davidadrianrg.atril.ui.viewmodel.LibraryStats
import es.davidadrianrg.atril.ui.viewmodel.PlatformStat
import es.davidadrianrg.atril.ui.viewmodel.PlatformsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlatformsScreen() {
    val context = LocalContext.current
    val container = (context.applicationContext as AtrilApplication).container

    val viewModel: PlatformsViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                PlatformsViewModel(
                    romRepository = container.romRepository,
                    biosRepository = es.davidadrianrg.atril.data.bios.BiosRepository(
                        context.applicationContext,
                        container.settingsRepository,
                    ),
                )
            }
        }
    )

    val platforms by viewModel.platforms.collectAsState()
    val biosByPlatform by viewModel.biosByPlatform.collectAsState()
    // Diálogos de descarga de BIOS (una plataforma o todas).
    var biosPlatform by remember { mutableStateOf<Platform?>(null) }
    var biosAll by remember { mutableStateOf(false) }
    val platformSlugs = remember(platforms) { platforms.associate { it.id to it.slug } }
    var platformQuery by remember { mutableStateOf("") }
    val visiblePlatforms = remember(platforms, platformQuery) {
        PlatformSearch.filter(
            items = platforms,
            query = platformQuery,
            name = { PlatformNaming.esdeDisplayName(it.slug, it.name) },
            slug = { it.slug },
            aliases = { listOf(it.name) },
        )
    }
    val isLoading by viewModel.isLoading.collectAsState()
    // El desglose de estadísticas (`PlatformStat`) solo trae el slug; se
    // resuelve el nombre visible ES-DE con el `name` de RomM de la lista.
    val platformDisplayNames = remember(platforms) {
        platforms.associate { it.slug to PlatformNaming.esdeDisplayName(it.slug, it.name) }
    }
    val error by viewModel.error.collectAsState()
    val libraryStats by viewModel.libraryStats.collectAsState()
    val settings by container.settingsRepository.settings.collectAsState(
        initial = es.davidadrianrg.atril.data.local.ServerConfig("", "", "", 2)
    )

    val retroArchBasePath by container.settingsRepository.retroArchBasePath.collectAsState(
        initial = es.davidadrianrg.atril.data.local.SettingsDataStore.DEFAULT_RETROARCH_PATH,
    )

    val allVisible = platforms.isNotEmpty() && platforms.all { it.visible }
    val windowInfo = es.davidadrianrg.atril.ui.components.rememberWindowInfo()
    val compact = windowInfo.isCompact
    val firstPlatformId = platforms.firstOrNull()?.id
    val firstPlatformRequester = remember { FocusRequester() }
    InitialFocusEffect(firstPlatformRequester, key = firstPlatformId, enabled = firstPlatformId != null)

    // La configuración de sync por plataforma solo tiene sentido si la
    // función está activada en Configuración.
    val saveSyncEnabled by container.settingsRepository.saveSyncEnabled.collectAsState(initial = false)
    val esdeExportEnabled by container.settingsRepository.esdeExportEnabled.collectAsState(initial = false)
    val romsRootPaths = remember(
        settings.romsRootPath,
        settings.secondaryRomsPath,
        settings.dualRomsPathsEnabled,
    ) {
        buildList {
            if (settings.romsRootPath.isNotBlank()) add(settings.romsRootPath)
            if (settings.dualRomsPathsEnabled && settings.secondaryRomsPath.isNotBlank()) {
                add(settings.secondaryRomsPath)
            }
        }
    }

    LaunchedEffect(settings.isConfigured) {
        if (settings.isConfigured && platforms.isEmpty()) {
            viewModel.refreshPlatforms(settings.serverUrl, settings.apiKey)
        }
    }

    LaunchedEffect(settings.isConfigured, platforms.isNotEmpty()) {
        if (settings.isConfigured && platforms.isNotEmpty()) {
            viewModel.loadBios()
        }
    }

    Scaffold(
        contentWindowInsets = es.davidadrianrg.atril.ui.navigation.screenContentWindowInsets(),
        topBar = {
            TopAppBar(
                title = { Text(tr("nav.platforms")) },
                modifier = Modifier.height(if (compact) 48.dp else 64.dp),
                windowInsets = es.davidadrianrg.atril.ui.navigation.screenTopAppBarWindowInsets(),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                actions = {
                    if (platforms.size > 1) {
                        TextButton(
                            onClick = { viewModel.setAllVisible(!allVisible) },
                            modifier = Modifier.atrilFocusVisual(
                                shape = RoundedCornerShape(50),
                                scale = 1.05f,
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                        ) {
                            Icon(
                                if (allVisible) Icons.Filled.Deselect else Icons.Filled.SelectAll,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(if (allVisible) tr("android.platforms.none") else tr("android.platforms.all"))
                        }
                    }
                },
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            if (!settings.isConfigured) {
                es.davidadrianrg.atril.ui.components.EmptyState(
                    icon = Icons.Outlined.Storage,
                    title = tr("common.no_server_configured"),
                    description = tr("android.platforms.empty.no_server"),
                )
                return@Column
            }

            // Header card: resumen + actualizar
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                tr("android.platforms.visible_count", platforms.count { it.visible }, platforms.size),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                tr("android.platforms.visible_label"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (hasAnyBios(biosByPlatform)) {
                            TextButton(
                                onClick = { biosAll = true },
                                modifier = Modifier.atrilFocusVisual(
                                    shape = RoundedCornerShape(50),
                                    scale = 1.05f,
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Download,
                                    contentDescription = tr("bios.action.download_all"),
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(tr("bios.title"))
                            }
                        }
                        FilledTonalButton(
                            onClick = { viewModel.refreshPlatforms(settings.serverUrl, settings.apiKey) },
                            enabled = !isLoading,
                            modifier = Modifier.atrilFocusVisual(shape = RoundedCornerShape(50), scale = 1.04f),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(tr("platforms.refresh"))
                        }
                    }
                    if (platforms.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = platformQuery,
                            onValueChange = { platformQuery = it },
                            placeholder = {
                                Text(
                                    tr("platforms.search_placeholder"),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            trailingIcon = if (platformQuery.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { platformQuery = "" },
                                        modifier = Modifier.atrilFocusVisual(
                                            shape = CircleShape,
                                            scale = 1.05f,
                                        ),
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = tr("library.clear_search"),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .atrilFocusVisual(
                                    shape = RoundedCornerShape(12.dp),
                                    scale = 1.02f,
                                ),
                        )
                    }
                }
            }

            // Estadísticas locales: ROMs descargados y espacio por plataforma.
            // Desplegable: colapsada ocupa una sola fila para no tapar la
            // lista de plataformas; el detalle por plataforma va detrás.
            var statsExpanded by remember { mutableStateOf(false) }
            var showAllPlatforms by remember { mutableStateOf(false) }
            libraryStats?.let { stats ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                ) {
                    // Fila resumen siempre visible: abre/cierra el detalle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .atrilFocusVisual(shape = RoundedCornerShape(12.dp), scale = 1.02f)
                            .clickable { statsExpanded = !statsExpanded }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            trCount(stats.totalRoms, "platforms.local_roms.one", "platforms.local_roms", stats.totalRoms),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                Format.formatBytes(stats.totalBytes),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Icon(
                                if (statsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (statsExpanded) tr("android.platforms.hide_detail") else tr("android.platforms.show_detail"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    // Detalle: top 5 plataformas por tamaño
                    if (statsExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            stats.byPlatform.take(5).forEach { p ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        platformDisplayNames[p.platformSlug]
                                            ?: PlatformNaming.esdeDisplayName(p.platformSlug, null),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        "${p.romCount} · ${Format.formatBytes(p.totalBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (stats.byPlatform.size > 5) {
                                TextButton(
                                    onClick = { showAllPlatforms = true },
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .atrilFocusVisual(
                                            shape = RoundedCornerShape(50),
                                            scale = 1.05f,
                                        ),
                                    contentPadding = PaddingValues(
                                        horizontal = 0.dp,
                                        vertical = 0.dp,
                                    ),
                                ) {
                                    Text(
                                        tr("android.platforms.show_more_platforms", stats.byPlatform.size - 5),
                                    )
                                }
                            }
                        }
                    }
                }
                }


            // Sheet con el detalle COMPLETO de plataformas: la tarjeta solo
            // muestra el top 5 y el resto no cabe en el móvil.
            if (showAllPlatforms) {
                libraryStats?.let { stats ->
                    ModalBottomSheet(
                        onDismissRequest = { showAllPlatforms = false },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    ) {
                        rememberDialogFocusReturn()
                        Column(
                            modifier = Modifier
                                .gamepadNavigation(onBack = { showAllPlatforms = false }),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                                Text(
                                    tr("android.platforms.local_roms_by_platform"),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    trCount(stats.totalRoms, "platforms.card.rom_count.one", "platforms.card.rom_count", stats.totalRoms) +
                                        " · ${Format.formatBytes(stats.totalBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(
                                    start = 24.dp,
                                    end = 24.dp,
                                    bottom = 24.dp,
                                ),
                            ) {
                                items(stats.byPlatform, key = { it.platformSlug }) { p ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            platformDisplayNames[p.platformSlug]
                                                ?: PlatformNaming.esdeDisplayName(p.platformSlug, null),
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                        Text(
                                            "${p.romCount} · ${Format.formatBytes(p.totalBytes)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            error?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }

            if (platforms.isNotEmpty() && visiblePlatforms.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        tr("platforms.search_empty", platformQuery),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp),
                ) {
                    items(visiblePlatforms, key = { it.id }) { platform ->
                    PlatformCard(
                        platform = platform,
                        firstFocusRequester = if (platform.id == firstPlatformId) {
                            firstPlatformRequester
                        } else {
                            null
                        },
                        retroArchBasePath = retroArchBasePath,
                        container = container,
                        syncEnabled = saveSyncEnabled,
                        esdeEnabled = esdeExportEnabled,
                        dualPathsEnabled = settings.dualRomsPathsEnabled,
                        secondaryRomsPath = settings.secondaryRomsPath,
                        onToggle = { viewModel.togglePlatformVisibility(it) },
                        onEmulatorChange = { id, emu -> viewModel.updatePlatformEmulator(id, emu) },
                        onSavesPathChange = { id, path -> viewModel.updatePlatformSavesPath(id, path) },
                        onDownloadStorageChange = { id, storage ->
                            viewModel.updatePlatformDownloadStorage(id, storage)
                        },
                        onDownloadFolderChange = { p, rawFolder, callback ->
                            viewModel.updatePlatformDownloadFolder(p, rawFolder, romsRootPaths, callback)
                        },
                        romsRootPaths = romsRootPaths,
                        localStat = localStatFor(libraryStats, platform.slug),
                        hasBios = hasBiosForPlatform(biosByPlatform, platform.id),
                        onDownloadBios = { biosPlatform = it },
                    )
                }
                }
            }
        }
    }

    biosPlatform?.let { platform ->
        BiosDownloadDialog(
            title = tr("bios.dialog.title", PlatformNaming.esdeDisplayName(platform.slug, platform.name)),
            platformId = platform.id,
            platformSlugs = platformSlugs,
            settingsRepository = container.settingsRepository,
            onDismiss = { biosPlatform = null },
        )
    }
    if (biosAll) {
        BiosDownloadDialog(
            title = tr("bios.dialog.title.all"),
            platformId = null,
            platformSlugs = platformSlugs,
            settingsRepository = container.settingsRepository,
            onDismiss = { biosAll = false },
        )
    }
}

@Composable
private fun PlatformCard(
    platform: Platform,
    firstFocusRequester: FocusRequester?,
    retroArchBasePath: String,
    container: es.davidadrianrg.atril.data.AppContainer,
    syncEnabled: Boolean,
    esdeEnabled: Boolean,
    dualPathsEnabled: Boolean,
    secondaryRomsPath: String,
    onToggle: (Platform) -> Unit,
    onEmulatorChange: (Int, String?) -> Unit,
    onSavesPathChange: (Int, String?) -> Unit,
    onDownloadStorageChange: (Int, es.davidadrianrg.atril.domain.model.PlatformDownloadStorage) -> Unit,
    onDownloadFolderChange: (Platform, String?, (DownloadFolderChangeResult) -> Unit) -> Unit,
    romsRootPaths: List<String>,
    localStat: PlatformStat? = null,
    hasBios: Boolean = false,
    onDownloadBios: (Platform) -> Unit = {},
) {
    var expanded by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    val effectiveFolder = remember(platform.slug, platform.name, platform.downloadFolderOverride, romsRootPaths) {
        PathMapper.getPlatformDir(
            romsRootPaths.firstOrNull() ?: "",
            platform.slug,
            platform.downloadFolderOverride,
            platform.name,
        ).name
    }
    val availableEmulators = remember(platform.slug) {
        es.davidadrianrg.atril.core.sync.platform.SaveHandlerRegistry.getAvailableEmulators(platform.slug)
    }
    val defaultEmulator = remember(platform.slug) {
        es.davidadrianrg.atril.core.sync.platform.SaveHandlerRegistry.getDefaultEmulator(platform.slug)
    }
    val currentEmulator = platform.emulatorId ?: defaultEmulator.id
    val defaultSavesPath = remember(currentEmulator, platform.slug, retroArchBasePath) {
        es.davidadrianrg.atril.core.sync.platform.SaveHandlerRegistry.getDefaultSavesPath(
            emulatorId = currentEmulator,
            platformSlug = platform.slug,
            retroArchBase = retroArchBasePath,
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (platform.visible) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                if (platform.visible) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHighest,
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = platform.slug.take(2).uppercase(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (platform.visible) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.size(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            PlatformNaming.esdeDisplayName(platform.slug, platform.name),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val localRomCount = localStat?.romCount ?: 0
                        Text(
                            trCount(platform.romCount, "platforms.card.rom_count.one", "platforms.card.rom_count", platform.romCount) +
                                " • $currentEmulator" +
                                if (localRomCount > 0) {
                                    " • " + trCount(localRomCount, "platforms.card.local_count.one", "platforms.card.local_count", localRomCount)
                                } else {
                                    ""
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (localStat != null && localStat.totalBytes > 0) {
                            Text(
                                Format.formatBytes(localStat.totalBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                tr("android.platforms.folder_label", effectiveFolder),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            TextButton(
                                onClick = { showFolderDialog = true },
                                modifier = Modifier.atrilFocusVisual(
                                    shape = RoundedCornerShape(50),
                                    scale = 1.05f,
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            ) {
                                Text(
                                    tr("android.platforms.folder_change"),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                            if (hasBios) {
                                TextButton(
                                    onClick = { onDownloadBios(platform) },
                                    modifier = Modifier.atrilFocusVisual(
                                        shape = RoundedCornerShape(50),
                                        scale = 1.05f,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.Download,
                                        contentDescription = tr(
                                            "bios.action.download_platform",
                                            PlatformNaming.esdeDisplayName(platform.slug, platform.name),
                                        ),
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(
                                        tr("bios.title"),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                    }
                }
                // Botón de expandir configuración (sync, export y destino de
                // descarga): sin sentido si todas las funciones configurables
                // están desactivadas.
                if (syncEnabled || esdeEnabled || dualPathsEnabled) {
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.atrilFocusVisual(shape = CircleShape, scale = 1.10f),
                    ) {
                        Icon(
                            if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = tr("android.platforms.configure_sync"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = platform.visible,
                    onCheckedChange = { onToggle(platform) },
                    modifier = Modifier.atrilFocusVisual(
                        shape = RoundedCornerShape(50),
                        scale = 1.08f,
                        focusRequester = firstFocusRequester,
                    ),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ),
                )
            }

            // Panel expandible con config de sync
            if (expanded) {
                Spacer(modifier = Modifier.height(12.dp))

                // ── Destino de descarga por defecto (modo dos rutas) ────
                if (dualPathsEnabled) {
                    Text(
                        tr("nav.downloads"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        tr("android.platforms.downloads_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        es.davidadrianrg.atril.domain.model.PlatformDownloadStorage.entries.forEach { storage ->
                            FilterChip(
                                selected = platform.downloadStorage == storage,
                                onClick = { onDownloadStorageChange(platform.id, storage) },
                                modifier = Modifier.atrilFocusVisual(
                                    shape = RoundedCornerShape(50),
                                    scale = 1.05f,
                                ),
                                label = { Text(storage.label) },
                            )
                        }
                    }
                    // Ruta efectiva según la selección (feedback visual)
                    val effectivePath = when (platform.downloadStorage) {
                        es.davidadrianrg.atril.domain.model.PlatformDownloadStorage.INTERNAL ->
                            tr("android.platforms.storage_internal")
                        es.davidadrianrg.atril.domain.model.PlatformDownloadStorage.SD ->
                            secondaryRomsPath
                        else -> tr("android.platforms.storage_ask")
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        effectivePath,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                if (syncEnabled) {
                Text(
                    tr("android.platforms.sync_config"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Selector de emulador
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    availableEmulators.forEach { emu ->
                        FilterChip(
                            selected = currentEmulator == emu.id,
                            onClick = {
                                onEmulatorChange(
                                    platform.id,
                                    if (emu.id == defaultEmulator.id) null else emu.id,
                                )
                            },
                            modifier = Modifier.atrilFocusVisual(
                                shape = RoundedCornerShape(50),
                                scale = 1.05f,
                            ),
                            label = { Text(emu.displayName) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Override de ruta de saves: campo editable + explorador.
                // Se puede escribir a mano (rutas /data en root) o elegir carpeta.
                var showFolderPicker by remember { mutableStateOf(false) }
                val hasOverride = !platform.savesPathOverride.isNullOrBlank()
                val displayedPath = platform.savesPathOverride?.takeIf { it.isNotBlank() }
                    ?: defaultSavesPath
                var manualPath by remember(platform.savesPathOverride, defaultSavesPath) {
                    mutableStateOf(displayedPath)
                }

                Text(
                    tr("android.platforms.saves_path"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    if (hasOverride) tr("android.platforms.saves_path_custom") else tr("android.platforms.saves_path_default"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = manualPath,
                    onValueChange = { manualPath = it },
                    label = { Text(tr("android.platforms.saves_path")) },
                    placeholder = { Text(tr("android.platforms.saves_path_placeholder")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        IconButton(
                            onClick = { showFolderPicker = true },
                            modifier = Modifier.atrilFocusVisual(shape = CircleShape, scale = 1.10f),
                        ) {
                            Icon(
                                Icons.Filled.Folder,
                                contentDescription = tr("common.select_folder"),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = { showFolderPicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .atrilFocusVisual(shape = RoundedCornerShape(50), scale = 1.04f),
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
                        Button(
                            onClick = { onSavesPathChange(platform.id, manualPath.trim()) },
                            modifier = Modifier
                                .weight(1f)
                                .atrilFocusVisual(shape = RoundedCornerShape(50), scale = 1.04f),
                        ) {
                            Text(tr("game.sync.save_path"))
                        }
                    } else if (hasOverride) {
                        TextButton(
                            onClick = { onSavesPathChange(platform.id, null) },
                            modifier = Modifier.atrilFocusVisual(
                                shape = RoundedCornerShape(50),
                                scale = 1.05f,
                            ),
                        ) {
                            Text(tr("game.sync.reset"))
                        }
                    }
                }

                if (showFolderPicker) {
                    es.davidadrianrg.atril.ui.components.FolderPickerDialog(
                        initialPath = displayedPath,
                        onDismiss = { showFolderPicker = false },
                        onSelect = { selected ->
                            onSavesPathChange(platform.id, selected)
                            showFolderPicker = false
                        },
                    )
                }
                } // end if (syncEnabled)

                // ── Exportar metadatos (ES-DE) ──────────────────────────────
                // Visible solo si la exportación a ES-DE está activada en
                // Configuración.
                if (esdeEnabled) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    tr("android.platforms.export_esde"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    tr("android.platforms.export_esde_desc"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))

                val exportState by container.metadataExportManager
                    .observeExportState(platform.slug).collectAsState(
                        initial = es.davidadrianrg.atril.data.metadata.ExportState.Idle
                    )
                val isExporting = exportState is es.davidadrianrg.atril.data.metadata.ExportState.Running ||
                    exportState is es.davidadrianrg.atril.data.metadata.ExportState.Pending

                FilledTonalButton(
                    onClick = {
                        container.metadataExportManager.triggerExport(
                            platformId = platform.id,
                            platformSlug = platform.slug,
                        )
                    },
                    enabled = !isExporting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .atrilFocusVisual(shape = RoundedCornerShape(14.dp)),
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            Icons.Outlined.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(if (isExporting) tr("android.platforms.exporting") else tr("android.platforms.export_metadata"))
                }

                // Feedback de resultado
                when (exportState) {
                    is es.davidadrianrg.atril.data.metadata.ExportState.Success -> {
                        val s = exportState as es.davidadrianrg.atril.data.metadata.ExportState.Success
                        Text(
                            tr("android.platforms.export_success", s.mediaDownloaded, s.entriesCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    is es.davidadrianrg.atril.data.metadata.ExportState.Failed -> {
                        Text(
                            tr("android.platforms.export_error"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    else -> {}
                }
                } // end if (esdeEnabled)
            }
        }
    }

    if (showFolderDialog) {
        ChangeDownloadFolderDialog(
            platform = platform,
            romsRootPaths = romsRootPaths,
            onDownloadFolderChange = onDownloadFolderChange,
            onDismiss = { showFolderDialog = false },
        )
    }
}

@Composable
private fun ChangeDownloadFolderDialog(
    platform: Platform,
    romsRootPaths: List<String>,
    onDownloadFolderChange: (Platform, String?, (DownloadFolderChangeResult) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    val defaultFolder = remember(platform.slug, platform.name) {
        PlatformNaming.esdeFolder(platform.slug, platform.name)
    }
    var folderText by remember(platform.id, platform.downloadFolderOverride) {
        mutableStateOf(platform.downloadFolderOverride ?: defaultFolder)
    }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun submit(raw: String?) {
        if (busy) return
        busy = true
        error = null
        onDownloadFolderChange(platform, raw) { result ->
            busy = false
            when (result) {
                DownloadFolderChangeResult.Saved -> onDismiss()
                is DownloadFolderChangeResult.Error -> error = result.message
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(tr("android.platforms.folder_dialog_title")) },
        text = {
            Column {
                Text(
                    tr("android.platforms.folder_dialog_description", defaultFolder),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = folderText,
                    onValueChange = {
                        folderText = it
                        error = null
                    },
                    label = { Text(tr("android.platforms.folder_field")) },
                    singleLine = true,
                    enabled = !busy,
                    isError = error != null,
                    supportingText = {
                        Text(
                            error ?: tr("android.platforms.folder_label", defaultFolder),
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { submit(folderText) },
                enabled = !busy,
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(tr("common.save"))
                }
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = { submit(null) },
                    enabled = !busy,
                ) {
                    Text(tr("android.platforms.folder_reset"))
                }
                TextButton(
                    onClick = onDismiss,
                    enabled = !busy,
                ) {
                    Text(tr("common.cancel"))
                }
            }
        },
    )
}

/** Devuelve el stat local de una plataforma, o null si no hay descargas suyas. */
internal fun localStatFor(stats: LibraryStats?, slug: String): PlatformStat? =
    stats?.byPlatform?.firstOrNull { it.platformSlug == slug }


