package es.davidadrianrg.atril.core.platform

import java.util.Locale

/**
 * Nomenclatura de plataformas al estilo ES-DE / Jump.
 *
 * RomM identifica cada plataforma con un `slug` y un `name` propios
 * (p. ej. `genesis-slash-megadrive` / «Sega Mega Drive», `3ds` /
 * «Nintendo 3DS») que no siempre coinciden con la carpeta y el nombre que
 * usan los frontends ES-DE y Jump. Atril descarga dentro de `<roms>/<carpeta>`,
 * así que usa esta tabla para:
 *
 *  1. Elegir la subcarpeta canónica ES-DE donde guardar los juegos.
 *  2. Mostrar el nombre visible ES-DE (con el `name` de RomM como respaldo).
 *
 * Tabla de equivalencias (slug RomM → carpeta ES-DE → nombre visible):
 *
 * | Slug RomM                    | Carpeta   | Nombre                             |
 * |------------------------------|-----------|------------------------------------|
 * | 3ds                          | n3ds      | Nintendo 3DS                       |
 * | nds                          | nds       | Nintendo DS                        |
 * | switch                       | switch    | Nintendo Switch                    |
 * | genesis-slash-megadrive,     | megadrive | Sega Mega Drive                    |
 * | megadrive, genesis           |           |                                    |
 * | snes                         | snes      | Super Nintendo                     |
 * | nes                          | nes       | Nintendo Entertainment System      |
 * | fds                          | fds       | Famicom Disk System                |
 * | n64, n64dd                   | n64/n64dd | Nintendo 64 / Nintendo 64DD        |
 * | gc                           | gc        | Nintendo GameCube                  |
 * | wii, wiiu                    | wii/wiiu  | Nintendo Wii / Nintendo Wii U      |
 * | gb, gbc, gba                | gb/gbc/gba| Nintendo Game Boy (Color/Advance)  |
 * | virtualboy                   | virtualboy| Nintendo Virtual Boy               |
 * | ps, psx                      | psx       | Sony PlayStation                    |
 * | ps2, ps3, ps4                | ps2/ps3/ps4| Sony PlayStation 2/3/4            |
 * | psp, psvita                  | psp/psvita| Sony PSP / Sony PlayStation Vita   |
 * | saturn, dreamcast            | saturn/dreamcast | Sega Saturn / Sega Dreamcast|
 * | megacd, segacd               | megacd    | Sega Mega-CD                       |
 * | sega32x, mastersystem        | sega32x/mastersystem | Sega 32X / Sega Master System |
 * | gamegear                     | gamegear  | Sega Game Gear                     |
 * | pcengine, pcenginecd         | pcengine/pcenginecd | PC Engine / PC Engine CD  |
 * | ngp, ngpc                    | ngp/ngpc  | Neo Geo Pocket (Color)             |
 * | ws, wsc                      | wonderswan/wonderswanc | WonderSwan (Color)     |
 * | atari2600/5200/7800          | atari2600/atari5200/atari7800 | Atari 2600/5200/7800 |
 * | atarilynx, atarist           | atarilynx/atarist | Atari Lynx / Atari ST      |
 * | arcade, mame                 | arcade/mame | Arcade / MAME                    |
 * | neogeo, neogeocd             | neogeo/neogeocd | SNK Neo Geo / Neo Geo CD     |
 * | dos                          | dos       | DOS                                |
 * | msx, msx1, msx2              | msx       | MSX                                |
 * | amiga, amigacd32             | amiga/amigacd32 | Amiga / Amiga CD32           |
 * | c64                          | c64       | Commodore 64                       |
 * | zxspectrum, zx81             | zxspectrum/zx81 | Sinclair ZX Spectrum / ZX81  |
 * | pokemini, gameandwatch       | pokemini/gameandwatch | Pokémon Mini / Game & Watch |
 * | coleco, intellivision, vectrex, 3do, scummvm, pc, windows | carpeta homónima / pc | nombre ES-DE |
 *
 * Para cualquier slug desconocido se usa el propio slug saneado como carpeta
 * (minúsculas, separadores seguros) y el `name` de RomM como nombre visible.
 */
object PlatformNaming {

    data class EsdePlatform(val folder: String, val displayName: String)

    private val TABLE: Map<String, EsdePlatform> = mapOf(
        // Nintendo
        "3ds" to EsdePlatform("n3ds", "Nintendo 3DS"),
        "3dsxl" to EsdePlatform("n3ds", "Nintendo 3DS"),
        "nds" to EsdePlatform("nds", "Nintendo DS"),
        "ds" to EsdePlatform("nds", "Nintendo DS"),
        "switch" to EsdePlatform("switch", "Nintendo Switch"),
        "nes" to EsdePlatform("nes", "Nintendo Entertainment System"),
        "famicom" to EsdePlatform("nes", "Nintendo Entertainment System"),
        "fds" to EsdePlatform("fds", "Famicom Disk System"),
        "snes" to EsdePlatform("snes", "Super Nintendo"),
        "sfc" to EsdePlatform("snes", "Super Nintendo"),
        "n64" to EsdePlatform("n64", "Nintendo 64"),
        "n64dd" to EsdePlatform("n64dd", "Nintendo 64DD"),
        "gc" to EsdePlatform("gc", "Nintendo GameCube"),
        "ngc" to EsdePlatform("gc", "Nintendo GameCube"),
        "wii" to EsdePlatform("wii", "Nintendo Wii"),
        "wiiu" to EsdePlatform("wiiu", "Nintendo Wii U"),
        "gb" to EsdePlatform("gb", "Nintendo Game Boy"),
        "gbc" to EsdePlatform("gbc", "Nintendo Game Boy Color"),
        "gba" to EsdePlatform("gba", "Nintendo Game Boy Advance"),
        "virtualboy" to EsdePlatform("virtualboy", "Nintendo Virtual Boy"),
        "pokemini" to EsdePlatform("pokemini", "Pokémon Mini"),
        "gameandwatch" to EsdePlatform("gameandwatch", "Game & Watch"),

        // Sega
        "genesis-slash-megadrive" to EsdePlatform("megadrive", "Sega Mega Drive"),
        "genesis" to EsdePlatform("megadrive", "Sega Mega Drive"),
        "megadrive" to EsdePlatform("megadrive", "Sega Mega Drive"),
        "mega-drive" to EsdePlatform("megadrive", "Sega Mega Drive"),
        "mastersystem" to EsdePlatform("mastersystem", "Sega Master System"),
        "sms" to EsdePlatform("mastersystem", "Sega Master System"),
        "gamegear" to EsdePlatform("gamegear", "Sega Game Gear"),
        "segagamegear" to EsdePlatform("gamegear", "Sega Game Gear"),
        "megacd" to EsdePlatform("megacd", "Sega Mega-CD"),
        "segacd" to EsdePlatform("megacd", "Sega Mega-CD"),
        "mega-cd" to EsdePlatform("megacd", "Sega Mega-CD"),
        "sega32x" to EsdePlatform("sega32x", "Sega 32X"),
        "32x" to EsdePlatform("sega32x", "Sega 32X"),
        "saturn" to EsdePlatform("saturn", "Sega Saturn"),
        "dreamcast" to EsdePlatform("dreamcast", "Sega Dreamcast"),

        // Sony
        "ps" to EsdePlatform("psx", "Sony PlayStation"),
        "psx" to EsdePlatform("psx", "Sony PlayStation"),
        "playstation" to EsdePlatform("psx", "Sony PlayStation"),
        "ps2" to EsdePlatform("ps2", "Sony PlayStation 2"),
        "ps3" to EsdePlatform("ps3", "Sony PlayStation 3"),
        "ps4" to EsdePlatform("ps4", "Sony PlayStation 4"),
        "psp" to EsdePlatform("psp", "Sony PSP"),
        "psvita" to EsdePlatform("psvita", "Sony PlayStation Vita"),
        "psv" to EsdePlatform("psvita", "Sony PlayStation Vita"),

        // NEC / SNK
        "pcengine" to EsdePlatform("pcengine", "PC Engine"),
        "tg16" to EsdePlatform("pcengine", "PC Engine"),
        "pcenginecd" to EsdePlatform("pcenginecd", "PC Engine CD"),
        "ngp" to EsdePlatform("ngp", "SNK Neo Geo Pocket"),
        "ngpc" to EsdePlatform("ngpc", "SNK Neo Geo Pocket Color"),
        "neogeo" to EsdePlatform("neogeo", "SNK Neo Geo"),
        "neogeocd" to EsdePlatform("neogeocd", "SNK Neo Geo CD"),
        "wonderswan" to EsdePlatform("wonderswan", "WonderSwan"),
        "ws" to EsdePlatform("wonderswan", "WonderSwan"),
        "wonderswanc" to EsdePlatform("wonderswanc", "WonderSwan Color"),
        "wsc" to EsdePlatform("wonderswanc", "WonderSwan Color"),

        // Atari
        "atari2600" to EsdePlatform("atari2600", "Atari 2600"),
        "atari5200" to EsdePlatform("atari5200", "Atari 5200"),
        "atari7800" to EsdePlatform("atari7800", "Atari 7800"),
        "atarilynx" to EsdePlatform("atarilynx", "Atari Lynx"),
        "atarist" to EsdePlatform("atarist", "Atari ST"),

        // Arcade / ordenadores / otros
        "arcade" to EsdePlatform("arcade", "Arcade"),
        "mame" to EsdePlatform("mame", "MAME"),
        "fbneo" to EsdePlatform("fbneo", "FinalBurn Neo"),
        "dos" to EsdePlatform("dos", "DOS"),
        "ms-dos" to EsdePlatform("dos", "DOS"),
        "msx" to EsdePlatform("msx", "MSX"),
        "msx1" to EsdePlatform("msx", "MSX"),
        "msx2" to EsdePlatform("msx", "MSX"),
        "amiga" to EsdePlatform("amiga", "Amiga"),
        "amigacd32" to EsdePlatform("amigacd32", "Amiga CD32"),
        "c64" to EsdePlatform("c64", "Commodore 64"),
        "zxspectrum" to EsdePlatform("zxspectrum", "Sinclair ZX Spectrum"),
        "zx81" to EsdePlatform("zx81", "Sinclair ZX81"),
        "3do" to EsdePlatform("3do", "3DO"),
        "coleco" to EsdePlatform("coleco", "ColecoVision"),
        "colecovision" to EsdePlatform("coleco", "ColecoVision"),
        "intellivision" to EsdePlatform("intellivision", "Mattel Intellivision"),
        "vectrex" to EsdePlatform("vectrex", "Vectrex"),
        "scummvm" to EsdePlatform("scummvm", "ScummVM"),
        "pc" to EsdePlatform("pc", "PC"),
        "windows" to EsdePlatform("pc", "PC"),
    )

    /** Índice secundario por nombre visible ES-DE en minúsculas. */
    private val BY_NAME: Map<String, EsdePlatform> =
        TABLE.values.associateBy { it.displayName.lowercase(Locale.ROOT) }

    private fun key(slug: String): String = slug.trim().lowercase(Locale.ROOT)

    /** true si [slug] tiene una equivalencia ES-DE/Jump conocida. */
    fun isKnown(slug: String): Boolean = key(slug) in TABLE

    /**
     * Carpeta canónica ES-DE/Jump para una plataforma RomM.
     *
     * - Busca por `slug` en la tabla.
     * - Si no lo conoce, intenta casar el `rommName` con un nombre ES-DE conocido.
     * - Respaldo final: el slug saneado (minúsculas, sin separadores de ruta,
     *   sin `..`, caracteres fuera de `[a-z0-9._-]` sustituidos por `-`).
     */
    fun esdeFolder(slug: String, rommName: String? = null): String {
        val k = key(slug)
        TABLE[k]?.let { return it.folder }
        rommName?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }?.let { name ->
            BY_NAME[name]?.let { return it.folder }
        }
        return slugFallback(slug)
    }

    /**
     * Nombre visible ES-DE/Jump para una plataforma.
     *
     * Orden: tabla ES-DE → `name` de RomM (no vacío) → slug.
     */
    fun esdeDisplayName(slug: String, rommName: String?): String {
        val k = key(slug)
        TABLE[k]?.let { return it.displayName }
        val name = rommName?.trim()
        if (!name.isNullOrEmpty()) return name
        return slug.trim().ifEmpty { "unknown" }
    }

    /**
     * Valida y normaliza un override manual de carpeta de descarga.
     *
     * @return nombre en minúsculas y sin espacios exteriores, o `null` si es
     *   inválido: vacío, contiene `/`, `\` o `..`, o caracteres de control.
     */
    fun sanitizeFolderOverride(raw: String?): String? {
        val normalized = raw?.trim()?.lowercase(Locale.ROOT) ?: return null
        if (normalized.isEmpty()) return null
        if (normalized == "." || normalized == "..") return null
        if (normalized.contains('/') || normalized.contains('\\') || normalized.contains("..")) return null
        if (normalized.any { it.isISOControl() }) return null
        return normalized
    }

    /** Slug saneado usado como carpeta cuando no hay equivalencia ES-DE. */
    private fun slugFallback(slug: String): String {
        val cleaned = slug.trim().lowercase(Locale.ROOT)
            .replace('/', '-')
            .replace('\\', '-')
            .replace(Regex("[^a-z0-9._-]+"), "-")
            .trim('-', '.')
        if (cleaned.isEmpty() || cleaned == "." || cleaned.contains("..")) return "unknown"
        return cleaned
    }
}
