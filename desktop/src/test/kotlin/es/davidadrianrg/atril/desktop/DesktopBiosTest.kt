package es.davidadrianrg.atril.desktop

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DesktopBiosTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun `file sink creates nested bios folders and writes content`() = runBlocking<Unit> {
        val sink = FileBiosSink(tmp.root)
        sink.open("bios/psx/scph5501.bin").use { it.write(byteArrayOf(1, 2, 3, 4)) }

        val target = File(tmp.root, "bios/psx/scph5501.bin")
        assertTrue(target.exists())
        assertEquals(4L, target.length())
        assertEquals(listOf<Byte>(1, 2, 3, 4), target.readBytes().toList())
    }

    @Test
    fun `file sink overwrites an existing file`() = runBlocking<Unit> {
        val sink = FileBiosSink(tmp.root)
        sink.open("scph5501.bin").use { it.write("old".toByteArray()) }
        sink.open("scph5501.bin").use { it.write("new".toByteArray()) }

        assertEquals("new", File(tmp.root, "scph5501.bin").readText())
    }
}
