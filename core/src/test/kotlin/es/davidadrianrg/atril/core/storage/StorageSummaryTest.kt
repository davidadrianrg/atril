package es.davidadrianrg.atril.core.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StorageSummaryTest {

    private val gib = 1024L * 1024 * 1024

    @Test
    fun `from counts and sums the downloaded sizes`() {
        val summary = StorageSummary.from(listOf(100L, 250L, 50L), freeBytes = 10L * gib)

        assertEquals(3, summary.downloadedCount)
        assertEquals(400L, summary.downloadedBytes)
        assertEquals(10L * gib, summary.freeBytes)
    }

    @Test
    fun `from an empty list is zero downloaded`() {
        val summary = StorageSummary.from(emptyList(), freeBytes = 5L * gib)

        assertEquals(0, summary.downloadedCount)
        assertEquals(0L, summary.downloadedBytes)
    }

    @Test
    fun `less than 2 GiB free raises the low space warning`() {
        val summary = StorageSummary.from(listOf(1L), freeBytes = 2L * gib - 1L)

        assertTrue(summary.lowSpace)
    }

    @Test
    fun `exactly 2 GiB free or more does not warn`() {
        assertFalse(StorageSummary.from(listOf(1L), freeBytes = 2L * gib).lowSpace)
        assertFalse(StorageSummary.from(listOf(1L), freeBytes = 8L * gib).lowSpace)
    }

    @Test
    fun `unknown free space never warns`() {
        val summary = StorageSummary.from(listOf(1L, 2L), freeBytes = null)

        assertNull(summary.freeBytes)
        assertFalse(summary.lowSpace)
    }
}
