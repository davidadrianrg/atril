package es.davidadrianrg.atril.core.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LibraryPrefsRestoreTest {

    @Test
    fun `null saved value returns null`() {
        assertNull(LibraryPrefsRestore.parse(LibrarySort.entries.toTypedArray(), null))
    }

    @Test
    fun `empty saved value returns null`() {
        assertNull(LibraryPrefsRestore.parse(LibrarySort.entries.toTypedArray(), ""))
        assertNull(LibraryPrefsRestore.parse(LibrarySort.entries.toTypedArray(), "   "))
    }

    @Test
    fun `valid enum name is restored`() {
        assertEquals(
            LibrarySort.SIZE_DESC,
            LibraryPrefsRestore.parse(LibrarySort.entries.toTypedArray(), "SIZE_DESC"),
        )
    }

    @Test
    fun `lowercase name is restored ignoring case`() {
        assertEquals(
            LibrarySort.NAME_DESC,
            LibraryPrefsRestore.parse(LibrarySort.entries.toTypedArray(), "name_desc"),
        )
    }

    @Test
    fun `name with surrounding spaces is restored`() {
        assertEquals(
            LibrarySort.YEAR_ASC,
            LibraryPrefsRestore.parse(LibrarySort.entries.toTypedArray(), "  YEAR_ASC  "),
        )
    }

    @Test
    fun `unknown name returns null`() {
        assertNull(LibraryPrefsRestore.parse(LibrarySort.entries.toTypedArray(), "BOGUS"))
    }

    @Test
    fun `works with any app enum such as library filter`() {
        assertEquals(
            LibraryFilter.MISSING,
            LibraryPrefsRestore.parse(LibraryFilter.entries.toTypedArray(), "missing"),
        )
        assertNull(LibraryPrefsRestore.parse(LibraryFilter.entries.toTypedArray(), "OTHER"))
    }
}
