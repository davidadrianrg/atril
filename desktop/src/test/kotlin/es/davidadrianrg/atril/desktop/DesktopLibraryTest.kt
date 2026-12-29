package es.davidadrianrg.atril.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DesktopLibraryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun entry(id: Int, downloadedAt: Long = 0L) = DesktopLibrary.RomEntry(
        romId = id,
        name = "Game $id",
        fileName = "game$id.sfc",
        platformSlug = "snes",
        localPath = "/roms/game$id.sfc",
        downloadedAt = downloadedAt,
    )

    @Test
    fun `new rom persists added timestamp once and reloads it`() {
        val file = tmp.newFile("library.properties")
        val library = DesktopLibrary(file)
        library.upsertRom(entry(1, downloadedAt = 1_700_000_000_000L))

        val reloaded = DesktopLibrary(file)
        assertEquals(1_700_000_000_000L, reloaded.rom(1)?.downloadedAt)
    }

    @Test
    fun `updating a rom does not overwrite its added timestamp`() {
        val file = tmp.newFile("library.properties")
        val library = DesktopLibrary(file)
        library.upsertRom(entry(1, downloadedAt = 1_700_000_000_000L))

        library.upsertRom(
            library.rom(1)!!.copy(
                savesPathOverride = "/saves",
                excludedFromSync = true,
                downloadedAt = 1_800_000_000_000L,
            ),
        )

        val reloaded = DesktopLibrary(file)
        assertEquals(1_700_000_000_000L, reloaded.rom(1)?.downloadedAt)
        assertEquals("/saves", reloaded.rom(1)?.savesPathOverride)
        assertTrue(reloaded.rom(1)?.excludedFromSync == true)
    }

    @Test
    fun `legacy rom without added key reads as zero`() {
        val file = tmp.newFile("library.properties")
        file.writeText(
            """
            rom.7.name=Legacy
            rom.7.file=legacy.sfc
            rom.7.platform=snes
            """.trimIndent(),
        )

        assertEquals(0L, DesktopLibrary(file).rom(7)?.downloadedAt)
    }

    @Test
    fun `removeRom clears the added key too`() {
        val file = tmp.newFile("library.properties")
        val library = DesktopLibrary(file)
        library.upsertRom(entry(1, downloadedAt = 1_700_000_000_000L))
        library.removeRom(1)

        val reloaded = DesktopLibrary(file)
        assertEquals(null, reloaded.rom(1))
        assertTrue(!file.readText().contains("rom.1.added"))
    }
}
