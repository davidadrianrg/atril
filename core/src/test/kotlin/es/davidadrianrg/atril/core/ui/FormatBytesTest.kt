package es.davidadrianrg.atril.core.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class FormatBytesTest {

    @Test
    fun `formats bytes in binary units with KB without decimals and MB-GB with one decimal`() {
        assertEquals("0 B", Format.formatBytes(0))
        assertEquals("999 B", Format.formatBytes(999))
        assertEquals("1 KB", Format.formatBytes(1024))
        assertEquals("2.0 MB", Format.formatBytes(2L * 1024 * 1024))
        assertEquals("1.5 GB", Format.formatBytes((1.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun `decimal separator stays a dot even under spanish locale`() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("es-ES"))
            assertEquals("1.5 GB", Format.formatBytes((1.5 * 1024 * 1024 * 1024).toLong()))
            assertEquals("2.0 MB", Format.formatBytes(2L * 1024 * 1024))
        } finally {
            Locale.setDefault(previous)
        }
    }
}
