package es.davidadrianrg.atril.core.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelfPlatformCountsTest {

    private data class Game(val slug: String)

    @Test
    fun `empty list yields empty map`() {
        val items = emptyList<Game>()
        assertTrue(platformCounts(items) { it.slug }.isEmpty())
    }

    @Test
    fun `two platforms with several games each are counted separately`() {
        val items = listOf(
            Game("n64"),
            Game("n64"),
            Game("n64"),
            Game("snes"),
            Game("snes"),
        )
        assertEquals(
            mapOf("n64" to 3, "snes" to 2),
            platformCounts(items) { it.slug },
        )
    }

    @Test
    fun `single platform counts every game`() {
        val items = listOf(Game("gba"), Game("gba"), Game("gba"), Game("gba"))
        assertEquals(mapOf("gba" to 4), platformCounts(items) { it.slug })
    }

    @Test
    fun `elements sharing a slug end up under the same key`() {
        val items = listOf(Game("psx"), Game("psx"))
        val counts = platformCounts(items) { it.slug }
        assertEquals(1, counts.size)
        assertEquals(2, counts["psx"])
    }

    @Test
    fun `total across counts equals list size and omits absent platforms`() {
        val items = listOf(
            Game("n64"),
            Game("gba"),
            Game("n64"),
            Game("nds"),
            Game("gba"),
        )
        val counts = platformCounts(items) { it.slug }
        assertEquals(items.size, counts.values.sum())
        assertEquals(setOf("n64", "gba", "nds"), counts.keys)
    }

    @Test
    fun `platforms not present are absent from the map`() {
        val items = listOf(Game("genesis"), Game("genesis"))
        val counts = platformCounts(items) { it.slug }
        assertEquals(mapOf("genesis" to 2), counts)
        assertEquals(null, counts["n64"])
    }
}
