package es.davidadrianrg.atril.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FilledTonalIconButtonBadgeTest {

    @Test
    fun `badge height scales with button size`() {
        val small = badgeMetrics(46.dp)
        val large = badgeMetrics(56.dp)
        assertTrue(small.height > 0.dp)
        assertTrue(large.height > small.height)
        assertEquals(16.dp, badgeMetrics(8.dp).height)
    }

    @Test
    fun `badge keeps a minimum height of 16dp so a single digit stays circular`() {
        assertEquals(16.dp, badgeMetrics(24.dp).height)
        assertTrue(badgeMetrics(48.dp).height >= 16.dp)
    }

    @Test
    fun `badge has horizontal padding for multi-digit counters`() {
        assertTrue(badgeMetrics(48.dp).horizontalPadding >= 4.dp)
        assertTrue(badgeMetrics(48.dp).horizontalPadding > badgeMetrics(24.dp).horizontalPadding)
    }
}
