package es.davidadrianrg.atril.ui.focus

import android.view.KeyEvent
import kotlin.math.abs

/** Acciones que el mando puede disparar sobre la navegación y el foco. */
enum class GamepadAction {
    UP,
    DOWN,
    LEFT,
    RIGHT,
    CONFIRM,
    BACK,
    PREVIOUS_TAB,
    NEXT_TAB,
    MENU,
}

/**
 * Mapa puro de códigos de tecla de mando/teclado a acciones de la app.
 * Se usa en las pruebas JVM para fijar el contrato del mapa de botones sin
 * depender de un dispositivo; los códigos son los nativos de Android.
 */
object GamepadKeyMap {
    fun actionFor(keyCode: Int): GamepadAction? = when (keyCode) {
        KeyEvent.KEYCODE_DPAD_UP -> GamepadAction.UP
        KeyEvent.KEYCODE_DPAD_DOWN -> GamepadAction.DOWN
        KeyEvent.KEYCODE_DPAD_LEFT -> GamepadAction.LEFT
        KeyEvent.KEYCODE_DPAD_RIGHT -> GamepadAction.RIGHT
        KeyEvent.KEYCODE_BUTTON_A,
        KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_DPAD_CENTER,
        KeyEvent.KEYCODE_NUMPAD_ENTER,
        -> GamepadAction.CONFIRM
        KeyEvent.KEYCODE_BUTTON_B,
        KeyEvent.KEYCODE_ESCAPE,
        -> GamepadAction.BACK
        KeyEvent.KEYCODE_BUTTON_L1 -> GamepadAction.PREVIOUS_TAB
        KeyEvent.KEYCODE_BUTTON_R1 -> GamepadAction.NEXT_TAB
        KeyEvent.KEYCODE_BUTTON_START,
        KeyEvent.KEYCODE_MENU,
        -> GamepadAction.MENU
        else -> null
    }

    /** Teclas que confirman/activan el elemento enfocado. */
    fun isConfirmKey(keyCode: Int): Boolean = actionFor(keyCode) == GamepadAction.CONFIRM

    /** Teclas de dirección física (D-pad, stick y flechas de teclado). */
    fun isDirectionalKey(keyCode: Int): Boolean = when (actionFor(keyCode)) {
        GamepadAction.UP,
        GamepadAction.DOWN,
        GamepadAction.LEFT,
        GamepadAction.RIGHT,
        -> true
        else -> false
    }

    /** Dirección a la que apunta una tecla, o null si no es de dirección. */
    fun directionFor(keyCode: Int): GamepadAction? = when (actionFor(keyCode)) {
        GamepadAction.UP, GamepadAction.DOWN, GamepadAction.LEFT, GamepadAction.RIGHT ->
            actionFor(keyCode)
        else -> null
    }
}

/**
 * Cadencia de repetición al mantener pulsada una dirección: el primer
 * movimiento es inmediato y, tras una pausa corta, se repite cada vez más
 * rápido para recorrer listas largas sin pulsar la cruceta N veces.
 */
object GamepadRepeat {
    const val INITIAL_DELAY_MS: Long = 320L
    const val SLOW_INTERVAL_MS: Long = 100L
    const val FAST_INTERVAL_MS: Long = 55L
    const val ACCELERATE_AFTER_REPEATS: Int = 6

    /**
     * Espera antes de la repetición número [repeatIndex] (0 = la primera).
     * Nunca es creciente: pausa inicial → ritmo lento → ritmo rápido.
     */
    fun delayBefore(repeatIndex: Int): Long {
        val index = repeatIndex.coerceAtLeast(0)
        return when {
            index == 0 -> INITIAL_DELAY_MS
            index < ACCELERATE_AFTER_REPEATS -> SLOW_INTERVAL_MS
            else -> FAST_INTERVAL_MS
        }
    }
}

/**
 * Traduce los ejes del stick/hat analógico (eventos genéricos de Android,
 * `onGenericMotionEvent`) a una dirección de foco. El hat (cruceta de algunos
 * mandos que llega como eje) tiene prioridad sobre el stick; el eje dominante
 * decide la dirección y hay zona muerta para evitar deriva.
 */
object GamepadStick {
    const val DEADZONE: Float = 0.55f
    private const val HAT_THRESHOLD: Float = 0.5f

    fun actionFor(
        hatX: Float,
        hatY: Float,
        stickX: Float,
        stickY: Float,
    ): GamepadAction? {
        val hatActive = abs(hatX) > HAT_THRESHOLD || abs(hatY) > HAT_THRESHOLD
        val x = if (hatActive) hatX else stickX
        val y = if (hatActive) hatY else stickY
        if (abs(x) < DEADZONE && abs(y) < DEADZONE) return null
        // En Android +X es derecha y +Y es abajo (tanto en stick como en hat).
        return if (abs(x) >= abs(y)) {
            if (x > 0f) GamepadAction.RIGHT else GamepadAction.LEFT
        } else {
            if (y > 0f) GamepadAction.DOWN else GamepadAction.UP
        }
    }
}
