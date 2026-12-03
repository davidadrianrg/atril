package com.davidadrianrg.atril.ui.screens

import androidx.compose.ui.text.font.FontWeight
import com.davidadrianrg.atril.ui.components.IconTile
import com.davidadrianrg.atril.ui.components.Panel
import com.davidadrianrg.atril.ui.components.pageBackground
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.CheckCircle
import kotlinx.coroutines.launch
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.davidadrianrg.atril.RomMSyncApplication
import com.davidadrianrg.atril.ui.input.dpadIme
import com.davidadrianrg.atril.core.i18n.tr
import com.davidadrianrg.atril.core.settings.SettingsCategory
import com.davidadrianrg.atril.data.update.UpdateCheckResult
import com.davidadrianrg.atril.data.update.UpdateDownloadState
import com.davidadrianrg.atril.ui.components.FolderPickerDialog
import com.davidadrianrg.atril.ui.components.ReportIssueDialog
import com.davidadrianrg.atril.ui.viewmodel.ConfigViewModel
import com.davidadrianrg.atril.ui.viewmodel.LibraryScanState
import com.davidadrianrg.atril.util.hasAllFilesAccess
import com.davidadrianrg.atril.util.rememberNotificationPermissionState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigScreen(
    onOpenPlatforms: () -> Unit = {},
    initialCategory: SettingsCategory? = null,
    /** Cambio de categoría pedido desde fuera (notificación con la app abierta). */
    categoryRequest: com.davidadrianrg.atril.ui.navigation.ConfigCategoryRequest? = null,
) {
    val context = LocalContext.current
    val container = (context.applicationContext as RomMSyncApplication).container

    val viewModel: ConfigViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                ConfigViewModel(
                    container.settingsRepository,
                    container.romRepository,
                    container.saveSyncManager,
                    container.appUpdateChecker,
                    container.apkInstallHelper,
                )
            }
        }
    )

    val settings by viewModel.settings.collectAsState()
    val scanState by viewModel.scanState.collectAsState()
    val updateCheckState by viewModel.updateCheckState.collectAsState()
    val updateDownloadState by viewModel.updateDownloadState.collectAsState()
    val isChecking by viewModel.isCheckingUpdate.collectAsState()
    val installFeedback by viewModel.installFeedback.collectAsState()
    val compact = com.davidadrianrg.atril.ui.components.rememberWindowInfo().isCompact
    val portraitPhone = com.davidadrianrg.atril.ui.components.rememberWindowInfo().isCompactPortrait
    rememberNotificationPermissionState()

    var serverUrl by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var apiKeyVisible by remember { mutableStateOf(false) }
    var showManualToken by remember { mutableStateOf(false) }
    var settingsSearch by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    // Nivel actual: null = rejilla de categorías; categoría = subpágina.
    var selectedCategory by androidx.compose.runtime.saveable.rememberSaveable {
        mutableStateOf<SettingsCategory?>(initialCategory)
    }
    // Cada petición se aplica una sola vez: al volver a Ajustes más tarde se
    // conserva la categoría que el usuario eligiera después.
    var appliedCategoryRequest by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0L) }
    LaunchedEffect(categoryRequest) {
        // La petición de categoría (avisos de actualización) abre su subpágina.
        val request = categoryRequest ?: return@LaunchedEffect
        if (request.id != appliedCategoryRequest) {
            selectedCategory = request.category
            appliedCategoryRequest = request.id
        }
    }
    androidx.activity.compose.BackHandler(enabled = selectedCategory != null) {
        selectedCategory = null
    }
    var showQrDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    val qrState by viewModel.qrLogin.collectAsState()

    // ── Folder picker dialog state ───────────────────────────────────────
    var showRomsPicker by remember { mutableStateOf(false) }
    var showSecondaryRomsPicker by remember { mutableStateOf(false) }
    var showEsdePicker by remember { mutableStateOf(false) }
    var showMediaPicker by remember { mutableStateOf(false) }

    LaunchedEffect(settings.serverUrl, settings.apiKey) {
        if (serverUrl.isEmpty() && settings.serverUrl.isNotEmpty()) serverUrl = settings.serverUrl
        if (apiKey.isEmpty() && settings.apiKey.isNotEmpty()) apiKey = settings.apiKey
    }

    // Cargar ruta de datos de ES-DE
    val esdeDataDir by container.settingsRepository.esdeDataDir.collectAsState(
        initial = com.davidadrianrg.atril.data.local.SettingsDataStore.DEFAULT_ESDE_DATA_DIR,
    )

    // Ruta de la media genérica ("" = <ROMs>/downloaded_media)
    val mediaDownloadPath by container.settingsRepository.mediaDownloadPath.collectAsState(initial = "")

    Scaffold(
        topBar = {
            com.davidadrianrg.atril.ui.components.PageHeader(title = tr("nav.settings"), compact = compact)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .pageBackground()
                .padding(padding)
                // El padding va DESPUÉS del scroll: el contenido se desplaza hasta el borde en
                // vez de recortarse 16 dp + inset antes (banda vacía sobre la barra de gestos).
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (selectedCategory == null) {
                // ── Home de ajustes: buscador + rejilla de categorías ──────
                SettingsSearchBar(value = settingsSearch, onValueChange = { settingsSearch = it })
                Spacer(Modifier.height(6.dp))
                SettingsCategoryHome(
                    search = settingsSearch,
                    onOpen = { selectedCategory = it },
                )
            } else {
                // ── Subpágina: volver + título de la categoría ─────────────
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { selectedCategory = null }) {
                        Icon(
                            Icons.Filled.ArrowBack,
                            contentDescription = tr("common.back"),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        tr(selectedCategory!!.labelKey),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(4.dp))
            }

            // ── Permiso de almacenamiento ───────────────────────────────
            val hasStorageAccess = com.davidadrianrg.atril.util.rememberAllFilesAccess()
            if (!hasStorageAccess) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Text(
                                tr("android.config.storage_permission_title"),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            tr("android.config.storage_permission_message"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FilledTonalButton(
                            onClick = { com.davidadrianrg.atril.util.requestAllFilesAccess(context) },
                        ) {
                            Text(tr("android.config.grant_permission"))
                        }
                    }
                }
            }

            // ═══ CONNECTION ═══

            if (selectedCategory == SettingsCategory.CONNECTION) {
            // ── Servidor ────────────────────────────────────────────────
            SettingsSection(
                icon = Icons.Outlined.CloudDownload,
                title = tr("settings.server.title"),
            ) {
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text(tr("settings.server.url")) },
                    placeholder = { Text(tr("settings.server.url_placeholder")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().dpadIme(),
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri,
                    ),
                    // HTTP en claro está permitido (RomM en la LAN), pero la API
                    // key viaja sin cifrar: se avisa sin bloquear.
                    supportingText = if (serverUrl.trim().startsWith("http://", ignoreCase = true)) {
                        { Text(tr("settings.server.http_warning")) }
                    } else {
                        null
                    },
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (!settings.isConfigured) {
                    Button(
                        onClick = { showQrDialog = true; viewModel.startQrLogin(serverUrl) },
                        enabled = serverUrl.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) { Text(tr("romm.connect_qr")) }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { viewModel.useLocalOnly() },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) { Text(tr("romm.local_only")) }
                    Text(
                        tr("romm.local_only_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    if (settings.localOnly) {
                        Text(
                            tr("romm.disconnected_local"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = { viewModel.disconnectRomM(); serverUrl = ""; apiKey = "" },
                        modifier = Modifier.widthIn(min = 240.dp).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        // Acción destructiva: contorno y texto con el color de error.
                        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    ) { Text(tr("romm.disconnect")) }
                    Text(
                        tr("romm.disconnect_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
            }

            if (selectedCategory == SettingsCategory.CONNECTION) {
            // ── Plataformas ─────────────────────────────────────────────
            SettingsSection(
                icon = Icons.Outlined.Storage,
                title = tr("settings.platforms.title"),
            ) {
                Text(
                    tr("settings.platforms.description"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = onOpenPlatforms,
                    modifier = if (portraitPhone) Modifier.fillMaxWidth() else Modifier,
                ) {
                    Icon(
                        Icons.Outlined.Storage,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(tr("settings.platforms.open"))
                }
            }
            }

            if (selectedCategory == SettingsCategory.CONNECTION) {
            // ── Escanear biblioteca local ───────────────────────────────
            SettingsSection(
                icon = Icons.Outlined.Search,
                title = tr("common.scan_library"),
            ) {
                Text(
                    tr("android.config.scan_hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))

                val isScanning = scanState is LibraryScanState.Scanning
                androidx.compose.material3.Button(
                    onClick = { viewModel.scanLibrary(serverUrl, apiKey) },
                    modifier = if (portraitPhone) Modifier.fillMaxWidth() else Modifier,
                    enabled = settings.isConfigured && !isScanning,
                ) {
                    if (isScanning) {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(tr("settings.scan.scan_now"))
                }

                when (val s = scanState) {
                    is LibraryScanState.Scanning -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            s.platformName?.let { tr("android.config.scanning", it) } ?: tr("android.config.scan_preparing"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is LibraryScanState.Done -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            if (s.detected > 0) {
                                if (s.detected == 1) {
                                    tr("android.config.scan_done_single", s.detected, s.scanned)
                                } else {
                                    tr("android.config.scan_done_plural", s.detected, s.scanned)
                                }
                            } else {
                                tr("android.config.scan_done_none", s.scanned)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    is LibraryScanState.Error -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            tr("common.error_detail", s.message),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    LibraryScanState.Idle -> {}
                }

                if (!settings.isConfigured) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        tr("settings.scan.needs_server"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            }

            // ═══ STORAGE ═══

            if (selectedCategory == SettingsCategory.STORAGE) {
            // ── Almacenamiento ──────────────────────────────────────────
            SettingsSection(
                icon = Icons.Outlined.Folder,
                title = tr("settings.roms.title"),
            ) {
                OutlinedTextField(
                    value = settings.romsRootPath,
                    onValueChange = { viewModel.setRomsRootPath(it) },
                    label = { Text(tr("android.config.roms_root_path_label")) },
                    placeholder = { Text("/storage/emulated/0/ROMs") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().dpadIme(),
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = { showRomsPicker = true },
                    modifier = if (portraitPhone) Modifier.fillMaxWidth() else Modifier,
                ) {
                    Icon(
                        Icons.Filled.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(tr("common.select_folder"))
                }

                Spacer(modifier = Modifier.height(12.dp))

                // ── Modo dos rutas: memoria interna + tarjeta SD ────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            tr("android.config.dual_paths_title"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            tr("android.config.dual_paths_hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.size(12.dp))
                    Switch(
                        checked = settings.dualRomsPathsEnabled,
                        onCheckedChange = { viewModel.setDualRomsPathsEnabled(it) },
                    )
                }

                if (settings.dualRomsPathsEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = settings.secondaryRomsPath,
                        onValueChange = { viewModel.setSecondaryRomsPath(it) },
                        label = { Text(tr("android.config.secondary_path_label")) },
                        placeholder = { Text("/storage/emulated/1/ROMs") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FilledTonalButton(
                        onClick = { showSecondaryRomsPicker = true },
                        modifier = if (portraitPhone) Modifier.fillMaxWidth() else Modifier,
                    ) {
                        Icon(
                            Icons.Filled.Folder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(tr("android.config.select_sd_folder"))
                    }
                }
            }
            }

            // ═══ APPEARANCE ═══

            if (selectedCategory == SettingsCategory.APPEARANCE) {
            // ── Launcher: presentación por defecto ──────────────────────
            val launcherDefault by container.settingsRepository.launcherDefaultDisplay
                .collectAsState(initial = "card")
            val launcherScope = androidx.compose.runtime.rememberCoroutineScope()
            SettingsSection(
                icon = Icons.Outlined.SportsEsports,
                title = tr("settings.launcher.title"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("settings.launcher.physical_default"), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            tr("settings.launcher.physical_default_desc"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = launcherDefault == "physical",
                        onCheckedChange = { physical ->
                            launcherScope.launch {
                                container.settingsRepository.setLauncherDefaultDisplay(
                                    if (physical) "physical" else "card",
                                )
                            }
                        },
                    )
                }
                // Medio físico automático: solo se ofrece con el launcher en modo físico y RomM conectado.
                if (launcherDefault == "physical" && settings.isConfigured) {
                    val autoPhysical by container.settingsRepository.autoPhysicalMedia.collectAsState(initial = false)
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("settings.launcher.auto_physical"), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                tr("settings.launcher.auto_physical_desc"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = autoPhysical,
                            onCheckedChange = { on -> launcherScope.launch { container.settingsRepository.setAutoPhysicalMedia(on) } },
                        )
                    }
                }
            }
            }

            if (selectedCategory == SettingsCategory.APPEARANCE) {
            // ── Idioma ─────────────────────────────────────────────────
            SettingsSection(
                icon = Icons.Outlined.Public,
                title = tr("config.language.title"),
            ) {
                val languageTag by viewModel.language.collectAsState(initial = "")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "" to tr("config.language.system"),
                        "en" to tr("config.language.en"),
                        "es" to tr("config.language.es"),
                    ).forEach { (tag, label) ->
                        FilterChip(
                            selected = languageTag == tag,
                            onClick = { viewModel.setLanguage(tag) },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    tr("config.language.hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            }

            if (selectedCategory == SettingsCategory.APPEARANCE) {
            // ── Temas ──────────────────────────────────────────────────
            SettingsSection(
                icon = Icons.Outlined.Star,
                title = tr("config.theme.title"),
            ) {
                val themeId by viewModel.theme.collectAsState(initial = "")
                val current = com.davidadrianrg.atril.core.theme.AppTheme.fromId(themeId)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    com.davidadrianrg.atril.core.theme.AppTheme.entries.forEach { t ->
                        FilterChip(
                            selected = current == t,
                            onClick = { viewModel.setTheme(t) },
                            label = { Text(tr("config.theme.${t.id}"), style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    tr("config.theme.hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // ── Fondo del launcher ────────────────────────────────────
            SettingsSection(
                icon = Icons.Outlined.Wallpaper,
                title = tr("config.launcher_bg.title"),
            ) {
                val bg by viewModel.launcherBackground.collectAsState(initial = "blur")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = bg == "blur",
                        onClick = { viewModel.setLauncherBackground("blur") },
                        label = { Text(tr("config.launcher_bg.blur"), style = MaterialTheme.typography.labelMedium) },
                    )
                    FilterChip(
                        selected = bg == "solid",
                        onClick = { viewModel.setLauncherBackground("solid") },
                        label = { Text(tr("config.launcher_bg.solid"), style = MaterialTheme.typography.labelMedium) },
                    )
                    FilterChip(
                        selected = bg == "fanart",
                        onClick = { viewModel.setLauncherBackground("fanart") },
                        label = { Text(tr("config.launcher_bg.fanart"), style = MaterialTheme.typography.labelMedium) },
                    )
                }
                if (bg == "blur") {
                    val blur by viewModel.launcherBlur.collectAsState(initial = 28f)
                    var blurLocal by remember(blur) { mutableStateOf(blur) }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        tr("config.launcher_bg.blur_strength", (blurLocal / 28f * 100).toInt()),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    androidx.compose.material3.Slider(
                        value = blurLocal,
                        onValueChange = { blurLocal = it },
                        onValueChangeFinished = { viewModel.setLauncherBlur(blurLocal) },
                        valueRange = 0f..28f,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    tr("config.launcher_bg.hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            }

            if (selectedCategory == SettingsCategory.APPEARANCE) {
            // ── Controles (mando / teclado) ────────────────────────────
            SettingsSection(
                icon = Icons.Outlined.SportsEsports,
                title = tr("controls.title"),
            ) {
                listOf("controls.dpad", "controls.select", "controls.details", "controls.search", "controls.favorite", "controls.shoulders", "controls.back", "controls.menu").forEach { k ->
                    Text(tr(k), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 3.dp))
                }
                Text(
                    tr("controls.note"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            }

            // ═══ LOCAL ═══

            if (selectedCategory == SettingsCategory.LOCAL) {
            // ── Carátulas de juegos locales (SteamGridDB / ScreenScraper) ──
            SettingsSection(
                icon = Icons.Outlined.Image,
                title = tr("config.localmeta.title"),
            ) {
                val saved by viewModel.scraperCredentials.collectAsState(
                    initial = com.davidadrianrg.atril.core.localgames.ScraperCredentials(),
                )
                var draft by remember(saved) { mutableStateOf(saved) }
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
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { viewModel.saveScraperCredentials(draft); justSaved = true }, enabled = draft != saved) {
                        Text(tr("config.localmeta.save"))
                    }
                    if (justSaved) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(tr("config.localmeta.saved"), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            }

            // ═══ DOWNLOADS ═══

            if (selectedCategory == SettingsCategory.DOWNLOADS) {
            // ── Media del juego al descargar (genérica) ───────────────────
            SettingsSection(
                icon = Icons.Outlined.Image,
                title = tr("media.download.title"),
            ) {
                // Toggle maestro: sin RomM no tiene sentido (la media viene de RomM).
                var mediaEnabledLocal by remember { mutableStateOf<Boolean?>(null) }
                val mediaEnabled by container.settingsRepository.mediaDownloadEnabled.collectAsState(initial = false)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("media.download.toggle"), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            tr("media.download.hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = mediaEnabledLocal ?: mediaEnabled,
                        onCheckedChange = { enabled ->
                            mediaEnabledLocal = enabled
                            viewModel.setMediaDownloadEnabled(enabled)
                        },
                        enabled = settings.isConfigured,
                    )
                }
                if (settings.isConfigured && (mediaEnabledLocal ?: mediaEnabled)) {
                OutlinedTextField(
                    value = mediaDownloadPath,
                    onValueChange = { viewModel.setMediaDownloadPath(it) },
                    label = { Text(tr("media.download.path_label")) },
                    placeholder = { Text(com.davidadrianrg.atril.core.media.GameMediaPaths.resolveRoot("", settings.romsRootPath)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = { showMediaPicker = true },
                    modifier = if (portraitPhone) Modifier.fillMaxWidth() else Modifier,
                ) {
                    Icon(
                        Icons.Filled.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(tr("common.select_folder"))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    tr("media.download.path_hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                }
            }
            }

            if (selectedCategory == SettingsCategory.DOWNLOADS) {
            // ── Descargas ───────────────────────────────────────────────
            SettingsSection(
                icon = Icons.Outlined.Download,
                title = tr("settings.downloads.title"),
            ) {
                Text(
                    if (settings.maxConcurrentDownloads == 1) {
                        tr("android.config.downloads_parallel_one", settings.maxConcurrentDownloads)
                    } else {
                        tr("android.config.downloads_parallel_many", settings.maxConcurrentDownloads)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = settings.maxConcurrentDownloads.toFloat(),
                    onValueChange = { viewModel.setMaxConcurrentDownloads(it.toInt()) },
                    valueRange = 1f..5f,
                    steps = 3,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("android.config.wifi_only_downloads"), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            tr("android.config.wifi_only_downloads_hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = settings.wifiOnlyDownloads,
                        onCheckedChange = { viewModel.setWifiOnlyDownloads(it) },
                    )
                }
            }
            }

            // ═══ SYNC ═══

            if (selectedCategory == SettingsCategory.SYNC) {
            // ── Sincronización de partidas ──────────────────────────────
            // Guardamos el estado local del toggle para que la UI no parpadee
            // con el valor inicial por defecto mientras carga DataStore.
            var saveSyncEnabledLocal by remember { mutableStateOf<Boolean?>(null) }
            val saveSyncEnabled by container.settingsRepository.saveSyncEnabled.collectAsState(initial = true)
            val companionMode by container.settingsRepository.companionMode.collectAsState(initial = false)
            var companionModeLocal by remember { mutableStateOf<Boolean?>(null) }
            SettingsSection(
                icon = Icons.Outlined.Sync,
                title = tr("common.save_sync"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("window.tray.sync_saves"), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            tr("android.config.sync_saves_hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = saveSyncEnabledLocal ?: saveSyncEnabled,
                        onCheckedChange = { enabled ->
                            saveSyncEnabledLocal = enabled
                            viewModel.setSaveSyncEnabled(enabled)
                        },
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("config.companion.title"), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            tr("config.companion.hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = companionModeLocal ?: companionMode,
                        onCheckedChange = { enabled ->
                            companionModeLocal = enabled
                            viewModel.setCompanionMode(enabled)
                        },
                    )
                }

                // ── Saves locales: WebDAV o Google Drive ───────────────
                val cloudProvider by viewModel.saveCloudProvider.collectAsState()
                val driveAccount by viewModel.driveAccount.collectAsState()
                var showDriveAccounts by remember { mutableStateOf(false) }
                var driveMsg by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
                var pendingDriveEmail by remember { mutableStateOf<String?>(null) }
                var driveConsentDone by remember { mutableStateOf(false) }
                val driveConsent = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
                ) { driveConsentDone = true }
                val cloudScope = androidx.compose.runtime.rememberCoroutineScope()
                val connectDrive: (String) -> Unit = { email ->
                    cloudScope.launch {
                        val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            runCatching {
                                com.google.android.gms.auth.GoogleAuthUtil.getToken(
                                    context.applicationContext,
                                    android.accounts.Account(email, "com.google"),
                                    "oauth2:https://www.googleapis.com/auth/drive.file",
                                )
                            }.recoverCatching { e ->
                                // Primer consentimiento: abrir el diálogo de Google
                                // y pedir el token de nuevo al volver.
                                val rec = e as? com.google.android.gms.auth.UserRecoverableAuthException
                                if (rec != null) {
                                    pendingDriveEmail = email
                                    driveConsent.launch(rec.intent!!)
                                    error("consent_required")
                                } else {
                                    throw e
                                }
                            }
                        }
                        result.fold(
                            { token ->
                                if (token != null && token != "consent_required") viewModel.setDriveAccount(email)
                            },
                            { e ->
                                if (e.message != "consent_required") {
                                    driveMsg = false to (e.message ?: "")
                                }
                            },
                        )
                    }
                }
                androidx.compose.runtime.LaunchedEffect(driveConsentDone) {
                    if (driveConsentDone) {
                        driveConsentDone = false
                        pendingDriveEmail?.let { email ->
                            pendingDriveEmail = null
                            connectDrive(email)
                        }
                    }
                }
                val driveAccounts = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
                ) { granted ->
                    if (granted) showDriveAccounts = true
                }
                SettingsSection(
                    icon = Icons.Outlined.CloudSync,
                    title = tr("config.cloud.title"),
                ) {
                    Text(
                        tr("config.cloud.hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.FilterChip(
                            selected = cloudProvider == "webdav",
                            onClick = { viewModel.setSaveCloudProvider("webdav") },
                            label = { Text(tr("config.cloud.webdav")) },
                        )
                        androidx.compose.material3.FilterChip(
                            selected = cloudProvider == "drive",
                            onClick = { viewModel.setSaveCloudProvider("drive") },
                            label = { Text(tr("config.cloud.drive")) },
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (cloudProvider == "drive") {
                if (showDriveAccounts) {
                    DriveAccountPicker(
                        onPick = { email ->
                            showDriveAccounts = false
                            connectDrive(email)
                        },
                        onDismiss = { showDriveAccounts = false },
                    )
                }
                driveMsg?.let { (ok, msg) ->
                    Text(
                        if (ok) tr("config.cloud.drive_connected") else tr("config.cloud.drive_error", msg),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                    )
                }
                SettingsSection(
                    icon = Icons.Outlined.CloudSync,
                    title = tr("config.cloud.drive_account"),
                ) {
                    if (driveAccount.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(driveAccount, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    tr("config.cloud.drive_connected"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            TextButton(onClick = { viewModel.disconnectDrive() }) {
                                Text(tr("romm.disconnect"))
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                // GET_ACCOUNTS es runtime: pedirlo antes de listar.
                                if (androidx.core.content.ContextCompat.checkSelfPermission(
                                        context, android.Manifest.permission.GET_ACCOUNTS,
                                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                ) {
                                    showDriveAccounts = true
                                } else {
                                    driveAccounts.launch(android.Manifest.permission.GET_ACCOUNTS)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(tr("config.cloud.drive_connect"))
                        }
                        Text(
                            tr("config.cloud.drive_hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
                }
                if (cloudProvider != "drive") {
                // ── Saves locales vía WebDAV ───────────────────────────
                val webdavUrl by viewModel.webdavUrl.collectAsState()
                val webdavUser by viewModel.webdavUser.collectAsState()
                val webdavEnabled by viewModel.webdavEnabled.collectAsState()
                var webdavUrlLocal by remember { mutableStateOf(webdavUrl) }
                var webdavUserLocal by remember { mutableStateOf(webdavUser) }
                var webdavPassLocal by remember { mutableStateOf("") }
                var webdavTesting by remember { mutableStateOf(false) }
                var webdavTestResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
                SettingsSection(
                    icon = Icons.Outlined.CloudSync,
                    title = tr("config.webdav.title"),
                ) {
                    Text(
                        tr("config.webdav.hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = webdavUrlLocal,
                        onValueChange = { webdavUrlLocal = it },
                        label = { Text(tr("config.webdav.url")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().dpadIme(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = webdavUserLocal,
                        onValueChange = { webdavUserLocal = it },
                        label = { Text(tr("config.webdav.user")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = webdavPassLocal,
                        onValueChange = { webdavPassLocal = it },
                        label = { Text(tr("config.webdav.pass")) },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.Button(
                            onClick = {
                                webdavTesting = true
                                webdavTestResult = null
                                viewModel.testWebDav(
                                    webdavUrlLocal, webdavUserLocal, webdavPassLocal.ifBlank { webdavPassLocal },
                                ) { ok, msg ->
                                    webdavTesting = false
                                    webdavTestResult = ok to msg
                                }
                            },
                            enabled = !webdavTesting && webdavUrlLocal.isNotBlank(),
                        ) {
                            Text(tr("config.webdav.test"))
                        }
                        Switch(
                            checked = webdavEnabled,
                            onCheckedChange = { viewModel.setWebDavEnabled(it) },
                        )
                        Text(tr("common.enabled"), style = MaterialTheme.typography.bodyMedium)
                    }
                    webdavTestResult?.let { (ok, msg) ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            if (ok) tr("config.webdav.test_ok") else tr("config.webdav.test_error", msg),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                    }
                }
                }

                if (saveSyncEnabledLocal ?: saveSyncEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))

                    // Restricciones del auto-sync
                    val syncWifiOnly by viewModel.syncWifiOnly.collectAsState()
                    val syncChargingOnly by viewModel.syncChargingOnly.collectAsState()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("android.config.sync_wifi_only_label"), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                tr("android.config.sync_wifi_only_hint"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = syncWifiOnly,
                            onCheckedChange = { viewModel.setSyncConstraints(wifiOnly = it) },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("android.config.sync_charging_only_label"), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                tr("android.config.sync_charging_only_hint"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = syncChargingOnly,
                            onCheckedChange = { viewModel.setSyncConstraints(chargingOnly = it) },
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Política de conflictos
                    val conflictPolicy by viewModel.conflictPolicy.collectAsState()
                    Text(tr("android.config.conflict_policy_prompt"), style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        com.davidadrianrg.atril.core.sync.ConflictPolicy.entries.forEach { p ->
                            FilterChip(
                                selected = conflictPolicy == p.id,
                                onClick = { viewModel.setConflictPolicy(p.id) },
                                label = { Text(p.displayName, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                    Text(
                        tr("android.config.sync_backup_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            }

            if (selectedCategory == SettingsCategory.SYNC) {
            // ── Retención de copias de save ─────────────────────────────
            SettingsSection(
                icon = Icons.Outlined.History,
                title = tr("settings.saves.backups_title"),
            ) {
                Text(
                    tr("settings.saves.backups_hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                val backupKeep by container.settingsRepository.saveBackupKeep.collectAsState(initial = 5)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 0).forEach { n ->
                        androidx.compose.material3.FilterChip(
                            selected = backupKeep == n,
                            onClick = { viewModel.setSaveBackupKeep(n) },
                            label = { Text(if (n == 0) "∞" else n.toString()) },
                        )
                    }
                }
            }
            }

// ═══ ADVANCED ═══

            if (selectedCategory == SettingsCategory.ADVANCED) {
            // ── Copia de seguridad ──────────────────────────────────────
            SettingsSection(
                icon = Icons.Outlined.SettingsBackupRestore,
                title = tr("backup.title"),
            ) {
                val backup = remember {
                    com.davidadrianrg.atril.data.backup.BackupManager(
                        context = context,
                        settings = container.settingsDataStore,
                        playStats = container.playStats,
                        localGames = container.localGamesRepository,
                        onServerChanged = { url, key -> container.configureApi(url, key) },
                        onPreferencesRestored = {
                            container.saveSyncManager.applyPeriodicSyncFromSettings(replace = true)
                        },
                    )
                }
                val backupScope = androidx.compose.runtime.rememberCoroutineScope()
                var includeSecrets by remember { mutableStateOf(false) }
                var backupStatus by remember { mutableStateOf<String?>(null) }

                val createDoc = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json"),
                ) { uri ->
                    if (uri != null) backupScope.launch {
                        // Solo se anuncia «exportada» si de verdad se escribió.
                        val written = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            runCatching {
                                val json = backup.export(includeSecrets)
                                val out = context.contentResolver.openOutputStream(uri)
                                    ?: error("no output stream")
                                out.use { it.write(json.toByteArray()) }
                            }.isSuccess
                        }
                        backupStatus = tr(if (written) "backup.exported" else "backup.export_failed")
                    }
                }
                val openDoc = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
                ) { uri ->
                    if (uri != null) backupScope.launch {
                        val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            val text = runCatching {
                                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            }.getOrNull()
                            if (text == null) {
                                com.davidadrianrg.atril.data.backup.BackupImportResult.INVALID
                            } else {
                                backup.import(text)
                            }
                        }
                        backupStatus = tr(
                            when (result) {
                                com.davidadrianrg.atril.data.backup.BackupImportResult.OK -> "backup.imported"
                                com.davidadrianrg.atril.data.backup.BackupImportResult.UNSUPPORTED_VERSION -> "backup.import_unsupported"
                                com.davidadrianrg.atril.data.backup.BackupImportResult.INVALID -> "backup.import_failed"
                            },
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { createDoc.launch("atril-backup.json") }) {
                        Text(tr("backup.export"))
                    }
                    OutlinedButton(onClick = { openDoc.launch(arrayOf("application/json")) }) {
                        Text(tr("backup.import"))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = includeSecrets, onCheckedChange = { includeSecrets = it })
                    Spacer(Modifier.width(10.dp))
                    Text(tr("backup.include_secrets"), style = MaterialTheme.typography.bodyMedium)
                }
                backupStatus?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    tr("backup.hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            

            // ── ES-DE Data Dir ───────────────────────────────────────────
            SettingsSection(
                icon = Icons.Outlined.Image,
                title = tr("settings.esde.title"),
            ) {
                // Toggle maestro: oculta la función de exportación a ES-DE
                var esdeEnabledLocal by remember { mutableStateOf<Boolean?>(null) }
                val esdeEnabled by container.settingsRepository.esdeExportEnabled.collectAsState(initial = false)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("settings.esde.use"), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            tr("settings.esde.use_hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = esdeEnabledLocal ?: esdeEnabled,
                        onCheckedChange = { enabled ->
                            esdeEnabledLocal = enabled
                            viewModel.setEsdeExportEnabled(enabled)
                        },
                    )
                }
                if (esdeEnabledLocal ?: esdeEnabled) {
                OutlinedTextField(
                    value = esdeDataDir,
                    onValueChange = { viewModel.setEsdeDataPath(it) },
                    label = { Text(tr("android.config.esde_data_dir_label")) },
                    placeholder = { Text("/storage/emulated/0/ES-DE") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = { showEsdePicker = true },
                    modifier = if (portraitPhone) Modifier.fillMaxWidth() else Modifier,
                ) {
                    Icon(
                        Icons.Filled.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(tr("common.select_folder"))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    tr("android.config.esde_data_hint"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                }
            }
            }

            // ═══ ABOUT ═══

            if (selectedCategory == SettingsCategory.ABOUT) {
            // ── Actualizaciones ────────────────────────────────────────
            SettingsSection(
                icon = Icons.Outlined.Refresh,
                title = tr("settings.updates.title"),
            ) {
                Text(
                    tr("android.config.installed_version", viewModel.currentVersion),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))

                FilledTonalButton(
                    onClick = { viewModel.checkForUpdates() },
                    modifier = if (portraitPhone) Modifier.fillMaxWidth() else Modifier,
                    enabled = !isChecking,
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            Icons.Outlined.SystemUpdateAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(tr("settings.updates.check"))
                }

                when (val r = updateCheckState) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            tr("android.config.update_available", r.latestVersion),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            tr("android.config.update_size", "%.1f".format(r.apkSize / 1024f / 1024f)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // Changelog del release (cuerpo tal cual de GitHub)
                        if (r.releaseNotes.isNotBlank()) {
                            var showNotes by remember { mutableStateOf(false) }
                            TextButton(onClick = { showNotes = !showNotes }) {
                                Text(if (showNotes) tr("settings.updates.hide_notes") else tr("settings.updates.show_notes"))
                            }
                            if (showNotes) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        r.releaseNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier
                                            .padding(12.dp)
                                            .heightIn(max = 260.dp)
                                            .verticalScroll(rememberScrollState()),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        val skipped by viewModel.skippedVersion.collectAsState()
                        if (r.latestVersion == skipped) {
                            // Versión omitida: ofrecer re-comprobación sin instalador
                            Text(
                                tr("android.config.version_skipped", r.latestVersion),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FilledTonalButton(
                                onClick = { viewModel.recheckSkippedVersion() },
                                modifier = if (portraitPhone) Modifier.fillMaxWidth() else Modifier,
                            ) { Text(tr("android.config.reoffer_version")) }
                        } else {
                            TextButton(onClick = { viewModel.skipCurrentVersion() }) {
                                Text(tr("settings.updates.skip_version"))
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))

                        when (val d = updateDownloadState) {
                            is UpdateDownloadState.Downloading -> {
                                LinearProgressIndicator(
                                    progress = { d.progress },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    tr("android.config.update_downloading_progress", "%.0f".format(d.progress * 100)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            is UpdateDownloadState.ReadyToInstall -> {
                                Button(
                                    onClick = { viewModel.installUpdate() },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        Icons.Outlined.SystemUpdateAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(tr("android.config.update_install_now"))
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    installFeedback
                                        ?: tr("android.config.update_install_hint"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (installFeedback != null) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            is UpdateDownloadState.Error -> {
                                Text(
                                    tr("common.error_detail", d.message),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                FilledTonalButton(
                                    onClick = { viewModel.downloadUpdate() },
                                    modifier = if (portraitPhone) Modifier.fillMaxWidth() else Modifier,
                                ) {
                                    Text(tr("android.config.update_retry_download"))
                                }
                            }
                            UpdateDownloadState.Idle -> {
                                FilledTonalButton(
                                    onClick = { viewModel.downloadUpdate() },
                                    modifier = if (portraitPhone) Modifier.fillMaxWidth() else Modifier,
                                ) {
                                    Icon(
                                        Icons.Outlined.DownloadForOffline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(tr("android.config.update_download", r.latestVersion))
                                }
                            }
                        }
                    }
                    is UpdateCheckResult.Error -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            tr("common.error_detail", r.message),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    UpdateCheckResult.UpToDate -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                tr("android.config.update_up_to_date"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                    null -> {}
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            }

            if (selectedCategory == SettingsCategory.ABOUT) {
            SettingsSection(
                icon = Icons.Outlined.Info,
                title = tr("settings.about.title"),
            ) {
                Text(
                    tr("settings.about.version", viewModel.currentVersion),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showReportDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Outlined.BugReport,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(tr("report.open"))
                }
            }
            }



            if (settings.isConfigured) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = tr("android.config.server_configured"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }

    if (showReportDialog) {
        ReportIssueDialog(
            rommConfigured = settings.isConfigured,
            onDismiss = { showReportDialog = false },
        )
    }

    if (showQrDialog) {
        QrLoginDialog(
            state = qrState,
            onRetry = { viewModel.startQrLogin(serverUrl) },
            onClose = { viewModel.cancelQrLogin(); showQrDialog = false },
        )
        // Conectado: cerrar solo tras mostrar el éxito un instante.
        LaunchedEffect(qrState) {
            if (qrState is com.davidadrianrg.atril.core.auth.QrLoginState.Success) {
                kotlinx.coroutines.delay(1200)
                viewModel.cancelQrLogin(); showQrDialog = false
            }
        }
    }

    // ── Folder picker dialogs ───────────────────────────────────────────
    if (showRomsPicker) {
        FolderPickerDialog(
            initialPath = settings.romsRootPath.ifBlank {
                com.davidadrianrg.atril.data.local.SettingsDataStore.DEFAULT_ROMS_PATH
            },
            onDismiss = { showRomsPicker = false },
            onSelect = { path ->
                viewModel.setRomsRootPath(path)
                showRomsPicker = false
            },
        )
    }
    if (showEsdePicker) {
        FolderPickerDialog(
            initialPath = esdeDataDir.ifBlank {
                com.davidadrianrg.atril.data.local.SettingsDataStore.DEFAULT_ESDE_DATA_DIR
            },
            onDismiss = { showEsdePicker = false },
            onSelect = { path ->
                viewModel.setEsdeDataPath(path)
                showEsdePicker = false
            },
        )
    }
    if (showSecondaryRomsPicker) {
        FolderPickerDialog(
            initialPath = settings.secondaryRomsPath.ifBlank {
                com.davidadrianrg.atril.data.local.SettingsDataStore.DEFAULT_SECONDARY_ROMS_PATH
            },
            onDismiss = { showSecondaryRomsPicker = false },
            onSelect = { path ->
                viewModel.setSecondaryRomsPath(path)
                showSecondaryRomsPicker = false
            },
        )
    }
    if (showMediaPicker) {
        FolderPickerDialog(
            initialPath = mediaDownloadPath.ifBlank {
                com.davidadrianrg.atril.core.media.GameMediaPaths.resolveRoot("", settings.romsRootPath)
            },
            onDismiss = { showMediaPicker = false },
            onSelect = { path ->
                viewModel.setMediaDownloadPath(path)
                showMediaPicker = false
            },
        )
    }
}

@Composable
private fun SettingsSection(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    Panel(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(icon)
                Spacer(modifier = Modifier.size(12.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}

/** Buscador de ajustes (home): filtra las tarjetas de categoría. */
@Composable
private fun SettingsSearchBar(value: String, onValueChange: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(
                        tr("settings.search.hint"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                inner()
            },
        )
        if (value.isNotEmpty()) {
            IconButton(onClick = { onValueChange("") }) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = tr("common.cancel"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Metadatos de una categoría para la rejilla del home. */
private data class CatCard(
    val category: SettingsCategory,
    val descKey: String,
    val keywords: List<String>,
)

private val settingsHomeGroups: List<Pair<String, List<SettingsCategory>>> = listOf(
    "settings.home.group.data" to listOf(
        SettingsCategory.CONNECTION,
        SettingsCategory.STORAGE,
        SettingsCategory.DOWNLOADS,
        SettingsCategory.SYNC,
    ),
    "settings.home.group.look" to listOf(
        SettingsCategory.APPEARANCE,
        SettingsCategory.LOCAL,
    ),
    "settings.home.group.system" to listOf(
        SettingsCategory.ADVANCED,
        SettingsCategory.ABOUT,
    ),
)

private fun catDescKey(category: SettingsCategory): String = when (category) {
    SettingsCategory.CONNECTION -> "settings.cat.connection.desc"
    SettingsCategory.STORAGE -> "settings.cat.storage.desc"
    SettingsCategory.APPEARANCE -> "settings.cat.appearance.desc"
    SettingsCategory.LOCAL -> "settings.cat.local.desc"
    SettingsCategory.DOWNLOADS -> "settings.cat.downloads.desc"
    SettingsCategory.SYNC -> "settings.cat.sync.desc"
    SettingsCategory.ADVANCED -> "settings.cat.advanced.desc"
    SettingsCategory.ABOUT -> "settings.cat.about.desc"
}

private fun catKeywords(category: SettingsCategory): List<String> = when (category) {
    SettingsCategory.CONNECTION -> listOf("romm", "servidor", "server", "qr", "conexion", "connection")
    SettingsCategory.STORAGE -> listOf("almacenamiento", "storage", "roms", "carpeta", "folder")
    SettingsCategory.APPEARANCE -> listOf("apariencia", "appearance", "tema", "theme", "fondo", "idioma", "language", "mando")
    SettingsCategory.LOCAL -> listOf("local", "juegos", "localmeta", "metadatos", "metadata")
    SettingsCategory.DOWNLOADS -> listOf("descargas", "downloads", "cola", "queue", "media")
    SettingsCategory.SYNC -> listOf("sync", "saves", "guardados", "conflictos", "backups", "copias")
    SettingsCategory.ADVANCED -> listOf("avanzado", "advanced", "es-de", "backup", "reportes", "reports")
    SettingsCategory.ABOUT -> listOf("acerca", "about", "version", "actualizaciones", "updates")
}

private fun catMatches(category: SettingsCategory, query: String): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    val label = tr(category.labelKey)
    val desc = tr(catDescKey(category))
    return label.contains(q, ignoreCase = true) ||
        desc.contains(q, ignoreCase = true) ||
        catKeywords(category).any { it.contains(q, ignoreCase = true) } ||
        category.name.contains(q, ignoreCase = true)
}

/** Home de ajustes: rejilla de tarjetas por bloques (mock v2). */
@Composable
private fun SettingsCategoryHome(search: String, onOpen: (SettingsCategory) -> Unit) {
    // Responsive: 4 columnas en horizontal (como el mock); en vertical,
    // una sola columna de tarjetas anchas (2 se quedan apretadas y feas).
    val cols = if (com.davidadrianrg.atril.ui.components.rememberWindowInfo().isCompactPortrait) 1 else 4
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        settingsHomeGroups.forEach { (groupKey, cats) ->
            val visible = cats.filter { catMatches(it, search) }
            if (visible.isEmpty()) return@forEach
            Text(
                tr(groupKey),
                style = MaterialTheme.typography.labelLarge,
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )
            visible.chunked(cols).forEach { rowCats ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowCats.forEach { cat ->
                        SettingsCategoryCard(
                            category = cat,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpen(cat) },
                        )
                    }
                    repeat(cols - rowCats.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (settingsHomeGroups.all { (_, cats) -> cats.none { catMatches(it, search) } }) {
            Text(
                tr("settings.search.no_results"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

/** Tarjeta de categoría: icono + título + descripción. */
@Composable
private fun SettingsCategoryCard(
    category: SettingsCategory,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier
            .heightIn(min = 84.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = when (category) {
                    SettingsCategory.CONNECTION -> Icons.Outlined.CloudQueue
                    SettingsCategory.STORAGE -> Icons.Outlined.Folder
                    SettingsCategory.APPEARANCE -> Icons.Outlined.Palette
                    SettingsCategory.LOCAL -> Icons.Outlined.Gamepad
                    SettingsCategory.DOWNLOADS -> Icons.Outlined.Download
                    SettingsCategory.SYNC -> Icons.Outlined.Sync
                    SettingsCategory.ADVANCED -> Icons.Outlined.Tune
                    SettingsCategory.ABOUT -> Icons.Outlined.Info
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                tr(category.labelKey),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                tr(catDescKey(category)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
}

/** Diálogo de selección de cuenta Google (cuentas del dispositivo). */
@Composable
private fun DriveAccountPicker(
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val accounts = remember {
        runCatching {
            android.accounts.AccountManager.get(context)
                .getAccountsByType("com.google")
                .map { it.name }
        }.getOrDefault(emptyList())
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("config.cloud.drive_account")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (accounts.isEmpty()) {
                    Text(tr("config.cloud.no_accounts"))
                }
                accounts.forEach { email ->
                    OutlinedButton(
                        onClick = { onPick(email) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(email) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("common.cancel")) } },
    )
}
