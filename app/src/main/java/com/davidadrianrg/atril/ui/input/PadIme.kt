package com.davidadrianrg.atril.ui.input

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/**
 * Los campos de texto NO deben abrir el teclado cuando el foco pasa por ellos
 * con el mando (solo marcarlos); el teclado se abre al pulsar A/Enter.
 *
 * Modo mando: [PadEvents.padNavigationActive] se activa con cualquier tecla de
 * mando y se desactiva con un toque (el toque sí debe abrir el teclado).
 * Añádelo DESPUÉS de los modificadores de TextField.
 */
fun Modifier.dpadIme(): Modifier = composed {
    val keyboard = LocalSoftwareKeyboardController.current
    this
        .onFocusChanged { state ->
            if (state.isFocused && PadEvents.padNavigationActive) {
                keyboard?.hide()
            }
        }
        .onPreviewKeyEvent { ev ->
            if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (ev.key) {
                Key.Enter, Key.DirectionCenter, Key.ButtonA -> {
                    keyboard?.show()
                    false // el TextField procesa Enter normalmente
                }
                else -> false
            }
        }
}
