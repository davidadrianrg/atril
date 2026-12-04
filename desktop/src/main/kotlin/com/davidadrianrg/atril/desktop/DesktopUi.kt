package com.davidadrianrg.atril.desktop

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.davidadrianrg.atril.core.i18n.tr
import com.davidadrianrg.atril.core.library.CoverStyle
import com.davidadrianrg.atril.core.library.LetterIndex
import com.davidadrianrg.atril.core.library.LibrarySource
import com.davidadrianrg.atril.core.library.LibraryViewMode
import com.davidadrianrg.atril.core.library.LibraryViewPreferences
import com.davidadrianrg.atril.core.settings.SettingsCategory
import com.davidadrianrg.atril.core.launch.DesktopLaunchPlanner
import com.davidadrianrg.atril.core.launch.DesktopEmulatorCatalog
import com.davidadrianrg.atril.core.remote.dto.PlatformDto
import com.davidadrianrg.atril.core.remote.dto.RomDto
import com.davidadrianrg.atril.core.sync.platform.SaveHandlerRegistry
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun DesktopApp(state: DesktopAppState) {
    val langTag by state.language.collectAsState()
    // key(langTag) recrea el árbol al cambiar idioma: todos los tr() se reevalúan.
    key(langTag) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val size = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
        val factor = desktopUiScale(size.height, density.density, size.width)
        // Siempre el mismo provider (aunque factor == 1): con un if/else, cruzar el
        // umbral al redimensionar cambiaría el call site y recrearía todo el árbol,
        // perdiendo búsqueda, scroll, diálogos abiertos y relanzando animaciones.
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
                density.density * factor, density.fontScale,
            ),
        ) { DesktopAppContent(state) }
    }
}

@Composable
private fun DesktopAppContent(state: DesktopAppState) {
    val section by state.section.collectAsState()
    val snackbar by state.snackbar.collectAsState()

    LaunchedEffect(snackbar) {
        if (snackbar != null) {
            delay(2800)
            state.consumeSnackbar()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize()) {
            AppNavigationRail(state, section)
            Surface(Modifier.weight(1f).fillMaxSize()) {
                when (section) {
                    Section.PLAY -> DesktopPlayScreen(
                        state = state,
                        onOpenLibrary = { state.navigate(Section.LIBRARY) },
                        onOpenDownloads = { state.navigate(Section.DOWNLOADS) },
                        onNavigate = { state.navigate(it) },
                    )
                    Section.PLATFORMS -> PlatformsScreen(
                        state,
                        onBack = { state.navigate(Section.SETTINGS) },
                    )
                    Section.LIBRARY -> LibraryScreen(state)
                    Section.DOWNLOADS -> DownloadsScreen(
                        state,
                        onBack = { state.navigate(Section.PLAY) },
                    )
                    Section.SAVES -> MaxWidthPage { SavesScreen(state) }
                    Section.SETTINGS -> MaxWidthPage { SettingsScreen(state) }
                }
            }
        }
        // Snackbar flotante (feedback de acciones, igual que Android).
        snackbar?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shape = RoundedCornerShape(10.dp),
                shadowElevation = 8.dp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp),
            ) {
                Text(msg, Modifier.padding(horizontal = 16.dp, vertical = 12.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun AppNavigationRail(state: DesktopAppState, section: Section) {
    val tasks by state.tasks.collectAsState()
    val activeDownloads = tasks.count { it.active }

    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        header = {
            // Misma marca que el rail de Android: wordmark "ATRIL" en el color primario.
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 10.dp, bottom = 14.dp)) {
                Text(
                    "ATRIL",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.6.sp,
                )
            }
        },
    ) {
        Spacer(Modifier.height(12.dp))
        RailItem(
            state, Section.PLAY, section, AppIcons.Gamepad, tr("nav.play"),
            badge = activeDownloads.takeIf { it > 0 },
        )
        RailItem(state, Section.LIBRARY, section, AppIcons.Shelf, tr("nav.library"))
        val saveSyncOn by state.saveSyncEnabled.collectAsState()
        if (saveSyncOn) RailItem(state, Section.SAVES, section, AppIcons.Sync, tr("nav.saves"))
        RailItem(state, Section.SETTINGS, section, AppIcons.Settings, tr("nav.settings"))
        Spacer(Modifier.weight(1f))
        Text(
            "v${DesktopConfig.appVersion}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp),
        )
    }
}

@Composable
private fun RailItem(
    state: DesktopAppState,
    target: Section,
    current: Section,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    badge: Int? = null,
) {
    val selected = current == target
    NavigationRailItem(
        selected = selected,
        onClick = { state.navigate(target) },
        icon = {
            if (badge != null) {
                BadgedBox(badge = {
                    Badge(containerColor = MaterialTheme.colorScheme.error) { Text("$badge") }
                }) {
                    Icon(icon, contentDescription = label)
                }
            } else {
                Icon(icon, contentDescription = label)
            }
        },
        label = { Text(label) },
    )
}

// ═══════════════════════════════════════════════════════════════════════
// Plataformas
// ═══════════════════════════════════════════════════════════════════════

@Composable
fun PlatformsScreen(state: DesktopAppState, onBack: (() -> Unit)? = null) {
    val platforms by state.platforms.collectAsState()
    val hidden by state.hiddenPlatforms.collectAsState()
    val loading by state.loadingPlatforms.collectAsState()
    val connected by state.connected.collectAsState()
    val stats by state.localStats.collectAsState()
    var biosAll by remember { mutableStateOf(false) }
    var biosPlatform by remember { mutableStateOf<PlatformDto?>(null) }
    val platformSlugs = remember(platforms) { platforms.associate { it.id to it.slug } }

    LaunchedEffect(connected) {
        if (connected) state.refreshLocalStats()
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeader(
            tr("nav.platforms"),
            subtitle = tr("platforms.visible_count", platforms.size - hidden.size, platforms.size),
            onBack = onBack,
        ) {
            OutlinedButton(onClick = { biosAll = true }, enabled = connected) {
                Text(tr("bios.title"))
            }
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = state::refreshCurrentView, enabled = connected) {
                Icon(AppIcons.Refresh, contentDescription = tr("platforms.refresh"))
            }
            Spacer(Modifier.width(8.dp))
            val allOn = hidden.isEmpty()
            OutlinedButton(onClick = { state.toggleAllPlatforms(!allOn) }) {
                Text(if (allOn) tr("platforms.disable_all") else tr("platforms.enable_all"))
            }
        }
        Spacer(Modifier.height(12.dp))

        if (!connected && platforms.isEmpty()) {
            if (loading) {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                EmptyState(
                    icon = AppIcons.Storage,
                    title = tr("common.no_server_configured"),
                    description = tr("platforms.empty.no_server"),
                )
            }
        } else {
            // Stats locales de la biblioteca descargada
            val totalRoms = stats.values.sumOf { it.romCount }
            if (totalRoms > 0) {
                val totalBytes = stats.values.sumOf { it.totalBytes }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(tr("platforms.local_roms", totalRoms), style = MaterialTheme.typography.titleSmall)
                            Text(
                                tr("platforms.with_downloads", stats.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            formatBytes(totalBytes),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            if (loading && platforms.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                return@Column
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val gridState = rememberLazyGridState()
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(260.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    gridItems(platforms, key = { it.id }) { p ->
                        PlatformConfigCard(p, hidden.contains(p.slug), stats[p.slug], state) { biosPlatform = p }
                    }
                }
                VerticalScrollbar(
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                    adapter = rememberScrollbarAdapter(gridState),
                )
            }
        }

        biosPlatform?.let { platform ->
            BiosDownloadDialog(
                title = tr("bios.dialog.title", platform.displayName ?: platform.name),
                platformId = platform.id,
                api = state.apiService,
                platformSlugs = platformSlugs,
                onDismiss = { biosPlatform = null },
            )
        }
        if (biosAll) {
            BiosDownloadDialog(
                title = tr("bios.dialog.title.all"),
                platformId = null,
                api = state.apiService,
                platformSlugs = platformSlugs,
                onDismiss = { biosAll = false },
            )
        }
    }
}

@Composable
private fun PlatformConfigCard(
    p: PlatformDto,
    hidden: Boolean,
    stat: PlatformLocalStat?,
    state: DesktopAppState,
    onDownloadBios: () -> Unit,
) {
    var showConfig by remember { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (hidden) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        ),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Avatar: logo de la plataforma si el servidor lo sirve, si no
                // las 2 primeras letras del slug (como Android).
                Box(
                    Modifier.size(44.dp).background(
                        if (hidden) MaterialTheme.colorScheme.surfaceContainerHigh
                        else MaterialTheme.colorScheme.primaryContainer,
                        CircleShape,
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    val logoBitmap = p.logoUrl?.takeIf { it.isNotBlank() }?.let { produceCover(it) }
                    if (logoBitmap != null) {
                        androidx.compose.foundation.Image(
                            bitmap = logoBitmap,
                            contentDescription = null,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.size(36.dp).background(
                                MaterialTheme.colorScheme.surfaceContainerHighest,
                                androidx.compose.foundation.shape.CircleShape,
                            ),
                        )
                    } else {
                        Text(
                            p.slug.take(2).uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hidden) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        p.displayName ?: p.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (hidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    )
                    val subtitle = buildString {
                        append(p.slug)
                        append(" • ${p.romCount} ROMs")
                        stat?.let { append(" • "); append(tr("platforms.card.local_count", it.romCount)) }
                    }
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = !hidden, onCheckedChange = { state.togglePlatform(p.slug) })
            }
            Spacer(Modifier.height(6.dp))
            Row {
                TextButton(onClick = { showConfig = true }) {
                    Text(tr("platforms.card.configure"), style = MaterialTheme.typography.labelMedium)
                }
                TextButton(onClick = onDownloadBios) {
                    Text(tr("bios.title"), style = MaterialTheme.typography.labelMedium)
                }
                stat?.takeIf { it.totalBytes > 0 }?.let {
                    Spacer(Modifier.weight(1f))
                    Text(
                        formatBytes(it.totalBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically).padding(end = 4.dp),
                    )
                }
            }
        }
        if (showConfig) {
            PlatformConfigDialog(p, state) { showConfig = false }
        }
    }
}

@Composable
private fun PlatformConfigDialog(p: PlatformDto, state: DesktopAppState, onDismiss: () -> Unit) {
    val cfg = remember { state.platformConfig(p.slug) }
    var folder by remember { mutableStateOf(cfg.romsFolderOverride ?: p.slug) }
    var savesPath by remember { mutableStateOf(cfg.savesPathOverride ?: "") }
    var emulator by remember { mutableStateOf(cfg.emulatorId ?: "") }
    var launchEmu by remember { mutableStateOf(cfg.launchEmulatorId ?: "") }
    var launchExe by remember { mutableStateOf(cfg.launchExecutable ?: "") }
    var launchArgs by remember { mutableStateOf(cfg.launchArgs ?: "") }
    val launchChoices = remember(p.slug) { DesktopEmulatorCatalog.forPlatform(p.slug) }

    // Emuladores aplicables a desktop (se excluye el handler nativo Android).
    val emulators = remember(p.slug) {
        SaveHandlerRegistry.getAvailableEmulators(p.slug)
            .filter { it != SaveHandlerRegistry.EmulatorId.ANDROID_NATIVE }
    }
    val defaultEmu = remember(p.slug) { SaveHandlerRegistry.getDefaultEmulator(p.slug) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.setPlatformFolder(p.slug, folder)
                state.setPlatformSavesPath(p.slug, savesPath)
                state.setPlatformEmulator(p.slug, emulator)
                state.setPlatformLaunch(p.slug, launchEmu, launchExe, launchArgs)
                onDismiss()
            }) { Text(tr("common.save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("common.cancel")) } },
        title = { Text(p.displayName ?: p.name) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    folder,
                    { folder = it },
                    label = { Text(tr("platforms.config.roms_folder")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    savesPath,
                    { savesPath = it },
                    label = { Text(tr("platforms.config.saves_path")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Text(tr("platforms.config.sync_emulator"), style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = emulator.isBlank(),
                        onClick = { emulator = "" },
                        label = { Text(tr("platforms.config.emulator_auto", defaultEmu.displayName)) },
                    )
                    emulators.forEach { emu ->
                        FilterChip(
                            selected = emulator == emu.id,
                            onClick = { emulator = emu.id },
                            label = { Text(emu.displayName) },
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(tr("platforms.config.launch_title"), style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = launchEmu.isBlank(),
                        onClick = { launchEmu = ""; launchExe = ""; launchArgs = "" },
                        label = { Text(tr("platforms.config.launch_none")) },
                    )
                    launchChoices.forEach { emu ->
                        FilterChip(
                            selected = launchEmu == emu.id,
                            onClick = { launchEmu = emu.id },
                            label = { Text(emu.displayName) },
                        )
                    }
                    FilterChip(
                        selected = launchEmu == DesktopEmulatorCatalog.CUSTOM_ID,
                        onClick = { launchEmu = DesktopEmulatorCatalog.CUSTOM_ID },
                        label = { Text(tr("platforms.config.launch_custom")) },
                    )
                }
                if (launchChoices.isEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tr("platforms.config.launch_no_suggestions"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val draft = DesktopLaunchPlanner.Config(
                    emulatorId = launchEmu.ifBlank { null },
                    executable = launchExe.ifBlank { null },
                    args = launchArgs.ifBlank { null },
                )
                if (launchEmu.isNotBlank()) {
                    val emu = DesktopEmulatorCatalog.byId(launchEmu)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        launchExe,
                        { launchExe = it },
                        label = { Text(tr("platforms.config.launch_exe")) },
                        placeholder = { Text(emu?.defaultExecutable.orEmpty()) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        launchArgs,
                        { launchArgs = it },
                        label = { Text(tr("platforms.config.launch_args")) },
                        placeholder = { Text(emu?.defaultArgs.orEmpty()) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(6.dp))
                val exeText = DesktopLaunchPlanner.effectiveExecutable(draft)
                val status = when {
                    launchEmu.isBlank() -> tr("platforms.config.launch_status_unset")
                    exeText.isBlank() -> tr("platforms.config.launch_status_noexe")
                    else -> DesktopLaunchPlanner.resolveExecutable(exeText)
                        ?.let { tr("platforms.config.launch_status_found", it.absolutePath) }
                        ?: tr("platforms.config.launch_status_missing", exeText)
                }
                Text(
                    status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (launchEmu.isNotBlank()) {
                    Text(
                        tr("platforms.config.launch_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
}

// ═══════════════════════════════════════════════════════════════════════
// Biblioteca
// ═══════════════════════════════════════════════════════════════════════

@Composable
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
fun LibraryScreen(state: DesktopAppState) {
    val roms by state.roms.collectAsState()
    val loading by state.loadingRoms.collectAsState()
    val loadingPlatforms by state.loadingPlatforms.collectAsState()
    val search by state.search.collectAsState()
    val filter by state.filter.collectAsState()
    val version by state.downloadedVersion.collectAsState()
    val connected by state.connected.collectAsState()
    val tasks by state.tasks.collectAsState()
    val sort by state.sort.collectAsState()
    val regionFilter by state.regionFilter.collectAsState()
    // Preferencias persistentes de la biblioteca: única fuente de verdad.
    val viewMode by state.viewMode.collectAsState()
    val source by state.source.collectAsState()
    val cardSize by state.cardSize.collectAsState()
    val coverStyle by state.coverStyle.collectAsState()
    // Las estadísticas de partida alimentan el orden "última partida" y el
    // favorito de las tarjetas: cualquier cambio debe recomponer la lista.
    val playStats by state.playStats.stats.collectAsState()
    val games = remember(roms, search, filter, version, sort, regionFilter, source, playStats) { state.games() }
    val viewPrefs = LibraryViewPreferences(
        viewMode = viewMode,
        sort = sort,
        source = source,
        cardSize = cardSize,
        coverStyle = coverStyle,
    )
    var showViewOptions by remember { mutableStateOf(false) }
    // R abre el panel solo si ningún campo de texto tiene el foco.
    var searchFocused by remember { mutableStateOf(false) }
    val selectedGame by state.selectedGame.collectAsState()
    // Rejilla uniforme 3:4 con portadas Fit (igual que Android): sin esperar a medir portadas.
    val ratio = UNIFORM_CARD_RATIO

    var showBatchDialog by remember { mutableStateOf(false) }
    var showUploadGame by remember { mutableStateOf(false) }
    val missingCount = remember(roms, version, source) { state.missingGames().size }

    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp)
            .onPreviewKeyEvent { ev ->
                // "R" y PageDown (R1 del mando) abren las opciones de vista, pero
                // solo si ningún campo de texto tiene el foco: este atajo vive en
                // la pantalla, nunca en el KeyEventDispatcher global de AWT.
                val shortcut = ev.key == Key.R || ev.key == Key.PageDown
                if (ev.type == KeyEventType.KeyDown && shortcut &&
                    !searchFocused && selectedGame == null && !showViewOptions
                ) {
                    showViewOptions = true
                    true
                } else {
                    false
                }
            },
    ) {
        // Fila 1: título + selector de plataforma + refrescar + lote
        var platMenu by remember { mutableStateOf(false) }
        val selSlug by state.selectedPlatformSlug.collectAsState()
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Las acciones de la izquierda van en su propia fila: así el botón de faltantes se mide
            // primero y nunca se recorta su contador.
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("nav.library"), style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.width(12.dp))
                // Lo único que cede espacio: un nombre largo se elide en vez de comerse el resto.
                Box(Modifier.weight(1f, fill = false)) {
                    OutlinedButton(onClick = { platMenu = true }) {
                        Text(visiblePlatformsLabel(state, selSlug), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    DropdownMenu(expanded = platMenu, onDismissRequest = { platMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(tr("library.all_platforms")) },
                            onClick = { state.selectPlatformBySlug(null); platMenu = false },
                        )
                        state.visiblePlatforms().forEach { p ->
                            DropdownMenuItem(
                                text = { Text("${p.displayName ?: p.name} (${p.romCount})") },
                                onClick = { state.selectPlatformBySlug(p.slug); platMenu = false },
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = { state.navigate(Section.DOWNLOADS) }) {
                    val active = tasks.count { it.active }
                    if (active > 0) {
                        BadgedBox(badge = { Badge(containerColor = Color(0xFFE8B56A), contentColor = Color(0xFF2A1D08)) { Text("$active") } }) {
                            Icon(AppIcons.Download, contentDescription = tr("nav.downloads"))
                        }
                    } else {
                        Icon(AppIcons.Download, contentDescription = tr("nav.downloads"))
                    }
                }
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = state::refreshCurrentView, enabled = connected) {
                    Icon(AppIcons.Refresh, contentDescription = tr("library.refresh"))
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = { showUploadGame = true }, enabled = connected) {
                    Text(tr("library.upload.title"))
                }
            }
            if (missingCount > 0) {
                Spacer(Modifier.width(8.dp))
                // Ventana estrecha: etiqueta corta en una sola línea + tooltip con el texto completo.
                val narrow = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize.width /
                    androidx.compose.ui.platform.LocalDensity.current.density < 1000f
                val fullLabel = tr("library.download_missing", missingCount)
                androidx.compose.foundation.TooltipArea(
                    tooltip = {
                        Surface(shape = MaterialTheme.shapes.small, tonalElevation = 4.dp) {
                            Text(fullLabel, modifier = Modifier.padding(8.dp), style = MaterialTheme.typography.labelMedium)
                        }
                    },
                ) {
                    FilledTonalButton(onClick = { showBatchDialog = true }) {
                        Icon(AppIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (narrow) tr("library.missing_short", missingCount) else fullLabel,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        // Fila 2: búsqueda
        OutlinedTextField(
            value = search,
            onValueChange = state::setSearch,
            placeholder = { Text(tr("library.search_placeholder")) },
            leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
            trailingIcon = {
                if (search.isNotBlank()) {
                    IconButton(onClick = { state.setSearch("") }) {
                        Icon(AppIcons.Close, contentDescription = tr("library.clear_search"))
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { searchFocused = it.isFocused },
        )
        Spacer(Modifier.height(10.dp))

        // Fila 3: filtros + orden + región + aleatorio
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = filter == LibraryFilter.ALL,
                onClick = { state.setFilter(LibraryFilter.ALL) },
                label = { Text(tr("library.filter.all")) },
            )
            Spacer(Modifier.width(8.dp))
            FilterChip(
                selected = filter == LibraryFilter.MISSING,
                onClick = { state.setFilter(LibraryFilter.MISSING) },
                label = { Text(tr("library.filter.missing")) },
            )
            Spacer(Modifier.width(8.dp))
            FilterChip(
                selected = filter == LibraryFilter.DOWNLOADED,
                onClick = { state.setFilter(LibraryFilter.DOWNLOADED) },
                label = { Text(tr("library.filter.downloaded")) },
            )
            Spacer(Modifier.width(8.dp))
            FilterChip(
                selected = filter == LibraryFilter.FAVORITES,
                onClick = { state.setFilter(LibraryFilter.FAVORITES) },
                label = { Text(tr("library.filter.favorites")) },
            )
            Spacer(Modifier.weight(1f))

            // Juego aleatorio de la vista actual
            if (games.isNotEmpty()) {
                IconButton(onClick = { state.openGame(games.random()) }) {
                    Icon(AppIcons.Casino, contentDescription = tr("library.random_game"))
                }
            }

            // Opciones de vista: orden, origen, vista y tamaño (persistidas).
            // El panel es un Popup modal, así que nunca tapa contenido de forma
            // permanente: se cierra al pulsar fuera, con Escape o con su aspa.
            Box {
                IconButton(onClick = { showViewOptions = true }) {
                    Icon(
                        AppIcons.Tune,
                        contentDescription = tr("library.view_options.title"),
                        tint = if (viewPrefs != LibraryViewPreferences.DEFAULT) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                if (showViewOptions) {
                    DesktopViewOptions(
                        preferences = viewPrefs,
                        showYearSort = games.any { it.rep.igdbMetadata?.firstReleaseDate != null },
                        onSort = { state.setSort(it) },
                        onSource = { state.setSource(it) },
                        onViewMode = { state.setViewMode(it) },
                        onCardSize = { state.setCardSize(it) },
                        onCoverStyle = { state.setCoverStyle(it) },
                        onDismiss = { showViewOptions = false },
                    )
                }
            }

            // Filtro por región
            if (state.availableRegions().isNotEmpty()) {
                var regionMenu by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { regionMenu = true }) {
                        Icon(
                            AppIcons.Public,
                            contentDescription = tr("library.filter_region"),
                            tint = if (regionFilter != null) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(expanded = regionMenu, onDismissRequest = { regionMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(tr("library.all_regions")) },
                            onClick = { state.setRegionFilter(null); regionMenu = false },
                        )
                        state.availableRegions().forEach { r ->
                            DropdownMenuItem(
                                text = { Text(if (r == regionFilter) "● $r" else "  $r") },
                                onClick = { state.setRegionFilter(r); regionMenu = false },
                            )
                        }
                    }
                }
            }

            // Orden
            var sortMenu by remember { mutableStateOf(false) }
            Box {
                TextButton(onClick = { sortMenu = true }) { Text(tr("library.sort_by", sort.label) + " ▾") }
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    LibrarySort.entries.forEach { s ->
                        DropdownMenuItem(
                            text = { Text(if (s == sort) "● ${s.label}" else "  ${s.label}") },
                            onClick = { state.setSort(s); sortMenu = false },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        val g = selectedGame
        when {
            g != null -> GameDetailPanel(g, state)
            // D1: la Biblioteca solo lista juegos de RomM. Origen=Local no
            // filtra una lista vacía: explica dónde viven los juegos locales.
            source == LibrarySource.LOCAL -> {
                Box(Modifier.weight(1f)) {
                    EmptyState(
                        icon = AppIcons.Gamepad,
                        title = tr("library.source.local_empty.title"),
                        description = tr("library.source.local_empty.desc"),
                    )
                }
            }
            ((loading || loadingPlatforms) && roms.isEmpty()) -> {
                // Estado de carga diseñado: esqueleto con las mismas medidas que la rejilla real.
                LibrarySkeleton(ratio, Modifier.weight(1f).fillMaxWidth())
            }
            games.isEmpty() -> {
                Box(Modifier.weight(1f)) {
                    LibraryEmptyState(state, search, filter, connected)
                }
            }
            else -> {
                // Carga incremental: lotes de 60 con detección de fin de scroll
                var visibleCount by remember { mutableStateOf(60) }
                val gridState = rememberLazyGridState()
                // Carrusel: comparte la lista filtrada y el lote visible con la
                // rejilla, así que cambiar de vista no pierde nada.
                val coverFlowState = rememberPagerState(
                    pageCount = { minOf(visibleCount, games.size) },
                )
                val coverFlowFocus = remember { FocusRequester() }
                val endReached by remember {
                    derivedStateOf {
                        val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                        val total = gridState.layoutInfo.totalItemsCount
                        total > 0 && last >= total - 12
                    }
                }
                LaunchedEffect(endReached, games.size) {
                    if (endReached && visibleCount < games.size) {
                        visibleCount = minOf(visibleCount + 60, games.size)
                    }
                }

                // ── Índice alfabético (A-Z + #) ──────────────────────────
                // Se construye sobre la MISMA lista filtrada que se pinta
                // (búsqueda, filtros y región ya aplicados).
                val letterIndex = remember(games) { LetterIndex.of(games) { it.rep.name } }
                val letterBarVisible = LetterIndex.isVisible(games.size)
                val letterBarFocus = remember { FocusRequester() }
                val listFocus = remember { FocusRequester() }
                var listFocused by remember { mutableStateOf(false) }
                // El contenedor de la rejilla también es enfocable (para
                // devolverle el foco desde la barra). Mientras lo esté, Abajo
                // debe mover el foco a una tarjeta en vez de volver a entrar en
                // la barra: si no, se crearía un bucle.
                var gridContainerFocused by remember { mutableStateOf(false) }
                val currentLetter by remember(games, viewMode) {
                    derivedStateOf {
                        val name = when (viewMode) {
                            LibraryViewMode.GRID ->
                                games.getOrNull(gridState.firstVisibleItemIndex)?.rep?.name
                            LibraryViewMode.COVER_FLOW ->
                                games.getOrNull(coverFlowState.currentPage)?.rep?.name
                        }
                        name?.let { LetterIndex.initialOf(it) }
                    }
                }

                // Salto pendiente: primero se amplía el lote visible y solo
                // cuando el destino ya está cargado se desplaza la lista. Si no,
                // animateScrollToItem caería en un índice sin componer.
                var pendingJump by remember { mutableStateOf<Int?>(null) }
                LaunchedEffect(pendingJump, visibleCount, viewMode) {
                    val target = pendingJump ?: return@LaunchedEffect
                    if (target >= minOf(visibleCount, games.size)) return@LaunchedEffect
                    if (viewMode == LibraryViewMode.COVER_FLOW) {
                        coverFlowState.scrollToPage(target)
                    } else {
                        gridState.animateScrollToItem(target)
                    }
                    pendingJump = null
                }

                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        // Entrega de foco explícita a la barra: Abajo entra cuando
                        // la rejilla ya no puede desplazarse (o siempre en el
                        // carrusel); en el resto de casos no se consume.
                        .onPreviewKeyEvent { ev ->
                            if (ev.type != KeyEventType.KeyDown ||
                                ev.key != Key.DirectionDown ||
                                !letterBarVisible ||
                                !listFocused
                            ) {
                                return@onPreviewKeyEvent false
                            }
                            val canEnter = if (viewMode == LibraryViewMode.COVER_FLOW) {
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
                    when (viewMode) {
                        LibraryViewMode.GRID -> LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Adaptive(150.dp * cardSize.scale),
                            contentPadding = PaddingValues(
                                top = 12.dp,
                                bottom = 12.dp,
                                end = if (letterBarVisible) DESKTOP_LETTER_BAR_TRAILING_INSET else 0.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                // Foco propio de la lista para devolverlo desde la
                                // barra con Arriba (la búsqueda de foco no llega).
                                .focusRequester(listFocus)
                                .focusable()
                                .onFocusChanged {
                                    listFocused = it.hasFocus
                                    gridContainerFocused = it.isFocused
                                },
                        ) {
                            gridItems(games.take(visibleCount), key = { it.rep.id }) { card ->
                                GameCardItem(card, state, ratio, coverStyle, tasks, state.gameStats(card).favorite)
                            }
                            if (visibleCount < games.size) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(Modifier.size(22.dp))
                                    }
                                }
                            }
                        }
                        LibraryViewMode.COVER_FLOW -> DesktopCoverFlow(
                            cards = games.take(visibleCount),
                            pagerState = coverFlowState,
                            cardScale = cardSize.scale,
                            coverStyle = coverStyle,
                            serverUrl = state.config.serverUrl,
                            focusRequester = coverFlowFocus,
                            isFavorite = { state.gameStats(it).favorite },
                            isDownloading = { card ->
                                tasks.any { it.romId in card.groupRoms.map { r -> r.id } && it.active }
                            },
                            onOpen = { state.openGame(it) },
                            onEnqueue = { state.enqueue(it) },
                            onLoadMore = {
                                if (visibleCount < games.size) {
                                    visibleCount = minOf(visibleCount + 60, games.size)
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    end = if (letterBarVisible) DESKTOP_LETTER_BAR_TRAILING_INSET else 0.dp,
                                )
                                .onFocusChanged { listFocused = it.hasFocus },
                        )
                    }

                    if (letterBarVisible) {
                        DesktopLetterBar(
                            index = letterIndex,
                            currentLetter = currentLetter,
                            focusRequester = letterBarFocus,
                            onJump = { letter ->
                                letterIndex.firstIndexFor(letter)?.let { target ->
                                    // El lote visible se amplía ANTES del scroll: si
                                    // no, el índice destino aún no está compuesto.
                                    visibleCount = maxOf(visibleCount, target + 1)
                                    pendingJump = target
                                }
                            },
                            onExit = {
                                listFocused = false
                                runCatching {
                                    if (viewMode == LibraryViewMode.COVER_FLOW) {
                                        coverFlowFocus.requestFocus()
                                    } else {
                                        listFocus.requestFocus()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Botón volver arriba (como el FAB de Android)
                    val showTop by remember(viewMode) {
                        derivedStateOf {
                            if (viewMode == LibraryViewMode.COVER_FLOW) coverFlowState.currentPage > 6
                            else gridState.firstVisibleItemIndex > 6
                        }
                    }
                    if (showTop) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showTop,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                        ) {
                            val scope = androidx.compose.runtime.rememberCoroutineScope()
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shadowElevation = 4.dp,
                                modifier = Modifier.clickable {
                                    if (viewMode == LibraryViewMode.COVER_FLOW) {
                                        scope.launch { coverFlowState.animateScrollToPage(0) }
                                    } else {
                                        scope.launch { gridState.animateScrollToItem(0) }
                                    }
                                },
                            ) {
                                Icon(
                                    AppIcons.KeyboardArrowUp,
                                    contentDescription = tr("library.back_to_top"),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(10.dp).size(22.dp),
                                )
                            }
                        }
                    }
                    if (viewMode == LibraryViewMode.GRID) {
                        VerticalScrollbar(
                            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                            adapter = rememberScrollbarAdapter(gridState),
                        )
                    }
                }
            }
        }
    }

    if (showUploadGame) {
        UploadGameDialogDesktop(
            state = state,
            platforms = state.visiblePlatforms(),
            onDismiss = { showUploadGame = false },
        )
    }

    if (showBatchDialog) {
        AlertDialog(
            onDismissRequest = { showBatchDialog = false },
            icon = { Icon(AppIcons.DownloadDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(tr("library.batch.title", missingCount)) },
            text = {
                Text(
                    tr("library.batch.message"),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    state.enqueueMissing()
                    showBatchDialog = false
                }) { Text(tr("common.download")) }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDialog = false }) { Text(tr("common.cancel")) }
            },
        )
    }
}

@Composable
private fun LibraryEmptyState(state: DesktopAppState, search: String, filter: LibraryFilter, connected: Boolean) {
    val loadError by state.romsError.collectAsState()
    if (loadError != null) {
        // Error de carga (RomM caído, red…): mismo EmptyState con "Reintentar". No depende
        // de `connected`: un reintento fallido lo pone a false, pero el servidor sigue configurado.
        EmptyState(
            icon = AppIcons.Public,
            title = tr("library.error.title"),
            description = loadError,
            actionLabel = tr("downloads.retry"),
            onAction = state::refreshCurrentView,
        )
        return
    }
    val (title, desc) = when {
        !connected -> tr("common.no_server_configured") to tr("library.empty.no_server.description")
        search.isNotBlank() -> tr("library.empty.no_results.title") to tr("library.empty.no_results.description", search)
        filter == LibraryFilter.DOWNLOADED && state.missingGames().isNotEmpty() ->
            tr("library.empty.no_downloads.title") to tr("library.empty.no_downloads.description")
        filter == LibraryFilter.MISSING ->
            tr("library.empty.all_downloaded.title") to tr("library.empty.all_downloaded.description")
        else -> tr("library.empty.no_games.title") to tr("library.empty.no_games.description")
    }
    EmptyState(icon = AppIcons.Shelf, title = title, description = desc)
}

/** Card de juego estilo Android: portada con scrim, título sobre la imagen y badges. */
@Composable
private fun GameCardItem(
    card: GameCard,
    state: DesktopAppState,
    ratio: Float,
    coverStyle: CoverStyle,
    tasks: List<DesktopTask>,
    favorite: Boolean,
) {
    val downloading = tasks.any { it.romId in card.groupRoms.map { r -> r.id } && it.active }
    Card(
        modifier = Modifier
            .padding(2.dp)
            .fillMaxWidth()
            .focusHighlight()
            .clickable { state.openGame(card) },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box {
            CoverImageFromUrl(
                url = coverUrlFor(card.rep, state.config.serverUrl, coverStyle),
                aspectRatio = ratio,
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                placeholderSlug = card.rep.platformSlug,
            )

            // Badge multi-disco y favorito (arriba-izquierda)
            if (card.discCount > 1 || favorite) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    if (favorite) {
                        Icon(
                            AppIcons.Star,
                            contentDescription = tr("launcher.badge.favorite"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp),
                        )
                        if (card.discCount > 1) Spacer(Modifier.width(4.dp))
                    }
                    if (card.discCount > 1) {
                        Icon(
                            AppIcons.Album,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            tr("library.card.discs", card.discCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }

            // Estado arriba-derecha: descargado o botón de descarga
            when {
                card.downloaded -> Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
                        .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        AppIcons.CheckCircle,
                        contentDescription = tr("common.downloaded"),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                }
                downloading -> Unit
                else -> Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(30.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .clickable { state.enqueue(card) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        AppIcons.Download,
                        contentDescription = tr("common.download"),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Overlay de descarga en curso
            if (downloading) {
                Box(
                    Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(Modifier.size(30.dp), color = Color.White)
                }
            }

            // Título sobre scrim inferior (como Android)
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.55f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.78f),
                        ),
                    ),
            )
            Column(
                Modifier.align(Alignment.BottomStart).padding(10.dp),
            ) {
                Text(
                    card.rep.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                // Tamaños desconocidos o diminutos ("0 KB") se ocultan.
                if (card.rep.fileSizeBytes >= 1024) {
                    Text(
                        formatBytes(card.rep.fileSizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.75f),
                    )
                }
            }
        }
    }
}

private fun visiblePlatformsLabel(state: DesktopAppState, selSlug: String?): String {
    if (selSlug == null) return tr("library.all_platforms") + " ▾"
    val p = state.visiblePlatforms().firstOrNull { it.slug == selSlug }
    return (p?.displayName ?: p?.name ?: selSlug) + " ▾"
}

// ═══════════════════════════════════════════════════════════════════════
// Descargas
// ═══════════════════════════════════════════════════════════════════════

@Composable
fun DownloadsScreen(state: DesktopAppState, onBack: (() -> Unit)? = null) {
    val tasks by state.tasks.collectAsState()
    val active = tasks.count { it.active }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeader(
            tr("nav.downloads"),
            subtitle = if (active > 0) tr("downloads.in_progress", active) else tr("downloads.in_list", tasks.size),
            onBack = onBack,
        ) {
            if (tasks.any { !it.active }) {
                TextButton(onClick = state::clearFinished) { Text(tr("downloads.clear_finished")) }
            }
            if (active > 0) {
                Spacer(Modifier.width(4.dp))
                TextButton(
                    onClick = state::cancelAll,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(tr("downloads.cancel_all")) }
            }
        }
        Spacer(Modifier.height(12.dp))

        if (tasks.isEmpty()) {
            EmptyState(
                icon = AppIcons.Download,
                title = tr("downloads.empty.title"),
                description = tr("downloads.empty.description"),
            )
        } else {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val listState = rememberLazyListState()
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    items(tasks, key = { it.romId }) { t ->
                        DownloadCard(t, state)
                    }
                }
                VerticalScrollbar(
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                    adapter = rememberScrollbarAdapter(listState),
                )
            }
        }
    }
}

@Composable
private fun DownloadCard(t: DesktopTask, state: DesktopAppState) {
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(t.status)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(t.name, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        (t.platformSlug ?: "").uppercase(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                when {
                    t.active -> IconButton(onClick = { state.cancelDownload(t.romId) }) {
                        Icon(
                            AppIcons.Close,
                            contentDescription = tr("common.cancel"),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                    t.status == "error" -> TextButton(onClick = { state.retryDownload(t.romId) }) {
                        Icon(AppIcons.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("downloads.retry"))
                    }
                }
            }

            if (t.status == "running") {
                Spacer(Modifier.height(8.dp))
                if (t.totalBytes > 0) {
                    val progress by animateFloatAsState(
                        targetValue = (t.bytesRead.toFloat() / t.totalBytes).coerceIn(0f, 1f),
                        label = "downloadProgress",
                    )
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(4.dp))
                    Row {
                        Text(
                            "${formatBytes(t.bytesRead)} / ${formatBytes(t.totalBytes)}" +
                                if (t.speedBps > 0) " · ${formatSpeed(t.speedBps)}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    // Zip en streaming: total desconocido, pero bytes + velocidad sí.
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (t.bytesRead > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            tr("downloads.bytes_downloaded", formatBytes(t.bytesRead)) +
                                if (t.speedBps > 0) " · ${formatSpeed(t.speedBps)}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            when (t.status) {
                "done" -> Text(
                    tr("common.download_completed"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                "error" -> Text(
                    t.message ?: tr("common.error"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StatusBadge(status: String) {
    val (bg, icon, tint) = when (status) {
        "running" -> Triple(MaterialTheme.colorScheme.primaryContainer, AppIcons.Download, MaterialTheme.colorScheme.onPrimaryContainer)
        "queued" -> Triple(MaterialTheme.colorScheme.surfaceContainerHighest, AppIcons.Schedule, MaterialTheme.colorScheme.onSurfaceVariant)
        "done" -> Triple(MaterialTheme.colorScheme.secondaryContainer, AppIcons.CheckCircle, MaterialTheme.colorScheme.onSecondaryContainer)
        else -> Triple(MaterialTheme.colorScheme.errorContainer, AppIcons.ErrorOutline, MaterialTheme.colorScheme.onErrorContainer)
    }
    Box(
        Modifier.size(40.dp).background(bg, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (status == "running") {
            CircularProgressIndicator(Modifier.size(20.dp), color = tint)
        } else {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════
// Saves
// ═══════════════════════════════════════════════════════════════════════

@Composable
fun SavesScreen(state: DesktopAppState) {
    val syncing by state.syncing.collectAsState()
    val syncStatus by state.syncStatus.collectAsState()
    val lastSync by state.lastSync.collectAsState()
    val failed by state.lastFailed.collectAsState()
    val syncError by state.syncError.collectAsState()

    Column(Modifier.fillMaxHeight().widthIn(max = SettingsMaxWidth).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
        ScreenHeader(title = tr("nav.saves"))
        val lastHistoryEntry by state.history.collectAsState()
        SyncStatusCard(syncing, syncStatus, lastSync, syncError, onRetry = state::syncSaves, lastEntry = lastHistoryEntry.firstOrNull())
        Spacer(Modifier.height(12.dp))

        Button(
            onClick = state::syncSaves,
            enabled = !syncing,
            modifier = Modifier.widthIn(min = 240.dp).height(52.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            if (syncing) {
                CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(10.dp))
            }
            Text(if (syncing) tr("saves.sync_button.syncing") else tr("saves.sync_button.sync_now"))
        }
        if (syncing) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = state::cancelSync,
                modifier = Modifier.widthIn(min = 240.dp).height(48.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(AppIcons.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("common.cancel"))
            }
        }
        Spacer(Modifier.height(16.dp))

        // ── Fallos del último ciclo ──
        if (failed.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        tr("saves.failed.title", failed.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Spacer(Modifier.height(6.dp))
                    failed.take(20).forEach { f ->
                        Text(
                            "${f.romName} — ${f.fileName} (${f.action}): ${f.reason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                    if (failed.size > 20) {
                        Text(
                            tr("saves.failed.more", failed.size - 20),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                    // Fallos por archivo: "Reintentar" (misma acción que "Sync now"). El fallo total va en SyncStatusCard.
                    Spacer(Modifier.height(8.dp))
                    FilledTonalButton(onClick = state::syncSaves, enabled = !syncing) {
                        Text(tr("downloads.retry"))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // ── Comprobar cambios ──
        val scanning by state.scanningSaves.collectAsState()
        val report by state.pendingReport.collectAsState()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("saves.pending.title"), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            FilledTonalButton(onClick = state::scanSaves, enabled = !scanning) {
                if (scanning) {
                    CircularProgressIndicator(Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(if (scanning) tr("saves.pending.checking") else tr("common.check_changes"))
            }
        }
        Spacer(Modifier.height(8.dp))
        report?.let { r ->
            if (r.error != null) {
                Text(r.error, color = MaterialTheme.colorScheme.error)
            } else if (r.uploads.isEmpty() && r.downloads.isEmpty() && r.conflicts.isEmpty()) {
                Text(
                    tr("saves.pending.none"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                if (r.uploads.isNotEmpty()) {
                    Text(tr("saves.pending.uploads", r.uploads.size), style = MaterialTheme.typography.titleSmall)
                    r.uploads.forEach {
                        Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                AppIcons.Upload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("${it.romName} — ${it.fileName}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (r.downloads.isNotEmpty()) {
                    Text(tr("saves.pending.downloads", r.downloads.size), style = MaterialTheme.typography.titleSmall)
                    r.downloads.forEach {
                        Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                AppIcons.Download,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("${it.romName} — ${it.fileName}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (r.conflicts.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(
                                tr("saves.conflicts.title", r.conflicts.size),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                tr("saves.conflicts.description"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Spacer(Modifier.height(8.dp))
                            r.conflicts.forEach { c ->
                                Column(Modifier.padding(vertical = 6.dp)) {
                                    Text(
                                        c.romName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                    Text(
                                        c.fileName + (c.serverUpdatedAt?.let { " · " + tr("saves.conflicts.server_time", it) } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        FilledTonalButton(
                                            onClick = { state.resolveConflict(c.romId, c.fileName, "local") },
                                            enabled = !syncing,
                                        ) {
                                            Icon(AppIcons.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(tr("saves.conflicts.keep_local"))
                                        }
                                        FilledTonalButton(
                                            onClick = { state.resolveConflict(c.romId, c.fileName, "server") },
                                            enabled = !syncing,
                                        ) {
                                            Icon(AppIcons.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(tr("saves.conflicts.keep_server"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── Sincronización automática (chips como Android) ──
        Spacer(Modifier.height(20.dp))
        Text(tr("saves.auto_sync.title"), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        val autoMin by state.autoSyncMinutes.collectAsState()
        Text(
            if (autoMin == 0) tr("saves.auto_sync.disabled") else tr("saves.auto_sync.every_minutes", autoMin),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 1, 5, 15).forEach { m ->
                FilterChip(
                    selected = autoMin == m,
                    onClick = { state.setAutoSyncMinutes(m) },
                    label = { Text(if (m == 0) tr("saves.auto_sync.off_chip") else tr("saves.auto_sync.chip_minutes", m)) },
                )
            }
        }
    }
}

@Composable
private fun SyncStatusCard(
    syncing: Boolean,
    syncStatus: String?,
    lastSync: LastSyncInfo,
    syncError: String?,
    onRetry: () -> Unit,
    lastEntry: com.davidadrianrg.atril.core.sync.SyncHistoryEntry? = null,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            when {
                syncing -> {
                    CircularProgressIndicator(Modifier.size(40.dp))
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(tr("saves.status.syncing"), style = MaterialTheme.typography.titleMedium)
                        Text(
                            syncStatus ?: tr("saves.status.connecting"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                // Sync fallida entera: error con "Reintentar", como StatusCard en Android.
                syncError != null -> {
                    Icon(
                        AppIcons.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(tr("common.error"), style = MaterialTheme.typography.titleMedium)
                        Text(
                            syncError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        FilledTonalButton(onClick = onRetry) { Text(tr("downloads.retry")) }
                    }
                }
                lastSync.exists -> {
                    Icon(
                        AppIcons.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(tr("saves.status.last_sync"), style = MaterialTheme.typography.titleMedium)
                        Text(
                            formatTimestamp(lastSync.at),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (lastSync.summary.isNotBlank()) {
                            Text(
                                tr("saves.status.result", lastSync.summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                else -> {
                    Icon(
                        AppIcons.Sync,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(tr("saves.status.never_synced"), style = MaterialTheme.typography.titleMedium)
                        Text(
                            tr("saves.status.never_synced_hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

            // Lista de los saves movidos en el último ciclo (expandible)
            if (lastEntry != null && (lastEntry.uploadedFiles.isNotEmpty() || lastEntry.downloadedFiles.isNotEmpty())) {
                var showFiles by remember { mutableStateOf(false) }
                TextButton(
                    onClick = { showFiles = !showFiles },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Text(
                        buildString {
                            if (lastEntry.uploadedFiles.isNotEmpty()) append("↑ ${lastEntry.uploadedFiles.size} · ")
                            if (lastEntry.downloadedFiles.isNotEmpty()) append("↓ ${lastEntry.downloadedFiles.size}")
                            append("  ${tr(if (showFiles) "common.less" else "common.more")}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (showFiles) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        lastEntry.uploadedFiles.forEach { name ->
                            Text("↑ $name", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                        lastEntry.downloadedFiles.forEach { name ->
                            Text("↓ $name", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }}

// ═══════════════════════════════════════════════════════════════════════
// Ajustes
// ═══════════════════════════════════════════════════════════════════════

@Composable
fun SettingsScreen(state: DesktopAppState) {
    val serverUrl = remember { mutableStateOf(state.config.serverUrl) }
    val apiKey = remember { mutableStateOf(state.config.apiKey) }
    val romsRoot = remember { mutableStateOf(state.config.romsRoot) }
    val connected by state.connected.collectAsState()
    var showApiKey by remember { mutableStateOf(false) }
    var showManualToken by remember { mutableStateOf(false) }
    var settingsSearch by remember { mutableStateOf("") }
    // Nivel actual: null = rejilla de categorías; categoría = subpágina.
    var desktopCat by remember { mutableStateOf<SettingsCategory?>(null) }
    var showReport by remember { mutableStateOf(false) }
    var showQr by remember { mutableStateOf(false) }
    val qrState by state.qrLogin.collectAsState()
    // DesktopConfig no es estado de Compose: se refresca a mano tras conectar/desconectar.
    fun configHasCredentials() = state.config.apiKey.isNotBlank() && state.config.serverUrl.isNotBlank()
    var hasCredentials by remember { mutableStateOf(configHasCredentials()) }

    Column(
        Modifier.fillMaxHeight().widthIn(max = SettingsMaxWidth).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
    ) {
        ScreenHeader(title = tr("nav.settings"))

        if (desktopCat == null) {
            // Home: buscador + rejilla de categorías (paridad con Android).
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(AppIcons.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = settingsSearch,
                    onValueChange = { settingsSearch = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (settingsSearch.isEmpty()) {
                            Text(tr("settings.search.hint"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        inner()
                    },
                )
            }
            Spacer(Modifier.height(12.dp))
            DesktopSettingsHome(search = settingsSearch, onOpen = { desktopCat = it })
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.IconButton(onClick = { desktopCat = null }) {
                    Icon(AppIcons.ArrowBack, contentDescription = tr("common.back"), tint = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    tr(desktopCat!!.labelKey),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        if (showReport) {
            DesktopReportDialog(onDismiss = { showReport = false })
        }

        if (showQr) {
            QrLoginDialog(
                qrState,
                onRetry = { state.startQrLogin(serverUrl.value) },
                onClose = { state.cancelQrLogin(); showQr = false },
            )
            LaunchedEffect(qrState) {
                if (qrState is com.davidadrianrg.atril.core.auth.QrLoginState.Success) {
                    kotlinx.coroutines.delay(1200)
                    state.cancelQrLogin(); showQr = false
                }
            }
        }

        if (desktopCat == SettingsCategory.APPEARANCE) {
        // ── Launcher: medio físico automático (opcional, con RomM conectado) ──
        SettingsSection(icon = AppIcons.Gamepad, title = tr("settings.launcher.title")) {
            var defaultPhysical by remember { mutableStateOf(state.config.launcherDefaultPhysical) }
            var autoOn by remember { mutableStateOf(state.config.autoPhysicalMedia) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("settings.launcher.physical_default"), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        tr("settings.launcher.physical_default_desc"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = defaultPhysical,
                    onCheckedChange = { defaultPhysical = it; state.setLauncherDefaultPhysical(it) },
                )
            }
            // Medio físico automático: solo con el modo físico por defecto y RomM conectado (como en Android).
            if (defaultPhysical && hasCredentials) {
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("settings.launcher.auto_physical"), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            tr("settings.launcher.auto_physical_desc"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = autoOn,
                        onCheckedChange = { autoOn = it; state.config.autoPhysicalMedia = it },
                    )
                }
            }
        }

        // ── Idioma ──
        SettingsSection(icon = AppIcons.Public, title = tr("config.language.title")) {
            val langTag by state.language.collectAsState()
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "" to tr("config.language.system"),
                    "en" to tr("config.language.en"),
                    "es" to tr("config.language.es"),
                ).forEach { (tag, label) ->
                    FilterChip(
                        selected = langTag == tag,
                        onClick = { state.setLanguage(tag) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                tr("config.language.hint"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // ── Temas ──
        // ── Fondo del launcher (mismos modos que Android) ──
        SettingsSection(icon = AppIcons.Image, title = tr("config.launcher_bg.title")) {
            val bgMode by DesktopBackgrounds.mode.collectAsState()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    com.davidadrianrg.atril.core.media.LauncherBackdrop.BLUR to "config.launcher_bg.blur",
                    com.davidadrianrg.atril.core.media.LauncherBackdrop.SOLID to "config.launcher_bg.solid",
                    com.davidadrianrg.atril.core.media.LauncherBackdrop.FANART to "config.launcher_bg.fanart",
                ).forEach { (mode, label) ->
                    androidx.compose.material3.FilterChip(
                        selected = bgMode == mode,
                        onClick = { DesktopBackgrounds.setMode(mode) },
                        label = { Text(tr(label)) },
                    )
                }
            }
            Text(
                tr("config.launcher_bg.hint"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SettingsSection(icon = AppIcons.Star, title = tr("config.theme.title")) {
            val current by state.theme.collectAsState()
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                com.davidadrianrg.atril.core.theme.AppTheme.entries.forEach { t ->
                    FilterChip(
                        selected = current == t,
                        onClick = { state.setTheme(t) },
                        label = { Text(tr("config.theme.${t.id}"), style = MaterialTheme.typography.labelMedium) },
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                tr("config.theme.hint"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        }

        // Fuera de cualquier categoría: el QR se lanza desde RomM y este efecto debe
        // ejecutarse siempre, o el formulario manual reescribiría la config con la
        // URL/token anteriores.
        LaunchedEffect(qrState) {
            if (qrState is com.davidadrianrg.atril.core.auth.QrLoginState.Success) {
                // El token del QR ya está guardado: alinear los campos para que el formulario
                // manual no reescriba la config con la URL/token anteriores.
                serverUrl.value = state.config.serverUrl
                apiKey.value = state.config.apiKey
                hasCredentials = configHasCredentials()
            }
        }

        if (desktopCat == SettingsCategory.CONNECTION) {
        // ── Servidor ──
        SettingsSection(icon = AppIcons.CloudDownload, title = tr("settings.server.title")) {
            OutlinedTextField(
                serverUrl.value,
                { serverUrl.value = it },
                label = { Text(tr("settings.server.url")) },
                placeholder = { Text(tr("settings.server.url_placeholder")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                // Mismo aviso que en Android: HTTP funciona, pero la API key va en claro.
                supportingText = if (serverUrl.value.trim().startsWith("http://", ignoreCase = true)) {
                    { Text(tr("settings.server.http_warning")) }
                } else {
                    null
                },
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Ya conectado: "Conectar con QR" es secundaria (tonal); sin conexión es la acción principal.
                if (hasCredentials) {
                    FilledTonalButton(
                        onClick = { showQr = true; state.startQrLogin(serverUrl.value) },
                        enabled = serverUrl.value.isNotBlank(),
                    ) { Text(tr("romm.connect_qr")) }
                } else {
                    Button(
                        onClick = { showQr = true; state.startQrLogin(serverUrl.value) },
                        enabled = serverUrl.value.isNotBlank(),
                    ) { Text(tr("romm.connect_qr")) }
                }
                Spacer(Modifier.width(12.dp))
                if (hasCredentials) {
                    OutlinedButton(
                        onClick = { state.disconnect(); apiKey.value = ""; hasCredentials = false },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    ) { Text(tr("romm.disconnect")) }
                    Spacer(Modifier.width(12.dp))
                }
                if (connected) {
                    Icon(
                        AppIcons.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(tr("settings.server.connected"), color = MaterialTheme.colorScheme.secondary)
                }
            }
            Text(
                if (hasCredentials) tr("romm.disconnect_hint") else tr("romm.local_only_hint"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
            TextButton(onClick = { showManualToken = !showManualToken }) { Text(tr("romm.advanced_token")) }
            if (showManualToken) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                apiKey.value,
                { apiKey.value = it },
                label = { Text(tr("settings.server.api_key")) },
                singleLine = true,
                visualTransformation = if (showApiKey) {
                    androidx.compose.ui.text.input.VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(onClick = { showApiKey = !showApiKey }) {
                        Icon(
                            if (showApiKey) AppIcons.VisibilityOff else AppIcons.Visibility,
                            contentDescription = if (showApiKey) tr("settings.server.hide_api_key") else tr("common.show"),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    state.config.romsRoot = romsRoot.value
                    state.connect(serverUrl.value, apiKey.value)
                    hasCredentials = configHasCredentials()
                },
                enabled = serverUrl.value.isNotBlank() && apiKey.value.isNotBlank(),
            ) { Text(tr("settings.server.save_and_connect")) }
            }
        }
        }

        if (desktopCat == SettingsCategory.CONNECTION) {
        // ── Plataformas ──
        SettingsSection(icon = AppIcons.Storage, title = tr("settings.platforms.title")) {
            Text(
                tr("settings.platforms.description"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            FilledTonalButton(onClick = { state.navigate(Section.PLATFORMS) }) {
                Icon(AppIcons.Storage, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("settings.platforms.open"))
            }
        }
        }

        if (desktopCat == SettingsCategory.STORAGE) {
        // ── Directorio de ROMs ──
        SettingsSection(icon = AppIcons.Folder, title = tr("settings.roms.title")) {
            OutlinedTextField(
                romsRoot.value,
                { romsRoot.value = it },
                label = { Text(tr("common.roms_root_folder")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row {
                OutlinedButton(onClick = {
                    pickDirectory(tr("common.roms_root_folder"), romsRoot.value)?.let { romsRoot.value = it }
                }) {
                    Icon(AppIcons.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("common.select_folder"))
                }
                Spacer(Modifier.width(12.dp))
                Button(onClick = { state.config.romsRoot = romsRoot.value }) { Text(tr("common.save")) }
            }
            Text(
                tr("settings.roms.hint"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        }

        if (desktopCat == SettingsCategory.CONNECTION) {
        // ── Escanear biblioteca ──
        SettingsSection(icon = AppIcons.Search, title = tr("common.scan_library")) {
            Text(
                tr("settings.scan.description"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            val scanState by state.scanState.collectAsState()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = state::scanLibrary, enabled = connected && scanState !is DesktopAppState.ScanState.Running) {
                    if (scanState is DesktopAppState.ScanState.Running) {
                        CircularProgressIndicator(Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(tr("settings.scan.scan_now"))
                }
                Spacer(Modifier.width(12.dp))
                when (val s = scanState) {
                    is DesktopAppState.ScanState.Running -> Text(
                        s.status,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    is DesktopAppState.ScanState.Done -> Text(
                        s.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    // `connected` también es false con servidor guardado pero caído (o aún cargando):
                    // entonces no hay que pedir que se configure, sino que se conecte.
                    DesktopAppState.ScanState.Idle -> if (!connected) Text(
                        if (hasCredentials) tr("connection.required") else tr("settings.scan.needs_server"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        }

        if (desktopCat == SettingsCategory.LOCAL) {
        // ── Carátulas de juegos locales (SteamGridDB / ScreenScraper) ──
        SettingsSection(icon = AppIcons.Image, title = tr("config.localmeta.title")) {
            val saved = remember { DesktopConfig.scraperCredentials() }
            var draft by remember { mutableStateOf(saved) }
            var current by remember { mutableStateOf(saved) }
            var justSaved by remember { mutableStateOf(false) }
            Text(
                tr("config.localmeta.hint"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            @Composable
            fun field(label: String, value: String, secret: Boolean, onChange: (String) -> Unit) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { onChange(it); justSaved = false },
                    label = { Text(label) },
                    singleLine = true,
                    visualTransformation = if (secret) {
                        androidx.compose.ui.text.input.PasswordVisualTransformation()
                    } else {
                        androidx.compose.ui.text.input.VisualTransformation.None
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
            field(tr("config.localmeta.sgdb"), draft.steamGridDbKey, true) { draft = draft.copy(steamGridDbKey = it) }
            field(tr("config.localmeta.ss_user"), draft.ssUser, false) { draft = draft.copy(ssUser = it) }
            field(tr("config.localmeta.ss_pw"), draft.ssPassword, true) { draft = draft.copy(ssPassword = it) }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { DesktopConfig.saveScraperCredentials(draft); current = draft; justSaved = true },
                    enabled = draft != current,
                ) { Text(tr("config.localmeta.save")) }
                if (justSaved) {
                    Spacer(Modifier.width(12.dp))
                    Text(tr("config.localmeta.saved"), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        }

        if (desktopCat == SettingsCategory.DOWNLOADS) {
        // ── Media genérica al descargar ──
        SettingsSection(icon = AppIcons.Image, title = tr("media.download.title")) {
            var mediaOn by remember { mutableStateOf(state.config.mediaDownloadEnabled) }
            var mediaPath by remember { mutableStateOf(state.config.mediaDownloadPath) }
            val canUse = hasCredentials
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("media.download.toggle"), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        tr("media.download.hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = mediaOn && canUse,
                    enabled = canUse,
                    onCheckedChange = { mediaOn = it; state.config.mediaDownloadEnabled = it },
                )
            }
            if (canUse && mediaOn) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    mediaPath,
                    { mediaPath = it; state.config.mediaDownloadPath = it },
                    label = { Text(tr("media.download.path_label")) },
                    placeholder = {
                        Text(com.davidadrianrg.atril.core.media.GameMediaPaths.resolveRoot("", romsRoot.value))
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    tr("media.download.path_hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        // ── Descargas simultáneas ──
        val maxDowns by state.maxConcurrentDownloads.collectAsState()
        SettingsSection(icon = AppIcons.Download, title = tr("settings.downloads.title")) {
            Text(
                tr("settings.downloads.parallel", maxDowns),
                style = MaterialTheme.typography.bodyMedium,
            )
            Slider(
                value = maxDowns.toFloat(),
                onValueChange = { state.setMaxConcurrentDownloads(it.toInt()) },
                valueRange = 1f..5f,
                steps = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        }

        if (desktopCat == SettingsCategory.ADVANCED) {
        // ── ES-DE ──
        SettingsSection(icon = AppIcons.Image, title = tr("settings.esde.title")) {
            var esdeDir by remember { mutableStateOf(state.config.esdeDataDir) }
            var esdeOn by remember { mutableStateOf(state.config.esdeExportEnabled) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("settings.esde.use"), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        tr("settings.esde.use_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(checked = esdeOn, onCheckedChange = { esdeOn = it; state.config.esdeExportEnabled = it })
            }
            if (esdeOn) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                esdeDir,
                { esdeDir = it },
                label = { Text(tr("common.esde_data_folder")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row {
                OutlinedButton(onClick = {
                    pickDirectory(tr("common.esde_data_folder"), esdeDir)?.let { esdeDir = it }
                }) {
                    Icon(AppIcons.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("common.select_folder"))
                }
                Spacer(Modifier.width(12.dp))
                val esdeRunning by state.esdeRunning.collectAsState()
                Button(
                    onClick = {
                        state.config.esdeDataDir = esdeDir
                        state.exportEsde()
                    },
                    enabled = !esdeRunning,
                ) {
                    if (esdeRunning) {
                        CircularProgressIndicator(Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(tr("settings.esde.export"))
                }
            }
            val esdeStatus by state.esdeStatus.collectAsState()
            esdeStatus?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                tr("settings.esde.hint"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            }
        }
        }

        if (desktopCat == SettingsCategory.SYNC) {
        // ── Saves y conflictos ──
        SettingsSection(icon = AppIcons.Sync, title = tr("common.save_sync")) {
            val saveSyncOn by state.saveSyncEnabled.collectAsState()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("window.tray.sync_saves"), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        tr("android.config.sync_saves_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(checked = saveSyncOn, onCheckedChange = { state.setSaveSyncEnabled(it) })
            }
            if (saveSyncOn) {
            Spacer(Modifier.height(12.dp))
            Text(
                tr("settings.saves.conflict_policy_prompt"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            val policy by state.conflictPolicy.collectAsState()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.davidadrianrg.atril.core.sync.ConflictPolicy.entries.forEach { p ->
                    FilterChip(
                        selected = policy == p,
                        onClick = { state.setConflictPolicy(p) },
                        label = { Text(p.displayName) },
                    )
                }
            }
            Text(
                tr("settings.saves.backup_hint"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            }

            // ── Copias de save (retención) ──
            SettingsSection(icon = AppIcons.Sync, title = tr("settings.saves.backups_title")) {
                Text(
                    tr("settings.saves.backups_hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5 to "5", 10 to "10", 15 to "15", 0 to "∞").forEach { (n, label) ->
                        FilterChip(
                            selected = DesktopConfig.saveBackupKeep == n,
                            onClick = { state.setSaveBackupKeep(n) },
                            label = { Text(label) },
                        )
                    }
                }
            }

            // ── Historial de sync ──
            val history by state.history.collectAsState()
            SettingsSection(icon = AppIcons.Sync, title = tr("sync.history.title")) {
                if (history.isEmpty()) {
                    Text(
                        tr("sync.history.empty"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    history.take(10).forEach { entry ->
                        val date = java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.US)
                            .format(java.util.Date(entry.timestamp))
                        Text(
                            "[$date] ↑${entry.uploaded} ↓${entry.downloaded} ⚔${entry.conflicts} ✕${entry.failed}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    TextButton(onClick = state::clearHistory) { Text(tr("sync.history.clear")) }
                }
            }

            // ── Saves de juegos locales (WebDAV) ──
            SettingsSection(icon = AppIcons.Sync, title = tr("config.webdav.title")) {
                val webdavScope = rememberCoroutineScope()
                Text(
                    tr("config.webdav.hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                var url by remember { mutableStateOf(DesktopConfig.webdavUrl) }
                var user by remember { mutableStateOf(DesktopConfig.webdavUser) }
                var pass by remember { mutableStateOf(DesktopConfig.webdavPass) }
                var testing by remember { mutableStateOf(false) }
                var result by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(tr("config.webdav.url")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = user,
                    onValueChange = { user = it },
                    label = { Text(tr("config.webdav.user")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text(tr("config.webdav.pass")) },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        enabled = !testing && url.isNotBlank(),
                        onClick = {
                            testing = true
                            result = null
                            webdavScope.launch {
                                val outcome = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    runCatching {
                                        com.davidadrianrg.atril.core.sync.webdav.WebDavClient(url, user, pass)
                                            .testConnection().getOrThrow()
                                    }
                                }
                                testing = false
                                result = if (outcome.isSuccess) true to "OK" else false to (outcome.exceptionOrNull()?.message ?: "")
                                if (outcome.isSuccess) {
                                    DesktopConfig.webdavUrl = url
                                    DesktopConfig.webdavUser = user
                                    DesktopConfig.webdavPass = pass
                                    DesktopConfig.webdavEnabled = true
                                }
                            }
                        },
                    ) {
                        if (testing) CircularProgressIndicator(Modifier.height(14.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(tr("config.webdav.test"))
                    }
                    Switch(
                        checked = DesktopConfig.webdavEnabled,
                        onCheckedChange = { DesktopConfig.webdavEnabled = it },
                    )
                    Text(tr("common.enabled"), style = MaterialTheme.typography.bodyMedium)
                }
                result?.let { (ok, msg) ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (ok) tr("config.webdav.test_ok") else tr("config.webdav.test_error", msg),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = state::syncLocalSavesNow) { Text(tr("saves.webdav.sync_now")) }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        DesktopConfig.webdavLastSync.ifBlank { tr("saves.webdav.never") },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        }

        if (desktopCat == SettingsCategory.ADVANCED) {
        // ── Sistema ──
        SettingsSection(icon = AppIcons.Gamepad, title = tr("settings.system.title")) {
            var closeToTray by remember { mutableStateOf(DesktopConfig.closeToTray) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("settings.system.close_to_tray"), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        tr("settings.system.close_to_tray_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = closeToTray, onCheckedChange = {
                    closeToTray = it
                    DesktopConfig.closeToTray = it
                })
            }
        }

        // ── Copia de seguridad (mismo formato que Android) ──
        SettingsSection(icon = AppIcons.Folder, title = tr("backup.title")) {
            val backupScope = rememberCoroutineScope()
            var includeSecrets by remember { mutableStateOf(false) }
            var backupStatus by remember { mutableStateOf<String?>(null) }
            val backup = remember {
                DesktopSettingsBackup(playStats = state.playStats, localGames = state.localGames, onServerChanged = {
                    serverUrl.value = DesktopConfig.serverUrl
                    apiKey.value = DesktopConfig.apiKey
                    hasCredentials = configHasCredentials()
                    if (hasCredentials) state.connect(DesktopConfig.serverUrl, DesktopConfig.apiKey, silent = true)
                })
            }
            Text(
                tr("backup.hint_desktop"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("backup.include_secrets"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(checked = includeSecrets, onCheckedChange = { includeSecrets = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    backupScope.launch {
                        val file = pickBackupFile(save = true) ?: return@launch
                        val written = withContext(Dispatchers.IO) {
                            runCatching { file.writeText(backup.export(includeSecrets)) }.isSuccess
                        }
                        backupStatus = tr(if (written) "backup.exported" else "backup.export_failed")
                    }
                }) { Text(tr("backup.export")) }
                OutlinedButton(onClick = {
                    backupScope.launch {
                        val file = pickBackupFile(save = false) ?: return@launch
                        val result = withContext(Dispatchers.IO) {
                            runCatching { backup.import(file.readText()) }.getOrDefault(DesktopBackupResult.INVALID)
                        }
                        if (result == DesktopBackupResult.OK) {
                            // Tema e idioma se aplican al momento, como al elegirlos a mano.
                            state.setTheme(com.davidadrianrg.atril.core.theme.AppTheme.fromId(DesktopConfig.themeId))
                            state.setLanguage(DesktopConfig.languageTag)
                            DesktopBackgrounds.reload()
                        }
                        backupStatus = tr(
                            when (result) {
                                DesktopBackupResult.OK -> "backup.imported"
                                DesktopBackupResult.UNSUPPORTED_VERSION -> "backup.import_unsupported"
                                DesktopBackupResult.INVALID -> "backup.import_failed"
                            },
                        )
                    }
                }) { Text(tr("backup.import")) }
            }
            backupStatus?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
        }

        if (desktopCat == SettingsCategory.ABOUT) {
        // ── Reporte de problema ──
        SettingsSection(icon = AppIcons.Info, title = tr("report.open")) {
            OutlinedButton(onClick = { showReport = true }, modifier = Modifier.fillMaxWidth()) {
                Text(tr("report.send"))
            }
        }

        // ── Controles (mando / teclado) ──
        SettingsSection(icon = AppIcons.Gamepad, title = tr("controls.title")) {
            listOf("controls.dpad", "controls.select", "controls.details", "controls.search", "controls.favorite", "controls.shoulders", "controls.back", "controls.menu").forEach { k ->
                Text(tr(k), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp))
            }
            Text(
                tr("controls.note"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        // ── Actualizaciones ──
        SettingsSection(icon = AppIcons.Refresh, title = tr("settings.updates.title")) {
            val updState by state.updateState.collectAsState()
            val upd = updState
            Text(
                tr("android.config.installed_version", DesktopConfig.appVersion),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.FilledTonalButton(onClick = state::checkUpdate, enabled = !upd.checking && !upd.downloading) {
                    if (upd.checking) {
                        CircularProgressIndicator(Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(tr("settings.updates.check"))
                }
                if (upd.info?.available == true && upd.info.downloadUrl != null && !upd.installed) {
                    Spacer(Modifier.width(10.dp))
                    Button(onClick = state::installUpdate, enabled = !upd.downloading) {
                        if (upd.downloading) {
                            CircularProgressIndicator(Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            if (upd.downloading) {
                                tr("common.downloading")
                            } else {
                                tr("settings.updates.download_install", upd.info.latestVersion)
                            },
                        )
                    }
                }
                if (upd.restartAvailable) {
                    Spacer(Modifier.width(10.dp))
                    Button(onClick = state::restartApp) { Text(tr("settings.updates.restart_now")) }
                }
            }
            if (upd.downloading && upd.totalBytes > 0) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (upd.downloadedBytes.toFloat() / upd.totalBytes).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "${formatBytes(upd.downloadedBytes)} / ${formatBytes(upd.totalBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (upd.info?.available == true && !upd.downloading) {
                Spacer(Modifier.height(6.dp))
                Text(
                    tr("settings.updates.available", upd.info.latestVersion, upd.info.currentVersion),
                    style = MaterialTheme.typography.bodySmall,
                )
                // Changelog del release (cuerpo tal cual de GitHub)
                if (upd.info.releaseNotes.isNotBlank()) {
                    var showNotes by remember { mutableStateOf(false) }
                    TextButton(onClick = { showNotes = !showNotes }) {
                        Text(if (showNotes) tr("settings.updates.hide_notes") else tr("settings.updates.show_notes"))
                    }
                    if (showNotes) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                upd.info.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .padding(12.dp)
                                    .heightIn(max = 260.dp)
                                    .verticalScroll(rememberScrollState()),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = state::skipUpdateVersion) { Text(tr("settings.updates.skip_version")) }
            }
            if (upd.info?.available == true && upd.info.latestVersion == state.config.skippedVersion) {
                TextButton(onClick = state::recheckSkippedUpdate) { Text(tr("settings.updates.recheck")) }
            }
            upd.message?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // ── Acerca de ──
        SettingsSection(icon = AppIcons.Info, title = tr("settings.about.title")) {
            Text(
                tr("settings.about.version", DesktopConfig.appVersion),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                tr("settings.about.shortcuts"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        }
    }
}

@Composable
private fun SettingsCategoryBar(selected: SettingsCategory, onSelect: (SettingsCategory) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SettingsCategory.entries.forEach { c ->
            androidx.compose.material3.FilterChip(
                selected = c == selected,
                onClick = { onSelect(c) },
                label = { Text(tr(c.labelKey)) },
            )
        }
    }
}


/** Esqueleto de carga de la Biblioteca: tarjetas que "respiran" con el mismo tamaño/hueco que la rejilla real. */
@Composable
private fun LibrarySkeleton(ratio: Float, modifier: Modifier = Modifier) {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "skeleton")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(900),
            androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "skeletonAlpha",
    )
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        userScrollEnabled = false,
        modifier = modifier.semantics { contentDescription = tr("library.loading") },
    ) {
        items(60) {
            Box(
                Modifier
                    .aspectRatio(ratio)
                    .graphicsLayer { alpha = pulse }
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            )
        }
    }
}

/** Proporción única (ancho/alto) de las tarjetas de la rejilla de Biblioteca; igual que Android. */
private const val UNIFORM_CARD_RATIO = 0.75f

/** Home de ajustes del escritorio: rejilla de categorías por bloques. */
@Composable
private fun DesktopSettingsHome(search: String, onOpen: (SettingsCategory) -> Unit) {
    val groups = listOf(
        "settings.home.group.data" to listOf(SettingsCategory.CONNECTION, SettingsCategory.STORAGE, SettingsCategory.DOWNLOADS, SettingsCategory.SYNC),
        "settings.home.group.look" to listOf(SettingsCategory.APPEARANCE, SettingsCategory.LOCAL),
        "settings.home.group.system" to listOf(SettingsCategory.ADVANCED, SettingsCategory.ABOUT),
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        groups.forEach { (groupKey, cats) ->
            val visible = cats.filter { desktopCatMatches(it, search) }
            if (visible.isEmpty()) return@forEach
            Text(
                tr(groupKey),
                style = MaterialTheme.typography.labelLarge,
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )
            visible.chunked(3).forEach { rowCats ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowCats.forEach { cat ->
                        DesktopCategoryCard(cat, Modifier.weight(1f)) { onOpen(cat) }
                    }
                    repeat(3 - rowCats.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (groups.all { (_, cats) -> cats.none { desktopCatMatches(it, search) } }) {
            Text(
                tr("settings.search.no_results"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
private fun DesktopCategoryCard(category: SettingsCategory, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier
            .heightIn(min = 92.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = when (category) {
                SettingsCategory.CONNECTION -> AppIcons.CloudDownload
                SettingsCategory.STORAGE -> AppIcons.Folder
                SettingsCategory.APPEARANCE -> AppIcons.Image
                SettingsCategory.LOCAL -> AppIcons.Gamepad
                SettingsCategory.DOWNLOADS -> AppIcons.Download
                SettingsCategory.SYNC -> AppIcons.Sync
                SettingsCategory.ADVANCED -> AppIcons.Settings
                SettingsCategory.ABOUT -> AppIcons.Info
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(tr(category.labelKey), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                tr(desktopCatDescKey(category)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }
    }
}

private fun desktopCatDescKey(category: SettingsCategory): String = when (category) {
    SettingsCategory.CONNECTION -> "settings.cat.connection.desc"
    SettingsCategory.STORAGE -> "settings.cat.storage.desc"
    SettingsCategory.APPEARANCE -> "settings.cat.appearance.desc"
    SettingsCategory.LOCAL -> "settings.cat.local.desc"
    SettingsCategory.DOWNLOADS -> "settings.cat.downloads.desc"
    SettingsCategory.SYNC -> "settings.cat.sync.desc"
    SettingsCategory.ADVANCED -> "settings.cat.advanced.desc"
    SettingsCategory.ABOUT -> "settings.cat.about.desc"
}

private fun desktopCatKeywords(category: SettingsCategory): List<String> = when (category) {
    SettingsCategory.CONNECTION -> listOf("romm", "servidor", "server", "qr", "conexion", "connection")
    SettingsCategory.STORAGE -> listOf("almacenamiento", "storage", "roms", "carpeta", "folder")
    SettingsCategory.APPEARANCE -> listOf("apariencia", "appearance", "tema", "theme", "fondo", "idioma", "language", "mando")
    SettingsCategory.LOCAL -> listOf("local", "juegos", "metadatos", "metadata")
    SettingsCategory.DOWNLOADS -> listOf("descargas", "downloads", "cola", "queue", "media")
    SettingsCategory.SYNC -> listOf("sync", "saves", "guardados", "conflictos", "backups", "copias")
    SettingsCategory.ADVANCED -> listOf("avanzado", "advanced", "es-de", "backup", "reportes", "reports")
    SettingsCategory.ABOUT -> listOf("acerca", "about", "version", "actualizaciones", "updates")
}

private fun desktopCatMatches(category: SettingsCategory, query: String): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    return tr(category.labelKey).contains(q, ignoreCase = true) ||
        tr(desktopCatDescKey(category)).contains(q, ignoreCase = true) ||
        desktopCatKeywords(category).any { it.contains(q, ignoreCase = true) } ||
        category.name.contains(q, ignoreCase = true)
}

/** Un bloque es visible si el buscador de ajustes está vacío o su categoría coincide. */
private fun desktopCatVisible(category: SettingsCategory, query: String): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    return tr(category.labelKey).contains(q, ignoreCase = true) ||
        category.name.contains(q, ignoreCase = true)
}
