package es.davidadrianrg.atril.core.library

import org.junit.Assert.assertEquals
import org.junit.Test

class ShelfSortTest {

    private data class Game(val name: String, val size: Long)

    private fun sort(items: List<Game>, sort: ShelfSort) =
        ShelfSorter.sort(items, sort, { it.name }, { it.size })

    @Test
    fun `name asc ignores accents and case`() {
        val games = listOf(
            Game("Zelda", 100),
            Game("álbum", 200),
            Game("Mario", 300),
            Game("éxodo", 400),
        )
        assertEquals(
            listOf("álbum", "éxodo", "Mario", "Zelda"),
            sort(games, ShelfSort.NAME_ASC).map { it.name },
        )
    }

    @Test
    fun `size desc orders largest first`() {
        val games = listOf(
            Game("Pequeño", 100),
            Game("Enorme", 900),
            Game("Mediano", 300),
        )
        assertEquals(
            listOf("Enorme", "Mediano", "Pequeño"),
            sort(games, ShelfSort.SIZE_DESC).map { it.name },
        )
    }

    @Test
    fun `size ties break by normalized name`() {
        val games = listOf(
            Game("Castlevania", 500),
            Game("álbum", 500),
            Game("Bomberman", 500),
        )
        assertEquals(
            listOf("álbum", "Bomberman", "Castlevania"),
            sort(games, ShelfSort.SIZE_DESC).map { it.name },
        )
    }

    @Test
    fun `equal size and normalized name keep input order`() {
        val games = listOf(
            Game("Mario", 500),
            Game("mario", 500),
            Game("MARIO", 500),
        )
        assertEquals(
            listOf("Mario", "mario", "MARIO"),
            sort(games, ShelfSort.SIZE_DESC).map { it.name },
        )
    }

    @Test
    fun `empty list stays empty`() {
        val empty = emptyList<Game>()
        assertEquals(empty, sort(empty, ShelfSort.NAME_ASC))
        assertEquals(empty, sort(empty, ShelfSort.SIZE_DESC))
    }

    @Test
    fun `single item list is unchanged`() {
        val single = listOf(Game("Único", 42))
        assertEquals(single, sort(single, ShelfSort.NAME_ASC))
        assertEquals(single, sort(single, ShelfSort.SIZE_DESC))
    }
}
