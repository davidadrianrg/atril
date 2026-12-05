package com.davidadrianrg.atril.core.sync

import com.davidadrianrg.atril.core.remote.NetworkModule
import com.davidadrianrg.atril.core.sync.platform.LocalSave
import com.davidadrianrg.atril.core.sync.platform.RetroArchSaveHandler
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * Los save states van por `/api/states`, no por `/api/saves`: con el endpoint
 * de saves el upload fallaba y el state no llegaba nunca al servidor.
 */
class StateSyncTest {

    private lateinit var server: MockWebServer
    private lateinit var baseDir: File

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        baseDir = Files.createTempDirectory("statesync").toFile()
    }

    @After
    fun tearDown() {
        server.shutdown()
        baseDir.deleteRecursively()
    }

    private fun api() = NetworkModule.createApiService(server.url("/").toString(), "test-key")

    private fun localState(name: String, content: String, mtime: Long = 1_000L): LocalSave {
        val f = File(baseDir, name).apply {
            writeText(content)
            setLastModified(mtime)
        }
        return LocalSave(romId = 1, fileName = name, file = f, lastModified = mtime, sha1 = "")
    }

    private fun info() = StateSync.RomInfo(
        romId = 1,
        romName = "Game",
        romFileName = "Game.gba",
        platformSlug = "gba",
        savesBasePath = baseDir.absolutePath,
    )

    private fun serverEmptyList() = MockResponse().setBody("[]").setHeader("Content-Type", "application/json")

    @Test
    fun `local states missing on the server upload to api states`() = runTest {
        server.enqueue(serverEmptyList())
        server.enqueue(MockResponse().setBody("""{"id":10}""").setHeader("Content-Type", "application/json"))
        server.enqueue(MockResponse().setBody("""{"id":11}""").setHeader("Content-Type", "application/json"))

        val states = listOf(
            localState("Game.state", "aa"),
            localState("Game.state1", "bb"),
        )
        val outcome = StateSync.syncRom(api(), info(), states, RetroArchSaveHandler(), baseDir)

        assertEquals(2, outcome.uploaded)
        assertTrue(outcome.failures.isEmpty())
        assertEquals(listOf("Game.state", "Game.state1"), outcome.uploadedFiles.sorted())

        // Primera petición: el listado (GET /api/states?rom_id=); después, las subidas.
        val list = server.takeRequest()
        assertEquals("GET", list.method)
        assertEquals("/api/states", list.path!!.substringBefore('?'))
        repeat(2) {
            val req = server.takeRequest()
            assertEquals("POST", req.method)
            assertEquals("/api/states", req.path!!.substringBefore('?'))
            val query = req.requestUrl!!
            assertEquals("1", query.queryParameter("rom_id"))
            assertEquals("retroarch", query.queryParameter("emulator"))
            val body = req.body.readUtf8()
            assertTrue("part name stateFile", body.contains("name=\"stateFile\""))
            assertTrue("file name in part", body.contains("filename=\"Game.state"))
        }
    }

    @Test
    fun `server-only state downloads through the handler`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """[{"id":5,"rom_id":1,"file_name":"Game.state","file_size_bytes":4,
                    "updated_at":"2026-01-01T10:00:00"}]"""
            ).setHeader("Content-Type", "application/json"),
        )
        server.enqueue(MockResponse().setBody("abcd").setHeader("Content-Type", "application/octet-stream"))

        val outcome = StateSync.syncRom(api(), info(), kotlin.collections.emptyList(), RetroArchSaveHandler(), baseDir)

        assertEquals(1, outcome.downloaded)
        assertTrue(outcome.failures.isEmpty())
        val state = File(baseDir, "states/gba/Game.state")
        assertTrue("state escrito en states/<slug>/", state.isFile)
        assertEquals("abcd", state.readText())
        val list = server.takeRequest()
        assertEquals("GET", list.method)
        assertEquals("/api/states", list.path!!.substringBefore('?'))
        val content = server.takeRequest()
        assertEquals("/api/states/5/content", content.path)
    }

    @Test
    fun `equal size states are left alone`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """[{"id":5,"rom_id":1,"file_name":"Game.state","file_size_bytes":2,
                    "updated_at":"2026-01-01T10:00:00"}]"""
            ).setHeader("Content-Type", "application/json"),
        )

        val outcome = StateSync.syncRom(
            api(), info(), listOf(localState("Game.state", "aa")), RetroArchSaveHandler(), baseDir,
        )

        assertEquals(0, outcome.uploaded)
        assertEquals(0, outcome.downloaded)
        assertEquals(1, outcome.skipped)
        assertEquals(1, server.requestCount)
    }
}
