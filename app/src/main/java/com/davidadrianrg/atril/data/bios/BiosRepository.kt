package com.davidadrianrg.atril.data.bios

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.davidadrianrg.atril.core.bios.BiosFile
import com.davidadrianrg.atril.core.bios.BiosLayout
import com.davidadrianrg.atril.core.bios.BiosPlanner
import com.davidadrianrg.atril.core.bios.BiosProgress
import com.davidadrianrg.atril.core.bios.BiosResult
import com.davidadrianrg.atril.core.bios.BiosSink
import com.davidadrianrg.atril.core.bios.downloadBios
import com.davidadrianrg.atril.core.remote.NetworkModule
import com.davidadrianrg.atril.data.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.OutputStream

/**
 * BIOS/firmware de RomM: lista por plataforma y descarga a una carpeta elegida
 * con SAF (Android) manteniendo la estructura `bios/<platform>/` de RomM o
 * plana para RetroArch.
 */
class BiosRepository(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
) {

    suspend fun list(platformId: Int?): List<BiosFile> = withContext(Dispatchers.IO) {
        val settings = settingsRepository.settings.first()
        require(settings.serverUrl.isNotBlank()) { "server not configured" }
        val api = NetworkModule.createApiService(settings.serverUrl, settings.apiKey)
        api.getFirmware(platformId).filterNot { it.missingFromFs }.map {
            BiosFile(
                id = it.id,
                platformId = it.platformId,
                fileName = it.fileName,
                sizeBytes = it.fileSizeBytes,
                verified = it.isVerified,
            )
        }
    }

    suspend fun download(
        files: List<BiosFile>,
        platformSlugs: Map<Int, String>,
        layout: BiosLayout,
        treeUri: Uri,
        onProgress: (BiosProgress) -> Unit,
    ): BiosResult = withContext(Dispatchers.IO) {
        val settings = settingsRepository.settings.first()
        require(settings.serverUrl.isNotBlank()) { "server not configured" }
        val api = NetworkModule.createApiService(settings.serverUrl, settings.apiKey)
        val (items, skipped) = BiosPlanner.buildItems(files, platformSlugs, layout)
        val result = downloadBios(api, items, SafBiosSink(context, treeUri), onProgress)
        result.copy(skipped = skipped)
    }
}

/** Escribe en un árbol SAF creando las subcarpetas necesarias. */
class SafBiosSink(
    private val context: Context,
    private val treeUri: Uri,
) : BiosSink {

    override suspend fun open(relativePath: String): OutputStream = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(context, treeUri)
            ?: error("SAF tree unavailable")
        val parts = relativePath.split('/').filter { it.isNotBlank() }
        require(parts.isNotEmpty()) { "empty path" }

        var dir = root
        for (segment in parts.dropLast(1)) {
            dir = dir.findFile(segment)?.takeIf { it.isDirectory }
                ?: dir.createDirectory(segment)
                ?: error("cannot create directory $segment")
        }
        val name = parts.last()
        dir.findFile(name)?.delete()
        val file = dir.createFile("application/octet-stream", name)
            ?: error("cannot create file $name")
        context.contentResolver.openOutputStream(file.uri) ?: error("cannot open $name")
    }
}
