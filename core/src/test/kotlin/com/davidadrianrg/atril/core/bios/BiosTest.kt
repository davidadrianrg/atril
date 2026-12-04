package com.davidadrianrg.atril.core.bios

import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.OutputStream

class BiosTest {

    private fun file(id: Int, platformId: Int, name: String, size: Long = 4) =
        BiosFile(id = id, platformId = platformId, fileName = name, sizeBytes = size)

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
    fun `download writes every file and reports progress`() = runTest {
        val written = linkedMapOf<String, ByteArray>()
        val sink = object : BiosSink {
            override suspend fun open(relativePath: String): OutputStream =
                object : ByteArrayOutputStream() {
                    override fun close() {
                        written[relativePath] = toByteArray()
                    }
                }
        }
        val items = listOf(
            BiosItem(file(1, 10, "a.bin"), "bios/psx/a.bin"),
            BiosItem(file(2, 10, "b.bin"), "bios/psx/b.bin"),
        )
        val progress = mutableListOf<BiosProgress>()

        val result = downloadBios(items, sink, onProgress = { progress += it }) { f ->
            FetchedBios("""{"$f"}""".toResponseBody("application/octet-stream".toMediaType()))
        }

        assertEquals(2, result.downloaded)
        assertTrue(result.failed.isEmpty())
        assertEquals(setOf("bios/psx/a.bin", "bios/psx/b.bin"), written.keys)
        assertEquals(2, progress.last().done)
        assertEquals(2, progress.first().total)
    }

    @Test
    fun `failed file does not abort the rest`() = runTest {
        val written = mutableListOf<String>()
        val sink = object : BiosSink {
            override suspend fun open(relativePath: String): OutputStream {
                written += relativePath
                return ByteArrayOutputStream()
            }
        }
        val items = listOf(
            BiosItem(file(1, 10, "bad.bin"), "bad.bin"),
            BiosItem(file(2, 10, "good.bin"), "good.bin"),
        )

        val result = downloadBios(items, sink) { f ->
            if (f.fileName == "bad.bin") null
            else FetchedBios("ok".toResponseBody("application/octet-stream".toMediaType()))
        }

        assertEquals(1, result.downloaded)
        assertEquals(1, result.failed.size)
        assertEquals("bad.bin", result.failed.first().fileName)
        assertEquals(listOf("good.bin"), written)
    }
}
