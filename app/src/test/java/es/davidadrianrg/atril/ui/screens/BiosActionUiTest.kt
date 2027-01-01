package es.davidadrianrg.atril.ui.screens

import es.davidadrianrg.atril.core.bios.BiosFile
import es.davidadrianrg.atril.core.bios.hasAnyBios
import es.davidadrianrg.atril.core.bios.hasBiosForPlatform
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BiosActionUiTest {

    private val psxFirmware = BiosFile(id = 1, platformId = 1, fileName = "scph5501.bin", sizeBytes = 64)

    @Test
    fun `platform BIOS action is visible only when that platform has firmware`() {
        val byPlatform = mapOf(1 to listOf(psxFirmware))

        assertTrue(hasBiosForPlatform(byPlatform, platformId = 1))
        assertFalse(hasBiosForPlatform(byPlatform, platformId = 2))
        assertFalse(hasBiosForPlatform(emptyMap(), platformId = 1))
    }

    @Test
    fun `header BIOS action is visible only when any platform has firmware`() {
        assertTrue(hasAnyBios(mapOf(1 to listOf(psxFirmware))))
        assertFalse(hasAnyBios(mapOf(2 to emptyList())))
        assertFalse(hasAnyBios(emptyMap()))
    }
}
