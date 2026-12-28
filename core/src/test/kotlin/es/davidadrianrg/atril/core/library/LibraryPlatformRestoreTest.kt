package es.davidadrianrg.atril.core.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LibraryPlatformRestoreTest {

    @Test
    fun `no saved id returns null`() {
        assertNull(LibraryPlatformRestore.resolve(null, listOf(1, 2, 3)))
    }

    @Test
    fun `saved id visible is restored`() {
        assertEquals(2, LibraryPlatformRestore.resolve(2, listOf(1, 2, 3)))
    }

    @Test
    fun `saved id no longer visible is ignored`() {
        assertNull(LibraryPlatformRestore.resolve(9, listOf(1, 2, 3)))
    }

    @Test
    fun `empty visible collection returns null`() {
        assertNull(LibraryPlatformRestore.resolve(2, emptyList()))
    }

    @Test
    fun `saved id works with a single visible platform`() {
        assertEquals(7, LibraryPlatformRestore.resolve(7, setOf(7)))
    }

    @Test
    fun `saved id matches only the exact platform`() {
        assertNull(LibraryPlatformRestore.resolve(1, listOf(10, 11, 12)))
        assertEquals(10, LibraryPlatformRestore.resolve(10, listOf(10, 11, 12)))
    }
}
