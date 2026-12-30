package es.davidadrianrg.atril.core.download

import es.davidadrianrg.atril.core.i18n.I18n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class DownloadEtaTest {

    private fun inLocale(locale: Locale, block: () -> Unit) {
        val previous = I18n.locale
        try {
            I18n.locale = locale
            block()
        } finally {
            I18n.locale = previous
        }
    }

    private fun english(block: () -> Unit) = inLocale(Locale.ENGLISH, block)

    @Test
    fun `zero or negative speed yields null`() = english {
        assertNull(formatEta(remainingBytes = 10_000L, speedBps = 0L))
        assertNull(formatEta(remainingBytes = 10_000L, speedBps = -5L))
    }

    @Test
    fun `zero or negative remaining bytes yields null`() = english {
        assertNull(formatEta(remainingBytes = 0L, speedBps = 100L))
        assertNull(formatEta(remainingBytes = -1_000L, speedBps = 100L))
    }

    @Test
    fun `under a minute shows seconds`() = english {
        assertEquals("~30 s left", formatEta(remainingBytes = 3_000L, speedBps = 100L))
    }

    @Test
    fun `fifty nine seconds stays in seconds`() = english {
        assertEquals("~59 s left", formatEta(remainingBytes = 5_900L, speedBps = 100L))
    }

    @Test
    fun `fractional seconds round up`() = english {
        // 1 s exacta con resto: 1 byte a 1 B/s no debe aparecer como «0 s».
        assertEquals("~1 s left", formatEta(remainingBytes = 1L, speedBps = 1L))
    }

    @Test
    fun `sixty seconds is one minute`() = english {
        assertEquals("~1 min left", formatEta(remainingBytes = 6_000L, speedBps = 100L))
    }

    @Test
    fun `ninety seconds rounds minutes up`() = english {
        assertEquals("~2 min left", formatEta(remainingBytes = 9_000L, speedBps = 100L))
    }

    @Test
    fun `exact hours use the short form`() = english {
        assertEquals("~1 h left", formatEta(remainingBytes = 360_000L, speedBps = 100L))
    }

    @Test
    fun `hours and minutes keep both parts`() = english {
        assertEquals("~1 h 5 min left", formatEta(remainingBytes = 390_000L, speedBps = 100L))
    }

    @Test
    fun `spanish texts are used in spanish locale`() = inLocale(Locale.forLanguageTag("es")) {
        assertEquals("~30 s restantes", formatEta(remainingBytes = 3_000L, speedBps = 100L))
        assertEquals("~2 min restantes", formatEta(remainingBytes = 9_000L, speedBps = 100L))
        assertEquals("~1 h 5 min restantes", formatEta(remainingBytes = 390_000L, speedBps = 100L))
    }

    @Test
    fun `wrapper computes from downloaded and total bytes`() = english {
        assertEquals("~1 min left", formatEtaFor(downloadedBytes = 4_000L, totalBytes = 10_000L, speedBps = 100L))
    }

    @Test
    fun `wrapper yields null without known total`() = english {
        assertNull(formatEtaFor(downloadedBytes = 4_000L, totalBytes = 0L, speedBps = 100L))
        assertNull(formatEtaFor(downloadedBytes = 4_000L, totalBytes = -1L, speedBps = 100L))
    }
}
