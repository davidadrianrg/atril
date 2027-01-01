package es.davidadrianrg.atril.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import es.davidadrianrg.atril.core.bios.BiosFile
import es.davidadrianrg.atril.core.bios.BiosLayout
import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.core.ui.Format
import es.davidadrianrg.atril.data.bios.BiosRepository
import es.davidadrianrg.atril.data.repository.SettingsRepository
import es.davidadrianrg.atril.ui.viewmodel.BiosViewModel

/**
 * Diálogo para descargar los BIOS de una plataforma (o de todas) a una carpeta
 * elegida con SAF, en estructura RomM (`bios/<platform>/`) o plana para
 * RetroArch (`system/`).
 */
@Composable
fun BiosDownloadDialog(
    title: String,
    platformId: Int?,
    platformSlugs: Map<Int, String>,
    settingsRepository: SettingsRepository,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val viewModel: BiosViewModel = viewModel(
        key = "bios-${platformId ?: "all"}",
        factory = viewModelFactory {
            initializer { BiosViewModel(BiosRepository(context.applicationContext, settingsRepository)) }
        },
    )
    val state by viewModel.state.collectAsState()
    var treeUri by remember { mutableStateOf<Uri?>(null) }
    var folderName by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(platformId) { viewModel.load(platformId) }

    val pickFolder = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            treeUri = uri
            folderName = DocumentFile.fromTreeUri(context, uri)?.name ?: uri.lastPathSegment
        }
    }

    Dialog(onDismissRequest = { if (!state.running) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 4.dp,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                when {
                    state.loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(tr("bios.loading"), style = MaterialTheme.typography.bodyMedium)
                    }

                    state.loadError != null -> Text(
                        tr("bios.error", state.loadError ?: ""),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )

                    state.files.isEmpty() -> Text(
                        tr("bios.empty"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    else -> {
                        Text(
                            tr("bios.summary", state.files.size, Format.formatBytes(state.totalBytes)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Text(
                            tr("bios.files.title"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Column(Modifier.fillMaxWidth()) {
                            state.files.forEachIndexed { index, file ->
                                BiosFileRow(
                                    file = file,
                                    platformSlug = platformSlugs[file.platformId],
                                    showPlatform = platformId == null,
                                )
                                if (index < state.files.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }

                        Text(
                            tr("bios.layout.title"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = state.layout == BiosLayout.ROMM,
                                onClick = { viewModel.setLayout(BiosLayout.ROMM) },
                                enabled = !state.running,
                                label = { Text(tr("bios.layout.romm")) },
                            )
                            FilterChip(
                                selected = state.layout == BiosLayout.RETROARCH,
                                onClick = { viewModel.setLayout(BiosLayout.RETROARCH) },
                                enabled = !state.running,
                                label = { Text(tr("bios.layout.retroarch")) },
                            )
                        }
                        Text(
                            if (state.layout == BiosLayout.ROMM) tr("bios.layout.romm.hint")
                            else tr("bios.layout.retroarch.hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = { pickFolder.launch(null) },
                                enabled = !state.running,
                            ) {
                                Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("bios.pick_folder"))
                            }
                            Spacer(Modifier.weight(1f))
                            Text(
                                folderName ?: tr("bios.folder.none"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        state.progress?.let { p ->
                            val fraction = when {
                                p.totalBytes > 0 -> (p.bytesDone.toFloat() / p.totalBytes).coerceIn(0f, 1f)
                                p.total > 0 -> p.done.toFloat() / p.total
                                else -> 0f
                            }
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                tr("bios.progress", p.done, p.total, p.currentFile),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (p.totalBytes > 0) {
                                Text(
                                    tr("bios.progress.bytes", Format.formatBytes(p.bytesDone), Format.formatBytes(p.totalBytes)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        state.result?.let { r ->
                            Text(
                                if (r.failed.isEmpty()) tr("bios.done", r.downloaded)
                                else tr("bios.done.failed", r.downloaded, r.failed.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (r.failed.isEmpty()) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error,
                            )
                            if (r.skipped.isNotEmpty()) {
                                Text(
                                    tr("bios.done.skipped", r.skipped.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            r.failed.take(5).forEach { f ->
                                Text(
                                    "${f.fileName}: ${f.reason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }

                        state.error?.let { e ->
                            Text(
                                tr("bios.error", e),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = onDismiss, enabled = !state.running) {
                                Text(tr("bios.close"))
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { treeUri?.let { viewModel.start(platformSlugs, it) } },
                                enabled = !state.running && treeUri != null && state.result == null,
                            ) {
                                if (state.running) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(tr("bios.start"))
                            }
                        }
                    }
                }

                if (state.loadError != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { viewModel.load(platformId) }) { Text(tr("bios.retry")) }
                        TextButton(onClick = onDismiss) { Text(tr("bios.close")) }
                    }
                }
            }
        }
    }
}

@Composable
private fun BiosFileRow(
    file: BiosFile,
    platformSlug: String?,
    showPlatform: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            file.fileName,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (showPlatform && !platformSlug.isNullOrBlank()) {
            Text(
                platformSlug,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            Format.formatBytes(file.sizeBytes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
