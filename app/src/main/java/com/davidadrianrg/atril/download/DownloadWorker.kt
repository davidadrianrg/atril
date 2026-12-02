package com.davidadrianrg.atril.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.davidadrianrg.atril.data.local.RomSyncDatabase
import com.davidadrianrg.atril.data.local.SettingsDataStore
import com.davidadrianrg.atril.data.local.entity.DownloadedRomEntity
import com.davidadrianrg.atril.core.i18n.tr
import com.davidadrianrg.atril.core.remote.NetworkModule
import com.davidadrianrg.atril.core.remote.RomMApiService
import com.davidadrianrg.atril.core.download.PartialDownload
import com.davidadrianrg.atril.core.download.PathMapper
import com.davidadrianrg.atril.core.download.ZipStreamExtractor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody
import retrofit2.HttpException
import java.io.File
import java.io.IOException
import java.util.Locale

/**
 * WorkManager CoroutineWorker that downloads a single ROM from the RomM server.
 *
 * Handles two streaming modes:
 * 1. **Normal download** (Content-Length > 0): streams bytes to `<file>.part`
 *    with progress reporting and renames it atomically to the final name only
 *    after the hash check ([PartialDownload]). Supports auto-resume via HTTP
 *    `Range` header — if a partial from a previous interrupted run exists, the
 *    worker asks the server for the remaining bytes (HTTP 206) and appends
 *    them. If the server returns 200 (no range support / file changed) the
 *    worker re-downloads from scratch.
 * 2. **mod_zip stream** (Content-Length = -1): RomM dynamically zips multi-file
 *    ROMs on the fly. The worker switches to indeterminate progress and extracts
 *    the zip stream directly into the platform folder. No hash verification is
 *    possible in this mode (mod_zip exposes no per-entry CRCs and the single
 *    target file never exists on disk), so it is skipped.
 *
 * Concurrency (the user's "maxConcurrentDownloads" setting, 1-5) is enforced by
 * a process-wide [Semaphore] kept in the [companion object]. See
 * [syncConcurrencyLimit] for details.
 */
class DownloadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    /** True cuando streamToDisk terminó: el fichero ya está completo y no se borra. */
    @Volatile
    private var streamCompleted = false

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val workStartedAtMs = System.currentTimeMillis()
        val romId = inputData.getInt(KEY_ROM_ID, -1)
        DownloadCancelRegistry.clear(romId)
        val romName = inputData.getString(KEY_ROM_NAME) ?: return@withContext Result.failure()
        val fileName = inputData.getString(KEY_FILE_NAME) ?: return@withContext Result.failure()
        val platformId = inputData.getInt(KEY_PLATFORM_ID, -1)
        val platformSlug = inputData.getString(KEY_PLATFORM_SLUG) ?: return@withContext Result.failure()

        if (romId < 0 || platformId < 0) return@withContext Result.failure()

        // Nombre de carpeta saneado con la regla única de PlatformSlug. Un slug
        // no vacío pero inválido se rechaza aquí, antes de crear ninguna
        // carpeta; un slug ausente o vacío sigue siendo el centinela "unknown".
        // El valor hostil no se devuelve en el fallo: solo un mensaje clasificado.
        val platformDirName = PathMapper.platformDirName(platformSlug)
            ?: return@withContext Result.failure(workDataOf(
                KEY_ROM_ID to romId,
                KEY_ROM_NAME to romName,
                KEY_FILE_NAME to fileName,
                KEY_ERROR_MESSAGE to tr("library.invalid_platform"),
            ))

        // Read configuration directly from storage (API key lives in
        // EncryptedSharedPreferences — never passed through WorkManager Data).
        val dataStore = SettingsDataStore.get(applicationContext)
        // Destino: si el WorkRequest trae ruta explícita (modo dos rutas o
        // retry que conserva su destino) se usa; si no, la raíz configurada.
        val romsRootPath = inputData.getString(KEY_ROMS_ROOT_PATH)
            ?.takeIf { it.isNotBlank() }
            ?: dataStore.getRomsRootPathBlocking()
        val apiKey = dataStore.getApiKeyBlocking()
        val serverUrl = dataStore.getServerUrlBlocking().ifEmpty {
            inputData.getString(KEY_SERVER_URL) ?: return@withContext Result.failure()
        }
        val maxConcurrent = dataStore.getMaxConcurrentDownloadsBlocking()

        if (apiKey.isEmpty()) return@withContext Result.failure()

        // Ensure target platform directory exists
        PathMapper.ensurePlatformDir(romsRootPath, platformDirName)

        // ── Space check: fail fast if the target volume can't hold the ROM ──
        // The API doesn't expose file size upfront for all endpoints, so we
        // estimate from the Content-Length of a HEAD-ish first response below.
        // Here we only guard the resume case: if a partial already occupies
        // more than the free space, abort before wasting bytes.
        val targetFileForSpace = PathMapper.getRomFile(romsRootPath, platformDirName, fileName)
        val spaceCheck = hasEnoughSpace(targetFileForSpace.parentFile, neededBytes = -1L)
        if (spaceCheck == SpaceCheck.NO_STORAGE) {
            return@withContext failure(tr("android.downloads.error_no_space"))
        }

        // Build API client for this download
        val apiService = NetworkModule.createApiService(serverUrl, apiKey)

        // Start foreground service notification (safe for Android 14+)
        createNotificationChannel()
        try {
            val foreInfo = createForegroundInfo(romId, romName, 0, indeterminate = true)
            setForeground(foreInfo)
        } catch (e: Exception) {
            Log.w(TAG, "Could not start foreground service (notification permission denied?)", e)
        }

        reportProgress(0, false, romId, romName, fileName, platformSlug)

        // Make sure the global semaphore reflects the latest user setting,
        // then acquire a permit for the entire duration of the network call.
        syncConcurrencyLimit(maxConcurrent)

        return@withContext try {
            currentSemaphore.withPermit {
                performDownload(
                    apiService, romsRootPath, fileName, romId, romName,
                    platformSlug, platformDirName,
                    expectedHash = inputData.getString(KEY_FILE_HASH),
                )
            }
        } catch (e: CancellationException) {
            // Cancelación del usuario: borrar el parcial. Otras paradas (red,
            // restricciones) lo conservan para reanudar.
            if (!streamCompleted && DownloadCancelRegistry.consumeUserCancel(romId, workStartedAtMs)) {
                deletePartialFile(
                    PartialDownload.partFileFor(PathMapper.getRomFile(romsRootPath, platformDirName, fileName)),
                )
            }
            throw e
        } catch (e: HttpException) {
            when (e.code()) {
                401, 403 -> {
                    Log.w(TAG, "Auth error downloading '$romName': HTTP ${e.code()} — API key inválida")
                    failure(tr("android.downloads.error_auth", e.code()))
                }
                404 -> {
                    Log.w(TAG, "ROM not found on server: '$romName' (HTTP 404)")
                    failure(tr("android.downloads.error_not_found"))
                }
                in 500..599 -> {
                    Log.w(TAG, "Server error HTTP ${e.code()} for '$romName', attempt $runAttemptCount")
                    if (runAttemptCount < 3) Result.retry() else failure(tr("android.downloads.error_server", e.code()))
                }
                else -> {
                    Log.w(TAG, "HTTP ${e.code()} for '$romName', attempt $runAttemptCount")
                    if (runAttemptCount < 3) Result.retry() else failure(tr("download.http_error", e.code()))
                }
            }
        } catch (e: ResumeStalledException) {
            // La reanudación 206 va anormalmente lenta: se descarta el parcial
            // y el siguiente intento será una descarga completa a toda velocidad.
            Log.w(TAG, "Resume stalled at ${e.avgBps / 1024} KB/s — discarding partial and retrying fresh")
            deletePartialFile(
                PartialDownload.partFileFor(PathMapper.getRomFile(romsRootPath, platformDirName, fileName)),
            )
            if (runAttemptCount < 2) Result.retry() else failure(tr("android.downloads.error_network", (e.message ?: "")))
        } catch (e: IOException) {
            Log.w(TAG, "IO error downloading '$romName', attempt $runAttemptCount", e)
            if (runAttemptCount < 10) {
                Result.retry()
            } else {
                failure(
                    tr("android.downloads.error_network", e.message ?: tr("android.downloads.connection_interrupted")),
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unexpected error downloading '$romName'", e)
            failure(tr("android.downloads.error_unexpected", e.message ?: tr("android.downloads.unknown_reason")))
        }
    }

    /**
     * Identidad completa de la descarga (sale de [inputData]). Va en el
     * progreso, el éxito y el fallo: una vez terminado el trabajo
     * `WorkInfo.progress` está vacío, y sin esto «Reintentar» encolaba
     * `romId = -1` (fallo inmediato), sin hash ni id de plataforma.
     */
    private fun identity(): Array<Pair<String, Any?>> = identityOf(inputData)

    /** Fallo definitivo con la identidad completa y un mensaje para la UI. */
    private fun failure(message: String): Result =
        Result.failure(workDataOf(*identity(), KEY_ERROR_MESSAGE to message))

    /**
     * Performs the actual HTTP download with auto-resume support.
     *
     * Steps:
     * 1. If a partial file already exists on disk, send `Range: bytes=N-`.
     * 2. Inspect the HTTP status code:
     *    - **416 Range Not Satisfiable**: the local file is already complete.
     *    - **206 Partial Content**: append the missing bytes (resume).
     *    - **200 OK**: server ignored Range (or doesn't support it); re-download
     *      from scratch.
     * 3. If `Content-Length == -1` and the response is 200 (not 206), treat as
     *    mod_zip stream and extract on the fly.
     *
     * On network failure the partial file is **always kept** (fresh and resume
     * mode alike) so the next attempt continues from the largest offset —
     * critical for multi-GB ROMs over unstable Wi-Fi.
     *
     * @param platformSlug slug original: identidad para progreso, notificaciones
     *   y la fila persistida (nunca se usa en rutas).
     * @param platformDirName nombre de carpeta ya saneado por
     *   [PathMapper.platformDirName]; es el único valor usado para construir
     *   rutas.
     */
    private suspend fun performDownload(
        apiService: RomMApiService,
        romsRootPath: String,
        fileName: String,
        romId: Int,
        romName: String,
        platformSlug: String,
        platformDirName: String,
        expectedHash: String? = null,
    ): Result {
        val targetFile = PathMapper.getRomFile(romsRootPath, platformDirName, fileName)

        // Offset de reanudación: los bytes viven en `<fichero>.part` (o, en
        // parciales de versiones anteriores, en el nombre final). El ROM solo
        // recibe su nombre definitivo tras completar y verificar.
        val resumePoint = PartialDownload.resumePoint(targetFile)
        val partialBytes = resumePoint.bytes
        val rangeHeader = if (partialBytes > 0L) "bytes=$partialBytes-" else null

        val response = apiService.downloadRom(romId, fileName, rangeHeader)
        val contentLength = response.body()?.contentLength() ?: -1L
        val isPartialResponse = response.code() == 206

        // ── Space check con tamaño conocido: aborta antes de escribir nada ──
        if (contentLength > 0L) {
            val alreadyOnDisk = if (isPartialResponse) partialBytes else 0L
            val missing = contentLength - alreadyOnDisk
            if (missing > 0L) {
                when (hasEnoughSpace(targetFile.parentFile, neededBytes = missing)) {
                    SpaceCheck.NO_STORAGE -> {
                        runCatching { response.body()?.close() }
                        return failure(tr("android.downloads.error_insufficient_space", formatBytes(missing)))
                    }
                    SpaceCheck.LOW_SPACE -> {
                        Log.w(TAG, "Low storage downloading '$romName' (needs ${formatBytes(missing)}) — proceeding")
                    }
                    SpaceCheck.OK -> {}
                }
            }
        }

        // Cierto si el contenido llegó como stream zip (mod_zip) extraído
        // directamente a la carpeta de la plataforma (ROM multi-archivo). En
        // ese modo NO existe targetFile en disco y mod_zip no expone CRCs por
        // entrada, así que la verificación de hash posterior debe saltarse.
        var wasZipStream = false
        // Digest incremental: se alimenta con los mismos bytes que se escriben
        // a disco durante streamToDisk, así el hash final está listo al llegar
        // al 100% sin reeler el fichero desde la microSD (en una ROM de 4 GB a
        // ~30 MB/s de lectura esa relectura eran 1-2 min "colgados" al 100%).
        var incrementalDigest: java.security.MessageDigest? = null
        // Fichero con todos los bytes antes de publicarlo con el nombre final:
        // normalmente el `.part`; el propio destino si era un heredado completo.
        var completedFile: File = resumePoint.file

        return try {
            when {
                response.code() == 416 -> {
                    // El local ya tiene todos los bytes que el servidor ofrece
                    if (partialBytes <= 0L) throw IOException(tr("download.http_error", 416))
                    Log.i(TAG, "Server says 416 — local file already complete ($partialBytes bytes)")
                }
                contentLength <= 0L && response.code() == 200 -> {
                    // mod_zip: Content-Length = -1, stream comprimido al vuelo
                    reportProgress(0, true, romId, romName, fileName, platformSlug)
                    extractZipStream(
                        response.body()!!,
                        PathMapper.getPlatformDir(romsRootPath, platformDirName),
                    )
                    // Un parcial de fichero único ya no sirve: el servidor lo sirve como zip.
                    PartialDownload.discard(targetFile)
                    wasZipStream = true
                }
                else -> {
                    val body = response.body() ?: throw IOException(tr("android.downloads.error_empty_body", response.code()))
                    // Total esperado: bytes ya en disco + los que faltan (206)
                    // o Content-Length completo (200).
                    val offset = if (isPartialResponse) partialBytes else 0L
                    val totalBytes = if (isPartialResponse) partialBytes + contentLength else contentLength
                    if (isPartialResponse) {
                        Log.i(TAG, "Resuming '$romName' at $partialBytes bytes ($contentLength remaining)")
                    }
                    // Solo se puede hashear incrementalmente una descarga
                    // completa desde cero (200). En resume (206) el digest no
                    // vio los primeros bytes: se cae a la verificación clásica.
                    if (expectedHash != null && !isPartialResponse) {
                        val algo = detectHashAlgorithm(expectedHash)
                        if (algo != null) {
                            incrementalDigest = java.security.MessageDigest.getInstance(algo)
                        }
                    }
                    val partFile = PartialDownload.prepareAppend(resumePoint, targetFile, resume = isPartialResponse)
                    completedFile = partFile
                    streamToDisk(body, partFile, totalBytes, offset,
                        romId, romName, fileName, platformSlug,
                        digest = incrementalDigest,
                        isResume = isPartialResponse)
                    streamCompleted = true
                }
            }

            // ── Verificación de integridad: hash local vs hash del servidor ──
            // RomM expone el hash del fichero (MD5 o SHA-1 según su config).
            // Solo verificamos si el servidor lo conoce: detecta resumes
            // desalineados y transferencias corruptas antes de que el usuario
            // descubra el ROM roto dentro del emulador.
            var verificationFailure: Result? = null
            // La verificación de integridad SOLO aplica a descargas de fichero
            // único (streamToDisk escribió targetFile). En modo zip-stream el
            // contenido se extrajo como varios ficheros y targetFile —el ".zip"
            // teórico— nunca existió en disco: hashearlo lanzaría
            // FileNotFoundException y marcaría como fallida una descarga que en
            // realidad se extrajo correctamente (bug de los ROMs multi-archivo:
            // PS1 multidisco, cue+bin, Switch con traducción…).
            if (expectedHash != null && !wasZipStream) {
                val hashAlgo = detectHashAlgorithm(expectedHash)
                if (hashAlgo != null) {
                    // Con digest incremental el hash ya está calculado (se
                    // alimentó durante la descarga): cero relectura. Sin él
                    // (resume 206), se calcula releyendo el fichero.
                    val localHash = if (incrementalDigest != null) {
                        incrementalDigest!!.digest().joinToString("") { "%02x".format(it) }
                    } else {
                        reportProgress(
                            progress = 100, indeterminate = true,
                            romId = romId, romName = romName,
                            fileName = fileName, platformSlug = platformSlug,
                            downloadedBytes = completedFile.length(), totalBytes = 0L,
                            progressText = tr("android.downloads.verifying_integrity"),
                        )
                        withContext(Dispatchers.IO) {
                            computeFileHash(completedFile, hashAlgo)
                        }
                    }
                    if (!localHash.equals(expectedHash, ignoreCase = true)) {
                        Log.e(TAG, "Hash mismatch for '$romName': expected=$expectedHash got=$localHash — deleting corrupt file")
                        completedFile.delete()
                        verificationFailure = failure(tr("android.downloads.error_corrupt"))
                    } else {
                        Log.i(TAG, "Hash OK for '$romName' ($hashAlgo)")
                    }
                } else {
                    Log.w(TAG, "Unknown hash format '${expectedHash.take(8)}…' for '$romName' — skipping verification")
                }
            }

            if (verificationFailure != null) {
                verificationFailure
            } else {

            // Completo y verificado: ahora sí recibe su nombre definitivo
            // (renombrado atómico; sustituye una versión anterior del ROM).
            if (!wasZipStream) PartialDownload.commit(completedFile, targetFile)

            // Persist download record in Room so UI shows the checkmark.
            // En re-descargas la fila ya existe: conservar la config de sync
            // por juego (ruta de saves / exclusión), que REPLACE borraría.
            val db = RomSyncDatabase.getDatabase(applicationContext)
            val existing = db.romDao().getDownloadedRom(romId)
            // Un reintento de una tarea antigua puede no traer el id: se
            // recupera de la fila previa o de la plataforma por slug, para que
            // la fila no quede con platformId = 0 (RomDao no la encontraría).
            val platformId = inputData.getInt(KEY_PLATFORM_ID, 0).takeIf { it > 0 }
                ?: existing?.platformId?.takeIf { it > 0 }
                ?: runCatching {
                    db.platformDao().getAllPlatformsBlocking().firstOrNull { it.slug == platformSlug }?.id
                }.getOrNull()
                ?: 0
            db.romDao().insertDownloadedRom(
                DownloadedRomEntity(
                    romId = romId,
                    name = romName,
                    fileName = fileName,
                    platformId = platformId,
                    platformSlug = platformSlug,
                    localPath = targetFile.absolutePath,
                    fileSizeBytes = targetFile.length(),
                    savesPathOverride = existing?.savesPathOverride,
                    excludedFromSync = existing?.excludedFromSync ?: false,
                ),
            )

            // ── Auto-vínculo con la app Android: leer el package del APK ──
            // Así, cuando el usuario borra el APK tras instalarlo, el juego ya
            // está vinculado y lanza la app sin configurar nada a mano.
            if (com.davidadrianrg.atril.core.launch.LaunchTargetResolver.APK_PLATFORMS.contains(
                    com.davidadrianrg.atril.core.launch.LaunchPlatforms.canonical(platformSlug),
                ) && targetFile.isFile
            ) {
                runCatching {
                    val pm = applicationContext.packageManager
                    val info = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageArchiveInfo(targetFile.absolutePath, 0)
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageArchiveInfo(targetFile.absolutePath, 0)
                    }
                    if (!info?.packageName.isNullOrBlank()) {
                        com.davidadrianrg.atril.data.local.SettingsDataStore.get(applicationContext)
                            .setInstalledLink(romId, info!!.packageName)
                        Log.i(TAG, "Auto-linked $romName → ${info!!.packageName}")
                    }
                }
            }

            // Media genérica del juego (opcional, desactivada por defecto): trabajo aparte,
            // nunca afecta al resultado de la descarga del ROM.
            runCatching {
                if (com.davidadrianrg.atril.data.local.SettingsDataStore.get(applicationContext)
                        .getMediaDownloadEnabledBlocking()
                ) {
                    com.davidadrianrg.atril.data.metadata.GameMediaWorker.enqueue(applicationContext, romId)
                }
            }

            // Medio físico automático (opcional, solo con el launcher en modo físico).
            runCatching {
                val st = com.davidadrianrg.atril.data.local.SettingsDataStore.get(applicationContext)
                if (st.getAutoPhysicalMediaBlocking() && st.getLauncherDefaultDisplayBlocking() == "physical") {
                    com.davidadrianrg.atril.data.metadata.AutoPhysicalMediaWorker.enqueue(applicationContext, romId, romName)
                }
            }

            Result.success(workDataOf(
                *identity(),
                KEY_LOCAL_PATH to targetFile.absolutePath,
            ))
            }
        } finally {
            // Defensive close: streamToDisk / extractZipStream already close
            // the underlying InputStream via `use {}`, but ensure the body is
            // released even on early exceptions.
            runCatching { response.body()?.close() }
            runCatching { response.raw().close() }
        }
    }

    /**
     * Builds progress Data with ALL metadata fields so that DownloadManager can
     * read rom info from WorkInfo.progress without relying on inputData.
     * Also updates the foreground notification with current progress.
     *
     * @param downloadedBytes bytes ya escritos en disco (incluye offset de resume)
     * @param totalBytes tamaño total esperado del fichero
     * @param speedBps velocidad de transferencia en bytes/segundo
     */
    @Volatile
    private var lastForegroundAtMs = 0L

    private suspend fun reportProgress(
        progress: Int,
        indeterminate: Boolean,
        romId: Int,
        romName: String,
        fileName: String,
        platformSlug: String,
        downloadedBytes: Long = 0L,
        totalBytes: Long = 0L,
        speedBps: Long = 0L,
        progressText: String? = null,
        forceForeground: Boolean = false,
    ) {
        setProgress(workDataOf(
            *identity(),
            KEY_PROGRESS to progress,
            KEY_INDETERMINATE to indeterminate,
            KEY_PROGRESS_TEXT to progressText,
            KEY_ROM_ID to romId,
            KEY_ROM_NAME to romName,
            KEY_FILE_NAME to fileName,
            KEY_PLATFORM_SLUG to platformSlug,
            KEY_DOWNLOADED_BYTES to downloadedBytes,
            KEY_TOTAL_BYTES to totalBytes,
            KEY_SPEED_BPS to speedBps,
        ))

        // Actualizar la notificación en primer plano es una llamada binder a
        // SystemUI: hacerlo en CADA update (2/s) hundía el throughput (~0,35
        // MB/s medidos vs 31 MB/s de red). Se limita a 1 vez cada 2 s; el
        // progreso fino va por setProgress (barato).
        val now = System.currentTimeMillis()
        if (forceForeground || now - lastForegroundAtMs >= 2_000L) {
            lastForegroundAtMs = now
            try {
                val foreInfo = createForegroundInfo(romId, romName, progress, indeterminate, downloadedBytes, totalBytes, speedBps)
                setForeground(foreInfo)
            } catch (e: Exception) {
                // Notification permission may have been revoked mid-download
            }
        }
    }

    /**
     * Creates the [ForegroundInfo] with a notification showing download
     * progress, downloaded/total MB and transfer speed.
     */
    private fun createForegroundInfo(
        romId: Int,
        romName: String,
        progress: Int,
        indeterminate: Boolean,
        downloadedBytes: Long = 0L,
        totalBytes: Long = 0L,
        speedBps: Long = 0L,
    ): ForegroundInfo {
        val detail = buildString {
            if (totalBytes > 0L) {
                append(formatBytes(downloadedBytes))
                append(" / ")
                append(formatBytes(totalBytes))
                if (speedBps > 0L) {
                    append(" · ")
                    append(formatSpeed(speedBps))
                }
            }
        }.ifEmpty { tr("common.downloading") }

        val notification = NotificationCompat.Builder(applicationContext, NOTIFICATION_CHANNEL_ID)
            .setContentTitle(tr("app.snackbar.downloading", romName))
            .setContentText(detail)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .apply {
                if (indeterminate || progress == 0) {
                    setProgress(0, 0, true) // indeterminate
                } else {
                    setProgress(100, progress, false)
                }
            }
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Android 14+ requires explicit foreground service type
            ForegroundInfo(
                notificationIdFor(romId),
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            ForegroundInfo(notificationIdFor(romId), notification)
        }
    }

    /**
     * ID de notificación único por ROM: descargas paralelas de juegos
     * distintos muestran CADA UNA su notificación con su progreso. Antes el
     * ID era fijo (1001) y todos los workers se pisaban la misma notificación
     * — con 2-3 juegos a la vez solo se veía el último en reportar.
     */
    private fun notificationIdFor(romId: Int): Int = NOTIFICATION_ID_BASE + romId

    /** 1536 B → "1.5 KB"; 5 GB ROMs → "4.7 GB" */
    private fun formatBytes(bytes: Long): String {
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.1f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }

    /** 1_500_000 B/s → "1.4 MB/s" */
    private fun formatSpeed(bytesPerSecond: Long): String {
        return formatBytes(bytesPerSecond) + "/s"
    }

    // ── Disk space check ────────────────────────────────────────────────

    /** Resultado de comprobar espacio libre en el volumen destino. */
    private enum class SpaceCheck { OK, LOW_SPACE, NO_STORAGE }

    /**
     * Detecta el algoritmo por la longitud del hash (MD5=32, SHA-1=40,
     * SHA-256=64 hex chars). RomM usa MD5 o SHA-1 según su config.
     */
    private fun detectHashAlgorithm(hash: String): String? = when (hash.length) {
        32 -> "MD5"
        40 -> "SHA-1"
        64 -> "SHA-256"
        else -> null
    }

    /** Hash del fichero completo con el algoritmo dado, en hex minúsculas. */
    private fun computeFileHash(file: File, algorithm: String): String {
        val digest = java.security.MessageDigest.getInstance(algorithm)
        file.inputStream().use { input ->
            val buf = ByteArray(BUFFER_SIZE)
            while (true) {
                val read = input.read(buf)
                if (read < 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Comprueba el espacio disponible en el volumen que contiene [dir].
     *
     * @param neededBytes bytes requeridos; si es negativo solo comprueba que
     *   el volumen exista y sea escribible (OK si hay >0 bytes libres).
     * @return [SpaceCheck.NO_STORAGE] si no queda sitio o la ruta es inválida,
     *   [SpaceCheck.LOW_SPACE] si queda <5% libre además de lo requerido,
     *   [SpaceCheck.OK] en caso contrario.
     */
    private fun hasEnoughSpace(dir: File?, neededBytes: Long): SpaceCheck {
        val target = dir ?: return SpaceCheck.NO_STORAGE
        return try {
            val stat = android.os.StatFs(target.absolutePath)
            val free = stat.availableBytes
            when {
                free <= 0L -> SpaceCheck.NO_STORAGE
                neededBytes < 0L -> SpaceCheck.OK
                neededBytes > free -> SpaceCheck.NO_STORAGE
                free - neededBytes < stat.totalBytes / 20 -> SpaceCheck.LOW_SPACE // <5% margen
                else -> SpaceCheck.OK
            }
        } catch (_: Exception) {
            // Ruta inaccesible: no bloquear la descarga por un StatFs fallido
            SpaceCheck.OK
        }
    }

    /**
     * Ensures the download notification channel exists (safe to call multiple times).
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                tr("nav.downloads"),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = tr("android.downloads.channel_description")
            }
            val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Streams a response body directly to disk, reporting byte-level progress.
     *
     * When [offset] > 0 (resume mode), the file is opened in **append** mode
     * and the offset is added to the byte count when computing progress so the
     * progress bar reflects the whole file, not just the resumed chunk.
     *
     * Progress reporting includes downloaded/total bytes and transfer speed,
     * shown both in the UI (WorkInfo.progress) and the foreground notification.
     *
     * On failure the partial file is **kept** in every mode so the next
     * attempt resumes from the largest offset reached.
     */
    private suspend fun streamToDisk(
        body: ResponseBody,
        targetFile: File,
        totalBytes: Long,
        offset: Long,
        romId: Int,
        romName: String,
        fileName: String,
        platformSlug: String,
        digest: java.security.MessageDigest? = null,
        isResume: Boolean = false,
    ) {
        var input: java.io.InputStream? = null
        var output: java.io.FileOutputStream? = null
        try {
            input = body.byteStream()
            output = java.io.FileOutputStream(targetFile, offset > 0L)
            // 256 KB: ROMs de varios GB con lecturas SD lentas; 64 KB obligaba
            // a syscalls excesivas y limitaba el throughput en transfers largos.
            val buffer = ByteArray(256 * 1024)
            var bytesDownloaded = 0L
            var lastReportedProgress = -1
            var lastReportTime = System.currentTimeMillis()
            var lastReportBytes = 0L
            var speedBps = 0L
            val startedAt = System.currentTimeMillis()
            // Watchdog de reanudación: el 206 de este servidor puede entregar a
            // ~50 KB/s mientras una descarga nueva (200) va a 30 MB/s. Si en
            // 20 s el promedio no llega a 256 KB/s, se aborta y se reintenta
            // desde cero (el parcial se descarta).
            var resumeStalled = false
            // Flush incremental en HILO APARTE cada ~512 MB: acota el "colgado
            // al 100%" (menos bytes pendientes en el fsync final) SIN parar el
            // bucle de lectura — un fsync en el propio bucle arrancaba la
            // descarga a la velocidad de la microSD y mataba el throughput.
            val flushIntervalBytes = 512L * 1024 * 1024
            var lastFlushAt = 0L
            val flushExecutor = java.util.concurrent.Executors.newSingleThreadExecutor()
            var flushPending: java.util.concurrent.Future<*>? = null

            fun closeFlusher() {
                runCatching {
                    flushPending?.get()
                    flushExecutor.shutdown()
                }
            }

            try {
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                output.write(buffer, 0, read)
                if (digest != null) digest.update(buffer, 0, read)
                bytesDownloaded = bytesDownloaded + read.toLong()
                if (bytesDownloaded - lastFlushAt >= flushIntervalBytes) {
                    // El flush anterior debe terminar antes de programar otro.
                    flushPending?.get()
                    lastFlushAt = bytesDownloaded
                    val fd = output.fd
                    flushPending = flushExecutor.submit { runCatching { fd.sync() } }
                }

                val now = System.currentTimeMillis()
                if (isResume && !resumeStalled) {
                    val elapsed = now - startedAt
                    if (elapsed > 20_000L) {
                        val avgBps = bytesDownloaded * 1000 / elapsed
                        if (avgBps < 256_000L) {
                            resumeStalled = true
                            throw ResumeStalledException(avgBps, elapsed)
                        }
                    }
                }
                if (totalBytes > 0L) {
                    val progress = (((offset + bytesDownloaded) * 100 / totalBytes)).toInt()
                    // Reportar cada 1% o cada 500ms: barra fluida y velocidad
                    // estable sin saturar WorkManager de updates.
                    if (progress - lastReportedProgress >= 1 || now - lastReportTime >= 500) {
                        val windowMs = now - lastReportTime
                        if (windowMs > 0) {
                            // Velocidad instantánea de la ventana + suavizado
                            // exponencial (EMA): TCP entrega por ráfagas y el
                            // kernel escribe a la SD en ciclos de writeback,
                            // así que una ventana de 500ms oscila entre picos
                            // y valles que no reflejan la media real. La EMA
                            // (~2s de memoria) muestra la velocidad efectiva.
                            val instantBps = (bytesDownloaded - lastReportBytes) * 1000 / windowMs
                            speedBps = if (speedBps == 0L) instantBps
                                       else (speedBps * 2 + instantBps) / 3
                        }
                        lastReportedProgress = progress
                        lastReportTime = now
                        lastReportBytes = bytesDownloaded
                        reportProgress(
                            progress, false, romId, romName, fileName, platformSlug,
                            downloadedBytes = offset + bytesDownloaded,
                            totalBytes = totalBytes,
                            speedBps = speedBps,
                        )
                    }
                }
            }
            // Reporte final (100%) con bytes totales
            reportProgress(
                100, false, romId, romName, fileName, platformSlug,
                downloadedBytes = totalBytes,
                totalBytes = totalBytes,
                speedBps = speedBps,
            )
            // Forzar escritura a disco antes de declarar éxito: sin fsync una
            // caída de proceso tras el 100% puede dejar un fichero truncado
            // que el hash posterior detectaría como corrupto (o peor, pasar
            // inadvertido hasta abrirlo en el emulador).
            // Fase explícita: la UI no debe parecer muerta durante el flush.
            reportProgress(
                100, true, romId, romName, fileName, platformSlug,
                downloadedBytes = totalBytes, totalBytes = totalBytes,
                progressText = tr("android.downloads.flushing"),
                forceForeground = true,
            )
            flushPending?.get()
            output.fd.sync()
            closeFlusher()
            } catch (e: Throwable) {
                closeFlusher()
                throw e
            }
        } catch (e: Exception) {
            // Se conserva SIEMPRE el parcial para reanudar en el próximo intento
            throw e
        } finally {
            try { input?.close() } catch (_: Exception) {}
            try { output?.close() } catch (_: Exception) {}
        }
    }

    /**
     * Extracts a mod_zip stream directly into the platform folder.
     *
     * Delegates the per-entry decision and the cleanup of created files to
     * [ZipStreamExtractor], shared with the desktop engine. Used when RomM
     * dynamically zips multi-file ROMs (Content-Length = -1).
     *
     * @param targetDir platform folder that receives the extracted files.
     */
    private fun extractZipStream(body: ResponseBody, targetDir: File) {
        ZipStreamExtractor.extract(body.byteStream(), targetDir)
    }

    /** Borra solo un fichero regular (nunca un directorio) y registra el resultado. */
    private fun deletePartialFile(file: File) {
        if (!file.isFile) return
        val size = file.length()
        if (file.delete()) {
            Log.i(TAG, "Cancelled by user: deleted partial '${file.name}' ($size bytes)")
        } else {
            Log.w(TAG, "Cancelled by user but could not delete partial '${file.absolutePath}'")
        }
    }

    companion object {
        const val KEY_ROM_ID = "rom_id"
        const val KEY_ROM_NAME = "rom_name"
        const val KEY_FILE_NAME = "file_name"
        const val KEY_PLATFORM_ID = "platform_id"
        const val KEY_PLATFORM_SLUG = "platform_slug"
        const val KEY_SERVER_URL = "server_url"
        const val KEY_ROMS_ROOT_PATH = "roms_root_path"
        const val KEY_PROGRESS = "progress"
        const val KEY_INDETERMINATE = "indeterminate"
        const val KEY_PROGRESS_TEXT = "progress_text"
        const val KEY_LOCAL_PATH = "local_path"
        const val KEY_ERROR_MESSAGE = "error_message"
        const val KEY_DOWNLOADED_BYTES = "downloaded_bytes"
        const val KEY_TOTAL_BYTES = "total_bytes"
        const val KEY_SPEED_BPS = "speed_bps"
        const val KEY_FILE_HASH = "file_hash"

        const val BUFFER_SIZE = 64 * 1024 // 64KB

        /**
         * Claves que identifican la descarga y permiten reconstruirla al
         * reintentar. El hash y el id de plataforma son opcionales: se omiten
         * si la petición original no los traía.
         */
        internal fun identityOf(input: Data): Array<Pair<String, Any?>> = buildList<Pair<String, Any?>> {
            add(KEY_ROM_ID to input.getInt(KEY_ROM_ID, -1))
            add(KEY_ROM_NAME to input.getString(KEY_ROM_NAME))
            add(KEY_FILE_NAME to input.getString(KEY_FILE_NAME))
            add(KEY_PLATFORM_SLUG to input.getString(KEY_PLATFORM_SLUG))
            add(KEY_PLATFORM_ID to input.getInt(KEY_PLATFORM_ID, 0))
            input.getString(KEY_FILE_HASH)?.let { add(KEY_FILE_HASH to it) }
            input.getString(KEY_ROMS_ROOT_PATH)?.let { add(KEY_ROMS_ROOT_PATH to it) }
        }.toTypedArray()

        // ── Concurrency limiter ──────────────────────────────────────────────
        //
        // WorkManager itself does NOT expose a "max concurrent downloads" knob:
        // it will happily spin up to ~16 parallel CoroutineWorkers from its
        // default executor. To honour the user-configured 1-5 limit we keep a
        // process-wide [Semaphore] in the companion object. Each worker calls
        // [currentSemaphore].withPermit { } around the actual network call so
        // that only `maxConcurrentDownloads` workers transfer data at the same
        // time; the rest suspend waiting for a permit.
        //
        // When the user changes the setting, [syncConcurrencyLimit] swaps in a
        // fresh [Semaphore] with the new permit count. Workers that already
        // hold permits from the previous instance release them on that same
        // instance (no longer referenced by anyone else); the old Semaphore is
        // then eligible for GC. During the brief transition window the actual
        // concurrency may temporarily reach (old_limit + new_limit), which is
        // acceptable for a soft limit that the user just changed.

        @Volatile
        private var currentLimit: Int = SettingsDataStore.DEFAULT_MAX_DOWNLOADS

        @Volatile
        private var currentSemaphore: Semaphore =
            Semaphore(SettingsDataStore.DEFAULT_MAX_DOWNLOADS)

        /**
         * Updates [currentSemaphore] to match [limit] if the user has changed
         * the setting since the last call. Safe to call from every worker on
         * every run.
         */
        @Synchronized
        private fun syncConcurrencyLimit(limit: Int) {
            val safeLimit = limit.coerceIn(1, 5)
            if (safeLimit != currentLimit) {
                currentSemaphore = Semaphore(safeLimit)
                currentLimit = safeLimit
                Log.i(TAG, "Concurrency limit updated to $safeLimit parallel download(s)")
            }
        }

        private const val TAG = "DownloadWorker"
        private const val NOTIFICATION_CHANNEL_ID = "downloads"

        /** Base para IDs de notificación por-ROM (base + romId). */
        private const val NOTIFICATION_ID_BASE = 100_000
    }
}

/** La reanudación (206) queda por debajo del umbral de velocidad y se abandona. */
private class ResumeStalledException(
    val avgBps: Long,
    val elapsedMs: Long,
) : java.io.IOException("resume stalled: ${avgBps / 1024} KB/s after ${elapsedMs / 1000}s")
