package es.davidadrianrg.atril.core.bios

import es.davidadrianrg.atril.core.remote.dto.FirmwareDto
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.OutputStream

class BiosTest {

    private fun file(id: Int, platformId: Int, name: String, size: Long = 4) =
        BiosFile(id = id, platformId = platformId, fileName = name, sizeBytes = size)

    private fun dto(
        id: Int,
        platformId: Int,
        name: String,
        size: Long = 64,
        missing: Boolean = false,
    ) = FirmwareDto(
        id = id,
        platformId = platformId,
        fileName = name,
        fileSizeBytes = size,
        isVerified = true,
        missingFromFs = missing,
    )

    private fun collectingSink(written: MutableMap<String, ByteArray>): BiosSink = object : BiosSink {
        override suspend fun open(relativePath: String): OutputStream =
            object : ByteArrayOutputStream() {
                override fun close() {
                    written[relativePath] = toByteArray()
                }
            }
    }

    @Test
    fun `romm layout keeps bios platform folders`() {
        val item = BiosPlanner.targetPath(BiosLayout.ROMM, "psx", file(1, 10, "scph5501.bin"))
        assertEquals("bios/psx/scph5501.bin", item)
    }

    @Test
    fun `folder slug is sanitized`() {
        assertEquals("sega-cd", BiosPlanner.folderSlug("Sega CD"))
        assertEquals("psx", BiosPlanner.folderSlug(" PSX "))
        assertEquals("nintendo-3ds", BiosPlanner.folderSlug("Nintendo 3DS"))
    }

    @Test
    fun `retroarch layout is flat and dedupes names`() {
        val files = listOf(
            file(1, 10, "scph5501.bin"),
            file(2, 11, "SCPH5501.BIN"),
            file(3, 10, "scph5502.bin"),
        )
        val slugs = mapOf(10 to "psx", 11 to "psx-alt")
        val (items, skipped) = BiosPlanner.buildItems(files, slugs, BiosLayout.RETROARCH)
        assertEquals(listOf("scph5501.bin", "scph5502.bin"), items.map { it.targetPath })
        assertEquals(listOf("SCPH5501.BIN"), skipped)
    }

    @Test
    fun `romm layout keeps duplicates under their platform folder`() {
        val files = listOf(file(1, 10, "bios.bin"), file(2, 11, "bios.bin"))
        val slugs = mapOf(10 to "a", 11 to "b")
        val (items, skipped) = BiosPlanner.buildItems(files, slugs, BiosLayout.ROMM)
        assertEquals(listOf("bios/a/bios.bin", "bios/b/bios.bin"), items.map { it.targetPath })
        assertTrue(skipped.isEmpty())
    }

    @Test
    fun `firmware dtos are mapped and missing_from_fs is filtered out`() {
        val files = firmwareToBiosFiles(
            listOf(
                dto(1, 10, "scph5501.bin", size = 512),
                dto(2, 10, "gone.bin", missing = true),
                dto(3, 20, "gba_bios.bin", size = 16),
            ),
        )
        assertEquals(listOf("scph5501.bin", "gba_bios.bin"), files.map { it.fileName })
        assertEquals(listOf(1, 3), files.map { it.id })
        assertEquals(512L, files.first().sizeBytes)
        assertTrue(files.first().verified)
    }

    @Test
    fun `missing firmware maps to null`() {
        assertNull(dto(1, 10, "gone.bin", missing = true).toBiosFileOrNull())
    }

    @Test
    fun `bios availability is grouped per platform`() {
        val files = firmwareToBiosFiles(
            listOf(
                dto(1, 10, "a.bin"),
                dto(2, 10, "b.bin"),
                dto(3, 20, "c.bin"),
            ),
        )
        val byPlatform = groupBiosByPlatform(files)
        assertTrue(hasBiosForPlatform(byPlatform, 10))
        assertTrue(hasBiosForPlatform(byPlatform, 20))
        assertFalse(hasBiosForPlatform(byPlatform, 30))
        assertTrue(hasAnyBios(byPlatform))
        assertFalse(hasAnyBios(emptyMap()))
        assertEquals(2, byPlatform[10]?.size)
    }

    @Test
    fun `download writes every file and reports progress`() = runTest {
        val written = linkedMapOf<String, ByteArray>()
        val items = listOf(
            BiosItem(file(1, 10, "a.bin"), "bios/psx/a.bin"),
            BiosItem(file(2, 10, "b.bin"), "bios/psx/b.bin"),
        )
        val progress = mutableListOf<BiosProgress>()

        val result = downloadBios(items, collectingSink(written), onProgress = { progress += it }) {
            FetchedBios("abcd".toResponseBody("application/octet-stream".toMediaType()))
        }

        assertEquals(2, result.downloaded)
        assertTrue(result.failed.isEmpty())
        assertEquals(setOf("bios/psx/a.bin", "bios/psx/b.bin"), written.keys)
        assertEquals(2, progress.last().done)
        assertEquals(2, progress.first().total)
        assertEquals(8L, progress.last().bytesDone)
        assertEquals(8L, progress.last().totalBytes)
    }

    @Test
    fun `failed file does not abort the rest`() = runTest {
        val written = linkedMapOf<String, ByteArray>()
        val items = listOf(
            BiosItem(file(1, 10, "bad.bin"), "bad.bin"),
            BiosItem(file(2, 10, "good.bin"), "good.bin"),
        )

        val result = downloadBios(items, collectingSink(written)) { f ->
            if (f.fileName == "bad.bin") null
            else FetchedBios("ok".toResponseBody("application/octet-stream".toMediaType()))
        }

        assertEquals(1, result.downloaded)
        assertEquals(1, result.failed.size)
        assertEquals("bad.bin", result.failed.first().fileName)
        assertEquals(listOf("good.bin"), written.keys.toList())
    }

    @Test
    fun `exception on one file is recorded and later files still download`() = runTest {
        val written = linkedMapOf<String, ByteArray>()
        val items = listOf(
            BiosItem(file(1, 10, "boom.bin"), "boom.bin"),
            BiosItem(file(2, 10, "ok.bin"), "ok.bin"),
        )

        val result = downloadBios(items, collectingSink(written)) { f ->
            if (f.fileName == "boom.bin") error("disk full")
            FetchedBios("ok".toResponseBody("application/octet-stream".toMediaType()))
        }

        assertEquals(1, result.downloaded)
        assertEquals("disk full", result.failed.single().reason)
        assertEquals(listOf("ok.bin"), written.keys.toList())
    }

    @Test
    fun `plan and download reports duplicates skipped in retroarch layout`() = runTest {
        val written = linkedMapOf<String, ByteArray>()
        val files = listOf(
            file(1, 10, "scph5501.bin"),
            file(2, 11, "SCPH5501.BIN"),
            file(3, 11, "scph5502.bin"),
        )
        val slugs = mapOf(10 to "psx", 11 to "psx-alt")

        val result = planAndDownloadBios(
            files = files,
            platformSlugs = slugs,
            layout = BiosLayout.RETROARCH,
            sink = collectingSink(written),
        ) { f -> FetchedBios(f.fileName.toResponseBody("application/octet-stream".toMediaType())) }

        assertEquals(2, result.downloaded)
        assertTrue(result.failed.isEmpty())
        assertEquals(listOf("SCPH5501.BIN"), result.skipped)
        assertEquals(setOf("scph5501.bin", "scph5502.bin"), written.keys)
    }
}
