package es.davidadrianrg.atril.core.download

import es.davidadrianrg.atril.core.platform.PlatformNaming
import java.io.File
import java.util.Locale

/**
 * Maps RomM platform slugs to ES-DE/Jump compatible local folders.
 *
 * RomM slug → Local path (default):
 *   snes                    → <root>/snes/
 *   genesis-slash-megadrive → <root>/megadrive/
 *   3ds                     → <root>/n3ds/
 *
 * The canonical folder name comes from [PlatformNaming.esdeFolder] unless the
 * user set a per-platform override (`downloadFolderOverride`). The root path
 * (e.g. /storage/emulated/0/ROMs) is provided by the user via DataStore
 * configuration.
 *
 * ## Compatibilidad con lo ya descargado
 *
 * Antes de v0.13.0 la carpeta era el propio slug RomM en minúsculas
 * (`<root>/genesis-slash-megadrive/`, `<root>/3ds/`). Para no perder ni
 * duplicar ROMs ya descargadas, cuando NO hay override explícito y la carpeta
 * ES-DE todavía no existe, se sigue usando la carpeta antigua si existe
 * (`<root>/<slug minúsculas>/`). En cuanto la carpeta nueva existe (p. ej.
 * tras cambiar el override o descargar algo nuevo), se usa la nueva.
 * Esta regla se aplica por raíz de ROMs (interna / SD) de forma independiente.
 */
object PathMapper {

    /**
     * Returns the full local directory for a platform slug.
     * Does NOT create the directory — caller is responsible.
     *
     * @param folderOverride optional user override (validated/sanitized here;
     *   invalid values fall back to the ES-DE default).
     * @param rommName optional RomM platform name, used as a fallback hint to
     *   resolve a known ES-DE platform when the slug is not in the table.
     */
    fun getPlatformDir(
        romsRootPath: String,
        platformSlug: String,
        folderOverride: String? = null,
        rommName: String? = null,
    ): File {
        val root = File(romsRootPath)
        val override = PlatformNaming.sanitizeFolderOverride(folderOverride)
        if (override != null) {
            return File(root, override)
        }
        val defaultFolder = PlatformNaming.esdeFolder(platformSlug, rommName)
        val defaultDir = File(root, defaultFolder)
        val legacyName = legacyFolderName(platformSlug)
        if (legacyName != null && legacyName != defaultFolder) {
            val legacyDir = File(root, legacyName)
            if (!defaultDir.exists() && legacyDir.isDirectory) {
                return legacyDir
            }
        }
        return defaultDir
    }

    /**
     * Returns the full local file path for a ROM.
     */
    fun getRomFile(
        romsRootPath: String,
        platformSlug: String,
        fileName: String,
        folderOverride: String? = null,
        rommName: String? = null,
    ): File {
        return File(getPlatformDir(romsRootPath, platformSlug, folderOverride, rommName), fileName)
    }

    /**
     * Ensures the platform directory exists. Returns true if created or already exists.
     */
    fun ensurePlatformDir(
        romsRootPath: String,
        platformSlug: String,
        folderOverride: String? = null,
        rommName: String? = null,
    ): Boolean {
        val dir = getPlatformDir(romsRootPath, platformSlug, folderOverride, rommName)
        if (!dir.exists()) {
            return dir.mkdirs()
        }
        return true
    }

    /**
     * Resultado de mover la carpeta de una plataforma al cambiar su override.
     */
    sealed class FolderMoveResult {
        /** Se renombró la carpeta antigua a la nueva. */
        data object Moved : FolderMoveResult()

        /** No había nada que mover (misma carpeta o la antigua no existe). */
        data object AlreadyInPlace : FolderMoveResult()

        /** La carpeta destino ya existe y tiene contenido: no se pisa. */
        data object TargetNotEmpty : FolderMoveResult()

        /** No se pudo renombrar (permisos, E/S...). */
        data class Failed(val message: String? = null) : FolderMoveResult()
    }

    /**
     * Renombra la carpeta efectiva actual de una plataforma dentro de [romsRootPath]
     * a la carpeta que resultará de [newOverride].
     *
     * - Carpeta actual: [getPlatformDir] con [oldOverride] (incluye el fallback
     *   a la carpeta antigua cuando no hay override).
     * - Carpeta destino: override saneado de [newOverride] o la carpeta ES-DE
     *   por defecto (sin fallback a la antigua).
     * - Si el destino existe vacío se elimina y se renombra encima; si existe
     *   con contenido se devuelve [FolderMoveResult.TargetNotEmpty] sin tocar nada.
     */
    fun movePlatformFolder(
        romsRootPath: String,
        platformSlug: String,
        oldOverride: String?,
        newOverride: String?,
        rommName: String? = null,
    ): FolderMoveResult = movePlatformFolderInRoots(
        romsRootPaths = listOf(romsRootPath),
        platformSlug = platformSlug,
        oldOverride = oldOverride,
        newOverride = newOverride,
        rommName = rommName,
    )

    /**
     * Igual que [movePlatformFolder] pero sobre varias raíces (modo dos rutas).
     *
     * Comprueba primero todas las raíces: si en alguna el destino existe y no
     * está vacío, no mueve nada y devuelve [FolderMoveResult.TargetNotEmpty].
     */
    fun movePlatformFolderInRoots(
        romsRootPaths: List<String>,
        platformSlug: String,
        oldOverride: String?,
        newOverride: String?,
        rommName: String? = null,
    ): FolderMoveResult {
        val roots = romsRootPaths.map { it.trimEnd('/') }.filter { it.isNotBlank() }.distinct()
        if (roots.isEmpty()) return FolderMoveResult.AlreadyInPlace

        val newFolder = PlatformNaming.sanitizeFolderOverride(newOverride)
            ?: PlatformNaming.esdeFolder(platformSlug, rommName)

        data class Plan(val oldDir: File, val newDir: File)

        val plan = mutableListOf<Plan>()
        for (rootPath in roots) {
            val oldDir = getPlatformDir(rootPath, platformSlug, oldOverride, rommName)
            val newDir = File(File(rootPath), newFolder)
            if (oldDir.canonicalPath == newDir.canonicalPath) continue
            if (newDir.exists()) {
                val children = newDir.listFiles()
                if (children == null || children.isNotEmpty()) {
                    return FolderMoveResult.TargetNotEmpty
                }
            }
            if (!oldDir.exists()) continue
            if (!oldDir.isDirectory) return FolderMoveResult.Failed("Source is not a directory")
            plan += Plan(oldDir, newDir)
        }

        if (plan.isEmpty()) return FolderMoveResult.AlreadyInPlace

        for (p in plan) {
            if (p.newDir.exists() && p.newDir.isDirectory) {
                // Existía vacío (comprobado arriba): se elimina para renombrar encima.
                if (!p.newDir.delete()) return FolderMoveResult.Failed("Could not remove empty target folder")
            }
            if (!p.oldDir.renameTo(p.newDir)) {
                return FolderMoveResult.Failed("Could not rename ${p.oldDir.name} to ${p.newDir.name}")
            }
        }
        return FolderMoveResult.Moved
    }

    /** Nombre de la carpeta antigua (slug RomM en minúsculas), o null si no es seguro. */
    private fun legacyFolderName(platformSlug: String): String? {
        val legacy = platformSlug.trim().lowercase(Locale.ROOT)
        if (legacy.isEmpty() || legacy == "." || legacy == "..") return null
        if (legacy.contains('/') || legacy.contains('\\') || legacy.contains("..")) return null
        return legacy
    }
}
