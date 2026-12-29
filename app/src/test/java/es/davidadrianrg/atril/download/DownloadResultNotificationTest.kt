package es.davidadrianrg.atril.download

import es.davidadrianrg.atril.core.i18n.I18n
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadResultNotificationTest {

    private fun inLocale(locale: Locale, block: () -> Unit) {
        val previous = I18n.locale
        try {
            I18n.locale = locale
            block()
        } finally {
            I18n.locale = previous
        }
    }

    @Test
    fun `success in Spanish shows completed title and rom name`() = inLocale(Locale("es")) {
        val notice = downloadResultNotice(success = true, romName = "Super Mario World", error = null)
        assertEquals("Descarga completada", notice.title)
        assertEquals("Super Mario World", notice.text)
    }

    @Test
    fun `success in English shows English title`() = inLocale(Locale.ENGLISH) {
        val notice = downloadResultNotice(success = true, romName = "Chrono Trigger", error = null)
        assertEquals("Download complete", notice.title)
        assertEquals("Chrono Trigger", notice.text)
    }

    @Test
    fun `failure with reason shows failed title and name plus reason`() = inLocale(Locale("es")) {
        val notice = downloadResultNotice(
            success = false,
            romName = "Metroid Prime",
            error = "Error de red",
        )
        assertEquals("Descarga fallida", notice.title)
        assertEquals("Metroid Prime · Error de red", notice.text)
    }

    @Test
    fun `failure without reason falls back to generic error text`() = inLocale(Locale("es")) {
        val notice = downloadResultNotice(success = false, romName = "Metroid Prime", error = null)
        assertEquals("Descarga fallida", notice.title)
        assertEquals("Metroid Prime · Error en la descarga", notice.text)
    }

    @Test
    fun `failure with blank reason falls back to generic error text in English`() = inLocale(Locale.ENGLISH) {
        val notice = downloadResultNotice(success = false, romName = "Metroid Prime", error = "   ")
        assertEquals("Download failed", notice.title)
        assertEquals("Metroid Prime · Download failed", notice.text)
    }
}
