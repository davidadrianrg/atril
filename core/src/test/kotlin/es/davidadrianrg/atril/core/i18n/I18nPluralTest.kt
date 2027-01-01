package es.davidadrianrg.atril.core.i18n

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class I18nPluralTest {

    private fun <T> inLocale(tag: String, block: () -> T): T {
        val previous = I18n.locale
        try {
            I18n.locale = Locale.forLanguageTag(tag)
            return block()
        } finally {
            I18n.locale = previous
        }
    }

    private fun placeholders(text: String): Set<String> =
        Regex("\\{\\d+\\}").findAll(text).map { it.value }.toSet()

    private fun check(cases: List<Pair<String, String>>) {
        for ((actual, expected) in cases) assertEquals(expected, actual)
    }

    @Test
    fun `count one uses the singular and 0 or 2 the plural in Spanish`() = inLocale("es") {
        check(
            listOf(
                trCount(0, "shelf.count.one", "shelf.count", 0) to "0 juegos",
                trCount(1, "shelf.count.one", "shelf.count", 1) to "1 juego",
                trCount(2, "shelf.count.one", "shelf.count", 2) to "2 juegos",
                trCount(1, "platforms.local_roms.one", "platforms.local_roms", 1) to "1 ROM local",
                trCount(2, "platforms.local_roms.one", "platforms.local_roms", 2) to "2 ROMs locales",
                trCount(1, "platforms.card.local_count.one", "platforms.card.local_count", 1) to "1 local",
                trCount(1, "platforms.card.rom_count.one", "platforms.card.rom_count", 1) to "1 ROM",
                trCount(1, "platforms.with_downloads.one", "platforms.with_downloads", 1) to "1 plataforma con descargas",
                trCount(1, "library.batch.title.one", "library.batch.title", 1) to "¿Descargar 1 juego faltante?",
                trCount(1, "android.library.batch.confirm.one", "android.library.batch.confirm", 1, "gba") to
                    "¿Descargar 1 ROM faltante para «gba»?",
                trCount(1, "downloads.storage_used.one", "downloads.storage_used", "1 KB", 1) to
                    "Descargado: 1 KB · 1 juego",
                trCount(12, "downloads.storage_used.one", "downloads.storage_used", "2 MB", 12) to
                    "Descargado: 2 MB · 12 juegos",
            ),
        )
    }

    @Test
    fun `count one uses the singular and 0 or 2 the plural in English`() = inLocale("en") {
        check(
            listOf(
                trCount(0, "shelf.count.one", "shelf.count", 0) to "0 games",
                trCount(1, "shelf.count.one", "shelf.count", 1) to "1 game",
                trCount(2, "shelf.count.one", "shelf.count", 2) to "2 games",
                trCount(1, "platforms.local_roms.one", "platforms.local_roms", 1) to "1 local ROM",
                trCount(52, "platforms.local_roms.one", "platforms.local_roms", 52) to "52 local ROMs",
                trCount(1, "library.batch.title.one", "library.batch.title", 1) to "Download 1 missing game?",
                trCount(1, "android.library.batch.confirm.one", "android.library.batch.confirm", 1, "gba") to
                    "Download 1 missing ROM for “gba”?",
                trCount(1, "downloads.storage_used.one", "downloads.storage_used", "1 KB", 1) to
                    "Downloaded: 1 KB · 1 game",
            ),
        )
    }

    @Test
    fun `every singular key has a plural twin with the same placeholders`() {
        val base = I18n.load(null)!!
        val spanish = I18n.load("es")!!
        val singles = base.stringPropertyNames().filter { it.endsWith(".one") }
        assertTrue("no singular keys found", singles.isNotEmpty())
        for (single in singles) {
            val many = single.removeSuffix(".one")
            assertNotNull("missing plural key for $single", base.getProperty(many))
            for (props in listOf(base, spanish)) {
                assertEquals(single, placeholders(props.getProperty(many)), placeholders(props.getProperty(single)))
            }
        }
    }
}
