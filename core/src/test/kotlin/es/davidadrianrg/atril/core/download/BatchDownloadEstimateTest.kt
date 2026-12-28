package es.davidadrianrg.atril.core.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchDownloadEstimateTest {

    @Test
    fun `sums the sizes of several ROMs`() {
        val estimate = estimateBatchDownload(listOf(1_000L, 2_500L, 7_500L), freeBytes = 100_000L)

        assertEquals(3, estimate.count)
        assertEquals(11_000L, estimate.totalBytes)
    }

    @Test
    fun `fits when free space is at least the total size`() {
        val exact = estimateBatchDownload(listOf(500L, 500L), freeBytes = 1_000L)
        assertTrue(exact.fits == true)

        val plenty = estimateBatchDownload(listOf(500L, 500L), freeBytes = 10_000L)
        assertTrue(plenty.fits == true)
    }

    @Test
    fun `does not fit when free space is smaller than the total size`() {
        val estimate = estimateBatchDownload(listOf(4_000L, 3_000L), freeBytes = 6_999L)

        assertFalse(estimate.fits == true)
        assertEquals(false, estimate.fits)
    }

    @Test
    fun `unknown free space leaves fits as null`() {
        val estimate = estimateBatchDownload(listOf(1_024L, 2_048L), freeBytes = null)

        assertEquals(2, estimate.count)
        assertEquals(3_072L, estimate.totalBytes)
        assertNull(estimate.fits)
    }

    @Test
    fun `empty list has zero total and fits when free space is known`() {
        val known = estimateBatchDownload(emptyList(), freeBytes = 0L)
        assertEquals(0, known.count)
        assertEquals(0L, known.totalBytes)
        assertEquals(true, known.fits)

        val unknown = estimateBatchDownload(emptyList(), freeBytes = null)
        assertEquals(0, unknown.count)
        assertEquals(0L, unknown.totalBytes)
        assertNull(unknown.fits)
    }
}
