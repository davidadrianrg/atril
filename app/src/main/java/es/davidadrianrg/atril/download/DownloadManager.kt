package es.davidadrianrg.atril.download

import android.content.Context
import android.util.Base64
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.Data
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import es.davidadrianrg.atril.domain.model.DownloadTask
import es.davidadrianrg.atril.domain.model.Rom
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

/**
 * Manages the WorkManager download queue.
 *
 * Enqueues ROM downloads, observes their progress, and supports cancellation.
 *
 * **Concurrency limit**: the user-configured `maxConcurrentDownloads` setting
 * (1-5) is enforced inside [DownloadWorker] via a process-wide Semaphore kept
 * in its companion object. This file simply enqueues OneTimeWorkRequests —
 * WorkManager will run them in parallel, but only `maxConcurrentDownloads`
 * workers will actually transfer bytes at any given time. See
 * [DownloadWorker.syncConcurrencyLimit] for the implementation.
 */
class DownloadManager(private val context: Context) {

    private val workManager = WorkManager.getInstance(context)

    // WorkInfo doesn't expose inputData: keep a copy of each work's input Data
    // keyed by work id, so ENQUEUED tasks (no progress/output yet) show the
    // real title, platform and file name.
    private val metaPrefs = context.getSharedPreferences(PREFS_TASK_META, Context.MODE_PRIVATE)

    private fun rememberInputMeta(workId: String, input: Data) {
        val encoded = runCatching { Base64.encodeToString(input.toByteArray(), Base64.NO_WRAP) }.getOrNull()
        if (encoded != null) metaPrefs.edit().putString(workId, encoded).apply()
    }

    private fun recallInputMeta(workId: String): Data {
        val encoded = metaPrefs.getString(workId, null) ?: return Data.EMPTY
        return runCatching { Data.fromByteArray(Base64.decode(encoded, Base64.NO_WRAP)) }
            .getOrDefault(Data.EMPTY)
    }

    fun enqueueDownload(
        rom: Rom,
        serverUrl: String,
        romsRootPath: String? = null,
    ): String {
        val inputData = Data.Builder()
            .putInt(DownloadWorker.KEY_ROM_ID, rom.id)
            .putString(DownloadWorker.KEY_ROM_NAME, rom.name)
            .putString(DownloadWorker.KEY_FILE_NAME, rom.fileName)
            .putInt(DownloadWorker.KEY_PLATFORM_ID, rom.platformId)
            .putString(DownloadWorker.KEY_PLATFORM_SLUG, rom.platformSlug)
            .putString(DownloadWorker.KEY_SERVER_URL, serverUrl)
            .putString(DownloadWorker.KEY_FILE_HASH, rom.files.firstOrNull()?.hash)
            .putString(DownloadWorker.KEY_ROMS_ROOT_PATH, romsRootPath)
            .build()

        // "Solo WiFi": UNMETERED evita datos móviles; saves siempre CONNECTED
        val wifiOnly = runCatching {
            kotlinx.coroutines.runBlocking {
                es.davidadrianrg.atril.data.local.SettingsDataStore(context)
                    .settings.first()
            }.wifiOnlyDownloads
        }.getOrDefault(false)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(inputData)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(TAG_DOWNLOAD)
            .addTag(workTagForRom(rom.id))
            .build()

        // UniqueWork + KEEP: encolar dos veces el mismo ROM (doble tap,
        // "Descargar faltantes" repetido, re-entrar en la pantalla) nunca
        // duplica la descarga — si ya hay trabajo vivo para ese ROM se ignora.
        // Antes cada tap creaba un worker nuevo: dos workers escribiendo el
        // mismo fichero se pisaban el parcial mutuamente y la cola parecía
        // "reiniciarse todas las descargas".
        workManager.enqueueUniqueWork(workTagForRom(rom.id), ExistingWorkPolicy.KEEP, request)
        rememberInputMeta(request.id.toString(), inputData)
        return request.id.toString()
    }

    /**
     * Observes all active and completed downloads as a Flow of DownloadTask list.
     * Uses WorkManager 2.9+ native Flow API.
     */
    fun observeDownloads(): Flow<List<DownloadTask>> {
        return workManager.getWorkInfosByTagFlow(TAG_DOWNLOAD).map { workInfos ->
            val knownIds = workInfos.map { it.id.toString() }.toSet()
            metaPrefs.edit().apply { (metaPrefs.all.keys - knownIds).forEach { remove(it) } }.apply()
            workInfos
                .filter { it.state != WorkInfo.State.CANCELLED }
                .map { it.toDownloadTask(recallInputMeta(it.id.toString())) }
                .sortedByDescending { it.isRunning }
        }
    }

    fun cancelDownload(romId: Int) {
        workManager.cancelAllWorkByTag(workTagForRom(romId))
    }

    fun cancelAllDownloads() {
        workManager.cancelAllWorkByTag(TAG_DOWNLOAD)
    }

    /**
     * Prunes completed (SUCCEEDED, FAILED) work from the WorkManager queue.
     * After calling this, observeDownloads() will no longer emit those items.
     */
    fun pruneCompletedWork() {
        workManager.pruneWork()
    }

    /**
     * Re-enqueues a failed download as a new work request.
     * The worker reads server config from SettingsDataStore, so only rom metadata is needed.
     *
     * @param romsRootPath destino original si se conoce (mantiene el parcial en
     *   la misma ruta para poder reanudar); null = decide el worker con la
     *   configuración actual.
     */
    fun retryDownload(
        romId: Int,
        romName: String,
        fileName: String,
        platformSlug: String,
        romsRootPath: String? = null,
    ): String {
        // Cancel the old failed work first so it gets cleaned up
        cancelDownload(romId)

        val inputData = Data.Builder()
            .putInt(DownloadWorker.KEY_ROM_ID, romId)
            .putString(DownloadWorker.KEY_ROM_NAME, romName)
            .putString(DownloadWorker.KEY_FILE_NAME, fileName)
            .putInt(DownloadWorker.KEY_PLATFORM_ID, 0)
            .putString(DownloadWorker.KEY_PLATFORM_SLUG, platformSlug)
            .putString(DownloadWorker.KEY_ROMS_ROOT_PATH, romsRootPath)
            .build()

        // "Solo WiFi": UNMETERED evita datos móviles; saves siempre CONNECTED
        val wifiOnly = runCatching {
            kotlinx.coroutines.runBlocking {
                es.davidadrianrg.atril.data.local.SettingsDataStore(context)
                    .settings.first()
            }.wifiOnlyDownloads
        }.getOrDefault(false)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(inputData)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(TAG_DOWNLOAD)
            .addTag(workTagForRom(romId))
            .build()

        // REPLACE: sustituye cualquier resto del work anterior de ese ROM.
        workManager.enqueueUniqueWork(workTagForRom(romId), ExistingWorkPolicy.REPLACE, request)
        rememberInputMeta(request.id.toString(), inputData)
        return request.id.toString()
    }

    private fun workTagForRom(romId: Int) = "rom_$romId"

    /**
     * Converts a WorkInfo to a DownloadTask.
     * Reads metadata from progress Data (which includes rom info + progress updates).
     */
    private fun WorkInfo.toDownloadTask(inputData: Data): DownloadTask {
        val progressData = progress
        val outputData = outputData
        val meta = resolveTaskMeta(progressData, outputData, inputData)

        return DownloadTask(
            romId = meta.romId,
            romName = meta.romName,
            fileName = meta.fileName,
            platformSlug = meta.platformSlug,
            romsRootPath = meta.romsRootPath,
            workId = id.toString(),
            progress = progressData.getInt(DownloadWorker.KEY_PROGRESS, 0),
            isIndeterminate = progressData.getBoolean(DownloadWorker.KEY_INDETERMINATE, false),
            progressText = progressData.getString(DownloadWorker.KEY_PROGRESS_TEXT),
            isRunning = state == WorkInfo.State.RUNNING,
            isCompleted = state == WorkInfo.State.SUCCEEDED,
            isFailed = state == WorkInfo.State.FAILED,
            errorMessage = outputData.getString(DownloadWorker.KEY_ERROR_MESSAGE),
            downloadedBytes = progressData.getLong(DownloadWorker.KEY_DOWNLOADED_BYTES, 0L),
            totalBytes = progressData.getLong(DownloadWorker.KEY_TOTAL_BYTES, 0L),
            speedBps = progressData.getLong(DownloadWorker.KEY_SPEED_BPS, 0L),
        )
    }

    companion object {
        private const val TAG_DOWNLOAD = "romm_download"
        private const val PREFS_TASK_META = "romm_download_task_meta"
    }
}

/** Identity metadata of a download task, resolved from WorkManager Data. */
internal data class DownloadTaskMeta(
    val romId: Int,
    val romName: String,
    val fileName: String,
    val platformSlug: String,
    val romsRootPath: String?,
)

/**
 * Resolves task metadata with priority progress → outputData → inputData.
 *
 * An ENQUEUED work has neither progress nor outputData yet, but
 * [DownloadManager.enqueueDownload] writes rom/file/platform to inputData,
 * so the queued card can already show the real title, platform and file.
 */
internal fun resolveTaskMeta(progress: Data, output: Data, input: Data): DownloadTaskMeta {
    val sources = listOf(progress, output, input)
    fun string(key: String) = sources.firstNotNullOfOrNull { it.getString(key) }
    return DownloadTaskMeta(
        romId = sources.firstNotNullOfOrNull { it.getInt(DownloadWorker.KEY_ROM_ID, -1).takeIf { id -> id != -1 } } ?: -1,
        romName = string(DownloadWorker.KEY_ROM_NAME) ?: "Unknown",
        fileName = string(DownloadWorker.KEY_FILE_NAME) ?: "",
        platformSlug = string(DownloadWorker.KEY_PLATFORM_SLUG) ?: "",
        romsRootPath = string(DownloadWorker.KEY_ROMS_ROOT_PATH),
    )
}
