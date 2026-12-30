@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class,
)

package es.davidadrianrg.atril.ui.focus

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foco visible inequívoco para Android (mando, teclado y toque):
 *  - borde de 2,5 dp con colorScheme.primary,
 *  - tinte sutil del contenido con el color primario,
 *  - escala ligera del elemento enfocado.
 * Además pide el foco al pulsar con el dedo (el toque sincroniza el foco)
 * y hace scroll automático para mantener visible el elemento enfocado.
 */
@Composable
fun Modifier.atrilFocusVisual(
    shape: Shape,
    borderWidth: Dp = 2.5.dp,
    scale: Float = 1.04f,
    tintAlpha: Float = 0.14f,
    focusRequester: FocusRequester? = null,
): Modifier = composed {
    val colors = MaterialTheme.colorScheme
    val ownRequester = remember { FocusRequester() }
    val requester = focusRequester ?: ownRequester
    val view = LocalView.current
    var focused by remember { mutableStateOf(false) }
    val animatedScale by animateFloatAsState(
        targetValue = if (focused) scale else 1f,
        animationSpec = tween(durationMillis = 130),
        label = "atrilFocusScale",
    )
    val bringIntoView = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()

    this
        .focusRequester(requester)
        .bringIntoViewRequester(bringIntoView)
        .onFocusChanged { state ->
            val nowFocused = state.isFocused
            if (nowFocused && !focused) {
                FocusReturnTracker.onFocusGained(requester, view)
                scope.launch {
                    runCatching { bringIntoView.bringIntoView() }
                }
            } else if (!nowFocused && focused) {
                FocusReturnTracker.onFocusLost(requester)
            }
            focused = nowFocused
        }
        .pointerInput(requester) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.type == PointerEventType.Press) {
                        // El toque con dedo sincroniza el foco con lo pulsado.
                        runCatching { requester.requestFocus() }
                    }
                }
            }
        }
        .graphicsLayer {
            scaleX = animatedScale
            scaleY = animatedScale
        }
        .then(
            if (focused) {
                Modifier.focusOverlay(shape, colors.primary, borderWidth, tintAlpha)
            } else {
                Modifier
            }
        )
}

private fun Modifier.focusOverlay(
    shape: Shape,
    color: Color,
    borderWidth: Dp,
    tintAlpha: Float,
): Modifier = drawWithContent {
    drawContent()
    val stroke = borderWidth.toPx()
    val alphaColor = color.copy(alpha = tintAlpha)
    when (val outline = shape.createOutline(size, layoutDirection, this)) {
        is Outline.Rounded -> {
            val path = Path().apply { addRoundRect(outline.roundRect) }
            clipPath(path) {
                drawRect(alphaColor)
            }
            drawPath(path, color, style = Stroke(width = stroke))
        }
        is Outline.Rectangle -> {
            drawRect(alphaColor)
            val half = stroke / 2f
            drawRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(half, half),
                size = androidx.compose.ui.geometry.Size(
                    size.width - stroke,
                    size.height - stroke,
                ),
                style = Stroke(width = stroke),
            )
        }
        else -> {
            drawRect(alphaColor)
            drawRect(color, style = Stroke(width = stroke))
        }
    }
}

/**
 * Pide el foco cuando el árbol y la ventana están listos.
 *
 * Si la ventana aún no tiene foco (una hoja o un diálogo que se está abriendo
 * o cerrando, o una pantalla que acaba de navegar), `requestFocus` se pierde
 * en silencio; por eso se espera a `view.hasWindowFocus()` y solo entonces se
 * pide el foco, una vez (reintentar cada frame deja el foco sin aplicar).
 */
suspend fun requestFocusWhenReady(
    requester: FocusRequester,
    view: View? = null,
    attempts: Int = 40,
): Boolean {
    if (view != null) {
        var waited = 0
        while (!view.hasWindowFocus() && waited < 150) {
            delay(16)
            waited++
        }
    }
    for (attempt in 0 until attempts) {
        delay(16)
        val requested = runCatching { requester.requestFocus() }.isSuccess
        if (requested) return true
        delay(32)
    }
    return false
}

/** Foco inicial de una pantalla u hoja: se dispara una vez cuando la clave cambia. */
@Composable
fun InitialFocusEffect(requester: FocusRequester, key: Any?, enabled: Boolean = true) {
    val view = LocalView.current
    LaunchedEffect(key, enabled) {
        if (enabled) requestFocusWhenReady(requester, view)
    }
}

/**
 * Pide el foco inicial cuando la ventana del diálogo/hoja gana el foco de
 * verdad. `requestFocus` antes de que la ventana sea el foco de entrada se
 * pierde en silencio: la ventana aún no recibe teclas y, al ganar el foco,
 * Compose limpia el foco pedido. Escuchar el cambio de foco de la ventana y
 * pedirlo en el siguiente frame garantiza que la petición se aplica.
 */
@Composable
fun WindowFocusInitialEffect(requester: FocusRequester, key: Any? = Unit, enabled: Boolean = true) {
    val view = LocalView.current
    val currentRequester by rememberUpdatedState(requester)
    DisposableEffect(view, key, enabled) {
        if (!enabled) {
            onDispose { }
        } else {
            val request = {
                view.post { runCatching { currentRequester.requestFocus() } }
            }
            val listener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
                if (hasFocus) request()
            }
            view.viewTreeObserver.addOnWindowFocusChangeListener(listener)
            if (view.hasWindowFocus()) request()
            onDispose { view.viewTreeObserver.removeOnWindowFocusChangeListener(listener) }
        }
    }
}

/**
 * Último control enfocado (registrado por [atrilFocusVisual]) y su ventana,
 * para devolver el foco al elemento que abrió una hoja o un diálogo cuando se
 * cierra.
 */
object FocusReturnTracker {
    private var lastFocused: FocusRequester? = null
    private var lastFocusedView: View? = null
    private var currentFocused: FocusRequester? = null

    fun onFocusGained(requester: FocusRequester, view: View?) {
        lastFocused = requester
        lastFocusedView = view
        currentFocused = requester
    }

    fun onFocusLost(requester: FocusRequester) {
        if (currentFocused === requester) currentFocused = null
    }

    fun current(): FocusRequester? = currentFocused

    fun last(): FocusRequester? = lastFocused

    fun lastView(): View? = lastFocusedView
}

private val DialogFocusReturnScope =
    CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

/**
 * Restaura el foco al control que estaba enfocado antes de abrir un diálogo u
 * hoja (que viven en otra ventana) cuando este se cierra. Debe llamarse al
 * inicio del contenido del diálogo/hoja para capturar el foco de origen antes
 * de que su foco inicial sobrescriba el registro.
 */
@Composable
fun rememberDialogFocusReturn() {
    val opener = remember { FocusReturnTracker.last() }
    val openerView = remember { FocusReturnTracker.lastView() }
    DisposableEffect(Unit) {
        onDispose {
            val target = opener ?: return@onDispose
            DialogFocusReturnScope.launch {
                // Deja que la ventana del diálogo/hoja termine de cerrarse y
                // que la ventana de origen recupere el foco.
                delay(60)
                requestFocusWhenReady(target, openerView)
            }
        }
    }
}

private const val STICK_DIRECTION_KEY = -1

private fun GamepadAction.toFocusDirection(): FocusDirection? = when (this) {
    GamepadAction.UP -> FocusDirection.Up
    GamepadAction.DOWN -> FocusDirection.Down
    GamepadAction.LEFT -> FocusDirection.Left
    GamepadAction.RIGHT -> FocusDirection.Right
    else -> null
}

/**
 * Mueve el foco una vez al pulsar una dirección y, si se mantiene pulsada,
 * repite con [GamepadRepeat]: pausa inicial + aceleración. Los eventos de
 * repetición del sistema se ignoran (`repeatCount > 0`) para no duplicar pasos.
 */
private class DirectionRepeater(
    private val scope: CoroutineScope,
    private val focusManager: () -> FocusManager?,
) {
    private var job: Job? = null
    private var activeKeyCode: Int? = null

    fun press(direction: FocusDirection, keyCode: Int? = null) {
        val fm = focusManager() ?: return
        fm.moveFocus(direction)
        job?.cancel()
        activeKeyCode = keyCode
        job = scope.launch {
            var repeatIndex = 0
            while (isActive) {
                delay(GamepadRepeat.delayBefore(repeatIndex))
                focusManager()?.moveFocus(direction)
                repeatIndex++
            }
        }
    }

    fun release(keyCode: Int? = null) {
        if (keyCode != null && activeKeyCode != null && keyCode != activeKeyCode) return
        cancel()
    }

    fun cancel() {
        job?.cancel()
        job = null
        activeKeyCode = null
    }
}

@Composable
private fun rememberDirectionRepeater(focusManager: () -> FocusManager?): DirectionRepeater {
    val scope = rememberCoroutineScope()
    val managerState = rememberUpdatedState(focusManager)
    val repeater = remember(scope) {
        DirectionRepeater(scope) { managerState.value() }
    }
    DisposableEffect(repeater) {
        onDispose { repeater.cancel() }
    }
    return repeater
}

/**
 * Stick analógico/hat: Android entrega los ejes como eventos genéricos
 * (`onGenericMotionEvent`), no como `KEYCODE_DPAD_*`. Se traducen con
 * [GamepadStick] a la misma repetición que el D-pad. Solo se consumen eventos
 * de joystick/mando en movimiento; el resto siguen su curso normal.
 */
@Composable
private fun StickNavigationEffect(
    view: View?,
    enabled: Boolean,
    repeater: DirectionRepeater,
) {
    DisposableEffect(view, enabled, repeater) {
        if (!enabled || view == null) {
            onDispose { repeater.release(STICK_DIRECTION_KEY) }
        } else {
            var currentDirection: FocusDirection? = null
            val listener = View.OnGenericMotionListener { _, event ->
                if (event.action != MotionEvent.ACTION_MOVE ||
                    !event.isFromSource(InputDevice.SOURCE_JOYSTICK)
                ) {
                    false
                } else {
                    val action = GamepadStick.actionFor(
                        hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X),
                        hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y),
                        stickX = event.getAxisValue(MotionEvent.AXIS_X),
                        stickY = event.getAxisValue(MotionEvent.AXIS_Y),
                    )
                    val direction = action?.toFocusDirection()
                    if (direction != currentDirection) {
                        currentDirection = direction
                        if (direction == null) {
                            repeater.release(STICK_DIRECTION_KEY)
                        } else {
                            repeater.press(direction, STICK_DIRECTION_KEY)
                        }
                    }
                    true
                }
            }
            view.setOnGenericMotionListener(listener)
            onDispose {
                repeater.release(STICK_DIRECTION_KEY)
                view.setOnGenericMotionListener(null)
            }
        }
    }
}

/**
 * Mapa de botones (documentado también en README):
 *  - D-pad / stick (KEYCODE_DPAD_* y ejes de joystick): mueve el foco (arriba/abajo/izquierda/derecha).
 *  - A (KEYCODE_BUTTON_A) / Enter / DPAD_CENTER: activa el elemento enfocado.
 *  - B (KEYCODE_BUTTON_B) / Esc: vuelve o cierra la hoja/diálogo.
 *  - LB / RB (KEYCODE_BUTTON_L1 / R1): pestaña anterior / siguiente; si el
 *    contenedor pasa [onPagePrevious]/[onPageNext] (un visor abierto), paginan
 *    en su lugar sin cambiar la pestaña de debajo.
 *  - Start (KEYCODE_BUTTON_START): abre Ajustes (o vuelve a Estantería si ya estás en Ajustes).
 * Mantener pulsada una dirección (D-pad, stick o hat) repite el movimiento con
 * pausa inicial y aceleración ([GamepadRepeat]).
 */
@Composable
fun Modifier.gamepadNavigation(
    onBack: (() -> Unit)? = null,
    onPreviousTab: (() -> Unit)? = null,
    onNextTab: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    onPagePrevious: (() -> Unit)? = null,
    onPageNext: (() -> Unit)? = null,
    directional: Boolean = true,
): Modifier {
    val focusManager = LocalFocusManager.current
    val view = LocalView.current
    val repeater = rememberDirectionRepeater { focusManager }
    StickNavigationEffect(view = view, enabled = directional, repeater = repeater)
    val backDispatcher = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current
        ?.onBackPressedDispatcher
    return this
        .onPreviewKeyEvent { event ->
            val code = event.nativeKeyEvent.keyCode
            val down = event.type == KeyEventType.KeyDown
            val paging = GamepadPaging.directionFor(code)
            val pageAction = when (paging) {
                GamepadPaging.Direction.PREVIOUS -> onPagePrevious
                GamepadPaging.Direction.NEXT -> onPageNext
                null -> null
            }
            val tabAction = when (paging) {
                GamepadPaging.Direction.PREVIOUS -> onPreviousTab
                GamepadPaging.Direction.NEXT -> onNextTab
                null -> null
            }
            when {
                code == KeyEvent.KEYCODE_BUTTON_B || code == KeyEvent.KEYCODE_ESCAPE -> {
                    if (down) {
                        if (onBack != null) onBack.invoke()
                        else backDispatcher?.onBackPressed()
                    }
                    true
                }
                // Con un visor abierto, LB/RB paginan en vez de cambiar la
                // pestaña que hay debajo.
                pageAction != null -> {
                    if (down) pageAction.invoke()
                    true
                }
                tabAction != null -> {
                    if (down) tabAction.invoke()
                    true
                }
                (code == KeyEvent.KEYCODE_BUTTON_START || code == KeyEvent.KEYCODE_MENU) &&
                    onMenu != null -> {
                    if (down) onMenu.invoke()
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_A -> {
                    if (down) {
                        // Los botones Compose ya reaccionan a DPAD_CENTER/Enter;
                        // traducimos A para que active exactamente el foco actual.
                        dispatchConfirmToView(view)
                    }
                    true
                }
                else -> false
            }
        }
        .then(
            if (directional) {
                Modifier.onKeyEvent { event ->
                    if (event.isCtrlPressed) return@onKeyEvent false
                    val code = event.nativeKeyEvent.keyCode
                    val direction = GamepadKeyMap.directionFor(code)?.toFocusDirection()
                        ?: return@onKeyEvent false
                    when (event.type) {
                        KeyEventType.KeyDown -> {
                            // Las repeticiones del sistema se ignoran: la cadencia
                            // (pausa + aceleración) la marca DirectionRepeater.
                            if (event.nativeKeyEvent.repeatCount == 0) {
                                repeater.press(direction, code)
                            }
                            true
                        }
                        KeyEventType.KeyUp -> {
                            repeater.release(code)
                            true
                        }
                        else -> false
                    }
                }
            } else {
                Modifier
            }
        )
}

private fun dispatchConfirmToView(view: View) {
    val down = KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER)
    val up = KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER)
    view.dispatchKeyEvent(down)
    view.dispatchKeyEvent(up)
}

/** Captura la vista y el FocusManager de la ventana del diálogo (el diálogo es otra ventana). */
@Composable
private fun CaptureDialogLocals(
    onView: (View) -> Unit,
    onFocusManager: (FocusManager) -> Unit,
) {
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    androidx.compose.runtime.SideEffect {
        onView(view)
        onFocusManager(focusManager)
    }
}

/**
 * AlertDialog con navegación de mando: captura los locals de la ventana del
 * diálogo para que A/Enter/DPAD_CENTER actúen sobre el foco, B/Esc cierren y
 * D-pad/teclas de dirección muevan el foco dentro del diálogo. El foco inicial
 * cae en el primer elemento enfocable (el botón de confirmación).
 */
@Composable
fun AtrilAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    var dialogView by remember { mutableStateOf<View?>(null) }
    var dialogFocusManager by remember { mutableStateOf<FocusManager?>(null) }
    val repeater = rememberDirectionRepeater { dialogFocusManager }
    rememberDialogFocusReturn()
    StickNavigationEffect(view = dialogView, enabled = true, repeater = repeater)
    LaunchedEffect(dialogFocusManager) {
        val fm = dialogFocusManager ?: return@LaunchedEffect
        // El foco inicial cae en el primer elemento enfocable del diálogo en
        // cuanto la ventana del diálogo tiene foco (`Enter` entra desde fuera
        // del grupo de foco; `Next` como respaldo). Antes de eso, moveFocus se
        // pierde en silencio.
        repeat(150) {
            withFrameNanos { }
            val view = dialogView
            if (view != null && view.hasWindowFocus()) {
                val moved = runCatching { fm.moveFocus(FocusDirection.Enter) }.getOrDefault(false) ||
                    runCatching { fm.moveFocus(FocusDirection.Next) }.getOrDefault(false)
                if (moved) return@LaunchedEffect
            }
            delay(16)
        }
    }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            CaptureDialogLocals(
                onView = { dialogView = it },
                onFocusManager = { dialogFocusManager = it },
            )
            confirmButton()
        },
        modifier = modifier
            .onPreviewKeyEvent { event ->
                val code = event.nativeKeyEvent.keyCode
                val down = event.type == KeyEventType.KeyDown
                when {
                    code == KeyEvent.KEYCODE_BUTTON_B || code == KeyEvent.KEYCODE_ESCAPE -> {
                        if (down) onDismissRequest()
                        true
                    }
                    code == KeyEvent.KEYCODE_BUTTON_A -> {
                        if (down) dialogView?.let { dispatchConfirmToView(it) }
                        true
                    }
                    else -> false
                }
            }
            .onKeyEvent { event ->
                if (event.isCtrlPressed) return@onKeyEvent false
                val code = event.nativeKeyEvent.keyCode
                val direction = GamepadKeyMap.directionFor(code)?.toFocusDirection()
                    ?: return@onKeyEvent false
                when (event.type) {
                    KeyEventType.KeyDown -> {
                        if (event.nativeKeyEvent.repeatCount == 0) {
                            repeater.press(direction, code)
                        }
                        true
                    }
                    KeyEventType.KeyUp -> {
                        repeater.release(code)
                        true
                    }
                    else -> false
                }
            },
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        properties = properties,
    )
}
