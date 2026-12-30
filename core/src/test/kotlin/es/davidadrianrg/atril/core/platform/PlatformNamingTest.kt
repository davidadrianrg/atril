package es.davidadrianrg.atril.core.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformNamingTest {

    @Test
    fun `3ds maps to ES-DE n3ds folder`() {
        assertEquals("n3ds", PlatformNaming.esdeFolder("3ds", "Nintendo 3DS"))
    }

    @Test
    fun `genesis-slash-megadrive maps to megadrive`() {
        assertEquals("megadrive", PlatformNaming.esdeFolder("genesis-slash-megadrive", "Sega Mega Drive"))
        assertEquals("megadrive", PlatformNaming.esdeFolder("megadrive"))
        assertEquals("megadrive", PlatformNaming.esdeFolder("genesis"))
    }

    @Test
    fun `other known slugs use their ES-DE folder`() {
        assertEquals("snes", PlatformNaming.esdeFolder("snes"))
        assertEquals("nes", PlatformNaming.esdeFolder("nes"))
        assertEquals("n64", PlatformNaming.esdeFolder("n64"))
        assertEquals("gc", PlatformNaming.esdeFolder("gc"))
        assertEquals("wiiu", PlatformNaming.esdeFolder("wiiu"))
        assertEquals("gb", PlatformNaming.esdeFolder("gb"))
        assertEquals("gbc", PlatformNaming.esdeFolder("gbc"))
        assertEquals("gba", PlatformNaming.esdeFolder("gba"))
        assertEquals("nds", PlatformNaming.esdeFolder("nds"))
        assertEquals("switch", PlatformNaming.esdeFolder("switch"))
    }

    @Test
    fun `sony and sega slugs map to ES-DE folders`() {
        assertEquals("psx", PlatformNaming.esdeFolder("psx"))
        assertEquals("psx", PlatformNaming.esdeFolder("ps"))
        assertEquals("ps2", PlatformNaming.esdeFolder("ps2"))
        assertEquals("psp", PlatformNaming.esdeFolder("psp"))
        assertEquals("saturn", PlatformNaming.esdeFolder("saturn"))
        assertEquals("dreamcast", PlatformNaming.esdeFolder("dreamcast"))
        assertEquals("megacd", PlatformNaming.esdeFolder("megacd"))
        assertEquals("megacd", PlatformNaming.esdeFolder("segacd"))
        assertEquals("sega32x", PlatformNaming.esdeFolder("sega32x"))
        assertEquals("mastersystem", PlatformNaming.esdeFolder("mastersystem"))
        assertEquals("gamegear", PlatformNaming.esdeFolder("gamegear"))
    }

    @Test
    fun `retro computers and arcade slugs map to ES-DE folders`() {
        assertEquals("pcengine", PlatformNaming.esdeFolder("pcengine"))
        assertEquals("ngp", PlatformNaming.esdeFolder("ngp"))
        assertEquals("wonderswan", PlatformNaming.esdeFolder("ws"))
        assertEquals("virtualboy", PlatformNaming.esdeFolder("virtualboy"))
        assertEquals("atari2600", PlatformNaming.esdeFolder("atari2600"))
        assertEquals("atari5200", PlatformNaming.esdeFolder("atari5200"))
        assertEquals("atari7800", PlatformNaming.esdeFolder("atari7800"))
        assertEquals("arcade", PlatformNaming.esdeFolder("arcade"))
        assertEquals("mame", PlatformNaming.esdeFolder("mame"))
        assertEquals("dos", PlatformNaming.esdeFolder("dos"))
        assertEquals("msx", PlatformNaming.esdeFolder("msx"))
        assertEquals("amiga", PlatformNaming.esdeFolder("amiga"))
        assertEquals("c64", PlatformNaming.esdeFolder("c64"))
        assertEquals("zxspectrum", PlatformNaming.esdeFolder("zxspectrum"))
        assertEquals("fds", PlatformNaming.esdeFolder("fds"))
    }

    @Test
    fun `slug lookup ignores case and surrounding spaces`() {
        assertEquals("n3ds", PlatformNaming.esdeFolder("  3DS  "))
        assertEquals("megadrive", PlatformNaming.esdeFolder("Genesis-Slash-MegaDrive"))
    }

    @Test
    fun `display names use ES-DE names`() {
        assertEquals("Nintendo 3DS", PlatformNaming.esdeDisplayName("3ds", "Nintendo 3DS"))
        assertEquals("Sega Mega Drive", PlatformNaming.esdeDisplayName("genesis-slash-megadrive", "Sega MegaDrive"))
        assertEquals("Super Nintendo", PlatformNaming.esdeDisplayName("snes", "SNES"))
        assertEquals("Nintendo Entertainment System", PlatformNaming.esdeDisplayName("nes", "NES"))
        assertEquals("Sony PlayStation", PlatformNaming.esdeDisplayName("psx", "PlayStation"))
        assertEquals("Sega Mega-CD", PlatformNaming.esdeDisplayName("segacd", "Sega CD"))
        assertEquals("WonderSwan", PlatformNaming.esdeDisplayName("ws", "WonderSwan"))
        assertEquals("Nintendo Switch", PlatformNaming.esdeDisplayName("switch", "Switch"))
    }

    @Test
    fun `display name prefers ES-DE over RomM name`() {
        assertEquals("Nintendo 3DS", PlatformNaming.esdeDisplayName("3ds", "Nintendo 3DS (RomM)"))
    }

    @Test
    fun `unknown slug falls back to RomM name`() {
        assertEquals("Acorn Archimedes", PlatformNaming.esdeDisplayName("acorn-archimedes", "Acorn Archimedes"))
    }

    @Test
    fun `unknown slug without name falls back to slug`() {
        assertEquals("acorn-archimedes", PlatformNaming.esdeDisplayName("acorn-archimedes", null))
        assertEquals("acorn-archimedes", PlatformNaming.esdeDisplayName("acorn-archimedes", "   "))
    }

    @Test
    fun `unknown slug falls back to sanitized slug as folder`() {
        assertEquals("acorn-archimedes", PlatformNaming.esdeFolder("Acorn Archimedes"))
        assertEquals("pokemini", PlatformNaming.esdeFolder("pokemini"))
        assertEquals("custom_platform-1", PlatformNaming.esdeFolder("Custom_Platform/1"))
    }

    @Test
    fun `unknown slug with path traversal chars never escapes the root`() {
        val folder = PlatformNaming.esdeFolder("../../etc")
        assertFalse(folder.contains(".."))
        assertFalse(folder.contains("/"))
        assertFalse(folder.contains("\\"))
        assertEquals("unknown", PlatformNaming.esdeFolder(".."))
        assertEquals("unknown", PlatformNaming.esdeFolder("   "))
    }

    @Test
    fun `unknown slug uses known RomM name to resolve ES-DE folder`() {
        assertEquals("megadrive", PlatformNaming.esdeFolder("some-server-slug", "Sega Mega Drive"))
        assertEquals("n3ds", PlatformNaming.esdeFolder("some-server-slug", "Nintendo 3DS"))
    }

    @Test
    fun `sanitize folder override accepts a simple relative name`() {
        assertEquals("megadrive", PlatformNaming.sanitizeFolderOverride("megadrive"))
        assertEquals("mi carpeta", PlatformNaming.sanitizeFolderOverride("  Mi Carpeta  "))
        assertEquals("n3ds-2", PlatformNaming.sanitizeFolderOverride("N3DS-2"))
    }

    @Test
    fun `sanitize folder override rejects empty values`() {
        assertNull(PlatformNaming.sanitizeFolderOverride(null))
        assertNull(PlatformNaming.sanitizeFolderOverride(""))
        assertNull(PlatformNaming.sanitizeFolderOverride("   "))
    }

    @Test
    fun `sanitize folder override rejects path separators and dot-dot`() {
        assertNull(PlatformNaming.sanitizeFolderOverride("../evil"))
        assertNull(PlatformNaming.sanitizeFolderOverride("a/b"))
        assertNull(PlatformNaming.sanitizeFolderOverride("a\\b"))
        assertNull(PlatformNaming.sanitizeFolderOverride(".."))
        assertNull(PlatformNaming.sanitizeFolderOverride("."))
        assertNull(PlatformNaming.sanitizeFolderOverride("foo..bar"))
        assertNull(PlatformNaming.sanitizeFolderOverride("bad\nname"))
    }

    @Test
    fun `isKnown reports table membership`() {
        assertTrue(PlatformNaming.isKnown("3ds"))
        assertTrue(PlatformNaming.isKnown("genesis-slash-megadrive"))
        assertFalse(PlatformNaming.isKnown("acorn-archimedes"))
    }
}
