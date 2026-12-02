package com.davidadrianrg.atril.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PhotoSizeSelectLarge
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable as androidClickable
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.OutlinedButton
import com.davidadrianrg.atril.ui.input.dpadIme
import com.davidadrianrg.atril.ui.components.Panel
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.clickable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.davidadrianrg.atril.RomMSyncApplication
import com.davidadrianrg.atril.core.i18n.tr
import com.davidadrianrg.atril.core.launch.EmulatorCatalog
import com.davidadrianrg.atril.core.launch.LaunchPlatforms
import com.davidadrianrg.atril.core.sync.platform.SaveHandlerRegistry
import com.davidadrianrg.atril.core.launch.RetroArchCores
import com.davidadrianrg.atril.data.local.ServerConfig
import com.davidadrianrg.atril.data.repository.LauncherDisplayMode
import com.davidadrianrg.atril.domain.model.Rom
import com.davidadrianrg.atril.launch.EmulatorOption
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Controles del launcher para la hoja de detalle (compartidos por Jugar y
 * Biblioteca): Jugar, Carta / Medio físico, estado de la caché y emulador.
 */
internal data class LauncherDetailControls(
    val platformLabel: String,
    val onPlay: (() -> Unit)?,
    val launchable: Boolean,
    val displayMode: LauncherDisplayMode,
    val onDisplayModeChange: (LauncherDisplayMode) -> Unit,
    val hasRemotePhysicalMedia: Boolean,
    val physicalMediaCached: Boolean,
    val physicalMediaDownloading: Boolean,
    val onDownloadPhysicalMedia: () -> Unit,
    /** Progreso/resultado del scrapeo pedido a RomM (null = no pedido). */
    val scrape: ScrapeUi?,
    val onRequestScrape: () -> Unit,
    val emulatorOptions: List<EmulatorOption>,
    /** Override de la plataforma; null = automático. */
    val selectedEmulatorId: String?,
    val automaticEmulatorName: String?,
    val onEmulatorChange: (String?) -> Unit,
    /** true si el emulador efectivo es RetroArch (muestra el selector de core). */
    val showRetroArchCore: Boolean,
    val retroArchCoreAlternatives: List<String>,
    /** Core por defecto de la plataforma (para la etiqueta Automático). */
    val retroArchDefaultCore: String?,
    /** Core elegido; null = automático. */
    val selectedRetroArchCore: String?,
    val onRetroArchCoreChange: (String?) -> Unit,
    /** Paquete de la app Android vinculada a este juego de RomM (null = ninguna). */
    val linkedApp: String?,
    val onLinkApp: (String) -> Unit,
    val onUnlinkApp: () -> Unit,
    /** Abre el selector de media para elegir el fondo del juego. */
    val onPickBackground: () -> Unit,
    /** Carátula personalizada; null = usar la de RomM. */
    val coverOverride: String?,
    val onPickCoverMedia: () -> Unit,
    val onPickCoverFile: () -> Unit,
    val onClearCover: () -> Unit,
    /** Carpeta o fichero de saves del juego (por defecto: la de la plataforma). */
    val savesPathOverride: String?,
    val platformSavesPath: String,
    val onSavesPathOverrideChange: (String?) -> Unit,
)

/** Estado de una petición de scrapeo de medio físico a RomM. */
internal sealed interface ScrapeUi {
    data class Running(val text: String) : ScrapeUi
    data class Finished(val text: String, val found: Boolean) : ScrapeUi
}

/**
 * Construye [LauncherDetailControls] para [rom] leyendo directamente del
 * contenedor (Room + DataStore), así el launcher y la Biblioteca ven siempre
 * el mismo estado.
 */
@android.annotation.SuppressLint("ProduceStateDoesNotAssignValue")
@Composable
internal fun rememberLauncherDetailControls(
    rom: Rom,
    platformLabel: String,
    platformEmulatorId: String?,
    launchable: Boolean,
    onPlay: (() -> Unit)?,
): LauncherDetailControls {
    val context = LocalContext.current
    val container = (context.applicationContext as RomMSyncApplication).container
    val repo = container.physicalMediaRepository
    val presentation by repo.observe().collectAsState(initial = emptyMap())
    val downloading by repo.downloading.collectAsState()
    val defaultMode by container.settingsRepository.launcherDefaultDisplay.collectAsState(initial = "card")
    val overrides by container.settingsRepository.launchEmulatorOverrides.collectAsState(initial = emptyMap())
    val settings by container.settingsRepository.settings.collectAsState(initial = ServerConfig("", "", "", 2))
    val platformKey = LaunchPlatforms.canonical(rom.platformSlug)
    val override = overrides[platformKey]

    val row = presentation[rom.id]
    val cached = row?.physicalMediaPath?.let { File(it).isFile } == true
    val mode = LauncherDisplayMode.fromId(row?.displayMode)
        ?: LauncherDisplayMode.fromId(defaultMode)
        ?: LauncherDisplayMode.CARD

    val options by produceState(emptyList<EmulatorOption>(), rom.platformSlug) {
        value = withContext(Dispatchers.IO) { container.emulatorLauncher.options(rom.platformSlug) }
    }
    val automaticName by produceState<String?>(null, rom.platformSlug, platformEmulatorId, options) {
        value = withContext(Dispatchers.IO) {
            container.emulatorLauncher.currentFamily(rom.platformSlug, null, platformEmulatorId)?.displayName
        }
    }
    val effectiveFamilyId by produceState<String?>(null, rom.platformSlug, platformEmulatorId, options, override) {
        value = withContext(Dispatchers.IO) {
            container.emulatorLauncher.currentFamily(rom.platformSlug, override, platformEmulatorId)?.id
        }
    }
    val retroArchCore by container.settingsRepository.retroArchCore(platformKey)
        .collectAsState(initial = null)
    var linkedApp by remember(rom.id) {
        mutableStateOf(container.settingsRepository.getInstalledLinksBlocking()[rom.id.toString()])
    }
    var backgroundPick by remember { mutableStateOf(false) }
    val pickerCreds by container.settingsRepository.scraperCredentials
        .collectAsState(initial = com.davidadrianrg.atril.core.localgames.ScraperCredentials())
    val scope = rememberCoroutineScope()
    var coverMediaPick by remember { mutableStateOf(false) }
    val customCovers by container.coverOverrides.covers.collectAsState()
    val coverOverride = customCovers[rom.id]
    // Copia/descarga en IO (validada y con tope de tamaño); si falla, se avisa.
    fun applyCover(action: () -> Boolean) {
        scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching(action).getOrDefault(false) }
            if (!ok) {
                android.widget.Toast.makeText(context, tr("launcher.cover.failed"), android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
    val coverFilePick = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            applyCover {
                val input = context.contentResolver.openInputStream(uri) ?: return@applyCover false
                container.coverOverrides.setFromStream(rom.id, input)
            }
        }
    }
    var scrape by remember(rom.id) { mutableStateOf<ScrapeUi?>(null) }
    // URL conseguida tras un scrapeo: la lista de roms en memoria no se refresca sola.
    var scrapedUrl by remember(rom.id) { mutableStateOf<String?>(null) }
    val remoteUrl = rom.physicalMediaUrl ?: scrapedUrl

    // ── Saves: carpeta/fichero del juego (default = ruta de la plataforma) ──
    val savesState by produceState<Pair<String?, String>>(null to "", rom.id, rom.platformSlug) {
        val entity = withContext(Dispatchers.IO) {
            container.database.romDao().getDownloadedRom(rom.id)
        }
        val platform = withContext(Dispatchers.IO) {
            container.database.platformDao().getAllPlatformsBlocking().firstOrNull { it.slug == rom.platformSlug }
        }
        val defaultPath = platform?.savesPathOverride?.takeIf { it.isNotBlank() }
            ?: SaveHandlerRegistry.getDefaultSavesPath(
                emulatorId = platform?.emulatorId
                    ?: SaveHandlerRegistry.getDefaultEmulator(rom.platformSlug).id,
                platformSlug = rom.platformSlug,
                retroArchBase = container.settingsRepository.getRetroArchBasePathBlocking(),
            )
        value = (entity?.savesPathOverride) to defaultPath
    }
    var savesOverride by remember(rom.id) { mutableStateOf<String?>(null) }
    val savesPathOverride = savesOverride ?: savesState.first
    val platformSavesPath = savesState.second

    return LauncherDetailControls(
        platformLabel = platformLabel,
        onPlay = onPlay,
        launchable = launchable,
        displayMode = mode,
        onDisplayModeChange = { repo.updateDisplayMode(listOf(rom.id), it) },
        hasRemotePhysicalMedia = remoteUrl != null,
        physicalMediaCached = cached,
        physicalMediaDownloading = rom.id in downloading,
        onDownloadPhysicalMedia = {
            val url = remoteUrl
            if (url == null) {
                Toast.makeText(context, tr("launcher.physical.none"), Toast.LENGTH_LONG).show()
            } else {
                val appContext = context.applicationContext
                repo.enqueueDownload(rom.id, url, settings.apiKey) { result ->
                    val msg = result.fold(
                        onSuccess = { tr("launcher.physical.downloaded") },
                        onFailure = { tr("launcher.physical.download_failed", it.message ?: "") },
                    )
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        Toast.makeText(appContext, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        },
        scrape = scrape,
        onRequestScrape = {
            if (scrape !is ScrapeUi.Running) {
                scrape = ScrapeUi.Running(tr("scrape.queued"))
                // La pantalla Play puede abrirse sin que ningún ViewModel haya
                // configurado ya el cliente de RomM; es idempotente.
                container.configureApi(settings.serverUrl, settings.apiKey)
                scope.launch {
                    val outcome = container.romRepository.requestPhysicalScrape(rom.id) { st ->
                        scrape = ScrapeUi.Running(
                            com.davidadrianrg.atril.core.scrape.PhysicalMediaScrape.describeProgress(st),
                        )
                    }
                    if (outcome is com.davidadrianrg.atril.core.scrape.PhysicalMediaScrape.Outcome.Found) {
                        scrapedUrl = com.davidadrianrg.atril.core.library.PhysicalMedia
                            .resourceUrl(container.romRepository.getServerUrl(), outcome.rom.physicalMediaPath)
                    }
                    scrape = ScrapeUi.Finished(
                        com.davidadrianrg.atril.core.scrape.PhysicalMediaScrape.describe(outcome),
                        found = outcome is com.davidadrianrg.atril.core.scrape.PhysicalMediaScrape.Outcome.Found,
                    )
                }
            }
        },
        emulatorOptions = options,
        selectedEmulatorId = override,
        automaticEmulatorName = automaticName,
        onEmulatorChange = { id ->
            scope.launch { container.settingsRepository.setLaunchEmulatorOverride(platformKey, id) }
        },
        showRetroArchCore = effectiveFamilyId == EmulatorCatalog.Family.RETROARCH.id,
        retroArchCoreAlternatives = RetroArchCores.alternativesFor(platformKey),
        retroArchDefaultCore = RetroArchCores.coreFor(platformKey),
        selectedRetroArchCore = retroArchCore,
        onRetroArchCoreChange = { core ->
            scope.launch { container.settingsRepository.setRetroArchCore(platformKey, core) }
        },
        linkedApp = linkedApp,
        onPickBackground = { backgroundPick = true },
        coverOverride = coverOverride,
        onPickCoverMedia = { coverMediaPick = true },
        savesPathOverride = savesPathOverride,
        platformSavesPath = platformSavesPath,
        onSavesPathOverrideChange = { path ->
            savesOverride = path
            scope.launch {
                container.romRepository.updateRomSavesPathOverride(rom.id, path)
            }
        },
        onPickCoverFile = { coverFilePick.launch("image/*") },
        onClearCover = { applyCover { container.coverOverrides.clear(rom.id); true } },
        onLinkApp = { pkg ->
            scope.launch { container.settingsRepository.setInstalledLink(rom.id, pkg) }
            linkedApp = pkg
        },
        onUnlinkApp = {
            scope.launch { container.settingsRepository.setInstalledLink(rom.id, null) }
            linkedApp = null
        },
    ).also {
        if (backgroundPick) {
            com.davidadrianrg.atril.ui.components.MediaPickerDialog(
                title = rom.name,
                platformSlug = rom.platformSlug,
                creds = pickerCreds,
                kinds = setOf("background"),
                onSelect = { candidate ->
                    backgroundPick = false
                    scope.launch {
                        val saved = com.davidadrianrg.atril.data.media.MediaCache.save(
                            context, candidate.url, "game_backgrounds", "${rom.id}.jpg",
                        )
                        if (saved != null) container.settingsRepository.setGameBackground(rom.id, saved)
                    }
                },
                onDismiss = { backgroundPick = false },
            )
        }
        if (coverMediaPick) {
            com.davidadrianrg.atril.ui.components.MediaPickerDialog(
                title = rom.name,
                platformSlug = rom.platformSlug,
                creds = pickerCreds,
                kinds = setOf("cover"),
                onSelect = { candidate ->
                    coverMediaPick = false
                    applyCover { container.coverOverrides.setFromUrl(rom.id, candidate.url) }
                },
                onDismiss = { coverMediaPick = false },
            )
        }
    }
}

/** Sección del detalle con los controles del launcher. */
@Composable
internal fun LauncherControlsSection(controls: LauncherDetailControls) {
    var showSavesDialog by remember { mutableStateOf(false) }
    var showCoverDialog by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        controls.onPlay?.let { onPlay ->
            Button(
                onClick = onPlay,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(tr("launcher.play"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (!controls.launchable) {
                Text(
                    tr("launcher.not_launchable"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // ═══ MEDIA ═══
        GroupLabel(tr("launcher.group.media"))
        Panel {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                // Presentación (cover/cartucho)
                LauncherOptionRow(
                    icon = Icons.Outlined.Image,
                    title = tr("launcher.display.title"),
                    value = when (controls.displayMode) {
                        LauncherDisplayMode.CARD -> tr("launcher.display.card")
                        LauncherDisplayMode.PHYSICAL -> tr("launcher.display.physical")
                    },
                    onClick = {
                        controls.onDisplayModeChange(
                            if (controls.displayMode == LauncherDisplayMode.CARD) LauncherDisplayMode.PHYSICAL else LauncherDisplayMode.CARD,
                        )
                    },
                )
                // Medio físico (estado + descarga)
                LauncherOptionRow(
                    icon = Icons.Outlined.Inventory2,
                    title = tr("launcher.physical.title"),
                    sub = when {
                        controls.physicalMediaCached -> tr("launcher.physical.cached")
                        controls.hasRemotePhysicalMedia && controls.displayMode == LauncherDisplayMode.PHYSICAL ->
                            tr("launcher.physical.needs_download")
                        controls.hasRemotePhysicalMedia -> tr("launcher.physical.available")
                        else -> tr("launcher.physical.none")
                    },
                    value = if (controls.hasRemotePhysicalMedia) {
                        if (controls.physicalMediaDownloading) tr("launcher.physical.downloading")
                        else tr("launcher.physical.download")
                    } else "",
                    enabled = controls.hasRemotePhysicalMedia && !controls.physicalMediaDownloading,
                    onClick = controls.onDownloadPhysicalMedia,
                )
                // Carátula personalizada
                LauncherOptionRow(
                    icon = Icons.Outlined.PhotoSizeSelectLarge,
                    title = tr("launcher.cover.title"),
                    value = if (controls.coverOverride != null) tr("launcher.cover.custom") else "",
                    onClick = { showCoverDialog = true },
                )
                // Fondo
                LauncherOptionRow(
                    icon = Icons.Outlined.Wallpaper,
                    title = tr("launcher.media.background"),
                    onClick = controls.onPickBackground,
                )
                // Buscar media
                val scrapeUi = controls.scrape
                val scrapeRunning = scrapeUi is ScrapeUi.Running
                LauncherOptionRow(
                    icon = Icons.Outlined.Search,
                    title = if (scrapeUi is ScrapeUi.Finished && !scrapeUi.found) tr("scrape.retry") else tr("scrape.action"),
                    sub = when (scrapeUi) {
                        is ScrapeUi.Running -> scrapeUi.text
                        is ScrapeUi.Finished -> scrapeUi.text
                        null -> tr("scrape.explain")
                    },
                    value = if (scrapeRunning) tr("common.working") else "",
                    enabled = !scrapeRunning,
                    onClick = controls.onRequestScrape,
                )
            }
        }

        // ═══ SAVES ═══
        if (controls.launchable) {
            GroupLabel(tr("launcher.group.saves"))
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    LauncherOptionRow(
                        icon = Icons.Outlined.Save,
                        title = tr("launcher.saves.path"),
                        sub = if (controls.savesPathOverride?.isNotBlank() == true) tr("android.library.saves_path_custom")
                        else tr("android.library.saves_path_inherited"),
                        value = controls.savesPathOverride?.takeIf { it.isNotBlank() } ?: controls.platformSavesPath,
                        onClick = { showSavesDialog = true },
                    )
                }
            }
        }

        // ═══ EMULADOR ═══
        GroupLabel(tr("launcher.group.emulator"))
        Panel {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                EmulatorPicker(controls)
                if (controls.showRetroArchCore) RetroArchCorePicker(controls)
            }
        }

        // ═══ APP ANDROID ═══
        Panel {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                AppLinkSection(controls)
            }
        }

        if (showSavesDialog) {
            SavesPathDialog(
                controls = controls,
                onDismiss = { showSavesDialog = false },
            )
        }
        if (showCoverDialog) {
            CoverSourceDialog(
                controls = controls,
                onDismiss = { showCoverDialog = false },
            )
        }
    }
}

/** Etiqueta de grupo en versalitas con acento (mockup "Game Options"). */
@Composable
internal fun GroupLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        letterSpacing = 2.sp,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
        modifier = Modifier.padding(start = 4.dp, top = 2.dp),
    )
}

/** Fila de opción: icono ámbar + título (+sub) + valor a la derecha. */
@Composable
internal fun LauncherOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    sub: String? = null,
    value: String = "",
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .androidClickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                .padding(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            sub?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        value.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.width(8.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(4.dp))
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Diálogo: ruta de saves (campo + picker + guardar/reset). */
@Composable
private fun SavesPathDialog(
    controls: LauncherDetailControls,
    onDismiss: () -> Unit,
) {
    var draft by remember(controls.savesPathOverride) {
        mutableStateOf(controls.savesPathOverride?.takeIf { it.isNotBlank() } ?: controls.platformSavesPath)
    }
    var showPicker by remember { mutableStateOf(false) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("launcher.saves.title")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().dpadIme(),
                    label = { Text(tr("launcher.saves.path")) },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showPicker = true }) { Text(tr("onboarding.storage.pick")) }
                    TextButton(onClick = { draft = controls.platformSavesPath }) { Text(tr("launcher.saves.reset")) }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                controls.onSavesPathOverrideChange(draft.trim().ifBlank { null })
                onDismiss()
            }) { Text(tr("common.save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("common.cancel")) } },
    )
    if (showPicker) {
        com.davidadrianrg.atril.ui.components.FolderPickerDialog(
            initialPath = draft.ifBlank { controls.platformSavesPath },
            onDismiss = { showPicker = false },
            onSelect = { path ->
                draft = path
                showPicker = false
                controls.onSavesPathOverrideChange(path)
            },
            selectFiles = true,
        )
    }
}

/** Diálogo: fuente de carátula (fichero, buscar o quitar). */
@Composable
private fun CoverSourceDialog(
    controls: LauncherDetailControls,
    onDismiss: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("launcher.cover.title")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = controls.onPickCoverFile, modifier = Modifier.fillMaxWidth()) {
                    Text(tr("launcher.cover.pick"))
                }
                OutlinedButton(onClick = controls.onPickCoverMedia, modifier = Modifier.fillMaxWidth()) {
                    Text(tr("launcher.cover.search"))
                }
                if (controls.coverOverride != null) {
                    TextButton(onClick = {
                        controls.onClearCover()
                        onDismiss()
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("launcher.cover.clear"))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("common.cancel")) } },
    )
}


/** Vincula el juego con la app Android instalada (para juegos descargados de RomM). */
@Composable
private fun AppLinkSection(controls: LauncherDetailControls) {
    var picking by remember { mutableStateOf(false) }
    Text(
        tr("launcher.link.title"),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
    )
    val linked = controls.linkedApp
    if (linked != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                linked,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TextButton(onClick = controls.onUnlinkApp) { Text(tr("launcher.link.unlink")) }
        }
        Text(
            tr("launcher.link.hint"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth()) {
            Text(tr("launcher.link.link"))
        }
    }
    Spacer(Modifier.height(4.dp))
    OutlinedButton(onClick = controls.onPickBackground, modifier = Modifier.fillMaxWidth()) {
        Text(tr("launcher.media.background"))
    }
    Spacer(Modifier.height(12.dp))
    Text(
        tr("launcher.cover.title"),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
    )
    if (controls.coverOverride != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                tr("launcher.cover.custom"),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = controls.onClearCover) { Text(tr("launcher.cover.clear")) }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = controls.onPickCoverMedia, modifier = Modifier.weight(1f)) {
            Text(tr("launcher.cover.search"))
        }
        OutlinedButton(onClick = controls.onPickCoverFile, modifier = Modifier.weight(1f)) {
            Text(tr("launcher.cover.pick"))
        }
    }
    if (picking) {
        com.davidadrianrg.atril.ui.components.InstalledAppPickerDialog(
            title = tr("launcher.link.picker"),
            onPick = { app ->
                picking = false
                controls.onLinkApp(app.packageName)
            },
            onDismiss = { picking = false },
        )
    }
}


@Composable
private fun RetroArchCorePicker(controls: LauncherDetailControls) {
    Text(
        tr("launcher.retroarch.core"),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
    )
    var open by remember { mutableStateOf(false) }
    val autoLabel = tr("launcher.retroarch.core_auto", controls.retroArchDefaultCore ?: "—")
    val selected = controls.selectedRetroArchCore
    Box {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            Text(selected ?: autoLabel, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(autoLabel) },
                onClick = {
                    open = false
                    controls.onRetroArchCoreChange(null)
                },
            )
            controls.retroArchCoreAlternatives.forEach { core ->
                DropdownMenuItem(
                    text = { Text(core) },
                    onClick = {
                        open = false
                        controls.onRetroArchCoreChange(core)
                    },
                )
            }
        }
    }
    Text(
        tr("launcher.retroarch.core_hint"),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun EmulatorPicker(controls: LauncherDetailControls) {
    Text(
        tr("launcher.emulator.title", controls.platformLabel),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
    )
    if (controls.emulatorOptions.isEmpty()) {
        Text(
            tr("launcher.emulator.none"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    var open by remember { mutableStateOf(false) }
    val autoLabel = tr("launcher.emulator.auto") + (controls.automaticEmulatorName?.let { " ($it)" } ?: "")
    fun label(option: EmulatorOption) = option.family.displayName +
        if (option.installed) "" else " · " + tr("launcher.emulator.not_installed")
    val current = controls.emulatorOptions.firstOrNull { it.family.id == controls.selectedEmulatorId }
    Box {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            Text(current?.let(::label) ?: autoLabel, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(autoLabel) },
                onClick = {
                    open = false
                    controls.onEmulatorChange(null)
                },
            )
            controls.emulatorOptions.forEach { option ->
                DropdownMenuItem(
                    text = { Text(label(option)) },
                    onClick = {
                        open = false
                        controls.onEmulatorChange(option.family.id)
                    },
                )
            }
        }
    }
}
