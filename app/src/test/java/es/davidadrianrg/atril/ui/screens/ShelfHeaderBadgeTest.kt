package es.davidadrianrg.atril.ui.screens

import es.davidadrianrg.atril.core.i18n.tr
import org.junit.Assert.assertEquals
import org.junit.Test

class ShelfHeaderBadgeTest {

    @Test
    fun `only count when size is null`() {
        val expected = tr("shelf.count", "12")
        assertEquals(expected, shelfHeaderBadge(count = 12, sizeText = null))
    }

    @Test
    fun `count and size separated by a middle dot`() {
        val expected = "${tr("shelf.count", "3")} · 45.3 GB"
        assertEquals(expected, shelfHeaderBadge(count = 3, sizeText = "45.3 GB"))
    }

    @Test
    fun `blank size falls back to count only`() {
        val expected = tr("shelf.count", "7")
        assertEquals(expected, shelfHeaderBadge(count = 7, sizeText = "   "))
        assertEquals(expected, shelfHeaderBadge(count = 7, sizeText = ""))
    }
}
