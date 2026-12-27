package es.davidadrianrg.atril.core.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TitleSearchTest {

    private val games = listOf(
        "Pokémon Red",
        "The Legend of Zelda: A Link to the Past",
        "Super Mario World",
        "Ni no Kuni: Wrath of the White Witch",
        "Metroid Prime",
    )

    @Test
    fun `blank query returns every item`() {
        assertEquals(games, TitleSearch.filter(games, "") { it })
        assertEquals(games, TitleSearch.filter(games, "   ") { it })
    }

    @Test
    fun `query ignores case`() {
        assertEquals(listOf("Metroid Prime"), TitleSearch.filter(games, "mEtRoId") { it })
        assertTrue(TitleSearch.matches("METROID PRIME", "metroid prime"))
    }

    @Test
    fun `accents are ignored both ways`() {
        assertEquals(listOf("Pokémon Red"), TitleSearch.filter(games, "pokemon") { it })
        assertEquals(listOf("Pokémon Red"), TitleSearch.filter(games, "POKÉMON") { it })
        assertTrue(TitleSearch.matches("Pokemon Red", "pokémon"))
    }

    @Test
    fun `enye matches n`() {
        assertEquals(listOf("Ni no Kuni: Wrath of the White Witch"), TitleSearch.filter(games, "kuni") { it })
        assertTrue(TitleSearch.matches("Niño", "nino"))
        assertTrue(TitleSearch.matches("Nino", "niño"))
        assertEquals("nino", TitleSearch.normalize("  Niño  "))
    }

    @Test
    fun `partial title matches in the middle`() {
        assertEquals(
            listOf("The Legend of Zelda: A Link to the Past"),
            TitleSearch.filter(games, "link") { it },
        )
    }

    @Test
    fun `no match returns empty list`() {
        assertEquals(emptyList<String>(), TitleSearch.filter(games, "sonic") { it })
        assertFalse(TitleSearch.matches("Super Mario World", "halo"))
    }

    @Test
    fun `normalize strips diacritics and lowercases`() {
        assertEquals("canon poke", TitleSearch.normalize("  Canón POKÉ  "))
    }
}
