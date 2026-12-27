package es.davidadrianrg.atril.ui.screens

import es.davidadrianrg.atril.ui.viewmodel.LibraryStats
import es.davidadrianrg.atril.ui.viewmodel.PlatformStat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlatformsStatsUiTest {

    private val snes = PlatformStat("snes", romCount = 3, totalBytes = 1_500_000_000L)
    private val gba = PlatformStat("gba", romCount = 1, totalBytes = 16_000_000L)
    private val stats = LibraryStats(
        totalRoms = 4,
        totalBytes = 1_516_000_000L,
        byPlatform = listOf(snes, gba),
    )

    @Test
    fun `null stats returns null`() {
        assertNull(localStatFor(null, "snes"))
    }

    @Test
    fun `present slug returns its stat with romCount and totalBytes`() {
        val stat = localStatFor(stats, "snes")
        assertEquals(snes, stat)
        assertEquals(3, stat?.romCount)
        assertEquals(1_500_000_000L, stat?.totalBytes)
    }

    @Test
    fun `picks the matching platform among several`() {
        val stat = localStatFor(stats, "gba")
        assertEquals(gba, stat)
        assertEquals(1, stat?.romCount)
        assertEquals(16_000_000L, stat?.totalBytes)
    }

    @Test
    fun `missing slug returns null`() {
        assertNull(localStatFor(stats, "psx"))
    }

    @Test
    fun `empty byPlatform returns null`() {
        val empty = LibraryStats(totalRoms = 0, totalBytes = 0L, byPlatform = emptyList())
        assertNull(localStatFor(empty, "snes"))
    }
}
