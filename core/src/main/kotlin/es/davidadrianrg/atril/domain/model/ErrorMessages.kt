package es.davidadrianrg.atril.domain.model

import es.davidadrianrg.atril.core.i18n.tr
import java.io.IOException

/**
 * Mensaje de usuario para cada tipo de error de la API, compartido entre
 * Android y escritorio.
 */
fun ErrorKind.userMessage(): String = when (this) {
    ErrorKind.NETWORK -> tr("android.library.error_network")
    ErrorKind.AUTH -> tr("android.library.error_auth")
    ErrorKind.NOT_FOUND -> tr("android.library.error_not_found")
    ErrorKind.SERVER -> tr("android.library.error_server")
    ErrorKind.UNKNOWN -> tr("android.library.error_unknown")
}

/**
 * Mensaje de usuario para una excepción de red/IO: los fallos de conexión
 * (`ConnectException`, `UnknownHostException`, `SocketTimeoutException`,
 * `IOException`…) se traducen al mensaje de red; el resto conserva su
 * mensaje o cae al error desconocido.
 */
fun Throwable.toUserMessage(): String = when (this) {
    is IOException -> ErrorKind.NETWORK.userMessage()
    else -> message?.takeIf { it.isNotBlank() } ?: ErrorKind.UNKNOWN.userMessage()
}
