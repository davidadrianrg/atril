package es.davidadrianrg.atril.ui.navigation

import es.davidadrianrg.atril.core.i18n.I18n
import es.davidadrianrg.atril.core.i18n.tr
import es.davidadrianrg.atril.domain.model.DownloadTask
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DownloadTabBadgeTest {

    private fun task(
        romId: Int = 1,
        isRunning: Boolean = false,
        isCompleted: Boolean = false,
        isFailed: Boolean = false,
    ) = DownloadTask(
        romId = romId,
        romName = "ROM $romId",
        fileName = "rom$romId.zip",
        platformSlug = "gba",
        workId = "work-$romId",
        isRunning = isRunning,
        isCompleted = isCompleted,
        isFailed = isFailed,
    )

    @Test
    fun `no active downloads means no badge and plain description`() {
        assertNull(downloadBadgeText(0))
        assertNull(downloadBadgeText(-3))
        assertEquals(0, activeDownloadCount(emptyList()))
        assertEquals(tr("nav.downloads"), downloadsTabDescription(0))
    }

    @Test
    fun `one active download shows 1`() {
        assertEquals("1", downloadBadgeText(1))
    }

    @Test
    fun `forty two active downloads show 42`() {
        assertEquals("42", downloadBadgeText(42))
    }

    @Test
    fun `ninety nine active downloads show 99`() {
        assertEquals("99", downloadBadgeText(99))
    }

    @Test
    fun `more than ninety nine active downloads cap at 99+`() {
        assertEquals("99+", downloadBadgeText(100))
        assertEquals("99+", downloadBadgeText(250))
    }

    @Test
    fun `active count includes running and queued but excludes completed and failed`() {
        val tasks = listOf(
            task(1, isRunning = true),
            task(2), // en cola: ni running, ni completed, ni failed
            task(3, isCompleted = true),
            task(4, isFailed = true),
        )
        assertEquals(2, activeDownloadCount(tasks))
        assertEquals(0, activeDownloadCount(listOf(task(5, isCompleted = true), task(6, isFailed = true))))
    }

    @Test
    fun `description appends in progress count only when there are active downloads`() {
        val previous = I18n.locale
        try {
            I18n.locale = Locale("es")
            assertEquals("Descargas", downloadsTabDescription(0))
            assertEquals("Descargas · 3 en progreso", downloadsTabDescription(3))
        } finally {
            I18n.locale = previous
        }
    }
}
