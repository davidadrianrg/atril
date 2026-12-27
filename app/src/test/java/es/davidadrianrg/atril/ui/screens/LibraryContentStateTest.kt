package es.davidadrianrg.atril.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryContentStateTest {

    @Test
    fun `loading without items paints spinner`() {
        val state = libraryContentState(
            isLoading = true,
            error = null,
            itemCount = 0,
            isSearchActive = false,
            filter = LibraryFilterKind.ALL,
        )
        assertEquals(LibraryContentState.Loading, state)
    }

    @Test
    fun `error without content paints error and never an empty state`() {
        val state = libraryContentState(
            isLoading = false,
            error = "No se pudo conectar con el servidor",
            itemCount = 0,
            isSearchActive = false,
            filter = LibraryFilterKind.ALL,
        )
        assertEquals(
            LibraryContentState.Error("No se pudo conectar con el servidor"),
            state,
        )
    }

    @Test
    fun `error with content keeps the list`() {
        val state = libraryContentState(
            isLoading = false,
            error = "Fallo de red",
            itemCount = 12,
            isSearchActive = false,
            filter = LibraryFilterKind.ALL,
        )
        assertEquals(LibraryContentState.Content, state)
    }

    @Test
    fun `empty search without error paints no results`() {
        val state = libraryContentState(
            isLoading = false,
            error = null,
            itemCount = 0,
            isSearchActive = true,
            filter = LibraryFilterKind.ALL,
        )
        assertEquals(LibraryContentState.Empty(LibraryEmptyKind.NO_RESULTS), state)
    }

    @Test
    fun `empty filters map to their empty kind`() {
        assertEquals(
            LibraryContentState.Empty(LibraryEmptyKind.ALL_DOWNLOADED),
            libraryContentState(false, null, 0, false, LibraryFilterKind.MISSING),
        )
        assertEquals(
            LibraryContentState.Empty(LibraryEmptyKind.NO_DOWNLOADS),
            libraryContentState(false, null, 0, false, LibraryFilterKind.DOWNLOADED),
        )
        assertEquals(
            LibraryContentState.Empty(LibraryEmptyKind.NO_GAMES),
            libraryContentState(false, null, 0, false, LibraryFilterKind.ALL),
        )
    }

    @Test
    fun `loading with content keeps content`() {
        val state = libraryContentState(
            isLoading = true,
            error = null,
            itemCount = 3,
            isSearchActive = false,
            filter = LibraryFilterKind.ALL,
        )
        assertEquals(LibraryContentState.Content, state)
    }

    @Test
    fun `loading wins over a stale error while there is no content`() {
        val state = libraryContentState(
            isLoading = true,
            error = "Fallo anterior",
            itemCount = 0,
            isSearchActive = false,
            filter = LibraryFilterKind.ALL,
        )
        assertEquals(LibraryContentState.Loading, state)
    }
}
