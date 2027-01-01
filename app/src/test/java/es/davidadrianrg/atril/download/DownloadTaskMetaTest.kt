package es.davidadrianrg.atril.download

import androidx.work.Data
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DownloadTaskMetaTest {

    private fun data(romId: Int, name: String, slug: String, root: String? = null) =
        Data.Builder().apply {
            putInt(DownloadWorker.KEY_ROM_ID, romId)
            putString(DownloadWorker.KEY_ROM_NAME, name)
            putString(DownloadWorker.KEY_FILE_NAME, "$slug-$romId.bin")
            putString(DownloadWorker.KEY_PLATFORM_SLUG, slug)
            putString(DownloadWorker.KEY_ROMS_ROOT_PATH, root)
        }.build()

    @Test
    fun `enqueued work with empty progress and output resolves metadata from input`() {
        val meta = resolveTaskMeta(Data.EMPTY, Data.EMPTY, data(42, "A Title 1", "psx", "/storage/roms"))

        assertEquals(42, meta.romId)
        assertEquals("A Title 1", meta.romName)
        assertEquals("psx-42.bin", meta.fileName)
        assertEquals("psx", meta.platformSlug)
        assertEquals("/storage/roms", meta.romsRootPath)
    }

    @Test
    fun `progress data takes priority over output and input`() {
        val meta = resolveTaskMeta(
            data(7, "Progress", "snes", "/progress"),
            data(8, "Output", "gba", "/output"),
            data(9, "Input", "psx", "/input"),
        )

        assertEquals(7, meta.romId)
        assertEquals("Progress", meta.romName)
        assertEquals("snes-7.bin", meta.fileName)
        assertEquals("snes", meta.platformSlug)
        assertEquals("/progress", meta.romsRootPath)
    }

    @Test
    fun `output data fills in when progress is empty`() {
        val meta = resolveTaskMeta(Data.EMPTY, data(8, "Output", "gba"), data(9, "Input", "psx"))

        assertEquals(8, meta.romId)
        assertEquals("Output", meta.romName)
        assertEquals("gba", meta.platformSlug)
        assertNull(meta.romsRootPath)
    }

    @Test
    fun `all empty keeps legacy fallbacks`() {
        val meta = resolveTaskMeta(Data.EMPTY, Data.EMPTY, Data.EMPTY)

        assertEquals(-1, meta.romId)
        assertEquals("Unknown", meta.romName)
        assertEquals("", meta.fileName)
        assertEquals("", meta.platformSlug)
    }
}
