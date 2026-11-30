package com.davidadrianrg.atril.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.davidadrianrg.atril.core.library.CoverStyle
import com.davidadrianrg.atril.core.library.LibraryCardSize
import com.davidadrianrg.atril.core.library.LibraryPreferenceKeys
import com.davidadrianrg.atril.core.library.LibrarySort
import com.davidadrianrg.atril.core.library.LibrarySource
import com.davidadrianrg.atril.core.library.LibraryViewMode
import com.davidadrianrg.atril.core.library.LibraryViewPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "romsync_settings")

/**
 * Persistent app configuration.
 *
 * Server URL, root ROMs directory and max concurrent downloads are stored via
 * Jetpack DataStore (Preferences). The **API key** is stored separately using
 * [EncryptedSharedPreferences] (AES256-GCM) so that it is never persisted in
 * plaintext and is never passed through WorkManager `Data`.
 */
class SettingsDataStore private constructor(private val context: Context) {

    companion object {
        @Volatile
        private var instance: SettingsDataStore? = null

        /**
         * Única instancia del proceso. Cada instancia abre el Keystore y
         * guarda su propia copia de la API key: con varias, un cambio hecho en
         * una (p. ej. al importar un backup) no lo veía el resto hasta
         * reiniciar. Todo el código debe pasar por aquí o por el contenedor.
         */
        fun get(context: Context): SettingsDataStore =
            instance ?: synchronized(this) {
                instance ?: SettingsDataStore(context.applicationContext ?: context).also { instance = it }
            }

        // ── DataStore keys (non-sensitive settings) ────────────────────
        val SERVER_URL = stringPreferencesKey("server_url")
        val ROMS_ROOT_PATH = stringPreferencesKey("roms_root_path")
        val SECONDARY_ROMS_PATH = stringPreferencesKey("secondary_roms_path")
        val LOCAL_ONLY = booleanPreferencesKey("local_only")
        val CLIENT_DEVICE_ID = stringPreferencesKey("client_device_id")
        val DUAL_ROMS_PATHS_ENABLED = booleanPreferencesKey("dual_roms_paths_enabled")
        val MAX_CONCURRENT_DOWNLOADS = intPreferencesKey("max_concurrent_downloads")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_downloads")
        val RETROARCH_BASE_PATH = stringPreferencesKey("retroarch_base_path")
        val DEVICE_ID = intPreferencesKey("sync_device_id")
        val DEVICE_ID_STRING = stringPreferencesKey("sync_device_id_string")
        val SAVE_SYNC_ENABLED = stringPreferencesKey("save_sync_enabled")
        val COMPANION_MODE = stringPreferencesKey("companion_mode")
        val WEBDAV_URL = stringPreferencesKey("webdav_url")
        val WEBDAV_USER = stringPreferencesKey("webdav_user")
        val WEBDAV_PASS = stringPreferencesKey("webdav_pass")
        val WEBDAV_ENABLED = stringPreferencesKey("webdav_enabled")
        val WEBDAV_LAST_SYNC = stringPreferencesKey("webdav_last_sync")
        val SAVE_BACKUP_KEEP = intPreferencesKey("save_backup_keep")
        val SAVE_CLOUD_PROVIDER = stringPreferencesKey("save_cloud_provider")
        val DRIVE_ACCOUNT = stringPreferencesKey("drive_account")
        /** Presentación por defecto en el launcher: `card` | `physical`. */
        val LAUNCHER_DEFAULT_DISPLAY = stringPreferencesKey("launcher_default_display")
        /** Emulador de lanzamiento por plataforma: `slug=familia;slug=familia`. */
        val LAUNCH_EMULATOR_OVERRIDES = stringPreferencesKey("launch_emulator_overrides")
        /** Vigilancia en tiempo real de carpetas de saves (foreground service). */
        val SAVE_SYNC_WATCH_ENABLED = booleanPreferencesKey("save_sync_watch_enabled")
        val LAST_SYNC_TIMESTAMP = longPreferencesKey("last_sync_timestamp")
        val LAST_SYNC_SUMMARY = stringPreferencesKey("last_sync_summary")
        val LAST_SYNC_CONFLICTS_JSON = stringPreferencesKey("last_sync_conflicts_json")
        val LAST_SYNC_FAILED_JSON = stringPreferencesKey("last_sync_failed_json")
        val SAVE_SYNC_INTERVAL_MINUTES = intPreferencesKey("save_sync_interval_minutes")
        val SYNC_WIFI_ONLY = booleanPreferencesKey("sync_wifi_only")
        val SYNC_CHARGING_ONLY = booleanPreferencesKey("sync_charging_only")
        val SKIPPED_VERSION = stringPreferencesKey("skipped_version")
        /** Última versión de Atril para la que ya se mostró una notificación. */
        val LAST_NOTIFIED_UPDATE_VERSION = stringPreferencesKey("last_notified_update_version")
        val CONFLICT_POLICY = stringPreferencesKey("conflict_policy")
        val ESDE_DATA_DIR = stringPreferencesKey("esde_data_dir")
        val SAVE_DOWNLOAD_DIR = stringPreferencesKey("save_download_dir")
        val AUTO_PHYSICAL_MEDIA = booleanPreferencesKey("auto_physical_media")
        val MEDIA_DOWNLOAD_PATH = stringPreferencesKey("media_download_path")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme")
        val INSTALLED_LINKS = stringPreferencesKey("installed_app_links")
        val GAME_BACKGROUNDS = stringPreferencesKey("game_backgrounds")
        val LAUNCHER_BG = stringPreferencesKey("launcher_background")
        val LAUNCHER_BLUR = floatPreferencesKey("launcher_blur_strength")
        // Vista/orden/origen/tamaño/estilo de carátula de la biblioteca. Las
        // claves canónicas viven en :core para que Android y desktop no
        // inventen grafías distintas.
        val LIBRARY_VIEW_MODE = stringPreferencesKey(LibraryPreferenceKeys.VIEW_MODE)
        val LIBRARY_SORT = stringPreferencesKey(LibraryPreferenceKeys.SORT)
        val LIBRARY_SOURCE = stringPreferencesKey(LibraryPreferenceKeys.SOURCE)
        val LIBRARY_CARD_SIZE = stringPreferencesKey(LibraryPreferenceKeys.CARD_SIZE)
        /** Estilo de carátula (caja / medio físico / captura). */
        val LIBRARY_COVER_STYLE = stringPreferencesKey(LibraryPreferenceKeys.COVER_STYLE)
        /** Grupo local -> disco elegido, codificado con `ChosenDiscCodec`. */
        val LIBRARY_LOCAL_DISCS = stringPreferencesKey(LibraryPreferenceKeys.LOCAL_DISCS)
        val SGDB_KEY = stringPreferencesKey("scraper_steamgriddb_key")
        val SS_USER = stringPreferencesKey("scraper_ss_user")
        val SS_PASSWORD = stringPreferencesKey("scraper_ss_password")

        // Toggles de funciones opcionales (opt-out: ausencia = activado)
        val ESDE_EXPORT_ENABLED = booleanPreferencesKey("esde_export_enabled")
        val MEDIA_DOWNLOAD_ENABLED = booleanPreferencesKey("media_download_enabled")

        /**
         * Legacy DataStore key where the API key used to live (plaintext).
         * Kept only to support one-time migration; the value is deleted after
         * being copied into EncryptedSharedPreferences.
         */
        private val LEGACY_API_KEY = stringPreferencesKey("api_key")

        // ── EncryptedSharedPreferences key ─────────────────────────────
        private const val SECURE_PREFS_FILE = "romsync_secure_prefs"
        private const val SECURE_KEY_API_KEY = "api_key"

        const val DEFAULT_ROMS_PATH = "/storage/emulated/0/ROMs"
        const val DEFAULT_SECONDARY_ROMS_PATH = "/storage/emulated/1/ROMs"
        const val DEFAULT_MAX_DOWNLOADS = 2
        const val DEFAULT_RETROARCH_PATH = "/storage/emulated/0/RetroArch"
        const val DEFAULT_ESDE_DATA_DIR = "/storage/emulated/0/ES-DE"
    }

    /**
     * Scope for the one-time legacy migration launched from [init].
     */
    private val migrationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // ── Encrypted storage ─────────────────────────────────────────────

    /**
     * Prefs cifradas. Un Keystore corrupto (fallo conocido de
     * `security-crypto`) hacía fallar `EncryptedSharedPreferences.create` y
     * tumbaba `Application.onCreate` en bucle. Ahora se borra el fichero y se
     * reintenta una vez (el usuario solo tendrá que volver a dar la API key);
     * si aun así falla, la clave vive solo en memoria durante la sesión.
     */
    private val securePrefs: SharedPreferences? = openSecurePrefs()

    private fun createSecurePrefs(): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            context,
            SECURE_PREFS_FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    private fun openSecurePrefs(): SharedPreferences? = runCatching { createSecurePrefs() }
        .recoverCatching { first ->
            android.util.Log.w("SettingsDataStore", "Secure prefs unreadable, resetting", first)
            context.deleteSharedPreferences(SECURE_PREFS_FILE)
            createSecurePrefs()
        }
        .onFailure { android.util.Log.e("SettingsDataStore", "Secure prefs unavailable", it) }
        .getOrNull()

    /**
     * Hot, reactive holder for the API key. Seeded synchronously from the
     * encrypted store on construction and updated whenever [setApiKey] runs.
     */
    private val _apiKeyFlow = MutableStateFlow(
        runCatching { securePrefs?.getString(SECURE_KEY_API_KEY, "") }.getOrNull() ?: "",
    )

    init {
        // One-time migration: if a previous app version stored the API key in
        // the (plaintext) DataStore, move it to EncryptedSharedPreferences and
        // remove it from DataStore.
        migrationScope.launch { migrateApiKeyIfNeeded() }
    }

    private suspend fun migrateApiKeyIfNeeded() {
        val legacyKey = context.dataStore.data.first()[LEGACY_API_KEY]
        if (legacyKey.isNullOrEmpty()) return

        // Only copy if the encrypted store doesn't already have one.
        val prefs = securePrefs ?: return // sin almacén cifrado no se borra la copia antigua
        if (prefs.getString(SECURE_KEY_API_KEY, "").isNullOrEmpty()) {
            prefs.edit().putString(SECURE_KEY_API_KEY, legacyKey).apply()
            _apiKeyFlow.value = legacyKey
        }
        // Always wipe the plaintext copy.
        context.dataStore.edit { it.remove(LEGACY_API_KEY) }
    }

    // ── Reactive flows (Compose / ViewModel) ──────────────────────────

    val serverUrl: Flow<String> = context.dataStore.data.map { it[SERVER_URL] ?: "" }
    val apiKey: Flow<String> = _apiKeyFlow
    val romsRootPath: Flow<String> = context.dataStore.data.map { it[ROMS_ROOT_PATH] ?: DEFAULT_ROMS_PATH }
    val secondaryRomsPath: Flow<String> = context.dataStore.data.map {
        it[SECONDARY_ROMS_PATH] ?: DEFAULT_SECONDARY_ROMS_PATH
    }
    val dualRomsPathsEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[DUAL_ROMS_PATHS_ENABLED] ?: false
    }
    val maxConcurrentDownloads: Flow<Int> = context.dataStore.data.map {
        it[MAX_CONCURRENT_DOWNLOADS] ?: DEFAULT_MAX_DOWNLOADS
    }
    val retroArchBasePath: Flow<String> = context.dataStore.data.map {
        it[RETROARCH_BASE_PATH] ?: DEFAULT_RETROARCH_PATH
    }
    /** "" = idioma del sistema; "en"/"es" = forzado. */
    /** Id de tema ([com.davidadrianrg.atril.core.theme.AppTheme.id]); "" = por defecto. */
    val theme: Flow<String> = context.dataStore.data.map { it[THEME] ?: "" }

    /**
     * Preferencias de vista de la biblioteca, ya validadas: una clave ausente o
     * con un valor desconocido cae en el valor por defecto de esa dimensión.
     */
    val libraryViewPreferences: Flow<LibraryViewPreferences> = context.dataStore.data.map { prefs ->
        LibraryViewPreferences.fromIds(
            viewMode = prefs[LIBRARY_VIEW_MODE],
            sort = prefs[LIBRARY_SORT],
            source = prefs[LIBRARY_SOURCE],
            cardSize = prefs[LIBRARY_CARD_SIZE],
            coverStyle = prefs[LIBRARY_COVER_STYLE],
        )
    }
    /** Grupo local -> disco elegido; se valida al leer con `ChosenDiscCodec`. */
    val localDiscChoices: Flow<Map<String, String>> = context.dataStore.data.map { prefs ->
        com.davidadrianrg.atril.core.localgames.ChosenDiscCodec.decode(prefs[LIBRARY_LOCAL_DISCS])
    }

    /** Credenciales de SteamGridDB / ScreenScraper para los juegos locales. */
    val scraperCredentials: Flow<com.davidadrianrg.atril.core.localgames.ScraperCredentials> =
        context.dataStore.data.map {
            com.davidadrianrg.atril.core.localgames.ScraperCredentials(
                steamGridDbKey = it[SGDB_KEY].orEmpty(),
                ssUser = it[SS_USER].orEmpty(),
                ssPassword = it[SS_PASSWORD].orEmpty(),
            )
        }
    val language: Flow<String> = context.dataStore.data.map { it[LANGUAGE] ?: "" }
    val syncDeviceId: Flow<Int?> = context.dataStore.data.map { it[DEVICE_ID] }
    val syncDeviceIdString: Flow<String?> = context.dataStore.data.map { it[DEVICE_ID_STRING] }
    /** Modo compañero: sin Jugar ni Aplicaciones (solo gestión). */
    val companionMode: Flow<Boolean> = context.dataStore.data.map {
        (it[COMPANION_MODE] ?: "false") == "true"
    }

    val saveSyncEnabled: Flow<Boolean> = context.dataStore.data.map {
        // Ausencia de valor = activado (opt-out): nadie ha escrito esta clave
        // antes de que existiera el toggle, así que el comportamiento por
        // defecto conserva la función visible.
        (it[SAVE_SYNC_ENABLED] ?: "true") == "true"
    }
    val saveSyncIntervalMinutes: Flow<Int> = context.dataStore.data.map {
        it[SAVE_SYNC_INTERVAL_MINUTES] ?: 0
    }
    /** Sincronización al detectar cambios (FileObserver + foreground service). */
    val saveSyncWatchEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[SAVE_SYNC_WATCH_ENABLED] ?: false
    }
    val lastSyncTimestamp: Flow<Long> = context.dataStore.data.map {
        it[LAST_SYNC_TIMESTAMP] ?: 0L
    }
    val lastSyncSummary: Flow<String> = context.dataStore.data.map {
        it[LAST_SYNC_SUMMARY] ?: ""
    }
    val lastSyncConflictsJson: Flow<String> = context.dataStore.data.map {
        it[LAST_SYNC_CONFLICTS_JSON] ?: "[]"
    }
    val lastSyncFailedJson: Flow<String> = context.dataStore.data.map {
        it[LAST_SYNC_FAILED_JSON] ?: "[]"
    }
    val esdeDataDir: Flow<String> = context.dataStore.data.map {
        it[ESDE_DATA_DIR] ?: DEFAULT_ESDE_DATA_DIR
    }
    /** Última carpeta elegida como destino de una descarga manual de saves ("" = ruta de sync). */
    fun getSaveDownloadDirBlocking(): String = runCatching {
        runBlocking { context.dataStore.data.first()[SAVE_DOWNLOAD_DIR] ?: "" }
    }.getOrDefault("")
    suspend fun setSaveDownloadDir(dir: String) {
        context.dataStore.edit { it[SAVE_DOWNLOAD_DIR] = dir }
    }

    /** Pedir a RomM el medio físico de los juegos al descargarlos (solo con launcher en modo físico). */
    val autoPhysicalMedia: Flow<Boolean> = context.dataStore.data.map { it[AUTO_PHYSICAL_MEDIA] ?: false }
    suspend fun setAutoPhysicalMedia(enabled: Boolean) {
        context.dataStore.edit { it[AUTO_PHYSICAL_MEDIA] = enabled }
    }
    fun getAutoPhysicalMediaBlocking(): Boolean = runCatching {
        runBlocking { context.dataStore.data.first()[AUTO_PHYSICAL_MEDIA] ?: false }
    }.getOrDefault(false)
    fun getLauncherDefaultDisplayBlocking(): String = runCatching {
        runBlocking { context.dataStore.data.first()[LAUNCHER_DEFAULT_DISPLAY] ?: "card" }
    }.getOrDefault("card")

    /** Carpeta de media genérica; vacío = `<romsRoot>/downloaded_media`. */
    val mediaDownloadPath: Flow<String> = context.dataStore.data.map {
        it[MEDIA_DOWNLOAD_PATH] ?: ""
    }
    val esdeExportEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[ESDE_EXPORT_ENABLED] ?: false
    }
    /** Descargar la media del juego (covers, screenshots, vídeo, manual) al descargarlo. */
    val mediaDownloadEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[MEDIA_DOWNLOAD_ENABLED] ?: false
    }

    /** Combined settings snapshot */
    val settings: Flow<ServerConfig> = combine(
        context.dataStore.data,
        _apiKeyFlow,
    ) { prefs, apiKey ->
        ServerConfig(
            serverUrl = prefs[SERVER_URL] ?: "",
            apiKey = apiKey,
            localOnly = prefs[LOCAL_ONLY] ?: false,
            romsRootPath = prefs[ROMS_ROOT_PATH] ?: DEFAULT_ROMS_PATH,
            maxConcurrentDownloads = prefs[MAX_CONCURRENT_DOWNLOADS] ?: DEFAULT_MAX_DOWNLOADS,
            wifiOnlyDownloads = prefs[WIFI_ONLY_DOWNLOADS] ?: false,
            dualRomsPathsEnabled = prefs[DUAL_ROMS_PATHS_ENABLED] ?: false,
            secondaryRomsPath = prefs[SECONDARY_ROMS_PATH] ?: DEFAULT_SECONDARY_ROMS_PATH,
        )
        // Cualquier escritura en DataStore re-emite `data`: sin esto, cambiar
        // un ajuste ajeno (p. ej. carta/medio físico) relanzaba toda la
        // hidratación de Play contra el servidor.
    }.distinctUntilChanged()

    // ── Writers ───────────────────────────────────────────────────────

    /** "Use Atril only with local games": RomM stays unconfigured on purpose. */
    suspend fun setLocalOnly(enabled: Boolean) {
        context.dataStore.edit { it[LOCAL_ONLY] = enabled }
    }

    /** Stable id the server shows in "connected devices" for the QR login. */
    suspend fun clientDeviceId(): String {
        context.dataStore.data.first()[CLIENT_DEVICE_ID]?.let { return it }
        val id = "atril-android-" + java.util.UUID.randomUUID()
        context.dataStore.edit { it[CLIENT_DEVICE_ID] = id }
        return id
    }

    /** Forget the RomM server + token. Local games are untouched. */
    suspend fun disconnectRomM() {
        securePrefs?.edit()?.remove(SECURE_KEY_API_KEY)?.apply()
        _apiKeyFlow.value = ""
        context.dataStore.edit {
            it.remove(SERVER_URL)
            it[LOCAL_ONLY] = true
        }
    }

    suspend fun setServerUrl(url: String) {
        context.dataStore.edit { it[SERVER_URL] = url.trimEnd('/') }
    }

    /**
     * Stores the API key in EncryptedSharedPreferences.
     * Also updates the reactive [_apiKeyFlow] so UI consumers refresh.
     */
    suspend fun setApiKey(key: String) {
        securePrefs?.edit()?.putString(SECURE_KEY_API_KEY, key)?.apply()
        _apiKeyFlow.value = key
    }

    suspend fun setRomsRootPath(path: String) {
        context.dataStore.edit { it[ROMS_ROOT_PATH] = path }
    }

    suspend fun setSecondaryRomsPath(path: String) {
        context.dataStore.edit { it[SECONDARY_ROMS_PATH] = path.trimEnd('/') }
    }

    suspend fun setDualRomsPathsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[DUAL_ROMS_PATHS_ENABLED] = enabled }
    }

    suspend fun setMaxConcurrentDownloads(max: Int) {
        context.dataStore.edit { it[MAX_CONCURRENT_DOWNLOADS] = max.coerceIn(1, 5) }
    }

    suspend fun setWifiOnlyDownloads(enabled: Boolean) {
        context.dataStore.edit { it[WIFI_ONLY_DOWNLOADS] = enabled }
    }

    /** Auto-sync de saves solo con redes sin límite de datos (WiFi). */
    suspend fun setSyncWifiOnly(enabled: Boolean) {
        context.dataStore.edit { it[SYNC_WIFI_ONLY] = enabled }
    }

    /** Auto-sync de saves solo con el dispositivo cargando. */
    suspend fun setSyncChargingOnly(enabled: Boolean) {
        context.dataStore.edit { it[SYNC_CHARGING_ONLY] = enabled }
    }

    /** Versión de actualización omitida por el usuario ("" = ninguna). */
    suspend fun setSkippedVersion(version: String) {
        context.dataStore.edit { it[SKIPPED_VERSION] = version }
    }

    /** Evita repetir la notificación de la misma versión en cada arranque. */
    suspend fun setLastNotifiedUpdateVersion(version: String) {
        context.dataStore.edit { it[LAST_NOTIFIED_UPDATE_VERSION] = version }
    }

    fun getLastNotifiedUpdateVersionBlocking(): String = runBlocking {
        context.dataStore.data.first()[LAST_NOTIFIED_UPDATE_VERSION] ?: ""
    }

    /** Política de conflictos de saves (id de ConflictPolicy del core). */
    suspend fun setConflictPolicy(policyId: String) {
        context.dataStore.edit { it[CONFLICT_POLICY] = policyId }
    }

    fun getSyncWifiOnlyBlocking(): Boolean = runBlocking {
        context.dataStore.data.first()[SYNC_WIFI_ONLY] ?: false
    }

    fun getSyncChargingOnlyBlocking(): Boolean = runBlocking {
        context.dataStore.data.first()[SYNC_CHARGING_ONLY] ?: false
    }

    fun getSkippedVersionBlocking(): String = runBlocking {
        context.dataStore.data.first()[SKIPPED_VERSION] ?: ""
    }

    fun getConflictPolicyBlocking(): String = runBlocking {
        context.dataStore.data.first()[CONFLICT_POLICY] ?: "ask"
    }

    // ── Flows reactivos de los nuevos ajustes ─────────────────────────

    val syncWifiOnly: Flow<Boolean> = context.dataStore.data.map { it[SYNC_WIFI_ONLY] ?: false }
    val syncChargingOnly: Flow<Boolean> = context.dataStore.data.map { it[SYNC_CHARGING_ONLY] ?: false }
    val skippedVersion: Flow<String> = context.dataStore.data.map { it[SKIPPED_VERSION] ?: "" }
    val conflictPolicy: Flow<String> = context.dataStore.data.map { it[CONFLICT_POLICY] ?: "ask" }

    suspend fun setRetroArchBasePath(path: String) {
        context.dataStore.edit { it[RETROARCH_BASE_PATH] = path.trimEnd('/') }
    }

    /** Core de RetroArch elegido para una plataforma; null = automático. */
    fun retroArchCore(platformSlug: String): Flow<String?> =
        context.dataStore.data.map { it[retroArchCoreKey(platformSlug)] }

    suspend fun setRetroArchCore(platformSlug: String, core: String?) {
        context.dataStore.edit { prefs ->
            if (core.isNullOrBlank()) prefs.remove(retroArchCoreKey(platformSlug))
            else prefs[retroArchCoreKey(platformSlug)] = core
        }
    }

    fun getRetroArchCoreBlocking(platformSlug: String): String? = runCatching {
        runBlocking { context.dataStore.data.first()[retroArchCoreKey(platformSlug)] }
    }.getOrNull()

    private fun retroArchCoreKey(platformSlug: String) =
        stringPreferencesKey("retroarch_core_" + platformSlug.lowercase())

    suspend fun setTheme(id: String) {
        context.dataStore.edit { it[THEME] = id }
    }

    /** Fondo del launcher: "blur" (captura difuminada) o "solid" (degradado del tema). */
    val launcherBackground: Flow<String> = context.dataStore.data.map { it[LAUNCHER_BG] ?: "blur" }

    suspend fun setLauncherBackground(mode: String) {
        context.dataStore.edit { it[LAUNCHER_BG] = mode }
    }

    /** Radio de difuminado del fondo, en dp (0 = imagen nítida, 28 = valor histórico). */
    val launcherBlur: Flow<Float> = context.dataStore.data.map { it[LAUNCHER_BLUR] ?: 28f }

    suspend fun setLauncherBlur(radiusDp: Float) {
        context.dataStore.edit { it[LAUNCHER_BLUR] = radiusDp.coerceIn(0f, 28f) }
    }

    /** Persiste la vista de la biblioteca (rejilla / cover flow). */
    suspend fun setLibraryViewMode(mode: LibraryViewMode) {
        context.dataStore.edit { it[LIBRARY_VIEW_MODE] = mode.id }
    }

    /** Persiste el criterio de orden de la biblioteca. */
    suspend fun setLibrarySort(sort: LibrarySort) {
        context.dataStore.edit { it[LIBRARY_SORT] = sort.id }
    }

    /** Persiste el origen (todo / local / RomM) de la biblioteca. */
    suspend fun setLibrarySource(source: LibrarySource) {
        context.dataStore.edit { it[LIBRARY_SOURCE] = source.id }
    }

    /** Persiste el tamaño de tarjeta de la biblioteca. */
    suspend fun setLibraryCardSize(size: LibraryCardSize) {
        context.dataStore.edit { it[LIBRARY_CARD_SIZE] = size.id }
    }

    /** Persiste el estilo de carátula de la biblioteca. */
    suspend fun setLibraryCoverStyle(style: CoverStyle) {
        context.dataStore.edit { it[LIBRARY_COVER_STYLE] = style.id }
    }

    /**
     * Fija (o borra con `null`) el disco elegido de un grupo local. El mapa se
     * guarda codificado con [com.davidadrianrg.atril.core.localgames.ChosenDiscCodec].
     */
    suspend fun setLocalDiscChoice(groupKey: String, choiceId: String?) {
        context.dataStore.edit { prefs ->
            val choices = com.davidadrianrg.atril.core.localgames.ChosenDiscCodec
                .decode(prefs[LIBRARY_LOCAL_DISCS]).toMutableMap()
            if (choiceId.isNullOrBlank()) choices.remove(groupKey) else choices[groupKey] = choiceId
            prefs[LIBRARY_LOCAL_DISCS] = com.davidadrianrg.atril.core.localgames.ChosenDiscCodec.encode(choices)
        }
    }

    suspend fun setScraperCredentials(c: com.davidadrianrg.atril.core.localgames.ScraperCredentials) {
        context.dataStore.edit {
            it[SGDB_KEY] = c.steamGridDbKey.trim()
            it[SS_USER] = c.ssUser.trim()
            it[SS_PASSWORD] = c.ssPassword.trim()
        }
    }

    suspend fun setLanguage(tag: String) {
        context.dataStore.edit { it[LANGUAGE] = tag }
    }

    fun getLanguageBlocking(): String = runBlocking {
        context.dataStore.data.first()[LANGUAGE] ?: ""
    }

    suspend fun setSyncDeviceId(id: Int) {
        context.dataStore.edit { it[DEVICE_ID] = id }
    }

    suspend fun setSyncDeviceIdString(id: String) {
        context.dataStore.edit { it[DEVICE_ID_STRING] = id }
    }

    suspend fun setLastSync(timestamp: Long, summary: String) {
        context.dataStore.edit {
            it[LAST_SYNC_TIMESTAMP] = timestamp
            it[LAST_SYNC_SUMMARY] = summary
        }
    }

    /**
     * Persiste los conflictos pendientes como JSON para que la UI de
     * resolución sobreviva a reinicios de app/proceso.
     */
    suspend fun setLastSyncConflictsJson(json: String) {
        context.dataStore.edit { it[LAST_SYNC_CONFLICTS_JSON] = json }
    }

    suspend fun setLastSyncFailedJson(json: String) {
        context.dataStore.edit { it[LAST_SYNC_FAILED_JSON] = json }
    }

    fun getLastSyncConflictsJsonBlocking(): String =
        runBlocking {
            context.dataStore.data.first()[LAST_SYNC_CONFLICTS_JSON] ?: "[]"
        }

    val launcherDefaultDisplay: Flow<String> = context.dataStore.data.map {
        it[LAUNCHER_DEFAULT_DISPLAY] ?: "card"
    }

    suspend fun setLauncherDefaultDisplay(mode: String) {
        context.dataStore.edit { it[LAUNCHER_DEFAULT_DISPLAY] = mode }
    }

    val launchEmulatorOverrides: Flow<Map<String, String>> = context.dataStore.data.map {
        decodeOverrides(it[LAUNCH_EMULATOR_OVERRIDES].orEmpty())
    }

    /** Fija (o borra con null) el emulador de lanzamiento de una plataforma. */
    suspend fun setLaunchEmulatorOverride(platformSlug: String, familyId: String?) {
        context.dataStore.edit { prefs ->
            val current = decodeOverrides(prefs[LAUNCH_EMULATOR_OVERRIDES].orEmpty()).toMutableMap()
            if (familyId.isNullOrBlank()) current.remove(platformSlug) else current[platformSlug] = familyId
            prefs[LAUNCH_EMULATOR_OVERRIDES] = current.entries.joinToString(";") { "${it.key}=${it.value}" }
        }
    }

    private fun decodeOverrides(raw: String): Map<String, String> =
        raw.split(';').mapNotNull { entry ->
            val key = entry.substringBefore('=', "").trim()
            val value = entry.substringAfter('=', "").trim()
            if (key.isEmpty() || value.isEmpty()) null else key to value
        }.toMap()

    /** Copias de save por fichero antes de sobrescribir (0 = sin límite). */
    val saveBackupKeep: Flow<Int> = context.dataStore.data.map { it[SAVE_BACKUP_KEEP] ?: 5 }

    suspend fun setSaveBackupKeep(n: Int) { context.dataStore.edit { it[SAVE_BACKUP_KEEP] = n } }

    /** Backend de saves locales: «webdav» (por defecto) o «drive». */
    val saveCloudProvider: Flow<String> = context.dataStore.data.map { it[SAVE_CLOUD_PROVIDER] ?: "webdav" }
    val driveAccount: Flow<String> = context.dataStore.data.map { it[DRIVE_ACCOUNT] ?: "" }

    suspend fun setSaveCloudProvider(provider: String) {
        context.dataStore.edit { it[SAVE_CLOUD_PROVIDER] = provider }
    }

    suspend fun setDriveAccount(account: String) {
        context.dataStore.edit { it[DRIVE_ACCOUNT] = account }
    }

    fun getSaveCloudProviderBlocking(): String = runCatching {
        runBlocking { context.dataStore.data.first()[SAVE_CLOUD_PROVIDER] ?: "webdav" }
    }.getOrDefault("webdav")

    fun getDriveAccountBlocking(): String = runCatching {
        runBlocking { context.dataStore.data.first()[DRIVE_ACCOUNT] ?: "" }
    }.getOrDefault("")

    // ── Saves locales vía WebDAV ────────────────────────────────────────
    val webdavUrl: Flow<String> = context.dataStore.data.map { it[WEBDAV_URL] ?: "" }
    val webdavUser: Flow<String> = context.dataStore.data.map { it[WEBDAV_USER] ?: "" }
    val webdavPass: Flow<String> = context.dataStore.data.map { it[WEBDAV_PASS] ?: "" }
    val webdavEnabled: Flow<Boolean> = context.dataStore.data.map { (it[WEBDAV_ENABLED] ?: "false") == "true" }
    val webdavLastSync: Flow<String> = context.dataStore.data.map { it[WEBDAV_LAST_SYNC] ?: "" }

    suspend fun setWebDavUrl(url: String) { context.dataStore.edit { it[WEBDAV_URL] = url.trim() } }
    suspend fun setWebDavUser(user: String) { context.dataStore.edit { it[WEBDAV_USER] = user.trim() } }
    suspend fun setWebDavPass(pass: String) { context.dataStore.edit { it[WEBDAV_PASS] = pass } }
    suspend fun setWebDavEnabled(enabled: Boolean) {
        context.dataStore.edit { it[WEBDAV_ENABLED] = if (enabled) "true" else "false" }
    }
    suspend fun setWebDavLastSync(summary: String) {
        context.dataStore.edit { it[WEBDAV_LAST_SYNC] = summary }
    }

    fun getWebDavUrlBlocking(): String = runCatching {
        runBlocking { context.dataStore.data.first()[WEBDAV_URL] ?: "" }
    }.getOrDefault("")
    fun getWebDavUserBlocking(): String = runCatching {
        runBlocking { context.dataStore.data.first()[WEBDAV_USER] ?: "" }
    }.getOrDefault("")
    fun getWebDavPassBlocking(): String = runCatching {
        runBlocking { context.dataStore.data.first()[WEBDAV_PASS] ?: "" }
    }.getOrDefault("")
    fun getWebDavEnabledBlocking(): Boolean = runCatching {
        runBlocking { (context.dataStore.data.first()[WEBDAV_ENABLED] ?: "false") == "true" }
    }.getOrDefault(false)

    suspend fun setCompanionMode(enabled: Boolean) {
        context.dataStore.edit { it[COMPANION_MODE] = if (enabled) "true" else "false" }
    }

    suspend fun setSaveSyncEnabled(enabled: Boolean) {
        context.dataStore.edit { it[SAVE_SYNC_ENABLED] = if (enabled) "true" else "false" }
    }

    suspend fun setSaveSyncIntervalMinutes(minutes: Int) {
        context.dataStore.edit { it[SAVE_SYNC_INTERVAL_MINUTES] = minutes }
    }

    suspend fun setSaveSyncWatchEnabled(enabled: Boolean) {
        context.dataStore.edit { it[SAVE_SYNC_WATCH_ENABLED] = enabled }
    }

    suspend fun setEsdeDataDir(path: String) {
        context.dataStore.edit { it[ESDE_DATA_DIR] = path.trimEnd('/') }
    }

    suspend fun setEsdeExportEnabled(enabled: Boolean) {
        context.dataStore.edit { it[ESDE_EXPORT_ENABLED] = enabled }
    }

    suspend fun setMediaDownloadEnabled(enabled: Boolean) {
        context.dataStore.edit { it[MEDIA_DOWNLOAD_ENABLED] = enabled }
    }

    suspend fun setMediaDownloadPath(path: String) {
        // Se guarda tal cual: el campo de texto está ligado a este valor y recortar aquí
        // borraría el '/' o el espacio recién tecleado. GameMediaPaths.resolveRoot normaliza al leer.
        context.dataStore.edit { it[MEDIA_DOWNLOAD_PATH] = path }
    }

    // ── Blocking readers (for WorkManager / non-coroutine callers) ────

    /**
     * Synchronous read of the ROMs root path for use in WorkManager.
     */
    fun getRomsRootPathBlocking(): String {
        return runCatching {
            runBlocking { context.dataStore.data.first()[ROMS_ROOT_PATH] ?: DEFAULT_ROMS_PATH }
        }.getOrDefault(DEFAULT_ROMS_PATH)
    }

    /**
     * Synchronous read of the secondary ROMs path (SD card) for WorkManager.
     */
    fun getSecondaryRomsPathBlocking(): String {
        return runCatching {
            runBlocking {
                context.dataStore.data.first()[SECONDARY_ROMS_PATH] ?: DEFAULT_SECONDARY_ROMS_PATH
            }
        }.getOrDefault(DEFAULT_SECONDARY_ROMS_PATH)
    }

    /**
     * Synchronous read of the dual ROMs paths toggle. When true, downloads
     * ask the user which of the two configured roots to use.
     */
    fun getDualRomsPathsEnabledBlocking(): Boolean {
        return runCatching {
            runBlocking { context.dataStore.data.first()[DUAL_ROMS_PATHS_ENABLED] ?: false }
        }.getOrDefault(false)
    }

    /**
     * Synchronous read of the API key from EncryptedSharedPreferences.
     * Safe to call from a Worker's `doWork()` since SharedPreferences access
     * is already blocking and the data is already decrypted in memory.
     */
    fun getApiKeyBlocking(): String = _apiKeyFlow.value

    /**
     * Synchronous read of the server URL for use in WorkManager.
     */
    fun getServerUrlBlocking(): String {
        return runCatching {
            runBlocking { context.dataStore.data.first()[SERVER_URL] ?: "" }
        }.getOrDefault("")
    }

    /**
     * Synchronous read of the max concurrent downloads setting for use in
     * WorkManager (the [DownloadWorker] reads this to size its concurrency
     * semaphore before each run).
     *
     * The value is always coerced to the valid 1-5 range.
     */
    fun getMaxConcurrentDownloadsBlocking(): Int {
        return runCatching {
            runBlocking {
                context.dataStore.data.first()[MAX_CONCURRENT_DOWNLOADS]
                    ?: DEFAULT_MAX_DOWNLOADS
            }
        }.getOrDefault(DEFAULT_MAX_DOWNLOADS).coerceIn(1, 5)
    }

    fun getThemeBlocking(): String = runCatching {
        runBlocking { context.dataStore.data.first()[THEME] ?: "" }
    }.getOrDefault("")

    fun getLauncherBackgroundBlocking(): String = runCatching {
        runBlocking { context.dataStore.data.first()[LAUNCHER_BG] ?: "blur" }
    }.getOrDefault("blur")

    // ── Copia de seguridad genérica de preferencias (whitelist por nombre) ──
    /**
     * Snapshot de las preferencias no sensibles, con tipos etiquetados. Cubre
     * ajustes de sync, descargas, biblioteca, filtros, emuladores, vínculos y
     * fondos; excluye credenciales e identificadores de dispositivo.
     */
    suspend fun exportPreferences(): Map<String, String> =
        com.davidadrianrg.atril.data.backup.PreferenceSnapshot.encode(
            context.dataStore.data.first().asMap().mapKeys { it.key.name },
        )

    /**
     * Aplica un snapshot de [exportPreferences] en una sola transacción;
     * ignora claves bloqueadas y valores mal formados.
     */
    suspend fun importPreferences(values: Map<*, *>) {
        val decoded = com.davidadrianrg.atril.data.backup.PreferenceSnapshot.decode(values)
        if (decoded.isEmpty()) return
        context.dataStore.edit { prefs ->
            decoded.forEach { (name, value) ->
                when (value) {
                    is String -> prefs[stringPreferencesKey(name)] = value
                    is Boolean -> prefs[booleanPreferencesKey(name)] = value
                    is Int -> prefs[intPreferencesKey(name)] = value
                    is Long -> prefs[longPreferencesKey(name)] = value
                    is Float -> prefs[floatPreferencesKey(name)] = value
                }
            }
        }
    }

    // ── Vincular un juego de RomM con la app Android instalada ──
    // Formato plano `romId=paquete;...` para no depender de Moshi en R8.
    fun getInstalledLinksBlocking(): Map<String, String> = runCatching {
        runBlocking {
            context.dataStore.data.first()[INSTALLED_LINKS].orEmpty()
        }.split(';')
            .filter { it.contains('=') }
            .associate { it.substringBefore('=') to it.substringAfter('=') }
    }.getOrDefault(emptyMap())

    suspend fun setInstalledLink(romId: Int, packageName: String?) {
        // Lectura y escritura en la misma transacción: dos llamadas seguidas
        // ya no se pisan.
        context.dataStore.edit { prefs ->
            val links = prefs[INSTALLED_LINKS].orEmpty().split(';')
                .filter { it.contains('=') }
                .associate { it.substringBefore('=') to it.substringAfter('=') }
                .toMutableMap()
            if (packageName.isNullOrBlank()) links.remove(romId.toString()) else links[romId.toString()] = packageName
            val value = links.entries.joinToString(";") { "${it.key}=${it.value}" }
            if (value.isBlank()) prefs.remove(INSTALLED_LINKS) else prefs[INSTALLED_LINKS] = value
        }
    }

    // ── Fondo elegido a mano por juego (selector de media) ──
    fun getGameBackgroundBlocking(romId: Int): String? = runCatching {
        runBlocking { context.dataStore.data.first()[GAME_BACKGROUNDS] }
            .orEmpty().split(';')
            .mapNotNull { entry ->
                val key = entry.substringBefore('=')
                val value = entry.substringAfter('=', "")
                if (key == romId.toString() && value.isNotBlank()) value else null
            }.firstOrNull()
    }.getOrNull()

    suspend fun setGameBackground(romId: Int, path: String?) {
        context.dataStore.edit { prefs ->
            val current = prefs[GAME_BACKGROUNDS].orEmpty()
                .split(';').filter { it.contains('=') && it.substringBefore('=') != romId.toString() }
                .toMutableList()
            if (path != null) current += "$romId=$path"
            val value = current.joinToString(";")
            if (value.isBlank()) prefs.remove(GAME_BACKGROUNDS) else prefs[GAME_BACKGROUNDS] = value
        }
    }

    fun getRetroArchBasePathBlocking(): String {
        return runCatching {
            runBlocking { context.dataStore.data.first()[RETROARCH_BASE_PATH] ?: DEFAULT_RETROARCH_PATH }
        }.getOrDefault(DEFAULT_RETROARCH_PATH)
    }

    fun getSyncIntervalMinutesBlocking(): Int {
        return runCatching {
            runBlocking { context.dataStore.data.first()[SAVE_SYNC_INTERVAL_MINUTES] ?: 0 }
        }.getOrDefault(0)
    }

    /** Lectura síncrona de la vigilancia en tiempo real (para el servicio y BootReceiver). */
    fun getSaveSyncWatchEnabledBlocking(): Boolean {
        return runCatching {
            runBlocking { context.dataStore.data.first()[SAVE_SYNC_WATCH_ENABLED] ?: false }
        }.getOrDefault(false)
    }

    /** Lectura síncrona del toggle de sync de saves (para Workers y Application). */
    fun getCompanionModeBlocking(): Boolean {
        return runCatching {
            runBlocking { (context.dataStore.data.first()[COMPANION_MODE] ?: "false") == "true" }
        }.getOrDefault(false)
    }

    fun getSaveSyncEnabledBlocking(): Boolean {
        return runCatching {
            runBlocking { (context.dataStore.data.first()[SAVE_SYNC_ENABLED] ?: "true") == "true" }
        }.getOrDefault(true)
    }

    fun getSyncDeviceIdBlocking(): Int? {
        return runCatching {
            runBlocking { context.dataStore.data.first()[DEVICE_ID] }
        }.getOrNull()
    }

    fun getSyncDeviceIdStringBlocking(): String? {
        return runCatching {
            runBlocking { context.dataStore.data.first()[DEVICE_ID_STRING] }
        }.getOrNull()
    }

    fun getEsdeDataDirBlocking(): String {
        return runCatching {
            runBlocking { context.dataStore.data.first()[ESDE_DATA_DIR] ?: DEFAULT_ESDE_DATA_DIR }
        }.getOrDefault(DEFAULT_ESDE_DATA_DIR)
    }

    fun getMediaDownloadPathBlocking(): String = runCatching {
        runBlocking { context.dataStore.data.first()[MEDIA_DOWNLOAD_PATH] ?: "" }
    }.getOrDefault("")

    fun getMediaDownloadEnabledBlocking(): Boolean = runCatching {
        runBlocking { context.dataStore.data.first()[MEDIA_DOWNLOAD_ENABLED] ?: false }
    }.getOrDefault(false)
}

data class ServerConfig(
    val serverUrl: String,
    val apiKey: String,
    val romsRootPath: String,
    val maxConcurrentDownloads: Int,
    /** Descargar ROMs solo por WiFi (saves se sincronizan por cualquier red). */
    val wifiOnlyDownloads: Boolean = false,
    /** Modo dos rutas de ROMs (memoria interna + tarjeta SD). */
    val dualRomsPathsEnabled: Boolean = false,
    /** Segunda ruta de ROMs (normalmente la tarjeta SD). Solo usa si dualRomsPathsEnabled. */
    val secondaryRomsPath: String = "",
    /** El usuario eligió usar Atril sin RomM (solo juegos locales). */
    val localOnly: Boolean = false,
) {
    /** RomM conectado (servidor + token). */
    val isConfigured: Boolean get() = serverUrl.isNotEmpty() && apiKey.isNotEmpty()

    /** Se puede entrar a la app: RomM conectado o modo solo-local elegido. */
    val canStart: Boolean get() = isConfigured || localOnly
}
