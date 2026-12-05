package com.davidadrianrg.atril.core.sync

import com.davidadrianrg.atril.core.remote.RomMApiService
import com.davidadrianrg.atril.core.remote.dto.StateDto
import com.davidadrianrg.atril.core.sync.platform.LocalSave
import com.davidadrianrg.atril.core.sync.platform.SaveHandler
import kotlinx.coroutines.CancellationException
import java.io.File

/**
 * Sincronización de save states (`.state`, `.state1`…), separada del sync de
 * saves porque RomM los expone en OTRA API: `GET/POST /api/states`.
 *
 * El negotiate de saves solo entiende `.srm`/`.sav`; subir un `.state` por
 * `/api/saves` fallaba y el state se quedaba solo en el dispositivo. Aquí se
 * comparan por nombre y tamaño/`updated_at`: lo que falta en el servidor se
 * sube, lo que falta en local se descarga, y si ambos existen gana el más
 * reciente.
 */
object StateSync {

    data class RomInfo(
        val romId: Int,
        val romName: String,
        val romFileName: String,
        val platformSlug: String,
        /** Ruta base de saves/states (la misma que usa el handler). */
        val savesBasePath: String,
    )

    data class Failure(val romId: Int, val romName: String, val fileName: String, val reason: String)

    data class Outcome(
        val uploaded: Int = 0,
        val downloaded: Int = 0,
        val skipped: Int = 0,
        val failures: List<Failure> = emptyList(),
        val uploadedFiles: List<String> = emptyList(),
        val downloadedFiles: List<String> = emptyList(),
        val romName: String = "",
    ) {
        operator fun plus(other: Outcome): Outcome = Outcome(
            uploaded = uploaded + other.uploaded,
            downloaded = downloaded + other.downloaded,
            skipped = skipped + other.skipped,
            failures = failures + other.failures,
            uploadedFiles = uploadedFiles + other.uploadedFiles,
            downloadedFiles = downloadedFiles + other.downloadedFiles,
            romName = other.romName.ifEmpty { romName },
        )
    }

    /**
     * Sincroniza los states de UN juego. Nunca lanza salvo cancelación: los
     * fallos individuales vuelven en [Outcome.failures].
     *
     * @param localStates states locales del juego (de `findSaves`, filtrados).
     * @param backup se llama antes de pisar un state local con el del servidor.
     */
    suspend fun syncRom(
        api: RomMApiService,
        info: RomInfo,
        localStates: List<LocalSave>,
        handler: SaveHandler,
        tempDir: File,
        backup: suspend (fileName: String, file: File) -> Unit = { _, _ -> },
        log: (String) -> Unit = {},
    ): Outcome {
        val serverStates: List<StateDto> = try {
            api.getStates(info.romId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log("state list failed for ${LogSafe.fileName(info.romFileName)}: ${LogSafe.exception(e)}")
            return Outcome(
                romName = info.romName,
                failures = localStates.map {
                    Failure(info.romId, info.romName, it.fileName, e.message ?: "list failed")
                },
            )
        }

        // Un mismo nombre puede repetirse si el servidor guardó varias filas:
        // nos quedamos con la más reciente.
        val serverByName = serverStates
            .groupBy { it.fileName.lowercase() }
            .mapValues { (_, rows) -> rows.maxByOrNull { parseServerTime(it.updatedAt) ?: 0L }!! }

        val localByName = localStates.associateBy { it.fileName.lowercase() }
        var uploaded = 0
        var downloaded = 0
        var skipped = 0
        val failures = mutableListOf<Failure>()
        val uploadedFiles = mutableListOf<String>()
        val downloadedFiles = mutableListOf<String>()

        for (name in (serverByName.keys + localByName.keys).sorted()) {
            val local = localByName[name]
            val server = serverByName[name]
            try {
                when {
                    local == null && server != null -> {
                        if (downloadState(api, info, server, handler, tempDir, null, backup, log)) {
                            downloaded++
                            downloadedFiles += server.fileName
                        } else {
                            failures += Failure(info.romId, info.romName, server.fileName, "download failed")
                        }
                    }

                    local != null && server == null -> {
                        if (SyncTransfers.uploadState(api, local, info.romId, handler.stateEmulator, log = log)) {
                            uploaded++
                            uploadedFiles += local.fileName
                        } else {
                            failures += Failure(info.romId, info.romName, local.fileName, "upload failed")
                        }
                    }

                    local != null && server != null -> {
                        if (server.fileSizeBytes == local.file.length()) {
                            skipped++
                        } else {
                            val serverTime = parseServerTime(server.updatedAt) ?: 0L
                            if (local.lastModified >= serverTime) {
                                if (SyncTransfers.uploadState(api, local, info.romId, handler.stateEmulator, log = log)) {
                                    uploaded++
                                    uploadedFiles += local.fileName
                                } else {
                                    failures += Failure(info.romId, info.romName, local.fileName, "upload failed")
                                }
                            } else {
                                if (downloadState(api, info, server, handler, tempDir, local, backup, log)) {
                                    downloaded++
                                    downloadedFiles += server.fileName
                                } else {
                                    failures += Failure(info.romId, info.romName, server.fileName, "download failed")
                                }
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failures += Failure(info.romId, info.romName, local?.fileName ?: name, e.message ?: "error")
            }
        }

        return Outcome(
            uploaded = uploaded,
            downloaded = downloaded,
            skipped = skipped,
            failures = failures,
            uploadedFiles = uploadedFiles,
            downloadedFiles = downloadedFiles,
            romName = info.romName,
        )
    }

    private suspend fun downloadState(
        api: RomMApiService,
        info: RomInfo,
        server: StateDto,
        handler: SaveHandler,
        tempDir: File,
        existingLocal: LocalSave?,
        backup: suspend (fileName: String, file: File) -> Unit,
        log: (String) -> Unit,
    ): Boolean {
        if (!SaveNames.isSafeSaveFileName(server.fileName)) {
            log("state download skipped: unsafe name")
            return false
        }
        existingLocal?.let { backup(server.fileName, it.file) }

        tempDir.mkdirs()
        val temp = File(tempDir, "state_${info.romId}_${System.nanoTime()}.tmp")
        return try {
            if (!SyncTransfers.downloadStateTo(api, server.id, temp, log = log)) {
                false
            } else {
                handler.extractDownload(
                    tempFile = temp,
                    romFileName = info.romFileName,
                    platformSlug = info.platformSlug,
                    savesBasePath = info.savesBasePath,
                    targetFileName = server.fileName,
                )
            }
        } finally {
            temp.delete()
        }
    }

    private fun parseServerTime(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val text = raw.trim()
        return runCatching { java.time.OffsetDateTime.parse(text).toInstant().toEpochMilli() }
            .recoverCatching {
                java.time.LocalDateTime.parse(text.substringBefore('.'))
                    .toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
            }
            .getOrNull()
    }
}
