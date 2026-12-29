package es.davidadrianrg.atril.desktop

import es.davidadrianrg.atril.core.download.estimateBatchDownload
import es.davidadrianrg.atril.core.remote.dto.RomDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopBatchEstimateTest {

    private fun rom(id: Int, size: Long) = RomDto(
        id = id,
        name = "Game $id",
        fileName = "game$id.zip",
        fileSizeBytes = size,
        platformId = 1,
    )

    private fun card(id: Int, vararg roms: RomDto) = GameCard(
        rep = roms.first(),
        discCount = roms.size,
        groupRoms = roms.toList(),
        downloaded = false,
    )

    @Test
    fun `several games collect the size of every rom`() {
        val cards = listOf(
            card(1, rom(10, 1_000L)),
            card(2, rom(20, 2_500L)),
            card(3, rom(30, 500L)),
        )

        val sizes = missingDownloadSizes(cards)

        assertEquals(listOf(1_000L, 2_500L, 500L), sizes)
        assertEquals(4_000L, estimateBatchDownload(sizes, 10_000L).totalBytes)
    }

    @Test
    fun `multi disc game includes all discs`() {
        val cards = listOf(
            card(1, rom(10, 700_000_000L), rom(11, 650_000_000L)),
            card(2, rom(20, 120_000_000L)),
        )

        val sizes = missingDownloadSizes(cards)

        assertEquals(listOf(700_000_000L, 650_000_000L, 120_000_000L), sizes)
        assertEquals(1_470_000_000L, estimateBatchDownload(sizes, 2_000_000_000L).totalBytes)
    }

    @Test
    fun `empty list yields no sizes and unknown fits`() {
        val sizes = missingDownloadSizes(emptyList())

        assertTrue(sizes.isEmpty())
        val estimate = estimateBatchDownload(sizes, null)
        assertEquals(0, estimate.count)
        assertEquals(0L, estimate.totalBytes)
        assertNull(estimate.fits)
    }

    @Test
    fun `estimate blocks confirmation when sizes exceed free space`() {
        val cards = listOf(
            card(1, rom(10, 600_000_000L)),
            card(2, rom(20, 600_000_000L)),
        )

        val estimate = estimateBatchDownload(missingDownloadSizes(cards), 1_000_000_000L)

        assertEquals(2, estimate.count)
        assertEquals(1_200_000_000L, estimate.totalBytes)
        assertFalse(estimate.fits!!)
    }
}
