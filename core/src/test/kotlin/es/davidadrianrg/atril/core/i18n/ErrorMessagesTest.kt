package es.davidadrianrg.atril.core.i18n

import es.davidadrianrg.atril.domain.model.ErrorKind
import es.davidadrianrg.atril.domain.model.toUserMessage
import es.davidadrianrg.atril.domain.model.userMessage
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ErrorMessagesTest {

    private fun withLocale(locale: Locale, block: () -> Unit) {
        val previous = I18n.locale
        try {
            I18n.locale = locale
            block()
        } finally {
            I18n.locale = previous
        }
    }

    private val spanish = Locale.forLanguageTag("es")

    private val expectedSpanish = mapOf(
        ErrorKind.NETWORK to "Sin conexión al servidor",
        ErrorKind.AUTH to "API Key inválida o sin permisos",
        ErrorKind.NOT_FOUND to "No encontrado",
        ErrorKind.SERVER to "Error del servidor (500)",
        ErrorKind.UNKNOWN to "Error desconocido",
    )

    private val expectedEnglish = mapOf(
        ErrorKind.NETWORK to "No connection to the server",
        ErrorKind.AUTH to "Invalid API key or insufficient permissions",
        ErrorKind.NOT_FOUND to "Not found",
        ErrorKind.SERVER to "Server error (500)",
        ErrorKind.UNKNOWN to "Unknown error",
    )

    @Test
    fun `every error kind maps to its Spanish user message`() {
        withLocale(spanish) {
            for (kind in ErrorKind.entries) {
                assertEquals(kind.name, expectedSpanish.getValue(kind), kind.userMessage())
            }
        }
    }

    @Test
    fun `every error kind maps to its English user message`() {
        withLocale(Locale.ENGLISH) {
            for (kind in ErrorKind.entries) {
                assertEquals(kind.name, expectedEnglish.getValue(kind), kind.userMessage())
            }
        }
    }

    @Test
    fun `network exceptions map to the network message in Spanish and English`() {
        val failures = listOf(
            ConnectException("Failed to connect to /10.0.2.2:8099"),
            UnknownHostException("romm.local"),
            SocketTimeoutException("timeout"),
            IOException("Failed to connect to /10.0.2.2:8099"),
        )
        withLocale(spanish) {
            for (failure in failures) {
                val message = failure.toUserMessage()
                assertEquals("Sin conexión al servidor", message)
                assertFalse(message.contains("Failed to connect"))
                assertFalse(message.contains("10.0.2.2"))
            }
        }
        withLocale(Locale.ENGLISH) {
            for (failure in failures) {
                assertEquals("No connection to the server", failure.toUserMessage())
            }
        }
    }

    @Test
    fun `non network errors keep their message or fall back to unknown`() {
        withLocale(spanish) {
            assertEquals("Fallo al escribir", IllegalStateException("Fallo al escribir").toUserMessage())
            assertEquals("Error desconocido", IllegalStateException().toUserMessage())
        }
    }
}
