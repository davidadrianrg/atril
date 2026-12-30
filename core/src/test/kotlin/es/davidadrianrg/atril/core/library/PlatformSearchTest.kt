package es.davidadrianrg.atril.core.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformSearchTest {

    private data class Platform(val name: String, val slug: String)

    private val platforms = listOf(
        Platform("Nintendo Game Boy Advance", "gba"),
        Platform("Nintendo Entertainment System", "nes"),
        Platform("Super Nintendo", "snes"),
        Platform("Sega Mega Drive", "genesis"),
        Platform("Pokémon Mini", "pokemini"),
        Platform("Niño Aventura", "nino"),
    )

    private fun filter(query: String) =
        PlatformSearch.filter(platforms, query, { it.name }, { it.slug })

    @Test
    fun `blank query returns every item`() {
        assertEquals(platforms, filter(""))
        assertEquals(platforms, filter("   "))
    }

    @Test
    fun `query matches by name ignoring case`() {
        assertEquals(
            listOf(Platform("Nintendo Game Boy Advance", "gba")),
            filter("game boy"),
        )
        assertEquals(
            listOf(Platform("Super Nintendo", "snes")),
            filter("SUPER NINTENDO"),
        )
    }

    @Test
    fun `query matches by slug`() {
        assertEquals(
            listOf(Platform("Nintendo Game Boy Advance", "gba")),
            filter("gba"),
        )
        assertEquals(
            listOf(Platform("Sega Mega Drive", "genesis")),
            filter("GENESIS"),
        )
    }

    @Test
    fun `accents and enye are ignored`() {
        assertEquals(
            listOf(Platform("Pokémon Mini", "pokemini")),
            filter("pokemon"),
        )
        assertEquals(
            listOf(Platform("Niño Aventura", "nino")),
            filter("nino"),
        )
        assertTrue(PlatformSearch.matches("Pokémon Mini", "pokemini", "POKÉMON"))
        assertTrue(PlatformSearch.matches("Niño Aventura", "nino", "nino"))
    }

    @Test
    fun `no match returns empty list`() {
        assertEquals(emptyList<Platform>(), filter("atari"))
        assertFalse(PlatformSearch.matches("Super Nintendo", "snes", "atari"))
    }

    @Test
    fun `aliases are searched too so the RomM name still matches`() {
        val withAlias = listOf(Platform("Sega Mega Drive", "genesis-slash-megadrive"))
        assertEquals(
            withAlias,
            PlatformSearch.filter(
                withAlias,
                "megadrive",
                { it.name },
                { it.slug },
                aliases = { listOf("Sega MegaDrive") },
            ),
        )
        assertTrue(
            PlatformSearch.matches(
                "Sega Mega Drive",
                "genesis-slash-megadrive",
                "megadrive",
                aliases = listOf("Sega MegaDrive"),
            ),
        )
        assertFalse(
            PlatformSearch.matches(
                "Sega Mega Drive",
                "genesis-slash-megadrive",
                "nintendo",
                aliases = listOf("Sega MegaDrive (RomM)"),
            ),
        )
    }
}
