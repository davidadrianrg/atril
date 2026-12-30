package es.davidadrianrg.atril.core.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class PathMapperTest {

    private fun tempRoot(): File = Files.createTempDirectory("atril-pathmapper").toFile()

    private fun File.touch(relative: String): File =
        File(this, relative).apply { parentFile?.mkdirs(); writeText("rom") }

    @Test
    fun `default folder uses ES-DE name instead of raw RomM slug`() {
        val root = tempRoot()
        assertEquals(File(root, "megadrive"), PathMapper.getPlatformDir(root.path, "genesis-slash-megadrive"))
        assertEquals(File(root, "n3ds"), PathMapper.getPlatformDir(root.path, "3ds"))
        assertEquals(File(root, "snes"), PathMapper.getPlatformDir(root.path, "snes"))
    }

    @Test
    fun `getRomFile and ensurePlatformDir honour the ES-DE folder`() {
        val root = tempRoot()
        assertTrue(PathMapper.ensurePlatformDir(root.path, "3ds"))
        assertTrue(File(root, "n3ds").isDirectory)
        val rom = PathMapper.getRomFile(root.path, "3ds", "game.3ds")
        assertEquals(File(root, "n3ds/game.3ds"), rom)
    }

    @Test
    fun `folder override is used and sanitized`() {
        val root = tempRoot()
        assertEquals(File(root, "mi-megadrive"), PathMapper.getPlatformDir(root.path, "3ds", "  Mi-Megadrive "))
        assertEquals(File(root, "n3ds"), PathMapper.getPlatformDir(root.path, "3ds", "../evil"))
        assertEquals(File(root, "n3ds"), PathMapper.getPlatformDir(root.path, "3ds", "a/b"))
        assertEquals(File(root, "n3ds"), PathMapper.getPlatformDir(root.path, "3ds", "   "))
    }

    @Test
    fun `override applies to getRomFile and ensurePlatformDir`() {
        val root = tempRoot()
        assertTrue(PathMapper.ensurePlatformDir(root.path, "genesis-slash-megadrive", "juegos-megadrive"))
        assertTrue(File(root, "juegos-megadrive").isDirectory)
        assertEquals(
            File(root, "juegos-megadrive/sonic.bin"),
            PathMapper.getRomFile(root.path, "genesis-slash-megadrive", "sonic.bin", "juegos-megadrive"),
        )
    }

    @Test
    fun `legacy RomM slug folder is used when ES-DE folder does not exist yet`() {
        val root = tempRoot()
        root.touch("genesis-slash-megadrive/sonic.bin")
        val dir = PathMapper.getPlatformDir(root.path, "genesis-slash-megadrive")
        assertEquals(File(root, "genesis-slash-megadrive"), dir)
        assertTrue(File(dir, "sonic.bin").isFile)
    }

    @Test
    fun `ES-DE folder wins once it exists even if legacy folder is still there`() {
        val root = tempRoot()
        root.touch("3ds/game-old.3ds")
        root.touch("n3ds/game-new.3ds")
        assertEquals(File(root, "n3ds"), PathMapper.getPlatformDir(root.path, "3ds"))
    }

    @Test
    fun `explicit override ignores legacy folder`() {
        val root = tempRoot()
        root.touch("3ds/game-old.3ds")
        assertEquals(File(root, "custom"), PathMapper.getPlatformDir(root.path, "3ds", "custom"))
    }

    @Test
    fun `no legacy fallback when slug equals ES-DE folder`() {
        val root = tempRoot()
        root.touch("snes/mario.sfc")
        assertEquals(File(root, "snes"), PathMapper.getPlatformDir(root.path, "snes"))
    }

    @Test
    fun `movePlatformFolder renames legacy folder to ES-DE folder`() {
        val root = tempRoot()
        root.touch("genesis-slash-megadrive/sonic.bin")
        val result = PathMapper.movePlatformFolder(
            root.path,
            "genesis-slash-megadrive",
            oldOverride = null,
            newOverride = null,
        )
        assertEquals(PathMapper.FolderMoveResult.Moved, result)
        assertFalse(File(root, "genesis-slash-megadrive").exists())
        assertTrue(File(root, "megadrive/sonic.bin").isFile)
    }

    @Test
    fun `movePlatformFolder renames explicit override folder to new override`() {
        val root = tempRoot()
        root.touch("old-folder/rom.bin")
        val result = PathMapper.movePlatformFolder(root.path, "3ds", oldOverride = "old-folder", newOverride = "New-Folder")
        assertEquals(PathMapper.FolderMoveResult.Moved, result)
        assertFalse(File(root, "old-folder").exists())
        assertTrue(File(root, "new-folder/rom.bin").isFile)
    }

    @Test
    fun `movePlatformFolder refuses to overwrite a non-empty target`() {
        val root = tempRoot()
        root.touch("old/rom.bin")
        root.touch("new/keep.bin")
        val result = PathMapper.movePlatformFolder(root.path, "3ds", oldOverride = "old", newOverride = "new")
        assertEquals(PathMapper.FolderMoveResult.TargetNotEmpty, result)
        assertTrue(File(root, "old/rom.bin").isFile)
        assertTrue(File(root, "new/keep.bin").isFile)
        assertFalse(File(root, "new/rom.bin").exists())
    }

    @Test
    fun `movePlatformFolder replaces an empty target folder`() {
        val root = tempRoot()
        root.touch("old/rom.bin")
        File(root, "new").mkdirs()
        val result = PathMapper.movePlatformFolder(root.path, "3ds", oldOverride = "old", newOverride = "new")
        assertEquals(PathMapper.FolderMoveResult.Moved, result)
        assertTrue(File(root, "new/rom.bin").isFile)
    }

    @Test
    fun `movePlatformFolder is a no-op when old folder does not exist or paths match`() {
        val root = tempRoot()
        assertEquals(
            PathMapper.FolderMoveResult.AlreadyInPlace,
            PathMapper.movePlatformFolder(root.path, "3ds", oldOverride = null, newOverride = "n3ds"),
        )
        root.touch("custom/rom.bin")
        assertEquals(
            PathMapper.FolderMoveResult.AlreadyInPlace,
            PathMapper.movePlatformFolder(root.path, "3ds", oldOverride = "custom", newOverride = "Custom"),
        )
    }

    @Test
    fun `movePlatformFolderInRoots checks conflicts across every root before moving`() {
        val rootA = tempRoot()
        val rootB = tempRoot()
        rootA.touch("old/rom.bin")
        rootB.touch("new/keep.bin")
        val result = PathMapper.movePlatformFolderInRoots(
            listOf(rootA.path, rootB.path),
            "3ds",
            oldOverride = "old",
            newOverride = "new",
        )
        assertEquals(PathMapper.FolderMoveResult.TargetNotEmpty, result)
        assertTrue(File(rootA, "old/rom.bin").isFile)
        assertTrue(File(rootB, "new/keep.bin").isFile)
    }
}
