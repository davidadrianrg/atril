package es.davidadrianrg.atril.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Downloading
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import es.davidadrianrg.atril.AtrilApplication
import es.davidadrianrg.atril.core.download.DownloadFilter
import es.davidadrianrg.atril.core.download.filterDownloads
import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.core.i18n.trCount
import es.davidadrianrg.atril.core.platform.PlatformNaming
import es.davidadrianrg.atril.core.storage.StorageSummary
import es.davidadrianrg.atril.domain.model.DownloadTask
import es.davidadrianrg.atril.domain.model.formatBytesForUi
import es.davidadrianrg.atril.ui.focus.InitialFocusEffect
import es.davidadrianrg.atril.ui.focus.atrilFocusVisual
import es.davidadrianrg.atril.ui.focus.requestFocusWhenReady
import es.davidadrianrg.atril.ui.viewmodel.DownloadQueueViewModel
import es.davidadrianrg.atril.ui.viewmodel.DownloadStorageState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadQueueScreen(onExploreLibrary: () -> Unit = {}) {
    val context = LocalContext.current
    val container = (context.applicationContext as AtrilApplication).container

    val viewModel: DownloadQueueViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                DownloadQueueViewModel(
                    downloadManager = container.downloadManager,
                    romRepository = container.romRepository,
                    settingsDataStore = container.settingsDataStore,
                )
            }
        }
    )

    val downloads by viewModel.downloads.collectAsState()
    val storage by viewModel.storage.collectAsState()
    val compact = es.davidadrianrg.atril.ui.components.rememberWindowInfo().isCompact

    var downloadFilter by rememberSaveable { mutableStateOf(DownloadFilter.ALL) }
    val filteredDownloads = filterDownloads(
        downloads,
        downloadFilter,
        active = { it.isRunning || it.isQueued },
        failed = { it.isFailed },
        completed = { it.isCompleted },
    )

    val activeCount = downloads.count { it.isRunning || (!it.isCompleted && !it.isFailed) }
    val hasCompletedOrFailed = downloads.any { it.isCompleted || it.isFailed }
    val firstTask = filteredDownloads.firstOrNull()
    val initialFocusRequester = remember { FocusRequester() }
    val emptyActionRequester = remember { FocusRequester() }
    val rootView = LocalView.current
    val firstCardHasAction = firstTask?.let { it.isRunning || it.isQueued || it.isFailed } == true
    InitialFocusEffect(
        initialFocusRequester,
        key = firstTask?.workId,
        enabled = firstTask != null,
    )
    LaunchedEffect(downloads.isEmpty()) {
        if (downloads.isEmpty()) {
            requestFocusWhenReady(emptyActionRequester, rootView)
        }
    }

    Scaffold(
        contentWindowInsets = es.davidadrianrg.atril.ui.navigation.screenContentWindowInsets(),
        topBar = {
            TopAppBar(
                windowInsets = es.davidadrianrg.atril.ui.navigation.screenTopAppBarWindowInsets(),
                title = {
                    Column {
                        Text(tr("android.downloads.queue_title"))
                        if (downloads.isNotEmpty()) {
                            Text(
                                text = if (activeCount > 0) tr("downloads.in_progress", activeCount)
                                       else tr("downloads.in_list", downloads.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                // Altura mínima (no fija): el título de dos líneas + botones de
                // acción necesitan crecer sin recortarse en pantallas compactas.
                modifier = Modifier.heightIn(min = if (compact) 48.dp else 64.dp),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                actions = {
                    if (hasCompletedOrFailed) {
                        TextButton(
                            onClick = { viewModel.clearCompleted() },
                            modifier = Modifier.atrilFocusVisual(
                                shape = RoundedCornerShape(50),
                                scale = 1.05f,
                                focusRequester = if (firstTask != null && !firstCardHasAction) {
                                    initialFocusRequester
                                } else {
                                    null
                                },
                            ),
                        ) {
                            Icon(
                                Icons.Filled.CleaningServices,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(tr("android.downloads.clear_completed"))
                        }
                    }
                    if (activeCount > 0) {
                        TextButton(
                            onClick = { viewModel.cancelAll() },
                            modifier = Modifier.atrilFocusVisual(
                                shape = RoundedCornerShape(50),
                                scale = 1.05f,
                            ),
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                        ) { Text(tr("downloads.cancel_all")) }
                    }
                },
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            DownloadStorageCard(
                storage = storage,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            )

            if (downloads.isNotEmpty()) {
                DownloadFilterRow(
                    selected = downloadFilter,
                    onSelect = { downloadFilter = it },
                    compact = compact,
                )
            }

            if (downloads.isEmpty()) {
                EmptyDownloads(
                    onExploreLibrary = onExploreLibrary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    focusRequester = emptyActionRequester,
                )
            } else if (filteredDownloads.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tr("downloads.filter.empty"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp),
                ) {
                    items(filteredDownloads, key = { it.workId }) { task ->
                        DownloadCard(
                            task = task,
                            focusRequester = if (task.workId == firstTask?.workId) initialFocusRequester else null,
                            onCancel = { viewModel.cancelDownload(task.romId) },
                            onRetry = { viewModel.retryDownload(task) },
                        )
                    }
                }
            }
        }
    }
}

/** Fila de chips para filtrar la cola por estado. */
@Composable
private fun DownloadFilterRow(
    selected: DownloadFilter,
    onSelect: (DownloadFilter) -> Unit,
    compact: Boolean,
) {
    val labelStyle = if (compact) MaterialTheme.typography.labelSmall
        else MaterialTheme.typography.labelMedium
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(
                selected = selected == DownloadFilter.ALL,
                onClick = { onSelect(DownloadFilter.ALL) },
                modifier = Modifier.atrilFocusVisual(
                    shape = RoundedCornerShape(50),
                    scale = 1.05f,
                ),
                label = { Text(tr("downloads.filter.all"), style = labelStyle) },
            )
        }
        item {
            FilterChip(
                selected = selected == DownloadFilter.ACTIVE,
                onClick = { onSelect(DownloadFilter.ACTIVE) },
                modifier = Modifier.atrilFocusVisual(
                    shape = RoundedCornerShape(50),
                    scale = 1.05f,
                ),
                label = { Text(tr("downloads.filter.active"), style = labelStyle) },
            )
        }
        item {
            FilterChip(
                selected = selected == DownloadFilter.FAILED,
                onClick = { onSelect(DownloadFilter.FAILED) },
                modifier = Modifier.atrilFocusVisual(
                    shape = RoundedCornerShape(50),
                    scale = 1.05f,
                ),
                label = { Text(tr("downloads.filter.failed"), style = labelStyle) },
            )
        }
        item {
            FilterChip(
                selected = selected == DownloadFilter.COMPLETED,
                onClick = { onSelect(DownloadFilter.COMPLETED) },
                modifier = Modifier.atrilFocusVisual(
                    shape = RoundedCornerShape(50),
                    scale = 1.05f,
                ),
                label = { Text(tr("downloads.filter.completed"), style = labelStyle) },
            )
        }
    }
}

/** Tarjeta compacta con lo descargado y el espacio libre del volumen destino. */
@Composable
private fun DownloadStorageCard(
    storage: DownloadStorageState,
    modifier: Modifier = Modifier,
) {
    val summary: StorageSummary = storage.primary
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = trCount(
                    summary.downloadedCount,
                    "downloads.storage_used.one",
                    "downloads.storage_used",
                    formatBytesForUi(summary.downloadedBytes),
                    summary.downloadedCount,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (storage.dualEnabled) {
                summary.freeBytes?.let { free ->
                    Text(
                        text = "${tr("downloads.storage_internal")} · ${
                            tr("downloads.storage_free", formatBytesForUi(free))
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                storage.secondary?.freeBytes?.let { free ->
                    Text(
                        text = "${tr("downloads.storage_sd")} · ${
                            tr("downloads.storage_free", formatBytesForUi(free))
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                summary.freeBytes?.let { free ->
                    Text(
                        text = tr("downloads.storage_free", formatBytesForUi(free)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (storage.lowSpace) {
                Text(
                    text = tr("downloads.storage_low"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun EmptyDownloads(
    onExploreLibrary: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        es.davidadrianrg.atril.ui.components.EmptyState(
            icon = Icons.Outlined.CloudDownload,
            title = tr("downloads.empty.title"),
            description = tr("android.downloads.empty_description"),
            action = {
                Button(
                    onClick = onExploreLibrary,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.atrilFocusVisual(
                        shape = RoundedCornerShape(50),
                        scale = 1.05f,
                        focusRequester = focusRequester,
                    ),
                ) {
                    Text(tr("downloads.empty.action"))
                }
            },
        )
    }
}

@Composable
private fun DownloadCard(
    task: DownloadTask,
    focusRequester: FocusRequester? = null,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusBadge(task)

            Spacer(modifier = Modifier.size(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.romName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${PlatformNaming.esdeDisplayName(task.platformSlug, null)} • ${task.fileName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (task.isRunning) {
                    Spacer(modifier = Modifier.height(8.dp))
                    if (task.isIndeterminate) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            task.progressText ?: tr("android.downloads.packaging_zip"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        val animatedProgress by animateFloatAsState(
                            targetValue = task.progress / 100f,
                            label = "progress",
                        )
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                task.byteDetail.ifEmpty { "${task.progress}%" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "${task.progress}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else if (task.isCompleted) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        tr("common.download_completed"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                } else if (task.isFailed) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = task.errorMessage ?: tr("android.downloads.error"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else if (task.isQueued) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        tr("downloads.queued"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Action
            if (task.isRunning || task.isQueued) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.atrilFocusVisual(
                        shape = CircleShape,
                        scale = 1.10f,
                        focusRequester = focusRequester,
                    ),
                ) {
                    Icon(
                        Icons.Filled.Cancel,
                        contentDescription = tr("common.cancel"),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            } else if (task.isFailed) {
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.atrilFocusVisual(
                        shape = RoundedCornerShape(50),
                        scale = 1.05f,
                        focusRequester = focusRequester,
                    ),
                ) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(tr("downloads.retry"))
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(task: DownloadTask) {
    val (bg, fg) = when {
        task.isCompleted -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        task.isFailed -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(bg, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        when {
            task.isRunning && task.isIndeterminate -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = fg,
                )
            }
            task.isRunning -> {
                Icon(
                    Icons.Filled.Downloading,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(24.dp),
                )
            }
            task.isCompleted -> {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = tr("android.downloads.completed"),
                    tint = fg,
                    modifier = Modifier.size(24.dp),
                )
            }
            task.isFailed -> {
                Icon(
                    Icons.Filled.ErrorOutline,
                    contentDescription = tr("common.error"),
                    tint = fg,
                    modifier = Modifier.size(24.dp),
                )
            }
            task.isQueued -> {
                Icon(
                    Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(24.dp),
                )
            }
            else -> {
                Icon(
                    Icons.Filled.DownloadDone,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
