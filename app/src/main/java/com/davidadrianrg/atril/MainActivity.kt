package com.davidadrianrg.atril

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import kotlin.math.abs
import com.davidadrianrg.atril.core.input.PadAction
import com.davidadrianrg.atril.core.input.PadKeyMap
import com.davidadrianrg.atril.core.input.StickRepeater
import com.davidadrianrg.atril.ui.input.PadEvents
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import com.davidadrianrg.atril.data.local.SettingsDataStore
import com.davidadrianrg.atril.data.update.UpdateNotificationManager
import com.davidadrianrg.atril.ui.navigation.RomMSyncApp
import com.davidadrianrg.atril.ui.theme.RomMSyncTheme
import com.davidadrianrg.atril.util.LocaleController
import com.davidadrianrg.atril.util.hasNotificationPermission
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

@android.annotation.SuppressLint("RestrictedApi")
class MainActivity : ComponentActivity() {

    private val leftStick = StickRepeater()

    /**
     * Mando: A → "pulsar" el elemento enfocado (DPAD_CENTER), B → atrás, Start/Mode → menú.
     * El D-pad ya lo traduce Android a DPAD_* y Compose mueve el foco; el stick izquierdo se
     * convierte en DPAD con repetición (ver [onGenericMotionEvent]). Solo actúa con eventos
     * de dispositivos de mando, nunca con el teclado, y no escribe texto.
     */
    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        if (ev.action == android.view.MotionEvent.ACTION_DOWN) {
            com.davidadrianrg.atril.ui.input.PadEvents.padNavigationActive = false
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            com.davidadrianrg.atril.ui.input.PadEvents.padNavigationActive = true
        }
        val fromPad = event.source and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD ||
            event.source and InputDevice.SOURCE_JOYSTICK == InputDevice.SOURCE_JOYSTICK
        if (!fromPad) return super.dispatchKeyEvent(event)
        val padAction = PadKeyMap.fromAndroidKeyCode(event.keyCode)
        when (padAction) {
            // Con el menú abierto el D-pad navega el menú, no el carrusel.
            PadAction.UP, PadAction.DOWN, PadAction.LEFT, PadAction.RIGHT -> {
                if (PadEvents.menuOpen) {
                    if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                        padAction?.let { PadEvents.menuNav.tryEmit(it) }
                    }
                    return true
                }
            }
            PadAction.SELECT -> {
                if (PadEvents.menuOpen) {
                    if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                        PadEvents.menuNav.tryEmit(PadAction.SELECT)
                    }
                    return true
                }
                if (event.keyCode == KeyEvent.KEYCODE_BUTTON_A) {
                    return super.dispatchKeyEvent(
                        KeyEvent(event.downTime, event.eventTime, event.action, KeyEvent.KEYCODE_DPAD_CENTER, event.repeatCount),
                    )
                }
            }
            PadAction.BACK -> {
                if (event.action == KeyEvent.ACTION_UP) onBackPressedDispatcher.onBackPressed()
                return true
            }
            PadAction.MENU -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) PadEvents.menu.tryEmit(Unit)
                return true
            }
            PadAction.SEARCH -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) PadEvents.search.tryEmit(Unit)
                return true
            }
            PadAction.DETAILS -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) PadEvents.details.tryEmit(Unit)
                return true
            }
            PadAction.FAVORITE -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) PadEvents.favorite.tryEmit(Unit)
                return true
            }
            PadAction.PREV_PAGE, PadAction.NEXT_PAGE -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    PadEvents.page.tryEmit(if (PadKeyMap.fromAndroidKeyCode(event.keyCode) == PadAction.PREV_PAGE) -1 else 1)
                }
                return true
            }
            else -> {}
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.source and InputDevice.SOURCE_JOYSTICK == InputDevice.SOURCE_JOYSTICK &&
            event.action == MotionEvent.ACTION_MOVE
        ) {
            val dir = leftStick.update(event.getAxisValue(MotionEvent.AXIS_X), event.getAxisValue(MotionEvent.AXIS_Y), event.eventTime)
            val code = when (dir) {
                PadAction.UP -> KeyEvent.KEYCODE_DPAD_UP
                PadAction.DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
                PadAction.LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
                PadAction.RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
                else -> null
            }
            if (code != null) {
                val t = event.eventTime
                super.dispatchKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0))
                super.dispatchKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0))
                return true
            }
            // Mientras el stick está inclinado hay que consumir también los eventos sin pulsación
            // (entre repeticiones): si no, el SyntheticJoystickHandler de ViewRootImpl convierte
            // AXIS_X/Y en DPAD por su cuenta y el foco avanza dos veces. Con el stick centrado se
            // deja pasar para que los mandos que reportan la cruceta como HAT sigan funcionando.
            if (abs(event.getAxisValue(MotionEvent.AXIS_X)) >= 0.5f || abs(event.getAxisValue(MotionEvent.AXIS_Y)) >= 0.5f) {
                return true
            }
        }
        return super.onGenericMotionEvent(event)
    }

    /**
     * Petición de navegación pendiente que llega con un intent nuevo (Home,
     * notificación) estando la actividad viva (`singleTask`). La UI la
     * consume y la pone a null, así una recomposición completa (cambio de
     * idioma) no la repite.
     */
    private val pendingNavRequest = androidx.compose.runtime.mutableStateOf<com.davidadrianrg.atril.ui.navigation.NavRequestEvent?>(null)
    private var navRequestSeq = 0L

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val request = com.davidadrianrg.atril.ui.navigation.AppIntentRouter.route(
            action = intent.action,
            categories = intent.categories,
            openUpdates = intent.getBooleanExtra(UpdateNotificationManager.EXTRA_OPEN_UPDATES, false),
            openEmulators = intent.getBooleanExtra(
                com.davidadrianrg.atril.emulators.EmulatorUpdateWorker.EXTRA_OPEN_EMULATORS,
                false,
            ),
        ) ?: return
        pendingNavRequest.value = com.davidadrianrg.atril.ui.navigation.NavRequestEvent(request, ++navRequestSeq)
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* La app seguirá funcionando aunque se deniegue. */ }

    /**
     * Atril vuelve a primer plano: la partida que se estaba contando termina
     * (el emulador ya no está delante). Sin sesión abierta, o si duró menos de
     * 5 s, no se guarda nada.
     */
    override fun onResume() {
        super.onResume()
        val container = (applicationContext as RomMSyncApplication).container
        container.playStats.endSession()
        // Vigilancia de saves pausada por Android (M2): en primer plano se puede reanudar.
        lifecycleScope.launch {
            runCatching { container.saveSyncManager.resumeWatchIfNeeded(container.settingsDataStore) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Idioma guardado ("" = sistema) antes de componer la primera pantalla.
        val languageTag = runBlocking {
            SettingsDataStore.get(applicationContext).getLanguageBlocking()
        }
        LocaleController.apply(languageTag)

        holdSplashUntilSettingsLoad()

        val openUpdates = intent?.getBooleanExtra(UpdateNotificationManager.EXTRA_OPEN_UPDATES, false) == true
        val openEmulators = intent?.getBooleanExtra(
            com.davidadrianrg.atril.emulators.EmulatorUpdateWorker.EXTRA_OPEN_EMULATORS,
            false,
        ) == true

        setContent {
            val revision by LocaleController.revision.collectAsState()
            key(revision) {
                val themeId by remember { SettingsDataStore.get(applicationContext).theme }.collectAsState(initial = "")
                RomMSyncTheme(theme = com.davidadrianrg.atril.core.theme.AppTheme.fromId(themeId)) {
                    RomMSyncApp(
                        startInUpdates = openUpdates,
                        startInEmulators = openEmulators,
                        navRequest = pendingNavRequest.value,
                        onNavRequestHandled = { handled ->
                            if (pendingNavRequest.value?.id == handled) pendingNavRequest.value = null
                        },
                    )
                    com.davidadrianrg.atril.ui.components.CrashReportDialog()
                }
            }
        }

        // Android 13+: sin este permiso no se pueden mostrar las notificaciones
        // de actualización ni las de sync. Se pide una vez al abrir la app.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasNotificationPermission(this)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /**
     * M5: la splash del sistema sigue en pantalla hasta la primera emisión de
     * los ajustes (o [StartupGate.MAX_SPLASH_MS]), en vez de pintar un frame
     * vacío mientras `RomMSyncApp` espera para elegir destino. Es la técnica
     * de la documentación de SplashScreen: cancelar el dibujado en `onPreDraw`.
     */
    private fun holdSplashUntilSettingsLoad() {
        val ready = java.util.concurrent.atomic.AtomicBoolean(false)
        val settings = (applicationContext as RomMSyncApplication).container.settingsRepository.settings
        lifecycleScope.launch {
            kotlinx.coroutines.withTimeoutOrNull(
                com.davidadrianrg.atril.ui.navigation.StartupGate.MAX_SPLASH_MS,
            ) { settings.first() }
            ready.set(true)
        }
        val content = findViewById<android.view.View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(
            object : android.view.ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    if (!ready.get()) return false
                    content.viewTreeObserver.removeOnPreDrawListener(this)
                    return true
                }
            },
        )
    }
}
