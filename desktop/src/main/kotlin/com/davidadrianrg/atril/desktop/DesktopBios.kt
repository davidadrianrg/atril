package com.davidadrianrg.atril.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.davidadrianrg.atril.core.bios.BiosFile
import com.davidadrianrg.atril.core.bios.BiosLayout
import com.davidadrianrg.atril.core.bios.BiosPlanner
import com.davidadrianrg.atril.core.bios.BiosProgress
import com.davidadrianrg.atril.core.bios.BiosResult
import com.davidadrianrg.atril.core.bios.BiosSink
import com.davidadrianrg.atril.core.bios.downloadBios
import com.davidadrianrg.atril.core.i18n.tr
import com.davidadrianrg.atril.core.remote.RomMApiService
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/**
 * Diálogo de descarga de BIOS del escritorio: misma lógica que Android
 * ([downloadBios]) escribiendo en una carpeta local elegida con JFileChooser.
 */
@Composable
fun BiosDownloadDialog(
    title: String,
    platformId: Int?,
    api: RomMApiService?,
    platformSlugs: Map<Int, String>,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var files by remember { mutableStateOf<List<BiosFile>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var layout by remember { mutableStateOf(BiosLayout.ROMM) }
    var folder by remember { mutableStateOf<File?>(null) }
    var running by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<BiosProgress?>(null) }
    var result by remember { mutableStateOf<BiosResult?>(null) }

    LaunchedEffect(platformId) {
        if (api == null) {
            error = "not connected"
            loading = false
            return@LaunchedEffect
        }
        runCatching { api.getFirmware(platformId) }
            .onSuccess { list ->
                files = list.map {
                    BiosFile(
                        id = it.id,
                        platformId = it.platformId,
                        fileName = it.fileName,
                        sizeBytes = it.fileSizeBytes,
                        verified = it.isVerified,
                    )
                }
                loading = false
            }
            .onFailure {
                error = it.message ?: it::class.simpleName
                loading = false
            }
    }

    AlertDialog(
        onDismissRequest = { if (!running) onDismiss() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.width(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(tr("bios.loading"))
                    }

                    error != null -> Text(
                        tr("bios.error", error ?: ""),
                        color = MaterialTheme.colorScheme.error,
                    )

                    files.isEmpty() -> Text(
                        tr("bios.empty"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    else -> {
                        Text(
                            tr("bios.summary", files.size, formatBiosSize(files.sumOf { it.sizeBytes })),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(tr("bios.layout.title"), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = layout == BiosLayout.ROMM,
                                onClick = { layout = BiosLayout.ROMM },
                                enabled = !running,
                                label = { Text(tr("bios.layout.romm")) },
                            )
                            FilterChip(
                                selected = layout == BiosLayout.RETROARCH,
                                onClick = { layout = BiosLayout.RETROARCH },
                                enabled = !running,
                                label = { Text(tr("bios.layout.retroarch")) },
                            )
                        }
                        Text(
                            if (layout == BiosLayout.ROMM) tr("bios.layout.romm.hint")
                            else tr("bios.layout.retroarch.hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        chooseFolder()?.let { folder = it }
                                    }
                                },
                                enabled = !running,
                            ) { Text(tr("bios.pick_folder")) }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                folder?.absolutePath ?: tr("bios.folder.none"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        progress?.let { p ->
                            LinearProgressIndicator(
                                progress = { if (p.total > 0) p.done.toFloat() / p.total else 0f },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                tr("bios.progress", p.done, p.total, p.currentFile),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        result?.let { r ->
                            Text(
                                if (r.failed.isEmpty()) tr("bios.done", r.downloaded)
                                else tr("bios.done.failed", r.downloaded, r.failed.size),
                                color = if (r.failed.isEmpty()) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val target = folder ?: return@TextButton
                    val service = api ?: return@TextButton
                    if (files.isEmpty()) return@TextButton
                    running = true
                    result = null
                    scope.launch {
                        val (items, skipped) = BiosPlanner.buildItems(files, platformSlugs, layout)
                        val out = downloadBios(
                            api = service,
                            items = items,
                            sink = FileBiosSink(target),
                            onProgress = { progress = it },
                        )
                        result = out.copy(skipped = skipped)
                        progress = null
                        running = false
                    }
                },
                enabled = !running && error == null && files.isNotEmpty() && folder != null,
            ) { Text(tr("bios.start")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !running) { Text(tr("bios.close")) }
        },
    )
}

private class FileBiosSink(private val root: File) : BiosSink {
    override suspend fun open(relativePath: String): OutputStream {
        val target = File(root, relativePath)
        target.parentFile?.mkdirs()
        return FileOutputStream(target)
    }
}

private suspend fun chooseFolder(): File? = suspendCoroutine { cont ->
    SwingUtilities.invokeLater {
        val chooser = JFileChooser().apply {
            fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
            dialogTitle = tr("bios.pick_folder")
        }
        val outcome = chooser.showOpenDialog(null)
        cont.resume(if (outcome == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null)
    }
}

private fun formatBiosSize(bytes: Long): String = when {
    bytes <= 0 -> "0 B"
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format("%.0f KiB", bytes / 1024.0)
    else -> String.format("%.1f MiB", bytes / (1024.0 * 1024))
}
