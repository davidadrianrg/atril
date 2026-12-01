package com.davidadrianrg.atril.data

import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import android.content.Context
import com.davidadrianrg.atril.data.local.RomSyncDatabase
import com.davidadrianrg.atril.data.local.SettingsDataStore
import com.davidadrianrg.atril.data.metadata.MetadataExportManager
import com.davidadrianrg.atril.data.repository.RomRepository
import com.davidadrianrg.atril.data.repository.SettingsRepository
import com.davidadrianrg.atril.data.sync.SaveSyncManager
import com.davidadrianrg.atril.data.update.AppUpdateChecker
import com.davidadrianrg.atril.data.update.ApkInstallHelper
import com.davidadrianrg.atril.download.DownloadManager

/**
 * Manual dependency injection container.
 *
 * Initialized once in [com.davidadrianrg.atril.RomMSyncApplication.onCreate].
 * All ViewModels receive their dependencies from here via ViewModelFactory.
 *
 * This avoids the annotation-processing complexity of Hilt while keeping
 * a clean, testable architecture.
 */
class AppContainer(private val appContext: Context) {

    val database: RomSyncDatabase = RomSyncDatabase.getDatabase(appContext)

    val settingsDataStore = SettingsDataStore.get(appContext)

    val settingsRepository = SettingsRepository(settingsDataStore)

    /** DAOs expuestos para pantallas que leen directamente de Room (Estantería). */
    val romDao = database.romDao()
    val platformDao = database.platformDao()

    val romRepository = RomRepository(
        platformDao = database.platformDao(),
        romDao = database.romDao(),
    )

    val downloadManager = DownloadManager(appContext)

    /** Presentación por juego en el launcher + caché del medio físico. */
    val physicalMediaRepository = com.davidadrianrg.atril.data.repository.PhysicalMediaRepository(
        dao = database.romPresentationDao(),
        cacheDir = java.io.File(appContext.filesDir, "physical-media"),
    )

    /** Metadatos y carátulas de lo descargado, persistidos para Play sin red (F1). */
    val offlineShelfCache = com.davidadrianrg.atril.data.repository.OfflineShelfCache(
        dao = database.romMetadataCacheDao(),
        coverDir = java.io.File(appContext.filesDir, "offline-covers"),
    )

    /** Carátula elegida por el usuario para un juego (RomM o local). */
    val coverOverrides = com.davidadrianrg.atril.core.library.CoverOverrides(
        file = java.io.File(appContext.filesDir, "cover_overrides.json"),
        dir = java.io.File(appContext.filesDir, "cover-overrides"),
    )

    /** Juegos añadidos a mano (fuera de RomM) y su scrapeo de carátulas. */
    val localGamesRepository = com.davidadrianrg.atril.core.localgames.LocalGamesRepository(
        store = com.davidadrianrg.atril.core.localgames.LocalGameStore(java.io.File(appContext.filesDir, "local_games.json")),
        coversDir = java.io.File(appContext.filesDir, "local-covers"),
        credentials = { settingsRepository.scraperCredentials.first() },
    )

    /** Favoritos, última partida y tiempo jugado por juego (JSON compartido con escritorio). */
    val playStats = com.davidadrianrg.atril.core.playstats.PlayStatsRepository(
        store = com.davidadrianrg.atril.core.playstats.JsonPlayStatsStore(
            java.io.File(appContext.filesDir, "play_stats.json"),
        ),
        // La partida en curso sobrevive si Android mata Atril con el emulador delante (B3).
        tracker = com.davidadrianrg.atril.core.playstats.PlaySessionTracker(
            journal = com.davidadrianrg.atril.core.playstats.FilePlaySessionJournal(
                java.io.File(appContext.filesDir, "play_session"),
            ),
        ),
    )

    /** Lanza juegos descargados en el emulador que toque. */
    val emulatorLauncher = com.davidadrianrg.atril.launch.EmulatorLauncher(appContext)

    val saveSyncManager = SaveSyncManager(appContext)

    /** Versionado local de saves (restaurable desde el detalle de juego). */
    val saveBackupManager = com.davidadrianrg.atril.core.sync.SaveBackupManager(
        java.io.File(appContext.filesDir, "save-backups"),
    )

    init {
        // La retención de copias de save es un ajuste en vivo del manager.
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
            settingsRepository.saveBackupKeep.collect { saveBackupManager.keep = it }
        }
    }

    val saveBackupRestorer = com.davidadrianrg.atril.data.sync.SaveBackupRestorer(
        context = appContext,
        settingsDataStore = settingsDataStore,
        romDao = database.romDao(),
        platformDao = database.platformDao(),
        backupManager = saveBackupManager,
    )

    /**
     * Coordinador de sync para un pull puntual desde la UI (sin WorkManager, que
     * no puede respetar el tope de 8 s del lanzamiento). El pull nunca resuelve
     * conflictos, así que la política configurada no aplica.
     */
    fun newSyncCoordinator(): com.davidadrianrg.atril.data.sync.SyncCoordinator =
        com.davidadrianrg.atril.data.sync.SyncCoordinator(
            settingsDataStore = settingsDataStore,
            romDao = database.romDao(),
            platformDao = database.platformDao(),
            cacheDir = appContext.cacheDir,
            syncedHashStore = com.davidadrianrg.atril.data.sync.SyncedHashStore(appContext),
            backupManager = saveBackupManager,
            conflictPolicy = com.davidadrianrg.atril.core.sync.ConflictPolicy.ASK,
            appContext = appContext,
        )
        // Banner "partida en curso" (mockup fase D): refleja la sesión activa.

    /**
     * Pull de saves previo al lanzamiento (tope duro de 8 s). Lo comparten la
     * pantalla Jugar y el detalle de la Biblioteca.
     */
    val preLaunchSaveSync = com.davidadrianrg.atril.launch.PreLaunchSaveSync(
        saveSyncEnabled = settingsRepository.saveSyncEnabled,
        clientFactory = { newSyncCoordinator() },
        serverConfigured = { settingsRepository.settings.first().isConfigured },
    )

    val metadataExportManager = MetadataExportManager(appContext)

    val appUpdateChecker = AppUpdateChecker()

    val apkInstallHelper = ApkInstallHelper(appContext)

    /** Importación SAF -> `<romsRoot>/<plataforma>` para los juegos manuales. */
    val romFileImporter = com.davidadrianrg.atril.data.storage.RomFileImporter(appContext)

    val romFileImportService = com.davidadrianrg.atril.data.repository.RomFileImportService(
        importer = romFileImporter,
        romRepository = romRepository,
        settingsRepository = settingsRepository,
    )

    /** Abre un APK instalado o el instalador del sistema; nunca un emulador. */
    val apkGameLauncher = com.davidadrianrg.atril.launch.ApkGameLauncher(appContext, apkInstallHelper)

    val gameLauncher = com.davidadrianrg.atril.launch.GameLauncher(
        emulatorLauncher = emulatorLauncher,
        apkGameLauncher = apkGameLauncher,
    )

    /**
     * Resolución perezosa + lanzamiento compartido por la Biblioteca y Jugar.
     * `romsRoots` usa la raíz principal y, con el modo dos rutas, la secundaria.
     */
    val romLaunchService = com.davidadrianrg.atril.launch.RomLaunchService(
        linker = romRepository,
        launcher = gameLauncher,
        romsRoots = {
            val config = settingsRepository.settings.first()
            buildList {
                add(config.romsRootPath)
                if (config.dualRomsPathsEnabled) add(config.secondaryRomsPath)
            }.filter { it.isNotBlank() }
        },
    )

    /**
     * Called when server settings change to refresh the API client.
     */
    fun configureApi(serverUrl: String, apiKey: String) {
        romRepository.configureApi(serverUrl, apiKey)
    }
}
