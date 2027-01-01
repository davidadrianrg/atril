package es.davidadrianrg.atril.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import es.davidadrianrg.atril.core.bios.BiosFile
import es.davidadrianrg.atril.core.bios.BiosLayout
import es.davidadrianrg.atril.core.bios.BiosProgress
import es.davidadrianrg.atril.core.bios.BiosResult
import es.davidadrianrg.atril.core.bios.BiosSink
import es.davidadrianrg.atril.core.bios.downloadBiosFromRomm
import es.davidadrianrg.atril.core.bios.firmwareToBiosFiles
import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.core.remote.RomMApiService
import es.davidadrianrg.atril.core.ui.Format
import es.davidadrianrg.atril.domain.model.toUserMessage
import kotlinx.coroutines.CancellationException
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
 * ([downloadBiosFromRomm]) escribiendo en una carpeta local elegida con
 * JFileChooser.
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

    fun load() {
        loading = true
        error = null
        if (api == null) {
            error = tr("common.server_not_configured")
            loading = false
            return
        }
        scope.launch {
            runCatching { firmwareToBiosFiles(api.getFirmware(platformId)) }
                .onSuccess { files = it; loading = false }
                .onFailure { error = it.toUserMessage(); loading = false }
        }
    }

    LaunchedEffect(platformId) { load() }

    AlertDialog(
        onDismissRequest = { if (!running) onDismiss() },
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when {
                    loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(tr("bios.loading"))
                    }

                    error != null -> {
                        Text(
                            tr("bios.error", error ?: ""),
                            color = MaterialTheme.colorScheme.error,
                        )
                        TextButton(onClick = { load() }, enabled = !running) {
                            Text(tr("bios.retry"))
                        }
                    }

                    files.isEmpty() -> Text(
                        tr("bios.empty"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    else -> {
                        Text(
                            tr("bios.summary", files.size, Format.formatBytes(files.sumOf { it.sizeBytes })),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(tr("bios.files.title"), style = MaterialTheme.typography.labelLarge)
                        Column {
                            files.forEach { file ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        file.fileName,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (platformId == null) {
                                        platformSlugs[file.platformId]?.let { slug ->
                                            Text(
                                                slug,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Text(
                                        Format.formatBytes(file.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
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
                            ) {
                                Icon(AppIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("bios.pick_folder"))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                folder?.absolutePath ?: tr("bios.folder.none"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        progress?.let { p ->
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
                                    tr(
                                        "bios.progress.bytes",
                                        Format.formatBytes(p.bytesDone),
                                        Format.formatBytes(p.totalBytes),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        result?.let { r ->
                            Text(
                                if (r.failed.isEmpty()) tr("bios.done", r.downloaded)
                                else tr("bios.done.failed", r.downloaded, r.failed.size),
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
                    error = null
                    scope.launch {
                        try {
                            result = downloadBiosFromRomm(
                                api = service,
                                files = files,
                                platformSlugs = platformSlugs,
                                layout = layout,
                                sink = FileBiosSink(target),
                                onProgress = { progress = it },
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            error = e.toUserMessage()
                        } finally {
                            progress = null
                            running = false
                        }
                    }
                },
                enabled = !running && error == null && files.isNotEmpty() && folder != null && result == null,
            ) {
                if (running) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(tr("bios.start"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !running) { Text(tr("bios.close")) }
        },
    )
}

internal class FileBiosSink(private val root: File) : BiosSink {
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
