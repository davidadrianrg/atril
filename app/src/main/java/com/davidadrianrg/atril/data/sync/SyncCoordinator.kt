package com.davidadrianrg.atril.data.sync

import android.os.Build
import android.util.Log
import com.davidadrianrg.atril.data.local.SettingsDataStore
import com.davidadrianrg.atril.data.local.dao.RomDao
import com.davidadrianrg.atril.core.i18n.tr
import com.davidadrianrg.atril.core.remote.NetworkModule
import com.davidadrianrg.atril.core.remote.RomMApiService
import com.davidadrianrg.atril.core.remote.dto.ClientSaveState
import com.davidadrianrg.atril.core.remote.dto.DeviceRegistrationRequest
import com.davidadrianrg.atril.core.remote.dto.NegotiateRequest
import com.davidadrianrg.atril.core.remote.dto.NegotiateResponse
import com.davidadrianrg.atril.core.remote.dto.SessionCompleteRequest
import com.davidadrianrg.atril.core.sync.ConflictPolicy
import com.davidadrianrg.atril.core.sync.SaveBackupManager
import com.davidadrianrg.atril.core.sync.SavePullClient
import com.davidadrianrg.atril.core.sync.StagedPath
import com.davidadrianrg.atril.core.sync.platform.LocalSave
import com.davidadrianrg.atril.core.sync.platform.SaveHandler
import com.davidadrianrg.atril.core.sync.platform.SaveHandlerRegistry
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Orquesta el ciclo completo de sincronización de saves con el servidor RomM:
 * 1. Asegura que el dispositivo está registrado.
 * 2. Escanea saves locales.
 * 3. Negocia con el servidor (qué subir, qué bajar, qué conflictos).
 * 4. Ejecuta las operaciones.
 * 5. Cierra la sesión.
 */
class SyncCoordinator(
    private val settingsDataStore: SettingsDataStore,
    private val romDao: RomDao,
    private val platformDao: com.davidadrianrg.atril.data.local.dao.PlatformDao,
    private val cacheDir: File,
    private val syncedHashStore: SyncedHashStore? = null,
    private val backupManager: SaveBackupManager? = null,
    private val conflictPolicy: ConflictPolicy = ConflictPolicy.ASK,
    private val appContext: Context,
) : SavePullClient {

    /** Copias staged de rutas restringidas de esta corrida. */
    private val stagedPaths = mutableMapOf<String, StagedPath>()

    /**
     * Ruta usable por la API File para los handlers: si es /storage/... que
     * la app no puede leer (Android ≥13 bloquea Android/data incluso con
     * «Todos los archivos»), staging vía root o SAF (ver SavePathAccess).
     */
    private fun stageFor(basePath: String): String =
        stagedPaths.getOrPut(basePath) {
            SavePathAccess.stage(basePath, File(cacheDir, "save_stage"), appContext)
        }.dir.path

    /**
     * Override por juego que apunta a UN FICHERO concreto (no a una carpeta):
     * p. ej. el .sav de un juego de Windows/PC. El sync usa ese fichero como
     * única partida del juego, con el nombre del fichero tal cual en RomM
     * (dos dispositivos deben apuntar al mismo nombre para encontrarse).
     */
    private fun fileOverrideOf(rom: com.davidadrianrg.atril.data.local.entity.DownloadedRomEntity): File? =
        rom.savesPathOverride?.takeIf { it.isNotBlank() }?.let { File(it).takeIf { f -> f.isFile } }

    /** Copia staged de vuelta a la ruta real (la staged se conserva para el resto de la corrida). */
    private fun commitStaged(basePath: String) {
        stagedPaths[basePath]?.let { SavePathAccess.commit(it, appContext) }
    }

    private fun cleanupStaged() {
        stagedPaths.values.forEach { SavePathAccess.cleanup(it, appContext) }
        stagedPaths.clear()
    }

    suspend fun runSync(): SyncResult = withContext(Dispatchers.IO) {
        val serverUrl = settingsDataStore.getServerUrlBlocking()
        val apiKey = settingsDataStore.getApiKeyBlocking()
        val retroArchBase = settingsDataStore.getRetroArchBasePathBlocking()

        if (serverUrl.isEmpty() || apiKey.isEmpty()) {
            return@withContext SyncResult(error = tr("common.server_not_configured"))
        }

        val api = NetworkModule.createApiService(serverUrl, apiKey)

        // 1. Asegurar registro del dispositivo
        val deviceId = ensureDeviceRegistered(api)
            ?: return@withContext SyncResult(error = tr("sync.error.device_registration_detail"))

        // 2. Escanear saves locales de ROMs descargados
        val allDownloadedRoms = romDao.getAllDownloadedRomsBlocking()
        if (allDownloadedRoms.isEmpty()) {
            return@withContext SyncResult(message = tr("sync.no_downloaded_roms"))
        }

        val downloadedRoms = allDownloadedRoms.filterNot { it.excludedFromSync }
        if (downloadedRoms.isEmpty()) {
            return@withContext SyncResult(message = tr("sync.all_excluded"))
        }

        val platformConfigs = platformDao.getAllPlatformsBlocking().associateBy { it.slug }
        val localSavesMap = mutableMapOf<Int, List<LocalSave>>()
        val handlerByRom = mutableMapOf<Int, SaveHandler>()
        val pathWarnings = mutableListOf<String>()

        for (rom in downloadedRoms) {
            // Borrado a mitad de sync: la ficha ya no está en Room, se salta
            // sin intentos ni errores (el usuario eliminó el juego a propósito).
            if (romDao.getDownloadedRom(rom.romId) == null) continue

            val config = platformConfigs[rom.platformSlug]
            val handler = SaveHandlerRegistry.getHandler(
                platformSlug = rom.platformSlug,
                emulatorId = config?.emulatorId,
            )
            handlerByRom[rom.romId] = handler

            val rawBasePath = resolveSavesBasePath(rom, config, retroArchBase)
            val effectiveBasePath = stageFor(rawBasePath)

            // Una ruta configurada (por juego o por plataforma) que no se puede
            // leer haría que el handler devolviera 0 saves en silencio: el sync
            // diría "Todo sincronizado" sin pista alguna. Avisar explícitamente.
            val explicitOverride = !rom.savesPathOverride.isNullOrBlank() ||
                config?.savesPathOverride?.isNotBlank() == true
            if (explicitOverride && !isPathReadable(effectiveBasePath) &&
                pathWarnings.size < MAX_PATH_WARNINGS
            ) {
                Log.w(TAG, "Ruta de saves configurada ilegible: '${rom.name}' → $effectiveBasePath")
                pathWarnings.add("${rom.name}: $effectiveBasePath")
            }

            // ── Atajo por fingerprint: si los saves no cambiaron desde el
            // último sync, saltarse el zipeo+hash completo de este ROM. ──
            val cachedFp = syncedHashStore?.getFingerprint(rom.romId)
            if (cachedFp != null) {
                // Fichero concreto (override a un .sav suelto): huella por tamaño+mtime.
                val currentFp = fileOverrideOf(rom)?.let { f ->
                    "1:${f.lastModified()}:${f.length()}"
                } ?: handler.savesFingerprint(
                    romId = rom.romId,
                    romFileName = rom.fileName,
                    platformSlug = rom.platformSlug,
                    savesBasePath = effectiveBasePath,
                    romLocalPath = rom.localPath,
                )
                if (currentFp != null && currentFp == cachedFp) {
                    Log.d(TAG, "Skipping unchanged saves for '${rom.name}' (fingerprint hit)")
                    continue
                }
            }

            val fileOverride = fileOverrideOf(rom)
            val saves = if (fileOverride != null) {
                // Fichero concreto: única partida del juego, con el nombre del
                // fichero tal cual en RomM.
                listOf(
                    com.davidadrianrg.atril.core.sync.platform.LocalSave(
                        romId = rom.romId,
                        fileName = fileOverride.name,
                        file = fileOverride,
                        lastModified = fileOverride.lastModified(),
                        sha1 = "",
                    ),
                )
            } else {
                handler.findSaves(
                    romId = rom.romId,
                    romFileName = rom.fileName,
                    platformSlug = rom.platformSlug,
                    savesBasePath = effectiveBasePath,
                    romLocalPath = rom.localPath,
                )
            }
            if (saves.isNotEmpty()) {
                localSavesMap[rom.romId] = saves
            }
        }

        // 3. Negociar con la API real de RomM
        val clientSaves = mutableListOf<ClientSaveState>()
        for ((romId, saves) in localSavesMap) {
            for (save in saves) {
                // Los .state NO se negocian como saves: RomM los expone en
                // /api/states y subirlos por /api/saves fallaba.
                if (com.davidadrianrg.atril.core.sync.SaveNames.isStateFile(save.fileName)) continue
                clientSaves.add(
                    ClientSaveState(
                        romId = romId,
                        fileName = save.fileName,
                        slot = com.davidadrianrg.atril.core.sync.SyncSlots.DEFAULT,
                        contentHash = save.contentHash,
                        updatedAt = formatIso8601(save.lastModified),
                        fileSizeBytes = save.file.length().toInt(),
                    )
                )
            }
        }

        val negotiateRequest = NegotiateRequest(
            deviceId = deviceId,
            saves = clientSaves,
            romIds = downloadedRoms.map { it.romId },
            restoreUnlisted = true,
        )

        val negotiateResponse: NegotiateResponse = try {
            api.negotiateSync(negotiateRequest)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: retrofit2.HttpException) {
            // 404 = el servidor ya no conoce este device (borrado/reseteado en
            // RomM). El id cacheado quedaba huérfano y TODOS los sync fallaban
            // para siempre. Se re-registra una vez y se reintenta.
            if (e.code() != 404) {
                Log.w(TAG, "Negotiate failed", e)
                return@withContext SyncResult(error = tr("sync.error.negotiation", e.message))
            }
            Log.w(TAG, "Negotiate 404: cached device unknown to server — re-registering")
            settingsDataStore.setSyncDeviceIdString("")
            val freshId = ensureDeviceRegistered(api)
                ?: return@withContext SyncResult(error = tr("sync.error.device_registration_detail"))
            try {
                api.negotiateSync(negotiateRequest.copy(deviceId = freshId))
            } catch (e2: Exception) {
                Log.w(TAG, "Negotiate failed after re-register", e2)
                return@withContext SyncResult(error = tr("sync.error.negotiation", e2.message))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Negotiate failed", e)
            return@withContext SyncResult(error = tr("sync.error.negotiation", e.message))
        }

        // 4. Ejecutar operaciones
        var completed = 0
        var failed = 0
        var autoResolvedConflicts = 0
        val failedRomIds = mutableSetOf<Int>()
        val failures = mutableListOf<FailedOpInfo>()
        val conflicts = mutableListOf<com.davidadrianrg.atril.core.remote.dto.SyncOperation>()

        for (op in negotiateResponse.operations) {
            // Juego borrado mientras el sync estaba en vuelo (o con operaciones
            // pendientes en el servidor): deja de interesar → sin fallo ni
            // conflicto, la vigilancia del save sync lo deja fuera.
            if (romDao.getDownloadedRom(op.romId) == null) continue

            when (op.action) {
                "upload" -> {
                    val save = localSavesMap[op.romId]?.find { it.fileName == op.fileName }
                    val handler = handlerByRom[op.romId]
                    if (save != null && handler != null) {
                        val ok = executeUpload(api, save, op.romId, deviceId, handler)
                        if (ok) {
                            completed++
                            syncedHashStore?.setSyncedHash(op.romId, save.fileName, save.contentHash)
                        } else {
                            failed++
                            failedRomIds.add(op.romId)
                            failures.add(
                                FailedOpInfo(
                                    romId = op.romId,
                                    romName = downloadedRoms.find { it.romId == op.romId }?.name ?: tr("sync.unknown_rom", op.romId),
                                    fileName = op.fileName,
                                    action = tr("sync.failed.action.upload"),
                                    reason = tr("sync.failed.upload_failed"),
                                ),
                            )
                        }
                    } else {
                        failed++
                        failedRomIds.add(op.romId)
                        failures.add(
                            FailedOpInfo(
                                romId = op.romId,
                                romName = downloadedRoms.find { it.romId == op.romId }?.name ?: tr("sync.unknown_rom", op.romId),
                                fileName = op.fileName,
                                action = tr("sync.failed.action.upload"),
                                reason = tr("sync.failed.save_missing"),
                            ),
                        )
                    }
                }
                "download" -> {
                    val rom = downloadedRoms.find { it.romId == op.romId }
                    val handler = handlerByRom[op.romId]
                    val opSaveId = op.saveId
                    if (rom != null && opSaveId != null && handler != null) {
                        val config = platformConfigs[rom.platformSlug]
                        val rawBasePath = resolveSavesBasePath(rom, config, retroArchBase)
                        val effectiveBasePath = stageFor(rawBasePath)
                        // El servidor etiqueta las versiones con slot; el fichero
                        // local debe conservar el nombre canónico del emulador.
                        val localFileName = com.davidadrianrg.atril.core.sync.SaveNames
                            .stripVersionTag(op.fileName)
                        // Copia de seguridad de la copia local antes de pisarla
                        backupLocalSave(op.romId, localFileName, localSavesMap[op.romId], handler)
                        val ok = executeDownload(
                            api = api,
                            saveId = opSaveId,
                            deviceId = deviceId,
                            rom = rom,
                            fileName = op.fileName,
                            savesBasePath = effectiveBasePath,
                            handler = handler,
                            expectedHash = op.serverContentHash,
                        )
                        if (ok) {
                            completed++
                            // Ruta restringida staged: devolver la descarga al original
                            commitStaged(rawBasePath)
                            // Tras un download exitoso, el hash local es el del servidor
                            op.serverContentHash?.let { hash ->
                                syncedHashStore?.setSyncedHash(op.romId, localFileName, hash)
                            }
                        } else {
                            failed++
                            failedRomIds.add(op.romId)
                            failures.add(
                                FailedOpInfo(
                                    romId = op.romId,
                                    romName = downloadedRoms.find { it.romId == op.romId }?.name ?: tr("sync.unknown_rom", op.romId),
                                    fileName = op.fileName,
                                    action = tr("sync.failed.action.download"),
                                    reason = tr("sync.failed.download_failed"),
                                ),
                            )
                        }
                    } else {
                        failed++
                        failedRomIds.add(op.romId)
                        failures.add(
                            FailedOpInfo(
                                romId = op.romId,
                                romName = downloadedRoms.find { it.romId == op.romId }?.name ?: tr("sync.unknown_rom", op.romId),
                                fileName = op.fileName,
                                action = tr("sync.failed.action.download"),
                                reason = tr("sync.failed.rom_not_downloaded"),
                            ),
                        )
                    }
                }
                "conflict" -> {
                    // Política automática si el usuario no quiere decidir uno a uno
                    when (conflictPolicy) {
                        ConflictPolicy.PREFER_LOCAL -> {
                            val save = localSavesMap[op.romId]?.find { it.fileName == op.fileName }
                            val handler = handlerByRom[op.romId]
                            if (save != null && handler != null &&
                                executeUpload(api, save, op.romId, deviceId, handler)
                            ) {
                                completed++
                                autoResolvedConflicts++
                            } else {
                                conflicts.add(op)
                            }
                        }
                        ConflictPolicy.PREFER_SERVER -> {
                            val handler = handlerByRom[op.romId]
                            val rom = downloadedRoms.find { it.romId == op.romId }
                            val saveId = op.saveId
                            if (handler != null && rom != null && saveId != null) {
                                val config = platformConfigs[rom.platformSlug]
                                val rawBase = resolveSavesBasePath(rom, config, retroArchBase)
                                val base = stageFor(rawBase)
                                backupLocalSave(op.romId, op.fileName, localSavesMap[op.romId], handler)
                                if (executeDownload(api, saveId, deviceId, rom, op.fileName, base, handler, op.serverContentHash)) {
                                    completed++
                                    autoResolvedConflicts++
                                    commitStaged(rawBase)
                                } else {
                                    conflicts.add(op)
                                }
                            } else {
                                conflicts.add(op)
                            }
                        }
                        ConflictPolicy.ASK -> {
                            conflicts.add(op)
                            Log.w(TAG, "Conflicto sin resolver: ${op.fileName} para rom ${op.romId}: ${op.reason}")
                        }
                    }
                }
                "no_op" -> {
                    // Ya sincronizado: registrar hash local para que el preview sepa
                    val save = localSavesMap[op.romId]?.find { it.fileName == op.fileName }
                    if (save != null) {
                        syncedHashStore?.setSyncedHash(op.romId, save.fileName, save.contentHash)
                    }
                }
            }
        }

        // 4b. Save states: fuera del negotiate (solo saves). Se suben los que
        // faltan en el servidor y se bajan los que faltan en local; si ambos
        // existen, gana el más reciente.
        val stateUploadedFiles = mutableListOf<String>()
        val stateDownloadedFiles = mutableListOf<String>()
        var statesMoved = 0
        var stateFailures = 0
        for ((romId, allLocal) in localSavesMap) {
            val states = allLocal.filter {
                com.davidadrianrg.atril.core.sync.SaveNames.isStateFile(it.fileName)
            }
            if (states.isEmpty()) continue
            val rom = downloadedRoms.find { it.romId == romId } ?: continue
            val handler = handlerByRom[romId] ?: continue
            val config = platformConfigs[rom.platformSlug]
            val rawBase = resolveSavesBasePath(rom, config, retroArchBase)
            val effectiveBase = stageFor(rawBase)
            val outcome = com.davidadrianrg.atril.core.sync.StateSync.syncRom(
                api = api,
                info = com.davidadrianrg.atril.core.sync.StateSync.RomInfo(
                    romId = rom.romId,
                    romName = rom.name,
                    romFileName = rom.fileName,
                    platformSlug = rom.platformSlug,
                    savesBasePath = effectiveBase,
                ),
                localStates = states,
                handler = handler,
                tempDir = cacheDir,
                backup = { name, file -> backupManager?.backup(romId, name, file) },
                log = { Log.w(TAG, it) },
            )
            statesMoved += outcome.uploaded + outcome.downloaded
            stateUploadedFiles += outcome.uploadedFiles
            stateDownloadedFiles += outcome.downloadedFiles
            if (outcome.downloaded > 0) commitStaged(rawBase)
            stateFailures += outcome.failures.size
            outcome.failures.forEach { f ->
                failedRomIds.add(f.romId)
                failures.add(
                    FailedOpInfo(
                        romId = f.romId,
                        romName = f.romName,
                        fileName = f.fileName,
                        action = tr("sync.failed.action.upload"),
                        reason = f.reason,
                    ),
                )
            }
        }
        completed += statesMoved
        failed += stateFailures

        // 5. Cerrar sesión
        try {
            api.completeSession(
                sessionId = negotiateResponse.sessionId,
                request = SessionCompleteRequest(
                    operationsCompleted = completed,
                    operationsFailed = failed,
                ),
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to complete session", e)
        }

        // 6. Sellar fingerprints de los ROMs cuyo sync terminó sin fallos:
        // en el próximo ciclo, si el save no cambió, se saltará el zipeo.
        for (rom in downloadedRoms) {
            if (failed == 0 || rom.romId !in failedRomIds) {
                val handler = handlerByRom[rom.romId] ?: continue
                val config = platformConfigs[rom.platformSlug]
                val effectiveBasePath = stageFor(resolveSavesBasePath(rom, config, retroArchBase))
                val fp = handler.savesFingerprint(
                    romId = rom.romId,
                    romFileName = rom.fileName,
                    platformSlug = rom.platformSlug,
                    savesBasePath = effectiveBasePath,
                    romLocalPath = rom.localPath,
                )
                if (fp != null) syncedHashStore?.setFingerprint(rom.romId, fp)
            }
        }

        cleanupStaged()

        SyncResult(
            uploaded = negotiateResponse.operations.count { it.action == "upload" } + stateUploadedFiles.size,
            downloaded = negotiateResponse.operations.count { it.action == "download" } + stateDownloadedFiles.size,
            uploadedFiles = negotiateResponse.operations
                .filter { it.action == "upload" }
                .map { op -> downloadedRoms.find { it.romId == op.romId }?.name ?: op.fileName } +
                stateUploadedFiles.map { name ->
                    downloadedRoms.find { rom -> rom.fileName.substringBeforeLast('.') == name.substringBeforeLast('.') }?.name
                        ?: name
                },
            downloadedFiles = negotiateResponse.operations
                .filter { it.action == "download" }
                .map { op -> downloadedRoms.find { it.romId == op.romId }?.name ?: op.fileName } +
                stateDownloadedFiles.map { name ->
                    downloadedRoms.find { rom -> rom.fileName.substringBeforeLast('.') == name.substringBeforeLast('.') }?.name
                        ?: name
                },
            conflicts = conflicts.size,
            autoResolvedConflicts = autoResolvedConflicts,
            conflictDetails = conflicts.map { op ->
                ConflictInfo(
                    romId = op.romId,
                    romName = downloadedRoms.find { it.romId == op.romId }?.name ?: tr("sync.unknown_rom", op.romId),
                    fileName = op.fileName,
                    serverUpdatedAt = op.serverUpdatedAt,
                    reason = op.reason,
                    saveId = op.saveId,
                )
            },
            failedDetails = failures,
            message = buildResultMessage(completed, failed, conflicts.size, pathWarnings),
            // Señales explícitas para la UI: el estado no debe deducirse
            // leyendo el texto del mensaje (que es traducible).
            allSynced = completed == 0 && failed == 0 &&
                conflicts.isEmpty() && pathWarnings.isEmpty(),
            hasWarnings = pathWarnings.isNotEmpty(),
        )
    }

    /**
     * true si el directorio es utilizable: API File, root (teléfonos
     * rooteados) o concesión SAF vigente (selector, Android 11/12).
     */
    private fun isPathReadable(path: String): Boolean =
        SavePathAccess.isUsable(path, appContext)

    /**
     * Pull de saves SOLO de [romId], pensado para el lanzamiento.
     *
     * Reutiliza los mismos helpers que [runSync] (handler, rutas, staging,
     * descarga y backup) pero:
     * - no sube nada, no resuelve conflictos y no sella fingerprints;
     * - no escanea la biblioteca: solo el ROM pedido;
     * - devuelve cuántos saves se escribieron (`0` si no hay servidor, el ROM
     *   no está descargado/excluido o no hay descargas pendientes).
     *
     * Los fallos de red/HTTP se propagan a propósito para que [SavePull] los
     * clasifique; el lanzamiento nunca depende de este resultado.
     *
     * @throws java.io.IOException o `retrofit2.HttpException` si falla la red.
     */
    suspend fun pullRom(romId: Int): Int = withContext(Dispatchers.IO) {
        try {
            val serverUrl = settingsDataStore.getServerUrlBlocking()
            val apiKey = settingsDataStore.getApiKeyBlocking()
            if (serverUrl.isEmpty() || apiKey.isEmpty()) return@withContext 0

            val rom = romDao.getAllDownloadedRomsBlocking().firstOrNull { it.romId == romId }
                ?: return@withContext 0
            if (rom.excludedFromSync) return@withContext 0

            val api = NetworkModule.createApiService(serverUrl, apiKey)
            val deviceId = ensureDeviceRegistered(api) ?: return@withContext 0
            val retroArchBase = settingsDataStore.getRetroArchBasePathBlocking()
            val config = platformDao.getAllPlatformsBlocking().firstOrNull { it.slug == rom.platformSlug }
            val handler = SaveHandlerRegistry.getHandler(
                platformSlug = rom.platformSlug,
                emulatorId = config?.emulatorId,
            )
            val rawBasePath = resolveSavesBasePath(rom, config, retroArchBase)
            val effectiveBasePath = stageFor(rawBasePath)

            val localSaves = handler.findSaves(
                romId = rom.romId,
                romFileName = rom.fileName,
                platformSlug = rom.platformSlug,
                savesBasePath = effectiveBasePath,
                romLocalPath = rom.localPath,
            )
            val clientSaves = localSaves.filterNot { com.davidadrianrg.atril.core.sync.SaveNames.isStateFile(it.fileName) }.map { save ->
                ClientSaveState(
                    romId = rom.romId,
                    fileName = save.fileName,
                    slot = com.davidadrianrg.atril.core.sync.SyncSlots.DEFAULT,
                    contentHash = save.contentHash,
                    updatedAt = formatIso8601(save.lastModified),
                    fileSizeBytes = save.file.length().toInt(),
                )
            }
            val negotiateResponse = api.negotiateSync(
                NegotiateRequest(
                    deviceId = deviceId,
                    saves = clientSaves,
                    romIds = listOf(rom.romId),
                    restoreUnlisted = true,
                ),
            )
            val downloads = negotiateResponse.operations.filter {
                it.action == "download" && it.romId == rom.romId
            }

            var pulled = 0
            for (op in downloads) {
                val saveId = op.saveId ?: continue
                // El servidor etiqueta las versiones con slot; el fichero local
                // conserva el nombre canónico del emulador.
                val localFileName = com.davidadrianrg.atril.core.sync.SaveNames
                    .stripVersionTag(op.fileName)
                backupLocalSave(op.romId, localFileName, localSaves, handler)
                val ok = executeDownload(
                    api = api,
                    saveId = saveId,
                    deviceId = deviceId,
                    rom = rom,
                    fileName = op.fileName,
                    savesBasePath = effectiveBasePath,
                    handler = handler,
                    expectedHash = op.serverContentHash,
                )
                if (ok) {
                    pulled++
                    // Ruta restringida staged: devolver la descarga al original.
                    commitStaged(rawBasePath)
                    op.serverContentHash?.let { hash ->
                        syncedHashStore?.setSyncedHash(op.romId, localFileName, hash)
                    }
                }
            }

            if (downloads.isNotEmpty()) {
                // Cierre de sesión best-effort: nunca debe hacer fallar el pull.
                try {
                    api.completeSession(
                        sessionId = negotiateResponse.sessionId,
                        request = SessionCompleteRequest(
                            operationsCompleted = pulled,
                            operationsFailed = downloads.size - pulled,
                        ),
                    )
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Sesión no cerrada: irrelevante para el lanzamiento.
                }
            }
            pulled
        } catch (e: kotlinx.coroutines.CancellationException) {
            // Timeout o cancelación real: no es un error, no se registra.
            throw e
        } catch (e: Exception) {
            // Se registra y se relanza para que SavePull lo clasifique como
            // Failed; el lanzamiento continúa. Solo el id y la clase de la
            // excepción: el mensaje podría contener una ruta absoluta.
            Log.w(TAG, "Pre-launch save pull failed (rom $romId, ${e.javaClass.simpleName})")
            throw e
        } finally {
            cleanupStaged()
        }
    }

    /** Implementación del puerto del pull previo al lanzamiento. */
    override suspend fun pullNewSaves(romId: Int): Int = pullRom(romId)

    /**
     * Resuelve un conflicto pendiente forzando la dirección elegida por el
     * usuario:
     * - "local": sube la versión local con overwrite (gana este dispositivo).
     * - "server": negocia para obtener el saveId y descarga la versión del
     *   servidor sobrescribiendo la local.
     *
     * @return mensaje descriptivo del resultado.
     */
    suspend fun runConflictResolution(
        romId: Int,
        fileName: String,
        resolution: String,
    ): SyncResult = withContext(Dispatchers.IO) {
        val serverUrl = settingsDataStore.getServerUrlBlocking()
        val apiKey = settingsDataStore.getApiKeyBlocking()
        val retroArchBase = settingsDataStore.getRetroArchBasePathBlocking()

        if (serverUrl.isEmpty() || apiKey.isEmpty()) {
            return@withContext SyncResult(error = tr("common.server_not_configured"))
        }

        val api = NetworkModule.createApiService(serverUrl, apiKey)
        val deviceId = ensureDeviceRegistered(api)
            ?: return@withContext SyncResult(error = tr("sync.error.device_registration"))

        val rom = romDao.getAllDownloadedRomsBlocking().find { it.romId == romId }
            ?: return@withContext SyncResult(error = tr("sync.error.rom_not_downloaded", romId))

        val config = platformDao.getAllPlatformsBlocking().find { it.slug == rom.platformSlug }
        val handler = SaveHandlerRegistry.getHandler(
            platformSlug = rom.platformSlug,
            emulatorId = config?.emulatorId,
        )
        val rawBasePath = resolveSavesBasePath(rom, config, retroArchBase)
        val effectiveBasePath = stageFor(rawBasePath)
        // El servidor etiqueta las versiones con slot; el fichero local usa el
        // nombre canónico del emulador.
        val localFileName = com.davidadrianrg.atril.core.sync.SaveNames.stripVersionTag(fileName)

        when (resolution) {
            "local" -> {
                val saves = handler.findSaves(
                    romId = rom.romId,
                    romFileName = rom.fileName,
                    platformSlug = rom.platformSlug,
                    savesBasePath = effectiveBasePath,
                    romLocalPath = rom.localPath,
                )
                val save = saves.find { it.fileName == localFileName }
                    ?: return@withContext SyncResult(error = tr("sync.error.local_save_not_found", localFileName))

                val ok = executeUpload(api, save, rom.romId, deviceId, handler)
                if (ok) {
                    syncedHashStore?.setSyncedHash(rom.romId, save.fileName, save.contentHash)
                    SyncResult(uploaded = 1, message = tr("sync.conflict.local_uploaded", localFileName))
                } else {
                    SyncResult(error = tr("sync.error.upload_failed", localFileName))
                }
            }
            "server" -> {
                // Negociar para descubrir el saveId del servidor para este save
                val localSaves = handler.findSaves(
                    romId = rom.romId,
                    romFileName = rom.fileName,
                    platformSlug = rom.platformSlug,
                    savesBasePath = effectiveBasePath,
                    romLocalPath = rom.localPath,
                )
                val clientSaves = localSaves.filterNot { com.davidadrianrg.atril.core.sync.SaveNames.isStateFile(it.fileName) }.map { save ->
                    ClientSaveState(
                        romId = rom.romId,
                        fileName = save.fileName,
                        slot = com.davidadrianrg.atril.core.sync.SyncSlots.DEFAULT,
                        contentHash = save.contentHash,
                        updatedAt = formatIso8601(save.lastModified),
                        fileSizeBytes = save.file.length().toInt(),
                    )
                }
                val negotiateResponse = try {
                    api.negotiateSync(NegotiateRequest(deviceId = deviceId, saves = clientSaves))
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    return@withContext SyncResult(error = tr("sync.error.negotiation", e.message))
                }

                val op = negotiateResponse.operations.find {
                    it.romId == rom.romId &&
                        com.davidadrianrg.atril.core.sync.SaveNames
                            .stripVersionTag(it.fileName)
                            .equals(localFileName, ignoreCase = true)
                } ?: return@withContext SyncResult(
                    error = tr("sync.error.no_server_operation", localFileName),
                )

                val saveId = op.saveId
                    ?: return@withContext SyncResult(error = tr("sync.error.no_save_id", localFileName))

                // Copia de seguridad de la copia local antes de pisarla
                backupLocalSave(rom.romId, localFileName, localSaves, handler)

                val ok = executeDownload(
                    api = api,
                    saveId = saveId,
                    deviceId = deviceId,
                    rom = rom,
                    fileName = localFileName,
                    savesBasePath = effectiveBasePath,
                    handler = handler,
                    expectedHash = op.serverContentHash,
                )
                if (ok) {
                    commitStaged(rawBasePath)
                    op.serverContentHash?.let { hash ->
                        syncedHashStore?.setSyncedHash(rom.romId, localFileName, hash)
                    }
                    try {
                        api.completeSession(
                            sessionId = negotiateResponse.sessionId,
                            request = SessionCompleteRequest(operationsCompleted = 1),
                        )
                    } catch (_: Exception) {}
                    SyncResult(downloaded = 1, message = tr("sync.conflict.server_restored", localFileName))
                } else {
                    SyncResult(error = tr("sync.error.download_failed", localFileName))
                }
            }
            else -> SyncResult(error = tr("sync.error.unknown_resolution", resolution))
        }.also { cleanupStaged() }
    }

    /**
     * Guarda una copia de seguridad de la copia local de un save justo antes
     * de que una descarga del servidor la sobrescriba (blob preparado por el
     * handler, restaurable vía extractDownload).
     */
    private suspend fun backupLocalSave(
        romId: Int,
        fileName: String,
        saves: List<LocalSave>?,
        handler: SaveHandler,
    ) {
        val manager = backupManager ?: return
        val local = saves?.find { it.fileName == fileName } ?: return
        runCatching { manager.backup(romId, fileName, handler.prepareForUpload(local)) }
    }

    /**
     * Restaura una copia de seguridad de save sobre su ubicación original
     * (para la UI de historial de copias del detalle de juego).
     */
    suspend fun restoreBackup(romId: Int, fileName: String, backupFile: File): Boolean =
        withContext(Dispatchers.IO) {
            val rom = romDao.getAllDownloadedRomsBlocking().find { it.romId == romId }
                ?: return@withContext false
            val config = platformDao.getAllPlatformsBlocking().find { it.slug == rom.platformSlug }
            val handler = SaveHandlerRegistry.getHandler(rom.platformSlug, config?.emulatorId)
            val retroArchBase = settingsDataStore.getRetroArchBasePathBlocking()
            val rawBase = resolveSavesBasePath(rom, config, retroArchBase)
            val staged = SavePathAccess.stage(rawBase, File(cacheDir, "save_stage"), appContext)
            val ok = runCatching {
                handler.extractDownload(
                    tempFile = backupFile,
                    romFileName = rom.fileName,
                    platformSlug = rom.platformSlug,
                    savesBasePath = staged.dir.path,
                    targetFileName = fileName,
                )
            }.getOrDefault(false)
            if (ok) SavePathAccess.commit(staged, appContext)
            SavePathAccess.cleanup(staged, appContext)
            ok
        }

    private fun resolveSavesBasePath(
        rom: com.davidadrianrg.atril.data.local.entity.DownloadedRomEntity,
        config: com.davidadrianrg.atril.data.local.entity.PlatformEntity?,
        retroArchBase: String,
    ): String {
        rom.savesPathOverride?.takeIf { it.isNotBlank() }?.let { return it }
        config?.savesPathOverride?.takeIf { it.isNotBlank() }?.let { return it }
        val emulatorId = config?.emulatorId
            ?: SaveHandlerRegistry.getDefaultEmulator(rom.platformSlug).id
        // Varias rutas candidatas por emulador (paquetes alternativos, layouts
        // por core, retroarch.cfg): elegir la que existe y tiene contenido.
        return AndroidSavePathResolver.resolveDefault(
            emulatorId = emulatorId,
            platformSlug = rom.platformSlug,
            retroArchBase = retroArchBase,
            context = appContext,
        )
    }

    private suspend fun ensureDeviceRegistered(api: RomMApiService): String? {
        val cached = settingsDataStore.getSyncDeviceIdStringBlocking()
        if (!cached.isNullOrBlank()) return cached

        val registered = try {
            api.registerDevice(
                DeviceRegistrationRequest(
                    name = "${Build.MANUFACTURER} ${Build.MODEL}",
                    platform = "android",
                    hostname = Build.DEVICE,
                ),
            )
        } catch (e: retrofit2.HttpException) {
            Log.e(TAG, "Device registration HTTP ${e.code()}: ${e.message()}", e)
            null
        } catch (e: Exception) {
            Log.e(TAG, "Device registration failed", e)
            null
        }

        if (registered != null) {
            settingsDataStore.setSyncDeviceIdString(registered.deviceId)
            return registered.deviceId
        }

        // Some RomM deployments forbid POST /api/devices even with devices.write.
        // Reusing an existing device keeps save sync working instead of failing
        // before it even starts.
        val existing = runCatching { api.getDevices() }.getOrNull()
        val picked = existing?.let {
            com.davidadrianrg.atril.core.sync.DeviceSelector.pickExisting(it)
        }
        if (picked == null) {
            Log.w(TAG, "No existing device to reuse after registration failure")
            return null
        }
        Log.i(TAG, "Reusing existing RomM device '${picked.name}' (${picked.id})")
        settingsDataStore.setSyncDeviceIdString(picked.id)
        return picked.id
    }

    private suspend fun executeUpload(
        api: RomMApiService,
        save: LocalSave,
        romId: Int,
        deviceId: String,
        handler: SaveHandler,
    ): Boolean = com.davidadrianrg.atril.core.sync.SyncTransfers.upload(
        api = api, save = save, romId = romId, deviceId = deviceId, handler = handler,
        log = { Log.w(TAG, it) },
    )

    private suspend fun executeDownload(
        api: RomMApiService,
        saveId: Int,
        deviceId: String,
        rom: com.davidadrianrg.atril.data.local.entity.DownloadedRomEntity,
        fileName: String,
        savesBasePath: String,
        handler: SaveHandler,
        expectedHash: String?,
    ): Boolean {
        // Override a fichero concreto: el save descargado va DIRECTO a ese
        // fichero (con copia de seguridad previa), sin pasar por el handler
        // de la plataforma (que lo colocaría en su carpeta por defecto).
        val overrideFile = fileOverrideOf(rom)
        if (overrideFile != null) {
            return runCatching {
                val body = api.downloadSave(saveId, deviceId)
                val temp = File(cacheDir, "file_override_${rom.romId}.tmp")
                try {
                    body.byteStream().use { input -> temp.outputStream().use { input.copyTo(it) } }
                    expectedHash?.let { expected ->
                        val local = com.davidadrianrg.atril.core.sync.SyncIntegrity
                            .contentHash(temp)
                        if (!local.equals(expected, ignoreCase = true)) {
                            error(tr("android.downloads.error_corrupt"))
                        }
                    }
                    backupManager?.backup(rom.romId, overrideFile.name, overrideFile)
                    java.nio.file.Files.move(
                        temp.toPath(),
                        overrideFile.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    )
                } finally {
                    temp.delete()
                }
                true
            }.getOrElse { e ->
                Log.w(TAG, "Download to file override failed: ${e.message}")
                false
            }
        }
        return com.davidadrianrg.atril.core.sync.SyncTransfers.download(
            api = api, saveId = saveId, deviceId = deviceId, romId = rom.romId,
            romFileName = rom.fileName, platformSlug = rom.platformSlug, fileName = fileName,
            savesBasePath = savesBasePath, handler = handler, cacheDir = cacheDir,
            expectedHash = expectedHash, log = { Log.w(TAG, it) },
        )
    }

    private fun buildResultMessage(
        completed: Int,
        failed: Int,
        conflicts: Int,
        pathWarnings: List<String> = emptyList(),
    ): String {
        val parts = mutableListOf<String>()
        if (completed > 0) parts.add(tr("sync.result.completed", completed))
        if (failed > 0) parts.add(tr("sync.result.failed", failed))
        if (conflicts > 0) parts.add(tr("sync.result.conflicts", conflicts))
        if (pathWarnings.isNotEmpty()) {
            val shown = pathWarnings.take(3).joinToString(", ") +
                if (pathWarnings.size > 3) {
                    " " + tr("android.sync.result.more_paths", pathWarnings.size - 3)
                } else {
                    ""
                }
            parts.add(tr("android.sync.result.path_warnings", pathWarnings.size, shown))
        }
        return if (parts.isEmpty()) tr("sync.result.all_synced") else parts.joinToString(" · ")
    }
    companion object {
        private const val TAG = "SyncCoordinator"

        /** Tope de rutas ilegibles detalladas en el mensaje de resultado. */
        private const val MAX_PATH_WARNINGS = 10

        private fun formatIso8601(millis: Long): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            return sdf.format(Date(millis))
        }
    }
}

data class SyncResult(
    val uploaded: Int = 0,
    val downloaded: Int = 0,
    /** Nombres (rom/save) de los saves subidos, para la UI. */
    val uploadedFiles: List<String> = emptyList(),
    /** Nombres (rom/save) de los saves descargados, para la UI. */
    val downloadedFiles: List<String> = emptyList(),
    val conflicts: Int = 0,
    val autoResolvedConflicts: Int = 0,
    val conflictDetails: List<ConflictInfo> = emptyList(),
    val failedDetails: List<FailedOpInfo> = emptyList(),
    val message: String? = null,
    val error: String? = null,
    /** No hubo nada que hacer (ni subidas, ni bajadas, ni fallos ni avisos). */
    val allSynced: Boolean = false,
    /** El resultado trae avisos (p. ej. rutas de saves configuradas ilegibles). */
    val hasWarnings: Boolean = false,
) {
    val isSuccess: Boolean get() = error == null
}

/**
 * Detalle de una operación de sync que falló, para mostrar en la UI.
 */
data class FailedOpInfo(
    val romId: Int,
    val romName: String,
    val fileName: String,
    val action: String,
    val reason: String,
)

/**
 * Detalle de un conflicto detectado durante la negociación: la copia local
 * y la del servidor difieren y ambas son más recientes que la última
 * sincronización conocida.
 */
data class ConflictInfo(
    val romId: Int,
    val romName: String,
    val fileName: String,
    val serverUpdatedAt: String?,
    val reason: String?,
    val saveId: Int?,
)
