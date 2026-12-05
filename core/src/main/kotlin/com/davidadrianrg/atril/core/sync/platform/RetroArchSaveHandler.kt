package com.davidadrianrg.atril.core.sync.platform

import com.davidadrianrg.atril.core.remote.PlatformSlug
import com.davidadrianrg.atril.core.sync.SaveNames
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

/**
 * Handler de saves para RetroArch.
 *
 * Estructura esperada en disco (estilo ES-DE, con subcarpetas por slug):
 * ```
 * {retroarchBase}/saves/{platformSlug}/{romBaseName}.srm
 * {retroarchBase}/states/{platformSlug}/{romBaseName}.state
 * {retroarchBase}/states/{platformSlug}/{romBaseName}.state1
 * ...
 * ```
 *
 * RetroArch también puede escribir saves/states directamente en la raíz de
 * `saves/` y `states/` (comportamiento por defecto si no se activa el
 * ordenamiento por plataforma). Se buscan AMBAS ubicaciones: primero la
 * subcarpeta del slug y luego la raíz; si un mismo nombre existe en las dos,
 * gana la subcarpeta.
 *
 * Los states (.state, .state1..., .state.auto) se sincronizan igual que los
 * saves.
 */
class RetroArchSaveHandler : SaveHandler {

    /** RomM archiva los states de RetroArch bajo `states/<platform>/retroarch/`. */
    override val stateEmulator: String = "retroarch"

    override suspend fun findSaves(
        romId: Int,
        romFileName: String,
        platformSlug: String,
        savesBasePath: String,
        romLocalPath: String?,
    ): List<LocalSave> = withContext(Dispatchers.IO) {
        val results = mutableListOf<LocalSave>()
        val romBaseName = romFileName.substringBeforeLast('.')
        val seenNames = mutableSetOf<String>()

        // Directorios candidatos en orden de prioridad: slug primero, raíz después.
        // El slug viene del servidor: se sanea una vez y un valor inválido solo
        // deja la ubicación raíz (nunca se construye `saves/<slug>` con él).
        val slug = PlatformSlug.sanitize(platformSlug)
        val saveDirs = buildList {
            slug?.let { add(File(savesBasePath, "saves/$it")) }
            add(File(savesBasePath, "saves"))
        }
        val stateDirs = buildList {
            slug?.let { add(File(savesBasePath, "states/$it")) }
            add(File(savesBasePath, "states"))
        }

        for (dir in saveDirs) {
            if (!dir.isDirectory) continue
            dir.listFiles()?.filter { file ->
                file.isFile && file.nameWithoutExtension.equals(romBaseName, ignoreCase = true)
                    && SAVE_EXTENSIONS.any { ext -> file.name.endsWith(ext, ignoreCase = true) }
            }?.forEach { file ->
                if (seenNames.add(file.name.lowercase())) {
                    results.add(file.toLocalSave(romId))
                }
            }
        }

        for (dir in stateDirs) {
            if (!dir.isDirectory) continue
            dir.listFiles()?.filter { file ->
                file.isFile &&
                    file.name.startsWith("$romBaseName.state", ignoreCase = true) &&
                    STATE_PATTERN.matches(file.name)
            }?.forEach { file ->
                if (seenNames.add(file.name.lowercase())) {
                    results.add(file.toLocalSave(romId))
                }
            }
        }

        // Subcarpeta por core (saves/{core}/) o por contenido: un nivel dentro
        // de saves/ y states/. Cubre RetroArch con «ordenar saves por core» y
        // el caso en que savesBasePath ya es el propio directorio de saves
        // (savefile_directory del retroarch.cfg).
        for (dir in subDirsOf(savesBasePath, "saves")) {
            dir.listFiles()?.filter { file ->
                file.isFile && file.nameWithoutExtension.equals(romBaseName, ignoreCase = true) &&
                    SAVE_EXTENSIONS.any { ext -> file.name.endsWith(ext, ignoreCase = true) }
            }?.forEach { file ->
                if (seenNames.add(file.name.lowercase())) {
                    results.add(file.toLocalSave(romId))
                }
            }
        }

        for (dir in subDirsOf(savesBasePath, "states")) {
            dir.listFiles()?.filter { file ->
                file.isFile &&
                    file.name.startsWith("$romBaseName.state", ignoreCase = true) &&
                    STATE_PATTERN.matches(file.name)
            }?.forEach { file ->
                if (seenNames.add(file.name.lowercase())) {
                    results.add(file.toLocalSave(romId))
                }
            }
        }

        // Fallback: si la ruta configurada apunta DIRECTAMENTE a la carpeta
        // que contiene los saves del juego (típico en override por juego o
        // cuando el usuario selecciona la carpeta real del .srm), escanear
        // también sus ficheros — sin esto findSaves devolvía vacío y el sync
        // parecía "al día" sin mirar nunca ahí.
        File(savesBasePath).listFiles()?.filter { file ->
            file.isFile && (
                (file.nameWithoutExtension.equals(romBaseName, ignoreCase = true) &&
                    SAVE_EXTENSIONS.any { file.name.endsWith(it, ignoreCase = true) }) ||
                    (file.name.startsWith("$romBaseName.state", ignoreCase = true) &&
                        STATE_PATTERN.matches(file.name))
                )
        }?.forEach { file ->
            if (seenNames.add(file.name.lowercase())) {
                results.add(file.toLocalSave(romId))
            }
        }

        results
    }

    override suspend fun extractDownload(
        tempFile: File,
        romFileName: String,
        platformSlug: String,
        savesBasePath: String,
        targetFileName: String,
    ): Boolean = withContext(Dispatchers.IO) {
        // Nombre del servidor: se valida y se confina al directorio destino
        // antes de tocar el disco (misma protección que las entradas zip).
        if (!SaveNames.isSafeSaveFileName(targetFileName)) return@withContext false
        val isState = STATE_PATTERN.matches(targetFileName)
        val subDir = if (isState) "states" else "saves"

        // Restaurar donde viva ya el fichero (slug o raíz); si no existe
        // todavía, preferir la subcarpeta del slug si ya existe, si no la raíz.
        // Un slug inválido (p. ej. una fila persistida hostil) no construye
        // ninguna ruta: se usa la raíz fija de saves/states.
        val slug = PlatformSlug.sanitize(platformSlug)
        val slugDir = slug?.let { File(savesBasePath, "$subDir/$it") }
        val rootDir = File(savesBasePath, subDir)
        val targetDir = when {
            // El save ya vive directamente en la ruta configurada (override
            // que apunta a la carpeta real del juego): restaurar ahí.
            File(savesBasePath, targetFileName).isFile -> File(savesBasePath)
            slugDir != null && File(slugDir, targetFileName).isFile -> slugDir
            File(rootDir, targetFileName).isFile -> rootDir
            slugDir != null && slugDir.isDirectory -> slugDir
            rootDir.isDirectory -> rootDir
            slugDir != null -> slugDir
            else -> rootDir
        }
        targetDir.mkdirs()

        val targetFile = SaveNames.resolveInsideDirectory(targetDir, targetFileName)
            ?: return@withContext false
        try {
            tempFile.copyTo(targetFile, overwrite = true)
            true
        } catch (_: Exception) {
            false
        }
    }

    override suspend fun savesFingerprint(
        romId: Int,
        romFileName: String,
        platformSlug: String,
        savesBasePath: String,
        romLocalPath: String?,
    ): String? = withContext(Dispatchers.IO) {
        val romBaseName = romFileName.substringBeforeLast('.')

        fun scan(dir: File, pattern: (String) -> Boolean): List<String> {
            if (!dir.isDirectory) return emptyList()
            return dir.listFiles()
                ?.filter { it.isFile && pattern(it.name) }
                ?.map { "${it.name}:${it.length()}:${it.lastModified()}" }
                ?: emptyList()
        }

        val isSave = { name: String ->
            name.substringBeforeLast('.').equals(romBaseName, ignoreCase = true) &&
                SAVE_EXTENSIONS.any { name.endsWith(it, ignoreCase = true) }
        }
        val isState = { name: String ->
            name.startsWith("$romBaseName.state", ignoreCase = true) &&
                STATE_PATTERN.matches(name)
        }

        val parts = buildList {
            val slug = PlatformSlug.sanitize(platformSlug)
            slug?.let {
                addAll(scan(File(savesBasePath, "saves/$it"), isSave))
                addAll(scan(File(savesBasePath, "states/$it"), isState))
            }
            addAll(scan(File(savesBasePath, "saves"), isSave))
            addAll(subDirsOf(savesBasePath, "saves").flatMap { scan(it, isSave) })
            addAll(scan(File(savesBasePath, "states"), isState))
            addAll(subDirsOf(savesBasePath, "states").flatMap { scan(it, isState) })
            // Mismos ficheros que el fallback directo de findSaves: la
            // huella debe cambiar si cambian, o el atajo por fingerprint
            // se los saltaría.
            addAll(scan(File(savesBasePath)) { name -> isSave(name) || isState(name) })
        }.sorted()
        if (parts.isEmpty()) null else parts.joinToString("|")
    }

    /**
     * Subdirectorios de `base/saves|states` (layout por core), o de `base`
     * cuando `base` ya ES el directorio de saves/states.
     */
    private fun subDirsOf(base: String, child: String): List<File> {
        val named = File(base, child)
        val dir = if (named.isDirectory) named else File(base)
        return dir.listFiles()?.filter { it.isDirectory } ?: emptyList()
    }

    companion object {
        private val SAVE_EXTENSIONS = listOf(".srm", ".sav", ".save", ".eep", ".fla")

        /** .state, .state1... y .state.auto (auto-save de RetroArch). */
        private val STATE_PATTERN = Regex(
            ".*\\.state(\\d*|\\.auto)$",
            RegexOption.IGNORE_CASE,
        )
    }
}

/**
 * Calcula SHA-1 de un fichero y construye un [LocalSave].
 */
internal suspend fun File.toLocalSave(romId: Int): LocalSave = withContext(Dispatchers.IO) {
    LocalSave(
        romId = romId,
        fileName = name,
        file = this@toLocalSave,
        lastModified = lastModified(),
        sha1 = sha1(),
    )
}

/**
 * Calcula el SHA-1 hex de un fichero.
 */
internal fun File.sha1(): String {
    val digest = MessageDigest.getInstance("SHA-1")
    FileInputStream(this).use { input ->
        val buffer = ByteArray(8192)
        var read: Int
        while (input.read(buffer).also { read = it } != -1) {
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}
