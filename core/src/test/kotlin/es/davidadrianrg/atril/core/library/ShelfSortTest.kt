package es.davidadrianrg.atril.core.library

import org.junit.Assert.assertEquals
import org.junit.Test

class ShelfSortTest {

    private data class Game(val name: String, val size: Long, val time: Long = 0L)

    private fun sort(items: List<Game>, sort: ShelfSort) =
        ShelfSorter.sort(items, sort, { it.name }, { it.size }, { it.time })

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
        assertEquals(empty, sort(empty, ShelfSort.RECENT_DESC))
    }

    @Test
    fun `single item list is unchanged`() {
        val single = listOf(Game("Único", 42, time = 1_000L))
        assertEquals(single, sort(single, ShelfSort.NAME_ASC))
        assertEquals(single, sort(single, ShelfSort.SIZE_DESC))
        assertEquals(single, sort(single, ShelfSort.RECENT_DESC))
    }

    @Test
    fun `recent desc orders newest first`() {
        val games = listOf(
            Game("Antiguo", 100, time = 1_000L),
            Game("Recién", 100, time = 3_000L),
            Game("Medio", 100, time = 2_000L),
        )
        assertEquals(
            listOf("Recién", "Medio", "Antiguo"),
            sort(games, ShelfSort.RECENT_DESC).map { it.name },
        )
    }

    @Test
    fun `recent ties break by normalized name`() {
        val games = listOf(
            Game("Zelda", 100, time = 5_000L),
            Game("álbum", 100, time = 5_000L),
            Game("Mario", 100, time = 5_000L),
        )
        assertEquals(
            listOf("álbum", "Mario", "Zelda"),
            sort(games, ShelfSort.RECENT_DESC).map { it.name },
        )
    }

    @Test
    fun `recent puts unknown time zero at the end`() {
        val games = listOf(
            Game("SinFecha", 900, time = 0L),
            Game("Viejo", 900, time = 1_000L),
            Game("Nuevo", 900, time = 2_000L),
            Game("OtraSinFecha", 900, time = 0L),
        )
        assertEquals(
            listOf("Nuevo", "Viejo", "OtraSinFecha", "SinFecha"),
            sort(games, ShelfSort.RECENT_DESC).map { it.name },
        )
    }

    @Test
    fun `recent keeps input order when time and name tie`() {
        val games = listOf(
            Game("Mario", 100, time = 5_000L),
            Game("mario", 100, time = 5_000L),
            Game("MARIO", 100, time = 5_000L),
        )
        assertEquals(
            listOf("Mario", "mario", "MARIO"),
            sort(games, ShelfSort.RECENT_DESC).map { it.name },
        )
    }
}
